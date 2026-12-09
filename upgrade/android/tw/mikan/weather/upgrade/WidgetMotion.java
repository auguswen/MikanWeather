package tw.mikan.weather.upgrade;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.util.Log;
import android.widget.RemoteViews;
import org.json.JSONObject;
import java.time.ZonedDateTime;
/** Called once for each original widget update. Launcher plays resource frames locally. */
public final class WidgetMotion {
 private static int id(Context c,String type,String name){
  int found=c.getResources().getIdentifier(name,type,c.getPackageName());
  return found!=0?found:c.getResources().getIdentifier(name,type,"tw.mikan.weather");
 }
 private static int required(Context c,String type,String name){
  int r=id(c,type,name);if(r==0)throw new IllegalStateException("Missing "+type+"/"+name);return r;
 }
 private static void add(Context c,RemoteViews root,int target,String prefix,int count){
  int layout=required(c,"layout","motion_frame"), image=required(c,"id","motion_image");
  int[] ids=new int[count];for(int i=0;i<count;i++)ids[i]=required(c,"drawable",prefix+i);
  root.removeAllViews(target);
  for(int r:ids){RemoteViews frame=new RemoteViews(c.getPackageName(),layout);frame.setImageViewResource(image,r);root.addView(target,frame);}
  root.setDisplayedChild(target,0);
 }
 static boolean hasAlternate(Context context) {
  return id(context,"drawable","ac_6_0_15")!=0;
 }
 static boolean alternateSelected(Context context) {
  return hasAlternate(context)&&context.getSharedPreferences("mikan",Context.MODE_PRIVATE)
      .getBoolean("alternate_cats",false);
 }
 public static void apply(Context c,RemoteViews root,JSONObject json,boolean pet){
  try{
   ZonedDateTime now=ZonedDateTime.now();int code=json==null?-1:json.optInt("code",-1);
   float wind=json==null?Float.NaN:(float)(json.optDouble("wind",Double.NaN)/3.6);
   SceneEngine.Climate w=new SceneEngine.Climate(code,wind,json==null?Float.NaN:(float)json.optDouble("temp",Double.NaN));
   Intent live=new Intent(c,LiveSceneActivity.class).putExtra("code",code)
       .putExtra("wind",wind).putExtra("temp",w.temperature);
   root.setOnClickPendingIntent(required(c,"id","live_scene_clock"),PendingIntent.getActivity(c,38,
       live,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT));
   SceneEngine.Cat cat=SceneEngine.cat(now);SceneEngine.Light light=SceneEngine.light(now);
   SceneEngine.Action action=CatBehavior.select(cat,now,w,pet);
   boolean night=light==SceneEngine.Light.NIGHT||light==SceneEngine.Light.DEEP_NIGHT;
   String weather=w.weather==SceneEngine.Weather.CLEAR&&night?"night":String.valueOf(w.weather.ordinal());
   String climate=w.cold()?"cold":w.hot()?"heat":w.windy()?"wind":null;
   PowerManager power=(PowerManager)c.getSystemService(Context.POWER_SERVICE);
   int count=power!=null&&power.isPowerSaveMode()?1:16;
   String catPrefix=(alternateSelected(c)?"ac_":"mc_")+cat.ordinal()+"_";
   if(id(c,"drawable",catPrefix+action.ordinal()+"_15")==0)action=SceneEngine.Action.IDLE;
   add(c,root,required(c,"id","cat"),catPrefix+action.ordinal()+"_",count);
   root.setOnClickPendingIntent(required(c,"id","season"),PendingIntent.getActivity(c,37,
       new Intent(c,CatThemeActivity.class),PendingIntent.FLAG_IMMUTABLE));
   add(c,root,required(c,"id","weather_motion"),"mw_"+weather+"_",count);
   int climateView=required(c,"id","climate_motion");
   if(climate==null)root.removeAllViews(climateView);
   else add(c,root,climateView,"mw_"+climate+"_",count);
   add(c,root,required(c,"id","season_motion"),"ms_"+SceneEngine.termIndex(now)+"_",count);
   int sceneBg=id(c,"id","backdrop");
   if(sceneBg!=0){
    int manual=c.getSharedPreferences("mikan",Context.MODE_PRIVATE).getInt("season",-1);
    SceneEngine.Season[] seasons=SceneEngine.Season.values();
    int season=manual>=0&&manual<seasons.length?manual:SceneEngine.season(now).ordinal();
    int bg=id(c,"drawable","bg_"+season+"_"+light.ordinal());
    if(bg!=0)root.setImageViewResource(sceneBg,bg);
   }
   // Original text, click targets, city, forecast, and background remain intact.
  }catch(RuntimeException e){Log.w("MikanMotion","Animation resources unavailable; retain original widget",e);}
 }
 private WidgetMotion(){}
}
