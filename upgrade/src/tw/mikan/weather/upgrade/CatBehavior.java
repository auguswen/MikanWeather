package tw.mikan.weather.upgrade;

import java.time.ZonedDateTime;

import static tw.mikan.weather.upgrade.SceneEngine.Action;

/** Selects one coherent launcher clip per cat, observed conditions and time slot. */
public final class CatBehavior {
    private static final Action[][] ROUTINES = {
        {Action.WALK, Action.IDLE, Action.STRETCH, Action.WALK, Action.WAVE},
        {Action.IDLE, Action.STRETCH, Action.WALK, Action.WASH, Action.IDLE},
        {Action.WALK, Action.LOOK_UP, Action.IDLE, Action.WALK, Action.STRETCH},
        {Action.WALK, Action.RUN, Action.STRETCH, Action.IDLE, Action.WALK},
        {Action.STRETCH, Action.IDLE, Action.WALK, Action.KNEAD, Action.WASH},
        {Action.IDLE, Action.STRETCH, Action.SLEEP, Action.WALK, Action.YAWN},
        {Action.SLEEP, Action.STRETCH, Action.IDLE, Action.WALK, Action.LIE}
    };

    private CatBehavior() {}

    public static Action select(SceneEngine.Cat cat, ZonedDateTime time,
                                SceneEngine.Climate climate, boolean touched) {
        if (touched) return Action.WAVE;
        if (climate.weather == SceneEngine.Weather.THUNDER || climate.weather == SceneEngine.Weather.HEAVY_RAIN) return Action.SHELTER;
        long slot = Math.floorDiv(time.toEpochSecond(), 600);
        int variation = (int)Math.floorMod(slot + cat.ordinal(), 4L);
        if (climate.weather == SceneEngine.Weather.SNOW) {
            Action[] snow = {Action.WALK, Action.JUMP, Action.LOOK_UP, Action.SHELTER};
            return snow[variation];
        }
        if (climate.precipitation()) return variation == 0 ? Action.LOOK_UP : Action.SHELTER;
        if (SceneEngine.light(time) == SceneEngine.Light.DEEP_NIGHT) return Action.SLEEP;
        if (climate.hot()) return Action.LIE;
        Action[] routine = ROUTINES[cat.ordinal()];
        return routine[(int)Math.floorMod(slot, (long)routine.length)];
    }
}
