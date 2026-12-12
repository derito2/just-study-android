"""Final Beom 3D animation previews. Same bones, meshes and maths Rive uses (linear blend skinning).
Fluidity rules from the owner's references: rubber-hose arms (shoulder leads, elbow +50 ms, paw +100 ms),
squash & stretch on every contact, head/ears/tail follow-through with per-segment delay, steady rhythm."""
import math, sys
import numpy as np
sys.path.insert(0, '/home/claude/b3d2')
import prev3d as P
B = P.B

FEET = (540, 1368)
def ease(u): u = min(max(u, 0.0), 1.0); return u*u*(3 - 2*u)
def keys(t, K):
    """piecewise EaseInOut between (time, value) keys; value may be a tuple"""
    if t <= K[0][0]: return K[0][1]
    for (t0, a), (t1, b) in zip(K, K[1:]):
        if t <= t1:
            e = ease((t - t0)/(t1 - t0))
            return tuple(x + (y - x)*e for x, y in zip(a, b)) if isinstance(a, tuple) else a + (b - a)*e
    return K[-1][1]
def spring(t, t0, amp, f=2.6, damp=5.5):
    if t < t0: return 0.0
    s = (t - t0)/1000; return amp*math.exp(-damp*s)*math.cos(2*math.pi*f*s)
def wave(t, period, amp, phase=0.0): return amp*math.sin(2*math.pi*t/period - phase)
def root(sx=1.0, sy=1.0, lift=0.0, rot=0.0):
    return B.T(FEET[0], FEET[1] - lift) @ B.R(rot) @ B.S(sx, sy) @ B.T(-FEET[0], -FEET[1])

def arm_chain(p, side, S, t, bend=0.12):
    """rubber-hose arm: S(t) is the shoulder angle (deg, outward positive for L, negative for R).
    Elbow and paw drag behind the shoulder, so fast swings curve the arm like a noodle."""
    s0 = S(t); s1 = S(t - 50); s2 = S(t - 100)
    el = max(-80, min(80, 0.6*(s1 - s0) + bend*s0))
    pw = max(-60, min(60, 0.55*(s2 - s1) + 0.6*bend*s0))
    p[f'arm{side}'] = (s0, 1, 1); p[f'arm{side}Fore'] = (el, 1, 1); p[f'arm{side}Paw'] = (pw, 1, 1)
    return abs(s0) > 60                   # palm shows once the arm passes 60 degrees

def tail_wave(p, t, amp=1.0, period=1800, curl=0.0, drag=None):
    for k in range(7):
        a = amp*(2 + k)*(0.7*math.sin(2*math.pi*(t - 40*k)/period) + 0.5*math.sin(2*math.pi*(t - 40*k)/4800))
        if drag: a += drag(t - 35*k)*(1 + 0.25*k)
        p[f'tail{k+1}'] = (max(-12, min(12, a + curl)), 1, 1)

def ears(p, t, base=(0, 0), drag=None, wig=1.0):
    for side, sg, per in (('L', 1, 3700), ('R', -1, 4100)):
        b = base[0] if side == 'L' else base[1]
        d1 = drag(t) if drag else 0.0; d2 = drag(t - 60) if drag else 0.0
        p[f'ear{side}1'] = (sg*wig*wave(t, per, 3) + 0.4*b + d1*0.5, 1, 1)
        p[f'ear{side}2'] = (max(-25, min(25, sg*wig*wave(t, per, 6, 0.8) + 0.6*b + d2)), 1, 1)

def breath(p, t, period=2400, k=1.0):
    br = 0.5 - 0.5*math.cos(2*math.pi*t/period)
    p['chest'] = (p.get('chest', (0, 1, 1))[0], 1 + 0.015*br*k, 1 + 0.035*br*k)
    p['spine1'] = (p.get('spine1', (0, 1, 1))[0], 1, 1 + 0.02*br*k)
    return br

# ---------------------------------------------------------------- A0 Idle (4800 ms loop)
def idle(t, blink=True):
    p = {}
    p['spine1'] = (wave(t, 4800, 1.4), 1, 1); p['chest'] = (wave(t, 4800, 1.0, 0.6), 1, 1)
    br = breath(p, t)
    p['neck'] = (wave(t, 4800, 1.0, 1.0), 1, 1)
    p['head'] = (keys(t % 4800, [(0, 0), (900, 2.0), (1500, 2.0), (2600, -1.5), (4800, 0)]), 1, 1)
    p['headTop'] = (wave(t, 4800, 1.4, 2.0), 1 + 0.02*br, 1 - 0.01*br)
    tw = math.sin(math.pi*((t % 4800) - 3100)/320) if 3100 <= t % 4800 <= 3420 else 0
    ears(p, t); p['earL2'] = (p['earL2'][0] - 14*tw, 1, 1)
    tail_wave(p, t, period=1600)
    sway = lambda u: 2.0*math.sin(2*math.pi*u/2400)
    arm_chain(p, 'L', lambda u: 1.5 + sway(u), t); arm_chain(p, 'R', lambda u: -1.5 - sway(u - 200), t)
    eyes = 'Shut' if blink and (1700 <= t % 4800 <= 1820 or 4200 <= t % 4800 <= 4300 or 4400 <= t % 4800 <= 4500) else 'Open'
    return dict(pose=p, root=root(1 + 0.004*br, 1 - 0.002*br), eyes=eyes, mouth='Smile')

# ---------------------------------------------------------------- A2/A3 Correct + CorrectTail (2800 ms)
def correct(t):
    LIFT = [(0, 0), (180, -6), (300, 40), (460, 118), (620, 20), (680, 0), (2800, 0)]
    SQ = [(0, (1, 1)), (180, (1.08, 0.90)), (260, (0.90, 1.12)), (460, (0.98, 1.02)), (620, (0.97, 1.04)),
          (680, (1.20, 0.80)), (760, (0.95, 1.05)), (860, (1.02, 0.98)), (960, (1, 1)), (2800, (1, 1))]
    lift = keys(t, LIFT); sx, sy = keys(t, SQ)
    vel = lambda u: (keys(u, LIFT) - keys(u - 40, LIFT))            # vertical speed (px / 40 ms)
    p = {}
    happy = max(0, min(1, (t - 960)/300))
    sway = happy*wave(t - 960, 1200, 2.5)
    p['spine1'] = (sway, 1, 1); p['chest'] = (-0.5*sway, 1, 1)
    p['neck'] = (keys(t, [(0, 0), (180, 3), (300, -2), (700, 2), (900, 0)]), 1, 1)
    p['head'] = (keys(t, [(0, 0), (180, 2), (300, -3), (680, 0), (760, 3), (900, 0)]) - happy*wave(t - 1060, 1200, 3.0), 1, 1)
    land = spring(t, 680, 0.06, f=3.2, damp=6)
    p['headTop'] = (0, 1 + land, 1 - land)
    breath(p, t)
    shoulder = lambda u: keys(u, [(0, 6), (180, -6), (330, 150), (600, 150), (780, 32), (900, 15), (2800, 15)]) + spring(u, 900, 5, f=3)
    palmL = arm_chain(p, 'L', shoulder, t); palmR = arm_chain(p, 'R', lambda u: -shoulder(u - 20), t)
    tail_wave(p, t, amp=1 + 0.4*happy, period=1200 if happy else 1600, drag=lambda u: -0.45*vel(u))
    ears(p, t, base=(keys(t, [(0, 0), (180, -10), (330, 10), (680, -12), (900, 0)]),) * 2, drag=lambda u: -0.5*vel(u), wig=1 + happy)
    face = ('Open', 'Smile') if t < 180 else ('Happy', 'Open') if t < 1400 else ('Happy', 'Smile')
    return dict(pose=p, root=root(sx, sy, lift), eyes=face[0], mouth=face[1], palms=(palmR, palmL), lift=lift)

# ---------------------------------------------------------------- A4 Wrong (2600 ms): startle, deflate, wobble, point
def wrong(t):
    lift = keys(t, [(0, 0), (90, 22), (200, 0), (2600, 0)])
    sx, sy = keys(t, [(0, (1, 1)), (90, (0.95, 1.07)), (200, (1.05, 0.94)), (320, (1, 1)), (700, (1.04, 0.95)), (1500, (1.03, 0.96)), (1800, (1, 1)), (2600, (1, 1))])
    p = {}
    droop = keys(t, [(0, 0), (200, 0), (700, 1), (1500, 1), (1900, 0.35), (2600, 0.35)])
    wob = spring(t, 760, 3.5, f=1.6, damp=2.2)
    p['spine1'] = (-2*droop + 0.5*wob, 1, 1); p['chest'] = (-2*droop, 1, 1)
    p['neck'] = (3*droop, 1, 1); p['head'] = (8*droop + wob, 1, 1)
    p['headTop'] = (-2*droop, 1, 1)
    breath(p, t, period=3000)
    tail_wave(p, t, amp=0.5, curl=-6*droop, drag=lambda u: -0.4*(keys(u, [(0, 0), (90, 22), (200, 0)]) - keys(u - 40, [(0, 0), (90, 22), (200, 0)])))
    eb = keys(t, [(0, 0), (90, 14), (200, 14), (700, -30), (1500, -30), (1900, -10), (2600, -10)])
    ears(p, t, base=(eb, eb), drag=lambda u: spring(u, 700, -8, f=2, damp=4), wig=0.5)
    point = keys(t, [(0, 0), (1700, 0), (1960, 1), (2600, 1)])
    arm_chain(p, 'L', lambda u: 2 + 4*keys(u, [(0, 0), (90, 1), (200, 0)]), t)
    palmR = arm_chain(p, 'R', lambda u: -2 - 4*keys(u, [(0, 0), (90, 1), (200, 0)]) - 118*keys(u, [(0, 0), (1700, 0), (1960, 1), (2600, 1)]) + wave(u, 1600, 4)*point, t)
    face = ('Wide', 'O') if t < 450 else ('Squeeze', 'Wobble') if t < 1000 else ('Sleepy', 'Wobble') if t < 1700 else ('Open', 'Smile')
    return dict(pose=p, root=root(sx, sy, lift), eyes=face[0], mouth=face[1], palms=(palmR, False), lift=lift)

# ---------------------------------------------------------------- EndWin victory dance (2400 ms loop, beat 300 ms)
def dance(t):
    beat = 300; u = (t % (2*beat))/(2*beat); side = math.sin(2*math.pi*u)
    bounce = abs(math.sin(math.pi*t/beat))
    p = {}
    p['spine1'] = (5.5*side, 1, 1); p['chest'] = (-3.0*math.sin(2*math.pi*u - 0.5), 1, 1)
    p['neck'] = (-3.0*math.sin(2*math.pi*u - 0.9), 1, 1); p['head'] = (-7.0*math.sin(2*math.pi*u - 1.2), 1, 1)
    p['headTop'] = (-3.5*math.sin(2*math.pi*u - 1.9), 1 + 0.04*(1 - bounce), 1 - 0.03*(1 - bounce))
    for s_ in 'LR':
        p[f'ear{s_}1'] = (-6*math.sin(2*math.pi*u - 1.6), 1, 1); p[f'ear{s_}2'] = (-12*math.sin(2*math.pi*u - 2.2), 1, 1)
    for k in range(7): p[f'tail{k+1}'] = (min(12, (3 + 1.6*k))*math.sin(2*math.pi*u - 0.35*k), 1, 1)
    # bird-like arm pumps: each arm swings up on its own beat, noodle drag on the way down
    def pump(v, ph): return 18 + 92*max(0.0, math.sin(2*math.pi*(v % 1200)/1200 - ph))**1.5
    palmL = arm_chain(p, 'L', lambda v: pump(v, 0.0), t, bend=0.18)
    palmR = arm_chain(p, 'R', lambda v: -pump(v, math.pi), t, bend=0.18)
    lift = 34*bounce
    mouth = 'Open' if (t // 600) % 2 == 0 else 'Smile'
    return dict(pose=p, root=root(1 + 0.06*(1 - bounce), 1 - 0.07*(1 - bounce) + 0.04*bounce, lift), eyes='Happy', mouth=mouth, palms=(palmR, palmL), lift=lift)

# ---------------------------------------------------------------- A12 Think (2400 ms): paw under the chin, three taps
def think(t):
    p = {}
    br = breath(p, t)
    p['head'] = (keys(t, [(0, 0), (300, -4), (2400, -4)]) + 0.8*math.sin(2*math.pi*t/2400), 1, 1)
    p['neck'] = (keys(t, [(0, 0), (300, -1.5), (2400, -1.5)]), 1, 1)
    p['spine1'] = (wave(t, 4800, 1.0), 1, 1)
    tap = sum(max(0.0, math.sin(math.pi*(t - t0)/220)) if t0 <= t <= t0 + 220 else 0 for t0 in (800, 1200, 1600))
    sh = lambda u: -keys(u, [(0, 2), (340, 96), (2400, 96)])          # paw up beside the cheek (the chibi arm cannot reach the chin)
    arm_chain(p, 'R', sh, t, bend=0.0)
    p['armRFore'] = (p['armRFore'][0] - keys(t, [(0, 0), (400, 38), (2400, 38)]) - 5*tap, 1, 1)
    p['armRPaw'] = (p['armRPaw'][0] - keys(t, [(0, 0), (440, 14), (2400, 14)]) - 14*tap, 1, 1)
    arm_chain(p, 'L', lambda u: 1.5, t)
    tail_wave(p, t, amp=0.7)
    ears(p, t, base=(-4, 6))
    return dict(pose=p, root=root(), eyes='LookUp' if t > 200 else 'Open', mouth='Flat' if t > 200 else 'Smile', palms=(t > 200, False))

# ---------------------------------------------------------------- A9 Sleep (3400 ms loop)
def sleep(t):
    p = {}
    br = 0.5 - 0.5*math.cos(2*math.pi*t/3400)
    p['spine1'] = (0, 1, 1 + 0.03*br); p['chest'] = (0, 1 + 0.02*br, 1 + 0.05*br)
    p['neck'] = (4 + 1.2*br, 1, 0.97); p['head'] = (6 + 1.5*math.sin(2*math.pi*t/3400 - 0.6), 1, 1)
    p['headTop'] = (0, 1 + 0.015*br, 1 - 0.01*br)
    for k in range(7): p[f'tail{k+1}'] = (-8 + (1 + 0.3*k)*math.sin(2*math.pi*(t - 80*k)/3400), 1, 1)
    ears(p, t, base=(10, -10), wig=0.35)
    arm_chain(p, 'L', lambda u: 1, t); arm_chain(p, 'R', lambda u: -1, t)
    return dict(pose=p, root=root(1 + 0.008*br, 1 - 0.004*br), eyes='Shut', mouth='Smile')

ANIMS = {'reposo': (idle, 4800), 'acierto': (correct, 2800), 'fallo': (wrong, 2600), 'baile_victoria': (dance, 2400),
         'pensar': (think, 2400), 'dormir': (sleep, 3400)}

def render(name, fps=25):
    fn, dur = ANIMS[name]
    def fr(t):
        d = fn(t); return P.frame(d['pose'], root=d.get('root', np.eye(3)), eyes=d['eyes'], mouth=d['mouth'], palms=d.get('palms', (False, False)), lift=d.get('lift', 0))
    P.save_anim(name, fr, int(dur*fps/1000), fps=fps, crop=(0, 1800, 100, 1440))

if __name__ == '__main__':
    import time
    names = sys.argv[1:] or list(ANIMS)
    for n in names:
        t0 = time.time(); render(n); print(n, round(time.time() - t0, 1), 's', flush=True)
