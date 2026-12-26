---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Cómo se descargan, dónde quedan y qué ajustes se les pone"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Emuladores

Son núcleos de Libretro que se ejecutan dentro de la app. Qué usa cada consola y por qué: [[Consolas y marcas]]. Por qué van dentro: [[D07 Emuladores dentro de la app]].

## Descarga
- Salen del [servidor oficial de Libretro](https://buildbot.libretro.com/), en la versión del procesador de la consola.
- Se descargan la primera vez que hacen falta, o todos juntos desde Ajustes.
- La versión instalada se apunta con su fecha y código; con eso se sabe si hay una más nueva.
- El código manda más que la fecha: Libretro publica cada día el mismo emulador con fecha nueva, y eso no es una actualización.
- **Al actualizar se guarda el que había,** en `<nombre>.so.antes`, para poder volver a él. → [[D44 Volver al emulador anterior]]
- Que han llegado bien lo comprueba el propio `.zip` al leerlo entero. El código de la lista del servidor no sirve: cuando publican dos versiones el mismo día, la lista y el archivo no coinciden durante horas.

Algunos necesitan archivos propios (`Extra`): PPSSPP y Dolphin, un `.zip` del mismo servidor; ARMSX2, unos archivos sueltos de su código oficial.

Los que se pueden elegir desde el menú están en [[Ajustes de los emuladores]].

## Ajustes que importan
Estos los pone la app siempre, y no salen en el menú. Cada uno costó encontrarlo. No tocar sin probar:

| Emulador | Ajuste | Sin él |
|---|---|---|
| Flycast | `reicast_vblank_pacing` | Los juegos de 30 imágenes van al doble y el sonido llega a golpes |
| Flycast | `reicast_per_content_vmus` | El juego dice que no hay tarjeta de memoria |
| melonDS DS | `melonds_jit_fast_memory` apagado | Pantalla negra en Android |
| ARMSX2 y Azahar | OpenGL en vez de Vulkan | LibretroDroid solo pinta con OpenGL |
| Virtual Boy | `vb_right_analog_to_digital` | El joystick derecho no hace de segunda cruceta |
| Beetle PCE (PC Engine) | El mando se le enchufa al empezar (`plug`) | Abre el juego y no hace caso a ningún botón |
| Genesis Plus GX (SG-1000) | El juego se le da como `.sg` | Lo toma por uno de Mega Drive |
| Beetle PCE (SuperGrafx) | El juego se le da como `.sgx` si lleva «(SGX)» | Solo reconoce los cinco oficiales |
| Beetle Cygne (WonderSwan) | `wswan_rotate_display` de pie, según el juego | La imagen sale tumbada |
| Virtual Jaguar | `virtualjaguar_enhancement_profile` en `performance` | Sube la definición a los juegos que conoce, y van lentos |
| O2EM | `o2em_bios`, con la que haya puesta | Pide solo la americana, aunque esté la europea |
| VICE (Commodore 64) | A y B cambiados, y sin sus atajos de Select ni de la barra | Dispara con B, y Select saca su propio teclado encima del nuestro |
| VICE | `vice_autoloadwarp` en `mute`, y la carga rápida del [[Puente]] | Los discos tardan lo que tardaban entonces |
| VICE y Caprice32 | Dos mandos enchufados al empezar (`padType`) | Abren el juego y solo hacen caso al teclado |
| Caprice32 | `cap32_combokey` apagado | Select saca su propio teclado |
| Caprice32 (GX4000) | `cap32_model` en `6128+` con los `.cpr` | Los cartuchos no arrancan |
| Fuse | `fuse_auto_machine`, y una sola cinta cada vez (`one`) | Los juegos de 128K se abren en el de 48K |
| blueMSX | El archivo que describe el ordenador se escribe cada vez (`Msx.machine`) | No arranca nada, o arranca un modelo sin su disquetera |
| blueMSX (los dos Snatcher) | `bluemsx_additional_cart`, según el nombre (`Msx.sound`) | Les falta el cartucho de sonido con el que venían. En la presentación de Snatcher se oye igual de fuerte con él y sin él: no se sabe todavía en qué parte se nota |
| PUAE (Amiga) | A y B cambiados, y sin sus atajos de Select ni de la barra | Dispara con B, y Select saca su propio teclado |
| PUAE | `puae_model` en `A1200` si el nombre lleva «AGA» | Los juegos de ese modelo no arrancan |
| PUAE | `puae_floppy_write_redirect` | Lo que se graba en el disquete se pierde al salir |
| px68k (Sharp X68000) | Sin recordar los últimos discos ni sus atajos de L2 y R2 | Mete los discos del juego anterior, y L2 abre su propio menú |
| px68k | `px68k_disk_drive` justo antes de cada cambio de disco | Todos van a la misma disquetera: [[D67 Las dos disqueteras a la vista]] |
| Azahar y Citra | Mismos ajustes, valores con distinto nombre | Se cierra al abrir |
| Genesis Plus GX (Mega-CD) | `system_bram` y `cart_bram` en `per game` | Todos los juegos comparten 8 KB, y se llenan |
| NeoCD | `neocd_per_content_saves`, y se borra `neocd.srm` al abrir | Un juego nuevo empieza con la memoria de otro |
| Beetle PCE (PC Engine CD), YabaSanshiro y Opera | Un solo disco cada vez (`one`) | Se quedan en el primero, o no abren: [[D59 Cambiar de disco reabriendo el juego]] |
| YabaSanshiro | Un relleno en su memoria | Algún juego cree que está llena: [[D60 La memoria de Saturn siempre con sitio]] |

## Los discos `.chd` antiguos
NeoCD, Beetle PCE y Opera los leen con una pieza nueva de Libretro (`rchd`). Con los de las versiones 3 y 4, que son muchos de los que hay, no sabe cuánto mide cada sector y los da por malos. El [[Puente]] les enseña el disco con ese dato puesto. Lo marca `old` en `CORES`. Genesis Plus GX y YabaSanshiro usan el lector de siempre (`libchdr`), que no tiene ese problema.

Si `rchd` se arregla, `old` sobra: con el dato repetido no pasa nada.

## El MSX se monta pieza a pieza
blueMSX no trae el ordenador hecho: lee en un archivo qué lleva y de dónde sale su BIOS. La app lo escribe antes de cada juego, con las BIOS que haya puestas o con C-BIOS: [[D66 MSX con una BIOS libre]]. Descarga del código oficial, uno a uno, solo sus listas de juegos y C-BIOS.

## Los juegos de Amiga para disco duro
Vienen de tres formas, y las tres se abren: `.lha`, `.hdf` y una carpeta dentro de un `.zip`. En la última, `Loader` la saca entera y busca el archivo con el que arranca, que acaba en `.slave` (`slaveOf`).

PUAE deja además un disquete en blanco de 2 MB por cada disco que se mete, por si el juego graba. Casi ninguno graba, y con pocos juegos eran cientos de megas: al abrir el siguiente se quitan los que siguen en blanco (`sweepDisks`). Los que tienen algo no se tocan.

## El de respaldo
- Arcade: si FinalBurn Neo no abre un juego, se prueba solo con MAME 2003-Plus. FinalBurn no falla: dibuja un aviso, y la app lo reconoce mirando la imagen.
- 3DS: en procesadores que no son ARM se usa Citra, porque Azahar no existe para ellos.

## La BIOS de NAOMI y Atomiswave
Flycast la busca **por el nombre del archivo**: primero en su carpeta (`dc`) y después junto al juego. Casi todos los juegos la llevan dentro de su `.zip`, pero ahí no la mira, y se queda en «cannot load BIOS».

Por eso `Loader` le enseña, al lado del juego, un archivo con cada nombre posible (`naomi.zip`, `awbios.zip`…, en `SEGA_BOARDS`). Si en la carpeta hay uno de verdad, es ese; si no, es el propio juego. No ocupa nada: son enlaces, no copias.

Se descartó sacar la BIOS del juego y guardarla aparte: había que saber de qué placa es cada uno, y enlazar el propio juego hace lo mismo.

Las partidas guardadas de un núcleo no valen en otro, así que cada uno tiene las suyas.

Relacionado: [[Ajustes de los emuladores]], [[Puente]], [[Partida]], [[Mandos]].
