---
tipo: decision
tags: [decision, nube]
resumen: "Al quitar un juego solo se borra lo que creó la app, y la pregunta dice qué juego es, cuánto ocupa y si se podrá volver a bajar"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D43 · Quitar un juego y nada más

**Decisión:** «Quitar de la consola» borra, uno a uno, los archivos que la app creó al descargar ese juego. La pregunta dice cuál es, cuánto ocupa y si sigue en Telegram, y solo vale para él.

## Por qué
- Se borraba la carpeta entera. Quien hubiera guardado ahí un truco, una guía o un parche lo perdía.
- La confirmación era un reloj de cinco segundos para todo: pulsar en un juego, pasar a otro y pulsar una vez borraba el segundo.
- Decía «Seguirá en Telegram» mirando la lista guardada. Si alguien había borrado el archivo del grupo, el juego se perdía para siempre.

## Cómo quedó
- El archivo principal del juego se borra el último. Si algo falla a medias, el juego sigue en la lista y se puede volver a intentar.
- La carpeta se borra solo si queda vacía.
- Antes de preguntar se le consulta a Telegram, y hay tres textos: sigue ahí, **ya no está** o no se puede comprobar.
- Cualquier otro botón anula la pregunta.
- Si ya no está en el grupo, al quitarlo sale también de la lista.

## Qué se descartó
- **Una pantalla entera para confirmar.** Con el mando son más pasos, y el aviso ya dice lo mismo.
- **No dejar quitar los que ya no están en Telegram.** El sitio es de quien juega. Basta con que lo sepa.
- **Una papelera.** El juego seguiría ocupando varios gigas, que es justo lo que se quiere recuperar.

Ver [[Descargas de la nube]].
