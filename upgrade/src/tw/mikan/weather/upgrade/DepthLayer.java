package tw.mikan.weather.upgrade;

/**
 * The seven mandated 2.5D scene layers (spec v2.2 section 12), far to near.
 *
 * <p>Each layer owns an independent parallax factor and draw order. The UI layer never
 * parallaxes so live time/date/city/temperature always stay legible and unoccluded. Weather FX is
 * a single logical layer that the renderer may split into a back and a front sub-pass, as the spec
 * explicitly permits.</p>
 */
public enum DepthLayer {
    /** Layer 1: sky, sun/moon and far clouds. Slowest parallax. */
    SKY(0.06f, 1),
    /** Layer 2: far mountains and distant scenery. */
    FAR(0.16f, 2),
    /** Layer 3: mid-ground terrain plus season / solar-term scenery. */
    MID(0.32f, 3),
    /** Layer 4: near ground, plants and foreground occluders. */
    FOREGROUND(0.52f, 4),
    /** Layer 5: the independent cartoon cat and its ground contact shadow. */
    CAT(0.64f, 5),
    /** Layer 6: realistic weather particles, fog and light compositing (front/back sub-passes). */
    FX(0.86f, 6),
    /** Layer 7: transparent glass flip clock and information UI. Fixed, no parallax. */
    UI(0.0f, 7);

    /** Relative horizontal/vertical travel for this depth. Higher = nearer = moves more. */
    public final float parallax;
    /** Strict back-to-front draw order. */
    public final int order;

    DepthLayer(float parallax, int order) {
        this.parallax = parallax;
        this.order = order;
    }

    /** All layers ordered from farthest to nearest, UI last. */
    public static final DepthLayer[] BACK_TO_FRONT = {
            SKY, FAR, MID, FOREGROUND, CAT, FX, UI
    };
}
