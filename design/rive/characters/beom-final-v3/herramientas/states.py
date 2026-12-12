import subprocess, json
from rigsvg3 import build, PIV
def flame(s=1.0, x=950, y=975):
    def tear(h, w, col):
        d=(f'M{x},{y-h*s} C{x+w*0.55*s},{y-h*0.62*s} {x+w*0.5*s},{y-h*0.2*s} {x+w*0.5*s},{y-h*0.12*s} '
           f'C{x+w*0.5*s},{y+w*0.18*s} {x+w*0.26*s},{y+w*0.32*s} {x},{y+w*0.32*s} '
           f'C{x-w*0.26*s},{y+w*0.32*s} {x-w*0.5*s},{y+w*0.18*s} {x-w*0.5*s},{y-h*0.12*s} '
           f'C{x-w*0.5*s},{y-h*0.2*s} {x-w*0.55*s},{y-h*0.62*s} {x},{y-h*s}Z')
        return f'<path d="{d}" fill="{col}"/>'
    return '<g id="tailFlame_preview">'+tear(290,196,'#E5484D')+tear(210,148,'#FFD27A')+tear(130,98,'#FFFFFF')+'</g>'
VB=(-260,-300,1660,1900)
STATES=[
 ('Fire16In', 'Entrada: respingo, pelo erizado, se prende la cola', dict(eyes='Scared', mouth='O', show=['Bristle','Spark'], ears=(-22,22), head=(-4,0,0), y=70, squash=(0.96,1.05), tail=(-8,-6,-6,-4,-2), flame=flame(0.55), arm_R=(-25,10,0), arm_L=(25,-10,0))),
 ('Run16 A', 'Carrera, dibujo A (pie derecho abajo)', dict(run='A', eyes='Scared', mouth='Open', show=['Bristle','Dust','Speed_Lines'], ears=(-24,24), flame=flame(0.75), pupil=(6,-3))),
 ('Run16 B', 'Carrera, dibujo B (espejo de A)', dict(run='B', eyes='Scared', mouth='Open', show=['Bristle','Speed_Lines'], ears=(-24,24), flame=flame(0.7), y=60, squash=(0.96,1.05), tail=(0,8,10,12,14), pupil=(-5,4))),
 ('Soaked 1', 'Chapuzón (0,3 s): salpicadura, vapor', dict(eyes='Squeeze', mouth='Wobble', show=['Splash','Wet','Steam'], ears=(-20,20), squash=(1.1,0.9), flame=flame(0.3))),
 ('Soaked 2', 'Empapado (0,9 s): goteando y mareado', dict(eyes='Dazed', spin=40, mouth='Wobble', show=['Wet','Puddle','Smoke_Tail'], ears=(-32,32), head=(0,0,8))),
 ('Sooty', 'Tiznado: hollín y humo (≥ 1 s)', dict(eyes='Dazed', spin=120, mouth='Wobble', show=['Soot','Smoke_Tail','Smoke_Head','Puddle'], ears=(-12,12))),
 ('SootyRest', 'Tiznado en reposo (racha 0–2)', dict(eyes='Happy', mouth='Wobble', show=['Soot','Smoke_Tail'], ears=(-8,8), head=(-3,0,0))),
 ('ShakeOff', 'Se sacude (racha 3): vuela el hollín', dict(eyes='Squeeze', mouth='Smile', show=['Soot','Soot_Flecks','Soot_Puff'], head=(-10,0,0), ears=(-14,24), tail=(10,12,10,8,6), squash=(1.05,0.95))),
]
if __name__=='__main__':
    import sys
    from PIL import Image, ImageDraw, ImageFont
    ims=[]
    for i,(k,cap,p) in enumerate(STATES):
        p=dict(p); p['viewbox']=VB
        svg=build(p)
        open(f'run/st_{i}.svg','w').write(svg)
        subprocess.run(['rsvg-convert','-b','#111B3D','-w','420',f'run/st_{i}.svg','-o',f'run/st_{i}.png'])
        ims.append(Image.open(f'run/st_{i}.png'))
    W,H=ims[0].size; o=Image.new('RGB',(W*4,H*2),(17,27,61))
    for i,im in enumerate(ims): o.paste(im,((i%4)*W,(i//4)*H))
    d=ImageDraw.Draw(o)
    for i,(k,cap,p) in enumerate(STATES): d.text(((i%4)*W+12,(i//4)*H+10),k,fill=(220,230,255))
    o.save('run/states.png')
