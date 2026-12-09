package com.zuekotv.app.ui.components

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

/**
 * Custom crisp vector icons for ZUEKO TV v1.1.0 ("Cyber-Orbital Liquid Glass")
 * keeping the APK ultra-lightweight without material-icons-extended.
 */
object ZuekoIcons {

    private fun buildIcon(name: String, block: ImageVector.Builder.() -> Unit): ImageVector {
        return ImageVector.Builder(
            name = name,
            defaultWidth = 24.dp,
            defaultHeight = 24.dp,
            viewportWidth = 24f,
            viewportHeight = 24f
        ).apply(block).build()
    }

    /**
     * Iconic ringed Saturn Orb for "Zueko AI" Floating Orbital Assistant & Orbital Rail.
     */
    val SaturnOrb: ImageVector by lazy {
        buildIcon("SaturnOrb") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                // Planet sphere
                moveTo(12f, 6.5f)
                arcTo(5.5f, 5.5f, 0f, true, true, 11.99f, 6.5f)
                // Tilted Saturn orbital ring
                moveTo(2.5f, 15.8f)
                curveTo(1.5f, 13.8f, 5.5f, 10.6f, 12f, 9.4f)
                curveTo(18.5f, 8.2f, 22.5f, 8.8f, 21.5f, 10.8f)
                curveTo(20.5f, 12.8f, 16.5f, 15.2f, 12f, 16.2f)
                curveTo(7.5f, 17.2f, 3.5f, 17.8f, 2.5f, 15.8f)
            }
        }
    }

    val CompassExplore: ImageVector by lazy {
        buildIcon("CompassExplore") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(16.2f, 7.8f)
                lineTo(14.1f, 14.1f)
                lineTo(7.8f, 16.2f)
                lineTo(9.9f, 9.9f)
                close()
            }
        }
    }

    val FolderHolo: ImageVector by lazy {
        buildIcon("FolderHolo") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f)
                lineTo(9.5f, 7f)
                lineTo(11.8f, 9.5f)
                lineTo(21f, 9.5f)
                lineTo(21f, 19f)
                lineTo(3f, 19f)
                close()
                moveTo(6.5f, 14f)
                lineTo(17.5f, 14f)
            }
        }
    }

    val GridView: ImageVector by lazy {
        buildIcon("GridView") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(20f, 14f); lineTo(20f, 20f); lineTo(14f, 20f); close()
            }
        }
    }

    val CompactListView: ImageVector by lazy {
        buildIcon("CompactListView") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(7f, 6f); moveTo(10f, 6f); lineTo(20f, 6f)
                moveTo(4f, 12f); lineTo(7f, 12f); moveTo(10f, 12f); lineTo(20f, 12f)
                moveTo(4f, 18f); lineTo(7f, 18f); moveTo(10f, 18f); lineTo(20f, 18f)
            }
        }
    }

    val SplitZappingView: ImageVector by lazy {
        buildIcon("SplitZappingView") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(10f, 5f); lineTo(10f, 19f)
                moveTo(5.5f, 9f); lineTo(8f, 9f)
                moveTo(5.5f, 12f); lineTo(8f, 12f)
                moveTo(5.5f, 15f); lineTo(8f, 15f)
                moveTo(14f, 10f); lineTo(18f, 12f); lineTo(14f, 14f); close()
            }
        }
    }

    val ClipboardPaste: ImageVector by lazy {
        buildIcon("ClipboardPaste") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 4f); lineTo(15f, 4f); lineTo(15f, 7f); lineTo(9f, 7f); close()
                moveTo(9f, 5.5f); lineTo(6f, 5.5f); lineTo(6f, 20f); lineTo(18f, 20f); lineTo(18f, 5.5f); lineTo(15f, 5.5f)
                moveTo(9.5f, 12f); lineTo(14.5f, 12f)
                moveTo(9.5f, 15.5f); lineTo(13.5f, 15.5f)
            }
        }
    }

    val AudioWave: ImageVector by lazy {
        buildIcon("AudioWave") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 10f); lineTo(4f, 14f)
                moveTo(8f, 7f); lineTo(8f, 17f)
                moveTo(12f, 4f); lineTo(12f, 20f)
                moveTo(16f, 8f); lineTo(16f, 16f)
                moveTo(20f, 10f); lineTo(20f, 14f)
            }
        }
    }

    val SourcesLayers: ImageVector by lazy {
        buildIcon("SourcesLayers") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(21f, 8f); lineTo(12f, 13f); lineTo(3f, 8f); close()
                moveTo(3f, 12.5f); lineTo(12f, 17.5f); lineTo(21f, 12.5f)
                moveTo(3f, 16.5f); lineTo(12f, 21.5f); lineTo(21f, 16.5f)
            }
        }
    }

    val SportsTrophy: ImageVector by lazy {
        buildIcon("SportsTrophy") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4f); lineTo(17f, 4f); lineTo(16f, 11f)
                arcTo(4f, 4f, 0f, false, true, 8f, 11f)
                close()
                moveTo(7f, 6f); lineTo(4f, 6f); lineTo(4f, 9f); lineTo(7.5f, 10f)
                moveTo(17f, 6f); lineTo(20f, 6f); lineTo(20f, 9f); lineTo(16.5f, 10f)
                moveTo(12f, 15f); lineTo(12f, 19f)
                moveTo(8.5f, 19f); lineTo(15.5f, 19f)
            }
        }
    }

    val KidsStar: ImageVector by lazy {
        buildIcon("KidsStar") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(14.8f, 8.6f)
                lineTo(21f, 9.5f)
                lineTo(16.5f, 13.9f)
                lineTo(17.6f, 20.1f)
                lineTo(12f, 17.2f)
                lineTo(6.4f, 20.1f)
                lineTo(7.5f, 13.9f)
                lineTo(3f, 9.5f)
                lineTo(9.2f, 8.6f)
                close()
            }
        }
    }

    val NewsGlobe: ImageVector by lazy {
        buildIcon("NewsGlobe") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                arcTo(9f, 9f, 0f, true, true, 11.99f, 3f)
                moveTo(3.5f, 12f); lineTo(20.5f, 12f)
                moveTo(12f, 3f)
                curveTo(15.5f, 6.5f, 15.5f, 17.5f, 12f, 21f)
                moveTo(12f, 3f)
                curveTo(8.5f, 6.5f, 8.5f, 17.5f, 12f, 21f)
            }
        }
    }

    val MusicNote: ImageVector by lazy {
        buildIcon("MusicNote") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f); lineTo(9f, 6f); lineTo(19f, 4f); lineTo(19f, 16f)
                moveTo(7f, 16f)
                arcTo(2.2f, 2.2f, 0f, true, true, 6.99f, 16f)
                moveTo(17f, 14f)
                arcTo(2.2f, 2.2f, 0f, true, true, 16.99f, 14f)
            }
        }
    }

    val EyeVisible: ImageVector by lazy {
        buildIcon("EyeVisible") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.5f, 12f)
                curveTo(5f, 7f, 19f, 7f, 21.5f, 12f)
                curveTo(19f, 17f, 5f, 17f, 2.5f, 12f)
                moveTo(12f, 9.5f)
                arcTo(2.5f, 2.5f, 0f, true, true, 11.99f, 9.5f)
            }
        }
    }

    val EyeHidden: ImageVector by lazy {
        buildIcon("EyeHidden") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f); lineTo(21f, 21f)
                moveTo(2.5f, 12f)
                curveTo(5f, 7f, 19f, 7f, 21.5f, 12f)
                curveTo(19f, 17f, 5f, 17f, 2.5f, 12f)
            }
        }
    }

    val SidebarExpand: ImageVector by lazy {
        buildIcon("SidebarExpand") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(20f, 6f)
                moveTo(4f, 12f); lineTo(14f, 12f)
                moveTo(4f, 18f); lineTo(20f, 18f)
                moveTo(16f, 9.5f); lineTo(19.5f, 12f); lineTo(16f, 14.5f)
            }
        }
    }

    val SidebarCollapse: ImageVector by lazy {
        buildIcon("SidebarCollapse") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(20f, 6f)
                moveTo(10f, 12f); lineTo(20f, 12f)
                moveTo(4f, 18f); lineTo(20f, 18f)
                moveTo(7.5f, 9.5f); lineTo(4f, 12f); lineTo(7.5f, 14.5f)
            }
        }
    }

    val LiveTv: ImageVector by lazy {
        buildIcon("LiveTv") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 7f)
                lineTo(21f, 7f)
                lineTo(21f, 19f)
                lineTo(3f, 19f)
                close()
                moveTo(8f, 3f)
                lineTo(12f, 7f)
                lineTo(16f, 3f)
                moveTo(10f, 10.5f)
                lineTo(15f, 13f)
                lineTo(10f, 15.5f)
                close()
            }
        }
    }

    val Movie: ImageVector by lazy {
        buildIcon("Movie") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f)
                lineTo(21f, 5f)
                lineTo(21f, 19f)
                lineTo(3f, 19f)
                close()
                moveTo(3f, 9f)
                lineTo(21f, 9f)
                moveTo(7f, 5f)
                lineTo(9f, 9f)
                moveTo(13f, 5f)
                lineTo(15f, 9f)
            }
        }
    }

    val Series: ImageVector by lazy {
        buildIcon("Series") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 8f)
                lineTo(20f, 8f)
                lineTo(20f, 20f)
                lineTo(4f, 20f)
                close()
                moveTo(7f, 4f)
                lineTo(17f, 4f)
                moveTo(10f, 11.5f)
                lineTo(15f, 14f)
                lineTo(10f, 16.5f)
                close()
            }
        }
    }

    val Playlists: ImageVector by lazy {
        buildIcon("Playlists") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(15f, 6f)
                moveTo(4f, 11f); lineTo(15f, 11f)
                moveTo(4f, 16f); lineTo(11f, 16f)
                moveTo(15f, 14f); lineTo(20f, 17f); lineTo(15f, 20f); close()
            }
        }
    }

    val QrCode: ImageVector by lazy {
        buildIcon("QrCode") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f); lineTo(10f, 4f); lineTo(10f, 10f); lineTo(4f, 10f); close()
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f); lineTo(14f, 10f); close()
                moveTo(4f, 14f); lineTo(10f, 14f); lineTo(10f, 20f); lineTo(4f, 20f); close()
                moveTo(14f, 14f); lineTo(17f, 14f); lineTo(17f, 17f); lineTo(14f, 17f); close()
                moveTo(18f, 18f); lineTo(20f, 20f)
            }
        }
    }

    val Multiview: ImageVector by lazy {
        buildIcon("Multiview") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(12f, 5f); lineTo(12f, 19f)
            }
        }
    }

    val Pip: ImageVector by lazy {
        buildIcon("Pip") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(12f, 11f); lineTo(19f, 11f); lineTo(19f, 17f); lineTo(12f, 17f); close()
            }
        }
    }

    val AspectRatio: ImageVector by lazy {
        buildIcon("AspectRatio") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(6f, 10f); lineTo(6f, 8f); lineTo(9f, 8f)
                moveTo(18f, 14f); lineTo(18f, 16f); lineTo(15f, 16f)
            }
        }
    }

    val Subtitles: ImageVector by lazy {
        buildIcon("Subtitles") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 19f); lineTo(3f, 19f); close()
                moveTo(7f, 12f); lineTo(11f, 12f)
                moveTo(14f, 12f); lineTo(17f, 12f)
                moveTo(7f, 15.5f); lineTo(15f, 15.5f)
            }
        }
    }

    val SleepTimer: ImageVector by lazy {
        buildIcon("SleepTimer") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                arcTo(8f, 8f, 0f, true, true, 11.99f, 5f)
                moveTo(12f, 9f); lineTo(12f, 13f); lineTo(15f, 15f)
                moveTo(9f, 2f); lineTo(15f, 2f)
            }
        }
    }

    val Sparkles: ImageVector by lazy {
        buildIcon("Sparkles") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(14f, 9f); lineTo(20f, 11f); lineTo(14f, 13f); lineTo(12f, 19f)
                lineTo(10f, 13f); lineTo(4f, 11f); lineTo(10f, 9f); close()
                moveTo(19f, 3f); lineTo(19f, 7f)
                moveTo(17f, 5f); lineTo(21f, 5f)
            }
        }
    }

    val SignalOff: ImageVector by lazy {
        buildIcon("SignalOff") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f); lineTo(21f, 21f)
                moveTo(6f, 18f); lineTo(6f, 15f)
                moveTo(10f, 18f); lineTo(10f, 12f)
                moveTo(14f, 18f); lineTo(14f, 14f)
                moveTo(18f, 12f); lineTo(18f, 6f)
            }
        }
    }

    val ExternalPlayer: ImageVector by lazy {
        buildIcon("ExternalPlayer") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 4f); lineTo(20f, 4f); lineTo(20f, 10f)
                moveTo(20f, 4f); lineTo(11f, 13f)
                moveTo(19f, 14f); lineTo(19f, 19f); lineTo(5f, 19f); lineTo(5f, 5f); lineTo(10f, 5f)
            }
        }
    }

    val RecallChannel: ImageVector by lazy {
        buildIcon("RecallChannel") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 9f); lineTo(9f, 4f)
                moveTo(4f, 9f); lineTo(9f, 14f)
                moveTo(4f, 9f); lineTo(16f, 9f)
                arcTo(4f, 4f, 0f, false, true, 16f, 18f)
                lineTo(10f, 18f)
            }
        }
    }

    val Pause: ImageVector by lazy {
        buildIcon("Pause") {
            path(
                fill = SolidColor(Color.White)
            ) {
                moveTo(6f, 5f); lineTo(10f, 5f); lineTo(10f, 19f); lineTo(6f, 19f); close()
                moveTo(14f, 5f); lineTo(18f, 5f); lineTo(18f, 19f); lineTo(14f, 19f); close()
            }
        }
    }

    val FastForward: ImageVector by lazy {
        buildIcon("FastForward") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(12f, 12f); lineTo(4f, 18f); close()
                moveTo(13f, 6f); lineTo(21f, 12f); lineTo(13f, 18f); close()
            }
        }
    }

    val ChannelList: ImageVector by lazy {
        buildIcon("ChannelList") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(6f, 6f)
                moveTo(10f, 6f); lineTo(20f, 6f)
                moveTo(4f, 12f); lineTo(6f, 12f)
                moveTo(10f, 12f); lineTo(20f, 12f)
                moveTo(4f, 18f); lineTo(6f, 18f)
                moveTo(10f, 18f); lineTo(20f, 18f)
            }
        }
    }

    val ScreenLock: ImageVector by lazy {
        buildIcon("ScreenLock") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 11f); lineTo(18f, 11f); lineTo(18f, 20f); lineTo(6f, 20f); close()
                moveTo(8f, 11f); lineTo(8f, 7f)
                arcTo(4f, 4f, 0f, false, true, 16f, 7f)
                lineTo(16f, 11f)
            }
        }
    }

    val ScreenRotate: ImageVector by lazy {
        buildIcon("ScreenRotate") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4f); lineTo(17f, 4f); lineTo(17f, 20f); lineTo(7f, 20f); close()
                moveTo(20f, 9f); lineTo(22f, 12f); lineTo(20f, 15f)
            }
        }
    }

    val Speed: ImageVector by lazy {
        buildIcon("Speed") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 17f)
                arcTo(8f, 8f, 0f, true, true, 20f, 17f)
                moveTo(12f, 14f); lineTo(16f, 9f)
            }
        }
    }

    val DeviceMobile: ImageVector by lazy {
        buildIcon("DeviceMobile") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 3f); lineTo(17f, 3f); lineTo(17f, 21f); lineTo(7f, 21f); close()
                moveTo(10f, 6f); lineTo(14f, 6f)
                moveTo(11.5f, 18f); lineTo(12.5f, 18f)
            }
        }
    }

    val WeatherSun: ImageVector by lazy {
        buildIcon("WeatherSun") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7.5f)
                arcTo(4.5f, 4.5f, 0f, true, true, 11.99f, 7.5f)
                moveTo(12f, 2.5f); lineTo(12f, 4.5f)
                moveTo(12f, 19.5f); lineTo(12f, 21.5f)
                moveTo(2.5f, 12f); lineTo(4.5f, 12f)
                moveTo(19.5f, 12f); lineTo(21.5f, 12f)
                moveTo(5.3f, 5.3f); lineTo(6.8f, 6.8f)
                moveTo(17.2f, 17.2f); lineTo(18.7f, 18.7f)
                moveTo(18.7f, 5.3f); lineTo(17.2f, 6.8f)
                moveTo(6.8f, 17.2f); lineTo(5.3f, 18.7f)
            }
        }
    }

    val WeatherNight: ImageVector by lazy {
        buildIcon("WeatherNight") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.5f, 15.2f)
                arcTo(7f, 7f, 0f, true, true, 10.8f, 4.5f)
                arcTo(5.5f, 5.5f, 0f, false, false, 18.5f, 15.2f)
                close()
                moveTo(18f, 5f); lineTo(18f, 8f)
                moveTo(16.5f, 6.5f); lineTo(19.5f, 6.5f)
            }
        }
    }

    val WeatherCloud: ImageVector by lazy {
        buildIcon("WeatherCloud") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 18f)
                lineTo(17.5f, 18f)
                arcTo(3.5f, 3.5f, 0f, false, false, 18f, 11.1f)
                arcTo(5f, 5f, 0f, false, false, 8.3f, 9.6f)
                arcTo(4f, 4f, 0f, false, false, 6.5f, 18f)
                close()
            }
        }
    }

    val WeatherRain: ImageVector by lazy {
        buildIcon("WeatherRain") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 15f)
                lineTo(17.5f, 15f)
                arcTo(3.2f, 3.2f, 0f, false, false, 18f, 8.8f)
                arcTo(4.6f, 4.6f, 0f, false, false, 8.5f, 7.5f)
                arcTo(3.8f, 3.8f, 0f, false, false, 6.5f, 15f)
                close()
                moveTo(8.5f, 18f); lineTo(7.5f, 20.5f)
                moveTo(12.5f, 18f); lineTo(11.5f, 20.5f)
                moveTo(16.5f, 18f); lineTo(15.5f, 20.5f)
            }
        }
    }

    val WeatherSnow: ImageVector by lazy {
        buildIcon("WeatherSnow") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f); lineTo(12f, 21f)
                moveTo(4.2f, 7.5f); lineTo(19.8f, 16.5f)
                moveTo(19.8f, 7.5f); lineTo(4.2f, 16.5f)
            }
        }
    }

    val Microphone: ImageVector by lazy {
        buildIcon("Microphone") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6f)
                arcTo(3f, 3f, 0f, false, true, 15f, 6f)
                lineTo(15f, 11f)
                arcTo(3f, 3f, 0f, false, true, 9f, 11f)
                close()
                moveTo(5.5f, 11f)
                arcTo(6.5f, 6.5f, 0f, false, false, 18.5f, 11f)
                moveTo(12f, 17.5f); lineTo(12f, 21f)
                moveTo(8.5f, 21f); lineTo(15.5f, 21f)
            }
        }
    }

    val MonitorStats: ImageVector by lazy {
        buildIcon("MonitorStats") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5f); lineTo(21f, 5f); lineTo(21f, 17f); lineTo(3f, 17f); close()
                moveTo(8f, 20f); lineTo(16f, 20f)
                moveTo(12f, 17f); lineTo(12f, 20f)
                moveTo(6f, 12f); lineTo(9f, 12f); lineTo(10.8f, 8.5f); lineTo(13.2f, 14f); lineTo(15f, 11f); lineTo(18f, 11f)
            }
        }
    }

    val ArrowUp: ImageVector by lazy {
        buildIcon("ArrowUp") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f); lineTo(12f, 5f)
                moveTo(6.5f, 10.5f); lineTo(12f, 5f); lineTo(17.5f, 10.5f)
            }
        }
    }

    val ArrowDown: ImageVector by lazy {
        buildIcon("ArrowDown") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2.2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f); lineTo(12f, 19f)
                moveTo(6.5f, 13.5f); lineTo(12f, 19f); lineTo(17.5f, 13.5f)
            }
        }
    }

    val TuneConfig: ImageVector by lazy {
        buildIcon("TuneConfig") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f); lineTo(10f, 7f); moveTo(14f, 7f); lineTo(20f, 7f)
                moveTo(12f, 5f); lineTo(12f, 9f)
                moveTo(4f, 12f); lineTo(14f, 12f); moveTo(18f, 12f); lineTo(20f, 12f)
                moveTo(16f, 10f); lineTo(16f, 14f)
                moveTo(4f, 17f); lineTo(7f, 17f); moveTo(11f, 17f); lineTo(20f, 17f)
                moveTo(9f, 15f); lineTo(9f, 19f)
            }
        }
    }

    val AddonPuzzle: ImageVector by lazy {
        buildIcon("AddonPuzzle") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 7f); lineTo(10f, 7f)
                arcTo(2f, 2f, 0f, true, true, 14f, 7f)
                lineTo(19f, 7f); lineTo(19f, 12f)
                arcTo(2f, 2f, 0f, true, true, 19f, 16f)
                lineTo(19f, 20f); lineTo(5f, 20f); close()
            }
        }
    }

    val Translate: ImageVector by lazy {
        buildIcon("Translate") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f); lineTo(14f, 6f)
                moveTo(9f, 4f); lineTo(9f, 6f)
                moveTo(6f, 6f); lineTo(12f, 14f)
                moveTo(12f, 6f); lineTo(5f, 14f)
                moveTo(13f, 20f); lineTo(17f, 11f); lineTo(21f, 20f)
                moveTo(14.5f, 17f); lineTo(19.5f, 17f)
            }
        }
    }

    val Pin: ImageVector by lazy {
        buildIcon("Pin") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 4f); lineTo(15f, 4f); lineTo(14f, 10f); lineTo(17f, 13f)
                lineTo(7f, 13f); lineTo(10f, 10f); close()
                moveTo(12f, 13f); lineTo(12f, 20f)
            }
        }
    }

    val ProfileDna: ImageVector by lazy {
        buildIcon("ProfileDna") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4.5f)
                arcTo(3.5f, 3.5f, 0f, true, true, 11.99f, 4.5f)
                moveTo(5.5f, 19.5f)
                curveTo(5.5f, 15.5f, 8.5f, 14f, 12f, 14f)
                curveTo(15.5f, 14f, 18.5f, 15.5f, 18.5f, 19.5f)
                moveTo(18.5f, 5f); lineTo(20.5f, 7f)
                moveTo(20.5f, 5f); lineTo(18.5f, 7f)
            }
        }
    }

    val PhotoGallery: ImageVector by lazy {
        buildIcon("PhotoGallery") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 5f); lineTo(20.5f, 5f); lineTo(20.5f, 19f); lineTo(3.5f, 19f); close()
                moveTo(8.5f, 8.5f)
                arcTo(1.5f, 1.5f, 0f, true, true, 8.49f, 8.5f)
                moveTo(4f, 17f); lineTo(9.5f, 12.5f); lineTo(13.5f, 15.8f); lineTo(16.8f, 13f); lineTo(20f, 16.5f)
            }
        }
    }

    val EditPencil: ImageVector by lazy {
        buildIcon("EditPencil") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 20f); lineTo(8.5f, 19f); lineTo(19f, 8.5f); lineTo(15.5f, 5f); lineTo(5f, 15.5f); close()
                moveTo(13.5f, 7f); lineTo(17f, 10.5f)
            }
        }
    }

    val NightMoon: ImageVector by lazy {
        buildIcon("NightMoon") {
            path(
                stroke = SolidColor(Color.White),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 14.8f)
                arcTo(7.2f, 7.2f, 0f, true, true, 11.2f, 4f)
                arcTo(5.6f, 5.6f, 0f, false, false, 19f, 14.8f)
                close()
            }
        }
    }
}
