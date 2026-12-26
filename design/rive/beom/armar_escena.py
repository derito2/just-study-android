"""armar_escena.py [DESTINO.riv] : arma la escena de Games con los personajes nuevos y la publica (solo archivo local).
Trabaja en build/escena, una copia que git ignora: art/ no cambia. Los .rml de los personajes viven fuera del repo (PERSONAJES)."""
import os, pathlib, re, shutil, subprocess, sys
A = pathlib.Path(__file__).resolve().parent
CC = pathlib.Path(os.environ.get('PERSONAJES', pathlib.Path.home()/'Documents/JustStudyApp/design/rive/characters/claudeCode'))
D = A/'build/escena'

def cambia(s, viejo, nuevo, veces=1):
    assert s.count(viejo) == veces, (viejo, s.count(viejo)); return s.replace(viejo, nuevo)

def personaje(origen, prefijo, sitio):
    """El .rml de un personaje con sus ids en su propio espacio (0:N -> prefijo:N, menos 0:0, que es «ninguno») y sus artboards como componentes."""
    s = re.sub(r'(?<=["-])0:(?!0\b)(\d+)', rf'{prefijo}:\1', origen.read_text())
    assert '<Artboard ' in s; return s.replace('<Artboard ', f'<Artboard isComponent="true" {sitio} ')

def fogata(s):
    """Una sola fogata: no se mueve ni se apaga al dar vueltas Beom; solo cambia de orden, delante o detrás de Beom."""
    (D/'art/fire.rml').unlink(); (D/'art/fogata.rml').write_text(personaje(CC/'fogata-rachas-rive-v2/rig_16/art/fogata.rml', 40, 'x="1500" y="0"'))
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

def deung(s):
    """Deung y su agua: dos artboards con la misma instancia. El agua no gira con él y va justo delante; en la vuelta de la 15 baja detrás de
    Beom mientras él pasa por delante de la fogata. En la 16, la fogata de delante también los tapa a los dos."""
    (D/'art/deung.rml').write_text(personaje(CC/'deung-rive-v3/rig/art/deung.rml', 41, 'y="3000"'))
    s = cambia(s, 'viewModelReferenceId="2:200"', 'viewModelReferenceId="41:100"'); s = cambia(s, 'propertyValue="2:201"', 'propertyValue="41:98"')
    s = cambia(s, 'artboardId="2:1"', 'artboardId="41:1"'); s, n = re.subn(r'animationId="2:\d+"', 'animationId="41:2"', s); assert n == 1 and not re.search(r'["-]2:\d', s)
    agua = ('<NestedArtboard artboardId="41:50" dataBindPathIds="5:200-5:211" x="0" y="0" name="deungAgua" id="5:910"><NestedStateMachine animationId="41:52" name="aguaSM" id="5:911"/>'
            '<DrawRules drawTargetId="5:913" name="OrdenAgua" id="5:912"><DrawTarget drawableId="5:11" placementValue="before" name="AguaDelante" id="5:913"/>'
            '<DrawTarget drawableId="5:10" placementValue="after" name="AguaDetras" id="5:914"/></DrawRules></NestedArtboard>')
    i = s.index('<NestedArtboard artboardId="41:1"'); s = s[:i]+agua+s[i:]
    fin = '</NestedArtboard>'; i = s.index(fin, s.index('<NestedArtboard artboardId="40:1"'))+len(fin)      # la fogata de detrás se cuelga de «Suelo», para no empatar con el agua
    s = s[:i]+'<Shape name="Suelo" id="5:920" opacity="0"><Rectangle width="1" height="1"/><Fill><SolidColor colorValue="FF000000"/></Fill></Shape>'+s[i:]
    s = cambia(s, '<DrawTarget drawableId="5:10" placementValue="after" name="Detras" id="5:902"/>', '<DrawTarget drawableId="5:920" placementValue="before" name="Detras" id="5:902"/>'
               '<DrawTarget drawableId="5:910" placementValue="before" name="DelanteDeTodo" id="5:903"/>')
    for a, ks in {'5:40': [(0, 913)], '5:41': [(0, 914), (48, 913), (95, 914)], '5:42': [(0, 913)], '5:43': [(0, 913)]}.items():      # DepthNone, Lap15, Pre16, Lap16
        i = re.search(rf'<LinearAnimation [^>]*id="{a}"', s).start(); j = s.index('</LinearAnimation>', i); t = s[i:j]
        claves = ''.join(f'<KeyFrameId value="5:{o}" frame="{f}"/>' for f, o in ks)
        s = s[:i]+(t if a == '5:41' else t.replace('"5:901"', '"5:903"'))+f'<KeyedObject objectId="5:912"><KeyedProperty propertyKey="121">{claves}</KeyedProperty></KeyedObject>'+s[j:]
    return s

BAJA = 36       # Beom pisa dentro de la franja oscura del suelo, a la altura de las piedras de la fogata (elegido por el dueño)

def beom(s):
    """Beom con las rachas 14, 15 y 16 nuevas. Va siempre delante de la fogata, y cinco números suyos le dicen a Deung cuándo le toca."""
    for f in (CC/'beom-escena-v2/rig/art').glob('*.rml'):
        if f.name != 'palette.rml': shutil.copy(f, D/'art')
    s = cambia(s, 'x="400" y="194" name="beom"', f'x="400" y="{194+BAJA}" name="beom"')
    i = s.index('id="5:110">')+len('id="5:110">'); s = s[:i]+s[s.index('</AnimationState>', i):]      # la capa de profundidad se queda en su primer estado
    suyos, de_deung = ((D/'art'/f).read_text() for f in ('beom.rml', 'deung.rml'))
    def ident(t, n): return next(re.search(r' id="([\d:]+)"', e)[1] for e in re.findall(r'<ViewModelPropertyNumber [^>]*>', t) if f'name="{n}"' in e)
    puente = ''.join(f'<Node name="p_{n}" y="-900" id="5:{930+k}"><DataBindContext sourcePathIds="5:200-5:210-{ident(suyos, n)}" propertyKey="13"/>'
                     f'<DataBindContext sourcePathIds="5:200-5:211-{ident(de_deung, n)}" propertyKey="13" direction="true"/></Node>'
                     for k, n in enumerate(('quema', 'chispa14', 'sale16', 'vuelta16', 'agua')))
    k = s.index('<StateMachine name="Scene"'); return s[:k]+puente+s[k:]

shutil.rmtree(D, ignore_errors=True); shutil.copytree(A, D, ignore=shutil.ignore_patterns('build', 'review', '*.svg', '*.py', '.DS_Store'))
for f in (D/'art').glob('*.rml'):                      # las texturas del Beom de hoy, dos carpetas más arriba
    t = f.read_text(); f.write_text(t.replace('"../characters/', '"../../../characters/')) if '"../characters/' in t else None
e = D/'art/scene.rml'; e.write_text(beom(deung(fogata(e.read_text()))))
x = subprocess.run(['rive', str(D), '--publish'], capture_output=True, text=True); riv = D/'build/beom.riv'
print('\n'.join(l[-220:] for l in (x.stdout+x.stderr).splitlines() if 'published' in l or ' error ' in l or 'draw-target' in l)); print(riv.stat().st_size, 'bytes') if riv.exists() else None
if x.returncode: sys.exit(x.stdout[-3000:]+x.stderr[-3000:])
if len(sys.argv) > 1: shutil.copy(riv, sys.argv[1])
