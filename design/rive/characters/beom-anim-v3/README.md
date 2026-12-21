# Beom (calco fiel, piezas completas) · idle 03 → salto feliz 02

Beom es el de tu imagen original de 10 poses. Su dibujo no cambia: cada pieza es un calco vectorial con curvas suaves del PNG original, ampliado ×5.

## Archivos
- `beom_idle_feliz.riv`: el archivo para la app.
- `rive/`: el proyecto fuente.
  En tu cuenta está en Personal Files › beom-idle-feliz: https://editor.rive.app/file/beom-idle-feliz/2808077
- `vectorcraft/beom_piezas.vectorcraft`: todas las piezas, con nombre y punto de giro (`data-pivot`). `beom_capas.svg` es lo que se exporta a Rive.
- `referencia/`: tus poses originales.
- `preview/`: el GIF y el MP4, grabados del .riv.
- `tools/`: los scripts. `complete03.py` y `complete02.py` cortan las piezas, `build_v6.sh` arma todo y `anim5.py` define las animaciones; `sprite_hand.py` hizo el sprite de borrador. Las rutas de entrada apuntan a la carpeta temporal de la sesión.

## Piezas: completas e independientes
- **Pose 03 (sentado):** cola, torso con cuello y panza, muslos, pies, brazos con su pata, orejas, cabeza, y la cara aparte: ojos, nariz y boca.
- **Pose 02 (salto):** pierna de apoyo, torso, rodilla y pie levantados, puño, brazo levantado, orejas, cabeza con su cara aparte, y los «!».
- **Sin huecos al mover:** lo que una pieza tapa también está dibujado, con los colores de Beom. Debajo del brazo hay torso con rayas y contorno, la base de las orejas sigue bajo la cabeza y la base de la cola sigue tras el muslo.
- **Corte por el contorno:** el puño y la pata levantada se cortan por su propio contorno, no en línea recta.

## Animación `happy` (≈2 s): todo con rig, sin cuadros
Es la animación del sprite dibujado, hecha en Rive con huesos, nodos y keyframes.
1. **Se agacha y cambia la cara.** Los ojos se aplastan con la escala hasta cerrarse y aparecen los arcos felices (`HappyEyeL03`, `HappyEyeR03`). La sonrisa (`Mouth03`) da paso a la risa (`HappyMouth03`), que se abre escalando desde el labio.
2. **Se estira y despega.** Sale polvo (`DustUpL`, `DustUpR`), que se mueve, escala y se desvanece. Cambia a la pose 02.
3. **En el aire:** saluda, mueve el puño y patea. Las orejas siguen con retraso y salen los «!».
4. **Aterriza** en la pose 03 todavía riendo, con polvo (`DustDownL`, `DustDownR`). Se aplasta y rebota, luego cierra la boca y abre los ojos con un pequeño rebote.
- En `idle` además parpadea.

## Sprite (borrador)
- `sprite/beom_idle_a_feliz_sprite_8x6.png`: 48 cuadros de 360×522, con fondo transparente. Se leen de izquierda a derecha y de arriba abajo.
- Cuadro 0: sentado. Después: se agacha, salta a la pose feliz, saluda en el aire, aterriza y vuelve a sentarse.
- `sprite/beom_idle_a_feliz_sprite_24fps.mp4`: la muestra a 24 fps. `sprite/sprite.json` tiene las medidas.
- Los cuadros se graban del rig de Rive, así que en cada uno Beom es el calco de tu dibujo.

## State machine `Beom`
- Capa `Body`: `idle` (respira y mueve cabeza y orejas). El trigger `happy` del ViewModel `Beom` lo lleva a `happy`, y al terminar vuelve solo a `idle`.
- Capa `Tail`: la cola se balancea todo el tiempo.

## Sprite con dibujo a mano (borrador 2, ya pasado al rig)
- `sprite_dibujado/beom_idle_a_feliz_dibujado_8x6.png`: 48 cuadros de 360×522, transparente. `sprite_dibujado/beom_idle_a_feliz_dibujado_24fps.mp4`: la muestra.
- **Dibujado a mano cuadro por cuadro**, en sus colores:
  - Antes de saltar, los ojos se entrecierran hasta convertirse en los arcos felices de la pose 02. La sonrisa se abre en la risa: labio en «w», interior morado `#7A387C` y lengua rosa `#F59ED4`.
  - Al aterrizar pasa lo contrario, y abre los ojos con un pequeño rebote.
  - Al despegar y al aterrizar salen nubes de polvo, en el blanco de su pelaje con el azul del borde de las orejas.
- El cuerpo, las rayas y los colores son el calco de tu dibujo. Lo nuevo es solo la cara intermedia y el polvo. Los vectores de la cara están en `sprite_dibujado/beom_con_cara_dibujada.svg`, dentro de los grupos `HappyEyeL03`, `HappyEyeR03` y `HappyMouth03`.
