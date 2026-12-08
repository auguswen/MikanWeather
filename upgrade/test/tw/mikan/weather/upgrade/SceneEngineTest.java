package tw.mikan.weather.upgrade;
import java.time.*;
public final class SceneEngineTest {
    static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
    static ZonedDateTime day(int month,int date){return ZonedDateTime.of(2026,month,date,12,0,0,0,ZoneId.of("Asia/Taipei"));}
    public static void main(String[] args){
        for(int i=0;i<7;i++)check(SceneEngine.cat(day(12,7+i)).ordinal()==i,"weekday "+i);
        check(SceneEngine.term(day(12,8)).equals("大雪"),"winter term");
        check(SceneEngine.season(day(12,8))==SceneEngine.Season.WINTER,"winter");
        check(SceneEngine.season(day(3,21))==SceneEngine.Season.SPRING,"spring");
        check(SceneEngine.season(day(6,22))==SceneEngine.Season.SUMMER,"summer");
        check(SceneEngine.season(day(9,24))==SceneEngine.Season.AUTUMN,"autumn");
        java.util.Set<String> terms=new java.util.HashSet<>();
        for(int i=0;i<365;i++)terms.add(SceneEngine.term(day(1,1).plusDays(i)));
        check(terms.size()==24,"24 terms");
        SceneEngine engine=new SceneEngine(33);
        SceneEngine.Climate clear=new SceneEngine.Climate(0,2,20);
        SceneEngine.Frame f=engine.tick(day(12,8),clear,.1f);
        check(f.particles==0,"solar term must not cause fake snow");
        float cloud=f.cloudOffset;
        f=engine.tick(day(12,8),clear,.1f);check(f.cloudOffset!=cloud,"moving cloud state");
        SceneEngine.Climate rain=new SceneEngine.Climate(65,12,15);
        for(int i=0;i<300;i++){f=engine.tick(day(12,8),rain,.1f);check(f.x>=.18f&&f.x<=.82f,"bounds");}
        check(f.particles==100&&f.action==SceneEngine.Action.SHELTER,"heavy rain reaction");
        f=engine.tick(day(12,9),clear,.1f);check(f.cat==SceneEngine.Cat.WED_SILVER,"rollover");
        check(new SceneEngine.Climate(-1,Float.NaN,Float.NaN).weather==SceneEngine.Weather.UNKNOWN,"unknown weather");
        check(!new SceneEngine.Climate(-1,Float.NaN,Float.NaN).cold(),"missing temperature");
        boolean rejected=false;try{engine.tick(day(12,9),clear,Float.NaN);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"bad elapsed time");
        System.out.println("PASS: weekday rollover, 24 solar terms, 4 seasons, independent weather, motion offsets, bounds, rain reaction, unknown inputs");
    }
}
