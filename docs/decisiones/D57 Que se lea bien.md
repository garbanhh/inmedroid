---
tipo: decision
tags: [decision, diseño]
resumen: "Letra grande, mucho contraste y sin animaciones: tres ajustes sueltos, en los dos temas y también jugando"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D57 · Que se lea bien

**Decisión:** en Ajustes → Aspecto hay tres cosas para quien no ve bien la pantalla o se marea: «Tamaño de la letra», «Mucho contraste» (dentro de «Apariencia») y «Animaciones». Valen en los dos temas y en el menú de dentro del juego.

## La letra grande
**Crece más la pequeña que la grande.** Los títulos ya se leen; lo que cuesta es lo de debajo. Una letra de 13 sube a 16, y una de 24 se queda igual. Así cabe todo en 640×480 sin desplazarse, que es una regla de la app: [[Principios de diseño]].

Donde no hay sitio para más, la letra se queda como estaba: las pestañas, los nombres de la barra de abajo cuando son cuatro y los botones de una ficha estrecha. Es mejor una palabra entera que una cortada.

## Mucho contraste
Fondo negro, letra blanca, bordes en cada recuadro y **el elegido en amarillo**. Los paneles de color se oscurecen, porque sobre el amarillo de Arcade el blanco no se lee.

## Sin animaciones
Todo aparece ya en su sitio. Se apaga en un solo punto, el que da la hora a todas las animaciones, y no en cada una: así no se olvida ninguna, ni las que vengan. «Al azar» abre el juego sin el sorteo.

## Qué se descartó
- **Subir todas las letras lo mismo.** No cabía: había que quitar cosas o desplazar la pantalla.
- **Usar solo el tamaño de letra de Android.** Cambia todas las apps, y el tema «Con detalle» no le hace caso. El Clásico sí, y las dos cosas se suman.
- **Un tema aparte para ver mejor.** Habría que mantener tres.

Está en `Sight.kt`. Los colores, en `Look`, dentro de `Ui.kt`.
