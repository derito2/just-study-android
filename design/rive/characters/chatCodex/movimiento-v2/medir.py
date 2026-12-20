"""Marker pass, using the same bones and timelines as the transparent scene."""
import os,csv,sys,xml.etree.ElementTree as E
from pathlib import Path
from PIL import Image,ImageDraw
os.chdir(Path(__file__).resolve().parent)
dest=Path('pruebas/marcas')
(dest/'art').mkdir(exist_ok=True,parents=True)
(dest/'frames').mkdir(exist_ok=True)
markers=[('Pelvis',0,0),('nose',0,0),('earLSpace',340,131),('earRSpace',1107,131),('HandL',0,156),('HandR',0,156),('FootLSpace',331,1738),('FootRSpace',1086,1738),('Tail0',0,0),('Tail3',126,0)]
colors=['ff0000','00ff00','0000ff','ff00ff','00ffff','ffff00','ff8000','ff0080','80ff00','0080ff']
if len(sys.argv)==1:
 r=E.parse('rig/art/beom.rml');ab=r.getroot()[0]
 for g in list(ab.iter()):
  for sh in g.findall('Shape'):
   if sh.get('id'):
    sh.tag='Node';del sh[:]
   else:g.remove(sh)
 for (name,x,y),col in zip(markers,colors):
  g=ab.find(".//*[@name='"+name+"']")
  g.insert(0,E.fromstring(f'<Shape x="{x}" y="{y}" name="Punto"><Ellipse originX="0.5" originY="0.5" width="18" height="18" name="P"/><Fill name="Fill"><SolidColor colorValue="FF{col.upper()}" name="Color"/></Fill></Shape>'))
 r.write(dest/'art/marcas.rml',encoding='unicode')
 aux=Path('pruebas/detalle')
 (aux/'art').mkdir(exist_ok=True,parents=True)
 (aux/'rive.yaml').write_text(Path('rig/rive.yaml').read_text())
 for g in ab.iter():
  for sh in g.findall('Shape'):
   if sh.find('.//SolidColor').get('colorValue')[2:].lower() not in (colors[4],colors[7]):g.remove(sh)
 r.write(aux/'art/detalle.rml',encoding='unicode')
 (aux/'medir.txt').write_text('advance 149\ndata happy=true\nadvance 51\nscreenshot pruebas/d200.png\nadvance 15\nscreenshot pruebas/d215.png\n')
 (dest/'rive.yaml').write_text(Path('rig/rive.yaml').read_text())
 (dest/'medir.txt').write_text(Path('pruebas/video.txt').read_text().replace('pruebas/tomas','pruebas/marcas/frames'))
else:
 im=Image.new('RGB',(800,972),'#101a38');d=ImageDraw.Draw(im)
 rgb=[tuple(bytes.fromhex(c)) for c in colors]
 with open('pruebas/Trayectorias.csv','w') as f:
  w=csv.writer(f);w.writerow(['frame']+[k[0]+axis for k in markers for axis in ['_x','_y']])
  for i in range(310):
   p=Image.open(dest/'frames'/('%03d.png'%i)).convert('RGB')
   pts={c:[] for c in rgb}
   raw=p.tobytes()
   for c in rgb:
    j=raw.find(bytes(c))
    while j>=0:
     if j%3==0:pts[c].append((j//3%p.width,j//3//p.width))
     j=raw.find(bytes(c),j+1)
   if not pts[rgb[4]]:
    for j,(red,green,blue) in enumerate(p.get_flattened_data()):
     if red<18 and green>125 and blue>125 and abs(green-blue)<3:
      pts[rgb[4]].append((j%p.width,j//p.width))
   if i in [200,215]:
    extra=Image.open('pruebas/d%d.png'%i).convert('RGB')
    for j,(red,green,blue) in enumerate(extra.get_flattened_data()):
     if green>128 and blue>128:pts[rgb[4]].append((j%p.width,j//p.width))
     if red>128 and green<18:pts[rgb[7]].append((j%p.width,j//p.width))
   row=[i]
   for c,ls in pts.items():
    if not ls:row+=['',''];continue
    x,y=[round(2*sum(t)/len(ls)+1,1) for t in zip(*ls)]
    row+=[x,y]
    if 149<=i<=269:d.ellipse((x-2,y-2,x+2,y+2),fill=c)
   w.writerow(row)
 im.save('pruebas/Trayectorias.png')
