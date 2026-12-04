# ZUEKO TV

Aplicación Android 100% nativa (**Kotlin + Jetpack Compose + Material 3 + Media3 ExoPlayer + Room + Coroutines/Flow + Coil**) diseñada para **Google TV / Android TV / TV Box (control remoto D-Pad)** y **celulares/tablets (táctil)**.

## Características Principales (v1.0.3)
- **Video de Entrada Cósmico (Saturno 1080p + Logo Transparente ZUEKO TV):** Reproducción inmersiva con Media3 ExoPlayer, audio activo y revelación suave (`fade-in` + zoom) del logo gráfico oficial de **ZUEKO TV** en los últimos 1.5 segundos, omitible con toque o botón `OK`/`Atrás`.
- **Selector de Modo de Dispositivo (Celular / Tablet vs. Televisor / Google TV):** Elección inicial en estilo Liquid Glass persistente y conmutable en cualquier momento desde **Ajustes**.
- **Widget en Vivo de Hora, Fecha y Temperatura en Inicio:** Reloj actualizado cada minuto (12h/24h), fecha corta en español y clima automático por IP + **Open-Meteo** (sin permisos de GPS, caché de 30 min).
- **Estética Liquid Glass (60 FPS) + Galería de Fondos Integrados:**
  - **15 fondos WebP optimizados incluidos** directamente en la app (ideales para Google TV sin galería), fondos cósmicos animados, opción de galería local y envío de fondos por **QR Celular**.
  - Paneles translúcidos con bordes luminosos de alto contraste para control remoto D-Pad y controles deslizantes de **Desenfoque**, **Oscurecimiento** y **Opacidad** ajustables con flechas Izquierda/Derecha.
- **Enfoque 100% en Listas M3U / M3U8 (`IPTV • VOD • Series (M3U)`):**
  - Pestaña **Listas** dedicada a listas **M3U / M3U8 por URL**, **archivos locales `.m3u` / `.m3u8`** y **QR Celular** (servidor HTTP local Wi-Fi integrado para enviar listas M3U y fondos desde el teléfono).
  - Indexación en streaming por lotes en **Room** (30.000+ entradas) con auto-clasificación en **TV en Vivo**, **Películas** y **Series (`S01E02`, `T1E2`, `1x02`)**, guía **EPG XMLTV** y **User-Agent personalizable por lista**.
- **Reproductor Pro (Media3 ExoPlayer) optimizado para Control Remoto:**
  - Zapping rápido en **TV en Vivo** con **flechas Arriba/Abajo** y apertura inmediata del **panel lateral de canales** con **flecha Izquierda o botón OK**.
  - Reconexión automática multi-etapa, **Multivista (2 canales simultáneos)**, selector de audio/subtítulos, relación de aspecto (`Ajustar`, `Llenar`, `16:9`, `4:3`), botón **+85s Intro**, tarjeta **"Siguiente episodio en 5s"**, gestos de brillo/volumen + **PiP** en móvil, **Sleep Timer** y reproductor externo.
- **Mantenimiento Inteligente:** Carpeta **"Sin señal"**, Control Parental con PIN de 4 dígitos, Respaldo en 1 archivo `.json`, **Groq AI opcional (`¿Qué veo hoy?` + sinopsis en español)** y **Actualizador integrado vía GitHub Releases**.

## Compilación Local
```bash
./gradlew assembleDebug --no-daemon
```
