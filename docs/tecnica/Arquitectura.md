---
tipo: tecnica
tags: [tecnica]
resumen: "Las piezas de la app, cómo se hablan y por qué están separadas así"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Arquitectura

Una sola app de Android, escrita en **Kotlin** con **Jetpack Compose**, sin servidor propio. Son unas 5.000 líneas, más un archivo en C.

```mermaid
flowchart LR
  subgraph Launcher
    UI[Pantallas] --> APP[App: estado y navegación]
    APP --> LIB[Biblioteca]
    APP --> COV[Carátulas]
    APP --> TG[Telegram]
    APP --> COR[Emuladores]
    APP --> UPD[Actualizaciones]
  end
  subgraph Juego[Proceso aparte]
    PLAY[Partida] --> LRD[LibretroDroid]
    LRD --> PU[Puente]
    PU --> NUC[Núcleo]
  end
  APP -- abre --> PLAY
  LIB --> SD[(Carpeta de juegos)]
  COV --> LT[(Carátulas de Libretro)]
  COR --> BB[(Servidor de Libretro)]
  TG --> TS[(Telegram)]
  UPD --> GH[(GitHub)]
```

## Las dos mitades
- **El launcher** es el proceso principal. Tiene todo el estado en una clase, `App`, y unas pantallas que solo lo dibujan.
- **La partida** va en otro proceso, `:game`. Si un emulador se cierra de golpe, el launcher sigue vivo y lo cuenta. → [[D09 Cada partida en su propio proceso]]

Entre las dos solo hay un archivo pequeño, el *marcador*, donde la partida escribe cómo ha acabado.

## Quién manda sobre qué
- `App` decide qué se ve, qué está marcado y qué hace cada botón. Ver [[Pantallas y navegación]].
- [[Biblioteca de juegos]] solo sabe leer la carpeta.
- [[Carátulas]] busca, descarga y guarda por su cuenta; la pantalla solo dice qué se está viendo.
- [[Telegram]] vive más que las pantallas: hay uno para toda la app, porque TDLib no admite dos a la vez y las descargas tienen que seguir.

## Reglas que mantienen la app ágil
1. En el hilo que dibuja no se lee ni se escribe en el disco, no se ordena y no se recorre la biblioteca entera. → [[D26 La biblioteca repartida de antemano]]
2. Lo que ya se calculó se guarda, y se enseña primero lo guardado y luego lo nuevo.
3. Lo que está en pantalla va antes que lo demás.
4. Al pulsar un botón solo se rehace lo que cambia: la fila que se deja y la nueva, no la lista.

Los números y el historial de mejoras están en [[Rendimiento]]. Dónde está cada cosa: [[Mapa del código]].
