---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Qué pasa desde que se pulsa Jugar hasta que se sale"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Partida

## Antes de abrir (`Loader.kt`)
- Las BIOS que haya en la carpeta `BIOS`, junto a las de los juegos, se copian donde las busca el núcleo. Lo normal es ponerlas con «Instalar BIOS». → [[D36 Instalar la BIOS con un botón]]
- Si falta una obligatoria (`NoBios`), el aviso lleva el botón para ponerla. Al hacerlo, el juego se abre otra vez solo. Lo mismo con los de disco de Famicom y, por si es eso, con los de Arcade que no se abren.
- `.zip` y `.7z` se descomprimen a la memoria de la app. Si dentro hay un cartucho en trozos, se junta: [[Consolas y marcas]].
- Los discos **no se copian**: se leen donde están, con los archivos huecos del [[Puente]].
- `.cue`, `.gdi` y `.m3u`: se buscan los archivos que nombran, aunque estén en otra carpeta. Si falta uno, se dice cuál. En los ordenadores vale también una lista `.m3u` de disquetes.
- **Un juego en varios discos sin `.m3u`:** `Loader` hace la lista en la memoria de la app y abre todos los discos a la vez, para cambiarlos en el menú de la partida. Cada partida guardada recuerda qué disco estaba puesto. En GameCube se espera un segundo a que entre antes de cargarla. En Saturn, PC Engine CD y 3DO solo se abre uno, y para poner otro se abre el juego de nuevo: [[D59 Cambiar de disco reabriendo el juego]]. → [[D34 Un juego, todas sus versiones]]
- En Arcade se añaden la BIOS de la placa y el juego original del que deriva. En NAOMI y Atomiswave, también el disco si lo llevaba. → [[Emuladores]]
- **A algunos juegos se les cambia la terminación** (SG-1000, SuperGrafx), y otros piden un ajuste propio, como girar la pantalla (`Loaded.options`). Lo que elija quien juega manda más.
- Un juego de 3DS cifrado se avisa antes de intentarlo.

- **Los ordenadores** arrancan solos: el emulador escribe la orden de cargar, y en algunos juegos de ZX81 la app escribe además `RUN` (`Loaded.typing`). → [[Teclado]]
- **En MSX** se monta antes el ordenador, y a las cintas se les escribe su orden: [[D66 MSX con una BIOS libre]].
- **En Amiga,** un juego de disco duro puede ser una carpeta dentro de un `.zip`. Se saca entera. → [[Emuladores]]
- **Si algo puede fallar pero no es seguro,** se abre y se avisa (`Loaded.warn`): un juego de Amiga sin la BIOS puede funcionar o no.

## El menú
Se abre con Atrás o con **Select + Start**, y es igual en todas las consolas. Tiene pestañas, que se cambian con L1 y R1:
- **Partida:** seguir, guardar y cargar en huecos con miniatura, disco, velocidad, optimizar, emulador, panel de datos, empezar de nuevo y salir.
- **Imagen, Velocidad, Sonido, Mando y Consola:** los [[Ajustes de los emuladores]].
- **Panel:** qué datos salen encima del juego. Se pone y se quita con Select y R1. → [[Panel de datos]]

**Lo que el emulador no sabe hacer no sale.** El de Game & Watch no puede guardar a mitad de partida (`keeps` en `CORES`): no hay «Guardar» ni «Cargar», el último botón dice «Salir», y al lado se explica. Las mejores puntuaciones sí se quedan. «Disco» solo se pregunta a las consolas que los usaban (`Console.discs`). En los ordenadores lleva el nombre de cada parte, «Disco 1, cara B», y hay un botón más, «Teclado». En Sharp X68000 son dos líneas: [[D67 Las dos disqueteras a la vista]].

Con el menú abierto los avisos salen abajo, para no tapar las pestañas. Si la última vez se cambió un ajuste, se abre en esa misma pestaña.

## Guardar
Por qué es así: [[D42 Una partida no está guardada hasta que lo está]].
- **Al salir** se guarda sola y al volver sigue donde estaba.
- Si la partida automática cierra el juego, se prueba otra vez. A la segunda se mueve a un hueco libre y se empieza de cero: **no se borra nunca**. Si los cuatro están llenos, va a uno de reserva, del 5 al 9, que solo sale en «Cargar partida».
- Se escribe en un archivo aparte (`writeState`), se obliga a Android a pasarlo al disco y solo entonces sustituye al bueno. Si falla, se dice.
- Se escribe desde una cola aparte (`disk`, en `PlayActivity.kt`), para no parar el juego. Antes de cerrar el proceso se espera a que acabe.
- Al salir con el botón de inicio, `partida.txt` pasa por `guardando` y acaba en `bien` o en `sin sitio`. El launcher espera a que cambie.
- Las de más de 4 MB se comprimen: una de GameCube pasó de 158 MB a 1 MB, y una de PSP, de 38 a 1,4.

Los juegos de Satellaview comparten la memoria del aparato, donde está el nombre del jugador: `Satellaview.comun`. → [[D47 Satellaview con su BIOS y un solo nombre]]

Están en `files/saves/<consola>/`: `.auto` la automática, `.1`, `.2`… los huecos, `.srm` la memoria del cartucho y `.png` las miniaturas. Van por el nombre del archivo del juego: cambiar el título no las pierde, ni mover el juego de carpeta. Si dos juegos distintos se llaman igual, el segundo añade su carpeta, `disco [Pelea].auto`, y queda apuntado (`saveKey`, en `States.kt`).

## Imagen
- La definición original de PSP se ve muy borrosa, así que empieza en doble. Se cambia en la pestaña «Imagen».
- «Llenar la pantalla» estira el resultado; el juego se sigue dibujando con su forma.

## Reabrir con ajustes nuevos
Muchos ajustes solo se miran al abrir. Al cerrar el menú, la app guarda la partida, cierra el proceso, lo abre otra vez y sigue donde estaba. → [[D29 Un ajuste nunca deja un juego sin abrir]]

## Si va lento
Se avisa una vez, y el menú se abre ya en «Optimizar», que busca los mejores ajustes de ese juego. → [[Optimizar un juego]]

## Si el emulador falla
El proceso del juego se cierra él solo (`on_fault`, en el [[Puente]]) y se vuelve a Inmedroid, que lo cuenta y deshace el último cambio de ajustes si lo había. No se deja que lo cierre Android: a veces cerraba también Inmedroid. → [[Problemas y soluciones]]

## Al salir
El proceso del juego se cierra del todo: los núcleos no siempre limpian bien. → [[D09 Cada partida en su propio proceso]]
