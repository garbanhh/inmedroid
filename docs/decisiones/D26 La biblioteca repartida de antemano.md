---
tipo: decision
tags: [decision, rendimiento]
resumen: "Las listas por consola y la búsqueda se preparan fuera del hilo que dibuja, una sola vez"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D26 · La biblioteca, repartida de antemano

**Decisión:** cuando cambia la lista de juegos se prepara un reparto completo (`Index`) en segundo plano. Las pantallas solo lo consultan.

## Por qué
Cada pulsación recorría miles de juegos en el mismo hilo que dibuja: para saber el puesto del juego marcado, para contar los de una consola o para montar las filas por las que se mueve la marca. Con 100 juegos no se nota. Con 41.000, en la [[Consola de referencia]], sí.

## Qué se descartó
- **Una base de datos (SQLite):** añade consultas al disco y otra copia que mantener al día. La lista entera ocupa poco y ya está en memoria.
- **Enseñar los juegos por páginas:** rompe el saltar de letra y «120 de 7.000».
- **Esperar a optimizar más adelante:** el tamaño no es una suposición, es el objetivo.

## Cómo se hizo
Como la lista está siempre ordenada, el puesto de un juego se busca por mitades: 16 comparaciones en vez de 41.000. Las filas (`Rows`) se calculan al pedirlas. Está en [[Biblioteca de juegos]].

## Consecuencias
- Quien toque una lista de juegos tiene que mantenerla en el orden de `Library.ORDER`; si no, las búsquedas por mitades fallan.
- `IndexTest.kt` compara cada atajo con la forma lenta de hacerlo.
