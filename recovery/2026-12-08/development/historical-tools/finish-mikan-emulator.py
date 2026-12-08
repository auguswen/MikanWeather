from pathlib import Path
from urllib.request import Request,urlopen
from concurrent.futures import ThreadPoolExecutor
import subprocess,os
root=Path('/tmp/mikan-device');tasks=[]
files=[('emu.zip','https://dl.google.com/android/repository/emulator-linux_x64-16982698.zip',353128373,'sdk'),('system.zip','https://dl.google.com/android/repository/sys-img/android/x86-26_r01.zip',350195807,'sdk/system-images/android-26/default')]
for name,url,total,dest in files:
 start=(root/name).stat().st_size
 while start<total:
  stop=min(start+32*1024*1024,total)
  tasks.append((name,url,start,stop,total));start=stop
def part(args):
 name,url,start,stop,total=args
 with urlopen(Request(url,headers={'Range':f'bytes={start}-{stop-1}'}),timeout=110) as r:
  if r.status!=206 or r.headers.get('Content-Range')!=f'bytes {start}-{stop-1}/{total}':raise ValueError((r.status,r.headers.get('Content-Range')))
  data=r.read()
 if len(data)!=stop-start:raise ValueError('short read')
 with open(root/name,'r+b') as f:f.seek(start);f.write(data)
with ThreadPoolExecutor(6) as pool:list(pool.map(part,tasks))
for n,url,t,dest in files:
 subprocess.run(['unzip','-qo',str(root/n),'-d',str(root/dest)],check=True)
print('SDK ready')
