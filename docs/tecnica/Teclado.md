---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Cómo funciona el teclado en pantalla de los ordenadores y cómo llega cada tecla al emulador"
creada: 2026-12-26
actualizada: 2026-12-26
---
# Teclado

Solo lo tienen los ordenadores: ZX Spectrum, ZX81, Amstrad CPC, Commodore 64, MSX, Amiga y Sharp X68000. Por qué es así: [[D64 Un teclado debajo del juego]].

## Los botones
| Botón | Con el teclado abierto |
|---|---|
| Select | Lo saca y lo quita. También está en el menú de la partida |
| Cruceta o joystick | Mueve la marca. Si se deja apretado, sigue |
| A | Aprieta la tecla. Mantenido, la deja apretada |
| X | La mayúscula: Caps Shift o Shift. Se queda puesta hasta la tecla siguiente |
| L1 / R1 | Borrar / Enter |
| Y | «A un botón» (con letra grande, «Asignar»): el botón que se pulse después se queda con la tecla marcada |
| B | Cierra |

Al soltar Select es cuando sale: Select + Start sigue abriendo el menú, y Select + R1, el [[Panel de datos]].

## Las piezas (`Keyboard.kt`)
- `Cap` es una tecla: lo que pone, su número en Libretro, su ancho y lo que sale de ella con la otra mayúscula.
- `Keyboard` es un teclado entero: sus filas, sus colores y qué hace de fábrica cada botón. Hay uno por ordenador, en `ALL`. **Una consola que no esté ahí no tiene nada de esto.**
- `Typer` sabe dónde está la marca y qué teclas están apretadas. No tiene nada de Android, y se prueba sola (`KeyboardTest.kt`).
- `KeyboardUi` lo dibuja y dice lo que ocupa. `PlayActivity` encoge el juego justo eso (`deck`).

Al subir y bajar, la marca no se desvía aunque las teclas midan distinto: recuerda por dónde iba a lo ancho.

Con la letra grande no crece como los demás textos, porque no cabría: tiene sus propios tamaños, con las teclas más altas y una ayuda menos abajo.

## De la tecla al emulador
LibretroDroid solo sabe de mandos. El [[Puente]] cuenta las teclas de las dos maneras en que los emuladores lo preguntan: avisándoles de cada una (`SET_KEYBOARD_CALLBACK`) y contestando cuando miran si está apretada.

- **Un toque dura al menos 4 imágenes, y entre dos toques pasan 3.** Aquellos ordenadores miraban el teclado pocas veces por segundo, y uno rápido se les escapaba.
- **Ningún toque se pierde.** Si se escribe más deprisa, esperan su turno.
- **La mayúscula se suelta la última.** Si no, la letra saldría sin ella.

## Las teclas de los botones
En la pestaña «Teclas» de los [[Ajustes de los emuladores]], o más fácil con Y desde el teclado. Se guardan para ese juego, como todo lo que se cambia jugando: [[D40 Cada juego con sus ajustes]].

- «Mando» o «Automático» quiere decir que decide el emulador.
- En «Mando» se puede poner «Teclas Q A O P», las de casi todos los juegos que no miraban el mando, o «Teclas de cursor».
- Qué lleva cada botón de fábrica: [[Mandos]].

## Lo que se escribe solo
Un juego de ZX81 en `.p` puede cargarse y quedarse quieto, esperando a que se escriba `RUN`. La app lo mira en el propio archivo (`unstarted`): si el programa no arrancaba solo, espera a que termine de cargar y lo escribe (`typing`, en `Loaded`). Al «Empezar de nuevo», también.

En MSX se escribe igual la orden que carga cada cinta (`order`, en `Msx.kt`). Espera más, porque ese ordenador tarda más en encenderse (`pause`, en `Loaded`).

## El ratón
Muchos juegos de Amiga y X68000 se manejaban con él. Lo mueve el joystick derecho, y sus dos botones son L2 y R2: [[D68 El joystick derecho hace de ratón]].

## Añadir un ordenador
Su `Keyboard` en `ALL`, con los números de tecla que espera **su** emulador, que no siempre son los de la letra que se ve: en VICE la tecla `+` es la del menos. Se saca de su código y se comprueba con un programa que enseñe qué tecla ha llegado.
