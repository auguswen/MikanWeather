package tw.mikan.weather.upgrade;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.List;
import javax.imageio.ImageIO;
/**
 * Build-time transparent sprite atlas and asset-manifest generator. No per-frame IPC or background
 * wakeups: the atlas is baked once at build time and packaged into the widget drawables.
 *
 * <p>Usage: {@code WidgetAssets <drawableOut> [metadataOut] [masters]}<br>
 * <ul>
 *   <li>{@code drawableOut}: cat frames (mc_), weather frames (mw_), solar-term frames (ms_),
 *       flip digits, weekday glyphs and weather icons.</li>
 *   <li>optional {@code metadataOut}: writes {@code manifest.json} (roles, counts, layer table,
 *       master hashes).</li>
 *   <li>optional {@code masters}: also render aspect-correct 1920-wide master scenes.</li>
 * </ul></p>
 */
public final class WidgetAssets {
 static final int FRAMES=16;
 static void save(BufferedImage b,File out,String name)throws Exception {
  if(!ImageIO.write(b,"png",new File(out,name+".png")))throw new IllegalStateException("PNG encoder unavailable");
 }
 static BufferedImage newImage(int w,int h){return new BufferedImage(w,h,BufferedImage.TYPE_INT_ARGB);}

 /** Bakes one cat's transparent sprite frame at production frame count. */
 static void catFrame(File out,SceneEngine.Cat cat,SceneEngine.Action action,int i){
  BufferedImage b=newImage(192,144);
  Graphics2D g=b.createGraphics();Preview p=new Preview(g);
  g.scale(.76,.76);
  double t=i*.125;float phase=i/(float)FRAMES;
  MotionRig.Pose pose=MotionRig.sample(cat,action,phase,t);
  float x=120;
  if(action==SceneEngine.Action.WALK||action==SceneEngine.Action.RUN)x+=17*(float)Math.sin(2*Math.PI*phase);
  ScenePainter.cat(p,x,112,1,MotionRig.profile(cat),cat,pose);
  g.dispose();
  try{save(b,out,"mc_"+cat.ordinal()+"_"+action.ordinal()+"_"+i);}catch(Exception e){throw new IllegalStateException(e);}
 }
 static void weatherFrame(File out,String name,SceneEngine.Climate climate,SceneEngine.Light light,int i)throws Exception{
  BufferedImage image=newImage(320,160);
  Graphics2D g=image.createGraphics();
  Preview painter=new Preview(g);
  g.scale(320.0/1000,160.0/360);
  double seconds=i*.125;
  Camera camera=Camera.drift(seconds);
  SeasonScene season=SeasonScene.of(SceneEngine.Season.SUMMER);
  Lighting lighting=Lighting.of(light);
  // Grade the photographic plate with translucent, condition-specific atmosphere.
  float drift=(float)Math.sin(i*2*Math.PI/FRAMES);
  switch(climate.weather){
   case CLEAR:
    if(light==SceneEngine.Light.DAY)
     painter.ovalGradient(540+25*drift,-130,540,310,0x24ffe3a5,0);
    break;
   case CLOUD:
    painter.ovalGradient(80+30*drift,-60,660,255,0x38556376,0);
    break;
   case OVERCAST:case THUNDER:
    painter.ovalGradient(-125+40*drift,-100,1250,420,0x69546173,0);
    break;
   case DRIZZLE:case RAIN:case HEAVY_RAIN:
    painter.ovalGradient(-20,230+6*drift,1050,205,0x28445d73,0);
    break;
   case FOG:
    painter.ovalGradient(-40+25*drift,95,1080,250,0x28e9edf0,0);
    break;
   case SNOW:
    painter.ovalGradient(80,260+4*drift,840,120,0x43e6f1fa,0);
    break;
   default:break;
  }
  WeatherLayer.Partition particles=WeatherLayer.sampleLayered(climate,season.season,light,seconds);
  ScenePainter.drawParticles(painter,camera,particles.back,climate,season,lighting,seconds,DepthLayer.FX);
  ScenePainter.drawParticles(painter,camera,particles.front,climate,season,lighting,seconds,DepthLayer.FX);
  // Keep the flash soft and limited to a single peak per two-second loop.
  if(climate.weather==SceneEngine.Weather.THUNDER && i>=5 && i<=7){
   painter.rect(0,0,1000,360,0,ScenePainter.opacity(0xe1ebff,i==6?.13f:.04f));
  }
  g.dispose();
  save(image,out,name+i);
 }
 static void termFrame(File out,int s,int i){
  BufferedImage b=newImage(320,160);
  Graphics2D g=b.createGraphics();Preview p=new Preview(g);
  SeasonScene.TermOverlay term=SeasonScene.term(s);
  float phase=i/(float)FRAMES;
  for(int j=0;j<9;j++){
   float x=320*WeatherLayer.unit(WeatherLayer.hash(j,s+7)+.05*Math.sin(2*Math.PI*phase+j));
   float y=160*WeatherLayer.unit(WeatherLayer.hash(j,s+31)+.04*Math.cos(2*Math.PI*phase+j));
   int tint=ScenePainter.opacity(term.accent,term.intensity);
   switch(term.kind){
    case MIST:p.ovalGradient(x-45,y-6,90,12,tint,0);break;
    case HEAT:p.line(x,y,x+3*(float)Math.sin(2*Math.PI*phase+j),y-9,1,tint);break;
    case SNOW:
     // Cultural solar-term snowfall, independent of actual meteorological snow.
     for(int k=0;k<(s==17?5:2);k++){
      float sx=320*WeatherLayer.unit(WeatherLayer.hash(j*5+k,s+71)+.025*Math.sin(2*Math.PI*phase+j));
      float sy=160*WeatherLayer.unit(WeatherLayer.hash(j*5+k,s+93)+phase);
      float radius=1.1f+2.0f*WeatherLayer.hash(j*5+k,43);
      p.ovalGradient(sx-radius,sy-radius,2*radius,2*radius,tint,0);
      p.ellipse(sx-radius*.32f,sy-radius*.32f,radius*.64f,radius*.64f,tint);
     }
     break;
    case FROST:case GLOW:
     y=116+y*.23f;
     p.ovalGradient(x-4,y-4,8,8,tint,0);break;
    default:
     p.save();p.translate(x,y);p.rotate(360*phase+j*29);
     p.ellipse(-2,-1,term.kind==WeatherLayer.Kind.PETAL?4:6,2,tint);p.restore();
   }
  }
  g.dispose();
  try{save(b,out,"ms_"+s+"_"+i);}catch(Exception e){throw new IllegalStateException(e);}
 }
 static void foregroundFrame(File out,SceneEngine.Season season,int i)throws Exception{
  BufferedImage b=newImage(288,144);
  Graphics2D g=b.createGraphics();
  Preview p=new Preview(g);
  g.scale(288.0/1000,144.0/360);
  double phase=i/8.0;
  ScenePainter.drawForeground(p,Camera.loop(phase),SeasonScene.of(season),
      new SceneEngine.Climate(-1,Float.NaN,Float.NaN),Lighting.of(SceneEngine.Light.DAY),
      phase*2*Math.PI/2.1);
  g.dispose();
  save(b,out,"pf_"+season.ordinal()+"_"+i);
 }
 static void midgroundFrame(File out,SceneEngine.Season season,int i)throws Exception{
  BufferedImage b=newImage(288,144);
  Graphics2D g=b.createGraphics();
  Preview p=new Preview(g);
  g.scale(288.0/1000,144.0/360);
  double phase=i/8.0;
  Camera cam=Camera.loop(phase);
  int tint=SeasonScene.of(season).farHaze;
  for(int j=0;j<5;j++){
   float x=WeatherLayer.hash(j,87)*1000+cam.offsetX(DepthLayer.MID,102);
   float y=180+WeatherLayer.hash(j,88)*88+cam.offsetY(DepthLayer.MID,29);
   float alpha=(float)(.09+.025*Math.cos(phase*2*Math.PI+j));
   p.ovalGradient(x-110,y,220,24,ScenePainter.opacity(tint,alpha),0);
  }
  g.dispose();
  save(b,out,"pm_"+season.ordinal()+"_"+i);
 }
 /** Flip digit tile (0-9) used by the glass flip clock. */
 static void digit(File out,int d){
  BufferedImage b=newImage(96,128);
  Graphics2D g=b.createGraphics();Preview p=new Preview(g);
  p.rect(2,2,90,122,12,0xc05a7187);
  p.rect(4,4,86,58,9,0x55ffffff);
  p.rect(4,64,86,58,9,0x40324359);
  p.text(String.valueOf(d),24,100,84,0xffffffff);
  g.dispose();
  try{save(b,out,"digit_"+d);}catch(Exception e){throw new IllegalStateException(e);}
 }
 /** Weekday glyph 0=Mon .. 6=Sun. */
 static void weekday(File out,int d){
  String[] glyph={"一","二","三","四","五","六","日"};
  BufferedImage b=newImage(96,96);
  Graphics2D g=b.createGraphics();Preview p=new Preview(g);
  p.rect(2,2,90,90,12,0x80334050);
  p.text(glyph[d],24,72,64,0xfff3f6ff);
  g.dispose();
  try{save(b,out,"weekday_"+d);}catch(Exception e){throw new IllegalStateException(e);}
 }
 static void weatherIcon(File out,SceneEngine.Weather w,int night){
  BufferedImage b=newImage(96,96);
  Graphics2D g=b.createGraphics();Preview p=new Preview(g);
  SceneEngine.Climate c=new SceneEngine.Climate(codeFor(w),2,Float.NaN);
  ScenePainter.weatherIcon(p,48,48,44,c,night==1?Lighting.of(SceneEngine.Light.NIGHT):Lighting.of(SceneEngine.Light.DAY));
  g.dispose();
  try{save(b,out,"wicon_"+w.ordinal()+"_"+(night==1?"n":"d"));}catch(Exception e){throw new IllegalStateException(e);}
 }
 static int codeFor(SceneEngine.Weather w){
  switch(w){case CLEAR:return 0;case CLOUD:return 2;case OVERCAST:return 3;case FOG:return 45;
   case DRIZZLE:return 51;case RAIN:return 61;case HEAVY_RAIN:return 65;case SNOW:return 71;
   case THUNDER:return 95;default:return -1;}
 }
 static BufferedImage masterScene(SceneEngine.Season season,SceneEngine.Light light,String term){
  int w=1920,h=Math.round(360f*w/1000f);
  BufferedImage b=newImage(w,h);
  Graphics2D g=b.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  g.scale(w/1000f,h/360f);
  Preview p=new Preview(g);
  SceneEngine.Frame f=new SceneEngine.Frame(SceneEngine.Cat.MON_MIKAN,season,term,light,SceneEngine.Action.WALK,.5f,.4f,1,.3f,.2f,.1f,0);
  boolean night=light==SceneEngine.Light.NIGHT||light==SceneEngine.Light.DEEP_NIGHT;
  SceneEngine.Climate c=new SceneEngine.Climate(night?0:2,4,22);
  FlipClock.Frame clock=FlipClock.at(ZonedDateTime.of(2026,12,8,light==SceneEngine.Light.DAY?14:light==SceneEngine.Light.DAWN?6:light==SceneEngine.Light.DUSK?18:22,0,0,0,java.time.ZoneId.of("Asia/Taipei")));
  ScenePainter.draw(p,f,c,clock,13.0,"桃園","22°C","多雲");
  g.dispose();
  return b;
 }
 /** Bakes AI-generated seasonal scene plates into widget background drawables (bg_<season>_<light>). */
 static void aiBackgrounds(File out,File aiDir)throws Exception{
  int baked=0;
  for(SceneEngine.Season s:SceneEngine.Season.values()){
   File src=new File(aiDir,"season_"+s.ordinal()+".png");
   if(!src.isFile())continue;
   BufferedImage img=ImageIO.read(src);
   if(img==null)continue;
   for(SceneEngine.Light light:SceneEngine.Light.values()){
    save(grade(img,light),out,"bg_"+s.ordinal()+"_"+light.ordinal());
    baked++;
   }
  }
  int terms=0;
  for(int term=0;term<24;term++){
   File src=new File(aiDir,"term_"+term+".png");
   if(!src.isFile())continue;
   BufferedImage img=ImageIO.read(src);
   if(img==null)throw new IllegalStateException("Unreadable solar-term art: "+src);
   for(SceneEngine.Light light:SceneEngine.Light.values()){
    save(grade(img,light),out,"bt_"+term+"_"+light.ordinal());
    terms++;
   }
  }
  System.out.println("AI solar-term backgrounds baked: "+terms+" of 120");
  System.out.println("AI scene backgrounds baked: "+baked+" from "+aiDir);
 }
 static int clamp(int v){return v<0?0:v>255?255:v;}
 static BufferedImage grade(BufferedImage src,SceneEngine.Light light){
  int w=1000,h=500;BufferedImage b=newImage(w,h);Graphics2D g=b.createGraphics();
  g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);
  g.setRenderingHint(RenderingHints.KEY_RENDERING,RenderingHints.VALUE_RENDER_QUALITY);
  double scale=Math.max(w/(double)src.getWidth(),h/(double)src.getHeight());
  int sw=(int)Math.ceil(src.getWidth()*scale),sh=(int)Math.ceil(src.getHeight()*scale);
  g.drawImage(src,(w-sw)/2,(h-sh)/2,sw,sh,null);g.dispose();
  float[][] gains={{.89f,.78f,.74f},{1,1,1},{.82f,.62f,.58f},{.52f,.56f,.82f},{.36f,.42f,.66f}};
  float[] gain=gains[light.ordinal()];
  for(int y=0;y<h;y++){
   for(int x=0;x<w;x++){
    int argb=b.getRGB(x,y);
    int edge=Math.min(Math.min(x,w-1-x),Math.min(y,h-1-y));
    int alpha=Math.round((argb>>>24)*Math.min(1,edge/20f));
    int r=clamp(Math.round(((argb>>>16)&255)*gain[0]));
    int gg=clamp(Math.round(((argb>>>8)&255)*gain[1]));
    int bb=clamp(Math.round((argb&255)*gain[2]));
    b.setRGB(x,y,(alpha<<24)|(r<<16)|(gg<<8)|bb);
   }
  }
  return b;
 }
 static String sha256(File f)throws Exception{
  MessageDigest md=MessageDigest.getInstance("SHA-256");
  byte[] buf=new byte[8192];try(java.io.FileInputStream in=new java.io.FileInputStream(f)){
   int n;while((n=in.read(buf))>0)md.update(buf,0,n);
  }
  StringBuilder sb=new StringBuilder();for(byte x:md.digest())sb.append(String.format("%02x",x));return sb.toString();
 }
 static void writeManifest(File dir,List<String[]> masters,String mastersNote)throws Exception{
  StringBuilder sb=new StringBuilder();
  sb.append("{\n");
  sb.append("  \"schema\": \"mikanweather-2.5d-assets/1\",\n");
  sb.append("  \"spec\": \"docs/UPGRADE_SPEC.md v2.2\",\n");
  sb.append("  \"license\": \"Original procedural assets for the private MikanWeather project.\",\n");
  sb.append("  \"coordinateSystem\": \"logical 1000x360; cat frames 192x144; masters width 1920 aspect-correct\",\n");
  sb.append("  \"layers\": [\n");
  DepthLayer[] layers=DepthLayer.BACK_TO_FRONT;
  for(int i=0;i<layers.length;i++){
   DepthLayer l=layers[i];
   sb.append("    {\"order\":").append(l.order).append(",\"name\":\"").append(l.name())
     .append("\",\"parallax\":").append(l.parallax).append("}").append(i<layers.length-1?",":"").append("\n");
  }
  sb.append("  ],\n");
  sb.append("  \"categories\": {\n");
  sb.append("    \"catFrames\": {\"prefix\":\"mc_\",\"cats\":7,\"actions\":").append(SceneEngine.Action.values().length)
    .append(",\"frames\":").append(FRAMES).append(",\"count\":").append(7*SceneEngine.Action.values().length*FRAMES).append("},\n");
  sb.append("    \"weatherFrames\": {\"prefix\":\"mw_\",\"categories\":16,\"frames\":").append(FRAMES)
    .append(",\"count\":").append(16*FRAMES).append("},\n");
  sb.append("    \"solarTermFrames\": {\"prefix\":\"ms_\",\"terms\":24,\"frames\":").append(FRAMES)
    .append(",\"count\":").append(24*FRAMES).append("},\n");
  sb.append("    \"flipDigits\": {\"prefix\":\"digit_\",\"count\":10},\n");
  sb.append("    \"weekdayGlyphs\": {\"prefix\":\"weekday_\",\"count\":7},\n");
  sb.append("    \"weatherIcons\": {\"prefix\":\"wicon_\",\"count\":").append(SceneEngine.Weather.values().length*2).append("}\n");
  sb.append("  },\n");
  sb.append("  \"masterNote\": \"").append(mastersNote.replace("\\","\\\\").replace("\"","\\\"")).append("\",\n");
  sb.append("  \"masters\": [\n");
  for(int i=0;i<masters.size();i++){
   String[] m=masters.get(i);
   sb.append("    {\"file\":\"").append(m[0]).append("\",\"w\":1920,\"h\":692,\"sha256\":\"").append(m[1]).append("\"}").append(i<masters.size()-1?",":"").append("\n");
  }
  sb.append("  ]\n}");
  try(Writer w=new OutputStreamWriter(new FileOutputStream(new File(dir,"manifest.json")),StandardCharsets.UTF_8)){
   w.write(sb.toString());
  }
 }
 public static void main(String[] args)throws Exception{
  if(args.length<1)throw new IllegalArgumentException("drawable output directory required (use '-' to skip drawables)");
  boolean skipDrawables="-".equals(args[0]);
  if(skipDrawables&&args.length<2)throw new IllegalArgumentException("metadata directory required when skipping drawables");
  if(!skipDrawables){
   File out=new File(args[0]);if(!out.mkdirs()&&!out.isDirectory())throw new IllegalStateException("asset directory");
   for(SceneEngine.Cat cat:SceneEngine.Cat.values())for(SceneEngine.Action action:SceneEngine.Action.values())
    for(int i=0;i<FRAMES;i++)catFrame(out,cat,action,i);
   for(SceneEngine.Weather weather:SceneEngine.Weather.values()){
    SceneEngine.Climate climate=new SceneEngine.Climate(codeFor(weather),Float.NaN,Float.NaN);
    for(int i=0;i<FRAMES;i++)weatherFrame(out,"mw_"+weather.ordinal()+"_",climate,SceneEngine.Light.DAY,i);
   }
   for(int i=0;i<FRAMES;i++){
    weatherFrame(out,"mw_night_",new SceneEngine.Climate(0,Float.NaN,Float.NaN),SceneEngine.Light.NIGHT,i);
    weatherFrame(out,"mw_wind_",new SceneEngine.Climate(-1,14,Float.NaN),SceneEngine.Light.DAY,i);
    weatherFrame(out,"mw_cold_",new SceneEngine.Climate(-1,Float.NaN,7),SceneEngine.Light.DAY,i);
    weatherFrame(out,"mw_heat_",new SceneEngine.Climate(-1,Float.NaN,34),SceneEngine.Light.DAY,i);
    weatherFrame(out,"mw_cold_wind_",new SceneEngine.Climate(-1,14,7),SceneEngine.Light.DAY,i);
    weatherFrame(out,"mw_heat_wind_",new SceneEngine.Climate(-1,14,34),SceneEngine.Light.DAY,i);
   }
   for(int s=0;s<24;s++)for(int i=0;i<FRAMES;i++)termFrame(out,s,i);
   for(SceneEngine.Season season:SceneEngine.Season.values())
    for(int i=0;i<8;i++){
     foregroundFrame(out,season,i);
     midgroundFrame(out,season,i);
    }
   for(int d=0;d<10;d++)digit(out,d);
   for(int d=0;d<7;d++)weekday(out,d);
   for(SceneEngine.Weather w:SceneEngine.Weather.values()){weatherIcon(out,w,0);weatherIcon(out,w,1);}
    System.out.println("Generated cat/weather/term/digit/weekday/icon assets into "+out);
    String aiDir=System.getenv("MIKAN_AI_DIR");
    if(aiDir!=null&&!aiDir.isEmpty()){
     try{aiBackgrounds(out,new File(aiDir));}catch(Exception e){throw new IllegalStateException("AI backgrounds: "+e,e);}
    }
   }

  if(args.length>=2){
   File meta=new File(args[1]);if(!meta.mkdirs()&&!meta.isDirectory())throw new IllegalStateException("metadata directory");
   List<String[]> masters=new ArrayList<>();
   String note="no master images rendered";
   if(args.length>=3&&"masters".equalsIgnoreCase(args[2])){
    File md=new File(meta,"master");if(!md.mkdirs()&&!md.isDirectory())throw new IllegalStateException("master directory");
    for(SceneEngine.Season s:SceneEngine.Season.values())for(SceneEngine.Light l:SceneEngine.Light.values()){
     String repTerm=new String[]{"春分","夏至","秋分","冬至"}[s.ordinal()];
     String name="scene_"+s.name()+"_"+l.name()+".png";
     save(masterScene(s,l,repTerm),md,name.substring(0,name.length()-4));
     masters.add(new String[]{name,sha256(new File(md,name))});
    }
    for(int i=0;i<24;i++){
     SeasonScene.TermOverlay o=SeasonScene.term(i);
     String name="term_"+i+"_"+o.name+".png";
     save(masterScene(o.season,SceneEngine.Light.DAY,o.name),md,name.substring(0,name.length()-4));
     masters.add(new String[]{name,sha256(new File(md,name))});
    }
    note="20 season x lighting masters + 24 solar-term masters, 1920 wide aspect-correct";
   }
   writeManifest(meta,masters,note);
   System.out.println("Manifest written to "+new File(meta,"manifest.json")+" ("+masters.size()+" masters, "+note+")");
  }
 }
}
