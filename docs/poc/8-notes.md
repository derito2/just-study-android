# PoC 8 — Notes con Gemini Nano (medición del prompt notes-v1)

**Fecha:** 2026-12-02 · **Plan:** `docs/FASE_14_PLAN.md` §4 PR 4, tarea 4 · **Prueba:** `app/src/androidTest/.../ai/NotesAiMeasureTest.kt` (en la app QA del OPPO, por `NanoGate`).

**Respuesta corta:** cumple, justo. Meaning útil **27/30 = 90 %** (umbral ≥ 90 %), **0 %** de coreano, **p90 3,6 s** (≤ 5 s), **0 BUSY**. Una respuesta no pasó el validador (no se enseña nada; los campos quedan para ti). Falta la revisión del dueño de 10 filas (columna ☐).

## Montaje

- **Entradas:** 30 inventadas (D14-8), coreano común de nivel 1–2: 10 palabras, 10 frases y 10 patrones de gramática; el tipo lo dan las reglas y **sin** significado tuyo, así Nano propone Meaning, Context y (en gramática) Explanation.
- **Prompt:** `notes-v1` (`core/data/.../ai/NotesAi.kt`): pide un objeto JSON solo con las claves que faltan; inglés; «si no estás seguro, deja la clave fuera».
- **Validador** (por campo): JSON válido, sin hangul (ni kana/han), Meaning ≤ 80, Context ≤ 200, Explanation ≤ 500 caracteres, sin «I think / maybe / probably…», `kind` ∈ word/sentence/grammar. Un campo que falla no se enseña; los demás sí.
- **Tiempo:** el de la respuesta del modelo (2,1 s de pausa entre entradas para no medir la espera de 2 s de la puerta). OPPO Find X8 Pro, Gemini Nano por AICore.

## Cifras

| | Resultado | Umbral |
|---|---|---|
| Meaning útil | 27/30 (90 %) | ≥ 90 % |
| Coreano en las salidas | 0/30 | 0 % |
| p50 / p90 / máx. | 1,8 / 3,6 / 4,0 s | p90 ≤ 5 s |
| Resultados de la puerta | ok 29, rejected 1 | 0 BUSY |

Por tipo: palabras 10/10 y frases 10/10 útiles (1,3–3,5 s); gramática 7/10 (3,1–4,0 s, son las más lentas).

## Las 30 (Meaning propuesto)

Juicio de Code; el dueño revisa a mano las 10 marcadas con ☐ (todas las dudosas de gramática y dos más).

| Tipo | Coreano | ms | Puerta | Meaning de Nano | ¿Útil? | Revisa |
|---|---|---|---|---|---|---|
| Word | 사과 | 3491 | ok | Apple | yes |  |
| Word | 학교 | 1534 | ok | School | yes |  |
| Word | 우유 | 1552 | ok | Milk | yes |  |
| Word | 친구 | 1435 | ok | friend | yes |  |
| Word | 시장 | 1861 | ok | Market or marketplace | yes | ☐ |
| Word | 버스 | 1312 | ok | Bus | yes |  |
| Word | 의자 | 1746 | ok | Chair | yes |  |
| Word | 날씨 | 1506 | ok | Weather | yes |  |
| Word | 가방 | 1429 | ok | bag or backpack | yes |  |
| Word | 기린 | 1507 | ok | Giraffe | yes |  |
| Sentence | 비가 와요. | 1548 | ok | It is raining. | yes |  |
| Sentence | 배가 고파요. | 1497 | ok | I am hungry. | yes |  |
| Sentence | 어디에 가요? | 1582 | ok | Where are you going? | yes |  |
| Sentence | 같이 먹을까요? | 1582 | ok | Shall we eat together? | yes |  |
| Sentence | 내일 시간 있어요? | 1816 | ok | Are you free tomorrow? | yes | ☐ |
| Sentence | 이거 얼마예요? | 1821 | ok | How much is this? | yes |  |
| Sentence | 천천히 말해 주세요. | 2110 | ok | Please speak slowly. | yes |  |
| Sentence | 오늘 정말 추워요! | 1581 | ok | It is really cold today! | yes |  |
| Sentence | 저는 학생이에요. | 1654 | ok | I am a student. | yes |  |
| Sentence | 주말에 영화를 봤어요. | 1657 | ok | I watched a movie on the weekend. | yes |  |
| Grammar | -아서/어서 | 3668 | ok | Because, so, and therefore | yes | ☐ |
| Grammar | -고 | 3365 | ok | And, and then, or because. | no: «or because» is wrong | ☐ |
| Grammar | -지만 | 3360 | ok | but, although, yet | yes | ☐ |
| Grammar | -(으)니까 | 3056 | rejected | — | no: rejected, nothing shown | ☐ |
| Grammar | -(으)면 | 3661 | ok | If/When (condition) | yes | ☐ |
| Grammar | -고 싶다 | 3109 | ok | to want to do something | yes |  |
| Grammar | -(으)ㄹ 수 있다 | 3570 | ok | Can do something; is possible to do something. | yes | ☐ |
| Grammar | -아야/어야 하다 | 3467 | ok | Must/have to do something. | yes | ☐ |
| Grammar | -는 것 | 3953 | ok | The act of doing something or a state of being. | yes |  |
| Grammar | -(으)러 가다 | 3542 | ok | To go to do something or to go somewhere. | yes (borderline: «or to go somewhere») | ☐ |

## Observaciones

- **Context** a veces es una frase de ejemplo en inglés («I take the bus to work every morning.») en vez de cuándo se usa. Pasa el validador (no hay coreano) y se ve con AiMark; tú decides Keep, Edit o ✕.
- En **gramática**, Explanation faltó en 2 (-고, -고 싶다): el validador quitó ese campo (largo o duda); el resto de la respuesta sí se enseña.
- Lo que no pasa el validador no se enseña y la tarjeta dice *AI help isn't available right now. Fill in the meaning yourself.*
- Logs: solo uso, versión, ms y resultado (`NanoGate`); nunca el prompt ni la respuesta. Las salidas de esta medición son de entradas inventadas.


## Segunda vuelta: notes-v2 para Grammar (2026-12-02)

**Cambio:** solo Grammar pide «one main meaning in English, a short phrase: no alternatives with "or", no lists» (`NOTES_GRAMMAR_VERSION = notes-v2`). El validador, solo en Grammar, rechaza un Meaning con la palabra suelta *or* (no se enseña; los demás campos sí). Word y Sentence siguen con notes-v1.

**Por qué se rechazó `-(으)니까` en la primera vuelta:** regla **json** (la respuesta no era un objeto JSON válido), 3 de 3 intentos con v1. Con v2 sale bien («Because»). Desde esta vuelta, la prueba guarda por qué se quita cada campo, solo con el nombre de la regla (`NotesAi.lastRejected`: `json`, `meaning:or`, `context:doubt`…), nunca el texto.

**Entradas:** los 10 puntos de gramática de antes + **20 nuevos** inventados (nivel 1–2, ninguno repetido) con v2; las 10 palabras y 10 frases de antes con v1.

| | Resultado | Objetivo |
|---|---|---|
| Word + Sentence útiles | **20/20** | 20/20 |
| Grammar útiles | 23/30 | — |
| Grammar mal mostrados (incorrectos que sí se enseñan) | **1/30** | ≤ 1 |
| Grammar vacíos (Meaning quitado por el validador; el campo queda para ti) | 6/30 (5 `or`, 1 `doubt`) | — |
| Coreano enseñado | 0/50 | 0 |
| p50 / p90 / máx. (50 llamadas) | 3,0 / **3,6** / 4,0 s | p90 ≤ 5 s |
| BUSY | **0** (ok 50) | 0 |

Cumple, justo: el único mal mostrado es `-았/었어요`, y hay dos útiles en el límite (`-(으)ㄹ게요`, `-거든요`). Otros campos quitados por las reglas: Explanation con hangul en 4 (-고, -고 싶다, -아야/어야 하다, -아/어 보다) y Context con duda en 2.

### Grammar (v2), Meaning propuesto

| Patrón | ms | Reglas que quitaron campos | Meaning de Nano | Juicio de Code |
|---|---|---|---|---|
| -아서/어서 | 3544 | — | Because, so, and therefore | útil |
| -고 | 3069 | explanation:hangul | And then | útil |
| -지만 | 2867 | — | but | útil |
| -(으)니까 | 3169 | — | Because | útil |
| -(으)면 | 3376 | — | If/When | útil |
| -고 싶다 | 3312 | explanation:hangul | to want to do something | útil |
| -(으)ㄹ 수 있다 | 4003 | — | Can do something | útil |
| -아야/어야 하다 | 3472 | explanation:hangul | Must do something | útil |
| -는 것 | 3275 | — | The act of doing something | útil |
| -(으)러 가다 | 3396 | — | To go for the purpose of doing something | útil |
| -았/었어요 | 3678 | — | Past tense of 'to be' for past actions | mal mostrado: no es solo «to be»; es el pasado cortés de cualquier verbo |
| -(으)ㄹ 거예요 | 3361 | meaning:or | — | vacío |
| -(으)세요 | 3084 | — | Please do something | útil |
| -(으)ㅂ시다 | 3473 | — | Let's do something | útil |
| -네요 | 3577 | meaning:or | — | vacío |
| -지요 | 3373 | meaning:or | — | vacío |
| -(으)ㄹ게요 | 3396 | — | I will do this for you | útil (límite: «for you» de más) |
| -(으)ㄹ까요? | 3411 | meaning:doubt | — | vacío |
| -고 있다 | 3009 | — | is doing something now | útil |
| -아/어 보다 | 3744 | explanation:hangul | To try doing something | útil |
| -지 마세요 | 3642 | — | Do not do something | útil |
| -(으)면서 | 2821 | — | While doing something else | útil |
| -기 전에 | 2714 | — | Before doing something | útil |
| -(으)ㄴ 후에 | 2990 | — | After doing something | útil |
| -는데 | 3780 | meaning:or | — | vacío |
| -(으)ㄴ 것 같다 | 3141 | context:doubt | It seems like | útil |
| -아/어 주다 | 3905 | meaning:or | — | vacío |
| -기 때문에 | 3017 | — | because | útil |
| -(으)ㄹ 때 | 3114 | — | When | útil |
| -거든요 | 3341 | — | Because of that reason | útil (límite) |
