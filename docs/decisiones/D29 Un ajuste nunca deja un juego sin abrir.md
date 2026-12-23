---
tipo: decision
tags: [decision, emuladores]
resumen: "Si un ajuste cierra el juego, la app vuelve sola a los de antes; si hace falta reabrirlo, lo hace sin perder la partida"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D29 · Un ajuste nunca deja un juego sin abrir

**Decisión:** probar un ajuste no puede tener consecuencias. Si hace falta reabrir el juego, se reabre solo y sigue donde estaba. Si el juego se cierra, se vuelve a los ajustes de antes.

## Por qué
Con cerca de 300 ajustes, alguno no irá bien en algún juego. Muchos solo se miran al abrir: antes, un cambio malo se quedaba guardado y el juego no volvía a abrir, y desde fuera no se sabía por qué.

## Qué se descartó
- **Avisar de «reinicia el juego para aplicar los cambios».** Es trabajo para quien juega, y se perdería la partida.
- **Preguntar «¿se ve bien?» y volver atrás a los 15 segundos,** como hacen los ordenadores con la pantalla. Interrumpe siempre, para un fallo que es raro.
- **Volver a todo lo de fábrica al fallar.** Se perdería lo que sí funcionaba.
- **Reabrir también para el idioma o la región.** No sirve: el juego los lee al arrancar y, al continuar la partida, sigue con los de antes. Se dice que se notarán al empezar de nuevo.

## Cómo se hizo
- Al cerrar el menú con un cambio de los que necesitan reabrir, se guarda la partida, se apunta `repetir` en `files/partida.txt`, el proceso del juego termina y el launcher lo abre otra vez.
- Si el emulador no puede guardar la partida en ese momento, no se reabre: se avisa de que se notará la próxima vez.
- Antes del primer cambio se copia el archivo de ajustes a `.antes`. Se borra cuando el juego lleva unos tres segundos dibujando. Si se cierra antes de eso, el launcher pone la copia y lo dice.
- Con un cambio de los de arranque pendiente, «Empezar de nuevo» abre el juego desde cero en vez de solo reiniciarlo.

## Consecuencias
- Un fallo que tarde más de tres segundos en salir no se deshace solo. Para eso está «Volver a lo de fábrica», también desde el launcher y sin abrir el juego.
- Si la partida automática no se puede cargar con los ajustes nuevos, se guarda en un hueco libre. No se pierde.

Relacionado: [[Ajustes de los emuladores]], [[Partida]], [[D09 Cada partida en su propio proceso]].
