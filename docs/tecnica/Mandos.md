---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Cómo llegan los botones a los menús y a los juegos, y por qué falló hasta la 0.12"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Mandos

## En los menús
`MainActivity` recoge las teclas en `dispatchKeyEventPreIme`, antes que Android. Si no, la primera pulsación de la cruceta después de tocar la pantalla se pierde, porque el sistema la gasta en salir del modo táctil.

## En los juegos
**El primer mando que pulsa algo es el jugador 1**, el siguiente el 2, y así hasta cuatro (`Pads.kt`). → [[D20 El primero que pulsa es el jugador 1]]

- En las portátiles de un solo jugador (Game Boy, DS, PSP…), cualquier mando vale.
- Los botones que forman parte de la consola son un solo mando, aunque Android los reparta en varios.
- Los teclados y botones sueltos son siempre del jugador 1.
- Una palanca que tiembla sin que nadie la toque no cuenta como pulsar.
- En consolas sin palanca, la palanca hace de cruceta.
- Dolphin no escucha hasta que se le «conecta» un mando de un tipo concreto (`setControllerType`).

## El fallo de la 0.11
En la consola real no respondía ningún botón dentro de los juegos: PSP, Game Boy, GameCube, Wii y DS. En el ordenador sí.

- **Causa:** se usaba el número de mando de Android menos uno como número de jugador. En la consola real, el mando propio era el 2, así que el juego lo tomaba por el segundo jugador.
- **Por qué no se vio antes:** la consola virtual siempre le daba el 1.
- **Cómo se reprodujo:** con dos mandos virtuales a la vez, dejando quieto el primero. Ver [[Pruebas]].
