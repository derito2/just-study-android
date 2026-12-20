"""Renders the living campfire with the keys of fire_rig.py (same math as Rive: FK bones,
layers looping on their own periods, inner layers following with constraint strength)."""
import math, sys, subprocess
import numpy as np, cairocffi as cairo
from PIL import Image
import fire_rig as F

SC = 2.0                    # preview pixels per flame unit (svg viewBox 480x400 -> 960x800)
OY = 100                    # extra room above the svg frame for rising flamelets
W, H = int(480*SC), int((400 + OY)*SC)
FLAME_O = (240, 350 + OY)   # flame node origin in the svg frame (shifted down by OY)
FRONT = Image.open('front.png').convert('RGBA')

def hexrgb(h): h = h.lstrip('#'); return tuple(int(h[i:i+2], 16)/255 for i in (0, 2, 4))

def flamelet_state(t, name):
    """position/scale/opacity of a pinch-off flamelet at time t (from its layer's pinch)"""
    for lname, L in F.ANIM.items():
        p = L.get('pinch')
        if not p or p['flamelet'] != name: continue
        tt = t % L['period']; t0 = p['t']; d = F.PINCH_RISE
        if not (t0 - 10 <= tt <= t0 + d['dur']): return None
        u = max(0.0, (tt - t0) / d['dur'])
        k = [fl['name'] for fl in F.FLAMELETS].index(name)
        # start point: tip of its bone at the pinch moment (rest pose + that layer's keys)
        v = F.channels_at(t - (tt - t0))
        return dict(u=u, start=v, k=k, bone=[fl for fl in F.FLAMELETS if fl['name'] == name][0])
    return None

def draw_teardrop(ctx, cx, cy, w, h, rot, color, alpha=1.0):
    ctx.save(); ctx.translate(cx, cy); ctx.rotate(math.radians(rot))
    pts = F.piece_poly('tear', -w/2, h - w/2, w)     # points along +x; rotate so tip points up
    ctx.rotate(-math.pi/2)
    ctx.move_to(*pts[0])
    for p in pts[1:]: ctx.line_to(*p)
    ctx.close_path(); r, g, b = hexrgb(color); ctx.set_source_rgba(r, g, b, alpha); ctx.fill(); ctx.restore()

def render(t, scale=1.0, pal=F.COL_NIGHT, tongues=('L', 'R', 'B'), path=None, halo=True):
    surf = cairo.ImageSurface(cairo.FORMAT_ARGB32, W, H); ctx = cairo.Context(surf)
    r, g, b = hexrgb(pal['bg']); ctx.set_source_rgb(r, g, b); ctx.paint()
    ctx.scale(SC, SC)
    v = F.channels_at(t)
    if halo:   # halo + pulse (the stage scale multiplies it)
        hs = v.get('haloPulse.s', 1) * (0.25 + 0.75*scale); ho = v.get('haloPulse.op', 1)
        gr = cairo.RadialGradient(FLAME_O[0], FLAME_O[1] - 130*scale, 0, FLAME_O[0], FLAME_O[1] - 130*scale, 180*hs)
        hr, hg, hb = hexrgb(pal['halo']); gr.add_color_stop_rgba(0, hr, hg, hb, 0.25*ho); gr.add_color_stop_rgba(1, hr, hg, hb, 0)
        ctx.set_source(gr); ctx.paint()
    flame_m = F.T(*FLAME_O) @ F.S(scale, scale)
    # branches hidden at small stages
    vv = dict(v)
    for L in F.LAYERS:
        polys = F.layer_polys(vv, L, flame_m)
        names = [p[0] for p in F.PIECES if p[0] not in L['skip']]
        cr, cg, cb = hexrgb(pal[L['color']])
        ctx.set_source_rgb(cr, cg, cb)
        for nm, poly in zip(names, polys):
            br = nm[0].upper()
            if br in 'LRB' and nm[0] in 'lrb' and br not in tongues: continue
            ctx.move_to(*poly[0])
            for p in poly[1:]: ctx.line_to(*p)
            ctx.close_path(); ctx.fill()
    # flamelets
    for fl in F.FLAMELETS:
        st = flamelet_state(t, fl['name'])
        if not st: continue
        if fl['from_bone'][1] in 'LRB' and fl['from_bone'][1] not in tongues and fl['from_bone'] != 'fTip': continue
        d = F.PINCH_RISE; u = st['u']; k = st['k']
        sx, sy = F.tip_world(st['start'], fl['from_bone'], flame_m)
        e_out = F.bez(F.EOUT, u); e_in = F.bez(F.EIN, u)
        x = sx + d['dx'][k]*e_out*scale; y = sy + d['dy']*e_out*scale
        s = (d['s0'] + (d['s1'] - d['s0'])*e_in) * scale
        op = 1.0 if u < 1 - d['fade']/d['dur'] else max(0.0, (1 - u) / (d['fade']/d['dur']))
        rot = d['rot'][k]*e_out
        draw_teardrop(ctx, x, y, fl['size'][0]*s, fl['size'][1]*s, rot, pal['fireOut'], op)
        if fl['layer_mid']:
            draw_teardrop(ctx, x, y + 6*s, fl['size'][0]*s*0.55, fl['size'][1]*s*0.55, rot, pal['fireMid'], op)
    surf.flush()
    im = Image.frombuffer('RGBA', (W, H), bytes(surf.get_data()), 'raw', 'BGRA', 0, 1)
    im = Image.alpha_composite(im, FRONT)
    if path: im.convert('RGB').save(path)
    return im

if __name__ == '__main__':
    import os
    os.makedirs('prev', exist_ok=True)
    fps = 30; dur = 4.4
    frames = []
    for i in range(int(fps*dur)):
        t = i * 1000 / fps
        im = render(t).resize((480, 500), Image.LANCZOS)
        im.convert('RGB').save(f'prev/f_{i:04d}.png')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', 'prev/f_%04d.png', '-c:v', 'libx264', '-preset', 'veryfast', '-pix_fmt', 'yuv420p', '-crf', '20', 'fuego_vivo.mp4'])
    print('ok')
