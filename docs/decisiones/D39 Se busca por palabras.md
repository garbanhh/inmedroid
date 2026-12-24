---
tipo: decision
tags: [decision, juegos]
resumen: "El buscador encuentra un juego por sus palabras, aunque no estén seguidas ni escritas igual"
creada: 2026-12-23
actualizada: 2026-12-24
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

- **Sin el artículo del principio:** «Simpsons» y «Los Simpsons» son lo mismo, también en inglés, francés, alemán e italiano.
- **Con el nombre de la consola,** delante o detrás: «Simpsons PSP» busca «Simpsons» en PSP. Esos van delante. Si hay un juego que empieza justo así, como «Mario Kart DS», ese es el primero.

## En qué orden salen
1. Los que empiezan igual que lo escrito, sin contar el artículo. Los que solo están en alemán, italiano o japonés van detrás.
2. Los que empiezan por la primera palabra y llevan las demás. Primero los nombres cortos, que son los que menos cosas de más llevan: «Final Fantasy VII» antes que «Final Fantasy - Legend of the 7th King».
3. Los que lo llevan seguido, más adelante.
4. Los que llevan las palabras repartidas.
5. Los que las llevan en medio de otras: «onic» en «Sonic».

Si se están viendo solo los instalados, o solo los que están en español ([[D54 Solo en español]]), los demás salen también, pero al final. Quien busca un juego quiere saber si lo tiene, no que la app le diga que no existe.

Lo hace `Sought`, en `Names.kt`. Lo usa también el buscador de carátulas por nombre.

## El juego que estaba y no salía
En la [[v0.23 Panel de datos]] se buscó «Simpsons» para encontrar el de PSP. Se llama «**Los** Simpsons - El Videojuego», así que empezaba por «Los» y quedaba en el **puesto 31**, detrás de versiones en alemán, francés e italiano. Con «Simpson», en el 36. Quien lo buscaba lo dio por perdido. Ahora sale el **2** con las dos.

Además, justo después de actualizar la app, la lista de la nube tarda unos segundos en estar preparada. Mientras tanto el buscador decía «No hay ningún juego con ese nombre», y no era verdad. Ahora dice que la está preparando y que, si el juego está, saldrá solo.

## «Mario NES» enseñaba uno de Game Boy Advance
Ese juego lleva «NES» en su nombre («Classic NES Series - Super Mario Bros.»), y lo escrito se buscaba primero como nombre y después como consola. Desde la [[v0.25 Todo o nada]] es al revés. El otro no se esconde: va detrás.

## La lista de resultados
- **El nombre ocupa dos líneas.** Antes se cortaba en «Pokemon - Edi…», y todos parecían el mismo.
- **Salen hasta 200**, no 30. Se dejaba de mirar en el juego 30 sin decirlo.

## Qué se descartó
- **Perdonar las faltas de ortografía.** Con 60.000 juegos, casi cualquier palabra se parece a otra y la lista se llena de lo que no es.
- **Traducir:** «Esmeralda» no encuentra «Emerald». Haría falta una lista de traducciones de cada juego. Cada idioma sale con su nombre: [[D34 Un juego, todas sus versiones]].
- **Las iniciales,** como «GTA». Se puede añadir si se echa de menos.
- **Decir cuántos juegos salen.** Es un dato que no ayuda a encontrar el que se busca.
