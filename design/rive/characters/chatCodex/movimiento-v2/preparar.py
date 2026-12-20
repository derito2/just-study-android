from pathlib import Path
import xml.etree.ElementTree as E, re, json, copy, subprocess, base64
here=Path(__file__).resolve().parent
v=here.parent/'referencias'/'beom-rig-v4'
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
import os
os.chdir(here)
before=copy.deepcopy(parts)
ink,fur,blue,shade,light='#0e1f52','#eff3fe','#253f88','#c8d4f6','#3e60b4'
def draw(n,d,c=fur,w=0):
 p=E.Element('{%s}path'%ns,d=d,fill=c)
 if w:p.attrib.update({'stroke':ink,'stroke-width':str(w),'stroke-linejoin':'round','stroke-linecap':'round'})
 parts[n][0].append(p)
 return p
for n in ['torso','tail','armL','armR','thighL','thighR']:
 del parts[n][0][:]
# Continuous belly and bib, with the neckline completely under the skull.
draw('torso','M507 915 C540 774 902 765 946 916 C1032 1042 1090 1150 1080 1330 C1065 1560 986 1737 735 1737 C488 1737 364 1560 374 1300 C380 1117 460 1010 507 915Z',fur,16)
draw('torso','M442 1030 Q491 907 541 852 L901 851 Q964 909 1004 1031 Q959 1100 869 1078 L880 1047 Q790 1067 722 1098 L573 1052 Q555 1075 559 1113 Q521 1085 423 1073Z',shade)
draw('torso','M405 1323 C530 1595 937 1652 1060 1344 C1018 1605 913 1729 735 1729 Q450 1729 405 1323',shade)
draw('torso','M480 1331 Q623 1450 677 1480 Q710 1507 744 1470 Q837 1390 952 1357 Q818 1554 739 1579 Q594 1553 480 1331',shade)
for side in 'LR':
 n='thigh'+side
 if side=='R':parts[n][0].set('transform','translate(1410 0) scale(-1 1)')
 draw(n,'M204 1618 C114 1528 202 1332 350 1327 C507 1320 568 1445 494 1595 C435 1704 268 1714 204 1618Z',fur,15)
 draw(n,'M193 1577 Q301 1600 330 1422 Q417 1325 475 1428 Q545 1506 468 1620 Q294 1716 193 1577',shade)
 draw(n,'M205 1441 Q229 1380 282 1353 Q320 1370 350 1495 Q267 1440 205 1441',blue)
 n='arm'+side
 if side=='R':parts[n][0].set('transform','translate(1450 0) scale(-1 1)')
 # Same control polygons in fill and open outline, including a shared elbow vertex.
 shoulder='M413 1102 C467 986 599 1046 610 1193 C616 1240 626 1287 641 1338'
 elbow=' C663 1413 696 1510 710 1588 C726 1685 503 1692 451 1603 C404 1528 374 1428 373 1321 C371 1235 385 1155 413 1102'
 draw(n,shoulder+elbow+'Z',fur)
 draw(n,'M597 1179 Q619 1282 641 1338 Q600 1310 597 1179Z',shade).attrib.update(id='seam'+side,opacity='0')
 draw(n,'M631 1308 Q685 1460 710 1588 Q659 1452 631 1308Z',shade)
 draw(n,'M641 1338'+elbow+' Q422 1083 434 1071','none',15)
 draw(n,'M385 1189 Q396 1130 421 1103 Q463 1103 521 1253Z',blue)
 draw(n,'M378 1270 Q435 1317 505 1359 Q448 1371 379 1366Z',blue)
 draw(n,'M387 1394 Q469 1433 515 1452 Q449 1488 401 1462Z',blue)
 draw(n,'M427 1540 Q487 1538 545 1546 Q472 1572 459 1612Z',blue)
 draw(n,'M391 1188 L421 1113 Q430 1117 411 1199Z M378 1281 L397 1299 L399 1363 L379 1360Z M391 1401 L408 1411 L411 1466 L402 1458Z',light)
 # Complete the wrist and heel under the original toe highlights.
 for key,x,y,rx,ry in [('paw',570 if side=='L' else 880,1630,142,100),('foot',353 if side=='L' else 1056,1652,113,81)]:
  g=parts[key+side][0]
  g.insert(0,E.Element('{%s}ellipse'%ns,cx=str(x),cy=str(y),rx=str(rx),ry=str(ry),fill=fur,stroke=ink if key=='foot' else fur,**{'stroke-width':'12'}))
# Taper the rectangular upper corners of the original paw traces inside the wrists.
for side in 'LR':
 for p in parts['paw'+side][0].iter():
  if not p.get('d'):continue
  def round_wrist(m):
   x,y=map(float,m.groups())
   if y<1605:
    f=((1605-y)/65)**2
    if side=='L':x+=max(0,495-x)*.64*f
    else:x-=max(0,x-965)*.66*f
   return f'{x:.3f} {y:.3f}'
  p.set('d',re.sub(r'([0-9.]+) ([0-9.]+)',round_wrist,p.get('d')))
import cola
for d,c,w in cola.shapes(cola.rest):draw('tail',d,c,w)
# Trim old neck fragments that used to rotate with the cheeks.
for p in list(parts['head'][0].iter()):
 if p.get('fill') not in (ink,'#1b3070',blue,light,'#7a99df'):continue
 def trim(m):
  x,y=map(float,m.groups())
  if 892<x<998 and y>988:y=min(y,993-(x-904)*.31)
  if 430<x<537 and y>987:y=min(y,994+(x-530)*.29)
  return f'{x} {y}'
 ds=[]
 for d in p.get('d').split('M')[1:]:
  if min(map(float,re.findall(r'[0-9.]+',d)[1::2]))>935:continue
  ds.append('M'+re.sub(r'([0-9.]+) ([0-9.]+)',trim,d))
 if ds:p.set('d',''.join(ds))
 else:p.set('fill','none')
for side,x in [('L',371),('R',1077)]:
 g=parts['ear'+side][0]
 g.insert(0,E.Element('{%s}ellipse'%ns,cx=str(x),cy='331',rx='122',ry='141',fill=fur,stroke=fur,**{'stroke-width':'13'}))
# The near forepaw used to hide the cropped medial edge of each back foot.
for side in 'LR':
 n='foot'+side
 del parts[n][0][:]
 if side=='R':parts[n][0].set('transform','translate(1410 1) scale(-1 1)')
 draw(n,'M231 1696 C214 1622 297 1550 390 1577 C463 1595 480 1689 448 1721 C415 1753 248 1750 231 1696Z',fur,14)
 draw(n,'M341 1577 C388 1614 395 1684 375 1717 Q306 1731 258 1704 Q295 1748 415 1732 Q477 1722 450 1638 Q425 1584 341 1577Z',shade)
 draw(n,'M286 1640 Q270 1667 298 1733 Q270 1732 273 1672Z M375 1647 Q361 1700 386 1735 Q351 1732 366 1660Z',ink)
 draw(n,'M274 1683 Q270 1649 290 1639 L281 1682Z M364 1686 Q362 1651 378 1644 L372 1685Z','#a7b8ec')
(here/'Beom_03.svg').write_text(string(root))
vc=['/Users/dero/.local/bin/vectorcraft-cli','--safe-mode','run','--in']
for src,dst in [('Beom_03.svg','Beom_03.vectorcraft'),('Beom_03.vectorcraft','pruebas/Reabierto.png')]:
 subprocess.run(vc+[src,'--export',dst,'--width','400'],env=dict(os.environ,VECTORCRAFT_NO_PREFS='1'),check=True)
from PIL import Image,ImageDraw,ImageFont,ImageChops
from io import BytesIO
def render(P,angles={},box='-200 0 1900 1900',w=360,only=None):
 out=f'<svg xmlns="{ns}" viewBox="{box}">'
 order=only or a['order'][:]
 if P is before and angles.get('armR',0)<-110:
  for k in ('armR','pawR'):order.remove(k);order.append(k)
 for n in order:
  chain=[n]
  if n.startswith('paw'):chain.insert(0,'arm'+n[-1])
  if n in ['earL','earR','eyeL','eyeR','nose','mouth']:chain.insert(0,'head')
  tr=' '.join('rotate(%s %s %s)'%(angles[k],*a['pivots'][k]) for k in chain if k in angles)
  s=string(P[n])
  if abs(angles.get(n,0))>8:s=s.replace('opacity="0"','opacity="1"')
  out+=f'<g transform="{tr}">{s}</g>'
 return Image.open(BytesIO(subprocess.check_output(['rsvg-convert','-w',str(w)],input=(out+'</svg>').encode())))
def sheet(path,rows,w,h,cols):
 im=Image.new('RGB',(w*cols,(h+43)*((len(rows)+cols-1)//cols)),'#101a38')
 d=ImageDraw.Draw(im)
 for i,(title,p,bg) in enumerate(rows):
  x=i%cols*w;y=i//cols*(h+43)
  d.text((x+16,y+10),title,fill='#bed4ff',font=ImageFont.truetype('/System/Library/Fonts/Supplemental/Arial Bold.ttf',19))
  if bg:d.rectangle((x,y+43,x+w-1,y+42+h),bg)
  im.paste(p,(x+(w-p.width)//2,y+43+(h-p.height)//2),p)
 im.save(path)
turn=dict(head=12,armR=-58,pawR=18,tail=15)
extreme=dict(head=20,armR=-150,pawR=30)
rows=[(t,render(p,q),None) for t,p,q in [('03   Aprobado',before,{}),('03   Revisión',parts,{}),('−58°   Antes',before,turn),('−58°   Ahora',parts,turn)]]
for title,q,box in [('Axila',turn,'695 890 765 680'),('Mandíbula',extreme,'625 555 765 680')]:
 for t,p in [('antes',before),('ahora',parts)]:rows.append((title+'  /  '+t,render(p,q,box), '#839ac4'))
sheet('Revision_Beom.png',rows,370,360,4)
rows=[]
for p,t in [(before,'Antes'),(parts,'Ahora')]:
 for names in ['torso','capL capR','armL armR','pawL pawR','thighL thighR footL footR','tail']:
  rows.append((t+'   '+names.split()[0],render(p,{},'0 750 1500 1080',320,names.split()),'#788fb7'))
sheet('pruebas/Despiece.png',rows,325,235,3)
rows=[]
for side,k in [('L',1),('R',-1)]:
 for bg in [None,'#f9fbff']:
  for r in [0,30,58,90,120,150,-62]:
   q={'arm'+side:r*k,'paw'+side:-k*r/5,'head':-k*r*.13,'tail':k*r*.22}
   if r<0:q.update(armL=-64,armR=68,pawL=-15,pawR=20)
   rows.append((side+'   '+str(r*k)+'°',render(parts,q,'-350 -140 2200 2070',228),bg))
sheet('pruebas/Recorrido.png',rows,230,218,7)
sheet('pruebas/Escala.png',[(str(w)+' dp',render(p,{},'0 0 1500 1825',w),bg) for bg in [None,'white'] for p in [before,parts] for w in [40,64]],108,90,4)
