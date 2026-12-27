---
tipo: tecnica
tags: [tecnica, rendimiento]
resumen: "Todo lo que se ha hecho para que vaya rápido, con las medidas y cómo repetirlas"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Rendimiento

La referencia para que un movimiento se vea fluido son **16 milésimas por imagen**. La consola virtual enseña unas 28 imágenes por segundo, así que sus números valen para comparar un antes con un después, no como tiempos de una consola real.

## Reglas
Están en [[Arquitectura]]: nada lento en el hilo que dibuja, enseñar primero lo guardado y dar prioridad a lo que se ve.

## Primera vuelta: la 0.8, con 11.000 juegos
| | 0.7 | 0.8 |
|---|---|---|
| Abrirse | 0,74 s | 0,4 s |
| Mirar la carpeta | 3,6 s | 1,3 s |
| Memoria | 156 MB | 60 MB |
| Cambiar de pestaña | 65–117 ms por imagen | sin tirones a la vista (no se apuntó el número) |
| Tamaño | 27,6 MB | 7,8 MB |

- **Versión final de verdad:** hasta la 0.7 se instalaban versiones de pruebas, que Android no optimiza. R8 quita lo que sobra.
- **Fotos** de PNG a WebP (8,5 → 0,9 MB), leídas fuera del hilo que dibuja, y las de al lado antes de llegar.
- **Lista guardada con título y clave**: sacarlos de 11.000 nombres era lo más lento al arrancar.
- **Carpeta** leída de cuatro en cuatro, reutilizando los juegos ya conocidos.
- **Solo se redibuja lo que cambia** al mover la marca, y las listas derivadas se calculan una vez.
- **Perfil de arranque** (`baseline-prof.txt`): lo que Android prepara al instalar. Se sacaba de la app en marcha con `cmd package dump-profiles`; desde la 0.13 ya no, porque caducaba. → [[D27 Preparar la app al instalarla]]
- **Carátulas a media definición** en casillas pequeñas.

## Segunda vuelta: la 0.13, con 41.000 juegos
Trabajo del hilo que dibuja por cada pulsación, en milésimas. Media de tres rondas, alternando las versiones:

| | 0.12 recién instalada | 0.13 recién instalada | 0.13 ya preparada |
|---|---|---|---|
| Pasar por las consolas | 20,2 | 10,9 | 4,6 |
| Bajar por una lista de 7.200 juegos | 10,2 | 9,6 | 3,7 |
| Cambiar de consola con R1 | 14,0 | 9,1 | 4,4 |
| Buscar, por letra | 16,4 | 11,1 | 5,1 |

Desde la [[v0.19 Los juegos grandes se abren]] se busca de otra manera y se miran todos los nombres con cada letra. Se hace aparte, sin parar el teclado: de 4 a 8 ms en el ordenador con 62.000 juegos. Falta medirlo en la consola real. → [[D39 Se busca por palabras]]

En la [[v0.24 Tus partidas a salvo]] además se ordena sin contar el artículo y se entiende el nombre de la consola. Con otros 62.000 nombres, también en el ordenador y en medio de 15 veces: 8 ms con «SIMPSONS», 17 con una sola letra y 21 con «SIMPSONS PSP».

«Ya preparada» es como queda al actualizar desde la 0.13, o al cabo de una noche cargando. → [[D27 Preparar la app al instalarla]]

| Con la consola virtual tranquila | 0.12 | 0.13 |
|---|---|---|
| Juegos a la vista al abrir | 1,0–1,3 s | 0,31–0,38 s |
| Juegos de la nube a la vista | 1,1–1,4 s | 0,7–0,8 s |

**Lo que no ha mejorado, o no se puede asegurar:**
- El tiempo por imagen sale casi igual en las dos versiones. Lo que tarda ahí es la gráfica simulada de la consola virtual, no la app. Cómo se nota en la consola real está por ver: [[Límites y pendientes]].
- La memoria en los menús tampoco cambia de forma clara: 170–180 MB en la 0.12 y 153–197 en la 0.13. Al abrir un juego, el menú sí la suelta: de 140 a 107 MB.

### Qué se hizo
- **La biblioteca, repartida de antemano** en segundo plano, y los puestos buscados por mitades. → [[D26 La biblioteca repartida de antemano]]
- **La lista de lo que Android prepara**, con reglas generales. Era lo que más pesaba. → [[D27 Preparar la app al instalarla]]
- **Solo se rehace lo que cambia.** Los colores se miran uno a uno (`Look`), la barra de abajo va en trozos, y la marca se pinta sin rehacer la casilla.
- **Al pasar deprisa por las consolas** no se montan las carátulas hasta que uno se para.
- **La cuadrícula es la misma** para todas las consolas, con la fila siguiente ya montada.
- **Carátulas** leídas a la mitad o a la cuarta parte. → [[Carátulas]]
- **La búsqueda** va en segundo plano.
- **Iconos** interpretados una sola vez.
- **Al abrir**, el archivo de la nube se lee a la vez que el de la consola, y con un lector más rápido que tolera líneas rotas.
- **Nombres** de los juegos: quitar los paréntesis ya no usa expresiones regulares (`unbracket`), y antes de mirar si un archivo es un trozo de otro se descartan los que claramente no lo son. Una prueba compara la forma nueva con la antigua en miles de nombres.

### Qué se probó y no compensó
- Dejar montada la fila siguiente y pintar la marca aparte apenas se nota en las medidas. Se queda porque no estorba.

## Tercera vuelta: la 0.15, con un grupo de verdad de 110.137 archivos
| En la consola virtual, a 640×480 | 0.14 | 0.15 |
|---|---|---|
| Memoria máxima al leer el grupo entero | 498 MB | 201 MB |
| Memoria al acabar de leer | 448 MB | 134 MB |
| Leer el grupo entero | sin medir | 6 min |
| Leer y repartir la lista guardada al abrir | — | 0,18 s |
| Nube a la vista al abrir | 0,54 s | 0,44 s |

- Leyéndolo dos veces, las dos listas salieron idénticas: ningún archivo perdido ni repetido.
- Con la cruceta apretada en una lista de 18.190 juegos, el 99 % de las imágenes tarda 21 ms o menos, y la app ocupa 127 MB con las carátulas a la vista.
- La primera vez después de actualizar, la lista se reparte de nuevo: 0,5 segundos.

### Qué se hizo
- **Leer por tandas y devolver memoria.** → [[D31 Telegram se lee por tandas]]
- **Guardar la lista ya preparada.** → [[D32 La lista de la nube se guarda preparada]]
- **Limpiar nombres sin expresiones regulares.** En Android pasan por otra biblioteca (ICU) y cada una cuesta. Con ellas la nube tardaba 1,1 segundos en salir.

### Lo que despistó
- `dumpsys meminfo` enseña tres números para la memoria nativa: la que se tiene, la que se usa y la libre. Mirar solo el total hacía pensar que TDLib perdía memoria. No era eso: estaba libre y sin devolver.

## El tema «Con detalle» frente al Clásico
Versión final ya preparada, en la consola virtual recién encendida, a 640×480 y con la biblioteca de verdad. Milésimas de trabajo por pulsación, la mediana de tres rondas de cada uno, alternadas:

| | Hilo principal, Clásico | Hilo principal, Con detalle | Dibujo, Clásico | Dibujo, Con detalle |
|---|---|---|---|---|
| Cambiar de pestaña | 4,7 | 10,8 | 4,9 | 18,3 |
| Pasar por las marcas | 3,2 | 7,3 | 18,9 | 24,5 |
| Pasar por las consolas | 4,7 | 6,6 | 6,5 | 11,8 |
| Moverse entre carátulas | 3,0 | 2,8 | 4,0 | 4,6 |
| Moverse por la lista | 2,6 | 2,6 | 3,3 | 3,4 |

- **Entre juegos van igual.** Al cambiar de pestaña, de marca o de consola trabaja entre 1,3 y 3,7 veces más, repartido en el doble o el triple de imágenes: es la animación.
- **La memoria** no cambia de forma clara: 123–160 MB en el Clásico y 140–153 en Con detalle.
- Con la consola virtual encendida desde hacía horas, el dibujo salía varias veces más caro en los dos temas. Se apagó, se encendió y se midió otra vez.
- Falta la consola real: [[Límites y pendientes]].

Es lo medido en la 0.16. Lo de ahora, en «Movimientos sin tirones (v0.27)».

## Con las versiones juntas (D34)
Versión final, a 640×480, con la biblioteca de verdad: 127.280 archivos en la lista y 56.025 que valen. Tres aperturas de cada una:

| | 0.16 | 0.17 |
|---|---|---|
| Juegos de la nube que salen en las listas | 56.089 | 28.434 |
| Nube a la vista al abrir | 1,7 · 2,2 · 2,0 s | 1,8 · 2,1 · 1,7 s |
| La primera vez después de actualizar | 2,6 s | 3,2 s |

- Abrir cuesta lo mismo, porque el número que une las versiones va en la lista guardada: [[Versiones de un juego]].
- Estos tiempos son de una versión recién instalada, sin lo que Android prepara por la noche. Por eso son más altos que los de las tablas de arriba, y bailan de una vez a otra.

## Con diez consolas más (v0.22)
Versión final, a 640×480, con el mismo grupo: 139.873 archivos en la lista y 60.898 que valen. Tres aperturas seguidas:

| | Tiempo |
|---|---|
| Juegos de la consola a la vista | 0,59 · 0,60 · 0,72 s |
| Nube a la vista | 1,2 · 1,4 · 1,5 s |
| La primera vez después de actualizar | 3,9 s |

- Las consolas nuevas no hacen más lento el arranque. La primera vez tarda más porque hay que repartir la lista otra vez, ya con ellas.
- La lista guardada no hay que volver a leerla de Telegram: los temas que antes no se conocían se reconocen al repartirla.

## Lo que gasta el panel de datos (v0.23)
Trabajo de todo el proceso del juego, por cada segundo jugado. Una escena quieta de PSP a 640×480, poniéndolo y quitándolo:

| | Puesto | Quitado |
|---|---|---|
| Con seis datos | 107 · 108 ms | 98 · 100 ms |
| Con nueve | 120 ms | 105 ms |

- Son de 9 a 15 milésimas de un solo núcleo por segundo. En la consola real será más, porque sus núcleos son varias veces más lentos, pero no se ha medido.
- Quitado no lee nada: [[Panel de datos]].
- Mirar qué deja leer la consola tarda unas 80–170 milésimas, una vez. En el launcher se hace al abrirlo, en segundo plano.

## Con el tiempo de juego y la letra grande (v0.25)
Cuatro arranques de cada una en la consola virtual recién encendida, con el tema «Con detalle». Se cuenta hasta que sale la pantalla:

| | 0.24 | 0.25 |
|---|---|---|
| El primero | 384 ms | 523 ms |
| Los otros tres | 356, 361 y 480 ms | 342, 326 y 325 ms |

No hay diferencia que se note. Repartir el código en más archivos no cambia nada: Android lo recibe todo junto.

## Movimientos sin tirones (v0.27)
El tema «Con detalle» en la 0.26 y con los movimientos de [[D61 Nada salta ni desaparece de golpe]]. Consola virtual a 640×480, las dos preparadas al instalar, con la biblioteca de verdad. Milisegundos de trabajo por pulsación, media de dos rondas de diez pulsaciones:

| | 0.26 | 0.27 | Imágenes, 0.26 | Imágenes, 0.27 | Trabajo |
|---|---|---|---|---|---|
| Cambiar de pestaña | 26,3 | 24,6 | 18 | 15 | −7 % |
| Pasar por las marcas | 33,0 | 22,2 | 20 | 15 | −33 % |
| Pasar por las consolas | 34,8 | 22,0 | 20 | 15 | −37 % |
| Moverse entre carátulas | 20,8 | 20,9 | 16 | 16 | igual |

- **Se ha medido con `atrace`**, sumando el hilo principal y el que dibuja, y sin contar lo que es esperar a la pantalla ni pasar las órdenes al ordenador. En la consola virtual esas esperas son más de la mitad, y tapaban la diferencia. No se puede comparar con la tabla de la 0.16, que las contaba.
- **Siempre desde el mismo sitio:** Nintendo y Sega, NES y Game Boy. En la primera medida la consola se había quedado en una marca con una sola consola, no se movía nada y salía un resultado buenísimo.

Lo que se quitó:

| Trabajo de más | Qué se hizo |
|---|---|
| Las pestañas, los avisos y el panel rápido se rehacían en cada imagen, aunque solo cambiase el color | El color se mira al dibujar |
| Cada icono se trazaba línea a línea en cada imagen, y hay más de veinte | Se traza una vez, se guarda como silueta y se tiñe. Dibujar cuesta un 20 % menos. Vale para los dos temas |
| Mientras se abría el icono de una pestaña, los textos de al lado se volvían a medir en cada imagen | Se miden sin tope de ancho, y no cambian |
| Los fundidos de textos usaban una capa aparte | Se apagan pieza a pieza |
| Los fundidos seguían 70 milisegundos después de verse ya todo | Se acaban ahí |

Las tres últimas son de la primera versión de los movimientos nuevos: sin medir se habrían quedado.

## Con cinco consolas de disco (v0.26)
Las dos versiones finales, una detrás de otra, en la consola virtual tras muchas horas encendida. Por eso todo sale más lento que en las tablas de arriba, y lo que cuenta es la diferencia:

| | 0.25 | 0.26 |
|---|---|---|
| Hasta que sale la pantalla | 971 · 898 · 1.029 ms | 1.094 · 1.017 · 993 ms |
| Juegos de la consola a la vista | 0,99 · 1,02 · 1,15 s | 1,14 · 1,02 · 0,99 s |

No hay diferencia. De la nube salen 62.623 archivos en vez de 60.898.

## Con diez rarezas más (v0.28)
**Cuánto trabaja cada juego.** Parte de un núcleo del procesador que gasta el hilo del emulador, en la consola virtual. Solo sirve para comparar unos con otros:

| Juego | Trabajo |
|---|---|
| Atari Jaguar: Tempest 2000 | 11–12 % |
| Atari Jaguar: Rayman | 8 % |
| Atari Jaguar: Iron Soldier | 7–8 % |
| Nintendo 64: Doom 64 | 4 % |
| DS: Tetris | 4 % |
| Super Nintendo | 2 % |

Jaguar pide el doble o el triple que Nintendo 64. En la consola real puede ir justa en algún juego. «Dibujo rápido» no ganó nada en Iron Soldier, y el doble de definición sube Tempest del 11 al 16 %.

**Al abrir la app**, con 63.868 juegos entre la carpeta y la nube, tres veces seguidas y con la consola virtual recién encendida:

| | 0.28 |
|---|---|
| Hasta que sale la pantalla | 435 · 408 · 377 ms |
| Juegos de la consola a la vista | 0,42 · 0,33 · 0,37 s |
| Los de la nube a la vista | 1,00 · 1,01 · 0,99 s |
| Memoria | 113 MB |

No se ha comparado con la 0.27 el mismo día, así que no dice si ha cambiado algo, solo que sigue abriéndose en menos de medio segundo.

## Con cuatro ordenadores más (v0.29)
Con 139.873 archivos en la nube salen en las listas 106.713. En la 0.28 eran 63.868. Consola virtual recién encendida, con cada versión, el mismo día y del mismo modo:

| | 0.28 | 0.29 |
|---|---|---|
| Hasta que sale la pantalla | 253 · 238 · 262 ms | 240 · 280 · 254 · 228 ms |
| Juegos de la consola a la vista | 222 · 208 · 239 ms | 216 · 259 · 212 · 204 ms |
| Los de la nube a la vista | 463 · 467 · 467 ms | 568 · 674 · 571 · 551 ms |
| Memoria, nada más abrir | 199–207 MB | 253–258 MB |
| Memoria, ya tranquila | 82 MB | 100 MB |

- **La app se abre igual.** Los juegos de la nube tardan una décima más, y son dos tercios más.
- **La memoria sube 18 MB** ya tranquila. En una consola de 4 GB no es nada; al abrir un juego, además, se suelta.
- **La primera vez después de actualizar,** la nube tarda 3,3 segundos en salir: reparte otra vez los 139.873 archivos. Solo pasa una vez.
- **Moverse por la lista de Commodore 64,** con 5.765 juegos: 2,3 milésimas por pulsación, y la mitad y el 90 % de las imágenes en 17 ms.

Estos números no se pueden comparar con los de la 0.28 de arriba: aquel día la consola virtual iba más lenta.

## Con MSX, Amiga y X68000 (v0.30)
De los mismos 139.873 archivos salen ahora en las listas 116.719. Consola virtual, el mismo día, cada versión instalada igual y una detrás de otra. Es lo de en medio de siete u ocho veces:

| | 0.29 | 0.30 |
|---|---|---|
| Hasta que sale la pantalla | 386 ms | 402 ms |
| Juegos de la consola a la vista | 350 ms | 391 ms |
| Los de la nube a la vista | 827 ms | 882 ms |
| Memoria, a los pocos segundos | 104–108 MB | 95–99 MB |

- **Se abre casi igual:** cuatro centésimas más hasta ver los juegos, y seis los de la nube. La lista ha crecido un 9 %.
- Con la 0.30 instalada sin su lista de preparar salía un 20 % más lenta. No era la versión: hay que comparar las dos instaladas del mismo modo. → [[D27 Preparar la app al instalarla]]
- Los números son más altos que los de la 0.29 de arriba porque ese día la consola virtual iba más cansada. Solo valen entre sí.

### Lo que pide cada emulador
Procesador que gasta el juego entero durante diez segundos, en la consola virtual. 100 % es un núcleo de los cuatro que tiene:

| Juego | Procesador | Memoria |
|---|---|---|
| MSX, Zanac | 11 % | 52 MB |
| Atari Jaguar, Iron Soldier (la presentación) | 16 % | 61 MB |
| Super Nintendo, Gradius III | 31 % | 65 MB |
| Sharp X68000, Street Fighter II | 32 % | 67 MB |
| Amiga, Agony | 41 % | 101 MB |
| Nintendo 64, Doom 64 | 49 % | 164 MB |
| Amiga 1200, Alien Breed 2 | 62 % | 117 MB |

- **El Amiga 1200 es el que más pide,** algo más que Nintendo 64. En la consola real está por ver. Si va justo, en la pestaña «Velocidad» está «Dibujar: al momento».
- **Se probó también `puae2021`,** la versión anterior del mismo emulador, que tiene fama de más ligera: 33 % en Agony y 64 % en Alien Breed 2. No compensa quedarse con uno sin actualizar.

## Las consolas, una a una (v0.31)
Milisegundos de procesador que cuesta una imagen, sin contar enseñarla, en la consola virtual. Un juego de 60 imágenes por segundo tiene 16,7 para cada una. **La [[Consola de referencia]] es entre cinco y siete veces más lenta que este ordenador,** a ojo: por eso lo que aquí pasa de 2,5 allí puede ir justo.

| Consola | Coste | En la real |
|---|---|---|
| Game Boy, Color, Advance, Supervision, Pokémon Mini, Game & Watch, Channel F, Odyssey 2, ZX Spectrum, MSX, Master System, Game Gear | 0,2–0,3 | Sobrada |
| Super Nintendo, Mega Drive, Mega-CD, Neo Geo CD, PC Engine y su CD, NES, Virtual Boy, Vectrex, ColecoVision, Commodore 64, ZX81, X68000 | 0,3–0,7 | Sobrada |
| PlayStation, PSP, Arcade, Amstrad CPC | 0,3–0,8 | Bien |
| Super Nintendo con el chip de Star Fox | 1,4 → **1,0** sin dibujar | Bien |
| 32X | 1,8 | Bien, con poco margen |
| 3DO | 1,8–2,6 | Justa en algún juego |
| Atari Jaguar | 1,7–5,7 | Justa en los más pesados. Con «Dibujo rápido», 3,1 en vez de 5,7 |
| DS | 1,4 en los de dos dimensiones, 4,0 en los de tres | Justa en los de tres |
| Dreamcast | 4,1–4,8 | Justa |
| Amiga 500 y 1200 | 2,5 y 4,0 | El 1200, justa |
| Uzebox | 17,5 | **Lenta** |

Nintendo 64 y Saturn dan aquí 9–23 y 31, pero casi todo es la gráfica simulada: no dice nada de la real. PlayStation 2, GameCube, Wii y 3DS no se han medido, porque no había ningún juego suyo en la consola virtual. Atari 2600, 5200, 7800 y Lynx, Neo Geo Pocket, WonderSwan, SG-1000, Intellivision y NAOMI solo se han visto ir a su velocidad en la ronda, sin contar los milisegundos.

### Lo que ahorra no dibujar lo que no se ve
Cuando el juego se atrasa y hace una vuelta de más ([[D69 Solo se dibuja lo que se va a ver]]):

| Consola | Dibujando | Sin dibujar |
|---|---|---|
| Super Nintendo | 0,47–0,53 | 0,35–0,43 |
| Super Nintendo con el chip de Star Fox | 1,37 | 0,99 |
| Mega Drive, Master System, Mega-CD | 0,26–0,57 | 0,19–0,47 |
| Arcade, FinalBurn Neo | 0,54–0,69 | 0,38–0,58 |
| Arcade, MAME | 0,48 | 0,32 |
| 32X | 1,80 | 1,60 |

### Las vueltas de más
Doom 64 con la gráfica al límite, en la misma escena, a velocidad normal: 21 imágenes por segundo antes de elegir y 47–51 después, sin perder velocidad. En Ocarina of Time, con la definición muy subida, eligió dos vueltas por imagen, y en Saturn, cuatro.

### Los ajustes, en la misma escena
Cada uno se compara con el de fábrica repitiendo el mismo punto, y se vuelve a medir el de fábrica después.

| Ajuste | Ahorra |
|---|---|
| Jaguar, «Dibujo rápido» | 46 % en Tempest 2000 |
| DS, «Memoria rápida» | 6 % y 20 %, en dos juegos |
| DS, «Dibujar aparte» | 35 %. Ya viene puesto |
| MAME, saltar una de cada dos | 11–15 %, y un 34 % en las imágenes normales |
| MAME, saltar una de cada doce, lo que ofrecía la app | nada |
| 32X, «Fidelidad» rápida | 3–10 % |
| 32X, «Fidelidad» buena o sonido a la mitad | nada |
| Amiga: sonido, dibujo inmediato, choques, saltar imágenes, media definición | nada |
| 3DO: sonido aparte, colores sencillos, menos potencia | nada en el juego medido |
| Recreativas, menos potencia | nada en los dos juegos medidos |
| PlayStation | aquí no se puede medir: su parte rápida es para otro procesador |

### Lo que despistó
- **La consola virtual baja a la mitad o a un tercio después de un rato encendida,** a veces en menos de media hora, y con todos los juegos por igual. Una medida de repente mala no era un fallo: se reinicia y se repite.
- **Comparar dos partidas distintas no vale.** La presentación no siempre sale igual. Por eso ahora se guarda un punto y se repite.
- **Lo que tarda en enseñar una imagen** en las consolas antiguas (de 2 a 4 ms) es de la gráfica simulada, no del emulador.

## Cómo se mide
    adb shell am start -W -n app.cartucho/.MainActivity      # TotalTime
    adb shell dumpsys gfxinfo app.cartucho reset             # antes de moverse
    adb shell dumpsys gfxinfo app.cartucho                   # después: 50th, 90th, Janky
    adb shell dumpsys meminfo app.cartucho                   # TOTAL PSS
    adb logcat -d -s Cartucho                                # «juegos a la vista en … ms»
    adb shell cat /proc/<proceso>/task/<proceso>/schedstat   # trabajo del hilo que dibuja, en nanosegundos
    adb shell dumpsys package dexopt                         # si está preparada: speed-profile o verify

El trabajo del hilo que dibuja (`schedstat`) es la medida más fiable: no depende de lo lenta que sea la pantalla simulada. Se apunta antes y después de pulsar un número fijo de veces, y se divide.

**Antes de comparar, mirar que las dos versiones están igual de preparadas.** Es lo que más cambia los números, y lo que confundió al principio:

    adb install-multiple -r app-release.apk app-release.dm   # ya preparada; los dos, de la misma compilación
    adb install -r app-release.apk                           # recién instalada

Con el ordenador tranquilo, siempre la misma versión (final o de pruebas) y tres veces, alternando las versiones: la consola virtual se va volviendo lenta con las horas, y a veces se para entera unos segundos.
