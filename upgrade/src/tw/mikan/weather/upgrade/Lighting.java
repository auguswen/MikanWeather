package tw.mikan.weather.upgrade;

/**
 * Five time-of-day lighting states (spec v2.2 sections 7 and 12). Each state supplies a sky
 * gradient, a whole-scene ambient tint, sun/moon placement and colour, and star/shadow strength.
 * The tint is applied over the environment and the cat but never over the UI layer, so live
 * information keeps full contrast.
 */
public final class Lighting {
    public final SceneEngine.Light state;
    public final int skyTop;
    public final int skyMid;
    public final int skyHorizon;
    /** Translucent whole-scene grade; alpha 0 means none. */
    public final int ambient;
    public final int sunColor;
    public final int shadowColor;
    /** Celestial position normalised within 0..1 of the widget width/height. */
    public final float sunX;
    public final float sunY;
    public final float sunRadius;
    /** Opacity of stars, 0 for daytime states. */
    public final float starAlpha;
    /** Strength of the cat contact shadow, 0..1. */
    public final float shadowStrength;
    /** Warm-bias 0..1 used for evening/sunset grading. */
    public final float warmth;

    private Lighting(SceneEngine.Light state, int skyTop, int skyMid, int skyHorizon, int ambient,
                     int sunColor, int shadowColor, float sunX, float sunY, float sunRadius,
                     float starAlpha, float shadowStrength, float warmth) {
        this.state = state;
        this.skyTop = skyTop;
        this.skyMid = skyMid;
        this.skyHorizon = skyHorizon;
        this.ambient = ambient;
        this.sunColor = sunColor;
        this.shadowColor = shadowColor;
        this.sunX = sunX;
        this.sunY = sunY;
        this.sunRadius = sunRadius;
        this.starAlpha = starAlpha;
        this.shadowStrength = shadowStrength;
        this.warmth = warmth;
    }

    /** Ordered to match {@link SceneEngine.Light} declaration: DAWN, DAY, DUSK, NIGHT, DEEP_NIGHT. */
    private static final Lighting[] ALL = {
            // DAWN
            new Lighting(SceneEngine.Light.DAWN, 0x2a3a63, 0x8a6a8c, 0xf0b48c, 0x33f2b98c,
                    0xffd9a8, 0xff3a2a3a, 0.30f, 0.52f, 24f, 0.12f, 0.55f, 0.50f),
            // DAY
            new Lighting(SceneEngine.Light.DAY, 0x3f74b8, 0x7fb0db, 0xcfe6f5, 0x00000000,
                    0xfff3d0, 0xff203040, 0.74f, 0.17f, 22f, 0.0f, 0.60f, 0.18f),
            // DUSK
            new Lighting(SceneEngine.Light.DUSK, 0x243055, 0x8a4f6a, 0xf29b6a, 0x3ce4a264,
                    0xffb070, 0xff2a1a22, 0.30f, 0.40f, 26f, 0.25f, 0.50f, 0.62f),
            // NIGHT
            new Lighting(SceneEngine.Light.NIGHT, 0x0a1224, 0x152840, 0x2b4060, 0x44132238,
                    0xe8eeff, 0xff0d1426, 0.68f, 0.24f, 22f, 0.55f, 0.45f, 0.05f),
            // DEEP_NIGHT
            new Lighting(SceneEngine.Light.DEEP_NIGHT, 0x05070f, 0x0a1226, 0x16223c, 0x5c0f1730,
                    0xdfe6ff, 0xff0a1020, 0.70f, 0.20f, 26f, 0.90f, 0.35f, 0.0f)
    };

    public static Lighting of(SceneEngine.Light light) {
        return ALL[light.ordinal()];
    }

    /** Blend neighboring grades for forty minutes around the local transition. */
    public static Lighting at(java.time.LocalTime time) {
        SceneEngine.Light[] order={SceneEngine.Light.DEEP_NIGHT,SceneEngine.Light.DAWN,
            SceneEngine.Light.DAY,SceneEngine.Light.DUSK,SceneEngine.Light.NIGHT};
        int[] centers={0,300,420,1020,1140};
        double minute=time.toSecondOfDay()/60.0;
        for(int i=0;i<centers.length;i++){
            double difference=(minute-centers[i]+2160)%1440-720;
            if(Math.abs(difference)<20){
                float t=(float)((difference+20)/40);
                return mix(of(order[(i+4)%5]),of(order[i]),t*t*(3-2*t));
            }
        }
        for(int i=centers.length-1;i>=0;i--)if(minute>=centers[i])return of(order[i]);
        return of(order[0]);
    }

    private static Lighting mix(Lighting a,Lighting b,float t){
        return new Lighting(t<.5f?a.state:b.state,
            ScenePainter.lerp(a.skyTop,b.skyTop,t),ScenePainter.lerp(a.skyMid,b.skyMid,t),
            ScenePainter.lerp(a.skyHorizon,b.skyHorizon,t),blendAmbient(a.ambient,b.ambient,t),
            ScenePainter.lerp(a.sunColor,b.sunColor,t),ScenePainter.lerp(a.shadowColor,b.shadowColor,t),
            between(a.sunX,b.sunX,t),between(a.sunY,b.sunY,t),between(a.sunRadius,b.sunRadius,t),
            between(a.starAlpha,b.starAlpha,t),between(a.shadowStrength,b.shadowStrength,t),
            between(a.warmth,b.warmth,t));
    }

    private static int blendAmbient(int first,int last,float t){
        int alpha=Math.round(between(first>>>24,last>>>24,t));
        int rgb=ScenePainter.lerp(first,last,t)&0xffffff;
        return (alpha<<24)|rgb;
    }

    private static float between(float first,float last,float t){
        return first+(last-first)*t;
    }

    public boolean night() {
        return state == SceneEngine.Light.NIGHT || state == SceneEngine.Light.DEEP_NIGHT;
    }
}
