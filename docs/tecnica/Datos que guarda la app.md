---
tipo: tecnica
tags: [tecnica]
resumen: "Cada archivo que crea la app, dónde y si entra en las copias de seguridad"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Datos que guarda la app

Todo está en la zona privada de la app: ninguna otra puede leerlo. Al desinstalar se borra; al actualizar, no.

| Qué | Dónde | Copia de seguridad de Android |
|---|---|---|
| Ajustes, favoritos, últimos juegos | `shared_prefs/cartucho.xml` | Sí |
| Ajustes de cada juego, también el joystick derecho | `shared_prefs/partida.xml` | Sí |
| Lista de juegos ya preparada | `files/biblioteca.tsv` | Sí |
| Archivos que piden algunos emuladores, y BIOS copiadas | `files/system/` | Sí |
| Cómo acabó la última partida | `files/partida.txt` | Sí |
| Partidas guardadas | `files/saves/` | Sí |
| Emuladores | `files/cores/` | Sí |
| Carátulas, listas y «no encontradas» | `no_backup/caratulas/` | No |
| Clave, grupo y temas de Telegram | `no_backup/telegram/conexion.json` | No |
| Sesión de Telegram | `no_backup/telegram/sesion/` | No |
| Lista de archivos del grupo | `no_backup/telegram/lista.tsv` | No |
| Juegos bajados de la nube | `no_backup/telegram/bajados.tsv` | No |
| La pieza de Telegram | `no_backup/telegram/tdlib-1.8.71.so` | No |
| Versión nueva a medio instalar | `cache/cartucho-nueva.apk` y `.dm` | No |
| Juego que se está abriendo | `cache/juego/` | No |

En la **carpeta de juegos** solo escribe lo que descarga de la nube y, si se pide, la carpeta vacía de una consola.

Sobre qué sale de la consola: [[Privacidad y seguridad]].
