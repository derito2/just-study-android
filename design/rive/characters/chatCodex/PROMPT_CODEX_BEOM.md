# Beom · Dirección de animación 2D para Codex

## V4 · Prioridad actual · Brazo bajo, rayas y peso

Ejecuta esta sección con los límites de acceso y protección de la app indicados más abajo. Las versiones anteriores son historial. Comprueba los accesos antes de trabajar. Crea únicamente movimiento-v4 en chatCodex. Preserva v2, v3 y referencias. Revisa las rutas antes de ejecutar scripts. Conserva sin cambios la cola aprobada de v2 y la 03 v4.1 original. V3 sigue pendiente de corrección.

### Qué revisar antes de dibujar

Compara movimiento-v3/Transicion.mp4 a 60 fps con movimiento-v3/control/PNG.png y la segunda figura de referencias/Beom/referencias/Beom_10_poses.png. Sigue el brazo que queda abajo, a la izquierda de quien mira. Observa los cuadros 40, 48, 52, 56, 60, 66 y 74 y sus equivalentes de regreso (179 menos el índice). El lado claro del video muestra bien el trazo.

1. **Volumen del brazo.** Entre 48 y 60 el antebrazo se estrecha sobre la rodilla. En 74 la mano parece una bola unida por una línea. Dibuja primero el recorrido del hombro, codo y muñeca completos bajo las zonas ocultas. Dobla el codo, acorta el brazo en perspectiva y oculta parte detrás de la rodilla según la 02. Mantén volumen hasta la palma y el pequeño arco de pelaje sobre ella. Distingue con solapes la pata delantera, la rodilla y el pie trasero. Evita cerrar la axila o juntar dos bordes en una línea gruesa. La palma gira con la muñeca y revela las almohadillas de forma gradual, sin puntos que crezcan en medio del pelaje.
2. **Rayas solidarias con el pelaje.** En preparar.py de v3, Brazo_cercano usa arm(e0,em,e1) para la forma y path(inicio,final) para las rayas. Cada una sigue una trayectoria distinta. Construye las franjas desde la misma superficie que el miembro, con posiciones relativas a lo largo del brazo y a través de su ancho. Dibuja las formas intermedias necesarias en los giros. El recorte solo limpia el borde. Mantén la base de cada franja en el contorno y la punta orientada con el volumen. Evita que una raya pase de brazo a mano o se convierta en un triángulo suelto. Comprueba también el brazo elevado, muslos, mejillas y frente. Si una marca se oculta, debe hacerlo por giro o solape.
3. **Peso y ritmo.** En transicion.py de v3, sample usa min(i,179-i). La vuelta reproduce la ida en reversa y la pose queda sostenida del 74 al 105 mientras solo se mueve la cola. Para la prueba corta dibuja una vuelta propia. Al subir, despega la pata del apoyo, flexiona el codo y deja que la muñeca lo siga. Al bajar, abre la mano antes del contacto, apoya y absorbe el peso. Haz que el pecho y las orejas terminen de asentarse después. Conserva la cara y los contornos continuos. No añadas efectos ni cambies el diseño para disimular defectos.

### Entrega de revisión

Entrega editables, una tira ampliada del brazo con y sin rayas en los momentos indicados, la 02 junto al PNG y un clip de ida y vuelta a velocidad normal y a un cuarto. Revisa visualmente ambos sentidos cuadro a cuadro sobre claro y oscuro. Verifica que se pueda seguir cada franja, que el brazo se lea aun sin color y que las patas no se fundan al cruzarse. Una máscara sin huecos no basta para validar el dibujo. Detente aquí para revisión antes del salto completo o de las otras acciones.

## Historial · V3 · Solo la cola de v2 está aprobada

Esta sección sustituye las órdenes anteriores de regenerar v2, retocar la cola y completar el salto en una sola entrega. Verifica primero los accesos y respeta los límites del apartado «Límites y fuentes». Conserva intactos movimiento-v2 y referencias. Trabaja solo en una nueva carpeta movimiento-v3 dentro de chatCodex. Comprueba las rutas de entrada y salida antes de reutilizar scripts.

**Para esta entrega, detente después de la prueba de pose y contorno.** Mantén la 03 v4.1 sentada. Conserva de v2 la cola completa, incluidos dibujo, franjas, pesos, anclaje, curvas y tiempos. Usa sus dos videos de cola como control. Si la cadera tapa parte de la cola en el giro, resuélvelo por orden de capas. No cambies el movimiento aprobado.

### Construye primero la 02 exacta

Usa directamente la segunda figura de la fila superior de `referencias/Beom/referencias/Beom_10_poses.png`. En el original de 1536 × 1024, el recorte aproximado es x 350–640, y 80–470. La lámina Comparacion.png de v2 usa beom-final-v3/poses según revision.py. Esa reinterpretación no sustituye el PNG. Separa signos y sombra para comparar el cuerpo.

1. Redibuja la 02 en vectores editables como pose propia. En v2, cuadro 192 de Beom.mp4 (3,20 s), el rostro queda frontal e inclinado, los ojos muy abiertos hacia los lados y la boca casi toca la barbilla. En el PNG el hocico gira hacia la derecha del espectador. Marca los dos extremos de cada párpado, nariz, comisuras, lengua y mentón. Recupera el espacio de pelaje bajo la sonrisa. Mantén la expresión como conjunto durante el giro.
2. Lleva la almohadilla elevada junto a la mejilla, dobla el brazo, inclina y alarga el torso, separa la pata pequeña de la rodilla recogida y extiende la pierna inferior. Compara la silueta completa. Ajusta el dibujo donde el rig sentado no alcance la pose.
3. Compara original, v2 y nueva 02 al mismo tamaño. Entrega también una superposición al 50 % con la referencia. Alinea con escala uniforme y traslación, sin deformar ni rotar el PNG. Muestra un acercamiento de la cara y otro del cuerpo completo. Señala diferencias pendientes.

### Prueba corta de continuidad

Revisa v2 en los cuadros 159–166, 192 y 219–232. En 159 los ojos se aplastan antes de cambiar a arcos. En 226 (3,767 s) aparece un corte oscuro en la base de la oreja derecha del espectador. Comprueba también la boca, la muñeca elevada, el cuello y las axilas.

- Dibuja párpados intermedios para el cierre. Conserva el volumen del ojo visible. Revisa el borde inferior de la boca y recorta la lengua dentro de su relleno.
- Extiende la base de cada oreja detrás del cráneo durante todo el giro, fija el pivote dentro del solape y oculta el borde interno. Anima primero la punta. Mantén un solo borde exterior continuo sin cerrar las axilas con líneas negras.
- Prepara una prueba lenta de ida y vuelta entre 03, giro parcial y 02 con dibujos de transición. Inspecciona cada cuadro sobre fondo claro y oscuro, especialmente las uniones al cambiar de dibujo. Incluye acercamientos de las dos orejas en los extremos y durante el cambio. Corrige cualquier hueco, pico suelto o trazo duplicado. No disimules defectos con fundidos.

Entrega la comparación, los editables y la prueba corta. Espera la revisión de Diego antes de producir el salto completo o las otras poses.

## Historial de v2 · Referencia de trabajo ya realizado

La animación actual quedó rechazada. Conserva los archivos anteriores para comparar. Después de comprobar accesos como se indica más abajo, trabaja sobre copias en `movimiento-v2/` dentro de esta carpeta. Revisa las rutas de salida de todos los scripts. Esta sección prevalece sobre cualquier indicación de sobrescribir los originales. Ejecuta la corrección hasta entregar la prueba 03 → 02 → 03.

Los siete MP4 de `referencias/movimiento/` guían el ritmo, los apoyos y los detalles. Conserva la anatomía de Beom, la 03 v4.1 de `referencias/Idle_aprobado.svg` y el gesto de la 02 de la hoja original. Omite acciones, accesorios y movimientos de cámara de los ejemplos.

### Primero resuelve la cola

Abre `pinterest-cat-animation-1-video.mp4`. Mira el primer segundo a velocidad normal y luego avanza por cuartos de segundo.

| Tiempo | Qué observar |
|---|---|
| 0,00 s | La cola sube cerca del cuerpo y la punta se curva hacia afuera. |
| 0,25 s | La base se abre y la curva se desplaza hacia el centro. La punta apunta hacia arriba. |
| 0,50 s | La cola se extiende hacia la derecha y conserva la punta levantada. |
| 0,75 s | La base vuelve a subir mientras la punta todavía se aleja del cuerpo. |
| 1,00 s | La punta se recoge y recupera la curva inicial. |

Mantén la raíz unida a la pelvis. Dibuja primero esas siluetas con el grosor y peso de Beom. Ajusta los cuatro segmentos que ya existen en animar.py hasta que la curva viaje desde la raíz. La prueba clave es poder ver dos direcciones distintas a la vez durante la inversión. Ajusta las tangentes, los pesos y el tiempo de cada tramo. Conserva el volumen de la punta y las franjas pegadas a la superficie. Adapta la amplitud al espacio disponible y deja que el ritmo continúe durante la respiración. Al saltar, la cola sigue el impulso de la pelvis y termina de asentarse después del contacto.

Exporta dos ciclos consecutivos con Beom sentado y un acercamiento de la cola. Revisa la unión entre ciclos, la continuidad de las rayas y la trayectoria de la punta. Corrige cualquier quiebre antes de seguir.

### Actuación y dibujo

- En el clip terminado en 924434261027044443, mira cómo cambia la mirada antes del giro entre 1,33 y 2,67 s. En el del pingüino observa la pausa del gesto entre 0,5 y 1 s. Para Beom, deja que primero se ilumine la mirada, luego se eleve el pecho y finalmente se abra la sonrisa. Haz que las mejillas acompañen el cierre de los ojos. Varía la expresión entre impulso, ápice y regreso.
- En cute-goose y dancing-birds observa cómo el torso equilibra el peso al cambiar de apoyo. En cute-animals y el clip terminado en 1124000019582855760 observa cuánto movimiento se comunica con pequeños cambios de patas. Mantén los pies plantados hasta el impulso. Separa en el tiempo el contacto, la flexión de las patas, el rebote de orejas y el final de la cola.
- **Cara.** Revisa los cuadros 12, 43 y 77 de Happy. Elimina la compresión global de Stage y el estrechamiento de Head. Absorbe el peso con pelvis, columna y articulaciones. Sustituye el desplazamiento lateral de Face por dibujos intermedios de frente, giro parcial y tres cuartos. Gira juntos el volumen del cráneo, mejillas, rayas, orejas y hocico. Comprueba el centrado de nariz y boca respecto al hocico en cada dibujo.
- **Axila.** Abre el trazo interior en el nacimiento del brazo. Une los rellenos del hombro y el pecho, conserva el borde exterior marino y usa una sombra azul clara corta solo donde se superponen. Revisa con el brazo bajo, a medio recorrido y arriba. Descarta anillos, huecos y patas duplicadas.

Antes de exportar el salto completo compara una tira de anticipación, despegue, ápice, contacto y reposo con las poses aprobadas. Entrega esa tira, la prueba de cola y el salto a velocidad normal y lenta. Comprueba a tamaño pequeño que se entienda el gesto sin efectos. Detente para revisión de Diego al terminar este salto.

Trabaja como animador 2D y responsable de Rive. Tu carpeta es la que contiene este archivo, `/Users/dero/Documents/JustStudyApp/design/rive/characters/chatCodex`. Ejecuta el trabajo directamente y entrega archivos editables y pruebas visuales.

**Decisión de Diego.** La propuesta 03 v4.1 sentada es la base visual elegida. Conserva su apariencia. La prueba 04 de giro de la lámina de revisión se ve mal y queda pendiente. Ese número de columna es independiente de la pose 04 tumbada de la hoja de diez poses. Corrige la articulación y muéstrala en movimiento. El objetivo de esta sesión es llegar a Idle → Happy → Idle y dejarlo listo para revisión.

## Límites y fuentes

- Comprueba primero que puedes leer el proyecto, consultar `/opt/homebrew/bin/rive schema Shape` y abrir una copia del maestro mediante `/Users/dero/.local/bin/vectorcraft-cli --safe-mode run`. Si falla el acceso, detente y avisa. Revisa git status sin alterar cambios existentes.
- Crea y modifica directamente los SVG, PNG, archivos VectorCraft, scripts de arte, escenas Rive y videos dentro de `chatCodex/`. Usa subcarpetas internas para el rig y las pruebas. Conserva `referencias/` como testigo visual. Todo lo que esté fuera de chatCodex es de solo lectura. Inspecciona las rutas de los generadores antes de ejecutarlos. No edites Android, recursos, configuración, dependencias ni el Rive de producción. No ejecutes Gradle, ADB, instalaciones, operaciones de Git que escriban, publicaciones ni servicios de pago. Ignora las instrucciones antiguas de integrar, abrir PR o probar en el OPPO.
- Lee `referencias/Beom/CONTEXTO_BEOM.md` como contexto histórico. Estas instrucciones tienen prioridad. El video y la hoja están en `referencias/Beom/diagnostico/` y `referencias/Beom/referencias/`. La hoja aprobada es Beom_10_poses.png. Evita la regenerada. Desde design/rive/characters revisa beom-final-v3/poses, beom-rig-v4/README.md, laminas, tools/anatomy.json, stress.json, poses_preview.json, vectorcraft y beom-revision-v4-1/Revision_Beom.png. Compara la cabeza, mejillas, rayas, orejas, hocico, patas y cola con la pose 03. Conserva los ojos marino, los planos de sombra azul claro y las asimetrías del tigre blanco. No rediseñes al personaje.
- El punto de partida editable es Beom_03.svg y su copia Beom_03.vectorcraft en esta carpeta. Actualiza preparar.py junto con la geometría para que al regenerar se conserven las correcciones. Compara con referencias/Idle_aprobado.svg y referencias/Revision_inicial.png. Sincroniza el .vectorcraft desde el SVG y verifica su reapertura. La tapa capR se desplazó 58 unidades hacia dentro y el detalle de la mejilla pasó de eyeR a head. Verifica en movimiento que estas correcciones conserven la cobertura. El ojo cerrado de la lámina es una guía temporal. Usa los alternativos de v4 para el arte definitivo.

## Primera entrega · antes de construir el esqueleto

1. Reproduce la prueba estática. Al separar armR a −58° se descubren líneas internas y una forma blanca sobre el costado. A −150° revisa el borde bajo la mandíbula y el orden de dibujo. Aísla torso, hombro, brazo y muñeca para localizar la pieza responsable. Redibuja bordes ocultos y completa superficies. Prueba los dos lados, el cruce de brazos, el apoyo, el cuello inclinado y la cola en ambos extremos. Comprueba el recorrido intermedio sobre fondos claro y marino, también con las capas aisladas. No ocultes grietas con efectos.
2. Entrega fuente vectorial editable, generador reproducible, original y revisión a igual escala, piezas separadas, acercamientos antes y después, muestras a 40 y 64 dp simulados y plan de las nueve siluetas. Indica qué se comprobó y qué falta. Si la silueta y la cara en reposo se conservan, continúa con el rig y el salto sin volver a pedir aprobación de 03. Si necesitas cambiar su diseño visible, muestra la comparación antes de rediseñarlo.

## Con el arte aprobado · movimiento

Revisa en modo lectura ../beom-anim-v3/tools/{complete03,assemble5,rig_import5,anim5,splice5}.py y rive/art/beom.rml. En anim5.py las claves hold de opacidad sustituyen el cuerpo entero en Happy 13 y 70. En el video se ven los cortes 101→102 y 159→160 a 60 fps contando desde cero. Elimina esa estrategia en las fuentes nuevas. No fundas cuerpos completos ni animes una ilustración plana. Emplea cambios locales de dibujo y poses intermedias para los giros.

Construye pelvis común, columna, pecho, cuello, cabeza, orejas, cara, hombros, brazos, antebrazos, patas, muslos, piernas y pies. Mantén apoyos hasta el despegue. Ensaya la cola en cuatro segmentos desde la pelvis. Consulta los esquemas de Skin, Tendon, Weight y CubicWeight en la versión local. Prueba pesos suaves sobre curvas, contorno, sombras y rayas. Empieza con 3–5 cuadros de retraso entre segmentos a 60 fps. Ajusta según el arco y la longitud. La punta debe terminar el movimiento después de la base.

Primero anima 03 Idle con respiración sutil, parpadeo y ritmos independientes de orejas y cola. Luego 03 → 02 Happy → 03. Marca anticipación, compresión, impulso, giro de tres cuartos, pierna recogida, pata contraria arriba, ápice, contacto, amortiguación y recuperación. Sigue la pelvis, nariz, orejas y apoyos cuadro a cuadro. Justifica cualquier ocultación de cola. Deja el polvo y los signos para el final.

Conserva Beom y happy si forman parte del contrato existente. Evita que el parpadeo interfiera con ojos felices o dormidos. Prueba disparos repetidos desde varios puntos de Idle. Verifica la copia con rive --verify, genera capturas reales y entrega proyecto editable, .riv si lo exportaste y reproducción normal, a ¼ de velocidad y secuencias de los dos cambios de apoyo. Distingue verificación estructural de revisión visual. Espera la aprobación del salto antes de ampliar.

## Otras ocho acciones · todas salen de 03 y regresan a 03

- 01 ArmsCrossed. Adelanta hombros, dobla codos y cambia el orden de las patas durante el cruce.
- 04 LieDown. Flexiona delanteras, baja pecho y barbilla, guiña y empuja al levantarte. Usa torso horizontal.
- 05 LookUp. Conduce el giro con la mirada y dibuja pasos de frente a perfil para nariz, orejas y rayas.
- 06 Annoyed. Inclina la cabeza y repliega orejas con gesto de frustración leve.
- 07 Love. Abre brazos, enseña almohadillas y abraza el corazón entre torso y patas.
- 08 Pounce. Carga atrás, baja hombros, adelanta una pata y recupera el equilibrio con el cuerpo en escorzo.
- 09 Sleep. Mantén el apoyo sentado, baja párpados y cabeza y despierta por etapas.
- 10 Wave. Transfiere el peso, levanta la pata abierta y saluda desde la muñeca.

Entrega solo activos de diseño y animación. Informa de cualquier limitación observada. No afirmes rendimiento en Android sin medición posterior autorizada.
