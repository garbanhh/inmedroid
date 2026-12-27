---
tipo: producto
tags: [producto, emuladores, nube]
resumen: "Las que se quedan fuera, y lo que se miró de ellas por si algún día se quieren"
creada: 2026-12-24
actualizada: 2026-12-27
---
# Consolas por añadir

**Ninguna, por ahora.** El 27-12-2026 se decidió quedarse con las 50 que hay: [[D71 Cincuenta consolas y ninguna más]]. Esta nota guarda lo que ya se había mirado.

Salen de mirar un grupo de prueba real el 24-12-2026: 139.873 archivos en 79 temas. Entonces, 62.496 eran de consolas que ya estaban ([[Consolas y marcas]]), y los otros 77.377, en 51 temas, no salían en la app.

Con la [[v0.22 Diez consolas más]] se han añadido 6.522, de 14 temas. Con la [[v0.26 Cinco consolas de disco]], otros 1.736, de 5 temas. Con la [[v0.28 Diez rarezas]], otros 1.220, de 11 temas. Con la [[v0.29 Ordenadores con teclado]], otros 42.951, de 7 temas. Con la [[v0.30 MSX, Amiga y Sharp X68000]], otros 10.089, de 5 temas. **Faltan 14.859, en 9 temas.** Casi todos son de tres ordenadores.

## Cómo se ha mirado
- La lista del grupo, por temas: cuántos archivos, cuánto ocupan y en qué formato.
- El índice de cinco `.zip` de cada tema, sin bajarlos enteros. Por eso se sabe qué llevan dentro.
- La lista de emuladores del servidor de Libretro para el procesador de la [[Consola de referencia]], y la ficha de cada uno: qué abre y si pide BIOS.
- Cuántas carátulas hay en libretro-thumbnails.

**De los tres ordenadores que faltan no se ha abierto todavía ningún juego.** Que exista el emulador y abra ese formato no asegura que vaya bien: hasta ahora hubo que resolver algo en casi todas.

## Tanda 1: fáciles, sin BIOS (3.694 archivos) · hecha
En la [[v0.22 Diez consolas más]], junto con las tres Atari de la tanda 3 que no piden BIOS. Así se había mirado:

| Consola | Archivos | Emulador | Carátulas | Notas |
|---|---|---|---|---|
| Super Famicom, tema «SUFAMI» | 1.837 | Snes9x, ya está | sí | El nombre engaña: son `.sfc` normales. Van con Super Nintendo |
| Satellaview | 123 | Snes9x, ya está | 62 | `.bs`. Alguno puede pedir `BS-X.bin` |
| NAOMI y Atomiswave | 127 y 34 | Flycast, ya está | solo Atomiswave, 33 | La BIOS va dentro de cada `.zip` mirado |
| SG-1000 | 224 | Genesis Plus GX, ya está | 141 | Dentro son `.bin`: hay que dárselos como `.sg` |
| PC Engine y SuperGrafx | 412 y 9 | Beetle PCE | 479 y 5 | Los de SuperGrafx vienen como `.pce`, y hay que decirle cuáles son |
| Neo Geo Pocket | 520 | Beetle NeoPop | 129 | |
| WonderSwan | 262 | Beetle WonderSwan | 538 | Se juega también en vertical |
| 32X | 60 | PicoDrive | 209 | |
| Atari Lynx | 86 | Handy | 434 | Algunos juegos van en vertical |

## Tanda 2: de disco, con BIOS (1.736 archivos) · hecha
En la [[v0.26 Cinco consolas de disco]]. Así se había mirado:

| Consola | Archivos | Emulador | Carátulas | Notas |
|---|---|---|---|---|
| Saturn | 1.472 (499 GB) | YabaSanshiro | 2.540 | La más pesada. Falta medirla en la consola real |
| Neo Geo CD | 97 | NeoCD | 216 | |
| Sega CD | 82 | Genesis Plus GX, ya está | 609 | |
| PC Engine CD | 70 | Beetle PCE | 946 | |
| 3DO | 15 | Opera | 653 | |

La BIOS se pone con el botón de siempre: [[D36 Instalar la BIOS con un botón]].

## Tanda 3: rarezas (1.220 archivos) · hecha
En la [[v0.28 Diez rarezas]]. Así se había mirado. Al final, ColecoVision va con Gearcoleco y Channel F con FreeChaF:

| Consola | Archivos | Emulador | BIOS |
|---|---|---|---|
| Atari Jaguar | 70 | Virtual Jaguar | no. Emulador pesado y con fallos conocidos |
| ColecoVision | 320 | FinalBurn Neo, ya está | sí. Muchos vienen troceados como los de Arcade, y otros emuladores no los abren |
| Channel F | 50 | FinalBurn Neo, ya está | sí |
| Odyssey 2, en dos temas | 247 | O2EM | sí |
| Intellivision | 197 | FreeIntv | sí |
| Uzebox, Vectrex, Supervision, Game & Watch y Pokémon Mini | 89, 71, 69, 64 y 43 | Uzem, vecx, Potator, GW y PokeMini | no |

## Tanda 4: ordenadores (66.989 archivos)

### Hechos (53.040 archivos)
Los cuatro primeros, en la [[v0.29 Ordenadores con teclado]], junto con lo que necesitan todos: el [[Teclado]] y [[D65 Las partes de un juego, juntas]]. Los otros tres, en la [[v0.30 MSX, Amiga y Sharp X68000]].

| Ordenador | Archivos | Emulador | BIOS |
|---|---|---|---|
| ZX Spectrum, en tres temas | 23.589 | Fuse | no |
| Amstrad CPC y GX4000 | 11.231 y 25 | Caprice32 | no |
| Commodore 64 | 6.935 | VICE | no |
| ZX81 | 1.171 | EightyOne | no |
| Amiga 500 y CD32 | 4.277 y 83 | PUAE | sí en la mayoría |
| Sharp X68000 | 3.246 | PX68k | sí |
| MSX y MSX2 | 1.685 y 798 | blueMSX | los discos y las cintas |

### Faltan (13.949 archivos)
Se quedan fuera. Si algún día se quieren, el que más compensa es Atari ST: es el que más juegos tiene, y el ratón ya está hecho. Los de Atari 800 y Apple II son muy antiguos, no tienen carátulas, y muchos están en otros ordenadores.

| Ordenador | Archivos | Emulador | BIOS |
|---|---|---|---|
| Atari ST | 6.989 | hatariB | recomendable |
| Atari 800 | 5.394 | Atari800 | recomendable |
| Apple II | 1.566 | AppleWin | no |

Lo que hay que mirar en ellos:
- **Las BIOS.** Antes de empezar, ver si están en el grupo, como se hizo con la tanda 3.
- **El ratón.** Atari ST lo usaba para casi todo. Irá como en los otros: [[D68 El joystick derecho hace de ratón]].
- **Los discos sueltos,** con la señal escrita de otra manera. Ya se juntan las formas de los siete que están.
- **El teclado de cada uno:** cómo se añade está en [[Teclado]].

## Las que no, por ahora (910 archivos)
| Qué | Archivos | Por qué |
|---|---|---|
| N-Gage | 520 | Su emulador es experimental, no guarda la partida y pide el sistema de un móvil Nokia |
| OpenBOR | 170 | No hay ninguno que se pueda meter dentro de la app: [[D07 Emuladores dentro de la app]] |
| Apple IIGS | 148 | No tiene emulador propio, solo MAME, y con sus archivos |
| ScummVM | 57 | Se puede, pero cada juego es una carpeta y su emulador no guarda el punto de la partida |
| Lutro y MS-DOS | 12 y 3 | Son muy pocos |

## Lo que hay que mirar en cada una
Los pasos están en [[Consolas y marcas]], en «Cómo se añade una consola». Además, sus [[Ajustes de los emuladores]], su receta en [[Optimizar un juego]] si puede ir justa, y sus botones en [[Mandos]].

## Cómo está
- **Tanda 1:** hecha el 24-12-2026, con las Atari 2600, 5200 y 7800.
- **Tanda 2:** hecha el 25-12-2026.
- **Tanda 3:** hecha el 25-12-2026. Intellivision y Odyssey 2 se quedaron sin probar por falta de su BIOS, y se han jugado el 26-12-2026.
- **Tanda 4:** cuatro ordenadores hechos el 26-12-2026, que son los que más archivos tienen de los que no piden BIOS. MSX, Amiga y Sharp X68000, el mismo día, en la versión siguiente.

## Para retomarlo
Todos los emuladores de las tandas que faltan están también para la consola virtual, así que se pueden probar en el ordenador antes de pasarlos a la consola real.

### Qué llevan dentro los archivos
| Tema | Formato |
|---|---|
| Atari ST · Atari 800 | `.st` y `.stx` · `.atr` y algún `.bas` |
| Apple II | `.dsk`, `.nib`, `.po` y `.do` |

### Qué BIOS pide cada una
Son los nombres que da la ficha de cada emulador. Las pone quien usa la app.

| Consola | Archivos |
|---|---|
| Atari ST | `tos.img` |

### Dudas que solo se quitan probando
- Si Jaguar va a buena velocidad en la [[Consola de referencia]].
- Atari 800 y Apple II no tienen carátulas en la fuente de la app.
