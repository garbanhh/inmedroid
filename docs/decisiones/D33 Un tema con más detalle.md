---
tipo: decision
tags: [decision, rendimiento]
resumen: "El menú de siempre, dibujado con más cariño, como un tema que se elige; el clásico sigue de fábrica"
creada: 2026-12-23
actualizada: 2026-12-25
estado: vigente
---
# D33 · Un tema con más detalle

**Decisión:** en Ajustes → Aspecto hay una opción nueva, «Tema», con dos valores: **Clásico** (el de siempre, y el que viene de fábrica) y **Con detalle**. Las pantallas y los botones son los mismos en los dos. Cambia cómo se dibuja y, desde la 0.19, dónde queda el marco al cambiar de pestaña.

## Por qué
El menú funcionaba bien, pero se veía soso. Se quería el mismo menú, con más detalle, y no otro distinto. Se deja como opción para poder compararlos en la consola antes de decidir si pasa a ser el de fábrica.

## Qué tiene
- **El color de la consola en la que estás** tiñe el fondo y las tarjetas, y cambia poco a poco al pasar de una a otra.
- **El relieve de cada consola** en las tarjetas: su cruceta, sus botones, su rejilla.
- **Las carátulas son cajas**, con lomo y sombra, sobre baldas. Las que no tienen carátula llevan la franja de su consola.
- **Una sola marca que se desliza** de un sitio a otro, y da un golpecito cuando no hay más.
- **La carátula coge color** según se descarga, y abajo sale un anillo con el tanto por ciento.
- **El año de cada consola**, en qué venían sus juegos, cuántos están aquí y cuántos en la nube.
- **El juego al azar**, con un dado y un sorteo que se salta con cualquier botón.
- **La letra en grande** al saltar con L2 y R2.

## Qué se descartó
- **Tres temas que cambiaban el menú entero** (una habitación, un manual y una aventura). No era lo que se pedía. Quedan como idea para otros temas.
- **De la maqueta aprobada se quitó antes** el subrayado de las pestañas, el contador de partidas, el «Al azar» de Inicio y el total de juegos y consolas: con miles de juegos ese número no dice nada.
- **Logotipos de las marcas.** Se descartaron al principio, y se pusieron después: [[D37 Las marcas con su logotipo]]. Los relieves sí son propios, hechos con código.
- **Cambiar el menú de siempre.** Se comparó con la 0.15 en once pantallas: iguales punto por punto, menos el reloj.

## Cómo se hizo
`Ui()` empieza mirando `app.rich`: si está puesto el tema, dibuja `Detail(app)`. La navegación sigue siendo la de `App.kt` ([[D23 Selección por filas]]), así que un cambio en lo que hace un botón vale para los dos. La excepción: [[D38 El marco se queda arriba]].

- **Medidas.** Todo se piensa para 640×480 y se agranda igual en las demás pantallas. El sitio que sobra se reparte.
- **Pantallas compartidas.** La carátula, la nube, los emuladores y sus ajustes, la versión y los créditos son las mismas en los dos temas (`Other`), con el fondo y la barra de cada uno.
- **Relieves y bordes** se dibujan una vez, fuera del hilo que dibuja, y se guardan como imagen. Las sombras son una sola imagen ya difuminada.
- **La marca** es una capa aparte del tamaño justo: al moverse solo se repinta ese trozo.
- **Los movimientos** siguen dos reglas, las mismas en todas las pantallas, desde la 0.27: [[D61 Nada salta ni desaparece de golpe]].

Se probó también a guardar el fondo como imagen, y salió más lento: su color cambia, y había que rehacerla cada vez.

## Consecuencias
- **Una pantalla nueva** o un cambio en las principales hay que hacerlo en los dos temas y mirarlo en los tres tamaños: [[Principios de diseño]].
- **Una consola nueva** necesita su año, sus datos y su relieve, en `Plastic.kt`: [[Consolas y marcas]]. Si falta, `PlasticTest.kt` avisa.
- Mueve más cosas, así que dibuja algo más que el Clásico. Las medidas están en [[Rendimiento]], y falta confirmarlo en la consola real: [[Límites y pendientes]].
- No hace caso al tamaño de letra que se elija en Android, porque el texto dejaría de caber.
