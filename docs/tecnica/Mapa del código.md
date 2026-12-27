---
tipo: tecnica
tags: [tecnica]
resumen: "Qué hay en cada archivo del repositorio"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Mapa del código

El código está en `app/src/main/java/app/cartucho/`.

| Archivo | Qué hace | Nota |
|---|---|---|
| `MainActivity.kt` | Arranca la app y recoge los botones antes que Android | [[Mandos]] |
| `App.kt` | El estado del launcher, la navegación y lo que hace cada botón | [[Pantallas y navegación]] |
| `Menus.kt` | Qué pantallas hay, qué ajustes y en qué sección va cada uno | [[Pantallas y navegación]] |
| `Ui.kt` | Las piezas comunes del tema Clásico: colores, texto, pestañas, barra de abajo y avisos | [[Pantallas y navegación]] |
| `GamesUi.kt` | Sus pantallas de juegos: marcas, estantería, lista, favoritos y ficha | [[Pantallas y navegación]] |
| `PagesUi.kt` | El resto: Inicio, panel rápido, apps, emuladores, ajustes y búsqueda | [[Pantallas y navegación]] |
| `CloudUi.kt`, `Icons.kt` | Las pantallas de la nube y los iconos | [[Pantallas y navegación]] |
| `Sight.kt` | La letra grande y quitar las animaciones | [[D57 Que se lea bien]] |
| `OwnLists.kt` | Las listas del usuario | [[D53 Listas dentro de Favoritos]] |
| `Plays.kt` | Cuántas veces y cuánto se ha jugado a cada juego | [[D56 El tiempo de juego]] |
| `Detail.kt`, `DetailScreens.kt` | El tema «Con detalle»: el marco (fondo, pestañas, barra de abajo, marca) y sus pantallas | [[D33 Un tema con más detalle]] |
| `Glide.kt` | Cómo se mueven las cosas en ese tema: el muelle, los fundidos y el color de los textos por donde pasa la barra | [[D61 Nada salta ni desaparece de golpe]] |
| `Plastic.kt` | Año, relieve y franja de cada consola, dibujos de las marcas, sombras y fondo | [[D33 Un tema con más detalle]] |
| `Model.kt` | Consolas, marcas, juegos y cómo se reconocen | [[Consolas y marcas]] |
| `Library.kt` | Lee la carpeta de juegos | [[Biblioteca de juegos]] |
| `Index.kt` | La biblioteca ya repartida por consolas, la búsqueda y las filas | [[Biblioteca de juegos]] |
| `Editions.kt` | Qué archivos son el mismo juego, y el idioma y la versión de cada uno | [[Versiones de un juego]] |
| `VersionsUi.kt` | La pantalla para elegir versión, la misma en los dos temas | [[Versiones de un juego]] |
| `Titles.kt` | Limpia los nombres de los archivos y aprende las marcas que se repiten | [[Nombres de los juegos]] |
| `Names.kt` | Compara nombres para encontrar la carátula, y da su nombre a los que lo llevan corto | [[Nombres de los juegos]] |
| `Covers.kt`, `Art.kt` | Carátulas y fotos de las consolas | [[Carátulas]] |
| `Emulators.kt` | Qué núcleo usa cada consola, su descarga y los ajustes que lleva siempre | [[Emuladores]] |
| `Options.kt` | Los ajustes que se pueden elegir en cada emulador | [[Ajustes de los emuladores]] |
| `Choices.kt` | Guarda lo elegido y lo deshace si hace falta | [[Ajustes de los emuladores]] |
| `Board.kt` | El tablero de pestañas, jugando y desde el launcher | [[Ajustes de los emuladores]] |
| `Gauges.kt` | Lee cómo va la consola mientras se juega | [[Panel de datos]] |
| `PanelUi.kt` | Dibuja el panel de datos y su muestra | [[Panel de datos]] |
| `Tuner.kt` | Qué ajustes se prueban al optimizar y cuáles se eligen. Sin nada de Android | [[Optimizar un juego]] |
| `Tuning.kt` | Hace cada prueba: repite la escena, la mide y mira la imagen | [[Optimizar un juego]] |
| `Bios.kt` | Qué consolas usan BIOS, cómo se reconoce y dónde se pone, también sin decir de cuál es | [[D36 Instalar la BIOS con un botón]], [[D72 Las BIOS en su propio tema]] |
| `Loader.kt` | Prepara el juego para el núcleo: descomprime, busca discos y BIOS | [[Partida]] |
| `Msx.kt` | Monta el MSX: qué modelo, qué BIOS y qué se teclea para cargar una cinta | [[D66 MSX con una BIOS libre]] |
| `SaturnMemory.kt` | Hace que la memoria de Saturn parezca siempre recién comprada | [[D60 La memoria de Saturn siempre con sitio]] |
| `PlayActivity.kt`, `PlayUi.kt`, `States.kt` | La partida, su menú y las partidas guardadas | [[Partida]] |
| `Keyboard.kt` | El teclado de los ordenadores: sus teclas, cómo se dibuja y qué hace cada botón | [[Teclado]] |
| `Pads.kt` | Qué jugador es cada mando y qué hace el joystick derecho | [[Mandos]] |
| `Puente.kt`, `cpp/puente.c` | Arreglos entre LibretroDroid y los núcleos | [[Puente]] |
| `Cloud.kt` | Las reglas de la nube, sin red: qué es un juego, qué grupos valen | [[Nube]] |
| `Td.kt` | Habla con TDLib. Tiene la lista cerrada de lo que se le puede pedir | [[Telegram]] |
| `Telegram.kt` | Conexión, lectura de la lista y descargas | [[Telegram]], [[Descargas de la nube]] |
| `Folder.kt` | Escribir en la carpeta de juegos y deshacerlo | [[D12 La carpeta de juegos solo se lee]] |
| `Rar.kt`, `Downloads.kt` | Abrir `.rar` y seguir descargando con la pantalla apagada | [[Descargas de la nube]] |
| `Copies.kt`, `Rescue.kt` | La copia de seguridad: el archivo, y guardarla y recuperarla | [[D49 La copia de seguridad en la tarjeta]] |
| `Restore.kt` | Cambia las partidas por las de una copia, todas o ninguna | [[D55 Recuperar es todo o nada]] |
| `Drafts.kt` | Qué archivos a medias de la carpeta de juegos son de la app | [[D12 La carpeta de juegos solo se lee]] |
| `Follow.kt` | Encuentra un juego que se ha cambiado de carpeta, o que está en otra consola | [[Biblioteca de juegos]] |
| `Flow.kt` | A qué velocidad baja un juego y cuánto le falta | [[D50 Pausar sin perder lo bajado]] |
| `Room.kt` | Cuánto ocupa cada cosa y qué se puede quitar | [[D51 Solo se quita lo que se puede recuperar]] |
| `Checkup.kt` | «Comprobar mi consola», y cómo se sabe que un archivo está roto | [[D52 Comprobar sin tocar nada]] |
| `CareUi.kt` | Las pantallas de copias, descargas, espacio, comprobar y listas, las mismas en los dos temas | [[Pantallas y navegación]] |
| `Backup.kt` | Lo que entra en la copia de seguridad de Android | [[D45 La copia de Android, sin emuladores]] |
| `Update.kt`, `Renew.kt` | Actualizaciones de la propia app: bajarla e instalarla, y cuándo se mira y qué se cuenta | [[Actualizaciones]] |
| `Device.kt` | Wifi, batería, volumen, brillo, apps y espacio | [[Pantallas y navegación]] |

## Fuera de esa carpeta
| Dónde | Qué hay |
|---|---|
| `app/src/debug/` | El Telegram de mentira y el aviso de tirones (`Stalls.kt`). Solo en la versión de pruebas → [[Pruebas]] |
| `app/src/test/` | Las pruebas automáticas |
| `app/src/main/assets/` | Las listas de nombres de carátulas y los nombres de Arcade, NAOMI, NES, Game Gear, SG-1000, SuperGrafx, ColecoVision y Channel F |
| `app/src/main/baseline-prof.txt` | Lo que Android prepara al instalar → [[D27 Preparar la app al instalarla]] |
| `herramientas/` | Publicar, renovar listas (`listas.sh`, `cortos.js` y `naomi.js`), sacar los ajustes de los emuladores (`opciones.js`) y revisar estas notas |
| `pruebas/` | Fabrica juegos de prueba propios |
| `.github/workflows/pruebas.yml` | Lo que GitHub comprueba con cada cambio → [[D58 Lo que se prueba solo]] |
| `.github/workflows/tdlib.yml` | Fabrica TDLib en GitHub → [[D16 TDLib fabricada en GitHub]] |
