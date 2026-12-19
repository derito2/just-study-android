# PoC 14 — Búsqueda por significado con EmbeddingGemma 2 270M (0.21.0 PR E, D021-4, D021-5)

Medido en el OPPO el 2026-12-18 (modo avión, puesto por el dueño), app QA, prueba instrumentada `MeaningPocTest` (en git). **Corpus y consultas inventados** (`tools/meaning_poc`): 300 entradas en 15 temas al estilo de la plantilla v6, nunca tus notas. El archivo de resultados solo lleva el corpus inventado, cuentas y tiempos.

## El modelo
- `litert-community/embeddinggemma-2-text-270m-litert-lm`, archivo `embeddinggemma-2-text-270m.litertlm`, **164 626 432 bytes**, sha256 `2d079ee2…286fb` (en `tools/models/models.sha256`), Apache-2.0. EmbeddingGemma 300M no existe en `.litertlm`; el dueño decidió medir solo este.
- **LiteRT-LM 0.18.0** ya trae `EmbeddingEngine` (`computeEmbeddingBatch`, `EmbeddingOptions(normalize, outputSize)` Matryoshka): **sin subir versión**.
- **Fuera de git:** el dueño lo deja en `models/` (`tools/models/fetch.sh` dice qué bajar y lo comprueba). Gradle lo mete en los assets del APK sin comprimir solo si existe y su sha256 y tamaño cuadran; sin él la app compila igual y la búsqueda por significado queda apagada (el CI compila sin modelo).
- **En el teléfono:** la primera vez se copia del APK a `noBackupFilesDir` (106 ms), una copia por versión instalada. Se carga perezoso en CPU con el primer vector; si falla, devuelve null y la búsqueda sigue solo con texto.
- Textos del modelo: consulta `task: search result | query: …`; entrada `title: {tema} | text: …`.

## Primera ronda: 130 consultas (umbral fijado con la mitad par, medido con la impar)
recall@5 = al menos una respuesta esperada entre las 5 primeras. Híbrida = FTS de hoy (`NotesSearch`) + vectores por encima del umbral, fusionados con RRF (k = 60).

**768 dimensiones, umbral 0,61** (mitad de medida; entre paréntesis, las 130):

| Tipo | Casos | FTS | Vectores | Híbrida | Objetivo |
|---|---|---|---|---|---|
| Inglés por sentido | 25 (50) | 12 (25) | 25 (50) | **25 (50)** | |
| Coreano | 15 (30) | 6 (13) | 15 (30) | **15 (30)** | |
| **Por sentido (80)** | 40 (80) | 45 % | 100 % | **100 %** | ≥ 80 % ✅ |
| Palabras que no están | 15 (30) | 0 (0) | 12 (24) | **80 %** (24/30) | ≥ 70 % ✅ |
| Nada relacionado: ninguno por encima | 10 (20) | — | **7 (16)** | 6 vacías (15) | ≥ 90 % ❌ 70 % |

**256 dimensiones, umbral 0,64:** por sentido 100 %; palabras que no están **67 %** (10/15; 21/30) ❌; nada relacionado 7/10. Por eso, **768**.

**Por qué no llega en «nada»:** las similitudes están apretadas. Lo no relacionado saca un máximo de 0,53–0,63 («programming language» 0,63 → 피아노, 영화…); las palabras que no están, 0,59–0,69. Se solapan: ningún umbral fijo cumple las dos cosas con las mismas consultas.

## Segunda ronda: decisión del dueño (40 consultas nuevas, en git antes de ejecutarlas, `6009307`)
- **All vocabulary · «Similar meaning»:** los 5 más cercanos, sin umbral. En las 20 nuevas por sentido o con palabras que no están: **20/20** (solo FTS: 6/20) ✅.
- **Teacher:** pasajes por vector solo por encima de un umbral alto. Listón: ≥ 90 % de «nada» sin resultado y ≥ 60 % de recall@5 (híbrida).

| Regla (768 dim) | «Nada» sin resultado (20 nuevas) | Recall@5 híbrida (20 nuevas) | Solo vectores | En las 130 viejas | Teacher |
|---|---|---|---|---|---|
| **Umbral fijo 0,64** | **95 %** (19/20) | **70 %** (14/20) | 14/20 | nada 100 %, recall 77 % | **cumple ✅** |
| Distancia: primero − media del resto ≥ 0,070 (fijada con las 130 viejas) | 65 % | 85 % | 17/20 | nada 90 %, recall 87 % | no cumple ❌ |

La única nueva de «nada» que pasa 0,64 es «foreign exchange rate» → 가격 (0,64). Las que se pierden con 0,64 son de fruta, animal, oficio o instrumento sin pariente cercano (zucchini, mango, giraffe, surgeon, drums): ahí Teacher responde como hoy.

## Tiempos, RAM y tamaño
| Medida | Valor | Objetivo |
|---|---|---|
| Carga del modelo | 0,6–0,7 s (perezosa, no en el arranque) | |
| Indexar 300 entradas | **19 s** (768 y 256) | ≤ 60 s ✅ |
| Consulta p50 / p90 / máx. (FTS + vector + cercanos + RRF) | 70 / **75** / 84 ms | p90 ≤ 150 ms ✅ |
| RAM del modelo (PSS) | **+233 MB** (proceso 94 → 327 MB; 359 con el índice) | ≤ 300 MB ✅ |
| Arranque en frío (macrobenchmark `startupWithProfile`, main `5e665ce` / rama, alternados, respaldo importado: 966 filas) | 162,1 / 164,1 → 162,3 / 164,4 ms (+0,2 %); 0 cargas del modelo al arrancar | sin empeorar ✅ |
| Modelo roto | null, sin cierre; FTS sigue | 0 cierres ✅ |
| APK release | 192,6 → **381,1 MB** (+164,6 modelo, +22,2 `liblitertlm_jni.so` arm64, ambos sin comprimir) | |
| Manifiesto unido | sin `INTERNET` ni permisos; la AAR no añade nada (ni entradas de GPU: va en CPU) | ✅ |

## 10 filas para revisar (768 dim, híbrida)
| # | Tipo | Consulta | Top 5 híbrida | ¿Esperada? |
|---|---|---|---|---|
| 1 | Inglés | flying somewhere | 비행기, 계산하다, 여행, 공항 | ✅ (FTS: nada) |
| 2 | Inglés | something to eat for breakfast | 빵, 밥, 아침, 죽, 떡 | ✅ |
| 3 | Coreano | 음식 | 밥, 고기, 생선, 죽, 빵 | ✅ (FTS: nada) |
| 4 | Coreano | 동물 | 곰, 소, 고양이, 돼지, 강 | ✅ (FTS: nada) |
| 5 | No está | truck | 자동차, 운전하다, 신호등, 버스, 택시 | ✅ |
| 6 | No está | nephew | 삼촌, 이모, 형, 사촌, 누나 | ✅ |
| 7 | No está | elephant | 산 | ❌ (esperaba 호랑이, 곰…) |
| 8 | No está | bakery | (vacío) | ❌ (esperaba 빵) |
| 9 | Nada | programming language | 피아노, 영화, 요리, 대학교, 달력 (0,63 > 0,61) | ❌ |
| 10 | Nada (nueva) | foreign exchange rate | 가격 (0,64) | ❌ con 0,64 |

## Recomendación
**EmbeddingGemma 2 270M, 768 dimensiones, en CPU.** All vocabulary: los 5 más cercanos sin umbral. Teacher: vectores solo con similitud ≥ 0,64; por debajo, Teacher como hoy (texto → diccionario → GNano). La regla de distancia se descarta. Coste: +186 MB de APK y +233 MB de RAM mientras el modelo está cargado.
