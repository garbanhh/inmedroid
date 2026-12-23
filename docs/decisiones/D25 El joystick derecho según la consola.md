---
tipo: decision
tags: [decision, emuladores]
resumen: "Cada consola dice qué hace el joystick derecho; en las que no lo tenían, no aprieta nada"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D25 · El joystick derecho, según la consola

**Decisión:** el joystick derecho hace lo que hacía en la consola de verdad. Si no lo tenía, no hace nada. La excepción es PSP, donde mueve la cámara.

## Por qué
En PSP, para mirar hacia arriba había que pulsar un botón, y el joystick derecho no servía. La PSP tenía una sola palanca, y casi todos sus juegos mueven la cámara con △ ✕ □ ○. PPSSPP recibe el joystick derecho, pero casi ningún juego lo mira.

A la vez, en una consola sin joystick derecho sería peor que apretase botones por sorpresa.

## Qué se descartó
- **Que aprete los botones en todas:** en Super Nintendo o Game Boy, rozarlo sería saltar o disparar.
- **Que no haga nada en PSP:** es lo que había, y se pidió cambiarlo.
- **Una pantalla para asignar cada botón:** demasiado para lo que hace falta. Basta una opción con dos o tres valores.
- **Ponerlo de cruceta en PSP:** en algunos juegos la cámara va ahí, así que queda como opción y no de fábrica.

## Cómo se hizo
Una lista por consola (`Core.right`) y una sola función que la aplica. El detalle y la tabla están en [[Mandos]].

## Consecuencias
- Un juego de PSP que use △ ✕ □ ○ para atacar atacará al mover el joystick. Se cambia en su menú, y solo para ese juego.
- Una consola nueva empieza con «nada» mientras no se diga otra cosa.
