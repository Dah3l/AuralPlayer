// Iconos Lucide (lucide-static 1.94.0, licencia ISC: ver
// THIRD_PARTY_NOTICES.md). Vectores 24x24, trazo 2 redondeado,
// generados desde los SVG oficiales sin redibujar. El tinte
// lo pone el llamador con AuralIcon(tint = ...). El transporte
// principal sigue sólido propio en AuralIcons.
package com.aural.player.shared

// Vectores cacheados con lazy SIN sincronización: solo se
// construyen y leen en el hilo de UI (composición), y el
// lazy sincronizado por defecto metía un chequeo con lock
// en cada lectura de icono de cada recomposición. Solo se
// construye el icono que se pide del set activo; los sets
// no elegidos ni se cargan.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object LucideIcons {

    private val lucideAlarmClock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("AlarmClock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 13f)
                arcTo(8f, 8f, 0f, false, true, 20f, 13f)
                arcTo(8f, 8f, 0f, false, true, 4f, 13f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                lineTo(12f, 13f)
                lineTo(14f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3f)
                lineTo(2f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 6f)
                lineTo(19f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.38f, 18.7f)
                lineTo(4f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.64f, 18.67f)
                lineTo(20f, 21f)
            }
        }.build()
    }

    private val lucideArrowLeft: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ArrowLeft", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f)
                lineTo(5f, 12f)
                lineTo(12f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                lineTo(5f, 12f)
            }
        }.build()
    }

    private val lucideArrowUpDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ArrowUpDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16f)
                lineTo(17f, 20f)
                lineTo(13f, 16f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 20f)
                lineTo(17f, 4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 8f)
                lineTo(7f, 4f)
                lineTo(11f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 4f)
                lineTo(7f, 20f)
            }
        }.build()
    }

    private val lucideAudioLines: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("AudioLines", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 10f)
                lineTo(2f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 6f)
                lineTo(6f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 3f)
                lineTo(10f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 8f)
                lineTo(14f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 5f)
                lineTo(18f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 10f)
                lineTo(22f, 13f)
            }
        }.build()
    }

    private val lucideBatteryMedium: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("BatteryMedium", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 14f)
                lineTo(10f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 14f)
                lineTo(22f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 14f)
                lineTo(6f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 6f)
                lineTo(16f, 6f)
                arcTo(2f, 2f, 0f, false, true, 18f, 8f)
                lineTo(18f, 16f)
                arcTo(2f, 2f, 0f, false, true, 16f, 18f)
                lineTo(4f, 18f)
                arcTo(2f, 2f, 0f, false, true, 2f, 16f)
                lineTo(2f, 8f)
                arcTo(2f, 2f, 0f, false, true, 4f, 6f)
                close()
            }
        }.build()
    }

    private val lucideBell: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Bell", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.268f, 21f)
                arcTo(2f, 2f, 0f, false, false, 13.732f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.262f, 15.326f)
                arcTo(1f, 1f, 0f, false, false, 4f, 17f)
                lineTo(20f, 17f)
                arcTo(1f, 1f, 0f, false, false, 20.74f, 15.327f)
                curveTo(19.41f, 13.956f, 18f, 12.499f, 18f, 8f)
                arcTo(6f, 6f, 0f, false, false, 6f, 8f)
                curveTo(6f, 12.499f, 4.589f, 13.956f, 3.262f, 15.326f)
            }
        }.build()
    }

    private val lucideBookOpen: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("BookOpen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.001f, 19f)
                arcTo(2f, 2f, 0f, false, false, 22f, 17f)
                lineTo(22f, 5f)
                arcTo(2f, 2f, 0f, false, false, 20.001f, 3f)
                lineTo(16f, 3.002f)
                arcTo(5f, 5f, 0f, false, false, 12f, 5f)
                arcTo(5f, 5f, 0f, false, false, 8f, 3f)
                lineTo(4f, 3f)
                arcTo(2f, 2f, 0f, false, false, 2f, 5f)
                lineTo(2f, 17f)
                arcTo(2f, 2f, 0f, false, false, 3.999f, 19f)
                lineTo(8f, 19f)
                arcTo(5f, 5f, 0f, false, true, 12f, 21f)
                arcTo(5f, 5f, 0f, false, true, 16f, 19f)
                close()
            }
        }.build()
    }

    private val lucideBookmark: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Bookmark", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 3f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f)
                lineTo(19f, 20f)
                arcTo(1f, 1f, 0f, false, true, 17.504f, 20.868f)
                lineTo(12.992f, 18.29f)
                arcTo(2f, 2f, 0f, false, false, 11.008f, 18.29f)
                lineTo(6.496f, 20.868f)
                arcTo(1f, 1f, 0f, false, true, 5f, 20f)
                lineTo(5f, 5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f)
                close()
            }
        }.build()
    }

    private val lucideBrush: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Brush", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 10f)
                lineTo(14f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 21f)
                arcTo(3.5f, 3.5f, 0f, true, false, 3f, 17.5f)
                arcTo(2.62f, 2.62f, 0f, false, true, 2.292f, 19.292f)
                arcTo(1f, 1f, 0f, false, false, 3f, 21f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.969f, 17.031f)
                lineTo(21.378f, 5.624f)
                arcTo(1f, 1f, 0f, false, false, 18.376f, 2.622f)
                lineTo(6.967f, 14.031f)
            }
        }.build()
    }

    private val lucideCamera: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Camera", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.997f, 4f)
                arcTo(2f, 2f, 0f, false, true, 15.757f, 5.05f)
                lineTo(16.243f, 5.95f)
                arcTo(2f, 2f, 0f, false, false, 18.003f, 7f)
                lineTo(20f, 7f)
                arcTo(2f, 2f, 0f, false, true, 22f, 9f)
                lineTo(22f, 18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20f)
                lineTo(4f, 20f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                lineTo(2f, 9f)
                arcTo(2f, 2f, 0f, false, true, 4f, 7f)
                lineTo(5.997f, 7f)
                arcTo(2f, 2f, 0f, false, false, 7.756f, 5.952f)
                lineTo(8.245f, 5.048f)
                arcTo(2f, 2f, 0f, false, true, 10.004f, 4f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 13f)
                arcTo(3f, 3f, 0f, false, true, 15f, 13f)
                arcTo(3f, 3f, 0f, false, true, 9f, 13f)
                close()
            }
        }.build()
    }

    private val lucideChartColumn: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ChartColumn", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(3f, 19f)
                arcTo(2f, 2f, 0f, false, false, 5f, 21f)
                lineTo(21f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 17f)
                lineTo(18f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 17f)
                lineTo(13f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 17f)
                lineTo(8f, 14f)
            }
        }.build()
    }

    private val lucideCheck: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 6f)
                lineTo(9f, 17f)
                lineTo(4f, 12f)
            }
        }.build()
    }

    private val lucideChevronDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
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

    private val lucideChevronRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f)
                lineTo(15f, 12f)
                lineTo(9f, 6f)
            }
        }.build()
    }

    private val lucideChevronUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ChevronUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 15f)
                lineTo(12f, 9f)
                lineTo(6f, 15f)
            }
        }.build()
    }

    private val lucideCircleCheck: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("CircleCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                arcTo(10f, 10f, 0f, false, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 9f)
                lineTo(10.5f, 14.5f)
                lineTo(8f, 12f)
            }
        }.build()
    }

    private val lucideCircleMinus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("CircleMinus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                arcTo(10f, 10f, 0f, false, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 12f)
                lineTo(16f, 12f)
            }
        }.build()
    }

    private val lucideClapperboard: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Clapperboard", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.296f, 3.464f)
                lineTo(15.316f, 7.42f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.2f, 6f)
                lineTo(3f, 11f)
                lineTo(2.1f, 8.6f)
                curveTo(1.8f, 7.5f, 2.4f, 6.4f, 3.4f, 6.1f)
                lineTo(16.9f, 2.1f)
                curveTo(18f, 1.8f, 19.1f, 2.4f, 19.4f, 3.4f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 11f)
                lineTo(21f, 11f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.18f, 5.276f)
                lineTo(9.28f, 9.175f)
            }
        }.build()
    }

    private val lucideClock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Clock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                arcTo(10f, 10f, 0f, false, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6f)
                lineTo(12f, 12f)
                lineTo(16f, 14f)
            }
        }.build()
    }

    private val lucideCloudDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("CloudDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                lineTo(12f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 16.748f)
                arcTo(7f, 7f, 0f, true, true, 15.71f, 9f)
                lineTo(17.5f, 9f)
                arcTo(4.5f, 4.5f, 0f, false, true, 19f, 17.742f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 18f)
                lineTo(12f, 21f)
                lineTo(15f, 18f)
            }
        }.build()
    }

    private val lucideCode: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Code", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 18f)
                lineTo(22f, 12f)
                lineTo(16f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 6f)
                lineTo(2f, 12f)
                lineTo(8f, 18f)
            }
        }.build()
    }

    private val lucideCopy: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Copy", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 8f)
                lineTo(20f, 8f)
                arcTo(2f, 2f, 0f, false, true, 22f, 10f)
                lineTo(22f, 20f)
                arcTo(2f, 2f, 0f, false, true, 20f, 22f)
                lineTo(10f, 22f)
                arcTo(2f, 2f, 0f, false, true, 8f, 20f)
                lineTo(8f, 10f)
                arcTo(2f, 2f, 0f, false, true, 10f, 8f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 16f)
                curveTo(2.9f, 16f, 2f, 15.1f, 2f, 14f)
                lineTo(2f, 4f)
                curveTo(2f, 2.9f, 2.9f, 2f, 4f, 2f)
                lineTo(14f, 2f)
                curveTo(15.1f, 2f, 16f, 2.9f, 16f, 4f)
            }
        }.build()
    }

    private val lucideDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Download", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f)
                lineTo(12f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 10f)
                lineTo(12f, 15f)
                lineTo(17f, 10f)
            }
        }.build()
    }

    private val lucideEllipsisVertical: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("EllipsisVertical", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 12f)
                arcTo(1f, 1f, 0f, false, true, 13f, 12f)
                arcTo(1f, 1f, 0f, false, true, 11f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 5f)
                arcTo(1f, 1f, 0f, false, true, 13f, 5f)
                arcTo(1f, 1f, 0f, false, true, 11f, 5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 19f)
                arcTo(1f, 1f, 0f, false, true, 13f, 19f)
                arcTo(1f, 1f, 0f, false, true, 11f, 19f)
                close()
            }
        }.build()
    }

    private val lucideEyeOff: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("EyeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.733f, 5.076f)
                arcTo(10.744f, 10.744f, 0f, false, true, 21.938f, 11.651f)
                arcTo(1f, 1f, 0f, false, true, 21.938f, 12.347f)
                arcTo(10.8f, 10.8f, 0f, false, true, 20.494f, 14.837f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.084f, 14.158f)
                arcTo(3f, 3f, 0f, false, true, 9.842f, 9.916f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.479f, 17.499f)
                arcTo(10.75f, 10.75f, 0f, false, true, 2.062f, 12.348f)
                arcTo(1f, 1f, 0f, false, true, 2.062f, 11.652f)
                arcTo(10.75f, 10.75f, 0f, false, true, 6.508f, 6.509f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 2f)
                lineTo(22f, 22f)
            }
        }.build()
    }

    private val lucideFileText: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("FileText", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 22f)
                arcTo(2f, 2f, 0f, false, true, 4f, 20f)
                lineTo(4f, 4f)
                arcTo(2f, 2f, 0f, false, true, 6f, 2f)
                lineTo(14f, 2f)
                arcTo(2.4f, 2.4f, 0f, false, true, 15.704f, 2.706f)
                lineTo(19.292f, 6.294f)
                arcTo(2.4f, 2.4f, 0f, false, true, 20f, 8f)
                lineTo(20f, 20f)
                arcTo(2f, 2f, 0f, false, true, 18f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 2f)
                lineTo(14f, 7f)
                arcTo(1f, 1f, 0f, false, false, 15f, 8f)
                lineTo(20f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 9f)
                lineTo(8f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 13f)
                lineTo(8f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 17f)
                lineTo(8f, 17f)
            }
        }.build()
    }

    private val lucideFolder: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Folder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 20f)
                arcTo(2f, 2f, 0f, false, false, 22f, 18f)
                lineTo(22f, 8f)
                arcTo(2f, 2f, 0f, false, false, 20f, 6f)
                lineTo(12.1f, 6f)
                arcTo(2f, 2f, 0f, false, true, 10.41f, 5.1f)
                lineTo(9.6f, 3.9f)
                arcTo(2f, 2f, 0f, false, false, 7.93f, 3f)
                lineTo(4f, 3f)
                arcTo(2f, 2f, 0f, false, false, 2f, 5f)
                lineTo(2f, 18f)
                arcTo(2f, 2f, 0f, false, false, 4f, 20f)
                close()
            }
        }.build()
    }

    private val lucideGauge: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Gauge", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 14f)
                lineTo(16f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.34f, 19f)
                arcTo(10f, 10f, 0f, true, true, 20.66f, 19f)
            }
        }.build()
    }

    private val lucideGlobe: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Globe", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                arcTo(10f, 10f, 0f, false, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                arcTo(14.5f, 14.5f, 0f, false, false, 12f, 22f)
                arcTo(14.5f, 14.5f, 0f, false, false, 12f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                lineTo(22f, 12f)
            }
        }.build()
    }

    private val lucideGripHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("GripHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 9f)
                arcTo(1f, 1f, 0f, false, true, 13f, 9f)
                arcTo(1f, 1f, 0f, false, true, 11f, 9f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 9f)
                arcTo(1f, 1f, 0f, false, true, 20f, 9f)
                arcTo(1f, 1f, 0f, false, true, 18f, 9f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 9f)
                arcTo(1f, 1f, 0f, false, true, 6f, 9f)
                arcTo(1f, 1f, 0f, false, true, 4f, 9f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 15f)
                arcTo(1f, 1f, 0f, false, true, 13f, 15f)
                arcTo(1f, 1f, 0f, false, true, 11f, 15f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 15f)
                arcTo(1f, 1f, 0f, false, true, 20f, 15f)
                arcTo(1f, 1f, 0f, false, true, 18f, 15f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 15f)
                arcTo(1f, 1f, 0f, false, true, 6f, 15f)
                arcTo(1f, 1f, 0f, false, true, 4f, 15f)
                close()
            }
        }.build()
    }

    private val lucideHardDriveDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("HardDriveDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 18f)
                lineTo(10.01f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(12f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 7f)
                lineTo(12f, 10f)
                lineTo(9f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 18f)
                lineTo(6.01f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 14f)
                lineTo(20f, 14f)
                arcTo(2f, 2f, 0f, false, true, 22f, 16f)
                lineTo(22f, 20f)
                arcTo(2f, 2f, 0f, false, true, 20f, 22f)
                lineTo(4f, 22f)
                arcTo(2f, 2f, 0f, false, true, 2f, 20f)
                lineTo(2f, 16f)
                arcTo(2f, 2f, 0f, false, true, 4f, 14f)
                close()
            }
        }.build()
    }

    private val lucideHeadphones: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Headphones", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 14f)
                lineTo(6f, 14f)
                arcTo(2f, 2f, 0f, false, true, 8f, 16f)
                lineTo(8f, 19f)
                arcTo(2f, 2f, 0f, false, true, 6f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 12f)
                arcTo(9f, 9f, 0f, false, true, 21f, 12f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(18f, 21f)
                arcTo(2f, 2f, 0f, false, true, 16f, 19f)
                lineTo(16f, 16f)
                arcTo(2f, 2f, 0f, false, true, 18f, 14f)
                lineTo(21f, 14f)
            }
        }.build()
    }

    private val lucideHeart: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Heart", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, false, true, 11.591f, 5.824f)
                arcTo(0.56f, 0.56f, 0f, false, false, 12.409f, 5.824f)
                arcTo(5.49f, 5.49f, 0f, false, true, 22f, 9.5f)
                curveTo(22f, 11.79f, 20.5f, 13.5f, 19f, 15f)
                lineTo(13.508f, 20.313f)
                arcTo(2f, 2f, 0f, false, true, 10.508f, 20.332f)
                lineTo(5f, 15f)
                curveTo(3.5f, 13.5f, 2f, 11.8f, 2f, 9.5f)
            }
        }.build()
    }

    private val lucideHistory: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("History", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, true, false, 12f, 3f)
                arcTo(9.75f, 9.75f, 0f, false, false, 5.26f, 5.74f)
                lineTo(3f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 3f)
                lineTo(3f, 8f)
                lineTo(8f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7f)
                lineTo(12f, 12f)
                lineTo(16f, 14f)
            }
        }.build()
    }

    private val lucideImage: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Image", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3f)
                lineTo(19f, 3f)
                arcTo(2f, 2f, 0f, false, true, 21f, 5f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 9f)
                arcTo(2f, 2f, 0f, false, true, 11f, 9f)
                arcTo(2f, 2f, 0f, false, true, 7f, 9f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                lineTo(17.914f, 11.914f)
                arcTo(2f, 2f, 0f, false, false, 15.086f, 11.914f)
                lineTo(6f, 21f)
            }
        }.build()
    }

    private val lucideInfo: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Info", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, false, true, 22f, 12f)
                arcTo(10f, 10f, 0f, false, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 16f)
                lineTo(12f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8f)
                lineTo(12.01f, 8f)
            }
        }.build()
    }

    private val lucideLanguages: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Languages", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 8f)
                lineTo(11f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 14f)
                lineTo(10f, 8f)
                lineTo(12f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 5f)
                lineTo(14f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 2f)
                lineTo(8f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 22f)
                lineTo(17f, 12f)
                lineTo(12f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 18f)
                lineTo(20f, 18f)
            }
        }.build()
    }

    private val lucideLeaf: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Leaf", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 20f)
                arcTo(10f, 10f, 0f, false, false, 21f, 10f)
                arcTo(25.9f, 25.9f, 0f, false, false, 19.96f, 2.719f)
                arcTo(1f, 1f, 0f, false, false, 18.205f, 2.394f)
                curveTo(15.833f, 5.5f, 13f, 5.5f, 9.8f, 6.1f)
                arcTo(7f, 7f, 0f, false, false, 11f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 21f)
                arcTo(5f, 5f, 0f, false, true, 4.911f, 16.456f)
                curveTo(7.613f, 15.212f, 8.351f, 15.24f, 11f, 13f)
            }
        }.build()
    }

    private val lucideLink: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Link", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 6f)
                lineTo(12.5f, 4.5f)
                arcTo(5f, 5f, 0f, false, true, 20.915f, 8.01f)
                arcTo(5f, 5f, 0f, false, true, 19.5f, 11.5f)
                lineTo(18f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 18f)
                lineTo(11.5f, 19.5f)
                arcTo(5f, 5f, 0f, false, true, 3.085f, 15.99f)
                arcTo(5f, 5f, 0f, false, true, 4.5f, 12.5f)
                lineTo(6f, 11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 15f)
                lineTo(15f, 9f)
            }
        }.build()
    }

    private val lucideListMusic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ListMusic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 5f)
                lineTo(3f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 12f)
                lineTo(3f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 19f)
                lineTo(3f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16f)
                lineTo(21f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 16f)
                arcTo(3f, 3f, 0f, false, true, 21f, 16f)
                arcTo(3f, 3f, 0f, false, true, 15f, 16f)
                close()
            }
        }.build()
    }

    private val lucideListPlus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ListPlus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 5f)
                lineTo(3f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 12f)
                lineTo(3f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 19f)
                lineTo(3f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 9f)
                lineTo(18f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                lineTo(15f, 12f)
            }
        }.build()
    }

    private val lucideLock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Lock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 11f)
                lineTo(19f, 11f)
                arcTo(2f, 2f, 0f, false, true, 21f, 13f)
                lineTo(21f, 20f)
                arcTo(2f, 2f, 0f, false, true, 19f, 22f)
                lineTo(5f, 22f)
                arcTo(2f, 2f, 0f, false, true, 3f, 20f)
                lineTo(3f, 13f)
                arcTo(2f, 2f, 0f, false, true, 5f, 11f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 11f)
                lineTo(7f, 7f)
                arcTo(5f, 5f, 0f, false, true, 17f, 7f)
                lineTo(17f, 11f)
            }
        }.build()
    }

    private val lucideMail: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Mail", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 7f)
                lineTo(13.009f, 12.727f)
                arcTo(2f, 2f, 0f, false, true, 11f, 12.727f)
                lineTo(2f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 4f)
                lineTo(20f, 4f)
                arcTo(2f, 2f, 0f, false, true, 22f, 6f)
                lineTo(22f, 18f)
                arcTo(2f, 2f, 0f, false, true, 20f, 20f)
                lineTo(4f, 20f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                lineTo(2f, 6f)
                arcTo(2f, 2f, 0f, false, true, 4f, 4f)
                close()
            }
        }.build()
    }

    private val lucideMessageCircle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("MessageCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2.992f, 16.342f)
                arcTo(2f, 2f, 0f, false, true, 3.086f, 17.509f)
                lineTo(2.021f, 20.799f)
                arcTo(1f, 1f, 0f, false, false, 3.257f, 21.967f)
                lineTo(6.67f, 20.969f)
                arcTo(2f, 2f, 0f, false, true, 7.769f, 21.061f)
                arcTo(10f, 10f, 0f, true, false, 2.992f, 16.342f)
            }
        }.build()
    }

    private val lucideMic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Mic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f)
                lineTo(12f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 10f)
                lineTo(19f, 12f)
                arcTo(7f, 7f, 0f, false, true, 5f, 12f)
                lineTo(5f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(12f, 2f)
                arcTo(3f, 3f, 0f, false, true, 15f, 5f)
                lineTo(15f, 12f)
                arcTo(3f, 3f, 0f, false, true, 12f, 15f)
                lineTo(12f, 15f)
                arcTo(3f, 3f, 0f, false, true, 9f, 12f)
                lineTo(9f, 5f)
                arcTo(3f, 3f, 0f, false, true, 12f, 2f)
                close()
            }
        }.build()
    }

    private val lucideMusic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Music", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16f)
                lineTo(21f, 3f)
                arcTo(1f, 1f, 0f, false, false, 19.72f, 2.04f)
                lineTo(9.72f, 4.957f)
                arcTo(1f, 1f, 0f, false, false, 9f, 5.917f)
                lineTo(9f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 16f)
                arcTo(3f, 3f, 0f, false, true, 21f, 16f)
                arcTo(3f, 3f, 0f, false, true, 15f, 16f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 19f)
                arcTo(3f, 3f, 0f, false, true, 9f, 19f)
                arcTo(3f, 3f, 0f, false, true, 3f, 19f)
                close()
            }
        }.build()
    }

    private val lucidePalette: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Palette", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                arcTo(1f, 1f, 0f, false, true, 12f, 2f)
                arcTo(10f, 9f, 0f, false, true, 22f, 11f)
                arcTo(5f, 5f, 0f, false, true, 17f, 16f)
                lineTo(14.75f, 16f)
                arcTo(1.75f, 1.75f, 0f, false, false, 13.35f, 18.8f)
                lineTo(13.65f, 19.2f)
                arcTo(1.75f, 1.75f, 0f, false, true, 12.25f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 6.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 14f, 6.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 13f, 6.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 10.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 18f, 10.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 17f, 10.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 12.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 7f, 12.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 6f, 12.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 9f, 7.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 8f, 7.5f)
                close()
            }
        }.build()
    }

    private val lucidePencil: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Pencil", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21.174f, 6.812f)
                arcTo(1f, 1f, 0f, false, false, 17.188f, 2.825f)
                lineTo(3.842f, 16.174f)
                arcTo(2f, 2f, 0f, false, false, 3.342f, 17.004f)
                lineTo(2.021f, 21.356f)
                arcTo(0.5f, 0.5f, 0f, false, false, 2.644f, 21.978f)
                lineTo(6.997f, 20.658f)
                arcTo(2f, 2f, 0f, false, false, 7.827f, 20.161f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f)
                lineTo(19f, 9f)
            }
        }.build()
    }

    private val lucidePlus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Plus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                lineTo(19f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
            }
        }.build()
    }

    private val lucideRadio: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Radio", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.247f, 7.761f)
                arcTo(6f, 6f, 0f, false, true, 16.247f, 16.239f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.075f, 4.933f)
                arcTo(10f, 10f, 0f, false, true, 19.075f, 19.067f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.925f, 19.067f)
                arcTo(10f, 10f, 0f, false, true, 4.925f, 4.933f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.753f, 16.239f)
                arcTo(6f, 6f, 0f, false, true, 7.753f, 7.761f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 12f)
                arcTo(2f, 2f, 0f, false, true, 14f, 12f)
                arcTo(2f, 2f, 0f, false, true, 10f, 12f)
                close()
            }
        }.build()
    }

    private val lucideRefreshCw: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("RefreshCw", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                arcTo(9f, 9f, 0f, false, true, 12f, 3f)
                arcTo(9.75f, 9.75f, 0f, false, true, 18.74f, 5.74f)
                lineTo(21f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 3f)
                lineTo(21f, 8f)
                lineTo(16f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                arcTo(9f, 9f, 0f, false, true, 12f, 21f)
                arcTo(9.75f, 9.75f, 0f, false, true, 5.26f, 18.26f)
                lineTo(3f, 16f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 16f)
                lineTo(3f, 16f)
                lineTo(3f, 21f)
            }
        }.build()
    }

    private val lucideRepeat: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Repeat", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 2f)
                lineTo(21f, 6f)
                lineTo(17f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 11f)
                lineTo(3f, 10f)
                arcTo(4f, 4f, 0f, false, true, 7f, 6f)
                lineTo(21f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 22f)
                lineTo(3f, 18f)
                lineTo(7f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 13f)
                lineTo(21f, 14f)
                arcTo(4f, 4f, 0f, false, true, 17f, 18f)
                lineTo(3f, 18f)
            }
        }.build()
    }

    private val lucideRepeat1: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Repeat1", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 2f)
                lineTo(21f, 6f)
                lineTo(17f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 11f)
                lineTo(3f, 10f)
                arcTo(4f, 4f, 0f, false, true, 7f, 6f)
                lineTo(21f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 22f)
                lineTo(3f, 18f)
                lineTo(7f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 13f)
                lineTo(21f, 14f)
                arcTo(4f, 4f, 0f, false, true, 17f, 18f)
                lineTo(3f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 10f)
                lineTo(12f, 10f)
                lineTo(12f, 14f)
            }
        }.build()
    }

    private val lucideSearch: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 21f)
                lineTo(16.66f, 16.66f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 11f)
                arcTo(8f, 8f, 0f, false, true, 19f, 11f)
                arcTo(8f, 8f, 0f, false, true, 3f, 11f)
                close()
            }
        }.build()
    }

    private val lucideSettings: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.671f, 4.136f)
                arcTo(2.34f, 2.34f, 0f, false, true, 14.33f, 4.136f)
                arcTo(2.34f, 2.34f, 0f, false, false, 17.649f, 6.051f)
                arcTo(2.34f, 2.34f, 0f, false, true, 19.979f, 10.084f)
                arcTo(2.34f, 2.34f, 0f, false, false, 19.979f, 13.915f)
                arcTo(2.34f, 2.34f, 0f, false, true, 17.649f, 17.948f)
                arcTo(2.34f, 2.34f, 0f, false, false, 14.33f, 19.863f)
                arcTo(2.34f, 2.34f, 0f, false, true, 9.671f, 19.863f)
                arcTo(2.34f, 2.34f, 0f, false, false, 6.351f, 17.948f)
                arcTo(2.34f, 2.34f, 0f, false, true, 4.021f, 13.915f)
                arcTo(2.34f, 2.34f, 0f, false, false, 4.021f, 10.084f)
                arcTo(2.34f, 2.34f, 0f, false, true, 6.35f, 6.051f)
                arcTo(2.34f, 2.34f, 0f, false, false, 9.669f, 4.136f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 12f)
                arcTo(3f, 3f, 0f, false, true, 15f, 12f)
                arcTo(3f, 3f, 0f, false, true, 9f, 12f)
                close()
            }
        }.build()
    }

    private val lucideShare2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Share2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 5f)
                arcTo(3f, 3f, 0f, false, true, 21f, 5f)
                arcTo(3f, 3f, 0f, false, true, 15f, 5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                arcTo(3f, 3f, 0f, false, true, 9f, 12f)
                arcTo(3f, 3f, 0f, false, true, 3f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 19f)
                arcTo(3f, 3f, 0f, false, true, 21f, 19f)
                arcTo(3f, 3f, 0f, false, true, 15f, 19f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.59f, 13.51f)
                lineTo(15.42f, 17.49f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.41f, 6.51f)
                lineTo(8.59f, 10.49f)
            }
        }.build()
    }

    private val lucideShuffle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Shuffle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 14f)
                lineTo(22f, 18f)
                lineTo(18f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 2f)
                lineTo(22f, 6f)
                lineTo(18f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 18f)
                lineTo(3.973f, 18f)
                arcTo(4f, 4f, 0f, false, false, 7.273f, 16.3f)
                lineTo(12.727f, 7.7f)
                arcTo(4f, 4f, 0f, false, true, 16.027f, 6f)
                lineTo(22f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 6f)
                lineTo(3.972f, 6f)
                arcTo(4f, 4f, 0f, false, true, 7.572f, 8.2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 18f)
                lineTo(15.959f, 18f)
                arcTo(4f, 4f, 0f, false, true, 12.659f, 16.2f)
                lineTo(12.3f, 15.75f)
            }
        }.build()
    }

    private val lucideSlidersHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SlidersHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 5f)
                lineTo(3f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f)
                lineTo(3f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3f)
                lineTo(14f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 17f)
                lineTo(16f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                lineTo(12f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 19f)
                lineTo(16f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 5f)
                lineTo(14f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 10f)
                lineTo(8f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 12f)
                lineTo(3f, 12f)
            }
        }.build()
    }

    private val lucideSmartphone: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Smartphone", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 2f)
                lineTo(16f, 2f)
                arcTo(2f, 2f, 0f, false, true, 18f, 4f)
                lineTo(18f, 20f)
                arcTo(2f, 2f, 0f, false, true, 16f, 22f)
                lineTo(8f, 22f)
                arcTo(2f, 2f, 0f, false, true, 6f, 20f)
                lineTo(6f, 4f)
                arcTo(2f, 2f, 0f, false, true, 8f, 2f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 18f)
                lineTo(12.01f, 18f)
            }
        }.build()
    }

    private val lucideSquareArrowOutUpRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SquareArrowOutUpRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 13f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                lineTo(11f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 3f)
                lineTo(12f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 3f)
                lineTo(21f, 3f)
                lineTo(21f, 9f)
            }
        }.build()
    }

    private val lucideSquareDashed: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SquareDashed", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 3f)
                arcTo(2f, 2f, 0f, false, false, 3f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 3f)
                arcTo(2f, 2f, 0f, false, true, 21f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 3f)
                lineTo(10f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 21f)
                lineTo(10f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 3f)
                lineTo(15f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 21f)
                lineTo(15f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 9f)
                lineTo(3f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 9f)
                lineTo(21f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 14f)
                lineTo(3f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 14f)
                lineTo(21f, 15f)
            }
        }.build()
    }

    private val lucideStar: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Star", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.525f, 2.295f)
                arcTo(0.53f, 0.53f, 0f, false, true, 12.475f, 2.295f)
                lineTo(14.785f, 6.974f)
                arcTo(2.12f, 2.12f, 0f, false, false, 16.38f, 8.134f)
                lineTo(21.546f, 8.89f)
                arcTo(0.53f, 0.53f, 0f, false, true, 21.84f, 9.794f)
                lineTo(18.104f, 13.432f)
                arcTo(2.12f, 2.12f, 0f, false, false, 17.493f, 15.31f)
                lineTo(18.375f, 20.45f)
                arcTo(0.53f, 0.53f, 0f, false, true, 17.604f, 21.01f)
                lineTo(12.986f, 18.582f)
                arcTo(2.12f, 2.12f, 0f, false, false, 11.013f, 18.582f)
                lineTo(6.396f, 21.01f)
                arcTo(0.53f, 0.53f, 0f, false, true, 5.626f, 20.45f)
                lineTo(6.507f, 15.311f)
                arcTo(2.12f, 2.12f, 0f, false, false, 5.896f, 13.432f)
                lineTo(2.16f, 9.795f)
                arcTo(0.53f, 0.53f, 0f, false, true, 2.454f, 8.889f)
                lineTo(7.619f, 8.134f)
                arcTo(2.12f, 2.12f, 0f, false, false, 9.216f, 6.974f)
                close()
            }
        }.build()
    }

    private val lucideTimer: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Timer", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 2f)
                lineTo(14f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 14f)
                lineTo(15f, 11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 14f)
                arcTo(8f, 8f, 0f, false, true, 20f, 14f)
                arcTo(8f, 8f, 0f, false, true, 4f, 14f)
                close()
            }
        }.build()
    }

    private val lucideTrash2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Trash2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 11f)
                lineTo(10f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 11f)
                lineTo(14f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 6f)
                lineTo(19f, 20f)
                arcTo(2f, 2f, 0f, false, true, 17f, 22f)
                lineTo(7f, 22f)
                arcTo(2f, 2f, 0f, false, true, 5f, 20f)
                lineTo(5f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 6f)
                lineTo(21f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 6f)
                lineTo(8f, 4f)
                arcTo(2f, 2f, 0f, false, true, 10f, 2f)
                lineTo(14f, 2f)
                arcTo(2f, 2f, 0f, false, true, 16f, 4f)
                lineTo(16f, 6f)
            }
        }.build()
    }

    private val lucideType: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Type", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 7f)
                lineTo(4f, 5f)
                arcTo(1f, 1f, 0f, false, true, 5f, 4f)
                lineTo(19f, 4f)
                arcTo(1f, 1f, 0f, false, true, 20f, 5f)
                lineTo(20f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 20f)
                lineTo(15f, 20f)
            }
        }.build()
    }

    private val lucideUpload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Upload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(12f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 8f)
                lineTo(12f, 3f)
                lineTo(7f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 15f)
                lineTo(21f, 19f)
                arcTo(2f, 2f, 0f, false, true, 19f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 15f)
            }
        }.build()
    }

    private val lucideUser: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("User", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 21f)
                lineTo(19f, 19f)
                arcTo(4f, 4f, 0f, false, false, 15f, 15f)
                lineTo(9f, 15f)
                arcTo(4f, 4f, 0f, false, false, 5f, 19f)
                lineTo(5f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7f)
                arcTo(4f, 4f, 0f, false, true, 16f, 7f)
                arcTo(4f, 4f, 0f, false, true, 8f, 7f)
                close()
            }
        }.build()
    }

    private val lucideUsers: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Users", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 21f)
                lineTo(16f, 19f)
                arcTo(4f, 4f, 0f, false, false, 12f, 15f)
                lineTo(6f, 15f)
                arcTo(4f, 4f, 0f, false, false, 2f, 19f)
                lineTo(2f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 3.128f)
                arcTo(4f, 4f, 0f, false, true, 16f, 10.872f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 21f)
                lineTo(22f, 19f)
                arcTo(4f, 4f, 0f, false, false, 19f, 15.13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 7f)
                arcTo(4f, 4f, 0f, false, true, 13f, 7f)
                arcTo(4f, 4f, 0f, false, true, 5f, 7f)
                close()
            }
        }.build()
    }

    private val lucideWifi: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Wifi", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                lineTo(12.01f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 8.82f)
                arcTo(15f, 15f, 0f, false, true, 22f, 8.82f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12.859f)
                arcTo(10f, 10f, 0f, false, true, 19f, 12.859f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 16.429f)
                arcTo(5f, 5f, 0f, false, true, 15.5f, 16.429f)
            }
        }.build()
    }

    private val lucideX: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("X", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 6f)
                lineTo(6f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 6f)
                lineTo(18f, 18f)
            }
        }.build()
    }

    private val lucideZap: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Zap", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.914f, 4f)
                arcTo(1.5f, 1.5f, 0f, false, false, 13.44f, 2.439f)
                lineTo(4.44f, 11.439f)
                arcTo(1.5f, 1.5f, 0f, false, false, 5.5f, 14f)
                lineTo(9.502f, 14f)
                arcTo(0.5f, 0.5f, 0f, false, true, 9.973f, 14.666f)
                lineTo(8.086f, 20f)
                arcTo(1.5f, 1.5f, 0f, false, false, 10.561f, 21.56f)
                lineTo(19.561f, 12.56f)
                arcTo(1.5f, 1.5f, 0f, false, false, 18.5f, 10f)
                lineTo(14.503f, 10f)
                arcTo(0.5f, 0.5f, 0f, false, true, 14.031f, 9.333f)
                close()
            }
        }.build()
    }

    private val lucideHeartFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("HeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 9.5f)
                arcTo(5.5f, 5.5f, 0f, false, true, 11.591f, 5.824f)
                arcTo(0.56f, 0.56f, 0f, false, false, 12.409f, 5.824f)
                arcTo(5.49f, 5.49f, 0f, false, true, 22f, 9.5f)
                curveTo(22f, 11.79f, 20.5f, 13.5f, 19f, 15f)
                lineTo(13.508f, 20.313f)
                arcTo(2f, 2f, 0f, false, true, 10.508f, 20.332f)
                lineTo(5f, 15f)
                curveTo(3.5f, 13.5f, 2f, 11.8f, 2f, 9.5f)
            }
        }.build()
    }

    private val lucideBookmarkFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("BookmarkFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Black),
                stroke = SolidColor(Color.Black),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 3f)
                arcTo(2f, 2f, 0f, false, true, 19f, 5f)
                lineTo(19f, 20f)
                arcTo(1f, 1f, 0f, false, true, 17.504f, 20.868f)
                lineTo(12.992f, 18.29f)
                arcTo(2f, 2f, 0f, false, false, 11.008f, 18.29f)
                lineTo(6.496f, 20.868f)
                arcTo(1f, 1f, 0f, false, true, 5f, 20f)
                lineTo(5f, 5f)
                arcTo(2f, 2f, 0f, false, true, 7f, 3f)
                close()
            }
        }.build()
    }

    // Estilo activo: cada getter devuelve el vector del
    // estilo elegido en Apariencia (ver IconStyle.kt).

    val AlarmClock: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideAlarmClock
            AuralIconStyle.PIXELART -> PixelartIcons.AlarmClock
            AuralIconStyle.SOLAR -> SolarIcons.AlarmClock
            AuralIconStyle.STICKER -> StickerIcons.AlarmClock
        }

    val ArrowLeft: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideArrowLeft
            AuralIconStyle.PIXELART -> PixelartIcons.ArrowLeft
            AuralIconStyle.SOLAR -> SolarIcons.ArrowLeft
            AuralIconStyle.STICKER -> StickerIcons.ArrowLeft
        }

    val ArrowUpDown: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideArrowUpDown
            AuralIconStyle.PIXELART -> PixelartIcons.ArrowUpDown
            AuralIconStyle.SOLAR -> SolarIcons.ArrowUpDown
            AuralIconStyle.STICKER -> StickerIcons.ArrowUpDown
        }

    val AudioLines: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideAudioLines
            AuralIconStyle.PIXELART -> PixelartIcons.AudioLines
            AuralIconStyle.SOLAR -> SolarIcons.AudioLines
            AuralIconStyle.STICKER -> StickerIcons.AudioLines
        }

    val BatteryMedium: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBatteryMedium
            AuralIconStyle.PIXELART -> PixelartIcons.BatteryMedium
            AuralIconStyle.SOLAR -> SolarIcons.BatteryMedium
            AuralIconStyle.STICKER -> StickerIcons.BatteryMedium
        }

    val Bell: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBell
            AuralIconStyle.PIXELART -> PixelartIcons.Bell
            AuralIconStyle.SOLAR -> SolarIcons.Bell
            AuralIconStyle.STICKER -> StickerIcons.Bell
        }

    val BookOpen: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBookOpen
            AuralIconStyle.PIXELART -> PixelartIcons.BookOpen
            AuralIconStyle.SOLAR -> SolarIcons.BookOpen
            AuralIconStyle.STICKER -> StickerIcons.BookOpen
        }

    val Bookmark: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBookmark
            AuralIconStyle.PIXELART -> PixelartIcons.Bookmark
            AuralIconStyle.SOLAR -> SolarIcons.Bookmark
            AuralIconStyle.STICKER -> StickerIcons.Bookmark
        }

    val Brush: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBrush
            AuralIconStyle.PIXELART -> PixelartIcons.Brush
            AuralIconStyle.SOLAR -> SolarIcons.Brush
            AuralIconStyle.STICKER -> StickerIcons.Brush
        }

    val Camera: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCamera
            AuralIconStyle.PIXELART -> PixelartIcons.Camera
            AuralIconStyle.SOLAR -> SolarIcons.Camera
            AuralIconStyle.STICKER -> StickerIcons.Camera
        }

    val ChartColumn: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideChartColumn
            AuralIconStyle.PIXELART -> PixelartIcons.ChartColumn
            AuralIconStyle.SOLAR -> SolarIcons.ChartColumn
            AuralIconStyle.STICKER -> StickerIcons.ChartColumn
        }

    val Check: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCheck
            AuralIconStyle.PIXELART -> PixelartIcons.Check
            AuralIconStyle.SOLAR -> SolarIcons.Check
            AuralIconStyle.STICKER -> StickerIcons.Check
        }

    val ChevronDown: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideChevronDown
            AuralIconStyle.PIXELART -> PixelartIcons.ChevronDown
            AuralIconStyle.SOLAR -> SolarIcons.ChevronDown
            AuralIconStyle.STICKER -> StickerIcons.ChevronDown
        }

    val ChevronRight: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideChevronRight
            AuralIconStyle.PIXELART -> PixelartIcons.ChevronRight
            AuralIconStyle.SOLAR -> SolarIcons.ChevronRight
            AuralIconStyle.STICKER -> StickerIcons.ChevronRight
        }

    val ChevronUp: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideChevronUp
            AuralIconStyle.PIXELART -> PixelartIcons.ChevronUp
            AuralIconStyle.SOLAR -> SolarIcons.ChevronUp
            AuralIconStyle.STICKER -> StickerIcons.ChevronUp
        }

    val CircleCheck: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCircleCheck
            AuralIconStyle.PIXELART -> PixelartIcons.CircleCheck
            AuralIconStyle.SOLAR -> SolarIcons.CircleCheck
            AuralIconStyle.STICKER -> StickerIcons.CircleCheck
        }

    val CircleMinus: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCircleMinus
            AuralIconStyle.PIXELART -> PixelartIcons.CircleMinus
            AuralIconStyle.SOLAR -> SolarIcons.CircleMinus
            AuralIconStyle.STICKER -> StickerIcons.CircleMinus
        }

    val Clapperboard: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideClapperboard
            AuralIconStyle.PIXELART -> PixelartIcons.Clapperboard
            AuralIconStyle.SOLAR -> SolarIcons.Clapperboard
            AuralIconStyle.STICKER -> StickerIcons.Clapperboard
        }

    val Clock: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideClock
            AuralIconStyle.PIXELART -> PixelartIcons.Clock
            AuralIconStyle.SOLAR -> SolarIcons.Clock
            AuralIconStyle.STICKER -> StickerIcons.Clock
        }

    val CloudDownload: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCloudDownload
            AuralIconStyle.PIXELART -> PixelartIcons.CloudDownload
            AuralIconStyle.SOLAR -> SolarIcons.CloudDownload
            AuralIconStyle.STICKER -> StickerIcons.CloudDownload
        }

    val Code: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCode
            AuralIconStyle.PIXELART -> PixelartIcons.Code
            AuralIconStyle.SOLAR -> SolarIcons.Code
            AuralIconStyle.STICKER -> StickerIcons.Code
        }

    val Copy: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCopy
            AuralIconStyle.PIXELART -> PixelartIcons.Copy
            AuralIconStyle.SOLAR -> SolarIcons.Copy
            AuralIconStyle.STICKER -> StickerIcons.Copy
        }

    val Download: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideDownload
            AuralIconStyle.PIXELART -> PixelartIcons.Download
            AuralIconStyle.SOLAR -> SolarIcons.Download
            AuralIconStyle.STICKER -> StickerIcons.Download
        }

    val EllipsisVertical: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideEllipsisVertical
            AuralIconStyle.PIXELART -> PixelartIcons.EllipsisVertical
            AuralIconStyle.SOLAR -> SolarIcons.EllipsisVertical
            AuralIconStyle.STICKER -> StickerIcons.EllipsisVertical
        }

    val EyeOff: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideEyeOff
            AuralIconStyle.PIXELART -> PixelartIcons.EyeOff
            AuralIconStyle.SOLAR -> SolarIcons.EyeOff
            AuralIconStyle.STICKER -> StickerIcons.EyeOff
        }

    val FileText: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideFileText
            AuralIconStyle.PIXELART -> PixelartIcons.FileText
            AuralIconStyle.SOLAR -> SolarIcons.FileText
            AuralIconStyle.STICKER -> StickerIcons.FileText
        }

    val Folder: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideFolder
            AuralIconStyle.PIXELART -> PixelartIcons.Folder
            AuralIconStyle.SOLAR -> SolarIcons.Folder
            AuralIconStyle.STICKER -> StickerIcons.Folder
        }

    val Gauge: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideGauge
            AuralIconStyle.PIXELART -> PixelartIcons.Gauge
            AuralIconStyle.SOLAR -> SolarIcons.Gauge
            AuralIconStyle.STICKER -> StickerIcons.Gauge
        }

    val Globe: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideGlobe
            AuralIconStyle.PIXELART -> PixelartIcons.Globe
            AuralIconStyle.SOLAR -> SolarIcons.Globe
            AuralIconStyle.STICKER -> StickerIcons.Globe
        }

    val GripHorizontal: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideGripHorizontal
            AuralIconStyle.PIXELART -> PixelartIcons.GripHorizontal
            AuralIconStyle.SOLAR -> SolarIcons.GripHorizontal
            AuralIconStyle.STICKER -> StickerIcons.GripHorizontal
        }

    val HardDriveDownload: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideHardDriveDownload
            AuralIconStyle.PIXELART -> PixelartIcons.HardDriveDownload
            AuralIconStyle.SOLAR -> SolarIcons.HardDriveDownload
            AuralIconStyle.STICKER -> StickerIcons.HardDriveDownload
        }

    val Headphones: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideHeadphones
            AuralIconStyle.PIXELART -> PixelartIcons.Headphones
            AuralIconStyle.SOLAR -> SolarIcons.Headphones
            AuralIconStyle.STICKER -> StickerIcons.Headphones
        }

    /** Muestra fija Lucide para el selector de estilo en PC. */
    val HeartPreview: ImageVector get() = lucideHeart

    val Heart: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideHeart
            AuralIconStyle.PIXELART -> PixelartIcons.Heart
            AuralIconStyle.SOLAR -> SolarIcons.Heart
            AuralIconStyle.STICKER -> StickerIcons.Heart
        }

    val History: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideHistory
            AuralIconStyle.PIXELART -> PixelartIcons.History
            AuralIconStyle.SOLAR -> SolarIcons.History
            AuralIconStyle.STICKER -> StickerIcons.History
        }

    val Image: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideImage
            AuralIconStyle.PIXELART -> PixelartIcons.Image
            AuralIconStyle.SOLAR -> SolarIcons.Image
            AuralIconStyle.STICKER -> StickerIcons.Image
        }

    val Info: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideInfo
            AuralIconStyle.PIXELART -> PixelartIcons.Info
            AuralIconStyle.SOLAR -> SolarIcons.Info
            AuralIconStyle.STICKER -> StickerIcons.Info
        }

    val Languages: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideLanguages
            AuralIconStyle.PIXELART -> PixelartIcons.Languages
            AuralIconStyle.SOLAR -> SolarIcons.Languages
            AuralIconStyle.STICKER -> StickerIcons.Languages
        }

    val Leaf: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideLeaf
            AuralIconStyle.PIXELART -> PixelartIcons.Leaf
            AuralIconStyle.SOLAR -> SolarIcons.Leaf
            AuralIconStyle.STICKER -> StickerIcons.Leaf
        }

    val Link: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideLink
            AuralIconStyle.PIXELART -> PixelartIcons.Link
            AuralIconStyle.SOLAR -> SolarIcons.Link
            AuralIconStyle.STICKER -> StickerIcons.Link
        }

    val ListMusic: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideListMusic
            AuralIconStyle.PIXELART -> PixelartIcons.ListMusic
            AuralIconStyle.SOLAR -> SolarIcons.ListMusic
            AuralIconStyle.STICKER -> StickerIcons.ListMusic
        }

    val ListPlus: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideListPlus
            AuralIconStyle.PIXELART -> PixelartIcons.ListPlus
            AuralIconStyle.SOLAR -> SolarIcons.ListPlus
            AuralIconStyle.STICKER -> StickerIcons.ListPlus
        }

    val Lock: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideLock
            AuralIconStyle.PIXELART -> PixelartIcons.Lock
            AuralIconStyle.SOLAR -> SolarIcons.Lock
            AuralIconStyle.STICKER -> StickerIcons.Lock
        }

    val Mail: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideMail
            AuralIconStyle.PIXELART -> PixelartIcons.Mail
            AuralIconStyle.SOLAR -> SolarIcons.Mail
            AuralIconStyle.STICKER -> StickerIcons.Mail
        }

    val MessageCircle: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideMessageCircle
            AuralIconStyle.PIXELART -> PixelartIcons.MessageCircle
            AuralIconStyle.SOLAR -> SolarIcons.MessageCircle
            AuralIconStyle.STICKER -> StickerIcons.MessageCircle
        }

    val Mic: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideMic
            AuralIconStyle.PIXELART -> PixelartIcons.Mic
            AuralIconStyle.SOLAR -> SolarIcons.Mic
            AuralIconStyle.STICKER -> StickerIcons.Mic
        }

    val Music: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideMusic
            AuralIconStyle.PIXELART -> PixelartIcons.Music
            AuralIconStyle.SOLAR -> SolarIcons.Music
            AuralIconStyle.STICKER -> StickerIcons.Music
        }

    val Palette: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucidePalette
            AuralIconStyle.PIXELART -> PixelartIcons.Palette
            AuralIconStyle.SOLAR -> SolarIcons.Palette
            AuralIconStyle.STICKER -> StickerIcons.Palette
        }

    val Pencil: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucidePencil
            AuralIconStyle.PIXELART -> PixelartIcons.Pencil
            AuralIconStyle.SOLAR -> SolarIcons.Pencil
            AuralIconStyle.STICKER -> StickerIcons.Pencil
        }

    val Plus: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucidePlus
            AuralIconStyle.PIXELART -> PixelartIcons.Plus
            AuralIconStyle.SOLAR -> SolarIcons.Plus
            AuralIconStyle.STICKER -> StickerIcons.Plus
        }

    val Radio: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideRadio
            AuralIconStyle.PIXELART -> PixelartIcons.Radio
            AuralIconStyle.SOLAR -> SolarIcons.Radio
            AuralIconStyle.STICKER -> StickerIcons.Radio
        }

    val RefreshCw: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideRefreshCw
            AuralIconStyle.PIXELART -> PixelartIcons.RefreshCw
            AuralIconStyle.SOLAR -> SolarIcons.RefreshCw
            AuralIconStyle.STICKER -> StickerIcons.RefreshCw
        }

    val Repeat: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideRepeat
            AuralIconStyle.PIXELART -> PixelartIcons.Repeat
            AuralIconStyle.SOLAR -> SolarIcons.Repeat
            AuralIconStyle.STICKER -> StickerIcons.Repeat
        }

    val Repeat1: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideRepeat1
            AuralIconStyle.PIXELART -> PixelartIcons.Repeat1
            AuralIconStyle.SOLAR -> SolarIcons.Repeat1
            AuralIconStyle.STICKER -> StickerIcons.Repeat1
        }

    val Search: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSearch
            AuralIconStyle.PIXELART -> PixelartIcons.Search
            AuralIconStyle.SOLAR -> SolarIcons.Search
            AuralIconStyle.STICKER -> StickerIcons.Search
        }

    val Settings: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSettings
            AuralIconStyle.PIXELART -> PixelartIcons.Settings
            AuralIconStyle.SOLAR -> SolarIcons.Settings
            AuralIconStyle.STICKER -> StickerIcons.Settings
        }

    val Share2: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideShare2
            AuralIconStyle.PIXELART -> PixelartIcons.Share2
            AuralIconStyle.SOLAR -> SolarIcons.Share2
            AuralIconStyle.STICKER -> StickerIcons.Share2
        }

    val Shuffle: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideShuffle
            AuralIconStyle.PIXELART -> PixelartIcons.Shuffle
            AuralIconStyle.SOLAR -> SolarIcons.Shuffle
            AuralIconStyle.STICKER -> StickerIcons.Shuffle
        }

    val SlidersHorizontal: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSlidersHorizontal
            AuralIconStyle.PIXELART -> PixelartIcons.SlidersHorizontal
            AuralIconStyle.SOLAR -> SolarIcons.SlidersHorizontal
            AuralIconStyle.STICKER -> StickerIcons.SlidersHorizontal
        }

    val Smartphone: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSmartphone
            AuralIconStyle.PIXELART -> PixelartIcons.Smartphone
            AuralIconStyle.SOLAR -> SolarIcons.Smartphone
            AuralIconStyle.STICKER -> StickerIcons.Smartphone
        }

    val SquareArrowOutUpRight: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSquareArrowOutUpRight
            AuralIconStyle.PIXELART -> PixelartIcons.SquareArrowOutUpRight
            AuralIconStyle.SOLAR -> SolarIcons.SquareArrowOutUpRight
            AuralIconStyle.STICKER -> StickerIcons.SquareArrowOutUpRight
        }

    val SquareDashed: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSquareDashed
            AuralIconStyle.PIXELART -> PixelartIcons.SquareDashed
            AuralIconStyle.SOLAR -> SolarIcons.SquareDashed
            AuralIconStyle.STICKER -> StickerIcons.SquareDashed
        }

    val Star: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideStar
            AuralIconStyle.PIXELART -> PixelartIcons.Star
            AuralIconStyle.SOLAR -> SolarIcons.Star
            AuralIconStyle.STICKER -> StickerIcons.Star
        }

    val Timer: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideTimer
            AuralIconStyle.PIXELART -> PixelartIcons.Timer
            AuralIconStyle.SOLAR -> SolarIcons.Timer
            AuralIconStyle.STICKER -> StickerIcons.Timer
        }

    val Trash2: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideTrash2
            AuralIconStyle.PIXELART -> PixelartIcons.Trash2
            AuralIconStyle.SOLAR -> SolarIcons.Trash2
            AuralIconStyle.STICKER -> StickerIcons.Trash2
        }

    val Type: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideType
            AuralIconStyle.PIXELART -> PixelartIcons.Type
            AuralIconStyle.SOLAR -> SolarIcons.Type
            AuralIconStyle.STICKER -> StickerIcons.Type
        }

    val Upload: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideUpload
            AuralIconStyle.PIXELART -> PixelartIcons.Upload
            AuralIconStyle.SOLAR -> SolarIcons.Upload
            AuralIconStyle.STICKER -> StickerIcons.Upload
        }

    val User: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideUser
            AuralIconStyle.PIXELART -> PixelartIcons.User
            AuralIconStyle.SOLAR -> SolarIcons.User
            AuralIconStyle.STICKER -> StickerIcons.User
        }

    val Users: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideUsers
            AuralIconStyle.PIXELART -> PixelartIcons.Users
            AuralIconStyle.SOLAR -> SolarIcons.Users
            AuralIconStyle.STICKER -> StickerIcons.Users
        }

    val Wifi: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideWifi
            AuralIconStyle.PIXELART -> PixelartIcons.Wifi
            AuralIconStyle.SOLAR -> SolarIcons.Wifi
            AuralIconStyle.STICKER -> StickerIcons.Wifi
        }

    val X: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideX
            AuralIconStyle.PIXELART -> PixelartIcons.X
            AuralIconStyle.SOLAR -> SolarIcons.X
            AuralIconStyle.STICKER -> StickerIcons.X
        }

    val Zap: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideZap
            AuralIconStyle.PIXELART -> PixelartIcons.Zap
            AuralIconStyle.SOLAR -> SolarIcons.Zap
            AuralIconStyle.STICKER -> StickerIcons.Zap
        }

    val HeartFilled: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideHeartFilled
            AuralIconStyle.PIXELART -> PixelartIcons.HeartFilled
            AuralIconStyle.SOLAR -> SolarIcons.HeartFilled
            AuralIconStyle.STICKER -> StickerIcons.HeartFilled
        }

    val BookmarkFilled: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideBookmarkFilled
            AuralIconStyle.PIXELART -> PixelartIcons.BookmarkFilled
            AuralIconStyle.SOLAR -> SolarIcons.BookmarkFilled
            AuralIconStyle.STICKER -> StickerIcons.BookmarkFilled
        }

    private val lucidePlay: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 5f)
                arcTo(2f, 2f, 0f, false, true, 8.01f, 3.27f)
                lineTo(20f, 10.27f)
                arcTo(2f, 2f, 0f, false, true, 20.01f, 13.73f)
                lineTo(8.01f, 20.73f)
                arcTo(2f, 2f, 0f, false, true, 5f, 19f)
                close()
            }
        }.build()
    }

    val Play: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucidePlay
            AuralIconStyle.PIXELART -> PixelartIcons.Play
            AuralIconStyle.SOLAR -> SolarIcons.Play
            AuralIconStyle.STICKER -> StickerIcons.Play
        }

    private val lucidePause: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 3f)
                lineTo(18f, 3f)
                arcTo(1f, 1f, 0f, false, true, 19f, 4f)
                lineTo(19f, 20f)
                arcTo(1f, 1f, 0f, false, true, 18f, 21f)
                lineTo(15f, 21f)
                arcTo(1f, 1f, 0f, false, true, 14f, 20f)
                lineTo(14f, 4f)
                arcTo(1f, 1f, 0f, false, true, 15f, 3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 3f)
                lineTo(9f, 3f)
                arcTo(1f, 1f, 0f, false, true, 10f, 4f)
                lineTo(10f, 20f)
                arcTo(1f, 1f, 0f, false, true, 9f, 21f)
                lineTo(6f, 21f)
                arcTo(1f, 1f, 0f, false, true, 5f, 20f)
                lineTo(5f, 4f)
                arcTo(1f, 1f, 0f, false, true, 6f, 3f)
                close()
            }
        }.build()
    }

    val Pause: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucidePause
            AuralIconStyle.PIXELART -> PixelartIcons.Pause
            AuralIconStyle.SOLAR -> SolarIcons.Pause
            AuralIconStyle.STICKER -> StickerIcons.Pause
        }

    private val lucideSkipForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SkipForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 4f)
                lineTo(21f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.03f, 4.29f)
                arcTo(2f, 2f, 0f, false, false, 3f, 6f)
                lineTo(3f, 18f)
                arcTo(2f, 2f, 0f, false, false, 6.03f, 19.71f)
                lineTo(16.03f, 13.72f)
                arcTo(2f, 2f, 0f, false, false, 16.03f, 10.28f)
                close()
            }
        }.build()
    }

    val SkipForward: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSkipForward
            AuralIconStyle.PIXELART -> PixelartIcons.SkipForward
            AuralIconStyle.SOLAR -> SolarIcons.SkipForward
            AuralIconStyle.STICKER -> StickerIcons.SkipForward
        }

    private val lucideSkipBack: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("SkipBack", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.97f, 4.29f)
                arcTo(2f, 2f, 0f, false, true, 21f, 6f)
                lineTo(21f, 18f)
                arcTo(2f, 2f, 0f, false, true, 17.97f, 19.71f)
                lineTo(7.97f, 13.72f)
                arcTo(2f, 2f, 0f, false, true, 7.97f, 10.28f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 20f)
                lineTo(3f, 4f)
            }
        }.build()
    }

    val SkipBack: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSkipBack
            AuralIconStyle.PIXELART -> PixelartIcons.SkipBack
            AuralIconStyle.SOLAR -> SolarIcons.SkipBack
            AuralIconStyle.STICKER -> StickerIcons.SkipBack
        }

    private val lucideVolume2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Volume2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4.7f)
                arcTo(0.7f, 0.7f, 0f, false, false, 9.8f, 4.2f)
                lineTo(6.41f, 7.59f)
                arcTo(1.4f, 1.4f, 0f, false, true, 5.42f, 8f)
                lineTo(3f, 8f)
                arcTo(1f, 1f, 0f, false, false, 2f, 9f)
                lineTo(2f, 15f)
                arcTo(1f, 1f, 0f, false, false, 3f, 16f)
                lineTo(5.42f, 16f)
                arcTo(1.4f, 1.4f, 0f, false, true, 6.41f, 16.41f)
                lineTo(9.8f, 19.8f)
                arcTo(0.7f, 0.7f, 0f, false, false, 11f, 19.3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 9f)
                arcTo(5f, 5f, 0f, false, true, 16f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.36f, 18.36f)
                arcTo(9f, 9f, 0f, false, false, 19.36f, 5.64f)
            }
        }.build()
    }

    val Volume2: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideVolume2
            AuralIconStyle.PIXELART -> PixelartIcons.Volume2
            AuralIconStyle.SOLAR -> SolarIcons.Volume2
            AuralIconStyle.STICKER -> StickerIcons.Volume2
        }

    private val lucideVolumeX: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("VolumeX", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4.7f)
                arcTo(0.7f, 0.7f, 0f, false, false, 9.8f, 4.2f)
                lineTo(6.41f, 7.59f)
                arcTo(1.4f, 1.4f, 0f, false, true, 5.42f, 8f)
                lineTo(3f, 8f)
                arcTo(1f, 1f, 0f, false, false, 2f, 9f)
                lineTo(2f, 15f)
                arcTo(1f, 1f, 0f, false, false, 3f, 16f)
                lineTo(5.42f, 16f)
                arcTo(1.4f, 1.4f, 0f, false, true, 6.41f, 16.41f)
                lineTo(9.8f, 19.8f)
                arcTo(0.7f, 0.7f, 0f, false, false, 11f, 19.3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 14.5f)
                lineTo(21.5f, 9.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.5f, 9.5f)
                lineTo(21.5f, 14.5f)
            }
        }.build()
    }

    val VolumeX: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideVolumeX
            AuralIconStyle.PIXELART -> PixelartIcons.VolumeX
            AuralIconStyle.SOLAR -> SolarIcons.VolumeX
            AuralIconStyle.STICKER -> StickerIcons.VolumeX
        }

    private val lucideArrowUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ArrowUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                lineTo(12f, 5f)
                lineTo(19f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f)
                lineTo(12f, 5f)
            }
        }.build()
    }

    val ArrowUp: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideArrowUp
            AuralIconStyle.PIXELART -> PixelartIcons.ArrowUp
            AuralIconStyle.SOLAR -> SolarIcons.ArrowUp
            AuralIconStyle.STICKER -> StickerIcons.ArrowUp
        }

    private val lucideArrowDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("ArrowDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 5f)
                lineTo(12f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 12f)
                lineTo(12f, 19f)
                lineTo(5f, 12f)
            }
        }.build()
    }

    val ArrowDown: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideArrowDown
            AuralIconStyle.PIXELART -> PixelartIcons.ArrowDown
            AuralIconStyle.SOLAR -> SolarIcons.ArrowDown
            AuralIconStyle.STICKER -> StickerIcons.ArrowDown
        }

    private val lucideQrCode: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("QrCode", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 3f)
                lineTo(7f, 3f)
                arcTo(1f, 1f, 0f, false, true, 8f, 4f)
                lineTo(8f, 7f)
                arcTo(1f, 1f, 0f, false, true, 7f, 8f)
                lineTo(4f, 8f)
                arcTo(1f, 1f, 0f, false, true, 3f, 7f)
                lineTo(3f, 4f)
                arcTo(1f, 1f, 0f, false, true, 4f, 3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 3f)
                lineTo(20f, 3f)
                arcTo(1f, 1f, 0f, false, true, 21f, 4f)
                lineTo(21f, 7f)
                arcTo(1f, 1f, 0f, false, true, 20f, 8f)
                lineTo(17f, 8f)
                arcTo(1f, 1f, 0f, false, true, 16f, 7f)
                lineTo(16f, 4f)
                arcTo(1f, 1f, 0f, false, true, 17f, 3f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 16f)
                lineTo(7f, 16f)
                arcTo(1f, 1f, 0f, false, true, 8f, 17f)
                lineTo(8f, 20f)
                arcTo(1f, 1f, 0f, false, true, 7f, 21f)
                lineTo(4f, 21f)
                arcTo(1f, 1f, 0f, false, true, 3f, 20f)
                lineTo(3f, 17f)
                arcTo(1f, 1f, 0f, false, true, 4f, 16f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16f)
                lineTo(18f, 16f)
                arcTo(2f, 2f, 0f, false, false, 16f, 18f)
                lineTo(16f, 21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 21f)
                lineTo(21f, 21.01f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7f)
                lineTo(12f, 10f)
                arcTo(2f, 2f, 0f, false, true, 10f, 12f)
                lineTo(7f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                lineTo(3.01f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 3f)
                lineTo(12.01f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 16f)
                lineTo(12f, 16.01f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 12f)
                lineTo(17f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                lineTo(21f, 12.01f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 21f)
                lineTo(12f, 20f)
            }
        }.build()
    }

    val QrCode: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideQrCode
            AuralIconStyle.PIXELART -> PixelartIcons.QrCode
            AuralIconStyle.SOLAR -> SolarIcons.QrCode
            AuralIconStyle.STICKER -> StickerIcons.QrCode
        }

    private val lucideSend: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Send", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.03f, 15.76f)
                arcTo(3f, 3f, 0f, false, false, 8.23f, 13.96f)
                lineTo(2.52f, 11.88f)
                arcTo(1f, 1f, 0f, false, true, 2.62f, 10.08f)
                lineTo(19.62f, 3.08f)
                arcTo(1f, 1f, 0f, false, true, 20.92f, 4.38f)
                lineTo(13.92f, 21.38f)
                arcTo(1f, 1f, 0f, false, true, 12.06f, 21.34f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.7f, 3.3f)
                lineTo(9.34f, 14.66f)
            }
        }.build()
    }

    val Send: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideSend
            AuralIconStyle.PIXELART -> PixelartIcons.Send
            AuralIconStyle.SOLAR -> SolarIcons.Send
            AuralIconStyle.STICKER -> StickerIcons.Send
        }

    private val lucideLogOut: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("LogOut", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 17f)
                lineTo(21f, 12f)
                lineTo(16f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 12f)
                lineTo(9f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 21f)
                lineTo(5f, 21f)
                arcTo(2f, 2f, 0f, false, true, 3f, 19f)
                lineTo(3f, 5f)
                arcTo(2f, 2f, 0f, false, true, 5f, 3f)
                lineTo(9f, 3f)
            }
        }.build()
    }

    val LogOut: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideLogOut
            AuralIconStyle.PIXELART -> PixelartIcons.LogOut
            AuralIconStyle.SOLAR -> SolarIcons.LogOut
            AuralIconStyle.STICKER -> StickerIcons.LogOut
        }

    private val lucideReply: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Reply", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 18f)
                lineTo(20f, 16f)
                arcTo(4f, 4f, 0f, false, false, 16f, 12f)
                lineTo(4f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 17f)
                lineTo(4f, 12f)
                lineTo(9f, 7f)
            }
        }.build()
    }

    val Reply: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideReply
            AuralIconStyle.PIXELART -> PixelartIcons.Reply
            AuralIconStyle.SOLAR -> SolarIcons.Reply
            AuralIconStyle.STICKER -> StickerIcons.Reply
        }

    private val lucideCrown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Crown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.56f, 3.27f)
                arcTo(0.5f, 0.5f, 0f, false, true, 12.44f, 3.27f)
                lineTo(15.39f, 8.87f)
                arcTo(1f, 1f, 0f, false, false, 16.91f, 9.16f)
                lineTo(21.18f, 5.5f)
                arcTo(0.5f, 0.5f, 0f, false, true, 21.98f, 6.02f)
                lineTo(19.15f, 16.27f)
                arcTo(1f, 1f, 0f, false, true, 18.19f, 17f)
                lineTo(5.81f, 17f)
                arcTo(1f, 1f, 0f, false, true, 4.85f, 16.27f)
                lineTo(2.02f, 6.02f)
                arcTo(0.5f, 0.5f, 0f, false, true, 2.82f, 5.5f)
                lineTo(7.09f, 9.16f)
                arcTo(1f, 1f, 0f, false, false, 8.61f, 8.87f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 21f)
                lineTo(19f, 21f)
            }
        }.build()
    }

    val Crown: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideCrown
            AuralIconStyle.PIXELART -> PixelartIcons.Crown
            AuralIconStyle.SOLAR -> SolarIcons.Crown
            AuralIconStyle.STICKER -> StickerIcons.Crown
        }

    private val lucideFastForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("FastForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6f)
                arcTo(2f, 2f, 0f, false, true, 15.41f, 4.59f)
                lineTo(21.41f, 10.59f)
                arcTo(2f, 2f, 0f, false, true, 21.41f, 13.41f)
                lineTo(15.41f, 19.41f)
                arcTo(2f, 2f, 0f, false, true, 12f, 18f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 6f)
                arcTo(2f, 2f, 0f, false, true, 5.41f, 4.59f)
                lineTo(11.41f, 10.59f)
                arcTo(2f, 2f, 0f, false, true, 11.41f, 13.41f)
                lineTo(5.41f, 19.41f)
                arcTo(2f, 2f, 0f, false, true, 2f, 18f)
                close()
            }
        }.build()
    }

    val FastForward: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideFastForward
            AuralIconStyle.PIXELART -> PixelartIcons.FastForward
            AuralIconStyle.SOLAR -> SolarIcons.FastForward
            AuralIconStyle.STICKER -> StickerIcons.FastForward
        }

    private val lucideRewind: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("Rewind", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 6f)
                arcTo(2f, 2f, 0f, false, false, 8.59f, 4.59f)
                lineTo(2.59f, 10.59f)
                arcTo(2f, 2f, 0f, false, false, 2.59f, 13.41f)
                lineTo(8.59f, 19.41f)
                arcTo(2f, 2f, 0f, false, false, 12f, 18f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 6f)
                arcTo(2f, 2f, 0f, false, false, 18.59f, 4.59f)
                lineTo(12.59f, 10.59f)
                arcTo(2f, 2f, 0f, false, false, 12.59f, 13.41f)
                lineTo(18.59f, 19.41f)
                arcTo(2f, 2f, 0f, false, false, 22f, 18f)
                close()
            }
        }.build()
    }

    val Rewind: ImageVector
        get() = when (AuralIconStyleState.current) {
            AuralIconStyle.LUCIDE -> lucideRewind
            AuralIconStyle.PIXELART -> PixelartIcons.Rewind
            AuralIconStyle.SOLAR -> SolarIcons.Rewind
            AuralIconStyle.STICKER -> StickerIcons.Rewind
        }
}
