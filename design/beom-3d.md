# Beom 3D final — encargo para Claude Code (Fase 20C)

Diseño y animaciones finales de Beom. Sustituye el arte vectorial plano por **texturas con volumen 3D horneado** (luz, sombra, brillo, borde frío y pelo ya pintados en la imagen), montadas sobre **mallas con huesos** para que se doblen como goma. Las referencias de fluidez del dueño son tres animaciones de Pinterest: el pato que camina, el oso que se frota la barriga y los pájaros que bailan.

> **Ya no se usa** (D0235-2, 2027-01-01): los kits de este encargo (`beom-3d-final-v1` y `beom-final-v3`) salieron del repo. Las rutas de abajo son las de entonces; los archivos siguen en el historial de git.

Material (entonces): `beom-3d-final-v1/`. Las previsualizaciones (GIF/MP4) son el objetivo visual: muestran el resultado esperado.

> **Qué es y qué no es.** Esto no es un modelo 3D. Son imágenes 2D con el volumen ya pintado, deformadas por mallas en Rive (2,5D). Así funciona en Android sin el renderizador 3D experimental de Rive y sin internet. Las previsualizaciones las generé con mis propios scripts, que hacen la misma cuenta que Rive (skinning lineal por pesos). No salen de Rive: el filtrado y la interpolación de Rive pueden cambiar algún detalle.

---

## 0. Reglas que mandan

- Rama `fase-20-beom-oficial`. **Sube al PR abierto y no mergees** sin la confirmación del dueño en esta tarea.
- Proyecto Rive `design/rive/beom/`: el `.rml` se escribe **a mano** (nunca un script que lo genere). Usa `rive schema` y `rive docs`, y comprueba con `rive . --verify` y `rive inspect . --summary`. **No uses `rive push`.** `rive illustrate` gasta créditos: no lo uses.
- Ningún permiso nuevo en el manifiesto; nada de `INTERNET`. Las texturas van dentro de `scene.riv` (todo offline).
- Mismas capas, entradas y transiciones de la máquina de estados (`beom-rive.md` §10). Solo cambian el arte y el movimiento.
- Los efectos siguen siendo **vectoriales**: fuego, chispas, gota, zzz, polvo, líneas de velocidad, rubor, hollín y agua.
- Sin capturas del teléfono salvo que sean imprescindibles. Para comprobar fotogramas, usa `rive --screenshot` / `--commands`.

## 1. Archivos de entrada

| Archivo | Qué es |
|---|---|
| `texturas/*.png` (41) | Texturas 3D al **0,6×** del rig. Cada imagen va con escala **1,6667** en `art` |
| `colocacion.json` | Por textura: caja en px del rig (`x`, `y`, `width`, `height`), tamaño de la textura y escala |
| `beom3d_mallas.json` | 23 huesos y 7 mallas (241 vértices, 288 triángulos) con UV y pesos; incluye los valores empaquetados para Rive |
| `mallas_y_huesos_3d.png` | Vista de las mallas y los huesos sobre el arte 3D |
| `animaciones/*.gif, *.mp4` | Objetivo visual: reposo, acierto, fallo, baile de victoria, pensar, dormir y racha 16 en llamas |
| `animaciones/beom3d_expresiones.png` | Las 15 caras en 3D |
| `animaciones/beom3d_poses.png` | Poses clave con sus tiempos |
| `herramientas/` | Scripts que hornean el 3D y generan las previsualizaciones (solo de referencia) |

Las coordenadas son las del rig oficial v3: pies en (540, 1368) y 1 px del rig = 1 px del SVG de referencia.

## 2. Paso 1 — Comprueba que Rive lo admite (si falla, para y avisa)

1. `rive schema` y `rive docs` de: **Image / ImageAsset** (imagen embebida), **Mesh**, **MeshVertex**, **Skin**, **Tendon** y **Weight**.
2. Prueba mínima: mete `Body.png` con su malla y 2 huesos, compila y mira un `--screenshot` con el pecho girado 6°.
3. Si el RML **no** permite imágenes o mallas con pesos, **para y díselo al dueño** antes de seguir. La alternativa sería quedarse con el arte vectorial actual y el rig «vivo» (Fase 20B).
4. Comprueba cómo empaqueta `Weight` los índices y pesos. El JSON asume 4 bytes, con índice de tendón desde 1 (0 = ninguno) y pesos 0–255 que suman 255. Si Rive usa otra forma, recalcula desde `weights` (los pesos legibles están en cada vértice).
5. Mira si `MeshVertex` va en px de la imagen con origen en la esquina o en el centro. Para el origen en la esquina sirven `tex06_x/tex06_y`; para el centro, réstales la mitad de `texture_px`.

## 3. Paso 2 — Cambia el arte vectorial por las texturas 3D

Cada imagen va en el **mismo nodo** que la pieza vectorial a la que sustituye, en la posición `colocacion.json → rig_px` y con escala 1,6667. Cuando todo pase la validación, **borra las piezas vectoriales sustituidas** (siguen en el historial de git) para no duplicar el peso.

| Texturas | Sustituye a (id del SVG v3) | Malla |
|---|---|---|
| `Body` | `Body` | `body` |
| `Head` | `Head` (dentro de `Head_Rig`) | `head` |
| `Ear_L`, `Ear_R` | `Ear_L`, `Ear_R` | `earL`, `earR` |
| `Tail` | `Tail_1…5` | `tail` |
| `Arm_L` / `Arm_L_palm`, `Arm_R` / `Arm_R_palm` | `Arm_*` (Upper + Fore + Paw y `Paw_*_pads`) | `armL`, `armR` (**nuevas**) |
| `Leg_Back_L`, `Leg_Back_R` | `Leg_Back_*` | sin malla (fijas) |
| `Eyes_*` (15), `Mouth_*` (8), `Nose` | caras vectoriales | sin malla; cuelgan de `head` |
| `Bristle_Head`, `Bristle_Body` | pelo erizado | sin malla; detrás de la cabeza y del cuerpo |
| `Run_A`, `Run_B`, `Run_A_arm`, `Run_B_arm` | `Run`, `Run_Front` (racha 16) | sin malla (dibujos A/B) |

- **Caras:** una imagen visible a la vez, cambio en una clave, sin fundidos (como hoy). La mirada (`look`) desplaza la imagen de ojos ±1,2 dp.
- **Palma:** `Arm_X_palm` usa la **misma malla** que `Arm_X`. Se cambia la imagen (o la opacidad 0/1) en una clave cuando el hombro pasa de 60°, en el fotograma de más velocidad.
- **Racha 16:** la cabeza de la carrera es la misma `Head` (+ `Eyes_Scared` + `Mouth_Open`) girada ±14° (A +14°, B −14°). Conserva la transformación de cabeza que ya tiene Run16.
- **Hombros:** la parte de arriba de `Arm_*` viene difuminada (unos 55 px). Así el brazo se funde con el pecho y nunca enseña el borde de la tapa. No la recortes.

## 4. Paso 3 — Huesos y mallas

`beom3d_mallas.json → bones` (23):

- **Columna:** `hip → spine1 → chest → neck → head → headTop`.
- **Orejas:** `earL1/earL2` y `earR1/earR2` (RootBone colgados de `headTop`).
- **Cola:** `tail1…tail7` (RootBone colgado de `hip`).
- **Brazos (nuevos en el JSON, ya existen en tu rig):** `armL → armLFore → armLPaw` y `armR → armRFore → armRPaw`, hijos de `chest`. Inicio en (370, 1000) y (710, 1000).
  - Hombro 167 px (1,41451 rad), antebrazo 89 px: igual que tu D20.
  - La pata mide 100 px en el JSON para llegar a la punta. Si la tuya mide 60, no pasa nada: la longitud no cambia el skinning. Solo cuentan el inicio y el ángulo en reposo, que es lo que debe usar el bind.

`meshes` (7):

| Malla | Vértices | Triángulos | Tendones |
|---|---|---|---|
| `tail` | 48 | 55 | tail1…tail7 |
| `body` | 41 | 56 | hip, spine1, chest, neck |
| `head` | 43 | 54 | neck, head, headTop |
| `earL` / `earR` | 17 / 16 | 18 / 16 | headTop, ear1, ear2 |
| `armL` / `armR` | 38 / 38 | 44 / 45 | **chest**, arm, armFore, armPaw |

- **Brazos de goma:** una tira de hombro a pata. Arriba pesa `chest` (el hombro no se despega del pecho). Los pesos se reparten con curvas suaves de unos 90 px en el hombro, 44 px en el codo y 36 px en la muñeca, para que el brazo se curve en lugar de quebrarse.
- **Límites:**
  - columna 8° en total, cabeza 12°, `headTop` 6° y escala 0,94–1,06;
  - punta de oreja 25°, cola 12° por tramo;
  - hombro 0…165° hacia fuera, codo ±80°, pata ±60°.
  - Más allá aparecen el relleno oculto del cuerpo o pliegues en la malla.

## 5. Paso 4 — La fluidez (reglas de las referencias, para TODAS las animaciones)

1. **Brazos de goma** (el oso): manda el hombro; el codo sigue 50 ms tarde y la pata 100 ms tarde.
   - codo = 0,6 × (hombro(t − 50) − hombro(t)) + 0,12 × hombro(t)
   - pata = 0,55 × (hombro(t − 100) − hombro(t − 50)) + 0,07 × hombro(t)
   - En un balanceo rápido el brazo se curva como un fideo y luego se endereza.
2. **Estirar y aplastar** en cada contacto, con el pivote en los pies: anticipación (1,08; 0,90), despegue (0,90; 1,12), aterrizaje (1,20; 0,80), y vuelta con resorte (3,2 Hz, amortiguación 6).
3. **Seguimiento:** la cabeza va 35 ms detrás del cuerpo y las puntas de las orejas 60 ms. La cola lleva 35–40 ms de retraso por tramo y un 25 % más de amplitud en cada tramo hacia la punta.
4. **Ritmo** (los pájaros): tiempo de 300 ms en el baile, y todos los ciclos en múltiplos de 1200 o 2400 ms, para que las capas cierren juntas.
5. **Arcos y curvas:** nada lineal. Claves EaseInOut (cúbica 0,42, 0, 0,58, 1) y resortes para asentar.
6. **Nunca quieto del todo:** la respiración (2400 ms) va siempre en su propia capa, también durante los gestos.

## 6. Paso 5 — Animaciones

Los tiempos marcados son los de las previsualizaciones (míralas en bucle). En las tablas, «±» es amplitud de seno y los ángulos van en grados. Para los brazos, el valor es el del hombro: codo y pata salen de la regla §5.1. El brazo derecho es el espejo (negativo hacia fuera).

### A0 `Idle` (bucle 4800 ms) — `beom3d_reposo`
| Canal | Movimiento |
|---|---|
| Respiración (2400) | `chest` escala (1 + 0,015b; 1 + 0,035b), `spine1` sy 1 + 0,02b, raíz (1 + 0,004b; 1 − 0,002b). b = 0…1 |
| Columna | `spine1` ±1,4 (4800), `chest` ±1,0 (desfase 0,6 rad), `neck` ±1,0 (1,0 rad) |
| Cabeza | 0 → +2 (900 ms) → +2 (1500) → −1,5 (2600) → 0 (4800) |
| `headTop` | ±1,4 (2,0 rad) y escala (1 + 0,02b; 1 − 0,01b) |
| Orejas | `ear1` ±3 (L 3700 / R 4100 ms), `ear2` ±6 (0,8 rad); tic de `earL2` −14 entre 3100 y 3420 |
| Cola | tramo k = 0…6: (2 + k) × [0,7 sen(2π(t − 40k)/1600) + 0,5 sen(2π(t − 40k)/4800)] |
| Brazos | L 1,5 + 2 sen(2πt/2400); R espejo, 200 ms después |
| Parpadeo | `eyesShut` 1700–1820 y doble 4200–4300 / 4400–4500 |

### A2/A3 `Correct` + `CorrectTail` (2800 ms) — `beom3d_acierto`
| ms | 0 | 180 | 260 | 300 | 460 | 620 | 680 | 760 | 860 | 960 |
|---|---|---|---|---|---|---|---|---|---|---|
| Altura (px rig) | 0 | −6 | — | 40 | 118 | 20 | 0 | 0 | 0 | 0 |
| Escala (sx; sy) | 1; 1 | 1,08; 0,90 | 0,90; 1,12 | — | 0,98; 1,02 | 0,97; 1,04 | 1,20; 0,80 | 0,95; 1,05 | 1,02; 0,98 | 1; 1 |

- **Hombros:** 6 → −6 (180) → 150 (330) → 150 (600) → 32 (780) → 15 (900), más un resorte de 5° (3 Hz) desde 900. El derecho, 20 ms tarde. Palmas al pasar 60°.
- **Cola y orejas:** se quedan atrás con la velocidad vertical. Cola −0,45 × velocidad (px por 40 ms), por tramo; orejas −0,5 × velocidad. Base de orejas −10 (180), +10 (330), −12 (680) y 0 (900).
- **Aterrizaje:** `headTop` con resorte de escala ±0,06 (3,2 Hz). Polvo `dust` (vector).
- **Caras:** Open/Smile hasta 180 → Happy/Open → Happy/Smile desde 1400.
- **Cola de la animación** (desde 960): cuerpo ±2,5 (1200 ms), cabeza ∓3, cola ×1,4 con periodo 1200 y orejas ×2. Rubor 1.

### A4 `Wrong` (2600 ms) — `beom3d_fallo`
- **Susto:** altura 0 → 22 (90) → 0 (200). Escala (0,95; 1,07) a 90, (1,05; 0,94) a 200 y 1 a 320. Wide/O y `tailPuff`. Orejas +14.
- **Se desinfla** (200 → 700): `spine1` −2, `chest` −2, `neck` +3, `head` +8, `headTop` −2 y escala (1,04; 0,95). Orejas a −30, con un resorte de −8 en `ear2`. Cola −6 en todos los tramos, la punta la última. Gota `sweat` (vector).
- **Tambaleo:** resorte de cabeza de 3,5° (1,6 Hz, amortiguación 2,2) desde 760. Squeeze/Wobble (450–1000) → Sleepy/Wobble (1000–1700).
- **Señalar** (1700 → 1960): hombro R −118 con palma, Open/Smile, y recupera el 65 % de la postura. Después, vaivén ±4 cada 1600 ms.

### `EndWin` / baile de victoria (bucle 2400 ms, tiempo 300 ms) — `beom3d_baile_victoria`
- **Cuerpo en S** (como `beom-vivo.md` §6): `spine1` ±5,5, `chest` ∓3 (0,5 rad), `neck` ∓3 (0,9), `head` ∓7 (1,2), `headTop` ∓3,5 (1,9).
- **Orejas** ∓6 / ∓12. **Cola** (3 + 1,6k), con desfase 0,35k.
- **Rebote:** altura 34 px × |sen(πt/300)|. Escala (1 + 0,06(1 − r); 1 − 0,07(1 − r) + 0,04r).
- **Brazos de pájaro:** hombro = 18 + 92 × max(0, sen(2πt/1200 − φ))^1,5. L con φ = 0 y R con φ = π, alternando. Doblez 0,18.
- **Cara:** Happy; boca Open/Smile cada 600 ms. Cierra con la Reverencia de `beom-rive.md`.

### A12 `Think` (2400 ms) — `beom3d_pensar`
- **Cabeza** −4 (300 ms) con ±0,8 lento; `neck` −1,5. LookUp/Flat.
- **Brazo derecho:** hombro −96 (340), codo −38 (400), pata −14 (440), con palma. Tres toques de 220 ms a 800, 1200 y 1600 (codo −5, pata −14).
- **Cambio frente al encargo anterior:** la pata **no llega a la barbilla**. El brazo chibi es demasiado corto (le faltarían unos 170 px); doblarlo más pliega la malla. Por eso, pata en alto junto a la mejilla.

### A9 `Sleep` (bucle 3400 ms) — `beom3d_dormir`
- **Respiración 3400:** `chest` (1 + 0,02b; 1 + 0,05b), `spine1` sy 1 + 0,03b.
- **Cabeza baja:** `neck` 4 + 1,2b (sy 0,97), `head` 6 + 1,5 sen.
- **Cola enroscada:** −8 + (1 + 0,3k) sen(2π(t − 80k)/3400). Orejas +10 / −10 hacia fuera, con poco movimiento.
- **Cara** Shut/Smile. `zzz` vectorial.

### Racha 16 en llamas — `beom3d_racha16_fuego`
- Los dibujos y claves de Run16 de v3 (300 ms, contactos A/B) con las texturas `Run_A/B` y `Run_A/B_arm`.
- La **cabeza** sigue 35 ms tarde (altura × 1,08) y gira 0,05° por px de velocidad. Las **orejas** van atrás 22° más 0,18° por px de velocidad.
- **Luz del fuego (opcional):** una forma vectorial con degradado radial naranja encima del cuerpo, en modo de fusión `screen`/`add` si `rive schema` lo permite. Su opacidad sigue el parpadeo de la llama.

### El resto de animaciones
`Attention`, `PointAtAnswer`, `Streak`, `LevelUp`, `EndLose`, `EndZero`, `Enter`, `Away`, `Wake`, `Listen`, `Answer`, `Glance*`, `Fire*`, `Fire16In`, `Soaked`, `Sooty`, `SootyRest` y `ShakeOff`: mismos tiempos y momentos que `beom-rive.md` §9 y v3, con el arte 3D y las reglas de §5 encima. El hollín y el agua siguen siendo capas vectoriales sobre las texturas.

## 7. Paso 6 — Rendimiento y memoria

- **Disco:** 41 PNG, 2,2 MB. `scene.riv` crecerá unos 2,2 MB (de 1,29 MB), menos lo que pesen las piezas vectoriales borradas.
- **Memoria:** descomprimidas suman unos **10 MB RGBA** si Rive decodifica todas al cargar. Las siempre visibles, unos 2,8 MB. Mide con `adb shell dumpsys meminfo <paquete>` antes y después.
- **Tiempo de fotograma:** no debe empeorar más de 1 ms frente a tus mediciones de D20 (racha 15: 3,9 / 5,7 ms; racha 16: 4,0 / 5,7 ms).
- **Si pasa de presupuesto:** prueba WebP (si `rive schema`/`docs` lo admiten) o baja las texturas de ojos y boca al 0,5×. No bajes `Body`, `Head` ni `Tail` del 0,6×.

## 8. Paso 7 — Validación (no des la tarea por hecha solo porque se mueve)

1. Compara cada animación con su GIF: ritmo, retrasos, arcos y caras en los mismos momentos.
2. Sin costuras visibles en hombros, cuello ni base de la cola, con los ángulos al límite de §4.
3. Ninguna malla se pliega ni enseña relleno oculto (prueba los límites con `--commands`).
4. Las caras cambian en una clave. «Quitar animaciones» sigue mostrando el fotograma fijo correcto de cada estado.
5. Manifiesto unido sin permisos nuevos ni `INTERNET`. Skills *Audit and fix permission security* y *Android Intent security* antes del APK.
6. `./gradlew test` y `./gradlew lint` en verde. `android run` en el OPPO.

## 9. Entrega

- Commits pequeños en `fase-20-beom-oficial` y push al PR abierto. **Sin merge.**
- Decisiones nuevas como D20-10 en adelante: soporte de imágenes y mallas, empaquetado de pesos, memoria medida y cambios frente a este encargo.
- En la descripción del PR: memoria y tiempos medidos, y lo que no se pudo hacer igual que en los GIF (y por qué).

---

## Anexo — Prompt corto para Code

```
Lee design/beom-3d.md y el README.md de beom-3d-final-v1. Fase 20C: cambia el arte vectorial de Beom por las texturas 3D del kit (41 PNG al 0,6x, escala 1,6667), con las mallas y los pesos de beom3d_mallas.json (brazos de goma nuevos incluidos), y rehaz las animaciones con las reglas de fluidez del §5. Los GIF de animaciones/ son el objetivo visual. Primero el Paso 1: si el RML no admite imágenes o mallas con pesos, para y avísame. RML a mano, sin rive push. Mide memoria y tiempo de fotograma. Push al PR abierto de fase-20-beom-oficial, sin merge.
```
