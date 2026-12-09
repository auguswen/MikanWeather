package tw.mikan.weather.upgrade;

import java.time.ZonedDateTime;
import java.util.Random;

/** Platform-independent scene state. No network access or original forecast mutation. */
public final class SceneEngine {
    public enum Cat { MON_MIKAN, TUE_YUKI, WED_SILVER, THU_KURO, FRI_HANA, SAT_PUDDING, SUN_CHUBBY }
    public enum Weather { CLEAR, CLOUD, OVERCAST, DRIZZLE, RAIN, HEAVY_RAIN, THUNDER, FOG, SNOW, UNKNOWN }
    public enum Action { IDLE, WALK, RUN, TURN, SIT, STAND, JUMP, STRETCH, ROLL, KNEAD, GROOM, WASH, WAVE, YAWN, LOOK_UP, LIE, SLEEP, WAKE, SHELTER }
    public enum Light { DAWN, DAY, DUSK, NIGHT, DEEP_NIGHT }
    public enum Season { SPRING, SUMMER, AUTUMN, WINTER }
    private static final String[] TERMS = {"春分","清明","穀雨","立夏","小滿","芒種","夏至","小暑","大暑","立秋","處暑","白露","秋分","寒露","霜降","立冬","小雪","大雪","冬至","小寒","大寒","立春","雨水","驚蟄"};
    public static Cat cat(ZonedDateTime t) { return Cat.values()[t.getDayOfWeek().getValue()-1]; }
    /** Approximate apparent geocentric solar longitude. Not authoritative near boundaries. */
    public static double solarLongitude(ZonedDateTime t) {
        double jd = t.toInstant().toEpochMilli()/86400000.0+2440587.5;
        double c = (jd-2451545.0)/36525.0;
        double l = 280.46646+c*(36000.76983+0.0003032*c);
        double m = Math.toRadians(357.52911+c*(35999.05029-0.0001537*c));
        double eq = (1.914602-c*(0.004817+0.000014*c))*Math.sin(m)
            +(0.019993-0.000101*c)*Math.sin(2*m)+0.000289*Math.sin(3*m);
        double omega = Math.toRadians(125.04-1934.136*c);
        double result = l+eq-0.00569-0.00478*Math.sin(omega);
        return ((result%360)+360)%360;
    }
    public static int termIndex(ZonedDateTime t) { return (int)(solarLongitude(t)/15); }
    public static String term(ZonedDateTime t) { return TERMS[termIndex(t)]; }
    public static Season season(ZonedDateTime t) { return Season.values()[((termIndex(t)+3)%24)/6]; }
    public static Light light(ZonedDateTime t) {
        int h=t.getHour();
        return h<5?Light.DEEP_NIGHT:h<7?Light.DAWN:h<17?Light.DAY:h<19?Light.DUSK:Light.NIGHT;
    }
    /** WMO weather interpretation. Input must be normalized to WMO by caller. */
    public static Weather weather(int c) {
        if(c==0)return Weather.CLEAR;
        if(c==1||c==2)return Weather.CLOUD;
        if(c==3)return Weather.OVERCAST;
        if(c==45||c==48)return Weather.FOG;
        if(c==51||c==53||c==55||c==56||c==57)return Weather.DRIZZLE;
        if(c==61||c==63||c==66||c==67||c==80||c==81)return Weather.RAIN;
        if(c==65||c==82)return Weather.HEAVY_RAIN;
        if(c==71||c==73||c==75||c==77||c==85||c==86)return Weather.SNOW;
        if(c==95||c==96||c==99)return Weather.THUNDER;
        return Weather.UNKNOWN;
    }
    public static final class Climate {
        public final Weather weather;
        public final float wind, temperature;
        public Climate(int code,float windMetresPerSecond,float celsius) {
            weather=weather(code); wind=Float.isFinite(windMetresPerSecond)?Math.max(0,windMetresPerSecond):Float.NaN;
            temperature=Float.isFinite(celsius)?celsius:Float.NaN;
        }
        public boolean windy(){return wind>=10;}
        public boolean cold(){return temperature<=10;}
        public boolean hot(){return temperature>=32;}
        public boolean precipitation(){return weather==Weather.DRIZZLE||weather==Weather.RAIN||weather==Weather.HEAVY_RAIN||weather==Weather.THUNDER||weather==Weather.SNOW;}
        public int particles(){switch(weather){case DRIZZLE:return 24;case RAIN:return 55;case HEAVY_RAIN:case THUNDER:return 100;case SNOW:return 36;default:return 0;}}
    }
    public static final class Frame {
        public final Cat cat; public final Season season; public final String term; public final Light light;
        public final Action action; public final float x,phase,cloudOffset,particleOffset,windOffset; public final int direction,particles;
        Frame(Cat cat,Season season,String term,Light light,Action action,float x,float phase,int direction,float cloud,float particle,float wind,int particles){
            this.cat=cat;this.season=season;this.term=term;this.light=light;this.action=action;this.x=x;this.phase=phase;this.direction=direction;
            cloudOffset=cloud;particleOffset=particle;windOffset=wind;this.particles=particles;
        }
    }
    private final Random random;
    private Cat current; private Action action=Action.IDLE; private int direction=1;
    private float x=.5f,elapsed=0,duration=2,cloud=0,particle=0,wind=0;
    public SceneEngine(long seed){random=new Random(seed);}
    private Action choose(Cat c,Climate w,Light l){
        if(w.weather==Weather.THUNDER||w.weather==Weather.HEAVY_RAIN)return Action.SHELTER;
        if(w.precipitation()&&random.nextFloat()<.6f)return Action.SHELTER;
        if(l==Light.DEEP_NIGHT||w.cold())return random.nextBoolean()?Action.SLEEP:Action.LIE;
        if(w.hot())return random.nextBoolean()?Action.LIE:Action.GROOM;
        Action[][] a={
            {Action.WALK,Action.RUN,Action.JUMP,Action.WAVE,Action.IDLE},
            {Action.GROOM,Action.WASH,Action.SIT,Action.WALK,Action.STRETCH},
            {Action.WALK,Action.LOOK_UP,Action.JUMP,Action.RUN,Action.TURN},
            {Action.RUN,Action.WALK,Action.LOOK_UP,Action.TURN,Action.SIT},
            {Action.KNEAD,Action.ROLL,Action.WAVE,Action.WASH,Action.WALK},
            {Action.LIE,Action.YAWN,Action.STRETCH,Action.GROOM,Action.WALK},
            {Action.SLEEP,Action.LIE,Action.YAWN,Action.WAKE,Action.WALK}};
        return a[c.ordinal()][random.nextInt(a[c.ordinal()].length)];
    }
    public void pet(ZonedDateTime now) {
        current=cat(now);
        action=Action.WAVE;
        elapsed=0;
        duration=1.4f;
    }
    private static float wrap(float x){return x-(float)Math.floor(x);}
    /** Advance normalized animation state by elapsed seconds. Caller renders actual frames. */
    public Frame tick(ZonedDateTime now,Climate climate,float seconds){
        if(!Float.isFinite(seconds)||seconds<0)throw new IllegalArgumentException("elapsed seconds");
        float dt=Math.min(seconds,.25f); Cat c=cat(now); Light l=light(now);
        if(current!=c){current=c;x=.5f;elapsed=0;duration=0;action=Action.IDLE;direction=1;}
        elapsed+=dt;
        if(elapsed>=duration){action=choose(c,climate,l);elapsed=0;duration=2+random.nextFloat()*3;if(action==Action.TURN)direction=-direction;}
        if(action==Action.WALK||action==Action.RUN){x+=direction*dt*(action==Action.WALK?.09f:.18f);if(x<.18f||x>.82f){x=Math.max(.18f,Math.min(.82f,x));direction=-direction;action=Action.TURN;elapsed=0;duration=.5f;}}
        cloud=wrap(cloud+dt*(climate.windy()?.07f:.015f));
        particle=wrap(particle+dt*(climate.weather==Weather.SNOW?.17f:.8f));
        wind=wrap(wind+dt*(climate.windy()?.35f:.08f));
        return new Frame(c,season(now),term(now),l,action,x,elapsed/duration,direction,cloud,particle,wind,climate.particles());
    }
}
