# Ficha: Games en modo claro — atardecer (Fase 17)

> **Modo oscuro: nada cambia.** Sus capturas deben ser idénticas (si cambia una, **para**).
> **Modo claro:** solo la escena de Games (cielo, montañas, astro, niebla, suelo, fogata, faroles y partículas). El tablero, las piezas, la cinta y el resto de la app en claro no cambian.
> Colores nuevos: el grupo `dusk` de `tokens.json` (solo modo claro). Todos son tonos apagados, sin saturación alta: nada chillón ni neón.

## 1 · Paleta `dusk`

| Token | Hex | Uso |
|---|---|---|
| `dusk-top` | `#C99AAE` | cielo arriba (rosa polvo) |
| `dusk-mid` | `#E9AD8E` | cielo medio (albaricoque suave) |
| `dusk-low` | `#F4D2AE` | horizonte (dorado pálido) |
| `dusk-glow` | `#F7C79A` | resplandor del horizonte, al 35 % → 0 % |
| `sun-core` | `#FFF1D6` | centro del sol |
| `sun-edge` | `#F6BE8A` | borde del sol |
| `dusk-far` | `#C58E97` | montaña lejana, al 55 % |
| `dusk-mid-hill` | `#A97483` → `#8F6273` | montaña media (degradado) |
| `dusk-near` | `#6F4B5C` | cresta cercana, pagoda y hierba |
| `dusk-window` | `#FFE3B8` | ventanas de la pagoda |
| `fire-blue-out` | `#7FA6D6` | fogata: llama de fuera |
| `fire-blue-mid` | `#B4D0EE` | fogata: llama de en medio |
| `fire-blue-core` | `#F1F7FF` | fogata: núcleo |
| `fire-blue-ember` | `#9DBDE3` | brasas y chispas |
| `dusk-smoke` | `#EAD7D2` | humo, al 45 % |

- Code comprueba el contraste con el contrast-checker que ya usa la app:
  - texto blanco sobre `dusk-top` y `dusk-mid`, para el nombre del juego y las píldoras sobre la escena: **≥ 4,5:1**;
  - el contorno de Beom (blanco) sobre `dusk-near`: **≥ 3:1**.
  
  Si no llega, el texto de la escena pasa a `#3A2430` en claro y se avisa.

## 2 · Escena en modo claro (mismas capas y coordenadas que `games-characters.md` §2)

| Capa | Oscuro (no cambia) | Claro (atardecer) |
|---|---|---|
| Cielo | noche | degradado vertical `dusk-top` (0) → `dusk-mid` (90) → `dusk-low` (184) |
| Resplandor | `sky-mid` | `dusk-glow`, centrado en el sol |
| Estrellas | 22 + 3 destellos | **ninguna**. En su lugar, 2 nubes alargadas finas (blanco al 35 %, 60 × 8 y 44 × 6 dp) que derivan ±10 dp (periodo 19 s) |
| Astro | Dal, la luna | **el sol**: mismo sitio (262, 74) y tamaño (44 dp), radial `sun-core` → `sun-edge` y halo de 92 dp `sun-edge` 30 % → 0 %, sin cráteres. **Tiene la cara y los estados de Dal** (`Calm`, `Nervous`, `Sleepy`, `Proud`, la risa A14), con rasgos en `#8F6273` al 55 % |
| Montañas | noche | `dusk-far` y `dusk-mid-hill` |
| Niebla | blanco 9 % / 6 % | blanco 14 % / 10 % (bruma cálida) |
| Pagoda | `night-deep` | `dusk-near`, ventanas `dusk-window` |
| Cresta y hierba | `night-deep` / `night-shade` | `dusk-near`; hierba `#5E3E4E` |
| Faroles (Hangman, Word Recall) | sin cambios | sin cambios (el rojo queda bien al atardecer) |
| Fogata (GA-34) | amarilla y naranja | **azul**: `fire-blue-out` / `fire-blue-mid` / `fire-blue-core`; brasas y chispas `fire-blue-ember`; humo `dusk-smoke`; halo `fire-blue-mid` al 25 %. Mismas formas, tamaños y 14 estados. Palos y piedras en `dusk-near` y `#5E3E4E` |
| Agua (racha 15) y vapor | `sky-mid` / blanco | igual |
| Pétalos de racha | `petal` | igual |

- **Beom y Deung no cambian** de forma ni de color. Solo cambia lo que tienen detrás.
- **El reloj** sigue siendo el astro: en claro, el sol se pone nervioso igual que la luna.
- **Cambio de tema con Games abierto:** la escena cambia al momento, sin reiniciar la ronda.

## 3 · Pruebas
- **Roborazzi en claro:**
  - escena en reposo;
  - el sol `Nervous`;
  - A14 con el sol;
  - la fogata azul en rachas 2, 4, 8, 12 y 15;
  - Hangman con faroles.
- **Oscuro:** todas las capturas de Games, idénticas a las de 0.17.2.
- **Macrobenchmark de Games en claro,** con racha 15: P90 ≤ 8,4 ms y P99 ≤ 13,5 ms.
- 📱 En el OPPO, solo Games en claro y oscuro.
