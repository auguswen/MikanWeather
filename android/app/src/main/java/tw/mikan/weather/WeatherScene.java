package tw.mikan.weather;

/**
 * Turns a WMO weather code plus the season into a layered sky:
 * seasonal photo backdrop, a colour wash for cloud cover, and a drifting
 * particle layer. Nothing here invents weather the data did not report.
 */
final class WeatherScene {
    private static final int[] BACKDROP = {
            R.drawable.scene_spring, R.drawable.scene_summer,
            R.drawable.scene_autumn, R.drawable.scene_winter
    };

    private static final int[] RAIN = {
            R.drawable.rain_a0, R.drawable.rain_a1, R.drawable.rain_a2
    };
    private static final int[] STORM = {
            R.drawable.storm_a0, R.drawable.storm_a1, R.drawable.storm_a2
    };
    private static final int[] SNOW = {
            R.drawable.snow_a0, R.drawable.snow_a1, R.drawable.snow_a2
    };
    private static final int[] FOG = {
            R.drawable.fog_a0, R.drawable.fog_a1
    };
    private static final int[] NONE = {};

    static final class Scene {
        final int backdrop;
        final int wash;
        final int[] particles;

        Scene(int backdrop, int wash, int[] particles) {
            this.backdrop = backdrop;
            this.wash = wash;
            this.particles = particles;
        }
    }

    private WeatherScene() {
    }

    static Scene resolve(int code, int season) {
        int base = BACKDROP[Math.floorMod(season, 4)];
        if (code < 0) {
            return new Scene(base, R.drawable.wash_cloud, NONE);
        }
        if (code >= 95) {
            return new Scene(base, R.drawable.wash_storm, STORM);
        }
        if (code >= 85) {
            return new Scene(R.drawable.scene_winter, R.drawable.wash_snow, SNOW);
        }
        if (code >= 80) {
            return new Scene(base, R.drawable.wash_rain, RAIN);
        }
        if (code >= 71) {
            return new Scene(R.drawable.scene_winter, R.drawable.wash_snow, SNOW);
        }
        if (code >= 66) {
            return new Scene(R.drawable.scene_winter, R.drawable.wash_rain, RAIN);
        }
        if (code >= 61) {
            return new Scene(base, R.drawable.wash_rain, RAIN);
        }
        if (code >= 51) {
            return new Scene(base, R.drawable.wash_rain, RAIN);
        }
        if (code == 45 || code == 48) {
            return new Scene(base, R.drawable.wash_fog, FOG);
        }
        if (code >= 3) {
            return new Scene(base, R.drawable.wash_cloud, NONE);
        }
        if (code == 2) {
            return new Scene(base, R.drawable.wash_thin, NONE);
        }
        return new Scene(base, R.drawable.wash_clear, NONE);
    }
}
