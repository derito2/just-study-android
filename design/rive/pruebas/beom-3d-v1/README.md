# Prueba: Beom 3D corriendo con la cola en llamas (2026-12-12)

Solo es una prueba. No forma parte del PR de la fase 20 ni de la app.

- **Qué es:** el Beom aprobado con aspecto 3D, como un muñeco de vinilo. Tiene volumen redondeado, luz desde arriba a la izquierda, brillo y una luz cálida que sale de la cola en llamas. Corre en el sitio, con el ciclo de la racha 16.
- **Cómo se hizo:** todo es 2D con sombreado horneado. No es un modelo 3D.
- **Para Rive:** son imágenes normales más un degradado para la luz de la llama, sin funciones experimentales.

| Archivo | Qué es |
|---|---|
| `beom3d_corriendo.gif` / `.mp4` | La vista previa (18 fotogramas cada 33 ms, en bucle) |
| `texturas/*.png` | Cuerpo y brazo de los dibujos A y B de la carrera, cabeza asustada y cola, ya con el aspecto 3D |
| `colocacion.json` | Dónde va cada textura, en px del rig oficial v3 (escala 2 dentro de `art`) |
| `herramientas/` | `shade3d.py` (el sombreado 3D) y `anim3d.py` (la animación) |

## Prompt para Claude Code

```
Prueba aparte, fuera del PR y de la app: en design/rive/pruebas/beom-3d-v1/ crea un proyecto Rive nuevo (rive create) con un artboard BeomRun3D de 520×520 y monta a Beom corriendo con la cola en llamas, usando las texturas de esa carpeta y colocacion.json (cuerpo y brazo de A y B, cabeza asustada y cola). Primero comprueba con rive schema / rive docs que el CLI admite imágenes; si no, para y dímelo. Copia el ciclo de Run16 de design/beom-rive.md §9 (paso de 150 ms, A↔B, bote de 95 px, aplastado 1,06/0,94, cabeza a −14° con A y +14° con B) y la llama de la cola, con su luz: un degradado radial naranja en modo Screen que parpadea cada 117 ms, un brillo cálido en el suelo, fondo azul noche y unas rayas de suelo que se desplazan. Compáralo con beom3d_corriendo.gif. Después saca 18 fotogramas cada 33 ms con rive . --commands y únelos en un GIF con ffmpeg; si ffmpeg no está, pregúntame antes de instalar nada. Deja el GIF en esa carpeta. No toques design/rive/beom/art ni la app, no hagas rive push y no lo subas al PR.
```
