from PIL import Image,ImageFilter,ImageDraw,ImageFont
from scipy import ndimage
import numpy as np
from pathlib import Path
from math import sin,cos,pi
res=Path('/workspace/android/app/src/main/res')
out=res/'drawable-nodpi'
names=['scout','barista','wizard','raincoat','sailor','sakura','bee']
tracks=[]
for sheet,num,start in [('a',4,0),('b',3,4)]:
 im=Image.open('/tmp/mikancats-'+sheet+'.png')
 for col in range(num):
  poses=[]
  for row in range(2):
   cell=im.crop((round(im.width*col/num),round(im.height*row/2),round(im.width*(col+1)/num),round(im.height*(row+1)/2)))
   rgb=np.array(cell).astype(float);alpha=rgb[:,:,3]
   if sheet=='a':
    # The paper-white pixels surrounding this set are translucent; keep the ink contour.
    ink=((rgb[:,:,:3].max(axis=2)-rgb[:,:,:3].min(axis=2))>28)|(rgb[:,:,:3].max(axis=2)<149)
    lab,n=ndimage.label(ink)
    main=lab==(np.bincount(lab.ravel())[1:].argmax()+1)
    main=ndimage.binary_fill_holes(main)
    cell.putalpha(Image.fromarray((main*255).astype('uint8')).filter(ImageFilter.GaussianBlur(.42)))
   else:
    alpha[alpha<15]=0;cell.putalpha(Image.fromarray(alpha.astype('uint8')))
   cell=cell.crop(cell.getbbox())
   poses.append(cell)
  tracks.append(poses)
# A single rendered pose per animation frame, decoded by the launcher only while shown.
# 12 stops in each direction plus sitting / waving cycles at either end.
timeline=[]
for right in [True,False]:
 for i in range(13):
  t=i/12
  pos=.045+.91*(.5-.5*cos(pi*t))
  timeline.append((pos if right else 1-pos,True,right,i))
 for i in range(4):
  timeline.append((.955 if right else .045,False,right,i))
arrays=['<resources>']
for name,(sitting,walking) in zip(names,tracks):
 portrait=sitting.copy();portrait.thumbnail((135,130));portrait.save(out/('portrait_'+name+'.webp'),quality=87)
 arrays.append('    <array name="roam_'+name+'">')
 for n,(pos,is_walk,direction,step) in enumerate(timeline):
  W,H=440,136
  pose=(walking if is_walk else sitting).copy()
  ph=(step%4)*pi/2
  th=int((110 if is_walk else 121)+(2*cos(ph)))
  tw=round(pose.width*th/pose.height)
  pose=pose.resize((tw,th),Image.Resampling.LANCZOS)
  if is_walk:
   # Alternate low-leg positions without changing the face or costume.
   ar=np.asarray(pose)
   yy,xx=np.mgrid[:th,:tw]
   extent=np.clip((yy/th-.64)/.36,0,1)**1.4
   delta=extent*cos(ph)*np.sin((xx/tw-.48)*pi*2)*4.1
   channels=[ndimage.map_coordinates(ar[:,:,k],(yy,xx-delta),order=1,mode='constant') for k in range(4)]
   pose=Image.fromarray(np.stack(channels,axis=-1))
  pose=pose.rotate((1.9 if is_walk else 2.8)*sin(ph),Image.Resampling.BICUBIC,expand=True)
  if not direction:pose=pose.transpose(Image.Transpose.FLIP_LEFT_RIGHT)
  lane=Image.new('RGBA',(W,H))
  left=round((W-pose.width)*pos);base=H-3
  shadow=Image.new('RGBA',(W,H));d=ImageDraw.Draw(shadow)
  d.ellipse((left+pose.width*.18,base-7,left+pose.width*.84,base+1),fill=(47,45,25,65))
  lane.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(2)))
  lane.alpha_composite(pose,(left,base-pose.height-int(2*abs(sin(ph)))))
  stem='roam_'+name+'_'+str(n).zfill(2)
  lane.save(out/(stem+'.webp'),quality=87,method=4)
  arrays.append('        <item>@drawable/'+stem+'</item>')
 arrays.append('    </array>')
arrays.append('</resources>')
(res/'values'/'roam_frames.xml').write_text('\n'.join(arrays)+'\n')
# All frames occupy one stage so the clock and weather controls remain outside the cat's path.
stage=['<ViewFlipper xmlns:android="http://schemas.android.com/apk/res/android" android:id="@+id/cat" android:layout_width="match_parent" android:layout_height="match_parent" android:autoStart="true" android:flipInterval="265" android:contentDescription="摸摸今天的橘貓">']
for i in range(len(timeline)):
 stage.append('    <ImageView android:id="@+id/pose_%02d" android:layout_width="match_parent" android:layout_height="match_parent" android:scaleType="fitCenter" android:importantForAccessibility="no"/>'%i)
stage.append('</ViewFlipper>')
(res/'layout'/'cat_stage.xml').write_text('\n'.join(stage)+'\n')
print(len(timeline),'frames for each of',len(tracks),'characters')
