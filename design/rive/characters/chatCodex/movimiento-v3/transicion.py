from preparar import draw, smooth, Path, subprocess,os
from PIL import Image,ImageChops,ImageDraw,ImageFilter,ImageStat
from io import BytesIO
import csv
os.chdir(Path(__file__).resolve().parent)
for d in ['pruebas/video','pruebas/oscuro','pruebas/claro','poses/pasos']:Path(d).mkdir(parents=True,exist_ok=True)
def tail(i):
 # Unpremultiply dual-background renders by compositing in premultiplied space.
 box=(669,945,1197,1413)
 return [Image.open('pruebas/%s/%03d.png'%(key,i%60)).convert('RGB').crop(box) for key in ('negro','blanco')]
def sample(i):
 f=min(i,179-i)
 return smooth((f-12)/62)
def body(t):
 out=draw(t)
 p=Image.open(BytesIO(subprocess.check_output(['rsvg-convert','-w','900'],input=out.encode()))).convert('RGBA')
 return p,out
def composite(p,pair,t,color):
 # Rive capture at 0.6 gives 3 pixels per drawing unit. Local tail transform never changes.
 # Root is carried by the pelvis, as a translation of the unaltered pass.
 X,Y=round(576-108*t),round(593-112*t)
 bg=Image.new('RGB',(1170,1200),color)
 black,white=pair
 tile=Image.new('RGB',black.size,color)
 tile=ImageChops.add(black,ImageChops.multiply(tile,ImageChops.subtract(white,black)))
 bg.paste(tile,(X,Y));bg.paste(p,(66,0),p)
 return bg
def check(p):
 # Run-length components for each connected colour of the thresholded alpha.
 import re
 buf=p.getchannel('A').point(lambda x:255 if x>127 else 0).tobytes()
 spans=re.compile(b'\xff+|\x00+')
 parent=[];size=[];last=[]
 def find(k):
  while parent[k]!=k:
   parent[k]=parent[parent[k]];k=parent[k]
  return k
 width=p.width
 for row in range(p.height):
  cur=[];j=0
  for m in spans.finditer(buf[row*width:(row+1)*width]):
   x,y=m.span();v=m[0][0]
   idx=len(parent);parent.append(idx);size.append((y-x)*(1 if v else -1));cur.append((x,y,v,idx))
   while j<len(last) and last[j][1]<x:j+=1
   z=j
   while z<len(last) and last[z][0]<=y:
    if last[z][2]==v and (not v or (last[z][0]<y and last[z][1]>x)):
     a,b=find(last[z][3]),find(idx)
     if a!=b:parent[a]=b;size[b]+=size[a]
    z+=1
  last=cur
 sums=[n for i,n in enumerate(size) if i==parent[i]]
 return sum(x for x in sums if x>0)-max(sums),min(sums)-sum(x for x in sums if x<0)
def run():
 with open('pruebas/contornos.csv','w') as f:
  w=csv.writer(f);w.writerow(['frame','pose','island_px','inside_px','dark_delta','light_delta'])
  prev=[None,None]
  for i in range(180):
   t=sample(i);pair=tail(i)
   if i<90:
    p,s=body(t)
    if 12<=i<=74:Path('poses/pasos/%02d.svg'%(i-12)).write_text(s)
    p.save('pruebas/pose%03d.png'%i)
   else:p=Image.open('pruebas/pose%03d.png'%(179-i)).convert('RGBA')
   audit=[i,round(t,4),*check(p)]
   out=Image.new('RGB',(1404,720))
   for j,(folder,c) in enumerate([('oscuro','#111c3a'),('claro','#fff9ed')]):
    v=composite(p,pair,t,c)
    v.save(f'pruebas/{folder}/{i:03}.png',compress_level=1)
    v=v.resize((702,720),Image.Resampling.LANCZOS)
    out.paste(v,(702*j,0))
    audit.append(round(sum(ImageStat.Stat(ImageChops.difference(v,prev[j])).mean)/3,3) if i else 0)
    prev[j]=v
   w.writerow(audit);f.flush()
   out.save('pruebas/video/%03d.png'%i,compress_level=1)
if __name__=='__main__':run()
