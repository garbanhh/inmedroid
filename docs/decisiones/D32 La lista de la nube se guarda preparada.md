---
tipo: decision
tags: [decision, nube, rendimiento]
resumen: "Lo que sale de repartir los archivos del grupo se guarda ya con título y por orden"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D32 · La lista de la nube se guarda preparada

**Decisión:** después de repartir los archivos del grupo entre las consolas, el resultado se guarda en `preparada.tsv`. Al abrir la app se lee eso, y no los archivos.

## Por qué
Cada vez que se abría la app se leían 110.000 archivos, se decidía la consola de cada uno, se sacaba el título y se ordenaba. Casi siempre para llegar a lo mismo que la vez anterior.

Al añadir la limpieza de nombres ([[D30 Las marcas de los nombres se aprenden]]) se notó más: la nube pasó de salir en 0,54 segundos a hacerlo en 1,1.

## Qué se descartó
- **Solo acelerar la limpieza de nombres.** También se hizo, porque hace falta mientras se lee el grupo: en Android las expresiones regulares son lentas, y se cambiaron por comparaciones letra a letra. Pero seguía repitiéndose un trabajo que no cambia.
- **Una base de datos.** Por lo mismo que en [[D26 La biblioteca repartida de antemano]].

## Cómo se hizo
La primera línea del archivo dice de qué salió: el tamaño de la lista, la consola de cada tema, las marcas conocidas y cuándo se instaló la app. Si algo no coincide, se reparte de nuevo. Así no puede quedarse vieja, tampoco al actualizar la app.

## Consecuencias
- Unos 7 MB más en la memoria de la consola con 55.000 juegos.
- Quien cambie lo que se guarda de un juego de la nube tiene que cambiar `line` y `unline`, en `Cloud.kt`. Hay una prueba que comprueba que lo que se guarda vuelve igual.
