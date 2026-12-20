# PoC 15 — Word Sort por significado (0.21.1 PR B, D0211-2) — **parado: no llega a la precisión**

## Cómo se midió (sin trampa)
- **Conjunto inventado**, en git antes de medir (`c031894`): `tools/word_sort_poc/words.py` → 250 palabras «coreano = inglés» (196 de las 15 categorías con significados **fuera** de las listas fijas, 42 de ninguna categoría y 12 ambiguas, etiquetadas «ninguna»). Mitad `tune` (132) y mitad `measure` (118), alternas dentro de cada categoría. Ninguna palabra la coloca ya una lista fija.
- **En el OPPO** (app QA, modo avión), EmbeddingGemma 2 270M a 768 dimensiones, con el mismo texto que `word_vectors` (`documentText("{coreano} = {inglés}")`). Prueba: `WordSortPocTest`; resultado: `tools/word_sort_poc/sims.tsv` (solo palabras inventadas).
- **Vector de cada categoría**, dos formas: la media de los vectores de su nombre y sus palabras de la lista (`centroid`), y un solo texto con todas (`text`).
- **Regla estricta:** entra si la similitud con la mejor categoría ≥ umbral **y** supera a la segunda en ≥ margen. Umbral y margen elegidos solo con la mitad `tune` (`tools/word_sort_poc/tune.py`): el mayor número de palabras encontradas con precisión ≥ 97 % y ninguna «ninguna» metida.

## Resultado
| | Umbral | Margen | Metidas | Precisión | Encontradas (de las que no están en las listas) | «Ninguna» metidas |
|---|---|---|---|---|---|---|
| Mitad `tune` (elige) | 0,79 | 0,020 | 66 | 98,5 % | 61,9 % | 0 |
| **Mitad `measure` (mide)** | 0,79 | 0,020 | 62 | **93,5 %** ❌ (≥ 97 %) | 63,7 % ✅ (≥ 50 %) | **3** ❌ (0) |

- `text` casi no mete nada con ese par (1 y 5 palabras); `centroid` es la forma buena.
- Las similitudes están muy juntas (casi todas entre 0,78 y 0,86): lo que separa es el margen, de 2 a 3 centésimas. Por eso un par elegido en una mitad no aguanta en la otra.
- **Según el prompt, paro:** el umbral no se baja y no implemento la regla, la tabla `word_categories` ni el resto de la PR B.

## 10 filas para revisar (mitad `measure`, `centroid`)
| Palabra (inventada) | Categoría correcta | Elegida | Similitud | Margen | |
|---|---|---|---|---|---|
| 식혜 = Sikhye | drinks | food | 0,807 | 0,031 | ❌ |
| 여행 = Trip | ninguna | transportation | 0,828 | 0,028 | ❌ |
| 초콜릿 = Chocolate | ninguna (ambigua) | food | 0,815 | 0,023 | ❌ |
| 복숭앗빛 = Peach-colored | ninguna (ambigua) | colors | 0,830 | 0,028 | ❌ |
| 당근 = Carrot | food | food | 0,818 | 0,028 | ✅ |
| 하마 = Hippo | animals | animals | 0,833 | 0,033 | ✅ |
| 위스키 = Whisky | drinks | drinks | 0,813 | 0,031 | ✅ |
| 악어 = Crocodile | animals | — (margen 0,019) | 0,810 | 0,019 | — no entra |
| 꿀 = Honey | food | — | 0,807 | 0,001 | — no entra |
| 가다 = To go | ninguna | — | 0,816 | 0,008 | ✅ no entra |

En la mitad `tune` hubo un error más: 혈육 = Kin → body (correcta: family).

## Para decidir (el dueño)
Tres de los cuatro errores de la mitad de medida son palabras que etiqueté «ninguna» o ambiguas, y la caja elegida tiene sentido: Trip → transportation, Chocolate → food, Peach-colored → colors. No las reetiqueto después de ver el resultado, porque eso sería hacer trampa. Opciones:
1. Dejar Word Sort como hoy (listas fijas).
2. Un conjunto nuevo, escrito y en git antes de medir, con reglas de etiquetado acordadas antes (¿una palabra ambigua que cae en una de sus dos cajas cuenta como error?).
3. Otra forma de vector de categoría (por ejemplo, la palabra de la lista más parecida en lugar de la media), medida con un conjunto nuevo.

---

# Segundo intento (2026-12-20, decisión del dueño): reglas de etiquetado, escritas antes del conjunto nuevo

Estas reglas se escriben y se suben a git **antes** de escribir el conjunto nuevo y antes de medir. El conjunto del primer intento no se reutiliza.

1. **Una palabra va en una categoría si alguien que aprende la pondría ahí sin dudar.** Chocolate → food, sí. Peach-colored → colors, sí. Trip → transportation, no (un viaje no es un medio de transporte).
2. **Si cabe en dos categorías, va en «ninguna».** Lobster (animals y food), cup (house y drinks), lunchbox (food y school).
3. **Si no es de ninguna de las 15, «ninguna»:** ideas, acciones, cosas sueltas (luck, to sit, internet).
4. **Se etiqueta por el significado en inglés que vería el jugador**, no por otros sentidos de la palabra coreana.
5. **Las palabras del conjunto nuevo no las coloca una lista fija:** se mide solo lo que el significado añade.
6. **Una vez en git, las etiquetas no se cambian** por lo que salga en la medición.

**Medición:** dos variantes del vector de categoría, la media de su nombre y sus palabras de la lista (`centroid`, como en el primer intento) y la palabra de la lista más parecida (`nearest`). Umbral y margen se eligen con la mitad `tune` y se miden una sola vez con la mitad `measure`. Objetivos en `measure`: precisión ≥ 97 %, 0 palabras de «ninguna» metidas y ≥ 50 % encontradas.

## Segundo intento: resultado — **ninguna variante cumple; Word Sort sigue con las listas fijas**

- Reglas en git antes del conjunto (`d819a1d`); conjunto nuevo de 250 palabras (`tools/word_sort_poc/words2.py`, 196 de categoría y 54 «ninguna», 43 de ninguna categoría y 11 que caben en dos), en git antes de medir (`52e8e70`). Ni las palabras ni los significados del primer conjunto se repiten, y ninguna la coloca una lista fija.
- En el OPPO (app QA, modo avión), igual que el primer intento: `WordSortPocTest -e set words2` → `tools/word_sort_poc/sims2.tsv`; `tools/word_sort_poc/tune.py` elige umbral y margen con `tune` y mide una vez en `measure`.

| Variante | Umbral | Margen | `tune`: precisión / encontradas / «ninguna» | **`measure`: precisión / encontradas / «ninguna»** | |
|---|---|---|---|---|---|
| Media (`centroid`) | 0,85 | 0,010 | 100 % / 8,6 % / 0 | **91,7 %** / 12,1 % / **1** | ❌ |
| Palabra más parecida (`nearest`) | 0,80 | 0,040 | 98,0 % / 45,7 % / 0 | **95,5 %** / 46,2 % / **1** | ❌ |
| (texto único, `text`, de referencia) | 0,77 | 0,065 | 100 % / 6,7 % / 0 | 100 % / 4,4 % / 0 | ❌ (encontradas) |

Objetivos en `measure`: precisión ≥ 97 %, 0 «ninguna» y ≥ 50 % encontradas. La mejor, `nearest`, falla los tres por poco: 2 errores en 44 metidas y 46 % encontradas.

### 10 filas para revisar (`nearest`, mitad `measure`)
| Palabra (inventada) | Categoría correcta | Elegida | Similitud | Margen | |
|---|---|---|---|---|---|
| 사서 = Librarian | jobs | school | 0,844 | 0,075 | ❌ |
| 도시락 = Lunchbox | ninguna (food y school) | food | 0,821 | 0,070 | ❌ |
| 아홉째 = Ninth | numbers | numbers | 0,875 | 0,094 | ✅ |
| 놀라움 = Astonishment | emotions | emotions | 0,853 | 0,094 | ✅ |
| 한낮 = Midday | days | days | 0,854 | 0,063 | ✅ |
| 시월 = October | days | days | 0,870 | 0,067 | ✅ |
| 경비원 = Security guard | jobs | — | 0,766 | 0,020 | — no entra |
| 소시지 = Sausage | food | — | 0,781 | 0,012 | — no entra |
| 크기 = Size | ninguna | — | 0,788 | 0,003 | ✅ no entra |
| 소음 = Noise | ninguna | — | 0,778 | 0,008 | ✅ no entra |

En `tune` hubo además 에그노그 = Eggnog → food (correcta: drinks).

**Conclusión:** con EmbeddingGemma 2 y vectores de una palabra corta, las similitudes están demasiado juntas para una regla que no confunda al jugador. Según la decisión del dueño, Word Sort sigue con las listas fijas y paro.
