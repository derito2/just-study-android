import sys, cv2, numpy as np; sys.path.insert(0,'.')
import prev3d as P, anim_final as A
from PIL import Image, ImageDraw, ImageFont
FONT = '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
import os
if not os.path.exists(FONT):
    import glob; FONT = (glob.glob('/usr/share/fonts/**/*.ttf', recursive=True) or [None])[0]
EXP = [('Open','Smile','Normal'),('Happy','Open','Feliz'),('Shut','Smile','Parpadeo'),('Wide','O','Sorpresa'),('Squeeze','Wobble','¡Ay!'),
       ('Sleepy','Small','Sueño'),('Angry','Pout','Enojo'),('Smug','Smirk','Pícaro'),('Focus','Flat','Concentrado'),('Wink','Smile','Guiño'),
       ('LookUp','Flat','Pensando'),('Confused','Wobble','Confundido'),('Worried','Wobble','Preocupado'),('Scared','Open','Asustado'),('Dazed','Wobble','Mareado')]
BG = (17, 27, 61)
def label(img, text, sub):
    im = Image.fromarray(cv2.cvtColor(img, cv2.COLOR_BGR2RGB)); d = ImageDraw.Draw(im)
    f1 = ImageFont.truetype(FONT, 22); f2 = ImageFont.truetype(FONT, 14)
    w = im.width; d.text((w//2, im.height - 44), text, fill=(235, 240, 255), font=f1, anchor='mm'); d.text((w//2, im.height - 18), sub, fill=(140, 160, 205), font=f2, anchor='mm')
    return cv2.cvtColor(np.array(im), cv2.COLOR_RGB2BGR)
cells = []
for e, m, name in EXP:
    img = P.frame({}, eyes=e, mouth=m)[150:560, 125:610]
    img = cv2.resize(img, (330, 279), interpolation=cv2.INTER_AREA)
    cell = np.zeros((345, 330, 3), np.uint8); cell[:] = BG[::-1]; cell[:279] = img
    cells.append(label(cell, name, f'Eyes_{e} · Mouth_{m}'))
rows = [np.hstack(cells[i:i+5]) for i in range(0, 15, 5)]
cv2.imwrite('/home/claude/b3d2/anim/beom3d_expresiones.png', np.vstack(rows))
# key poses
POSES = [('reposo', 0, 'Reposo'), ('acierto', 180, 'Anticipación'), ('acierto', 460, 'Brazos arriba'), ('acierto', 680, 'Aterrizaje'),
         ('fallo', 90, 'Susto'), ('fallo', 1300, 'Desinflado'), ('fallo', 2400, 'Señalar'), ('baile_victoria', 350, 'Baile'),
         ('pensar', 1000, 'Pensar'), ('dormir', 1700, 'Dormir')]
cells = []
for n, t, name in POSES:
    fn, _ = A.ANIMS[n]; d = fn(t)
    img = P.frame(d['pose'], root=d.get('root', np.eye(3)), eyes=d['eyes'], mouth=d['mouth'], palms=d.get('palms', (False, False)), lift=d.get('lift', 0))[0:880, 50:720]
    img = cv2.resize(img, (300, 394), interpolation=cv2.INTER_AREA)
    cell = np.zeros((450, 300, 3), np.uint8); cell[:] = BG[::-1]; cell[:394] = img
    cells.append(label(cell, name, f'{n} · {t} ms'))
run = cv2.imread('/home/claude/b3d2/anim/_f_racha16/f_0004.png'); run = cv2.resize(run, (300, 300))
cell = np.zeros((450, 300, 3), np.uint8); cell[:] = BG[::-1]; cell[60:360] = run; cells.append(label(cell, 'Racha 16', 'carrera en llamas'))
cell = np.zeros((450, 300, 3), np.uint8); cell[:] = BG[::-1]; cells.append(cell)
rows = [np.hstack(cells[i:i+6]) for i in range(0, 12, 6)]
cv2.imwrite('/home/claude/b3d2/anim/beom3d_poses.png', np.vstack(rows))
print('ok')
