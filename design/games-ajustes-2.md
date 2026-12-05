# Ficha: ajustes de Games, ronda 2 (0.17.1, dueño, 2026-12-04) — GA-23…GA-36

> **Solo esto.** Nada fuera de esta lista cambia. Manda sobre `design/games-ajustes.md`, `design/games.md`, `design/games-minigames.md`, `design/games-characters.md` y `design/beta.md` donde los contradiga. Textos en inglés con su coreano.
> **Pruebas en el teléfono:** solo de los juegos y piezas que toca esta ficha (cinta, teclado, Conjugation Runner, Hangman, Word Match, Crossword, Wordle, Word Recall, el orden de los juegos y la escena). Las pruebas automáticas de siempre (`test`, `lint`, CI) corren enteras.
> **Sin vibración:** «vibrar» en esta ficha es la animación `Shake` en pantalla. **El teléfono nunca vibra.**

---

## 1 · Cinta de resultado (todos los juegos)

### GA-23 · Título con el coreano a la derecha
- En la cinta, el título (*Correct!*, *Not quite*, *Time's up*, las frases de racha…) lleva su coreano **a la derecha, en la misma línea**, separado por 8 dp: **Correct!** 정답!
- Es una excepción a GA-02, solo para el título de la cinta. El resto de la cinta no cambia.

### GA-24 · Flecha en lugar de Next
- Fuera el botón **Next**. En su sitio va un **botón redondo de 40 dp** (zona táctil de 48 dp), con el icono `arrow-right` de 24 dp en blanco.
- El relleno del botón sigue el tono de la cinta: `correct-deco` (ganada), `wrong-border` (perdida o tiempo), `tint-border` (neutra) o `warn` (GA-31).
- **Hace lo mismo:** al tocarlo (o al tocar la cinta) se pasa al siguiente juego. TalkBack: *Next*.

---

## 2 · Teclado coreano (Hangul Typing, Hangul Wordle, Crossword)

### GA-25 · Un poco más arriba y siempre igual
- El teclado sube **16 dp** sobre el inset de gestos. Hoy está pegado a la barra del teléfono.
- **Sin la tecla Space en ningún juego.** Ningún juego la necesita: en Typing los espacios no cuentan, y Wordle y Crossword son palabras sueltas.
  - Code lo comprueba antes de quitarla.
  - **Si algún juego sí la necesita, la tecla se queda en los tres** y Code avisa.
- **La fila 4 está en los tres juegos y mide siempre lo mismo**, para que ninguna tecla cambie de sitio:
  - **Check** a la derecha (96 dp) en Typing y Wordle;
  - en Crossword, la fila queda vacía (GA-30).
- Las filas 1–3, el ⇧ y el ⌫ no cambian.

### GA-26 · Hangul Wordle no deja escribir (error)
- Hoy no se puede escribir: tocar una casilla o el teclado no hace nada.
- **Se reproduce primero en la app QA.** Luego, una prueba que falle por este error, el arreglo y la prueba en verde.
- Comprueba en el OPPO una partida entera: escribir, borrar, Check, colores de las letras, ganar y perder.

---

## 3 · Conjugation Runner · 활용 달리기

### GA-27 · Se desvanecen, no caen
- **Instrucción:** *Tap the right form before it disappears.* con 사라지기 전에 맞는 형태를 누르세요 debajo.
- Las 3 o 4 formas **se quedan quietas** en su sitio, sin caer.
- Pierden opacidad de forma lineal, **de 1 a 0**, en el **mismo tiempo** que hoy tardan en caer (`fallMs` de cada nivel). Con opacidad 0 se acaba el tiempo, como hoy al tocar el fondo.
- Se pueden tocar mientras se ven. La pausa congela la opacidad y se sigue desde ahí.
- Con *Quitar animaciones*, como hoy: el contador de 5 s, sin desvanecerse.

---

## 4 · Hangul Hangman · 행맨

### GA-28 · Instrucción más corta
- La instrucción pasa a ser *Find the word.*, con 단어를 찾으세요 debajo.
- Los faroles y sus animaciones **no cambian**.

### GA-29 · Tecla equivocada: aviso corto, no se queda roja
- Al tocar una tecla que no está en la palabra:
  - `Shake` de la tecla;
  - a la vez, un **borde `wrong-border`** que dura lo mismo que el `Shake` (≈ 300 ms);
  - después vuelve a su estado normal. **No queda roja ni deshabilitada.**
- **Se puede volver a tocar:** vuelve el `Shake` con su borde.
- **Solo el primer toque de cada tecla equivocada apaga un farol.** Repetirla no cuesta otro, porque ya sabías que no era. Es como el aviso de pareja mal en Word Match.

---

## 5 · Word Match · 짝 맞추기

### GA-30 · Sin pistas hasta la última unión
- **Cada unión** se ve igual, sin decir si está bien:
  - la línea en `brand`;
  - las dos fichas con borde `brand` y opacidad normal.
  
  No hay `Pop`, ni `Shake`, ni colores.
- Antes de la última unión, **tocar una ficha unida deshace su par**: la línea se retrae y las dos fichas quedan libres.
- **Al hacer la última unión se revisa todo, en ola de arriba abajo:**
  - las correctas pasan a `correct-deco`;
  - las incorrectas a `wrong-border`.

### GA-31 · Resultado y cinta
- **100 % bien → *won*.**
  - La cinta lleva solo la frase de ánimo (*Correct!*, *Three in a row!*…), **sin palabras ni traducciones**.
  - Si después sale la tarjeta de aprendizaje, en Word Match tampoco lleva palabra, significado ni voz.
- **Uno o más mal → *lost*.** Se pierde la racha.
  - La cinta va en **amarillo**: fondo `warn-fill`, borde y flecha `warn`.
  - Título: *Not quite* 아쉬워요. Debajo, **todas las uniones correctas**, una por fila (`한국어 = English`), y las que fallaste, marcadas con `x`.
- *(Cambia la regla de hoy, que daba *won* con 2 fallos o menos.)*

---

## 6 · Crossword · 십자말풀이

### GA-32 · Sin botones y con todas las pistas a la vista
- Fuera los botones **Check** y **Done**.
- **Se revisa solo** cuando todas las casillas tienen letra.
  - Todo bien → *won*.
  - Si hay **una palabra mal → *lost***: se pierde la racha y la cinta (GA-03) lista cada palabra mal con su respuesta.
- **Pistas fijas:** todas las pistas en inglés, siempre visibles, entre la cuadrícula y el teclado.
  - Cada una lleva su número y su texto (`body`, 14 sp), **sin *Across* ni *Down***.
  - La pista de la palabra seleccionada lleva fondo `tint` y borde `brand`.
  - Si no caben, la lista se desplaza dentro de su espacio.
- **La cuadrícula, un 15 % más grande**: las casillas crecen en la misma proporción.
- **Palabra completa y correcta:** sigue poniéndose en verde (`correct-deco`), **sin la palomita**.
- La fila 4 del teclado va vacía (GA-25).

---

## 7 · La racha es una fogata

### GA-33 · Fuera la píldora de racha
- Se quita la píldora de racha (llama y número) de la esquina superior derecha de la barra de Games. La de aciertos (✓) se queda.
- TalkBack sigue diciendo *Streak {n}*, ahora desde la escena.
- La llama de racha de Deung (`games-characters.md` 5.3) **no cambia**.

### GA-34 · La fogata (escena, junto a Beom)
- **Dónde:** en la meseta, a la izquierda de Beom. Base centrada en **(104, 166)** sobre 411 × 196 dp. Crece hacia arriba. Con racha 15 llega como mucho a y = 92.
- **Colores (solo los de `games`, blanco y `action`):**
  - palos y piedras: `night-shade`, con las puntas en `night-deep`;
  - fuego: `lantern-red` fuera, `lantern` en medio y núcleo blanco;
  - brasas y chispas: `lantern`;
  - humo: `sky-light` al 30–50 %;
  - agua: `sky-mid`;
  - vapor: blanco al 40 %;
  - halo: radial `lantern` al 25 % → 0 %.
- **Racha 0–1:** no hay fogata.

**Los 14 estados.** Cada uno es un bucle propio. Beom y Deung cambian de gesto con el fuego; el movimiento en reposo (A0) sigue debajo.

| Racha | Fogata | Beom | Deung |
|---|---|---|---|
| 2 | 3 palos en tipi (18 dp). Un hilo de humo fino que sube 20 dp y se desvanece (bucle de 1,6 s) | Mira el humo (`lookX` hacia él) y olfatea: la nariz sube y baja 1 dp dos veces cada 3 s | Se acerca 6 dp hacia la fogata |
| 3 | + chispas: 1–2 cada 600 ms, saltan 8–14 dp. El humo sigue | Se agacha (`(1.06, 0.94)`) y sopla: la boca en O cada 2,4 s | `glow` 1.2 |
| 4 | Llama pequeña de 8 × 12 que parpadea (alto × 0.9…1.1, 300 ms) | Pone las patas hacia el fuego para calentarse (brazos 60°) | Flota a x = 180, más cerca |
| 5 | Llama de 12 × 18, con 2 lenguas | Sonríe con los ojos `Happy` y la cola feliz (`tail` ±1, 600 ms) | Sube y baja al ritmo de la llama |
| 6 | Llama de 14 × 22, 3 chispas por segundo y brasas bajo los palos | Aplaude: brazos a 90°, dos palmadas cada 3 s | `glow` 1.25 y un destello cada 3 s |
| 7 | Llama de 16 × 26 con 3 lenguas y 2 hilos de humo | Baila de lado a lado (`tilt` ±6°, 800 ms) | Gira alrededor de la fogata (órbita de radio 24 dp, 3 s) |
| 8 | Llama de 18 × 30, un cuarto palo y halo de 40 dp | Salto pequeño (`y` 6) cada 1,6 s | `glow` 1.3 |
| 9 | Llama de 20 × 34 con chispas en espiral | Brazos arriba (150°), balanceándose | Dibuja un óvalo sobre el fuego |
| 10 | Llama de 22 × 38, halo de 52 dp y un anillo de 5 piedras | Salto doble cada 4 s | Suelta un farolillo pequeño que sube cada 4 s |
| 11 | Llama de 26 × 44 de la que se sueltan 2 llamitas que suben | Se seca la frente: una gota `sky-mid` cada 3 s, por el calor | Se abanica: `tilt` ±10° rápido, ojos `Wide` |
| 12 | Llama de 30 × 50 y halo de 64 dp, que tiñe a Beom (`lantern` al 15 %) | Da un paso atrás (−6 dp), con las orejas atrás y los ojos `Wide` | Se aleja 8 dp |
| 13 | Llama de 34 × 56, chispas grandes y una columna de humo | Se tapa los ojos con una pata y asoma cada 2 s | Tiembla (`tilt` ±4°, 120 ms) |
| 14 | Llama de 38 × 62 con destellos | Corre en el sitio, nervioso (piernas alternas, 200 ms) | Busca de lado a lado (±16 dp, 1,2 s) |
| **15 y más** | **Fuego inmenso** de 46 × 74 con halo de 90 dp. Al caerle agua, chisporrotea y suelta vapor blanco, pero **no se apaga** | **Corre en círculo** alrededor de la fogata (elipse de 36 × 8 dp, 1,6 s), dejando nubes de polvo | **Le echa agua:** se inclina 100° sobre el fuego y caen gotas `sky-mid` en arco (6 por ciclo), cada 2,4 s |

- **Subir de estado:** el fuego crece al tamaño nuevo en 300 ms `Spring` y entra el gesto nuevo (150 ms). Va encima de A3, sin alargarla.
- **Se pierde la racha** (de ≥ 2 a 0):
  - el fuego se apaga en 300 ms;
  - sube un anillo de humo (`sky-light` 30 %, de 6 a 20 dp, 400 ms);
  - los palos se desvanecen en 600 ms;
  - Beom mira 300 ms (`lookX`).
  
  Va dentro de A4, sin alargarla.
- **Rendimiento:**
  - un solo `Canvas`, el de la escena;
  - fogata ≤ 24 operaciones de dibujo;
  - las partículas (chispas, humo, gotas, polvo) comparten el tope de 32 de la escena;
  - con racha 15, CPU por fotograma en el macrobenchmark de Games: **P90 ≤ 8,4 ms y P99 ≤ 13,5 ms** (la referencia). Si se pasa, primero se quitan el humo extra y el polvo.
- **Quitar animaciones / `LocalFrozenMotion`:** un fotograma fijo por estado (fuego al tamaño del estado y la pose principal de Beom y Deung), sin bucles.
- **Bucles:** se paran fuera de `RESUMED`, en pausa y con la hoja de pausa abierta, como los demás.

---

## 8 · Word Recall · 순서 기억하기

### GA-35 · Palabras de más en la bandeja
- Al reconstruir, la bandeja trae las palabras de la secuencia **más algunas que no salieron**:
  - nivel 1: 2 de más;
  - niveles 2 y 3: 3 de más.
  
  Hay que recordar **qué palabras salieron y en qué orden**.
- Las de más salen de tus notas con las mismas reglas que las de la secuencia: 1–3 bloques, primer bloque distinto de todas las demás, nunca una igual a otra.
- **Tocar una que no salió es un fallo:** `Shake`, queda *Incorrecta* 500 ms y vuelve a su estado normal. Cuenta como los demás fallos (al segundo, *lost*).
- **Al ganar o perder,** las de más se desvanecen (`Exit`). La cinta lista los fallos (GA-03).
- Las fichas van en la FlowRow centrada de siempre, barajadas con las de la secuencia. Las fases de mostrar y memorizar no cambian.

---

## 9 · Qué juego sale después (todas las sesiones)

### GA-36 · Sin repetir, y el reciente vuelve poco a poco
- En `selectGame` (`Selection.kt`), la regla de cuánto hace que salió cada juego se cambia **solo por esta**:

  | El juego salió… | Su peso |
  |---|---|
  | en la ronda anterior | **0**: no puede salir |
  | hace 2 rondas | **× 0.5** |
  | hace 3 rondas o más, o no ha salido | **× 1**, como los demás |

- Sale la bonificación de 1,5 para los juegos que aún no han salido. Así, a la tercera ronda todos parten igual.
- **El resto de la selección no cambia:** juegos de otro gesto, la habilidad no reciente × 1,4, cuántos elementos tiene cada juego, y los juegos suaves cuando llevas dos rondas perdidas.
- Si solo hay un juego disponible, puede repetirse (como hoy).
- **Pruebas (unitarias, con `Random` sembrado):**
  - 10 000 sorteos: el anterior sale 0 veces;
  - el de hace 2 rondas sale ≈ la mitad que uno igual a él;
  - el de hace 3 rondas, ≈ igual.
