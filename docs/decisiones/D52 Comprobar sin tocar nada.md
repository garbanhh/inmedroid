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
- La BIOS, solo de las consolas que tienen juegos.
- **Archivos rotos:** vacíos, a medias, con el nombre de una cosa y otra dentro, o cifrados en 3DS.
- Pistas que faltan de un `.cue`, un `.gdi` o un `.m3u`, y discos que faltan.
- Descargas que fallaron, están en pausa o dejaron restos.
- Cuánto hace de la última copia: [[D49 La copia de seguridad en la tarjeta]].

## Solo dice lo que es seguro
De cada archivo mira el principio y, en los `.zip`, el final. Tarda segundos y no abre ninguno. Con eso se sabe que uno está roto; que esté bien, no. Por eso no dice «este juego funciona».

## Qué se descartó
- **Arreglarlo todo de una pulsación.** Borrar un resto y descargar un emulador no son lo mismo, y quien mira tiene que saber qué se hace.
- **Abrir cada juego para ver si arranca.** Con cientos de juegos serían horas.
- **Leer los archivos enteros.** Encontraría más, pero en una tarjeta de 256 GB tarda más de una hora.
- **Decir los juegos sin carátula.** No es un fallo, y taparía los que sí lo son.

Está en `Checkup.kt`.
