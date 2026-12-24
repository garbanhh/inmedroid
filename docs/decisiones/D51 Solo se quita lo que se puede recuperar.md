---
tipo: decision
tags: [decision, juegos]
resumen: "La pantalla de espacio solo ofrece quitar lo que se puede volver a descargar"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D51 · Solo se quita lo que se puede recuperar

**Decisión:** «Espacio ocupado» dice cuánto ocupa cada cosa, y deja quitar solo tres: juegos que descargó la app, emuladores y carátulas.

## Por qué solo esas
Las tres vuelven con un botón. Las partidas no, y los juegos que puso el usuario tampoco: [[D12 La carpeta de juegos solo se lee]]. Esas dos salen con su tamaño y sin nada que pulsar, para que se entienda a dónde se va el sitio.

## Cada una
- **Juegos descargados.** De mayor a menor. Se quitan como desde su ficha: [[D43 Quitar un juego y nada más]].
- **Emuladores.** Con cuántos juegos los usan, para ver cuáles sobran. Se quita el emulador, su versión anterior y los archivos que trajo. Nunca una BIOS, una partida ni una tarjeta de memoria, aunque estén en la misma carpeta. Al abrir un juego suyo se descarga otra vez.
- **Los que no usa ningún juego,** todos de una vez.
- **Carátulas.** Se borran las que no son de un juego que esté en la consola. Vuelven solas al verlas.

Todo pide dos pulsaciones.

## Qué se descartó
- **Limpiar solo cuando falte sitio.** Nada se borra sin que alguien lo pida.
- **Ofrecer las partidas de juegos que ya no están.** Quien quita un juego puede volver a ponerlo dentro de un año.

Está en `Room.kt`.
