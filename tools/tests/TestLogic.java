package tw.mikan.weather;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Arrays;

/** Plain JVM checks for the pure logic behind the widget. */
public final class TestLogic {
    private static int checks = 0;
    private static int failures = 0;

    private static void check(String label, Object got, Object want) {
        checks++;
        boolean ok = String.valueOf(got).equals(String.valueOf(want));
        if (!ok) {
            failures++;
        }
        System.out.printf("%-4s %-46s got=%s want=%s%n",
                ok ? "PASS" : "FAIL", label, got, want);
    }

    public static void main(String[] args) {
        // --- solar terms: published Taiwan dates for a few anchor years
        check("2025 立春", SolarTerm.dateOf(2025, 2), LocalDate.of(2025, 2, 3));
        check("2025 春分", SolarTerm.dateOf(2025, 5), LocalDate.of(2025, 3, 20));
        check("2025 夏至", SolarTerm.dateOf(2025, 11), LocalDate.of(2025, 6, 21));
        check("2025 冬至", SolarTerm.dateOf(2025, 23), LocalDate.of(2025, 12, 21));
        check("2026 立春", SolarTerm.dateOf(2026, 2), LocalDate.of(2026, 2, 4));
        check("2024 大雪", SolarTerm.dateOf(2024, 22), LocalDate.of(2024, 12, 6));

        // --- which term is "now"
        check("index 2025-12-10 大雪", SolarTerm.NAME[SolarTerm.index(LocalDate.of(2025, 12, 10))], "大雪");
        check("index 2025-12-21 冬至", SolarTerm.NAME[SolarTerm.index(LocalDate.of(2025, 12, 21))], "冬至");
        check("index 2026-01-02 跨年", SolarTerm.NAME[SolarTerm.index(LocalDate.of(2026, 1, 2))], "冬至");
        check("index 2026-01-05 小寒", SolarTerm.NAME[SolarTerm.index(LocalDate.of(2026, 1, 5))], "小寒");
        check("index 2026-07-01 夏至", SolarTerm.NAME[SolarTerm.index(LocalDate.of(2026, 7, 1))], "夏至");

        // --- countdown to the next term
        check("next 2025-12-10", SolarTerm.nextHint(LocalDate.of(2025, 12, 10)), "再 11 天 · 冬至");
        check("next 2025-12-31", SolarTerm.nextHint(LocalDate.of(2025, 12, 31)), "再 5 天 · 小寒");
        check("next 2026-01-01", SolarTerm.nextHint(LocalDate.of(2026, 1, 1)), "再 4 天 · 小寒");
        check("next 2025-12-21 當日", SolarTerm.nextHint(LocalDate.of(2025, 12, 21)), "今日 · 冬至");

        // --- all 24 terms stay inside their month and strictly increase
        boolean ordered = true;
        for (int y = 2024; y <= 2036; y++) {
            LocalDate prev = null;
            for (int k = 0; k < 24; k++) {
                LocalDate d = SolarTerm.dateOf(y, k);
                if (d.getMonthValue() != k / 2 + 1) {
                    ordered = false;
                }
                if (prev != null && !d.isAfter(prev)) {
                    ordered = false;
                }
                prev = d;
            }
        }
        check("24 terms ordered and in-month 2024-2036", ordered, true);

        // --- season buckets
        check("season Apr", SolarTerm.season(LocalDate.of(2026, 4, 2)), 0);
        check("season Jul", SolarTerm.season(LocalDate.of(2026, 7, 2)), 1);
        check("season Oct", SolarTerm.season(LocalDate.of(2026, 10, 2)), 2);
        check("season Jan", SolarTerm.season(LocalDate.of(2026, 1, 2)), 3);

        // --- lighting phases
        check("light 04:59", Lighting.phase(LocalTime.of(4, 59)), Lighting.DEEP);
        check("light 05:00", Lighting.phase(LocalTime.of(5, 0)), Lighting.DAWN);
        check("light 06:30", Lighting.phase(LocalTime.of(6, 30)), Lighting.DAWN);
        check("light 12:00", Lighting.phase(LocalTime.of(12, 0)), Lighting.DAY);
        check("light 17:30", Lighting.phase(LocalTime.of(17, 30)), Lighting.DUSK);
        check("light 19:00", Lighting.phase(LocalTime.of(19, 0)), Lighting.NIGHT);
        check("light 22:30", Lighting.phase(LocalTime.of(22, 30)), Lighting.DEEP);

        // --- weather codes map to the expected layer
        check("code 0 spring backdrop",
                WeatherScene.resolve(0, 0).backdrop == R.drawable.scene_spring, true);
        check("code 0 no particles", WeatherScene.resolve(0, 0).particles.length, 0);
        check("code 3 cloud wash",
                WeatherScene.resolve(3, 1).wash == R.drawable.wash_cloud, true);
        check("code 63 rain", WeatherScene.resolve(63, 2).particles.length, 3);
        check("code 75 snow uses winter",
                WeatherScene.resolve(75, 0).backdrop == R.drawable.scene_winter, true);
        check("code 95 storm", WeatherScene.resolve(95, 1).particles.length, 3);
        check("code 45 fog", WeatherScene.resolve(45, 0).particles.length, 2);
        check("unknown code -1 cloud", WeatherScene.resolve(-1, 3).wash == R.drawable.wash_cloud, true);

        // --- every cat has six animation frames that differ in the right places
        boolean loops = true;
        for (int cat = 0; cat < CatRoster.COUNT; cat++) {
            int[] f = CatArt.loop(cat, false);
            if (f.length != 6 || f[0] == f[2]) {
                loops = false;
            }
            for (int id : f) {
                if (id == 0) {
                    loops = false;
                }
            }
            int[] happy = CatArt.loop(cat, true);
            for (int id : happy) {
                if (id != CatArt.frame(cat, CatRoster.BLINK)) {
                    loops = false;
                }
            }
            if (CatArt.frame(cat, CatRoster.IDLE) == CatArt.frame(cat, CatRoster.SLEEP)) {
                loops = false;
            }
        }
        check("7 cats x 6 frames, happy=blink", loops, true);
        check("loop order", Arrays.toString(CatRoster.LOOP), "[0, 1, 2, 1, 3, 1]");

        // --- emblems are distinct
        boolean emblems = true;
        int[] seen = new int[24];
        for (int k = 0; k < 24; k++) {
            int id = SolarTerm.emblemAt(k);
            if (id == 0 || Arrays.stream(seen).anyMatch(s -> s == id)) {
                emblems = false;
            }
            seen[k] = id;
        }
        check("24 distinct emblems", emblems, true);

        System.out.println();
        System.out.println(checks - failures + "/" + checks + " checks passed");
        if (failures > 0) {
            System.exit(1);
        }
    }
}
