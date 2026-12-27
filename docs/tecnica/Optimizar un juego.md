---
tipo: tecnica
tags: [tecnica, emuladores, rendimiento]
resumen: "Cómo se miden los ajustes de un juego, en qué orden se prueban y qué pasa si se cierra"
creada: 2026-12-23
actualizada: 2026-12-27
---
# Optimizar un juego

Botón «Optimizar» del menú de la partida. Por qué es así: [[D41 Optimizar midiendo en la propia consola]] y [[D70 Optimizar en el momento más lento]].

## Lo que se ve
1. **La pregunta.** Si hay guardado un momento lento de ese juego, dice de cuándo es, y se elige entre «Empezar», que repite ese, y «Probar aquí», que usa el punto en el que se está. Si no lo hay, da un consejo: hacerlo en mitad de la partida, donde más le cueste.
2. **Las pruebas:** qué se está probando y una barra. Con B se deja, y no cambia nada.
3. **El resultado:** cómo iba, cómo va y qué ha cambiado. «Seguir jugando» o «Dejarlo como estaba».

El menú dice «Hecho» mientras el juego lleve los ajustes que dejó la optimización, y «Va lento» si se ha visto que no llega. Las consolas que van sobradas (NES, Game Boy, Super Nintendo, Mega Drive…) no tienen el botón.

## Cómo se mide
Cada prueba empieza en el mismo punto, para comparar siempre la misma escena: el momento más lento que se haya visto o, si no hay, donde está la partida.

| Prueba | Qué hace | Para qué |
|---|---|---|
| **Carrera** | 60 imágenes para coger ritmo y 240 lo más deprisa que pueda, como mucho en 4 segundos | Saber cuánto sobra o cuánto falta |
| **A velocidad normal** | 4 segundos como se juega. Si no llega, otros 4, que son los que cuentan: el [[Puente]] tarda un poco en saber cómo se ve mejor | Confirmar que de verdad se ve fluido |

- La carrera la hace el [[Puente]], sin esperar a la pantalla ni dejar que se acumulen más de dos imágenes sin dibujar. Si no, se mediría lo rápido que se piden y no lo rápido que se dibujan.
- **El sonido hace de segundo reloj.** Hay emuladores que avanzan dos imágenes en cada vuelta al saltar una: contando vueltas parecería que van a la mitad. Los segundos de sonido que han salido dicen cuánto ha avanzado el juego.
- **La primera pasada puede dar tirones** porque el emulador prepara los efectos de la escena. Si es por eso, se repite.
- **Con la consola muy caliente** se espera hasta 20 segundos: Android la frena y saldría mal. Con el ahorro de batería puesto no se empieza, y se dice.

### Cuándo se da por bueno
En la carrera tiene que ir un 15 % más rápido de lo necesario, y en su peor medio segundo no bajar de su velocidad. Para dibujar más puntos de los que tiene la pantalla se pide un 40 %. Después, a velocidad normal, un 97 %.

Si algo pasó la carrera y luego no va fluido, en esa consola hace falta más margen: el listón sube solo y se sigue buscando.

Si sobra el doble y el juego va a su velocidad, pero se escapa alguna imagen, no es por la consola. No se le quita nada, y se dice que el tirón es del juego.

## Qué se prueba, y en qué orden (`Search`)
1. **Como está.** Si no va sobrado, también a velocidad normal, para poder decir el «antes».
2. **Como viene de fábrica.** Si se había subido algo a mano (texturas, suavizado) y el juego va bien con ello, se conserva.
3. **Si va bien:** sube la definición escalón a escalón, hasta el doble de los puntos que ocupa en la pantalla.
4. **Si va lento:** reparte el trabajo entre núcleos, que no quita nada. Si no basta, quita cosas de lo que menos se nota a lo que más, partiendo por la mitad. Después devuelve una a una las que no hacían falta.
5. **Lo elegido, a velocidad normal.**

Como mucho son 14 carreras y 5 pruebas a velocidad normal. Con consolas simuladas salen unas 7 por juego. En la consola virtual tarda unos 5 segundos si no hay que reabrir y alrededor de un minuto en Nintendo 64, que se reabre en cada prueba. En una consola real tardará más: se avisa de «un par de minutos».

### La receta de cada emulador (`recipeOf`)
| Emulador | Qué puede mover |
|---|---|
| PSP | Definición, detalle a lo lejos, efectos, copias de la gráfica, saltar imágenes |
| Dreamcast, NAOMI y Atomiswave | Definición, texturas, procesador de sonido, orden de transparencias, potencia, saltar imágenes |
| Nintendo 64 | Definición, dibujar aparte, filtro, copias de color y de profundidad |
| GameCube y Wii | Definición, potencia, saltar imágenes |
| PlayStation 2 | Definición, núcleo aparte, copias, mezclas, potencia, saltos |
| 3DS | Definición, precisión de efectos, potencia |
| PlayStation | Definición, sonido aparte, eco, saltar imágenes |
| Arcade | Calidad del sonido, saltar una de cada dos imágenes o dos de cada tres y, en FinalBurn Neo, potencia |
| Saturn | Definición, la de los suelos que giran, y si los calcula la gráfica. De fábrica ya va con lo más ligero y salta imágenes |
| 3DO | Definición, potencia al dibujar, sonido aparte y colores sencillos |
| Atari Jaguar | Un dibujo más rápido, que en algún juego estropea la imagen. En Tempest 2000 baja el trabajo casi a la mitad |
| DS | Memoria rápida: entre un 6 y un 20 % menos de trabajo. En alguna consola puede dejar la pantalla en negro, así que se mira la imagen |
| Game Boy Advance | Saltar imágenes |
| 32X | Fidelidad del dibujo |

**Amiga, X68000 y Uzebox no tienen botón.** Se midió ajuste por ajuste, y en Amiga ninguno ahorra nada. X68000 va sobrado, y el emulador de Uzebox no tiene ajustes.

No están los ajustes que no cambian la velocidad, ni los que el juego solo mira al encenderse. `TunerTest` comprueba que cada clave y cada valor existen en [[Ajustes de los emuladores]].

**Para añadir uno:** una línea `step(cuánto se nota, "clave" to "valor")`. `risky = true` si en algún juego estropea la imagen. `trial` si el emulador solo lo aplica cuando ve que va lento: en la carrera se fuerza.

### Si un ajuste estropea la imagen
Se compara la imagen de la misma escena con la buena, resumida en 16×12 cuadros. Con los ajustes delicados se mira toda; con los demás, solo que no se haya quedado vacía, porque quitar potencia mueve un poco la escena y eso no es verse mal. Es una red gruesa: ve una pantalla negra o media imagen cambiada, no una sombra que falta.

Si alguien ha elegido a mano un ajuste delicado, es para arreglar algo que se veía mal: se respeta.

## Si hay que cerrar el juego
Algunos ajustes solo se miran al abrir. Lo que se lleva hecho se apunta en `files/pruebas.txt` (`Notebook`), y lo que toca se decide con las pruebas apuntadas, sin guardar nada más. Así se puede cerrar y abrir entre medias.

| Marca en `partida.txt` | Qué significa | Qué hace el launcher |
|---|---|---|
| `probar` | Toca reabrir para la prueba siguiente | Abre el juego otra vez |
| `probando`, y el proceso ya no está | El juego se ha cerrado con lo que se probaba | Lo apunta como que no vale y sigue con lo demás |

- Mientras se reabre, el launcher enseña la misma pantalla de espera.
- **Tres cierres** y se acaba: se queda como estaba, y el menú no dice «Hecho».
- **40 segundos sin avanzar** es que se ha colgado: el juego se cierra solo y cuenta como un cierre.

## El aviso de que va lento (`Watch`)
Cada segundo se mira cuánto ha avanzado el juego y cuántas imágenes han faltado en la pantalla. Avisa si en la mitad del último medio minuto no ha llegado al 93 %, o se ha perdido una de cada cinco. Con eso no salta por una carga ni por un tirón suelto. Sale una vez por partida. Si el juego ya está optimizado, solo sale cuando iba fluido y ha llegado a un trozo más pesado.

### El momento más lento (`Peak`)
Al avisar, y solo si en ese segundo sigue yendo lento, guarda la partida de ese instante en `cache/lentos` con lo fluida que iba: `<juego>-<disco>-<tanto por ciento>.lento`. Después de optimizar, el número pasa a ser el que va ahora y el nombre acaba en `-hecho`. Así se sabe si aparece un trozo peor, y si ese trozo sigue pendiente (`Peak.due`). Las reglas, en [[D70 Optimizar en el momento más lento]].

El cuaderno de las pruebas apunta en qué escena se están haciendo (`escena`), para seguir en la misma al reabrir el juego.

## Lo que no puede saber
- **Mide una escena.** Es la más lenta que se ha visto, pero puede haber otra peor más adelante. Por eso el margen del 15 % y el segundo aviso.
- **Si un ajuste estropea algo pequeño** en un juego, no lo ve. Para eso está «Dejarlo como estaba».
- **No toca la consola:** ni la velocidad del procesador ni el ventilador. Android no deja hacerlo a una app.

Relacionado: [[Partida]], [[Rendimiento]], [[Pruebas]], [[Límites y pendientes]].
