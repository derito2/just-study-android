# Ficha: ajustes de Games, ronda 3 (0.17.2, dueño, 2026-12-05) — GA-37…GA-44 y diagnóstico D-1

> **Solo esto.** Nada fuera de esta lista cambia. Manda sobre las fichas anteriores de Games donde las contradiga. Pruebas en el teléfono solo de lo que toca esta ficha; `test`, `lint` y CI, enteros.
> **Primero el diagnóstico (D-1)** y su informe. Los ajustes van después.

---

## D-1 · ¿Tus PDF nuevos llegan a Games?
El dueño subió sus PDF finales y cree que Games no los usa. **No se cambia nada hasta medirlo.**

1. El dueño hace un respaldo nuevo con todos sus PDF. **Él pulsa Save** en la pantalla del sistema.
2. Con ese respaldo en la app QA, Code mide **para cada documento** (por id y nombre, solo en el informe del chat, nunca en logs ni en git):
   - estado de procesado;
   - páginas;
   - pares de vocabulario;
   - frases con traducción;
   - puntos de gramática;
   - chunks.
3. **Para cada juego,** cuántos elementos válidos tiene el banco y de qué documentos salen.
4. **Comprueba que el banco se reconstruye al añadir, reprocesar o borrar un documento** (la huella de la caché de `GameContentProvider`). Prueba: añadir un PDF inventado con 5 palabras nuevas hace que salgan en el banco sin reiniciar la app.
5. **Informe:**
   - qué documentos aportan poco o nada y por qué: no siguen la plantilla, una sección que el lector no reconoce, palabras sin significado, frases sin traducción…;
   - si hay un **error de la app** (caché, filtro, documento que no se procesa). En ese caso, una prueba que falle, el arreglo y la prueba en verde, en su propio PR;
   - si lo que falta es **formato del PDF**, no se cambia el lector: Code lo explica y el dueño decide.
6. Desinstala la app QA. **PARA** con el informe.

---

## 1 · Escena y cinta

### GA-37 · Icono de voz en la esquina inferior derecha de la cinta
- El icono de volumen de la cinta va en la **esquina inferior derecha**, a 8 dp de los bordes, con el color de GA-03.
- La flecha (GA-24) se queda a la derecha, **alineada arriba**, para no chocar con el icono.

### GA-38 · Menos suelo, más tablero
- Se quita **20 dp de suelo** de la escena: la franja de la cresta por debajo de los pies de Beom, que hoy es solo dibujo.
- **El tablero sube 20 dp** y gana ese alto.
- Beom, Deung, Dal, la fogata, los faroles y todo lo que está por encima de la meseta **no se mueven ni cambian de tamaño**. Ningún personaje queda tapado por el tablero.
- Comprueba en el OPPO, con la fogata en racha 15, que nada se corta.

---

## 2 · Word Recall · 순서 기억하기

### GA-39 · Sin números
- Fuera los números de orden:
  - encima de las cartas, al memorizar;
  - en el dorso de las cartas, al reconstruir.
- El dorso queda liso: fondo `action` con el borde interior fino de siempre. El orden se sigue rellenando de izquierda a derecha.

### GA-40 · Más palabras de distracción
Las palabras de más (GA-35) pasan a ser **4 en el nivel 1** y **5 en los niveles 2 y 3**, con las mismas reglas.

---

## 3 · Conjugation Runner · 활용 달리기

### GA-41 · 5 formas, 5 opciones y un segundo más
- **5 formas por ronda** (hoy, 10). Se gana con **4 de 5** (hoy, 8 de 10).
- **5 opciones** en todos los niveles (hoy, 3 o 4). Las 2 nuevas son conjugaciones equivocadas del mismo verbo, hechas por las reglas de conjugación que ya usa el juego:
  - otra terminación;
  - la armonía vocálica al revés (먹아요);
  - el irregular sin aplicar (듣어요).
  
  **Nunca** pueden coincidir con la forma correcta ni repetirse.
- **Un segundo más** antes de desaparecer: 6 → 7 s, 4,5 → 5,5 s y 3,5 → 4,5 s. Con *Quitar animaciones*, el contador pasa de 5 a 6 s.
- Las 5 opciones caben en el tablero sin desplazar (con GA-38).

---

## 4 · Memory Flip · 카드 뒤집기

### GA-42 · El taegeuk en el reverso
- Fuera el logo (GA-10). En su lugar, el **taegeuk** (el círculo rojo y azul del centro de la bandera de Corea), **en el estilo de la 0.15.0**:
  - tono sobre tono en blanco, sobre el fondo `action` de la carta;
  - mitad de arriba blanco al 25 %, mitad de abajo blanco al 12 %, con las dos «gotas» del taegeuk;
  - diámetro del 45 % del ancho de la carta, centrado;
  - con el borde interior de 1 dp blanco al 15 % de la 0.15.0.
- Sin rojo ni el azul real de la bandera: debe combinar con la carta, como el «한» de entonces.
- Sin los trigramas.

---

## 5 · Grammar Fixer · 문법 고치기

### GA-43 · Más partículas y más opciones (siempre comprobables por reglas)
- **Más parejas de error.** Siempre son errores que una regla puede afirmar sin modelo, por el 받침. A las de hoy (은/는, 이/가, 을/를, 과/와, 이랑/랑, 으로/로) se suman:

  | Tras vocal | Tras consonante |
  |---|---|
  | 예요 | 이에요 |
  | 나 | 이나 |
  | 라고 | 이라고 |
  | 야 | 아 (vocativo) |
  | 로서 / 로써 | 으로서 / 으로써 |

  Cada una solo entra si tus notas tienen frases con esa forma.
- **Más fichas de arreglo:** 3 en el nivel 1 y 4 en los niveles 2 y 3. Hoy son 2 y 3. Solo una encaja.
- Lo que el juego no hace no cambia: no hay errores de significado ni de orden, porque una regla no los puede garantizar.

---

## 6 · Lo que no cambia
- Games sigue usando **solo reglas** para hacer sus rondas, sin Nano (ver el informe al dueño en el chat).
- Ningún otro juego, pantalla, peso de selección ni puntuación cambia.
