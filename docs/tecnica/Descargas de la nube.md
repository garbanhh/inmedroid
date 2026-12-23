---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Qué pasa al elegir un juego de la nube, con comprimidos, trozos y discos"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Descargas de la nube

Si el juego tiene varias versiones, primero se elige una. → [[D34 Un juego, todas sus versiones]]

1. Entra en una cola. Se baja uno cada vez. Los discos de una misma versión van seguidos, y la ficha dice por cuál va. Con el primero ya se puede empezar a jugar: el aviso dice «ya está el disco 1 de 2», y «listo para jugar» solo sale cuando están todos.
2. Se mira si hay sitio: hace falta el tamaño del juego más 200 MB, y también en la memoria de la consola si los juegos van en una tarjeta.
3. TDLib lo baja a la memoria de la app y se copia a la carpeta de su consola con el nombre `….descargando`. Solo al terminar recibe el suyo, para que nadie lo tome por un juego entero.
4. Sale en la lista al momento, sin volver a mirar la carpeta.

Si Telegram corta la descarga, se sigue sola desde donde iba (`fetch`, en `Telegram.kt`). Si se corta tres veces más sin avanzar nada, se avisa. Cuando a un juego en la consola le falta un disco, su ficha lleva el botón «Versiones», y desde ahí se pide.

Sigue con la pantalla apagada y mientras se juega (`Downloads.kt`). Si la app se cierra, continúa donde iba.

## Comprimidos
Se abren al llegar y **solo se queda el juego**. → [[D18 Descomprimir al descargar]]
- **Conserva el nombre de la nube.** Si dentro hay un solo archivo, se guarda con ese nombre, salvo que ya haya partidas con el de dentro. Si hay varias pistas, los archivos no cambian y es la app la que recuerda el nombre. → [[D35 El juego se llama como en la nube]]
- `.zip` y `.7z`: si el emulador los abre así, se dejan.
- `.rar`: con libarchive (`Rar.kt`), también en partes. Si falta la última, los datos se acaban sin avisar; por eso se cuentan los bytes.
- `.001`, `.002`…: se pegan.
- **Un `.zip` dentro de un `.rar`** se abre también, sin guardarlo antes (`nested`, en `Cloud.kt`). Así vienen muchos de Wii. La primera pasada, la que mira qué hay, se para en cuanto da con el juego: si no, habría que leer 4 GB dos veces.
- Los de Arcade no se abren: su emulador necesita el `.zip`.

## Lo que se trae además
- De un `.cue`, `.gdi` o `.m3u`, los archivos que nombra.
- En Arcade, la BIOS de la placa y el juego original, si están en el grupo.

## Cuando no sirve
Protegido con contraseña, incompleto, sin ningún juego dentro, en `.cia` o cifrado: se explica la causa, se borra lo bajado y no se deja nada a medias.

## Quitarlo de la consola
«Quitar de la consola» borra solo lo que la app creó al descargarlo. En la nube sigue estando. Solo sale en los juegos que vinieron de ahí. Si el juego va en varios discos, los quita todos. En la lista de versiones se hace con X, y solo quita esa.
