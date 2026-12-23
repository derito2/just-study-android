# Ficha: la barra editable en media luna

Decisiones del dueño (2026-12-21). Boceto interactivo: `qa/inbox/barra/prototipo.html` (se abre en el navegador; tiene cámara lenta). **El boceto manda en el movimiento; esta ficha, en las medidas y en lo que hace cada cosa.** La página de fondo del boceto es relleno: no rediseña ninguna pantalla.

**Se hace con Compose, sin Rive.** La forma sigue al dedo, su ancho depende del teléfono y los iconos cambian de sitio: un `Path` propio lo hace mejor que un archivo de Rive.

## 1 · Qué es

- La barra cerrada es la de hoy (D0212-3…9): 5 sitios, 68 dp más el inset, burbuja y muesca. **Sus medidas no cambian.**
- Al deslizarla hacia arriba crece y se vuelve una media luna con **tres capas y 14 iconos**:

| Capa | Sitios | Iconos al empezar |
|---|---|---|
| 1 (arriba): los de la barra | 5 | Dash · Library · Flash · Quiz · Teacher |
| 2 (en medio) | 3 | Games · Grammar · Calendar |
| 3 (abajo, gira) | 6 | LLab · GLab · Mistakes · Reader · MStudy · Notes |

- Iconos Lucide y nombres, los que ya usa la app (`JsBottomBar`, `MoreSheet`, `BetaFeature`). Bajo el icono van cortos LLab (Listening Lab), GLab (Grammar Lab), Mistakes (My Mistakes) y MStudy (Music Study); sus pantallas conservan el título completo (D0213-4). TalkBack dice el nombre completo («Dashboard», «Flashcards», «Listening Lab»).
- Dónde se ve la barra: sección 2.
- **Ni More, ni Settings, ni Quiz Guide tienen icono en la barra.**
- **More (☰)** se queda como está, en la cabecera, con **Quiz Guide, Dark mode y Settings**. Salen Calendar, Games, Grammar y Beta. El menú Beta (`BetaScreen`) se queda sin entrada: **no se borra su código** (el dueño rediseñará More más adelante).

## 2 · Qué hace cada gesto

| Gesto | Resultado |
|---|---|
| Deslizar la barra cerrada hacia arriba | La barra sigue al dedo y se abre |
| Tocar un icono (sin arrastrar), abierta o cerrada | Entra en su pantalla. Si estaba abierta, se cierra a la vez |
| Arrastrar la capa 3 a los lados | Gira sin fin, con inercia, y se para con un icono en el centro |
| Mantener pulsado un icono y arrastrarlo a otro | Se intercambian, entre capas o en la misma. Dashboard no: siempre es el primero (D0214-10) |
| Soltarlo donde no hay otro icono | Vuelve a su sitio |
| Deslizar hacia abajo sobre la media luna, tocar fuera o Atrás | Se cierra |

### Dónde se ve la barra

| Con barra | Sin barra, igual que hoy |
|---|---|
| Las 5 pestañas, Grammar, Calendar, Settings y Quiz Guide (como hoy) | Games |
| **Nuevo:** Listening Lab, Grammar Lab, My Mistakes, Reader, Music Study y Notes, abiertas desde su icono | Sesión de Flashcards, pregunta del Quiz, Results y All vocabulary |
| | Las pantallas que se abren desde otra: Add a Song, Check the Lyrics, la canción, Song Words, Write a Note, Where It Goes, y Grammar Lab, Listening Lab o Reader abiertas desde My Mistakes o Notes |

- **Las de la columna derecha no cambian en nada**: ni la barra, ni su flecha, X o pausa, ni sus diálogos.
- Con el teclado abierto, la barra queda detrás de él, como hoy en Teacher.

### Entrar y salir

- **Se quita la flecha atrás de todas las pantallas con barra** (Grammar, Calendar, Settings, Quiz Guide y las seis de Beta). De ellas se sale tocando otro icono. El título ocupa el sitio de siempre en las pantallas sin flecha.
- **Excepción, Reader:** con un documento abierto **conserva su flecha**, que vuelve a la lista de documentos, como hoy (y Atrás del teléfono, igual). En la lista no hay flecha.
- El botón Atrás del teléfono funciona en ellas como hoy en las pestañas: lleva a Dash. En Settings y Quiz Guide quita esa pantalla, como hoy.
- **13 destinos con su propia pila**, como hoy las 5 pestañas: esas 5, Grammar, Calendar y las seis de Beta (directas, sin pasar por el menú Beta). **Games** se abre como hoy: encima del destino actual, sin barra; al terminar vuelve ahí.
- Al volver a un destino está como se dejó. Al salir de Listening Lab se pausan el audio y el micrófono: nada suena ni escucha en otro destino.
- **Tocar el icono del destino en el que ya estás** lleva a su primera pantalla. En Reader, a la lista de documentos.
- Los botones *Done* de Listening Lab (Hands-free) y del resumen de Grammar Lab hoy cierran la pantalla; abiertas desde su icono, vuelven a su principio.
- Settings y Quiz Guide se abren desde More encima del destino actual. Cualquier icono las quita, también el del destino que hay debajo.
- **Nada queda tapado** en las seis de Beta: sus controles fijos de abajo dejan libre la barra y los 20 dp que sobresale la burbuja (`BarBubbleRise`), como Teacher, solo sin teclado.

### La burbuja

- Marca el destino abierto. Games nunca la lleva, porque allí no hay barra.
- **Si el destino no está en la capa 1, o si está abierto Settings o Quiz Guide, la barra se queda lisa**, sin burbuja ni muesca.
- Abierta, la pantalla actual lleva un círculo `navActive` de 38 dp detrás de su icono, en la capa que sea.
- **Los toques de fuera** solo cierran; no llegan a la pantalla de debajo.
- La media luna se abre en cualquier pantalla con barra. No se abre con el teclado abierto. Si la app se recrea, vuelve cerrada.

## 3 · Medidas de la media luna

`w` = ancho de la barra; `y0` = borde de arriba de la barra cerrada; `cx = w/2`. Los ángulos se miden desde la horizontal derecha.

| Pieza | Medida |
|---|---|
| Media luna | Semicírculo de radio `w/2`, centro (`cx`, `y0 − 44`); de ahí hacia abajo, recta hasta el borde. Color `action` |
| Capa 1 | Iconos a radio `w/2 − 40`, en 170°, 130°, 90°, 50° y 10° |
| Fondo de la capa 2 | Semicírculo de radio 126, mismo centro. Color #0A55B8 (token nuevo) |
| Capa 2 | Iconos a radio 86, en 150°, 90° y 30° |
| Fondo de la capa 3 | Arco de radio 452, con su punto más alto en `y0 − 30`. Color #003A85 (token nuevo) |
| Capa 3 | Iconos sobre un arco de radio 420, con el más alto en `y0 + 2`, separados 87 dp por el arco. Se ven 5; más allá se funden |
| Icono | 24 dp, trazo 2 (el actual, 2,5); título `navLabel` 11 sp, blanco, una línea con «…», 84 dp como mucho |
| Zona táctil | 48 dp o más |
| Oscurecer la pantalla | `scrim`, según cuánto está abierta |

En claro y oscuro los azules son los mismos.

## 4 · Movimiento

Un valor `p` (0 cerrada, 1 abierta) lo mueve todo. Con el dedo, 225 dp de recorrido = de 0 a 1; pasado el 1 hay resistencia.

- **Líquido:**
  - el centro va por delante de los lados: para cada x, `avance = suave(1,6·p − 0,6·d)`, con `d` de 0 en el centro a 1 en el borde (fórmula exacta en `e01` del boceto);
  - encima, una onda en el borde: 42 puntos unidos por muelles (vecinos 2600, vuelta 330, freno 15), empujados por la velocidad de `p`, y un bulto suave bajo el dedo. Nunca más de ±34 dp.
- **Al soltar:** se abre o se cierra según la velocidad (0,35 px/ms) o, si va lento, según dónde esté (abrir desde 0,32; cerrar por debajo de 0,72). Muelle: rigidez 289 y amortiguación 0,62 al abrir; 324 y 0,66 al cerrar. Hereda la velocidad del dedo.
- **Entrada de las capas:** la 2 aparece desde p 0,3 y la 3 desde 0,42, subiendo y creciendo con un pequeño rebote.
- **El encaje, la primera vez que llega a su sitio:**
  - abierta: la media luna se aplasta un 2,8 % y vuelve, su borde se ilumina (#8AB8FF, 0,5 s) y los iconos hacen un pop en cadena, 20 ms entre uno y otro;
  - cerrada: el borde ondula y se ilumina, y solo hace pop el icono de la burbuja.
- **Icono levantado** (a los 330 ms sin moverse más de 9 dp):
  - círculo `navActive` de 50 dp con sombra, escala 1,3, 30 dp por encima del dedo y **el título encima del círculo**;
  - su sitio queda como un hueco de línea discontinua;
  - **en los demás tiembla solo el dibujo del icono (±5°). Los títulos no se mueven nunca con el temblor**;
  - el de destino se ilumina, se encoge a 0,84 y se aparta 9 dp hacia el hueco;
  - con el dedo a menos de 46 dp de un lado de la capa 3, esa capa gira sola.
- **Intercambio:** los dos vuelan a su sitio nuevo en curva (muelles distintos en x y en y) y al llegar hacen pop y un anillo que se abre.
- **Con *Quitar animaciones*:** todo salta a su sitio, sin onda, temblor, pop ni destello. Los gestos funcionan igual.
- **El teléfono no vibra nunca.** Ojo: `combinedClickable` vibra con la pulsación larga; no usarlo aquí o quitarle la vibración.

## 5 · Cómo encaja en el código

- La media luna se dibuja en una capa de **pantalla completa por encima del `Scaffold`** (`AppScaffold`). El `Scaffold` sigue reservando el alto de la barra cerrada: abrirla no mueve ni recoloca la pantalla.
- `p`, la onda y las posiciones se leen **solo al dibujar o colocar** (`drawBehind`, `graphicsLayer`, `offset {}`), sin recomponer en cada fotograma. Los `Path` se reutilizan. El bucle de fotogramas se para cuando todo está quieto. Sin `RenderEffect` ni desenfoques.
- Un solo catálogo con los 14 destinos: id estable, título, nombre para TalkBack, icono y qué abre. `TopLevel` pasa de 5 a 13; Games sigue siendo `Screen.Games`. El orden es una lista de 14 ids: sitios 0–4 capa 1, 5–7 capa 2, 8–13 capa 3.
- Las pantallas se colocan encima de la barra con `consumeWindowInsets(padding)`, como hoy.
- El orden se guarda en `UserPrefs` (DataStore), con ids estables. Al leerlo se quitan los desconocidos y los repetidos y se añaden al final los que falten. No va en el respaldo.
- **TalkBack:** la barra tiene la acción «Show all screens», que la abre, y la media luna, «Close». Dentro, cada icono es un botón con su nombre. Es imprescindible: Games, Grammar, Calendar y las pantallas de Beta ya no están en More. Intercambiar con TalkBack no entra.

## 6 · Lo que no cambia

El aspecto de la barra cerrada, el diseño de las pantallas, las que hoy no tienen barra y las demás formas de abrir Settings (Library, Music Reader). De las cabeceras solo se quita la flecha que sale de la pantalla. En `design/beta.md`, `music.md` y `notes.md`, «sin barra inferior y con flecha atrás» deja de valer para sus pantallas principales.
