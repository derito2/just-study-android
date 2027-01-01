# Ficha: Flashcards (Fase 3)

**Capturas:**
- `design/png/flashcards-decks.png`: mazos;
- `design/png/flashcards-edit.png`: modo edición con el diálogo de combinar;
- `design/png/flashcards-front.png`: anverso;
- `design/png/flashcards-back.png`: reverso y valoración;
- `design/png/flashcards-typed.png`: Type the answer.

Base: `design/shell.md`. Valores en `design/tokens.json`. Pantalla de 411 × 905 dp.

## A · Mazos (destino Flashcards)

1. **JsTopBar:** Flashcards · 단어 카드; *Words from your own notes. Review them before you forget them, again.* · *네 노트에서 나온 단어. 또 잊어버리기 전에 복습해.*
2. **Resumen:** cuatro Card en una fila, con 8 dp entre ellas y relleno de 10 × 4 dp. Etiqueta `label-caps` de 11 sp en `muted` y valor de 20 sp (800, D0212-2, igual que el Dashboard): *New · Due now · Learned · Total*.
3. **Encabezado:** *Continue flashcards* · 단어 카드 계속하기 (`section-title`) y, a la derecha, el lápiz `square-pen` (24 dp, `control`, zona táctil de 48 dp, `aria-label` *Edit decks*). En modo edición, el lápiz pasa a `check` (*Done editing decks*).
4. **Mazos:** cuadrícula de **2 columnas** de 183 dp, con 12 dp entre ellas. Es el componente DeckCard del sistema:
   - **Card:** relleno de 12 dp y 8 dp entre partes, todo centrado. **Sin marco y con fondo `tint`** (#E6F0FE / #2A2D52; D0202-12); al soltar otro deck encima, el borde de 4 dp `brand` sigue saliendo.
   - **Fila superior:**
     - a la izquierda, la papelera `trash-2` (20 dp, `danger`, zona táctil de 48 dp, *Delete {mazo}*);
     - a la derecha, el icono de Teacher si el mazo lo creó el Coach (`graduation-cap` de 16 dp en un círculo `tint` de 24 dp, color `brand-text`, *Made by Teacher*);
     - y `badge-canvas` con *"{n} cards"*.
   - **Nombre:** `body-bold`, una línea y elipsis.
   - **Contadores:** tres columnas separadas por un divisor de 2 dp `line`. Número de 20 sp (800) y etiqueta `label-caps` de 11 sp en `muted`:
     - New: `count-new`;
     - Study: `fix`;
     - Due: `wrong`.
   - **Palabra:** la última palabra estudiada o la siguiente que toca, en coreano, a 24 sp (800), una línea. **Sin traducción.** Si el mazo no se ha estudiado: *Not studied yet.* (14 sp, `muted`).
   - **Sin botón (D0202-13):** toda la tarjeta abre el mazo (se hunde 2 dp al pulsar; TalkBack *Open {mazo}*). Sin nada disponible, snackbar *Nothing due in this deck.* En edición no abre. En la lista (AJ-27), sin la flecha.
   - **Beom se asoma (D0202-14, dibujos de D0235-1):** WebP fijo (sin Rive) abajo a la derecha, cortado por el borde de abajo: 64 dp en la cuadrícula (unos 22 dp fuera) y 40 dp en la lista (donde iba la flecha). Detrás del texto, que nunca tapa (la palabra deja su hueco). Decorativo, sin TalkBack. Pose: nunca estudiado → curioso (`beom_mazo_curioso`); con *Due* → saluda (`beom_mazo_saluda`); solo New/Study → al acecho (`beom_mazo_acecha`); nada ahora → en calma (`beom_mazo_calma`). Fundido de 240 ms al cambiar; sin animaciones, directo.
5. **Debajo de los mazos:**
   - *Create flashcards* · 단어 카드 만들기: Card con el selector *Documents* (que abre una hoja con casillas, como en Quiz), **Create cards** · 카드 만들기 (`Go`) y **Settings** · 설정 (Gray, Small), que abre las opciones de repaso en una hoja.
   - **Historial de repasos** (*Review history* · 복습 기록). Vacío: *No reviews yet. Open a deck.*
6. **Estados:**
   - sin tarjetas: EmptyState con `layers`, *You don't have any cards yet* · 아직 카드가 없어요, *Create cards from a processed document and its deck will show up here.* y **Create cards** (`Go`);
   - cargando: *Loading decks…*;
   - error: el recuadro de error.
7. **Borrar:** la papelera abre un diálogo: *Delete "{mazo}"? Its cards and their progress are deleted too.*, con **Cancel** · 취소 (Gray) y **Yes, delete** · 삭제 (`Danger`). Después, Snackbar *"Deleted {n} cards from {mazo}."* con **Undo**, que restaura las tarjetas y su progreso.

## B · Modo edición

- **Texto bajo el encabezado** (14 sp, `muted`): *Tap a deck's name to rename it. Hold and drag a deck to move it, or drop it on another deck to combine them into one. Your cards and their progress don't change.*
- **Cada mazo:**
  - vibra ±0.6° en un bucle de 280 ms; los alternos empiezan 140 ms después;
  - el nombre se vuelve un campo con una línea inferior de 1 dp `field` (Enter guarda; un nombre vacío vuelve al anterior; máximo 120 caracteres);
  - Continue queda deshabilitado.
- **Arrastrar:** mantener pulsado inicia el arrastre. El mazo arrastrado queda al 50 % de opacidad.
  - **Sobre otro mazo:** aro de 4 dp `brand`; soltarlo abre el diálogo de combinar.
  - **Entre dos mazos:** una línea de 4 dp `brand` en el borde; soltarlo los reordena.
- **Diálogo de combinar** (scrim `scrim`, Card con relleno de 24 dp, centrado):
  - título *Combine into one deck* · 합치기 y debajo los dos nombres (`muted`);
  - campo *Name of the new deck*, obligatorio;
  - **Cancel** · 취소 (Gray) y **Combine** · 합치기 (`Action`), este deshabilitado sin nombre.
  - Al terminar, el mazo arrastrado "vuela" hacia el destino (scale 0.6 + fade, 240 ms) y sale el Snackbar *Combined into "{nombre}".*
- **Reducir movimiento:** sin vibración ni vuelo.

## C · Sesión de repaso (pantalla encima, sin barra inferior)

- **Barra superior pequeña:**
  - `chevron-left` (*Back to decks*) y el nombre del mazo (16 sp, 700, elipsis);
  - a la derecha, *"{n} left"* (12 sp, `muted`).
- **Opciones de la sesión:**
  - una fila de FilterPill que se desplaza en horizontal: *Korean → English · English → Korean · Both*, guardada en `UserPrefs.cardDirection`;
  - debajo, una fila de 48 dp: *Type the answer* · 답 입력하기 con ThemeSwitch a la derecha, guardado en `UserPrefs.typeAnswer`; solo funciona en tarjetas de palabra.
- **Anverso:**
  - Card que ocupa el espacio libre (mínimo 256 dp), con relleno de 32 dp y todo centrado;
  - etiqueta *NEW* (`badge-tint`, MAYÚSCULAS) si es nueva;
  - la palabra (`ko-hero`, 30 sp, 700), o la traducción en inglés si la dirección es English → Korean;
  - con *Type the answer*, un TextField centrado (máximo 320 dp, *Type the meaning* / *Type it in Korean*; Enter muestra la respuesta).
- **Pie:** **Show answer** o **정답 보기**, de ancho completo (`Action`).
- **Un idioma por tarjeta (D022-23, `design/botones.md` 4):** ese botón y los cuatro de valorar salen en inglés o en coreano, al azar, nunca los dos; el tiempo va junto (*10min*, *3d*).
- **Reverso:**
  - Card con relleno de 24 dp:
    - el coreano (20 sp, 700);
    - la romanización (14 sp, `muted`), si existe;
    - la traducción (20 sp, 800);
    - *Source: {documento}, page {n}* (12 sp, `muted`).
  - Debajo, la Card **From your notes** · 내 노트에서 con las secciones que existan: *Structure*, *Explanation*, *Examples* y *Notes*. Etiqueta `label-caps` en `muted`, el coreano con `font-hangul` y su traducción en `muted`.
- **Valoración:**
  - cuadrícula de 2 × 2 en el pie, con 8 × 12 dp entre botones, sobre el inset del sistema;
  - **Again** 다시 (`Danger`) · **Hard** 어려움 (Gray) · **Good** 알맞음 (`Fix`) · **Easy** 쉬움 (`Go`);
  - cada botón muestra en una tercera línea el intervalo que daría (12 sp, 400, sin mayúsculas), con el formato de `scheduler.label`: `10 min`, `12 h`, `24 h`, `2 d`, `3 mo`, `1 y`;
  - `aria-label` *"{Rating}, next review in {intervalo}"*.
- **Type the answer**, en el reverso, bajo un divisor de 2 dp `line`:
  - El veredicto (16 sp, 700):
    - *Exactly right* y *Right meaning, different words*: `correct`, con `check`;
    - *Almost*: `fill-warn`;
    - *Not quite*: `wrong`, con `x`;
    - *You didn't type an answer*: `muted`.
  - *Your answer:* letra a letra (20 sp, 700):
    - bien: `correct`;
    - mal: fondo `wrong-fill`, color `wrong` y subrayado de 2 dp;
    - de más: fondo `wrong-fill`, color `wrong` y tachada;
    - falta: subrayado discontinuo de 2 dp `wrong`, color `muted`.
  - Debajo, un resumen en 12 sp `muted`: *"1 wrong letter: 간 → 관"*.
- **Giro de la tarjeta:** 400 ms ease-out, en Y, con la cámara a 1000 px. Con *reducir movimiento*, cambio de cara sin girar.
- **Al valorar:** la siguiente tarjeta entra subiendo 8 dp (240 ms). Si no se pudo guardar, la tarjeta se queda y sale un Pill *Couldn't save the review.* (D0222-5).
- **Sin tarjetas pendientes:** EmptyState *No cards due in this deck. Don't get comfortable.* y **Back to decks** · 덱으로 돌아가기.
- **Back del sistema:** vuelve a los mazos sin perder lo valorado (cada valoración se guarda al instante).

## Datos

Lo mismo que la web: tarjetas por documento, SM-2 de `scheduler.py` (pruebas doradas en `golden/sm2.json`), `compareAnswer` (`golden/compare_answer.json`) y las opciones de repaso (Again en minutos; Hard, Good y Easy en horas). Todo en `:core:korean` y `:core:data`; la pantalla solo lee `StateFlow`.

## Ronda 1

- **Combine sin nombre (R1-10):** el campo del nombre viene ya relleno con *"{A} + {B}"* y seleccionado. Si lo vacías, **Combine** se deshabilita y debajo sale *Give the new deck a name.* (12 sp, `wrong`).
- **Mazo del Coach con nombre repetido (R1-28):** si ya existe *Your mistakes*, el nuevo se llama *Your mistakes · {d MMM}*; si también existe, se añade *(2)*, *(3)*…
- **Undo al borrar un mazo (R1-26):** Snackbar con `SnackbarDuration.Long` (unos 10 s).
- **Type the answer en tarjetas de gramática (R1-25):** el interruptor sigue funcionando. En una tarjeta de gramática, en lugar del campo sale *Typing works on word cards.* (12 sp, `muted`), y la tarjeta se estudia normal.

## 0.21.0 · PR A (D021-11)

- **Orden fijo:** KPIs → *Create flashcards* → *Decks Created* → decks. Los KPIs y *Create flashcards* salen igual en cuadrícula, en lista y editando.
- **«Decks Created» · 만든 덱 con el número de decks** a la derecha del título: `titleMedium` 800, `brandText`. TalkBack: *Decks Created, 3 decks* (*1 deck* en singular). El selector de formato y el lápiz siguen a la derecha del todo.
- **«Create flashcards» sin subtítulo:** el `FoldSection` plegado solo dice *Create flashcards* · 단어 카드 만들기 y su flecha (fuera *{n} documents selected* / *No documents selected*). `FoldSection.summary` es opcional; Quiz no cambia.

## 0.21.0 · PR B (D021-14)

- **Settings** (la hoja del botón *Settings* de *Create flashcards*): solo **Desired retention** · 목표 기억률. `Stepper` de 80 a 95 %, de 1 en 1 (90 por defecto), con *%* a la derecha; se guarda al tocar. Debajo, en 12 sp `muted`: *Higher = more reviews, better memory.* Fuera Again/Hard/Good/Easy en minutos y horas, *Save* y *Defaults*.
- **Botones de la sesión:** las etiquetas («10 min», «15 min», «2 d»…) salen de FSRS-6 con la retención elegida; el formato (`label()`) no cambia.

