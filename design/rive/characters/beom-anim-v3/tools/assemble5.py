# Put the traced parts of poses 03 and 02 back in place, in named nested groups for the rig.
import re, sys, ast
S = '/private/tmp/claude-501/s/859131302215/scratchpad/orig'
def bbs(p):
    out = {}
    for l in open(f'{S}/full{p}/_bb.txt'):
        n, rest = l.split(' ', 1); out[n] = ast.literal_eval(rest.strip())
    return out
BB = {'03': bbs('03'), '02': bbs('02')}
def art(p, n, name=None):
    t = open(f'{S}/full{p}/{n}.svg').read()
    a = t.index('<g id="Layer_1"'); a = t.index('>', a) + 1; b = t.rindex('</g>')
    x0, y0, x1, y1 = BB[p][n]; w, h = x1 - x0, y1 - y0
    dx, dy = x0 - (306 - w / 2), y0 - (396 - h / 2)
    return f'<g id="{name or n + p}_art" transform="translate({dx:.2f} {dy:.2f})">' + t[a:b] + '</g>'
def A(p, n):  # a part with its own underfill below it
    return art(p, n)
NAVY, PURPLE, TONGUE = '#121C4E', '#7A387C', '#F59ED4'
def happy_eye(cx, cy):   # drawn by hand to match pose 02's closed happy eyes: a thick navy crescent with round ends
    return (f'<path d="M{cx-92},{cy+28} C{cx-80},{cy-64} {cx+80},{cy-64} {cx+92},{cy+28} C{cx+72},{cy-8} {cx-72},{cy-8} {cx-92},{cy+28} Z" '
            f'fill="{NAVY}" stroke="{NAVY}" stroke-width="16" stroke-linejoin="round"/>')
def happy_mouth():       # pose 02's open laugh, drawn at pose 03's mouth: cat "w" lip, purple inside, pink tongue
    return (f'<path d="M612,798 Q667,834 723,797 Q779,834 834,798 C834,884 772,918 723,918 C674,918 612,884 612,798 Z" fill="{PURPLE}"/>'
            f'<path d="M660,896 Q723,846 786,896 Q758,916 723,916 Q688,916 660,896 Z" fill="{TONGUE}"/>'
            f'<path d="M612,798 Q667,834 723,797 Q779,834 834,798 C834,884 772,918 723,918 C674,918 612,884 612,798 Z" fill="none" stroke="{NAVY}" stroke-width="13" stroke-linejoin="round"/>'
            f'<path d="M723,772 L723,798" stroke="{NAVY}" stroke-width="11" stroke-linecap="round"/>')
def face(p):  # eyes, nose and mouth: own pieces on top of the head
    s = '\n'.join(g(k.capitalize() + p, art(p, k)) for k in ('mouth', 'nose', 'eyeL', 'eyeR'))
    if p == '03':
        s = g('HappyMouth03', happy_mouth()) + '\n' + s + '\n' + g('HappyEyeL03', happy_eye(503, 640)) + '\n' + g('HappyEyeR03', happy_eye(941, 640))
    return s
def g(name, *kids, pivot=None, op=None, tr=None):
    at = f' data-pivot="{pivot[0]},{pivot[1]}"' if pivot else ''
    at += f' opacity="{op}"' if op is not None else ''
    at += f' transform="{tr}"' if tr else ''
    return f'<g id="{name}"{at}>\n' + '\n'.join(kids) + '\n</g>'
PIV = {  # pose 03 (rest), in the upscaled pose-03 image pixels
 'Head03': (735, 985), 'EarL03': (340, 300), 'EarR03': (1125, 300), 'ArmL03': (545, 1100), 'ArmR03': (925, 1100),
 'LegL03': (330, 1420), 'FootL03': (310, 1600), 'LegR03': (1150, 1420), 'FootR03': (1165, 1600), 'Tail03': (1230, 1600), 'Torso03': (735, 1760),
 # pose 02, in the upscaled pose-02 image pixels (the group is moved into place in Rive)
 'Head02': (610, 1000), 'EarL02': (240, 560), 'EarR02': (820, 270), 'ArmR02': (985, 1030), 'ArmL02': (300, 1010),
 'LegL02': (560, 1110), 'FootL02': (480, 1380), 'LegR02': (800, 1540), 'Torso02': (700, 1500), 'Exclaim02': (1180, 300)}
P = lambda k: PIV[k]
pose03 = g('Pose03',
  g('Tail03', A('03', 'tail'), pivot=P('Tail03')),
  g('Torso03', A('03', 'torso'), pivot=P('Torso03')),
  g('LegL03', g('FootL03', A('03', 'footL'), pivot=P('FootL03')), A('03', 'thighL'), pivot=P('LegL03')),
  g('LegR03', g('FootR03', A('03', 'footR'), pivot=P('FootR03')), A('03', 'thighR'), pivot=P('LegR03')),
  g('ArmL03', A('03', 'armL'), pivot=P('ArmL03')),
  g('ArmR03', A('03', 'armR'), pivot=P('ArmR03')),
  g('Head03', g('EarL03', A('03', 'earL'), pivot=P('EarL03')), g('EarR03', A('03', 'earR'), pivot=P('EarR03')), A('03', 'head'), face('03'), pivot=P('Head03')))
pose02 = g('Pose02',
  g('LegR02', A('02', 'legR'), pivot=P('LegR02')),
  g('Torso02', A('02', 'torso'), pivot=P('Torso02')),
  g('LegL02', g('FootL02', A('02', 'footL'), pivot=P('FootL02')), A('02', 'legL'), pivot=P('LegL02')),
  g('ArmL02', A('02', 'armL'), pivot=P('ArmL02')),
  g('ArmR02', A('02', 'armR'), pivot=P('ArmR02')),
  g('Head02', g('EarL02', A('02', 'earL'), pivot=P('EarL02')), g('EarR02', A('02', 'earR'), pivot=P('EarR02')), A('02', 'head'), face('02'), pivot=P('Head02')),
  g('Exclaim02', art('02', 'exclaim'), pivot=P('Exclaim02')),
  op=sys.argv[2] if len(sys.argv) > 2 else None)

def puff(name, cx, side, size):   # dust cloud drawn as three puffs in Beom's fur white with the ear-rim blue line
    s = ''.join(f'<circle cx="{cx + side*dx:.1f}" cy="{1778 + dy:.1f}" r="{size*sc:.1f}" fill="#E8EEFD" stroke="#7888B9" stroke-width="6"/>'
                for dx, dy, sc in ((0, 0, 1), (-55, 18, 0.7), (60, 14, 0.75)))
    return g(name, s)
DUST = '\n'.join([puff('DustUpL', 435, -1, 95), puff('DustUpR', 1035, 1, 95), puff('DustDownL', 395, -1, 115), puff('DustDownR', 1075, 1, 115)])
mode = sys.argv[3] if len(sys.argv) > 3 else 'both'
body = []
if mode in ('both', '03'): body.append(pose03)
if mode in ('both', '02'): body.append(pose02)
open(sys.argv[1], 'w').write('<svg xmlns="http://www.w3.org/2000/svg" width="1500" height="1825" viewBox="0 0 1500 1825">\n'
  + '<ellipse id="Shadow" cx="740" cy="1780" rx="560" ry="42" fill="#0A1433" opacity="0.7"/>\n' + g('Beom', *body) + '\n' + DUST + '\n</svg>\n')
