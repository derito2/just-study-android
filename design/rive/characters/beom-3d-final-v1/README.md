# Beom 3D final v1

Diseño final de Beom con volumen 3D horneado (2,5D) y sus animaciones de referencia. El encargo para Code está en `design/beom-3d.md` (Fase 20C).

## Qué hay

| Carpeta / archivo | Contenido |
|---|---|
| `texturas/` | 41 PNG al 0,6× del rig: cuerpo, cabeza, orejas, cola, brazos (normal y palma), patas traseras, nariz, 15 ojos, 8 bocas, pelo erizado y los dibujos de carrera A/B |
| `colocacion.json` | Caja de cada textura en px del rig y escala en `art` (1,6667) |
| `beom3d_mallas.json` | 23 huesos y 7 mallas (241 vértices, 288 triángulos) con UV y pesos |
| `mallas_y_huesos_3d.png` | Mallas y huesos sobre el arte |
| `animaciones/` | GIF y MP4: `reposo`, `acierto`, `fallo`, `baile_victoria`, `pensar`, `dormir` y `racha16_fuego`, más las hojas `beom3d_expresiones.png` y `beom3d_poses.png` |
| `herramientas/` | Scripts que hornean el 3D y generan las previsualizaciones |

## Cómo se hizo (sin adornos)

- **Volumen:** cada pieza del calco v3 se infla como una almohada (difusión de altura), se calculan normales y se pinta con luz principal arriba a la izquierda, sombras frías, brillo suave, borde frío, oclusión en los pliegues y grano de pelo. Todo queda dentro de la imagen; Rive solo la deforma.
- **Movimiento:** las previsualizaciones las generé con mis scripts, que aplican la misma cuenta que Rive (cada vértice sigue a sus huesos según sus pesos). **No salen de Rive.** Allí puede cambiar algún detalle de filtrado o interpolación.
- **Brazos de goma:** malla nueva de hombro a pata con 4 huesos (pecho, brazo, antebrazo y pata). La parte de arriba del brazo se difumina dentro del pecho para que no se vea la tapa.
- **Lo que no se hizo:** no hay modelo 3D real ni render 3D de Rive. En Android ese render es experimental y viene apagado.

## Volver a generarlo

En una máquina con Python 3, OpenCV, NumPy, SciPy, cairocffi, rsvg-convert y ffmpeg, y con el calco v3 (`rigsvg3.py` y piezas) en la ruta que esperan los scripts:

1. `kit3d.py` hornea las texturas (1× y 0,6×) y `colocacion`.
2. `export3d.py` amplía las cajas para que quepa cada malla y escribe `beom3d_mallas.json`, las texturas y la vista de mallas.
3. `prev3d.py` es el motor de previsualización (skinning lineal).
4. `anim_final.py` genera las seis animaciones sobre mallas.
5. `run_final.py` genera la racha 16 (usa `run_head_M.json`: la cabeza de la carrera es la de reposo girada ±14°).
6. `sheets.py` genera las hojas de expresiones y poses.
