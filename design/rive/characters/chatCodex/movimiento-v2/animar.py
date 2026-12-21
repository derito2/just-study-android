"""Rebuild only the local editable scene. Coordinates in units of the 03 drawing."""
import cola,re,copy,os,subprocess,json,math,xml.etree.ElementTree as E
from pathlib import Path
from math import radians as rad,cos,sin,pi
os.chdir(Path(__file__).resolve().parent)
v=Path('../referencias/beom-rig-v4')
piv=json.loads((v/'tools/anatomy.json').read_text())['pivots']
alt=json.loads((v/'tools/alt.json').read_text())['pivots']
def load(src,dst):
 subprocess.run(['rive','svg',src,'--out=pruebas/'+dst+'.rml','--force','--quiet'],check=True)
 return {g.get('name'):g for g in E.parse('pruebas/'+dst+'.rml').getroot()[0]}
parts=load('Beom_03.svg','base')
E.register_namespace('', 'http://www.w3.org/2000/svg');alternates=E.parse(v/'vectorcraft/beom_alternates.svg')
for p in alternates.getroot().find("*[@id='mouthOpen']").iter():
 if p.get('d'):
  p.set('d',''.join('M'+d for d in p.get('d').split('M')[1:] if min(map(float,re.findall('[0-9.]+',d)[::2]))<574))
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
muzzle=node(face,'Muzzle',720,712)
for n in ['nose','mouth','mouthOpen','eyeHappyL','eyeHappyR','eyeSleepL','eyeSleepR','eyeL','eyeR']:
 pos=piv['eye'+n[-1]] if n.startswith('eye') else (723,808) if n=='mouthOpen' else piv[n]
 if n in ['nose','mouth','mouthOpen']:
  place(muzzle,n,(pos[0]-720,pos[1]-712),n,opacity=int(n not in alt))
 else:place(face,n,pos,n,opacity=int(n not in alt))
head.append(parts['head'])
# Turn the forehead markings with the muzzle while keeping both cheek contours.
for n in ['Forehead','FarCheek','NearCheek']:node(head,n,735,620,'RootBone',length=60)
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

     if weight is skull:
      w=skull(sx+x+dx,sy+y+dy)
      vals=[round(255*a) for a in w]
      vals[0]+=255-sum(vals)
      return 0x04030201,sum(a<<(8*k) for k,a in enumerate(vals))
     if weight is cola.weight:
      # Quadratic B-spline weights keep the derivative continuous across joints.
      u=weight(sx+x+dx,sy+y+dy)
      j=round(u);v=u-j
      vals=[0]*4
      for b,w in [(j-1,.5*(.5-v)**2),(j,.75-v*v),(j+1,.5*(.5+v)**2)]:
       vals[min(3,max(0,b))]+=w
      packed=[round(a*255) for a in vals]
      packed[vals.index(max(vals))]+=255-sum(packed)
      return 0x04030201,sum(a<<(8*k) for k,a in enumerate(packed))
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
def skull(x,y):
 # Continuous cranium, cheek tufts and stripe fields. No scaling of the head.
 def smooth(t):
  t=max(0,min(1,t));return t*t*(3-2*t)
 z=smooth((y-240)/340)*smooth((1070-y)/225)
 left=smooth((680-x)/295)*z
 right=smooth((x-785)/300)*z
 forehead=smooth((600-y)/290)*smooth((590-abs(x-720))/380)*(1-left-right)
 return [1-left-right-forehead,forehead,left,right]
bind(parts['head'],[(n,735,620,0) for n in ['Crown','Forehead','FarCheek','NearCheek']],skull)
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
 foot.append(parts['foot'+side]);leg.append(parts['thigh'+side])

belly=node(sp,'Abdomen',735,1030)
add(belly,'Node',name='BellyLocal',x=-735,y=-1030).append(parts['torso'])
# Rear leg passes behind the belly throughout, near knee remains in front.
sp.remove(nodes['ThighR']);sp.append(nodes['ThighR'])
for side in 'LR':sp.append(parts['cap'+side])
import cola
chain=[(p.real,p.imag) for p in cola.rest]
bones=[];par=pel;r0=0
for i,((x,y),(u,w)) in enumerate(zip(chain,chain[1:])):
 n='Tail'+str(i);r=math.atan2(w-y,u-x)
 par=node(par,n,x,y,'Bone' if i else 'RootBone',length=math.hypot(w-y,u-x),rotation=r-r0)
 bones.append((n,x,y,r));r0=r
bind(parts['tail'],bones,cola.weight)
pel.append(parts['tail'])
# Reuse the local Beom trigger contract, with a single animation layer controlling all expression keys.
old=E.parse('../../beom-anim-v3/rive/art/beom.rml').getroot()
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
 def show(n,a,b,inv=False):key(n,'opacity',[(0,int(inv)),(a,int(not inv)),(b,int(inv))],True)
 if idx==120:
  shift('Neck','y',[(0,0),(59,-13),(120,0),(183,-14),(240,0)])
  rotate('Head',[(0,0),(69,1.2),(158,-1),(240,0)])
  for side,f,k in [('L',43,-1),('R',167,1)]:
   rotate('ear'+side,[(0,0),(f,0),(f+5,10*k),(f+11,-3*k),(f+20,0)])
   key('eye'+side,'scaleY',[(0,1),(104,1),(109,.07),(112,.07),(118,1)])
   show('eye'+side,109,113,True);show('eyeSleep'+side,109,113)
  for j in range(4):
   n='Tail'+str(j)
   def local(A):return A[j]-(A[j-1] if j else 0)
   keys=[(60*cycle+t,local(A)-local(cola.poses[0][1])) for cycle in range(4) for t,A in cola.poses[:-1]]+[(240,0)]
   rotate(n,keys)
   # Periodic Hermite timing. Ease only at a change of direction.
   rates=[(b[1]-a[1])/(b[0]-a[0]) for a,b in zip(keys,keys[1:])]
   def slope(i):
    a,b=rates[i-1],rates[i%len(rates)]
    return 2*a*b/(a+b) if a*b>0 else 0
   for i,r in enumerate(rates):
    if r:tracks[n][0][i][0].attrib.update(x1='.333333',x2='.666667',y1=fmt(slope(i)/(3*r)),y2=fmt(1-slope(i+1)/(3*r)))
  return
 # Planted phase. Offsets of the hip are cancelled at the thigh and forepaw.
 loadkeys=[(0,0),(7,-9),(13,54),(17,-12),(25,0),(61,0),(70,-9),(77,67),(87,-14),(98,4),(112,0)]
 chestkeys=[(0,0),(7,-17),(13,27),(17,-10),(25,0),(61,0),(70,-8),(77,30),(87,-8),(98,3),(112,0)]
 shift('Spine','y',chestkeys)
 key('Abdomen','scaleY',[(t,1-(a+b)/707) for (t,a),(_,b) in zip(loadkeys,chestkeys)])
 shift('Pelvis','y',[(0,0),(7,-9),(13,54),(17,-12),(43,-411),(70,-9),(77,67),(87,-14),(98,4),(112,0)])
 for j in (3,4):
  tracks['Pelvis'][0][j][0].attrib.update(x1='.333333',y1='.666667' if j==3 else '0',x2='.666667',y2='1' if j==3 else '.333333')
 # Counterweights at the neck and shoulders. Distal contact independent of the body.
 shift('Neck','y',[(0,0),(6,-5),(14,18),(21,-9),(43,-16),(70,0),(79,16),(89,-6),(106,0)])
 rotate('Head',[(0,0),(7,-2),(13,3),(23,-6),(40,-19),(48,-21),(59,-15),(70,-2),(78,5),(89,-2),(106,0)])
 arc('Spine',-3)
 shift('Neck','x',[(0,0),(17,0),(34,63),(47,77),(59,53),(70,0)])
 # Three authored views. Every column is a separate local control in rest units.
 #                         front   partial   three-quarter  return
 views={'Forehead':[(0,0),(-31,-5),(-61,-11),(-25,-4)],
        'FarCheek':[(0,0),(7,-14),(22,-32),(8,-12)],
        'NearCheek':[(0,0),(-8,-16),(-18,-38),(-6,-14)],
        'earL':[(0,0),(14,6),(42,22),(17,8)],
        'earR':[(0,0),(-21,10),(-56,32),(-18,9)],
        'Muzzle':[(0,0),(-20,-16),(-46,-49),(-16,-15)],
        'eyeHappyL':[(0,0),(-25,-12),(-46,-33),(-16,-12)],
        'eyeHappyR':[(0,0),(-17,-15),(-31,-40),(-11,-13)]}
 for n,V in views.items():
  for axis,p in enumerate('xy'):
   a,b,c,d=[v[axis] for v in V]
   shift(n,p,[(0,0),(11,0),(24,b),(41,c),(51,c),(63,d),(75,0)])
 for side,k in [('L',-1),('R',1)]:
  rotate('ear'+side,[(0,0),(9,-k*3),(15,k*6),(23,-k*4),(46,2*k),(71,-4*k),(81,8*k),(91,-3*k),(103,0)])
  # Eyes lead, ears follow. Blink only belongs to idle.
  shift('eye'+side,'x',[(0,0),(4,-14),(10,-14),(15,0),(83,0),(88,5),(98,0)])
  key('eye'+side,'scaleX',[(0,1),(4,1.065),(10,1.035),(14,1),(97,1)])
  key('eye'+side,'scaleY',[(0,1),(4,1.1),(8,1.08),(11,.26),(82,.26),(89,1.05),(97,1)])
  show('eye'+side,11,83,True);show('eyeHappy'+side,11,83)
  key('eyeHappy'+side,'scaleY',[(0,.52),(11,.52),(19,.91),(42,1.05),(67,.87),(76,.68),(83,.26),(100,1)])
  key('eyeHappy'+side,'scaleX',[(0,1),(20,1),(43,.88 if k<0 else 1.02),(70,1)])
  key('seam'+side,'opacity',[(0,0),(17,0),(24,1),(63,1),(70,0)])
  # Arm length absorbs load; the paw itself retains its volume.
  total=[(t,a+b) for (t,a),(_,b) in zip(loadkeys,chestkeys)]
  key('Shoulder'+side,'scaleY',[(t,1-v/676 if t not in [25,61] else (.7 if k<0 else .88)) for t,v in total])
  key('Shoulder'+side,'scaleX',[(0,1),(17,1),(32,.68 if k<0 else .97),(55,.68 if k<0 else .97),(70,1)])
  shift('Thigh'+side,'y',[(t,-v) for t,v in total if t<=17]+[(29,-94 if k<0 else 103),(43,-141 if k<0 else 218),(54,-177 if k<0 else 160)]+[(t,-v) for t,v in total if t>=70])
  shift('Thigh'+side,'x',[(0,0),(17,0),(30,92 if k<0 else -155),(43,151 if k<0 else -298),(54,163 if k<0 else -291),(70,0)])
 show('mouth',10,86,True);show('mouthOpen',10,86)
 # Upper lip is anchored at the end of the nose in all views.
 lips=[(0,.35),(10,.35),(17,.52),(28,.76),(42,.92),(53,.89),(68,.64),(77,.45),(86,.16),(98,.19)]
 key('mouthOpen','scaleY',lips)
 key('mouthOpen','scaleX',[(0,.77),(10,.77),(24,.9),(43,.97),(70,.92),(86,.76)])
 key('mouthOpen','y',[(t,57+116*s) for t,s in lips])
 key('mouthOpen','x',[(0,-15),(17,-15),(42,-17),(70,-16),(90,-15)])
 arc('ArmR',-116);arc('ForearmR',-34)
 rotate('HandR',[(0,0),(17,0),(26,13),(36,122),(46,139),(54,111),(64,12),(70,0)])
 for p in ('scaleX','scaleY'):
  key('Pads',p,[(0,.64),(29,.64),(36,.82),(53,.82),(59,.64),(70,.64)])
  key('FistR',p,[(0,1),(26,1),(30,.82),(58,.82),(62,1)])
  key('ThighL',p,[(0,1),(17,1),(35,.94),(55,.94),(70,1)])
  key('ThighR',p,[(0,1),(17,1),(35,.94),(55,.94),(70,1)])
 arc('ArmL',27);arc('ForearmL',63);arc('HandL',-58)
 shift('ShoulderL','x',[(0,0),(17,0),(41,48),(53,43),(70,0)])
 show('Pads',30,59);show('FistR',30,59,True)
 arc('ThighL',12);arc('ShinL',-6);arc('FootL',-9)
 arc('ThighR',-5);arc('ShinR',12);arc('FootR',12)
 for j in range(4):
  rotate('Tail'+str(j),[(0,0)]+[(f+4*j,d*(1-.11*j)) for f,d in [(11,-5),(23,13),(39,-9),(57,-14),(74,13),(86,-6),(96,2),(104,0)]])
timeline('idle',240,120);timeline('happy',120,121)
# A separate tail layer blends only the angular channels for 300 ms on lift-off.
# This lets the wave finish from any starting phase without delaying eye contact.
layer=copy.deepcopy(sm.find('StateMachineLayer'));layer.set('name','Tail')
mapping={'0:113':'0:111','0:114':'0:112','0:120':'0:122','0:121':'0:123'}
for g in layer.iter():
 for k in ['id','stateToId','animationId']:
  if g.get(k) in mapping:g.set(k,mapping[g.get(k)])
  elif k=='id':g.attrib.pop(k,None)
 if g.tag=='StateTransition' and g.get('duration'):g.set('duration','300' if g.get('stateToId')=='0:112' else '150')
sm.append(layer)
for i,source in enumerate(ab.findall('LinearAnimation')):
 dst=add(ab,'LinearAnimation',loopValue=source.get('loopValue'),duration=source.get('duration'),fps=60,name=['tailSway','tailJump'][i],id='0:'+str(122+i))
 for g in list(source):
  if g.get('objectId') in [nodes['Tail'+str(j)].get('id') for j in range(4)]:source.remove(g);dst.append(g)
E.indent(root)
E.ElementTree(root).write('rig/art/beom.rml',encoding='unicode')
