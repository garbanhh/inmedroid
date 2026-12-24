---
tipo: decision
tags: [decision]
resumen: "En la copia de seguridad de Android van los ajustes y las partidas que quepan, y nunca los emuladores"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D45 · La copia de Android, sin emuladores

**Decisión:** la copia que hace Android lleva los ajustes y las partidas. Los emuladores y sus archivos se quedan fuera, y si las partidas no caben todas, van primero las que más duele perder.

## Por qué
Android admite unos 25 MB por app, y si hay más no guarda **nada**. Con los emuladores dentro, la app pasa de 300 MB: Android la rechazaba entera, y no se veía en ningún sitio.

## El orden
1. Los ajustes de la app y los de cada juego.
2. Las partidas que hacen los propios juegos: la memoria del cartucho, y las tarjetas de Dreamcast y PlayStation 2.
3. Los huecos y las automáticas, de la más pequeña a la más grande, hasta el 90 % de lo que admite Android.

## Qué se descartó
- **Unas reglas fijas en un archivo,** que es lo normal en Android. Solo saben dejar fuera carpetas enteras: con varias partidas de PSP se volvería a pasar del límite y se perdería todo.
- **Meter las BIOS.** Las puso quien juega, así que las tiene, y con los archivos de los emuladores ocupan 47 MB.

## Lo que no es
No sustituye a una copia que se pueda guardar donde uno quiera. Depende de que la consola tenga cuenta de Google y la copia encendida. Para eso está [[D49 La copia de seguridad en la tarjeta]], desde la [[v0.24 Tus partidas a salvo]].

Las dos preguntan lo mismo a `savesIn`, en `Copies.kt`: qué es una partida y qué no. Hasta la 0.23 la de Android se saltaba las tarjetas y, en cambio, contaba las letras de PSP como partidas, que gastaban buena parte del sitio.

Está en `Backup.kt`. Qué se guarda y dónde: [[Datos que guarda la app]].
