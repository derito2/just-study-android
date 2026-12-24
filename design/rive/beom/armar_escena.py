"""armar_escena.py [DESTINO.riv] : arma la escena de Games con los personajes nuevos y la publica (solo archivo local).
Trabaja en build/escena, una copia que git ignora: art/ no cambia. Los .rml de los personajes viven fuera del repo (PERSONAJES)."""
import os, pathlib, re, shutil, subprocess, sys
A = pathlib.Path(__file__).resolve().parent
CC = pathlib.Path(os.environ.get('PERSONAJES', pathlib.Path.home()/'Documents/JustStudyApp/design/rive/characters/claudeCode'))
D = A/'build/escena'

def cambia(s, viejo, nuevo, veces=1):
    assert s.count(viejo) == veces, (viejo, s.count(viejo)); return s.replace(viejo, nuevo)

def personaje(origen, prefijo, x):
    """El .rml de un personaje con sus ids en su propio espacio (0:N -> prefijo:N, menos 0:0, que es «ninguno») y como componente."""
    s = re.sub(r'(?<=["-])0:(?!0\b)(\d+)', rf'{prefijo}:\1', origen.read_text())
    return cambia(s, '<Artboard ', f'<Artboard isComponent="true" x="{x}" y="0" ')

def fogata(s):
    """Una sola fogata: no se mueve ni se apaga al dar vueltas Beom; solo cambia de orden, delante o detrás de Beom."""
    (D/'art/fire.rml').unlink(); (D/'art/fogata.rml').write_text(personaje(CC/'fogata-rachas-rive-v2/rig_16/art/fogata.rml', 40, 1500))
    s, n = re.subn(r'<NestedArtboard [^>]*name="fireFront".*?</NestedArtboard>', '', s); assert n == 1
    s = cambia(s, 'viewModelReferenceId="4:200"', 'viewModelReferenceId="40:100"'); s = cambia(s, 'propertyValue="4:201"', 'propertyValue="40:98"')
    s = cambia(s, 'artboardId="4:1"', 'artboardId="40:1"'); s = cambia(s, 'x="176" y="184"', 'x="16" y="4" scaleX="0.666667" scaleY="0.666667"')
    sm = '<NestedStateMachine animationId="40:2" name="fireSM" id="5:23"/>'; s = cambia(s, 'animationId="4:100"', 'animationId="40:2"')
    s = cambia(s, sm, sm+'<DrawRules drawTargetId="5:902" name="Orden" id="5:900"><DrawTarget drawableId="5:11" placementValue="before" name="Delante" id="5:901"/>'
                         '<DrawTarget drawableId="5:10" placementValue="after" name="Detras" id="5:902"/></DrawRules>')
    s, n = re.subn(r'\s*<KeyedObject objectId="5:13">.*?</KeyedObject>', '', s, flags=re.S); assert n == 4, n
    def orden(m):
        t = m[0].replace('5:16', '5:900').replace('property="opacity"', 'propertyKey="121"').replace('KeyFrameDouble', 'KeyFrameId')
        return re.sub(r'value="([01])"', lambda q: f'value="{"5:901" if q[1] == "1" else "5:902"}"', t)
    s, n = re.subn(r'<KeyedObject objectId="5:16">.*?</KeyedObject>', orden, s, flags=re.S); assert n == 4, n
    assert not re.search(r'"4:\d|"5:16"', s); return s

shutil.rmtree(D, ignore_errors=True); shutil.copytree(A, D, ignore=shutil.ignore_patterns('build', 'review', '*.svg', '*.py', '.DS_Store'))
for f in (D/'art').glob('*.rml'):                      # las texturas del Beom de hoy, dos carpetas más arriba
    t = f.read_text(); f.write_text(t.replace('"../characters/', '"../../../characters/')) if '"../characters/' in t else None
e = D/'art/scene.rml'; e.write_text(fogata(e.read_text()))
x = subprocess.run(['rive', str(D), '--publish'], capture_output=True, text=True); riv = D/'build/beom.riv'
print('\n'.join(l[-220:] for l in (x.stdout+x.stderr).splitlines() if 'published' in l or ' error ' in l or 'draw-target' in l)); print(riv.stat().st_size, 'bytes') if riv.exists() else None
if x.returncode: sys.exit(x.stdout[-3000:]+x.stderr[-3000:])
if len(sys.argv) > 1: shutil.copy(riv, sys.argv[1])
