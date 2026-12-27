---
tipo: decision
tags: [decision, emuladores, rendimiento]
resumen: "Las vueltas de más que hace un juego atrasado no se dibujan, y solo se hacen si de verdad ayudan"
creada: 2026-12-27
actualizada: 2026-12-27
estado: vigente
---
# D69 · Solo se dibuja lo que se va a ver

**Decisión:** Cuando un juego se atrasa, la app puede hacer alguna vuelta de más sin enseñarla, para que recupere su velocidad. Desde la 0.31, esas vueltas **no se dibujan** en los emuladores que saben hacerlo, y **solo se hacen si ayudan**, que se comprueba mientras se juega.

## Por qué
Al medir las 50 consolas salieron dos fallos que venían de lejos:

- **Se dibujaba para nadie.** Muchos emuladores preguntan antes de cada imagen si se va a ver, para ahorrarse dibujarla. LibretroDroid no les contestaba, y ellos entendían que sí.
- **Las vueltas de más podían empeorar las cosas.** Solo sirven cuando lo que falta es tiempo para enseñar las imágenes. Si lo que no da abasto es la gráfica o el procesador, una vuelta sin enseñar cuesta lo mismo que una enseñada: el juego va igual de lento, y encima se ven muchas menos imágenes. En una escena de Nintendo 64 se veían 21 por segundo pudiendo verse 47.

## Cómo
En el [[Puente]]:
- Contesta a las dos preguntas que hacen los emuladores: si la imagen se va a ver, y si el sonido se está quedando vacío.
- Cuando un juego no va fluido, prueba un rato con hasta tres vueltas de más, otro con una y otro sin ninguna. Se queda con lo que mejor va. La velocidad pesa más que las imágenes, porque también se oye.
- Lo repite de vez en cuando, por si ha cambiado la escena, cada vez más espaciado: a los 6 segundos, a los 13, y hasta 50.
- La forma que la última vez iba mucho peor no se prueba siempre, sino una de cada cuatro. Esa prueba dura un segundo y se nota: el juego baja a la mitad mientras.
- Si el juego va bien, no prueba nada.

## Qué se descartó
- **Calcularlo en vez de probarlo.** La gráfica trabaja aparte, y desde el emulador no se ve cuánto tarda. Las gráficas que lo dicen no son todas.
- **Quitar las vueltas de más del todo.** Hay juegos a los que les va mejor con ellas, y vienen bien para recuperarse de un tirón suelto.
- **Que se elija en los ajustes.** Nadie sabría qué poner, y cambia de una escena a otra.
- **Dar más prioridad al juego, o atarlo a los núcleos rápidos.** Lo primero ya lo hace Android con los juegos. Lo segundo no se puede comprobar en la consola virtual, y mal puesto lo empeora.

Medido en [[Rendimiento]]. Relacionado: [[D41 Optimizar midiendo en la propia consola]].
