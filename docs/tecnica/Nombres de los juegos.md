---
tipo: tecnica
tags: [tecnica, caratulas]
resumen: "Cómo se empareja el nombre de un archivo con el de su carátula"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Nombres de los juegos

`Names.kt` compara el nombre del archivo con los de todas las carátulas de su consola (`Catalog`). Va de lo seguro a lo dudoso y **ante la duda no pone nada**: un hueco con el título es mejor que una carátula equivocada.

1. El mismo nombre, letra por letra.
2. El mismo nombre sin contar región, signos, artículos ni orden de las palabras. Los números romanos valen como cifras.
3. Uno casi igual: con un subtítulo de más o de menos, o con una errata. **Nunca cambia de número**: «Sonic 2» no acepta la de «Sonic 3».
4. Su pantalla de título, si no hay caja.

Si hay varias ediciones, gana la de la misma región que el archivo; si no, la española, la europea y la mundial, por ese orden.

Las palabras raras pesan más que las comunes: «Spinball» distingue un juego mejor que «Sonic».

## Cuánto acierta
Medido con los nombres de una colección de 6.982 juegos: **98 % con imagen** (6.864). De ellos, 123 usan la pantalla de título, casi todos de Arcade. Sin la lista de nombres de Arcade, esa consola se quedaba en el 26 %; con ella pasó al 89 %.

Fallos típicos que se corrigieron: «Spider-Man vs. The Kingpin» recibía la de otro Spider-Man, y «Sonic Spinball» se confundía con otros Sonic.

Relacionado: [[Carátulas]], [[D10 Carátulas del archivo de Libretro]].
