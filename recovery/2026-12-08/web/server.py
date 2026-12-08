"""Neko Weather. Start with python server.py."""
import json
import logging
import os
import time
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime, timedelta, timezone
from functools import partial
from http.server import SimpleHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
from threading import Lock
from urllib.parse import parse_qs, urlencode, urlsplit
from urllib.request import Request, urlopen
from zoneinfo import ZoneInfo

ROOT = Path(__file__).resolve().parent
TW = ZoneInfo("Asia/Taipei")
CITIES = {"taipei": ("台北市",25.04,121.56), "newtaipei": ("新北市",25.01,121.46), "taoyuan": ("桃園市",24.99,121.3), "hsinchu": ("新竹市",24.81,120.97), "taichung": ("台中市",24.15,120.67), "tainan": ("台南市",22.99,120.21), "kaohsiung": ("高雄市",22.63,120.30), "yilan": ("宜蘭市",24.76,121.75), "hualien": ("花蓮市",23.99,121.61), "taitung": ("台東市",22.75,121.15)}
CACHE = {}
LOCKS = {key: Lock() for key in CITIES}
POOL = ThreadPoolExecutor(max_workers=12)

def get_json(url, query):
    req = Request(url + '?' + urlencode(query),headers={"User-Agent":"NekoWeather/1.0 (personal Taiwan weather dashboard)","Accept":"application/json"})
    with urlopen(req, timeout=9) as r:
        return json.load(r)

def open_meteo(lat, lon):
    data = get_json("https://api.open-meteo.com/v1/forecast", {"latitude":lat,"longitude":lon,"timezone":"Asia/Taipei","current":"temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m","hourly":"temperature_2m,weather_code,precipitation_probability","daily":"temperature_2m_max,temperature_2m_min,weather_code"})
    return normalize_open(data)

def normalize_open(data):
    c,h,d = data["current"],data["hourly"],data["daily"]
    hours=[dict(time=t,temp=v,code=w,rain=p) for t,v,w,p in zip(h["time"],h["temperature_2m"],h["weather_code"],h["precipitation_probability"]) if t>=c["time"][:13]+":00"][:24]
    return dict(time=c["time"],temp=c["temperature_2m"],feels=c["apparent_temperature"],humidity=c["relative_humidity_2m"],wind=c["wind_speed_10m"],code=c["weather_code"],rain=hours[0]["rain"] if hours else None,hours=hours,days=[dict(date=t,hi=hi,lo=lo,code=w) for t,hi,lo,w in zip(d["time"],d["temperature_2m_max"],d["temperature_2m_min"],d["weather_code"])])

def met_code(s):
    for match,code in [("thunder",95),("snow",71),("sleet",67),("heavyrain",65),("rain",61),("fog",45),("partlycloudy",2),("cloudy",3),("fair",1),("clearsky",0)]:
        if match in s:return code
    return None

def nor_met(lat,lon):
    return normalize_met(get_json("https://api.met.no/weatherapi/locationforecast/2.0/compact",{"lat":lat,"lon":lon}))

def normalize_met(data):
    p=data["properties"]
    now=datetime.now(timezone.utc).replace(minute=0,second=0,microsecond=0)
    periods=[i for i in p["timeseries"] if datetime.fromisoformat(i["time"])>=now]
    if not periods: raise ValueError("expired forecast")
    hours=[]; daily={}
    for row in periods:
        t=datetime.fromisoformat(row["time"]).astimezone(TW).strftime("%Y-%m-%dT%H:%M")
        instant=row["data"]["instant"]["details"]
        block=row["data"].get("next_1_hours") or row["data"].get("next_6_hours") or {}
        code=met_code(block.get("summary",{}).get("symbol_code",""))
        temp=instant["air_temperature"]
        hours.append(dict(time=t,temp=temp,code=code,rain=None))
        day=daily.setdefault(t[:10],dict(date=t[:10],hi=temp,lo=temp,code=code))
        day.update(hi=max(day["hi"],temp),lo=min(day["lo"],temp))
        if t[11:13]=="12":day["code"]=code
    c=periods[0]["data"]["instant"]["details"]
    return dict(time=datetime.fromisoformat(p["meta"]["updated_at"]).astimezone(TW).strftime("%Y-%m-%dT%H:%M"),temp=c["air_temperature"],feels=None,humidity=c["relative_humidity"],wind=c["wind_speed"]*3.6,code=hours[0]["code"],rain=None,hours=hours[:24],days=list(daily.values())[:7])

def weather(city):
    with LOCKS[city]:
        stamp, prior=CACHE.get(city,(0,{}))
        if prior and time.time()-stamp<600:return prior
        _,lat,lon=CITIES[city]
        futures={name:POOL.submit(fn,lat,lon) for name,fn in [("open",open_meteo),("met",nor_met)]}
        sources={}
        for name,future in futures.items():
            try:sources[name]={**future.result(),"cached":False}
            except Exception as err:
                logging.warning("%s %s unavailable: %s",city,name,type(err).__name__)
                prev=prior.get("sources",{}).get(name)
                if prev:sources[name]={**prev,"cached":True}
        result={"city":city,"sources":sources}
        CACHE[city]=(time.time() if sources and all(not s["cached"] for s in sources.values()) else time.time()-540,result)
        return result

class Handler(SimpleHTTPRequestHandler):
    def do_GET(self):
        location=urlsplit(self.path)
        if location.path!="/api/weather":
            return super().do_GET()
        city=parse_qs(location.query).get("city",["taipei"])[0]
        if city not in CITIES:return self.send_error(400)
        body=json.dumps(weather(city),ensure_ascii=False).encode()
        self.send_response(200);self.send_header("Content-Type","application/json; charset=utf-8");self.send_header("Cache-Control","no-store");self.send_header("Content-Length",str(len(body)));self.end_headers();self.wfile.write(body)

if __name__=="__main__":
    ThreadingHTTPServer(("0.0.0.0",int(os.environ.get("PORT","3000"))),partial(Handler,directory=str(ROOT/"public"))).serve_forever()
