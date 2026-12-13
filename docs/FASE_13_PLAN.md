# Fase 13 — Paquete de contenido generado una vez por Claude Code (versión 1.0.0)

> **Para Claude Code:** PR pequeños, en el orden de la sección 3. Un commit por tarea; cada tarea empieza por sus pruebas. **No se mergea ningún PR sin la confirmación del dueño.** Tras cada PR: informe con ✅/⚠️/❌ y **para**.
>
> **Idea:** el dueño sube **todo** su contenido y deja la app como la va a usar (1.0.0). Después, **Claude Code, con la cuenta Pro del dueño, redacta una sola vez** las interpretaciones, traducciones, ejemplos y explicaciones. Las comprueba y las entrega en un **paquete** (`.jspack`) que la app importa por SAF y usa **sin red, para siempre**.
> **No hay API, ni clave, ni coste aparte**, y la app **sigue sin `INTERNET`**. Gemini Nano sigue igual para todo lo que el paquete no cubra.
>
> 📱 **Teléfono:** en los PR que lo dicen, con la app QA y el respaldo del dueño; la app QA se desinstala al acabar cada prueba.

**Cuándo:** solo cuando el dueño diga que su contenido está completo (sus PDF en Library y sus canciones en Music Study).

---

## 0 · Decisiones

| ID | Decisión |
|---|---|
| D13-1 | La app **no gana `INTERNET` ni ningún permiso**. |
| D13-2 | **Quien genera es Claude Code** en sesiones normales con la cuenta del dueño. No se usa ninguna API ni ninguna clave, ni se automatiza Claude fuera de Claude Code. |
| D13-3 | **Nada sale del teléfono solo.** El dueño exporta lo que quiere (*Export for Enrichment*, por SAF) y trae el archivo al Mac. Code solo lee ese archivo, con su ruta exacta y sin Descargas. |
| D13-4 | **Lo del paquete no es del dueño:** lleva *AI (Claude) · not from your notes*, nunca se mezcla con sus notas, nunca es fuente de Teacher ni se convierte en tarjeta sin confirmar (D12-7). |
| D13-5 | **Se valida dos veces:** Code lo comprueba con reglas al generarlo, y la app lo vuelve a validar al importarlo. Las reglas son las de siempre: inglés; en interpretaciones, coreano solo de la entrada; ejemplos coreanos solo en hangul, cortos, que usen la palabra (`hasForm` + formas) y que no copien versos. Además, Code comprueba una muestra contra krdict y 표준국어대사전. |
| D13-6 | Tablas **solo del teléfono**, fuera del respaldo. El `.jspack` es la copia: se puede volver a importar. |
| D13-7 | **Prioridad:** si para una misma selección hay contenido del paquete, se muestra ese. Si no lo hay (otra combinación de líneas, una canción nueva, una palabra nueva), se usa **Nano como hoy**. |
| D13-8 | **Uso de la cuenta Pro:** Code trabaja por tandas, guarda el progreso en disco y sigue donde lo dejó cuando se reinicia el límite de uso. Si el límite corta una tanda, la retoma; nunca deja un paquete a medias como si estuviera terminado. |
| D13-9 | **Paquetes incrementales:** si más adelante el dueño añade contenido, una nueva exportación solo incluye lo que no tenga paquete, y Code genera un paquete pequeño que se suma al anterior. |
| D13-10 | **Grammar sin Nano (dueño, 2026-12-13):** *AI Explain* y *Practice sentence* salen **solo del paquete** (*AI (Claude) · not from your notes*), porque Nano no dio coreano fiable (PoC 10 y 11, 0.20.2). En Grammar, D13-7 no aplica: un punto sin paquete (uno nuevo, añadido después de importar) **no usa Nano**; al tocar el botón sale *AI (Claude) hasn't written this point yet. Export it for Enrichment to add it.* y nada más. Practice va rotando sus 3 frases con cada toque. |

---

## 1 · Qué cubre el paquete

| Dónde | Contenido | Unidad |
|---|---|---|
| **Music Study** | *Meaning, Tone, How Korean and English Combine* (si mezcla), *Certainty*, *Other readings* (ahora sí, solo si hay ambigüedad real), *Literal / Natural* y *Explain* (con ejemplos coreanos nuevos que pasan las reglas) | cada **línea**, cada **estrofa** y la **canción entera** |
| **Flashcards / Words** | 2 ejemplos (coreano + inglés) para cada palabra **sin ejemplos** en tus notas, y 1 más para las que tienen solo uno | palabra (`norm(coreano)`) |
| **Grammar** | **AI Explain:** `When:` (cuándo se usa) · `How:` (cómo se pega, desde *Structure*) · `Watch out:` (un error común, solo si es real y está comprobado en las fuentes). **Practice sentence:** 3 frases por punto, cada una con coreano, inglés natural y *How it's built* (la forma del patrón, verbos con su forma de diccionario, partículas con su función y un error común con esa frase). Ver D13-10. | punto (`norm(patrón)`) |

- En **Music Study**, si la selección coincide con una línea, una estrofa o la canción entera, se usa el paquete. Para cualquier otra selección, Nano.
- Como el paquete lo genera Claude con fuentes, en lo que viene del paquete la etiqueta *may be wrong* de Translation se cambia por *AI (Claude)*. Si la muestra contra fuentes no llega al 90 %, la etiqueta se queda.

---

## 2 · Formatos

- **Exportación** (`.jsexport`, JSON + sha256):
  - versión del formato;
  - las canciones elegidas (líneas y estrofas);
  - las palabras con su número de ejemplos (coreano, significado y tu nota si la hay);
  - los puntos de gramática (patrón, significado, estructura, explicación y notas; los ejemplos no), para que *Watch out* y *How:* se apoyen en lo que ya tienes.

  Nada más. El dueño elige en la app qué entra y ve un resumen con cifras antes de guardar.
- **Paquete** (`.jspack`, JSON + sha256):
  - versión, `generator: "claude-code"`, versión de las instrucciones, fecha y el sha256 de la exportación de la que sale;
  - elementos con clave estable: línea (`song_id` + posición + sha de la línea), estrofa, canción, palabra o punto.
- **Al importar:**
  - se descartan los elementos cuya clave ya no existe (canción borrada o línea editada);
  - informe con cifras: *{n} imported · {m} skipped*.

---

## 3 · PR, en orden

| # | Rama | Contenido | 📱 | Migración |
|---|---|---|---|---|
| 0 | `docs/fase-13` | Este plan y D13-1…9 en DECISIONS | NO | — |
| 1 | `fase-13/exportar` | *Export for Enrichment* en Settings: elegir qué entra, resumen y guardar por SAF | SÍ | — |
| 2 | `fase-13/importar` | *Import Enrichment Pack* en Settings: validar, tablas e informe. Con un paquete de prueba **inventado** | SÍ | v8 → v9 |
| 3 | `fase-13/uso` | Music Study y Flashcards usan el paquete (D13-7) y Nano sigue para lo demás; Grammar usa **solo** el paquete (D13-10) | SÍ | — |
| 4 | `fase-13/herramientas` | `tools/enrich/`: lee el `.jsexport`, prepara las tandas, valida lo que Code escribe con las reglas de la app (las mismas funciones de `:core:korean`, desde una prueba JVM o un pequeño ejecutable) y monta el `.jspack`. Sin red | NO | — |
| 5 | (sin PR) **Generación** | Con la exportación real del dueño: Code redacta tanda a tanda, valida, comprueba la muestra con fuentes y deja el `.jspack` en `qa/private/enrich/` (fuera de git). Informe con cifras | NO | — |
| 6 | `fase-13/entrega` | 1.0.0: el dueño importa el paquete en la app QA para la ronda, y luego en su app con su OK | SÍ | — |

---

## 4 · Cómo genera Code (paso 5)

1. **Tandas pequeñas,** de 1 canción o unas 40 palabras o unos 20 puntos. Lo generado se guarda en disco tras cada tanda, con su avance (`qa/private/enrich/progress.json`).
2. **Por cada elemento**, sigue las mismas reglas que los prompts v3 de la PoC 7:
   - inglés;
   - nunca continuar ni completar la letra;
   - distinguir lo literal de lo natural;
   - decir qué es seguro y qué es interpretación;
   - no inventar contexto ni la intención del artista.
3. **Validación con reglas,** tanda a tanda. Lo que no pasa se rehace una vez; si vuelve a fallar, se queda fuera del paquete (y Nano lo cubrirá).
4. **Muestra con fuentes:**
   - 40 líneas o estrofas contra traducciones publicadas;
   - 60 ejemplos coreanos contra krdict y 표준국어대사전.
   
   Criterios: interpretación útil ≥ 95 %, traducción útil ≥ 90 % y ejemplos correctos ≥ 95 %. Si no se llega, se corrige y se vuelve a medir. **Ni la letra ni las traducciones ajenas se copian** en ningún archivo.
5. **Informe:** cifras por sección, lo descartado y por qué, y el resultado de la muestra. Sin letras ni texto de las notas.

---

## 5 · Condiciones de parada

Para y pregunta si:
- algo añadiría `INTERNET` o un permiso a la app;
- cambia una dorada o una tabla del respaldo;
- la muestra con fuentes no llega a los criterios tras una corrección;
- aparece letra o texto de las notas en un archivo de git, en un log o en un informe;
- el límite de uso obliga a dejar una tanda a medias más de una vez seguida (avisa y espera).

---

## 6 · Prompt para Claude Code

```
Fase 13 (cuando te lo diga, con mi contenido ya completo). Lee docs/FASE_13_PLAN.md entero. Haz los PR 0–4 en orden; tras cada uno, verificación completa, informe y PARA.
El paso 5 (generación) lo haces tú en tandas con mi exportación real, guardando el progreso en disco; sin API ni claves.
Reglas: la app sin INTERNET ni permisos nuevos; letras, notas y traducciones ajenas nunca en git, logs ni informes; app QA desinstalada tras cada prueba; mi app solo con mi OK y después de mi respaldo.
Si se cumple una condición de parada (sección 5), para y pregunta.
```
