package tw.mikan.weather.upgrade;
/** Shared renderer for Android Canvas and desktop regression preview. Coordinates: 1000x360.
 * Procedural rig artwork is a test stand-in, not final production character art. */
public final class ScenePainter {
 public interface Surface {
  void save(); void restore(); void translate(float x,float y); void rotate(float degrees); void scale(float x,float y);
  void rect(float x,float y,float w,float h,float radius,int color);
  void ellipse(float x,float y,float w,float h,int color);
  void ovalGradient(float x,float y,float w,float h,int light,int dark);
  void line(float x1,float y1,float x2,float y2,float width,int color);
  void polygon(float[] xy,int color);
  void text(String text,float x,float y,float size,int color);
 }
 static int rgb(int color){return 0xff000000|color;}
 static int opacity(int color,float a){return (Math.max(0,Math.min(255,Math.round(a*255)))<<24)|(color&0xffffff);}
 static int shade(int c,float a){return rgb((Math.min(255,Math.round(((c>>16)&255)*a))<<16)|(Math.min(255,Math.round(((c>>8)&255)*a))<<8)|Math.min(255,Math.round((c&255)*a)));}
 public static void draw(Surface g,SceneEngine.Frame frame,SceneEngine.Climate climate,FlipClock.Frame clock,double seconds,String city,String temperature,String condition){
  int tint=frame.light==SceneEngine.Light.DEEP_NIGHT?0x8a112544:frame.light==SceneEngine.Light.NIGHT?0x60182a50:frame.light==SceneEngine.Light.DUSK?0x40e4a264:frame.light==SceneEngine.Light.DAWN?0x37e6b98c:0x00000000;
  g.rect(0,0,1000,360,0,tint);
  for(WeatherLayer.Particle p:WeatherLayer.sample(climate,frame.season,frame.light,seconds)){
   float x=p.x*1000,y=p.y*360;switch(p.kind){
    case RAIN:g.line(x,y,x-6-p.angle*.35f,y+p.length*360,1.3f,opacity(0xd5e7ff,p.opacity));break;
    case SNOW:g.ellipse(x,y,4+p.length*200,4+p.length*200,opacity(0xffffff,p.opacity));break;
    case CLOUD:case FOG:g.ovalGradient(x-p.length*380,y-28,p.length*760,56,opacity(0xf4f9ff,p.opacity),0x00ffffff);break;
    case LEAF:case PETAL:g.save();g.translate(x,y);g.rotate(p.angle);g.ellipse(-5,-2,10,5,opacity(p.kind==WeatherLayer.Kind.LEAF?0xe6a142:0xffb9d5,p.opacity));g.restore();break;
    case HEAT:g.line(x,y,x+p.length*120,y-2,1.2f,opacity(0xffffff,p.opacity));break;
    case STAR:g.ellipse(x,y,2,2,opacity(0xffffff,p.opacity));break;
   }
  }
  g.rect(0,0,1000,360,0,opacity(0xf4f7ff,WeatherLayer.lightning(climate.weather,seconds)));
  MotionRig.Pose pose=MotionRig.sample(frame.cat,frame.action,frame.phase,seconds);MotionRig.Profile f=MotionRig.profile(frame.cat);
  float cx=398+(frame.x-.18f)/.64f*245;
  cat(g,cx,278,frame.direction,f,frame.cat,pose);
  g.rect(19,24,355,186,19,0x8033485c);g.rect(24,29,345,80,14,0x22ffffff);
  drawDigits(g,clock.time,37,42,59,77,55);drawDigits(g,clock.date,36,143,27,36,20);
  g.text(clock.weekday,37,196,17,0xfff3f6ff);
  g.rect(723,24,252,186,19,0x8033485c);g.rect(728,29,242,58,14,0x22ffffff);
  g.text(city,742,63,22,0xfff3f6ff);g.text(temperature,742,130,51,0xffffffff);g.text(condition,742,163,18,0xfff3f6ff);g.text(frame.term,742,192,18,0xfff3f6ff);
 }
 static void drawDigits(Surface g,FlipClock.Digit[] ds,float x,float y,float w,float h,float size){
  for(FlipClock.Digit d:ds){if(!Character.isDigit(d.newValue)){g.text(String.valueOf(d.newValue),x+w*.3f,y+h*.72f,size,0xffffffff);x+=w*.48f;continue;}
   g.rect(x,y,w-4,h,7,0x905a7187);g.rect(x+2,y+2,w-8,h*.46f,5,0x55ffffff);g.rect(x+2,y+h*.5f,w-8,h*.47f,5,0x50324359);
   g.text(String.valueOf(d.newValue),x+w*.2f,y+h*.73f,size,0xffffffff);
   if(d.phase<1){float squeeze=(float)Math.abs(Math.cos(Math.PI*d.phase));g.save();g.translate(x,y+h*.5f);g.scale(1,Math.max(.035f,squeeze));g.rect(0,-h*.5f,w-4,h,6,0xff7790a7);g.text(String.valueOf(d.phase<.5?d.oldValue:d.newValue),w*.2f,h*.23f,size,0xffffffff);g.restore();}
   g.line(x+1,y+h*.5f,x+w-5,y+h*.5f,1.5f,0xa0223447);x+=w;
  }
 }
 static void limb(Surface g,float x,float y,float length,float hip,float knee,int coat,int paw){
  g.save();g.translate(x,y);g.rotate(hip);g.ovalGradient(-9,-5,18,length*.62f,shade(coat,1.15f),shade(coat,.65f));g.translate(0,length*.49f);g.rotate(knee);g.ovalGradient(-8,-4,16,length*.56f,shade(coat,1.1f),shade(coat,.7f));g.ellipse(-10,length*.44f,22,10,paw);g.restore();
 }
 static void cat(Surface g,float x,float y,int direction,MotionRig.Profile f,SceneEngine.Cat id,MotionRig.Pose p){
  int coat=rgb(f.coat),dark=shade(f.coat,.62f),highlight=shade(f.coat,1.22f),paw=rgb(f.chest);
  g.ovalGradient(x-75,y+37,150,21,0x66000000,0x00000000);
  g.save();g.translate(x,y+p.bodyY);g.scale(direction,1);g.rotate(p.bodyAngle);g.scale(p.bodyScale,1);
  float bw=110*f.body,hh=66*f.head,leg=48*f.legs;
  for(int i=1;i<4;i+=2)limb(g,i==1?bw*.27f:-bw*.28f,0,leg,p.hip[i],p.knee[i],shade(f.coat,.82f),shade(f.chest,.82f));
  g.save();g.translate(-bw*.45f,-10);g.rotate(-55+p.tailAngle);g.ovalGradient(-12,-62*f.tail,24,69*f.tail,highlight,dark);g.ellipse(-12,-68*f.tail,24,22,shade(f.markings,1.1f));g.restore();
  g.ovalGradient(-bw*.5f,-51,bw,70,highlight,dark);g.ellipse(bw*.19f,-31,31,48,paw);
  if(id==SceneEngine.Cat.FRI_HANA){g.ellipse(-bw*.32f,-42,33,28,rgb(0x4b423e));g.ellipse(-bw*.04f,-45,29,35,rgb(0xc87536));}
  if(id==SceneEngine.Cat.MON_MIKAN||id==SceneEngine.Cat.WED_SILVER||id==SceneEngine.Cat.SUN_CHUBBY){for(int i=0;i<3;i++)g.line(-bw*.3f+i*19,-44,-bw*.22f+i*19,-20,5,rgb(f.markings));}
  for(int i=0;i<4;i+=2)limb(g,i==0?bw*.28f:-bw*.28f,2,leg,p.hip[i],p.knee[i],coat,paw);
  g.save();g.translate(bw*.38f,-37);g.rotate(p.headAngle);
  float e=27*f.ear;g.polygon(new float[]{-hh*.39f,-hh*.23f,-hh*.40f,-hh*.25f-e,-hh*.08f,-hh*.35f},coat);g.polygon(new float[]{hh*.08f,-hh*.35f,hh*.38f,-hh*.25f-e,hh*.42f,-hh*.21f},coat);
  g.polygon(new float[]{-hh*.32f,-hh*.28f,-hh*.33f,-hh*.28f-e*.64f,-hh*.15f,-hh*.35f},0xffd99c9c);g.polygon(new float[]{hh*.15f,-hh*.35f,hh*.32f,-hh*.28f-e*.64f,hh*.33f,-hh*.28f},0xffd99c9c);
  g.ovalGradient(-hh*.5f,-hh*.5f,hh,hh*.88f,highlight,dark);g.ellipse(-hh*.28f,-hh*.02f,hh*.57f,hh*.29f,paw);
  if(id==SceneEngine.Cat.SAT_PUDDING)g.ellipse(-hh*.36f,-hh*.31f,hh*.72f,hh*.53f,rgb(f.markings));
  if(id==SceneEngine.Cat.FRI_HANA){g.ellipse(-hh*.43f,-hh*.32f,hh*.32f,hh*.26f,rgb(0x453b35));g.ellipse(hh*.12f,-hh*.34f,hh*.3f,hh*.26f,rgb(0xd08a42));}
  if(id==SceneEngine.Cat.THU_KURO)g.ellipse(-hh*.095f,-hh*.48f,hh*.19f,hh*.62f,paw);
  for(int i=-1;i<=1;i+=2){float ex=i*hh*.21f,ey=-hh*.15f,eh=13*Math.max(.05f,p.eyeOpen);g.ellipse(ex-7,ey-eh/2,14,eh,rgb(f.eyes));g.ellipse(ex-3,ey-eh*.4f,6,eh*.8f,0xff202125);if(eh>4)g.ellipse(ex-4,ey-eh*.36f,3,3,0xffffffff);g.line(i*hh*.22f,4,i*hh*.48f,2,1,0x99ffffff);}
  g.polygon(new float[]{-4,0,4,0,0,4},0xffd88a91);g.ellipse(-4,5,8,2+8*p.mouthOpen,0xff6a3839);g.restore();g.restore();
 }
 private ScenePainter(){}
}
