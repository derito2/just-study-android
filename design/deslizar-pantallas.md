# Ficha: cambiar de pantalla deslizando de lado

Petición del dueño (2026-12-22): además de tocar el icono, poder pasar de una pantalla a otra deslizando de lado, solo entre los cinco iconos de la barra, con una transición fluida y la burbuja moviéndose sola.

## 1 · Qué hace

- **Dedo hacia la izquierda:** la pantalla del icono de la derecha. **Hacia la derecha:** la de la izquierda.
- **El orden es el de la barra en ese momento.** Si el dueño cambia un icono en la media luna, cambia también aquí.
- **Las dos pantallas van juntas, pegadas, y siguen al dedo.** No hay fundido ni salto.
- **La burbuja y su muesca van con el dedo:** con la pantalla a medias, la burbuja está a medio camino entre los dos iconos. Se puede volver atrás sin soltar.
- **Una pantalla por gesto,** por muy rápido que sea.
- **En los extremos** (la primera y la última) no da la vuelta: la pantalla cede un poco, hasta 48 dp, y vuelve.
- Tocar un icono sigue exactamente como hoy.

## 2 · Movimiento

- Empieza cuando el gesto es claramente horizontal: pasa el `touchSlop` y avanza más de lado que en vertical. Una vez que la lista se mueve en vertical, ese gesto ya no cambia de pantalla.
- **Al soltar:** pasa a la otra si se arrastró más del 35 % del ancho o si el dedo iba a más de 500 dp/s en esa dirección. Si no, vuelve.
- Termina con un muelle sin rebote (amortiguación 1, rigidez 400) que hereda la velocidad del dedo. Se puede coger otra vez a mitad de camino.
- El icono nuevo sube a la burbuja y el de antes baja según avanza el dedo. Al llegar, el nuevo hace su pop de siempre, una vez.
- Con *Quitar animaciones*: sigue al dedo y al soltar salta a su sitio.
- El teléfono no vibra.

## 3 · Cuándo no

- **Fuera de los cinco:** si la pantalla abierta no está en la barra (por ejemplo Grammar desde la media luna), o es Settings o Quiz Guide, no hay deslizamiento.
- **Pantallas sin barra:** la sesión, la pregunta del Quiz y las interiores.
- Con el teclado, la media luna, una hoja o un diálogo abiertos.
- **Lo que ya se mueve de lado manda:** los filtros de Grammar y Music y las sugerencias de Teacher. Un gesto que empieza ahí nunca cambia de pantalla, tampoco al llegar a su final.
- Ordenar mazos en Flashcards y mantener pulsado un texto en Reader siguen igual.

### Games, si está entre los cinco

- **Se puede entrar deslizando,** desde cualquiera de sus dos vecinos.
- **No se puede salir deslizando.** Solo con su salida de hoy (la pausa y sus botones), que vuelve a la pantalla desde la que se entró. Dentro de Games no hay ningún gesto de lado para cambiar de pantalla, tampoco en la pausa ni en el resumen.
- Mientras se desliza se ve solo su fondo de apertura. **La partida, el sonido y la escena empiezan cuando el cambio se completa,** con su apertura de siempre. Si el dedo vuelve atrás, no ha empezado nada.
- La barra se queda durante el gesto, con la burbuja yendo hacia Games, y desaparece al completarse, como hoy al tocar su icono. Al salir, la burbuja está en la pantalla a la que se vuelve.

## 4 · Qué no puede romper

- **Cada pantalla está como se dejó** (D022-4): su posición, un documento abierto en Reader, el chat de Teacher.
- **Un deslizamiento a medias que vuelve no cambia nada:** no vuelve a leer datos, no para el audio, no cierra nada. Lo que hoy ocurre al salir de una pantalla (pausar Listening Lab, quitar Settings) ocurre solo cuando el cambio se completa.
- La pantalla vecina se dibuja solo durante el gesto o justo antes; las otras tres no se mantienen vivas. Mientras se ve a medias no recibe toques ni la lee TalkBack.
- La cabecera borrosa va con su pantalla. La barra no se mueve.
- TalkBack no necesita este gesto: los iconos siguen ahí.
- Atrás del teléfono, igual que hoy.
