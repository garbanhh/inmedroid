---
tipo: decision
tags: [decision, emuladores]
resumen: "Lo que se cambia jugando vale solo para ese juego, si no se dice otra cosa"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D40 · Cada juego con sus ajustes

**Decisión:** los ajustes que se cambian con un juego abierto valen **solo para ese juego**. Con Y se pasa a cambiarlos para todos los de la consola.

Cambia una parte de [[D28 Ajustes por pestañas]], donde era al revés.

## Por qué
Se pidió después de usarlo en la consola real: al cambiar algo en un juego, lo notaban los demás, y no se esperaba. Cada juego necesita lo suyo. A uno le va bien más definición, y otro con esa misma se vuelve lento.

En la D28 se pensó que lo normal sería querer lo mismo en toda la consola. Eso vale para gustos, como el filtro, pero no para lo que cambia la velocidad. Y equivocarse sale más caro así: un cambio que se queda corto se repite en otro juego, pero uno que se extiende sin querer estropea juegos que iban bien, y no se sabe por qué.

## Cómo queda
- **Abajo, junto a Y, dice para quién es el cambio:** «PARA: ESTE JUEGO» o «PARA: TODOS». Antes ponía «SOLO ESTE JUEGO», que al lado de «DE FÁBRICA» o «ELEGIR» parecía lo que iba a hacer el botón.
- **Cada vez que se abre un juego se empieza en «este juego».** Solo se mantiene «todos» si el juego se reabre solo para aplicar un ajuste.
- **Cada ajuste cambiado dice de dónde viene:** «Solo en este juego» o «Puesto en todos los juegos».
- **«Volver a lo de fábrica» deja como venía solo ese juego,** aunque la consola tenga otra cosa elegida para todos.
- **La BIOS se activa para toda la consola,** aunque se instale desde un juego: es de la consola y no del juego.
- **Desde el launcher, sin juego abierto, los cambios son para todos.** Ahí no hay un juego al que ponérselos.

Lo elegido antes de la 0.20 no se toca: lo que estaba puesto para todos sigue así.

## Qué se descartó
- **Pasar lo antiguo al juego en el que se cambió.** No se apuntaba en cuál fue.
- **Borrar lo antiguo al actualizar.** Quitaría cambios hechos a propósito.
- **Preguntar cada vez para quién es el cambio.** Son muchos pasos para ir probando valores.
- **Que unos ajustes sean de cada juego y otros de toda la consola, según cuál sea.** Habría que recordar cuáles. Con una sola regla se sabe siempre. Quedan aparte los cuatro que ya eran siempre de cada juego, como el tipo de mando.
- **Que al pasar a «todos» se copie lo que ya tenía el juego.** Pulsar Y para mirar cambiaría los demás juegos sin avisar. Para pasar un valor a todos, se elige otra vez con «todos» puesto.

## Dónde está
`Choices.kt`: `alone` empieza valiendo que sí, y `clear` apunta lo de fábrica en el juego cuando la consola tiene otra cosa. `Board.put` es lo que usa la BIOS. Al reabrirse, el aviso `repetir todos` conserva la elección.
