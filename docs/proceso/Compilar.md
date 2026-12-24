---
tipo: proceso
tags: [proceso]
resumen: "Qué hace falta para fabricar la app y con qué órdenes"
creada: 2026-12-23
actualizada: 2026-12-24
---
# Compilar

| Pieza | Versión |
|---|---|
| Android Studio o solo el SDK | plataforma 37.2 |
| NDK | 29.0.14206865 |
| Gradle | 9.9.4 |
| Plugin de Android | 9.5.3 |
| Kotlin | 2.4.21 |
| Compose (BOM) | 2026.12.00 |
| LibretroDroid | 0.13.2 |

Desde la carpeta del repositorio:

    gradle assembleDebug          # versión de pruebas, con el Telegram de mentira
    gradle testDebugUnitTest      # pruebas automáticas
    gradle assembleRelease        # versión para publicar

- Mínimo, Android 8. Procesadores: `arm64-v8a`, `armeabi-v7a` y `x86_64`; el último, para probar en el ordenador.
- La versión para publicar tarda más de un minuto: R8 quita lo que sobra. Lo que no puede quitar está en `proguard-rules.pro`.
- La carpeta de compilación está fuera del repositorio porque Windows no admite rutas tan largas.
- La firma se lee de una carpeta que no está en el repositorio, con su contraseña en `firma.properties`: [[Publicar una versión]].
- GitHub lo compila todo desde cero con cada cambio: [[D58 Lo que se prueba solo]].
- Sin la firma, la app sale igualmente, pero Android no la instala encima de la publicada.

Después: [[Pruebas]] y [[Publicar una versión]].
