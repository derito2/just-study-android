# Ficha: Grammar · Explain it simpler v3 (0.20.2) — GS-1…GS-4

> **Después de 0.20.2 A–C (2026-12-13).** Esta es la PR D, después de la C:
> - La marca dice **GNano** (D0202-5), así que GS-1 queda «GNano · from your notes».
> - El botón se llama **«AI Explain»** (D0202-9).
> - La sección *Meaning* ya no está en la tarjeta abierta (D0202-8). El significado se ve en el subtítulo, así que GS-2 y GS-3 siguen igual.
> - *Practice sentence* ya es v3 (D0202-10) y aquí no se toca.
> - GS-4 reutiliza los 20 puntos inventados de la PR C.

> **Solo esto.** Ni *Practice sentence* ni Teacher ni ninguna otra pantalla cambian. Sigue siendo Gemini Nano por `NanoGate`. Nada se guarda.

## Problema (dueño, 2026-12-13)
1. **La etiqueta dice *AI · not from your notes*, y es falso.** La explicación sale de tu punto de gramática: `GrammarCard` llama a `AiMark()` sin `fromNotes`.
2. **El texto casi repite el *Meaning*.** El prompt v2 pide decirlo «más simple» y mantener la regla, así que Nano parafrasea lo que ya está en la tarjeta.

## GS-1 · Etiqueta correcta
- En el bloque de *Explain it simpler* va **`AiMark(fromNotes = true)`**: *AI · from your notes*.
- *Practice sentence* conserva su etiqueta de hoy.

## GS-2 · Prompt `grammar.simpler.v3`: lo que el Meaning no dice
- El prompt le dice a Nano que **el significado ya se ve en la tarjeta y no lo repita**.
- Pide, en inglés sencillo y para principiante, **2 o 3 líneas cortas con etiqueta**, sacadas **solo** del punto (Meaning, Structure, Explanation, Examples, Notes):
  - `When:` en qué situación se usa (para qué sirve al hablar);
  - `How:` cómo se pega a la palabra, en palabras sencillas a partir de *Structure* (por ejemplo, «after a verb stem ending in a vowel, add …»);
  - `Watch out:` una diferencia o un error común. **Solo si el punto lo menciona.** Si no, se omite esta línea.
- Puede citar **uno** de los ejemplos del punto, tal cual, para ilustrar. El coreano, solo el que ya está en el punto (como hoy).
- Ejemplo del formato (para la prueba, no para el prompt):
  ```
  When: to give a reason that leads to what you say next.
  How: add 아서 after a stem with ㅏ or ㅗ, 어서 after other vowels, and 해서 for 하다.
  Watch out: you can't end with a command or suggestion; use -(으)니까 for those.
  ```

## GS-3 · Validador v3
Rechaza (y sale el texto de tus notas, como hoy) si:
- no hay al menos `When:` y `How:`;
- alguna línea pasa de 160 caracteres o el total pasa de 420;
- el texto **se parece demasiado al Meaning**: más del 60 % de las palabras de contenido de `When:` (sin *the*, *a*, *to*…) ya están en el Meaning;
- hay coreano que no está en el punto, o palabras de duda («I think», «maybe», «probably»);
- `Watch out:` aparece cuando el punto no tiene *Explanation* ni *Notes*.

Las reglas de hoy (inglés, longitud mínima, coreano solo del punto) siguen.

## GS-4 · Medición (en el OPPO, app QA)
- **20 puntos de gramática inventados por Code** (nivel 1–2, con Meaning, Structure, Explanation y Examples como en la plantilla), nunca de las notas del dueño. Se miden con v2 y con v3.
- **Objetivo con v3:**
  - útil (dice algo que el Meaning no dice y es correcto) **≥ 85 %**;
  - repite el Meaning **≤ 10 %**;
  - incorrecto mostrado **≤ 1 de 20**;
  - p90 ≤ 6 s;
  - 0 BUSY.
  
  Un rechazo cuenta como no útil, pero no como incorrecto.
- El dueño revisa 10 a mano. Resultado en `docs/poc/10-grammar-simpler.md`.
- **Si v3 no llega al objetivo, para y avisa.** No se sube el umbral.
