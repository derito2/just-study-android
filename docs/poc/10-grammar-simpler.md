> Cerrado: pasa a la fase 13 (D13-10).

# PoC 10 · Grammar, Explain it simpler v3 (0.20.2, GS-4)

OPPO Find X8 Pro, app QA, Gemini Nano por NanoGate, 2026-12-13. Los mismos 20 puntos inventados de la PoC 11 (`GrammarNanoMeasureTest`). Dos pasadas; los números de abajo son de la 2ª (la 1ª dio lo mismo: 20/20 válidas, p90 4.6 s).

## Resultado: ❌ no llega al objetivo (parado, sin bajar el umbral)

| | v2 | v3 | Objetivo |
|---|---|---|---|
| pasa el validador | 20/20 | 20/20 | — |
| útil (dice algo que el Meaning no dice y es correcto), a juicio de Code | — | ~11/20 | ≥ 85 % |
| repite el Meaning en *When:* (sin pasar del 60 % de palabras) | — | ~6/20 | ≤ 10 % |
| incorrecto mostrado | — | 3/20 (-에서, -(으)세요, -아야/어야 하다) | ≤ 1 |
| p90 | 4.4 s | 4.6 s | ≤ 6 s |
| BUSY | 0 | 0 | 0 |

**Por qué:** el validador del 60 % solo compara palabras: «to show the reason» no comparte ninguna con «because, so (reason)» salvo *reason*, y pasa. Nano escribe *Watch out* de relleno («Make sure you use the correct ending») cuando el punto tiene *Explanation*, y a veces se equivoca en *How:*.

## 10 filas para revisar (v3)

| Punto | Texto |
|---|---|
| -아서/어서 | When: You use this when you want to show the reason for something.<br>How: You put "-아서" or "-어서" after the first part of the sentence.<br>Example: 바빠서 못 가요 (I can't go because I'm busy) |
| -고 싶다 | When: You use this when you are saying what you desire to do.<br>How: You put the verb before "고 싶다".<br>Example: "영화를 보고 싶어요" means "I want to watch a movie." |
| -(으)ㄹ 거예요 | When: You use this when talking about something you plan to do or something you think will happen in the future.<br>How: You attach it to the verb by adding -(으)ㄹ 거예요 to the end of the verb.<br>Example: "내일 친구를 만날 거예요" |
| -았/었어요 | When: You use this when talking about something that already happened in the past.<br>How: You add "았/었어요" to the verb.<br>Watch out: Remember to use it for polite past actions.<br><br>Example: 밥을 먹었어요 = I ate. |
| -고 | When: You use this when you want to connect two actions that happen together.<br>How: You put it after the verb and before the next verb.<br>Example: 책을 읽고 자요 = I read a book and sleep |
| -지만 | When: You use this when you want to show a contrast between two ideas.<br>How: You put it after the first part of the sentence, like this: V/A + 지만.<br>Example: 날씨가 춥지만 좋아요 (It's cold but nice) |
| -(으)면 | When: Use this when you want to talk about a condition.<br>How: You put it after the verb or adjective.<br>Watch out: Remember to add the correct ending to the verb or adjective.<br><br>For example: 시간이 있으면 와요 (Come if you have time). |
| -(으)러 가다 | When: When you want to say the reason for going somewhere.<br>How: You add "-러" to the verb.<br>Example: 커피를 마시러 가요. |
| -(으)ㄹ 수 있다 | When: You use this when talking about what someone or something is able to do.<br>How: You attach it to a verb by adding '-(으)ㄹ 수 있다' to the verb.<br>Example: "내일 갈 수 있어요" (I can go tomorrow) |
| -지 않다 | When: You use this when you want to say something is not happening or not true.<br>How: You put it after the verb, like "V + 지 않다".<br>Example: "오늘은 바쁘지 않아요" (I'm not busy today). |
