---
tipo: decision
tags: [decision, emuladores, rendimiento]
resumen: "La app guarda sola el momento en el que un juego va más lento, y «Optimizar» repite ese"
creada: 2026-12-27
actualizada: 2026-12-27
estado: vigente
---
# D70 · Optimizar en el momento más lento

**Decisión:** Mientras se juega, si un juego va lento, la app guarda ese instante. Al elegir «Optimizar», las pruebas se hacen en él y no en el punto en el que se esté. «Probar aquí» sigue dejando medir donde se está.

## Por qué
«Optimizar» repite una escena con distintos ajustes, así que acierta si la escena es de las que cuestan. Hasta la 0.30 era la que hubiera delante al abrir el menú, y casi siempre ya había pasado lo difícil: se medía un pasillo vacío, salía que el juego iba sobrado, y en la siguiente pelea volvía a ir lento.

## Las reglas
- **No es una partida de quien juega.** Va en la carpeta de lo que se puede borrar (`cache/lentos`), no sale en ningún menú, y al acabar se vuelve siempre a la partida propia, en el mismo sitio.
- **Uno por juego, el peor.** Solo se cambia por otro que vaya al menos un 5 % peor, y como mucho tres veces en una sentada, porque guardarlo para el juego un instante.
- **Entre todos ocupan 200 MB como mucho.** Se quedan los últimos.
- **Es de un juego con su emulador y su disco.** La partida de un emulador no le vale a otro.
- **Si ya no se puede abrir, se olvida** y se mide donde se esté.
- **Se avisa otra vez si hace falta.** Un juego optimizado que iba fluido puede llegar a un trozo más pesado: entonces lo dice y se puede repetir. Queda pendiente hasta que se haga, aunque se cierre el juego: el menú sigue poniendo «Va lento». Si ya se sabía que la consola no llegaba, no insiste.

## Qué se descartó
- **Guardar varios momentos y medir en todos.** Con uno, el peor, ya se sabe si llega, y cada escena más dobla lo que se tarda.
- **Optimizar solo, sin preguntar.** Muchos ajustes obligan a cerrar y abrir el juego. Es la misma razón que en [[D41 Optimizar midiendo en la propia consola]].
- **Usar la última partida guardada.** Se guarda en sitios tranquilos, que es justo lo que no interesa.

Cómo funciona: [[Optimizar un juego]].
