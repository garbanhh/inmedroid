---
tipo: decision
tags: [decision, nube]
resumen: "Las caras, partes y cintas de un juego de ordenador salen como un solo juego y se bajan de una vez"
creada: 2026-12-26
actualizada: 2026-12-26
estado: vigente
---
# D65 · Las partes de un juego, juntas

**Decisión:** En los ordenadores, los discos, las caras, las partes y las cintas de un juego son un solo juego. Se descargan de una vez y se cambian desde el menú de la partida, por su nombre: «Disco 1, cara B».

## Por qué
Aquellos discos y cintas tenían dos caras, y los juegos grandes iban en varias. En la nube cada una es un archivo: «Below the Root (Side A)» y «(Side B)». Salían como dos juegos, y al llegar a «INSERT SIDE 2» no había forma de seguir. En el grupo de prueba son 973 juegos.

Es lo mismo que ya se hacía con los discos de PlayStation ([[D34 Un juego, todas sus versiones]]), con más formas de llamarlo.

## Cómo se abren
| Ordenador | Qué pasa al cambiar |
|---|---|
| Amstrad CPC, Commodore 64, MSX y Amiga | Están todos dentro a la vez. Se cambia sin salir, y al volver otro día sigue puesto el mismo |
| Sharp X68000 | Lo mismo, con dos disqueteras: [[D67 Las dos disqueteras a la vista]] |
| ZX Spectrum y ZX81 | Se abre la otra parte, y el juego empieza de nuevo. Lo de antes queda en un hueco |

En Spectrum las partes eran casi siempre programas aparte: la segunda se cargaba sola, muchas veces con una clave que daba la primera. Y su emulador no deja cambiar la cinta desde fuera. → [[D59 Cambiar de disco reabriendo el juego]]

## Qué se descartó
- **Juntar todo lo que se llame parecido.** «Magic Disk 4» no es el cuarto disco de nada: es el número 4 de una revista. Solo cuenta lo que va entre paréntesis y no dice nada más.
- **Numerar las caras como discos** («Disco 3»). El juego pide «Side A of Disk 2», y habría que hacer la cuenta.
- **Dar por perdida la cara que falta.** Muchas cintas llevaban en la otra el mismo juego para otro ordenador. «Comprobar mi consola» solo avisa de las que sabe que existen, porque están en la nube.

Cómo se reconocen: [[Versiones de un juego]]. En el código, `PIECED` y `PIECE` en `Editions.kt`, e `images` en `Loader.kt`.
