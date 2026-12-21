from PIL import Image,ImageDraw
from pathlib import Path
p=Image.open('../referencias/Beom/referencias/Beom_10_poses.png');print(p.size)
p=p.crop((350,80,650,480));p.save('control/PNG.png')
p=p.resize((900,1200));d=ImageDraw.Draw(p,'RGBA')
for i in range(0,401,10):
 d.line((0,i*3,900,i*3),(240,70,60,45));d.line((i*3,0,i*3,1200),(240,70,60,45))
 if i%20==0:
  d.text((i*3,8),str(i));d.text((5,i*3),str(i))
p.save('control/mapa.png')
im=Image.new('RGB',(6*200,4*243))
for j,i in enumerate([*range(159,167),192,*range(219,233)]):
 p=Image.open('../movimiento-v2/pruebas/tomas/%03d.png'%i);im.paste(p.resize((200,243)),(j%6*200,j//6*243))
im.save('control/v2.png')
