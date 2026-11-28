# Ficha: Music Study (Fase 12, BETA)

Base: `design/shell.md`, `design/polish.md`, `design/ajustes.md` y `design/beta.md`. Medición: `docs/poc/7-music.md`. Pantalla de 411 × 905 dp. **Manda sobre las demás fichas donde las contradiga.**

**Reglas:**
- Solo componentes que ya existen: StickerButton, Card, Pill, ResultBanner, FilterPill, SelectedGroup, TextField, SheetHeader, JsTopBar, States, AiMark, ProgressBar, ThemeSwitch y el Reader de F8.
- Ningún color ni token fuera de `tokens.json` v2. Iconos de Lucide. Labels en Title Case.
- Todas las pantallas se abren **encima del destino actual, sin barra inferior y con flecha atrás**.
- Con *Quitar animaciones*, nada se mueve. El teléfono no vibra.
- **La letra es del dueño y solo vive en el teléfono:** nunca va a los logs, al respaldo ni a git.
- Las explicaciones van **solo en inglés**.

---

## 1 · Entrada

**BETA** gana una quinta Card, al final y con el mismo formato:

| Función | Icono | Coreano | Línea |
|---|---|---|---|
| **Music Study** | `music` | 음악 공부 | *Read your songs line by line and understand what they mean.* |

---

## 2 · My Songs (pantalla principal)

- **JsTopBar:** Music Study · 음악 공부; *Your songs, only on this phone.*
- **Arriba**, en una fila:
  - **Add a Song** · 노래 추가 (`Action`, Default, icono `plus`). Es la acción principal de la pantalla.
  - A su derecha, un enlace de navegación (fila de 48 dp): `bookmark` + **Song Words** · 노래 단어, con el número de palabras en `muted`. Abre §6.
- **Filtros:** FilterPill en una fila: *All · Favorites · In Progress · Done*. Se recuerda.
- **Lista:** una Card por canción, 12 dp entre ellas, **alto fijo de 88 dp**:
  - título (`body-bold`, una línea; si es largo, se desplaza solo como el nombre de los mazos, AJ-29);
  - *{artista} · {n} lines* (12 sp, `muted`);
  - ProgressBar fina (4 dp: pista `tint`, barra `brand`) con *{r} of {n} reviewed* (12 sp, `muted`);
  - a la derecha, una estrella `star` de 24 dp con zona táctil de 48 dp: vacía en `control`, marcada rellena en `fix`. TalkBack: *Favorite* / *Unfavorite*;
  - y `ellipsis-vertical` (48 dp), que abre una hoja con **Edit lyrics**, **Rename** y **Delete**.
  - Tocar la Card abre el lector (§4).
- **Borrar:** diálogo *Delete "{título}"? Its lines, your translations and the saved analyses are deleted.* con **Cancel** (`Gray`) y **Delete** (`Danger`). Las palabras ya guardadas en tus tarjetas **no** se borran.
- **Orden:** las más recientes primero (por última apertura).
- **Estados:**
  - **vacío:** `music`, *No songs yet* · 아직 노래가 없어요, *Add the lyrics of a song you like: paste them, or pick a .txt or PDF.*, y **Add a Song** (`Go`);
  - **cargando** y **error:** los de `shell.md`.

---

## 3 · Add a Song (importar y editar)

### 3.1 · Origen
- **JsTopBar:** Add a Song · 노래 추가.
- Tres StickerButton a ancho completo, con 12 dp entre ellos:
  - **Paste Lyrics** · 가사 붙여넣기 (`Action`), con `clipboard`;
  - **Pick a .txt File** (`Gray`), con `file-text`;
  - **Pick a PDF** (`Gray`), con `file`.
- Debajo (12 sp, `muted`): *Only text PDFs (no scans). Nothing is searched online.*
- **Paste:** un TextField de varias líneas (mínimo 8 visibles, con scroll) y **Continue** (`Go`, Large).
- **.txt y PDF:** se eligen con el selector del sistema (SAF), sin permisos nuevos. El PDF se lee con el lector que ya existe (`:core:pdf`).
- **Errores**, en un ResultBanner `wrong` con **Try again**:
  - PDF sin texto: *This PDF has no text. Paste the lyrics instead.*
  - archivo vacío o ilegible: *This file has no lyrics I can read.*
  - demasiado largo: *Too long for one song (max 400 lines).*

### 3.2 · Editor
- **JsTopBar:** Check the Lyrics · 가사 확인.
- **Campos:** **Title** (obligatorio; si el .txt trae «Título - Artista» en la primera línea, se rellenan solos y esa línea sale de la letra), **Artist** y **Album** (opcionales).
- **Aviso de romanización:**
  - con la heurística de `docs/poc/7-music.md`, las líneas sospechosas llevan un `Pill warn` *Looks like romanization*;
  - arriba, un ResultBanner `warn`: *{n} lines look like romanization.*, con **Remove All** (Small, `Gray`);
  - cada línea marcada tiene también su **Remove** (Small, `Gray`).
  - Nunca se borra nada solo.
- **Lista de líneas** (LazyColumn):
  - número de línea en `muted` (12 sp) y el texto en `font-hangul` (16 sp);
  - las partes en inglés, en cursiva;
  - tocar una línea la edita en el sitio; Enter la parte en dos;
  - pulsación larga abre una hoja con **Merge with Next**, **Split Here** y **Delete Line**;
  - **una línea vacía es un salto de estrofa:** se ve como 16 dp de aire y no cuenta como línea.
- **Pie:** **Save** · 저장 (`Go`, Large), deshabilitado hasta que haya título y al menos una línea. Al guardar, abre el lector.
- Al salir con cambios sin guardar: diálogo *Discard this song?* con **Keep Editing** / **Discard**.

---

## 4 · Lector de la canción

- **JsTopBar:** el título; de subtítulo, el artista.
- **Barra de control** (48 dp), bajo la barra superior y fija al desplazar:
  - **A−** y **A+** (iconos `a-arrow-down` y `a-arrow-up`, 48 dp) para el tamaño: 16, 18, 20 o 22 sp, que se recuerda;
  - a la derecha, *{r} of {n} reviewed* (12 sp, `muted`).
- **Letra:**
  - `LazyColumn`, una línea por fila, con el mismo `AnnotatedString` por línea que el Reader de F8;
  - coreano en `font-hangul` y **las partes en inglés en cursiva**, para que se vea la mezcla;
  - si escribiste tu traducción de la línea, va debajo (14 sp, `muted`);
  - las líneas repasadas llevan un `check` de 16 dp en `correct-ink` a la izquierda (en su hueco fijo de 24 dp, para que el texto no se mueva);
  - el original no se cambia nunca.
- **Tocar una palabra coreana:** la hoja del Reader (F8), tal cual: lo que dicen tus notas, la forma base y la partícula por reglas, 🔊 y *Add to deck* si está en tus notas. Debajo, **Analyze this Word** (`Action`, Default) abre §5 con esa palabra.
- **Elegir líneas:**
  - **pulsación larga** en una línea la selecciona (fondo `tint`, borde de 2 dp `tint-border`);
  - con una ya elegida, **tocar otra** extiende la selección hasta ella, siempre seguida y como mucho 4 líneas (si pasa de 4, aviso *Up to 4 lines at a time.*);
  - tocar dentro de la selección la reduce hasta esa línea.
- **Barra de selección** (sustituye a la barra de control mientras hay selección):
  - *{n} lines selected*;
  - **Analyze** · 분석 (`Go`, Default);
  - `x` (*Clear selection*).
- **Repasada:** una línea cuenta como repasada al abrir cualquiera de sus análisis o al guardar tu traducción.
- **Estado de la canción:** *In Progress* con al menos 1 línea repasada; *Done* con todas.

---

## 5 · Hoja de análisis

ModalBottomSheet alto (hasta el 90 %), con su SheetHeader *Analyze* · 분석.

- **Arriba:** el texto elegido entre comillas (`font-hangul`, como mucho 3 líneas y luego desplazable).
- **Include Nearby Lines** con ThemeSwitch (±1 línea de contexto, apagado por defecto, se recuerda).
- **Pestañas** (FilterPill, en una fila que se desplaza): **Meaning · Translation · Grammar · Words · Explain**. Por defecto, *Meaning*.
- **Cada pestaña** pide su análisis la primera vez que se abre (una llamada a Nano por pestaña). Si ya está en la caché, sale al momento.

| Pestaña | Qué se ve |
|---|---|
| **Meaning** | AiMark arriba. Secciones con su título (`body-bold`): **Meaning**, **Tone**, **How Korean and English Combine** (solo si la selección mezcla) y **Certainty**. **No se muestra *Other readings*** (PoC 7: no detecta las ambigüedades reales y da razones falsas). |
| **Translation** | `Pill warn` **AI translation · may be wrong** arriba, y AiMark. **Literal** y **Natural**, y *Note* si la hay. Debajo, con **una sola línea elegida**: **Your Translation** (TextField de una línea + **Save**, Small `Action`); es tuya, sin AiMark, y sale bajo la línea en el lector. |
| **Grammar** | Primero **From the rules** (sin AiMark): para cada palabra, su forma base, partícula y terminación, sacadas por las reglas; si un punto está en tus notas, su patrón y su documento. Después, la explicación de Nano con AiMark (hasta 5 viñetas). |
| **Words** | Una fila por palabra o expresión (hasta 5). La forma base, de las reglas. **Si está en tus notas:** su significado, `Pill info` *From your notes* y, si tiene tarjeta, `Pill neutral` *In your cards*. **Si no está:** el significado de Nano con AiMark y **Save Word** (Small, `Action`), que abre §6.1. Las expresiones en inglés llevan su significado, pero no se guardan. |
| **Explain** | La explicación de Nano (2 frases como mucho) con AiMark. Debajo, **Examples from Your Notes** (`body-bold`): 1 o 2 frases de tus notas que usan esas palabras (la búsqueda de Teacher), con su documento. Si no hay: *No examples in your notes for these words.* **Nano no escribe ejemplos en coreano.** |

**Estados de cada pestaña:**
- **cargando:** *Analyzing…* con ProgressBar indeterminada y **Cancel** (Small, `Gray`), que corta la llamada;
- **sin Nano:** *On-device AI isn't ready. The rules and your own translation still work.* y **Open Settings** (Small). *Grammar* (la parte de las reglas) y *Words* (las que están en tus notas) siguen funcionando;
- **no pasa el validador o falla:** ResultBanner `wrong` *Couldn't analyze this text. Try a shorter selection.* con **Retry**;
- **ocupado** (se está procesando un PDF): *On-device AI is busy. Try again in a moment.* con **Retry**.

---

## 6 · Song Words

### 6.1 · Guardar una palabra (diálogo)
- **Título:** *Save to Your Cards*.
- **Campos:**
  - **Korean:** la forma base de las reglas, editable, pero solo con hangul;
  - **Meaning:** el de Nano, ya escrito y editable. Encima, *Check it. Once saved, it's yours.* (12 sp, `muted`).
- **Botones:** **Cancel** / **Save** (`Go`). Al guardar:
  - se crea la tarjeta en el mazo propio **Songs** (lo crea la primera vez);
  - su origen se guarda aparte (canción y línea);
  - Snackbar *Saved to Songs.*
- Si esa palabra ya tiene tarjeta, en lugar de Save: *Already in your cards.*

### 6.2 · Pantalla Song Words
- **JsTopBar:** Song Words · 노래 단어; *Words you saved from your songs.*
- **Arriba:** **Study Song Words** (`Go`, Default), que abre la sesión del mazo Songs. Deshabilitado sin palabras.
- **Lista:** una fila de 56 dp por palabra, con el coreano (`body-bold`, `font-hangul`), el significado (`muted`) y *from {título}* (12 sp, `muted`).
- **Pulsación larga:** **Remove from Song Words**. Quita la tarjeta del mazo Songs, con confirmación y Snackbar con **Undo**.
- **Vacío:** `bookmark`, *No song words yet*, *Analyze a line and save the words you want to keep.*

---

## 7 · Lo que no hay

Sin búsqueda de canciones, sin APIs, sin enlaces a streaming, sin compartir, sin OCR, sin juegos ni quizzes. Sin romanización automática. El tiempo en Music Study **no** cuenta como estudio (D11-2). Las canciones y sus análisis **no** entran en el respaldo.
