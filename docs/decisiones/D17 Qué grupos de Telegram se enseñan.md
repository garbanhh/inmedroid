---
tipo: decision
tags: [decision, nube]
resumen: "Los propios, los administrados y los privados de hasta 100 personas; nunca públicos, canales ajenos ni grandes"
creada: 2026-12-23
actualizada: 2026-12-23
estado: vigente
---
# D17 · Qué grupos de Telegram se enseñan

**Decisión:** salen los grupos y canales que se han creado o se administran, y los grupos **privados de hasta 100 personas** en los que se está.

## Por qué
La función existe para guardar juegos propios. La app es pública: si enseñara cualquier grupo, serviría para bajar juegos comerciales que reparten otros. En un grupo pequeño y privado en el que ya se está, no permite nada que no se pueda hacer ya desde Telegram.

## Cómo cambió
1. En la 0.9, solo los propios o administrados.
2. En la 0.10, también los privados pequeños, para el caso de un grupo entre conocidos cuya cuenta administradora se perdió.
3. Se pidió ampliar el límite y **se decidió que no**: un grupo grande donde cada uno sube juegos funciona como un sitio de reparto.

## Cómo se hizo
`standing()` y `FRIENDS` en `Cloud.kt`, con pruebas en `CloudTest.kt`. Si no se sabe cuánta gente hay, no sale.

## Consecuencias
**No se amplía.** Quien tenga sus juegos en un grupo grande puede hacer uno propio y reenviar ahí los suyos.
