---
tipo: producto
tags: [producto, rendimiento]
resumen: "La Anbernic RG 405M: qué lleva por dentro y qué obliga a tener en cuenta"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Consola de referencia

Inmedroid se construye **para la Anbernic RG 405M**. Funciona en otras consolas con Android, pero si hay que elegir, se elige lo que va bien en esta.

## Qué lleva
| | |
|---|---|
| Procesador | Unisoc Tiger T618, de 12 nm y 8 núcleos: 2 Cortex-A75 rápidos y 6 Cortex-A55 de bajo consumo, hasta 2,0 GHz |
| Gráfica | ARM Mali-G52 MP2, a 850 MHz |
| Memoria | 4 GB LPDDR4X |
| Almacenamiento | 128 GB eMMC, y tarjeta microSD |
| Pantalla | IPS táctil de 4 pulgadas, 640×480 (4:3) |
| Sistema | Android 12 |
| Mandos | Cruceta, ABXY, L1/L2, R1/R2 y dos palancas de efecto Hall; giroscopio |
| Batería | 4.500 mAh |

Algunas fuentes dan 1,8 GHz para los Cortex-A55. Hay artículos que hablan de una pantalla OLED o de 5.000 mAh: no coinciden con la ficha del fabricante.

## Qué obliga a hacer
- **Solo hay dos núcleos rápidos.** El hilo que dibuja va en uno de ellos, y ahí no se hace nada que crezca con el número de juegos. Lo pesado se reparte entre los demás.
- **Cada núcleo es varias veces más lento que el del ordenador** donde se prueba. Un tirón pequeño en la consola virtual aquí es grande: por eso se persiguen también los que allí casi no se ven.
- **4 GB para todo.** Al abrir un juego, el launcher suelta las carátulas que tenía en memoria: hacen más falta en el emulador.
- **640×480.** Una carátula en la lista mide unos 100 puntos de los 600 que tiene guardados: se lee encogida y no entera.
- **La memoria interna es eMMC**, lenta al escribir muchas cosas pequeñas. Se escribe poco y nunca desde el hilo que dibuja.
- **Procesador de 64 bits** (`arm64-v8a`): los emuladores se descargan de esa clase.

## Qué esperar de cada emulador
Sin medir todavía en la consola. Lo que ya se ha probado en ella está en [[Límites y pendientes]]. Las más exigentes son PlayStation 2, GameCube y Wii, y Nintendo 3DS: la propia app avisa de que necesitan una consola potente.

## De dónde salen los datos
[Ficha de Anbernic](https://www.anbernic.com/products/rg405m), [Notebookcheck sobre la consola](https://www.notebookcheck.net/Anbernic-RG405M-launches-as-new-retro-gaming-handheld-for-less-than-US-200.704282.0.html) y [sobre el procesador](https://www.notebookcheck.net/UNISOC-Tiger-T618-Processor-Benchmarks-and-Specs.512251.0.html). Consultadas el 23-12-2026.

Relacionado: [[Principios de diseño]], [[Rendimiento]].
