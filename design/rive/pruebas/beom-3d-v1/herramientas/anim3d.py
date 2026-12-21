"""Beom 3D-look test: running in place with the tail on fire (racha 16), soft 3D shading,
warm light from the flame. Writes frames, an MP4 and a GIF."""
import sys, subprocess, re, math, os
import numpy as np, cv2
sys.path.insert(0, '/home/claude/calco')
os.chdir('/home/claude/calco')
from rigsvg3 import build
from states import flame
sys.path.insert(0, '/home/claude/b3d')
import shade3d as S

VB = (-300, -360, 1740, 1900); W, Hh = 870, 950
FEET = (420, 864); NECK = (420, 524)
OUT = '/home/claude/b3d/out'; os.makedirs(f'{OUT}/frames', exist_ok=True)

def render_part(pose, keep):
    p = dict(pose); p['viewbox'] = VB
    svg = build(p, library=False)
    for t in ['Bristle_Body', 'Tail', 'Leg_Back_R', 'Leg_Back_L', 'Wet_Body_Hang', 'Body', 'Run', 'Head_Rig', 'Run_Front', 'Arm_R', 'Arm_L', 'FX', 'Puddle']:
        if t in keep: continue
        i = svg.find(f'<g id="{t}"')
        if i < 0: continue
        j = svg.index('>', i); head = re.sub(r' opacity="[^"]*"', '', svg[i:j])
        svg = svg[:i] + head + ' opacity="0"' + svg[j:]
    svg = svg.replace('<path id="Shadow"', '<path id="Shadow" opacity="0"')
    open('/tmp/p3.svg', 'w').write(svg); subprocess.run(['rsvg-convert', '-w', str(W), '/tmp/p3.svg', '-o', '/tmp/p3.png'])
    return cv2.imread('/tmp/p3.png', cv2.IMREAD_UNCHANGED)

KEYS = [(0, 'A', (1.06, 0.94), 0, 0, 1.0), (40, 'A', (1, 1), 45, 2, 0.95), (75, 'A', (0.96, 1.05), 95, 4, 1.1), (110, 'A', (1, 1), 50, 4, 0.9),
        (150, 'B', (1.06, 0.94), 0, 0, 1.05), (190, 'B', (1, 1), 45, -2, 0.92), (225, 'B', (0.96, 1.05), 95, -4, 1.12), (260, 'B', (1, 1), 50, -4, 0.9), (300, 'A', (1.06, 0.94), 0, 0, 1.0)]
def at(t):
    t = t % 300
    for a, b in zip(KEYS, KEYS[1:]):
        if a[0] <= t <= b[0]:
            u = (t - a[0]) / (b[0] - a[0]); e = u*u*(3 - 2*u)
            lerp = lambda x, y: x + (y - x)*e
            ab = 'A' if t < 150 else 'B'
            return ab, (lerp(a[2][0], b[2][0]), lerp(a[2][1], b[2][1])), lerp(a[3], b[3]), lerp(a[4], b[4]), lerp(a[5], b[5])
    return KEYS[0][1], KEYS[0][2], 0, 0, 1

def affine(sq, lift, rot=0, piv=None):
    sx, sy = sq
    M = np.array([[sx, 0, FEET[0]*(1 - sx)], [0, sy, FEET[1]*(1 - sy) - lift*0.5]], np.float32)
    if rot and piv is not None:
        R = cv2.getRotationMatrix2D(piv, -rot, 1.0)
        M = (np.vstack([M, [0, 0, 1]]) @ np.vstack([R, [0, 0, 1]]))[:2].astype(np.float32)
    return M

def warp(img, M): return cv2.warpAffine(img, M, (W, Hh), flags=cv2.INTER_LINEAR, borderValue=(0, 0, 0, 0))
def over(c, img): a = img[:, :, 3:4] / 255.0; c[:] = c*(1 - a) + img[:, :, :3]*a

BODY = {ab: render_part(dict(run=ab, show=['Bristle']), ['Run']) for ab in 'AB'}
ARM = {ab: render_part(dict(run=ab, show=['Bristle']), ['Run_Front']) for ab in 'AB'}
HB = {ab: S.height(BODY[ab]) for ab in 'AB'}; HA = {ab: S.height(ARM[ab]) for ab in 'AB'}

def background(t, fire, lift):
    yy, xx = np.mgrid[:Hh, :W]
    bg = np.zeros((Hh, W, 3), np.float32)
    top = np.array([66, 30, 16], np.float32); bot = np.array([44, 20, 10], np.float32)
    v = (yy / Hh)[..., None]; bg[:] = top*(1 - v) + bot*v
    # ground glow from the flame
    d = np.sqrt((xx - fire[0])**2 + ((yy - fire[1])*1.4)**2)
    glow = np.clip(1 - d/420, 0, 1)**2 * 0.55
    bg += glow[..., None] * np.array([40, 110, 255], np.float32) * 0.35
    # ground line dashes scrolling left (he runs to the right)
    gy = FEET[1] + 8
    off = (t * 1.6) % 120
    for x in np.arange(-120, W + 120, 120):
        x0 = int(x - off); cv2.line(bg, (x0, gy), (x0 + 50, gy), (120, 80, 60), 3, cv2.LINE_AA)
    # soft contact shadow (smaller when he is up)
    s = 1 - lift/220
    sh = np.zeros((Hh, W), np.float32); cv2.ellipse(sh, FEET, (int(150*s), int(16*s)), 0, 0, 360, 1, -1, cv2.LINE_AA)
    sh = cv2.GaussianBlur(sh, (0, 0), 6)
    bg *= (1 - 0.55*sh[..., None])
    return bg

def frame(t):
    ab, sq, lift, hx, fl = at(t)
    flick = 1 + 0.10*math.sin(2*math.pi*t/117) + 0.04*math.sin(2*math.pi*t/53)
    tw = tuple(a*math.sin(2*math.pi*(t - k*45)/300) for k, a in enumerate((4, 6, 8, 10, 12)))
    pup = ((t*7) % 9 - 4.5, (t*5) % 7 - 3.5)
    tail = render_part(dict(run=ab, tail=tw, flame=flame(0.75*fl*flick)), ['Tail'])
    head = render_part(dict(run=ab, eyes='Scared', mouth='Open', show=['Bristle'], ears=(-22 - hx, 22 + hx), pupil=pup), ['Head_Rig'])
    fx = render_part(dict(run=ab, show=['Speed_Lines', 'Dust'], ids={'Dust_3': 0, 'Dust_1': (1 if ab == 'B' and lift < 20 else 0), 'Dust_2': (1 if ab == 'A' and lift < 20 else 0)}), ['FX'])
    M = affine(sq, lift); Mh = affine(sq, lift, hx, NECK)
    tail_w = warp(tail, M)
    fm = (tail_w[:, :, 2] > 200) & (tail_w[:, :, 1] > 140) & (tail_w[:, :, 3] > 200)
    ys, xs = np.nonzero(fm); fire = (xs.mean(), ys.mean()) if len(xs) else (220, 700)
    canvas = background(t, fire, lift)
    over(canvas, warp(fx, M))
    amt = 0.9 + 0.25*(flick - 1)*5
    over(canvas, S.shade(tail_w, fire=None))
    body_w = warp(BODY[ab], M); hb = warp(HB[ab][..., None].repeat(1, 2), M)[..., 0] if False else cv2.warpAffine(HB[ab], M, (W, Hh))
    head_w = warp(head, Mh)
    ha = head_w[:, :, 3].astype(np.float32)/255; occ = cv2.GaussianBlur(cv2.warpAffine(ha, np.float32([[1, 0, 6], [0, 1, 18]]), (W, Hh)), (0, 0), 9)
    over(canvas, S.shade(body_w, H=hb, fire=fire, fire_amt=amt, occl=occ))
    over(canvas, S.shade(head_w, fire=fire, fire_amt=amt*0.8))
    arm_w = warp(ARM[ab], M); ha2 = cv2.warpAffine(HA[ab], M, (W, Hh))
    over(canvas, S.shade(arm_w, H=ha2, fire=fire, fire_amt=amt))
    return np.clip(canvas, 0, 255).astype(np.uint8)

if __name__ == '__main__':
    fps = 30; n = 18
    for i in range(n):
        img = frame(i*1000/fps)
        crop = img[40:880, 15:855]
        cv2.imwrite(f'{OUT}/frames/f_{i:03d}.png', cv2.resize(crop, (520, 520), interpolation=cv2.INTER_AREA))
        print(i, end=' ', flush=True)
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-stream_loop', '3', '-framerate', str(fps), '-i', f'{OUT}/frames/f_%03d.png', '-c:v', 'libx264', '-preset', 'veryfast', '-pix_fmt', 'yuv420p', '-crf', '18', f'{OUT}/beom3d_corriendo.mp4'])
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', f'{OUT}/frames/f_%03d.png', '-vf', 'scale=400:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=sierra2_4a', '-loop', '0', f'{OUT}/beom3d_corriendo.gif'])
    print('ok')
