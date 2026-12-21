from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageStat,ImageChops
import csv,os
os.chdir(Path(__file__).resolve().parent)
def new(w,h,title):
 global im,d
 im=Image.new('RGB',(w,h),'#101a38');d=ImageDraw.Draw(im);title and text(24,20,title,28,'white')
def text(x,y,s,k=17,c='#bbd0fb'):
 d.text((x,y),s,font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',k),fill=c)
def put(p,x,y,w,h):
 im.paste(p.resize((w,h),Image.Resampling.LANCZOS),(x,y))
def get(i,bg='claro'):return Image.open(f'pruebas/{bg}/{i:03}.png')
new(1500,1000,'Orejas    /    Izquierda y derecha del espectador')
for j,f in enumerate([0,29,43,59,74]):
 x=j*300
 text(x+18,78,['03','Cierre','Giro parcial','Cambio','02'][j])
 for k,bg in enumerate(['oscuro','claro']):
  p=get(f,bg)
  for v,(a,b) in enumerate([(10,7+45*max(0,min(1,(f-12)/62))), (130,7)]):
   a=round(a*3)+66;b=round(b*3)
   put(p.crop((a,b,a+372,b+255)),x+5,112+k*425+v*207,290,199)
 text(x+15,957,'F %03d'%f)
im.save('Orejas.png')
new(1600,1100,'Continuidad    /    Párpados, sonrisa, muñeca y axila')
for j,f in enumerate([20,29,33,36,41,47,56,74]):
 p=get(f,'claro' if j%2 else 'oscuro')
 x=j%4*400;y=80+j//4*505
 put(p.crop((198,200,766,594)),x+5,y,390,270)
 center=[296,267,251,240,229,215,189,170][j]*3
 put(p.crop((489,center-134,931,center+88)),x+5,y+276,390,194)
 text(x+12,y+470,'F %03d'%f)
im.save('pruebas/Uniones.png')
new(1480,808,'03    →    Giro parcial    →    02    /    Sin impulso')
for j,f in enumerate([0,30,43,55,74]):
 for k,bg in enumerate(['oscuro','claro']):
  put(get(f,bg),j*296,90+k*308,296,304)
 text(j*296+18,726,'F %03d'%f)
im.save('Secuencia.png')
new(1350,535,'Control de cola    /    Dos vídeos V2 y composición V3')
for j in range(5):
 f=round(j*.23*60)
 p=Image.open(f'control/clip1-{j:02}.png')
 put(p.crop((490,670,790,930)),270*j,80,264,144)
 p=Image.open(f'control/clip2-{j:02}.png')
 put(p,270*j,228,264,144)
 p=get(f,'oscuro')
 put(p.crop((558,796,1158,1122)),270*j,376,264,144)
im.save('control/Cola.png')
with open('pruebas/contornos.csv') as f:
 a=list(csv.DictReader(f));print(len(a),sum(int(r['island_px']) for r in a),sum(int(r['inside_px']) for r in a))
 for key in ['dark_delta','light_delta']:
  print(key,max((float(r[key]),r['frame']) for r in a))
for start in range(0,180,30):
 new(1584,5*136,None)
 for j in range(30):
  p=Image.open('pruebas/video/%03d.png'%(start+j))
  put(p,j%6*264,j//6*136,264,136)
 im.save('control/paso%03d.png'%start)
