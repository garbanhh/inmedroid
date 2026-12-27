---
tipo: producto
tags: [producto]
resumen: "Qué pantallas hay y qué hace cada botón"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Pantallas y navegación

Arriba hay cinco pestañas: **Inicio, Consolas, Favoritos, Apps y Ajustes**, más la lupa y el panel rápido. L1 y R1 cambian de pestaña desde cualquiera de ellas.

## Los botones

| Botón | Qué hace |
|---|---|
| Cruceta | Mueve lo marcado |
| A | Entrar, jugar o descargar |
| B | Volver |
| X | En Inicio y Favoritos, buscar. En una consola, cambia entre carátulas y lista. En la lista de marcas, juego al azar. Sobre una consola, sus ajustes |
| Y | Favorito. En Consolas, cambia entre todos los juegos, los instalados y los de la nube |
| L1 / R1 | Pestaña o consola anterior y siguiente |
| L2 / R2 | Salta a la letra anterior o siguiente en listas largas. En las versiones de un juego, de apartado en apartado |
| Start | Panel rápido: qué juegos se ven, idioma, wifi, Bluetooth, volumen, brillo y modo avión |
| Select | Vuelve a Inicio |

Dentro de un juego los botones son del juego: ver [[Partida]]. En los ordenadores, Select saca el teclado: [[Teclado]].

## Las pantallas
- **Inicio.** El último juego en grande, los siguientes debajo, «Al azar», «Favoritos», las partidas de las dos últimas semanas y el espacio: lo que queda, lo que ocupan los juegos y lo que ocupan las carátulas.
- **Consolas.** A la izquierda, la lista de marcas; a la derecha, las fotos de sus consolas. Al entrar en una marca, la lista pasa a ser la de sus consolas y a la derecha salen los juegos. Un paso más a la derecha y ya se eligen. → [[D21 Menú por marcas]]
- **Ficha de un juego.** Cuándo se jugó, cuántas veces, cuánto tiempo y en qué idioma está. Botones: jugar o descargar, versiones si tiene varias, favorito, cambiar la carátula, listas y quitarlo de la consola si vino de la nube. Si no caben todos los botones, los últimos llevan solo el dibujo; en pantallas anchas, el Clásico los pone en dos filas.
- **Listas de un juego.** En cuáles está. A lo mete o lo saca, Y cambia el nombre de la lista y X la borra. → [[D53 Listas dentro de Favoritos]]
- **Versiones de un juego.** Sale al descargar un juego que tiene varias, y con el botón «Versiones» de su ficha cuando ya se tiene alguna. A descarga o juega, X la quita de la consola. → [[D34 Un juego, todas sus versiones]]
- **Favoritos.** Arriba se elige qué se ve: todos, una de las listas propias o una consola.
- **Apps.** Las de Android, por nombre o por uso. Con Y se ocultan.
- **Ajustes.** Secciones a la izquierda y sus opciones a la derecha: Consola, Juegos, Nube, Carátulas, Aspecto, Apps, Mantenimiento e Información.
- **BIOS de tu grupo.** En Ajustes → Nube → Telegram → BIOS, si el grupo tiene ese tema. En qué consola está puesta cada una. L1 y R1 pasan de página. → [[D72 Las BIOS en su propio tema]]
- **Descargas.** En Ajustes → Nube. Lo que se está bajando, cuánto falta, lo que espera y lo que falló con su causa. A pausa, sigue o adelanta; X quita. → [[D50 Pausar sin perder lo bajado]]
- **Mantenimiento**, en Ajustes, con tres pantallas:
  - **Comprobar mi consola.** Lo repasa todo y dice qué falla y cómo se arregla. Lo más grave sale primero, ya marcado. → [[D52 Comprobar sin tocar nada]]
  - **Copia de seguridad.** Guardar, y recuperar una de las que hay. «Buscar otra» abre una que esté en otro sitio. → [[D49 La copia de seguridad en la tarjeta]]
  - **Espacio ocupado.** Qué ocupa cada cosa, y quitar lo que se puede recuperar. → [[D51 Solo se quita lo que se puede recuperar]]
- **Ajustes de un emulador.** En Consolas, con X sobre la consola; o en Ajustes → Juegos → Emuladores, con Y o con su botón «Ajustes». Ahí está también «Instalar BIOS»: [[D36 Instalar la BIOS con un botón]]. Pestañas que se cambian con L1 y R1, las mismas que jugando. → [[Ajustes de los emuladores]]
- **Buscar.** Un teclado en pantalla, siempre entero, y los resultados al lado, de todas las consolas a la vez. No hace falta escribir el nombre exacto: [[D39 Se busca por palabras]]. Debajo de cada juego sale su consola con el nombre entero: «Nintendo DS» y no «DS», «Game Boy Advance» y no «GBA». Los nombres cortos se quedan solo donde no caben, en las etiquetas de las fotos.

## Qué juegos se ven
Dos botones del panel rápido, que también están en Ajustes:
- **Juegos:** todos, los instalados o los de la nube. En Consolas se cambia además con Y.
- **Idioma:** todos o solo en español. → [[D54 Solo en español]]

Con el de español puesto, cada consola lo dice junto a su número de juegos. Si no, parecería que faltan.

## Los dos temas
En Ajustes → Aspecto → «Tema» se elige cómo se dibujan los menús: **Clásico**, el de fábrica, o **Con detalle**. Las pantallas y los botones son los mismos. Lo que cambia en «Con detalle»:
- Al cambiar de pestaña, el marco se queda en ella: a la lista se baja con la cruceta o con A. En el Clásico se entra directamente en la lista. → [[D38 El marco se queda arriba]]
- Las marcas salen con su logotipo. → [[D37 Las marcas con su logotipo]]
- Inicio no lleva «Al azar» ni el contador de partidas. El juego al azar está en la lista de marcas de Consolas, con X.
- En Consolas se ve el año de cada una, en qué venían sus juegos, cuántos están aquí y cuántos en la nube.
- Abajo, junto a la hora, sale cómo va la descarga.

El porqué y cómo está hecho: [[D33 Un tema con más detalle]].

## Para verlo mejor
En Ajustes → Aspecto, y valen en los dos temas y dentro de los juegos: → [[D57 Que se lea bien]]
- **Tamaño de la letra:** normal o grande.
- **Apariencia → Mucho contraste:** fondo negro, letra blanca y lo elegido en amarillo.
- **Animaciones:** se pueden quitar.

## Cómo funciona por dentro
Cada pantalla se describe como **filas de elementos** (`rows()` en `App.kt`) y la cruceta mueve la marca (`sel`) por esas filas. No se usa el foco de Android. El porqué está en [[D23 Selección por filas]].
