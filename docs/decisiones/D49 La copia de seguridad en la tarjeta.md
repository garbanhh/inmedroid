---
tipo: decision
tags: [decision, partidas]
resumen: "Una copia en la carpeta de juegos con partidas, ajustes, favoritos y listas, que al recuperarla no pisa lo más nuevo sin preguntar"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D49 · La copia de seguridad en la tarjeta

**Decisión:** «Guardar copia» deja un archivo en la carpeta de juegos, en `Copias de Inmedroid`. Sirve en la misma consola o en otra.

## Por qué ahí
La carpeta de juegos suele estar en la tarjeta, que es lo que se saca y se lleva a la consola nueva. Y es la única para la que la app ya tiene permiso. Esa carpeta no se mira al buscar juegos.

## Qué lleva y qué no
| Lleva | No lleva |
|---|---|
| Partidas de todos los juegos, con sus huecos y su foto | Los juegos: ocupan demasiado y están en la misma tarjeta |
| Tarjetas de memoria de Dreamcast y PlayStation 2 | Las BIOS. Se instalan con un botón: [[D36 Instalar la BIOS con un botón]] |
| Ajustes de la app, de cada emulador y de cada juego | Los emuladores, que se descargan solos |
| Favoritos, listas y lo jugado | Nada de Telegram: ni la clave, ni la sesión, ni la dirección de los juegos |

La copia se puede perder o prestar. Por eso no puede llevar nada que abra una cuenta.

## Al recuperar
- **Nunca borra.** Lo que hay en la consola y no está en la copia se queda.
- **Si aquí hay algo más nuevo, pregunta:** dejar lo nuevo, que es lo que viene elegido, o poner lo de la copia. → [[D42 Una partida no está guardada hasta que lo está]]
- **Los favoritos se apuntan por el nombre del juego,** no por su dirección. En otra consola la carpeta tiene otra dirección, y así cada uno encuentra su juego.
- **Lo más nuevo se mira por partida, no por archivo.** Un juego puede tener la automática, varios huecos y su memoria. Si algo de lo que hay aquí es posterior a todo lo que trae la copia de ese juego, o se jugó después, se pregunta. Hasta la 0.24 solo se comparaban los archivos que se llamaban igual.
- **Todo o nada:** [[D55 Recuperar es todo o nada]].
- **Una copia dañada se dice** y no se toca nada.
- Al elegir la carpeta por primera vez, si hay una copia dentro se avisa.

## Cuántas se guardan
Las tres últimas que hizo esta consola. Al guardar la cuarta se quita la más vieja, y solo de las suyas: las que trajo el usuario de otro sitio no se tocan. La nueva se lee entera antes de darla por buena.

## Un juego que se cambia de carpeta
Es el mismo problema dentro de una sola consola: al moverlo cambiaba su dirección, y perdía el corazón y las veces jugadas. Ahora se busca el que ha desaparecido entre los que han aparecido (`follow`, en `Follow.kt`): misma consola y mismo nombre. Si hay varios, uno de los que acaban de aparecer, porque los demás ya estaban; y si aún quedan varios, el de la carpeta más parecida. Con los que se llaman todos igual, como `disc.gdi`, tiene que coincidir la carpeta. Si no aparece no se borra nada: puede que solo falte la tarjeta.

## Qué se descartó
- **Copias automáticas cada cierto tiempo.** Llenarían la tarjeta sin que nadie lo pidiera. En su lugar, [[D52 Comprobar sin tocar nada]] avisa si hace más de un mes de la última.
- **Subirla a la nube.** La conexión con Telegram solo lee: [[D15 Telegram con TDLib y la clave de cada uno]].
- **Ponerle contraseña.** Una contraseña olvidada es una partida perdida, y dentro no hay nada secreto.

Está en `Copies.kt` (el archivo), `Restore.kt` (ponerla) y `Rescue.kt` (la pantalla). La de Android es otra cosa: [[D45 La copia de Android, sin emuladores]].
