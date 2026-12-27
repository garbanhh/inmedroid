---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Qué ajustes hay, cómo se describen, dónde se guardan y cuándo se notan"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Ajustes de los emuladores

Cada emulador tiene los suyos, repartidos en pestañas. Por qué son así: [[D28 Ajustes por pestañas]]. Por qué se deshacen solos: [[D29 Un ajuste nunca deja un juego sin abrir]].

## Dónde se ven
- **Jugando:** en el menú de la partida, a la derecha de «Partida». Valen solo para ese juego; con Y se cambian para todos los de la consola. → [[D40 Cada juego con sus ajustes]]
- **Sin jugar:** en Consolas, con X sobre una consola. También en Ajustes → Juegos → Emuladores, con Y o con el botón «Ajustes» de cada uno. Ahí son siempre para todos los juegos.

| Pestaña | Qué lleva |
|---|---|
| Partida | Seguir, guardar, cargar, disco, velocidad, optimizar, emulador, panel de datos, empezar de nuevo y salir. Solo jugando |
| Imagen | Definición, forma, texturas, colores, filtro y tamaño |
| Velocidad | Saltar imágenes, potencia, cargas rápidas |
| Sonido | Calidad, canales, micrófono, sonido del juego y retraso |
| Mando | Joysticks, zona muerta, vibración, botones cambiados y botón automático |
| Teclas | Qué tecla aprieta cada botón. Solo en los ordenadores: [[Teclado]] |
| Consola | «Instalar BIOS» en las consolas que la usan, idioma, región, modelo y volver a lo de fábrica |
| Panel | Los datos que salen encima del juego. Son los mismos en todas las consolas: [[Panel de datos]] |

Una pestaña sin nada que elegir no sale: en NES no hay «Velocidad».

## Los botones
| Botón | Qué hace |
|---|---|
| L1 / R1 | Cambia de pestaña |
| Arriba / abajo | Cambia de ajuste. Al llegar al final pasa de página |
| Izquierda / derecha | Cambia el valor, sin abrir nada |
| A | Abre la lista con todos los valores. Si solo hay dos, cambia al otro |
| X | Pone el de fábrica |
| Y | Jugando: solo para este juego, que es como empieza, o para todos |
| B | Cierra la lista, o vuelve al juego |

Un punto marca lo que se ha cambiado. Debajo se explica para qué sirve lo marcado, si el cambio es solo de ese juego o de todos, cuál es el de fábrica y cuándo se nota.

«Volver a lo de fábrica» quita los cambios de ese juego o los de toda la consola, según lo que diga Y. Si la consola tiene algo puesto para todos, al juego se le apunta lo de fábrica, para que mande lo suyo.

## Que los elija la app
«Optimizar», en la pestaña «Partida», prueba los que cambian la velocidad o la definición y deja los mejores en ese juego. → [[Optimizar un juego]]

## Cómo se describen (`Options.kt`)
Una función por emulador, con una línea por ajuste: clave, nombre, explicación, valor de fábrica y valores con su nombre en castellano. Hay unos 500, y 13 que aplica la propia app en todas las consolas (`common`).

| Marca | Qué significa |
|---|---|
| `reopen` | El emulador solo lo mira al abrir el juego. Se reabre solo y sigue donde estaba |
| `fresh` | Lo mira el propio juego al arrancar, como el idioma. Se nota al «Empezar de nuevo» |
| `ours` | Nuestro valor de fábrica no es el del emulador, así que se le manda siempre |
| `own` | Se guarda siempre para cada juego: tipo de mando, joystick derecho, botón automático |
| `needs` | Solo sale si otro ajuste tiene cierto valor |
| `wii` | Solo sale en juegos de Wii |

**Al emulador solo se le manda lo que se ha cambiado.** Así, si mejora su valor de fábrica, lo aprovechamos.

### Añadir uno
1. Buscar su clave y sus valores exactos en `app/src/test/resources/opciones.txt`.
2. Añadir la línea en la función de su emulador, con una explicación que quepa en dos líneas de 640×480.
3. **Comprobar que hace algo dentro de nuestra app** (ver abajo).
4. Pasar las pruebas: `OptionsTest` avisa si no existe, si el valor de fábrica no es ese o si no cabe.

## «Instalar BIOS» no es un ajuste
Es un botón dentro del tablero (`BIOS_KEY`): no guarda ningún valor, abre el selector de archivos y a su lado dice si está puesta. «Volver a lo de fábrica» no la quita. → [[D36 Instalar la BIOS con un botón]]

Hasta la 0.17, «Logo al encender» de las consolas de Sega no hacía nada: pedía un archivo que no había manera de poner. Ahora la BIOS se puede instalar, y al hacerlo se activa.

## Los que no se han puesto porque no harían nada
LibretroDroid no le da al emulador todo lo que da RetroArch. Un ajuste que dependa de eso saldría en el menú y no cambiaría nada:

| Ajuste | Qué le falta |
|---|---|
| «Saltar imágenes cuando haga falta» en Game Boy Advance, Mega Drive, los Arcade de FinalBurn Neo, Jaguar y PlayStation | Nada: desde la 0.31 funcionaría. Pero los tres del medio ya no dibujan lo que no se ve sin tener que decírselo, y en los otros dos no se gana nada. En 32X y en los Arcade de MAME sí ayuda, y viene puesto: [[D69 Solo se dibuja lo que se va a ver]] |
| Sonido «por su cuenta» en Dolphin | Saber cómo va de lleno el sonido |
| Mover la consola en 3DS | Los sensores |
| Micrófono de verdad en DS y 3DS | El permiso, que la app no pide. En DS lo de fábrica es «Soplar», que es para lo que más se usa |
| Potencia en MAME 2003-Plus | No cambia la velocidad en el juego medido y, si se toca jugando, lo cierra |
| Las figuras de Saturn «con la gráfica» (`gpu_tesselation`) | En las tarjetas que no pueden, la pantalla se queda vacía: [[D29 Un ajuste nunca deja un juego sin abrir]] |

La prueba `nadaQueNoHagaNada` evita que vuelvan.

## Los que el emulador no conoce
Al abrir un juego, el emulador dice qué ajustes tiene, y a veces depende del juego: MAME solo enseña los que ese juego usa. El menú esconde los demás (`Board.limit`) y lo apunta en el registro, etiqueta «Cartucho». Desde el launcher, sin juego abierto, salen todos.

## Dónde se guardan (`Choices.kt`)
- `files/ajustes/<consola>.txt`: para todos sus juegos.
- `files/ajustes/<consola>/<archivo del juego>.txt`: solo para ese. Gana al anterior, y es donde se guarda lo que se cambia jugando si no se dice otra cosa.
- `files/ajustes/todas.txt`: el panel de datos, que vale en todas las consolas. Ni Y ni «Volver a lo de fábrica» lo tocan. → [[D48 Un panel para todas las consolas]]

Son texto, `clave=valor`. Las que empiezan por `app_` son de la app; las demás llevan delante el emulador, porque Azahar y Citra usan los mismos nombres con valores distintos. Un valor que ya no exista se ignora.

Lo elegido antes de la 0.14 se pasa solo la primera vez, desde `partida.xml`.

## Los de toda la app
- **Filtro:** nítida, suave, realzada, tele antigua o pantalla LCD.
- **Botón automático:** mientras se mantiene, se pulsa solo muchas veces por segundo.
- **Zona muerta y fuerza del joystick:** `shaped()` en `Pads.kt`. → [[Mandos]]
- **Vibración:** solo sale si la consola puede y el emulador la usa. En PlayStation 2 no se ha puesto: no se pudo confirmar que funcione.
- **Panel de datos:** hasta la 0.22 era «Datos en pantalla», con imágenes por segundo, hora y batería. → [[Panel de datos]]

Relacionado: [[Partida]], [[Emuladores]], [[Mandos]], [[Pruebas]].
