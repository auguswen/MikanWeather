package tw.mikan.weather;

import android.app.PendingIntent;
import android.appwidget.*;
import android.content.*;
import android.icu.util.Calendar;
import android.icu.util.ChineseCalendar;
import android.icu.util.TimeZone;
import android.os.*;
import android.widget.RemoteViews;
import java.time.*;
import org.json.*;

public final class CatWidget extends AppWidgetProvider {
    static final String PET="tw.mikan.weather.PET";
    static final String[] SEASONS={"春櫻花園","盛夏海岸","秋楓林間","冬日草原"};
    private static final int[] SCENES={R.drawable.spring,R.drawable.summer,R.drawable.autumn,R.drawable.meadow};

    static int season(Context c){
        int manual=Store.prefs(c).getInt("season",-1);
        if(manual>=0&&manual<4)return manual;
        int month=LocalDate.now(Forecast.TAIPEI).getMonthValue();
        return ((month+9)%12)/3;
    }
    static String festival(long millis){
        ChineseCalendar date=new ChineseCalendar(TimeZone.getTimeZone("Asia/Taipei"));
        date.setTimeInMillis(millis);
        int month=date.get(Calendar.MONTH)+1,day=date.get(Calendar.DAY_OF_MONTH);
        boolean leap=date.get(Calendar.IS_LEAP_MONTH)!=0;
        date.add(Calendar.DAY_OF_MONTH,1);
        if(date.get(Calendar.MONTH)==0&&date.get(Calendar.DAY_OF_MONTH)==1&&date.get(Calendar.IS_LEAP_MONTH)==0)return "🏮 除夕";
        if(leap)return "";
        if(month==1&&day<=5)return "🏮 春節";
        if(month==1&&day==15)return "🏮 元宵節";
        if(month==5&&day==5)return "🎋 端午節";
        if(month==7&&day==7)return "✨ 七夕";
        if(month==8&&day==15)return "🌕 中秋節";
        return "";
    }
    static int scene(int code,int season){
        if(code>=70&&code<80||code==85||code==86)return R.drawable.snow;
        if(code>=50)return R.drawable.rain;
        int hour=LocalTime.now(Forecast.TAIPEI).getHour();
        if(hour<6||hour>=18)return R.drawable.night;
        if(code>=3)return R.drawable.overcast;
        return SCENES[season];
    }
    static RemoteViews views(Context c,int id,boolean pet){
        int city=Store.city(c),s=season(c);
        String source=Store.chosen(c,city);
        JSONObject f=Store.get(c,city,source);
        JSONArray days=f.optJSONArray("days");
        JSONObject today=days==null?null:days.optJSONObject(0);
        String holiday=Store.prefs(c).getBoolean("festival",true)?festival(System.currentTimeMillis()):"";
        RemoteViews v=new RemoteViews(c.getPackageName(),R.layout.widget);
        int code=f.optInt("code",-1);
        v.setImageViewResource(R.id.backdrop,scene(code,s));
        v.setTextViewText(R.id.city,Forecast.NAMES[city]+" ▾");
        v.setTextViewText(R.id.temperature,f.has("temp")?Store.degree(f,"temp")+"C":"—°");
        v.setTextViewText(R.id.condition,f.has("temp")?Forecast.description(code):f.optBoolean("failed")?"暫無資料":"等待更新");
        v.setTextViewText(R.id.range,today==null?"":"高 "+Store.degree(today,"hi")+"   低 "+Store.degree(today,"lo"));
        v.setTextViewText(R.id.stamp,Store.stamp(f,source));
        v.setTextViewText(R.id.season,pet?"♥ 呼嚕～":holiday.isEmpty()?SEASONS[s]:holiday);
        int flags=PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT;
        Intent details=new Intent(c,WeatherActivity.class).setAction("tw.mikan.weather.DETAILS");
        Intent cities=new Intent(c,WeatherActivity.class).setAction(WeatherActivity.PICK_CITY);
        v.setOnClickPendingIntent(R.id.card,PendingIntent.getActivity(c,0,details,flags));
        v.setOnClickPendingIntent(R.id.details,PendingIntent.getActivity(c,0,details,flags));
        v.setOnClickPendingIntent(R.id.city,PendingIntent.getActivity(c,1,cities,flags));
        Intent touch=new Intent(c,CatWidget.class).setAction(PET).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
        v.setOnClickPendingIntent(R.id.cat,PendingIntent.getBroadcast(c,id,touch,flags));
        return v;
    }
    static void drawAll(Context c){
        AppWidgetManager m=AppWidgetManager.getInstance(c);
        for(int id:m.getAppWidgetIds(new ComponentName(c,CatWidget.class)))m.updateAppWidget(id,views(c,id,false));
    }
    @Override public void onUpdate(Context c,AppWidgetManager manager,int[] ids){
        for(int id:ids)manager.updateAppWidget(id,views(c,id,false));
        WeatherJob.request(c,false);
    }
    @Override public void onReceive(Context c,Intent intent){
        if(!PET.equals(intent.getAction())){super.onReceive(c,intent);return;}
        int id=intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,-1);
        if(id<0)return;
        AppWidgetManager manager=AppWidgetManager.getInstance(c);
        manager.updateAppWidget(id,views(c,id,true));
        PendingResult pending=goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(()->{
            try{manager.updateAppWidget(id,views(c,id,false));}finally{pending.finish();}
        },1700);
    }
}
