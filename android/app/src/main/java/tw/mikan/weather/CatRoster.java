package tw.mikan.weather;

import android.content.Context;

import java.time.LocalDate;
import java.time.temporal.WeekFields;
import java.util.Locale;

/**
 * The seven resident cats. One cat takes care of the widget for a whole ISO week,
 * then hands over to the next one in line.
 */
final class CatRoster {
    static final int COUNT = 7;

    static final String[] ID = {
            "mon_mikan", "tue_yuki", "wed_silver", "thu_kuro",
            "fri_hana", "sat_pudding", "sun_chubby"
    };
    static final String[] NAME = {
            "橘太郎", "雪莉", "阿銀", "小黑", "花花", "布丁", "胖胖"
    };
    static final String[] TRAIT = {
            "週一值班 · 最愛曬太陽的橘色小太陽",
            "週二值班 · 怕冷又愛撒嬌的長毛雪球",
            "週三值班 · 慢半拍但很可靠的銀灰管家",
            "週四值班 · 半夜巡邏的小黑探險家",
            "週五值班 · 戴著小花的三花開心果",
            "週六值班 · 優雅挑食的暹羅小公主",
            "週日值班 · 只想睡覺的圓滾滾胖子"
    };

    /* pose slots, kept in the same order as CatArt.POSE */
    static final int IDLE = 0, BREATHE = 1, BLINK = 2, SLEEP = 3, STRETCH = 4;

    /* one breathing loop: settle, breathe, blink, breathe, doze, breathe */
    static final int[] LOOP = {IDLE, BREATHE, BLINK, BREATHE, SLEEP, BREATHE};

    private CatRoster() {
    }

    static int active(Context c) {
        int manual = Store.prefs(c).getInt("cat", -1);
        if (manual >= 0 && manual < COUNT) {
            return manual;
        }
        int week = LocalDate.now(Forecast.TAIPEI)
                .get(WeekFields.ISO.weekOfWeekBasedYear());
        return Math.floorMod(week - 1, COUNT);
    }

    static String name(int cat) {
        return NAME[Math.floorMod(cat, COUNT)];
    }

    static String trait(int cat) {
        return TRAIT[Math.floorMod(cat, COUNT)];
    }
}
