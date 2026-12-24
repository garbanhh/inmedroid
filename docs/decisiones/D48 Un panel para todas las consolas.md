---
tipo: decision
tags: [decision, emuladores, rendimiento]
resumen: "El panel de datos se elige una vez para todas las consolas, y solo ofrece lo que se puede leer en cada una"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D48 · Un panel para todas las consolas

**Decisión:** el panel de datos es de Inmedroid y no de cada emulador. Lo que se elige vale en todas las consolas y en todos los juegos, y solo se ofrece lo que la consola deja leer.

## Por qué
- Se pidió un panel como el de MSI Afterburner, que en el ordenador se prepara una vez y sale en cualquier juego.
- Desde la 0.20 lo que se cambia jugando es solo de ese juego: [[D40 Cada juego con sus ajustes]]. Con el panel habría que ponerlo juego a juego, y no depende del juego.
- Android cierra a las apps casi todos los sensores, y cuáles depende del fabricante. Un dato que saliera vacío sería un ajuste que no hace nada: [[Principios de diseño]].

## Cómo se hizo
- `Opt.everywhere`: los ajustes de la pestaña «Panel» se guardan en `files/ajustes/todas.txt`, aparte de los de cada consola y cada juego.
- «Volver a lo de fábrica» no toca el panel, ni se deshace si un juego se cierra con ajustes nuevos: no puede ser culpa suya.
- `Gauges.gone()` mira una vez qué no se puede leer, y eso no sale en los ajustes.
- El atajo es Select y otro botón, como el del menú (Select y Start). Se puede cambiar o quitar, por si un juego usa esos dos a la vez.
- Qué es cada dato y de dónde sale: [[Panel de datos]].

## Qué se descartó
- **Un panel por encima de todo Android,** que saliera también en otras apps. Pide un permiso delicado, y fuera de los juegos no hay imágenes que contar.
- **Pedir permisos de administrador (root)** para leer todos los sensores. La consola no los trae y quitan seguridad.
- **Enseñar los datos que no se pueden leer** como «no disponible». Ocupan sitio y no dicen nada.
- **Colocarlo en cualquier punto con la cruceta.** Cuatro esquinas bastan y se eligen con un botón.
- **Cambiar el orden de los datos.** Son 16 y complicaría la lista. Si se pide, se hace.

## Consecuencias
- Un dato nuevo se añade en `Datum`, en `Gauges.kt`, y sale solo en los ajustes.
- Hay que ver en la consola real cuáles aparecen.
