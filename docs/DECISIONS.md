# Decisiones — Just Study Android

Una entrada por decisión, la más reciente arriba: fecha, decisión, por qué y alternativas descartadas. Las de los PoC (fase 1) también van a Engram (`android/*`).

> **Versión:** D022-1 a D022-23 son de la **0.21.3** (no hay 0.22). Conservan su número; las decisiones nuevas de esta versión van como D0213.

## 2027-01-01 — Fallos pequeños de la prueba en el teléfono (D0241-1…6)
**Decisión del dueño**, sobre lo que salió al probar StudyQA.

- **D0241-1 · Una sola tarjeta de cada palabra y de cada punto de gramática.** «Create cards» se salta una palabra solo si ya tiene tarjeta en el mazo de un PDF que sigue en la app; si no, la crea en el PDF elegido. La tarjeta se queda en el mazo donde se creó, aunque después se creen las de un PDF anterior. Los mazos conservados de un PDF borrado siguen como en D0240-3. El aviso cuenta cada palabra una vez, y si no se crea ninguna: «No new cards: every word in those documents already has a card in your decks.» Antes, una palabra de un PDF anterior se saltaba aunque no tuviera tarjeta en ningún sitio. Con todos los PDF el resultado es el mismo que antes.
- **D0241-2 · Ningún juego corta un significado,** tampoco con letra al 130 %: las piezas, las cartas, la pista y el resumen crecen, y el tablero se desplaza si no cabe, también detrás de la tarjeta del resultado. En los sitios estrechos una palabra larga se parte con guion. En Memory Flip todas las cartas miden lo mismo, para que el tamaño no dé pistas.
- **D0241-3 · Quiz, English → Korean:** si la respuesta es una oración, «Pick the Korean sentence». La misma regla que escribe la pregunta (D0238).
- **D0241-4 · Music, Words con una sola palabra:** a GNano se le pide una línea con el significado, no una lista (en el OPPO, con 18 palabras inventadas: 36 de 36 respuestas válidas; con la lista se rechazaban 9 de 24). Se acepta una respuesta corta si da el significado en inglés; sigue sin aceptarse coreano inventado. El aviso de error solo pide una selección más corta cuando hay varias líneas.
- **D0241-5 · «1 card»,** no «1 cards».
- **D0241-6 · Word Match cuando no cabe** (letra al 130 % y significados largos): deslizar hacia arriba o abajo mueve el tablero, también con el dedo sobre una pieza, y deslizar hacia el otro lado une. Si cabe, arrastrar en cualquier dirección une, como antes. Tocar las dos piezas siempre vale. Las líneas van con sus piezas. Revisados los demás juegos al 130 %: lo que no cabe se alcanza desde cualquier punto.

## 2027-01-01 — Borrar un PDF (D0240-1…8)

Reemplaza D0239-3. Todo en `DeletedDocuments` y `DocumentIndexer.erase`; sin cambios en la base de datos ni en el respaldo.

- **D0240-1 · Por defecto se va todo lo del PDF:** tarjetas (también sus copias en tus mazos), repasos, preguntas, respuestas, ejercicios, su progreso en Games y su tema. Con «Keep its flashcards» se quedan las tarjetas con sus repasos, en un mazo con el nombre del PDF o el que le pusiste. Lo que también está en otro PDF pasa a ese PDF con su historia en los dos casos, y su significado y su ejemplo salen de los PDF que quedan. Una palabra solo es la misma palabra, y un punto el mismo punto: «별» (estrella) no es «-별» (por). **Límite:** si una cosa es palabra en un PDF y gramática en otro, son dos tarjetas, y se va la del PDF borrado.
- **D0240-2 · Cuando dos tarjetas de la misma palabra se juntan, manda la repasada al final:** su fecha y su intervalo. Antes mandaba la más atrasada. El estado FSRS se vuelve a calcular con todos los repasos.
- **D0240-3 · Volver a subir el PDF** devuelve a su sitio las tarjetas que conservaste, con el nombre y el lugar de su mazo; ninguna se repite.
- **D0240-4 · La racha, los días y los minutos no cambian.** Un día que se queda sin nada recibe una sesión de 0 segundos (`kept-day`). Las partidas de Games se quedan, sin las palabras borradas.
- **D0240-5 · «Fix this next» solo ofrece temas con material,** y un tema sin respuestas no tiene fila de progreso.
- **D0240-6 · Todo o nada:** un solo cambio en la base de datos; los archivos se borran después y, si la app se cierra en medio, al abrirla. Los números de tarjetas, preguntas y quizzes borrados no se vuelven a usar mientras la app siga abierta, que es cuando una pantalla puede tenerlos todavía; en lo guardado no queda nada que apunte a ellos.
- **D0240-7 · Lo de PDF borrados antes** se arregla una vez al actualizar y al importar un respaldo: lo que esté en un PDF actual pasa a él, las demás respuestas se borran y las demás tarjetas se quedan en su mazo.
- **D0240-8 · El diálogo dice los números de verdad,** contados con las mismas reglas que borran. Un Quiz o un repaso abierto sigue con lo que queda.

## 2027-01-01 — El tema es el nombre del PDF (D0239-1…3)

- **D0239-1 · Un título que no dice nada es su PDF.** Si la sección se llama Vocabulary, Words, Sentences, Grammar o Particles, con o sin número, el tema es el nombre del PDF sin extensión y con espacios (`Mis_Palabras_1.pdf` → «Mis Palabras 1»). Lo decide solo `topicName` (`Practice.kt`), y lo usan Dashboard, calendario, Quiz, Flashcards y Teacher. Cada punto de gramática y los títulos propios («Food») siguen siendo su tema. `Chunk.topic` no cambia: ni las doradas, ni la búsqueda por significado, ni Games.
- **D0239-2 · Tu progreso va a su PDF.** Al actualizar, y al importar un respaldo, lo respondido y repasado en esos temas pasa al PDF de cada pregunta o tarjeta, y la precisión de cada tema se vuelve a contar. Hacerlo dos veces no cambia nada. Un tema viejo que se queda vacío desaparece.
- **D0239-3 · Reemplazada por D0240-1 y D0240-7** (las preguntas y tarjetas de un PDF borrado ya no se quedan en «Vocabulary»). Una sesión de Flashcards se reparte por las tarjetas repasadas mientras duró.

## 2027-01-01 — Arreglos de la prueba grande (D0238-1…6)

- **D0238-1 · Una palabra entra en una categoría por su significado entero** (Word Sort y los temas de Teacher), no porque una de sus palabras esté en la lista: el significado entero, o la última palabra si es lo que nombra («Rice cake» es comida, «Rice cooker» no). El paréntesis decide («Fish (food)», «To be cold (thing)»). Un verbo solo entra si dice la categoría («To cry», «To rain»). Una oficina, una estación o un número cuentan solo si son el significado entero. Entra nueva: `worker`. **Descartado:** el modelo de significado, ya descartado en la fase 11.
- **D0238-2 · Velocidad de Games:** las categorías de cada palabra y los bloques de Word Scramble se calculan una vez por sesión, y Conjugation Runner prepara solo los verbos de la ronda. Con la misma semilla salen las mismas rondas (salvo Word Sort, por D0238-1).
- **D0238-3 · «Which Korean sentence means…?»** cuando la respuesta es una frase; una expresión sin verbo conjugado («버스 정류장») sigue siendo «word». Las doradas de la web dicen siempre «word»: las pruebas lo igualan, los archivos no cambian.
- **D0238-4 · Significados largos:** con más de 160 caracteres no son opción del Quiz, ni buena ni mala. En la tarjeta salen enteros: se quita el corte a 255, que venía de la web. La columna es `TEXT` sin límite, así que no cambian ni la base de datos ni el respaldo. Por delante (English → Korean) la tarjeta se desliza si no cabe.
- **D0238-5 · Teacher encuentra un punto por cualquiera de sus nombres:** sin la aclaración entre paréntesis, por cada forma separada con «/», o por el título entero. Si el título es inglés con el nombre coreano entre paréntesis («Loanwords (차용어)»), también por ese. Una palabra tuya con su propia entrada va antes (`이` = Tooth, no la partícula).
- **D0238-6 · Write in Korean** acepta también las palabras de tus otros PDF con el mismo significado exacto.

## 2027-01-01 — GNano deja de buscar palabras en los PDF (D0237-1…2)

- **D0237-1 · Fuera «Found by GNano in messy notes»** (uso 6 de la fase 6), con 추가, 모두 추가, el aviso de la Card y las llamadas a Gemini Nano. Con D0236 las reglas leen todo lo que pide la plantilla, y lo que GNano proponía era sobre todo partículas ya leídas. GNano sigue en Quiz, Teacher, Reader, Music y Notes.
- **D0237-2 · Las palabras ya añadidas se quedan.** Son líneas «coreano = inglés» al final de su página en el texto extraído, y también sobreviven a un reproceso. Si la página acaba en un grupo de partículas, el lector las separa: son palabras aparte, no el final de la última traducción. Si repiten una partícula que el documento ya tiene (`는` con `은/는`, `로` con `(으)로`), no salen otra vez. La línea no se borra. **Límite:** si la página acaba en un punto de gramática, la línea no se distingue de un ejemplo suyo (`frase = traducción`) y se sigue leyendo como tal.

## 2027-01-01 — El lector de PDF entiende toda la plantilla (D0236-1…9)

- **D0236-1 · Partículas por líneas.** La fila se reconoce por lo que es cada línea (partícula / función en inglés / «ejemplo — traducción»), no por la forma de la partícula: valen largas, con paréntesis o espacio (`에다(가)`, `을/를 통해(서)`), la función puede llevar dos puntos o nombrar coreano y el ejemplo puede empezar con un número. Una celda puede ocupar varias líneas. Lo de antes queda como segunda lectura, si encuentra más filas.
- **D0236-2 · Bajo Vocabulary, Words o Sentences todo lo numerado es tarjeta**, aunque el trozo se clasifique como `explanation`. R1-16 sigue en los demás títulos.
- **D0236-3 · Título de gramática sin guion:** `7. 경우` con `Meaning:` justo debajo y con `Structure:` o `Explanation:` es gramática; sin esas partes, palabra. Una palabra con `Meaning:` después de un punto de gramática vuelve al título de su lista.
- **D0236-4 · Coreano entre paréntesis en el significado:** `= To smile (미소를 짓다)` se lee; el coreano pasa a nota. **Descartado:** dejarlo en el significado, que es lo que enseñan Quiz y las tarjetas: daría la respuesta.
- **D0236-5 · Siglas** (2 a 6 mayúsculas: TV, KTX, TOPIK) dentro de una frase coreana: sigue siendo coreana. También si empieza con un número.
- **D0236-6 · Los documentos ya subidos se leen otra vez solos, una vez** (`READER_VERSION`), desde el texto que MuPDF ya sacó: no hace falta el PDF y siguen disponibles mientras tanto. También después de importar un respaldo, que puede ser de una versión anterior. Cada tarjeta sigue a su palabra por todo el documento y conserva sus repasos; una palabra que ahora es gramática se vuelve la tarjeta de ese punto.
- **D0236-7 · Ejemplos de gramática que eran tarjetas** (de partículas o de un título sin guion): se borran solo las que nunca se repasaron. Las que tienen repasos se quedan como están hasta que el dueño decida; esto cambia R1-16, que también las borraba.
- **D0236-8 · Después de `Translation:`, una línea en coreano es el ejemplo siguiente** (también con siglas); si lleva inglés, aunque cite una palabra coreana, sigue la traducción. Antes el Quiz, las tarjetas y Games pegaban la frase a la traducción: se perdía un ejemplo y el primero se quedaba con la traducción del otro. La pantalla Grammar sigue la misma regla.
- **D0236-9 · Diálogo en una línea, «A — B = X — Y»:** si antes del «=» hay una raya larga y todo es coreano, la traducción empieza en el «=». Con la raya sola, con inglés antes del «=» y en las partículas, la raya separa como siempre.

## 2026-12-31 — Beom nuevo en los mazos (D0235-1)

- **D0235-1 · Los 4 Beom de los mazos son los aprobados por el dueño el 31 de diciembre.** Reemplaza el arte de D0202-14; la regla de `deckPose`, los tamaños, el lugar y el fundido no cambian. Nunca estudiado → `beom_mazo_curioso`; `due > 0` → `beom_mazo_saluda`; `availableNow > 0` → `beom_mazo_acecha`; nada → `beom_mazo_calma`. WebP sin pérdida a 4 px por dp (256 px de ancho), copiados sin recomprimir ni recortar: ya están medidos para el corte de la tarjeta. Los 4 dibujos viejos se borran: nada más los usaba.
- **D0235-2 · Fuera lo viejo de Beom (2027-01-01).** Salen del repo `design/rive/characters/beom-final-v3/`, `beom-3d-final-v1/` y `deung_dal.svg`: nada los usaba. También `design/rive/beom/art/beom.rml`, el Beom anterior, que apuntaba a las texturas de `beom-3d-final-v1`: `armar_escena.py` lo sustituye siempre por el nuevo. **Comprobado:** la escena de Games armada sin ellos es idéntica, byte a byte, a la que lleva la app (`assets/games/scene.riv`). Por eso `design/rive/beom/` ya no se abre solo: la escena se arma con `armar_escena.py`. Todo sigue en el historial de git.

## 2026-12-31 — Entrega 0.21.5

- **Versión** 0.21.5 (`versionCode` 26), rama `release/0.21.5` desde `main` con la #206 (D0234-1 a D0234-9): las 7 splash nuevas.
- **Manifiesto unido (release):** los mismos permisos que 0.21.4, sin `INTERNET`, solo `MainActivity` exportada; lo único nuevo es `configChanges="uiMode"` (D0234-7). Skills de permisos e Intents: sin hallazgos. Ninguna dependencia nueva.
- **Pruebas:** 1447 sin fallos (1 saltada), capturas y lint.
- **Medido contra 0.21.4** (OPPO, `.benchmark`, modo avión, las dos compiladas con su perfil):
  - Arranque en frío (4 rondas de 5 en orden alterno, media de las medianas) 157,9 → 160,6 ms (+1,8 %).
  - Splash mientras se mueve, CPU del hilo principal por fotograma: las 7 escenas, dos veces cada una, P90 1,3–2,6 ms, P99 2,7–3,5 ms, pausa más larga 14–19 ms y ningún fotograma de más de 12 ms. En la 0.21.4, 4 de sus escenas al azar: P90 2,0–2,2 ms, P99 9,2–10,5 ms, pausa más larga 18–23 ms. Las escenas no son las mismas.
  - Al final, en el último cuadro, una pausa de 37–55 ms: lo que esperaba detrás (D0234-9).
  - ⚠️ Un toque la cierra en 214–224 ms (5 toques); en la 0.21.4, 172–188 ms (3 toques). Es el Dashboard, que se dibuja en ese momento.
- **Sin medir:** cambiar de pestaña (en la 0.21.4, P90 +10,3 %) y, en el teléfono, la splash girada y con *Quitar animaciones*.

## 2026-12-30 — Splash nuevas de Beom y Deung, en Rive (D0234-1…9)

Las 7 animaciones aprobadas por el dueño sustituyen a las 12 escenas anteriores. Ficha: `design/splash.md`.

- **D0234-1 · Un archivo por escena para los dos temas.** ViewModel `Splash` con las instancias `Claro` y `Oscuro`: `SplashPreload` empieza a cargar antes de saber el tema y la app elige los colores al ponerla.
- **D0234-2 · Versión ligera: hasta 1 px del OPPO, no 0,25.** Con 0,25 px la 2 y la 4 pesaban 604 y 534 KB (meta: 400). El dueño eligió la ligera después de ver las tres juntas en video: 2,9 MB las 7 (1,4 MB dentro del APK; las 12 de antes, 0,7 MB). **Descartado:** quitar detalle al dibujo.
- **D0234-3 · Cada escena dura lo suyo** (2,28–2,90 s) y luego 200 ms de fundido; adiós a los 1,7 s fijos (D19-23), que quedan solo para la imagen quieta.
- **D0234-4 · El título va dentro de la escena.** El de Compose solo sale si Rive no arranca o si ninguna escena carga en 2 s; ese tope evita que una carga atascada tape la app.
- **D0234-5 · Encaje.** `Fit.Cover`; pero el título de `7_foto` acaba cerca del borde y se cortaría en 9:16 o con el teléfono de lado: fuera de las proporciones 0,41–0,51, `Fit.Contain` sobre el fondo liso.
- **D0234-6 · Fuera del repo:** `design/rive/splash/`, `tools/design/splash_vector.py`, los SVG `flash1–3`, `SceneData.kt` y `SplashScene.kt`. Siguen en el historial de git. Los proyectos Rive de las nuevas no van a git: solo los 7 `.riv`.
- **D0234-7 · Sin destello del otro color.** Hasta que la app lee su tema, la ventana salía con el del sistema. Ahora la app se lo dice a Android (`UiModeManager.setApplicationNightMode`), que lo recuerda: vale desde el segundo arranque tras actualizar. `configChanges="uiMode"` evita que la pantalla se reinicie al cambiarlo.
- **D0234-8 · Solo los cuadros del diseño (60 por segundo), también a 120 Hz.** Entre dos cuadros buenos Rive inventaba otro, y en algunos una pata daba la vuelta o un ojo se doblaba durante 1/120 s. La animación lleva `quantize`, que muestra solo cuadros enteros. **Descartado:** rehacer los huesos para que también los intermedios fueran buenos (el diseño aprobado no los tiene).
- **D0234-9 · Lo que carga detrás espera al último cuadro.** El dueño notó la escena lenta al empezar. Medido en el OPPO: el Dashboard se dibujaba con sus datos a los 15 ms y la pantalla vecina se preparaba a los 0,4 s; cada cosa paraba la escena 40–50 ms. Ahora las dos esperan (`splashPlays`) al último cuadro, que está quieto. La pausa más larga durante la escena baja de unos 50 ms a 14–15 ms en las 7; la splash se va unos 0,2 s después. **Descartado:** pedir 120 Hz para la ventana (el dueño no notó diferencia).
- `splash_scene` (abrir una escena concreta) también funciona en StudyQA y `.benchmark`, que no son *debuggable*. Nunca en la release.

## 2026-12-30 — Entrega 0.21.4

- **Versión** 0.21.4 (`versionCode` 25), rama `release/0.21.4` desde `main` con #185 a #203 (la #189 entró dentro de la #190), más la #199 y D0233.
- **APK release compilado en el Mac con el modelo en `models/`:** `embeddinggemma-2-text-270m.litertlm` (sha256 igual que `tools/models/models.sha256`); los 37 archivos de `assets/`, idénticos a su origen. Misma firma que la app instalada.
- **Manifiesto unido (release):** los mismos permisos que 0.21.3, sin `INTERNET`, solo `MainActivity` exportada. Skills de permisos e Intents: sin hallazgos. Ninguna dependencia nueva.
- **Pruebas:** 1445 sin fallos (2 saltadas), capturas y lint.
- **Macrobenchmark contra 0.21.3** (OPPO, modo avión, respaldo de QA; 6 rondas buenas de cada una en orden alterno, medias de 6; la ronda 4 se descartó entera porque en la 0.21.3 no apareció la pestaña Flashcards):
  - Arranque en frío (mediana por ronda) 169,0 → 168,3 ms (−0,4 %).
  - Cambiar de pestaña, CPU por fotograma: P50 1,65 → 1,92 ms (+16 %); **P90 2,92 → 3,22 ms (+10,3 %), ⚠️ justo por encima del +10 %**; P99 7,85 → 9,12 ms (+16 %). El límite por fotograma es 8,3 ms.
  - En una grabación de cada una, el aumento (0,73 → 0,94 ms de media en el hilo principal) está repartido por casi todos los segundos, no en un tirón, y los fotogramas tarde por culpa de la app son 2 → 4 de unos 1880. Lo más probable es que venga de las dos vecinas listas (D0214-7); no se aisló.
- **Ronda en StudyQA** (OPPO, modo avión, respaldo de QA), girada, con letra al 130 % y 200 % y en modo claro: Flashcards, Session done, Teacher vacío, resultados y práctica de un Quiz, Games, Dashboard, My Mistakes, Grammar y Listening Lab. Lo encontrado, en D0233. Sin cierres nuevos en el buffer `crash`.

## 2026-12-30 — Girar el teléfono y letra grande (D0233-1…3)

Salió al probar en el OPPO lo que faltaba de los diseños finales, antes de la 0.21.4.

- **D0233-1 · El círculo de la barra, sobre su icono al girar.** De lado, los botones del sistema ocupan un extremo de la barra; los cinco iconos se repartían lo que quedaba y el círculo, el ancho entero. Ahora los dos usan la misma medida.
- **D0233-2 · Las cuatro calificaciones no se parten** con letra grande («AGAI/N» desde 130 %): se encogen hasta caber en un renglón. Con letra normal, igual que antes. El «246 left» ya no se pega al nombre del deck.
- **D0233-3 · Se quedan como están, por ahora:** girada, la media luna saca por arriba a Flash, Grammar y Mistakes (siguen en la barra); con la letra al doble se cortan palabras en el Dashboard, los decks y el encabezado del Quiz. Todo eso ya estaba en la 0.21.3 y pide diseño.

## 2026-12-30 — Diseños finales, 4 de 4: Teacher y Games (D0232-1…4)

Rama `ui/disenos-4-teacher-games`, sobre `ui/disenos-3-quiz`, sin cambiar el número de versión.

- **D0232-1 · Teacher sin conversación**: una tarjeta con «What should I study?» (el coach, como el botón del Dashboard) y «Quiz on my mistakes» (`fixWeaknesses()`), que solo sale si hay algo que arreglar. Beom con hanbok va pintado sobre su orilla; con menos sitio es más chico y por debajo de 48 dp no sale. Con el teclado abierto no hay nada de esto. En las respuestas sigue el Beom animado de siempre.
- **D0232-2 · Las tres preguntas sugeridas** son texto solo, en tres columnas fijas, de 48 dp de alto o más. Con letra grande bajan de renglón.
- **D0232-3 · «Let's see if you learned» trae un solo personaje**, fijo: Beom o Deung, mitad y mitad, y luego una cara al azar que no salió en la pregunta anterior. Se guarda con la pregunta: es el mismo al girar el teléfono y al contestar. Si no cabe, sale otro que vaya en el otro sitio (arriba o adentro). El cuadro mide 395 dp y sus letras son las de la imagen aprobada. En el OPPO quedan entre 91 y 97 dp sobre el cuadro, menos que el mínimo de 110, así que ahí Beom arriba no sale y casi siempre toca Deung. El dueño lo vio en el teléfono y dejó el mínimo en 110 (2026-12-30).
- **D0232-4 · Fuera los dos personajes en Rive de ese cuadro**: `rememberCastRive`, `loadBeomRive`, `BeomRive` y `LocalGamesRive`, que solo se usaban ahí. Lo demás de `TeacherBeom.kt` no cambia.

## 2026-12-30 — Diseños finales, 3 de 4: Quiz (D0231-1…3)

Rama `ui/disenos-3-quiz`, sobre `ui/disenos-2-flashcards`, sin cambiar el número de versión.

- **D0231-1 · Practicar las que fallaste.** El botón verde abre, encima de los resultados, un quiz solo con las malas. Todo vive en memoria: no llama a `createRun` ni a `answer`, y `QuizPracticeTest` compara todas las tablas antes y después. Cada pregunta conserva su número. La nota del texto es la que dice Quiz history; «these questions still count as missed» solo sale si es verdad (una falla vieja ya arreglada no cuenta). Si se cierra la app a media práctica, vuelven los resultados. Salir a la mitad dice «Leave this practice? Nothing here is saved.»: el texto de hoy habría mentido.
- **D0231-2 · Deung y Beom en los resultados**, pintados encima del cuadro sin medida propia. No salen si el título llega hasta ellos.
- **D0231-3 · Seguir un quiz a medias.** «n left» cuenta las guardadas sin contestar y las de GNano que sigan en memoria. Las habladas nunca cuentan: para saber cuáles eran después de cerrar la app se guardan sus números, sin texto, en `UserPrefs` (`quiz_spoken`, no va en el respaldo). El aviso al salir solo promete seguir si hay una respuesta guardada, porque sin ella el quiz no llega a Quiz history. La fila a medias cambia Details por CONTINUE.

## 2026-12-30 — Diseños finales, 2 de 4: Flashcards (D0230-1…6)

Rama `ui/disenos-2-flashcards`, sobre `ui/disenos-1-gris`, sin cambiar el número de versión.

- **D0230-1 · STUDY ALL · n due** entre los números y Create flashcards; con 0 no existe. Trae solo las pendientes, tantas como dice (`dueCards(withNew = false)`). El recordatorio y cada deck siguen trayendo también las nuevas.
- **D0230-2 · «Decks Created (4)»**: el número va junto al título, no a la derecha.
- **D0230-3 · Línea de avance**, de 5 dp de grueso, bajo la barra: hechas ÷ (hechas + las que quedan). Se queda en su máximo cuando una «다시» vuelve a la cola: nunca retrocede.
- **D0230-4 · Opciones guardadas.** Se abren en una hoja; su candado las deja fijas sobre la tarjeta y el de arriba las vuelve a guardar. Se recuerda en `UserPrefs` (`study_options_pinned`, no va en el respaldo). La primera vez, guardadas.
- **D0230-5 · Session done**, con la cola vacía y al menos una calificación guardada. Cada tarjeta cuenta una vez, con su primera calificación. Beom asoma 120 dp; con menos sitio es más chico, y por debajo de 48 dp no sale.
  - «2 cards come back in 10 min.» cuenta las de esa sesión que vuelven antes de medianoche a la hora más próxima. Con las reglas de hoy casi nunca saldrá: las «다시» y «어려움» regresan dentro de la misma sesión, y las demás tardan un día o más.
- **D0230-6 · No cards due** solo si entraste y no había nada: una de las 8 caras de Deung, sin repetir la última (en memoria: al cerrar la app se olvida). El texto queda en el mismo sitio con todas.

## 2026-12-30 — Diseños finales, 1 de 4: el cuadro gris y arreglos chicos (D0229-1…5)

Rama `ui/disenos-1-gris`, sin cambiar el número de versión. Diseños aprobados por el dueño el 29 de diciembre (`estaticos-v1`, fuera de git).

- **D0229-1 · Pulsar ya no pinta un cuadro gris** en ninguna parte. Lo de dentro baja a 0,97 y vuelve; un toque rápido también se ve. Va en `JustStudyTheme`: sin ripple de Material y con `PressIndication` como indicación de todos. Con *Quitar animaciones* no se encoge. El foco del teclado dibuja un borde de 2 dp. Los botones con canto, la barra y lo que ya tenía su gesto pasan `indication = null`: no se suman.
  - `IconButton` es ahora de la app (mismo tamaño y mismos píxeles): el de Material solo sabe hacer el ripple y se quedaba sin respuesta. Una prueba impide que vuelva.
  - El reloj del recordatorio (`TimePicker`) es de Material: pierde el gris, pero sus números no se encogen.
- **D0229-2 · «Not studied»** en los decks, sin cortarse.
- **D0229-3 · My Mistakes enseña la palabra en coreano** arriba de cada error. No sale si ya está en *Expected*, si no hay, o si la pregunta tiene hueco o inglés (sería una frase a medias, no una palabra).
- **D0229-4 · El enlace a Notes template** usa `brandText` en oscuro. En claro no cambia.
- **D0229-5 · 노트 쓰기 en Teacher** cuando tus notas no lo tienen (`not_found` y `no_context`), al acabar de escribirse. Abre Write a Note.

## 2026-12-29 — La cabecera del Dashboard ya no desenfoca el vacío (D0228-1…2)

- **D0228-1 · Solo se desenfoca lo que asoma:** con el Dashboard arriba del todo no pasa nada por detrás de la cabecera, salvo la corona de la racha, que sube 8 dp. Entonces se desenfocan 16 dp en vez de la franja entera, con el mismo radio a cada altura. Al deslizar, todo sigue como antes. Quitar el desenfoque del todo cambiaba la corona.
- **D0228-2 · Solo en el Dashboard** (`bare` en `JsTopBarScreen`). Teacher y las demás pantallas quedan igual.
- **Medido en el OPPO** (modo avión, datos inventados, racha de 200, las siete escenas; 3 rondas de hoy y 3 de la nueva, alternas): P90 por fotograma de 13,5 a **11,0 ms**, igual que sin ningún desenfoque.
- **El mismo dibujo:** 106 comparaciones píxel a píxel en su pantalla, quieta y deslizada, en claro y oscuro: ningún canal cambia más de 1 de 255.

## 2026-12-29 — El salto nuevo de Beom al acertar (D0227-1…3)

Rama `anim/salto-beom`, sin cambiar el número de versión. Sale de `ui/vidas-edificios` (D0221). Dibujos, movimiento y duración elegidos por el dueño.

- **D0227-1 · El salto con huesos** (versión B): brazos y pies giran con su hueso y los puntos solo corrigen. La mano pasa de dorso a palma en un cuadro, sin mezclar los dos dibujos. Descartada la A, solo con puntos: se veía casi igual y pesaba más.
- **D0227-2 · El saludo de arriba dura 0,1 s más** (opción 1). Del acierto al reposo: 1,58 → 1,39 s; en el aire: 0,86 → 0,58 s.
- **D0227-3 · Solo cambian `scene.riv` y una línea de `armar_escena.py`.** El `.rml` de Beom no se sube (D0215-4). `scene.riv`: 8,28 → 8,91 MB.
- **Medido en el OPPO** (`.benchmark`, modo avión, de noche, con D0221, D0223 y D0225 juntas; una vuelta de cada una; Beom de antes → nuevo):
  - Recién abierto: 167 → 167 a 169 MB; racha 16: 182 → 179. Límite: 225.
  - Una vuelta: acaba en 235 → 234 MB, máximo 260 → 263. Límite: 280.
  - En el acierto, cuadros de más de 16 ms: 3 de 268 → 1 de 270. En reposo, P90 6 → 6 ms.
  - Grabado y revisado cuadro a cuadro: 142 cuadros, ninguno roto.
- **Sin probar en el teléfono:** el salto cortado por otro gesto (en la CLI de Rive, 126 órdenes sin error) y de día. Con *Quitar animaciones* no hay salto, como antes.

## 2026-12-29 — Avisos y guardados (D0226-1…10)

Rama `fix/avisos-y-guardados`, sin cambiar el número de versión. Sale de `fix/datos-y-tarjetas` (D0222). Son los arreglos A8, A9, A10 y A13 a A17 de la auditoría del 28 de diciembre y el cambio D3, aprobados por el dueño.

- **D0226-1 · Reprocesar un PDF y que falle no borra lo que tenía** (A8). Si ya se había leído bien y el fallo es inesperado (sin espacio, un error de lectura), sigue *Ready* con tus palabras añadidas y sale el aviso en su tarjeta. Un PDF rechazado (dañado, escaneado) se limpia como antes.
- **D0226-2 · Borrar un PDF rehace Grammar de una sola vez** (A9). Si la app se cierra a la mitad, no cambia nada en los demás.
- **D0226-3 · Las notas siguen en Where It Goes hasta que se guardan** (A10). Si falla, el error sale ahí. Si sales mientras guarda y falla, Write a Note se abre con el texto.
- **D0226-4 · Shadowing guarda todas las frases** (A13), no solo la primera.
- **D0226-5 · Guardar una canción dos veces seguidas crea una** (A14).
- **D0226-6 · Games recupera el marcador y las palabras por repasar** si Android cierra la app a mitad de la sesión (A15).
- **D0226-7 · *Try again* no hace nada mientras Teacher contesta otra pregunta** (A16); antes la pregunta desaparecía.
- **D0226-8 · Atrás y Discard en Where It Goes** (D3). Atrás vuelve a Write a Note con el texto, y lo que habías rellenado vuelve al pulsar *Check*. *Discard* pregunta si hay notas escritas. Lo ya añadido no vuelve con el texto.
- **D0226-9 · `NotesFlowTest` cierra sus pantallas antes que la base** (A17): dejaba trabajo a medias que hacía fallar la prueba siguiente.
- **D0226-10 · Pausar justo cuando acaba una ronda ya no la quita del marcador.** La pausa leía las cifras guardadas antes de que entrara esa ronda y las ponía encima. Lo encontró el CI: `aRoundThatEndsUnderThePauseShowsItsResultOnResume` fallaba a veces.

## 2026-12-29 — La escena de Games, del tamaño de su franja (D0225-1…3)

Rama `perf/escena-de-su-franja`, sin cambiar el número de versión.

- **D0225-1 · Dos superficies en vez de una:** jugando, la escena usa una del tamaño de su franja; en la portada y el resumen, la de pantalla entera. Siempre con relevo: la nueva se prepara 4 cuadros antes de quitar la vieja, porque sin eso se ve un cuadro roto. Solo una de las dos mueve la escena. Si el cambio se arrepiente a la mitad, la que estaba no llega a parar (`rememberSurfaces`).
- **D0225-2 · Con «Quitar animaciones»** ninguna de las dos se desplaza: la nueva se dibuja sobre la vieja, que se queda en su sitio. Antes se veía un cuadro con la escena cortada abajo.
- **D0225-3 · No cambia** el dibujo, los tiempos ni la curva.

## 2026-12-29 — Importar un respaldo sin quedarse a medias, y números de documento (D0224-1…4)

Rama `fix/respaldo-y-numeros`, sin cambiar el número de versión. Son A5, A6 y A7 de la auditoría.

- **D0224-1 · Los PDFs y la base cambian juntos.** Antes, si el import fallaba al final o ColorOS cerraba la app, la base ya era la del respaldo y los PDFs podían faltar, aunque la app decía «Nothing was changed». Ahora la carpeta de antes se aparta con otro nombre (`backup-files.old-N`) y se borra solo cuando el import N está en la base. La base guarda ese número en su cabecera (`application_id`), dentro de la misma transacción: no cambia el esquema. Al abrir la base se termina o se deshace lo que quedó a medias (`FilesSwap`).
- **D0224-2 · El import para la cola de PDFs** y espera a que suelte el que está leyendo. Antes su texto podía acabar dentro de un documento importado. Si el import falla, la cola sigue donde estaba.
- **D0224-3 · Un número de documento no se repite en este teléfono:** el siguiente es mayor que el último dado (`last_document` en `files.json`), que todos los documentos y que los que recuerdan tarjetas, preguntas y decks. Antes, al borrar el PDF más nuevo y guardar sus tarjetas, el siguiente PDF se quedaba con ellas. El último número no va en el respaldo; tras importar mandan los otros tres.
- **D0224-4 · Las tarjetas ya mezcladas no se mueven ni se borran** (decisión del dueño).
- **Descartado:** una tabla nueva para marcar el import (cambia el esquema y pide migración).

## 2026-12-29 — Games lee cada animación cuando se usa (D0223-1…2)

Rama `perf/animaciones-al-usarlas`, sin cambiar el número de versión.

- **D0223-1 · `deferDecoding = true` al abrir `scene.riv`:** antes se leían todas las animaciones al abrir Games, también las que no salían. Solo la escena de Games: Teacher y la portada no se han medido.
- **D0223-2 · Límite de memoria del dueño:** 225 MB recién abierto; 280 en una sesión larga, sin seguir subiendo en la tercera vuelta.
- **Medido en el OPPO** (`.benchmark`, modo avión, de noche, Hangman; dos pasadas; antes → ahora):
  - Recién abierto: 211 a 213 → 182 a 185 MB. Racha 16: 222 a 245 → 195 a 196.
  - P90 6 a 7 → 6 a 8 ms; P99 7 a 12 → 7 a 11 ms.
  - Sesión larga, con los tres edificios de D0221 (prototipo de la auditoría, una pasada): 260 MB al acabar la primera vuelta, 267 la segunda y 268 la tercera; máximo 275. Lo que ya se usó no se suelta.
- **Se dibuja igual:** 4980 cuadros comparados, 0 distintos (28 dic, rive-android 11.17.2). **Repetirlo al actualizar Rive.**

## 2026-12-29 — Datos que se perdían y tarjetas atascadas (D0222-1…7)

Rama `fix/datos-y-tarjetas`, sin cambiar el número de versión. Salen de la auditoría del 28 de diciembre; el dueño aprobó los arreglos. Cada uno tiene una prueba que fallaba antes.

- **D0222-1 · El respaldo suma lo que copia** (A1). La suma de control de cada PDF y de cada texto sale de los bytes que entran en el ZIP, no de `files.json`: si algo se procesaba a la vez, el respaldo salía «bien» y luego no se podía importar.
- **D0222-2 · Notes se reconoce por su número y por su nombre** (A2). Al borrarlo, otro PDF puede recibir su número; ya no se toma por Notes ni se sobrescribe.
- **D0222-3 · Editar y borrar van a la nota que tocaste** (A3). My Notes manda la nota, no solo su lugar; si ya no está, no se cambia nada. La lista sigue sin bloquearse mientras dice «Updating your notes…» (`design/notes.md` 2); si cambia con el menú o la pregunta abiertos, se cierran.
- **D0222-4 · La tarjeta se borra después de la nota** (A4). Si la nota no se pudo borrar, su tarjeta y su historial siguen.
- **D0222-5 · La valoración se guarda al tocar** (A11, C7, S4), no 150 ms después; salir enseguida ya no la pierde. La tarjeta vuelve a su sitio después de cada valoración: también si vuelve la misma, y si no se pudo guardar, que ahora lo dice («Couldn't save the review.»). En Listen Only, la tarjeta que vuelve suena otra vez.
- **D0222-6 · Una ronda que acaba durante la pausa se guarda** (A12) y su resultado sale al seguir. Antes el juego se quedaba atascado.
- **D0222-7 · Sin probar en el teléfono.** Las pruebas de Notes usan un PDF de mentira, porque el Mac no puede crear uno.

## 2026-12-26 — Las oportunidades son tres edificios (D0221-1…7)

Rama `ui/vidas-edificios`, sin cambiar el número de versión. Dibujo y animaciones aprobados por el dueño.

- **D0221-1 · Tres edificios en lugar de los faroles y su cuerda:** neón, palacio y torre de Namsan. Se apagan de derecha a izquierda y se prenden al empezar otra ronda. `lanterns` solo recibe 0 o 3; se quitan `l4`, `l5` y el temblor (`last`). Su `.rml` no se sube; van el `scene.riv` y el script que lo arma (`armar_escena.py`, `vidas()`).
- **D0221-2 · Suben desde el suelo y se hunden al salir** (0,4 s), y la ciudad del fondo se esconde detrás de las colinas a la vez. No salen en la portada ni en el resumen. Los juegos sin oportunidades se ven igual que antes.
- **D0221-3 · Sin oportunidades, la app no apaga los edificios:** se van como están. Si no, al terminar una ronda ganada se vería la animación de perder.
- **D0221-4 · Deung descansa encima del palacio** mientras hay edificios (x 304, y 60 dp); en su sitio de siempre tapaba el neón. En las rachas 7 y 9 sigue rodeando la fogata, y para la carrera de la 16 y el agua usa su sitio de antes.
- **D0221-5 · Quitar animaciones:** entrada nueva `l1…l3/still`; van directo al último cuadro. **Sin Rive**, tres siluetas sencillas en el mismo sitio (`drawBuildings`).
- **D0221-6 · Word Recall pasa a 3 oportunidades** (antes se perdía al segundo error). Los edificios están prendidos desde el principio y cada error apaga uno; ya no se prenden al mostrar las palabras ni al acertar. Con dos errores ahora se gana: sube la racha, el nivel puede subir antes y solo se repasa la palabra fallada (al perder, siguen contando todas).
- **D0221-7 · TalkBack en Hangman dice «2 buildings left»**, solo en inglés, como el resto de ese aviso.
- **Medido en el OPPO** (StudyQA, modo avión, de noche, Hangman; escena de D0219 → esta):
  - Memoria: racha 3, 230 a 234 → 244 a 248 MB; 10, 232 a 233 → 244 a 250; 15, 233 a 237 → 247 a 252; 16, 240 a 243 → 253 a 257. Pesa el dibujo de los edificios; quitarles las animaciones o los recortes no baja nada. En un juego sin edificios quedan unos 5 MB.
  - Al cambiar de juego sube a unos 270 MB en el tercero y ahí se queda.
  - Fluidez: P90 5 a 9 ms; P99 6 a 12 ms.
  - `.benchmark`, donde se fijó el límite de 225: racha 3, 211 a 213 → 226 a 227 MB; 10, 213 a 214 → 228 a 229; 15, 214 a 216 → 230; 16, 220 → 235 a 238. **Pasaba del límite entre 1 y 13 MB; con D0223 ya cabe** (29 dic, `.benchmark`: racha 3, 193 a 194 MB; 10, 195 a 204; 15, 200; 16, 208. P90 6 a 10 ms y P99 8 a 13; las rachas 15 y 16, una sola pasada). P90 6 a 7 → 6 a 8 ms; P99 7 a 10 → 9 a 11 ms.
- **Sin probar en el teléfono:** *Quitar animaciones* y TalkBack con los ajustes del sistema, y entrar desde el menú de Games (sí con la misma pantalla y su portada).

## 2026-12-25 — Beom contesta en Teacher (D0220-1…7)

Rama `ui/teacher-beom`, sin cambiar el número de versión. Diseño, tamaño (85 dp), gestos y las siete caras aprobados por el dueño. Medidas y tiempos en `design/teacher.md`.

- **D0220-1 · La respuesta se escribe poco a poco**, 22 letras por segundo, entre 1,2 y 9 s. Solo cambia cómo se enseña: llega entera, como antes. El avance vive en la pantalla (`Telling.kt`), no en el ViewModel; por eso al volver o girar sale completa. El texto se acomoda entero desde el principio y se descubre: ninguna palabra salta de renglón y TalkBack lo tiene todo.
- **D0220-2 · Pensar dura al menos 1,2 s.** Con una respuesta casi inmediata, Beom contestaría antes de acabar de asomarse. Con *Quitar animaciones* no hay espera.
- **D0220-3 · La cara va con la pregunta** (`Exchange.face`), del 1 al 7 y nunca la anterior.
- **D0220-4 · Teacher tiene su propio archivo**, `assets/teacher/teacher.riv` (1,7 MB). Ya no abre la escena de Games. Cada pregunta abre su propia instancia, porque la cara y el asomarse se leen una sola vez, al empezar la máquina. Su `.rml` no se sube; va el script que lo arma (`design/rive/teacher/`).
- **D0220-5 · La burbuja se dibuja con un rectángulo redondo y la colita encima**, no con un solo contorno. Se ve igual, pero con un `Path` que cambia de tamaño la GPU guardaba una máscara por cada tamaño: 742 texturas y 452 MB mientras se escribía. Ahora, 153 MB.
- **D0220-6 · La lista baja con la respuesta** hasta el principio de tu pregunta; si arrastras, se queda donde la dejaste. Con el teléfono en horizontal no caben Beom, tu pregunta y el texto, así que sigue hasta el final.
- **D0220-7 · Beom solo está en la última respuesta.** Al mandar otra pregunta, el de antes desaparece de golpe: no hay una salida diseñada.
- **Medido en el OPPO** (StudyQA, modo avión, respuestas inventadas; antes → ahora):
  - Memoria: 203 a 214 → 150 MB como máximo, y no crece con diez respuestas seguidas (límite 225).
  - Beom tarda en cargar 288 a 347 → 117 a 138 ms.
  - P90: pensando, 10 a 11 → 10 ms; escribiendo, 12 a 13 ms.
- **Sin probar en el teléfono:** *Quitar animaciones* y TalkBack con los ajustes del sistema (solo con pruebas y con la pantalla quieta de StudyQA), y Teacher con notas reales.

## 2026-12-25 — Beom nuevo en Games, con Deung (D0219-1…7)

Rama `anim/3-beom`, sin cambiar el número de versión. Sale de `anim/2-deung`: lleva también lo de D0218 y reemplaza su PR. Diseño, videos y altura aprobados por el dueño.

- **D0219-1 · Beom es otro dibujo, el mismo en todas partes:** Games, Teacher y la pregunta de Memory Flip. Rachas 14, 15 y 16 nuevas: se le prende la cola, voltea a ver el fuego y sale corriendo con Deung detrás. Su `.rml` no se sube; van el `scene.riv` y el script que lo arma (`armar_escena.py`, `beom()`).
- **D0219-2 · Pisa 36 unidades más abajo** (`BAJA`), dentro de la franja oscura del suelo y a la altura de las piedras. Siempre va delante de la fogata: ya no hay cambio de orden en las vueltas.
- **D0219-3 · Beom le avisa a Deung dentro del `.riv`.** Cinco números suyos (`quema`, `chispa14`, `sale16`, `vuelta16`, `agua`) pasan a Deung por nodos de la escena; la app no los escribe. Al perder con 16, Deung espera a que Beom frene en su sitio antes de echarle el agua. Se conservan los 300 ms de D0218-4.
- **D0219-4 · Entrada nueva, `beom/lastLife`:** se preocupa una vez cuando los faroles se apagan hasta quedar uno. No cuando se enciende el primero (en Word Recall se encienden al acertar) ni con *Quitar animaciones*.
- **D0219-5 · Deung se aparta en las rachas 11, 12 y 13** para no rozarle la oreja a Beom. En 5, 6, 8 y 10 todavía se la tapa un poco, como antes.
- **D0219-6 · La tarjeta de Memory Flip usa la escena ya cargada** (`LocalGamesRive`), en vez de abrir el archivo otras dos veces: con la escena nueva subía a unos 360 MB. Deung va en 48 × 80 dp porque su artboard es más alto; se ve del mismo tamaño.
- **D0219-7 · Al fallar la primera de dos preguntas, la tarjeta se queda en ella.** Venía de D0201-11: con racha de 10 o más pasaba a la segunda, ya contestada, y Beom podía celebrar. La ronda ya contaba como perdida.
- **Medido en el OPPO** (modo avión, de noche; escena de D0218 → esta):
  - Games, `.benchmark`: 200 a 206 → 205 a 219 MB (límite 225; una lectura de 231 justo después de instalar, que no se repitió). P90 6 a 8 → 5 a 7 ms; P99 9 a 10 → 7 a 11 ms.
  - Memory Flip, `.benchmark`: 315 a 325 → 244 a 250 MB. P99 10 a 12 → 8 a 9 ms.
  - Teacher, StudyQA: 189 a 199 → 203 a 214 MB; Beom tarda en cargar 218 a 263 → 288 a 347 ms. Fluidez igual (P90 10 a 11 ms).
  - Perder con 16, StudyQA: 224 a 235 → 243 a 248 MB. P90 8 a 9 → 5 a 6 ms.
- **Lo que quedaba para el Beom nuevo (D0218):** ya se sienta delante de la fogata y no da la vuelta por la colina, así que el pie suelto y el verse de canto no pueden darse. Al volver a subir tras perder con 16 conserva los ojos (visto en 12 a 15).
- `RiveGamesSceneTest` ya no pide que las piedras se vean siempre: Beom pasa delante. Pide que no se muevan, que se vean enteras cuando él no está y que la llama nunca falte.

## 2026-12-25 — Deung nuevo en Games, con su agua (D0218-1…6)

Rama `anim/2-deung`, sin cambiar el número de versión. Diseño y videos aprobados por el dueño. Beom sigue siendo el de hoy.

- **D0218-1 · Deung y su agua son dos artboards con la misma instancia.** El agua va en el espacio de la escena: no gira con él ni se corta. Cambia de orden con la fogata en las vueltas de la 15 y la 16 (`armar_escena.py`, `deung()`). El `.rml` del personaje no se sube.
- **D0218-2 · Sus colores son suyos:** 19, copiados de `Noche` y `Atardecer` al cambiar de tema, como los de la fogata.
- **D0218-3 · Deung aguanta la risa al ganar la ronda,** ya no en cada pieza. Entradas nuevas: `deung/lost` (grita al perder de 3 a 15) y `deung/mirada` (sigue el dedo).
- **D0218-4 · Al perder con 16, Beom se entera 300 ms después** (elegido por el dueño): es lo que tarda Deung en llegar sobre él. `beom/lost` va antes que `beom/fire`; al revés, se empapa de golpe. Con *Quitar animaciones*, todo a la vez.
- **D0218-5 · Los ojos de Beom al perder.** Desde la fase 20C, la mirada de reojo a Dal le sacaba los ojos de la cara (cuatro números de `GlanceDal` con el sitio antiguo). Corregido.
- **D0218-6 · Empapado no mira de reojo:** le tapaba la cara mojada. Sigue haciéndolo al perder de 2 a 15.
- **Queda para el Beom nuevo:** sin ojos en las rachas 12 a 15 después de perder con 16, un pie suelto bajo la colina y verse de canto si se pierde al dar la vuelta.
- **Medido en el OPPO** (modo avión; antes → ahora):
  - `.benchmark`, de noche, rachas 10 / 15 / 16: memoria 198 / 191 / 192 → 215 / 204 / 208 MB (límite 225). P90 7 / 7 / 7 → 6 / 6 / 6 ms; P99 11 / 11 / 11 → 10 / 8 / 10 ms.
  - StudyQA, que gasta más: corriendo con 16, 229 → 245 MB; justo después de perder, 223 → 239 MB, igual de noche y al atardecer. P90 5 → 6 a 7 ms; P99 10 → 11 ms.
  - El Deung nuevo suma unos 16 MB. Con el Beom nuevo quedará justo: hay que volver a medir.
**Descartado:** quitar los brillos del agua (solo 39 KB menos).

## 2026-12-24 — Study streak con Deung (D0217-1…10)

Ficha: `design/racha-deung/RACHA_DEUNG.md`. Rama `ui/racha-deung`, sin cambiar el número de versión. Solo cambia el dibujo: la racha se calcula como antes.

- **D0217-1 · `racha.mjs` traducido a Compose,** función por función y con sus mismos números (`ui/dashboard/streak/StreakArt.kt` y `Deung.kt`). Sin Rive, imágenes ni dependencias. Comparado con 294 fotogramas de la referencia (siete escenas en diez momentos, nueve niveles, claro y oscuro): solo cambia el suavizado de los bordes. Este Deung no es el de Games.
- **D0217-2 · Entrar se decide en la navegación** (`AppNavState` → `StreakLot`), no al componer la pantalla: así no cuentan la vecina que espera al deslizar, la vista previa de Atrás, girar, cambiar de tema, abrir *More* ni volver de otra app. Volver de Settings, abierto sobre el Dashboard, sí es entrar.
- **D0217-3 · El sorteo vive en memoria,** lo que dure el proceso. La escena se gasta cuando empieza a moverse, no antes: un deslizamiento arrepentido no gasta ninguna.
- **D0217-4 · Espera a que se vea:** a los datos, a que el gesto llegue y a que se vaya la pantalla de inicio (`splashCovers`, como en D0216-5).
- **D0217-5 · Menos de 7 días:** Deung duerme en el centro y no hay sorteo. `racha.mjs` también lo dibuja dormido a la derecha en dos escenas; manda la ficha.
- **D0217-6 · Un solo reloj de 0 a 2,5 s, leído al dibujar.** Cada capa (detrás y delante del texto) tiene su propia lista de dibujo: el texto no se repinta. Al acabar no se piden más fotogramas.
- **D0217-7 · El número sube 3 dp en los cuatro KPI,** a la altura de la lámina (línea base a 53 dp). Con el sitio de antes, el fuego de 100 días o más pisaba las cifras. Las tarjetas siguen midiendo 80 dp. Con letra grande, la racha pide 3 dp más por lo mismo.
- **D0217-8 · Con Deung a la derecha,** el título y el número se encogen si no caben en el centro. Nunca se desplazan.
- **D0217-9 · Colores nuevos, a mano** en `design/tokens.json` y en los `.kt` (ver D0216-7). `streak-70` pasa a tener uno para claro y otro para oscuro. Los que son iguales en los dos temas no están en `JustStudyColors`: esa clase no admite más de 127 colores (límite de la JVM).
- **D0217-10 · El borde de cada hoja son dos rellenos,** una hoja oscura y otra de color dentro, no un trazo. Con 200 días hay 80 hojas y un trazo en cada una llevaba el P90 a 10,0 ms. Se ve igual: solo cambia el suavizado.
- **Medido en el OPPO** (modo avión, `.benchmark`; antes → ahora, dos rondas de cada una):
  - Las siete escenas con 200 días, CPU: P90 10,0 → **8,8 ms** (límite 8,3), P99 16,2. ⚠️ Se pasa, pero no por la racha: con todo su dibujo apagado, otra medida da 8,7. Sin un dedo en la pantalla el teléfono baja el procesador a 1 GHz, y repintar el Dashboard entero ya cuesta eso. La cabecera desenfoca su franja en cada fotograma, también en reposo: es lo primero que mirar si se quiere bajar.
  - Al acabar la escena: 0 fotogramas en 30 s.
  - Deslizar, P90: 6,7 / 6,7 → 7,1 / 6,9 ms. Primer deslizamiento: 8,8 / 7,5 → 8,4 / 9,1 ms. Arranque: 178 / 176 → 178 / 187 ms.
**Descartado:** un temporizador por escena o por pieza; guardar el orden del sorteo en disco; juntar las hojas quietas en un solo trazo (9,3 ms); mandar todas las hojas en una orden (8,5 ms, dentro del margen, a cambio de 60 líneas).

## 2026-12-24 — KPIs con etiqueta (D0216-1…7)

Ficha: `design/kpis-etiqueta.md` (diseño 19, elegido por el dueño). Rama `ui/kpis-etiqueta`, sin cambiar el número de versión.

- **D0216-1 · Tarjetas planas.** Los cuatro KPI del Dashboard y la tira de Flashcards pierden el borde y usan `kpi-face`. Bajo cada KPI, una etiqueta redonda montada en el borde: la llama de la racha, el tiempo de esta semana o la comparación de hoy.
- **D0216-2 · Las cuatro miden siempre lo mismo.** `KpiGrid` da a todas el alto de la que más necesita (80 dp como mínimo), también cargando y con letra grande. Antes solo se igualaba cada fila.
- **D0216-3 · Study time de esta semana.** `Weekly.studySecondsThisWeek` suma los mismos segundos que el total (sesiones y Games con alguna ronda) desde hace 7 días exactos, como *Words learned/wk*. El total no cambia. TalkBack añade «1 h 45 min this week».
- **D0216-4 · Los niveles de la racha** cambian el borde por la etiqueta, y sus títulos tienen un color para claro y otro para oscuro. Desde 100 días, 🔥 en lugar de la llama.
- **D0216-5 · Entrada (M-5).** Un solo reloj de 2,4 s para los cuatro, leído al dibujar: ruedan las cifras, aparece la etiqueta y salta la flecha, sin recomponer. Solo la primera vez tras abrir la app, y no se repite si los datos cambian. Empieza cuando se va la pantalla de inicio (1,7 s): los datos llegan antes y, detrás de ella, no se veía (visto en el OPPO; a la cuenta de antes le pasaba lo mismo). Con *Quitar animaciones*, directamente el final.
- **D0216-6 · La flecha salta hacia donde apunta:** la de subir, arriba; la de bajar, abajo. La ficha solo dice «3 dp, dos veces».
- **D0216-7 · Colores nuevos, a mano** en `design/tokens.json` y en los `.kt`. `tools/design/gen_tokens.py` no se puede ejecutar hoy: `tokens.json` no tiene cambios anteriores de los `.kt` (barra de 68 dp, título de 28 sp, texto de la barra de 11 sp) y los desharía.
- **Medidas** (OPPO, modo avión, `.benchmark` con el respaldo), `main` → esta rama:
  - Arranque en frío, medianas de dos rondas alternas: 158 y 152 → 163 y 160 ms (+4 % de media).
  - Cambiar de pestaña, P90 de CPU en tres rondas: 2,3 / 5,7 / 5,8 → 5,7 / 5,7 / 6,6 ms (mediana, 5,7 en las dos).
  - Abrir en frío, entrada incluida (`firstSlideFrames`), P90 de CPU: 8,0 → 7,0 ms (límite, 8,3).
**Descartado:** un componente de texto por cifra (recompone y mide en cada fotograma); cortar un valor largo (se encoge hasta caber).

## 2026-12-24 — La fogata nueva en Games (D0215-1…5)

Rama `anim/1-fogata`, sin cambiar el número de versión. Diseño aprobado por el dueño: fogata de rachas, de 0 a 16.

- **D0215-1 · Una sola fogata, siempre a la vista** (regla del dueño). Antes había dos copias, `fire` y `fireFront`, que se turnaban con la opacidad. Ahora la misma fogata cambia de orden (`DrawRules`), delante o detrás de Beom, en las vueltas de la 15 y la 16. Ninguna animación toca su sitio, su tamaño ni su opacidad, y su bucle no se reinicia. Solo se apaga al perder la racha.
- **D0215-2 · Mismas entradas:** `fire/streak`, `fire/lost` y `fire/lostBig`. Sus 20 colores se copian en la misma instancia al cambiar de tema, desde `Oscuro` y `Claro`.
- **D0215-3 · «Quitar animaciones» avanza 2 s, no 400 ms.** Con 400 ms, piedras y anillos salían a medias. Con animaciones, al abrir se siguen saltando solo 400 ms.
- **D0215-4 · Los `.rml` de los personajes nuevos no van al repo** (el dueño, 2026-12-24): pesan demasiado. Al repo van `scene.riv` y `design/rive/beom/armar_escena.py`, que arma la escena en `build/escena` sin tocar `art/`.
- **D0215-5 · La escena de respaldo en Canvas no cambia.**
- **Medidas** (OPPO, modo avión, `.benchmark`, noche, rachas 3 / 15 / 16), antes → después:
  - Memoria: 176 / 186 / 186 → 205 / 203 / 205 MB (límite propuesto, 225). Atardecer: 191 / 197 / 194 MB.
  - P90: 9 / 9 / 9 → 9 / 6 / 7 ms. P99: 11 / 11 / 11 → 11 / 10 / 11 ms.
  - Abrir Games: 149 → 149 ms de media. Cálculo de Rive hasta el primer dibujo: 83 → 100 ms (4 y 2 medidas).
  - `scene.riv`: 2,87 → 3,69 MB.
  - Perder con 16, en StudyQA y con las dos versiones: P90 de 9 a 10 ms y P99 de 11 a 12 ms, iguales antes y después. Memoria, mediana de cuatro: 218 → 233 MB. StudyQA gasta más que `.benchmark`, y perder no suma: 211 a 221 MB corriendo y 213 a 215 después.
- **Sin medir:** cuánto tarda Teacher, que carga el mismo archivo.
**Descartado:** una segunda vista de Rive solo para la fogata (la de la prueba); dos copias que se turnan.

## 2026-12-23 — Deslizar entre las cinco pantallas de la barra (D0214-1…10)

Ficha: `design/deslizar-pantallas.md`. Rama `ui/deslizar-pantallas`, sin cambiar el número de versión.

- **D0214-1 · Una escena propia de Navigation 3.** Las raíces de los destinos se dibujan en `PagesScene` (`AppNavDisplay.kt`): la pantalla actual y, solo durante el gesto, su vecina pegada. La vecina no entra en la pila hasta que el deslizamiento llega, y al llegar la escena sigue siendo la misma: `NavDisplay` no anima, no pausa ni vuelve a crear nada. Tocar un icono cambia de escena y conserva su fundido. Atrás no cambia.
- **D0214-2 · Una sola posición.** `PageSlide.offset` coloca las dos pantallas, la burbuja, la muesca y los iconos. Se lee al colocar y al dibujar: ninguna pantalla se recompone mientras se mueve.
- **D0214-3 · Nada pasa hasta llegar.** La vecina se ve (`LocalPeeking`), pero no recibe toques ni la lee TalkBack. Si ya tenía datos no los relee; Reader y Listening no arrancan ni paran la voz. En Games solo se ve la noche de su apertura; la partida empieza al completarse.
- **D0214-4 · Las filas que se mueven de lado** (filtros de Grammar y Music, sugerencias de Teacher) se quedan su gesto con `ownSwipe()`, también en sus extremos.
- **D0214-5 · También durante el fundido de un toque.** La primera versión ignoraba el dedo los 0,7 s que dura el fundido de tocar un icono; lo encontró el macrobenchmark. Ahora el gesto está alrededor de `NavDisplay` y vale siempre, incluso hacia la pantalla que se está yendo. La velocidad se mide desde que el dedo toca, para no perder un gesto muy breve.
- **D0214-6 · Mientras se mueven, cada pantalla es una imagen** (`CompositingStrategy.Offscreen`): se pinta una vez y se mueve, en lugar de pintarse en cada fotograma.
- **D0214-7 · Las dos vecinas esperan listas** (tras probarla el dueño: «un poco de lag o corte»). Componer la vecina al mover el dedo costaba un fotograma de 11–41 ms en cada gesto; el P90 lo escondía. Ahora, en reposo, se componen las dos vecinas fuera de la vista. Cambia lo que decía la ficha («solo durante el gesto o justo antes»); las otras siguen sin mantenerse vivas. Mientras esperan no reciben toques, ni Atrás, ni mensajes, ni animaciones sin fin, y dejan de escuchar datos a los 2 s.
- **D0214-8 · Muelle de rigidez 1500** en lugar de 400: el cambio se sentía lento.
- **D0214-9 · StudyQA ya no es depurable:** era mucho más lenta que la app y no servía para juzgar la fluidez. A cambio, sus recordatorios usan el margen normal, no el de 1 minuto.
- **D0214-10 · Dashboard, siempre el primero de la barra** (petición del dueño): no se levanta, no tiembla y ningún icono ocupa su sitio. Un orden guardado de antes lo recoloca al leerlo; los demás conservan su orden. Así se puede deslizar nada más abrir la app.
- **Medidas** (OPPO, modo avión, respaldo de QA), antes → después de D0214-7 y 8:
  - Peor fotograma de cada gesto, 20 gestos: media 16,1 → 6,6 ms; máximo 41 → 8 ms.
  - Fotogramas tarde por culpa de la app durante el gesto: 18 → 0. En reposo, al preparar las vecinas, 16.
  - P90 de CPU: 5,5 → 5,1 ms (límite 8,3). Memoria: 195 → 201 MB.
  - Contra `main` (2 rondas de cada una): tocar pestañas P90 5,70 → 5,95 ms (+4 %); arranque en frío 156,3 → 155,3 ms.
- **Ronda en StudyQA:** los cinco, ida y vuelta, despacio y rápido, con dos órdenes de barra; arrepentirse a mitad; bajar con el dedo torcido; media luna abierta; Teacher con y sin teclado; sugerencias; Games desde los dos lados, sin salir deslizando en juego ni en el resumen. Buffer `crash` vacío. Los toques breves (60–120 ms) pasan todos.
**Descartado:** `HorizontalPager` (mantiene su propia posición y su propia lista de páginas, aparte de las pilas de Navigation 3); meter la vecina en la pila al empezar el gesto (habría que deshacerlo al volver).

## 2026-12-22 — Entrega 0.21.3

- **Versión** 0.21.3 (`versionCode` 24), rama `release/0.21.3` desde `main` con #176 a #183 (D022-1 a D022-23 y D0213-1 a D0213-6).
- **APK release compilado en el Mac con el modelo en `models/`:** `embeddinggemma-2-text-270m.litertlm` (sha256 igual que `tools/models/models.sha256`), los 10 archivos de Kiwi y `dictionary.db`, idénticos a su origen. Misma firma que la app instalada.
- **Manifiesto unido (release):** sin cambios frente a 0.21.2: los mismos permisos, sin `INTERNET`, solo `MainActivity` exportada. Skills de permisos e Intents: sin hallazgos. Única dependencia que cambia: Compose BOM 2026.09.00 → 2026.11.01.
- **Macrobenchmark contra 0.21.2** (OPPO, modo avión, respaldo de QA; 4 rondas de cada una en orden alterno, medias de 4):
  - Arranque en frío (mediana por ronda) 164,8 → 164,6 ms (−0,1 %).
  - Cambiar de pestaña (P90) 2,27 → 2,40 ms (+5,5 %).
  - Los dos dentro del +10 %. El coste de la cabecera borrosa al desplazar (Library, +18 % de CPU, aceptado; Dashboard, +11 %) se midió en la #177 y no se repitió aquí.
- **Ronda en StudyQA** (OPPO, modo avión, respaldo de QA, documentos inventados):
  - Borrar un PDF en cada etapa y en la cola: sin restos, y el otro termina. Cerrar la app a medias: continúa al abrirla. ✅
  - Ocho PDF subidos entre 0 y 0,5 s después de otro: todos arrancan solos (D0213-6). ✅
  - Borrar desde Library con y sin tarjetas. ✅
  - Quiz completo y su Details en el historial; un crucigrama ganado, con la voz al final. ✅
  - Cabeceras de una canción abierta, Song Words (vacía), Check the Lyrics y Where It Goes. ✅
  - Barra: 50 vueltas, 20 arrastres cortos y 5 toques, sin cuadro blanco. ✅
  - Respaldo con Music Study (2 canciones inventadas): exportar → importar. ✅
  - El buffer `crash`, vacío. ✅
- **Instalada en el teléfono del dueño** (tras su respaldo y su OK) con `adb install -r`, sin desinstalar: `versionName` 0.21.3, `versionCode` 24, `firstInstallTime` 2026-12-04 14:08:59 (el de siempre), buffer `crash` vacío. StudyQA se queda instalada; la app de medir, desinstalada.

## 2026-12-22 — 0.21.3: un PDF subido justo después de otro (D0213-6)

- **D0213-6 · Cada subida arranca su propio trabajo.** Un PDF subido mientras el servicio preparaba la búsqueda por significado del anterior (D021-17) se quedaba en espera hasta volver a abrir la app: `ProcessingService` ignoraba el aviso porque aún estaba trabajando, y la cola ya la había mirado. Estaba desde la 0.21.0 y salió en la ronda del OPPO (subiéndolo 0,1 s después).
- **Arreglo:** cada `onStartCommand` recorre la cola y luego prepara la búsqueda. La cola y el índice ya se turnan solos (un `Mutex` cada uno), y `stopSelfResult(startId)` para el servicio solo con el último aviso.
- **Prueba** (`ProcessingServiceTest`): con la preparación parada, el segundo PDF se procesa sin esperarla. Con el código anterior falla siempre.
**Descartado:** volver a mirar la cola al terminar la preparación: el PDF esperaría a que acabe, y quedaría el mismo hueco, más corto, al final.

## 2026-12-22 — 0.21.3: borrar un PDF mientras se procesa (D0213-5)

- **D0213-5 · Un documento que se está borrando no se procesa.** Había dos huecos reales en `ProcessingQueue` (issue #163), y los dos dejaban trozos en el índice de búsqueda y temas de un PDF ya borrado:
  1. `runAll` apuntaba qué documento procesa después de empezar: un borrado en ese instante no paraba nada.
  2. Tras pararlo, su fila seguía en la cola: `runAll` podía cogerlo otra vez mientras se borraba.
- **Arreglo:** `whileDeleting` marca el documento durante todo el borrado; la cola lo para, no lo coge y no lo cuenta como trabajo pendiente. `index` y `syncTopics` no escriben nada de un documento que ya no existe.
- **Si la app se cierra a medias:** la fila de la cola se borra junto con el documento, no antes. Un borrado cortado lo deja en la cola y se procesa desde el principio, porque su texto puede haberse borrado ya.
- **Pruebas** (`ProcessingQueueTest`): una por hueco, que para cada lado en el paso exacto, sin esperas de tiempo; con el código anterior fallan siempre. `deleteWhileProcessingCancelsCleanly`, 200 veces sin fallos y otras 200 con el procesador ocupado. ⚠️ Esas repeticiones solas no prueban el arreglo: con el código anterior tampoco falló en 600 en el Mac, solo a veces en el CI.
**Descartado:** borrar la fila de la cola antes de parar el trabajo (si la app se cierra ahí, el documento se queda en «processing» para siempre).

## 2026-12-22 — 0.21.3: el cuadro blanco de la barra (D0213-3)

- **D0213-3 · Solo un toque selecciona, y sin cuadro:** los iconos de la barra ya no dibujan la indicación por defecto (`indication = null`), ni al tocar, ni al mantener pulsado, ni al arrastrar. Un dedo que se desliza más del margen de toque del sistema, hacia cualquier lado, deja de ser un toque aunque no salga del icono; antes, un arrastre corto hacia abajo o de lado abría la pantalla. La burbuja, el pop y la animación de los iconos no cambian.
- **Pruebas** (`HalfMoonTest`): un toque selecciona una vez; deslizar desde cada uno de los cinco no selecciona; y la imagen no cambia ni un píxel con el dedo puesto. Las dos últimas fallaban con el código anterior.

## 2026-12-22 — 0.21.3: nombres cortos bajo los iconos (D0213-4)

- **D0213-4 · Bajo el icono,** en la barra y en la media luna: *MStudy* (Music Study), *LLab* (Listening Lab), *GLab* (Grammar Lab) y *Mistakes* (My Mistakes). El título de cada pantalla y lo que dice TalkBack siguen completos.

## 2026-12-22 — 0.21.3: respuestas del dueño a la barra y los botones (D0213-1…2)

- **D0213-1 · Un idioma también para Skip y Add** (corrige la tabla de `design/botones.md`; en `ButtonTableTest` la única excepción es *Show answer* de la sesión, D022-23):
  - *Skip*: 건너뛰기, 1B, en Library y en Speak It.
  - *Add*: 추가, 8B redonda, en Library y en Notes. *Add all*: 모두 추가, igual.
  - *Try again* de la parte hablada del Quiz: de enlace a botón 1B, 다시 시도.
- **D0213-2 · Aceptado como está:** el velo de la cabecera (#177); la CPU al cambiar de pestaña (P90 2,4 → 4,1 ms) y al arrastrar un icono (8,5–8,6 ms); el contraste mientras se pulsa de Go, Danger y Fix; Fix sobre foto al 94 % al pulsar; y la media luna sin sombra.

## 2026-12-22 — Botones nuevos, PR B: Library y la sesión de tarjetas (D022-22…23)

Ficha: `design/botones.md`, secciones 4 y 5.

- **D022-22 · Library:** un bote junto a *All vocabulary* abre el modo borrar (una ✕ roja por archivo) y una flecha abre los detalles; fuera los botones Details y Delete. El diálogo y el borrado son los de antes. En modo borrar, la fila de abajo de cada archivo desaparece, como en el boceto.
- **D022-23 · Un idioma por tarjeta:** *Show answer* y los cuatro de valorar salen en inglés o en coreano. El sorteo sale de la tarjeta y del repaso que le toca (`koreanFor`), sin guardar nada: es el mismo por los dos lados, al girar, al volver a la sesión y al recrear la app, y se sortea otra vez al valorarla. TalkBack dice siempre el inglés.
- **El tiempo va junto** (10min, 3d) solo al mostrarlo; `label()` no cambia.
- **Ronda en StudyQA** (modo avión): la flecha abre y cierra los detalles; el modo borrar se deja con el bote, con Atrás y al irse de Library; dos PDF inventados borrados, uno conservando su tarjeta y otro con ella (contado en la base de datos); 10 tarjetas, 3 en coreano y 7 en inglés, con el mismo idioma por los dos lados; buffer `crash` vacío. ✅
**Descartado:** sortear al azar y guardarlo (otro estado que conservar para el mismo resultado).

## 2026-12-22 — Botones nuevos, PR A: tres estilos y un idioma por botón (D022-18…21)

Ficha: `design/botones.md`. **Sustituye** D0212-10 (píldora con degradado), D0212-11 (idiomas), D0212-12 (Enviar en un círculo) y D0212-13 (píldoras planas) en lo que choque.

- **D022-18 · Tres estilos:** `ButtonLook` = `Soft` (1B), `Jelly` (8B) y `JellyRound`. Es un parámetro obligatorio de `StickerButton`: un botón nuevo no compila sin elegirlo. Fuera `flat`, `shape`, `iconSize` y el tamaño `Mini`. Los altos totales son los de antes.
- **D022-19 · Un estilo y un idioma por título:** `ButtonTableTest` lee todas las llamadas del código y las compara con la tabla de la ficha. TalkBack dice siempre el inglés; el coreano de debajo ya no se lee.
- **D022-20 · Solo icono** (`IconAction`, 48 dp): − y +, altavoces (32 y 22 dp), Details del historial del Quiz y Enviar, con su vuelo de 760 ms. En Games el altavoz sigue siendo un botón 1B.
- **D022-21 · Sobre las dos fotos,** la cara desenfoca lo que tiene detrás (8 dp). La foto se graba una vez en una capa y cada botón dibuja su trozo.
- **Contraste:** en reposo, todo ≥ 4,5:1 en claro y oscuro, y ≥ 4,98:1 sobre las fotos. ⚠️ Mientras se pulsa se quedan cortos, con los colores de la ficha: Go (4,16) y Danger (3,97) en claro, y Fix (4,12) en oscuro.
- **La tabla choca con su regla en dos títulos** (resuelto en D0213-1); se siguió cada fila: *Skip* es coreano en Library e inglés en Speak It, y *Add* es inglés (1B) en Library y coreano (8B redonda) en Notes.
- **Macrobenchmark** (OPPO, modo avión, respaldo de QA) contra la rama anterior: CPU P90, dos rondas de cada una con el teléfono frío (antes → ahora):
  - Dashboard 7,6 / 7,4 → 8,0 / 7,7 ms (+5 %); Library 3,4 / 2,3 → 2,9 / 2,5 (−5 %); 10 tarjetas 7,6 / 7,3 → 7,8 / 7,0 (−1 %). ✅
  - GPU P90 5 ms antes y ahora en Dashboard y en Library. Fotogramas tarde: 0 en 1.228 (antes, 2 en 1.243). ✅
- **Ronda en StudyQA** (modo avión): las pantallas principales de la tabla se abren y sus botones responden; pulsación rápida (40 ms) y lenta (700 ms) lanzan la acción una vez; − y + de Retention, el altavoz de Dictation y Enviar en Teacher, con su pregunta en pantalla; buffer `crash` vacío. ✅
  - ⚠️ Sin probar: una ronda de juego con sonido (el volumen del teléfono estaba a 0 y Listen & Guess no deja jugar así) y Details del historial del Quiz (el respaldo de prueba no tiene ninguno).
**Descartado:** un componente por estilo (tres copias de los tamaños, colores y TalkBack).

## 2026-12-22 — Barra nueva, PR C: intercambiar iconos (D022-15…17)

Ficha: `design/barra-media-luna.md`.

- **D022-15 · Mantener pulsado (330 ms) levanta un icono:** los demás tiemblan; al soltarlo sobre otro, se cambian el sitio entre cualquiera de las tres capas, y en cualquier otra parte vuelve al suyo. Un toque, o un arrastre corto dentro del mismo icono, sigue abriendo la pantalla.
- **D022-16 · El orden se guarda** en `UserPrefs.barOrder` con los ids estables. Al leerlo se repara: quita lo desconocido o repetido y añade lo que falte. El primer fotograma espera a leerlo, para que la barra no salte.
- **D022-17 · La barra cerrada toma los cinco primeros,** con su marca y su burbuja en el sitio nuevo.
- **Sin vibración:** en StudyQA, el historial de `vibrator_manager` no tiene ninguna de la app.
- **Macrobenchmark** (OPPO, modo avión, teléfono frío): arrastrar un icono de la capa 3 a la 1 y volver, 6 veces, CPU P90 **8,5–8,6 ms**. ⚠️ Se pasa por 0,3 del límite de 8,3. Era 9,4–9,6 antes de dejar de rehacer el contorno y los iconos en cada fotograma. El P90 llega justo a su tiempo (sobran entre −0,1 y 0,1 ms).
  - Arranque en frío, medianas: 154,7 y 150,3 ms contra 164,8 y 157,2 de la rama anterior. No empeora. ✅
- **Ronda en StudyQA** (modo avión): tres intercambios entre las tres capas; el orden sigue tras cerrar la app del todo; buffer `crash` vacío. ✅
**Descartado:** guardar posiciones en vez de ids (un destino nuevo las movería todas).

## 2026-12-22 — Barra nueva, PR B: la media luna (D022-11…14)

Ficha: `design/barra-media-luna.md`. **Sustituye** D022-6 (las filas provisionales de More).

- **D022-11 · La media luna:** al deslizar la barra hacia arriba se abre con los 14 iconos en tres capas. Está encima del `Scaffold`, solo existe mientras se ve, y mientras tanto la barra normal no se dibuja (cerrada, las dos coinciden al píxel). La física es la del boceto; todo se lee al dibujar, sin recomponer, y el bucle se para cuando está quieta.
- **D022-12 · Un catálogo, `BarDestination`:** los 14 con su id estable, título, nombre para TalkBack, icono y destino. Games no tiene destino propio: abre encima del actual, sin barra.
- **D022-13 · More se queda con Quiz Guide, Dark mode y Settings.** `BetaScreen` se conserva sin entrada.
- **D022-14 · TalkBack:** los iconos de la barra tienen la acción «Show all screens»; abierta, solo existe la media luna, con «Close» encima de ella y como acción de cada icono. (Debajo de las capas, Android lo daba por tapado y no lo leía.)
- **Sin sombra** alrededor de la media luna: el boceto la tiene, pero la ficha no la mide y pide no usar desenfoques. ⚠️
- **Macrobenchmark** (OPPO, modo avión, respaldo de QA): abrir y cerrar 20 veces, CPU P90 6,2 ms (límite 8,3), P99 7,8. Cambiar de pestaña contra la rama de la cabecera, ⚠️ se pasa del +10 %: CPU P90 de 2,4 ms de mediana en la cabecera y 4,1 en la media luna. No es un aumento parejo: cada ronda cae en uno de dos escalones, 2,3–3,1 o 5,6–7,9 ms, y el lento sale en las dos ramas (2 de 9 rondas de la cabecera, 5 de 10 de esta). La mitad de los fotogramas cuesta lo mismo (P50 1,4 ms) y en todas el P90 llega a tiempo (sobran 2,8 ms o más). Sin causa probada: pasa también con la app compilada entera y con el teléfono frío.
- **Los recorridos** de Games, Reader y Music del macrobenchmark entran ahora por la media luna.
- **Ronda en StudyQA** (modo avión): se cierra deslizando, tocando fuera (sin tocar la pantalla de debajo), con Atrás y con «Close»; los 14 iconos abren su pantalla y la cierran; deslizar desde la barra no choca con los botones del sistema; buffer `crash` vacío. ✅
**Descartado:** abrirla dentro del `Scaffold` (movería la pantalla de debajo).

## 2026-12-22 — La cabecera con el contenido borroso detrás (D022-7…10)

Ficha: `design/cabecera-borrosa.md`.

- **D022-7 · Un solo componente:** `JsTopBarScreen` pone la cabecera, lo fijo bajo ella y el contenido, que pasa por detrás más borroso y tenue cuanto más arriba. En reposo empieza justo debajo de la cabecera, como antes. En Android 12 no hay desenfoque progresivo: solo se ve el velo.
- **D022-8 · El título no se encoge:** se queda a 28 sp al bajar; el subtítulo se sigue plegando. Solo es pequeño en Teacher con el teclado abierto.
- **D022-9 · Compose BOM 2026.11.01**, que trae el desenfoque progresivo. Mueve 1 dp el nombre largo de un mazo al editarlo (aceptado por el dueño).
- **D022-10 · Solo se desenfoca la franja de la cabecera**, no la pantalla: la GPU pasa de 3 a 5 ms por fotograma (P90) en vez de a 7.
- **Los gestos del macrobenchmark empiezan más abajo:** la lista llega ahora hasta detrás de la cabecera, y un gesto que empieza ahí no mueve nada. Las primeras medidas (Library +18 %) comparaban recorridos distintos y no valen.
- **Macrobenchmark contra `main`** (OPPO, modo avión, respaldo de QA; 6 rondas de cada una, alternas). CPU P90, media y mediana:
  - Library 2,25 → 2,62 ms (+16 %); mediana 2,20 → 2,40 (+9 %). Pasa del +10 % de media; el dueño aceptó un +18 %.
  - Dashboard 6,53 → 7,22 ms (+11 %); mediana 6,70 → 7,30 (+9 %). En el límite. ⚠️
  - **Fotogramas tarde en Dashboard:** entre el 5 y el 10 % (en `main`, entre el 1 y el 5 %). Vienen del desenfoque, no de Compose: con solo la BOM (3 rondas) sale como `main`, también en la GPU.
- **Ronda en StudyQA** (modo avión, claro y oscuro): todas las pantallas de la ficha, título en inglés siempre legible, Teacher con y sin teclado, buffer `crash` vacío. ✅
  - ⚠️ El coreano del título compite con el texto de detrás cuando una línea cae a su altura (Reader, Quiz Guide). Son los valores de la ficha.
  - No se desplazan porque caben enteras con estos datos: Flashcards, Quiz, Calendar, Settings, Beta, los Labs, My Mistakes, Music y Notes. Sin probar en el teléfono: una canción abierta, Song Words, Check the Lyrics y Where It Goes (no hay canciones ni notas en StudyQA).
**Descartado:** desenfocar toda la pantalla (2 ms más de GPU por fotograma).

## 2026-12-21 — Barra nueva, PR A: 13 destinos con barra y sin flecha (D022-1…6)

Ficha: `design/barra-media-luna.md` (aquí solo la sección 2: dónde se ve la barra, entrar y salir, y la burbuja). **Sustituye** lo que choque de **D0212-7** (Grammar como sección de More, con flecha) y de **D11-5** (las funciones de BETA encima de la pestaña, sin barra).

- **D022-1 · 13 destinos:** `TopLevel` pasa de 5 a 13 (los 5 de siempre, Grammar, Calendar, Listening Lab, Grammar Lab, My Mistakes, Reader, Music Study y Notes), cada uno con su pila. La barra enseña los 5 de siempre. `MoreDestination` se queda en Settings y Quiz Guide. Games, la sesión, la pregunta del Quiz, Results, All vocabulary y las pantallas interiores no cambian. Atrás del teléfono en un destino lleva a Dashboard.
- **D022-2 · Sin flecha con barra.** Excepción: Reader con un documento abierto; su flecha, Atrás del teléfono y su icono vuelven a la lista. Grammar Lab, Listening Lab y Reader abiertas desde My Mistakes o Notes conservan la flecha y van sin barra.
- **D022-3 · Burbuja:** marca el destino abierto si es uno de los 5. Si no lo es, o con Settings o Quiz Guide abiertas, la barra queda lisa: burbuja y muesca encogen en su sitio y vuelven a crecer donde toque.
- **D022-4 · Seguir donde estabas:** al volver, cada destino está como se dejó. Como sus pantallas ya no se cierran al salir:
  - Listening Lab para el audio y cierra el micrófono al salir, y tampoco suena una frase que aún se estaba cargando. Reader también calla.
  - Su *Done* (Hands-free) y el del resumen de Grammar Lab vuelven al principio.
  - Reader, Notes, My Mistakes y Music releen los datos al volver (Library o un respaldo pueden haberlos cambiado); Listening Lab y Grammar Lab, solo si no tenían nada que practicar; Calendar vuelve a mirar qué día es.
  - El aviso de canciones importadas no reaparece al volver.
- **D022-5 · Nada tapado:** los controles fijos de Listening Lab y Grammar Lab dejan los 20 dp de `BarBubbleRise` (sin teclado), el snackbar de Notes también, y las listas acaban con 24 dp.
- **D022-6 · More (provisional, hasta la PR B):** las mismas filas. Calendar y Grammar van a su destino, Games abre encima y Beta abre su menú, que lleva a los destinos y se quita al elegir uno.
- **Estado guardado de otra versión:** si nombra una sección o pantalla que ya no existe, se empieza de cero en vez de fallar.
- Fuera `PlaceholderScreen`: con un `when` completo por destino ya no se usaba.
- **Macrobenchmark contra `main`** (`5921fd7`; OPPO, modo avión, respaldo de QA importado; rondas alternas A, B, B, A): arranque en frío, medianas 164,2 / 152,8 → 154,1 / 151,9 ms (media −3,5 %); cambiar de pestaña, P90 3,0 / 3,1 → 3,0 / 3,1 ms (igual). Dentro del +10 %.
- **Ronda en StudyQA** (modo avión, respaldo de QA):
  - Los 13 destinos: con barra, sin flecha y con la barra lisa fuera de los 5. ✅
  - Reader: el documento sigue abierto al volver de otro destino, y su flecha lleva a la lista. ✅
  - Listening Lab: Hands-free se pausa al salir, no suena nada en Library, y al volver espera en *Resume*; *Done* vuelve a *Start*. Con el teclado del teléfono, *Check* sube encima y la barra queda detrás. ✅
  - Settings y Quiz Guide se quitan con un icono; Games, una sesión y un quiz, como antes. ✅
  - Buffer `crash` vacío. ✅
  - Sin probar en el teléfono: el micrófono (pide un permiso del sistema) y volver a tocar el icono de Reader (aún no está en la barra); los cubren las pruebas unitarias. ⚠️
- ⚠️ **Hoja More:** en el OPPO se abre a media altura y la fila Settings queda bajo los botones del sistema hasta que se sube la hoja. Tiene las mismas filas que en `main`; al quitar cuatro en la PR B debería caber.
**Descartado:** guardar el documento abierto del Reader en la pila (sería una pantalla interior, y la ficha lo quiere con barra).

## 2026-12-21 — Entrega 0.21.2

- **Versión** 0.21.2 (`versionCode` 23), rama `release/0.21.2` desde `main` con A (#170, D0212-1/2) y A2, B (#172, D0212-3…5, 7…9), C (#173, D0212-6) y D (#174, D0212-10…13). (#171 sacó de git las carpetas de Rive subidas por error.)
- **APK release compilado en el Mac con el modelo en `models/`:** lleva `embeddinggemma-2-text-270m.litertlm` (sha256 `2d079ee2…86fb`, igual que `tools/models/models.sha256`, guardado sin comprimir), los 10 archivos del modelo de Kiwi y `dictionary.db`, los tres con el mismo sha256 que su origen. El modelo no está en git.
- **Manifiesto unido (release):** sin cambios frente a 0.21.1 (ningún manifiesto ni build de Gradle cambió): los mismos permisos, sin `INTERNET`, solo `MainActivity` exportada. Skills de permisos e Intents: sin hallazgos.
- **Macrobenchmark contra 0.21.1** (OPPO, modo avión, respaldo de QA importado; 4 rondas alternas, medias de 4):
  - Arranque en frío (mediana por ronda) 161,5 → 157,0 ms (−2,8 %).
  - Cambiar de pestaña (P90) 3,15 → 3,43 ms (+8,7 %); una ronda de 0.21.2 salió en 4,6 ms y las otras tres en 2,9–3,2 ms, como 0.21.1.
  - Los dos dentro del +10 %.
- **Ronda en StudyQA** (modo avión, respaldo de QA):
  - Las cabeceras de las 5 pestañas, sin subtítulo (solo título y coreano). ✅
  - Los KPIs con los títulos nuevos (Study streak, Study time, Words learned this week, Quiz accuracy this week). El número a 20 sp, en las capturas. ✅
  - La barra de 5 destinos con la burbuja en el elegido; Games y Grammar en More. ✅
  - Reader con el nombre del documento en la cabecera; las 6 pantallas BETA con su subtítulo. Music Reader, solo en las capturas: el respaldo de QA no tiene canciones. ✅ / ⚠️
  - Los botones nuevos (연습하기, 파일 선택, 퀴즈 만들기, 자세히 / 삭제, SEND como icono) y Progress con su píldora (Month, Day). ✅
  - Respaldo con Music Study (2 canciones inventadas): exportar → importar, 22 tablas, mismas cifras y sha256. ✅
  - El buffer `crash`, vacío. ✅
- **Instalada en el teléfono del dueño** (tras su respaldo y su OK) con `adb install -r`, sin desinstalar: `versionName` 0.21.2, `versionCode` 23, `firstInstallTime` 2026-12-04 14:08:59 (el de siempre), buffer `crash` vacío. StudyQA desinstalada.

## 2026-12-21 — 0.21.2, PR D: botones nuevos, etiquetas y Progress (D0212-10…13)

- **D0212-10:** todos los `StickerButton` azules (`Action`) y verdes (`Go`) pasan a una **píldora suave** (`CircleShape`), sin canto y con el mismo alto total (Default 48, Large 56, Small 39, Mini 35 dp): degradado vertical leve (arriba, el color con un 10 % de blanco), borde de 1 dp blanco al 20 %, `innerShadow` blanco al 25 % arriba y `dropShadow` del color del botón (14 dp, 4 dp abajo, 35 %; en oscuro 12 dp, 3 dp, 45 %). Pulsado: el color pulsado de siempre, sombra 6 dp / 1 dp y escala 0,98, en 90 ms, sin ripple. Deshabilitado: píldora plana con `disabled-fill`. Fix, Danger y Gray no cambian. Las API de sombra son las de Compose UI 1.12 (BOM 2026.09.00).
- **D0212-11:** `koreanOnly` muestra solo el coreano en el sitio del texto (TalkBack dice el inglés). Solo 연습하기: *Practice this* (Dashboard y los dos de Mistakes). Solo 파일 선택 / 올리는 중…: *Choose files*. Solo 퀴즈 만들기: *Generate quiz*. Solo inglés: *Ask what to do* y *Practice saved questions*.
- **D0212-12:** SEND de Teacher: botón redondo de 48 dp, verde con el acabado nuevo, icono Lucide `send-horizontal` (ISC) blanco de 22 dp; TalkBack «Send». Deshabilitado como antes (`canSend` / `busy`).
- **Medición (macrobenchmark, con el respaldo del dueño, en el OPPO), D frente a `main`:** desplazar el Dashboard, P50 3,4 / 3,3 ms y P90 4,8 / 5,1 ms; Library, P50 1,8 / 1,7 ms y P90 2,7 / 3,2 ms. Las sombras no empeoran más de un 10 %.
- **D0212-13:** `flat`: píldora plana sin canto ni sombra. Details y Delete de la tarjeta de Library, Details del historial del Quiz y Delete de los diálogos de borrar (documentos, canciones y notas) muestran solo 자세히 / 삭제 con sus colores de siempre (TalkBack: Details / Delete). Progress usa `SlidingPills` (componente nuevo; `SelectedGroup` no cambia en los otros 7 sitios): 일 · 주 · 월 · 년, y el azul del elegido es una sola píldora que se desliza en 300 ms (`EaseInOut`; salta con *Quitar animaciones*). El texto es blanco en las dos, así que su fundido no se nota.

## 2026-12-21 — 0.21.2, PR C: Music Study entra en el respaldo (D0212-6)

- **D0212-6 (decisión del dueño, sustituye D12-3):** las 4 tablas de Music Study (`songs`, `song_lines`, `song_analyses`, `song_words`) van en el respaldo, en una **sección aparte y opcional** del zip: `phone/music/<tabla>.jsonl` y su apartado `phone_music` en `manifest.json` (filas, sha256 y columnas por tabla). **El formato sigue siendo v1** y las 18 tablas no cambian (mismos bytes y sha256). Fechas en milisegundos, como en el teléfono. Ids conservados, todo en la misma transacción que el resto (si algo falla, no cambia nada).
- **Compatibilidad (opción 1, la elige el dueño):** el importador de 0.21.1 rechaza los archivos del zip que no conoce («The backup is damaged or incomplete», sin cambiar nada), así que **un respaldo nuevo solo se abre en 0.21.2 o posterior**. Los respaldos viejos, sin la sección, se importan y, como *Replace everything*, **dejan Music vacío**.
- Si la sección está y le falta una tabla, sobra una o un sha256 no cuadra: error claro y nada cambiado.
- **Otras tablas solo del teléfono (sin cambiar):** con contenido del dueño que no se recalcula, `grammar_drill_attempts` (lo que escribió en Grammar Lab) y `listening_attempts` (si acertó en Listening Lab); son historial de práctica de BETA (D8-3). Notes BETA no tiene tabla propia: escribe en `grammar_points`, `vocabulary` y `examples`, que ya viajan. Fuera, porque se recalculan o son estadísticas: `fsrs_state`, `word_state`, `question_words`, los vectores (`meaning.db`), `notes_fts`, `processing_jobs` y las tablas de Games.

## 2026-12-21 — 0.21.2, PR B: la barra de navegación con burbuja (D0212-3, D0212-4, D0212-5, D0212-7)

- **D0212-7 (ajustes del dueño en StudyQA, B2), sustituye lo que choque más abajo:**
  - **5 destinos** a partes iguales del ancho, sin desplazamiento lateral: Dash, Library, Flash, Quiz, Teacher. **Games y Grammar vuelven a More** (provisional, encima de Beta, con icono y coreano). Grammar es una sección de More (`MoreDestination.Grammar`) que se abre encima de la pestaña actual, con flecha atrás, como Calendar; Games, como siempre, encima. La pestaña seleccionada no cambia. Un estado guardado con la antigua pestaña Grammar empieza de cero en vez de fallar.
  - **Barra de 56 dp** (+ inset); iconos de **24 dp** (26 dp en la burbuja; la burbuja sigue en 44 dp, no hizo falta subirla); título igual (11 sp) y a **2 dp del icono**; aire de la muesca **9 dp**.
  - ⚠️ **Título del seleccionado:** el prompt pide 2 dp bajo la burbuja, pero con 9 dp de muesca eso lo deja **dentro del hueco** (blanco sobre el fondo blanco en claro: no se lee). Va a 2 dp bajo el borde de la muesca, que con estas medidas es casi su sitio normal (+1 dp). Pendiente de que el dueño decida.
  - **D0212-8:** la barra pasa de 56 a **68 dp** (+ inset). Los 12 dp de más van **debajo** del icono y el título, para separarlos de los botones del sistema; icono, título, burbuja, muesca y movimiento no cambian (van referidos al borde superior de la barra). En pantalla, el bloque sube 12 dp, no 6: para que subiera solo 6, la mitad del espacio tendría que ir arriba. El hueco de Teacher no cambia (la burbuja sobresale lo mismo, 20 dp).
  - **D0212-9:** el dueño quiere el mismo aire arriba y abajo: **14 dp** entre el borde de arriba de la barra y el icono, y 14 dp entre el título y los botones del sistema (antes 8 arriba y unos 19 abajo). La barra sigue en unos 68 dp; con letra al 130 % crece y conserva los 14 + 14. La burbuja y la muesca no cambian; el icono seleccionado sube 6 dp más para llegar al centro de la burbuja.
  - **Teacher:** el campo y SEND dejan abajo los 20 dp que sobresale la burbuja (`BarBubbleRise`), solo sin teclado (con teclado la barra queda detrás). Las demás pantallas con barra no tienen controles fijos abajo; solo los snackbars temporales (Library, Flashcards, Quiz, Settings) aparecen ahí.

- **D0212-3 · Tamaños:** `BottomBarH` 80 → **64 dp** (+ inset); iconos 24 → **20 dp** (22 dp en la burbuja); `NavLabel` 12 → **11 sp** (700), una línea con «…». «Flashcards» → **«Flash»** en la barra; TalkBack sigue diciendo «Flashcards». Lo demás igual (7 destinos de 76 dp que se desplazan, Games encima y nunca activo, fondo `action`, blanco).
- **D0212-4 · Burbuja y muesca:** burbuja de 44 dp `navActive` que sube 20 dp sobre el borde; la muesca es la forma de la barra (`notchedBar`, un `Path`: semicírculo de radio 22 + 6 dp y esquinas de 8 dp), no un círculo encima, así que no tapa la pantalla por encima de la barra. Se dibuja en la caja de la barra con la x del destino menos el desplazamiento de la fila (`bubbleCenterX`), así que sigue a su destino al desplazar. El alto de la barra no cambia: los 20 dp se dibujan sobre el contenido. Los iconos que suben caben en los 15 dp que `horizontalScroll` deja dibujar fuera de la fila.
- **D0212-5 · Movimiento:** todo con `Motion.EaseInOut`, 400 ms; la burbuja es una posición que se anima (nunca desaparece); el icono nuevo sube −21 dp y ×1.1 y al llegar hace el pop (0.5 → 1.15 → 1, −20° → 6° → 0°, 460 ms) y su animación Lucide; títulos ±3 dp. Games solo hace el pop. Al abrir, todo en su sitio sin animación; con *Quitar animaciones* todo salta (capturas `bottombar_reduce_*` frente a `bottombar_sliding_*`). Sin vibración; TalkBack, pestañas con `selected`.
**Descartado:** Rive (son formas y desplazamientos de Compose) y un círculo del color del fondo encima de la barra para fingir la muesca (taparía el contenido).
- **Arreglo de la PR A (D0212-1), encontrado en la QA:** sin subtítulo, `JsTopBar` dejaba el límite de plegado por defecto (−∞) y `exitUntilCollapsed` se comía todo el desplazamiento hacia arriba: **Library y Dashboard no se movían**. Ahora, sin subtítulo, el límite es 0 (`TopBarScrollTest`: falla sin el arreglo, pasa con él). Afectaba a todas las pantallas sin subtítulo (también las que ya no lo tenían antes de la #170).
- **Macrobenchmark `tabsFrames`** (20 cambios de pestaña, OPPO en modo avión, app benchmark con el respaldo del dueño, A = main con la #170 y B = esta rama, alternadas A, B, A, B): P90 de CPU por fotograma **2,9 / 3,1 → 2,8 / 2,9 ms** ✅ (no empeora; muy lejos de 16,7 ms); P50 1,7 / 1,7 → 1,5 / 1,6 ms. B dibuja más fotogramas (~1 845 frente a ~1 440) porque ahora hay animación.
- **QA en StudyQA** (modo avión): las 7 pestañas quedan seleccionadas al tocarlas, Grammar con la fila desplazada; Games abre encima y al volver la pestaña de antes sigue activa. Al desplazar Library y Dashboard hasta el final, la burbuja no tapa nada; Flashcards cabe entero. Buffer `crash` vacío.
- ⚠️ **Teacher:** la burbuja tapa ~4 dp de la esquina inferior del botón SEND (fijo encima de la barra). El prompt pide no añadir padding a las pantallas; queda para que el dueño decida.

## 2026-12-20 — 0.21.2, PR A: cabeceras sin subtítulo y KPIs (D0212-1, D0212-2)

- **D0212-1:** `JsTopBar` ya no tiene subtítulo (`subtitle`/`subtitleKo` fuera, también en sus 25 llamadas). El título y su coreano se quedan; `page-title` baja de 32 a **28 sp** (800, 1.3). La barra queda en la fila de 64 dp y se pliega como las que ya no tenían subtítulo: cuando el contenido pasa por debajo. Teacher con teclado sigue forzando el plegado.
  - **Corrección (A2): excepciones.** Las pantallas BETA conservan su subtítulo tal como estaba: el menú Beta, Listening Lab, Grammar Lab, My Mistakes, Reader (el nombre del documento), Music Study y sus pantallas (Music Reader: el artista) y Notes y sus pantallas (que ya no tenían). El dueño solo quería quitarlo del resto. `JsTopBar` vuelve a tener `subtitle`/`subtitleKo`, opcionales y al final, y su bloque plegable de antes; el título sigue a 28 sp en todas.
  - La app QA (`-Pjuststudy.qa`) se llama **StudyQA** en el teléfono (`app/src/qa/res/values/strings.xml`), para no confundirla con la oficial. No toca la release ni la debug.
- **D0212-2:** títulos del Dashboard «Words learned/wk» y «Quiz accuracy/wk» (TalkBack dice la frase completa con el parámetro `spoken` de `StatTile`). El número de `StatTile` (antes `titleLarge`, 22 sp) y de `StatStrip` con `tiled` (antes `headlineSmall`, 24 sp) pasa a **20 sp, 800**, cambiado en esos componentes, no en los tokens. Nada más cambia en los KPIs.
  - Resultado (capturas): los 4 KPIs del Dashboard tienen el mismo ancho, pero **no el mismo alto**: la fila de abajo es más alta por la línea de tendencia; al 130 % los títulos cortos se parten en 2 líneas y la diferencia crece. No se añadió código para igualarlos.
**Descartado:** cambiar `titleLarge`/`headlineSmall` globales (se usan en otros sitios).

## 2026-12-20 — Entrega 0.21.1

- **Versión** 0.21.1 (`versionCode` 22), rama `release/0.21.1` desde `main` con A (#165, D0211-1), B (#167, D0211-3 y la herramienta QA) y B, segundo intento (#168, D0211-2: Word Sort se queda con las listas fijas).
- **APK release compilado en el Mac con el modelo en `models/`:** lleva `embeddinggemma-2-text-270m.litertlm` (sha256 `2d079ee2…86fb`, igual que `tools/models/models.sha256`, guardado sin comprimir), los 10 archivos del modelo de Kiwi y `dictionary.db`, los tres con el mismo sha256 que su origen. El modelo no está en git.
- **Manifiesto unido (release):** los mismos permisos y componentes que 0.21.0, sin `INTERNET`. El receptor nuevo de `ACTION_SCREEN_OFF` (D0211-3) es dinámico y `RECEIVER_NOT_EXPORTED`; no añade nada al manifiesto. Skills de permisos e Intents: sin hallazgos.
- **Macrobenchmark contra 0.21.0** (OPPO, modo avión, respaldo de QA importado + las 300 tarjetas inventadas; 4 rondas alternas, medias de 2; P90 de fotogramas):
  - Arranque en frío 152,7 → 162,8 ms (+6,6 %).
  - Flashcards: pantalla de decks 6,10 → 6,40 ms (+4,9 %); sesión de 20 tarjetas 6,90 → 6,95 ms (+0,7 %).
  - Games 4,75 → 4,80 ms (+1,1 %). Word Sort no cambió y no tiene flujo propio en el benchmark.
  - Todas dentro del +10 %. 0 crashes.
- **Ronda en la app QA** (modo avión, respaldo de QA; desinstalada al acabar):
  - Conjugation Runner con la pantalla apagada 5 min a mitad de ronda: vuelve en la misma forma (5/5), con ella abierta. ✅
  - Speak It con la pantalla apagada 5 min a mitad: el mismo ítem y el micrófono listo; no pide permisos. ✅
  - `:nlp` con la pantalla apagada 5 min: termina 0,6 s después de apagarla y **0 arranques**. ✅ (En una primera prueba la pantalla se encendió sola a los 4 min 44 s y `:nlp` arrancó 10 s después, con la app al frente: es el indexado al abrir, como debe. Se repitió con 5 min completos.)
  - El buffer `crash` está vacío. ✅

## 2026-12-20 — 0.21.1, PR B (segundo intento): Word Sort por significado descartado; sigue con las listas fijas (D0211-2)

- **Decisión:** Word Sort sigue con las 15 listas fijas, como hoy. No hay tabla `word_categories` ni cambios en `WordSortRounds`.
- **Por qué (segundo intento, sin trampa):** reglas de etiquetado en git antes del conjunto (`d819a1d`) y un conjunto nuevo de 250 palabras inventadas en git antes de medir (`52e8e70`). Umbral y margen elegidos con una mitad y medidos con la otra, en el OPPO. La mejor variante, la palabra de la lista más parecida (umbral 0,80, margen 0,040), da **95,5 % de precisión, 1 palabra de «ninguna» metida y 46 % encontradas** (objetivos: ≥ 97 %, 0 y ≥ 50 %). La media de la categoría: 91,7 %, 1 y 12 %. Detalle: `docs/poc/15-word-sort.md`.
- **Descartado:** bajar el umbral, cambiar etiquetas después de medir y un tercer intento sin una idea nueva (las similitudes de palabras cortas están demasiado juntas, de 0,77 a 0,88).

## 2026-12-20 — 0.21.1, PR B: `:nlp` con la app oculta, herramienta QA y Word Sort por significado (D0211-3, D0211-2)

- **D0211-3 · `:nlp` no vuelve a arrancar con la app oculta.** Causa (medida en el OPPO, app QA recién importada, pantalla apagada 10 min): `NlpService` es un servicio *bound*, no *started* (START_STICKY no interviene). Al abrir la app, a los 10 s empieza el indexado de vectores en segundo plano (`MeaningIndex.syncInBackground`). Con la app oculta, `:nlp` se libera, pero el siguiente lote del indexado lo volvía a enlazar (`NlpClient.waiting` → `bindService`): **1 arranque con la pantalla apagada**, 3 s después de liberarse. Además, la liberación «a 1 min» tardó 8 min: `Handler.postDelayed` no cuenta mientras el teléfono duerme.
  - **Arreglo 1:** el indexado de fondo se para en cuanto la app se oculta (no en un cambio de configuración) y sigue al volver a abrirla; lo ya calculado se queda. El de procesar un PDF (servicio en primer plano) sigue.
  - **Arreglo 2:** con la pantalla apagada y la app oculta, `:nlp` se libera en el acto (receptor de `ACTION_SCREEN_OFF`, no exportado, sin permisos; o al ocultarse la app con la pantalla ya apagada). Si siguiera enlazado, Android lo relanzaría al matarlo mientras el teléfono duerme. Con la pantalla encendida se mantiene el minuto de gracia.
  - **Medido en el OPPO** (app QA, respaldo recién importado, pantalla apagada 10 min): antes **1 arranque** de `:nlp` con la pantalla apagada; con el arreglo 1, **0**, pero el proceso seguía vivo a los 10 min; con los dos, **0 arranques** y `:nlp` termina 1,4 s después de apagarse la pantalla. Buffer `crash` vacío.
- **Herramienta de la app QA en el repo** (`tools/qa/build_qa.sh`, `tools/qa/README.md`): el tipo de compilación `qa` está en `app/build.gradle.kts` y solo existe con `-Pjuststudy.qa` (las compilaciones normales y la CI no lo ven). El respaldo, el arnés y el selector de juego siguen fuera de git; el script quita el selector incluso si la compilación falla.
- **D0211-2 · Word Sort por significado: parado.** Con el conjunto inventado (250 palabras, en git antes de medir), umbral 0,79 y margen 0,020, elegidos con una mitad, dan en la otra **93,5 % de precisión** (objetivo ≥ 97 %) y **3 palabras de «ninguna»** metidas (objetivo 0). El umbral no se baja: Word Sort sigue con las listas fijas. Detalle y opciones en `docs/poc/15-word-sort.md`.

## 2026-12-19 — 0.21.1, PR A: Conjugation Runner y Speak It no pierden su estado (D0211-1)

- **D0211-1 · Estado guardado en los dos juegos que D0201-12 dejó fuera.** Si Android recreaba la pantalla a mitad de ronda (pantalla apagada, ColorOS cerrando la app, modo claro u oscuro), la ronda volvía a empezar.
  - **Conjugation Runner:** se guardan el ítem, la forma elegida o perdida, los aciertos, las formas falladas y el tiempo que queda (el desvanecido en el propio `Animatable`; el contador de «Remove animations» en milisegundos, con pasos de 100 ms). **El reloj se pausa** mientras la app no se ve (`ON_STOP`, por el ciclo de vida del `LocalLifecycleOwner`) y sigue con lo que quedaba; una pausa pierde como mucho un paso de 100 ms y nunca da tiempo de más.
  - **Speak It:** se guardan los intentos y si la ronda ya terminó. Lo oído no se guarda (D9-1): al volver, el ítem sale listo para tocar el micrófono, sin la última comparación. Al dejar la pantalla (`ON_STOP`) la grabación se para; el permiso del micrófono solo se pide al tocarlo (D11-6).
  - **En los dos:** la ronda va con `key(round.toString())` (D0201-1) y una ronda ya terminada no envía su resultado dos veces (además del guardián de `GamesScreen`, cada juego guarda que ya lo envió).
  - **Pruebas** (`SpeakAndRunnerTest`): recrear con `StateRestorationTester` tras parar la app (igual que la muerte del proceso: todo sale del estado guardado), el reloj parado 3 min con la app oculta y el resultado una sola vez. Las 4 fallan con el código anterior.
- **Word Path con TalkBack no se arregla:** el dueño no usa TalkBack (2026-12-19).

## 2026-12-19 — Entrega 0.21.0

- **Versión** 0.21.0 (`versionCode` 21), rama `release/0.21.0` desde `main` con A (#157), B (#158), C (#159), D (#160), E (#161) y F (#162).
- **APK release compilado en el Mac con el modelo en `models/`:** lleva `embeddinggemma-2-text-270m.litertlm` (sha256 `2d079ee2…86fb`, igual que `tools/models/models.sha256`, guardado sin comprimir), los 10 archivos del modelo de Kiwi y `dictionary.db`, los tres con el mismo sha256 que su origen. El modelo no está en git.
- **Manifiesto unido (release):** los mismos permisos que 0.20.2, sin `INTERNET`. Solo la actividad principal es `exported`; `NlpService` (`:nlp`) es `exported="false"` y su Binder rechaza otro uid. `allowBackup="false"`. Skills de permisos e Intents: sin hallazgos. Kiwi y LiteRT-LM (código nativo) no añaden componentes ni permisos.
- **Macrobenchmark contra 0.20.2** (OPPO, modo avión, respaldo de QA importado + **300 tarjetas inventadas** en 5 decks con historial inventado, `tools/benchmark/invented_cards.py`, nunca datos del dueño; la preparación falla si no se cargó el respaldo o faltan las tarjetas; rondas alternas, medias de 2; P90 de fotogramas):
  - Arranque en frío 146,7 → 150,6 ms (+2,7 %).
  - Flashcards, pantalla de decks 6,93 → 7,19 ms (+3,8 %); sesión de 20 tarjetas (FSRS contra SM-2) 7,52 → 7,56 ms (+0,5 %).
  - Lector 7,22 → 7,13 ms (−1,2 %).
  - Teacher con el recorrido justo (preguntas que tus notas contestan en las dos versiones) 7,28 → 7,04 ms (−3,4 %); respuesta 119,6 → 121,1 ms (+1,3 %).
  - Todas dentro del +10 %. 0 crashes. La 0.20.2 se midió con su propio código más la actividad de importación de D021-16, sin FSRS.
- **Ronda en la app QA** (modo avión, respaldo de QA + las tarjetas inventadas; desinstalada al acabar):
  - Flashcards: 5 decks; los KPIs y «Create flashcards» salen en cuadrícula, en lista y editando; «Create flashcards» sin subtítulo. ✅
  - El stepper de Quiz: zona táctil de 48 dp y para en 1 y 25. ✅
  - Teacher: las 3 plantillas siempre a la vista, también con conversación; sin el texto de ayuda viejo. ✅
  - FSRS: al abrir por primera vez se recalculan 200 tarjetas en 29 ms y no cambia ningún `due_at` (0 de 300); 5 repasos Good bajan «Due now» de 100 a 95. ✅
  - Lector (Kiwi + diccionario): 594/594 palabras de prueba inventadas, base y conjugadas, 250 de ellas fuera de tus notas. ✅
  - Teacher con una palabra fuera de tus notas: contesta el diccionario antes que GNano (3 de 3). Las palabras de tus notas siguen saliendo de tus notas (15 de 15). ✅
  - Búsqueda por significado: Teacher fusiona por vector (`vector=2`) en 156–260 ms con el índice hecho; All vocabulary muestra «Similar meaning» debajo de los exactos. ✅
  - Mientras se hace el primer índice (unos 4 min tras importar un respaldo), una pregunta que usa el vector tarda 1,3–3,1 s. ⚠️
  - El buffer `crash` está vacío. ✅
- **Instalada en tu teléfono** (2026-12-19, con tu respaldo exportado y tu OK; `adb install -r`, sin desinstalar):
  - abre y la versión es 0.21.0 (`versionCode` 21); `firstInstallTime` sigue igual (2026-12-04 14:08:59);
  - la indexación termina: 966 fragmentos y 1695 palabras con vector;
  - el recalculado de FSRS terminó en la primera apertura: al reabrir la app ya no lo repite. Su línea del log ya se había reciclado y no se pudo leer;
  - el buffer `crash` está vacío.

## 2026-12-19 — 0.21.0, PR F: búsqueda por significado en Teacher y All vocabulary, en el proceso `:nlp` (D021-17)

- **D021-17 · Índice solo del teléfono:** los vectores van en `meaning.db` (Room aparte, fuera del respaldo: el respaldo sigue con 18 tablas y el mismo sha256), no como tabla 33 de la base: Room no compila una 33.ª entidad («Method too large: onValidateSchema»). Dos tablas: `note_vectors` (fragmentos de notas, para Teacher) y `word_vectors` (las palabras de All vocabulary como «coreano = inglés»). Cada vector guarda `model_version` y el hash de su texto: otro modelo o un texto cambiado se reindexa; lo borrado se va. Se indexa en segundo plano tras procesar (servicio en primer plano), tras importar un respaldo y al abrir la 0.21. Sin modelo, todo como hoy.
- **All vocabulary · «Similar meaning»:** las 5 palabras más cercanas **de la propia lista** (no fragmentos de notas), sin umbral, debajo de las exactas, cada una con la línea apagada *Similar meaning*; también con 5+ exactas; nunca con la búsqueda vacía.
- **Teacher:** búsqueda híbrida (texto + vector, RRF k = 60); un pasaje entra por vector solo con similitud ≥ 0,64; por debajo, como hoy (texto → diccionario → GNano).
- **Proceso aparte `:nlp` (decisión del dueño):** LiteRT-LM 0.18.0 (y la 0.21.0, probada) **no devuelve la memoria nativa**: crece ~0,5–1 MB por cada texto nuevo y `close()` no la suelta; indexar los 966 fragmentos del respaldo subió la memoria nativa de 16 a 837 MB (1463 MB de PSS con Kiwi). Kiwi tampoco devuelve sus ~200 MB al liberarlo. Por eso el modelo de vectores **y** Kiwi viven en `NlpService` (`android:process=":nlp"`, `exported=false`, sin permisos; rechaza llamadas de otro UID). La app habla con él por Binder (AIDL) en lotes de < 200 KB por transacción (tope de Binder ~500 KB). Se desconecta tras 1 min sin uso, tras 1 min en segundo plano, con `onTrimMemory` y al terminar de indexar; entonces el servicio mata su proceso y Android recupera toda la memoria. Si `:nlp` muere o falla, la app sigue con las reglas y la búsqueda de texto, sin cierres.
- **Medido en el OPPO** (app QA, respaldo del dueño, modo avión; solo cifras): All vocabulary = 1695 palabras, 966 fragmentos; indexar todo (2661 textos) 506 s en segundo plano; reindexar sin cambios 0,4 s y sin cargar el modelo. RAM: app principal con todo en uso **140 MB** (objetivo ≤ 150 ✅), `:nlp` indexando máx. 664 MB y 518 MB en uso; tras liberar, `:nlp` desaparece y la app baja a 110 MB ✅; 5 recargas 5/5 ✅; matar `:nlp` a mano: sin cierre y vuelve solo ✅; 0 cierres. «Similar meaning»: 10 consultas por sentido 9/10, 5 palabras que no están en la Library (comprobado antes) 5/5. Teacher híbrido vs hoy: 10/10 vs 9/10 y 1/5 vs 0/5. Kiwi: la misma lectura 10/10; por llamada 0,52 ms p50 por Binder vs 0,12 ms en el proceso.
- **Kiwi por Binder, de punta a punta** (Teacher, 24 preguntas × 3, sin vectores): media 128,1 → 129,1 ms (+0,8 %), p90 377,7 → 391,2 ms (+3,6 %) ✅ (≤ +10 %). Con vectores, Teacher tarda más por calcular el vector de la pregunta en `:nlp`: media 382,7 ms, p50 164,3 ms (⚠️ sin objetivo fijado; la PoC midió la consulta sola en 75 ms p90).
- **macrobenchmark contra la PR D** (`main` antes de la PR E; las dos apps benchmark alternadas, dos rondas, respaldo importado de verdad con la preparación que falla si no carga; en la PR F se espera a que termine el índice, 254/265 s): arranque en frío 149,4 / 138,8 → 160,8 / 155,1 ms (media +9,6 %, ⚠️ justo dentro del 10 %); Teacher P90 7,18 / 7,36 → 7,40 / 7,56 ms (+2,9 %) ✅; Reader P90 7,62 / 7,76 → 7,16 / 6,77 ms ✅ (Kiwi ya no está en el proceso de la app); Flashcards P90 8,02 / 7,99 → 8,67 / 8,37 ms (+6,5 %) ✅; 0 cierres.
- **Antes de mergear (revisión del dueño):** nada de `:nlp` ni del índice en el arranque: `meaning.db` se abre en su primer uso y la comprobación del índice espera 10 s tras el primer fotograma (0 líneas `nlp_`/`meaning_` al abrir). **Arranque en frío, 10 rondas alternadas contra `main`** (con el respaldo importado e indexado): mediana 161,5 → 160,9 ms (−0,3 %) ✅ (≤ +5 %); el +9,6 % anterior era ruido de 2 rondas. **Teacher:** el vector de la pregunta se calcula en paralelo con la búsqueda por palabras, y solo se usa si las reglas no contestan desde tus notas (si contestan, se descarta). Preguntas que tus notas contestan: media 255,7 → 272,1 ms (+16 ms) ✅ (≤ +30 ms; Kiwi en el proceso y sin vectores = PR D); las demás, con vector: 68,6 → 198,3 ms de media. Por sentido 10/10 y palabras que no están 1/5, igual que antes ✅. RAM de la app con todo en uso en 3 corridas: 140 / 151 / 134 MB (mediana 140; una por encima de 150 ⚠️).

## 2026-12-18 — 0.21.0, PR E: búsqueda por significado con EmbeddingGemma 2 270M (D021-4, D021-5)

- **D021-4 · Se revierte D18-3:** LiteRT-LM (`litertlm-android` 0.18.0, ya en el catálogo) entra en `:app`, **solo para embeddings**; Nano sigue siendo el modelo de texto. La 0.18.0 ya trae `EmbeddingEngine`: sin subir versión. La AAR no añade permisos ni entradas al manifiesto; va en CPU.
- **D021-5 · El modelo no va en git:** `embeddinggemma-2-text-270m.litertlm` (litert-community, Apache-2.0, 164,6 MB). El dueño lo deja en `models/` (`/models/` en `.gitignore`; `tools/models/fetch.sh` dice qué bajar y lo comprueba); Gradle lo mete en el APK sin comprimir si existe y cuadra con `tools/models/models.sha256`. Sin él la app compila igual, sin búsqueda por significado. En el teléfono se copia a `noBackupFilesDir` y se carga perezoso (`MeaningModel`); si falla, null y sigue el texto.
- **Uso por pantalla (decisión del dueño):**
  - **All vocabulary · «Similar meaning»:** los 5 más cercanos por vector, sin umbral, debajo de los exactos (768 dim).
  - **Teacher:** pasajes por vector solo con similitud **≥ 0,64**; por debajo, Teacher como hoy (texto → diccionario → GNano). La regla de distancia (primero − media del resto) no cumplió.
- **Medido en el OPPO** (`docs/poc/14-embeddings.md`; corpus inventado de 300 entradas): híbrida por sentido 80/80, palabras que no están 24/30 (768 dim), consulta p90 75 ms, indexar 300 en 19 s, RAM +233 MB, arranque +0,2 %, 0 cierres; con umbral único, «nada» se quedó en 70 % (objetivo ≥ 90 %), y por eso el uso por pantalla. 40 consultas nuevas, en git antes de ejecutarlas: umbral 0,64 → «nada» 95 %, recall 70 % ✅; «Similar meaning» 20/20. APK release 192,6 → 381,1 MB.
- **Descartado:** EmbeddingGemma 300M (no hay `.litertlm`); 256 dimensiones (palabras que no están 67 %); un umbral único para todo; bajar el umbral.

## 2026-12-18 — 0.21.0, PR D: diccionario 한국어기초사전 en inglés, sin internet (D021-16)

- **Fuente:** el volcado oficial de krdict («사전 내려받기», XML LMF, 2026-12-19), bajado por el dueño a `qa/inbox/v021/` (fuera de git). Licencia **CC BY-SA 2.0 KR** (página de derechos de krdict); los sonidos e imágenes, con condiciones propias, no entran. Atribución en `assets/licenses/krdict-CC-BY-SA-2.0-KR.txt` (Settings → Licenses). No se usan kengdic ni Wiktionary.
- **La base:** `tools/dictionary/build_dictionary.py` → `app/src/main/assets/dictionary.db` (SQLite de solo lectura, **20,3 MB**; **8,2 MB** comprimida en el APK): lema, homónimo, categoría, nivel (초급/중급/고급), hanja, un ejemplo e **id de krdict**; hasta 5 acepciones en inglés (traducción y definición). Solo las entradas con inglés: **54 870 de 56 555 (97,0 %)**. FTS4 sobre el lema y sobre el inglés (con el número de acepción). Los 관용구 y 속담 repiten el id de su palabra en el volcado: cada fila tiene su id y `krdict_id` aparte. Una base mini (`tools/dictionary/fixtures/mini.xml` → `core/data/src/test/resources/dictionary-mini.db`) para las pruebas, comprobada por `tools/tests/test_build_dictionary.py` en la CI.
- **Aparte de `juststudy.db`:** sin migración, fuera del respaldo; la primera vez se copia del APK a `noBackupFilesDir` (SQLite no lee dentro del APK), una copia por versión instalada, y se abre en solo lectura, perezosa y fuera del hilo principal (`Dictionary`, `core/data`).
- **Búsqueda en coreano:** la palabra tal cual; una palabra de 2+ sílabas antes de una partícula (잡지를 → 잡지); **las reglas primero, como D021-15**: los verbos del diccionario que conjugan en la palabra (los que empiezan por su misma consonante y vocal, y los de una sílaba con su consonante: 써요 → 쓰다), el de Kiwi si es uno de ellos y si no el de nivel más básico; luego la forma de diccionario de Kiwi que el diccionario tenga (o el verbo llano de un honorífico, 계세요 → 계시다); luego sin partícula. **Inglés → coreano (la misma regla para toda búsqueda, sin listas de palabras):** el nivel más básico (초급 > 중급 > 고급 > sin nivel); los honoríficos después de su palabra corriente (생신, 연세, 성함…); que sea el primer significado de la entrada (su acepción 1 lo traduce, o su primera definición empieza por la palabra: 닫다 «To close…»); luego el lugar de la palabra en su lista de traducciones, la palabra coreana más corta, la traducción exacta, más acepciones con ella y menos traducciones; una por lema; hasta 3. **Honorífico:** la base no tiene la definición coreana ni el campo de relación, pero la definición inglesa lleva la misma marca: «(honorific)», «(polite form)» o «(formal, … raising)» aparecen justo donde el coreano dice 높임말로 o 높이는 말로 (191 acepciones; 182 con «honorific»/«polite form» y 9 con «formal, … raising»; ninguna solo en un idioma). El campo de relación 높임말 marca la palabra corriente, no la honorífica. **Sin regenerar la base.**
- **Prioridad D021-8 (tus notas → el diccionario → GNano):**
  - **Lector:** si tus notas no tienen el significado de la palabra tocada, hasta 3 entradas «{lema} · {inglés}» con su nivel y **Dictionary · not from your notes** (`AiMark(dictionary = true)`, icono `book-text`) en lugar de *Not in your notes.*; sin *Add to deck*.
  - **Teacher:** una pregunta de palabra (`askedWord`, o la frase de *How do I say…?*) que tus notas no contestan (`not_found`/`no_context`) va al diccionario **antes que GNano**: hasta 3 líneas con su nivel, `model = "dictionary"`, sin fuentes. GNano solo si el diccionario tampoco la tiene.
  - **Nada del diccionario se guarda como tuyo** (D021-7): no crea tarjetas, no se mezcla con tus notas, no es fuente de los juegos.
- **Medido en el OPPO** (modo avión, puesto por el dueño; app QA con su respaldo; `docs/poc/13-diccionario.md`):
  - 200 palabras que no están en tu Library (inventadas por mí, revisadas, 50 por grupo): **초급 100/100** (≥ 95 % ✅), **중급 100/100** (≥ 85 % ✅), base y conjugadas o con partícula; con las 594 medidas (también las de tus notas) 594/594. Inglés → coreano 50: primera 41/50, entre las 3 47/50 con el orden inicial; **con el orden de arriba, 46/50 y 48/50** (objetivo ≥ 45 y ≥ 48 ✅; prueba `EnglishRankTest` sobre la base real). Siguen fuera de las 3: sick (아프다 se traduce «hurting; aching», sin «sick») y make (짓다 tiene dos acepciones exactamente «make»);
  - la primera medida, con Kiwi antes que las reglas, dio 중급 conjugadas 54/60 (Kiwi parte compuestos: 늦어졌어요 → 늦다); de ahí «las reglas primero»;
  - apertura 124–182 ms la primera vez (con la copia), 29–43 ms después (≤ 300 ✅); búsqueda p90 **10,0 ms** en coreano y **12,6 ms** en inglés (≤ 50 ✅);
  - Teacher: 5 palabras de tus notas × las 3 plantillas, **15/15 de tus notas**. La app QA importa el respaldo con el índice de Teacher vacío; el arnés indexa los documentos antes (966 filas);
  - Lector por UI: 11 palabras, 6 de tus notas y 5 del diccionario, sin cierres;
  - **macrobenchmark contra la PR C** (`7f09bff`; las dos apps benchmark alternadas, con el respaldo importado de verdad: 966 filas en el índice de Teacher): arranque en frío 165,6 / 151,6 → 148,6 / 151,3 ms ✅; Flashcards P90 7,5 / 7,8 → 7,8 / 7,4 ms ✅; Reader P90 6,8 / 7,4 → 7,0 / 6,8 ms ✅; **Teacher P90 6,1 / 6,2 → 7,2 / 7,1 ms (+17 %) ❌**, por encima del 10 % (D021-10), lejos de 16,7 ms: en la PR D el diccionario contesta dos preguntas del flujo que en la PR C acaban en «no está en tus notas» (tarjeta y Beom contestando), y el flujo envía más preguntas. Las cifras anteriores medían una app vacía: el import de la app benchmark fallaba siempre (R8 quita `androidx.tracing.Trace`, que el runner llama dentro de la app); arreglado solo en la preparación local. Con Import backup normal (Settings, app QA) el índice se llena: 966 filas, 21 documentos.
  - **Teacher, comparación justa** (`teacherNotesFrames`: 3 palabras que tus notas contestan, elegidas en el teléfono; las dos versiones hacen el mismo trabajo, 6 respuestas *answered* de tus notas en cada ronda, nada del diccionario ni del modelo), alternando C, D, C, D: P90 **7,19 / 7,13 → 7,26 / 7,14 ms (+0,5 %) ✅**, P50 4,68 / 4,86 → 4,57 / 4,47 ms. El +17 % del recorrido completo es trabajo distinto (el diccionario contesta preguntas que la PR C deja en «no está en tus notas»). **Preparación del benchmark, ahora en el repo:** `BenchDataActivity` (solo build benchmark) importa el respaldo con el código de Settings y escribe solo cuentas; `tools/benchmark/import_backup.sh` la usa; cada macrobenchmark falla con un mensaje claro si el índice de Teacher tiene 0 filas o faltan tarjetas que el respaldo trae (un respaldo sin tarjetas, como el de QA, no es un fallo). Probado: app sin base, app vacía (0/0) y respaldo roto fallan; respaldo bueno mide.
- **Descartado:** abrir la base sin copiarla (SQLite no lee comprimido dentro del APK); guardarla sin comprimir (`noCompress`): solo acelera la copia de la primera vez y suma 12 MB al APK; Kiwi antes que las reglas (ver arriba).

## 2026-12-14 — 0.21.0, PR C: Kiwi después de las reglas, con carga perezosa y liberación (D021-15)

- **Opción 2 del dueño** tras la PoC 12 (`docs/poc/12-kiwi.md`): Kiwi **v0.26.0** (Apache 2.0, AAR + modelo base CoNg) entra por defecto (`-Pkiwi` se va). `tools/kiwi/fetch_kiwi.sh` baja el AAR y el modelo con SHA-256 fijos a `third_party/kiwi/` (no van en git: CLAUDE.md prohíbe commitear modelos); `preBuild` falla con un mensaje claro si faltan, y la CI los baja con caché. El modelo va sin comprimir en el APK (`noCompress`), que carga más rápido: **APK release 40 → 184 MB**. LICENSE y NOTICE en `assets/licenses/`, citados en Settings → Licenses. D021-6 corregido en `docs/FASE_21_PLAN.md` (Apache 2.0, no LGPL).
- **Paso 0, modelo más ligero.** 0.26 solo trae `cong` y `congGlobal`; lo que se puede aligerar son los diccionarios de `KiwiBuilder`. Medido en el OPPO (3 cargas; goldens irregulares + reto, 301 casos):

  | `BuildOption` | carga (ms) | goldens |
  |---|---|---|
  | 15 (todo, la PoC) | 2434–2597 | 298/301 |
  | 7 (sin multi-dict) | 1489–1553 | 298/301 |
  | **3 (alomorfos + dicc. por defecto)** | **1385–1447** | 298/301 |
  | 1 (solo alomorfos) | 1143–1175 | 298/301 |

  Se elige **3**: casi tan rápida como 1 y conserva el diccionario por defecto (nombres y sustantivos del texto real, que los goldens no miden). `congGlobal` cargó más lento y con más RAM en el Mac. El PSS por opción en la misma prueba no sirve (el asignador no devuelve la memoria al momento; salió hasta negativo).
- **Paso 1, carga perezosa y liberación** (`KiwiHolder`): nada al abrir la app; el primer uso (Reader, una pregunta a Teacher, Mistakes, Grammar Lab) lo carga en un hilo de prioridad mínima y **mientras tanto, o si falla, contestan las reglas sin esperar** (`withKiwi` nunca bloquea). Se libera con la app **más de 60 s en segundo plano** (contador de actividades en `JustStudyApp`) o con `onTrimMemory ≥ TRIM_MEMORY_BACKGROUND`; un contador de generación descarta una carga que termina después de liberar. Vuelve a cargar cuando hace falta.
- **Paso 2, ambigüedad con tus notas:** Kiwi da hasta **3 lecturas** de la palabra en su frase; gana la primera cuya forma de diccionario está en tus notas, y si ninguna, la primera de Kiwi (`Morph.dictionaryForm`). `golden/kiwi_ambiguity.json` (inventado, 8 casos): 사세요 → 살다 o 사다 y 파는 → 팔다 o 파다 según las notas; 8/8 en el teléfono.
- **Paso 3, honoríficos por reglas** (`korean/morph/Morph.kt`): 계시다 (있다), 드시다 (먹다, 마시다), 주무시다 (자다), 잡수시다 (먹다), 말씀하시다 (말하다), con sus formas usuales; se usa cuando Kiwi no los lee como verbo (계세요, 주무세요) o lee otra cosa (드세요 → 들다). 계세요 → 계시다, relacionado 있다.
- **Paso 4, dónde se usa:** Reader (`lookup`, después de las reglas; analiza la palabra tocada sola porque `tap` no trae la línea y la pantalla no cambia), Teacher (`NotesSearch.roots` añade la forma de diccionario, su raíz y su forma -아/-어; `koreanStems` se queda puro, sin Kiwi), Grammar Lab (`kindOf`: el tipo de verbo de Kiwi solo si el significado no lo dice) y Mistakes (`classify`: un irregular hecho como regular). El lector de canciones no cambia.
- **Regla de seguridad: las reglas ganan.** Kiwi solo rellena huecos, así que en `golden/korean.json` el resultado es el mismo por construcción (`MorphTest.theRulesWinOnTheWebGoldens` con un Kiwi falso que siempre se equivoca, y en el teléfono `KiwiOnPhoneTest.theRulesWinOnTheWebGoldens`: **0 cambios** en los 51 casos donde las reglas contestan). Casos de `korean.json` donde Kiwi solo diría otra cosa y **ganan las reglas**: 노래 → 노랗다 (Kiwi: 노래), 노래요 → 노랗다 (Kiwi: 노래), 다시 → 달다 (Kiwi: 다시), 저어요 → 젓다 (Kiwi: 저). En el golden de reto, 가지세요 queda en 가다 por la misma regla (Kiwi solo: 가지다).
- **Medido en el OPPO** (modo avión, puesto por el dueño; app QA con su respaldo; logs y archivos solo con cuentas y tiempos):
  - goldens: irregulares Kiwi 99/101, reglas 89/101, **app 101/101**; reto Kiwi 199/200, reglas 189/200, **app 199/200**; Kiwi ≥ reglas en todas las familias;
  - análisis p50 0.37 ms, p90 0.58 ms (top 3); 10 000 cadenas rotas: 0 excepciones; sin modelo: `Exception` capturada y contestan las reglas;
  - carga en la app: **1.5–1.7 s** en segundo plano (umbral 3.5 s ✅);
  - RAM: al abrir PSS 260 MB y heap nativo 58 MB (Kiwi sin cargar); con Kiwi y 3 páginas leídas 484 MB / nativo 305 MB; **liberado tras 60 s en segundo plano: 166 MB / nativo 4 MB**; de vuelta, recarga en 1.5 s (457 / 270 MB). Kiwi ocupa unos **300 MB** mientras está cargado (umbral 350 ✅); justo después de cargar hay un pico de ~+100 MB que baja solo;
  - 5 cargas y liberaciones seguidas (`releaseAndReload`): 1.3–1.5 s cada una, sin cierres;
  - Teacher, 10 preguntas con formas conjugadas inventadas sobre un fragmento de prueba: 527 ms de media con reglas y **578 ms con Kiwi (+9.8 %)**; la búsqueda con Kiwi encuentra el fragmento en 5 formas donde las reglas no encontraban nada (irregulares en ㅅ y 르: 지었어요, 그었어요, 부었어요, 이어요, 눌렀어요). `NotesSearch.retrieve` calcula ahora las raíces de cada fragmento una vez y no una por raíz (mismo resultado);
  - buffer `crash` vacío.
- **Macrobenchmark contra PR B** (`afecb40`, mismo teléfono y sesión, perfil base): arranque en frío mediana **155.5 → 156.5 ms (+0.6 %)**, umbral +5 % ✅; Flashcards CPU por fotograma P50 5.0 → 5.1 ms y **P90 7.5 → 7.8 ms (+4 %)**, P99 10.5 → 13.6 ms (una cola, Kiwi no se carga en Flashcards); Teacher P50 1.2 → 1.1 ms y P90 1.6 → 1.6 ms. Umbral de 10 % ✅.
- **Descartado:** cargar Kiwi al abrir la app (2.1–2.9 s y ~300 MB siempre, la PoC); `congGlobal`; `BuildOption` 1 (0.25 s más rápida, pero sin diccionario por defecto); dejar que Kiwi gane sobre las reglas en `korean.json`.

## 2026-12-14 — 0.21.0, PR B: FSRS-6 al 90 % en vez de SM-2 (D021-14)

- **Implementación: port propio.** `io.github.open-spaced-repetition:fsrs` 1.0.0 (java-fsrs, MIT) es FSRS-6 y sin código nativo, pero arrastra `jackson-databind` y `jackson-datatype-jsr310` (reflexión, reglas R8 y ~2 MB) y su fuzz es un `Random` por planificador. Se descartó: `korean/Fsrs.kt` porta `fsrs/scheduler.py` de **py-fsrs 6.3.0** (MIT, cita en el archivo) con sus 21 parámetros por defecto. `golden/fsrs.json` sale de `tools/golden/export_fsrs_golden.py` (py-fsrs fijado a 6.3.0, secuencias **inventadas**, sin fuzz): 360 secuencias, 2 642 pasos, a 80/90/95 %; Kotlin da el mismo estado, estabilidad y dificultad (1e-9) y el mismo intervalo (±1 min) en todos.
- **Cómo funciona.** Again/Hard/Good/Easy → 1/2/3/4; retención 90 % por defecto; un paso de aprendizaje y uno de reaprendizaje de 10 min (Hard en el paso: 15 min); máximo 365 días; fuzz activo, con semilla `card_id` + último repaso, así que la etiqueta del botón es exactamente el intervalo que se aplica (y las pruebas son deterministas).
- **Estado:** `fsrs_state` (`card_id`, `stability`, `difficulty`, `state`, `step`, `last_review`), solo del teléfono, base **v9** (`MIGRATION_8_9`, prueba en `MigrationTest`); `BackupSchema.kt` no cambia (18 tablas, `FsrsRebuildTest`). Se recalcula desde `flashcard_reviews` al abrir 0.21 por primera vez (`fsrs_built`) y después de *Import backup*. Una fila que falta o que va por detrás del último repaso (mazos combinados, deshacer un borrado) se rehace al momento desde el historial de esa tarjeta. **Los `due_at` no se tocan.**
- **Columnas viejas:** cada repaso sigue escribiendo `interval_hours` (intervalo FSRS), `due_at` y `repetitions`; `ease` se queda como está. Un respaldo de 0.21 se abre en 0.20.2. ⚠️ Desvío del prompt: `repetitions` vuelve a 0 mientras la tarjeta está en un paso de 10 min (como el Again de SM-2) en vez de sumar siempre 1; si no, *Learning* y el repaso adelantado de 20 min (`LEARN_AHEAD`) dejarían de ver esas tarjetas.
- **Settings de Flashcards:** las cuatro casillas de minutos y horas pasan a **Desired retention** · 목표 기억률: `Stepper` de 80 a 95 %, de 1 en 1, con *%* al lado (TalkBack «Desired retention, percent: 90»), guardado al momento, y «Higher = more reviews, better memory.». La preferencia `Scheduling` se queda sin leer.
- **SM-2 se queda en el código, sin usarse**, con `Sm2GoldenTest`, por si hay que volver. `ReplayGoldenTest` (paridad con la web) compara ahora todo menos las columnas del planificador (`ease`, `interval_hours`, `repetitions`, `due_at`, `previous_interval`, `new_interval`).
- **Rendimiento:** el estado de una tarjeta se lee con `MAX(reviewed_at)` solo de esas tarjetas (índice `flashcard_id, reviewed_at`); `HotPathScaleTest` sigue sin crecer con 50 000 repasos.
- **Medido en el OPPO** (modo avión, puesto por el dueño; app QA con su respaldo `2026-12-02`; se simuló la subida desde 0.20.2 vaciando `fsrs_state` y su bandera; logs solo con cuentas):
  - primer arranque: **5 tarjetas recalculadas en 31 ms** (489 tarjetas, solo 5 con repasos en ese respaldo; el de 12-13 no tiene ninguno); **`due_at` cambiados: 0**;
  - sesión de 20 tarjetas con las cuatro notas: Again 10 min, Hard 15 min, Good 2 d, Easy 6–11 d (fuzz) en las nuevas; buffer `crash` vacío;
  - retención: Good de la misma posición en la cola 9 d al 83 % y 24 h al 93 %.
- **Macrobenchmark contra 0.20.2** (app benchmark con el respaldo `2026-12-02`, mismo flujo, perfil base): arranque en frío mediana **162,4 → 160,4 ms**; Flashcards (abrir la sesión y valorar 10 tarjetas) CPU por fotograma **P50/P90/P99 4,6/7,6/16,2 → 4,3/7,2/15,3 ms**. El flujo `flashcards()` tocaba *Continue*, que no existe desde D0202-13 (medía nada): ahora abre el primer deck por «Open {nombre}».
- **Ejemplos (inventados, al 90 %, sin fuzz):**

  | Tarjeta | Notas | SM-2 | FSRS-6 |
  |---|---|---|---|
  | A | Good ×5 | 24 h, 2 d, 6 d, 16 d, 39 d | 2 d, 11 d, 46 d, 163 d, 365 d |
  | B | Good, Good, Again, Good, Good | 24 h, 2 d, 10 min, 24 h, 2 d | 2 d, 11 d, 10 min, 2 d, 5 d |
  | C | Easy, Hard, Good, Easy | 2 d, 2 d, 6 d, 20 d | 8 d, 27 d, 85 d, 365 d |

- **Manifiesto:** sin dependencias nuevas ni cambios de manifiesto o Intents; `check_manifest.py` OK (debug y release), sin `INTERNET`.

## 2026-12-14 — 0.21.0, PR A: ajustes de UI en Flashcards, Quiz y Teacher (D021-11…D021-13)

Plan de la fase: `docs/FASE_21_PLAN.md` (copiado de `qa/inbox/v021/`).

- **D021-11 · Decks.** «Decks Created» · 만든 덱 lleva a la derecha el número de decks (`titleMedium` 800, `brandText`; TalkBack *Decks Created, n decks*). Los KPIs y *Create flashcards* son fijos: salen en cuadrícula, en lista y editando (antes, solo en cuadrícula fuera de edición). Orden de D0202-2. *Create flashcards* plegado ya no lleva resumen (*{n} documents selected*); `FoldSection.summary` pasa a ser opcional y Quiz no cambia.
- **D021-12 · Stepper de Quiz.** − y + son círculos de 32 dp (`StickerButton` con un parámetro nuevo `shape`, tamaño Mini, canto Gray de 3 dp); el icono queda en 16 dp, como se veía, y la zona táctil en 48 dp. Los demás botones no cambian (sin `shape` todo es igual).
- **D021-13 · Teacher.** Plantillas fijas también con conversación; fuera el botón del foco (`Lucide.Lightbulb`) y su estado (revierte P-35). Ayuda del campo *질문해 보세요* (`ko-body`, `faint`), muda para TalkBack; el campo se lee *Ask a question*.
- **Pruebas:** `DecksAdjustmentsTest` (número de decks; KPIs y Create en lista y editando; sin resumen), `QuizFormAdjustmentsTest` (stepper de 32 dp con 48 dp táctiles; límites 1 y 25), `TeacherBehaviourTest.templatesStayWithAConversationAndTheHintIsKorean`. La aserción antigua `onNodeWithText("Due now").assertDoesNotExist()` nunca encontraba nada (los KPIs se leen por `contentDescription`); ahora se busca por `contentDescription`.
- **Capturas regrabadas** (solo las que cambiaron): las de decks (cuadrícula, lista, edición, Create abierto, 130 %, combinar; claro y oscuro), `quiz_home*`, `quiz_form_speak_*` (claro y oscuro) y las de Teacher (vacío y con conversación, claro y oscuro). Nueva: `quiz_home_full_dark`.

## 2026-12-13 — Entrega 0.20.2

- **Versión** 0.20.2 (`versionCode` 20), rama `release/0.20.2` desde `main` con A (#152), B (#153), E (#154) y C (#155). La D (Explain it simpler v3) se canceló: Grammar sin Nano (D0202-10).
- **Manifiesto unido (release):** sin `INTERNET` ni permisos nuevos (los mismos de 0.20.1: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` + `_DATA_SYNC`, `RECORD_AUDIO`, el de AICore y el `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de firma). Solo la actividad principal es `exported`; servicios, receptores y proveedores, `exported="false"`. `allowBackup="false"`.
- **Skills de permisos e Intents:** sin hallazgos. Ningún cambio de manifiesto ni de Intents desde 0.20.1; los tres `PendingIntent` son `FLAG_IMMUTABLE` y explícitos; sin `FLAG_MUTABLE`, broadcasts pegajosos ni Intents anidados.
- **Pendiente (📱):** la ronda en la app QA y la instalación en tu teléfono con tu respaldo y tu OK.

## 2026-12-13 — 0.20.2, PR C: Grammar sin Nano; AI Explain y Practice sentence pasan a la fase 13 (D0202-8…D0202-10)

Decisión del dueño (2026-12-13), por las PoC 10 y 11 (`docs/poc/10-grammar-simpler.md`, `docs/poc/11-grammar-practice.md`, medidas en el OPPO): Nano escribía coreano mal conjugado que pasaba el validador (마세요, 춥는데) y 3 de 20 explicaciones mostradas eran incorrectas. Esta PR sustituye a la C anterior (`fix-0202/grammar`) y a la D (`fix/grammar-simpler`), que no se mergean.

- **D0202-8 · Fuera la sección «Meaning»** de la tarjeta abierta: el subtítulo ya enseña el significado completo.
- **D0202-9 · «Explain it simpler» → «AI Explain»** (texto y TalkBack; color y tamaño igual).
- **D0202-10 · Sin Nano en Grammar.** Fuera el uso 7: `GrammarAi`, `GrammarPrompts.kt` (simpler/practice, validadores y versiones) y sus pruebas; `GrammarViewModel` solo recibe `GrammarRepository`. `NanoGate` y los demás usos no cambian; la caché de Nano no se toca. Los dos botones salen siempre; cualquiera muestra al instante la marca **AI (Claude)** (`AiMark(claude = true)`) y *AI (Claude) hasn't written this point yet.* (región viva para TalkBack). *Export it for Enrichment to add it.* llega con la fase 13 (D13-10), que conectará los botones al paquete; aquí no se adelanta nada. Pruebas: `GrammarClaudeTest` (botones sin Nano, mensaje con cualquiera de los dos, sin Meaning), `GrammarCalendarTest.grammarNeverReachesGeminiNano`. Capturas: `grammar_open(_dark)`, `grammar_open_claude(_dark)`. `docs/FASE_13_PLAN.md` copiado de `qa/inbox/fase13/`.
## 2026-12-13 — 0.20.2, PR E: decks sin marco, fondo tint y Beom asomándose (D0202-12…D0202-14)

Del lienzo `qa/inbox/v0202/DECKS_OPCIONES.md`: colores y Beom de la opción 6, poses de la opción 7.

- **D0202-12 · Fondo y marco.** Cuadrícula y lista sin el borde `line` de 2 dp; fondo `surface` → `tint` (#E6F0FE / #2A2D52, token existente). El borde de 4 dp `brand` al soltar sobre otro deck (`DropMark.On`) se queda: es un aviso. Textos, pastilla, colores New/Study/Due, último término, marca de Teacher, esquinas y edición no cambian.
- **D0202-13 · Sin Continue ni flecha.** En la cuadrícula, fuera el `StickerButton` Continue / Nothing due: toda la tarjeta abre el deck (se hunde 2 dp; TalkBack «Open {name}»); sin nada disponible, snackbar «Nothing due in this deck.» (AJ-27). `DeckGridHeight` baja a 186 dp. En edición no abre. En la lista, fuera la flecha y su hueco.
- **D0202-14 · Beom se asoma, con su pose según el deck.** Poses oficiales v3 como WebP sin pérdida en `res/drawable-nodpi` (192 px de ancho, 3× de 64 dp), sin Rive ni `ImageVector`. Los PNG de `beom-final-v3/poses/` no tienen transparencia (fondo azul marino), así que se renderizaron desde sus SVG (`rsvg-convert` + `cwebp -lossless`). Pose (`deckPose`, en este orden): nunca estudiado → `beom_03_sentado_neutral`; `due > 0` → `beom_10_saludo`; `availableNow > 0` → `beom_08_al_acecho`; nada → `beom_04_acostado_guino`. Cuadrícula: 64 dp, unos 22 dp fuera por abajo; lista: 40 dp, 14 dp fuera. Decorativo (sin TalkBack), detrás del texto: la palabra deja 56 dp a la derecha. Fundido de 240 ms al cambiar; sin animaciones, directo. Pruebas: `DeckPoseTest`, `DecksAdjustmentsTest`; capturas de decks regrabadas (4 poses, edición, nombre largo al 130 %).
  - ⚠️ Al 130 % en la lista, la pastilla «STUDY» se corta en «STUD» (ancho fijo de 44 dp). Ya pasaba antes; no se tocó.

## 2026-12-13 — 0.20.2, PR B: Teacher sin modos, la escoba y GNano en los textos (D0202-6, D0202-7, D0202-15)

- **Punto 1 · Por qué la misma pregunta tomó dos caminos (medido en el OPPO, app QA, tu respaldo, modo avión).** No era el modo ni el índice en frío: `TeacherService` da siempre lo mismo. **Era un fallo de las reglas**: «How **to** say X in Korean», «What is 가게?» y una palabra coreana sola («가게», «가게?») no se reconocían como pregunta de palabra (`askedWord`). Las reglas tenían la entrada y no la daban: la pregunta caía en Nano (una respuesta redactada) o en «not in your notes». Además, con los modos, una pregunta que no estaba clara iba al modo elegido: en *What should I study?*, al Coach, que también muestra «AI · from your notes» (uso 5). Arreglo: `WORD_QUESTIONS` y `SAY_PHRASE` aceptan «how to say», «what is <coreano>» y la palabra coreana sola. Prueba: `TeacherRoundOneTest.everyWayOfAskingForAWordFindsItsEntry`; las doradas siguen pasando.

  Palabra inventada en un fragmento de prueba (borrado al acabar) y tu pregunta del prompt; 5 veces cada una. Frío = servicio nuevo (su primera pregunta construye el índice); caliente = el mismo servicio tras `warmUp()`.

  | Pregunta | Antes: status · path | Después: status · path | ms frío | ms caliente |
  |---|---|---|---|---|
  | How do you say ‹inventada› in Korean? | answered · entry.v1 | igual | 3–27 | 3–10 |
  | how do you say ‹inventada› in korean | answered · entry.v1 | igual | 3–9 | 3–9 |
  | What does ‹coreano inventado› mean? | answered · entry.v1 | igual | 2076–2375 | 6–19 |
  | ‹inventada› in Korean | answered · entry.v1 | igual | 5–13 | 4–11 |
  | How do you say store in Korean? (con y sin «?») | answered · entry.v1 | igual | 49–84 | 43–63 |
  | **How to say ‹inventada› in Korean** | answered · **teacher.nano.v1** (Nano) | answered · entry.v1 | 3423 → 7–12 | 10–12 → 8–9 |
  | **What is ‹coreano inventado›?** | **not_found** · tutor.v1 (Nano rechazado) | answered · entry.v1 | 1263–3252 → 2078–2119 | 1256–3258 → 11–21 |
  | **‹coreano inventado›** (sola) | **not_found** · tutor.v1 | answered · entry.v1 | 3464–3477 → 2173–2213 | 1491–3475 → 10–17 |
  | **How to say store in Korean** | answered · **teacher.nano.v1** | answered · entry.v1 | 4024 → 60–84 | 45–63 → 42–57 |

  La pregunta en coreano tarda ~2.1 s en frío: es la primera, que construye el índice de verbos; la pantalla lo calienta al abrirse (`warmUp`). El log solo lleva `status`, `path` y ms; nunca el texto.
- **D0202-6 · Teacher sin modos.** Fuera el selector *Ask my notes / What should I study?*. `route(question)`: una pregunta clara va a su sitio (notas o Coach) y una que no está clara, a **tus notas**. *Ask what to do* del Dashboard abre Teacher y envía sola «What should I study?» al Coach (`coachAsks`). `TeacherUi.mode` y `setMode` desaparecen. Pruebas: `TeacherBehaviourTest` (plantillas, «How do you say store in Korean?», «What should I study?», «Quiz on my mistakes», «hello»).
- **D0202-7 · La escoba.** «Clear answers» pasa de botón con texto a `IconButton` de 48 dp con Lucide `brush-cleaning` (ISC), tint `control`, TalkBack *Clear answers*, vaivén de ±12° en 500 ms al tocarla (quieta sin animaciones). Capturas nuevas en oscuro: `teacher_empty_dark`, `teacher_answer_dark`.
- **D0202-15 · «AI» → «GNano» en los textos visibles que hablan de Gemini Nano.** Teacher (subtítulo «…GNano is used» / «GNano를 사용해»), Quiz («Writing {n} more with GNano…», «written by GNano», «{n} GNano question(s)», «Needs GNano», guía: pastilla «GNano», «GNano ready», «when GNano is ready»), Library («Found by GNano in messy notes»), Music («GNano isn't ready…», «GNano is busy…»), Notes («GNano isn't available right now…»), Settings (fila «GNano»), `PlaceholderScreen`. Se quedan: el botón «AI Explain» de Grammar (pedido así) y los nombres internos (`AiMark`, `AiUse`).

## 2026-12-13 — 0.20.2, PR A: navegación, Flashcards, Quiz, Games y la marca GNano (D0202-1…D0202-5)

- **D0202-1 · Al volver a una pestaña se ve su pantalla.** Causa: `open(section)` metía Settings, Calendar o Quiz guide en la pila de la pestaña y `select(tab)` la conservaba. Ahora, al cambiar de pestaña con la barra, la que **dejas** corta su pila en la primera sección de More (vuelve a su raíz), Dashboard incluido. Back dentro de Settings, tocar la pestaña activa y las pantallas completas (`Screen.*`) siguen igual. Prueba: `AppNavStateTest` (también tras `saver`).
- **D0202-2 · Flashcards: «Create flashcards» plegado arriba de los decks.** Con decks: KPIs → Create flashcards (`FoldSection`, resumen «{n} documents selected» / «1 document selected» / «No documents selected») → «Decks Created» → decks → historial. Empieza cerrado al entrar (`remember`, no se guarda); si creas cartas con él abierto sigue abierto mientras sigas en la pantalla. En lista (sin KPIs) va el primero. Sin decks, como antes.
- **D0202-3 · Quiz: Question types y Difficulty siempre cerrados** al entrar, también la primera vez y tras recrear la actividad (`remember`). Se quita P-30: fuera `quizFormCollapsed` (la clave guardada queda sin leer, sin migración). `openAtStart` solo para las capturas que enseñan las casillas.
- **D0202-4 · Games:** «Not quite» → **«Not quite!!»** (아쉬워요 igual). Listening, Grammar Lab y `Feedback.kt` no cambian.
- **D0202-5 · La marca de Gemini Nano: GNano.** `AiMark`: «GNano · from your notes» / «GNano · not from your notes» / «GNano»; TalkBack «Gemini Nano, …». Music: «GNano translation · may be wrong». Cuándo sale no cambia.
  - **Otros textos de Nano sin cambiar** (para decidir): Quiz «Writing {n} more with AI…» (`QuestionScreen`), «{n} … written by AI and … saved in your history» (`ResultsScreen`), Library «Found by AI in messy notes» (`ExtractedView`), la pastilla «On-device AI» de la guía del Quiz (`QuizGuide`) y el subtítulo de Teacher «…AI is used».

## 2026-12-12 — 0.20.1: arreglos de los juegos (PR A, B y C)

- **Versión** 0.20.1 (`versionCode` 19).
- **Lo que entra:**
  - **PR A** (#148, D0201-1…5): reglas comunes de los juegos y el fallo de Crossword.
  - **PR B** (#149, D0201-6…14): cambios por juego.
  - **PR C** (#150, D0201-11): la pregunta de Beom en Memory Flip y el cierre de D0201-8 (Word Scramble).
- **Manifiesto unido:** sin `INTERNET` ni permisos nuevos frente a 0.20.0; el manifiesto no cambió. `check_manifest` pasa.
- **Auditoría de seguridad:** el código nuevo no añade Intents, receptores, proveedores, IPC ni permisos, y ningún log lleva texto de las notas.
- **Firma:** la misma clave (SHA-256 `b830e028…a551e`).
- **Instalación:** `install -r` sobre 0.20.0, con el OK del dueño y tras su respaldo. `firstInstallTime` sigue igual, así que los datos se conservan. La app abre `MainActivity` y el buffer `crash` está vacío.

## 2026-12-12 — 0.20.1, PR C: la pregunta de Beom en Memory Flip (D0201-11)

- **D0201-11 · «Let's see if you learned» · 배운 걸 확인해 볼까요?** Al encontrar la última pareja de Memory Flip ya no se gana sin más: sale una tarjeta centrada sobre el tablero atenuado (`scrim`) con Beom y Deung (Rive, artboards `Beom` y `Deung` de `games/scene.riv`) y una pregunta sobre una palabra de la ronda.
  - **Dirección al azar:** la palabra en coreano con 3 significados, o el significado con 3 palabras en coreano. Las opciones son la correcta y 2 de otras parejas de la ronda (ya sin sentidos repetidos) y nunca dos con el mismo texto. Botones `QuizOption` sin ✓ ni ✗ (`marks = false`, D0201-3); TalkBack dice «correct» / «your answer».
  - **Cuántas:** 2 preguntas (palabras distintas) si la racha antes de la ronda es 10 o más; si no, 1 (`beomQuestionCount`). La racha llega al juego por `LocalStreak`.
  - **Acertar todas:** *won*; la cinta de correcto enseña la palabra o palabras de la pregunta (`RoundResult.asked`). **Fallar una:** *lost* en ese momento (racha rota, con lo de siempre al perder); la cinta dice «Yours → Answer» (tu opción y «coreano — significado»).
  - **Lo que se guarda (sin migraciones ni cambio del respaldo v1):** `game_rounds` (una fila *lost* o *won*, como cualquier ronda), `game_sessions` (rondas, ganadas, mejor racha) y `game_item_progress` (como en toda ronda perdida, todas las palabras de la ronda cuentan como fallo; la de la pregunta va la primera en `failedKeys`, que también alimenta el repaso de falladas de la sesión). `RoundResult.asked` solo vive en memoria.
  - **Animación:** entrada de la cinta (8 dp y fundido, 240 ms). Beom piensa mientras pregunta (`teacher` = think, `attention`), `correct` / `wrong` con la respuesta y `next` entre dos preguntas; Deung atento, `correct` con el acierto y `nervous` + `wrong` con el fallo. ~600 ms de colores y luego la siguiente pregunta o la cinta. Sin vibración ni tiempo límite; con *Quitar animaciones*, un solo cuadro fijo por cambio.
  - **Estado guardado:** número de preguntas, respuestas y opción elegida en `rememberSaveable`; las preguntas salen de una semilla con el texto de la ronda, así que vuelven iguales tras recrear la actividad.
- **D0201-8 (cierre) · Word Scramble:** el significado va arriba de los huecos **durante toda la ronda**, no solo al ganar; por eso se quita la pista de la bombilla en Word Scramble (repetía lo mismo).

## 2026-12-12 — 0.20.1, PR B: cambios por juego (D0201-6…D0201-14)

- **D0201-6 · Faroles para los intentos.** Word Path, Hangul Builder y Word Scramble cuentan sus 3 intentos con los faroles de la escena (`stage.lanterns`, como Hangman), con las mismas animaciones de Rive. Fuera los puntos.
- **D0201-7 · Korean Word Path.**
  - **Sin diagonales:** `neighbours` da solo arriba, abajo, izquierda y derecha; el generador mantiene la garantía de un único camino (`countPaths == 1`) o descarta la palabra.
  - **En las doradas:** 0 de 67 pares (palabra, nivel) se pierden (`WordPathGoldenTest`).
  - **Solo arrastrando:** fuera el modo de toques; volver a la celda anterior sigue deshaciendo un paso.
  - **TalkBack:** las celdas siguen diciendo su bloque, fila y columna, pero ya no tienen acción. Quien no puede arrastrar no puede jugar Word Path (no arreglado, a decisión del dueño).
- **D0201-8 · Word Scramble.**
  - Al ganar, el significado va arriba de la palabra armada.
  - Debajo de la palabra va el primer ejemplo de las notas (`GameItem.examples`, solo el coreano, `ko-body`, hasta 2 líneas). Sin ejemplo, nada.
- **D0201-9 · Sound Detective, Same or different:** dos tarjetas redondeadas (radio 16) de igual ancho y del mismo alto (el del texto más largo). La palabra va en hasta 2 líneas y el significado en hasta 3, y la letra baja hasta 12 sp.
- **D0201-10 · Crossword:** de 3 a 6 palabras al azar; si no caben, una menos (hasta 3). La rejilla nunca pasa de 7 × 7, así que siempre cabe en el ancho del OPPO.
- **D0201-10b · La barra de pista.**
  - Sustituye a la lista: una fila encima del teclado (`tint`, borde `tint-border`, radio 12) con «3 ↓», la pista (14 sp, hasta 2 líneas, mínimo 12 sp) y ‹ › (48 dp, en orden de número, saltando las ya acertadas).
  - **Al tocar la rejilla:** en un cruce, primero la horizontal y, con un segundo toque, la vertical. La casilla de inicio salta a su palabra.
  - Una palabra llena pasa sola a la siguiente con hueco.
  - **Animación:** fundido de 150 ms con 8 dp de desplazamiento desde la flecha; sin animaciones, cambio directo.
  - **TalkBack:** «Clue 3 down: …», «Previous clue» y «Next clue». Los números de la rejilla, a 9 sp.
  - La flecha › es el icono ‹ reflejado (el set no trae la de la derecha).
- **D0201-12 · Estado guardado en los demás juegos:** Word Scramble, Hangul Builder, Sentence Builder, Word Path, Memory Flip, Word Sort, Word Match, Grammar Fixer, Word Recall, Sound Detective y Listen & Guess (`rememberSaveable`, `rememberSavedList`, `rememberSavedMap`). Conjugation Runner y Speak It no: van contra reloj o con el micrófono.
- **D0201-13 · Hangul Typing al fallar:** la palabra con su significado (que se reduce hasta 12 sp si no cabe) y, debajo, lo que escribiste en una línea pequeña roja (`wrong-ink`).
- **D0201-14 · Wordle sin el •:** «en otro sitio» ya tiene su color (`warn-fill`, amarillo), distinto del acierto (verde) y del fallo (`canvas`).

## 2026-12-12 — 0.20.1, PR A: reglas comunes de los juegos y el fallo de Crossword (D0201-1…D0201-5)

- **D0201-1 · Lo escrito sobrevive a la recreación.** Causa: cada juego guardaba lo escrito en `remember`, pero la sesión (con el resultado) vive en el ViewModel y su `SavedStateHandle`. Al recrearse la actividad (pantalla apagada, ColorOS), el cuadro volvía y las letras no.
  - Crossword (letras, celda, palabra y lo que se está escribiendo), Hangman (teclas y fallos), Hangul Typing y Wordle (intentos y texto) guardan su estado con `rememberSaveable`; el IME se reconstruye desde el texto (`imeWith`).
  - La ronda se identifica por su texto (`key(round.toString())`): su hash no cambia en un proceso nuevo (el de los enums sí).
  - Una ronda restaurada después de su resultado no lo envía dos veces (contaría doble la racha).
  - Los juegos de piezas (Word Scramble, Hangul Builder, Sentence Builder, Word Path…) tienen el mismo patrón, pero no llevan texto escrito: quedan para otra PR si se ve el fallo.
- **D0201-2 · El cuadro de resultado.**
  - Solo la flecha avanza: tocar dentro o fuera del cuadro no hace nada.
  - Muestra siempre las palabras de la ronda (`wordsOf`): una (palabra o frase) como antes; varias en 2 columnas, con desplazamiento dentro del cuadro. Al fallar: las correctas, las falladas en rojo (TalkBack: «missed»); los juegos con piezas mal puestas siguen con «Yours → Answer».
  - Word Match ganado ya no muestra solo el ánimo (GA-31 queda sustituida): muestra los pares.
  - Sin el botón del altavoz; el ajuste de decir la palabra (`LocalSpeakWord`) funciona igual.
- **D0201-3 · Sin ✓ ni ✗.** Fuera de las piezas (`Tile`), Memory Flip, Wordle y la lista de Word Match. Bien o mal solo por el color del marco y del relleno; TalkBack sigue diciéndolo. El • de Wordle («en otro sitio») se queda: no es ✓ ni ✗.
- **D0201-4 · Word Match:** al llegar la ola de la comprobación, el par toma relleno, marco y sombra de acierto (`correct*`) o fallo (`wrong*`), en claro y oscuro.
- **D0201-5 · Sentence Builder:** sin la línea bajo la frase; la ola de las fichas al ganar se queda.

## 2026-12-12 — Fase 20: el Beom oficial en Rive, con un cuerpo vivo (D20-1…D20-9)

- **D20-1 · El arte.** Entra el de `beom-final-v3/` (fuera del repo desde D0235-2) por `rive svg`, sin retocarlo (Inkscape y Krita no hacen falta).
  - Se conservan los ids de la máquina de estados, así que la app no cambia.
  - Las envolturas `headDp`, `eyesDp` y `FX`, escaladas 16,39882 / 0,06098, mantienen válidas en dp las claves viejas de cabeza y ojos.
  - `eyesSleepy` es una copia de `Eyes_Shut`, porque el arte no trae ojos de sueño propios.
  - Se pierde el tinte en degradado del pelo (el SVG importado lo trae plano).
- **D20-2 · La cola: 5 huesos.** Una cadena FK (`tail1`…`tail5`) con desfase de 55 ms por tramo y amplitud que crece hacia la punta.
  - La llama tiene una `RotationConstraint` hacia el arte, así que apunta siempre hacia arriba.
  - `TailIdle` es un solo bucle de 10,8 s con ondas desiguales y un latigazo de la punta. Las capas de Rive se sustituyen y no se suman, y así no se ve el ciclo.
  - La deriva lenta dura 5400 ms (no 4700) para que el bucle cierre.
- **D20-3 · La cola reacciona en su propia capa.** La capa `Tail` tiene tres estados:
  - `TailIdle`;
  - `TailHappy`, con `correct`, `streak` y `levelUp`;
  - `TailDroop`, con `wrong`, que vuelve con `next`.
  
  Las animaciones del cuerpo ya no tocan la cola.
- **D20-4 · El reposo en capas independientes:** `Breath`, `HeadTilt`, `Weight`, `Ears` y `Blink`, cada una con su periodo (no múltiplos), para que nunca se repita igual.
- **D20-5 · El cuerpo no es rígido.**
  - `torso` gira desde la cadera (540, 1300) y lleva los brazos, la cabeza y el pecho. Las patas traseras y la cola quedan en el suelo.
  - Las patas delanteras son huesos: hombro, codo y muñeca.
  - Un `IKConstraint` (2 huesos) hacia `pawTargetL/R` mantiene las patas apoyadas mientras el torso se mueve, y una `RotationConstraint` deja las manos planas.
  - El `strength` vale 1 en las animaciones tranquilas y 0 cuando el brazo hace un gesto.
- **D20-6 · `lean` sobre `torso`.** El reposo (`Breath`, `Weight`) mueve `lean` y las reacciones mueven `torso`, así que se suman sin saltos. `Idle` devuelve `torso`, `squash` y las palmas a su sitio.
- **D20-7 · `flip` en el centro del cuerpo.** La voltereta de `Streak` gira sobre sí misma, no sobre los pies. El pico baja a −56 con un recogido de 0,86 para no salirse del artboard (la vieja ya se cortaba).
- **D20-8 · Reacciones rehechas con el rig nuevo (§9):**
  - `Correct`, `CorrectTail`, `Wrong`, `PointAtAnswer`, `Attention`, `Streak` y `LevelUp`;
  - en `SessionEnd` y `EndWin`, el saludo sube a 125–150°;
  - en `GlanceDal`/`GlanceTail`, patas apoyadas e inclinación hacia Dal;
  - `bristleHead` y `Wet_Body_Hang` siguen a `bristle` y `wetHead`.
  
  `Enter`, `Sleep`/`Wake`, Teacher, `EndLose`, `EndZero` y la racha 16 siguen con sus claves (revisadas en captura).
- **D20-9 · `FX` no sigue a la cabeza.** Polvo, chispas y brillos van en el marco del cuerpo. El polvo tiene ahora su pivote en los pies y los brillos en el centro de la cabeza.
- **Medidas** (OPPO, build `benchmark`, Macrobenchmark, CPU por fotograma P90/P99):
  - racha 15: 3,9 / 5,7 ms;
  - racha 16: 4,0 / 5,7 ms.
  
  El límite es 8,4 / 13,5. Se midió **sin** modo avión, porque CLAUDE.md no lo permite fuera de la PoC 2.
- **Tamaño:** `scene.riv` pasa de 312 KB a 1,29 MB (el arte vectorial nuevo).
- **Descartado:**
  - mallas o deformadores en el cuerpo: más coste y el arte no lo pide;
  - IK en las patas traseras: no se separan del suelo;
  - un `.riv` aparte para Beom: la app ya lo carga como artboard del mismo archivo.

### Fase 20C (2026-12-12) — Beom 3D: texturas sobre mallas con pesos (`design/beom-3d.md`)

- **D20-10 · El RML admite imágenes y mallas con pesos (Paso 1).** Los elementos son `ImageAsset`, `Image` > `Mesh` > `MeshVertex`/`ContourMeshVertex`, `Skin` > `Tendon` y `Weight`.
  - Los vértices van en px de la textura, con el centro como origen; `u`/`v` van de 0 a 1.
  - Los pesos se empaquetan igual que `beom3d_mallas.json`: 4 bytes, índice = tendón + 1 y valores que suman 255.
  - `Skin` y `Tendon` se escriben en px del rig: el marco se cancela.
  - Prueba: con `chest` a 6°, el cuello se dobla sin romperse.
- **D20-11 · Esqueleto de columna.** `hip` > `spine1` > `chest` > `neck` > `head` (0:16, ahora hueso) > `headTop`.
  - Nodos de contramarco (rotación −θ, posición R(−θ)(−P)) dejan a sus hijos en px del rig. Así siguen valiendo los ids y las claves de la cara, las palmas y los brazos D20.
  - Un hueso no tiene `y`: se quitaron las claves `y` de la cabeza.
  - Los brazos de goma cuelgan de `chest`; las orejas tienen dos huesos cada una y la cola siete.
- **D20-12 · La pata se ata en reposo.** El tendón de la pata usa el ángulo del antebrazo; la rotación relativa de la pata es 0.
- **D20-13 · Lo que queda vectorial:** agua, hollín, polvo, chispas, zzz, gotas y la llama. `Soot_Paw` y las piezas de brazo D20 se quitaron. `Dazed` y `Scared` son texturas fijas: los nodos de giro y de pupila quedan vacíos.
- **D20-14 · Animaciones (§6):**
  - **Idle** en capas de 4800 ms: cola de 7 huesos, columna en S, respiración en los huesos, orejas con la punta retrasada y parpadeo.
  - **Correct** en 960 ms, con hombro, codo y pata a 0 / 50 / 100 ms (§5.1).
  - **Wrong** en 1960 ms (susto, desinflado de abajo arriba, resorte de cabeza y señalar), después el vaivén de `PointAtAnswer`.
  - **EndWin:** baile de 2400 ms y reverencia.
  - **Think** (LookUp/Flat, tres toques) y **Sleep** (3400 ms) van en la capa Mode.
  - **Racha 16:**
    - las texturas `Run_A`/`Run_B` entran en el aire a los 450 ms de `Fire16In`;
    - la cadera baja 101 px para que la cabeza encaje en el cuello del dibujo, y la cola se refleja detrás;
    - la zancada de 300 ms va en una capa propia, `RunStride`, después de Fire;
    - `Soaked` devuelve el cuerpo sentado.
  - El resto conserva sus tiempos de D20 sobre el rig nuevo.
- **D20-16 · Las reglas del §5 en el resto de animaciones.**
  - Hay codo y pata de goma (§5.1, 50 / 100 ms) en todos los brazos que movían solo el hombro: StreakTail, LevelUpTail, SessionEnd, EndLose(+Tail), EndZero(+Tail), Enter, Wake y Answer.
  - Hay puntas de oreja con 60 ms de retraso (§5.3) en Attention, Streak, LevelUp, EnterTail, Wake, GlanceDal, Soaked y Fire16In.
  - Los valores salen de la curva del hombro o de la oreja con la fórmula del §5. Se escriben como claves lineales en los puntos donde la curva se aparta más de 1,5°.
  - Dos fallos heredados, por la IK activa:
    - el estiramiento de `Wake` y el gesto del brazo izquierdo de `Answer` no se veían; ahora la IK se apaga mientras duran;
    - `Wake` empezaba con los brazos cruzados de una postura de dormir antigua; ahora empieza en reposo.
- **D20-15 · Error heredado corregido:** `OverNone` (capa Overlay, la última) ponía `eyesHalf` a 0 en cada fotograma, así que los ojos de sueño nunca se veían. Se quitó esa clave. `ModeNone` pone a 0 los nuevos `eyesLookUp` y `mouthFlat`.
- **Memoria:**
  - `scene.riv` pasa de 1,29 MB a 2,86 MB; 2,4 MB son las 41 texturas PNG.
  - Decodificadas en RGBA ocupan unos 9,6 MB, dentro del presupuesto de unos 10 MB de `beom-3d.md`.
  - **Medido en el OPPO** (2026-12-12, build `benchmark`, sin modo avión, igual que D20):
    - **Fotograma** (Macrobenchmark, CPU por fotograma P50 / P90 / P99):
      - racha 15: 4,1 / 5,5 / 7,4 ms;
      - racha 16: 3,8 / 5,4 / 7,3 ms;
      - racha 16 clara: 4,1 / 5,5 / 7,1 ms.

      D20 daba 3,9 / 5,7 de P90 / P99. Sube algo, pero sigue dentro del límite de 8,4 / 13,5.
    - **Memoria** (`dumpsys meminfo`, 8 s después de abrir, comparada con el `scene.riv` de D20 en la misma app):
      - Graphics: racha 15, 106,5 MB frente a 95,9 MB (+10,6 MB, las texturas); racha 16, 97,8 MB frente a 95,9 MB;
      - TOTAL PSS: racha 15, 217,9 MB frente a 210,5 MB; racha 16, 197,8 MB frente a 205,6 MB.

      La diferencia queda dentro del ruido entre medidas, salvo las texturas en Graphics.
    - **Comprobado en el teléfono** con una captura: el runtime de Android dibuja las texturas y las mallas igual que el CLI.
- **Descartado:**
  - la pata en la barbilla en `Think`: el brazo chibi se queda corto unos 170 px y doblarlo más pliega la malla;
  - reescribir las claves densas del recorrido de `Run16`: la capa `RunStride` las tapa.

## 2026-12-12 — 0.20.0: Beom 3D (fase 20 y 20C) en la app

- **Versión** 0.20.0 (`versionCode` 18).
- **Lo que entra:**
  - **Fase 20 (D20-1…D20-9):** el Beom oficial en Rive, con un cuerpo vivo.
  - **Fase 20C (D20-10…D20-16):** las texturas 3D sobre mallas con pesos, las animaciones del §6 y las reglas del §5 en el resto.
  - El código de la app no cambia; solo cambia `games/scene.riv`.
- **Manifiesto unido:** sin `INTERNET` ni permisos nuevos frente a 0.19.0. `check_manifest` y `check_app_unchanged` pasan.
- **Firma:** la release va firmada con la misma clave (SHA-256 `b830e028…a551e`).
- **Instalación:** `install -r` sobre 0.19.0 con el OK del dueño. `firstInstallTime` sigue igual, así que los datos se conservan. La app abre `MainActivity` sin errores en el buffer `crash`.

## 2026-12-10 — 0.19.0: la fase 19 (Rive) en la app

- **Versión** 0.19.0 (`versionCode` 17). El nombre bajo el icono es `JustStudy한국어` (D19-28).
- **Lo que entra:**
  - **19B / 19B-2 (D19-21…D19-23):** el splash en Rive, 12 escenas y 1,7 s.
  - **19C-1 (D19-24):** la escena de Games en Rive.
  - **19C-2 (D19-25…D19-27):** la apertura (dormidos si la carga pasa de 300 ms, si no A8), los tres finales, pétalos y vaivén, y las 5 mejoras de juegos.
  - **19C-3 (D19-28):** el nombre de la app, la línea de Sentence Builder bajo la frase y el brillo de Word Match antes del resultado.
  - **19D (D19-29):** Beom en Teacher y la palabra en inglés en azul en el reverso de Flashcards.
- **Manifiesto unido:** sin `INTERNET` ni permisos nuevos frente a 0.18.1. `check_manifest` y `check_app_unchanged` pasan sin cambiar la referencia de la CI. La release va firmada con la misma clave que 0.18.1 (SHA-256 `b830e028…a551e`).
- **Ronda en la QA con el respaldo del dueño:**
  - el splash (varias escenas);
  - Games en oscuro y claro: apertura, racha 15 y 16, perder en 16 con A14 y volver a 3;
  - los faroles de Hangman y Word Recall;
  - Teacher con Beom y el reverso de Flashcards;
  - el nombre (`aapt`);
  - `netstats` de la app: sin tráfico (0 B).
  - Las aperturas rápidas, los tres finales y los 5 juegos se probaron el mismo día sobre este código (19C-2, 19C-3), en la actividad del benchmark.
- **Pendiente (de 0.18.1, sigue igual):** en claro, las «ㅋ» de A14 en `dusk-near`.

## 2026-12-10 — Fase 19D: Beom en Teacher y el azul del reverso de Flashcards (D19-29)

- **D19-29 · Así entran D19-2, D19-3 y D19-11 en la app:**
  - Beom es el artboard `Beom` del mismo `games/scene.riv`, su número `teacher`: 0 reposo, 1 escucha, 2 piensa y 3 responde.
  - Va de cuerpo entero, sin círculo, solo en la **última** pregunta. Está sentado sobre la esquina superior izquierda de su respuesta, en el hueco libre a la izquierda de la pregunta (esa burbuja ocupa como mucho el 80 % del ancho).
  - No ocupa sitio en la lista, así que no mueve nada, y nunca tapa texto. Mide 84 dp, con la figura de unos 57 dp, como en la vista previa.
  - *Piensa* sustituye a la línea «Thinking… N s», y TalkBack la sigue leyendo. *Escucha* sale mientras hay texto en el campo. *Responde* dura 3 s al llegar la respuesta.
  - Si Rive no arranca, Teacher se ve como antes.
- **Flashcards:** en el reverso, la traducción va en `BrandText`. El resto de la tarjeta no cambia.
- **Por qué así:** el hueco a la izquierda de tu pregunta siempre está libre, de modo que Beom no necesita subir por encima de la burbuja.

## 2026-12-10 — Fase 19C-3: nombre de la app y dos cierres de juegos (D19-28)

- **D19-28 · El nombre bajo el icono es `JustStudy한국어`**, todo junto (`app_name`). El título del splash («Just Study Korean», «by DERO») no cambia. La build QA y la de benchmark ya usaban el mismo `app_name`, sin nombre propio (se distinguen por el id), y ningún test ni captura usaba el nombre viejo.
- Sentence Builder: la línea de victoria va solo bajo la frase, de la primera ficha a la última. Word Match: el brillo de cada pareja acaba antes del resultado; en las últimas filas es más corto en vez de salir tarde. No cambió ninguna captura.

## 2026-12-10 — Fase 19C-2: apertura, fin de sesión, pétalos, vaivén y las 5 mejoras de juegos (D19-25…D19-27)

- **D19-25 · Faroles:** se quedan donde los puso la 19C-1 (a la derecha de Deung, bajo la luna, hasta 5). Si el dueño los quiere mover, será en otra fase.
- **D19-26 · Sin `configChanges="uiMode"`:** no se toca `MainActivity`. El tema de la app no se puede cambiar durante una sesión de juego, y el tema del sistema el dueño lo tiene siempre en oscuro.
- **D19-27 · Toda la escena de Games es una sola superficie Rive** (el artboard `Tall` de la 19A-4, 411 × 905 dp, FitWidth abajo), de la apertura al resumen. En el juego la superficie sube hasta que su escena (196 dp del diseño) queda arriba; en la apertura y el resumen llena la pantalla. Así no hay ningún salto entre Canvas y Rive. Mientras el `.riv` carga no se dibuja nada (la noche detrás del título); el Canvas solo vuelve si Rive no arranca.
  - **Apertura (D19-15, D19-20):** a los 300 ms se decide. Sesión lista antes → los personajes están fuera y entran con A8 cuando la escena se recoge (700 ms o un toque). Si no → aparecen dormidos y despiertan (`Wake`, 600 ms) en cuanto está lista. Nunca las dos. La escena aparece con un fundido de 240 ms en el momento de decidir, así que nadie salta a la vista dormido. La animación no espera a nada: la carga sigue igual. El título (y su texto para TalkBack) no cambia.
  - **Fin de sesión (D19-16):** `ending` 1 (≥ 60 % ganadas), 2 (menos) o 3 (0 rondas, *See you next time*) + `sessionEnd` a Beom y Deung; Dal orgulloso (`mood` 3) o se despide (`dal/bye`). `scene/full` 2: la escena crece 1,6× (artboard `Tall`). Las colas siguen en bucle mientras el resumen está abierto; *Play again* las devuelve al reposo. Textos, cifras, botones y faroles que suben (Compose) no cambian.
  - **Vuelve lo de 19C-1, ahora en Rive:** los 12 pétalos de la racha (`scene/petals`, mismas trayectorias, semilla, 1,3 s y momento que el Canvas) y el vaivén de los montes al cambiar de juego (`scene/backdrop/sway`: lejanos −6 dp, medios −12 dp, la torre −20 dp, 240 + 240 ms). Los faroles no se mecen: ya no cuelgan de la pagoda (D19-25).
  - **Las 5 mejoras (D19-12), en Compose, sin tocar la lógica:** Word Match (brillo por la línea de una pareja correcta y un anillo en cada extremo), Memory Flip (aterrizan en ola cada 60 ms; sombra de contacto nítida más una difusa que crece y se aleja de la luz al levantarse y se encoge antes de tocar la mesa, cálida al atardecer y fría de noche; 12 destellos por pareja), Hangul Builder (trazo de tinta bajo la sílaba), Korean Word Path (el trazo fallido se rebobina en rojo hasta la primera celda; tocar otra vez lo corta) y Sentence Builder (ola por las fichas y línea bajo la frase). A lo sumo 12 partículas a la vez (tope 32). Sin vibración. Con *Quitar animaciones*, el estado final directo.
  - **Medido en el OPPO** (modo avión, build `benchmark`, Macrobenchmark, `frameDurationCpuMs`, P90 / P99): Games 6,0 / 7,8 ms; racha 15 oscuro 5,6 / 7,6, claro 5,6 / 7,6; racha 16 oscuro 5,4 / 7,3, claro 5,1 / 7,4; apertura lenta (1 s) 5,4 / 7,8, rápida 5,8 / 8,1; resumen 5,4 / 7,7. Referencia: P90 ≤ 8,4 y P99 ≤ 13,5. **Memoria** (PSS a los 10 s): racha 16 146–158 MB (19C-1: 132–141; la superficie ahora es de pantalla completa), Canvas 91–94 MB, apertura 173 MB, resumen 143 MB. **Temperatura** de la piel a los 10 min con racha 16: 31,1 °C al empezar (venía de los benchmarks) y 29,7 °C al final (CPU 49,8 → 37,5 °C, batería 28,9 → 28,0 °C), lejos del corte de 45 °C.
  - **Capturas:** solo cambia `games_memory_flip.png` (la sombra de contacto de las cartas). Las de la escena siguen probando el Canvas.
  - **Alternativas descartadas:** dos superficies (`Scene` en el juego y `Tall` en la apertura y el resumen): el cambio de una a otra se ve. Cambiar el alto de la superficie al acabar la apertura: un `TextureView` que cambia de tamaño puede dejar un fotograma vacío. Decidir la apertura en el instante 0: no se sabe aún si la carga será lenta.

## 2026-12-10 — Fase 19C-1: la escena de Games en Rive (D19-24)

- **D19-24 · La escena de arriba del tablero se dibuja con Rive** (`assets/games/scene.riv`, 308 189 bytes, compilado de `design/rive/beom/`, artboard `Scene`). `StageDirector` sigue decidiendo qué pasa y Rive solo dibuja: `RiveStage.kt` traduce cada evento a escrituras en el view model (`riveInputs`, `riveStreak`, `riveLanterns`). El `.riv` no lleva lógica de juego.
  - **Eventos nuevos del director:** `Stage16` (la racha llega a 16: carrera hacia la ciudad mientras dure) y `StreakLostBig` (se pierde con 16 o más). El director guarda `run16` y `wet` (mojado hasta que la racha vuelve a 3). Antes de 16 todo sigue igual. `streakEvents` decide lo mismo que antes y añade esos dos.
  - **Orden del apagado:** primero el disparador (`fire/lost`, o con 16+ `fire/lostBig` + `deung/lostBig` + `beom/lost`), después la racha a 0.
  - **Qué recibe cada evento:** acierto de pieza → `deung/correct`; ronda ganada → `beom/correct` + `deung/correct`; ronda perdida → `beom/wrong` + `deung/wrong`; racha 5 y cada 10 → `beom/streak`; A14 → `dal/laugh` + `beom/glance` + `deung/defend` (la cola sigue en la ronda siguiente, la corta `dal/settle` del siguiente acierto o racha); dedo → `beom/attention`, `deung/attention` y `beom/look`; pausa → Dal dormido; último cuarto del reloj → Dal nervioso.
  - **Tema:** la app escribe en la instancia global `Palette` los colores de `Night` o de `PaletteDusk`. La escena cambia de paleta sin recargarse (lo comprueba la prueba en el OPPO). Si el cambio viene del tema del sistema, Android relanza la actividad (ya pasaba con toda la app, sin `configChanges`) y la escena vuelve a cargar.
  - **Quitar animaciones:** sin gestos. Tras cada cambio la máquina avanza una vez 400 ms y se dibuja un solo fotograma. A14 usa `LaughStill`.
  - **Respaldo:** si Rive no arranca o el `.riv` falla, se dibuja la escena Canvas de siempre. La apertura y el fin de sesión siguen en Canvas hasta 19C-2. Las capturas Roborazzi (que prueban el Canvas) no cambiaron.
  - **Añadidos al `.riv`, sin rediseñar:** `beom/look` (los ojos siguen al dedo, ±2 dp), y en `Scene` la cuerda y de 3 a 5 faroles (`lanterns`, `l1…l5/lit`, `l1…l5/last`; Word Recall usa hasta 5). Van a la derecha de Deung, bajo la luna: en el sitio de la vista previa los tapaba Beom, y en Hangman son las vidas. El reloj de la luna se dibuja encima con Compose, igual que antes.
  - **Medido en el OPPO** (modo avión, build `benchmark`, Macrobenchmark, `frameDurationCpuMs`): Games (`gamesFrames`) P90 5,8 / P99 7,9 ms; fogata 15 oscuro 5,5 / 7,4, claro 5,4 / 7,3; carrera 16 oscuro 5,0 / 7,2, claro 5,2 / 7,4. El Canvas de antes a 16: 9,0 / 10,3. Referencia: P90 ≤ 8,4 y P99 ≤ 13,5. Rive dibuja en su propio hilo, así que el hilo de la UI trabaja menos. **Memoria** (PSS a los 10 s, racha 16): 132–141 MB con Rive frente a 96–99 MB con Canvas (+~36 MB: nativa +14, gráficos +12). **Temperatura de la piel** a los 10 min con racha 16: 27,2 °C al empezar y 27,3 °C al final (CPU ~34 °C, batería 24,8 → 25,5 °C), lejos del corte de 45 °C.
  - **Alternativas descartadas:** un `TextureView` de Rive por farol (5 superficies más); dejar los faroles en el sitio de la vista previa (Beom los tapa).

## 2026-12-10 — Fase 19B-2: sin la escena del río y splash de 1,7 s (D19-22, D19-23)

- **D19-22 · Se quita `photo_05`** (el arroyo Cheonggyecheon): al dueño no le quedó bien. Quedan **12 escenas**: `flash1–3`, `photo_01–04` y `photo_06–10`, sin renumerar. Fuera de la app (`.riv`), de `design/rive/splash/` (`.rml`, `.svg` y su función en `art/scenes.py`; `rive . --verify`: 0 errores) y de `design/splash.md` §5. `RiveSplashTest` espera 12 y pasa en el OPPO. Los 12 `.riv` pesan 1 899 704 bytes; APK release 37,3 → 37,2 MB.
- **D19-23 · El splash dura 1,7 s** (`TotalMs` 1700). El fundido sigue durando ~270 ms y empieza a 1 430 ms; el título y «by DERO» entran a los mismos milisegundos que antes (75–480 y 180–520 ms). El toque y *Quitar animaciones* (último fotograma de la entrada de 1,5 s) no cambian. Ninguna captura cambió.
  - **Medido en el OPPO** (app QA, modo avión): de la entrada de 1,5 s se ven **~1,14 s antes del fundido** (1,09–1,16 s en las 12 escenas, 3 veces cada una), frente a ~0,94 s con 1,5 s (calculado: 200 ms menos; la estimación de 19B era ~0,86 s). Arranque en frío alternando con la versión de 1,5 s (18 cada una): mediana **~438 → ~437 ms**, sin cambio.

## 2026-12-10 — Fase 19B: el splash en Rive (D19-21)

- **D19-21 · El splash dibuja las 13 escenas de Rive** (`app/src/main/assets/splash/<escena>.riv`, una por archivo, compiladas con `rive --publish`: sin scripts, así que no se firma ni se sube nada). Todo lo demás no cambia: escena al azar, 1,5 s, título y «by DERO» en Compose, fundido desde 0,82, el toque la cierra. Una escena rota se salta; si ninguna carga, `night` con el texto. Con *Quitar animaciones*, el último fotograma de la entrada, fijo. Si el runtime de Rive no arranca, el respaldo son las SVG `flash1–3` con el código de antes.
  - **Cómo:** `app.rive:rive-android` 11.17.2 (la más reciente), solo en `:app`. La app llama a `Rive.init` (el AAR quita su inicializador) y la escena se carga en segundo plano desde `MainActivity.onCreate` (`SplashPreload`): así llega ~130 ms antes que cargándola desde el propio splash. El worker de Rive responde por el hilo principal, de modo que la escena aparece cuando ese hilo queda libre tras el primer fotograma (en la QA, ~+370 ms); la entrada de 1,5 s se ve hasta el fundido de 1,23 s, como pasaba con el paralaje de las SVG.
  - **Medido en el OPPO** (app QA, modo avión, con el respaldo del dueño):
    - Arranque en frío, A/B intercalado (18 arranques cada uno): mediana **432 → 436 ms (+0,9 %)**. Build tipo release con R8 (`benchmark`): 140–154 ms, arranca y pinta el splash.
    - Fotogramas del splash (0,3–1,5 s, 3 tandas por escena, las 13 forzadas): P50 5–6 ms (antes 11–18), **P90 28–40 ms** (antes 32–69), **P99 200–250 ms** (igual que antes: es la primera composición del Dashboard debajo, no la escena).
    - Memoria (PSS a ~1 s, 7 arranques): **~262 MB después** (260–282), frente a 250–508 MB antes (las capas grabadas de las SVG). Menos y más estable.
    - APK release: **27,4 → 37,3 MB** (+9,9 MB: `librive-android.so` 6,5 MB + `libc++_shared.so` 1,3 MB + los `.riv`, 2,2 MB).
    - Manifiesto unido: sin `INTERNET` ni permisos nuevos; el proveedor de Rive no se exporta y se quita solo.
  - **Fuera de la app:** photo_11; `assets/splash/photo_01–11.svg` y `drawable-nodpi/splash_photo_01–11.webp` (ilustraciones planas antiguas, no fotos, ya sin uso); `tools/design/splash_scenes.py` y `splash_vector_private.py` (no generan nada que use la app; quedan en el Mac del dueño, en `qa/private/old-splash/`, fuera de git). `.gitignore`: fuera las líneas de escenas y scripts; `picsIcons/` sigue ignorada salvo el logo `icono.png`, que entra (decisión del dueño). La imagen del Dashboard ya estaba en git.
  - **Pruebas:** las capturas de Roborazzi siguen con las SVG (`SplashContent` sin Rive): ninguna cambia. Nueva instrumentada `RiveSplashTest` (OPPO): cargan las 13 y se saltan una rota y una que falta.

## 2026-12-10 — Fase 19A-5: el splash escena por escena (D19-17…D19-20)
- **D19-17.** Los proyectos Rive de todas las escenas del splash van a git en `design/rive/splash/` (`art/scenes.py` + `.rml`/`.svg`). Las fotos de referencia de `picsIcons/` nunca suben, ni nada que las contenga (comparaciones, recortes): van a `design/rive/private/out/` (ignorada). Todo vectorial, sin imágenes incrustadas (comprobado: ningún `.rml` tiene `Image`/`ImageAsset`). Las personas, siempre siluetas sin cara.
- **D19-18.** Fuera photo_11 (su foto se borró). Las 10 fotos que quedan son photo_01…photo_10; el splash queda en **13 escenas**: flash1–3 y photo_01–10. Quitar photo_11 de la app es de 19B.
- **D19-19.** Todo lo que se ve en la app va a git (escenas, animaciones, iconos, imagen del Dashboard); solo las fotos del dueño (`picsIcons/IMG*`) se quedan fuera. En 19A-5 solo entran los proyectos Rive; los recursos de la app se designoran en 19B tras comprobar que ninguno contiene una foto.
- **D19-20.** Apertura de Games: si la carga pasa de ~300 ms, los personajes empiezan dormidos y despiertan; si no, A8. Nunca las dos.

## 2026-12-10 — Fase 19A-4: ciudad sin velo, carrera de la etapa 16, apertura y fin de sesión en Rive (D19-13…D19-16)
**Decisión** (el dueño, sobre la ronda 19A-3 de la PR #138):
- **D19-13 · La ciudad no lleva velo de luz.** Se quita la capa de brillo que cubría la ciudad y chocaba con la luna. Se quedan las ventanas amarillas, las balizas y la luz de la torre.
- **D19-14 · En la etapa 16 Beom corre más rápido y desesperado**, hacia la ciudad (se aleja, con perspectiva) y vuelve.
- **D19-15 · La apertura de Games se hace en Rive:** la carga (despertar) y la entrada A8, vistas en la pantalla completa.
- **D19-16 · El fin de sesión se hace en Rive:** A10 y el resumen con 0 rondas (*See you next time*), vistos en la pantalla completa.
**Por qué:** el velo ensuciaba la luna; la carrera de 19A-3 se leía lenta; la apertura y el fin se juzgan mejor en la pantalla entera que en el escenario.
**Descartado:** mantener el halo de la ciudad con menos opacidad; dejar la apertura y el fin en Compose.

## 2026-12-09 — Fase 19A-3: ojos, expresiones, colas largas, Namsan, Teacher y juegos (D19-7…D19-12)
**Decisión** (el dueño, sobre la ronda 19A-2 de la PR #138):
- **D19-7 · Beom conserva los ojos actuales de la app** (`Beom.kt`, `drawEye`). No a las opciones A, B ni C. Las expresiones de 19A-2 se rehacen con esos ojos: párpados, cejas, pupilas y forma del ojo.
- **D19-8 · Deung también tiene expresiones**, con el mismo estilo de ojos.
- **D19-9 · Animaciones más largas:** cada evento tiene una entrada que se lee en ~1 s y una cola viva hasta el siguiente evento o ~4–6 s, y luego vuelve al reposo. Un evento nuevo corta la cola sin saltos. No alarga la ronda ni bloquea toques. «Quitar animaciones» sigue mostrando el mismo fotograma fijo.
- **D19-10 · La casa estática de la derecha pasa a ser la N Seoul Tower (Namsan)** con Seúl detrás.
- **D19-11 · Beom en Teacher va de cuerpo entero y sin círculo**, sobre la última respuesta y sin tapar nunca texto.
- **D19-12 · Entran las 5 mejoras de juegos** (`docs/poc/10-visual.md` §7.4). En Memory Flip la sombra de la carta tiene que parecer real.
**Por qué:** los ojos de la app ya son de Beom y el dueño no quiere cambiarlos; las animaciones de 19A-2 se acababan demasiado pronto; Namsan sitúa la escena en Seúl.
**Descartado:** las tres opciones de ojos de 19A-2 y las animaciones de una sola pasada.

## 2026-12-09 — Fase 19A: qué se queda de la propuesta visual (D19-1…D19-6)
**Decisión** (el dueño, sobre `docs/poc/10-visual.md` y la PR #138):
- **D19-1 · Se queda el diseño actual.** No cambian el Dashboard, los botones y sus colores, la tipografía, el logo ni el resto de pantallas. **No** al verde jade, **no** a Pretendard, **no** a ninguno de los 5 logos y **no** a los prototipos de Rive del Quiz, la tarjeta y el anillo de la meta.
- **D19-2 · Flashcards:** solo entra la palabra en inglés del reverso **en azul**, el `BrandText` que ya tiene la app: claro `#0D5CC9` sobre la tarjeta `#FFFFFF` da **6,2:1**, y oscuro `#8AB8FF` sobre `#1E203B` da **7,8:1**. Los dos pasan AA. El resto de la tarjeta no cambia. Se aplica en la fase 19D.
- **D19-3 · Teacher:** entra **Beom** (Rive) en la pantalla, con el diseño actual de Teacher. Se aplica en la fase 19D.
- **D19-4 · Rive solo para:** el splash, los personajes de Games (Beom, Deung y Dal), la fogata de la racha, la carga de Games y Beom en Teacher.
- **D19-5 · Escenas privadas del splash:** nunca a git y **nunca públicas**. Solo pueden subirse al espacio de trabajo privado del dueño en Rive si hace falta para exportar sin marca; nunca a la Community, ni con enlace para compartir, ni como recursos en el CDN de Rive. Las fotos de `picsIcons/` nunca se suben a ningún sitio.
- **D19-6 · El teléfono no vibra nunca:** cualquier fallo o susto es solo animación.
**Por qué:** el dueño prefiere su diseño actual; Rive se reserva para lo que Compose no hace bien (personajes y escenas), y el coste de +7,8 MB del runtime (PoC 10) se paga solo por eso.
**Descartado:** el resto de la propuesta 19A (sistema de diseño, maquetas, logos, Pretendard y los 3 prototipos de la interfaz); sus PNG y GIF se quedan como referencia en `qa/inbox/fase-19/out/`, fuera de git.

## 2026-12-06 — Fase 18 cerrada: Gemini Nano se queda
**Decisión (el dueño, opción 1 de `docs/poc/9-gemma4.md`):** no se integra Gemma 4. Nano sigue siendo el modelo de la app y la fase 18 se cierra.
**Por qué:** ningún modelo cumple todos los límites del plan. E4B mejora el juez (19/20 frente a 14/20) y los ejemplos, pero usa 3,4–4,8 GB de PSS (límite 1,2 GB) y el juez tarda p90 3,0 s en GPU (plazo 2 s). E2B en GPU cabe en los plazos pero no mejora el juez y usa 2,8 GB.
**Queda:** `tools/aibench` en el repo (fuera de `:app`, comprobado en CI) por si hay otra ronda. Los modelos se borraron del Mac y del teléfono; `com.dero.aibench` desinstalado.

## 2026-12-06 — Fase 18: banco de Gemma 4 fuera de la app (D18-1…D18-6)
**Decisión** (`docs/FASE_18_PLAN.md`, sobre la evaluación del dueño del 2026-12-05). La app no cambia: ni código, ni dependencias, ni manifiesto, ni versión. Gemini Nano sigue siendo su modelo.
- **D18-1** Solo se miden los tres usos flojos de Nano: Teacher (1 de 4 válidas), el juez (5 de 5 rechazadas) y los ejemplos en coreano (78 % frente al 90 %). Nada de lo que hacen las reglas.
- **D18-2** Candidatos: Gemma 4 E2B y E4B en LiteRT-LM (`.litertlm`). Qwen3 4B y Gemma 3n no entran, salvo que Gemma 4 no corra en el OPPO.
- **D18-3** El banco es una app aparte, `tools/aibench` (`com.dero.aibench`), sin `INTERNET`. LiteRT-LM solo está en ese módulo; `:app` no depende de él y su manifiesto unido queda idéntico.
- **D18-4** El dueño descarga los modelos en su Mac desde Hugging Face (litert-community) y acepta allí la licencia de Gemma. Se guardan en `JustStudyApp/models/` (gitignored), nunca en Descargas. Code los pasa al teléfono con `adb push` archivo a archivo, con la ruta exacta comprobada y no vacía, a la carpeta privada de `com.dero.aibench`.
- **D18-5** Los prompts se copian de `:core:korean/ai` (Teacher, juez, ejemplos) sin cambiarlos. Los datos de prueba los inventa Code: nunca texto de las notas del dueño.
- **D18-6** Al terminar se desinstala `com.dero.aibench` (con sus modelos) y se comprueba el espacio libre. Ningún ajuste del teléfono cambia.
**Por qué:** saber si Gemma 4 mejora claramente esos tres usos (criterios en el plan, §1) antes de pensar en integrarlo detrás de `NanoGate`. No se integra nada en esta fase.

## 2026-12-06 — 0.18.1: sin «Replace with a New Version», fogata azul más viva y la ㅋ en claro pendiente
**Decisión (el dueño, tras la ronda de 0.18.0):**
- **15.2 no se hace** y `JSK_PDFs` no se toca; los WW1 son intocables, también en el futuro.
- **15.3 se quita entero** (botón, `replaceWithNewVersion` y sus pruebas): los documentos de Library se quedan como estaban antes de la fase 15.
- **Fogata azul (modo claro) más chillante y animada:** `fire-blue-out` `#2F7CF6`, `fire-blue-mid` `#5EC8FF`, `fire-blue-core` `#EAFBFF`, `fire-blue-ember` `#6FD0FF`; halo al 40 % (antes 25 %) y parpadeo 0,84…1,16 (antes 0,9…1,1). En oscuro no cambia nada.
- Aprobados tal cual: texto `#3A2430` en el atardecer, iconos oscuros en la barra de estado y la posición de las nubes.
- **Pendiente para la próxima versión (no ahora):** en claro, las «ㅋ» de A14 en `dusk-near` `#6F4B5C` (hoy salen pálidas sobre el cielo rosa).
- Antes de usar el teléfono en un PR marcado 📱 NO, avisar al dueño.

## 2026-12-05 — Plantilla de notas v6: la traducción es obligatoria (plan 0.18.0, 15.1)
**Decisión:** todo ejemplo coreano lleva su traducción al inglés (`frase = traducción`, o `Translation: …` en la línea siguiente). Lo dicen `docs/NOTES_TEMPLATE.md` (§2, §3 y *Consejos*) y la introducción de la plantilla. El lector no cambia: una frase sin traducción se sigue leyendo como hoy.
**Por qué:** sin traducción, la frase no entra en Games, Listening Lab, Speak It ni en las preguntas de frases.
**Archivos:** solo cambia una frase de la introducción (los ejemplos de la plantilla ya traían todos su traducción).
- `app/src/main/assets/Korean_Notes_Template.docx`: sha256 `d0457f9a5792b62390aa4d9872bcde9226791f38f6ccdeb17054fb7a09c267cb` (`NotesTemplateAssetTest`).
- `tools/fixtures/Korean_Notes_Template.pdf` (LibreOffice 26.8 en el Mac, con Noto Sans CJK SC para el coreano, como la v5): sha256 `5791c8f09e1f24d9b662417207e8ed8dbf1144ca9267e88c92575b86c3af56d7`. Sigue con 2 páginas; su `pages.json` se sacó con MuPDF en el OPPO (`TemplatePagesDump`) y solo cambia la introducción.
- `KoreanNotesTemplateTest`: todos los ejemplos de la plantilla tienen traducción y la introducción la pide.

## 2026-12-01 — Fase 14: Notes en BETA y varias canciones a la vez (D14-1…D14-9)
**Origen:** plan en `docs/FASE_14_PLAN.md`; diseño en `design/notes.md` (pantallas) y la sección 5 del plan (Music Study). Mandan sobre las demás fichas donde las contradigan. Va **antes** de la fase 13, que no cambia: Notes es un documento más.
**Decisiones del dueño (2026-12-01):**
- **D14-1:** **Notes va en BETA.** Una nota aceptada es **tuya**: se escribe en un único documento **Notes** de Library, con el formato de la plantilla y **una nota por página**. Desde ahí llega a Flashcards (mazo **Notes**), Games, Grammar, Grammar Lab, Teacher y Quiz por el camino de siempre.
- **D14-2:** **primero las reglas:** deciden el tipo (Word / Sentence / Grammar) y si ya lo tienes. Nano solo propone, **en inglés**: Meaning o Translation, Context y Explanation. Si las reglas no deciden el tipo, Nano elige entre los tres (enum validado). Tú siempre puedes cambiarlo.
- **D14-3:** **nada de Nano se guarda sin que tú lo aceptes (Keep) o lo edites, campo a campo.** Una vez aceptado es tuyo y no lleva AiMark, como en D12-7.
- **D14-4:** **Nano no escribe coreano.** Los ejemplos salen de tus notas (los marcas tú) o los escribes tú. La fase 13 podrá añadir ejemplos verificados, con la marca *AI (Claude)*.
- **D14-5:** **el respaldo `.jsbackup.zip` v1 no cambia y no hay migración.** Las notas viajan en el respaldo como un documento normal (fila + PDF + extraído). Sin tablas nuevas.
- **D14-6:** **Music Study acepta varios archivos a la vez** (.txt y PDF, hasta 20). Library ya lo hacía.
- **D14-7:** sin `INTERNET`, sin permisos nuevos y sin dependencias nuevas. El PDF se escribe con `android.graphics.pdf.PdfDocument`, del sistema.
- **D14-8:** **el texto de las notas nunca va a git, a los logs ni a las pruebas.** Las pruebas usan palabras y reglas comunes que inventa Code, nunca de las notas del dueño.
- **D14-9:** **hasta 10 notas por vez**, separadas por una línea en blanco. Cada nota se revisa por separado. **Add** guarda las que están listas con **una sola** escritura del PDF y **un solo** reprocesado.

## 2026-11-28 — Fase 12: Music Study en BETA (D12-1…D12-8)
**Origen:** PoC 7 (`docs/poc/7-music.md`). Plan en `docs/FASE_12_PLAN.md`; diseño en `design/music.md` (manda sobre las demás fichas donde las contradiga).
**Decisiones del dueño (2026-11-27/28):**
- **D12-1:** **Music Study va en BETA y es independiente.** No toca Library, Quiz, Teacher, Games, Grammar ni el Dashboard. Las letras **no** son notas: no entran en Library, ni en la búsqueda de Teacher, ni en Games ni en el Quiz. El tiempo aquí no cuenta como estudio (D11-2).
- **D12-2:** las explicaciones van **solo en inglés**. La letra puede mezclar coreano e inglés, y esa mezcla es parte central de la función.
- **D12-3** *(sustituida por D0212-6, 2026-12-21: ahora van en el respaldo)*: las canciones, sus líneas, los análisis y el origen de las palabras guardadas quedan **fuera del respaldo**: son tablas solo del teléfono, como Games, y se pierden al desinstalar.
- **D12-4:** **prompts v3 de la PoC 7.** Explain va **sin ejemplos coreanos del modelo** (los ejemplos salen de tus notas; si no hay, ninguno). *Other readings* **no se muestra**.
- **D12-5:** Translation lleva la etiqueta **«AI translation · may be wrong»**. Tu traducción por línea es tuya: sin AiMark.
- **D12-6:** forma base, partícula y terminación las dan **las reglas** (Lookup, ya corregido en #80; EndingMatch). Nano solo explica en inglés.
- **D12-7:** **una palabra de una canción solo pasa a tus tarjetas si tú confirmas o corriges su significado**, en el mazo propio **Songs**. Lo que no confirmas nunca se guarda como tuyo.
- **D12-8:** sin búsqueda, sin APIs, sin streaming, sin compartir y sin OCR. **Ninguna letra en git, en los logs ni en las pruebas:** los textos de prueba los inventa Code (originales, nunca de canciones reales).
- **D12-9** (2026-11-28): **sin detector de romanización;** el dueño limpia la letra antes de guardarla. Nada de romanizador ni lista de palabras, ni en las pruebas. El editor solo edita, parte, une y borra líneas a mano.

## 2026-11-28 — Music Study aprobado (PoC 7)
**Decisión del dueño:** Music Study entra en **BETA** como función independiente (no toca Library, Quiz, Teacher, Games ni el respaldo; canciones y análisis fuera del respaldo, como Games). Explicaciones solo en inglés; letra en coreano e inglés. Forma base, partícula y patrón por reglas (Lookup corregido en #80, EndingMatch); Nano solo explica. Vocabulario: si la palabra está en tus notas se enlaza; si no, el significado de Nano solo se guarda si lo confirmas o corriges (mazo «Songs»).
- **Sin ejemplos coreanos del modelo:** Explain usa ejemplos de tus notas; si no hay, ninguno (78 % correctos frente al 90 % pedido).
- **Prompts v3** (texto entre comillas, objetivo separado del contexto, partes coreano/inglés, sin facts de «grammar point», sin saludos).
- **Translation con la etiqueta «AI translation · may be wrong»:** 30/40 útil con fuentes; la v5 (facts de tipo de oración y sujeto/objeto) no llegó a 34/40.
- **Naver Dictionary bloqueado** por la extensión de Chrome («safety restrictions»): sustituido por 한국어기초사전 (krdict) y 표준국어대사전 como fuentes de diccionario.
**Por qué** (`docs/poc/7-music.md`): Interpretation útil 95 % (100 % en las mezcladas), 0 % de contexto o intención inventados, p90 ≤ 5 s y 0 BUSY en el OPPO; los fallos de traducción (sujeto invertido, descripción leída como orden) no los puede ver el usuario, por eso la etiqueta.
**Descartado:** «solo lector sin interpretación» (Interpretation cumple de sobra) y ejemplos coreanos del modelo.

## 2026-11-27 — Games: la referencia del macrobenchmark pasa a P90 8,4 ms y P99 13,5 ms
**Decisión:** la condición de Games (`FASE_11_PLAN.md` §4 PR 10 y 11, §5) pasa a ser **no empeorar la referencia del 2026-11-27 en el OPPO: P90 8,4 ms y P99 13,5 ms en el flujo de Games** (`StartupBenchmark#gamesFrames`: abrir, pausar, reanudar, terminar y volver). Sustituye a «P90 ≤ 8 ms y P99 ≤ 12 ms». La rama `fix/games-scene-perf` se cierra sin cambios.
**Por qué** (medido en el OPPO el 2026-11-27, build benchmark, mismos datos):
- **La escena no es la causa.** Con el código de hoy: P90 8,0–8,4 / P99 12,8–13,5. Sin Beom ni Deung: P90 8,1–8,2. Sin las capas de fondo (cielo, montañas, niebla…): P90 8,0–8,2. Las dos diferencias quedan dentro del ruido (≤ 0,2 ms).
- **Las transiciones sí.** Sin la escena entera, P90 sube a 9,0–9,3 y P99 a 37–40: sus fotogramas continuos son baratos y bajan el percentil; los que pasan de 8 ms son los de la apertura, la hoja de pausa, el resumen y la vuelta.
- **Los 6,4 ms de la fase 8 no se repiten con el mismo código.** El commit anterior a la escena nueva (988f04d^, la escena de la fase 8) da hoy P90 8,9–9,4 / P99 17,6–18,5, y el de después de F2 (84eedfc) P90 8,2–8,4 / P99 13,2–14,1: la escena nueva mejoró la cifra; lo que cambió desde la fase 8 es el teléfono o las herramientas, no el código.
**Descartado:** bajar la escena a ≤ 8 ms (no mueve el P90) y perfilar las transiciones con `trace_processor` (habría que descargarlo; el dueño eligió la opción 1).

## 2026-11-23 — `gen_room_entities.py` ya no se ejecuta; `JustStudyDatabase.kt` se edita a mano
**Decisión:** `tools/data/gen_room_entities.py` ya no se puede ejecutar: leía el `models.py` del proyecto web, que ya no está en el Mac. Desde la v6 (fase 11, PR 2), `JustStudyDatabase.kt` se edita a mano **siguiendo el formato que escribía el script** (la cabecera, las entidades de la web y, detrás, las tablas solo del teléfono; un `abstract fun …Dao()` por tabla). `APP_TABLES` y `DB_VERSION` del script se mantienen al día **solo como referencia**.
**Por qué:** el dueño desinstaló el proyecto web (2026-11-23). Las 18 tablas del respaldo no cambian (`BackupSchema.kt` sigue igual), así que lo que el script generaba de la web ya no se mueve; solo crecen las tablas del teléfono, que siempre fueron a mano (`db/*Tables.kt`).
**Descartado:** volver a bajar el repo web de GitHub para ejecutar el script (solo se consulta si el dueño lo pide).

## 2026-11-23 — Fase 11: palabra única (H-03) y funciones de estudio en BETA (D11-1…D11-8)
**Origen:** `docs/AUDIT_2.md` (H-03) y `docs/PLAN_FUNCIONES_ESTUDIO.md`. Plan en `docs/FASE_11_PLAN.md` (manda sobre el plan largo); diseño en `design/beta.md`.
**Decisiones del dueño (2026-11-23):**
- **D11-1:** **«Dominada»** (*Learned*) significa lo mismo en toda la app: una tarjeta con `interval_hours ≥ 504` (21 días) y sin *Again* en sus últimas 5 valoraciones, **o** una racha de juegos ≥ 3 en ≥ 2 días distintos. **«Difícil»**: ≥ 3 *Again* en las últimas 10 valoraciones, **o** `wrong > correct` en juegos, **o** el último intento de Quiz de esa palabra fallido. Las cifras de *Learned* van a bajar: es lo esperado.
- **D11-2:** **no se hace B2:** el tiempo en las pantallas BETA (Listening Lab, Grammar Lab, My Mistakes y Reader) **no** cuenta para racha, calendario ni *Study time*. Lo que lanzan esas pantallas en otras partes (un quiz, un mazo) cuenta como siempre.
- **D11-3:** **no se hace B4** (no hay Journal). `NanoGate` no se toca, salvo para añadir el uso `SentenceExplain` (B5) del Reader.
- **D11-4:** **entran** F2 sin pista de memoria; F3; F4; F5 sin resumen semanal; F7 (los 4 juegos); F8; y F1 solo como recordatorio, **al final**. **No entran:** F6 (Journal), F9 (Situations), F10 (Goals y Exam), el widget de F1 ni la pista de memoria de F2.
- **D11-5:** Listening Lab, Grammar Lab, My Mistakes y Reader viven en una pantalla **BETA**, que se abre desde More. La barra inferior no cambia. Library, Dashboard, Quiz y las demás pantallas no se tocan, salvo lo que nombra la sección 2 del plan.
- **D11-6:** **micrófono (amplía D9-1):** también en el shadowing de Listening Lab y en el juego Speak It, con las mismas condiciones: se pide al tocar; nunca se guardan ni el audio ni lo dicho; nada va a los logs. **No es un permiso nuevo.**
- **D11-7:** **recordatorio sin `RECEIVE_BOOT_COMPLETED`:** tras reiniciar el teléfono, basta con abrir la app una vez para que el recordatorio vuelva. Sin permisos nuevos. El teléfono no vibra (canal sin vibración).
- **D11-8:** Speak It **no** cuenta para «mastered» de Games: solo suma `seen` (D9-6, sin nota).

## 2026-11-15 — Fase 10: pulido, oscuro legible, Games con personajes y pantallas de carga vectoriales (D10-1…D10-4)
**Origen:** `docs/AUDIT_2.md` y la ronda 2 de QA. Plan en `docs/FASE_10_PLAN.md`; diseño en `design/polish.md`, `design/quiz.md` (E), `design/games-characters.md`, `design/splash.md` y `design/tokens.json` v2.
**Decisiones del dueño (2026-11-15):**
- **D10-1:** rellenos y bordes de acierto, fallo y aviso con **valores propios en oscuro**, válidos en todo lo que usa el token. Sustituye, **solo para esos tokens**, a «los colores son los de la web» (2026-11-12, *Contraste*). El fondo y los azules no cambian. Por qué: en oscuro el valor de «Your answer» salía a 1,01–1,06:1 sobre el relleno pálido (H-01).
- **D10-2:** Games con reparto **Beom (tigre blanco), Deung (farolito) y Dal (luna)**, solo con los colores del grupo `games` de `tokens.json`.
- **D10-4:** pantallas de carga como **SVG en `assets/splash/`** dibujados con `Canvas`; las 11 escenas hechas de tus fotos quedan **fuera de git** (`.gitignore`: `photo_*.svg`, `splash_vector_private.py`). Sin dependencias. Cierra H-02 y el anexo C de la auditoría.
**Confirmadas por el dueño el 2026-11-15 («confirmo todo»):** D10-3 y D10-5 (más abajo, como se propusieron). Además: el borde claro de `correct-deco` (2,09:1 sobre blanco) **se deja como está**; `ContrastTest` lo guarda ignorado con el número.
**Propuestas (ya confirmadas):**
- **D10-3:** la voz coreana del teléfono dice la palabra al final de cada ronda de Games, con un ajuste para apagarla (D8-5 sigue: sin efectos de sonido; sin permisos nuevos). Confirmada; se vuelve a mirar al aprobar el PR F3.
- **D10-5:** `kotlinx-coroutines-test` solo en `testImplementation` (`AUDIT_2.md` §8.1). Sin el sí, el PR B se hace sin B1–B2.

## 2026-11-14 — Fase 9: práctica hablada sin calificar (D9-1, D9-2, D9-3, D9-6)
**Decisiones del dueño** (tras la PoC 4, `docs/poc/4-speech.md`: ningún motor llega al 85 %):
- **D9-1:** **sí a `RECORD_AUDIO`** (2026-11-14), solo para la práctica hablada del Quiz y pedido al tocar el micrófono. Nunca se guarda audio ni la transcripción, tampoco en logs. `check_manifest.py` lo pasa de `FORBIDDEN` a `ALLOWED_PERMISSIONS`; `CLAUDE.md` (*Seguridad*) se actualiza igual. El manifiesto gana además `<queries>` de `android.speech.RecognitionService`, que es visibilidad de paquetes y no un permiso.
- **D9-2:** una pregunta hablada se guarda como una **`write_ko`** normal: «hablada» es solo la forma de responderla. No cambia ninguna tabla ni ninguna dorada.
- **D9-3:** **motor B**, el `SpeechRecognizer` de Android en el dispositivo, sin dependencias. **El motor C no se hace.**
- **Tarea 7, en el OPPO** (app QA con el respaldo del dueño, desinstalada al terminar; la app del dueño no se tocó; logs solo con cuentas):
  - **Quiz de 10 solo con *Say it in Korean***, en modo avión y sin ninguna red activa. Habló el dueño, que aceptó él mismo el permiso. Según él, salió *Matches your notes* en 8–10 de las 10. El registro del OPPO rota muy rápido y se perdieron las cuentas de esa prueba.
  - **Inicio mientras escucha:** el micrófono se cierra al momento (`dumpsys audio`: la escucha termina al pulsar Inicio, y después no hay ninguna activa). **Proceso muerto a mitad** (`run-as kill`) y vuelta: las habladas se saltan y sale *Spoken practice · 3 questions*.
  - **Permiso denegado dos veces:** sale *Microphone is off for this app* y se puede seguir con *Next question*.
- **Correcciones del OPPO:**
  1. Con solo *Say it in Korean*, el quiz se queda solo con las `write_ko` que se pueden decir; antes, una que no se podía decir salía escrita y puntuada.
  2. Al volver tras matar el proceso con solo habladas, los resultados muestran la práctica y no "0 / 0 correct".
- **D9-6:** **sin calificar, con intentos ilimitados.** La app enseña lo que entendió el teléfono junto a la respuesta de tus notas. Solo celebra cuando coincide; nunca dice que está mal. Nada va a `question_attempts`.

## 2026-11-14 — Fase 8, PR C: voz, cifras y entrega (0.10.0)
**Decisiones:**
- **Voz:** `TtsKoreanVoice` usa solo una voz `ko` sin red e instalada; nunca síntesis por red. Si otra app o una llamada toma el audio, la sesión se pausa. Con el volumen de medios a 0, la ronda espera con *Turn the volume up to play.*; la app no cambia el volumen. Una pausa con audio a medias repite la ronda desde el principio al reanudar. El manifiesto solo gana `<queries>` del servicio TTS: no es un permiso.
- **Cifras (tarea 10):** la pausa muestra las de la sesión guardada (`GameRepository`), igual que el resumen. **D8-4:** cada sesión de Games con al menos una ronda suma al tiempo de estudio, al calendario, a la gráfica y a la racha. Las doradas no tienen filas de Games y no cambian.
- **Quitar animaciones:** se prueba por Robolectric (escala de animación a 0), sin tocar el ajuste del teléfono. Las piezas de audio también lo respetan.
- **El dueño autorizó** que la voz sonara en las pruebas del OPPO, y activó y quitó él mismo el modo avión.

**Medido en el OPPO** (apps QA y benchmark con el respaldo del dueño, desinstaladas al terminar; logs solo con cuentas):
- **Voz:** motor `com.google.android.tts`, 9 voces coreanas, 5 sin red; se elige `ko-kr-x-ism-local`. Habla en 1,1 s, también en modo avión sin ninguna red activa.
- **Banco del dueño:** 426 palabras, 142 frases, 21 puntos de gramática. Con voz están **disponibles los 13 juegos**. Elementos válidos por juego:

  | Juego | Válidos | Juego | Válidos |
  |---|---|---|---|
  | Hangman | 401 | Word Sort | 426 |
  | Word Match | 384 | Grammar Fixer | 26 |
  | Sentence Builder | 99 | Word Recall | 343 |
  | Memory Flip | 384 | Hangul Typing | 426 |
  | Word Scramble | 400 | Word Path | 188 |
  | Listen & Guess | 384 | Sound Detective | 426 |
  | Hangul Builder | 396 | | |

- **Sesión de 60 rondas** en modo avión, con el motor real y la voz: salieron los 13 juegos y se ganaron 59 rondas (5 min). En la única fallida, una de Word Path, la prueba no llegó a terminar la ronda. Se repitieron 10 rondas de Word Path en nivel 3: 10/10. Con logs solo numéricos no se sabe la causa.
- **Macrobenchmark de Games** (abrir, pausar, reanudar y terminar): 1 449 fotogramas por iteración. CPU por fotograma: P50 4,7 ms, P90 6,4 ms, P95 6,9 ms, P99 9,6 ms. Retraso: P99 16 ms; hasta P95 queda dentro del plazo de fotograma.

## 2026-11-14 — Fase 8, PR B: respuestas al informe del PR A
**Decisión del dueño:**
- **Hangul Builder:** la bandeja se rellena con otros jamo del mismo tipo (consonante o vocal), cada uno comprobado para que no forme otra respuesta válida. La bandeja sigue siendo de 6 piezas (nivel 3: 8).
- **Aceptado como se hizo:** el enfriamiento se acorta (8 → 4 → 0) solo si ningún juego puede hacer ronda con él; el "ahora" de los pesos es el inicio de la sesión y una candidata preparada solo se usa si el resultado coincide con su hipótesis; `GameTables.kt` en `data/db`; el teclado del modo jamo de Hangman incluye las vocales compuestas; en el PR A solo la interfaz `KoreanVoice`; los iconos de `lucide-static` 0.460.0.
- **Capturas de MoreSheet:** la fila **Games** (D8-1) cambia `moresheet_light.png` y `moresheet_dark.png`; el dueño autorizó regrabar solo esas dos.
- **Juegos de escucha:** Listen & Guess y Sound Detective no salen en el PR B (ni apagados con aviso): el motor solo recibe los juegos de `PLAYABLE`.

## 2026-11-14 — Fase 8, tarea 0b: el lector no pierde nada por un tope (se aparta de la web)
**Decisión del dueño:** una palabra puede tener muchos ejemplos y notas, y un punto de gramática toda su explicación, su estructura y muchos ejemplos; nada se descarta por un tope. Un texto largo se guarda entero y la pantalla decide cuánto enseña.
**Qué cambia frente a la web (`backend/app/quiz`):**
- Sin tope de 30 líneas por entrada (`MAX_DETAILS`).
- El significado de una **entrada numerada** se acepta con cualquier largo (la web la descartaba con más de 120 caracteres). En las líneas de debajo sigue el límite de 120 para distinguir una traducción de una explicación: una línea larga no se pierde, queda como nota.
- El significado de un punto de gramática no se corta a 160 caracteres.
- Un punto de gramática no se parte en trozos aunque pase de 1500 caracteres (los trozos sin su `Meaning:` no se leían).
- Un ejemplo coreano de 70 caracteres o más **que termina** (`.`, `?`, `!`…) ya no se une a la línea siguiente; solo se une si no terminó (la partió el PDF).
- Library → *Details* junta los ejemplos y notas de todos los trozos de una entrada larga.
**Con las notas del dueño** (5 documentos): no cambia nada. Ninguna entrada llegaba a esos topes; ninguna tarjeta, ejemplo, significado ni punto de gramática cambia. **Doradas:** ninguna cambia. La plantilla `docs/NOTES_TEMPLATE.md` y su PDF (`tools/fixtures`) lo prueban (`NotesTemplateTest`).
**Las tarjetas** siguen guardando un solo ejemplo (columna del respaldo, sin cambios); el reverso ya enseñaba todos los ejemplos y notas leyéndolos de las notas.

## 2026-11-14 — Fase 8 (Games): decisiones D8-1…D8-9
**Decisión del dueño:** todas como las propone `docs/FASE_8_PLAN.md` (sección 0):
- **D8-1:** Games entra por una fila **Games** en MoreSheet, la primera (la barra inferior ya tiene 5 destinos).
- **D8-2:** Hangman con **tres faroles**, sin horca.
- **D8-3:** las cifras de Games van en **tablas solo del teléfono** (`game_sessions`, `game_rounds`, `game_item_progress`), fuera del respaldo, con clave por texto coreano. Se pierden al desinstalar.
- **D8-4:** jugar **cuenta como estudiar** (racha, calendario y *Study time*). Se hace en el PR C, después de R1-06.
- **D8-5:** sin sonidos de efecto; el único audio es la voz coreana.
- **D8-6:** Sound Detective usa la **lista fija de 21 grupos** de pares mínimos cuando las notas no dan, marcada *Extra · not from your notes*.
- **D8-7:** Grammar Fixer solo con **partículas equivocadas por el 받침**.
- **D8-8:** se permite la **voz del sistema sin red** en los dos juegos de escucha: una entrada `<queries>` (visibilidad del motor TTS), ningún permiso.
- **D8-9:** Games **no usa Gemini Nano**.
**Por qué:** ver la tabla de la sección 0 del plan.

## 2026-11-14 — Ronda 1: se quedan las 17 tarjetas; licencias como están
**Decisión del dueño:** opción (a). Las 4 tarjetas que el arreglo del lector cambió además de las 13 del informe (좋아지다 y tres de Anki_sentences) se quedan cambiadas: son el mismo error (una nota o comparación como ejemplo) y ningún significado cambia. La pantalla de licencias se queda como está: el aviso y el enlace de MuPDF, sin ninguna promesa sobre el código de la app.

## 2026-11-13 — Ronda 1: el lector y Teacher se apartan de la web
**Decisión del dueño:** en estos puntos la app puede dar algo distinto que la web (`backend/app`), y las doradas que cambien se regeneran:
- **R1-15:** debajo de una palabra, una línea `X -> Y`, `X → Y`, `X - Y`, `X = Y` o `== X` cuya parte coreana no usa la palabra (ni conjugada) es una **nota** de la entrada (sinónimo, comparación), no su ejemplo. La que sí la usa sigue siendo ejemplo (`이 중에서 하나를 고르세요 → Choose one`). También vale para `Example:` con flecha.
- **R1-16:** las frases numeradas dentro de una explicación (trozo `explanation`) ilustran gramática: no son tarjetas.
- **R1-21:** un ejemplo de gramática termina con su coreano; una línea sin hangul que sigue es la continuación de la traducción.
- **R1-01** (Teacher): una palabra sin entrada se busca en tus frases de ejemplo: en coreano dentro de la frase (학교 → 학교가, 학교를) y, en *How do I say school?*, en su traducción. Se responde con la frase y su fuente. *학교를 어떻게 말해요?* se entiende como pregunta por 학교. Si no aparece en inglés, la pregunta sigue al modelo (R1-17).
- **R1-12** (Teacher): al revisar una frase, un punto de gramática cuya estructura lista una forma (`+기 전에`) cuya palabra está en tu frase (전에) sale en *Grammar in your sentence*.
**Cómo llega a tus tarjetas:** solo al reprocesar el documento (`DocumentIndexer.refreshCards`): la tarjeta cuyo ejemplo es ahora una nota toma el ejemplo de la palabra, y la frase de gramática que era tarjeta se quita (sus repasos se quedan: es tu historial). Los mazos del Coach y los ejemplos que vienen de otro documento no se tocan. Lo que se calcula al vuelo (reverso *From your notes*, quiz, Teacher) cambia al instalar.
**Doradas:** ninguna de `golden/` cambia con estas reglas (sus notas sintéticas no tienen esos casos); las pruebas nuevas están en `ReaderRoundOneTest` y `RefreshCardsTest`.
**Descartado:** elegir siempre "la primera frase que contenga la palabra" sin mirar el tipo de línea: cambiaba 34 tarjetas de tus notas en vez de 17, la mayoría sin error (el ejemplo era la propia palabra).

## 2026-11-12 — Fase 7, tareas 6 y 7: robustez en el OPPO y versión 0.9.0
**Todo sobre la copia (app de benchmark), con los ajustes que el dueño autorizó, cada uno restaurado y comprobado:**
- *Background process limit* → *No background processes*: con un quiz a la mitad (1 respondida), ColorOS mató el proceso en segundo plano; al volver, el mismo quiz en la pregunta 2 con la respuesta guardada y sin quiz nuevo (R-008 con el `SavedStateHandle`). La pregunta del modelo, que vive solo en memoria, se pierde (4 de 5): es lo esperado. Los otros dos casos (a mitad de una respuesta del modelo y a mitad de procesar) no se pudieron provocar: ColorOS mantuvo la app viva (adj 430) más de 30 s, el modelo responde en ~3 s y el PDF de 30 páginas se procesa en 0,25 s. Reanudar por etapas tiene sus pruebas en `ProcessingQueueTest`.
- **Modo avión**, sesión completa: Dashboard con el modelo, Teacher (reglas 27 ms), un quiz completo con la pregunta del modelo (2,5 s), el juez y la explicación de errores, una tarjeta calificada y reprocesar un PDF de 30 páginas (288 ms, PSS 259 MB). Todo funciona; solo la descarga de Nano necesita red.
- **PDF largo** (`tools/fixtures/long_pdf.py`: 30 páginas que repiten las de los PDF sintéticos, 224 KB, en `assets/extra`): con la pantalla apagándose, 242 ms, PSS 147 MB. Cierra lo pendiente de la fase 4.
- **Letra al 130 %**: Dashboard, Teacher, Flashcards, una tarjeta y una pregunta del quiz sin textos fuera de pantalla ni botones solapados (volcado de UI).
- **TalkBack**: se activó, pero abrió su pantalla de bienvenida (no se aceptan diálogos por el dueño) y sin oírlo no se sabe qué lee. Queda la revisión por el árbol de accesibilidad (tarea 5).
- **R-015** (tocar la notificación de procesado): sin comprobar. Con 0,25 s por PDF la notificación no da tiempo a tocarla; su `PendingIntent` es explícito a `MainActivity`.
**Tarea 7:** respaldo antes del reinicio (`Download/juststudy-backup-before-reset.jsbackup.zip`). Se borraron los datos de prueba de Code editando una copia del respaldo y cargándola con *Import backup*: 4 quizzes (51–54), sus 28 preguntas, 1 intento, 1 sesión y su tema, el mazo *Your mistakes* y sus 10 tarjetas; el progreso del tema 70 vuelve a su valor anterior. Las 18 tablas de la app quedaron idénticas a lo planeado (sha256), y los PDF y textos, sin cambios. Release 0.9.0 instalada con `install -r` (sin etiqueta, por decisión del dueño); la app de benchmark y los APK de prueba, desinstalados.

## 2026-11-12 — Fase 7, tarea 5: seguridad y accesibilidad
**Seguridad (manifiesto unido de release, skills de permisos e intents):** sin hallazgos. Permisos: `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` + `DATA_SYNC`, `BIND_SERVICE` de AICore y el `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` de AndroidX (`signature`). Solo `MainActivity` exported; sin `INTERNET`; no debuggable; `allowBackup=false` y reglas de extracción que excluyen todo; el `PendingIntent` de la notificación es explícito e inmutable; ninguna actividad lee extras de un intent. Logs: solo ids, etapas, tiempos, cuentas y nombres de clase de error.
**Accesibilidad (volcado de UI en el OPPO, sin TalkBack):** Dashboard, Teacher, Flashcards y una tarjeta sin controles sin nombre. Hallazgo arreglado con prueba: los campos de texto eran *edit box* sin nombre (la respuesta del quiz y las búsquedas): el del quiz toma su etiqueta y `JsTextField` toma su *placeholder* como nombre. Con el teclado abierto (Gboard, borde superior y = 1503 px): el campo y *CHECK* del quiz y la búsqueda de *All vocabulary* quedan visibles; Teacher ya se midió en la fase 5.
**Contraste (WCAG, texto normal 4,5:1): los colores no se cambian, son los de la web (decisión del dueño).** Medidos: claro: `faint` 2,1 sobre el fondo (se usa en 1 texto). Oscuro: `correct` 2,95, `wrong` 2,82, `danger` 3,05 y `fillWarn` 2,67 sobre el fondo (se usan en 5, 10, 2 y 1 textos). `correctStrong` (4,2 claro / 3,7 oscuro) solo pasa como texto grande.

## 2026-11-12 — Fase 7: el «cuelgue» de las preguntas del modelo, y los pares aceptados al reprocesar
**Causa (encontrada en ~35 min):** no era ML Kit. Al crear el quiz, `QuestionScreen` cambiaba la ruta `Question(null)` por `Question(runId)` (R-008); era una entrada nueva de navegación con un **ViewModel nuevo**, así que el viejo se limpiaba y su `viewModelScope`, el que escribía las preguntas del modelo (A.3), se cancelaba. Una cancelación no deja log, por eso la puerta no registraba nada. Antes de A.3 las preguntas se escribían antes de crear el quiz y no pasaba. La prueba de Robolectric creaba el ViewModel a mano, sin la navegación.
**Lo que se probó:** `QuestionProbeTest` (instrumentada en `:core:ai`, notas sintéticas) en el OPPO: límite 16 384 tokens, *system prompt* disponible; Coach 113 tokens, preguntas 239 / 354 / 830 tokens (vocabulario 100 y 450 caracteres, gramática 1500): todas `ok` en ~2 s de modelo, con temperatura 0 o por defecto y con 200 o 96 tokens de salida. Luego, logs temporales por etapa en la app de benchmark: la llamada empezaba y no volvía ni el plazo de 6 s: el llamador estaba cancelado.
**Arreglo:** el id del quiz se guarda en el `SavedStateHandle` del ViewModel (sobrevive igual a un proceso matado) y la ruta ya no se reemplaza; en el OPPO la pregunta del modelo llega en ~3 s y el quiz queda con 5. **Además, la puerta ya no depende de que ML Kit atienda la cancelación:** cada llamada corre en su propio scope; al vencer el plazo la puerta suelta el `Mutex` y devuelve la versión sin modelo; la llamada se abandona y su respuesta tardía se ignora; mientras siga viva, la siguiente la espera solo con su propio plazo (`stuck`), y el quiz deja de pedir más preguntas.
**Pares de notas desordenadas al reprocesar:** se perdían (el texto extraído se reescribe desde el PDF). Ahora, al guardar la nueva extracción, las líneas `Coreano = English` del texto anterior que el nuevo no tiene se añaden de nuevo a su página (MuPDF da el mismo texto con el mismo PDF, así que son solo las añadidas). Comprobado en la copia (app de benchmark): `에 = Place or time` sigue tras *Reprocess*. No hay diálogo de reprocesar, por eso se conservan en vez de avisar.

## 2026-11-12 — Fase 6: IA en el teléfono con Gemini Nano
**Puerta (R-013):** módulo `:core:ai`, el único que ve ML Kit (`NoMlKitInScreensTest`). `NanoGate`: una llamada a la vez, 2 s entre llamadas, un reintento con `BUSY`, y ninguna llamada con un PDF en la cola, la app en segundo plano o Nano sin estar *Available*. Todo se valida antes de mostrarse (sin streaming); si el validador rechaza, sale la versión sin modelo, sin aviso. Caché solo en memoria por (versión del prompt, entrada). Los prompts y validadores, uno por uso, en `:core:korean` (`korean/ai`). Logs: uso, tiempo y resultado, nunca texto.
**Plazos finales:** juez 2 s, Coach y Dashboard 3 s, explicación del error, preguntas, Teacher y Grammar 6 s, notas desordenadas 10 s. Cuentan solo la respuesta del modelo: en el OPPO, con la espera de 2 s dentro del plazo, el juez y el Coach vencían siempre (se corrigió y tiene prueba).
**Lo que trae `genai-prompt` 1.0.0-beta5:** `SystemInstruction` (se usa para *"You are an English-speaking tutor…"*), `PromptPrefix`, `countTokens`, salida estructurada (`generateTypedContentRequest`) e `isStructuredOutputFeatureAvailable`. **No se usan:** la salida estructurada pide el compilador KSP `genai-schema-compiler` (dependencia nueva): las salidas son líneas fijas (`QUESTION:`/`ANSWER:`/`WRONG:`, `YES`/`NO`…) que se analizan con estrictez. El prefijo en caché, porque los prompts tienen menos de 200 palabras (regla de la skill). `countTokens`: el presupuesto de Teacher va por fragmentos (4) y caracteres (3500).
**Permiso nuevo (con tu OK):** `com.google.android.apps.aicore.service.BIND_SERVICE`, de `genai-prompt`, para hablar con AICore. Sin `INTERNET`; los componentes que añade ML Kit son `exported=false`. Añadido a `tools/ci/check_manifest.py`.
**Lo que crea el modelo no se guarda como tuyo:**
- las preguntas del modelo (*Multiple choice*, *Short answer*) viven solo en memoria, con id negativo: nunca en `questions` ni en `question_attempts`, ni en el historial ni en tus errores (tu decisión). Como mucho 3 por quiz; las reglas hacen el resto;
- si el juez aprueba una respuesta en inglés que las reglas rechazaron, solo se guarda `is_correct = 1` (tu decisión), nunca su texto;
- las notas desordenadas: pares solo en memoria, con AiMark en *Words detected*, y nunca se vuelven tarjetas (el diseño E no tiene botón de aceptar);
- la frase de práctica (Grammar) lleva *PRACTICE* y no se guarda.
**Sin Nano, las pantallas son las de la fase 5:** la explicación del error, la frase de la semana y los botones de Grammar solo aparecen con Nano *Available* (el plan pedía plantilla sin modelo en el Dashboard y la explicación del punto en el quiz, pero eso cambiaba las pantallas sin Nano, riesgo 2; ninguna tiene sitio en el diseño sin modelo). La única pantalla que cambia sin Nano es el formulario del quiz: *Fill in the blank* queda habilitado siempre (`design/quiz.md` A.2).
**R-017:** `buildBlankFromExample`: la forma del patrón sale, literal y pegada a una raíz, de un ejemplo de tus notas; las opciones son las formas de otros patrones del mismo documento; pasa por `buildBlank`. Solo cuando se pide `fill_blank` (las doradas no lo piden: `QuizGoldenTest` y `ReplayGoldenTest` sin cambios). Con los PDF de prueba salen 4 huecos, todos literales.
**Notas desordenadas (uso 6):** no son una etapa de la cola, sino que corren cuando el documento ya está *ready*: la puerta no llama al modelo con un PDF en la cola. Solo con la app delante: en segundo plano esperan (*Waiting for you to open the app to read messy notes.*) y siguen al volver a Library.
**En el OPPO (modo avión, sobre una copia de tu base; ninguna escritura en la tuya: 18/18 tablas iguales):** el modelo ya estaba *Available* (no hizo falta descargar). Tandas de la PoC 2 por la puerta: 0 `BUSY` tras el reintento (Coach p90 2,4 s; explicación p90 4,5 s; Multiple choice p90 4,5 s; juez p90 1,8 s). Los 8 usos (tiempos con la espera de 2 s incluida): juez 5 llamadas, p50 2,6 s, 5 rechazadas (muy conservador, como en la PoC); explicación del error 4/4 válidas, p50 3,2 s; preguntas del modelo 13,8 s para el lote; Teacher 1 de 4 válida, 3 rechazadas, p50 2,6 s; Coach 3/3, p50 3,7 s; notas desordenadas 1/1; Grammar más sencilla 3/3, p50 4,2 s; frase de práctica 3/3, p50 2,9 s; Dashboard 1/1, 2,8 s. Coreano inventado en pantalla: 0. Juez aprobando coreano: 0. Salir con una llamada en curso: no se cae (AICore corta con error y sale la versión sin modelo). Con un PDF en la cola: la puerta no llama.
**Pendiente / a vigilar:** el lote de preguntas del modelo tarda ~14 s (se ve *Creating your quiz…*); la fase 7 puede bajarlo (menos preguntas o una llamada por dos).

## 2026-11-11 — Datos de prueba en la app del OPPO: se quedan
**Decisión (del dueño):** el quiz respondido (un fallo), el mazo *Your mistakes* (Made by Teacher) y el historial de pruebas de la fase 5 se quedan en la app. Se reinician solo cuando el dueño lo diga, al final. Desde ahora, en el OPPO no se responden quizzes, no se califican tarjetas ni se crean mazos; si una prueba escribe datos, usa una copia de la base y la restaura.

## 2026-11-11 — Teacher con el teclado abierto (`design/teacher.md`, punto 6) y gramática en coreano en el OPPO
**Causa de los 26 px:** `imePadding` de la pantalla sumaba la barra inferior (que queda bajo el teclado) a la altura del teclado. `AppScaffold` ahora hace `consumeWindowInsets(padding)`: el composer queda justo encima del teclado en todas las pantallas.
**Punto 6:** con el teclado abierto, JsTopBar plegado (64 dp, sin subtítulos), sin selector de modo, *Clear answers*, la línea de documentos ni las plantillas (se eligen antes de abrirlo: al tocar una, el campo toma el texto y se abre el teclado); vuelven con un fundido de 150 ms; la conversación baja al último mensaje. Prueba de Compose con el tamaño del OPPO menos Gboard (411 × 526 dp): ≥ 300 dp.
**En el OPPO (Gboard, 333 dp; pantalla 905 dp a 420 dpi):** conversación de **394 dp con el campo vacío** y **399 dp con texto** (559 dp con el teclado cerrado). Antes, con las plantillas visibles con el campo vacío, eran 294 dp: por eso diseño las oculta también.
**Gramática en coreano:** `TeacherGrammarTest` (instrumentada, `performTextInput`, sin teclado ni ajustes) toma la primera regla de tus notas y la pregunta: responde por `grammar.v1` con fuente (78 ms, primera pregunta con el índice). Tu base, 18/18 tablas iguales (filas y sha256 de la exportación) antes y después.

## 2026-11-11 — R-010 descartada: sin vibración
**Decisión (del dueño):** el teléfono no vibra nunca (`design/shell.md`, *Sin vibración*). Se quitan las cuatro llamadas a `performHapticFeedback` (`RatingButtons`, `QuizOption`, `TypedResult`, `StudyScreen`): se revierte el commit de R-010. El *wiggle* de editar mazos es solo animación y no cambia.
**Por qué:** en el OPPO la vibración táctil del sistema está apagada y el dueño no quiere vibración en la app.

## 2026-11-12 — Fase 5: Teacher y Coach sin modelo
**Respondedores (tarea 1):** `:core:korean/teacher` porta `rag/tutor.py` (las respuestas sin modelo), `rag/entries.py` y `conjugation.lemmas` como una lista ordenada de `Responder`, en el orden de `Tutor.ask_stream`: punto con ese nombre exacto (partículas), comparar, entrada de la palabra (o su verbo, o los ejemplos donde sale), forma conjugada, gramática (o tus frases que la usan), frase en inglés, revisar frase, palabra solo en ejemplos, palabra coreana sin entrada, nada cercano (`no_context`) y, al final, lo que respondería el modelo (fase 6): hasta entonces sale el mensaje de la web (`not_found`, marcado `NEEDS_MODEL`). Se agrupan en cuatro archivos (`Search`, `Entries`, `NotesIndex`, `Teacher`) en vez de uno por respondedor: comparten estado de la pregunta (`Turn`, perezoso).
**Búsqueda (R-014):** `NotesSearch` sobre `notes_fts` sustituye a Chroma: las raíces de la pregunta como prefijos (`"학교*" OR "공부해*"`; en FTS4 el `*` va dentro de las comillas) y un fragmento solo cuenta para una raíz coreana si una de sus palabras, sin terminación ni partícula, es esa raíz (`학` no encuentra `학생`). Sin búsqueda por significado en el teléfono: se ordena por raíces distintas y luego por `rowid`. Con las doradas el prefijo basta (no hizo falta cambiar de tokenizador); con tus notas también: el selfcheck en el OPPO (tarea 4, `SelfCheckTest` sobre una copia de tu base en el paquete de pruebas) hizo 248 preguntas sobre 141 fragmentos, 0 fallos (ni coreano inventado ni citas inválidas). Teacher p50 45 ms y p90 109 ms (la primera, en frío, 1,3 s); Coach p50 75 ms y p90 111 ms; índice en 438 ms. Tu base, con el mismo sha256 antes y después. **En frío** (app cerrada con `force-stop`, abierta y primera pregunta de Teacher, 3 veces): la app abre en 301–310 ms y la primera respuesta de una palabra tarda 14–18 ms (`teacher_answer` en logcat: solo tiempos y ruta, nunca texto). El índice de gramática y frases se construye solo cuando una pregunta lo necesita (438 ms en el selfcheck), así que la primera pregunta de gramática tras abrir en frío puede tardar ~0,5 s.
**Doradas:** 454/454 respuestas iguales en texto y fuentes con el almacén del selfcheck de la web (`MemoryStore`, md5) y también 454/454 con `notes_fts` (`TeacherFtsGoldenTest`): no hubo diferencias de fuentes que revisar.
**Coach (tarea 2):** `:core:korean/coach` (intención, herramientas planeadas, categorías y los textos que escribe el código) y `CoachEngine` en `:core:data` (las 6 herramientas sobre los repositorios). Sin modelo hace lo mismo que la web cuando el modelo no responde: las herramientas planeadas (para *How I decided*) y el plan determinista (`_fallback`). Doradas nuevas `golden/coach.json` (`tools/golden/export_coach_golden.py`: el `StudyAgent` de la web con el modelo siempre caído sobre la base sintética de `golden/db`): 53/53 frases iguales.
**Para la fase 6 (necesitan embeddings):** temas libres sin categoría fija (*sports*, *quantum physics*) y temas en coreano que no son palabras de tus notas (*가족*, *음식*, *날씨*): 5 de 58 frases, marcadas `needsEmbeddings`. En el teléfono responden con las palabras que lo dicen en su significado o "Your notes don't have words about…", nunca con el texto de la web sobre Chroma. Los tipos de palabra que la web decide con el modelo (acaban en 다 sin "to") tampoco entran.
**Pantalla (tarea 3):** según `design/teacher.md`, sin AiMark. Una pregunta clara va sola a su sitio (`route`); el modo solo decide si no está claro. *Start quiz* genera con los tipos por reglas; *Create deck* crea copias (`createCustomDeck`, de `create_custom_deck`). La nota *"AI answers are paused while a PDF is processing."* no se muestra: sin modelo no hay nada en pausa (fase 6).

## 2026-11-12 — Fase 5, tarea 0: el resto de índices de R-002 (base v4) y el control en el teléfono
**Decisión:** `tools/data/gen_room_entities.py` toma los índices de las columnas `index=True` del web (menos `deck_places`, tabla pequeña) y añade `question_attempts(question_id)` y `flashcard_reviews(flashcard_id, reviewed_at)`. `MIGRATION_3_4` solo crea esos 11 índices; `MigrationTest` va de v1 a v4 con las filas iguales y valida contra `schemas/4.json`.
**Control en el OPPO (v2 → v3 y v3 → v4):** copia de la base (`juststudy.db` + `-wal`, `datastore/`, `backup-files/`) en la carpeta privada de la app (`files/pre-v3-snapshot/` y `files/pre-v4-snapshot/`, con sha256 comprobados) antes de instalar. La exportación de la app solo sale por el selector del sistema, que no llega a la carpeta privada, así que la comparación la hace `PhoneMigrationCheck` (androidTest de `:core:data`, se salta si no hay copias): exporta con `BackupExporter` la copia de antes y la base ya migrada por la app (comprueba que está en la versión nueva antes de abrirla con Room), y compara filas y sha256 de las 18 tablas, más las filas leídas en crudo. Resultado: 18/18 iguales en las dos migraciones; 23 pruebas instrumentadas, 0 fallos (`ReplayGoldenTest` incluida; `PhoneMigrationCheck` saltada sin copias). Las copias se pasan entre la app y el paquete de prueba con `run-as … cat | run-as … cat >`, sin almacenamiento compartido, y se borran del paquete de prueba al terminar.
**Sin hacer:** el `EXPLAIN QUERY PLAN` de R-002 no corre con el driver de Robolectric; el índice lo valida `runMigrationsAndValidate` contra el esquema.

## 2026-11-12 — R-016: firma de release fuera del repo
**Decisión:** clave de release en `~/.android/juststudy-release.jks` (PKCS12, RSA 4096, 10 000 días, `CN=Just Study`, alias `juststudy`); ruta y contraseñas en `~/.gradle/gradle.properties` (`JUSTSTUDY_RELEASE_*`, permisos 600). `app/build.gradle.kts` crea `signingConfigs.release` solo si existe `JUSTSTUDY_RELEASE_STORE_FILE`: en el Mac `assembleRelease` da `app-release.apk` (SHA-256 del certificado `b830e028…a551e`); en el CI, sin esas propiedades, sigue saliendo `app-release-unsigned.apk`. Ni la clave ni las contraseñas entran al repo; el dueño respalda **los dos archivos juntos**: perder la clave obliga a desinstalar para actualizar.
**Paso único debug → release (lo hace el dueño; Claude Code no desinstala):** (1) *Settings → Export backup* y comprobar que el `.jsbackup.zip` se guardó; (2) desinstalar la app de debug (borra sus datos: la firma cambia y Android no deja actualizar encima); (3) `adb install app/build/outputs/apk/release/app-release.apk`; (4) *Settings → Import backup* con ese archivo: deben volver las 18 tablas con los mismos sha256. Desde entonces se actualiza siempre con release y la misma clave (`adb install -r`), sin perder datos.
**Alternativas descartadas:** firmar en el CI (pondría la clave en GitHub); usar la clave de debug para release (vive solo en este Mac y Android Studio puede regenerarla).

## 2026-11-11 — R-001: consultas dirigidas en calificar, responder y la lista de mazos
**Decisión:** `db/HotDaos.kt` (a mano; se registra desde `tools/data/gen_room_entities.py` con `APP_DAOS`) trae las consultas que sustituyen a «cargar la tabla entera y filtrar en Kotlin» en `review`, `reviewedIds`, el mapa `last` de `decksNow`, `history`, `attachSession`, `recomputeTopic`, `QuizRepository.answer` y `QuizRepository.run`. `review` y `answer` corren en `Dispatchers.IO`. Ninguna dorada cambió (18 tablas idénticas); en el OPPO, las 22 pruebas instrumentadas de `:core:data` pasan.
**Medido (JVM, `HotPathScaleTest`, 50 000 reseñas y 20 000 intentos sintéticos sobre la base dorada, mejor de 25):** calificar 1,6 ms → 1,3 ms (0,96 → 0,81 en el CI); responder, ver (2).
**Desviaciones:** (1) `recomputeTopic` no trae todos los intentos del tema: los totales los cuenta SQLite (`topicTotals`) y solo se leen los últimos 10. (2) Sin índice, responder era 8,7× en el CI (1,6 ms → 14 ms): SQLite recorría todos los intentos. Con el usuario se decidió traer a este PR el índice `question_attempts(question_id)` de R-002 (base v3, `MIGRATION_2_3`, solo `CREATE INDEX`; `INDICES` en el generador). Con él, responder 1,2 ms → 0,9 ms con los 20 000 intentos en otros temas (sin el índice, la misma prueba da 2,6× y falla). La prueba exige 2× y pone el historial sintético en otros temas: responder recuenta los intentos de su propio tema (por diseño, igual que el web), así que ese coste sí crece con el historial de ese tema; llevar totales acumulados en `user_topic_progress` lo dejaría plano si algún día importa. Los demás índices de R-002 siguen pendientes. (3) La prueba mide la mejor repetición, no la mediana: con la mediana fallaba por ruido al correr junto a las demás.
**Sin hacer:** no se midió el código anterior con los mismos datos, y la hipótesis de que el filtrado corría en el hilo principal no se comprobó (ahora da igual: va en IO).

## 2026-11-11 — Lote C: el formulario de Quiz dice la verdad y el quiz a medias sobrevive
**R-007:** `MODEL_TYPES` = *Fill in the blank* y *Short answer*. Hasta la fase 6 se ven al 50 %, sin marcar, con la nota *Needs on-device AI* y sin responder al toque; *Difficulty*, igual (muestra lo guardado). Solo cuentan los 6 tipos por reglas (`QuizForm.usableTypes()`), tanto para habilitar *Generate quiz* como al pedir el quiz. La preferencia guardada no se toca. Capturas regrabadas por el cambio de diseño (`design/quiz.md` A.1): `quiz_home`, `quiz_home_full`, `quiz_home_130`.
**R-008:** al crear un quiz, la ruta guardada pasa de `Question(null)` a `Question(id)`; al abrir un quiz por su id se cargan sus respuestas guardadas (`QuizRepository.results("run-id")`, no hizo falta `answersOf`) y se sigue en la primera pregunta sin responder. El texto a medio escribir no se guarda.

## 2026-11-11 — El lector con los 5 PDFs reales de la biblioteca
Revisado en solo lectura con el lector de referencia (el del web, igual al de Kotlin por las doradas), pasando el texto extraído en memoria y sacando solo números: los 5 documentos listos dan tarjetas o puntos de gramática en todos los fragmentos con coreano; ninguno espera al modelo. Total: 472 tarjetas de vocabulario, 23 puntos de gramática, 441 ejemplos. Patrón a vigilar: una línea corta «coreano = inglés» sin número, debajo de una entrada numerada, se guarda como ejemplo de esa entrada y no como tarjeta propia (50 casos); es la regla del web, no un fallo del port.

## 2026-11-11 — CI colgado: el wiggle se congela en las capturas
**Problema:** `:app:testDebugUnitTest` no terminaba en el CI (cancelado a los 45 min en `main` dos veces y en el PR #20; otras veces tardaba 18 o 33 min). Las capturas `decksEdit` y `mergeDialog` tienen el wiggle del modo edición, una animación infinita: antes de capturar, Roborazzi espera a que el looper quede libre y Compose sigue pidiendo fotogramas sin fin (volcado de hilos: el hilo principal en `Recomposer.runRecomposeAndApplyChanges`, llamado desde `captureScreenIfMultipleWindows` → `ShadowPausedLooper.idle`). En el Mac eran 3 min por prueba; en el CI, a veces para siempre.
**Decisión:** `LocalFrozenMotion` (`ui/theme/Motion.kt`), que solo ponen las pruebas de captura: con él, `DeckCard` dibuja el wiggle quieto en su primer fotograma (−0,6°). Las dos pruebas pasan de minutos a 1–3 s. Se regrabaron `flashcards_decks_edit.png` y `flashcards_merge.png` (con permiso del dueño): la imagen anterior estaba tomada en un momento arbitrario de la animación; solo cambia la inclinación de las tarjetas (≤ 1,2°). La tolerancia no se tocó.
**Además:** Gradle imprime cada prueba al empezar y al terminar y corta la tarea de pruebas a los 20 min; el CI corta el paso de Gradle a los 35 min y sube siempre (`if: always()`) las imágenes de diferencias y el informe de pruebas.
**Regla:** ninguna captura con una animación infinita en marcha.

## 2026-11-11 — Lote A+B de la auditoría: dos desviaciones de lo propuesto
**R-005 (wiggle de los mazos):** no se lee el ángulo en la fase de dibujo (`graphicsLayer { rotationZ }`), como proponía la auditoría: así las tarjetas se dibujan con un suavizado distinto y la captura `flashcards_decks_edit` deja de coincidir. Se mantiene `Modifier.rotate(angle)` y `DeckCard` queda como una envoltura fina que pasa el modificador a `DeckCardBody`: en cada fotograma solo se recompone la envoltura; el cuerpo (textos, botones, campo) se salta porque recibe los mismos argumentos. Sin comprobar en Layout Inspector.
**R-011 (Clear search):** el botón pasa a 48 dp y el campo conserva la altura que ya tenía con el botón de 32 dp (56 dp con texto, 48 dp vacío), para no cambiar las capturas. Ese salto de 8 dp al escribir ya existía; si diseño quiere el campo siempre a 48 dp, es un cambio de diseño aparte.
**R-006:** comprobado en el OPPO: con *Type the answer* y el teclado abierto (borde superior en y=1503 px), *Show answer* quedaba en y=2105 px, tapado. Con `imePadding()` queda en y=1348 px y el campo en 969–1095 px.
**R-003:** la APK de release baja de 53,4 MB a 18,6 MB (solo `arm64-v8a`).

## 2026-11-11 — Procesado de PDFs: tiempo medido; el segundo plano sigue sin probar con un PDF largo
**Medido en el OPPO (debug):** `Gramatica_semana_14.pdf` del repo (2 páginas, 61 KB) tarda 0,27 s desde que se copia el PDF hasta la última escritura en la base. Terminó antes de que la app pasara a segundo plano (0,7 s después), así que esta prueba **no** demuestra que el procesado siga con la app en segundo plano o con la pantalla apagada.
**Pendiente:** repetirla con un PDF de cientos de páginas (en el repo no hay ninguno; todos pesan 60–70 KB). Lo ya comprobado sigue siendo lo de la entrada del 2026-11-09: matado en EXTRACTING, al reabrir continúa y termina.

## 2026-11-11 — Pantalla de carga: un toque la cierra; no retrasa el arranque
**Decisión:** la pantalla de carga se queda (1500 ms, imagen al azar) y un toque la cierra con un desvanecido de 150 ms (`design/shell.md`, R-018). Las 11 imágenes personales se buscan por nombre (`getIdentifier`) y solo están en el APK si existen en el Mac al compilar.
**Por qué (medido en el OPPO, debug, `am start -W`, 5 arranques en frío cada uno):** con pantalla de carga 305, 291, 300, 300, 299 ms (mediana 300); sin ella 303, 299, 299, 298, 301 ms (mediana 299; una medida de 0 justo tras instalar se descartó). La pantalla se dibuja encima de la app ya compuesta, así que no retrasa el primer fotograma; lo que añade es hasta 1,5 s antes de poder tocar, y por eso el toque la cierra. En release se mide cuando el dueño haga el cambio debug → release.
**Descartado:** la API SplashScreen del sistema (no admite una imagen al azar a pantalla completa ni el texto animado).

## 2026-11-11 — Respuestas a las preguntas de la auditoría (`docs/RECOMMENDATIONS.md`, sección 7)
**Decisión (del dueño):**
1. **R-007:** hasta la fase 6, *Fill in the blank*, *Short answer* y *Difficulty* se ven deshabilitados con la nota **Needs on-device AI** (`design/quiz.md`, A.1).
2. **R-010:** vibración sí, solo en las acciones de `design/shell.md` (Respuesta háptica). *Cambiado el mismo día: sin vibración (entrada "R-010 descartada").*
3. **R-013:** la caché del modelo va solo en memoria, nunca en disco.
4. **R-014:** se cambia de tokenizador (y se reindexa) solo si la búsqueda por prefijo falla con las notas reales; antes de cambiarlo se para y se avisa.
5. **R-016:** la clave de release se crea ya, fuera del repo. El cambio debug → release lo hace el dueño después, con respaldo antes; Claude Code no desinstala nada.
6. **R-017:** sí, *Fill in the blank* por reglas, en la fase 6.
7. **R-018:** la pantalla de carga dura 1500 ms. Ni las 11 fotos personales ni las ilustraciones hechas a partir de ellas van a GitHub: `picsIcons/`, `splash_photo_*.webp` y el script que las dibuja están en `.gitignore`; la app las muestra solo si existen al compilar (se buscan por nombre) y el CI compila solo con las 3 flash.
8. **Nombre visible:** `app_name` = **Just Study 한국어**.
**Por qué:** cierran las 8 preguntas abiertas de la auditoría del 2026-11-10.

## 2026-11-09 — Procesado de PDFs sin WorkManager: servicio propio en primer plano
**Decisión:** la cola (`ProcessingQueue`) procesa un PDF a la vez por etapas (PENDING → EXTRACTING → PARSING → CHUNKING → INDEXING) dentro de `ProcessingService`, un servicio en primer plano de tipo `dataSync` con su notificación de progreso. Cada etapa guarda su resultado y la siguiente en `processing_jobs` antes de seguir; al abrir la app, si queda trabajo, continúa desde la última etapa guardada.
**Por qué:** WorkManager adquiere un wake lock para el trabajo en primer plano (`Processor.startForeground`), así que necesita `WAKE_LOCK`, que no está entre los permisos permitidos (decisión del usuario). En el OPPO: matado con `am force-stop` en EXTRACTING, al reabrir sigue desde EXTRACTING y termina. `ProcessingQueueTest` cubre la reanudación, el mismo PDF dos veces, borrar mientras procesa y el PDF rechazado.
**Descartado:** WorkManager con `WAKE_LOCK`; WorkManager sin primer plano (sin notificación de progreso y ColorOS lo corta igual).

## 2026-11-09 — Permisos de notificación y servicio en primer plano
**Decisión:** el manifiesto unido solo gana `POST_NOTIFICATIONS`, `FOREGROUND_SERVICE` y `FOREGROUND_SERVICE_DATA_SYNC` (más el permiso propio `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`). `check_manifest.py` pasa a una lista de permitidos: cualquier `android.permission.*` fuera de esos tres y `USE_BIOMETRIC` falla. Las notificaciones se piden la primera vez que subes un PDF; si las niegas, se procesa igual sin notificación. La notificación solo dice la etapa, nunca nombres de archivo ni texto.
**Por qué:** plan, punto 8. Comprobado en el manifiesto unido de debug y release.

## 2026-11-09 — Room v1 → v2: solo tablas del teléfono
**Decisión:** la v2 añade `notes_fts` (FTS4, `unicode61`, para Teacher en la fase 5) y `processing_jobs`. Ninguna de las 18 tablas del respaldo cambia, así que el formato `.jsbackup.zip` v1 sigue igual. El índice no va en el respaldo: se rehace desde `extracted/` al importar y, una vez, tras la migración.
**Por qué:** `MigrationTest` (todas las filas sobreviven, esquema v2 válido, `MATCH` en coreano). En el OPPO, con tus datos: exportar tras instalar la v2 da las mismas 1265 filas y los mismos sha256 que antes.
**Descartado:** una columna de etapa en `documents` (cambiaría una tabla del respaldo y su sha256 frente al web).

## 2026-11-09 — Tablas sin pdfplumber: cuadrícula de líneas dibujadas
**Decisión:** `:core:pdf` saca las tablas de los segmentos dibujados de MuPDF (trazos y barras finas rellenas, como exporta LibreOffice): una tabla por grupo de líneas que se tocan, celdas entre líneas consecutivas, celdas unidas donde falta la línea entre dos (el texto va a la primera celda; el resto, vacío, como el `None` de pdfplumber) y `table_to_text` del web. Solo en páginas con al menos 6 elementos de dibujo, como el web.
**Por qué:** las tablas de `Tablas_sinteticas.pdf` salen iguales a pdfplumber (filas, texto y bbox a ±1 pt). Los 6 PDFs de prueba no tienen tablas rejilladas; su texto, títulos y cuentas son idénticos a `golden/parser`.
**Notas (⚠️):** las celdas unidas y varias tablas por página no tienen dorada del web (no hay PDF de prueba con ellas). Si aparece uno real, se añade a `golden/` y se compara.

## 2026-11-09 — Diferencias aceptadas con el web en la fase 4
- **Mensaje del PDF repetido:** *"This PDF is already in your Library."* (el de `design/library.md`); el web añade el nombre entre paréntesis.
- **Error inesperado al procesar:** además de marcarlo *Failed*, se borra lo que hubiera dejado (el web solo lo hace con los `PdfError`), para no dejar nada a medias.
- **Al arrancar:** el web marca como *Failed* los documentos que quedaron procesando; aquí se reanudan desde su etapa (riesgo 1 del plan).
- **`golden/db/base`** guarda `documents.warnings` como `null` porque se escribió sin pasar por `process_document`; el pipeline real (web y teléfono) guarda `[]`. La prueba compara el resto de columnas.

## 2026-11-09 — Caché en memoria de los fragmentos de tus notas
**Decisión:** `NotesSource` (ahora `@Singleton`) guarda en memoria los fragmentos de cada documento. La clave es la fecha de modificación, el tamaño de `extracted/<id>.json` y el nombre del documento, así que se invalida sola cuando un *Import* o el procesado de un PDF reescriben ese archivo. Al abrir Quiz, `QuizRepository.warmUp` la llena en segundo plano.
**Por qué** (OPPO, APK de release, tus datos, 10 preguntas): sin caché, 330–426 ms (mediana ≈ 362), por encima de la meta de 300 ms. Con caché, del segundo quiz en adelante: 214–257 ms. El primer quiz tras abrir la app, con la precarga: 246–286 ms (6 medidas). Los resultados no cambian: las doradas siguen en verde y `NotesSourceTest` comprueba la invalidación.
**Descartado:** invalidar a mano desde `BackupImporter` (cambiaba su constructor y las pruebas, y la fase 4 tendría que acordarse de llamarlo); guardar los fragmentos en Room (más esquema para algo que se recalcula en ~115 ms).

## 2026-11-09 — Regex: UNICODE_CHARACTER_CLASS solo donde existe
**Decisión:** `:core:korean` solo usa `Pattern.UNICODE_CHARACTER_CLASS` en la JVM. En Android, la regex (ICU) no acepta esa opción y lanzaba una excepción al generar un quiz; allí `\w` y `\s` ya funcionan con Unicode.
**Por qué:** en la JVM las pruebas pasaban, pero en el OPPO la app se cerraba. Para comprobarlo, las doradas de BD también corren en el teléfono (`connectedAndroidTest`): 16/16, incluida la repetición de las 290 operaciones del web con las 18 tablas idénticas.
**Descartado:** quitar la opción en todas partes (en la JVM `\w`, `\s` y `\d` volverían a ser solo ASCII, a diferencia de Python).

## 2026-11-09 — lifecycle-viewmodel-navigation3 para un ViewModel por pantalla
**Decisión:** se añade `androidx.lifecycle:lifecycle-viewmodel-navigation3` 2.11.0 (`rememberViewModelStoreNavEntryDecorator`): cada entrada de la pila tiene su propio ViewModel, que se borra al salir de ella.
**Por qué:** sin él, todas las pantallas compartían el ViewModel de la actividad: un segundo *Generate quiz* o un segundo mazo enseñaban el anterior. Es la librería oficial de Navigation 3, de la familia `lifecycle` que ya se usa. El manifiesto unido sigue sin permisos nuevos.
**Descartado:** gestionar a mano un `ViewModelStore` por entrada (más código para hacer lo mismo que el decorador oficial).

## 2026-11-09 — undoDelete para el Undo del Snackbar (no existe en el web)
**Decisión:** `FlashcardRepository.delete(deckId)` devuelve un `DeletedDeck` con todo lo borrado (tarjetas, repasos, mazos del coach, lugar y grupo del mazo combinado) y `undoDelete(deleted)` lo vuelve a meter tal cual, con los mismos ids.
**Por qué:** en el teléfono, borrar un mazo muestra un Snackbar con *UNDO* (sistema de diseño, Feedback: "Snackbar para lo pasajero; diálogo solo para lo que no se puede deshacer"). El web borra sin vuelta atrás, así que esta función no tiene dorada; se prueba con la pantalla de mazos (tarea 4).
**Descartado:** un diálogo de confirmación antes de borrar (el diseño lo reserva para lo irreversible) y una papelera con tablas nuevas (más esquema para algo que dura segundos).

## 2026-11-09 — Quiz history: se borran los quizzes de más de 15 días al leer, como en el web
**Decisión:** `QuizRepository.historyNow` hace lo mismo que `quiz_service.history`: antes de leer, borra los quizzes (`quiz_runs`) de más de 15 días y deja sus respuestas sin quiz (`quiz_run_id` a null). Las preguntas y tus respuestas se quedan: de ellas salen el progreso, la racha, el calendario, los 7 días de descanso y tus debilidades.
**Por qué:** mismo comportamiento que el web, comprobado con las doradas: el `fixture` de `golden/db` ya viene podado, y `ReplayGoldenTest` llama a `historyNow` antes de comparar las 18 tablas.
**Descartado:** podar en una tarea aparte (WorkManager): sería una pieza más para el mismo resultado, y la pantalla de historial es justo donde importa.

## 2026-11-08 — PyRandom (Mersenne Twister de Python) en :core:korean
**Decisión:** los constructores del quiz por reglas (`buildFromPair`, `buildBlank`, `buildGrammar`) reciben un `PyRandom`: el `random.Random` de Python portado (MT19937 con la semilla de CPython 3.12, `getrandbits`, `_randbelow`, `shuffle` y `sample`). Hereda de `kotlin.random.Random`.
**Por qué:** con la misma semilla, los constructores dan las mismas opciones y en el mismo orden que el web, así que sus pruebas doradas se pueden comparar campo a campo. Comprobado con 826 casos dorados (`golden/builders.json`) y con 6 semillas de azar puro (`golden/random.json`), incluidas semillas de más de 32 bits (tarea 1 de la fase 3, PR #15).
**Descartado:** `kotlin.random.Random`: su `nextInt` y su `shuffle` usan otros algoritmos y no coinciden con Python, así que las doradas de los constructores no se podrían comprobar.

## 2026-11-08 — Respaldo: reemplaza todo, con confirmación, y conserva extracted/ y pdfs/
**Decisión:** *Import backup* (Settings) reemplaza **todo** lo de la app por el `.jsbackup.zip` v1 elegido con SAF, tras el diálogo *"This replaces everything in the app with the backup. Continue?"* (*Cancel* gris / *Import* rojo). Primero verifica sin escribir el manifiesto y el sha256 de cada tabla, de cada `extracted/` y de cada `pdfs/`. Después, en **una sola transacción**, borra e inserta las 18 tablas. Los `extracted/` y `pdfs/` se guardan tal cual en el almacenamiento privado (`files/backup-files/`, con sus sha256) y solo sustituyen a los anteriores si la transacción termina bien. *Export backup* los vuelve a meter.
**Por qué** (tarea 5, PR #13, OPPO, build debug): `BackupTest` 6/6 (importar todo, ida y vuelta idéntica, dos importaciones sin duplicar, un PDF o un ZIP sin manifiesto da `NotABackup` sin tocar la base, sha256 cambiado da `ChecksumMismatch` y deshace todo, `extracted/` y `pdfs/` idénticos a la vuelta). Con el respaldo real, desde la app: 1265 filas de 18 tablas; la exportación pesa 579 433 bytes (el original, 579 034) y sus 26 entradas son idénticas byte a byte, con los mismos sha256.
**Descartado:** fusionar con lo que ya hay (sin claves estables entre el web y el teléfono, duplicaría); importar solo las tablas (perdía los textos extraídos y los PDF).

## 2026-11-08 — Roborazzi para las capturas de la UI
**Decisión:** capturas de los componentes en la JVM con Roborazzi 1.78.0 sobre Robolectric 4.17 (`@Config(sdk = [36])`, 411 dp, 420 dpi), en claro y oscuro, y la barra superior e inferior al 130 %. Se graban con `recordRoborazziDebug`, se commitean en `app/src/test/screenshots/` y el CI las verifica con `verifyRoborazziDebug`.
**Notas:** `roborazzi-compose` registra su propia actividad en Robolectric, así que no hace falta `ui-test-manifest` (metería una actividad exported). En JDK nuevos Robolectric necesita `--add-opens java.base/java.io` y `--add-exports java.base/jdk.internal.access` (solo en las pruebas JVM). Para verificar de verdad en local: `--rerun-tasks`, si no Gradle saca el resultado de la caché.
**Descartado:** Paparazzi (no se probó) y capturas en el teléfono para comparar (lentas y dependen del tema del sistema).

## 2026-11-08 — Room 3 para la base de la app
**Decisión:** Room 3.0.3 (`androidx.room3`, KSP 2.3.13, `BundledSQLiteDriver` de `sqlite-bundled` 2.7.1), `JustStudyDatabase` v1 con `exportSchema` (esquema en `core/data/schemas/`). Las 18 entidades, sus DAO y el esquema del respaldo se generan desde `models.py` del web (`tools/data/gen_room_entities.py`), con las mismas columnas; fechas en epoch ms UTC y JSON como texto.
**Por qué:** la PoC 3 (entrada de Room más abajo) y la tarea 5: compila con Kotlin 2.4.0 y AGP 9.5.1, y el esquema generado es idéntico al de la PoC.
**Descartado:** escribir las entidades a mano (se desincronizan del web).

## 2026-11-08 — Navigation 3 con una pila por pestaña
**Decisión:** Navigation 3 1.2.1 (`navigation3-runtime` y `-ui`), sin librerías extra: una pila por pestaña (receta *multiple back stacks*), "exit through home", volver a tocar la pestaña activa la deja en su raíz, y Grammar, Calendar y Settings se apilan encima de la pestaña actual. Las pilas se guardan con `rememberSaveable` por nombre de enum (sin kotlinx-serialization). Back predictivo activado (`enableOnBackInvokedCallback`).
**Por qué:** tarea 3: `NavigationTest` 6/6 en el OPPO.
**Notas:** el gesto de Back predictivo no se pudo ver: el OPPO usa navegación de 3 botones y cambiarlo es un ajuste del teléfono.
**Descartado:** Navigation 2 (plan, punto 5).

## 2026-11-08 — Kotlin 2.4.0
**Decisión:** Kotlin 2.4.0 en todo el proyecto (el KGP se fija desde el catálogo en el `buildscript` raíz; el plugin de Compose con la misma versión). AGP 9.5.1, Compose BOM 2026.09.00, Hilt 2.60.1, KSP 2.3.13 y Room 3.0.3 compilan con él.
**Por qué:** ML Kit genai-prompt 1.0.0-beta5 (Gemini Nano, fase 6) está compilado con metadatos de Kotlin 2.4; el Kotlin que trae AGP 9.5 (2.2) no lo lee. Se fija ya para no cambiarlo dos veces.
**Descartado:** genai-prompt beta4 con Kotlin 2.3.

## 2026-11-08 — Gemma 4 E2B no hace falta
**Decisión:** la tarea 4 de `docs/POC_PLAN.md` (Gemma 4 E2B con LiteRT-LM) se descarta. No hay nivel 2 de IA.
**Por qué:** Nano pasó la PoC 2: está disponible en el OPPO, funciona sin `INTERNET` y en modo avión, y cumple la latencia (ver la entrada siguiente). La tarea 4 solo tocaba si Nano no estaba, no funcionaba sin red o fallaba la latencia.
**Descartado:** probar Gemma solo para mejorar calificar por significado (~2.6 GB más en el teléfono para un uso que ya funciona como "solo aprobar").

## 2026-11-08 — Gemini Nano (ML Kit genai-prompt 1.0.0-beta5) como nivel 1
**Decisión:** la IA del teléfono es Gemini Nano por ML Kit Prompt API (`com.google.mlkit:genai-prompt` 1.0.0-beta5), sin `INTERNET`. Por uso (plan, punto 10.1):
- **Sí:** Coach, explicación (explicar tu error, Grammar a), preguntas Multiple choice y Teacher con fragmentos.
- **Calificar por significado** (Quiz y Type the answer): **solo para aprobar**. El umbral de aciertos no aplica: solo actúa cuando las reglas ya rechazaron, así que lo que importa son los falsos positivos.
- **Sin medir:** notas desordenadas y frase de práctica; se miden en la fase 6.

**Por qué** (PoC 2, `docs/poc/2-nano.md`, OPPO, build debug; 150 llamadas con wifi y 50 en modo avión):
- `AVAILABLE` tras la descarga por AICore; `INTERNET` y `ACCESS_NETWORK_STATE` fuera del manifiesto unido; 50/50 llamadas responden en modo avión con el wifi apagado.
- Coach: 30/30 válidos, p90 1.5 s. Explicación: 27/30 válidas, primer token p50 0.39 s, total p90 3.3 s. Multiple choice: 28/30 válidas.
- Calificar por significado: **0 % de falsos positivos** (0/30), **67 % de aciertos** (40/60): aprueba ~1/3 de los sinónimos que las reglas rechazan. p90 1.3 s.
- `BUSY`: 8/57 sin pausa; 0 con 2 s de pausa.

**Reglas obligatorias:**
- Prompt de sistema: "You are an English-speaking tutor. Write your whole answer in English". Sin él, Nano explicó en coreano (6/30 válidas).
- Pausa de 2 s entre llamadas y, con `BUSY`, esperar lo que pide AICore (5 s si nada) y reintentar una vez.
- Solo con la app en primer plano: en segundo plano o con la pantalla bloqueada AICore da el error 30 (`BACKGROUND_USE_BLOCKED`).

**Descartado:** calificar por significado como juez completo (no llega al 90 % de aciertos) y Gemma 4 E2B como nivel 2 (entrada anterior).

## 2026-11-08 — Room + formato .jsbackup.zip v1 para el respaldo
**Decisión:** la base de la app es Room 3 (`androidx.room3` 3.0.3, KSP, `BundledSQLiteDriver` de `sqlite-bundled` 2.7.0). El formato del respaldo es `.jsbackup.zip` v1 (`docs/POC_PLAN.md`, *Formato del respaldo*): un JSONL por tabla con filas y sha256 en `manifest.json`, y fechas ISO-8601 UTC con `Z`.
**Por qué** (PoC 3, `docs/poc/3-room.md`, tu respaldo real en el OPPO, build debug, dos ejecuciones):
- 18/18 tablas y 1265/1265 filas iguales al manifiesto, con 0 errores.
- Ida y vuelta 18/18 JSONL idénticos byte a byte.
- 3/3 ZIP corruptos o a medias (sha256 mal, tabla que falta, fila mala en la última tabla) dejan la base con 0 filas: la transacción se deshace.
- Importación en **247–390 ms** y PSS pico de **52–99 MB**; `.db` de 326 KB.
- 1564/1564 fechas en UTC. La racha (2 = 2) y los minutos y preguntas por día de los últimos 30 días (30/30) son iguales a la web.
**Notas:**
- La librería nativa de SQLite (`sqlite-bundled`) va en la app, no solo en las pruebas: las pruebas instrumentadas corren en el proceso de la app y, si no, falla con `UnsatisfiedLinkError`.
- El importador de la PoC (rama `poc/3-room`) no se reutiliza: se rehace limpio en `core/data` en la fase 2. Lo que se conserva es el método: verificar los sha256 antes de escribir, una sola transacción, lectura línea a línea y exportación con el formato exacto de `json.dumps` de Python.
**Descartado:** un formato propio distinto del de la tarea 0 (obligaría a otro exportador en la web) y las DAOs por tabla para importar (el SQL se genera desde el esquema).

## 2026-11-08 — MuPDF 1.28.5 para extraer PDFs
**Decisión:** el lector de PDF en Android es MuPDF (`com.artifex.mupdf:fitz` 1.28.5, de `maven.ghostscript.com`). Las tablas rejilladas se reconstruyen con un detector propio a partir de los trazos (el del spike), ampliado en la fase 4.
**Por qué** (PoC 1, `docs/poc/1-mupdf.md`, en el OPPO, build debug): frente a PyMuPDF 1.28.2 de la web, **100 %** de páginas con el mismo número de letras y el mismo texto (11/11 de los PDFs de prueba y 50/50 de tus 4 PDFs; 49 851 letras). `size`, `bold` y `font` coinciden en todas las letras, la bbox difiere 0.00 pt, imágenes y dibujos coinciden en 61/61 y 63/63 páginas, y los errores (`PdfError`) dan 8/8 con el mismo mensaje. Tiempo por página: p50 10.9 ms y p90 17.3 ms. PSS pico de 95 MB con el PDF más grande. Tablas: 2/2 y 24/24 celdas iguales a pdfplumber, pero solo en un PDF sintético, porque ningún PDF real tiene tablas. La AAR no pide permisos y trae `arm64-v8a`.
**Notas:**
- (a) La versión de MuPDF queda fija en `gradle/libs.versions.toml` y no se sube sin repasar las pruebas doradas (`golden/parser_raw`): la AAR y PyMuPDF ya llevan parches distintos (1.28.5 frente a 1.28.2), y hoy dan lo mismo.
- (b) En la fase 4 hay que medir con el perfilador la memoria al procesar 10 PDFs seguidos, con un límite de **300 MB**. En la PoC, el proceso de pruebas llegó a 335 MB con 11 PDFs seguidos (probablemente retención de la propia prueba; sin comprobar).
**Descartado:** PdfBox-Android (plan, punto 11), que no hizo falta probar porque las letras cumplieron todos los criterios.

## 2026-11-07 — La fase 2 empieza configurando Compose
**Decisión:** el proyecto se creó con la plantilla *No Activity* y no trae Compose. Lo primero de la fase 2 es configurarlo: BOM de Compose, plugin `org.jetbrains.kotlin.plugin.compose` y tema Material 3. Hasta entonces `MainActivity` es un marcador provisional (AppCompat + `TextView`).
**Por qué:** la fase 0 solo deja la base segura y que la APK abra en el OPPO; las pantallas y el tema llegan con el diseño de la fase 2.
**Descartado:** configurar Compose ya en la fase 0 (adelanta trabajo de la fase 2 sin diseño).

## 2026-11-07 — Sin `ProfileInstallReceiver` hasta la fase 7
**Decisión:** el manifiesto quita `androidx.profileinstaller.ProfileInstallReceiver` (`tools:node="remove"`, con `tools:ignore="MissingClass"` porque la clase solo está en runtime). En la fase 7 vuelve, **solo en un build type de benchmark**, para medir y generar Baseline Profiles con macrobenchmark.
**Por qué:** la librería lo declara `exported="true"` (protegido con `DUMP`) y el plan (punto 8) exige que solo la actividad principal sea exported. El perfil se sigue instalando al arrancar mediante `ProfileInstallerInitializer`.
**Descartado:** dejarlo exported en todos los builds.
