# PoC 10 · Fase 19A: propuesta visual (Rive + maquetas Compose)

Solo propuesta. La app no cambia: ni `app/`, ni `core/`, ni el Gradle de la app ni sus dependencias.
Todo se hizo en el Mac, sin el teléfono. Fecha: 2026-12-09.

## 1 · Herramientas y versiones

| Herramienta | Versión | Para qué |
|---|---|---|
| Rive CLI | 1.14.1 (`brew install --cask rive-app/tap/rive-cli`, con el OK del dueño) | Proyectos `.rml`, previsualización sin ventana (`--commands`) y `.riv` firmados (`--publish`) |
| Analíticas del CLI | desactivadas (`rive analytics off`), a petición del dueño | — |
| Cuenta de Rive | el dueño inició sesión él mismo (`rive login`); espacio de trabajo «dero», `personal: false` | Publicar sin marca de agua |
| `rive illustrate` | **sin usar** (cuesta créditos de agente) | — |
| Proyecto aparte `tools/redesign` | AGP 9.5.1, Kotlin 2.4.0, Compose BOM 2026.09.00, Roborazzi 1.78.0, Robolectric 4.17 (las versiones del catálogo de la app) | Maquetas renderizadas a PNG |
| JDK de las pruebas | 25, el toolchain que ya fija `gradle/gradle-daemon-jvm.properties` (Robolectric con SDK 36 pide ≥ 21; el JDK del Mac es 19) | — |
| Pretendard | 1.3.9 (OFL), subconjunto KS X 1001 con `pyftsubset` | Propuesta de tipografía |
| `rsvg-convert`, Pillow | Homebrew | Vistas previas de logos, GIF y comparaciones |

Todo el arte es vectorial y está **dibujado a mano** (SVG y RML). No se usó ninguna IA de imagen.

`tools/redesign` es un build aparte: no figura en `settings.gradle.kts` de la app y no depende de `:app`. Solo lee el catálogo de versiones.
- Comando: `./gradlew -p tools/redesign recordRoborazziDebug`. Tarda **14 s** con caché y unos 40 s la primera vez.
- La app no cambia: `./gradlew assembleDebug test` termina sin errores, con **765 pruebas y 0 fallos**, y ninguna captura de `app/src/test/screenshots` cambió.

## 2 · Marca de agua y coste del plan

- `rive --publish` escribe un `.riv` firmado. En los tres proyectos devuelve `allowance: null`, `credits: null` y `workspace.personal: false`: **no se gastó ningún crédito**.
- Ninguno de los tres `.riv` contiene la cadena «watermark», «made with rive» ni «rive.app» (`strings`). Los fotogramas renderizados tampoco muestran marca.
- **Coste:** el plan que ya pagó el dueño. Esta fase no pagó nada más, no cambió el plan ni activó ninguna prueba gratuita.
- **Aviso para 19B y 19D:** publicar más allá de la cuota mensual del CLI cuesta créditos. El campo `credits` lo avisa (código de salida 9). Mientras salga `null`, todo está incluido en el plan.

| `.riv` publicado | Bytes | Contenido |
|---|---|---|
| `design/rive/splash` | **551 930** (las dos escenas) | Por escena, en las compilaciones de prueba: flash2 (torre) **330 129**, flash1 (pagoda) **221 855** |
| `design/rive/beom` | **13 910** | Beom, 9 animaciones y la máquina de estados |
| `design/rive/ui` | **532 759**, de los que **4 851** son animación | El resto son las dos fuentes incrustadas: Pretendard Bold, 371 912, y Poppins Bold, 155 996. En la app se cargarían las fuentes que ya lleva el APK (`FileAssetLoader`) y el `.riv` pesaría unos 5 KB |

Casi todo el peso del splash es el **grano vectorial** (miles de puntos), no la animación. Antes de reducirlo, las dos escenas pesaban 1,08 MB. Si el APK aprieta, en 19B se puede cambiar el grano por una textura incrustada, unos 40 KB por escena.

## 3 · Runtime de Android (`app.rive:rive-android`): solo investigado, no añadido

Para no fiarme de la documentación, descargué y abrí el AAR de Maven Central.

| Pregunta | Respuesta |
|---|---|
| Versión | **11.17.2** (la más reciente, 2026-12-05), `minSdk` 21 |
| Peso por ABI | Nativo sin comprimir: **arm64-v8a: `librive-android.so` 6,52 MB + `libc++_shared.so` 1,29 MB = 7,8 MB**; armeabi-v7a 7,2 MB; x86 8,2 MB; x86_64 8,2 MB. El APK de la app ya es solo arm64 y guarda las `.so` sin comprimir (`Stored`), así que **el release pasaría de 27,4 MB a unos 35,2 MB** (+28 %). La app no lleva hoy `libc++_shared`. R8 no reduce código nativo |
| Permisos | El manifiesto del AAR **no declara ningún permiso**. Sí trae un `InitializationProvider` de androidx.startup con `exported="false"` (quita su propio inicializador). Depende de **Volley 1.2.1**, una librería de red cuyo manifiesto **tampoco declara INTERNET** |
| 100 % sin red | **Sí, si los recursos van dentro del `.riv` o los carga la app.** Hay un `CDNAssetLoader` (con Volley) que solo actúa con recursos «hosted» en la CDN de Rive; nuestros `.riv` no tienen ninguno (`embeddedAssets` o ninguno). Sin el permiso INTERNET, cualquier intento falla sin más. En 19B: `assetLoader` propio y una prueba sin red, como manda `CLAUDE.md`. Tampoco se crearían eventos «Open URL» (`RiveOpenURLEvent`) |
| Compose | API nativa de Compose en el propio AAR (`app.rive.Rive`, `rememberArtboard`, `BindViewModelInstancesEffect`). Compila contra Compose BOM 2025.11.01, Kotlin 1.9.25 y lifecycle 2.9.4: el BOM de la app (2026.09.00) manda y es más nuevo, así que no habría choque de versiones. Falta comprobarlo en 19B |
| R8 | El AAR trae su regla: `-keep class app.rive.** { *; }` (amplia: no se reducen sus clases). No hace falta ninguna regla nuestra |
| Hilo y GPU | Dibuja con su propio renderizador en GPU sobre una superficie. Hay que medirlo junto al Canvas de Games |

**Conclusión:** encaja con las reglas de seguridad (sin permisos y sin red), pero su coste real es el **peso: +7,8 MB**. Por eso propongo usar Rive solo donde Compose no llega (punto 5).

## 4 · Rendimiento esperado frente a las referencias, y qué mediría 19B

| Referencia actual | Con Rive (estimado) | Qué mide 19B |
|---|---|---|
| Arranque en frío ~300 ms | Cargar `librive-android.so` (6,5 MB, `System.loadLibrary`) cuesta unos 20–40 ms en un teléfono de gama alta; leer un `.riv` de 330 KB, unos 10–20 ms. Se puede cargar en segundo plano mientras se ve el primer fotograma, que es el color `night-deep` del splash | Macrobenchmark `StartupTimingMetric` con y sin Rive, 10 iteraciones; el objetivo es ≤ +30 ms de mediana |
| Splash de 1,5 s | La entrada dura 1,5 s y termina en reposo (Ambient en bucle), lista para el fundido | Que el fundido empiece a 1,5 s ± 1 fotograma; jank del splash (`FrameTimingMetric`) |
| Games P90 8,4 ms / P99 13,5 ms | Beom en Rive es una superficie más en la misma ventana: el coste es de GPU, no del hilo principal. Riesgo de que el P99 suba si las dos superficies se componen a la vez | El mismo macrobenchmark de Games con Beom de Rive: P90 ≤ 9 ms, P99 ≤ 15 ms |
| Memoria | +6,5 MB de código nativo mapeado, más un artboard en GPU (unos 2–4 MB para el splash a 1080 × 2400) | `dumpsys meminfo` en Dashboard y Games, antes y después |

Todo lo de esta tabla son estimaciones: en 19A no se midió nada en el teléfono.

## 5 · Dónde están las cosas, y qué haría Rive frente a Compose

**En git (esta PR):**
- `design/rive/splash/`: las 2 escenas públicas, rehechas.
  - (Retirado en 19A-5, ver §10.) `art/scenes_v2.py` generaba el SVG a partir de `tools/design/splash_vector.py`; el RML es la fuente.
  - Capas de profundidad, luz y grano, y detalles para descubrir:
    - en la torre: candados en la valla, teleférico, haces de luz, estrella fugaz y luces de la ciudad;
    - en la pagoda: barca con farol, lotos, destellos en el reflejo de la luna y pájaros.
  - Entrada de 1,5 s (`Entrance`) y bucle `Ambient`. Una capa `cover` hace el fundido limpio.
  - Las escenas privadas no se tocaron.
- `design/rive/beom/`: Beom redibujado, con la máquina de estados `Beom`.
  - View model: `attention` (booleano); disparadores `correct`, `wrong`, `streak`, `levelUp`, `sessionEnd` y `next`.
  - Estados: Idle, Attention, Correct, Wrong → PointAtAnswer (señala la respuesta hasta `next`), Streak (voltereta), LevelUp, SessionEnd y un parpadeo en otra capa.
  - **Wrong es solo animación: nada vibra.**
- `deung_dal.svg` (borrado el 2027-01-01, D0235-2; sigue en el historial de git): propuesta de estilo para Deung y Dal, con los mismos degradados suaves y sin contorno.

**Quitado de la PR tras D19-1…D19-6 (19A-2):** `design/rive/ui/` (los 3 prototipos de la interfaz), `design/logos/` (los 5 logos) y `tools/redesign/` (maquetas Compose). Sus PNG y GIF quedan como referencia en `qa/inbox/fase-19/out/` (fuera de git). **Se quedan** `design/rive/splash/` y `design/rive/beom/`, que en 19A-2 pasa a ser el reparto entero de Games (§7).

**Fuera de git, en `qa/inbox/fase-19/out/`:**
- `splash_flash{1,2}_v2.gif`: 60 fotogramas de 33 ms, la entrada completa.
- `beom_{idle,attention,correct,wrong,streak,levelUp,sessionEnd}.gif`
- `ui_{QuizFeedback,CardFlip,GoalRing}.gif`
- `deung_dal_style.png`
- `mockups/`: 43 PNG.
  - Las pantallas en claro y oscuro: Dashboard, Library, Flashcards (decks, frente y reverso), Quiz (inicio, pregunta, acierto, fallo y resultados), Grammar, Teacher, tablero de Games y Settings.
  - Las hojas `design_system_*` y `proposal_{green,warm,type}_*`.
  - Las `marks_*`, con las animaciones numeradas.
- `compare/`: 28 PNG, el antes (las capturas de la app) y el después lado a lado, por pantalla y tema.
- `logos/`: 512 px, 48 px, monocromo temático claro y oscuro, la zona segura de 66 dp y `logos_sheet.png`.

Para verlos en movimiento: `rive design/rive/splash`, `rive design/rive/beom` o `rive design/rive/ui` abren la vista previa.

**Sistema de diseño propuesto** (las PNG `design_system`, `proposal_*`):
- **Azules fijos:** Brand `#116EEE`, Action `#0047A0` (botón con borde `#002E6B`), NavActive `#1E6FD9` y el azul noche del splash.
- **Verde propio:** Jade `#0B7A55`, en lugar de `#58CC02`, que es el verde de Duolingo. Con texto blanco, el verde actual da 2,1:1 y Jade da **5,3:1**. Alternativas: Teal `#00796B` (5,3:1) y Emerald `#15803D` (5,0:1).
- **Acento cálido:** rojo bandera `#CD2E3A` solo para la racha y «Again»; oro `#F2B53A` solo para estrellas y recompensas, con texto oscuro (8,6:1).
- **Tipografía:** Poppins sigue en los títulos. **Pretendard** (OFL) se usa para el texto y el hangul.
  - Subconjunto KS X 1001: unos 370 KB por peso. Regular, SemiBold y Bold suman unos 1,1 MB.
  - Una sílaba rara fuera del subconjunto cae en la fuente del sistema.
- **Botones:** un solo estilo pulsable, con borde inferior de 4 dp, radio de 14 dp y hundido al pulsar. Variantes Action, Go, Warm, Gold y Quiet, en tamaño normal y pequeño.
- **Contraste:** `MockupTest.textPairsMeetAa` comprueba **AA (4,5:1)** en todos los pares de texto de las maquetas, en los dos temas, como el `ContrastTest` de la app. Pasa.

**Animaciones marcadas en las maquetas** (las `marks_*`):

| # | Dónde | Qué | Prototipo |
|---|---|---|---|
| 1 | Quiz: acierto, fallo y resultados | La opción correcta se pone jade, el check salta, salen chispas y el botón rebota. La opción fallada tiembla y se pone roja. En resultados, las estrellas entran una a una | **Rive** `QuizFeedback` |
| 2 | Flashcards | La tarjeta se voltea, sale volando tras «Good» y sube la siguiente del mazo | **Rive** `CardFlip` |
| 3 | Dashboard | El anillo de la meta se llena con un pequeño rebote y la llama de la racha «respira» | **Rive** `GoalRing` |
| 4 | Barra inferior | La píldora activa se desliza entre pestañas | Compose (`animateDpAsState`) |
| 5 | Teacher | Beom «lee tus notas» mientras se genera la respuesta | Rive (estado Attention de Beom) |
| 6 | Library | La barra de progreso de un PDF avanza con suavidad | Compose |
| — | Insignias | Solo una idea, sin diseñar (como pide el plan) | — |

**Qué haría Rive y qué se queda en Compose:**

| Pieza | Hoy | Propuesta |
|---|---|---|
| Escenas del splash (2 públicas) | Canvas de Compose (`splash_vector`) | **Rive**: profundidad, entrada de 1,5 s y ambiente en bucle |
| Título «Just Study Korean» / «by DERO» | Compose | **Compose** (texto accesible y la fuente de la app) |
| Escenas privadas del splash | Compose | **Compose**, sin tocar |
| Beom en Games | Canvas de Compose con parámetros | **Rive**: máquina de estados con disparadores desde el ViewModel |
| Deung y Dal | Canvas de Compose | Rive en 19C, con el estilo de `deung_dal.svg` |
| Tablero, fichas y cartas de Games | Compose | **Compose** (son la interacción y la accesibilidad) |
| Feedback del Quiz, volteo de tarjeta, anillo de meta | Compose estático | **Rive** solo para la capa animada; el texto y los botones siguen en Compose |
| Barra inferior, progreso, botones pulsables, tema y colores | Compose | **Compose** |

## 6 · Plan para 19B, 19C y 19D

**19B · Splash** (primero, porque es el que más se ve):
- Cambios de código:
  1. Añadir `app.rive:rive-android:11.17.2` al catálogo y a `:app`.
  2. Comprobar el manifiesto unido: sin INTERNET y sin nada nuevo exportado. Pasar las skills de seguridad de permisos e intents.
  3. Copiar `splash.riv` a `res/raw`.
  4. Usar un `assetLoader` propio que falle ante cualquier recurso externo.
  5. Composable `RiveSplash` dentro de la pantalla de splash, con el título en Compose encima. El fundido se hace con el `cover` o con la opacidad del contenedor.
  6. Cargar la librería en segundo plano.
- Medir: arranque en frío, jank del splash, memoria y APK (+7,8 MB). Prueba sin red. Captura de la pantalla.
- Riesgos:
  - el peso del APK;
  - `loadLibrary` en el arranque;
  - Robolectric no dibuja Rive (es nativo), así que la prueba de captura tendrá que mostrar un marcador o el primer fotograma estático.

**19C · Games:**
- Cambios de código: Beom (y luego Deung y Dal) en Rive dentro de `GameScene`. El ViewModel enlaza los disparadores (`correct`, `wrong`, etc.) y el booleano `attention`. Las posiciones salen de la tabla de `games-characters.md`.
- Medir: el macrobenchmark de Games (P90 / P99), comparado con 8,4 / 13,5 ms.
- Riesgos:
  - componer dos superficies (Canvas + Rive);
  - Reduce motion: hay que mapearlo a un estado quieto de la máquina.

**19D · Rediseño:**
- Cambios de código, en este orden:
  1. tokens y paleta;
  2. Pretendard;
  3. botón pulsable único;
  4. pantalla por pantalla, con las capturas nuevas como doradas.
- Los 3 prototipos de Rive entran en las pantallas que elija el dueño.
- El logo elegido se convierte en `ic_launcher` adaptativo (VectorDrawable) más su capa monocroma.
- Riesgos: muchas capturas cambian a la vez, así que conviene hacer una PR por pantalla. El verde nuevo cambia la memoria visual del usuario.

**Decisiones del dueño antes de 19B:**
1. ¿Usar Rive a pesar de +7,8 MB, o solo para el splash?
2. ¿Jade como verde?
3. ¿Pretendard (+1,1 MB)?
4. ¿Cuál de los 5 logos?
5. ¿Qué prototipos de animación entran en 19D?

## 7 · Fase 19A-2: Games, Teacher y las 14 escenas en Rive

Sigue siendo solo propuesta: la app no cambia. No se publicó nada en Rive en esta ronda (ni `--publish` ni `push`), así que no se gastaron créditos ni se subió nada.

### 7.1 · El reparto de Games (`design/rive/beom/`, un solo `.riv` de **182 KB**)

| Artboard | Qué es | View model (lo que escribe la app) |
|---|---|---|
| `Scene` | La escena de Games entera (411 × 196 dp × 4): fondo, Dal, fogata, Beom y Deung anidados | `beom/…`, `deung/…`, `dal/…`, `fire/…` (rutas a los de cada personaje) |
| `Beom` | Ojos nuevos (opción C), los 7 estados de antes, los 14 gestos de la fogata, la etapa 16, el remojón, el hollín, dormir y despertar, y Teacher | `fire` (racha), `lost`, `glance` (A14), `awake`, `teacher` (0 reposo, 1 escucha, 2 piensa, 3 responde), más los de 19A |
| `Deung` | Sitio y gesto de cada etapa, persecución con agua en la 16, remojón, defensa en A14, encenderse al despertar | `fire`, `lostBig`, `defend`, `awake`, `streakFlame` |
| `Dal` | Luna de noche y sol al atardecer; A14 (`laugh`) con su fotograma fijo; risa espaciada en la 16; dormido mientras carga | `mood`, `laugh`, `reduceMotion`, `settle`, `fire`, `awake` |
| `Campfire` | Etapas 2–15 (tabla GA-34), apagado normal, apagado de la 16, brasas mojadas y palos mojados | `streak`, `lost`, `lostBig` |
| `Lantern` / `Lanterns` | Farol de Hangman y Word Recall; la vista previa con la cuerda y 3 faroles | `lit`, `last` |
| `Backdrop` | Cielo, estrellas, montes, niebla, pagoda, cresta e hierba, con su movimiento suave | — |
| `Palette` (global) | Los colores de los dos temas. Al cambiar de tema, la app copia `PaletteDusk` en `Palette` | — |

- **Modo claro (atardecer):** todo lo que cambia de color está ligado a `Palette`. Fogata azul con los valores de 0.18.1 (`#2F7CF6`, `#5EC8FF`, `#EAFBFF`, `#6FD0FF`, halo al 40 %), y la «ㅋ» de A14 en `#6F4B5C`. El parpadeo más amplio de la fogata azul (0,84…1,16) no se puede ligar a un color: queda para 19C.
- **Contrato del orden:** la app dispara `fire/lostBig` + `deung/lostBig` + `beom/lost` cuando se pierde una racha de 16 o más, y `fire/lost` cuando es menor. Después pone la racha a 0. Así la máquina no tiene que adivinar qué racha había.
- **Quitar animaciones:** cada estado tiene un fotograma fijo, que es el primero de su animación. A14 tiene su estado quieto (`LaughStill`), sin botes ni partículas.
- **Rendimiento:** a lo sumo 6 chispas, 2 llamitas, 6 gotas y 3 «ㅋ» a la vez (por debajo del tope de 32). P90/P99 se mide en 19C con el macrobenchmark.

### 7.2 · Las 14 escenas del splash

- (Retirado en 19A-5, ver §10.) `design/rive/splash/art/scenes_rive.py`: la receta común. Toma la escena de `tools/design`, añade el grano, la convierte con `rive svg` y escribe la entrada de 1,5 s (la cortina se levanta y las capas se asientan por profundidad) y el bucle `Ambient`. La entrada acaba en reposo.
- `flash3_v2` (taegeuk y palacio) va en `design/rive/splash/art/`.
- Las 11 privadas van solo a `design/rive/private/`. Esa carpeta está en `.gitignore` desde **antes** de crear nada (comprobado con `git check-ignore`). Siluetas sin cara; las fotos no se abrieron ni se subieron.

| Escena | `.riv` | Escena | `.riv` |
|---|---|---|---|
| flash1_v2 | 216 KB | photo_05_v2 | 157 KB |
| flash2_v2 | 322 KB | photo_06_v2 | 153 KB |
| flash3_v2 | 128 KB | photo_07_v2 | 128 KB |
| photo_01_v2 | 166 KB | photo_08_v2 | 172 KB |
| photo_02_v2 | 138 KB | photo_09_v2 | 134 KB |
| photo_03_v2 | 154 KB | photo_10_v2 | 157 KB |
| photo_04_v2 | 124 KB | photo_11_v2 | 118 KB |

**Total: 2,2 MB.** Ninguna pasa de ~400 KB, así que no hubo que simplificar ninguna.

### 7.3 · Qué falta para integrar (📱 = necesita el teléfono)

- **19B · Splash** 📱: runtime de Rive, las 14 escenas (`flash*` en `res/raw`; las privadas desde `design/rive/private/` en el build local) y la medida del arranque.
- **19C · Games** 📱:
  - Hay que conectar la escena con el ViewModel: ojos, A14, la fogata de 2 a 15, la etapa 16 y su apagado, las brasas mojadas, los faroles y la carga con `ready`.
  - Hay que comprobar que el runtime de Android escribe en el view model global, para el cambio de tema.
  - Hay que medir P90/P99.
  - Los juegos que elija el dueño (§7.4) se hacen en Compose.
- **19D · Teacher** 📱: Beom de 48 dp junto a la última respuesta, en lugar del indicador de carga (estado 2). Escucha mientras escribes (1) y responde (3). Lo acompaña el azul de Flashcards (D19-2).

### 7.4 · Mejoras sutiles de juegos (para elegir; solo GIF, sin cambiar la lógica)

1. **Word Match:** un brillo recorre la línea de una pareja correcta y los dos anclajes hacen un anillo.
2. **Memory Flip:** las cartas aterrizan en ola con una sombra que se ajusta; una pareja suelta 12 destellos (por debajo del tope de 32).
3. **Hangul Builder:** al componer, un trazo de tinta se dibuja bajo la sílaba antes de volar al hueco.
4. **Korean Word Path:** en un fallo, el trazo se rebobina hasta la primera celda.
5. **Sentence Builder:** al ganar, una ola suave recorre las fichas y se dibuja una línea bajo la frase.

## 8 · Fase 19A-3: ojos de la app, colas largas, Namsan, Teacher y juegos (D19-7…D19-12)

Sigue siendo propuesta: la app no cambia y no se publicó nada en Rive (sin `--publish` ni `push`, sin créditos). Todo se comprobó con `rive . --verify` (0 errores; quedan 6 avisos antiguos de `DSoak` y uno de una ventana) y con capturas sin cabeza (`rive . --commands`). El `.riv` de Games pesa ahora **247 KB** (252 528 bytes; antes 182 KB).

### 8.1 · Ojos y expresiones (D19-7, D19-8)
- **Beom:** vuelven los ojos de `Beom.kt` (`drawEye`: óvalos de tinta 7 × 9 con brillo, arcos de contento, `> <`, abiertos, línea de sueño y cerrados). Se añaden **cejas**, **pupilas pequeñas que tiemblan** (susto), **espirales** (aturdido) y un ojo a medio cerrar. Todas las animaciones de Beom usan estas formas: reposo, atención, escucha, piensa, responde, contento, eufórico, frustrado, triste, orgulloso, cansado, dormido, despertando, molesto con Dal (A14), se quema (16), aturdido y aliviado (después del remojón).
- **Deung:** cejas y boca que tiembla, con su propia tabla: calma, alerta, contento, preocupado, asustado y concentrado (persigue el fuego con el agua y los ojos siguen la cola), aliviado, dormido, despertando y nervioso con el último farol.
- **Dal** no cambia.

### 8.2 · Entrada y cola (D19-9)
| Evento | Entrada (~1 s) | Cola | Vuelve a |
|---|---|---|---|
| Acierto | `Correct` | `CorrectTail`, bucle de 1,5 s ×3 (~4,5 s) | Reposo |
| Racha | `Streak` | `StreakTail`, 2 s ×2,5 (~5 s) | Reposo |
| Subir de nivel | `LevelUp` | `LevelUpTail`, 1 s ×5 | Reposo |
| A14 | `LaughIn` 1,1 s | `LaughTail` 3,6 s + `LaughEnd` 0,4 s; Beom `GlanceTail` (mejillas infladas); Deung `DDefendTail` + `DDefendOut` | Reposo (ver `design/dal-risa.md`) |
| Etapa 16 | `Fire16In` + vueltas `Run16` | `Rest16`: se para asustado y se abanica la cola; vuelve a correr con otro acierto | — |
| Apagado (< 16) | `Douse` | `DouseTail`, 4 s de humo | Sin fuego |
| Pérdida 16 | `Soaked` → `Sooty` | `SootyRest` (aturdido) → `ShakeOff` → aliviado; Deung `DRelief` | Reposo |
| Farol | `GoOut` | `OutTail`, 4 s: humo, brillo que se apaga, vaivén que se calma | Apagado |

- Las colas viven en un estado propio con salida por tiempo (`exit` > 100 %), así que cualquier disparador nuevo las corta con la mezcla de 60 ms de `AnyState`. No bloquean nada.
- **Reposos más largos y sin bucle evidente:** el `Idle` de Beom dura 10 s (respiraciones desiguales, cola, cabeza, orejas, un estiramiento) y su parpadeo 10,2 s con un doble parpadeo; `Float` de Deung 8 s; `Calm` de Dal 8 s; `Tremble` del farol 1,6 s con ráfagas.
- **Quitar animaciones:** los fotogramas fijos son los mismos de 19A-2.

### 8.3 · Namsan y Seúl (D19-10)
- La pagoda pasa a ser la **N Seoul Tower** en su monte (mismo sitio y escala, x ≈ 1412), con el mirador iluminado y balizas rojas que parpadean en la punta y a los lados.
- **Seúl** en dos planos de bruma (`cityNear` detrás del monte medio, `cityFar` detrás de la niebla), con una grúa y una antena con baliza, y un halo sobre la ciudad. De noche, 69 ventanas de las que 31 cambian despacio; al atardecer, contraluz con unas pocas ventanas encendidas.
- La ciudad empieza en x ≈ 1150, así que no tapa a Dal, a los personajes ni la fogata. **El río no cabe** detrás del monte medio sin tapar la fogata; se dejó fuera.
- El cielo pasa a un artboard propio, `Sky`, para que Dal quede **detrás de los montes**.

### 8.4 · Arreglos (§6 del prompt)
- **Racha 15:** Beom da la vuelta a la fogata **por delante y por detrás**. La escena dibuja una copia `fireFront` sobre Beom durante la mitad trasera de la vuelta (capa `Depth`, condición `beom/fire == 15`).
- **Racha 13:** Beom se tapa los ojos con la pata y asoma cada ~2 s. **Racha 12:** el reflejo de la fogata tiñe a Beom (15 % de `#FFD27A`, con parpadeo). La hierba se mece.
- **Fogata azul al atardecer:** el parpadeo amplio de 0.18.1 ya está en Rive (`AmpDusk`, escala 0,86…1,14 con `Palette.dusk = 1`). Medido: la llama varía ×1,55 al atardecer frente a ×1,41 de noche.

### 8.5 · Contrato nuevo para la app (19C/19D)
- `deung/correct`, `deung/wrong` (disparadores) y `deung/attention`, `deung/nervous` (booleanos).
- `Palette.dusk` (0 noche, 1 atardecer) y los colores `cityMid`, `towerLit`, `towerGlow`, `beacon`, `windowNight`, `cityGlow` y `towerShade`. La app los copia de `PaletteDusk` como el resto.
- `dal/settle` también corta la cola de la risa.

### 8.6 · Teacher (D19-11) y juegos (D19-12)
- **Teacher:** Beom de cuerpo entero, sin círculo, sobre la esquina superior de la burbuja de la última respuesta. Se probó sobre la pantalla real de Teacher (Roborazzi, con una prueba temporal que se borró, sin tocar las capturas de la app) en **oscuro y claro**: respuesta de una línea, respuesta larga, etiqueta *AI · from your notes*, escribiendo y con teclado (simulado: Robolectric no tiene teclado). Una comprobación automática confirma que en ningún caso tapa texto. *Piensa* sustituye a la línea «Thinking…».
- **Memory Flip:** sombra de contacto nítida y sombra difusa que crece y se aleja al levantar la carta (luz de arriba a la izquierda), y se encoge justo antes de tocar la mesa. Cálida al atardecer y fría de noche.

### 8.7 · Dónde están las vistas previas (fuera de git)
- `qa/inbox/fase-19/out/19a3/`: `expressions_sheet.png`; `events/` (cada evento solo con la entrada y con la cola entera, en GIF, más un MP4 unas 10 veces más ligero); `scene/` (Namsan de noche y al atardecer, quieto y en movimiento, y la vuelta de la racha 15); `teacher/`; `games/`.
- `design/rive/private/out/splash_all.png` y `splash_all.mp4` (ignorados por git): las 14 escenas del splash a mitad de la entrada y en el último fotograma, y un video de unos 30 s con todas seguidas. Las escenas no se cambiaron.

## 9 · Fase 19A-4: ciudad, carrera de la etapa 16, apertura y fin de sesión (D19-13…D19-16)

Sigue siendo propuesta: la app no cambia y no se publicó nada en Rive. `rive . --verify`: 0 errores y 10 avisos (los 6 antiguos de `DSoak`, 1 de ventanas y 3 de claves densas en la carrera). El `.riv` compilado pesa **306 442 bytes** (`printf "help\nquit\n" | rive . --commands`, sin publicar). Las vistas previas están listadas en `qa/inbox/fase-19/out/INDEX.md` (fuera de git).

### 9.1 · Ciudad sin velo (D19-13)
- Se quita el nodo `cityGlow` del cielo y sus claves. Quedan las ventanas (que se encienden despacio), las balizas rojas y la luz de la torre. El color `cityGlow` de la paleta queda sin uso; 19C puede quitarlo.

### 9.2 · Carrera de la etapa 16 (D19-14)
- `Run16` (Beom) y `DChase` (Deung) se rehacen: bucle de 6 s con **dos vueltas distintas** hacia Namsan y un respiro junto al fuego. En cada vuelta Beom se aleja (escala 1 → 0,27–0,31, sube al horizonte), gira y vuelve de frente hasta tamaño completo. Paso de 8 fotogramas (antes 12), cuerpo inclinado, cola que arde hacia atrás y miradas asustadas a la cola. Deung le sigue 10 fotogramas detrás con la misma perspectiva, echando agua.
- **Profundidad:** la escena tiene una capa `Lap16` (en paso con la carrera) que muestra `hillFront`, una franja del monte medio, cuando Beom está lejos detrás del monte, y `fireFront` cuando pasa por detrás de la fogata. Comprobado en el script: ni Beom ni su llama pasan sobre la luna.
- `Rest16` y `DChaseRest` desaparecen (el respiro está dentro del bucle). *Quitar animaciones:* mismo fotograma fijo.

### 9.3 · Apertura (D19-15)
- Beom y Deung: booleano **`present`** (por defecto `true`). Con `false` salen del escenario; al pasar a `true`, **A8**: Beom entra desde la izquierda en dos saltos (12 fotogramas cada uno) y saluda dos veces; Deung flota detrás 80 ms después y se asienta con un pequeño rebote. Luego `EnterTail` (mira alrededor) y reposo.
- **Carga y A8 sin repetirse (propuesta, decide el dueño):** si la sesión se prepara en más de ~300 ms, los personajes empiezan dormidos donde están (`awake = false`) y despiertan cuando el tablero está listo, sin A8. Si está lista antes, A8. Nunca las dos. La pantalla completa se recoge al escenario a los 700 ms en ambos casos.
- Artboard nuevo **`Tall`** (`tall.rml`, 411 × 905 dp a 2×): la escena abajo, más cielo y una segunda Dal arriba. `scene/full`: 0 juego (la app muestra los 196 dp de abajo), 1 apertura, 2 resumen (la escena crece 1,6× en torno a los pies de Beom, que queda en el tercio inferior). La app lo pondría con `FitWidth` + abajo.

### 9.4 · Fin de sesión (D19-16)
- Beom y Deung: número **`ending`** (1 ganada ≥ 60 %, 2 menos, 3 sin rondas) + disparador `sessionEnd` (Deung tiene uno nuevo). Con `ending = 0` queda el `SessionEnd` antiguo.
  - **Ganada:** baile de victoria (8 tiempos de 300 ms con balanceo, estirón y brazos alternos), reverencia y luego sigue con la mirada los faroles que suben; Deung rebota con el halo latiendo.
  - **Menos del 60 %:** dos asentimientos y brazo arriba, animando; Deung asiente.
  - **0 rondas:** bostezo, estiramiento con los dos brazos y saludo de despedida; Deung baja su luz despacio (halo a 0,62) y entorna los ojos; Dal dice adiós (disparador nuevo **`dal/bye`**, balanceo con la cara orgullosa).
  - Cada caso termina en una cola tranquila en bucle mientras el resumen está abierto. Dal pasa a `Proud` (mood 3) en ganada y perdida.
- Los textos, cifras y botones del resumen no cambian. Los faroles siguen en Compose (`RisingLanterns`).

### 9.5 · Cómo se hicieron las vistas a pantalla completa
- La UI que rodea la escena (barra superior, tablero, tarjeta del resumen) es la de la app, sacada con una prueba Roborazzi temporal que se borró después; las capturas de la app no cambian. El título y los faroles se dibujan como los dibuja Compose.

### 9.6 · Contrato nuevo para la app (19C/19D)
- `beom/present`, `beom/ending`, `deung/present`, `deung/ending`, `deung/sessionEnd`, `dal/bye`, `scene/full` y el artboard `Tall`.
- La fila «Etapa 16» de §8.2 queda sustituida por §9.2.

## 10 · Fase 19A-5: el splash, escena por escena (D19-17…D19-20)

Solo el splash. Las 13 escenas (D19-18: flash1–3 y photo_01–10; photo_11 desaparece porque su foto se borró) se redibujaron midiendo cada referencia. Ya no se reutiliza la composición de 19A-2.

### 10.1 · Cómo se hizo
- **Un solo script:** `design/rive/splash/art/scenes.py` dibuja en porcentajes del lienzo (1080 × 2400) y escribe `<escena>.svg` y `<escena>.rml`. El `.rml` lleva la entrada de 1,5 s (`Entrance`, 90 fotogramas: cortina, capas que se asientan por profundidad, luces y partículas) y el bucle `Ambient`. Al final de la entrada la escena queda en reposo, lista para el fundido. El título y «by DERO» siguen en Compose.
- Se retiraron `scenes_rive.py`, `scenes_v2.py` y los `flash*_v2.*`. `rive.yaml` apunta a `flash2`.
- **Por escena:**
  - Una nota con el encuadre, el horizonte, la fuga, cada elemento en %, la luz y los colores.
  - Un recorte vertical que deja el sujeto donde está en la foto (`x0 = p·(1 − ancho)`).
  - Rondas de comparación (lado a lado, 50 % y bordes) hasta que los elementos principales quedan a ≤ ~3 %. Todas las escenas tienen 2 o 3 rondas.
  - Las notas y las comparaciones contienen la foto y quedan fuera de git, en `design/rive/private/out/{notes,compare}/` (D19-17).
- **Comprobado:**
  - `rive . --verify`: 0 errores, 0 avisos.
  - Ningún `.rml` ni `.svg` tiene `Image`/`ImageAsset`, `data:image` ni una ruta a `picsIcons`.
  - Las personas son siluetas sin cara.
- **Repositorio público (D19-19):** el commit solo lleva `.rml`, `.svg`, `scenes.py`, `rive.yaml` y documentos. No entra ningún JPG/PNG/WebP.

### 10.2 · Escenas y peso del `.riv`

Cada escena se compiló sola. Las 13 juntas pesan **2 248 272 bytes**.

| Escena | Bytes | Qué cambió respecto de 19A-2 |
|---|---|---|
| flash1 | 114 697 | Pagoda de dos tejados cortada por el borde (antes eran 3 y llegaba a y≈22). Sin pinos. Luna 5 % más abajo. |
| flash2 | 163 735 | Torre en x54,5 (antes 4 % a la izquierda). Cima en y35. Colina ancha medida. Sierras abajo en y77–79. |
| flash3 | 106 235 | S del taegeuk horizontal; taegeuk grande arriba a la derecha con disco oscuro. Palacio a escala. Sin figura. |
| photo_01 | 166 618 | Puerta, patio, figura con gat y visitantes medidos sobre la foto. |
| photo_02 | 148 393 | Alero encima, hastial, escalinata y figura caminando, con las posiciones de la foto. |
| photo_03 | 151 843 | Ahora es el pasillo de torii rojos con faroles de papel y el farol metálico (19A-2 tenía faroles en un pasillo azul). |
| photo_04 | 114 088 | La torre vista desde abajo con la base iluminada en azul. Sin la escalinata, que la foto no tiene. |
| ~~photo_05~~ | 349 192 | **Quitada en 19B-2 (D19-22).** Cauce en curva, piedras de paso, paseo y masas de follaje en lugar de copas redondas. La más pesada, por el follaje. |
| photo_06 | 253 571 | Piedra SKKU, figura con toga y birrete, follaje en masas. |
| photo_07 | 162 727 | Tejados de pétalo de la biblioteca, césped y cúmulos con volumen. |
| photo_08 | 185 505 | La misma biblioteca al atardecer, arbustos oscuros y pino a la izquierda, cielo más gris. |
| photo_09 | 187 954 | La torre desde abajo con las proporciones medidas (cabeza, plato, collar, fuste), árboles y fuste más claros. |
| photo_10 | 144 338 | Dos tejados con su silueta real y ménsulas iluminadas (dorado y verde). Tres arcos. Taxi y furgoneta. Banda roja del carril. |

### 10.3 · Lo que no es exacto
- El estilo del splash manda sobre la foto: paleta cerrada (azules y los acentos de cada escena), ≤ 700 trazados y ≤ 16 capas. Hay texturas sutiles, pero no se calca.
- Solo el rótulo «SKKU» de photo_06 se dibuja, porque es el tema de la escena. El resto del texto (placas, coches, rótulos) son marcas que no se leen.
- Los rojos de photo_10 (la banda del carril y un piloto) entran como acento porque están en la foto.
- El peso de photo_05 (349 KB) venía del follaje. Se quitó en 19B-2 (D19-22).

### 10.4 · Vistas previas (fuera de git)
- `qa/inbox/fase-19/out/19a5/`: un GIF y un MP4 por escena (75 fotogramas de 33 ms, la entrada y el inicio del bucle), `<escena>_last.png`, `splash_all.mp4` (las 13 seguidas) y `splash_all.png`. Ninguna contiene fotos.
- Se borraron de `design/rive/private/out/` las vistas de 19A-2. En la carpeta solo quedan `compare/` y `notes/`.

## 11 · Fase 19B y 19B-2: el splash en la app

- **19B (D19-21):** las escenas se dibujan con `app.rive:rive-android` 11.17.2, un `.riv` por escena en `app/src/main/assets/splash/`. Cifras en `docs/DECISIONS.md` (D19-21). Las SVG `flash1–3` quedan de respaldo.
- **19B-2 (D19-22):** fuera `photo_05` (el arroyo): no quedó bien. Quedan 12 escenas, sin renumerar. Los 12 `.riv` de la app pesan 1 899 704 bytes.
- **19B-2 (D19-23):** el splash dura 1,7 s. El fundido sigue durando ~270 ms (empieza a 1 430 ms); el título y «by DERO» entran a los mismos milisegundos que antes. Con *Quitar animaciones*, el último fotograma de la entrada (1,5 s). Medidas en `docs/DECISIONS.md` (D19-22, D19-23).

## 12 · Fase 19C-1: la escena de Games en la app

- **D19-24:** la escena de arriba del tablero se dibuja con Rive (`app/src/main/assets/games/scene.riv`, compilado con `rive . --publish` en `design/rive/beom/`, sin subir nada). Contrato y cifras en `docs/DECISIONS.md` (D19-24).
- **Cambios en el proyecto Rive** (cableado, sin rediseño): `beom/look` mueve el nodo nuevo `look` (dentro de `eyes`); `lantern.rml` gana las instancias `L4` y `L5`; `scene.rml` gana la cuerda, 5 faroles anidados (`ln1…ln5`), las propiedades `l1…l5` y `lanterns`, y la capa `Lanterns` (`LanternsNone`, `Lanterns3`, `Lanterns4`, `Lanterns5`). `rive . --verify`: 0 errores, los mismos 10 avisos.
- **Lo que no salió igual que las vistas previas:** los faroles van a la derecha de Deung, bajo la luna (la vista previa no tenía personajes y Beom los tapaba). Los pétalos de racha y el vaivén de los montes al cambiar de juego eran del Canvas y no están en Rive. La apertura y el fin de sesión siguen en Canvas (19C-2), así que al acabar la apertura se ve el paso a Rive.
- **Pruebas:** `RiveStageTest` (JVM: rachas 2, 3, 15, 16 y 17; pérdidas en 5 y en 16; rachas 0–3 después; A14; faroles) y `RiveGamesSceneTest` (en el OPPO: el `.riv` carga, existen todas las entradas que escribe la app, una ruta falsa falla, y cada estado dibuja un fotograma distinto).


## 13 · Fase 19C-2: apertura, fin de sesión, pétalos, vaivén y mejoras de juegos

- **D19-25, D19-26 y D19-27** en `docs/DECISIONS.md`, con las cifras.
- **La app dibuja el artboard `Tall`** (antes `Scene`) en una sola superficie de pantalla completa: todas las entradas van bajo `scene/`. La traslación del juego es `-(alto − ancho × 392/822)`: la escena de 196 dp queda arriba, como el Canvas.
- **Cambios en el proyecto Rive** (cableado, sin rediseño; `rive . --verify`: 0 errores, los mismos 10 avisos; `.riv` 311 824 bytes):
  - `backdrop.rml`: view model `Backdrop` con el disparador `sway`, ids en `far`, `mid`, `namsan`, `cityNear` y `cityFar`, la capa `Sway` y la animación `Sway` (29 fotogramas).
  - `scene.rml`: el nodo `petals` (12 óvalos de 6 × 10 dp, el primer hijo para quedar delante de todo), la animación `Petals` (78 fotogramas, con los valores de `Random(11)` del Canvas), la capa `Petals`, el disparador `petals` y la propiedad `backdrop`.
  - `tall.rml`: el cielo alto se oculta en el juego (`Stage`), porque entonces no se ve.
- **Lo que no quedó igual que las vistas previas:** el cielo alto aparece con un fundido de 240 ms al decidir la apertura (en la vista previa la escena estaba desde el instante 0, pero entonces aún no se sabe si la carga será lenta). Los faroles no se mecen con los montes (D19-25). En Word Match, el brillo sale aunque la cinta del resultado ya esté subiendo si la ronda tiene muchas parejas.
- **Pruebas:** `RiveStageTest` (JVM: la regla de los 300 ms, `riveCast`, los tres finales y `riveFull`) y `RiveGamesSceneTest` (en el OPPO: existen las entradas nuevas, y la apertura dormida, el despertar, fuera, A8, el juego, el resumen y los tres finales dibujan cada uno un fotograma distinto). La actividad del benchmark admite `opening` (ms de carga) y `ended` (`won`, `fewer`, `zero`).
- **Arreglos tras la prueba a mano en el OPPO:**
  - El primer fotograma de la apertura ya sale con su modo y su reparto: antes la escena se fundía desde la disposición del juego y se veían dos lunas.
  - Mientras la apertura no se decide, los personajes ya están en escena, así que la carga lenta sale dormida directamente, sin A8.
  - A10 se escribe como estado del resumen (`riveFull(2, final)`), no como un evento: si la escena carga con el resumen abierto, el final también se reproduce.
- **A mano en el OPPO:**
  - Probado en la app QA: la apertura lenta y rápida, el final con 0 rondas.
  - Probado en la actividad del benchmark (palabras inventadas): el final ≥ 60 % y < 60 %, los 5 juegos mejorados, Hangman (los faroles se apagan como vidas) y Word Recall (5 faroles).
  - «Quitar animaciones» no se probó en el teléfono, porque cambiar ese ajuste requiere permiso; lo cubren las capturas con `LocalFrozenMotion`.
  - La actividad admite además `game` (`memory`, `builder`, `path`, `sentence`, `hangman`, `recall`).

## 14 · Fase 19C-3: nombre y cierres

- **D19-28** en `docs/DECISIONS.md`: el nombre `JustStudy한국어`.
- La línea de Sentence Builder va solo bajo la frase. El brillo de Word Match termina antes de que suba la cinta del resultado: dura `min(450 ms, lo que falta hasta el resultado)`.
- **Repetido en el OPPO tras los arreglos de la 19C-2:**
  - `RiveGamesSceneTest` y `RiveSplashTest` en la QA: 4 pruebas OK.
  - A mano en la QA, la apertura lenta: dormidos, una luna y sin A8; luego despiertan. En la QA la carga con tus datos siempre pasa de 300 ms, así que la segunda entrada también sale dormida.
  - En la actividad del benchmark (palabras inventadas): la apertura rápida (una luna y A8), el fin con la escena cargando con el resumen ya abierto (A10 se reproduce), Sentence Builder y Word Match.

## 15 · Fase 19D: Beom en Teacher y el reverso de Flashcards

- **D19-29** en `docs/DECISIONS.md`.
- **Código:** `ui/teacher/TeacherBeom.kt` (carga, estados y el composable) y el hueco `beom` de `TeacherContent`. Sin `beom` (Rive no arranca, o las capturas de Robolectric), Teacher no cambia.
- **Pruebas:**
  - `TeacherBeomTest` (JVM): Beom no se solapa con ningún texto en una respuesta de una línea, en una larga con una pregunta larga, con *AI · not from your notes* y con el teclado abierto. Además, *piensa* sustituye a la línea y TalkBack la sigue leyendo, sin Rive todo queda como antes, y los estados salen bien.
  - Para comprobar que la prueba sirve, se bajó a Beom 40 dp a propósito: fallan 4 casos.
  - `TeacherBeomRiveTest` (OPPO): el `.riv` carga, existe `teacher` y cada estado dibuja un fotograma distinto.
- **Capturas:** cambian solo las 6 del reverso de Flashcards. Las de Teacher no cambian, porque Robolectric no dibuja Rive.
- **A mano en la QA, en claro y oscuro:**
  - Probado: una pregunta respondida por las reglas, las preguntas que llegan a Nano, el teclado abierto y el reverso de una tarjeta.
  - Nano respondió (0,5 y 2,8 s), pero la validación de la app rechazó sus dos respuestas, así que salió «Your notes don't cover this». Eso ya pasaba antes de esta fase.
- **Arreglo encontrado en el OPPO:** el primer intento cerraba el `.riv` recién cargado y la app se cerraba al enviar una pregunta. Ahora cada efecto cierra solo su propio valor.
