// Iconos Solar (480 Design, CC BY 4.0: atribucion en
// THIRD_PARTY_NOTICES.md y en Acerca de Aural). Variante linear
// (bold en favorito/guardado activo), vectores 24x24 generados
// desde los SVG oficiales sin redibujar; tinte del llamador.
package com.aural.player.shared

// Vectores cacheados con lazy SIN sincronización: solo se
// construyen y leen en el hilo de UI (composición), y el
// lazy sincronizado por defecto metía un chequeo con lock
// en cada lectura de icono de cada recomposición. Solo se
// construye el icono que se pide del set activo; los sets
// no elegidos ni se cargan.

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.unit.dp

object SolarIcons {


    val AlarmClock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:AlarmClock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 13f)
                arcTo(9f, 9f, 0f, true, true, 21f, 13f)
                arcTo(9f, 9f, 0f, true, true, 3f, 13f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                lineTo(12f, 13f)
                lineTo(14.5f, 15.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.5f, 4.5f)
                lineTo(7.5f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 4.5f)
                lineTo(16.5f, 2f)
            }
        }.build()
    }

    val ArrowLeft: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ArrowLeft", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 12f)
                lineTo(4f, 12f)
                moveTo(10f, 18f)
                lineTo(4f, 12f)
                lineTo(10f, 6f)
            }
        }.build()
    }

    val ArrowUpDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ArrowUpDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 18f)
                lineTo(16f, 6f)
                moveTo(12f, 10.12f)
                lineTo(16f, 6f)
                lineTo(20f, 10.12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 6f)
                lineTo(8f, 18f)
                moveTo(4f, 13.88f)
                lineTo(8f, 18f)
                lineTo(12f, 13.88f)
            }
        }.build()
    }

    val AudioLines: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:AudioLines", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 7f)
                lineTo(16f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7f)
                lineTo(8f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 11f)
                lineTo(20f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 11f)
                lineTo(4f, 13f)
            }
        }.build()
    }

    val BatteryMedium: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:BatteryMedium", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 20f)
                lineTo(11.5f, 20f)
                curveTo(15.27f, 20f, 17.16f, 20f, 18.33f, 18.83f)
                curveTo(19.5f, 17.66f, 19.5f, 15.77f, 19.5f, 12f)
                curveTo(19.5f, 8.23f, 19.5f, 6.34f, 18.33f, 5.17f)
                curveTo(17.16f, 4f, 15.27f, 4f, 11.5f, 4f)
                lineTo(10f, 4f)
                curveTo(6.23f, 4f, 4.34f, 4f, 3.17f, 5.17f)
                curveTo(2f, 6.34f, 2f, 8.23f, 2f, 12f)
                curveTo(2f, 15.77f, 2f, 17.66f, 3.17f, 18.83f)
                curveTo(4.34f, 20f, 6.23f, 20f, 10f, 20f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 9f)
                curveTo(7f, 9f, 7.5f, 9.9f, 7.5f, 12f)
                curveTo(7.5f, 14.1f, 7f, 15f, 7f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 9f)
                curveTo(10.5f, 9f, 11f, 9.9f, 11f, 12f)
                curveTo(11f, 14.1f, 10.5f, 15f, 10.5f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 10f)
                lineTo(20f, 14f)
                curveTo(20.94f, 14f, 21.41f, 14f, 21.71f, 13.71f)
                curveTo(22f, 13.41f, 22f, 12.94f, 22f, 12f)
                curveTo(22f, 11.06f, 22f, 10.59f, 21.71f, 10.29f)
                curveTo(21.41f, 10f, 20.94f, 10f, 20f, 10f)
                close()
            }
        }.build()
    }

    val Bell: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Bell", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.75f, 9.71f)
                lineTo(18.75f, 9f)
                curveTo(18.75f, 5.14f, 15.73f, 2f, 12f, 2f)
                curveTo(8.27f, 2f, 5.25f, 5.14f, 5.25f, 9f)
                lineTo(5.25f, 9.71f)
                curveTo(5.25f, 10.56f, 5.01f, 11.38f, 4.56f, 12.09f)
                lineTo(3.45f, 13.81f)
                curveTo(2.44f, 15.38f, 3.21f, 17.52f, 4.97f, 18.02f)
                curveTo(9.57f, 19.33f, 14.43f, 19.33f, 19.03f, 18.02f)
                curveTo(20.79f, 17.52f, 21.56f, 15.38f, 20.55f, 13.81f)
                lineTo(19.44f, 12.09f)
                curveTo(18.99f, 11.38f, 18.75f, 10.56f, 18.75f, 9.71f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 19f)
                curveTo(8.16f, 20.75f, 9.92f, 22f, 12f, 22f)
                curveTo(14.08f, 22f, 15.85f, 20.75f, 16.5f, 19f)
            }
        }.build()
    }

    val BookOpen: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:BookOpen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 22f)
                lineTo(14f, 22f)
                curveTo(16.83f, 22f, 18.24f, 22f, 19.12f, 21.12f)
                curveTo(20f, 20.24f, 20f, 18.83f, 20f, 16f)
                lineTo(20f, 8f)
                curveTo(20f, 5.17f, 20f, 3.76f, 19.12f, 2.88f)
                curveTo(18.24f, 2f, 16.83f, 2f, 14f, 2f)
                lineTo(10f, 2f)
                curveTo(7.17f, 2f, 5.76f, 2f, 4.88f, 2.88f)
                curveTo(4f, 3.76f, 4f, 5.17f, 4f, 8f)
                lineTo(4f, 16f)
                curveTo(4f, 18.83f, 4f, 20.24f, 4.88f, 21.12f)
                curveTo(5.76f, 22f, 7.17f, 22f, 10f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.9f, 16f)
                lineTo(7.9f, 16f)
                curveTo(6.97f, 16f, 6.5f, 16f, 6.12f, 16.1f)
                curveTo(5.09f, 16.38f, 4.28f, 17.19f, 4f, 18.22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 7f)
                lineTo(16f, 7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 10.5f)
                lineTo(13f, 10.5f)
            }
        }.build()
    }

    val Bookmark: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Bookmark", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 11.1f)
                lineTo(21f, 16.09f)
                curveTo(21f, 19.19f, 21f, 20.74f, 20.27f, 21.41f)
                curveTo(19.92f, 21.73f, 19.47f, 21.94f, 19f, 21.99f)
                curveTo(18.02f, 22.1f, 16.86f, 21.08f, 14.56f, 19.05f)
                curveTo(13.54f, 18.14f, 13.03f, 17.69f, 12.44f, 17.58f)
                curveTo(12.15f, 17.52f, 11.85f, 17.52f, 11.56f, 17.58f)
                curveTo(10.97f, 17.69f, 10.46f, 18.14f, 9.44f, 19.05f)
                curveTo(7.14f, 21.08f, 5.98f, 22.1f, 5f, 21.99f)
                curveTo(4.53f, 21.94f, 4.08f, 21.73f, 3.73f, 21.41f)
                curveTo(3f, 20.74f, 3f, 19.19f, 3f, 16.09f)
                lineTo(3f, 11.1f)
                curveTo(3f, 6.81f, 3f, 4.66f, 4.32f, 3.33f)
                curveTo(5.64f, 2f, 7.76f, 2f, 12f, 2f)
                curveTo(16.24f, 2f, 18.36f, 2f, 19.68f, 3.33f)
                curveTo(21f, 4.66f, 21f, 6.81f, 21f, 11.1f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 6f)
                lineTo(9f, 6f)
            }
        }.build()
    }

    val Brush: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Brush", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.32f, 14.84f)
                curveTo(11.61f, 13.93f, 10.19f, 12.54f, 9.25f, 10.85f)
                moveTo(7.01f, 14.7f)
                curveTo(7.34f, 13.55f, 8.1f, 12.39f, 9.25f, 10.85f)
                curveTo(9.92f, 9.95f, 10.71f, 9.03f, 11.59f, 8.12f)
                curveTo(15.26f, 4.36f, 19.22f, 2.28f, 20.44f, 3.47f)
                curveTo(21.65f, 4.65f, 19.67f, 8.66f, 16f, 12.42f)
                curveTo(15.16f, 13.28f, 14.26f, 14.08f, 13.32f, 14.84f)
                curveTo(11.93f, 15.93f, 10.58f, 16.77f, 9.49f, 17.16f)
                moveTo(7.01f, 14.7f)
                curveTo(5.84f, 14.7f, 3.64f, 14.84f, 3.53f, 17.8f)
                curveTo(3.48f, 19.32f, 2.05f, 19.71f, 2.27f, 20.6f)
                curveTo(2.5f, 21.49f, 9.88f, 22.19f, 9.49f, 17.16f)
                moveTo(7.01f, 14.7f)
                curveTo(7.81f, 15.9f, 9.16f, 17f, 9.49f, 17.16f)
            }
        }.build()
    }

    val Camera: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Camera", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 13f)
                arcTo(3f, 3f, 0f, true, true, 15f, 13f)
                arcTo(3f, 3f, 0f, true, true, 9f, 13f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.22f, 21f)
                lineTo(9.78f, 21f)
                curveTo(6.66f, 21f, 5.1f, 21f, 3.98f, 20.26f)
                curveTo(3.49f, 19.95f, 3.07f, 19.54f, 2.75f, 19.06f)
                curveTo(2f, 17.96f, 2f, 16.43f, 2f, 13.36f)
                curveTo(2f, 10.3f, 2f, 8.77f, 2.75f, 7.67f)
                curveTo(3.07f, 7.19f, 3.49f, 6.78f, 3.98f, 6.46f)
                curveTo(4.7f, 5.99f, 5.6f, 5.82f, 6.98f, 5.76f)
                curveTo(7.64f, 5.76f, 8.2f, 5.27f, 8.33f, 4.64f)
                curveTo(8.53f, 3.68f, 9.38f, 3f, 10.37f, 3f)
                lineTo(13.63f, 3f)
                curveTo(14.62f, 3f, 15.47f, 3.68f, 15.67f, 4.64f)
                curveTo(15.8f, 5.27f, 16.36f, 5.76f, 17.02f, 5.76f)
                curveTo(18.4f, 5.82f, 19.3f, 5.99f, 20.02f, 6.46f)
                curveTo(20.51f, 6.78f, 20.93f, 7.19f, 21.25f, 7.67f)
                curveTo(22f, 8.77f, 22f, 10.3f, 22f, 13.36f)
                curveTo(22f, 16.43f, 22f, 17.96f, 21.25f, 19.06f)
                curveTo(20.93f, 19.54f, 20.51f, 19.95f, 20.02f, 20.26f)
                curveTo(18.9f, 21f, 17.34f, 21f, 14.22f, 21f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 10f)
                lineTo(18f, 10f)
            }
        }.build()
    }

    val ChartColumn: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ChartColumn", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 22f)
                lineTo(2f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 22f)
                lineTo(21f, 14.5f)
                curveTo(21f, 13.67f, 20.33f, 13f, 19.5f, 13f)
                lineTo(16.5f, 13f)
                curveTo(15.67f, 13f, 15f, 13.67f, 15f, 14.5f)
                lineTo(15f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 22f)
                lineTo(15f, 5f)
                curveTo(15f, 3.59f, 15f, 2.88f, 14.56f, 2.44f)
                curveTo(14.12f, 2f, 13.41f, 2f, 12f, 2f)
                curveTo(10.59f, 2f, 9.88f, 2f, 9.44f, 2.44f)
                curveTo(9f, 2.88f, 9f, 3.59f, 9f, 5f)
                lineTo(9f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 22f)
                lineTo(9f, 9.5f)
                curveTo(9f, 8.67f, 8.33f, 8f, 7.5f, 8f)
                lineTo(4.5f, 8f)
                curveTo(3.67f, 8f, 3f, 8.67f, 3f, 9.5f)
                lineTo(3f, 22f)
            }
        }.build()
    }

    val Check: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 13f)
                lineTo(9f, 17f)
                lineTo(19f, 7f)
            }
        }.build()
    }

    val ChevronDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 9f)
                lineTo(12f, 15f)
                lineTo(5f, 9f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 5f)
                lineTo(15f, 12f)
                lineTo(9f, 19f)
            }
        }.build()
    }

    val ChevronUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ChevronUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 15f)
                lineTo(12f, 9f)
                lineTo(5f, 15f)
            }
        }.build()
    }

    val CircleCheck: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:CircleCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.5f, 12.5f)
                lineTo(10.5f, 14.5f)
                lineTo(15.5f, 9.5f)
            }
        }.build()
    }

    val CircleMinus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:CircleMinus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 12f)
                lineTo(9f, 12f)
            }
        }.build()
    }

    val Clapperboard: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Clapperboard", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveTo(7.29f, 22f, 4.93f, 22f, 3.46f, 20.54f)
                curveTo(2f, 19.07f, 2f, 16.71f, 2f, 12f)
                curveTo(2f, 7.29f, 2f, 4.93f, 3.46f, 3.46f)
                curveTo(4.93f, 2f, 7.29f, 2f, 12f, 2f)
                curveTo(16.71f, 2f, 19.07f, 2f, 20.54f, 3.46f)
                curveTo(22f, 4.93f, 22f, 7.29f, 22f, 12f)
                curveTo(22f, 16.71f, 22f, 19.07f, 20.54f, 20.54f)
                curveTo(19.07f, 22f, 16.71f, 22f, 12f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21.5f, 8f)
                lineTo(2.5f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 8f)
                lineTo(10.5f, 2.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.5f, 8f)
                lineTo(17f, 2.5f)
            }
        }.build()
    }

    val Clock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Clock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8f)
                lineTo(12f, 12f)
                lineTo(14.5f, 14.5f)
            }
        }.build()
    }

    val CloudDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:CloudDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.29f, 19f)
                curveTo(3.92f, 19f, 2f, 17.1f, 2f, 14.76f)
                curveTo(2f, 12.43f, 3.92f, 10.53f, 6.29f, 10.53f)
                curveTo(6.57f, 10.53f, 6.85f, 10.56f, 7.12f, 10.61f)
                moveTo(17.5f, 18.87f)
                curveTo(20.07f, 18.32f, 22f, 16.06f, 22f, 13.35f)
                curveTo(22f, 10.88f, 20.39f, 8.78f, 18.16f, 8.01f)
                curveTo(17.57f, 7.81f, 16.94f, 7.71f, 16.29f, 7.71f)
                curveTo(15.62f, 7.71f, 14.98f, 7.82f, 14.38f, 8.03f)
                moveTo(7.12f, 10.61f)
                curveTo(6.89f, 10f, 6.76f, 9.34f, 6.76f, 8.65f)
                curveTo(6.76f, 5.53f, 9.32f, 3f, 12.48f, 3f)
                curveTo(15.42f, 3f, 17.84f, 5.19f, 18.16f, 8.01f)
                moveTo(7.12f, 10.61f)
                curveTo(7.68f, 10.72f, 8.21f, 10.94f, 8.67f, 11.24f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                lineTo(12f, 16f)
                moveTo(10f, 20f)
                lineTo(12f, 22f)
                lineTo(14f, 20f)
            }
        }.build()
    }

    val Code: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Code", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 7.83f)
                lineTo(18.7f, 9.36f)
                curveTo(20.24f, 10.74f, 21.01f, 11.44f, 21.01f, 12.33f)
                curveTo(21.01f, 13.22f, 20.24f, 13.91f, 18.7f, 15.3f)
                lineTo(17f, 16.83f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.99f, 5f)
                lineTo(12f, 12.41f)
                lineTo(10.01f, 19.83f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 7.83f)
                lineTo(5.3f, 9.36f)
                curveTo(3.76f, 10.74f, 2.99f, 11.44f, 2.99f, 12.33f)
                curveTo(2.99f, 13.22f, 3.76f, 13.91f, 5.3f, 15.3f)
                lineTo(7f, 16.83f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Copy", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                lineTo(15f, 22f)
                curveTo(17.83f, 22f, 19.24f, 22f, 20.12f, 21.12f)
                curveTo(21f, 20.24f, 21f, 18.83f, 21f, 16f)
                lineTo(21f, 11f)
                curveTo(21f, 8.17f, 21f, 6.76f, 20.12f, 5.88f)
                curveTo(19.24f, 5f, 17.83f, 5f, 15f, 5f)
                lineTo(12f, 5f)
                curveTo(9.17f, 5f, 7.76f, 5f, 6.88f, 5.88f)
                curveTo(6f, 6.76f, 6f, 8.17f, 6f, 11f)
                lineTo(6f, 16f)
                curveTo(6f, 18.83f, 6f, 20.24f, 6.88f, 21.12f)
                curveTo(7.76f, 22f, 9.17f, 22f, 12f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 19f)
                curveTo(4.34f, 19f, 3f, 17.66f, 3f, 16f)
                lineTo(3f, 10f)
                curveTo(3f, 6.23f, 3f, 4.34f, 4.17f, 3.17f)
                curveTo(5.34f, 2f, 7.23f, 2f, 11f, 2f)
                lineTo(15f, 2f)
                curveTo(16.66f, 2f, 18f, 3.34f, 18f, 5f)
            }
        }.build()
    }

    val Download: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Download", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 9f)
                curveTo(19.18f, 9.01f, 20.35f, 9.11f, 21.12f, 9.88f)
                curveTo(22f, 10.76f, 22f, 12.17f, 22f, 15f)
                lineTo(22f, 16f)
                curveTo(22f, 18.83f, 22f, 20.24f, 21.12f, 21.12f)
                curveTo(20.24f, 22f, 18.83f, 22f, 16f, 22f)
                lineTo(16f, 22f)
                lineTo(8f, 22f)
                curveTo(5.17f, 22f, 3.76f, 22f, 2.88f, 21.12f)
                curveTo(2f, 20.24f, 2f, 18.83f, 2f, 16f)
                lineTo(2f, 15f)
                curveTo(2f, 12.17f, 2f, 10.76f, 2.88f, 9.88f)
                curveTo(3.65f, 9.11f, 4.82f, 9.01f, 7f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                lineTo(12f, 15f)
                moveTo(15f, 11.5f)
                lineTo(12f, 15f)
                lineTo(9f, 11.5f)
            }
        }.build()
    }

    val EllipsisVertical: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:EllipsisVertical", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 5f)
                arcTo(2f, 2f, 0f, true, true, 14f, 5f)
                arcTo(2f, 2f, 0f, true, true, 10f, 5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 12f)
                arcTo(2f, 2f, 0f, true, true, 14f, 12f)
                arcTo(2f, 2f, 0f, true, true, 10f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 19f)
                arcTo(2f, 2f, 0f, true, true, 14f, 19f)
                arcTo(2f, 2f, 0f, true, true, 10f, 19f)
                close()
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:EyeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.82f, 16.37f)
                curveTo(20.15f, 16.01f, 20.45f, 15.65f, 20.73f, 15.3f)
                curveTo(21.57f, 14.19f, 22f, 13.64f, 22f, 12f)
                curveTo(22f, 10.36f, 21.57f, 9.81f, 20.73f, 8.7f)
                curveTo(19.03f, 6.5f, 16.18f, 4f, 12f, 4f)
                curveTo(10.58f, 4f, 9.32f, 4.29f, 8.21f, 4.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 6f)
                curveTo(4.89f, 6.82f, 3.98f, 7.79f, 3.27f, 8.7f)
                curveTo(2.42f, 9.81f, 2f, 10.36f, 2f, 12f)
                curveTo(2f, 13.64f, 2.42f, 14.19f, 3.27f, 15.3f)
                curveTo(4.97f, 17.5f, 7.82f, 20f, 12f, 20f)
                curveTo(14.44f, 20f, 16.43f, 19.15f, 18f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.12f, 14.12f)
                curveTo(13.58f, 14.66f, 12.83f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 11.17f, 9.34f, 10.42f, 9.88f, 9.88f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.5f, 9.04f)
                curveTo(13.76f, 9.25f, 14.75f, 10.24f, 14.96f, 11.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 2f)
                lineTo(22f, 22f)
            }
        }.build()
    }

    val FileText: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:FileText", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 14.5f)
                lineTo(14f, 14.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 18f)
                lineTo(11.5f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 2.26f)
                lineTo(13f, 5f)
                curveTo(13f, 7.36f, 13f, 8.54f, 13.73f, 9.27f)
                curveTo(14.46f, 10f, 15.64f, 10f, 18f, 10f)
                lineTo(21.58f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.17f, 3.17f)
                curveTo(4.34f, 2f, 6.24f, 2f, 10.03f, 2f)
                curveTo(11.55f, 2f, 12.32f, 2f, 13.01f, 2.27f)
                curveTo(13.7f, 2.53f, 14.27f, 3.04f, 15.39f, 4.05f)
                lineTo(19.35f, 7.62f)
                curveTo(20.66f, 8.79f, 21.31f, 9.38f, 21.65f, 10.15f)
                curveTo(22f, 10.93f, 22f, 11.81f, 22f, 13.56f)
                lineTo(22f, 14f)
                curveTo(22f, 17.77f, 22f, 19.66f, 20.83f, 20.83f)
                curveTo(19.66f, 22f, 17.77f, 22f, 14f, 22f)
                lineTo(10f, 22f)
                curveTo(6.23f, 22f, 4.34f, 22f, 3.17f, 20.83f)
                curveTo(2f, 19.66f, 2f, 17.77f, 2f, 14f)
                lineTo(2f, 10f)
                curveTo(2f, 6.23f, 2f, 4.34f, 3.17f, 3.17f)
                close()
            }
        }.build()
    }

    val Folder: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Folder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 10f)
                lineTo(13f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4f)
                lineTo(10.45f, 3.45f)
                curveTo(10.18f, 3.18f, 10.04f, 3.04f, 9.9f, 2.92f)
                curveTo(9.28f, 2.41f, 8.52f, 2.09f, 7.72f, 2.02f)
                curveTo(7.53f, 2f, 7.34f, 2f, 6.95f, 2f)
                curveTo(6.07f, 2f, 5.63f, 2f, 5.26f, 2.07f)
                curveTo(3.64f, 2.37f, 2.37f, 3.64f, 2.07f, 5.26f)
                curveTo(2f, 5.63f, 2f, 6.07f, 2f, 6.95f)
                lineTo(2f, 14f)
                curveTo(2f, 17.77f, 2f, 19.66f, 3.17f, 20.83f)
                curveTo(4.34f, 22f, 6.23f, 22f, 10f, 22f)
                lineTo(14f, 22f)
                curveTo(17.77f, 22f, 19.66f, 22f, 20.83f, 20.83f)
                curveTo(22f, 19.66f, 22f, 17.77f, 22f, 14f)
                lineTo(22f, 11.8f)
                curveTo(22f, 9.17f, 22f, 7.85f, 21.23f, 6.99f)
                curveTo(21.16f, 6.92f, 21.08f, 6.84f, 21.01f, 6.77f)
                curveTo(20.15f, 6f, 18.83f, 6f, 16.2f, 6f)
                lineTo(15.83f, 6f)
                curveTo(14.67f, 6f, 14.1f, 6f, 13.56f, 5.85f)
                curveTo(13.27f, 5.76f, 12.98f, 5.64f, 12.71f, 5.5f)
                curveTo(12.22f, 5.22f, 11.82f, 4.82f, 11f, 4f)
                close()
            }
        }.build()
    }

    val Gauge: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Gauge", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 12f)
                curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                curveTo(6.48f, 22f, 2f, 17.52f, 2f, 12f)
                curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 19f)
                lineTo(17.5f, 17.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 5f)
                lineTo(17.5f, 6.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 19f)
                lineTo(6.5f, 17.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 5f)
                lineTo(6.5f, 6.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                lineTo(4f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 12f)
                lineTo(22f, 12f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 12f)
                curveTo(15f, 13.66f, 13.66f, 15f, 12f, 15f)
                curveTo(10.34f, 15f, 9f, 13.66f, 9f, 12f)
                curveTo(9f, 11.37f, 9.43f, 10.5f, 9.97f, 9.65f)
                curveTo(10.78f, 8.4f, 11.18f, 7.77f, 12f, 7.77f)
                curveTo(12.82f, 7.77f, 13.22f, 8.4f, 14.03f, 9.65f)
                curveTo(14.57f, 10.5f, 15f, 11.37f, 15f, 12f)
                close()
            }
        }.build()
    }

    val Globe: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Globe", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 10f)
                arcTo(7f, 7f, 0f, true, true, 19f, 10f)
                arcTo(7f, 7f, 0f, true, true, 5f, 10f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4f, 16.56f)
                curveTo(5.89f, 18.67f, 8.63f, 20f, 11.69f, 20f)
                curveTo(17.38f, 20f, 22f, 15.38f, 22f, 9.69f)
                curveTo(22f, 6.63f, 20.67f, 3.89f, 18.56f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.27f, 4.84f)
                curveTo(7.9f, 5.53f, 8.81f, 6.84f, 8.93f, 8.24f)
                curveTo(9.06f, 9.75f, 10.03f, 10.98f, 11.5f, 11f)
                curveTo(12.07f, 11.01f, 12.64f, 10.58f, 12.64f, 10f)
                curveTo(12.64f, 9.81f, 12.61f, 9.63f, 12.56f, 9.46f)
                curveTo(12.5f, 9.22f, 12.49f, 8.95f, 12.62f, 8.67f)
                curveTo(13.08f, 7.69f, 13.98f, 7.43f, 14.69f, 6.89f)
                curveTo(15.01f, 6.66f, 15.3f, 6.41f, 15.43f, 6.21f)
                curveTo(15.73f, 5.73f, 16.03f, 4.84f, 16f, 4.25f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.82f, 11.59f)
                curveTo(18.57f, 12.31f, 18.03f, 13.26f, 16.15f, 13.28f)
                curveTo(16.15f, 13.28f, 13.95f, 13.28f, 13.29f, 14.52f)
                curveTo(12.81f, 15.43f, 13.03f, 16.42f, 13.24f, 16.89f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                lineTo(12f, 20f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                lineTo(10f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 22f)
                lineTo(12f, 22f)
            }
        }.build()
    }

    val GripHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:GripHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 12f)
                arcTo(2f, 2f, 0f, true, true, 7f, 12f)
                arcTo(2f, 2f, 0f, true, true, 3f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 12f)
                arcTo(2f, 2f, 0f, true, true, 14f, 12f)
                arcTo(2f, 2f, 0f, true, true, 10f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 12f)
                arcTo(2f, 2f, 0f, true, true, 21f, 12f)
                arcTo(2f, 2f, 0f, true, true, 17f, 12f)
                close()
            }
        }.build()
    }

    val HardDriveDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:HardDriveDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7f)
                lineTo(12f, 14f)
                moveTo(9f, 11f)
                lineTo(12f, 14f)
                lineTo(15f, 11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16f, 17f)
                lineTo(12f, 17f)
                lineTo(8f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveTo(7.29f, 22f, 4.93f, 22f, 3.46f, 20.54f)
                curveTo(2f, 19.07f, 2f, 16.71f, 2f, 12f)
                curveTo(2f, 7.29f, 2f, 4.93f, 3.46f, 3.46f)
                curveTo(4.93f, 2f, 7.29f, 2f, 12f, 2f)
                curveTo(16.71f, 2f, 19.07f, 2f, 20.54f, 3.46f)
                curveTo(22f, 4.93f, 22f, 7.29f, 22f, 12f)
                curveTo(22f, 16.71f, 22f, 19.07f, 20.54f, 20.54f)
                curveTo(19.07f, 22f, 16.71f, 22f, 12f, 22f)
                close()
            }
        }.build()
    }

    val Headphones: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Headphones", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 17f)
                lineTo(21f, 12f)
                curveTo(21f, 7.03f, 16.97f, 3f, 12f, 3f)
                curveTo(7.03f, 3f, 3f, 7.03f, 3f, 12f)
                lineTo(3f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 15.5f)
                lineTo(22f, 17.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 15.5f)
                lineTo(2f, 17.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.89f, 20.83f)
                curveTo(6.74f, 20.99f, 7.16f, 21.08f, 7.48f, 20.9f)
                curveTo(7.59f, 20.84f, 7.69f, 20.75f, 7.78f, 20.64f)
                curveTo(8f, 20.36f, 8f, 19.91f, 8f, 19.01f)
                lineTo(8f, 13.84f)
                curveTo(8f, 13.08f, 8f, 12.7f, 7.83f, 12.43f)
                curveTo(7.74f, 12.3f, 7.62f, 12.19f, 7.48f, 12.11f)
                curveTo(7.21f, 11.95f, 6.85f, 11.99f, 6.12f, 12.06f)
                curveTo(4.88f, 12.18f, 4.27f, 12.24f, 3.83f, 12.58f)
                curveTo(3.6f, 12.74f, 3.42f, 12.96f, 3.28f, 13.21f)
                curveTo(3f, 13.7f, 3f, 14.34f, 3f, 15.63f)
                lineTo(3f, 17.19f)
                curveTo(3f, 18.47f, 3f, 19.11f, 3.28f, 19.6f)
                curveTo(3.39f, 19.78f, 3.52f, 19.95f, 3.67f, 20.09f)
                curveTo(4.09f, 20.47f, 4.69f, 20.59f, 5.89f, 20.83f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.11f, 20.83f)
                curveTo(17.26f, 20.99f, 16.84f, 21.08f, 16.52f, 20.9f)
                curveTo(16.41f, 20.84f, 16.31f, 20.75f, 16.22f, 20.64f)
                curveTo(16f, 20.36f, 16f, 19.91f, 16f, 19.01f)
                lineTo(16f, 13.84f)
                curveTo(16f, 13.08f, 16f, 12.7f, 16.17f, 12.43f)
                curveTo(16.26f, 12.3f, 16.38f, 12.19f, 16.52f, 12.11f)
                curveTo(16.79f, 11.95f, 17.15f, 11.99f, 17.88f, 12.06f)
                curveTo(19.12f, 12.18f, 19.73f, 12.24f, 20.17f, 12.58f)
                curveTo(20.4f, 12.74f, 20.58f, 12.96f, 20.72f, 13.21f)
                curveTo(21f, 13.7f, 21f, 14.34f, 21f, 15.63f)
                lineTo(21f, 17.19f)
                curveTo(21f, 18.47f, 21f, 19.11f, 20.72f, 19.6f)
                curveTo(20.61f, 19.78f, 20.48f, 19.95f, 20.33f, 20.09f)
                curveTo(19.91f, 20.47f, 19.31f, 20.59f, 18.11f, 20.83f)
                close()
            }
        }.build()
    }

    val Heart: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Heart", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.96f, 18.91f)
                curveTo(6.02f, 16.59f, 2f, 14f, 2f, 9.14f)
                curveTo(2f, 4.27f, 7.5f, 0.83f, 12f, 5.5f)
                curveTo(16.5f, 0.83f, 22f, 4.27f, 22f, 9.14f)
                curveTo(22f, 14f, 17.98f, 16.59f, 15.04f, 18.91f)
                curveTo(14f, 19.73f, 13f, 20.5f, 12f, 20.5f)
                curveTo(11f, 20.5f, 10f, 19.73f, 8.96f, 18.91f)
                close()
            }
        }.build()
    }

    val History: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:History", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8f)
                lineTo(12f, 12f)
                lineTo(14.5f, 14.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.34f, 6.87f)
                lineTo(5.6f, 5.6f)
                curveTo(9.1f, 2.11f, 14.8f, 2.14f, 18.33f, 5.67f)
                curveTo(21.86f, 9.2f, 21.89f, 14.9f, 18.4f, 18.4f)
                curveTo(14.9f, 21.89f, 9.2f, 21.86f, 5.67f, 18.33f)
                curveTo(3.58f, 16.24f, 2.71f, 13.39f, 3.08f, 10.68f)
                moveTo(4.32f, 4.33f)
                lineTo(4.34f, 6.87f)
                lineTo(6.88f, 6.88f)
            }
        }.build()
    }

    val Image: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Image", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveTo(7.29f, 22f, 4.93f, 22f, 3.46f, 20.54f)
                curveTo(2f, 19.07f, 2f, 16.71f, 2f, 12f)
                curveTo(2f, 7.29f, 2f, 4.93f, 3.46f, 3.46f)
                curveTo(4.93f, 2f, 7.29f, 2f, 12f, 2f)
                curveTo(16.71f, 2f, 19.07f, 2f, 20.54f, 3.46f)
                curveTo(22f, 4.93f, 22f, 7.29f, 22f, 12f)
                curveTo(22f, 16.71f, 22f, 19.07f, 20.54f, 20.54f)
                curveTo(19.07f, 22f, 16.71f, 22f, 12f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 8f)
                arcTo(2f, 2f, 0f, true, true, 18f, 8f)
                arcTo(2f, 2f, 0f, true, true, 14f, 8f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12.5f)
                lineTo(3.75f, 10.97f)
                curveTo(4.66f, 10.17f, 6.04f, 10.22f, 6.89f, 11.07f)
                lineTo(11.18f, 15.36f)
                curveTo(11.87f, 16.05f, 12.95f, 16.14f, 13.75f, 15.58f)
                lineTo(14.04f, 15.37f)
                curveTo(15.19f, 14.57f, 16.74f, 14.66f, 17.78f, 15.6f)
                lineTo(21f, 18.5f)
            }
        }.build()
    }

    val Info: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Info", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 17f)
                lineTo(12f, 11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 8f)
                lineTo(12f, 8f)
            }
        }.build()
    }

    val Languages: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Languages", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.14f, 5f)
                curveTo(20.91f, 6.8f, 22f, 9.27f, 22f, 12f)
                curveTo(22f, 14.76f, 20.88f, 17.25f, 19.08f, 19.06f)
                moveTo(5f, 19.14f)
                curveTo(3.15f, 17.33f, 2f, 14.8f, 2f, 12f)
                curveTo(2f, 9.23f, 3.12f, 6.73f, 4.94f, 4.92f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.28f, 8.04f)
                curveTo(17.35f, 9.06f, 18f, 10.45f, 18f, 11.98f)
                curveTo(18f, 13.53f, 17.33f, 14.94f, 16.25f, 15.96f)
                moveTo(7.8f, 16f)
                curveTo(6.69f, 14.98f, 6f, 13.56f, 6f, 11.98f)
                curveTo(6f, 10.43f, 6.67f, 9.02f, 7.76f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 12f)
                arcTo(2f, 2f, 0f, true, true, 14f, 12f)
                arcTo(2f, 2f, 0f, true, true, 10f, 12f)
                close()
            }
        }.build()
    }

    val Leaf: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Leaf", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 9f)
                lineTo(16.43f, 4.57f)
                moveTo(12f, 14.5f)
                lineTo(18.61f, 7.89f)
                moveTo(12f, 19.5f)
                lineTo(19.81f, 11.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveTo(16.42f, 22f, 20f, 18.35f, 20f, 13.86f)
                curveTo(20f, 9.39f, 17.45f, 4.19f, 13.46f, 2.33f)
                curveTo(13f, 2.11f, 12.5f, 2f, 12f, 2f)
                moveTo(12f, 22f)
                curveTo(7.58f, 22f, 4f, 18.35f, 4f, 13.86f)
                curveTo(4f, 9.39f, 6.55f, 4.19f, 10.54f, 2.33f)
                curveTo(11f, 2.11f, 11.5f, 2f, 12f, 2f)
                moveTo(12f, 22f)
                lineTo(12f, 2f)
            }
        }.build()
    }

    val Link: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Link", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.05f, 14f)
                curveTo(8.54f, 12.49f, 8.68f, 9.9f, 10.35f, 8.22f)
                lineTo(15.2f, 3.35f)
                curveTo(16.87f, 1.67f, 19.45f, 1.54f, 20.95f, 3.05f)
                curveTo(22.46f, 4.56f, 22.32f, 7.15f, 20.65f, 8.83f)
                lineTo(18.23f, 11.26f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.95f, 10f)
                curveTo(15.46f, 11.51f, 15.32f, 14.1f, 13.65f, 15.78f)
                lineTo(11.23f, 18.21f)
                lineTo(8.8f, 20.65f)
                curveTo(7.13f, 22.33f, 4.55f, 22.46f, 3.05f, 20.95f)
                curveTo(1.54f, 19.44f, 1.68f, 16.85f, 3.35f, 15.17f)
                lineTo(5.77f, 12.74f)
            }
        }.build()
    }

    val ListMusic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ListMusic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 6f)
                lineTo(3f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 10f)
                lineTo(3f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 14f)
                lineTo(3f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 18f)
                lineTo(3f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.75f, 16.5f)
                curveTo(14.75f, 14.59f, 14.75f, 13.64f, 15.29f, 13.19f)
                curveTo(15.42f, 13.07f, 15.57f, 12.99f, 15.74f, 12.93f)
                curveTo(16.39f, 12.69f, 17.22f, 13.16f, 18.88f, 14.12f)
                curveTo(20.53f, 15.07f, 21.36f, 15.55f, 21.48f, 16.24f)
                curveTo(21.51f, 16.41f, 21.51f, 16.59f, 21.48f, 16.76f)
                curveTo(21.36f, 17.45f, 20.53f, 17.93f, 18.88f, 18.88f)
                curveTo(17.22f, 19.84f, 16.39f, 20.31f, 15.74f, 20.07f)
                curveTo(15.57f, 20.01f, 15.42f, 19.93f, 15.29f, 19.81f)
                curveTo(14.75f, 19.36f, 14.75f, 18.41f, 14.75f, 16.5f)
                close()
            }
        }.build()
    }

    val ListPlus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ListPlus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 6f)
                lineTo(3f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 10f)
                lineTo(3f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 14f)
                lineTo(3f, 14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 18f)
                lineTo(3f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 16.5f)
                lineTo(17.5f, 16.5f)
                moveTo(17.5f, 16.5f)
                lineTo(14f, 16.5f)
                moveTo(17.5f, 16.5f)
                lineTo(17.5f, 13f)
                moveTo(17.5f, 16.5f)
                lineTo(17.5f, 20f)
            }
        }.build()
    }

    val Lock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Lock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 22f)
                lineTo(16f, 22f)
                curveTo(18.83f, 22f, 20.24f, 22f, 21.12f, 21.12f)
                curveTo(22f, 20.24f, 22f, 18.83f, 22f, 16f)
                curveTo(22f, 13.17f, 22f, 11.76f, 21.12f, 10.88f)
                curveTo(20.24f, 10f, 18.83f, 10f, 16f, 10f)
                lineTo(8f, 10f)
                curveTo(5.17f, 10f, 3.76f, 10f, 2.88f, 10.88f)
                curveTo(2f, 11.76f, 2f, 13.17f, 2f, 16f)
                curveTo(2f, 18.83f, 2f, 20.24f, 2.88f, 21.12f)
                curveTo(3.76f, 22f, 5.17f, 22f, 8f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 10f)
                lineTo(6f, 8f)
                curveTo(6f, 4.69f, 8.69f, 2f, 12f, 2f)
                curveTo(15.31f, 2f, 18f, 4.69f, 18f, 8f)
                lineTo(18f, 10f)
            }
        }.build()
    }

    val Mail: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Mail", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 20f)
                lineTo(14f, 20f)
                curveTo(17.77f, 20f, 19.66f, 20f, 20.83f, 18.83f)
                curveTo(22f, 17.66f, 22f, 15.77f, 22f, 12f)
                curveTo(22f, 8.23f, 22f, 6.34f, 20.83f, 5.17f)
                curveTo(19.66f, 4f, 17.77f, 4f, 14f, 4f)
                lineTo(10f, 4f)
                curveTo(6.23f, 4f, 4.34f, 4f, 3.17f, 5.17f)
                curveTo(2f, 6.34f, 2f, 8.23f, 2f, 12f)
                curveTo(2f, 15.77f, 2f, 17.66f, 3.17f, 18.83f)
                curveTo(4.34f, 20f, 6.23f, 20f, 10f, 20f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 8f)
                lineTo(8.16f, 9.8f)
                curveTo(10f, 11.33f, 10.91f, 12.09f, 12f, 12.09f)
                curveTo(13.09f, 12.09f, 14f, 11.33f, 15.84f, 9.8f)
                lineTo(18f, 8f)
            }
        }.build()
    }

    val MessageCircle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:MessageCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 12f)
                curveTo(22f, 17.52f, 17.52f, 22f, 12f, 22f)
                curveTo(10.4f, 22f, 8.89f, 21.62f, 7.55f, 20.96f)
                curveTo(7.19f, 20.78f, 6.78f, 20.72f, 6.4f, 20.82f)
                lineTo(4.17f, 21.42f)
                curveTo(3.21f, 21.68f, 2.32f, 20.79f, 2.58f, 19.83f)
                lineTo(3.18f, 17.6f)
                curveTo(3.28f, 17.22f, 3.22f, 16.81f, 3.04f, 16.45f)
                curveTo(2.38f, 15.11f, 2f, 13.6f, 2f, 12f)
                curveTo(2f, 6.48f, 6.48f, 2f, 12f, 2f)
                curveTo(17.52f, 2f, 22f, 6.48f, 22f, 12f)
                close()
            }
        }.build()
    }

    val Mic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Mic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 16f)
                curveTo(9.24f, 16f, 7f, 13.76f, 7f, 11f)
                lineTo(7f, 8f)
                curveTo(7f, 5.24f, 9.24f, 3f, 12f, 3f)
                curveTo(14.76f, 3f, 17f, 5.24f, 17f, 8f)
                lineTo(17f, 11f)
                curveTo(17f, 13.76f, 14.76f, 16f, 12f, 16f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 8f)
                lineTo(17f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 11f)
                lineTo(17f, 11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 10f)
                lineTo(20f, 11f)
                curveTo(20f, 15.42f, 16.42f, 19f, 12f, 19f)
                curveTo(7.58f, 19f, 4f, 15.42f, 4f, 11f)
                lineTo(4f, 10f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 19f)
                lineTo(12f, 22f)
            }
        }.build()
    }

    val Music: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Music", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 19f)
                curveTo(9f, 20.66f, 7.66f, 22f, 6f, 22f)
                curveTo(4.34f, 22f, 3f, 20.66f, 3f, 19f)
                curveTo(3f, 17.34f, 4.34f, 16f, 6f, 16f)
                curveTo(7.66f, 16f, 9f, 17.34f, 9f, 19f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 17f)
                curveTo(21f, 18.66f, 19.66f, 20f, 18f, 20f)
                curveTo(16.34f, 20f, 15f, 18.66f, 15f, 17f)
                curveTo(15f, 15.34f, 16.34f, 14f, 18f, 14f)
                curveTo(19.66f, 14f, 21f, 15.34f, 21f, 17f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 19f)
                lineTo(9f, 8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 17f)
                lineTo(21f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.74f, 5.09f)
                lineTo(15.74f, 3.76f)
                curveTo(18.14f, 2.95f, 19.34f, 2.55f, 20.17f, 3.15f)
                curveTo(21f, 3.75f, 21f, 5.02f, 21f, 7.55f)
                lineTo(21f, 8f)
                lineTo(9f, 12f)
                lineTo(9f, 8.88f)
                curveTo(9f, 7.49f, 9f, 6.8f, 9.38f, 6.27f)
                curveTo(9.76f, 5.75f, 10.42f, 5.53f, 11.74f, 5.09f)
                close()
            }
        }.build()
    }

    val Palette: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Palette", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 22f)
                curveTo(4.6f, 22f, 3.9f, 22f, 3.37f, 21.73f)
                curveTo(2.89f, 21.49f, 2.51f, 21.11f, 2.27f, 20.64f)
                curveTo(2f, 20.1f, 2f, 19.4f, 2f, 18f)
                lineTo(2f, 6f)
                curveTo(2f, 4.6f, 2f, 3.9f, 2.27f, 3.37f)
                curveTo(2.51f, 2.89f, 2.89f, 2.51f, 3.37f, 2.27f)
                curveTo(3.9f, 2f, 4.6f, 2f, 6f, 2f)
                curveTo(7.4f, 2f, 8.1f, 2f, 8.63f, 2.27f)
                curveTo(9.11f, 2.51f, 9.49f, 2.89f, 9.73f, 3.37f)
                curveTo(10f, 3.9f, 10f, 4.6f, 10f, 6f)
                lineTo(10f, 18f)
                curveTo(10f, 19.4f, 10f, 20.1f, 9.73f, 20.64f)
                curveTo(9.49f, 21.11f, 9.11f, 21.49f, 8.63f, 21.73f)
                curveTo(8.1f, 22f, 7.4f, 22f, 6f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 19f)
                lineTo(5f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.17f, 7.07f)
                lineTo(13.31f, 4.93f)
                curveTo(14.3f, 3.94f, 14.8f, 3.44f, 15.37f, 3.26f)
                curveTo(15.87f, 3.1f, 16.41f, 3.1f, 16.91f, 3.26f)
                curveTo(17.49f, 3.44f, 17.98f, 3.94f, 18.97f, 4.93f)
                curveTo(19.96f, 5.92f, 20.46f, 6.41f, 20.64f, 6.98f)
                curveTo(20.8f, 7.49f, 20.8f, 8.03f, 20.64f, 8.53f)
                curveTo(20.46f, 9.1f, 19.96f, 9.6f, 18.97f, 10.59f)
                lineTo(10f, 19.56f)
                lineTo(10f, 9.9f)
                curveTo(10f, 9.08f, 10f, 8.67f, 10.15f, 8.31f)
                curveTo(10.3f, 7.94f, 10.59f, 7.65f, 11.17f, 7.07f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 22f)
                lineTo(18f, 22f)
                curveTo(19.4f, 22f, 20.1f, 22f, 20.64f, 21.73f)
                curveTo(21.11f, 21.49f, 21.49f, 21.11f, 21.73f, 20.64f)
                curveTo(22f, 20.1f, 22f, 19.4f, 22f, 18f)
                curveTo(22f, 16.6f, 22f, 15.9f, 21.73f, 15.37f)
                curveTo(21.49f, 14.89f, 21.11f, 14.51f, 20.64f, 14.27f)
                curveTo(20.1f, 14f, 19.4f, 14f, 18f, 14f)
                lineTo(15.5f, 14f)
            }
        }.build()
    }

    val Pencil: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Pencil", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.36f, 4.08f)
                lineTo(15.29f, 3.15f)
                curveTo(16.82f, 1.62f, 19.31f, 1.62f, 20.85f, 3.15f)
                curveTo(22.38f, 4.69f, 22.38f, 7.18f, 20.85f, 8.71f)
                lineTo(19.92f, 9.64f)
                moveTo(14.36f, 4.08f)
                curveTo(14.36f, 4.08f, 14.48f, 6.05f, 16.21f, 7.79f)
                curveTo(17.95f, 9.52f, 19.92f, 9.64f, 19.92f, 9.64f)
                moveTo(19.92f, 9.64f)
                lineTo(11.4f, 18.16f)
                curveTo(10.82f, 18.74f, 10.53f, 19.03f, 10.22f, 19.28f)
                curveTo(9.84f, 19.57f, 9.43f, 19.82f, 9f, 20.02f)
                curveTo(8.64f, 20.2f, 8.25f, 20.33f, 7.48f, 20.58f)
                lineTo(4.2f, 21.68f)
                lineTo(3.4f, 21.95f)
                curveTo(3.01f, 22.07f, 2.59f, 21.97f, 2.31f, 21.69f)
                curveTo(2.03f, 21.41f, 1.93f, 20.99f, 2.05f, 20.6f)
                lineTo(2.32f, 19.8f)
                lineTo(3.42f, 16.52f)
                curveTo(3.67f, 15.75f, 3.8f, 15.36f, 3.98f, 14.99f)
                curveTo(4.18f, 14.57f, 4.43f, 14.16f, 4.72f, 13.78f)
                curveTo(4.97f, 13.47f, 5.26f, 13.18f, 5.84f, 12.6f)
                lineTo(14.36f, 4.08f)
                moveTo(4.2f, 21.68f)
                lineTo(2.32f, 19.8f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Plus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 12f)
                arcTo(10f, 10f, 0f, true, true, 22f, 12f)
                arcTo(10f, 10f, 0f, true, true, 2f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 12f)
                lineTo(12f, 12f)
                moveTo(12f, 12f)
                lineTo(9f, 12f)
                moveTo(12f, 12f)
                lineTo(12f, 9f)
                moveTo(12f, 12f)
                lineTo(12f, 15f)
            }
        }.build()
    }

    val Radio: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Radio", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 22f)
                lineTo(14f, 22f)
                curveTo(17.77f, 22f, 19.66f, 22f, 20.83f, 20.83f)
                curveTo(22f, 19.66f, 22f, 17.77f, 22f, 14f)
                curveTo(22f, 10.23f, 22f, 8.34f, 20.83f, 7.17f)
                curveTo(19.66f, 6f, 17.77f, 6f, 14f, 6f)
                lineTo(10f, 6f)
                curveTo(6.23f, 6f, 4.34f, 6f, 3.17f, 7.17f)
                curveTo(2f, 8.34f, 2f, 10.23f, 2f, 14f)
                curveTo(2f, 17.77f, 2f, 19.66f, 3.17f, 20.83f)
                curveTo(4.34f, 22f, 6.23f, 22f, 10f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7f, 13f)
                lineTo(17f, 13f)
                curveTo(18.1f, 13f, 19f, 12.1f, 19f, 11f)
                curveTo(19f, 9.9f, 18.1f, 9f, 17f, 9f)
                lineTo(7f, 9f)
                curveTo(5.9f, 9f, 5f, 9.9f, 5f, 11f)
                curveTo(5f, 12.1f, 5.9f, 13f, 7f, 13f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 17f)
                curveTo(9f, 17.83f, 8.33f, 18.5f, 7.5f, 18.5f)
                curveTo(6.67f, 18.5f, 6f, 17.83f, 6f, 17f)
                curveTo(6f, 16.17f, 6.67f, 15.5f, 7.5f, 15.5f)
                curveTo(8.33f, 15.5f, 9f, 16.17f, 9f, 17f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 11.5f)
                lineTo(15f, 13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 17f)
                lineTo(18f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6f)
                lineTo(15f, 2f)
            }
        }.build()
    }

    val RefreshCw: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:RefreshCw", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.68f, 13f)
                lineTo(3.68f, 11.33f)
                curveTo(3.68f, 6.73f, 7.44f, 3f, 12.08f, 3f)
                curveTo(15.12f, 3f, 17.78f, 4.6f, 19.25f, 7f)
                moveTo(2f, 11.33f)
                lineTo(3.68f, 13f)
                lineTo(5.36f, 11.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.31f, 11f)
                lineTo(20.31f, 12.67f)
                curveTo(20.31f, 17.27f, 16.54f, 21f, 11.88f, 21f)
                curveTo(8.83f, 21f, 6.16f, 19.4f, 4.68f, 17f)
                moveTo(22f, 12.67f)
                lineTo(20.31f, 11f)
                lineTo(18.63f, 12.67f)
            }
        }.build()
    }

    val Repeat: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Repeat", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 19f)
                lineTo(9f, 19f)
                curveTo(5.13f, 19f, 2f, 15.87f, 2f, 12f)
                curveTo(2f, 8.13f, 5.13f, 5f, 9f, 5f)
                lineTo(11f, 5f)
                lineTo(9f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 21f)
                lineTo(13f, 19f)
                lineTo(15f, 19f)
                curveTo(18.87f, 19f, 22f, 15.87f, 22f, 12f)
                curveTo(22f, 8.13f, 18.87f, 5f, 15f, 5f)
                lineTo(14.5f, 5f)
            }
        }.build()
    }

    val Repeat1: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Repeat1", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 19f)
                lineTo(9f, 19f)
                curveTo(5.13f, 19f, 2f, 15.87f, 2f, 12f)
                curveTo(2f, 8.13f, 5.13f, 5f, 9f, 5f)
                lineTo(11f, 5f)
                lineTo(9f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 21f)
                lineTo(13f, 19f)
                lineTo(15f, 19f)
                curveTo(18.87f, 19f, 22f, 15.87f, 22f, 12f)
                curveTo(22f, 8.13f, 18.87f, 5f, 15f, 5f)
                lineTo(14.5f, 5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 11.5f)
                lineTo(12f, 10f)
                lineTo(12f, 14f)
            }
        }.build()
    }

    val Search: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 11.5f)
                arcTo(9.5f, 9.5f, 0f, true, true, 21f, 11.5f)
                arcTo(9.5f, 9.5f, 0f, true, true, 2f, 11.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.22f, 18.22f)
                lineTo(22f, 22f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 12f)
                arcTo(3f, 3f, 0f, true, true, 15f, 12f)
                arcTo(3f, 3f, 0f, true, true, 9f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                curveTo(12.93f, 2f, 13.4f, 2f, 13.77f, 2.15f)
                curveTo(14.26f, 2.36f, 14.65f, 2.74f, 14.85f, 3.23f)
                curveTo(14.94f, 3.46f, 14.98f, 3.72f, 14.99f, 4.1f)
                curveTo(15.01f, 4.66f, 15.3f, 5.17f, 15.78f, 5.45f)
                curveTo(16.26f, 5.73f, 16.86f, 5.72f, 17.35f, 5.46f)
                curveTo(17.68f, 5.28f, 17.93f, 5.18f, 18.17f, 5.15f)
                curveTo(18.69f, 5.08f, 19.23f, 5.22f, 19.65f, 5.55f)
                curveTo(19.96f, 5.79f, 20.19f, 6.19f, 20.66f, 7f)
                curveTo(21.13f, 7.81f, 21.36f, 8.21f, 21.41f, 8.6f)
                curveTo(21.48f, 9.13f, 21.34f, 9.66f, 21.02f, 10.08f)
                curveTo(20.87f, 10.28f, 20.66f, 10.44f, 20.34f, 10.64f)
                curveTo(19.87f, 10.94f, 19.56f, 11.44f, 19.56f, 12f)
                curveTo(19.56f, 12.56f, 19.87f, 13.06f, 20.34f, 13.36f)
                curveTo(20.66f, 13.56f, 20.87f, 13.72f, 21.02f, 13.92f)
                curveTo(21.34f, 14.34f, 21.48f, 14.87f, 21.41f, 15.39f)
                curveTo(21.36f, 15.79f, 21.13f, 16.19f, 20.66f, 17f)
                curveTo(20.19f, 17.81f, 19.96f, 18.21f, 19.65f, 18.45f)
                curveTo(19.23f, 18.78f, 18.69f, 18.92f, 18.17f, 18.85f)
                curveTo(17.93f, 18.82f, 17.68f, 18.72f, 17.35f, 18.54f)
                curveTo(16.85f, 18.28f, 16.26f, 18.27f, 15.78f, 18.55f)
                curveTo(15.3f, 18.83f, 15.01f, 19.34f, 14.99f, 19.9f)
                curveTo(14.98f, 20.28f, 14.94f, 20.54f, 14.85f, 20.77f)
                curveTo(14.65f, 21.26f, 14.26f, 21.64f, 13.77f, 21.85f)
                curveTo(13.4f, 22f, 12.93f, 22f, 12f, 22f)
                curveTo(11.07f, 22f, 10.6f, 22f, 10.24f, 21.85f)
                curveTo(9.75f, 21.64f, 9.36f, 21.26f, 9.15f, 20.77f)
                curveTo(9.06f, 20.54f, 9.02f, 20.28f, 9.01f, 19.9f)
                curveTo(8.99f, 19.34f, 8.7f, 18.83f, 8.22f, 18.55f)
                curveTo(7.74f, 18.27f, 7.15f, 18.28f, 6.65f, 18.54f)
                curveTo(6.32f, 18.72f, 6.07f, 18.82f, 5.83f, 18.85f)
                curveTo(5.31f, 18.92f, 4.78f, 18.78f, 4.35f, 18.45f)
                curveTo(4.04f, 18.21f, 3.81f, 17.81f, 3.34f, 17f)
                curveTo(2.87f, 16.19f, 2.64f, 15.79f, 2.59f, 15.39f)
                curveTo(2.52f, 14.87f, 2.66f, 14.34f, 2.99f, 13.92f)
                curveTo(3.13f, 13.72f, 3.34f, 13.56f, 3.66f, 13.36f)
                curveTo(4.13f, 13.06f, 4.44f, 12.56f, 4.44f, 12f)
                curveTo(4.44f, 11.44f, 4.13f, 10.94f, 3.66f, 10.64f)
                curveTo(3.34f, 10.44f, 3.13f, 10.28f, 2.99f, 10.08f)
                curveTo(2.66f, 9.66f, 2.52f, 9.13f, 2.59f, 8.6f)
                curveTo(2.64f, 8.21f, 2.87f, 7.81f, 3.34f, 7f)
                curveTo(3.81f, 6.19f, 4.04f, 5.79f, 4.35f, 5.55f)
                curveTo(4.78f, 5.22f, 5.31f, 5.08f, 5.83f, 5.15f)
                curveTo(6.07f, 5.18f, 6.32f, 5.28f, 6.65f, 5.46f)
                curveTo(7.15f, 5.72f, 7.74f, 5.73f, 8.22f, 5.45f)
                curveTo(8.7f, 5.17f, 8.99f, 4.66f, 9.01f, 4.1f)
                curveTo(9.02f, 3.72f, 9.06f, 3.46f, 9.15f, 3.23f)
                curveTo(9.36f, 2.74f, 9.75f, 2.36f, 10.24f, 2.15f)
                curveTo(10.6f, 2f, 11.07f, 2f, 12f, 2f)
                close()
            }
        }.build()
    }

    val Share2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Share2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.5f, 5.5f)
                curveTo(19.5f, 6.88f, 18.38f, 8f, 17f, 8f)
                curveTo(15.62f, 8f, 14.5f, 6.88f, 14.5f, 5.5f)
                curveTo(14.5f, 4.12f, 15.62f, 3f, 17f, 3f)
                curveTo(18.38f, 3f, 19.5f, 4.12f, 19.5f, 5.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 18.5f)
                curveTo(14.5f, 17.12f, 15.62f, 16f, 17f, 16f)
                curveTo(18.38f, 16f, 19.5f, 17.12f, 19.5f, 18.5f)
                curveTo(19.5f, 19.88f, 18.38f, 21f, 17f, 21f)
                curveTo(15.62f, 21f, 14.5f, 19.88f, 14.5f, 18.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 12f)
                curveTo(4.5f, 10.62f, 5.62f, 9.5f, 7f, 9.5f)
                curveTo(8.38f, 9.5f, 9.5f, 10.62f, 9.5f, 12f)
                curveTo(9.5f, 13.38f, 8.38f, 14.5f, 7f, 14.5f)
                curveTo(5.62f, 14.5f, 4.5f, 13.38f, 4.5f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.1f, 13.36f)
                lineTo(14.9f, 17.14f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.1f, 10.64f)
                lineTo(14.9f, 6.86f)
            }
        }.build()
    }

    val Shuffle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Shuffle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 17f)
                lineTo(5.6f, 17f)
                curveTo(7.26f, 17f, 8.09f, 17f, 8.78f, 16.61f)
                curveTo(9.47f, 16.22f, 9.89f, 15.51f, 10.75f, 14.09f)
                lineTo(13.25f, 9.91f)
                curveTo(14.11f, 8.49f, 14.53f, 7.78f, 15.22f, 7.39f)
                curveTo(15.91f, 7f, 16.74f, 7f, 18.4f, 7f)
                lineTo(22f, 7f)
                moveTo(20f, 5f)
                lineTo(22f, 7f)
                lineTo(20f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 7f)
                lineTo(6.67f, 7f)
                curveTo(7.28f, 7f, 7.59f, 7f, 7.87f, 7.06f)
                curveTo(8.51f, 7.18f, 9.1f, 7.51f, 9.53f, 7.99f)
                curveTo(9.73f, 8.21f, 9.88f, 8.47f, 10.2f, 9f)
                moveTo(22f, 17f)
                lineTo(17.33f, 17f)
                curveTo(16.72f, 17f, 16.41f, 17f, 16.13f, 16.94f)
                curveTo(15.49f, 16.82f, 14.9f, 16.49f, 14.47f, 16.01f)
                curveTo(14.27f, 15.79f, 14.12f, 15.53f, 13.8f, 15f)
                moveTo(20f, 19f)
                lineTo(22f, 17f)
                lineTo(20f, 15f)
            }
        }.build()
    }

    val SlidersHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:SlidersHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 14f)
                curveTo(11.16f, 14f, 12.5f, 15.34f, 12.5f, 17f)
                curveTo(12.5f, 18.66f, 11.16f, 20f, 9.5f, 20f)
                curveTo(7.84f, 20f, 6.5f, 18.66f, 6.5f, 17f)
                curveTo(6.5f, 15.34f, 7.84f, 14f, 9.5f, 14f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 4f)
                curveTo(12.84f, 4f, 11.5f, 5.34f, 11.5f, 7f)
                curveTo(11.5f, 8.66f, 12.84f, 10f, 14.5f, 10f)
                curveTo(16.16f, 10f, 17.5f, 8.66f, 17.5f, 7f)
                curveTo(17.5f, 5.34f, 16.16f, 4f, 14.5f, 4f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 16.96f)
                lineTo(22f, 16.96f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 6.96f)
                lineTo(2f, 6.96f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 16.96f)
                lineTo(4f, 16.96f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 6.96f)
                lineTo(20f, 6.96f)
            }
        }.build()
    }

    val Smartphone: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Smartphone", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 22f)
                curveTo(8.23f, 22f, 6.34f, 22f, 5.17f, 20.83f)
                curveTo(4f, 19.66f, 4f, 17.77f, 4f, 14f)
                lineTo(4f, 10f)
                curveTo(4f, 6.23f, 4f, 4.34f, 5.17f, 3.17f)
                curveTo(6.34f, 2f, 8.23f, 2f, 12f, 2f)
                curveTo(15.77f, 2f, 17.66f, 2f, 18.83f, 3.17f)
                curveTo(20f, 4.34f, 20f, 6.23f, 20f, 10f)
                lineTo(20f, 14f)
                curveTo(20f, 17.77f, 20f, 19.66f, 18.83f, 20.83f)
                curveTo(17.66f, 22f, 15.77f, 22f, 12f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 19f)
                lineTo(9f, 19f)
            }
        }.build()
    }

    val SquareArrowOutUpRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:SquareArrowOutUpRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 11f)
                lineTo(22f, 2f)
                moveTo(22f, 7.34f)
                lineTo(22f, 2f)
                lineTo(16.66f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 12f)
                curveTo(22f, 16.71f, 22f, 19.07f, 20.54f, 20.54f)
                curveTo(19.07f, 22f, 16.71f, 22f, 12f, 22f)
                curveTo(7.29f, 22f, 4.93f, 22f, 3.46f, 20.54f)
                curveTo(2f, 19.07f, 2f, 16.71f, 2f, 12f)
                curveTo(2f, 7.29f, 2f, 4.93f, 3.46f, 3.46f)
                curveTo(4.93f, 2f, 7.29f, 2f, 12f, 2f)
            }
        }.build()
    }

    val SquareDashed: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:SquareDashed", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.62f, 2.4f)
                curveTo(19.41f, 2.62f, 20.03f, 2.95f, 20.54f, 3.46f)
                curveTo(21.05f, 3.97f, 21.38f, 4.59f, 21.59f, 5.38f)
                moveTo(14.22f, 2.01f)
                curveTo(13.55f, 2f, 12.81f, 2f, 12f, 2f)
                curveTo(11.19f, 2f, 10.45f, 2f, 9.78f, 2.01f)
                moveTo(21.6f, 18.62f)
                curveTo(21.38f, 19.41f, 21.05f, 20.02f, 20.54f, 20.54f)
                curveTo(20.03f, 21.05f, 19.41f, 21.38f, 18.62f, 21.59f)
                moveTo(21.99f, 14.22f)
                curveTo(22f, 13.55f, 22f, 12.81f, 22f, 12f)
                curveTo(22f, 11.19f, 22f, 10.45f, 21.99f, 9.78f)
                moveTo(5.38f, 21.6f)
                curveTo(4.59f, 21.38f, 3.98f, 21.05f, 3.46f, 20.54f)
                curveTo(2.95f, 20.03f, 2.62f, 19.41f, 2.41f, 18.62f)
                moveTo(9.78f, 21.99f)
                curveTo(10.45f, 22f, 11.19f, 22f, 12f, 22f)
                curveTo(12.81f, 22f, 13.55f, 22f, 14.22f, 21.99f)
                moveTo(2.4f, 5.38f)
                curveTo(2.62f, 4.59f, 2.95f, 3.98f, 3.46f, 3.46f)
                curveTo(3.97f, 2.95f, 4.59f, 2.62f, 5.38f, 2.41f)
                moveTo(2.01f, 9.78f)
                curveTo(2f, 10.45f, 2f, 11.19f, 2f, 12f)
                curveTo(2f, 12.81f, 2f, 13.55f, 2.01f, 14.22f)
            }
        }.build()
    }

    val Star: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Star", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.68f, 7.63f)
                lineTo(6.04f, 7.77f)
                curveTo(3.58f, 8.33f, 2.35f, 8.61f, 2.06f, 9.55f)
                curveTo(1.76f, 10.49f, 2.6f, 11.47f, 4.28f, 13.43f)
                lineTo(4.71f, 13.94f)
                curveTo(5.19f, 14.49f, 5.43f, 14.77f, 5.54f, 15.12f)
                curveTo(5.64f, 15.46f, 5.61f, 15.83f, 5.53f, 16.58f)
                lineTo(5.47f, 17.25f)
                curveTo(5.22f, 19.87f, 5.09f, 21.18f, 5.86f, 21.76f)
                curveTo(6.62f, 22.34f, 7.77f, 21.81f, 10.08f, 20.75f)
                lineTo(10.67f, 20.48f)
                curveTo(11.33f, 20.18f, 11.65f, 20.02f, 12f, 20.02f)
                curveTo(12.35f, 20.02f, 12.67f, 20.18f, 13.33f, 20.48f)
                lineTo(13.92f, 20.75f)
                curveTo(16.23f, 21.81f, 17.38f, 22.34f, 18.14f, 21.76f)
                curveTo(18.91f, 21.18f, 18.78f, 19.87f, 18.53f, 17.25f)
                lineTo(18.46f, 16.58f)
                curveTo(18.39f, 15.83f, 18.36f, 15.46f, 18.46f, 15.12f)
                curveTo(18.57f, 14.77f, 18.81f, 14.49f, 19.29f, 13.94f)
                lineTo(19.72f, 13.43f)
                curveTo(21.4f, 11.47f, 22.24f, 10.49f, 21.94f, 9.55f)
                curveTo(21.65f, 8.61f, 20.42f, 8.33f, 17.96f, 7.77f)
                lineTo(17.32f, 7.63f)
                curveTo(16.63f, 7.47f, 16.28f, 7.39f, 16f, 7.18f)
                curveTo(15.71f, 6.96f, 15.53f, 6.64f, 15.17f, 6f)
                lineTo(14.85f, 5.41f)
                curveTo(13.58f, 3.14f, 12.95f, 2f, 12f, 2f)
                curveTo(11.05f, 2f, 10.42f, 3.14f, 9.15f, 5.41f)
                lineTo(8.83f, 6f)
                curveTo(8.47f, 6.64f, 8.29f, 6.96f, 8f, 7.18f)
                curveTo(7.72f, 7.39f, 7.37f, 7.47f, 6.68f, 7.63f)
                close()
            }
        }.build()
    }

    val Timer: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Timer", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(21f, 13f)
                curveTo(21f, 17.97f, 16.97f, 22f, 12f, 22f)
                curveTo(7.03f, 22f, 3f, 17.97f, 3f, 13f)
                curveTo(3f, 8.03f, 7.03f, 4f, 12f, 4f)
                curveTo(16.97f, 4f, 21f, 8.03f, 21f, 13f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 13f)
                lineTo(12f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 2f)
                lineTo(14f, 2f)
            }
        }.build()
    }

    val Trash2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Trash2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.5f, 6f)
                lineTo(3.5f, 6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.83f, 8.5f)
                lineTo(18.37f, 15.4f)
                curveTo(18.2f, 18.05f, 18.11f, 19.38f, 17.24f, 20.19f)
                curveTo(16.38f, 21f, 15.05f, 21f, 12.39f, 21f)
                lineTo(11.61f, 21f)
                curveTo(8.95f, 21f, 7.62f, 21f, 6.76f, 20.19f)
                curveTo(5.89f, 19.38f, 5.8f, 18.05f, 5.63f, 15.4f)
                lineTo(5.17f, 8.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 11f)
                lineTo(10f, 16f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.5f, 11f)
                lineTo(14f, 16f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.5f, 6f)
                curveTo(6.56f, 6f, 6.58f, 6f, 6.61f, 6f)
                curveTo(7.43f, 5.98f, 8.16f, 5.45f, 8.44f, 4.68f)
                curveTo(8.45f, 4.66f, 8.46f, 4.63f, 8.47f, 4.58f)
                lineTo(8.57f, 4.29f)
                lineTo(8.57f, 4.29f)
                curveTo(8.65f, 4.04f, 8.7f, 3.91f, 8.75f, 3.81f)
                curveTo(8.97f, 3.39f, 9.38f, 3.09f, 9.84f, 3.02f)
                curveTo(9.96f, 3f, 10.09f, 3f, 10.36f, 3f)
                lineTo(13.64f, 3f)
                curveTo(13.91f, 3f, 14.04f, 3f, 14.16f, 3.02f)
                curveTo(14.62f, 3.09f, 15.03f, 3.39f, 15.25f, 3.81f)
                curveTo(15.3f, 3.91f, 15.35f, 4.04f, 15.43f, 4.29f)
                lineTo(15.53f, 4.58f)
                lineTo(15.53f, 4.58f)
                curveTo(15.54f, 4.63f, 15.55f, 4.66f, 15.56f, 4.68f)
                curveTo(15.84f, 5.45f, 16.57f, 5.98f, 17.39f, 6f)
                curveTo(17.42f, 6f, 17.44f, 6f, 17.5f, 6f)
            }
        }.build()
    }

    val Type: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Type", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                lineTo(12f, 12f)
                curveTo(14.76f, 12f, 17f, 9.76f, 17f, 7f)
                curveTo(17f, 4.24f, 14.76f, 2f, 12f, 2f)
                lineTo(7.61f, 2f)
                curveTo(6.17f, 2f, 5f, 3.17f, 5f, 4.61f)
                lineTo(5f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 12f)
                lineTo(14f, 12f)
                curveTo(16.76f, 12f, 19f, 14.24f, 19f, 17f)
                curveTo(19f, 19.76f, 16.76f, 22f, 14f, 22f)
                lineTo(7.06f, 22f)
                curveTo(5.92f, 22f, 5f, 21.08f, 5f, 19.94f)
                lineTo(5f, 12f)
                close()
            }
        }.build()
    }

    val Upload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Upload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 9f)
                curveTo(19.18f, 9.01f, 20.35f, 9.11f, 21.12f, 9.88f)
                curveTo(22f, 10.76f, 22f, 12.17f, 22f, 15f)
                lineTo(22f, 16f)
                curveTo(22f, 18.83f, 22f, 20.24f, 21.12f, 21.12f)
                curveTo(20.24f, 22f, 18.83f, 22f, 16f, 22f)
                lineTo(16f, 22f)
                lineTo(8f, 22f)
                curveTo(5.17f, 22f, 3.76f, 22f, 2.88f, 21.12f)
                curveTo(2f, 20.24f, 2f, 18.83f, 2f, 16f)
                lineTo(2f, 15f)
                curveTo(2f, 12.17f, 2f, 10.76f, 2.88f, 9.88f)
                curveTo(3.65f, 9.11f, 4.82f, 9.01f, 7f, 9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 15f)
                lineTo(12f, 2f)
                moveTo(9f, 5.5f)
                lineTo(12f, 2f)
                lineTo(15f, 5.5f)
            }
        }.build()
    }

    val User: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:User", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 6f)
                arcTo(4f, 4f, 0f, true, true, 16f, 6f)
                arcTo(4f, 4f, 0f, true, true, 8f, 6f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 17.5f)
                curveTo(20f, 19.99f, 20f, 22f, 12f, 22f)
                curveTo(4f, 22f, 4f, 19.99f, 4f, 17.5f)
                curveTo(4f, 15.01f, 7.58f, 13f, 12f, 13f)
                curveTo(16.42f, 13f, 20f, 15.01f, 20f, 17.5f)
                close()
            }
        }.build()
    }

    val Users: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Users", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 6f)
                arcTo(4f, 4f, 0f, true, true, 13f, 6f)
                arcTo(4f, 4f, 0f, true, true, 5f, 6f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 9f)
                curveTo(16.66f, 9f, 18f, 7.66f, 18f, 6f)
                curveTo(18f, 4.34f, 16.66f, 3f, 15f, 3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 17f)
                arcTo(7f, 4f, 0f, true, true, 16f, 17f)
                arcTo(7f, 4f, 0f, true, true, 2f, 17f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 14f)
                curveTo(19.75f, 14.38f, 21f, 15.36f, 21f, 16.5f)
                curveTo(21f, 17.53f, 19.99f, 18.42f, 18.5f, 18.87f)
            }
        }.build()
    }

    val Wifi: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Wifi", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.67f, 15.89f)
                curveTo(10.51f, 13.91f, 13.49f, 13.91f, 15.33f, 15.89f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.33f, 12.29f)
                curveTo(9.01f, 8.32f, 14.98f, 8.32f, 18.67f, 12.29f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 8.7f)
                curveTo(7.52f, 2.74f, 16.48f, 2.74f, 22f, 8.7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.02f, 19.46f)
                lineTo(12.02f, 19.46f)
            }
        }.build()
    }

    val X: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:X", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.01f, 5f)
                lineTo(5.01f, 19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 19f)
                lineTo(5f, 5f)
            }
        }.build()
    }

    val Zap: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Zap", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.73f, 5.77f)
                lineTo(5.67f, 9.91f)
                curveTo(4.38f, 11.65f, 3.74f, 12.52f, 4.1f, 13.21f)
                curveTo(4.1f, 13.22f, 4.11f, 13.23f, 4.11f, 13.24f)
                curveTo(4.49f, 13.91f, 5.6f, 13.91f, 7.82f, 13.91f)
                curveTo(9.05f, 13.91f, 9.67f, 13.91f, 10.05f, 14.28f)
                lineTo(10.07f, 14.29f)
                curveTo(10.45f, 14.67f, 10.45f, 15.26f, 10.45f, 16.44f)
                lineTo(10.45f, 16.75f)
                curveTo(10.45f, 20.04f, 10.45f, 21.68f, 11.38f, 21.96f)
                curveTo(12.3f, 22.25f, 13.29f, 20.91f, 15.27f, 18.23f)
                lineTo(18.33f, 14.09f)
                curveTo(19.62f, 12.35f, 20.26f, 11.48f, 19.9f, 10.79f)
                curveTo(19.9f, 10.78f, 19.89f, 10.77f, 19.89f, 10.76f)
                curveTo(19.51f, 10.09f, 18.4f, 10.09f, 16.18f, 10.09f)
                curveTo(14.95f, 10.09f, 14.33f, 10.09f, 13.95f, 9.72f)
                lineTo(13.93f, 9.71f)
                curveTo(13.55f, 9.33f, 13.55f, 8.74f, 13.55f, 7.56f)
                lineTo(13.55f, 7.25f)
                curveTo(13.55f, 3.96f, 13.55f, 2.32f, 12.62f, 2.04f)
                curveTo(11.7f, 1.75f, 10.71f, 3.09f, 8.73f, 5.77f)
                close()
            }
        }.build()
    }

    val HeartFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:HeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFF000000))
            ) {
                moveTo(2f, 9.14f)
                curveTo(2f, 14f, 6.02f, 16.59f, 8.96f, 18.91f)
                curveTo(10f, 19.73f, 11f, 20.5f, 12f, 20.5f)
                curveTo(13f, 20.5f, 14f, 19.73f, 15.04f, 18.91f)
                curveTo(17.98f, 16.59f, 22f, 14f, 22f, 9.14f)
                curveTo(22f, 4.27f, 16.5f, 0.83f, 12f, 5.5f)
                curveTo(7.5f, 0.83f, 2f, 4.27f, 2f, 9.14f)
                close()
            }
        }.build()
    }

    val BookmarkFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:BookmarkFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFF000000)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(21f, 11.1f)
                lineTo(21f, 16.09f)
                curveTo(21f, 19.19f, 21f, 20.74f, 20.27f, 21.41f)
                curveTo(19.92f, 21.73f, 19.47f, 21.94f, 19f, 21.99f)
                curveTo(18.02f, 22.1f, 16.86f, 21.08f, 14.56f, 19.05f)
                curveTo(13.54f, 18.14f, 13.03f, 17.69f, 12.44f, 17.58f)
                curveTo(12.15f, 17.52f, 11.85f, 17.52f, 11.56f, 17.58f)
                curveTo(10.97f, 17.69f, 10.46f, 18.14f, 9.44f, 19.05f)
                curveTo(7.14f, 21.08f, 5.98f, 22.1f, 5f, 21.99f)
                curveTo(4.53f, 21.94f, 4.08f, 21.73f, 3.73f, 21.41f)
                curveTo(3f, 20.74f, 3f, 19.19f, 3f, 16.09f)
                lineTo(3f, 11.1f)
                curveTo(3f, 6.81f, 3f, 4.66f, 4.32f, 3.33f)
                curveTo(5.64f, 2f, 7.76f, 2f, 12f, 2f)
                curveTo(16.24f, 2f, 18.36f, 2f, 19.68f, 3.33f)
                curveTo(21f, 4.66f, 21f, 6.81f, 21f, 11.1f)
                close()
                moveTo(8.25f, 6f)
                curveTo(8.25f, 5.59f, 8.59f, 5.25f, 9f, 5.25f)
                lineTo(15f, 5.25f)
                curveTo(15.41f, 5.25f, 15.75f, 5.59f, 15.75f, 6f)
                curveTo(15.75f, 6.41f, 15.41f, 6.75f, 15f, 6.75f)
                lineTo(9f, 6.75f)
                curveTo(8.59f, 6.75f, 8.25f, 6.41f, 8.25f, 6f)
                close()
            }
        }.build()
    }

    val Play: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3f, 5.03f)
                lineTo(3f, 18.97f)
                curveTo(3f, 21.28f, 5.53f, 22.74f, 7.6f, 21.61f)
                lineTo(20.41f, 14.65f)
                curveTo(22.53f, 13.49f, 22.53f, 10.51f, 20.41f, 9.35f)
                lineTo(7.6f, 2.39f)
                curveTo(5.53f, 1.26f, 3f, 2.72f, 3f, 5.03f)
                close()
            }
        }.build()
    }

    val Pause: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 22f)
                curveTo(4.11f, 22f, 3.17f, 22f, 2.59f, 21.41f)
                curveTo(2f, 20.83f, 2f, 19.89f, 2f, 18f)
                lineTo(2f, 6f)
                curveTo(2f, 4.11f, 2f, 3.17f, 2.59f, 2.59f)
                curveTo(3.17f, 2f, 4.11f, 2f, 6f, 2f)
                curveTo(7.89f, 2f, 8.83f, 2f, 9.41f, 2.59f)
                curveTo(10f, 3.17f, 10f, 4.11f, 10f, 6f)
                lineTo(10f, 18f)
                curveTo(10f, 19.89f, 10f, 20.83f, 9.41f, 21.41f)
                curveTo(8.83f, 22f, 7.89f, 22f, 6f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 22f)
                curveTo(16.11f, 22f, 15.17f, 22f, 14.59f, 21.41f)
                curveTo(14f, 20.83f, 14f, 19.89f, 14f, 18f)
                lineTo(14f, 6f)
                curveTo(14f, 4.11f, 14f, 3.17f, 14.59f, 2.59f)
                curveTo(15.17f, 2f, 16.11f, 2f, 18f, 2f)
                curveTo(19.89f, 2f, 20.83f, 2f, 21.41f, 2.59f)
                curveTo(22f, 3.17f, 22f, 4.11f, 22f, 6f)
                lineTo(22f, 18f)
                curveTo(22f, 19.89f, 22f, 20.83f, 21.41f, 21.41f)
                curveTo(20.83f, 22f, 19.89f, 22f, 18f, 22f)
                close()
            }
        }.build()
    }

    val SkipForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:SkipForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 5.03f)
                lineTo(2f, 18.97f)
                curveTo(2f, 21.28f, 4.13f, 22.74f, 5.87f, 21.61f)
                lineTo(16.66f, 14.65f)
                curveTo(18.45f, 13.49f, 18.45f, 10.51f, 16.66f, 9.35f)
                lineTo(5.87f, 2.39f)
                curveTo(4.13f, 1.26f, 2f, 2.72f, 2f, 5.03f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 5f)
                lineTo(22f, 19f)
            }
        }.build()
    }

    val SkipBack: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:SkipBack", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 5.03f)
                lineTo(22f, 18.97f)
                curveTo(22f, 21.28f, 19.87f, 22.74f, 18.13f, 21.61f)
                lineTo(7.34f, 14.65f)
                curveTo(5.55f, 13.49f, 5.55f, 10.51f, 7.34f, 9.35f)
                lineTo(18.13f, 2.39f)
                curveTo(19.87f, 1.26f, 22f, 2.72f, 22f, 5.03f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(2f, 5f)
                lineTo(2f, 19f)
            }
        }.build()
    }

    val Volume2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Volume2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(1.5f, 12f)
                curveTo(1.5f, 12.32f, 1.51f, 12.67f, 1.53f, 13.03f)
                curveTo(1.61f, 14.24f, 1.65f, 14.84f, 1.96f, 15.42f)
                curveTo(2.24f, 15.95f, 2.79f, 16.47f, 3.34f, 16.72f)
                curveTo(3.94f, 17f, 4.63f, 17f, 6f, 17f)
                curveTo(6.51f, 17f, 6.77f, 17f, 7.02f, 17.04f)
                curveTo(7.26f, 17.08f, 7.5f, 17.15f, 7.73f, 17.26f)
                curveTo(7.96f, 17.36f, 8.17f, 17.5f, 8.6f, 17.78f)
                lineTo(8.82f, 17.92f)
                curveTo(11.36f, 19.6f, 12.63f, 20.44f, 13.7f, 20.07f)
                curveTo(13.9f, 20f, 14.1f, 19.9f, 14.28f, 19.78f)
                curveTo(15.2f, 19.13f, 15.27f, 17.62f, 15.41f, 14.61f)
                curveTo(15.46f, 13.49f, 15.5f, 12.53f, 15.5f, 12f)
                curveTo(15.5f, 11.47f, 15.46f, 10.51f, 15.41f, 9.39f)
                curveTo(15.27f, 6.38f, 15.2f, 4.87f, 14.28f, 4.22f)
                curveTo(14.1f, 4.1f, 13.9f, 3.99f, 13.7f, 3.92f)
                curveTo(12.63f, 3.56f, 11.36f, 4.4f, 8.82f, 6.08f)
                lineTo(8.6f, 6.22f)
                curveTo(8.17f, 6.5f, 7.96f, 6.64f, 7.73f, 6.74f)
                curveTo(7.5f, 6.84f, 7.26f, 6.92f, 7.02f, 6.96f)
                curveTo(6.77f, 7f, 6.51f, 7f, 6f, 7f)
                curveTo(4.63f, 7f, 3.94f, 7f, 3.34f, 7.28f)
                curveTo(2.79f, 7.53f, 2.24f, 8.05f, 1.96f, 8.58f)
                curveTo(1.65f, 9.16f, 1.61f, 9.76f, 1.53f, 10.97f)
                curveTo(1.51f, 11.33f, 1.5f, 11.68f, 1.5f, 12f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 6f)
                curveTo(20f, 6f, 21.5f, 7.8f, 21.5f, 12f)
                curveTo(21.5f, 16.2f, 20f, 18f, 20f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18f, 9f)
                curveTo(18f, 9f, 18.5f, 9.9f, 18.5f, 12f)
                curveTo(18.5f, 14.1f, 18f, 15f, 18f, 15f)
            }
        }.build()
    }

    val VolumeX: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:VolumeX", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.97f, 17.03f)
                curveTo(6.73f, 17f, 6.48f, 17f, 6f, 17f)
                curveTo(4.63f, 17f, 3.94f, 17f, 3.34f, 16.72f)
                curveTo(2.79f, 16.47f, 2.24f, 15.95f, 1.96f, 15.42f)
                curveTo(1.65f, 14.84f, 1.61f, 14.24f, 1.53f, 13.03f)
                curveTo(1.51f, 12.67f, 1.5f, 12.32f, 1.5f, 12f)
                curveTo(1.5f, 11.68f, 1.51f, 11.33f, 1.53f, 10.97f)
                curveTo(1.61f, 9.76f, 1.65f, 9.16f, 1.96f, 8.58f)
                curveTo(2.24f, 8.05f, 2.79f, 7.53f, 3.34f, 7.28f)
                curveTo(3.94f, 7f, 4.63f, 7f, 6f, 7f)
                curveTo(6.51f, 7f, 6.77f, 7f, 7.02f, 6.96f)
                curveTo(7.26f, 6.92f, 7.5f, 6.84f, 7.73f, 6.74f)
                curveTo(7.96f, 6.64f, 8.17f, 6.5f, 8.6f, 6.22f)
                lineTo(8.6f, 6.22f)
                lineTo(8.82f, 6.08f)
                curveTo(11.36f, 4.4f, 12.63f, 3.56f, 13.7f, 3.92f)
                curveTo(13.9f, 3.99f, 14.1f, 4.1f, 14.28f, 4.22f)
                curveTo(15.12f, 4.81f, 15.25f, 6.12f, 15.38f, 8.62f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.25f, 18.21f)
                curveTo(11.51f, 19.69f, 12.69f, 20.42f, 13.7f, 20.07f)
                curveTo(13.91f, 20f, 14.1f, 19.9f, 14.28f, 19.78f)
                curveTo(15.2f, 19.13f, 15.27f, 17.62f, 15.41f, 14.61f)
                lineTo(15.41f, 14.61f)
                curveTo(15.47f, 13.49f, 15.5f, 12.53f, 15.5f, 12f)
                lineTo(15.5f, 11.95f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.53f, 6.92f)
                curveTo(20.97f, 7.84f, 21.5f, 9.49f, 21.5f, 12f)
                curveTo(21.5f, 16.2f, 20f, 18f, 20f, 18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.13f, 9.32f)
                curveTo(18.28f, 9.74f, 18.5f, 10.61f, 18.5f, 12f)
                curveTo(18.5f, 14.1f, 18f, 15f, 18f, 15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(22f, 2f)
                lineTo(2f, 22f)
            }
        }.build()
    }

    val ArrowUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ArrowUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 20f)
                lineTo(12f, 4f)
                moveTo(6f, 10f)
                lineTo(12f, 4f)
                lineTo(18f, 10f)
            }
        }.build()
    }

    val ArrowDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:ArrowDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 4f)
                lineTo(12f, 20f)
                moveTo(6f, 14f)
                lineTo(12f, 20f)
                lineTo(18f, 14f)
            }
        }.build()
    }

    val QrCode: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:QrCode", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFFFFF))
            ) {
                moveTo(5f, 17.75f)
                curveTo(5f, 17.23f, 5f, 16.98f, 5.13f, 16.79f)
                curveTo(5.17f, 16.73f, 5.23f, 16.67f, 5.29f, 16.63f)
                curveTo(5.48f, 16.5f, 5.73f, 16.5f, 6.25f, 16.5f)
                curveTo(6.77f, 16.5f, 7.02f, 16.5f, 7.21f, 16.63f)
                curveTo(7.27f, 16.67f, 7.33f, 16.73f, 7.37f, 16.79f)
                curveTo(7.5f, 16.98f, 7.5f, 17.23f, 7.5f, 17.75f)
                curveTo(7.5f, 18.27f, 7.5f, 18.52f, 7.37f, 18.71f)
                curveTo(7.33f, 18.77f, 7.27f, 18.83f, 7.21f, 18.87f)
                curveTo(7.02f, 19f, 6.77f, 19f, 6.25f, 19f)
                curveTo(5.73f, 19f, 5.48f, 19f, 5.29f, 18.87f)
                curveTo(5.23f, 18.83f, 5.17f, 18.77f, 5.13f, 18.71f)
                curveTo(5f, 18.52f, 5f, 18.27f, 5f, 17.75f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF))
            ) {
                moveTo(5f, 6.25f)
                curveTo(5f, 5.73f, 5f, 5.48f, 5.13f, 5.29f)
                curveTo(5.17f, 5.23f, 5.23f, 5.17f, 5.29f, 5.13f)
                curveTo(5.48f, 5f, 5.73f, 5f, 6.25f, 5f)
                curveTo(6.77f, 5f, 7.02f, 5f, 7.21f, 5.13f)
                curveTo(7.27f, 5.17f, 7.33f, 5.23f, 7.37f, 5.29f)
                curveTo(7.5f, 5.48f, 7.5f, 5.73f, 7.5f, 6.25f)
                curveTo(7.5f, 6.77f, 7.5f, 7.02f, 7.37f, 7.21f)
                curveTo(7.33f, 7.27f, 7.27f, 7.33f, 7.21f, 7.37f)
                curveTo(7.02f, 7.5f, 6.77f, 7.5f, 6.25f, 7.5f)
                curveTo(5.73f, 7.5f, 5.48f, 7.5f, 5.29f, 7.37f)
                curveTo(5.23f, 7.33f, 5.17f, 7.27f, 5.13f, 7.21f)
                curveTo(5f, 7.02f, 5f, 6.77f, 5f, 6.25f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF))
            ) {
                moveTo(16.5f, 6.25f)
                curveTo(16.5f, 5.73f, 16.5f, 5.48f, 16.63f, 5.29f)
                curveTo(16.67f, 5.23f, 16.73f, 5.17f, 16.79f, 5.13f)
                curveTo(16.98f, 5f, 17.23f, 5f, 17.75f, 5f)
                curveTo(18.27f, 5f, 18.52f, 5f, 18.71f, 5.13f)
                curveTo(18.77f, 5.17f, 18.83f, 5.23f, 18.87f, 5.29f)
                curveTo(19f, 5.48f, 19f, 5.73f, 19f, 6.25f)
                curveTo(19f, 6.77f, 19f, 7.02f, 18.87f, 7.21f)
                curveTo(18.83f, 7.27f, 18.77f, 7.33f, 18.71f, 7.37f)
                curveTo(18.52f, 7.5f, 18.27f, 7.5f, 17.75f, 7.5f)
                curveTo(17.23f, 7.5f, 16.98f, 7.5f, 16.79f, 7.37f)
                curveTo(16.73f, 7.33f, 16.67f, 7.27f, 16.63f, 7.21f)
                curveTo(16.5f, 7.02f, 16.5f, 6.77f, 16.5f, 6.25f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.1f, 22f)
                curveTo(5.14f, 22f, 4.15f, 22f, 3.43f, 21.56f)
                curveTo(3.03f, 21.31f, 2.69f, 20.97f, 2.44f, 20.57f)
                curveTo(2f, 19.85f, 2f, 18.86f, 2f, 16.9f)
                curveTo(2f, 15.59f, 2f, 14.94f, 2.29f, 14.46f)
                curveTo(2.46f, 14.19f, 2.69f, 13.96f, 2.96f, 13.79f)
                curveTo(3.44f, 13.5f, 4.09f, 13.5f, 5.4f, 13.5f)
                lineTo(6.5f, 13.5f)
                curveTo(8.39f, 13.5f, 9.33f, 13.5f, 9.91f, 14.09f)
                curveTo(10.5f, 14.67f, 10.5f, 15.61f, 10.5f, 17.5f)
                lineTo(10.5f, 18.6f)
                curveTo(10.5f, 19.91f, 10.5f, 20.56f, 10.21f, 21.05f)
                curveTo(10.04f, 21.31f, 9.81f, 21.54f, 9.54f, 21.71f)
                curveTo(9.06f, 22f, 8.41f, 22f, 7.1f, 22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.5f, 10.5f)
                lineTo(18.6f, 10.5f)
                curveTo(19.91f, 10.5f, 20.56f, 10.5f, 21.05f, 10.21f)
                curveTo(21.31f, 10.04f, 21.54f, 9.81f, 21.71f, 9.54f)
                curveTo(22f, 9.06f, 22f, 8.41f, 22f, 7.1f)
                curveTo(22f, 5.14f, 22f, 4.15f, 21.56f, 3.43f)
                curveTo(21.31f, 3.03f, 20.97f, 2.69f, 20.57f, 2.44f)
                curveTo(19.85f, 2f, 18.86f, 2f, 16.9f, 2f)
                curveTo(15.59f, 2f, 14.94f, 2f, 14.46f, 2.29f)
                curveTo(14.19f, 2.46f, 13.96f, 2.69f, 13.79f, 2.96f)
                curveTo(13.5f, 3.44f, 13.5f, 4.09f, 13.5f, 5.4f)
                lineTo(13.5f, 6.5f)
                curveTo(13.5f, 8.39f, 13.5f, 9.33f, 14.09f, 9.91f)
                curveTo(14.67f, 10.5f, 15.61f, 10.5f, 17.5f, 10.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19f, 13.5f)
                lineTo(17f, 13.5f)
                curveTo(15.6f, 13.5f, 14.89f, 13.5f, 14.39f, 13.84f)
                curveTo(14.17f, 13.98f, 13.98f, 14.17f, 13.84f, 14.39f)
                curveTo(13.5f, 14.89f, 13.5f, 15.6f, 13.5f, 17f)
                moveTo(13.5f, 19f)
                lineTo(13.5f, 22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17f, 22f)
                lineTo(19f, 22f)
                curveTo(19.93f, 22f, 20.4f, 22f, 20.77f, 21.85f)
                curveTo(21.26f, 21.64f, 21.64f, 21.26f, 21.85f, 20.77f)
                curveTo(22f, 20.4f, 22f, 19.93f, 22f, 19f)
                moveTo(22f, 17f)
                lineTo(22f, 13.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.4f, 10.5f)
                lineTo(6.5f, 10.5f)
                curveTo(8.39f, 10.5f, 9.33f, 10.5f, 9.91f, 9.91f)
                curveTo(10.5f, 9.33f, 10.5f, 8.39f, 10.5f, 6.5f)
                lineTo(10.5f, 5.4f)
                curveTo(10.5f, 4.09f, 10.5f, 3.44f, 10.21f, 2.96f)
                curveTo(10.04f, 2.69f, 9.81f, 2.46f, 9.54f, 2.29f)
                curveTo(9.06f, 2f, 8.41f, 2f, 7.1f, 2f)
                curveTo(5.14f, 2f, 4.15f, 2f, 3.43f, 2.44f)
                curveTo(3.03f, 2.69f, 2.69f, 3.03f, 2.44f, 3.43f)
                curveTo(2f, 4.15f, 2f, 5.14f, 2f, 7.1f)
                curveTo(2f, 8.41f, 2f, 9.06f, 2.29f, 9.54f)
                curveTo(2.46f, 9.81f, 2.69f, 10.04f, 2.96f, 10.21f)
                curveTo(3.44f, 10.5f, 4.09f, 10.5f, 5.4f, 10.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.25f, 19f)
                curveTo(5.73f, 19f, 5.48f, 19f, 5.29f, 18.87f)
                curveTo(5.23f, 18.83f, 5.17f, 18.77f, 5.13f, 18.71f)
                curveTo(5f, 18.52f, 5f, 18.27f, 5f, 17.75f)
                curveTo(5f, 17.23f, 5f, 16.98f, 5.13f, 16.79f)
                curveTo(5.17f, 16.73f, 5.23f, 16.67f, 5.29f, 16.63f)
                curveTo(5.48f, 16.5f, 5.73f, 16.5f, 6.25f, 16.5f)
                curveTo(6.77f, 16.5f, 7.02f, 16.5f, 7.21f, 16.63f)
                curveTo(7.27f, 16.67f, 7.33f, 16.73f, 7.37f, 16.79f)
                curveTo(7.5f, 16.98f, 7.5f, 17.23f, 7.5f, 17.75f)
                curveTo(7.5f, 18.27f, 7.5f, 18.52f, 7.37f, 18.71f)
                curveTo(7.33f, 18.77f, 7.27f, 18.83f, 7.21f, 18.87f)
                curveTo(7.02f, 19f, 6.77f, 19f, 6.25f, 19f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.25f, 7.5f)
                curveTo(5.73f, 7.5f, 5.48f, 7.5f, 5.29f, 7.37f)
                curveTo(5.23f, 7.33f, 5.17f, 7.27f, 5.13f, 7.21f)
                curveTo(5f, 7.02f, 5f, 6.77f, 5f, 6.25f)
                curveTo(5f, 5.73f, 5f, 5.48f, 5.13f, 5.29f)
                curveTo(5.17f, 5.23f, 5.23f, 5.17f, 5.29f, 5.13f)
                curveTo(5.48f, 5f, 5.73f, 5f, 6.25f, 5f)
                curveTo(6.77f, 5f, 7.02f, 5f, 7.21f, 5.13f)
                curveTo(7.27f, 5.17f, 7.33f, 5.23f, 7.37f, 5.29f)
                curveTo(7.5f, 5.48f, 7.5f, 5.73f, 7.5f, 6.25f)
                curveTo(7.5f, 6.77f, 7.5f, 7.02f, 7.37f, 7.21f)
                curveTo(7.33f, 7.27f, 7.27f, 7.33f, 7.21f, 7.37f)
                curveTo(7.02f, 7.5f, 6.77f, 7.5f, 6.25f, 7.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 3f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.75f, 7.5f)
                curveTo(17.23f, 7.5f, 16.98f, 7.5f, 16.79f, 7.37f)
                curveTo(16.73f, 7.33f, 16.67f, 7.27f, 16.63f, 7.21f)
                curveTo(16.5f, 7.02f, 16.5f, 6.77f, 16.5f, 6.25f)
                curveTo(16.5f, 5.73f, 16.5f, 5.48f, 16.63f, 5.29f)
                curveTo(16.67f, 5.23f, 16.73f, 5.17f, 16.79f, 5.13f)
                curveTo(16.98f, 5f, 17.23f, 5f, 17.75f, 5f)
                curveTo(18.27f, 5f, 18.52f, 5f, 18.71f, 5.13f)
                curveTo(18.77f, 5.17f, 18.83f, 5.23f, 18.87f, 5.29f)
                curveTo(19f, 5.48f, 19f, 5.73f, 19f, 6.25f)
                curveTo(19f, 6.77f, 19f, 7.02f, 18.87f, 7.21f)
                curveTo(18.83f, 7.27f, 18.77f, 7.33f, 18.71f, 7.37f)
                curveTo(18.52f, 7.5f, 18.27f, 7.5f, 17.75f, 7.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.75f, 17.75f)
                curveTo(16.75f, 17.35f, 16.75f, 17.15f, 16.85f, 17f)
                curveTo(16.89f, 16.94f, 16.94f, 16.89f, 17f, 16.85f)
                curveTo(17.15f, 16.75f, 17.35f, 16.75f, 17.75f, 16.75f)
                curveTo(18.15f, 16.75f, 18.35f, 16.75f, 18.5f, 16.85f)
                curveTo(18.56f, 16.89f, 18.61f, 16.94f, 18.65f, 17f)
                curveTo(18.75f, 17.15f, 18.75f, 17.35f, 18.75f, 17.75f)
                curveTo(18.75f, 18.15f, 18.75f, 18.35f, 18.65f, 18.5f)
                curveTo(18.61f, 18.56f, 18.56f, 18.61f, 18.5f, 18.65f)
                curveTo(18.35f, 18.75f, 18.15f, 18.75f, 17.75f, 18.75f)
                curveTo(17.35f, 18.75f, 17.15f, 18.75f, 17f, 18.65f)
                curveTo(16.94f, 18.61f, 16.89f, 18.56f, 16.85f, 18.5f)
                curveTo(16.75f, 18.35f, 16.75f, 18.15f, 16.75f, 17.75f)
                close()
            }
        }.build()
    }

    val Send: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Send", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.64f, 15.67f)
                lineTo(20.35f, 10.52f)
                curveTo(21.85f, 6.02f, 22.6f, 3.77f, 21.41f, 2.59f)
                curveTo(20.23f, 1.4f, 17.98f, 2.15f, 13.48f, 3.65f)
                lineTo(8.33f, 5.36f)
                curveTo(4.7f, 6.57f, 2.88f, 7.18f, 2.37f, 8.07f)
                arcTo(2.72f, 2.72f, 0f, false, false, 2.37f, 10.8f)
                curveTo(2.89f, 11.69f, 4.7f, 12.29f, 8.33f, 13.5f)
                curveTo(8.91f, 13.7f, 9.21f, 13.79f, 9.45f, 13.96f)
                curveTo(9.69f, 14.11f, 9.89f, 14.32f, 10.05f, 14.55f)
                curveTo(10.21f, 14.8f, 10.31f, 15.09f, 10.5f, 15.67f)
                curveTo(11.71f, 19.3f, 12.32f, 21.12f, 13.2f, 21.63f)
                arcTo(2.72f, 2.72f, 0f, false, false, 15.93f, 21.63f)
                curveTo(16.82f, 21.12f, 17.43f, 19.3f, 18.64f, 15.67f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF000000))
            ) {
                moveTo(16.21f, 8.85f)
                arcTo(0.75f, 0.75f, 0f, false, false, 15.16f, 7.78f)
                close()
                moveTo(10.66f, 14.34f)
                lineTo(16.21f, 8.85f)
                lineTo(15.16f, 7.78f)
                lineTo(9.61f, 13.27f)
                close()
            }
        }.build()
    }

    val LogOut: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:LogOut", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 7f)
                curveTo(9.01f, 4.82f, 9.11f, 3.65f, 9.88f, 2.88f)
                curveTo(10.76f, 2f, 12.17f, 2f, 15f, 2f)
                lineTo(16f, 2f)
                curveTo(18.83f, 2f, 20.24f, 2f, 21.12f, 2.88f)
                curveTo(22f, 3.76f, 22f, 5.17f, 22f, 8f)
                lineTo(22f, 16f)
                curveTo(22f, 18.83f, 22f, 20.24f, 21.12f, 21.12f)
                curveTo(20.24f, 22f, 18.83f, 22f, 16f, 22f)
                lineTo(15f, 22f)
                curveTo(12.17f, 22f, 10.76f, 22f, 9.88f, 21.12f)
                curveTo(9.11f, 20.35f, 9.01f, 19.18f, 9f, 17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15f, 12f)
                lineTo(2f, 12f)
                moveTo(5.5f, 15f)
                lineTo(2f, 12f)
                lineTo(5.5f, 9f)
            }
        }.build()
    }

    val Reply: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Reply", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 17f)
                lineTo(4.5f, 12f)
                lineTo(9.5f, 7f)
                moveTo(4.5f, 12f)
                lineTo(14.5f, 12f)
                curveTo(16.17f, 12f, 19.5f, 13f, 19.5f, 17f)
            }
        }.build()
    }

    val Crown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Crown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20f, 10.5f)
                lineTo(19.98f, 10.5f)
                curveTo(19.54f, 10.49f, 19.14f, 10.29f, 18.86f, 9.98f)
                curveTo(18.64f, 9.72f, 18.5f, 9.37f, 18.5f, 9f)
                curveTo(18.5f, 8.17f, 19.17f, 7.5f, 20f, 7.5f)
                curveTo(20.83f, 7.5f, 21.5f, 8.17f, 21.5f, 9f)
                curveTo(21.5f, 9.83f, 20.83f, 10.5f, 20f, 10.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.98f, 10.5f)
                curveTo(20.03f, 10.88f, 19.97f, 11.48f, 19.87f, 12.39f)
                lineTo(19.69f, 14.09f)
                curveTo(19.39f, 16.9f, 19.23f, 19.31f, 18.29f, 20.15f)
                curveTo(17.34f, 21f, 15.92f, 21f, 13.09f, 21f)
                lineTo(10.91f, 21f)
                curveTo(8.08f, 21f, 6.66f, 21f, 5.71f, 20.15f)
                curveTo(4.77f, 19.31f, 4.61f, 16.9f, 4.31f, 14.09f)
                lineTo(4.13f, 12.39f)
                curveTo(4.03f, 11.48f, 3.97f, 10.88f, 4.02f, 10.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.02f, 10.5f)
                lineTo(4f, 10.5f)
                curveTo(3.17f, 10.5f, 2.5f, 9.83f, 2.5f, 9f)
                curveTo(2.5f, 8.17f, 3.17f, 7.5f, 4f, 7.5f)
                curveTo(4.83f, 7.5f, 5.5f, 8.17f, 5.5f, 9f)
                curveTo(5.5f, 9.37f, 5.36f, 9.72f, 5.14f, 9.98f)
                curveTo(4.86f, 10.29f, 4.46f, 10.49f, 4.02f, 10.5f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.09f, 6.78f)
                curveTo(10.93f, 7.04f, 10.76f, 7.35f, 10.55f, 7.73f)
                lineTo(10.55f, 7.73f)
                lineTo(8.76f, 10.93f)
                curveTo(8.42f, 11.54f, 8.25f, 11.85f, 8f, 11.96f)
                curveTo(7.86f, 12.02f, 7.7f, 12.04f, 7.55f, 12.02f)
                curveTo(7.27f, 11.98f, 7.02f, 11.74f, 6.53f, 11.25f)
                lineTo(6.53f, 11.25f)
                curveTo(5.89f, 10.61f, 5.46f, 10.18f, 5.14f, 9.98f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 7f)
                curveTo(11.67f, 7f, 11.36f, 6.92f, 11.09f, 6.78f)
                curveTo(10.44f, 6.45f, 10f, 5.78f, 10f, 5f)
                curveTo(10f, 3.9f, 10.9f, 3f, 12f, 3f)
                curveTo(13.1f, 3f, 14f, 3.9f, 14f, 5f)
                curveTo(14f, 5.78f, 13.56f, 6.45f, 12.91f, 6.78f)
                curveTo(12.64f, 6.92f, 12.33f, 7f, 12f, 7f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.91f, 6.78f)
                curveTo(13.07f, 7.04f, 13.24f, 7.35f, 13.45f, 7.73f)
                lineTo(15.24f, 10.93f)
                curveTo(15.58f, 11.54f, 15.75f, 11.85f, 16f, 11.96f)
                curveTo(16.14f, 12.02f, 16.3f, 12.04f, 16.45f, 12.02f)
                curveTo(16.73f, 11.98f, 16.98f, 11.74f, 17.47f, 11.25f)
                curveTo(18.11f, 10.61f, 18.54f, 10.18f, 18.86f, 9.98f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5f, 17.5f)
                lineTo(19f, 17.5f)
            }
        }.build()
    }

    val FastForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:FastForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 8.77f)
                lineTo(4.9f, 4.31f)
                curveTo(3.6f, 3.41f, 2f, 4.58f, 2f, 6.43f)
                lineTo(2f, 17.57f)
                curveTo(2f, 19.42f, 3.6f, 20.59f, 4.9f, 19.69f)
                lineTo(11f, 15.23f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 7.12f)
                lineTo(11f, 16.88f)
                curveTo(11f, 18.49f, 12.47f, 19.52f, 13.66f, 18.73f)
                lineTo(21.08f, 13.85f)
                curveTo(22.31f, 13.05f, 22.31f, 10.95f, 21.08f, 10.15f)
                lineTo(13.66f, 5.27f)
                curveTo(12.47f, 4.48f, 11f, 5.51f, 11f, 7.12f)
                close()
            }
        }.build()
    }

    val Rewind: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("solar:Rewind", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 8.77f)
                lineTo(19.1f, 4.31f)
                curveTo(20.4f, 3.41f, 22f, 4.58f, 22f, 6.43f)
                lineTo(22f, 17.57f)
                curveTo(22f, 19.42f, 20.4f, 20.59f, 19.1f, 19.69f)
                lineTo(13f, 15.23f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF000000)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 7.12f)
                lineTo(13f, 16.88f)
                curveTo(13f, 18.49f, 11.53f, 19.52f, 10.34f, 18.73f)
                lineTo(2.92f, 13.85f)
                curveTo(1.69f, 13.05f, 1.69f, 10.95f, 2.92f, 10.15f)
                lineTo(10.34f, 5.27f)
                curveTo(11.53f, 4.48f, 13f, 5.51f, 13f, 7.12f)
                close()
            }
        }.build()
    }
}
