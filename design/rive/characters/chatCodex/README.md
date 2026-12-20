# Beom · Revisión del salto 03 → 02 → 03

[Velocidad normal](Beom.mp4) · [A un cuarto](Beom_025x.mp4) · [Resumen](pruebas/Salto.png) · [Despegue](pruebas/Despegue.png) · [Contacto](pruebas/Contacto.png)

El vídeo contiene 310 capturas de Rive, numeradas desde cero, a 800 × 972. El segundo MP4 conserva todos los cuadros y cambia la reproducción de 60 a 15 fps. La copia de revisión añade fondo marino y sombra fija. El [proyecto editable](rig/art/beom.rml) tiene fondo transparente y un lienzo de 2000 × 2430 para el arco y la extensión de las patas.

| Cuadros de vídeo | Lectura |
|---|---|
|0–148|Idle con respiración, orejas independientes, cola y parpadeo alrededor de 109.|
|149–166|Disparo de happy, anticipación, compresión en 161 e impulso con las patas delanteras apoyadas.|
|167–192|Despegue, giro hacia la izquierda de pantalla, pierna izquierda recogida y pata derecha abierta.|
|192–219|Ápice, extensión y contacto en 219.|
|220–309|Amortiguación en 226, recuperación, fin del arrastre de la cola y vuelta a Idle.|

## Arte

[Comparación](Revision_Beom.png) · [Despiece](pruebas/Despiece.png) · [Giros](pruebas/Recorrido.png) · [40 y 64 dp](pruebas/Escala.png) · [Plan de siluetas](PLAN.md)

El torso contenía partes duplicadas del brazo y el pie. Al girar quedaban rayas y recortes blancos. El nuevo pecho es continuo. Se completaron los brazos, los muslos, los pies, las bases de las orejas y la cola. Se mantuvieron capR a −58 unidades, el detalle de mejilla bajo head y el dibujo facial de 03. El trazado de rayas, pies y cola se simplificó al cerrar las piezas. En Escala, cada fila muestra primero el aprobado a 40 y 64 y luego la revisión a los mismos tamaños, con un píxel por dp. La prueba de −150° deja la extremidad detrás de la cabeza para comprobar la mandíbula. Esa posición oculta parte de la pata. El salto abre el codo en diagonal para que se lea la almohadilla.

El original está en referencias/Idle_aprobado.svg y pruebas/Original.vectorcraft. VectorCraft abrió la revisión sin avisos y generó pruebas/Reabierto.png. La prueba de cruce sólo comprueba solapes. Queda pendiente coreografiar 01 y las otras siete acciones.

## Movimiento y verificación

Pelvis común, columna, pecho, cuello, cabeza y cadenas de extremidades. Skin, Tendon, Weight y CubicWeight deforman la frente, los brazos y la cola de cuatro segmentos. El desfase es de cuatro cuadros por segmento. La cola permanece dibujada detrás de la cadera. Los ojos, boca y almohadillas usan alternativos locales de v4. El giro combina desplazamiento facial, deformación de frente, orejas y escorzo de extremidades. La pose sigue siendo más frontal que el dibujo 02 y las patas traseras más redondeadas. Revisar especialmente la apertura de la mano en 179 y el cierre en 208. No hay cambio de cuerpo, polvo ni signos.

La máquina y el modelo se llaman Beom. El disparador happy sale de Idle y no reinicia el salto en vuelo. [Tres ensayos](pruebas/Disparos.png) incluyen un disparo durante el parpadeo y otro en cada vuelo. El retorno se comprobó en los tres casos. Una sola capa controla las expresiones. No se ha creado un estado Sleep.

[Trayectorias](pruebas/Trayectorias.csv) contiene 310 filas con centros aproximados de marcadores del rig en píxeles del vídeo, origen arriba a la izquierda. Son puntos de control, no extremos de la silueta. La pasada sin arte conserva huesos y claves. Se repitieron los cuadros 200 y 215 con dos marcadores aislados para resolver la lectura. En 166 y 219 las dos patas delanteras marcan (336, 942) y (464, 942). Las traseras quedan algo más altas por la perspectiva sentada.

La comprobación estructural de rig con rive --verify dio cero errores y cero avisos. La revisión visual del salto sigue pendiente de aprobación. No se publicó ni se exportó un .riv. No se midió Android.

## Regeneración local

Desde chatCodex ejecutar `zsh reproducir.sh` con Python 3, Pillow, rsvg-convert, VectorCraft, Rive CLI, Metal y las herramientas de compilación de macOS disponibles. Sobrescribe las salidas de diseño y revisión. preparar.py reconstruye el SVG y VectorCraft, animar.py crea la escena y toma en lectura el contrato de ../beom-anim-v3/rive/art/beom.rml. capturar.py y medir.py generan las copias de prueba. laminas.py compone las secuencias y video.m codifica H.264 con AVFoundation. Para comprobar sólo la escena ejecutar `rive rig --verify`.
