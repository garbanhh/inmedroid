---
tipo: decision
tags: [decision, emuladores, rendimiento]
resumen: "Los mejores ajustes de un juego se buscan midiéndolo en la consola donde se juega, y no con una lista"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D41 · Optimizar midiendo en la propia consola

**Decisión:** en el menú de la partida hay un botón, «Optimizar». Repite la escena en la que se está con distintos ajustes, mide cada uno y deja los que mejor se ven sin que el juego vaya lento. Se guardan **solo en ese juego** y solo valen para esa consola.

Cómo funciona por dentro: [[Optimizar un juego]].

## Por qué
Se pidió que la app adapte el emulador a cada juego según lo que dé la consola. El mismo juego de PSP puede ir sobrado en una Retroid y justo en la [[Consola de referencia]], y dentro de la misma consola cada juego pide una cosa. Eso no se sabe sin probarlo.

Encaja con [[D40 Cada juego con sus ajustes]]: lo que se encuentra para un juego no toca los demás.

## Las reglas que se fijaron
- **Lo pide el jugador.** Si un juego va lento, se avisa una vez y el menú se abre ya en «Optimizar». No se toca nada sin que lo diga.
- **Nunca queda peor que antes.** Lo que había al empezar también se mide. Si nada lo mejora de forma que se note, se queda.
- **Se quita primero lo que menos se nota.** Cada recorte tiene una nota, de 1 a 5.
- **Si sobra fuerza, se usa en la imagen,** hasta donde la pantalla lo puede enseñar.
- **La partida no corre peligro.** Se guarda antes de empezar, y al acabar o cancelar se sigue en el mismo sitio.
- **Se dice la verdad.** Si la consola no llega, lo pone: «Va mejor, pero no del todo» o «No puede ir mejor». Los números son siempre a velocidad normal, como se juega.
- **Lo que alguien eligió para arreglar un juego que se veía mal no se toca.**

## Qué se descartó
- **Una lista de ajustes por juego.** Habría que probar miles de juegos en cada consola, y no hay de dónde sacarla. Las de internet dicen cosas distintas para el mismo juego.
- **Elegir por el modelo o el procesador.** Dice cuánta fuerza hay, pero no cuánta pide cada juego.
- **Cambiar ajustes solo, mientras se juega.** Muchos obligan a cerrar y abrir el juego, y ver cambiar la imagen en mitad de una partida molesta más que un tirón.
- **Hacerlo al abrir cada juego por primera vez.** Se mediría el logotipo o el menú, que no pesan nada. Hay que hacerlo en mitad de la partida, y eso lo sabe quien juega.
- **Medir solo si llega a su velocidad.** No dice cuánto sobra, y otra parte del juego puede pesar más. Por eso se corre todo lo que se puede y se exige un 15 % de más.
- **Probar todas las combinaciones.** En PSP serían cientos. Partiendo por la mitad hacen falta unas siete.
- **Tocar los ajustes que mejor le van a cada consola en general.** Los de fábrica siguen siendo los mismos para todos.
- **Compartir los resultados entre consolas.** Haría falta un servidor y mandar datos fuera. Va contra [[Privacidad y seguridad]].

## Dónde está
`Tuner.kt` decide y `Tuning.kt` prueba. El orden de las pantallas y el cierre y apertura del juego están en `PlayActivity.kt` (apartado «Optimizar») y en `App.back2front`.
