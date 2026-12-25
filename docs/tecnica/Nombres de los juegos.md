---
tipo: tecnica
tags: [tecnica, caratulas]
resumen: "Cómo se empareja el nombre de un archivo con el de su carátula"
creada: 2026-12-23
actualizada: 2026-12-25
---
# Nombres de los juegos

`Names.kt` compara el nombre del archivo con los de todas las carátulas de su consola (`Catalog`). Va de lo seguro a lo dudoso y **ante la duda no pone nada**: un hueco con el título es mejor que una carátula equivocada.

1. El mismo nombre, letra por letra.
2. El mismo nombre sin contar región, signos, artículos ni orden de las palabras. Los números romanos valen como cifras.
3. Uno casi igual: con un subtítulo de más o de menos, o con una errata. **Nunca cambia de número**: «Sonic 2» no acepta la de «Sonic 3».
4. Su pantalla de título, si no hay caja.

Si hay varias ediciones, gana la de la misma región que el archivo; si no, la española, la europea y la mundial, por ese orden.

## Antes de comparar
El nombre se limpia (`tidy`, en `Titles.kt`), tanto para el título como para la carátula:
- se quita la marca de la página de la que viene, si la lleva: [[D30 Las marcas de los nombres se aprenden]];
- si los paréntesis se cambiaron por guiones bajos, se recomponen: `Juego_USA_Rev_1` es «Juego (USA) (Rev 1)»;
- la versión del disco no es del título: «Juego_v1_001_1999» y «Juego v1.001 (1999)» son «Juego». Sin esto, 266 de los 267 juegos de Dreamcast de un grupo real salían con «v1 000» detrás y sin carátula;
- si detrás de la letra del país («J», «U», «E») viene una seña de copia («V1», «b1», «T+»), ahí acaba el título. Es el último recurso, cuando lo demás no ha podido con el nombre: arregló otros 544;
- un país pegado a otra cosa o repetido («v02USA», «France,_Belgium,_Netherlands») son señas. «Tour de France» y «Super Mario World» se respetan;
- de una traducción se guarda quién la hizo, aunque el nombre venga con guiones bajos;
- los de Neo Geo CD traen el año pegado a la compañía y detrás otro nombre: «Aero_fighters_2_1994snkjp_us!sonic_wings_2» es «Aero fighters 2 (1994) (Japan, USA)». Como casi todos vienen en minúsculas, en esa consola se ponen las mayúsculas (`raised`);
- «2M» detrás del país es la tirada de fábrica de un disco de Saturn, no parte del título. Contarlo bajó los que se quedaban sin carátula de 71 a 32;
- «.lossy» solo dice que el disco se comprimió perdiendo algo de sonido;
- « _ » suelto era un «&», que muchos sistemas no admiten: «Uno _ Otro» es «Uno & Otro».

En 110.000 nombres reales tarda 0,1 segundos en un ordenador, y solo cuatro conservan la marca. Se dejan los nombres de juegos modificados por aficionados («Super Metroid - Zero Mission V2.3»): ahí la versión distingue uno de otro. Va sin expresiones regulares porque en Android son lentas.

## Qué pesa más
Las palabras raras pesan más que las comunes: «Spinball» distingue un juego mejor que «Sonic».

## Cuánto acierta
Medido con los nombres de una colección de 6.982 juegos: **98 % con imagen** (6.864). De ellos, 123 usan la pantalla de título, casi todos de Arcade. Sin la lista de nombres de Arcade, esa consola se quedaba en el 26 %; con ella pasó al 89 %.

En las consolas de disco, con los nombres de un grupo real:

| Consola | Juegos | Igual | Parecida | Pantalla de título | Sin nada |
|---|---|---|---|---|---|
| Saturn | 963 | 896 | 17 | 18 | 32 |
| Neo Geo CD | 96 | 89 | 3 | 3 | 1 |
| Mega-CD | 75 | 75 | | | |
| PC Engine CD | 70 | 59 | 3 | | 8 |
| 3DO | 11 | 11 | | | |

Fallos típicos que se corrigieron: «Spider-Man vs. The Kingpin» recibía la de otro Spider-Man, y «Sonic Spinball» se confundía con otros Sonic.

Relacionado: [[Carátulas]], [[Versiones de un juego]], [[D10 Carátulas del archivo de Libretro]].
