# Ficha: Teacher con el Coach (Fases 5 y 6)

Sin captura propia. La referencia visual es el componente **TeacherChat** del Design System, con **AiMark**. Base: `design/shell.md`. Regla: **primero tus notas; si no está en ellas, el modelo (Gemini Nano, en el teléfono y sin internet) responde con la marca *AI · not from your notes*** (`docs/PLAN.md` 10.1).

## Estructura (destino Teacher)

1. **JsTopBar:** Teacher · 선생님; *Your teacher answers from your own notes first. For anything else, GNano is used.* · *선생님은 먼저 네 노트로 대답해. 나머지는 GNano를 사용해.* (D0202-15) Al desplazar, la conversación pasa por detrás (`design/cabecera-borrosa.md`); con el teclado abierto, el título es pequeño.
2. **Sin modos (D0202-6):** ya no hay selector. Cada pregunta va a donde diga `route()`: una clara, a su sitio (tus notas o el Coach); una que no está clara, a **tus notas**. *Ask what to do* del Dashboard abre Teacher y envía sola *What should I study?* al Coach. Una pregunta de palabra es clara en todas sus formas: *How do I / do you / to say X (in Korean)?*, *What does X mean?*, *What is 가게?* y la palabra coreana sola (punto 1 de 0.20.2).
3. **Conversación:** columna con 16 dp entre mensajes; los más nuevos, abajo. Si hay mensajes, arriba a la derecha aparece la **escoba** (D0202-7): `IconButton` de 48 dp con Lucide `brush-cleaning`, tint `control`, TalkBack *Clear answers*, vaivén de ±12° en 500 ms (sin animaciones, quieta). La vacía sin diálogo.
4. **Plantillas**, encima del composer, en una fila que se desplaza en horizontal (Chip), cada una con su coreano debajo:
   - *How do I say…?* · …을 어떻게 말해요?
   - *What does … mean?* · …은 무슨 뜻이에요?
   - *Example with…* · …로 예문

   Al tocar una, su texto (*"How do I say ___ in Korean?"*, *"What does ___ mean?"*, *"Give me an example sentence with ___."*) se pone en el campo con el cursor en el hueco.
5. **Composer** fijo encima del teclado (`imePadding`), sobre un divisor de 2 dp `line`:
   - TextField de 1 a 4 líneas: *Ask something worth asking. For example: how do I say school?*
   - **Send** · 보내기 (`Go`): deshabilitado con menos de 2 caracteres; `pop` al habilitarse.
   - Debajo, *Answers come from all your documents.* (12 sp, `muted`).
6. **Con el teclado abierto**, para que la conversación tenga sitio (hoy quedan 26 px):
   - JsTopBar plegado a 64 dp, sin subtítulos, mientras el teclado esté abierto;
   - se ocultan la escoba (3) y la línea *Answers come from all your documents.* (5);
   - también se ocultan las plantillas (4) mientras el teclado esté abierto: se eligen antes de abrirlo. Al tocar una, se abre el teclado con su texto en el campo;
   - el composer y el TextField de 1 a 4 líneas no cambian de tamaño;
   - al cerrar el teclado, todo vuelve como estaba, sin animación de salto (fundido de 150 ms; con *Quitar animaciones*, al instante);
   - la conversación baja sola al último mensaje cuando se abre el teclado.
   Meta: con el teclado de Gboard abierto en el OPPO, la conversación mide al menos 300 dp de alto.

## Mensajes

- **Tuyo:** burbuja `brand` con texto blanco, radio 12, relleno de 8 × 16 dp, a la derecha y como máximo al 80 % del ancho.
- **Respuesta de tus notas:** Card a como máximo el 90 % del ancho, con relleno de 16 dp.
  - Arriba, tu pregunta (`body-bold`, `muted`).
  - La respuesta, con el coreano en `font-hangul`.
  - **Sources from your notes**, bajo un divisor de 2 dp `line`:
    - una fila por fuente, con `file-text` de 16 dp y *documento · page n* (12 sp, `muted`);
    - **Show the whole passage**, que despliega el fragmento;
    - **Also read, not used in the answer**, plegado.
- **Respuesta del modelo** (sin respaldo en tus notas):
  - la misma Card, con **AiMark** arriba;
  - si usó fragmentos, lleva sus fuentes y sus citas válidas;
  - si no hay ninguno, no lleva fuentes.
- **Sin modelo disponible** (AICore no está o da error): los mensajes de la web.
  - *Your notes don't cover this*: *Your teacher read the closest passages and the answer isn't there. Add it to your notes.*
  - *Nothing close enough in your notes*: *Nothing in your documents is close enough. Try other words, or go write better notes.*
- **Coach** (modo *What should I study?*):
  - la misma Card, con la etiqueta `coach-tag` (*COACH*, `warn-fill`);
  - el texto del Coach: lo calculan las reglas y lo redacta el modelo; si el modelo añade algo que no calcularon las reglas, lleva AiMark;
  - debajo, sus propuestas:
    - **Quiz:** Card `tint`, etiqueta *QUIZ* (`label-caps`, `brand-text`), *Your words* con la lista y **Start quiz** · 퀴즈 시작 (`Go`), que abre Quiz con esas preguntas.
    - **New deck:** Card `tint`, etiqueta *NEW DECK*, las palabras y **Create deck** · 덱 만들기 (`Action`). Al crearlo, el botón pasa a **Open flashcards** · 플래시카드 열기. El mazo lleva el icono de Teacher en Flashcards.
    - Errores, con los textos de la web: *None of these words are in your notes anymore, so the deck wasn't created.* y *The deck couldn't be created.*
  - **How I decided**: plegado, con los pasos que dieron las reglas (temas débiles, tarjetas pendientes).
- **Escribiendo:**
  - *Thinking… N s* con el contador, mientras no llega texto;
  - después, el texto en vivo con un cursor ▍ en `muted` que parpadea cada 1 s (sin parpadeo con *reducir movimiento*);
  - cada respuesta nueva entra subiendo 8 dp (240 ms).
- **Error:** el recuadro de error de `shell.md` dentro de la conversación, con *Try again*.

## Estados

- **Vacío:** las plantillas y la línea de ayuda; nada más.
- **Mientras se procesa un PDF:** el modelo no se usa (plan, punto 9). Las respuestas salen por reglas, con esta nota en 12 sp `muted`: *"AI answers are paused while a PDF is processing."*

## Datos

- Respondedores por reglas, con sus pruebas doradas (`golden/teacher/*.jsonl`, comparadas por pregunta).
- Coach determinista en `:core:korean` y `:core:data`.
- El modelo, en `:core:ai` (fase 6): pausa de 2 s y un reintento si AICore da BUSY, solo con la app en primer plano, y el prompt de sistema *"You are an English-speaking tutor. Write your whole answer in English"*.
- La conversación vive en memoria; Clear answers la borra.

## 0.21.0 · PR A (D021-13)

- **Plantillas fijas:** *How do I say…?*, *What does … mean?* y *Example with…* se ven siempre, también con conversación. Fuera el botón del foco (`Lightbulb`, P-35) y su estado. Con el teclado abierto se ocultan, como antes (6).
- **Texto de ayuda del campo:** *질문해 보세요* (`ko-body`, `faint`) en lugar de *Ask something worth asking…*. TalkBack lee el campo como *Ask a question* (la ayuda no se lee).

## 0.21.0 · PR D (D021-16)

- **Preguntas de palabra** (*How do I say…?*, *What does … mean?*, *Korean word for…*): si tus notas no la tienen, contesta el diccionario 한국어기초사전 **antes que GNano** (D021-8): hasta 3 líneas «{lema} · {inglés} ({nivel})», con la marca **Dictionary · not from your notes** (`AiMark`, icono `book-text`) arriba de la tarjeta y sin fuentes. GNano solo si el diccionario tampoco la tiene. Una palabra conjugada (사세요) busca su forma de diccionario con Kiwi o las reglas; en inglés, la traducción exacta va primero, luego por nivel.
- Las demás preguntas, como antes. Captura: `teacher_answer_dictionary.png`.

## 0.21.0 · PR F (D021-17)

- **Búsqueda por significado en tus notas:** Teacher busca por texto y por vector (fusión RRF). Un pasaje entra por significado solo si su similitud es **≥ 0,64**; por debajo, Teacher sigue como antes (texto → diccionario → GNano). Las fuentes se ven igual que las de texto; sin marca nueva.
- Sin el modelo, o si el proceso `:nlp` no responde, Teacher contesta como hoy; nunca espera al modelo: la primera pregunta lo carga y responde solo con texto.

## Beom contesta (D0220)

Reemplaza la Card de la respuesta y *Escribiendo* de arriba.

- **Tu pregunta** sale una vez en su burbuja azul. Debajo, un renglón de 82 dp para **Beom, de 85 dp**, y la **burbuja** de la respuesta: un solo contorno con colita, borde de 2 dp `line`, relleno `surface`, radio 16, relleno interior de 16 dp. Beom se asoma por detrás y apoya las manos en la orilla; no tapa texto.
- **Pensando:** la burbuja mide 152 × 46 dp, con tres puntos que brincan (1,05 s). Beom pone una de sus siete caras, al azar y nunca la anterior. TalkBack oye *Thinking… N s*. Dura al menos 1,2 s, para que Beom alcance a asomarse.
- **Contestando:** la burbuja crece al 90 % del ancho (resorte de 2,5 Hz, amortiguación 0,8) y el texto se escribe a 22 letras por segundo, entre 1,2 y 9 s. El ancho no cambia mientras escribe. Tu pregunta y la marca (IA o diccionario) salen desde el principio; en el Coach, también el quiz y el mazo. Tocar la burbuja, o mandar otra pregunta, la termina.
- **Al terminar:** salen las fuentes o *How I decided*, y Beom se queda mirándote.
- La lista baja sola con la respuesta, sin pasar del principio de tu pregunta (en horizontal, hasta el final); si arrastras, se queda donde la dejaste.
- Se escribe una sola vez: al volver a la pantalla o girar el teléfono sale completa. TalkBack tiene el texto completo desde el principio.
- **Error:** el recuadro de siempre en lugar de la burbuja, con Beom mirándote.
- **Quitar animaciones:** el texto sale completo y Beom queda quieto en el primer cuadro.
- Beom solo está en la última respuesta; las anteriores quedan sin colita ni renglón. Sin Rive, igual.
