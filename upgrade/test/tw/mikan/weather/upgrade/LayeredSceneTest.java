package tw.mikan.weather.upgrade;
import java.awt.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.time.*;
import java.util.*;
/** Regression suite for the v2.2 seven-layer 2.5D scene: depth, parallax, lighting, seasons,
 *  24 solar terms, layered weather FX, occlusion ordering and a headless render smoke test. */
public final class LayeredSceneTest {
 static void check(boolean b,String m){if(!b)throw new AssertionError(m);}
 static ZonedDateTime t(int month,int day,int hour){return ZonedDateTime.of(2026,month,day,hour,0,0,0,ZoneId.of("Asia/Taipei"));}
 static SceneEngine.Frame frame(SceneEngine.Season s,SceneEngine.Light l,String term,SceneEngine.Action a){
  return new SceneEngine.Frame(SceneEngine.Cat.MON_MIKAN,s,term,l,a,.5f,.4f,1,.3f,.2f,.1f,0);
 }
 static final class Recorder implements ScenePainter.Surface {
  int ops; int texts; int fullRects; final java.util.ArrayList<String> labels=new java.util.ArrayList<>();
  private void n(){ops++;}
  public void save(){n();} public void restore(){n();} public void translate(float x,float y){n();}
  public void rotate(float d){n();} public void scale(float x,float y){n();}
  public void clipRect(float left,float top,float right,float bottom){n();}
  public void rect(float x,float y,float w,float h,float r,int c){n();if(w>=1000&&x<=0)fullRects++;}
  public void ellipse(float x,float y,float w,float h,int c){n();}
  public void ovalGradient(float x,float y,float w,float h,int a,int b){n();}
  public void line(float x1,float y1,float x2,float y2,float w,int c){n();}
  public void polygon(float[] xy,int c){n();}
  public void text(String s,float x,float y,float size,int c){n();texts++;labels.add(s);}
 }
 /** Minimal self-contained AWT surface used only for real-pixel validation in this desktop test. */
 static final class Raster implements ScenePainter.Surface {
  final BufferedImage img=new BufferedImage(1000,360,BufferedImage.TYPE_INT_ARGB);
  Graphics2D g;final ArrayDeque<Graphics2D> stack=new ArrayDeque<>();
  Raster(){g=img.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);}
  Color c(int v){return new Color(v,true);}
  public void save(){stack.push(g);g=(Graphics2D)g.create();}
  public void restore(){g.dispose();g=stack.pop();}
  public void translate(float x,float y){g.translate(x,y);}
  public void rotate(float d){g.rotate(Math.toRadians(d));}
  public void scale(float x,float y){g.scale(x,y);}
  public void clipRect(float left,float top,float right,float bottom){g.clip(new Rectangle2D.Float(left,top,right-left,bottom-top));}
  public void rect(float x,float y,float w,float h,float r,int v){g.setColor(c(v));g.fill(new RoundRectangle2D.Float(x,y,w,h,r*2,r*2));}
  public void ellipse(float x,float y,float w,float h,int v){g.setColor(c(v));g.fill(new Ellipse2D.Float(x,y,w,h));}
  public void ovalGradient(float x,float y,float w,float h,int a,int b){if(w<=0||h<=0)return;save();translate(x+w/2,y+h/2);scale(w/2,h/2);g.setPaint(new RadialGradientPaint(new Point2D.Float(-.2f,-.28f),1.35f,new float[]{0,1},new Color[]{c(a),c(b)}));g.fill(new Ellipse2D.Float(-1,-1,2,2));restore();}
  public void line(float x,float y,float xx,float yy,float w,int v){g.setColor(c(v));g.setStroke(new BasicStroke(w,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(new Line2D.Float(x,y,xx,yy));}
  public void polygon(float[] p,int v){Path2D.Float path=new Path2D.Float();path.moveTo(p[0],p[1]);for(int i=2;i<p.length;i+=2)path.lineTo(p[i],p[i+1]);path.closePath();g.setColor(c(v));g.fill(path);}
  public void text(String s,float x,float y,float size,int v){g.setColor(c(v));g.setFont(new Font("SansSerif",Font.BOLD,Math.round(size)));g.drawString(s==null?"":s,x,y);}
  BufferedImage result(){g.dispose();return img;}
 }
 static BufferedImage render(SceneEngine.Season s,SceneEngine.Light l,int code,float wind,String term,SceneEngine.Action a,double seconds){
  Raster r=new Raster();
  SceneEngine.Climate cl=new SceneEngine.Climate(code,wind,20);
  ScenePainter.draw(r,frame(s,l,term,a),cl,FlipClock.at(t(12,8,14)),seconds,"Taoyuan","24°C","weather");
  return r.result();
 }
 static double meanLum(BufferedImage b){long sum=0,n=0;for(int y=0;y<b.getHeight();y+=3)for(int x=0;x<b.getWidth();x+=3){int p=b.getRGB(x,y);sum+=(((p>>16)&255)*299+((p>>8)&255)*587+(p&255)*114)/1000;n++;}return (double)sum/n;}
 static double meanLumBand(BufferedImage b,int y0,int y1){long sum=0,n=0;for(int y=y0;y<y1;y+=2)for(int x=0;x<b.getWidth();x+=3){int p=b.getRGB(x,y);sum+=(((p>>16)&255)*299+((p>>8)&255)*587+(p&255)*114)/1000;n++;}return (double)sum/n;}
 static int distinctFill(BufferedImage b){HashSet<Integer> set=new HashSet<>();for(int y=0;y<b.getHeight();y+=2)for(int x=0;x<b.getWidth();x+=2)set.add(b.getRGB(x,y));return set.size();}
 static int opaque(BufferedImage b){int n=0,t=0;for(int y=0;y<b.getHeight();y+=3)for(int x=0;x<b.getWidth();x+=3){t++;if(((b.getRGB(x,y)>>>24)&255)>200)n++;}return 100*n/t;}
 public static void main(String[] args){
  java.time.ZoneId tw=java.time.ZoneId.of("Asia/Taipei");
  Sunlight summer=Sunlight.forCity(0,java.time.LocalDate.of(2026,6,21));
  Sunlight winter=Sunlight.forCity(0,java.time.LocalDate.of(2026,12,21));
  check(summer.sunrise.atZone(tw).getHour()==5 && winter.sunrise.atZone(tw).getHour()==6,
      "Taipei sunrise moves with the season");
  check(summer.sunset.atZone(tw).getHour()==18 && winter.sunset.atZone(tw).getHour()==17,
      "Taipei sunset moves with the season");
  check(!Sunlight.forCity(6,java.time.LocalDate.of(2026,6,21)).sunrise.equals(summer.sunrise),
      "selected location changes sunrise");
  SeasonScene.Transition spring=SeasonScene.transition(315);
  check(spring.from==SceneEngine.Season.WINTER && spring.to==SceneEngine.Season.SPRING
      && Math.abs(spring.mix-.5f)<.01,"winter-to-spring blends across longitude wrap");
  check(SeasonScene.transition(90).from==SceneEngine.Season.SUMMER,"stable season");
  Lighting dawn=Lighting.at(java.time.LocalTime.of(5,0));
  check(dawn.skyTop!=Lighting.of(SceneEngine.Light.DAWN).skyTop
      && dawn.skyTop!=Lighting.of(SceneEngine.Light.DEEP_NIGHT).skyTop,"dawn blends both grades");
  SeasonScene.TermOverlay before=SeasonScene.atmosphere(359.999);
  SeasonScene.TermOverlay after=SeasonScene.atmosphere(.001);
  check(before.index==23 && after.index==0 && Math.abs(before.intensity-after.intensity)<.01,
      "solar grade is continuous across 360-degree seam");
  // 1. Seven layers, strict back-to-front order, UI last and non-parallaxing.
  check(DepthLayer.BACK_TO_FRONT.length==7,"seven layers");
  check(DepthLayer.BACK_TO_FRONT[6]==DepthLayer.UI,"UI is nearest/last");
  for(int i=1;i<DepthLayer.BACK_TO_FRONT.length;i++)
   check(DepthLayer.BACK_TO_FRONT[i].order>DepthLayer.BACK_TO_FRONT[i-1].order,"order ascending "+i);
  check(DepthLayer.UI.parallax==0f,"UI does not parallax");
  for(int i=1;i<6;i++)
   check(DepthLayer.values()[i].parallax>=DepthLayer.values()[i-1].parallax,"parallax monotonic "+i);

  // 2. Camera parallax: equal span produces strictly increasing offsets with depth; UI stays fixed.
  Camera cam=Camera.drift(12.5,0.3f);
  float prev=Float.NEGATIVE_INFINITY;
  for(DepthLayer l:new DepthLayer[]{DepthLayer.SKY,DepthLayer.FAR,DepthLayer.MID,DepthLayer.FOREGROUND,DepthLayer.CAT,DepthLayer.FX}){
   float off=Math.abs(cam.offsetX(l,100));
   check(off>prev,"depth offset grows "+l);
   prev=off;
  }
  check(cam.offsetX(DepthLayer.UI,100)==0f&&cam.offsetY(DepthLayer.UI,100)==0f,"UI offset zero");
  boolean rejected=false;try{Camera.drift(Double.NaN,0f);}catch(IllegalArgumentException e){rejected=true;}check(rejected,"bad time rejected");
  // Deterministic for identical time.
  check(Camera.drift(7.0,0.2f).x==Camera.drift(7.0,0.2f).x,"camera deterministic");

  // 3. Five lighting states are distinct and well formed.
  Set<Integer> tops=new HashSet<>();
  for(SceneEngine.Light l:SceneEngine.Light.values()){
   Lighting li=Lighting.of(l);tops.add(li.skyTop);
   check(li.sunRadius>0&&Float.isFinite(li.sunX)&&Float.isFinite(li.shadowStrength),"lighting finite "+l);
  }
  check(tops.size()==5,"five distinct sky palettes");
  check(Lighting.of(SceneEngine.Light.NIGHT).night()&&!Lighting.of(SceneEngine.Light.DAY).night(),"night flag");

  // 4. Four season bases + 24 solar terms, seasonal consistency.
  Set<Integer> grounds=new HashSet<>();
  for(SceneEngine.Season s:SceneEngine.Season.values())grounds.add(SeasonScene.of(s).groundTone);
  check(grounds.size()==4,"four distinct season grounds");
  String[] names=SeasonScene.termNames();
  check(names.length==24,"24 term names");
  check(new HashSet<>(Arrays.asList(names)).size()==24,"term names unique");
  for(int i=0;i<24;i++){
   SeasonScene.TermOverlay o=SeasonScene.term(i);
   check(o.name.equals(names[i]),"term name order "+i);
   check(o.season==SceneEngine.Season.values()[((i+3)%24)/6],"term season "+i);
   check(SeasonScene.termByName(names[i]).index==i,"term lookup "+i);
  }
  check(SeasonScene.term(17).season==SceneEngine.Season.WINTER,"大雪 winter");
  check(SeasonScene.term(23).season==SceneEngine.Season.SPRING,"驚蟄 spring");

  // 5. Layered weather FX is driven by observed data, split into back/front sub-passes.
  SceneEngine.Season wi=SceneEngine.Season.WINTER;
  WeatherLayer.Partition rain=WeatherLayer.sampleLayered(new SceneEngine.Climate(65,12,15),wi,SceneEngine.Light.DAY,1.5);
  check(rain.back.length>0&&rain.front.length>0,"rain split back/front");
  check(kinds(rain).contains(WeatherLayer.Kind.RAIN),"rain particles");
  check(kinds(rain).contains(WeatherLayer.Kind.SPLASH),"rain splashes");
  check(kinds(rain).contains(WeatherLayer.Kind.RIPPLE),"rain ripples");
  WeatherLayer.Partition snow=WeatherLayer.sampleLayered(new SceneEngine.Climate(75,3,-2),wi,SceneEngine.Light.DAY,2.0);
  check(kinds(snow).contains(WeatherLayer.Kind.SNOW),"snow particles");
  WeatherLayer.Partition fog=WeatherLayer.sampleLayered(new SceneEngine.Climate(45,1,10),wi,SceneEngine.Light.DAWN,2.0);
  check(kinds(fog).contains(WeatherLayer.Kind.MIST),"fog mist");
  WeatherLayer.Partition clearDay=WeatherLayer.sampleLayered(new SceneEngine.Climate(0,2,20),SceneEngine.Season.SUMMER,SceneEngine.Light.DAY,3);
  check(!kinds(clearDay).contains(WeatherLayer.Kind.RAIN)&&!kinds(clearDay).contains(WeatherLayer.Kind.SNOW),"clear has no precipitation");
  WeatherLayer.Partition clearNight=WeatherLayer.sampleLayered(new SceneEngine.Climate(0,1,18),SceneEngine.Season.SUMMER,SceneEngine.Light.DEEP_NIGHT,3);
  check(kinds(clearNight).contains(WeatherLayer.Kind.STAR),"night stars");
  check(kinds(clearNight).contains(WeatherLayer.Kind.GLOW),"moon glow");
  WeatherLayer.Partition windy=WeatherLayer.sampleLayered(new SceneEngine.Climate(0,18,20),SceneEngine.Season.SPRING,SceneEngine.Light.DAY,3);
  check(kinds(windy).contains(WeatherLayer.Kind.WIND),"strong wind streaks");
  WeatherLayer.Partition cold=WeatherLayer.sampleLayered(new SceneEngine.Climate(2,1,4),wi,SceneEngine.Light.DAY,3);
  check(kinds(cold).contains(WeatherLayer.Kind.FROST),"cold frost");
  WeatherLayer.Partition hot=WeatherLayer.sampleLayered(new SceneEngine.Climate(0,1,35),SceneEngine.Season.SUMMER,SceneEngine.Light.DAY,3);
  check(kinds(hot).contains(WeatherLayer.Kind.HEAT),"hot shimmer");
  // Solar term alone must never fabricate observed precipitation.
  WeatherLayer.Partition winterTermClear=WeatherLayer.sampleLayered(new SceneEngine.Climate(0,1,8),wi,SceneEngine.Light.DAY,3);
  check(!kinds(winterTermClear).contains(WeatherLayer.Kind.SNOW),"大雪 term does not fake snow");

  // 6. Headless render smoke: every season x light x representative weather composes all layers.
  int[][] codes={{0,0},{2,4},{3,6},{51,5},{65,12},{95,14},{45,2},{71,-3}};
  String[] weatherNames={"clear","cloud","overcast","drizzle","heavy","thunder","fog","snow"};
  int frameCount=0;
  for(SceneEngine.Season s:SceneEngine.Season.values())
   for(SceneEngine.Light l:SceneEngine.Light.values())
    for(int w=0;w<codes.length;w++){
     SceneEngine.Climate climate=new SceneEngine.Climate(codes[w][0],codes[w][1],w==7?Float.NaN:22);
     SceneEngine.Frame f=frame(s,l,SeasonScene.term((s.ordinal()*6)+2).name,SceneEngine.Action.WALK);
     FlipClock.Frame clock=FlipClock.at(t(12,8,14));
     Recorder r=new Recorder();
     ScenePainter.draw(r,f,climate,clock,12.3+s.ordinal(),"Taoyuan","24°C",weatherNames[w]);
     check(r.ops>120,"composed scene has depth "+s+"/"+l+"/"+weatherNames[w]+" ops="+r.ops);
     check(r.texts>0,"UI text drawn");
     check(r.fullRects>0,"lighting grade applied");
     frameCount++;
    }
  // 7. UI must stay legible: null/incomplete data is handled without throwing.
  Recorder r=new Recorder();
  ScenePainter.draw(r,frame(SceneEngine.Season.WINTER,SceneEngine.Light.NIGHT,"大雪",SceneEngine.Action.SLEEP),
      new SceneEngine.Climate(-1,Float.NaN,Float.NaN),FlipClock.at(t(1,1,0)),0.0,null,null,null);
  check(r.ops>0,"null data renders safely");

  // 7b. Real-pixel validation on a self-contained raster surface.
  BufferedImage day=render(SceneEngine.Season.SPRING,SceneEngine.Light.DAY,0,3,"春分",SceneEngine.Action.WALK,5.0);
  BufferedImage night=render(SceneEngine.Season.SPRING,SceneEngine.Light.DEEP_NIGHT,0,1,"春分",SceneEngine.Action.SLEEP,5.0);
  BufferedImage rainy=render(SceneEngine.Season.AUTUMN,SceneEngine.Light.DUSK,65,12,"霜降",SceneEngine.Action.SHELTER,5.0);
  check(opaque(day)>=98,"scene fills the canvas");
  check(distinctFill(day)>500,"day scene has rich layered colour");
  check(distinctFill(rainy)>400,"rain scene has rich layered colour");
  check(meanLum(day)>meanLum(night)+12,"deep night is darker than day");
  check(meanLumBand(day,0,90)>meanLumBand(night,0,90)+18,"night sky is darker than day sky");
  check(meanLum(day)>meanLum(rainy),"rainy dusk is darker than clear day");
  long changed=0,total=0;
  for(int y=0;y<360;y+=4)for(int x=0;x<1000;x+=4){
   total++;
   int a=day.getRGB(x,y),b=rainy.getRGB(x,y);
   if(Math.abs(((a>>16)&255)-((b>>16)&255))+Math.abs(((a>>8)&255)-((b>>8)&255))+Math.abs((a&255)-(b&255))>24)changed++;
  }
  check(changed*100/total>30,"weather/lighting visibly changes the scene ("+(changed*100/total)+"%)");

  // 8. Flip clock still animates real digit flips through the renderer.
  FlipClock.Frame midnight=FlipClock.at(ZonedDateTime.of(2026,12,9,0,0,0,200000000,ZoneId.of("Asia/Taipei")));
  check(midnight.time[0].oldValue=='2'&&midnight.time[0].newValue=='0',"midnight flip preserved");

  System.out.println("PASS: 7 layers, depth-ordered parallax, fixed UI, 5 lighting states, 4 seasons, 24 unique solar terms, layered weather back/front FX, observed-data gating, "+frameCount+" composed headless frames, safe null handling.");
 }
 static Set<WeatherLayer.Kind> kinds(WeatherLayer.Partition p){
  Set<WeatherLayer.Kind> set=EnumSet.noneOf(WeatherLayer.Kind.class);
  for(WeatherLayer.Particle x:p.back)set.add(x.kind);
  for(WeatherLayer.Particle x:p.front)set.add(x.kind);
  return set;
 }
}
