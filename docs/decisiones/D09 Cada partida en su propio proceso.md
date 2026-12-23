---
tipo: decision
tags: [decision, emuladores]
resumen: "El juego se ejecuta aparte del launcher y estrena proceso cada vez"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D09 · Cada partida en su propio proceso

**Decisión:** la partida va en el proceso `:game`, que se cierra del todo al salir.

## Por qué
- Si un núcleo se cierra de golpe, el launcher sigue vivo y puede contarlo.
- Los núcleos no siempre limpian bien al cerrarse. Así, un juego no hereda nada del anterior.

## Consecuencias
Los dos procesos no comparten memoria. Se hablan con un archivo pequeño, y al volver a jugar se espera a que el anterior termine de guardar. Abrir un juego tarda un poco más.
