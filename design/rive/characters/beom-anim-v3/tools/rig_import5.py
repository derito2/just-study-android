# One-time import for Beom v3 (faithful trace): bones on the named parts of poses 03 and 02.
import math, sys, json, xml.etree.ElementTree as ET
src, out, meta = sys.argv[1:4]
root = ET.parse(src).getroot()
nid = iter(range(1000, 9000)); newid = lambda: f'0:{next(nid)}'
parent = {c: p for p in root.iter() for c in p}
def find(name):
    m = [e for e in root.iter('Node') if e.get('name') == name]; assert len(m) == 1, (name, len(m)); return m[0]
F = lambda v: f'{v:.5f}'.rstrip('0').rstrip('.')
BONES = {}
def wrap(name, p, deg, length):
    art = find(name); par = parent[art]; i = list(par).index(art); th = math.radians(deg)
    c, s = math.cos(th), math.sin(th); bid = newid()
    rb = ET.Element('RootBone', {'x':F(p[0]),'y':F(p[1]),'rotation':F(th),'length':F(length),'name':name.lower(),'id':bid})
    px = ET.SubElement(rb, 'Node', {'x':F(-c*p[0]-s*p[1]),'y':F(s*p[0]-c*p[1]),'rotation':F(-th),'name':name.lower()+'Px'})
    par.remove(art); px.append(art); par.insert(i, rb); parent[rb] = par; parent[px] = rb; parent[art] = px
    BONES[name] = {'id': bid, 'x': p[0], 'y': p[1], 'rot': th}
def holder(name, at, place):
    """Root node for a whole pose: sits at `place`, its content undone from `at` (squash/stretch and travel)."""
    n = find(name); par = parent[n]; i = list(par).index(n); hid = newid()
    h = ET.Element('Node', {'x': F(place[0]), 'y': F(place[1]), 'name': name + 'Root', 'id': hid})
    px = ET.SubElement(h, 'Node', {'x': F(-at[0]), 'y': F(-at[1]), 'name': name + 'RootPx'})
    par.remove(n); px.append(n); par.insert(i, h); parent[h] = par; parent[px] = h; parent[n] = px
    n.set('id', newid()); return hid, n.get('id')
# pose 03 (children first so names stay unique)
for n, p, d, L in [('FootL03',(310,1600),90,110), ('FootR03',(1165,1600),90,110), ('LegL03',(330,1420),120,200), ('LegR03',(1150,1420),60,200),
                   ('EarL03',(340,300),-115,150), ('EarR03',(1125,300),-65,150), ('Head03',(735,985),-90,600),
                   ('ArmL03',(545,1100),88.6,600), ('ArmR03',(925,1100),91.4,600), ('Tail03',(1230,1600),-71,370), ('Torso03',(735,1760),-90,800),
                   ('FootL02',(480,1380),90,120), ('LegL02',(560,1110),100,200), ('EarL02',(240,560),-160,150), ('EarR02',(820,270),-80,150),
                   ('Head02',(610,1000),-90,600), ('ArmR02',(985,1030),-47,450), ('ArmL02',(300,1010),117,220), ('LegR02',(800,1540),85,240),
                   ('Torso02',(700,1500),-90,600), ('Exclaim02',(1180,300),-90,120)]:
    wrap(n, p, d, L)
h03, p03 = holder('Pose03', (735, 1780), (735, 1780))
h02, p02 = holder('Pose02', (700, 1250), (735, 1050))
FACE = {}
for n, at in [('DustUpL',(435,1778)),('DustUpR',(1035,1778)),('DustDownL',(395,1778)),('DustDownR',(1075,1778))]:
    FACE[n] = holder(n, at, at)[0]
for n, at in [('Eyel03',(503,629)),('Eyer03',(941,628)),('Mouth03',(723,812)),('HappyEyeL03',(503,640)),('HappyEyeR03',(941,640)),('HappyMouth03',(723,797))]:
    FACE[n] = holder(n, at, at)[0]
sh = [e for e in root.iter('Shape') if e.get('name') == 'Shadow']; assert len(sh) == 1; sh[0].set('id', newid())
art = root if root.tag == 'Artboard' else root.find('Artboard')
top = list(art); st = ET.Element('Node', {'y': '350', 'name': 'Stage', 'id': newid()})
for c in top: art.remove(c); st.append(c)
art.attrib = {'viewModelId':'0:200','viewModelInstanceId':'0:201','defaultStateMachineId':'0:100','styleId':'0:2',
              'width':'1500','height':'2175','name':'Beom','id':'0:1'}
art.append(ET.Element('LayoutComponentStyle', {'name':'Artboard Style','id':'0:2'})); art.append(st)
ET.indent(art, '  ')
open(out, 'w').write('<Rive version="1" kind="fragment">\n' + ET.tostring(art, encoding='unicode') + '\n</Rive>\n')
json.dump({'bones': BONES, 'pose03': [h03, p03], 'pose02': [h02, p02], 'shadow': sh[0].get('id'), 'face': FACE}, open(meta, 'w'), indent=1)
print(len(BONES), 'bones', h03, h02)
