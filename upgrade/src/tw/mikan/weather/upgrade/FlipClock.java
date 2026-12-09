package tw.mikan.weather.upgrade;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
/** Per-digit flip state. Only changed digits flip, and the transition uses actual local time. */
public final class FlipClock {
    private static final DateTimeFormatter TIME=DateTimeFormatter.ofPattern("HH:mm",Locale.ROOT),DATE=DateTimeFormatter.ofPattern("yyyy/MM/dd",Locale.ROOT),DAY=DateTimeFormatter.ofPattern("EEEE",Locale.TAIWAN);
    public static final class Digit {public final char oldValue,newValue;public final float phase,angle;Digit(char oldValue,char newValue,float phase){this.oldValue=oldValue;this.newValue=newValue;this.phase=phase;this.angle=phase<.5f?180*phase:180*(phase-1);}}
    public static final class Frame {public final Digit[] time,date;public final String weekday;public final String previousWeekday;public final float weekdayPhase;Frame(Digit[] time,Digit[] date,String weekday,String previous,float p){this.time=time;this.date=date;this.weekday=weekday;previousWeekday=previous;weekdayPhase=p;}}
    static Digit[] digits(String a,String b,float phase){Digit[] out=new Digit[b.length()];for(int i=0;i<out.length;i++)out[i]=new Digit(a.charAt(i),b.charAt(i),a.charAt(i)==b.charAt(i)?1:phase);return out;}
    public static Frame at(ZonedDateTime now){ZonedDateTime prev=now.minusMinutes(1);double s=now.getSecond()+now.getNano()/1e9;float p=(float)Math.min(1,s/.64);String w=DAY.format(now),old=DAY.format(prev);return new Frame(digits(TIME.format(prev),TIME.format(now),p),digits(DATE.format(prev),DATE.format(now),p),w,old,w.equals(old)?1:p);}
    /** Use an existing widget refresh only if it arrives close to a real minute boundary. */
    public static boolean widgetTransition(ZonedDateTime now) {
        return now.getSecond()==0 && now.getNano()<700_000_000;
    }
    public static boolean dateChanged(ZonedDateTime now) {
        return !now.toLocalDate().equals(now.minusMinutes(1).toLocalDate());
    }
    private FlipClock(){}
}
