---
tipo: tecnica
tags: [tecnica, emuladores]
resumen: "La pieza propia en C que arregla lo que LibretroDroid no hace con los emuladores grandes"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Puente

`cpp/puente.c` se coloca entre LibretroDroid y el núcleo y cambia unas pocas funciones **mientras la app está en marcha**, en la tabla de enlaces de cada biblioteca (GOT). Así no hay que mantener una versión propia de LibretroDroid. → [[D08 Un puente propio]]

## Qué arregla
| Problema | Qué hace el puente |
|---|---|
| Los juegos de disco pesan gigas y Android no da su ruta, solo el archivo ya abierto | Da al núcleo la ruta de un **archivo hueco** del mismo tamaño y, cuando lo abre, lo cambia por el de verdad, en solo lectura |
| Pantalla negra en Dreamcast y otros | Quita los ajustes gráficos que el núcleo deja puestos y pinta con sus propios búferes |
| LibretroDroid destruye la pantalla del núcleo al cambiar de tamaño | Le da una pantalla fija que solo crece |
| Dolphin no asigna botones si no sabe qué mandos hay | Se lo dice |
| Dolphin no deja cambiar de disco: lo ofrece de una forma más moderna que LibretroDroid no conoce | La traduce a la antigua, que empieza igual |
| Sonido a tirones y juegos a cámara lenta si la pantalla no llega a tiempo | Hace algún paso de más sin pintarlo, y sigue los cambios de 60 a 50 imágenes por segundo |

## Lo que hay que saber antes de tocarlo
- `Puente.ready()` se llama **antes** de cargar el núcleo; `Puente.attach()`, **después**.
- Cada vez que el núcleo abre el juego se pide un archivo nuevo, para que cada lector lleve su propia posición.
- Si LibretroDroid cambia de versión, hay que comprobar que siguen existiendo las funciones que se sustituyen: `prepare()` tiene que devolver 3.
- `Puente` aparece en `proguard-rules.pro`: el código en C lo llama por su nombre y, sin eso, R8 lo quitaría.

Cómo se descubrió cada cosa: [[v0.6 Todos los emuladores dentro]] y [[Problemas y soluciones]].

## Devolver memoria
`Puente.trim` no tiene que ver con los emuladores: le dice a Android que recupere la memoria que la app ha soltado. Está aquí porque solo se puede pedir desde C. La usa la nube. → [[D31 Telegram se lee por tandas]]
