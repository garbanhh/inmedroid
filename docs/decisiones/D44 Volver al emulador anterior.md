---
tipo: decision
tags: [decision, emuladores]
resumen: "Al actualizar un emulador se guarda el que había, para poder volver a él si el nuevo falla"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D44 · Volver al emulador anterior

**Decisión:** al actualizar un emulador se guarda el que había. En su pantalla sale un botón con la fecha, «Poner la del 22/12/2026», que cambia uno por otro. Pulsándolo otra vez se vuelve al nuevo.

## Por qué
Libretro publica sus emuladores cada día, recién hechos y sin probar uno a uno. Si uno salía mal, no había vuelta atrás hasta que lo arreglaran.

## Cómo quedó
- Se guarda **una** versión anterior de cada uno, junto a la buena y acabada en `.antes`.
- El que se ha quitado no se vuelve a ofrecer. Cuando salga otro distinto, sí.
- Dos versiones con el mismo código de control son la misma, aunque cambie la fecha. Así no se descarga dos veces lo mismo ni se pierde la anterior de verdad.
- Si un juego se cierra solo y hay una anterior, el aviso lo recuerda.

## Qué se descartó
- **Guardar varias.** Los emuladores ocupan unos 245 MB, y FinalBurn Neo él solo 80.
- **Volver atrás sola.** Un juego puede cerrarse por muchas razones, y cambiar el emulador afecta a todos los de esa consola.
- **Fijar una versión probada para todos.** Habría que mantener un servidor propio, y los arreglos tardarían en llegar.

Ver [[Emuladores]].
