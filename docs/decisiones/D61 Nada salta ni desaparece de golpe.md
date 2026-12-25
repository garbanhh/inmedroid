---
tipo: decision
tags: [decision, diseño, rendimiento]
resumen: "En «Con detalle», lo que se mueve no frena entre pulsaciones y lo que cambia se funde con lo que viene"
creada: 2026-12-25
actualizada: 2026-12-25
estado: vigente
---
# D61 · Nada salta ni desaparece de golpe

**Decisión:** en el tema «Con detalle» todo se mueve con dos reglas, y están en un solo archivo, `Glide.kt`:
1. **Lo que va de un sitio a otro persigue su sitio con un muelle.** Si a medio camino cambia de sitio, sigue con la velocidad que lleva.
2. **Lo que cambia no desaparece de golpe.** Lo de antes se queda dibujado y se apaga mientras lo nuevo aparece encima.

## Por qué
El tema no iba lento, pero se veía tosco. A cámara lenta se vio lo que pasaba:

| Qué se veía | Por qué |
|---|---|
| Al cambiar de pestaña, la pantalla se quedaba en negro un instante | Lo de antes se quitaba, y lo nuevo empezaba desde nada |
| Al cambiar de marca, el panel se vaciaba y el relieve salía de golpe | El relieve se pedía otra vez aunque ya estuviera guardado |
| El texto de la fila elegida no se leía un momento | Cambiaba de color antes de que llegase la barra blanca |
| Con la cruceta apretada, todo iba a tirones | Cada pulsación empezaba el movimiento de cero: frenar y arrancar, veinte veces por segundo |
| El marco cruzaba la pantalla al pasar de un juego a las pestañas | Se deslizaba siempre, aunque fuera a otra pantalla |
| Las carátulas salían primero como cajas lisas con el título | La carátula estaba en la consola, y solo faltaba leerla |
| Entrar en una marca y cambiar de consola eran cortes secos | No tenían ningún movimiento |

## Cómo queda
- **El muelle** (`chasing`) hace nueve décimas partes del camino en 90 milisegundos y no rebota. La lista corre a la vez que la barra, en la misma imagen.
- **El fundido** (`Melt`) guarda el último dibujo de lo que se va, que no cuesta casi nada, y lo apaga en 80 milisegundos. Lo nuevo tarda 130 en verse entero.
- **Muy deprisa no se funde.** Si los cambios llegan a menos de 110 milisegundos uno de otro, cada uno sale entero: no daría tiempo a ver ninguno.
- **Los textos cambian de color justo por donde pasa la barra** (`toned`), aunque pille una letra por la mitad.
- **El marco se desliza solo dentro de la misma pantalla**, o entre las cosas de arriba. A otra pantalla no cruza: se apaga aquí y se cierra sobre lo nuevo allí.
- **Lo nuevo entra por el lado hacia el que se va:** de abajo si se baja, de la derecha si se pasa a la pestaña siguiente.
- **Lo de al lado ya está listo:** el relieve y las primeras carátulas de la consola anterior y de la siguiente se leen antes de llegar.
- **Quitar las animaciones** ([[D57 Que se lea bien]]) quita también todo esto.

## Qué se descartó
- **Que lo viejo y lo nuevo se vean a la vez más tiempo.** Los textos salían dobles.
- **Aprovechar las piezas de antes para montar lo nuevo.** Es más barato, pero lo guardado cambiaba con ellas y el fundido enseñaba lo nuevo dos veces. Solo se hace al pasar muy deprisa.
- **Un muelle más blando, y fundidos de 200 milisegundos.** Se movía un poco más suave, pero la última parte ya no se veía y seguía gastando: moverse entre carátulas costaba un 20 % más. → [[Rendimiento]]
- **Que rebote al llegar.** Distrae, y obliga a dibujar más rato.
- **Tocar el Clásico.** Es el que no se mueve, y se elige por eso. Sigue igual: [[Pruebas]].

## Consecuencias
- Una pantalla nueva de este tema no lleva su propia animación: usa `chasing` para lo que se mueve y `Melt` para lo que cambia.
- Dentro de `Melt` no se puede contar con que una pieza siga siendo la misma al cambiar de una cosa a otra.
- `GlideTest.kt` comprueba que con la cruceta apretada no se frena, que nunca falta todo a la vez y que un texto no llega a ser del color de su fondo.

Relacionado: [[D33 Un tema con más detalle]], [[D38 El marco se queda arriba]].
