# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Room + Coroutines/Flow + Coil**) diseñada para **celulares/tablets (táctil)** y **Android TV / TV Box (control remoto D-Pad)**.

## Características Principales
- **Animación Espacial Nativa (`Canvas`):** Estrellas parpadeantes, cometa diagonal luminoso (cian/violeta/blanco) con partículas y revelación cristalina de **ZUEKO TV**.
- **Estética Liquid Glass (60 FPS):** Paneles translúcidos con bordes luminosos `1dp`, controles deslizantes de opacidad/oscurecimiento y copia única pre-desenfocada del fondo en caché para máxima fluidez en TV Boxes.
- **Motor Híbrido de Fuentes:**
  - **M3U / M3U8 (URL o archivo local)** en streaming indexado por lotes en **Room** (30.000+ entradas) con auto-clasificación en **TV en Vivo**, **Películas** y **Series (`S01E02`, `T1E2`, `1x02`)**, guía **EPG XMLTV** y **User-Agent personalizable por lista**.
  - **Xtream Codes** completo (Live, VOD, Series por temporada/episodio y EPG automático).
  - **Plugins HTTP estilo Stremio** (`manifest.json`, catálogos, metadatos y streams directos HTTP/HLS/MP4/Debrid).
  - **Carga Mágica por Código QR (Celular → TV):** Servidor HTTP local Wi-Fi integrado para enviar listas, credenciales, plugins o fondos de pantalla desde el navegador del teléfono.
- **Reproductor Pro (Media3 ExoPlayer):** Reconexión automática, **Multivista (2 canales simultáneos)**, selector de audio/subtítulos, relación de aspecto (`Ajustar`, `Llenar`, `16:9`, `4:3`), botón **+85s Intro**, tarjeta **"Siguiente episodio en 5s"**, zapping con flechas + último canal visto en TV, gestos de brillo/volumen + **PiP** en móvil, **Sleep Timer** y reproductor externo.
- **Mantenimiento Inteligente:** Gestor de categorías, carpeta **"Sin señal"**, Control Parental con PIN de 4 dígitos, Respaldo en 1 archivo `.json`, **Groq AI opcional (`¿Qué veo hoy?` + sinopsis en español)** y **Actualizador integrado vía GitHub Releases**.

## Compilación Local
```bash
./gradlew assembleDebug --no-daemon
```
