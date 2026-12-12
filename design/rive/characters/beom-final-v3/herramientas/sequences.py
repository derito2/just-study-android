"""Key-frame strips for the special animations (what Rive must reproduce)."""
import subprocess, os, math
from PIL import Image, ImageDraw, ImageFont
from rigsvg3 import build
from states import flame
VB = (-300, -360, 1740, 1900)
FONT = ImageFont.truetype('/usr/share/fonts/opentype/inter/Inter-Medium.otf', 22)
FONT_S = ImageFont.truetype('/usr/share/fonts/opentype/inter/Inter-Regular.otf', 18)
os.makedirs('run/seq', exist_ok=True)

def frame(p, path, w=300):
    p = dict(p); p['viewbox'] = VB
    open(path.replace('.png', '.svg'), 'w').write(build(p))
    subprocess.run(['rsvg-convert', '-b', '#111B3D', '-w', str(w), path.replace('.png', '.svg'), '-o', path])

def strip(name, frames, title):
    ims = []
    for i, (t, cap, p) in enumerate(frames):
        fp = f'run/seq/{name}_{i}.png'; frame(p, fp); ims.append((t, cap, Image.open(fp)))
    W, H = ims[0][2].size
    o = Image.new('RGB', (W*len(ims), H + 64), (17, 27, 61)); d = ImageDraw.Draw(o)
    for i, (t, cap, im) in enumerate(ims):
        o.paste(im, (i*W, 0))
        d.text((i*W + 14, H + 6), t, font=FONT, fill=(255, 210, 122))
        d.text((i*W + 14, H + 34), cap, font=FONT_S, fill=(205, 215, 245))
    o.save(f'run/seq/{name}.png'); return o

TAIL_RUN_AMP = (4, 6, 8, 10, 12)
def tail_wave(t, period, amp, lag=45):
    return tuple(a*math.sin(2*math.pi*(t - k*lag)/period) for k, a in enumerate(amp))

def run_frames():
    F = []
    keys = [(0, 'A', 'contacto', (1.06, 0.94), 0, -0, 1.0), (40, 'A', 'impulso', (1, 1), 45, 2, 0.95), (75, 'A', 'arriba', (0.96, 1.05), 95, 4, 1.1),
            (110, 'A', 'cae', (1, 1), 50, 4, 0.9), (150, 'B', 'contacto', (1.06, 0.94), 0, 0, 1.05), (190, 'B', 'impulso', (1, 1), 45, -2, 0.92),
            (225, 'B', 'arriba', (0.96, 1.05), 95, -4, 1.12), (260, 'B', 'cae', (1, 1), 50, -4, 0.9)]
    for t, ab, cap, sq, y, hx, fl in keys:
        dust = {'Dust_3': 0}
        if ab == 'A': dust.update({'Dust_1': 0, 'Dust_2': (1 if t == 0 else (0.5 if t == 40 else 0), f'translate({-30 if t else 0},0)')})
        else: dust.update({'Dust_2': 0, 'Dust_1': (1 if t == 150 else (0.5 if t == 190 else 0), f'translate({-30 if t > 150 else 0},0)')})
        F.append((f'{t} ms', f'{ab} · {cap}', dict(run=ab, eyes='Scared', mouth='Open', show=['Bristle', 'Dust', 'Speed_Lines'], ears=(-22 - hx, 22 + hx),
                  head=(hx, 0, 0), y=y, squash=sq, tail=tail_wave(t, 300, TAIL_RUN_AMP), flame=flame(0.75*fl), pupil=((t % 50) / 8 - 3, (t % 30) / 6 - 2), ids=dust)))
    return strip('run16', F, 'Run16')

def fire16in():
    F = [('0 ms', 'racha 15: contento', dict(eyes='Happy', mouth='Smile', tail=(4, 6, 8, 6, 4))),
         ('100 ms', 'la chispa toca la punta', dict(eyes='Open', mouth='Smile', show=['Spark'], tail=(4, 6, 8, 6, 4), look=(14, 6))),
         ('170 ms', '¡respingo! ojos, boca O', dict(eyes='Scared', mouth='O', show=['Bristle'], ids={'Bristle_Head': 0.6, 'Bristle_Body': 0.6}, squash=(1.08, 0.92), ears=(-14, 14), tail=(-10, -10, -8, -6, -4), flame=flame(0.25), head=(-4, 0, 0))),
         ('330 ms', 'salta, pelo erizado', dict(eyes='Scared', mouth='O', show=['Bristle'], ears=(-24, 24), y=130, squash=(0.94, 1.07), tail=(-6, -10, -12, -10, -6), flame=flame(0.6), head=(4, 0, 0), arm_R=(-40, 20, 0), arm_L=(40, -20, 0))),
         ('450 ms', 'en el aire: dibujo A', dict(run='A', eyes='Scared', mouth='Open', show=['Bristle'], ears=(-24, 24), y=110, flame=flame(0.7))),
         ('600 ms', 'cae y empieza Run16', dict(run='A', eyes='Scared', mouth='Open', show=['Bristle', 'Dust'], ids={'Dust_1': 0, 'Dust_3': 0}, squash=(1.06, 0.94), ears=(-24, 24), flame=flame(0.75)))]
    return strip('fire16in', F, 'Fire16In')

def soaked():
    F = [('0 ms', 'se para, asustado', dict(eyes='Scared', mouth='Wobble', show=['Bristle'], ears=(-20, 20), flame=flame(0.7))),
         ('250 ms', '¡splash! encima', dict(eyes='Squeeze', mouth='Wobble', show=['Splash', 'Bristle'], ids={'Bristle_Head': 0.5, 'Bristle_Body': 0.5}, squash=(1.12, 0.88), ears=(-14, 14), flame=flame(0.6))),
         ('420 ms', 'se apaga: vapor', dict(eyes='Squeeze', mouth='Wobble', show=['Wet', 'Steam'], squash=(1.04, 0.96), ears=(-26, 26), flame=flame(0.15))),
         ('700 ms', 'empapado, gotea', dict(eyes='Squeeze', mouth='Wobble', show=['Wet', 'Puddle', 'Smoke_Tail'], ids={'Steam': 0.4}, ears=(-32, 32), head=(0, 0, 8))),
         ('950 ms', 'mareado; sale el hollín', dict(eyes='Dazed', spin=60, mouth='Wobble', show=['Wet', 'Puddle', 'Smoke_Tail', 'Soot'], ids={'Soot_Head': 0.5, 'Soot_Body': 0.5, 'Singed': 0.5, 'Soot_Tail': 0.5}, ears=(-32, 32), head=(0, 0, 8))),
         ('1800 ms', 'tiznado y mareado', dict(eyes='Dazed', spin=200, mouth='Wobble', show=['Soot', 'Smoke_Tail', 'Smoke_Head', 'Puddle'], ids={'Puddle': 0.4}, ears=(-12, 12)))]
    return strip('soaked', F, 'Soaked')

def sooty_shake():
    F = [('Sooty 0 s', 'mareado, humo', dict(eyes='Dazed', spin=0, mouth='Wobble', show=['Soot', 'Smoke_Tail', 'Smoke_Head'], ears=(-12, 12))),
         ('Sooty 1,8 s', 'se recupera: sonrisa', dict(eyes='Happy', mouth='Wobble', show=['Soot', 'Smoke_Tail'], ids={'Smoke_Tail': 0.5}, ears=(-8, 8), head=(-3, 0, 0))),
         ('SootyRest', 'bucle 4 s (racha 0–2)', dict(eyes='Open', mouth='Wobble', show=['Soot', 'Smoke_Head'], ids={'Smoke_Head': 0.6}, ears=(-8, 8))),
         ('ShakeOff 0 ms', 'aprieta los ojos', dict(eyes='Squeeze', mouth='Wobble', show=['Soot'], squash=(1.06, 0.94), ears=(-10, 10))),
         ('ShakeOff 130 ms', 'sacude: −10°', dict(eyes='Squeeze', mouth='Smile', show=['Soot', 'Soot_Flecks', 'Soot_Puff'], ids={'Soot_Flecks': 0.9}, head=(-10, 0, 0), ears=(-12, 26), tail=(12, 14, 12, 10, 8))),
         ('ShakeOff 260 ms', '+8°, vuela el hollín', dict(eyes='Squeeze', mouth='Smile', show=['Soot', 'Soot_Flecks', 'Soot_Puff'], ids={'Soot_Head': 0.5, 'Soot_Body': 0.5, 'Singed': 0.4, 'Soot_Tail': 0.5, 'Soot_Flecks': 0.6}, head=(8, 0, 0), ears=(-24, 10), tail=(-10, -12, -10, -8, -6))),
         ('ShakeOff 670 ms', 'limpio y feliz', dict(eyes='Happy', mouth='Smile', show=['Soot_Puff'], ids={'Soot_Puff': 0.25}, extras=['sparkles']))]
    return strip('sooty_shake', F, 'Sooty / ShakeOff')

if __name__ == '__main__':
    for fn in (run_frames, fire16in, soaked, sooty_shake): fn(); print(fn.__name__)
