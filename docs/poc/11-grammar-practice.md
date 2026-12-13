> Cerrado: pasa a la fase 13 (D13-10).

# PoC 11 · Grammar, Practice sentence v3 (0.20.2, D0202-10)

OPPO Find X8 Pro, app QA, Gemini Nano por NanoGate, 2026-12-13. 20 puntos y 30 palabras **inventados por Code** (nivel 1–2; `GrammarNanoMeasureTest`), nunca notas del dueño. Sin modo avión: la app no tiene `INTERNET` y el cambio de ajuste no estaba permitido.

## Resultado: ❌ no llega al objetivo (parado, sin bajar el umbral)

| | v2 | v3 (1ª: «word for word») | v3 (2ª: inglés natural + arreglo de 마시러) | Objetivo |
|---|---|---|---|---|
| frase válida | 7/20 · 6/20 | 7/20 (35 %) | 3/20 (15 %) | ≥ 80 % |
| inglés mostrado de las válidas | — | 3/7 | 2/3 | ≥ 85 % |
| traducción con verbo de más | — | 0 | 0 | 0 |
| p90 | 2.8 s · 2.7 s | 3.0 s | 3.3 s | ≤ 7 s |
| BUSY | 0 | 0 | 0 | 0 |

**Por qué falla la frase** (igual en v2, que tiene las mismas reglas): Nano mete palabras fuera de la lista (저는, 나는, 지금, 한다), no usa el patrón (escribe «오늘 날씨가 좋다» para -아서, -(으)면, -(으)ㄹ까요) o lo conjuga mal (춥는데, 춥니까, 마세요; las reglas no ven ese error y la frase pasa). Es la calidad de Nano con este prompt, no el validador nuevo.

## 10 filas para revisar (todas las frases válidas de v3)

| Punto | Frase | Inglés | How it's built |
|---|---|---|---|
| -고 | 오늘 학교에 가서 친구를 만나고 밥을 먹었다. | (rejected: today school to go friend meet and ate.) | Grammar: 만나고 (-고) → and (linking actions) \| Word: 오늘 ← 오늘 · today \| Word: 학교에 ← 학교 · school \| Particle: 에 → time/place \| Verb: 가서 ← 가다 · to go \| Word: 친구를 ← 친구 · friend \| Particle: 를 → object \| Verb: 만나고 ← 만나다 · to meet \| Word: 밥을 ← 밥 · rice, meal \| Particle: 을 → object \| Verb: 먹었다 ← 먹다 · to eat \| Watch out: Links two actions or states. |
| -(으)러 가다 | 커피 마시러 가요. | (rejected: coffee drink to go.) | Grammar: 러가다 (-(으)러 가다) → to go in order to \| Word: 커피 ← 커피 · coffee \| Verb: 가요 ← 가다 · to go \| Watch out: Only with 가다, 오다 and similar verbs. |
| -(으)세요 | 커피 마세요. | (rejected: Coffee drink you please.) | Grammar: 마세요 (-(으)세요) → please (polite request) \| Word: 커피 ← 커피 · coffee \| Watch out: Asks someone politely to do something. |
| -는데 | 오늘 날씨가 춥는데. | today weather is cold and. | Grammar: 춥는데 (-는데) → and, but (background) \| Word: 오늘 ← 오늘 · today \| Word: 날씨가 ← 날씨 · weather \| Particle: 가 → subject \| Verb: 춥는데 ← 춥다 · to be cold \| Watch out: Gives background for what comes next. |
| -기 전에 | 공부하기 전에 책을 읽어요. | Before study read book. | Grammar: 기전에 (-기 전에) → before doing \| Verb: 공부하기 ← 공부하다 · to study \| Word: 책을 ← 책 · book \| Particle: 을 → object \| Verb: 읽어요 ← 읽다 · to read \| Watch out: Something happens before the action. |
| -(으)니까 | 오늘 날씨가 춥니까. | Today weather cold because. | Grammar: 춥니까 (-(으)니까) → because, since \| Word: 오늘 ← 오늘 · today \| Word: 날씨가 ← 날씨 · weather \| Particle: 가 → subject \| Verb: 춥니까 ← 춥다 · to be cold \| Watch out: Unlike -아서/어서, a command can follow. |
| -보다 | 커피보다 물이 좋다 | (rejected: coffee than water is good) | Grammar: 커피보다 (-보다) → than (comparison) \| Word: 물이 ← 물 · water \| Particle: 이 → subject \| Verb: 좋다 ← 좋다 · to be good \| Watch out: Compares two things; the thing after 보다 is the base. |
| -고 | 오늘 학교 가고 친구 만나. | Today go school and meet friend. | Grammar: 가고 (-고) → and (linking actions) \| Word: 오늘 ← 오늘 · today \| Word: 학교 ← 학교 · school \| Verb: 가고 ← 가다 · to go \| Word: 친구 ← 친구 · friend \| Verb: 만나 ← 만나다 · to meet \| Watch out: Links two actions or states. |
| -(으)세요 | 오늘 학교에 가세요. | Go to school today. | Grammar: 가세요 (-(으)세요) → please (polite request) \| Word: 오늘 ← 오늘 · today \| Word: 학교에 ← 학교 · school \| Particle: 에 → time/place \| Verb: 가세요 ← 가다 · to go \| Watch out: Asks someone politely to do something. |
| -기 전에 | 공부하기 전에 책을 읽자. | (rejected: Let's read a book before studying.) | Grammar: 기전에 (-기 전에) → before doing \| Verb: 공부하기 ← 공부하다 · to study \| Word: 책을 ← 책 · book \| Particle: 을 → object \| Watch out: Something happens before the action. |
