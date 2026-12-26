"""Beom en Teacher: piensa con una de siete caras, contesta y se queda mirando. Lee beom-habla-v1/movimiento (sin tocarlo) y escribe rig/art/beom.rml.
Vive en characters/claudeCode/beom-teacher-rive-v1, que no se sube (los dibujos y el .rml pesan demasiado); esta es su copia.
Uso: python3 construir.py     Necesita numpy. Después: rive rig --publish
Dos capas con los mismos pasos, cuerpo y cabeza: el cuerpo es igual para las siete caras y así no se repite siete veces."""
import json, math, sys
import xml.etree.ElementTree as E
from pathlib import Path
import numpy as np
from ajuste import claves, polar
A = Path(__file__).resolve().parent; D = A.parent/'beom-habla-v1/movimiento'
ld = lambda n: json.load(open(D/f'{n}.json', encoding='utf-8'))
TOL = .35                                              # unidades del dibujo; a 85 dp en el OPPO una unidad es más o menos un pixel
FILO, SUBE = 318., 310.                                # orilla de la burbuja; cuánto baja Beom antes de asomarse
X0, Y0, ANCHO, ALTO = -100, -4, 380, 356               # el lienzo, en unidades del dibujo
CUELLO = np.array([145., 199.])
CARAS = range(1, 8)

# --- Movimientos. `habla` se guarda empezando en el segundo 0.6, donde la deja `contesta`: es un bucle cerrado, así que solo cambia dónde empieza ---
J = {n: ld(n) for n in ['piensa_cuerpo', 'habla', 'listo']}
J |= {f'piensa_{i}': ld(f'piensa_cara_{i}') for i in CARAS} | {f'contesta_{i}': ld(f'contesta_{i}') for i in CARAS}
FR = {n: list(range(j['cuadros'])) for n, j in J.items()}; FR['habla'] = [*range(18, 286), *range(1, 19)]
ATRAS, MANOS = J['habla']['detras_de_la_burbuja'], J['habla']['delante_de_la_burbuja']
iC = ATRAS.index('Oreja_D_BordeExterior'); CUERPO = [n for n in ATRAS[:iC] if n != 'Bajo_menton']+MANOS; CABEZA = ['Bajo_menton', *ATRAS[iC:]]
serie = lambda v, fr: [v[f] for f in fr] if isinstance(v, list) else [v]*len(fr)
def curvas(clip, n):
    return [np.array([t['curvas'][0 if t['fija'] else f] for f in FR[clip]], float) for t in J[clip]['piezas'][n]['trazos']]

# --- La cabeza se mueve entera: ese giro va en un solo nodo y a las piezas solo les queda lo suyo ---
def rigido(P, ref, piv):
    a, b = ref-ref.mean(0), P-P.mean(0); g = math.atan2((a[:, 0]*b[:, 1]-a[:, 1]*b[:, 0]).sum(), (a*b).sum()); c, s = math.cos(g), math.sin(g)
    return g, np.array([[c, -s], [s, c]])@(piv-ref.mean(0))+P.mean(0)
def giros(clips, n, ref, piv, vs=slice(None)):
    return alinea(clips, {c: [rigido(P[vs].reshape(-1, 2), ref, piv) for P in curvas(c, n)[0]] for c in clips})
def alinea(clips, o):
    G = {c: np.unwrap([g for g, _ in q]) for c, q in o.items()}; tau = 2*math.pi; cerca = lambda c, a, b: G.update({c: G[c]-tau*round((a-b)/tau)})
    # la misma vuelta en todos los movimientos, para que al mezclar gire por el lado corto
    cerca('habla', float(np.median(G['habla'])), G['listo'][0])
    for c in clips:
        if c.startswith('contesta'): cerca(c, G[c][-1], G['habla'][0])
    for c in clips:
        if c.startswith('piensa'): cerca(c, G[c][0], G[c.replace('piensa_cuerpo', 'contesta_1').replace('piensa', 'contesta')][0])
    return {c: [(float(g), p) for g, (_, p) in zip(G[c], o[c])] for c in clips}
def en_marco(giro, X):
    """del dibujo al marco que gira, X: cuadros x ... x 2"""
    o = np.empty_like(X)
    for i, (g, p) in enumerate(giro): c, s = math.cos(g), math.sin(g); o[i] = (X[i]-p)@np.array([[c, -s], [s, c]])
    return o
GIRO = giros([c for c in J if c != 'piensa_cuerpo'], 'Craneo_Silueta', curvas('habla', 'Craneo_Silueta')[0][0].reshape(-1, 2), CUELLO)
def en_cabeza(clip, X): return en_marco(GIRO[clip], X)
# --- Cada brazo lleva dos huesos, hombro y mano: sin ellos, al cortar un gesto a la mitad el antebrazo y los dedos se arrugan ---
MANO = {f'Brazo_{l}{z}': range(6, 23) for l in 'DI' for z in ('', '_sombra')}; CL = ['piensa_cuerpo', 'contesta_1', 'habla', 'listo']; GM = {}
for n, vs in MANO.items(): h = curvas('listo', n)[0][0][7:22].reshape(-1, 2); GM[n] = giros(CL, n, h, h.mean(0), slice(7, 22))
def hombro(P): s, m = (P[0, :2]+P[28, :2])/2, (P[6, :2]+P[22, :2])/2; return math.atan2(*(m-s)[::-1]), s      # del hombro a la muñeca
GH = {n: alinea(CL, {c: [hombro(P) for P in curvas(c, n)[0]] for c in CL}) for n in MANO}
def marco(n):
    """(brazo, vértices que van con la mano; los demás van con el hombro)"""
    b = n[:7]
    if n in MANO: return n, MANO[n]
    if n.endswith('_contorno') and n.startswith('Brazo'): return b, range(3, 20) if b[-1] == 'D' else range(4, 21)
    if n.startswith('Brazo'): return b, 'brazo' if '_raya' in n else 'mano'
    return None, ()

# --- Archivo ---
nid = [1000]
def nuevo(): nid[0] += 1; return f'0:{nid[0]}'
def n4(v): v = 0. if abs(v) < 5e-5 else v; return f'{v:.4g}' if abs(v) < 1 else f'{v:.5g}'
def sub(p, tag, **k): return E.SubElement(p, tag, **{a: (n4(v) if isinstance(v, (float, np.floating)) else str(v)) for a, v in k.items()})
def ident(o):
    if not o.get('id'): o.set('id', nuevo())
    return o.get('id')
R = E.Element('Rive', version='1', kind='fragment')
B = sub(R, 'Artboard', name='Beom', width=ANCHO, height=ALTO, id='0:1', styleId='0:3', defaultStateMachineId='0:2', viewModelId='0:100', viewModelInstanceId='0:101'); sub(B, 'LayoutComponentStyle', name='Estilo', id='0:3')
raiz = sub(B, 'Node', name='Dibujo', x=-X0, y=-Y0)

# --- Pistas: ANIM[capa][clip][(objeto, propiedad)] = claves [(cuadro de 60, valor, pendiente | None = salto)] ---
ANIM = {'cuerpo': {'piensa': {}, 'contesta': {}, 'habla': {}, 'listo': {}}, 'cabeza': {**{f'{a}_{i}': {} for a in ('piensa', 'contesta') for i in CARAS}, 'habla': {}, 'listo': {}}}
FUENTE = {'cuerpo': {'piensa': 'piensa_cuerpo', 'contesta': 'contesta_1', 'habla': 'habla', 'listo': 'listo'}, 'cabeza': {c: c for c in ANIM['cabeza']}}
COLOR = 'colorValue'
def valor(ks, t):
    for (a, v, d), (b, w, e) in zip(ks, ks[1:]):
        if a <= t < b:
            if d is None: return v
            L = b-a; u = (t-a)/L; e = e or 0.; return (1+2*u**3-3*u*u)*v+(3*u*u-2*u**3)*w+L*(u**3-2*u*u+u)*d+L*(u**3-u*u)*e
    return ks[-1][1]
def pista(capa, o, prop, V, tol, peso=None, base=None):
    """V: {clip: valores a 30 por segundo}. Si no cambia en ninguno queda escrito en la figura y no lleva claves"""
    W = {c: np.ones(len(v)) if peso is None else np.maximum(peso[c], 1e-3) for c, v in V.items()}
    todo = np.concatenate(list(V.values())); w = np.concatenate(list(W.values())); m = float((todo*w).sum()/w.sum()) if base is None else base
    if (np.abs(todo-m)*w).max() <= tol*.6: o.set(prop, n4(m)); return
    o.set(prop, n4(float(V[list(V)[-1]][0])))
    for c, v in V.items():
        ks = [(2*i, x, d/2) for i, x, d in claves(v, tol, W[c])]; ANIM[capa][c][ident(o), prop] = ('KeyFrameDouble', ks)
        e = max(abs(valor(ks, 2*i)-x)*w for i, (x, w) in enumerate(zip(v, W[c])))
        if e > tol*1.5: print('no ajusta', o.tag, prop, c, round(e, 2))
def salta(capa, o, prop, V, tipo='KeyFrameDouble', falta='0'):
    """valores que cambian de golpe, sin camino entre ellos"""
    if len({x for v in V.values() for x in v}) == 1: o.set(prop, next(iter(V.values()))[0]); return
    o.set(prop, V['habla'][0] if 'habla' in V else falta)
    for c, v in V.items(): ANIM[capa][c][ident(o), prop] = (tipo, [(2*i, x, None) for i, x in enumerate(v) if i == 0 or v[i-1] != x])
def grueso(capa, o, V, ve, tol=.06):
    """un trazo apagado mide 0. Solo salta de golpe donde el dibujo cambia de ojos; lo demás adelgaza hasta 0"""
    todo = np.concatenate(list(V.values()))
    if np.ptp(todo) <= tol: o.set('thickness', n4(float(todo.mean()))); return
    o.set('thickness', n4(float(V[list(V)[-1]][0])))
    for c, v in V.items():
        ks = []; a = 0
        for b in range(1, len(v)+1):
            if b == len(v) or ve[c][b] != ve[c][a]:
                q = [(2*(a+i), x, d/2) for i, x, d in claves(v[a:b], tol)]; q[-1] = (*q[-1][:2], None) if b < len(v) else q[-1]; ks += q; a = b
        ANIM[capa][c][ident(o), 'thickness'] = ('KeyFrameDouble', ks)
def hexa(c, a=1.): return f'{round(a*255):02X}{c[1:].upper()}'
def figura(padre, capa, n, clips, cara=0):
    """una pieza con sus vértices y pinturas en todos los clips donde sale"""
    s = sub(padre, 'Shape', name=n+(f'_{cara}' if cara else '')); src = {c: FUENTE[capa][c] for c in clips}; P = {c: J[f]['piezas'][n] for c, f in src.items()}; mod = P[clips[-1]]
    hueso, vs = marco(n)
    def pos(c, X):
        if capa == 'cabeza': return en_cabeza(c, X)
        if hueso is None or X.ndim < 4: return X
        if isinstance(vs, str): return en_marco((GM if vs == 'mano' else GH)[hueso][c], X)
        o = en_marco(GH[hueso][c], X); o[:, list(vs)] = en_marco(GM[hueso][c], X[:, list(vs)]); return o
    ve = {c: [bool(x) for x in serie(P[c].get('visible', True), FR[src[c]])] for c in clips}
    C = {c: [pos(src[c], k.reshape(len(k), -1, 3, 2)) for k in curvas(src[c], n)] for c in clips}
    ye = ve
    if [d['tipo'] for d in mod['pintura']] == ['trazo']:  # un trazo también está apagado cuando no mide nada
        ye = {}
        for c in clips: d, fr = P[c]['pintura'][0], FR[src[c]]; ye[c] = [a and o > 0 and g > 0 for a, o, g in zip(ve[c], serie(d['opacidad'], fr), serie(d['grosor'], fr))]
    for c in clips:                                    # mientras no se ve no viaja: espera donde se apagó y llega a donde se prende
        if any(ye[c]) and not all(ye[c]):
            on = [i for i, x in enumerate(ye[c]) if x]; i = np.arange(len(ye[c])); j = np.searchsorted(on, i).clip(0, len(on)-1); b = np.array(on)[j]; a = np.array(on)[np.where(b > i, (j-1).clip(0), j)]; w = np.where(b > a, (i-a)/np.maximum(b-a, 1), 0.).clip(0, 1)[:, None, None, None]
            for k in C[c]: k[:] = k[a]*(1-w)+k[b]*w
        elif not any(ve[c]):                           # no sale en este clip: la forma con la que aparece en el siguiente
            sig = c.replace('piensa', 'contesta')
            j = next((i for i, x in enumerate(ve.get(sig, [])) if x), 0); fu = pos(src[sig], curvas(src[sig], n)[0].reshape(len(FR[src[sig]]), -1, 3, 2)) if sig in ve else None
            for t, k in enumerate(C[c]): k[:] = pos(src[sig], curvas(src[sig], n)[t].reshape(len(FR[src[sig]]), -1, 3, 2))[j] if fu is not None else k
    for t, tr in enumerate(mod['trazos']):
        pa = sub(s, 'PointsPath', name='Curva', isClosed=str(tr['cerrado']).lower())
        for v in range(len(tr['curvas'][0])):
            q = sub(pa, 'CubicDetachedVertex'); X = {c: C[c][t][:, v, 0] for c in clips}
            for e, p in enumerate('xy'): pista(capa, q, p, {c: X[c][:, e] for c in clips}, TOL)
            for h, lado in ((1, 'in'), (2, 'out')):
                g, r = {}, {}
                for c in clips: g[c], r[c] = polar(C[c][t][:, v, h]-X[c])
                # el mismo giro de más o de menos en todos, para que al mezclar la manija vaya por el camino corto
                if 'habla' in g:
                    vale = r['habla'] > .25; m = float(np.median(g['habla'][vale])) if vale.any() else 0.
                    cerca = lambda a, b: a-2*math.pi*round((a-b)/(2*math.pi))
                    if 'listo' in g: k = float(g['listo'][0]); g['listo'] = g['listo']+cerca(k, m)-k
                for c in clips:
                    if c.startswith('contesta') and 'habla' in g: k = float(g[c][-1]); g[c] = g[c]+cerca(k, float(g['habla'][0]))-k
                for c in clips:
                    if c.startswith('piensa'): z = c.replace('piensa', 'contesta'); k = float(g[c][0]); f0 = float(g[z][0]); g[c] = g[c]+2*math.pi*round((f0-k)/(2*math.pi))
                pista(capa, q, lado+'Rotation', g, TOL, r); pista(capa, q, lado+'Distance', r, TOL)
            if isinstance(vs, range): i = 2 if v in vs else 1; sub(q, 'CubicWeight', values=255, indices=i, inValues=255, inIndices=i, outValues=255, outIndices=i)
        if isinstance(vs, range): k = sub(pa, 'Skin', name='Piel'); [sub(k, 'Tendon', boneId=ident(h), name=z) for h, z in zip(HUESO[hueso], ('Hombro', 'Mano'))]
    relleno = False
    for j, d in enumerate(mod['pintura']):
        d_ = {c: P[c]['pintura'][j] for c in clips}; op = {c: [float(x) for x in serie(z['opacidad'], FR[src[c]])] for c, z in d_.items()}; fijo = max(max(v) for v in op.values())
        assert all(x in (0., fijo) for v in op.values() for x in v), (n, 'opacidad intermedia')
        if d['tipo'] == 'trazo':
            g = sub(s, 'Stroke', cap='round', join='round'); grueso(capa, g, {c: np.array([x*(o > 0)*y for x, o, y in zip(serie(z['grosor'], FR[src[c]]), op[c], ve[c])]) for c, z in d_.items()}, ve)
        else: g = sub(s, 'Fill'); relleno = True
        if 'degradado' in d:
            gr = sub(g, 'LinearGradient' if d['degradado']['tipo'] == 'Linear' else 'RadialGradient'); G = {}
            for c, z in d_.items():
                u = z['degradado']['puntos']; u = np.array([u[f] for f in FR[src[c]]] if isinstance(u[0][0], list) else [u]*len(FR[src[c]]), float); G[c] = pos(src[c], u)
            for e, p in enumerate(('startX', 'startY', 'endX', 'endY')): pista(capa, gr, p, {c: G[c][:, e//2, e % 2] for c in clips}, .8)
            for z, col, a in d['degradado']['paradas']: sub(gr, 'GradientStop', colorValue=hexa(col, a*fijo), position=float(z))
        else:
            so = sub(g, 'SolidColor'); V = {c: [hexa(x, fijo) for x in serie(z['color'], FR[src[c]])] for c, z in d_.items()}
            if len({x for v in V.values() for x in v}) == 1: so.set(COLOR, V[clips[0]][0])
            else:
                so.set(COLOR, V[clips[-1]][0])
                for c, v in V.items(): ANIM[capa][c][ident(so), COLOR] = ('KeyFrameColor', [(2*i, x, 0.) for i, x in enumerate(v) if i in (0, len(v)-1) or not v[i-1] == x == v[i+1]])
    if relleno:                                        # solo lo relleno se prende y apaga entero: los ojos, dentro del parpadeo, y las caras que no tocan
        V = {c: ['1' if x else '0' for x in v] for c, v in ve.items()}
        if cara: V[f'contesta_{cara}'][-1] = '0'
        salta(capa, s, 'opacity', V)
    elif cara and mod['pintura']:
        salta(capa, s, 'opacity', {c: ['1']*(len(v)-1)+['0' if c.startswith('contesta') else '1'] for c, v in ve.items()})
    return s

# --- Árbol: lo primero escrito queda encima. Las piezas seguidas con el mismo recorte van juntas en un nodo ---
FIG = {}
def grupo(padre, lista):
    """lista: (capa, pieza, clips, cara) de atrás hacia adelante"""
    tramos = []
    for q in lista:
        rec = tuple(J[FUENTE[q[0]][q[2][-1]]]['piezas'][q[1]].get('recorte') or ()); k = (rec, q[3], marco(q[1]) if q[0] == 'cuerpo' and isinstance(marco(q[1])[1], str) else None)
        if tramos and tramos[-1][0] == k: tramos[-1][1].append(q)
        else: tramos.append((k, [q]))
    for (rec, cara, mano), qs in reversed(tramos):
        p = padre
        if rec: p = sub(padre, 'Node', name='Recorte'); p.set('_rec', json.dumps([rec, cara]))
        if mano: p = mueve(sub(p, 'Node', name='Hombro'), mano[0]); p = mueve(sub(p, 'Node', name='Mano'), mano[0], True) if mano[1] == 'mano' else p
        for capa, n, clips, c in reversed(qs): FIG[n, c] = figura(p, capa, n, clips, c)
CC, CK = list(ANIM['cuerpo']), list(ANIM['cabeza'])
orden = []                                             # cabeza de atrás hacia adelante, con las piezas de cada cara justo después de su vecina
for n in ATRAS[iC:]:
    orden.append(('cabeza', n, CK, 0))
    for i in CARAS:
        l = J[f'contesta_{i}']['detras_de_la_burbuja']; a = l.index(n)+1
        while a < len(l) and l[a] not in ATRAS: orden.append(('cabeza', l[a], [f'piensa_{i}', f'contesta_{i}'], i)); a += 1
# las manos quedan sobre la orilla; al asomarse salen cortadas y enseguida se apoyan
delante = sub(raiz, 'Node', name='Delante'); subeM = sub(delante, 'Node', name='Sube_manos', y=0.)
def mueve(o, n, mano=False):
    G = {c: GH[n][FUENTE['cuerpo'][c]] for c in CC}
    if mano: G = {c: [(g-f, en_marco([(f, h)], p[None])[0]) for (f, h), (g, p) in zip(G[c], GM[n][FUENTE['cuerpo'][c]])] for c in CC}
    for e, p in enumerate('xy'): pista('cuerpo', o, p, {c: np.array([q[1][e] for q in G[c]]) for c in CC}, .1)
    pista('cuerpo', o, 'rotation', {c: np.array([q[0] for q in G[c]]) for c in CC}, .002); return o
HUESO = {}; NH = []
for n in MANO: h = mueve(E.Element('Node', name='Hombro'), n); NH.append(h); HUESO[n] = sub(h, 'RootBone', name=n+'_hombro', length=10), mueve(sub(h, 'RootBone', name=n+'_mano', length=10), n, True)
grupo(subeM, [('cuerpo', n, CC, 0) for n in MANOS])
detras = sub(raiz, 'Node', name='Detras'); subeC = sub(detras, 'Node', name='Sube_cuerpo', y=0.); cab = sub(subeC, 'Node', name='Cabeza')
grupo(cab, orden)
grupo(subeC, [('cuerpo', n, CC, 0) for n in ATRAS[:iC] if n in CUERPO and n not in ('Torso_contorno', 'Brazo_D_sombra', 'Brazo_I_sombra')])
hijos = list(subeC)[1:]; [subeC.remove(h) for h in hijos]
grupo(subeC, [('cuerpo', n, CC, 0) for n in ('Torso_contorno', 'Brazo_D_sombra', 'Brazo_I_sombra')])
menton = sub(subeC, 'Node', name='Menton'); [subeC.append(h) for h in hijos]
for e, p in enumerate('xy'): pista('cabeza', cab, p, {c: np.array([q[1][e] for q in GIRO[c]]) for c in CK}, .12)
pista('cabeza', cab, 'rotation', {c: np.array([q[0] for q in GIRO[c]]) for c in CK}, .001)
# el mentón es de la cabeza pero se pinta sobre el torso, sin el nodo de la cabeza
_en = en_cabeza; en_cabeza = lambda c, X: X; grupo(menton, [('cabeza', 'Bajo_menton', CK, 0)]); en_cabeza = _en
for p in raiz.iter('Node'):
    if p.get('_rec'):
        rec, cara = json.loads(p.attrib.pop('_rec'))
        for i, r in enumerate(rec): p.insert(i, E.Element('ClippingShape', sourceId=ident(FIG.get((r, cara)) or FIG[r, 0])))
subeM.extend(NH)
def filo(nombre): s = sub(raiz, 'Shape', name=nombre, x=145., y=FILO-300.); sub(s, 'Rectangle', width=700., height=600., name='Hasta la orilla'); return s
fC, fM = filo('Filo_cuerpo'), filo('Filo_manos'); detras.insert(0, E.Element('ClippingShape', sourceId=ident(fC))); cM = E.Element('ClippingShape', sourceId=ident(fM), isVisible='false'); delante.insert(0, cM)

# --- Animaciones ---
def parte(ks):
    """si una curva sube y vuelve casi al mismo valor, la clave de en medio la guarda bien (Rive mide la curva sobre la diferencia entre las dos)"""
    o = [ks[0]]
    for a, b in zip(ks, ks[1:]):
        if a[2] is not None and b[0]-a[0] >= 4 and max(abs(a[2]), abs(b[2] or 0.))*(b[0]-a[0])/3 > 8*abs(b[1]-a[1]):
            t = (a[0]+b[0])//2; h = 1e-3; o.append((t, valor([a, b], t), (valor([a, b], t+h)-valor([a, b], t-h))/2/h))
        o.append(b)
    return o
cuenta = {}
def escribe(nombre, dur, an, bucle=False):
    a = sub(B, 'LinearAnimation', name=nombre, id=nuevo(), duration=dur, fps=60, loopValue='loop' if bucle else 'oneShot'); KO = {}; n = 0
    for (o, prop), (tipo, ks) in an.items():
        if o not in KO: KO[o] = sub(a, 'KeyedObject', objectId=o)
        if tipo == 'KeyFrameDouble' and not isinstance(ks[0][1], str): ks = [(t, float(f'{v:.6g}'), d) for t, v, d in parte(ks)]
        p = sub(KO[o], 'KeyedProperty', property=prop); n += len(ks)
        for j, (t, v, d) in enumerate(ks):
            k = sub(p, tipo, frame=t, value=v if isinstance(v, str) else f'{v:.6g}')
            if d is None or j == len(ks)-1 or v == ks[j+1][1] or not isinstance(v, str) and abs(ks[j+1][1]-v) < 1e-4: k.set('interpolationType', 'hold'); continue
            if tipo == 'KeyFrameColor': k.set('interpolationType', 'linear'); continue
            t2, v2, d2 = ks[j+1]; dv, df = v2-v, t2-t; curva(k, prop, dv, d*df/dv/3, (d2 or 0.)*df/dv/3)
    cuenta[nombre] = n; return a.get('id')
ERR = dict(inRotation=.004, outRotation=.004, rotation=.0006, thickness=.02, x=.06, y=.06); UN = {}
def curva(k, prop, dv, a, b):
    """curvas compartidas, y rectas donde no se nota (el método de la escena de Juegos)"""
    e = ERR.get(prop, .06); de = lambda a, b: max(abs(3*u*(1-u)**2*a+3*u*u*(1-u)*b) for u in (.15, .3, .45, .6, .75, .9)); dv = abs(dv)
    if dv*de(a-1/3, 1/3-b) < e: k.set('interpolationType', 'linear'); return
    y1, y2 = a, 1-b; q = next((q for q in (.5, .25, .125, .0625, .03125, .015625) if dv*de(round(y1/q)*q-y1, round(y2/q)*q-y2) < e), .0078125); t = (round(y1/q)*q, round(y2/q)*q)
    k.set('interpolationType', 'cubic'); k.set('interpolatorId', UN.setdefault(t, f'0:{500000+len(UN)}'))
ID = {(capa, c): escribe(f'{capa}_{c}', 2*(len(FR[FUENTE[capa][c]])-1), an, not c.startswith('contesta')) for capa, cs in ANIM.items() for c, an in cs.items()}
av = json.load(open(D/'burbuja.json'))['se_asoma']['avance']; w_, z_ = 2*math.pi*2.6, .68; t_ = np.arange(len(av))/60; d_ = w_*math.sqrt(1-z_*z_); muelle = 1-np.exp(-z_*w_*t_)*(np.cos(d_*t_)+z_*w_/d_*np.sin(d_*t_))
assert np.abs(muelle-av).max() < .012                  # la curva del diseño viene redondeada a centésimas y a este tamaño eso son escalones de 3 unidades: aquí va el mismo resorte sin redondear
muelle[-1] = 1.; y = (1-np.where(muelle > 1, 1+.6*(muelle-1), muelle))*SUBE; llega = int(np.argmax(y <= 1/.2738))
an = {(ident(o), 'y'): ('KeyFrameDouble', [(i, v, dv) for i, v, dv in claves(y, .3)]) for o in (subeC, subeM)}
# la orilla de las manos baja con ellas en 6 cuadros y luego deja de cortar
an[ident(fM), 'y'] = ('KeyFrameDouble', [(0, FILO-300, 0.), (llega, FILO-300, 0.), (llega+6, FILO-260, 0.)]); an[ident(cM), 'isVisible'] = ('KeyFrameBool', [(0, 'true', None), (llega+6, 'false', None)])
ASOMA = escribe('Asoma', len(av)-1, an); ARRIBA = escribe('Arriba', 1, {(ident(subeC), 'y'): ('KeyFrameDouble', [(0, 0., None)]), (ident(subeM), 'y'): ('KeyFrameDouble', [(0, 0., None)]), (ident(cM), 'isVisible'): ('KeyFrameBool', [(0, 'false', None)])})
for (y1, y2), i in UN.items(): sub(B, 'CubicEaseInterpolator', id=i, x1=.333333, y1=f'{y1:.6g}', x2=.666667, y2=f'{y2:.6g}')

# --- Entradas y máquina de estados. Son interruptores, no disparos: si `listo` llega a medio parpadeo no se pierde ---
ENT = dict(cara=('Number', '0:110', 1), piensa=('Boolean', '0:111', 'false'), habla=('Boolean', '0:112', 'false'), listo=('Boolean', '0:113', 'false'))
vm = sub(R, 'ViewModel', name='Beom', id='0:100', defaultInstanceId='0:101')
for n, (t, i, _) in ENT.items(): sub(vm, 'ViewModelProperty'+t, name=n, id=i)
vi = sub(vm, 'ViewModelInstance', name='Default', id='0:101', exports='true')
for n, (t, i, v) in ENT.items(): sub(vi, 'ViewModelInstance'+t, viewModelPropertyId=i, propertyValue=v)
SM = sub(B, 'StateMachine', name='Beom', id='0:2')
def si(t, **cs):
    for n, v in cs.items():
        c = sub(t, 'TransitionViewModelCondition', opValue='equal'); ti = ENT[n][0]; sub(sub(sub(c, 'TransitionPropertyViewModelComparator'), 'BindableProperty'+ti), 'DataBindContext', sourcePathIds=f'0:100-{ENT[n][1]}', propertyKey={'Number': 636, 'Boolean': 634}[ti]); sub(c, f'TransitionValue{ti}Comparator', value=v)
def va(de, a, ms=0, final=False, **cs):
    t = sub(de, 'StateTransition', stateToId=a.get('id'), duration=ms, **(dict(enableExitTime='true', exitTimeIsPercetange='true', exitTime=100) if final else {}), **(dict(interpolationType='cubic') if ms else {}))
    if ms: sub(t, 'CubicEaseInterpolator', x1=.42, y1=0., x2=.58, y2=1.)
    si(t, **cs)
def capa(n): l = sub(SM, 'StateMachineLayer', name=n); sub(l, 'AnyState', x=0, y=-160); sub(l, 'ExitState', x=900, y=-160); return l, sub(l, 'EntryState', x=0, y=0)
def estado(l, a, x, y): return sub(l, 'AnimationState', id=nuevo(), animationId=a, speed=1., x=x, y=y)
l, en = capa('Asoma'); a, b = estado(l, ASOMA, 200, 0), estado(l, ARRIBA, 200, 100); va(en, a, piensa='true', habla='false', listo='false'); va(en, b)
for c, caras in (('cuerpo', [0]), ('cabeza', CARAS)):
    l, en = capa(c.capitalize()); H, L = estado(l, ID[c, 'habla'], 650, 0), estado(l, ID[c, 'listo'], 900, 0); va(en, L, listo='true'); va(en, H, habla='true'); va(H, L, 350, listo='true')
    PE = []
    for i in caras:
        s = f'_{i}' if i else ''; P, C = estado(l, ID[c, 'piensa'+s], 200, 90*i), estado(l, ID[c, 'contesta'+s], 420, 90*i); PE.append((i, P))
        va(P, C, 100, listo='true'); va(P, C, 100, habla='true'); va(C, L, 350, True, listo='true'); va(C, H, 0, True)
    for i, P in PE[1:]: va(en, P, cara=i)
    va(en, PE[0][1])
E.indent(R); E.ElementTree(R).write(A/'rig/art/beom.rml')
print('claves', sum(cuenta.values()), cuenta, 'curvas', len(UN), 'vértices', sum(1 for _ in R.iter('CubicDetachedVertex')), 'figuras', sum(1 for _ in R.iter('Shape')), 'recortes', sum(1 for _ in R.iter('ClippingShape')))
