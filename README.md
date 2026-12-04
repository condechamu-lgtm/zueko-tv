# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Room + Coroutines/Flow + Coil**) diseñada para **Google TV / Android TV / TV Box (control remoto D-Pad)** y **celulares/tablets (táctil)**.

## Características Principales (v1.0.4)
- **Catálogo Dinámico de Películas y Series siempre al día (`Catálogo | Mis M3U | Mi Lista`):**
  - Filas horizontales automáticas calculando dinámicamente el año actual del dispositivo (**Tendencias de esta semana**, **Estrenos del año actual**, **Mejor valoradas** y filas extra de add-ons de catálogo), con caché inteligente de 6 horas y botón **Actualizar cartelera**.
  - Funciona de inmediato sin claves usando **Cinemeta**, con soporte opcional de **TMDB API Key (`es-MX`)** en **Ajustes** para títulos, portadas, tráilers y sinopsis en español latino cruzando `imdb_id`.
  - **Pantalla de Detalle Liquid Glass + D-Pad:** Fondo difuminado, póster, calificación, **Mi Lista**, **Ver Tráiler**, selector de **Temporada / Episodio** con insignia `✓ Visto` y barra de progreso, y listado de **Fuentes disponibles**.
- **Motor de Extensiones VOD (Protocolo abierto HTTP/JSON) limpio en Ajustes:**
  - Instalación de add-ons por URL `manifest.json` (`https://` o `stremio://`) desde **Ajustes → Extensiones VOD** o enviándolos desde el teléfono mediante **QR Celular**.
  - Consulta paralela de `/stream` y `/subtitles`, reproducción directa HTTP/HTTPS/HLS en **Media3 ExoPlayer** con cabeceras personalizadas (`proxyHeaders.request`) y aviso claro `Requiere app externa` para enlaces `magnet:` / `infoHash`.
- **Reproducir donde lo dejaste, Siguiente Capítulo y Mi Lista:**
  - Guardado exacto de minuto, fuente y cabeceras en Películas VOD, Episodios de Series y VOD M3U, con botones **Continuar (MM:SS)** y **Desde el inicio**.
  - Al superar el **90%** se marca automáticamente como **Visto** y, en series, avanza la tarjeta de **Seguir viendo** al siguiente episodio; además muestra el botón flotante **Siguiente: SxEy** en los últimos 30 segundos del reproductor.
- **Reproductor Pro y Optimización Profunda para Google TV / Android TV:**
  - Perfiles configurables de **Búfer de reproducción** (`Ligero`, `Equilibrado`, `Alto`), `SurfaceView` directo, liberación de memoria de portadas al reproducir, fallback automático de decodificador, seek `±10s` con flechas en VOD y personalización en vivo de subtítulos (**tamaño**, **color** y **fondo**).
  - Modo opcional **Solo Cine y Series** en **Ajustes → Interfaz**, galería de **15 fondos WebP incluidos**, intro cósmica con logo transparente **ZUEKO TV**, widget en vivo de **Hora, Fecha y Temperatura** y **Actualizador integrado vía GitHub Releases**.

## Compilación Local
```bash
./gradlew assembleDebug --no-daemon
```
