---
tipo: decision
tags: [decision]
resumen: "La app se llama Inmedroid, pero por dentro sigue siendo app.cartucho"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D13 · Nombre nuevo, identificador de siempre

**Decisión:** se cambia el nombre que se ve y se conserva `app.cartucho`.

## Por qué
Android reconoce una app por su identificador y su firma. Con otro identificador sería otra app: habría que instalarla aparte y se perderían partidas, favoritos y carátulas.

## Consecuencias
En el código se ve `cartucho` por todas partes, y es normal. **No se cambia nunca.**
