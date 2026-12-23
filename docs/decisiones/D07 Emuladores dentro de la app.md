---
tipo: decision
tags: [decision, emuladores]
resumen: "Todos los emuladores son núcleos dentro de la app; ninguno se instala aparte"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D07 · Emuladores dentro de la app

**Decisión:** los 18 van dentro, invisibles para Android.

## Por qué
Se pidió que no salieran en el menú de Android, que solo se abrieran desde la app y que no se mezclaran con los que alguien instale por su cuenta. Android no deja esconder una app instalada: la única manera es que no sea una app.

## Qué se descartó
**La mejor app independiente para cada consola**, que fue el plan de la 0.4. Algunas tienen más ajustes, pero cada una trae su menú, sus preguntas la primera vez y su sitio para las partidas.

## Consecuencias
- Un solo menú de juego y ninguna instalación.
- Menos ajustes avanzados que en las apps completas. Se acepta.
- Hubo que escribir el [[Puente]].
- No se vuelve a proponer una app aparte por ser «algo mejor».
- Al desinstalar la app se borran las partidas.
