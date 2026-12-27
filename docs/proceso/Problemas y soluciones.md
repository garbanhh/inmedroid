---
tipo: proceso
tags: [proceso]
resumen: "Fallos que ya han pasado, su causa de verdad y cómo se arreglaron"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Problemas y soluciones

Antes de investigar algo raro, mira si está aquí.

## Dentro de los juegos
| Qué pasaba | Causa | Solución |
|---|---|---|
| Los botones no respondían en la consola real | El número de mando de Android se usaba como jugador | [[D20 El primero que pulsa es el jugador 1]] |
| GameCube y Wii sin botones | Dolphin espera a que se le conecte un mando concreto | `setControllerType` al empezar |
| En PSP la cámara no se movía con el joystick derecho | La PSP no lo tenía: sus juegos usan △ ✕ □ ○ | [[D25 El joystick derecho según la consola]] |
| PC Engine abría y no hacía caso a ningún botón | Su emulador empieza con el mando desenchufado | Se le enchufa al empezar, como a GameCube (`plug`) |
| Amstrad CPC y Commodore 64 abrían el juego y no hacían caso a ningún botón | Lo mismo: sus emuladores empiezan sin mando. Y no se notaba, porque el teclado sí iba | Se les enchufan dos (`padType`) |
| Los discos de Commodore 64 tardaban mucho en cargar, también con la carga rápida puesta | El emulador pide a la app que corra, y LibretroDroid no lo entiende | Corre el [[Puente]] |
| MSX, Amiga y Sharp X68000, igual que Amstrad: abrían y no hacían caso al mando | También empiezan sin ninguno | Se les enchufan dos (`padType`) |
| Al cambiar de disco en X68000, el juego se cerraba | El emulador entrega sus funciones de disco en una hoja que está en la pila y se borra al terminar. LibretroDroid guarda la dirección, no la hoja | El [[Puente]] guarda una copia (`SET_DISKS`) |
| Street Fighter II de X68000 pedía el disco 3 una y otra vez | Quiere el 3 en la primera disquetera y el 2 en la segunda, a la vez | [[D67 Las dos disqueteras a la vista]] |
| Con cada juego de Amiga se perdían varios megas | El emulador deja un disquete en blanco de 2 MB por cada disco | Los que siguen en blanco se quitan (`sweepDisks`) |
| Una Kickstart de Amiga puesta y el emulador decía que no estaba | En algunas colecciones hay archivos minúsculos que se llaman igual | Tienen que medir lo que miden (`weighs`) |
| La consola virtual se queda parada de 2 a 6 segundos, y a veces Android dice que la app no responde | Es la gráfica simulada: se paran a la vez todas las apps y la barra de estado. Se ve en `logcat`, en los «Skipped frames» de otros procesos | No es la app. Repetir. Si va el doble de lenta, apagar la consola virtual y encenderla |
| Un juego de ZX81 cargaba y se quedaba quieto | El programa no arranca solo: hay que escribir `RUN` | Se mira en el archivo y lo escribe la app. Espera 150 imágenes: antes, el ordenador aún está cargando y se pierde |
| Al escribir deprisa faltaban letras | Estos ordenadores miran el teclado pocas veces por segundo | Cada toque dura al menos 4 imágenes, y esperan en cola: [[Teclado]] |
| Jetpac de Spectrum se quedaba en la primera pantalla | Una protección de 1983: si nadie toca nada en cinco segundos, no sigue | No es un fallo. Pulsar algo al empezar |
| R-Type de Amstrad no hacía caso a nada | En una pantalla de datos espera una tecla de la fila de arriba, y no la dice | No es un fallo. Con el teclado en pantalla sigue |
| NAOMI y Atomiswave: «cannot load BIOS», y la llevaban dentro | Flycast la busca por el nombre del archivo, no dentro del juego | Se le enseña el juego también con ese nombre: [[Emuladores]] |
| En NAOMI sale «FREE PLAY» y «PRESS START» mientras se juega, y parece que START no va | Es la máquina, que invita al jugador 2 a entrar. En la recreativa se veía igual | No es un fallo. START empieza en los 11 juegos probados, también con toques muy cortos y al volver a una partida guardada |
| Satellaview en negro | Sin la BIOS de aquel aparato no arranca | [[D47 Satellaview con su BIOS y un solo nombre]] |
| SG-1000 se abría como Mega Drive | Sus juegos vienen como `.bin`, y el emulador decide por la terminación | Se le dan como `.sg` |
| Dreamcast en negro | El emulador deja puestos ajustes gráficos con los que LibretroDroid pinta mal | [[Puente]] |
| Pantalla negra al cambiar la definición | LibretroDroid destruía la pantalla donde dibuja el emulador | Una pantalla fija que solo crece |
| Sonido a tirones | El juego iba al ritmo de la pantalla, que era lenta | Pasos de más sin pintar |
| Dreamcast irregular en las cargas | Faltaba `vblank_pacing` en Flycast | Puesto de fábrica |
| «No hay tarjeta de memoria» en Dreamcast | Sin una tarjeta por juego | `per_content_vmus` |
| DS en negro | La memoria rápida de melonDS fallaba en Android en la 0.4. Con el emulador y el [[Puente]] de ahora ya no, al menos en la consola virtual | Apagada de fábrica. «Optimizar» la prueba, y se queda si ayuda y se ve bien |
| Un juego de Neo Geo CD se cerraba con la señal 11 al ir atrasado (visto antes de publicar la [[v0.31 Todas van mejor]]) | Al guardar la imagen que no se enseña se copiaban filas enteras, y en la última la memoria del emulador acaba donde acaba el dibujo | De la última fila se copia solo lo dibujado (`hold`, en el [[Puente]]) |
| «Optimizar» ponía «Hecho» en un juego que había avisado de un trozo más pesado, si se cerraba sin hacerle caso | Solo se guardaba lo lento que iba, y no si ya se había optimizado con ese trozo | El archivo lo dice en el nombre: [[Optimizar un juego]] |
| Intellivision iba a un tercio de su velocidad y no sonaba, desde que se añadió en la [[v0.28 Diez rarezas]] | Su emulador da el sonido muestra a muestra. LibretroDroid no lo admite: apuntaba 44.100 errores por segundo | El [[Puente]] las junta. Ahora la ronda por todas las consolas mira también el sonido: [[Pruebas]] |
| Con el juego a su velocidad se veía una imagen de cada tres | Las vueltas de más cuestan lo mismo que las otras cuando lo que no llega es la gráfica | Solo se hacen si ayudan: [[D69 Solo se dibuja lo que se va a ver]] |
| «Saltar imágenes» en los Arcade de MAME no aligeraba nada | Su número es cuántas se salta de cada doce, y la app ofrecía 1, 2 y 3 | Ahora son una de cada tres, una de cada dos y dos de cada tres |
| Partidas de 158 MB en GameCube | Es una copia de toda la memoria | Comprimidas: 1 MB |
| Partida perdida si se apagaba al abrir | Se borraba al primer fallo | Se prueba dos veces y pasa a un hueco |
| Un ajuste sale en el menú y no hace nada | Depende de algo que LibretroDroid no da al emulador, o su clave lleva el nombre del juego | Se quitan: [[Ajustes de los emuladores]] |
| Se cambia el idioma y el juego sigue igual | Lo lee al arrancar, y al continuar la partida sigue el de antes | Se nota al «Empezar de nuevo» |
| Un ajuste impide abrir el juego | Se quedaba guardado aunque lo cerrara | [[D29 Un ajuste nunca deja un juego sin abrir]] |
| «Partida guardada» con la memoria llena, y no estaba | No se miraba si se había podido escribir | [[D42 Una partida no está guardada hasta que lo está]] |
| El juego se cerraba de golpe al salir con el botón de inicio | El mismo fallo, en el momento en que Android está parando la pantalla | Se escribe por detrás y el launcher espera |
| Dos juegos llamados `disc.gdi` compartían partida | Se guarda por el nombre del archivo | El segundo añade su carpeta |
| Al acabar de optimizar no había ningún botón marcado | La palanca movía el menú de detrás | [[Mandos]] |
| Saturn se cerraba al guardar la partida | Su emulador usa un archivo temporal, Android no deja crearlo, y no lo comprueba | El [[Puente]] le da otro sitio |
| Un juego de Saturn decía que no había sitio para guardar, con la memoria vacía | El emulador dice que quedan 131.070 bloques, y el juego apunta ese número donde no cabe | [[D60 La memoria de Saturn siempre con sitio]] |
| Neo Geo CD, PC Engine CD y 3DO: «no puede leer el juego» con discos que están bien | Son `.chd` de la versión 3 o 4, y el lector nuevo de Libretro (`rchd`) no sabe cuánto miden sus sectores | El [[Puente]] se lo dice: [[Emuladores]] |
| PC Engine CD no abría ningún `.m3u` | Un fallo de su emulador: nunca llega a decir que ha ido bien. Arreglado por ellos el 25-12-2026 | Se le da un solo disco: [[D59 Cambiar de disco reabriendo el juego]] |
| Un juego de Neo Geo CD empezaba con la memoria de otro | El emulador guarda además una tarjeta para todos (`neocd.srm`), y un juego sin la suya empieza con esa | Se borra al abrir. La de cada juego ya se guarda aparte |
| Saturn con la pantalla vacía al cambiar «Dibujos de las figuras» | Una de las opciones necesita algo que muchas gráficas de móvil no tienen | Quitada |
| ColecoVision se cerraba al abrir cualquier juego | LibretroDroid pregunta cuántos discos hay. Su emulador, si el juego es un cartucho, deja esa respuesta vacía, y la app se cae al llamarla. Se vio apuntando desde el [[Puente]] dónde fallaba | Solo se pregunta a las consolas de disco (`Console.discs`) |
| Game & Watch decía que guardaba, y al volver empezaba de cero | Su emulador no sabe guardar a mitad | El menú no lo ofrece (`keeps`): [[Partida]] |
| Un juego de dos discos se cerraba | Se cambió el disco en pleno arranque | No es un fallo: cambiar cuando lo pide |

## Menús
| Qué pasaba | Causa | Solución |
|---|---|---|
| La marca se quedaba en otra pestaña | Al entrar se marcaba lo de la pantalla anterior | `startAt` decide dónde empieza cada una |
| Los avisos tapaban las pestañas | Salían arriba | Van abajo |
| Tirones al cambiar de pestaña (65–117 ms) | Se leían las fotos al dibujar | [[v0.8 Inmedroid]] |
| Tirones con miles de juegos | Cada pulsación recorría la biblioteca entera | [[D26 La biblioteca repartida de antemano]] |
| Lenta recién instalada, y rápida al día siguiente | La lista de lo que Android prepara estaba caducada y llegaba tarde | [[D27 Preparar la app al instalarla]] |
| La nube tardaba el doble en salir al abrir | Miles de expresiones regulares al limpiar los nombres | [[D32 La lista de la nube se guarda preparada]] |
| Un juego de GameCube, Wii o 3DS partido en `.rar` salía como dos juegos, y ninguno se podía abrir | La marca de la página iba delante del número de la parte, y al quitarla se perdía el número | Se busca el número antes de quitar la marca. En la colección real eran 117 archivos de más |
| Un `.zip` dentro de un `.rar` se quedaba en «Dentro no hay ningún juego» | Solo se miraba el primer nivel | [[Descargas de la nube]] |
| «Telegram ha contestado: File download has failed or was canceled» a media descarga | Telegram corta de vez en cuando una descarga larga, y la app se rendía a la primera | Se sigue sola desde donde iba. Si no puede: «Se ha cortado. Prueba otra vez.» |
| Si solo llegaba el primer disco, no había forma de pedir el segundo | La ficha solo ofrecía «Versiones» si había más de una | También sale si falta algún disco |
| GameCube no dejaba cambiar de disco | Dolphin lo ofrece de una forma moderna que LibretroDroid no conoce | El [[Puente]] la traduce a la antigua |
| Al volver a un juego de GameCube guardado con el disco 2, no había ningún disco puesto, aunque el menú decía «2 de 2» | Dolphin tarda un segundo de juego en meter el disco, y cargar la partida en ese momento lo cancela | Se espera a que entre antes de cargar (`settled`, en `PlayActivity.kt`). El menú no se abre durante ese segundo |
| Al leer ese `.zip`: «Stream closed» | Quien leía un archivo de dentro cerraba el `.zip` entero | Cada archivo se da con un cierre que no hace nada |
| Los nombres de las consolas de Sega se pisaban en el Clásico | Con seis consolas salen tres columnas, y «Master System» no cabe | Se acorta. Volvió a pasar con ocho, en la 0.26, y ahora la letra encoge lo justo para que dos nombres vecinos no se toquen (`fitting`, en `Sight.kt`) |
| Con la letra grande, las explicaciones de los ajustes se quedaban en una línea | Al hueco le faltaban dos puntos de alto, y la segunda no se dibujaba | 43 en vez de 41 (`Board.kt`) |
| «Ordenadores» salía cortado en el tema «Con detalle» | Compartía sitio con la foto | Los nombres largos van sin foto y encogen lo justo (`BrandSign`) |
| Los créditos se cortaban por arriba y no se podía subir | Con la letra grande, o al añadir texto, no cabían, y con los botones solo se podía marcar «Volver» | Si no caben, se pasa de un párrafo a otro (`longCredits`) |
| Al arreglar el teclado en una pantalla cuadrada se cortó en la de 640×480 | El límite de ancho contaba sin los márgenes | Mirar siempre los tres tamaños después de tocar uno: [[Pruebas]] |
| Se cerraba al abrir, en la 0.8 | Miraba si había versión nueva antes de crear esa parte | Orden de creación en `App` |
| Se cerraba al abrir, muy de vez en cuando, hasta la 0.15 | Si la lista de juegos y la de carátulas acababan de leerse antes de tiempo, el arranque seguía con `App` a medio crear | Un `yield()` obliga a esperar a que esté entera. Se comprobó parando el arranque a propósito: sin él se cierra siempre, con él nunca |
| En Apps, el marco del tema «Con detalle» quedaba encima de la hora | Iba al sitio de la app elegida antes de que la lista se moviera | Se para en el borde: [[D38 El marco se queda arriba]] |
| La lista de Apps se quedaba a medias, con una fila cortada | Al salir de ella mientras se deslizaba se cortaba el movimiento | Termina de llegar (`Follow`) |
| Al ver el emulador de PlayStation 2 antes de instalarlo, el título salía cortado por arriba | El texto no cabía en 640×480 | Si no cabe, se junta y se encoge |
| Un juego de Nintendo 64 con «Dibujar aparte» se cerraba al guardar o al cargar | El emulador pide una función que LibretroDroid no da, y la usa sin mirar | El [[Puente]] se la da. Estaba desde la 0.14 |
| Nintendo 64 perdía imágenes, y una quieta podía no llegar a verse | El emulador calla cuando no hay nada nuevo, y la que esperaba se quedaba sin enseñar | El [[Puente]] la enseña |
| Un juego de Arcade se quedaba con el nombre del archivo («garou») y sin carátula, de vez en cuando y para siempre | Dos partes de la app preguntaban por los nombres a la vez al abrirla. La segunda veía que alguien los estaba leyendo y seguía sin esperar, y el nombre malo se guardaba en la lista | La segunda espera (`ShortNames.entry`). Hay una prueba automática que lo provoca. Y los nombres se rehacen una vez al actualizar (`LIST`) |
| Al elegir la carpeta no salía «30 juegos encontrados» | Al volver del selector de Android la carpeta se miraba otra vez, y esa segunda vez cancelaba la primera con su aviso | El aviso pendiente lo da la que acaba (`telling`, en `App.kt`) |
| En una lista, lo que aparecía arriba no se veía | Al añadir líneas, la lista se queda donde estaba y las nuevas quedan fuera | Vuelve a colocarse en lo marcado cuando cambian sus líneas (`Lines`) |
| En 640×480, «2 instalados y 494 en la nube» salía cortado en casi todas las consolas del Clásico | Con el nombre de la consola en grande no quedaba alto para dos líneas | El nombre, algo más pequeño en pantallas estrechas |
| Al fallar un emulador, algunas veces se acababa en el escritorio de Android en vez de en Inmedroid | Android cierra el juego que falla y, si el proceso ya ha muerto, también la pantalla de debajo. Depende de quién llegue antes, así que unas veces pasaba y otras no | El proceso termina él solo, y Android no lo trata como un fallo: [[Puente]] |
| Al recuperar una copia, si se cortaba quedaban unas partidas de la copia y otras de antes | Los archivos se cambiaban uno a uno mientras se leía | Se prepara todo aparte y se pone de golpe: [[D55 Recuperar es todo o nada]] |
| Podía volver una partida automática vieja teniendo progreso más nuevo | Solo se comparaban los archivos que se llamaban igual | Se mira la partida entera y cuándo se jugó (`compare`, en `Copies.kt`) |
| «Comprobar mi consola» daba por buena una copia estropeada | Solo leía el principio | La lee entera |
| Limpiar los restos podía borrar un archivo ajeno | Se reconocían por cómo acaba el nombre | La app apunta los que empieza (`Drafts`) |
| Un `.cue` vacío no salía como dañado | No nombra ninguna pista, así que no faltaba ninguna | Si no nombra nada, está vacío |
| Al mover un juego del que había otra copia, el corazón se iba a la otra | Entre varios se elegía por la carpeta, sin mirar cuál acababa de aparecer | Primero, los que acaban de aparecer (`follow`) |
| El botón «Ver consolas» salía en blanco en el Clásico a 640×480 | El texto de encima se quedaba con el sitio y al botón no le quedaba alto para el suyo | El botón se mide primero, y la explicación se acorta |
| Una partida no contaba si Android cerraba Inmedroid mientras se jugaba | Al volver, se buscaba el juego en una lista que aún no se había leído | Se apunta por su dirección, sin esperar a la lista: [[D56 El tiempo de juego]] |

## Carátulas
| Qué pasaba | Causa | Solución |
|---|---|---|
| Se paraban si fallaba una | Un error detenía la cola | Cada una reintenta por su cuenta |
| No seguían al volver el wifi | Primero volvían los datos móviles y el segundo cambio no se veía | Vigilan la red ellas mismas |
| Zelda sin ninguna carátula | GitHub solo deja pedir unas pocas listas por hora | [[D11 Las listas de carátulas van dentro]] |

## Nube
| Qué pasaba | Causa | Solución |
|---|---|---|
| Un `.iso` no salía | Sin tema, no se sabe de qué consola es | Crear el tema. Falta avisar en la app |
| «Tiene que estar descifrado» con cualquier fallo de 3DS | Un solo aviso para todo | Ahora se mira el archivo |
| La memoria subía a 500 MB al leer un grupo enorme, y no bajaba | TDLib no olvida lo que lee, y al cerrarla la app se quedaba esa memoria | [[D31 Telegram se lee por tandas]] |
| Las tandas no soltaban nada | La conexión con la que se eligió el grupo seguía abierta | Se cierra al elegirlo |
| Un `.rar` incompleto parecía bueno | Si falta la última parte, los datos se acaban sin error | Se cuentan los bytes |
| Un juego descargado cambiaba de nombre y perdía la carátula: «SLUS-20265» | La app usaba el nombre del archivo de dentro del `.zip` | Recuerda el de la nube, también en los ya bajados: [[D35 El juego se llama como en la nube]] |
| Al cambiar el tamaño de letra o el idioma de Android, la app volvía al escritorio | Android rehace la pantalla, y la línea que cierra las copias sobrantes (`lastOne`, en `MainActivity`) cerraba la anterior, que para Android es la misma | Si la anterior ya no existe, no se cierra. Estaba en la 0.17 y salió al probar «Instalar BIOS» |
| Casi todos los juegos de más de 1,8 GB acababan en «Se ha cortado. Prueba otra vez.» con la descarga entera | Su `.zip` lleva al final una ficha ZIP64, y el lector de Android contesta «invalid CEN header (bad signature)» | Se abre con Commons Compress. Comprobado con 40 archivos del grupo: fallan justo los que llevan esa ficha |
| Un juego que fallaba dejaba menos sitio en la consola, y no se veía dónde | Lo descargado solo se borraba con los fallos previstos, no con ese | Se borra siempre, y se limpia lo que ya había: [[Descargas de la nube]] |
| Un juego que no cabía salía como «listo para jugar», a medias | En la carpeta de juegos, Android acepta escribir aunque la memoria esté llena | Se mira el sitio al escribir y se confirma al acabar (`fsync`): [[Descargas de la nube]] |
| Al quitar un juego desaparecía algo que había metido el usuario | Se borraba la carpeta entera | [[D43 Quitar un juego y nada más]] |
| Al cambiar de grupo faltaba un juego | Dos grupos pueden tener el mismo tema y el mismo número de archivo | La dirección lleva el grupo: [[Nube]] |
| Un juego descargado sin botón para quitarlo | La lista de descargados se vació al guardarla con la memoria llena | Se escribe aparte y se cambia por la buena |
| «Dentro no hay ningún juego de PlayStation 2», y sí lo había | Era un `.bin`, y solo se aceptaban `.iso` y `.chd` | Los mismos que abre el emulador: [[Consolas y marcas]] |
| Buscando «Pokemon Esmeralda» no salía nada, y el juego estaba | Se buscaba lo escrito todo seguido, y se llama «Pokemon - Edicion Esmeralda» | [[D39 Se busca por palabras]] |
| Buscando «Simpsons» no se veía el de PSP, y estaba | Se llama «Los Simpsons», y por el artículo quedaba en el puesto 31 | El artículo no cuenta: [[D39 Se busca por palabras]] |
| Justo después de actualizar la app, el buscador decía que no había ningún juego | La lista de la nube aún se estaba preparando | Lo dice, y el juego sale solo cuando está |
| La copia de Android se llenaba y dejaba partidas fuera | Contaba las letras de PSP como si fueran partidas, y no llevaba las tarjetas de Dreamcast y PlayStation 2 | Una sola regla para las dos copias (`savesIn`): [[D45 La copia de Android, sin emuladores]] |
| Con la sesión cerrada desde el móvil no se podía volver a entrar sin elegir el grupo y releerlo entero | Con un grupo elegido, su pantalla nunca enseñaba el código. Y si la app se encontraba la sesión cerrada al abrirse, ya no volvía a pedirlo | Se enseña, y se empieza de nuevo: [[Telegram]] |
| `neocd.zip` acabó puesta como la BIOS de Neo Geo | Lleva `000-lo.lo`, que también está en la de Neo Geo, y con eso bastaba | Tiene que llevar `sfix.sfix` o llamarse como ella: [[D72 Las BIOS en su propio tema]] |
| Tres BIOS vacías dadas por puestas | Lo más probable es que la consola virtual se apagara antes de escribirlas en el disco | Una vacía no cuenta, y al guardar se espera al disco (`fsync`) |

## Al trabajar
| Qué pasaba | Causa |
|---|---|
| La versión final salió sin firma, y la de pruebas no | `"clave" in secret`: en un `Properties` de Java, `in` busca entre los valores y no entre los nombres. Y a la de pruebas Android le pone una por su cuenta |
| Archivos a cero después de apagar la consola virtual | Se cortó antes de que se escribieran. Primero `sync` |
| La consola virtual está conectada y no abre ninguna página | Su traductor de direcciones se queda colgado tras muchas horas. Reiniciarla por dentro no basta: hay que cerrarla y abrirla |
| «Inmedroid no responde» al cerrar un juego de golpe y abrir otra pantalla | La tarjeta gráfica simulada se queda parada unos segundos. Se ve en `/data/anr`: el hilo que dibuja espera dentro de `libOpenglSystemCommon`. En una consola de verdad ese paso no existe |
| La consola virtual se cuelga | Cambiar el tamaño de la pantalla con la app abierta, o Vulkan. Se reinicia |
| La consola virtual se congela recién instalada una versión y, al encenderla, la app no está | Se cortó antes de que Android escribiera la app en su disco. Los datos siguen: se copian aparte y se instala encima con la misma firma. Después de instalar, `sync` |
| La consola virtual se cierra | Añadirle una tarjeta SD falsa |
| Ajustes de la app perdidos al probar | Escribir su archivo de ajustes con la app arrancando. Pararla antes |
| En la consola virtual todos los juegos salen «va lento», y «Optimizar» dice que sobra fuerza | A veces la pantalla simulada solo enseña 30 imágenes por segundo, con cualquier emulador. Antes de culpar a uno se compara con otra consola |
| Todo tarda en salir diez veces más, con cualquier versión | Un proceso gráfico de la consola virtual (`graphics.allocator`) se queda al 100 %. Se ve con `top`. Reiniciarla por dentro no basta: se apaga y se enciende |
| Medidas sin sentido | El ordenador estaba compilando a la vez. Se repiten |
| Todo va tres veces más lento, también lo que no se ha tocado | La consola virtual lleva horas encendida. Se apaga, se enciende y se mide otra vez |
| Ajustes de la app vacíos después de cambiar una opción desde fuera dos veces seguidas | Se borraba la línea entera del archivo, y con ella el cierre (`</map>`). Se cambia solo la opción. Ha pasado dos veces: antes de tocarlo, una copia |
| `speed-profile` acaba en `verify` y todo sale lento | La app entrega su lista unos segundos después de abrirse. Hay que pedírsela antes: ver [[Rendimiento]] |
| La compilación pide un `puente.c` de una carpeta que ya no existe | Se compiló otra copia del código con la misma carpeta de compilación. Se borran los `puente.o` y `puente.o.d` |
| Rutas demasiado largas en Windows | La carpeta de compilación va fuera del repositorio |
| Las órdenes de `adb` cambian las rutas en Git Bash | Convierte `/sdcard` en una ruta de Windows. Se evita con `MSYS_NO_PATHCONV=1` |
