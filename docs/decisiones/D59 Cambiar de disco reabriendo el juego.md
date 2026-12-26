---
tipo: decision
tags: [decision, emuladores]
resumen: "En Saturn, PC Engine CD y 3DO, poner otro disco abre el juego otra vez con él y guarda lo de antes en un hueco"
creada: 2026-12-25
actualizada: 2026-12-26
estado: vigente
---
# D59 · Cambiar de disco reabriendo el juego

**Decisión:** si el emulador no sabe cambiar de disco con el juego abierto, «Disco → Poner el 2» lo abre otra vez con el segundo. En los demás se cambia sin cerrar nada, como siempre.

## Por qué
En la nube hay juegos de Saturn de tres, cuatro y más discos, y uno de 3DO de cuatro. Sus emuladores solo aceptan uno. Sin esto, el juego se acabaría en el primero.

En las consolas de verdad pasaba algo parecido: muchos juegos de Saturn pedían guardar, apagar y encender con el disco siguiente.

## Cómo se ve
1. En el menú de la partida, **Disco**, con ◀ ▶ se elige y con A se pone. Es lo mismo en todas las consolas.
2. El juego se abre con ese disco y un aviso lo cuenta: «Disco 2 puesto. El juego empieza de nuevo, y lo de antes está en el hueco 1».
3. Es el propio juego quien encuentra lo que se guardó **desde dentro de él**, porque la memoria es la misma con todos los discos.

Una partida guardada recuerda con qué disco se hizo. Al cargarla, si era otro, se abre con él y sigue en ese punto.

## Cómo se hizo
- `one = true` en `CORES` marca los emuladores que son así: YabaSanshiro, Opera y Beetle PCE.
- `turn`, en `PlayActivity.kt`, guarda, apunta el disco y reabre.
- **Todos los discos se le dan con el nombre del primero** (`called`, en `Loader.kt`). Opera guarda la memoria con el nombre del archivo: si no, cada disco tendría la suya y el segundo no encontraría nada.
- Vale igual si el juego viene con un `.m3u` (`Library.listed`) o con los discos sueltos.

## PC Engine CD
Su emulador sí dice que sabe, pero la versión del 23 de diciembre de 2026 rechazaba **cualquier** `.m3u` por un fallo suyo. La del 25 ya lo hace. Se ha dejado así porque funciona con las dos, y porque en el grupo de prueba no hay ningún juego de esta consola con varios discos.

## Qué se descartó
- **No dejar cambiar de disco** y avisar. El juego se quedaría a medias.
- **Seguir en el mismo punto con el disco nuevo.** Esa partida lleva dentro el índice del disco viejo, y el juego leería datos que no son.
- **Arreglar los emuladores.** Habría que mantener una versión propia de cada uno. → [[D07 Emuladores dentro de la app]]

## Cuándo repensarlo
Si alguno de los tres aprende a hacerlo, se le quita `one` y se prueba con un juego de dos discos.

Desde la 0.29 pasa lo mismo con las partes y las cintas de ZX Spectrum: [[D65 Las partes de un juego, juntas]].

Relacionado: [[Partida]], [[Emuladores]], [[D60 La memoria de Saturn siempre con sitio]].
