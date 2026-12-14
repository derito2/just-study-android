# PoC 12 · Kiwi (análisis morfológico del coreano) — 0.21.0, PR C, parte 1

**Veredicto: ❌ no llega.** La precisión sobra (98 % en las doradas, ≥ reglas en todas las familias, 0 cierres), pero **Kiwi tarda 2,1–2,9 s en arrancar** en el OPPO (objetivo ≤ 1,5 s) y ocupa **~300 MB de RAM**. El umbral no se baja: la parte 2 queda parada hasta tu decisión.

## Qué se probó
- **Kiwi v0.26.0** (bab2min/Kiwi, release del 2026-12-13): `kiwi-android-v0.26.0.aar` (arm64-v8a y x86_64) y el modelo **base** (`kiwi_model_v0.26.0_base.tgz`, tipo CoNg). Bajados por `tools/kiwi/fetch_kiwi.sh` con SHA-256 fijos a `third_party/kiwi/` (fuera de git).
- Solo con `./gradlew -Pkiwi`: la app lleva el AAR y el modelo en `assets/kiwi_model/`, y `KiwiHolder` lo construye con `KiwiBuilder.StreamProvider` en un hilo de baja prioridad al arrancar. Sin `-Pkiwi` (lo normal y CI) la app es la de siempre: `KiwiHolder.warmUp` es un no-op.
- Medido en el OPPO (modo avión, puesto por el dueño), app QA con el respaldo del arnés, prueba instrumentada `KiwiPoc` (cada prueba en un proceso nuevo; el log solo lleva cuentas). Apps QA, benchmark y macrobenchmark desinstaladas al acabar; buffer `crash` vacío.

## Licencia
- **Apache-2.0, código y modelo** (README de v0.26.0: «학습된 모델 파일 또한 동일한 라이센스로 배포됩니다»). ⚠️ El prompt decía LGPL v3: eso es **0.23.2 y anteriores**; desde 0.24.0 es Apache-2.0.
- Hay un `NOTICE` (corpus del 국립국어원: 세종 y 모두의 말뭉치, no incluidos en Kiwi) que iría a `assets/licenses/` en la parte 2.

## Manifiesto y tamaño
- Manifiesto release unido **idéntico** con y sin Kiwi (`check_manifest.py` OK): ni `INTERNET` ni permisos nuevos. El AAR solo trae `minSdk 21`.
- R8: hace falta `-keep class kr.pe.bab2min.** { *; }` (`app/kiwi-rules.pro`; la librería nativa llena esas clases por JNI).

| | Tamaño |
|---|---|
| AAR (descarga) | 14,1 MB (`libKiwiJava.so` arm64: 18,2 MB) |
| Modelo base sin comprimir | 126,2 MB (`cong.mdl` 92,8 MB) |
| APK release-like (benchmark) | **40,1 → 156,8 MB (+116,7 MB)** |

## Tiempos y RAM (OPPO)

| Medida | Resultado | Objetivo |
|---|---|---|
| Arranque de Kiwi en segundo plano (assets comprimidos) | 2 801–2 896 ms | ≤ 1 500 ms ❌ |
| Igual, con el modelo **sin comprimir** en el APK | 2 390–2 431 ms | ❌ |
| Igual, leyendo el modelo **por ruta** desde almacenamiento privado (copia única: 141 ms) | 2 109–2 172 ms | ❌ |
| RAM de una instancia (PSS / heap nativo) | +304 MB / +324 MB | — ⚠️ |
| Análisis de una frase (903 análisis) | p50 0,13 · **p90 0,20** · p99 0,28 ms | p90 ≤ 20 ms ✅ |
| Arranque de la app (macrobenchmark, mediana) | 157,8 ms sin Kiwi → 148,4 ms con Kiwi | ≤ +5 % ✅ |

La carga no bloquea la app (hilo aparte), pero durante ~2,5 s el lector y Teacher seguirían con las reglas, y los ~300 MB pesan en un proceso que hoy ronda 650 MB de PSS con el respaldo cargado.

## Doradas (`golden/kiwi_irregulars.json`, `golden/kiwi_challenge.json`)
Frases **inventadas** con palabras comunes (`tools/golden/export_kiwi_golden.py`). Forma de diccionario: verbo/adjetivo + 다; un sustantivo con partícula o cópula es el sustantivo. **Reglas** = el `lookup` del lector de hoy, con *todas* las formas de diccionario de la dorada como si fueran tus notas (lo más favorable a las reglas). **Kiwi** no recibe ninguna lista.

| Familia | Casos | Kiwi | Reglas |
|---|---|---|---|
| ㅂ | 11 | 11 | 11 |
| ㄷ | 8 | 8 | 6 |
| ㅅ | 8 | 8 | 7 |
| ㅎ | 10 | 10 | 8 |
| 르 | 10 | 10 | 10 |
| 으 | 11 | 11 | 11 |
| ㄹ | 11 | 9 | 8 |
| Regulares (하다, 이다, 시, 겠, 았/었) | 12 | 12 | 10 |
| Conectores | 10 | 10 | 8 |
| Partículas | 10 | 10 | 10 |
| **Total** | **101** | **99 (98,0 %)** ✅ | **89 (88,1 %)** |

Kiwi ≥ reglas en **cada** familia ✅. Casos en que difieren:

| Palabra | Correcta | Kiwi | Reglas |
|---|---|---|---|
| 들으면 · 걸을까요 | 듣다 · 걷다 | ✅ | — |
| 나은 | 낫다 | ✅ | — |
| 빨간 · 하얀 | 빨갛다 · 하얗다 | ✅ | — |
| 삽니다 · 압니다 · 긴 | 살다 · 알다 · 길다 | ✅ | — |
| 사세요 («어디에 사세요?») | 살다 | ❌ 사다 | ✅ |
| 파는 («과일을 파는 사람») | 팔다 | ❌ 파다 | ✅ |
| 학생이에요 · 의사예요 | 학생 · 의사 | ✅ | — |
| 마시러 · 빌리러 | 마시다 · 빌리다 | ✅ | — |

**Reto (200 palabras de nivel 1–3 conjugadas en frases inventadas):** Kiwi **199/200 (99,5 %)**, reglas 188/200 (con la lista dada; sin tus notas, las reglas no encuentran ninguna, porque solo reconocen verbos de tu Library). El fallo de Kiwi: 계세요 → «계세» (sustantivo). Las reglas fallan en -(으)ㄹ (만날, 전화할게요, 나갈게요, 졸업할), 께서/께, el plural 들, 에는, y 가지세요 → 가다.

**Robustez:** 10 000 cadenas (vacías, espacios y NUL, emoji con ZWJ y banderas, latín + hangul, jamo sueltos y de composición, caracteres BMP al azar con surrogates sueltos, 5 000 caracteres): **0 cierres, 0 excepciones**, la más lenta 32 ms. Un modelo que no está lanza una `Exception` normal que `KiwiHolder` captura: la app seguiría con las reglas.

## Ajustes hechos tras la primera pasada (en el Mac, con el jar de Kiwi)
- Dorada: `왜 이래요?` era 이러다 (verbo), no 이렇다 → cambiada por `하늘이 정말 까매요.` → 까맣다. Error mío, no de Kiwi.
- Extractor (`KiwiLemma.java`): adverbio + 하 = un verbo (잘해요 → 잘하다, 못해요 → 못하다) y el sufijo 님 forma parte del sustantivo (선생님), pero no el plural 들. Reglas generales, no casos sueltos.

## Opciones para decidir (no probadas aquí)
1. **No integrar Kiwi** y seguir con las reglas (lo que hay hoy).
2. **Integrar con carga diferida** y aceptar ~2,1–2,9 s y ~300 MB: requiere subir el umbral, que es decisión tuya.
3. **Probar un modelo más pequeño**: v0.26.0 solo publica el modelo base (CoNg); un `knlm`/`sbg` de una release anterior cambiaría la versión y el «modelo base» del prompt.

## Archivos
`tools/kiwi/fetch_kiwi.sh` · `app/build.gradle.kts` (`-Pkiwi`) · `app/kiwi-rules.pro` · `app/src/kiwi|nokiwi/.../KiwiHolder.kt` · `app/src/androidTestKiwi/.../KiwiLemma.java`, `KiwiPoc.kt` · `tools/golden/export_kiwi_golden.py` · `golden/kiwi_*.json`.
