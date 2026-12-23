# Ficha: los botones nuevos (1B, 8B y 8B redonda)

Decisiones del dueño (2026-12-21 y 22). Boceto que se puede tocar: `qa/inbox/botones/prototipo.html`. **El boceto manda en el aspecto y el movimiento; esta ficha, en qué estilo e idioma lleva cada botón.** Sustituye el aspecto de D0212-10 y D0212-13, los textos de D0212-11 y el botón de SEND de D0212-12.

## 1 · Los tres estilos

Ninguno tiene brillos, degradados ni contorno. Los colores base son los de hoy (`action`, `go`, `fix`, `danger`, `control`).

| | 1B | 8B | 8B redonda |
|---|---|---|---|
| Forma | Píldora | Esquinas de 16 dp (13 dp en Small) | Píldora |
| Cara | Color base al 14 % (28 % en oscuro), transparente | Igual | Igual |
| Canto | No | 5 dp abajo, color base al 46 % (72 % en oscuro) | Igual que 8B |
| Sombra | 14 dp, 5 dp abajo; `#283C78` al 16 % (negro al 30 % en oscuro) | No | No |
| Desenfoque de lo de detrás | 8 dp | 8 dp | 8 dp |
| Al pulsar | Se hace chiquito: escala 0,9 en 160 ms, cara al 26 % (40 % en oscuro), sombra de 3 dp | Baja 5 dp, el canto desaparece y se aplasta: escala 1,05 × 0,86 desde abajo | Igual que 8B |
| Al soltar | 0,9 → 1,02 → 1 en 300 ms | Gelatina de 620 ms (abajo) | Igual que 8B |

- **Gelatina** (desde el centro del borde de abajo): 0 % baja 5 dp y 1,05 × 0,86 · 28 % sube 4 dp y 0,94 × 1,09 · 52 % baja 1 dp y 1,035 × 0,96 · 76 % 0,985 × 1,015 · 100 % en su sitio.
- Un toque rápido también se ve: el estado pulsado dura al menos 130 ms. La acción se lanza al soltar, sin esperar al rebote.
- **Color de la letra y del icono:**

| Color | Claro | Oscuro |
|---|---|---|
| `action` | #0047A0 | #A5C8FF |
| `go` | #2F7A00 | #8BE84A |
| `fix` | #755000 | #FBD04A |
| `danger` | #B52733 | #FFA3A6 |
| gris | #4A5261 | #D5DCE8 (base #8B96B0) |

- **Tamaños, tipografía, anchos y sitio: los de hoy.** El canto cabe dentro del alto total que cada botón tiene ahora; nada de alrededor se mueve.
- **Deshabilitado:** plano, `disabled-fill` y `disabled-ink`, como hoy.
- **El elegido de un grupo** va en `action` lleno con letra blanca; en Progress sigue siendo una píldora que se desliza.
- **Desenfoque:** en todos. Donde detrás hay un solo color, el resultado de desenfocarlo es ese mismo color: se pinta directamente, sin gastar trabajo del teléfono. Donde hay una foto (Today's session y Fix these weaknesses), se desenfoca de verdad.
- **Sobre foto, la letra no cambia:** blanca en Today's session y `on-fix` (oscura) en Fix these weaknesses. Caras y cantos con los valores de oscuro, en los dos modos. La cara de Fix va al 82 %, para que su letra oscura se lea.
- Con *Quitar animaciones*: solo cambia el color al pulsar. Sin vibración.

## 2 · Qué lleva cada botón

«EN» = solo inglés, «KO» = solo coreano, «EN+KO» = las dos líneas, como hoy. **TalkBack dice siempre el inglés.** 8R = 8B redonda.

| Pantalla | Botón | Estilo | Texto |
|---|---|---|---|
| Dashboard | Start a quiz | 8B | KO 퀴즈 시작 |
| | Go to Library | 8B | EN+KO |
| | Practice this | 8B | KO 연습하기 |
| | Ask what to do | 8B | EN |
| | Progress | 1B | KO 일 · 주 · 월 · 년 |
| Library | Choose files / Uploading… | 8R | KO 파일 선택 / 올리는 중… |
| | All vocabulary | 8B | EN+KO |
| | Words · Grammar · Fragments | 1B | EN |
| | Add all, Add | 8R | KO 모두 추가, 추가 |
| | Delete / Cancel (diálogo) | 1B | KO 삭제 / 취소 |
| | Skip / Skip all | 1B | KO 건너뛰기 / 모두 건너뛰기 |
| Flashcards | Create cards / Creating… | 8R | KO 카드 만들기 / 카드 만드는 중… |
| | Settings | 1B | KO 설정 |
| | Yes, delete / Cancel | 1B | KO 삭제 / 취소 |
| | Combine / Cancel | 1B | EN / KO 취소 |
| Sesión | Korean → English, English → Korean, Both | 8R | EN |
| | Show answer | 8R | al azar (sección 4) |
| | Again, Hard, Good, Easy | 8B | al azar (sección 4) |
| | Back to decks (sin cartas) | 8R | KO 덱으로 돌아가기 |
| Quiz | Generate quiz | 8R | KO 퀴즈 만들기 |
| | Practice saved questions | 8B | EN |
| | Fix these weaknesses | 8B | EN+KO |
| Pregunta | Check | 8R | EN |
| | Next question, See results, New quiz | 8R | KO 다음 문제, 결과 보기, 새 퀴즈 |
| | Micrófono | 1B | icono |
| | Show answer | 8R | EN+KO |
| | Try again (también en la parte hablada) | 1B | KO 다시 시도 |
| | Leave / Stay | 1B | EN |
| Teacher | Start quiz | 8B | KO 퀴즈 시작 |
| | Open flashcards | 8R | EN |
| | Create deck | 8R | KO 덱 만들기 |
| Games | Resume, End session, Play again, Play, Done | 8R | KO 계속하기, 끝내기, 다시 하기, 시작, 완료 |
| | Check | 8R | EN |
| | Audio de la ronda | 1B | icono |
| | Ready | 1B | EN |
| | Skip | 1B | KO 건너뛰기 |
| | Example in a phrase, Try again | 1B | KO 예문, 다시 시도 |
| | Go to Library (vacío) | 8B | EN+KO |
| Grammar | Filtros | 1B | EN |
| | AI Explain, Practice sentence | 8R | EN |
| | Open Library (también en Grammar Lab) | 8R | EN |
| Listening Lab | Modos y velocidades | 1B | EN |
| | Replay, Slower | 1B | icono |
| | Start / Pause / Resume | 8R | KO 시작 / 일시정지 / 계속하기 |
| | Check | 8R | EN |
| | Next, Done | 8R | KO 다음, 완료 |
| | Back (sin frases para esas palabras) | 1B | EN |
| Grammar Lab | 1 · 2 · 3 | 1B | |
| | Check | 8R | EN |
| | Next, Done | 8R | KO 다음, 완료 |
| | Explain more | 1B | EN |
| | Practice the ones I missed | 8R | EN |
| My Mistakes | 7 days, 30 days, All | 1B | EN |
| | Quiz me, Make a deck | 8R | KO 퀴즈 하기, 덱 만들기 |
| | Practice this | 8B | KO 연습하기 |
| Reader | Add to deck, Explain this sentence | 8R | EN |
| | Hear sentence, Copy | 1B | EN |
| Music Study | Add a Song | 8R | KO 노래 추가 |
| | Paste Lyrics | 8R | EN |
| | Pick a .txt File, Pick a PDF, filtros | 1B | EN |
| | Continue, Save (todos) | 8R | KO 계속, 저장 |
| | Discard, Keep Editing, Remove, Retry | 1B | EN |
| | Analyze | 8R | KO 분석 |
| | Analyze this Word, Save Word, Open Settings, Study Song Words | 8R | EN |
| | Delete, Cancel, Try again | 1B | KO 삭제, 취소, 다시 시도 |
| | Meaning, Translation, Grammar, Words, Explain (pestañas del análisis) | 1B | EN |
| Notes | Write a Note | 8R | KO 노트 쓰기 |
| | Check / Checking… | 8R | EN |
| | Add / Save | 8R | KO 추가 / 저장 |
| | Add {n} of {m} | 8R | KO 추가 {n}/{m} |
| | Add Anyway | 8R | KO 그래도 추가 |
| | Word · Sentence · Grammar | 1B | EN |
| | Keep, Edit, Clear | 1B | icono |
| | Open, Discard, Keep Editing, Close | 1B | EN |
| | Delete, Cancel | 1B | KO 삭제, 취소 |
| Settings | System · Light · Dark, Download, Replace | 1B | EN |
| | Cancel | 1B | KO 취소 |
| Todas | Try again de los errores | 1B | KO 다시 시도 |
| Beta (menú) | Open | 1B | EN |

**La regla:** dos botones con el mismo título llevan el mismo estilo y el mismo idioma. Si aparece uno que no está aquí, se pregunta.

## 3 · Botones que pasan a ser solo icono

Sin cara, canto ni sombra; zona táctil de 48 dp o más; se encogen a 0,86 al pulsar.

- **− y +** de Retention (Flashcards) y Questions (Quiz). El número sigue en medio.
- **El altavoz** en la sesión, Listening Lab, Reader y la respuesta hablada: 32 dp donde hoy es el círculo grande y 22 dp en los pequeños. **En Games no:** es la pieza central de la ronda y sigue siendo botón (1B).
- **Details del historial del Quiz:** icono Lucide `info` (i en un círculo). TalkBack: «Details».
- **Enviar en Teacher:** el mismo `send-horizontal`, `action` (gris si no se puede enviar). Al enviar, el icono retrocede 5 dp, sale hacia la derecha con 5 partículas de estela y vuelve a entrar por la izquierda, 760 ms en total. Está inspirado en el «send» de Lucide Animated.

## 4 · La sesión de tarjetas

- Cada tarjeta sale entera en inglés o en coreano, al azar: *Show answer* / 정답 보기 y los cuatro de abajo (다시, 어려움, 알맞음, 쉬움). **Nunca los dos idiomas a la vez.**
- El idioma se sortea al salir la tarjeta y no cambia al darle la vuelta, al girar el teléfono ni al volver a la sesión.
- **El tiempo va junto:** 10min, 5h, 3d, 2mo, 1y. Se junta al mostrarlo; `label()` y sus pruebas no cambian.

## 5 · Library

- **Icono de bote de basura** (`trash-2`, 48 dp) a la derecha de All vocabulary, en la misma fila. El botón ocupa el resto.
- **Al tocarlo, modo borrar:** el bote se pone rojo. En cada archivo desaparecen Reprocess, la flecha y Save PDF, y donde estaba Reprocess sale una ✕ roja.
- **La ✕** hace lo mismo que el Delete de hoy: el mismo diálogo, con su casilla de borrar también las tarjetas.
- **Se sale** tocando el bote otra vez, con Atrás o al irse de Library. Después de borrar uno se sigue en el modo. Sin archivos, no hay bote.
- **Se quitan los botones Details y Delete** de los archivos. En el sitio de Details va una **flecha hacia abajo** (`chevron-down`): abre los detalles y se gira hacia arriba; otra vez, los cierra. Si el archivo no está listo, la flecha está deshabilitada, como Details hoy.
- TalkBack: «Delete files» / «Done deleting», «Delete {archivo}», «Details» con su estado abierto o cerrado.

## 6 · Lo que no cambia

☰, flechas y los demás iconos sueltos; opciones del Quiz, fichas y teclas de los juegos, casillas, interruptores, filas, enlaces de texto, las sugerencias de Teacher, la barra de abajo y las sesiones. Nada se mueve de sitio, salvo lo de la sección 5.
