package tw.mikan.weather.upgrade;

/**
 * Season base palette plus 24 solar-term overlay descriptors (spec v2.2 sections 6, 7, 12).
 *
 * <p>The four seasons provide a shared base scene (far haze, mid-ground, ground and foliage) to
 * keep resources small. Each of the 24 solar terms then contributes a light-weight accent tint and
 * a decorative particle descriptor layered on top, so no full duplicate scene is required per term.
 * Solar-term decoration is <b>cultural atmosphere only</b>: it is never used as a substitute for
 * observed weather (e.g. the 大雪 term must not imply that snow is actually falling).</p>
 */
public final class SeasonScene {
    public final SceneEngine.Season season;
    public final int farHaze;
    public final int farTone;
    public final int midTone;
    public final int groundTone;
    public final int groundDeep;
    public final int foliage;
    public final float foliageDensity;

    private SeasonScene(SceneEngine.Season season, int farHaze, int farTone, int midTone,
                        int groundTone, int groundDeep, int foliage, float foliageDensity) {
        this.season = season;
        this.farHaze = farHaze;
        this.farTone = farTone;
        this.midTone = midTone;
        this.groundTone = groundTone;
        this.groundDeep = groundDeep;
        this.foliage = foliage;
        this.foliageDensity = foliageDensity;
    }

    private static final SeasonScene[] ALL = {
            new SeasonScene(SceneEngine.Season.SPRING, 0xcfe0d0, 0x8fa67e, 0x7d9a63,
                    0x6e8f4f, 0x536e3b, 0x9fd06f, 0.62f),
            new SeasonScene(SceneEngine.Season.SUMMER, 0xcfe7dd, 0x6f9a86, 0x5f8f5a,
                    0x537f42, 0x3f6331, 0x4e9a4a, 0.78f),
            new SeasonScene(SceneEngine.Season.AUTUMN, 0xe7d9bd, 0xa8916a, 0xa8813f,
                    0x8a6a2f, 0x6c4f22, 0xd9a044, 0.66f),
            new SeasonScene(SceneEngine.Season.WINTER, 0xdfe8ef, 0x9aa9b5, 0xb9c6d0,
                    0xdfe8ef, 0xb7c6d2, 0x8fb0c2, 0.34f)
    };

    public static SeasonScene of(SceneEngine.Season season) {
        return ALL[season.ordinal()];
    }

    /** One solar-term decorative overlay. */
    public static final class TermOverlay {
        public final int index;
        public final String name;
        public final SceneEngine.Season season;
        public final int accent;
        public final float intensity;
        public final WeatherLayer.Kind kind;

        private TermOverlay(int index, String name, SceneEngine.Season season, int accent,
                            float intensity, WeatherLayer.Kind kind) {
            this.index = index;
            this.name = name;
            this.season = season;
            this.accent = accent;
            this.intensity = intensity;
            this.kind = kind;
        }
    }

    /** Order matches {@link SceneEngine#termIndex}: index 0 is 春分 and index 23 is 驚蟄. */
    private static final String[] NAMES = {
            "春分", "清明", "穀雨", "立夏", "小滿", "芒種", "夏至", "小暑",
            "大暑", "立秋", "處暑", "白露", "秋分", "寒露", "霜降", "立冬",
            "小雪", "大雪", "冬至", "小寒", "大寒", "立春", "雨水", "驚蟄"
    };

    private static final TermOverlay[] TERMS = {
            // 春 (index 0-5)
            t(0, 0xf7b6d2, 0.60f, WeatherLayer.Kind.PETAL),
            t(1, 0xcfd8c8, 0.40f, WeatherLayer.Kind.MIST),
            t(2, 0x9fce8a, 0.32f, WeatherLayer.Kind.LEAF),
            t(3, 0xa8d878, 0.34f, WeatherLayer.Kind.LEAF),
            t(4, 0xd8d67a, 0.42f, WeatherLayer.Kind.LEAF),
            t(5, 0x8fc9a8, 0.30f, WeatherLayer.Kind.MIST),
            // 夏 (index 6-11)
            t(6, 0xfff0b0, 0.30f, WeatherLayer.Kind.HEAT),
            t(7, 0xffe08a, 0.48f, WeatherLayer.Kind.HEAT),
            t(8, 0xffd27a, 0.68f, WeatherLayer.Kind.HEAT),
            t(9, 0xe6c06a, 0.40f, WeatherLayer.Kind.LEAF),
            t(10, 0xcdd6c0, 0.36f, WeatherLayer.Kind.MIST),
            t(11, 0xdff0ff, 0.26f, WeatherLayer.Kind.FROST),
            // 秋 (index 12-17)
            t(12, 0xf0c060, 0.60f, WeatherLayer.Kind.LEAF),
            t(13, 0xcfe0ee, 0.40f, WeatherLayer.Kind.FROST),
            t(14, 0xdfe8f2, 0.60f, WeatherLayer.Kind.FROST),
            t(15, 0xb9c6d0, 0.42f, WeatherLayer.Kind.MIST),
            t(16, 0xffffff, 0.32f, WeatherLayer.Kind.SNOW),
            t(17, 0xffffff, 0.52f, WeatherLayer.Kind.SNOW),
            // 冬 (index 18-23)
            t(18, 0xffcf8a, 0.42f, WeatherLayer.Kind.GLOW),
            t(19, 0xdff0ff, 0.52f, WeatherLayer.Kind.FROST),
            t(20, 0xcfe6f5, 0.70f, WeatherLayer.Kind.FROST),
            t(21, 0xf7b6d2, 0.30f, WeatherLayer.Kind.PETAL),
            t(22, 0xcfd8e8, 0.36f, WeatherLayer.Kind.MIST),
            t(23, 0xb9d6a0, 0.36f, WeatherLayer.Kind.LEAF)
    };

    private static TermOverlay t(int index, int accent, float intensity, WeatherLayer.Kind kind) {
        SceneEngine.Season season = SceneEngine.Season.values()[((index + 3) % 24) / 6];
        return new TermOverlay(index, NAMES[index], season, accent, intensity, kind);
    }

    public static TermOverlay term(int index) {
        return TERMS[((index % 24) + 24) % 24];
    }

    /** Look up an overlay by its display name; falls back to a neutral overlay on unknown input. */
    public static TermOverlay termByName(String name) {
        if (name != null) {
            for (TermOverlay overlay : TERMS) {
                if (overlay.name.equals(name)) {
                    return overlay;
                }
            }
        }
        return TERMS[0];
    }

    public static final class Transition {
        public final SceneEngine.Season from, to;
        public final float mix;

        private Transition(SceneEngine.Season from,SceneEngine.Season to,float mix){
            this.from=from;
            this.to=to;
            this.mix=mix;
        }

        public SeasonScene palette() {
            SeasonScene a=of(from),b=of(to);
            if(from==to)return a;
            return new SeasonScene(mix<.5f?from:to,
                ScenePainter.lerp(a.farHaze,b.farHaze,mix),ScenePainter.lerp(a.farTone,b.farTone,mix),
                ScenePainter.lerp(a.midTone,b.midTone,mix),ScenePainter.lerp(a.groundTone,b.groundTone,mix),
                ScenePainter.lerp(a.groundDeep,b.groundDeep,mix),ScenePainter.lerp(a.foliage,b.foliage,mix),
                a.foliageDensity+(b.foliageDensity-a.foliageDensity)*mix);
        }
    }

    /** Crossfade the four palettes over four degrees of solar longitude around each season start. */
    public static Transition transition(double longitude) {
        double position=(longitude+45)%360/90;
        int nearest=(int)Math.round(position);
        double delta=(position-nearest)*90;
        SceneEngine.Season[] seasons=SceneEngine.Season.values();
        if(Math.abs(delta)>=2){
            SceneEngine.Season current=seasons[(int)position];
            return new Transition(current,current,0);
        }
        float t=(float)((delta+2)/4);
        return new Transition(seasons[(nearest+3)%4],seasons[nearest%4],t*t*(3-2*t));
    }

    /** Grade adjacent solar terms across the boundary, without changing the calendar label. */
    public static TermOverlay atmosphere(double longitude){
        double index=longitude/15;
        int nearest=(int)Math.round(index);
        float distance=(float)(index-nearest);
        if(Math.abs(distance)>=.05f)return term((int)index);
        TermOverlay previous=term(nearest-1),next=term(nearest);
        float t=(distance+.05f)/.10f;
        t=t*t*(3-2*t);
        TermOverlay current=distance<0?previous:next;
        return new TermOverlay(current.index,current.name,current.season,
            ScenePainter.lerp(previous.accent,next.accent,t),
            previous.intensity+(next.intensity-previous.intensity)*t,current.kind);
    }

    public static String[] termNames() {
        return NAMES.clone();
    }
}
