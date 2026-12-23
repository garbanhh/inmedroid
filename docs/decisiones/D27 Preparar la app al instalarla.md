---
tipo: decision
tags: [decision, rendimiento]
resumen: "La lista de código que Android prepara lleva reglas generales y viaja con la actualización"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D27 · Preparar la app al instalarla

**Decisión:** `baseline-prof.txt` lleva reglas generales en vez de una lista de funciones, y cada versión publica al lado del `.apk` un `.dm` para que Android deje la app preparada al actualizar.

## Por qué
Android no traduce una app al lenguaje del procesador al instalarla: lo hace poco a poco, según se usa, o de noche mientras carga. Mientras tanto va a tirones. Con una lista se le dice qué preparar.

Había dos fallos, y no se veían:
1. **La lista estaba caducada.** Se sacaba de la app ya reducida por R8, que cambia y junta nombres. Al volver a compilar, muchos ya no existían. Lo que no está en la lista va lento, y en cada versión faltaba más.
2. **Llegaba tarde.** La app entrega su lista a Android unos segundos después de abrirse, pero Android la usa cuando le parece, normalmente esa noche.

## Qué se descartó
- **Renovar la lista en cada versión:** se olvida, y el problema de los nombres sigue.
- **Prepararlo todo, también lo que casi no se usa:** ocupa más y no se nota.
- **Pedirle a Android que lo haga ya:** una app no puede; solo desde un ordenador.

## Cómo se hizo
- Reglas con comodines: todo lo de `app.cartucho` y las piezas de Compose que dibujan.
- El `.dm` lo fabrica la misma compilación. `publicar.sh` lo copia y apunta su comprobación en `version.txt`. Al instalar se le da a Android junto con el `.apk`.
- Si no llega o llega mal, se instala sin él. Si Android lo rechaza, la app lo vuelve a intentar sola sin él.

Los números están en [[Rendimiento]]; el recorrido, en [[Actualizaciones]].

## Consecuencias
- El `.dm` solo vale para el `.apk` de su misma compilación.
- Empieza a notarse al actualizar **desde** la 0.13: las anteriores no saben descargarlo.
