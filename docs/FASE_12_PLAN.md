# Fase 12 — Music Study (BETA)

> **Para Claude Code:** PR pequeños, en el orden de la sección 3. Un commit por tarea; cada tarea empieza por sus pruebas. **No se mergea ningún PR sin la confirmación del dueño.** Tras cada PR: informe corto con ✅/⚠️/❌ y **para**.
>
> **Diseño:** `design/music.md`. Manda sobre las demás fichas donde las contradiga.
> **Medición y prompts:** `docs/poc/7-music.md` (PoC 7, prompts v3, validadores y heurística de romanización).
> **Plan de referencia del dueño:** su archivo «Music Study Feature» (copia en `qa/private/music/`). **Este plan manda sobre él.**
>
> 📱 **Teléfono:** en los PR que lo dicen. Siempre con la app QA (`.qa`) y el respaldo del dueño; **la app QA se desinstala al acabar cada prueba**. La app del dueño solo se toca con su OK y con `install -r`.

---

## 0 · Decisiones (dueño, 2026-11-27/28)

| ID | Decisión |
|---|---|
| D12-1 | **Music Study va en BETA y es independiente.** No toca Library, Quiz, Teacher, Games, Grammar ni el Dashboard. Las letras **no** son notas: no entran en Library, ni en la búsqueda de Teacher, ni en Games ni en el Quiz. El tiempo aquí no cuenta como estudio (D11-2). |
| D12-2 | Las explicaciones van **solo en inglés**. La letra puede mezclar coreano e inglés, y esa mezcla es parte central de la función. |
| D12-3 | Las canciones, sus líneas, los análisis y el origen de las palabras guardadas quedan **fuera del respaldo**: son tablas solo del teléfono, como Games, y se pierden al desinstalar. |
| D12-4 | **Prompts v3 de la PoC 7.** Explain va **sin ejemplos coreanos del modelo** (los ejemplos salen de tus notas; si no hay, ninguno). *Other readings* **no se muestra**. |
| D12-5 | Translation lleva la etiqueta **«AI translation · may be wrong»**. Tu traducción por línea es tuya: sin AiMark. |
| D12-6 | Forma base, partícula y terminación las dan **las reglas** (Lookup, ya corregido en #80; EndingMatch). Nano solo explica en inglés. |
| D12-7 | **Una palabra de una canción solo pasa a tus tarjetas si tú confirmas o corriges su significado**, en el mazo propio **Songs**. Lo que no confirmas nunca se guarda como tuyo. |
| D12-8 | Sin búsqueda, sin APIs, sin streaming, sin compartir y sin OCR. **Ninguna letra en git, en los logs ni en las pruebas:** los textos de prueba los inventa Code (originales, nunca de canciones reales). |

En el PR 0 se anotan D12-1…D12-8 en `docs/DECISIONS.md`.

---

## 1 · Reglas de la fase

- **Sin `INTERNET`, sin permisos nuevos y sin dependencias nuevas.** El manifiesto unido, igual que en 0.14.0. Importar va por SAF.
- **El respaldo `.jsbackup.zip` v1 no cambia:** las tablas nuevas no entran en `BackupSchema`. `BackupUnchangedTest` pasa en cada PR. La única escritura en una tabla del respaldo es la tarjeta que tú confirmas (D12-7), y es un dato, no un cambio de esquema.
- Las doradas no se tocan.
- **Nano solo por `NanoGate`**, cada uso con su prompt versionado, su validador y AiMark. Lo que no pasa el validador no se muestra.
- **Nada fuera de BETA cambia**, salvo lo que dice la sección 2.
- Componentes y tokens de siempre. El teléfono no vibra. Ni letras ni texto de las notas en los logs.

---

## 2 · Qué cambia fuera de Music Study (solo esto)

| Dónde | Cambio |
|---|---|
| **BETA** | Una quinta Card, **Music Study** (`music.md` §1) |
| **Flashcards** | El mazo propio **Songs** sale entre tus mazos cuando guardas la primera palabra. Se crea con lo que ya existe para los mazos propios |
| **Base de datos** | Migración v7 → v8 con tablas solo del teléfono |

---

## 3 · PR, en orden

| # | Rama | Contenido | 📱 | Migración |
|---|---|---|---|---|
| 0 | `docs/fase-12` | Este plan, `design/music.md` y D12-1…8 en DECISIONS | NO | — |
| 1 | `fase-12/datos` | Tablas, repositorio, importar (pegar, .txt y PDF), heurística de romanización, sin pantallas | NO | v7 → v8 |
| 2 | `fase-12/biblioteca` | Card en BETA, My Songs, Add a Song (origen + editor) | SÍ | — |
| 3 | `fase-12/lector` | Lector, selección, hoja de palabra (Reader de F8), tu traducción y el progreso | SÍ | — |
| 4 | `fase-12/analisis` | Hoja de análisis con las 5 pestañas, `NanoGate`, caché y estados | SÍ (Nano) | — |
| 5 | `fase-12/palabras` | Guardar una palabra (confirmar) y la pantalla Song Words | SÍ | — |
| 6 | `fase-12/entrega` | 0.15.0, ronda en la app QA e instalar con OK | SÍ | — |

---

## 4 · Tareas por PR

### PR 1 · Datos e importación

1. **Tablas solo del teléfono** en `D/db/MusicTables.kt`, más `APP_TABLES`, a mano siguiendo el formato del generador (DECISIONS: `gen_room_entities.py` ya no se ejecuta):
   - `songs(id, title, artist?, album?, source /*paste|txt|pdf*/, favorite, created_at, opened_at)`;
   - `song_lines(id, song_id, position, text, stanza_break, user_translation?, reviewed_at?)`;
   - `song_analyses(id, song_id, first_line, last_line, word?, action, with_context, prompt_version, result, created_at)`. Clave de caché: canción + rango + palabra + acción + contexto + versión;
   - `song_words(flashcard_id, song_id, line_position, created_at)`: el origen de la palabra guardada.

   `MIGRATION_7_8` solo con `CREATE TABLE IF NOT EXISTS` e índices. Pruebas: `MigrationTest` 7→8 con las tablas del respaldo idénticas (sha256), `BackupUnchangedTest` con filas en las tablas nuevas e `IntegrityTest`.
2. **`D/music/SongRepository.kt`:**
   - crear, renombrar, editar líneas (partir, unir, borrar, mover salto de estrofa), favorita y abrir (`opened_at`);
   - borrar una canción quita sus líneas y análisis **en una transacción**, pero nunca las tarjetas ya guardadas. `song_words` de esa canción se queda; si muestra la canción, pone *(deleted song)*;
   - progreso: repasadas / total.
3. **`K/music/LyricsImport.kt`** (sin Android):
   - normalizar el texto (NFC, saltos de línea, espacios);
   - la primera línea «Título - Artista» (opcional);
   - las líneas vacías como saltos de estrofa;
   - límite de 400 líneas.
   El PDF pasa por el lector de `:core:pdf` y se queda con el texto por líneas; sin texto, error *no_text*.
4. **`K/music/Romanization.kt`:** la heurística de la PoC 7 tal cual. **Antes de copiarla,** di qué lista de palabras inglesas usó la PoC, de dónde viene, su licencia y su tamaño. Si no es de dominio público o MIT/Apache, o pasa de ~150 KB, **PARA y pregunta.**
5. **Pruebas** con textos de prueba **inventados**, nunca canciones reales:
   - `LyricsImportTest`: título y artista, estrofas, 400 líneas, vacío, solo espacios y texto con mezcla;
   - `RomanizationTest`: los casos de la regla 1 y la 2, y que las líneas en inglés de verdad no se marcan;
   - `SongRepositoryTest`: CRUD, borrar en cascada y progreso.

### PR 2 · Biblioteca e importación (`music.md` §1–3)
- `Screen.Music`, `Screen.MusicImport` y `Screen.MusicEdit(songId?)`, con su `encode` y prueba de ida y vuelta.
- La Card en BETA, My Songs (filtros, estrella, menú, borrar) y Add a Song (los tres orígenes y el editor con el aviso de romanización).
- **Pruebas:** ViewModels (filtros, guardar deshabilitado sin título, descartar cambios) y Roborazzi de My Songs (vacío y con 3 canciones), el origen, el editor con aviso y el error de PDF sin texto, en claro y oscuro.
- 📱 En la app QA: importa con el arnés las 5 canciones de `qa/private/music/canciones/*.txt` (sin pasar por el selector). Abre el editor de una y guarda. Y una importación por **Paste** escribiendo 3 líneas **inventadas**. Desinstala al acabar.

### PR 3 · Lector (`music.md` §4)
- Reutiliza el `AnnotatedString` por línea y `Lookup` del Reader (F8). Las partes en inglés van en cursiva (los tramos se separan como en la PoC).
- Selección de 1 a 4 líneas seguidas, la barra de selección, A−/A+, tu traducción por línea y las marcas de repasada.
- **Pruebas:** la selección (extender, reducir, el límite de 4), el tamaño de letra que se recuerda, el progreso y los estados de la canción, y Roborazzi del lector (sin selección, con 2 líneas elegidas y con una traducción tuya).
- **Rendimiento:** macrobenchmark corto, desplazarse por una canción de 400 líneas **inventadas** sin tirones (P90 ≤ 8,4 ms, la referencia de hoy).

### PR 4 · Análisis con Nano (`music.md` §5)
1. Cinco `AiUse` nuevos (`MusicMeaning`, `MusicTranslation`, `MusicGrammar`, `MusicWords`, `MusicExplain`), cada uno con el plazo que midió la PoC más un margen.
2. **Prompts:** en `K/ai/MusicPrompts.kt`, los de la **v3 de la PoC 7, tal cual** (versión `music-3`), con dos cambios:
   - **Explain sin la parte de los ejemplos** (versión `music-3e`);
   - *Other readings* se sigue pidiendo (para no cambiar lo medido), pero no se muestra.
3. **Validadores** de la PoC: inglés; coreano solo de la selección o de los facts; que no continúe la canción; con sus encabezados.
4. **Facts por reglas:** tramos, forma base, partícula y terminación (Lookup y EndingMatch), y el significado si está en tus notas.
5. **Caché** en `song_analyses`. Cancelar corta la llamada; Retry; los estados *sin Nano* y *ocupado*. Cada análisis abierto marca como repasadas sus líneas.
6. *Words*: las palabras de tus notas salen sin modelo; las otras, con el significado de Nano. *Explain*: los ejemplos con la búsqueda de Teacher en tus notas.
7. **Pruebas:**
   - de prompts y validadores, con salidas buenas y malas (coreano inventado, verso continuado, sin encabezados, en otro idioma);
   - de la caché (la segunda vez no llama a Nano);
   - de los estados, con el modelo falso;
   - Roborazzi de las 5 pestañas y los estados.
8. 📱 **Comprobación de `music-3e`:** 10 selecciones de las 5 canciones, en la app QA. La explicación de Explain sin ejemplos tiene que seguir siendo útil: tu nota con fuentes, como en la PoC. Si baja de 8/10, **PARA**. Y tiempos: p90 ≤ 10 s por acción.

### PR 5 · Palabras (`music.md` §6)
1. **Guardar:**
   - diálogo con Korean (solo hangul) y Meaning, los dos editables;
   - al confirmar, una tarjeta en el mazo propio **Songs** (`createCustomDeck` o lo que ya exista para añadir a un mazo propio) y su fila en `song_words`;
   - **el significado que se guarda es el que tú dejaste** en el campo; sin confirmar, no se guarda nada.
   - **Si para crear una tarjeta que no viene de tus notas hace falta cambiar una tabla del respaldo** (columnas nuevas), **PARA y pregunta.**
2. **Song Words:** la lista, *Study Song Words* y quitar con Undo. `rebuildWordState()` donde haga falta (H-03).
3. **Pruebas:**
   - sin confirmar no hay tarjeta;
   - el significado guardado es el editado;
   - una palabra ya en tus tarjetas no se duplica;
   - quitar con Undo;
   - Learned y H-03 siguen cuadrando;
   - Roborazzi.

### PR 6 · Entrega
1. `versionName` 0.15.0. El manifiesto unido, igual que en 0.14.0. Skills de permisos e *intents*.
2. 📱 Ronda en la app QA con el respaldo, en claro y oscuro:
   - importar una canción;
   - editarla (quitar una línea);
   - analizar una línea mezclada con las 5 pestañas;
   - guardar una palabra;
   - estudiarla en Song Words;
   - borrar la canción;
   - `dumpsys netstats` = 0 B.
   Desinstala al acabar.
3. Instalar en la app del dueño solo con su OK, **después de que haga su respaldo**.

---

## 5 · Condiciones de parada

Para y pregunta si:
- el manifiesto gana un permiso, algo pide red o hace falta una dependencia;
- cambia una dorada o una tabla del respaldo (sha256), o guardar una palabra exige cambiar el esquema del respaldo;
- una migración no deja idénticas las tablas del respaldo;
- cambia una captura de una pantalla fuera de BETA o Music Study;
- la lista de palabras inglesas no tiene licencia libre clara o pesa más de ~150 KB;
- `music-3e` baja de 8/10 o el p90 pasa de 10 s;
- aparece una letra real en un archivo que va a git, en una prueba o en un log;
- algo pide aceptar un diálogo del sistema o cambiar un ajuste del teléfono;
- un PR pasa de ~600 líneas de código de producto (se parte).

---

## 6 · Prompt para Claude Code

```
Fase 12, Music Study. Lee docs/FASE_12_PLAN.md entero y, de cada PR, solo las secciones que cita de design/music.md y de docs/poc/7-music.md.
Haz los PR en orden: 0, 1 … 6. Tras cada PR: verificación completa, informe con ✅/⚠️/❌ y PARA.
Reglas: un commit por tarea; cada tarea empieza por sus pruebas; sin permisos ni dependencias nuevas; respaldo y doradas intactos;
nada fuera de la sección 2; letras nunca en git, logs ni pruebas; app QA desinstalada tras cada prueba; mi app solo con mi OK.
Si se cumple una condición de parada (sección 5), para y pregunta. Empieza por el PR 0.
```
