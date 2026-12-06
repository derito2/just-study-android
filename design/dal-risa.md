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
