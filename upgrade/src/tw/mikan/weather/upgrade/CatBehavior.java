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
        if (climate.precipitation()) return Action.SHELTER;
        if (SceneEngine.light(time) == SceneEngine.Light.DEEP_NIGHT) return Action.SLEEP;
        if (climate.hot()) return Action.LIE;
        long slot = Math.floorDiv(time.toEpochSecond(), 600);
        Action[] routine = ROUTINES[cat.ordinal()];
        return routine[(int)Math.floorMod(slot, (long)routine.length)];
    }
}
