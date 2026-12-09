package tw.mikan.weather.upgrade;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.os.Bundle;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.View;
import java.time.ZonedDateTime;

/** Opens from the widget clock. The launcher itself keeps its native TextClock. */
public final class LiveSceneActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        Intent input = getIntent();
        SceneEngine.Climate climate = new SceneEngine.Climate(input.getIntExtra("code", -1),
            input.getFloatExtra("wind", Float.NaN), input.getFloatExtra("temp", Float.NaN));
        setContentView(new Scene(this, climate, input.getIntExtra("city",-1)));
    }

    private static final class Scene extends View {
        private final SceneEngine engine = new SceneEngine(SystemClock.elapsedRealtime());
        private final SceneEngine.Climate climate;
        private final PowerManager power;
        private final int city;
        private long previous;
        private double seconds;
        private long gradeSecond=Long.MIN_VALUE;
        private Lighting lighting;
        private SeasonScene.TermOverlay term;
        private SeasonScene season;

        Scene(Context context, SceneEngine.Climate climate, int city) {
            super(context);
            this.climate = climate;
            this.city = city;
            power = context.getSystemService(PowerManager.class);
            setContentDescription("即時翻頁時鐘與天氣場景，點選可與貓咪互動");
            setOnClickListener(view -> {
                engine.pet(ZonedDateTime.now());
                invalidate();
            });
        }

        @Override public void onWindowFocusChanged(boolean focused) {
            super.onWindowFocusChanged(focused);
            previous = 0;
            if (focused) invalidate();
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (getWidth() <= 0 || getHeight() <= 0) return;
            ZonedDateTime now = ZonedDateTime.now();
            long epochSecond=now.toEpochSecond();
            if(gradeSecond!=epochSecond){
                gradeSecond=epochSecond;
                lighting=Sunlight.lightingAt(city,now);
                double longitude=SceneEngine.solarLongitude(now);
                term=SeasonScene.atmosphere(longitude);
                season=SeasonScene.transition(longitude).palette();
            }
            long elapsed = SystemClock.elapsedRealtime();
            boolean saver = power != null && power.isPowerSaveMode();
            float delta = previous == 0 || saver ? 0 : Math.min(.1f, (elapsed - previous) / 1000f);
            previous = elapsed;
            seconds += delta;
            canvas.drawColor(0xff15232d);
            float scale = Math.min(getWidth() / 1000f, getHeight() / 360f);
            canvas.save();
            canvas.translate((getWidth() - 1000 * scale) * .5f, (getHeight() - 360 * scale) * .5f);
            canvas.scale(scale, scale);
            canvas.clipRect(0, 0, 1000, 360);
            String temperature = Float.isFinite(climate.temperature) ? Math.round(climate.temperature) + "°C" : "—";
            ScenePainter.draw(new AndroidSceneSurface(canvas), engine.tick(now, climate, delta), climate,
                FlipClock.at(saver ? now.withSecond(1) : now), seconds, "橘日氣象", temperature, "", lighting, term, season);
            canvas.restore();
            if (isAttachedToWindow() && isShown() && hasWindowFocus()) postInvalidateDelayed(saver ? 1000 : 42);
        }
    }
}
