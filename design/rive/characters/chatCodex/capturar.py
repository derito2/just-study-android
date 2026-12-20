"""Prepare a navy review scene from the verified transparent artboard and write Rive commands."""
from pathlib import Path
import os,xml.etree.ElementTree as E
os.chdir(Path(__file__).resolve().parent)
dst=Path('pruebas/visor')
(dst/'art').mkdir(parents=True,exist_ok=True)
(dst/'rive.yaml').write_text(Path('rig/rive.yaml').read_text())
r=E.parse('rig/art/beom.rml')
ab=r.getroot()[0]
ab.insert(2,E.fromstring('<Shape x="1000" y="2354" name="Suelo"><Ellipse originX="0.5" originY="0.5" width="1220" height="71" name="Sombra"/><Fill name="Fill"><SolidColor colorValue="FF09132E" name="Color"/></Fill></Shape>'))
ab.insert(3,E.fromstring('<Shape x="1000" y="1215" name="Fondo"><Rectangle originX="0.5" originY="0.5" width="2000" height="2430" name="Marino"/><Fill name="Fill"><SolidColor colorValue="FF101A38" name="Color"/></Fill></Shape>'))
r.write(dst/'art/beom.rml',encoding='unicode')
def save(name,commands):Path('pruebas/'+name+'.txt').write_text('\n'.join(commands)+'\n')
cmd=[]
for f in range(310):
 cmd+=['data happy=true' if f==149 else 'advance 1',f'screenshot pruebas/tomas/{f:03}.png']
save('video',cmd)
cmd=[]
for i,delay in enumerate([110,15,169]):
 cmd+=['advance '+str(delay),f'screenshot pruebas/idle{i}.png','data happy=true','advance 42',f'screenshot pruebas/salto{i}.png','data happy=true','advance 100',f'screenshot pruebas/vuelta{i}.png']
save('repetir',cmd)
