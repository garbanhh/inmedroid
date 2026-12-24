---
tipo: decision
tags: [decision, emuladores]
resumen: "Solo se dice que una partida está guardada cuando el archivo está entero en el disco, y no se pisa ninguna"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D42 · Una partida no está guardada hasta que lo está

**Decisión:** la app solo dice «Partida guardada» cuando el archivo está entero en el disco. Si no puede, lo dice, conserva la anterior y no deja salir sin avisar. Ninguna partida se escribe encima de otra que no se haya elegido.

## Por qué
Con la memoria llena, la [[v0.20 Cada juego con sus ajustes]] decía que había guardado y no era verdad. Una consola portátil con juegos de varios gigas se llena a menudo, y perder horas de partida es lo peor que puede hacer esta app.

## Cómo quedó
- **Escribir** (`writeState`): en un archivo aparte, se obliga a Android a pasarlo al disco, se comprueba el tamaño y se cambia por el bueno. Si algo falla, da error.
- **Salir por el menú:** guarda primero. Si no puede, se queda en el juego y avisa. A la segunda sale igual, porque es lo que se ha pedido.
- **Salir con el botón de inicio:** Android no espera, así que se escribe por detrás. El launcher aguarda hasta 30 segundos y cuenta cómo ha ido.
- **Una automática que no se puede abrir** pasa a un hueco libre. Si están los cuatro llenos, a uno de los de reserva, del 5 al 9, que solo se ven en «Cargar partida» cuando existen.
- **Dos juegos con el mismo nombre de archivo:** el nombre se lo queda aquel al que se jugó el último. El otro guarda con el nombre de su carpeta, `disco [Pelea]`, y queda apuntado para siempre. Dos copias idénticas siguen compartiendo.

## Qué se descartó
- **Usar la dirección completa del juego como nombre de su partida.** Al mover un juego de carpeta, o volver a descargarlo, se quedaría sin partida. Por eso solo se separan los que chocan.
- **Un quinto hueco para todo el mundo.** Cuatro bastan; los de reserva son para no perder nada, no para usarlos.
- **Avisar solo cuando quede poco sitio.** El aviso llegaría antes de tiempo o tarde. Lo que importa es si esta partida se ha guardado.
- **Impedir salir del todo.** Si la memoria está llena no habría forma de salir del juego.

## Dónde está
`States.kt` escribe, lee y pone los nombres; `PlayActivity.kt` decide cuándo; `App.back2front` cuenta el resultado. Ver [[Partida]].
