package tw.mikan.weather.upgrade;

import android.app.Activity;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.os.Bundle;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;

public final class CatThemeActivity extends Activity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setTitle("橘日氣象 · 貓咪主題");
        LinearLayout screen = new LinearLayout(this);
        screen.setOrientation(LinearLayout.VERTICAL);
        int padding = Math.round(20 * getResources().getDisplayMetrics().density);
        screen.setPadding(padding, padding, padding, padding);
        RadioGroup choices = new RadioGroup(this);
        RadioButton classic = button("原有七隻貓咪");
        RadioButton alternate = button("第二套貓咪");
        choices.addView(classic);
        choices.addView(alternate);
        alternate.setEnabled(WidgetMotion.hasAlternate(this));
        choices.check(WidgetMotion.alternateSelected(this) ? alternate.getId() : classic.getId());
        choices.setOnCheckedChangeListener((group, checked) -> {
            getSharedPreferences("mikan", Context.MODE_PRIVATE).edit()
                .putBoolean("alternate_cats", checked == alternate.getId()).apply();
            ComponentName widget = new ComponentName(getPackageName(), "tw.mikan.weather.CatWidget");
            int[] ids = AppWidgetManager.getInstance(this).getAppWidgetIds(widget);
            if (ids.length > 0) {
                sendBroadcast(new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE).setComponent(widget)
                    .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids));
            }
        });
        screen.addView(choices);
        setContentView(screen);
    }

    private RadioButton button(String label) {
        RadioButton button = new RadioButton(this);
        button.setId(android.view.View.generateViewId());
        button.setText(label);
        return button;
    }
}
