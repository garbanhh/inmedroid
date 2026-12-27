---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "La pieza propia en C que arregla lo que LibretroDroid no hace con los emuladores grandes"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Puente

`cpp/puente.c` se coloca entre LibretroDroid y el núcleo y cambia unas pocas funciones **mientras la app está en marcha**, en la tabla de enlaces de cada biblioteca (GOT). Así no hay que mantener una versión propia de LibretroDroid. → [[D08 Un puente propio]]

## Qué arregla
| Problema | Qué hace el puente |
|---|---|
| Los juegos de disco pesan gigas y Android no da su ruta, solo el archivo ya abierto | Da al núcleo la ruta de un **archivo hueco** del mismo tamaño y, cuando lo abre, lo cambia por el de verdad, en solo lectura |
| Pantalla negra en Dreamcast y otros | Quita los ajustes gráficos que el núcleo deja puestos y pinta con sus propios búferes |
| LibretroDroid destruye la pantalla del núcleo al cambiar de tamaño | Le da una pantalla fija que solo crece |
| Dolphin no asigna botones si no sabe qué mandos hay | Se lo dice |
| Dolphin no deja cambiar de disco: lo ofrece de una forma más moderna que LibretroDroid no conoce | La traduce a la antigua, que empieza igual |
| Sonido a tirones y juegos a cámara lenta si la pantalla no llega a tiempo | Hace alguna vuelta de más sin pintarla, si ayuda, y sigue los cambios de 60 a 50 imágenes por segundo |
| Los emuladores preguntan si la imagen se va a ver y cómo va de lleno el sonido, para no trabajar de más, y LibretroDroid no contesta | Les contesta |
| Nintendo 64 se cierra al guardar o cargar si dibuja aparte: pide algo que LibretroDroid no contesta, y no lo comprueba | Le contesta con algo que no hace nada |
| En Nintendo 64 se perdían imágenes ya dibujadas: si la vuelta siguiente no trae nada nuevo, el emulador no lo dice | Enseña la que estaba esperando |
| Saturn se cierra al guardar: el emulador pide un archivo temporal (`tmpfile`), Android no deja crearlos donde los pone, y no lo comprueba | Se lo da en la carpeta de paso de la app |
| Los `.chd` antiguos se dan por malos en Neo Geo CD, PC Engine CD y 3DO | Al leerlos, les añade detrás una nota de 25 bytes con lo que mide cada sector, y hace que el principio apunte a ella. El archivo no se toca |
| LibretroDroid solo sabe de mandos, y los ordenadores necesitan un teclado | Le cuenta al emulador qué teclas están apretadas, y se encarga de que duren lo bastante: [[Teclado]] |
| Los discos y cintas de Commodore 64 tardan mucho en cargar, y el emulador pide ir deprisa de una forma que LibretroDroid no conoce | Mientras lo pide, hace todas las vueltas que caben entre dos imágenes, sin sonido |
| Intellivision iba a un tercio de su velocidad y sin sonido: su emulador lo da muestra a muestra, y LibretroDroid no lo recoge, solo apunta un error por cada una | Las junta y las entrega de golpe (`my_drop`) |
| Los juegos de ratón de X68000 no se pueden manejar: el emulador solo entiende un ratón, y LibretroDroid no lo tiene | Le cuenta cuánto se ha movido el joystick derecho y si están apretados L2 y R2 |
| Al cambiar de disco en X68000, el juego se cerraba. El emulador entrega sus funciones de disco en una hoja que tira después, y LibretroDroid se queda apuntando a ella | Guarda su propia copia de la hoja |
| Cuando un emulador falla, Android a veces cierra también Inmedroid | El proceso del juego termina él solo |

## Las vueltas de más
LibretroDroid llama una vez por cada imagen de la pantalla. Si el juego se ha atrasado, `my_run` hace alguna vuelta de más y solo enseña la última. → [[D69 Solo se dibuja lo que se va a ver]]

- **No se dibujan.** Antes de cada vuelta, `turn` apunta si se va a ver. Con eso contesta a `GET_AUDIO_VIDEO_ENABLE`, que preguntan los de Super Nintendo, Mega Drive, Arcade (FinalBurn Neo), PC Engine y Jaguar. A los que se guían por el sonido (`SET_AUDIO_BUFFER_STATUS_CALLBACK`: MAME, 32X y otros) les dice que se está quedando vacío, y se saltan esa imagen.
- **Tampoco se suben a la gráfica** las de los emuladores que dibujan con el procesador (`hold`). Se guarda una copia, por si la vuelta que sí se enseña no trae ninguna nueva.
- **Solo si ayudan.** `weigh` mira cada ocho décimas de segundo a qué velocidad va el juego y cuántas imágenes se ven. Si no va fluido, prueba con hasta cuatro vueltas por imagen, con dos y con una, y se queda la mejor. Lo apunta en el registro: «vueltas de más: con 4, 0,79; con 2, 0,77; con 1, 0,88. Se queda 1». Al repetir, `known` se salta los topes que iban mucho peor, menos una vez de cada cuatro.
- **LibretroDroid ya no pide vueltas por su cuenta.** En los juegos que no van al ritmo de la pantalla pedía dos si se atrasaba, sin decir cuál se iba a ver. Ahora siempre pide una (`my_advance`).
- **Con el juego acelerado** (×2 y ×3) solo se dibuja la que se enseña (`Puente.fast`).

Para contar las imágenes perdidas, a los emuladores que no dibujan se les apunta la parte que suelen traer nueva: un juego de 30 imágenes por segundo no pierde nada si se salta la repetida.

## Medir la velocidad
Para [[Optimizar un juego]], el puente puede parar el juego en la imagen que tiene (`still`), correr todo lo que puede y apuntar lo que tarda cada imagen (`race` y `times`), y contar mientras se juega cuántas se han hecho, cuántas no se han llegado a ver y cuánto sonido ha salido (`pulse`).

Para el [[Panel de datos]], `view` da el tamaño de la imagen y lo que ha durado cada una de las últimas 240. Se apunta al enseñar una imagen nueva; más de un segundo no cuenta, porque es que el juego ha estado parado.

## Cargar deprisa
VICE avisa de cuándo está cargando un disco o una cinta (`SET_FASTFORWARDING_OVERRIDE`) y pregunta si se le está haciendo caso. Mientras dura (`rush`), el puente mide lo que cuesta cada vuelta del emulador y hace las que caben en siete décimas partes del tiempo entre dos imágenes, hasta 60 (`hurry`). Solo se enseña la última, y sin sonido, que sería un pitido.

Solo se contesta en los ordenadores (`Puente.rush`). A los demás emuladores se les dice lo de siempre, para no cambiar cómo van.

Un disco que a los 25 segundos seguía cargando arranca ahora en unos 6, en la consola virtual. Los otros tres ordenadores tienen además su propia carga rápida, en la pestaña «Consola».

## Lo que hay que saber antes de tocarlo
- Los fallos se vigilan (`watch_faults`) **antes** de cargar el emulador y una sola vez. Dolphin, PPSSPP, Flycast y otros usan esos mismos fallos para ir más rápido: tienen que atenderlos ellos primero.
- `Puente.ready()` se llama **antes** de cargar el núcleo; `Puente.attach()`, **después**.
- No hay límite de archivos por juego. Antes eran 128, y los que pasaban de ahí se quedaban huecos sin decirlo.
- Cada vez que el núcleo abre el juego se pide un archivo nuevo, para que cada lector lleve su propia posición.
- Si LibretroDroid cambia de versión, hay que comprobar que siguen existiendo las funciones que se sustituyen: `prepare()` tiene que devolver 4.
- `Puente` aparece en `proguard-rules.pro`: el código en C lo llama por su nombre y, sin eso, R8 lo quitaría.

Cómo se descubrió cada cosa: [[v0.6 Todos los emuladores dentro]] y [[Problemas y soluciones]].

## Devolver memoria
`Puente.trim` no tiene que ver con los emuladores: le dice a Android que recupere la memoria que la app ha soltado. Está aquí porque solo se puede pedir desde C. La usa la nube. → [[D31 Telegram se lee por tandas]]
