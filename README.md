# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + libtorrent4j + Groq AI & Whisper + AndroidX Palette + Room + Coroutines/Flow + Coil**) diseñada para **Google TV / Android TV / TV Box (control remoto D-Pad)** y **celulares/tablets (táctil)**.

## Características Principales (v1.0.6)
- **Motor y Experiencia 100% Universal de Add-ons Estilo Stremio (`/configure`, Hub Propio y Filas en Inicio):**
  - **Configurador integrado (`/configure`):** En celular/tablet abre `{baseUrl}/configure` en un `WebView` que intercepta automáticamente enlaces `stremio://...` o `.../manifest.json` al pulsar *Instalar*; en **Google TV** genera un puente **QR Liquid Glass** para configurarlo desde el celular y actualizar el TV al instante.
  - **Filas automáticas en Inicio + Casillas "Mis Add-ons":** Tus add-ons activos aparecen automáticamente en **Inicio**, se reordenan con **Subir / Bajar** y cuentan con su propia pantalla **Hub dedicada** con filtros de género/categoría (`extra.options`) y paginación infinita (`skip`).
  - **Protocolo 100% universal:** Soporta cualquier `type` (`movie`, `series`, `tv`, `anime`, `Marvel`, `classic`, `channel`, `other`, etc.), `idPrefixes` universales (`tt`, `kitsu:`, `mal:`, `anilist:`, `archive:`, `tmdb:`), codificación `%20` limpia y fuentes HTTP, Magnet/`infoHash`, YouTube (`ytId`) y externas.
- **Monitor Técnico en Vivo Aislado + Comodidad Inteligente para Google TV:**
  - **Monitor en Vivo (`📊 Monitor`):** Tarjeta Liquid Glass compacta en la esquina superior derecha con botón **📌 Fijar** y **0% consumo cuando está cerrada** (muestreo cada 2s en `Dispatchers.IO`): Caché Torrent vs. almacenamiento libre (`< 500 MB` alerta ámbar/roja), RAM del TV, búfer adelantado + velocidad P2P/seeds y resolución/FPS/códecs reales (`1080p · 24fps · HEVC · EAC3`).
  - **Protecciones Google TV:** Botón **Probar siguiente fuente** ante fallos o estancamiento `>15s`, **Preferencia automática de Audio y Subtítulos**, **Protector de almacenamiento (`< 500 MB`)** antes de iniciar Torrents y verificador manual de actualizaciones en **Acerca de**.
- **Integración Transversal de Groq AI + Dictado por Voz con Groq Whisper (100% Opcional):**
  - **Búsqueda por Voz (`whisper-large-v3-turbo`):** Botón de micrófono en **Inicio**, **Películas** y **Series** (grabación AAC 16 kHz mono temporal de hasta 15s con respaldo automático al reconocedor de voz de Android si no hay API Key).
  - **Búsqueda Semántica ("Preguntar a IA")**, **Ruleta de Humor ("¿Qué veo hoy?")**, **Traducción automática de sinopsis en inglés** con caché local en Room, **"¿De qué trata? (IA)"** sin spoilers con títulos similares clicables, **Traductor de Subtítulos `.srt`/`.vtt` a Español en vivo**, **"Elegir mejor para mi TV (IA)"** y **"Explicar con IA"** ante errores técnicos.
- **30 Fondos WebP + Fondo Aleatorio + Color Ambiental Dinámico + Motor Torrent P2P Secuencial (`libtorrent4j`).**

## Compilación y Tests Locales
```bash
./gradlew assembleDebug testDebugUnitTest --no-daemon
```
