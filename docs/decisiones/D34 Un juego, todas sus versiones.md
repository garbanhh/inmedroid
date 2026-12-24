---
tipo: decision
tags: [decision, nube]
resumen: "Cada juego sale una sola vez, y al descargarlo se elige entre todas sus versiones"
creada: 2026-12-23
actualizada: 2026-12-24
estado: vigente
---
# D34 · Un juego, todas sus versiones

**Decisión:** en las listas cada juego sale **una vez**, aunque haya muchos archivos suyos. Al pulsar «Descargar» se abre la lista de sus versiones, con el idioma por delante, y se elige una. Si solo hay una, se descarga sin preguntar.

## Por qué
En la nube de una colección real, 56.025 archivos son 28.434 juegos. «Chrono Trigger» de Super Nintendo salía 85 veces seguidas, con el mismo título, y no había forma de saber cuál estaba en español. Ahora Super Nintendo pasa de 18.874 entradas a 3.681.

## La regla: ante la duda, son juegos distintos
Dos archivos son el mismo juego si son de la misma consola y su título es el mismo sin contar mayúsculas, signos, espacios, «The», «and» ni si el número va en romanos. Nada más. No se comparan parecidos.

- **«Contra III» y «Contra III+»** salen por separado: el segundo suele ser uno modificado.
- **Un mismo juego con dos nombres** («Mega Man» y «Rockman»), también. Juntarlos necesitaría una lista de equivalencias, y equivocarse es peor: escondería un juego dentro de otro.
- **Las erratas** en un nombre dejan ese archivo aparte.

Se revisaron los 89 grupos de la colección real en los que el título no está escrito igual: los 89 están bien.

## Cómo se enseñan
| Apartado | Qué lleva |
|---|---|
| En español | De España, con español entre sus idiomas o traducidas por aficionados |
| Europa | Europeas que no dicen sus idiomas |
| En otros idiomas | Las demás |
| No dice el idioma | «Idioma desconocido» |
| Pruebas, modificados y copias con fallos | Todo lo que puede no ir bien |

- Cada una dice de dónde es, qué idiomas trae y la revisión. Si es una traducción, quién la hizo y hasta dónde llega: «Traducida al 25 % por …», «sin terminar» o «antigua». Las terminadas van antes.
- **No se esconde ninguna.** Si dos se leerían igual, se numeran: «Copia 2». Abajo se ve el nombre del archivo.
- **«(Europe)» no dice si trae español**, así que no se promete: sale como «No dice los idiomas».
- **Un juego en varios discos es una versión**, y se descargan todos seguidos.

## Después de descargar
- El juego abre la versión que se tiene. Si se tienen varias, la última que se eligió.
- En la ficha sale un botón **Versiones** para bajar otra, cambiar o quitar una.
- Con el primer disco ya se puede empezar. Si falta alguno, se pide desde ese mismo botón, y la lista dice cuánto falta.
- El favorito es del juego entero, no de un archivo. Lo jugado se suma.
- Los discos de una versión se pasan juntos al emulador, y se cambian en el menú de la partida: PlayStation, PlayStation 2, Dreamcast, GameCube y Wii. Sin eso, al juntarlos en una entrada no habría forma de abrir el segundo.

## Qué se descartó
- **Elegir por el usuario** la versión en español sin preguntar. Se pidió poder elegir, y a veces la buena no es esa.
- **Esconder las copias con fallos.** Van las últimas, pero están.
- **Abrir los archivos para saber el idioma.** Habría que descargarlos.
- **Un filtro por idioma** en las listas. Se descartó entonces, y se añadió en la 0.24: [[D54 Solo en español]].

## Consecuencias
- El idioma sale del nombre del archivo. Si el nombre miente, la app también: [[Versiones de un juego]].
- Los contadores cuentan juegos, no archivos.
- Un cambio en las reglas obliga a subir `LIST`, en `App.kt`, para que se rehaga la lista guardada.

Relacionado: [[Nombres de los juegos]], [[Nube]], [[D26 La biblioteca repartida de antemano]].
