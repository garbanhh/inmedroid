<img src="logo.png" width="140" alt="">

# Inmedroid

Una pantalla de inicio para consolas portátiles con Android que hace fácil jugar a lo retro: eliges tu carpeta de juegos y ella sola los ordena por consola, prepara el emulador de cada una y busca las carátulas.

- Todo se maneja con los botones de la consola, sin desplazar la pantalla.
- Las consolas van por marcas: eliges Nintendo, Sega, Sony, Atari, Arcade, Ordenadores… en la lista de la izquierda, y a la derecha ves sus consolas y sus juegos.
- Si guardas juegos en la nube, eliges si se ven todos, solo los instalados o solo los de la nube.
- Los emuladores funcionan dentro de la app. Se descargan solos la primera vez que hacen falta.
- La partida se guarda al salir y sigue donde estaba.
- Los ordenadores antiguos llevan su teclado en pantalla, que se maneja con los botones y no tapa el juego.
- Guarda una copia de tus partidas, ajustes y favoritos en la tarjeta, para recuperarlos o llevarlos a otra consola.
- Repasa la consola y dice qué falla: juegos dañados, a medias o repetidos, emuladores dañados o que faltan, BIOS y poco espacio.
- Si un juego va lento, un botón busca los ajustes que mejor le van, midiendo el momento en que más le cuesta a tu consola.
- Dice cuánto has jugado a cada juego.
- Letra grande, mucho contraste y sin animaciones, para quien lo necesite.
- Haces tus propias listas de juegos, y puedes ver solo los que están en español.
- Puede traer los juegos que guardas en un grupo de Telegram, de uno en uno y cuando los eliges.
- Se actualiza sola: cuando hay una versión nueva, aparece un botón en Inicio.

**No incluye juegos ni archivos de las consolas.** Pon los tuyos.

## Instalarla

Descarga el archivo `.apk` de la [última versión](https://github.com/garbanhh/inmedroid/releases/latest) y ábrelo en la consola. Hace falta Android 8 o posterior.

## Consolas

NES, Game Boy, Game Boy Color, Game Boy Advance, Super Nintendo, Nintendo 64, GameCube y Wii, Nintendo DS, Nintendo 3DS, Virtual Boy, SG-1000, Master System, Mega Drive, Mega-CD, 32X, Game Gear, Saturn, Dreamcast, PlayStation, PlayStation 2, PSP, Atari 2600, 5200 y 7800, Atari Lynx, PC Engine y SuperGrafx, PC Engine CD, Neo Geo CD, Neo Geo Pocket, 3DO, WonderSwan, Arcade, NAOMI y Atomiswave, Atari Jaguar, Game & Watch, Pokémon Mini, ColecoVision, Intellivision, Odyssey 2, Channel F, Vectrex, Supervision y Uzebox.

Y ordenadores: ZX Spectrum, ZX81, Amstrad CPC (con la consola GX4000), Commodore 64, MSX (los dos primeros modelos), Amiga (con la consola CD32) y Sharp X68000.

Las más modernas necesitan una consola potente. PlayStation 2 solo funciona en consolas de 64 bits. PlayStation 2, Saturn, Mega-CD, PC Engine CD, Neo Geo CD, ColecoVision, Intellivision, Odyssey 2 y Sharp X68000 piden la BIOS de la consola, que tienes que poner tú: hay un botón para eso. También los discos y cintas de MSX, y muchos juegos de Amiga.

## Tus juegos en Telegram

Si tienes una copia de tus juegos en un grupo de Telegram, con un tema por consola, Inmedroid los enseña junto a los demás con una nube. Al elegir uno, se descarga en tu carpeta de juegos y se puede jugar. Después se puede quitar de la consola: en Telegram sigue estando.

1. En [my.telegram.org](https://my.telegram.org), entra con tu número y abre «API development tools». Rellena el nombre con `Inmedroid` y elige Android.
2. Copia los dos datos que salen, `api_id` y `api_hash`, en un archivo llamado `telegram.txt` dentro de tu carpeta de juegos. Son como una contraseña: no los compartas.
3. En la app, abre Ajustes → Nube → Telegram y lee el código con el móvil (en Telegram, Ajustes → Dispositivos).

- **Solo lee.** La app no puede escribir, cambiar ni borrar nada en Telegram: lo que puede pedir está en una lista cerrada, en [Td.kt](app/src/main/java/app/cartucho/Td.kt).
- **Solo grupos tuyos o pequeños y privados.** Aparecen los grupos y canales que has creado o administras, y los grupos privados de hasta 100 personas en los que estás, como uno de amigos. Los grupos públicos, los canales de otros y los grupos grandes no aparecen.
- **Todo se queda en la consola.** La clave y la sesión no salen de ahí, ni entran en las copias de seguridad de Android. La sesión se puede cerrar desde la app o desde el móvil.
- Los `.zip`, `.7z` y `.rar` se descomprimen al descargarlos y solo se queda el juego. Los partidos en trozos (`.001`, `.002`… o `.part1.rar`, `.part2.rar`…) se juntan solos.
- Los juegos de Nintendo 3DS cifrados no se pueden abrir, y la app no les quita el cifrado.

La pieza oficial de Telegram pesa más que la app, así que se descarga la primera vez que se usa. La fabrica GitHub a partir del código original con [esta tarea](.github/workflows/tdlib.yml).

## Compilarla

Con el SDK de Android y su NDK 29:

    gradle assembleDebug
    gradle testDebugUnitTest

Las versiones publicadas llevan una firma que no está aquí. Una copia compilada por ti tendrá otra, así que Android no la instalará encima de la publicada.

Cada versión se publica con dos archivos: el `.apk` y `version.txt`, que es lo que la app lee para saber si hay una nueva. `herramientas/publicar.sh` hace los dos.

## Documentación

En la carpeta [docs](docs/Inicio.md) está todo lo demás: cómo funciona cada parte, las decisiones y sus motivos, la historia de cada versión y cómo se prueba y se publica. Son notas enlazadas para abrirlas con Obsidian.

## Licencia

El código de Inmedroid es software libre con licencia [GPL 3.0](LICENSE), la misma que [LibretroDroid](https://github.com/Swordfish90/LibretroDroid), la pieza que ejecuta los emuladores.

También usa Jetpack Compose, Apache Commons Compress y ZXing (Apache 2.0), XZ for Java (0BSD), [libarchive](https://www.libarchive.org) (BSD) con [libarchive-android](https://github.com/zhanghai/libarchive-android) (Apache 2.0) y, para Telegram, [TDLib](https://github.com/tdlib/td) (Boost 1.0) con OpenSSL (Apache 2.0). Los emuladores son núcleos de [Libretro](https://www.libretro.com), cada uno con su propia licencia; no están en este repositorio y la app los descarga de su página.

Las imágenes no llevan la licencia del código:

- Fotos de las consolas: Evan-Amos, en Wikimedia Commons. Son de dominio público, salvo las de Super Nintendo (SNES-Mod1-Console-Set), Dreamcast (Dreamcast-Console-Set), SG-1000 (Sega-SG-1000-Console-Set), Atari 7800 (Atari-7800-Console-Set), PC Engine CD (TurboDuo-Console-Set), 3DO (3DO-FZ1-Console-Set), Atari Jaguar (Atari-Jaguar-Console-Set), Odyssey 2 (Magnavox-Odyssey-2-Console-Set), Intellivision (Intellivision-Console-Set), Vectrex (Vectrex-Console-Set) y ZX81 (Sinclair-ZX81), con licencia [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0). Se han reducido de tamaño. La de Game Boy Color la recortó Gunnar.offel, la de ColecoVision, OliverGalvin, y a las de NES, Nintendo 3DS, 32X y Supervision se les ha quitado el fondo.
- Foto de Pokémon Mini: Sesu Prime, en Wikimedia Commons (Pokemon mini), con licencia [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0). Se ha reducido.
- Fotos de ZX Spectrum y Amstrad CPC: Bill Bertram, en Wikimedia Commons (ZXSpectrum48k y Amstrad CPC464), con licencia [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5). Se han reducido y se les ha quitado el fondo.
- Foto de Amiga: Bill Bertram, en Wikimedia Commons (Amiga500 system), con licencia [CC BY-SA 2.5](https://creativecommons.org/licenses/by-sa/2.5). Se ha reducido y se le ha quitado el fondo.
- Foto de Sharp X68000: htomari, en Wikimedia Commons (Sharp X68000 XVI), con licencia [CC BY-SA 2.0](https://creativecommons.org/licenses/by-sa/2.0). Se ha reducido y se le ha quitado el fondo.
- Foto de MSX: Doppelgangland y Ubcule, en Wikimedia Commons (Sony HitBit HB-10P). Es de dominio público.
- La imagen de Uzebox es un dibujo propio.
- Foto de NAOMI: Coentor, en Wikimedia Commons (Del Tilt al Byte - 13), con licencia [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0). Se ha recortado.
- Logotipos de Nintendo, Sega, Sony, Atari, NEC, SNK y 3DO: Wikimedia Commons ([Nintendo](https://commons.wikimedia.org/wiki/File:Nintendo_red_logo.svg), [Sega](https://commons.wikimedia.org/wiki/File:SEGA_logo.svg), [Sony](https://commons.wikimedia.org/wiki/File:Sony_logo.svg), [Atari](https://commons.wikimedia.org/wiki/File:Atari_logo.svg), [NEC](https://commons.wikimedia.org/wiki/File:NEC_logo.svg), [SNK](https://commons.wikimedia.org/wiki/File:SNK_logo.svg), [3DO](https://commons.wikimedia.org/wiki/File:3DO_Logo.svg)), de dominio público. Son marcas registradas de sus dueños, que no tienen relación con este proyecto.
- Ilustración de Arcade: publicdomainq, licencia CC0, sin su fondo.

Las carátulas vienen del archivo de [Libretro](https://github.com/libretro-thumbnails) y pertenecen a los dueños de cada juego. Los nombres de los juegos de Arcade salen de las listas de FinalBurn Neo y MAME 2003-Plus, los de NAOMI y Atomiswave, de la de Flycast, y los nombres cortos de NES, Game Gear, SG-1000, SuperGrafx, ColecoVision, Channel F y MSX, de las de FinalBurn Neo.

Inmedroid no tiene relación con los fabricantes de las consolas ni con los autores de los emuladores. Usa la API de Telegram, pero no es una app oficial de Telegram.
