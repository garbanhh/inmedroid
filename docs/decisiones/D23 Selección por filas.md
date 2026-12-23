---
tipo: decision
tags: [decision, tecnica]
resumen: "La marca se mueve por filas propias y no con el foco de Android"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D23 · Selección por filas

**Decisión:** cada pantalla se describe como filas de identificadores (`rows()`), y la cruceta mueve `sel` por ellas.

## Por qué
El foco de Android decide solo a dónde salta, y en cuadrículas y paneles acaba donde nadie espera. Además se pierde al tocar la pantalla. Con filas propias, el recorrido es siempre el mismo y se puede probar.

## Consecuencias
- Cada elemento necesita un identificador, y aparecer en `rows()` y en la pantalla.
- Con listas de miles de juegos, las filas y las posiciones hay que guardarlas y no recalcularlas en cada pulsación: [[Rendimiento]].
