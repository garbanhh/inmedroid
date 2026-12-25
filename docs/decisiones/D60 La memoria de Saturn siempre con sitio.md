---
tipo: decision
tags: [decision, emuladores, partidas]
resumen: "La memoria de Saturn es una para todos los juegos, y la app le pone un relleno para que siempre parezca recién comprada"
creada: 2026-12-25
actualizada: 2026-12-25
estado: vigente
---
# D60 · La memoria de Saturn siempre con sitio

**Decisión:** los juegos de Saturn comparten memoria, como en la consola. Al final de ella hay una partida falsa, «INMEDROID / NO BORRAR», que la app ajusta cada vez que se abre un juego para que siempre se vean **510 bloques libres**, los de una Saturn nueva.

## Por qué
Un juego decía que no quedaba sitio para guardar y no dejaba empezar, con la memoria vacía.

La Saturn tenía 512 bloques. El emulador hace una memoria de 8 MB, y dice que quedan **131.070 libres**. Hay juegos que apuntan ese número en un sitio donde solo cabe hasta 65.535, les sale otro mucho más pequeño o negativo, y creen que está llena.

## Cómo funciona (`SaturnMemory.kt`)
- El relleno empieza en el bloque 61.120. Antes de él caben las partidas de unas 120 consolas llenas.
- Lo que «ocupa» se calcula cada vez: lo que dice el emulador, menos lo gastado de verdad, menos 510.
- **No toca nunca una partida.** Solo escribe del bloque 61.120 en adelante.
- Si el archivo no es como se espera, o una partida ha llegado hasta ahí, no hace nada.
- Si no existe, lo crea igual que lo haría el emulador.

## Qué se descartó
- **Una memoria para cada juego**, como en las otras cuatro consolas. Hay juegos que miran las partidas de otros para dar un premio o seguir la historia, y un juego de varios discos la comparte entre todos.
- **Pedirle al emulador una más pequeña.** No tiene ese ajuste.
- **Dejar 65.000 bloques libres.** Cabe en el número, pero un juego que lo leyera con signo fallaría a partir de 32.767. Con 510 ven lo mismo que en la consola.

## Consecuencias
- En el gestor de memoria de la propia Saturn se ve esa partida. Si se borra, vuelve sola al abrir otro juego.
- Si el emulador cambia el tamaño de su memoria, hay que revisar las cuentas. `SaturnMemoryTest` las comprueba con la de ahora.
- La copia de seguridad se la lleva entera, con todas las partidas: [[D49 La copia de seguridad en la tarjeta]].

## Las otras cuatro
| Consola | Memoria |
|---|---|
| Mega-CD | Una por juego. La del aparato era de 8 KB para todos, y se llenaba enseguida |
| Neo Geo CD, PC Engine CD y 3DO | Una por juego |

Relacionado: [[Emuladores]], [[Partida]], [[Problemas y soluciones]].
