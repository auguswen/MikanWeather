package tw.mikan.weather.upgrade;

/** Deterministic normalized particle positions; time is in seconds, coordinates are 0..1. */
public final class WeatherLayer {
    public enum Kind { RAIN, SNOW, LEAF, PETAL, FOG, CLOUD, HEAT, STAR }
    public static final class Particle {
        public final Kind kind;public final float x,y,length,opacity,angle;
        Particle(Kind kind,float x,float y,float length,float opacity,float angle){this.kind=kind;this.x=x;this.y=y;this.length=length;this.opacity=opacity;this.angle=angle;}
    }
    static float unit(double n){return (float)(n-Math.floor(n));}
    static float hash(int i,int k){long n=(i+1)*0x9e3779b97f4a7c15L+(k+1)*0xbf58476d1ce4e5b9L;n=(n^(n>>>30))*0xbf58476d1ce4e5b9L;n=(n^(n>>>27))*0x94d049bb133111ebL;return (float)((n^(n>>>31))>>>40)/16777216f;}
    public static Particle[] sample(SceneEngine.Climate w,SceneEngine.Season season,SceneEngine.Light light,double seconds){
        if(!Double.isFinite(seconds))throw new IllegalArgumentException("invalid time");
        java.util.ArrayList<Particle> out=new java.util.ArrayList<>();
        float wind=Float.isFinite(w.wind)?Math.min(1,w.wind/20):0;
        int n=w.particles(); boolean snow=w.weather==SceneEngine.Weather.SNOW;
        for(int i=0;i<n;i++){
            float speed=snow?.09f+.13f*hash(i,4):.7f+.7f*hash(i,4);
            float x=unit(hash(i,1)+seconds*(.02+wind*.22)+(snow?.02*Math.sin(seconds+i):0));
            float y=unit(hash(i,2)+seconds*speed);
            out.add(new Particle(snow?Kind.SNOW:Kind.RAIN,x,y,snow?.007f:.025f+.02f*hash(i,3),.45f+.45f*hash(i,5),wind*35));
        }
        if(w.weather==SceneEngine.Weather.FOG)for(int i=0;i<6;i++)out.add(new Particle(Kind.FOG,unit(hash(i,2)+seconds*.012),.15f+hash(i,3)*.65f,.55f,.16f,0));
        if(w.weather==SceneEngine.Weather.CLOUD||w.weather==SceneEngine.Weather.OVERCAST||w.weather==SceneEngine.Weather.CLEAR)for(int i=0;i<4;i++)out.add(new Particle(Kind.CLOUD,unit(hash(i,1)+seconds*(.009+wind*.04)),.08f+hash(i,2)*.2f,.38f,.13f,0));
        if(season==SceneEngine.Season.SPRING||season==SceneEngine.Season.AUTUMN)for(int i=0;i<10;i++)out.add(new Particle(season==SceneEngine.Season.SPRING?Kind.PETAL:Kind.LEAF,unit(hash(i,1)+seconds*(.025+wind*.12)),unit(hash(i,2)+seconds*.07),.012f,.75f,unit(seconds*.2+hash(i,3))*360));
        if(w.hot())for(int i=0;i<5;i++)out.add(new Particle(Kind.HEAT,unit(hash(i,1)+seconds*.008),.75f+hash(i,2)*.2f,.18f,.1f,0));
        if((light==SceneEngine.Light.NIGHT||light==SceneEngine.Light.DEEP_NIGHT)&&w.weather==SceneEngine.Weather.CLEAR)for(int i=0;i<20;i++)out.add(new Particle(Kind.STAR,hash(i,1),hash(i,2)*.45f,.003f,.4f+.3f*(float)Math.sin(seconds*1.2+i),0));
        return out.toArray(new Particle[0]);
    }
    /** A sparse soft flash; no high frequency strobe. */
    public static float lightning(SceneEngine.Weather weather,double seconds){if(weather!=SceneEngine.Weather.THUNDER)return 0;double p=((seconds%13)+13)%13;return p<.32?.24f*(float)Math.sin(Math.PI*p/.32):0;}
    private WeatherLayer(){}
}
