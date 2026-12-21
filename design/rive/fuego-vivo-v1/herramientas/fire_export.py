"""Exports the living campfire for Claude Code: rig JSON (bones, pieces as Rive vertices, layers,
constraints, keys), a rest-pose SVG, preview video/GIF/strips. Run after fire_rig.py edits."""
import json, math, os, subprocess
import numpy as np, cairocffi as cairo
from PIL import Image, ImageDraw, ImageFont
import fire_rig as F
import fire_preview as P

OUT = 'out'; os.makedirs(OUT, exist_ok=True)
FONT = ImageFont.truetype('/usr/share/fonts/opentype/inter/Inter-Medium.otf', 20)
r4 = lambda v: round(float(v), 4); r2 = lambda v: round(float(v), 2)

def ang(v): return math.atan2(v[1], v[0])

def cap_vertices(r0, r1, L, curl=0.0):
    """tapered capsule (x along the bone) as Rive CubicDetachedVertex list (x, y, inRot, inDist, outRot, outDist).
    Path order: back (-r0,0) -> lower side -> front/tip -> upper side -> back."""
    curl = (curl or 0) * r0
    al = math.asin(max(-0.99, min(0.99, (r0 - r1) / L)))
    k = lambda span, r: 4/3*math.tan(span/4)*r
    V = []
    lo0 = np.array([r0*math.sin(al), r0*math.cos(al)]); up0 = lo0 * [1, -1]
    if r1 > 0.5:
        lo1 = np.array([L + r1*math.sin(al), r1*math.cos(al)]); up1 = lo1 * [1, -1]
        bul = 0.12*(r0 + r1)/2
    else:
        lo1 = up1 = np.array([L, curl]); bul = 0.30*r0
    span0 = math.pi/2 + al            # arc on circle 0 from the back point to each tangent point
    # back point: tangent vertical. path goes back -> lower (+y)... we walk: back, lo0, lo1, (front), up1, up0
    back = np.array([-r0, 0.0])
    def side_handles(p, q, sgn):
        """handles of a side that bulges outward (sgn=+1: toward +y, the lower side; -1: upper side)"""
        D = np.linalg.norm(q - p); d = (q - p)/D
        n = np.array([-d[1], d[0]])
        if n[1]*sgn < 0: n = -n
        phi = math.asin(max(-0.95, min(0.95, 4*bul/D)))
        h = D/3
        h_out = d*h*math.cos(phi) + n*h*math.sin(phi)
        h_in = -d*h*math.cos(phi) + n*h*math.sin(phi)
        return h_out, h_in
    # vertex list with absolute handle vectors (in, out)
    hb = k(span0, r0)
    verts = []
    verts.append((back, np.array([0, -hb]), np.array([0, hb])))           # back: in from upper (-y), out to lower (+y)
    # lo0: in along circle tangent, out along the lower side toward lo1
    t_lo0 = np.array([math.cos(al), -math.sin(al)])                         # circle tangent at lo0, pointing toward the front
    so, si = side_handles(lo0, lo1, +1)
    verts.append((lo0, -t_lo0*hb, so))
    if r1 > 0.5:
        span1 = math.pi/2 - al
        h1 = k(span1, r1)
        t_lo1 = np.array([math.cos(al), -math.sin(al)])
        verts.append((lo1, si, t_lo1*h1))
        front = np.array([L + r1, 0.0])
        verts.append((front, np.array([0, h1]), np.array([0, -h1])))
        so2, si2 = side_handles(up1, up0, -1)
        verts.append((up1, np.array([math.cos(al), math.sin(al)])*h1, so2))
        verts.append((up0, si2, np.array([-math.cos(al), -math.sin(al)])*hb))
    else:
        so2, si2 = side_handles(up1, up0, -1)
        verts.append((lo1, si, so2))                                         # sharp tip
        verts.append((up0, si2, np.array([-math.cos(al), -math.sin(al)])*hb))
    out = []
    for p, hin, hout in verts:
        out.append(dict(x=r2(p[0]), y=r2(p[1]), inRotation=r4(ang(hin)), inDistance=r2(np.linalg.norm(hin)),
                        outRotation=r4(ang(hout)), outDistance=r2(np.linalg.norm(hout))))
    return out

def verts_to_svg_d(vs, m=None):
    """closed cubic path from Rive vertices; optional 3x3 matrix to world"""
    def P_(x, y):
        if m is None: return x, y
        p = m @ np.array([x, y, 1]); return p[0], p[1]
    pts = []
    for v in vs:
        p = np.array([v['x'], v['y']])
        hin = p + v['inDistance']*np.array([math.cos(v['inRotation']), math.sin(v['inRotation'])])
        hout = p + v['outDistance']*np.array([math.cos(v['outRotation']), math.sin(v['outRotation'])])
        pts.append((p, hin, hout))
    d = 'M%.2f,%.2f' % P_(*pts[0][0])
    for i in range(len(pts)):
        a = pts[i]; b = pts[(i+1) % len(pts)]
        d += 'C%.2f,%.2f %.2f,%.2f %.2f,%.2f' % (P_(*a[2]) + P_(*b[1]) + P_(*b[0]))
    return d + 'Z'

def piece_rive(pc, ln):
    name, bone, kind = pc[:3]
    if kind == 'ell':
        cx, ra, rb = pc[3:6]
        return dict(name=name, bone=bone, type='Ellipse', x=cx, y=0, width=2*ra, height=2*rb)
    r0, r1 = pc[3], pc[4]; curl = pc[5] if len(pc) > 5 else 0
    return dict(name=name, bone=bone, type='PointsPath', x=0, y=0, vertices=cap_vertices(r0, r1, ln, curl))

def rest_world():
    v = {}
    W = F.bone_worlds(v)
    res = {}
    for name, parent, x, y, rot, ln in F.BONES:
        m, _ = W[name]
        s = m @ np.array([0, 0, 1]); e = m @ np.array([ln, 0, 1])
        res[name] = dict(start=[r2(s[0]), r2(s[1])], end=[r2(e[0]), r2(e[1])], world_deg=r2(math.degrees(math.atan2(e[1]-s[1], e[0]-s[0]))))
    return res

def build_json():
    lens = {b[0]: b[5] for b in F.BONES}
    rest = rest_world()
    bones = []
    for name, parent, x, y, rot, ln in F.BONES:
        b = dict(name=name, parent=parent, rotation_deg=rot, rotation_rad=r4(math.radians(rot)), length=ln, rest_world=rest[name])
        if parent is None: b.update(x=x, y=y, type='RootBone')
        else: b.update(type='Bone')
        bones.append(b)
    layers = []
    for L in F.LAYERS:
        layers.append(dict(node=L['name'], color_binding=L['color'], scale=L['scale'], x=L['dx'], y=L['dy'],
                           follower_strength=L['strength'], pieces=[pc[0] for pc in F.PIECES if pc[0] not in L['skip']],
                           bone_prefix={'flameOut': '', 'flameMid': 'm', 'flameCore': 'c'}[L['name']]))
    pieces = [piece_rive(pc, lens[pc[1]]) for pc in F.PIECES]
    anims = {}
    for lname, A in F.ANIM.items():
        chs = {}
        for ch, ks in A['ch'].items():
            obj, prop = ch.split('.')
            rest_rot = next((b[4] for b in F.BONES if b[0] == obj), 0)
            if prop == 'rot':
                chs[ch] = [dict(ms=r2(t), deg_offset=r2(v), rotation_rad=r4(math.radians(rest_rot + v)), ease=list(e)) for t, v, e in ks]
            else:
                prop_name = {'sx': 'scaleX', 'sy': 'scaleY', 's': 'scaleX+scaleY', 'y': 'y', 'op': 'opacity'}[prop]
                chs[f'{obj}.{prop_name}'] = [dict(ms=r2(t), value=r4(v), ease=list(e)) for t, v, e in ks]
        anims[lname] = dict(loop_ms=A['period'], channels=chs)
        if 'pinch' in A: anims[lname]['pinch'] = A['pinch']
    # flamelet keys: absolute in flame space, computed at each pinch moment (stage-15 size, flame scale 1)
    fl_keys = {}
    for lname, A in F.ANIM.items():
        p = A.get('pinch')
        if not p: continue
        fl = next(f for f in F.FLAMELETS if f['name'] == p['flamelet']); k = F.FLAMELETS.index(fl)
        v = F.channels_at(p['t'])
        sx, sy = F.tip_world(v, fl['from_bone'], F.T(0, 0))
        d = F.PINCH_RISE
        t0 = p['t']; t1 = t0 + d['dur']; tf = t1 - d['fade']
        fl_keys[fl['name']] = dict(layer=lname, loop_ms=A['period'], size=fl['size'], with_yellow_inside=fl['layer_mid'], keys=[
            dict(ms=t0 - 10, opacity=0, x=r2(sx), y=r2(sy), scale=d['s0'], rotation_deg=0),
            dict(ms=t0, opacity=1, x=r2(sx), y=r2(sy), scale=d['s0'], rotation_deg=0, ease_to_next='position/rotation EaseOut (0.2,0.7,0.3,1); scale EaseIn (0.6,0,0.9,0.4)'),
            dict(ms=tf, opacity=1),
            dict(ms=t1, opacity=0, x=r2(sx + d['dx'][k]), y=r2(sy + d['dy']), scale=d['s1'], rotation_deg=d['rot'][k])])
    J = dict(
        about='Fuego vivo (Fase 20B). Espacio = nodo `flame` de Campfire: base en (0,0), arriba es -y, mismo tamaño que el fuego de la etapa 15. '
              'Ángulos de hueso relativos al padre (Rive). Las piezas van en el espacio del hueso (x a lo largo del hueso).',
        flame_node_in_artboard=dict(fire=[240, 480], flameAmp=[0, -26], flame=[0, 0], note='como hoy'),
        bones=bones, pieces=pieces, layers=layers, animations=anims, flamelets=fl_keys,
        pinch_rise=F.PINCH_RISE, palette=dict(night=F.COL_NIGHT, dusk=F.COL_DUSK))
    json.dump(J, open(f'{OUT}/fuego_vivo_rig.json', 'w'), indent=1, ensure_ascii=False)
    return J

def build_svg(J):
    """rest pose, flame space translated to (240,360) like fire.svg; one group per layer > piece (with bone in data-bone)"""
    lens = {b[0]: b[5] for b in F.BONES}
    W = F.bone_worlds({})
    g = []
    for L in F.LAYERS:
        lm = F.T(240 + L['dx'], 350 + L['dy']) @ F.S(L['scale'], L['scale'])
        items = []
        for pc in F.PIECES:
            if pc[0] in L['skip']: continue
            pr = piece_rive(pc, lens[pc[1]]); bw, _ = W[pc[1]]; m = lm @ bw
            if pr['type'] == 'Ellipse':
                pts = F.piece_poly('ell', pc[3], pc[4], pc[5], n=64)
                d = 'M' + ' L'.join('%.2f,%.2f' % tuple((m @ np.array([x, y, 1]))[:2]) for x, y in pts) + 'Z'
            else:
                d = verts_to_svg_d(pr['vertices'], m)
            items.append(f'<path id="{L["name"]}_{pc[0]}" data-bone="{pc[1]}" d="{d}" fill="{F.COL_NIGHT[L["color"]]}"/>')
        g.append(f'<g id="{L["name"]}">' + ''.join(items) + '</g>')
    svg = ('<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 -60 480 460" width="480" height="460">'
           '<rect x="0" y="-60" width="480" height="460" fill="#111B3D"/>' + ''.join(g) + '</svg>')
    open(f'{OUT}/fuego_vivo_reposo.svg', 'w').write(svg)
    subprocess.run(['rsvg-convert', '-w', '480', f'{OUT}/fuego_vivo_reposo.svg', '-o', f'{OUT}/fuego_vivo_reposo.png'])

def bones_diagram():
    """rest pose + bone tree drawn on top (for the board)"""
    im = P.render(0, halo=False)
    surf = cairo.ImageSurface.create_for_data(bytearray(im.convert('RGBA').tobytes('raw', 'BGRA')), cairo.FORMAT_ARGB32, im.width, im.height)
    ctx = cairo.Context(surf); ctx.scale(P.SC, P.SC)
    W = F.bone_worlds({}); fm = F.T(*P.FLAME_O)
    for name, parent, x, y, rot, ln in F.BONES:
        m, _ = W[name]; m = fm @ m
        s = m @ np.array([0, 0, 1]); e = m @ np.array([ln, 0, 1])
        dx, dy = e[0]-s[0], e[1]-s[1]; L = math.hypot(dx, dy); nx, ny = -dy/L, dx/L; w = 6
        ctx.move_to(s[0], s[1]); ctx.line_to(s[0] + dx*0.2 + nx*w, s[1] + dy*0.2 + ny*w); ctx.line_to(e[0], e[1]); ctx.line_to(s[0] + dx*0.2 - nx*w, s[1] + dy*0.2 - ny*w); ctx.close_path()
        ctx.set_source_rgba(1, 1, 1, 0.92); ctx.fill_preserve(); ctx.set_source_rgb(0.06, 0.12, 0.3); ctx.set_line_width(1.2); ctx.stroke()
        ctx.arc(s[0], s[1], 3.2, 0, 7); ctx.set_source_rgb(0.06, 0.12, 0.3); ctx.fill()
        ctx.select_font_face('Inter'); ctx.set_font_size(9)
        ctx.move_to(e[0] + 4, e[1] - 2); ctx.set_source_rgb(1, 1, 1); ctx.show_text(name)
    surf.flush()
    out = Image.frombuffer('RGBA', (im.width, im.height), bytes(surf.get_data()), 'raw', 'BGRA', 0, 1)
    out.convert('RGB').save(f'{OUT}/fuego_huesos.png')

def strips():
    ts = [0, 300, 600, 900, 1200, 1300, 1450, 1600, 1700, 1900]
    ims = []
    for t in ts:
        im = P.render(t).crop((120, 0, 840, 1000)).resize((216, 300), Image.LANCZOS)
        ims.append((t, im))
    o = Image.new('RGB', (216*len(ims), 336), (17, 27, 61)); d = ImageDraw.Draw(o)
    for i, (t, im) in enumerate(ims):
        o.paste(im, (i*216, 0)); d.text((i*216 + 10, 306), f'{t} ms', font=FONT, fill=(255, 210, 122))
    o.save(f'{OUT}/fuego_fotogramas.png')
    # stages + dusk
    st = [(5, 0.25, ('L', 'R')), (9, 0.45, ('L', 'R', 'B')), (12, 0.70, ('L', 'R', 'B')), (15, 1.0, ('L', 'R', 'B'))]
    ims = []
    for n, s, tg in st:
        ims.append((f'racha {n}', P.render(700, scale=s, tongues=tg).crop((120, 0, 840, 1000)).resize((252, 350), Image.LANCZOS)))
    ims.append(('claro (atardecer)', P.render(700, pal=F.COL_DUSK).crop((120, 0, 840, 1000)).resize((252, 350), Image.LANCZOS)))
    o = Image.new('RGB', (252*len(ims), 386), (17, 27, 61)); d = ImageDraw.Draw(o)
    for i, (c, im) in enumerate(ims):
        o.paste(im, (i*252, 0)); d.text((i*252 + 10, 356), c, font=FONT, fill=(205, 215, 245))
    o.save(f'{OUT}/fuego_etapas.png')

def video():
    fps = 30; dur = 6.0
    os.makedirs('prev2', exist_ok=True)
    for i in range(int(fps*dur)):
        P.render(i*1000/fps).crop((120, 0, 840, 1000)).resize((432, 600), Image.LANCZOS).convert('RGB').save(f'prev2/f_{i:04d}.png')
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', 'prev2/f_%04d.png', '-c:v', 'libx264', '-preset', 'veryfast',
                    '-pix_fmt', 'yuv420p', '-crf', '20', f'{OUT}/fuego_vivo.mp4'])
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', 'prev2/f_%04d.png', '-vf',
                    'fps=20,scale=288:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=64[p];[b][p]paletteuse=dither=bayer', f'{OUT}/fuego_vivo.gif'])

if __name__ == '__main__':
    J = build_json(); build_svg(J); bones_diagram(); strips(); video()
    print(len(J['bones']), 'bones', len(J['pieces']), 'pieces')
