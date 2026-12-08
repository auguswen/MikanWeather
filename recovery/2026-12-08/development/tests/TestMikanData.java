package tw.mikan.weather;
import java.time.*;
import java.nio.file.*;
import org.json.*;
public final class TestMikanData {
 public static void main(String[] args) throws Exception {
  JSONObject open=Forecast.normalizeOpen(new JSONObject(Files.readString(Path.of("/tmp/mikan-api-open.json"))));
  JSONObject met=Forecast.normalizeMet(new JSONObject(Files.readString(Path.of("/tmp/mikan-api-met.json"))),Instant.now());
  for(JSONObject f:new JSONObject[]{open,met}){
   if(f.getJSONArray("hours").length()!=24||f.getJSONArray("days").length()!=7||f.getDouble("temp") < -60)throw new AssertionError(f);
   System.out.println(f.getString("time")+" / "+Math.round(f.getDouble("temp"))+" °C / "+Forecast.description(f.getInt("code"))+" / 24h / 7d");
  }
 }
}
