package tw.mikan.weather;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.icu.util.Calendar;
import android.icu.util.ChineseCalendar;
import android.icu.util.TimeZone;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.widget.RemoteViews;

import org.json.JSONArray;
import org.json.JSONObject;

import java.time.LocalDate;
import java.time.LocalDateTime;

public final class CatWidget extends AppWidgetProvider {
    static final String PET = "tw.mikan.weather.PET";

    private static final int[] CAT_SLOTS = {
            R.id.cat1, R.id.cat2, R.id.cat3, R.id.cat4, R.id.cat5, R.id.cat6
    };
    private static final int[] WEATHER_SLOTS = {
            R.id.weather1, R.id.weather2, R.id.weather3
    };

    static int season(Context c) {
        int manual = Store.prefs(c).getInt("season", -1);
        if (manual >= 0 && manual < 4) {
            return manual;
        }
        return SolarTerm.season(LocalDate.now(Forecast.TAIPEI));
    }

    static String festival(long millis) {
        ChineseCalendar date = new ChineseCalendar(TimeZone.getTimeZone("Asia/Taipei"));
        date.setTimeInMillis(millis);
        int month = date.get(Calendar.MONTH) + 1, day = date.get(Calendar.DAY_OF_MONTH);
        boolean leap = date.get(Calendar.IS_LEAP_MONTH) != 0;
        date.add(Calendar.DAY_OF_MONTH, 1);
        if (date.get(Calendar.MONTH) == 0 && date.get(Calendar.DAY_OF_MONTH) == 1
                && date.get(Calendar.IS_LEAP_MONTH) == 0) {
            return "🏮 除夕";
        }
        if (leap) {
            return "";
        }
        if (month == 1 && day <= 5) {
            return "🏮 春節";
        }
        if (month == 1 && day == 15) {
            return "🏮 元宵節";
        }
        if (month == 5 && day == 5) {
            return "🎋 端午節";
        }
        if (month == 7 && day == 7) {
            return "✨ 七夕";
        }
        if (month == 8 && day == 15) {
            return "🌕 中秋節";
        }
        return "";
    }

    private static void bindParticles(RemoteViews v, int[] frames) {
        if (frames == null || frames.length == 0) {
            v.setViewVisibility(R.id.weather, View.GONE);
            return;
        }
        v.setViewVisibility(R.id.weather, View.VISIBLE);
        for (int i = 0; i < WEATHER_SLOTS.length; i++) {
            v.setImageViewResource(WEATHER_SLOTS[i], frames[i % frames.length]);
        }
    }

    static RemoteViews views(Context c, int id, boolean pet) {
        int city = Store.city(c);
        String source = Store.chosen(c, city);
        JSONObject f = Store.get(c, city, source);
        JSONArray days = f.optJSONArray("days");
        JSONObject today = days == null ? null : days.optJSONObject(0);
        int code = f.optInt("code", -1);

        LocalDate day = LocalDate.now(Forecast.TAIPEI);
        LocalDateTime moment = LocalDateTime.now(Forecast.TAIPEI);
        int season = season(c);
        int light = Lighting.phase(moment.toLocalTime());
        int cat = CatRoster.active(c);
        WeatherScene.Scene scene = WeatherScene.resolve(code, season);
        String holiday = Store.prefs(c).getBoolean("festival", true)
                ? festival(System.currentTimeMillis()) : "";

        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        v.setImageViewResource(R.id.backdrop, scene.backdrop);
        v.setImageViewResource(R.id.wash, scene.wash);
        v.setImageViewResource(R.id.light, Lighting.overlay(light));
        bindParticles(v, scene.particles);

        int[] frames = CatArt.loop(cat, pet);
        for (int i = 0; i < CAT_SLOTS.length; i++) {
            v.setImageViewResource(CAT_SLOTS[i], frames[i % frames.length]);
        }

        v.setTextViewText(R.id.city, Forecast.NAMES[city] + " ▼");
        v.setTextViewText(R.id.temperature,
                f.has("temp") ? Store.degree(f, "temp") + "C" : "—°");
        v.setTextViewText(R.id.condition, f.has("temp") ? Forecast.description(code)
                : f.optBoolean("failed") ? "暫無資料" : "等待更新");
        v.setTextViewText(R.id.range, today == null ? ""
                : "高 " + Store.degree(today, "hi") + "   低 " + Store.degree(today, "lo"));
        v.setTextViewText(R.id.stamp, Store.stamp(f, source));
        v.setTextViewText(R.id.season, pet ? "♥ 呼嚕～" : holiday.isEmpty()
                ? SolarTerm.name(day) : holiday);
        v.setTextViewText(R.id.hint, pet ? CatRoster.name(cat) : SolarTerm.nextHint(day));
        v.setViewVisibility(R.id.term, pet ? View.GONE : View.VISIBLE);
        v.setImageViewResource(R.id.term, SolarTerm.emblem(day));

        int flags = PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT;
        Intent details = new Intent(c, WeatherActivity.class)
                .setAction("tw.mikan.weather.DETAILS");
        Intent cities = new Intent(c, WeatherActivity.class)
                .setAction(WeatherActivity.PICK_CITY);
        v.setOnClickPendingIntent(R.id.card, PendingIntent.getActivity(c, 0, details, flags));
        v.setOnClickPendingIntent(R.id.details, PendingIntent.getActivity(c, 0, details, flags));
        v.setOnClickPendingIntent(R.id.city, PendingIntent.getActivity(c, 1, cities, flags));
        Intent touch = new Intent(c, CatWidget.class).setAction(PET)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id);
        v.setOnClickPendingIntent(R.id.cat, PendingIntent.getBroadcast(c, id, touch, flags));
        return v;
    }

    static void drawAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        for (int id : m.getAppWidgetIds(new ComponentName(c, CatWidget.class))) {
            m.updateAppWidget(id, views(c, id, false));
        }
    }

    @Override
    public void onUpdate(Context c, AppWidgetManager manager, int[] ids) {
        for (int id : ids) {
            manager.updateAppWidget(id, views(c, id, false));
        }
        WeatherJob.request(c, false);
    }

    @Override
    public void onReceive(Context c, Intent intent) {
        if (!PET.equals(intent.getAction())) {
            super.onReceive(c, intent);
            return;
        }
        int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, -1);
        if (id < 0) {
            return;
        }
        AppWidgetManager manager = AppWidgetManager.getInstance(c);
        manager.updateAppWidget(id, views(c, id, true));
        PendingResult pending = goAsync();
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            try {
                manager.updateAppWidget(id, views(c, id, false));
            } finally {
                pending.finish();
            }
        }, 1700);
    }
}
