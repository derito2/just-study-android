# Fase 21 — versión 0.21.0 (versionCode 21)

Decisiones del dueño (2026-12-14). Fuente: `docs/TECNOLOGIAS_GRATIS.pdf` y la conversación de diseño.

## 0 · Decisiones

| ID | Decisión |
|---|---|
| D021-1 | **Entra:** ajustes de UI (PR A), FSRS (B), Kiwi (C), diccionario 한국어기초사전 (D) y búsqueda por significado con EmbeddingGemma (E: PoC; F: integración). |
| D021-2 | **No entra:** Material 3 Expressive, el optimizador de FSRS (Rust) ni las demás ideas del PDF. |
| D021-3 | **FSRS-6 con los parámetros por defecto** y una retención deseada del **90 %**, que se puede cambiar en Settings (80–95 %). Sin optimizador. |
| D021-4 | **Se revierte D18-3:** LiteRT-LM entra en `:app`, solo para embeddings. Nano sigue siendo el modelo de texto. |
| D021-5 | **El modelo de embeddings no va en git** (pesa, y tiene la licencia Gemma). El dueño lo descarga en el Mac a `models/` (gitignored), y el release lo **mete en el APK** desde ahí. Un clon sin el modelo compila igual: la búsqueda por significado se apaga y queda la búsqueda de texto. |
| D021-6 | **Kiwi** (**Apache 2.0**, código y modelo, desde la 0.24; corregido en D021-15: no es LGPL v3, que era hasta la 0.23.2) y el **diccionario** (CC BY-SA, del Instituto Nacional de la Lengua Coreana). Kiwi: su `LICENSE` y su `NOTICE` sí van en git (`assets/licenses/`); el AAR y el modelo (126 MB, `cong.mdl` de 92,8 MB) los baja `tools/kiwi/fetch_kiwi.sh` con SHA-256 fijos, porque CLAUDE.md prohíbe commitear modelos. Se citan en Settings → Licenses. |
| D021-7 | **Lo que no es tuyo nunca se mezcla con tus notas**, como D13-4: el diccionario lleva *Dictionary · not from your notes*. Los embeddings no escriben nada: solo ordenan resultados. |
| D021-8 | **Prioridad:** tus notas → el diccionario → GNano. Nano solo entra si ni tus notas ni el diccionario tienen la respuesta. |
| D021-9 | **Tablas nuevas, solo del teléfono y fuera del respaldo v1,** que no cambia: el estado de FSRS (se recalcula desde `flashcard_reviews`) y los vectores (se recalculan desde tus notas). El diccionario es una base de solo lectura aparte. |
| D021-10 | **Ninguna PR rompe nada:** pruebas completas, comparación de capturas, lint, CI, macrobenchmark contra 0.20.2 (arranque y desplazamiento, sin empeorar más de un 10 %), manifiesto sin `INTERNET`, skills de seguridad y una ronda en la QA en modo avión. Si una medición no llega a su objetivo, **para**: el umbral no se baja. |

## 1 · PR, en orden (una a la vez, cada una mergeada con el OK del dueño)

| PR | Rama | Qué | 📱 |
|---|---|---|---|
| A | `fase-21/ui` | Decks (número y KPIs fijos), Create flashcards sin subtítulo, stepper de Quiz redondo, Teacher con plantillas fijas y el campo en coreano | NO |
| B | `fase-21/fsrs` | FSRS-6 al 90 %: la tabla nueva, recalcular el historial y Settings | SÍ |
| C | `fase-21/kiwi` | PoC de Kiwi (y para), luego la integración con las doradas de irregulares | SÍ |
| D | `fase-21/diccionario` | 한국어기초사전 en inglés: lector y Teacher | SÍ |
| E | `fase-21/embeddings-poc` | PoC de EmbeddingGemma: palabras inventadas y palabras que no están en tu Library (y para) | SÍ |
| F | `fase-21/embeddings` | Búsqueda por significado en Teacher y en All vocabulary | SÍ |
| — | `release/0.21.0` | Entrega | SÍ |
