---
tipo: decision
tags: [decision, diseño]
resumen: "Los ordenadores antiguos van juntos en «Ordenadores», y no cada uno con su fabricante"
creada: 2026-12-26
actualizada: 2026-12-26
estado: vigente
---
# D63 · Los ordenadores en su propia marca

**Decisión:** ZX81, ZX Spectrum, Commodore 64 y Amstrad CPC van en una marca nueva, «Ordenadores», entre Arcade y Otras. Los que vengan después también irán ahí.

## Por qué
En una nube grande, cuatro de cada diez archivos que salen en las listas son suyos: 42.951 de 106.713, que hacen 23.443 juegos. No se podían quedar en «Otras», que es para lo que casi nadie busca.

Tampoco cada uno con su marca: Sinclair tendría dos, y Commodore y Amstrad, uno cada uno. Quien busca un ordenador antiguo piensa «el Spectrum» o «los ordenadores», no en Sinclair Research.

Y se manejan distinto: llevan teclado, y casi todos sus juegos lo usan para algo. Verlos aparte ya avisa.

## Qué se descartó
- **Una marca por fabricante.** Sinclair, Commodore y Amstrad ahora, y Sharp, MSX y Apple con los que faltan: seis filas en vez de una. → [[Consolas por añadir]]
- **Llamarla «Microordenadores».** Es la palabra exacta y no la usa nadie.
- **Mezclarlos con las consolas de su época.**

## Cómo se hizo
Es una marca más en `BRANDS` (`Model.kt`). Dentro van del más antiguo al más nuevo. `Brand.count` dice «4 ordenadores» en vez de «4 consolas». Como su nombre es largo, en el tema «Con detalle» sale sin foto al lado y encoge lo justo: con ella se cortaba.

La GX4000 va con Amstrad CPC. Es un Amstrad por dentro, la abre el mismo emulador y solo tiene 25 archivos. → [[D46 Qué va en la misma consola]]

## Consecuencias
- Atari ST y Atari 800 irán aquí, no con las consolas de Atari.
- Con diez u once ordenadores habrá que volver a mirar cómo queda la marca en 640×480.

Relacionado: [[D21 Menú por marcas]], [[D62 Las que solo tienen una, juntas en Otras]], [[D64 Un teclado debajo del juego]].
