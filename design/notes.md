# Ficha: Notes (Fase 14, BETA)

> Escribes algo que encontraste fuera de la app (una palabra, una frase o una regla de gramática). Las reglas deciden qué es y si ya lo tienes. Nano propone el significado y el contexto **en inglés**. Tú aceptas o editas cada campo y lo añades. A partir de ahí es **una nota tuya**: va al documento **Notes** de Library, y desde allí a Flashcards (mazo **Notes**), Games, Grammar, Grammar Lab, Teacher y Quiz, como cualquier PDF.
> Componentes y tokens de siempre (`StickerButton`, `JsTopBar`, `JsTextField`, `ResultBanner`, `AiMark`, `LoadingState`). Textos de la UI en inglés.

---

## 1 · Entrada
- Sexta Card en BETA, después de Music Study: **Notes** · 노트 · *Write what you found. The app files it where it belongs.* Icono `sticky-note` (si no está en el set, `pencil-line`).

## 2 · My Notes (pantalla principal)
- **JsTopBar:** Notes · 노트, sin flecha: es un destino **con barra inferior** (D022, `design/barra-media-luna.md` 2). Write a Note y Where It Goes siguen sin barra y con flecha atrás.
- Arriba: **Write a Note** · 노트 쓰기 (`Go`, Large, ancho completo).
- **Lista** (LazyColumn, la más nueva arriba). Una fila por nota:
  - el coreano en `font-hangul` 16 sp (una línea, con elipsis);
  - una chip con el tipo: **Word**, **Sentence** o **Grammar**;
  - el significado en `muted` 14 sp (una línea);
  - la fecha en `muted` 12 sp, a la derecha.
- **Tocar una fila** abre la nota en el editor (§4) con sus campos. **Save** reemplaza la nota.
- **Pulsación larga:** hoja con **Edit** y **Delete**. Delete pide confirmación: *Delete this note?* Trae una casilla **Also delete its card** (marcada) y los botones **Delete** / **Cancel**. Después sale una Snackbar con **Undo**.
- **Vacío:** *Nothing here yet. Write a word, a sentence or a grammar rule you found.*
- Mientras Notes se procesa: una línea `muted` bajo la barra, *Updating your notes…*. La lista no se bloquea.

## 3 · Write a Note
- **JsTopBar:** Write a Note · 노트 쓰기.
- Un `JsTextField` de varias líneas (mínimo 4 visibles, máximo 1500 caracteres, `font-hangul`). Placeholder: *A word, a sentence or a grammar rule*.
- Debajo, en `muted` 12 sp: *You can add the meaning: 사과 = apple. Leave a blank line between notes (up to 10).*
- **Varias a la vez:** una línea en blanco separa las notas. Con más de 10, sale un texto en línea: *Up to 10 notes at a time.* y Check queda deshabilitado.
- **Check** · 확인 (`Go`, Large). Está deshabilitado con el campo vacío. Si no hay ningún carácter coreano, sale un texto en línea: *Write the Korean you found.*
- Si el texto trae `coreano = inglés` (o cualquier separador de la plantilla, §2 de `NOTES_TEMPLATE.md`), ese inglés es **tu** significado. Nano no lo propone.

## 4 · Suggestion (después de Check)
**JsTopBar:** Where It Goes · 어디에 넣을까요. Con varias notas, el subtítulo es *Note 2 of 4*.

- **Una nota:** la pantalla de abajo, tal cual.
- **Varias:** una Card por nota en una LazyColumn, todas con lo de 4.1 y 4.2. Cada Card lleva su estado arriba a la derecha:
  - *Ready* (`Go`);
  - *Needs you* (`muted`): quedan campos sin decidir;
  - *Already in Grammar* (`wrong`): no se añadirá.
  
  Una ✕ quita la nota del lote. Nano rellena las Cards una tras otra, de arriba abajo.

### 4.1 · Tipo y destino
- Un selector segmentado con **Word / Sentence / Grammar**. Viene marcado lo que dicen las reglas (§6 del plan) y tú puedes cambiarlo.
- Bajo el selector, unas chips de solo lectura con dónde saldrá la nota:
  - Word: **Flashcards · Notes**, **Games**, **Quiz**;
  - Sentence: **Flashcards · Notes**, **Games**, **Listening Lab**;
  - Grammar: **Grammar**, **Grammar Lab**, **Quiz**.
- **Ya lo tienes** (lo detectan las reglas):
  - punto de gramática ya en Grammar: `ResultBanner` info, *Already in Grammar: <documento> · p. N*, con **Open**. **Add** queda deshabilitado, porque Grammar se queda con el primero;
  - palabra o frase ya en tus notas: el mismo banner con **Open**. **Add** sigue activo con el texto **Add Anyway**.

### 4.2 · Campos (según el tipo)
| Word | Sentence | Grammar |
|---|---|---|
| Korean (tu texto) | Korean (tu texto) | Pattern (`-아서/어서`) |
| Meaning (EN) | Translation (EN) | Meaning (EN) |
| Context (EN, opcional) | Context (EN, opcional) | Structure (líneas `- …`, opcional, **solo tú**) |
| Examples | — | Explanation (EN) |
| Note (opcional) | Note (opcional) | Examples |

- **Campo de Nano** (Meaning, Translation, Context, Explanation):
  - lleva `AiMark` (*AI · not from your notes*) y dos botones pequeños: **Keep** (✓) y **Edit** (lápiz);
  - Keep o Edit quitan la marca: el campo pasa a ser tuyo;
  - con una ✕ se vacía.
- **Add** se habilita cuando no queda ningún campo de Nano sin decidir y hay Korean y Meaning (o Translation).
- **Examples:**
  - **From your notes:** hasta 3 frases de tus documentos que usan la palabra o el patrón, cada una con su origen (*doc · p. N*) y una casilla (desmarcada);
  - **+ Write an example:** coreano `=` inglés, escrito por ti;
  - **Nano nunca escribe coreano.**
- **See as notes** (botón de texto): muestra la nota en el formato de la plantilla, en monoespaciada y solo lectura. Es exactamente lo que va al documento.

### 4.3 · Pie y estados
- **Add** · 추가 (`Go`, Large) y **Discard** (`Gray`). Con varias notas, el botón es **Add 3 of 4** y guarda solo las *Ready*; las demás se quedan en pantalla para seguir.
  - Al añadir, se vuelve a My Notes (si no queda ninguna en pantalla) con una Snackbar: *Added to Notes. It shows up in Flashcards, Games and Grammar in a moment.* Con varias: *Added 3 notes…*
  - Mientras se guardan, las notas siguen en pantalla, con *Updating your notes…* y los dos botones deshabilitados. Si falla, el error sale en `wrong` encima de **Add** y no se pierde nada.
  - **Atrás** vuelve a Write a Note con el texto; lo que hayas rellenado aquí vuelve al pulsar **Check**. Al editar una nota guardada, vuelve a My Notes (con cambios, pregunta).
  - **Discard** pregunta si hay notas escritas (al editar, si hay cambios): *Discard this note?* con **Keep Editing** / **Discard**.
- **Nano pensando:** `LoadingState` *Thinking…* solo en los campos de Nano. El resto se puede editar ya.
- **Nano no disponible** (`NanoGate` no listo, BUSY o validador falla): una línea `muted`, *AI help isn't available right now. Fill in the meaning yourself.* Los campos quedan vacíos y editables. El tipo y los duplicados siguen saliendo de las reglas.

## 5 · Fuera de Notes
- **Library:** sale el documento **Notes**, como los demás. Se puede abrir en el lector y reprocesar.
  - Al borrarlo, el diálogo dice además *This deletes every note you wrote in Notes.*
  - No se sube otro PDF llamado igual: si eliges un `Notes.pdf`, se guarda como *Notes (2).pdf*.
- **Flashcards:** el mazo **Notes** sale cuando añades la primera palabra o frase. Se llama *Notes* (sin `.pdf`).
- **Grammar / Games / Teacher / Quiz:** lo leen del documento, sin cambios propios.

## 6 · Lo que no hay
- Sin fotos, OCR, dictado, búsqueda en línea ni compartir.
- Sin ejemplos coreanos del modelo.
- Sin partículas sueltas: una partícula se escribe como Grammar (`-이/가`) o como Word.
