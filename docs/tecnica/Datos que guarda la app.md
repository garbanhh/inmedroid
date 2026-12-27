---
tipo: tecnica
tags: [tecnica]
resumen: "Cada archivo que crea la app, dónde y si entra en las copias de seguridad"
creada: 2026-12-23
actualizada: 2026-12-25
---
# Datos que guarda la app

Todo está en la zona privada de la app: ninguna otra puede leerlo. Al desinstalar se borra; al actualizar, no.

| Qué | Dónde | Copia de seguridad de Android |
|---|---|---|
| Ajustes (también el tema, en `opt_theme`), favoritos, lo jugado a cada juego (`played`: veces, última vez, dirección y milisegundos) y hasta dónde está contada la última partida (`contada` y `contado`), versión elegida de cada juego (`picks`), los que guardan aparte por llamarse como otro (`aparte`) marcas aprendidas, listas propias (`listas`: el nombre y los juegos de cada una), idioma que se ve (`opt_lang`) y las copias de seguridad que ha hecho esta consola (`copias`) | `shared_prefs/cartucho.xml` | Sí |
| Ajustes de cada emulador y de cada juego, y el panel de datos (`todas.txt`) | `files/ajustes/` | Sí |
| Emulador y disco elegidos en cada juego, y los ajustes que le dejó «Optimizar» | `shared_prefs/partida.xml` | Sí |
| Lista de juegos ya preparada | `files/biblioteca.tsv` | No |
| Archivos que piden algunos emuladores, y las BIOS instaladas | `files/system/` | No, salvo las tarjetas de memoria de Dreamcast y PlayStation 2 que hay dentro |
| Cómo acabó la última partida, cuándo empezó, cuánto lleva jugado y si hay que reabrirla | `files/partida.txt` | No |
| Los archivos que ha empezado a escribir en la carpeta de juegos y no ha acabado | `files/a-medias.txt` | No |
| Lo que se está recuperando de una copia de seguridad. Se borra al acabar: [[D55 Recuperar es todo o nada]] | `files/recuperando/` | No |
| Las pruebas de «Optimizar» que van hechas. Se borra al acabar | `files/pruebas.txt` | No |
| Partidas guardadas, el nombre que se puso en Satellaview (`snes/Satellaview.comun`) y la memoria de Saturn (`sat/yabasanshiro/backup.bin`), que es una para todos sus juegos | `files/saves/` | Las que quepan |
| Emuladores, el código para saber si se han dañado (`.crc`) y la versión anterior de cada uno (`.antes`) | `files/cores/` | No |
| Carátulas, listas y «no encontradas» | `no_backup/caratulas/` | No |
| Clave, grupo y temas de Telegram; y de las descargas, las que esperan, si están en pausa y por dónde iban, y las que fallaron con su causa | `no_backup/telegram/conexion.json` | No |
| Sesión de Telegram | `no_backup/telegram/sesion/` | No |
| Lista de archivos del grupo | `no_backup/telegram/lista.tsv` | No |
| Los juegos que salen de esa lista, ya preparados, con el número que une sus versiones y el orden de cada una | `no_backup/telegram/preparada.tsv` | No |
| Juegos bajados de la nube: cuál es cada uno, qué archivos se crearon y cómo se llamaba allí | `no_backup/telegram/bajados.tsv` | No |
| Cada archivo del tema «BIOS»: de qué consolas es, dónde se puso y qué versión de la app lo miró | `no_backup/telegram/bios.tsv` | No |
| La pieza de Telegram | `no_backup/telegram/tdlib-1.8.71.so` | No |
| Versión nueva a medio instalar | `cache/cartucho-nueva.apk` y `.dm` | No |
| Juego que se está abriendo | `cache/juego/` | No |

Qué entra en la copia de Android y en qué orden: [[D45 La copia de Android, sin emuladores]].

En la **carpeta de juegos** solo escribe lo que descarga de la nube y, si se pide, la carpeta vacía de una consola y las copias de seguridad.

## La copia de seguridad
Es un `.zip` en `Copias de Inmedroid`, dentro de la carpeta de juegos, con la fecha en el nombre. Mientras se escribe tiene otro nombre, y solo recibe el suyo cuando se ha leído entera y está bien. Lleva las partidas, las tarjetas de memoria, los ajustes, los favoritos, las listas y lo jugado. Los juegos van por su consola y su nombre, no por su dirección. → [[D49 La copia de seguridad en la tarjeta]]

En `files/ajustes/`, un archivo acabado en `.antes` es la copia de lo que había antes de un cambio sin comprobar: [[D29 Un ajuste nunca deja un juego sin abrir]].

Sobre qué sale de la consola: [[Privacidad y seguridad]].
