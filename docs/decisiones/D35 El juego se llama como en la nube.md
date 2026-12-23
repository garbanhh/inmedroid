---
tipo: decision
tags: [decision, nube, caratulas]
resumen: "Un juego descargado conserva el nombre y la carátula que tenía en la nube, se llame como se llame por dentro"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D35 · El juego se llama como en la nube

**Decisión:** un juego descargado se sigue llamando como en la nube. Da igual el nombre que trajera el archivo dentro de su `.zip`.

## Por qué
Se vio en la consola real: «007 - Agent Under Fire», de PlayStation 2, salía en la nube con su nombre y su carátula. Al descargarlo pasaba a ser «SLUS-20265», sin carátula, porque el archivo de dentro se llama así. Es el código del disco, y muchas copias de PlayStation y PlayStation 2 lo usan. Quien lo ha elegido por un nombre tiene que encontrarlo por ese nombre.

## Cómo
Son dos cosas, y hacen falta las dos:

1. **La app recuerda el nombre de la nube.** Cada juego (`Game`) lleva `file`, el archivo que hay que abrir, y `name`, el nombre por el que se conoce. De `name` salen el título, la carátula y la versión. Se apunta en `bajados.tsv` y en `biblioteca.tsv`.
2. **El archivo se guarda ya con ese nombre**, si dentro venía uno solo. Así también lo tiene bien quien reinstale la app o abra la carpeta con otro programa.

**Los que ya se habían bajado se arreglan solos** al actualizar: la app sabe de qué archivo de la nube salió cada uno.

## Lo que se cuida
- **Las partidas guardadas** van por el nombre del archivo. Si ya hay alguna con el nombre de dentro, el archivo se guarda con ese. Los que ya están bajados no se tocan.
- **Un juego con varias pistas** no cambia sus archivos, porque el `.cue` los nombra. Su carpeta sí lleva el nombre bueno.
- **La carátula puesta a mano** se conserva: pasa al nombre nuevo, si ese no tenía ya la suya.
- **Los de Arcade** no cambian: se reconocen por el nombre exacto de su `.zip`.

## Qué se descartó
- **Solo cambiar el nombre al archivo.** No arreglaba los ya bajados ni los de varias pistas.
- **Una lista de códigos** para saber que `SLUS-20265` es ese juego. Son miles, habría que mantenerla, y la nube ya dice el nombre.
- **Quedarse con el nombre de dentro cuando parezca mejor.** Obliga a adivinar, y el juego cambiaría de nombre al bajarlo.

## Consecuencias
Los juegos con un código por nombre que no vinieron de la nube siguen saliendo con el código.

Relacionado: [[Descargas de la nube]], [[Biblioteca de juegos]], [[Carátulas]], [[D18 Descomprimir al descargar]].
