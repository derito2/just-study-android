"""armar_escena.py [DESTINO.riv] : arma la escena de Games con los personajes nuevos y la publica (solo archivo local).
Trabaja en build/escena, una copia que git ignora: art/ no cambia. Los .rml de los personajes viven fuera del repo (PERSONAJES)."""
import copy, json, os, pathlib, re, shutil, subprocess, sys
import xml.etree.ElementTree as E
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
    shutil.copy(CC/'beom-movimiento-v1/rig-B1/art/posturas.rml', D/'art')      # el salto del acierto, con huesos (D0227)
    s = cambia(s, 'x="400" y="194" name="beom"', f'x="400" y="{194+BAJA}" name="beom"')
    i = s.index('id="5:110">')+len('id="5:110">'); s = s[:i]+s[s.index('</AnimationState>', i):]      # la capa de profundidad se queda en su primer estado
    suyos, de_deung = ((D/'art'/f).read_text() for f in ('beom.rml', 'deung.rml'))
    def ident(t, n): return next(re.search(r' id="([\d:]+)"', e)[1] for e in re.findall(r'<ViewModelPropertyNumber [^>]*>', t) if f'name="{n}"' in e)
    puente = ''.join(f'<Node name="p_{n}" y="-900" id="5:{930+k}"><DataBindContext sourcePathIds="5:200-5:210-{ident(suyos, n)}" propertyKey="13"/>'
                     f'<DataBindContext sourcePathIds="5:200-5:211-{ident(de_deung, n)}" propertyKey="13" direction="true"/></Node>'
                     for k, n in enumerate(('quema', 'chispa14', 'sale16', 'vuelta16', 'agua')))
    k = s.index('<StateMachine name="Scene"'); return s[:k]+puente+s[k:]

SUBE, HONDO, CIUDAD, REPOSO = 24, 540, 330, (304*4, 60*4)     # cuadros que tardan en salir; cuánto se esconden los edificios y la ciudad; dónde descansa Deung con ellos

def sub(p, tag, **k): return E.SubElement(p, tag, **{a: str(v) for a, v in k.items()})
def lee(f): return E.parse(D/'art'/f).getroot()
def guarda(R, f): E.ElementTree(R).write(D/'art'/f, encoding='unicode')
def por(R, i): return next(x for x in R.iter() if x.get('id') == i)
def claves(a, o, prop, ks):
    k = next((k for k in a if k.get('objectId') == o), None); k = sub(a, 'KeyedObject', objectId=o) if k is None else k; q = sub(k, 'KeyedProperty', property=prop)
    for f, v, suave in ks:
        x = sub(q, 'KeyFrameDouble', value=v, frame=f, interpolationType='cubic' if suave else 'hold')
        if suave: sub(x, 'CubicEaseInterpolator', x1=.3, y1=0, x2=.2, y2=1)
def si(t, camino, op, v):
    c = sub(t, 'TransitionViewModelCondition', opValue=op); sub(sub(sub(c, 'TransitionPropertyViewModelComparator'), 'BindablePropertyNumber'), 'DataBindContext', sourcePathIds=camino, propertyKey=636); sub(c, 'TransitionValueNumberComparator', value=v); return t
def numero(vm, nombre, i):
    sub(vm, 'ViewModelPropertyNumber', name=nombre, id=i); [sub(x, 'ViewModelInstanceNumber', propertyValue=0, viewModelPropertyId=i) for x in vm.findall('ViewModelInstance')]

def deung_aparte():
    """Con edificios, Deung descansa a la derecha, encima del palacio: en su sitio de siempre tapa la torre de neón. Conserva el movimiento de cada racha. Para echar
    el agua y para la persecución de la 16 va a su sitio de siempre y luego regresa. En la 7 y la 9 rodea la fogata, como hoy: ahí no tapa nada."""
    R = lee('deung.rml'); B = por(R, '41:1'); vm = por(R, '41:100'); numero(vm, 'edificios', '41:3001'); numero(vm, 'fuera', '41:3002')
    m = sub(B, 'Node', name='Fuera', id='41:3003', y=-900); B.remove(m); B.insert(1, m); sub(m, 'DataBindContext', sourcePathIds='41:100-41:3002', propertyKey=13, direction='true')
    an = {a.get('name'): a for a in B.iter('LinearAnimation')}; sitio, puesto = (next(o for o in B.iter('Node') if o.get('name') == n) for n in ('Sitio', 'Puesto')); faro = next(o for o in B.iter('Node') if o.get('name') == 'Farolito').get('id')
    for n in ('Casa', 'Sale', 'Vuelta', 'C', 'Espera'): claves(an['Sitio'+n], '41:3003', 'x', [(0, int(n != 'Casa'), False)])
    X, Y = REPOSO[0]-704-float(sitio.get('x')), REPOSO[1]-278-float(sitio.get('y')); nuevas = {}; l = next(l for l in B.iter('StateMachineLayer') if l.get('name') == 'Puesto'); est = {e.get('id'): e for e in l.findall('AnimationState')}; nombre = {a.get('id'): n for n, a in an.items()}
    for i, (e, x) in enumerate(est.items()):
        n = nombre[x.get('animationId')]
        if n in ('Racha7', 'Racha9'): continue
        a = copy.deepcopy(an[n]); a.set('id', f'41:{3100+i}'); a.set('name', n+'Edificios'); B.insert(list(B).index(an[n])+1, a); nuevas[e] = f'41:{3200+i}'; y = copy.deepcopy(x); y.set('id', nuevas[e]); y.set('animationId', a.get('id')); y.set('y', str(1400+120*i)); l.append(y)
        for k in a:
            for q in k:
                q_ = q.get('property'); v0 = float(q[0].get('value'))
                if k.get('objectId') == puesto.get('id') and q_ in 'xy':
                    d = (X if q_ == 'x' else Y)-v0
                    if q_ == 'x': dx = d
                elif k.get('objectId') == faro and q_ == 'x': d = dx
                else: continue
                assert not list(q.iter('CubicValueInterpolator')); [f.set('value', f'{float(f.get("value"))+d:.5g}') for f in q]
    cual = l.find('AnyState'); F_ = '41:100-41:'
    for t in list(cual):
        if any(d.get('sourcePathIds') in (F_+'158', F_+'196') for d in t.iter('DataBindContext')): continue      # la salida de la 16 parte del sitio de siempre
        i = list(cual).index(t); t1, t2, t3 = t, copy.deepcopy(t), copy.deepcopy(t); si(t1, F_+'3001', 'lessThan', .5); si(si(t2, F_+'3001', 'greaterThan', .5), F_+'3002', 'greaterThan', .02); si(si(t3, F_+'3001', 'greaterThan', .5), F_+'3002', 'lessThanOrEqual', .02)
        t3.set('stateToId', nuevas.get(t.get('stateToId'), t.get('stateToId'))); t3.set('duration', '300'); t3.set('interpolationType', 'cubic'); t3.insert(0, E.Element('CubicEaseInterpolator', x1='0.3', y1='0', x2='0.4', y2='1')); cual.insert(i+1, t2); cual.insert(i+2, t3)
    guarda(R, 'deung.rml')

def ciudad():
    """La torre de Seúl y la ciudad del fondo se esconden detrás de las colinas mientras hay edificios: si no, salen dos torres"""
    R = lee('backdrop.rml'); numero(por(R, '6:900'), 'baja', '6:921'); numero(por(R, '6:900'), 'ciudad', '6:922'); [x.set('propertyValue', '1') for x in R.iter('ViewModelInstanceNumber') if x.get('viewModelPropertyId') == '6:922']; padre = por(R, '6:3')
    for i in ('6:801', '6:803', '6:804'):
        x = por(R, i); j = list(padre).index(x); padre.remove(x); h = E.Element('Node', name='Esconde'); padre.insert(j, h)
        for p, k in (('6:921', 14), ('6:922', 18)): sub(h, 'DataBindContext', sourcePathIds='6:900-'+p, propertyKey=k)
        h.append(x)
    guarda(R, 'backdrop.rml')

def vidas(s):
    """Las 3 oportunidades son 3 edificios (vidas-final-v1) en lugar de los faroles y su cuerda: detrás de la fogata, de Beom y de Deung. Al entrar a un juego suben desde el suelo"""
    for f in ('lantern.rml', 'lanterns.rml'): (D/'art'/f).unlink()
    for f in ('edificio', 'neon', 'palacio', 'torre'): shutil.copy(CC/f'vidas-rive-v1/rig/art/{f}.rml', D/'art')
    deung_aparte(); ciudad(); R = E.fromstring(s); B = por(R, '5:1'); quita = [x for x in B if (x.get('name') or '') in ('ln1', 'ln2', 'ln3', 'ln4', 'ln5', 'rope', 'Lanterns4', 'Lanterns5')]; i = list(B).index(quita[0]); [B.remove(x) for x in quita]
    esc = {e['id']: e for e in json.load(open(CC/'vidas-final-v1/movimiento/escena.json'))['edificios']}; no, sube = por(R, '5:46'), por(R, '5:47'); [a.clear() for a in (no, sube)]; baja = E.Element('LinearAnimation'); B.insert(list(B).index(sube)+1, baja)
    for a, n, k, d in ((no, 'VidasNo', '5:46', 1), (sube, 'VidasSuben', '5:47', SUBE), (baja, 'VidasBajan', '5:48', SUBE)): [a.set(*q) for q in dict(loopValue='oneShot', duration=str(d), fps='60', name=n, id=k).items()]
    def mueve(o, prop, fuera, dentro): claves(no, o, prop, [(0, fuera, 0)]); claves(sube, o, prop, [(0, fuera, 1), (SUBE, dentro, 0)]); claves(baja, o, prop, [(0, dentro, 1), (SUBE, fuera, 0)])
    def salta(o, prop, fuera, dentro, alfinal=False): claves(no, o, prop, [(0, fuera, 0)]); claves(sube, o, prop, [(0, fuera, 0), (SUBE, dentro, 0)] if alfinal else [(0, dentro, 0)]); claves(baja, o, prop, [(0, fuera, 0)] if alfinal else [(0, dentro, 0), (SUBE, fuera, 0)])
    for j, (n, ns) in enumerate((('neon', 62), ('palacio', 63), ('torre', 64))):       # lo primero escrito queda encima: torre, palacio, neón
        e = esc[n]; z = e['escala']; y = round(e['y']-470*z, 2); x = E.Element('NestedArtboard', artboardId=f'{ns}:1', dataBindPathIds=f'5:200-5:{215+j}', x=f'{e["x"]-195*z:.2f}', y=str(y), scaleX=str(z), scaleY=str(z), opacity='0', name=n, id=f'5:{31+j}'); sub(x, 'NestedStateMachine', animationId=f'{ns}:2', name=n+'SM', id=f'5:{51+j}'); B.insert(i, x)
        mueve(x.get('id'), 'y', round(y+HONDO*z, 2), y); salta(x.get('id'), 'opacity', 0, 1)
    k = list(B).index(por(R, '5:100')); p, q = (E.Element('Node', name=n, y='0', id=i_) for n, i_ in (('p_vidas', '5:940'), ('p_ciudad', '5:941'))); B.insert(k, p); B.insert(k, q)
    for o, c, key in ((p, '5:200-5:211-41:3001', 13), (p, '5:200-5:231-6:921', 14), (q, '5:200-5:231-6:922', 13)): sub(o, 'DataBindContext', sourcePathIds=c, propertyKey=key, direction='true')
    mueve('5:940', 'y', 0, CIUDAD); salta('5:940', 'x', 0, 1); salta('5:941', 'x', 1, 0, True)
    l = por(R, '5:104'); [l.remove(x) for x in l.findall('AnimationState')]; E_ = [sub(l, 'AnimationState', id=f'5:{120+j}', animationId=a, x=200+220*j, y=0) for j, a in enumerate(('5:46', '5:47', '5:48'))]
    pasa = lambda a, b: sub(E_[a], 'StateTransition', stateToId=E_[b].get('id'), duration=0, enableExitTime='true', exitTimeIsPercetange='true', exitTime=100)     # acaban de subir o de bajar antes de dar la vuelta: sin saltos
    for a in (0, 2): si(si(pasa(a, 1), '5:200-5:220', 'greaterThan', 0), '5:200-5:214', 'lessThan', .5)       # `full`: ni en la portada ni en el resumen
    si(pasa(1, 2), '5:200-5:220', 'lessThanOrEqual', 0); si(pasa(1, 2), '5:200-5:214', 'greaterThan', .5)
    vm, vi = por(R, '5:200'), por(R, '5:201')
    for x in list(vm)+list(vi):
        k = x.get('id') or x.get('viewModelPropertyId')
        if k in ('5:218', '5:219'): (vm if x in list(vm) else vi).remove(x)
        elif k in ('5:215', '5:216', '5:217'): x.set(*(('viewModelReferenceId', '65:100') if x.get('id') else ('propertyValue', f'65:{101+int(k[-1])-5}')))
    s = E.tostring(R, encoding='unicode'); assert not re.search(r'["-][37]:\d', s); return s

shutil.rmtree(D, ignore_errors=True); shutil.copytree(A, D, ignore=shutil.ignore_patterns('build', 'review', '*.svg', '*.py', '.DS_Store'))
for f in (D/'art').glob('*.rml'):                      # las texturas del Beom de hoy, dos carpetas más arriba
    t = f.read_text(); f.write_text(t.replace('"../characters/', '"../../../characters/')) if '"../characters/' in t else None
e_ = D/'art/scene.rml'; e_.write_text(vidas(beom(deung(fogata(e_.read_text())))))
x = subprocess.run(['rive', str(D), '--publish'], capture_output=True, text=True); riv = D/'build/beom.riv'
print('\n'.join(l[-220:] for l in (x.stdout+x.stderr).splitlines() if 'published' in l or ' error ' in l or 'draw-target' in l)); print(riv.stat().st_size, 'bytes') if riv.exists() else None
if x.returncode: sys.exit(x.stdout[-3000:]+x.stderr[-3000:])
if len(sys.argv) > 1: shutil.copy(riv, sys.argv[1])
