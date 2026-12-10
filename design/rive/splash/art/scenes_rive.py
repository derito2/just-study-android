"""Phase 19A-2 G: a launch scene from tools/design (public or private) -> enriched SVG -> Rive markup with
the 1.5 s entrance (cover lifts, layers settle by depth) and a quiet ambient loop. Usage:
    python3 design/rive/splash/art/scenes_rive.py public flash3 design/rive/splash/art 3
    python3 design/rive/splash/art/scenes_rive.py private photo_01 design/rive/private/art 11   # git-ignored output
The last argument is the RML id prefix (one per file). The private scenes come from tools/design/splash_vector_private.py,
which is git-ignored, and their output only ever goes to design/rive/private/ (D19-5)."""
import math, random, re, subprocess, sys
from pathlib import Path
ROOT = Path('/Users/dero/Documents/JustStudyApp')
sys.path.insert(0, str(ROOT / 'tools/design'))
import splash_vector as sv
from splash_vector import W, H, WHITE, DEEP, B1, circle
kind, name, out, P = sys.argv[1], sys.argv[2], Path(sys.argv[3]), sys.argv[4]
mod = sv if kind == 'public' else __import__('splash_vector_private')
s = getattr(mod, name)()
rnd = random.Random(hash(name) & 0xffff)
def lay(n): return next((l for l in s.layers if l.name == n), None)
# the detail the Canvas version had to leave out: vector grain in the sky and over the ground
sky = lay('sky') or s.layers[0]
sky.path(''.join(circle(rnd.uniform(0, W), rnd.uniform(0, H * 0.55), rnd.uniform(0.6, 1.4)) for _ in range(260)), WHITE, 0.12)
sky.path(''.join(circle(rnd.uniform(0, W), rnd.uniform(0, H * 0.55), rnd.uniform(0.6, 1.4)) for _ in range(160)), B1, 0.16)
shade = lay('shade') or s.layers[-1]
shade.path(''.join(circle(rnd.uniform(0, W), rnd.uniform(H * 0.55, H), rnd.uniform(0.6, 1.4)) for _ in range(160)), WHITE, 0.06)
s.name = f'{name}_v2'
out.mkdir(parents=True, exist_ok=True)
svgp, rml = out / f'{s.name}.svg', out / f'{s.name}.rml'
svgp.write_text(s.svg())
if kind == 'private': assert 'design/rive/private' in str(out.resolve()), 'private scenes only go to design/rive/private/'
subprocess.run(['rive', 'svg', str(svgp), f'--out={rml}', f'--artboard={s.name}', f'--size={W}x{H}', '--no-fit', '--no-center', '--force', '--quiet'], check=True)
t = rml.read_text()
ids = {}
for k, l in enumerate(s.layers):
    i = f'{P}:{10 + k}'
    t, c = re.subn(rf'(<Node[^>]*name="{l.name}")>', rf'\1 id="{i}">', t, count=1)
    if c: ids[l.name] = (i, l)
t, c = re.subn(r'<Artboard [^>]*>', f'<Artboard defaultStateMachineId="{P}:80" styleId="{P}:91" x="{int(P) * 1200}" y="0" width="{W}" height="{H}" name="{s.name}" id="{P}:1">\n'
    f'        <LayoutComponentStyle name="Artboard Style" id="{P}:91"/>\n'
    f'        <Shape x="{W // 2}" y="{H // 2}" name="cover" id="{P}:90"><Rectangle originX="0.5" originY="0.5" width="{W}" height="{H}" name="Path"/>'
    f'<Fill name="Fill"><SolidColor colorValue="FF{DEEP[1:].upper()}" name="Color"/></Fill></Shape>', t, count=1)
assert c == 1
t = re.sub(r'\s*<LayoutComponentStyle name="Artboard Style"/>', '', t)
E = '<CubicEaseInterpolator x1="0.16" y1="1" x2="0.3" y2="1"/>'
IO = '<CubicEaseInterpolator x1="0.42" y1="0" x2="0.58" y2="1"/>'
def k2(oid, prop, a, b, f0=0, f1=90, ease=E, pre=None):
    pre_k = f'<KeyFrameDouble value="{a}" frame="0"/>' if pre else ''
    return (f'<KeyedObject objectId="{oid}"><KeyedProperty property="{prop}">{pre_k}'
            f'<KeyFrameDouble value="{a}" frame="{f0}" interpolationType="cubic">{ease}</KeyFrameDouble>'
            f'<KeyFrameDouble value="{b}" frame="{f1}"/></KeyedProperty></KeyedObject>')
ent = [k2(f'{P}:90', 'opacity', 1, 0, 0, 30, IO)]
amb = []
for n, (i, l) in ids.items():
    if n in ('orb',):
        ent.append(k2(i, 'y', 170, 0))
    elif l.depth > 0.01 and not l.twinkle:
        ent.append(k2(i, 'y', round(280 * l.depth ** 1.4), 0))
    if n == 'glow':
        ent.append(k2(i, 'opacity', 0.3, 1, 0, 80, IO))
    if l.twinkle:
        ent.append(k2(i, 'opacity', 0, 1, 30, 80, IO, pre=True))
        amb.append(f'<KeyedObject objectId="{i}"><KeyedProperty property="opacity">'
                   f'<KeyFrameDouble value="1" frame="0" interpolationType="cubic">{IO}</KeyFrameDouble>'
                   f'<KeyFrameDouble value="0.6" frame="{120 + 7 * len(amb) % 40}" interpolationType="cubic">{IO}</KeyFrameDouble>'
                   f'<KeyFrameDouble value="1" frame="240"/></KeyedProperty></KeyedObject>')
    if l.drift and not l.twinkle:
        dx = l.drift[0] or 24
        amb.append(f'<KeyedObject objectId="{i}"><KeyedProperty property="x">'
                   f'<KeyFrameDouble value="0" frame="0" interpolationType="cubic">{IO}</KeyFrameDouble>'
                   f'<KeyFrameDouble value="{dx}" frame="120" interpolationType="cubic">{IO}</KeyFrameDouble>'
                   f'<KeyFrameDouble value="0" frame="240"/></KeyedProperty></KeyedObject>')
sm = (f'<StateMachine name="Splash" id="{P}:80">'
      f'<StateMachineLayer name="Entrance" id="{P}:81"><AnyState x="200" y="-120"/><ExitState x="400" y="-120"/><EntryState><StateTransition stateToId="{P}:82"/></EntryState><AnimationState x="200" animationId="{P}:60" id="{P}:82"/></StateMachineLayer>'
      f'<StateMachineLayer name="Ambient" id="{P}:83"><AnyState x="200" y="-120"/><ExitState x="400" y="-120"/><EntryState><StateTransition stateToId="{P}:84"/></EntryState><AnimationState x="200" y="120" animationId="{P}:61" id="{P}:84"/></StateMachineLayer>'
      '</StateMachine>\n'
      f'<!-- 1.5 s entrance: the cover lifts, the orb rises, the layers settle by depth (parallax). Ends at rest. -->\n'
      f'<LinearAnimation duration="90" name="Entrance" id="{P}:60">{"".join(ent)}</LinearAnimation>\n'
      f'<LinearAnimation loopValue="loop" duration="240" name="Ambient" id="{P}:61">{"".join(amb)}</LinearAnimation>\n')
i = t.rindex('</Artboard>')
t = t[:i] + sm + t[i:]
rml.write_text(t)
print(s.name, len(ids), 'layers', svgp.stat().st_size // 1024, 'KB svg', rml.stat().st_size // 1024, 'KB rml')
