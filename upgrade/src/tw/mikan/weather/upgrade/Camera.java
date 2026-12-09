package tw.mikan.weather.upgrade;

/**
 * Deterministic virtual camera used to produce depth-based parallax. The camera drifts slowly and
 * smoothly with no allocation per call, so identical elapsed time always yields an identical
 * transform (required for reproducible frame generation and regression tests).
 */
public final class Camera {
    private static final double TAU = Math.PI * 2.0;

    /** Normalised horizontal camera position, roughly [-1, 1]. */
    public final float x;
    /** Normalised vertical camera position, roughly [-1, 1]. */
    public final float y;

    private Camera(float x, float y) {
        this.x = x;
        this.y = y;
    }

    /**
     * Smooth pseudo-random drift built from incommensurate sine terms. Weather can push the camera
     * sideways by supplying a wind bias via {@link #drift(double, float)}.
     */
    public static Camera drift(double seconds) {
        return drift(seconds, 0f);
    }

    /**
     * @param seconds elapsed animation time in seconds
     * @param windBias normalised wind in roughly [0, 1]; strengthens horizontal drift
     */
    public static Camera drift(double seconds, float windBias) {
        if (!Double.isFinite(seconds)) {
            throw new IllegalArgumentException("seconds must be finite");
        }
        double s = seconds;
        float x = (float) (0.55 * Math.sin(s * TAU / 37.0) + 0.30 * Math.sin(s * TAU / 13.0));
        float y = (float) (0.22 * Math.sin(s * TAU / 53.0) + 0.10 * Math.sin(s * TAU / 19.0));
        float bias = Float.isFinite(windBias) ? Math.max(0f, Math.min(1f, windBias)) : 0f;
        // A steady wind leans the framing into the wind direction and adds gentle jitter.
        x += bias * (float) (0.35 + 0.12 * Math.sin(s * TAU / 5.0));
        return new Camera(x, y);
    }

    static Camera loop(double phase) {
        return new Camera((float)(.28*Math.sin(TAU*phase)), (float)(.1*Math.cos(TAU*phase)));
    }

    /** Horizontal pixel offset for a layer, scaled by {@code span} pixels at parallax 1. */
    public float offsetX(DepthLayer layer, float span) {
        return x * layer.parallax * span;
    }

    /** Vertical pixel offset for a layer, scaled by {@code span} pixels at parallax 1. */
    public float offsetY(DepthLayer layer, float span) {
        return y * layer.parallax * span;
    }
}
