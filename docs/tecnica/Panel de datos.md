---
tipo: tecnica
tags: [tecnica, emuladores, rendimiento]
resumen: "Qué enseña el panel de encima del juego, de dónde sale cada dato y cuándo cambia de color"
creada: 2026-12-24
actualizada: 2026-12-24
---
# Panel de datos

Un recuadro encima del juego con cómo va la consola. Por qué es así: [[D48 Un panel para todas las consolas]].

## Cómo se usa
- **Ponerlo y quitarlo jugando:** Select y R1. O el menú de la partida, en «Panel de datos».
- **Elegir qué sale:** pestaña «Panel» de los [[Ajustes de los emuladores]], jugando o desde el menú de cada consola. Al lado se ve cómo queda.

| Ajuste | Qué se elige |
|---|---|
| Atajo | Select y R1, Select y L1, o ninguno |
| Sitio | Una de las cuatro esquinas |
| Forma | En columna o en línea |
| Tamaño | Pequeño, mediano o grande. Si no cabe, se encoge solo |
| Fondo | Sin fondo, suave u oscuro |
| Colores | Según cómo vaya, blanco o el de la consola |

## Los datos
Los marcados con ● salen de fábrica.

| Dato | Qué es | De dónde sale | Amarillo · rojo |
|---|---|---|---|
| ● FPS | Imágenes nuevas que se ven cada segundo | [[Puente]] | Si no va fluido |
| ● Variación | La más baja y la más alta del último minuto | Los FPS de cada segundo | Si en ese minuto dejó de ir fluido |
| ● Gráfica | Lo que ha durado cada una de las últimas 120 imágenes. La raya fina es lo que tendría que durar | [[Puente]] (`view`) | Como los FPS |
| Tiempo por imagen | La media de las últimas 30, en milisegundos | [[Puente]] | Como los FPS |
| Velocidad del juego | 100 % es la de la consola original | [[Puente]] | 93 % · 80 % |
| ● CPU | Lo que gasta el juego de todo el procesador | `/proc/self/stat` | 75 % · 90 % |
| Núcleo | El hilo del juego que más trabaja | `/proc/self/task/*/stat` | 85 % · 97 % |
| Reloj de la CPU | El del núcleo más rápido en ese momento | `cpufreq/scaling_cur_freq` | — |
| ● GPU | Cuánto trabaja la parte gráfica | Depende del fabricante | 85 % · 97 % |
| ● Temperatura | La más alta de los sensores del procesador | `/sys/class/thermal` | 70 · 85 °C |
| Temp. de la batería | Sale de fábrica si no se puede leer la anterior | Android | 40 · 45 °C |
| ● RAM | Ocupada y total, de toda la consola | Android | 85 % · 93 % |
| Batería | Lo que queda | Android | 20 % · 10 % |
| Consumo | Vatios. Enchufada pone «Cargando» | Corriente y voltaje de la batería | — |
| Definición | El tamaño de la imagen que hace el juego | [[Puente]] | — |
| Hora | | Android | — |

- **«Fluido»** (`flow`) es que el juego vaya a su velocidad y que a la pantalla lleguen todas las imágenes que hace. Pocas imágenes no es malo por sí solo: muchos juegos van a 30, y en un logotipo casi no cambia nada.
- **Las temperaturas** también se ponen en rojo si Android avisa de que está bajando la velocidad por el calor.
- **La CPU es solo la del juego.** Desde Android 8 una app no puede ver lo que gastan las demás.
- **El procesador llega a su tope con un 100 % en «Núcleo»,** aunque la CPU marque poco: un emulador reparte mal el trabajo entre núcleos.

## Lo que no se puede leer
Android no da a las apps ni la temperatura del procesador ni el uso de la parte gráfica. Muchos fabricantes dejan abiertos los archivos donde el sistema los apunta, y otros no. `Gauges.gone()` prueba a leerlos una vez y quita de los ajustes los que no salen. Para verlo:

    adb logcat -d -s Cartucho      # «panel: temperaturas en 2 sitios, gráfica en …, sin …»

Los sensores vienen en milésimas, en décimas o en grados según la consola, y la corriente en microamperios o en miliamperios: `degrees` y `watts` lo distinguen por el tamaño del número.

## Cómo está hecho
- **`Gauges.kt`** lee. Una vez por segundo, fuera del hilo que dibuja, y solo lo que se ha pedido. Con el menú abierto, al optimizar o con el panel quitado no lee nada.
- **`PanelUi.kt`** dibuja el panel y su muestra, que es el mismo panel con datos inventados (`Reading.SAMPLE`).
- **`Choices.panel()`** pasa lo elegido hasta la 0.22 en «Datos en pantalla», una sola vez.
- Lo primero que se lee al volver al juego no cuenta para la variación: ahí está el tirón de cerrar el menú.

Cuánto gasta: [[Rendimiento]].
