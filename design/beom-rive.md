# Beom oficial en Rive — encargo para Claude Code (Fase 20)

**Para:** la sesión de Claude Code de este repo. **De:** la sesión de diseño. **Fecha:** 2026-12-11.

**Arte aprobado por el dueño:** calco de su hoja de 10 poses, expresiones y gestos.

**v3 (2026-12-11):** ya no queda nada pendiente de diseño. Se añadieron la carrera de la racha 16 (`Run16`), mojado, hollín, pelo erizado, efectos (salpicadura, vapor, humo, polvo, motas) y las caras Asustado y Mareado. Todo entra en el mismo SVG del rig. Ver §1, §4, §5 y §9.

**Qué pides tú:**
1. Cambiar el arte de Beom en el artboard `Beom` de `design/rive/beom/` por el diseño oficial.
2. Conservar el view model, la máquina de estados, los inputs y los nombres de animación que ya usa la app.
3. Rehacer cada animación con el rig nuevo, con movimiento orgánico: la cola como una ola de la base a la punta, nada sincronizado ni lineal.
4. Validar en Rive y en el OPPO, y abrir un PR. **No mergear sin la confirmación del dueño.**

El texto del dueño sobre cómo debe moverse Beom está en el **Anexo A**. Es parte del encargo: léelo antes de animar.

---

## 0. Reglas que mandan

- `CLAUDE.md` del repo: ahorro de tokens, protocolo de dos sesiones, Mac sin emulador, OPPO por USB, seguridad y nada de tocar ajustes del teléfono.
- `design/rive/beom/AGENTS.md`:
  - usa `rive docs` y `rive schema` (no adivines tipos ni propiedades);
  - **no escribas ni ejecutes scripts que generen `.rml`**;
  - tras cada cambio, `rive . --verify` y `rive inspect . --summary`;
  - revisa lo que hiciste con `rive . --screenshot` / `--commands`;
  - no abras ventanas salvo que el dueño lo pida;
  - no uses `rive push`.
- Rama nueva `fase-20-beom-oficial`. Commits pequeños. PR con capturas. **No mergear** sin el sí del dueño en esta tarea.
- No toques pantallas ni funciones ajenas a Beom. La lógica (`StageDirector`, `RiveStage.kt`) no cambia, salvo que un nombre lo obligue (avisa antes).
- No rediseñes a Beom ni sustituyas su dibujo. Si una pieza no sirve para animar, **pídela a la sesión de diseño** en vez de redibujarla.

## 1. Archivos de entrada

> **Ya no se usa** (D0235-2, 2027-01-01): el kit salió del repo; sigue en el historial de git.

Todo estaba en `beom-final-v3/` (es la v2 completa más lo nuevo; la v2 queda como estaba):

| Archivo | Qué es |
|---|---|
| `rig/beom_rig_oficial.svg` (+ `.png`) | **El arte que entra en Rive.** Pose sentada con todas las piezas separadas, jerarquía de huesos, la biblioteca completa de caras y, en `opacity="0"`, la carrera y las capas especiales. Solo `Eyes_Open` y `Mouth_Smile` se ven. 1140 × 1460 px, ~1785 trazos (~890 visibles en reposo). En reposo se ve igual que la v2, píxel a píxel. |
| `rig/beom_rig.json` | Pivotes de cada hueso en px del SVG y en dp (origen en los pies, y negativa hacia arriba), colocación de la carrera y dónde va cada capa nueva. |
| `carrera/run16_ciclo.png`, `carrera/beom_carrera_A/B.png` | La carrera: los dos dibujos y los 8 fotogramas clave de una zancada (300 ms). |
| `especiales/fire16in.png`, `soaked.png`, `sooty_shake.png` | Fotogramas clave con su milisegundo de `Fire16In`, `Soaked`, `Sooty`, `SootyRest` y `ShakeOff`. |
| `especiales/estados_especiales.png`, `capas_especiales.png` | Los 8 estados de un vistazo y cada capa nueva por separado. |
| `caras/caras_nuevas.png` | `Eyes_Scared` y `Eyes_Dazed` con sus bocas. |
| `gestos/beom_gesto_*.svg/png` + `gestos.json` | 5 poses clave hechas con el rig (señalar, escuchar, brazos arriba, bostezo, reverencia), con los ángulos exactos. |
| `referencias/cola_ola_8_fotogramas.png` | Cómo debe verse la ola de la cola en un ciclo de 1800 ms. Compárala con tu resultado. |
| `poses/beom_NN_*.svg/json/png` | Las 10 actitudes de la hoja por piezas (colas por tramos). **No entran como piezas** (la 02 ya va dentro del rig como cuerpo de la carrera): son el dibujo de referencia de cada momento (ver §9). |
| `caras/expresiones/*.png` | Las 15 expresiones aprobadas, para comprobar que tus combinaciones de ojos y boca coinciden. |
| `README.md` | Resumen de capas, nombres y pivotes. |

Referencias del proyecto: `design/games-characters.md` §3 y §5 (pose y animaciones A0–A14), `docs/DECISIONS.md` D19-7, D19-9, D19-24, D19-27 y D19-29.

## 2. Paso 1 — Inspecciona el Beom actual (no cambies nada aún)

Usa `codegraph` / `rive inspect . --json` y lee solo lo necesario de `art/beom.rml`. Anota en el PR:

1. **Jerarquía actual:** `enterWrap > beom (x 200, y 470, escala 4) > jump > squash > …`. Nodos: `armR`, `armL`, `head` (ojos `eyesOpen/Happy/Shut/Wide/Squeeze/Sleepy/Half/Dazed/Scared`, `browL/R`, `look`, bocas `mouthSmile/Open/O/Wobble`), `earR`, `earL`, `body`, `tail` (`tailFlame`, `tfInner`, `tailSmoke`), `sootHead`, `wetHead`, `sootBody`, `bristle`, `zzz`, `sparkles`, `dust`, `thinkDots`.
2. **Animaciones:**
   - `Idle`, `Attention`, `Correct`, `Wrong`, `PointAtAnswer`, `Streak`, `LevelUp`, `SessionEnd`, `CorrectTail`, `StreakTail`, `LevelUpTail`, `GlanceTail`, `Blink`;
   - `FireNone`, `Fire2`…`Fire15`, `Fire16In`, `Run16`;
   - `Away`, `Enter`, `EnterTail`, `EndWin`, `EndWinTail`, `EndLose`, `EndLoseTail`, `EndZero`, `EndZeroTail`;
   - `Soaked`, `Sooty`, `SootyRest`, `ShakeOff`, `OverNone`, `Wait400`, `GlanceDal`, `ModeNone`;
   - `Sleep`, `Wake`, `Listen`, `Think`, `Answer`.
3. **Máquina `Beom`:** capas `Body`, `Blink`, `Fire`, `Overlay` y `Mode`. View model con `attention`, `correct`, `wrong`, `streak`, `levelUp`, `sessionEnd`, `next`, `fire`, `lost`, `glance`, `awake`, `teacher`, `present`, `ending` y `look`.
4. **Uso:** dónde se usa Beom (componente en `Scene` / `Tall` de `games/scene.riv`, y en Teacher con `teacher` 0–3). Escribe también el tamaño del `.riv` y el número de formas de Beom hoy.
5. **Por qué la cola actual se ve rígida:** apúntalo con evidencia (una sola rotación en la raíz, sin tramos).

**Todo esto se conserva:** nombres, inputs, capas y transiciones. Lo que cambia es el arte y las claves de cada animación.

## 3. Paso 2 — Mete el arte nuevo en el proyecto

1. Busca la vía documentada: `rive docs --list`, `rive docs workflow`, `rive schema --search import` y `rive --help`. Puede haber importación de SVG al `.rml`, o un flujo para traer al `.rml` lo hecho en el Rive Editor.
2. Si existe, úsala con `rig/beom_rig_oficial.svg` dentro del artboard `Beom`. Conserva los ids/nombres del SVG.
3. Si **no** existe una vía oficial: **para y pide al dueño** que importe el SVG en el Rive Editor y lo devuelva al proyecto por el flujo que diga `rive docs workflow`. No escribas un conversor SVG → RML (lo prohíbe `AGENTS.md`).
4. El SVG no usa filtros, máscaras, `clipPath`, skew ni `style=`. Usa `opacity` de grupo y `fill-opacity` (rubor). Tras importar, comprueba en una captura que el rubor y las caras ocultas se respetan.
5. **Presupuesto de rendimiento (D19-24):** con la racha 16 en el OPPO, `gamesFrames` debe dar P90 ≤ 8,4 ms y P99 ≤ 13,5 ms. Hoy da 5,8 / 7,9.
   - Mide antes de animar todo.
   - Las capas ocultas van con opacidad 0 y solo se encienden en su animación. Mide también con la carrera en marcha (racha 16), que es el momento con más piezas visibles.
   - Si te pasas, **no simplifiques el arte a mano**: pide a la sesión de diseño una versión ligera (menos capas de sombra y trazos fusionados).

## 4. Paso 3 — Escala, origen y jerarquía

**Escala.** El dibujo mide 1312 px de alto. Debe medir los mismos **80 dp** que el Beom actual (§3 de `games-characters.md`).
- Dentro de `beom`, que ya tiene escala 4, crea un nodo `art` con escala **0,06098**.
- Desplázalo de modo que el punto **(540, 1368)** del SVG (los pies) quede en **(0, 0)**: `art` en x = −540 × 0,06098 = **−32,93** e y = −1368 × 0,06098 = **−83,42**.

**Jerarquía:** conserva los nombres viejos donde haya equivalente, para que la app y la máquina no cambien.

```text
beom ─ jump ─ squash ─ art
                       ├── Shadow, Puddle (charco, oculto)
                       ├── Bristle_Body                                      (pelo erizado del cuerpo, oculto)
                       ├── tail = Tail (cadena)
                       │    └── tail1 ─ tail2 ─ tail3 ─ tail4 ─ tail5        (cada uno hijo del anterior)
                       │                              │          └── Tail_Tip (950, 975): tailFlame, Steam, Smoke_Tail = tailSmoke, Spark
                       │                              └── Soot_Tail (punta chamuscada)
                       ├── legBackR, legBackL                               (Leg_Back_R/L, fijas; dentro, Soot_Leg_R/L)
                       ├── Wet_Body_Hang                                     (mechones mojados, ocultos)
                       ├── body = Body                                       (torso completo; dentro, sootBody = Soot_Body y Wet_Body)
                       ├── run = Run ─ Run_A, Run_B                          (cuerpo de la carrera, oculto)
                       ├── head = Head_Rig
                       │    ├── Bristle_Head, Wet_Head_Hang                  (detrás de la cabeza, ocultos)
                       │    ├── earR = Ear_R, earL = Ear_L                   (dentro, Soot_Ear_R/L)
                       │    ├── Head
                       │    ├── sootHead = Soot_Head, Singed, wetHead = Wet_Head (Drop_1…7)
                       │    ├── face: eyes (look) ─ eyesOpen … eyesScared, eyesDazed ; Nose ; mouths ─ mouthSmile …
                       │    └── extras: zzz, sparkles, thinkDots, sweat, question, exclaim, blush, anger, Smoke_Head, Splash
                       ├── runFront = Run_Front ─ Run_A_arm, Run_B_arm       (brazo levantado de la carrera, oculto)
                       ├── armR = Arm_R (hombro) ─ armRFore = Fore_R (codo) ─ armRPaw = Paw_R (muñeca)
                       │                                                     ├── Paw_R_top  (dorso, reposo)
                       │                                                     ├── Paw_R_pads (palma, oculta)
                       │                                                     └── Soot_Paw_R
                       └── armL = Arm_L … (igual)
beom ─ FX (no sigue a la cabeza): dust = Dust_1…3, Soot_Puff_1/2, Soot_Flecks (Fleck_1…10), Speed_Lines (Speed_1…3)
```

**Orden de dibujo, de atrás a delante:** sombra, cola, patas traseras, cuerpo, cabeza y brazos. Los brazos van **delante** de la cabeza para que las patas levantadas tapen la mejilla. En la carrera, igual: `Run` detrás de la cabeza y `Run_Front` delante.

**Capas viejas → nuevas** (bórralas solo cuando la nueva funcione):

| Viejo | Nuevo |
|---|---|
| `wetHead` (4 gotas) | `Wet_Head` + `Wet_Head_Hang` + `Wet_Body` + `Wet_Body_Hang` + `Puddle` |
| `sootHead`, `sootBody` (manchas) | `Soot_Head`, `Singed`, `Soot_Ear_L/R`, `Soot_Body`, `Soot_Leg_L/R`, `Soot_Paw_L/R`, `Soot_Tail` |
| `bristle` (8 púas) | `Bristle_Head` + `Bristle_Body` |
| `tailSmoke` | `Smoke_Tail` (+ `Smoke_Head`) |
| `dust` | `Dust` (`Dust_1…3`) |
| — | `Splash`, `Steam`, `Spark`, `Soot_Puff`, `Soot_Flecks`, `Speed_Lines` |

Si un nombre viejo lo usa la máquina o la app, déjalo como nombre del nodo nuevo equivalente (`wetHead`, `sootHead`, `sootBody`, `bristle`, `tailSmoke`, `dust`). Si `bristle` pasa a ser dos nodos, anima los dos con las mismas claves.

**Caras: nombres nuevos → viejos**

| SVG | Rive |
|---|---|
| Eyes_Open | eyesOpen |
| Eyes_Happy | eyesHappy |
| Eyes_Shut | eyesShut |
| Eyes_Wide | eyesWide |
| Eyes_Squeeze | eyesSqueeze |
| Eyes_Sleepy | eyesSleepy y eyesHalf |
| Eyes_Dazed (espirales) | eyesDazed |
| Eyes_Scared (ojo blanco, pupila pequeña, cejas de miedo) | eyesScared |
| Eyes_Angry, Eyes_Focus, Eyes_LookUp, Eyes_Wink, Eyes_Confused, Eyes_Worried | nuevos |

- `Eyes_Scared`: las pupilas son los grupos `Eye_L_Scared_pupil` / `Eye_R_Scared_pupil`. Para que tiemblen, mueve las dos ±6 px (≈ ±0,37 dp) a saltos cada 50 ms, con valores distintos en cada ojo, como hoy.
- `Eyes_Dazed`: las espirales son `Eye_L_Dazed_spin` / `Eye_R_Dazed_spin`. Giran sobre el centro de cada ojo (§5): la izquierda en sentido horario y la derecha al revés, una vuelta cada 700 ms y en lineal (es la única excepción a «nada lineal»: un giro continuo).
| Mouth_Smile, Mouth_Open, Mouth_O, Mouth_Wobble | mouthSmile, mouthOpen, mouthO, mouthWobble |
| Mouth_Flat, Mouth_Small, Mouth_Pout, Mouth_Smirk | nuevos |

- Las cejas ya van dentro de cada ojo que las lleva (Angry, Focus, LookUp, Confused, Worried). `browL/R` desaparecen; reasigna sus claves al ojo que toque.
- Para cambiar de cara usa un grupo **Solo** (o la opacidad 0/1 en una sola clave, nunca un fundido largo).

## 5. Paso 4 — Pivotes

En px del SVG y en dp dentro de `beom`, con origen en los pies y y negativa hacia arriba. Fuente: `rig/beom_rig.json`.

| Hueso | Pivote SVG | Pivote dp | Notas |
|---|---|---|---|
| Head_Rig | 540, 790 | 0, −35,24 | cuello |
| Ear_L / Ear_R | 297, 280 · 783, 280 | ∓14,82, −66,34 | base de la oreja |
| Eye_L / Eye_R (bola) | 378, 503 · 699, 503 | −9,88 / 9,70, −52,74 | parpadeo = escala Y de `Eye_*_Ball` |
| Mouth | 540, 645 | 0, −44,09 | |
| Arm_L / Arm_R (hombro) | 370, 1000 · 710, 1000 | ∓10,37, −22,44 | |
| Fore_L / Fore_R (codo) | 396, 1165 · 684, 1165 | ∓8,78, −12,38 | |
| Paw_L / Paw_R (muñeca) | 416, 1252 · 664, 1252 | ∓7,56, −7,07 | |
| Tail_1 … Tail_5 | 830,1255 · 936.7,1224.3 · 950.7,1200.5 · 978.3,1132.6 · 957.4,1026.7 | 17,68,−6,89 · 24,19,−8,76 · 25,04,−10,21 · 26,73,−14,35 · 25,45,−20,81 | cadena base → punta |
| squash | 540, 1368 | 0, 0 | pies |
| Tail_Tip | 950, 975 | 25,00, −23,97 | punta de tail5: llama, vapor, humo y chispa |
| Eye_L/R_Dazed_spin | 378, 503 · 699, 503 | como los ojos | giro de las espirales |
| Cola en la carrera | raíz en 500, 1139 | −2,44, −13,96 | ver §9 `Run16` |

**Signos.** En Rive, como en el SVG, un ángulo positivo gira en sentido horario.
- `Arm_R` sube hacia fuera con ángulos **negativos**; `Arm_L`, con **positivos**.
- En reposo, los brazos están a 0° (verticales). El `15°` de reposo del Beom viejo es aquí 0°: `ángulo nuevo = ángulo viejo − 15°`, con el signo de cada lado.

**Límites seguros** (el arte aguanta sin enseñar huecos):

| Pieza | Límite |
|---|---|
| Cabeza | ±10° |
| Orejas | ±16° |
| Brazo | 0…165° hacia fuera |
| Codo | ±80° |
| Muñeca | ±25° |
| Cada tramo de cola | ±12° (±40° sumando los cinco) |
| squash | entre (1,18; 0,80) y (0,86; 1,20), los valores de §5 |

## 6. Paso 5 — Cómo se mueve un ser vivo (reglas para TODAS las animaciones)

1. **El torso manda.** `squash` / `jump` se mueven primero. La cabeza sigue con **60–90 ms** de retraso. Las orejas siguen a la cabeza con **60 ms** más y se pasan un **15–20 %**. La cola sigue al cuerpo empezando por la base, con **40–60 ms** por tramo.
2. **Nada sincronizado:** dos partes nunca empiezan ni acaban su clave en el mismo milisegundo, salvo los pies, que tocan el suelo a la vez.
3. **Nada lineal en movimiento orgánico.** Curvas del proyecto:
   - `EaseOut` (0.2, 0.8, 0.2, 1);
   - `EaseInOut` (0.4, 0, 0.2, 1);
   - `EaseIn` (0.5, 0, 1, 1);
   - `Spring` (0.34, 1.56, 0.64, 1);
   - para respiración y cola en reposo, el seno suave `(0.37, 0, 0.63, 1)`.
4. **Asentarse, no frenar en seco.** Tras un movimiento grande, cada apéndice hace 1–2 rebotes que se apagan:
   - 1.º, sobrepasa el **20 %** del recorrido;
   - 2.º, vuelve un **8 %** hacia el otro lado;
   - reposo en **180–260 ms** en total, la punta de la cola la última.
5. **Anticipación:** antes de saltar o levantar los brazos, 60–110 ms en sentido contrario (aplastar, bajar los brazos 5–8°).
6. **Estirar y aplastar con medida:** el volumen se conserva (sx × sy ≈ 1). Solo en saltos y aterrizajes.
7. **El reposo no se repite:** cada capa de reposo dura un periodo distinto y sin múltiplos comunes (§8), para que la combinación casi nunca se repita.
8. **No exagerar:** nada de rebotes infinitos ni giros mayores que los límites de §5.

## 7. Paso 6 — La cola (prioridad 1)

**Por qué no basta girar la cola entera:** el dueño quiere ver una ola que viaja de la base a la punta.

**Construcción.** `tail1…tail5` encadenados, cada uno girando en su pivote (§5).
- El arte ya viene cortado **por los anillos**: cada tramo es un anillo, y la costura coincide con el cambio de color.
- Cada tramo lleva escondida bajo el siguiente una tapa redonda de su color. Al doblarse no aparece hueco.
- **No añadas huesos** dentro de un tramo.
- Si `rive docs` permite atar los vértices de un trazo a huesos (deformación continua) y la prueba sale mejor, puedes usarlo, pero solo con estos 5 huesos.

**Amplitud.** La punta se mueve más que la base:

| tail1 | tail2 | tail3 | tail4 | tail5 |
|---|---|---|---|---|
| ±3° | ±5° | ±7° | ±9° | ±11° |

En cadena, la punta acaba barriendo ±35°.

**Retraso.** Cada tramo repite la curva del anterior con **+55 ms**, y la punta llega **220 ms** después de la base.

**Reposo (capa propia, `TailIdle`):**
- Dos ciclos superpuestos: uno de **1800 ms** con la amplitud de arriba, y uno lento de **4700 ms** con un tercio de la amplitud, que añade irregularidad.
- Curva seno suave en cada clave.
- Cada ~11 s, un **meneo** de la punta: tail4 y tail5 se pasan +6°, en 300 ms, y se asientan.
- Compara con `referencias/cola_ola_8_fotogramas.png` (0, 225 … 1575 ms).

**Reacción al cuerpo (inercia):**
- Cuando `jump` sube, la cola se queda atrás: la base +6°, y cada tramo siguiente un poco más y más tarde.
- Cuando el cuerpo frena o aterriza, la punta sigue y se asienta (§6.4).
- Al aplastar en el aterrizaje, la cola baja con 80 ms de retraso.

**`tail` (−1…1) del Beom viejo** → reparte el giro en la cadena, **sin girar la raíz ±18°**:
- tail1 = 4°·v, tail2 = 6°·v, tail3 = 8°·v, tail4 = 9°·v, tail5 = 10°·v;
- cada uno con +55 ms de retraso respecto al anterior.

**`tailPuff` (0…1):** escala 1 → 1,12 cada tramo sobre su pivote, la base primero, con +40 ms por tramo.

**Fuego de racha (`fire`, `Fire2…16`):** mueve `tailFlame` / `tfInner` a `Tail_Tip` (950, 975) px del SVG, hijo de `tail5`. Así la llama sigue la ola. Conserva su dibujo y sus colores enlazados a la paleta (en claro es azul).
- **La llama siempre apunta hacia arriba**, aunque la cola se doble o vaya en espejo en la carrera: pon a `tailFlame` una restricción de rotación (si `rive docs` la tiene) o una contrarrotación igual a la suma de los giros de la cola. Las referencias de `carrera/` y `especiales/` ya la muestran así.
- Tamaño de la llama: el mismo que hoy respecto al cuerpo (≈ 290 px de alto en el SVG con la escala del rig). En la carrera, al 75 %, para que no tape las patas.

**Comprobación:** captura base, medio y punta por separado. La cola se dobla de forma continua, la punta llega tarde, nunca atraviesa el cuerpo (la base queda tapada por `legBackR`) y se asienta al parar.

## 8. Paso 7 — Reposo (A0 Idle) con capas independientes

Cada capa es una animación en bucle en su propia capa de la máquina, y todas suenan a la vez:

| Capa | Qué hace | Periodo | Curva |
|---|---|---|---|
| Respiración | `squash` (1, 1) ↔ (0,985, 1,03). La cabeza sube 0,4 dp **90 ms después** | 2400 ms | seno suave |
| Cola | §7 | 1800 + 4700 ms | seno suave |
| Cabeza | inclinación 0 → +2° (900 ms, se queda 600) → −1,5° (1100 ms) → 0 | 5300 ms | EaseInOut |
| Peso | `art` x ±0,35 dp | 7100 ms | seno suave |
| Orejas | una oreja cada vez: +12° en 90 ms, −4° en 110 ms, 0 en 140 ms. Izquierda a los 2,9 s; derecha a 8,3 y 8,5 s (doble) | 11 300 ms | EaseOut + Spring |
| Parpadeo (`Blink`) | parpadeos a 3,1 / 7,4 / 7,65 (doble) / 12,9 s. Cada uno: escala Y de `Eye_*_Ball` 1 → 0,1 (50 ms, EaseIn) → 1 (70 ms, EaseOut). Solo con `eyesOpen` | 15 100 ms | — |

Las patas delanteras y traseras no se mueven en reposo, para que el apoyo se vea firme.

## 9. Paso 8 — Cada animación con el rig nuevo

Los **tiempos y momentos** son los de `games-characters.md` §5. Lo que cambia es **qué piezas** se mueven, y el desfase orgánico de §6 se añade **encima**.

**Mapeo de `BeomPose` al rig nuevo:**

| Canal | Ahora |
|---|---|
| `sx`, `sy` | `squash` |
| `y` | `jump` |
| `rot` | `squash` con pivote en (0, −22) dp |
| `tilt` | `head` |
| `earL`, `earR` | `earL`, `earR` |
| `armL`, `armR` | `armL` / `armR` (hombro); el codo y la muñeca siguen 40 y 80 ms después |
| `tail`, `tailPuff` | §7 |
| `eyes`, `mouth` | Solo de caras |
| `lookX`, `lookY` | `eyes` desplazado ±1,2 dp (no ±2: los ojos nuevos son más grandes) |
| `blush` | opacidad de `blush` (0,35…0,8) |

**Palmas.** Cuando un brazo pasa de 60° hacia fuera, cambia `Paw_*_top` → `Paw_*_pads` en una clave, en el fotograma de más velocidad. Al bajar, al revés.

**Poses clave** (gestos aprobados, ángulos en `gestos/gestos.json`):

| Gesto | Hombro / codo / muñeca | Cabeza | Ojos / boca | Orejas (L/R) | Cola (tramos) | Otros |
|---|---|---|---|---|---|---|
| **Señalar** (`PointAtAnswer` y la espera de A4) | armR −120 / −6 / 0, palma | +5° | eyesOpen mirando +14, −6 px (≈ +0,85, −0,37 dp) / Smile | 0 / +8 | 2, 4, 6, 8, 10 | — |
| **Escuchar** (`Listen`, A11) | armR −160 / +60 / +15, palma | +8° | Happy / Smile | −4 / +16 | −2…−6 | — |
| **Brazos arriba** (A3 en el aire, `LevelUp` paso 3, `Correct`) | armR −150 / −10, armL +150 / +10, palmas | — | Happy / Open | −10 / +10 | 3, 5, 7, 9, 12 | squash (0,97; 1,03), sparkles |
| **Bostezo** (`EndZero`) | como Brazos arriba | — | Shut / Open | +8 / −8 | — | squash (0,98; 1,02) |
| **Reverencia** (`EndWin` final) | — | baja 40 px (≈ 2,4 dp) | Happy / Smile | +12 / −12 (hacia atrás) | −2…−10 | squash (1,03; 0,96) |

**Animación por animación:**

**`Idle`** — §8.

**`Attention` (A1)**
- Cabeza +6° (120 ms, EaseOut), orejas +8° con 60 ms de retraso y rebote, eyesOpen y `look` siguiendo al dedo.
- Cola: tail1 +3°, que se propaga.
- Vuelta en 150 ms.

**`Correct` (A2/A3) y `CorrectTail`**
- Anticipación con aplastado; los brazos bajan −6°.
- Despegue con los brazos hacia **Brazos arriba** (el hombro primero, el codo +40 ms, la muñeca +80 ms, y la palma al pasar 60°). Ojos Happy, boca Open.
- En el aire, la cola se queda atrás (§7, inercia).
- Al aterrizar, aplastado (1,22; 0,78) y polvo `dust`, los brazos bajan a 15° con rebote y la cola se asienta la última. Rubor 1.
- La cola de la animación (`CorrectTail`) queda viva hasta ~4–6 s (D19-9): balanceo feliz, cola ±1,4 × la amplitud de reposo y una oreja que se mueve.

**`Wrong` (A4) y `EndLoseTail`**
- Susto: eyesWide, boca O y `tailPuff` 1.
- Se desinfla: cabeza 14°, orejas −30° con arrastre y cola caída (todos los tramos −6°, la punta la última).
- Tambaleo: Squeeze → Sleepy, boca Wobble. La gota `sweat` cae desde la sien.
- Espera: **Señalar** hacia la LearnCard. Nada de gestos de burla.

**`PointAtAnswer`** — pose **Señalar**. Entra en 260 ms (EaseOut, brazo por tramos), se mantiene con un pequeño vaivén de la muñeca ±4° cada 1,6 s.

**`Streak` (racha 5, 10…) y `StreakTail`**
- Como `Correct`, con doble salto o voltereta (`rot` −360°) según `games-characters.md` 5.3.
- En la voltereta, la cola **arrastra** y va 120 ms por detrás del giro.

**`LevelUp` y `LevelUpTail`**
- Giro `sx` 1 → 0,1 → 1 dos veces. Durante el giro, la cara cambia en el fotograma más estrecho.
- Cae en **Brazos arriba** con sparkles. Después, la cola feliz.

**`SessionEnd` / `EndWin` / `EndLose` / `EndZero` (+ `*Tail`)**
- `EndWin`: baile de la victoria (cabeza ±10° alternando con estirar/aplastar, la cola a contratiempo) y cierre con la **Reverencia**.
- `EndLose`: asiente dos veces y levanta un brazo a −100° con la palma.
- `EndZero`: **Bostezo** (600 ms) y saludo con el brazo.

**`Enter` (A8) y `EnterTail`**
- Dos saltitos desde la izquierda, con estirar/aplastar y la cola arrastrando.
- Al llegar, **saluda**: armR −150 y codo ±15° dos veces (400 ms), con palma.

**`Away`** — la salida inversa a `Enter`.

**`Sleep` / `Wake` (A9, apertura dormida D19-20)**
- `Sleep`: cabeza baja 1,5 dp, eyesShut, boca Smile, orejas +10° hacia fuera, la cola se enrosca (todos los tramos −8°, la punta la última) y respiración más lenta (3400 ms).
- `zzz` sube.
- `Wake`: respingo de 240 ms, eyesWide → eyesOpen y la cola se estira con ola.

**`Think` (A12, Teacher 2)**
- Ojos LookUp, boca Flat y `thinkDots`. Cabeza −4° hacia la pista.
- El brazo derecho a −110° con el codo +70° (la pata bajo la barbilla) en tres toques suaves.

**`Listen` (Teacher 1)** — pose **Escuchar**.

**`Answer` (Teacher 3)** — boca Open/Smile alternando a 180 ms, cabeza ±3° y un brazo a −60° con la palma (gesto de explicar).

**`Glance` / `GlanceTail` / `GlanceDal` (A5, A14)**
- Mira a Dal: `look` hacia arriba, cabeza −6° y orejas con retraso.
- La cola sigue en la ronda siguiente, como hoy.

**`FireNone`, `Fire2…Fire15`** — misma lógica; solo cambia dónde está la llama (§7).

---

### Racha 16: entrada, carrera, chapuzón, hollín y sacudida

La historia (prompt 19A-2, D19-24): una chispa de la fogata prende la cola de Beom → corre despavorido mientras dure la racha → si la pierde con 16 o más, Deung lo empapa, la llama se apaga con vapor y queda tiznado → con racha 3 se sacude el hollín. Los fotogramas clave de cada animación están en `especiales/` y `carrera/`, con su milisegundo. **Los milisegundos de abajo mandan; las imágenes enseñan cómo debe verse cada momento.**

Duraciones de hoy, que se conservan: `Fire16In` 600 ms, `Run16` bucle de 6 s (el recorrido), `Soaked` 1800 ms, `Sooty` 4 s, `SootyRest` bucle de 4 s, `ShakeOff` 667 ms.

**`Fire16In` (600 ms, `especiales/fire16in.png`)**
- **0 ms:** como esté en la racha 15.
- **100 ms:** aparece `Spark` en `Tail_Tip` (escala 0 → 1 en 60 ms, Spring). Beom mira hacia la cola: `look` +14, +6 px.
- **170 ms, el respingo:**
  - aplastado (1,08; 0,92) en 70 ms, EaseOut;
  - `eyesScared` y `mouthO` en una clave;
  - `Bristle_Head` y `Bristle_Body` de 0 a 1, con escala 0,6 → 1,1 → 1 entre 170 y 360 ms (Spring);
  - la llama nace: escala 0,1 → 0,25;
  - `Spark` se apaga entre 170 y 230 ms;
  - orejas −14 / +14.
- **330 ms, arriba del salto:**
  - `jump` sube 130 px (≈ 7,9 dp) y estira (0,94; 1,07);
  - brazos abiertos: armR −40 / codo +20, armL +40 / codo −20;
  - orejas −24 / +24, con 60 ms de retraso respecto a la cabeza;
  - la cola se queda atrás: tramos −6…−12°, la punta la última;
  - la llama, al 60 %.
- **450 ms, en el aire, se cambia al cuerpo de carrera** (el cambio no se ve porque va en pleno movimiento). En una clave:
  - se ocultan `body`, `legBackR`, `legBackL`, `armR`, `armL`, `Bristle_Body` y `Wet_Body_Hang`;
  - se muestran `run` > `Run_A` y `runFront` > `Run_A_arm`;
  - `head` va a y −101 px y gira −14°;
  - la cola pasa a su colocación de carrera (abajo);
  - boca `mouthOpen`.
- **600 ms:** cae en el contacto A de `Run16`, con polvo.

**`Run16` — la carrera (`carrera/run16_ciclo.png`, `beom_carrera_A/B.png`)**

El cuerpo de carrera es la pose 02 aprobada («salto feliz»): una pata abajo, la otra recogida y un brazo arriba. Lleva la cabeza oficial encima y la cola oficial detrás.
- **Dos dibujos:** `Run_A` y su espejo, `Run_B`, cada uno con su brazo de delante (`Run_A_arm`, `Run_B_arm`).
- **Ya están colocados** dentro de `art`: los pies tocan el suelo (y = 1368). No los muevas; anima `jump` y `squash`.
- **Cabeza:** y −101 px (≈ −6,16 dp) mientras dure la carrera. Gira −14° con `Run_A` y +14° con `Run_B`: así encaja con el cuello de cada dibujo.
- **Cola en la carrera:**
  - la raíz (pivote de tail1) va a (500, 1139) px;
  - rotación −30°;
  - **scaleX −1**, para que salga hacia atrás, a la izquierda;
  - tramos base 0, 0, +25, +30, +20°;
  - va detrás del cuerpo: se ve sobre todo la punta con la llama, como en las referencias.
- **Recorrido:** conserva las claves de hoy de `beom` (x, y, escala) y de `jump` (rotación: la inclinación hacia delante). Sustituye solo el vaivén de `jump` y y todo lo del cuerpo.

**Ciclo de una zancada (300 ms en bucle; un paso = 150 ms):**

| ms | Dibujo | Cuerpo | Cabeza | Detalle |
|---|---|---|---|---|
| 0 | A | contacto: aplastado (1,06; 0,94), `jump` 0 | −14° | `Dust_2` en el pie derecho |
| 40 | A | impulso: (1, 1), sube 45 px | −12° | |
| 75 | A | arriba: estirado (0,96; 1,05), sube 95 px | −10° | |
| 110 | A | cae: (1, 1), 50 px | −10° | |
| 150 | **B** | contacto, igual que en 0 | **+14°** en 40 ms, EaseOut (sacudón del paso) | `Dust_1` en el pie izquierdo |
| 190…260 | B | como 40…110 | +12…+10° | |

- **Cambio A ↔ B:** en una clave, justo en el contacto. Cambian a la vez `Run_A`/`Run_B` y `Run_A_arm`/`Run_B_arm`.
- **Orejas:** −22 / +22 (hacia atrás). Aletean ±6° siguiendo a la cabeza con 50 ms de retraso.
- **Cola:** ola rápida encima de los tramos base: amplitud 4, 6, 8, 10, 12°, periodo 300 ms y +45 ms por tramo. La punta, la última.
- **Llama:** siempre hacia arriba (§7), al 75 %. Parpadea con escala 0,9 ↔ 1,1 cada 117 ms; el núcleo, el doble de rápido. Es el ritmo de hoy, que no coincide con el paso.
- **Cara:** `eyesScared` con las pupilas temblando (§4) y `mouthOpen`. `Bristle_Head` encendido y vibrando: escala 1 ↔ 1,06 cada 67 ms.
- **Polvo:** en cada contacto, la nube del pie de apoyo pasa de escala 0,5 a 1,15 y de opacidad 0,85 a 0 en 400 ms, y se va 60 px hacia atrás.
- **Líneas de velocidad:** `Speed_1…3` se mueven −80 px y se apagan de 0,7 a 0 en 300 ms, escalonadas 100 ms, en bucle.
- **Sombra:** escala 1 en el contacto y 0,8 arriba.
- **Cómo montarlo:** si la máquina lo permite, el ciclo de 300 ms es una animación aparte (`Run16Cycle`) que suena a la vez que `Run16` en otra capa, con la misma condición. Si no, repite sus claves a lo largo de los 6 s de `Run16`.
- **Al terminar la carrera** (sale de `Run16` a `Soaked` u otra), todo vuelve en una clave al cuerpo sentado: lo contrario de 450 ms en `Fire16In`.

**`Soaked` (1800 ms, `especiales/soaked.png`)** — empieza en casa, sentado, como hoy (`beom` en x 200, y 470, escala 4 en la primera clave).

| ms | Qué pasa |
|---|---|
| 0 | Sentado (vuelta del cuerpo de carrera en una clave), `eyesScared`, `mouthWobble`, `bristle` encendido, llama al 70 %, orejas −20 / +20. Mira arriba: `look` 0, −8 px |
| 0–250 | Anticipación: (0,98; 1,02) |
| **250** | **¡Splash!** `Splash` a 1: la lámina (`Splash_sheet`) crece de 0,6 a 1,05 y a 1 entre 230 y 320 ms (Spring). Las gotas `Splash_drop_1…8` salen un 40 % hacia fuera desde la cabeza y caen 120 px (EaseIn); se apagan antes de 700 ms. Además: `eyesSqueeze`, aplastado (1,12; 0,88) en 80 ms (EaseOut) que vuelve a (1,04; 0,96) a los 420 ms, y `bristle` que se apaga entre 250 y 400 |
| 300–420 | La llama se apaga: escala 1 → 0,1 y opacidad → 0 (EaseIn). `Steam_1…3`: escala 0,4 → 1,3, suben 120 px y se apagan, escalonados 60 ms, hasta los 1000 ms |
| 330 | Capas mojadas a 1 en 80 ms: `Wet_Head`, `Wet_Head_Hang`, `Wet_Body`, `Wet_Body_Hang`. La lámina del splash baja 60 px y se apaga entre 330 y 520 ms: el agua escurre |
| 330–700 | Orejas caídas: −32 / +32, con arrastre y un rebote |
| 500–1800 | **Gotas:** cada `Drop_n` cae 160 px en 420 ms (EaseIn), se apaga al final y vuelve a su sitio. Escalonadas, sin dos a la vez: `Drop_1` a 500, `Drop_3` a 620, `Drop_5` a 700, `Drop_9` a 760, `Drop_2` a 880… `Puddle` aparece: opacidad 0 → 1 y escala x 0,6 → 1 (500–900 ms, EaseOut) |
| 600 | `Smoke_Tail`: las volutas suben 120 px, crecen a 1,4 y se apagan en 1,2 s; la segunda, 400 ms después |
| 700 | La cabeza baja 8 px (empapado) |
| 950 | `eyesDazed`, con las espirales girando. Hollín de 0 a 1 (950–1400 ms, EaseInOut): `Soot_Head`, `Singed`, `Soot_Ear_*`, `Soot_Body`, `Soot_Leg_*`, `Soot_Paw_*` y `Soot_Tail` |
| 1100–1700 | Se seca: las capas mojadas bajan de 1 a 0. El charco queda en 0,4 |
| 1400 | `Smoke_Head` (humo del pelo chamuscado) |
| 1800 | Tiznado y mareado: así empieza `Sooty` |

**`Sooty` (4 s, una vez, `especiales/sooty_shake.png`)**
- Hollín a 1 todo el rato.
- `eyesDazed` girando hasta 1,8 s; después `eyesHappy`: sonrisa de «uy». Boca Wobble.
- Humo: una voluta de `Smoke_Tail` (0,67–2,5 s) y una de `Smoke_Head` (0,4–2 s).
- El charco se apaga antes de 1,2 s. Orejas de −12 / +12 a −8 / +8.

**`SootyRest` (bucle de 4 s; racha 0, 1 y 2)**
- Hollín a 1. Casi siempre `eyesHappy`, con `eyesOpen` entre 2,5 y 3,33 s (mira alrededor). Boca Wobble.
- Un hilo de humo por vuelta, alternando: `Smoke_Tail` a 0,7 s y `Smoke_Head` a 2,9 s.
- El reposo en capas de §8 sigue debajo, sin sincronizarse con este bucle.

**`ShakeOff` (667 ms; con racha 3)**
- **0 ms:** `eyesSqueeze`, aplastado (1,06; 0,94), orejas −10 / +10.
- **0–360 ms, la sacudida, como un perro mojado:**
  - el torso (`squash`, pivote (0, −22) dp) gira +6, −5, +4, −3, +2, 0° en medios ciclos de 60 ms;
  - la cabeza hace lo mismo con +10, −9, +8, −7, +5, −3, 0° y 40 ms de retraso;
  - las orejas aletean al revés que la cabeza, con 60 ms más y pasándose un 20 %;
  - la cola latiguea de la base a la punta.
- **60–470 ms, se va el hollín:**
  - todas las capas `Soot_*` y `Singed` de 1 a 0 (EaseIn);
  - `Soot_Flecks`: cada `Fleck_n` sale del centro del cuerpo (540, 900) a escala 0,5, vuela hasta donde está dibujado en 300 ms (EaseOut) y se apaga en 200 ms; escalonados 20 ms;
  - `Soot_Puff_1/2` en los pies: escala 0,5 → 1,2 y opacidad 0,7 → 0 en 400 ms, desde los 80 ms.
- **470 ms:** `eyesHappy` y `mouthSmile`. `sparkles` pequeños entre 520 y 667 ms.
- **667 ms:** reposo normal.

**«Quitar animaciones» en estos estados:**

| Estado | Fotograma fijo |
|---|---|
| `Fire16In` / `Run16` | el contacto A, quieto en casa, con la llama |
| `Soaked` / `Sooty` / `SootyRest` | tiznado con `eyesHappy`, sin gotas ni humo |
| `ShakeOff` | limpio |

**`OverNone`, `Wait400`, `ModeNone`** — utilidades: conserva su función.

**«Quitar animaciones»**
- Sigue igual: tras cada cambio, la máquina avanza 400 ms y se dibuja un fotograma.
- Comprueba que ese fotograma de cada estado muestra la cara correcta y la cola quieta.

## 10. Paso 9 — Máquina de estados

- **Mismas capas, mismos inputs, mismas transiciones lógicas.**
- Añade capas solo para el reposo independiente (§8): `TailIdle`, `HeadIdle`, `EarIdle` y `Weight`. Se apagan o bajan de peso mientras suena una animación de cuerpo, sin cortes.
- Transiciones con mezcla de **100–200 ms**: ningún salto de pose. Un evento nuevo corta la cola del anterior sin saltos (D19-9).
- Las caras cambian en una clave, sin fundidos.

## 11. Paso 10 — Validación (no des la tarea por hecha solo porque se mueve)

1. Tras cada paso, `rive . --verify` y `rive inspect . --summary`: cero problemas.
2. Con `rive . --commands`, captura y deja en el PR:
   - la cola en reposo a 0, 225 … 1575 ms, junto a la referencia;
   - un `Correct` completo cada 60 ms;
   - `Wrong` hasta la espera con **Señalar**;
   - `LevelUp`;
   - `Sleep` → `Wake`;
   - `Enter`;
   - `Listen` / `Think` / `Answer`;
   - `Fire16In` cada 50 ms y una zancada de `Run16` cada 25 ms, junto a `carrera/run16_ciclo.png`;
   - `Soaked` cada 100 ms, junto a `especiales/soaked.png`;
   - `Sooty` → `SootyRest` → `ShakeOff`, junto a `especiales/sooty_shake.png`;
   - el fotograma fijo de «Quitar animaciones» de cada estado.
3. Revisa tramo por tramo:
   - la cola se dobla seguida;
   - la punta llega tarde;
   - no hay huecos en hombros, codos, orejas ni cola;
   - la cola no atraviesa el cuerpo;
   - las palmas cambian sin parpadeo raro;
   - en la carrera, el cuello no se abre en ningún fotograma (la cabeza tapa siempre el borde del cuerpo) y el cambio A ↔ B no salta de sitio;
   - la llama apunta siempre hacia arriba;
   - en reposo no asoma ninguna capa especial (todas a 0).
4. **Comparación:** la misma secuencia con el Beom viejo y el nuevo, una al lado de la otra.
5. **En el OPPO:**
   - `./gradlew assembleDebug` y `android run`;
   - Games completo (apertura, aciertos, fallo, racha 5 y 16, subir de nivel, fin) y Teacher (0–3);
   - paletas oscura y atardecer: Beom conserva sus propios colores en las dos (propuesta; confírmalo con el dueño en el PR).
6. **Rendimiento** (build `benchmark`, Macrobenchmark `gamesFrames`, racha 16, modo avión como en D19-24): P90 ≤ 8,4 ms y P99 ≤ 13,5 ms, con memoria y tamaño del `.riv` en el PR. Si no llega, para y pide la versión ligera (§3.5).
7. Compila `scene.riv` como en D19-24 (`rive --publish`, sin scripts ni subidas).

## 12. Entrega

- PR en `fase-20-beom-oficial` con:
  - el informe del paso 1;
  - las decisiones (D20-1…), para `docs/DECISIONS.md`;
  - las capturas del paso 10;
  - las medidas (también con la carrera en marcha);
  - cualquier pieza que no haya servido, para pedírsela a la sesión de diseño.
- **No mergear** hasta que el dueño lo confirme en esta tarea.

---

## Anexo A — Texto del dueño (manda sobre cualquier duda de movimiento)

> # RIVE ANIMATION QUALITY — ORGANIC, LIFELIKE CHARACTER MOVEMENT
>
> The tiger mascot currently has robotic and mechanical animations. For example, when the tail moves, it behaves like a rigid object rotating around a fixed anchor attached to the body. The base moves, but the rest of the tail looks frozen and does not follow naturally. I DO NOT WANT THIS TYPE OF ANIMATION. I want the character to feel alive, as if it were a real living creature translated into a polished 2D animated mascot. The animation must feel fluid, organic, responsive, and natural — not like separate body parts controlled by mechanical rotations.
>
> **1. Fix the tail animation first.** Do not simply rotate the entire tail around its attachment point. The tail must behave like a flexible, living appendage: multiple independently controllable sections; movement starts at the base and propagates toward the tip; each section follows the previous one with a slight delay; the tip has more freedom and flexibility than the base; the tip continues moving briefly after the base starts slowing down; the tail naturally bends and changes curvature throughout the animation; subtle secondary motion even when idle; it reacts naturally to changes in the character's body position. Use Follow Through, Overlapping Action, Secondary Motion, Organic Easing and subtle Squash and Stretch. The tail must not look like a rigid stick, a mechanical arm, or a pendulum.
>
> **2. Understand the actual Rive rig before changing it:** inspect the existing file, the tail hierarchy, bones, constraints, pivots and keyframes; identify why the tail behaves like a rigid object; decide between a better bone hierarchy, mesh deformation, additional control points or a combination. Do not add unnecessary bones. Choose the simplest solution that produces convincing organic movement. Preserve the existing artwork and proportions.
>
> **3. Tail characteristics:** stable attachment, flexible base, smooth middle, flexible tip with more pronounced secondary motion; the base moves less than the tip; avoid all sections rotating simultaneously; natural variation in amplitude, timing and direction; no perfectly repetitive cycles.
>
> **4. Organic motion for the whole character.** Idle: gentle breathing, natural blinking at irregular intervals, small head adjustments, slight ear movements, subtle tail movement, small weight shifts, minor paw or shoulder adjustments; avoid every part moving in one synchronized loop. Body movement: the torso leads, the head follows, the ears react with slight delay, the tail responds to acceleration and deceleration, the paws keep believable ground contact. One connected living creature, not a collection of independent objects.
>
> **5. Timing:** avoid linear interpolation, constant-speed rotations, perfectly synchronized parts, abrupt direction changes, repetitive identical idle cycles, excessive bouncing and over-exaggeration. Use easing, overlap, timing offsets, anticipation, acceleration, deceleration and follow-through. Fluidity is not just faster or slower.
>
> **6. Validation:** preview inside Rive; inspect base, middle and tip separately; check continuous bending; the tip follows the base with natural delay; check transitions; no unexpected body intersection; compare against the previous animation. Not complete just because the tail moves — it must look and feel organic.
>
> **7. Restrictions:** preserve the approved design; do not redesign or replace the character; do not break existing animation states; do not modify unrelated Android features; inspect the real Rive structure first; use the existing Rive workflow and validate the final `.riv`.
>
> **Final target:** a natural wave travels from the base to the tip; when the character stops, the tail settles instead of stopping instantly; even in idle, subtle independent movements make it feel alive. *Think of animating a living animal, not rotating individual vector objects.*

## Anexo B — Prompt corto para arrancar

> Lee `design/beom-rive.md` y ejecútalo paso a paso, empezando por el paso 1 (inspección). No cambies nada del `.rml` hasta haberme enseñado el informe del paso 1 y la vía de importación del paso 2. Sigue `CLAUDE.md` y `design/rive/beom/AGENTS.md`. Rama `fase-20-beom-oficial`; no mergees sin mi confirmación.
