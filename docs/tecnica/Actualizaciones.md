---
tipo: tecnica
tags: [tecnica]
resumen: "Cómo se entera la app de que hay una versión nueva y cómo se pone encima"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Actualizaciones

1. Dos veces al día como mucho, lee `version.txt` de la última versión publicada en GitHub.
2. Si su número interno (`versionCode`) es mayor, sale el botón verde en Inicio.
3. Al pulsarlo, baja el `.apk`, comprueba su SHA-256 y se lo da a Android, que lo instala encima si lleva la misma firma.
   Desde la 0.13 baja también un `.dm` de 2 KB, la lista de lo que conviene dejar preparado. Es un extra: si no llega bien, se instala sin él, y si Android rechaza la instalación, se repite sola sin él. → [[D27 Preparar la app al instalarla]]
4. La primera vez, Android pide un permiso. Desde Android 12, las siguientes van sin preguntas.

`version.txt` lleva líneas `dato=valor` y las novedades con un guion delante. Desde la 0.13 lleva también `lista` y `lista_sha256`, que las versiones anteriores ignoran. Lo escribe `herramientas/publicar.sh`. Si le falta algo o no tiene la forma esperada, se ignora.

## Casos que se han ensayado
Descarga manipulada, cortada, sin internet, permiso negado, instalación cancelada, un `.dm` estropeado y la app como pantalla principal. En todos sigue funcionando en su versión.

Un fallo que se evitó: al cancelar la instalación, la app la volvía a pedir sola una y otra vez.

Por qué GitHub: [[D14 GitHub para publicar y actualizar]]. Cómo se publica: [[Publicar una versión]].
