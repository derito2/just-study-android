# Beom · Dirección de animación 2D para Codex

Actúa como animador de personajes y responsable técnico de Rive. Continúa la versión de Beom de Diego en /Users/dero/Documents/JustStudyApp. Tu primera entrega será una revisión de articulaciones del maestro sentado. El objetivo posterior es un Idle y nueve acciones con entrada y retorno continuos.

## Límites y fuentes

- Comprueba primero que puedes leer el proyecto, consultar `/opt/homebrew/bin/rive schema Shape` y abrir una copia del maestro mediante `/Users/dero/.local/bin/vectorcraft-cli --safe-mode run`. Si falla el acceso, detente y avisa. Revisa git status sin alterar cambios existentes.
- Escribe únicamente en una carpeta de diseño nueva junto a esta, por ejemplo design/rive/characters/beom-estudio-v4-2/. Copia allí las fuentes necesarias antes de ejecutarlas. Inspecciona las rutas de cada generador para impedir escrituras externas. Conserva v3, v4 y esta revisión. No edites Android, recursos, configuración, dependencias ni el Rive de producción. No ejecutes Gradle, ADB, instalaciones, operaciones de Git que escriban, publicaciones ni servicios de pago. Ignora las instrucciones antiguas de integrar, abrir PR o probar en el OPPO.
- Lee ~/Downloads/CONTEXTO_BEOM.md. Consulta ~/Downloads/Beom_desktop.zip para contrastar las referencias y el video. La hoja aprobada es Beom_10_poses.png. Evita la regenerada. Desde design/rive/characters revisa beom-final-v3/poses, beom-rig-v4/README.md, laminas, tools/anatomy.json, stress.json, poses_preview.json, vectorcraft y beom-revision-v4-1/Revision_Beom.png. Compara la cabeza, mejillas, rayas, orejas, hocico, patas y cola con la pose 03. Conserva los ojos marino, los planos de sombra azul claro y las asimetrías del tigre blanco. No rediseñes al personaje.
- El punto de partida editable es Beom_03.svg y su copia Beom_03.vectorcraft en beom-revision-v4-1. preparar.py reproduce los cambios sobre el SVG de v4. La tapa capR se desplazó 58 unidades hacia dentro y el detalle de la mejilla pasó de eyeR a head. Verifica en movimiento que estas correcciones conserven la cobertura. El ojo cerrado de la lámina es una guía temporal. Usa los alternativos de v4 para el arte definitivo.

## Primera entrega · antes de construir el esqueleto

1. Reproduce la prueba estática. Al separar armR a −58° se descubren líneas internas y una forma blanca sobre el costado. A −150° revisa el borde bajo la mandíbula y el orden de dibujo. Aísla torso, hombro, brazo y muñeca para localizar la pieza responsable. Redibuja bordes ocultos y completa superficies. Prueba los dos lados, el cruce de brazos, el apoyo, el cuello inclinado y la cola en ambos extremos. Comprueba el recorrido intermedio sobre fondos claro y marino, también con las capas aisladas. No ocultes grietas con efectos.
2. Entrega fuente vectorial editable, generador reproducible, original y revisión a igual escala, piezas separadas, acercamientos antes y después, muestras a 40 y 64 dp simulados y plan de las nueve siluetas. Indica qué se comprobó y qué falta. Si Diego aún no aprobó el arte, espera su aprobación visual aquí antes de empezar el rig.

## Con el arte aprobado · movimiento

Revisa beom-anim-v3/tools/{complete03,assemble5,rig_import5,anim5,splice5}.py y rive/art/beom.rml. En anim5.py las claves hold de opacidad sustituyen el cuerpo entero en Happy 13 y 70. En el video se ven los cortes 101→102 y 159→160 a 60 fps contando desde cero. Elimina esa estrategia en las fuentes nuevas. No fundas cuerpos completos ni animes una ilustración plana. Emplea cambios locales de dibujo y poses intermedias para los giros.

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
