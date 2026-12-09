package tw.mikan.weather.upgrade;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.content.Intent;
import android.os.PowerManager;
import android.os.Build;
import android.util.Log;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import org.json.JSONObject;

/** Builds resource-only clips. The launcher owns playback without per-frame IPC. */
public final class WidgetMotion {
    private static final int BASE_FRAMES = 8;
    private static final int SMOOTH_FRAMES = 12;

    private WidgetMotion() {}

    private static int id(Context context, String type, String name) {
        int found = context.getResources().getIdentifier(name, type, context.getPackageName());
        return found != 0 ? found : context.getResources().getIdentifier(name, type, "tw.mikan.weather");
    }

    private static int required(Context context, String type, String name) {
        int result = id(context, type, name);
        if (result == 0) throw new IllegalStateException("Missing " + type + "/" + name);
        return result;
    }

    private static void clip(Context context, RemoteViews root, String targetName,
                             String prefix, int count, int sourceFrames, int interval) {
        int target = required(context, "id", targetName);
        int[] frames = new int[count];
        for (int i = 0; i < count; i++) frames[i] = required(context, "drawable", prefix + i * sourceFrames / count);
        root.removeAllViews(target);
        root.setInt(target,"setFlipInterval",interval);
        int layout = required(context, "layout", "motion_frame");
        int image = required(context, "id", "motion_image");
        for (int frameId : frames) {
            RemoteViews frame = new RemoteViews(context.getPackageName(), layout);
            frame.setImageViewResource(image, frameId);
            root.addView(target, frame);
        }
        if (count > 0) root.setDisplayedChild(target, 0);
    }

    private static void backdrop(Context context, RemoteViews root, int resource, boolean saver) {
        if (resource == 0) return;
        int original = required(context, "id", "backdrop");
        int animated = required(context, "id", "far_scene_motion");
        root.removeAllViews(animated);
        root.setViewVisibility(original, saver ? View.VISIBLE : View.GONE);
        if (saver) {
            root.setImageViewResource(original, resource);
            return;
        }
        int image = required(context, "id", "motion_image");
        int layout = required(context, "layout", "parallax_photo");
        int inset = Math.max(2, Math.round(4 * context.getResources().getDisplayMetrics().density));
        for (int i = 0; i < BASE_FRAMES; i++) {
            RemoteViews frame = new RemoteViews(context.getPackageName(), layout);
            int offset = (int)Math.round(inset * Math.sin(i * 2 * Math.PI / BASE_FRAMES));
            frame.setImageViewResource(image, resource);
            frame.setViewPadding(image, inset + offset, 0, inset - offset, 0);
            root.addView(animated, frame);
        }
        root.setDisplayedChild(animated, 0);
    }

    static boolean hasAlternate(Context context) {
        for(int cat=0;cat<7;cat++){
            for(int action:new int[]{0,1,7,12,16}){
                for(int frame=0;frame<16;frame++){
                    if(id(context,"drawable","ac_"+cat+"_"+action+"_"+frame)==0)return false;
                }
            }
        }
        return true;
    }

    static boolean alternateSelected(Context context) {
        return hasAlternate(context) && context.getSharedPreferences("mikan", Context.MODE_PRIVATE)
            .getBoolean("alternate_cats", true);
    }

    private static boolean quiet(PowerManager power) {
        return power!=null && (power.isPowerSaveMode() || (Build.VERSION.SDK_INT>=29
            && power.getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_SEVERE));
    }

    public static int layout(Context context, int original) {
        PowerManager power=context.getSystemService(PowerManager.class);
        int quietLayout=quiet(power)?id(context,"layout","widget_quiet"):0;
        return quietLayout!=0?quietLayout:original;
    }

    private static void flipClock(Context context, RemoteViews root, ZonedDateTime time) {
        ZonedDateTime previous=time.minusMinutes(1);
        flipLabel(context,root,"time",DateTimeFormatter.ofPattern("HH:mm",Locale.getDefault()).format(previous));
        if (FlipClock.dateChanged(time)) {
            flipLabel(context,root,"date",
                DateTimeFormatter.ofPattern("M月d日 EEE",Locale.getDefault()).format(previous));
        }
    }

    private static void flipLabel(Context context, RemoteViews root, String kind, String previous) {
        int target=required(context,"id","widget_flip_"+kind);
        root.setTextViewText(required(context,"id","widget_previous_"+kind),previous);
        root.setDisplayedChild(target,1);
        root.setDisplayedChild(target,0);
    }

    private static void sizeLabels(Context context,RemoteViews root,int widgetId) {
        int width=AppWidgetManager.getInstance(context).getAppWidgetOptions(widgetId)
            .getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,210);
        float scale=Math.max(.83f,Math.min(1.2f,width/210f));
        String[] views={"live_scene_clock","widget_previous_time","widget_live_date",
            "widget_previous_date","temperature","condition","city","range","season"};
        int[] sizes={20,20,9,9,19,9,9,8,9};
        for(int i=0;i<views.length;i++){
            root.setTextViewTextSize(required(context,"id",views[i]),TypedValue.COMPLEX_UNIT_SP,sizes[i]*scale);
        }
    }

    public static void apply(Context context, RemoteViews root, JSONObject json, boolean pet, int widgetId) {
        try {
            ZonedDateTime now = ZonedDateTime.now();
            sizeLabels(context,root,widgetId);
            int code = json == null ? -1 : json.optInt("code", -1);
            float wind = json == null ? Float.NaN : (float)(json.optDouble("wind", Double.NaN) / 3.6);
            SceneEngine.Climate climate = new SceneEngine.Climate(code, wind,
                json == null ? Float.NaN : (float)json.optDouble("temp", Double.NaN));
            int city=context.getSharedPreferences("mikan",Context.MODE_PRIVATE).getInt("city",0);
            Intent live = new Intent(context, LiveSceneActivity.class).putExtra("code", code)
                .putExtra("wind", wind).putExtra("temp", climate.temperature).putExtra("city",city);
            root.setOnClickPendingIntent(required(context, "id", "live_scene_clock"),
                PendingIntent.getActivity(context, 38, live,
                    PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT));
            root.setOnClickPendingIntent(required(context, "id", "season"), PendingIntent.getActivity(
                context, 37, new Intent(context, CatThemeActivity.class), PendingIntent.FLAG_IMMUTABLE));

            PowerManager power = context.getSystemService(PowerManager.class);
            boolean saver = quiet(power);
            if (!saver && FlipClock.widgetTransition(now)) flipClock(context,root,now);
            boolean moderate=power!=null && Build.VERSION.SDK_INT>=29
                && power.getCurrentThermalStatus()>=PowerManager.THERMAL_STATUS_MODERATE;
            int count=saver?1:moderate?BASE_FRAMES:SMOOTH_FRAMES;
            int interval=count==SMOOTH_FRAMES?167:250;
            SceneEngine.Cat cat = SceneEngine.cat(now);
            SceneEngine.Action action = CatBehavior.select(cat, now, climate, pet);
            String catPrefix = (alternateSelected(context) ? "ac_" : "mc_") + cat.ordinal() + "_";
            if (id(context, "drawable", catPrefix + action.ordinal() + "_15") == 0) {
                action = SceneEngine.Action.IDLE;
            }
            clip(context, root, "cat", catPrefix + action.ordinal() + "_", count, 16, interval);

            SceneEngine.Light light = Sunlight.lightingAt(city,now).state;
            boolean night = light == SceneEngine.Light.NIGHT || light == SceneEngine.Light.DEEP_NIGHT;
            String weather = climate.weather == SceneEngine.Weather.CLEAR && night
                ? "night" : String.valueOf(climate.weather.ordinal());
            String thermal=climate.cold()?"cold":climate.hot()?"heat":null;
            if(climate.windy())thermal=thermal==null?"wind":thermal+"_wind";
            int effects=saver?0:count;
            clip(context, root, "weather_motion", "mw_" + weather + "_",
                climate.weather == SceneEngine.Weather.UNKNOWN ? 0 : effects, 16, interval);
            clip(context, root, "climate_motion", "mw_" + thermal + "_", thermal == null ? 0 : effects, 16, interval);
            clip(context, root, "season_motion", "ms_" + SceneEngine.termIndex(now) + "_", saver?1:BASE_FRAMES, 16, 250);

            int manual = context.getSharedPreferences("mikan", Context.MODE_PRIVATE).getInt("season", -1);
            int season = manual >= 0 && manual < SceneEngine.Season.values().length
                ? manual : SceneEngine.season(now).ordinal();
            SeasonScene.Transition change=SeasonScene.transition(SceneEngine.solarLongitude(now));
            int base=manual>=0 && manual<SceneEngine.Season.values().length?season:change.from.ordinal();
            int overlay=required(context,"id","season_dissolve");
            int next=id(context,"drawable","bg_"+change.to.ordinal()+"_"+light.ordinal());
            boolean dissolve=base!=change.to.ordinal() && change.mix>0 && next!=0
                && !(manual>=0 && manual<SceneEngine.Season.values().length);
            root.setViewVisibility(overlay,dissolve?View.VISIBLE:View.GONE);
            if(dissolve){
                root.setImageViewResource(overlay,next);
                root.setInt(overlay,"setImageAlpha",Math.round(255*change.mix));
            }
            int termArt=manual<0?id(context,"drawable","bt_"+SceneEngine.termIndex(now)+"_"+light.ordinal()):0;
            if(termArt!=0){
                root.setViewVisibility(overlay,View.GONE);
                backdrop(context,root,termArt,saver);
            }else{
                backdrop(context, root, id(context,"drawable","bg_"+base+"_"+light.ordinal()), saver);
            }
            clip(context, root, "mid_scene_motion", "pm_" + season + "_", saver?0:BASE_FRAMES, 8, 250);
            clip(context, root, "near_scene_motion", "pf_" + season + "_", saver?0:BASE_FRAMES, 8, 250);
        } catch (RuntimeException error) {
            Log.w("MikanMotion", "Animation resources unavailable; retain original widget", error);
        }
    }
}
