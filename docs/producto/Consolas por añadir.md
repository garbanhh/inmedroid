---
tipo: producto
tags: [producto, emuladores, nube]
resumen: "Qué consolas de la nube faltan, con qué emulador se abrirían y en qué orden conviene añadirlas"
creada: 2026-12-24
actualizada: 2026-12-24
---
# Consolas por añadir

Salen de mirar un grupo de prueba real el 24-12-2026: 139.873 archivos en 79 temas. **62.496 son de consolas que ya están** ([[Consolas y marcas]]). Los otros **77.377, en 51 temas, no salen en la app.**

## Cómo se ha mirado
- La lista del grupo, por temas: cuántos archivos, cuánto ocupan y en qué formato.
- El índice de cinco `.zip` de cada tema, sin bajarlos enteros. Por eso se sabe qué llevan dentro.
- La lista de emuladores del servidor de Libretro para el procesador de la [[Consola de referencia]], y la ficha de cada uno: qué abre y si pide BIOS.
- Cuántas carátulas hay en libretro-thumbnails.

**No se ha abierto todavía ningún juego.** Que exista el emulador y abra ese formato no asegura que vaya bien.

## Tanda 1: fáciles, sin BIOS (3.694 archivos)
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

## Tanda 2: de disco, con BIOS (1.736 archivos)
| Consola | Archivos | Emulador | Carátulas | Notas |
|---|---|---|---|---|
| Saturn | 1.472 (499 GB) | YabaSanshiro | 2.540 | La más pesada. Hay que medirla en la consola real |
| Neo Geo CD | 97 | NeoCD | 216 | |
| Sega CD | 82 | Genesis Plus GX, ya está | 609 | |
| PC Engine CD | 70 | Beetle PCE | 946 | |
| 3DO | 15 | Opera | 653 | |

La BIOS se pone con el botón de siempre: [[D36 Instalar la BIOS con un botón]].

## Tanda 3: Atari y rarezas (4.048 archivos)
| Consola | Archivos | Emulador | BIOS |
|---|---|---|---|
| Atari 2600 | 2.663 | Stella | no |
| Atari 5200 y 7800 | 100 y 65 | a5200 y ProSystem | no |
| Atari Jaguar | 70 | Virtual Jaguar | no. Emulador pesado y con fallos conocidos |
| ColecoVision | 320 | FinalBurn Neo, ya está | sí. Muchos vienen troceados como los de Arcade, y otros emuladores no los abren |
| Channel F | 50 | FinalBurn Neo, ya está | sí |
| Odyssey 2, en dos temas | 247 | O2EM | sí |
| Intellivision | 197 | FreeIntv | sí |
| Uzebox, Vectrex, Supervision, Game & Watch y Pokémon Mini | 89, 71, 69, 64 y 43 | Uzem, vecx, Potator, GW y PokeMini | no |

## Tanda 4: ordenadores (66.989 archivos)
| Ordenador | Archivos | Emulador | BIOS |
|---|---|---|---|
| ZX Spectrum, en tres temas | 23.589 | Fuse | no |
| Amstrad CPC y GX4000 | 11.231 y 25 | Caprice32 | no |
| Atari ST | 6.989 | hatariB | recomendable |
| Commodore 64 | 6.935 | VICE | no |
| Atari 800 | 5.394 | Atari800 | recomendable |
| Amiga 500 y CD32 | 4.277 y 83 | PUAE | sí en la mayoría |
| Sharp X68000 | 3.246 | PX68k | sí |
| MSX y MSX2 | 1.685 y 798 | blueMSX | sus archivos de apoyo |
| Apple II | 1.566 | AppleWin | no |
| ZX81 | 1.171 | EightyOne | no |

Son casi nueve de cada diez archivos que faltan, y lo más trabajoso:
- **Hace falta un teclado en pantalla.** Muchos juegos piden pulsar una tecla para empezar.
- **Los discos vienen sueltos,** a veces ocho o nueve de un mismo juego, y con la señal escrita de otra manera («_Disk2»). Hay que juntarlos.
- **Doblan la lista.** Hay que volver a medir la memoria: [[Rendimiento]].
- El tema «Z80SPECTRUM - Sinclair ZX80» lleva juegos de ZX Spectrum.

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
**Aplazado el 24-12-2026: se retomará más adelante.** No hay nada empezado en el código. Lo propuesto es empezar por la tanda 1, porque seis de sus once temas usan emuladores que ya están.

## Para retomarlo
Todos los emuladores de las cuatro tandas están también para la consola virtual, así que se pueden probar en el ordenador antes de pasarlos a la consola real.

### Qué llevan dentro los archivos
| Tema | Formato |
|---|---|
| Super Famicom · Satellaview | `.sfc` · `.bs` |
| PC Engine · SuperGrafx | `.pce` · `.pce` y algún `.sgx` |
| Neo Geo Pocket · WonderSwan | `.ngc` · `.ws` y `.wsc` |
| 32X · Atari Lynx · SG-1000 | `.32x` · `.lnx` · `.bin` |
| Saturn | `.bin` por pistas con su `.cue`, dentro de un `.zip` |
| Neo Geo CD, Sega CD, PC Engine CD y 3DO | `.chd` |
| Atari 2600, 5200, 7800 y Jaguar | `.a26`, `.a52`, `.a78`, `.jag` y `.j64` |
| Vectrex · Supervision · Pokémon Mini · Game & Watch | `.vec` · `.sv` · `.min` · `.mgw` |
| Intellivision · Odyssey 2 · Channel F | `.int` y `.bin` · `.bin` · `.bin` |
| ColecoVision | `.rom` sueltos, y otros en trozos `.1` y `.2` |
| ZX Spectrum · ZX81 | `.tzx`, `.z80` y `.tap` · `.p` |
| Amstrad CPC · GX4000 | `.dsk` · `.cpr` |
| Commodore 64 · Amiga · CD32 | `.t64` y `.d64` · `.adf` · `.lha` |
| MSX y MSX2 · Atari ST · Atari 800 | `.rom` y `.dsk` · `.st` y `.stx` · `.atr` y algún `.bas` |
| X68000 · Apple II | `.dim` · `.dsk`, `.nib`, `.po` y `.do` |

### Qué BIOS pide cada una
Son los nombres que da la ficha de cada emulador. Las pone quien usa la app.

| Consola | Archivos |
|---|---|
| Saturn | `saturn_bios.bin` |
| Sega CD | `bios_CD_E.bin`, `bios_CD_U.bin` y `bios_CD_J.bin`, según la región |
| PC Engine CD | `syscard3.pce` |
| Neo Geo CD | en la carpeta `neocd`: `neocd_z.rom`, `front-sp1.bin`, `top-sp1.bin` o parecidos, según el modelo |
| 3DO | `panafz10.bin` o `panafz1.bin` |
| Intellivision | `exec.bin` y `grom.bin` |
| Odyssey 2 | `o2rom.bin` |
| ColecoVision y Channel F | con FinalBurn Neo, `coleco.zip` y `channelf.zip`: los dos aparecen en sus temas. Falta comprobar que le valen |
| Amiga | `kick34005.A500` y `kick40068.A1200` |
| X68000 | en la carpeta `keropi`: `iplrom.dat` y `cgrom.dat` |
| Atari ST | `tos.img` |
| MSX | los de `blueMSX.zip`, 4 MB, en el servidor de Libretro |

### Dudas que solo se quitan probando
- Si Saturn, Jaguar y Atomiswave van a buena velocidad en la [[Consola de referencia]].
- Si los juegos de NAOMI abren con la BIOS que llevan dentro. Se han mirado cinco.
- Si Vectrex dibuja bien: su ficha pide un OpenGL de ordenador que la app no usa. Hay que ver si puede dibujar sin él.
- NAOMI, Atari 800, CD32, Apple II y Uzebox no tienen carátulas en la fuente de la app.
