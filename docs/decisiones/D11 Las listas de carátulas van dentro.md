---
tipo: decision
tags: [decision, caratulas]
resumen: "Los nombres de todas las carátulas viajan con la app y se renuevan una vez al mes"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D11 · Las listas de carátulas van dentro

**Decisión:** las listas van en `assets/listas`.

## Por qué
Para saber qué carátula corresponde a un juego hace falta la lista completa de su consola. GitHub solo deja pedir unas pocas por hora: con el cupo gastado, Zelda salía sin ninguna. Ponerlas dentro sumó solo 1,5 MB.

## Consecuencias
- Funciona desde el primer momento, incluso con el cupo agotado: en una prueba desde cero, 25 de 27 en 6 segundos.
- Se renuevan solas cada 30 días si se puede.
- De vez en cuando conviene actualizar las de dentro con `herramientas/listas.sh` y cambiar la fecha `LISTED`.
