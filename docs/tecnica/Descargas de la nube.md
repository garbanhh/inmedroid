---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Qué pasa al elegir un juego de la nube, con comprimidos, trozos y discos"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Descargas de la nube

1. Entra en una cola. Se baja uno cada vez.
2. Se mira si hay sitio: hace falta el tamaño del juego más 200 MB, y también en la memoria de la consola si los juegos van en una tarjeta.
3. TDLib lo baja a la memoria de la app y se copia a la carpeta de su consola con el nombre `….descargando`. Solo al terminar recibe el suyo, para que nadie lo tome por un juego entero.
4. Sale en la lista al momento, sin volver a mirar la carpeta.

Sigue con la pantalla apagada y mientras se juega (`Downloads.kt`). Si la app se cierra, continúa donde iba.

## Comprimidos
Se abren al llegar y **solo se queda el juego**. → [[D18 Descomprimir al descargar]]
- `.zip` y `.7z`: si el emulador los abre así, se dejan.
- `.rar`: con libarchive (`Rar.kt`), también en partes. Si falta la última, los datos se acaban sin avisar; por eso se cuentan los bytes.
- `.001`, `.002`…: se pegan.
- Los de Arcade no se abren: su emulador necesita el `.zip`.

## Lo que se trae además
- De un `.cue`, `.gdi` o `.m3u`, los archivos que nombra.
- En Arcade, la BIOS de la placa y el juego original, si están en el grupo.

## Cuando no sirve
Protegido con contraseña, incompleto, sin ningún juego dentro, en `.cia` o cifrado: se explica la causa, se borra lo bajado y no se deja nada a medias.

## Quitarlo de la consola
«Quitar de la consola» borra solo lo que la app creó al descargarlo. En la nube sigue estando. Solo sale en los juegos que vinieron de ahí.
