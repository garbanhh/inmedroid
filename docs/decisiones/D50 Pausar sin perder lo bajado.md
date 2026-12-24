---
tipo: decision
tags: [decision, nube]
resumen: "Las descargas tienen su pantalla, y al pausar no se pierde lo que ya ha llegado"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D50 · Pausar sin perder lo bajado

**Decisión:** hay una pantalla con todas las descargas: la que está en marcha, cuánto le falta, las que esperan y las que fallaron con su causa. Se pausan y siguen por donde iban, también después de cerrar la app.

## Cómo se pausa
Lo que ha llegado lo guarda TDLib, y al volver a pedir el mismo archivo sigue desde ahí. Pero solo lo recuerda del archivo que tiene a medias:
- **Juego de un archivo:** se suelta la conexión. La consola puede dormirse y no gasta batería.
- **Juego de varios archivos:** se espera con la conexión abierta. Al cerrarla se perderían los que ya habían llegado enteros.
- **Si ya ha llegado todo** y solo falta abrirlo o copiarlo, se deja acabar.

## En la lista
- A sobre la que está en marcha: pausar o seguir. Sobre una que espera: ponerla la siguiente. Sobre una que falló: probar otra vez.
- X la quita, con dos pulsaciones, porque borra lo que llevaba.
- Una que falla se queda en la lista con su porqué. Antes salía un aviso de unos segundos y, si no se estaba mirando, no quedaba rastro.
- El tiempo que falta sale de lo que ha bajado en los últimos segundos. No cuenta los ratos con la consola dormida.

## Qué se descartó
- **Bajar varios a la vez.** Tardan lo mismo en total, gastan más memoria y ninguno se puede empezar antes.
- **Pausar solas al jugar.** Se descargaba mientras se juega a propósito.

Cómo funciona una descarga entera: [[Descargas de la nube]].
