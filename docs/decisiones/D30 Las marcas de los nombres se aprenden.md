---
tipo: decision
tags: [decision, nube, caratulas]
resumen: "El nombre de una página web pegado a miles de archivos no sale en los títulos, y la app lo descubre sola"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D30 · Las marcas de los nombres se aprenden

**Decisión:** si el nombre de una página web aparece al final de veinte archivos o más, es una marca: se quita de los títulos y al buscar la carátula. El archivo no se toca.

## Por qué
En una colección real de 110.000 archivos, casi todos acaban igual: `Juego (USA) - Pagina.es.zip`. En la pantalla estorba, y en una lista estrecha tapa el nombre. Además, con esa coletilla muchas carátulas no se encontraban.

## Qué se descartó
- **Escribir en el código la página que hay que quitar.** Solo serviría para una colección, y pondría en un proyecto público el nombre de un sitio ajeno.
- **Quitar todo lo que va detrás del último guion.** Se llevaría subtítulos: «Zelda - Link's Awakening».
- **Cambiar el nombre de los archivos.** En la nube la app solo lee, y en la carpeta de juegos también. → [[D12 La carpeta de juegos solo se lee]]
- **Preguntar.** Es algo que la app puede ver sola.

## Cómo se hizo
- `Marks.learn` cuenta las palabras que van justo antes de `.es`, `.com`, `.net`, `.org`, `.info` o `.eu` al final del nombre. Tiene que llevar el punto: en «Juego_es», «es» es el idioma.
- Una vez aprendida, `Marks.strip` la quita en todas sus formas: `_Pagina_es`, ` - Pagina`, con otra extensión detrás (`.es.nes`) o repetida.
- Lo aprendido se guarda, y al aprender algo nuevo se rehacen los títulos guardados y se vuelven a buscar las carátulas que no habían salido.
- `tidy` recompone los nombres a los que se les cambiaron los paréntesis por guiones bajos: `Juego_USA_Rev_1` es «Juego (USA) (Rev 1)». Ver [[Nombres de los juegos]].

## Consecuencias
- Con menos de veinte archivos marcados, la marca se queda. Es a propósito: podría ser parte de un título.
- `TitlesTest.kt` guarda los casos difíciles. El más traicionero: en «Super Juego World», «World» es del título y no una región.
