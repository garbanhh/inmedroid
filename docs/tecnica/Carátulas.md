---
tipo: tecnica
tags: [tecnica, caratulas]
resumen: "De dónde salen, en qué orden se bajan, cómo se guardan y qué pasa cuando fallan"
creada: 2026-12-23
actualizada: 2026-12-25
---
# Carátulas

Salen del [archivo de Libretro](https://github.com/libretro-thumbnails), que no pide cuenta. Las listas de nombres van dentro de la app y se renuevan una vez al mes. → [[D11 Las listas de carátulas van dentro]]

Una consola puede tener varios estantes (`SHELVES`): Neo Geo Pocket mira primero el de la de color, y PC Engine, además, el de SuperGrafx. Las de disco tienen el suyo, aparte de la versión de cartucho. Los juegos de Satellaview (`.bs`) miran antes el suyo que el de Super Nintendo. Uzebox no tiene ninguno, porque nadie las ha reunido: salen las cajas con su nombre.

## En qué orden
- **Lo que está en pantalla** tiene seis descargas propias. La pantalla avisa con `want` y `leave`.
- **El resto de la colección** usa tres hilos de la prioridad más baja, y solo con wifi. Mientras falte una de las que se ven, se paran.
- **Con datos móviles**, solo lo que se está viendo.
- **Jugando**, nada.
- **Los juegos de la nube** solo bajan la suya cuando salen en pantalla.

## Cómo se guardan
En la zona privada de la app, nunca en la carpeta de juegos. Se reducen a 600 píxeles de lado y se guardan en WEBP. Una colección de 7.000 juegos ocupa unos 450 MB. Siempre se dejan 300 MB libres.

El nombre del archivo es un resumen (SHA-1) de la consola y el nombre del juego, que en uno descargado es el que tenía en la nube ([[D35 El juego se llama como en la nube]]): así un juego renombrado busca la suya otra vez, y dos carpetas distintas comparten la misma.

## Cuando algo falla
- Un fallo suelto no para a las demás. Se reintenta a los 2, 4, 8… segundos.
- Con seis fallos seguidos se entiende que el servidor no responde, y se dice en Ajustes.
- Lo que no se encuentra se apunta en `sin.tsv` y no se vuelve a buscar en 30 días. La excepción es cuando la app aprende una marca nueva: con el nombre ya limpio merece la pena volver a mirar ([[D30 Las marcas de los nombres se aprenden]]).
- Si la red cambia, por ejemplo de datos a wifi, sigue sola.

## Cómo se dibujan
`Picture` enseña la carátula entera. Si su forma no es la del hueco, alrededor se ve ella misma borrosa. Se lee del disco ya encogida a la mitad o a la cuarta parte, según el tamaño de la casilla (`cutFor`): entera ocuparía hasta dieciséis veces más memoria. Las de las filas vecinas se preparan antes de llegar.

Al pasar deprisa de una consola a otra se ven el nombre y la foto, y las carátulas solo se montan al pararse. Al abrir un juego se sueltan todas, para dejarle la memoria.

## Cambiarla a mano
En la ficha del juego, **Carátula**: las que más se parecen, buscar por nombre o quitarla. Si se quita, no se vuelve a buscar.

Relacionado: [[Nombres de los juegos]], [[Rendimiento]].
