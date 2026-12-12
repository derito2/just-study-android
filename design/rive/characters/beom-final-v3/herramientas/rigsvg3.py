"""Official Beom rig v3 = v2 rig + special states (wet, soot, bristle, effects), the Run16 body and eyes Scared/Dazed."""
import json
from exprsheet import eyes_svg, EXTRA
from expr import MOUTHS
from face import ellipse_path
from rig import SPLIT
G = json.load(open('rig_groups.json'))
TG = json.load(open('tail_groups.json'))
SP = json.load(open('special_groups.json'))
RUN = json.load(open('run/run_groups.json'))
EYE_KEYS = ['Open', 'Happy', 'Shut', 'Wide', 'Squeeze', 'Sleepy', 'Angry', 'Focus', 'LookUp', 'Confused', 'Worried', 'Wink', 'Scared', 'Dazed']
MOUTH_KEYS = ['Smile', 'Open', 'O', 'Wobble', 'Flat', 'Small', 'Pout', 'Smirk']
EXTRA_KEYS = {'blush': 'Blush', 'sweat': 'Sweat', 'question': 'Question', 'exclaim': 'Exclaim', 'zzz': 'Zzz', 'sparkles': 'Sparkles', 'thought': 'Thought', 'anger': 'Anger'}
PIV = {'Head_Rig': (540, 790), 'Ear_L': (297, 280), 'Ear_R': (783, 280), 'Eye_L': (378, 503), 'Eye_R': (699, 503), 'Mouth': (540, 645), 'Feet': (540, 1368)}
for s in ('L', 'R'):
    PIV[f'Arm_{s}'] = SPLIT[s]['shoulder']; PIV[f'Fore_{s}'] = SPLIT[s]['elbow']; PIV[f'Paw_{s}'] = SPLIT[s]['wrist']
for k, v in TG['joints'].items(): PIV[k] = tuple(v)
PIV['Tail_Tip'] = (950, 975)
# Run16 placement (svg px, rig frame). The run drawings already sit at their final place.
RUN_POSE = dict(head_dy=-101, head_rot={'A': -14, 'B': 14}, tail_root=(500, 1139), tail_rot=-30, tail_mirror=True, tail_bones=(0, 0, 25, 30, 20))

def g(id, body, t='', op=None):
    return f'<g id="{id}"' + (f' opacity="{op:g}"' if op is not None else '') + (f' transform="{t}"' if t else '') + f'>\n{body}\n</g>'
def rot(a, p): return f'rotate({a:g},{p[0]:g},{p[1]:g})' if a else ''
def vis(gsvg, on):
    """overlay group from special_groups with opacity 0 unless shown"""
    if on: return gsvg
    i = gsvg.index('>'); return gsvg[:i] + ' opacity="0"' + gsvg[i:]

def flame_upright(p, tail_a, run):
    """preview of tailFlame at the tip, counter-rotated so the fire always points up (in Rive: keep its world rotation at 0)"""
    fl = p.get('flame', '')
    if not fl: return ''
    A = sum(tail_a)
    c = (RUN_POSE['tail_rot'] - A) if run else -A
    return f'<g id="tailFlame" transform="rotate({c:g},{PIV["Tail_Tip"][0]},{PIV["Tail_Tip"][1]})">' + fl + '</g>'

def build(pose=None, library=True):
    p = pose or {}
    show = set(p.get('show', []))
    run = p.get('run')            # None | 'A' | 'B'
    tail_a = list(p.get('tail', [0]*5))
    if run: tail_a = [a + b for a, b in zip(tail_a, RUN_POSE['tail_bones'])]
    t = ''; close = ''
    for i, nm in enumerate(['Tail_1', 'Tail_2', 'Tail_3', 'Tail_4', 'Tail_5']):
        t += f'<g id="{nm}_bone"' + (f' transform="{rot(tail_a[i], PIV[nm])}"' if tail_a[i] else '') + f'>\n{TG["groups"][nm]}\n'
        if nm == 'Tail_4': t += vis(SP['Soot_Tail'], 'Soot_Tail' in show) + '\n'
        if nm == 'Tail_5':
            tip = '\n'.join([vis(SP['Steam'], 'Steam' in show), vis(SP['Smoke_Tail'], 'Smoke_Tail' in show), vis(SP['Spark'], 'Spark' in show),
                             flame_upright(p, tail_a, run)])
            t += g('Tail_Tip', tip) + '\n'
        close += '</g>\n'
    ttr = ''
    if run:
        jx, jy = PIV['Tail_1']; rx, ry = RUN_POSE['tail_root']
        ttr = f'translate({rx},{ry}) rotate({RUN_POSE["tail_rot"]}) scale(-1,1) translate({-jx},{-jy})'
    tail = g('Tail', t + close, ttr)

    def arm(s):
        a = p.get(f'arm_{s}', (0, 0, 0)); pads = p.get(f'pads_{s}', False)
        paw = g(f'Paw_{s}_top', G[f'Paw_{s}'], op=0 if pads else None)
        padg = g(f'Paw_{s}_pads', G[f'PawPads_{s}'], op=None if pads else 0)
        soot = vis(SP[f'Soot_Paw_{s}'], 'Soot' in show)
        wrist = g(f'Paw_{s}', paw + '\n' + padg + '\n' + soot, rot(a[2], PIV[f'Paw_{s}']))
        elbow = g(f'Fore_{s}', g(f'Fore_{s}_art', G[f'Fore_{s}']) + '\n' + wrist, rot(a[1], PIV[f'Fore_{s}']))
        return g(f'Arm_{s}', g(f'Upper_{s}', G[f'Upper_{s}']) + '\n' + elbow, rot(a[0], PIV[f'Arm_{s}']), op=0 if run else None)

    ek = p.get('eyes', 'Open'); mk = p.get('mouth', 'Smile'); ex = set(p.get('extras', []))
    look = p.get('look', (0, 0)); spin = p.get('spin', 0); pupil = p.get('pupil', (0, 0))
    def eyes_one(k):
        s = eyes_svg(k)
        if k == 'Dazed' and spin:
            for n in ('Eye_L', 'Eye_R'):
                c = PIV[n]; sg = 1 if n == 'Eye_L' else -1
                s = s.replace(f'<g id="{n}_Dazed_spin">', f'<g id="{n}_Dazed_spin" transform="rotate({sg*spin:g},{c[0]},{c[1]})">')
        if k == 'Scared' and pupil != (0, 0):
            for n in ('Eye_L', 'Eye_R'):
                s = s.replace(f'<g id="{n}_Scared_pupil">', f'<g id="{n}_Scared_pupil" transform="translate({pupil[0]},{pupil[1]})">')
        return s
    eyes = '\n'.join(f'<g id="Eyes_{k}"' + ('' if k == ek else ' opacity="0"') + (f' transform="translate({look[0]},{look[1]})"' if k == ek and look != (0, 0) else '') + f'>\n{eyes_one(k)}\n</g>'
                     for k in (EYE_KEYS if library else [ek]))
    mouths = '\n'.join(f'<g id="Mouth_{k}"' + ('' if k == mk else ' opacity="0"') + '>\n' + '\n'.join(MOUTHS[k]) + '\n</g>' for k in (MOUTH_KEYS if library else [mk]))
    extras = '\n'.join(f'<g id="{v}"' + ('' if k in ex else ' opacity="0"') + '>\n' + '\n'.join(EXTRA[k]()) + '\n</g>' for k, v in EXTRA_KEYS.items() if library or k in ex)
    extras += '\n' + vis(SP['Smoke_Head'], 'Smoke_Head' in show) + '\n' + vis(SP['Splash'], 'Splash' in show)
    face = g('Face', g('Eyes', eyes) + '\n' + g('Nose', G['Nose']) + '\n' + g('Mouths', mouths))
    ea = p.get('ears', (0, 0))
    hd = list(p.get('head', (0, 0, 0)))
    if run: hd[0] += RUN_POSE['head_rot'][run]; hd[2] += RUN_POSE['head_dy']
    soot_on = 'Soot' in show; wet_on = 'Wet' in show; br_on = 'Bristle' in show
    head = g('Head_Rig', '\n'.join([
        vis(SP['Bristle_Head'], br_on), vis(SP['Wet_Head_Hang'], wet_on),
        g('Ear_R', G['Ear_R'] + '\n' + vis(SP['Soot_Ear_R'], soot_on), rot(ea[1], PIV['Ear_R'])),
        g('Ear_L', G['Ear_L'] + '\n' + vis(SP['Soot_Ear_L'], soot_on), rot(ea[0], PIV['Ear_L'])),
        g('Head', G['Head']),
        vis(SP['Soot_Head'], soot_on), vis(SP['Singed'], soot_on), vis(SP['Wet_Head'], wet_on),
        face, g('Extras', extras)]),
        (f'translate({hd[1]:g},{hd[2]:g}) ' if (hd[1] or hd[2]) else '') + rot(hd[0], PIV['Head_Rig']))
    sh = dict(c=(546, 1368), r=(462, 34), rot=0, mirror=False)
    sx, sy = p.get('squash', (1, 1)); y = p.get('y', 0)
    fx, fy = PIV['Feet']
    rt = ''
    if y: rt += f'translate(0,{-y}) '
    if (sx, sy) != (1, 1): rt += f'translate({fx},{fy}) scale({sx},{sy}) translate({-fx},{-fy})'
    hide = 0 if run else None
    runb = g('Run', g('Run_A', RUN['Run_A'][RUN['Run_A'].index('>')+1:-4], op=None if run == 'A' else 0) + '\n'
             + g('Run_B', RUN['Run_B'][RUN['Run_B'].index('>')+1:-4], op=None if run == 'B' else 0), op=None if run else 0)
    def inner(k): return RUN[k][RUN[k].index('>')+1:-4]
    runf = g('Run_Front', g('Run_A_arm', inner('Run_A_arm'), op=None if run == 'A' else 0) + '\n'
             + g('Run_B_arm', inner('Run_B_arm'), op=None if run == 'B' else 0), op=None if run else 0)
    body = '\n'.join([vis(SP['Bristle_Body'], br_on and not run), tail,
                      g('Leg_Back_R', G['Leg_Back_R'] + '\n' + vis(SP['Soot_Leg_R'], soot_on), op=hide),
                      g('Leg_Back_L', G['Leg_Back_L'] + '\n' + vis(SP['Soot_Leg_L'], soot_on), op=hide),
                      vis(SP['Wet_Body_Hang'], wet_on and not run),
                      g('Body', G['Body'] + '\n' + vis(SP['Soot_Body'], soot_on) + '\n' + vis(SP['Wet_Body'], wet_on), op=hide),
                      runb, head, runf, arm('R'), arm('L')])
    fx_layer = g('FX', '\n'.join(vis(SP[k], k in show) for k in ('Dust', 'Soot_Puff', 'Soot_Flecks', 'Speed_Lines')))
    vb = p.get('viewbox', (0, 0, 1140, 1460))
    out = (f'<?xml version="1.0" encoding="UTF-8"?>\n<svg xmlns="http://www.w3.org/2000/svg" width="{vb[2]}" height="{vb[3]}" viewBox="{vb[0]} {vb[1]} {vb[2]} {vb[3]}">\n'
            + g('Beom', f'<path id="Shadow" d="{ellipse_path(sh)}" fill="#0B1434"/>\n' + vis(SP['Puddle'], 'Puddle' in show) + '\n'
                + g('Character', body, rt.strip()) + '\n' + fx_layer) + '\n</svg>\n')
    # preview helpers: per-id opacity / extra transform (Rive does this with keys)
    for k, v in p.get('ids', {}).items():
        op, tr = (v, None) if not isinstance(v, tuple) else v
        tag = f'<g id="{k}"'
        i = out.find(tag)
        if i < 0: continue
        j = out.index('>', i)
        head_ = out[i:j]
        import re as _re
        head_ = _re.sub(r' opacity="[^"]*"', '', head_)
        if op is not None and op != 1: head_ += f' opacity="{op:g}"'
        if tr: head_ = head_.replace(f'<g id="{k}"', f'<g id="{k}" transform="{tr}"') if 'transform=' not in head_ else head_
        out = out[:i] + head_ + out[j:]
    return out
