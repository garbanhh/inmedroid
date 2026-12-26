---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "Cómo llegan los botones y las palancas a los menús y a los juegos, consola por consola"
creada: 2026-12-23
actualizada: 2026-12-26
---
# Mandos

## En los menús
`MainActivity` recoge las teclas en `dispatchKeyEventPreIme`, antes que Android. Si no, la primera pulsación de la cruceta después de tocar la pantalla se pierde, porque el sistema la gasta en salir del modo táctil.

Al optimizar hay una pantalla encima del menú, y la palanca y la cruceta tienen que moverla a ella. En muchos mandos la cruceta no es un botón, sino un eje (HAT), y llega por el mismo camino que la palanca: lo que se cambie en uno hay que probarlo en los dos.

## En los juegos
**El primer mando que pulsa algo es el jugador 1**, el siguiente el 2, y así hasta cuatro (`Pads.kt`). → [[D20 El primero que pulsa es el jugador 1]]

- En las portátiles de un solo jugador (Game Boy, DS, PSP, Neo Geo Pocket, WonderSwan, Lynx, Supervision, Game & Watch…), cualquier mando vale.
- Los botones que forman parte de la consola son un solo mando, aunque Android los reparta en varios.
- Los teclados y botones sueltos son siempre del jugador 1.
- Una palanca que tiembla sin que nadie la toque no cuenta como pulsar.
- En consolas sin palanca, la palanca hace de cruceta.
- Dolphin y el emulador de PC Engine y PC Engine CD no escuchan hasta que se les «conecta» un mando (`setControllerType`). Lo dice `plug` en `CORES`. Los de Amstrad, Commodore 64, MSX, Amiga y X68000, tampoco: a esos se les enchufan dos al empezar, uno por jugador (`padType`).

## Si se desconecta el mando
Si se estaba jugando con él, el juego se para, se abre el menú y se dice por qué. Se sigue con ese mando, con otro o con los botones de la consola.

- **Cuenta el que se está usando** (`Hands`, en `Pads.kt`): el último que apretó algo, o uno que lo hizo en el último minuto. Así se cuida también al segundo jugador.
- **Los que se apagan solos** por llevar un rato sin tocarse, mientras se juega con otro, no paran nada.
- Los botones de la propia consola no se pueden desconectar.

## El joystick derecho
Cada consola dice en `Core.right` qué se puede hacer con él. El primero de la lista es lo que viene puesto. → [[D25 El joystick derecho según la consola]]

| Consolas | Qué hace |
|---|---|
| PlayStation, PlayStation 2, Nintendo 64, GameCube y Wii, Nintendo 3DS, DS, Virtual Boy, Arcade, Atari 5200 y 7800, Intellivision y ColecoVision | El suyo de verdad (`OWN`): cada emulador sabe qué hacer con él |
| PSP | Hace de △ ✕ □ ○ (`BUTTONS`). En la pestaña «Mando» se puede cambiar a la cruceta o a nada |
| Dreamcast, NAOMI y Atomiswave | Nada. En la pestaña «Mando» se puede poner como A B X Y o como la cruceta |
| Las demás | Nada, y sin opción: nunca aprieta un botón |

- **Qué es «el suyo»:** en Nintendo 64, los botones C; en GameCube, la palanca C; en 3DS, la palanca C y el puntero; en DS, el puntero de la pantalla táctil; en Virtual Boy, la segunda cruceta que tenía el mando (`vb_right_analog_to_digital`); en Atari 5200, los números de su mando; en Atari 7800, disparar hacia los lados, si se activa «Dos joysticks»; en Intellivision, los números de su mando; en ColecoVision, los dos botones de más del mando grande.
- **PSP no tenía joystick derecho.** Sus juegos mueven la cámara con △ ✕ □ ○, y por eso el joystick aprieta esos botones: arriba △, abajo ✕, izquierda □ y derecha ○. Cambiar A por B en el menú no le afecta.
- **Aprieta pasado medio recorrido y suelta por debajo de un tercio** (`Stick`), para que no tiemble en el límite.
- Si el botón de verdad y el joystick aprietan lo mismo, no se suelta hasta que se sueltan los dos (`Presses`).
- Unos mandos lo dan en los ejes Z y RZ, y otros en RX y RY: se mira cuál tiene cada uno (`rightAxes`).
- Lo elegido se guarda para cada juego.

## Las consolas con botones raros
| Consola | Cómo van |
|---|---|
| Atari 2600 | A dispara. SELECT y START son los botones Select y Reset de la propia consola. En los juegos de rueda, el joystick la gira |
| Atari 5200 | El mando tenía números: el joystick derecho los marca, R es el 0, X la almohadilla y Y el asterisco |
| Neo Geo Pocket | A y B estaban cambiados en el emulador, y se han puesto como en la consola |
| WonderSwan | Tenía dos crucetas. En los juegos de pie la cruceta mueve y los botones de arriba hacen de A y B |
| NAOMI | START empieza: no hay que echar monedas. Alguno las pide igual, como House of the Dead 2: dos veces SELECT, y START |
| Atomiswave | SELECT echa una moneda, y START empieza |

En NAOMI y Atomiswave los botones van como en Arcade.

### Las rarezas
Casi todas tenían mandos que no se parecen a ninguno. Donde solo había un botón de disparo, está en A.

| Consola | Cómo van |
|---|---|
| Game & Watch | Cada maquinita tenía los suyos: **START dice en pantalla qué hace cada uno**. L1 empieza el juego A, y R1, el B. SELECT acerca la pantallita. L2 es la hora, y R2, el botón de reinicio |
| Pokémon Mini | A y B. R es el tercero, el C. L la agita, y SELECT la apaga |
| Atari Jaguar | A, B y Y son A, B y C. SELECT hace la pausa y START es «Option». El mando tenía números: X es el 0, y L1, R1, L2, R2, L3 y R3, del 1 al 6 |
| ColecoVision | A y B disparan. Los números, para elegir el nivel al empezar: Y es el 1, X el 2, L1 el 3, R1 el 4, L2 el 5, R2 el 6, L3 el 7 y R3 el 8. START es el asterisco, y SELECT, la almohadilla |
| Odyssey 2 | A es su único botón. SELECT enseña su teclado, y Y lo cambia de sitio. Los números, para elegir el juego: X es el 0, y L1, R1, L2, R2, L3 y R3, del 1 al 6 |
| Intellivision | A, B y Y son sus tres botones. L1 y R1 enseñan los números, que se eligen con la cruceta. X repite el último, L2 borra y R2 acepta. START para, y SELECT cambia de mando |
| Channel F | Su mando era un puño que se empujaba, se levantaba y se giraba. B empuja, X levanta, A gira a la derecha y Y a la izquierda. **START enseña los botones de la consola**, que es con lo que se elige el juego. SELECT cambia de mando |
| Vectrex | Sus cuatro botones iban en fila: Y, X, B y A son el 1, el 2, el 3 y el 4. La palanca es la de verdad |
| Supervision y Uzebox | Como se espera: A, B, SELECT y START, y en Uzebox los mismos que en Super Nintendo |

Las cinco de disco van como sus emuladores los ponen, sin cambiar ninguno. Mega-CD es igual que Mega Drive, y PC Engine CD, que PC Engine.
- **Saturn:** el mando es el normal, y la palanca hace de cruceta. En «Mando» se puede poner el de joystick, que entienden pocos juegos.
- **Neo Geo CD, PC Engine CD y 3DO** empiezan con START, aunque en pantalla lo llamen RUN o P.

## Los ordenadores
El mando de entonces era una palanca con un solo botón: está en A. Lo demás se hacía con el teclado, que sale con Select: [[Teclado]]. Los botones que sobran llevan de fábrica las teclas que más se piden al empezar un juego.

| Ordenador | A | B | X | Y | L1 · R1 | L2 · R2 | START |
|---|---|---|---|---|---|---|---|
| ZX Spectrum | Disparo | Arriba, para saltar | 0 | Espacio | 1 · 2 | 3 · 4 | Enter |
| ZX81 | Automático | Automático | Automático | Espacio | Automático | Automático | New Line |
| Amstrad CPC | Disparo | Segundo disparo | Automático | Espacio | Control · Enter | F1 · F2 | Return |
| Commodore 64 | Disparo | Arriba, para saltar | Return | Espacio | F3 · F5 | F7 · Run/Stop | F1 |
| MSX | Disparo | Segundo disparo | Espacio | Return | F1 · F2 | F3 · F5 | Espacio |
| Amiga | Disparo | Segundo disparo | Espacio | Return | F1 · F2 | Botones del ratón | P |
| Sharp X68000 | Disparo | Segundo disparo | Espacio | Escape | Opt 1 · Opt 2 | Botones del ratón | Return |

- **«Automático»** es lo que diga el emulador. EightyOne y Caprice32 reconocen muchos juegos y ponen sus teclas. Si no conoce el juego, el ZX81 usa las teclas de cursor, 5, 6, 7 y 8, y el 0 para disparar.
- **Los de Spectrum tenían mandos distintos,** y cada juego entendía unos u otros. Viene puesto Kempston, el más corriente. En el menú del juego hay que elegir el mismo que en la pestaña «Mando», donde también están «Cursor», los dos de Sinclair y «Teclas Q A O P».
- **Commodore 64 tenía dos enchufes.** Casi todos los juegos de un jugador usan el 2, que es el que viene puesto. El segundo mando va al otro.
- **En Amiga y X68000 el joystick derecho es el ratón.** → [[D68 El joystick derecho hace de ratón]]
- **En Amiga, el botón B** puede ser «Arriba, para saltar» en vez del segundo disparo: muchos juegos solo usaban uno.
- **En X68000 no se ofrecen los mandos de seis botones** de Capcom. El emulador los trae, pero Street Fighter II no les hizo caso, y un ajuste que no hace nada no se enseña: [[D28 Ajustes por pestañas]]. Con el mando normal da puñetazos y patadas.
- La cruceta también puede llevar teclas.

## Lo que se puede cambiar
En la pestaña «Mando» de los [[Ajustes de los emuladores]]:
- **Zona muerta y fuerza** del joystick (`shaped`): cuánto hay que moverlo para que cuente y lo pronto que llega al tope.
- **Joystick izquierdo** también como cruceta.
- **Botón automático:** se pulsa solo muchas veces por segundo mientras se mantiene.
- **Botones cambiados:** A por B y X por Y, o L1 y R1 por L2 y R2.
- **Vibración**, si la consola y el emulador pueden.

## El fallo de la 0.11
En la consola real no respondía ningún botón dentro de los juegos: PSP, Game Boy, GameCube, Wii y DS. En el ordenador sí.

- **Causa:** se usaba el número de mando de Android menos uno como número de jugador. En la consola real, el mando propio era el 2, así que el juego lo tomaba por el segundo jugador.
- **Por qué no se vio antes:** la consola virtual siempre le daba el 1.
- **Cómo se reprodujo:** con dos mandos virtuales a la vez, dejando quieto el primero. Ver [[Pruebas]].
