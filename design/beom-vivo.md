# Fase 20B — Beom y la fogata, vivos (mallas y huesos) — encargo para Claude Code

**Autor:** sesión de diseño (claude.ai) · **Fecha:** 2026-12-12 · **Rama:** `fase-20-beom-oficial` (el PR abierto de la fase 20)

**Qué pide el dueño:** que la fogata de Games y Beom se muevan «vivos», como sus referencias de Pinterest:
- **la fogata** como el emoji de fuego animado de Apple: la silueta se deforma sin parar, las lenguas suben y se estiran, y la punta se desprende en llamitas que suben y se apagan;
- **Beom** como el gatito que baila y los dos ciclos de gato caminando: el cuerpo se dobla de verdad, la cola es una curva continua, la cabeza rebota con retraso, las orejas se agitan y todo tiene peso.

La sesión de diseño ya preparó los recursos, que se describen abajo. Tú los montas en Rive con las animaciones y lo subes al PR actual.

---

## 0. Reglas que mandan

- **Normas del repo:** `CLAUDE.md` y `design/rive/beom/AGENTS.md`.
  - Escribes el `.rml` a mano; nunca un script que lo genere.
  - Consultas `rive schema` / `rive docs` antes de dar un tipo por bueno o por inexistente.
  - Nada de `rive push`.
- **Rama y PR:** trabaja en `fase-20-beom-oficial` y sube al PR abierto. **No mergees sin la confirmación del dueño.**
- **La app no cambia:**
  - mismos artboards (`Beom`, `Campfire`, `Scene`, `Tall`), máquinas de estados, view models e inputs;
  - mismos nombres de nodo que usa `RiveStage.kt`;
  - «Quitar animaciones» sigue dando un solo fotograma.
- **Colores:**
  - la fogata conserva sus colores enlazados a la paleta (`fireOut`, `fireMid`, `fireCore`, `halo`; azul en modo claro);
  - Beom conserva su arte, que ahora se dibuja desde texturas sacadas del mismo SVG oficial v3, píxel a píxel.
- **Rendimiento en el OPPO:** P90 ≤ 8,4 ms y P99 ≤ 13,5 ms (CPU por fotograma), medido en Games racha 15, racha 16 y Teacher. Mide también la memoria (PSS) y el tamaño del `.riv`.
- **Anexo A de `design/beom-rive.md`:** sigue mandando sobre el movimiento (torso primero, cabeza 60–90 ms después, orejas con rebote, cola de la base a la punta, nada lineal ni sincronizado).

## 1. Archivos de entrada

| Ruta | Qué es |
|---|---|
| `design/rive/fuego-vivo-v1/fuego_vivo_rig.json` | La fogata nueva: 12 huesos (tronco y ramas), 12 piezas por capa como vértices de Rive listos para copiar, 3 capas de color, llamitas y todas las claves |
| `design/rive/fuego-vivo-v1/fuego_vivo.mp4` · `.gif` · `fuego_fotogramas.png` · `fuego_etapas.png` · `fuego_huesos.png` | Vista previa calculada con esas mismas claves. **Es la referencia de cómo debe verse** |
| `design/rive/fuego-vivo-v1/fuego_vivo_reposo.svg` | La pose de reposo, con un grupo por capa y por pieza |
| `design/rive/characters/beom-vivo-v1/texturas/*.png` | Texturas de cola, cuerpo, cabeza y orejas (y el hollín de la cola), a 1 px del rig por px |
| `design/rive/characters/beom-vivo-v1/beom_mallas.json` | 17 huesos y 5 mallas (165 vértices, 199 triángulos) con UV y pesos |
| `design/rive/characters/beom-vivo-v1/beom_idle_vivo.mp4` · `beom_baile.mp4` (+ `.gif`) · `mallas_y_huesos.png` | Vista previa de la deformación (la misma matemática que una malla con huesos en Rive) y el esquema de mallas |
| `design/rive/characters/beom-final-v3/` | El rig oficial que ya montaste. Sigue siendo la fuente de caras, brazos, patas, carrera y capas especiales |

## 2. Paso 1 — Comprueba qué sabe hacer el CLI (no cambies nada aún)

Antes de editar, enséñale al dueño un informe corto con:
1. **Mallas y pesos:** `rive schema Mesh`, `MeshVertex`, `Skin`, `Tendon`, `Weight`, `CubicWeight`, y `rive docs --search mesh` / `skin`.
   - Cómo se escriben los triángulos de una malla.
   - Cómo se empaquetan los índices y los pesos (abajo, en §5, va lo que da por hecho este encargo).
2. **Imágenes:** `rive schema ImageAsset`, `Image`, y `rive docs --search asset`. Cómo se mete un PNG en un proyecto `fragment` (carpeta, `rive.yaml`, referencia).
3. **Restricciones en espacio local:** `RotationConstraint` y `ScaleConstraint` (ya usas `RotationConstraint` e `IKConstraint`).

**Qué hacer según lo que encuentres:**
- **Fogata (§4):** solo necesita huesos, formas y restricciones, que ya funcionan. Hazla siempre.
- **Beom con mallas (§5):** solo si el CLI admite imagen, malla y pesos. Si falta algo, **para y díselo al dueño**: la sesión de diseño le preparará una alternativa en vectores (más tramos y huesos). No inventes conversores ni otros apaños.

## 3. Paso 2 — Orden de trabajo

1. La fogata (§4), con capturas y medidas. Commit.
2. Los huesos nuevos de Beom y las mallas (§5), con capturas en reposo idénticas a hoy. Commit.
3. Las animaciones vivas (§6), una por commit o por grupos.
4. La validación y la entrega (§7 y §8).

---

## 4. La fogata viva (`Campfire`, `art/fire.rml`)

**Idea:** cada color (rojo, amarillo, blanco) es un grupo de piezas redondas colgadas de un árbol de huesos: un tronco con ramas. Las piezas de un mismo color, al ser planas, se funden en una sola silueta. Al mover los huesos, la silueta se dobla, se estira y escupe llamitas, como en el emoji.

### 4.1 Qué se conserva y qué se sustituye

- **Se conserva:**
  - `fire`, `sticks`, `stick4`, `stones`, `embers`, `spark1…6`, `smoke1/2`, `smokeCol`, `smokeRing`, `steam`, `flash1/2`, `wetShine`;
  - `halo`, con un hijo nuevo `haloPulse`: lo que parpadea es el hijo, y la etapa sigue escalando `halo`;
  - las animaciones `Douse`, `Douse16`, `DouseTail`, `WetEmbers`, `WetSticks`, `AmpNone` y `AmpDusk`;
  - la capa `Dusk` y todo el view model.
- **Se sustituye el interior de** `flameAmp > flame`: los tres teardrops de `flameOut`, `flameMid` y `flameCore`, las lenguas `tongueT`, `tongueR` y `tongueL`, y las llamitas `flamelet1` y `flamelet2`.

### 4.2 Huesos (en el espacio de `flame`: base en (0, 0), arriba es −y)

| Hueso | Padre | Tipo | Inicio | Rotación (°, relativa) | Largo |
|---|---|---|---|---|---|
| fRoot | flame | RootBone | (0, −8) | −90 | 80 |
| fTrunk1 | fRoot | Bone | — | +6 | 62 |
| fTrunk2 | fTrunk1 | Bone | — | +8 | 54 |
| fTrunk3 | fTrunk2 | Bone | — | −14 | 48 |
| fTip | fTrunk3 | Bone | — | −26 | 44 |
| fL1 | fRoot | Bone | — | −34 | 56 |
| fL2 | fL1 | Bone | — | −16 | 50 |
| fR1 | fRoot | Bone | — | +36 | 60 |
| fR2 | fR1 | Bone | — | +6 | 48 |
| fR3 | fR2 | Bone | — | −18 | 42 |
| fB1 | fTrunk1 | Bone | — | −46 | 40 |
| fB2 | fB1 | Bone | — | −10 | 36 |

Las posiciones de reposo en el mundo están en el JSON (`bones[].rest_world`), para comprobarlas.

### 4.3 Capas de color

Cada capa es un nodo hijo de `flame`, con su propia copia del árbol:

| Capa | Escala | Posición | Árbol | Piezas | Color |
|---|---|---|---|---|---|
| `flameOut` | 1,00 | (0, 0) | maestro (los huesos de arriba) | las 12 | `fireOut` |
| `flameMid` | 0,68 | (7, −2) | copia con prefijo `m` (`mfRoot`…) | sin `b1`/`b2` | `fireMid` |
| `flameCore` | 0,40 | (5, −4) | copia con prefijo `c` | `base`, `trunk1/2/3`, `tip` | `fireCore` |

- **Los huesos de las copias siguen al maestro:**
  - `RotationConstraint` y `ScaleConstraint` en espacio local;
  - fuerza 0,85 en `flameMid` y 0,60 en `flameCore`, para que el interior se mueva un poco menos que el borde.
- **Si las restricciones locales no funcionan,** pon claves en las copias con la amplitud × la fuerza.
- **Orden de dibujo:** `flameOut`, `flameMid`, `flameCore`. Las ramas que una capa no usa se quedan sin piezas.

### 4.4 Piezas

`pieces[]` en el JSON. Cada pieza es una `Shape` hija de su hueso, en el espacio del hueso (x a lo largo del hueso):
- `base` es un `Ellipse` centrado en (76, 0), de 168 (a lo largo) × 192;
- las demás son `PointsPath` cerrados con 4–6 `CubicDetachedVertex`. Copia `x`, `y`, `inRotation`, `inDistance`, `outRotation` y `outDistance` tal cual.
- Cada tramo es una cápsula que se estrecha, y los círculos de las uniones coinciden: así la lengua sigue siendo una sola forma lisa aunque el hueso gire. Las puntas (`tip`, `l2`, `r3`, `b2`) acaban en ojiva ganchuda.
- Relleno: el `SolidColor` de la capa con su `DataBindContext` a la paleta, como hoy.

### 4.5 Llamitas que se desprenden

- `flamelet1` (sale de `fTip`, 44 × 72, con un teardrop `fireMid` dentro al 55 %), `flamelet2` (de `fR3`, 30 × 50) y `flamelet3` (de `fL2`, 28 × 46).
- Son teardrops `fireOut`, hijos de `flame` (**no** de un hueso), con la punta hacia arriba.
- Cada una nace en la punta de su lengua en el instante en que esa lengua está más estirada.
- **Claves absolutas:** `flamelets.flameletN.keys` en el JSON. Durante 450 ms:
  - sube 95 px y se aparta 8–12 px (EaseOut 0.2, 0.7, 0.3, 1);
  - encoge de 0,8 a 0,25 (EaseIn 0.6, 0, 0.9, 0.4);
  - gira ±14–20°;
  - se apaga en los últimos 160 ms.
- En el mismo momento la lengua vuelve de golpe (la clave de 1,38–1,40 baja a 0,82–0,84 en 80–90 ms): la llamita se ha soltado.

### 4.6 Animaciones del fuego

**Siempre en marcha, una capa nueva de la máquina por animación.** Las capas mueven huesos distintos y tienen periodos distintos, así que el fuego nunca se repite igual.

| Animación | Bucle | Qué mueve |
|---|---|---|
| `FlameTrunk` | 2160 ms | Vaivén de fRoot → fTip: ±2,5 / 4 / 6 / 9 / 13°, cada tramo 70 ms después que el anterior. Estirones de `fTrunk3` y `fTip` (scaleX hasta 1,40, con scaleY contraria) y `flamelet1` a 1600 ms |
| `FlameLeft` | 1380 ms | `fL1` ±7°, `fL2` ±12° (+80 ms), estirones de `fL2` y `flamelet3` a 1000 ms |
| `FlameRight` | 1740 ms | `fR1` ±6°, `fR2` ±10° (+70 ms), `fR3` ±15° (+140 ms), estirones y `flamelet2` a 1300 ms |
| `FlameBack` | 2620 ms | `fB1` ±8°, `fB2` ±14° (+90 ms) y estirón |
| `FlameBreath` | 940 ms | `fRoot` escala 1 ↔ 1,05 / 0,97 (respira todo el fuego) |
| `FlameCore` | 620 ms | `flameCore` escala 0,95–1,06 y sube y baja ±3 px |
| `Halo` | 1300 ms | `haloPulse` escala 0,97–1,04 y opacidad 0,85–1 |

- **Claves exactas:** `animations.<nombre>.channels` del JSON. `rotation_rad` ya es el valor absoluto (reposo + vaivén), listo para copiar.
- **Curvas:** EaseInOut 0.42, 0, 0.58, 1 salvo donde el JSON diga otra.

**Las etapas (`Stage2…15`) cambian así:**
- **Se quitan** las claves de latido de `flame` (la escala que palpitaba cada 150 ms), de `flameCore` y de las lenguas viejas. **Se queda** una escala fija por etapa, la misma media que hoy: por ejemplo ≈ 0,25 en la 5, ≈ 0,45 en la 9 y 1,0 en la 15.
- **Las ramas aparecen donde aparecían las lenguas viejas:** `fL1` y `fR1` crecen de escala 0 a 1 en 300 ms donde se veían `tongueL` y `tongueR`; `fB1`, donde se veía `tongueT`.
- **Las llamitas tienen una «puerta» por etapa,** un nodo padre `flameletGateN` con opacidad 0/1: `flamelet1` desde la racha 9, y `flamelet2` y `flamelet3` desde la 12. Es nuevo: hoy solo salían en la 15.

**Otros estados:**
- **Modo claro:** `AmpDusk` sigue igual sobre `flameAmp`.
- **Apagado:** las animaciones de apagado siguen llevando `flame` a 0. Las capas de vida pueden seguir sonando; no se ven.
- **«Quitar animaciones»:** la máquina avanza 400 ms y queda un fuego quieto pero con forma de llama (sin latido).

---

## 5. Beom con mallas (`Beom`, `art/beom.rml`)

**Idea:** las partes que deben doblarse (cola, torso, cabeza y orejas) pasan de piezas vectoriales rígidas a **imágenes con malla y pesos**. Así se doblan como en Live2D o Spine. El resto (caras, brazos, patas traseras, carrera, capas especiales y FX) sigue en vectores, colgado del hueso que toca.

### 5.1 Texturas

`texturas/tex_tail.png`, `tex_body.png`, `tex_head.png`, `tex_earL.png`, `tex_earR.png` y `tex_tail_soot.png`.
- Salen del rig oficial v3 a 1 px del rig por px de textura. Beom mide 1312 px en la textura y, como mucho, unos 600 px en pantalla.
- Cada malla dice dónde va su textura (`texture_rig_px`: x, y, ancho y alto en px del rig).
- `tex_tail_soot.png` usa **la misma malla** que la cola: es el `Soot_Tail` (punta quemada), encima, con su opacidad.

### 5.2 Huesos nuevos (px del rig; el rig sigue dentro de `art`, escala 0,06098)

| Hueso | Padre | Tipo | Inicio | Ángulo | Largo |
|---|---|---|---|---|---|
| hip | (donde hoy gira `torso`) | RootBone | (540, 1300) | −90° (arriba) | 150 |
| spine1 | hip | Bone | — | 0 | 150 |
| chest | spine1 | Bone | — | 0 | 120 |
| neck | chest | Bone | — | 0 | 90 |
| head | neck | Bone | — | 0 | 270 |
| headTop | head | Bone | — | 0 | 340 |
| earL1 → earL2 | headTop | RootBone + Bone | (297, 280) | −98,5° | 94,5 + 94,5 |
| earR1 → earR2 | headTop | RootBone + Bone | (783, 280) | −83,0° | 93,7 + 93,7 |
| tail1 → … → tail7 | hip | RootBone + 6 Bone | (830, 1255) | ver JSON | 49–58 c/u |

**Qué cuelga de cada hueso:**
- **`chest`:** los brazos (`armL`/`armR` y su IK, como hoy, en (370, 1000) y (710, 1000)).
- **`head`:** la cara (`eyes`/`look`, bocas, nariz), `extras` y las capas especiales de la cabeza (`Soot_Head`, `Singed`, `Wet_Head`, `Splash`, `Smoke_Head`, `Bristle_Head`, `Wet_Head_Hang`).
- **Huesos de cada oreja:** `Soot_Ear_L/R`.
- **`tail7`:** `tailFlame`, Steam, `Smoke_Tail` y Spark (antes en `tail5`), cerca de (922, 998), con la `RotationConstraint` que la mantiene derecha.
- **Fijas, fuera de la cadena:** `legBackR`/`legBackL` y sus capas.

**La cola pasa de 5 huesos a 7:**
- Los nombres `tail1…tail5` quedan como los cinco primeros de la cadena nueva, y se añaden `tail6` y `tail7`.
- **Vuelve a poner las claves** de `TailIdle`, `TailHappy`, `TailDroop` y las colas de las reacciones con la misma ola de antes, repartida en 7: amplitud creciente hacia la punta y unos 40 ms de retraso por tramo.

**Los nodos `torso` y `lean` se quedan,** para que las animaciones de hoy sigan valiendo:
- la cadena `hip…headTop` cuelga de `lean`;
- las curvas nuevas del cuerpo van en los huesos de la cadena (§6).

### 5.3 Mallas

`meshes.{tail, body, head, earL, earR}` en `beom_mallas.json`:

| Malla | Vértices | Triángulos | Tendones |
|---|---|---|---|
| tail | 48 | 55 | tail1…tail7 |
| body | 41 | 56 | hip, spine1, chest, neck |
| head | 43 | 54 | head, headTop |
| earL | 17 | 18 | earL1, earL2 |
| earR | 16 | 16 | earR1, earR2 |

**Por cada vértice:**
- `x`, `y`: px del rig, en reposo;
- `tx`, `ty`: px dentro de la textura. Si la `Image` tiene el origen centrado, resta ancho/2 y alto/2;
- `u`, `v`: de 0 a 1;
- `weights`: hueso → peso, suman 1;
- `rive_indices` / `rive_values`: 4 bytes empaquetados. Índice de tendón empezando en 1, en el orden de `tendons` (el 0 es «sin hueso»); peso de 0 a 255. **Comprueba el empaquetado con `rive schema Weight`.**
- `triangles` son índices de vértice.

**Qué hace cada malla:**
- **Cuerpo:** abajo, 100 % `hip` (no se despega de las patas); arriba, `neck`; en medio, mezcla suave.
- **Cabeza:** la mandíbula, 100 % `head`; la frente y la coronilla, 100 % `headTop`. `headTop` es el rebote de la cabeza.
- **Orejas:** la base va con el hueso 1 y la punta con el 2.
- **Cola:** cada vértice, entre los dos huesos más cercanos.

**Límites** (más allá asoma el relleno oculto):

| Parte | Límite |
|---|---|
| Columna (hip + spine1 + chest + neck) | 8° en total |
| `head` | 12° |
| `headTop` | 6°, escala 0,94–1,06 |
| `ear2` | 25° |
| Cola | 12° por tramo |

### 5.4 Comprobación de la malla

- **En reposo:** la captura debe coincidir con la de hoy (compara con `review/fase20/`).
- **Al límite:** dobla cada cadena hasta el máximo y mira que no haya desgarros ni triángulos dados la vuelta. `mallas_y_huesos.png` enseña cómo deben quedar.

---

## 6. Animaciones vivas (como las referencias)

**Principios:**
- Lo que da vida en las referencias es que **el cuerpo se dobla en S**: las caderas van a un lado, el pecho y el cuello al otro, y la cabeza más todavía.
- La coronilla rebota con retraso.
- Las orejas y la cola siguen la ola.
- Todo aplasta y estira al pisar.
- Ningún bucle tiene el mismo periodo que otro.

### 6.1 Reposo (las capas D20-4, ahora con huesos)

Referencia: `beom_idle_vivo.mp4`.

| Capa | Qué mueve |
|---|---|
| `Breath` (2400 ms) | `chest`: escala de ancho 1 → 1,035 y de largo 1 → 1,015. `spine1`: ancho 1 → 1,02 |
| `Weight` (4800 ms) | S suave: `spine1` ±1,4°, `chest` ±1,0° (retraso 0,6 rad), `neck` ±1,0° (1,0 rad) |
| `HeadTilt` (5300 ms) | `head` ±2,2°; `headTop` ±1,4° con 80 ms más de retraso y escala de largo 1 → 1,02 al inspirar |
| `Ears` | `ear1` ±3° y `ear2` ±6° con 100 ms de retraso (periodo 3700 ms la izquierda y 4100 ms la derecha). Una sacudida de `earL2` cada ~4,8 s, irregular: −16° y vuelta en 320 ms |
| `TailIdle` | Dos olas superpuestas (1800 y 4700 ms), amplitud de 2° en `tail1` a 8° en `tail7`, 40 ms de retraso por tramo y la punta la última |
| `Blink` | Igual que hoy |

### 6.2 Reacciones

Mismas claves de cuerpo que hoy, y además:
- **Al caer** (Correct, Streak, LevelUp, Enter): `headTop`, escala de largo 0,95 y de ancho 1,04, 120 ms. Vuelve con un rebote del 20 %. La cabeza aplasta y luego estira.
- **Al agacharse para saltar:** `chest`, ancho 1,05 (el pecho se hincha) y `spine1` +2° hacia el lado del impulso.
- **Wrong / TailDroop:** el cuerpo se encoge en S hacia abajo (`spine1` −3°, `chest` +2°, `neck` +2°); las orejas, `ear2` −20° con rebote; la cola cae tramo a tramo.

### 6.3 Baile nuevo (el gatito)

Referencia: `beom_baile.mp4`. Úsalo en `EndWin` (≥ 60 %) en lugar del baile de 4 tiempos, y como bucle de celebración en `Streak` y `LevelUp` si encaja.
- **Compás:** 300 ms. Un ciclo izquierda-derecha dura 600 ms.
- **S del cuerpo** (fase en radianes respecto a `spine1`):

  | Hueso | Amplitud | Fase |
  |---|---|---|
  | spine1 | ±5,5° | 0 |
  | chest | ∓3° | 0,5 |
  | neck | ∓3° | 0,9 |
  | head | ∓7° | 1,2 |
  | headTop | ∓3,5° | 1,9 |

- **Coronilla:** al caer, escala de largo 1,04 y de ancho 0,97.
- **Orejas:** `ear1` ∓6° (fase 1,6) y `ear2` ∓12° (2,2).
- **Cola:** (3 + 1,6·k)° en `tail(k+1)`, fase 0,35·k.
- **Bote:** sube 34 px entre compases. En el contacto, aplastado (1,06; 0,93) desde los pies.
- **Cara:** ojos Happy, boca Open. Los brazos, como hoy en EndWin (saludo arriba).

### 6.4 Carrera (racha 16)

Los dibujos A/B se quedan. Lo que cambia es la cola: con 7 tramos, en la carrera es una S que fluye (40 ms de retraso por tramo, periodo 300 ms), no un abanico rígido.

---

## 7. Validación

1. **Fogata:**
   - capturas de las rachas 5, 9, 12 y 15, junto a `fuego_etapas.png`;
   - una secuencia de 2,2 s cada 100 ms, junto a `fuego_fotogramas.png`;
   - modo claro (azul);
   - apagado normal y apagado con 16.
2. **Beom:**
   - reposo idéntico al de hoy;
   - `Idle` cada 200 ms durante 4,8 s y el baile cada 50 ms, junto a las vistas previas;
   - cada reacción en sus momentos clave;
   - los límites de la malla (§5.4).
3. **«Quitar animaciones»:** el fotograma fijo de cada estado.
4. **OPPO:**
   - rendimiento (§0);
   - memoria;
   - tamaño de `scene.riv` y del APK. Las texturas suman unos 250 KB en PNG; el `.riv` debería bajar al quitar muchos trazos vectoriales.

## 8. Entrega

- Commits en `fase-20-beom-oficial` y push al PR abierto. En la descripción del PR: capturas, medidas y lo que no se haya podido hacer, con el motivo.
- Decisiones nuevas en `docs/DECISIONS.md` (D20-10 en adelante): mallas, huesos nuevos, cola de 7 tramos y fogata viva.
- **No mergees:** espera la confirmación del dueño.

## Anexo — Prompt corto para arrancar

```
Lee design/beom-vivo.md y ejecútalo paso a paso. Empieza por el paso 1 (qué admite el CLI: mallas, pesos, imágenes y restricciones locales) y enséñame el informe antes de cambiar nada. Después haz la fogata viva (§4) y, si el CLI admite mallas, Beom con mallas y sus animaciones (§5 y §6). Usa los recursos de design/rive/fuego-vivo-v1/ y design/rive/characters/beom-vivo-v1/. Sigue CLAUDE.md y design/rive/beom/AGENTS.md. Trabaja en la rama fase-20-beom-oficial y súbelo al PR abierto; no mergees sin mi confirmación.
```
