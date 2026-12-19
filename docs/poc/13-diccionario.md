# PoC 13 — Diccionario 한국어기초사전 sin internet (0.21.0 PR D, D021-16)

Medido en el OPPO el 2026-12-18 (modo avión, puesto por el dueño), app QA con su respaldo y prueba instrumentada local `QaDictionary` (nunca en git): el archivo de resultados solo lleva palabras de prueba inventadas por mí, cuentas, estados y tiempos; de tus notas, solo si una palabra está o no (sí/no) y los estados de Teacher. App QA desinstalada al acabar; buffer `crash` sin cierres de la app.

## La base
- **Fuente:** el volcado oficial («사전 내려받기» de krdict, XML LMF, 11 archivos, 369 MB, del 2026-12-19), bajado por el dueño a `qa/inbox/v021/` (fuera de git).
- **Licencia:** **CC BY-SA 2.0 KR** (página de derechos de krdict en coreano: «크리에이티브 커먼즈 저작자표시-동일조건변경허락 2.0 대한민국 라이선스»). El volcado no dice la versión; la página sí. Los sonidos y las imágenes tienen sus propias condiciones: **no entran**. La base convertida también va con CC BY-SA 2.0 KR (`assets/licenses/krdict-CC-BY-SA-2.0-KR.txt`, en Settings → Licenses).
- **Script:** `tools/dictionary/build_dictionary.py` (8 s en el Mac). Entradas leídas **56 555**; con inglés **54 870 (97,0 %)**: 초급 2 546, 중급 9 067, 고급 37 023, sin nivel 6 234. Hasta 5 acepciones por entrada (traducción y definición en inglés), el hanja y un ejemplo.
- Los 관용구 y 속담 repiten el `id` de su palabra en el volcado: cada fila tiene su propio id y `krdict_id` aparte.
- **Tamaño:** `dictionary.db` **20,3 MB**; en el APK comprimido **8,2 MB** (release 184 → 192 MB). FTS4 sobre el lema y sobre el inglés.
- **Apertura:** la primera vez se copia del APK a `noBackupFilesDir` (SQLite no lee dentro del APK) y se abre en solo lectura; una copia por versión instalada. Nunca en el respaldo.

## Aciertos (200 palabras que no están en tu Library + 50 en inglés)
Lista mía de palabras comunes, revisada por mí con su forma de diccionario y comprobada contra el nivel de la base. La app marca cuáles están en tus notas: **96 de mis 100 primeras 초급 estaban**, así que añadí más de la base hasta tener 50 por grupo que **no** estén (594 palabras medidas en total).

| Grupo (no en tus notas) | Casos | App (reglas + Kiwi) | Solo reglas | Objetivo |
|---|---|---|---|---|
| 초급, forma base | 50 | 50 | 50 | |
| 초급, conjugada o con partícula | 50 | 50 | 50 | |
| **초급** | **100** | **100 %** | 100 % | ≥ 95 % ✅ |
| 중급, forma base | 50 | 50 | 50 | |
| 중급, conjugada o con partícula | 50 | 50 | 50 | |
| **중급** | **100** | **100 %** | 100 % | ≥ 85 % ✅ |

- Con las 594 (también las que están en tus notas): **594/594** con Kiwi, 592/594 solo reglas (냈어요 → 내다 lo encuentra Kiwi).
- **Primera medida (corregida):** con Kiwi primero, 중급 conjugadas daban 54/60: Kiwi parte los compuestos (늦어졌어요 → 늦다, 바로잡았어요 → 바로). Ahora van **las reglas primero**, como D021-15: el verbo de Kiwi solo gana si las reglas también lo encontraron; candidatos de una sílaba cuya vocal cambia (써요 → 쓰다); una palabra de 2+ sílabas antes de una partícula va antes que los verbos (잡지를 → 잡지, no 잡다).
- **Inglés → coreano (50):** con el primer orden, primera 41/50 y entre las 3 47/50. **Con el orden general de D021-16** (nivel, honoríficos después, primer significado, desempates generales), **primera 46/50 y entre las 3 48/50** (objetivo ≥ 45 y ≥ 48 ✅), medido con `EnglishRankTest` sobre la base real, con las mismas 50. birthday → 생일 primero (생신 detrás). Fallos en la primera: bag (백), sick, make, habit (버릇). Fuera de las 3: sick (아프다 no trae «sick» en inglés) y make (짓다 «make» ×2).

### 10 filas para que las revises
| Grupo | Tocas / preguntas | Sale |
|---|---|---|
| 초급 base | 바이올린 | 바이올린 · violin (초급) |
| 초급 base | 망고 | 망고 · mango (초급) |
| 초급 conjugada | 대화했어요 | 대화하다 · talk (초급) |
| 초급 conjugada | 가져요 | 가지다 · have; hold (초급) |
| 초급 conjugada | 적당해요 | 적당하다 · adequate (초급) |
| 중급 base | 동사무소 | 동사무소 · dong office (중급) |
| 중급 conjugada | 병들었어요 | 병들다 · fall ill; become sick (중급) |
| 중급 con partícula | 선인장이 | 선인장 · cactus (중급) |
| inglés | letter | 편지 · letter (초급) |
| inglés ❌ | make | 짓다 · make (초급); 만들다 no sale entre las 3 |

## Rendimiento (OPPO)
| | Medido | Objetivo |
|---|---|---|
| Apertura, primera vez (copia de 20 MB + abrir) | 124–182 ms (4 corridas) | ≤ 300 ms ✅ |
| Apertura, ya copiada | 29–43 ms | ≤ 300 ms ✅ |
| Búsqueda coreano (con Kiwi cargado) | p50 2,7 ms, **p90 10,0 ms**, máx 19,5 | p90 ≤ 50 ms ✅ |
| Búsqueda inglés | p50 4,2 ms, **p90 12,6 ms**, máx 70 ms (una) | p90 ≤ 50 ms ✅ |

Perezosa y fuera del hilo principal (`Dispatchers.IO`, un `Mutex` para la apertura).

## Regresión
- **Teacher, tus notas primero:** 5 palabras de tus notas × las 3 plantillas (*What does … mean?*, *How do I say …?*, *Example with …*): **15/15 de tus notas** (`entry.v1`), ninguna del diccionario. ⚠️ La primera corrida salió 15/15 del diccionario: la importación del respaldo en la app QA deja vacío el índice de Teacher (`notes_fts`, 0 filas) y sin diccionario esas mismas preguntas ya daban *not found*. El arnés ahora indexa los documentos del respaldo (966 filas) como hace la app al procesarlos.
- **Lector (UI de la app QA, por etiquetas):** 11 palabras tocadas en un documento: 6 de tus notas (con *Add to deck*), 5 con **Dictionary · not from your notes**, ninguna *Not in your notes.*; sin cierres.
- **Doradas:** pasan (`./gradlew test`, incluidas las de Kiwi y `korean.json`).
- **Macrobenchmark contra la PR C** (`7f09bff`), las dos apps benchmark firmadas igual, con el respaldo, alternadas en el mismo teléfono:

| | PR C | PR D | Cambio |
|---|---|---|---|
| Arranque en frío, mediana (ms) | 161,0 · 176,0 · 176,6 | 171,2 · 169,9 · 169,7 · 170,5 · 172,0 | sin empeorar ✅ |
| Flashcards, CPU por fotograma P90 (ms) | 7,0 · 7,3 · 7,6 | 7,4 · 7,8 · 8,2 | +6 % ✅ |
| Reader, P90 (ms) | 7,5 · 7,0 · 6,3 | 7,5 · 6,4 · 7,3 | +2 % ✅ |
| Teacher, P50 / P90 (ms) | 1,2 / 1,7 | 4,9 / 7,0 | ⚠️ no comparable |

  ⚠️ **Teacher:** la app benchmark importa el respaldo con el índice de Teacher vacío, así que las preguntas del flujo son *no_context*. Con la PR C el flujo solo envía 2 de sus 9 preguntas (log `teacher_answer`: 2) y mide una pantalla casi quieta; con la PR D se envían las 9 y el diccionario contesta las 9 (`teacher_dictionary found=3` × 9), con Beom en cada respuesta. No es el mismo trabajo; 7 ms por fotograma sigue muy por debajo de 16,7 ms. La cifra de Teacher de la PR C (1,2/1,6 ms) medía ese mismo flujo atascado.
