---
tipo: decision
tags: [decision, emuladores, diseño]
resumen: "Los aparatos que eran una ampliación de otro, o casi iguales por dentro, comparten sitio en el menú"
creada: 2026-12-24
actualizada: 2026-12-25
estado: vigente
---
# D46 · Qué va en la misma consola

**Decisión:** un aparato tiene sitio propio en el menú si quien juega lo recuerda como una consola aparte. Si era una ampliación, o una versión nueva que abría los mismos juegos, va con la principal.

| Va junto | Por qué |
|---|---|
| SuperGrafx, con PC Engine | Abría los mismos juegos y solo tuvo cinco propios. Mismo emulador |
| Satellaview y Sufami Turbo, con Super Nintendo | Eran accesorios suyos |
| Neo Geo Pocket Color, con Neo Geo Pocket | La de color abría los de las dos |
| WonderSwan Color, con WonderSwan | Lo mismo |
| NAOMI, NAOMI 2 y Atomiswave | Tres placas de recreativa casi iguales por dentro, y el mismo emulador |

El 32X también era una ampliación, de Mega Drive, pero **va aparte**: usa otro emulador, con otros ajustes, y sus juegos se vendían como de otra consola.

## Las de disco van aparte
Mega-CD, PC Engine CD y Neo Geo CD, desde la [[v0.26 Cinco consolas de disco]].
- Mega-CD y PC Engine CD eran ampliaciones, y usan el mismo emulador que la de cartucho. Pero piden **BIOS**, y las de cartucho no: juntas, el botón y los avisos saldrían a quien no los necesita. También cambian los ajustes (el volumen del disco, las cargas) y dónde se guarda.
- Neo Geo CD tiene juegos que también están en Arcade, pero en otro formato, con otro emulador y otra BIOS.
- En la nube cada una tiene su tema.

## NAOMI no va dentro de Arcade
Son recreativas, y salen en la marca Arcade. Pero en una consola propia, porque el emulador de Arcade no las abre y los botones, los ajustes y la BIOS son otros.

## Las marcas nuevas
Atari, NEC, SNK, Bandai y 3DO, cada una con la suya aunque solo tenga una consola. La lista de la izquierda se pensó para eso: [[D21 Menú por marcas]].

Esto cambió con las siete consolas sueltas de la [[v0.28 Diez rarezas]]: van juntas. → [[D62 Las que solo tienen una, juntas en Otras]]

## Qué se descartó
- **Una consola por cada tema de la nube.** Saldrían entradas con cinco juegos, y dos sitios donde buscar el mismo.
- **NAOMI dentro de Arcade,** eligiendo el emulador según el juego. Los ajustes se guardan por consola, así que se mezclarían los de dos emuladores distintos.
- **Una marca «Otras»** para las que solo tienen una consola. No dice qué hay dentro. Se descartó cuando eran dos; con siete más se hizo.

## Cómo se hizo
Con los nombres de carpeta y de tema de cada `Console`, en `Model.kt`. Lo que cambia de un juego a otro dentro de la misma consola lo decide `Loader.kt` al abrirlo.

`WHOLE` son las consolas en las que el `.zip` es el propio juego: Arcade y NAOMI. Ahí ni se abre ni se le cambia el nombre.

Relacionado: [[Consolas y marcas]], [[Consolas por añadir]], [[v0.22 Diez consolas más]], [[v0.26 Cinco consolas de disco]].
