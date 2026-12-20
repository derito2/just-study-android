# Beom · Segunda prueba de movimiento

[Dos ciclos](Cola.mp4) · [Detalle de cola](Cola_detalle.mp4) · [Salto](Beom.mp4) · [Salto a ¼](Beom_025x.mp4) · [Comparación con 03 y 02](Comparacion.png)

## Referencias vistas antes de animar

Se decodificaron los siete originales con AVFoundation. [Muestras de los siete clips](estudio/siete.png) y [primer segundo del gato](estudio/gato.png). El análisis visual se hizo por fotogramas. El primer segundo se muestreó a 30 imágenes por segundo, con cortes de revisión en 0, 8, 15, 23 y 30. Los dos cuartos impares quedan redondeados al fotograma siguiente.

| Referencia | Observación y aplicación |
|---|---|
|cat-animation-1|La punta se levanta al abrirse la base. Hacia 0,75 s continúa saliendo mientras la base vuelve hacia arriba. Se conservó el grosor y el gancho inicial de Beom.|
|cute-animals|La pata próxima al pecho cambia de dirección con muy poco recorrido. La muñeca recogida acompaña el impulso.|
|cute-goose|La masa del torso se coloca sobre el apoyo mientras se libera el otro pie. En Beom el peso baja antes de despegar.|
|dancing-birds|Pecho y cabeza compensan la inclinación de la cadera. El aterrizaje reparte la recuperación entre columna, cuello y orejas.|
|1124000019582855760|Los cambios alternos de pie se leen incluso con desplazamientos pequeños. Se distinguieron los dedos de la pata recogida de la palma elevada.|
|924434261027044443|Entre 1,33 y 2,67 s los ojos anuncian el giro. La mirada anticipa la rotación de la cabeza.|
|we-are-goona-be-oooaaakyyyyy|Entre 0,5 y 1 s el pingüino sostiene el pecho elevado. El gesto de Beom pasa por mirada, elevación y sonrisa antes del vuelo.|

## Cola

[Cinco dibujos](pruebas/Siluetas.svg) · [Doce capturas](pruebas/Cola.png) · [Mediciones](pruebas/Trayectorias.csv)

La raíz sigue a Pelvis. Cuatro tramos con tangentes propias mueven una superficie continua. Los controles de curva, la sombra, las franjas y el contorno usan pesos cuadráticos sobre el mismo eje. La capa Tail conserva su propio tiempo de transición. La respuesta de salto tiene cuatro cuadros de retardo adicional por tramo y termina en el 116 local.

Entre 0,50 y 0,75 s la tangente inicial pasa de +6° a −10° y la punta todavía avanza de x 680 a 711. Su marcador vuelve a (610, 740) en los cuadros 0, 60 y 120. El vídeo contiene los cuadros 0 a 119 para evitar repetir el extremo. El 120 se guardó para verificar el cierre. La respiración y el parpadeo tienen sus propios tiempos.

## Anatomía y actuación

[Antes y después](pruebas/Antes_despues.png) · [Despegue](pruebas/Despegue.png) · [Contacto](pruebas/Contacto.png) · [Gesto pequeño](pruebas/Gesto.png) · [Disparos](pruebas/Disparos.png) · [Pruebas de articulación](Revision_Beom.png)

Stage y Head mantienen su escala. La pelvis, la columna, el abdomen y la longitud de los brazos absorben la carga. Las vistas de frente, giro parcial y tres cuartos se interpolan mediante controles de frente, mejillas, orejas y hocico sobre el dibujo vectorial. Nariz y boca comparten el anclaje Muzzle. El interior del hombro queda abierto. La sombra de solape es corta y el borde exterior comparte curvas con el relleno. La pata trasera lejana pasa detrás de la barriga.

Los vídeos del salto contienen los mismos 310 cuadros de Rive a 60 y 15 fps. Happy comienza en el 149. Los cuadros locales 12, 43 y 77 corresponden a 161, 192 y 226. El último apoyo antes del vuelo es 166, el contacto vuelve en 219. En ambos cuadros las marcas delanteras están en (336, 942) y (464, 942). El CSV registra puntos del rig en píxeles del vídeo, con precisión aproximada de un píxel. Se hicieron tres pruebas de entrada, incluida una durante el parpadeo, con otro disparo en vuelo y vuelta a Idle.

## Fuentes y alcance

[SVG](Beom_03.svg) · [VectorCraft](Beom_03.vectorcraft) · [Rive editable](rig/art/beom.rml) · [Plan](PLAN.md)

El maestro de comparación está en ../referencias/Idle_aprobado.svg. La reconstrucción conserva la cara y la silueta general de 03. Hay diferencias locales de trazado en las extremidades, sombras y franjas de cola. El ápice mantiene la cola visible y el torso queda algo más frontal que en 02. El giro se resuelve por deformación vectorial y poses intermedias, sin sustituir el cuerpo. Queda a criterio de Diego el grado de giro y la separación entre muñeca y rodilla.

VectorCraft reabrió la copia sin avisos. La comprobación estructural de Rive dio cero errores y cero avisos. El proyecto usa Beom y happy. El fondo y la sombra fija son exclusivos del visor de pruebas. No se publicó ni se exportó un binario .riv. No se midió Android ni se iniciaron las demás acciones.

Desde esta carpeta, zsh reproducir.sh reconstruye las salidas de revisión con Python, Pillow, rsvg-convert, VectorCraft, Rive, Metal y AVFoundation. Los generadores leen las referencias y el contrato anterior sin escribir fuera de movimiento-v2. Los vídeos anteriores permanecen en la carpeta superior.
