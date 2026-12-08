package tw.mikan.weather;
import java.time.*;
import java.util.*;
public final class TestMikanRotation {
  public static void main(String[] args){
    Set<String> cats=new HashSet<>();
    LocalDate from=LocalDate.of(2026,12,7);
    for(int i=0;i<7;i++){
      int index=DailyCat.index(from.plusDays(i));
      if(index!=i||DailyCat.index(from.plusDays(i+7))!=i) throw new AssertionError();
      cats.add(DailyCat.NAMES[index]);
    }
    if(cats.size()!=7 || DailyCat.index(LocalDate.of(2027,1,1))!=4)throw new AssertionError();
    System.out.println("7 unique cats, weekly and year rollover verified.");
  }
}
