// Iconos de transporte dibujados a mano (vectores 24x24, mismo
// espíritu que el logo: geometría propia, sin depender del paquete
// de iconos de Material, cuya publicación multiplataforma quedó en
// 1.7.3). Es el aspecto del estilo Lucide; con Pixelart, Solar o
// Sticker cada getter devuelve el icono de ese set (ver IconStyle).
// El tinte lo pone el llamador con AuralIcon(tint = ...).
package com.aural.player.shared

// Sólidos propios también lazy sin sincronización (hilo UI):
// antes los 47 se construían de golpe al tocar AuralIcons
// por primera vez en el arranque; ahora solo el que se pide.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object AuralIcons {

    private val solidPlay: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(8f, 5f)
            lineTo(19f, 12f)
            lineTo(8f, 19f)
            close()
        }
    }.build()
    }

    private val solidPause: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 5f)
            lineTo(10f, 5f)
            lineTo(10f, 19f)
            lineTo(6f, 19f)
            close()
            moveTo(14f, 5f)
            lineTo(18f, 5f)
            lineTo(18f, 19f)
            lineTo(14f, 19f)
            close()
        }
    }.build()
    }

    private val solidSkipPrevious: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SkipPrevious", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(6f, 5f)
                lineTo(8f, 5f)
                lineTo(8f, 19f)
                lineTo(6f, 19f)
                close()
                moveTo(18f, 5f)
                lineTo(9f, 12f)
                lineTo(18f, 19f)
                close()
            }
        }.build()
    }

    private val solidSkipNext: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("SkipNext", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(6f, 5f)
            lineTo(15f, 12f)
            lineTo(6f, 19f)
            close()
            moveTo(16f, 5f)
            lineTo(18f, 5f)
            lineTo(18f, 19f)
            lineTo(16f, 19f)
            close()
        }
    }.build()
    }

    // Bocina: cono + caja. La comparten Volumen y Silencio.
    private fun speakerPath(builder: ImageVector.Builder) {
        builder.path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 9f)
            lineTo(7f, 9f)
            lineTo(12f, 4.5f)
            lineTo(12f, 19.5f)
            lineTo(7f, 15f)
            lineTo(3f, 15f)
            close()
        }
    }

    private val solidVolumeUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("VolumeUp", 24.dp, 24.dp, 24f, 24f).apply {
        speakerPath(this)
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(14.5f, 9.5f)
            curveTo(16.5f, 10.8f, 16.5f, 13.2f, 14.5f, 14.5f)
            moveTo(17f, 7.5f)
            curveTo(20f, 9.5f, 20f, 14.5f, 17f, 16.5f)
        }
    }.build()
    }

    private val solidVolumeOff: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("VolumeOff", 24.dp, 24.dp, 24f, 24f).apply {
        speakerPath(this)
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(15f, 9f)
            lineTo(21f, 15f)
            moveTo(21f, 9f)
            lineTo(15f, 15f)
        }
    }.build()
    }

    /** Tres puntos verticales (menú de la canción). Cada punto son dos semicírculos. */
    private val solidMoreVert: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("MoreVert", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 5f)
            arcTo(2f, 2f, 0f, false, true, 14f, 5f)
            arcTo(2f, 2f, 0f, false, true, 10f, 5f)
            close()
            moveTo(10f, 12f)
            arcTo(2f, 2f, 0f, false, true, 14f, 12f)
            arcTo(2f, 2f, 0f, false, true, 10f, 12f)
            close()
            moveTo(10f, 19f)
            arcTo(2f, 2f, 0f, false, true, 14f, 19f)
            arcTo(2f, 2f, 0f, false, true, 10f, 19f)
            close()
        }
    }.build()
    }

    /** X para quitar (de la playlist, del diálogo). */
    private val solidClose: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Close", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(6f, 6f)
            lineTo(18f, 18f)
            moveTo(18f, 6f)
            lineTo(6f, 18f)
        }
    }.build()
    }

    /** Marca de verificación (tema activo). */
    private val solidCheck: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5f, 12.5f)
            lineTo(10f, 17.5f)
            lineTo(19f, 7f)
        }
    }.build()
    }

    /** Lupa de búsqueda (pestaña Descargas). */
    private val solidSearch: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Search", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(17f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, false, true, 4f, 10.5f)
            arcTo(6.5f, 6.5f, 0f, false, true, 17f, 10.5f)
            close()
            moveTo(15.5f, 15.5f)
            lineTo(20.5f, 20.5f)
        }
    }.build()
    }

    /** Flecha de descarga (pestaña Descargas). */
    private val solidDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Download", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 3f)
            lineTo(12f, 15f)
            moveTo(7.5f, 10.5f)
            lineTo(12f, 15f)
            lineTo(16.5f, 10.5f)
            moveTo(5f, 20f)
            lineTo(19f, 20f)
        }
    }.build()
    }

    /** Flecha hacia atrás (cabeceras de pantallas). */
    private val solidArrowBack: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("ArrowBack", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(19f, 12f)
            lineTo(5f, 12f)
            moveTo(11f, 6f)
            lineTo(5f, 12f)
            lineTo(11f, 18f)
        }
    }.build()
    }

    /** Corazón lleno (favorita marcada). */
    private val solidHeart: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Heart", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(12f, 21f)
            curveTo(6f, 16.5f, 2.5f, 13f, 2.5f, 9.5f)
            curveTo(2.5f, 6.5f, 4.8f, 4.5f, 7.5f, 4.5f)
            curveTo(9.3f, 4.5f, 11f, 5.6f, 12f, 7.2f)
            curveTo(13f, 5.6f, 14.7f, 4.5f, 16.5f, 4.5f)
            curveTo(19.2f, 4.5f, 21.5f, 6.5f, 21.5f, 9.5f)
            curveTo(21.5f, 13f, 18f, 16.5f, 12f, 21f)
            close()
        }
    }.build()
    }

    /** Corazón solo contorno (favorita sin marcar). */
    private val solidHeartOutline: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("HeartOutline", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                curveTo(6f, 16.5f, 2.5f, 13f, 2.5f, 9.5f)
                curveTo(2.5f, 6.5f, 4.8f, 4.5f, 7.5f, 4.5f)
                curveTo(9.3f, 4.5f, 11f, 5.6f, 12f, 7.2f)
                curveTo(13f, 5.6f, 14.7f, 4.5f, 16.5f, 4.5f)
                curveTo(19.2f, 4.5f, 21.5f, 6.5f, 21.5f, 9.5f)
                curveTo(21.5f, 13f, 18f, 16.5f, 12f, 21f)
                close()
            }
        }.build()
    }

    /** Cola: líneas + nota musical. */
    private val solidQueueMusic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("QueueMusic", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 5f)
                lineTo(12f, 5f)
                lineTo(12f, 7f)
                lineTo(3f, 7f)
                close()
                moveTo(3f, 10.5f)
                lineTo(12f, 10.5f)
                lineTo(12f, 12.5f)
                lineTo(3f, 12.5f)
                close()
                moveTo(3f, 16f)
                lineTo(9f, 16f)
                lineTo(9f, 18f)
                lineTo(3f, 18f)
                close()
                moveTo(15.5f, 4f)
                lineTo(17.5f, 4f)
                lineTo(17.5f, 15f)
                lineTo(15.5f, 15f)
                close()
                moveTo(17.5f, 4f)
                lineTo(21f, 6.5f)
                lineTo(17.5f, 8f)
                close()
                moveTo(11.5f, 16.5f)
                arcTo(3f, 2.2f, 0f, false, true, 17.5f, 16.5f)
                arcTo(3f, 2.2f, 0f, false, true, 11.5f, 16.5f)
                close()
            }
        }.build()
    }

    /** Añadir a playlist: líneas + signo más. */
    private val solidPlaylistAdd: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("PlaylistAdd", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(3f, 6f)
                lineTo(13f, 6f)
                lineTo(13f, 8f)
                lineTo(3f, 8f)
                close()
                moveTo(3f, 11f)
                lineTo(13f, 11f)
                lineTo(13f, 13f)
                lineTo(3f, 13f)
                close()
                moveTo(3f, 16f)
                lineTo(9f, 16f)
                lineTo(9f, 18f)
                lineTo(3f, 18f)
                close()
                moveTo(16f, 11f)
                lineTo(18f, 11f)
                lineTo(18f, 21f)
                lineTo(16f, 21f)
                close()
                moveTo(12f, 15f)
                lineTo(22f, 15f)
                lineTo(22f, 17f)
                lineTo(12f, 17f)
                close()
            }
        }.build()
    }

    /** Papelera (eliminar). */
    private val solidTrash: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Trash", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10f, 3.5f)
            lineTo(14f, 3.5f)
            lineTo(14f, 6f)
            lineTo(10f, 6f)
            close()
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            lineTo(20f, 8f)
            lineTo(4f, 8f)
            close()
            moveTo(6f, 8f)
            lineTo(18f, 8f)
            lineTo(17f, 20.5f)
            lineTo(7f, 20.5f)
            close()
        }
    }.build()
    }

    /** Cronómetro (temporizador de suspensión). */
    private val solidTimer: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Timer", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(10.5f, 2.5f)
            lineTo(13.5f, 2.5f)
            lineTo(13.5f, 4.5f)
            lineTo(10.5f, 4.5f)
            close()
        }
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 4.5f)
            lineTo(12f, 6.5f)
            moveTo(5f, 13.5f)
            arcTo(7f, 7f, 0f, false, true, 19f, 13.5f)
            arcTo(7f, 7f, 0f, false, true, 5f, 13.5f)
            close()
            moveTo(12f, 13.5f)
            lineTo(15.5f, 10f)
        }
    }.build()
    }

    /** Velocímetro (velocidad de reproducción). */
    private val solidGauge: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Gauge", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(4f, 15f)
            arcTo(8f, 8f, 0f, false, true, 20f, 15f)
            moveTo(12f, 15f)
            lineTo(16f, 9f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(10.5f, 15f)
            arcTo(1.5f, 1.5f, 0f, false, true, 13.5f, 15f)
            arcTo(1.5f, 1.5f, 0f, false, true, 10.5f, 15f)
            close()
        }
    }.build()
    }

    /** Controles deslizantes (ecualizador). */
    private val solidTune: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Tune", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(4f, 6f)
            lineTo(20f, 6f)
            moveTo(4f, 12f)
            lineTo(20f, 12f)
            moveTo(4f, 18f)
            lineTo(20f, 18f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.7f, 6f)
            arcTo(2.3f, 2.3f, 0f, false, true, 11.3f, 6f)
            arcTo(2.3f, 2.3f, 0f, false, true, 6.7f, 6f)
            close()
            moveTo(12.7f, 12f)
            arcTo(2.3f, 2.3f, 0f, false, true, 17.3f, 12f)
            arcTo(2.3f, 2.3f, 0f, false, true, 12.7f, 12f)
            close()
            moveTo(4.7f, 18f)
            arcTo(2.3f, 2.3f, 0f, false, true, 9.3f, 18f)
            arcTo(2.3f, 2.3f, 0f, false, true, 4.7f, 18f)
            close()
        }
    }.build()
    }

    /** Imagen (cambiar portada). */
    private val solidImage: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Image", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 5f)
            lineTo(21f, 5f)
            lineTo(21f, 19f)
            lineTo(3f, 19f)
            close()
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.7f, 9.5f)
            arcTo(1.8f, 1.8f, 0f, false, true, 10.3f, 9.5f)
            arcTo(1.8f, 1.8f, 0f, false, true, 6.7f, 9.5f)
            close()
            moveTo(3f, 18f)
            lineTo(9f, 11f)
            lineTo(13f, 15f)
            lineTo(16f, 12f)
            lineTo(21f, 17f)
            lineTo(21f, 19f)
            lineTo(3f, 19f)
            close()
        }
    }.build()
    }

    /** Lápiz (editar información). */
    private val solidPencil: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Pencil", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(3f, 17.25f)
            lineTo(3f, 21f)
            lineTo(6.75f, 21f)
            lineTo(18.5f, 9.25f)
            lineTo(14.75f, 5.5f)
            close()
        }
    }.build()
    }

    /** Nota musical. */
    private val solidMusicNote: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("MusicNote", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(5.3f, 18f)
                arcTo(3.2f, 2.4f, 0f, false, true, 11.7f, 18f)
                arcTo(3.2f, 2.4f, 0f, false, true, 5.3f, 18f)
                close()
                moveTo(11.2f, 4f)
                lineTo(13.2f, 4f)
                lineTo(13.2f, 18f)
                lineTo(11.2f, 18f)
                close()
                moveTo(13.2f, 4f)
                curveTo(17f, 4.5f, 19f, 7f, 18f, 10f)
                lineTo(16.5f, 9f)
                curveTo(16.8f, 7f, 15.5f, 5.8f, 13.2f, 5.5f)
                close()
            }
        }.build()
    }

    /** Corazón lleno (favorita). */
    private val solidFavorite: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Favorite", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(12f, 21.35f)
                lineTo(10.55f, 20.03f)
                curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
                curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
                curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f)
                curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
                curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
                curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
                lineTo(12f, 21.35f)
                close()
            }
        }.build()
    }

    /** Corazón vacío (no favorita). */
    private val solidFavoriteBorder: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("FavoriteBorder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(12f, 21.35f)
                lineTo(10.55f, 20.03f)
                curveTo(5.4f, 15.36f, 2f, 12.28f, 2f, 8.5f)
                curveTo(2f, 5.42f, 4.42f, 3f, 7.5f, 3f)
                curveTo(9.24f, 3f, 10.91f, 3.81f, 12f, 5.09f)
                curveTo(13.09f, 3.81f, 14.76f, 3f, 16.5f, 3f)
                curveTo(19.58f, 3f, 22f, 5.42f, 22f, 8.5f)
                curveTo(22f, 12.28f, 18.6f, 15.36f, 13.45f, 20.04f)
                lineTo(12f, 21.35f)
                close()
            }
        }.build()
    }

    /** Compartir: tres nodos unidos. */
    private val solidShare: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Share", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(8.2f, 10.8f)
            lineTo(15.8f, 7.2f)
            moveTo(8.2f, 13.2f)
            lineTo(15.8f, 16.8f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(3.6f, 12f)
            arcTo(2.4f, 2.4f, 0f, false, true, 8.4f, 12f)
            arcTo(2.4f, 2.4f, 0f, false, true, 3.6f, 12f)
            close()
            moveTo(15.6f, 6f)
            arcTo(2.4f, 2.4f, 0f, false, true, 20.4f, 6f)
            arcTo(2.4f, 2.4f, 0f, false, true, 15.6f, 6f)
            close()
            moveTo(15.6f, 18f)
            arcTo(2.4f, 2.4f, 0f, false, true, 20.4f, 18f)
            arcTo(2.4f, 2.4f, 0f, false, true, 15.6f, 18f)
            close()
        }
    }.build()
    }

    /** Círculo con menos (quitar de la cola). */
    private val solidMinusCircle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("MinusCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round
            ) {
                moveTo(3.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, false, true, 20.5f, 12f)
                arcTo(8.5f, 8.5f, 0f, false, true, 3.5f, 12f)
                close()
                moveTo(7.5f, 12f)
                lineTo(16.5f, 12f)
            }
        }.build()
    }

    /** Repetir (dos flechas en circuito). */
    private val solidRepeat: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Repeat", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(17f, 1f)
            lineTo(21f, 5f)
            lineTo(17f, 9f)
            moveTo(3f, 11f)
            lineTo(3f, 9f)
            arcTo(4f, 4f, 0f, false, true, 7f, 5f)
            lineTo(21f, 5f)
            moveTo(7f, 23f)
            lineTo(3f, 19f)
            lineTo(7f, 15f)
            moveTo(21f, 13f)
            lineTo(21f, 15f)
            arcTo(4f, 4f, 0f, false, true, 17f, 19f)
            lineTo(3f, 19f)
        }
    }.build()
    }

    /** Repetir una (circuito + "1" en el centro). */
    private val solidRepeatOne: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("RepeatOne", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 1f)
                lineTo(21f, 5f)
                lineTo(17f, 9f)
                moveTo(3f, 11f)
                lineTo(3f, 9f)
                arcTo(4f, 4f, 0f, false, true, 7f, 5f)
                lineTo(21f, 5f)
                moveTo(7f, 23f)
                lineTo(3f, 19f)
                lineTo(7f, 15f)
                moveTo(21f, 13f)
                lineTo(21f, 15f)
                arcTo(4f, 4f, 0f, false, true, 17f, 19f)
                lineTo(3f, 19f)
                moveTo(10.5f, 10.5f)
                lineTo(12.5f, 8.5f)
                lineTo(12.5f, 16f)
            }
        }.build()
    }

    /** Aleatorio (flechas cruzadas). */
    private val solidShuffle: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Shuffle", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(16f, 3f)
            lineTo(21f, 3f)
            lineTo(21f, 8f)
            moveTo(4f, 20f)
            lineTo(21f, 3f)
            moveTo(21f, 16f)
            lineTo(21f, 21f)
            lineTo(16f, 21f)
            moveTo(15f, 15f)
            lineTo(21f, 21f)
            moveTo(4f, 4f)
            lineTo(9f, 9f)
        }
    }.build()
    }

    /** Flecha hacia abajo (cerrar el Now Playing). */
    private val solidChevronDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 9f)
                lineTo(12f, 15f)
                lineTo(18f, 9f)
            }
        }.build()
    }

    /** Flecha hacia arriba en V (contraer el reproductor). */
    private val solidChevronUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ChevronUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 15f)
                lineTo(12f, 9f)
                lineTo(18f, 15f)
            }
        }.build()
    }

    /** Flecha hacia arriba (subir en la cola). */
    private val solidArrowUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("ArrowUp", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 19f)
            lineTo(12f, 5f)
            moveTo(5f, 12f)
            lineTo(12f, 5f)
            lineTo(19f, 12f)
        }
    }.build()
    }

    /** Flecha hacia abajo (bajar en la cola). */
    private val solidArrowDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ArrowDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
                moveTo(19f, 12f)
                lineTo(12f, 19f)
                lineTo(5f, 12f)
            }
        }.build()
    }

    /** Reloj (agregadas recientemente). */
    private val solidClock: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Clock", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, false, true, 20.5f, 12f)
            arcTo(8.5f, 8.5f, 0f, false, true, 3.5f, 12f)
            close()
            moveTo(12f, 7f)
            lineTo(12f, 12f)
            lineTo(15.5f, 14f)
        }
    }.build()
    }

    /** Barras (Estadísticas). */
    private val solidBarChart: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("BarChart", 24.dp, 24.dp, 24f, 24f).apply {
            path(fill = SolidColor(Color.Black)) {
                moveTo(4f, 20f)
                lineTo(7f, 20f)
                lineTo(7f, 12f)
                lineTo(4f, 12f)
                close()
                moveTo(10.5f, 20f)
                lineTo(13.5f, 20f)
                lineTo(13.5f, 5f)
                lineTo(10.5f, 5f)
                close()
                moveTo(17f, 20f)
                lineTo(20f, 20f)
                lineTo(20f, 9f)
                lineTo(17f, 9f)
                close()
            }
        }.build()
    }

    private val solidPlus: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Plus", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(12f, 5f)
            lineTo(12f, 19f)
            moveTo(5f, 12f)
            lineTo(19f, 12f)
        }
    }.build()
    }

    /** Dos hojas solapadas (copiar el código de la sala). */
    private val solidCopy: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(9f, 8f)
            lineTo(20f, 8f)
            lineTo(20f, 20f)
            lineTo(9f, 20f)
            close()
            moveTo(16f, 8f)
            lineTo(16f, 4f)
            lineTo(5f, 4f)
            lineTo(5f, 15f)
            lineTo(9f, 15f)
        }
    }.build()
    }

    /** Código QR (invitar/escanear en Jam local): tres
     *  esquinas de posicionamiento y puntos, mismo trazo. */
    private val solidQrCode: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("QrCode", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 4f)
            lineTo(10f, 4f)
            lineTo(10f, 10f)
            lineTo(4f, 10f)
            close()
            moveTo(14f, 4f)
            lineTo(20f, 4f)
            lineTo(20f, 10f)
            lineTo(14f, 10f)
            close()
            moveTo(4f, 14f)
            lineTo(10f, 14f)
            lineTo(10f, 20f)
            lineTo(4f, 20f)
            close()
            moveTo(14f, 14f)
            lineTo(17f, 14f)
            moveTo(20f, 14f)
            lineTo(20f, 17f)
            moveTo(14f, 20f)
            lineTo(17f, 20f)
            moveTo(20f, 20f)
            lineTo(20f, 20f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(6.2f, 6.2f)
            lineTo(7.8f, 6.2f)
            lineTo(7.8f, 7.8f)
            lineTo(6.2f, 7.8f)
            close()
            moveTo(16.2f, 6.2f)
            lineTo(17.8f, 6.2f)
            lineTo(17.8f, 7.8f)
            lineTo(16.2f, 7.8f)
            close()
            moveTo(6.2f, 16.2f)
            lineTo(7.8f, 16.2f)
            lineTo(7.8f, 17.8f)
            lineTo(6.2f, 17.8f)
            close()
        }
    }.build()
    }

    /** Avión de papel (enviar en el chat). */
    private val solidSend: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Send", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(21f, 3f)
            lineTo(10.5f, 13.5f)
            moveTo(21f, 3f)
            lineTo(14f, 21f)
            lineTo(10.5f, 13.5f)
            lineTo(3f, 10f)
            close()
        }
    }.build()
    }

    /** Dos personas (modo colaborativo, gente en la sala). */
    private val solidPeople: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("People", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(5.8f, 8f)
            arcTo(3.2f, 3.2f, 0f, false, true, 12.2f, 8f)
            arcTo(3.2f, 3.2f, 0f, false, true, 5.8f, 8f)
            close()
            moveTo(3f, 19.5f)
            curveTo(3f, 15.8f, 5.6f, 14f, 9f, 14f)
            curveTo(12.4f, 14f, 15f, 15.8f, 15f, 19.5f)
            moveTo(14.8f, 9f)
            arcTo(2.4f, 2.4f, 0f, false, true, 19.6f, 9f)
            arcTo(2.4f, 2.4f, 0f, false, true, 14.8f, 9f)
            close()
            moveTo(16.8f, 14.3f)
            curveTo(19.2f, 14.5f, 21f, 16.2f, 21f, 19.5f)
        }
    }.build()
    }

    /** Puerta con flecha saliendo (Salir de la sala). */
    private val solidExit: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Exit", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(14f, 4f)
            lineTo(5f, 4f)
            lineTo(5f, 20f)
            lineTo(14f, 20f)
            moveTo(10f, 12f)
            lineTo(21f, 12f)
            moveTo(17.5f, 8f)
            lineTo(21f, 12f)
            lineTo(17.5f, 16f)
        }
    }.build()
    }

    /** Asa de arrastre (=) para reordenar la cola Jam. */
    private val solidDragHandle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("DragHandle", 24.dp, 24.dp, 24f, 24f)
            .apply {
                path(
                    fill = SolidColor(Color.Transparent),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 2f,
                    strokeLineCap = StrokeCap.Round
                ) {
                    moveTo(6f, 9.5f)
                    lineTo(18f, 9.5f)
                    moveTo(6f, 14.5f)
                    lineTo(18f, 14.5f)
                }
            }.build()
    }

    /** Flecha curva de respuesta (responder en el chat). */
    private val solidReply: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Reply", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 1.8f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 5f)
                lineTo(4f, 11f)
                lineTo(10f, 17f)
                moveTo(4f, 11f)
                lineTo(14.5f, 11f)
                curveTo(18f, 11f, 20f, 13.6f, 20f, 17.5f)
            }
        }.build()
    }

    /** Corona (modo solo anfitrión). */
    private val solidCrown: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("Crown", 24.dp, 24.dp, 24f, 24f).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.8f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(4f, 17.5f)
            lineTo(3f, 8f)
            lineTo(8.5f, 12f)
            lineTo(12f, 5f)
            lineTo(15.5f, 12f)
            lineTo(21f, 8f)
            lineTo(20f, 17.5f)
            close()
            moveTo(5f, 20.5f)
            lineTo(19f, 20.5f)
        }
    }.build()
    }

    private val solidFastForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("FastForward", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(4f, 5f)
            lineTo(12f, 12f)
            lineTo(4f, 19f)
            close()
            moveTo(12f, 5f)
            lineTo(20f, 12f)
            lineTo(12f, 19f)
            close()
        }
    }.build()
    }

    private val solidFastRewind: ImageVector by lazy(LazyThreadSafetyMode.NONE) { ImageVector.Builder("FastRewind", 24.dp, 24.dp, 24f, 24f).apply {
        path(fill = SolidColor(Color.Black)) {
            moveTo(20f, 5f)
            lineTo(12f, 12f)
            lineTo(20f, 19f)
            close()
            moveTo(12f, 5f)
            lineTo(4f, 12f)
            lineTo(12f, 19f)
            close()
        }
    }.build()
    }

    val Play: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPlay
        else LucideIcons.Play

    val Pause: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPause
        else LucideIcons.Pause

    val SkipPrevious: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidSkipPrevious
        else LucideIcons.SkipBack

    val SkipNext: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidSkipNext
        else LucideIcons.SkipForward

    val VolumeUp: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidVolumeUp
        else LucideIcons.Volume2

    val VolumeOff: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidVolumeOff
        else LucideIcons.VolumeX

    val MoreVert: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidMoreVert
        else LucideIcons.EllipsisVertical

    val Close: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidClose
        else LucideIcons.X

    val Check: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidCheck
        else LucideIcons.Check

    val Search: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidSearch
        else LucideIcons.Search

    val Download: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidDownload
        else LucideIcons.Download

    val ArrowBack: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidArrowBack
        else LucideIcons.ArrowLeft

    val Heart: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidHeart
        else LucideIcons.Heart

    val HeartOutline: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidHeartOutline
        else LucideIcons.Heart

    val QueueMusic: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidQueueMusic
        else LucideIcons.ListMusic

    val PlaylistAdd: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPlaylistAdd
        else LucideIcons.ListPlus

    val Trash: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidTrash
        else LucideIcons.Trash2

    val Timer: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidTimer
        else LucideIcons.Timer

    val Gauge: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidGauge
        else LucideIcons.Gauge

    val Tune: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidTune
        else LucideIcons.SlidersHorizontal

    val Image: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidImage
        else LucideIcons.Image

    val Pencil: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPencil
        else LucideIcons.Pencil

    val MusicNote: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidMusicNote
        else LucideIcons.Music

    val Favorite: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidFavorite
        else LucideIcons.HeartFilled

    val FavoriteBorder: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidFavoriteBorder
        else LucideIcons.Heart

    val Share: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidShare
        else LucideIcons.Share2

    val MinusCircle: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidMinusCircle
        else LucideIcons.CircleMinus

    val Repeat: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidRepeat
        else LucideIcons.Repeat

    val RepeatOne: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidRepeatOne
        else LucideIcons.Repeat1

    val Shuffle: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidShuffle
        else LucideIcons.Shuffle

    val ChevronDown: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidChevronDown
        else LucideIcons.ChevronDown

    val ChevronUp: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidChevronUp
        else LucideIcons.ChevronUp

    val ArrowUp: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidArrowUp
        else LucideIcons.ArrowUp

    val ArrowDown: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidArrowDown
        else LucideIcons.ArrowDown

    val Clock: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidClock
        else LucideIcons.Clock

    val BarChart: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidBarChart
        else LucideIcons.ChartColumn

    val Plus: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPlus
        else LucideIcons.Plus

    val Copy: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidCopy
        else LucideIcons.Copy

    val QrCode: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidQrCode
        else LucideIcons.QrCode

    val Send: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidSend
        else LucideIcons.Send

    val People: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidPeople
        else LucideIcons.Users

    val Exit: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidExit
        else LucideIcons.LogOut

    val DragHandle: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidDragHandle
        else LucideIcons.GripHorizontal

    val Reply: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidReply
        else LucideIcons.Reply

    val Crown: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidCrown
        else LucideIcons.Crown

    val FastForward: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidFastForward
        else LucideIcons.FastForward

    val FastRewind: ImageVector
        get() = if (AuralIconStyleState.current == AuralIconStyle.LUCIDE) solidFastRewind
        else LucideIcons.Rewind
}
