# Ficha: Dashboard (Fase 3)

**Capturas:**
- `design/png/dashboard.png`: lo que se ve al abrir;
- `design/png/dashboard-full.png`: la página entera;
- `design/png/dashboard-dark.png`: oscuro;
- `design/png/dashboard-empty.png`: sin estudiar hoy y sin datos de quiz.

Base: `design/shell.md` (tema, JsTopBar, JsBottomBar, StickerButton y estados). Valores exactos en `design/tokens.json`.

**Pantalla de referencia:** 411 × 905 dp. Margen lateral de 16 dp, 12 dp entre bloques y desplazamiento vertical. La barra inferior y la del sistema (3 botones) son las de `shell.md`.

## Orden

1. **JsTopBar:** Dashboard · 대시보드; *No excuses. This is where you really stand.* · *변명은 없어. 이게 진짜 네 실력이야.*
2. **Cuatro KPI** en una cuadrícula de 2 × 2, con 12 dp entre ellos.
3. **Today's session**, sobre tu foto.
4. **Calendario del mes**, compacto.
5. **Progress:** la gráfica.

## 1 · KPI (StatTile)

Medidas, colores y movimiento: `design/kpis-etiqueta.md` (D0216). Tarjeta plana `kpi-face`, sin borde, radio 18; las cuatro miden siempre lo mismo (80 dp como mínimo). Título `label-caps`, número de 24 sp (800) con su unidad a 14 sp y, montada en el borde de abajo, una etiqueta redonda (en la racha, Deung).

| KPI | Valor | Etiqueta |
|---|---|---|
| Study streak | `"{n} day"` / `"{n} days"` | Ninguna: Deung, con su borde y su laurel del color del nivel, igual que el título (`design/racha-deung/RACHA_DEUNG.md`, D0217). Cada vez que entras al Dashboard hace una de sus siete escenas (2,5 s) y se queda quieto; con menos de 7 días, duerme. Si la racha sube respecto a la última visita, el número da un salto (`bump`: escala 1.15, 280 ms, spring). |
| Study time | el total, con el formato de `studyTime` de la web (`"6 h 40 min"`) | Lo de los últimos 7 días: `"1 h 45 min this week"` (sesiones y Games). |
| Words learned/wk (TalkBack: «Words learned this week») | `"{n} word(s)"` | El porcentaje frente a la semana anterior, con su flecha: verde si sube, roja si baja, gris si es igual. *new this week* en verde y *none yet this week* en gris (P-12). |
| Quiz accuracy/wk (TalkBack: «Quiz accuracy this week») | `"84%"` | Igual que la anterior. |

- **Cargando:** cada valor muestra `—`, sin etiqueta y con el mismo tamaño.
- **Error:** el recuadro de error de `shell.md` encima de los KPI, con *Try again*.

TalkBack lee *"Up/Down vs last week: +12%"* y, en Study time, *"1 h 45 min this week"*.

## 2 · Today's session (TodayHero)

- **Fondo:** tu foto `dashboard.jpeg`, recortada (Crop) con alineación vertical 0.72 y el velo `photo-veil` encima. Radio 12, relleno de 16 × 20 dp y texto blanco. Si no hay foto, el degradado `hero-indigo → hero-violet (30 %) → hero-sky`.
- **Título:** `label-caps` en `on-hero-soft`: *Today's session* · 오늘의 공부.
- **Con estudio hoy:** cuatro columnas, *Questions 문제 · Accuracy 정확도 · Cards 카드 · Time 시간*. Etiqueta de 12 sp en `on-hero-soft` y valor de 24 sp (800).
- **Sin estudio hoy:** una línea de 16 sp (700): *Study Dumbass!! Obsession!!*
- **Fix this next** · 다음에 고칠 것 (`label-caps`, `on-hero-soft`):
  - El tema más débil, en coreano: 20 sp, 800.
  - Etiqueta de prioridad (`label-caps`, radio 12):
    - `! High priority`: fondo `priority-high-on-photo`, texto `wrong`;
    - `~ Medium priority`: fondo `priority-medium-on-photo`, texto `fill-warn`;
    - `✓ Low priority`: fondo `priority-low-on-photo`, texto `correct`.
  - Debajo, los motivos separados por " · " (14 sp, `on-hero-soft`) y *"Also: …"* con los temas siguientes (12 sp).
  - Botones **más pequeños que Small** (petición del usuario): 32 dp visibles + canto de 3 dp, relleno de 4 × 10 dp, texto de 11 sp y coreano de 10 sp, con zona táctil de 48 dp. **Practice this** · 연습하기 (`Go`; crea un quiz de 5 preguntas de ese tema y abre Quiz), el separador 아니면 (13 sp, 700, `on-hero-soft`, decorativo) y **Ask what to do** · 뭘 할지 묻기 (`Action`; abre Teacher en modo *What should I study?*).
  - Sin datos de quiz: *Answer some quiz questions first. I can't read your mind.* y ningún botón.

## 3 · Calendario del mes (compacto)

- **Contenedor:** Card con relleno de 12 × 16 dp.
- **Título:** solo el año y el mes en coreano, *2026년 11월* (14 sp, 700, `ink`: blanco en oscuro). Sin el nombre del mes en inglés.
- **Días de la semana:** 월화수목금토일 (12 sp, `muted`). La semana empieza en lunes.
- **Celdas:** 26 dp de alto, radio 8 y 4 dp de separación. Número de 12 sp (500) y símbolo de 10 sp al 75 %:
  - ✓ (80 % o más): `correct-fill` y `correct`;
  - ~ (50–79 %): `warn-fill` y `fill-warn`;
  - ! (menos del 50 %): `wrong-fill` y `wrong`;
  - sin estudio: `canvas` y `muted`.
- **Hoy:** aro interior de 2 dp `brand`.
- **Leyenda:** 11 sp en `muted`.

## 4 · Progress (gráfica, como en la web)

Captura: `design/png/dashboard-full.png`. La pantalla Progress no existe en el móvil (tampoco está en el menú de la web): todo el progreso se ve aquí.

- **Contenedor:** Card con relleno de 16 dp y título *Progress* · 진도.
- **Selector:** ~~SelectedGroup Small *Day 일 · Week 주 · Month 월 · Year 년*~~ **0.21.2 (D0212-13): `SlidingPills`**, píldoras 1B (`design/botones.md`) solo en coreano *일 · 주 · 월 · 년* (TalkBack: Day, Week, Month, Year); el azul del elegido es una sola píldora que se desliza (300 ms, `EaseInOut`; con *Quitar animaciones*, salta). El periodo elegido se guarda en DataStore.
- **0.21.2 (D0212-11):** en Today's session, *Practice this* muestra solo **연습하기** y *Ask what to do* solo el inglés. Los dos son 8B; sobre la foto, la cara la desenfoca (`design/botones.md` 1).
- **Gráfica:** 347 × 170 dp. Los cálculos por periodo son los mismos que en la web (`ProgressChart`).
  - **Barras** (eje izquierdo): por periodo, tres barras juntas con la suma de todos tus mazos al cierre del periodo. New flashcards en `count-new`, Learning en `fix` y Due en `wrong`. Radio 2; no se dibuja una barra si su valor es 0.
  - **Líneas:**
    - Study time (min) en `action`, de 2.5 dp con puntos de 2.5 dp;
    - Quiz accuracy (%) en `orange`, de 2.5 dp con puntos de 3 dp, contra el eje derecho (0–100 %);
    - un periodo sin respuestas corta la línea de precisión.
  - **Ejes:** 10 sp, `muted`. La escala izquierda se redondea hacia arriba como en la web (`niceMax`). Las etiquetas de periodo se aclaran para que no se monten (`every`). Rejilla de 1 dp `line`.
  - **Al tocar un periodo:** tooltip (fondo `tooltip`, texto blanco, 12 sp) con el mismo texto que el `<title>` de la web: *"{periodo}: {min} min, quiz {xx} % ({n} answers), flashcards {a} new, {b} learning, {c} due"*.
- **Leyenda** (*Chart legend*, 12 sp, `muted`, puede bajar de línea): *Study time (min)* y *Quiz accuracy (%)* con una raya de 3 dp; *New flashcards*, *Learning* y *Due* con un cuadrado de 12 dp.
- **Sin datos:** el texto centrado *"No study yet in this period."* en `muted`.

## Datos

Los mismos cálculos que la web: el resumen del progreso, el resumen semanal, el calendario del mes y el tema recomendado. Todo sale de Room y se calcula en `:core:data`, fuera del hilo principal; la pantalla solo lee un `StateFlow`. Los días van en la zona del teléfono.
