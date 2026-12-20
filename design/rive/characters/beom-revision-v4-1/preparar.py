from pathlib import Path
import xml.etree.ElementTree as E, re, json, copy, subprocess, base64
here=Path(__file__).resolve().parent
v=here.parent/'beom-rig-v4'
ns='http://www.w3.org/2000/svg'
E.register_namespace('',ns)
root=E.parse(v/'vectorcraft/beom_master.svg').getroot()
a=json.loads((v/'tools/anatomy.json').read_text())
parts={g.get('id'):g for g in root if g.get('id')}
def string(g):return E.tostring(g,encoding='unicode')
old=string(root)
# Keep cheek paint attached to the head, independent of blinking.
patch=E.SubElement(parts['head'][0],'{%s}g'%ns,{'id':'cheekR_detail'})
for parent in parts['eyeR'].iter():
 for p in list(parent):
  if not p.get('d'):continue
  keep=[]; move=[]
  for d in p.get('d').split('M')[1:]:
   x=list(map(float,re.findall(r'[0-9.]+',d)))[::2]
   (move if min(x)>1060 else keep).append('M'+d)
  if move:
   q=copy.deepcopy(p);q.set('d',''.join(move));patch.append(q)
   if keep:p.set('d',''.join(keep))
   else:parent.remove(p)
# Recess the shoulder cap behind the upper arm.
parts['capR'][0].set('transform','translate(-58 0)')
(here/'Beom_03.svg').write_text(string(root))
def pose(angles):
 groups=[]
 order=a['order'][:]
 if angles.get('armR',0)<-110:
  for n in ('armR','pawR'):order.remove(n);order.append(n)
 for name in order:
  chain=[name]
  if name in ['earL','earR','eyeL','eyeR','nose','mouth']:chain.insert(0,'head')
  if name.startswith('paw'):chain.insert(0,'arm'+name[-1])
  tr=' '.join('rotate(%s %s %s)'%(angles[n],*a['pivots'][n]) for n in chain if n in angles)
  groups.append(f'<g transform="{tr}">{string(parts[name])}</g>')
 return ''.join(groups)
def build():
 s=f'<svg xmlns="{ns}" xmlns:xlink="http://www.w3.org/1999/xlink" width="1440" height="995"><rect width="1440" height="995" fill="#101a38"/>'
 def label(x,y,t,size=22,c='#eef3fe'):
  return f'<text x="{x}" y="{y}" font-family="Arial" font-size="{size}" font-weight="bold" fill="{c}">{t}</text>'
 s+=label(42,56,'Beom   /   Revisión del maestro sentado',34)+label(1180,54,'FASE 1    •    V4.1',20,'#9abaff')
 ref=next((v.parent/'beom-final-v3/poses').glob('*03*.png'))
 png=base64.b64encode(ref.read_bytes()).decode()
 for i,(title,art) in enumerate([('01    Original aprobado',f'<image x="-10" y="-50" width="1500" height="1921" xlink:href="data:image/png;base64,{png}"/>'),('02    Vector v4',old),('03    Propuesta v4.1',pose({})),('04    Prueba de giro',pose(dict(head=12,armR=-58,pawR=18,tail=15)))]):
  x=i*355+12
  s+=label(x+24,115,title)+f'<svg x="{x}" y="132" width="350" height="405" viewBox="-90 -10 1730 1900">{art}</svg>'
 for i,(title,art,box) in enumerate([('Hombro original',old,'810 915 420 305'),('Hombro ajustado',pose({}),'810 915 420 305'),('Mejilla con ojo cerrado',pose({}).replace('id="eyeR"','id="eyeR" visibility="hidden"')+'<path d="M855 650 Q942 550 1030 650" fill="none" stroke="#101a38" stroke-width="30" stroke-linecap="round"/>','785 480 465 338'),('Prueba extrema · −150°',pose(dict(armR=-150,pawR=30,head=20)),'660 750 720 524')]):
  x=i*355+36
  s+=label(x,588,title,19,'#aecaff')+f'<svg x="{x}" y="610" width="304" height="220" viewBox="{box}"><rect x="0" y="0" width="2000" height="2000" fill="#7489af"/>{art}</svg>'
 s+=label(40,921,'Escala de las tarjetas',21)+label(40,951,'Simulación a 1 px por dp',16,'#aecaff')
 for x,w in [(310,40),(490,64)]:
  s+=f'<svg x="{x}" y="{925-w*.61}" width="{w}" height="{w*1.22}" viewBox="0 0 1500 1825">{pose({})}</svg>'+label(x+w+15,933,str(w)+' dp',18)
 s+=label(735,920,'Pendiente de revisión',21)+label(735,950,'Comprobar el cuello y la axila al elevar la pata.',18,'#aecaff')
 return s+'</svg>' 
subprocess.run(['rsvg-convert','-o',here/'Revision_Beom.png'],input=build().encode(),check=True)
