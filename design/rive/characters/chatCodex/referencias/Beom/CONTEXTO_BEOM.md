# Beom · Just Study Korean
## Continuación del proyecto en la Mac de Diego

**Para el agente de escritorio.** Trabaja como director de animación 2D y responsable técnico del rig de Beom. Abre la carpeta local que Diego te comparta, identifica qué versión existe hoy y continúa desde allí. La prioridad es que el tigre conserve su dibujo y se mueva como un solo cuerpo. Diego ya eligió personaje, poses y herramientas. Evita reiniciar la exploración de mascotas.

**Primer encargo.** Comprueba el estado de v4, reproduce el problema y trabaja en una copia sobre el dibujo maestro y sus uniones. Si hay trabajo posterior, consérvalo y revisa lo que falta. Enseña resultados visuales. La conversación previa terminó en la planificación de la fase 1. No hay evidencia aquí de que se haya ejecutado o aprobado el resultado.

## 1. Qué eligió Diego y por qué

Just Study Korean es una app Android de estudio de coreano que funciona offline. Beom es el compañero que reacciona al aprendizaje. Se partió de un pequeño felino blanco, se probaron mascotas con ropa y luego siluetas con más carácter. Diego eligió el tigre blanco coreano sobre azul marino. Busca la expresividad de un juego educativo, con personalidad propia, amable para niños y atractivo para adultos. Evita ojos de bebé, sonrisa permanente, ropa como sustituto de personalidad y rediseños genéricos.

La referencia principal es la lámina que Diego volvió a adjuntar. Compárala con las poses locales de `beom-final-v3/poses/`. Si hay diferencias, conserva el Beom aprobado en el proyecto y muestra la discrepancia. La versión regenerada es secundaria. Los bocetos de historial explican la evolución, no son alternativas para sustituir el diseño actual.

![Referencia principal de las diez poses](referencias/Beom_10_poses.png)

### Mapa correcto de poses

Lee cada fila de izquierda a derecha. Verifica los nombres locales antes de renombrar o conectar eventos. La antigua lista textual mezclaba los números de posición con los nombres de animación. Esta tabla sigue la lámina. Los nombres en inglés son sugerencias internas.

| PNG | Destino visual | Cómo entrar desde 03 y regresar |
|---|---|---|
| 01 | Brazos cruzados, mirada firme · ArmsCrossed | Despegar las patas del suelo, adelantar hombros y cruzar una sobre otra. Resolver el orden de dibujo y deshacer el cruce sin atravesarse. |
| 02 | Salto feliz en tres cuartos · Happy | Comprimir, impulsar, recoger una pierna y levantar la pata contraria. Aterrizar, amortiguar y recuperar la expresión neutral. Mantener la cola o justificar su ocultación. |
| 03 | **Sentado de frente · Idle** | Reposo canónico. Patas apoyadas, ojos abiertos, cola a un lado. Respiración discreta, parpadeo, orejas y cola con ritmos distintos. |
| 04 | Tumbado con guiño · LieDown | Flexionar delanteras, bajar pecho y apoyar la barbilla. Guiñar y levantarse empujando con las patas. |
| 05 | Perfil mirando arriba · LookUp | Los ojos inician el giro, siguen la cabeza y el pecho. Mostrar el cambio de vista con dibujos intermedios. |
| 06 | Sentado molesto · Annoyed | Ajustar cejas, orejas y postura. El símbolo es secundario. Evitar regañar al estudiante cuando se equivoque. |
| 07 | Abrazo al corazón · Love | Mostrar almohadillas, abrir brazos y rodear el corazón. Mantener las patas delante del objeto y el torso detrás. |
| 08 | Acecho o salto hacia delante · Pounce | Bajar hombros, cargar peso atrás y extender una pata hacia delante. Recuperar equilibrio antes de sentarse. |
| 09 | Sueño sentado · Sleep | Bajar párpados y cabeza con respiración lenta. Despertar por etapas. Se distingue del 04 por el apoyo y la silueta. |
| 10 | Saludo alegre con pata alzada · Wave | Cambiar el apoyo, levantar una pata abierta, saludar desde la muñeca y recuperar el equilibrio. |

Cada acción comienza en 03, alcanza la intención de su dibujo y vuelve a 03. Un estado sostenido puede mantenerse hasta recibir la orden de salida. La meta son **nueve animaciones además del Idle**. Thinking, Correct o Sad pueden vincularse después a eventos de la app. No sustituyen las nueve acciones. Evita descartar 04, 05 u 08 por las limitaciones del rig frontal.

### Qué debe sobrevivir al redibujo

Cabeza ancha, mechones cortos en las mejillas, tres marcas de frente, rayas laterales con volumen, hocico blanco, nariz triangular rosa, orejas redondas, ojos marino, pecho claro, patas felinas y cola anillada. Mantener el acabado 2D de curvas limpias, sombras suaves por planos y acentos luminosos. El contorno, las asimetrías y las rayas deben seguir el volumen al moverse.

Paleta orientativa heredada del chat, sin muestreo exacto. Pelaje #F4F6FC, luz #FFFFFF, sombra #C9D9F2, rayas #19346A, sombra profunda #10234C, ojos #101A35, orejas #EBAAC7, nariz y almohadillas #DE87AA. Fondo de prueba #101A38. Prioriza la imagen aprobada sobre estos valores.

## 2. Qué falla en la versión anterior

Diego lo describe como «se rompe en pedazos como si fuera un rompecabezas». En reposo la cola parece congelada mientras gira desde un ancla. Durante el salto cambia el cuerpo entero. Son dos defectos que requieren pruebas distintas.

![Despegue y aterrizaje de la versión anterior](diagnostico/Cortes_Beom.png)

**Evidencia comprobada en el paquete.** El MP4 mide 900 × 1244, dura 310 fotogramas a 60 fps. Arriba, entre los fotogramas 101 y 102 (1.683 y 1.700 s) el personaje sentado se sustituye por el salto. Abajo, entre 159 y 160 (2.650 y 2.667 s) vuelve al frente. Numeración desde cero. Compara la orientación de la cabeza, los pies, el torso y la cola. Los círculos blancos de polvo son un efecto aparte. El SVG de 1500 × 1825 separa Pose03 y Pose02 bajo Beom. Cada grupo tiene su propia cabeza, torso y extremidades. Tail03 solo aparece en la pose sentada.

**Auditoría anterior comunicada por Claude Code, pendiente de contrastar con la copia local.** El binario beom_idle_feliz.riv de aproximadamente 2.1 MB no se adjuntó al chat. El informe describió un artboard Beom de 1500 × 2175, 1206 Shapes, unos 65 000 vértices, 21 RootBone y cero Bone hijos, sin pesos ni restricciones. Hay relaciones entre nodos, por ejemplo orejas con cabeza y pies con piernas. El torso carecía de descendientes que siguieran su movimiento. La cola usaba un solo hueso.

La máquina Beom tenía una capa de cola y otra de Idle y Happy, trigger happy, mezclas de 80 y 120 ms. Idle duraba 240 cuadros, Happy 118 y cola 120. En los cuadros **locales** 13 y 70 de Happy se intercambiaba la opacidad de Pose03Root y Pose02Root mediante claves hold. Son índices de la animación, distintos de los índices del video. Parte de la expresión se animaba mientras su cabeza estaba oculta. Verifica en la versión local el orden de dibujo, la cobertura real de las uniones, la cara activa y las claves. La auditoría no midió los solapamientos ni probó Android.

## 3. Cómo continuar en la carpeta local

1. Localiza las poses originales, v3, cualquier v4, scripts, archivos .rml, rive.yaml, .riv y renders. Revisa las instrucciones del repositorio y los cambios sin confirmar. Diferencia archivos fuente de salidas regeneradas. No sobrescribas una versión más reciente con las copias de este ZIP.
2. Trabaja en `design/rive/characters/beom-rig-v4/` si coincide con el proyecto. Preserva v3 y los originales. Usa VectorCraft, SVG y scripts locales para geometría. Usa Rive y su CLI según el acceso real. **Inkscape y Krita ya no forman parte del flujo solicitado.** Evita instalaciones, servicios de pago y cambios en Android. No publiques en Rive sin autorización.
3. Investiga los generadores anteriores si existen. Busca complete03.py, assemble5.py, rig_import5.py, anim5.py y splice5.py. Corrige las fuentes que generan la salida para que la solución sobreviva a una reconstrucción. No des por hecho que un editor instalado puede controlarse. Distingue qué se generó, qué se abrió y qué se reprodujo.
4. Si falta el binario, continúa con las uniones y las pruebas SVG. Si el binario es lo único disponible, conserva la copia y busca el proyecto editable antes de prometer una reconstrucción fiel.

## 4. Fase 1 · Dibujo y pruebas de articulación

Usa 03 como maestro. Mantén cara y proporciones. Antes de simplificar todo, prepara una comparación de una mejilla, un hombro y la cola. Conserva los matices que definen el volumen. Los objetivos históricos de 200 formas, 12 000 vértices y 400 KB son aspiraciones de rendimiento, nunca criterios para sacrificar el parecido.

- **Cuello y pecho.** Completa el torso detrás de la barbilla. Comprueba al inclinar la cabeza que no se vea el fondo ni una línea clara de corte.
- **Hombros y patas.** Dibuja la superficie oculta, redondea extremos y elimina solo las líneas internas que sobren. Prueba el brazo cruzado y levantado. Revisa los bordes que se descubren al separar el puño del muslo.
- **Cadera, pies y cola.** Completa el torso bajo los muslos y la base de la cola dentro de la cadera. Suprime fragmentos aislados del trazado. Revisa rayas, sombras y contornos sobre fondos claros y oscuros.
- **Cobertura.** Los 60 px bajo barbilla y 80 px en hombro del plan antiguo eran estimaciones para el lienzo original. Ajusta según los extremos reales. Simula giros en copias de prueba. Una prueba de ±30° no garantiza que funcione una pata elevada.

**Entrega para Diego antes de riggear.** Original y reconstrucción a la misma escala, piezas separadas, acercamientos de uniones en reposo y en giro, vista al tamaño de la app y un boceto de cómo resolver las nueve siluetas. Identifica qué se conserva, qué se redibujó y qué sigue fallando. Espera la aprobación visual prevista. Si ya hay una fase aprobada en el proyecto, respétala.

## 5. Después de aprobar el arte

**Esqueleto.** Un control global y pelvis común. De la pelvis salen columna, ambas piernas y la cadena de cola. Del pecho salen cuello y hombros. Cabeza con orejas y cara. Cada brazo admite antebrazo y pata. Si se busca flexión de rodilla con pie plantado, confirmar que haya segmentos suficientes de muslo y pierna y un objetivo estable. Liberar el apoyo al despegar. Evitar traslaciones duplicadas por herencia.

**Deformación.** En este flujo vectorial, comprobar en el esquema local cómo enlazar puntos y controles de curvas mediante Skin, Tendon, Weight y CubicWeight cuando corresponda. Probar primero un fragmento de cola con sus rayas, comprobar la pose de enlace y luego extenderlo. Evitar rasterizar al personaje. Distribuir influencia de forma gradual y comprobar que rellenos, sombras y contornos se deformen juntos.

**Cola.** Probar cuatro segmentos encadenados desde la pelvis. Al cambiar de dirección la base, el centro aún conserva parte del impulso y la punta termina el arco después. Usar 3–5 cuadros de desfase a 60 fps solo como prueba inicial. Buscar cambios de curvatura, longitud estable y asentamiento suave. Verificar la cola aislada y luego con el cuerpo. Los huesos por sí solos no generan el retraso.

**Vistas.** Un personaje coherente puede necesitar dibujos alternos locales y poses de paso. Para pasar de frente a tres cuartos o perfil, planear la trayectoria de nariz, orejas, rayas, hombros y apoyos. Evitar fundir dos cuerpos completos. Si una vista exige otro conjunto de controles, justificarlo con una prueba visual antes de extender el trabajo.

**Primer video.** Validar Idle y luego 03 → 02 → 03. Dibujar las poses clave de anticipación, compresión, despegue, ápice, aterrizaje y recuperación. Revisar el arco de la pelvis, el apoyo de pies, la continuidad de cola y el retraso de orejas. Dejar polvo y signos para el final. Mostrar el resultado a velocidad normal, a un cuarto de velocidad y cuadro a cuadro en las dos transiciones. La diferencia de píxeles sirve para localizar cortes, no para aprobar movimiento natural.

**Controles futuros.** Mantener compatibilidad con Beom y happy si ya son públicos en la app. Separar cuerpo, cara, parpadeo y cola con responsabilidades claras. Evitar parpadeos sobre ojos felices o dormidos. Probar entradas desde diferentes instantes del Idle y disparos repetidos. Después de aprobar el salto, extender a las otras ocho acciones. Validar en el OPPO Find X8 Pro cuando Diego autorice la fase Android. Medir fluidez y recursos en el dispositivo antes de afirmar que alcanza 60 fps.

## 6. Qué contiene esta transferencia

| Ruta relativa | Uso |
|---|---|
| referencias/Beom_10_poses.png | Lámina elegida que volvió a adjuntar Diego, 1536 × 1024. Dos adjuntos eran idénticos y se guardó una sola copia. |
| referencias/Beom_10_poses_regenerada.png | Segunda interpretación a la misma resolución. Puede haber pequeñas variaciones. |
| diagnostico/ | Video original, resumen del chat y ocho fotogramas de los dos cortes con tiempos. |
| fuentes/ | beom_capas.svg y beom_piezas.vectorcraft originales. Son antecedentes, no un rig terminado. |
| historial/ | Primer beom.png y tres láminas de exploración. Solo para contexto. |

No se incluyen el proyecto Rive editable, el binario .riv, los scripts del repositorio ni las diez poses individuales del Mac. Los documentos antiguos que pedían tres diseños nuevos e Inkscape o Krita quedaron superados por estas decisiones.
