package tw.mikan.weather;

/**
 * Generated from art/cats by tools/prepare_assets.py. Do not edit by hand;
 * every row is one cat and every column is one pose.
 */
final class CatArt {
    static final int ROWS = 7;

    private static final int[][] POSE = {
            {R.drawable.cat_mon_mikan_idle, R.drawable.cat_mon_mikan_breathe, R.drawable.cat_mon_mikan_blink, R.drawable.cat_mon_mikan_sleep, R.drawable.cat_mon_mikan_stretch},
            {R.drawable.cat_tue_yuki_idle, R.drawable.cat_tue_yuki_breathe, R.drawable.cat_tue_yuki_blink, R.drawable.cat_tue_yuki_sleep, R.drawable.cat_tue_yuki_stretch},
            {R.drawable.cat_wed_silver_idle, R.drawable.cat_wed_silver_breathe, R.drawable.cat_wed_silver_blink, R.drawable.cat_wed_silver_sleep, R.drawable.cat_wed_silver_stretch},
            {R.drawable.cat_thu_kuro_idle, R.drawable.cat_thu_kuro_breathe, R.drawable.cat_thu_kuro_blink, R.drawable.cat_thu_kuro_sleep, R.drawable.cat_thu_kuro_stretch},
            {R.drawable.cat_fri_hana_idle, R.drawable.cat_fri_hana_breathe, R.drawable.cat_fri_hana_blink, R.drawable.cat_fri_hana_sleep, R.drawable.cat_fri_hana_stretch},
            {R.drawable.cat_sat_pudding_idle, R.drawable.cat_sat_pudding_breathe, R.drawable.cat_sat_pudding_blink, R.drawable.cat_sat_pudding_sleep, R.drawable.cat_sat_pudding_stretch},
            {R.drawable.cat_sun_chubby_idle, R.drawable.cat_sun_chubby_breathe, R.drawable.cat_sun_chubby_blink, R.drawable.cat_sun_chubby_sleep, R.drawable.cat_sun_chubby_stretch},
    };

    private CatArt() {
    }

    static int[] loop(int cat, boolean happy) {
        int row = Math.floorMod(cat, ROWS);
        int[] order = CatRoster.LOOP;
        int[] out = new int[order.length];
        for (int i = 0; i < order.length; i++) {
            out[i] = POSE[row][happy ? CatRoster.BLINK : order[i]];
        }
        return out;
    }

    static int frame(int cat, int pose) {
        return POSE[Math.floorMod(cat, ROWS)][Math.floorMod(pose, 5)];
    }
}
