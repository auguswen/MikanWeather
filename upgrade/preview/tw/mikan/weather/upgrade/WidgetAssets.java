package tw.mikan.weather.upgrade;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
import java.time.ZonedDateTime;
/** Build-time transparent sprite atlas. No per-frame IPC or background wakeups. */
public final class WidgetAssets {
 static final int FRAMES=16;
 static void save(BufferedImage b, File out,String name)throws Exception {
  if(!ImageIO.write(b,"png",new File(out,name+".png")))throw new IllegalStateException("PNG encoder unavailable");
 }
 public static void main(String[] args)throws Exception{
  File out=new File(args[0]);if(!out.mkdirs()&&!out.isDirectory())throw new IllegalStateException("asset directory");
  for(SceneEngine.Cat cat:SceneEngine.Cat.values())for(SceneEngine.Action action:SceneEngine.Action.values()){
   for(int i=0;i<FRAMES;i++){
    BufferedImage b=new BufferedImage(192,144,BufferedImage.TYPE_INT_ARGB);
    Graphics2D g=b.createGraphics();Preview p=new Preview(g);
    g.scale(.76,.76);
    double t=i*.125;float phase=i/(float)FRAMES;
    MotionRig.Pose pose=MotionRig.sample(cat,action,phase,t);
    float x=120;
    if(action==SceneEngine.Action.WALK||action==SceneEngine.Action.RUN)x+=17*(float)Math.sin(2*Math.PI*phase);
    ScenePainter.cat(p,x,112,1,MotionRig.profile(cat),cat,pose);
    g.dispose();save(b,out,"mc_"+cat.ordinal()+"_"+action.ordinal()+"_"+i);
   }
  }
  int[] codes={0,2,3,51,61,65,95,45,71,-1};
  for(int w=0;w<codes.length;w++)for(int i=0;i<FRAMES;i++){
   BufferedImage b=new BufferedImage(320,160,BufferedImage.TYPE_INT_ARGB);
   Graphics2D g=b.createGraphics();Preview p=new Preview(g);
   SceneEngine.Climate c=new SceneEngine.Climate(codes[w],3,Float.NaN);
   for(WeatherLayer.Particle a:WeatherLayer.sample(c,SceneEngine.Season.SUMMER,SceneEngine.Light.DAY,i*.125)){
    float x=a.x*320,y=a.y*160;
    switch(a.kind){
     case RAIN:p.line(x,y,x-3,y+a.length*160,1,ScenePainter.opacity(0xd5e7ff,a.opacity));break;
     case SNOW:p.ellipse(x,y,2.5f,2.5f,ScenePainter.opacity(0xffffff,a.opacity));break;
     case CLOUD:case FOG:p.ovalGradient(x-65,y-12,130,24,ScenePainter.opacity(0xffffff,a.opacity),0x00ffffff);break;
     default:break;
    }
   }
   g.dispose();save(b,out,"mw_"+w+"_"+i);
  }
  for(int s=0;s<24;s++)for(int i=0;i<FRAMES;i++){
   BufferedImage b=new BufferedImage(320,160,BufferedImage.TYPE_INT_ARGB);
   Graphics2D g=b.createGraphics();Preview p=new Preview(g);
   int season=((s+3)%24)/6;float t=i/(float)FRAMES;
   // Seasonal decorative particles only; never imply observed precipitation.
   for(int j=0;j<9;j++){
    float x=320*WeatherLayer.unit(WeatherLayer.hash(j,s+7)+t*.1);
    float y=160*WeatherLayer.unit(WeatherLayer.hash(j,s+31)+t*.16);
    int color=season==0?0xffe5c2:season==1?0xcce8a2:season==2?0xd99539:0xc2d9e9;
    p.save();p.translate(x,y);p.rotate(360*t+j*29);p.ellipse(-2,-1,4+(s%6)*.3f,2,ScenePainter.opacity(color,.45f));p.restore();
   }
   g.dispose();save(b,out,"ms_"+s+"_"+i);
  }
 }
}
