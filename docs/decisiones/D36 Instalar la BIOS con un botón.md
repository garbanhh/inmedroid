---
tipo: decision
tags: [decision, emuladores]
resumen: "La BIOS se elige con el selector de archivos y la app la reconoce por dentro y la coloca"
creada: 2026-12-23
actualizada: 2026-12-24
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
| PlayStation 2 | Obligatoria |
| NES | Los juegos de disco de Famicom (`.fds`) |
| Arcade | Neo Geo y alguna placa más |
| Super Nintendo | Solo los juegos de Satellaview: [[D47 Satellaview con su BIOS y un solo nombre]] |
| NAOMI y Atomiswave | Casi todos los juegos la llevan dentro |
| Atari 5200 | Opcional: algún juego más va bien |
| PlayStation y Dreamcast | Opcional: algún juego va mejor |
| Game Boy, Game Boy Color, Game Boy Advance, Mega Drive, Master System, Game Gear y Atari Lynx | Opcional: el logo al encender. En las de Sega se activa solo su ajuste |

Nintendo DS no sale: su emulador lleva lo que necesita y no usaría los archivos. Las demás no la piden.

## Cómo se reconoce (`Bios.kt`)
**Por lo que lleva dentro, no por el nombre**, que puede ser cualquiera.

| Consola | Qué se mira |
|---|---|
| PlayStation 2 | De 4 a 8 MB, con el índice que empieza por `RESET` y lleva `ROMVER`. Es lo mismo que mira el emulador |
| PlayStation | 512 KB y la firma de Sony |
| Game Boy, Color y Advance | Tamaño exacto y primeros bytes |
| Mega Drive | 2 KB y la palabra `SEGA` |
| Satellaview | 1 MB y las palabras «Satellaview BS-X» en su sitio |
| NES, Dreamcast, Master System, Game Gear, Atari 5200 y Lynx | Solo el tamaño: por dentro no tienen una marca clara |
| Arcade, NAOMI y Atomiswave | El nombre del `.zip`, o los archivos que lleva |

- Si viene en `.zip`, `.7z` o `.rar`, se saca.
- Se pueden elegir varios archivos a la vez.
- Se guarda con el nombre que espera el emulador, y con otro nombre hasta que está entera.
- Si no vale, se dice por qué. Si es de la primera PlayStation y hace falta la de la 2, también.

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
