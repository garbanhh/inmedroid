---
tipo: tecnica
tags: [tecnica]
resumen: "Qué sale de la consola, qué no, y las normas que protegen los datos de quien la usa"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Privacidad y seguridad

La app **no tiene servidor propio**: nadie recibe datos de quien la usa.

## Con quién habla
| Con quién | Para qué | Qué se le envía |
|---|---|---|
| Servidor de Libretro | Emuladores | Nada: solo descarga |
| Carátulas de Libretro, en GitHub | Carátulas | El nombre de la carátula que busca |
| GitHub de Inmedroid | Versiones y la pieza de Telegram | Nada: solo descarga |
| Telegram, si se conecta | La lista y los juegos | La clave y la sesión de quien la usa |

## Normas
- La clave de Telegram es de cada persona. Nunca va en el código, en la app ni en un mensaje.
- Conviene borrar `telegram.txt` de la carpeta de juegos después de conectar: la app guarda su copia.
- «Desconectar» cierra la sesión también en Telegram, y avisa si no lo ha conseguido.
- La firma de la app no se publica jamás, ni su contraseña: ver [[Publicar una versión]].
- Nada de Telegram entra en la copia de seguridad de Android: [[D45 La copia de Android, sin emuladores]].
- Antes de publicar se busca en el código y en la app cualquier dato personal.
- Lo que se descarga para ejecutar se comprueba: SHA-256 en la app y en TDLib, y el propio `.zip` en los emuladores.
- Al descomprimir no se deja que un archivo se salga de su carpeta.

## Permisos que pide
Red y wifi, brillo, vibración, desinstalar apps cuando se pide, instalar sus propias versiones y seguir descargando en segundo plano. Desde la [[v0.6 Todos los emuladores dentro]] no hace falta instalar otras apps.
