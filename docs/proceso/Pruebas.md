---
tipo: proceso
tags: [proceso]
resumen: "Cómo se prueba sin tener la consola delante, y qué no se puede probar así"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Pruebas

## Las automáticas
`gradle testDebugUnitTest`. Cubren lo que decide sin pantalla: reconocer juegos y temas, emparejar nombres, mezclar la nube, qué grupos salen, leer la clave, versiones de la app y de los juegos (`EditionsTest.kt`), mandos, joystick derecho y marcas. `IndexTest.kt` compara cada atajo para bibliotecas grandes con la forma lenta de hacerlo.

GitHub las pasa solas con cada cambio, junto con las notas, el repaso de Android (`gradle lintDebug`) y la compilación: [[D58 Lo que se prueba solo]]. Aquí también se hacen antes de subir nada.

Para ver si algo depende de este ordenador, se copia el código a otra carpeta y se compila con `-Duser.home=<otra carpeta vacía>`: no encuentra ni la firma ni lo ya compilado.

`OptionsTest.kt` compara cada ajuste del menú con los que tienen de verdad los emuladores para ARM: que exista, que sus valores sean esos y que el de fábrica coincida. La lista está en `app/src/test/resources/opciones.txt` y se renueva así, con los emuladores descargados en una carpeta:

    node herramientas/opciones.js <carpeta> app/src/test/resources/opciones.txt

Que un ajuste exista no quiere decir que haga algo en nuestra app: [[Ajustes de los emuladores]].

## La consola virtual
Un Android 13 en el ordenador, con la forma de pantalla que se quiera:

    adb shell wm size 640x480
    adb shell wm density 240      # también 200

**Hay que esperar un poco después de cambiar el tamaño y volver a abrir la app.** Hacerlo con la app abierta colgó los gráficos de la consola virtual.

| Se puede | No se puede |
|---|---|
| Menús, tamaños de pantalla, carátulas, descargas, actualizaciones | El rendimiento de una consola real |
| Que los juegos arranquen, guarden y suenen | PlayStation 2 y Nintendo 3DS |
| Mandos virtuales, también dos a la vez | Cómo se notan los botones de verdad |

## Los dos temas
- **El Clásico no debe cambiar** al tocar el otro. Se comprueba con las mismas pantallas capturadas en la versión publicada y en la nueva, comparadas punto por punto: solo puede cambiar el reloj.
- **Botones al azar.** Unos cientos de pulsaciones seguidas, sin A (para no descargar ni abrir nada) ni Start (el panel rápido puede abrir los ajustes de Android). Al acabar, el proceso tiene que ser el mismo.

- **A cámara lenta** se ve lo que a su velocidad solo se nota raro. Todo va diez veces más despacio, y se hacen varias capturas seguidas después de pulsar. Hay que ponerlo antes de abrir la app, y quitarlo al acabar:

      adb shell settings put global animator_duration_scale 10
      adb shell settings delete global animator_duration_scale

- **La cruceta apretada** se prueba con un mando simulado (`adb shell uinput`) que la mantenga dos o tres segundos. Mandar muchas pulsaciones sueltas no es lo mismo: Android repite cada 50 milisegundos.

## Cambiar el tamaño de letra con la app abierta
`settings put system font_scale 1.3`, y después `1.0`. La app tiene que seguir delante.

## Para ver mejor
Cada pantalla nueva se mira también con **letra grande**, con **mucho contraste** y sin animaciones, a 640×480. Ninguna palabra puede quedar cortada. Si no cabe, esa parte va dentro de `Steady`, que la deja con la letra normal.

## El tiempo de juego
Se mira en `files/partida.txt`, la última línea, en milisegundos. Hay que ver que con el menú abierto no sube, que al matar solo el launcher se cuenta igual al volver, y que al reabrir el juego por un ajuste sigue siendo una partida.

## Los ordenadores
En cada uno: el mando y el teclado por separado, porque uno puede ir y el otro no. Los programas pequeños que enseñan qué ha llegado ahorran mucho: con un juego no se sabe si es que no le llega el botón o es que no lo usa. Si uno no hace caso a nada, se pasa por todas las teclas antes de darlo por roto.

## Juegos de varios discos
Que el menú diga «2 de 2» no basta: hay que mirar qué archivo tiene abierto el emulador. Se cambia de disco, se sale, se vuelve, y otra vez se mira:

    adb shell 'ls -l /proc/$(pidof app.cartucho:game)/fd'

Probado así en PlayStation, Dreamcast y GameCube.

## La BIOS
No se usa ninguna de verdad. `BiosTest.kt` fabrica archivos con el tamaño y las marcas que se buscan, y en la consola virtual se hace igual: 8 KB para los discos de Famicom y 4 MB con `RESET` y `ROMVER` para PlayStation 2. Hay que probar también uno que no valga y uno comprimido.

También hay que elegir el archivo con la app cerrada por Android a mitad (`am kill app.cartucho` con el selector abierto): al volver tiene que instalarse igual. Lleva apuntado para qué consola era.

Las pantallas de PlayStation 2 se ven en la consola virtual haciendo que `available`, en `Emulators.kt`, diga siempre que sí. Solo en una copia de prueba: se deja como estaba antes de seguir.

## Optimizar
`TunerTest.kt` prueba las decisiones con 1.500 consolas inventadas: lentas, rápidas, que se cierran con algún ajuste o que lo ven mal. Comprueba que nunca acaba peor de como estaba y que no se eterniza.

En la consola virtual:
- **Un juego lento de mentira:** parar y seguir su proceso muchas veces por segundo (`kill -STOP` y `kill -CONT`). Tiene que avisar a los 15 segundos.
- **Uno que se cierra:** `kill -11` al proceso `app.cartucho:game` en cuanto `pruebas.txt` diga `probando`. Una vez, y también tres seguidas. Siempre se vuelve a la partida.
- **Uno que se cuelga:** una copia de prueba que se queda dormida en mitad de una carrera. A los 40 segundos se cierra y se sigue.
- **Dejarlo a medias,** con B y con el botón de inicio: ni un ajuste cambiado, y la partida en el mismo sitio.
- **Los dos caminos de «Dejarlo como estaba»:** un juego que cambia al momento (PSP) y otro que hay que reabrir (Nintendo 64).
- El resultado se mira en `logcat`, etiqueta «Optimizar».

- **El momento más lento:** con el juego lento de mentira, a los 15 segundos aparece un archivo en `cache/lentos`. «Empezar» repite ese momento, y al acabar se vuelve a donde estaba la partida, no a él.

Lo que mide el ordenador no dice nada de la consola real. Solo sirve para ver que funciona.

### Medir un emulador
Se abre el juego con `am start`, como lo abre el launcher, añadiendo:

| Extra | Qué hace |
|---|---|
| `--ei medir 120` | En esa imagen se adelanta la partida, guarda el punto y mide 240 imágenes de tres formas: dibujando, sin llevarlas a la pantalla y sin dibujarlas |
| `--es con 'clave=valor;…'` | Abre el juego con esos ajustes, sin guardarlos |
| `--es contra 'clave=valor\|…'` | Mide cada uno en el mismo punto, y después otra vez como estaba |
| `--ez ritmo true` | Cada dos segundos dice a qué velocidad va el juego, cuántas imágenes se ven y cuánto sonido ha salido |

**La ronda.** Antes de publicar un cambio en el [[Puente]] se abre un juego de cada consola con `ritmo`, unos diez segundos. Tiene que ir a velocidad 1, con un segundo de sonido por segundo, y sin quedarse la pantalla vacía. En la 0.31 encontró dos fallos: Intellivision, lenta y muda, y un juego de Neo Geo CD que se cerraba.

El resultado sale en `logcat`, etiquetas «Medir» y «Ritmo». Los números y lo que despista, en [[Rendimiento]].

## Medir el arranque
«Juegos a la vista en…» cuenta desde que empezó el proceso, y al actualizar Android lo empieza antes de que se abra la app: sale un número enorme que no es verdad. Se cierra, se abre y se mide otra vez, o se mira `Displayed` en `logcat`.

## Reglas
- **Con copias.** La colección de verdad solo se lee; se copia a la consola virtual lo que haga falta.
- Se borra después lo que se puso para probar, y solo eso.
- Una prueba automática que pulsa botones muy deprisa engaña: hay juegos que no ven una pulsación más corta que una imagen.
- **En una consola nueva no basta con que el juego abra.** Hay que jugar con el mando, guardar, salir y volver a abrir. PC Engine abría y no respondía a los botones.
- Una pantalla negra puede ser un cambio de escena. Se espera y se repite antes de darla por fallo.
- **Antes de apagar la consola virtual,** `adb shell sync` y `adb shell reboot -p`. Si se corta de golpe, lo copiado en los últimos segundos se queda a cero: así se perdieron las partidas de prueba el 24-12-2026.
- **La copia de lo que se aparta no se borra** hasta haber encendido otra vez y visto que lo devuelto está bien.
- Lo que no se ha podido probar se dice y se apunta en [[Límites y pendientes]].

## El Telegram de mentira
La versión de pruebas lleva uno (`FakeTelegram.kt`), para no necesitar una cuenta. Lee estos archivos de la zona privada de la app, en `files/falso/`:

| Archivo | Qué lleva |
|---|---|
| `temas.txt` | un tema por línea |
| `lista.tsv` | tema, tamaño y nombre de cada archivo |
| `archivos/` | los que se pueden descargar de verdad |
| `movil` | si existe, el QR se da por leído |

Sirve también para lo que no cabe o no conviene bajar: un `.rar` en partes con un `.zip` dentro, siete versiones de un mismo juego o uno de dos discos, con archivos de pocos megas.

Para lo que puede ir mal hay otros tres:

| Archivo | Qué hace |
|---|---|
| `lista-<grupo>.tsv` | los archivos de otro grupo, para probar el cambio de uno a otro |
| `borrados.txt` | los que alguien ha quitado del grupo |
| `mudo` | si existe, Telegram no contesta al desconectar |

Con `cortes.tsv` (nombre y cuántas veces, separados por un tabulador) una descarga se corta a la mitad las veces que se diga.

Para los archivos difíciles se fabrican `.zip` pequeños: con la ficha ZIP64 al final, cortado a la mitad, con contraseña o con 4 GB de ceros, que comprimidos son 20 MB.

Si la consola virtual tiene una sesión de verdad, se aparta antes `no_backup/telegram/` y se devuelve después.

Contesta de cien en cien, con retraso, y una vez pide esperar, como hace Telegram. No va en la versión publicada, y se comprueba antes de publicar.

## Con la memoria llena
Se llena del todo (`fallocate` y después `dd` hasta que falle) y se prueba a guardar en un hueco, salir por el menú, salir con el botón de inicio, cambiar un ajuste y usar el launcher. Nada puede cerrarse solo ni decir que ha guardado. `SavesTest.kt` cubre lo mismo sin consola.

## La copia de Android
`bmgr transport com.android.localtransport/.LocalTransport` y `bmgr backupnow app.cartucho` la hacen dentro de la propia consola virtual, sin cuenta de Google. Queda en `/data/data/com.android.localtransport/files/1/_full/` y es un `.tar`: se abre y se mira que no lleve emuladores ni nada de Telegram. Después se deja el transporte de antes.

## La copia de seguridad
- **Ida y vuelta:** se guarda, se cambian las partidas y se recupera. La huella de los archivos tiene que ser la misma.
- **En una consola «nueva»:** con la app parada se quitan de `cartucho.xml` la carpeta y lo jugado, y se abre. Al elegir la carpeta avisa de que hay una copia. **Antes, copia de ese archivo.**
- **Dañada:** se corta un `.zip` a la mitad. Tiene que salir en rojo y no cambiar nada.
- **Dañada por dentro:** se cambia un byte de los datos, no del final. Hay que comprobar que lo guardado cambia de verdad: en una tarjeta de memoria casi vacía, un byte distinto puede dar lo mismo al descomprimir, y entonces la copia está bien.
- **Cortada al recuperar:** con 1.500 archivos y uno de 60 MB, se mata la app al aparecer `recuperando/nuevo` y, otra vez, al aparecer `recuperando/listo.txt`. En la primera no cambia nada; en la segunda, al abrirla están todos los de la copia.
- **Más nueva en otro archivo:** en la copia, la partida automática; en la consola, solo la memoria del juego, posterior. Tiene que preguntar.

## «Comprobar mi consola»
Se ponen a propósito un `.zip` cortado, uno que por dentro es otra cosa, un archivo vacío, un `.cue` sin su pista, un disco 1 sin el 2, un resto `.descargando` y una BIOS quitada. Tienen que salir los siete, y ninguno más. Lo que decide es `faultOf`, que se prueba sin consola en `CheckupTest.kt`.

Un emulador se daña con `dd` cambiando un byte, y otro cortándolo. «Repararlo» se prueba sin internet, y no puede tocar nada, y con internet. Un juego se copia dos veces, una tal cual y otra con unas letras cambiadas: solo sale la primera.

También se deja un archivo ajeno acabado en `.descargando`: no tiene que salir, y al acabar tiene que seguir ahí.

## Que no quede nada a medias
- **Sin sitio:** `fallocate -l 3000M /data/local/tmp/relleno` llena la memoria sin tardar. Se borra al acabar. El tamaño del archivo engaña: hay que mirar lo que ocupa, con `ls -s`.
- **Cerrada a la fuerza:** se mata la app en cuanto aparece algo en `descargas/documents`, se abre y se mira que se limpie.

## Lo que se mueve
Un fallo de movimiento no sale en una foto. Se graba con `screenrecord` y se miran las imágenes una a una. Hay que pasar por todas las pantallas con lista, no solo por la que se ha tocado.

## Una consola nueva
Abrir un juego no basta. En cada una: jugar con un mando, guardar y salir, volver a abrir, y mirar su marca y su ficha en los dos temas y los tres tamaños, también con la letra grande. Si pide una BIOS que no se tiene, se puede ver que el emulador arranca y la lee con un archivo vacío del mismo tamaño, que después se quita. Eso no cuenta como haberla probado. Si es de disco, además:
- un `.chd` de la versión 4 y otro de la 5 (lo dice el byte 16 del archivo);
- una lista de dos discos, que pueden ser de dos juegos distintos: basta ver que el segundo arranca y que en `files/saves` no aparece otra memoria;
- sin la BIOS, y con la de otra zona.

## Dos mandos
Para reproducir el fallo de la 0.11 se crean dos mandos virtuales con `uinput`; el primero se queda quieto y ocupa el número 1. Ver [[Mandos]].

Para el joystick derecho, el mando virtual mueve también los ejes RX y RY.

Para la pausa al desconectarse, se cierra el programa que lo crea: para Android es lo mismo que apagarlo.

## Volver a la versión anterior para probar la actualización
Si la nueva trae consolas, la anterior se cierra al abrirla: encuentra en la lista guardada juegos de una consola que no conoce. Solo pasa al volver atrás, y Android no lo deja hacer fuera de las pruebas. Antes de abrirla se apartan `files/biblioteca.tsv` y `no_backup/telegram/preparada.tsv`, que se rehacen solas.

## Ensayar una actualización sin publicar
1. Compilar dos versiones con `PAGE` (en `Update.kt`) apuntando al propio ordenador, `http://10.0.2.2:8099/`, y `usesCleartextTraffic` en el manifiesto. La segunda, con un `versionCode` mayor.
2. Servir desde ahí lo que deja `publicar.sh`.
3. Instalar la primera y pulsar «Actualizar». `adb shell dumpsys package dexopt` debe decir `reason=install-dm`.
4. Repetir con un `.dm` estropeado: tiene que instalarse igual.
5. **Deshacer los dos cambios** antes de compilar la versión buena.

## Con una biblioteca enorme
La versión de pruebas escribe en el registro cada tirón de más de 32 ms (`Stalls.kt`, etiqueta «Atasco»). Se fabrican los nombres a partir de las listas de carátulas y se mide como cuenta [[Rendimiento]].
