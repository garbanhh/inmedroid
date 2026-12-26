---
tipo: decision
tags: [decision, diseño]
resumen: "Las marcas de una sola consola que casi nadie recuerda van juntas en «Otras», al final de la lista"
creada: 2026-12-25
actualizada: 2026-12-26
estado: vigente
---
# D62 · Las que solo tienen una, juntas en «Otras»

**Decisión:** Channel F, Odyssey 2, Intellivision, ColecoVision, Vectrex, Supervision y Uzebox van juntas en la marca «Otras», la última de la lista. Atari Jaguar va con Atari, y Game & Watch y Pokémon Mini, con Nintendo.

## Por qué
Son siete consolas de siete fabricantes: Fairchild, Magnavox, Mattel, Coleco, GCE, Watara y unos aficionados. Con la regla de antes, cada marca con la suya ([[D46 Qué va en la misma consola]]), la lista pasaría de 9 a 16. En 640×480 se ven seis a la vez, y las que más se usan quedarían entre nombres que casi nadie asocia con su consola.

En la [[D46 Qué va en la misma consola]] se había descartado una marca «Otras» porque no dice qué hay dentro. Era para dos consolas, y entonces compensaba. Con siete ya no, y lo que hay dentro se ve: al ponerse encima, a la derecha salen las fotos de las siete con su nombre.

Dentro van de la más antigua a la más nueva, como en las demás marcas.

## Qué se descartó
- **Una marca por fabricante.** Siete filas más, cada una con una sola consola.
- **Repartirlas por épocas** («Años 80»). Las demás van por marca, y habría dos formas de buscar.
- **Que se llame «Otras marcas».** Fue el primer nombre. Con la letra grande salía cortado en los dos temas, y bajo el título «Marcas» sobra la segunda palabra.
- **Mover ahí 3DO y Bandai**, que también tienen una sola. Ya estaban en su sitio, y cambiarlas obligaría a buscarlas de nuevo a quien ya usa la app.

## Cómo se hizo
Es una marca más en `BRANDS` (`Model.kt`). No tiene logotipo: sale la foto de su primera consola con el nombre, como en Bandai y Arcade. Su relieve en «Con detalle» lleva los símbolos de los mandos, porque no es de nadie en particular.

## Consecuencias
- Una consola nueva de una marca sin más consolas va aquí.
- Los ordenadores no: son muchos juegos, y se manejan de otra manera. Tienen la suya. → [[D63 Los ordenadores en su propia marca]]
- Si a una de estas marcas se le añade otra consola, se puede sacar y darle la suya.

Relacionado: [[D21 Menú por marcas]], [[D37 Las marcas con su logotipo]], [[Consolas y marcas]].
