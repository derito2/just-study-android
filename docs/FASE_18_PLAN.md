# Fase 18 — ¿Mejora Gemma 4 lo que Nano hace mal? (banco de prueba, fuera de la app)

> Base: la evaluación del dueño (`evaluacion_ia_local_recomendacion.md`, 2026-12-05). Este plan manda sobre ella donde difieran.
> **La app no cambia.** Ni código, ni dependencias, ni manifiesto, ni versión. Gemini Nano sigue siendo el modelo de la app.
> 📱 SÍ (el OPPO por USB). La app del dueño no se toca.

## 0 · Decisiones
| ID | Decisión |
|---|---|
| D18-1 | Solo se miden los **tres usos flojos de Nano**: Teacher (1 de 4 válidas), el juez (5 de 5 rechazadas) y los ejemplos en coreano (78 % frente al 90 %). Nada de lo que hacen las reglas. |
| D18-2 | Candidatos: **Gemma 4 E2B y E4B** en LiteRT-LM (`.litertlm`). Qwen3 4B y Gemma 3n no entran, salvo que Gemma 4 no corra en el OPPO. |
| D18-3 | El banco es **una app aparte**, `tools/aibench` (applicationId `com.dero.aibench`), **sin `INTERNET`**. La dependencia de LiteRT-LM **solo** está en ese módulo. `:app` no depende de él, y el manifiesto unido de `:app` queda idéntico. |
| D18-4 | **El dueño descarga los modelos** en su Mac, desde Hugging Face (litert-community), y acepta allí la licencia de Gemma. Los guarda en `JustStudyApp/models/` (gitignored), nunca en Descargas. Code los pasa al teléfono con `adb push` **archivo a archivo**, con la ruta exacta (comprobada y no vacía), a la carpeta privada de `com.dero.aibench`. |
| D18-5 | Los prompts se copian de `:core:korean/ai` (Teacher, juez, ejemplos) sin cambiarlos. Los datos de prueba los inventa Code: **nunca** texto de las notas del dueño. |
| D18-6 | Al terminar: se desinstala `com.dero.aibench` (con sus modelos) y se comprueba el espacio libre. **Ningún ajuste del teléfono cambia.** |

## 1 · Qué se mide (en el OPPO, con Nano como referencia en la misma tanda)
| Uso | Conjunto | Criterio para que «mejore claramente» |
|---|---|---|
| Teacher | 20 preguntas inventadas (nivel 1–2) con su fragmento de notas inventado | **≥ 80 % de respuestas válidas** según el validador de Teacher. Nano dio 25 % |
| Juez | 20 pares respuesta/solución (10 correctos y 10 incorrectos) | ≥ 90 % bien juzgados y **0 falsos «correcto»** |
| Ejemplos en coreano | 30 palabras comunes | **≥ 90 % correctos**: Code los revisa contra krdict / 표준국어대사전 y el dueño revisa 10 a mano |

Y en cada modelo:
- tiempo de carga en frío;
- tiempo hasta el primer token;
- tokens/s;
- p90 por uso;
- PSS del proceso;
- temperatura (`dumpsys thermalservice`) antes y después;
- cierres o LMK (`logcat`).

**Límites para poder integrarlo:**
- p90 dentro de los plazos de `NanoGate` (Teacher 6 s, juez 2 s, ejemplos 6 s), o una propuesta de plazo nuevo razonada;
- PSS ≤ 1,2 GB;
- 0 cierres en 50 llamadas seguidas.

## 2 · PR
| # | Rama | Contenido | 📱 |
|---|---|---|---|
| 0 | `docs/fase-18` | Este plan y D18 en DECISIONS | NO |
| 1 | `fase-18/aibench` | Módulo `tools/aibench`: la app mínima, los conjuntos de prueba y el informe en CSV. **Pruebas que demuestran que `:app` no cambia** (dependencias y manifiesto unido) | NO |
| 2 | (sin PR) | Medición en el OPPO. Primero Nano en la app QA, luego E2B y E4B en `aibench`. Informe en `docs/poc/9-gemma4.md` | SÍ |

## 3 · Decisión (del dueño, con el informe)
- **Si ningún modelo cumple los criterios de la sección 1:** se cierra el tema y Nano se queda.
- **Si uno cumple:** se escribe otra fase para integrarlo **detrás de `NanoGate`**, solo en los usos que mejora.
  - Esa fase tendría que resolver cómo llega el modelo al teléfono sin `INTERNET` (importarlo por SAF), cuánta memoria usa y cómo afecta a Games.
  - **No se integra nada en esta fase.**
- Aparte, para después: un modelo de embeddings pequeño (EmbeddingGemma) para los temas libres del Coach.

## 4 · Condiciones de parada
- `:app` gana una dependencia, un permiso o cambia su manifiesto unido;
- hace falta red en el teléfono, cambiar un ajuste o aceptar un diálogo del sistema;
- el teléfono no tiene espacio para el modelo, con 3 GB libres de margen;
- la temperatura pasa de 45 °C o hay cierres de otras apps;
- una compilación pasa de 15 min.
