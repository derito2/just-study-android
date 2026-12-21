from PIL import Image,ImageDraw,ImageFont,ImageChops,ImageStat
from pathlib import Path
import os
os.chdir(Path(__file__).resolve().parent)
def frame(i):return Image.open('pruebas/tomas/%03d.png'%i).convert('RGB')
def sheet(name,frames,cols,w,title):
 h=round(1.215*w)
 im=Image.new('RGB',(w*cols,78+(h+38)*((len(frames)+cols-1)//cols)),'#101a38')
 d=ImageDraw.Draw(im)
 def txt(x,y,s,k,c):d.text((x,y),s,font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',k),fill=c)
 txt(26,23,title,28,'white')
 for j,i in enumerate(frames):
  x=j%cols*w;y=78+j//cols*(h+38)
  p=frame(i) if type(i)==int else Image.open('pruebas/'+i+'.png')
  im.paste(p.resize((w,h),Image.Resampling.LANCZOS),(x,y))
  txt(x+15,y+h+5,('%03d'%i if type(i)==int else i),17,'#adcaff')
 im.save('pruebas/'+name+'.png')
sheet('Despegue',range(161,173),4,305,'01     Despegue     /     60 fps')
sheet('Contacto',range(214,226),4,305,'02     Contacto     /     60 fps')
sheet('Salto',[20,109,161,166,174,180,192,201,211,219,226,251],4,250,'Beom     /     Idle   →   Happy   →   Idle')
sheet('Disparos',[k+str(i) for i in range(3) for k in ('idle','salto','vuelta')],3,235,'Beom    /    Repetición de happy')
