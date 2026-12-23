# Ficha: la cabecera con contenido borroso detrás

Decisión del dueño (2026-12-21). Referencia: la app del clima de su teléfono. Boceto: el teléfono de arriba en `qa/inbox/cabecera/prototipo.html` (se abre en el navegador). **De ese archivo solo vale la cabecera:** los estilos de botón están sin decidir y no se copian.

## 1 · Qué cambia

- El título y ☰ siguen fijos arriba, como hoy.
- **El contenido ya no se corta bajo la cabecera:** pasa por detrás de ella, hasta debajo de la barra de estado, y se ve **cada vez más borroso y más tenue** cuanto más arriba está. No hay línea de corte.
- **El título no se encoge al bajar:** se queda a 28 sp, con su coreano al lado.
- Parada arriba del todo, cada pantalla se ve igual que hoy.

## 2 · Qué no cambia

- ☰, la flecha y los demás iconos: mismo dibujo, tamaño, color y sitio. **Sin círculo ni fondo.**
- Los botones.
- El subtítulo de las pantallas de Beta se sigue plegando al bajar, como hoy; el título se queda grande.
- Teacher con el teclado abierto: el título pequeño, como hoy, para dejar sitio.
- Las barras pequeñas (`SmallBar`: sesión de tarjetas, Quiz, Results, Licenses), Games y las hojas.

## 3 · Dónde

En todas las pantallas que usan `JsTopBar`: Dashboard, Library, Flashcards, Quiz, Teacher, Grammar, Calendar, Settings, Quiz Guide, All vocabulary, las seis de Beta y sus pantallas interiores.

**Si hay algo fijo bajo el título** (los filtros y el buscador de Grammar, los periodos de My Mistakes, los controles de la canción), sigue fijo y el contenido pasa también por detrás: la zona borrosa llega hasta el final de lo fijo. Lo fijo se ve siempre nítido.

## 4 · Medidas

`Z` = zona de la cabecera: barra de estado + fila de 64 dp (+ lo fijo de debajo, si hay) + 16 dp.

| Altura dentro de `Z` | Desenfoque | Velo del color del fondo |
|---|---|---|
| 0 % (arriba) | 14 dp | 74 % |
| 45 % | 9 dp | 74 % |
| 60 % | 5 dp | 58 % |
| 72 % | 3 dp | 44 % |
| 86 % | 1 dp | 22 % |
| 100 % | 0 | 0 % |

- El velo es `background`, en claro y en oscuro. Es lo que hace que el título se lea siempre.
- El título, su coreano y los iconos van encima, nítidos.
- Va unido al dedo: no hay animación propia, así que con *Quitar animaciones* queda igual.

## 5 · Cómo

- **Compose 1.13 trae el desenfoque progresivo** (`BlurRadiusSpec.verticalGradient` con `BlurStop`), desde Android 13. El proyecto está en la BOM 2026.09.00; hace falta la **2026.11.01**, que pide compileSdk 37.1 o más (ya está en 37.2). Sin librerías de fuera.
- El desenfoque va en **el contenedor que se desplaza**, no en la cabecera: `Modifier.blur` desenfoca lo que ese contenedor dibuja. La cabecera se dibuja encima, como hermana.
- El contenido ocupa toda la altura, con `contentPadding` arriba igual a la zona fija, para que en reposo quede donde hoy.
- Un solo componente que junte cabecera, zona fija y contenido, usado por todas las pantallas: nada de copiar el efecto en cada una.
- Los radios son fijos, así que no hay que recomponer al desplazar.
- En Android 12 (`minSdk` 31) no hay desenfoque progresivo: queda solo el velo.
