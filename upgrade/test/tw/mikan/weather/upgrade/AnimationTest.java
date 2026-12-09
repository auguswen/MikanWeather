package tw.mikan.weather.upgrade;
import java.time.*;
import java.util.*;
public final class AnimationTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 public static void main(String[] args){
  ZonedDateTime widgetMidnight=ZonedDateTime.parse("2026-12-10T00:00:00+08:00[Asia/Taipei]");
  check(FlipClock.widgetTransition(widgetMidnight.plusNanos(650_000_000)),"refresh at minute boundary");
  check(!FlipClock.widgetTransition(widgetMidnight.plusSeconds(1)),"late refresh is never animated");
  check(FlipClock.dateChanged(widgetMidnight)&&!FlipClock.dateChanged(widgetMidnight.plusMinutes(1)),"date only flips at midnight");
  for(SceneEngine.Cat cat:SceneEngine.Cat.values()){
   MotionRig.Pose open=MotionRig.sample(cat,SceneEngine.Action.IDLE,0,0);
   MotionRig.Pose blink=MotionRig.sample(cat,SceneEngine.Action.IDLE,.125f,.25);
   check(open.eyeOpen>.95f && blink.eyeOpen<.2f,"blink survives both launcher frame rates");
  }
  Set<Integer> coats=new HashSet<>();for(SceneEngine.Cat c:SceneEngine.Cat.values()){coats.add(MotionRig.profile(c).coat);for(SceneEngine.Action a:SceneEngine.Action.values())for(int i=0;i<=20;i++){MotionRig.Pose p=MotionRig.sample(c,a,i/20f,i*.1);for(float v:p.hip)check(Float.isFinite(v),"pose");for(float v:p.knee)check(Float.isFinite(v),"knee");}MotionRig.Pose p=MotionRig.sample(c,SceneEngine.Action.WALK,.4f,.2);check(Math.abs(p.hip[0]+p.hip[1])<.001,"opposed gait");check(p.hip[0]!=MotionRig.sample(c,SceneEngine.Action.WALK,.4f,.31).hip[0],"moving joints");}
  check(coats.size()==7,"independent profiles");
  SceneEngine.Climate rain=new SceneEngine.Climate(65,12,20);WeatherLayer.Particle[] a=WeatherLayer.sample(rain,SceneEngine.Season.WINTER,SceneEngine.Light.DAY,0),b=WeatherLayer.sample(rain,SceneEngine.Season.WINTER,SceneEngine.Light.DAY,.1);check(a.length==100&&a[0].kind==WeatherLayer.Kind.RAIN,"heavy rain");check(a[0].y!=b[0].y,"rain moves");for(WeatherLayer.Particle x:b)check(x.x>=0&&x.x<1&&x.y>=0&&x.y<1,"particle bounds");check(WeatherLayer.lightning(SceneEngine.Weather.CLEAR,.15)==0,"no false flash");
  ZonedDateTime midnight=ZonedDateTime.of(2026,12,9,0,0,0,200000000,ZoneId.of("Asia/Taipei"));FlipClock.Frame f=FlipClock.at(midnight);check(f.time[0].oldValue=='2'&&f.time[0].newValue=='0'&&f.time[0].phase<1,"midnight flip");check(f.date[9].oldValue=='8'&&f.date[9].newValue=='9',"date rollover");check(!f.weekday.equals(f.previousWeekday),"weekday rollover");check(FlipClock.at(midnight.plusSeconds(1)).time[0].phase==1,"flip settles");
  System.out.println("PASS: 7 independent rig profiles, all pose states finite, articulated walking, moving weather particles, lightning gating, midnight/date/weekday flip.");
 }
}
