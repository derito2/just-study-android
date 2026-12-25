# Ficha: KPIs con etiqueta (diseño 19)

Elegido por el dueño el 2026-12-24. Los prototipos no se suben al repo: `dashboard.html` (la columna «19. Etiqueta abajo»; la 24 está descartada) y `streak.html` (los niveles de racha y la tira de Flashcards, en claro y oscuro). Si el prototipo y esta ficha no coinciden, manda la ficha.

**Es solo diseño.** Los cálculos, los datos y los textos de hoy no cambian. Lo único que se añade es el tiempo de estudio de esta semana.

## 1 · Dashboard: los cuatro KPI

**Tarjeta**
- Sin borde, sin sombra y sin aspecto de botón: no se toca, no se hunde. Radio 18 dp.
- Fondo nuevo `kpi-face`: claro `#EEF4FD`, oscuro `#2A2D52`.
- **Las cuatro miden siempre lo mismo**, tengan o no comparación: 80 dp de alto como mínimo con la letra normal. Con letra grande crecen las cuatro a la vez.
- Separación: 12 dp entre columnas y 24 dp entre filas. Bajo la segunda fila, 26 dp hasta *Today's session* (13 los ocupa la etiqueta).

**Texto**, centrado, a 12 dp del borde de arriba
- Título: `label-caps`, en mayúsculas, como hoy. Color: claro `#5B6373`, oscuro `#A3B1C6` (en la racha, el de su nivel).
- Valor, 3 dp debajo: número a 24 sp 800; unidad (`days`, `h`, `min`, `words`) a 14 sp 700, en la misma línea base. El `%` va del tamaño del número.
- Un valor largo se encoge hasta caber; no se corta ni salta de línea.

**Etiqueta**, a caballo sobre el borde de abajo y centrada
- 26 dp de alto, redonda, 10 dp de relleno a los lados; baja 13 dp de la tarjeta. Alrededor, un anillo de 4 dp del color del fondo de la pantalla.
- Icono de 15 dp, 4 dp de aire y texto de 11,5 sp 700.
- Fondo: el color base al 26 % sobre el fondo de la pantalla.
- Nunca es más ancha que su tarjeta: el texto se encoge (mínimo 9 sp).

| KPI | Icono | Texto | Color |
|---|---|---|---|
| Study streak | sin esta etiqueta: Deung (sección 2) | | |
| Study time | `clock` | `{studyTime} this week` | azul |
| Words learned/wk | `trending-up`, `trending-down`, `minus` o `sparkles` | el de hoy (`wordsTrend`) | verde si sube o es nuevo, rojo si baja, gris si es igual o no hay |
| Quiz accuracy/wk | igual | el de hoy (`accuracyTrend`) | igual |

`sparkles` es solo para «new this week»; `minus`, para «0%» y «none yet this week».

| Color | Base | Texto e icono, claro | Texto e icono, oscuro |
|---|---|---|---|
| Verde | `#58CC02` | `#2A6F00` | `#7FE03A` |
| Rojo | `#E5484D` | `#B3202C` | `#FF9A9D` |
| Azul | `#1E6FD9` | `#0B55BB` | `#8AB8FF` |
| Gris | claro `#A3AFBF`, oscuro `#94A3B8` | `#5B6373` | `#A3B1C6` |

**Study time de esta semana:** la suma de los mismos segundos que ya forman el total (sesiones y Games), solo de los últimos 7 días. Es la misma ventana que *Words learned/wk*. El número grande sigue siendo el total. Con cero: «0 min this week».

**Cargando:** el valor es `—` y no hay etiqueta, pero la tarjeta ya mide lo mismo.

## 2 · Study streak: Deung

Manda `design/racha-deung/RACHA_DEUNG.md` (D0217): el borde, el laurel, Deung y su fuego, con siete escenas y nueve niveles. El 🔥 de 100, 150 y 200 días ya no está. De esta ficha siguen valiendo la tarjeta, el texto, los tamaños y el salto del número. El título lleva el color de su nivel:

| Racha | Base | Título, claro | Título, oscuro |
|---|---|---|---|
| Menos de 7 | gris | `#5B6373` | `#A3B1C6` |
| 7 | `streak-7` `#F2DC7A` | `#7A5C00` | `#F2DC7A` |
| 15 | `streak-15` `#EDC215` | `#7A5C00` | `#F5CF3A` |
| 30 | `streak-30` `#F5A35C` | `#964600` | `#FFBE85` |
| 50 | `streak-50` `#EA7A1A` | `#9A4300` | `#FF9A4A` |
| 70 | `streak-70` `#CD2E3A`, oscuro `#E0404C` | `#AD1E2A` | `#FF9095` |
| 100 | `streak-100` `#A64BE8`, oscuro `#B064F0` | `#7A22B8` | `#DCB0FF` |
| 150 | `streak-150` `#12B5D6`, oscuro `#1CC3E4` | `#00687F` | `#7BE7FA` |
| 200 | `streak-200` `#FF5A4E`, oscuro `#FF6A5E`, y los cuatro colores | `#A01F5C` | `#FFD27A` |

## 3 · Movimiento

- **Solo la primera vez que el Dashboard enseña sus datos tras abrir la app** (la regla `KpiCountUp` de hoy), cuando se va la pantalla de inicio:
  - cada cifra rueda de 0 a su valor en 1 s, con 90 ms de retraso entre cifras, curva (0,2, 0,9, 0,2, 1). Sustituye a la cuenta de 400 ms;
  - la etiqueta aparece a los 500 ms: escala de 0 a 1 en 450 ms, curva (0,34, 1,7, 0,6, 1);
  - la flecha de subir o bajar se mueve 3 dp dos veces (700 ms cada una) y se queda quieta.
- Después, todo está en su sitio al entrar. Nada se mueve sin fin.
- El salto del número cuando sube la racha (`bump`) sigue igual.
- Todo se anima al dibujar, sin recomponer en cada fotograma. Con *Quitar animaciones*, directamente el final.

## 4 · Flashcards: New, Due now, Learned y Total

- Misma tarjeta plana: `kpi-face`, sin borde, radio 16 dp.
- **Sin iconos, sin etiqueta y sin animación nueva.**
- Tamaños, textos y separación, como hoy. Las cuatro miden igual.
- Solo cambia la tira con tarjetas. Las tiras sin marco (Quiz, Games, Grammar Lab) no se tocan.

## 5 · Qué no cambia

Lo que calcula cada KPI, sus títulos y textos, el resto del Dashboard y de Flashcards. TalkBack lee lo mismo que hoy; en Study time añade «{tiempo} this week».
