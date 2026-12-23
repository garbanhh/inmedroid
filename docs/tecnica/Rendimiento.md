---
tipo: tecnica
tags: [tecnica, rendimiento]
resumen: "Todo lo que se ha hecho para que vaya rápido, con las medidas y cómo repetirlas"
creada: 2026-12-23
actualizada: 2026-12-23
---
# Rendimiento

La referencia para que un movimiento se vea fluido son **16 milésimas por imagen**. La consola virtual enseña unas 28 imágenes por segundo, así que sus números valen para comparar un antes con un después, no como tiempos de una consola real.

## Reglas
Están en [[Arquitectura]]: nada lento en el hilo que dibuja, enseñar primero lo guardado y dar prioridad a lo que se ve.

## Primera vuelta: la 0.8, con 11.000 juegos
| | 0.7 | 0.8 |
|---|---|---|
| Abrirse | 0,74 s | 0,4 s |
| Mirar la carpeta | 3,6 s | 1,3 s |
| Memoria | 156 MB | 60 MB |
| Cambiar de pestaña | 65–117 ms por imagen | sin tirones a la vista (no se apuntó el número) |
| Tamaño | 27,6 MB | 7,8 MB |

- **Versión final de verdad:** hasta la 0.7 se instalaban versiones de pruebas, que Android no optimiza. R8 quita lo que sobra.
- **Fotos** de PNG a WebP (8,5 → 0,9 MB), leídas fuera del hilo que dibuja, y las de al lado antes de llegar.
- **Lista guardada con título y clave**: sacarlos de 11.000 nombres era lo más lento al arrancar.
- **Carpeta** leída de cuatro en cuatro, reutilizando los juegos ya conocidos.
- **Solo se redibuja lo que cambia** al mover la marca, y las listas derivadas se calculan una vez.
- **Perfil de arranque** (`baseline-prof.txt`): lo que Android prepara al instalar. Se saca de la app en marcha con `cmd package dump-profiles`.
- **Carátulas a media definición** en casillas pequeñas.

## Cómo se mide
    adb shell am start -W -n app.cartucho/.MainActivity      # TotalTime
    adb shell dumpsys gfxinfo app.cartucho reset             # antes de moverse
    adb shell dumpsys gfxinfo app.cartucho                   # después: 50th, 90th, Janky
    adb shell dumpsys meminfo app.cartucho                   # TOTAL PSS
    adb logcat -d -s Cartucho                                # «juegos a la vista en … ms»

Con el ordenador tranquilo, siempre la misma versión (final o de pruebas) y tres veces.
