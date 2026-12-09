package tw.mikan.weather.upgrade;
import java.awt.*;import java.awt.geom.*;import java.awt.image.*;import java.io.*;import java.time.*;import javax.imageio.ImageIO;import java.util.ArrayDeque;
/** Desktop visual regression harness; not an Android widget. */
public final class Preview implements ScenePainter.Surface {
 Graphics2D g;ArrayDeque<Graphics2D> stack=new ArrayDeque<>();Preview(Graphics2D graphics){g=graphics;g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);}
 Color col(int c){return new Color(c,true);}public void save(){stack.push(g);g=(Graphics2D)g.create();}public void restore(){g.dispose();g=stack.pop();}public void translate(float x,float y){g.translate(x,y);}public void rotate(float d){g.rotate(Math.toRadians(d));}public void scale(float x,float y){g.scale(x,y);}
 public void clipRect(float left,float top,float right,float bottom){g.clip(new Rectangle2D.Float(left,top,right-left,bottom-top));}
 public void rect(float x,float y,float w,float h,float r,int v){g.setColor(col(v));g.fill(new RoundRectangle2D.Float(x,y,w,h,r*2,r*2));}
 public void ellipse(float x,float y,float w,float h,int v){g.setColor(col(v));g.fill(new Ellipse2D.Float(x,y,w,h));}
 public void ovalGradient(float x,float y,float w,float h,int a,int b){if(w<=0||h<=0)return;save();translate(x+w/2,y+h/2);scale(w/2,h/2);g.setPaint(new RadialGradientPaint(-.2f,-.28f,1.35f,new float[]{0,1},new Color[]{col(a),col(b)}));g.fill(new Ellipse2D.Float(-1,-1,2,2));restore();}
 public void line(float x,float y,float xx,float yy,float width,int v){g.setColor(col(v));g.setStroke(new BasicStroke(width,BasicStroke.CAP_ROUND,BasicStroke.JOIN_ROUND));g.draw(new Line2D.Float(x,y,xx,yy));}
 public void polygon(float[] a,int v){Path2D.Float path=new Path2D.Float();path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.closePath();g.setColor(col(v));g.fill(path);}
 public void text(String s,float x,float y,float size,int v){g.setColor(col(v));g.setFont(new Font("SansSerif",Font.BOLD,Math.round(size)));g.drawString(s,x,y);}
 public static void main(String[] args)throws Exception{
  File out=new File(args[args.length-1]);out.mkdirs();
  BufferedImage bg=null;
  if(args.length>1&&!"-".equals(args[0])){File f=new File(args[0]);if(f.isFile())bg=ImageIO.read(f);}
  for(int d=0;d<7;d++){
   ZonedDateTime start=ZonedDateTime.of(2026,12,7+d,12,0,0,0,ZoneId.of("Asia/Taipei"));SceneEngine.Climate w=new SceneEngine.Climate(d%2==0?61:2,8,24);SceneEngine engine=new SceneEngine(12+d);
   for(int i=0;i<24;i++){
    double t=i/12.0;ZonedDateTime now=start.plusNanos(Math.round(t*1e9));SceneEngine.Frame f=engine.tick(now,w,1/12f);
    // Deliberately exercise every walking rig even when the random action selector chooses rest.
    f=new SceneEngine.Frame(f.cat,f.season,f.term,f.light,SceneEngine.Action.WALK,.18f+.64f*i/23, i/23f,1,f.cloudOffset,f.particleOffset,f.windOffset,f.particles);
     BufferedImage image=new BufferedImage(1000,360,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();if(bg!=null)g.drawImage(bg,0,0,1000,360,null);ScenePainter.draw(new Preview(g),f,w,FlipClock.at(now),t,"Taoyuan","24°C",d%2==0?"Rain":"Cloudy");g.dispose();ImageIO.write(image,"png",new File(out,String.format("%d-%02d.png",d,i)));
   }
  }
 }
}
