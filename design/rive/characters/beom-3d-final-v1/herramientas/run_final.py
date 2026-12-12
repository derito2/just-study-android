"""Racha 16 final preview: Beom runs in place with the tail on fire, using the final 3D kit textures
(Run_A/B body + arm, Head, Ears, Eyes_Scared, Mouth_Open). Head and ears lag the body (follow-through)."""
import sys, os, math, subprocess
import numpy as np, cv2
sys.path.insert(0, '/home/claude/b3d'); sys.path.insert(0, '/home/claude/b3d2')
import anim3d as R                       # tail + flame + fx renderer and the 300 ms contact keys
import prev3d as P
OUT = '/home/claude/b3d2/anim'; FR = f'{OUT}/_f_racha16'; os.makedirs(FR, exist_ok=True)
W, Hh = R.W, R.Hh

def to_run_frame(name):
    """kit texture (rig + 200/250 margin, 1x) -> anim3d frame (rig + 300/360, 0.5x)"""
    img = cv2.resize(P.full(name), (770, 925), interpolation=cv2.INTER_AREA)
    c = np.zeros((Hh, W, 4), np.uint8); c[55:55 + 925, 50:50 + 770] = img[:Hh - 55, :W - 50]
    return c
BODY = {ab: to_run_frame(f'Run_{ab}') for ab in 'AB'}
ARM = {ab: to_run_frame(f'Run_{ab}_arm') for ab in 'AB'}
HEAD = to_run_frame('Head'); FACE = to_run_frame('Eyes_Scared'); MOUTH = to_run_frame('Mouth_Open'); NOSE = to_run_frame('Nose')
EARS = {'L': to_run_frame('Ear_L'), 'R': to_run_frame('Ear_R')}
def rp(x, y): return ((x + 300)*0.5, (y + 360)*0.5)
EAR_PIV = {'L': rp(297, 280), 'R': rp(783, 280)}
# the run drawings put the head lower than the sitting pose: measured offset of Run head vs sitting head
import json
HM = {ab: np.linalg.inv(np.vstack([np.array(m), [0, 0, 1]])) for ab, m in json.load(open('/home/claude/b3d2/run_head_M.json')).items()}  # sitting head -> run head (rot +-14 deg, IoU 0.999)
def m3(M): return np.vstack([M, [0, 0, 1]])

def warm(img, fire, amt):
    """firelight on a baked sprite: warm additive glow on the side facing the flame"""
    if img[:, :, 3].max() == 0: return img
    yy, xx = np.mgrid[:Hh, :W].astype(np.float32)
    d = np.sqrt((xx - fire[0])**2 + ((yy - fire[1])*1.2)**2)
    g = np.clip(1 - d/400, 0, 1)**2 * amt
    out = img.astype(np.float32)
    out[:, :, :3] += (g[..., None]*np.array([40, 130, 255], np.float32)*0.42)    # BGR orange
    out[:, :, :3] *= (1 - 0.10*g[..., None]) + 0.10*g[..., None]
    return np.clip(out, 0, 255).astype(np.uint8)

def lift_at(t): return R.at(t)[2]
def frame(t):
    ab, sq, lift, hx, fl = R.at(t)
    hl = lift_at(t - 35)*1.08                                    # head follows the body 35 ms late
    vel = lift_at(t) - lift_at(t - 33)
    flick = 1 + 0.10*math.sin(2*math.pi*t/117) + 0.04*math.sin(2*math.pi*t/53)
    tw = tuple(a*math.sin(2*math.pi*(t - k*45)/300) for k, a in enumerate((4, 6, 8, 10, 12)))
    tail = R.render_part(dict(run=ab, tail=tw, flame=R.flame(0.75*fl*flick)), ['Tail'])
    fx = R.render_part(dict(run=ab, show=['Speed_Lines', 'Dust'], ids={'Dust_3': 0, 'Dust_1': (1 if ab == 'B' and lift < 20 else 0), 'Dust_2': (1 if ab == 'A' and lift < 20 else 0)}), ['FX'])
    M = R.affine(sq, lift); Mh = R.affine((1 + (sq[0] - 1)*0.6, 1 + (sq[1] - 1)*0.6), hl, hx + 0.05*vel, R.NECK)
    tail_w = R.warp(tail, M)
    fm = (tail_w[:, :, 2] > 200) & (tail_w[:, :, 1] > 140) & (tail_w[:, :, 3] > 200)
    ys, xs = np.nonzero(fm); fire = (xs.mean(), ys.mean()) if len(xs) else (220, 700)
    canvas = R.background(t, fire, lift)
    R.over(canvas, R.warp(fx, M))
    R.over(canvas, R.S.shade(tail_w, fire=None))
    amt = 0.9 + 0.25*(flick - 1)*5
    R.over(canvas, warm(R.warp(BODY[ab], M), fire, amt))
    for s, sg in (('R', 1), ('L', -1)):                           # ears pinned back, trailing the bounce
        ang = sg*(22 + hx) + sg*0.18*vel
        Er = cv2.getRotationMatrix2D(EAR_PIV[s], -ang, 1.0)
        Me = (m3(Mh) @ HM[ab] @ m3(Er))[:2].astype(np.float32)
        R.over(canvas, warm(R.warp(EARS[s], Me), fire, amt*0.8))
    jit = np.float32([[1, 0, 1.2*math.sin(t*0.9)], [0, 1, 0.8*math.cos(t*1.3)]])
    Mhh = (m3(Mh) @ HM[ab])[:2].astype(np.float32)
    Mf = (m3(Mh) @ HM[ab] @ m3(jit))[:2].astype(np.float32)
    R.over(canvas, warm(R.warp(HEAD, Mhh), fire, amt*0.8))
    for img in (FACE, NOSE, MOUTH): R.over(canvas, R.warp(img, Mf if img is FACE else Mhh))
    R.over(canvas, warm(R.warp(ARM[ab], M), fire, amt))
    return np.clip(canvas, 0, 255).astype(np.uint8)

if __name__ == '__main__':
    fps = 30; n = 18
    for i in range(n):
        img = frame(i*1000/fps)
        cv2.imwrite(f'{FR}/f_{i:04d}.png', cv2.resize(img[40:880, 15:855], (520, 520), interpolation=cv2.INTER_AREA))
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-stream_loop', '4', '-framerate', str(fps), '-i', f'{FR}/f_%04d.png', '-vf', 'scale=400:-2', '-c:v', 'libx264', '-preset', 'veryfast', '-pix_fmt', 'yuv420p', '-crf', '18', f'{OUT}/beom3d_racha16_fuego.mp4'])
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', f'{FR}/f_%04d.png', '-vf', 'scale=320:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=sierra2_4a', '-loop', '0', f'{OUT}/beom3d_racha16_fuego.gif'])
    print('ok')
