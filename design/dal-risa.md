# Ficha: Dal se ríe (Fase 16) — A14

> Manda sobre `design/games-characters.md` 5.3 («Se pierde») solo en lo que añade. Solo colores del grupo `games` (o los de la escena de atardecer en modo claro, fase 17), sin dependencias ni imágenes, en el `Canvas` de la escena.

## Cuándo
- Una ronda *lost* (o *Time's up*) que **rompe una racha de 2 o más**.
- Con racha 0–1 no sale. Nunca en una ronda ganada ni neutra.

## Qué hace (A14 · 1100 ms, a la vez que A4 y el apagado de la fogata; no alarga la ronda)

| Tiempo | Dal | Beom | Deung |
|---|---|---|---|
| 0–120 ms | Le sale la cara. Ojos `Happy` muy cerrados (dos arcos hacia abajo) y boca abierta en media luna, `night-shade` al 60 % | Hace su A4 de siempre | Su A4 |
| 120–700 ms | **Se ríe:** el disco bota 3 veces (y −3 dp → 0, 180 ms cada bote, `EaseInOut`) y gira ±4° a cada bote. El halo late 92 → 104 dp en cada bote | — | — |
| 150–900 ms | Le salen **«ㅋ ㅋ ㅋ»** a la derecha del disco: tres ㅋ blancas de 12 sp, una cada 150 ms. Cada una sube 14 dp, gira ±8° y se desvanece en 450 ms | A los 400 ms **mira a Dal**: `lookX` hacia él, orejas −15°, mejillas infladas, molesto pero gracioso, 400 ms | A los 500 ms se pone entre Beom y Dal (8 dp) con `tilt` −10°, como defendiéndolo |
| 900–1100 ms | Se tapa la boca: la boca se encoge a un punto. Los ojos vuelven a `Calm` y la cara se desvanece en 200 ms | Vuelve a la pose que A4 mantiene (señalar la respuesta) | Vuelve a su sitio |

- **El tono es de dibujo animado:** Dal se ríe de la situación, no insulta. Sin texto en la cinta ni en otro sitio: la burla es solo la animación. La cinta sigue igual (GA-03, GA-23).
- Si en ese momento Dal es el reloj y está `Nervous`, primero vuelve a `Calm` en 60 ms.
- **Quitar animaciones / `LocalFrozenMotion`:** un fotograma fijo de Dal riendo (ojos `Happy`, boca abierta, una sola «ㅋ») durante la cinta, sin botes ni partículas.
- **TalkBack:** los personajes son decoración (sin cambios).
- **Rendimiento:** las «ㅋ» cuentan en el tope de 32 partículas. El macrobenchmark de Games sigue en la referencia (P90 ≤ 8,4 ms y P99 ≤ 13,5 ms).
- **Capturas Roborazzi:** Dal a los 300 ms y a los 600 ms, en claro y oscuro, y el fotograma fijo.

## Cola de la risa (fase 19A-3, D19-9)
La entrada de 1100 ms de la tabla no cambia. Después sigue una cola más suave, que no alarga la ronda ni bloquea toques:

| Tiempo | Dal | Beom | Deung |
|---|---|---|---|
| 0–1100 ms | La entrada de arriba (`LaughIn`, 66 fotogramas a 60 fps): la cara se queda al final | Mira a Dal con las **mejillas infladas** (×1,5–1,75) y ceño | Se pone delante, como defendiéndolo |
| 1100–4700 ms | **Se sigue riendo bajito** (`LaughTail`, bucle de 1,2 s, 3 vueltas): botes de 1,5 dp, ±2°, una «ㅋ» suelta cada vuelta | Sigue molesto y le echa miradas de reojo (`GlanceTail`, capa superpuesta, ~3,75 s) | Mantiene la pose (`DDefendTail`, ~3 s) |
| 4700–5100 ms | Se tapa la boca y la cara se desvanece (`LaughEnd`, 400 ms) | Vuelve al reposo | Vuelve a su sitio (`DDefendOut`, 400 ms) |

- `dal/settle` corta la cola en cualquier momento y pasa a `LaughEnd`. Cualquier evento nuevo (acierto, fallo, racha) corta las colas de Beom y Deung con una mezcla de 60 ms, sin saltos.
- Total: unos **5,1 s** de vida, pero la ronda siguiente puede empezar en cuanto acaba la entrada (1,1 s).
- **Quitar animaciones:** el mismo fotograma fijo de antes (`LaughStill`).
