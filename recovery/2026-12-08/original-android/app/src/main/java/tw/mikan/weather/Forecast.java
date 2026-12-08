package tw.mikan.weather;

import org.json.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;

final class Forecast {
    static final ZoneId TAIPEI = ZoneId.of("Asia/Taipei");
    static final String[] NAMES = {"台北市","新北市","桃園市","新竹市","台中市","台南市","高雄市","宜蘭市","花蓮市","台東市"};
    static final String[] LAT = {"25.04","25.01","24.99","24.81","24.15","22.99","22.63","24.76","23.99","22.75"};
    static final String[] LON = {"121.56","121.46","121.30","120.97","120.67","120.21","120.30","121.75","121.61","121.15"};
    static final String OPEN = "Open-Meteo", MET = "MET Norway";
    static final String[] SOURCES = {OPEN,MET};

    static JSONObject read(String url) throws IOException, JSONException {
        HttpURLConnection c=(HttpURLConnection)new URL(url).openConnection();
        c.setConnectTimeout(8000);
        c.setReadTimeout(12000);
        c.setRequestProperty("User-Agent","MikanWeatherAndroid/1.0 (tw.mikan.weather)");
        c.setRequestProperty("Accept","application/json");
        try (BufferedReader r=new BufferedReader(new InputStreamReader(c.getInputStream(),StandardCharsets.UTF_8))) {
            StringBuilder b=new StringBuilder();
            char[] chunk=new char[8192];
            int n;
            while ((n=r.read(chunk))!=-1) b.append(chunk,0,n);
            return new JSONObject(b.toString());
        } finally { c.disconnect(); }
    }

    static JSONObject fetch(String source,int city) throws IOException,JSONException {
        if (source.equals(MET)) {
            return normalizeMet(read("https://api.met.no/weatherapi/locationforecast/2.0/compact?lat="+LAT[city]+"&lon="+LON[city]),Instant.now());
        }
        String url="https://api.open-meteo.com/v1/forecast?latitude="+LAT[city]+"&longitude="+LON[city]
                +"&timezone=Asia%2FTaipei&current=temperature_2m,weather_code,relative_humidity_2m,wind_speed_10m"
                +"&hourly=temperature_2m,weather_code&daily=temperature_2m_max,temperature_2m_min,weather_code";
        return normalizeOpen(read(url));
    }

    static JSONObject normalizeOpen(JSONObject data) throws JSONException {
        JSONObject c=data.getJSONObject("current"), h=data.getJSONObject("hourly"), d=data.getJSONObject("daily");
        JSONArray hours=new JSONArray(), days=new JSONArray();
        String time=c.getString("time");
        for(int i=0;i<h.getJSONArray("time").length()&&hours.length()<24;i++){
            String t=h.getJSONArray("time").getString(i);
            if(t.compareTo(time.substring(0,13)+":00")>=0)
                hours.put(hour(t,h.getJSONArray("temperature_2m").getDouble(i),h.getJSONArray("weather_code").getInt(i)));
        }
        for(int i=0;i<d.getJSONArray("time").length();i++){
            days.put(day(d.getJSONArray("time").getString(i),d.getJSONArray("temperature_2m_min").getDouble(i),
                    d.getJSONArray("temperature_2m_max").getDouble(i),d.getJSONArray("weather_code").getInt(i)));
        }
        return new JSONObject().put("time",time).put("temp",c.getDouble("temperature_2m"))
                .put("code",c.getInt("weather_code")).put("humidity",c.getDouble("relative_humidity_2m"))
                .put("wind",c.getDouble("wind_speed_10m")).put("days",days).put("hours",hours);
    }
    private static JSONObject day(String date,double lo,double hi,int code) throws JSONException {
        return new JSONObject().put("date",date).put("lo",lo).put("hi",hi).put("code",code);
    }
    private static JSONObject hour(String time,double temp,int code) throws JSONException {
        return new JSONObject().put("time",time).put("temp",temp).put("code",code);
    }
    static JSONObject normalizeMet(JSONObject data,Instant now) throws JSONException {
        JSONObject p=data.getJSONObject("properties");
        JSONArray series=p.getJSONArray("timeseries"),hours=new JSONArray(),days=new JSONArray();
        Map<String,JSONObject> byDay=new LinkedHashMap<>();
        String firstDay=now.atZone(TAIPEI).toLocalDate().toString();
        JSONObject current=null;
        for(int i=0;i<series.length();i++){
            JSONObject row=series.getJSONObject(i), frame=row.getJSONObject("data"), at=frame.getJSONObject("instant").getJSONObject("details");
            Instant inst=Instant.parse(row.getString("time"));
            String local=format(inst), date=local.substring(0,10);
            if(date.compareTo(firstDay)<0)continue;
            JSONObject block=frame.optJSONObject("next_1_hours");
            if(block==null)block=frame.optJSONObject("next_6_hours");
            int code=block==null?-1:metCode(block.getJSONObject("summary").optString("symbol_code"));
            double temp=at.getDouble("air_temperature");
            JSONObject daily=byDay.get(date);
            if(daily==null){daily=day(date,temp,temp,code);byDay.put(date,daily);}
            daily.put("lo",Math.min(temp,daily.getDouble("lo"))).put("hi",Math.max(temp,daily.getDouble("hi")));
            if(local.endsWith("12:00"))daily.put("code",code);
            if(inst.isBefore(now.truncatedTo(java.time.temporal.ChronoUnit.HOURS)))continue;
            if(current==null)current=new JSONObject().put("temp",temp).put("code",code)
                    .put("humidity",at.getDouble("relative_humidity")).put("wind",at.getDouble("wind_speed")*3.6);
            if(hours.length()<24)hours.put(hour(local,temp,code));
        }
        if(current==null)throw new JSONException("Expired forecast");
        for(JSONObject d:byDay.values())if(days.length()<7)days.put(d);
        return current.put("time",format(Instant.parse(p.getJSONObject("meta").getString("updated_at")))).put("days",days).put("hours",hours);
    }
    static String format(Instant inst){return inst.atZone(TAIPEI).format(DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm",Locale.US));}
    static int metCode(String s){
        if(s.contains("thunder"))return 95;
        if(s.contains("snow"))return 71;
        if(s.contains("sleet"))return 67;
        if(s.contains("heavyrain"))return 65;
        if(s.contains("rain"))return 61;
        if(s.contains("fog"))return 45;
        if(s.contains("partlycloudy"))return 2;
        if(s.contains("cloudy"))return 3;
        if(s.contains("fair"))return 1;
        return s.contains("clearsky")?0:-1;
    }
    static String description(int c){
        if(c<0)return "暫無天氣資料";
        if(c==0)return "晴天";
        if(c==1)return "晴時多雲";
        if(c==2)return "多雲時晴";
        if(c==3)return "多雲";
        if(c<50)return "有霧";
        if(c<60)return "毛毛雨";
        if(c<70)return c>=65?"大雨":"小雨";
        if(c<80||c==85||c==86)return "降雪";
        return c<90?"陣雨":"雷陣雨";
    }
}
