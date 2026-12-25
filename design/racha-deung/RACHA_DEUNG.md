# Ficha: Study streak con Deung

Elegido por el dueño el 2026-12-24. Sustituye la tarjeta de *Study streak* de `kpis-etiqueta.md` (sección 2). Los otros tres KPI no cambian.

**Es solo dibujo.** La racha se calcula como hoy y los niveles empiezan en los mismos días.

## 1 · Los archivos

| Archivo | Para qué |
|---|---|
| `racha.mjs` | **La referencia exacta.** Todo el dibujo es una función de la escena, el nivel, el tiempo y el modo. Sin dependencias. Se traduce, no se rediseña |
| `cuadro.mjs` | Saca cualquier fotograma: `node cuadro.mjs pendulo 50 1.2 oscuro > cuadro.svg` |
| `prototipo.html` | Se abre en el navegador: la tarjeta dentro del Dashboard, el sorteo y un control de tiempo |
| `lamina_movimiento.png` | Las siete escenas en diez momentos (racha 50, oscuro) |
| `lamina_niveles_oscuro.png`, `lamina_niveles_claro.png` | El dibujo quieto de los nueve niveles |

Si un número de esta ficha y `racha.mjs` no coinciden, manda `racha.mjs`.

## 2 · Las siete escenas

| Id | Qué pasa | Termina con |
|---|---|---|
| `marco` | El borde entero es su cordel. La llama de la etiqueta lo prende, la chispa da la vuelta y él la ve llegar | Deung a la derecha y la etiqueta con llama |
| `tirolina` | Cruza el marco colgado, huyendo de la chispa, hasta que lo alcanza | Deung a la derecha y la etiqueta con llama |
| `pendulo` | Se balancea desde arriba, la chispa le corta el cordel y cae al centro | Deung en el centro, sin etiqueta |
| `come` | Una chispa da la vuelta al marco; él la sigue, se la come, se hincha y le sale el fuego | Deung en el centro, sin etiqueta |
| `berrinche` | Dos saltos de rabia; con cada golpe tiembla el marco y brotan hojas | Deung en el centro, sin etiqueta |
| `estornudo` | Una chispa le hace cosquillas; al estornudar enciende las dos mechas | Deung en el centro, sin etiqueta |
| `trompo` | Gira cuatro vueltas soltando chispas y acaba mareado | Deung en el centro, sin etiqueta |

Momentos clave, en segundos:

| Id | Antes | Se enciende | Después | Cara final |
|---|---|---|---|---|
| `marco` | chispa 0,30–1,25; baja por el cordel 1,25–1,43; suda desde el 55 % | 1,43 | el borde se cierra 1,43–1,83 | 1,75 |
| `tirolina` | cruza 0,10–1,00; chispa 0,20–1,05; cordel 1,05–1,23 | 1,23 | borde 1,25–2,00; llama de la etiqueta 1,35 | 1,55 |
| `pendulo` | se balancea; chispa en el gancho 0,60; baja 0,78–1,12; cae 1,18–1,30 | 1,30 | mechas y hojas desde 1,32 | 1,55 |
| `come` | vuelta 0,12–1,10; abre la boca 0,92; se hincha 1,18–1,62 | 1,62 | — | 1,84 |
| `berrinche` | golpes en 0,54 y 1,12 | 1,12 | la mitad de las hojas con cada golpe | 1,50 |
| `estornudo` | chispa 0,08–0,66; aguanta 0,60–1,02 | 1,02 | mechas y hojas desde 1,02; mareado desde 1,24 | 1,50 |
| `trompo` | gira 0,15–1,30 | 0,30 | hojas desde 0,40; mareado desde 1,30 | 1,75 |

**Todas duran 2,5 s y se quedan quietas.** Nada se mueve sin fin. El último fotograma tiene que coincidir con el dibujo quieto (`t = 9`): sin salto al terminar.

## 3 · Los niveles

| Racha | Color | Hojas por rama | Cara de Deung |
|---|---|---|---|
| Menos de 7 | gris | 2, solo contorno | dormido y apagado |
| 7 | `streak-7` | 3 | desconfiado |
| 15 | `streak-15` | 4 | molesto |
| 30 | `streak-30` | 5 | harto |
| 50 | `streak-50` | 6 | furioso |
| 70 | `streak-70` | 7 | a gritos |
| 100 | morado, nuevo | 11 | risa malvada |
| 150 | celeste, nuevo | 15 | risa malvada |
| 200 | cuatro colores, nuevo | 20: rodea la tarjeta | risa malvada |

- Los colores exactos (base, tinta en claro y en oscuro, centro del fuego) están en `C` y `RB` de `racha.mjs`. Los nuevos van a `Tokens.kt` y `design/tokens.json`.
- **Fuera los 🔥** de 100, 150 y 200: los sustituyen el fuego, el color y el laurel.
- **Menos de 7 días:** no hay sorteo. Deung duerme en el centro (`dormC`) y solo se abren sus dos hojas grises.

## 4 · El sorteo

- **Cada vez que el dueño entra al Dashboard sale una escena distinta.** Las siete salen en orden al azar y no se repite ninguna hasta que han salido todas. La primera de una vuelta nunca es la última de la anterior.
- **Entrar** es abrir la app, tocar Dash, llegar deslizando o volver con Atrás desde otra pantalla.
- **No es entrar:** encender la pantalla o volver de otra app con el Dashboard ya abierto, desplazarse, cambiar la gráfica, que se actualicen los datos, abrir y cerrar *More*, girar el tema claro u oscuro, o un deslizamiento que se arrepiente. En esos casos se queda el dibujo quieto.
- El orden vive en memoria. No hace falta guardarlo al cerrar la app.
- **Al deslizar** hacia el Dashboard, la pantalla vecina se ve antes de llegar: enseña ya la escena que toca en su primer fotograma (`t = 0`) y arranca al completarse el gesto. Hoy `LocalFrozenMotion` vale `true` mientras se asoma, así que aquí hay que distinguirlo de *Quitar animaciones*.
- Si los datos aún no han llegado, espera con el borde gris y `—`, y arranca al tenerlos.

## 5 · Dibujo y medidas

- La tarjeta y el texto, como en `kpis-etiqueta.md`: fondo `kpi-face`, radio 18 dp, 80 dp de alto como mínimo, **título y número siempre centrados**, en todas las escenas y niveles.
- Coordenadas de `racha.mjs`: 1 unidad = 1 dp en una tarjeta de 184 × 80. Con otro tamaño:
  - el marco, su recorrido y el laurel siguen el borde real, con las hojas a la misma distancia en dp;
  - el centro es la mitad del ancho; Deung a la derecha queda a 21 dp del borde derecho;
  - lo de abajo se ancla al borde de abajo y lo que cuelga, al de arriba. Deung nunca se estira.
- **Orden, de atrás hacia delante:** tarjeta → capa `bk` (borde, laurel, Deung cuando va por dentro) → texto → etiqueta, si la hay → capa `fr` (Deung en el centro, chispas, humo). Deung nunca tapa el título ni el número cuando está quieto.
- El dibujo se sale de la tarjeta hasta 8 dp por los lados y arriba y 22 dp por abajo. No lo recortes. La separación de 24 dp entre filas ya lo permite.
- Con Deung a la derecha, el número cabe en 104 dp; si no, se encoge.
- El número conserva su cuenta de la primera vez y su salto (`bump`) cuando sube la racha.

## 6 · Fidelidad de Deung

- Es el gruñón de `Deung_gestos_v2.png` (23 de diciembre). La función `deung()` lleva su forma, y `CARA`, sus gestos. **No se cambian las proporciones, los colores ni las cejas.**
- Es independiente del Deung de Games. **Games no se toca.**

## 7 · Rendimiento y accesibilidad

- Un solo reloj de 0 a 2,5 s, leído **al dibujar**: ningún fotograma recompone ni vuelve a medir. Las curvas fijas se crean una vez.
- Al terminar, el reloj se para y no se dibuja más.
- Sin Rive, sin imágenes y sin dependencias nuevas.
- Con *Quitar animaciones*: directamente el dibujo quieto de `pendulo`, sin sorteo.
- TalkBack lee lo mismo que hoy, sin mencionar a Deung. La tarjeta no se toca y no vibra nada.
