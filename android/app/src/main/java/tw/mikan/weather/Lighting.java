package tw.mikan.weather;

import java.time.LocalTime;

/** Time-of-day light phases drawn as a translucent gradient over the backdrop. */
final class Lighting {
    static final int DAWN = 0, DAY = 1, DUSK = 2, NIGHT = 3, DEEP = 4;

    private static final int[] OVERLAY = {
            R.drawable.light_dawn, R.drawable.light_day, R.drawable.light_dusk,
            R.drawable.light_night, R.drawable.light_deep
    };
    private static final String[] LABEL = {"清晨", "白天", "黃昏", "夜晚", "深夜"};
    private static final String[] ICON = {"🌅", "☀️", "🌇", "🌙", "🌌"};

    private Lighting() {
    }

    static int phase(LocalTime now) {
        int minute = now.getHour() * 60 + now.getMinute();
        if (minute < 5 * 60 || minute >= 22 * 60 + 30) {
            return DEEP;
        }
        if (minute < 7 * 60) {
            return DAWN;
        }
        if (minute < 16 * 60 + 30) {
            return DAY;
        }
        if (minute < 18 * 60 + 30) {
            return DUSK;
        }
        return NIGHT;
    }

    static int phase() {
        return phase(LocalTime.now(Forecast.TAIPEI));
    }

    static int overlay(int phase) {
        return OVERLAY[phase];
    }

    static String label(int phase) {
        return LABEL[phase];
    }

    static String icon(int phase) {
        return ICON[phase];
    }
}
