import sys, cv2, numpy as np; sys.path.insert(0,'.')
import anim_final as A, prev3d as P
name = sys.argv[1]; ts = [int(x) for x in sys.argv[2:]]
fn, dur = A.ANIMS[name]; row = []
for t in ts:
    d = fn(t); img = P.frame(d['pose'], root=d.get('root', np.eye(3)), eyes=d['eyes'], mouth=d['mouth'], palms=d.get('palms',(False,False)), lift=d.get('lift',0))
    c = img[0:900, 50:720]; c = cv2.resize(c, (268, 360), interpolation=cv2.INTER_AREA)
    cv2.putText(c, f'{t} ms', (8, 22), cv2.FONT_HERSHEY_SIMPLEX, 0.55, (200,200,220), 1, cv2.LINE_AA); row.append(c)
cv2.imwrite(f'/tmp/st_{name}.png', np.hstack(row))
