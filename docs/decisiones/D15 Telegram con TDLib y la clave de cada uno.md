---
tipo: decision
tags: [decision, nube]
resumen: "Se usa la pieza oficial, solo para leer, con la clave que saca cada persona"
creada: 2026-12-22
actualizada: 2026-12-23
estado: vigente
---
# D15 · Telegram con TDLib y la clave de cada uno

**Decisión:** TDLib, entrando con un QR, con el `api_id` y el `api_hash` de quien la usa.

## Por qué
Telegram exige esos dos datos a cualquier app. Otras llevan los de su creador dentro, pero esta es pública y su código también: cualquiera los copiaría, y van ligados a una cuenta.

## Qué se descartó
- **Un bot:** no ve lo que ya estaba subido y solo baja hasta 20 MB.
- **Una clave dentro de la app:** por lo anterior.
- **Compartir juegos desde la app de Telegram:** no necesita clave, pero hay que ir uno a uno. Queda como idea en [[Límites y pendientes]].

## Consecuencias
Hay un paso incómodo la primera vez. Solo se puede pedir lo que está en una lista cerrada, y nada que escriba: [[Telegram]].
