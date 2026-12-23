---
tipo: decision
tags: [decision, proceso]
resumen: "Todo se documenta en notas .md enlazadas al estilo de Obsidian, dentro del repositorio"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D24 · Documentar en docs con enlaces

**Decisión:** una carpeta `docs` con una nota por tema, enlazadas entre sí. Ningún cambio está terminado sin apuntarlo.

## Por qué
La app ha pasado de una idea a 5.000 líneas en dos días, con muchas decisiones que el código no cuenta. Cuando crezca, o cuando la toque otra persona, hará falta saber por qué cada cosa es como es.

## Qué se descartó
- **Un documento único:** con este tamaño ya no se encuentra nada.
- **Una wiki aparte:** se separa del código y se queda vieja.
- **Solo comentarios en el código:** cuentan el cómo, no el camino.

## Cómo se hizo
Las normas están en [[Cómo documentar]], y `herramientas/notas.js` comprueba los enlaces.

## Consecuencias
Se publica con el código, así que no lleva nada personal. En GitHub se lee bien, pero los enlaces entre corchetes solo funcionan en Obsidian.
