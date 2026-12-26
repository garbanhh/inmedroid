---
tipo: producto
tags: [producto, emuladores]
resumen: "Las 50 consolas y ordenadores, su emulador, por qué ese y qué archivos abre"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Consolas y marcas

Están definidas en `Model.kt`, en la lista `CONSOLES`, y agrupadas en `BRANDS`.

| Marca | Consola | Emulador | Por qué ese |
|---|---|---|---|
| Nintendo | Game & Watch | GW | El único que hay: cada juego es una maquinita entera, con su dibujo |
| Nintendo | NES y Famicom Disk | Nestopia | Muy fiel, y abre también los disquetes |
| Nintendo | Game Boy y Color | Gambatte | Preciso y muy ligero |
| Nintendo | Super Nintendo | Snes9x | Funciona con casi todo y gasta poca batería |
| Nintendo | Virtual Boy | Beetle VB | El más completo |
| Nintendo | Nintendo 64 | Mupen64Plus-Next | Se actualiza más que la versión suelta |
| Nintendo | Game Boy Advance | mGBA | Preciso y ligero, incluso en consolas modestas |
| Nintendo | GameCube y Wii | Dolphin | No tiene rival. Pide una consola potente |
| Nintendo | Pokémon Mini | PokeMini | El único para Libretro |
| Nintendo | DS | melonDS DS | Abierto y mantenido; DraStic ya no se desarrolla |
| Nintendo | 3DS | Azahar | Heredero de Citra. Necesita OpenGL ES 3.2 |
| Sega | Master System, Mega Drive, Game Gear | Genesis Plus GX | Uno para las tres, muy preciso |
| Sega | SG-1000 | Genesis Plus GX | El mismo que las de arriba |
| Sega | Mega-CD | Genesis Plus GX | El mismo que Mega Drive. Pide la BIOS |
| Sega | 32X | PicoDrive | El único que abre sus juegos y va ligero |
| Sega | Saturn | YabaSanshiro | El más rápido en consolas portátiles. Pide la BIOS |
| Sega | Dreamcast | Flycast | Activo, abierto y muy compatible |
| Sony | PlayStation | PCSX ReARMed | Rápido, y no obliga a buscar la BIOS |
| Sony | PlayStation 2 | ARMSX2 | El que sigue en desarrollo. Solo ARM de 64 bits, y pide la BIOS |
| Sony | PSP | PPSSPP | El de referencia |
| Atari | 2600 | Stella | El de siempre, y sigue muy activo |
| Atari | 5200 | a5200 | Ligero, y no obliga a buscar la BIOS |
| Atari | 7800 | ProSystem | Sencillo, y abre casi todo su catálogo |
| Atari | Lynx | Handy | Muy ligero, y gira solo los juegos de pie |
| Atari | Jaguar | Virtual Jaguar | El único para Libretro. Pesado, y con algún juego que no va bien |
| NEC | PC Engine y SuperGrafx | Beetle PCE | Muy preciso, y abre las dos |
| NEC | PC Engine CD | Beetle PCE | El mismo. Pide la BIOS |
| SNK | Neo Geo CD | NeoCD | El único que se dedica a ella, y sigue activo. Pide la BIOS |
| SNK | Neo Geo Pocket | Beetle NeoPop | Abre la de color y la de blanco y negro |
| 3DO | 3DO | Opera | Heredero de FreeDO, y el único que sigue en desarrollo |
| Bandai | WonderSwan | Beetle Cygne | Muy ligero, y gira solo los juegos de pie |
| Arcade | Arcade y Neo Geo | FinalBurn Neo, y MAME 2003-Plus si no abre | Entre los dos cubren casi todo |
| Arcade | NAOMI y Atomiswave | Flycast | Eran casi una Dreamcast por dentro |
| Ordenadores | ZX81 | EightyOne | El único para Libretro. Reconoce muchos juegos y pone sus teclas en los botones |
| Ordenadores | ZX Spectrum | Fuse | El de siempre. Imita todos los modelos y carga las cintas al momento |
| Ordenadores | Commodore 64 | VICE | El más fiel, y el que abre más clases de archivo. Se usa su versión rápida (`x64`), no la exacta (`x64sc`), que gasta mucho más |
| Ordenadores | Amstrad CPC y GX4000 | Caprice32 | Arranca los discos solo, y abre también los cartuchos |
| Ordenadores | MSX y MSX2 | blueMSX | Abre cartuchos, discos y cintas de todos los modelos, y se le puede dar una BIOS libre |
| Ordenadores | Amiga y CD32 | PUAE | El de referencia. Abre disquetes y juegos de disco duro, y elige solo el modelo. Pide la BIOS en muchos |
| Ordenadores | Sharp X68000 | px68k | El único para Libretro. Pide la BIOS |
| Otras | Channel F | FreeChaF | Arranca sin BIOS, y tiene los gestos de su mando uno a uno |
| Otras | Odyssey 2 | O2EM | El único para Libretro, con su teclado en pantalla. Pide la BIOS |
| Otras | Intellivision | FreeIntv | Hecho para Libretro, y enseña en pantalla los números del mando. Pide la BIOS |
| Otras | ColecoVision | Gearcoleco | El más activo, y abre los juegos sin que se llamen de una forma exacta. Pide la BIOS |
| Otras | Vectrex | vecx | Dibuja las líneas con la gráfica, con su resplandor |
| Otras | Supervision | Potator | El único para Libretro |
| Otras | Uzebox | Uzem | El de sus propios autores |

Qué aparatos comparten consola y por qué: [[D46 Qué va en la misma consola]]. Por qué hay una marca «Otras»: [[D62 Las que solo tienen una, juntas en Otras]]. Y otra «Ordenadores»: [[D63 Los ordenadores en su propia marca]].

La elección salió de comparar guías de emulación y el estado de cada proyecto en diciembre de 2026. Si uno deja de mantenerse, se cambia aquí y se apunta como decisión.

## Cómo se añade una consola
1. Un `Console(…)` nuevo en `CONSOLES`: nombre, colores, emulador, extensiones y nombres de carpeta con los que se la reconoce.
2. Su lugar en `BRANDS`, o una marca nueva.
3. Su núcleo en `CORES` (`Emulators.kt`).
4. Su foto en `res/drawable-nodpi` y en `PHOTOS` (`Art.kt`), con licencia libre y su autor en los créditos. → [[Licencias]]
5. Su estante de carátulas en `SHELVES` (`Covers.kt`) y las listas con `herramientas/listas.sh`.
6. Para el tema «Con detalle», en `Plastic.kt`: su año y en qué venían sus juegos (`FACTS`) y su relieve (`RELIEFS`). Si la marca es nueva, puede llevar su logotipo (`SIGNS`); si no, sale la foto de su primera consola con el nombre. → [[D37 Las marcas con su logotipo]]
7. Sus ajustes en `Options.kt`, comprobados con la lista del emulador (`herramientas/opciones.js`). → [[Ajustes de los emuladores]]
8. Sus botones, en el propio núcleo de `CORES`: cuáles se cambian y qué hace el joystick derecho. → [[Mandos]]
9. Si es un ordenador, su [[Teclado]]. Si usa BIOS, en `Bios.kt`. Si puede ir justa, su receta en [[Optimizar un juego]].
10. Una prueba en `ClassifierTest.kt`, y su línea en esta nota. `PlasticTest.kt` avisa si falta algo del punto 6.

**Y jugar con ella.** Abrir un juego no basta: en la [[v0.22 Diez consolas más]] PC Engine abría perfectamente y no hacía caso a ningún botón. Y en la [[v0.26 Cinco consolas de disco]], Saturn se jugaba bien y se cerraba al guardar. En la [[v0.28 Diez rarezas]], Game & Watch ofrecía guardar y no guardaba nada. En la [[v0.29 Ordenadores con teclado]], Amstrad y Commodore no hacían caso al mando. Así que en cada una: jugar, guardar, salir y volver a abrir.

El menú se pensó para unas 30 consolas y con 50 sigue igual, porque van por marcas. La que más tiene es Nintendo, con 12. Cuáles faltan y en qué orden conviene añadirlas: [[Consolas por añadir]].

## Extensiones propias y compartidas
`own` son las que solo usa una consola (`.gba`): bastan para reconocer el juego en cualquier sitio. `shared` son las que usan varias (`.iso`, `.zip`, `.chd`): solo valen dentro de la carpeta o del tema de su consola. Por eso un `.iso` suelto no aparece en ninguna parte.

En SG-1000 y las Atari de sobremesa muchos juegos vienen como `.bin`. El emulador de SG-1000 los tomaría por juegos de Mega Drive, así que `Loader` se los da como `.sg`; y los de SuperGrafx, como `.sgx`, si llevan la señal «(SGX)» (`extensionFor`).

## Los juegos en trozos
Muchos de ColecoVision vienen con un archivo por cada chip que llevaba el cartucho: «rockbolt.1» y «rockbolt.2». `Loader` los pone en orden y los junta (`chips`), y al emulador le llega uno entero. Si los números no están claros, no se juntan: se coge el primero que valga.

## Los de ordenador
- **ZX Spectrum:** `.tzx`, `.tap`, `.z80`, `.sna`, `.szx`, `.dsk`, `.trd` y `.scl`. Si el nombre o la cinta dicen «128», se abre en ese modelo.
- **ZX81:** `.p`, `.p81`, `.t81` y `.tzx`. A los `.p` que no arrancan solos se les escribe `RUN`.
- **Amstrad CPC:** `.dsk`, `.cdt`, `.sna`, `.tap` y los cartuchos `.cpr`, que se abren con el modelo 6128+.
- **Commodore 64:** `.d64`, `.g64`, `.d71`, `.d81`, `.x64`, `.nib`, `.t64`, `.tap`, `.prg`, `.p00` y `.crt`.

- **MSX:** `.rom`, `.mx1`, `.mx2`, `.dsk` y `.cas`. Los cartuchos van sin BIOS: [[D66 MSX con una BIOS libre]].
- **Amiga:** `.adf`, `.adz`, `.dms`, `.ipf` y `.fdi` en disquete; `.hdf`, `.hdz` y `.lha` en disco duro, y también las carpetas de WHDLoad metidas en un `.zip`. Con «AGA» en el nombre se abre un Amiga 1200.
- **Sharp X68000:** `.dim`, `.xdf`, `.hdm`, `.2hd`, `.88d`, `.d88`, `.dup` e `.img`.

Valen también las listas `.m3u`, aunque sus discos estén en otra carpeta.

En Amstrad, Commodore, MSX, Amiga y X68000, los discos del juego que haya en el `.zip` o sueltos se pasan todos en una lista (`images`, en `Loader`). → [[D65 Las partes de un juego, juntas]]

## Los juegos en CD
Saturn, Mega-CD, PC Engine CD, Neo Geo CD y 3DO abren `.chd` y `.cue` con sus `.bin`. Saturn, Mega-CD y 3DO, también `.iso`. Todas menos Neo Geo CD, listas `.m3u`. No valen `.ccd` ni `.mds`.

Cómo se cambia de disco: [[D59 Cambiar de disco reabriendo el juego]].

## Arcade y NAOMI
Son las únicas en las que el `.zip` es el propio juego (`WHOLE`). No se abre ni se le cambia el nombre, que es una clave corta como «sf2». El título sale de las listas `arcade.tsv` y `naomi.tsv`: [[Nombres de los juegos]].

## Los juegos de PlayStation 2
Además de `.iso` y `.chd`, valen `.bin`, `.cso`, `.zso`, `.img`, `.mdf` y `.nrg`, que son los que abre su emulador. Los juegos que salieron en CD suelen venir en `.bin`, solo o con un `.cue`.
- El `.cue` no se usa: el emulador abre el `.bin`.
- Las pistas de música («Track 2», «Track 3»…) no salen como juegos.
- La BIOS también es un `.bin`. Si está en la carpeta de los juegos, tampoco sale.
