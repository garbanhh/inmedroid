---
tipo: decision
tags: [decision, partidas]
resumen: "Al recuperar una copia se prepara todo aparte y se pone de golpe: o cambia todo o no cambia nada"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D55 · Recuperar es todo o nada

**Decisión:** recuperar una copia de seguridad no puede quedarse por la mitad. O queda todo como en la copia, o todo como estaba.

## Por qué
La copia se leía dos veces: una para ver si estaba bien y otra para ir cambiando los archivos uno a uno. Si en la segunda la tarjeta dejaba de responder o se apagaba la consola, quedaban unas partidas de la copia y otras de antes, sin decir cuáles.

## Cómo se hace
1. **Preparar.** Todo lo que hay que cambiar se saca de la copia a una carpeta aparte de la app, `recuperando`, y se comprueba. Es lo que tarda y lo que puede fallar. Mientras tanto no se ha tocado nada.
2. **Poner.** Cada archivo cambia de sitio, y el que había se aparta. Son solo cambios de nombre: no hace falta espacio y se hace en un momento.
3. **Apuntar** los favoritos, las listas y los ajustes, y tirar la carpeta.

| Si se corta… | Qué pasa |
|---|---|
| Preparando | No ha cambiado nada. Lo preparado se tira al abrir la app |
| Poniendo o apuntando | Al abrir la app, antes de que se pueda jugar, acaba lo que faltaba y lo dice |
| Porque algo no se puede poner | Vuelve lo que se había apartado, y se dice que no ha cambiado nada |

## Qué se descartó
- **Guardar otra copia antes de cada recuperación.** Ya se hace cuando se va a pisar algo más nuevo. Hacerlo siempre dobla la espera, y si se corta hay que saber que existe y buscarla.
- **Seguir donde se quedó sin preparar nada aparte.** Haría falta la tarjeta otra vez, y puede ser justo lo que ha fallado.

Está en `Restore.kt`. Lo que lleva la copia: [[D49 La copia de seguridad en la tarjeta]].
