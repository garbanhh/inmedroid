---
tipo: decision
tags: [decision, diseño]
resumen: "En «Con detalle», cada marca sale con su logotipo de verdad en vez de con un dibujo inventado"
creada: 2026-12-23
actualizada: 2026-12-25
estado: vigente
---
# D37 · Las marcas con su logotipo

**Decisión:** en el tema «Con detalle», Nintendo, Sega y Sony salen con su logotipo. Cambia lo que se había decidido en [[D33 Un tema con más detalle]].

## Por qué
Se pidió al ver el tema en la consola: los dibujos propios (una cruz, un círculo) no decían de qué marca eran si no se leía el nombre.

## Dónde sale
- **En la lista de marcas**, en blanco sobre el color de la marca, como un rótulo.
- **Encima de la lista de sus consolas**, al entrar en la marca.
- **En el panel de la derecha**, en vez del nombre en letras.

**Arcade no es una marca**: lleva la foto de la máquina y su nombre. Es lo que sale también con cualquier marca que no tenga logotipo puesto, como Bandai u «Otras», así que añadir una nueva no obliga a buscarlo.

Desde la [[v0.22 Diez consolas más]] también lo llevan Atari, NEC y SNK, y desde la [[v0.26 Cinco consolas de disco]], 3DO. Del suyo solo se usan las letras: las figuras de colores de encima no se leían a ese tamaño.

## De dónde salen
De Wikimedia Commons, como las fotos de las consolas ([[D06 Fotos libres de las consolas]]). Allí constan como de **dominio público**: son solo letras y formas sencillas, y no llegan a tener derechos de autor.

Siguen siendo **marcas registradas**, que es otra cosa: se usan para decir de quién es cada consola, sin dar a entender que la app sea suya. Se dice en los créditos. → [[Licencias]]

## Cómo se hizo
- Son dibujos vectoriales de una sola tinta (`marca_….xml`, unos 3 KB cada uno), así que se ven nítidos en cualquier pantalla y sirven en claro y en oscuro.
- El color, el dibujo y la proporción de cada uno están en `SIGNS`, en `Plastic.kt`.
- Del de Sega se quitó el borde blanco, que sobre azul no hace falta, y el signo de marca registrada, que a ese tamaño era una mancha.

## Qué se descartó
- **Ponerlos también en el Clásico.** No se pidió, y su lista es solo texto.
- **Logotipo y nombre a la vez.** El logotipo ya es el nombre: salía «Nintendo Nintendo».
- **Los logotipos en su color sobre el fondo oscuro.** El negro de Sony no se ve, y el rojo y el azul se leen peor que en blanco.
- **Logotipos de cada consola.** Muchos no son solo letras, y sus derechos no están tan claros.
