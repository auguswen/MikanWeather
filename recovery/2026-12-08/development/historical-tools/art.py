from PIL import Image,ImageDraw
from scipy import ndimage as nd
import numpy as np
A='public/assets/'
im=Image.open('/tmp/weather-art.png').resize((543,181),Image.Resampling.NEAREST)
a=np.array(im).astype(float)
r,g,b=a.transpose(2,0,1)
m=((r>g*1.05)&(r>b*1.15)) | ((r<100)&(g<100)&(b<70))
m[:,:345]=False
m[:,482:]=False
l,n=nd.label(m); mask=nd.binary_fill_holes(l==np.bincount(l.ravel())[1:].argmax()+1)
cat=im.convert('RGBA'); cat.putalpha(Image.fromarray(np.uint8(mask*255)));cat=cat.crop(cat.getbbox());cat.save(A+'cat.png')
bg=a.copy()
for y,x in zip(*np.where(nd.binary_dilation(mask,iterations=1))):
 bg[y,x]=a[y,82+(x%115)]
r,g,b=bg.transpose(2,0,1)
def layer(cond,col,weight):
 bg[cond]=bg[cond]*(1-weight)+np.array(col)*weight
layer((b>180)&(g>120)&(r<130),(139,216,246),.88)
layer((g>r*1.22)&(g>b*1.01)&(b>105),(100,191,159),.65)
layer((g>r*1.2)&(g>b*1.6),(128,196,91),.40)
layer((r>180)&(g>180)&(b>185),(255,253,239),.33)
Image.fromarray(bg.astype('uint8')).save(A+'meadow.png')
# Pixel sprites on a common 24 x 24 grid.
ink='#393829';gold='#ffba32';yellow='#ffe27a'
def icon(name,draw):
 im=Image.new('RGBA',(24,24));d=ImageDraw.Draw(im);draw(d);im.save(A+name+'.png')
def sun(d,small=False):
 for box in [(11,0,12,3),(11,20,12,23),(0,11,3,12),(20,11,23,12),(3,3,4,4),(5,5,6,6),(18,5,19,6),(20,3,21,4),(3,20,4,21),(5,18,6,19),(18,18,19,19),(20,20,21,21)]:d.rectangle(box,fill=gold)
 d.polygon([(9,5),(14,5),(14,6),(17,6),(17,8),(19,8),(19,15),(17,15),(17,17),(15,17),(15,19),(8,19),(8,17),(6,17),(6,15),(5,15),(5,9),(7,9),(7,7),(9,7)],fill='#bc8530')
 d.polygon([(9,7),(14,7),(14,8),(16,8),(16,10),(17,10),(17,14),(15,14),(15,16),(13,16),(13,17),(9,17),(9,16),(7,16),(7,10),(9,10)],fill='#ffcf46');d.rectangle((9,9,10,11),fill='#ffef9d')
def cloud(d,shift=0):
 pts=[(1,15),(3,15),(3,12),(6,12),(6,9),(9,9),(9,7),(15,7),(15,9),(18,9),(18,12),(21,12),(21,14),(23,14),(23,19),(21,19),(21,21),(3,21),(3,20),(1,20)]
 d.polygon([(x,y+shift) for x,y in pts],fill='#667989')
 d.polygon([(3,16+shift),(5,16+shift),(5,13+shift),(8,13+shift),(8,10+shift),(10,10+shift),(10,9+shift),(14,9+shift),(14,11+shift),(17,11+shift),(17,14+shift),(20,14+shift),(20,16+shift),(21,16+shift),(21,18+shift),(4,18+shift)],fill='#fffef5');d.rectangle((4,19+shift,20,19+shift),fill='#bdd7e0')
icon('sun',sun);icon('cloud',cloud)
def partial(d):
 mini=Image.new('RGBA',(24,24));sun(ImageDraw.Draw(mini));mini=mini.resize((17,17),Image.Resampling.NEAREST);d._image.paste(mini,(6,0),mini);cloud(d,1)
icon('partly',partial)
def rain(d):
 cloud(d,-4)
 for x in [5,11,17]: d.line([(x+1,19),(x,21)],fill='#4595cf',width=2)
icon('rain',rain)
def drop(d):
 d.polygon([(11,2),(13,2),(13,5),(15,5),(15,8),(17,8),(17,11),(19,11),(19,17),(17,17),(17,20),(14,20),(14,21),(9,21),(9,20),(6,20),(6,17),(5,17),(5,12),(7,12),(7,9),(9,9),(9,6),(11,6)],fill='#44657c');d.polygon([(12,6),(14,10),(17,14),(17,17),(15,19),(10,19),(8,17),(8,13)],fill='#7fc9ef');d.rectangle((9,14,10,16),fill='#d8f4ff')
icon('drop',drop)
def wind(d):
 for pts in [[(3,8),(15,8),(18,6),(18,3),(15,2),(13,4)],[(1,12),(20,12),(22,10),(22,8)],[(4,16),(15,16),(17,18),(17,20),(14,21),(12,19)]]:d.line(pts,fill='#537b86',width=2)
icon('wind',wind)
def thermo(d):
 d.rectangle((9,2,14,17),fill=ink);d.rectangle((10,3,13,16),fill='#fff4cf');d.rectangle((11,7,12,17),fill='#ed7055');d.ellipse((6,13,17,23),fill=ink);d.ellipse((8,15,15,21),fill='#fa8668')
icon('thermo',thermo)
def umbrella(d):
 d.line([(12,9),(12,20),(10,22),(8,22),(6,20)],fill=ink,width=2);d.polygon([(1,14),(1,11),(3,11),(3,8),(5,8),(5,6),(8,6),(8,4),(11,4),(11,2),(13,2),(13,4),(16,4),(16,6),(19,6),(19,8),(21,8),(21,11),(23,11),(23,14)],fill='#397489');d.polygon([(3,12),(6,8),(9,6),(15,6),(18,8),(20,12)],fill='#74bfda')
icon('umbrella',umbrella)
def flower(d):
 d.rectangle((11,12,12,23),fill='#518846');d.polygon([(11,20),(6,19),(4,16),(8,16),(11,18)],fill='#7baa48');d.polygon([(13,18),(14,15),(19,14),(18,17)],fill='#7baa48')
 for pos in [(7,2,12,8),(12,3,17,8),(14,8,20,12),(10,11,15,16),(5,10,10,14),(3,6,9,11)]:d.rectangle(pos,fill='#cf648a');d.rectangle((pos[0]+1,pos[1],pos[2],pos[3]-1),fill='#ffa6ba')
 d.rectangle((9,7,13,11),fill='#ffdb63')
icon('spring',flower)
def melon(d):
 d.polygon([(2,9),(22,9),(22,14),(20,14),(20,17),(17,17),(17,19),(14,19),(14,20),(9,20),(9,19),(6,19),(6,17),(4,17),(4,14),(2,14)],fill='#386d48');d.polygon([(3,9),(21,9),(20,14),(17,16),(15,18),(10,18),(7,16),(4,13)],fill='#8bc55d');d.polygon([(3,8),(21,8),(20,12),(17,15),(14,16),(10,16),(7,14),(4,12)],fill='#f47b79')
 for x,y in [(7,10),(11,13),(16,11)]:d.rectangle((x,y,x,y+1),fill=ink)
icon('summer',melon)
def leaf(d):
 d.polygon([(2,8),(7,10),(6,3),(10,7),(12,1),(15,8),(20,4),(18,10),(23,9),(20,14),(21,16),(15,18),(11,18),(6,16),(3,13),(6,13)],fill='#ac582c');d.polygon([(4,9),(9,12),(8,6),(11,10),(12,4),(14,11),(18,7),(16,12),(21,11),(17,15),(12,16),(7,15)],fill='#f09a44');d.line([(14,11),(8,22)],fill='#8a542d',width=2)
icon('autumn',leaf)
def snow(d):
 for pts in [[(12,1),(12,22)],[(2,6),(22,17)],[(2,17),(22,6)],[(8,3),(12,7),(16,3)],[(8,20),(12,16),(16,20)],[(2,10),(7,10),(7,5)],[(2,13),(7,13),(7,18)],[(17,5),(17,10),(22,10)],[(17,18),(17,13),(22,13)]]:d.line(pts,fill='#5b9fcb',width=2)
icon('winter',snow)
