"""Run16: drawings A/B of the running body, built from the approved pose 02 (salto feliz) art.
Head, tail and face come from the official rig, so only the body + legs + arms are new pieces."""
import cv2, numpy as np, json, subprocess
from trace import NAMES, RGB
from layers import piece_paths, paths_svg
from posesplit import assign, labels

RIG_W, RIG_H = 1140, 1460
# placement of the pose-02 body inside the rig frame (svg px)
RUN_DY = -101            # standing is taller: the whole run figure (body, head, tail) sits 101 px higher so the feet touch the ground
DX, DY = -50, 16 + RUN_DY  # pose-02 body -> rig frame, fitted to the official head tilted HEAD_A
HEAD_A = -14             # head tilt that matches pose 02's neckline (A); B uses +14
NECK_X = 540             # B is A mirrored about this vertical line (the head pivot)

def head_mask_rig(a):
    G = json.load(open('rig_groups.json'))
    hdr = f'<svg xmlns="http://www.w3.org/2000/svg" width="{RIG_W}" height="{RIG_H+200}" viewBox="0 0 {RIG_W} {RIG_H+200}">'
    open('/tmp/hm.svg', 'w').write(hdr + f'<g transform="translate(0,{RUN_DY}) rotate({a},540,790)">' + G['Ear_R'] + G['Ear_L'] + G['Head'] + '</g></svg>')
    subprocess.run(['rsvg-convert', '/tmp/hm.svg', '-o', '/tmp/hm.png'])
    return cv2.imread('/tmp/hm.png', cv2.IMREAD_UNCHANGED)[:, :, 3] > 0

def body02():
    rgba = cv2.cvtColor(cv2.imread('poses_q/02_salto_feliz.png', cv2.IMREAD_UNCHANGED), cv2.COLOR_BGRA2RGBA)
    lbl, own = assign('02_salto_feliz', rgba)
    H, W = rgba.shape[:2]
    hs = np.zeros((H, W), bool)
    for k in ['Ear_L', 'Ear_R', 'Head', 'Eye_L', 'Eye_R', 'Nose', 'Mouth']: hs |= own[k]
    bd = np.zeros((H, W), bool)
    for k in ['Body', 'Leg_R', 'Leg_L', 'Arm_L', 'Arm_R']: bd |= own[k]
    arm = own['Arm_R'].copy()      # the raised arm goes in front of the head, as in pose 02
    # official head (tilted like pose 02's head) expressed in the pose-02 frame
    hm = head_mask_rig(HEAD_A)
    hm02 = np.zeros((H, W), bool)
    M = np.float32([[1, 0, -DX], [0, 1, -DY]])
    hm02 = cv2.warpAffine(hm.astype(np.uint8), M, (W, H), flags=cv2.INTER_NEAREST).astype(bool)
    # old-head bits that the polygon split gave to the body: inside the closed old-head silhouette
    closed = cv2.morphologyEx(hs.astype(np.uint8), cv2.MORPH_CLOSE, np.ones((41, 41), np.uint8)).astype(bool)
    bd &= ~(closed & ~cv2.dilate(hs.astype(np.uint8), np.ones((3, 3), np.uint8)).astype(bool) & (np.arange(H)[:, None] < 860)) | ~closed
    img = np.zeros((H, W, 4), np.uint8); img[bd] = rgba[bd]
    # neck fill: fur only where the official head covers it (eroded), near the body top
    under = cv2.erode(hm02.astype(np.uint8), np.ones((29, 29), np.uint8)).astype(bool)
    near = cv2.dilate(bd.astype(np.uint8), np.ones((181, 181), np.uint8)).astype(bool)
    neck = under & near & ~bd & (np.arange(H)[:, None] > 560)
    img[neck, :3] = RGB[NAMES.index('fur')]; img[neck, 3] = 255
    arm &= bd
    front = np.zeros_like(img); front[arm] = img[arm]
    # keep the arm's root also in the body drawing (covered by the front arm), so nothing opens at the shoulder
    return img, front

def to_rig(img, mirror=False):
    H, W = img.shape[:2]
    M = np.float32([[1, 0, DX], [0, 1, DY]])
    out = cv2.warpAffine(img, M, (RIG_W, RIG_H + 200), flags=cv2.INTER_NEAREST, borderValue=(0, 0, 0, 0))
    if mirror:
        # mirror about x = NECK_X
        M2 = np.float32([[-1, 0, 2 * NECK_X], [0, 1, 0]])
        out = cv2.warpAffine(out, M2, (RIG_W, RIG_H + 200), flags=cv2.INTER_NEAREST, borderValue=(0, 0, 0, 0))
    return out

def trace_group(img, gid):
    lbl = labels(img)
    ps = piece_paths(lbl, img[:, :, 3] > 0, grow=1)
    return f'<g id="{gid}">\n{paths_svg(ps)}\n</g>'

if __name__ == '__main__':
    b, fr = body02()
    A = to_rig(b); B = to_rig(b, mirror=True)
    Af = to_rig(fr); Bf = to_rig(fr, mirror=True)
    for nm, im in (('A', A), ('B', B)):
        ys, xs = np.nonzero(im[:, :, 3])
        print(nm, 'bbox', xs.min(), xs.max(), ys.min(), ys.max())
    ga = trace_group(A, 'Run_A'); gb = trace_group(B, 'Run_B')
    gaf = trace_group(Af, 'Run_A_arm'); gbf = trace_group(Bf, 'Run_B_arm')
    json.dump({'Run_A': ga, 'Run_B': gb, 'Run_A_arm': gaf, 'Run_B_arm': gbf}, open('run/run_groups.json', 'w'))
    hdr = f'<svg xmlns="http://www.w3.org/2000/svg" width="{RIG_W}" height="{RIG_H+200}" viewBox="0 0 {RIG_W} {RIG_H+200}">'
    for nm, gg in (('A', ga), ('B', gb)):
        open(f'run/run_{nm}.svg', 'w').write(hdr + gg + '</svg>')
        subprocess.run(['rsvg-convert', '-b', '#111B3D', '-w', '570', f'run/run_{nm}.svg', '-o', f'run/run_{nm}.png'])
    print(ga.count('<path'), gb.count('<path'))
