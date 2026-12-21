# Conceptos v2 — Beom 범, Deung 등 y Dal 달

Propuestas de diseño (11 dic 2026). Lienzo con todo: «Beom, Deung y Dal: conceptos v2» en claude.ai.
Nada de esto sustituye todavía a `design/rive/beom/art/*.svg`: son conceptos para elegir.

## Archivos
- `beom_<concepto>.svg` — los 8 conceptos: baekho, seonbi (hanbok + gat), seollal, minhwa, sticker, rayo, crepusculo, taekwondo.
- `beom_paleta_<tono>.svg` — Baekho en 6 paletas: hielo, nieve, gris, crema, lavanda, ambar.
- `beom_expr_<estado>.svg` — poses del juego: acierto (A2/A3), fallo (A4), piensa (A12), escucha (A11), racha, sorpresa (NEW), duerme (A9), companero.
- `beom_ojos_*.svg`, `beom_boca_*.svg` — recortes de cada estado de ojos y boca.
- `deung_<concepto>.svg` — cheongsa (청사초롱), lotus (연등), round, dokkaebi (도깨비불).
- `dal_<concepto>.svg` — classic, jar (달항아리), rabbit (옥토끼), crescent (초승달); `dal_estado_*.svg` — calm, nervous, sleepy, proud, laugh.
- `trio_recomendado.svg` — los tres juntos sobre el cielo de Games.

## Capas (Beom)
Lienzo 400 × 510 (viewBox 0 -30 400 510), suelo en y = 450, simétrico en x = 200.
Cada parte es un `<g id="<concepto>-<parte>">`:
`shadow`, `tail` (raíz 262,424), `body` (+ `ruff`, `feet`; squash/stretch desde 200,446),
`armL` / `armR` (hombro 150,298 / 250,298), `head` (cuello 200,272; escala 1.1 desde la barbilla 200,274),
`earL` / `earR` (base), `eyes-<estado>`, `muzzle`, `mouth-<estado>`, y aparte `outfit`, `gat`, `gatkkeun`, `jobawi`, `headband`, `backpack`, `prop-*`, `fx`.
Las rayas van recortadas con `clipPath` al contorno; al importar en Rive revisa que el recorte se mantenga.
Las bandas de la cola son un trazo discontinuo (`stroke-dasharray` con `pathLength`), así siguen la curva al animarla.

Deung y Dal: lienzo 300 × 340 / 300 × 320, con `halo`, `face` y cada pieza (`cap`, `silk`, `frame`, `tasselL/R`, `flame`, `armL/R`, `disc`, `craters`, `cloud`…) en su propio grupo.
