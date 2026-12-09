package tw.mikan.weather.upgrade;
/**
 * Shared renderer for the Android Canvas adapter and the desktop regression preview.
 * Coordinates: 1000x360 logical units. The scene is composed as the seven mandated 2.5D layers
 * (spec v2.2 section 12), far to near:
 *
 * <pre>
 *   1 SKY        sky gradient, sun/moon, stars, distant clouds   (small parallax)
 *   2 FAR        far mountain ridges + atmospheric haze
 *   3 MID        mid-ground terrain, season + solar-term scenery
 *   4 FOREGROUND near ground and (in a later pass) occluding plants
 *   5 CAT        independent cartoon cat + ground contact shadow
 *   6 FX         realistic weather particles, fog, light (back/front sub-passes)
 *   7 UI         transparent glass flip clock + information panel (fixed, no parallax)
 * </pre>
 *
 * <p>Weather and nature layers are rendered realistically; the cat keeps its own cartoon style.
 * Procedural rig artwork remains regression stand-in quality, not final hand-painted art, but it is
 * animated, layered and depth-correct rather than a single flat image.</p>
 */
public final class ScenePainter {
 public interface Surface {
  void save(); void restore(); void translate(float x,float y); void rotate(float degrees); void scale(float x,float y);
  void clipRect(float left,float top,float right,float bottom);
  void rect(float x,float y,float w,float h,float radius,int color);
  void ellipse(float x,float y,float w,float h,int color);
  void ovalGradient(float x,float y,float w,float h,int light,int dark);
  void line(float x1,float y1,float x2,float y2,float width,int color);
  void polygon(float[] xy,int color);
  void text(String text,float x,float y,float size,int color);
 }
 static final float W=1000, H=360;
 static int rgb(int color){return 0xff000000|color;}
 static int opacity(int color,float a){return (Math.max(0,Math.min(255,Math.round(a*255)))<<24)|(color&0xffffff);}
 static int shade(int c,float a){return rgb((Math.min(255,Math.round(((c>>16)&255)*a))<<16)|(Math.min(255,Math.round(((c>>8)&255)*a))<<8)|Math.min(255,Math.round((c&255)*a)));}
 static int lerp(int a,int b,float t){
  t=Math.max(0,Math.min(1,t));
  int ar=(a>>16)&255,ag=(a>>8)&255,ab=a&255,br=(b>>16)&255,bg=(b>>8)&255,bb=b&255;
  return rgb((Math.round(ar+(br-ar)*t)<<16)|(Math.round(ag+(bg-ag)*t)<<8)|Math.round(ab+(bb-ab)*t));
 }
 static float windNorm(SceneEngine.Climate w){return Float.isFinite(w.wind)?Math.max(0,Math.min(1,w.wind/20)):.0f;}

 public static void draw(Surface g,SceneEngine.Frame frame,SceneEngine.Climate climate,FlipClock.Frame clock,double seconds,String city,String temperature,String condition){
  draw(g,frame,climate,clock,seconds,city,temperature,condition,Lighting.of(frame.light),
      SeasonScene.termByName(frame.term));
 }

 static void draw(Surface g,SceneEngine.Frame frame,SceneEngine.Climate climate,FlipClock.Frame clock,
                  double seconds,String city,String temperature,String condition,Lighting light,
                  SeasonScene.TermOverlay term){
  Camera cam=Camera.drift(seconds,windNorm(climate));
  SeasonScene season=SeasonScene.of(frame.season);
  WeatherLayer.Partition fx=WeatherLayer.sampleLayered(climate,frame.season,frame.light,seconds);
  drawSky(g,cam,light,climate,frame,seconds);
  drawFar(g,cam,season,light,seconds);
  drawMid(g,cam,season,term,light,climate,seconds);
  drawGround(g,cam,season,climate,light,seconds);
  drawParticles(g,cam,fx.back,climate,season,light,seconds,DepthLayer.FX);
  drawCatLayer(g,cam,frame,light,seconds);
  drawForeground(g,cam,season,climate,light,seconds);
  drawParticles(g,cam,fx.front,climate,season,light,seconds,DepthLayer.FX);
  drawLightning(g,climate,seconds);
  drawGrade(g,light,climate,seconds);
  drawUi(g,clock,frame,climate,light,seconds,city,temperature,condition);
 }

 /* ---- Layer 1: sky, sun/moon, stars, distant clouds ---- */
 static void drawSky(Surface g,Camera cam,Lighting light,SceneEngine.Climate climate,SceneEngine.Frame frame,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.SKY,40),cam.offsetY(DepthLayer.SKY,10));
  vertical(g,-80,-40,W+160,H*1.25f,light.skyTop,light.skyMid,light.skyHorizon,28);
  if(light.starAlpha>0){
   for(int i=0;i<44;i++){
    float sx=WeatherLayer.hash(i,1)*W, sy=WeatherLayer.hash(i,2)*H*.52f;
    float tw=.55f+.45f*(float)Math.abs(Math.sin(seconds*.9+i));
    float r=1.2f+2.2f*WeatherLayer.hash(i,3);
    g.ellipse(sx,sy,r,r,opacity(0xf4f8ff,light.starAlpha*tw*.9f));
   }
  }
  float sx=light.sunX*W, sy=light.sunY*H;
  if(light.night()){
   g.ovalGradient(sx-90,sy-90,180,180,opacity(0xdfe7ff,.16f),0x00ffffff);
   g.ovalGradient(sx-light.sunRadius,sy-light.sunRadius,light.sunRadius*2,light.sunRadius*2,0xffe6eeff,0xffc3cfe8);
   g.ellipse(sx-6,sy-5,10,10,opacity(0x9fb0c8,.5f));g.ellipse(sx+4,sy+3,6,6,opacity(0x9fb0c8,.4f));
  }else{
   float glow=light.warmth>.4f?.34f:.22f;
   g.ovalGradient(sx-170,sy-170,340,340,opacity(light.sunColor,glow),0x00ffffff);
   g.ovalGradient(sx-light.sunRadius,sy-light.sunRadius,light.sunRadius*2,light.sunRadius*2,0xfffff6df,light.sunColor);
  }
  float drift=WeatherLayer.unit(frame.cloudOffset*.6+seconds*.004);
  for(int i=0;i<6;i++){
   float cx=WeatherLayer.unit(WeatherLayer.hash(i,11)+drift+i*.18f)*W*1.1f-60;
   float cy=40+WeatherLayer.hash(i,12)*H*.22f;
   float cw=200+180*WeatherLayer.hash(i,13);
   int cloudTint=lerp(0xf3f7ff,light.skyHorizon,.35f);
   g.ovalGradient(cx-cw/2,cy-30,cw,64,opacity(cloudTint,.42f+.18f*WeatherLayer.hash(i,14)),0x00ffffff);
  }
  g.restore();
 }

 /* ---- Layer 2: far mountains + haze ---- */
 static void drawFar(Surface g,Camera cam,SeasonScene season,Lighting light,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.FAR,74),cam.offsetY(DepthLayer.FAR,18));
  g.rect(-100,148,W+200,150,0,opacity(season.farHaze,.55f));
  ridge(g,168,58,shade(season.farTone,.72f),1.1f,seconds);
  ridge(g,196,44,season.farTone,2.3f,seconds);
  if(season.season==SceneEngine.Season.WINTER){
   ridge(g,196,44,lerp(season.farTone,0xffffff,.5f),2.3f,seconds);
  }
  g.rect(-100,150,W+200,80,0,opacity(season.farHaze,.22f));
  g.restore();
 }

 static void ridge(Surface g,float base,float amp,int color,float phase,double seconds){
  int seg=16;float[] pts=new float[(seg+3)*2];int k=0;
  pts[k++]=-120;pts[k++]=H;
  for(int i=0;i<=seg;i++){
   float x=-120+(W+240f)*i/seg;
   float y=base-amp*(.45f+.55f*(float)Math.abs(Math.sin(i*1.25+phase+seconds*.01)));
   pts[k++]=x;pts[k++]=y;
  }
  pts[k++]=W+120;pts[k++]=H;
  g.polygon(pts,color);
 }

 /* ---- Layer 3: mid terrain + season / solar-term scenery ---- */
 static void drawMid(Surface g,Camera cam,SeasonScene season,SeasonScene.TermOverlay term,Lighting light,SceneEngine.Climate climate,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.MID,116),cam.offsetY(DepthLayer.MID,28));
  vertical(g,-80,215,W+160,150,season.midTone,season.groundTone,shade(season.groundDeep,.8f),12);
  if(term.intensity>0)g.rect(-80,150,W+160,120,0,opacity(term.accent,term.intensity*.16f));
  float wind=windNorm(climate);
  int trees=20;
  for(int i=0;i<trees;i++){
   float x=WeatherLayer.hash(i,31)*W;
   float sway=(float)Math.sin(seconds*1.6+i+wind*4)*wind*10f;
   float h=18+22*WeatherLayer.hash(i,32);
   int tc=shade(season.foliage,.75f+.2f*WeatherLayer.hash(i,33));
   g.line(x,235,x+sway,235-h,3f+1.5f*WeatherLayer.hash(i,34),tc);
   g.ellipse(x+sway-8,235-h-8,16,16,opacity(tc,.9f));
  }
  g.restore();
 }

 /* ---- Layer 4a: near ground band (behind cat) ---- */
 static void drawGround(Surface g,Camera cam,SeasonScene season,SceneEngine.Climate climate,Lighting light,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.FOREGROUND,150),cam.offsetY(DepthLayer.FOREGROUND,34));
  vertical(g,-80,250,W+160,150,season.groundTone,season.groundDeep,shade(season.groundDeep,.7f),10);
  for(int i=0;i<26;i++){
   float x=WeatherLayer.hash(i,41)*W, y=262+WeatherLayer.hash(i,42)*92;
   g.line(x,y,x+30+40*WeatherLayer.hash(i,43),y,1f,opacity(0xffffff,.05f+.05f*WeatherLayer.hash(i,44)));
  }
  boolean wet=climate.precipitation()&&climate.weather!=SceneEngine.Weather.SNOW;
  if(wet){
   for(int i=0;i<14;i++){
    float x=WeatherLayer.hash(i,51)*W, y=280+WeatherLayer.hash(i,52)*70;
    g.line(x,y,x+40+60*WeatherLayer.hash(i,53),y-2,1.2f,opacity(0xcfe6ff,.10f+.10f*WeatherLayer.hash(i,54)));
   }
  }
  if(climate.weather==SceneEngine.Weather.SNOW||climate.cold()){
   for(int i=0;i<18;i++){
    float x=WeatherLayer.hash(i,61)*W, y=290+WeatherLayer.hash(i,62)*66;
    g.ovalGradient(x-24,y-6,48,14,opacity(0xffffff,.5f),0x00ffffff);
   }
  }
  g.restore();
 }

 /* ---- Layer 5: cat + contact shadow ---- */
 static void drawCatLayer(Surface g,Camera cam,SceneEngine.Frame frame,Lighting light,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.CAT,172),cam.offsetY(DepthLayer.CAT,42));
  float cx=398+(frame.x-.18f)/.64f*245;
  g.ovalGradient(cx-92,300,184,28,opacity(light.shadowColor,light.shadowStrength*.55f),0x00ffffff);
  MotionRig.Pose pose=MotionRig.sample(frame.cat,frame.action,frame.phase,seconds);
  MotionRig.Profile f=MotionRig.profile(frame.cat);
  cat(g,cx,278,frame.direction,f,frame.cat,pose);
  g.restore();
 }

 /* ---- Layer 4b: foreground occluders drawn over the cat's feet ---- */
 static void drawForeground(Surface g,Camera cam,SeasonScene season,SceneEngine.Climate climate,Lighting light,double seconds){
  g.save();g.translate(cam.offsetX(DepthLayer.FOREGROUND,196),cam.offsetY(DepthLayer.FOREGROUND,46));
  float wind=windNorm(climate);
  int blades=46;
  for(int i=0;i<blades;i++){
   float x=-40+(W+80f)*i/blades+WeatherLayer.hash(i,71)*14;
   float baseY=H-4-WeatherLayer.hash(i,72)*18;
   float h=22+34*WeatherLayer.hash(i,73);
   float sway=(float)Math.sin(seconds*2.1+i*.7+wind*5)* (4+22*wind);
   int tc=shade(season.foliage,.5f+.35f*WeatherLayer.hash(i,74));
   g.line(x,baseY,x+sway,baseY-h,2.2f+1.6f*WeatherLayer.hash(i,75),tc);
  }
  g.ovalGradient(-60,H-26,220,60,opacity(shade(season.foliage,.5f),.6f),0x00ffffff);
  g.ovalGradient(W-160,H-26,220,60,opacity(shade(season.foliage,.5f),.6f),0x00ffffff);
  g.restore();
 }

 /* ---- Layer 6: weather FX (front or back sub-pass) ---- */
 static void drawParticles(Surface g,Camera cam,WeatherLayer.Particle[] particles,SceneEngine.Climate climate,SeasonScene season,Lighting light,double seconds,DepthLayer layer){
  for(WeatherLayer.Particle p:particles){
   float dx=cam.offsetX(layer,210*p.depth), dy=cam.offsetY(layer,52*p.depth);
   float x=p.x*W+dx, y=p.y*H+dy;
   switch(p.kind){
    case RAIN: g.line(x,y,x-7-p.angle*.5f-(1-p.depth)*8,y+p.length*H*2.2f,1.1f+1.6f*p.depth,opacity(0xd5e7ff,p.opacity)); break;
    case SNOW: g.ellipse(x,y,3f+4f*p.depth,3f+4f*p.depth,opacity(0xffffff,p.opacity)); break;
    case FOG: case MIST: { float w=p.length*W*.7f; g.ovalGradient(x-w/2,y-22,w,46,opacity(0xf4f9ff,p.opacity*(p.kind==WeatherLayer.Kind.MIST?.8f:.55f)),0x00ffffff);} break;
    case CLOUD: { float w=p.length*W*.7f; g.ovalGradient(x-w/2,y-30,w,70,opacity(0xf3f7ff,p.opacity),0x00ffffff);} break;
    case LEAF: case PETAL: g.save();g.translate(x,y);g.rotate(p.angle);g.ellipse(-6,-2.5f,12,5,opacity(p.kind==WeatherLayer.Kind.LEAF?0xe6a142:0xffb9d5,p.opacity));g.restore(); break;
    case HEAT: g.line(x,y,x+3*((float)Math.sin(seconds*4+x)),y-10,1.1f,opacity(0xffffff,p.opacity)); break;
    case STAR: g.ellipse(x,y,1.8f,1.8f,opacity(0xffffff,p.opacity)); break;
    case SPLASH: { float s=p.length*W; g.line(x-s,y,x-s*.4f,y-4-8*p.opacity,1.3f,opacity(0xdfefff,p.opacity)); g.line(x+s*.4f,y-4-8*p.opacity,x+s,y,1.3f,opacity(0xdfefff,p.opacity)); } break;
    case RIPPLE: { float r=p.length*W; g.ellipse(x-r/2,y-1.5f,r,3f,opacity(0xbfe0ff,p.opacity)); g.ellipse(x-r/4,y-.8f,r/2,1.8f,opacity(0xffffff,p.opacity*.6f)); } break;
    case WIND: g.line(x,y,x+p.length*W,y-3,1.2f,opacity(0xffffff,p.opacity)); break;
    case FROST: g.ellipse(x,y,1.6f,1.6f,opacity(0xffffff,p.opacity)); g.line(x-3,y,x+3,y,.8f,opacity(0xdfefff,p.opacity*.7f)); break;
    case GLOW: { float w=p.length*W; g.ovalGradient(x-w/2,y-w/2,w,w,opacity(0xdfe7ff,p.opacity),0x00ffffff);} break;
    default: break;
   }
  }
 }

 static void drawLightning(Surface g,SceneEngine.Climate climate,double seconds){
  float flash=WeatherLayer.lightning(climate.weather,seconds);
  if(flash>0)g.rect(0,0,W,H,0,opacity(0xf4f7ff,flash));
 }

 /* ---- whole-scene grade (ambient light + warmth); never over the UI ---- */
 static void drawGrade(Surface g,Lighting light,SceneEngine.Climate climate,double seconds){
  if(light.ambient!=0)g.rect(0,0,W,H,0,light.ambient);
  float warm=Math.max(0,light.warmth-.35f);
  if(warm>0)g.rect(0,0,W,H,0,opacity(0xffb060,warm*.10f));
  // soft top/bottom depth shading
  g.rect(0,0,W,26,0,opacity(0x000000,.18f));
  g.rect(0,H-20,W,20,0,opacity(0x000000,.22f));
  if(climate.hot())g.rect(0,H*.55f,W,H*.45f,0,opacity(0xffe0a0,.05f));
 }

 /* ---- Layer 7: fixed transparent glass UI (no parallax) ---- */
 static void drawUi(Surface g,FlipClock.Frame clock,SceneEngine.Frame frame,SceneEngine.Climate climate,Lighting light,double seconds,String city,String temperature,String condition){
  glassPanel(g,18,20,372,196);
  drawDigits(g,clock.time,34,38,64,66,52);
  drawDigits(g,clock.date,34,122,30,34,21);
  float wp=clock.weekdayPhase;String wd=wp<.5f?clock.previousWeekday:clock.weekday;
  g.text(wd==null?"":wd,34,192,17,0xffeef3ff);
  g.text(frame.term==null?"":frame.term,34,212,15,opacity(0xd8e6ff,.95f));

  glassPanel(g,690,20,292,196);
  weatherIcon(g,928,54,26,climate,light);
  g.text(city==null?"":city,708,60,21,0xfff3f6ff);
  g.text(temperature==null?"":temperature,708,120,46,0xffffffff);
  g.text(condition==null?"":condition,708,152,17,0xffeef3ff);
  g.text(frame.season==null?"":seasonLabel(frame.season),708,178,15,opacity(0xd8e6ff,.95f));
  g.text(frame.term==null?"":frame.term,708,200,15,opacity(0xd8e6ff,.95f));
 }

 static void glassPanel(Surface g,float x,float y,float w,float h){
  g.rect(x,y,w,h,20,0x8a223040);
  g.rect(x+2,y+2,w-4,h*.52f,17,0x26ffffff);
  g.line(x+8,y+h*.5f,x+w-8,y+h*.5f,1f,0x1affffff);
  g.line(x+6,y+6,x+w-6,y+6,1.4f,0x40ffffff);
  g.line(x+6,y+h-6,x+w-6,y+h-6,1f,0x33000000);
 }

 static void weatherIcon(Surface g,float x,float y,float size,SceneEngine.Climate w,Lighting light){
  boolean night=light.night();
  SceneEngine.Weather weather=w.weather;
  if(weather==SceneEngine.Weather.CLEAR){
   if(night){g.ovalGradient(x-size*.5f,y-size*.5f,size,size,0xffe9efff,0xffb9c6e4);}
   else{g.ovalGradient(x-size*.5f,y-size*.5f,size,size,0xffffe9a8,0xffffb84d);}
   return;
  }
  int cloud=0xf2f6ff;
  g.ovalGradient(x-size*.6f,y,size*.9f,size*.62f,opacity(cloud,.95f),opacity(cloud,.4f));
  g.ovalGradient(x,y-size*.15f,size*.9f,size*.62f,opacity(cloud,.95f),opacity(cloud,.4f));
  if(weather==SceneEngine.Weather.RAIN||weather==SceneEngine.Weather.DRIZZLE||weather==SceneEngine.Weather.HEAVY_RAIN||weather==SceneEngine.Weather.THUNDER){
   for(int i=0;i<3;i++)g.line(x-size*.3f+i*size*.3f,y+size*.5f,x-size*.42f+i*size*.3f,y+size*.95f,1.4f,0xbfd5e7ff);
  }
  if(weather==SceneEngine.Weather.SNOW)
   for(int i=0;i<3;i++)g.ellipse(x-size*.3f+i*size*.3f,y+size*.6f,3,3,0xffffffff);
  if(weather==SceneEngine.Weather.THUNDER)g.line(x+size*.1f,y+size*.1f,x-size*.1f,y+size*.7f,2f,0xffffd24d);
  if(weather==SceneEngine.Weather.FOG)
   for(int i=0;i<3;i++)g.line(x-size*.6f,y+size*.3f+i*size*.22f,x+size*.6f,y+size*.3f+i*size*.22f,1.4f,0xaedfe8f2);
 }

 static String seasonLabel(SceneEngine.Season s){
  switch(s){case SPRING:return "春";case SUMMER:return "夏";case AUTUMN:return "秋";default:return "冬";}
 }

 /* ---- helpers ---- */
 static void vertical(Surface g,float x,float y,float w,float h,int top,int mid,int bottom,int steps){
  for(int i=0;i<steps;i++){
   float t=i/(float)(steps-1);
   int c=t<.5f?lerp(top,mid,t*2):lerp(mid,bottom,(t-.5f)*2);
   g.rect(x,y+h*i/steps,w,h/steps+1,0,rgb(c));
  }
 }

 static void drawDigits(Surface g,FlipClock.Digit[] digits,float x,float y,float w,float h,float size){
  for(FlipClock.Digit d:digits){
   if(!Character.isDigit(d.newValue)){
    g.text(String.valueOf(d.newValue),x+w*.3f,y+h*.72f,size,0xffffffff);
    x+=w*.48f;
    continue;
   }
   float half=h*.5f;
   digitHalf(g,d.newValue,x,y,w,h,size,true);
   digitHalf(g,d.phase<1?d.oldValue:d.newValue,x,y,w,h,size,false);
   if(d.phase<1){
    boolean top=d.phase<.5f;
    float squeeze=(float)Math.abs(Math.cos(Math.PI*d.phase));
    g.save();g.translate(x,y+half);g.scale(1,Math.max(.025f,squeeze));g.translate(-x,-y-half);
    digitHalf(g,top?d.oldValue:d.newValue,x,y,w,h,size,top);
    g.restore();
   }
   g.line(x+1,y+half,x+w-5,y+half,1.5f,0xa0223447);
   x+=w;
  }
 }

 private static void digitHalf(Surface g,char value,float x,float y,float w,float h,float size,boolean top){
  float half=h*.5f;
  g.save();
  g.clipRect(x,y+(top?0:half),x+w-4,y+(top?half:h));
  g.rect(x,y,w-4,h,7,top?0xff526c84:0xff354b62);
  g.text(String.valueOf(value),x+w*.2f,y+h*.73f,size,0xffffffff);
  g.restore();
 }

 static void limb(Surface g,float x,float y,float length,float hip,float knee,int coat,int paw){
  g.save();g.translate(x,y);g.rotate(hip);g.ellipse(-9,-5,18,length*.62f,coat);g.translate(0,length*.49f);g.rotate(knee);g.ellipse(-8,-4,16,length*.56f,coat);g.ellipse(-10,length*.44f,22,10,paw);g.restore();
 }
 static void cat(Surface g,float x,float y,int direction,MotionRig.Profile f,SceneEngine.Cat id,MotionRig.Pose p){
  int coat=rgb(f.coat),paw=rgb(f.chest);
  g.ovalGradient(x-75,y+37,150,21,0x66000000,0x00000000);
  g.save();g.translate(x,y+p.bodyY);g.scale(direction,1);g.rotate(p.bodyAngle);g.scale(p.bodyScale,1);
  float bw=110*f.body,hh=66*f.head,leg=48*f.legs;
  for(int i=1;i<4;i+=2)limb(g,i==1?bw*.27f:-bw*.28f,0,leg,p.hip[i],p.knee[i],shade(f.coat,.82f),shade(f.chest,.82f));
  g.save();g.translate(-bw*.45f,-10);g.rotate(-55+p.tailAngle);g.ellipse(-12,-62*f.tail,24,69*f.tail,coat);g.ellipse(-12,-68*f.tail,24,22,shade(f.markings,1.1f));g.restore();
  g.ellipse(-bw*.5f,-51,bw,70,coat);g.ellipse(bw*.19f,-31,31,48,paw);
  if(id==SceneEngine.Cat.FRI_HANA){g.ellipse(-bw*.32f,-42,33,28,rgb(0x4b423e));g.ellipse(-bw*.04f,-45,29,35,rgb(0xc87536));}
  if(id==SceneEngine.Cat.MON_MIKAN||id==SceneEngine.Cat.WED_SILVER||id==SceneEngine.Cat.SUN_CHUBBY){for(int i=0;i<3;i++)g.line(-bw*.3f+i*19,-44,-bw*.22f+i*19,-20,5,rgb(f.markings));}
  for(int i=0;i<4;i+=2)limb(g,i==0?bw*.28f:-bw*.28f,2,leg,p.hip[i],p.knee[i],coat,paw);
  g.save();g.translate(bw*.38f,-37);g.rotate(p.headAngle);
  ear(g, -hh*.29f, -hh*.31f, hh, f.ear, -1, p.earAngle, coat);
  ear(g, hh*.29f, -hh*.31f, hh, f.ear, 1, p.earAngle, coat);
  g.ellipse(-hh*.5f,-hh*.5f,hh,hh*.88f,coat);
  g.ellipse(-hh*.28f,-hh*.02f,hh*.57f,hh*.29f,paw);
  if(id==SceneEngine.Cat.SAT_PUDDING)g.ellipse(-hh*.36f,-hh*.31f,hh*.72f,hh*.53f,rgb(f.markings));
  if(id==SceneEngine.Cat.FRI_HANA){g.ellipse(-hh*.43f,-hh*.32f,hh*.32f,hh*.26f,rgb(0x453b35));g.ellipse(hh*.12f,-hh*.34f,hh*.3f,hh*.26f,rgb(0xd08a42));}
  if(id==SceneEngine.Cat.THU_KURO)g.ellipse(-hh*.095f,-hh*.48f,hh*.19f,hh*.62f,paw);
  for(int i=-1;i<=1;i+=2){float ex=i*hh*.21f,ey=-hh*.15f,eh=13*Math.max(.05f,p.eyeOpen);g.ellipse(ex-7,ey-eh/2,14,eh,rgb(f.eyes));g.ellipse(ex-3,ey-eh*.4f,6,eh*.8f,0xff202125);if(eh>4)g.ellipse(ex-4,ey-eh*.36f,3,3,0xffffffff);g.line(i*hh*.22f,4,i*hh*.48f,2,1,0x99ffffff);}
  g.polygon(new float[]{-4,0,4,0,0,4},0xffd88a91);g.ellipse(-4,5,8,2+8*p.mouthOpen,0xff6a3839);g.restore();g.restore();
 }
 private static void ear(Surface g, float x, float y, float head, float height, int side, float angle, int coat) {
  g.save();
  g.translate(x, y);
  g.scale(side, 1);
  g.rotate(angle);
  float tip = 27 * height;
  g.polygon(new float[]{-head*.19f, 1, head*.11f, -tip, head*.16f, head*.11f}, coat);
  g.polygon(new float[]{-head*.09f, 0, head*.08f, -tip*.62f, head*.09f, head*.05f}, 0xffd99c9c);
  g.restore();
 }
 private ScenePainter(){}
}
