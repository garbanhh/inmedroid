---
tipo: producto
tags: [producto]
resumen: "Qué pantallas hay y qué hace cada botón"
creada: 2026-12-23
actualizada: 2026-12-23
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
| Start | Panel rápido: wifi, Bluetooth, volumen, brillo y modo avión |
| Select | Vuelve a Inicio |

Dentro de un juego los botones son del juego: ver [[Partida]].

## Las pantallas
- **Inicio.** El último juego en grande, los siguientes debajo, «Al azar», «Favoritos», las partidas de las dos últimas semanas y el espacio: lo que queda, lo que ocupan los juegos y lo que ocupan las carátulas.
- **Consolas.** A la izquierda, la lista de marcas; a la derecha, las fotos de sus consolas. Al entrar en una marca, la lista pasa a ser la de sus consolas y a la derecha salen los juegos. Un paso más a la derecha y ya se eligen. → [[D21 Menú por marcas]]
- **Ficha de un juego.** Jugar o descargar, favorito, cambiar la carátula y quitarlo de la consola si vino de la nube.
- **Versiones de un juego.** Sale al descargar un juego que tiene varias, y con el botón «Versiones» de su ficha cuando ya se tiene alguna. A descarga o juega, X la quita de la consola. → [[D34 Un juego, todas sus versiones]]
- **Favoritos**, con un filtro por consola.
- **Apps.** Las de Android, por nombre o por uso. Con Y se ocultan.
- **Ajustes.** Secciones a la izquierda y sus opciones a la derecha: Consola, Juegos, Nube, Carátulas, Aspecto, Apps e Información.
- **Ajustes de un emulador.** En Consolas, con X sobre la consola; o en Ajustes → Juegos → Emuladores, con Y o con su botón «Ajustes». Ahí está también «Instalar BIOS»: [[D36 Instalar la BIOS con un botón]]. Pestañas que se cambian con L1 y R1, las mismas que jugando. → [[Ajustes de los emuladores]]
- **Buscar.** Un teclado en pantalla, siempre entero, y los resultados al lado, de todas las consolas a la vez. No hace falta escribir el nombre exacto: [[D39 Se busca por palabras]].

## Los dos temas
En Ajustes → Aspecto → «Tema» se elige cómo se dibujan los menús: **Clásico**, el de fábrica, o **Con detalle**. Las pantallas y los botones son los mismos. Lo que cambia en «Con detalle»:
- Al cambiar de pestaña, el marco se queda en ella: a la lista se baja con la cruceta o con A. En el Clásico se entra directamente en la lista. → [[D38 El marco se queda arriba]]
- Las marcas salen con su logotipo. → [[D37 Las marcas con su logotipo]]
- Inicio no lleva «Al azar» ni el contador de partidas. El juego al azar está en la lista de marcas de Consolas, con X.
- En Consolas se ve el año de cada una, en qué venían sus juegos, cuántos están aquí y cuántos en la nube.
- Abajo, junto a la hora, sale cómo va la descarga.

El porqué y cómo está hecho: [[D33 Un tema con más detalle]].

## Cómo funciona por dentro
Cada pantalla se describe como **filas de elementos** (`rows()` en `App.kt`) y la cruceta mueve la marca (`sel`) por esas filas. No se usa el foco de Android. El porqué está en [[D23 Selección por filas]].
