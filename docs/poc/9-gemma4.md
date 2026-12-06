# PoC 9 — ¿Mejora Gemma 4 lo que Nano hace mal? (fase 18, medición)

**Fecha:** 2026-12-06 · **Plan:** `docs/FASE_18_PLAN.md` · **Banco:** `tools/aibench` (`com.dero.aibench`, desinstalado al terminar) · **Teléfono:** OPPO Find X8 Pro por USB, sin cambiar ningún ajuste.

**Respuesta corta:** **ningún modelo cumple todos los límites para integrarlo** (§1 del plan). Gemma 4 **E4B** mejora claramente el juez (19/20 frente a 14/20 de Nano, 0 falsos «correcto») y los ejemplos (59–60/60 frente a 54/60), pero usa **3,4–4,8 GB de PSS** (límite 1,2 GB) y en GPU el juez tarda p90 3,0 s (plazo 2 s). **E2B** cabe en los plazos en GPU, pero no mejora el juez (13–15/20) y usa 1,9–2,8 GB. El conjunto de Teacher no distingue (todos ≈ 20/20, también Nano): ver *Límites de la medición*. La decisión es del dueño (§3).

Este documento no contiene texto de las notas del dueño: los 70 casos los inventó Code (`tools/aibench/src/main/java/com/dero/aibench/BenchSets.kt`). Las salidas están en `build/aibench/*.csv` del Mac (fuera de git).

## Montaje

- **Modelos:** `litert-community/gemma-4-E2B-it-litert-lm` → `gemma-4-E2B-it.litertlm` (2 588 147 712 bytes) y `litert-community/gemma-4-E4B-it-litert-lm` → `gemma-4-E4B-it.litertlm` (3 659 530 240 bytes). Apache 2.0, sin acceso restringido. Descargados por Code con el OK del dueño (2026-12-06) en `models/` (gitignored); al teléfono con `adb push` archivo a archivo y `run-as cp` a la carpeta privada del banco.
- **Motor:** LiteRT-LM 0.18.0 (`litertlm-android`), CPU y GPU, una conversación nueva por llamada, la instrucción de sistema de la app (`SYSTEM_PROMPT`) y su límite de salida por uso (Teacher 256, juez 32, ejemplos 220; el juez con temperatura 0 → greedy).
- **Nano (referencia):** el `MlKitNano` de la app (`:core:ai`) dentro del banco, como lo llama `NanoGate`: 2 s entre llamadas y un reintento si BUSY. El plan decía «Nano en la app QA»; así son los mismos 70 casos, en la misma app y la misma tanda.
- **Casos (D18-5):** Teacher 20 preguntas de nivel 1–2 con un fragmento de notas inventado (`teacherPrompt` + `validTeacher`); juez 20 pares, 10 correctos y 10 incorrectos (`judgePrompt` + `judgeApproves`); ejemplos 30 palabras comunes con el Explain de la app más la frase de ejemplos de `music-3`, literal de la PoC 7 (el prompt que dio 78 %).
- **Medido desde el Mac:** PSS máximo del proceso (`dumpsys meminfo`, cada 10 s), temperaturas (`dumpsys thermalservice`), `logcat` (cierres y lowmemorykiller). El sensor de CPU marca 42–58 °C en reposo: el corte de 45 °C se aplicó a la piel (SKIN).

## Resultados

| | Nano | E2B CPU | E2B GPU | E4B CPU | E4B GPU |
|---|---|---|---|---|---|
| **Teacher** válidas (≥ 80 %) | 20/20 | 20/20 | 19/20 | 19/20 | 19/20 |
| **Juez** bien juzgados (≥ 90 %) | 14/20 | 15/20 | 13/20 | **19/20** | **19/20** |
| … falsos «correcto» (0) | 0 | 0 | 0 | 0 | 0 |
| **Ejemplos** correctos (≥ 90 %), revisión de Code | 54/60 = 90 % | 55/60 = 92 % | 56/60 = 93 % | **60/60** | **59/60** |
| p90 Teacher (plazo 6 s) | 4,0 s | 4,4 s | 2,6 s | 9,9 s | 5,5 s |
| p90 juez (plazo 2 s) | 3,3 s ¹ | 2,4 s | 1,5 s | 5,5 s | 3,0 s |
| p90 ejemplos (plazo 6 s) | 4,9 s | 12,7 s | 3,4 s | 21,8 s | 6,3 s |
| Primer token (p50, Teacher) | — ² | 1,4 s | 0,38 s | 3,9 s | 0,97 s |
| Velocidad (trozos/s ≈ tokens/s) | — ² | 9–12 | 21 | 4–5 | 10–11 |
| Carga en frío | — | 3,4 s | 38 s ³ | 11 s | 39 s ³ |
| **PSS máximo (≤ 1,2 GB)** | 0,1 GB ⁴ | **1,9 GB** | **2,8 GB** | **3,4 GB** | **4,8 GB** |
| Piel máx. (corte 45 °C) | — | 37 °C | 39 °C | 41 °C | 44 °C |
| Cierres / LMK en 70 llamadas | 0 | 0 | 0 ⁵ | 0 | 0 ⁵ |

1. Incluye la espera de 2 s entre llamadas que impone el gate (en la app el plazo cuenta solo la respuesta).
2. ML Kit devuelve la respuesta entera: sin primer token ni velocidad.
3. Primera carga en GPU (compila para la GPU; la caché del banco acorta las siguientes, no medido).
4. Solo el proceso del banco: Nano corre en AICore, otro proceso.
5. `lowmemorykiller` escribió «device has enough memory … disable killing»: no mató nada.

**Juez:** con Nano y E2B los fallos son los mismos: dice NO a paráfrasis correctas («an apple», «I'm going to school», «fast», «thanks», «automobile»…). E4B solo falla una. Ninguno aprobó una respuesta incorrecta.

**Ejemplos (revisión de Code, 60 frases por tanda):** fallos típicos: la frase no usa la palabra (오다 → «저는 학교에 가요», 시간 → «지금 몇 시예요?», 일하다, 보다), partícula o verbo mal («이 펜은 쓰세요», «숙제를 일해야 해요»), calco del inglés («좋은 친구를 가지고 있어요»), pasiva doble («잘 쓰여졌어요»). E4B GPU: «이 펜은 써요» traducido como «This pen is usable». Las 30 palabras comunes son más fáciles que las líneas de canciones de la PoC 7 (Nano 90 % aquí frente al 78 % allí).

**Para el dueño (revisión a mano de 10, E4B GPU):** 오다: «언제 오세요?» · 작다: «작은 집을 원해요.» · 사랑: «사랑하는 가족과 함께 있어요.» · 시간: «저는 시간이 없어요.» · 날씨: «날씨가 추워요.» · 일하다: «오늘 많이 일했어요.» · 듣다: «친구 목소리를 들었어요.» · 쓰다: «이 펜은 써요. = This pen is usable.» · 행복하다: «친구는 행복한가요?» · 여행: «다음 주에 여행 가요.»

## Límites de la medición

- **Teacher no distingue:** con un solo fragmento corto y preguntas directas, todos (también Nano) dan respuestas válidas. El 25 % de Nano venía de preguntas reales con 4 fragmentos largos. `validTeacher` mide formato y citas, no si la respuesta es buena. Para decidir sobre Teacher haría falta un conjunto más duro (4 fragmentos, distractores, preguntas que no están en las notas).
- Una sola tanda por modelo y backend (70 llamadas seguidas cada una); no se repitió la carga en GPU con la caché.

## Decisión (del dueño, §3)

Según el plan, si ningún modelo cumple los criterios **y** los límites, se cierra el tema y Nano se queda. Lo que hay sobre la mesa:
- **E4B** cumple los criterios del juez y de los ejemplos, pero no los límites (PSS 3,4–4,8 GB; juez p90 3,0 s en GPU).
- **E2B GPU** cumple los plazos, pero no mejora el juez y usa 2,8 GB.
- Fuera del plan: repetir Teacher con un conjunto más duro.
