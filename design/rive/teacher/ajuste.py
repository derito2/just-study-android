"""Matemática del encargo: claves mínimas con curva suave. Necesita numpy."""
import math
import numpy as np
_H = {}
def _hermite(kn, n):
    """matriz (muestras x 2k): valores y pendientes en los nudos"""
    q = (tuple(kn), n)
    if q not in _H:
        M = np.zeros((n, 2*len(kn))); t = np.arange(n)
        for j, (a, b) in enumerate(zip(kn, kn[1:])):
            i = t[a:b+1]; L = b-a; u = (i-a)/L; k = len(kn)
            M[i] = 0; M[i, j] = 1+2*u**3-3*u*u; M[i, j+1] = 3*u*u-2*u**3; M[i, k+j] = L*(u**3-2*u*u+u); M[i, k+j+1] = L*(u**3-u*u)
        if len(_H) > 60000: _H.clear()
        _H[q] = M
    return _H[q]
def _resuelve(kn, v, w, plano):
    n = len(v); k = sorted(kn); M = _hermite(k, n); m = len(k); x = np.zeros(2*m); fijo = np.zeros(2*m, bool)
    for j, a in enumerate(k):
        if a in plano: x[j] = plano[a]; fijo[[j, m+j]] = True
        elif a in (0, n-1): x[j] = v[a]; fijo[j] = True
    lib = np.flatnonzero(~fijo)
    if len(lib): A = M[:, lib]*w[:, None]; x[lib] = np.linalg.solve(A.T@A+1e-9*np.eye(len(lib)), A.T@((v-M@x)*w))
    return k, x, np.abs(M@x-v)*w
def claves(v, tol, peso=None):
    """v: una muestra por cuadro. Devuelve [(muestra, valor, pendiente)] con las mínimas claves; los extremos son exactos y lo quieto queda quieto"""
    v = np.asarray(v, float); n = len(v); w = np.ones(n) if peso is None else np.asarray(peso, float)
    if n == 1 or (np.abs(v-v[0])*w).max() <= tol*.6: return [(0, float(v[0]), 0.)]
    kn = {0, n-1}; plano = {}; quietos = set(); i = 0
    while i < n-1:                                            # tramos quietos: casi sin cambio durante 8 datos o más
        j = i; lo = hi = v[i]
        while j < n-1 and (max(hi, v[j+1])-min(lo, v[j+1]))*w[i:j+2].max() <= tol*.7: j += 1; lo, hi = min(lo, v[j]), max(hi, v[j])
        if j-i >= 8: c = v[0] if i == 0 else v[-1] if j == n-1 else (lo+hi)/2; kn |= {i, j}; plano[i] = plano[j] = c; quietos.add((i, j)); i = j+1
        else: i += 1
    for _ in range(n):
        k, x, e = _resuelve(kn, v, w, plano); i = int(e.argmax())
        if e[i] <= tol: break
        c = [(q, r) for q, r in zip(k, k[1:]) if r-q > 1 and (q, r) not in quietos]
        if not c: break
        j, b = max(c, key=lambda s: e[s[0]:s[1]+1].max()); i = j+int(e[j:b+1].argmax()); i = min(max(i, j+1), b-1); i = i if min(i-j, b-i) >= (b-j)*.2 else (j+b)//2; kn.add(i)
    for a in sorted(kn-set(plano)-{0, n-1}, key=lambda a: a):  # poda
        z = _resuelve(kn-{a}, v, w, plano)
        if z[2].max() <= tol: kn.discard(a); k, x, e = z
    m = len(k); return [(a, float(x[j]), float(x[m+j])) for j, a in enumerate(k)]
def polar(d, eps=.25):
    """manijas (T x 2) -> ángulo continuo y largo; si casi no hay manija conserva el ángulo"""
    r = np.hypot(d[:, 0], d[:, 1]); a = np.arctan2(d[:, 1], d[:, 0]); ok = r > eps
    if not ok.any(): return np.zeros(len(a)), r
    i0 = int(np.argmax(ok)); u = a[i0]; o = np.empty(len(a)); o[:i0] = u
    for i in range(i0, len(a)):
        if ok[i]: u = u+(a[i]-u+math.pi) % (2*math.pi)-math.pi
        o[i] = u
    return o, r
