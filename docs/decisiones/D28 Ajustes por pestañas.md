---
tipo: decision
tags: [decision, emuladores, diseño]
resumen: "Los ajustes de cada emulador van en pestañas dentro del menú del juego, elegidos y explicados en castellano"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D28 · Ajustes por pestañas

**Decisión:** el menú del juego tiene pestañas que se cambian con L1 y R1. «Partida» va primero y los ajustes del emulador, detrás. Al pulsar uno se ven todos sus valores.

## Por qué
Los ajustes eran muy pocos: tamaño, filtro, definición y poco más, y los mismos casi para todas las consolas. Se pidió mejorarlos mucho, con varias pantallas, moverse con L1 y R1, y que al pulsar se viera lo que hay.

## Qué se descartó
- **Enseñar todos los ajustes de cada emulador, tal cual.** Son más de 800, en inglés y con nombres como «Threaded Rendering». Se han elegido los que cambian algo que se nota, y cada uno dice para qué sirve.
- **Una sola lista larga.** Obligaría a desplazarse: [[D05 Sin desplazar la pantalla]].
- **Un menú aparte para los ajustes.** Rompería la regla de un solo menú de juego: [[Principios de diseño]].
- **Categorías distintas en cada emulador.** Con las mismas cinco siempre se sabe dónde buscar.
- **Perfiles «rápido» y «bonito».** Cómodos, pero esconden qué se ha cambiado. Queda como idea.
- **Que cada cambio sea solo para el juego abierto.** Se pensó que lo normal era querer lo mismo en toda la consola. Al usarlo se vio que no, y desde la 0.20 es al revés: [[D40 Cada juego con sus ajustes]].
- **Dejar ajustes que en nuestra app no hacen nada.** Se comprobó en el código de cada emulador y se quitaron: [[Ajustes de los emuladores]].

## Cómo se hizo
- `Options.kt` dice qué ajustes hay. `Board.kt` es el tablero de pestañas, igual jugando y desde el launcher. `Choices.kt` los guarda.
- Los nombres y valores exactos se sacan de los propios emuladores con `herramientas/opciones.js`, y una prueba compara nuestra lista con la suya. Un nombre mal escrito no daría error: simplemente no haría nada.

## Consecuencias
- Cuando un emulador cambie un ajuste, hay que renovar `opciones.txt` y la prueba dirá qué falla.
- Desde el launcher solo se ven los del emulador principal. Los de MAME 2003-Plus y Citra salen jugando.
- El menú ya no se lee entero de un vistazo, pero «Partida» sigue siendo lo primero que sale.
