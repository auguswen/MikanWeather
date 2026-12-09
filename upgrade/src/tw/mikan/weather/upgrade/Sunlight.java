package tw.mikan.weather.upgrade;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;

/** Astronomical sunrise and sunset for the forecast's configured Taiwanese city. */
public final class Sunlight {
    private static final ZoneId TAIPEI = ZoneId.of("Asia/Taipei");
    // Same city order and sampling coordinates as the original Forecast.
    private static final double[] LAT = {25.04,25.01,24.99,24.81,24.15,22.99,22.63,24.76,23.99,22.75};
    private static final double[] LON = {121.56,121.46,121.30,120.97,120.67,120.21,120.30,121.75,121.61,121.15};

    public final Instant sunrise;
    public final Instant sunset;

    private Sunlight(Instant sunrise, Instant sunset) {
        this.sunrise=sunrise;
        this.sunset=sunset;
    }

    public static Sunlight forCity(int city, LocalDate localDate) {
        if (city<0 || city>=LAT.length) return null;
        double yearAngle=2*Math.PI*(localDate.getDayOfYear()-1)/localDate.lengthOfYear();
        double equation=229.18*(.000075+.001868*Math.cos(yearAngle)-.032077*Math.sin(yearAngle)
            -.014615*Math.cos(2*yearAngle)-.040849*Math.sin(2*yearAngle));
        double declination=.006918-.399912*Math.cos(yearAngle)+.070257*Math.sin(yearAngle)
            -.006758*Math.cos(2*yearAngle)+.000907*Math.sin(2*yearAngle)
            -.002697*Math.cos(3*yearAngle)+.00148*Math.sin(3*yearAngle);
        double latitude=Math.toRadians(LAT[city]);
        double angle=Math.acos((Math.cos(Math.toRadians(90.833))-Math.sin(latitude)*Math.sin(declination))
            /(Math.cos(latitude)*Math.cos(declination)));
        double halfDayMinutes=4*Math.toDegrees(angle);
        double noonUtc=720-4*LON[city]-equation;
        Instant day=localDate.atStartOfDay(ZoneOffset.UTC).toInstant();
        return new Sunlight(day.plusSeconds(Math.round((noonUtc-halfDayMinutes)*60)),
            day.plusSeconds(Math.round((noonUtc+halfDayMinutes)*60)));
    }

    public static Lighting lightingAt(int city, ZonedDateTime now) {
        ZonedDateTime cityTime=now.withZoneSameInstant(TAIPEI);
        Sunlight sun=forCity(city,cityTime.toLocalDate());
        if (sun==null) return Lighting.at(now.toLocalTime());
        long current=now.toEpochSecond();
        long rise=sun.sunrise.getEpochSecond();
        long set=sun.sunset.getEpochSecond();
        Lighting night=Lighting.of(SceneEngine.Light.NIGHT);
        Lighting dark=Lighting.of(SceneEngine.Light.DEEP_NIGHT);
        Lighting dawn=Lighting.of(SceneEngine.Light.DAWN);
        Lighting day=Lighting.of(SceneEngine.Light.DAY);
        Lighting dusk=Lighting.of(SceneEngine.Light.DUSK);
        if(current<rise-2400) return dark;
        if(current<rise) return blend(dark,dawn,current,rise-2400,rise);
        if(current<rise+2400) return blend(dawn,day,current,rise,rise+2400);
        if(current<set-2400) return day;
        if(current<set) return blend(day,dusk,current,set-2400,set);
        if(current<set+2400) return blend(dusk,night,current,set,set+2400);
        return blend(night,dark,current,set+2400,set+14400);
    }

    private static Lighting blend(Lighting start,Lighting end,long time,long from,long to) {
        float t=Math.max(0,Math.min(1,(time-from)/(float)(to-from)));
        return Lighting.mix(start,end,t*t*(3-2*t));
    }
}
