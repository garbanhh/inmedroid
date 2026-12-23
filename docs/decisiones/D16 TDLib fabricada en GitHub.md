---
tipo: decision
tags: [decision, nube]
resumen: "La pieza de Telegram se compila en GitHub y se descarga solo si se usa"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D16 · TDLib fabricada en GitHub

**Decisión:** la fabrica una tarea de GitHub a partir del código oficial, y la app la baja la primera vez.

## Por qué
- No hay una versión oficial ya hecha para Android.
- Compilarla en Windows obligaba a instalar más herramientas. En GitHub es gratis y cualquiera puede ver cómo se hizo.
- Pesa más que la app entera: quien no use Telegram no tiene por qué bajarla.

## Cómo se hizo
`.github/workflows/tdlib.yml`, con TDLib 1.8.71 y OpenSSL 3.5.10, que sí es compatible con la GPL. Sus sumas SHA-256 están en `Td.kt`, y la app no carga nada que no coincida.

## Consecuencias
La versión previa `tdlib-1.8.71` no se puede borrar. Para cambiar de versión hay que publicar otra y poner sus sumas.
