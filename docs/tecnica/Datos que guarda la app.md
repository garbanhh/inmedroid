---
tipo: tecnica
tags: [tecnica]
resumen: "Cada archivo que crea la app, dónde y si entra en las copias de seguridad"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Datos que guarda la app

Todo está en la zona privada de la app: ninguna otra puede leerlo. Al desinstalar se borra; al actualizar, no.

| Qué | Dónde | Copia de seguridad de Android |
|---|---|---|
| Ajustes (también el tema, en `opt_theme`), favoritos, últimos juegos, versión elegida de cada juego (`picks`), los que guardan aparte por llamarse como otro (`aparte`) y marcas aprendidas | `shared_prefs/cartucho.xml` | Sí |
| Ajustes de cada emulador y de cada juego, y el panel de datos (`todas.txt`) | `files/ajustes/` | Sí |
| Emulador y disco elegidos en cada juego, y los ajustes que le dejó «Optimizar» | `shared_prefs/partida.xml` | Sí |
| Lista de juegos ya preparada | `files/biblioteca.tsv` | No |
| Archivos que piden algunos emuladores, y las BIOS instaladas | `files/system/` | No |
| Cómo acabó la última partida, y si hay que reabrirla | `files/partida.txt` | No |
| Las pruebas de «Optimizar» que van hechas. Se borra al acabar | `files/pruebas.txt` | No |
| Partidas guardadas, y el nombre que se puso en Satellaview (`snes/Satellaview.comun`) | `files/saves/` | Las que quepan |
| Emuladores, y la versión anterior de cada uno (`.antes`) | `files/cores/` | No |
| Carátulas, listas y «no encontradas» | `no_backup/caratulas/` | No |
| Clave, grupo y temas de Telegram | `no_backup/telegram/conexion.json` | No |
| Sesión de Telegram | `no_backup/telegram/sesion/` | No |
| Lista de archivos del grupo | `no_backup/telegram/lista.tsv` | No |
| Los juegos que salen de esa lista, ya preparados, con el número que une sus versiones y el orden de cada una | `no_backup/telegram/preparada.tsv` | No |
| Juegos bajados de la nube: cuál es cada uno, qué archivos se crearon y cómo se llamaba allí | `no_backup/telegram/bajados.tsv` | No |
| La pieza de Telegram | `no_backup/telegram/tdlib-1.8.71.so` | No |
| Versión nueva a medio instalar | `cache/cartucho-nueva.apk` y `.dm` | No |
| Juego que se está abriendo | `cache/juego/` | No |

Qué entra en la copia de Android y en qué orden: [[D45 La copia de Android, sin emuladores]].

En la **carpeta de juegos** solo escribe lo que descarga de la nube y, si se pide, la carpeta vacía de una consola.

En `files/ajustes/`, un archivo acabado en `.antes` es la copia de lo que había antes de un cambio sin comprobar: [[D29 Un ajuste nunca deja un juego sin abrir]].

Sobre qué sale de la consola: [[Privacidad y seguridad]].
