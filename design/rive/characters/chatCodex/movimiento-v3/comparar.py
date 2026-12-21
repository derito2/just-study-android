from pathlib import Path
from PIL import Image,ImageDraw,ImageFont,ImageChops,ImageFilter,ImageOps
import os
os.chdir(Path(__file__).resolve().parent)
navy='#111c3a'
def board(w,h):
 global page,d
 page=Image.new('RGB',(w,h),navy);d=ImageDraw.Draw(page)
def label(x,y,s,size=20,c='#c5d6fc'):
 d.text((x,y),s,font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',size),fill=c)
def place(p,x,y,w):
 q=p.resize((w,round(w*p.height/p.width)),Image.Resampling.LANCZOS);page.paste(q,(x,y))
def png02():
 raw=Image.open('../referencias/Beom/referencias/Beom_10_poses.png').convert('RGB')
 p=raw.crop((350,80,650,480))
 p.save('control/PNG.png')
 # Isolate the marks and floor without touching the character.
 for name,box in [('Signos',(221,7,284,71)),('Sombra',(27,360,207,390))]:
  p.crop(box).save('control/'+name+'.png')
  ImageDraw.Draw(p).rectangle(box,navy)
 ImageDraw.Draw(p).rectangle((277,320,299,399),navy)
 return p
def v2():
 # 192. Same height as the reference, with translation only after scaling.
 p=Image.open('../movimiento-v2/pruebas/tomas/192.png').convert('RGB')
 ImageDraw.Draw(p).rectangle((0,900,799,971),'#101a38')
 p=p.crop((80,46,752,942)).resize((300,400),Image.Resampling.LANCZOS)
 return p
ref=png02();prev=v2()
s=Image.open('pruebas/02.png').convert('RGBA')
new=Image.new('RGB',s.size,navy);new.paste(s,(0,0),s)
ref2=ref.resize(new.size,Image.Resampling.LANCZOS)
overlay=Image.blend(ref2,new,.5)
overlay.save('Superposicion_50.png')
def comparison():
 board(1680,730);label(34,22,'Beom    /    Pose 02',34,'white');label(1330,32,'V3     •     PRUEBA DE DIBUJO',19)
 for j,(name,p) in enumerate([('PNG original',ref),('V2    /    cuadro 192',prev),('V3    /    nueva 02',new),('PNG + V3    /    50 %',overlay)]):
  x=20+j*415;label(x+12,89,name,22);place(p,x,130,390)
 label(32,673,'Cuerpo aislado    ·    Misma escala de altura    ·    Sin rotación de la referencia',18)
 page.save('Comparacion.png')
 board(1600,780);label(30,25,'Párpados, hocico y mentón',31,'white')
 for j,(name,p) in enumerate([('PNG',ref2),('V2',prev.resize((600,800))),('V3',new)]):
  label(36+j*520,85,name)
  place(p.crop((110,118,411,407)),35+j*520,124,485)
 label(36,630,'01–04   Extremos de párpados       05   Nariz       06–07   Comisuras       08   Lengua       09   Mentón',21)
 label(36,684,'Puntos del recorte original, en píxeles     /     origen en (350, 80)',18)
 page.save('pruebas/Cara.png')
 board(1550,910);label(40,22,'Registro facial    /    PNG y V3',31,'white')
 points=[(73,137),(108,123),(150,105),(180,90),(132,120),(118,141),(159,124),(145,152),(141,182)]
 for j,p in enumerate([ref2,new]):
  x=40+j*750;place(p.crop((100,134,390,404)),x,89,700)
  for i,(u,v) in enumerate(points):
   xx=x+(u-50)*700/145;yy=89+(v-67)*700/145
   d.ellipse((xx-5,yy-5,xx+5,yy+5),fill='#fe6b4c',outline='white',width=2)
   label(xx+7,yy-22,str(i+1),19,'#ae284e')
  label(x,763,['PNG original','V3'][j],20)
 label(40,826,'1–4   Párpados      5   Nariz      6–7   Comisuras      8   Lengua      9   Mentón',21)
 page.save('pruebas/Puntos.png')
 board(1800,900)
 for j,(name,p) in enumerate([('PNG original',ref2),('V2',prev.resize((600,800))),('V3',new)]):
  label(36+j*600,32,name,25);place(p,j*600,80,600)
 page.save('pruebas/Cuerpo.png')
if __name__=='__main__':comparison()
