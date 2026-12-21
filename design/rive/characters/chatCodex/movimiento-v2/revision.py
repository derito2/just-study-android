from pathlib import Path
from PIL import Image,ImageDraw,ImageFont
import os
os.chdir(Path(__file__).resolve().parent)
def frame(i,old=False):
 return Image.open(('../' if old else '')+'pruebas/tomas/%03d.png'%i).convert('RGB')
def board(w,h):
 global page,d
 page=Image.new('RGB',(w,h),'#101a38');d=ImageDraw.Draw(page)
def label(x,y,t,size=18,c='#b4c7ef'):
 d.text((x,y),t,font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',size),fill=c)
def put(p,x,y,w,h):
 p=p.copy();p.thumbnail((w,h),Image.Resampling.LANCZOS);page.paste(p,(x+(w-p.width)//2,y+(h-p.height)//2))
board(1680,520)
label(28,20,'Beom    /    03   →   02   →   03',32,'white');label(1400,29,'MOVIMIENTO    02')
for j,(f,title) in enumerate([(3,'03   Referencia'),(161,'12   Anticipación'),(166,'17   Impulso'),(192,'43   Ápice'),(2,'02   Referencia'),(219,'70   Contacto'),(269,'120   Reposo')]):
 if f in (2,3):
  p=Image.open(next(Path('../referencias/beom-final-v3/poses').glob('*0%d*.png'%f))).convert('RGB')
  put(p,240*j,147 if f==3 else 81,232,264)
 else:put(frame(f),240*j,75,240,340)
 label(240*j+22,430,title,18,'#ffcadf' if f in (2,3) else '#eef3fe')
label(24,479,'Fotogramas locales de Happy     /     60 fps',16)
page.save('Comparacion.png')
board(1290,950)
label(28,22,'Cara, axila y apoyos    /    Happy',28,'white')
for j,f in enumerate([161,192,226]):
 label(430*j+20,80,'Cuadro '+str(f-149))
 for r in range(2):
  p=frame(f,not r);top=38 if j==1 else 230
  put(p.crop((88,top,732,top+600)),430*j,111+r*410,428,385)
  label(430*j+8,113+r*410,['V1','V2'][r],17,'#ffcadf')
page.save('pruebas/Antes_despues.png')
board(980,354)
label(28,18,'Lectura a tamaño pequeño',24,'white')
for j,f in enumerate([0,161,166,176,192,219,226,269]):
 for k,w in enumerate((40,64)):
  p=frame(f).crop((40,0,760,972))
  put(p,90+110*j,70+120*k,w,100)
  label(18,78+120*k,str(w)+' dp',15)
 label(95+110*j,305,str(f),15)
page.save('pruebas/Gesto.png')
