"""Beom 3D final: soft plush 3D look baked into every piece of the official rig v3
(body, head, ears, arms, legs, tail, the whole face library, run drawings, bristle).
Shared height fields per volume (body / head / run) so pieces match at the seams; lighting from
top-left-front with wrapped diffuse, cool rim, soft fur sheen, crease and contact occlusion and a
fine fur grain. Writes 1x textures (preview) and 0.6x textures (Rive) with placements."""
import json, os, subprocess, sys, math
import numpy as np, cv2
sys.path.insert(0, '/home/claude/calco'); os.chdir('/home/claude/calco')
from exprsheet import eyes_svg, EXTRA
from expr import MOUTHS, EYE_SETS
sys.path.insert(0, '/home/claude/b3d')
from shade3d import inflate

G = json.load(open('rig_groups.json')); TG = json.load(open('tail_groups.json'))
SP = json.load(open('special_groups.json')); RUN = json.load(open('run/run_groups.json'))
MX, MY, CW, CH = 200, 250, 1540, 1850          # canvas = rig frame shifted by (MX, MY)
OUT = '/home/claude/b3d2/out'; os.makedirs(f'{OUT}/tex1x', exist_ok=True); os.makedirs(f'{OUT}/tex', exist_ok=True)
NAVY = np.array([0x4E, 0x1E, 0x0F], np.float32)   # BGR
L = np.array([-0.45, -0.65, 0.62]); L /= np.linalg.norm(L)
LB = np.array([0.55, 0.35, -0.25]); LB /= np.linalg.norm(LB)
RIVE_SCALE = 0.6

def render(svgbody, transform=''):
    t = f'<g transform="translate({MX},{MY}) {transform}">' + svgbody + '</g>'
    open('/tmp/k3.svg', 'w').write(f'<svg xmlns="http://www.w3.org/2000/svg" width="{CW}" height="{CH}" viewBox="0 0 {CW} {CH}">{t}</svg>')
    subprocess.run(['rsvg-convert', '/tmp/k3.svg', '-o', '/tmp/k3.png'])
    return cv2.imread('/tmp/k3.png', cv2.IMREAD_UNCHANGED)

def mask(img): return img[:, :, 3] > 30
def norm(h, top): return h / max(h.max(), 1e-3) * top

# ------------------------------------------------------------------ fur grain (one canvas)
def fur_grain(seed=3):
    rng = np.random.default_rng(seed)
    g = np.zeros((CH, CW), np.float32)
    n = 90000
    xs = rng.uniform(0, CW, n); ys = rng.uniform(0, CH, n)
    ang = rng.normal(math.pi/2, 0.45, n)            # mostly downward strands
    ln = rng.uniform(5, 11, n); val = rng.choice([-1.0, 1.0], n) * rng.uniform(0.4, 1.0, n)
    for x, y, a, l, v in zip(xs, ys, ang, ln, val):
        cv2.line(g, (int(x), int(y)), (int(x + math.cos(a)*l), int(y + math.sin(a)*l)), float(v), 1, cv2.LINE_AA)
    return cv2.GaussianBlur(g, (0, 0), 0.6)
GRAIN = fur_grain()

def normals(H, s=2.3):
    gx = cv2.Sobel(H, cv2.CV_32F, 1, 0, ksize=3)/8*s; gy = cv2.Sobel(H, cv2.CV_32F, 0, 1, ksize=3)/8*s
    n = np.dstack([-gx, -gy, np.ones_like(H)]); return n/np.linalg.norm(n, axis=2, keepdims=True)

def shade(img, H, occl=None, fur=True, spec_k=0.12, rim_k=0.22):
    a = mask(img); rgb = img[:, :, :3].astype(np.float32)/255
    n = normals(H)
    ndl = n @ L; w = 0.35
    d = np.clip((ndl + w)/(1 + w), 0, 1)
    out = rgb*(0.60 + 0.52*d)[..., None]
    out = out*(0.80 + 0.20*np.sqrt(np.clip(n[:, :, 2], 0, 1)))[..., None]     # form shadow toward the silhouette
    sh = (1 - d)[..., None]
    out = out*(1 - 0.30*sh) + out*np.array([1.0, 0.88, 0.80])*0.30*sh          # cool shadows (BGR)
    out = out*(1 + 0.03*d[..., None]*np.array([0, 0.3, 1.0]))                   # warm key
    R = 2*ndl[..., None]*n - L
    out = out + (np.clip(R[:, :, 2], 0, 1)**18*spec_k)[..., None]
    rim = np.clip(n @ LB, 0, 1)**2*(1 - n[:, :, 2])*rim_k
    out = out + rim[..., None]*np.array([1.0, 0.92, 0.80])
    outline = (np.linalg.norm(img[:, :, :3].astype(np.float32) - NAVY, axis=2) < 50) & a
    crease = cv2.GaussianBlur(outline.astype(np.float32), (0, 0), 4.0)
    out = out*(1 - 0.16*np.clip(crease*2.2, 0, 1)[..., None]*(~outline)[..., None])
    if occl is not None: out = out*(1 - 0.32*occl[..., None])
    if fur:
        lum = rgb.mean(2); furm = (lum > 0.55) & ~outline & a
        out = out*(1 + 0.055*GRAIN*furm)[..., None]
    res = img.copy(); res[:, :, :3] = np.clip(out*255, 0, 255).astype(np.uint8)
    return res

def regions_height(img, top=26):
    a = mask(img)
    outline = (np.linalg.norm(img[:, :, :3].astype(np.float32) - NAVY, axis=2) < 50) & a
    inner = a & ~cv2.dilate(outline.astype(np.uint8), np.ones((3, 3), np.uint8)).astype(bool)
    n, lab, st, _ = cv2.connectedComponentsWithStats(inner.astype(np.uint8), 8)
    big = np.zeros_like(a)
    for i in range(1, n):
        if st[i, cv2.CC_STAT_AREA] > 900: big |= lab == i
    if not big.any(): return np.zeros(a.shape, np.float32)
    R = inflate(big, 70)
    R = np.where(a & ~big, cv2.dilate(R, np.ones((9, 9), np.uint8))*0.9, R)
    return norm(R, top)

def build():
    P = {}
    # ---- render pieces at rest (rig frame)
    tail_svg = ''.join(TG['groups'][f'Tail_{i}'] for i in range(1, 6))
    pieces = {k: render(G[k]) for k in G}
    pieces['Tail'] = render(tail_svg)
    pieces['Arm_L'] = render(G['Upper_L'] + G['Fore_L'] + G['Paw_L'])
    pieces['Arm_R'] = render(G['Upper_R'] + G['Fore_R'] + G['Paw_R'])
    pieces['Arm_L_palm'] = render(G['Upper_L'] + G['Fore_L'] + G['PawPads_L'])
    pieces['Arm_R_palm'] = render(G['Upper_R'] + G['Fore_R'] + G['PawPads_R'])
    pieces['Bristle_Head'] = render(SP['Bristle_Head']); pieces['Bristle_Body'] = render(SP['Bristle_Body'])
    # ---- volumes
    body_union = np.zeros((CH, CW), bool)
    for k in ['Body', 'Leg_Back_L', 'Leg_Back_R', 'Arm_L', 'Arm_R', 'Tail']: body_union |= mask(pieces[k])
    Gb = norm(inflate(body_union, 170), 100)
    head_union = mask(pieces['Head']) | mask(pieces['Ear_L']) | mask(pieces['Ear_R'])
    Gh = norm(inflate(head_union, 180), 135)
    def H_for(name, grp, local_keys=None, wl=0.30, wr=0.15):
        img = pieces[name]; a = mask(img)
        loc = np.zeros(a.shape, bool)
        for k in (local_keys or [name]): loc |= mask(pieces[k])
        Lh = norm(inflate(loc, 120), 34)
        Hh = (1 - wl - wr)*grp + wl*Lh + wr*regions_height(img)
        return cv2.GaussianBlur(Hh, (0, 0), 1.6)
    # occlusion from what sits on top at rest
    def occ_of(*keys, dy=16, blur=10):
        m = np.zeros((CH, CW), np.float32)
        for k in keys: m = np.maximum(m, pieces[k][:, :, 3].astype(np.float32)/255)
        return cv2.GaussianBlur(cv2.warpAffine(m, np.float32([[1, 0, 5], [0, 1, dy]]), (CW, CH)), (0, 0), blur)
    occ_body = occ_of('Head', 'Ear_L', 'Ear_R', dy=22, blur=14)   # arms move away: their contact shadow is not baked
    out = {}
    out['Body'] = shade(pieces['Body'], H_for('Body', Gb), occl=occ_body)
    for k in ['Leg_Back_L', 'Leg_Back_R']: out[k] = shade(pieces[k], H_for(k, Gb))
    out['Tail'] = shade(pieces['Tail'], H_for('Tail', Gb, wl=0.45))
    # arms: near the shoulder the arm takes the body's own height, so its hidden cap matches the chest behind it
    Hbody = H_for('Body', Gb)
    yy = np.arange(CH, dtype=np.float32)[:, None]
    ramp = np.clip((yy - (1000 + MY - 30)) / 150.0, 0, 1)
    ramp = ramp*ramp*(3 - 2*ramp)
    for s in 'LR':
        for k in (f'Arm_{s}', f'Arm_{s}_palm'):
            Ha = H_for(k, Gb, [k], wl=0.5); a = mask(pieces[k])
            out[k] = shade(pieces[k], Hbody*(1 - ramp) + Ha*ramp)
        for seg in ('Upper', 'Fore', 'Paw', 'PawPads'):
            nm = f'{seg}_{s}'; Ha = H_for(nm, Gb, [f'Arm_{s}'], wl=0.5); a = mask(pieces[nm])
            out[nm] = shade(pieces[nm], Hbody*(1 - ramp) + Ha*ramp)
    out['Head'] = shade(pieces['Head'], H_for('Head', Gh, wl=0.2))
    for k in ['Ear_L', 'Ear_R']: out[k] = shade(pieces[k], H_for(k, Gh, wl=0.4))
    out['Nose'] = shade(pieces['Nose'], Gh*mask(pieces['Nose']) + norm(inflate(mask(pieces['Nose']), 60), 10), fur=False, spec_k=0.35)
    out['Bristle_Head'] = shade(pieces['Bristle_Head'], H_for('Bristle_Head', Gh*0.9, wl=0.4), fur=True)
    out['Bristle_Body'] = shade(pieces['Bristle_Body'], H_for('Bristle_Body', Gb*0.9, wl=0.4), fur=True)
    # ---- face library on the head dome
    for k in EYE_SETS:
        img = render(eyes_svg(k)); a = mask(img)
        bulge = norm(inflate(a, 60), 14) if a.any() else 0
        out[f'Eyes_{k}'] = shade(img, Gh*a + bulge, fur=False, spec_k=0.30, rim_k=0.10)
    for k in MOUTHS:
        img = render(''.join(MOUTHS[k])); a = mask(img)
        inset = norm(inflate(a, 40), 6) if a.any() else 0
        out[f'Mouth_{k}'] = shade(img, Gh*a - inset, fur=False, spec_k=0.15, rim_k=0.05)
    # ---- run drawings (their own volume)
    for ab in 'AB':
        b = render(RUN[f'Run_{ab}'][RUN[f'Run_{ab}'].index('>')+1:-4]); ar = render(RUN[f'Run_{ab}_arm'][RUN[f'Run_{ab}_arm'].index('>')+1:-4])
        Gr = norm(inflate(mask(b) | mask(ar), 170), 70)
        def Hr(img, wl=0.3):
            a = mask(img); return cv2.GaussianBlur((0.55*Gr + wl*norm(inflate(a, 120), 34) + 0.15*regions_height(img)), (0, 0), 1.6)*a
        out[f'Run_{ab}'] = shade(b, Hr(b)); out[f'Run_{ab}_arm'] = shade(ar, Hr(ar, 0.5))
    return pieces, out

MESH_BOXES = {'Tail': (790, 936, 268, 396), 'Body': (257, 595, 551, 776), 'Head': (91, 134, 891, 685), 'Ear_L': (149, 89, 296, 308), 'Ear_R': (636, 90, 289, 307)}

def feather_shoulders(out):
    """soft top on the arm pieces: the first ~55 px below the shoulder fade into the chest, so the arm never shows a
    cap edge at rest and stays glued to the body when it swings (the mesh keeps those vertices on the chest bone)"""
    y = np.arange(CH, dtype=np.float32)[:, None] - MY
    u = np.clip((y - 978)/55, 0, 1); ramp = u*u*(3 - 2*u)
    for k in ('Arm_L', 'Arm_R', 'Arm_L_palm', 'Arm_R_palm'):
        out[k] = out[k].copy(); out[k][:, :, 3] = (out[k][:, :, 3].astype(np.float32)*ramp).astype(np.uint8)

def export(out):
    feather_shoulders(out)
    place = {}
    for k, img in out.items():
        a = mask(img)
        if not a.any(): continue
        if k in MESH_BOXES:
            x, y, w, h = MESH_BOXES[k]; x0, y0, x1, y1 = x + MX, y + MY, x + MX + w, y + MY + h
        else:
            ys, xs = np.nonzero(a); x0, y0, x1, y1 = xs.min() - 3, ys.min() - 3, xs.max() + 4, ys.max() + 4
        crop = img[y0:y1, x0:x1]
        cv2.imwrite(f'{OUT}/tex1x/{k}.png', crop)
        small = cv2.resize(crop, (max(1, round(crop.shape[1]*RIVE_SCALE)), max(1, round(crop.shape[0]*RIVE_SCALE))), interpolation=cv2.INTER_AREA)
        cv2.imwrite(f'{OUT}/tex/{k}.png', small)
        place[k] = dict(file=f'tex/{k}.png', rig_px=dict(x=int(x0 - MX), y=int(y0 - MY), width=int(x1 - x0), height=int(y1 - y0)),
                        texture_px=[int(small.shape[1]), int(small.shape[0])], scale_in_art=round(1/RIVE_SCALE, 4))
    return place

if __name__ == '__main__':
    import time; t0 = time.time()
    pieces, out = build()
    place = export(out)
    json.dump(place, open(f'{OUT}/placement.json', 'w'), indent=1)
    # full assembled rest render for checking
    canvas = np.zeros((CH, CW, 3), np.float32); canvas[:] = (61, 27, 17)
    def over(img):
        a = img[:, :, 3:4]/255.0; canvas[:] = canvas*(1 - a) + img[:, :, :3]*a
    for k in ['Tail', 'Leg_Back_R', 'Leg_Back_L', 'Body', 'Ear_R', 'Ear_L', 'Head', 'Eyes_Open', 'Nose', 'Mouth_Smile', 'Arm_R', 'Arm_L']: over(out[k])
    cv2.imwrite(f'{OUT}/rest_3d.png', canvas.astype(np.uint8))
    print(len(place), 'textures', round(time.time() - t0, 1), 's')
