package tw.mikan.weather.upgrade;
import android.graphics.*;
import android.widget.RemoteViews;
/** Snapshot renderer usable by the original AppWidgetProvider once integrated.
 * RemoteViews bitmap updates are not continuous animation; launcher feasibility remains unverified. */
public final class AndroidSceneSurface implements ScenePainter.Surface {
 private final Canvas c;private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
 public AndroidSceneSurface(Canvas canvas){c=canvas;}
 private void color(int v){p.setShader(null);p.setColor(v);p.setStyle(Paint.Style.FILL);}
 public void save(){c.save();}public void restore(){c.restore();}public void translate(float x,float y){c.translate(x,y);}public void rotate(float d){c.rotate(d);}public void scale(float x,float y){c.scale(x,y);}
 public void clipRect(float left,float top,float right,float bottom){c.clipRect(left,top,right,bottom);}
 public void rect(float x,float y,float w,float h,float r,int v){color(v);c.drawRoundRect(x,y,x+w,y+h,r,r,p);}
 public void ellipse(float x,float y,float w,float h,int v){color(v);c.drawOval(x,y,x+w,y+h,p);}
 public void ovalGradient(float x,float y,float w,float h,int a,int b){if(w<=0||h<=0)return;color(a);c.save();c.translate(x+w/2,y+h/2);c.scale(w/2,h/2);p.setShader(new RadialGradient(-.2f,-.28f,1.35f,a,b,Shader.TileMode.CLAMP));c.drawOval(-1,-1,1,1,p);c.restore();p.setShader(null);}
 public void line(float x,float y,float xx,float yy,float width,int v){color(v);p.setStrokeWidth(width);p.setStrokeCap(Paint.Cap.ROUND);c.drawLine(x,y,xx,yy,p);}
 public void polygon(float[] a,int v){color(v);Path path=new Path();path.moveTo(a[0],a[1]);for(int i=2;i<a.length;i+=2)path.lineTo(a[i],a[i+1]);path.close();c.drawPath(path,p);}
 public void text(String s,float x,float y,float size,int v){color(v);p.setTextSize(size);p.setTypeface(Typeface.create("sans-serif-medium",Typeface.NORMAL));c.drawText(s,x,y,p);}
 public static Bitmap render(Bitmap background,int width,int height,SceneEngine.Frame frame,SceneEngine.Climate weather,FlipClock.Frame clock,double seconds,String city,String temperature,String condition){
  if(width<=0||height<=0||width>1600||height>800)throw new IllegalArgumentException("unsupported bitmap size");
  Bitmap image=Bitmap.createBitmap(width,height,Bitmap.Config.ARGB_8888);Canvas canvas=new Canvas(image);
  if(background!=null)canvas.drawBitmap(background,null,new Rect(0,0,width,height),new Paint(Paint.FILTER_BITMAP_FLAG));else canvas.drawColor(0xff344557);
  canvas.scale(width/1000f,height/360f);ScenePainter.draw(new AndroidSceneSurface(canvas),frame,weather,clock,seconds,city,temperature,condition);return image;
 }
 public static void attachSnapshot(RemoteViews views,int imageViewId,Bitmap image){views.setImageViewBitmap(imageViewId,image);}
}
