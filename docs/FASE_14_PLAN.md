# Fase 14 — Notes (BETA) y varias canciones a la vez

> **Para Claude Code:** PR pequeños, en el orden de la sección 3. Un commit por tarea; cada tarea empieza por sus pruebas. **No se mergea ningún PR sin la confirmación del dueño.** Tras cada PR: informe corto con ✅/⚠️/❌ y **para**.
>
> **Diseño:** `design/notes.md` (pantallas) y la sección 5 de este plan (Music Study). Mandan sobre las demás fichas donde las contradigan.
> **Orden con la fase 13:** esta fase va **antes**. La fase 13 no cambia: el documento Notes es un documento más y entra en el paquete (D13-9, incremental).
>
> 📱 **Teléfono:** en los PR que lo dicen. Siempre con la app QA (`.qa`) y el respaldo del dueño; **la app QA se desinstala al acabar cada prueba**. La app del dueño solo se toca con su OK y con `install -r`.

---

## 0 · Decisiones (dueño, 2026-12-01)

| ID | Decisión |
|---|---|
| D14-1 | **Notes va en BETA.** Una nota aceptada es **tuya**: se escribe en un único documento **Notes** de Library, con el formato de la plantilla y **una nota por página**. Desde ahí llega a Flashcards (mazo **Notes**), Games, Grammar, Grammar Lab, Teacher y Quiz por el camino de siempre. |
| D14-2 | **Primero las reglas:** ellas deciden el tipo (Word / Sentence / Grammar) y si ya lo tienes. Nano solo propone, **en inglés**: Meaning o Translation, Context y Explanation. Si las reglas no deciden el tipo, Nano elige entre los tres (enum validado). Tú siempre puedes cambiarlo. |
| D14-3 | **Nada de Nano se guarda sin que tú lo aceptes (Keep) o lo edites, campo a campo.** Una vez aceptado es tuyo y no lleva AiMark, como en D12-7. |
| D14-4 | **Nano no escribe coreano.** Los ejemplos salen de tus notas (los marcas tú) o los escribes tú. La fase 13 podrá añadir ejemplos verificados, con la marca *AI (Claude)*. |
| D14-5 | **El respaldo `.jsbackup.zip` v1 no cambia, y no hay migración.** Las notas viajan en el respaldo como un documento normal (fila + PDF + extraído). Sin tablas nuevas. |
| D14-6 | **Music Study acepta varios archivos a la vez** (.txt y PDF, hasta 20). Library ya lo hacía. |
| D14-7 | Sin `INTERNET`, sin permisos nuevos y sin dependencias nuevas. El PDF se escribe con `android.graphics.pdf.PdfDocument`, que es del sistema. |
| D14-9 | **Hasta 10 notas por vez**, separadas por una línea en blanco. Cada nota se revisa por separado. **Add** guarda las que están listas con **una sola** escritura del PDF y **un solo** reprocesado. |
| D14-8 | **El texto de las notas nunca va a git, a los logs ni a las pruebas.** Las pruebas usan palabras y reglas comunes que inventa Code, nunca de las notas del dueño. |

En el PR 0 se anotan D14-1…D14-9 en `docs/DECISIONS.md`.

---

## 1 · Reglas de la fase

- **El manifiesto unido queda igual que en 0.15.1.** `BackupUnchangedTest` pasa en cada PR. Las doradas no se tocan.
- **Un solo camino de procesado.** Notes no escribe en `grammar_points`, en `notes_fts` ni en las tarjetas por su cuenta. Escribe el PDF y llama al procesado que ya existe (parser → `saveExtracted` → `storeGrammar` / `index` / `syncTopics` → `createCards`).
- **Nano solo por `NanoGate`**, con un prompt versionado (`notes-v1`), su validador y AiMark. Lo que no pasa el validador no se muestra.
- **Nada fuera de BETA cambia**, salvo lo que dice la sección 2. El teléfono no vibra.

---

## 2 · Qué cambia fuera de Notes (solo esto)

| Dónde | Cambio |
|---|---|
| **BETA** | Sexta Card, **Notes** (`notes.md` §1) |
| **Library** | Sale el documento **Notes**. Su diálogo de borrar añade una línea. Un `Notes.pdf` subido por el selector se renombra a *Notes (2).pdf* (`notes.md` §5) |
| **Flashcards** | El mazo **Notes** (nombre sin `.pdf`) |
| **Documentos** | Una función nueva: **reemplazar el PDF de un documento y reprocesarlo**, conservando su id, sus tarjetas y sus repasos |
| **Music Study** | Selección múltiple en *Pick a .txt File* y *Pick a PDF* (sección 5) |

---

## 3 · PR, en orden

| # | Rama | Contenido | 📱 |
|---|---|---|---|
| 0 | `docs/fase-14` | Este plan, `design/notes.md` y D14 en DECISIONS | NO |
| 1 | `fase-14/canciones` | Varias canciones a la vez (sección 5) | SÍ |
| 2 | `fase-14/notes-datos` | Plantilla → PDF, prueba de ida y vuelta, `NotesBook`, reemplazar y reprocesar, mazo Notes. Sin pantallas | SÍ (instrumentada) |
| 3 | `fase-14/notes-pantallas` | Card, My Notes, Write, Suggestion **solo con reglas** | SÍ |
| 4 | `fase-14/notes-nano` | `NotesAi`, prompt `notes-v1`, validador, Keep/Edit, medición | SÍ (Nano) |
| 5 | `fase-14/entrega` | 0.16.0, ronda en la app QA e instalar con OK | SÍ |

---

## 4 · Tareas por PR

### PR 1 · Varias canciones
Lo de la sección 5. Pruebas con .txt inventados: uno con cabecera, uno sin cabecera, uno vacío y un PDF sin texto. 📱: elegir 3 a la vez en la app QA.

### PR 2 · Datos de Notes
1. **`NoteEntry`:** `kind`, `korean`, `meaning`, `context`, `structure`, `explanation`, `examples` (pares ko/en), `note` y `created`.
2. **`NoteTemplate.render(entry)`:** devuelve el texto exacto de `NOTES_TEMPLATE.md`.
   - Word y Sentence siguen el §2: `1. 사과 = apple`, ejemplos `frase = traducción` y `Note: …`. El contexto va como `Note: Context: …`.
   - Grammar sigue el §3: `1. -아서/어서`, `Meaning:`, `Structure:`, `Explanation:` (aquí va el contexto) y `Examples:`.
   - Cada página empieza con un título de sección más grande, según el tipo: **Words**, **Sentences** o **Grammar**.
3. **`NotesPdfWriter`:** A4 y una nota por página. Usa la fuente coreana del sistema, sin empaquetar fuentes. El título va con letra más grande que el cuerpo (así lo lee el parser como sección).
4. **Ida y vuelta (androidTest, en el OPPO):** `render` → PDF → `PdfParser` → `extractPairs` / `referencePoints`. El resultado tiene que ser igual a la entrada en los 3 tipos, con 30 entradas inventadas (coreano común y gramática de nivel 1–2).
   - Prueba también un significado largo, 3 ejemplos y una línea larga partida.
   - **Si no da igual, para** (sección 6).
5. **`NotesBook`:**
   - `entries()` lee las páginas del documento Notes, sin tabla propia;
   - `add(entries)` (una o varias), `replace(index)` y `delete(index, withCard)` reescriben el PDF entero **una vez por llamada** y llaman a reemplazar y reprocesar **una vez**;
   - si llega otra llamada mientras procesa, espera a que termine. Nunca hay dos reprocesados de Notes a la vez;
   - al añadir, `createCards([notesId])`;
   - al borrar con la casilla marcada, se borran solo las tarjetas del mazo Notes de esa nota.
   - El documento se encuentra por un id en DataStore. Si no está (después de importar un respaldo), se busca por el nombre `Notes.pdf`.
6. **`DocumentRepository.replacePdf(id, file)` + reprocesar.** Cuida lo mismo que el reprocesado de hoy: los pares aceptados, `refreshCards` y los repasos. Prueba: una tarjeta repasada de Notes conserva su historial tras añadir otra nota.
7. **Mazo Notes:** se muestra como *Notes*. Library le añade la línea de borrar; un `Notes.pdf` subido a mano se renombra.
8. **Duplicados (reglas):**
   - `findExisting(kind, korean)`: Grammar compara con `norm(pattern)` en `grammar_points`; Word y Sentence, con `norm` sobre el vocabulario de tus documentos. Devuelve documento y página.
   - `examplesFromNotes(kind, korean)`: hasta 3 frases de `notes_fts` que usan la palabra (Lookup / forma base) o el patrón (EndingMatch), con origen.

### PR 3 · Pantallas (solo reglas)
- `design/notes.md` §1–5, sin los campos de Nano: Meaning y los demás son campos normales que escribes tú.
- **Partir el texto** (`splitNotes`): por líneas en blanco, con un máximo de 10, y cada trozo sin espacios a los lados. Si un trozo no tiene coreano, sale en su Card con *Write the Korean you found.*
- **El tipo, por reglas** (`classify`):
  1. empieza por `-`, `~`, `(으)` o `(이)`, o EndingMatch reconoce una terminación suelta → **Grammar**;
  2. una sola palabra coreana (con o sin `= inglés`) → **Word**;
  3. termina en `.`, `?` o `!`, o tiene 3 palabras coreanas o más con un final verbal → **Sentence**;
  4. si no, **indeciso**: queda marcado Word y en el PR 4 decide Nano.
- Capturas Roborazzi en claro y oscuro: lista vacía, lista, Write y Suggestion de los 3 tipos, duplicado de Grammar y de Word, y un lote de 4 con estados mezclados.
- 📱: añadir, editar y borrar una nota de cada tipo en la app QA. Verlas en el mazo Notes, en Grammar y en Games. Exportar el respaldo, importarlo de nuevo y comprobar que siguen.

### PR 4 · Nano
1. **`NotesAi`** por `NanoGate`. Prompt `notes-v1`:
   - entrada: el coreano, el tipo y tu significado (si lo escribiste);
   - salida JSON `{kind?, meaning?, context?, explanation?}`, solo lo que falte.
2. **Validador:**
   - sin Hangul en ningún campo;
   - `kind` ∈ {word, sentence, grammar};
   - topes: meaning ≤ 80 caracteres, context ≤ 200, explanation ≤ 500;
   - sin frases de duda («I think», «maybe», «probably»);
   - JSON válido.
   Un campo que no pasa no se enseña; los demás sí.
3. **UI:** AiMark, Keep / Edit / ✕ y Add bloqueado mientras quede un campo sin decidir (`notes.md` §4.2–4.3).
   - En un lote, Nano va **de una en una**, en orden. Si sales de la pantalla, se cancela lo que falte, sin errores.
4. **Medición** (`docs/poc/8-notes.md`), en el OPPO con 30 entradas inventadas (10 de cada tipo):
   - meaning útil ≥ 90 %;
   - 0 % de coreano;
   - p90 ≤ 5 s;
   - 0 BUSY.
   El dueño revisa 10 a mano.
5. Logs: solo cuentas y tiempos.

### PR 5 · Entrega
1. `versionName` 0.16.0. El manifiesto unido, igual que en 0.15.1. Skills de permisos e *intents*.
2. 📱 Ronda en la app QA con el respaldo, en claro y oscuro:
   - una nota de cada tipo con Nano: Keep en uno, Edit en otro;
   - un lote de 4 (uno duplicado de Grammar) y **Add 3 of 4**;
   - un duplicado;
   - editar y borrar;
   - el mazo Notes;
   - Grammar;
   - Games;
   - 3 canciones a la vez;
   - `dumpsys netstats` = 0 B.
   Desinstala al acabar.
3. Compila el release **en el Mac** (para que entren las escenas privadas del splash). Instálalo en la app del dueño solo con su OK, **después de que haga su respaldo**.

---

## 5 · Music Study: varias canciones a la vez

- *Pick a .txt File* y *Pick a PDF* usan `OpenMultipleDocuments`, con un máximo de 20. Si eliges más, sale *Pick up to 20 files.* y no se importa ninguno.
- **Con un solo archivo,** todo sigue igual: se abre el editor (*Check the Lyrics*).
- **Con varios,** cada uno se guarda directo en My Songs, sin pasar por el editor:
  - el título y el artista salen de la primera línea («Título - Artista»), que se quita de la letra;
  - si no hay cabecera (o es un PDF), el título es el nombre del archivo sin extensión;
  - se aplican las mismas reglas que hoy: 400 líneas, PDF sin texto, archivo vacío.
- **Al terminar,** vuelve a My Songs con un `ResultBanner`:
  - todo bien: *Added 3 songs.*;
  - con fallos: *Added 2 songs. 1 couldn't be read: name.txt*, con la lista si son varios. Los nombres de archivo no van a los logs.
- Mientras importa: `LoadingState` *Reading 2 of 5…*.

---

## 6 · Condiciones de parada

Para y pregunta si:
- el manifiesto gana un permiso, algo pide red o hace falta una dependencia;
- cambia una dorada o una tabla del respaldo (sha256), o hace falta una migración;
- **la ida y vuelta plantilla → PDF → parser no da igual** en algún tipo (no se cambia el parser para arreglarlo sin preguntar);
- reemplazar y reprocesar pierde una tarjeta, un repaso o un par aceptado;
- añadir un lote de 10 tarda más de 10 s en el OPPO (sin contar Nano);
- cambia una captura de una pantalla fuera de BETA, Notes o Music Study (salvo lo de la sección 2);
- Nano devuelve coreano y pasa el validador, o meaning útil < 90 %, o p90 > 5 s;
- aparece texto de las notas del dueño o una letra real en git, en una prueba o en un log;
- algo pide aceptar un diálogo del sistema o cambiar un ajuste del teléfono;
- un PR pasa de ~600 líneas de código de producto (se parte);
- una compilación pasa de 15 min.

---

## 7 · Prompt para Claude Code

```
Fase 14, Notes y varias canciones. Copia qa/inbox/fase14/FASE_14_PLAN.md a docs/ y qa/inbox/fase14/notes.md a design/ en el PR 0.
Lee el plan entero y, de cada PR, solo las secciones que cita de design/notes.md y de docs/NOTES_TEMPLATE.md.
Haz los PR en orden: 0, 1 … 5. Tras cada PR: verificación completa, informe con ✅/⚠️/❌ y PARA.
Reglas: un commit por tarea; cada tarea empieza por sus pruebas; sin permisos, dependencias ni migraciones; respaldo y doradas intactos;
un solo camino de procesado; Nano nunca escribe coreano; texto de mis notas nunca en git, logs ni pruebas;
app QA desinstalada tras cada prueba; mi app solo con mi OK. Si se cumple una condición de parada (sección 6), para y pregunta.
Empieza por el PR 0.
```
