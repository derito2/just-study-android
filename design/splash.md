# Ficha: pantallas de carga (Beom y Deung)

Siete animaciones aprobadas por el dueño (0.21.5). Sustituyen a las 12 escenas anteriores (fases 10, 19A-5 y 19B), que siguen en el historial de git.

## 1 · Escenas

Un archivo por escena, `app/src/main/assets/splash/<escena>.riv`, con el dibujo claro y el oscuro dentro.

| Escena | Dura |
|---|---|
| `1_acecho` | 2317 ms |
| `2_pelota` | 2783 ms |
| `3_carrera` | 2367 ms |
| `4_te_huele` | 2900 ms |
| `5_pinata` | 2583 ms |
| `6_cohete` | 2300 ms |
| `7_foto` | 2283 ms |

- Lienzo 411 × 905, 60 cuadros por segundo (`quantize`: una pantalla de 120 Hz no inventa intermedios). Se ve una vez y se queda en el último cuadro.
- Artboard con el nombre del archivo; máquina de estados `Splash`; ViewModel `Splash` con las instancias `Claro` y `Oscuro`.
- El título («Just Study Korean», «by DERO») va dibujado dentro de la escena, como trazos: sin fuentes en el `.riv`.
- Sin imágenes ni scripts.

## 2 · En la app (`ui/splash/Splash.kt`)

- Una al azar cada vez que se abre la app, encima de ella. Al terminar, 200 ms de fundido.
- **Fondo** según el tema de la app, también mientras carga: claro `#FFFFFF`, oscuro `#1E203B`. Android guarda el tema elegido, así que la ventana sale ya con ese color aunque el sistema use el otro.
- **Un toque** la cierra en cualquier momento.
- **Quitar animaciones:** el último cuadro quieto durante 1,7 s.
- **Encaje:** `Fit.Cover`, centrado. El título de `7_foto` acaba a 62 unidades del borde de abajo: en pantallas más anchas que 0,51 (9:16, o el teléfono de lado) o más estrechas que 0,41 se usa `Fit.Contain` sobre el fondo liso, para no cortarlo.
- **Si Rive no arranca o ninguna escena carga en 2 s:** el fondo y el título quieto en Compose, 1,7 s. Claro: `#0047A0` y `#5C7299`; oscuro: `#FFFFFF` y `#BFD9FF`.
- **TalkBack:** «Just Study Korean, by DERO».
- La entrada de los KPIs espera a que se vaya (`splashCovers`). Los datos del Dashboard y la pantalla vecina esperan al último cuadro de la escena (`splashPlays`): dibujarlos antes la paraba.

## 3 · Pruebas

- JVM: están las 7, se va sola sin Rive, el toque la cierra, *Quitar animaciones*; capturas del título en claro y oscuro.
- OPPO (`RiveSplashTest`): cargan las 7 con los colores de los dos temas y una rota se salta.
- En las compilaciones de prueba (debug, StudyQA y `.benchmark`; nunca en la release): `--es splash_scene 2_pelota` abre esa escena.
