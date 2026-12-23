---
tipo: decision
tags: [decision, juegos]
resumen: "El buscador encuentra un juego por sus palabras, aunque no estén seguidas ni escritas igual"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D39 · Se busca por palabras

**Decisión:** el buscador no pide el nombre tal cual. Vale con que el juego lleve las palabras escritas, en cualquier orden.

## Por qué
«Pokemon Esmeralda» no encontraba nada, aunque el juego estaba en la lista de Game Boy Advance: el archivo se llama «Pokemon - Edicion Esmeralda», y se buscaba lo escrito todo seguido. No era cosa de Telegram: la app busca en su propia lista.

Con 1.500 juegos al azar de una biblioteca de verdad, escritos sin guiones ni palabras como «Edición», antes salían **524**. Ahora, **1.497**. Los tres que faltan se llaman con una sola letra.

## Qué vale
- **El principio de cada palabra:** «poke esm».
- **Junto o separado:** «Megaman» y «Mega Man», «Spiderman» y «Spider-Man», «FIFA98» y «FIFA 98».
- **Los números en cifras o romanos:** «Final Fantasy 7» y «Final Fantasy VII».
- **Con palabras de más** que mucha gente pone o quita: «the», «de», «edición», «versión»…

## En qué orden salen
1. Los que empiezan igual que lo escrito.
2. Los que empiezan por la primera palabra y llevan las demás. Primero los nombres cortos, que son los que menos cosas de más llevan: «Final Fantasy VII» antes que «Final Fantasy - Legend of the 7th King».
3. Los que lo llevan seguido, más adelante.
4. Los que llevan las palabras repartidas.
5. Los que las llevan en medio de otras: «onic» en «Sonic».

Lo hace `Sought`, en `Names.kt`. Lo usa también el buscador de carátulas por nombre.

## La lista de resultados
- **El nombre ocupa dos líneas.** Antes se cortaba en «Pokemon - Edi…», y todos parecían el mismo.
- **Salen hasta 200**, no 30. Se dejaba de mirar en el juego 30 sin decirlo.

## Qué se descartó
- **Perdonar las faltas de ortografía.** Con 60.000 juegos, casi cualquier palabra se parece a otra y la lista se llena de lo que no es.
- **Traducir:** «Esmeralda» no encuentra «Emerald». Haría falta una lista de traducciones de cada juego. Cada idioma sale con su nombre: [[D34 Un juego, todas sus versiones]].
- **Las iniciales,** como «GTA». Se puede añadir si se echa de menos.
- **Decir cuántos juegos salen.** Es un dato que no ayuda a encontrar el que se busca.
