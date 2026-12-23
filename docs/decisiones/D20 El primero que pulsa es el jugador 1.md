---
tipo: decision
tags: [decision, emuladores]
resumen: "El número de mando de Android ya no decide el jugador"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D20 · El primero que pulsa es el jugador 1

**Decisión:** el primer mando que aprieta algo es el jugador 1, el siguiente el 2, hasta cuatro.

## Por qué
Android numera los mandos como quiere: el de la propia consola puede ser el 2, por ejemplo al reconectarse. Los juegos de un jugador solo escuchan al primero, y no respondía ningún botón.

## Qué se descartó
- **Que todos los mandos sean el jugador 1:** se perdería jugar a dos.
- **Un ajuste para elegirlo:** nadie sabría que lo tiene que tocar.

## Cómo se hizo
`Pads.kt`, con sus pruebas. El detalle, en [[Mandos]].

## Consecuencias
Para jugar a dos, el jugador 1 tiene que pulsar primero.
