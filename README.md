# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Groq AI & Whisper + AndroidX Palette + Room SQLite + OkHttp HTTP/2 + Coroutines/Flow + Coil**) diseñada para **Google TV / Android TV / TV Box (control remoto D-Pad)** y **celulares/tablets (táctil)**.

## Características Principales — v1.1.0 ("Cyber-Orbital Liquid Glass")

- **Nuevo Diseño Futurista "Cyber-Orbital Liquid Glass":**
  - Paneles flotantes tipo cristal líquido oscuro (`#0A0D18` translúcido), bordes luminosos finos con degradado morado neón (`#A855F7`) y azul cielo (`#38BDF8`), y micro-animaciones fluidas a 60 FPS.
  - **Dock Flotante & Rail Orbital Lateral:** Cápsula flotante inferior en móviles con 4 secciones claras (**Inicio**, **TV en Vivo**, **Explorar**, **Ajustes**) y **Rail Orbital lateral colapsable** en Android TV con anillos de enfoque neón.
  - **Hero Banner Dinámico:** Cabecera cinematográfica en Inicio con vista previa, sinopsis limpia, insignias (`4K`, `LATINO`, `EN VIVO`), reproducción instantánea y `scrim` oscuro de alto contraste sobre los 30 fondos incluidos o personalizados.
- **Carpetas Holográficas 3D y Conmutador de Vista Instantáneo (1 Toque):**
  - **8 Carpetas Inteligentes Automáticas:** *Favoritos*, *Recientes*, *Deportes*, *Cine y Series*, *Infantil*, *Noticias*, *Música* y *Todas las Listas* con contador en vivo y barra de señal.
  - **3 Vistas Instantáneas:** **Vista Cuadrícula**, **Vista Lista Compacta Pro** y **Vista Zapping Rápido** (pantalla dividida en TV/Tablet con mini-reproductor ExoPlayer en vivo).
  - **Gestor Visual de Múltiples Listas M3U:** Tarjetas independientes con fecha de última actualización, canales activos y botones rápidos para **Actualizar**, **Ocultar/Mostrar**, **PIN** y **Eliminar**.
- **Motor de Complementos Stremio Directo HTTP (Sin Torrents Puros):**
  - Sección **Complementos (Addons)** en Ajustes con botón **"Pegar desde portapapeles"**, validación instantánea de conexión (`✓` verde / `✕` rojo con latencia en `ms`), reordenamiento y `/configure`.
  - Consulta paralela progresiva (`Flow` + timeout estricto de 5s por addon) filtrando automáticamente torrents `infoHash` puros y priorizando enlaces directos HTTP/HTTPS (`MP4`, `MKV`, `HLS/M3U8`) con insignias de **Español Latino**, **Castellano**, **Subtitulado**, **4K/1080p/720p** y proveedor.
- **Inteligencia Artificial Transversal ("Zueko AI" con Groq + Whisper):**
  - **Asistente Orbital Flotante "Zueko AI" (Voz y Texto):** Botón con ícono de Saturno accesible en toda la app para búsquedas conversacionales cruzando listas M3U y complementos, con auto-recuperación dinámica de modelos vía `/openai/v1/models`.
  - **Auto-Organización y Limpieza M3U con IA**, fila personalizada **"Para ti hoy"** según *"Continuar viendo"* y la hora del día, y botón **"Resumen IA sin spoilers"** junto a **"Ver Tráiler"**.
- **Reproductor Multimedia PRO (Media3 / ExoPlayer) y Velocidad Extrema:**
  - Controles etiquetados (**Audio**, **Subtítulos**, **Fuentes**, **Siguiente**), arranque instantáneo (`bufferForPlaybackMs = 1500`, `bufferForPlaybackAfterRebufferMs = 2500`), singleton `OkHttpClient` HTTP/2 con caché en disco de 50 MB, `Coil` `RGB_565` y `Room` SQLite por lotes.

## Compilación y Tests Locales
```bash
./gradlew assembleDebug testDebugUnitTest --no-daemon
```
