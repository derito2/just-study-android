"""Animation preview of the final 3D Beom: baked 3D textures on skinned meshes (tail, torso, head,
ears and now bendy 'noodle' arms) + rigid face/legs, same maths as Rive (linear blend skinning)."""
import json, math, os, subprocess, sys
import numpy as np, cv2
sys.path.insert(0, '/home/claude/calco'); sys.path.insert(0, '/home/claude/calco/mesh'); sys.path.insert(0, '/home/claude/b3d2')
os.chdir('/home/claude/calco')
import beom_mesh as B
from scipy.spatial import Delaunay

MX, MY, CW, CH = 200, 250, 1540, 1850
T1 = '/home/claude/b3d2/out/tex1x'; PL = json.load(open('/home/claude/b3d2/out/placement.json'))
OUT = '/home/claude/b3d2/anim'; os.makedirs(OUT, exist_ok=True)
K = 0.5                                   # preview render scale (textures stay 1x on disk)
CWk, CHk = int(CW*K), int(CH*K)
def half(img): return cv2.resize(img, (CWk, CHk), interpolation=cv2.INTER_AREA)

def full(name):
    """3D texture placed on the full canvas (rig frame + margin)"""
    img = cv2.imread(f'{T1}/{name}.png', cv2.IMREAD_UNCHANGED)
    c = np.zeros((CH, CW, 4), np.uint8); r = PL[name]['rig_px']
    x0, y0 = r['x'] + MX, r['y'] + MY
    c[y0:y0 + img.shape[0], x0:x0 + img.shape[1]] = img
    return c

BONES0, MESH0, _, ALPHA0, TIPS = B.build()
SH = np.array([MX, MY], float)
# arm bones (children of chest), from the rig joints
ARM = {'L': [(370, 1000), (396, 1165), (416, 1252), (420, 1352)], 'R': [(710, 1000), (684, 1165), (664, 1252), (660, 1352)]}
def arm_bones(s):
    P = ARM[s]; out = []; prev = None
    for k, nm in enumerate([f'arm{s}', f'arm{s}Fore', f'arm{s}Paw']):
        d = np.subtract(P[k+1], P[k]); a = math.degrees(math.atan2(d[1], d[0])); L = float(np.hypot(*d))
        if k == 0: out.append((nm, 'chest', tuple(P[0]), a, L))
        else: out.append((nm, f'arm{s}' if k == 1 else f'arm{s}Fore', None, a - prev, L))
        prev = a
    return out
BONES = BONES0 + arm_bones('L') + arm_bones('R')
B.init_rest_local(BONES)
W0 = B.worlds(BONES); INV0 = {k: np.linalg.inv(m) for k, (m, _) in W0.items()}

def arm_mesh(s):
    tex = full(f'Arm_{s}'); a = tex[:, :, 3] > 30
    P = np.array(ARM[s], float) + SH
    top = P[0] + (P[0] - P[1]) / np.linalg.norm(P[0] - P[1]) * 70       # cap above the shoulder
    poly = np.vstack([top, P])
    seg = np.r_[0, np.cumsum(np.hypot(*np.diff(poly, axis=0).T))]
    cpts, filled = B.contour_pts(a, 30, 16)
    inner = []
    for si in np.arange(30, seg[-1], 45):
        p = np.array([np.interp(si, seg, poly[:, 0]), np.interp(si, seg, poly[:, 1])])
        if filled[int(p[1]), int(p[0])] and np.min(np.hypot(*(cpts - p).T)) > 18: inner.append(p)
    V = np.vstack([cpts, np.array(inner)])
    tri = [t for t in Delaunay(V).simplices if filled[int(V[t].mean(0)[1]), int(V[t].mean(0)[0])]]
    def arc(p):
        best = (1e9, 0)
        for k in range(len(poly) - 1):
            A, Bp = poly[k], poly[k+1]; d = Bp - A; u = np.clip(((p - A) @ d) / (d @ d), 0, 1); q = A + u*d
            dist = np.hypot(*(p - q))
            if dist < best[0]: best = (dist, seg[k] + u*(seg[k+1] - seg[k]))
        return best[1]
    ss = np.array([arc(p) for p in V])
    j1, j2 = seg[2], seg[3]             # elbow, wrist arc positions (cap counts as upper arm)
    def blend(v, j, half):
        u = np.clip((v - (j - half)) / (2*half), 0, 1); return u*u*(3 - 2*u)
    W2 = []
    j0 = seg[1]                          # the shoulder joint (top of the arm proper)
    for v in ss:
        a0 = blend(v, j0 + 10, 45); a1 = blend(v, j1, 22); a2 = blend(v, j2, 18)
        w = {'chest': 1 - a0, f'arm{s}': a0 - a1, f'arm{s}Fore': a1 - a2, f'arm{s}Paw': a2}
        W2.append({k: round(x, 3) for k, x in w.items() if x > 0.001})
    return dict(P=V - SH, tris=np.array(tri), W=W2)

MESH = dict(MESH0)
MESH['armL'] = arm_mesh('L'); MESH['armR'] = arm_mesh('R')
TEXF = {'tail': full('Tail'), 'body': full('Body'), 'head': full('Head'), 'earL': full('Ear_L'), 'earR': full('Ear_R'),
       'armL': full('Arm_L'), 'armR': full('Arm_R'), 'armL_palm': full('Arm_L_palm'), 'armR_palm': full('Arm_R_palm')}
TEX = {k: half(v) for k, v in TEXF.items()}
LEGS = half(full('Leg_Back_R')); LEGS2 = half(full('Leg_Back_L'))
FACE = {}
def face_tex(eyes, mouth):
    k = eyes + mouth
    if k not in FACE:
        e = full(f'Eyes_{eyes}'); m = full(f'Mouth_{mouth}'); n = full('Nose')
        c = e.copy()
        for img in (n, m):
            a = img[:, :, 3:4].astype(np.float32)/255
            c[:, :, :3] = (c[:, :, :3]*(1 - a) + img[:, :, :3]*a).astype(np.uint8); c[:, :, 3] = np.maximum(c[:, :, 3], img[:, :, 3])
        FACE[k] = half(c)
    return FACE[k]
BRISTLE = half(full('Bristle_Head'))

def deform(mesh, W):
    out = np.zeros_like(mesh['P'])
    for i, (p, w) in enumerate(zip(mesh['P'], mesh['W'])):
        v = np.array([p[0], p[1], 1.0]); acc = np.zeros(3)
        for b, wt in w.items(): acc += wt * (W[b][0] @ INV0[b] @ v)
        out[i] = acc[:2]
    return out

def warp_mesh(canvas, tex, P0, P1, tris):
    mx = np.full((CHk, CWk), -1, np.float32); my = np.full((CHk, CWk), -1, np.float32)
    for t in tris:
        src = ((P0[t] + SH)*K).astype(np.float32); dst = ((P1[t] + SH)*K).astype(np.float32)
        x0, y0 = np.floor(dst.min(0)).astype(int) - 1; x1, y1 = np.ceil(dst.max(0)).astype(int) + 2
        x0, y0 = max(x0, 0), max(y0, 0); x1, y1 = min(x1, CWk), min(y1, CHk)
        if x1 <= x0 or y1 <= y0: continue
        m = np.zeros((y1 - y0, x1 - x0), np.uint8); cv2.fillConvexPoly(m, np.round(dst - [x0, y0]).astype(np.int32), 1)
        m = cv2.dilate(m, np.ones((3, 3), np.uint8))
        A = cv2.getAffineTransform(dst, src); yy, xx = np.nonzero(m); X = xx + x0; Y = yy + y0
        free = mx[Y, X] < 0; X, Y = X[free], Y[free]
        mx[Y, X] = A[0, 0]*X + A[0, 1]*Y + A[0, 2]; my[Y, X] = A[1, 0]*X + A[1, 1]*Y + A[1, 2]
    layer = cv2.remap(tex, mx, my, cv2.INTER_LINEAR, borderMode=cv2.BORDER_CONSTANT, borderValue=(0, 0, 0, 0))
    over(canvas, layer)

def over(canvas, img, M=None):
    if M is not None:
        Sk = np.diag([K, K, 1.0])
        Ms = Sk @ np.array([[1, 0, MX], [0, 1, MY], [0, 0, 1]], float) @ M @ np.array([[1, 0, -MX], [0, 1, -MY], [0, 0, 1]], float) @ np.linalg.inv(Sk)
        img = cv2.warpAffine(img, Ms[:2], (CWk, CHk), flags=cv2.INTER_LINEAR, borderValue=(0, 0, 0, 0))
    a = img[:, :, 3:4].astype(np.float32)/255.0
    canvas[:] = canvas*(1 - a) + img[:, :, :3].astype(np.float32)*a

def background():
    yy = np.arange(CHk, dtype=np.float32)[:, None, None] / CHk
    top = np.array([70, 32, 17], np.float32); bot = np.array([40, 18, 9], np.float32)
    return np.broadcast_to(top*(1 - yy) + bot*yy, (CHk, CWk, 3)).copy()

BG = background()
def frame(pose, root=np.eye(3), eyes='Open', mouth='Smile', palms=(False, False), lift=0.0, extras=None, bristle=False):
    W = B.worlds(BONES, pose, base=root)
    canvas = BG.copy()
    sh = np.zeros((CHk, CWk), np.float32); s = max(0.55, 1 - lift/320)
    cv2.ellipse(sh, (int((540 + MX)*K), int((1370 + MY)*K)), (int(430*s*K), int(36*s*K)), 0, 0, 360, 1, -1, cv2.LINE_AA)
    canvas *= (1 - 0.55*cv2.GaussianBlur(sh, (0, 0), 9*K)[..., None])
    def delta(b): return W[b][0] @ INV0[b]
    warp_mesh(canvas, TEX['tail'], MESH['tail']['P'], deform(MESH['tail'], W), MESH['tail']['tris'])
    over(canvas, LEGS, root); over(canvas, LEGS2, root)
    warp_mesh(canvas, TEX['body'], MESH['body']['P'], deform(MESH['body'], W), MESH['body']['tris'])
    for s_ in 'RL': warp_mesh(canvas, TEX['ear' + s_], MESH['ear' + s_]['P'], deform(MESH['ear' + s_], W), MESH['ear' + s_]['tris'])
    if bristle: over(canvas, BRISTLE, delta('head'))
    warp_mesh(canvas, TEX['head'], MESH['head']['P'], deform(MESH['head'], W), MESH['head']['tris'])
    over(canvas, face_tex(eyes, mouth), delta('head'))
    for img in (extras or []): over(canvas, img, delta('head'))
    for s_, palm in zip('RL', palms):
        k = 'arm' + s_
        warp_mesh(canvas, TEX[k + ('_palm' if palm else '')], MESH[k]['P'], deform(MESH[k], W), MESH[k]['tris'])
    return np.clip(canvas, 0, 255).astype(np.uint8)

def save_anim(name, frames_fn, n, fps=25, crop=(60, 1800, 120, 1420), size=(400, 0)):
    d = f'{OUT}/_f_{name}'; os.makedirs(d, exist_ok=True)
    y0, y1, x0, x1 = [int(v*K) for v in crop]
    w = size[0]; h = int(round(w*(y1 - y0)/(x1 - x0)))
    for i in range(n):
        img = frames_fn(i*1000/fps)
        cv2.imwrite(f'{d}/f_{i:04d}.png', cv2.resize(img[y0:y1, x0:x1], (w, h), interpolation=cv2.INTER_AREA))
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', f'{d}/f_%04d.png', '-c:v', 'libx264', '-preset', 'veryfast', '-pix_fmt', 'yuv420p', '-crf', '18', f'{OUT}/beom3d_{name}.mp4'])
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-framerate', str(fps), '-i', f'{d}/f_%04d.png', '-vf', 'scale=320:-1:flags=lanczos,split[a][b];[a]palettegen=max_colors=128[p];[b][p]paletteuse=dither=sierra2_4a', '-loop', '0', f'{OUT}/beom3d_{name}.gif'])

if __name__ == '__main__':
    import time
    for k in ('armL', 'armR'):
        cov = B.coverage(MESH[k]['P'] + SH, MESH[k]['tris'], TEXF[k][:, :, 3] > 30)
        print(k, len(MESH[k]['P']), 'verts', len(MESH[k]['tris']), 'tris', 'uncovered', cov)
    t0 = time.time(); img = frame({}); print('frame', round(time.time() - t0, 2))
    cv2.imwrite('/tmp/p3d_rest.png', cv2.resize(img[30:900, 60:710], (520, 696)))
    pose = {'armL': (-110, 1, 1), 'armLFore': (-35, 1, 1), 'armLPaw': (20, 1, 1), 'armR': (110, 1, 1), 'armRFore': (35, 1, 1), 'armRPaw': (-20, 1, 1)}
    img = frame(pose, eyes='Happy', mouth='Open', palms=(True, True))
    cv2.imwrite('/tmp/p3d_arms.png', cv2.resize(img[30:900, 60:710], (520, 696)))
