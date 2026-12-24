---
tipo: decision
tags: [decision, partidas]
resumen: "Se cuentan las imágenes que dibuja el juego, no el reloj: con el menú abierto o la consola dormida no suma"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D56 · El tiempo de juego

**Decisión:** la ficha de cada juego dice cuánto se ha jugado. Solo cuenta el tiempo en el que el juego está dibujando imágenes.

## Cómo se cuenta
- Cada vez que el juego dibuja una imagen se suma lo que ha pasado desde la anterior, si no llega a un segundo. Con el menú abierto, la pantalla apagada u otra app delante no hay imágenes, así que no suma. Un juego que va a tirones sí cuenta.
- Mientras se optimiza tampoco cuenta: no está jugando nadie. → [[Optimizar un juego]]
- Se apunta en `partida.txt` cada minuto y al salir. Si la consola se queda sin batería, se pierde un minuto como mucho.
- El launcher lo suma a lo del juego al volver. Recuerda qué partida contó y hasta dónde: volver dos veces a la misma no suma dos veces.

## Qué se enseña
- En el Clásico, «2 h 15 min de juego»; en «Con detalle», un dato llamado «Tiempo». Con menos de un minuto no sale.
- **No dice «en total».** De lo que se jugó antes de la [[v0.25 Todo o nada]] solo se sabe cuántas veces y cuándo fue la última.

## Qué se descartó
- **La hora de entrar menos la de salir.** Una consola guardada en el bolsillo con el juego abierto sumaría la noche entera.
- **Apuntarlo solo al salir.** Es justo lo que falla cuando Android cierra el juego o se acaba la batería.
- **Calcular lo de antes a partir de las veces jugadas.** Sería inventárselo.

Está en `Plays.kt`. Va en la copia de seguridad; al recuperarla se queda el número más alto de los dos, sin sumarlos: [[D49 La copia de seguridad en la tarjeta]].
