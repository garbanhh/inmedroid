---
tipo: decision
tags: [decision, proceso]
resumen: "GitHub comprueba cada cambio en un ordenador limpio, sin ninguna clave y sin publicar nada"
creada: 2026-12-24
actualizada: 2026-12-24
estado: vigente
---
# D58 · Lo que se prueba solo

**Decisión:** cada vez que se sube un cambio, GitHub hace tres cosas a la vez: revisa las notas y pasa las pruebas automáticas, pasa el repaso de Android (Lint) y compila la app igual que cuando se publica. Tarda unos cuatro minutos.

## Por qué
Hasta ahora solo se probaba en el ordenador donde se hace la app. Ahí puede funcionar algo por un archivo que nadie más tiene. Un ordenador limpio lo descubre.

## Sin claves
Lo que compila GitHub va **sin firmar** y no se publica. La firma sigue en un solo sitio: [[Publicar una versión]]. Si algo falla, GitHub guarda el informe, y el cambio sale marcado en rojo en la pestaña Actions.

## Qué se descartó
- **Publicar desde GitHub.** Habría que darle la firma. Quien entrara en la cuenta podría publicar una app falsa que se instalaría encima de la buena.
- **Probar allí la consola virtual.** Es lenta y falla a ratos sin motivo. Un aviso que salta sin razón se acaba ignorando.

Está en `.github/workflows/pruebas.yml`. Cómo hacerlo en casa: [[Pruebas]].
