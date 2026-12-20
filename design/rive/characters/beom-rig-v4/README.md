# Beom rig v4: Fase 1 (arte maestro y conexiones anatómicas)

La pose 03 (sentado neutral) de `referencia/beom_10poses.webp` es el **master** y el Idle por defecto.
Las otras 9 poses son destinos de animación, no ilustraciones aparte.
`beom-anim-v3` no se tocó.

## Archivos
- `vectorcraft/beom_master.vectorcraft` y `.svg`: master en vector, editable.
  - 19 capas (17 partes y 2 tapas de hombro), una por hueso futuro.
  - Cada capa lleva `data-pivot`.
  - 193 formas y 13 062 anclas. La v3 tenía unas 1 206 formas y unos 65 000 vértices.
- `vectorcraft/beom_alternates.vectorcraft` y `.svg`: 19 piezas alternativas (165 formas y 8 829 anclas), cortadas de las otras poses y escaladas al tamaño de la cabeza del master:
  - ojos felices, dormidos, enojados, guiño y abiertos
  - boca abierta, puchero y gatuna
  - pata levantada y plantas con almohadillas
  - marcas ! y de enojo, Zzz
  - corazón
- `laminas/`:
  1. master Idle
  2. original frente al vector (más el detalle de la cara)
  3. partes separadas
  4. anatomía, solapes y pivotes
  5. soporte de las 9 poses
- `tools/`: todo se rehace con scripts.
  1. `master_parts.py` corta y completa las partes en raster. Comprueba que, apiladas, devuelven el original (diferencia media de 0,09).
  2. `vc_master.py` las calca, une, ajusta a la paleta y simplifica con VectorCraft.
  3. `alt_parts.py` corta las piezas alternativas.
  4. `vlayers.py` y `laminas.py` generan las láminas.
  - Datos: `anatomy.json` (orden, pivotes y jerarquía), `poses_preview.json` y `stress.json`.

## Anatomía
- Jerarquía:
  - `torso` → cabeza, brazos, muslos y cola
  - `head` → orejas, ojos, nariz y boca
  - `arm` → pata
  - `thigh` → pie
- Cada parte está completa y dibuja también lo que queda oculto bajo su vecina. Así una articulación nunca se abre al girar.
  - Tapas redondas en los hombros (`capL` y `capR`, bajo el torso).
  - Parte de arriba de los muslos, extremo de las muñecas y base de la cola bajo el muslo.
- El contorno queda abierto donde la parte se mete bajo otra. Las rayas terminan bajo el solape.
- Un estado puede subir un brazo o una pata por encima de la cabeza cambiando el orden de dibujo.

## Pendiente o conocido (para la Fase 2)
- Necesitan una variante de cuerpo que se hará en su fase:
  - 01 brazos cruzados: hueso de codo y antebrazo
  - 04 acostado
  - 08 al acecho
  - 05, perfil de 3/4: cabeza con skin
- El vector usa rellenos planos de la paleta de Beom. La sombra suave del PNG queda en 2 o 3 tonos (diferencia media de 8,2/255).
- Hay una muesca pequeña en el hombro derecho y un fragmento suelto junto a `eyeR`. Se limpian al montar el rig.
