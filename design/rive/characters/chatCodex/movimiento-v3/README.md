# Beom V3 · Prueba de pose y contorno

[Comparación](Comparacion.png) · [Superposición al 50 %](Superposicion_50.png) · [Transición de tres segundos](Transicion.mp4) · [Secuencia](Secuencia.png)

La segunda figura superior de Beom_10_poses.png se recortó desde (350, 80) hasta (650, 480). El recorte de 300 × 400 conserva el eje original. Los signos y la sombra están separados en control y en poses/02_signos.svg. V2 corresponde a la captura 192, recortada y escalada uniformemente. V3 comparte las coordenadas del PNG. La comparación aísla la pose dibujada. En el vídeo se ve además la cola aprobada.

## Dibujo

[02 en SVG](poses/02.svg) · [02 en VectorCraft](poses/02.vectorcraft) · [Intermedia](poses/Intermedia.svg) · [03 de trabajo](poses/03.svg) · [Maestro 03 v4.1 intacto](poses/03_aprobada.svg)

La prueba usa dibujos vectoriales con puntos correspondientes, incluidos 63 SVG en poses/pasos. Los ojos abiertos proceden del maestro 03. La versión de transición retoma la postura, proporciones y paleta de 03 con curvas simplificadas en las orejas, el pecho, las franjas y los dedos. No coincide píxel por píxel con el maestro. El recorte del párpado sube sobre el iris sin aplastarlo. El labio, la lengua recortada y el mentón tienen trazos propios. Las bases de las orejas se prolongan detrás del cráneo.

[Registro facial](pruebas/Puntos.png) · [Cara](pruebas/Cara.png) · [Cuerpo](pruebas/Cuerpo.png) · [Orejas](Orejas.png) · [Uniones](pruebas/Uniones.png)

Los nueve puntos de referencia se repiten en las mismas coordenadas en ambos dibujos. El PNG tiene bordes y sombras más difusos. La línea inferior del hocico de V3 es más definida, la palma algo más redonda y el sombreado de la rodilla más geométrico. Conviene valorar sobre todo la distancia entre la pata pequeña y la rodilla, y el contorno bajo la sonrisa.

## Control

La cola utiliza la capa de reposo de V2 a 60 fps. Se ocultó la columna en dos copias del proyecto para aislar el render sobre negro y blanco. Los subárboles de la cadena Tail0, el dibujo tail, la capa Tail y las curvas tailSway y tailJump se compararon con el RML de V2 y coinciden. La traslación de la pelvis mueve el conjunto detrás de la cadera. [Control con los dos vídeos de V2](control/Cola.png).

La prueba tiene 180 cuadros, fondo marino a la izquierda y claro a la derecha. Giro parcial en el 43 y pose 02 entre 74 y 105. La comprobación de la máscara del cuerpo antes de componer la cola no detectó componentes sueltos ni huecos interiores al umbral de 50 %. Esta medición no evalúa la calidad de los trazos interiores. [Datos](pruebas/contornos.csv) · [Ida](control/hoja0.png) · [Vuelta](control/hoja90.png).

Los tres archivos VectorCraft se reabrieron sin avisos. El vídeo es una prueba gráfica de transición, sin salto, efectos ni integración en la aplicación. La escena completa de Rive queda pendiente de aprobación. Para regenerar esta prueba desde movimiento-v3 se utiliza zsh reproducir.sh con los recursos locales del proyecto y las herramientas de macOS.
