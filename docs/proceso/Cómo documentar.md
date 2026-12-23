---
tipo: proceso
tags: [proceso]
resumen: "Las normas para que esta carpeta siga sirviendo cuando la app crezca"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Cómo documentar

**Regla:** ningún cambio está terminado hasta que está apuntado aquí. Hay que contar qué se ha hecho, por qué, cómo y qué se descartó.

## Qué se apunta y dónde

| Si has… | Apúntalo en… |
|---|---|
| elegido entre varias opciones | una nota nueva de decisión, en la carpeta `decisiones`, y su línea en [[Decisiones]] |
| cambiado cómo funciona una parte | la nota de esa parte (por ejemplo [[Carátulas]]) |
| arreglado un fallo que costó encontrar | [[Problemas y soluciones]] |
| medido algo | [[Rendimiento]], con el antes, el después y cómo se midió |
| publicado una versión | una nota en la carpeta `versiones` y su línea en [[Historia]] |
| dejado algo sin hacer o sin probar | [[Límites y pendientes]] |
| terminado una jornada de trabajo | [[Diario]] |

## Cómo se escribe
- **Una nota, un tema.** Si una nota crece demasiado, se parte y se enlaza.
- **Primero lo importante**, en español llano. Los detalles técnicos, después.
- **El porqué vale más que el qué.** El código ya dice qué hace; aquí se cuenta por qué es así.
- **Números de verdad**, con cómo se midieron. Si algo no se ha probado, se dice.
- **Lo antiguo no se borra** si explica el presente: se marca como sustituido y se enlaza a lo nuevo.
- **Nada personal.** Esta carpeta se publica con el código: ni nombres, ni correos, ni claves, ni rutas del ordenador de nadie.

## Cómo se enlaza
Los enlaces son los de Obsidian: el nombre de la nota entre dobles corchetes. Se resuelven por el nombre del archivo, así que:
- no puede haber dos notas con el mismo nombre;
- para cambiar el nombre a una nota, hazlo desde Obsidian, que corrige los enlaces;
- los nombres no llevan `#`, `^`, `|`, `:` ni corchetes.

Toda nota nueva se enlaza al menos desde otra. Para comprobarlo todo de una vez:

    node herramientas/notas.js

Avisa de los enlaces rotos, de las notas sueltas y de las cabeceras incompletas.

## La cabecera
Cada nota empieza con estos datos, que Obsidian enseña como propiedades:

| Dato | Qué es |
|---|---|
| `tipo` | `indice`, `producto`, `tecnica`, `proceso`, `decision` o `version` |
| `tags` | las mismas palabras, y si hace falta el tema: `emuladores`, `nube`, `caratulas`, `rendimiento` |
| `resumen` | una frase |
| `creada`, `actualizada` | fechas como `2026-12-23` |

Las decisiones llevan además `estado`: `vigente` o `sustituida`. Hay modelos en [[Plantilla de decisión]] y [[Plantilla de versión]].

Por qué se hace así: [[D24 Documentar en docs con enlaces]].
