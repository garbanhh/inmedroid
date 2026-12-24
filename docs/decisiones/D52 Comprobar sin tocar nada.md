---
tipo: decision
tags: [decision, juegos]
resumen: "«Comprobar mi consola» dice qué falla y cómo se arregla, pero no cambia nada por su cuenta"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D52 · Comprobar sin tocar nada

**Decisión:** un botón que lo repasa todo y hace una lista: primero lo que no va a funcionar, luego lo que conviene hacer y al final lo que está bien. Cada problema se arregla con A, uno a uno.

## Qué mira
- La carpeta de juegos y el sitio libre.
- Emuladores que faltan, y si hay versiones nuevas de ellos o de la app.
- **Emuladores dañados.** Al instalar uno se apunta un código sacado de todo el archivo, y aquí se vuelve a sacar. De los que se instalaron antes de la 0.25 no hay código: se mira que no les falte un trozo. Con A se descarga otra vez, y el dañado no se queda como «la versión anterior». → [[D44 Volver al emulador anterior]]
- La BIOS, solo de las consolas que tienen juegos.
- **Archivos rotos:** vacíos, a medias, con el nombre de una cosa y otra dentro, o cifrados en 3DS.
- Pistas que faltan de un `.cue`, un `.gdi` o un `.m3u`, o que están vacías, y discos que faltan. También si es ese archivo el que no lleva nada.
- **Juegos repetidos:** el mismo archivo dos veces en la misma consola, aunque se llame distinto. Dice cuánto sobra y dónde está cada uno.
- Descargas que fallaron, están en pausa o dejaron restos.
- La última copia de seguridad: cuánto hace, y si está bien por dentro. Si no lo está, busca otra que sí y dice cuál: [[D49 La copia de seguridad en la tarjeta]].

## Solo dice lo que es seguro
De cada juego mira el principio y, en los `.zip`, el final. Tarda segundos y no abre ninguno. Con eso se sabe que uno está roto; que esté bien, no. Por eso no dice «este juego funciona».

La copia de seguridad es la excepción: se lee entera. Es un solo archivo, y es el que tiene que servir el día que falle lo demás. Hasta la 0.24 solo se leía el principio, y una estropeada por dentro salía como buena.

## Cómo se sabe que dos juegos son el mismo
Primero, los que ocupan exactamente lo mismo. Solo esos se comparan por dentro: hasta 200 MB, enteros; los más grandes, en 1.500 trozos repartidos de punta a punta.

Hacen falta tantos porque una traducción de aficionados puede ocupar lo mismo que el original y cambiar unas pocas letras. Con pocos trozos saldrían como repetidos y no lo son.

**La app no borra ninguno.** A lleva a su ficha. Si uno vino de la nube, ahí se puede quitar; si no, dice dónde está para hacerlo a mano: [[D12 La carpeta de juegos solo se lee]].

De los juegos en varios archivos (`.cue`, `.gdi`, `.m3u`) no lo dice: el archivo que los une es casi igual en todos.

## Los restos
De los restos de descargas solo ofrece quitar los que empezó la app: [[D12 La carpeta de juegos solo se lee]].

## Qué se descartó
- **Arreglarlo todo de una pulsación.** Borrar un resto y descargar un emulador no son lo mismo, y quien mira tiene que saber qué se hace.
- **Abrir cada juego para ver si arranca.** Con cientos de juegos serían horas.
- **Leer los juegos enteros.** Encontraría más, pero en una tarjeta de 256 GB tarda más de una hora.
- **Decir los juegos sin carátula como un aviso.** No es un fallo, y taparía los que sí lo son. Se dice cuántos faltan al final, con lo que está bien.
- **Llamar repetidas a dos versiones del mismo juego.** Una en español y otra en inglés se tienen a propósito. → [[D34 Un juego, todas sus versiones]]
- **Borrar los repetidos con un botón.** Puede que uno esté ahí para otro emulador, y eso no lo sabe la app.

Está en `Checkup.kt`.
