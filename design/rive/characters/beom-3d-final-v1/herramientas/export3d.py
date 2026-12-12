"""Exports the final 3D Beom mesh kit: bones (spine, ears, tail + new arm chains), meshes with UVs and weights
(tail, body, head, ears, and the new rubber-hose arms) matched to the 3D textures in out/tex (0.6x)."""
import json, math, os, sys, shutil
import numpy as np, cv2
sys.path.insert(0, '/home/claude/b3d2'); sys.path.insert(0, '/home/claude/calco/mesh')
import prev3d as P
from mesh_export import pack
B = P.B
OUTD = '/home/claude/b3d2/final'; os.makedirs(f'{OUTD}/texturas', exist_ok=True)
r2 = lambda v: round(float(v), 2)
PL = json.load(open('/home/claude/b3d2/out/placement.json'))
TEXNAME = dict(tail='Tail', body='Body', head='Head', earL='Ear_L', earR='Ear_R', armL='Arm_L', armR='Arm_R')
SAME_MESH = dict(armL=['Arm_L_palm'], armR=['Arm_R_palm'], tail=[], head=[], body=[], earL=[], earR=[])
RS = 0.6

def pad_arm(name, need):
    """grow an arm texture box (both scales) so every mesh vertex lies inside it"""
    r = PL[name]['rig_px']; x0, y0, x1, y1 = r['x'], r['y'], r['x'] + r['width'], r['y'] + r['height']
    nx0, ny0 = min(x0, int(math.floor(need[0])) - 2), min(y0, int(math.floor(need[1])) - 2)
    nx1, ny1 = max(x1, int(math.ceil(need[2])) + 2), max(y1, int(math.ceil(need[3])) + 2)
    if (nx0, ny0, nx1, ny1) == (x0, y0, x1, y1): return False
    for d, s in (('tex1x', 1.0), ('tex', RS)):
        img = cv2.imread(f'/home/claude/b3d2/out/{d}/{name}.png', cv2.IMREAD_UNCHANGED)
        W, H = int(round((nx1 - nx0)*s)), int(round((ny1 - ny0)*s))
        c = np.zeros((H, W, 4), np.uint8); ox, oy = int(round((x0 - nx0)*s)), int(round((y0 - ny0)*s))
        c[oy:oy + img.shape[0], ox:ox + img.shape[1]] = img[:H - oy, :W - ox]
        cv2.imwrite(f'/home/claude/b3d2/out/{d}/{name}.png', c)
    PL[name]['rig_px'] = dict(x=nx0, y=ny0, width=nx1 - nx0, height=ny1 - ny0)
    PL[name]['texture_px'] = [int(round((nx1 - nx0)*RS)), int(round((ny1 - ny0)*RS))]
    return True

def main():
    # arms: make sure the texture box holds the whole mesh (same box for the palm variant)
    for key in P.MESH:
        Pm = P.MESH[key]['P']; need = (Pm[:, 0].min(), Pm[:, 1].min(), Pm[:, 0].max(), Pm[:, 1].max())
        for nm in [TEXNAME[key]] + SAME_MESH[key]:
            if pad_arm(nm, need): print('padded', nm, PL[nm]['rig_px'])
    json.dump(PL, open('/home/claude/b3d2/out/placement.json', 'w'), indent=1)
    W0 = B.worlds(P.BONES)
    bones = []
    for name, parent, start, ang, ln in P.BONES:
        m, _ = W0[name]; s = m @ np.array([0, 0, 1]); e = m @ np.array([ln, 0, 1])
        b = dict(name=name, parent=parent, type='RootBone' if start is not None else 'Bone', length=r2(ln),
                 rest_world=dict(start=[r2(s[0]), r2(s[1])], end=[r2(e[0]), r2(e[1])], angle_deg=r2(math.degrees(math.atan2(e[1] - s[1], e[0] - s[0])))))
        if start is not None: b['start_rig_px'] = [r2(start[0]), r2(start[1])]; b['angle_deg_world'] = r2(ang)
        else: b['rotation_deg_rel'] = r2(ang)
        bones.append(b)
    names = [b[0] for b in P.BONES]
    meshes = {}; bad = 0
    for key, m in P.MESH.items():
        tn = TEXNAME[key]; r = PL[tn]['rig_px']; x0, y0, tw, th = r['x'], r['y'], r['width'], r['height']
        order = sorted({b for w in m['W'] for b in w}, key=names.index)
        verts = []
        for i, (p, w) in enumerate(zip(m['P'], m['W'])):
            u, v = (p[0] - x0)/tw, (p[1] - y0)/th
            if not (-1e-3 <= u <= 1.001 and -1e-3 <= v <= 1.001): bad += 1
            tot = sum(w.values()); w = {k: x/tot for k, x in w.items()}
            pi, pv = pack(w, order)
            verts.append(dict(i=i, x=r2(p[0]), y=r2(p[1]), tex06_x=r2((p[0] - x0)*RS), tex06_y=r2((p[1] - y0)*RS), u=round(u, 5), v=round(v, 5),
                              weights={k: round(x, 3) for k, x in w.items()}, rive_indices=pi, rive_values=pv))
        meshes[key] = dict(texture=f'texturas/{tn}.png', same_mesh_textures=[f'texturas/{n}.png' for n in SAME_MESH[key]],
                           texture_rig_px=r, texture_px=PL[tn]['texture_px'], scale_in_art=round(1/RS, 4),
                           tendons=order, vertices=verts, triangles=[[int(a), int(b), int(c)] for a, b, c in m['tris']])
    print('vertices outside their texture:', bad)
    J = dict(about='Beom 3D final (Fase 20C). Coordenadas x/y en px del rig oficial v3 (pies en 540,1368). Texturas al 0,6x: '
                   'tex06_x/tex06_y = posición dentro de la textura reducida; u/v = 0..1. Escala del nodo imagen en `art`: 1,6667. '
                   'Pesos: suman 1; rive_indices/rive_values = 4 bytes (índice de tendón desde 1, peso 0-255). Comprobar con `rive schema` (Mesh, MeshVertex, Weight, Tendon).',
             bones=bones, meshes=meshes,
             arms=dict(note='Brazos de goma: una tira de malla de hombro a pata, con pesos repartidos chest → arm → armFore → armPaw. '
                            'El hombro queda pegado al pecho (peso de chest arriba), así que el brazo no se despega al subirlo.',
                       chain=['armL → armLFore → armLPaw', 'armR → armRFore → armRPaw'], parent='chest',
                       palm_swap='Arm_X_palm usa la MISMA malla: se cambia la imagen (u opacidad) cuando el hombro pasa de 60°.'),
             limits_deg=dict(spine_total=8, head=12, headTop=6, headTop_scale=[0.94, 1.06], ear2=25, tail_per_bone=12,
                             shoulder_out=165, elbow=80, paw=60))
    json.dump(J, open(f'{OUTD}/beom3d_mallas.json', 'w'), indent=1, ensure_ascii=False)
    shutil.copy('/home/claude/b3d2/out/placement.json', f'{OUTD}/colocacion.json')
    for f in os.listdir('/home/claude/b3d2/out/tex'): shutil.copy(f'/home/claude/b3d2/out/tex/{f}', f'{OUTD}/texturas/{f}')
    # wireframe sheet over the 3D rest pose
    canvas = P.BG.copy()
    img = P.frame({})
    canvas = cv2.resize(img, (P.CW, P.CH), interpolation=cv2.INTER_LINEAR).astype(np.uint8)
    cols = dict(tail=(80, 200, 255), body=(120, 255, 120), head=(255, 200, 90), earL=(255, 120, 220), earR=(255, 120, 220), armL=(90, 140, 255), armR=(90, 140, 255))
    for k, m in P.MESH.items():
        for tr in m['tris']: cv2.polylines(canvas, [np.round(m['P'][tr] + P.SH).astype(np.int32)], True, cols[k], 2, cv2.LINE_AA)
        for p in m['P']: cv2.circle(canvas, (int(p[0] + P.MX), int(p[1] + P.MY)), 5, (255, 255, 255), -1, cv2.LINE_AA)
    for b in bones:
        s = np.array(b['rest_world']['start']) + P.SH; e = np.array(b['rest_world']['end']) + P.SH; d = e - s; L = np.linalg.norm(d); n = np.array([-d[1], d[0]])/L*12
        poly = np.array([s, s + d*0.18 + n, e, s + d*0.18 - n]).astype(np.int32)
        cv2.fillConvexPoly(canvas, poly, (255, 255, 255), cv2.LINE_AA); cv2.polylines(canvas, [poly], True, (40, 20, 10), 2, cv2.LINE_AA)
    cv2.imwrite(f'{OUTD}/mallas_y_huesos_3d.png', cv2.resize(canvas[60:1800, 100:1440], (1005, 1305), interpolation=cv2.INTER_AREA))
    nv = sum(len(m['vertices']) for m in meshes.values()); nt = sum(len(m['triangles']) for m in meshes.values())
    print('bones', len(bones), 'meshes', len(meshes), 'verts', nv, 'tris', nt)

if __name__ == '__main__':
    main()
