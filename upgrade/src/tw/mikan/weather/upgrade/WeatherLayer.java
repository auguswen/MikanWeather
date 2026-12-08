package tw.mikan.weather.upgrade;

/**
 * Deterministic, allocation-light weather particle sampling. Coordinates are normalised 0..1 and
 * time is seconds. Two entry points are provided:
 *
 * <ul>
 *   <li>{@link #sample} keeps the original flat particle set (used by existing regression tests and
 *       the compact sprite-atlas builder).</li>
 *   <li>{@link #sampleLayered} returns a back and front sub-pass so the renderer can place weather on
 *       both sides of the cat and produce depth-correct 2.5D effects.</li>
 * </ul>
 */
public final class WeatherLayer {
    public enum Kind {
        RAIN, SNOW, LEAF, PETAL, FOG, CLOUD, HEAT, STAR,
        /* v2.2 additions for the layered 2.5D scene */
        SPLASH, RIPPLE, WIND, FROST, MIST, GLOW
    }

    public static final class Particle {
        public final Kind kind;
        public final float x, y, length, opacity, angle;
        /** 0 = far/back, 1 = near/front. Default 0.5 preserves legacy behaviour. */
        public final float depth;

        Particle(Kind kind, float x, float y, float length, float opacity, float angle) {
            this(kind, x, y, length, opacity, angle, 0.5f);
        }

        Particle(Kind kind, float x, float y, float length, float opacity, float angle, float depth) {
            this.kind = kind;
            this.x = x;
            this.y = y;
            this.length = length;
            this.opacity = opacity;
            this.angle = angle;
            this.depth = depth;
        }
    }

    /** Back and front sub-passes for layer 6 (weather FX). */
    public static final class Partition {
        public final Particle[] back;
        public final Particle[] front;

        Partition(Particle[] back, Particle[] front) {
            this.back = back;
            this.front = front;
        }

        public int total() {
            return back.length + front.length;
        }
    }

    static float unit(double n) {
        return (float) (n - Math.floor(n));
    }

    static float hash(int i, int k) {
        long n = (i + 1) * 0x9e3779b97f4a7c15L + (k + 1) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
        n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
        return (float) ((n ^ (n >>> 31)) >>> 40) / 16777216f;
    }

    private static Particle p(Kind kind, float x, float y, float length, float opacity, float angle) {
        return new Particle(kind, x, y, length, opacity, angle);
    }

    private static Particle pd(Kind kind, float x, float y, float length, float opacity,
                               float angle, float depth) {
        return new Particle(kind, x, y, length, opacity, angle, depth);
    }

    /** Original flat particle set. Kept byte-for-byte compatible with the existing test suite. */
    public static Particle[] sample(SceneEngine.Climate w, SceneEngine.Season season,
                                    SceneEngine.Light light, double seconds) {
        if (!Double.isFinite(seconds)) throw new IllegalArgumentException("invalid time");
        java.util.ArrayList<Particle> out = new java.util.ArrayList<>();
        float wind = Float.isFinite(w.wind) ? Math.min(1, w.wind / 20) : 0;
        int n = w.particles();
        boolean snow = w.weather == SceneEngine.Weather.SNOW;
        for (int i = 0; i < n; i++) {
            float speed = snow ? .09f + .13f * hash(i, 4) : .7f + .7f * hash(i, 4);
            float x = unit(hash(i, 1) + seconds * (.02 + wind * .22) + (snow ? .02 * Math.sin(seconds + i) : 0));
            float y = unit(hash(i, 2) + seconds * speed);
            out.add(new Particle(snow ? Kind.SNOW : Kind.RAIN, x, y,
                    snow ? .007f : .025f + .02f * hash(i, 3), .45f + .45f * hash(i, 5), wind * 35));
        }
        if (w.weather == SceneEngine.Weather.FOG)
            for (int i = 0; i < 6; i++)
                out.add(new Particle(Kind.FOG, unit(hash(i, 2) + seconds * .012), .15f + hash(i, 3) * .65f, .55f, .16f, 0));
        if (w.weather == SceneEngine.Weather.CLOUD || w.weather == SceneEngine.Weather.OVERCAST || w.weather == SceneEngine.Weather.CLEAR)
            for (int i = 0; i < 4; i++)
                out.add(new Particle(Kind.CLOUD, unit(hash(i, 1) + seconds * (.009 + wind * .04)), .08f + hash(i, 2) * .2f, .38f, .13f, 0));
        if (season == SceneEngine.Season.SPRING || season == SceneEngine.Season.AUTUMN)
            for (int i = 0; i < 10; i++)
                out.add(new Particle(season == SceneEngine.Season.SPRING ? Kind.PETAL : Kind.LEAF, unit(hash(i, 1) + seconds * (.025 + wind * .12)), unit(hash(i, 2) + seconds * .07), .012f, .75f, unit(seconds * .2 + hash(i, 3)) * 360));
        if (w.hot())
            for (int i = 0; i < 5; i++)
                out.add(new Particle(Kind.HEAT, unit(hash(i, 1) + seconds * .008), .75f + hash(i, 2) * .2f, .18f, .1f, 0));
        if ((light == SceneEngine.Light.NIGHT || light == SceneEngine.Light.DEEP_NIGHT) && w.weather == SceneEngine.Weather.CLEAR)
            for (int i = 0; i < 20; i++)
                out.add(new Particle(Kind.STAR, hash(i, 1), hash(i, 2) * .45f, .003f, .4f + .3f * (float) Math.sin(seconds * 1.2 + i), 0));
        return out.toArray(new Particle[0]);
    }

    /**
     * Depth-aware weather sampling for the layered renderer. Returns particles already split into a
     * far sub-pass (drawn before the cat) and a near sub-pass (drawn in front of the cat and the
     * foreground occluders). Effects are driven by observed weather, wind, temperature and light,
     * never by the solar term (subsection 6 forbids implying observed precipitation from a term).
     */
    public static Partition sampleLayered(SceneEngine.Climate w, SceneEngine.Season season,
                                          SceneEngine.Light light, double seconds) {
        if (!Double.isFinite(seconds)) throw new IllegalArgumentException("invalid time");
        java.util.ArrayList<Particle> back = new java.util.ArrayList<>();
        java.util.ArrayList<Particle> front = new java.util.ArrayList<>();
        float wind = Float.isFinite(w.wind) ? Math.min(1, w.wind / 20) : 0;
        SceneEngine.Weather weather = w.weather;
        boolean snow = weather == SceneEngine.Weather.SNOW;
        boolean rain = weather == SceneEngine.Weather.DRIZZLE || weather == SceneEngine.Weather.RAIN
                || weather == SceneEngine.Weather.HEAVY_RAIN || weather == SceneEngine.Weather.THUNDER;
        boolean heavy = weather == SceneEngine.Weather.HEAVY_RAIN || weather == SceneEngine.Weather.THUNDER;

        int n = w.particles();
        for (int i = 0; i < n; i++) {
            float speed = snow ? .09f + .13f * hash(i, 4) : .75f + .8f * hash(i, 4);
            float x = unit(hash(i, 1) + seconds * (.02 + wind * .22) + (snow ? .025 * Math.sin(seconds + i) : 0));
            float y = unit(hash(i, 2) + seconds * speed);
            Particle particle = snow
                    ? pd(Kind.SNOW, x, y, .006f + .004f * hash(i, 3), .5f + .45f * hash(i, 5), 0, hash(i, 6))
                    : pd(Kind.RAIN, x, y, .03f + .028f * hash(i, 3), .4f + .5f * hash(i, 5), wind * 35, hash(i, 6));
            if (hash(i, 7) < .55f) back.add(particle);
            else front.add(particle);
        }

        if (rain) {
            int splashes = heavy ? 14 : 8;
            for (int i = 0; i < splashes; i++) {
                float x = unit(hash(i, 11) + seconds * (.05 + wind * .25));
                float y = .80f + .18f * hash(i, 12);
                float life = unit(hash(i, 13) + seconds * (heavy ? 2.4f : 1.6f));
                float size = .006f + .02f * life;
                front.add(pd(Kind.SPLASH, x, y, size, (1 - life) * (heavy ? .7f : .5f), 0, .82f + .15f * hash(i, 14)));
            }
            int ripples = heavy ? 10 : 6;
            for (int i = 0; i < ripples; i++) {
                float x = unit(hash(i, 21) + seconds * .01);
                float y = .84f + .14f * hash(i, 22);
                float life = unit(hash(i, 23) + seconds * 1.1f);
                front.add(pd(Kind.RIPPLE, x, y, .02f + .07f * life, (1 - life) * .55f, 0, .78f + .15f * hash(i, 24)));
            }
        }

        if (weather == SceneEngine.Weather.FOG) {
            for (int i = 0; i < 9; i++) {
                float y = .12f + .72f * hash(i, 33);
                Particle mist = pd(Kind.MIST, unit(hash(i, 31) + seconds * (.008 + wind * .05)), y,
                        .5f + .4f * hash(i, 32), .14f + .12f * hash(i, 34), 0, hash(i, 35));
                if (y < .45f) back.add(mist);
                else front.add(mist);
            }
        }

        if (weather == SceneEngine.Weather.CLOUD || weather == SceneEngine.Weather.OVERCAST) {
            int clouds = weather == SceneEngine.Weather.OVERCAST ? 7 : 5;
            for (int i = 0; i < clouds; i++)
                back.add(pd(Kind.CLOUD, unit(hash(i, 41) + seconds * (.008 + wind * .05)),
                        .05f + hash(i, 42) * .28f, .34f + .3f * hash(i, 43), .16f + .12f * hash(i, 44), 0, .1f));
        } else if (weather == SceneEngine.Weather.CLEAR) {
            for (int i = 0; i < 3; i++)
                back.add(pd(Kind.CLOUD, unit(hash(i, 45) + seconds * (.006 + wind * .04)),
                        .06f + hash(i, 46) * .2f, .3f + .25f * hash(i, 47), .10f + .08f * hash(i, 48), 0, .12f));
        }

        if (season == SceneEngine.Season.SPRING || season == SceneEngine.Season.AUTUMN) {
            Kind kind = season == SceneEngine.Season.SPRING ? Kind.PETAL : Kind.LEAF;
            for (int i = 0; i < 12; i++) {
                Particle leaf = pd(kind, unit(hash(i, 51) + seconds * (.03 + wind * .14)),
                        unit(hash(i, 52) + seconds * (.05 + wind * .04)),
                        .012f + .006f * hash(i, 53), .7f, unit(seconds * .25 + hash(i, 54)) * 360, hash(i, 55));
                if (leaf.depth < .5f) back.add(leaf);
                else front.add(leaf);
            }
        }

        if (w.windy()) {
            for (int i = 0; i < 12; i++)
                front.add(pd(Kind.WIND, unit(hash(i, 61) + seconds * (.35 + .4f * wind)),
                        .12f + .7f * hash(i, 62), .06f + .18f * hash(i, 63),
                        .10f + .18f * hash(i, 64), 0, .7f + .3f * hash(i, 65)));
        }
        if (w.hot()) {
            for (int i = 0; i < 7; i++)
                front.add(pd(Kind.HEAT, unit(hash(i, 71) + seconds * .01),
                        .68f + .26f * hash(i, 72), .16f + .12f * hash(i, 73),
                        .07f + .05f * hash(i, 74), 0, .6f + .3f * hash(i, 75)));
        }
        if (w.cold()) {
            for (int i = 0; i < 6; i++)
                front.add(pd(Kind.FROST, unit(hash(i, 81) + seconds * .004),
                        .55f + .4f * hash(i, 82), .004f + .004f * hash(i, 83),
                        .3f + .3f * hash(i, 84), 0, .65f + .3f * hash(i, 85)));
        }
        boolean night = light == SceneEngine.Light.NIGHT || light == SceneEngine.Light.DEEP_NIGHT;
        if (night && weather == SceneEngine.Weather.CLEAR) {
            for (int i = 0; i < 26; i++)
                back.add(pd(Kind.STAR, hash(i, 91), hash(i, 92) * .55f, .003f,
                        .35f + .4f * (float) Math.abs(Math.sin(seconds * 1.1 + i)), 0, .05f));
            front.add(pd(Kind.GLOW, .70f, .22f, .34f, .12f, 0, .35f));
        }

        return new Partition(back.toArray(new Particle[0]), front.toArray(new Particle[0]));
    }

    /** A sparse soft flash; deliberately low-frequency, no strobing. */
    public static float lightning(SceneEngine.Weather weather, double seconds) {
        if (weather != SceneEngine.Weather.THUNDER) return 0;
        double p = ((seconds % 13) + 13) % 13;
        return p < .32 ? .24f * (float) Math.sin(Math.PI * p / .32) : 0;
    }

    private WeatherLayer() {
    }
}
