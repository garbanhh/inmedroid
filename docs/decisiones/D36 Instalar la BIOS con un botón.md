---
tipo: decision
tags: [decision, emuladores]
resumen: "La BIOS se elige con el selector de archivos y la app la reconoce por dentro y la coloca"
creada: 2026-12-23
actualizada: 2026-12-26
estado: vigente
---
# D36 · Instalar la BIOS con un botón

**Decisión:** hay un botón «Instalar BIOS». Se elige el archivo y la app comprueba que lo es y lo pone donde lo busca el emulador. La app **no trae ninguna BIOS ni la busca en internet**.

## Por qué
Antes había que crear una carpeta llamada `BIOS` junto a la de los juegos, y nada en la app lo contaba hasta que un juego de PlayStation 2 fallaba. Además, los ajustes de un emulador sin abrir un juego existían, pero estaban escondidos detrás de Ajustes → Juegos → Emuladores → Y.

## Dónde sale
- **En los ajustes de la consola**, lo primero de la pestaña «Consola», con «Puesta» o «Sin poner» al lado. También con el juego abierto.
- **Al abrir un juego que la pide.** El aviso lleva el botón. Al ponerla, el juego se abre solo.
- **En la pantalla de cada emulador**, junto a «Ajustes».
- Si a un emulador instalado le falta una obligatoria, la lista de emuladores lo dice, y sus ajustes se abren ya en ese botón.

Para llegar a los ajustes basta con **X sobre una consola**, en Consolas.

## Cuáles
Solo las consolas en las que ponerla cambia algo:

| Consola | Para qué |
|---|---|
| PlayStation 2, Saturn, Mega-CD y PC Engine CD | Obligatoria |
| ColecoVision, Intellivision y Odyssey 2 | Obligatoria. En Intellivision son dos archivos, y con uno solo dice cuál falta |
| Sharp X68000 | Obligatoria. Son dos archivos |
| MSX | Los discos y las cintas. Los cartuchos no la usan: [[D66 MSX con una BIOS libre]] |
| Amiga | Los juegos de disco duro y de CD32, siempre. De los de disquete, algunos van sin ella: se abren y se avisa |
| Neo Geo CD | Se pide siempre. Alguno arranca sin ella, pero casi todos se quedan en negro |
| NES | Los juegos de disco de Famicom (`.fds`) |
| Arcade | Neo Geo y alguna placa más |
| Super Nintendo | Solo los juegos de Satellaview: [[D47 Satellaview con su BIOS y un solo nombre]] |
| NAOMI y Atomiswave | Casi todos los juegos la llevan dentro |
| Atari 5200 y Channel F | Opcional: algún juego más va bien |
| PlayStation y Dreamcast | Opcional: algún juego va mejor |
| Game Boy, Game Boy Color, Game Boy Advance, Mega Drive, Master System, Game Gear, Atari Lynx y Pokémon Mini | Opcional: el logo al encender. En las de Sega se activa solo su ajuste |

Nintendo DS no sale: su emulador lleva lo que necesita y no usaría los archivos. Las demás no la piden, y 3DO tampoco sale: su emulador arranca los juegos sin ella.

## Cómo se reconoce (`Bios.kt`)
**Por lo que lleva dentro, no por el nombre**, que puede ser cualquiera.

| Consola | Qué se mira |
|---|---|
| PlayStation 2 | De 4 a 8 MB, con el índice que empieza por `RESET` y lleva `ROMVER`. Es lo mismo que mira el emulador |
| PlayStation | 512 KB y la firma de Sony |
| Saturn | 512 KB y las palabras `SEGA SEGASATURN` |
| Mega-CD | 128 KB, la cabecera de Sega y la palabra `BOOT`. La última letra de la cabecera dice la zona, y con ella se le da el nombre |
| Neo Geo CD | 512 KB y el principio que llevan todos sus programas, también con los bytes cambiados de dos en dos |
| PC Engine CD | La suma (CRC) de las dos versiones que valen, la japonesa y la americana de la tarjeta 3. Pueden traer 512 bytes de más delante |
| Game Boy, Color y Advance | Tamaño exacto y primeros bytes |
| Mega Drive | 2 KB y la palabra `SEGA` |
| Satellaview | 1 MB y las palabras «Satellaview BS-X» en su sitio |
| NES, Dreamcast, Master System, Game Gear, Atari 5200 y Lynx | Solo el tamaño: por dentro no tienen una marca clara |
| ColecoVision, Intellivision, Odyssey 2, Channel F y Pokémon Mini | La suma (CRC) de las conocidas. Si es otra versión, vale con que se llame como debe y mida lo mismo |
| MSX, Amiga y Sharp X68000 | También la suma. Si es otra, el nombre **y** el tamaño: corren archivos minúsculos que se llaman igual y no son |
| Arcade, NAOMI y Atomiswave | El nombre del `.zip`, o los archivos que lleva |

- Si viene en `.zip`, `.7z` o `.rar`, se saca.
- Se pueden elegir varios archivos a la vez.
- Se guarda con el nombre que espera el emulador, y con otro nombre hasta que está entera.
- Si no vale, se dice por qué. Si es de la primera PlayStation y hace falta la de la 2, también.

## Las que ya vienen con los juegos
La app no busca ninguna fuera, pero si está entre los juegos de quien la usa, la coloca ella:
- **ColecoVision** (`coleco.zip`) y **Channel F** (`channelf.zip`): vienen así en las colecciones de nombres cortos. Se miran junto al juego, en la carpeta, y en el tema de su consola, en el grupo (`KITS`). No salen en la lista como si fueran juegos.
- **Satellaview:** [[D47 Satellaview con su BIOS y un solo nombre]].

Del grupo se traen con el primer juego que se descarga (`town`, en `Telegram.kt`), y solo si no hay ya una puesta.

Desde la 0.32 hay otra manera, para todas a la vez: [[D72 Las BIOS en su propio tema]].

## Mega-CD tiene tres
Cada juego pide la de su zona: Europa, América o Japón. Se pueden elegir las tres a la vez. Si un juego no se abre y falta alguna, el aviso dice cuál («la americana, «bios_CD_U.bin»») y deja ponerla ahí (`lackingZones`).

## Qué se descartó
- **Descargarla.** Tiene derechos de autor. → [[Qué es Inmedroid]]
- **Fiarse del nombre.** Una BIOS llamada de otra manera no habría servido, y un archivo cualquiera con el nombre bueno se habría dado por válido.
- **Una pantalla solo para las BIOS.** Se pidió en los ajustes de cada consola, que es donde se busca.
- **Quitar la carpeta `BIOS`.** Sigue valiendo, para quien ya tenga su colección así.
- **Un botón para borrarla.** Poner otra con el mismo nombre la cambia.

## Consecuencias
- X sobre una consola ya no abre un juego al azar. Sigue ahí en la lista de marcas.
- Con varias de PlayStation 2, elige el emulador.

Relacionado: [[Ajustes de los emuladores]], [[Partida]], [[Pantallas y navegación]].
