"""Rebuild only the local editable scene. Coordinates in units of the 03 drawing."""
import re,copy,os,subprocess,json,math,xml.etree.ElementTree as E
from pathlib import Path
from math import radians as rad,cos,sin,pi
os.chdir(Path(__file__).resolve().parent)
v=Path('referencias/beom-rig-v4')
piv=json.loads((v/'tools/anatomy.json').read_text())['pivots']
alt=json.loads((v/'tools/alt.json').read_text())['pivots']
def load(src,dst):
 subprocess.run(['rive','svg',src,'--out=pruebas/'+dst+'.rml','--force','--quiet'],check=True)
 return {g.get('name'):g for g in E.parse('pruebas/'+dst+'.rml').getroot()[0]}
parts=load('Beom_03.svg','base')
E.register_namespace('', 'http://www.w3.org/2000/svg');alternates=E.parse(v/'vectorcraft/beom_alternates.svg')
for p in alternates.getroot().find("*[@id='mouthOpen']").iter():
 if p.get('d'):
  p.set('d',''.join('M'+d for d in p.get('d').split('M')[1:] if min(map(float,re.findall('[0-9.]+',d)[::2]))<578))
sole=alternates.getroot().find("*[@id='soleR']")[0]
sole.insert(0,E.Element('{http://www.w3.org/2000/svg}ellipse',cx='1194',cy='1134',rx='178',ry='200',fill='#eff3fe',stroke='#0e1f52',**{'stroke-width':'15'}))
alternates.write('pruebas/alternos.svg',encoding='unicode')
parts.update(load('pruebas/alternos.svg','alternos'))
def fmt(x):return str(round(x,6)) if isinstance(x,float) else str(x)
def add(g,tag,**kw):return E.SubElement(g,tag,{k:fmt(x) for k,x in kw.items()})
root=E.Element('Rive',version='1',kind='fragment')
ab=add(root,'Artboard',name='Beom',width=2000,height=2430,id='0:1',viewModelId='0:200',viewModelInstanceId='0:201',defaultStateMachineId='0:100',styleId='0:2')
add(ab,'LayoutComponentStyle',name='Style',id='0:2')
nodes={}
def register(n,g):
 g.set('id','0:'+str(1000+len(nodes)));nodes[n]=g
 return g
def node(parent,n,x=0,y=0,kind='Node',**kw):
 if kind!='Bone':kw.update(x=x,y=y)
 return register(n,add(parent,kind,name=n,**kw))
def place(parent,n,pt,src=None,**kw):
 g=node(parent,n,*pt,**kw)
 if src:
  a,b=alt.get(src,piv.get(src,(0,0)))
  add(g,'Node',name=src+'Art',x=-a,y=-b).append(parts[src])
 return g
# Rive paints siblings from last to first. Use rest-space coordinates inside each pivot.
def joint(parent,n,pt,L=80,**kw):
 g=node(parent,n,*pt,kind='RootBone',length=L,**kw)
 return add(g,'Node',name=n+'Space',x=-pt[0],y=-pt[1])
stage=node(ab,'Stage',265,587)
pel=joint(stage,'Pelvis',(735,1500))
sp=joint(pel,'Spine',(735,1420))
ch=joint(sp,'Chest',(735,1130))
neck=joint(ch,'Neck',(735,1040))
head=joint(neck,'Head',piv['head'])
face=node(head,'Face')
for n in ['mouthOpen','mouth','nose','eyeHappyL','eyeHappyR','eyeSleepL','eyeSleepR','eyeL','eyeR']:
 pos=piv['eye'+n[-1]] if n.startswith('eye') else (723,808) if n=='mouthOpen' else piv[n]
 place(face,n,pos,n,opacity=int(n not in alt))
head.append(parts['head'])
# Turn the forehead markings with the muzzle while keeping both cheek contours.
node(head,'BrowPlane',735,620,'RootBone',length=60)
node(head,'Crown',735,620,'RootBone',length=60)
for side in 'LR':
 n='ear'+side
 joint(head,n,piv[n],175).append(parts[n])
def bind(g,bones,weight,mirror=False):
 for sh in g.iter('Shape'):
  sx,sy=[float(sh.get(k,0)) for k in 'xy']
  if mirror:sx=1450-sx
  for path in sh.findall('PointsPath'):
   skin=add(path,'Skin',name='Skin',xx=-1 if mirror else 1,tx=sx,ty=sy)
   for n,x,y,r in bones:
    add(skin,'Tendon',name=n,boneId=nodes[n].get('id'),tx=x,ty=y,xx=cos(r),xy=sin(r),yx=-sin(r),yy=cos(r))
   for pt in list(path)[:-1]:
    x,y=[float(pt.get(k,0)) for k in 'xy']
    def pack(dx=0,dy=0):
     u=max(0,min(len(bones)-1,weight(sx+(-1 if mirror else 1)*(x+dx),sy+y+dy)))
     i=min(len(bones)-2,int(u));b=round(255*(u-i))
     return (i+1+256*(i+2),255-b+256*b)
    ind,val=pack()
    if pt.tag=='StraightVertex':add(pt,'Weight',indices=ind,values=val)
    else:
     args={}
     for k in ['in','out']:
      r=float(pt.get(k+'Rotation',float(pt.get('rotation',0))+(pi if k=='in' else 0)))
      d=float(pt.get(k+'Distance',pt.get('distance',0)))
      args[k+'Indices'],args[k+'Values']=pack(cos(r)*d,sin(r)*d)
     add(pt,'CubicWeight',indices=ind,values=val,**args)
bind(parts['head'],[('Crown',735,620,0),('BrowPlane',735,620,0)],
     lambda x,y:max(0,1-((x-735)/530)**2)*max(0,min(1,(970-y)/230)))
for side in 'RL':
 x,y=piv['arm'+side]
 shoulder=joint(ch,'Shoulder'+side,(x,y))
 arm=node(shoulder,'Arm'+side,x,y,'RootBone',length=252,rotation=pi/2)
 fore=node(arm,'Forearm'+side,kind='Bone',length=268)
 wrist=add(fore,'Node',name='Wrist'+side,rotation=-pi/2,x=268,y=x-piv['paw'+side][0])
 paw=joint(wrist,'Hand'+side,(0,0))
 if side=='R':
  place(paw,'Pads',(0,10),'soleR',scaleX=.68,scaleY=.68,opacity=0)
 place(paw,'Fist'+side,(0,0),'paw'+side)
 g=parts['arm'+side]
 register('seam'+side,g.find(".//Shape[@name='seam"+side+"']"))
 bind(g,[('Arm'+side,x,y,pi/2),('Forearm'+side,x,y+252,pi/2)],lambda x,y:(y-1210)/260,side=='R')
 shoulder.append(g)
for side in 'LR':
 x,y=piv['thigh'+side]
 leg=joint(sp,'Thigh'+side,(x,y))
 shin=joint(leg,'Shin'+side,(x,1490))
 foot=joint(shin,'Foot'+side,piv['foot'+side])
 if side=='L':
  parts['soleL']=copy.deepcopy(parts['soleR']);alt['soleL']=alt['soleR']
  place(foot,'Kick',(341,1643),'soleL',opacity=0,scaleX=.72,scaleY=.65)
 foot.append(parts['foot'+side]);leg.append(parts['thigh'+side])

sp.append(parts['torso'])
for side in 'LR':sp.append(parts['cap'+side])
chain=[(1030,1560),(1190,1582),(1305,1495),(1321,1350),(1260,1240)]
bones=[];par=pel;r0=0
for i,((x,y),(u,w)) in enumerate(zip(chain,chain[1:])):
 n='Tail'+str(i);r=math.atan2(w-y,u-x)
 par=node(par,n,x,y,'Bone' if i else 'RootBone',length=math.hypot(w-y,u-x),rotation=r-r0)
 bones.append((n,x,y,r));r0=r
bind(parts['tail'],bones,lambda x,y:(x-1080)/164 if x<1250 and y>1490 else 1.48+(1510-y)/122)
pel.append(parts['tail'])
# Reuse the local Beom trigger contract, with a single animation layer controlling all expression keys.
old=E.parse('../beom-anim-v3/rive/art/beom.rml').getroot()
sm=old.find('.//StateMachine');sm.remove(sm.find("StateMachineLayer[@name='Tail']"));ab.append(sm)
root.append(old.find('ViewModel'))
def timeline(name,N,idx):
 anim=add(ab,'LinearAnimation',loopValue='loop' if idx==120 else 'oneShot',fps=60,duration=N,name=name,id='0:'+str(idx))
 tracks={}
 def key(n,p,keys,hold=False):
  if n not in tracks:tracks[n]=add(anim,'KeyedObject',objectId=nodes[n].get('id'))
  prop=add(tracks[n],'KeyedProperty',property=p)
  for f,v in keys:
   k=add(prop,'KeyFrameDouble',value=v,frame=f,interpolationType='hold' if hold else 'cubic')
   if not hold:add(k,'CubicEaseInterpolator',x1=.36,y1=0,x2=.64,y2=1)
 def rotate(n,keys):key(n,'rotation',[(t,float(nodes[n].get('rotation',0))+rad(v)) for t,v in keys])
 def shift(n,p,keys):key(n,p,[(t,float(nodes[n].get(p,0))+v) for t,v in keys])
 def arc(n,deg):rotate(n,[(0,0),(17,0),(30,deg*.8),(42,deg),(53,.93*deg),(70,0)])
 def turn(n,p,v):
  if n.startswith('Thigh') and p=='x':
   footX=331 if n.endswith('L') else 1086
   keys=[(f,(735-footX)*(1-1/s)) for f,s in spread if f<=17 or f>=70]
   shift(n,p,sorted(keys+[(39,v),(51,v*.95)]))
  else:shift(n,p,[(0,0),(17,0),(39,v),(51,v*.95),(70,0)])
 def show(n,a,b,inv=False):key(n,'opacity',[(0,int(inv)),(a,int(not inv)),(b,int(inv))],True)
 if idx==120:
  shift('Neck','y',[(0,0),(59,-13),(120,0),(183,-14),(240,0)])
  rotate('Head',[(0,0),(69,1.2),(158,-1),(240,0)])
  for side,f,k in [('L',43,-1),('R',167,1)]:
   rotate('ear'+side,[(0,0),(f,0),(f+5,10*k),(f+11,-3*k),(f+20,0)])
   key('eye'+side,'scaleY',[(0,1),(104,1),(109,.07),(112,.07),(118,1)])
   show('eye'+side,109,113,True);show('eyeSleep'+side,109,113)
  for j in range(4):
   rotate('Tail'+str(j),[(f,(4+j)*sin((f-j*4)*pi/60)) for f in range(0,241,10)])
  return
 key('Stage','scaleY',[(0,1),(12,.885),(17,1.035),(33,1),(59,1),(70,1.035),(77,.86),(87,1.035),(98,.99),(110,1)])
 spread=[(0,1),(12,1.045),(17,.98),(33,1),(59,1),(70,.98),(77,1.052),(87,.99),(98,1.005),(110,1)]
 key('Stage','scaleX',spread)
 for side in 'LR':
  x=piv['paw'+side][0]
  shift('Shoulder'+side,'x',[(t,(735-x)*(1-1/s)) for t,s in spread])
 # Squash about the floor. Cubic controls reproduce the two halves of a parabola.
 for prop,base in [('x',735),('y',1768)]:
  target=next(o for o in tracks['Stage'] if o.get('property')=='scale'+prop.upper())
  key('Stage',prop,[(int(k.get('frame')),float(stage.get(prop))+base*(1-float(k.get('value')))) for k in target])
 key('Pelvis','y',[(0,1500),(17,1500),(43,1069),(70,1500)])
 for j,k in enumerate(tracks['Pelvis'][0]):
  k[0].attrib.update(x1='.333333',y1='.666667' if j==1 else '0',x2='.666667',y2='1' if j==1 else '.333333')
 rotate('Head',[(0,0),(13,4),(25,-5),(42,-15),(55,-12),(69,-3),(78,5),(91,-2),(106,0)])
 arc('Spine',-5);arc('Neck',-2);turn('BrowPlane','x',-76);turn('Face','x',-107);turn('Face','y',-24)
 turn('nose','x',-27);turn('mouthOpen','x',-25)
 key('Head','scaleX',[(0,1),(17,1),(39,.92),(54,.93),(70,1)])
 for side,k in [('L',-1),('R',1)]:
  rotate('ear'+side,[(0,0),(14,k*4),(26,-6*k),(49,3*k),(73,-5*k),(82,8*k),(97,0)])
  turn('ear'+side,'x',-32 if side=='R' else 23)
  key('eye'+side,'scaleY',[(0,1),(6,1),(11,.1),(83,.1),(89,1)])
  show('eye'+side,11,83,True);show('eyeHappy'+side,11,83)
  key('eyeHappy'+side,'scaleY',[(0,.35),(11,.35),(19,1),(76,1),(82,.3),(100,1)])
  key('seam'+side,'opacity',[(0,0),(17,0),(23,1),(64,1),(70,0)])
 show('mouth',12,84,True);show('mouthOpen',12,84)
 key('mouthOpen','scaleY',[(0,.28),(12,.28),(24,.91),(72,.91),(84,.28),(100,1)])
 shift('mouthOpen','y',[(0,-9),(12,-9),(24,60),(72,60),(84,-9),(92,0)])
 arc('ArmR',-115);arc('ForearmR',-29);rotate('HandR',[(0,0),(17,0),(26,13),(36,123),(46,141),(54,109),(64,12),(70,0)])
 for p in ('scaleX','scaleY'):
  key('Pads',p,[(0,.61),(29,.61),(36,.8),(53,.8),(59,.61),(70,.61)])
  key('FistR',p,[(0,1),(26,1),(30,.79),(58,.79),(62,1)])
  key('ThighL',p,[(0,1),(17,1),(35,.86),(55,.86),(70,1)])
  key('ThighR',p,[(0,1),(17,1),(35,.9),(55,.9),(70,1)])
 arc('ArmL',34);arc('ForearmL',38);arc('HandL',-12)
 key('ShoulderL','scaleY',[(0,1),(17,1),(35,.71),(52,.74),(70,1)])
 key('ShoulderL','scaleX',[(0,1),(17,1),(35,.65),(52,.69),(70,1)])
 show('Kick',29,60)
 for p,k in [('scaleX',.72),('scaleY',.65)]:key('Kick',p,[(0,.48),(29,.48),(37,k),(53,k),(60,.48)])
 show('Pads',30,59);show('FistR',30,59,True)
 turn('ThighL','x',306);turn('ThighL','y',-196);arc('ThighL',28);arc('ShinL',-8);arc('FootL',-32)
 turn('ThighR','x',-244);turn('ThighR','y',204);arc('ThighR',-14);arc('ShinR',16);arc('FootR',17)
 for j in range(4):
  rotate('Tail'+str(j),[(0,0)]+[(f+4*j,d*(1-.1*j)) for f,d in [(11,-5),(24,17),(43,-9),(59,-14),(74,12),(87,-5),(104,0)]])
timeline('idle',240,120);timeline('happy',120,121)
E.indent(root)
E.ElementTree(root).write('rig/art/beom.rml',encoding='unicode')
