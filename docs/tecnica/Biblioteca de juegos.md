---
tipo: tecnica
tags: [tecnica]
resumen: "Cómo se lee la carpeta de juegos y cómo se sabe de qué consola es cada uno"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Biblioteca de juegos

`Library.kt` lee la carpeta que se elige con el selector de Android (SAF). La recorre hasta cinco niveles, cuatro carpetas a la vez.

## Cómo se reconoce un juego
1. Por la carpeta: `SNES`, `Super Nintendo` y `sfc` son lo mismo (`aliases` en `Model.kt`).
2. Por la extensión, si es exclusiva de una consola. Ver [[Consolas y marcas]].

El título sale del nombre del archivo sin lo que va entre paréntesis. Antes se limpia: [[Nombres de los juegos]]. En Arcade y NAOMI sale de una lista: `dkong` es «Donkey Kong». En NES, Game Gear, SG-1000, SuperGrafx, ColecoVision, Channel F y MSX, también, si el nombre es de los cortos.

## Casos que se cuidan
- **Varios discos:** si hay un `.m3u`, el juego sale una vez y sus discos se esconden, aunque estén en otra carpeta. Solo los que nombra, por su ruta: otro que se llame igual en otro sitio sigue saliendo. Sin `.m3u` también sale una vez, y los discos se pasan juntos al emulador (`Loader` fabrica la lista) en PlayStation, PlayStation 2, Dreamcast, GameCube y Wii, Mega-CD, Saturn, PC Engine CD, 3DO, Amstrad CPC y Commodore 64. En ZX Spectrum y ZX81 se abre una parte cada vez: [[D65 Las partes de un juego, juntas]]. → [[D59 Cambiar de disco reabriendo el juego]]
- **Varias versiones:** el juego sale una vez. → [[Versiones de un juego]]
- **Carpeta BIOS:** no se busca ningún juego dentro.
- **BIOS de placas de Arcade** entre los juegos: no salen en la lista.
- **Una sola consola:** se puede elegir directamente su carpeta.
- **`Copias de Inmedroid`:** son las copias de seguridad, y no se busca nada dentro.
- **Colecciones de Batocera y parecidas:** sus imágenes, vídeos y fichas no cuentan como juegos ni suman en el espacio.

## La lista en memoria
`Index` deja un archivo por juego ([[Versiones de un juego]]) y reparte los juegos por consolas, y aparte los instalados y los de la nube. Se rehace en segundo plano cuando cambia la lista, nunca al pulsar un botón. → [[D26 La biblioteca repartida de antemano]]

- `place` dice el puesto de un juego buscando por mitades.
- `search` mira todos los nombres y los ordena: [[D39 Se busca por palabras]].
- `spanish` dice si alguna versión de un juego está en español: [[D54 Solo en español]].
- `Rows` son las filas por las que se mueve la marca; cada una se calcula al pedirla.

Todas las listas van en el orden de `Library.ORDER`.

## Un juego que cambia de sitio
Los favoritos, las listas y lo jugado se apuntan con la dirección del juego, y al moverlo a otra carpeta cambia. Después de cada lectura, los que ya no están donde estaban se buscan entre los que hay (`follow`, en `Follow.kt`): el de la misma consola y el mismo nombre se queda con todo. Si hay varios, tiene que ser uno de los que acaban de aparecer: una copia que ya estaba antes no es el juego que se ha movido. De los que queden, el de la carpeta más parecida.

Hay muchos `disc.gdi`, cada uno en su carpeta: con esos el nombre no basta. Vale si la carpeta se llama igual, o si ha desaparecido uno solo y ha aparecido otro. Lo que no se encuentra se deja apuntado como estaba: puede que solo falte la tarjeta.

## Lo que se guarda
La lista ya preparada va a `biblioteca.tsv`, que se escribe aparte y se cambia por la buena al acabar: consola, dirección, archivo, título, clave de orden y, si es distinto del archivo, el nombre que tenía en la nube ([[D35 El juego se llama como en la nube]]). La de la nube va aparte: [[D32 La lista de la nube se guarda preparada]].

Si se aprende una marca nueva, o cambia la forma de poner los títulos (`LIST`, en `App.kt`), se ponen todos otra vez.

Al abrir la app se enseña esa lista y después se mira la carpeta de verdad. Al volver de otra app, solo se vuelve a mirar si ha pasado un rato, en proporción a lo que tardó la última vez. Nunca antes de que esté puesta la lista guardada.

## Reglas
- La carpeta se lee; solo se escribe para guardar lo que se descarga. → [[D12 La carpeta de juegos solo se lee]]
- Las direcciones de los juegos se construyen a mano a partir de la raíz: pedírselas a Android una a una era mucho más lento.
- El orden es por clave y luego por dirección, para que salga siempre igual.
