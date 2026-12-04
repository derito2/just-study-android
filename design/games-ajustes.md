# Ficha: ajustes de Games (dueño, 2026-12-04) — GA-01…GA-22

> **Solo esto.** Nada fuera de esta lista cambia: ni otros juegos, ni otras pantallas, ni las reglas de contenido, de puntuación o de niveles, salvo donde lo dice un punto. Manda sobre `design/games.md` y `design/games-minigames.md` donde los contradiga. Los textos van en inglés, con su coreano.

---

## 0 · Reglas comunes a todos los juegos

### GA-01 · Entrar en Games sin trabarse
- Hoy, al tocar Games, la pantalla se congela unos 0,5 s antes de empezar.
- **Primero se mide.** Con el skill *android-profiler* (traza Perfetto en la app QA), Code encuentra qué bloquea el hilo principal, por ejemplo construir el banco de juegos o la escena. **No se arregla a ciegas.**
- **Objetivo:**
  - la escena de Games se ve en ≤ 100 ms desde el toque;
  - ningún fotograma de la transición pasa de 32 ms;
  - el primer juego entra con su intro de siempre en cuanto está listo.
- Si el banco tarda, la escena se ve ya, con la luna y los faroles, mientras se prepara. Nada de pantallas en blanco ni spinners nuevos.
- **Arreglo permitido:** sacar el trabajo del hilo principal o prepararlo antes, en segundo plano y con prioridad baja tras el arranque. **El arranque en frío no puede empeorar** (hoy, mediana de 97 ms).

### GA-02 · El coreano siempre abajo
En toda la pantalla de Games, cualquier texto con versión en coreano (instrucción, subtítulo, etiqueta) va en **dos líneas**: el inglés arriba y el coreano debajo, centrado igual, en el estilo coreano que ya usa. Nunca `inglés · 한국어` en la misma línea.

### GA-03 · El aviso de resultado se cierra a mano (FeedbackRibbon)
- **No avanza solo, ni al ganar ni al perder.** La cinta se queda hasta que tocas **Next** · 다음 (`Go`, Small, a la derecha de la cinta) o tocas la propia cinta. Solo entonces sigue la transición de 480 ms al siguiente juego.
- Tocar fuera de la cinta no hace nada: así puedes mirar el tablero con calma.
- **Todos los errores, no solo uno.**
  - La cinta lista cada elemento mal: *Yours:* lo que pusiste → *Answer:* lo correcto, una fila por error.
  - En el tablero, cada pieza mal se marca con `wrong-border`.
  - Si la lista no cabe, la cinta crece hasta el 40 % del alto del tablero y lo demás se desplaza dentro de ella.
- **Icono de voz de la cinta:** cuando suena la palabra, el icono de volumen y sus barras van en `correct` si la ronda se ganó y en `wrong` si se perdió (hoy, azul).
- Con TalkBack sigue igual: Next.

### GA-04 · Arrastrar y soltar (donde lo dice cada juego)
- **Arrastrar una ficha de la bandeja a un hueco** la coloca. Si el hueco estaba ocupado, la ficha que había vuelve a la bandeja.
- **Arrastrar entre huecos** las intercambia. **Arrastrar una ficha colocada a la bandeja** la devuelve.
- **Mientras arrastras:**
  - la ficha crece a 1.06 con sombra de 8 dp;
  - el hueco que está debajo pone el borde en `brand`.
  
  Al soltar fuera de un hueco, la ficha vuelve con `Fly`.
- Tocar sigue funcionando igual que hoy (accesibilidad).

---

## 1 · Sound Detective · 소리 탐정 (modo C, *Put them in the order you heard.*)

### GA-05 · La animación cabe en su círculo
- Los puntos de sonido pasan de 40 a **56 dp**.
- Mientras suena uno, todo lo que se mueve (escala, VoiceBars, brillo) **queda dentro del círculo**:
  - escala máxima 1.06;
  - VoiceBars en el 60 % central del diámetro.
- El mismo cambio vale en el modo B, que usa los mismos puntos.

### GA-06 · Cuántas veces puedes volver a escuchar
- Debajo del botón de repetir, un **punto por cada repetición que queda**: 8 dp, `brand`, con 6 dp de separación.
- Una repetición gastada se ve como un anillo de 1,5 dp en `muted`.
- Hoy existen, pero no se ven bien. Comprueba en el OPPO que se ven, en claro y en oscuro.

### GA-07 · Arrastrar
GA-04 para las palabras y los huecos numerados.

---

## 2 · Word Scramble · 음절 섞기

### GA-08 · Arrastrar
GA-04 para las sílabas y los huecos.

### GA-09 · Los puntos de intentos, más abajo
Los tres puntos de intentos van **16 dp por debajo** de la fila de huecos, centrados. Hoy se pegan al hueco del medio.

---

## 3 · Memory Flip · 카드 뒤집기

### GA-10 · Reverso con el logo
- El reverso lleva **el logo de la app («JS 한»), tal cual**: el mismo dibujo y los mismos colores del icono del lanzador (`ic_launcher_foreground`). Ocupa el 60 % del ancho de la carta, centrado.
- Sustituye al «한» blanco al 25 %. No se redibuja ni se recolorea.

### GA-11 · Sin etiqueta de idioma
Fuera el «EN» / «한» de la esquina superior izquierda de la carta dada la vuelta.

*(El color del icono de voz de la cinta es GA-03.)*

---

## 4 · Hangul Builder · 글자 만들기

### GA-12 · Casillas iguales
- Todas las casillas del SyllableFrame miden lo mismo: **cuadradas, 40 dp**, con 4 dp entre ellas.
- Se colocan por posición, como hoy:
  - vocal vertical: inicial | vocal;
  - vocal horizontal: inicial encima de la vocal;
  - 받침: debajo (dos casillas si es compuesto).
- El marco crece para que quepan. Ninguna casilla se estira.

---

## 5 · Hangul Typing · 한글 타자

### GA-13 · Del inglés al coreano, en todos los niveles
- Arriba sale **siempre el significado en inglés** (20 sp, 700), y escribes la palabra en coreano. Ya no hay modo de copiar ni modo de memoria.
- **Instrucción:** *Type it in Korean.* con 한국어로 쓰세요 debajo.
- **Niveles:**
  - 1: sin reloj;
  - 2: con reloj;
  - 3: con reloj y también frases cortas (como hoy).

### GA-14 · Tip: cómo empieza
- El botón `lightbulb` (`games.md` §6) sale en todos los niveles.
- El tip enseña **el primer 30 % de los bloques**, redondeado hacia arriba, como mínimo un bloque y nunca la palabra entera:
  - 사과 → *Starts with 사…*;
  - con un solo bloque, solo su consonante inicial: 꽃 → *Starts with ㄲ…*.

### GA-15 · Teclado abajo, donde está el del teléfono (todos los juegos con teclado)
- El HangulKeyboard se pega **al borde inferior de la pantalla**, justo encima del inset de gestos, donde saldría el teclado del sistema.
- Va a todo el ancho, con 4 dp a los lados, y teclas de **52 dp de alto**. El orden 두벌식 y las filas no cambian.
- El espacio que queda se reparte arriba (significado, línea de escritura, ejemplo).
- Vale en **todos los juegos que usan el HangulKeyboard** (Hangul Typing, Hangul Wordle y Crossword; Hangman no lo usa y no cambia), para que el teclado esté siempre en el mismo sitio. En cada juego, lo demás del tablero solo se recoloca arriba; su contenido y sus medidas no cambian.

### GA-16 · *Example in a phrase*
- **Botón:** debajo del inglés, **Example in a phrase**, con 예문 debajo (`Gray`, Small, 240 dp de ancho). Va centrado.
- **Al tocarlo,** aparece debajo una frase coreana que usa la palabra, en `ko-body` (16 sp, más pequeña que el significado), con **la palabra tapada**:
  - solo se tapa la parte que es la palabra: 사과를 → ＿＿를, 갚을게요 → ＿을게요;
  - cada bloque tapado es un hueco subrayado del ancho de un bloque.
  
  Debajo, en `muted` 11 sp, el origen: *From your notes* o *From a song*. Otro toque la oculta.
- **De dónde sale (solo reglas, nunca Nano):**
  1. tus documentos de Library (incluido Notes);
  2. si no hay, las líneas de tus canciones de Music Study.
  
  Busca por la forma base (Lookup / EndingMatch). Elige al azar entre las 5 más cortas, de 40 caracteres como mucho.
- **Si no hay ninguna frase, el botón no sale.** Nada se inventa.
- Ver el ejemplo no cambia la puntuación. Ni la frase ni la letra van a los logs.

---

## 6 · Word Sort · 분류하기

### GA-17 · Todo se coloca y se revisa al final
- **Arrastras** (o tocas ficha y luego caja) **todas** las palabras.
  - No hay aviso al soltar: la ficha se queda donde la pusiste.
  - Hasta colocar la última puedes moverla a otra caja o devolverla a la bandeja (GA-04).
- **Al soltar la última, se revisa todo:**
  - bien: borde `correct-deco`;
  - mal: borde `wrong-border` y, debajo de la ficha, el nombre de su caja correcta (11 sp).
- **Resultado:** 0 fallos → *won*. **Uno o más → *lost***: se pierde la racha y no hay que corregir nada. La cinta lista los errores (GA-03).
- *(Cambia la regla de hoy, que daba *won* con 2 fallos o menos y avisaba en cada ficha.)*

### GA-18 · Títulos centrados
El nombre de cada caja y su coreano van **centrados arriba**. Hoy van arriba a la izquierda.

---

## 7 · Speak It · 말해 보기

### GA-19 · Coreano debajo
- La frase bajo el micrófono queda en dos líneas: **Tap and speak** y su coreano debajo (GA-02).
- Lo mismo para la frase a decir y su traducción, si hoy salen en una sola línea.

### GA-20 · Cuadro *We hear / Your notes* y Skip
- El botón para volver a oír la palabra va **a la derecha de la palabra de *Your notes***, en la misma fila y centrado en vertical.
- **Skip** pasa a `Danger`, el rojo de la app. Tamaño y lugar, igual.

---

## 8 · Word Match · 짝 맞추기

### GA-21 · Más aire entre filas
- Entre las fichas de una misma columna, **20 dp** en lugar de 10. Las columnas ocupan más alto del tablero.
- El ancho de las columnas, el hueco central y el alto de las fichas no cambian.
- Si 6 filas no caben en el OPPO sin desplazar, baja a 16 dp.

---

## 9 · Sentence Builder · 문장 만들기

### GA-22 · Arrastrar, sin Check y sin punto
- **Arrastrar:** GA-04.
- **Sin el botón Check:** se revisa solo cuando todos los huecos están llenos, en el orden que sea. Los resultados *won* / *neutral* / *lost* siguen las reglas de hoy.
- **Sin el punto** (ni otro signo final) después de los huecos. La frase de la cinta sí lo lleva.

---

## 10 · Word Recall · 순서 기억하기

*Tap them in the same order.* va con 같은 순서로 누르세요 debajo (GA-02).
