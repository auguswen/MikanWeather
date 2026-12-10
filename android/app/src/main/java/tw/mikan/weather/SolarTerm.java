package tw.mikan.weather;

import java.time.LocalDate;

/**
 * The 24 solar terms, dated in Asia/Taipei.
 *
 * The dates are precomputed from the apparent solar longitude (Meeus, low
 * precision) for 2024-2036, so the widget never has to do astronomy on the
 * home screen. A solar term is a decoration of the calendar, never a claim
 * about the weather outside.
 */
final class SolarTerm {
    static final String[] NAME = {
            "小寒", "大寒", "立春", "雨水", "驚蟄", "春分",
            "清明", "穀雨", "立夏", "小滿", "芒種", "夏至",
            "小暑", "大暑", "立秋", "處暑", "白露", "秋分",
            "寒露", "霜降", "立冬", "小雪", "大雪", "冬至"
    };

    private static final int FIRST_YEAR = 2024;
    private static final String[] TABLE = {
            "2024:062004190520041905200521062207220722082307220621",
            "2025:052003180520042005210521072207230723082307220721",
            "2026:052004180520052005210521072307230723082307220722",
            "2027:052004190621052006210621072308230823082307220722",
            "2028:062004190520041905200521062207220722082307220621",
            "2029:052003180520042005210521072207230723082307220721",
            "2030:052004180520052005210521072307230723082307220722",
            "2031:052004190621052006210621072308230823082307220722",
            "2032:062004190520041905200521062207220722082307220621",
            "2033:052003180520042005210521072207230723082307220721",
            "2034:052004180520052005210521072307230723082307220722",
            "2035:052004190621052006210621072308230823082307220722",
            "2036:062004190520041905200521062207220722082307220621"
    };

    private static final int[][] DAYS = build();
    private static final int[] EMBLEM = {
            R.drawable.solar_xiaohan, R.drawable.solar_dahan, R.drawable.solar_lichun,
            R.drawable.solar_yushui, R.drawable.solar_jingzhe, R.drawable.solar_chunfen,
            R.drawable.solar_qingming, R.drawable.solar_guyu, R.drawable.solar_lixia,
            R.drawable.solar_xiaoman, R.drawable.solar_mangzhong, R.drawable.solar_xiazhi,
            R.drawable.solar_xiaoshu, R.drawable.solar_dashu, R.drawable.solar_liqiu,
            R.drawable.solar_chushu, R.drawable.solar_bailu, R.drawable.solar_qiufen,
            R.drawable.solar_hanlu, R.drawable.solar_shuangjiang, R.drawable.solar_lidong,
            R.drawable.solar_xiaoxue, R.drawable.solar_daxue, R.drawable.solar_dongzhi
    };

    private SolarTerm() {
    }

    private static int[][] build() {
        int[][] out = new int[TABLE.length][24];
        for (int i = 0; i < TABLE.length; i++) {
            String row = TABLE[i].substring(5);
            for (int k = 0; k < 24; k++) {
                out[i][k] = Integer.parseInt(row.substring(k * 2, k * 2 + 2));
            }
        }
        return out;
    }

    /** Month (1-12) of the term at this index; two terms share every month. */
    private static int monthOf(int index) {
        return index / 2 + 1;
    }

    static LocalDate dateOf(int year, int index) {
        int row = Math.max(0, Math.min(DAYS.length - 1, year - FIRST_YEAR));
        int day = DAYS[row][index];
        return LocalDate.of(year, monthOf(index), day);
    }

    /**
     * Index of the latest term already reached on this date. All 24 terms fall
     * inside one calendar year in ascending order, so this is a plain scan; a
     * date before 小寒 still belongs to last year's 冬至.
     */
    static int index(LocalDate date) {
        int best = -1;
        for (int k = 0; k < 24; k++) {
            if (!dateOf(date.getYear(), k).isAfter(date)) {
                best = k;
            }
        }
        return best < 0 ? 23 : best;
    }

    static LocalDate currentStart(LocalDate date) {
        int k = index(date);
        int year = date.getYear();
        if (k == 23 && dateOf(year, 23).isAfter(date)) {
            year -= 1;
        }
        return dateOf(year, k);
    }

    static LocalDate nextStart(LocalDate date) {
        int k = index(date);
        if (k == 23) {
            /* k==23 means either late December, or early January before 小寒 */
            if (dateOf(date.getYear(), 23).isAfter(date)) {
                return dateOf(date.getYear(), 0);
            }
            return dateOf(date.getYear() + 1, 0);
        }
        return dateOf(date.getYear(), k + 1);
    }

    static String name(LocalDate date) {
        return NAME[index(date)];
    }

    static int emblem(LocalDate date) {
        return EMBLEM[index(date)];
    }

    static int emblemAt(int index) {
        return EMBLEM[Math.floorMod(index, 24)];
    }

    /** e.g. "再 3 天 · 立春" */
    static String nextHint(LocalDate date) {
        if (currentStart(date).isEqual(date)) {
            return "今日 · " + name(date);
        }
        LocalDate next = nextStart(date);
        long days = java.time.temporal.ChronoUnit.DAYS.between(date, next);
        return "再 " + days + " 天 · " + name(next);
    }

    /** 0=spring 1=summer 2=autumn 3=winter, matching the scene art. */
    static int season(LocalDate date) {
        int m = date.getMonthValue();
        if (m >= 3 && m <= 5) {
            return 0;
        }
        if (m >= 6 && m <= 8) {
            return 1;
        }
        if (m >= 9 && m <= 11) {
            return 2;
        }
        return 3;
    }
}
