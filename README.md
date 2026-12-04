# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + libtorrent4j + AndroidX Palette + Room + Coroutines/Flow + Coil**) diseñada para **Google TV / Android TV / TV Box (control remoto D-Pad)** y **celulares/tablets (táctil)**.

## Características Principales (v1.0.5)
- **30 Fondos WebP Integrados + Fondo Aleatorio + Color Ambiental Dinámico (Liquid Glass):**
  - Galería nativa ampliada a **30 fondos WebP Full HD** optimizados en `res/drawable-nodpi/`, más importación desde galería y **QR Celular**.
  - **Modo Fondo Aleatorio** con transición suave `Crossfade` (800 ms), intervalos configurables (*Al abrir*, *5m*, *15m*, *30m*), botón **Cambiar ahora** y pausa automática durante la reproducción para ahorrar RAM/GPU en Google TV.
  - **Liquid Glass Dinámico (`AndroidX Palette`):** Extrae el acento vibrante del fondo activo y del póster en la ficha VOD para iluminar bordes, botones y foco del control remoto.
- **Motor Nativo de Streaming P2P de Torrents Secuencial (`libtorrent4j` + ExoPlayer):**
  - Reproduce fuentes `magnet:` e `infoHash` **directamente dentro de ZUEKO TV** (`arm64-v8a` y `armeabi-v7a`) mediante descarga secuencial con prioridad en cabecera e índice final, soporte de `fileIdx` en packs de temporadas y servidor local `HTTP Range (206 Partial Content)` para adelantar, retroceder y **Reproducir donde lo dejaste**.
  - **Pantalla Liquid Glass de Pre-carga** con estado en vivo, seeds/peers, velocidad `MB/s` y autolimpieza estricta de caché temporal (`cacheDir/torrent_stream/`) al cerrar el video o iniciar la app.
- **Catálogos de Add-ons VOD en Primer Plano + Diagnóstico + Ordenamiento Inteligente:**
  - Las filas de tus **Extensiones VOD instaladas aparecen primero arriba** (`Todos | Por Add-on | Mis M3U | Mi Lista`), con opción **Ocultar catálogo base (Cinemeta)**, insignias de capacidades y botón **Probar / Recargar**.
  - **Ordenamiento inteligente de fuentes** priorizando **Español Latino / Castellano** y archivos ágiles para TV (`1–6 GB` por encima de archivos pesados `>15 GB`) con insignia **`★ Recomendado TV`** y chips de filtro rápido (`Todos | Latino/Esp | 1080p | 4K | Directo`).
- **Innovaciones del Reproductor VOD, Ruleta "¿Qué veo hoy?" y Respaldo JSON:**
  - **Refuerzo de Audio / Voces (+10 dB)** con `LoudnessEnhancer`, sincronización de subtítulos en vivo (`-0.5s / 0.0s / +0.5s`), pistas dual-audio etiquetadas, botón flotante **Saltar Intro (+85s)**, relación de aspecto rápida (`Original FIT / Llenar sin barras ZOOM / Estirar FILL`) y **Modo Cine Nocturno** (*15–60 min* o *Al terminar este episodio*).
  - **Ruleta inteligente "¿Qué veo hoy?"** (joyas `★ 7.0+` y *Mi Lista*) y **Respaldo / Restauración JSON** completo en Ajustes y **QR Celular**.

## Compilación y Tests Locales
```bash
./gradlew assembleDebug testDebugUnitTest --no-daemon
```
