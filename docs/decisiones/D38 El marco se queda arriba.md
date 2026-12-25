---
tipo: decision
tags: [decision, diseño]
resumen: "En «Con detalle», al cambiar de pestaña el marco se queda en ella y se baja con la cruceta"
creada: 2026-12-23
actualizada: 2026-12-25
estado: vigente
---
# D38 · El marco se queda arriba

**Decisión:** en el tema «Con detalle», al cambiar de pestaña con L1 y R1 el marco blanco se queda **en la pestaña**. A la lista se baja con la cruceta o con A.

## Por qué
Antes, al entrar en una pestaña se marcaba lo primero de su lista. Como en este tema el marco se desliza, pasar de una a otra era verlo bajar y subir sin haberlo pedido.

## Cómo queda
- Vale solo cuando el marco está en las pestañas, la lupa o el panel rápido. Se escribió primero para «la primera fila», y en la estantería, donde esa fila ya son juegos, abajo dejó de funcionar. Se vio al grabarlo, antes de publicar.
- **L1 y R1** llevan siempre el marco a la pestaña nueva, esté donde esté.
- **Abajo o A** entran en la lista, por lo primero que se ve. Los botones que hay encima de ella (el orden de las apps, los filtros de favoritos) quedan un paso más arriba.
- **Si el marco está arriba, arriba se queda** también al volver a Inicio con B o Select, y al cerrar el panel rápido o la búsqueda si se abrieron desde su icono.
- **Al abrir la app** o volver de un juego sigue marcado el último juego: Inicio es para jugar. → [[Principios de diseño]]
- Con el marco arriba, abajo solo se anuncian los botones que hacen algo.

## Y el marco no se sale de la lista
En Apps, con la cruceta apretada, el marco llegaba a quedar encima de la hora. Buscaba el sitio de la app elegida antes de que la lista se moviera. Ahora:
- Si lo elegido está medio escondido, el marco se para en el borde y es la lista la que se mueve (`push`, en `Model.kt`).
- Si aún no está en la pantalla, el marco espera donde está. Antes parpadeaba.
- La lista **solo se mueve cuando hace falta** (`follow`, en `DetailScreens.kt`). Antes dejaba siempre lo elegido en la segunda fila, y al subir el marco daba un bote en cada paso.
- Si se sale de la lista mientras se desliza, termina de llegar. Antes se quedaba a medias.

Vale para Apps, Favoritos y las carátulas de Consolas.

Desde la 0.27, el marco tampoco cruza de una pantalla a otra: se apaga donde estaba y sale en la nueva. → [[D61 Nada salta ni desaparece de golpe]]

## Qué se descartó
- **Hacerlo también en el Clásico.** Ahí la marca no se desliza, y entrar directamente en la lista ahorra una pulsación. Es la única diferencia entre los dos temas en lo que hacen los botones.
- **Quitar el deslizamiento.** No molesta al moverse por una lista, y ayuda a no perder de vista el marco.
- **Bajar a lo que se dejó marcado.** Obligaba a la lista a dar un salto justo al pulsar.
