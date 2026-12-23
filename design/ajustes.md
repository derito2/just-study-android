# Ficha: ajustes del dueño (después de 0.12.0)

Pedidos por el dueño el 2026-11-22. **Esta ficha manda sobre `shell.md`, `dashboard.md`, `library.md`, `flashcards.md`, `quiz.md`, `teacher.md` y `polish.md` donde las contradiga.** Pantalla de 411 × 905 dp. Iconos de Lucide. Labels en Title Case. Ningún color ni token nuevo: solo los de `tokens.json` v2.

El dueño cambia aquí reglas que antes eran fijas: **la barra inferior** (AJ-01) y **el tamaño de *Generate quiz*** (AJ-30, contra P-01/P-30).

Los ID (`AJ-xx`) son los que usan el prompt y los PR.

---

## 1 · Navegación

### AJ-01 · Barra inferior con 7 destinos y desplazamiento horizontal
- **Desde D022 manda `design/barra-media-luna.md`:** deslizada hacia arriba, la barra se abre en media luna con 14 iconos. La barra cerrada no cambia.
- Orden: **Dash** `layout-grid` · **Library** `book-text` · **Flashcards** `layers` · **Quiz** `rocket` · **Teacher** `graduation-cap` · **Games** `gamepad-2` · **Grammar** `languages`.
- **Dash** es solo la etiqueta visible. Para TalkBack sigue siendo *Dashboard*.
- **Quiz** cambia de icono: `circle-help` → `rocket`. Se añade `design/icons/rocket.svg`, descargado de Lucide (ISC) y convertido a `ImageVector`, como los demás.
- La barra se desplaza en horizontal: `Row` con `horizontalScroll`, sin `NavigationBar` de ancho repartido. Cada destino mide **76 dp** de ancho. En 411 dp se ven 5 enteros y medio *Games*: ese medio es la pista de que hay más. No lleva flechas ni puntos.
- Al elegir un destino que no está entero a la vista, la barra se desplaza hasta que lo esté (`animateScrollTo`, 240 ms; con *Quitar animaciones*, al instante).
- No cambia nada más: el alto (80 dp + inset), el fondo `action`, las etiquetas `nav-label` blancas, el indicador `nav-active` de 64 × 32 dp, el trazo 2.5 del activo ni la animación del icono.
- **0.21.2 B2 (D0212-7), manda sobre lo de abajo:** 5 destinos a partes iguales, sin desplazamiento (Dash, Library, Flash, Quiz, Teacher); Games y Grammar en More, provisional (Grammar encima de la pestaña actual, como Calendar). Barra de 56 dp; iconos 24 dp (26 en la burbuja de 44 dp); título 11 sp a 2 dp del icono (el seleccionado, a 2 dp del borde de la muesca); aire de la muesca 9 dp. Teacher deja abajo los 20 dp que sobresale la burbuja.
- **0.21.2 (D0212-3…5), sustituye lo anterior en tamaños e indicador:**
  - Alto **64 dp** + inset; iconos **20 dp** (22 dp en la burbuja); `nav-label` **11 sp** (700), una línea con «…» si no cabe. **«Flash»** en la barra; TalkBack dice *Flashcards*.
  - El activo va en una **burbuja** de 44 dp `nav-active` que sube 20 dp sobre el borde, con su icono blanco a 22 dp y trazo 2.5. La barra tiene una **muesca** de la forma de la propia barra (un `Path`): semicírculo con 6 dp de aire y esquinas redondeadas de 8 dp con el borde. La burbuja y la muesca siguen al destino al desplazar la fila. El alto de la barra no cambia: los 20 dp se dibujan encima del contenido.
  - **Movimiento** (`EaseInOut`, 400 ms, sin rebote): una sola burbuja que se desliza al nuevo destino con la muesca; el icono nuevo sube (−21 dp, ×1.1) y al llegar hace un pop (0.5 → 1.15 → 1, −20° → 6° → 0°, 460 ms) y su animación Lucide; el título del activo baja 3 dp, el del anterior vuelve arriba y su icono baja a la barra. Games solo hace el pop. Al abrir la app, todo en su sitio sin animación; con *Quitar animaciones*, salta al final. Sin vibración.
- **Games** sigue abriendo su pantalla completa, sin barra, encima del destino actual (`Screen.Games`), igual que hoy desde More. Al salir se vuelve al destino que había. En la barra, Games nunca queda marcado como activo.
- **Grammar** pasa a ser un destino de la barra (`TopLevel.Grammar`): sin flecha atrás y con **More** a la derecha de JsTopBar, como Library. El contenido no cambia. Su *Open Library* del estado vacío lleva a Library.

### AJ-02 · MoreSheet
**Desde D022-13:** solo Quiz Guide, Dark mode y Settings; lo demás está en la media luna.

Orden nuevo: **Calendar** `calendar-days` 달력 · **Quiz Guide** `book-open-text` 퀴즈 안내 (nuevo, AJ-40) · divisor · **Dark mode** `moon` + ThemeSwitch · **Settings** `settings` 설정.
Se quitan **Games** y **Grammar**. `book-open-text` entra en `design/icons/` igual que `rocket`.

---

## 2 · Dashboard

### AJ-10 · Sin resumen semanal
- Se quita la caja del resumen semanal (uso 8 del plan, 10.1: *"…keep practicing that grammar point"*, con AiMark *not from your notes*).
- Tampoco se genera: sin esa caja no se le pide nada a Nano. Hay que quitar la llamada y la ruta de `DashboardViewModel` que la pide. Su prueba se borra o se cambia a «no se pide».
- El resto del Dashboard no cambia.

---

## 3 · Library

### AJ-20 · Library como en 0.11.0
- Se deshace el commit `e45d895` (P-20, P-22 y P-23) **en `LibraryScreen.kt`, `DocumentCard.kt` y `LibraryViewModel.kt`**:
  - *All vocabulary* vuelve a ser el botón amarillo (`Fix`) de ancho completo;
  - la tarjeta de documento vuelve a ser la de 0.11.0, con sus botones y su borrar;
  - el estado vacío vuelve a ser la línea *No documents yet. Upload a PDF and get to work.*
- **Se queda:**
  - el enlace *How to write notes: Notes template* bajo esa línea (`library.md`, *Sin documentos*);
  - el buscador arriba en la pantalla *All vocabulary* (P-21, es otra pantalla).
- **Referencia:** las capturas `library_*.png` de `73fb5eb` (0.11.1, misma Library que 0.11.0). Las nuevas deben ser iguales a esas. Lo único distinto permitido es el enlace del estado vacío y las diferencias que traigan componentes comunes cambiados después (Pill, nombres sin `.pdf`): se listan en el PR.

---

## 4 · Flashcards

### AJ-25 · Encabezado
- *Continue flashcards* · 단어 카드 계속하기 → **Decks Created** · 만든 덱.
- A la derecha, dos iconos de 24 dp con zona táctil de 48 dp, en este orden:
  1. **`sliders-horizontal`**: cambia la vista de los mazos entre **cuadrícula** (la de hoy) y **lista** (AJ-27).
     - Color `control`.
     - TalkBack: *Show decks as a list* / *Show decks as a grid*.
     - La vista elegida se recuerda (DataStore, `decksLayout` = `grid` | `list`; por defecto `grid`).
     - Solo cambia cómo se ven: mismos datos y mismas acciones.
  2. **`square-pen`**: el modo edición.
     - Apagado: `control`, TalkBack *Edit decks*.
     - Encendido: **`action`** (azul), TalkBack *Done editing decks* y estado *on*.
     - Se toca otra vez para salir. **Ya no hay botón *Done*.**
- `sliders-horizontal` sigue activo en modo edición.

### AJ-26 · Modo edición
- **Sin *Done*** (AJ-25) y **sin** la línea *Drag to move · tap the name to rename* dentro de cada mazo.
- El párrafo de arriba (*Tap a name to rename. Hold and drag to move or combine decks.*) se queda.
- **Borrar:** en la esquina superior derecha de cada mazo, una cruz **`x`**:
  - 20 dp, `wrong-ink`, zona táctil de 48 dp;
  - TalkBack *Delete {mazo}*;
  - abre el diálogo de siempre.
  - Sustituye a `trash-2`, que desaparece de los mazos.
  - Solo se ve en modo edición.
  - Si el mazo lleva el icono de Teacher, ese icono se corre a la izquierda de la cruz.
- En la cuadrícula, *Continue* se oculta en modo edición, pero **su hueco se mantiene** (invisible); en la lista, lo mismo con la flecha. El mazo no cambia de tamaño (AJ-28).
- Arrastrar para mover o combinar y tocar el nombre para renombrar siguen igual, en las dos vistas.

### AJ-27 · Vista de lista
Una fila por mazo, a ancho completo, con el marco de tarjeta de siempre: borde 2 dp `line`, radio 16, relleno 12 dp, 8 dp entre filas. **Sin botón *Continue*:** en su lugar va una flecha, y **toda la fila abre el mazo** (dueño, 2026-11-22).

```
┌──────────────────────────────────────────────────────┐
│ Anki_vocabulary_1  │ 212 │  0  │  1  │      ›   │
│ (213 cards)        │ NEW │STUDY│ DUE │          │
└──────────────────────────────────────────────────────┘
```

De izquierda a derecha, con divisores verticales de 2 dp `line` entre el nombre y las cifras, y entre las cifras y lo que sigue:
1. **Nombre** (`body-bold`, una línea, AJ-29) y debajo el `Pill neutral` *{n} cards*. Ocupa el ancho que sobra (`weight(1f)`).
2. **New · Study · Due**:
   - tres columnas de 44 dp;
   - dígito de 20 sp (800) y etiqueta `label-caps` de 10.5 sp;
   - colores de P-25: `correct-ink`, `count-learn` y `wrong-ink`.
3. **Última palabra / *Not studied yet.***: solo si la fila mide **560 dp o más** (tableta, horizontal), con `weight(1f)` y una línea. En el OPPO en vertical no se muestra.
4. **Flecha:** `chevron-left` girado 180°, 24 dp, `control`, centrada en vertical en un hueco de 32 dp. Es solo una señal: no tiene zona táctil propia.

**Tocar la fila** hace lo que hacía *Continue*:
- `Modifier.clickable` en toda la tarjeta, sin ripple: la fila se hunde 2 dp, igual que un StickerButton al pulsarse, en 90 ms (sin movimiento con *Quitar animaciones*);
- TalkBack: rol botón, *Open {mazo}*;
- si el mazo no tiene nada para hoy (lo que antes era *Nothing due*), la fila sigue siendo táctil y sale el Snackbar *Nothing due in this deck.*; la flecha va en `disabled-ink`.

**En modo edición:**
- la fila **no** abre el mazo;
- la flecha se oculta, pero su hueco se mantiene;
- la cruz `x` (AJ-26) va arriba a la derecha, sobre ese hueco;
- tocar el nombre renombra y arrastrar mueve o combina, como en la cuadrícula.

En la vista de lista no se muestra el resumen *New · Due now · Learned · Total* de arriba (tampoco en edición). En la de cuadrícula se queda como hoy, con su botón *Continue*.

### AJ-28 · Tamaño fijo del mazo
- Cada mazo tiene un **alto fijo**, en las dos vistas, pase lo que pase: nombre largo, *Nothing due*, edición, letra del sistema.
- **Cuadrícula:** el alto que tiene hoy un mazo con el nombre en una línea. Mídelo en la captura `flashcards_decks` y anótalo aquí: `deck-grid-h = 230 dp` (medido en `flashcards_decks` de 0.12.0: 602 px a 420 dpi = 229,3 dp, redondeado hacia arriba para no cortar nada).
- **Lista:** **72 dp** (sin botón cabe en menos alto: nombre + Pill a la izquierda, cifras de 20 sp en el centro).
- Con la letra al 130 % o más, el alto fijo sube en la misma proporción, para que no se corte nada; sigue siendo igual para todos los mazos.
- Lo que no cabe se recorta con elipsis, nunca hace crecer el mazo.

### AJ-29 · Nombre largo que se desplaza solo
- El nombre del mazo va siempre en **una línea**.
- Si no cabe, se desplaza solo en horizontal, despacio, con `Modifier.basicMarquee` de Compose Foundation (sin dependencias nuevas):
  - velocidad 24 dp/s;
  - espera de 1500 ms antes de la primera pasada y de 2000 ms entre pasadas;
  - repite sin fin mientras esté en pantalla.
- Si cabe, no se mueve.
- Con *Quitar animaciones* (`reduceMotion()`) no se mueve: elipsis en medio (`displayName`, P-04).
- TalkBack lee el nombre entero.

---

## 5 · Quiz

### AJ-30 · *Generate quiz* y *Practice saved questions* del tamaño normal
- Los dos pasan de **Large** a **Default** (44 + 4 dp, texto 13 sp, coreano 11 sp): el tamaño de los botones de *Today's session* del Dashboard.
- Colores sin cambio: `Go` y `Action`.
- Los botones Large del pie de las pantallas de pregunta, resultados y Games no cambian.

### AJ-31 · Questions y Documents en una sola fila
- **Stepper:**
  - botones − y + de **40 dp** de ancho (antes 48), siguen Small;
  - el número a 20 sp (antes 24);
  - **se quita el texto *1 to …***;
  - TalkBack sigue diciendo *Questions: {n}*.
- **Documents:** el campo va en **una línea**, sin partirse:
  - *All documents*, el nombre de un documento con elipsis en medio (`displayName`), o *{n} documents*;
  - alto fijo de 48 dp.
- Con la letra al 130 % o más siguen apilados, como hoy (P-30).
- Si con esto Questions y Documents aún no caben en una fila a 100 % de letra, la etiqueta *Questions* · 문제 수 va encima del stepper y el stepper se queda a la izquierda del campo. Nada salta de línea al elegir un documento.

### AJ-32 · Hasta 25 preguntas
- El rango del stepper pasa de **1–10** a **1–25**.
- Comprobar que el generador por reglas y las preguntas del modelo (`AI_MAX_QUESTIONS` = 3, no cambia) aceptan 25 sin otro tope.
- Una preferencia guardada mayor de 25 se lee como 25.
- Si las notas no dan para 25 preguntas, pasa lo de hoy: salen las que haya.

---

## 6 · Teacher

### AJ-35 · Sin la línea de documentos
Se quita *Answers come from all your documents.* bajo el composer, también de la regla del teclado (`teacher.md` 6). El selector *Ask my notes / What should I study?* no cambia (lo decide el dueño más adelante).

---

## 7 · Quiz Guide (nuevo, desde More)

### AJ-40 · Pantalla
- Se abre encima del destino actual, con flecha atrás, como Calendar (`MoreDestination.QuizGuide`).
- **JsTopBar:** Quiz Guide · 퀴즈 안내; *What each question type asks and what Difficulty changes.* (sin subtítulo coreano).
- **Contenido** en un `LazyColumn` con 12 dp entre bloques:
  1. **Question types** · 문제 유형 (`section-title`). Una Card por tipo, en el orden del formulario. Cada Card lleva:
     - el nombre (`body-bold`) con su coreano (`ko-side`);
     - la pista del formulario (12 sp, `muted`);
     - el texto (14 sp, `onSurface`);
     - debajo, un `Pill`: *By rules* (`neutral`), *On-device AI* (`info`) o *Practice · not scored* (`warn`).
  2. **Difficulty** · 난이도 (`section-title`): una Card con el texto general y luego los 3 niveles. Cada nivel lleva el nombre (`body-bold`) con su coreano y su texto (14 sp).
- Es solo texto: sin botones ni estados de carga.
- Los textos viven en un solo sitio (`QuizGuide.kt` junto a `QUIZ_TYPES` y `LEVELS`), para que formulario y guía no se separen.

### AJ-41 · Textos (v3: v2 con las 4 correcciones de Code del 2026-11-22)

| Tipo | Pill | Texto |
|---|---|---|
| Korean → English · 한국어 → 영어 | By rules | Shows a Korean word from your notes; you type its English meaning. Made by rules from your word pairs, so Difficulty doesn't change it. With On-device AI ready, an answer the rules reject but that means the same also counts. |
| Write in Korean · 한국어로 쓰기 | By rules | Shows an English meaning from your notes; you type the Korean. Spaces and punctuation don't count. Made by rules, so Difficulty doesn't change it. |
| Vocabulary recognition · 어휘 알아보기 | By rules | Shows a Korean word; you pick its meaning from 4 options. The wrong ones are meanings of other words in the same document. Made by rules, so Difficulty doesn't change it. |
| English → Korean · 영어 → 한국어 | By rules | Shows an English meaning; you pick the Korean word from 4 options taken from the same document. Made by rules, so Difficulty doesn't change it. |
| Fill in the blank · 빈칸 채우기 | By rules | An example sentence of a grammar point in your notes, with its ending taken out; you pick the ending from 4 options (endings of other grammar points in the same document). Made by rules, so Difficulty doesn't change it. |
| Multiple choice · 객관식 | By rules | 4 options about your notes: mostly what a grammar pattern or particle means, or which sentence means something; when there aren't enough, what one of your words means. With On-device AI ready, the model also writes some (up to 3 per quiz, shared with Short answer); only those follow Difficulty. |
| Grammar selection · 문법 고르기 | By rules | Shows what a grammar pattern or particle means; you pick it, e.g. -(으)니까. Usually 4 options; if a grammar point in your notes has its own *Anki options*, you get those as you wrote them. Difficulty doesn't change it. |
| Short answer · 단답형 | On-device AI | A short question about your notes; you type a short answer (a few words), in English or in Korean, as the question asks. The answer is always in your notes. Only the model writes it (up to 3 per quiz, shared with Multiple choice), so it needs On-device AI ready and follows Difficulty. |
| Say it in Korean · 한국어로 말하기 | Practice · not scored | You say a Korean word or sentence from your notes out loud; the app shows what it heard next to your notes. Practice only: it never counts in your score. Needs the microphone and the phone's Korean speech recognition; the audio and what you said are never saved. |

**Difficulty** · 난이도 — texto general: *Difficulty only changes the questions the model writes (some Multiple choice and all Short answer), so it only shows up when On-device AI is ready and one of those types is checked. Pick one or more levels; with several, they take turns. Everything else is made by rules from your notes and stays the same.*

| Nivel | Texto |
|---|---|
| 1 · Recall · 기억하기 | Remember one item: what a word or pattern means, or the key word of a sentence. |
| 2 · Similar options · 비슷한 선택지 | Choose between look-alike options (e.g. 춥다 / 차갑다 / 시원하다), so you need to know the exact one. |
| 3 · Apply a rule · 규칙 적용 | Use a grammar rule: pick the right particle or ending for a sentence (e.g. 오니까 vs 와서). The answer is still in your notes. |

**Lo que se comprobó:**
- el juez de significado solo corre en respuestas escritas en inglés que las reglas rechazan (`answerMode == "text"`);
- `AI_TYPES` = Multiple choice + Short answer, con `AI_MAX_QUESTIONS` = 3 para los dos juntos;
- Fill in the blank sale de `buildBlankFromExample` (R-017);
- las opciones de Vocabulary recognition y English → Korean salen del mismo documento (`buildFromPair`, `pool`);
- `levelsCount` y `levelTurns`.

Si al copiarlos algo no cuadra, para y dilo; no corrijas el texto.

**Nota:** `LEVEL_TYPES` en `QuizViewModels.kt` todavía incluye `fill_blank`, que ya no escribe el modelo (R-017). No se usa para decidir nada (lo decide `levelsCount`); se puede dejar o quitar en este PR, sin cambiar comportamiento.
