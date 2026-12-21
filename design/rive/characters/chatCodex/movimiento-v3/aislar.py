from pathlib import Path
import os,xml.etree.ElementTree as E
os.chdir(Path(__file__).resolve().parent)
src=Path('../movimiento-v2/rig')
r=E.parse(src/'art/beom.rml')
a=r.getroot()[0]
# Isolate the sibling by hiding only the spine. All original animations and bindings survive.
a.find(".//*[@name='Spine']").set('opacity','0')
for tag,color in [('negro','000000'),('blanco','FFFFFF')]:
 d=Path('control')/tag
 (d/'art').mkdir(parents=True,exist_ok=True)
 (d/'rive.yaml').write_bytes((src/'rive.yaml').read_bytes())
 bg=E.fromstring(f'<Shape x="1000" y="1215" name="Fondo"><Rectangle width="2000" height="2430" originX=".5" originY=".5" name="R"/><Fill name="F"><SolidColor colorValue="FF{color}" name="Color"/></Fill></Shape>')
 a.insert(2,bg)
 r.write(d/'art/beom.rml',encoding='unicode')
 a.remove(bg)
 (d/'frames.txt').write_text(''.join(f'advance 1\nscreenshot pruebas/{tag}/{i:03}.png\n' for i in range(60)))
