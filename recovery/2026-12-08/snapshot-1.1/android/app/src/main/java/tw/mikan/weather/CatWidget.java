package tw.mikan.weather;

import android.app.PendingIntent;
import android.app.AlarmManager;
import android.util.TypedValue;
import android.view.View;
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

    private static final String NEXT_DAY="tw.mikan.weather.NEXT_DAY";

    private static PendingIntent rolloverIntent(Context context){
        Intent intent=new Intent(context,CatWidget.class).setAction(NEXT_DAY);
        return PendingIntent.getBroadcast(context,0,intent,PendingIntent.FLAG_IMMUTABLE);
    }
    private static void planRollover(Context context){
        AlarmManager alarms=context.getSystemService(AlarmManager.class);
        if(alarms==null)return;
        if(AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context,CatWidget.class)).length==0){
            alarms.cancel(rolloverIntent(context));return;
        }
        ZoneId zone=ZoneId.systemDefault();
        long next=LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli();
        alarms.set(AlarmManager.RTC,next,rolloverIntent(context));
    }
    @Override public void onDisabled(Context context){planRollover(context);}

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
        int day=DailyCat.index(LocalDate.now());
        DailyCat.bind(c,v,day,pet);
        if(id!=AppWidgetManager.INVALID_APPWIDGET_ID && id>=0){
            Bundle options=AppWidgetManager.getInstance(c).getAppWidgetOptions(id);
            int w=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH);
            int h=options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
            boolean compact=(w>0 && w<265) || (h>0 && h<150);
            v.setTextViewTextSize(R.id.clock,TypedValue.COMPLEX_UNIT_SP,compact?37:52);
            v.setTextViewTextSize(R.id.temperature,TypedValue.COMPLEX_UNIT_SP,compact?22:29);
            v.setTextViewTextSize(R.id.condition,TypedValue.COMPLEX_UNIT_SP,compact?12:15);
            v.setTextViewTextSize(R.id.date,TypedValue.COMPLEX_UNIT_SP,compact?12:14);
            v.setViewVisibility(R.id.range,compact?View.GONE:View.VISIBLE);
        }
        int code=f.optInt("code",-1);
        v.setImageViewResource(R.id.backdrop,scene(code,s));
        v.setTextViewText(R.id.city,Forecast.NAMES[city]+" ▾");
        v.setTextViewText(R.id.temperature,f.has("temp")?Store.degree(f,"temp"):"—°");
        v.setTextViewText(R.id.condition,f.has("temp")?Forecast.description(code):f.optBoolean("failed")?"暫無資料":"等待更新");
        v.setTextViewText(R.id.range,today==null?"":"高 "+Store.degree(today,"hi")+"   低 "+Store.degree(today,"lo"));
        v.setTextViewText(R.id.stamp,Store.stamp(f,source));
        v.setTextViewText(R.id.season,pet?"♥ 呼嚕～":DailyCat.NAMES[day]+" · "+(holiday.isEmpty()?SEASONS[s]:holiday));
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
        planRollover(c);
        WeatherJob.request(c,false);
    }
    @Override public void onAppWidgetOptionsChanged(Context context,AppWidgetManager manager,int id,Bundle options){
        manager.updateAppWidget(id,views(context,id,false));
    }
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(NEXT_DAY.equals(action)||Intent.ACTION_TIME_CHANGED.equals(action)||Intent.ACTION_TIMEZONE_CHANGED.equals(action)
                ||Intent.ACTION_DATE_CHANGED.equals(action)||Intent.ACTION_MY_PACKAGE_REPLACED.equals(action)){
            drawAll(c);planRollover(c);return;
        }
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
