# Plan 0.18.0 — Fases 15, 16 y 17 (y la 18 aparte)

> **Para Claude Code:** fases en orden. PR pequeños, un commit por tarea, pruebas primero. Tras cada PR, informe ✅/⚠️/❌ y **para**. **No se mergea nada sin el OK del dueño.**
> **Reglas de siempre:**
> - sin `INTERNET`, permisos nuevos ni migraciones en la app;
> - respaldo `.jsbackup.zip` v1 y doradas intactos;
> - el teléfono nunca vibra;
> - nada de las notas en logs ni en git;
> - la app QA se desinstala al acabar cada prueba;
> - la app del dueño solo con su OK y `install -r`;
> - nunca tocar un diálogo del sistema por el dueño;
> - una compilación de más de 15 min → para;
> - **no se cambia nada que esta ficha no nombre**, y en el teléfono solo se prueba lo que cambia.
>
> **Versión:** 0.18.0 lleva las fases 15 (parte app), 16 y 17. La fase 18 es un banco de pruebas fuera de la app y no entra en ninguna versión.

---

## Fase 15 — Contenido: traducciones y reemplazar un PDF

**Qué encontré** (informe D-1 y los PDF de `JSK_PDFs`):
- **HTSK y TOPIK ya tienen las traducciones.**
  - Los TOPIK: 0 frases sin traducción.
  - Los HTSK: 14 en total (Unit3: 2, Unit6: 6, Unit7: 3, Unit8: 3).
- En `TOPIK_Sentences_1`, las «204 parejas sin número» no son vocabulario: son las notas de gramática de cada frase (`-아/어서 -> because`). Que den 0 palabras es correcto y **no se cambia**.
- **Las frases sin traducción están casi todas en los WW1**, que vienen de las tarjetas propias del dueño: Vocabulary_4 101, Vocabulary_5 62, Vocabulary_3 50, Grammar 26, Vocabulary_1 11, Vocabulary_2 7 y Sentences 3. Además, en los WW1 hay líneas `Translation:` que llevan romanización (`Translation: sanggwanoptta`). El dueño pidió **no tocarlos** en esta fase.

### 15.1 · Plantilla: la traducción pasa a ser obligatoria
- `docs/NOTES_TEMPLATE.md` (§2 y §3) dice ahora que la traducción es opcional. Se cambia a: **todo ejemplo coreano lleva su traducción al inglés** (`frase = traducción`, o `Translation: …` en la línea siguiente). Motivo: sin traducción, la frase no entra en Games, Listening Lab, Speak It ni en las preguntas de frases.
- Lo mismo en el **docx y el PDF de la plantilla** (`app/src/main/assets/Korean_Notes_Template.docx` y su PDF), con sus sha256 nuevos en DECISIONS.
- La sección *Consejos*, igual.
- Nada del lector cambia: una frase sin traducción se sigue leyendo como hoy.

### 15.2 · Completar los PDF HTSK (solo esos 14)
- Para cada frase coreana sin traducción de los `Extra_HTSK_Unit*.pdf`, Code busca su traducción **en la misma lección de HowToStudyKorean** de la que salió, en las páginas guardadas en `qa/private/anki/htsk/raw/` (sin red).
- Si la lección no la trae, Code la traduce y la marca en el informe como *traducida por Code*. El texto del PDF no lleva marca.
- **Nada más cambia en el PDF:** mismo contenido, mismo orden, mismo formato de plantilla y mismo nombre. Se regeneran con el mismo generador.
- Los TOPIK se comprueban con el mismo script. Si alguno tuviera una frase sin traducción, se completa igual desde su lección de origen.
- **Comprobación:** cada PDF regenerado pasa por el lector de la app (prueba en el Mac): 0 frases sin traducción y los mismos pares y puntos de gramática que antes. La única diferencia permitida es que suben las frases con traducción.
- **Entrega:**
  - los PDF nuevos se copian **solo** a `/Users/dero/Desktop/JSK_PDFs/`, sobrescribiendo **únicamente** los HTSK (y los TOPIK si cambiaron). Antes se guarda una copia de los originales en `JSK_PDFs/_antes_0.18.0/`;
  - nada de esto va a git.

### 15.3 · App: *Replace with a New Version* en Library
Hoy, para cambiar un PDF hay que borrarlo (con sus tarjetas y repasos) y subirlo de nuevo. Se reutiliza lo que ya hace Notes (`DocumentRepository.replacePdf` + reprocesar, Fase 14):
- En el menú de cada documento de Library: **Replace with a New Version** (icono `refresh-cw`). Abre el selector (SAF, solo PDF).
- Al elegir, sale un diálogo: *Replace "<nombre>" with the new file? Your cards and reviews stay.*, con **Replace** (`Go`) y **Cancel**.
- **Al reemplazar:**
  - el documento conserva su id, su nombre, sus tarjetas y sus repasos;
  - el PDF y el texto extraído se sustituyen y se reprocesa;
  - las tarjetas nuevas salen con *Create cards*, como siempre.
- **Pruebas:**
  - una tarjeta repasada conserva su historial;
  - un par aceptado al reprocesar se conserva;
  - Grammar y el banco de Games se actualizan;
  - el respaldo no cambia de esquema.
- No sale en el documento **Notes**, que se gestiona desde Notes.

---

## Fase 16 — Dal se ríe cuando pierdes la racha

Ficha: `design/dal-risa.md`. Una animación nueva de Dal (la luna; en modo claro, el sol de la fase 17) cuando una ronda perdida rompe una racha de 2 o más. Es solo de los personajes: no cambia ninguna regla.

---

## Fase 17 — Modo claro: Games al atardecer

Ficha: `design/games-atardecer.md`. **El modo oscuro no cambia nada** (sus capturas deben quedar idénticas). En modo claro, la escena de Games pasa a un atardecer naranja suave: el sol en lugar de la luna y la fogata azul. Solo la escena de Games; el resto de la app en claro no cambia.

---

## Entrega 0.18.0

- `versionName` 0.18.0. El manifiesto unido, igual que en 0.17.2.
- 📱 Ronda en la app QA con el respaldo nuevo del dueño, **solo de lo que cambió**:
  - Replace with a New Version, con un HTSK nuevo;
  - Dal riéndose, en claro y oscuro;
  - la escena de atardecer con la fogata de 2 a 15;
  - `dumpsys netstats` = 0 B.
- Release compilado en el Mac, con las escenas privadas del splash. **Para** antes de instalar hasta que el dueño diga que hizo su respaldo.

---

## Fase 18 — Banco de prueba de un modelo local (fuera de la app)

Plan aparte: `FASE_18_PLAN.md`. **No toca la app.** Solo mide si Gemma 4 mejora lo que Nano hace mal (Teacher, el juez y los ejemplos en coreano). Si no mejora claramente, se cierra el tema.
