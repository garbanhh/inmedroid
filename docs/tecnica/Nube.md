---
tipo: tecnica
tags: [tecnica, nube]
resumen: "Cómo se enseñan juntos los juegos de la consola y los que están en la nube"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Nube

La sección se llama **Nube**, y no Telegram, para que quepan otras. Hoy solo hay una: [[Telegram]]. → [[D22 La sección se llama Nube]]

## Cómo se mezclan
Un juego de la nube es un `Game` normal cuya dirección es `tg:<grupo>/<tema>/<mensaje>`. El grupo hace falta: cada uno numera sus archivos por su cuenta, y sin él se confundían los de dos grupos. Las direcciones de antes de la [[v0.21 Nada se pierde sin avisar]] no lo llevaban; se completan solas si el número y el nombre coinciden con los del grupo de ahora (`adopt`, en `Telegram.kt`).

`blend` (en `Cloud.kt`) lo pone junto a los de la consola y lo esconde si ya está descargado, comparando consola y nombre sin extensión. Las dos listas llegan ya ordenadas, así que se juntan de una pasada.

- Los de la nube llevan una nubecita, y su botón es «Descargar» en vez de «Jugar».
- Mientras baja, la nubecita es un porcentaje.
- Al llegar ocupa el sitio del de la nube, y conserva el favorito.

Se descartó borrar lo apuntado al cambiar de grupo: al volver al primero, la app ya no sabría qué descargó de él ni dejaría quitarlo.

## Qué se ve
Con **Y** en Consolas, en el panel rápido o en Ajustes → Nube: todos, solo instalados o solo los de la nube. Las consolas que se quedan sin nada se apagan o se esconden, según el ajuste.

## Qué cuenta como juego
`remotes` decide con la lista de archivos del grupo:
- la consola sale del tema del grupo; si no la hay, de una extensión exclusiva;
- los partidos en trozos (`.001`, `.002`… o `.part1.rar`…) salen como uno, y si falta uno por el medio no salen. La marca de la página puede ir delante o detrás del número;
- de un disco en varios archivos sale su índice, con el tamaño de todos;
- si está repetido, vale el último subido; en Arcade, antes el de FinalBurn Neo que el de MAME.

## Por qué salen menos juegos que archivos
En un grupo de prueba real, de 110.137 archivos salieron 55.370 juegos:
- 48.363 estaban en temas de consolas que la app aún no lleva;
- unos 6.300 se llamaban igual que otro, casi todos de Arcade, repetidos en varios temas;
- el resto eran trozos de un mismo juego, o archivos que no son juegos.

La pantalla de Telegram lo cuenta, porque si no parece que faltan juegos.

Las copias del mismo juego con **distinto** nombre (otro idioma, otra versión) salen como un solo juego, con todas sus versiones para elegir. → [[D34 Un juego, todas sus versiones]]

## Tamaño
Está pensada para bibliotecas enormes: unos 140.000 archivos y más de 10 TB. Al abrir la app se lee la lista ya hecha: [[D32 La lista de la nube se guarda preparada]]. Ver [[Rendimiento]] y [[Descargas de la nube]].
