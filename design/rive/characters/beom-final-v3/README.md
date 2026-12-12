# Beom — diseño oficial v3 (2026-12-11)

v3 = v2 aprobada + lo que faltaba para Rive. La v2 (`../beom-final-v2/`) no se toca.
El encargo para Claude Code es `design/beom-rive.md`.

## Qué hay de nuevo

| Carpeta / archivo | Qué es |
|---|---|
| `rig/beom_rig_oficial.svg` | Rig oficial v3: lo mismo que la v2 (idéntico en reposo, 0 píxeles distintos), más la carrera, las capas especiales y dos caras nuevas, todo en `opacity="0"`. ~1785 trazos, 745 KB. |
| `rig/beom_rig.json` | Pivotes v2 + `Tail_Tip`, centros de giro de `Eyes_Dazed`, colocación de la carrera (`carrera_Run16`) y dónde va cada capa (`capas_nuevas`). |
| `carrera/` | `Run16`: dibujos A y B (pose 02 aprobada + cabeza y cola oficiales) y los 8 fotogramas de una zancada de 300 ms. |
| `especiales/` | Fotogramas clave con milisegundos de `Fire16In`, `Soaked`, `Sooty`/`SootyRest`/`ShakeOff`; los 8 estados de un vistazo y cada capa por separado. |
| `caras/caras_nuevas.png` | `Eyes_Scared` (pupila que tiembla) y `Eyes_Dazed` (espirales que giran). |
| `herramientas/` | Scripts que generan todo (Python; no tocan `.rml`). |

## Capas nuevas (todas ocultas en reposo)

- **Pelo erizado:** `Bristle_Head` (detrás de la cabeza, 6 mechones) y `Bristle_Body` (hombros y ancas).
- **Mojado:**
  - `Wet_Head_Hang` y `Wet_Body_Hang`: mechones que cuelgan, detrás;
  - `Wet_Head` y `Wet_Body`: brillos de agua más las gotas `Drop_1…11`;
  - `Puddle`: el charco.
- **Chapuzón:** `Splash` (lámina de agua sobre la cabeza + `Splash_drop_1…8`).
- **Hollín:** `Soot_Head`, `Singed` (rizos chamuscados), `Soot_Ear_L/R`, `Soot_Body`, `Soot_Leg_L/R`, `Soot_Paw_L/R` y `Soot_Tail` (punta quemada). Cada mancha va dentro de su pieza y no se sale del contorno.
- **Efectos:**
  - en `Tail_Tip`: `Steam_1…3`, `Smoke_Tail_1/2` y `Spark`;
  - en la cabeza: `Smoke_Head_1/2`;
  - en `FX`: `Dust_1…3`, `Soot_Puff_1/2`, `Fleck_1…10` y `Speed_1…3`.
- **Carrera:** `Run` (`Run_A`, `Run_B`), detrás de la cabeza, y `Run_Front` (`Run_A_arm`, `Run_B_arm`), delante.

## Compatibilidad con Rive

- Sin `filter`, máscaras, `clipPath`, `skew`, degradados, imágenes, `style=` ni `stroke-opacity`.
- La transparencia va con `opacity` de grupo y `fill-opacity`.
- Los trazos usan `stroke` con `stroke-linecap` / `stroke-linejoin` redondos, como las bocas de la v2.

## Colores nuevos

| Uso | Colores |
|---|---|
| Agua | `#3D74D6` · `#6FA6F2` · `#BFDCFF` |
| Hollín | `#262A3D` · `#3B4058`, con opacidad 0,4–0,6 |
| Vapor | `#F2F6FF` · `#D3DDF4` |
| Humo | `#8E9BC4` · `#5E6A92` |
| Chispa | `#FFD27A` · `#FF9F43` |
| Polvo | `#B9C5EA` · `#9DACD9`, contorno `#5D6EA6` |

La llama de la cola es la de siempre, con sus colores enlazados a la paleta.

## Cómo se hizo

Todo se generó con código, en vectores y con la paleta del calco:
- **Carrera:** se calcó el cuerpo de la pose 02 de la hoja aprobada. La cabeza y la cola son las oficiales.
- **Capas:** dibujadas sobre el contorno real de cada pieza.
- **Vistas previas:** `rsvg-convert`.

No se abrieron Inkscape, Krita ni Rive.
