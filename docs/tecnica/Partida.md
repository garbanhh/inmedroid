---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Qué pasa desde que se pulsa Jugar hasta que se sale"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Partida

## Antes de abrir (`Loader.kt`)
- Las BIOS que haya en la carpeta `BIOS` se copian donde las busca el núcleo.
- `.zip` y `.7z` se descomprimen a la memoria de la app.
- Los discos **no se copian**: se leen donde están, con los archivos huecos del [[Puente]].
- `.cue`, `.gdi` y `.m3u`: se buscan los archivos que nombran, aunque estén en otra carpeta. Si falta uno, se dice cuál.
- En Arcade se añaden la BIOS de la placa y el juego original del que deriva.
- Un juego de 3DS cifrado se avisa antes de intentarlo.

## El menú
Se abre con Atrás o con **Select + Start**, y es igual en todas las consolas: seguir, guardar y cargar en huecos con miniatura, disco, velocidad, imagen, tamaño, definición, colocación de las pantallas o tipo de mando, joystick derecho (en PSP y Dreamcast), emulador, cambiar A/B y X/Y, empezar de nuevo y salir.

## Guardar
- **Al salir** se guarda sola y al volver sigue donde estaba.
- Si la partida automática cierra el juego, se prueba otra vez. A la segunda se mueve a un hueco libre y se empieza de cero: **no se borra nunca**.
- Se escribe en un archivo aparte que solo sustituye al bueno cuando está entero.
- Las de más de 4 MB se comprimen: una de GameCube pasó de 158 MB a 1 MB, y una de PSP, de 38 a 1,4.

Están en `files/saves/<consola>/`: `.auto` la automática, `.1`, `.2`… los huecos, `.srm` la memoria del cartucho y `.png` las miniaturas. Van por el nombre del archivo del juego: cambiar el título no las pierde.

## Imagen
- La definición original de PSP se ve muy borrosa, así que empieza en doble.
- «Llenar la pantalla» estira el resultado; el juego se sigue dibujando con su forma.

## Al salir
El proceso del juego se cierra del todo: los núcleos no siempre limpian bien. → [[D09 Cada partida en su propio proceso]]
