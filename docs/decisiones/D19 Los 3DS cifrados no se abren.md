---
tipo: decision
tags: [decision, nube, emuladores]
resumen: "Se avisa y no se guardan; la app no quita el cifrado"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D19 · Los 3DS cifrados no se abren

**Decisión:** si un juego de 3DS conserva la protección de fábrica, se dice y no se deja ocupando sitio.

## Por qué
El emulador solo abre los que no la llevan. Quitarla dentro de la app sería saltarse un sistema anticopia.

## Cómo se hizo
`sealed()` en `Cloud.kt` lee el principio del archivo, donde el propio juego lo indica. Cambiar `.3ds` por `.cci` no cambia nada: [[v0.11 Juegos comprimidos]].

## Consecuencias
No se añade nada que quite el cifrado. Quien tenga el cartucho puede sacar su copia ya sin él.
