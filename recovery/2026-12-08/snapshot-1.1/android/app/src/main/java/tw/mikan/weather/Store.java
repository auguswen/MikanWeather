package tw.mikan.weather;

import android.content.*;
import org.json.*;

final class Store {
    static SharedPreferences prefs(Context c){return c.getSharedPreferences("mikan",Context.MODE_PRIVATE);}
    static int city(Context c){return prefs(c).getInt("city",0);}
    static String key(int city,String source){return "forecast:"+city+":"+source;}
    static JSONObject get(Context c,int city,String source){
        try{return new JSONObject(prefs(c).getString(key(city,source),"{}"));}catch(JSONException e){return new JSONObject();}
    }
    static boolean fresh(JSONObject f){
        return f.has("temp")&&!f.optBoolean("failed")&&System.currentTimeMillis()-f.optLong("fetched")<75*60000L;
    }
    static String preferred(Context c){return prefs(c).getString("source",Forecast.OPEN);}
    static String chosen(Context c,int city){
        String p=preferred(c),other=p.equals(Forecast.MET)?Forecast.OPEN:Forecast.MET;
        JSONObject primary=get(c,city,p),secondary=get(c,city,other);
        if(fresh(primary))return p;
        if(fresh(secondary))return other;
        return secondary.optLong("fetched")>primary.optLong("fetched")?other:p;
    }
    static String degree(JSONObject f,String key){return f!=null&&f.has(key)?Math.round(f.optDouble(key))+"°":"—";}
    static String stamp(JSONObject f,String source){
        if(!f.has("temp"))return f.optBoolean("failed")?"無法更新 · 點選重試":"等待氣象資料";
        String t=f.optString("time");
        String label=fresh(f)?source:"快取 · "+source;
        if(t.length()>=16){
            boolean today=t.startsWith(java.time.LocalDate.now(Forecast.TAIPEI).toString());
            label+=" · "+t.substring(today?11:5,16).replace('T',' ');
        }
        return label;
    }
}
