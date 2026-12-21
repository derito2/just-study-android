# Timelines, state machine and view model for Beom v3 (idle 03 <-> happy jump 02). Writes RML to splice in.
import math, json, sys
M = json.load(open(sys.argv[1])); B = M['bones']
E = {'io':(0.42,0,0.58,1),'out':(0.16,0.6,0.3,1),'in':(0.55,0,0.8,0.4),'back':(0.34,1.56,0.64,1),'lin':(0,0,1,1)}
def kd(v, f, e='io'):
    if e == 'hold': return f'<KeyFrameDouble value="{v:.5g}" frame="{f}" interpolationType="hold"/>'
    x1,y1,x2,y2 = E[e]
    return f'<KeyFrameDouble value="{v:.5g}" frame="{f}" interpolationType="cubic"><CubicEaseInterpolator x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}"/></KeyFrameDouble>'
def track(oid, props):
    s = f'<KeyedObject objectId="{oid}">'
    for p, keys in props.items(): s += f'<KeyedProperty property="{p}">' + ''.join(kd(*k) for k in keys) + '</KeyedProperty>'
    return s + '</KeyedObject>\n'
# straight cuts between parts show when a part turns far, so big motion goes to the whole body and parts turn a little
AMP = {'Head03': 0.5, 'EarL03': 0.45, 'EarR03': 0.45, 'ArmL03': 0, 'ArmR03': 0, 'Torso03': 0, 'Tail03': 0.5,
       'ArmR02': 0.45, 'ArmL02': 0.4, 'Head02': 0.5, 'EarL02': 0.5, 'EarR02': 0.5, 'LegL02': 0.25, 'FootL02': 0.4, 'LegR02': 0.3}
def rot(name, keys):   # keys: (deg offset from rest, frame, ease)
    b = B[name]; a = AMP.get(name, 1)
    if a == 0: return ''
    return track(b['id'], {'rotation': [(b['rot'] + math.radians(d * a), f, e) for d, f, e in keys]})
H03, H02, SH = M['pose03'][0], M['pose02'][0], M['shadow']
# ---------------- happy: anticipation (03) -> swap -> jump & wave (02) -> swap -> land & spring (03) ----------------
SW1, SW2, END = 13, 70, 118
H = ''
H += track(H03, {'opacity': [(1,0,'hold'),(0,SW1,'hold'),(1,SW2,'hold')],
                 'scaleY': [(1,0,'io'),(0.86,9,'out'),(1.13,SW1,'io'),(1.13,SW2-1,'hold'),(0.82,SW2,'out'),(1.06,SW2+8,'io'),(0.97,SW2+16,'io'),(1.01,SW2+24,'io'),(1,SW2+32,'io')],
                 'scaleX': [(1,0,'io'),(1.08,9,'out'),(0.93,SW1,'io'),(0.93,SW2-1,'hold'),(1.12,SW2,'out'),(0.96,SW2+8,'io'),(1.02,SW2+16,'io'),(1,SW2+26,'io')],
                 'y': [(1780,0,'io'),(1780,9,'in'),(1740,SW1,'hold'),(1780,SW2,'io')]})
H += track(H02, {'opacity': [(0,0,'hold'),(1,SW1,'hold'),(0,SW2,'hold')],
                 'y': [(1240,0,'hold'),(1240,SW1,'out'),(1010,SW1+16,'io'),(985,40,'io'),(1000,54,'in'),(1250,SW2,'hold')],
                 'scaleY': [(1.12,SW1,'out'),(0.96,SW1+9,'io'),(1.02,SW1+17,'io'),(1,SW1+24,'io'),(1,56,'in'),(1.07,SW2-1,'hold')],
                 'scaleX': [(0.92,SW1,'out'),(1.03,SW1+9,'io'),(0.99,SW1+17,'io'),(1,SW1+24,'io'),(1,56,'in'),(0.95,SW2-1,'hold')],
                 'rotation': [(math.radians(4),SW1,'out'),(math.radians(-2),SW1+16,'io'),(math.radians(2),46,'io'),(math.radians(-3),SW2-1,'hold')]})
H += track(SH, {'scaleX': [(1,0,'io'),(1.06,9,'out'),(0.62,SW1+16,'io'),(0.6,52,'in'),(1,SW2,'out'),(1.08,SW2+6,'io'),(1,SW2+18,'io')],
                'scaleY': [(1,0,'io'),(1.06,9,'out'),(0.62,SW1+16,'io'),(0.6,52,'in'),(1,SW2,'out'),(1.08,SW2+6,'io'),(1,SW2+18,'io')],
                'opacity': [(0.7,0,'io'),(0.35,SW1+16,'io'),(0.35,52,'in'),(0.7,SW2,'io')]})
# pose 03: crouch (ears press back, head dips), then the landing with follow-through
H += rot('Head03',  [(0,0,'io'),(3,9,'io'),(-2,SW1,'hold'),(4,SW2,'out'),(-3,SW2+9,'io'),(1.5,SW2+18,'io'),(0,SW2+28,'io')])
H += rot('EarL03',  [(0,0,'io'),(-14,9,'io'),(-14,SW1,'hold'),(12,SW2+2,'out'),(-6,SW2+11,'io'),(3,SW2+20,'io'),(0,SW2+30,'io')])
H += rot('EarR03',  [(0,0,'io'),(14,9,'io'),(14,SW1,'hold'),(-12,SW2+2,'out'),(6,SW2+11,'io'),(-3,SW2+20,'io'),(0,SW2+30,'io')])
H += rot('ArmL03',  [(0,0,'io'),(-4,9,'io'),(0,SW1,'hold'),(5,SW2,'out'),(0,SW2+12,'io')])
H += rot('ArmR03',  [(0,0,'io'),(4,9,'io'),(0,SW1,'hold'),(-5,SW2,'out'),(0,SW2+12,'io')])
H += rot('Torso03', [(0,0,'io'),(0,SW2,'out'),(1.5,SW2+8,'io'),(0,SW2+18,'io')])
# pose 02 in the air: waving paw, pumping fist, kicking legs, head and ears with lag
W = [(0,SW1,'io'),(-12,SW1+8,'io'),(8,SW1+16,'io'),(-12,SW1+24,'io'),(8,SW1+32,'io'),(-8,SW1+40,'io'),(4,SW1+48,'io'),(0,SW2-1,'io')]
H += rot('ArmR02', W)
H += rot('ArmL02', [(-10,SW1,'io'),(12,SW1+10,'io'),(-8,SW1+20,'io'),(10,SW1+30,'io'),(-6,SW1+42,'io'),(0,SW2-1,'io')])
H += rot('Head02', [(-4,SW1,'io'),(5,SW1+12,'io'),(-3,SW1+26,'io'),(4,SW1+40,'io'),(0,SW2-1,'io')])
H += rot('EarL02', [(10,SW1,'io'),(-8,SW1+16,'io'),(6,SW1+30,'io'),(-5,SW1+44,'io'),(0,SW2-1,'io')])
H += rot('EarR02', [(-10,SW1,'io'),(8,SW1+16,'io'),(-6,SW1+30,'io'),(5,SW1+44,'io'),(0,SW2-1,'io')])
H += rot('LegL02', [(-8,SW1,'io'),(10,SW1+12,'io'),(-6,SW1+26,'io'),(8,SW1+40,'io'),(0,SW2-1,'io')])
H += rot('FootL02', [(12,SW1,'io'),(-10,SW1+14,'io'),(8,SW1+28,'io'),(-6,SW1+42,'io'),(0,SW2-1,'io')])
H += rot('LegR02', [(10,SW1,'io'),(-6,SW1+14,'io'),(6,SW1+28,'io'),(-4,SW1+42,'io'),(8,SW2-1,'io')])
ex = B['Exclaim02']['id']
H += track(ex, {'scaleX': [(0,SW1,'hold'),(0,SW1+4,'back'),(1,SW1+14,'io'),(1.08,SW1+30,'io'),(1,SW1+40,'io'),(0.6,SW2-1,'io')],
                'scaleY': [(0,SW1,'hold'),(0,SW1+4,'back'),(1,SW1+14,'io'),(1.08,SW1+30,'io'),(1,SW1+40,'io'),(0.6,SW2-1,'io')],
                'opacity': [(1,SW1,'hold'),(1,54,'io'),(0,SW2-1,'io')]})
# ---------------- idle: breathing, head drift, ear twitches (tail on its own layer) ----------------
I = track(H03, {'opacity': [(1,0,'hold')], 'y': [(1780,0,'hold')],
                'scaleY': [(1,0,'io'),(1.014,60,'io'),(1,120,'io'),(1.014,180,'io'),(1,240,'io')],
                'scaleX': [(1,0,'io'),(0.995,60,'io'),(1,120,'io'),(0.995,180,'io'),(1,240,'io')]})
I += track(H02, {'opacity': [(0,0,'hold')]})
I += rot('Head03', [(0,0,'io'),(1.5,80,'io'),(-1,160,'io'),(0,240,'io')])
I += rot('EarL03', [(0,0,'hold'),(0,58,'out'),(-12,62,'io'),(3,68,'io'),(0,74,'io')])
I += rot('EarR03', [(0,0,'hold'),(0,170,'out'),(12,174,'io'),(-3,180,'io'),(0,186,'io')])
T = rot('Tail03', [(0,0,'io'),(6,40,'io'),(-4,80,'io'),(0,120,'io')])
# hand-drawn expression change, frame by frame: the open eyes squint shut into happy arcs and the smile opens into a laugh
# before the jump (so the face already matches pose 02 when the body swaps), and the reverse after landing
F = M['face']
def face(n, props): return track(F[n], props)
for e in ('Eyel03', 'Eyer03'):
    H += face(e, {'scaleY': [(1,0,'io'),(1,3,'io'),(0.72,6,'io'),(0.38,9,'io'),(0.12,11,'hold'),(0.12,SW2+10,'io'),(0.4,SW2+14,'io'),(0.85,SW2+18,'io'),(1.05,SW2+21,'io'),(1,SW2+24,'io')],
                  'opacity': [(1,0,'hold'),(0,11,'hold'),(1,SW2+12,'hold')]})
    I += face(e, {'opacity': [(1,0,'hold')], 'scaleY': [(1,0,'hold'),(1,120,'in'),(0.1,124,'out'),(1,129,'io')]})
for e in ('HappyEyeL03', 'HappyEyeR03'):
    H += face(e, {'opacity': [(0,0,'hold'),(1,9,'hold'),(0,SW2+13,'hold')],
                  'scaleY': [(0.25,9,'out'),(0.7,11,'out'),(1,13,'hold'),(1,SW2+10,'in'),(0.5,SW2+12,'in'),(0.2,SW2+13,'hold')]})
    I += face(e, {'opacity': [(0,0,'hold')]})
H += face('Mouth03', {'opacity': [(1,0,'hold'),(0,7,'hold'),(1,SW2+16,'hold')]})
I += face('Mouth03', {'opacity': [(1,0,'hold')]})
H += face('HappyMouth03', {'opacity': [(0,0,'hold'),(1,5,'hold'),(0,SW2+16,'hold')],
                           'scaleY': [(0.15,5,'out'),(0.55,8,'out'),(1,11,'hold'),(1,SW2+10,'in'),(0.45,SW2+13,'in'),(0.15,SW2+16,'hold')],
                           'scaleX': [(0.7,5,'out'),(1,11,'hold'),(1,SW2+10,'in'),(0.7,SW2+16,'hold')]})
I += face('HappyMouth03', {'opacity': [(0,0,'hold')]})
# dust clouds at take-off and landing (were drawn per frame in the sprite; here Rive animates them)
def dust(n, x0, side, start, length, spread):
    keys = {'x': [], 'y': [], 'scaleX': [], 'scaleY': [], 'opacity': [(0, 0, 'hold')]}
    for p in (0, 0.25, 0.5, 0.75, 1):
        f = round(start + p * length); s = (0.6 + 0.7 * p) * (1 - 0.55 * p * p)
        keys['x'].append((735 + side * (spread + 170 * p), f, 'lin')); keys['y'].append((1778 - 40 * p, f, 'lin'))
        keys['scaleX'].append((s, f, 'lin')); keys['scaleY'].append((s, f, 'lin'))
        keys['opacity'].append((1 - p * p, f, 'lin'))
    keys['opacity'][1] = (1, start, 'lin')
    return face(n, keys)
H += dust('DustUpL', 435, -1, 12, 14, 300) + dust('DustUpR', 1035, 1, 12, 14, 300)
H += dust('DustDownL', 395, -1, 69, 18, 340) + dust('DustDownR', 1075, 1, 69, 18, 340)
for n in ('DustUpL', 'DustUpR', 'DustDownL', 'DustDownR'): I += face(n, {'opacity': [(0, 0, 'hold')]})
trig = '<TransitionViewModelCondition><TransitionPropertyViewModelComparator><BindablePropertyTrigger><DataBindContext sourcePathIds="0:200-0:210" propertyKey="686"/></BindablePropertyTrigger></TransitionPropertyViewModelComparator><TransitionValueTriggerComparator/></TransitionViewModelCondition>'
SM = ('<StateMachine name="Beom" id="0:100">\n'
 '<StateMachineLayer name="Tail" id="0:101"><AnyState x="0" y="-160"/><ExitState x="600" y="-160"/><EntryState x="0" y="0"><StateTransition stateToId="0:111"/></EntryState>'
 '<AnimationState x="200" y="0" animationId="0:122" id="0:111"/></StateMachineLayer>\n'
 '<StateMachineLayer name="Body" id="0:103"><AnyState x="0" y="-160"/><ExitState x="600" y="-160"/><EntryState x="0" y="0"><StateTransition stateToId="0:113"/></EntryState>'
 f'<AnimationState x="200" y="0" animationId="0:120" id="0:113"><StateTransition stateToId="0:114" duration="80">{trig}</StateTransition></AnimationState>'
 '<AnimationState x="400" y="0" animationId="0:121" reset="true" id="0:114"><StateTransition stateToId="0:113" duration="120" enableExitTime="true" exitTimeIsPercetange="true" exitTime="100"/></AnimationState>'
 '</StateMachineLayer>\n</StateMachine>\n')
A = (f'<LinearAnimation loopValue="loop" fps="60" duration="240" name="idle" id="0:120">\n{I}</LinearAnimation>\n'
     f'<LinearAnimation loopValue="oneShot" fps="60" duration="{END}" name="happy" id="0:121">\n{H}</LinearAnimation>\n'
     f'<LinearAnimation loopValue="loop" fps="60" duration="120" name="tailSway" id="0:122">\n{T}</LinearAnimation>\n')
VM = ('<ViewModel defaultInstanceId="0:201" name="Beom" id="0:200"><ViewModelPropertyTrigger name="happy" id="0:210"/>'
      '<ViewModelInstance exports="true" name="Default" id="0:201"><ViewModelInstanceTrigger viewModelPropertyId="0:210"/></ViewModelInstance></ViewModel>\n')
open(sys.argv[2], 'w').write(SM + A); open(sys.argv[3], 'w').write(VM)
