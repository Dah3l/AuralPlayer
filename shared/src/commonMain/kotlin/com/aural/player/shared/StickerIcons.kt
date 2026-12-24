// Iconos Sticker (Evergrow/withicons, licencia MIT: ver
// THIRD_PARTY_NOTICES.md). Multicolor con colores propios: NO se
// tiñen (AuralIcon los pinta sin tinte por el prefijo sticker:).
// Cada icono es lazy: con 73 builders en el <clinit> del objeto el
// método superaba el límite de 64 KB (Method too large, Build #2297).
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

object StickerIcons {


    val AlarmClock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:AlarmClock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(17.63f, 12.07f)
                arcTo(5.88f, 5.88f, 0f, true, true, 5.87f, 12.07f)
                arcTo(5.88f, 5.88f, 0f, true, true, 17.63f, 12.07f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(6.5f, 2.2f)
                quadTo(5.4f, 2.2f, 4.8f, 2.5f)
                quadTo(4.2f, 2.7f, 3.7f, 3.1f)
                quadTo(3.2f, 3.5f, 2.8f, 4.1f)
                quadTo(2.4f, 4.7f, 2.2f, 5.4f)
                quadTo(2f, 6f, 2f, 6.6f)
                quadTo(2f, 7.2f, 2.2f, 7.8f)
                quadTo(2.3f, 8.5f, 2.7f, 9f)
                quadTo(3.1f, 9.6f, 3.6f, 10.1f)
                quadTo(4.1f, 10.6f, 4.3f, 10.9f)
                quadTo(4.4f, 11.2f, 4.3f, 12.4f)
                quadTo(4.3f, 13.6f, 4.5f, 14.8f)
                quadTo(4.8f, 16f, 4.7f, 16.3f)
                quadTo(4.6f, 16.6f, 4f, 17.3f)
                quadTo(3.5f, 18f, 3.3f, 18.5f)
                quadTo(3.1f, 19f, 3.1f, 19.6f)
                quadTo(3.1f, 20.2f, 3.4f, 20.8f)
                quadTo(3.6f, 21.4f, 3.9f, 21.6f)
                quadTo(4.2f, 21.9f, 4.5f, 22.1f)
                quadTo(4.8f, 22.3f, 5.2f, 22.4f)
                quadTo(5.5f, 22.5f, 5.9f, 22.5f)
                quadTo(6.2f, 22.5f, 6.9f, 22.3f)
                quadTo(7.5f, 22.1f, 8.2f, 21.5f)
                quadTo(8.8f, 20.9f, 9.1f, 20.7f)
                quadTo(9.4f, 20.6f, 9.7f, 20.6f)
                quadTo(9.9f, 20.5f, 11.1f, 20.7f)
                quadTo(12.3f, 20.9f, 13.6f, 20.7f)
                quadTo(15f, 20.5f, 15.3f, 20.7f)
                quadTo(15.7f, 20.8f, 16.2f, 21.4f)
                quadTo(16.8f, 21.9f, 17.3f, 22.2f)
                quadTo(17.8f, 22.4f, 18.5f, 22.5f)
                quadTo(19.2f, 22.5f, 19.8f, 22.2f)
                quadTo(20.4f, 21.9f, 20.6f, 21.7f)
                lineTo(21.1f, 21.2f)
                quadTo(21.3f, 20.9f, 21.4f, 20.6f)
                quadTo(21.5f, 20.2f, 21.5f, 19.9f)
                quadTo(21.5f, 19.5f, 21.4f, 18.9f)
                quadTo(21.2f, 18.2f, 20.6f, 17.5f)
                quadTo(20.1f, 16.7f, 20f, 16.4f)
                quadTo(19.8f, 16.2f, 19.8f, 15.9f)
                quadTo(19.8f, 15.7f, 20.1f, 14.6f)
                quadTo(20.3f, 13.6f, 20.3f, 12.4f)
                quadTo(20.2f, 11.1f, 20.4f, 10.8f)
                quadTo(20.5f, 10.5f, 21f, 10.1f)
                quadTo(21.4f, 9.7f, 21.7f, 9.3f)
                quadTo(22f, 8.9f, 22.3f, 8.4f)
                quadTo(22.5f, 7.9f, 22.5f, 7.5f)
                quadTo(22.6f, 7f, 22.6f, 6.6f)
                lineTo(22.6f, 5.8f)
                quadTo(22.5f, 5.4f, 22.1f, 4.6f)
                quadTo(21.8f, 3.9f, 21.3f, 3.5f)
                quadTo(20.9f, 3f, 20.2f, 2.7f)
                quadTo(19.6f, 2.3f, 19.4f, 2.3f)
                quadTo(19.2f, 2.2f, 18.1f, 2.2f)
                quadTo(17f, 2.2f, 16.7f, 2.4f)
                quadTo(16.3f, 2.5f, 15.9f, 2.7f)
                quadTo(15.4f, 3f, 15.1f, 3.3f)
                quadTo(14.8f, 3.6f, 14.5f, 4f)
                quadTo(14.3f, 4.4f, 14f, 4.6f)
                quadTo(13.8f, 4.8f, 13.5f, 4.8f)
                quadTo(13.3f, 4.9f, 12.3f, 4.9f)
                quadTo(11.3f, 4.9f, 10.9f, 4.7f)
                quadTo(10.5f, 4.5f, 10f, 3.9f)
                quadTo(9.6f, 3.3f, 9f, 2.9f)
                quadTo(8.3f, 2.5f, 8f, 2.4f)
                quadTo(7.6f, 2.2f, 6.5f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6f, 1.4f)
                quadTo(4.9f, 1.4f, 4.3f, 1.7f)
                quadTo(3.7f, 1.9f, 3.2f, 2.3f)
                quadTo(2.6f, 2.7f, 2.2f, 3.3f)
                quadTo(1.8f, 3.9f, 1.6f, 4.6f)
                quadTo(1.4f, 5.2f, 1.4f, 5.8f)
                quadTo(1.4f, 6.4f, 1.6f, 7f)
                quadTo(1.8f, 7.7f, 2.2f, 8.2f)
                quadTo(2.5f, 8.8f, 3.1f, 9.3f)
                quadTo(3.6f, 9.8f, 3.7f, 10.1f)
                quadTo(3.8f, 10.4f, 3.8f, 11.6f)
                quadTo(3.8f, 12.8f, 4f, 14f)
                quadTo(4.2f, 15.2f, 4.1f, 15.5f)
                quadTo(4f, 15.8f, 3.5f, 16.5f)
                quadTo(3f, 17.2f, 2.8f, 17.7f)
                quadTo(2.6f, 18.2f, 2.6f, 18.8f)
                quadTo(2.6f, 19.4f, 2.8f, 20f)
                quadTo(3.1f, 20.6f, 3.3f, 20.8f)
                quadTo(3.6f, 21.1f, 3.9f, 21.3f)
                quadTo(4.2f, 21.5f, 4.6f, 21.6f)
                quadTo(5f, 21.7f, 5.3f, 21.7f)
                quadTo(5.7f, 21.7f, 6.3f, 21.5f)
                quadTo(7f, 21.3f, 7.6f, 20.7f)
                quadTo(8.2f, 20.1f, 8.6f, 19.9f)
                quadTo(8.9f, 19.8f, 9.1f, 19.8f)
                quadTo(9.4f, 19.7f, 10.6f, 19.9f)
                quadTo(11.8f, 20.1f, 13.1f, 19.9f)
                quadTo(14.4f, 19.7f, 14.8f, 19.9f)
                quadTo(15.1f, 20f, 15.7f, 20.6f)
                quadTo(16.2f, 21.1f, 16.8f, 21.4f)
                quadTo(17.3f, 21.6f, 18f, 21.7f)
                quadTo(18.6f, 21.7f, 19.2f, 21.4f)
                quadTo(19.8f, 21.1f, 20.1f, 20.9f)
                quadTo(20.3f, 20.6f, 20.5f, 20.4f)
                quadTo(20.7f, 20.1f, 20.8f, 19.8f)
                quadTo(20.9f, 19.4f, 21f, 19.1f)
                quadTo(21f, 18.7f, 20.8f, 18.1f)
                quadTo(20.7f, 17.4f, 20.1f, 16.7f)
                quadTo(19.5f, 15.9f, 19.4f, 15.6f)
                quadTo(19.3f, 15.4f, 19.3f, 15.1f)
                quadTo(19.3f, 14.9f, 19.5f, 13.8f)
                quadTo(19.7f, 12.8f, 19.7f, 11.6f)
                quadTo(19.7f, 10.3f, 19.8f, 10f)
                quadTo(20f, 9.7f, 20.4f, 9.3f)
                quadTo(20.9f, 8.9f, 21.2f, 8.5f)
                quadTo(21.5f, 8.1f, 21.7f, 7.6f)
                quadTo(21.9f, 7.1f, 22f, 6.7f)
                quadTo(22.1f, 6.2f, 22.1f, 5.8f)
                quadTo(22.1f, 5.4f, 22f, 5f)
                quadTo(21.9f, 4.6f, 21.6f, 3.8f)
                quadTo(21.2f, 3.1f, 20.8f, 2.7f)
                quadTo(20.3f, 2.2f, 19.7f, 1.9f)
                quadTo(19f, 1.5f, 18.8f, 1.5f)
                quadTo(18.6f, 1.4f, 17.6f, 1.4f)
                quadTo(16.5f, 1.4f, 16.1f, 1.6f)
                quadTo(15.8f, 1.7f, 15.3f, 1.9f)
                quadTo(14.9f, 2.2f, 14.6f, 2.5f)
                quadTo(14.2f, 2.8f, 14f, 3.2f)
                quadTo(13.7f, 3.6f, 13.5f, 3.8f)
                quadTo(13.2f, 4f, 13f, 4f)
                quadTo(12.7f, 4.1f, 11.7f, 4.1f)
                quadTo(10.7f, 4.1f, 10.3f, 3.9f)
                quadTo(9.9f, 3.7f, 9.5f, 3.1f)
                quadTo(9f, 2.5f, 8.4f, 2.1f)
                quadTo(7.8f, 1.7f, 7.4f, 1.6f)
                quadTo(7f, 1.4f, 6f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 16.27f)
                lineTo(5.45f, 18.79f)
                moveTo(15.95f, 16.27f)
                lineTo(18.05f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 16.27f)
                lineTo(5.45f, 18.79f)
                moveTo(15.95f, 16.27f)
                lineTo(18.05f, 18.79f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.19f, 7.45f)
                arcTo(2.38f, 2.38f, 0f, false, true, 7.55f, 4.09f)
                close()
                moveTo(15.95f, 4.09f)
                arcTo(2.38f, 2.38f, 0f, false, true, 19.31f, 7.45f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.63f, 12.07f)
                arcTo(5.88f, 5.88f, 0f, true, true, 5.87f, 12.07f)
                arcTo(5.88f, 5.88f, 0f, true, true, 17.63f, 12.07f)
                moveTo(11.75f, 9.13f)
                lineTo(11.75f, 12.07f)
                lineTo(13.85f, 13.33f)
                moveTo(4.19f, 7.45f)
                arcTo(2.38f, 2.38f, 0f, false, true, 7.55f, 4.09f)
                close()
                moveTo(15.95f, 4.09f)
                arcTo(2.38f, 2.38f, 0f, false, true, 19.31f, 7.45f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.11f, 8.17f)
                lineTo(9.59f, 8.44f)
                lineTo(9.1f, 8.78f)
                lineTo(8.66f, 9.19f)
                lineTo(8.29f, 9.64f)
                moveTo(7.66f, 11f)
                lineTo(7.67f, 11f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 3.42f)
                curveTo(11.57f, 3.03f, 10.73f, 2.51f, 10.73f, 1.85f)
                curveTo(10.73f, 0.94f, 11.77f, 0.81f, 12.03f, 1.53f)
                curveTo(12.29f, 0.81f, 13.33f, 0.94f, 13.33f, 1.85f)
                curveTo(13.33f, 2.51f, 12.49f, 3.03f, 12.03f, 3.42f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(1.47f, 21.27f)
                quadTo(1.69f, 22.05f, 2.47f, 22.27f)
                quadTo(1.69f, 22.49f, 1.47f, 23.27f)
                quadTo(1.25f, 22.49f, 0.47f, 22.27f)
                quadTo(1.25f, 22.05f, 1.47f, 21.27f)
            }
        }.build()
    }

    val ArrowLeft: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ArrowLeft", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(11f, 4.1f)
                quadTo(10.6f, 4.1f, 10.2f, 4.2f)
                quadTo(9.8f, 4.3f, 9.5f, 4.5f)
                quadTo(9.1f, 4.8f, 6.3f, 7.6f)
                quadTo(3.4f, 10.4f, 3.1f, 10.9f)
                quadTo(2.8f, 11.4f, 2.7f, 11.9f)
                quadTo(2.6f, 12.5f, 2.7f, 13f)
                quadTo(2.8f, 13.5f, 3.1f, 13.9f)
                quadTo(3.4f, 14.4f, 6.2f, 17.2f)
                quadTo(9f, 20f, 9.5f, 20.3f)
                quadTo(10f, 20.7f, 10.6f, 20.8f)
                quadTo(11.2f, 20.9f, 11.6f, 20.8f)
                lineTo(12.2f, 20.6f)
                quadTo(12.6f, 20.4f, 12.8f, 20.2f)
                quadTo(13.1f, 20f, 13.3f, 19.7f)
                quadTo(13.6f, 19.4f, 13.8f, 18.8f)
                quadTo(14f, 18.2f, 13.9f, 17.4f)
                quadTo(13.9f, 16.5f, 14.1f, 16.1f)
                quadTo(14.4f, 15.7f, 14.8f, 15.6f)
                quadTo(15.1f, 15.4f, 17.2f, 15.4f)
                quadTo(19.2f, 15.4f, 19.7f, 15.3f)
                quadTo(20.2f, 15.1f, 20.6f, 14.9f)
                quadTo(21f, 14.7f, 21.2f, 14.3f)
                quadTo(21.5f, 14f, 21.7f, 13.6f)
                quadTo(21.9f, 13.1f, 21.9f, 12.7f)
                quadTo(22f, 12.3f, 21.9f, 11.9f)
                quadTo(21.8f, 11.5f, 21.6f, 11.2f)
                quadTo(21.5f, 10.8f, 21.2f, 10.5f)
                quadTo(20.9f, 10.2f, 20.5f, 9.9f)
                quadTo(20.2f, 9.7f, 19.7f, 9.6f)
                quadTo(19.2f, 9.5f, 17.2f, 9.5f)
                quadTo(15.2f, 9.5f, 14.8f, 9.4f)
                quadTo(14.5f, 9.2f, 14.3f, 9.1f)
                quadTo(14.1f, 8.9f, 14f, 8.6f)
                quadTo(13.9f, 8.4f, 13.9f, 7.5f)
                quadTo(14f, 6.6f, 13.9f, 6.2f)
                quadTo(13.8f, 5.9f, 13.6f, 5.6f)
                lineTo(13.2f, 5f)
                quadTo(12.9f, 4.7f, 12.5f, 4.5f)
                quadTo(12.2f, 4.3f, 11.8f, 4.2f)
                quadTo(11.4f, 4.1f, 11f, 4.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.5f, 3.3f)
                quadTo(10.1f, 3.3f, 9.7f, 3.4f)
                quadTo(9.3f, 3.5f, 8.9f, 3.7f)
                quadTo(8.6f, 4f, 5.7f, 6.8f)
                quadTo(2.9f, 9.6f, 2.6f, 10.1f)
                quadTo(2.3f, 10.6f, 2.2f, 11.1f)
                quadTo(2.1f, 11.7f, 2.2f, 12.2f)
                quadTo(2.3f, 12.7f, 2.5f, 13.1f)
                quadTo(2.8f, 13.6f, 5.6f, 16.4f)
                quadTo(8.4f, 19.2f, 8.9f, 19.5f)
                quadTo(9.4f, 19.9f, 10f, 20f)
                quadTo(10.6f, 20.1f, 11f, 20f)
                quadTo(11.4f, 19.9f, 11.7f, 19.8f)
                lineTo(12.3f, 19.4f)
                quadTo(12.6f, 19.2f, 12.8f, 18.9f)
                quadTo(13f, 18.6f, 13.2f, 18f)
                quadTo(13.4f, 17.4f, 13.4f, 16.6f)
                quadTo(13.4f, 15.7f, 13.6f, 15.3f)
                quadTo(13.8f, 14.9f, 14.2f, 14.8f)
                quadTo(14.6f, 14.6f, 16.6f, 14.6f)
                quadTo(18.6f, 14.6f, 19.2f, 14.5f)
                quadTo(19.7f, 14.3f, 20f, 14.1f)
                quadTo(20.4f, 13.9f, 20.7f, 13.5f)
                quadTo(21f, 13.2f, 21.2f, 12.8f)
                quadTo(21.3f, 12.3f, 21.4f, 11.9f)
                quadTo(21.4f, 11.5f, 21.3f, 11.1f)
                quadTo(21.3f, 10.7f, 21.1f, 10.4f)
                quadTo(20.9f, 10f, 20.6f, 9.7f)
                lineTo(20f, 9.1f)
                quadTo(19.6f, 8.9f, 19.1f, 8.8f)
                quadTo(18.6f, 8.7f, 16.6f, 8.7f)
                quadTo(14.6f, 8.7f, 14.3f, 8.6f)
                lineTo(13.7f, 8.3f)
                quadTo(13.6f, 8.1f, 13.4f, 7.8f)
                quadTo(13.3f, 7.6f, 13.4f, 6.7f)
                quadTo(13.4f, 5.8f, 13.3f, 5.4f)
                lineTo(13.1f, 4.8f)
                quadTo(12.9f, 4.5f, 12.6f, 4.2f)
                quadTo(12.3f, 3.9f, 12f, 3.7f)
                quadTo(11.6f, 3.5f, 11.2f, 3.4f)
                quadTo(10.9f, 3.3f, 10.5f, 3.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.47f, 11.65f)
                lineTo(5.03f, 11.65f)
                moveTo(10.49f, 6.19f)
                lineTo(5.03f, 11.65f)
                lineTo(10.49f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.47f, 11.65f)
                lineTo(5.03f, 11.65f)
                moveTo(10.49f, 6.19f)
                lineTo(5.03f, 11.65f)
                lineTo(10.49f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.07f, 5.85f)
                lineTo(8.45f, 7.46f)
                moveTo(7.6f, 8.32f)
                lineTo(7.61f, 8.32f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(14.27f, 0.58f)
                quadTo(14.64f, 2.06f, 16.12f, 2.43f)
                quadTo(14.64f, 2.8f, 14.27f, 4.28f)
                quadTo(13.9f, 2.8f, 12.42f, 2.43f)
                quadTo(13.9f, 2.06f, 14.27f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ArrowUpDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ArrowUpDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.2f)
                quadTo(11f, 2.2f, 10.6f, 2.5f)
                quadTo(10.2f, 2.8f, 7.9f, 5.2f)
                quadTo(5.5f, 7.5f, 5.3f, 7.9f)
                quadTo(5f, 8.2f, 4.9f, 8.7f)
                quadTo(4.7f, 9.2f, 4.8f, 9.6f)
                quadTo(4.8f, 10.1f, 4.9f, 10.5f)
                quadTo(5.1f, 10.9f, 5.4f, 11.4f)
                quadTo(5.7f, 11.8f, 5.8f, 12.2f)
                lineTo(5.8f, 12.8f)
                quadTo(5.7f, 13.1f, 5.3f, 13.8f)
                quadTo(4.9f, 14.4f, 4.8f, 15f)
                quadTo(4.7f, 15.6f, 4.8f, 16f)
                quadTo(4.9f, 16.5f, 5.2f, 16.9f)
                quadTo(5.4f, 17.3f, 7.9f, 19.7f)
                quadTo(10.3f, 22.2f, 10.8f, 22.5f)
                quadTo(11.4f, 22.8f, 12f, 22.9f)
                quadTo(12.6f, 22.9f, 13f, 22.8f)
                quadTo(13.4f, 22.7f, 13.8f, 22.5f)
                quadTo(14.2f, 22.2f, 16.6f, 19.8f)
                quadTo(19f, 17.5f, 19.3f, 17.1f)
                quadTo(19.5f, 16.8f, 19.7f, 16.4f)
                quadTo(19.8f, 15.9f, 19.8f, 15.4f)
                quadTo(19.8f, 14.9f, 19.7f, 14.4f)
                quadTo(19.5f, 14f, 19.2f, 13.5f)
                quadTo(18.9f, 13f, 18.8f, 12.7f)
                lineTo(18.8f, 12.1f)
                quadTo(18.9f, 11.8f, 19.3f, 11.1f)
                quadTo(19.7f, 10.5f, 19.8f, 9.9f)
                quadTo(19.9f, 9.3f, 19.8f, 8.8f)
                quadTo(19.7f, 8.4f, 19.4f, 8f)
                quadTo(19.2f, 7.6f, 16.6f, 5.1f)
                quadTo(14.1f, 2.6f, 13.8f, 2.4f)
                quadTo(13.6f, 2.2f, 12.3f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.4f)
                quadTo(10.5f, 1.4f, 10.1f, 1.7f)
                quadTo(9.7f, 2f, 7.3f, 4.4f)
                quadTo(5f, 6.7f, 4.7f, 7.1f)
                quadTo(4.5f, 7.4f, 4.3f, 7.9f)
                quadTo(4.2f, 8.4f, 4.2f, 8.8f)
                quadTo(4.2f, 9.3f, 4.4f, 9.7f)
                quadTo(4.5f, 10.1f, 4.8f, 10.6f)
                quadTo(5.2f, 11f, 5.2f, 11.4f)
                quadTo(5.3f, 11.8f, 5.2f, 12f)
                quadTo(5.1f, 12.3f, 4.7f, 13f)
                quadTo(4.4f, 13.6f, 4.3f, 14.2f)
                quadTo(4.2f, 14.8f, 4.3f, 15.2f)
                quadTo(4.4f, 15.7f, 4.6f, 16.1f)
                quadTo(4.9f, 16.5f, 7.3f, 18.9f)
                quadTo(9.8f, 21.4f, 10.3f, 21.7f)
                quadTo(10.8f, 22f, 11.4f, 22.1f)
                quadTo(12f, 22.1f, 12.4f, 22f)
                quadTo(12.9f, 21.9f, 13.3f, 21.7f)
                quadTo(13.7f, 21.4f, 16.1f, 19f)
                quadTo(18.5f, 16.7f, 18.7f, 16.3f)
                quadTo(19f, 16f, 19.1f, 15.6f)
                quadTo(19.3f, 15.1f, 19.3f, 14.6f)
                quadTo(19.3f, 14.1f, 19.1f, 13.6f)
                quadTo(19f, 13.2f, 18.6f, 12.7f)
                quadTo(18.3f, 12.2f, 18.3f, 11.9f)
                quadTo(18.2f, 11.6f, 18.3f, 11.3f)
                quadTo(18.4f, 11f, 18.8f, 10.3f)
                quadTo(19.2f, 9.7f, 19.2f, 9.1f)
                quadTo(19.3f, 8.5f, 19.2f, 8f)
                quadTo(19.1f, 7.6f, 18.9f, 7.2f)
                quadTo(18.6f, 6.8f, 16.1f, 4.3f)
                quadTo(13.6f, 1.8f, 13.3f, 1.6f)
                quadTo(13f, 1.4f, 11.8f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.09f)
                lineTo(11.75f, 19.21f)
                moveTo(7.13f, 8.71f)
                lineTo(11.75f, 4.09f)
                lineTo(16.37f, 8.71f)
                moveTo(7.13f, 14.59f)
                lineTo(11.75f, 19.21f)
                lineTo(16.37f, 14.59f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.09f)
                lineTo(11.75f, 19.21f)
                moveTo(7.13f, 8.71f)
                lineTo(11.75f, 4.09f)
                lineTo(16.37f, 8.71f)
                moveTo(7.13f, 14.59f)
                lineTo(11.75f, 19.21f)
                lineTo(16.37f, 14.59f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.34f, 3.74f)
                lineTo(9.73f, 5.35f)
                moveTo(8.87f, 6.2f)
                lineTo(8.88f, 6.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(17.79f, 0.58f)
                quadTo(18.16f, 2.06f, 19.64f, 2.43f)
                quadTo(18.16f, 2.8f, 17.79f, 4.28f)
                quadTo(17.42f, 2.8f, 15.94f, 2.43f)
                quadTo(17.42f, 2.06f, 17.79f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val AudioLines: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:AudioLines", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.2f)
                quadTo(11f, 2.2f, 10.6f, 2.6f)
                quadTo(10.1f, 3f, 9.7f, 3.6f)
                quadTo(9.4f, 4.2f, 9.2f, 4.4f)
                quadTo(9f, 4.6f, 8.3f, 4.9f)
                quadTo(7.6f, 5.2f, 7.2f, 5.5f)
                quadTo(6.9f, 5.7f, 6.3f, 6.6f)
                quadTo(5.7f, 7.5f, 5.5f, 7.6f)
                quadTo(5.4f, 7.8f, 4.7f, 8f)
                quadTo(4.1f, 8.2f, 3.6f, 8.7f)
                quadTo(3.1f, 9.1f, 3f, 9.5f)
                quadTo(2.8f, 9.8f, 2.7f, 10.2f)
                quadTo(2.6f, 10.6f, 2.6f, 12.5f)
                quadTo(2.6f, 14.4f, 2.8f, 14.9f)
                quadTo(2.9f, 15.4f, 3.2f, 15.8f)
                quadTo(3.4f, 16.2f, 3.8f, 16.4f)
                quadTo(4.2f, 16.7f, 4.9f, 17f)
                quadTo(5.7f, 17.4f, 6.1f, 18.1f)
                quadTo(6.6f, 18.8f, 6.9f, 19.1f)
                quadTo(7.2f, 19.4f, 8.1f, 19.9f)
                quadTo(9.1f, 20.3f, 9.5f, 21f)
                quadTo(9.8f, 21.6f, 10.1f, 21.9f)
                quadTo(10.4f, 22.3f, 10.9f, 22.5f)
                quadTo(11.4f, 22.8f, 12f, 22.9f)
                quadTo(12.6f, 22.9f, 13.1f, 22.8f)
                quadTo(13.6f, 22.7f, 14f, 22.3f)
                quadTo(14.5f, 22f, 14.8f, 21.6f)
                quadTo(15f, 21.1f, 15.2f, 20.5f)
                quadTo(15.4f, 19.8f, 15.6f, 19.6f)
                quadTo(15.8f, 19.4f, 16.6f, 19f)
                quadTo(17.4f, 18.6f, 18f, 18f)
                quadTo(18.7f, 17.3f, 19.5f, 17f)
                quadTo(20.3f, 16.8f, 20.8f, 16.4f)
                quadTo(21.4f, 15.9f, 21.5f, 15.6f)
                quadTo(21.7f, 15.3f, 21.8f, 14.9f)
                quadTo(21.9f, 14.5f, 22f, 12.5f)
                quadTo(22f, 10.6f, 21.8f, 10f)
                quadTo(21.6f, 9.4f, 21.2f, 8.9f)
                quadTo(20.9f, 8.5f, 20.5f, 8.2f)
                quadTo(20.1f, 8f, 19.4f, 7.8f)
                quadTo(18.7f, 7.6f, 18.1f, 7f)
                quadTo(17.4f, 6.3f, 16.7f, 6f)
                quadTo(16f, 5.7f, 15.8f, 5.5f)
                quadTo(15.6f, 5.4f, 15.5f, 5.1f)
                quadTo(15.3f, 4.9f, 15.1f, 4.2f)
                quadTo(14.9f, 3.5f, 14.5f, 3f)
                quadTo(14.1f, 2.5f, 13.8f, 2.4f)
                quadTo(13.5f, 2.2f, 12.3f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 1.4f)
                quadTo(10.5f, 1.4f, 10f, 1.8f)
                quadTo(9.5f, 2.2f, 9.2f, 2.8f)
                quadTo(8.8f, 3.4f, 8.7f, 3.6f)
                quadTo(8.5f, 3.8f, 7.8f, 4.1f)
                quadTo(7f, 4.4f, 6.7f, 4.7f)
                quadTo(6.3f, 4.9f, 5.8f, 5.8f)
                quadTo(5.2f, 6.7f, 5f, 6.8f)
                quadTo(4.8f, 7f, 4.2f, 7.2f)
                quadTo(3.5f, 7.4f, 3.1f, 7.9f)
                quadTo(2.6f, 8.3f, 2.4f, 8.7f)
                quadTo(2.2f, 9f, 2.2f, 9.4f)
                quadTo(2.1f, 9.8f, 2.1f, 11.7f)
                quadTo(2.1f, 13.6f, 2.2f, 14.1f)
                quadTo(2.4f, 14.6f, 2.6f, 15f)
                quadTo(2.9f, 15.4f, 3.2f, 15.6f)
                quadTo(3.6f, 15.9f, 4.4f, 16.2f)
                quadTo(5.2f, 16.6f, 5.6f, 17.3f)
                quadTo(6f, 18f, 6.3f, 18.3f)
                quadTo(6.6f, 18.6f, 7.6f, 19.1f)
                quadTo(8.6f, 19.5f, 8.9f, 20.2f)
                quadTo(9.3f, 20.8f, 9.6f, 21.1f)
                quadTo(9.8f, 21.5f, 10.4f, 21.7f)
                quadTo(10.9f, 22f, 11.4f, 22.1f)
                quadTo(12f, 22.1f, 12.5f, 22f)
                quadTo(13f, 21.9f, 13.5f, 21.5f)
                quadTo(13.9f, 21.2f, 14.2f, 20.8f)
                quadTo(14.5f, 20.3f, 14.7f, 19.7f)
                quadTo(14.8f, 19f, 15f, 18.8f)
                quadTo(15.2f, 18.6f, 16f, 18.2f)
                quadTo(16.8f, 17.8f, 17.5f, 17.2f)
                quadTo(18.1f, 16.5f, 18.9f, 16.2f)
                quadTo(19.8f, 16f, 20.3f, 15.6f)
                quadTo(20.8f, 15.1f, 21f, 14.8f)
                quadTo(21.2f, 14.5f, 21.3f, 14.1f)
                quadTo(21.4f, 13.7f, 21.4f, 11.7f)
                quadTo(21.4f, 9.8f, 21.2f, 9.2f)
                quadTo(21.1f, 8.6f, 20.7f, 8.1f)
                quadTo(20.3f, 7.7f, 19.9f, 7.4f)
                quadTo(19.5f, 7.2f, 18.8f, 7f)
                quadTo(18.2f, 6.8f, 17.5f, 6.2f)
                quadTo(16.9f, 5.5f, 16.2f, 5.2f)
                quadTo(15.4f, 4.9f, 15.2f, 4.7f)
                quadTo(15.1f, 4.6f, 14.9f, 4.3f)
                quadTo(14.8f, 4.1f, 14.6f, 3.4f)
                quadTo(14.4f, 2.7f, 13.9f, 2.2f)
                quadTo(13.5f, 1.7f, 13.2f, 1.6f)
                quadTo(13f, 1.4f, 11.7f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 9.97f)
                lineTo(5.03f, 13.33f)
                moveTo(8.39f, 7.03f)
                lineTo(8.39f, 16.27f)
                moveTo(11.75f, 4.09f)
                lineTo(11.75f, 19.21f)
                moveTo(15.11f, 7.87f)
                lineTo(15.11f, 15.43f)
                moveTo(18.47f, 9.97f)
                lineTo(18.47f, 13.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 9.97f)
                lineTo(5.03f, 13.33f)
                moveTo(8.39f, 7.03f)
                lineTo(8.39f, 16.27f)
                moveTo(11.75f, 4.09f)
                lineTo(11.75f, 19.21f)
                moveTo(15.11f, 7.87f)
                lineTo(15.11f, 15.43f)
                moveTo(18.47f, 9.97f)
                lineTo(18.47f, 13.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.91f, 3.6f)
                lineTo(11.54f, 3.66f)
                lineTo(11.4f, 3.77f)
                lineTo(11.3f, 3.92f)
                lineTo(11.22f, 4.3f)
                lineTo(11.21f, 5.38f)
                moveTo(11.21f, 6.59f)
                lineTo(11.22f, 6.59f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(17.15f, 0.69f)
                lineTo(17.7f, 1.81f)
                lineTo(18.94f, 1.99f)
                lineTo(18.05f, 2.87f)
                lineTo(18.26f, 4.1f)
                lineTo(17.15f, 3.52f)
                lineTo(16.04f, 4.1f)
                lineTo(16.25f, 2.87f)
                lineTo(15.36f, 1.99f)
                lineTo(16.6f, 1.81f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val BatteryMedium: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:BatteryMedium", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFF3FDDA4))
            ) {
                moveTo(5.03f, 7.45f)
                lineTo(15.95f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 9.13f)
                lineTo(17.63f, 14.17f)
                arcTo(1.68f, 1.68f, 0f, false, true, 15.95f, 15.85f)
                lineTo(5.03f, 15.85f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 14.17f)
                lineTo(3.35f, 9.13f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 7.45f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(10.8f, 6.1f)
                quadTo(5f, 6.2f, 4.5f, 6.3f)
                quadTo(4f, 6.5f, 3.5f, 6.8f)
                quadTo(3f, 7.1f, 2.7f, 7.4f)
                quadTo(2.4f, 7.8f, 2.2f, 8.2f)
                quadTo(2f, 8.6f, 2f, 12.4f)
                quadTo(2f, 16.2f, 2.3f, 16.9f)
                quadTo(2.7f, 17.5f, 3.3f, 18f)
                quadTo(3.9f, 18.4f, 4.4f, 18.6f)
                lineTo(5.2f, 18.8f)
                lineTo(11.4f, 18.8f)
                quadTo(17.2f, 18.7f, 17.9f, 18.4f)
                quadTo(18.6f, 18.2f, 19.4f, 17.5f)
                quadTo(20.1f, 16.8f, 20.8f, 16.7f)
                quadTo(21.5f, 16.5f, 21.9f, 16.4f)
                quadTo(22.2f, 16.2f, 22.7f, 15.8f)
                quadTo(23.1f, 15.4f, 23.1f, 12.5f)
                quadTo(23.1f, 9.5f, 22.9f, 9.2f)
                quadTo(22.6f, 9f, 22.3f, 8.7f)
                quadTo(22f, 8.5f, 21f, 8.3f)
                quadTo(20f, 8f, 19.6f, 7.6f)
                quadTo(19.1f, 7.1f, 18.7f, 6.8f)
                quadTo(18.2f, 6.5f, 17.8f, 6.4f)
                quadTo(17.4f, 6.2f, 17f, 6.2f)
                quadTo(16.6f, 6.1f, 10.8f, 6.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.2f, 5.3f)
                quadTo(4.4f, 5.4f, 3.9f, 5.5f)
                quadTo(3.4f, 5.7f, 3f, 6f)
                quadTo(2.5f, 6.3f, 2.2f, 6.6f)
                quadTo(1.8f, 7f, 1.6f, 7.4f)
                quadTo(1.4f, 7.8f, 1.4f, 11.6f)
                quadTo(1.4f, 15.4f, 1.8f, 16.1f)
                quadTo(2.2f, 16.7f, 2.8f, 17.2f)
                quadTo(3.4f, 17.6f, 3.8f, 17.8f)
                lineTo(4.6f, 18f)
                lineTo(10.8f, 18f)
                quadTo(16.6f, 17.9f, 17.4f, 17.6f)
                quadTo(18.1f, 17.4f, 18.8f, 16.7f)
                quadTo(19.5f, 16f, 20.2f, 15.9f)
                quadTo(21f, 15.7f, 21.3f, 15.6f)
                quadTo(21.7f, 15.4f, 22.1f, 15f)
                quadTo(22.6f, 14.6f, 22.6f, 11.7f)
                quadTo(22.6f, 8.7f, 22.3f, 8.4f)
                lineTo(21.8f, 7.9f)
                quadTo(21.4f, 7.7f, 20.4f, 7.5f)
                quadTo(19.4f, 7.2f, 19f, 6.8f)
                quadTo(18.6f, 6.3f, 18.1f, 6f)
                quadTo(17.7f, 5.7f, 17.3f, 5.6f)
                quadTo(16.9f, 5.4f, 16.4f, 5.4f)
                quadTo(16f, 5.3f, 10.2f, 5.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.15f, 10.39f)
                lineTo(20.15f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(20.15f, 10.39f)
                lineTo(20.15f, 12.91f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.03f, 8.29f)
                lineTo(15.95f, 8.29f)
                arcTo(0.84f, 0.84f, 0f, false, true, 16.79f, 9.13f)
                lineTo(16.79f, 14.17f)
                arcTo(0.84f, 0.84f, 0f, false, true, 15.95f, 15.01f)
                lineTo(5.03f, 15.01f)
                arcTo(0.84f, 0.84f, 0f, false, true, 4.19f, 14.17f)
                lineTo(4.19f, 9.13f)
                arcTo(0.84f, 0.84f, 0f, false, true, 5.03f, 8.29f)
                moveTo(5.87f, 9.55f)
                lineTo(10.91f, 9.55f)
                lineTo(10.91f, 13.75f)
                lineTo(5.87f, 13.75f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 7.45f)
                lineTo(15.95f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 9.13f)
                lineTo(17.63f, 14.17f)
                arcTo(1.68f, 1.68f, 0f, false, true, 15.95f, 15.85f)
                lineTo(5.03f, 15.85f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 14.17f)
                lineTo(3.35f, 9.13f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 7.45f)
                moveTo(6.71f, 10.39f)
                lineTo(10.07f, 10.39f)
                lineTo(10.07f, 12.91f)
                lineTo(6.71f, 12.91f)
                close()
                moveTo(7.13f, 11.65f)
                lineTo(9.65f, 11.65f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Bell: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Bell", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(6.71f, 15.43f)
                lineTo(6.71f, 10.81f)
                arcTo(5.04f, 5.04f, 0f, false, true, 16.79f, 10.81f)
                lineTo(16.79f, 15.43f)
                lineTo(18.05f, 17.11f)
                lineTo(5.45f, 17.11f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.4f, 4.5f)
                quadTo(11.4f, 4.5f, 10.6f, 4.7f)
                quadTo(9.8f, 4.9f, 9.1f, 5.2f)
                quadTo(8.4f, 5.6f, 7.7f, 6.2f)
                quadTo(7f, 6.7f, 6.5f, 7.4f)
                quadTo(6f, 8.2f, 5.7f, 8.8f)
                quadTo(5.5f, 9.4f, 5.3f, 10.1f)
                quadTo(5.1f, 10.9f, 5.1f, 13.1f)
                quadTo(5.1f, 15.4f, 4.6f, 16.2f)
                quadTo(4f, 17f, 3.9f, 17.5f)
                quadTo(3.9f, 18f, 4f, 18.5f)
                quadTo(4.2f, 19f, 4.6f, 19.4f)
                quadTo(5f, 19.8f, 5.3f, 19.9f)
                quadTo(5.7f, 20f, 6.6f, 20.1f)
                quadTo(7.4f, 20.2f, 7.7f, 20.3f)
                quadTo(7.9f, 20.5f, 8.4f, 21.1f)
                quadTo(8.9f, 21.6f, 9.3f, 21.9f)
                quadTo(9.8f, 22.3f, 10.3f, 22.5f)
                quadTo(10.9f, 22.8f, 11.6f, 22.9f)
                quadTo(12.4f, 23f, 13.1f, 22.9f)
                quadTo(13.8f, 22.7f, 14.3f, 22.5f)
                quadTo(14.9f, 22.3f, 15.3f, 21.9f)
                quadTo(15.8f, 21.5f, 16.3f, 21f)
                quadTo(16.7f, 20.5f, 16.9f, 20.3f)
                quadTo(17.1f, 20.2f, 17.4f, 20.1f)
                quadTo(17.6f, 20.1f, 18.3f, 20f)
                quadTo(19f, 20f, 19.4f, 19.9f)
                quadTo(19.8f, 19.7f, 20.1f, 19.3f)
                quadTo(20.5f, 18.9f, 20.6f, 18.4f)
                quadTo(20.7f, 17.8f, 20.6f, 17.4f)
                quadTo(20.5f, 17f, 20f, 16.2f)
                quadTo(19.5f, 15.4f, 19.5f, 12.9f)
                quadTo(19.4f, 10.5f, 19.2f, 9.8f)
                quadTo(19f, 9f, 18.7f, 8.4f)
                quadTo(18.3f, 7.7f, 17.7f, 7f)
                quadTo(17.1f, 6.3f, 16.2f, 5.7f)
                quadTo(15.4f, 5.1f, 14.4f, 4.8f)
                quadTo(13.4f, 4.5f, 12.4f, 4.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.9f, 3.7f)
                quadTo(10.9f, 3.7f, 10.1f, 3.9f)
                quadTo(9.3f, 4.1f, 8.6f, 4.4f)
                quadTo(7.8f, 4.8f, 7.2f, 5.4f)
                quadTo(6.5f, 5.9f, 6f, 6.6f)
                quadTo(5.4f, 7.4f, 5.2f, 8f)
                quadTo(4.9f, 8.6f, 4.8f, 9.3f)
                quadTo(4.6f, 10.1f, 4.6f, 12.3f)
                quadTo(4.5f, 14.6f, 4f, 15.4f)
                quadTo(3.5f, 16.2f, 3.4f, 16.7f)
                quadTo(3.3f, 17.2f, 3.5f, 17.7f)
                quadTo(3.6f, 18.2f, 4f, 18.6f)
                quadTo(4.4f, 19f, 4.8f, 19.1f)
                quadTo(5.1f, 19.2f, 6f, 19.3f)
                quadTo(6.9f, 19.4f, 7.1f, 19.5f)
                quadTo(7.4f, 19.7f, 7.8f, 20.3f)
                quadTo(8.3f, 20.8f, 8.8f, 21.1f)
                quadTo(9.2f, 21.5f, 9.8f, 21.7f)
                quadTo(10.3f, 22f, 11.1f, 22.1f)
                quadTo(11.8f, 22.2f, 12.5f, 22.1f)
                quadTo(13.2f, 21.9f, 13.8f, 21.7f)
                quadTo(14.3f, 21.5f, 14.8f, 21.1f)
                quadTo(15.3f, 20.7f, 15.7f, 20.2f)
                quadTo(16.1f, 19.7f, 16.3f, 19.5f)
                quadTo(16.6f, 19.4f, 16.8f, 19.3f)
                quadTo(17f, 19.3f, 17.7f, 19.2f)
                quadTo(18.4f, 19.2f, 18.8f, 19.1f)
                quadTo(19.2f, 18.9f, 19.6f, 18.5f)
                quadTo(20f, 18.1f, 20.1f, 17.6f)
                quadTo(20.2f, 17f, 20.1f, 16.6f)
                quadTo(20f, 16.2f, 19.5f, 15.4f)
                quadTo(19f, 14.6f, 18.9f, 12.1f)
                quadTo(18.8f, 9.7f, 18.7f, 9f)
                quadTo(18.5f, 8.2f, 18.1f, 7.6f)
                quadTo(17.8f, 6.9f, 17.2f, 6.2f)
                quadTo(16.6f, 5.5f, 15.7f, 4.9f)
                quadTo(14.8f, 4.3f, 13.8f, 4f)
                quadTo(12.9f, 3.7f, 11.9f, 3.7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.65f, 17.11f)
                arcTo(2.1f, 2.1f, 0f, false, false, 13.85f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.65f, 17.11f)
                arcTo(2.1f, 2.1f, 0f, false, false, 13.85f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 15.43f)
                lineTo(6.71f, 10.81f)
                arcTo(5.04f, 5.04f, 0f, false, true, 16.79f, 10.81f)
                lineTo(16.79f, 15.43f)
                lineTo(18.05f, 17.11f)
                lineTo(5.45f, 17.11f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.44f, 7.43f)
                lineTo(10.68f, 7.6f)
                lineTo(9.96f, 7.94f)
                lineTo(9.34f, 8.43f)
                lineTo(8.8f, 9.13f)
                moveTo(8.36f, 10.57f)
                lineTo(8.37f, 10.57f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(16.51f, 0.69f)
                lineTo(17.06f, 1.81f)
                lineTo(18.3f, 1.99f)
                lineTo(17.41f, 2.87f)
                lineTo(17.62f, 4.1f)
                lineTo(16.51f, 3.52f)
                lineTo(15.4f, 4.1f)
                lineTo(15.61f, 2.87f)
                lineTo(14.72f, 1.99f)
                lineTo(15.96f, 1.81f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val BookOpen: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:BookOpen", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(6.1f, 4f)
                quadTo(5.4f, 4.1f, 4.8f, 4.3f)
                quadTo(4.3f, 4.4f, 3.9f, 4.8f)
                quadTo(3.5f, 5.1f, 3.2f, 5.6f)
                quadTo(2.9f, 6.1f, 2.7f, 6.6f)
                quadTo(2.6f, 7f, 2.6f, 11.8f)
                quadTo(2.6f, 16.6f, 2.8f, 17.1f)
                quadTo(2.9f, 17.7f, 3.3f, 18.2f)
                quadTo(3.7f, 18.7f, 4f, 19f)
                quadTo(4.3f, 19.2f, 4.7f, 19.4f)
                quadTo(5.1f, 19.5f, 6.4f, 19.6f)
                quadTo(7.6f, 19.8f, 8.3f, 19.9f)
                quadTo(9f, 20.1f, 9.5f, 20.3f)
                quadTo(10f, 20.5f, 10.7f, 21f)
                quadTo(11.4f, 21.5f, 11.8f, 21.6f)
                quadTo(12.3f, 21.7f, 12.8f, 21.6f)
                quadTo(13.3f, 21.5f, 13.9f, 21f)
                quadTo(14.5f, 20.6f, 15f, 20.3f)
                quadTo(15.5f, 20.1f, 16.2f, 19.9f)
                quadTo(17f, 19.8f, 18.2f, 19.6f)
                quadTo(19.5f, 19.5f, 20f, 19.3f)
                quadTo(20.4f, 19.1f, 20.7f, 18.8f)
                quadTo(21.1f, 18.6f, 21.4f, 18.1f)
                quadTo(21.7f, 17.6f, 21.9f, 17.1f)
                quadTo(22f, 16.6f, 22f, 12f)
                quadTo(22f, 7.4f, 21.9f, 6.8f)
                quadTo(21.7f, 6.1f, 21.3f, 5.5f)
                quadTo(21f, 4.9f, 20.6f, 4.7f)
                quadTo(20.3f, 4.5f, 19.9f, 4.3f)
                quadTo(19.5f, 4.1f, 18.8f, 4.1f)
                quadTo(18f, 4f, 16.8f, 4.2f)
                quadTo(15.5f, 4.3f, 14.8f, 4.5f)
                quadTo(14.2f, 4.7f, 13.4f, 5f)
                quadTo(12.7f, 5.3f, 12.5f, 5.3f)
                quadTo(12.2f, 5.3f, 10.6f, 4.8f)
                quadTo(9f, 4.3f, 7.9f, 4.2f)
                quadTo(6.8f, 4f, 6.1f, 4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.5f, 3.2f)
                quadTo(4.8f, 3.3f, 4.3f, 3.5f)
                quadTo(3.8f, 3.6f, 3.4f, 4f)
                quadTo(3f, 4.3f, 2.6f, 4.8f)
                quadTo(2.3f, 5.3f, 2.2f, 5.8f)
                quadTo(2.1f, 6.2f, 2.1f, 11f)
                quadTo(2.1f, 15.8f, 2.2f, 16.3f)
                quadTo(2.4f, 16.9f, 2.7f, 17.4f)
                quadTo(3.1f, 17.9f, 3.4f, 18.2f)
                lineTo(4.2f, 18.6f)
                quadTo(4.6f, 18.7f, 5.8f, 18.8f)
                quadTo(7f, 19f, 7.7f, 19.1f)
                quadTo(8.4f, 19.3f, 8.9f, 19.5f)
                quadTo(9.4f, 19.7f, 10.1f, 20.2f)
                quadTo(10.8f, 20.7f, 11.3f, 20.8f)
                quadTo(11.8f, 20.9f, 12.2f, 20.8f)
                quadTo(12.7f, 20.7f, 13.4f, 20.2f)
                quadTo(14f, 19.8f, 14.5f, 19.5f)
                quadTo(15f, 19.3f, 15.7f, 19.1f)
                quadTo(16.4f, 19f, 17.7f, 18.8f)
                quadTo(19f, 18.7f, 19.4f, 18.5f)
                quadTo(19.8f, 18.3f, 20.2f, 18f)
                quadTo(20.5f, 17.8f, 20.9f, 17.3f)
                quadTo(21.2f, 16.8f, 21.3f, 16.3f)
                quadTo(21.4f, 15.8f, 21.4f, 11.2f)
                quadTo(21.5f, 6.6f, 21.3f, 6f)
                quadTo(21.2f, 5.3f, 20.8f, 4.7f)
                quadTo(20.4f, 4.1f, 20.1f, 3.9f)
                quadTo(19.8f, 3.7f, 19.4f, 3.5f)
                quadTo(19f, 3.3f, 18.2f, 3.3f)
                quadTo(17.4f, 3.2f, 16.2f, 3.4f)
                quadTo(15f, 3.5f, 14.3f, 3.7f)
                quadTo(13.6f, 3.9f, 12.9f, 4.2f)
                quadTo(12.2f, 4.5f, 11.9f, 4.5f)
                quadTo(11.7f, 4.5f, 10.1f, 4f)
                quadTo(8.5f, 3.5f, 7.4f, 3.4f)
                quadTo(6.2f, 3.2f, 5.5f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(11.75f, 7.45f)
                curveTo(10.49f, 6.19f, 8.39f, 5.35f, 5.45f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, false, 4.19f, 6.61f)
                lineTo(4.19f, 15.43f)
                arcTo(1.26f, 1.26f, 0f, false, false, 5.45f, 16.69f)
                curveTo(8.39f, 16.69f, 10.49f, 17.53f, 11.75f, 18.79f)
                curveTo(13.01f, 17.53f, 15.11f, 16.69f, 18.05f, 16.69f)
                arcTo(1.26f, 1.26f, 0f, false, false, 19.31f, 15.43f)
                lineTo(19.31f, 6.61f)
                arcTo(1.26f, 1.26f, 0f, false, false, 18.05f, 5.35f)
                curveTo(15.11f, 5.35f, 13.01f, 6.19f, 11.75f, 7.45f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 7.45f)
                curveTo(10.49f, 6.19f, 8.39f, 5.35f, 5.45f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, false, 4.19f, 6.61f)
                lineTo(4.19f, 15.43f)
                arcTo(1.26f, 1.26f, 0f, false, false, 5.45f, 16.69f)
                curveTo(8.39f, 16.69f, 10.49f, 17.53f, 11.75f, 18.79f)
                curveTo(13.01f, 17.53f, 15.11f, 16.69f, 18.05f, 16.69f)
                arcTo(1.26f, 1.26f, 0f, false, false, 19.31f, 15.43f)
                lineTo(19.31f, 6.61f)
                arcTo(1.26f, 1.26f, 0f, false, false, 18.05f, 5.35f)
                curveTo(15.11f, 5.35f, 13.01f, 6.19f, 11.75f, 7.45f)
                moveTo(11.75f, 7.45f)
                lineTo(11.75f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.33f, 7.11f)
                lineTo(15.56f, 7.26f)
                lineTo(14.79f, 7.49f)
                lineTo(14.15f, 7.76f)
                lineTo(13.55f, 8.1f)
                moveTo(13.39f, 9.53f)
                lineTo(13.4f, 9.53f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.45f)
                quadTo(12.36f, 1.78f, 13.69f, 2.11f)
                quadTo(12.36f, 2.44f, 12.03f, 3.77f)
                quadTo(11.7f, 2.44f, 10.37f, 2.11f)
                quadTo(11.7f, 1.78f, 12.03f, 0.45f)
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val Bookmark: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Bookmark", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.8f)
                quadTo(7.9f, 2.8f, 7.4f, 3f)
                quadTo(6.9f, 3.1f, 6.4f, 3.5f)
                quadTo(5.8f, 3.8f, 5.5f, 4.4f)
                quadTo(5.1f, 4.9f, 4.9f, 5.5f)
                quadTo(4.7f, 6.1f, 4.7f, 12.8f)
                quadTo(4.7f, 19.6f, 4.8f, 20.1f)
                quadTo(5f, 20.6f, 5.2f, 20.9f)
                quadTo(5.4f, 21.2f, 5.7f, 21.4f)
                quadTo(6f, 21.6f, 6.3f, 21.6f)
                quadTo(6.6f, 21.7f, 7f, 21.7f)
                quadTo(7.3f, 21.7f, 7.6f, 21.6f)
                quadTo(7.9f, 21.4f, 9.8f, 20.3f)
                quadTo(11.6f, 19.2f, 12f, 19.1f)
                quadTo(12.4f, 19f, 12.7f, 19.1f)
                quadTo(13f, 19.2f, 15f, 20.4f)
                quadTo(17f, 21.6f, 17.5f, 21.7f)
                quadTo(17.9f, 21.7f, 18.4f, 21.6f)
                quadTo(18.9f, 21.4f, 19.2f, 21f)
                quadTo(19.6f, 20.6f, 19.8f, 20.1f)
                quadTo(19.9f, 19.6f, 19.9f, 13f)
                quadTo(19.9f, 6.5f, 19.8f, 6f)
                quadTo(19.8f, 5.5f, 19.6f, 5.1f)
                quadTo(19.4f, 4.6f, 19.1f, 4.2f)
                lineTo(18.5f, 3.6f)
                quadTo(18.2f, 3.3f, 17.7f, 3.1f)
                quadTo(17.3f, 2.9f, 16.9f, 2.9f)
                quadTo(16.6f, 2.8f, 12.2f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 2f)
                quadTo(7.4f, 2f, 6.8f, 2.2f)
                quadTo(6.3f, 2.3f, 5.8f, 2.7f)
                quadTo(5.3f, 3f, 4.9f, 3.6f)
                quadTo(4.5f, 4.1f, 4.4f, 4.7f)
                quadTo(4.2f, 5.3f, 4.2f, 12f)
                quadTo(4.1f, 18.8f, 4.3f, 19.3f)
                quadTo(4.4f, 19.8f, 4.6f, 20.1f)
                quadTo(4.9f, 20.4f, 5.2f, 20.6f)
                quadTo(5.4f, 20.8f, 5.8f, 20.8f)
                quadTo(6.1f, 20.9f, 6.4f, 20.9f)
                quadTo(6.7f, 20.9f, 7.1f, 20.8f)
                quadTo(7.4f, 20.6f, 9.2f, 19.5f)
                quadTo(11f, 18.4f, 11.4f, 18.3f)
                quadTo(11.8f, 18.2f, 12.2f, 18.3f)
                quadTo(12.5f, 18.4f, 14.5f, 19.6f)
                quadTo(16.5f, 20.8f, 16.9f, 20.9f)
                quadTo(17.4f, 20.9f, 17.8f, 20.8f)
                quadTo(18.3f, 20.6f, 18.7f, 20.2f)
                quadTo(19.1f, 19.8f, 19.2f, 19.3f)
                quadTo(19.4f, 18.8f, 19.4f, 12.2f)
                quadTo(19.4f, 5.7f, 19.3f, 5.2f)
                quadTo(19.2f, 4.7f, 19f, 4.3f)
                quadTo(18.8f, 3.8f, 18.5f, 3.4f)
                lineTo(17.9f, 2.8f)
                quadTo(17.6f, 2.5f, 17.2f, 2.3f)
                quadTo(16.7f, 2.1f, 16.4f, 2.1f)
                quadTo(16f, 2f, 11.7f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(7.97f, 4.09f)
                lineTo(15.53f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 5.77f)
                lineTo(17.21f, 18.79f)
                lineTo(11.75f, 15.43f)
                lineTo(6.29f, 18.79f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.97f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 4.09f)
                lineTo(15.53f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 5.77f)
                lineTo(17.21f, 18.79f)
                lineTo(11.75f, 15.43f)
                lineTo(6.29f, 18.79f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.97f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.08f, 5.73f)
                lineTo(8.4f, 5.73f)
                lineTo(8.22f, 5.76f)
                lineTo(7.96f, 5.91f)
                moveTo(7.94f, 7.41f)
                lineTo(7.95f, 7.41f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.99f, 0.58f)
                quadTo(21.36f, 2.06f, 22.84f, 2.43f)
                quadTo(21.36f, 2.8f, 20.99f, 4.28f)
                quadTo(20.62f, 2.8f, 19.14f, 2.43f)
                quadTo(20.62f, 2.06f, 20.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Brush: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Brush", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(19.8f, 2.2f)
                quadTo(18.6f, 2.2f, 18.2f, 2.5f)
                quadTo(17.8f, 2.8f, 15.5f, 5.1f)
                quadTo(13.2f, 7.4f, 12.8f, 7.5f)
                quadTo(12.4f, 7.6f, 11.5f, 7.5f)
                quadTo(10.6f, 7.4f, 10.1f, 7.6f)
                quadTo(9.5f, 7.8f, 9.2f, 8.1f)
                quadTo(8.8f, 8.3f, 7.3f, 9.9f)
                quadTo(5.8f, 11.4f, 5.4f, 12.2f)
                quadTo(4.9f, 12.9f, 4.5f, 13.8f)
                quadTo(4f, 14.8f, 3.2f, 17.3f)
                quadTo(2.4f, 19.8f, 2.3f, 20.1f)
                quadTo(2.3f, 20.4f, 2.4f, 20.7f)
                lineTo(2.6f, 21.3f)
                quadTo(2.8f, 21.6f, 3f, 21.8f)
                quadTo(3.2f, 22f, 3.6f, 22.2f)
                quadTo(4f, 22.4f, 4.5f, 22.4f)
                quadTo(5f, 22.4f, 6.9f, 21.8f)
                quadTo(8.9f, 21.1f, 9.9f, 20.7f)
                quadTo(11f, 20.3f, 11.7f, 19.9f)
                quadTo(12.4f, 19.5f, 13f, 19.1f)
                quadTo(13.7f, 18.6f, 15.2f, 17.1f)
                quadTo(16.7f, 15.6f, 16.9f, 15.3f)
                quadTo(17.1f, 15f, 17.2f, 14.6f)
                quadTo(17.3f, 14.2f, 17.3f, 13.8f)
                quadTo(17.3f, 13.4f, 17.2f, 12.9f)
                quadTo(17.1f, 12.4f, 17.2f, 12f)
                quadTo(17.3f, 11.7f, 19.7f, 9.3f)
                quadTo(22.1f, 6.8f, 22.3f, 6.5f)
                quadTo(22.5f, 6.2f, 22.6f, 5.7f)
                quadTo(22.7f, 5.3f, 22.7f, 4.9f)
                quadTo(22.7f, 4.5f, 22.6f, 4.1f)
                quadTo(22.5f, 3.8f, 22.3f, 3.4f)
                quadTo(22.1f, 3.1f, 21.8f, 2.8f)
                lineTo(21.2f, 2.4f)
                quadTo(21f, 2.2f, 19.8f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.2f, 1.4f)
                quadTo(18.1f, 1.4f, 17.7f, 1.7f)
                quadTo(17.2f, 2f, 14.9f, 4.3f)
                quadTo(12.6f, 6.6f, 12.2f, 6.7f)
                quadTo(11.8f, 6.8f, 11f, 6.7f)
                quadTo(10.1f, 6.6f, 9.5f, 6.8f)
                quadTo(9f, 7f, 8.6f, 7.3f)
                quadTo(8.3f, 7.5f, 6.8f, 9.1f)
                quadTo(5.3f, 10.6f, 4.8f, 11.4f)
                quadTo(4.3f, 12.1f, 3.9f, 13f)
                quadTo(3.5f, 14f, 2.6f, 16.5f)
                quadTo(1.8f, 19f, 1.8f, 19.3f)
                lineTo(1.8f, 19.9f)
                quadTo(1.9f, 20.2f, 2.1f, 20.5f)
                quadTo(2.2f, 20.8f, 2.4f, 21f)
                quadTo(2.6f, 21.2f, 3f, 21.4f)
                quadTo(3.4f, 21.6f, 3.9f, 21.6f)
                quadTo(4.4f, 21.6f, 6.4f, 21f)
                quadTo(8.3f, 20.3f, 9.4f, 19.9f)
                quadTo(10.4f, 19.5f, 11.1f, 19.1f)
                lineTo(12.5f, 18.3f)
                quadTo(13.1f, 17.8f, 14.6f, 16.3f)
                quadTo(16.2f, 14.8f, 16.3f, 14.5f)
                quadTo(16.5f, 14.2f, 16.6f, 13.8f)
                quadTo(16.8f, 13.4f, 16.8f, 13f)
                quadTo(16.8f, 12.6f, 16.7f, 12.1f)
                quadTo(16.6f, 11.6f, 16.7f, 11.2f)
                quadTo(16.8f, 10.9f, 19.1f, 8.5f)
                quadTo(21.5f, 6f, 21.7f, 5.7f)
                quadTo(21.9f, 5.4f, 22.1f, 4.9f)
                quadTo(22.2f, 4.5f, 22.2f, 4.1f)
                quadTo(22.2f, 3.7f, 22.1f, 3.3f)
                quadTo(22f, 3f, 21.8f, 2.6f)
                quadTo(21.6f, 2.3f, 21.3f, 2f)
                lineTo(20.7f, 1.6f)
                quadTo(20.4f, 1.4f, 19.2f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.73f, 10.67f)
                lineTo(19.26f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(7.83f, 10.99f)
                curveTo(5.54f, 13.28f, 5.06f, 16.06f, 3.91f, 19.49f)
                curveTo(7.34f, 18.34f, 10.12f, 17.86f, 12.41f, 15.57f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.73f, 10.67f)
                lineTo(19.26f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(7.83f, 10.99f)
                curveTo(5.54f, 13.28f, 5.06f, 16.06f, 3.91f, 19.49f)
                curveTo(7.34f, 18.34f, 10.12f, 17.86f, 12.41f, 15.57f)
                close()
                moveTo(11.09f, 9.04f)
                lineTo(14.36f, 12.31f)
                arcTo(0.92f, 0.92f, 0f, false, true, 14.36f, 13.61f)
                lineTo(12.41f, 15.57f)
                lineTo(7.83f, 10.99f)
                lineTo(9.79f, 9.04f)
                arcTo(0.92f, 0.92f, 0f, false, true, 11.09f, 9.04f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.83f, 10.99f)
                curveTo(5.54f, 13.28f, 5.06f, 16.06f, 3.91f, 19.49f)
                curveTo(7.34f, 18.34f, 10.12f, 17.86f, 12.41f, 15.57f)
                moveTo(11.09f, 9.04f)
                lineTo(14.36f, 12.31f)
                arcTo(0.92f, 0.92f, 0f, false, true, 14.36f, 13.61f)
                lineTo(12.41f, 15.57f)
                lineTo(7.83f, 10.99f)
                lineTo(9.79f, 9.04f)
                arcTo(0.92f, 0.92f, 0f, false, true, 11.09f, 9.04f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.86f, 13.58f)
                lineTo(7.27f, 14.71f)
                moveTo(6.71f, 16.12f)
                lineTo(6.72f, 16.12f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(22.27f, 21.05f)
                quadTo(22.54f, 22f, 23.49f, 22.27f)
                quadTo(22.54f, 22.54f, 22.27f, 23.49f)
                quadTo(22f, 22.54f, 21.05f, 22.27f)
                quadTo(22f, 22f, 22.27f, 21.05f)
            }
        }.build()
    }

    val Camera: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Camera", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 3.6f)
                quadTo(9.5f, 3.6f, 9f, 3.8f)
                quadTo(8.5f, 4f, 8f, 4.6f)
                quadTo(7.5f, 5.2f, 7.3f, 5.4f)
                quadTo(7f, 5.6f, 5.9f, 5.7f)
                quadTo(4.8f, 5.8f, 4.2f, 6f)
                quadTo(3.6f, 6.2f, 3.2f, 6.6f)
                quadTo(2.7f, 7f, 2.4f, 7.4f)
                quadTo(2.1f, 7.8f, 2.1f, 8.2f)
                quadTo(2f, 8.6f, 2f, 13.7f)
                lineTo(2f, 19f)
                quadTo(2f, 19.2f, 2.1f, 19.5f)
                quadTo(2.3f, 19.8f, 2.6f, 20.3f)
                lineTo(3.3f, 21f)
                lineTo(4.1f, 21.4f)
                quadTo(4.5f, 21.6f, 4.9f, 21.7f)
                lineTo(19.6f, 21.7f)
                quadTo(20.1f, 21.6f, 20.5f, 21.4f)
                quadTo(21f, 21.2f, 21.4f, 20.9f)
                quadTo(21.8f, 20.6f, 22f, 20.2f)
                quadTo(22.3f, 19.9f, 22.6f, 19.1f)
                quadTo(22.8f, 18.4f, 22.8f, 13.9f)
                lineTo(22.8f, 8.9f)
                quadTo(22.7f, 8.4f, 22.5f, 8f)
                quadTo(22.3f, 7.6f, 21.9f, 7.1f)
                quadTo(21.5f, 6.6f, 21f, 6.3f)
                quadTo(20.5f, 6f, 20f, 5.9f)
                quadTo(19.5f, 5.7f, 18.7f, 5.7f)
                quadTo(17.9f, 5.7f, 17.6f, 5.6f)
                quadTo(17.4f, 5.4f, 17.2f, 5.3f)
                lineTo(16.6f, 4.7f)
                quadTo(16.3f, 4.2f, 15.9f, 3.9f)
                quadTo(15.5f, 3.7f, 15.2f, 3.6f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 2.8f)
                quadTo(9f, 2.8f, 8.4f, 3f)
                quadTo(7.9f, 3.2f, 7.5f, 3.8f)
                quadTo(7f, 4.4f, 6.7f, 4.6f)
                quadTo(6.5f, 4.8f, 5.4f, 4.9f)
                quadTo(4.2f, 5f, 3.6f, 5.2f)
                quadTo(3f, 5.4f, 2.6f, 5.8f)
                quadTo(2.2f, 6.2f, 1.9f, 6.6f)
                quadTo(1.6f, 7f, 1.5f, 7.4f)
                quadTo(1.4f, 7.8f, 1.4f, 12.9f)
                lineTo(1.4f, 18.2f)
                quadTo(1.4f, 18.4f, 1.6f, 18.7f)
                quadTo(1.7f, 19f, 2.1f, 19.5f)
                quadTo(2.4f, 19.9f, 2.8f, 20.2f)
                quadTo(3.1f, 20.4f, 3.5f, 20.6f)
                quadTo(3.9f, 20.8f, 4.4f, 20.9f)
                lineTo(19f, 20.9f)
                quadTo(19.5f, 20.8f, 20f, 20.6f)
                quadTo(20.4f, 20.4f, 20.8f, 20.1f)
                quadTo(21.2f, 19.8f, 21.5f, 19.4f)
                quadTo(21.8f, 19.1f, 22f, 18.3f)
                quadTo(22.3f, 17.6f, 22.3f, 13.1f)
                quadTo(22.3f, 8.6f, 22.2f, 8.1f)
                quadTo(22.1f, 7.6f, 21.9f, 7.2f)
                quadTo(21.8f, 6.8f, 21.4f, 6.3f)
                quadTo(21f, 5.8f, 20.5f, 5.5f)
                quadTo(20f, 5.2f, 19.5f, 5.1f)
                quadTo(19f, 4.9f, 18.2f, 4.9f)
                quadTo(17.4f, 4.9f, 17.1f, 4.8f)
                quadTo(16.8f, 4.6f, 16.6f, 4.5f)
                quadTo(16.4f, 4.3f, 16.1f, 3.9f)
                quadTo(15.8f, 3.4f, 15.4f, 3.1f)
                quadTo(15f, 2.9f, 14.6f, 2.8f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.03f, 7.03f)
                lineTo(7.97f, 7.03f)
                lineTo(9.23f, 4.93f)
                lineTo(14.27f, 4.93f)
                lineTo(15.53f, 7.03f)
                lineTo(18.47f, 7.03f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 8.71f)
                lineTo(20.15f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.79f)
                lineTo(5.03f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 17.11f)
                lineTo(3.35f, 8.71f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 7.03f)
                lineTo(7.97f, 7.03f)
                lineTo(9.23f, 4.93f)
                lineTo(14.27f, 4.93f)
                lineTo(15.53f, 7.03f)
                lineTo(18.47f, 7.03f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 8.71f)
                lineTo(20.15f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.79f)
                lineTo(5.03f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 17.11f)
                lineTo(3.35f, 8.71f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 7.03f)
                moveTo(14.27f, 12.91f)
                arcTo(2.52f, 2.52f, 0f, true, true, 9.23f, 12.91f)
                arcTo(2.52f, 2.52f, 0f, true, true, 14.27f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.52f, 6.57f)
                lineTo(10.2f, 6.67f)
                lineTo(10f, 6.84f)
                lineTo(9.38f, 7.86f)
                lineTo(9.06f, 8.23f)
                lineTo(8.73f, 8.46f)
                lineTo(8.28f, 8.63f)
                moveTo(6.77f, 8.67f)
                lineTo(6.78f, 8.67f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(18.11f, 0.58f)
                quadTo(18.48f, 2.06f, 19.96f, 2.43f)
                quadTo(18.48f, 2.8f, 18.11f, 4.28f)
                quadTo(17.74f, 2.8f, 16.26f, 2.43f)
                quadTo(17.74f, 2.06f, 18.11f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ChartColumn: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ChartColumn", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.1f, 4f)
                quadTo(11.3f, 4.1f, 10.7f, 4.3f)
                quadTo(10.2f, 4.6f, 9.7f, 5f)
                quadTo(9.3f, 5.4f, 9.1f, 6f)
                quadTo(8.9f, 6.5f, 8.9f, 7.4f)
                quadTo(8.9f, 8.3f, 8.6f, 8.7f)
                quadTo(8.4f, 9.1f, 8f, 9.3f)
                quadTo(7.7f, 9.4f, 6.8f, 9.5f)
                quadTo(6f, 9.5f, 5.6f, 9.6f)
                quadTo(5.2f, 9.7f, 4.8f, 10f)
                quadTo(4.4f, 10.3f, 4.1f, 10.6f)
                quadTo(3.8f, 11f, 3.6f, 11.6f)
                quadTo(3.4f, 12.2f, 3.4f, 14.2f)
                quadTo(3.4f, 16.2f, 3.2f, 16.5f)
                quadTo(3f, 16.9f, 2.5f, 17.3f)
                quadTo(2f, 17.8f, 2f, 19.6f)
                quadTo(2f, 21.4f, 2.5f, 21.8f)
                quadTo(3f, 22.2f, 3.6f, 22.4f)
                quadTo(4.2f, 22.5f, 12.2f, 22.5f)
                lineTo(20.7f, 22.5f)
                quadTo(21f, 22.4f, 21.4f, 22.3f)
                quadTo(21.7f, 22.2f, 22.1f, 21.9f)
                quadTo(22.4f, 21.6f, 22.7f, 21.2f)
                quadTo(23f, 20.7f, 23.1f, 20.6f)
                lineTo(23.1f, 19.6f)
                quadTo(23.1f, 18.8f, 22.9f, 18.3f)
                quadTo(22.7f, 17.8f, 22.1f, 17.3f)
                quadTo(21.5f, 16.8f, 21.4f, 16.5f)
                quadTo(21.2f, 16.2f, 21.2f, 13f)
                quadTo(21.2f, 9.8f, 21.1f, 9.4f)
                quadTo(21f, 9f, 20.9f, 8.7f)
                quadTo(20.7f, 8.3f, 20.4f, 7.9f)
                lineTo(19.6f, 7.3f)
                quadTo(19.2f, 7.1f, 18.8f, 7f)
                lineTo(17.6f, 7f)
                quadTo(16.8f, 7f, 16.5f, 6.8f)
                quadTo(16.2f, 6.7f, 15.9f, 6.5f)
                quadTo(15.7f, 6.3f, 15.3f, 5.6f)
                quadTo(14.9f, 5f, 14.4f, 4.6f)
                quadTo(13.9f, 4.2f, 13.4f, 4.1f)
                quadTo(12.9f, 4f, 12.1f, 4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.5f, 3.2f)
                quadTo(10.7f, 3.3f, 10.2f, 3.5f)
                quadTo(9.6f, 3.8f, 9.2f, 4.2f)
                quadTo(8.8f, 4.6f, 8.6f, 5.2f)
                quadTo(8.4f, 5.7f, 8.3f, 6.6f)
                quadTo(8.3f, 7.5f, 8.1f, 7.9f)
                quadTo(7.8f, 8.3f, 7.5f, 8.5f)
                quadTo(7.1f, 8.6f, 6.3f, 8.7f)
                quadTo(5.4f, 8.7f, 5f, 8.8f)
                quadTo(4.6f, 8.9f, 4.2f, 9.2f)
                quadTo(3.8f, 9.5f, 3.6f, 9.8f)
                quadTo(3.3f, 10.2f, 3.1f, 10.8f)
                quadTo(2.9f, 11.4f, 2.9f, 13.4f)
                quadTo(2.8f, 15.4f, 2.7f, 15.7f)
                quadTo(2.5f, 16.1f, 2f, 16.5f)
                quadTo(1.4f, 17f, 1.4f, 18.8f)
                quadTo(1.4f, 20.6f, 1.9f, 21f)
                quadTo(2.4f, 21.4f, 3f, 21.6f)
                quadTo(3.6f, 21.7f, 11.7f, 21.7f)
                lineTo(20.1f, 21.7f)
                quadTo(20.5f, 21.6f, 20.8f, 21.5f)
                quadTo(21.1f, 21.4f, 21.5f, 21.1f)
                quadTo(21.9f, 20.8f, 22.2f, 20.4f)
                quadTo(22.5f, 19.9f, 22.5f, 19.8f)
                quadTo(22.6f, 19.6f, 22.6f, 18.8f)
                quadTo(22.6f, 18f, 22.3f, 17.5f)
                quadTo(22.1f, 17f, 21.5f, 16.5f)
                quadTo(21f, 16f, 20.8f, 15.7f)
                quadTo(20.7f, 15.4f, 20.6f, 12.2f)
                quadTo(20.6f, 9f, 20.5f, 8.6f)
                quadTo(20.5f, 8.2f, 20.3f, 7.9f)
                quadTo(20.2f, 7.5f, 19.8f, 7.1f)
                lineTo(19f, 6.5f)
                quadTo(18.6f, 6.3f, 18.2f, 6.2f)
                lineTo(17f, 6.2f)
                quadTo(16.2f, 6.2f, 15.9f, 6f)
                quadTo(15.6f, 5.9f, 15.4f, 5.7f)
                quadTo(15.2f, 5.5f, 14.8f, 4.8f)
                quadTo(14.4f, 4.2f, 13.9f, 3.8f)
                quadTo(13.4f, 3.4f, 12.8f, 3.3f)
                quadTo(12.3f, 3.2f, 11.5f, 3.2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 18.79f)
                lineTo(19.73f, 18.79f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.03f, 16.27f)
                lineTo(5.03f, 11.65f)
                arcTo(0.84f, 0.84f, 0f, false, true, 5.87f, 10.81f)
                lineTo(6.71f, 10.81f)
                arcTo(0.84f, 0.84f, 0f, false, true, 7.55f, 11.65f)
                lineTo(7.55f, 16.27f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 18.79f)
                lineTo(19.73f, 18.79f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.03f, 16.27f)
                lineTo(5.03f, 11.65f)
                arcTo(0.84f, 0.84f, 0f, false, true, 5.87f, 10.81f)
                lineTo(6.71f, 10.81f)
                arcTo(0.84f, 0.84f, 0f, false, true, 7.55f, 11.65f)
                lineTo(7.55f, 16.27f)
                close()
                moveTo(10.49f, 16.27f)
                lineTo(10.49f, 6.19f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 5.35f)
                lineTo(12.17f, 5.35f)
                arcTo(0.84f, 0.84f, 0f, false, true, 13.01f, 6.19f)
                lineTo(13.01f, 16.27f)
                close()
                moveTo(15.95f, 16.27f)
                lineTo(15.95f, 9.13f)
                arcTo(0.84f, 0.84f, 0f, false, true, 16.79f, 8.29f)
                lineTo(17.63f, 8.29f)
                arcTo(0.84f, 0.84f, 0f, false, true, 18.47f, 9.13f)
                lineTo(18.47f, 16.27f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 16.27f)
                lineTo(5.03f, 11.65f)
                arcTo(0.84f, 0.84f, 0f, false, true, 5.87f, 10.81f)
                lineTo(6.71f, 10.81f)
                arcTo(0.84f, 0.84f, 0f, false, true, 7.55f, 11.65f)
                lineTo(7.55f, 16.27f)
                close()
                moveTo(10.49f, 16.27f)
                lineTo(10.49f, 6.19f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 5.35f)
                lineTo(12.17f, 5.35f)
                arcTo(0.84f, 0.84f, 0f, false, true, 13.01f, 6.19f)
                lineTo(13.01f, 16.27f)
                close()
                moveTo(15.95f, 16.27f)
                lineTo(15.95f, 9.13f)
                arcTo(0.84f, 0.84f, 0f, false, true, 16.79f, 8.29f)
                lineTo(17.63f, 8.29f)
                arcTo(0.84f, 0.84f, 0f, false, true, 18.47f, 9.13f)
                lineTo(18.47f, 16.27f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.19f, 4.14f)
                curveTo(15.59f, 3.63f, 14.49f, 2.95f, 14.49f, 2.1f)
                curveTo(14.49f, 0.91f, 15.85f, 0.74f, 16.19f, 1.67f)
                curveTo(16.53f, 0.74f, 17.89f, 0.91f, 17.89f, 2.1f)
                curveTo(17.89f, 2.95f, 16.79f, 3.63f, 16.19f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(1.79f, 7.93f)
                quadTo(2.06f, 8.88f, 3.01f, 9.15f)
                quadTo(2.06f, 9.42f, 1.79f, 10.37f)
                quadTo(1.52f, 9.42f, 0.57f, 9.15f)
                quadTo(1.52f, 8.88f, 1.79f, 7.93f)
            }
        }.build()
    }

    val Check: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Check", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(18.4f, 4.9f)
                quadTo(18f, 4.9f, 17.6f, 5.1f)
                quadTo(17.2f, 5.2f, 16.9f, 5.5f)
                quadTo(16.6f, 5.7f, 13.8f, 8.7f)
                quadTo(11.1f, 11.7f, 10.9f, 11.9f)
                lineTo(10.3f, 12.1f)
                lineTo(9.7f, 12.1f)
                quadTo(9.4f, 12f, 8.6f, 11.2f)
                quadTo(7.7f, 10.4f, 7.4f, 10.3f)
                quadTo(7f, 10.1f, 6.7f, 10f)
                quadTo(6.3f, 9.9f, 5.9f, 10f)
                quadTo(5.4f, 10f, 5.1f, 10.1f)
                quadTo(4.7f, 10.2f, 4.4f, 10.4f)
                quadTo(4.1f, 10.6f, 3.8f, 11f)
                quadTo(3.5f, 11.3f, 3.3f, 11.7f)
                lineTo(3.1f, 12.5f)
                lineTo(3.1f, 13.2f)
                quadTo(3.1f, 13.6f, 3.3f, 14f)
                quadTo(3.5f, 14.4f, 3.7f, 14.7f)
                lineTo(6.3f, 17.3f)
                quadTo(8.6f, 19.5f, 9f, 19.7f)
                quadTo(9.5f, 19.9f, 10f, 20f)
                quadTo(10.4f, 20f, 10.8f, 19.9f)
                quadTo(11.2f, 19.8f, 11.6f, 19.6f)
                quadTo(12.1f, 19.4f, 16.6f, 14.4f)
                quadTo(21.1f, 9.4f, 21.3f, 9f)
                quadTo(21.5f, 8.6f, 21.5f, 8.2f)
                lineTo(21.5f, 7.4f)
                quadTo(21.4f, 7f, 21.2f, 6.6f)
                quadTo(21f, 6.2f, 20.7f, 5.8f)
                quadTo(20.4f, 5.5f, 20f, 5.3f)
                quadTo(19.7f, 5.1f, 19.3f, 5f)
                quadTo(18.9f, 4.9f, 18.4f, 4.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.9f, 4.1f)
                quadTo(17.4f, 4.1f, 17f, 4.3f)
                quadTo(16.6f, 4.4f, 16.3f, 4.7f)
                quadTo(16f, 4.9f, 13.3f, 7.9f)
                quadTo(10.6f, 10.9f, 10.3f, 11.1f)
                quadTo(10.1f, 11.2f, 9.8f, 11.3f)
                lineTo(9.2f, 11.3f)
                quadTo(8.9f, 11.2f, 8f, 10.4f)
                quadTo(7.1f, 9.6f, 6.8f, 9.5f)
                quadTo(6.5f, 9.3f, 6.1f, 9.2f)
                quadTo(5.8f, 9.1f, 5.3f, 9.2f)
                quadTo(4.9f, 9.2f, 4.5f, 9.3f)
                quadTo(4.2f, 9.4f, 3.8f, 9.6f)
                quadTo(3.5f, 9.8f, 3.2f, 10.2f)
                quadTo(3f, 10.5f, 2.8f, 10.9f)
                quadTo(2.6f, 11.3f, 2.6f, 11.7f)
                quadTo(2.5f, 12.1f, 2.5f, 12.4f)
                quadTo(2.6f, 12.8f, 2.8f, 13.2f)
                quadTo(2.9f, 13.6f, 3.2f, 13.9f)
                quadTo(3.4f, 14.2f, 5.7f, 16.5f)
                quadTo(8f, 18.7f, 8.5f, 18.9f)
                quadTo(9f, 19.1f, 9.4f, 19.2f)
                quadTo(9.8f, 19.2f, 10.2f, 19.1f)
                quadTo(10.6f, 19f, 11.1f, 18.8f)
                quadTo(11.5f, 18.6f, 16f, 13.6f)
                quadTo(20.5f, 8.6f, 20.7f, 8.2f)
                quadTo(20.9f, 7.8f, 21f, 7.4f)
                quadTo(21f, 7f, 20.9f, 6.6f)
                quadTo(20.9f, 6.2f, 20.7f, 5.8f)
                quadTo(20.5f, 5.4f, 20.2f, 5f)
                quadTo(19.8f, 4.7f, 19.5f, 4.5f)
                quadTo(19.1f, 4.3f, 18.7f, 4.2f)
                quadTo(18.3f, 4.1f, 17.9f, 4.1f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 12.07f)
                lineTo(9.65f, 16.27f)
                lineTo(18.05f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 12.07f)
                lineTo(9.65f, 16.27f)
                lineTo(18.05f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.75f, 6.6f)
                lineTo(16.2f, 8.26f)
                moveTo(15.39f, 9.16f)
                lineTo(15.4f, 9.16f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 4.14f)
                curveTo(11.43f, 3.63f, 10.33f, 2.95f, 10.33f, 2.1f)
                curveTo(10.33f, 0.91f, 11.69f, 0.74f, 12.03f, 1.67f)
                curveTo(12.37f, 0.74f, 13.73f, 0.91f, 13.73f, 2.1f)
                curveTo(13.73f, 2.95f, 12.63f, 3.63f, 12.03f, 4.14f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ChevronDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ChevronDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(7.2f, 7f)
                quadTo(6.7f, 7f, 6.1f, 7.3f)
                quadTo(5.5f, 7.6f, 5.1f, 8.1f)
                quadTo(4.6f, 8.6f, 4.5f, 9.2f)
                quadTo(4.3f, 9.8f, 4.3f, 10.1f)
                quadTo(4.3f, 10.4f, 4.5f, 10.8f)
                quadTo(4.6f, 11.1f, 4.9f, 11.6f)
                quadTo(5.2f, 12f, 7.7f, 14.6f)
                quadTo(10.3f, 17.1f, 10.6f, 17.3f)
                lineTo(11.2f, 17.7f)
                quadTo(11.5f, 17.8f, 12.2f, 17.8f)
                quadTo(12.9f, 17.9f, 13.2f, 17.8f)
                quadTo(13.5f, 17.7f, 13.8f, 17.5f)
                quadTo(14.2f, 17.3f, 16.8f, 14.6f)
                quadTo(19.5f, 11.9f, 19.7f, 11.6f)
                quadTo(19.9f, 11.4f, 20f, 11f)
                quadTo(20.2f, 10.7f, 20.2f, 10.2f)
                quadTo(20.3f, 9.6f, 20.1f, 9f)
                quadTo(19.9f, 8.5f, 19.5f, 8f)
                quadTo(19.1f, 7.6f, 18.6f, 7.3f)
                quadTo(18.1f, 7.1f, 17.5f, 7f)
                quadTo(17f, 7f, 16.5f, 7.2f)
                quadTo(16f, 7.3f, 15.7f, 7.5f)
                quadTo(15.4f, 7.8f, 14.3f, 8.8f)
                quadTo(13.2f, 9.9f, 13f, 10f)
                lineTo(12.6f, 10.2f)
                lineTo(12.1f, 10.2f)
                quadTo(11.8f, 10.1f, 11.6f, 10f)
                quadTo(11.4f, 9.8f, 10.3f, 8.8f)
                quadTo(9.3f, 7.8f, 9f, 7.6f)
                quadTo(8.7f, 7.4f, 8.2f, 7.2f)
                quadTo(7.8f, 7f, 7.2f, 7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.7f, 6.2f)
                quadTo(6.2f, 6.2f, 5.6f, 6.5f)
                quadTo(5f, 6.8f, 4.5f, 7.3f)
                quadTo(4.1f, 7.8f, 3.9f, 8.4f)
                quadTo(3.8f, 9f, 3.8f, 9.3f)
                quadTo(3.8f, 9.6f, 3.9f, 10f)
                quadTo(4f, 10.3f, 4.3f, 10.8f)
                quadTo(4.6f, 11.2f, 7.2f, 13.8f)
                quadTo(9.7f, 16.3f, 10f, 16.5f)
                lineTo(10.6f, 16.9f)
                quadTo(11f, 17f, 11.6f, 17f)
                quadTo(12.3f, 17.1f, 12.6f, 17f)
                quadTo(13f, 16.9f, 13.3f, 16.7f)
                quadTo(13.6f, 16.5f, 16.3f, 13.8f)
                quadTo(19f, 11.1f, 19.2f, 10.8f)
                quadTo(19.4f, 10.6f, 19.5f, 10.2f)
                quadTo(19.6f, 9.9f, 19.7f, 9.4f)
                quadTo(19.7f, 8.8f, 19.5f, 8.2f)
                quadTo(19.4f, 7.7f, 19f, 7.2f)
                quadTo(18.6f, 6.8f, 18f, 6.5f)
                quadTo(17.5f, 6.3f, 17f, 6.2f)
                quadTo(16.4f, 6.2f, 15.9f, 6.4f)
                quadTo(15.4f, 6.5f, 15.1f, 6.7f)
                quadTo(14.8f, 7f, 13.7f, 8f)
                quadTo(12.6f, 9.1f, 12.4f, 9.2f)
                lineTo(12f, 9.4f)
                lineTo(11.5f, 9.4f)
                quadTo(11.3f, 9.3f, 11f, 9.2f)
                lineTo(9.8f, 8f)
                quadTo(8.7f, 7f, 8.4f, 6.8f)
                quadTo(8.2f, 6.6f, 7.7f, 6.4f)
                quadTo(7.2f, 6.2f, 6.7f, 6.2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 9.13f)
                lineTo(11.75f, 14.17f)
                lineTo(16.79f, 9.13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 9.13f)
                lineTo(11.75f, 14.17f)
                lineTo(16.79f, 9.13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.42f, 8.75f)
                lineTo(14.8f, 10.36f)
                moveTo(13.94f, 11.21f)
                lineTo(13.95f, 11.21f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ChevronRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ChevronRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(10.2f, 4.6f)
                quadTo(9.5f, 4.5f, 9f, 4.6f)
                quadTo(8.5f, 4.8f, 8f, 5.1f)
                quadTo(7.5f, 5.5f, 7.2f, 6f)
                quadTo(7f, 6.5f, 6.9f, 7f)
                quadTo(6.8f, 7.6f, 6.9f, 8f)
                quadTo(7f, 8.4f, 7.2f, 8.8f)
                quadTo(7.4f, 9.2f, 8.6f, 10.4f)
                quadTo(9.8f, 11.7f, 9.9f, 12f)
                quadTo(10f, 12.2f, 10f, 12.5f)
                quadTo(10f, 12.7f, 9.9f, 13f)
                quadTo(9.7f, 13.4f, 8.5f, 14.6f)
                quadTo(7.3f, 15.9f, 7.1f, 16.3f)
                quadTo(6.9f, 16.7f, 6.9f, 17.2f)
                quadTo(6.8f, 17.6f, 7f, 18.2f)
                quadTo(7.1f, 18.7f, 7.5f, 19.2f)
                quadTo(7.8f, 19.7f, 8.3f, 20f)
                quadTo(8.8f, 20.3f, 9.4f, 20.4f)
                quadTo(9.9f, 20.4f, 10.4f, 20.3f)
                quadTo(10.9f, 20.2f, 11.3f, 20f)
                quadTo(11.7f, 19.8f, 14.3f, 17.1f)
                quadTo(17f, 14.5f, 17.3f, 14f)
                quadTo(17.6f, 13.5f, 17.7f, 12.9f)
                quadTo(17.8f, 12.3f, 17.7f, 11.9f)
                quadTo(17.6f, 11.4f, 17.3f, 11f)
                quadTo(17f, 10.5f, 14.4f, 7.9f)
                quadTo(11.8f, 5.3f, 11.3f, 5f)
                quadTo(10.8f, 4.6f, 10.2f, 4.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.6f, 3.8f)
                quadTo(9f, 3.7f, 8.4f, 3.8f)
                quadTo(7.9f, 4f, 7.4f, 4.3f)
                quadTo(7f, 4.7f, 6.7f, 5.2f)
                quadTo(6.4f, 5.7f, 6.4f, 6.2f)
                quadTo(6.3f, 6.8f, 6.4f, 7.2f)
                quadTo(6.5f, 7.6f, 6.7f, 8f)
                quadTo(6.9f, 8.4f, 8.1f, 9.6f)
                quadTo(9.3f, 10.9f, 9.4f, 11.2f)
                quadTo(9.5f, 11.4f, 9.5f, 11.7f)
                quadTo(9.5f, 11.9f, 9.3f, 12.2f)
                quadTo(9.2f, 12.6f, 8f, 13.8f)
                quadTo(6.7f, 15.1f, 6.6f, 15.5f)
                quadTo(6.4f, 15.9f, 6.3f, 16.4f)
                quadTo(6.3f, 16.8f, 6.4f, 17.4f)
                quadTo(6.6f, 17.9f, 6.9f, 18.4f)
                quadTo(7.3f, 18.9f, 7.7f, 19.2f)
                quadTo(8.2f, 19.5f, 8.8f, 19.6f)
                quadTo(9.4f, 19.6f, 9.8f, 19.5f)
                quadTo(10.3f, 19.4f, 10.7f, 19.2f)
                quadTo(11.1f, 19f, 13.8f, 16.3f)
                quadTo(16.4f, 13.7f, 16.7f, 13.2f)
                quadTo(17f, 12.7f, 17.1f, 12.1f)
                quadTo(17.2f, 11.5f, 17.1f, 11.1f)
                quadTo(17f, 10.6f, 16.8f, 10.2f)
                quadTo(16.5f, 9.7f, 13.9f, 7.1f)
                quadTo(11.3f, 4.5f, 10.8f, 4.2f)
                quadTo(10.2f, 3.8f, 9.6f, 3.8f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 6.61f)
                lineTo(14.27f, 11.65f)
                lineTo(9.23f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 6.61f)
                lineTo(14.27f, 11.65f)
                lineTo(9.23f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13f, 12.15f)
                lineTo(11.39f, 13.77f)
                moveTo(10.53f, 14.62f)
                lineTo(10.54f, 14.62f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.67f, 0.58f)
                quadTo(13.04f, 2.06f, 14.52f, 2.43f)
                quadTo(13.04f, 2.8f, 12.67f, 4.28f)
                quadTo(12.3f, 2.8f, 10.82f, 2.43f)
                quadTo(12.3f, 2.06f, 12.67f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ChevronUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ChevronUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.4f, 7.1f)
                quadTo(11.8f, 7f, 11.4f, 7.2f)
                quadTo(11f, 7.3f, 10.6f, 7.5f)
                lineTo(7.6f, 10.5f)
                quadTo(4.9f, 13.2f, 4.7f, 13.6f)
                quadTo(4.5f, 14f, 4.4f, 14.5f)
                quadTo(4.3f, 15f, 4.4f, 15.4f)
                quadTo(4.4f, 15.8f, 4.6f, 16.2f)
                quadTo(4.8f, 16.6f, 5.1f, 17f)
                quadTo(5.4f, 17.3f, 5.8f, 17.5f)
                quadTo(6.2f, 17.7f, 6.7f, 17.8f)
                quadTo(7.1f, 17.9f, 7.6f, 17.9f)
                quadTo(8f, 17.8f, 8.6f, 17.5f)
                quadTo(9.1f, 17.3f, 10.3f, 16.1f)
                quadTo(11.5f, 14.9f, 12f, 14.8f)
                quadTo(12.4f, 14.7f, 12.8f, 14.8f)
                quadTo(13.2f, 15f, 14.3f, 16.1f)
                quadTo(15.4f, 17.2f, 15.9f, 17.5f)
                quadTo(16.3f, 17.7f, 16.7f, 17.8f)
                quadTo(17f, 17.9f, 17.4f, 17.9f)
                quadTo(17.8f, 17.9f, 18.1f, 17.8f)
                quadTo(18.4f, 17.7f, 18.7f, 17.5f)
                quadTo(19.1f, 17.4f, 19.4f, 17f)
                quadTo(19.8f, 16.5f, 20f, 16f)
                quadTo(20.3f, 15.4f, 20.2f, 14.9f)
                quadTo(20.2f, 14.3f, 20f, 13.8f)
                quadTo(19.8f, 13.3f, 16.9f, 10.4f)
                quadTo(14.1f, 7.6f, 13.6f, 7.3f)
                quadTo(13f, 7.1f, 12.4f, 7.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 6.3f)
                quadTo(11.2f, 6.2f, 10.8f, 6.4f)
                quadTo(10.4f, 6.5f, 10.1f, 6.7f)
                quadTo(9.8f, 7f, 7f, 9.7f)
                quadTo(4.3f, 12.4f, 4.1f, 12.8f)
                quadTo(3.9f, 13.2f, 3.8f, 13.7f)
                lineTo(3.8f, 14.6f)
                quadTo(3.9f, 15f, 4.1f, 15.4f)
                quadTo(4.3f, 15.8f, 4.6f, 16.2f)
                quadTo(4.9f, 16.5f, 5.3f, 16.7f)
                quadTo(5.7f, 16.9f, 6.1f, 17f)
                quadTo(6.6f, 17.1f, 7f, 17.1f)
                quadTo(7.4f, 17f, 8f, 16.7f)
                quadTo(8.6f, 16.5f, 9.8f, 15.3f)
                quadTo(11f, 14.1f, 11.4f, 14f)
                quadTo(11.8f, 13.9f, 12.2f, 14f)
                quadTo(12.6f, 14.2f, 13.8f, 15.3f)
                quadTo(14.9f, 16.4f, 15.3f, 16.7f)
                quadTo(15.8f, 16.9f, 16.1f, 17f)
                quadTo(16.5f, 17.1f, 16.8f, 17.1f)
                quadTo(17.2f, 17.1f, 17.5f, 17f)
                quadTo(17.8f, 16.9f, 18.2f, 16.7f)
                quadTo(18.5f, 16.6f, 18.9f, 16.2f)
                quadTo(19.3f, 15.7f, 19.5f, 15.2f)
                quadTo(19.7f, 14.6f, 19.7f, 14.1f)
                quadTo(19.7f, 13.5f, 19.4f, 13f)
                quadTo(19.2f, 12.5f, 16.4f, 9.6f)
                quadTo(13.6f, 6.8f, 13f, 6.5f)
                quadTo(12.5f, 6.3f, 11.8f, 6.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 14.17f)
                lineTo(11.75f, 9.13f)
                lineTo(16.79f, 14.17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 14.17f)
                lineTo(11.75f, 9.13f)
                lineTo(16.79f, 14.17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.34f, 8.78f)
                lineTo(9.73f, 10.39f)
                moveTo(8.87f, 11.24f)
                lineTo(8.88f, 11.24f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val CircleCheck: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:CircleCheck", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.7f, 4f)
                quadTo(5.9f, 4.6f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.9f, 6.8f)
                quadTo(3.4f, 7.6f, 3f, 8.6f)
                quadTo(2.6f, 9.6f, 2.4f, 10.5f)
                quadTo(2.2f, 11.4f, 2.2f, 12.5f)
                quadTo(2.2f, 13.5f, 2.4f, 14.5f)
                quadTo(2.6f, 15.4f, 3f, 16.4f)
                quadTo(3.4f, 17.4f, 4f, 18.1f)
                quadTo(4.5f, 18.9f, 5.2f, 19.6f)
                quadTo(5.9f, 20.3f, 6.8f, 20.9f)
                quadTo(7.6f, 21.4f, 8.5f, 21.8f)
                quadTo(9.4f, 22.1f, 10.4f, 22.3f)
                quadTo(11.4f, 22.5f, 12.4f, 22.5f)
                quadTo(13.4f, 22.5f, 14.4f, 22.3f)
                quadTo(15.3f, 22.1f, 16.2f, 21.7f)
                quadTo(17.2f, 21.3f, 18f, 20.8f)
                quadTo(18.8f, 20.2f, 19.5f, 19.5f)
                quadTo(20.3f, 18.7f, 20.8f, 17.8f)
                quadTo(21.4f, 17f, 21.7f, 16.1f)
                quadTo(22f, 15.3f, 22.2f, 14.3f)
                quadTo(22.4f, 13.3f, 22.4f, 12.3f)
                quadTo(22.4f, 11.4f, 22.1f, 10.3f)
                quadTo(21.9f, 9.3f, 21.6f, 8.5f)
                quadTo(21.2f, 7.7f, 20.7f, 6.8f)
                quadTo(20.1f, 6f, 19.4f, 5.3f)
                quadTo(18.7f, 4.6f, 17.9f, 4.1f)
                quadTo(17.1f, 3.5f, 16.2f, 3.1f)
                quadTo(15.2f, 2.7f, 14.2f, 2.6f)
                quadTo(13.3f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.4f, 3.8f, 4.6f, 4.5f)
                quadTo(3.9f, 5.3f, 3.4f, 6f)
                quadTo(2.9f, 6.8f, 2.4f, 7.8f)
                quadTo(2f, 8.8f, 1.9f, 9.7f)
                quadTo(1.7f, 10.6f, 1.7f, 11.7f)
                quadTo(1.7f, 12.7f, 1.9f, 13.7f)
                quadTo(2.1f, 14.6f, 2.5f, 15.6f)
                quadTo(2.9f, 16.6f, 3.4f, 17.3f)
                quadTo(3.9f, 18.1f, 4.6f, 18.8f)
                quadTo(5.4f, 19.5f, 6.2f, 20.1f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.8f, 21.5f)
                quadTo(10.9f, 21.7f, 11.9f, 21.7f)
                quadTo(12.9f, 21.7f, 13.8f, 21.5f)
                quadTo(14.7f, 21.3f, 15.7f, 20.9f)
                quadTo(16.6f, 20.5f, 17.4f, 20f)
                quadTo(18.2f, 19.4f, 19f, 18.7f)
                quadTo(19.7f, 17.9f, 20.3f, 17f)
                quadTo(20.8f, 16.2f, 21.1f, 15.3f)
                quadTo(21.5f, 14.5f, 21.7f, 13.5f)
                quadTo(21.8f, 12.5f, 21.8f, 11.5f)
                quadTo(21.8f, 10.6f, 21.6f, 9.5f)
                quadTo(21.4f, 8.5f, 21f, 7.7f)
                quadTo(20.7f, 6.9f, 20.1f, 6f)
                quadTo(19.6f, 5.2f, 18.9f, 4.5f)
                quadTo(18.2f, 3.8f, 17.4f, 3.3f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.7f, 1.8f)
                quadTo(12.7f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
                moveTo(8.39f, 12.07f)
                lineTo(10.7f, 14.38f)
                lineTo(15.11f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.76f, 5.64f)
                lineTo(9.03f, 5.93f)
                lineTo(8.25f, 6.37f)
                lineTo(7.61f, 6.86f)
                lineTo(7.05f, 7.4f)
                moveTo(6.18f, 8.63f)
                lineTo(6.19f, 8.63f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val CircleMinus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:CircleMinus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.7f, 4f)
                quadTo(5.9f, 4.6f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.9f, 6.8f)
                quadTo(3.4f, 7.6f, 3f, 8.6f)
                quadTo(2.6f, 9.6f, 2.4f, 10.5f)
                quadTo(2.2f, 11.4f, 2.2f, 12.5f)
                quadTo(2.2f, 13.5f, 2.4f, 14.5f)
                quadTo(2.6f, 15.4f, 3f, 16.4f)
                quadTo(3.4f, 17.4f, 4f, 18.1f)
                quadTo(4.5f, 18.9f, 5.2f, 19.6f)
                quadTo(5.9f, 20.3f, 6.8f, 20.9f)
                quadTo(7.6f, 21.4f, 8.5f, 21.8f)
                quadTo(9.4f, 22.1f, 10.4f, 22.3f)
                quadTo(11.4f, 22.5f, 12.4f, 22.5f)
                quadTo(13.4f, 22.5f, 14.4f, 22.3f)
                quadTo(15.3f, 22.1f, 16.2f, 21.7f)
                quadTo(17.2f, 21.3f, 18f, 20.8f)
                quadTo(18.8f, 20.2f, 19.5f, 19.5f)
                quadTo(20.3f, 18.7f, 20.8f, 17.8f)
                quadTo(21.4f, 17f, 21.7f, 16.1f)
                quadTo(22f, 15.3f, 22.2f, 14.3f)
                quadTo(22.4f, 13.3f, 22.4f, 12.3f)
                quadTo(22.4f, 11.4f, 22.1f, 10.3f)
                quadTo(21.9f, 9.3f, 21.6f, 8.5f)
                quadTo(21.2f, 7.7f, 20.7f, 6.8f)
                quadTo(20.1f, 6f, 19.4f, 5.3f)
                quadTo(18.7f, 4.6f, 17.9f, 4.1f)
                quadTo(17.1f, 3.5f, 16.2f, 3.1f)
                quadTo(15.2f, 2.7f, 14.2f, 2.6f)
                quadTo(13.3f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.4f, 3.8f, 4.6f, 4.5f)
                quadTo(3.9f, 5.3f, 3.4f, 6f)
                quadTo(2.9f, 6.8f, 2.4f, 7.8f)
                quadTo(2f, 8.8f, 1.9f, 9.7f)
                quadTo(1.7f, 10.6f, 1.7f, 11.7f)
                quadTo(1.7f, 12.7f, 1.9f, 13.7f)
                quadTo(2.1f, 14.6f, 2.5f, 15.6f)
                quadTo(2.9f, 16.6f, 3.4f, 17.3f)
                quadTo(3.9f, 18.1f, 4.6f, 18.8f)
                quadTo(5.4f, 19.5f, 6.2f, 20.1f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.8f, 21.5f)
                quadTo(10.9f, 21.7f, 11.9f, 21.7f)
                quadTo(12.9f, 21.7f, 13.8f, 21.5f)
                quadTo(14.7f, 21.3f, 15.7f, 20.9f)
                quadTo(16.6f, 20.5f, 17.4f, 20f)
                quadTo(18.2f, 19.4f, 19f, 18.7f)
                quadTo(19.7f, 17.9f, 20.3f, 17f)
                quadTo(20.8f, 16.2f, 21.1f, 15.3f)
                quadTo(21.5f, 14.5f, 21.7f, 13.5f)
                quadTo(21.8f, 12.5f, 21.8f, 11.5f)
                quadTo(21.8f, 10.6f, 21.6f, 9.5f)
                quadTo(21.4f, 8.5f, 21f, 7.7f)
                quadTo(20.7f, 6.9f, 20.1f, 6f)
                quadTo(19.6f, 5.2f, 18.9f, 4.5f)
                quadTo(18.2f, 3.8f, 17.4f, 3.3f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.7f, 1.8f)
                quadTo(12.7f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
                moveTo(8.39f, 11.65f)
                lineTo(15.11f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.76f, 5.64f)
                lineTo(9.03f, 5.93f)
                lineTo(8.25f, 6.37f)
                lineTo(7.61f, 6.86f)
                lineTo(7.05f, 7.4f)
                moveTo(6.18f, 8.63f)
                lineTo(6.19f, 8.63f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Clapperboard: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Clapperboard", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(18.8f, 3.2f)
                quadTo(18.5f, 3.2f, 11.1f, 4.9f)
                quadTo(3.7f, 6.6f, 3.4f, 6.7f)
                quadTo(3f, 6.8f, 2.8f, 7f)
                quadTo(2.5f, 7.3f, 2.3f, 7.6f)
                quadTo(2.1f, 8f, 2f, 8.4f)
                quadTo(2f, 8.7f, 2.3f, 10.3f)
                quadTo(2.6f, 11.9f, 2.6f, 15.4f)
                quadTo(2.6f, 18.8f, 2.7f, 19.2f)
                quadTo(2.8f, 19.7f, 3f, 20f)
                quadTo(3.2f, 20.3f, 3.6f, 20.8f)
                quadTo(4f, 21.3f, 4.6f, 21.6f)
                quadTo(5.1f, 21.9f, 5.6f, 22f)
                quadTo(6.2f, 22.1f, 12.3f, 22.1f)
                lineTo(18.9f, 22.1f)
                quadTo(19.3f, 22f, 19.6f, 21.9f)
                quadTo(20f, 21.7f, 20.6f, 21.2f)
                quadTo(21.2f, 20.7f, 21.5f, 20.1f)
                quadTo(21.8f, 19.5f, 21.9f, 18.9f)
                quadTo(22f, 18.3f, 22f, 15f)
                lineTo(22f, 11.3f)
                quadTo(21.9f, 11f, 21.6f, 10.3f)
                quadTo(21.4f, 9.7f, 21.5f, 8.8f)
                quadTo(21.6f, 7.9f, 21.2f, 6.4f)
                quadTo(20.9f, 4.9f, 20.8f, 4.5f)
                quadTo(20.6f, 4.2f, 20.5f, 4f)
                quadTo(20.3f, 3.8f, 20f, 3.6f)
                quadTo(19.8f, 3.4f, 19.5f, 3.3f)
                quadTo(19.2f, 3.2f, 18.8f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.3f, 2.4f)
                quadTo(17.9f, 2.4f, 10.5f, 4.1f)
                quadTo(3.1f, 5.8f, 2.8f, 5.9f)
                quadTo(2.5f, 6f, 2.2f, 6.2f)
                quadTo(1.9f, 6.5f, 1.7f, 6.8f)
                quadTo(1.5f, 7.2f, 1.5f, 7.6f)
                quadTo(1.4f, 7.9f, 1.7f, 9.5f)
                quadTo(2f, 11.1f, 2.1f, 14.6f)
                quadTo(2.1f, 18f, 2.2f, 18.4f)
                quadTo(2.3f, 18.9f, 2.4f, 19.2f)
                quadTo(2.6f, 19.5f, 3f, 20f)
                quadTo(3.4f, 20.5f, 4f, 20.8f)
                quadTo(4.6f, 21.1f, 5.1f, 21.2f)
                quadTo(5.6f, 21.3f, 11.8f, 21.3f)
                lineTo(18.3f, 21.3f)
                lineTo(19.1f, 21.1f)
                quadTo(19.4f, 20.9f, 20f, 20.4f)
                quadTo(20.6f, 19.9f, 20.9f, 19.3f)
                quadTo(21.3f, 18.7f, 21.4f, 18.1f)
                quadTo(21.5f, 17.5f, 21.5f, 14.2f)
                quadTo(21.5f, 10.8f, 21.4f, 10.5f)
                quadTo(21.4f, 10.2f, 21.1f, 9.5f)
                quadTo(20.8f, 8.9f, 20.9f, 8f)
                quadTo(21f, 7.1f, 20.7f, 5.6f)
                quadTo(20.4f, 4.1f, 20.2f, 3.7f)
                quadTo(20.1f, 3.4f, 19.9f, 3.2f)
                lineTo(19.5f, 2.8f)
                quadTo(19.2f, 2.6f, 18.9f, 2.5f)
                quadTo(18.6f, 2.4f, 18.3f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.19f, 10.81f)
                lineTo(19.31f, 10.81f)
                lineTo(19.31f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 19.21f)
                lineTo(5.87f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.19f, 17.53f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.19f, 10.81f)
                lineTo(18.89f, 7.45f)
                lineTo(18.26f, 4.51f)
                lineTo(3.56f, 7.87f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 10.81f)
                lineTo(19.31f, 10.81f)
                lineTo(19.31f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 19.21f)
                lineTo(5.87f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.19f, 17.53f)
                close()
                moveTo(4.19f, 10.81f)
                lineTo(18.89f, 7.45f)
                lineTo(18.26f, 4.51f)
                lineTo(3.56f, 7.87f)
                close()
                moveTo(7.55f, 9.97f)
                lineTo(9.23f, 6.61f)
                moveTo(11.54f, 9.13f)
                lineTo(13.43f, 5.77f)
                moveTo(15.74f, 8.08f)
                lineTo(17.42f, 4.72f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.9f, 12.45f)
                lineTo(6.21f, 12.45f)
                lineTo(5.99f, 12.52f)
                lineTo(5.84f, 12.67f)
                moveTo(5.83f, 14.17f)
                lineTo(5.84f, 14.17f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(21.95f, 0.51f)
                quadTo(22.27f, 1.79f, 23.55f, 2.11f)
                quadTo(22.27f, 2.43f, 21.95f, 3.71f)
                quadTo(21.63f, 2.43f, 20.35f, 2.11f)
                quadTo(21.63f, 1.79f, 21.95f, 0.51f)
                moveTo(1.79f, 21.21f)
                quadTo(2.02f, 22.04f, 2.85f, 22.27f)
                quadTo(2.02f, 22.5f, 1.79f, 23.33f)
                quadTo(1.56f, 22.5f, 0.73f, 22.27f)
                quadTo(1.56f, 22.04f, 1.79f, 21.21f)
            }
        }.build()
    }

    val Clock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Clock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.7f, 4f)
                quadTo(5.9f, 4.6f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.9f, 6.8f)
                quadTo(3.4f, 7.6f, 3f, 8.6f)
                quadTo(2.6f, 9.6f, 2.4f, 10.5f)
                quadTo(2.2f, 11.4f, 2.2f, 12.5f)
                quadTo(2.2f, 13.5f, 2.4f, 14.5f)
                quadTo(2.6f, 15.4f, 3f, 16.4f)
                quadTo(3.4f, 17.4f, 4f, 18.1f)
                quadTo(4.5f, 18.9f, 5.2f, 19.6f)
                quadTo(5.9f, 20.3f, 6.8f, 20.9f)
                quadTo(7.6f, 21.4f, 8.5f, 21.8f)
                quadTo(9.4f, 22.1f, 10.4f, 22.3f)
                quadTo(11.4f, 22.5f, 12.4f, 22.5f)
                quadTo(13.4f, 22.5f, 14.4f, 22.3f)
                quadTo(15.3f, 22.1f, 16.2f, 21.7f)
                quadTo(17.2f, 21.3f, 18f, 20.8f)
                quadTo(18.8f, 20.2f, 19.5f, 19.5f)
                quadTo(20.3f, 18.7f, 20.8f, 17.8f)
                quadTo(21.4f, 17f, 21.7f, 16.1f)
                quadTo(22f, 15.3f, 22.2f, 14.3f)
                quadTo(22.4f, 13.3f, 22.4f, 12.3f)
                quadTo(22.4f, 11.4f, 22.1f, 10.3f)
                quadTo(21.9f, 9.3f, 21.6f, 8.5f)
                quadTo(21.2f, 7.7f, 20.7f, 6.8f)
                quadTo(20.1f, 6f, 19.4f, 5.3f)
                quadTo(18.7f, 4.6f, 17.9f, 4.1f)
                quadTo(17.1f, 3.5f, 16.2f, 3.1f)
                quadTo(15.2f, 2.7f, 14.2f, 2.6f)
                quadTo(13.3f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.4f, 3.8f, 4.6f, 4.5f)
                quadTo(3.9f, 5.3f, 3.4f, 6f)
                quadTo(2.9f, 6.8f, 2.4f, 7.8f)
                quadTo(2f, 8.8f, 1.9f, 9.7f)
                quadTo(1.7f, 10.6f, 1.7f, 11.7f)
                quadTo(1.7f, 12.7f, 1.9f, 13.7f)
                quadTo(2.1f, 14.6f, 2.5f, 15.6f)
                quadTo(2.9f, 16.6f, 3.4f, 17.3f)
                quadTo(3.9f, 18.1f, 4.6f, 18.8f)
                quadTo(5.4f, 19.5f, 6.2f, 20.1f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.8f, 21.5f)
                quadTo(10.9f, 21.7f, 11.9f, 21.7f)
                quadTo(12.9f, 21.7f, 13.8f, 21.5f)
                quadTo(14.7f, 21.3f, 15.7f, 20.9f)
                quadTo(16.6f, 20.5f, 17.4f, 20f)
                quadTo(18.2f, 19.4f, 19f, 18.7f)
                quadTo(19.7f, 17.9f, 20.3f, 17f)
                quadTo(20.8f, 16.2f, 21.1f, 15.3f)
                quadTo(21.5f, 14.5f, 21.7f, 13.5f)
                quadTo(21.8f, 12.5f, 21.8f, 11.5f)
                quadTo(21.8f, 10.6f, 21.6f, 9.5f)
                quadTo(21.4f, 8.5f, 21f, 7.7f)
                quadTo(20.7f, 6.9f, 20.1f, 6f)
                quadTo(19.6f, 5.2f, 18.9f, 4.5f)
                quadTo(18.2f, 3.8f, 17.4f, 3.3f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.7f, 1.8f)
                quadTo(12.7f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
                moveTo(11.75f, 7.03f)
                lineTo(11.75f, 11.65f)
                lineTo(15.11f, 13.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.76f, 5.64f)
                lineTo(9.03f, 5.93f)
                lineTo(8.25f, 6.37f)
                lineTo(7.61f, 6.86f)
                lineTo(7.05f, 7.4f)
                moveTo(6.18f, 8.63f)
                lineTo(6.19f, 8.63f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val CloudDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:CloudDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.6f, 2.7f)
                quadTo(11.9f, 2.7f, 11f, 2.9f)
                quadTo(10.2f, 3.1f, 9.3f, 3.4f)
                quadTo(8.5f, 3.8f, 7.9f, 4.4f)
                quadTo(7.3f, 4.9f, 6.7f, 5.6f)
                quadTo(6.1f, 6.4f, 5.6f, 6.7f)
                quadTo(5f, 7.1f, 4.6f, 7.4f)
                quadTo(4.2f, 7.8f, 3.9f, 8.2f)
                quadTo(3.6f, 8.6f, 3.3f, 9.1f)
                quadTo(3f, 9.7f, 2.9f, 10.4f)
                quadTo(2.7f, 11f, 2.7f, 11.6f)
                quadTo(2.7f, 12.2f, 2.8f, 12.7f)
                quadTo(2.9f, 13.3f, 3.1f, 13.8f)
                quadTo(3.3f, 14.2f, 3.7f, 14.9f)
                quadTo(4.2f, 15.5f, 4.9f, 16.2f)
                quadTo(5.6f, 16.8f, 5.9f, 17.7f)
                quadTo(6.1f, 18.6f, 6.5f, 19.2f)
                quadTo(6.9f, 19.8f, 8.3f, 21.2f)
                quadTo(9.7f, 22.6f, 10.1f, 22.9f)
                quadTo(10.6f, 23.2f, 10.8f, 23.3f)
                quadTo(11f, 23.4f, 12.3f, 23.4f)
                quadTo(13.7f, 23.4f, 14.2f, 23f)
                quadTo(14.8f, 22.7f, 16.4f, 21f)
                quadTo(18.1f, 19.3f, 18.3f, 18.9f)
                quadTo(18.5f, 18.5f, 18.8f, 17.7f)
                quadTo(19f, 16.9f, 19.7f, 16.2f)
                quadTo(20.5f, 15.6f, 20.9f, 15f)
                quadTo(21.4f, 14.3f, 21.6f, 13.6f)
                quadTo(21.8f, 12.9f, 21.9f, 12.1f)
                quadTo(21.9f, 11.4f, 21.8f, 10.7f)
                quadTo(21.6f, 10f, 21.3f, 9.4f)
                quadTo(20.9f, 8.7f, 20.5f, 8.2f)
                quadTo(20.1f, 7.8f, 19.5f, 7.3f)
                quadTo(18.8f, 6.8f, 18.3f, 6.1f)
                quadTo(17.8f, 5.3f, 17.4f, 4.9f)
                quadTo(17f, 4.4f, 16.4f, 4f)
                quadTo(15.8f, 3.6f, 15.2f, 3.3f)
                quadTo(14.6f, 3.1f, 13.9f, 2.9f)
                quadTo(13.2f, 2.8f, 12.6f, 2.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 1.9f)
                quadTo(11.4f, 1.9f, 10.5f, 2.1f)
                quadTo(9.6f, 2.3f, 8.8f, 2.6f)
                quadTo(8f, 3f, 7.3f, 3.6f)
                quadTo(6.7f, 4.1f, 6.1f, 4.8f)
                quadTo(5.5f, 5.6f, 5f, 5.9f)
                quadTo(4.5f, 6.3f, 4.1f, 6.6f)
                quadTo(3.7f, 7f, 3.4f, 7.4f)
                quadTo(3.1f, 7.8f, 2.8f, 8.3f)
                quadTo(2.5f, 8.9f, 2.3f, 9.6f)
                quadTo(2.2f, 10.2f, 2.2f, 10.8f)
                quadTo(2.2f, 11.4f, 2.3f, 11.9f)
                quadTo(2.4f, 12.5f, 2.6f, 13f)
                quadTo(2.7f, 13.4f, 3.2f, 14.1f)
                quadTo(3.6f, 14.7f, 4.3f, 15.4f)
                quadTo(5f, 16f, 5.3f, 16.9f)
                quadTo(5.6f, 17.8f, 6f, 18.4f)
                quadTo(6.3f, 19f, 7.7f, 20.4f)
                quadTo(9.1f, 21.8f, 9.6f, 22.1f)
                quadTo(10f, 22.4f, 10.2f, 22.5f)
                quadTo(10.4f, 22.6f, 11.8f, 22.6f)
                quadTo(13.1f, 22.6f, 13.7f, 22.2f)
                quadTo(14.2f, 21.9f, 15.9f, 20.2f)
                quadTo(17.6f, 18.5f, 17.8f, 18.1f)
                quadTo(18f, 17.7f, 18.2f, 16.9f)
                quadTo(18.4f, 16.1f, 19.2f, 15.4f)
                quadTo(19.9f, 14.8f, 20.4f, 14.2f)
                quadTo(20.8f, 13.5f, 21f, 12.8f)
                quadTo(21.3f, 12.1f, 21.3f, 11.3f)
                quadTo(21.4f, 10.6f, 21.2f, 9.9f)
                quadTo(21.1f, 9.2f, 20.7f, 8.6f)
                quadTo(20.4f, 7.9f, 20f, 7.4f)
                quadTo(19.5f, 7f, 18.9f, 6.5f)
                quadTo(18.3f, 6f, 17.8f, 5.3f)
                quadTo(17.3f, 4.5f, 16.8f, 4.1f)
                quadTo(16.4f, 3.6f, 15.8f, 3.2f)
                quadTo(15.2f, 2.8f, 14.6f, 2.5f)
                quadTo(14.1f, 2.3f, 13.4f, 2.1f)
                quadTo(12.6f, 2f, 12f, 1.9f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(6.14f, 13.99f)
                arcTo(3.55f, 3.55f, 0f, false, true, 7.17f, 7.39f)
                arcTo(4.89f, 4.89f, 0f, false, true, 16.57f, 7.78f)
                arcTo(3.36f, 3.36f, 0f, false, true, 17.47f, 14.02f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.14f, 13.99f)
                arcTo(3.55f, 3.55f, 0f, false, true, 7.17f, 7.39f)
                arcTo(4.89f, 4.89f, 0f, false, true, 16.57f, 7.78f)
                arcTo(3.36f, 3.36f, 0f, false, true, 17.47f, 14.02f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.38f, 5.73f)
                lineTo(10.63f, 5.93f)
                lineTo(9.93f, 6.31f)
                lineTo(9.41f, 6.77f)
                lineTo(8.95f, 7.41f)
                moveTo(8.18f, 8.68f)
                lineTo(8.19f, 8.68f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 11.65f)
                lineTo(11.75f, 19.15f)
                lineTo(8.99f, 16.39f)
                moveTo(11.75f, 19.15f)
                lineTo(14.51f, 16.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 11.65f)
                lineTo(11.75f, 19.15f)
                lineTo(8.99f, 16.39f)
                moveTo(11.75f, 19.15f)
                lineTo(14.51f, 16.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 11.65f)
                lineTo(11.75f, 19.15f)
                lineTo(8.99f, 16.39f)
                moveTo(11.75f, 19.15f)
                lineTo(14.51f, 16.39f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(18.75f, 0.58f)
                quadTo(19.12f, 2.06f, 20.6f, 2.43f)
                quadTo(19.12f, 2.8f, 18.75f, 4.28f)
                quadTo(18.38f, 2.8f, 16.9f, 2.43f)
                quadTo(18.38f, 2.06f, 18.75f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Code: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Code", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(13f, 3.2f)
                quadTo(12.5f, 3.3f, 11.9f, 3.6f)
                quadTo(11.3f, 3.8f, 10.8f, 4.4f)
                quadTo(10.3f, 5f, 10.1f, 5.1f)
                quadTo(9.9f, 5.3f, 9.7f, 5.3f)
                quadTo(9.4f, 5.4f, 8.7f, 5.4f)
                quadTo(8f, 5.3f, 7.4f, 5.6f)
                quadTo(6.8f, 5.8f, 4.4f, 8.3f)
                quadTo(2f, 10.7f, 2f, 12.4f)
                lineTo(2f, 14.3f)
                lineTo(4.4f, 16.7f)
                quadTo(6.7f, 19f, 7f, 19.1f)
                quadTo(7.3f, 19.3f, 7.9f, 19.5f)
                quadTo(8.5f, 19.8f, 8.9f, 20.3f)
                lineTo(9.7f, 21.1f)
                quadTo(10f, 21.3f, 10.6f, 21.5f)
                quadTo(11.3f, 21.7f, 11.7f, 21.7f)
                lineTo(12.5f, 21.5f)
                quadTo(13f, 21.3f, 13.3f, 21f)
                quadTo(13.6f, 20.8f, 13.9f, 20.4f)
                quadTo(14.2f, 20f, 14.5f, 19.8f)
                quadTo(14.7f, 19.6f, 15f, 19.6f)
                quadTo(15.2f, 19.5f, 15.9f, 19.5f)
                quadTo(16.6f, 19.5f, 17.2f, 19.3f)
                quadTo(17.8f, 19f, 20.1f, 16.7f)
                quadTo(22.5f, 14.4f, 22.8f, 13.8f)
                quadTo(23.1f, 13.3f, 23.1f, 12.4f)
                quadTo(23.1f, 11.6f, 22.9f, 11.2f)
                quadTo(22.7f, 10.8f, 20.4f, 8.5f)
                quadTo(18.2f, 6.1f, 17.8f, 5.9f)
                quadTo(17.4f, 5.6f, 16.8f, 5.4f)
                quadTo(16.2f, 5.1f, 15.7f, 4.6f)
                quadTo(15.2f, 4f, 14.8f, 3.8f)
                quadTo(14.5f, 3.5f, 14f, 3.4f)
                quadTo(13.4f, 3.2f, 13f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.4f, 2.4f)
                quadTo(11.9f, 2.5f, 11.3f, 2.8f)
                quadTo(10.8f, 3f, 10.3f, 3.6f)
                quadTo(9.8f, 4.2f, 9.6f, 4.3f)
                quadTo(9.4f, 4.5f, 9.1f, 4.5f)
                quadTo(8.9f, 4.6f, 8.2f, 4.6f)
                quadTo(7.4f, 4.5f, 6.9f, 4.8f)
                quadTo(6.3f, 5f, 3.8f, 7.5f)
                quadTo(1.4f, 9.9f, 1.4f, 11.6f)
                quadTo(1.4f, 13.4f, 1.5f, 13.5f)
                quadTo(1.5f, 13.6f, 3.8f, 15.9f)
                quadTo(6.1f, 18.2f, 6.4f, 18.3f)
                quadTo(6.7f, 18.5f, 7.3f, 18.7f)
                quadTo(7.9f, 19f, 8.4f, 19.5f)
                quadTo(8.8f, 20f, 9.1f, 20.3f)
                quadTo(9.4f, 20.5f, 10.1f, 20.7f)
                quadTo(10.7f, 20.9f, 11.1f, 20.9f)
                quadTo(11.5f, 20.8f, 12f, 20.7f)
                quadTo(12.4f, 20.5f, 12.7f, 20.2f)
                quadTo(13f, 20f, 13.4f, 19.6f)
                quadTo(13.7f, 19.2f, 13.9f, 19f)
                quadTo(14.2f, 18.8f, 14.4f, 18.8f)
                quadTo(14.6f, 18.7f, 15.4f, 18.7f)
                quadTo(16.1f, 18.7f, 16.7f, 18.5f)
                quadTo(17.3f, 18.2f, 19.6f, 15.9f)
                quadTo(21.9f, 13.6f, 22.2f, 13f)
                quadTo(22.6f, 12.5f, 22.6f, 11.6f)
                quadTo(22.6f, 10.8f, 22.4f, 10.4f)
                quadTo(22.2f, 10f, 19.9f, 7.7f)
                quadTo(17.6f, 5.3f, 17.2f, 5.1f)
                quadTo(16.9f, 4.8f, 16.2f, 4.6f)
                quadTo(15.6f, 4.3f, 15.1f, 3.8f)
                quadTo(14.6f, 3.2f, 14.3f, 3f)
                quadTo(13.9f, 2.7f, 13.4f, 2.6f)
                quadTo(12.9f, 2.4f, 12.4f, 2.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 7.45f)
                lineTo(3.77f, 11.65f)
                lineTo(7.97f, 15.85f)
                moveTo(12.59f, 5.35f)
                lineTo(10.91f, 17.95f)
                moveTo(15.53f, 7.45f)
                lineTo(19.73f, 11.65f)
                lineTo(15.53f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 7.45f)
                lineTo(3.77f, 11.65f)
                lineTo(7.97f, 15.85f)
                moveTo(12.59f, 5.35f)
                lineTo(10.91f, 17.95f)
                moveTo(15.53f, 7.45f)
                lineTo(19.73f, 11.65f)
                lineTo(15.53f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.67f, 7.02f)
                lineTo(6.05f, 8.61f)
                moveTo(5.19f, 9.47f)
                lineTo(5.2f, 9.47f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.47f, 4.14f)
                curveTo(16.87f, 3.63f, 15.77f, 2.95f, 15.77f, 2.1f)
                curveTo(15.77f, 0.91f, 17.13f, 0.74f, 17.47f, 1.67f)
                curveTo(17.81f, 0.74f, 19.17f, 0.91f, 19.17f, 2.1f)
                curveTo(19.17f, 2.95f, 18.07f, 3.63f, 17.47f, 4.14f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Copy: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Copy", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(9.6f, 2.8f)
                quadTo(5.8f, 2.8f, 5.3f, 3f)
                quadTo(4.8f, 3.1f, 4.3f, 3.5f)
                quadTo(3.7f, 3.8f, 3.4f, 4.4f)
                quadTo(3f, 4.9f, 2.8f, 5.4f)
                quadTo(2.7f, 5.8f, 2.6f, 9.7f)
                quadTo(2.6f, 13.6f, 2.7f, 14.2f)
                lineTo(3.1f, 15.2f)
                quadTo(3.4f, 15.6f, 3.8f, 16f)
                quadTo(4.2f, 16.4f, 4.5f, 16.6f)
                quadTo(4.8f, 16.8f, 5.2f, 16.9f)
                quadTo(5.6f, 17f, 6.1f, 17.1f)
                quadTo(6.6f, 17.2f, 6.9f, 17.3f)
                quadTo(7.2f, 17.5f, 7.4f, 17.8f)
                quadTo(7.6f, 18.1f, 7.7f, 18.8f)
                quadTo(7.9f, 19.6f, 8.1f, 20.1f)
                quadTo(8.3f, 20.5f, 8.8f, 21f)
                quadTo(9.2f, 21.4f, 9.8f, 21.7f)
                quadTo(10.3f, 22f, 10.9f, 22.1f)
                quadTo(11.4f, 22.2f, 15f, 22.2f)
                quadTo(18.5f, 22.1f, 19f, 22f)
                quadTo(19.4f, 21.9f, 20f, 21.6f)
                quadTo(20.6f, 21.3f, 21.1f, 20.7f)
                quadTo(21.6f, 20.1f, 21.7f, 19.8f)
                lineTo(21.9f, 19f)
                quadTo(22f, 18.6f, 22f, 14.9f)
                quadTo(22f, 11.3f, 21.9f, 10.8f)
                quadTo(21.8f, 10.3f, 21.5f, 9.8f)
                quadTo(21.2f, 9.2f, 20.9f, 8.9f)
                quadTo(20.6f, 8.6f, 20.3f, 8.4f)
                quadTo(19.9f, 8.2f, 19.6f, 8.1f)
                quadTo(19.2f, 7.9f, 18.6f, 7.8f)
                quadTo(18f, 7.7f, 17.7f, 7.6f)
                quadTo(17.4f, 7.4f, 17.2f, 7.1f)
                quadTo(17f, 6.8f, 16.9f, 6f)
                quadTo(16.7f, 5.3f, 16.5f, 4.9f)
                quadTo(16.3f, 4.4f, 15.9f, 4f)
                quadTo(15.5f, 3.6f, 15.1f, 3.3f)
                quadTo(14.6f, 3f, 14f, 2.9f)
                quadTo(13.4f, 2.8f, 9.6f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9f, 2f)
                quadTo(5.3f, 2f, 4.8f, 2.2f)
                quadTo(4.2f, 2.3f, 3.7f, 2.7f)
                quadTo(3.2f, 3f, 2.8f, 3.6f)
                quadTo(2.4f, 4.1f, 2.3f, 4.6f)
                quadTo(2.1f, 5f, 2.1f, 8.9f)
                quadTo(2.1f, 12.8f, 2.2f, 13.4f)
                quadTo(2.3f, 13.9f, 2.6f, 14.4f)
                quadTo(2.8f, 14.8f, 3.2f, 15.2f)
                quadTo(3.6f, 15.6f, 3.9f, 15.8f)
                quadTo(4.2f, 16f, 4.6f, 16.1f)
                quadTo(5f, 16.2f, 5.5f, 16.3f)
                quadTo(6f, 16.4f, 6.3f, 16.5f)
                quadTo(6.6f, 16.7f, 6.8f, 17f)
                quadTo(7f, 17.3f, 7.2f, 18f)
                quadTo(7.3f, 18.8f, 7.5f, 19.3f)
                quadTo(7.8f, 19.7f, 8.2f, 20.2f)
                quadTo(8.6f, 20.6f, 9.2f, 20.9f)
                quadTo(9.8f, 21.2f, 10.3f, 21.3f)
                quadTo(10.9f, 21.4f, 14.4f, 21.4f)
                quadTo(17.9f, 21.3f, 18.4f, 21.2f)
                quadTo(18.9f, 21.1f, 19.5f, 20.8f)
                quadTo(20.1f, 20.5f, 20.6f, 19.9f)
                lineTo(21.2f, 19f)
                lineTo(21.4f, 18.2f)
                lineTo(21.4f, 14.1f)
                quadTo(21.4f, 10.5f, 21.3f, 10f)
                quadTo(21.2f, 9.5f, 20.9f, 9f)
                quadTo(20.6f, 8.4f, 20.3f, 8.1f)
                quadTo(20f, 7.8f, 19.7f, 7.6f)
                quadTo(19.4f, 7.4f, 19f, 7.3f)
                quadTo(18.6f, 7.1f, 18f, 7f)
                quadTo(17.4f, 6.9f, 17.2f, 6.8f)
                quadTo(16.9f, 6.6f, 16.7f, 6.3f)
                quadTo(16.5f, 6f, 16.3f, 5.2f)
                quadTo(16.2f, 4.5f, 16f, 4.1f)
                quadTo(15.8f, 3.6f, 15.4f, 3.2f)
                quadTo(15f, 2.8f, 14.5f, 2.5f)
                quadTo(14.1f, 2.2f, 13.4f, 2.1f)
                quadTo(12.8f, 2f, 9f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(10.91f, 9.13f)
                lineTo(17.63f, 9.13f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.31f, 10.81f)
                lineTo(19.31f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 19.21f)
                lineTo(10.91f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 9.23f, 17.53f)
                lineTo(9.23f, 10.81f)
                arcTo(1.68f, 1.68f, 0f, false, true, 10.91f, 9.13f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.87f, 4.09f)
                lineTo(12.59f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, true, 14.27f, 5.77f)
                lineTo(14.27f, 7.45f)
                lineTo(10.91f, 7.45f)
                lineTo(9.62f, 7.7f)
                lineTo(8.53f, 8.43f)
                lineTo(7.8f, 9.52f)
                lineTo(7.55f, 10.81f)
                lineTo(7.55f, 14.17f)
                lineTo(5.87f, 14.17f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.19f, 12.49f)
                lineTo(4.19f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.87f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.91f, 9.13f)
                lineTo(17.63f, 9.13f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.31f, 10.81f)
                lineTo(19.31f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 19.21f)
                lineTo(10.91f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 9.23f, 17.53f)
                lineTo(9.23f, 10.81f)
                arcTo(1.68f, 1.68f, 0f, false, true, 10.91f, 9.13f)
                moveTo(14.27f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, false, 12.59f, 4.09f)
                lineTo(5.87f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, false, 4.19f, 5.77f)
                lineTo(4.19f, 12.49f)
                arcTo(1.68f, 1.68f, 0f, false, false, 5.87f, 14.17f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14f, 10.77f)
                lineTo(11.31f, 10.77f)
                lineTo(11.06f, 10.85f)
                lineTo(10.89f, 11f)
                moveTo(10.88f, 12.5f)
                lineTo(10.89f, 12.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(18.11f, 0.58f)
                quadTo(18.48f, 2.06f, 19.96f, 2.43f)
                quadTo(18.48f, 2.8f, 18.11f, 4.28f)
                quadTo(17.74f, 2.8f, 16.26f, 2.43f)
                quadTo(17.74f, 2.06f, 18.11f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Download: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Download", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(18.89f, 13.75f)
                lineTo(18.89f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 18.79f)
                lineTo(6.29f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.61f, 17.11f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.8f, 2.4f, 11.2f, 2.6f)
                quadTo(10.6f, 2.9f, 10.2f, 3.3f)
                quadTo(9.8f, 3.8f, 9.6f, 4.3f)
                quadTo(9.4f, 4.8f, 9.3f, 5.6f)
                quadTo(9.3f, 6.3f, 9.1f, 6.6f)
                quadTo(8.9f, 7f, 8.7f, 7.1f)
                quadTo(8.4f, 7.3f, 7.8f, 7.4f)
                quadTo(7.3f, 7.5f, 6.9f, 7.7f)
                quadTo(6.6f, 7.8f, 6.2f, 8.1f)
                quadTo(5.9f, 8.4f, 5.7f, 8.7f)
                quadTo(5.5f, 9f, 5.3f, 9.5f)
                quadTo(5.2f, 9.9f, 5.2f, 10.6f)
                lineTo(5.2f, 11.6f)
                quadTo(5.1f, 11.8f, 4.9f, 12.1f)
                quadTo(4.7f, 12.3f, 4.1f, 12.7f)
                quadTo(3.6f, 13.1f, 3.3f, 13.6f)
                quadTo(3.1f, 14.1f, 3f, 16f)
                quadTo(3f, 18f, 3.1f, 18.6f)
                quadTo(3.2f, 19.2f, 3.5f, 19.6f)
                quadTo(3.7f, 20.1f, 4f, 20.4f)
                quadTo(4.3f, 20.8f, 4.7f, 21.1f)
                quadTo(5.1f, 21.3f, 5.7f, 21.5f)
                quadTo(6.2f, 21.7f, 12f, 21.7f)
                quadTo(17.8f, 21.7f, 18.5f, 21.6f)
                quadTo(19.2f, 21.5f, 19.6f, 21.3f)
                quadTo(19.9f, 21.1f, 20.2f, 20.8f)
                quadTo(20.6f, 20.5f, 20.8f, 20.1f)
                quadTo(21.1f, 19.8f, 21.3f, 19.4f)
                quadTo(21.4f, 19f, 21.5f, 18.4f)
                quadTo(21.6f, 17.8f, 21.6f, 16.2f)
                quadTo(21.6f, 14.5f, 21.5f, 14.1f)
                quadTo(21.4f, 13.8f, 21.2f, 13.4f)
                quadTo(21f, 13f, 20.5f, 12.7f)
                quadTo(20f, 12.4f, 19.8f, 12.2f)
                quadTo(19.6f, 11.9f, 19.5f, 11.6f)
                quadTo(19.4f, 11.3f, 19.4f, 10.5f)
                quadTo(19.4f, 9.7f, 19.1f, 9.1f)
                quadTo(18.8f, 8.5f, 18.3f, 8.1f)
                quadTo(17.8f, 7.7f, 17f, 7.5f)
                quadTo(16.2f, 7.3f, 15.8f, 7f)
                quadTo(15.5f, 6.8f, 15.4f, 6.5f)
                quadTo(15.3f, 6.2f, 15.2f, 5.3f)
                quadTo(15.1f, 4.5f, 14.9f, 4f)
                quadTo(14.6f, 3.4f, 14.3f, 3.2f)
                quadTo(14.1f, 3f, 13.7f, 2.8f)
                quadTo(13.4f, 2.6f, 13f, 2.5f)
                quadTo(12.6f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(11.3f, 1.6f, 10.7f, 1.8f)
                quadTo(10.1f, 2.1f, 9.7f, 2.5f)
                quadTo(9.2f, 3f, 9f, 3.5f)
                quadTo(8.8f, 4f, 8.8f, 4.8f)
                quadTo(8.7f, 5.5f, 8.6f, 5.8f)
                quadTo(8.4f, 6.2f, 8.1f, 6.3f)
                quadTo(7.8f, 6.5f, 7.3f, 6.6f)
                quadTo(6.7f, 6.7f, 6.4f, 6.9f)
                quadTo(6f, 7f, 5.7f, 7.3f)
                lineTo(5.1f, 7.9f)
                quadTo(4.9f, 8.2f, 4.8f, 8.7f)
                quadTo(4.6f, 9.1f, 4.7f, 9.8f)
                quadTo(4.7f, 10.5f, 4.6f, 10.8f)
                quadTo(4.5f, 11f, 4.3f, 11.3f)
                quadTo(4.2f, 11.5f, 3.6f, 11.9f)
                quadTo(3f, 12.3f, 2.8f, 12.8f)
                quadTo(2.5f, 13.3f, 2.5f, 15.2f)
                quadTo(2.5f, 17.2f, 2.6f, 17.8f)
                quadTo(2.7f, 18.4f, 2.9f, 18.8f)
                quadTo(3.1f, 19.3f, 3.5f, 19.6f)
                quadTo(3.8f, 20f, 4.2f, 20.3f)
                quadTo(4.6f, 20.5f, 5.1f, 20.7f)
                quadTo(5.7f, 20.9f, 11.4f, 20.9f)
                quadTo(17.2f, 20.9f, 17.9f, 20.8f)
                quadTo(18.6f, 20.7f, 19f, 20.5f)
                quadTo(19.4f, 20.3f, 19.7f, 20f)
                quadTo(20f, 19.7f, 20.3f, 19.3f)
                quadTo(20.6f, 19f, 20.7f, 18.6f)
                quadTo(20.9f, 18.2f, 21f, 17.6f)
                lineTo(21f, 13.3f)
                quadTo(20.9f, 13f, 20.6f, 12.6f)
                quadTo(20.4f, 12.2f, 19.9f, 11.9f)
                quadTo(19.4f, 11.6f, 19.2f, 11.4f)
                quadTo(19f, 11.1f, 18.9f, 10.8f)
                quadTo(18.8f, 10.5f, 18.8f, 9.7f)
                quadTo(18.8f, 8.9f, 18.5f, 8.3f)
                quadTo(18.2f, 7.7f, 17.8f, 7.3f)
                quadTo(17.3f, 6.9f, 16.4f, 6.7f)
                quadTo(15.6f, 6.5f, 15.3f, 6.2f)
                quadTo(15f, 6f, 14.9f, 5.7f)
                quadTo(14.7f, 5.4f, 14.7f, 4.5f)
                quadTo(14.6f, 3.7f, 14.3f, 3.2f)
                quadTo(14f, 2.6f, 13.8f, 2.4f)
                lineTo(13.2f, 2f)
                quadTo(12.8f, 1.8f, 12.4f, 1.7f)
                quadTo(12f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.51f)
                lineTo(11.75f, 13.75f)
                moveTo(7.55f, 9.55f)
                lineTo(11.75f, 13.75f)
                lineTo(15.95f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.51f)
                lineTo(11.75f, 13.75f)
                moveTo(7.55f, 9.55f)
                lineTo(11.75f, 13.75f)
                lineTo(15.95f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(17.21f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, false, 18.89f, 17.11f)
                lineTo(18.89f, 13.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.6f, 14.43f)
                lineTo(14.3f, 14.66f)
                lineTo(13.29f, 15.62f)
                lineTo(12.71f, 15.99f)
                moveTo(11.23f, 16.13f)
                lineTo(11.24f, 16.13f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.83f, 4.14f)
                curveTo(16.23f, 3.63f, 15.13f, 2.95f, 15.13f, 2.1f)
                curveTo(15.13f, 0.91f, 16.49f, 0.74f, 16.83f, 1.67f)
                curveTo(17.17f, 0.74f, 18.53f, 0.91f, 18.53f, 2.1f)
                curveTo(18.53f, 2.95f, 17.43f, 3.63f, 16.83f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val EllipsisVertical: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:EllipsisVertical", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 3.7f)
                quadTo(11.7f, 3.7f, 11.3f, 3.8f)
                quadTo(10.9f, 4f, 10.5f, 4.3f)
                lineTo(9.9f, 4.9f)
                quadTo(9.7f, 5.3f, 9.6f, 5.7f)
                quadTo(9.4f, 6.1f, 9.5f, 6.8f)
                quadTo(9.6f, 7.5f, 10f, 8.2f)
                quadTo(10.4f, 9f, 10.4f, 9.2f)
                quadTo(10.5f, 9.5f, 10.4f, 9.8f)
                quadTo(10.3f, 10.2f, 10f, 10.7f)
                quadTo(9.6f, 11.3f, 9.5f, 11.7f)
                quadTo(9.4f, 12.1f, 9.5f, 12.8f)
                quadTo(9.6f, 13.4f, 9.9f, 14.1f)
                quadTo(10.3f, 14.7f, 10.4f, 15f)
                quadTo(10.5f, 15.4f, 10.4f, 15.7f)
                quadTo(10.4f, 16f, 10f, 16.6f)
                quadTo(9.6f, 17.3f, 9.5f, 17.9f)
                quadTo(9.4f, 18.6f, 9.5f, 19.1f)
                quadTo(9.7f, 19.6f, 10f, 20.1f)
                quadTo(10.4f, 20.6f, 10.9f, 20.8f)
                quadTo(11.4f, 21.1f, 11.9f, 21.2f)
                quadTo(12.5f, 21.3f, 12.9f, 21.2f)
                quadTo(13.4f, 21.1f, 13.8f, 20.8f)
                quadTo(14.2f, 20.6f, 14.5f, 20.2f)
                quadTo(14.8f, 19.8f, 15f, 19.4f)
                quadTo(15.2f, 18.9f, 15.1f, 18.2f)
                quadTo(15.1f, 17.4f, 14.7f, 16.7f)
                quadTo(14.3f, 16f, 14.2f, 15.7f)
                quadTo(14.1f, 15.4f, 14.2f, 15f)
                quadTo(14.3f, 14.7f, 14.7f, 14.1f)
                quadTo(15f, 13.4f, 15.1f, 12.8f)
                quadTo(15.2f, 12.1f, 15.1f, 11.7f)
                quadTo(15f, 11.3f, 14.6f, 10.7f)
                quadTo(14.3f, 10.2f, 14.2f, 9.8f)
                quadTo(14.1f, 9.5f, 14.2f, 9.2f)
                quadTo(14.3f, 8.9f, 14.6f, 8.2f)
                quadTo(15f, 7.6f, 15.1f, 7f)
                quadTo(15.2f, 6.3f, 15f, 5.7f)
                quadTo(14.8f, 5f, 14.4f, 4.6f)
                quadTo(14f, 4.1f, 13.4f, 3.9f)
                quadTo(12.8f, 3.6f, 12.2f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 2.9f)
                quadTo(11.1f, 2.9f, 10.7f, 3f)
                quadTo(10.3f, 3.2f, 10f, 3.5f)
                quadTo(9.6f, 3.8f, 9.4f, 4.1f)
                quadTo(9.1f, 4.5f, 9f, 4.9f)
                quadTo(8.9f, 5.3f, 8.9f, 6f)
                quadTo(9f, 6.7f, 9.4f, 7.4f)
                lineTo(9.9f, 8.4f)
                quadTo(10f, 8.7f, 9.9f, 9f)
                quadTo(9.8f, 9.4f, 9.4f, 9.9f)
                quadTo(9.1f, 10.5f, 9f, 10.9f)
                quadTo(8.9f, 11.3f, 8.9f, 12f)
                quadTo(9f, 12.6f, 9.4f, 13.3f)
                quadTo(9.8f, 13.9f, 9.9f, 14.2f)
                lineTo(9.9f, 14.9f)
                quadTo(9.8f, 15.2f, 9.4f, 15.8f)
                quadTo(9f, 16.5f, 9f, 17.1f)
                quadTo(8.9f, 17.8f, 9f, 18.3f)
                quadTo(9.1f, 18.8f, 9.5f, 19.3f)
                quadTo(9.8f, 19.8f, 10.3f, 20f)
                quadTo(10.8f, 20.3f, 11.4f, 20.4f)
                quadTo(11.9f, 20.5f, 12.4f, 20.4f)
                quadTo(12.8f, 20.3f, 13.2f, 20f)
                quadTo(13.7f, 19.8f, 14f, 19.4f)
                quadTo(14.3f, 19f, 14.4f, 18.6f)
                quadTo(14.6f, 18.1f, 14.6f, 17.4f)
                quadTo(14.5f, 16.6f, 14.1f, 15.9f)
                quadTo(13.7f, 15.2f, 13.6f, 14.9f)
                quadTo(13.6f, 14.6f, 13.7f, 14.2f)
                quadTo(13.7f, 13.9f, 14.1f, 13.3f)
                quadTo(14.5f, 12.6f, 14.6f, 12f)
                quadTo(14.6f, 11.3f, 14.5f, 10.9f)
                quadTo(14.4f, 10.5f, 14.1f, 9.9f)
                quadTo(13.7f, 9.4f, 13.6f, 9f)
                lineTo(13.6f, 8.4f)
                quadTo(13.7f, 8.1f, 14.1f, 7.4f)
                quadTo(14.5f, 6.8f, 14.6f, 6.2f)
                quadTo(14.6f, 5.5f, 14.4f, 4.9f)
                quadTo(14.3f, 4.2f, 13.8f, 3.8f)
                quadTo(13.4f, 3.3f, 12.8f, 3.1f)
                quadTo(12.2f, 2.8f, 11.7f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.49f, 5.77f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 5.77f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 5.77f)
                moveTo(12.49f, 11.65f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 11.65f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 11.65f)
                moveTo(12.49f, 17.53f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 17.53f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 17.53f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.49f, 5.77f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 5.77f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 5.77f)
                moveTo(12.49f, 11.65f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 11.65f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 11.65f)
                moveTo(12.49f, 17.53f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 17.53f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 17.53f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(15.87f, 0.58f)
                quadTo(16.24f, 2.06f, 17.72f, 2.43f)
                quadTo(16.24f, 2.8f, 15.87f, 4.28f)
                quadTo(15.5f, 2.8f, 14.02f, 2.43f)
                quadTo(15.5f, 2.06f, 15.87f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val EyeOff: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:EyeOff", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(4.8f, 2.2f)
                quadTo(2.3f, 2.2f, 2.1f, 2.4f)
                quadTo(2f, 2.6f, 2f, 5f)
                quadTo(2f, 7.3f, 2.6f, 7.9f)
                quadTo(3.1f, 8.6f, 3.3f, 9f)
                quadTo(3.4f, 9.4f, 3.3f, 9.6f)
                quadTo(3.3f, 9.9f, 2.8f, 10.8f)
                quadTo(2.3f, 11.8f, 2.3f, 12.3f)
                quadTo(2.3f, 12.9f, 2.5f, 13.4f)
                lineTo(3.1f, 14.6f)
                quadTo(3.5f, 15.4f, 4.4f, 16.4f)
                quadTo(5.2f, 17.4f, 6.2f, 18.2f)
                quadTo(7.1f, 19f, 7.7f, 19.3f)
                quadTo(8.3f, 19.6f, 8.9f, 19.8f)
                quadTo(9.5f, 20f, 10.6f, 20.2f)
                quadTo(11.6f, 20.4f, 12.9f, 20.3f)
                lineTo(14.6f, 20.3f)
                quadTo(14.9f, 20.4f, 15.1f, 20.5f)
                quadTo(15.3f, 20.7f, 16.4f, 21.7f)
                quadTo(17.4f, 22.8f, 17.9f, 23.1f)
                quadTo(18.4f, 23.4f, 19.8f, 23.4f)
                quadTo(21.2f, 23.4f, 21.8f, 23f)
                quadTo(22.3f, 22.6f, 22.7f, 22.1f)
                quadTo(23.1f, 21.6f, 23.1f, 20f)
                quadTo(23.1f, 18.3f, 22.9f, 17.9f)
                quadTo(22.6f, 17.6f, 22.1f, 17f)
                quadTo(21.5f, 16.4f, 21.4f, 16f)
                quadTo(21.2f, 15.5f, 21.3f, 15.2f)
                quadTo(21.3f, 15f, 21.8f, 14f)
                quadTo(22.3f, 13f, 22.3f, 12.5f)
                quadTo(22.3f, 12f, 22.1f, 11.5f)
                quadTo(21.9f, 11f, 21.5f, 10.2f)
                quadTo(21f, 9.4f, 20.2f, 8.5f)
                quadTo(19.4f, 7.5f, 18.4f, 6.7f)
                quadTo(17.4f, 5.9f, 16.9f, 5.6f)
                quadTo(16.3f, 5.3f, 15.7f, 5.1f)
                quadTo(15f, 4.9f, 14f, 4.7f)
                quadTo(13f, 4.5f, 11.7f, 4.6f)
                lineTo(10f, 4.6f)
                quadTo(9.8f, 4.5f, 9.5f, 4.4f)
                lineTo(8.3f, 3.2f)
                quadTo(7.3f, 2.2f, 4.8f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.2f, 1.4f)
                quadTo(1.8f, 1.4f, 1.6f, 1.6f)
                quadTo(1.4f, 1.8f, 1.4f, 4.2f)
                quadTo(1.4f, 6.5f, 2f, 7.1f)
                quadTo(2.6f, 7.8f, 2.7f, 8.2f)
                quadTo(2.8f, 8.6f, 2.8f, 8.8f)
                quadTo(2.7f, 9.1f, 2.3f, 10f)
                quadTo(1.8f, 11f, 1.8f, 11.5f)
                quadTo(1.7f, 12.1f, 1.9f, 12.6f)
                lineTo(2.5f, 13.8f)
                quadTo(3f, 14.6f, 3.8f, 15.6f)
                quadTo(4.6f, 16.6f, 5.6f, 17.4f)
                quadTo(6.6f, 18.2f, 7.2f, 18.5f)
                quadTo(7.8f, 18.8f, 8.4f, 19f)
                quadTo(9f, 19.2f, 10f, 19.4f)
                quadTo(11f, 19.6f, 12.4f, 19.5f)
                lineTo(14f, 19.5f)
                quadTo(14.3f, 19.6f, 14.5f, 19.7f)
                quadTo(14.7f, 19.9f, 15.8f, 20.9f)
                quadTo(16.9f, 22f, 17.4f, 22.3f)
                quadTo(17.8f, 22.6f, 19.2f, 22.6f)
                quadTo(20.6f, 22.6f, 21.2f, 22.2f)
                quadTo(21.8f, 21.8f, 22.2f, 21.3f)
                quadTo(22.6f, 20.8f, 22.6f, 19.2f)
                quadTo(22.6f, 17.5f, 22.3f, 17.1f)
                quadTo(22.1f, 16.8f, 21.5f, 16.2f)
                quadTo(21f, 15.6f, 20.8f, 15.2f)
                quadTo(20.7f, 14.7f, 20.7f, 14.4f)
                lineTo(21.3f, 13.2f)
                quadTo(21.7f, 12.2f, 21.8f, 11.7f)
                quadTo(21.8f, 11.2f, 21.6f, 10.7f)
                quadTo(21.3f, 10.2f, 20.9f, 9.4f)
                quadTo(20.5f, 8.6f, 19.7f, 7.7f)
                quadTo(18.9f, 6.7f, 17.9f, 5.9f)
                quadTo(16.9f, 5.1f, 16.3f, 4.8f)
                quadTo(15.8f, 4.5f, 15.1f, 4.3f)
                quadTo(14.5f, 4.1f, 13.5f, 3.9f)
                quadTo(12.5f, 3.7f, 11.1f, 3.8f)
                lineTo(9.5f, 3.8f)
                quadTo(9.2f, 3.7f, 9f, 3.6f)
                quadTo(8.8f, 3.4f, 7.7f, 2.4f)
                quadTo(6.7f, 1.4f, 4.2f, 1.4f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(9.27f, 6.23f)
                curveTo(10.06f, 5.96f, 10.89f, 5.82f, 11.75f, 5.82f)
                curveTo(15.08f, 5.82f, 18f, 7.9f, 19.67f, 11.65f)
                curveTo(19.14f, 12.83f, 18.49f, 13.85f, 17.74f, 14.69f)
                close()
                moveTo(14.23f, 17.08f)
                curveTo(13.44f, 17.34f, 12.61f, 17.48f, 11.75f, 17.48f)
                curveTo(8.42f, 17.48f, 5.5f, 15.4f, 3.83f, 11.65f)
                curveTo(4.36f, 10.47f, 5.01f, 9.45f, 5.76f, 8.61f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.96f, 6.03f)
                curveTo(10.53f, 5.88f, 11.13f, 5.82f, 11.75f, 5.82f)
                curveTo(15.08f, 5.82f, 18f, 7.9f, 19.67f, 11.65f)
                curveTo(19.23f, 12.62f, 18.73f, 13.48f, 18.14f, 14.21f)
                moveTo(13.54f, 17.27f)
                curveTo(12.97f, 17.42f, 12.37f, 17.48f, 11.75f, 17.48f)
                curveTo(8.42f, 17.48f, 5.5f, 15.4f, 3.83f, 11.65f)
                curveTo(4.27f, 10.68f, 4.77f, 9.83f, 5.36f, 9.09f)
                moveTo(9.25f, 11.65f)
                arcTo(2.5f, 2.5f, 0f, false, false, 11.75f, 14.15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.41f, 10.78f)
                lineTo(6.27f, 10.81f)
                lineTo(6.08f, 10.94f)
                lineTo(5.72f, 11.61f)
                moveTo(6.43f, 12.9f)
                lineTo(6.44f, 12.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.25f, 4.15f)
                lineTo(19.25f, 19.15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.25f, 4.15f)
                lineTo(19.25f, 19.15f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.25f, 4.15f)
                lineTo(19.25f, 19.15f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.15f, 0.58f)
                quadTo(17.52f, 2.06f, 19f, 2.43f)
                quadTo(17.52f, 2.8f, 17.15f, 4.28f)
                quadTo(16.78f, 2.8f, 15.3f, 2.43f)
                quadTo(16.78f, 2.06f, 17.15f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val FileText: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:FileText", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(10.7f, 2.4f)
                quadTo(7.4f, 2.4f, 6.9f, 2.6f)
                quadTo(6.3f, 2.8f, 5.8f, 3.2f)
                quadTo(5.3f, 3.6f, 4.9f, 4.1f)
                quadTo(4.6f, 4.6f, 4.5f, 5f)
                quadTo(4.3f, 5.5f, 4.3f, 12.2f)
                lineTo(4.3f, 19.3f)
                quadTo(4.4f, 19.7f, 4.6f, 20.2f)
                quadTo(4.8f, 20.6f, 5.1f, 21f)
                quadTo(5.4f, 21.4f, 5.7f, 21.7f)
                quadTo(6f, 21.9f, 6.4f, 22.1f)
                quadTo(6.8f, 22.3f, 7.3f, 22.5f)
                quadTo(7.8f, 22.6f, 12.3f, 22.6f)
                quadTo(16.8f, 22.6f, 17.2f, 22.5f)
                quadTo(17.7f, 22.4f, 18.1f, 22.2f)
                quadTo(18.5f, 22f, 18.9f, 21.7f)
                quadTo(19.2f, 21.5f, 19.5f, 21.1f)
                quadTo(19.8f, 20.6f, 20.1f, 20f)
                quadTo(20.3f, 19.3f, 20.3f, 14f)
                quadTo(20.3f, 8.6f, 20.2f, 8.1f)
                quadTo(20f, 7.6f, 17.8f, 5.3f)
                lineTo(15.2f, 2.7f)
                quadTo(14.8f, 2.5f, 14.4f, 2.4f)
                quadTo(14f, 2.3f, 10.7f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.2f, 1.6f)
                quadTo(6.9f, 1.6f, 6.3f, 1.8f)
                quadTo(5.8f, 2f, 5.2f, 2.4f)
                quadTo(4.7f, 2.8f, 4.4f, 3.3f)
                quadTo(4.1f, 3.8f, 3.9f, 4.2f)
                quadTo(3.8f, 4.7f, 3.8f, 11.4f)
                quadTo(3.7f, 18.2f, 3.8f, 18.5f)
                quadTo(3.8f, 18.9f, 4f, 19.4f)
                quadTo(4.2f, 19.8f, 4.5f, 20.2f)
                quadTo(4.8f, 20.6f, 5.1f, 20.9f)
                quadTo(5.4f, 21.1f, 5.8f, 21.3f)
                quadTo(6.2f, 21.5f, 6.8f, 21.7f)
                quadTo(7.3f, 21.8f, 11.8f, 21.8f)
                quadTo(16.2f, 21.8f, 16.7f, 21.7f)
                quadTo(17.1f, 21.6f, 17.5f, 21.4f)
                quadTo(18f, 21.2f, 18.3f, 20.9f)
                quadTo(18.6f, 20.7f, 19f, 20.3f)
                quadTo(19.3f, 19.8f, 19.5f, 19.2f)
                quadTo(19.7f, 18.5f, 19.8f, 13.2f)
                quadTo(19.8f, 7.8f, 19.6f, 7.3f)
                quadTo(19.5f, 6.8f, 17.2f, 4.5f)
                quadTo(15f, 2.2f, 14.6f, 1.9f)
                quadTo(14.2f, 1.7f, 13.8f, 1.6f)
                quadTo(13.4f, 1.5f, 10.2f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(13.43f, 3.67f)
                lineTo(7.55f, 3.67f)
                arcTo(1.68f, 1.68f, 0f, false, false, 5.87f, 5.35f)
                lineTo(5.87f, 17.95f)
                arcTo(1.68f, 1.68f, 0f, false, false, 7.55f, 19.63f)
                lineTo(15.95f, 19.63f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.63f, 17.95f)
                lineTo(17.63f, 7.87f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.43f, 3.67f)
                lineTo(7.55f, 3.67f)
                arcTo(1.68f, 1.68f, 0f, false, false, 5.87f, 5.35f)
                lineTo(5.87f, 17.95f)
                arcTo(1.68f, 1.68f, 0f, false, false, 7.55f, 19.63f)
                lineTo(15.95f, 19.63f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.63f, 17.95f)
                lineTo(17.63f, 7.87f)
                close()
                moveTo(13.43f, 3.67f)
                lineTo(13.43f, 6.61f)
                arcTo(1.26f, 1.26f, 0f, false, false, 14.69f, 7.87f)
                lineTo(17.63f, 7.87f)
                moveTo(8.81f, 9.13f)
                lineTo(10.91f, 9.13f)
                moveTo(8.81f, 12.49f)
                lineTo(14.69f, 12.49f)
                moveTo(8.81f, 15.85f)
                lineTo(14.69f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.18f, 5.32f)
                lineTo(7.89f, 5.32f)
                lineTo(7.57f, 5.4f)
                moveTo(7.51f, 6.85f)
                lineTo(7.52f, 6.85f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(18.75f, 0.69f)
                lineTo(19.3f, 1.81f)
                lineTo(20.54f, 1.99f)
                lineTo(19.65f, 2.87f)
                lineTo(19.86f, 4.1f)
                lineTo(18.75f, 3.52f)
                lineTo(17.64f, 4.1f)
                lineTo(17.85f, 2.87f)
                lineTo(16.96f, 1.99f)
                lineTo(18.2f, 1.81f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Folder: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Folder", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(8f, 4.5f)
                quadTo(5.8f, 4.5f, 5.3f, 4.6f)
                quadTo(4.8f, 4.8f, 4.2f, 5.2f)
                quadTo(3.7f, 5.6f, 3.3f, 6.1f)
                quadTo(3f, 6.6f, 2.8f, 7.2f)
                quadTo(2.6f, 7.8f, 2.6f, 12.8f)
                quadTo(2.6f, 17.8f, 2.8f, 18.5f)
                quadTo(3f, 19.2f, 3.3f, 19.7f)
                quadTo(3.7f, 20.2f, 4.2f, 20.6f)
                quadTo(4.8f, 20.9f, 5.1f, 21.1f)
                quadTo(5.4f, 21.2f, 5.9f, 21.3f)
                lineTo(12.4f, 21.3f)
                quadTo(18.5f, 21.3f, 19.2f, 21.1f)
                quadTo(19.8f, 20.9f, 20.3f, 20.6f)
                quadTo(20.8f, 20.2f, 21.2f, 19.7f)
                lineTo(21.8f, 18.8f)
                quadTo(21.9f, 18.5f, 21.9f, 18f)
                quadTo(22f, 17.5f, 22f, 13.5f)
                quadTo(22f, 9.5f, 21.8f, 8.9f)
                quadTo(21.6f, 8.3f, 21.3f, 7.8f)
                quadTo(21f, 7.4f, 20.6f, 7f)
                quadTo(20.2f, 6.7f, 19.5f, 6.4f)
                quadTo(18.9f, 6.2f, 15.7f, 6.1f)
                quadTo(12.6f, 6f, 12.3f, 5.9f)
                quadTo(12f, 5.7f, 11.5f, 5.2f)
                quadTo(11f, 4.8f, 10.6f, 4.6f)
                quadTo(10.2f, 4.5f, 8f, 4.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.5f, 3.7f)
                quadTo(5.3f, 3.7f, 4.7f, 3.8f)
                quadTo(4.2f, 4f, 3.7f, 4.4f)
                quadTo(3.1f, 4.8f, 2.8f, 5.3f)
                quadTo(2.4f, 5.8f, 2.2f, 6.4f)
                quadTo(2.1f, 7f, 2.1f, 12f)
                quadTo(2.1f, 17f, 2.3f, 17.7f)
                quadTo(2.4f, 18.4f, 2.8f, 18.9f)
                quadTo(3.1f, 19.4f, 3.7f, 19.8f)
                quadTo(4.2f, 20.1f, 4.6f, 20.3f)
                quadTo(4.9f, 20.4f, 5.4f, 20.5f)
                lineTo(11.9f, 20.5f)
                quadTo(17.9f, 20.5f, 18.6f, 20.3f)
                quadTo(19.3f, 20.1f, 19.8f, 19.8f)
                quadTo(20.3f, 19.4f, 20.7f, 18.9f)
                quadTo(21.1f, 18.3f, 21.2f, 18f)
                quadTo(21.3f, 17.7f, 21.4f, 17.2f)
                quadTo(21.5f, 16.7f, 21.4f, 12.7f)
                quadTo(21.4f, 8.7f, 21.3f, 8.1f)
                quadTo(21.1f, 7.5f, 20.8f, 7f)
                quadTo(20.5f, 6.6f, 20f, 6.2f)
                quadTo(19.6f, 5.9f, 19f, 5.6f)
                quadTo(18.3f, 5.4f, 15.2f, 5.3f)
                quadTo(12f, 5.2f, 11.7f, 5.1f)
                quadTo(11.4f, 4.9f, 10.9f, 4.4f)
                quadTo(10.4f, 4f, 10f, 3.8f)
                quadTo(9.7f, 3.7f, 7.5f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.19f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.87f, 5.77f)
                lineTo(9.23f, 5.77f)
                lineTo(10.91f, 7.45f)
                lineTo(17.63f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.31f, 9.13f)
                lineTo(19.31f, 16.69f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 18.37f)
                lineTo(5.87f, 18.37f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.19f, 16.69f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.87f, 5.77f)
                lineTo(9.23f, 5.77f)
                lineTo(10.91f, 7.45f)
                lineTo(17.63f, 7.45f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.31f, 9.13f)
                lineTo(19.31f, 16.69f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 18.37f)
                lineTo(5.87f, 18.37f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.19f, 16.69f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.41f, 7.41f)
                lineTo(6.14f, 7.43f)
                lineTo(5.94f, 7.54f)
                lineTo(5.86f, 7.67f)
                lineTo(5.83f, 8.13f)
                moveTo(5.83f, 9.64f)
                lineTo(5.84f, 9.64f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.35f, 4.14f)
                curveTo(11.75f, 3.63f, 10.65f, 2.95f, 10.65f, 2.1f)
                curveTo(10.65f, 0.91f, 12.01f, 0.74f, 12.35f, 1.67f)
                curveTo(12.69f, 0.74f, 14.05f, 0.91f, 14.05f, 2.1f)
                curveTo(14.05f, 2.95f, 12.95f, 3.63f, 12.35f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Gauge: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Gauge", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 4.5f)
                quadTo(11.5f, 4.5f, 10.3f, 4.7f)
                quadTo(9.1f, 5f, 8.1f, 5.5f)
                quadTo(7.2f, 5.9f, 6.3f, 6.6f)
                quadTo(5.5f, 7.2f, 4.8f, 8.2f)
                quadTo(4f, 9.1f, 3.7f, 9.7f)
                quadTo(3.4f, 10.2f, 3.2f, 10.8f)
                quadTo(3f, 11.4f, 2.8f, 12.1f)
                quadTo(2.7f, 12.7f, 2.6f, 13.4f)
                quadTo(2.6f, 14f, 2.7f, 15f)
                quadTo(2.8f, 16.1f, 3.2f, 17.2f)
                quadTo(3.6f, 18.4f, 4.1f, 19.2f)
                quadTo(4.6f, 19.9f, 4.9f, 20.2f)
                quadTo(5.4f, 20.4f, 5.6f, 20.5f)
                quadTo(5.8f, 20.6f, 12.2f, 20.6f)
                quadTo(18.6f, 20.6f, 18.9f, 20.5f)
                quadTo(19.3f, 20.4f, 19.7f, 20.1f)
                quadTo(20.1f, 19.9f, 20.4f, 19.4f)
                quadTo(20.7f, 19f, 21f, 18.3f)
                quadTo(21.3f, 17.7f, 21.6f, 16.8f)
                quadTo(21.9f, 15.8f, 21.9f, 15.1f)
                quadTo(22f, 14.4f, 21.9f, 13.5f)
                quadTo(21.9f, 12.6f, 21.7f, 12f)
                quadTo(21.6f, 11.3f, 21.3f, 10.6f)
                quadTo(21.1f, 10f, 20.7f, 9.4f)
                quadTo(20.4f, 8.8f, 19.9f, 8.2f)
                quadTo(19.4f, 7.5f, 18.8f, 7f)
                quadTo(18.3f, 6.5f, 17.7f, 6.1f)
                quadTo(17.1f, 5.7f, 16.3f, 5.4f)
                quadTo(15.5f, 5f, 14.8f, 4.8f)
                quadTo(14.2f, 4.6f, 13.5f, 4.5f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 3.7f)
                quadTo(11f, 3.7f, 9.8f, 3.9f)
                quadTo(8.6f, 4.2f, 7.6f, 4.7f)
                quadTo(6.6f, 5.1f, 5.8f, 5.8f)
                quadTo(5f, 6.4f, 4.2f, 7.4f)
                quadTo(3.4f, 8.3f, 3.2f, 8.9f)
                quadTo(2.9f, 9.4f, 2.6f, 10f)
                quadTo(2.4f, 10.6f, 2.3f, 11.3f)
                quadTo(2.1f, 11.9f, 2.1f, 12.6f)
                quadTo(2f, 13.2f, 2.1f, 14.2f)
                quadTo(2.2f, 15.3f, 2.6f, 16.4f)
                quadTo(3f, 17.6f, 3.5f, 18.4f)
                quadTo(4f, 19.1f, 4.4f, 19.4f)
                lineTo(5f, 19.7f)
                quadTo(5.3f, 19.8f, 11.6f, 19.8f)
                quadTo(18f, 19.8f, 18.4f, 19.7f)
                quadTo(18.7f, 19.6f, 19.1f, 19.3f)
                quadTo(19.5f, 19.1f, 19.8f, 18.6f)
                quadTo(20.2f, 18.2f, 20.5f, 17.5f)
                quadTo(20.8f, 16.9f, 21.1f, 16f)
                quadTo(21.3f, 15f, 21.4f, 14.3f)
                quadTo(21.5f, 13.6f, 21.4f, 12.7f)
                quadTo(21.3f, 11.8f, 21.2f, 11.2f)
                lineTo(20.8f, 9.8f)
                lineTo(20.2f, 8.6f)
                quadTo(19.8f, 8f, 19.3f, 7.4f)
                quadTo(18.8f, 6.7f, 18.3f, 6.2f)
                quadTo(17.7f, 5.7f, 17.1f, 5.3f)
                quadTo(16.6f, 4.9f, 15.8f, 4.6f)
                quadTo(15f, 4.2f, 14.3f, 4f)
                quadTo(13.6f, 3.8f, 12.9f, 3.7f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.45f, 17.53f)
                arcTo(7.56f, 7.56f, 0f, true, true, 18.05f, 17.53f)
                lineTo(18.05f, 18.37f)
                lineTo(5.45f, 18.37f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.59f, 13.33f)
                arcTo(0.84f, 0.84f, 0f, true, true, 10.91f, 13.33f)
                arcTo(0.84f, 0.84f, 0f, true, true, 12.59f, 13.33f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.59f, 13.33f)
                arcTo(0.84f, 0.84f, 0f, true, true, 10.91f, 13.33f)
                arcTo(0.84f, 0.84f, 0f, true, true, 12.59f, 13.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 17.53f)
                arcTo(7.56f, 7.56f, 0f, true, true, 18.05f, 17.53f)
                moveTo(11.75f, 13.33f)
                lineTo(14.69f, 10.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.03f, 7.69f)
                lineTo(9.3f, 7.97f)
                lineTo(8.6f, 8.35f)
                lineTo(7.95f, 8.82f)
                lineTo(7.31f, 9.44f)
                moveTo(6.47f, 10.69f)
                lineTo(6.48f, 10.69f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(17.15f, 0.58f)
                quadTo(17.52f, 2.06f, 19f, 2.43f)
                quadTo(17.52f, 2.8f, 17.15f, 4.28f)
                quadTo(16.78f, 2.8f, 15.3f, 2.43f)
                quadTo(16.78f, 2.06f, 17.15f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Globe: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Globe", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.7f, 4f)
                quadTo(5.9f, 4.6f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.9f, 6.8f)
                quadTo(3.4f, 7.6f, 3f, 8.6f)
                quadTo(2.6f, 9.6f, 2.4f, 10.5f)
                quadTo(2.2f, 11.4f, 2.2f, 12.5f)
                quadTo(2.2f, 13.5f, 2.4f, 14.5f)
                quadTo(2.6f, 15.4f, 3f, 16.4f)
                quadTo(3.4f, 17.4f, 4f, 18.1f)
                quadTo(4.5f, 18.9f, 5.2f, 19.6f)
                quadTo(5.9f, 20.3f, 6.8f, 20.9f)
                quadTo(7.6f, 21.4f, 8.5f, 21.8f)
                quadTo(9.4f, 22.1f, 10.4f, 22.3f)
                quadTo(11.4f, 22.5f, 12.4f, 22.5f)
                quadTo(13.4f, 22.5f, 14.4f, 22.3f)
                quadTo(15.3f, 22.1f, 16.2f, 21.7f)
                quadTo(17.2f, 21.3f, 18f, 20.8f)
                quadTo(18.8f, 20.2f, 19.5f, 19.5f)
                quadTo(20.3f, 18.7f, 20.8f, 17.8f)
                quadTo(21.4f, 17f, 21.7f, 16.1f)
                quadTo(22f, 15.3f, 22.2f, 14.3f)
                quadTo(22.4f, 13.3f, 22.4f, 12.3f)
                quadTo(22.4f, 11.4f, 22.1f, 10.3f)
                quadTo(21.9f, 9.3f, 21.6f, 8.5f)
                quadTo(21.2f, 7.7f, 20.7f, 6.8f)
                quadTo(20.1f, 6f, 19.4f, 5.3f)
                quadTo(18.7f, 4.6f, 17.9f, 4.1f)
                quadTo(17.1f, 3.5f, 16.2f, 3.1f)
                quadTo(15.2f, 2.7f, 14.2f, 2.6f)
                quadTo(13.3f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.4f, 3.8f, 4.6f, 4.5f)
                quadTo(3.9f, 5.3f, 3.4f, 6f)
                quadTo(2.9f, 6.8f, 2.4f, 7.8f)
                quadTo(2f, 8.8f, 1.9f, 9.7f)
                quadTo(1.7f, 10.6f, 1.7f, 11.7f)
                quadTo(1.7f, 12.7f, 1.9f, 13.7f)
                quadTo(2.1f, 14.6f, 2.5f, 15.6f)
                quadTo(2.9f, 16.6f, 3.4f, 17.3f)
                quadTo(3.9f, 18.1f, 4.6f, 18.8f)
                quadTo(5.4f, 19.5f, 6.2f, 20.1f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.8f, 21.5f)
                quadTo(10.9f, 21.7f, 11.9f, 21.7f)
                quadTo(12.9f, 21.7f, 13.8f, 21.5f)
                quadTo(14.7f, 21.3f, 15.7f, 20.9f)
                quadTo(16.6f, 20.5f, 17.4f, 20f)
                quadTo(18.2f, 19.4f, 19f, 18.7f)
                quadTo(19.7f, 17.9f, 20.3f, 17f)
                quadTo(20.8f, 16.2f, 21.1f, 15.3f)
                quadTo(21.5f, 14.5f, 21.7f, 13.5f)
                quadTo(21.8f, 12.5f, 21.8f, 11.5f)
                quadTo(21.8f, 10.6f, 21.6f, 9.5f)
                quadTo(21.4f, 8.5f, 21f, 7.7f)
                quadTo(20.7f, 6.9f, 20.1f, 6f)
                quadTo(19.6f, 5.2f, 18.9f, 4.5f)
                quadTo(18.2f, 3.8f, 17.4f, 3.3f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.7f, 1.8f)
                quadTo(12.7f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
                moveTo(11.75f, 3.67f)
                curveTo(9.44f, 5.98f, 8.39f, 8.71f, 8.39f, 11.65f)
                curveTo(8.39f, 14.59f, 9.44f, 17.32f, 11.75f, 19.63f)
                curveTo(14.06f, 17.32f, 15.11f, 14.59f, 15.11f, 11.65f)
                curveTo(15.11f, 8.71f, 14.06f, 5.98f, 11.75f, 3.67f)
                moveTo(3.77f, 11.65f)
                lineTo(19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.37f, 7.07f)
                lineTo(6.78f, 7.72f)
                moveTo(5.99f, 9f)
                lineTo(6f, 9f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val GripHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:GripHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(6.2f, 7f)
                quadTo(5.8f, 7f, 5.4f, 7.2f)
                lineTo(4.6f, 7.6f)
                quadTo(4.3f, 7.9f, 4f, 8.3f)
                quadTo(3.8f, 8.7f, 3.7f, 9.1f)
                quadTo(3.6f, 9.5f, 3.6f, 10.2f)
                quadTo(3.7f, 10.8f, 3.9f, 11.4f)
                quadTo(4.2f, 11.9f, 4.2f, 12.2f)
                quadTo(4.3f, 12.5f, 4.2f, 12.7f)
                quadTo(4.2f, 13f, 3.9f, 13.6f)
                quadTo(3.6f, 14.3f, 3.6f, 14.9f)
                quadTo(3.6f, 15.5f, 3.8f, 16.1f)
                quadTo(4f, 16.6f, 4.4f, 17.1f)
                quadTo(4.9f, 17.5f, 5.4f, 17.7f)
                quadTo(5.8f, 17.9f, 6.3f, 17.9f)
                quadTo(6.8f, 17.9f, 7.3f, 17.7f)
                quadTo(7.8f, 17.6f, 8.3f, 17.2f)
                quadTo(8.8f, 16.9f, 9.1f, 16.8f)
                quadTo(9.4f, 16.8f, 9.7f, 16.9f)
                quadTo(10f, 16.9f, 10.6f, 17.3f)
                quadTo(11.3f, 17.7f, 11.9f, 17.8f)
                quadTo(12.5f, 17.9f, 12.9f, 17.8f)
                quadTo(13.4f, 17.7f, 14f, 17.4f)
                quadTo(14.6f, 17f, 15f, 16.9f)
                quadTo(15.4f, 16.8f, 15.6f, 16.9f)
                quadTo(15.9f, 16.9f, 16.6f, 17.4f)
                quadTo(17.2f, 17.8f, 17.8f, 17.8f)
                quadTo(18.4f, 17.9f, 19f, 17.7f)
                quadTo(19.7f, 17.5f, 20.2f, 17.1f)
                quadTo(20.6f, 16.6f, 20.8f, 16.1f)
                quadTo(21f, 15.6f, 21f, 15.1f)
                quadTo(21.1f, 14.6f, 21f, 14.2f)
                quadTo(20.9f, 13.8f, 20.6f, 13.4f)
                quadTo(20.4f, 12.9f, 20.4f, 12.6f)
                quadTo(20.3f, 12.4f, 20.4f, 12.2f)
                quadTo(20.4f, 11.9f, 20.7f, 11.3f)
                quadTo(21f, 10.7f, 21f, 10.1f)
                quadTo(21.1f, 9.5f, 20.8f, 8.9f)
                quadTo(20.6f, 8.3f, 20.2f, 7.9f)
                quadTo(19.8f, 7.4f, 19.3f, 7.2f)
                quadTo(18.8f, 7f, 18.3f, 7f)
                quadTo(17.8f, 7f, 17.3f, 7.2f)
                quadTo(16.8f, 7.3f, 16.3f, 7.7f)
                quadTo(15.8f, 8f, 15.5f, 8f)
                quadTo(15.2f, 8.1f, 14.9f, 8f)
                quadTo(14.6f, 7.9f, 13.9f, 7.5f)
                quadTo(13.3f, 7.1f, 12.6f, 7.1f)
                quadTo(12f, 7f, 11.6f, 7.1f)
                quadTo(11.3f, 7.2f, 10.6f, 7.6f)
                quadTo(10f, 8f, 9.7f, 8f)
                quadTo(9.4f, 8.1f, 9f, 8f)
                quadTo(8.7f, 8f, 8f, 7.5f)
                quadTo(7.4f, 7.1f, 7f, 7f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.7f, 6.2f)
                quadTo(5.3f, 6.2f, 4.8f, 6.4f)
                quadTo(4.4f, 6.6f, 4.1f, 6.8f)
                quadTo(3.8f, 7.1f, 3.5f, 7.5f)
                quadTo(3.2f, 7.9f, 3.1f, 8.3f)
                quadTo(3f, 8.7f, 3.1f, 9.4f)
                quadTo(3.1f, 10f, 3.4f, 10.6f)
                quadTo(3.6f, 11.1f, 3.7f, 11.4f)
                lineTo(3.7f, 11.9f)
                quadTo(3.6f, 12.2f, 3.3f, 12.8f)
                quadTo(3f, 13.5f, 3f, 14.1f)
                quadTo(3f, 14.7f, 3.2f, 15.3f)
                quadTo(3.5f, 15.8f, 3.9f, 16.3f)
                quadTo(4.3f, 16.7f, 4.8f, 16.9f)
                quadTo(5.3f, 17.1f, 5.8f, 17.1f)
                quadTo(6.2f, 17.1f, 6.8f, 16.9f)
                quadTo(7.3f, 16.8f, 7.8f, 16.4f)
                quadTo(8.2f, 16.1f, 8.6f, 16f)
                quadTo(8.9f, 16f, 9.2f, 16.1f)
                quadTo(9.4f, 16.1f, 10.1f, 16.5f)
                quadTo(10.7f, 16.9f, 11.3f, 17f)
                quadTo(11.9f, 17.1f, 12.4f, 17f)
                quadTo(12.8f, 16.9f, 13.4f, 16.6f)
                quadTo(14f, 16.2f, 14.4f, 16.1f)
                quadTo(14.8f, 16f, 15.1f, 16.1f)
                quadTo(15.4f, 16.1f, 16f, 16.6f)
                quadTo(16.6f, 17f, 17.2f, 17f)
                quadTo(17.8f, 17.1f, 18.5f, 16.9f)
                quadTo(19.1f, 16.7f, 19.6f, 16.3f)
                quadTo(20.1f, 15.8f, 20.3f, 15.3f)
                quadTo(20.5f, 14.8f, 20.5f, 14.3f)
                quadTo(20.5f, 13.8f, 20.4f, 13.4f)
                quadTo(20.3f, 13f, 20.1f, 12.6f)
                quadTo(19.8f, 12.1f, 19.8f, 11.8f)
                lineTo(19.8f, 11.4f)
                quadTo(19.9f, 11.1f, 20.2f, 10.5f)
                quadTo(20.4f, 9.9f, 20.5f, 9.3f)
                quadTo(20.5f, 8.7f, 20.3f, 8.1f)
                quadTo(20.1f, 7.5f, 19.6f, 7.1f)
                quadTo(19.2f, 6.6f, 18.7f, 6.4f)
                quadTo(18.2f, 6.2f, 17.8f, 6.2f)
                quadTo(17.3f, 6.2f, 16.8f, 6.4f)
                quadTo(16.2f, 6.5f, 15.8f, 6.9f)
                quadTo(15.3f, 7.2f, 15f, 7.2f)
                quadTo(14.6f, 7.3f, 14.3f, 7.2f)
                quadTo(14f, 7.1f, 13.4f, 6.7f)
                quadTo(12.7f, 6.3f, 12.1f, 6.3f)
                quadTo(11.4f, 6.2f, 11.1f, 6.3f)
                quadTo(10.7f, 6.4f, 10.1f, 6.8f)
                quadTo(9.4f, 7.2f, 9.1f, 7.2f)
                quadTo(8.8f, 7.3f, 8.5f, 7.2f)
                quadTo(8.2f, 7.2f, 7.5f, 6.7f)
                quadTo(6.8f, 6.3f, 6.4f, 6.2f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.61f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 5.14f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 6.61f, 9.13f)
                moveTo(6.61f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 5.14f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 6.61f, 14.17f)
                moveTo(12.49f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 9.13f)
                moveTo(12.49f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 14.17f)
                moveTo(18.37f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 16.9f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 18.37f, 9.13f)
                moveTo(18.37f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 16.9f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 18.37f, 14.17f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.61f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 5.14f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 6.61f, 9.13f)
                moveTo(6.61f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 5.14f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 6.61f, 14.17f)
                moveTo(12.49f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 9.13f)
                moveTo(12.49f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 14.17f)
                moveTo(18.37f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 16.9f, 9.13f)
                arcTo(0.74f, 0.74f, 0f, true, true, 18.37f, 9.13f)
                moveTo(18.37f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 16.9f, 14.17f)
                arcTo(0.74f, 0.74f, 0f, true, true, 18.37f, 14.17f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val HardDriveDownload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:HardDriveDownload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 4.5f)
                quadTo(7.4f, 4.5f, 6.9f, 4.6f)
                quadTo(6.4f, 4.7f, 6f, 4.9f)
                quadTo(5.7f, 5f, 5.1f, 5.6f)
                quadTo(4.5f, 6.1f, 4.1f, 6.6f)
                quadTo(3.7f, 7.2f, 2.8f, 8.9f)
                quadTo(2f, 10.6f, 2f, 14.3f)
                quadTo(2f, 17.9f, 2.4f, 18.6f)
                quadTo(2.7f, 19.2f, 3.3f, 19.6f)
                quadTo(3.9f, 20.1f, 4.2f, 20.2f)
                lineTo(5f, 20.4f)
                quadTo(5.5f, 20.5f, 12.4f, 20.5f)
                quadTo(19.4f, 20.5f, 20f, 20.3f)
                quadTo(20.6f, 20.2f, 21.1f, 19.8f)
                quadTo(21.7f, 19.4f, 22.1f, 18.9f)
                quadTo(22.4f, 18.4f, 22.6f, 17.8f)
                quadTo(22.8f, 17.2f, 22.8f, 14.2f)
                quadTo(22.8f, 11.3f, 22.7f, 11f)
                quadTo(22.6f, 10.7f, 21.8f, 8.9f)
                quadTo(20.9f, 7.2f, 20.4f, 6.6f)
                quadTo(20f, 5.9f, 19.3f, 5.4f)
                quadTo(18.6f, 4.9f, 17.9f, 4.7f)
                quadTo(17.1f, 4.5f, 12.2f, 4.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 3.7f)
                quadTo(6.8f, 3.7f, 6.3f, 3.8f)
                quadTo(5.8f, 3.9f, 5.5f, 4.1f)
                quadTo(5.2f, 4.2f, 4.5f, 4.8f)
                quadTo(3.9f, 5.3f, 3.5f, 5.8f)
                quadTo(3.2f, 6.4f, 2.3f, 8.1f)
                quadTo(1.4f, 9.8f, 1.4f, 13.5f)
                quadTo(1.4f, 17.1f, 1.8f, 17.8f)
                quadTo(2.2f, 18.4f, 2.8f, 18.8f)
                quadTo(3.3f, 19.3f, 3.7f, 19.4f)
                quadTo(4f, 19.5f, 4.5f, 19.6f)
                quadTo(5f, 19.7f, 11.9f, 19.7f)
                quadTo(18.8f, 19.7f, 19.4f, 19.5f)
                quadTo(20f, 19.4f, 20.6f, 19f)
                quadTo(21.2f, 18.6f, 21.5f, 18.1f)
                quadTo(21.9f, 17.6f, 22.1f, 17f)
                quadTo(22.3f, 16.4f, 22.3f, 13.4f)
                quadTo(22.3f, 10.5f, 22.2f, 10.2f)
                quadTo(22.1f, 9.9f, 21.2f, 8.1f)
                quadTo(20.3f, 6.4f, 19.9f, 5.8f)
                quadTo(19.5f, 5.1f, 18.7f, 4.6f)
                quadTo(18f, 4.1f, 17.3f, 3.9f)
                quadTo(16.6f, 3.7f, 11.7f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(3.35f, 10.81f)
                lineTo(5.03f, 7.45f)
                quadTo(5.87f, 5.77f, 7.55f, 5.77f)
                lineTo(15.95f, 5.77f)
                quadTo(17.63f, 5.77f, 18.47f, 7.45f)
                lineTo(20.15f, 10.81f)
                lineTo(20.15f, 15.85f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 17.53f)
                lineTo(5.03f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 15.85f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.35f, 10.81f)
                lineTo(5.03f, 7.45f)
                quadTo(5.87f, 5.77f, 7.55f, 5.77f)
                lineTo(15.95f, 5.77f)
                quadTo(17.63f, 5.77f, 18.47f, 7.45f)
                lineTo(20.15f, 10.81f)
                lineTo(20.15f, 15.85f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 17.53f)
                lineTo(5.03f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 15.85f)
                close()
                moveTo(3.35f, 10.81f)
                lineTo(20.15f, 10.81f)
                moveTo(6.71f, 14.17f)
                lineTo(11.75f, 14.17f)
                moveTo(16.79f, 14.17f)
                lineTo(16.79f, 14.18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.12f, 7.41f)
                lineTo(7.45f, 7.43f)
                lineTo(7.02f, 7.59f)
                lineTo(6.67f, 7.92f)
                lineTo(6.38f, 8.43f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.03f, 0.58f)
                quadTo(20.4f, 2.06f, 21.88f, 2.43f)
                quadTo(20.4f, 2.8f, 20.03f, 4.28f)
                quadTo(19.66f, 2.8f, 18.18f, 2.43f)
                quadTo(19.66f, 2.06f, 20.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Headphones: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Headphones", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.4f, 2.4f)
                quadTo(11.5f, 2.4f, 10.3f, 2.6f)
                quadTo(9.1f, 2.9f, 8.5f, 3.1f)
                quadTo(7.9f, 3.4f, 7.2f, 3.8f)
                lineTo(6f, 4.6f)
                quadTo(5.5f, 5f, 5.1f, 5.4f)
                quadTo(4.6f, 5.9f, 4.2f, 6.4f)
                quadTo(3.9f, 6.9f, 3.5f, 7.5f)
                quadTo(3.2f, 8.1f, 3f, 8.7f)
                quadTo(2.7f, 9.3f, 2.5f, 10.2f)
                quadTo(2.3f, 11f, 2.3f, 12.8f)
                quadTo(2.2f, 14.5f, 2.3f, 15f)
                quadTo(2.3f, 15.4f, 2.7f, 16.1f)
                quadTo(3f, 16.8f, 3f, 17.7f)
                quadTo(3f, 18.6f, 3.1f, 19.1f)
                quadTo(3.2f, 19.6f, 3.5f, 20.1f)
                quadTo(3.8f, 20.6f, 4.1f, 20.9f)
                quadTo(4.4f, 21.3f, 4.8f, 21.6f)
                lineTo(5.8f, 22f)
                quadTo(6.2f, 22.1f, 7.2f, 22.1f)
                quadTo(8.2f, 22.2f, 8.8f, 22f)
                quadTo(9.4f, 21.9f, 9.9f, 21.6f)
                quadTo(10.5f, 21.2f, 11f, 20.6f)
                quadTo(11.5f, 20f, 11.9f, 19.9f)
                quadTo(12.3f, 19.7f, 12.7f, 19.8f)
                quadTo(13.1f, 20f, 13.8f, 20.7f)
                quadTo(14.4f, 21.4f, 15f, 21.7f)
                quadTo(15.6f, 22f, 16.7f, 22.1f)
                quadTo(17.8f, 22.2f, 18.5f, 22f)
                quadTo(19.2f, 21.9f, 19.8f, 21.5f)
                quadTo(20.4f, 21.1f, 20.8f, 20.6f)
                quadTo(21.2f, 20f, 21.4f, 19.5f)
                quadTo(21.5f, 19f, 21.6f, 17.8f)
                quadTo(21.6f, 16.7f, 22f, 15.9f)
                quadTo(22.3f, 15f, 22.3f, 13f)
                quadTo(22.3f, 11f, 21.9f, 9.8f)
                quadTo(21.6f, 8.6f, 21.3f, 7.9f)
                quadTo(21f, 7.3f, 20.5f, 6.6f)
                quadTo(20f, 5.9f, 19.4f, 5.3f)
                quadTo(18.8f, 4.7f, 18.2f, 4.3f)
                quadTo(17.6f, 3.9f, 16.8f, 3.5f)
                quadTo(16.1f, 3.1f, 15.3f, 2.8f)
                quadTo(14.5f, 2.6f, 13.8f, 2.5f)
                quadTo(13.2f, 2.4f, 12.4f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.6f)
                quadTo(11f, 1.6f, 9.8f, 1.8f)
                quadTo(8.6f, 2.1f, 8f, 2.3f)
                quadTo(7.4f, 2.6f, 6.7f, 3f)
                quadTo(6f, 3.4f, 5.5f, 3.8f)
                lineTo(4.5f, 4.6f)
                lineTo(3.7f, 5.6f)
                quadTo(3.3f, 6.1f, 3f, 6.7f)
                lineTo(2.4f, 7.9f)
                quadTo(2.2f, 8.5f, 2f, 9.4f)
                quadTo(1.8f, 10.2f, 1.7f, 12f)
                lineTo(1.7f, 14.2f)
                quadTo(1.8f, 14.6f, 2.1f, 15.3f)
                quadTo(2.4f, 16f, 2.4f, 16.9f)
                quadTo(2.5f, 17.8f, 2.6f, 18.3f)
                quadTo(2.7f, 18.8f, 2.9f, 19.3f)
                quadTo(3.2f, 19.8f, 3.5f, 20.1f)
                quadTo(3.8f, 20.5f, 4.3f, 20.8f)
                quadTo(4.7f, 21f, 5.2f, 21.2f)
                quadTo(5.7f, 21.3f, 6.7f, 21.3f)
                quadTo(7.7f, 21.4f, 8.2f, 21.2f)
                quadTo(8.8f, 21.1f, 9.4f, 20.8f)
                quadTo(9.9f, 20.4f, 10.4f, 19.8f)
                quadTo(10.9f, 19.2f, 11.3f, 19.1f)
                quadTo(11.8f, 18.9f, 12.2f, 19f)
                quadTo(12.6f, 19.2f, 13.2f, 19.9f)
                quadTo(13.8f, 20.6f, 14.4f, 20.9f)
                quadTo(15f, 21.2f, 16.2f, 21.3f)
                quadTo(17.3f, 21.4f, 18f, 21.2f)
                quadTo(18.6f, 21.1f, 19.2f, 20.7f)
                quadTo(19.8f, 20.3f, 20.2f, 19.8f)
                quadTo(20.6f, 19.2f, 20.8f, 18.7f)
                quadTo(21f, 18.2f, 21f, 17f)
                quadTo(21.1f, 15.9f, 21.4f, 15.1f)
                quadTo(21.8f, 14.2f, 21.8f, 12.2f)
                quadTo(21.7f, 10.2f, 21.4f, 9f)
                quadTo(21.1f, 7.8f, 20.7f, 7.1f)
                quadTo(20.4f, 6.5f, 19.9f, 5.8f)
                quadTo(19.4f, 5.1f, 18.8f, 4.5f)
                quadTo(18.2f, 3.9f, 17.6f, 3.5f)
                quadTo(17f, 3.1f, 16.3f, 2.7f)
                quadTo(15.5f, 2.3f, 14.7f, 2f)
                quadTo(13.9f, 1.8f, 13.3f, 1.7f)
                quadTo(12.6f, 1.6f, 11.8f, 1.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(4.61f, 11.65f)
                arcTo(7.14f, 7.14f, 0f, false, true, 18.89f, 11.65f)
                lineTo(18.89f, 13.75f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(6.29f, 12.91f)
                lineTo(7.55f, 12.91f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 14.17f)
                lineTo(8.81f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, true, 7.55f, 19.21f)
                lineTo(6.29f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.61f, 17.53f)
                lineTo(4.61f, 14.59f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.29f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(4.61f, 11.65f)
                arcTo(7.14f, 7.14f, 0f, false, true, 18.89f, 11.65f)
                lineTo(18.89f, 13.75f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(6.29f, 12.91f)
                lineTo(7.55f, 12.91f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 14.17f)
                lineTo(8.81f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, true, 7.55f, 19.21f)
                lineTo(6.29f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.61f, 17.53f)
                lineTo(4.61f, 14.59f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.29f, 12.91f)
                moveTo(17.21f, 12.91f)
                lineTo(15.95f, 12.91f)
                arcTo(1.26f, 1.26f, 0f, false, false, 14.69f, 14.17f)
                lineTo(14.69f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, false, 15.95f, 19.21f)
                lineTo(17.21f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, false, 18.89f, 17.53f)
                lineTo(18.89f, 14.59f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.21f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.29f, 12.91f)
                lineTo(7.55f, 12.91f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 14.17f)
                lineTo(8.81f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, true, 7.55f, 19.21f)
                lineTo(6.29f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.61f, 17.53f)
                lineTo(4.61f, 14.59f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.29f, 12.91f)
                moveTo(17.21f, 12.91f)
                lineTo(15.95f, 12.91f)
                arcTo(1.26f, 1.26f, 0f, false, false, 14.69f, 14.17f)
                lineTo(14.69f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, false, 15.95f, 19.21f)
                lineTo(17.21f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, false, 18.89f, 17.53f)
                lineTo(18.89f, 14.59f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.21f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.9f, 14.64f)
                lineTo(6.43f, 15.37f)
                moveTo(6.25f, 16.82f)
                lineTo(6.26f, 16.82f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Heart: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Heart", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(9.3f, 3.7f)
                quadTo(8.3f, 3.6f, 7.5f, 3.8f)
                quadTo(6.7f, 3.9f, 6.1f, 4.2f)
                quadTo(5.5f, 4.5f, 5f, 4.9f)
                quadTo(4.4f, 5.4f, 4f, 5.9f)
                quadTo(3.6f, 6.4f, 3.3f, 7f)
                quadTo(3f, 7.6f, 2.8f, 8.3f)
                quadTo(2.7f, 9f, 2.6f, 9.6f)
                quadTo(2.6f, 10.2f, 2.7f, 11f)
                quadTo(2.8f, 11.8f, 3.1f, 12.7f)
                quadTo(3.4f, 13.5f, 3.8f, 14.2f)
                quadTo(4.2f, 14.9f, 4.6f, 15.5f)
                quadTo(5f, 16.1f, 5.7f, 16.9f)
                quadTo(6.4f, 17.7f, 7.4f, 18.6f)
                quadTo(8.4f, 19.4f, 9.8f, 20.4f)
                quadTo(11.1f, 21.4f, 11.5f, 21.5f)
                quadTo(11.9f, 21.7f, 12.4f, 21.7f)
                quadTo(12.9f, 21.7f, 13.7f, 21.2f)
                quadTo(14.5f, 20.7f, 15.9f, 19.6f)
                quadTo(17.4f, 18.5f, 18.2f, 17.6f)
                quadTo(19f, 16.7f, 19.6f, 15.9f)
                quadTo(20.2f, 15.2f, 20.7f, 14.2f)
                quadTo(21.3f, 13.3f, 21.5f, 12.5f)
                quadTo(21.8f, 11.8f, 21.9f, 10.8f)
                quadTo(22f, 9.9f, 21.9f, 9.2f)
                quadTo(21.8f, 8.4f, 21.6f, 7.7f)
                quadTo(21.4f, 7f, 20.9f, 6.4f)
                quadTo(20.5f, 5.8f, 20f, 5.3f)
                quadTo(19.4f, 4.7f, 18.7f, 4.4f)
                quadTo(18f, 4f, 17.3f, 3.8f)
                quadTo(16.6f, 3.6f, 15.9f, 3.6f)
                quadTo(15.2f, 3.6f, 14.7f, 3.7f)
                quadTo(14.2f, 3.8f, 13.5f, 4.1f)
                quadTo(12.8f, 4.4f, 12.5f, 4.4f)
                quadTo(12.2f, 4.5f, 11.2f, 4.1f)
                quadTo(10.2f, 3.8f, 9.3f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.7f, 2.9f)
                quadTo(7.8f, 2.8f, 7f, 3f)
                quadTo(6.2f, 3.1f, 5.6f, 3.4f)
                quadTo(5f, 3.7f, 4.4f, 4.1f)
                quadTo(3.9f, 4.6f, 3.5f, 5.1f)
                quadTo(3.1f, 5.6f, 2.7f, 6.2f)
                quadTo(2.4f, 6.8f, 2.3f, 7.5f)
                quadTo(2.1f, 8.2f, 2.1f, 8.8f)
                quadTo(2.1f, 9.4f, 2.2f, 10.2f)
                quadTo(2.3f, 11f, 2.6f, 11.9f)
                quadTo(2.9f, 12.7f, 3.3f, 13.4f)
                quadTo(3.6f, 14.1f, 4.1f, 14.7f)
                quadTo(4.5f, 15.3f, 5.2f, 16.1f)
                quadTo(5.9f, 16.9f, 6.9f, 17.8f)
                quadTo(7.8f, 18.6f, 9.2f, 19.6f)
                quadTo(10.6f, 20.6f, 11f, 20.7f)
                quadTo(11.4f, 20.9f, 11.8f, 20.9f)
                quadTo(12.3f, 20.9f, 13.1f, 20.4f)
                quadTo(14f, 19.9f, 15.4f, 18.8f)
                quadTo(16.8f, 17.7f, 17.6f, 16.8f)
                quadTo(18.5f, 15.9f, 19.1f, 15.1f)
                quadTo(19.7f, 14.4f, 20.2f, 13.4f)
                quadTo(20.7f, 12.5f, 21f, 11.7f)
                quadTo(21.2f, 11f, 21.3f, 10f)
                quadTo(21.5f, 9.1f, 21.4f, 8.4f)
                quadTo(21.3f, 7.6f, 21f, 6.9f)
                quadTo(20.8f, 6.2f, 20.4f, 5.6f)
                quadTo(20f, 5f, 19.4f, 4.5f)
                quadTo(18.9f, 3.9f, 18.2f, 3.6f)
                quadTo(17.4f, 3.2f, 16.7f, 3f)
                quadTo(16f, 2.8f, 15.3f, 2.8f)
                quadTo(14.6f, 2.8f, 14.1f, 2.9f)
                quadTo(13.6f, 3f, 12.9f, 3.3f)
                quadTo(12.2f, 3.6f, 12f, 3.6f)
                quadTo(11.7f, 3.7f, 10.7f, 3.3f)
                quadTo(9.7f, 3f, 8.7f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(11.75f, 18.79f)
                curveTo(11.75f, 18.79f, 4.19f, 14.34f, 4.19f, 9.05f)
                curveTo(4.19f, 6.78f, 5.95f, 4.93f, 8.22f, 4.93f)
                curveTo(9.73f, 4.93f, 10.99f, 5.77f, 11.75f, 7.03f)
                curveTo(12.51f, 5.77f, 13.77f, 4.93f, 15.28f, 4.93f)
                curveTo(17.55f, 4.93f, 19.31f, 6.78f, 19.31f, 9.05f)
                curveTo(19.31f, 14.34f, 11.75f, 18.79f, 11.75f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 18.79f)
                curveTo(11.75f, 18.79f, 4.19f, 14.34f, 4.19f, 9.05f)
                curveTo(4.19f, 6.78f, 5.95f, 4.93f, 8.22f, 4.93f)
                curveTo(9.73f, 4.93f, 10.99f, 5.77f, 11.75f, 7.03f)
                curveTo(12.51f, 5.77f, 13.77f, 4.93f, 15.28f, 4.93f)
                curveTo(17.55f, 4.93f, 19.31f, 6.78f, 19.31f, 9.05f)
                curveTo(19.31f, 14.34f, 11.75f, 18.79f, 11.75f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.42f, 6.59f)
                lineTo(7.94f, 6.6f)
                lineTo(7.57f, 6.68f)
                lineTo(7.22f, 6.81f)
                lineTo(6.87f, 7.01f)
                lineTo(6.57f, 7.27f)
                lineTo(6.31f, 7.57f)
                lineTo(5.96f, 8.27f)
                moveTo(5.9f, 9.76f)
                lineTo(5.91f, 9.76f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(20.99f, 0.58f)
                quadTo(21.36f, 2.06f, 22.84f, 2.43f)
                quadTo(21.36f, 2.8f, 20.99f, 4.28f)
                quadTo(20.62f, 2.8f, 19.14f, 2.43f)
                quadTo(20.62f, 2.06f, 20.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val History: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:History", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(13.7f, 2.9f)
                quadTo(12.6f, 2.8f, 11.7f, 2.9f)
                quadTo(10.7f, 3.1f, 9.9f, 3.4f)
                quadTo(9.1f, 3.6f, 8.4f, 4f)
                quadTo(7.6f, 4.4f, 7f, 4.9f)
                quadTo(6.3f, 5.4f, 5.5f, 6.4f)
                quadTo(4.7f, 7.3f, 4.1f, 8.6f)
                quadTo(3.5f, 9.8f, 3f, 10.4f)
                quadTo(2.5f, 10.9f, 2.4f, 11.2f)
                quadTo(2.3f, 11.4f, 2.2f, 11.8f)
                quadTo(2.2f, 12.2f, 2.3f, 12.6f)
                quadTo(2.5f, 13.1f, 3.2f, 14.1f)
                quadTo(4f, 15f, 4.5f, 15.3f)
                quadTo(5f, 15.6f, 5.7f, 15.8f)
                quadTo(6.5f, 16f, 6.8f, 16.3f)
                quadTo(7.1f, 16.6f, 7.2f, 17f)
                quadTo(7.3f, 17.4f, 7.1f, 18f)
                quadTo(6.9f, 18.6f, 6.9f, 19.1f)
                quadTo(6.9f, 19.5f, 7f, 20f)
                quadTo(7.1f, 20.5f, 7.4f, 20.9f)
                quadTo(7.7f, 21.3f, 8.4f, 21.7f)
                quadTo(9f, 22.1f, 9.7f, 22.3f)
                quadTo(10.5f, 22.6f, 11.3f, 22.7f)
                quadTo(12.1f, 22.9f, 12.8f, 22.9f)
                quadTo(13.6f, 22.9f, 14.5f, 22.8f)
                quadTo(15.4f, 22.7f, 16.5f, 22.3f)
                quadTo(17.7f, 21.9f, 18.6f, 21.3f)
                quadTo(19.6f, 20.6f, 20.3f, 20f)
                quadTo(20.9f, 19.3f, 21.5f, 18.5f)
                quadTo(22f, 17.7f, 22.4f, 16.6f)
                quadTo(22.9f, 15.6f, 23f, 15f)
                quadTo(23.1f, 14.3f, 23.1f, 12.9f)
                quadTo(23.1f, 11.4f, 22.9f, 10.6f)
                quadTo(22.7f, 9.8f, 22.3f, 8.8f)
                quadTo(21.9f, 7.8f, 21.3f, 7.1f)
                quadTo(20.8f, 6.3f, 20.2f, 5.7f)
                quadTo(19.6f, 5.1f, 18.8f, 4.6f)
                quadTo(18f, 4f, 17.2f, 3.7f)
                quadTo(16.3f, 3.3f, 15.5f, 3.1f)
                quadTo(14.7f, 2.9f, 13.7f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.1f, 2.1f)
                quadTo(12.1f, 2f, 11.1f, 2.1f)
                quadTo(10.2f, 2.3f, 9.4f, 2.6f)
                quadTo(8.6f, 2.8f, 7.8f, 3.2f)
                quadTo(7f, 3.6f, 6.4f, 4.1f)
                quadTo(5.8f, 4.6f, 5f, 5.6f)
                quadTo(4.2f, 6.5f, 3.6f, 7.8f)
                quadTo(2.9f, 9f, 2.4f, 9.6f)
                quadTo(2f, 10.1f, 1.8f, 10.4f)
                quadTo(1.7f, 10.6f, 1.7f, 11f)
                quadTo(1.6f, 11.4f, 1.8f, 11.8f)
                quadTo(1.9f, 12.3f, 2.7f, 13.3f)
                quadTo(3.5f, 14.2f, 3.9f, 14.5f)
                quadTo(4.4f, 14.8f, 5.2f, 15f)
                quadTo(5.9f, 15.2f, 6.2f, 15.5f)
                quadTo(6.5f, 15.8f, 6.6f, 16.2f)
                quadTo(6.7f, 16.6f, 6.5f, 17.2f)
                quadTo(6.3f, 17.8f, 6.3f, 18.3f)
                quadTo(6.3f, 18.7f, 6.4f, 19.2f)
                quadTo(6.6f, 19.7f, 6.9f, 20.1f)
                quadTo(7.2f, 20.5f, 7.8f, 20.9f)
                quadTo(8.5f, 21.3f, 9.2f, 21.5f)
                quadTo(9.9f, 21.8f, 10.7f, 21.9f)
                quadTo(11.5f, 22.1f, 12.3f, 22.1f)
                quadTo(13f, 22.1f, 13.9f, 22f)
                quadTo(14.8f, 21.9f, 16f, 21.5f)
                quadTo(17.1f, 21.1f, 18.1f, 20.5f)
                quadTo(19f, 19.8f, 19.7f, 19.2f)
                quadTo(20.4f, 18.5f, 20.9f, 17.7f)
                quadTo(21.5f, 16.9f, 21.9f, 15.8f)
                quadTo(22.3f, 14.8f, 22.4f, 14.2f)
                quadTo(22.6f, 13.5f, 22.6f, 12.1f)
                quadTo(22.6f, 10.6f, 22.4f, 9.8f)
                quadTo(22.2f, 9f, 21.8f, 8f)
                quadTo(21.3f, 7f, 20.8f, 6.3f)
                quadTo(20.3f, 5.5f, 19.7f, 4.9f)
                quadTo(19f, 4.3f, 18.2f, 3.8f)
                quadTo(17.4f, 3.2f, 16.6f, 2.9f)
                quadTo(15.8f, 2.5f, 15f, 2.3f)
                quadTo(14.2f, 2.1f, 13.1f, 2.1f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 18.37f)
                arcTo(7.14f, 7.14f, 0f, true, false, 5.45f, 12.07f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(17.21f, 12.07f)
                arcTo(4.62f, 4.62f, 0f, true, true, 7.97f, 12.07f)
                arcTo(4.62f, 4.62f, 0f, true, true, 17.21f, 12.07f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 18.37f)
                arcTo(7.14f, 7.14f, 0f, true, false, 5.45f, 12.07f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(17.21f, 12.07f)
                arcTo(4.62f, 4.62f, 0f, true, true, 7.97f, 12.07f)
                arcTo(4.62f, 4.62f, 0f, true, true, 17.21f, 12.07f)
                moveTo(3.77f, 11.23f)
                lineTo(7.13f, 11.23f)
                lineTo(5.45f, 12.91f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 11.23f)
                lineTo(7.13f, 11.23f)
                lineTo(5.45f, 12.91f)
                close()
                moveTo(12.59f, 8.71f)
                lineTo(12.59f, 12.07f)
                lineTo(15.11f, 13.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.61f, 8.63f)
                lineTo(10.12f, 8.96f)
                lineTo(9.68f, 9.37f)
                lineTo(9.37f, 9.75f)
                lineTo(9.06f, 10.25f)
                moveTo(8.7f, 11.7f)
                lineTo(8.71f, 11.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.67f, 0.58f)
                quadTo(21.04f, 2.06f, 22.52f, 2.43f)
                quadTo(21.04f, 2.8f, 20.67f, 4.28f)
                quadTo(20.3f, 2.8f, 18.82f, 2.43f)
                quadTo(20.3f, 2.06f, 20.67f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Image: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Image", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 3.6f)
                quadTo(5.4f, 3.6f, 4.8f, 3.7f)
                quadTo(4.2f, 3.8f, 3.8f, 4.1f)
                quadTo(3.4f, 4.3f, 2.9f, 4.7f)
                quadTo(2.5f, 5.2f, 2.2f, 5.6f)
                quadTo(2f, 6.1f, 2f, 12.4f)
                quadTo(2f, 18.7f, 2.1f, 19f)
                quadTo(2.2f, 19.3f, 2.5f, 19.7f)
                quadTo(2.7f, 20f, 3.3f, 20.5f)
                quadTo(3.8f, 20.9f, 4.2f, 21f)
                quadTo(4.6f, 21.2f, 5f, 21.2f)
                quadTo(5.5f, 21.3f, 12.4f, 21.3f)
                quadTo(19.3f, 21.3f, 19.9f, 21.1f)
                quadTo(20.6f, 21f, 21.1f, 20.7f)
                quadTo(21.5f, 20.4f, 22f, 19.8f)
                quadTo(22.4f, 19.2f, 22.6f, 18.8f)
                lineTo(22.8f, 18f)
                lineTo(22.8f, 12.4f)
                quadTo(22.8f, 7.3f, 22.7f, 6.7f)
                quadTo(22.6f, 6.2f, 22.3f, 5.5f)
                quadTo(21.9f, 4.9f, 21.6f, 4.6f)
                quadTo(21.4f, 4.4f, 21f, 4.1f)
                quadTo(20.6f, 3.9f, 19.9f, 3.8f)
                quadTo(19.3f, 3.6f, 12.3f, 3.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 2.8f)
                quadTo(4.8f, 2.8f, 4.2f, 2.9f)
                quadTo(3.7f, 3f, 3.2f, 3.3f)
                quadTo(2.8f, 3.5f, 2.4f, 3.9f)
                quadTo(1.9f, 4.4f, 1.7f, 4.8f)
                quadTo(1.4f, 5.3f, 1.4f, 11.6f)
                quadTo(1.4f, 17.9f, 1.5f, 18.2f)
                quadTo(1.6f, 18.5f, 1.9f, 18.9f)
                lineTo(2.7f, 19.7f)
                quadTo(3.3f, 20.1f, 3.6f, 20.2f)
                quadTo(4f, 20.4f, 4.5f, 20.4f)
                quadTo(5f, 20.5f, 11.8f, 20.5f)
                quadTo(18.7f, 20.5f, 19.4f, 20.3f)
                quadTo(20.1f, 20.2f, 20.5f, 19.9f)
                quadTo(21f, 19.6f, 21.4f, 19f)
                quadTo(21.9f, 18.4f, 22f, 18f)
                quadTo(22.2f, 17.6f, 22.2f, 17.2f)
                quadTo(22.3f, 16.8f, 22.3f, 11.6f)
                quadTo(22.3f, 6.5f, 22.2f, 5.9f)
                quadTo(22.1f, 5.4f, 21.7f, 4.7f)
                quadTo(21.4f, 4.1f, 21.1f, 3.8f)
                quadTo(20.8f, 3.6f, 20.4f, 3.3f)
                quadTo(20f, 3.1f, 19.4f, 3f)
                quadTo(18.7f, 2.8f, 11.8f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.03f, 4.93f)
                lineTo(18.47f, 4.93f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 6.61f)
                lineTo(20.15f, 16.69f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.37f)
                lineTo(5.03f, 18.37f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 16.69f)
                lineTo(3.35f, 6.61f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 4.93f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.4f, 14.8f)
                lineTo(7.55f, 11.65f)
                arcTo(1.18f, 1.18f, 0f, false, true, 9.23f, 11.65f)
                lineTo(14.9f, 17.32f)
                lineTo(4.4f, 17.32f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 4.93f)
                lineTo(18.47f, 4.93f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 6.61f)
                lineTo(20.15f, 16.69f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.37f)
                lineTo(5.03f, 18.37f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 16.69f)
                lineTo(3.35f, 6.61f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 4.93f)
                moveTo(3.35f, 15.85f)
                lineTo(7.55f, 11.65f)
                arcTo(1.18f, 1.18f, 0f, false, true, 9.23f, 11.65f)
                lineTo(15.95f, 18.37f)
                moveTo(15.32f, 9.55f)
                arcTo(1.47f, 1.47f, 0f, true, true, 12.38f, 9.55f)
                arcTo(1.47f, 1.47f, 0f, true, true, 15.32f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.34f, 6.57f)
                lineTo(5.45f, 6.57f)
                lineTo(5.2f, 6.64f)
                lineTo(5.02f, 6.77f)
                moveTo(5f, 8.27f)
                lineTo(5.01f, 8.27f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(21.63f, 0.45f)
                quadTo(21.9f, 1.52f, 22.97f, 1.79f)
                quadTo(21.9f, 2.06f, 21.63f, 3.13f)
                quadTo(21.36f, 2.06f, 20.29f, 1.79f)
                quadTo(21.36f, 1.52f, 21.63f, 0.45f)
                moveTo(1.47f, 21.27f)
                quadTo(1.69f, 22.05f, 2.47f, 22.27f)
                quadTo(1.69f, 22.49f, 1.47f, 23.27f)
                quadTo(1.25f, 22.49f, 0.47f, 22.27f)
                quadTo(1.25f, 22.05f, 1.47f, 21.27f)
            }
        }.build()
    }

    val Info: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Info", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.7f, 4f)
                quadTo(5.9f, 4.6f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.9f, 6.8f)
                quadTo(3.4f, 7.6f, 3f, 8.6f)
                quadTo(2.6f, 9.6f, 2.4f, 10.5f)
                quadTo(2.2f, 11.4f, 2.2f, 12.5f)
                quadTo(2.2f, 13.5f, 2.4f, 14.5f)
                quadTo(2.6f, 15.4f, 3f, 16.4f)
                quadTo(3.4f, 17.4f, 4f, 18.1f)
                quadTo(4.5f, 18.9f, 5.2f, 19.6f)
                quadTo(5.9f, 20.3f, 6.8f, 20.9f)
                quadTo(7.6f, 21.4f, 8.5f, 21.8f)
                quadTo(9.4f, 22.1f, 10.4f, 22.3f)
                quadTo(11.4f, 22.5f, 12.4f, 22.5f)
                quadTo(13.4f, 22.5f, 14.4f, 22.3f)
                quadTo(15.3f, 22.1f, 16.2f, 21.7f)
                quadTo(17.2f, 21.3f, 18f, 20.8f)
                quadTo(18.8f, 20.2f, 19.5f, 19.5f)
                quadTo(20.3f, 18.7f, 20.8f, 17.8f)
                quadTo(21.4f, 17f, 21.7f, 16.1f)
                quadTo(22f, 15.3f, 22.2f, 14.3f)
                quadTo(22.4f, 13.3f, 22.4f, 12.3f)
                quadTo(22.4f, 11.4f, 22.1f, 10.3f)
                quadTo(21.9f, 9.3f, 21.6f, 8.5f)
                quadTo(21.2f, 7.7f, 20.7f, 6.8f)
                quadTo(20.1f, 6f, 19.4f, 5.3f)
                quadTo(18.7f, 4.6f, 17.9f, 4.1f)
                quadTo(17.1f, 3.5f, 16.2f, 3.1f)
                quadTo(15.2f, 2.7f, 14.2f, 2.6f)
                quadTo(13.3f, 2.4f, 12.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.4f, 3.8f, 4.6f, 4.5f)
                quadTo(3.9f, 5.3f, 3.4f, 6f)
                quadTo(2.9f, 6.8f, 2.4f, 7.8f)
                quadTo(2f, 8.8f, 1.9f, 9.7f)
                quadTo(1.7f, 10.6f, 1.7f, 11.7f)
                quadTo(1.7f, 12.7f, 1.9f, 13.7f)
                quadTo(2.1f, 14.6f, 2.5f, 15.6f)
                quadTo(2.9f, 16.6f, 3.4f, 17.3f)
                quadTo(3.9f, 18.1f, 4.6f, 18.8f)
                quadTo(5.4f, 19.5f, 6.2f, 20.1f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.8f, 21.5f)
                quadTo(10.9f, 21.7f, 11.9f, 21.7f)
                quadTo(12.9f, 21.7f, 13.8f, 21.5f)
                quadTo(14.7f, 21.3f, 15.7f, 20.9f)
                quadTo(16.6f, 20.5f, 17.4f, 20f)
                quadTo(18.2f, 19.4f, 19f, 18.7f)
                quadTo(19.7f, 17.9f, 20.3f, 17f)
                quadTo(20.8f, 16.2f, 21.1f, 15.3f)
                quadTo(21.5f, 14.5f, 21.7f, 13.5f)
                quadTo(21.8f, 12.5f, 21.8f, 11.5f)
                quadTo(21.8f, 10.6f, 21.6f, 9.5f)
                quadTo(21.4f, 8.5f, 21f, 7.7f)
                quadTo(20.7f, 6.9f, 20.1f, 6f)
                quadTo(19.6f, 5.2f, 18.9f, 4.5f)
                quadTo(18.2f, 3.8f, 17.4f, 3.3f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.7f, 1.8f)
                quadTo(12.7f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.73f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 3.77f, 11.65f)
                arcTo(7.98f, 7.98f, 0f, true, true, 19.73f, 11.65f)
                moveTo(10.49f, 10.81f)
                lineTo(11.75f, 10.81f)
                lineTo(11.75f, 15.43f)
                moveTo(11.75f, 7.87f)
                lineTo(11.76f, 7.87f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.76f, 5.64f)
                lineTo(9.03f, 5.93f)
                lineTo(8.25f, 6.37f)
                lineTo(7.61f, 6.86f)
                lineTo(7.05f, 7.4f)
                moveTo(6.18f, 8.63f)
                lineTo(6.19f, 8.63f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Languages: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Languages", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(8.6f, 2.2f)
                quadTo(7.3f, 2.2f, 6.9f, 2.5f)
                quadTo(6.5f, 2.8f, 6.1f, 3.3f)
                quadTo(5.7f, 3.9f, 5.5f, 4.1f)
                quadTo(5.3f, 4.2f, 5f, 4.3f)
                quadTo(4.8f, 4.4f, 4f, 4.5f)
                quadTo(3.3f, 4.7f, 2.9f, 4.9f)
                lineTo(2.3f, 5.3f)
                quadTo(2f, 5.6f, 2f, 7.4f)
                quadTo(2f, 9.2f, 2.6f, 9.8f)
                quadTo(3.3f, 10.3f, 3.4f, 10.5f)
                quadTo(3.5f, 10.7f, 3.6f, 11f)
                quadTo(3.7f, 11.3f, 3.6f, 11.7f)
                quadTo(3.4f, 12.2f, 3f, 12.6f)
                quadTo(2.5f, 13.1f, 2.2f, 13.5f)
                quadTo(2f, 13.9f, 2f, 15f)
                quadTo(2f, 16f, 2.2f, 16.4f)
                quadTo(2.4f, 16.7f, 2.9f, 17.1f)
                quadTo(3.4f, 17.6f, 4f, 17.7f)
                quadTo(4.6f, 17.9f, 4.9f, 17.9f)
                quadTo(5.3f, 17.9f, 5.8f, 17.7f)
                quadTo(6.4f, 17.6f, 7.6f, 17.1f)
                quadTo(8.8f, 16.7f, 9.1f, 16.7f)
                quadTo(9.4f, 16.8f, 9.8f, 16.9f)
                quadTo(10.2f, 17.1f, 10.4f, 17.4f)
                quadTo(10.7f, 17.6f, 10.8f, 17.9f)
                quadTo(10.9f, 18.2f, 10.8f, 19f)
                quadTo(10.6f, 19.9f, 10.7f, 20.6f)
                quadTo(10.9f, 21.2f, 11.3f, 21.7f)
                quadTo(11.7f, 22.3f, 12.2f, 22.6f)
                quadTo(12.8f, 22.9f, 13.2f, 22.9f)
                quadTo(13.6f, 23f, 14.1f, 22.9f)
                quadTo(14.6f, 22.8f, 14.9f, 22.6f)
                quadTo(15.3f, 22.4f, 15.7f, 22f)
                quadTo(16.2f, 21.6f, 16.5f, 21.5f)
                quadTo(16.9f, 21.4f, 17.2f, 21.5f)
                quadTo(17.6f, 21.6f, 18.2f, 22f)
                quadTo(18.7f, 22.5f, 19.2f, 22.7f)
                quadTo(19.8f, 22.9f, 20.4f, 22.9f)
                quadTo(21f, 22.9f, 21.5f, 22.6f)
                quadTo(22f, 22.4f, 22.3f, 22.1f)
                quadTo(22.6f, 21.8f, 22.8f, 21.4f)
                quadTo(23f, 21f, 23.1f, 20.1f)
                quadTo(23.1f, 19.2f, 21.2f, 14.6f)
                quadTo(19.3f, 9.9f, 19.1f, 9.7f)
                quadTo(18.9f, 9.4f, 18.6f, 9.2f)
                quadTo(18.3f, 9f, 18f, 8.9f)
                quadTo(17.6f, 8.7f, 17.1f, 8.7f)
                quadTo(16.6f, 8.6f, 16.4f, 8.4f)
                quadTo(16.1f, 8.2f, 15.9f, 8f)
                quadTo(15.7f, 7.7f, 15.7f, 7.2f)
                quadTo(15.6f, 6.6f, 15.4f, 6.3f)
                quadTo(15.3f, 6f, 15.1f, 5.7f)
                quadTo(14.9f, 5.4f, 14.6f, 5.2f)
                quadTo(14.3f, 4.9f, 13.9f, 4.7f)
                quadTo(13.4f, 4.5f, 12.8f, 4.5f)
                quadTo(12.2f, 4.4f, 12f, 4.3f)
                quadTo(11.8f, 4.3f, 11.6f, 4.1f)
                quadTo(11.4f, 3.9f, 11f, 3.4f)
                quadTo(10.6f, 2.8f, 10.2f, 2.5f)
                quadTo(9.8f, 2.2f, 8.6f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 1.4f)
                quadTo(6.7f, 1.4f, 6.3f, 1.7f)
                quadTo(5.9f, 2f, 5.5f, 2.5f)
                quadTo(5.1f, 3.1f, 4.9f, 3.3f)
                quadTo(4.8f, 3.4f, 4.5f, 3.5f)
                quadTo(4.2f, 3.6f, 3.5f, 3.7f)
                quadTo(2.7f, 3.9f, 2.4f, 4.1f)
                quadTo(2f, 4.3f, 1.7f, 4.5f)
                quadTo(1.4f, 4.8f, 1.4f, 6.6f)
                quadTo(1.4f, 8.4f, 2.1f, 9f)
                quadTo(2.7f, 9.5f, 2.9f, 9.7f)
                quadTo(3f, 9.9f, 3.1f, 10.2f)
                quadTo(3.1f, 10.5f, 3f, 10.9f)
                quadTo(2.9f, 11.4f, 2.4f, 11.8f)
                quadTo(1.9f, 12.3f, 1.7f, 12.7f)
                quadTo(1.4f, 13.1f, 1.4f, 14.2f)
                quadTo(1.4f, 15.2f, 1.6f, 15.6f)
                quadTo(1.8f, 15.9f, 2.3f, 16.3f)
                quadTo(2.8f, 16.8f, 3.4f, 16.9f)
                quadTo(4f, 17.1f, 4.4f, 17.1f)
                quadTo(4.7f, 17.1f, 5.3f, 16.9f)
                quadTo(5.8f, 16.8f, 7f, 16.3f)
                quadTo(8.2f, 15.9f, 8.5f, 15.9f)
                quadTo(8.8f, 16f, 9.2f, 16.1f)
                quadTo(9.6f, 16.3f, 9.9f, 16.6f)
                quadTo(10.1f, 16.8f, 10.2f, 17.1f)
                quadTo(10.3f, 17.4f, 10.2f, 18.2f)
                quadTo(10.1f, 19.1f, 10.2f, 19.8f)
                quadTo(10.3f, 20.4f, 10.7f, 20.9f)
                quadTo(11.1f, 21.5f, 11.7f, 21.8f)
                quadTo(12.2f, 22.1f, 12.6f, 22.1f)
                quadTo(13f, 22.2f, 13.5f, 22.1f)
                quadTo(14f, 22f, 14.4f, 21.8f)
                quadTo(14.7f, 21.6f, 15.2f, 21.2f)
                quadTo(15.6f, 20.8f, 16f, 20.7f)
                quadTo(16.3f, 20.6f, 16.7f, 20.7f)
                quadTo(17f, 20.8f, 17.6f, 21.2f)
                quadTo(18.2f, 21.7f, 18.7f, 21.9f)
                quadTo(19.2f, 22.1f, 19.8f, 22.1f)
                quadTo(20.4f, 22.1f, 20.9f, 21.8f)
                quadTo(21.4f, 21.6f, 21.7f, 21.3f)
                quadTo(22f, 21f, 22.3f, 20.6f)
                quadTo(22.5f, 20.2f, 22.5f, 19.3f)
                quadTo(22.6f, 18.4f, 20.7f, 13.8f)
                quadTo(18.8f, 9.1f, 18.6f, 8.9f)
                quadTo(18.3f, 8.6f, 18f, 8.4f)
                quadTo(17.8f, 8.2f, 17.4f, 8.1f)
                quadTo(17f, 7.9f, 16.6f, 7.9f)
                quadTo(16.1f, 7.8f, 15.8f, 7.6f)
                lineTo(15.4f, 7.2f)
                quadTo(15.2f, 6.9f, 15.1f, 6.4f)
                quadTo(15f, 5.8f, 14.9f, 5.5f)
                quadTo(14.8f, 5.2f, 14.5f, 4.9f)
                quadTo(14.3f, 4.6f, 14f, 4.4f)
                quadTo(13.8f, 4.1f, 13.3f, 3.9f)
                quadTo(12.9f, 3.7f, 12.3f, 3.7f)
                quadTo(11.7f, 3.6f, 11.4f, 3.5f)
                quadTo(11.2f, 3.5f, 11f, 3.3f)
                quadTo(10.8f, 3.1f, 10.4f, 2.6f)
                quadTo(10.1f, 2f, 9.7f, 1.7f)
                quadTo(9.3f, 1.4f, 8f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 6.61f)
                lineTo(12.17f, 6.61f)
                moveTo(7.97f, 4.09f)
                lineTo(7.97f, 6.61f)
                moveTo(10.91f, 6.61f)
                curveTo(10.49f, 10.81f, 7.97f, 13.33f, 4.19f, 14.17f)
                moveTo(5.03f, 6.61f)
                curveTo(5.87f, 10.6f, 8.39f, 12.91f, 11.33f, 13.75f)
                moveTo(13.01f, 19.21f)
                lineTo(16.37f, 10.81f)
                lineTo(19.73f, 19.21f)
                moveTo(14.27f, 16.27f)
                lineTo(18.47f, 16.27f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 6.61f)
                lineTo(12.17f, 6.61f)
                moveTo(7.97f, 4.09f)
                lineTo(7.97f, 6.61f)
                moveTo(10.91f, 6.61f)
                curveTo(10.49f, 10.81f, 7.97f, 13.33f, 4.19f, 14.17f)
                moveTo(5.03f, 6.61f)
                curveTo(5.87f, 10.6f, 8.39f, 12.91f, 11.33f, 13.75f)
                moveTo(13.01f, 19.21f)
                lineTo(16.37f, 10.81f)
                lineTo(19.73f, 19.21f)
                moveTo(14.27f, 16.27f)
                lineTo(18.47f, 16.27f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.49f, 6.07f)
                lineTo(3.9f, 6.08f)
                lineTo(3.62f, 6.15f)
                lineTo(3.32f, 6.35f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(15.55f, 0.58f)
                quadTo(15.92f, 2.06f, 17.4f, 2.43f)
                quadTo(15.92f, 2.8f, 15.55f, 4.28f)
                quadTo(15.18f, 2.8f, 13.7f, 2.43f)
                quadTo(15.18f, 2.06f, 15.55f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Leaf: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Leaf", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(18.9f, 3.2f)
                quadTo(18.2f, 3.2f, 16.4f, 3.5f)
                quadTo(14.6f, 3.7f, 13.8f, 4f)
                quadTo(13f, 4.2f, 12.2f, 4.5f)
                quadTo(11.4f, 4.8f, 10.7f, 5.2f)
                quadTo(10f, 5.6f, 9.4f, 6f)
                quadTo(8.8f, 6.4f, 8.2f, 6.9f)
                quadTo(7.7f, 7.4f, 7.2f, 8f)
                quadTo(6.7f, 8.5f, 6.1f, 9.5f)
                quadTo(5.5f, 10.4f, 5.1f, 11.4f)
                quadTo(4.7f, 12.5f, 4.6f, 13.6f)
                quadTo(4.4f, 14.7f, 4.4f, 15.9f)
                quadTo(4.3f, 17.1f, 4.2f, 17.4f)
                quadTo(4.1f, 17.6f, 3.5f, 18.2f)
                quadTo(3f, 18.7f, 2.8f, 19.1f)
                quadTo(2.7f, 19.4f, 2.6f, 19.8f)
                lineTo(2.6f, 20.4f)
                quadTo(2.7f, 20.6f, 2.8f, 20.9f)
                quadTo(3f, 21.2f, 3.2f, 21.4f)
                quadTo(3.4f, 21.7f, 3.8f, 21.9f)
                quadTo(4.2f, 22.1f, 4.7f, 22.1f)
                quadTo(5.2f, 22.1f, 5.6f, 22f)
                quadTo(5.9f, 21.8f, 6.5f, 21.2f)
                quadTo(7.1f, 20.7f, 7.4f, 20.5f)
                quadTo(7.7f, 20.4f, 9.2f, 20.3f)
                quadTo(10.8f, 20.3f, 11.5f, 20.2f)
                lineTo(12.9f, 19.8f)
                quadTo(13.5f, 19.6f, 14.3f, 19.2f)
                quadTo(15f, 18.9f, 15.6f, 18.5f)
                quadTo(16.2f, 18f, 16.8f, 17.6f)
                quadTo(17.3f, 17.1f, 17.8f, 16.5f)
                quadTo(18.3f, 16f, 19.1f, 14.7f)
                quadTo(19.8f, 13.5f, 20.3f, 12.3f)
                quadTo(20.8f, 11f, 21.1f, 9.4f)
                quadTo(21.5f, 7.8f, 21.5f, 6.5f)
                quadTo(21.6f, 5.3f, 21.4f, 4.8f)
                quadTo(21.3f, 4.2f, 20.9f, 3.9f)
                quadTo(20.6f, 3.5f, 20.1f, 3.3f)
                quadTo(19.7f, 3.2f, 18.9f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.4f, 2.4f)
                quadTo(17.6f, 2.4f, 15.8f, 2.7f)
                quadTo(14f, 2.9f, 13.2f, 3.2f)
                quadTo(12.4f, 3.4f, 11.6f, 3.7f)
                quadTo(10.9f, 4f, 10.2f, 4.4f)
                quadTo(9.4f, 4.8f, 8.8f, 5.2f)
                quadTo(8.2f, 5.6f, 7.7f, 6.1f)
                quadTo(7.1f, 6.6f, 6.6f, 7.2f)
                quadTo(6.2f, 7.7f, 5.6f, 8.7f)
                quadTo(5f, 9.6f, 4.6f, 10.6f)
                quadTo(4.2f, 11.7f, 4f, 12.8f)
                quadTo(3.8f, 13.9f, 3.8f, 15.1f)
                quadTo(3.8f, 16.3f, 3.7f, 16.6f)
                quadTo(3.5f, 16.8f, 3f, 17.4f)
                quadTo(2.5f, 17.9f, 2.3f, 18.3f)
                quadTo(2.1f, 18.6f, 2.1f, 19f)
                quadTo(2f, 19.3f, 2.1f, 19.6f)
                quadTo(2.1f, 19.8f, 2.3f, 20.1f)
                quadTo(2.4f, 20.4f, 2.6f, 20.6f)
                quadTo(2.8f, 20.9f, 3.3f, 21.1f)
                quadTo(3.7f, 21.3f, 4.2f, 21.3f)
                quadTo(4.6f, 21.3f, 5f, 21.2f)
                quadTo(5.4f, 21f, 6f, 20.4f)
                quadTo(6.6f, 19.9f, 6.8f, 19.7f)
                quadTo(7.1f, 19.6f, 8.7f, 19.5f)
                quadTo(10.2f, 19.5f, 11f, 19.4f)
                quadTo(11.7f, 19.2f, 12.3f, 19f)
                quadTo(13f, 18.8f, 13.7f, 18.4f)
                quadTo(14.4f, 18.1f, 15.1f, 17.7f)
                quadTo(15.7f, 17.2f, 16.2f, 16.8f)
                quadTo(16.7f, 16.3f, 17.2f, 15.7f)
                quadTo(17.8f, 15.2f, 18.5f, 13.9f)
                quadTo(19.3f, 12.7f, 19.8f, 11.5f)
                quadTo(20.3f, 10.2f, 20.6f, 8.6f)
                quadTo(20.9f, 7f, 21f, 5.7f)
                quadTo(21f, 4.5f, 20.9f, 4f)
                quadTo(20.8f, 3.4f, 20.4f, 3.1f)
                quadTo(20f, 2.7f, 19.6f, 2.5f)
                quadTo(19.1f, 2.4f, 18.4f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(6.29f, 17.11f)
                curveTo(4.61f, 10.39f, 9.65f, 4.51f, 18.89f, 4.51f)
                curveTo(18.89f, 13.75f, 13.01f, 18.79f, 6.29f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.29f, 17.11f)
                curveTo(4.61f, 10.39f, 9.65f, 4.51f, 18.89f, 4.51f)
                curveTo(18.89f, 13.75f, 13.01f, 18.79f, 6.29f, 17.11f)
                moveTo(4.19f, 19.21f)
                curveTo(7.55f, 15.85f, 10.91f, 11.65f, 15.11f, 8.29f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.92f, 7.73f)
                lineTo(10.76f, 8.47f)
                moveTo(9.64f, 9.48f)
                lineTo(9.65f, 9.48f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(2.43f, 0.58f)
                quadTo(2.8f, 2.06f, 4.28f, 2.43f)
                quadTo(2.8f, 2.8f, 2.43f, 4.28f)
                quadTo(2.06f, 2.8f, 0.58f, 2.43f)
                quadTo(2.06f, 2.06f, 2.43f, 0.58f)
                moveTo(22.27f, 21.05f)
                quadTo(22.54f, 22f, 23.49f, 22.27f)
                quadTo(22.54f, 22.54f, 22.27f, 23.49f)
                quadTo(22f, 22.54f, 21.05f, 22.27f)
                quadTo(22f, 22f, 22.27f, 21.05f)
            }
        }.build()
    }

    val Link: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Link", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(16.7f, 2.3f)
                quadTo(15.8f, 2.3f, 15f, 2.6f)
                quadTo(14.2f, 2.8f, 13.4f, 3.3f)
                quadTo(12.6f, 3.8f, 11.6f, 4.9f)
                quadTo(10.6f, 5.9f, 10.1f, 6.8f)
                quadTo(9.6f, 7.7f, 8.8f, 8.1f)
                quadTo(8f, 8.6f, 7.6f, 8.9f)
                quadTo(7.2f, 9.2f, 5.4f, 11f)
                quadTo(3.6f, 12.8f, 3.2f, 13.5f)
                quadTo(2.8f, 14.1f, 2.5f, 14.6f)
                quadTo(2.3f, 15.2f, 2.2f, 15.7f)
                quadTo(2.1f, 16.2f, 2.1f, 16.8f)
                quadTo(2.1f, 17.4f, 2.3f, 18f)
                quadTo(2.4f, 18.5f, 2.6f, 19f)
                quadTo(2.8f, 19.5f, 3.1f, 20f)
                quadTo(3.4f, 20.5f, 3.8f, 20.9f)
                quadTo(4.2f, 21.3f, 4.7f, 21.6f)
                quadTo(5.1f, 21.9f, 5.8f, 22.2f)
                quadTo(6.5f, 22.4f, 7.4f, 22.5f)
                quadTo(8.3f, 22.6f, 9.2f, 22.5f)
                quadTo(10f, 22.3f, 10.6f, 22f)
                quadTo(11.2f, 21.7f, 11.6f, 21.4f)
                quadTo(12.1f, 21f, 13f, 20.1f)
                quadTo(13.9f, 19.1f, 14.4f, 18.2f)
                quadTo(15f, 17.2f, 15.8f, 16.8f)
                quadTo(16.6f, 16.3f, 17f, 16f)
                quadTo(17.4f, 15.7f, 19.2f, 13.9f)
                quadTo(21f, 12.1f, 21.3f, 11.6f)
                quadTo(21.7f, 11.1f, 22f, 10.3f)
                quadTo(22.3f, 9.5f, 22.4f, 8.8f)
                quadTo(22.5f, 8.1f, 22.4f, 7.3f)
                quadTo(22.3f, 6.5f, 21.9f, 5.7f)
                quadTo(21.6f, 5f, 21f, 4.3f)
                quadTo(20.5f, 3.7f, 19.9f, 3.3f)
                quadTo(19.2f, 2.9f, 18.4f, 2.6f)
                quadTo(17.5f, 2.3f, 16.7f, 2.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.1f, 1.5f)
                quadTo(15.3f, 1.5f, 14.4f, 1.8f)
                quadTo(13.6f, 2f, 12.8f, 2.5f)
                quadTo(12f, 3f, 11f, 4.1f)
                quadTo(10f, 5.1f, 9.5f, 6f)
                quadTo(9.1f, 6.9f, 8.3f, 7.3f)
                quadTo(7.4f, 7.8f, 7f, 8.1f)
                quadTo(6.6f, 8.4f, 4.8f, 10.2f)
                quadTo(3f, 12f, 2.6f, 12.7f)
                quadTo(2.2f, 13.3f, 2f, 13.8f)
                quadTo(1.8f, 14.4f, 1.7f, 14.9f)
                quadTo(1.6f, 15.4f, 1.6f, 16f)
                quadTo(1.6f, 16.6f, 1.7f, 17.2f)
                quadTo(1.8f, 17.7f, 2f, 18.2f)
                quadTo(2.2f, 18.7f, 2.6f, 19.2f)
                quadTo(2.9f, 19.7f, 3.3f, 20.1f)
                quadTo(3.7f, 20.5f, 4.1f, 20.8f)
                quadTo(4.6f, 21.1f, 5.2f, 21.4f)
                quadTo(5.9f, 21.6f, 6.8f, 21.7f)
                quadTo(7.8f, 21.8f, 8.6f, 21.7f)
                quadTo(9.4f, 21.5f, 10f, 21.2f)
                quadTo(10.6f, 20.9f, 11.1f, 20.6f)
                quadTo(11.5f, 20.2f, 12.5f, 19.3f)
                quadTo(13.4f, 18.3f, 13.9f, 17.4f)
                quadTo(14.4f, 16.4f, 15.2f, 16f)
                quadTo(16.1f, 15.5f, 16.4f, 15.2f)
                quadTo(16.8f, 14.9f, 18.6f, 13.1f)
                quadTo(20.4f, 11.3f, 20.8f, 10.8f)
                quadTo(21.1f, 10.3f, 21.5f, 9.5f)
                quadTo(21.8f, 8.7f, 21.9f, 8f)
                quadTo(21.9f, 7.3f, 21.8f, 6.5f)
                quadTo(21.7f, 5.7f, 21.4f, 4.9f)
                quadTo(21f, 4.2f, 20.5f, 3.5f)
                quadTo(19.9f, 2.9f, 19.3f, 2.5f)
                quadTo(18.7f, 2.1f, 17.8f, 1.8f)
                quadTo(17f, 1.5f, 16.1f, 1.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.15f, 16.4f)
                lineTo(9.52f, 18.03f)
                arcTo(2.94f, 2.94f, 0f, false, true, 5.37f, 13.88f)
                lineTo(8.63f, 10.61f)
                arcTo(2.94f, 2.94f, 0f, false, true, 13.12f, 11f)
                moveTo(12.35f, 6.9f)
                lineTo(13.98f, 5.27f)
                arcTo(2.94f, 2.94f, 0f, false, true, 18.13f, 9.42f)
                lineTo(14.87f, 12.69f)
                arcTo(2.94f, 2.94f, 0f, false, true, 10.38f, 12.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.15f, 16.4f)
                lineTo(9.52f, 18.03f)
                arcTo(2.94f, 2.94f, 0f, false, true, 5.37f, 13.88f)
                lineTo(8.63f, 10.61f)
                arcTo(2.94f, 2.94f, 0f, false, true, 13.12f, 11f)
                moveTo(12.35f, 6.9f)
                lineTo(13.98f, 5.27f)
                arcTo(2.94f, 2.94f, 0f, false, true, 18.13f, 9.42f)
                lineTo(14.87f, 12.69f)
                arcTo(2.94f, 2.94f, 0f, false, true, 10.38f, 12.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.65f, 4.17f)
                lineTo(13.89f, 4.63f)
                lineTo(12.89f, 5.59f)
                moveTo(12.03f, 6.44f)
                lineTo(12.04f, 6.44f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(21.95f, 0.6f)
                quadTo(22.25f, 1.81f, 23.46f, 2.11f)
                quadTo(22.25f, 2.41f, 21.95f, 3.62f)
                quadTo(21.65f, 2.41f, 20.44f, 2.11f)
                quadTo(21.65f, 1.81f, 21.95f, 0.6f)
                moveTo(1.47f, 21.27f)
                quadTo(1.69f, 22.05f, 2.47f, 22.27f)
                quadTo(1.69f, 22.49f, 1.47f, 23.27f)
                quadTo(1.25f, 22.49f, 0.47f, 22.27f)
                quadTo(1.25f, 22.05f, 1.47f, 21.27f)
            }
        }.build()
    }

    val ListMusic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ListMusic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(17.3f, 2.9f)
                quadTo(16.6f, 2.8f, 16f, 3f)
                quadTo(15.4f, 3.2f, 14.9f, 3.7f)
                quadTo(14.3f, 4.2f, 14f, 4.3f)
                quadTo(13.7f, 4.4f, 9f, 4.5f)
                quadTo(4.4f, 4.5f, 3.9f, 4.6f)
                quadTo(3.4f, 4.8f, 2.9f, 5.2f)
                quadTo(2.5f, 5.5f, 2.2f, 6f)
                quadTo(2f, 6.4f, 2f, 7.4f)
                quadTo(2f, 8.5f, 2.2f, 8.9f)
                quadTo(2.5f, 9.4f, 2.5f, 9.6f)
                quadTo(2.6f, 9.9f, 2.5f, 10.2f)
                quadTo(2.5f, 10.4f, 2.2f, 10.9f)
                quadTo(2f, 11.4f, 2f, 12.3f)
                lineTo(2f, 13.3f)
                quadTo(2f, 13.5f, 2.2f, 14f)
                quadTo(2.5f, 14.5f, 2.5f, 14.8f)
                quadTo(2.6f, 15f, 2.3f, 15.8f)
                quadTo(2f, 16.5f, 2f, 17.4f)
                lineTo(2f, 18.4f)
                quadTo(2f, 18.6f, 2.1f, 18.8f)
                quadTo(2.2f, 19f, 2.6f, 19.4f)
                quadTo(2.9f, 19.8f, 3.3f, 20f)
                quadTo(3.8f, 20.3f, 4.2f, 20.4f)
                lineTo(7.1f, 20.4f)
                quadTo(9.5f, 20.4f, 10.4f, 20.2f)
                quadTo(11.4f, 20f, 11.6f, 20.1f)
                quadTo(11.9f, 20.2f, 12.6f, 20.6f)
                quadTo(13.4f, 21.1f, 13.8f, 21.2f)
                quadTo(14.3f, 21.3f, 14.7f, 21.3f)
                quadTo(15.1f, 21.3f, 15.6f, 21.2f)
                quadTo(16f, 21.2f, 16.5f, 20.9f)
                quadTo(17f, 20.7f, 18.1f, 19.8f)
                quadTo(19.2f, 19f, 19.4f, 18.6f)
                quadTo(19.6f, 18.3f, 19.7f, 17.9f)
                quadTo(19.8f, 17.5f, 19.9f, 16f)
                lineTo(19.9f, 14.3f)
                quadTo(20f, 14.1f, 20.2f, 13.8f)
                quadTo(20.5f, 13.5f, 21.2f, 13.1f)
                quadTo(21.9f, 12.8f, 22.3f, 12.4f)
                quadTo(22.8f, 11.9f, 22.9f, 11.5f)
                quadTo(23.1f, 11.1f, 23.1f, 10.2f)
                quadTo(23.1f, 9.2f, 22.9f, 8.5f)
                quadTo(22.7f, 7.8f, 22.4f, 7.4f)
                quadTo(22.1f, 6.9f, 21.6f, 6.4f)
                quadTo(21.2f, 5.8f, 20.5f, 5.2f)
                quadTo(19.8f, 4.7f, 19.4f, 4.2f)
                quadTo(19f, 3.7f, 18.5f, 3.3f)
                quadTo(17.9f, 3f, 17.3f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.7f, 2.1f)
                quadTo(16.1f, 2f, 15.5f, 2.2f)
                quadTo(14.9f, 2.4f, 14.3f, 2.9f)
                quadTo(13.8f, 3.4f, 13.4f, 3.5f)
                quadTo(13.1f, 3.6f, 8.5f, 3.7f)
                quadTo(3.8f, 3.7f, 3.3f, 3.8f)
                quadTo(2.8f, 4f, 2.4f, 4.4f)
                quadTo(1.9f, 4.7f, 1.7f, 5.2f)
                quadTo(1.4f, 5.6f, 1.4f, 6.6f)
                quadTo(1.4f, 7.7f, 1.7f, 8.1f)
                quadTo(1.9f, 8.6f, 2f, 8.8f)
                lineTo(2f, 9.4f)
                quadTo(2f, 9.6f, 1.7f, 10.1f)
                quadTo(1.4f, 10.6f, 1.4f, 11.5f)
                lineTo(1.4f, 12.5f)
                quadTo(1.4f, 12.7f, 1.7f, 13.2f)
                quadTo(2f, 13.7f, 2f, 14f)
                quadTo(2f, 14.2f, 1.7f, 15f)
                quadTo(1.4f, 15.7f, 1.4f, 16.6f)
                lineTo(1.4f, 17.6f)
                quadTo(1.4f, 17.8f, 1.6f, 18f)
                quadTo(1.7f, 18.2f, 2f, 18.6f)
                quadTo(2.3f, 19f, 2.8f, 19.2f)
                quadTo(3.2f, 19.5f, 3.6f, 19.6f)
                lineTo(6.5f, 19.6f)
                quadTo(9f, 19.6f, 9.9f, 19.4f)
                quadTo(10.8f, 19.2f, 11.1f, 19.3f)
                quadTo(11.4f, 19.4f, 12.1f, 19.8f)
                quadTo(12.8f, 20.3f, 13.3f, 20.4f)
                quadTo(13.8f, 20.5f, 14.2f, 20.5f)
                quadTo(14.6f, 20.5f, 15f, 20.4f)
                quadTo(15.4f, 20.4f, 16f, 20.1f)
                quadTo(16.5f, 19.9f, 17.6f, 19f)
                quadTo(18.6f, 18.2f, 18.8f, 17.8f)
                quadTo(19f, 17.5f, 19.2f, 17.1f)
                quadTo(19.3f, 16.7f, 19.3f, 15.2f)
                quadTo(19.3f, 13.8f, 19.4f, 13.5f)
                quadTo(19.4f, 13.3f, 19.7f, 13f)
                quadTo(19.9f, 12.7f, 20.6f, 12.3f)
                quadTo(21.4f, 12f, 21.8f, 11.6f)
                quadTo(22.2f, 11.1f, 22.4f, 10.7f)
                quadTo(22.6f, 10.3f, 22.6f, 9.4f)
                quadTo(22.6f, 8.4f, 22.3f, 7.7f)
                quadTo(22.1f, 7f, 21.8f, 6.6f)
                quadTo(21.5f, 6.1f, 21.1f, 5.6f)
                quadTo(20.6f, 5f, 19.9f, 4.4f)
                quadTo(19.2f, 3.9f, 18.8f, 3.4f)
                quadTo(18.5f, 2.9f, 17.9f, 2.5f)
                quadTo(17.4f, 2.2f, 16.7f, 2.1f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 6.61f)
                lineTo(12.59f, 6.61f)
                moveTo(4.19f, 11.65f)
                lineTo(12.17f, 11.65f)
                moveTo(4.19f, 16.69f)
                lineTo(8.81f, 16.69f)
                moveTo(16.37f, 16.27f)
                lineTo(16.37f, 4.93f)
                curveTo(17f, 6.61f, 19.73f, 7.03f, 19.73f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 6.61f)
                lineTo(12.59f, 6.61f)
                moveTo(4.19f, 11.65f)
                lineTo(12.17f, 11.65f)
                moveTo(4.19f, 16.69f)
                lineTo(8.81f, 16.69f)
                moveTo(16.37f, 16.27f)
                lineTo(16.37f, 4.93f)
                curveTo(17f, 6.61f, 19.73f, 7.03f, 19.73f, 9.55f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(16.37f, 16.27f)
                arcTo(2.1f, 2.1f, 0f, true, true, 12.17f, 16.27f)
                arcTo(2.1f, 2.1f, 0f, true, true, 16.37f, 16.27f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.37f, 16.27f)
                arcTo(2.1f, 2.1f, 0f, true, true, 12.17f, 16.27f)
                arcTo(2.1f, 2.1f, 0f, true, true, 16.37f, 16.27f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(21.31f, 0.58f)
                quadTo(21.68f, 2.06f, 23.16f, 2.43f)
                quadTo(21.68f, 2.8f, 21.31f, 4.28f)
                quadTo(20.94f, 2.8f, 19.46f, 2.43f)
                quadTo(20.94f, 2.06f, 21.31f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ListPlus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ListPlus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.1f, 4.5f)
                quadTo(4.2f, 4.6f, 3.8f, 4.7f)
                quadTo(3.4f, 4.8f, 3.1f, 5.1f)
                quadTo(2.8f, 5.3f, 2.5f, 5.6f)
                lineTo(2.1f, 6.2f)
                quadTo(2f, 6.6f, 2f, 7.4f)
                quadTo(2f, 8.3f, 2.3f, 8.9f)
                quadTo(2.5f, 9.4f, 2.6f, 9.7f)
                lineTo(2.6f, 10.2f)
                quadTo(2.5f, 10.5f, 2.3f, 11f)
                quadTo(2f, 11.6f, 2f, 12.4f)
                quadTo(2f, 13.3f, 2.3f, 13.9f)
                quadTo(2.5f, 14.5f, 2.6f, 14.7f)
                lineTo(2.6f, 15.2f)
                quadTo(2.5f, 15.5f, 2.3f, 16f)
                quadTo(2f, 16.6f, 2f, 17.4f)
                quadTo(2f, 18.3f, 2.2f, 18.7f)
                quadTo(2.4f, 19.1f, 2.7f, 19.4f)
                lineTo(3.3f, 20f)
                quadTo(3.7f, 20.2f, 4.1f, 20.3f)
                quadTo(4.6f, 20.4f, 8.5f, 20.4f)
                quadTo(12.4f, 20.4f, 13f, 20.7f)
                quadTo(13.6f, 21f, 14f, 21.7f)
                quadTo(14.5f, 22.3f, 14.8f, 22.7f)
                quadTo(15.2f, 23f, 15.6f, 23.2f)
                quadTo(15.9f, 23.4f, 16.4f, 23.4f)
                lineTo(17.8f, 23.4f)
                quadTo(18.7f, 23.4f, 19f, 23.2f)
                quadTo(19.3f, 23.1f, 19.7f, 22.7f)
                quadTo(20.1f, 22.3f, 20.5f, 21.7f)
                quadTo(21f, 21.1f, 21.5f, 20.7f)
                quadTo(22.1f, 20.4f, 22.4f, 20.1f)
                quadTo(22.7f, 19.7f, 22.9f, 19.4f)
                quadTo(23.1f, 19f, 23.1f, 17.4f)
                quadTo(23.1f, 15.8f, 22.7f, 15.3f)
                quadTo(22.3f, 14.7f, 21.6f, 14.2f)
                quadTo(20.8f, 13.7f, 20.4f, 13f)
                quadTo(19.9f, 12.2f, 19.8f, 12f)
                lineTo(19.8f, 11.4f)
                quadTo(19.8f, 11.2f, 19.9f, 11f)
                quadTo(20.1f, 10.7f, 20.9f, 10.2f)
                quadTo(21.8f, 9.6f, 22.1f, 9.3f)
                lineTo(22.5f, 8.7f)
                quadTo(22.6f, 8.3f, 22.7f, 7.8f)
                lineTo(22.7f, 7f)
                quadTo(22.6f, 6.6f, 22.4f, 6.2f)
                quadTo(22.2f, 5.8f, 21.9f, 5.5f)
                quadTo(21.7f, 5.2f, 21.2f, 4.9f)
                quadTo(20.8f, 4.7f, 20.4f, 4.6f)
                quadTo(19.9f, 4.5f, 12.1f, 4.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.5f, 3.7f)
                quadTo(3.7f, 3.8f, 3.3f, 3.9f)
                quadTo(2.9f, 4f, 2.6f, 4.3f)
                quadTo(2.3f, 4.5f, 2f, 4.8f)
                quadTo(1.7f, 5.1f, 1.6f, 5.4f)
                quadTo(1.4f, 5.8f, 1.4f, 6.6f)
                quadTo(1.4f, 7.5f, 1.7f, 8.1f)
                quadTo(2f, 8.6f, 2f, 8.9f)
                quadTo(2.1f, 9.1f, 2f, 9.4f)
                quadTo(2f, 9.7f, 1.7f, 10.2f)
                quadTo(1.4f, 10.8f, 1.4f, 11.6f)
                quadTo(1.4f, 12.5f, 1.7f, 13.1f)
                quadTo(2f, 13.7f, 2f, 13.9f)
                quadTo(2.1f, 14.2f, 2f, 14.4f)
                quadTo(2f, 14.7f, 1.7f, 15.2f)
                quadTo(1.4f, 15.8f, 1.4f, 16.6f)
                quadTo(1.4f, 17.5f, 1.6f, 17.9f)
                quadTo(1.8f, 18.3f, 2.1f, 18.6f)
                quadTo(2.4f, 18.9f, 2.8f, 19.2f)
                quadTo(3.1f, 19.4f, 3.6f, 19.5f)
                quadTo(4f, 19.6f, 7.9f, 19.6f)
                quadTo(11.8f, 19.6f, 12.4f, 19.9f)
                quadTo(13f, 20.2f, 13.5f, 20.9f)
                quadTo(13.9f, 21.5f, 14.3f, 21.9f)
                quadTo(14.6f, 22.2f, 15f, 22.4f)
                quadTo(15.4f, 22.6f, 15.8f, 22.6f)
                lineTo(17.2f, 22.6f)
                quadTo(18.2f, 22.6f, 18.4f, 22.4f)
                quadTo(18.7f, 22.3f, 19.2f, 21.9f)
                quadTo(19.6f, 21.5f, 20f, 20.9f)
                quadTo(20.4f, 20.3f, 21f, 19.9f)
                quadTo(21.5f, 19.6f, 21.8f, 19.3f)
                quadTo(22.2f, 18.9f, 22.4f, 18.6f)
                quadTo(22.6f, 18.2f, 22.6f, 16.6f)
                quadTo(22.6f, 15f, 22.2f, 14.5f)
                quadTo(21.8f, 13.9f, 21f, 13.4f)
                quadTo(20.3f, 12.9f, 19.8f, 12.2f)
                lineTo(19.3f, 11.2f)
                quadTo(19.2f, 10.9f, 19.2f, 10.6f)
                lineTo(19.4f, 10.2f)
                quadTo(19.5f, 9.9f, 20.4f, 9.4f)
                quadTo(21.3f, 8.8f, 21.5f, 8.5f)
                quadTo(21.8f, 8.2f, 21.9f, 7.9f)
                quadTo(22.1f, 7.5f, 22.1f, 7f)
                quadTo(22.2f, 6.6f, 22.1f, 6.2f)
                quadTo(22.1f, 5.8f, 21.9f, 5.4f)
                quadTo(21.7f, 5f, 21.4f, 4.7f)
                quadTo(21.1f, 4.4f, 20.7f, 4.1f)
                quadTo(20.2f, 3.9f, 19.8f, 3.8f)
                quadTo(19.4f, 3.7f, 11.5f, 3.7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.25f, 6.65f)
                lineTo(19.25f, 6.65f)
                moveTo(4.25f, 11.65f)
                lineTo(14.25f, 11.65f)
                moveTo(4.25f, 16.65f)
                lineTo(10.92f, 16.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.25f, 6.65f)
                lineTo(19.25f, 6.65f)
                moveTo(4.25f, 11.65f)
                lineTo(14.25f, 11.65f)
                moveTo(4.25f, 16.65f)
                lineTo(10.92f, 16.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.95f, 6.11f)
                lineTo(4.37f, 6.12f)
                lineTo(4.09f, 6.19f)
                lineTo(3.8f, 6.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.75f, 14.15f)
                lineTo(16.75f, 19.15f)
                moveTo(14.25f, 16.65f)
                lineTo(19.25f, 16.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.75f, 14.15f)
                lineTo(16.75f, 19.15f)
                moveTo(14.25f, 16.65f)
                lineTo(19.25f, 16.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.75f, 14.15f)
                lineTo(16.75f, 19.15f)
                moveTo(14.25f, 16.65f)
                lineTo(19.25f, 16.65f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.63f, 0.45f)
                quadTo(21.96f, 1.78f, 23.29f, 2.11f)
                quadTo(21.96f, 2.44f, 21.63f, 3.77f)
                quadTo(21.3f, 2.44f, 19.97f, 2.11f)
                quadTo(21.3f, 1.78f, 21.63f, 0.45f)
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val Lock: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Lock", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(6.71f, 10.81f)
                lineTo(16.79f, 10.81f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 12.49f)
                lineTo(18.47f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 16.79f, 19.21f)
                lineTo(6.71f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 17.53f)
                lineTo(5.03f, 12.49f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.71f, 10.81f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.2f)
                quadTo(10.4f, 2.2f, 10f, 2.4f)
                quadTo(9.5f, 2.5f, 9f, 2.8f)
                quadTo(8.6f, 3.1f, 8f, 3.5f)
                quadTo(7.5f, 3.9f, 7.2f, 4.4f)
                quadTo(6.8f, 4.8f, 6.6f, 5.2f)
                quadTo(6.3f, 5.6f, 6.1f, 6.2f)
                quadTo(5.9f, 6.7f, 5.7f, 8.2f)
                quadTo(5.5f, 9.6f, 4.8f, 10.3f)
                lineTo(3.9f, 11.5f)
                quadTo(3.7f, 11.9f, 3.6f, 12.5f)
                quadTo(3.4f, 13f, 3.4f, 15.7f)
                quadTo(3.4f, 18.4f, 3.6f, 19.1f)
                quadTo(3.7f, 19.8f, 4f, 20.3f)
                quadTo(4.2f, 20.7f, 4.6f, 21.1f)
                quadTo(5f, 21.4f, 5.5f, 21.7f)
                quadTo(5.9f, 21.9f, 6.4f, 22f)
                quadTo(6.8f, 22.1f, 12.1f, 22.1f)
                quadTo(17.4f, 22.2f, 18.2f, 22f)
                quadTo(19f, 21.8f, 19.6f, 21.3f)
                quadTo(20.2f, 20.9f, 20.4f, 20.5f)
                quadTo(20.7f, 20.2f, 20.9f, 19.7f)
                quadTo(21f, 19.3f, 21.1f, 18.8f)
                quadTo(21.2f, 18.3f, 21.2f, 15.7f)
                quadTo(21.2f, 13.1f, 21.1f, 12.7f)
                quadTo(21f, 12.2f, 20.9f, 11.9f)
                quadTo(20.7f, 11.5f, 20.4f, 11.1f)
                quadTo(20.2f, 10.7f, 19.8f, 10.3f)
                quadTo(19.4f, 10f, 19.3f, 9.8f)
                quadTo(19.1f, 9.5f, 19f, 8.4f)
                quadTo(18.9f, 7.3f, 18.7f, 6.6f)
                quadTo(18.5f, 6f, 18.2f, 5.5f)
                quadTo(18f, 5f, 17.5f, 4.5f)
                quadTo(17.1f, 3.9f, 16.6f, 3.6f)
                quadTo(16.2f, 3.2f, 15.6f, 2.9f)
                quadTo(15f, 2.5f, 14.6f, 2.4f)
                quadTo(14.2f, 2.2f, 12.3f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.4f)
                quadTo(9.8f, 1.4f, 9.4f, 1.6f)
                quadTo(9f, 1.7f, 8.5f, 2f)
                quadTo(8f, 2.3f, 7.5f, 2.7f)
                quadTo(7f, 3.1f, 6.6f, 3.6f)
                quadTo(6.2f, 4f, 6f, 4.4f)
                lineTo(5.5f, 5.4f)
                quadTo(5.3f, 5.9f, 5.1f, 7.4f)
                quadTo(4.9f, 8.8f, 4.3f, 9.5f)
                quadTo(3.6f, 10.3f, 3.4f, 10.7f)
                quadTo(3.1f, 11.1f, 3f, 11.7f)
                quadTo(2.9f, 12.2f, 2.9f, 14.9f)
                quadTo(2.9f, 17.6f, 3f, 18.3f)
                quadTo(3.2f, 19f, 3.4f, 19.5f)
                quadTo(3.7f, 19.9f, 4.1f, 20.3f)
                lineTo(4.9f, 20.9f)
                quadTo(5.4f, 21.1f, 5.8f, 21.2f)
                quadTo(6.2f, 21.3f, 11.6f, 21.3f)
                quadTo(16.9f, 21.4f, 17.6f, 21.2f)
                quadTo(18.4f, 21f, 19f, 20.5f)
                quadTo(19.6f, 20.1f, 19.9f, 19.7f)
                quadTo(20.2f, 19.4f, 20.3f, 18.9f)
                quadTo(20.5f, 18.5f, 20.6f, 18f)
                lineTo(20.6f, 14.9f)
                quadTo(20.6f, 12.3f, 20.5f, 11.9f)
                quadTo(20.5f, 11.4f, 20.3f, 11.1f)
                quadTo(20.2f, 10.7f, 19.9f, 10.3f)
                quadTo(19.6f, 9.9f, 19.2f, 9.5f)
                quadTo(18.8f, 9.2f, 18.7f, 9f)
                quadTo(18.6f, 8.7f, 18.4f, 7.6f)
                quadTo(18.3f, 6.5f, 18.1f, 5.8f)
                quadTo(17.9f, 5.2f, 17.7f, 4.7f)
                quadTo(17.4f, 4.2f, 17f, 3.7f)
                quadTo(16.5f, 3.1f, 16.1f, 2.8f)
                quadTo(15.7f, 2.4f, 15.1f, 2.1f)
                quadTo(14.5f, 1.7f, 14.1f, 1.6f)
                quadTo(13.7f, 1.4f, 11.8f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 10.81f)
                lineTo(7.97f, 7.87f)
                arcTo(3.78f, 3.78f, 0f, false, true, 15.53f, 7.87f)
                lineTo(15.53f, 10.81f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 10.81f)
                lineTo(7.97f, 7.87f)
                arcTo(3.78f, 3.78f, 0f, false, true, 15.53f, 7.87f)
                lineTo(15.53f, 10.81f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 10.81f)
                lineTo(16.79f, 10.81f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 12.49f)
                lineTo(18.47f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 16.79f, 19.21f)
                lineTo(6.71f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 17.53f)
                lineTo(5.03f, 12.49f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.71f, 10.81f)
                moveTo(11.75f, 14.17f)
                lineTo(11.75f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.12f, 12.45f)
                lineTo(9.95f, 12.48f)
                lineTo(9.69f, 12.58f)
                lineTo(9.21f, 12.9f)
                lineTo(8.85f, 13.07f)
                lineTo(8.09f, 13.24f)
                moveTo(6.68f, 12.97f)
                lineTo(6.69f, 12.97f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(19.07f, 0.58f)
                quadTo(19.44f, 2.06f, 20.92f, 2.43f)
                quadTo(19.44f, 2.8f, 19.07f, 4.28f)
                quadTo(18.7f, 2.8f, 17.22f, 2.43f)
                quadTo(18.7f, 2.06f, 19.07f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Mail: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Mail", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12f, 4f)
                quadTo(5.3f, 4.1f, 4.6f, 4.3f)
                quadTo(4f, 4.6f, 3.6f, 4.9f)
                quadTo(3.2f, 5.2f, 2.8f, 5.8f)
                quadTo(2.5f, 6.3f, 2.3f, 6.8f)
                quadTo(2.2f, 7.4f, 2.2f, 12.4f)
                quadTo(2.2f, 17.4f, 2.4f, 18.2f)
                quadTo(2.6f, 18.9f, 3f, 19.4f)
                quadTo(3.4f, 19.9f, 4f, 20.3f)
                quadTo(4.6f, 20.6f, 5.2f, 20.8f)
                quadTo(5.8f, 20.9f, 12.2f, 20.9f)
                quadTo(18.6f, 20.9f, 19.3f, 20.8f)
                quadTo(20.1f, 20.6f, 20.7f, 20.2f)
                quadTo(21.3f, 19.8f, 21.7f, 19.2f)
                quadTo(22.1f, 18.7f, 22.2f, 18f)
                quadTo(22.4f, 17.3f, 22.4f, 12.6f)
                quadTo(22.4f, 7.9f, 22.3f, 7.2f)
                quadTo(22.2f, 6.4f, 22f, 6f)
                quadTo(21.8f, 5.7f, 21.5f, 5.4f)
                quadTo(21.3f, 5.1f, 20.8f, 4.7f)
                lineTo(19.8f, 4.2f)
                quadTo(19.4f, 4.1f, 19.1f, 4f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.4f, 3.2f)
                quadTo(4.7f, 3.3f, 4.1f, 3.5f)
                quadTo(3.5f, 3.8f, 3.1f, 4.1f)
                quadTo(2.6f, 4.4f, 2.3f, 5f)
                quadTo(1.9f, 5.5f, 1.8f, 6f)
                quadTo(1.7f, 6.6f, 1.6f, 11.6f)
                quadTo(1.6f, 16.6f, 1.9f, 17.4f)
                quadTo(2.1f, 18.1f, 2.5f, 18.6f)
                quadTo(2.9f, 19.1f, 3.4f, 19.5f)
                quadTo(4f, 19.8f, 4.6f, 20f)
                quadTo(5.3f, 20.1f, 11.6f, 20.1f)
                quadTo(18f, 20.1f, 18.8f, 20f)
                quadTo(19.5f, 19.8f, 20.1f, 19.4f)
                quadTo(20.8f, 19f, 21.1f, 18.4f)
                quadTo(21.5f, 17.9f, 21.7f, 17.2f)
                quadTo(21.9f, 16.5f, 21.9f, 11.8f)
                quadTo(21.9f, 7.1f, 21.7f, 6.4f)
                quadTo(21.6f, 5.6f, 21.4f, 5.2f)
                lineTo(21f, 4.6f)
                quadTo(20.7f, 4.3f, 20.2f, 3.9f)
                quadTo(19.7f, 3.6f, 19.3f, 3.4f)
                lineTo(18.5f, 3.2f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.45f, 5.35f)
                lineTo(18.05f, 5.35f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.73f, 7.03f)
                lineTo(19.73f, 16.27f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.05f, 17.95f)
                lineTo(5.45f, 17.95f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.77f, 16.27f)
                lineTo(3.77f, 7.03f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.45f, 5.35f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 5.35f)
                lineTo(18.05f, 5.35f)
                arcTo(1.68f, 1.68f, 0f, false, true, 19.73f, 7.03f)
                lineTo(19.73f, 16.27f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.05f, 17.95f)
                lineTo(5.45f, 17.95f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.77f, 16.27f)
                lineTo(3.77f, 7.03f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.45f, 5.35f)
                moveTo(3.77f, 7.45f)
                lineTo(11.75f, 12.91f)
                lineTo(19.73f, 7.45f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.68f, 6.99f)
                lineTo(6.2f, 7.01f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.63f, 0.45f)
                quadTo(21.96f, 1.78f, 23.29f, 2.11f)
                quadTo(21.96f, 2.44f, 21.63f, 3.77f)
                quadTo(21.3f, 2.44f, 19.97f, 2.11f)
                quadTo(21.3f, 1.78f, 21.63f, 0.45f)
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val MessageCircle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:MessageCircle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.4f)
                quadTo(11.6f, 2.4f, 10.9f, 2.5f)
                quadTo(10.2f, 2.6f, 9.6f, 2.8f)
                quadTo(9f, 3f, 8.6f, 3.3f)
                quadTo(8.1f, 3.5f, 7.4f, 3.9f)
                quadTo(6.8f, 4.3f, 6.3f, 4.8f)
                lineTo(5.4f, 5.7f)
                lineTo(4.6f, 6.7f)
                quadTo(4.3f, 7.2f, 4f, 7.8f)
                quadTo(3.7f, 8.5f, 3.4f, 9.3f)
                quadTo(3.2f, 10.1f, 3.1f, 11f)
                quadTo(3f, 11.9f, 3.1f, 12.9f)
                quadTo(3.2f, 13.8f, 3.4f, 14.7f)
                quadTo(3.7f, 15.5f, 3.7f, 15.8f)
                quadTo(3.7f, 16.1f, 3f, 17.9f)
                quadTo(2.3f, 19.7f, 2.2f, 20f)
                lineTo(2.2f, 20.6f)
                quadTo(2.2f, 21f, 2.4f, 21.3f)
                quadTo(2.5f, 21.6f, 2.7f, 21.8f)
                lineTo(3.2f, 22.3f)
                lineTo(3.8f, 22.5f)
                quadTo(4.2f, 22.6f, 4.5f, 22.5f)
                quadTo(4.9f, 22.5f, 6.8f, 21.8f)
                quadTo(8.7f, 21.1f, 10f, 21.3f)
                quadTo(11.4f, 21.6f, 12.1f, 21.7f)
                quadTo(12.8f, 21.7f, 13.7f, 21.6f)
                quadTo(14.6f, 21.6f, 15.4f, 21.3f)
                quadTo(16.2f, 21.1f, 17f, 20.7f)
                quadTo(17.8f, 20.3f, 18.6f, 19.7f)
                quadTo(19.4f, 19f, 20.1f, 18.3f)
                quadTo(20.7f, 17.5f, 21.2f, 16.6f)
                quadTo(21.7f, 15.7f, 21.9f, 15.1f)
                quadTo(22.1f, 14.5f, 22.2f, 13.8f)
                quadTo(22.4f, 13.2f, 22.4f, 12.5f)
                lineTo(22.4f, 11.2f)
                quadTo(22.3f, 10.6f, 22f, 9.5f)
                quadTo(21.7f, 8.4f, 21.1f, 7.3f)
                quadTo(20.5f, 6.2f, 19.8f, 5.4f)
                quadTo(19f, 4.6f, 18.5f, 4.2f)
                quadTo(17.9f, 3.8f, 17.3f, 3.5f)
                quadTo(16.7f, 3.2f, 16.2f, 3f)
                quadTo(15.8f, 2.8f, 15f, 2.6f)
                quadTo(14.2f, 2.4f, 13.6f, 2.4f)
                quadTo(13f, 2.3f, 12.3f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.6f)
                quadTo(11f, 1.6f, 10.4f, 1.7f)
                quadTo(9.7f, 1.8f, 9.1f, 2f)
                quadTo(8.5f, 2.2f, 8f, 2.5f)
                quadTo(7.5f, 2.7f, 6.9f, 3.1f)
                quadTo(6.2f, 3.5f, 5.7f, 4f)
                lineTo(4.8f, 4.9f)
                quadTo(4.4f, 5.4f, 4.1f, 5.9f)
                quadTo(3.7f, 6.4f, 3.4f, 7f)
                quadTo(3.1f, 7.7f, 2.9f, 8.5f)
                quadTo(2.7f, 9.3f, 2.6f, 10.2f)
                quadTo(2.5f, 11.1f, 2.5f, 12.1f)
                quadTo(2.6f, 13f, 2.9f, 13.9f)
                quadTo(3.1f, 14.7f, 3.1f, 15f)
                quadTo(3.1f, 15.3f, 2.5f, 17.1f)
                quadTo(1.8f, 18.9f, 1.7f, 19.2f)
                quadTo(1.6f, 19.5f, 1.7f, 19.8f)
                quadTo(1.7f, 20.2f, 1.8f, 20.5f)
                quadTo(2f, 20.8f, 2.2f, 21f)
                quadTo(2.4f, 21.3f, 2.7f, 21.5f)
                lineTo(3.3f, 21.7f)
                quadTo(3.6f, 21.8f, 4f, 21.7f)
                quadTo(4.3f, 21.7f, 6.2f, 21f)
                quadTo(8.2f, 20.3f, 9.5f, 20.5f)
                quadTo(10.8f, 20.8f, 11.5f, 20.9f)
                quadTo(12.2f, 20.9f, 13.1f, 20.8f)
                quadTo(14f, 20.8f, 14.8f, 20.5f)
                quadTo(15.6f, 20.3f, 16.4f, 19.9f)
                quadTo(17.3f, 19.5f, 18.1f, 18.9f)
                quadTo(18.9f, 18.2f, 19.5f, 17.5f)
                quadTo(20.2f, 16.7f, 20.7f, 15.8f)
                quadTo(21.2f, 14.9f, 21.4f, 14.3f)
                quadTo(21.6f, 13.7f, 21.7f, 13f)
                quadTo(21.8f, 12.4f, 21.8f, 11.7f)
                quadTo(21.9f, 11f, 21.8f, 10.4f)
                quadTo(21.8f, 9.8f, 21.5f, 8.7f)
                quadTo(21.2f, 7.6f, 20.6f, 6.5f)
                quadTo(20f, 5.4f, 19.2f, 4.6f)
                quadTo(18.5f, 3.8f, 17.9f, 3.4f)
                quadTo(17.4f, 3f, 16.8f, 2.7f)
                quadTo(16.2f, 2.4f, 15.7f, 2.2f)
                quadTo(15.2f, 2f, 14.4f, 1.8f)
                quadTo(13.6f, 1.6f, 13f, 1.6f)
                quadTo(12.5f, 1.5f, 11.8f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF3FDDA4)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(8.39f, 17.77f)
                arcTo(7.56f, 7.56f, 0f, true, false, 5.63f, 15.01f)
                lineTo(3.77f, 19.63f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.39f, 17.77f)
                arcTo(7.56f, 7.56f, 0f, true, false, 5.63f, 15.01f)
                lineTo(3.77f, 19.63f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.36f, 5.6f)
                lineTo(9.63f, 5.89f)
                lineTo(8.93f, 6.29f)
                lineTo(8.29f, 6.77f)
                lineTo(7.67f, 7.39f)
                moveTo(6.84f, 8.66f)
                lineTo(6.85f, 8.66f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.67f, 0.58f)
                quadTo(21.04f, 2.06f, 22.52f, 2.43f)
                quadTo(21.04f, 2.8f, 20.67f, 4.28f)
                quadTo(20.3f, 2.8f, 18.82f, 2.43f)
                quadTo(20.3f, 2.06f, 20.67f, 0.58f)
                moveTo(18.11f, 21.05f)
                quadTo(18.38f, 22f, 19.33f, 22.27f)
                quadTo(18.38f, 22.54f, 18.11f, 23.49f)
                quadTo(17.84f, 22.54f, 16.89f, 22.27f)
                quadTo(17.84f, 22f, 18.11f, 21.05f)
            }
        }.build()
    }

    val Mic: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Mic", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(9.23f, 6.19f)
                arcTo(2.52f, 2.52f, 0f, false, true, 14.27f, 6.19f)
                lineTo(14.27f, 11.23f)
                arcTo(2.52f, 2.52f, 0f, false, true, 9.23f, 11.23f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12f, 2.4f)
                quadTo(11.5f, 2.4f, 10.7f, 2.7f)
                quadTo(9.9f, 3f, 9.3f, 3.5f)
                quadTo(8.6f, 4.1f, 8.3f, 4.8f)
                quadTo(7.9f, 5.5f, 7.8f, 5.9f)
                quadTo(7.7f, 6.3f, 7.6f, 6.9f)
                quadTo(7.6f, 7.5f, 7.5f, 7.8f)
                quadTo(7.4f, 8f, 7.2f, 8.2f)
                quadTo(7f, 8.5f, 6.3f, 8.7f)
                quadTo(5.6f, 8.9f, 5.2f, 9.3f)
                quadTo(4.7f, 9.6f, 4.4f, 10.1f)
                quadTo(4.1f, 10.6f, 4f, 11.2f)
                quadTo(3.9f, 11.8f, 4f, 12.4f)
                quadTo(4f, 13.1f, 4.2f, 13.7f)
                quadTo(4.3f, 14.2f, 4.6f, 14.9f)
                quadTo(4.9f, 15.5f, 5.3f, 16.2f)
                quadTo(5.7f, 16.8f, 6.3f, 17.4f)
                quadTo(7f, 18.1f, 8f, 18.8f)
                quadTo(9f, 19.5f, 9.2f, 19.8f)
                quadTo(9.3f, 20f, 9.5f, 20.6f)
                quadTo(9.6f, 21.3f, 10f, 21.7f)
                quadTo(10.3f, 22.2f, 10.8f, 22.5f)
                quadTo(11.3f, 22.8f, 11.9f, 22.9f)
                quadTo(12.4f, 23f, 12.9f, 22.8f)
                quadTo(13.4f, 22.7f, 13.9f, 22.4f)
                quadTo(14.3f, 22.2f, 14.6f, 21.7f)
                quadTo(15f, 21.3f, 15.1f, 20.6f)
                lineTo(15.4f, 19.7f)
                quadTo(15.6f, 19.5f, 16.7f, 18.8f)
                quadTo(17.8f, 18f, 18.4f, 17.3f)
                quadTo(19f, 16.6f, 19.4f, 16.1f)
                quadTo(19.7f, 15.5f, 20f, 14.8f)
                quadTo(20.3f, 14.2f, 20.5f, 13.6f)
                quadTo(20.6f, 13f, 20.7f, 12.2f)
                quadTo(20.7f, 11.4f, 20.6f, 10.9f)
                quadTo(20.4f, 10.3f, 20.1f, 9.9f)
                quadTo(19.8f, 9.4f, 19.4f, 9.2f)
                quadTo(19f, 8.9f, 18.4f, 8.7f)
                quadTo(17.8f, 8.6f, 17.5f, 8.3f)
                quadTo(17.2f, 8f, 17.1f, 7.8f)
                quadTo(17f, 7.5f, 17f, 6.9f)
                quadTo(16.9f, 6.3f, 16.8f, 5.8f)
                lineTo(16.4f, 4.8f)
                quadTo(16.2f, 4.4f, 15.9f, 4f)
                quadTo(15.6f, 3.7f, 15.2f, 3.4f)
                quadTo(14.8f, 3f, 14.3f, 2.8f)
                quadTo(13.8f, 2.6f, 13.2f, 2.4f)
                quadTo(12.6f, 2.3f, 12f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.5f, 1.6f)
                quadTo(11f, 1.6f, 10.2f, 1.9f)
                quadTo(9.4f, 2.2f, 8.7f, 2.7f)
                quadTo(8.1f, 3.3f, 7.7f, 4f)
                quadTo(7.3f, 4.7f, 7.2f, 5.1f)
                quadTo(7.1f, 5.5f, 7.1f, 6.1f)
                quadTo(7.1f, 6.7f, 7f, 7f)
                quadTo(6.9f, 7.2f, 6.6f, 7.4f)
                quadTo(6.4f, 7.7f, 5.7f, 7.9f)
                quadTo(5f, 8.1f, 4.6f, 8.5f)
                quadTo(4.2f, 8.8f, 3.8f, 9.3f)
                quadTo(3.5f, 9.8f, 3.4f, 10.4f)
                quadTo(3.3f, 11f, 3.4f, 11.6f)
                quadTo(3.5f, 12.3f, 3.6f, 12.9f)
                quadTo(3.8f, 13.4f, 4f, 14.1f)
                quadTo(4.3f, 14.7f, 4.7f, 15.4f)
                quadTo(5.1f, 16f, 5.8f, 16.6f)
                quadTo(6.4f, 17.3f, 7.4f, 18f)
                quadTo(8.5f, 18.7f, 8.6f, 19f)
                quadTo(8.7f, 19.2f, 8.9f, 19.8f)
                quadTo(9.1f, 20.5f, 9.4f, 20.9f)
                quadTo(9.8f, 21.4f, 10.3f, 21.7f)
                quadTo(10.8f, 22f, 11.3f, 22.1f)
                quadTo(11.8f, 22.2f, 12.4f, 22f)
                quadTo(12.9f, 21.9f, 13.3f, 21.6f)
                quadTo(13.8f, 21.4f, 14.1f, 20.9f)
                quadTo(14.4f, 20.5f, 14.6f, 19.8f)
                lineTo(14.9f, 18.9f)
                quadTo(15f, 18.7f, 16.1f, 18f)
                quadTo(17.2f, 17.2f, 17.8f, 16.5f)
                quadTo(18.5f, 15.8f, 18.8f, 15.3f)
                quadTo(19.2f, 14.7f, 19.5f, 14f)
                quadTo(19.8f, 13.4f, 19.9f, 12.8f)
                quadTo(20f, 12.2f, 20.1f, 11.4f)
                quadTo(20.2f, 10.6f, 20f, 10.1f)
                quadTo(19.9f, 9.5f, 19.5f, 9.1f)
                quadTo(19.2f, 8.6f, 18.8f, 8.4f)
                quadTo(18.4f, 8.1f, 17.8f, 7.9f)
                quadTo(17.2f, 7.8f, 16.9f, 7.5f)
                quadTo(16.6f, 7.2f, 16.5f, 7f)
                quadTo(16.4f, 6.7f, 16.4f, 6.1f)
                quadTo(16.4f, 5.5f, 16.2f, 5f)
                quadTo(16.1f, 4.5f, 15.9f, 4f)
                lineTo(15.3f, 3.2f)
                quadTo(15f, 2.9f, 14.6f, 2.6f)
                quadTo(14.2f, 2.2f, 13.7f, 2f)
                quadTo(13.2f, 1.8f, 12.6f, 1.6f)
                quadTo(12f, 1.5f, 11.5f, 1.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.29f, 10.81f)
                arcTo(5.46f, 5.46f, 0f, false, false, 17.21f, 10.81f)
                moveTo(11.75f, 16.27f)
                lineTo(11.75f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.29f, 10.81f)
                arcTo(5.46f, 5.46f, 0f, false, false, 17.21f, 10.81f)
                moveTo(11.75f, 16.27f)
                lineTo(11.75f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 6.19f)
                arcTo(2.52f, 2.52f, 0f, false, true, 14.27f, 6.19f)
                lineTo(14.27f, 11.23f)
                arcTo(2.52f, 2.52f, 0f, false, true, 9.23f, 11.23f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.98f, 5.36f)
                lineTo(11.52f, 5.38f)
                lineTo(11.2f, 5.56f)
                lineTo(10.98f, 5.87f)
                lineTo(10.87f, 6.34f)
                moveTo(10.87f, 7.85f)
                lineTo(10.88f, 7.85f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.79f, 0.58f)
                quadTo(18.16f, 2.06f, 19.64f, 2.43f)
                quadTo(18.16f, 2.8f, 17.79f, 4.28f)
                quadTo(17.42f, 2.8f, 15.94f, 2.43f)
                quadTo(17.42f, 2.06f, 17.79f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Music: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Music", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(11.33f, 16.27f)
                arcTo(2.94f, 2.94f, 0f, true, true, 5.45f, 16.27f)
                arcTo(2.94f, 2.94f, 0f, true, true, 11.33f, 16.27f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12f, 2.3f)
                quadTo(10.6f, 2.2f, 10.1f, 2.6f)
                quadTo(9.6f, 3f, 9.4f, 3.4f)
                quadTo(9.2f, 3.7f, 9.1f, 4f)
                quadTo(9f, 4.3f, 9f, 7.5f)
                quadTo(8.9f, 10.7f, 8.9f, 11f)
                quadTo(8.8f, 11.3f, 8.5f, 11.6f)
                quadTo(8.2f, 11.9f, 7.4f, 12.3f)
                quadTo(6.6f, 12.6f, 5.9f, 13f)
                quadTo(5.4f, 13.5f, 4.9f, 14.1f)
                quadTo(4.5f, 14.6f, 4.2f, 15.5f)
                quadTo(3.9f, 16.3f, 3.9f, 16.8f)
                lineTo(3.9f, 17.8f)
                quadTo(4f, 18.4f, 4.2f, 18.8f)
                quadTo(4.3f, 19.2f, 4.6f, 19.7f)
                quadTo(5f, 20.2f, 5.4f, 20.6f)
                lineTo(6.1f, 21.3f)
                quadTo(6.4f, 21.5f, 6.8f, 21.7f)
                quadTo(7.3f, 21.9f, 7.9f, 22f)
                quadTo(8.5f, 22.1f, 9f, 22.1f)
                quadTo(9.6f, 22.1f, 10f, 22f)
                quadTo(10.4f, 21.9f, 11f, 21.7f)
                quadTo(11.7f, 21.4f, 12f, 21.1f)
                quadTo(12.4f, 20.8f, 12.9f, 20.2f)
                quadTo(13.4f, 19.7f, 13.7f, 19.3f)
                quadTo(14.1f, 19f, 14.3f, 18.6f)
                quadTo(14.5f, 18.3f, 14.7f, 17.8f)
                quadTo(14.8f, 17.4f, 14.8f, 16.5f)
                quadTo(14.9f, 15.6f, 15f, 15.3f)
                quadTo(15.2f, 14.9f, 15.6f, 14.7f)
                quadTo(16f, 14.5f, 16.8f, 14.5f)
                quadTo(17.6f, 14.5f, 18.2f, 14.4f)
                quadTo(18.8f, 14.2f, 19.1f, 14f)
                quadTo(19.4f, 13.8f, 19.6f, 13.5f)
                quadTo(19.8f, 13.2f, 20f, 12.6f)
                quadTo(20.3f, 11.9f, 20.2f, 11.2f)
                quadTo(20.2f, 10.5f, 20f, 9.8f)
                quadTo(19.8f, 9f, 19.5f, 8.4f)
                quadTo(19.2f, 7.8f, 18.6f, 7.2f)
                quadTo(18.1f, 6.6f, 16.5f, 5.4f)
                quadTo(15f, 4.2f, 14.5f, 3.5f)
                quadTo(14.1f, 2.9f, 13.7f, 2.6f)
                quadTo(13.3f, 2.3f, 12f, 2.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.4f, 1.5f)
                quadTo(10.1f, 1.4f, 9.6f, 1.8f)
                quadTo(9f, 2.2f, 8.8f, 2.6f)
                quadTo(8.6f, 2.9f, 8.5f, 3.2f)
                quadTo(8.4f, 3.5f, 8.4f, 6.7f)
                quadTo(8.4f, 9.9f, 8.3f, 10.2f)
                quadTo(8.2f, 10.5f, 8f, 10.8f)
                quadTo(7.7f, 11.1f, 6.8f, 11.5f)
                quadTo(6f, 11.8f, 5.4f, 12.2f)
                quadTo(4.8f, 12.7f, 4.4f, 13.3f)
                quadTo(3.9f, 13.8f, 3.6f, 14.7f)
                quadTo(3.4f, 15.5f, 3.3f, 16f)
                quadTo(3.3f, 16.4f, 3.4f, 17f)
                quadTo(3.5f, 17.6f, 3.6f, 18f)
                quadTo(3.8f, 18.4f, 4.1f, 18.9f)
                quadTo(4.4f, 19.4f, 4.8f, 19.8f)
                lineTo(5.5f, 20.5f)
                quadTo(5.8f, 20.7f, 6.3f, 20.9f)
                quadTo(6.7f, 21.1f, 7.3f, 21.2f)
                quadTo(7.9f, 21.3f, 8.5f, 21.3f)
                quadTo(9f, 21.3f, 9.4f, 21.2f)
                quadTo(9.8f, 21.1f, 10.5f, 20.9f)
                quadTo(11.1f, 20.6f, 11.5f, 20.3f)
                quadTo(11.8f, 20f, 12.3f, 19.4f)
                lineTo(13.2f, 18.5f)
                quadTo(13.6f, 18.2f, 13.8f, 17.8f)
                quadTo(14f, 17.5f, 14.1f, 17f)
                quadTo(14.3f, 16.6f, 14.3f, 15.7f)
                quadTo(14.3f, 14.8f, 14.5f, 14.5f)
                quadTo(14.6f, 14.1f, 15f, 13.9f)
                quadTo(15.4f, 13.7f, 16.2f, 13.7f)
                quadTo(17f, 13.7f, 17.6f, 13.6f)
                quadTo(18.2f, 13.4f, 18.5f, 13.2f)
                quadTo(18.8f, 13f, 19f, 12.7f)
                quadTo(19.3f, 12.4f, 19.5f, 11.8f)
                quadTo(19.7f, 11.1f, 19.7f, 10.4f)
                quadTo(19.7f, 9.7f, 19.5f, 9f)
                quadTo(19.3f, 8.2f, 18.9f, 7.6f)
                quadTo(18.6f, 7f, 18.1f, 6.4f)
                quadTo(17.5f, 5.8f, 16f, 4.6f)
                quadTo(14.4f, 3.4f, 14f, 2.7f)
                quadTo(13.5f, 2.1f, 13.1f, 1.8f)
                quadTo(12.7f, 1.5f, 11.4f, 1.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.33f, 16.27f)
                lineTo(11.33f, 4.09f)
                curveTo(12.17f, 6.61f, 16.79f, 7.03f, 16.79f, 10.81f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.33f, 16.27f)
                lineTo(11.33f, 4.09f)
                curveTo(12.17f, 6.61f, 16.79f, 7.03f, 16.79f, 10.81f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.33f, 16.27f)
                arcTo(2.94f, 2.94f, 0f, true, true, 5.45f, 16.27f)
                arcTo(2.94f, 2.94f, 0f, true, true, 11.33f, 16.27f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.17f, 15.01f)
                lineTo(7.73f, 15.19f)
                lineTo(7.3f, 15.58f)
                moveTo(7.33f, 17.01f)
                lineTo(7.34f, 17.01f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(17.15f, 0.58f)
                quadTo(17.52f, 2.06f, 19f, 2.43f)
                quadTo(17.52f, 2.8f, 17.15f, 4.28f)
                quadTo(16.78f, 2.8f, 15.3f, 2.43f)
                quadTo(16.78f, 2.06f, 17.15f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Palette: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Palette", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.1f, 2.4f)
                quadTo(11.1f, 2.4f, 10.2f, 2.6f)
                quadTo(9.4f, 2.8f, 8.4f, 3.1f)
                quadTo(7.5f, 3.5f, 6.8f, 4f)
                quadTo(6f, 4.5f, 5.2f, 5.3f)
                quadTo(4.4f, 6.1f, 3.8f, 7.1f)
                quadTo(3.2f, 8.1f, 2.9f, 8.9f)
                quadTo(2.6f, 9.7f, 2.4f, 10.6f)
                quadTo(2.2f, 11.4f, 2.2f, 12.4f)
                quadTo(2.2f, 13.4f, 2.4f, 14.4f)
                quadTo(2.6f, 15.4f, 3f, 16.3f)
                quadTo(3.4f, 17.3f, 3.9f, 18f)
                quadTo(4.4f, 18.8f, 5.1f, 19.5f)
                quadTo(5.8f, 20.2f, 6.7f, 20.8f)
                quadTo(7.5f, 21.4f, 8.4f, 21.8f)
                quadTo(9.4f, 22.1f, 10.3f, 22.3f)
                quadTo(11.2f, 22.5f, 12f, 22.5f)
                quadTo(12.9f, 22.6f, 13.6f, 22.4f)
                quadTo(14.4f, 22.2f, 15f, 21.9f)
                quadTo(15.7f, 21.5f, 16.2f, 20.9f)
                quadTo(16.6f, 20.4f, 16.8f, 20f)
                quadTo(17.1f, 19.5f, 17.2f, 18.9f)
                quadTo(17.4f, 18.3f, 17.6f, 18.1f)
                quadTo(17.7f, 17.8f, 17.9f, 17.7f)
                quadTo(18.2f, 17.5f, 18.8f, 17.4f)
                quadTo(19.4f, 17.2f, 19.8f, 17f)
                quadTo(20.2f, 16.8f, 20.7f, 16.3f)
                quadTo(21.3f, 15.8f, 21.6f, 15.4f)
                quadTo(21.9f, 14.9f, 22.1f, 14.4f)
                quadTo(22.3f, 13.8f, 22.4f, 13.2f)
                lineTo(22.4f, 12f)
                quadTo(22.4f, 11.4f, 22.2f, 10.4f)
                quadTo(22f, 9.5f, 21.6f, 8.5f)
                quadTo(21.1f, 7.5f, 20.6f, 6.7f)
                quadTo(20f, 5.9f, 19.3f, 5.2f)
                quadTo(18.6f, 4.5f, 17.8f, 4f)
                quadTo(17.1f, 3.5f, 16.1f, 3.1f)
                quadTo(15.1f, 2.7f, 14.1f, 2.5f)
                quadTo(13.1f, 2.4f, 12.1f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 1.6f)
                quadTo(10.6f, 1.6f, 9.7f, 1.8f)
                quadTo(8.8f, 2f, 7.9f, 2.3f)
                quadTo(7f, 2.7f, 6.2f, 3.2f)
                quadTo(5.5f, 3.7f, 4.7f, 4.5f)
                quadTo(3.8f, 5.3f, 3.2f, 6.3f)
                quadTo(2.6f, 7.3f, 2.3f, 8.1f)
                quadTo(2f, 8.9f, 1.8f, 9.8f)
                quadTo(1.7f, 10.6f, 1.7f, 11.6f)
                quadTo(1.7f, 12.6f, 1.9f, 13.6f)
                quadTo(2f, 14.6f, 2.4f, 15.5f)
                quadTo(2.8f, 16.5f, 3.3f, 17.2f)
                quadTo(3.8f, 18f, 4.6f, 18.7f)
                quadTo(5.3f, 19.4f, 6.1f, 20f)
                quadTo(7f, 20.6f, 7.9f, 21f)
                quadTo(8.8f, 21.3f, 9.7f, 21.5f)
                quadTo(10.6f, 21.7f, 11.5f, 21.7f)
                quadTo(12.3f, 21.8f, 13.1f, 21.6f)
                quadTo(13.8f, 21.4f, 14.5f, 21.1f)
                quadTo(15.1f, 20.7f, 15.6f, 20.1f)
                quadTo(16.1f, 19.6f, 16.3f, 19.2f)
                quadTo(16.5f, 18.7f, 16.7f, 18.1f)
                quadTo(16.8f, 17.5f, 17f, 17.3f)
                quadTo(17.2f, 17f, 17.4f, 16.9f)
                quadTo(17.6f, 16.7f, 18.2f, 16.6f)
                quadTo(18.8f, 16.4f, 19.2f, 16.2f)
                quadTo(19.6f, 16f, 20.2f, 15.5f)
                quadTo(20.8f, 15f, 21.1f, 14.6f)
                quadTo(21.4f, 14.1f, 21.6f, 13.6f)
                lineTo(21.8f, 12.4f)
                quadTo(21.9f, 11.8f, 21.8f, 11.2f)
                quadTo(21.8f, 10.6f, 21.6f, 9.6f)
                quadTo(21.4f, 8.7f, 21f, 7.7f)
                quadTo(20.6f, 6.7f, 20f, 5.9f)
                quadTo(19.5f, 5.1f, 18.7f, 4.4f)
                quadTo(18f, 3.7f, 17.3f, 3.2f)
                quadTo(16.6f, 2.7f, 15.6f, 2.3f)
                quadTo(14.6f, 1.9f, 13.6f, 1.7f)
                quadTo(12.6f, 1.6f, 11.6f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(11.75f, 3.67f)
                arcTo(7.98f, 7.98f, 0f, false, true, 19.73f, 11.65f)
                curveTo(19.73f, 13.75f, 18.47f, 14.59f, 16.79f, 14.59f)
                curveTo(15.53f, 14.59f, 14.69f, 15.43f, 14.69f, 16.69f)
                curveTo(14.69f, 18.37f, 13.85f, 19.63f, 11.75f, 19.63f)
                arcTo(7.98f, 7.98f, 0f, false, true, 11.75f, 3.67f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(9.94f, 13.67f)
                arcTo(1.47f, 1.47f, 0f, true, true, 7f, 13.67f)
                arcTo(1.47f, 1.47f, 0f, true, true, 9.94f, 13.67f)
                moveTo(10.49f, 8.92f)
                arcTo(1.47f, 1.47f, 0f, true, true, 7.55f, 8.92f)
                arcTo(1.47f, 1.47f, 0f, true, true, 10.49f, 8.92f)
                moveTo(15.24f, 8.37f)
                arcTo(1.47f, 1.47f, 0f, true, true, 12.3f, 8.37f)
                arcTo(1.47f, 1.47f, 0f, true, true, 15.24f, 8.37f)
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.21f, 13.67f)
                arcTo(0.74f, 0.74f, 0f, true, true, 7.74f, 13.67f)
                arcTo(0.74f, 0.74f, 0f, true, true, 9.21f, 13.67f)
                moveTo(9.76f, 8.92f)
                arcTo(0.74f, 0.74f, 0f, true, true, 8.29f, 8.92f)
                arcTo(0.74f, 0.74f, 0f, true, true, 9.76f, 8.92f)
                moveTo(14.51f, 8.37f)
                arcTo(0.74f, 0.74f, 0f, true, true, 13.04f, 8.37f)
                arcTo(0.74f, 0.74f, 0f, true, true, 14.51f, 8.37f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.21f, 13.67f)
                arcTo(0.74f, 0.74f, 0f, true, true, 7.74f, 13.67f)
                arcTo(0.74f, 0.74f, 0f, true, true, 9.21f, 13.67f)
                moveTo(9.76f, 8.92f)
                arcTo(0.74f, 0.74f, 0f, true, true, 8.29f, 8.92f)
                arcTo(0.74f, 0.74f, 0f, true, true, 9.76f, 8.92f)
                moveTo(14.51f, 8.37f)
                arcTo(0.74f, 0.74f, 0f, true, true, 13.04f, 8.37f)
                arcTo(0.74f, 0.74f, 0f, true, true, 14.51f, 8.37f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 3.67f)
                arcTo(7.98f, 7.98f, 0f, false, true, 19.73f, 11.65f)
                curveTo(19.73f, 13.75f, 18.47f, 14.59f, 16.79f, 14.59f)
                curveTo(15.53f, 14.59f, 14.69f, 15.43f, 14.69f, 16.69f)
                curveTo(14.69f, 18.37f, 13.85f, 19.63f, 11.75f, 19.63f)
                arcTo(7.98f, 7.98f, 0f, false, true, 11.75f, 3.67f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.76f, 5.64f)
                lineTo(9.03f, 5.93f)
                lineTo(8.25f, 6.37f)
                lineTo(7.61f, 6.86f)
                lineTo(7.05f, 7.41f)
                moveTo(6.18f, 8.63f)
                lineTo(6.19f, 8.63f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Pencil: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Pencil", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(17.4f, 3.2f)
                quadTo(16.7f, 3.2f, 16f, 3.4f)
                quadTo(15.3f, 3.6f, 14.7f, 3.9f)
                quadTo(14.2f, 4.3f, 9.4f, 9.1f)
                quadTo(4.7f, 13.8f, 4.5f, 14.2f)
                quadTo(4.3f, 14.5f, 3.6f, 17f)
                quadTo(2.9f, 19.4f, 3f, 20f)
                quadTo(3.1f, 20.6f, 3.4f, 21f)
                quadTo(3.8f, 21.4f, 4.2f, 21.6f)
                quadTo(4.6f, 21.8f, 5f, 21.8f)
                quadTo(5.4f, 21.8f, 7.8f, 21.1f)
                quadTo(10.2f, 20.4f, 10.5f, 20.3f)
                quadTo(10.8f, 20.2f, 15.8f, 15.2f)
                quadTo(20.7f, 10.2f, 21f, 9.6f)
                quadTo(21.3f, 9f, 21.5f, 8.4f)
                quadTo(21.6f, 7.8f, 21.5f, 7.2f)
                quadTo(21.4f, 6.6f, 21.2f, 6f)
                quadTo(21f, 5.5f, 20.6f, 4.9f)
                quadTo(20.2f, 4.4f, 19.6f, 4f)
                quadTo(19.1f, 3.6f, 18.6f, 3.5f)
                quadTo(18f, 3.3f, 17.4f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.8f, 2.4f)
                quadTo(16.2f, 2.4f, 15.4f, 2.6f)
                quadTo(14.7f, 2.8f, 14.2f, 3.1f)
                quadTo(13.6f, 3.5f, 8.9f, 8.3f)
                quadTo(4.1f, 13f, 3.9f, 13.4f)
                quadTo(3.8f, 13.7f, 3.1f, 16.2f)
                quadTo(2.4f, 18.6f, 2.5f, 19.2f)
                quadTo(2.5f, 19.8f, 2.9f, 20.2f)
                quadTo(3.2f, 20.6f, 3.7f, 20.8f)
                quadTo(4.1f, 21f, 4.5f, 21f)
                quadTo(4.9f, 21f, 7.3f, 20.3f)
                quadTo(9.7f, 19.6f, 10f, 19.5f)
                quadTo(10.3f, 19.4f, 15.2f, 14.4f)
                quadTo(20.2f, 9.4f, 20.5f, 8.8f)
                quadTo(20.8f, 8.2f, 20.9f, 7.6f)
                quadTo(21f, 7f, 21f, 6.4f)
                quadTo(20.9f, 5.8f, 20.7f, 5.2f)
                quadTo(20.5f, 4.7f, 20.1f, 4.1f)
                quadTo(19.6f, 3.6f, 19.1f, 3.2f)
                quadTo(18.6f, 2.8f, 18f, 2.7f)
                quadTo(17.4f, 2.5f, 16.8f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.5f, 18.9f)
                lineTo(5.84f, 14.3f)
                lineTo(15.05f, 5.09f)
                arcTo(2.31f, 2.31f, 0f, false, true, 18.31f, 8.35f)
                lineTo(9.1f, 17.56f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.5f, 18.9f)
                lineTo(5.84f, 14.3f)
                lineTo(15.05f, 5.09f)
                arcTo(2.31f, 2.31f, 0f, false, true, 18.31f, 8.35f)
                lineTo(9.1f, 17.56f)
                close()
                moveTo(5.84f, 14.3f)
                lineTo(9.1f, 17.56f)
                moveTo(12.67f, 7.46f)
                lineTo(15.94f, 10.73f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.42f, 10.04f)
                lineTo(11.3f, 11.16f)
                moveTo(10.24f, 12.22f)
                lineTo(10.25f, 12.22f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(21.63f, 0.69f)
                quadTo(21.98f, 2.08f, 23.37f, 2.43f)
                quadTo(21.98f, 2.78f, 21.63f, 4.17f)
                quadTo(21.28f, 2.78f, 19.89f, 2.43f)
                quadTo(21.28f, 2.08f, 21.63f, 0.69f)
                moveTo(1.79f, 21.12f)
                quadTo(2.04f, 22.02f, 2.94f, 22.27f)
                quadTo(2.04f, 22.52f, 1.79f, 23.42f)
                quadTo(1.54f, 22.52f, 0.64f, 22.27f)
                quadTo(1.54f, 22.02f, 1.79f, 21.12f)
            }
        }.build()
    }

    val Plus: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Plus", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 3.7f)
                quadTo(11.8f, 3.7f, 11.2f, 3.9f)
                quadTo(10.6f, 4.2f, 10.1f, 4.7f)
                quadTo(9.7f, 5.2f, 9.5f, 5.7f)
                quadTo(9.4f, 6.2f, 9.3f, 7.3f)
                quadTo(9.3f, 8.3f, 9.1f, 8.7f)
                quadTo(9f, 9f, 8.6f, 9.3f)
                quadTo(8.2f, 9.5f, 7.1f, 9.5f)
                quadTo(6f, 9.5f, 5.4f, 9.7f)
                quadTo(4.9f, 9.9f, 4.6f, 10.2f)
                quadTo(4.2f, 10.5f, 4f, 10.8f)
                quadTo(3.8f, 11.1f, 3.7f, 11.4f)
                lineTo(3.5f, 12.2f)
                lineTo(3.5f, 13f)
                quadTo(3.6f, 13.4f, 3.8f, 13.7f)
                quadTo(3.9f, 14f, 4.2f, 14.3f)
                quadTo(4.4f, 14.6f, 4.7f, 14.8f)
                quadTo(5f, 15f, 5.5f, 15.2f)
                quadTo(6.1f, 15.4f, 7.1f, 15.4f)
                quadTo(8.2f, 15.4f, 8.5f, 15.6f)
                quadTo(8.9f, 15.8f, 9.1f, 16.2f)
                quadTo(9.3f, 16.6f, 9.3f, 17.6f)
                quadTo(9.4f, 18.7f, 9.6f, 19.3f)
                quadTo(9.8f, 19.9f, 10.1f, 20.2f)
                quadTo(10.3f, 20.5f, 10.6f, 20.7f)
                quadTo(11f, 21f, 11.3f, 21.1f)
                quadTo(11.6f, 21.2f, 12f, 21.2f)
                quadTo(12.4f, 21.3f, 12.8f, 21.2f)
                quadTo(13.2f, 21.1f, 13.5f, 21f)
                quadTo(13.8f, 20.9f, 14.1f, 20.6f)
                quadTo(14.4f, 20.4f, 14.6f, 20.1f)
                quadTo(14.8f, 19.8f, 15f, 19.3f)
                quadTo(15.2f, 18.7f, 15.3f, 17.6f)
                quadTo(15.3f, 16.6f, 15.5f, 16.2f)
                quadTo(15.7f, 15.8f, 16f, 15.6f)
                quadTo(16.4f, 15.4f, 17.6f, 15.4f)
                quadTo(18.7f, 15.4f, 19.3f, 15.1f)
                quadTo(19.8f, 14.9f, 20.1f, 14.6f)
                quadTo(20.4f, 14.4f, 20.6f, 14.1f)
                quadTo(20.8f, 13.8f, 20.9f, 13.4f)
                quadTo(21.1f, 13.1f, 21.1f, 12.7f)
                lineTo(21.1f, 12f)
                quadTo(21f, 11.6f, 20.9f, 11.3f)
                quadTo(20.7f, 11f, 20.5f, 10.6f)
                lineTo(20f, 10.1f)
                quadTo(19.7f, 9.9f, 19.1f, 9.7f)
                quadTo(18.6f, 9.5f, 17.5f, 9.5f)
                quadTo(16.5f, 9.5f, 16.1f, 9.3f)
                quadTo(15.7f, 9.1f, 15.5f, 8.7f)
                quadTo(15.3f, 8.3f, 15.2f, 7.2f)
                quadTo(15.2f, 6.1f, 15f, 5.5f)
                quadTo(14.7f, 4.9f, 14.4f, 4.6f)
                quadTo(14.2f, 4.3f, 13.8f, 4.1f)
                quadTo(13.4f, 3.8f, 13f, 3.7f)
                quadTo(12.6f, 3.6f, 12.2f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.6f, 2.9f)
                quadTo(11.2f, 2.9f, 10.6f, 3.1f)
                quadTo(10f, 3.4f, 9.6f, 3.9f)
                quadTo(9.1f, 4.4f, 9f, 4.9f)
                quadTo(8.8f, 5.4f, 8.8f, 6.5f)
                quadTo(8.8f, 7.5f, 8.6f, 7.9f)
                quadTo(8.4f, 8.2f, 8f, 8.5f)
                quadTo(7.7f, 8.7f, 6.6f, 8.7f)
                quadTo(5.4f, 8.7f, 4.9f, 8.9f)
                quadTo(4.3f, 9.1f, 4f, 9.4f)
                quadTo(3.7f, 9.7f, 3.5f, 10f)
                quadTo(3.2f, 10.3f, 3.1f, 10.6f)
                quadTo(3f, 11f, 3f, 11.4f)
                quadTo(2.9f, 11.8f, 3f, 12.2f)
                quadTo(3.1f, 12.6f, 3.2f, 12.9f)
                lineTo(3.6f, 13.5f)
                quadTo(3.8f, 13.8f, 4.1f, 14f)
                quadTo(4.4f, 14.2f, 5f, 14.4f)
                quadTo(5.5f, 14.6f, 6.6f, 14.6f)
                quadTo(7.6f, 14.6f, 8f, 14.8f)
                quadTo(8.3f, 15f, 8.5f, 15.4f)
                quadTo(8.8f, 15.8f, 8.8f, 16.8f)
                quadTo(8.8f, 17.9f, 9f, 18.5f)
                quadTo(9.3f, 19.1f, 9.5f, 19.4f)
                quadTo(9.8f, 19.7f, 10.1f, 19.9f)
                quadTo(10.4f, 20.2f, 10.7f, 20.3f)
                quadTo(11f, 20.4f, 11.4f, 20.4f)
                quadTo(11.8f, 20.5f, 12.2f, 20.4f)
                lineTo(13f, 20.2f)
                quadTo(13.3f, 20.1f, 13.6f, 19.8f)
                lineTo(14.1f, 19.3f)
                quadTo(14.3f, 19f, 14.5f, 18.5f)
                quadTo(14.7f, 17.9f, 14.7f, 16.8f)
                quadTo(14.7f, 15.8f, 14.9f, 15.4f)
                quadTo(15.1f, 15f, 15.5f, 14.8f)
                quadTo(15.8f, 14.6f, 17f, 14.6f)
                quadTo(18.2f, 14.6f, 18.7f, 14.3f)
                quadTo(19.3f, 14.1f, 19.6f, 13.8f)
                lineTo(20.1f, 13.3f)
                quadTo(20.3f, 13f, 20.4f, 12.6f)
                quadTo(20.5f, 12.3f, 20.5f, 11.9f)
                quadTo(20.6f, 11.5f, 20.5f, 11.2f)
                quadTo(20.5f, 10.8f, 20.3f, 10.5f)
                quadTo(20.2f, 10.2f, 19.9f, 9.8f)
                quadTo(19.7f, 9.5f, 19.4f, 9.3f)
                quadTo(19.1f, 9.1f, 18.6f, 8.9f)
                quadTo(18f, 8.7f, 17f, 8.7f)
                quadTo(15.9f, 8.7f, 15.6f, 8.5f)
                quadTo(15.2f, 8.3f, 15f, 7.9f)
                quadTo(14.7f, 7.5f, 14.7f, 6.4f)
                quadTo(14.7f, 5.3f, 14.4f, 4.7f)
                quadTo(14.2f, 4.1f, 13.9f, 3.8f)
                quadTo(13.6f, 3.5f, 13.2f, 3.3f)
                quadTo(12.9f, 3f, 12.4f, 2.9f)
                quadTo(12f, 2.8f, 11.6f, 2.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 5.77f)
                lineTo(11.75f, 17.53f)
                moveTo(5.87f, 11.65f)
                lineTo(17.63f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 5.77f)
                lineTo(11.75f, 17.53f)
                moveTo(5.87f, 11.65f)
                lineTo(17.63f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.7f, 11.11f)
                lineTo(6.01f, 11.12f)
                lineTo(5.73f, 11.18f)
                lineTo(5.49f, 11.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.19f, 0.58f)
                quadTo(16.56f, 2.06f, 18.04f, 2.43f)
                quadTo(16.56f, 2.8f, 16.19f, 4.28f)
                quadTo(15.82f, 2.8f, 14.34f, 2.43f)
                quadTo(15.82f, 2.06f, 16.19f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Radio: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Radio", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(5.03f, 8.71f)
                lineTo(18.47f, 8.71f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 10.39f)
                lineTo(20.15f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.79f)
                lineTo(5.03f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 17.11f)
                lineTo(3.35f, 10.39f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 8.71f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(17.2f, 2.4f)
                quadTo(16.9f, 2.4f, 16.5f, 2.5f)
                quadTo(16.1f, 2.6f, 11.1f, 4.9f)
                quadTo(6.2f, 7.2f, 5.1f, 7.5f)
                quadTo(4.1f, 7.7f, 3.7f, 7.9f)
                quadTo(3.4f, 8.1f, 2.9f, 8.5f)
                quadTo(2.5f, 8.9f, 2.3f, 9.4f)
                quadTo(2f, 9.9f, 2f, 14.6f)
                quadTo(2f, 19.2f, 2.3f, 19.8f)
                quadTo(2.6f, 20.3f, 3f, 20.7f)
                quadTo(3.4f, 21f, 3.9f, 21.3f)
                quadTo(4.4f, 21.5f, 4.9f, 21.6f)
                quadTo(5.5f, 21.7f, 12.4f, 21.7f)
                lineTo(19.6f, 21.7f)
                quadTo(20.1f, 21.6f, 20.5f, 21.4f)
                quadTo(20.9f, 21.3f, 21.2f, 21f)
                quadTo(21.6f, 20.7f, 21.9f, 20.4f)
                quadTo(22.1f, 20.2f, 22.4f, 19.6f)
                quadTo(22.7f, 19f, 22.8f, 18.5f)
                lineTo(22.8f, 10.6f)
                quadTo(22.7f, 10.2f, 22.5f, 9.8f)
                quadTo(22.4f, 9.4f, 22.1f, 9f)
                quadTo(21.9f, 8.7f, 21.3f, 8.2f)
                quadTo(20.6f, 7.7f, 20.4f, 7.4f)
                quadTo(20.2f, 7.1f, 20.2f, 6.8f)
                quadTo(20.1f, 6.6f, 20.2f, 6.1f)
                quadTo(20.3f, 5.7f, 20.3f, 5.3f)
                quadTo(20.3f, 4.9f, 20.2f, 4.5f)
                quadTo(20.1f, 4.2f, 19.9f, 3.8f)
                quadTo(19.7f, 3.5f, 19.4f, 3.2f)
                quadTo(19f, 2.9f, 18.7f, 2.7f)
                quadTo(18.4f, 2.6f, 18f, 2.5f)
                quadTo(17.6f, 2.4f, 17.2f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.7f, 1.6f)
                quadTo(16.3f, 1.6f, 15.9f, 1.7f)
                quadTo(15.5f, 1.8f, 10.6f, 4.1f)
                quadTo(5.6f, 6.4f, 4.6f, 6.7f)
                quadTo(3.5f, 6.9f, 3.2f, 7.1f)
                quadTo(2.8f, 7.3f, 2.4f, 7.7f)
                quadTo(2f, 8.1f, 1.7f, 8.6f)
                quadTo(1.4f, 9.1f, 1.4f, 13.8f)
                quadTo(1.4f, 18.4f, 1.7f, 19f)
                quadTo(2.1f, 19.5f, 2.4f, 19.9f)
                quadTo(2.8f, 20.2f, 3.3f, 20.5f)
                quadTo(3.8f, 20.7f, 4.4f, 20.8f)
                quadTo(5f, 20.9f, 11.8f, 20.9f)
                lineTo(19.1f, 20.9f)
                quadTo(19.5f, 20.8f, 19.9f, 20.6f)
                quadTo(20.3f, 20.5f, 20.7f, 20.2f)
                quadTo(21.1f, 19.9f, 21.3f, 19.6f)
                quadTo(21.6f, 19.4f, 21.8f, 18.8f)
                quadTo(22.1f, 18.2f, 22.2f, 17.7f)
                quadTo(22.3f, 17.2f, 22.3f, 13.7f)
                quadTo(22.3f, 10.2f, 22.2f, 9.8f)
                quadTo(22.2f, 9.4f, 22f, 9f)
                lineTo(21.6f, 8.2f)
                quadTo(21.4f, 7.9f, 20.7f, 7.4f)
                quadTo(20.1f, 6.9f, 19.9f, 6.6f)
                quadTo(19.7f, 6.3f, 19.6f, 6f)
                lineTo(19.6f, 5.3f)
                quadTo(19.7f, 4.9f, 19.7f, 4.5f)
                quadTo(19.7f, 4.1f, 19.6f, 3.7f)
                quadTo(19.5f, 3.4f, 19.3f, 3f)
                quadTo(19.1f, 2.7f, 18.8f, 2.4f)
                quadTo(18.5f, 2.1f, 18.2f, 1.9f)
                lineTo(17.4f, 1.7f)
                quadTo(17f, 1.6f, 16.7f, 1.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 8.71f)
                lineTo(16.79f, 4.51f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 8.71f)
                lineTo(16.79f, 4.51f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 8.71f)
                lineTo(18.47f, 8.71f)
                arcTo(1.68f, 1.68f, 0f, false, true, 20.15f, 10.39f)
                lineTo(20.15f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 18.47f, 18.79f)
                lineTo(5.03f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 3.35f, 17.11f)
                lineTo(3.35f, 10.39f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.03f, 8.71f)
                moveTo(10.49f, 13.75f)
                arcTo(2.1f, 2.1f, 0f, true, true, 6.29f, 13.75f)
                arcTo(2.1f, 2.1f, 0f, true, true, 10.49f, 13.75f)
                moveTo(13.43f, 12.07f)
                lineTo(16.79f, 12.07f)
                moveTo(13.43f, 15.43f)
                lineTo(16.79f, 15.43f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.86f, 10.35f)
                lineTo(10.28f, 10.35f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(21.63f, 0.85f)
                lineTo(22.13f, 1.87f)
                lineTo(23.26f, 2.03f)
                lineTo(22.45f, 2.83f)
                lineTo(22.64f, 3.95f)
                lineTo(21.63f, 3.42f)
                lineTo(20.62f, 3.95f)
                lineTo(20.81f, 2.83f)
                lineTo(20f, 2.03f)
                lineTo(21.13f, 1.87f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(1.79f, 21.16f)
                quadTo(2.03f, 22.03f, 2.9f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.38f)
                quadTo(1.55f, 22.51f, 0.68f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.16f)
            }
        }.build()
    }

    val RefreshCw: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:RefreshCw", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(18.2f, 2.2f)
                quadTo(16.3f, 2.2f, 16f, 2.4f)
                quadTo(15.8f, 2.7f, 15.5f, 2.8f)
                quadTo(15.2f, 2.9f, 14.1f, 2.7f)
                quadTo(13f, 2.6f, 12.3f, 2.6f)
                quadTo(11.5f, 2.6f, 10.7f, 2.7f)
                quadTo(9.9f, 2.8f, 9.1f, 3.1f)
                quadTo(8.2f, 3.4f, 7.4f, 3.8f)
                quadTo(6.6f, 4.3f, 5.9f, 4.8f)
                quadTo(5.3f, 5.3f, 4.7f, 5.9f)
                quadTo(4.2f, 6.5f, 3.8f, 7.2f)
                quadTo(3.3f, 7.8f, 2.9f, 8.8f)
                quadTo(2.5f, 9.8f, 2.4f, 10.5f)
                quadTo(2.2f, 11.2f, 2.2f, 11.6f)
                quadTo(2.2f, 11.9f, 2.4f, 12.5f)
                quadTo(2.6f, 13f, 3f, 13.5f)
                lineTo(3.6f, 14.4f)
                quadTo(3.7f, 14.7f, 3.6f, 15.5f)
                quadTo(3.5f, 16.2f, 3.5f, 18.7f)
                quadTo(3.6f, 21.1f, 3.8f, 21.7f)
                quadTo(4.1f, 22.2f, 4.6f, 22.6f)
                quadTo(5f, 23f, 5.5f, 23.2f)
                quadTo(5.9f, 23.3f, 6.4f, 23.3f)
                quadTo(6.8f, 23.4f, 7.3f, 23.2f)
                quadTo(7.8f, 23.1f, 8.3f, 22.7f)
                quadTo(8.9f, 22.2f, 9.1f, 22.1f)
                quadTo(9.4f, 22f, 10.5f, 22.2f)
                quadTo(11.6f, 22.3f, 12.2f, 22.4f)
                quadTo(12.7f, 22.4f, 13.7f, 22.2f)
                quadTo(14.6f, 22.1f, 15.3f, 21.9f)
                quadTo(16f, 21.7f, 16.8f, 21.3f)
                quadTo(17.5f, 21f, 18.2f, 20.5f)
                quadTo(18.9f, 20f, 19.5f, 19.3f)
                quadTo(20.2f, 18.6f, 20.7f, 17.9f)
                quadTo(21.2f, 17.1f, 21.6f, 16.2f)
                quadTo(22f, 15.3f, 22.2f, 14.2f)
                quadTo(22.4f, 13.2f, 22.2f, 12.6f)
                quadTo(22.1f, 12f, 21.6f, 11.4f)
                quadTo(21.2f, 10.8f, 21.1f, 10.5f)
                quadTo(20.9f, 10.2f, 21f, 9.5f)
                quadTo(21.1f, 8.7f, 21.1f, 6.6f)
                lineTo(21.1f, 4f)
                quadTo(21f, 3.6f, 20.8f, 3.2f)
                quadTo(20.7f, 2.9f, 20.4f, 2.5f)
                quadTo(20.1f, 2.2f, 18.2f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.6f, 1.4f)
                quadTo(15.8f, 1.4f, 15.5f, 1.6f)
                quadTo(15.2f, 1.9f, 14.9f, 2f)
                quadTo(14.6f, 2.1f, 13.6f, 1.9f)
                quadTo(12.5f, 1.8f, 11.7f, 1.8f)
                quadTo(11f, 1.8f, 10.2f, 1.9f)
                quadTo(9.4f, 2f, 8.5f, 2.3f)
                quadTo(7.7f, 2.6f, 6.8f, 3f)
                quadTo(6f, 3.5f, 5.4f, 4f)
                quadTo(4.7f, 4.5f, 4.2f, 5.1f)
                quadTo(3.7f, 5.7f, 3.2f, 6.4f)
                quadTo(2.8f, 7f, 2.4f, 8f)
                quadTo(2f, 9f, 1.8f, 9.7f)
                quadTo(1.7f, 10.4f, 1.7f, 10.8f)
                quadTo(1.7f, 11.1f, 1.8f, 11.7f)
                quadTo(2f, 12.2f, 2.4f, 12.7f)
                quadTo(2.9f, 13.3f, 3f, 13.6f)
                quadTo(3.1f, 13.9f, 3f, 14.7f)
                quadTo(2.9f, 15.4f, 3f, 17.9f)
                quadTo(3f, 20.3f, 3.3f, 20.9f)
                quadTo(3.5f, 21.4f, 4f, 21.8f)
                quadTo(4.5f, 22.2f, 4.9f, 22.4f)
                quadTo(5.4f, 22.5f, 5.8f, 22.5f)
                quadTo(6.2f, 22.6f, 6.7f, 22.4f)
                quadTo(7.2f, 22.3f, 7.8f, 21.9f)
                quadTo(8.3f, 21.4f, 8.6f, 21.3f)
                quadTo(8.8f, 21.2f, 9.9f, 21.4f)
                quadTo(11f, 21.5f, 11.6f, 21.6f)
                quadTo(12.2f, 21.6f, 13.1f, 21.4f)
                quadTo(14.1f, 21.3f, 14.8f, 21.1f)
                quadTo(15.4f, 20.9f, 16.2f, 20.5f)
                quadTo(17f, 20.2f, 17.6f, 19.7f)
                quadTo(18.3f, 19.2f, 19f, 18.5f)
                quadTo(19.7f, 17.8f, 20.2f, 17.1f)
                quadTo(20.7f, 16.3f, 21.1f, 15.4f)
                quadTo(21.5f, 14.5f, 21.6f, 13.4f)
                quadTo(21.8f, 12.4f, 21.7f, 11.8f)
                quadTo(21.5f, 11.2f, 21.1f, 10.6f)
                quadTo(20.6f, 10f, 20.5f, 9.7f)
                quadTo(20.4f, 9.4f, 20.5f, 8.7f)
                quadTo(20.6f, 7.9f, 20.6f, 5.8f)
                quadTo(20.6f, 3.6f, 20.5f, 3.2f)
                lineTo(20.3f, 2.4f)
                quadTo(20.1f, 2.1f, 19.8f, 1.7f)
                quadTo(19.5f, 1.4f, 17.6f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 10.81f)
                arcTo(7.14f, 7.14f, 0f, false, true, 17.63f, 7.87f)
                moveTo(17.63f, 3.67f)
                lineTo(17.63f, 7.87f)
                lineTo(13.43f, 7.87f)
                moveTo(18.89f, 12.49f)
                arcTo(7.14f, 7.14f, 0f, false, true, 5.87f, 15.43f)
                moveTo(5.87f, 19.63f)
                lineTo(5.87f, 15.43f)
                lineTo(10.07f, 15.43f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 10.81f)
                arcTo(7.14f, 7.14f, 0f, false, true, 17.63f, 7.87f)
                moveTo(17.63f, 3.67f)
                lineTo(17.63f, 7.87f)
                lineTo(13.43f, 7.87f)
                moveTo(18.89f, 12.49f)
                arcTo(7.14f, 7.14f, 0f, false, true, 5.87f, 15.43f)
                moveTo(5.87f, 19.63f)
                lineTo(5.87f, 15.43f)
                lineTo(10.07f, 15.43f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.34f, 4.9f)
                lineTo(7.4f, 5.45f)
                lineTo(6.46f, 6.18f)
                moveTo(5.64f, 7.07f)
                lineTo(5.65f, 7.07f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(2.43f, 0.58f)
                quadTo(2.8f, 2.06f, 4.28f, 2.43f)
                quadTo(2.8f, 2.8f, 2.43f, 4.28f)
                quadTo(2.06f, 2.8f, 0.58f, 2.43f)
                quadTo(2.06f, 2.06f, 2.43f, 0.58f)
                moveTo(22.27f, 21.05f)
                quadTo(22.54f, 22f, 23.49f, 22.27f)
                quadTo(22.54f, 22.54f, 22.27f, 23.49f)
                quadTo(22f, 22.54f, 21.05f, 22.27f)
                quadTo(22f, 22f, 22.27f, 21.05f)
            }
        }.build()
    }

    val Repeat: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Repeat", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(16.1f, 2.2f)
                quadTo(14.8f, 2.2f, 14.4f, 2.6f)
                quadTo(13.9f, 2.9f, 13.5f, 3.6f)
                quadTo(13.1f, 4.3f, 12.7f, 4.6f)
                quadTo(12.4f, 4.8f, 10.1f, 4.9f)
                quadTo(7.8f, 4.9f, 7.3f, 5f)
                quadTo(6.8f, 5.1f, 6.3f, 5.4f)
                quadTo(5.8f, 5.6f, 5.3f, 5.9f)
                quadTo(4.9f, 6.2f, 4.4f, 6.6f)
                quadTo(4f, 7f, 3.7f, 7.4f)
                quadTo(3.4f, 7.8f, 3.2f, 8.2f)
                quadTo(3f, 8.6f, 2.8f, 9.4f)
                quadTo(2.7f, 10.2f, 2.7f, 11.2f)
                quadTo(2.6f, 12.2f, 2.7f, 12.6f)
                quadTo(2.8f, 13f, 3.1f, 13.6f)
                quadTo(3.4f, 14.2f, 3.4f, 14.4f)
                quadTo(3.4f, 14.6f, 3.1f, 15.6f)
                quadTo(2.7f, 16.5f, 2.7f, 16.8f)
                quadTo(2.6f, 17.2f, 2.7f, 17.6f)
                quadTo(2.8f, 17.9f, 2.9f, 18.3f)
                lineTo(3.3f, 18.9f)
                quadTo(3.5f, 19.2f, 5f, 20.7f)
                quadTo(6.6f, 22.2f, 7f, 22.5f)
                quadTo(7.5f, 22.8f, 8.2f, 22.9f)
                quadTo(8.8f, 22.9f, 9.4f, 22.8f)
                quadTo(10f, 22.6f, 10.4f, 22.2f)
                quadTo(10.8f, 21.8f, 11.2f, 21.2f)
                quadTo(11.6f, 20.5f, 11.9f, 20.3f)
                quadTo(12.2f, 20.1f, 14.6f, 20f)
                quadTo(16.9f, 20f, 17.8f, 19.7f)
                quadTo(18.6f, 19.4f, 19.1f, 19.1f)
                quadTo(19.6f, 18.9f, 20f, 18.5f)
                quadTo(20.4f, 18.2f, 20.8f, 17.6f)
                lineTo(21.4f, 16.6f)
                quadTo(21.6f, 16.1f, 21.8f, 15.4f)
                quadTo(21.9f, 14.7f, 21.9f, 13.7f)
                quadTo(22f, 12.6f, 21.9f, 12.3f)
                quadTo(21.8f, 11.9f, 21.5f, 11.4f)
                quadTo(21.3f, 10.9f, 21.2f, 10.6f)
                lineTo(21.2f, 10.1f)
                quadTo(21.3f, 9.8f, 21.5f, 9.4f)
                quadTo(21.7f, 9f, 21.8f, 8.6f)
                quadTo(21.9f, 8.2f, 21.9f, 7.8f)
                quadTo(21.9f, 7.4f, 21.8f, 7f)
                quadTo(21.7f, 6.6f, 21.4f, 6.2f)
                quadTo(21.1f, 5.7f, 19.4f, 4.1f)
                quadTo(17.7f, 2.4f, 17.5f, 2.3f)
                quadTo(17.4f, 2.2f, 16.1f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.5f, 1.4f)
                quadTo(14.2f, 1.4f, 13.8f, 1.8f)
                quadTo(13.4f, 2.1f, 12.9f, 2.8f)
                quadTo(12.5f, 3.5f, 12.2f, 3.8f)
                quadTo(11.8f, 4f, 9.6f, 4.1f)
                quadTo(7.3f, 4.1f, 6.8f, 4.2f)
                quadTo(6.2f, 4.3f, 5.7f, 4.6f)
                quadTo(5.2f, 4.8f, 4.8f, 5.1f)
                quadTo(4.3f, 5.4f, 3.9f, 5.8f)
                quadTo(3.5f, 6.2f, 3.2f, 6.6f)
                quadTo(2.9f, 7f, 2.7f, 7.4f)
                quadTo(2.5f, 7.8f, 2.3f, 8.6f)
                quadTo(2.1f, 9.4f, 2.1f, 10.4f)
                quadTo(2.1f, 11.4f, 2.2f, 11.8f)
                quadTo(2.3f, 12.2f, 2.5f, 12.8f)
                quadTo(2.8f, 13.4f, 2.8f, 13.6f)
                quadTo(2.9f, 13.8f, 2.5f, 14.8f)
                quadTo(2.1f, 15.7f, 2.1f, 16f)
                lineTo(2.1f, 16.8f)
                quadTo(2.2f, 17.1f, 2.4f, 17.5f)
                quadTo(2.5f, 17.8f, 2.8f, 18.1f)
                quadTo(3f, 18.4f, 4.5f, 19.9f)
                quadTo(6f, 21.4f, 6.5f, 21.7f)
                quadTo(7f, 22f, 7.6f, 22.1f)
                quadTo(8.2f, 22.1f, 8.8f, 22f)
                quadTo(9.4f, 21.8f, 9.9f, 21.4f)
                quadTo(10.3f, 21f, 10.7f, 20.4f)
                quadTo(11f, 19.7f, 11.4f, 19.5f)
                quadTo(11.7f, 19.3f, 14f, 19.2f)
                quadTo(16.3f, 19.2f, 17.2f, 18.9f)
                quadTo(18.1f, 18.6f, 18.6f, 18.3f)
                quadTo(19f, 18.1f, 19.4f, 17.7f)
                quadTo(19.8f, 17.4f, 20.2f, 16.8f)
                quadTo(20.6f, 16.3f, 20.8f, 15.8f)
                quadTo(21.1f, 15.3f, 21.2f, 14.6f)
                quadTo(21.4f, 13.9f, 21.4f, 12.9f)
                quadTo(21.4f, 11.8f, 21.3f, 11.5f)
                quadTo(21.3f, 11.1f, 21f, 10.6f)
                quadTo(20.7f, 10.1f, 20.7f, 9.8f)
                quadTo(20.6f, 9.5f, 20.7f, 9.3f)
                quadTo(20.7f, 9f, 21f, 8.6f)
                quadTo(21.2f, 8.2f, 21.3f, 7.8f)
                quadTo(21.4f, 7.4f, 21.4f, 7f)
                quadTo(21.4f, 6.6f, 21.3f, 6.2f)
                quadTo(21.1f, 5.8f, 20.8f, 5.4f)
                quadTo(20.6f, 4.9f, 18.8f, 3.3f)
                lineTo(17f, 1.5f)
                quadTo(16.8f, 1.4f, 15.5f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 11.23f)
                lineTo(5.03f, 9.97f)
                arcTo(2.94f, 2.94f, 0f, false, true, 7.97f, 7.03f)
                lineTo(18.47f, 7.03f)
                moveTo(15.53f, 4.09f)
                lineTo(18.47f, 7.03f)
                lineTo(15.53f, 9.97f)
                moveTo(18.47f, 12.07f)
                lineTo(18.47f, 13.33f)
                arcTo(2.94f, 2.94f, 0f, false, true, 15.53f, 16.27f)
                lineTo(5.03f, 16.27f)
                moveTo(7.97f, 13.33f)
                lineTo(5.03f, 16.27f)
                lineTo(7.97f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.03f, 11.23f)
                lineTo(5.03f, 9.97f)
                arcTo(2.94f, 2.94f, 0f, false, true, 7.97f, 7.03f)
                lineTo(18.47f, 7.03f)
                moveTo(15.53f, 4.09f)
                lineTo(18.47f, 7.03f)
                lineTo(15.53f, 9.97f)
                moveTo(18.47f, 12.07f)
                lineTo(18.47f, 13.33f)
                arcTo(2.94f, 2.94f, 0f, false, true, 15.53f, 16.27f)
                lineTo(5.03f, 16.27f)
                moveTo(7.97f, 13.33f)
                lineTo(5.03f, 16.27f)
                lineTo(7.97f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.17f, 6.59f)
                lineTo(6.61f, 6.78f)
                lineTo(6.08f, 7.06f)
                lineTo(5.69f, 7.36f)
                lineTo(5.27f, 7.78f)
                moveTo(4.69f, 8.83f)
                lineTo(4.7f, 8.83f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.63f, 0.58f)
                quadTo(22f, 2.06f, 23.48f, 2.43f)
                quadTo(22f, 2.8f, 21.63f, 4.28f)
                quadTo(21.26f, 2.8f, 19.78f, 2.43f)
                quadTo(21.26f, 2.06f, 21.63f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Repeat1: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Repeat1", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(16f, 2.2f)
                quadTo(13.8f, 2.2f, 13.4f, 2.9f)
                quadTo(13f, 3.6f, 12.7f, 3.8f)
                quadTo(12.3f, 4.1f, 10f, 4.1f)
                quadTo(7.7f, 4.2f, 7.2f, 4.3f)
                quadTo(6.6f, 4.5f, 6.2f, 4.7f)
                quadTo(5.7f, 4.9f, 5.3f, 5.2f)
                quadTo(4.9f, 5.5f, 4.5f, 5.9f)
                quadTo(4f, 6.3f, 3.7f, 6.9f)
                quadTo(3.3f, 7.6f, 3.1f, 8f)
                quadTo(3f, 8.4f, 2.9f, 9f)
                quadTo(2.8f, 9.7f, 2.8f, 10.9f)
                quadTo(2.8f, 12.1f, 2.9f, 12.6f)
                quadTo(3.1f, 13f, 3.5f, 13.6f)
                quadTo(3.9f, 14.1f, 4f, 14.4f)
                lineTo(4f, 15f)
                quadTo(3.9f, 15.4f, 3.5f, 15.8f)
                quadTo(3.2f, 16.2f, 3f, 16.6f)
                lineTo(2.8f, 17.4f)
                lineTo(2.8f, 18.2f)
                lineTo(3f, 19f)
                quadTo(3.1f, 19.3f, 3.4f, 19.6f)
                quadTo(3.6f, 19.9f, 5.1f, 21.3f)
                quadTo(6.5f, 22.8f, 6.9f, 23.1f)
                quadTo(7.4f, 23.4f, 8.7f, 23.3f)
                quadTo(10f, 23.3f, 10.4f, 22.9f)
                quadTo(10.9f, 22.6f, 11.3f, 21.9f)
                quadTo(11.7f, 21.2f, 12f, 21f)
                quadTo(12.3f, 20.8f, 14.6f, 20.8f)
                quadTo(16.9f, 20.7f, 17.7f, 20.4f)
                quadTo(18.6f, 20.2f, 19.2f, 19.8f)
                quadTo(19.8f, 19.4f, 20.1f, 19f)
                quadTo(20.4f, 18.7f, 20.8f, 18.2f)
                quadTo(21.2f, 17.7f, 21.4f, 17.1f)
                quadTo(21.6f, 16.5f, 21.7f, 15.8f)
                quadTo(21.8f, 15.2f, 21.8f, 14f)
                quadTo(21.8f, 12.8f, 21.7f, 12.4f)
                quadTo(21.5f, 11.9f, 21.1f, 11.4f)
                quadTo(20.7f, 10.8f, 20.7f, 10.5f)
                quadTo(20.6f, 10.2f, 20.7f, 9.8f)
                quadTo(20.7f, 9.5f, 21.1f, 9f)
                quadTo(21.5f, 8.6f, 21.6f, 8.1f)
                quadTo(21.8f, 7.7f, 21.8f, 7.2f)
                quadTo(21.8f, 6.7f, 21.7f, 6.2f)
                quadTo(21.5f, 5.7f, 21.3f, 5.4f)
                quadTo(21f, 5f, 19.6f, 3.6f)
                quadTo(18.2f, 2.2f, 16f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.5f, 1.4f)
                quadTo(13.3f, 1.4f, 12.9f, 2.1f)
                quadTo(12.5f, 2.8f, 12.1f, 3f)
                quadTo(11.8f, 3.3f, 9.4f, 3.3f)
                quadTo(7.1f, 3.4f, 6.6f, 3.5f)
                lineTo(5.6f, 3.9f)
                quadTo(5.1f, 4.1f, 4.7f, 4.4f)
                quadTo(4.3f, 4.7f, 3.9f, 5.1f)
                quadTo(3.5f, 5.5f, 3.1f, 6.1f)
                quadTo(2.7f, 6.8f, 2.6f, 7.2f)
                quadTo(2.4f, 7.6f, 2.3f, 8.2f)
                quadTo(2.2f, 8.9f, 2.2f, 10.1f)
                quadTo(2.2f, 11.3f, 2.4f, 11.8f)
                quadTo(2.6f, 12.2f, 3f, 12.8f)
                quadTo(3.4f, 13.3f, 3.4f, 13.6f)
                quadTo(3.5f, 13.9f, 3.4f, 14.2f)
                quadTo(3.3f, 14.6f, 3f, 15f)
                quadTo(2.7f, 15.4f, 2.5f, 15.8f)
                quadTo(2.3f, 16.2f, 2.3f, 16.6f)
                quadTo(2.2f, 17f, 2.3f, 17.4f)
                quadTo(2.3f, 17.8f, 2.5f, 18.2f)
                quadTo(2.6f, 18.5f, 2.8f, 18.8f)
                quadTo(3f, 19.1f, 4.5f, 20.5f)
                quadTo(6f, 22f, 6.4f, 22.3f)
                quadTo(6.8f, 22.6f, 8.1f, 22.5f)
                quadTo(9.4f, 22.5f, 9.9f, 22.1f)
                quadTo(10.3f, 21.8f, 10.7f, 21.1f)
                quadTo(11.1f, 20.4f, 11.5f, 20.2f)
                quadTo(11.8f, 20f, 14f, 20f)
                quadTo(16.3f, 19.9f, 17.2f, 19.6f)
                quadTo(18f, 19.4f, 18.6f, 19f)
                quadTo(19.3f, 18.6f, 19.6f, 18.2f)
                quadTo(19.9f, 17.9f, 20.3f, 17.4f)
                quadTo(20.6f, 16.9f, 20.8f, 16.3f)
                quadTo(21.1f, 15.7f, 21.2f, 15f)
                quadTo(21.3f, 14.4f, 21.3f, 13.2f)
                quadTo(21.3f, 12f, 21.1f, 11.6f)
                quadTo(21f, 11.1f, 20.6f, 10.6f)
                quadTo(20.2f, 10f, 20.1f, 9.7f)
                quadTo(20f, 9.4f, 20.1f, 9f)
                quadTo(20.2f, 8.7f, 20.5f, 8.2f)
                quadTo(20.9f, 7.8f, 21.1f, 7.3f)
                quadTo(21.2f, 6.9f, 21.3f, 6.4f)
                quadTo(21.3f, 5.9f, 21.1f, 5.4f)
                quadTo(21f, 4.9f, 20.7f, 4.6f)
                quadTo(20.5f, 4.2f, 19.1f, 2.8f)
                quadTo(17.7f, 1.4f, 15.5f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.15f, 10.83f)
                lineTo(5.15f, 9.18f)
                arcTo(2.89f, 2.89f, 0f, false, true, 8.04f, 6.29f)
                lineTo(18.35f, 6.29f)
                moveTo(15.46f, 3.4f)
                lineTo(18.35f, 6.29f)
                lineTo(15.46f, 9.18f)
                moveTo(18.35f, 12.48f)
                lineTo(18.35f, 14.12f)
                arcTo(2.89f, 2.89f, 0f, false, true, 15.46f, 17.01f)
                lineTo(5.15f, 17.01f)
                moveTo(8.04f, 14.12f)
                lineTo(5.15f, 17.01f)
                lineTo(8.04f, 19.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.15f, 10.83f)
                lineTo(5.15f, 9.18f)
                arcTo(2.89f, 2.89f, 0f, false, true, 8.04f, 6.29f)
                lineTo(18.35f, 6.29f)
                moveTo(15.46f, 3.4f)
                lineTo(18.35f, 6.29f)
                lineTo(15.46f, 9.18f)
                moveTo(18.35f, 12.48f)
                lineTo(18.35f, 14.12f)
                arcTo(2.89f, 2.89f, 0f, false, true, 15.46f, 17.01f)
                lineTo(5.15f, 17.01f)
                moveTo(8.04f, 14.12f)
                lineTo(5.15f, 17.01f)
                lineTo(8.04f, 19.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.16f, 5.87f)
                lineTo(6.61f, 6.07f)
                lineTo(6.17f, 6.31f)
                lineTo(5.7f, 6.68f)
                lineTo(5.31f, 7.11f)
                moveTo(4.77f, 8.19f)
                lineTo(4.78f, 8.19f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.51f, 10.41f)
                lineTo(12.16f, 9.59f)
                lineTo(12.16f, 13.71f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.51f, 10.41f)
                lineTo(12.16f, 9.59f)
                lineTo(12.16f, 13.71f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.51f, 10.41f)
                lineTo(12.16f, 9.59f)
                lineTo(12.16f, 13.71f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(21.63f, 0.55f)
                lineTo(22.13f, 1.56f)
                lineTo(23.24f, 1.72f)
                lineTo(22.44f, 2.5f)
                lineTo(22.63f, 3.61f)
                lineTo(21.63f, 3.09f)
                lineTo(20.63f, 3.61f)
                lineTo(20.82f, 2.5f)
                lineTo(20.02f, 1.72f)
                lineTo(21.13f, 1.56f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val Search: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Search", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(16.37f, 10.39f)
                arcTo(5.88f, 5.88f, 0f, true, true, 4.61f, 10.39f)
                arcTo(5.88f, 5.88f, 0f, true, true, 16.37f, 10.39f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(11f, 3.2f)
                quadTo(10.3f, 3.2f, 9.3f, 3.4f)
                quadTo(8.2f, 3.7f, 7.4f, 4.1f)
                quadTo(6.6f, 4.5f, 5.8f, 5.2f)
                quadTo(5f, 5.9f, 4.5f, 6.7f)
                quadTo(3.9f, 7.4f, 3.6f, 8.5f)
                quadTo(3.2f, 9.5f, 3.1f, 10.4f)
                quadTo(3f, 11.2f, 3.1f, 12f)
                quadTo(3.2f, 12.9f, 3.6f, 13.9f)
                quadTo(4f, 15f, 4.2f, 15.4f)
                quadTo(4.5f, 15.8f, 5f, 16.4f)
                quadTo(5.5f, 17f, 6f, 17.4f)
                lineTo(7.2f, 18.2f)
                quadTo(7.9f, 18.6f, 8.6f, 18.8f)
                quadTo(9.4f, 19f, 9.9f, 19.1f)
                quadTo(10.5f, 19.2f, 11.1f, 19.2f)
                quadTo(11.8f, 19.2f, 12.8f, 19f)
                quadTo(13.8f, 18.8f, 14f, 18.8f)
                lineTo(14.6f, 19f)
                quadTo(14.9f, 19.2f, 16.2f, 20.5f)
                quadTo(17.4f, 21.8f, 17.8f, 22f)
                quadTo(18.1f, 22.2f, 18.4f, 22.3f)
                quadTo(18.8f, 22.5f, 19.1f, 22.5f)
                lineTo(19.8f, 22.5f)
                lineTo(20.6f, 22.3f)
                quadTo(20.9f, 22.2f, 21.2f, 21.9f)
                quadTo(21.6f, 21.6f, 21.9f, 21.2f)
                quadTo(22.1f, 20.8f, 22.2f, 20.4f)
                quadTo(22.4f, 19.9f, 22.4f, 19.5f)
                quadTo(22.3f, 19f, 22.2f, 18.7f)
                quadTo(22.1f, 18.3f, 21.9f, 18f)
                quadTo(21.8f, 17.8f, 20.4f, 16.4f)
                quadTo(19.1f, 15f, 18.9f, 14.8f)
                quadTo(18.7f, 14.5f, 18.7f, 14.2f)
                quadTo(18.6f, 13.9f, 18.8f, 12.9f)
                quadTo(19f, 11.9f, 19f, 11.2f)
                quadTo(19f, 10.5f, 18.9f, 9.8f)
                quadTo(18.8f, 9.1f, 18.5f, 8.3f)
                quadTo(18.1f, 7.4f, 17.8f, 6.9f)
                quadTo(17.5f, 6.4f, 17.1f, 6f)
                quadTo(16.8f, 5.6f, 16.2f, 5.1f)
                quadTo(15.7f, 4.6f, 15.2f, 4.4f)
                quadTo(14.8f, 4.1f, 13.7f, 3.7f)
                quadTo(12.6f, 3.3f, 12.2f, 3.3f)
                quadTo(11.7f, 3.2f, 11f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.4f, 2.4f)
                quadTo(9.8f, 2.4f, 8.7f, 2.6f)
                quadTo(7.7f, 2.9f, 6.9f, 3.3f)
                quadTo(6.1f, 3.7f, 5.3f, 4.4f)
                quadTo(4.5f, 5.1f, 3.9f, 5.9f)
                quadTo(3.4f, 6.6f, 3f, 7.7f)
                quadTo(2.6f, 8.7f, 2.5f, 9.6f)
                quadTo(2.5f, 10.4f, 2.6f, 11.2f)
                quadTo(2.6f, 12.1f, 3f, 13.1f)
                quadTo(3.4f, 14.2f, 3.7f, 14.6f)
                quadTo(3.9f, 15f, 4.5f, 15.6f)
                quadTo(5f, 16.2f, 5.5f, 16.6f)
                quadTo(6f, 17f, 6.7f, 17.4f)
                quadTo(7.4f, 17.8f, 8.1f, 18f)
                quadTo(8.8f, 18.2f, 9.4f, 18.3f)
                quadTo(9.9f, 18.4f, 10.6f, 18.4f)
                quadTo(11.2f, 18.4f, 12.2f, 18.2f)
                quadTo(13.2f, 18f, 13.5f, 18f)
                quadTo(13.8f, 18.1f, 14f, 18.2f)
                quadTo(14.3f, 18.4f, 15.6f, 19.7f)
                quadTo(16.9f, 21f, 17.2f, 21.2f)
                quadTo(17.5f, 21.4f, 17.9f, 21.5f)
                quadTo(18.2f, 21.7f, 18.6f, 21.7f)
                lineTo(19.3f, 21.7f)
                quadTo(19.7f, 21.6f, 20f, 21.5f)
                quadTo(20.3f, 21.4f, 20.7f, 21.1f)
                quadTo(21f, 20.8f, 21.3f, 20.4f)
                quadTo(21.6f, 20f, 21.7f, 19.6f)
                quadTo(21.8f, 19.1f, 21.8f, 18.7f)
                quadTo(21.8f, 18.2f, 21.7f, 17.9f)
                quadTo(21.6f, 17.5f, 21.4f, 17.2f)
                quadTo(21.2f, 17f, 19.9f, 15.6f)
                lineTo(18.3f, 14f)
                lineTo(18.1f, 13.4f)
                quadTo(18.1f, 13.1f, 18.3f, 12.1f)
                quadTo(18.5f, 11.1f, 18.5f, 10.4f)
                quadTo(18.5f, 9.7f, 18.4f, 9f)
                quadTo(18.2f, 8.3f, 17.9f, 7.5f)
                quadTo(17.6f, 6.6f, 17.3f, 6.1f)
                quadTo(16.9f, 5.6f, 16.6f, 5.2f)
                lineTo(15.7f, 4.3f)
                quadTo(15.1f, 3.8f, 14.7f, 3.6f)
                quadTo(14.2f, 3.3f, 13.2f, 2.9f)
                quadTo(12.1f, 2.5f, 11.6f, 2.5f)
                quadTo(11.1f, 2.4f, 10.4f, 2.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.77f, 14.67f)
                lineTo(18.89f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.77f, 14.67f)
                lineTo(18.89f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.37f, 10.39f)
                arcTo(5.88f, 5.88f, 0f, true, true, 4.61f, 10.39f)
                arcTo(5.88f, 5.88f, 0f, true, true, 16.37f, 10.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.62f, 6.25f)
                lineTo(8.87f, 6.49f)
                lineTo(8.16f, 6.86f)
                lineTo(7.54f, 7.36f)
                lineTo(6.97f, 8.04f)
                moveTo(6.37f, 9.42f)
                lineTo(6.38f, 9.42f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.47f, 0.58f)
                quadTo(17.84f, 2.06f, 19.32f, 2.43f)
                quadTo(17.84f, 2.8f, 17.47f, 4.28f)
                quadTo(17.1f, 2.8f, 15.62f, 2.43f)
                quadTo(17.1f, 2.06f, 17.47f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Settings: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Settings", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.4f)
                quadTo(10.6f, 2.4f, 10.3f, 2.6f)
                quadTo(9.9f, 2.7f, 9.5f, 3.1f)
                quadTo(9.2f, 3.5f, 8.9f, 3.7f)
                lineTo(8.5f, 3.9f)
                lineTo(7.7f, 3.9f)
                quadTo(7.1f, 3.9f, 6.7f, 4f)
                quadTo(6.4f, 4.2f, 5.2f, 5.2f)
                quadTo(4.1f, 6.3f, 3.9f, 6.8f)
                quadTo(3.7f, 7.3f, 3.7f, 7.8f)
                quadTo(3.8f, 8.4f, 3.7f, 8.6f)
                quadTo(3.7f, 8.9f, 3.1f, 9.5f)
                quadTo(2.6f, 10.1f, 2.4f, 10.4f)
                quadTo(2.2f, 10.8f, 2.2f, 12.4f)
                quadTo(2.2f, 13.9f, 2.4f, 14.4f)
                quadTo(2.5f, 14.8f, 3f, 15.2f)
                quadTo(3.4f, 15.6f, 3.5f, 15.8f)
                quadTo(3.7f, 16f, 3.7f, 16.3f)
                quadTo(3.8f, 16.5f, 3.7f, 17f)
                quadTo(3.7f, 17.6f, 3.9f, 18f)
                quadTo(4f, 18.4f, 5.1f, 19.5f)
                quadTo(6.2f, 20.6f, 6.6f, 20.8f)
                quadTo(7f, 21f, 7.6f, 21f)
                lineTo(8.5f, 21f)
                lineTo(8.9f, 21.2f)
                lineTo(9.5f, 21.8f)
                quadTo(9.9f, 22.2f, 10.3f, 22.3f)
                quadTo(10.6f, 22.5f, 12.2f, 22.5f)
                quadTo(13.8f, 22.6f, 14.2f, 22.4f)
                quadTo(14.7f, 22.2f, 15.3f, 21.6f)
                quadTo(15.8f, 21.1f, 16.1f, 21.1f)
                quadTo(16.4f, 21f, 17f, 21f)
                quadTo(17.5f, 21f, 17.9f, 20.9f)
                quadTo(18.2f, 20.8f, 19.4f, 19.7f)
                quadTo(20.5f, 18.6f, 20.7f, 18.1f)
                quadTo(20.9f, 17.6f, 20.9f, 17f)
                quadTo(20.8f, 16.5f, 20.9f, 16.2f)
                quadTo(20.9f, 16f, 21.1f, 15.8f)
                quadTo(21.2f, 15.6f, 21.6f, 15.2f)
                quadTo(22f, 14.9f, 22.2f, 14.5f)
                quadTo(22.4f, 14.1f, 22.4f, 12.5f)
                quadTo(22.4f, 11f, 22.2f, 10.5f)
                quadTo(22f, 10f, 21.5f, 9.4f)
                quadTo(20.9f, 8.9f, 20.9f, 8.6f)
                quadTo(20.8f, 8.4f, 20.9f, 7.8f)
                quadTo(20.9f, 7.3f, 20.7f, 6.9f)
                quadTo(20.6f, 6.5f, 19.5f, 5.4f)
                quadTo(18.4f, 4.3f, 18f, 4.1f)
                quadTo(17.6f, 3.9f, 17f, 3.9f)
                quadTo(16.4f, 3.9f, 16.1f, 3.8f)
                quadTo(15.8f, 3.8f, 15.3f, 3.3f)
                quadTo(14.7f, 2.7f, 14.3f, 2.6f)
                quadTo(13.9f, 2.4f, 12.3f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 1.6f)
                quadTo(10.1f, 1.6f, 9.7f, 1.8f)
                quadTo(9.4f, 1.9f, 9f, 2.3f)
                lineTo(8.4f, 2.9f)
                quadTo(8.2f, 3f, 7.9f, 3.1f)
                lineTo(7.1f, 3.1f)
                quadTo(6.6f, 3.1f, 6.2f, 3.2f)
                quadTo(5.8f, 3.4f, 4.7f, 4.4f)
                quadTo(3.6f, 5.5f, 3.4f, 6f)
                quadTo(3.2f, 6.5f, 3.2f, 7f)
                lineTo(3.2f, 7.8f)
                quadTo(3.1f, 8.1f, 2.6f, 8.7f)
                quadTo(2f, 9.3f, 1.8f, 9.6f)
                quadTo(1.7f, 10f, 1.7f, 11.6f)
                quadTo(1.6f, 13.1f, 1.8f, 13.6f)
                quadTo(2f, 14f, 2.4f, 14.4f)
                lineTo(3f, 15f)
                quadTo(3.1f, 15.2f, 3.2f, 15.5f)
                lineTo(3.2f, 16.2f)
                quadTo(3.2f, 16.8f, 3.3f, 17.2f)
                quadTo(3.5f, 17.6f, 4.6f, 18.7f)
                quadTo(5.6f, 19.8f, 6.1f, 20f)
                quadTo(6.5f, 20.2f, 7.1f, 20.2f)
                lineTo(7.9f, 20.2f)
                quadTo(8.2f, 20.3f, 8.4f, 20.4f)
                lineTo(9f, 21f)
                quadTo(9.4f, 21.4f, 9.7f, 21.5f)
                quadTo(10.1f, 21.7f, 11.6f, 21.7f)
                quadTo(13.2f, 21.8f, 13.7f, 21.6f)
                quadTo(14.2f, 21.4f, 14.7f, 20.8f)
                quadTo(15.3f, 20.3f, 15.6f, 20.3f)
                quadTo(15.8f, 20.2f, 16.4f, 20.2f)
                quadTo(17f, 20.2f, 17.3f, 20.1f)
                quadTo(17.7f, 20f, 18.8f, 18.9f)
                quadTo(19.9f, 17.8f, 20.1f, 17.3f)
                quadTo(20.3f, 16.8f, 20.3f, 16.2f)
                lineTo(20.3f, 15.4f)
                lineTo(20.5f, 15f)
                quadTo(20.7f, 14.8f, 21f, 14.4f)
                quadTo(21.4f, 14.1f, 21.6f, 13.7f)
                quadTo(21.8f, 13.3f, 21.8f, 11.7f)
                quadTo(21.8f, 10.2f, 21.6f, 9.7f)
                quadTo(21.4f, 9.2f, 20.9f, 8.6f)
                quadTo(20.4f, 8.1f, 20.3f, 7.8f)
                lineTo(20.3f, 7f)
                quadTo(20.3f, 6.5f, 20.2f, 6.1f)
                quadTo(20f, 5.7f, 18.9f, 4.6f)
                quadTo(17.8f, 3.5f, 17.4f, 3.3f)
                quadTo(17f, 3.1f, 16.4f, 3.1f)
                quadTo(15.8f, 3.1f, 15.6f, 3f)
                quadTo(15.3f, 3f, 14.7f, 2.5f)
                quadTo(14.2f, 1.9f, 13.8f, 1.8f)
                quadTo(13.4f, 1.6f, 11.7f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(17.62f, 10.19f)
                lineTo(19.73f, 10.52f)
                lineTo(19.73f, 12.78f)
                lineTo(17.62f, 13.11f)
                arcTo(6f, 6f, 0f, false, true, 16.93f, 14.77f)
                lineTo(18.2f, 16.49f)
                lineTo(16.59f, 18.1f)
                lineTo(14.87f, 16.83f)
                arcTo(6f, 6f, 0f, false, true, 13.21f, 17.52f)
                lineTo(12.88f, 19.63f)
                lineTo(10.62f, 19.63f)
                lineTo(10.29f, 17.52f)
                arcTo(6f, 6f, 0f, false, true, 8.63f, 16.83f)
                lineTo(6.91f, 18.1f)
                lineTo(5.3f, 16.49f)
                lineTo(6.57f, 14.77f)
                arcTo(6f, 6f, 0f, false, true, 5.88f, 13.11f)
                lineTo(3.77f, 12.78f)
                lineTo(3.77f, 10.52f)
                lineTo(5.88f, 10.19f)
                arcTo(6f, 6f, 0f, false, true, 6.57f, 8.53f)
                lineTo(5.3f, 6.81f)
                lineTo(6.91f, 5.2f)
                lineTo(8.63f, 6.47f)
                arcTo(6f, 6f, 0f, false, true, 10.29f, 5.78f)
                lineTo(10.62f, 3.67f)
                lineTo(12.88f, 3.67f)
                lineTo(13.21f, 5.78f)
                arcTo(6f, 6f, 0f, false, true, 14.87f, 6.47f)
                lineTo(16.59f, 5.2f)
                lineTo(18.2f, 6.81f)
                lineTo(16.93f, 8.53f)
                arcTo(6f, 6f, 0f, false, true, 17.62f, 10.19f)
                moveTo(14.27f, 11.65f)
                arcTo(2.52f, 2.52f, 0f, true, true, 9.23f, 11.65f)
                arcTo(2.52f, 2.52f, 0f, true, true, 14.27f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(17.62f, 10.19f)
                lineTo(19.73f, 10.52f)
                lineTo(19.73f, 12.78f)
                lineTo(17.62f, 13.11f)
                arcTo(6f, 6f, 0f, false, true, 16.93f, 14.77f)
                lineTo(18.2f, 16.49f)
                lineTo(16.59f, 18.1f)
                lineTo(14.87f, 16.83f)
                arcTo(6f, 6f, 0f, false, true, 13.21f, 17.52f)
                lineTo(12.88f, 19.63f)
                lineTo(10.62f, 19.63f)
                lineTo(10.29f, 17.52f)
                arcTo(6f, 6f, 0f, false, true, 8.63f, 16.83f)
                lineTo(6.91f, 18.1f)
                lineTo(5.3f, 16.49f)
                lineTo(6.57f, 14.77f)
                arcTo(6f, 6f, 0f, false, true, 5.88f, 13.11f)
                lineTo(3.77f, 12.78f)
                lineTo(3.77f, 10.52f)
                lineTo(5.88f, 10.19f)
                arcTo(6f, 6f, 0f, false, true, 6.57f, 8.53f)
                lineTo(5.3f, 6.81f)
                lineTo(6.91f, 5.2f)
                lineTo(8.63f, 6.47f)
                arcTo(6f, 6f, 0f, false, true, 10.29f, 5.78f)
                lineTo(10.62f, 3.67f)
                lineTo(12.88f, 3.67f)
                lineTo(13.21f, 5.78f)
                arcTo(6f, 6f, 0f, false, true, 14.87f, 6.47f)
                lineTo(16.59f, 5.2f)
                lineTo(18.2f, 6.81f)
                lineTo(16.93f, 8.53f)
                arcTo(6f, 6f, 0f, false, true, 17.62f, 10.19f)
                moveTo(14.27f, 11.65f)
                arcTo(2.52f, 2.52f, 0f, true, true, 9.23f, 11.65f)
                arcTo(2.52f, 2.52f, 0f, true, true, 14.27f, 11.65f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.44f, 6.94f)
                lineTo(10.95f, 7.26f)
                lineTo(10.02f, 7.61f)
                lineTo(9.21f, 7.98f)
                lineTo(8.82f, 8.08f)
                lineTo(8.44f, 8.09f)
                moveTo(8.04f, 9.25f)
                lineTo(8.05f, 9.25f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Share2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Share2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(7.55f, 9.97f)
                lineTo(15.95f, 9.97f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.63f, 11.65f)
                lineTo(17.63f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, true, 15.95f, 19.21f)
                lineTo(7.55f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 5.87f, 17.53f)
                lineTo(5.87f, 11.65f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.55f, 9.97f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.2f)
                quadTo(11f, 2.2f, 10.7f, 2.5f)
                quadTo(10.3f, 2.7f, 8.6f, 4.4f)
                quadTo(7f, 6.1f, 6.8f, 6.6f)
                quadTo(6.5f, 7f, 6.5f, 7.7f)
                quadTo(6.4f, 8.4f, 6.3f, 8.6f)
                quadTo(6.2f, 8.9f, 5.7f, 9.5f)
                quadTo(5.1f, 10.1f, 4.8f, 10.6f)
                quadTo(4.5f, 11f, 4.4f, 11.8f)
                quadTo(4.3f, 12.5f, 4.3f, 15.4f)
                quadTo(4.3f, 18.4f, 4.4f, 19f)
                quadTo(4.5f, 19.7f, 4.8f, 20.2f)
                quadTo(5f, 20.6f, 5.4f, 21f)
                quadTo(5.7f, 21.3f, 6f, 21.5f)
                quadTo(6.4f, 21.8f, 6.9f, 21.9f)
                quadTo(7.4f, 22.1f, 12f, 22.1f)
                quadTo(16.6f, 22.2f, 17.2f, 22f)
                quadTo(17.8f, 21.9f, 18.1f, 21.8f)
                quadTo(18.5f, 21.6f, 18.9f, 21.2f)
                quadTo(19.4f, 20.9f, 19.6f, 20.5f)
                quadTo(19.9f, 20.1f, 20.1f, 19.6f)
                lineTo(20.3f, 18.8f)
                lineTo(20.3f, 15.4f)
                quadTo(20.3f, 12.5f, 20.2f, 11.8f)
                quadTo(20.1f, 11.2f, 19.8f, 10.6f)
                quadTo(19.5f, 10.1f, 18.9f, 9.5f)
                quadTo(18.4f, 8.9f, 18.3f, 8.6f)
                quadTo(18.2f, 8.3f, 18.1f, 7.7f)
                quadTo(18.1f, 7.1f, 17.9f, 6.6f)
                quadTo(17.7f, 6.2f, 16.1f, 4.5f)
                quadTo(14.5f, 2.9f, 14f, 2.6f)
                quadTo(13.6f, 2.2f, 12.3f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.4f)
                quadTo(10.5f, 1.4f, 10.1f, 1.7f)
                quadTo(9.8f, 1.9f, 8.1f, 3.6f)
                quadTo(6.4f, 5.3f, 6.2f, 5.8f)
                quadTo(6f, 6.2f, 5.9f, 6.9f)
                quadTo(5.9f, 7.6f, 5.8f, 7.8f)
                quadTo(5.7f, 8.1f, 5.1f, 8.7f)
                quadTo(4.5f, 9.3f, 4.3f, 9.8f)
                quadTo(4f, 10.2f, 3.9f, 11f)
                quadTo(3.7f, 11.7f, 3.7f, 14.6f)
                quadTo(3.7f, 17.6f, 3.8f, 18.2f)
                quadTo(4f, 18.9f, 4.2f, 19.4f)
                lineTo(4.8f, 20.2f)
                quadTo(5.1f, 20.5f, 5.5f, 20.7f)
                quadTo(5.9f, 21f, 6.4f, 21.1f)
                quadTo(6.9f, 21.3f, 11.5f, 21.3f)
                quadTo(16.1f, 21.4f, 16.6f, 21.2f)
                quadTo(17.2f, 21.1f, 17.6f, 21f)
                quadTo(17.9f, 20.8f, 18.4f, 20.4f)
                quadTo(18.8f, 20.1f, 19.1f, 19.7f)
                quadTo(19.4f, 19.3f, 19.5f, 18.8f)
                quadTo(19.7f, 18.4f, 19.7f, 18f)
                quadTo(19.8f, 17.5f, 19.8f, 14.6f)
                quadTo(19.8f, 11.7f, 19.7f, 11f)
                quadTo(19.6f, 10.4f, 19.3f, 9.8f)
                quadTo(19f, 9.3f, 18.4f, 8.7f)
                quadTo(17.8f, 8.1f, 17.7f, 7.8f)
                quadTo(17.6f, 7.5f, 17.6f, 6.9f)
                quadTo(17.6f, 6.3f, 17.3f, 5.8f)
                quadTo(17.1f, 5.4f, 15.5f, 3.7f)
                quadTo(13.9f, 2.1f, 13.5f, 1.8f)
                quadTo(13f, 1.4f, 11.8f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.81f, 7.03f)
                lineTo(11.75f, 4.09f)
                lineTo(14.69f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.81f, 7.03f)
                lineTo(11.75f, 4.09f)
                lineTo(14.69f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 9.97f)
                lineTo(7.55f, 9.97f)
                arcTo(1.68f, 1.68f, 0f, false, false, 5.87f, 11.65f)
                lineTo(5.87f, 17.53f)
                arcTo(1.68f, 1.68f, 0f, false, false, 7.55f, 19.21f)
                lineTo(15.95f, 19.21f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.63f, 17.53f)
                lineTo(17.63f, 11.65f)
                arcTo(1.68f, 1.68f, 0f, false, false, 15.95f, 9.97f)
                lineTo(14.27f, 9.97f)
                moveTo(11.75f, 14.17f)
                lineTo(11.75f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.9f, 11.46f)
                lineTo(9.33f, 11.59f)
                lineTo(8.03f, 11.62f)
                lineTo(7.76f, 11.66f)
                lineTo(7.63f, 11.74f)
                lineTo(7.55f, 11.87f)
                lineTo(7.51f, 12.43f)
                moveTo(7.51f, 13.94f)
                lineTo(7.52f, 13.94f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(17.79f, 0.58f)
                quadTo(18.16f, 2.06f, 19.64f, 2.43f)
                quadTo(18.16f, 2.8f, 17.79f, 4.28f)
                quadTo(17.42f, 2.8f, 15.94f, 2.43f)
                quadTo(17.42f, 2.06f, 17.79f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Shuffle: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Shuffle", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(16.9f, 2.2f)
                quadTo(15.7f, 2.2f, 15.3f, 2.5f)
                quadTo(15f, 2.7f, 14.7f, 3.1f)
                quadTo(14.4f, 3.4f, 14.2f, 3.8f)
                quadTo(14.1f, 4.2f, 14f, 4.7f)
                quadTo(13.9f, 5.2f, 13.8f, 5.4f)
                quadTo(13.7f, 5.7f, 12.9f, 6.3f)
                quadTo(12.1f, 6.8f, 11.6f, 6.8f)
                quadTo(11.2f, 6.8f, 10.1f, 6.1f)
                quadTo(9f, 5.4f, 8.4f, 5.2f)
                lineTo(7.4f, 5f)
                quadTo(6.9f, 4.9f, 5.8f, 4.9f)
                lineTo(4.3f, 4.9f)
                quadTo(3.9f, 5f, 3.5f, 5.2f)
                quadTo(3.1f, 5.4f, 2.7f, 5.7f)
                quadTo(2.4f, 6.1f, 2.2f, 6.4f)
                quadTo(2f, 6.8f, 2f, 7.8f)
                quadTo(2f, 8.9f, 2.2f, 9.3f)
                quadTo(2.5f, 9.8f, 2.9f, 10f)
                quadTo(3.2f, 10.3f, 3.6f, 10.5f)
                quadTo(4f, 10.7f, 5.1f, 10.7f)
                quadTo(6.2f, 10.8f, 6.5f, 10.9f)
                quadTo(6.7f, 10.9f, 7.1f, 11.3f)
                quadTo(7.5f, 11.6f, 7.6f, 12f)
                quadTo(7.7f, 12.4f, 7.6f, 12.8f)
                quadTo(7.5f, 13.2f, 7.2f, 13.6f)
                quadTo(6.8f, 13.9f, 6.5f, 14f)
                quadTo(6.2f, 14.1f, 5.4f, 14.1f)
                quadTo(4.6f, 14.1f, 4.2f, 14.2f)
                quadTo(3.8f, 14.3f, 3.4f, 14.5f)
                quadTo(3f, 14.7f, 2.6f, 15.1f)
                quadTo(2.3f, 15.4f, 2.2f, 15.7f)
                quadTo(2f, 16f, 2f, 17f)
                quadTo(2f, 18.1f, 2.2f, 18.4f)
                quadTo(2.4f, 18.8f, 2.7f, 19.1f)
                quadTo(3f, 19.4f, 3.3f, 19.6f)
                quadTo(3.6f, 19.8f, 4f, 19.9f)
                quadTo(4.4f, 20f, 5.8f, 20f)
                quadTo(7.3f, 20f, 8.2f, 19.7f)
                quadTo(9.2f, 19.4f, 10.2f, 18.7f)
                quadTo(11.1f, 18.1f, 11.6f, 18.1f)
                quadTo(12f, 18.1f, 12.2f, 18.2f)
                quadTo(12.5f, 18.3f, 13.1f, 18.8f)
                quadTo(13.7f, 19.3f, 13.8f, 19.5f)
                lineTo(14.1f, 20.4f)
                quadTo(14.2f, 21.1f, 14.5f, 21.6f)
                quadTo(14.8f, 22.1f, 15.3f, 22.4f)
                quadTo(15.8f, 22.7f, 16.4f, 22.8f)
                quadTo(17f, 23f, 17.4f, 22.9f)
                quadTo(17.9f, 22.8f, 18.3f, 22.6f)
                quadTo(18.8f, 22.3f, 20.5f, 20.6f)
                quadTo(22.2f, 18.8f, 22.4f, 18.5f)
                quadTo(22.6f, 18.2f, 22.7f, 17.9f)
                quadTo(22.8f, 17.5f, 22.8f, 17.2f)
                quadTo(22.8f, 16.8f, 22.7f, 16.4f)
                quadTo(22.6f, 16.1f, 22.4f, 15.6f)
                quadTo(22.1f, 15.1f, 21.2f, 14.2f)
                quadTo(20.3f, 13.3f, 20.1f, 12.9f)
                quadTo(20f, 12.5f, 20.2f, 12f)
                quadTo(20.3f, 11.6f, 21.2f, 10.7f)
                quadTo(22.1f, 9.8f, 22.3f, 9.4f)
                quadTo(22.5f, 9f, 22.7f, 8.5f)
                quadTo(22.8f, 7.9f, 22.7f, 7.3f)
                quadTo(22.6f, 6.7f, 22.3f, 6.3f)
                quadTo(22f, 5.8f, 20.2f, 4.1f)
                quadTo(18.5f, 2.4f, 18.3f, 2.3f)
                quadTo(18.2f, 2.2f, 16.9f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.4f, 1.4f)
                quadTo(15.1f, 1.4f, 14.8f, 1.7f)
                quadTo(14.4f, 1.9f, 14.1f, 2.3f)
                quadTo(13.8f, 2.6f, 13.7f, 3f)
                quadTo(13.5f, 3.4f, 13.4f, 3.9f)
                quadTo(13.4f, 4.4f, 13.2f, 4.6f)
                quadTo(13.1f, 4.9f, 12.3f, 5.5f)
                quadTo(11.5f, 6f, 11.1f, 6f)
                quadTo(10.6f, 6f, 9.5f, 5.3f)
                quadTo(8.4f, 4.6f, 7.9f, 4.4f)
                quadTo(7.4f, 4.3f, 6.8f, 4.2f)
                quadTo(6.3f, 4.1f, 5.2f, 4.1f)
                lineTo(3.8f, 4.1f)
                quadTo(3.4f, 4.2f, 3f, 4.4f)
                quadTo(2.6f, 4.6f, 2.2f, 4.9f)
                quadTo(1.8f, 5.3f, 1.6f, 5.6f)
                quadTo(1.4f, 6f, 1.4f, 7f)
                quadTo(1.4f, 8.1f, 1.7f, 8.5f)
                quadTo(2f, 9f, 2.3f, 9.2f)
                quadTo(2.6f, 9.5f, 3f, 9.7f)
                quadTo(3.4f, 9.9f, 4.6f, 9.9f)
                quadTo(5.7f, 10f, 5.9f, 10.1f)
                quadTo(6.2f, 10.1f, 6.5f, 10.5f)
                quadTo(6.9f, 10.8f, 7.1f, 11.2f)
                quadTo(7.2f, 11.6f, 7.1f, 12f)
                quadTo(7f, 12.4f, 6.6f, 12.8f)
                quadTo(6.2f, 13.1f, 6f, 13.2f)
                quadTo(5.7f, 13.3f, 4.8f, 13.3f)
                quadTo(4f, 13.3f, 3.6f, 13.4f)
                quadTo(3.3f, 13.5f, 2.8f, 13.7f)
                quadTo(2.4f, 13.9f, 2.1f, 14.3f)
                quadTo(1.8f, 14.6f, 1.6f, 14.9f)
                quadTo(1.4f, 15.2f, 1.4f, 16.2f)
                quadTo(1.4f, 17.3f, 1.6f, 17.6f)
                quadTo(1.8f, 18f, 2.1f, 18.3f)
                quadTo(2.4f, 18.6f, 2.7f, 18.8f)
                quadTo(3f, 19f, 3.4f, 19.1f)
                quadTo(3.8f, 19.2f, 5.3f, 19.2f)
                quadTo(6.7f, 19.2f, 7.7f, 18.9f)
                quadTo(8.7f, 18.6f, 9.6f, 17.9f)
                quadTo(10.6f, 17.3f, 11f, 17.3f)
                quadTo(11.4f, 17.3f, 11.7f, 17.4f)
                quadTo(11.9f, 17.5f, 12.5f, 18f)
                quadTo(13.2f, 18.5f, 13.3f, 18.7f)
                quadTo(13.4f, 19f, 13.5f, 19.6f)
                quadTo(13.6f, 20.3f, 14f, 20.8f)
                quadTo(14.3f, 21.3f, 14.7f, 21.6f)
                quadTo(15.2f, 21.9f, 15.8f, 22f)
                quadTo(16.4f, 22.2f, 16.9f, 22.1f)
                quadTo(17.4f, 22f, 17.8f, 21.8f)
                quadTo(18.2f, 21.5f, 20f, 19.8f)
                quadTo(21.7f, 18f, 21.9f, 17.7f)
                lineTo(22.1f, 17.1f)
                quadTo(22.2f, 16.7f, 22.2f, 16.4f)
                lineTo(22.2f, 15.6f)
                quadTo(22.1f, 15.3f, 21.8f, 14.8f)
                quadTo(21.5f, 14.3f, 20.6f, 13.4f)
                quadTo(19.7f, 12.5f, 19.6f, 12.1f)
                quadTo(19.5f, 11.7f, 19.6f, 11.2f)
                quadTo(19.8f, 10.8f, 20.6f, 9.9f)
                quadTo(21.5f, 9f, 21.8f, 8.6f)
                quadTo(22f, 8.2f, 22.1f, 7.7f)
                quadTo(22.3f, 7.1f, 22.1f, 6.5f)
                quadTo(22f, 5.9f, 21.7f, 5.5f)
                quadTo(21.4f, 5f, 19.7f, 3.3f)
                quadTo(17.9f, 1.6f, 17.8f, 1.5f)
                quadTo(17.6f, 1.4f, 16.4f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 16.27f)
                lineTo(5.87f, 16.27f)
                curveTo(10.49f, 16.27f, 11.75f, 7.03f, 16.37f, 7.03f)
                lineTo(19.31f, 7.03f)
                moveTo(16.37f, 4.09f)
                lineTo(19.31f, 7.03f)
                lineTo(16.37f, 9.97f)
                moveTo(4.19f, 7.03f)
                lineTo(5.87f, 7.03f)
                curveTo(7.35f, 7.03f, 8.48f, 7.98f, 9.49f, 9.26f)
                moveTo(12.75f, 14.04f)
                curveTo(13.76f, 15.32f, 14.89f, 16.27f, 16.37f, 16.27f)
                lineTo(19.31f, 16.27f)
                moveTo(16.37f, 13.33f)
                lineTo(19.31f, 16.27f)
                lineTo(16.37f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 16.27f)
                lineTo(5.87f, 16.27f)
                curveTo(10.49f, 16.27f, 11.75f, 7.03f, 16.37f, 7.03f)
                lineTo(19.31f, 7.03f)
                moveTo(16.37f, 4.09f)
                lineTo(19.31f, 7.03f)
                lineTo(16.37f, 9.97f)
                moveTo(4.19f, 7.03f)
                lineTo(5.87f, 7.03f)
                curveTo(7.35f, 7.03f, 8.48f, 7.98f, 9.49f, 9.26f)
                moveTo(12.75f, 14.04f)
                curveTo(13.76f, 15.32f, 14.89f, 16.27f, 16.37f, 16.27f)
                lineTo(19.31f, 16.27f)
                moveTo(16.37f, 13.33f)
                lineTo(19.31f, 16.27f)
                lineTo(16.37f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.99f, 6.75f)
                lineTo(14.04f, 7.26f)
                lineTo(13.13f, 8.02f)
                moveTo(12.33f, 8.93f)
                lineTo(12.34f, 8.93f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.63f, 0.46f)
                quadTo(21.96f, 1.78f, 23.28f, 2.11f)
                quadTo(21.96f, 2.44f, 21.63f, 3.76f)
                quadTo(21.3f, 2.44f, 19.98f, 2.11f)
                quadTo(21.3f, 1.78f, 21.63f, 0.46f)
                moveTo(1.79f, 21.18f)
                quadTo(2.03f, 22.03f, 2.88f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.36f)
                quadTo(1.55f, 22.51f, 0.7f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.18f)
            }
        }.build()
    }

    val SlidersHorizontal: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:SlidersHorizontal", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(14.8f, 3.2f)
                quadTo(14.3f, 3.2f, 13.8f, 3.3f)
                quadTo(13.2f, 3.5f, 12.6f, 3.9f)
                quadTo(11.9f, 4.3f, 11.6f, 4.4f)
                quadTo(11.4f, 4.5f, 7.8f, 4.5f)
                quadTo(4.2f, 4.5f, 3.6f, 4.7f)
                quadTo(3.1f, 5f, 2.7f, 5.4f)
                quadTo(2.3f, 5.8f, 2.1f, 6.1f)
                quadTo(2f, 6.4f, 2f, 7.4f)
                quadTo(2f, 8.4f, 2.2f, 8.9f)
                quadTo(2.5f, 9.4f, 2.5f, 9.7f)
                quadTo(2.6f, 10f, 2.3f, 10.7f)
                quadTo(2f, 11.4f, 2f, 12.3f)
                lineTo(2f, 13.4f)
                quadTo(2f, 13.5f, 2.2f, 14f)
                quadTo(2.5f, 14.4f, 2.5f, 14.7f)
                quadTo(2.6f, 15f, 2.5f, 15.2f)
                quadTo(2.5f, 15.4f, 2.2f, 16f)
                quadTo(2f, 16.5f, 2f, 17.5f)
                quadTo(2f, 18.5f, 2.2f, 18.9f)
                quadTo(2.4f, 19.3f, 2.8f, 19.6f)
                quadTo(3.1f, 19.9f, 3.4f, 20.1f)
                quadTo(3.8f, 20.3f, 4.1f, 20.3f)
                quadTo(4.5f, 20.4f, 7.3f, 20.4f)
                quadTo(10.2f, 20.5f, 11.1f, 21f)
                quadTo(12.1f, 21.5f, 12.6f, 21.6f)
                quadTo(13f, 21.7f, 13.4f, 21.7f)
                quadTo(13.8f, 21.7f, 14.5f, 21.6f)
                quadTo(15.2f, 21.4f, 16f, 20.9f)
                quadTo(16.9f, 20.5f, 18.4f, 20.5f)
                quadTo(20f, 20.4f, 20.4f, 20.4f)
                quadTo(20.7f, 20.3f, 21.2f, 20.1f)
                lineTo(22f, 19.5f)
                quadTo(22.3f, 19.1f, 22.5f, 18.7f)
                quadTo(22.7f, 18.3f, 22.7f, 17.9f)
                quadTo(22.8f, 17.5f, 22.7f, 17f)
                quadTo(22.7f, 16.6f, 22.4f, 16f)
                quadTo(22.1f, 15.5f, 22.1f, 15.2f)
                quadTo(22f, 15f, 22.1f, 14.7f)
                quadTo(22.1f, 14.4f, 22.4f, 13.9f)
                quadTo(22.7f, 13.4f, 22.7f, 13f)
                quadTo(22.8f, 12.6f, 22.7f, 12.1f)
                quadTo(22.7f, 11.6f, 22.3f, 10.8f)
                quadTo(22f, 10f, 22.1f, 9.7f)
                quadTo(22.1f, 9.4f, 22.3f, 9f)
                quadTo(22.6f, 8.6f, 22.7f, 8.2f)
                quadTo(22.8f, 7.8f, 22.8f, 7.3f)
                quadTo(22.8f, 6.9f, 22.6f, 6.5f)
                quadTo(22.5f, 6.1f, 22.2f, 5.6f)
                quadTo(21.8f, 5.2f, 21.3f, 4.9f)
                quadTo(20.9f, 4.6f, 20.5f, 4.6f)
                quadTo(20.1f, 4.5f, 19.1f, 4.4f)
                quadTo(18.2f, 4.4f, 17.2f, 3.9f)
                quadTo(16.2f, 3.4f, 15.8f, 3.3f)
                quadTo(15.4f, 3.2f, 14.8f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.3f, 2.4f)
                quadTo(13.8f, 2.4f, 13.2f, 2.5f)
                quadTo(12.6f, 2.7f, 12f, 3.1f)
                quadTo(11.4f, 3.5f, 11.1f, 3.6f)
                quadTo(10.8f, 3.7f, 7.2f, 3.7f)
                quadTo(3.6f, 3.7f, 3.1f, 3.9f)
                quadTo(2.6f, 4.2f, 2.2f, 4.6f)
                quadTo(1.7f, 5f, 1.6f, 5.3f)
                quadTo(1.4f, 5.6f, 1.4f, 6.6f)
                quadTo(1.4f, 7.6f, 1.7f, 8.1f)
                quadTo(2f, 8.6f, 2f, 8.9f)
                quadTo(2f, 9.2f, 1.7f, 9.9f)
                quadTo(1.4f, 10.6f, 1.4f, 11.5f)
                lineTo(1.4f, 12.6f)
                quadTo(1.4f, 12.7f, 1.7f, 13.2f)
                quadTo(1.9f, 13.6f, 2f, 13.9f)
                lineTo(2f, 14.4f)
                quadTo(2f, 14.6f, 1.7f, 15.2f)
                quadTo(1.4f, 15.7f, 1.4f, 16.7f)
                quadTo(1.4f, 17.7f, 1.6f, 18.1f)
                quadTo(1.8f, 18.5f, 2.2f, 18.8f)
                quadTo(2.6f, 19.1f, 2.9f, 19.3f)
                quadTo(3.2f, 19.5f, 3.6f, 19.5f)
                quadTo(3.9f, 19.6f, 6.8f, 19.6f)
                quadTo(9.6f, 19.7f, 10.6f, 20.2f)
                quadTo(11.5f, 20.7f, 12f, 20.8f)
                quadTo(12.5f, 20.9f, 12.9f, 20.9f)
                quadTo(13.3f, 20.9f, 14f, 20.8f)
                quadTo(14.6f, 20.6f, 15.5f, 20.1f)
                quadTo(16.3f, 19.7f, 17.9f, 19.7f)
                quadTo(19.4f, 19.6f, 19.8f, 19.6f)
                quadTo(20.2f, 19.5f, 20.6f, 19.3f)
                quadTo(21.1f, 19f, 21.4f, 18.7f)
                quadTo(21.8f, 18.3f, 22f, 17.9f)
                lineTo(22.2f, 17.1f)
                quadTo(22.3f, 16.7f, 22.2f, 16.2f)
                quadTo(22.1f, 15.8f, 21.8f, 15.2f)
                quadTo(21.6f, 14.7f, 21.5f, 14.4f)
                lineTo(21.5f, 13.9f)
                quadTo(21.6f, 13.6f, 21.8f, 13.1f)
                quadTo(22.1f, 12.6f, 22.2f, 12.2f)
                quadTo(22.3f, 11.8f, 22.2f, 11.3f)
                quadTo(22.1f, 10.8f, 21.8f, 10f)
                quadTo(21.5f, 9.2f, 21.5f, 8.9f)
                quadTo(21.5f, 8.6f, 21.8f, 8.2f)
                quadTo(22f, 7.8f, 22.1f, 7.4f)
                quadTo(22.2f, 7f, 22.2f, 6.5f)
                quadTo(22.2f, 6.1f, 22.1f, 5.7f)
                quadTo(21.9f, 5.3f, 21.6f, 4.8f)
                quadTo(21.3f, 4.4f, 20.8f, 4.1f)
                quadTo(20.3f, 3.8f, 19.9f, 3.8f)
                quadTo(19.5f, 3.7f, 18.6f, 3.6f)
                quadTo(17.6f, 3.6f, 16.6f, 3.1f)
                quadTo(15.6f, 2.6f, 15.2f, 2.5f)
                quadTo(14.8f, 2.4f, 14.3f, 2.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 6.61f)
                lineTo(12.17f, 6.61f)
                moveTo(16.37f, 6.61f)
                lineTo(19.31f, 6.61f)
                moveTo(4.19f, 11.65f)
                lineTo(7.13f, 11.65f)
                moveTo(11.33f, 11.65f)
                lineTo(19.31f, 11.65f)
                moveTo(4.19f, 16.69f)
                lineTo(10.91f, 16.69f)
                moveTo(15.11f, 16.69f)
                lineTo(19.31f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 6.61f)
                lineTo(12.17f, 6.61f)
                moveTo(16.37f, 6.61f)
                lineTo(19.31f, 6.61f)
                moveTo(4.19f, 11.65f)
                lineTo(7.13f, 11.65f)
                moveTo(11.33f, 11.65f)
                lineTo(19.31f, 11.65f)
                moveTo(4.19f, 16.69f)
                lineTo(10.91f, 16.69f)
                moveTo(15.11f, 16.69f)
                lineTo(19.31f, 16.69f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(16.37f, 6.61f)
                arcTo(2.1f, 2.1f, 0f, true, true, 12.17f, 6.61f)
                arcTo(2.1f, 2.1f, 0f, true, true, 16.37f, 6.61f)
                moveTo(11.33f, 11.65f)
                arcTo(2.1f, 2.1f, 0f, true, true, 7.13f, 11.65f)
                arcTo(2.1f, 2.1f, 0f, true, true, 11.33f, 11.65f)
                moveTo(15.11f, 16.69f)
                arcTo(2.1f, 2.1f, 0f, true, true, 10.91f, 16.69f)
                arcTo(2.1f, 2.1f, 0f, true, true, 15.11f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.37f, 6.61f)
                arcTo(2.1f, 2.1f, 0f, true, true, 12.17f, 6.61f)
                arcTo(2.1f, 2.1f, 0f, true, true, 16.37f, 6.61f)
                moveTo(11.33f, 11.65f)
                arcTo(2.1f, 2.1f, 0f, true, true, 7.13f, 11.65f)
                arcTo(2.1f, 2.1f, 0f, true, true, 11.33f, 11.65f)
                moveTo(15.11f, 16.69f)
                arcTo(2.1f, 2.1f, 0f, true, true, 10.91f, 16.69f)
                arcTo(2.1f, 2.1f, 0f, true, true, 15.11f, 16.69f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(21.63f, 0.6f)
                lineTo(22.11f, 1.58f)
                lineTo(23.19f, 1.73f)
                lineTo(22.41f, 2.49f)
                lineTo(22.59f, 3.56f)
                lineTo(21.63f, 3.06f)
                lineTo(20.67f, 3.56f)
                lineTo(20.85f, 2.49f)
                lineTo(20.07f, 1.73f)
                lineTo(21.15f, 1.58f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(1.79f, 21.21f)
                quadTo(2.02f, 22.04f, 2.85f, 22.27f)
                quadTo(2.02f, 22.5f, 1.79f, 23.33f)
                quadTo(1.56f, 22.5f, 0.73f, 22.27f)
                quadTo(1.56f, 22.04f, 1.79f, 21.21f)
            }
        }.build()
    }

    val Smartphone: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Smartphone", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12f, 2.4f)
                quadTo(8.6f, 2.4f, 8f, 2.6f)
                quadTo(7.4f, 2.8f, 6.9f, 3.2f)
                quadTo(6.4f, 3.5f, 6f, 4.1f)
                quadTo(5.6f, 4.6f, 5.4f, 5.2f)
                quadTo(5.2f, 5.8f, 5.1f, 12.1f)
                quadTo(5.1f, 18.4f, 5.3f, 19.2f)
                quadTo(5.4f, 19.9f, 5.7f, 20.4f)
                quadTo(5.9f, 20.8f, 6.2f, 21.2f)
                lineTo(7f, 21.8f)
                quadTo(7.5f, 22.2f, 8f, 22.3f)
                quadTo(8.5f, 22.5f, 8.9f, 22.5f)
                quadTo(9.4f, 22.6f, 12.3f, 22.6f)
                quadTo(15.3f, 22.6f, 16.1f, 22.4f)
                quadTo(16.9f, 22.3f, 17.4f, 21.9f)
                quadTo(17.9f, 21.6f, 18.3f, 21.3f)
                quadTo(18.6f, 20.9f, 18.9f, 20.4f)
                quadTo(19.2f, 19.9f, 19.3f, 19.3f)
                quadTo(19.5f, 18.7f, 19.5f, 12.6f)
                quadTo(19.5f, 6.5f, 19.3f, 5.7f)
                quadTo(19.2f, 5f, 18.9f, 4.5f)
                quadTo(18.7f, 4.1f, 18.4f, 3.8f)
                quadTo(18.1f, 3.4f, 17.7f, 3.1f)
                quadTo(17.4f, 2.9f, 16.9f, 2.7f)
                quadTo(16.4f, 2.5f, 15.8f, 2.4f)
                quadTo(15.3f, 2.3f, 12f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.4f, 1.6f)
                quadTo(8.1f, 1.6f, 7.5f, 1.8f)
                quadTo(6.9f, 2f, 6.4f, 2.4f)
                quadTo(5.8f, 2.7f, 5.4f, 3.3f)
                quadTo(5f, 3.8f, 4.8f, 4.4f)
                quadTo(4.6f, 5f, 4.6f, 11.3f)
                quadTo(4.6f, 17.6f, 4.7f, 18.4f)
                quadTo(4.9f, 19.1f, 5.1f, 19.6f)
                lineTo(5.7f, 20.4f)
                quadTo(6f, 20.7f, 6.5f, 21f)
                quadTo(7f, 21.4f, 7.4f, 21.5f)
                quadTo(7.9f, 21.7f, 8.4f, 21.7f)
                quadTo(8.8f, 21.8f, 11.8f, 21.8f)
                quadTo(14.7f, 21.8f, 15.5f, 21.6f)
                quadTo(16.3f, 21.5f, 16.8f, 21.1f)
                quadTo(17.4f, 20.8f, 17.7f, 20.5f)
                quadTo(18.1f, 20.1f, 18.4f, 19.6f)
                quadTo(18.6f, 19.1f, 18.8f, 18.5f)
                quadTo(18.9f, 17.9f, 18.9f, 11.8f)
                quadTo(18.9f, 5.7f, 18.8f, 4.9f)
                quadTo(18.6f, 4.2f, 18.4f, 3.7f)
                quadTo(18.2f, 3.3f, 17.8f, 3f)
                quadTo(17.5f, 2.6f, 17.2f, 2.3f)
                quadTo(16.8f, 2.1f, 16.3f, 1.9f)
                quadTo(15.8f, 1.7f, 15.3f, 1.6f)
                quadTo(14.7f, 1.5f, 11.4f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(8.81f, 3.67f)
                lineTo(14.69f, 3.67f)
                arcTo(2.1f, 2.1f, 0f, false, true, 16.79f, 5.77f)
                lineTo(16.79f, 17.53f)
                arcTo(2.1f, 2.1f, 0f, false, true, 14.69f, 19.63f)
                lineTo(8.81f, 19.63f)
                arcTo(2.1f, 2.1f, 0f, false, true, 6.71f, 17.53f)
                lineTo(6.71f, 5.77f)
                arcTo(2.1f, 2.1f, 0f, false, true, 8.81f, 3.67f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(9.23f, 5.35f)
                lineTo(14.27f, 5.35f)
                arcTo(0.84f, 0.84f, 0f, false, true, 15.11f, 6.19f)
                lineTo(15.11f, 13.33f)
                arcTo(0.84f, 0.84f, 0f, false, true, 14.27f, 14.17f)
                lineTo(9.23f, 14.17f)
                arcTo(0.84f, 0.84f, 0f, false, true, 8.39f, 13.33f)
                lineTo(8.39f, 6.19f)
                arcTo(0.84f, 0.84f, 0f, false, true, 9.23f, 5.35f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.81f, 3.67f)
                lineTo(14.69f, 3.67f)
                arcTo(2.1f, 2.1f, 0f, false, true, 16.79f, 5.77f)
                lineTo(16.79f, 17.53f)
                arcTo(2.1f, 2.1f, 0f, false, true, 14.69f, 19.63f)
                lineTo(8.81f, 19.63f)
                arcTo(2.1f, 2.1f, 0f, false, true, 6.71f, 17.53f)
                lineTo(6.71f, 5.77f)
                arcTo(2.1f, 2.1f, 0f, false, true, 8.81f, 3.67f)
                moveTo(10.49f, 16.27f)
                lineTo(13.01f, 16.27f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.77f, 14.99f)
                lineTo(8.54f, 14.97f)
                lineTo(8.4f, 15.08f)
                lineTo(8.35f, 15.61f)
                moveTo(8.35f, 17.12f)
                lineTo(8.36f, 17.12f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(20.67f, 0.58f)
                quadTo(21.04f, 2.06f, 22.52f, 2.43f)
                quadTo(21.04f, 2.8f, 20.67f, 4.28f)
                quadTo(20.3f, 2.8f, 18.82f, 2.43f)
                quadTo(20.3f, 2.06f, 20.67f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val SquareArrowOutUpRight: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:SquareArrowOutUpRight", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(10.49f, 5.77f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, false, 4.61f, 7.45f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(15.95f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.63f, 17.11f)
                lineTo(17.63f, 12.91f)
                lineTo(15.53f, 10.81f)
                lineTo(12.38f, 13.96f)
                arcTo(2.08f, 2.08f, 0f, false, true, 9.44f, 11.02f)
                lineTo(12.59f, 7.87f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(16.8f, 2.4f)
                quadTo(14f, 2.4f, 13.4f, 2.6f)
                quadTo(12.8f, 2.8f, 12.5f, 3.1f)
                quadTo(12.3f, 3.3f, 12f, 3.7f)
                quadTo(11.7f, 4f, 11.4f, 4.2f)
                quadTo(11.1f, 4.3f, 8.9f, 4.4f)
                quadTo(6.6f, 4.4f, 6f, 4.6f)
                quadTo(5.4f, 4.7f, 4.8f, 5.1f)
                quadTo(4.2f, 5.5f, 3.8f, 6.1f)
                quadTo(3.3f, 6.7f, 3.2f, 7.5f)
                quadTo(3f, 8.2f, 3f, 13.4f)
                quadTo(3.1f, 18.6f, 3.2f, 19f)
                quadTo(3.3f, 19.4f, 3.5f, 19.8f)
                quadTo(3.8f, 20.2f, 4.2f, 20.6f)
                quadTo(4.6f, 21f, 4.9f, 21.2f)
                quadTo(5.4f, 21.4f, 6.1f, 21.6f)
                quadTo(6.8f, 21.7f, 12f, 21.7f)
                quadTo(17.1f, 21.7f, 17.6f, 21.6f)
                lineTo(18.4f, 21.2f)
                quadTo(18.7f, 21f, 19.1f, 20.7f)
                quadTo(19.4f, 20.4f, 19.7f, 20f)
                quadTo(19.9f, 19.6f, 20.1f, 18.9f)
                quadTo(20.3f, 18.2f, 20.4f, 15.9f)
                quadTo(20.4f, 13.7f, 20.5f, 13.4f)
                quadTo(20.7f, 13.1f, 21.3f, 12.6f)
                quadTo(21.9f, 12f, 22.1f, 11.4f)
                quadTo(22.4f, 10.8f, 22.4f, 8f)
                quadTo(22.4f, 5.3f, 22.3f, 4.8f)
                quadTo(22.2f, 4.3f, 22.1f, 4f)
                lineTo(21.7f, 3.4f)
                quadTo(21.4f, 3.1f, 21.1f, 2.9f)
                quadTo(20.8f, 2.7f, 20.5f, 2.6f)
                quadTo(20.2f, 2.4f, 19.8f, 2.4f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.2f, 1.6f)
                quadTo(13.4f, 1.6f, 12.8f, 1.8f)
                quadTo(12.2f, 2f, 12f, 2.3f)
                quadTo(11.7f, 2.5f, 11.4f, 2.9f)
                quadTo(11.1f, 3.2f, 10.8f, 3.4f)
                quadTo(10.6f, 3.5f, 8.3f, 3.6f)
                quadTo(6.1f, 3.6f, 5.4f, 3.8f)
                quadTo(4.8f, 3.9f, 4.2f, 4.3f)
                quadTo(3.7f, 4.7f, 3.2f, 5.3f)
                quadTo(2.8f, 5.9f, 2.6f, 6.7f)
                quadTo(2.5f, 7.4f, 2.5f, 12.6f)
                quadTo(2.5f, 17.8f, 2.6f, 18.2f)
                quadTo(2.7f, 18.6f, 3f, 19f)
                quadTo(3.2f, 19.4f, 3.6f, 19.8f)
                quadTo(4f, 20.2f, 4.4f, 20.4f)
                quadTo(4.8f, 20.6f, 5.5f, 20.8f)
                quadTo(6.2f, 20.9f, 11.4f, 20.9f)
                quadTo(16.6f, 20.9f, 17f, 20.8f)
                lineTo(17.8f, 20.4f)
                quadTo(18.2f, 20.2f, 18.5f, 19.9f)
                quadTo(18.9f, 19.6f, 19.1f, 19.2f)
                quadTo(19.4f, 18.8f, 19.6f, 18.1f)
                quadTo(19.8f, 17.4f, 19.8f, 15.1f)
                quadTo(19.8f, 12.9f, 20f, 12.6f)
                quadTo(20.2f, 12.3f, 20.7f, 11.8f)
                quadTo(21.3f, 11.2f, 21.6f, 10.6f)
                quadTo(21.8f, 10f, 21.8f, 7.2f)
                lineTo(21.8f, 4f)
                quadTo(21.7f, 3.5f, 21.5f, 3.2f)
                lineTo(21.1f, 2.6f)
                quadTo(20.9f, 2.3f, 20.6f, 2.1f)
                quadTo(20.2f, 1.9f, 19.9f, 1.8f)
                quadTo(19.6f, 1.6f, 19.3f, 1.6f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.91f, 12.49f)
                lineTo(18.89f, 4.51f)
                moveTo(13.85f, 4.51f)
                lineTo(18.89f, 4.51f)
                lineTo(18.89f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.91f, 12.49f)
                lineTo(18.89f, 4.51f)
                moveTo(13.85f, 4.51f)
                lineTo(18.89f, 4.51f)
                lineTo(18.89f, 9.55f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.49f, 5.77f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, false, 4.61f, 7.45f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(15.95f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, false, 17.63f, 17.11f)
                lineTo(17.63f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.46f, 7.41f)
                lineTo(6.67f, 7.41f)
                lineTo(6.29f, 7.55f)
                moveTo(6.25f, 9.04f)
                lineTo(6.26f, 9.04f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(2.43f, 4.14f)
                curveTo(1.83f, 3.63f, 0.73f, 2.95f, 0.73f, 2.1f)
                curveTo(0.73f, 0.91f, 2.09f, 0.74f, 2.43f, 1.67f)
                curveTo(2.77f, 0.74f, 4.13f, 0.91f, 4.13f, 2.1f)
                curveTo(4.13f, 2.95f, 3.03f, 3.63f, 2.43f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(22.27f, 21.05f)
                quadTo(22.54f, 22f, 23.49f, 22.27f)
                quadTo(22.54f, 22.54f, 22.27f, 23.49f)
                quadTo(22f, 22.54f, 21.05f, 22.27f)
                quadTo(22f, 22f, 22.27f, 21.05f)
            }
        }.build()
    }

    val SquareDashed: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:SquareDashed", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530)),
                stroke = SolidColor(Color(0x381D1530)),
                strokeLineWidth = 4.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.45f, 4.6f)
                lineTo(17.15f, 4.6f)
                arcTo(3f, 3f, 0f, false, true, 20.15f, 7.6f)
                lineTo(20.15f, 17.3f)
                arcTo(3f, 3f, 0f, false, true, 17.15f, 20.3f)
                lineTo(7.45f, 20.3f)
                arcTo(3f, 3f, 0f, false, true, 4.45f, 17.3f)
                lineTo(4.45f, 7.6f)
                arcTo(3f, 3f, 0f, false, true, 7.45f, 4.6f)
            }
            path(
                fill = SolidColor(Color(0x4C000000)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 5.04f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.9f, 3.8f)
                lineTo(16.6f, 3.8f)
                arcTo(3f, 3f, 0f, false, true, 19.6f, 6.8f)
                lineTo(19.6f, 16.5f)
                arcTo(3f, 3f, 0f, false, true, 16.6f, 19.5f)
                lineTo(6.9f, 19.5f)
                arcTo(3f, 3f, 0f, false, true, 3.9f, 16.5f)
                lineTo(3.9f, 6.8f)
                arcTo(3f, 3f, 0f, false, true, 6.9f, 3.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.9f, 3.8f)
                lineTo(16.6f, 3.8f)
                arcTo(3f, 3f, 0f, false, true, 19.6f, 6.8f)
                lineTo(19.6f, 16.5f)
                arcTo(3f, 3f, 0f, false, true, 16.6f, 19.5f)
                lineTo(6.9f, 19.5f)
                arcTo(3f, 3f, 0f, false, true, 3.9f, 16.5f)
                lineTo(3.9f, 6.8f)
                arcTo(3f, 3f, 0f, false, true, 6.9f, 3.8f)
            }
            path(
                fill = SolidColor(Color(0x66FF6FB5))
            ) {
                moveTo(6.9f, 3.8f)
                lineTo(16.6f, 3.8f)
                arcTo(3f, 3f, 0f, false, true, 19.6f, 6.8f)
                lineTo(19.6f, 16.5f)
                arcTo(3f, 3f, 0f, false, true, 16.6f, 19.5f)
                lineTo(6.9f, 19.5f)
                arcTo(3f, 3f, 0f, false, true, 3.9f, 16.5f)
                lineTo(3.9f, 6.8f)
                arcTo(3f, 3f, 0f, false, true, 6.9f, 3.8f)
            }
            path(
                fill = SolidColor(Color(0x4CFF6FB5))
            ) {
                moveTo(8.55f, 6.47f)
                lineTo(14.95f, 6.47f)
                arcTo(1.98f, 1.98f, 0f, false, true, 16.93f, 8.45f)
                lineTo(16.93f, 14.85f)
                arcTo(1.98f, 1.98f, 0f, false, true, 14.95f, 16.83f)
                lineTo(8.55f, 16.83f)
                arcTo(1.98f, 1.98f, 0f, false, true, 6.57f, 14.85f)
                lineTo(6.57f, 8.45f)
                arcTo(1.98f, 1.98f, 0f, false, true, 8.55f, 6.47f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.9f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.9f, 8.2f)
                lineTo(3.9f, 6.8f)
                arcTo(3f, 3f, 0f, false, true, 6.9f, 3.8f)
                lineTo(8.3f, 3.8f)
                moveTo(15.2f, 3.8f)
                lineTo(16.6f, 3.8f)
                arcTo(3f, 3f, 0f, false, true, 19.6f, 6.8f)
                lineTo(19.6f, 8.2f)
                moveTo(19.6f, 15.1f)
                lineTo(19.6f, 16.5f)
                arcTo(3f, 3f, 0f, false, true, 16.6f, 19.5f)
                lineTo(15.2f, 19.5f)
                moveTo(8.3f, 19.5f)
                lineTo(6.9f, 19.5f)
                arcTo(3f, 3f, 0f, false, true, 3.9f, 16.5f)
                lineTo(3.9f, 15.1f)
                moveTo(10f, 3.8f)
                lineTo(13.5f, 3.8f)
                moveTo(19.6f, 9.9f)
                lineTo(19.6f, 13.4f)
                moveTo(13.5f, 19.5f)
                lineTo(10f, 19.5f)
                moveTo(3.9f, 13.4f)
                lineTo(3.9f, 9.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xF2FFFFFF)),
                strokeLineWidth = 1.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.6f, 9.4f)
                lineTo(6.6f, 8.2f)
                quadTo(6.6f, 6.5f, 8.3f, 6.5f)
                lineTo(9.4f, 6.5f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(21.85f, 0.4f)
                quadTo(22.14f, 1.56f, 23.3f, 1.85f)
                quadTo(22.14f, 2.14f, 21.85f, 3.3f)
                quadTo(21.56f, 2.14f, 20.4f, 1.85f)
                quadTo(21.56f, 1.56f, 21.85f, 0.4f)
            }
        }.build()
    }

    val Star: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Star", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.6f, 2.8f)
                quadTo(12.1f, 2.7f, 11.6f, 2.9f)
                quadTo(11.2f, 3f, 10.9f, 3.3f)
                quadTo(10.6f, 3.6f, 9.7f, 5.4f)
                quadTo(8.8f, 7.3f, 8.6f, 7.5f)
                quadTo(8.5f, 7.8f, 8.1f, 7.9f)
                quadTo(7.8f, 8.1f, 5.9f, 8.3f)
                quadTo(4f, 8.5f, 3.6f, 8.7f)
                quadTo(3.3f, 8.8f, 3f, 9f)
                quadTo(2.7f, 9.2f, 2.5f, 9.5f)
                quadTo(2.3f, 9.8f, 2.2f, 10.2f)
                lineTo(2.2f, 10.9f)
                quadTo(2.3f, 11.3f, 2.5f, 11.7f)
                quadTo(2.7f, 12.1f, 4.1f, 13.4f)
                quadTo(5.5f, 14.7f, 5.7f, 15f)
                quadTo(5.9f, 15.3f, 6f, 15.6f)
                quadTo(6f, 16f, 5.6f, 18f)
                quadTo(5.2f, 20.1f, 5.3f, 20.6f)
                quadTo(5.5f, 21f, 5.8f, 21.4f)
                quadTo(6.2f, 21.8f, 6.6f, 22f)
                quadTo(7f, 22.2f, 7.5f, 22.1f)
                quadTo(8f, 22.1f, 9.8f, 21.1f)
                quadTo(11.6f, 20.1f, 12f, 20f)
                quadTo(12.3f, 19.9f, 12.6f, 20f)
                quadTo(13f, 20.1f, 14.7f, 21.1f)
                quadTo(16.5f, 22f, 16.8f, 22.1f)
                quadTo(17.2f, 22.2f, 17.5f, 22.2f)
                lineTo(18.1f, 22f)
                quadTo(18.4f, 21.9f, 18.6f, 21.7f)
                quadTo(18.9f, 21.4f, 19f, 21.2f)
                quadTo(19.2f, 21f, 19.3f, 20.6f)
                quadTo(19.4f, 20.3f, 19.4f, 20f)
                quadTo(19.3f, 19.6f, 19f, 17.8f)
                quadTo(18.6f, 15.9f, 18.6f, 15.6f)
                lineTo(18.8f, 15f)
                quadTo(19f, 14.7f, 20.5f, 13.3f)
                quadTo(22f, 11.9f, 22.2f, 11.5f)
                quadTo(22.4f, 11f, 22.4f, 10.6f)
                quadTo(22.4f, 10.1f, 22.1f, 9.6f)
                quadTo(21.9f, 9.2f, 21.5f, 8.9f)
                quadTo(21f, 8.6f, 19f, 8.4f)
                quadTo(16.9f, 8.1f, 16.6f, 8f)
                quadTo(16.2f, 7.8f, 16f, 7.6f)
                quadTo(15.8f, 7.4f, 14.9f, 5.4f)
                quadTo(14f, 3.5f, 13.6f, 3.2f)
                quadTo(13.2f, 2.9f, 12.6f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.1f, 2f)
                quadTo(11.5f, 1.9f, 11.1f, 2.1f)
                quadTo(10.6f, 2.2f, 10.3f, 2.5f)
                quadTo(10f, 2.8f, 9.1f, 4.6f)
                quadTo(8.3f, 6.5f, 8.1f, 6.7f)
                quadTo(7.9f, 7f, 7.6f, 7.1f)
                quadTo(7.2f, 7.3f, 5.3f, 7.5f)
                quadTo(3.4f, 7.7f, 3.1f, 7.9f)
                quadTo(2.7f, 8f, 2.4f, 8.2f)
                quadTo(2.2f, 8.4f, 2f, 8.7f)
                quadTo(1.8f, 9f, 1.7f, 9.4f)
                quadTo(1.6f, 9.8f, 1.7f, 10.1f)
                quadTo(1.7f, 10.5f, 1.9f, 10.9f)
                quadTo(2.2f, 11.3f, 3.6f, 12.6f)
                quadTo(5f, 13.9f, 5.2f, 14.2f)
                quadTo(5.4f, 14.5f, 5.4f, 14.8f)
                quadTo(5.4f, 15.2f, 5.1f, 17.2f)
                quadTo(4.7f, 19.3f, 4.8f, 19.8f)
                quadTo(4.9f, 20.2f, 5.3f, 20.6f)
                quadTo(5.6f, 21f, 6f, 21.2f)
                quadTo(6.4f, 21.4f, 6.9f, 21.3f)
                quadTo(7.4f, 21.3f, 9.2f, 20.3f)
                quadTo(11f, 19.3f, 11.4f, 19.2f)
                quadTo(11.8f, 19.1f, 12.1f, 19.2f)
                quadTo(12.4f, 19.3f, 14.2f, 20.3f)
                quadTo(15.9f, 21.2f, 16.3f, 21.3f)
                quadTo(16.6f, 21.4f, 17f, 21.4f)
                lineTo(17.6f, 21.2f)
                quadTo(17.8f, 21.1f, 18.1f, 20.9f)
                quadTo(18.3f, 20.6f, 18.5f, 20.4f)
                quadTo(18.6f, 20.2f, 18.7f, 19.8f)
                quadTo(18.8f, 19.5f, 18.8f, 19.2f)
                quadTo(18.8f, 18.8f, 18.4f, 17f)
                quadTo(18f, 15.1f, 18.1f, 14.8f)
                quadTo(18.1f, 14.5f, 18.3f, 14.2f)
                quadTo(18.5f, 13.9f, 20f, 12.5f)
                quadTo(21.5f, 11.1f, 21.7f, 10.7f)
                quadTo(21.9f, 10.2f, 21.8f, 9.8f)
                quadTo(21.8f, 9.3f, 21.6f, 8.8f)
                quadTo(21.3f, 8.4f, 20.9f, 8.1f)
                quadTo(20.5f, 7.8f, 18.4f, 7.6f)
                quadTo(16.3f, 7.3f, 16f, 7.2f)
                quadTo(15.7f, 7f, 15.5f, 6.8f)
                quadTo(15.3f, 6.6f, 14.3f, 4.6f)
                quadTo(13.4f, 2.7f, 13f, 2.4f)
                quadTo(12.6f, 2.1f, 12.1f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(11.75f, 4.05f)
                lineTo(14.09f, 9.22f)
                lineTo(19.74f, 9.85f)
                lineTo(15.55f, 13.68f)
                lineTo(16.69f, 19.24f)
                lineTo(11.75f, 16.44f)
                lineTo(6.81f, 19.24f)
                lineTo(7.95f, 13.68f)
                lineTo(3.76f, 9.85f)
                lineTo(9.41f, 9.22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.05f)
                lineTo(14.09f, 9.22f)
                lineTo(19.74f, 9.85f)
                lineTo(15.55f, 13.68f)
                lineTo(16.69f, 19.24f)
                lineTo(11.75f, 16.44f)
                lineTo(6.81f, 19.24f)
                lineTo(7.95f, 13.68f)
                lineTo(3.76f, 9.85f)
                lineTo(9.41f, 9.22f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.51f, 10.43f)
                lineTo(10.1f, 10.69f)
                lineTo(9.72f, 10.81f)
                lineTo(7.95f, 11.04f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.19f, 0.58f)
                quadTo(16.56f, 2.06f, 18.04f, 2.43f)
                quadTo(16.56f, 2.8f, 16.19f, 4.28f)
                quadTo(15.82f, 2.8f, 14.34f, 2.43f)
                quadTo(15.82f, 2.06f, 16.19f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Timer: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Timer", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(18.43f, 12.9f)
                arcTo(6.68f, 6.68f, 0f, true, true, 5.07f, 12.9f)
                arcTo(6.68f, 6.68f, 0f, true, true, 18.43f, 12.9f)
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.2f)
                quadTo(8.4f, 2.2f, 8.2f, 2.5f)
                quadTo(7.9f, 2.9f, 7.8f, 3.2f)
                quadTo(7.7f, 3.6f, 7.7f, 4f)
                quadTo(7.7f, 4.3f, 7.8f, 4.8f)
                lineTo(7.8f, 5.6f)
                quadTo(7.7f, 5.9f, 7.5f, 6.1f)
                quadTo(7.4f, 6.4f, 6.7f, 6.9f)
                quadTo(6.1f, 7.4f, 5.6f, 8f)
                quadTo(5.1f, 8.6f, 4.8f, 9.1f)
                quadTo(4.5f, 9.6f, 4.2f, 10.4f)
                quadTo(3.9f, 11.1f, 3.7f, 11.6f)
                quadTo(3.6f, 12.2f, 3.5f, 12.9f)
                lineTo(3.5f, 14.5f)
                quadTo(3.6f, 15.3f, 3.7f, 15.8f)
                quadTo(3.9f, 16.3f, 4.2f, 17f)
                quadTo(4.5f, 17.8f, 4.9f, 18.5f)
                quadTo(5.4f, 19.2f, 6f, 19.9f)
                quadTo(6.6f, 20.5f, 7.4f, 21f)
                quadTo(8.2f, 21.5f, 9f, 21.8f)
                quadTo(9.8f, 22.2f, 10.6f, 22.3f)
                quadTo(11.4f, 22.5f, 12.3f, 22.5f)
                quadTo(13.2f, 22.5f, 14.1f, 22.3f)
                quadTo(15f, 22.1f, 15.8f, 21.8f)
                quadTo(16.6f, 21.4f, 17.6f, 20.7f)
                quadTo(18.5f, 20f, 19.1f, 19.2f)
                quadTo(19.7f, 18.5f, 20.1f, 17.7f)
                quadTo(20.5f, 17f, 20.7f, 16.1f)
                quadTo(21f, 15.3f, 21.1f, 14.5f)
                quadTo(21.1f, 13.7f, 21f, 12.8f)
                quadTo(21f, 12f, 20.7f, 11f)
                quadTo(20.5f, 10.1f, 20.6f, 9.8f)
                quadTo(20.7f, 9.5f, 21.1f, 9.1f)
                quadTo(21.4f, 8.7f, 21.6f, 8.3f)
                quadTo(21.8f, 7.9f, 21.9f, 7.5f)
                lineTo(21.9f, 6.6f)
                quadTo(21.8f, 6.1f, 21.5f, 5.6f)
                quadTo(21.2f, 5f, 20.7f, 4.7f)
                quadTo(20.2f, 4.4f, 19.8f, 4.2f)
                quadTo(19.3f, 4.1f, 18.6f, 4.1f)
                quadTo(17.9f, 4.1f, 17.6f, 4f)
                quadTo(17.4f, 3.9f, 17.2f, 3.7f)
                quadTo(17f, 3.5f, 16.6f, 2.9f)
                quadTo(16.2f, 2.2f, 12.3f, 2.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 1.4f)
                quadTo(7.8f, 1.4f, 7.6f, 1.7f)
                quadTo(7.4f, 2.1f, 7.3f, 2.4f)
                quadTo(7.2f, 2.8f, 7.2f, 3.2f)
                quadTo(7.1f, 3.5f, 7.2f, 4f)
                quadTo(7.3f, 4.5f, 7.2f, 4.8f)
                quadTo(7.1f, 5.1f, 7f, 5.3f)
                quadTo(6.8f, 5.6f, 6.2f, 6.1f)
                quadTo(5.5f, 6.6f, 5f, 7.2f)
                quadTo(4.5f, 7.8f, 4.2f, 8.3f)
                quadTo(3.9f, 8.8f, 3.6f, 9.6f)
                quadTo(3.3f, 10.3f, 3.2f, 10.8f)
                quadTo(3.1f, 11.4f, 3f, 12.1f)
                quadTo(2.9f, 12.9f, 3f, 13.7f)
                quadTo(3.1f, 14.5f, 3.2f, 15f)
                quadTo(3.3f, 15.5f, 3.6f, 16.2f)
                quadTo(3.9f, 17f, 4.4f, 17.7f)
                quadTo(4.9f, 18.4f, 5.5f, 19.1f)
                quadTo(6.1f, 19.7f, 6.8f, 20.2f)
                quadTo(7.6f, 20.7f, 8.4f, 21f)
                quadTo(9.2f, 21.4f, 10f, 21.5f)
                quadTo(10.9f, 21.7f, 11.8f, 21.7f)
                quadTo(12.6f, 21.7f, 13.5f, 21.5f)
                quadTo(14.4f, 21.3f, 15.2f, 21f)
                quadTo(16.1f, 20.6f, 17f, 19.9f)
                quadTo(17.9f, 19.2f, 18.6f, 18.4f)
                quadTo(19.2f, 17.7f, 19.6f, 16.9f)
                quadTo(20f, 16.2f, 20.2f, 15.3f)
                quadTo(20.4f, 14.5f, 20.5f, 13.7f)
                quadTo(20.6f, 12.9f, 20.5f, 12f)
                quadTo(20.4f, 11.2f, 20.2f, 10.2f)
                quadTo(20f, 9.3f, 20.1f, 9f)
                quadTo(20.2f, 8.7f, 20.5f, 8.3f)
                quadTo(20.9f, 7.9f, 21.1f, 7.5f)
                lineTo(21.3f, 6.7f)
                quadTo(21.4f, 6.2f, 21.3f, 5.8f)
                quadTo(21.2f, 5.3f, 20.9f, 4.8f)
                quadTo(20.6f, 4.2f, 20.1f, 3.9f)
                quadTo(19.7f, 3.6f, 19.2f, 3.4f)
                quadTo(18.7f, 3.3f, 18f, 3.3f)
                quadTo(17.4f, 3.3f, 17.1f, 3.2f)
                quadTo(16.8f, 3.1f, 16.6f, 2.9f)
                quadTo(16.4f, 2.7f, 16f, 2.1f)
                quadTo(15.7f, 1.4f, 11.8f, 1.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.08f, 3.3f)
                lineTo(13.42f, 3.3f)
                moveTo(11.75f, 3.3f)
                lineTo(11.75f, 6.22f)
                moveTo(16.76f, 7.89f)
                lineTo(18.43f, 6.22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.08f, 3.3f)
                lineTo(13.42f, 3.3f)
                moveTo(11.75f, 3.3f)
                lineTo(11.75f, 6.22f)
                moveTo(16.76f, 7.89f)
                lineTo(18.43f, 6.22f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.43f, 12.9f)
                arcTo(6.68f, 6.68f, 0f, true, true, 5.07f, 12.9f)
                arcTo(6.68f, 6.68f, 0f, true, true, 18.43f, 12.9f)
                moveTo(11.75f, 12.9f)
                lineTo(14.26f, 10.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.79f, 8.27f)
                lineTo(9.09f, 8.63f)
                lineTo(8.45f, 9.11f)
                lineTo(7.89f, 9.68f)
                lineTo(7.38f, 10.4f)
                moveTo(6.84f, 11.81f)
                lineTo(6.85f, 11.81f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.63f, 0.45f)
                quadTo(21.96f, 1.78f, 23.29f, 2.11f)
                quadTo(21.96f, 2.44f, 21.63f, 3.77f)
                quadTo(21.3f, 2.44f, 19.97f, 2.11f)
                quadTo(21.3f, 1.78f, 21.63f, 0.45f)
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val Trash2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Trash2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(6.29f, 7.03f)
                lineTo(6.29f, 17.11f)
                arcTo(2.1f, 2.1f, 0f, false, false, 8.39f, 19.21f)
                lineTo(15.11f, 19.21f)
                arcTo(2.1f, 2.1f, 0f, false, false, 17.21f, 17.11f)
                lineTo(17.21f, 7.03f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.5f, 2.4f)
                quadTo(11.8f, 2.4f, 11.1f, 2.5f)
                quadTo(10.5f, 2.7f, 9.9f, 3f)
                quadTo(9.3f, 3.3f, 8.8f, 3.6f)
                quadTo(8.4f, 4f, 7.9f, 4.6f)
                quadTo(7.5f, 5.2f, 7.2f, 5.4f)
                lineTo(6.8f, 5.6f)
                quadTo(6.6f, 5.7f, 5.6f, 5.7f)
                quadTo(4.6f, 5.7f, 4.3f, 5.8f)
                quadTo(4f, 5.8f, 3.6f, 6f)
                quadTo(3.3f, 6.3f, 3f, 6.7f)
                quadTo(2.7f, 7f, 2.7f, 7.5f)
                quadTo(2.6f, 7.9f, 2.7f, 8.4f)
                quadTo(2.8f, 8.8f, 3.1f, 9.1f)
                quadTo(3.3f, 9.4f, 3.8f, 9.8f)
                quadTo(4.3f, 10.2f, 4.5f, 10.5f)
                quadTo(4.7f, 10.9f, 4.7f, 14.4f)
                quadTo(4.7f, 17.9f, 4.8f, 18.5f)
                quadTo(4.8f, 19f, 5f, 19.5f)
                quadTo(5.2f, 20f, 5.5f, 20.4f)
                quadTo(5.8f, 20.8f, 6.3f, 21.2f)
                quadTo(6.7f, 21.5f, 7.2f, 21.8f)
                quadTo(7.8f, 22f, 8.4f, 22.1f)
                quadTo(9f, 22.2f, 12.4f, 22.2f)
                quadTo(15.8f, 22.2f, 16.3f, 22.1f)
                quadTo(16.8f, 22f, 17.3f, 21.8f)
                quadTo(17.8f, 21.6f, 18.2f, 21.3f)
                lineTo(18.9f, 20.6f)
                quadTo(19.2f, 20.2f, 19.4f, 19.8f)
                quadTo(19.7f, 19.3f, 19.8f, 18.6f)
                quadTo(19.9f, 17.9f, 19.9f, 14.4f)
                quadTo(19.9f, 10.9f, 20.1f, 10.5f)
                quadTo(20.3f, 10.1f, 20.8f, 9.8f)
                quadTo(21.3f, 9.4f, 21.5f, 9.2f)
                quadTo(21.7f, 8.9f, 21.9f, 8.5f)
                quadTo(22f, 8.1f, 22f, 7.7f)
                quadTo(21.9f, 7.3f, 21.7f, 6.8f)
                quadTo(21.5f, 6.4f, 21f, 6.1f)
                quadTo(20.6f, 5.8f, 20.4f, 5.8f)
                quadTo(20.1f, 5.7f, 19.1f, 5.7f)
                quadTo(18.1f, 5.7f, 17.8f, 5.6f)
                quadTo(17.5f, 5.5f, 17.3f, 5.3f)
                quadTo(17.1f, 5.2f, 16.6f, 4.5f)
                quadTo(16.1f, 3.9f, 15.4f, 3.4f)
                quadTo(14.6f, 2.9f, 14f, 2.7f)
                quadTo(13.3f, 2.4f, 12.5f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 1.6f)
                quadTo(11.2f, 1.6f, 10.6f, 1.7f)
                quadTo(9.9f, 1.9f, 9.3f, 2.2f)
                quadTo(8.7f, 2.5f, 8.3f, 2.8f)
                quadTo(7.8f, 3.2f, 7.4f, 3.8f)
                quadTo(6.9f, 4.4f, 6.7f, 4.6f)
                quadTo(6.5f, 4.7f, 6.2f, 4.8f)
                quadTo(6f, 4.9f, 5f, 4.9f)
                quadTo(4f, 4.9f, 3.7f, 5f)
                quadTo(3.4f, 5f, 3.1f, 5.2f)
                quadTo(2.7f, 5.5f, 2.5f, 5.9f)
                quadTo(2.2f, 6.2f, 2.1f, 6.7f)
                quadTo(2f, 7.1f, 2.2f, 7.6f)
                quadTo(2.3f, 8f, 2.5f, 8.3f)
                quadTo(2.8f, 8.6f, 3.3f, 9f)
                quadTo(3.8f, 9.4f, 3.9f, 9.7f)
                quadTo(4.1f, 10.1f, 4.1f, 13.6f)
                quadTo(4.1f, 17.1f, 4.2f, 17.7f)
                quadTo(4.3f, 18.2f, 4.5f, 18.7f)
                quadTo(4.7f, 19.2f, 5f, 19.6f)
                quadTo(5.3f, 20f, 5.7f, 20.4f)
                lineTo(6.7f, 21f)
                quadTo(7.2f, 21.2f, 7.8f, 21.3f)
                quadTo(8.5f, 21.4f, 11.9f, 21.4f)
                quadTo(15.3f, 21.4f, 15.8f, 21.3f)
                quadTo(16.2f, 21.2f, 16.8f, 21f)
                quadTo(17.3f, 20.8f, 17.7f, 20.5f)
                lineTo(18.4f, 19.8f)
                quadTo(18.7f, 19.4f, 18.9f, 19f)
                quadTo(19.1f, 18.5f, 19.2f, 17.8f)
                quadTo(19.4f, 17.1f, 19.4f, 13.6f)
                quadTo(19.4f, 10.1f, 19.6f, 9.7f)
                quadTo(19.8f, 9.3f, 20.2f, 9f)
                quadTo(20.7f, 8.6f, 21f, 8.4f)
                quadTo(21.2f, 8.1f, 21.3f, 7.7f)
                quadTo(21.4f, 7.3f, 21.4f, 6.9f)
                quadTo(21.4f, 6.5f, 21.2f, 6f)
                quadTo(20.9f, 5.6f, 20.5f, 5.3f)
                quadTo(20.1f, 5f, 19.8f, 5f)
                quadTo(19.5f, 4.9f, 18.5f, 4.9f)
                quadTo(17.5f, 4.9f, 17.2f, 4.8f)
                quadTo(17f, 4.7f, 16.8f, 4.5f)
                quadTo(16.6f, 4.4f, 16f, 3.7f)
                quadTo(15.5f, 3.1f, 14.8f, 2.6f)
                quadTo(14.1f, 2.1f, 13.4f, 1.9f)
                quadTo(12.7f, 1.6f, 12f, 1.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 7.03f)
                arcTo(2.52f, 2.52f, 0f, false, true, 14.27f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.23f, 7.03f)
                arcTo(2.52f, 2.52f, 0f, false, true, 14.27f, 7.03f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.19f, 7.03f)
                lineTo(19.31f, 7.03f)
                moveTo(6.29f, 7.03f)
                lineTo(6.29f, 17.11f)
                arcTo(2.1f, 2.1f, 0f, false, false, 8.39f, 19.21f)
                lineTo(15.11f, 19.21f)
                arcTo(2.1f, 2.1f, 0f, false, false, 17.21f, 17.11f)
                lineTo(17.21f, 7.03f)
                moveTo(10.07f, 10.39f)
                lineTo(10.07f, 15.85f)
                moveTo(13.43f, 10.39f)
                lineTo(13.43f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.28f, 9.27f)
                lineTo(8.13f, 9.26f)
                lineTo(8.03f, 9.31f)
                lineTo(7.94f, 9.5f)
                lineTo(7.93f, 10.68f)
                moveTo(7.93f, 12.19f)
                lineTo(7.94f, 12.19f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(18.11f, 4.14f)
                curveTo(17.51f, 3.63f, 16.41f, 2.95f, 16.41f, 2.1f)
                curveTo(16.41f, 0.91f, 17.77f, 0.74f, 18.11f, 1.67f)
                curveTo(18.45f, 0.74f, 19.81f, 0.91f, 19.81f, 2.1f)
                curveTo(19.81f, 2.95f, 18.71f, 3.63f, 18.11f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Type: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Type", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.3f, 2.8f)
                quadTo(5.8f, 2.8f, 5.4f, 2.9f)
                quadTo(5f, 3f, 4.6f, 3.2f)
                quadTo(4.2f, 3.4f, 4f, 3.6f)
                quadTo(3.7f, 3.9f, 3.5f, 4.3f)
                quadTo(3.3f, 4.6f, 3.2f, 5.1f)
                quadTo(3.1f, 5.5f, 3.1f, 6.6f)
                quadTo(3.1f, 7.8f, 3.2f, 8.4f)
                quadTo(3.3f, 8.9f, 3.6f, 9.5f)
                quadTo(4f, 10f, 4.6f, 10.3f)
                quadTo(5.2f, 10.7f, 5.7f, 10.7f)
                quadTo(6.2f, 10.8f, 7f, 10.6f)
                quadTo(7.8f, 10.3f, 8.1f, 10.4f)
                quadTo(8.5f, 10.5f, 8.8f, 10.7f)
                quadTo(9.1f, 11f, 9.2f, 11.4f)
                quadTo(9.3f, 11.8f, 9.3f, 13.6f)
                quadTo(9.3f, 15.4f, 9f, 15.8f)
                quadTo(8.8f, 16.2f, 8.1f, 16.6f)
                quadTo(7.3f, 17f, 7f, 17.5f)
                quadTo(6.7f, 17.9f, 6.6f, 18.2f)
                quadTo(6.5f, 18.6f, 6.4f, 18.9f)
                quadTo(6.4f, 19.3f, 6.5f, 19.6f)
                quadTo(6.5f, 20f, 6.7f, 20.3f)
                quadTo(6.8f, 20.6f, 7f, 20.9f)
                quadTo(7.3f, 21.2f, 7.5f, 21.5f)
                quadTo(7.8f, 21.7f, 8.1f, 21.8f)
                quadTo(8.5f, 22f, 8.8f, 22f)
                quadTo(9.1f, 22.1f, 12.3f, 22.1f)
                quadTo(15.4f, 22.1f, 16.1f, 21.9f)
                quadTo(16.7f, 21.7f, 17.1f, 21.4f)
                quadTo(17.5f, 21.1f, 17.7f, 20.8f)
                quadTo(17.9f, 20.4f, 18f, 20f)
                quadTo(18.2f, 19.6f, 18.2f, 19.2f)
                quadTo(18.2f, 18.7f, 18f, 18.3f)
                quadTo(17.9f, 17.9f, 17.7f, 17.6f)
                quadTo(17.4f, 17.2f, 17.2f, 17f)
                quadTo(16.9f, 16.7f, 16.3f, 16.4f)
                quadTo(15.8f, 16.2f, 15.6f, 15.8f)
                quadTo(15.4f, 15.5f, 15.3f, 15.2f)
                lineTo(15.3f, 13.2f)
                quadTo(15.3f, 11.5f, 15.5f, 11.2f)
                quadTo(15.7f, 10.8f, 16f, 10.6f)
                quadTo(16.3f, 10.4f, 16.6f, 10.4f)
                quadTo(17f, 10.4f, 17.6f, 10.6f)
                quadTo(18.2f, 10.8f, 18.7f, 10.7f)
                quadTo(19.1f, 10.7f, 19.6f, 10.5f)
                quadTo(20.2f, 10.3f, 20.5f, 10f)
                quadTo(20.9f, 9.7f, 21.1f, 9.3f)
                quadTo(21.4f, 8.9f, 21.4f, 8.4f)
                quadTo(21.5f, 8f, 21.5f, 6.7f)
                quadTo(21.5f, 5.4f, 21.4f, 4.9f)
                quadTo(21.2f, 4.3f, 21f, 4f)
                lineTo(20.5f, 3.5f)
                lineTo(19.9f, 3.1f)
                lineTo(19.3f, 2.9f)
                quadTo(18.9f, 2.8f, 12.3f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.8f, 2f)
                quadTo(5.2f, 2f, 4.8f, 2.1f)
                quadTo(4.4f, 2.2f, 4f, 2.4f)
                lineTo(3.4f, 2.8f)
                quadTo(3.1f, 3.1f, 2.9f, 3.5f)
                quadTo(2.7f, 3.8f, 2.6f, 4.3f)
                quadTo(2.5f, 4.7f, 2.5f, 5.8f)
                quadTo(2.5f, 7f, 2.6f, 7.6f)
                quadTo(2.7f, 8.1f, 3.1f, 8.7f)
                quadTo(3.5f, 9.2f, 4f, 9.5f)
                quadTo(4.6f, 9.9f, 5.2f, 9.9f)
                quadTo(5.7f, 10f, 6.4f, 9.8f)
                quadTo(7.2f, 9.5f, 7.6f, 9.6f)
                quadTo(7.9f, 9.7f, 8.2f, 9.9f)
                quadTo(8.5f, 10.2f, 8.7f, 10.6f)
                quadTo(8.8f, 11f, 8.8f, 12.8f)
                quadTo(8.7f, 14.6f, 8.5f, 15f)
                quadTo(8.2f, 15.4f, 7.5f, 15.8f)
                quadTo(6.8f, 16.2f, 6.5f, 16.7f)
                quadTo(6.1f, 17.1f, 6f, 17.4f)
                quadTo(5.9f, 17.8f, 5.9f, 18.1f)
                lineTo(5.9f, 18.8f)
                quadTo(6f, 19.2f, 6.1f, 19.5f)
                lineTo(6.5f, 20.1f)
                quadTo(6.7f, 20.4f, 7f, 20.7f)
                quadTo(7.3f, 20.9f, 7.6f, 21f)
                quadTo(7.9f, 21.2f, 8.2f, 21.2f)
                quadTo(8.6f, 21.3f, 11.7f, 21.3f)
                quadTo(14.9f, 21.3f, 15.5f, 21.1f)
                quadTo(16.2f, 20.9f, 16.5f, 20.6f)
                quadTo(16.9f, 20.3f, 17.1f, 20f)
                quadTo(17.4f, 19.6f, 17.5f, 19.2f)
                quadTo(17.6f, 18.8f, 17.6f, 18.4f)
                quadTo(17.6f, 17.9f, 17.5f, 17.5f)
                quadTo(17.4f, 17.1f, 17.1f, 16.8f)
                quadTo(16.9f, 16.4f, 16.6f, 16.2f)
                quadTo(16.3f, 15.9f, 15.8f, 15.6f)
                quadTo(15.3f, 15.4f, 15f, 15f)
                quadTo(14.8f, 14.7f, 14.8f, 14.4f)
                quadTo(14.7f, 14.2f, 14.7f, 12.4f)
                quadTo(14.7f, 10.7f, 14.9f, 10.4f)
                quadTo(15.1f, 10f, 15.4f, 9.8f)
                quadTo(15.8f, 9.6f, 16.1f, 9.6f)
                quadTo(16.4f, 9.6f, 17f, 9.8f)
                quadTo(17.7f, 10f, 18.1f, 9.9f)
                quadTo(18.6f, 9.9f, 19.1f, 9.7f)
                quadTo(19.6f, 9.5f, 20f, 9.2f)
                quadTo(20.3f, 8.9f, 20.6f, 8.5f)
                quadTo(20.8f, 8.1f, 20.9f, 7.6f)
                quadTo(21f, 7.2f, 21f, 5.9f)
                quadTo(21f, 4.6f, 20.8f, 4.1f)
                quadTo(20.6f, 3.5f, 20.4f, 3.2f)
                quadTo(20.2f, 3f, 20f, 2.7f)
                lineTo(19.4f, 2.3f)
                quadTo(19.1f, 2.2f, 18.7f, 2.1f)
                quadTo(18.4f, 2f, 11.8f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 7.03f)
                lineTo(5.45f, 4.93f)
                lineTo(18.05f, 4.93f)
                lineTo(18.05f, 7.03f)
                moveTo(11.75f, 4.93f)
                lineTo(11.75f, 18.37f)
                moveTo(8.81f, 18.37f)
                lineTo(14.69f, 18.37f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 7.03f)
                lineTo(5.45f, 4.93f)
                lineTo(18.05f, 4.93f)
                lineTo(18.05f, 7.03f)
                moveTo(11.75f, 4.93f)
                lineTo(11.75f, 18.37f)
                moveTo(8.81f, 18.37f)
                lineTo(14.69f, 18.37f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.08f, 4.39f)
                lineTo(5.48f, 4.42f)
                lineTo(5.21f, 4.52f)
                lineTo(4.95f, 4.77f)
                moveTo(4.91f, 5.97f)
                lineTo(4.92f, 5.97f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(2.43f, 10.18f)
                quadTo(2.8f, 11.66f, 4.28f, 12.03f)
                quadTo(2.8f, 12.4f, 2.43f, 13.88f)
                quadTo(2.06f, 12.4f, 0.58f, 12.03f)
                quadTo(2.06f, 11.66f, 2.43f, 10.18f)
                moveTo(22.27f, 0.57f)
                quadTo(22.54f, 1.52f, 23.49f, 1.79f)
                quadTo(22.54f, 2.06f, 22.27f, 3.01f)
                quadTo(22f, 2.06f, 21.05f, 1.79f)
                quadTo(22f, 1.52f, 22.27f, 0.57f)
            }
        }.build()
    }

    val Upload: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Upload", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFF3FDDA4))
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(18.89f, 13.75f)
                lineTo(18.89f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 18.79f)
                lineTo(6.29f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, true, 4.61f, 17.11f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.6f, 2.8f)
                quadTo(12f, 2.8f, 11.6f, 2.9f)
                quadTo(11.1f, 3f, 10.7f, 3.3f)
                quadTo(10.3f, 3.5f, 8.2f, 5.7f)
                lineTo(5.7f, 8.2f)
                quadTo(5.5f, 8.6f, 5.3f, 9.1f)
                quadTo(5.2f, 9.7f, 5.2f, 10.4f)
                quadTo(5.3f, 11.2f, 5.3f, 11.5f)
                quadTo(5.2f, 11.8f, 5f, 12f)
                quadTo(4.8f, 12.3f, 4.2f, 12.7f)
                quadTo(3.6f, 13.1f, 3.3f, 13.6f)
                quadTo(3.1f, 14.1f, 3f, 16f)
                quadTo(3f, 18f, 3.1f, 18.6f)
                quadTo(3.2f, 19.2f, 3.5f, 19.7f)
                quadTo(3.7f, 20.2f, 4f, 20.5f)
                quadTo(4.3f, 20.8f, 4.7f, 21.1f)
                quadTo(5.1f, 21.3f, 5.7f, 21.5f)
                quadTo(6.2f, 21.7f, 12f, 21.7f)
                quadTo(17.8f, 21.7f, 18.5f, 21.6f)
                quadTo(19.2f, 21.5f, 19.6f, 21.3f)
                quadTo(19.9f, 21.1f, 20.2f, 20.8f)
                quadTo(20.6f, 20.5f, 20.8f, 20.1f)
                quadTo(21.1f, 19.8f, 21.3f, 19.4f)
                quadTo(21.4f, 19f, 21.5f, 18.4f)
                quadTo(21.6f, 17.8f, 21.6f, 16.2f)
                quadTo(21.6f, 14.5f, 21.5f, 14.1f)
                quadTo(21.4f, 13.8f, 21.2f, 13.4f)
                quadTo(21f, 13f, 20.4f, 12.7f)
                quadTo(19.8f, 12.3f, 19.6f, 12f)
                quadTo(19.4f, 11.8f, 19.3f, 11.5f)
                quadTo(19.3f, 11.2f, 19.4f, 10.7f)
                lineTo(19.4f, 9.8f)
                quadTo(19.4f, 9.4f, 19.3f, 9.1f)
                quadTo(19.2f, 8.7f, 19f, 8.4f)
                quadTo(18.8f, 8.1f, 16.4f, 5.7f)
                quadTo(14.1f, 3.4f, 13.6f, 3.1f)
                quadTo(13.1f, 2.9f, 12.6f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2f)
                quadTo(11.4f, 2f, 11f, 2.1f)
                quadTo(10.6f, 2.2f, 10.2f, 2.5f)
                quadTo(9.8f, 2.7f, 7.6f, 4.9f)
                quadTo(5.4f, 7.1f, 5.2f, 7.4f)
                quadTo(4.9f, 7.8f, 4.8f, 8.3f)
                quadTo(4.6f, 8.9f, 4.7f, 9.6f)
                quadTo(4.8f, 10.4f, 4.7f, 10.7f)
                quadTo(4.7f, 11f, 4.5f, 11.2f)
                quadTo(4.2f, 11.5f, 3.6f, 11.9f)
                quadTo(3f, 12.3f, 2.8f, 12.8f)
                quadTo(2.5f, 13.3f, 2.5f, 15.2f)
                quadTo(2.5f, 17.2f, 2.6f, 17.8f)
                quadTo(2.7f, 18.4f, 2.9f, 18.9f)
                quadTo(3.2f, 19.4f, 3.5f, 19.7f)
                quadTo(3.8f, 20f, 4.2f, 20.3f)
                quadTo(4.6f, 20.5f, 5.1f, 20.7f)
                quadTo(5.7f, 20.9f, 11.4f, 20.9f)
                quadTo(17.2f, 20.9f, 17.9f, 20.8f)
                quadTo(18.6f, 20.7f, 19f, 20.5f)
                quadTo(19.4f, 20.3f, 19.7f, 20f)
                quadTo(20f, 19.7f, 20.3f, 19.3f)
                quadTo(20.6f, 19f, 20.7f, 18.6f)
                quadTo(20.9f, 18.2f, 21f, 17.6f)
                lineTo(21f, 13.3f)
                quadTo(20.9f, 13f, 20.6f, 12.6f)
                quadTo(20.4f, 12.2f, 19.8f, 11.9f)
                quadTo(19.3f, 11.5f, 19.1f, 11.2f)
                quadTo(18.8f, 11f, 18.8f, 10.7f)
                quadTo(18.7f, 10.4f, 18.8f, 9.9f)
                quadTo(18.9f, 9.4f, 18.9f, 9f)
                quadTo(18.9f, 8.6f, 18.7f, 8.3f)
                quadTo(18.6f, 7.9f, 18.4f, 7.6f)
                quadTo(18.2f, 7.3f, 15.9f, 4.9f)
                quadTo(13.5f, 2.6f, 13f, 2.3f)
                quadTo(12.6f, 2.1f, 12f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 14.17f)
                lineTo(11.75f, 4.93f)
                moveTo(7.55f, 9.13f)
                lineTo(11.75f, 4.93f)
                lineTo(15.95f, 9.13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 14.17f)
                lineTo(11.75f, 4.93f)
                moveTo(7.55f, 9.13f)
                lineTo(11.75f, 4.93f)
                lineTo(15.95f, 9.13f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 13.75f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(17.21f, 18.79f)
                arcTo(1.68f, 1.68f, 0f, false, false, 18.89f, 17.11f)
                lineTo(18.89f, 13.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.49f, 14.39f)
                lineTo(6.61f, 14.4f)
                lineTo(6.28f, 14.56f)
                moveTo(6.25f, 16.05f)
                lineTo(6.26f, 16.05f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.83f, 4.14f)
                curveTo(16.23f, 3.63f, 15.13f, 2.95f, 15.13f, 2.1f)
                curveTo(15.13f, 0.91f, 16.49f, 0.74f, 16.83f, 1.67f)
                curveTo(17.17f, 0.74f, 18.53f, 0.91f, 18.53f, 2.1f)
                curveTo(18.53f, 2.95f, 17.43f, 3.63f, 16.83f, 4.14f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val User: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:User", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530)),
                stroke = SolidColor(Color(0x381D1530)),
                strokeLineWidth = 4.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.2f, 8.9f)
                arcTo(3.7f, 3.7f, 0f, true, true, 8.8f, 8.9f)
                arcTo(3.7f, 3.7f, 0f, true, true, 16.2f, 8.9f)
                moveTo(5.5f, 20.4f)
                lineTo(5.5f, 19f)
                arcTo(4.2f, 4.2f, 0f, false, true, 9.7f, 14.8f)
                lineTo(15.3f, 14.8f)
                arcTo(4.2f, 4.2f, 0f, false, true, 19.5f, 19f)
                lineTo(19.5f, 20.4f)
                close()
            }
            path(
                fill = SolidColor(Color(0x4C000000)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 5.04f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.7f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 8.3f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 15.7f, 8.1f)
                moveTo(5f, 19.6f)
                lineTo(5f, 18.2f)
                arcTo(4.2f, 4.2f, 0f, false, true, 9.2f, 14f)
                lineTo(14.8f, 14f)
                arcTo(4.2f, 4.2f, 0f, false, true, 19f, 18.2f)
                lineTo(19f, 19.6f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.4f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.7f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 8.3f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 15.7f, 8.1f)
                moveTo(5f, 19.6f)
                lineTo(5f, 18.2f)
                arcTo(4.2f, 4.2f, 0f, false, true, 9.2f, 14f)
                lineTo(14.8f, 14f)
                arcTo(4.2f, 4.2f, 0f, false, true, 19f, 18.2f)
                lineTo(19f, 19.6f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(15.7f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 8.3f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 15.7f, 8.1f)
                moveTo(5f, 19.6f)
                lineTo(5f, 18.2f)
                arcTo(4.2f, 4.2f, 0f, false, true, 9.2f, 14f)
                lineTo(14.8f, 14f)
                arcTo(4.2f, 4.2f, 0f, false, true, 19f, 18.2f)
                lineTo(19f, 19.6f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.7f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 8.3f, 8.1f)
                arcTo(3.7f, 3.7f, 0f, true, true, 15.7f, 8.1f)
                moveTo(5f, 19.6f)
                lineTo(5f, 18.2f)
                arcTo(4.2f, 4.2f, 0f, false, true, 9.2f, 14f)
                lineTo(14.8f, 14f)
                arcTo(4.2f, 4.2f, 0f, false, true, 19f, 18.2f)
                lineTo(19f, 19.6f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.5f, 6.9f)
                quadTo(9.9f, 5.8f, 11f, 5.4f)
                moveTo(7.2f, 17.4f)
                quadTo(7.4f, 16.4f, 8.4f, 16f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(19.6f, 1.6f)
                quadTo(19.96f, 3.04f, 21.4f, 3.4f)
                quadTo(19.96f, 3.76f, 19.6f, 5.2f)
                quadTo(19.24f, 3.76f, 17.8f, 3.4f)
                quadTo(19.24f, 3.04f, 19.6f, 1.6f)
                moveTo(1.9f, 21f)
                quadTo(2.1f, 21.8f, 2.9f, 22f)
                quadTo(2.1f, 22.2f, 1.9f, 23f)
                quadTo(1.7f, 22.2f, 0.9f, 22f)
                quadTo(1.7f, 21.8f, 1.9f, 21f)
            }
        }.build()
    }

    val Users: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Users", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(15.8f, 2.8f)
                quadTo(15f, 2.8f, 14.3f, 3f)
                quadTo(13.5f, 3.2f, 13f, 3.6f)
                quadTo(12.5f, 4f, 12.2f, 4.1f)
                quadTo(12f, 4.3f, 10.8f, 4.1f)
                quadTo(9.6f, 4f, 9.2f, 4.1f)
                quadTo(8.7f, 4.1f, 8.3f, 4.3f)
                quadTo(7.8f, 4.4f, 7.4f, 4.6f)
                quadTo(7f, 4.9f, 6.6f, 5.1f)
                quadTo(6.3f, 5.4f, 5.8f, 6f)
                quadTo(5.4f, 6.6f, 5.1f, 7.2f)
                quadTo(4.9f, 7.8f, 4.8f, 8.5f)
                quadTo(4.7f, 9.2f, 4.8f, 9.9f)
                quadTo(4.9f, 10.6f, 5.3f, 11.4f)
                quadTo(5.7f, 12.3f, 5.7f, 12.7f)
                quadTo(5.7f, 13f, 5.5f, 13.4f)
                quadTo(5.3f, 13.7f, 4.7f, 14.2f)
                quadTo(4.1f, 14.6f, 3.6f, 15.1f)
                quadTo(3.2f, 15.5f, 2.9f, 16.1f)
                quadTo(2.6f, 16.6f, 2.4f, 17.2f)
                quadTo(2.3f, 17.8f, 2.2f, 19.2f)
                quadTo(2.2f, 20.5f, 2.4f, 20.9f)
                quadTo(2.6f, 21.3f, 2.9f, 21.6f)
                lineTo(3.5f, 22f)
                quadTo(3.8f, 22.1f, 4.1f, 22.1f)
                quadTo(4.4f, 22.2f, 4.7f, 22.1f)
                quadTo(5f, 22f, 5.7f, 21.7f)
                quadTo(6.4f, 21.4f, 9.7f, 21.4f)
                quadTo(13f, 21.4f, 13.3f, 21.5f)
                quadTo(13.6f, 21.5f, 14.1f, 21.8f)
                quadTo(14.6f, 22f, 14.9f, 22.1f)
                quadTo(15.3f, 22.2f, 15.6f, 22.1f)
                quadTo(16f, 22f, 16.5f, 21.7f)
                quadTo(17f, 21.5f, 17.6f, 21.4f)
                quadTo(18.1f, 21.4f, 18.4f, 21.5f)
                quadTo(18.6f, 21.5f, 19.1f, 21.8f)
                quadTo(19.6f, 22f, 20f, 22.1f)
                quadTo(20.4f, 22.2f, 20.9f, 22f)
                quadTo(21.4f, 21.8f, 21.8f, 21.5f)
                quadTo(22.1f, 21.1f, 22.2f, 20.8f)
                quadTo(22.4f, 20.6f, 22.4f, 20.2f)
                lineTo(22.4f, 18.5f)
                quadTo(22.4f, 17f, 22.3f, 16.4f)
                quadTo(22.1f, 15.8f, 21.8f, 15.1f)
                quadTo(21.5f, 14.5f, 21.2f, 14f)
                quadTo(20.8f, 13.6f, 20.3f, 13.2f)
                quadTo(19.8f, 12.7f, 19.6f, 12.3f)
                quadTo(19.4f, 11.9f, 19.5f, 11.6f)
                quadTo(19.5f, 11.3f, 19.9f, 10.6f)
                quadTo(20.3f, 10f, 20.5f, 9.4f)
                quadTo(20.7f, 8.8f, 20.7f, 8f)
                quadTo(20.7f, 7.2f, 20.6f, 6.6f)
                quadTo(20.4f, 6f, 20f, 5.3f)
                quadTo(19.6f, 4.6f, 18.9f, 4f)
                quadTo(18.2f, 3.4f, 17.4f, 3.1f)
                quadTo(16.6f, 2.8f, 15.8f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(15.3f, 2f)
                quadTo(14.5f, 2f, 13.7f, 2.2f)
                quadTo(13f, 2.4f, 12.4f, 2.8f)
                quadTo(11.9f, 3.2f, 11.7f, 3.3f)
                quadTo(11.4f, 3.5f, 10.2f, 3.3f)
                quadTo(9f, 3.2f, 8.6f, 3.3f)
                quadTo(8.2f, 3.3f, 7.7f, 3.5f)
                quadTo(7.3f, 3.6f, 6.8f, 3.8f)
                quadTo(6.4f, 4.1f, 6.1f, 4.3f)
                quadTo(5.8f, 4.6f, 5.3f, 5.2f)
                quadTo(4.8f, 5.8f, 4.6f, 6.4f)
                quadTo(4.3f, 7f, 4.2f, 7.7f)
                quadTo(4.1f, 8.4f, 4.3f, 9.1f)
                quadTo(4.4f, 9.8f, 4.8f, 10.6f)
                quadTo(5.2f, 11.5f, 5.2f, 11.9f)
                quadTo(5.1f, 12.2f, 4.9f, 12.6f)
                quadTo(4.7f, 12.9f, 4.1f, 13.4f)
                quadTo(3.5f, 13.8f, 3.1f, 14.3f)
                quadTo(2.7f, 14.7f, 2.4f, 15.3f)
                quadTo(2f, 15.8f, 1.9f, 16.4f)
                quadTo(1.7f, 17f, 1.7f, 18.4f)
                quadTo(1.7f, 19.7f, 1.9f, 20.1f)
                quadTo(2f, 20.5f, 2.3f, 20.8f)
                lineTo(2.9f, 21.2f)
                quadTo(3.2f, 21.3f, 3.5f, 21.3f)
                quadTo(3.8f, 21.4f, 4.2f, 21.3f)
                quadTo(4.5f, 21.2f, 5.2f, 20.9f)
                quadTo(5.8f, 20.6f, 9.2f, 20.6f)
                quadTo(12.5f, 20.6f, 12.8f, 20.7f)
                quadTo(13f, 20.7f, 13.5f, 21f)
                quadTo(14f, 21.2f, 14.4f, 21.3f)
                quadTo(14.7f, 21.4f, 15.1f, 21.3f)
                quadTo(15.4f, 21.2f, 16f, 20.9f)
                quadTo(16.5f, 20.7f, 17f, 20.6f)
                quadTo(17.5f, 20.6f, 17.8f, 20.7f)
                quadTo(18.1f, 20.7f, 18.6f, 21f)
                quadTo(19f, 21.2f, 19.4f, 21.3f)
                quadTo(19.8f, 21.4f, 20.3f, 21.2f)
                quadTo(20.9f, 21f, 21.2f, 20.7f)
                quadTo(21.6f, 20.3f, 21.7f, 20f)
                quadTo(21.8f, 19.8f, 21.8f, 19.4f)
                quadTo(21.9f, 19.1f, 21.9f, 17.7f)
                quadTo(21.9f, 16.2f, 21.7f, 15.6f)
                quadTo(21.6f, 15f, 21.3f, 14.3f)
                quadTo(21f, 13.7f, 20.6f, 13.2f)
                quadTo(20.3f, 12.8f, 19.8f, 12.4f)
                quadTo(19.2f, 11.9f, 19.1f, 11.5f)
                quadTo(18.9f, 11.1f, 18.9f, 10.8f)
                quadTo(19f, 10.5f, 19.3f, 9.8f)
                quadTo(19.7f, 9.2f, 19.9f, 8.6f)
                quadTo(20.1f, 8f, 20.1f, 7.2f)
                quadTo(20.2f, 6.4f, 20f, 5.8f)
                quadTo(19.9f, 5.2f, 19.4f, 4.5f)
                quadTo(19f, 3.8f, 18.3f, 3.2f)
                quadTo(17.7f, 2.6f, 16.9f, 2.3f)
                quadTo(16.1f, 2f, 15.3f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(12.17f, 8.29f)
                arcTo(2.94f, 2.94f, 0f, true, true, 6.29f, 8.29f)
                arcTo(2.94f, 2.94f, 0f, true, true, 12.17f, 8.29f)
                moveTo(3.77f, 19.21f)
                lineTo(3.77f, 17.95f)
                arcTo(3.36f, 3.36f, 0f, false, true, 7.13f, 14.59f)
                lineTo(11.33f, 14.59f)
                arcTo(3.36f, 3.36f, 0f, false, true, 14.69f, 17.95f)
                lineTo(14.69f, 19.21f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(13.17f, 4.82f)
                arcTo(2.94f, 2.94f, 0f, true, true, 14.24f, 9.84f)
                arcTo(5.25f, 5.25f, 0f, false, false, 13.17f, 4.82f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(16.37f, 13.33f)
                arcTo(3.36f, 3.36f, 0f, false, true, 19.73f, 16.69f)
                lineTo(19.73f, 19.21f)
                lineTo(17f, 19.21f)
                lineTo(17f, 17.95f)
                curveTo(17f, 16.06f, 16.37f, 14.59f, 16.37f, 13.33f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.17f, 8.29f)
                arcTo(2.94f, 2.94f, 0f, true, true, 6.29f, 8.29f)
                arcTo(2.94f, 2.94f, 0f, true, true, 12.17f, 8.29f)
                moveTo(3.77f, 19.21f)
                lineTo(3.77f, 17.95f)
                arcTo(3.36f, 3.36f, 0f, false, true, 7.13f, 14.59f)
                lineTo(11.33f, 14.59f)
                arcTo(3.36f, 3.36f, 0f, false, true, 14.69f, 17.95f)
                lineTo(14.69f, 19.21f)
                moveTo(13.88f, 4.36f)
                arcTo(2.94f, 2.94f, 0f, true, true, 15.08f, 9.97f)
                moveTo(16.37f, 13.33f)
                arcTo(3.36f, 3.36f, 0f, false, true, 19.73f, 16.69f)
                lineTo(19.73f, 19.21f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.17f, 7.01f)
                lineTo(8.6f, 7.19f)
                lineTo(8.17f, 7.57f)
                moveTo(8.14f, 8.99f)
                lineTo(8.15f, 8.99f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(21.31f, 0.69f)
                lineTo(21.86f, 1.81f)
                lineTo(23.1f, 1.99f)
                lineTo(22.21f, 2.87f)
                lineTo(22.42f, 4.1f)
                lineTo(21.31f, 3.52f)
                lineTo(20.2f, 4.1f)
                lineTo(20.41f, 2.87f)
                lineTo(19.52f, 1.99f)
                lineTo(20.76f, 1.81f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(1.79f, 11.77f)
                quadTo(2.06f, 12.72f, 3.01f, 12.99f)
                quadTo(2.06f, 13.26f, 1.79f, 14.21f)
                quadTo(1.52f, 13.26f, 0.57f, 12.99f)
                quadTo(1.52f, 12.72f, 1.79f, 11.77f)
            }
        }.build()
    }

    val Wifi: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Wifi", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12f, 4.3f)
                quadTo(11f, 4.3f, 9.8f, 4.5f)
                quadTo(8.6f, 4.7f, 7.6f, 5.1f)
                quadTo(6.6f, 5.5f, 5.6f, 6.1f)
                quadTo(4.6f, 6.7f, 3.7f, 7.4f)
                quadTo(2.8f, 8.1f, 2.4f, 8.6f)
                quadTo(2f, 9f, 2f, 11f)
                quadTo(2f, 13f, 2.3f, 13.3f)
                quadTo(2.6f, 13.5f, 3.1f, 13.8f)
                quadTo(3.7f, 14.1f, 4.3f, 14.8f)
                quadTo(4.9f, 15.5f, 5.6f, 15.9f)
                quadTo(6.3f, 16.3f, 6.9f, 17f)
                quadTo(7.4f, 17.7f, 8.3f, 18.1f)
                quadTo(9.2f, 18.5f, 9.6f, 19.1f)
                quadTo(10f, 19.8f, 10.3f, 20f)
                quadTo(10.6f, 20.3f, 11f, 20.5f)
                quadTo(11.4f, 20.7f, 12f, 20.8f)
                quadTo(12.6f, 20.9f, 12.9f, 20.8f)
                quadTo(13.3f, 20.7f, 13.6f, 20.5f)
                quadTo(14f, 20.3f, 14.3f, 20f)
                quadTo(14.6f, 19.7f, 15f, 19.1f)
                quadTo(15.4f, 18.5f, 16.3f, 18.1f)
                quadTo(17.1f, 17.7f, 17.7f, 17f)
                quadTo(18.3f, 16.3f, 19f, 15.9f)
                quadTo(19.7f, 15.6f, 19.9f, 15.3f)
                quadTo(20.2f, 15.1f, 20.5f, 14.6f)
                quadTo(20.9f, 14.1f, 21.5f, 13.8f)
                quadTo(22.1f, 13.5f, 22.4f, 13.3f)
                quadTo(22.7f, 13f, 22.9f, 12.7f)
                quadTo(23.1f, 12.4f, 23.1f, 11f)
                quadTo(23.1f, 9.7f, 22.9f, 9.4f)
                quadTo(22.8f, 9.1f, 22f, 8.4f)
                quadTo(21.3f, 7.6f, 20.4f, 7f)
                quadTo(19.5f, 6.3f, 18.8f, 5.9f)
                quadTo(18.1f, 5.5f, 17.3f, 5.2f)
                quadTo(16.6f, 4.9f, 15.6f, 4.7f)
                quadTo(14.6f, 4.4f, 13.8f, 4.4f)
                quadTo(13f, 4.3f, 12f, 4.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.4f, 3.5f)
                quadTo(10.4f, 3.5f, 9.2f, 3.7f)
                quadTo(8.1f, 3.9f, 7f, 4.3f)
                quadTo(6f, 4.7f, 5f, 5.3f)
                quadTo(4f, 5.9f, 3.1f, 6.6f)
                quadTo(2.2f, 7.3f, 1.8f, 7.8f)
                quadTo(1.4f, 8.2f, 1.4f, 10.2f)
                quadTo(1.4f, 12.2f, 1.7f, 12.5f)
                quadTo(2f, 12.7f, 2.6f, 13f)
                quadTo(3.1f, 13.3f, 3.7f, 14f)
                quadTo(4.3f, 14.7f, 5f, 15.1f)
                quadTo(5.8f, 15.5f, 6.3f, 16.2f)
                quadTo(6.9f, 16.9f, 7.8f, 17.3f)
                quadTo(8.6f, 17.7f, 9.1f, 18.3f)
                quadTo(9.5f, 19f, 9.8f, 19.2f)
                quadTo(10.1f, 19.5f, 10.5f, 19.7f)
                quadTo(10.9f, 19.9f, 11.4f, 20f)
                quadTo(12f, 20.1f, 12.4f, 20f)
                quadTo(12.7f, 19.9f, 13.1f, 19.7f)
                quadTo(13.5f, 19.5f, 13.8f, 19.2f)
                quadTo(14.1f, 18.9f, 14.5f, 18.3f)
                quadTo(14.9f, 17.7f, 15.7f, 17.3f)
                quadTo(16.6f, 16.9f, 17.2f, 16.2f)
                quadTo(17.8f, 15.5f, 18.4f, 15.1f)
                quadTo(19.1f, 14.8f, 19.4f, 14.5f)
                quadTo(19.6f, 14.3f, 20f, 13.8f)
                quadTo(20.3f, 13.3f, 20.9f, 13f)
                quadTo(21.5f, 12.7f, 21.8f, 12.5f)
                quadTo(22.1f, 12.2f, 22.3f, 11.9f)
                quadTo(22.6f, 11.6f, 22.6f, 10.2f)
                quadTo(22.6f, 8.9f, 22.4f, 8.6f)
                quadTo(22.2f, 8.3f, 21.5f, 7.6f)
                quadTo(20.7f, 6.8f, 19.9f, 6.2f)
                quadTo(19f, 5.5f, 18.3f, 5.1f)
                quadTo(17.5f, 4.7f, 16.8f, 4.4f)
                quadTo(16f, 4.1f, 15f, 3.9f)
                quadTo(14.1f, 3.6f, 13.2f, 3.6f)
                quadTo(12.4f, 3.5f, 11.4f, 3.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.69f, 14.55f)
                arcTo(3.99f, 3.99f, 0f, false, true, 14.81f, 14.55f)
                moveTo(6.12f, 12.39f)
                arcTo(7.35f, 7.35f, 0f, false, true, 17.38f, 12.39f)
                moveTo(3.55f, 10.23f)
                arcTo(10.71f, 10.71f, 0f, false, true, 19.95f, 10.23f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.69f, 14.55f)
                arcTo(3.99f, 3.99f, 0f, false, true, 14.81f, 14.55f)
                moveTo(6.12f, 12.39f)
                arcTo(7.35f, 7.35f, 0f, false, true, 17.38f, 12.39f)
                moveTo(3.55f, 10.23f)
                arcTo(10.71f, 10.71f, 0f, false, true, 19.95f, 10.23f)
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.49f, 17.11f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 17.11f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 17.11f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                stroke = SolidColor(Color(0xFF5BC6FF)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.49f, 17.11f)
                arcTo(0.74f, 0.74f, 0f, true, true, 11.02f, 17.11f)
                arcTo(0.74f, 0.74f, 0f, true, true, 12.49f, 17.11f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.46f, 7.18f)
                lineTo(5.53f, 7.74f)
                lineTo(4.58f, 8.44f)
                moveTo(3.69f, 9.26f)
                lineTo(3.7f, 9.26f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(18.43f, 0.69f)
                lineTo(18.98f, 1.81f)
                lineTo(20.22f, 1.99f)
                lineTo(19.33f, 2.87f)
                lineTo(19.54f, 4.1f)
                lineTo(18.43f, 3.52f)
                lineTo(17.32f, 4.1f)
                lineTo(17.53f, 2.87f)
                lineTo(16.64f, 1.99f)
                lineTo(17.88f, 1.81f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val X: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:X", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(7.4f, 4.5f)
                quadTo(7f, 4.5f, 6.4f, 4.6f)
                quadTo(5.9f, 4.8f, 5.6f, 5.1f)
                quadTo(5.2f, 5.3f, 4.9f, 5.7f)
                quadTo(4.6f, 6.1f, 4.5f, 6.5f)
                quadTo(4.3f, 7f, 4.4f, 7.4f)
                quadTo(4.4f, 7.9f, 4.5f, 8.4f)
                quadTo(4.7f, 8.9f, 5.9f, 10.2f)
                quadTo(7.2f, 11.5f, 7.4f, 12f)
                quadTo(7.5f, 12.4f, 7.4f, 12.8f)
                quadTo(7.3f, 13.3f, 6.1f, 14.4f)
                quadTo(5f, 15.6f, 4.8f, 16f)
                quadTo(4.5f, 16.5f, 4.4f, 16.9f)
                quadTo(4.3f, 17.3f, 4.3f, 17.6f)
                quadTo(4.4f, 18f, 4.4f, 18.3f)
                quadTo(4.5f, 18.6f, 4.7f, 19f)
                quadTo(4.9f, 19.3f, 5.2f, 19.6f)
                quadTo(5.5f, 19.9f, 5.9f, 20.1f)
                quadTo(6.3f, 20.3f, 6.8f, 20.4f)
                lineTo(7.6f, 20.4f)
                quadTo(8.1f, 20.3f, 8.6f, 20f)
                quadTo(9.1f, 19.8f, 10.3f, 18.6f)
                quadTo(11.5f, 17.5f, 12f, 17.3f)
                quadTo(12.4f, 17.2f, 12.8f, 17.4f)
                quadTo(13.2f, 17.5f, 14.3f, 18.6f)
                quadTo(15.4f, 19.7f, 15.9f, 20f)
                quadTo(16.3f, 20.2f, 16.6f, 20.3f)
                quadTo(17f, 20.4f, 17.4f, 20.4f)
                quadTo(17.8f, 20.4f, 18.1f, 20.3f)
                quadTo(18.5f, 20.2f, 18.8f, 20f)
                quadTo(19.1f, 19.8f, 19.4f, 19.5f)
                quadTo(19.7f, 19.2f, 19.9f, 18.8f)
                quadTo(20.1f, 18.4f, 20.2f, 18f)
                quadTo(20.3f, 17.5f, 20.2f, 17.1f)
                quadTo(20.2f, 16.6f, 19.9f, 16.1f)
                quadTo(19.6f, 15.6f, 18.5f, 14.4f)
                lineTo(17.2f, 13.1f)
                quadTo(17.1f, 12.9f, 17.1f, 12.6f)
                quadTo(17.1f, 12.4f, 17.2f, 12f)
                quadTo(17.4f, 11.5f, 18.5f, 10.4f)
                quadTo(19.6f, 9.4f, 19.8f, 8.9f)
                quadTo(20.1f, 8.5f, 20.2f, 8.1f)
                quadTo(20.3f, 7.8f, 20.3f, 7.4f)
                quadTo(20.3f, 7f, 20.2f, 6.6f)
                quadTo(20f, 6.2f, 19.9f, 5.9f)
                quadTo(19.7f, 5.6f, 19.4f, 5.3f)
                quadTo(19.1f, 5f, 18.7f, 4.8f)
                quadTo(18.3f, 4.6f, 17.9f, 4.5f)
                lineTo(17f, 4.5f)
                quadTo(16.6f, 4.6f, 16f, 4.9f)
                quadTo(15.4f, 5.2f, 14.3f, 6.3f)
                quadTo(13.1f, 7.4f, 12.9f, 7.5f)
                quadTo(12.6f, 7.7f, 12.4f, 7.7f)
                quadTo(12.2f, 7.7f, 11.8f, 7.5f)
                quadTo(11.4f, 7.3f, 10.1f, 6.1f)
                quadTo(8.9f, 4.9f, 8.4f, 4.7f)
                quadTo(7.9f, 4.5f, 7.4f, 4.5f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.9f, 3.7f)
                quadTo(6.4f, 3.7f, 5.9f, 3.8f)
                quadTo(5.4f, 4f, 5f, 4.3f)
                quadTo(4.6f, 4.5f, 4.4f, 4.9f)
                quadTo(4.1f, 5.3f, 3.9f, 5.7f)
                quadTo(3.8f, 6.2f, 3.8f, 6.6f)
                quadTo(3.8f, 7.1f, 4f, 7.6f)
                quadTo(4.2f, 8.1f, 5.4f, 9.4f)
                quadTo(6.6f, 10.7f, 6.8f, 11.2f)
                quadTo(7f, 11.6f, 6.8f, 12f)
                quadTo(6.7f, 12.5f, 5.6f, 13.6f)
                quadTo(4.5f, 14.8f, 4.2f, 15.2f)
                quadTo(3.9f, 15.7f, 3.9f, 16.1f)
                quadTo(3.8f, 16.5f, 3.8f, 16.8f)
                quadTo(3.8f, 17.2f, 3.9f, 17.5f)
                quadTo(4f, 17.8f, 4.2f, 18.2f)
                quadTo(4.4f, 18.5f, 4.7f, 18.8f)
                quadTo(5f, 19.1f, 5.4f, 19.3f)
                quadTo(5.8f, 19.5f, 6.2f, 19.6f)
                lineTo(7.1f, 19.6f)
                quadTo(7.5f, 19.5f, 8.1f, 19.2f)
                quadTo(8.6f, 19f, 9.8f, 17.8f)
                quadTo(11f, 16.7f, 11.4f, 16.5f)
                quadTo(11.8f, 16.4f, 12.2f, 16.6f)
                quadTo(12.6f, 16.7f, 13.8f, 17.8f)
                quadTo(14.9f, 18.9f, 15.3f, 19.2f)
                quadTo(15.7f, 19.4f, 16.1f, 19.5f)
                quadTo(16.4f, 19.6f, 16.8f, 19.6f)
                quadTo(17.2f, 19.6f, 17.6f, 19.5f)
                quadTo(17.9f, 19.4f, 18.2f, 19.2f)
                quadTo(18.6f, 19f, 18.9f, 18.7f)
                quadTo(19.2f, 18.4f, 19.4f, 18f)
                quadTo(19.6f, 17.6f, 19.7f, 17.2f)
                lineTo(19.7f, 16.3f)
                quadTo(19.6f, 15.8f, 19.3f, 15.3f)
                quadTo(19f, 14.8f, 17.9f, 13.6f)
                quadTo(16.8f, 12.5f, 16.7f, 12.3f)
                quadTo(16.6f, 12.1f, 16.6f, 11.8f)
                quadTo(16.5f, 11.6f, 16.7f, 11.2f)
                quadTo(16.9f, 10.7f, 17.9f, 9.6f)
                quadTo(19f, 8.6f, 19.3f, 8.1f)
                quadTo(19.5f, 7.7f, 19.6f, 7.3f)
                quadTo(19.7f, 7f, 19.7f, 6.6f)
                quadTo(19.7f, 6.2f, 19.6f, 5.8f)
                quadTo(19.5f, 5.4f, 19.3f, 5.1f)
                quadTo(19.1f, 4.8f, 18.8f, 4.5f)
                quadTo(18.5f, 4.2f, 18.2f, 4f)
                quadTo(17.8f, 3.8f, 17.3f, 3.7f)
                lineTo(16.4f, 3.7f)
                quadTo(16f, 3.8f, 15.4f, 4.1f)
                quadTo(14.9f, 4.4f, 13.7f, 5.5f)
                quadTo(12.6f, 6.6f, 12.3f, 6.7f)
                quadTo(12.1f, 6.9f, 11.8f, 6.9f)
                quadTo(11.6f, 6.9f, 11.2f, 6.7f)
                quadTo(10.8f, 6.5f, 9.6f, 5.3f)
                quadTo(8.3f, 4.1f, 7.8f, 3.9f)
                quadTo(7.4f, 3.7f, 6.9f, 3.7f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 6.61f)
                lineTo(16.79f, 16.69f)
                moveTo(16.79f, 6.61f)
                lineTo(6.71f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 6.61f)
                lineTo(16.79f, 16.69f)
                moveTo(16.79f, 6.61f)
                lineTo(6.71f, 16.69f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.43f, 6.22f)
                lineTo(14.81f, 7.82f)
                moveTo(13.96f, 8.68f)
                lineTo(13.97f, 8.68f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Zap: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Zap", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(13.4f, 2.4f)
                quadTo(13f, 2.4f, 12.7f, 2.5f)
                lineTo(12.1f, 2.9f)
                quadTo(11.8f, 3.2f, 8f, 8f)
                quadTo(4.3f, 12.9f, 4.1f, 13.4f)
                quadTo(3.9f, 13.9f, 3.9f, 14.2f)
                quadTo(3.9f, 14.6f, 4f, 14.8f)
                quadTo(4.1f, 15.1f, 4.5f, 15.5f)
                quadTo(4.9f, 16f, 5.3f, 16.1f)
                quadTo(5.8f, 16.3f, 6.8f, 16.3f)
                quadTo(7.9f, 16.3f, 8.2f, 16.4f)
                quadTo(8.4f, 16.5f, 8.6f, 16.7f)
                lineTo(8.9f, 17.3f)
                quadTo(9.1f, 17.7f, 9f, 19.1f)
                quadTo(8.9f, 20.5f, 9f, 20.8f)
                quadTo(9f, 21.2f, 9.2f, 21.5f)
                quadTo(9.4f, 21.8f, 9.6f, 22f)
                quadTo(9.8f, 22.1f, 10f, 22.3f)
                quadTo(10.3f, 22.5f, 10.6f, 22.5f)
                quadTo(10.9f, 22.6f, 11.4f, 22.5f)
                quadTo(11.8f, 22.4f, 12.2f, 22.1f)
                quadTo(12.7f, 21.8f, 16.5f, 17f)
                quadTo(20.3f, 12.1f, 20.5f, 11.8f)
                lineTo(20.7f, 11.2f)
                lineTo(20.7f, 10.6f)
                quadTo(20.7f, 10.3f, 20.6f, 10f)
                quadTo(20.5f, 9.8f, 20.3f, 9.5f)
                lineTo(19.9f, 9.1f)
                quadTo(19.7f, 8.9f, 19.3f, 8.8f)
                quadTo(18.9f, 8.6f, 17.8f, 8.6f)
                quadTo(16.7f, 8.6f, 16.3f, 8.4f)
                quadTo(15.9f, 8.2f, 15.7f, 7.8f)
                quadTo(15.5f, 7.4f, 15.6f, 5.9f)
                quadTo(15.7f, 4.4f, 15.6f, 4f)
                quadTo(15.5f, 3.5f, 15.3f, 3.2f)
                lineTo(14.8f, 2.7f)
                quadTo(14.5f, 2.5f, 14.1f, 2.4f)
                quadTo(13.8f, 2.3f, 13.4f, 2.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12.8f, 1.6f)
                quadTo(12.5f, 1.6f, 12.2f, 1.7f)
                quadTo(11.8f, 1.9f, 11.6f, 2.1f)
                quadTo(11.3f, 2.4f, 7.5f, 7.2f)
                quadTo(3.7f, 12.1f, 3.5f, 12.6f)
                quadTo(3.3f, 13.1f, 3.3f, 13.4f)
                quadTo(3.3f, 13.8f, 3.4f, 14f)
                quadTo(3.5f, 14.3f, 3.9f, 14.7f)
                quadTo(4.3f, 15.2f, 4.8f, 15.3f)
                quadTo(5.2f, 15.5f, 6.3f, 15.5f)
                quadTo(7.4f, 15.5f, 7.6f, 15.6f)
                quadTo(7.8f, 15.7f, 8f, 15.9f)
                quadTo(8.2f, 16.1f, 8.4f, 16.5f)
                quadTo(8.5f, 16.9f, 8.4f, 18.3f)
                quadTo(8.3f, 19.7f, 8.4f, 20f)
                quadTo(8.5f, 20.4f, 8.6f, 20.7f)
                quadTo(8.8f, 21f, 9f, 21.2f)
                quadTo(9.2f, 21.3f, 9.5f, 21.5f)
                quadTo(9.8f, 21.7f, 10f, 21.7f)
                quadTo(10.3f, 21.8f, 10.8f, 21.7f)
                quadTo(11.3f, 21.6f, 11.7f, 21.3f)
                quadTo(12.1f, 21f, 15.9f, 16.2f)
                quadTo(19.8f, 11.3f, 19.9f, 11f)
                quadTo(20.1f, 10.7f, 20.1f, 10.4f)
                quadTo(20.2f, 10.2f, 20.2f, 9.8f)
                quadTo(20.2f, 9.5f, 20f, 9.2f)
                quadTo(19.9f, 9f, 19.8f, 8.7f)
                lineTo(19.4f, 8.3f)
                quadTo(19.1f, 8.1f, 18.7f, 8f)
                quadTo(18.3f, 7.8f, 17.2f, 7.8f)
                quadTo(16.2f, 7.8f, 15.8f, 7.6f)
                quadTo(15.4f, 7.4f, 15.2f, 7f)
                quadTo(15f, 6.6f, 15.1f, 5.1f)
                quadTo(15.2f, 3.6f, 15f, 3.2f)
                quadTo(14.9f, 2.7f, 14.7f, 2.4f)
                lineTo(14.2f, 1.9f)
                quadTo(13.9f, 1.7f, 13.6f, 1.6f)
                quadTo(13.2f, 1.5f, 12.8f, 1.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(13.01f, 3.67f)
                lineTo(5.45f, 13.33f)
                lineTo(10.91f, 13.33f)
                lineTo(10.49f, 19.63f)
                lineTo(18.05f, 9.97f)
                lineTo(12.59f, 9.97f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.01f, 3.67f)
                lineTo(5.45f, 13.33f)
                lineTo(10.91f, 13.33f)
                lineTo(10.49f, 19.63f)
                lineTo(18.05f, 9.97f)
                lineTo(12.59f, 9.97f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.77f, 9.2f)
                lineTo(9.92f, 10.28f)
                moveTo(8.99f, 11.47f)
                lineTo(9f, 11.47f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.79f, 4.14f)
                curveTo(17.19f, 3.63f, 16.09f, 2.95f, 16.09f, 2.1f)
                curveTo(16.09f, 0.91f, 17.45f, 0.74f, 17.79f, 1.67f)
                curveTo(18.13f, 0.74f, 19.49f, 0.91f, 19.49f, 2.1f)
                curveTo(19.49f, 2.95f, 18.39f, 3.63f, 17.79f, 4.14f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val HeartFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:HeartFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(9.3f, 3.7f)
                quadTo(8.3f, 3.6f, 7.5f, 3.8f)
                quadTo(6.7f, 3.9f, 6.1f, 4.2f)
                quadTo(5.5f, 4.5f, 5f, 4.9f)
                quadTo(4.4f, 5.4f, 4f, 5.9f)
                quadTo(3.6f, 6.4f, 3.3f, 7f)
                quadTo(3f, 7.6f, 2.8f, 8.3f)
                quadTo(2.7f, 9f, 2.6f, 9.6f)
                quadTo(2.6f, 10.2f, 2.7f, 11f)
                quadTo(2.8f, 11.8f, 3.1f, 12.7f)
                quadTo(3.4f, 13.5f, 3.8f, 14.2f)
                quadTo(4.2f, 14.9f, 4.6f, 15.5f)
                quadTo(5f, 16.1f, 5.7f, 16.9f)
                quadTo(6.4f, 17.7f, 7.4f, 18.6f)
                quadTo(8.4f, 19.4f, 9.8f, 20.4f)
                quadTo(11.1f, 21.4f, 11.5f, 21.5f)
                quadTo(11.9f, 21.7f, 12.4f, 21.7f)
                quadTo(12.9f, 21.7f, 13.7f, 21.2f)
                quadTo(14.5f, 20.7f, 15.9f, 19.6f)
                quadTo(17.4f, 18.5f, 18.2f, 17.6f)
                quadTo(19f, 16.7f, 19.6f, 15.9f)
                quadTo(20.2f, 15.2f, 20.7f, 14.2f)
                quadTo(21.3f, 13.3f, 21.5f, 12.5f)
                quadTo(21.8f, 11.8f, 21.9f, 10.8f)
                quadTo(22f, 9.9f, 21.9f, 9.2f)
                quadTo(21.8f, 8.4f, 21.6f, 7.7f)
                quadTo(21.4f, 7f, 20.9f, 6.4f)
                quadTo(20.5f, 5.8f, 20f, 5.3f)
                quadTo(19.4f, 4.7f, 18.7f, 4.4f)
                quadTo(18f, 4f, 17.3f, 3.8f)
                quadTo(16.6f, 3.6f, 15.9f, 3.6f)
                quadTo(15.2f, 3.6f, 14.7f, 3.7f)
                quadTo(14.2f, 3.8f, 13.5f, 4.1f)
                quadTo(12.8f, 4.4f, 12.5f, 4.4f)
                quadTo(12.2f, 4.5f, 11.2f, 4.1f)
                quadTo(10.2f, 3.8f, 9.3f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.7f, 2.9f)
                quadTo(7.8f, 2.8f, 7f, 3f)
                quadTo(6.2f, 3.1f, 5.6f, 3.4f)
                quadTo(5f, 3.7f, 4.4f, 4.1f)
                quadTo(3.9f, 4.6f, 3.5f, 5.1f)
                quadTo(3.1f, 5.6f, 2.7f, 6.2f)
                quadTo(2.4f, 6.8f, 2.3f, 7.5f)
                quadTo(2.1f, 8.2f, 2.1f, 8.8f)
                quadTo(2.1f, 9.4f, 2.2f, 10.2f)
                quadTo(2.3f, 11f, 2.6f, 11.9f)
                quadTo(2.9f, 12.7f, 3.3f, 13.4f)
                quadTo(3.6f, 14.1f, 4.1f, 14.7f)
                quadTo(4.5f, 15.3f, 5.2f, 16.1f)
                quadTo(5.9f, 16.9f, 6.9f, 17.8f)
                quadTo(7.8f, 18.6f, 9.2f, 19.6f)
                quadTo(10.6f, 20.6f, 11f, 20.7f)
                quadTo(11.4f, 20.9f, 11.8f, 20.9f)
                quadTo(12.3f, 20.9f, 13.1f, 20.4f)
                quadTo(14f, 19.9f, 15.4f, 18.8f)
                quadTo(16.8f, 17.7f, 17.6f, 16.8f)
                quadTo(18.5f, 15.9f, 19.1f, 15.1f)
                quadTo(19.7f, 14.4f, 20.2f, 13.4f)
                quadTo(20.7f, 12.5f, 21f, 11.7f)
                quadTo(21.2f, 11f, 21.3f, 10f)
                quadTo(21.5f, 9.1f, 21.4f, 8.4f)
                quadTo(21.3f, 7.6f, 21f, 6.9f)
                quadTo(20.8f, 6.2f, 20.4f, 5.6f)
                quadTo(20f, 5f, 19.4f, 4.5f)
                quadTo(18.9f, 3.9f, 18.2f, 3.6f)
                quadTo(17.4f, 3.2f, 16.7f, 3f)
                quadTo(16f, 2.8f, 15.3f, 2.8f)
                quadTo(14.6f, 2.8f, 14.1f, 2.9f)
                quadTo(13.6f, 3f, 12.9f, 3.3f)
                quadTo(12.2f, 3.6f, 12f, 3.6f)
                quadTo(11.7f, 3.7f, 10.7f, 3.3f)
                quadTo(9.7f, 3f, 8.7f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(11.75f, 18.79f)
                curveTo(11.75f, 18.79f, 4.19f, 14.34f, 4.19f, 9.05f)
                curveTo(4.19f, 6.78f, 5.95f, 4.93f, 8.22f, 4.93f)
                curveTo(9.73f, 4.93f, 10.99f, 5.77f, 11.75f, 7.03f)
                curveTo(12.51f, 5.77f, 13.77f, 4.93f, 15.28f, 4.93f)
                curveTo(17.55f, 4.93f, 19.31f, 6.78f, 19.31f, 9.05f)
                curveTo(19.31f, 14.34f, 11.75f, 18.79f, 11.75f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 18.79f)
                curveTo(11.75f, 18.79f, 4.19f, 14.34f, 4.19f, 9.05f)
                curveTo(4.19f, 6.78f, 5.95f, 4.93f, 8.22f, 4.93f)
                curveTo(9.73f, 4.93f, 10.99f, 5.77f, 11.75f, 7.03f)
                curveTo(12.51f, 5.77f, 13.77f, 4.93f, 15.28f, 4.93f)
                curveTo(17.55f, 4.93f, 19.31f, 6.78f, 19.31f, 9.05f)
                curveTo(19.31f, 14.34f, 11.75f, 18.79f, 11.75f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.42f, 6.59f)
                lineTo(7.94f, 6.6f)
                lineTo(7.57f, 6.68f)
                lineTo(7.22f, 6.81f)
                lineTo(6.87f, 7.01f)
                lineTo(6.57f, 7.27f)
                lineTo(6.31f, 7.57f)
                lineTo(5.96f, 8.27f)
                moveTo(5.9f, 9.76f)
                lineTo(5.91f, 9.76f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(20.99f, 0.58f)
                quadTo(21.36f, 2.06f, 22.84f, 2.43f)
                quadTo(21.36f, 2.8f, 20.99f, 4.28f)
                quadTo(20.62f, 2.8f, 19.14f, 2.43f)
                quadTo(20.62f, 2.06f, 20.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val BookmarkFilled: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:BookmarkFilled", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.2f, 2.8f)
                quadTo(7.9f, 2.8f, 7.4f, 3f)
                quadTo(6.9f, 3.1f, 6.4f, 3.5f)
                quadTo(5.8f, 3.8f, 5.5f, 4.4f)
                quadTo(5.1f, 4.9f, 4.9f, 5.5f)
                quadTo(4.7f, 6.1f, 4.7f, 12.8f)
                quadTo(4.7f, 19.6f, 4.8f, 20.1f)
                quadTo(5f, 20.6f, 5.2f, 20.9f)
                quadTo(5.4f, 21.2f, 5.7f, 21.4f)
                quadTo(6f, 21.6f, 6.3f, 21.6f)
                quadTo(6.6f, 21.7f, 7f, 21.7f)
                quadTo(7.3f, 21.7f, 7.6f, 21.6f)
                quadTo(7.9f, 21.4f, 9.8f, 20.3f)
                quadTo(11.6f, 19.2f, 12f, 19.1f)
                quadTo(12.4f, 19f, 12.7f, 19.1f)
                quadTo(13f, 19.2f, 15f, 20.4f)
                quadTo(17f, 21.6f, 17.5f, 21.7f)
                quadTo(17.9f, 21.7f, 18.4f, 21.6f)
                quadTo(18.9f, 21.4f, 19.2f, 21f)
                quadTo(19.6f, 20.6f, 19.8f, 20.1f)
                quadTo(19.9f, 19.6f, 19.9f, 13f)
                quadTo(19.9f, 6.5f, 19.8f, 6f)
                quadTo(19.8f, 5.5f, 19.6f, 5.1f)
                quadTo(19.4f, 4.6f, 19.1f, 4.2f)
                lineTo(18.5f, 3.6f)
                quadTo(18.2f, 3.3f, 17.7f, 3.1f)
                quadTo(17.3f, 2.9f, 16.9f, 2.9f)
                quadTo(16.6f, 2.8f, 12.2f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.7f, 2f)
                quadTo(7.4f, 2f, 6.8f, 2.2f)
                quadTo(6.3f, 2.3f, 5.8f, 2.7f)
                quadTo(5.3f, 3f, 4.9f, 3.6f)
                quadTo(4.5f, 4.1f, 4.4f, 4.7f)
                quadTo(4.2f, 5.3f, 4.2f, 12f)
                quadTo(4.1f, 18.8f, 4.3f, 19.3f)
                quadTo(4.4f, 19.8f, 4.6f, 20.1f)
                quadTo(4.9f, 20.4f, 5.2f, 20.6f)
                quadTo(5.4f, 20.8f, 5.8f, 20.8f)
                quadTo(6.1f, 20.9f, 6.4f, 20.9f)
                quadTo(6.7f, 20.9f, 7.1f, 20.8f)
                quadTo(7.4f, 20.6f, 9.2f, 19.5f)
                quadTo(11f, 18.4f, 11.4f, 18.3f)
                quadTo(11.8f, 18.2f, 12.2f, 18.3f)
                quadTo(12.5f, 18.4f, 14.5f, 19.6f)
                quadTo(16.5f, 20.8f, 16.9f, 20.9f)
                quadTo(17.4f, 20.9f, 17.8f, 20.8f)
                quadTo(18.3f, 20.6f, 18.7f, 20.2f)
                quadTo(19.1f, 19.8f, 19.2f, 19.3f)
                quadTo(19.4f, 18.8f, 19.4f, 12.2f)
                quadTo(19.4f, 5.7f, 19.3f, 5.2f)
                quadTo(19.2f, 4.7f, 19f, 4.3f)
                quadTo(18.8f, 3.8f, 18.5f, 3.4f)
                lineTo(17.9f, 2.8f)
                quadTo(17.6f, 2.5f, 17.2f, 2.3f)
                quadTo(16.7f, 2.1f, 16.4f, 2.1f)
                quadTo(16f, 2f, 11.7f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(7.97f, 4.09f)
                lineTo(15.53f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 5.77f)
                lineTo(17.21f, 18.79f)
                lineTo(11.75f, 15.43f)
                lineTo(6.29f, 18.79f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.97f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 4.09f)
                lineTo(15.53f, 4.09f)
                arcTo(1.68f, 1.68f, 0f, false, true, 17.21f, 5.77f)
                lineTo(17.21f, 18.79f)
                lineTo(11.75f, 15.43f)
                lineTo(6.29f, 18.79f)
                lineTo(6.29f, 5.77f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.97f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.08f, 5.73f)
                lineTo(8.4f, 5.73f)
                lineTo(8.22f, 5.76f)
                lineTo(7.96f, 5.91f)
                moveTo(7.94f, 7.41f)
                lineTo(7.95f, 7.41f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.99f, 0.58f)
                quadTo(21.36f, 2.06f, 22.84f, 2.43f)
                quadTo(21.36f, 2.8f, 20.99f, 4.28f)
                quadTo(20.62f, 2.8f, 19.14f, 2.43f)
                quadTo(20.62f, 2.06f, 20.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Play: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Play", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(8.9f, 4.1f)
                quadTo(8.4f, 4.1f, 7.8f, 4.3f)
                quadTo(7.2f, 4.5f, 6.8f, 4.7f)
                quadTo(6.4f, 5f, 6f, 5.4f)
                quadTo(5.7f, 5.8f, 5.5f, 6.4f)
                quadTo(5.2f, 7f, 5.2f, 7.4f)
                quadTo(5.1f, 7.8f, 5.1f, 12.6f)
                quadTo(5.1f, 17.3f, 5.3f, 18f)
                quadTo(5.5f, 18.6f, 5.7f, 19f)
                quadTo(5.9f, 19.4f, 6.2f, 19.6f)
                quadTo(6.4f, 19.9f, 7f, 20.3f)
                quadTo(7.7f, 20.7f, 8.4f, 20.8f)
                quadTo(9.1f, 20.9f, 9.5f, 20.8f)
                lineTo(10.3f, 20.6f)
                quadTo(10.7f, 20.4f, 14.8f, 17.9f)
                quadTo(19f, 15.4f, 19.3f, 15.1f)
                quadTo(19.6f, 14.8f, 19.8f, 14.4f)
                quadTo(20.1f, 14.1f, 20.2f, 13.7f)
                quadTo(20.3f, 13.3f, 20.4f, 12.8f)
                lineTo(20.4f, 11.9f)
                lineTo(20.2f, 11.1f)
                quadTo(20f, 10.7f, 19.8f, 10.4f)
                quadTo(19.6f, 10.1f, 19.2f, 9.7f)
                quadTo(18.8f, 9.4f, 14.7f, 6.9f)
                quadTo(10.6f, 4.4f, 10f, 4.2f)
                quadTo(9.4f, 4.1f, 8.9f, 4.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.4f, 3.3f)
                quadTo(7.8f, 3.3f, 7.2f, 3.5f)
                quadTo(6.6f, 3.7f, 6.2f, 3.9f)
                quadTo(5.8f, 4.2f, 5.5f, 4.6f)
                quadTo(5.1f, 5f, 4.9f, 5.6f)
                quadTo(4.7f, 6.2f, 4.6f, 6.6f)
                lineTo(4.6f, 11.8f)
                quadTo(4.6f, 16.5f, 4.7f, 17.2f)
                quadTo(4.9f, 17.8f, 5.1f, 18.2f)
                quadTo(5.3f, 18.6f, 5.6f, 18.8f)
                quadTo(5.9f, 19.1f, 6.5f, 19.5f)
                quadTo(7.1f, 19.9f, 7.8f, 20f)
                quadTo(8.6f, 20.1f, 9f, 20f)
                lineTo(9.8f, 19.8f)
                quadTo(10.2f, 19.6f, 14.3f, 17.1f)
                quadTo(18.4f, 14.6f, 18.7f, 14.3f)
                quadTo(19.1f, 14f, 19.3f, 13.6f)
                quadTo(19.5f, 13.3f, 19.6f, 12.9f)
                quadTo(19.8f, 12.5f, 19.8f, 12f)
                quadTo(19.9f, 11.5f, 19.8f, 11.1f)
                quadTo(19.8f, 10.7f, 19.6f, 10.3f)
                quadTo(19.5f, 9.9f, 19.2f, 9.6f)
                quadTo(19f, 9.3f, 18.7f, 8.9f)
                quadTo(18.3f, 8.6f, 14.2f, 6.1f)
                quadTo(10.1f, 3.6f, 9.5f, 3.4f)
                quadTo(8.9f, 3.3f, 8.4f, 3.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(6.71f, 7.06f)
                arcTo(1.68f, 1.68f, 0f, false, true, 9.26f, 5.62f)
                lineTo(16.91f, 10.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 16.91f, 13.09f)
                lineTo(9.26f, 17.68f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.71f, 16.24f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 7.06f)
                arcTo(1.68f, 1.68f, 0f, false, true, 9.26f, 5.62f)
                lineTo(16.91f, 10.21f)
                arcTo(1.68f, 1.68f, 0f, false, true, 16.91f, 13.09f)
                lineTo(9.26f, 17.68f)
                arcTo(1.68f, 1.68f, 0f, false, true, 6.71f, 16.24f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.62f, 7.16f)
                lineTo(8.5f, 7.16f)
                lineTo(8.42f, 7.21f)
                lineTo(8.36f, 7.42f)
                lineTo(8.35f, 9.8f)
                moveTo(8.35f, 11.31f)
                lineTo(8.36f, 11.31f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.99f, 4.14f)
                curveTo(12.39f, 3.63f, 11.29f, 2.95f, 11.29f, 2.1f)
                curveTo(11.29f, 0.91f, 12.65f, 0.74f, 12.99f, 1.67f)
                curveTo(13.33f, 0.74f, 14.69f, 0.91f, 14.69f, 2.1f)
                curveTo(14.69f, 2.95f, 13.59f, 3.63f, 12.99f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Pause: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Pause", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(9f, 3.6f)
                quadTo(7.8f, 3.6f, 7.3f, 3.7f)
                quadTo(6.8f, 3.8f, 6.3f, 4.2f)
                quadTo(5.8f, 4.5f, 5.4f, 4.9f)
                quadTo(5.1f, 5.4f, 4.9f, 5.9f)
                quadTo(4.7f, 6.4f, 4.7f, 12.2f)
                quadTo(4.7f, 18f, 4.8f, 18.4f)
                quadTo(4.8f, 18.8f, 5f, 19.2f)
                quadTo(5.2f, 19.7f, 5.4f, 20f)
                quadTo(5.7f, 20.3f, 6f, 20.5f)
                quadTo(6.3f, 20.8f, 7f, 21f)
                quadTo(7.7f, 21.3f, 8.9f, 21.3f)
                quadTo(10.2f, 21.2f, 10.5f, 21.1f)
                quadTo(10.8f, 21f, 11.3f, 20.7f)
                quadTo(11.8f, 20.4f, 12f, 20.4f)
                quadTo(12.2f, 20.3f, 12.5f, 20.4f)
                quadTo(12.8f, 20.4f, 13.3f, 20.7f)
                lineTo(14.3f, 21.2f)
                quadTo(14.8f, 21.3f, 15.9f, 21.3f)
                quadTo(17f, 21.3f, 17.6f, 21.1f)
                lineTo(18.6f, 20.6f)
                quadTo(18.9f, 20.4f, 19.1f, 20.1f)
                quadTo(19.4f, 19.8f, 19.5f, 19.4f)
                quadTo(19.7f, 19f, 19.8f, 18.6f)
                quadTo(19.9f, 18.2f, 19.9f, 12.6f)
                quadTo(19.9f, 6.9f, 19.8f, 6.5f)
                quadTo(19.8f, 6.1f, 19.6f, 5.7f)
                quadTo(19.4f, 5.3f, 19f, 4.7f)
                quadTo(18.5f, 4.2f, 18.1f, 4f)
                quadTo(17.8f, 3.8f, 17.4f, 3.7f)
                quadTo(17f, 3.6f, 15.8f, 3.6f)
                quadTo(14.6f, 3.7f, 14.2f, 3.8f)
                quadTo(13.8f, 3.9f, 13.3f, 4.2f)
                quadTo(12.9f, 4.5f, 12.6f, 4.5f)
                quadTo(12.3f, 4.6f, 12f, 4.5f)
                quadTo(11.8f, 4.5f, 11.4f, 4.2f)
                lineTo(10.6f, 3.8f)
                quadTo(10.2f, 3.7f, 9f, 3.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.4f, 2.8f)
                quadTo(7.3f, 2.8f, 6.8f, 2.9f)
                quadTo(6.2f, 3f, 5.7f, 3.4f)
                quadTo(5.2f, 3.7f, 4.9f, 4.1f)
                quadTo(4.6f, 4.6f, 4.4f, 5.1f)
                quadTo(4.2f, 5.6f, 4.2f, 11.4f)
                quadTo(4.1f, 17.2f, 4.2f, 17.6f)
                lineTo(4.4f, 18.4f)
                quadTo(4.6f, 18.9f, 4.9f, 19.2f)
                quadTo(5.1f, 19.5f, 5.4f, 19.7f)
                quadTo(5.7f, 20f, 6.4f, 20.2f)
                quadTo(7.1f, 20.5f, 8.4f, 20.5f)
                quadTo(9.6f, 20.4f, 9.9f, 20.3f)
                quadTo(10.2f, 20.2f, 10.7f, 19.9f)
                quadTo(11.2f, 19.6f, 11.4f, 19.6f)
                quadTo(11.7f, 19.5f, 12f, 19.6f)
                quadTo(12.2f, 19.6f, 12.8f, 19.9f)
                quadTo(13.3f, 20.2f, 13.8f, 20.4f)
                quadTo(14.2f, 20.5f, 15.3f, 20.5f)
                quadTo(16.4f, 20.5f, 17f, 20.3f)
                quadTo(17.7f, 20f, 18f, 19.8f)
                quadTo(18.3f, 19.6f, 18.6f, 19.3f)
                quadTo(18.8f, 19f, 19f, 18.6f)
                quadTo(19.2f, 18.2f, 19.3f, 17.8f)
                lineTo(19.3f, 11.8f)
                quadTo(19.4f, 6.1f, 19.3f, 5.7f)
                lineTo(19.1f, 4.9f)
                quadTo(18.9f, 4.5f, 18.4f, 3.9f)
                quadTo(17.9f, 3.4f, 17.6f, 3.2f)
                quadTo(17.2f, 3f, 16.9f, 2.9f)
                quadTo(16.5f, 2.8f, 15.2f, 2.8f)
                quadTo(14f, 2.9f, 13.6f, 3f)
                quadTo(13.2f, 3.1f, 12.8f, 3.4f)
                quadTo(12.3f, 3.7f, 12f, 3.7f)
                quadTo(11.8f, 3.8f, 11.5f, 3.7f)
                quadTo(11.2f, 3.7f, 10.8f, 3.4f)
                lineTo(10f, 3f)
                quadTo(9.6f, 2.9f, 8.4f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(7.55f, 4.93f)
                lineTo(8.81f, 4.93f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 6.19f)
                lineTo(10.07f, 17.11f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 18.37f)
                lineTo(7.55f, 18.37f)
                arcTo(1.26f, 1.26f, 0f, false, true, 6.29f, 17.11f)
                lineTo(6.29f, 6.19f)
                arcTo(1.26f, 1.26f, 0f, false, true, 7.55f, 4.93f)
                moveTo(14.69f, 4.93f)
                lineTo(15.95f, 4.93f)
                arcTo(1.26f, 1.26f, 0f, false, true, 17.21f, 6.19f)
                lineTo(17.21f, 17.11f)
                arcTo(1.26f, 1.26f, 0f, false, true, 15.95f, 18.37f)
                lineTo(14.69f, 18.37f)
                arcTo(1.26f, 1.26f, 0f, false, true, 13.43f, 17.11f)
                lineTo(13.43f, 6.19f)
                arcTo(1.26f, 1.26f, 0f, false, true, 14.69f, 4.93f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.55f, 4.93f)
                lineTo(8.81f, 4.93f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 6.19f)
                lineTo(10.07f, 17.11f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 18.37f)
                lineTo(7.55f, 18.37f)
                arcTo(1.26f, 1.26f, 0f, false, true, 6.29f, 17.11f)
                lineTo(6.29f, 6.19f)
                arcTo(1.26f, 1.26f, 0f, false, true, 7.55f, 4.93f)
                moveTo(14.69f, 4.93f)
                lineTo(15.95f, 4.93f)
                arcTo(1.26f, 1.26f, 0f, false, true, 17.21f, 6.19f)
                lineTo(17.21f, 17.11f)
                arcTo(1.26f, 1.26f, 0f, false, true, 15.95f, 18.37f)
                lineTo(14.69f, 18.37f)
                arcTo(1.26f, 1.26f, 0f, false, true, 13.43f, 17.11f)
                lineTo(13.43f, 6.19f)
                arcTo(1.26f, 1.26f, 0f, false, true, 14.69f, 4.93f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.09f, 6.6f)
                lineTo(7.94f, 6.94f)
                lineTo(7.93f, 7.63f)
                moveTo(7.93f, 9.14f)
                lineTo(7.94f, 9.14f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(20.35f, 0.58f)
                quadTo(20.72f, 2.06f, 22.2f, 2.43f)
                quadTo(20.72f, 2.8f, 20.35f, 4.28f)
                quadTo(19.98f, 2.8f, 18.5f, 2.43f)
                quadTo(19.98f, 2.06f, 20.35f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val SkipForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:SkipForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(5.45f, 8.06f)
                arcTo(1.47f, 1.47f, 0f, false, true, 7.73f, 6.83f)
                lineTo(13.22f, 10.42f)
                arcTo(1.47f, 1.47f, 0f, false, true, 13.22f, 12.88f)
                lineTo(7.73f, 16.47f)
                arcTo(1.47f, 1.47f, 0f, false, true, 5.45f, 15.24f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(18.6f, 3.7f)
                quadTo(18.1f, 3.7f, 17.6f, 3.9f)
                quadTo(17f, 4.1f, 16.6f, 4.4f)
                quadTo(16.2f, 4.8f, 16f, 5.3f)
                quadTo(15.7f, 5.8f, 15.6f, 6.8f)
                quadTo(15.5f, 7.8f, 15.3f, 8.1f)
                quadTo(15.1f, 8.4f, 14.8f, 8.5f)
                quadTo(14.6f, 8.6f, 14.3f, 8.7f)
                quadTo(14.1f, 8.7f, 13.8f, 8.6f)
                quadTo(13.6f, 8.5f, 11.4f, 7.1f)
                quadTo(9.3f, 5.7f, 8.8f, 5.5f)
                quadTo(8.3f, 5.3f, 7.9f, 5.3f)
                quadTo(7.4f, 5.2f, 6.9f, 5.3f)
                quadTo(6.4f, 5.4f, 6f, 5.6f)
                quadTo(5.6f, 5.8f, 5.2f, 6.1f)
                quadTo(4.8f, 6.4f, 4.5f, 7f)
                quadTo(4.1f, 7.5f, 4f, 8.1f)
                quadTo(3.9f, 8.6f, 3.9f, 12.4f)
                quadTo(3.9f, 16.2f, 4f, 16.8f)
                quadTo(4.1f, 17.4f, 4.3f, 17.8f)
                quadTo(4.5f, 18.1f, 4.8f, 18.4f)
                quadTo(5f, 18.7f, 5.4f, 19f)
                quadTo(5.8f, 19.3f, 6.2f, 19.4f)
                quadTo(6.6f, 19.6f, 7.1f, 19.6f)
                quadTo(7.5f, 19.7f, 7.9f, 19.6f)
                quadTo(8.3f, 19.6f, 8.8f, 19.4f)
                quadTo(9.2f, 19.2f, 11.4f, 17.8f)
                quadTo(13.5f, 16.4f, 14f, 16.3f)
                quadTo(14.4f, 16.2f, 14.7f, 16.4f)
                quadTo(15f, 16.5f, 15.2f, 16.7f)
                quadTo(15.5f, 17f, 15.5f, 17.2f)
                quadTo(15.6f, 17.4f, 15.6f, 18f)
                quadTo(15.7f, 18.6f, 15.7f, 19f)
                quadTo(15.8f, 19.4f, 16.1f, 19.8f)
                quadTo(16.3f, 20.2f, 16.6f, 20.5f)
                quadTo(17f, 20.8f, 17.5f, 21f)
                quadTo(17.9f, 21.2f, 18.5f, 21.2f)
                quadTo(19f, 21.2f, 19.6f, 21.1f)
                quadTo(20.1f, 20.9f, 20.4f, 20.6f)
                quadTo(20.8f, 20.3f, 21.1f, 19.8f)
                quadTo(21.4f, 19.4f, 21.4f, 18.9f)
                quadTo(21.5f, 18.5f, 21.5f, 12.3f)
                quadTo(21.5f, 6.1f, 21.3f, 5.6f)
                quadTo(21.1f, 5f, 20.7f, 4.6f)
                quadTo(20.3f, 4.2f, 19.7f, 3.9f)
                quadTo(19.2f, 3.7f, 18.6f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.1f, 2.9f)
                quadTo(17.5f, 2.9f, 17f, 3.1f)
                quadTo(16.5f, 3.3f, 16.1f, 3.6f)
                quadTo(15.7f, 4f, 15.4f, 4.5f)
                quadTo(15.2f, 5f, 15.1f, 6f)
                quadTo(15f, 7f, 14.8f, 7.3f)
                quadTo(14.6f, 7.6f, 14.3f, 7.7f)
                quadTo(14f, 7.8f, 13.8f, 7.9f)
                quadTo(13.5f, 7.9f, 13.3f, 7.8f)
                quadTo(13f, 7.7f, 10.9f, 6.3f)
                quadTo(8.7f, 4.9f, 8.2f, 4.7f)
                quadTo(7.8f, 4.5f, 7.3f, 4.5f)
                quadTo(6.9f, 4.4f, 6.4f, 4.5f)
                quadTo(5.8f, 4.6f, 5.4f, 4.8f)
                quadTo(5f, 5f, 4.7f, 5.3f)
                quadTo(4.3f, 5.6f, 3.9f, 6.2f)
                quadTo(3.6f, 6.7f, 3.4f, 7.3f)
                quadTo(3.3f, 7.8f, 3.3f, 11.6f)
                quadTo(3.3f, 15.4f, 3.4f, 16f)
                quadTo(3.6f, 16.6f, 3.8f, 17f)
                quadTo(3.9f, 17.3f, 4.2f, 17.6f)
                quadTo(4.5f, 17.9f, 4.9f, 18.2f)
                quadTo(5.3f, 18.5f, 5.7f, 18.6f)
                quadTo(6.1f, 18.8f, 6.5f, 18.8f)
                quadTo(7f, 18.9f, 7.4f, 18.8f)
                quadTo(7.8f, 18.8f, 8.2f, 18.6f)
                quadTo(8.7f, 18.4f, 10.8f, 17f)
                quadTo(13f, 15.6f, 13.4f, 15.5f)
                quadTo(13.8f, 15.4f, 14.2f, 15.6f)
                quadTo(14.5f, 15.7f, 14.7f, 15.9f)
                quadTo(14.9f, 16.2f, 15f, 16.4f)
                quadTo(15.1f, 16.6f, 15.1f, 17.2f)
                quadTo(15.1f, 17.8f, 15.2f, 18.2f)
                quadTo(15.3f, 18.6f, 15.5f, 19f)
                quadTo(15.7f, 19.4f, 16.1f, 19.7f)
                quadTo(16.4f, 20f, 16.9f, 20.2f)
                quadTo(17.4f, 20.4f, 17.9f, 20.4f)
                quadTo(18.5f, 20.4f, 19f, 20.3f)
                quadTo(19.5f, 20.1f, 19.9f, 19.8f)
                quadTo(20.2f, 19.5f, 20.5f, 19f)
                quadTo(20.8f, 18.6f, 20.9f, 18.1f)
                quadTo(21f, 17.7f, 21f, 11.5f)
                quadTo(21f, 5.3f, 20.8f, 4.8f)
                quadTo(20.6f, 4.2f, 20.2f, 3.8f)
                quadTo(19.7f, 3.4f, 19.2f, 3.1f)
                quadTo(18.6f, 2.9f, 18.1f, 2.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.05f, 5.77f)
                lineTo(18.05f, 17.53f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.05f, 5.77f)
                lineTo(18.05f, 17.53f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 8.06f)
                arcTo(1.47f, 1.47f, 0f, false, true, 7.73f, 6.83f)
                lineTo(13.22f, 10.42f)
                arcTo(1.47f, 1.47f, 0f, false, true, 13.22f, 12.88f)
                lineTo(7.73f, 16.47f)
                arcTo(1.47f, 1.47f, 0f, false, true, 5.45f, 15.24f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.49f, 8.64f)
                lineTo(7.38f, 8.59f)
                lineTo(7.22f, 8.58f)
                lineTo(7.11f, 8.72f)
                lineTo(7.09f, 10.09f)
                moveTo(7.09f, 11.6f)
                lineTo(7.1f, 11.6f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 4.14f)
                curveTo(11.43f, 3.63f, 10.33f, 2.95f, 10.33f, 2.1f)
                curveTo(10.33f, 0.91f, 11.69f, 0.74f, 12.03f, 1.67f)
                curveTo(12.37f, 0.74f, 13.73f, 0.91f, 13.73f, 2.1f)
                curveTo(13.73f, 2.95f, 12.63f, 3.63f, 12.03f, 4.14f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val SkipBack: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:SkipBack", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(18.05f, 8.06f)
                arcTo(1.47f, 1.47f, 0f, false, false, 15.77f, 6.83f)
                lineTo(10.28f, 10.42f)
                arcTo(1.47f, 1.47f, 0f, false, false, 10.28f, 12.88f)
                lineTo(15.77f, 16.47f)
                arcTo(1.47f, 1.47f, 0f, false, false, 18.05f, 15.24f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(5.8f, 3.7f)
                quadTo(5.4f, 3.7f, 5f, 3.8f)
                quadTo(4.6f, 4f, 4.2f, 4.3f)
                quadTo(3.8f, 4.6f, 3.6f, 5f)
                quadTo(3.3f, 5.4f, 3.2f, 5.9f)
                quadTo(3.1f, 6.3f, 3.1f, 12.4f)
                quadTo(3.1f, 18.6f, 3.2f, 19f)
                quadTo(3.3f, 19.4f, 3.5f, 19.9f)
                quadTo(3.8f, 20.3f, 4.2f, 20.6f)
                quadTo(4.7f, 21f, 5.1f, 21.1f)
                quadTo(5.6f, 21.2f, 6.1f, 21.2f)
                quadTo(6.6f, 21.2f, 7.1f, 21f)
                quadTo(7.6f, 20.8f, 8f, 20.5f)
                quadTo(8.3f, 20.2f, 8.5f, 19.8f)
                quadTo(8.8f, 19.4f, 8.8f, 19f)
                quadTo(8.9f, 18.7f, 8.9f, 18.1f)
                quadTo(9f, 17.4f, 9.1f, 17.2f)
                quadTo(9.2f, 17f, 9.4f, 16.7f)
                quadTo(9.6f, 16.5f, 9.9f, 16.4f)
                quadTo(10.2f, 16.2f, 10.6f, 16.3f)
                quadTo(11f, 16.4f, 13.2f, 17.8f)
                quadTo(15.4f, 19.2f, 15.8f, 19.4f)
                quadTo(16.3f, 19.6f, 16.7f, 19.6f)
                quadTo(17.1f, 19.7f, 17.6f, 19.6f)
                quadTo(18.1f, 19.5f, 18.5f, 19.4f)
                quadTo(18.9f, 19.2f, 19.3f, 18.9f)
                quadTo(19.7f, 18.6f, 20.1f, 18f)
                quadTo(20.5f, 17.4f, 20.6f, 16.8f)
                quadTo(20.7f, 16.2f, 20.7f, 12.4f)
                quadTo(20.7f, 8.6f, 20.6f, 8.1f)
                quadTo(20.5f, 7.5f, 20.1f, 6.9f)
                quadTo(19.7f, 6.3f, 19.4f, 6f)
                lineTo(18.6f, 5.6f)
                quadTo(18.2f, 5.4f, 17.8f, 5.3f)
                quadTo(17.4f, 5.2f, 16.8f, 5.3f)
                quadTo(16.3f, 5.3f, 15.8f, 5.5f)
                quadTo(15.4f, 5.7f, 13.2f, 7.1f)
                quadTo(11f, 8.5f, 10.6f, 8.6f)
                quadTo(10.2f, 8.6f, 9.8f, 8.5f)
                quadTo(9.5f, 8.4f, 9.3f, 8.1f)
                quadTo(9.1f, 7.8f, 9f, 7.6f)
                quadTo(9f, 7.4f, 8.9f, 6.6f)
                quadTo(8.8f, 5.8f, 8.7f, 5.4f)
                quadTo(8.6f, 5.1f, 8.4f, 4.8f)
                lineTo(7.9f, 4.3f)
                quadTo(7.6f, 4.1f, 7.2f, 3.9f)
                quadTo(6.9f, 3.8f, 6.5f, 3.7f)
                quadTo(6.2f, 3.6f, 5.8f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.2f, 2.9f)
                quadTo(4.9f, 2.9f, 4.4f, 3f)
                quadTo(4f, 3.2f, 3.6f, 3.5f)
                quadTo(3.3f, 3.8f, 3f, 4.2f)
                quadTo(2.7f, 4.6f, 2.6f, 5.1f)
                quadTo(2.5f, 5.5f, 2.5f, 11.6f)
                quadTo(2.5f, 17.8f, 2.6f, 18.2f)
                quadTo(2.7f, 18.6f, 3f, 19.1f)
                quadTo(3.3f, 19.5f, 3.7f, 19.8f)
                quadTo(4.1f, 20.2f, 4.6f, 20.3f)
                quadTo(5f, 20.4f, 5.5f, 20.4f)
                quadTo(6f, 20.4f, 6.5f, 20.2f)
                quadTo(7f, 20f, 7.4f, 19.7f)
                quadTo(7.8f, 19.4f, 8f, 19f)
                quadTo(8.2f, 18.6f, 8.3f, 18.2f)
                quadTo(8.4f, 17.9f, 8.4f, 17.3f)
                quadTo(8.4f, 16.6f, 8.5f, 16.4f)
                quadTo(8.6f, 16.2f, 8.8f, 15.9f)
                quadTo(9f, 15.7f, 9.4f, 15.6f)
                quadTo(9.7f, 15.4f, 10.1f, 15.5f)
                quadTo(10.5f, 15.6f, 12.7f, 17f)
                quadTo(14.8f, 18.4f, 15.3f, 18.6f)
                quadTo(15.8f, 18.8f, 16.2f, 18.8f)
                quadTo(16.6f, 18.9f, 17f, 18.8f)
                quadTo(17.5f, 18.7f, 17.9f, 18.6f)
                quadTo(18.3f, 18.4f, 18.7f, 18.1f)
                quadTo(19.1f, 17.8f, 19.5f, 17.2f)
                quadTo(19.9f, 16.6f, 20.1f, 16f)
                quadTo(20.2f, 15.4f, 20.2f, 11.6f)
                quadTo(20.2f, 7.8f, 20.1f, 7.3f)
                quadTo(19.9f, 6.7f, 19.5f, 6.1f)
                quadTo(19.2f, 5.5f, 18.8f, 5.2f)
                quadTo(18.5f, 5f, 18f, 4.8f)
                quadTo(17.6f, 4.6f, 17.2f, 4.5f)
                quadTo(16.8f, 4.4f, 16.3f, 4.5f)
                quadTo(15.8f, 4.5f, 15.3f, 4.7f)
                quadTo(14.8f, 4.9f, 12.6f, 6.3f)
                quadTo(10.5f, 7.7f, 10f, 7.8f)
                quadTo(9.6f, 7.8f, 9.3f, 7.7f)
                quadTo(9f, 7.6f, 8.8f, 7.3f)
                quadTo(8.6f, 7f, 8.5f, 6.8f)
                quadTo(8.4f, 6.6f, 8.3f, 5.8f)
                quadTo(8.3f, 5f, 8.2f, 4.6f)
                lineTo(7.8f, 4f)
                lineTo(7.3f, 3.5f)
                lineTo(6.7f, 3.1f)
                quadTo(6.3f, 3f, 6f, 2.9f)
                quadTo(5.6f, 2.8f, 5.2f, 2.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 5.77f)
                lineTo(5.45f, 17.53f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 5.77f)
                lineTo(5.45f, 17.53f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(18.05f, 8.06f)
                arcTo(1.47f, 1.47f, 0f, false, false, 15.77f, 6.83f)
                lineTo(10.28f, 10.42f)
                arcTo(1.47f, 1.47f, 0f, false, false, 10.28f, 12.88f)
                lineTo(15.77f, 16.47f)
                arcTo(1.47f, 1.47f, 0f, false, false, 18.05f, 15.24f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(13.79f, 10.09f)
                lineTo(12.05f, 11.23f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Volume2: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Volume2", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(9.94f, 6.59f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 7.22f)
                lineTo(11.33f, 16.08f)
                arcTo(0.84f, 0.84f, 0f, false, true, 9.94f, 16.71f)
                lineTo(7.55f, 14.59f)
                lineTo(5.45f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 13.33f)
                lineTo(4.19f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 8.71f)
                lineTo(7.55f, 8.71f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(11.4f, 5.1f)
                quadTo(11f, 5f, 10.6f, 5.1f)
                quadTo(10.2f, 5.1f, 9.9f, 5.3f)
                quadTo(9.5f, 5.4f, 8.4f, 6.3f)
                quadTo(7.3f, 7.2f, 6.2f, 7.4f)
                quadTo(5f, 7.5f, 4.6f, 7.7f)
                quadTo(4.2f, 7.9f, 3.9f, 8.1f)
                quadTo(3.6f, 8.4f, 3.3f, 8.8f)
                quadTo(3f, 9.2f, 2.8f, 9.7f)
                quadTo(2.6f, 10.2f, 2.6f, 12.2f)
                lineTo(2.6f, 14.6f)
                quadTo(2.7f, 15f, 2.9f, 15.4f)
                quadTo(3f, 15.8f, 3.3f, 16.1f)
                quadTo(3.5f, 16.5f, 3.8f, 16.7f)
                quadTo(4.2f, 17f, 4.7f, 17.2f)
                quadTo(5.2f, 17.4f, 6.2f, 17.5f)
                quadTo(7.3f, 17.7f, 8.4f, 18.5f)
                quadTo(9.5f, 19.4f, 9.9f, 19.6f)
                quadTo(10.2f, 19.7f, 10.7f, 19.8f)
                quadTo(11.1f, 19.9f, 11.5f, 19.8f)
                quadTo(11.8f, 19.8f, 12.2f, 19.6f)
                quadTo(12.6f, 19.4f, 13.4f, 18.7f)
                quadTo(14.2f, 18f, 15.1f, 17.9f)
                quadTo(16.1f, 17.8f, 16.4f, 17.7f)
                lineTo(17f, 17.3f)
                quadTo(17.3f, 17.1f, 17.6f, 16.6f)
                quadTo(18f, 16.1f, 18.3f, 15.5f)
                quadTo(18.6f, 15f, 18.8f, 14.3f)
                quadTo(18.9f, 13.6f, 19f, 13f)
                lineTo(19f, 11.8f)
                quadTo(18.9f, 11.1f, 18.7f, 10.4f)
                quadTo(18.5f, 9.7f, 18.2f, 9.1f)
                quadTo(17.9f, 8.6f, 17.5f, 8.1f)
                quadTo(17.2f, 7.7f, 16.6f, 7.4f)
                quadTo(16f, 7.1f, 15.1f, 7f)
                quadTo(14.2f, 6.9f, 13.4f, 6.2f)
                quadTo(12.6f, 5.5f, 12.2f, 5.3f)
                quadTo(11.8f, 5.1f, 11.4f, 5.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.9f, 4.3f)
                quadTo(10.5f, 4.2f, 10.1f, 4.3f)
                quadTo(9.7f, 4.3f, 9.3f, 4.5f)
                quadTo(9f, 4.6f, 7.9f, 5.5f)
                quadTo(6.7f, 6.4f, 5.6f, 6.6f)
                quadTo(4.5f, 6.7f, 4.1f, 6.9f)
                lineTo(3.3f, 7.3f)
                quadTo(3f, 7.6f, 2.7f, 8f)
                quadTo(2.4f, 8.4f, 2.3f, 8.9f)
                quadTo(2.1f, 9.4f, 2.1f, 11.4f)
                quadTo(2f, 13.4f, 2.1f, 13.8f)
                quadTo(2.1f, 14.2f, 2.3f, 14.6f)
                quadTo(2.5f, 15f, 2.7f, 15.3f)
                quadTo(3f, 15.7f, 3.3f, 15.9f)
                quadTo(3.6f, 16.2f, 4.1f, 16.4f)
                quadTo(4.6f, 16.6f, 5.7f, 16.7f)
                quadTo(6.7f, 16.9f, 7.8f, 17.7f)
                quadTo(9f, 18.6f, 9.3f, 18.8f)
                lineTo(10.1f, 19f)
                quadTo(10.6f, 19.1f, 10.9f, 19f)
                quadTo(11.3f, 19f, 11.7f, 18.8f)
                quadTo(12.1f, 18.6f, 12.8f, 17.9f)
                quadTo(13.6f, 17.2f, 14.6f, 17.1f)
                quadTo(15.5f, 17f, 15.8f, 16.9f)
                quadTo(16.2f, 16.7f, 16.4f, 16.5f)
                quadTo(16.7f, 16.3f, 17.1f, 15.8f)
                quadTo(17.5f, 15.3f, 17.8f, 14.7f)
                quadTo(18f, 14.2f, 18.2f, 13.5f)
                quadTo(18.4f, 12.8f, 18.4f, 12.2f)
                quadTo(18.5f, 11.6f, 18.4f, 11f)
                quadTo(18.4f, 10.3f, 18.1f, 9.6f)
                quadTo(17.9f, 8.9f, 17.6f, 8.3f)
                lineTo(17f, 7.3f)
                quadTo(16.6f, 6.9f, 16f, 6.6f)
                quadTo(15.4f, 6.3f, 14.5f, 6.2f)
                quadTo(13.6f, 6.1f, 12.8f, 5.4f)
                quadTo(12.1f, 4.7f, 11.7f, 4.5f)
                quadTo(11.3f, 4.3f, 10.9f, 4.3f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.68f, 9.12f)
                arcTo(4.2f, 4.2f, 0f, false, true, 14.68f, 14.18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.68f, 9.12f)
                arcTo(4.2f, 4.2f, 0f, false, true, 14.68f, 14.18f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.94f, 6.59f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 7.22f)
                lineTo(11.33f, 16.08f)
                arcTo(0.84f, 0.84f, 0f, false, true, 9.94f, 16.71f)
                lineTo(7.55f, 14.59f)
                lineTo(5.45f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 13.33f)
                lineTo(4.19f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 8.71f)
                lineTo(7.55f, 8.71f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.44f, 9.22f)
                lineTo(8.62f, 9.94f)
                lineTo(8.03f, 10.27f)
                moveTo(6.53f, 10.35f)
                lineTo(6.54f, 10.35f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.99f, 0.58f)
                quadTo(13.36f, 2.06f, 14.84f, 2.43f)
                quadTo(13.36f, 2.8f, 12.99f, 4.28f)
                quadTo(12.62f, 2.8f, 11.14f, 2.43f)
                quadTo(12.62f, 2.06f, 12.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val VolumeX: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:VolumeX", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(11.6f, 5.2f)
                quadTo(11f, 5f, 10.6f, 5.1f)
                quadTo(10.2f, 5.1f, 9.9f, 5.3f)
                quadTo(9.5f, 5.5f, 8.4f, 6.4f)
                quadTo(7.3f, 7.2f, 6.4f, 7.3f)
                quadTo(5.5f, 7.4f, 5.1f, 7.5f)
                quadTo(4.6f, 7.6f, 4.2f, 7.9f)
                quadTo(3.8f, 8.1f, 3.5f, 8.5f)
                quadTo(3.2f, 8.8f, 3f, 9.2f)
                quadTo(2.8f, 9.5f, 2.7f, 10f)
                quadTo(2.6f, 10.4f, 2.6f, 12.3f)
                quadTo(2.6f, 14.2f, 2.7f, 14.8f)
                quadTo(2.9f, 15.4f, 3.2f, 15.9f)
                quadTo(3.5f, 16.5f, 3.9f, 16.7f)
                quadTo(4.2f, 17f, 4.6f, 17.2f)
                quadTo(5f, 17.4f, 6.2f, 17.5f)
                quadTo(7.4f, 17.7f, 8.4f, 18.6f)
                quadTo(9.5f, 19.4f, 9.8f, 19.6f)
                lineTo(10.6f, 19.8f)
                quadTo(11f, 19.9f, 11.3f, 19.8f)
                quadTo(11.7f, 19.8f, 12f, 19.7f)
                quadTo(12.3f, 19.6f, 12.9f, 19.1f)
                quadTo(13.5f, 18.7f, 13.8f, 18.6f)
                quadTo(14f, 18.5f, 14.8f, 18.4f)
                quadTo(15.6f, 18.4f, 16.5f, 18.2f)
                quadTo(17.4f, 17.9f, 18.2f, 18.2f)
                quadTo(19f, 18.4f, 19.6f, 18.4f)
                quadTo(20.2f, 18.4f, 20.7f, 18.3f)
                quadTo(21.2f, 18.1f, 21.7f, 17.8f)
                quadTo(22.2f, 17.5f, 22.5f, 17f)
                quadTo(22.9f, 16.6f, 23f, 16.3f)
                quadTo(23.1f, 16.1f, 23.1f, 15.9f)
                lineTo(23.1f, 14.6f)
                quadTo(23.1f, 13.5f, 23f, 13f)
                quadTo(22.8f, 12.5f, 23f, 12f)
                quadTo(23.1f, 11.4f, 23.1f, 10.2f)
                quadTo(23.1f, 8.9f, 23f, 8.6f)
                quadTo(22.8f, 8.2f, 22.6f, 7.9f)
                quadTo(22.3f, 7.6f, 21.8f, 7.2f)
                quadTo(21.4f, 6.9f, 20.8f, 6.7f)
                quadTo(20.2f, 6.5f, 19.6f, 6.5f)
                quadTo(19f, 6.5f, 18.2f, 6.7f)
                quadTo(17.4f, 7f, 16.5f, 6.7f)
                quadTo(15.6f, 6.5f, 14.8f, 6.5f)
                quadTo(14f, 6.4f, 13.8f, 6.3f)
                quadTo(13.5f, 6.2f, 12.9f, 5.8f)
                quadTo(12.2f, 5.3f, 11.6f, 5.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11f, 4.4f)
                quadTo(10.4f, 4.2f, 10f, 4.3f)
                quadTo(9.7f, 4.3f, 9.3f, 4.5f)
                quadTo(9f, 4.7f, 7.8f, 5.6f)
                quadTo(6.7f, 6.4f, 5.8f, 6.5f)
                quadTo(5f, 6.6f, 4.5f, 6.7f)
                quadTo(4.1f, 6.8f, 3.7f, 7.1f)
                quadTo(3.3f, 7.3f, 3f, 7.7f)
                quadTo(2.6f, 8f, 2.5f, 8.4f)
                quadTo(2.3f, 8.7f, 2.2f, 9.2f)
                quadTo(2.1f, 9.6f, 2.1f, 11.5f)
                quadTo(2f, 13.4f, 2.2f, 14f)
                quadTo(2.3f, 14.6f, 2.6f, 15.1f)
                quadTo(3f, 15.7f, 3.3f, 15.9f)
                quadTo(3.7f, 16.2f, 4f, 16.4f)
                quadTo(4.4f, 16.6f, 5.6f, 16.7f)
                quadTo(6.8f, 16.9f, 7.9f, 17.8f)
                quadTo(9f, 18.6f, 9.3f, 18.8f)
                quadTo(9.6f, 18.9f, 10f, 19f)
                quadTo(10.4f, 19.1f, 10.8f, 19f)
                quadTo(11.1f, 19f, 11.4f, 18.9f)
                quadTo(11.8f, 18.8f, 12.4f, 18.3f)
                quadTo(13f, 17.9f, 13.2f, 17.8f)
                quadTo(13.4f, 17.7f, 14.2f, 17.6f)
                quadTo(15f, 17.6f, 15.9f, 17.4f)
                quadTo(16.8f, 17.1f, 17.6f, 17.4f)
                quadTo(18.5f, 17.6f, 19f, 17.6f)
                quadTo(19.6f, 17.6f, 20.1f, 17.5f)
                quadTo(20.6f, 17.3f, 21.1f, 17f)
                quadTo(21.6f, 16.7f, 22f, 16.2f)
                quadTo(22.3f, 15.8f, 22.4f, 15.5f)
                quadTo(22.6f, 15.3f, 22.6f, 15.1f)
                lineTo(22.6f, 13.8f)
                quadTo(22.6f, 12.7f, 22.4f, 12.2f)
                quadTo(22.3f, 11.7f, 22.4f, 11.2f)
                quadTo(22.6f, 10.6f, 22.6f, 9.4f)
                quadTo(22.6f, 8.1f, 22.4f, 7.8f)
                quadTo(22.3f, 7.4f, 22f, 7.1f)
                quadTo(21.8f, 6.8f, 21.3f, 6.4f)
                quadTo(20.8f, 6.1f, 20.2f, 5.9f)
                quadTo(19.6f, 5.7f, 19f, 5.7f)
                quadTo(18.4f, 5.7f, 17.6f, 5.9f)
                quadTo(16.8f, 6.2f, 15.9f, 5.9f)
                quadTo(15f, 5.7f, 14.2f, 5.7f)
                quadTo(13.4f, 5.6f, 13.2f, 5.5f)
                quadTo(13f, 5.4f, 12.3f, 5f)
                quadTo(11.7f, 4.5f, 11f, 4.4f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(9.94f, 6.59f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 7.22f)
                lineTo(11.33f, 16.08f)
                arcTo(0.84f, 0.84f, 0f, false, true, 9.94f, 16.71f)
                lineTo(7.55f, 14.59f)
                lineTo(5.45f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 13.33f)
                lineTo(4.19f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 8.71f)
                lineTo(7.55f, 8.71f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.94f, 6.59f)
                arcTo(0.84f, 0.84f, 0f, false, true, 11.33f, 7.22f)
                lineTo(11.33f, 16.08f)
                arcTo(0.84f, 0.84f, 0f, false, true, 9.94f, 16.71f)
                lineTo(7.55f, 14.59f)
                lineTo(5.45f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 13.33f)
                lineTo(4.19f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 8.71f)
                lineTo(7.55f, 8.71f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.44f, 9.22f)
                lineTo(8.62f, 9.94f)
                lineTo(8.03f, 10.27f)
                moveTo(6.53f, 10.35f)
                lineTo(6.54f, 10.35f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFFFFFF)),
                strokeLineWidth = 4.6f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.48f, 9.34f)
                lineTo(19.1f, 13.96f)
                moveTo(19.1f, 9.34f)
                lineTo(14.48f, 13.96f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.48f, 9.34f)
                lineTo(19.1f, 13.96f)
                moveTo(19.1f, 9.34f)
                lineTo(14.48f, 13.96f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.48f, 9.34f)
                lineTo(19.1f, 13.96f)
                moveTo(19.1f, 9.34f)
                lineTo(14.48f, 13.96f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(12.99f, 0.58f)
                quadTo(13.36f, 2.06f, 14.84f, 2.43f)
                quadTo(13.36f, 2.8f, 12.99f, 4.28f)
                quadTo(12.62f, 2.8f, 11.14f, 2.43f)
                quadTo(12.62f, 2.06f, 12.99f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ArrowUp: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ArrowUp", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.6f, 2.9f)
                quadTo(12f, 2.8f, 11.6f, 2.9f)
                quadTo(11.1f, 3f, 10.7f, 3.3f)
                quadTo(10.3f, 3.5f, 7.5f, 6.4f)
                quadTo(4.7f, 9.2f, 4.4f, 9.7f)
                quadTo(4.1f, 10.2f, 4f, 10.7f)
                quadTo(3.9f, 11.3f, 3.9f, 11.6f)
                quadTo(4f, 12f, 4.2f, 12.4f)
                quadTo(4.3f, 12.7f, 4.5f, 13f)
                lineTo(5f, 13.5f)
                quadTo(5.3f, 13.7f, 5.9f, 13.9f)
                quadTo(6.5f, 14.1f, 7.4f, 14.1f)
                quadTo(8.2f, 14f, 8.6f, 14.3f)
                quadTo(9f, 14.6f, 9.2f, 14.9f)
                quadTo(9.3f, 15.3f, 9.3f, 17.3f)
                quadTo(9.4f, 19.4f, 9.5f, 19.9f)
                quadTo(9.6f, 20.4f, 9.9f, 20.8f)
                quadTo(10.1f, 21.1f, 10.4f, 21.4f)
                quadTo(10.8f, 21.7f, 11.1f, 21.8f)
                quadTo(11.5f, 22f, 12f, 22.1f)
                quadTo(12.4f, 22.1f, 12.8f, 22f)
                quadTo(13.2f, 22f, 13.6f, 21.8f)
                quadTo(14f, 21.6f, 14.3f, 21.3f)
                quadTo(14.6f, 21f, 14.8f, 20.7f)
                quadTo(15f, 20.3f, 15.1f, 19.8f)
                quadTo(15.2f, 19.4f, 15.3f, 17.4f)
                quadTo(15.3f, 15.4f, 15.4f, 15f)
                quadTo(15.6f, 14.6f, 16f, 14.3f)
                quadTo(16.4f, 14f, 17.2f, 14.1f)
                quadTo(18.1f, 14.1f, 18.7f, 13.9f)
                quadTo(19.4f, 13.7f, 19.6f, 13.4f)
                quadTo(19.9f, 13.2f, 20.1f, 12.9f)
                quadTo(20.4f, 12.6f, 20.5f, 12.2f)
                quadTo(20.6f, 11.9f, 20.7f, 11.5f)
                quadTo(20.7f, 11.1f, 20.6f, 10.6f)
                quadTo(20.5f, 10.2f, 20.3f, 9.8f)
                quadTo(20.1f, 9.4f, 17.2f, 6.5f)
                quadTo(14.3f, 3.6f, 13.8f, 3.2f)
                quadTo(13.2f, 2.9f, 12.6f, 2.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.1f)
                quadTo(11.4f, 2f, 11f, 2.1f)
                quadTo(10.6f, 2.2f, 10.2f, 2.5f)
                quadTo(9.8f, 2.7f, 7f, 5.6f)
                quadTo(4.1f, 8.4f, 3.8f, 8.9f)
                quadTo(3.5f, 9.4f, 3.4f, 9.9f)
                quadTo(3.3f, 10.5f, 3.4f, 10.8f)
                lineTo(3.6f, 11.6f)
                lineTo(4f, 12.2f)
                quadTo(4.2f, 12.4f, 4.4f, 12.7f)
                quadTo(4.7f, 12.9f, 5.3f, 13.1f)
                quadTo(5.9f, 13.3f, 6.8f, 13.3f)
                quadTo(7.7f, 13.2f, 8.1f, 13.5f)
                quadTo(8.5f, 13.8f, 8.6f, 14.1f)
                quadTo(8.8f, 14.5f, 8.8f, 16.5f)
                quadTo(8.8f, 18.6f, 8.9f, 19.1f)
                quadTo(9.1f, 19.6f, 9.3f, 20f)
                quadTo(9.5f, 20.3f, 9.9f, 20.6f)
                quadTo(10.2f, 20.9f, 10.6f, 21f)
                quadTo(11f, 21.2f, 11.4f, 21.3f)
                quadTo(11.8f, 21.3f, 12.2f, 21.2f)
                quadTo(12.6f, 21.2f, 13f, 21f)
                quadTo(13.4f, 20.8f, 13.7f, 20.5f)
                lineTo(14.3f, 19.9f)
                quadTo(14.5f, 19.5f, 14.6f, 19f)
                quadTo(14.7f, 18.6f, 14.7f, 16.6f)
                quadTo(14.7f, 14.6f, 14.9f, 14.2f)
                quadTo(15f, 13.8f, 15.4f, 13.5f)
                quadTo(15.8f, 13.2f, 16.7f, 13.3f)
                quadTo(17.5f, 13.3f, 18.2f, 13.1f)
                quadTo(18.8f, 12.9f, 19.1f, 12.6f)
                quadTo(19.4f, 12.4f, 19.6f, 12.1f)
                quadTo(19.8f, 11.8f, 20f, 11.4f)
                quadTo(20.1f, 11.1f, 20.1f, 10.7f)
                quadTo(20.2f, 10.3f, 20.1f, 9.8f)
                quadTo(20f, 9.4f, 19.7f, 9f)
                quadTo(19.5f, 8.6f, 16.6f, 5.7f)
                quadTo(13.8f, 2.8f, 13.2f, 2.4f)
                quadTo(12.6f, 2.1f, 12f, 2.1f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 18.37f)
                lineTo(11.75f, 4.93f)
                moveTo(6.29f, 10.39f)
                lineTo(11.75f, 4.93f)
                lineTo(17.21f, 10.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 18.37f)
                lineTo(11.75f, 4.93f)
                moveTo(6.29f, 10.39f)
                lineTo(11.75f, 4.93f)
                lineTo(17.21f, 10.39f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.41f, 4.53f)
                lineTo(9.79f, 6.13f)
                moveTo(8.93f, 6.99f)
                lineTo(8.94f, 6.99f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.83f, 0.58f)
                quadTo(17.2f, 2.06f, 18.68f, 2.43f)
                quadTo(17.2f, 2.8f, 16.83f, 4.28f)
                quadTo(16.46f, 2.8f, 14.98f, 2.43f)
                quadTo(16.46f, 2.06f, 16.83f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val ArrowDown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:ArrowDown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.5f, 2.8f)
                quadTo(12f, 2.8f, 11.6f, 2.9f)
                quadTo(11.3f, 3f, 10.9f, 3.2f)
                quadTo(10.5f, 3.4f, 10.3f, 3.6f)
                quadTo(10f, 3.9f, 9.8f, 4.3f)
                quadTo(9.5f, 4.7f, 9.4f, 5.1f)
                lineTo(9.4f, 7.5f)
                quadTo(9.3f, 9.5f, 9.2f, 9.9f)
                quadTo(9.1f, 10.2f, 8.9f, 10.4f)
                quadTo(8.7f, 10.6f, 8.5f, 10.7f)
                quadTo(8.2f, 10.9f, 7.4f, 10.8f)
                quadTo(6.5f, 10.8f, 6.2f, 10.9f)
                quadTo(5.8f, 10.9f, 5.5f, 11.1f)
                lineTo(4.9f, 11.5f)
                lineTo(4.4f, 12f)
                quadTo(4.2f, 12.3f, 4.1f, 12.7f)
                lineTo(3.9f, 13.5f)
                quadTo(3.9f, 13.8f, 4f, 14.3f)
                quadTo(4.1f, 14.8f, 4.3f, 15.2f)
                quadTo(4.6f, 15.6f, 7.4f, 18.4f)
                quadTo(10.2f, 21.3f, 10.8f, 21.6f)
                quadTo(11.3f, 21.9f, 11.8f, 22f)
                quadTo(12.4f, 22.1f, 12.9f, 22f)
                quadTo(13.4f, 21.9f, 13.8f, 21.7f)
                quadTo(14.2f, 21.4f, 17f, 18.6f)
                quadTo(19.9f, 15.8f, 20.2f, 15.3f)
                quadTo(20.5f, 14.8f, 20.6f, 14.2f)
                quadTo(20.7f, 13.6f, 20.6f, 13.2f)
                quadTo(20.6f, 12.9f, 20.5f, 12.6f)
                quadTo(20.3f, 12.2f, 20.1f, 12f)
                quadTo(19.9f, 11.7f, 19.6f, 11.5f)
                quadTo(19.4f, 11.2f, 18.8f, 11f)
                quadTo(18.2f, 10.8f, 17.3f, 10.8f)
                quadTo(16.4f, 10.9f, 16.2f, 10.7f)
                quadTo(15.9f, 10.6f, 15.7f, 10.5f)
                quadTo(15.6f, 10.3f, 15.4f, 10f)
                quadTo(15.3f, 9.6f, 15.3f, 7.6f)
                quadTo(15.2f, 5.5f, 15.1f, 5f)
                quadTo(15f, 4.5f, 14.7f, 4.1f)
                quadTo(14.5f, 3.8f, 14.2f, 3.5f)
                quadTo(13.8f, 3.2f, 13.4f, 3f)
                quadTo(13f, 2.9f, 12.5f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.9f, 2f)
                quadTo(11.4f, 2f, 11.1f, 2.1f)
                quadTo(10.7f, 2.2f, 10.4f, 2.4f)
                quadTo(10f, 2.6f, 9.7f, 2.8f)
                quadTo(9.4f, 3.1f, 9.2f, 3.5f)
                quadTo(9f, 3.9f, 8.9f, 4.3f)
                quadTo(8.8f, 4.7f, 8.8f, 6.7f)
                quadTo(8.8f, 8.7f, 8.7f, 9.1f)
                quadTo(8.5f, 9.4f, 8.4f, 9.6f)
                quadTo(8.2f, 9.8f, 7.9f, 9.9f)
                quadTo(7.7f, 10.1f, 6.8f, 10f)
                quadTo(5.9f, 10f, 5.6f, 10.1f)
                quadTo(5.3f, 10.1f, 5f, 10.3f)
                quadTo(4.6f, 10.5f, 4.4f, 10.7f)
                lineTo(3.9f, 11.2f)
                quadTo(3.7f, 11.5f, 3.5f, 11.9f)
                quadTo(3.4f, 12.3f, 3.4f, 12.7f)
                quadTo(3.3f, 13f, 3.4f, 13.5f)
                quadTo(3.6f, 14f, 3.8f, 14.4f)
                quadTo(4f, 14.8f, 6.9f, 17.6f)
                quadTo(9.7f, 20.5f, 10.2f, 20.8f)
                quadTo(10.7f, 21.1f, 11.3f, 21.2f)
                quadTo(11.8f, 21.3f, 12.3f, 21.2f)
                quadTo(12.8f, 21.1f, 13.2f, 20.9f)
                quadTo(13.6f, 20.6f, 16.5f, 17.8f)
                quadTo(19.3f, 15f, 19.6f, 14.5f)
                quadTo(19.9f, 14f, 20.1f, 13.4f)
                quadTo(20.2f, 12.8f, 20.1f, 12.4f)
                lineTo(19.9f, 11.8f)
                quadTo(19.8f, 11.4f, 19.6f, 11.2f)
                lineTo(19.1f, 10.7f)
                quadTo(18.8f, 10.4f, 18.2f, 10.2f)
                quadTo(17.6f, 10f, 16.7f, 10f)
                quadTo(15.8f, 10.1f, 15.6f, 9.9f)
                lineTo(15.2f, 9.7f)
                quadTo(15f, 9.5f, 14.9f, 9.2f)
                quadTo(14.7f, 8.8f, 14.7f, 6.8f)
                quadTo(14.7f, 4.7f, 14.6f, 4.2f)
                quadTo(14.4f, 3.7f, 14.2f, 3.3f)
                lineTo(13.6f, 2.7f)
                quadTo(13.3f, 2.4f, 12.8f, 2.2f)
                quadTo(12.4f, 2.1f, 11.9f, 2f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.93f)
                lineTo(11.75f, 18.37f)
                moveTo(17.21f, 12.91f)
                lineTo(11.75f, 18.37f)
                lineTo(6.29f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFA98BFF)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(11.75f, 4.93f)
                lineTo(11.75f, 18.37f)
                moveTo(17.21f, 12.91f)
                lineTo(11.75f, 18.37f)
                lineTo(6.29f, 12.91f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(16.89f, 12.49f)
                lineTo(15.27f, 14.09f)
                moveTo(14.41f, 14.94f)
                lineTo(14.42f, 14.94f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(16.51f, 4.14f)
                curveTo(15.91f, 3.63f, 14.81f, 2.95f, 14.81f, 2.1f)
                curveTo(14.81f, 0.91f, 16.17f, 0.74f, 16.51f, 1.67f)
                curveTo(16.85f, 0.74f, 18.21f, 0.91f, 18.21f, 2.1f)
                curveTo(18.21f, 2.95f, 17.11f, 3.63f, 16.51f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val QrCode: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:QrCode", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(7.6f, 2.8f)
                quadTo(5.4f, 2.8f, 4.9f, 3f)
                quadTo(4.4f, 3.1f, 4f, 3.5f)
                quadTo(3.5f, 3.8f, 3.2f, 4.3f)
                quadTo(2.9f, 4.8f, 2.7f, 5.3f)
                quadTo(2.6f, 5.8f, 2.6f, 7.9f)
                quadTo(2.6f, 10f, 2.8f, 10.4f)
                quadTo(2.9f, 10.9f, 3.2f, 11.4f)
                quadTo(3.5f, 11.9f, 3.5f, 12.2f)
                quadTo(3.6f, 12.5f, 3.5f, 12.8f)
                quadTo(3.5f, 13f, 3.2f, 13.6f)
                quadTo(2.9f, 14.1f, 2.7f, 14.5f)
                quadTo(2.6f, 15f, 2.6f, 16.9f)
                quadTo(2.6f, 18.9f, 2.7f, 19.4f)
                quadTo(2.8f, 20f, 3.1f, 20.4f)
                quadTo(3.4f, 20.9f, 3.9f, 21.3f)
                quadTo(4.4f, 21.8f, 4.8f, 21.9f)
                quadTo(5.1f, 22f, 5.5f, 22.1f)
                quadTo(5.8f, 22.2f, 7.8f, 22.1f)
                quadTo(9.8f, 22.1f, 10.8f, 21.8f)
                quadTo(11.8f, 21.5f, 12.1f, 21.5f)
                lineTo(13f, 21.8f)
                quadTo(13.5f, 22.1f, 14f, 22.1f)
                quadTo(14.6f, 22.2f, 14.9f, 22.1f)
                quadTo(15.3f, 22f, 15.8f, 21.6f)
                quadTo(16.2f, 21.3f, 16.6f, 21.2f)
                quadTo(16.9f, 21.1f, 17.2f, 21.2f)
                quadTo(17.5f, 21.3f, 18f, 21.6f)
                quadTo(18.5f, 21.9f, 18.8f, 22f)
                quadTo(19.2f, 22.1f, 19.8f, 22.1f)
                quadTo(20.4f, 22.1f, 20.8f, 21.9f)
                quadTo(21.3f, 21.6f, 21.5f, 21.3f)
                quadTo(21.8f, 21f, 21.9f, 20.5f)
                quadTo(22f, 20.1f, 21.9f, 19.5f)
                quadTo(21.9f, 18.9f, 21.5f, 18.3f)
                quadTo(21.2f, 17.8f, 21.1f, 17.4f)
                quadTo(21f, 17f, 21.1f, 16.7f)
                quadTo(21.1f, 16.4f, 21.5f, 15.9f)
                quadTo(21.8f, 15.4f, 21.9f, 15.1f)
                quadTo(22f, 14.7f, 22f, 14.2f)
                quadTo(21.9f, 13.6f, 21.7f, 13f)
                quadTo(21.4f, 12.5f, 21.4f, 12.2f)
                quadTo(21.3f, 12f, 21.6f, 11f)
                quadTo(22f, 9.9f, 22f, 8.1f)
                quadTo(22f, 6.2f, 21.9f, 5.6f)
                quadTo(21.8f, 5f, 21.5f, 4.5f)
                quadTo(21.2f, 4f, 20.7f, 3.6f)
                quadTo(20.2f, 3.2f, 19.9f, 3f)
                quadTo(19.5f, 2.9f, 19.2f, 2.8f)
                quadTo(18.8f, 2.7f, 16.8f, 2.8f)
                quadTo(14.7f, 2.8f, 14.3f, 2.9f)
                quadTo(13.9f, 3f, 13.4f, 3.3f)
                quadTo(12.8f, 3.7f, 12.6f, 3.7f)
                lineTo(12.1f, 3.7f)
                quadTo(11.8f, 3.7f, 11.3f, 3.3f)
                quadTo(10.7f, 3f, 10.3f, 2.9f)
                quadTo(9.8f, 2.8f, 7.6f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.1f, 2f)
                quadTo(4.9f, 2f, 4.4f, 2.2f)
                quadTo(3.8f, 2.3f, 3.4f, 2.7f)
                quadTo(3f, 3f, 2.6f, 3.5f)
                quadTo(2.3f, 4f, 2.2f, 4.5f)
                quadTo(2.1f, 5f, 2.1f, 7.1f)
                quadTo(2.1f, 9.2f, 2.2f, 9.6f)
                quadTo(2.3f, 10.1f, 2.6f, 10.6f)
                quadTo(2.9f, 11.1f, 3f, 11.4f)
                lineTo(3f, 12f)
                lineTo(2.6f, 12.8f)
                quadTo(2.3f, 13.3f, 2.2f, 13.7f)
                quadTo(2.1f, 14.2f, 2.1f, 16.1f)
                quadTo(2f, 18.1f, 2.2f, 18.6f)
                quadTo(2.3f, 19.2f, 2.5f, 19.6f)
                quadTo(2.8f, 20.1f, 3.3f, 20.5f)
                quadTo(3.8f, 21f, 4.2f, 21.1f)
                quadTo(4.6f, 21.2f, 4.9f, 21.3f)
                quadTo(5.3f, 21.4f, 7.2f, 21.3f)
                quadTo(9.2f, 21.3f, 10.2f, 21f)
                quadTo(11.3f, 20.7f, 11.6f, 20.7f)
                quadTo(11.8f, 20.8f, 12.4f, 21f)
                quadTo(13f, 21.3f, 13.5f, 21.3f)
                quadTo(14f, 21.4f, 14.4f, 21.3f)
                quadTo(14.7f, 21.2f, 15.2f, 20.8f)
                quadTo(15.7f, 20.5f, 16f, 20.4f)
                quadTo(16.3f, 20.3f, 16.6f, 20.4f)
                quadTo(17f, 20.5f, 17.4f, 20.8f)
                quadTo(17.9f, 21.1f, 18.3f, 21.2f)
                quadTo(18.6f, 21.3f, 19.2f, 21.3f)
                quadTo(19.8f, 21.3f, 20.3f, 21.1f)
                quadTo(20.7f, 20.8f, 21f, 20.5f)
                quadTo(21.2f, 20.2f, 21.3f, 19.7f)
                quadTo(21.5f, 19.3f, 21.4f, 18.7f)
                quadTo(21.3f, 18.1f, 21f, 17.5f)
                quadTo(20.6f, 17f, 20.5f, 16.6f)
                quadTo(20.4f, 16.2f, 20.5f, 15.9f)
                quadTo(20.6f, 15.6f, 20.9f, 15.1f)
                quadTo(21.3f, 14.6f, 21.4f, 14.3f)
                quadTo(21.5f, 13.9f, 21.4f, 13.4f)
                quadTo(21.4f, 12.8f, 21.1f, 12.2f)
                quadTo(20.8f, 11.7f, 20.8f, 11.4f)
                quadTo(20.8f, 11.2f, 21.1f, 10.2f)
                quadTo(21.4f, 9.1f, 21.4f, 7.3f)
                quadTo(21.5f, 5.4f, 21.4f, 4.8f)
                quadTo(21.2f, 4.2f, 21f, 3.7f)
                quadTo(20.7f, 3.2f, 20.2f, 2.8f)
                quadTo(19.7f, 2.4f, 19.3f, 2.2f)
                quadTo(19f, 2.1f, 18.6f, 2f)
                quadTo(18.2f, 1.9f, 16.2f, 2f)
                quadTo(14.2f, 2f, 13.8f, 2.1f)
                quadTo(13.4f, 2.2f, 12.8f, 2.5f)
                quadTo(12.2f, 2.9f, 12f, 2.9f)
                lineTo(11.5f, 2.9f)
                quadTo(11.3f, 2.9f, 10.7f, 2.5f)
                quadTo(10.2f, 2.2f, 9.7f, 2.1f)
                quadTo(9.3f, 2f, 7.1f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.45f, 4.09f)
                lineTo(8.81f, 4.09f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 5.35f)
                lineTo(10.07f, 8.71f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 9.97f)
                lineTo(5.45f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 8.71f)
                lineTo(4.19f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 4.09f)
                moveTo(14.69f, 4.09f)
                lineTo(18.05f, 4.09f)
                arcTo(1.26f, 1.26f, 0f, false, true, 19.31f, 5.35f)
                lineTo(19.31f, 8.71f)
                arcTo(1.26f, 1.26f, 0f, false, true, 18.05f, 9.97f)
                lineTo(14.69f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 13.43f, 8.71f)
                lineTo(13.43f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, true, 14.69f, 4.09f)
                moveTo(5.45f, 13.33f)
                lineTo(8.81f, 13.33f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 14.59f)
                lineTo(10.07f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 19.21f)
                lineTo(5.45f, 19.21f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 17.95f)
                lineTo(4.19f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 13.33f)
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(5.45f, 4.72f)
                lineTo(8.81f, 4.72f)
                arcTo(0.63f, 0.63f, 0f, false, true, 9.44f, 5.35f)
                lineTo(9.44f, 8.71f)
                arcTo(0.63f, 0.63f, 0f, false, true, 8.81f, 9.34f)
                lineTo(5.45f, 9.34f)
                arcTo(0.63f, 0.63f, 0f, false, true, 4.82f, 8.71f)
                lineTo(4.82f, 5.35f)
                arcTo(0.63f, 0.63f, 0f, false, true, 5.45f, 4.72f)
                moveTo(6.5f, 5.98f)
                lineTo(7.76f, 5.98f)
                arcTo(0.42f, 0.42f, 0f, false, true, 8.18f, 6.4f)
                lineTo(8.18f, 7.66f)
                arcTo(0.42f, 0.42f, 0f, false, true, 7.76f, 8.08f)
                lineTo(6.5f, 8.08f)
                arcTo(0.42f, 0.42f, 0f, false, true, 6.08f, 7.66f)
                lineTo(6.08f, 6.4f)
                arcTo(0.42f, 0.42f, 0f, false, true, 6.5f, 5.98f)
                moveTo(14.69f, 4.72f)
                lineTo(18.05f, 4.72f)
                arcTo(0.63f, 0.63f, 0f, false, true, 18.68f, 5.35f)
                lineTo(18.68f, 8.71f)
                arcTo(0.63f, 0.63f, 0f, false, true, 18.05f, 9.34f)
                lineTo(14.69f, 9.34f)
                arcTo(0.63f, 0.63f, 0f, false, true, 14.06f, 8.71f)
                lineTo(14.06f, 5.35f)
                arcTo(0.63f, 0.63f, 0f, false, true, 14.69f, 4.72f)
                moveTo(15.74f, 5.98f)
                lineTo(17f, 5.98f)
                arcTo(0.42f, 0.42f, 0f, false, true, 17.42f, 6.4f)
                lineTo(17.42f, 7.66f)
                arcTo(0.42f, 0.42f, 0f, false, true, 17f, 8.08f)
                lineTo(15.74f, 8.08f)
                arcTo(0.42f, 0.42f, 0f, false, true, 15.32f, 7.66f)
                lineTo(15.32f, 6.4f)
                arcTo(0.42f, 0.42f, 0f, false, true, 15.74f, 5.98f)
                moveTo(5.45f, 13.96f)
                lineTo(8.81f, 13.96f)
                arcTo(0.63f, 0.63f, 0f, false, true, 9.44f, 14.59f)
                lineTo(9.44f, 17.95f)
                arcTo(0.63f, 0.63f, 0f, false, true, 8.81f, 18.58f)
                lineTo(5.45f, 18.58f)
                arcTo(0.63f, 0.63f, 0f, false, true, 4.82f, 17.95f)
                lineTo(4.82f, 14.59f)
                arcTo(0.63f, 0.63f, 0f, false, true, 5.45f, 13.96f)
                moveTo(6.5f, 15.22f)
                lineTo(7.76f, 15.22f)
                arcTo(0.42f, 0.42f, 0f, false, true, 8.18f, 15.64f)
                lineTo(8.18f, 16.9f)
                arcTo(0.42f, 0.42f, 0f, false, true, 7.76f, 17.32f)
                lineTo(6.5f, 17.32f)
                arcTo(0.42f, 0.42f, 0f, false, true, 6.08f, 16.9f)
                lineTo(6.08f, 15.64f)
                arcTo(0.42f, 0.42f, 0f, false, true, 6.5f, 15.22f)
            }
            path(
                fill = SolidColor(Color(0xFF1D1530)),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 6.61f)
                lineTo(7.55f, 6.61f)
                lineTo(7.55f, 7.45f)
                lineTo(6.71f, 7.45f)
                close()
                moveTo(15.95f, 6.61f)
                lineTo(16.79f, 6.61f)
                lineTo(16.79f, 7.45f)
                lineTo(15.95f, 7.45f)
                close()
                moveTo(6.71f, 15.85f)
                lineTo(7.55f, 15.85f)
                lineTo(7.55f, 16.69f)
                lineTo(6.71f, 16.69f)
                close()
                moveTo(13.43f, 13.33f)
                lineTo(13.85f, 13.33f)
                lineTo(13.85f, 13.75f)
                lineTo(13.43f, 13.75f)
                close()
                moveTo(18.89f, 13.33f)
                lineTo(19.31f, 13.33f)
                lineTo(19.31f, 13.75f)
                lineTo(18.89f, 13.75f)
                close()
                moveTo(16.16f, 16.06f)
                lineTo(16.58f, 16.06f)
                lineTo(16.58f, 16.48f)
                lineTo(16.16f, 16.48f)
                close()
                moveTo(13.43f, 18.79f)
                lineTo(13.85f, 18.79f)
                lineTo(13.85f, 19.21f)
                lineTo(13.43f, 19.21f)
                close()
                moveTo(18.89f, 18.79f)
                lineTo(19.31f, 18.79f)
                lineTo(19.31f, 19.21f)
                lineTo(18.89f, 19.21f)
                close()
            }
            path(
                fill = SolidColor(Color(0xFFFFD43B)),
                stroke = SolidColor(Color(0xFFFFD43B)),
                strokeLineWidth = 0.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(6.71f, 6.61f)
                lineTo(7.55f, 6.61f)
                lineTo(7.55f, 7.45f)
                lineTo(6.71f, 7.45f)
                close()
                moveTo(15.95f, 6.61f)
                lineTo(16.79f, 6.61f)
                lineTo(16.79f, 7.45f)
                lineTo(15.95f, 7.45f)
                close()
                moveTo(6.71f, 15.85f)
                lineTo(7.55f, 15.85f)
                lineTo(7.55f, 16.69f)
                lineTo(6.71f, 16.69f)
                close()
                moveTo(13.43f, 13.33f)
                lineTo(13.85f, 13.33f)
                lineTo(13.85f, 13.75f)
                lineTo(13.43f, 13.75f)
                close()
                moveTo(18.89f, 13.33f)
                lineTo(19.31f, 13.33f)
                lineTo(19.31f, 13.75f)
                lineTo(18.89f, 13.75f)
                close()
                moveTo(16.16f, 16.06f)
                lineTo(16.58f, 16.06f)
                lineTo(16.58f, 16.48f)
                lineTo(16.16f, 16.48f)
                close()
                moveTo(13.43f, 18.79f)
                lineTo(13.85f, 18.79f)
                lineTo(13.85f, 19.21f)
                lineTo(13.43f, 19.21f)
                close()
                moveTo(18.89f, 18.79f)
                lineTo(19.31f, 18.79f)
                lineTo(19.31f, 19.21f)
                lineTo(18.89f, 19.21f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.45f, 4.09f)
                lineTo(8.81f, 4.09f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 5.35f)
                lineTo(10.07f, 8.71f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 9.97f)
                lineTo(5.45f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 8.71f)
                lineTo(4.19f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 4.09f)
                moveTo(14.69f, 4.09f)
                lineTo(18.05f, 4.09f)
                arcTo(1.26f, 1.26f, 0f, false, true, 19.31f, 5.35f)
                lineTo(19.31f, 8.71f)
                arcTo(1.26f, 1.26f, 0f, false, true, 18.05f, 9.97f)
                lineTo(14.69f, 9.97f)
                arcTo(1.26f, 1.26f, 0f, false, true, 13.43f, 8.71f)
                lineTo(13.43f, 5.35f)
                arcTo(1.26f, 1.26f, 0f, false, true, 14.69f, 4.09f)
                moveTo(5.45f, 13.33f)
                lineTo(8.81f, 13.33f)
                arcTo(1.26f, 1.26f, 0f, false, true, 10.07f, 14.59f)
                lineTo(10.07f, 17.95f)
                arcTo(1.26f, 1.26f, 0f, false, true, 8.81f, 19.21f)
                lineTo(5.45f, 19.21f)
                arcTo(1.26f, 1.26f, 0f, false, true, 4.19f, 17.95f)
                lineTo(4.19f, 14.59f)
                arcTo(1.26f, 1.26f, 0f, false, true, 5.45f, 13.33f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(21.95f, 3.03f)
                curveTo(21.52f, 2.66f, 20.72f, 2.16f, 20.72f, 1.55f)
                curveTo(20.72f, 0.69f, 21.7f, 0.56f, 21.95f, 1.24f)
                curveTo(22.2f, 0.56f, 23.18f, 0.69f, 23.18f, 1.55f)
                curveTo(23.18f, 2.16f, 22.38f, 2.66f, 21.95f, 3.03f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF))
            ) {
                moveTo(1.47f, 21.27f)
                quadTo(1.69f, 22.05f, 2.47f, 22.27f)
                quadTo(1.69f, 22.49f, 1.47f, 23.27f)
                quadTo(1.25f, 22.49f, 0.47f, 22.27f)
                quadTo(1.25f, 22.05f, 1.47f, 21.27f)
            }
        }.build()
    }

    val Send: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Send", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(20f, 2.8f)
                quadTo(19.4f, 2.8f, 11.6f, 5.8f)
                quadTo(3.8f, 8.8f, 3.5f, 9.1f)
                quadTo(3.1f, 9.4f, 2.9f, 9.8f)
                quadTo(2.7f, 10.2f, 2.6f, 10.5f)
                lineTo(2.6f, 11.1f)
                lineTo(2.8f, 11.7f)
                quadTo(3f, 12f, 3.2f, 12.2f)
                quadTo(3.4f, 12.5f, 6.2f, 13.8f)
                quadTo(9f, 15.1f, 9.2f, 15.3f)
                quadTo(9.4f, 15.5f, 10.8f, 18.3f)
                quadTo(12.1f, 21.1f, 12.4f, 21.4f)
                quadTo(12.7f, 21.7f, 13f, 21.9f)
                quadTo(13.4f, 22.1f, 13.7f, 22.1f)
                quadTo(14.1f, 22.2f, 14.4f, 22.1f)
                quadTo(14.8f, 22f, 15.1f, 21.8f)
                quadTo(15.4f, 21.6f, 15.6f, 21.3f)
                quadTo(15.9f, 21f, 18.9f, 13.3f)
                quadTo(21.9f, 5.5f, 21.9f, 5f)
                quadTo(22f, 4.5f, 21.7f, 4f)
                quadTo(21.4f, 3.4f, 21f, 3.1f)
                quadTo(20.6f, 2.9f, 20f, 2.8f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.4f, 2f)
                quadTo(18.9f, 2f, 11.1f, 5f)
                quadTo(3.3f, 8f, 2.9f, 8.3f)
                quadTo(2.6f, 8.6f, 2.3f, 9f)
                quadTo(2.1f, 9.4f, 2.1f, 9.7f)
                quadTo(2f, 10f, 2.1f, 10.3f)
                quadTo(2.1f, 10.6f, 2.3f, 10.9f)
                quadTo(2.4f, 11.2f, 2.7f, 11.4f)
                quadTo(2.9f, 11.7f, 5.6f, 13f)
                quadTo(8.4f, 14.3f, 8.6f, 14.5f)
                quadTo(8.9f, 14.7f, 10.2f, 17.5f)
                quadTo(11.6f, 20.3f, 11.9f, 20.6f)
                quadTo(12.2f, 20.9f, 12.5f, 21.1f)
                quadTo(12.8f, 21.3f, 13.2f, 21.3f)
                quadTo(13.5f, 21.4f, 13.9f, 21.3f)
                quadTo(14.2f, 21.2f, 14.6f, 21f)
                quadTo(14.9f, 20.8f, 15.1f, 20.5f)
                quadTo(15.3f, 20.2f, 18.3f, 12.5f)
                quadTo(21.4f, 4.7f, 21.4f, 4.2f)
                quadTo(21.4f, 3.7f, 21.2f, 3.2f)
                quadTo(20.9f, 2.6f, 20.4f, 2.3f)
                quadTo(20f, 2.1f, 19.4f, 2f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(19.31f, 4.09f)
                lineTo(4.19f, 9.97f)
                lineTo(10.49f, 12.91f)
                lineTo(13.43f, 19.21f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(19.31f, 4.09f)
                lineTo(4.19f, 9.97f)
                lineTo(10.49f, 12.91f)
                lineTo(13.43f, 19.21f)
                close()
                moveTo(10.49f, 12.91f)
                lineTo(19.31f, 4.09f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.69f, 9.59f)
                lineTo(8.78f, 9.95f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.45f)
                quadTo(12.36f, 1.78f, 13.69f, 2.11f)
                quadTo(12.36f, 2.44f, 12.03f, 3.77f)
                quadTo(11.7f, 2.44f, 10.37f, 2.11f)
                quadTo(11.7f, 1.78f, 12.03f, 0.45f)
                moveTo(1.79f, 21.17f)
                quadTo(2.03f, 22.03f, 2.89f, 22.27f)
                quadTo(2.03f, 22.51f, 1.79f, 23.37f)
                quadTo(1.55f, 22.51f, 0.69f, 22.27f)
                quadTo(1.55f, 22.03f, 1.79f, 21.17f)
            }
        }.build()
    }

    val LogOut: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:LogOut", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(9.65f, 4.51f)
                lineTo(6.29f, 4.51f)
                arcTo(1.68f, 1.68f, 0f, false, false, 4.61f, 6.19f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(9.65f, 18.79f)
                lineTo(9.65f, 13.33f)
                lineTo(7.97f, 13.33f)
                arcTo(1.68f, 1.68f, 0f, false, true, 7.97f, 9.97f)
                lineTo(9.65f, 9.97f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(8.6f, 3.2f)
                quadTo(6.4f, 3.2f, 5.8f, 3.4f)
                quadTo(5.2f, 3.5f, 4.7f, 3.8f)
                quadTo(4.3f, 4.2f, 3.9f, 4.7f)
                quadTo(3.5f, 5.2f, 3.3f, 5.8f)
                quadTo(3.1f, 6.4f, 3.1f, 12.4f)
                quadTo(3f, 18.4f, 3.3f, 19.1f)
                quadTo(3.5f, 19.8f, 3.7f, 20.1f)
                quadTo(3.9f, 20.4f, 4.2f, 20.7f)
                quadTo(4.6f, 21f, 5.1f, 21.2f)
                quadTo(5.6f, 21.5f, 5.9f, 21.6f)
                quadTo(6.3f, 21.7f, 8.4f, 21.7f)
                quadTo(10.5f, 21.7f, 10.8f, 21.6f)
                quadTo(11.1f, 21.5f, 11.4f, 21.3f)
                quadTo(11.7f, 21.2f, 11.9f, 20.9f)
                quadTo(12.1f, 20.6f, 12.3f, 20.2f)
                quadTo(12.5f, 19.7f, 12.9f, 19.4f)
                quadTo(13.2f, 19.2f, 13.6f, 19.2f)
                quadTo(13.9f, 19.1f, 14.7f, 19.4f)
                quadTo(15.5f, 19.6f, 16.1f, 19.5f)
                quadTo(16.7f, 19.4f, 17.2f, 19.1f)
                quadTo(17.8f, 18.7f, 20f, 16.4f)
                quadTo(22.3f, 14.1f, 22.5f, 13.7f)
                quadTo(22.7f, 13.4f, 22.7f, 12.9f)
                quadTo(22.8f, 12.5f, 22.8f, 12.1f)
                quadTo(22.7f, 11.7f, 22.5f, 11.3f)
                quadTo(22.4f, 10.9f, 19.8f, 8.3f)
                quadTo(17.3f, 5.8f, 17f, 5.6f)
                lineTo(16.2f, 5.4f)
                quadTo(15.8f, 5.3f, 15.4f, 5.3f)
                quadTo(15f, 5.4f, 14.5f, 5.6f)
                quadTo(13.9f, 5.8f, 13.6f, 5.7f)
                quadTo(13.2f, 5.7f, 12.9f, 5.4f)
                quadTo(12.5f, 5.2f, 12.3f, 4.7f)
                quadTo(12.1f, 4.2f, 11.9f, 4f)
                quadTo(11.7f, 3.8f, 11.2f, 3.5f)
                quadTo(10.7f, 3.2f, 8.6f, 3.2f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8f, 2.4f)
                quadTo(5.8f, 2.4f, 5.2f, 2.6f)
                quadTo(4.6f, 2.7f, 4.2f, 3f)
                quadTo(3.7f, 3.4f, 3.3f, 3.9f)
                quadTo(2.9f, 4.4f, 2.7f, 5f)
                quadTo(2.5f, 5.6f, 2.5f, 11.6f)
                quadTo(2.5f, 17.6f, 2.7f, 18.3f)
                quadTo(2.9f, 19f, 3.2f, 19.3f)
                quadTo(3.4f, 19.6f, 3.7f, 19.9f)
                quadTo(4f, 20.2f, 4.5f, 20.4f)
                quadTo(5f, 20.7f, 5.4f, 20.8f)
                quadTo(5.8f, 20.9f, 7.8f, 20.9f)
                quadTo(9.9f, 20.9f, 10.2f, 20.8f)
                quadTo(10.6f, 20.7f, 10.8f, 20.5f)
                quadTo(11.1f, 20.4f, 11.3f, 20.1f)
                quadTo(11.5f, 19.8f, 11.8f, 19.4f)
                quadTo(12f, 18.9f, 12.3f, 18.6f)
                quadTo(12.6f, 18.4f, 13f, 18.4f)
                quadTo(13.4f, 18.3f, 14.2f, 18.6f)
                quadTo(15f, 18.8f, 15.6f, 18.7f)
                quadTo(16.2f, 18.6f, 16.7f, 18.3f)
                quadTo(17.2f, 17.9f, 19.5f, 15.6f)
                quadTo(21.8f, 13.3f, 21.9f, 12.9f)
                quadTo(22.1f, 12.6f, 22.2f, 12.1f)
                quadTo(22.3f, 11.7f, 22.2f, 11.3f)
                quadTo(22.2f, 10.9f, 22f, 10.5f)
                quadTo(21.8f, 10.1f, 19.3f, 7.5f)
                quadTo(16.7f, 5f, 16.4f, 4.8f)
                quadTo(16.1f, 4.7f, 15.6f, 4.6f)
                quadTo(15.2f, 4.5f, 14.8f, 4.5f)
                lineTo(13.9f, 4.8f)
                quadTo(13.4f, 5f, 13f, 4.9f)
                quadTo(12.6f, 4.9f, 12.3f, 4.6f)
                quadTo(12f, 4.4f, 11.7f, 3.9f)
                quadTo(11.5f, 3.4f, 11.3f, 3.2f)
                quadTo(11.1f, 3f, 10.6f, 2.7f)
                quadTo(10.2f, 2.4f, 8f, 2.4f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 11.65f)
                lineTo(19.31f, 11.65f)
                moveTo(15.11f, 7.45f)
                lineTo(19.31f, 11.65f)
                lineTo(15.11f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF3FDDA4)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.97f, 11.65f)
                lineTo(19.31f, 11.65f)
                moveTo(15.11f, 7.45f)
                lineTo(19.31f, 11.65f)
                lineTo(15.11f, 15.85f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.65f, 4.51f)
                lineTo(6.29f, 4.51f)
                arcTo(1.68f, 1.68f, 0f, false, false, 4.61f, 6.19f)
                lineTo(4.61f, 17.11f)
                arcTo(1.68f, 1.68f, 0f, false, false, 6.29f, 18.79f)
                lineTo(9.65f, 18.79f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(7.71f, 6.15f)
                lineTo(6.62f, 6.16f)
                lineTo(6.28f, 6.33f)
                moveTo(6.25f, 7.83f)
                lineTo(6.26f, 7.83f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(17.15f, 4.14f)
                curveTo(16.55f, 3.63f, 15.45f, 2.95f, 15.45f, 2.1f)
                curveTo(15.45f, 0.91f, 16.81f, 0.74f, 17.15f, 1.67f)
                curveTo(17.49f, 0.74f, 18.85f, 0.91f, 18.85f, 2.1f)
                curveTo(18.85f, 2.95f, 17.75f, 3.63f, 17.15f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFFF9563))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Reply: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Reply", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(9.3f, 3.3f)
                quadTo(8.7f, 3.3f, 8.4f, 3.4f)
                quadTo(8f, 3.5f, 7.7f, 3.7f)
                quadTo(7.4f, 3.9f, 5.1f, 6.3f)
                quadTo(2.8f, 8.6f, 2.6f, 9f)
                quadTo(2.4f, 9.4f, 2.3f, 9.9f)
                quadTo(2.2f, 10.3f, 2.3f, 10.8f)
                quadTo(2.3f, 11.2f, 2.5f, 11.6f)
                quadTo(2.7f, 12f, 5.1f, 14.4f)
                quadTo(7.4f, 16.8f, 7.8f, 17f)
                lineTo(8.6f, 17.4f)
                quadTo(9f, 17.5f, 9.6f, 17.4f)
                quadTo(10.2f, 17.4f, 10.8f, 17f)
                quadTo(11.4f, 16.7f, 11.7f, 16.2f)
                quadTo(12f, 15.8f, 12.3f, 15f)
                quadTo(12.5f, 14.2f, 12.7f, 14f)
                quadTo(13f, 13.7f, 13.3f, 13.6f)
                quadTo(13.7f, 13.4f, 14.1f, 13.5f)
                quadTo(14.5f, 13.6f, 14.9f, 14f)
                quadTo(15.4f, 14.4f, 15.7f, 14.9f)
                quadTo(15.9f, 15.4f, 16f, 15.8f)
                quadTo(16.1f, 16.2f, 16.1f, 17.7f)
                quadTo(16.1f, 19.2f, 16.2f, 19.6f)
                quadTo(16.3f, 19.9f, 16.5f, 20.3f)
                quadTo(16.8f, 20.6f, 17.1f, 21f)
                quadTo(17.5f, 21.3f, 18.1f, 21.5f)
                quadTo(18.6f, 21.7f, 19.2f, 21.6f)
                quadTo(19.8f, 21.6f, 20.2f, 21.4f)
                quadTo(20.7f, 21.2f, 21.1f, 20.8f)
                quadTo(21.5f, 20.4f, 21.7f, 19.9f)
                quadTo(21.9f, 19.4f, 21.9f, 17.8f)
                quadTo(22f, 16.1f, 21.9f, 15.4f)
                quadTo(21.8f, 14.7f, 21.7f, 14.1f)
                lineTo(21.3f, 12.9f)
                quadTo(21.1f, 12.3f, 20.7f, 11.7f)
                quadTo(20.3f, 11.1f, 19.6f, 10.4f)
                quadTo(19f, 9.6f, 18.2f, 9.1f)
                quadTo(17.5f, 8.6f, 16.7f, 8.2f)
                quadTo(15.8f, 7.8f, 14.6f, 7.6f)
                quadTo(13.4f, 7.4f, 13.2f, 7.2f)
                quadTo(12.9f, 7.1f, 12.6f, 6.8f)
                quadTo(12.4f, 6.5f, 12.2f, 5.6f)
                quadTo(12f, 4.8f, 11.8f, 4.5f)
                quadTo(11.6f, 4.2f, 11.3f, 4f)
                quadTo(11f, 3.7f, 10.5f, 3.5f)
                quadTo(9.9f, 3.3f, 9.3f, 3.3f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.8f, 2.5f)
                quadTo(8.2f, 2.5f, 7.8f, 2.6f)
                quadTo(7.4f, 2.7f, 7.2f, 2.9f)
                quadTo(6.9f, 3.1f, 4.5f, 5.5f)
                quadTo(2.2f, 7.8f, 2f, 8.2f)
                quadTo(1.8f, 8.6f, 1.7f, 9.1f)
                lineTo(1.7f, 10f)
                quadTo(1.8f, 10.4f, 2f, 10.8f)
                quadTo(2.2f, 11.2f, 4.5f, 13.6f)
                quadTo(6.9f, 16f, 7.2f, 16.2f)
                lineTo(8f, 16.6f)
                quadTo(8.4f, 16.7f, 9f, 16.6f)
                quadTo(9.7f, 16.6f, 10.2f, 16.2f)
                quadTo(10.8f, 15.9f, 11.2f, 15.4f)
                quadTo(11.5f, 15f, 11.7f, 14.2f)
                quadTo(11.9f, 13.4f, 12.2f, 13.2f)
                quadTo(12.4f, 12.9f, 12.8f, 12.8f)
                quadTo(13.1f, 12.6f, 13.5f, 12.7f)
                quadTo(13.9f, 12.8f, 14.4f, 13.2f)
                quadTo(14.9f, 13.6f, 15.1f, 14.1f)
                quadTo(15.4f, 14.6f, 15.5f, 15f)
                lineTo(15.5f, 16.9f)
                quadTo(15.6f, 18.4f, 15.7f, 18.8f)
                quadTo(15.8f, 19.1f, 16f, 19.5f)
                quadTo(16.2f, 19.8f, 16.6f, 20.2f)
                quadTo(17f, 20.5f, 17.5f, 20.7f)
                quadTo(18.1f, 20.9f, 18.6f, 20.8f)
                quadTo(19.2f, 20.8f, 19.7f, 20.6f)
                quadTo(20.2f, 20.4f, 20.5f, 20f)
                quadTo(20.9f, 19.6f, 21.1f, 19.1f)
                quadTo(21.3f, 18.6f, 21.4f, 17f)
                lineTo(21.4f, 14.6f)
                quadTo(21.3f, 13.9f, 21.1f, 13.3f)
                quadTo(21f, 12.7f, 20.7f, 12.1f)
                quadTo(20.5f, 11.5f, 20.1f, 10.9f)
                quadTo(19.8f, 10.3f, 19.1f, 9.6f)
                quadTo(18.4f, 8.8f, 17.7f, 8.3f)
                quadTo(17f, 7.8f, 16.1f, 7.4f)
                quadTo(15.3f, 7f, 14.1f, 6.8f)
                quadTo(12.9f, 6.6f, 12.6f, 6.4f)
                quadTo(12.3f, 6.3f, 12.1f, 6f)
                quadTo(11.9f, 5.7f, 11.6f, 4.8f)
                quadTo(11.4f, 4f, 11.2f, 3.7f)
                quadTo(11f, 3.4f, 10.8f, 3.2f)
                quadTo(10.5f, 2.9f, 9.9f, 2.7f)
                quadTo(9.4f, 2.5f, 8.8f, 2.5f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 9.55f)
                lineTo(12.59f, 9.55f)
                arcTo(5.88f, 5.88f, 0f, false, true, 18.47f, 15.43f)
                lineTo(18.47f, 17.95f)
                moveTo(8.81f, 5.35f)
                lineTo(4.61f, 9.55f)
                lineTo(8.81f, 13.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF9563)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.61f, 9.55f)
                lineTo(12.59f, 9.55f)
                arcTo(5.88f, 5.88f, 0f, false, true, 18.47f, 15.43f)
                lineTo(18.47f, 17.95f)
                moveTo(8.81f, 5.35f)
                lineTo(4.61f, 9.55f)
                lineTo(8.81f, 13.75f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 0.64f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(8.47f, 4.94f)
                lineTo(6.85f, 6.54f)
                moveTo(6f, 7.4f)
                lineTo(6.01f, 7.4f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(13.31f, 4.14f)
                curveTo(12.71f, 3.63f, 11.61f, 2.95f, 11.61f, 2.1f)
                curveTo(11.61f, 0.91f, 12.97f, 0.74f, 13.31f, 1.67f)
                curveTo(13.65f, 0.74f, 15.01f, 0.91f, 15.01f, 2.1f)
                curveTo(15.01f, 2.95f, 13.91f, 3.63f, 13.31f, 4.14f)
            }
            path(
                fill = SolidColor(Color(0xFFA98BFF))
            ) {
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Crown: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Crown", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(5.87f, 15.01f)
                lineTo(4.19f, 7.45f)
                lineTo(8.39f, 10.39f)
                lineTo(11.75f, 4.93f)
                lineTo(15.11f, 10.39f)
                lineTo(19.31f, 7.45f)
                lineTo(17.63f, 15.01f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(12.6f, 3.7f)
                quadTo(12.1f, 3.6f, 11.7f, 3.7f)
                quadTo(11.4f, 3.8f, 11.1f, 4f)
                quadTo(10.8f, 4.2f, 9.9f, 5.6f)
                quadTo(9f, 6.9f, 8.7f, 7.2f)
                quadTo(8.4f, 7.4f, 8.2f, 7.4f)
                quadTo(7.9f, 7.5f, 7.6f, 7.4f)
                quadTo(7.4f, 7.4f, 6.5f, 6.9f)
                quadTo(5.7f, 6.3f, 5.2f, 6.2f)
                quadTo(4.8f, 6.1f, 4.5f, 6.1f)
                lineTo(3.9f, 6.3f)
                quadTo(3.6f, 6.4f, 3.4f, 6.6f)
                lineTo(3f, 7f)
                quadTo(2.8f, 7.3f, 2.7f, 7.6f)
                quadTo(2.6f, 7.9f, 2.6f, 8.2f)
                quadTo(2.6f, 8.6f, 3.5f, 12.5f)
                quadTo(4.3f, 16.5f, 4.3f, 16.8f)
                quadTo(4.3f, 17f, 4f, 17.5f)
                quadTo(3.7f, 18f, 3.6f, 18.4f)
                quadTo(3.5f, 18.7f, 3.5f, 19.1f)
                quadTo(3.5f, 19.5f, 3.6f, 19.9f)
                quadTo(3.7f, 20.2f, 3.9f, 20.6f)
                quadTo(4.1f, 20.9f, 4.4f, 21.2f)
                quadTo(4.6f, 21.5f, 5f, 21.7f)
                quadTo(5.4f, 21.9f, 5.8f, 22f)
                quadTo(6.2f, 22.1f, 12.2f, 22.1f)
                quadTo(18.2f, 22.1f, 18.8f, 22f)
                quadTo(19.3f, 21.9f, 19.6f, 21.7f)
                quadTo(19.9f, 21.6f, 20.2f, 21.3f)
                quadTo(20.5f, 21f, 20.7f, 20.7f)
                quadTo(20.9f, 20.4f, 21f, 20f)
                quadTo(21.1f, 19.7f, 21.1f, 19f)
                quadTo(21f, 18.4f, 20.7f, 17.7f)
                quadTo(20.3f, 17f, 20.3f, 16.8f)
                quadTo(20.3f, 16.5f, 21.1f, 12.6f)
                quadTo(22f, 8.6f, 21.9f, 8.1f)
                quadTo(21.9f, 7.5f, 21.7f, 7.2f)
                quadTo(21.6f, 7f, 21.3f, 6.7f)
                quadTo(21.1f, 6.5f, 20.8f, 6.4f)
                quadTo(20.6f, 6.2f, 20.2f, 6.2f)
                quadTo(19.9f, 6.1f, 19.4f, 6.2f)
                quadTo(18.9f, 6.3f, 18.1f, 6.9f)
                quadTo(17.2f, 7.4f, 17f, 7.5f)
                lineTo(16.5f, 7.5f)
                quadTo(16.2f, 7.4f, 15.9f, 7.2f)
                quadTo(15.6f, 7f, 14.7f, 5.6f)
                quadTo(13.8f, 4.2f, 13.4f, 3.9f)
                quadTo(13f, 3.7f, 12.6f, 3.7f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(12f, 2.9f)
                quadTo(11.5f, 2.8f, 11.2f, 2.9f)
                quadTo(10.8f, 3f, 10.5f, 3.2f)
                quadTo(10.2f, 3.4f, 9.3f, 4.8f)
                quadTo(8.5f, 6.1f, 8.2f, 6.4f)
                quadTo(7.8f, 6.6f, 7.6f, 6.6f)
                quadTo(7.4f, 6.7f, 7.1f, 6.6f)
                quadTo(6.8f, 6.6f, 6f, 6.1f)
                quadTo(5.1f, 5.5f, 4.7f, 5.4f)
                quadTo(4.2f, 5.3f, 3.9f, 5.3f)
                lineTo(3.3f, 5.5f)
                quadTo(3.1f, 5.6f, 2.9f, 5.8f)
                quadTo(2.6f, 6f, 2.5f, 6.2f)
                quadTo(2.3f, 6.5f, 2.2f, 6.8f)
                quadTo(2.1f, 7.1f, 2.1f, 7.4f)
                quadTo(2.1f, 7.8f, 2.9f, 11.7f)
                quadTo(3.8f, 15.7f, 3.7f, 16f)
                quadTo(3.7f, 16.2f, 3.4f, 16.7f)
                quadTo(3.2f, 17.2f, 3.1f, 17.6f)
                quadTo(3f, 17.9f, 2.9f, 18.3f)
                quadTo(2.9f, 18.7f, 3f, 19.1f)
                quadTo(3.1f, 19.4f, 3.3f, 19.8f)
                quadTo(3.5f, 20.1f, 3.8f, 20.4f)
                quadTo(4.1f, 20.7f, 4.4f, 20.9f)
                quadTo(4.8f, 21.1f, 5.2f, 21.2f)
                quadTo(5.6f, 21.3f, 11.6f, 21.3f)
                quadTo(17.7f, 21.3f, 18.2f, 21.2f)
                quadTo(18.7f, 21.1f, 19f, 20.9f)
                quadTo(19.4f, 20.8f, 19.6f, 20.5f)
                quadTo(19.9f, 20.2f, 20.1f, 19.9f)
                quadTo(20.3f, 19.6f, 20.4f, 19.2f)
                quadTo(20.5f, 18.9f, 20.5f, 18.2f)
                quadTo(20.5f, 17.6f, 20.1f, 16.9f)
                quadTo(19.8f, 16.2f, 19.8f, 16f)
                quadTo(19.7f, 15.7f, 20.6f, 11.8f)
                quadTo(21.4f, 7.8f, 21.4f, 7.3f)
                quadTo(21.3f, 6.7f, 21.2f, 6.4f)
                quadTo(21f, 6.2f, 20.8f, 5.9f)
                quadTo(20.6f, 5.7f, 20.3f, 5.6f)
                quadTo(20f, 5.4f, 19.7f, 5.4f)
                quadTo(19.4f, 5.3f, 18.9f, 5.4f)
                quadTo(18.4f, 5.5f, 17.5f, 6.1f)
                quadTo(16.6f, 6.6f, 16.4f, 6.7f)
                lineTo(15.9f, 6.7f)
                quadTo(15.7f, 6.6f, 15.4f, 6.4f)
                quadTo(15f, 6.2f, 14.1f, 4.8f)
                quadTo(13.2f, 3.4f, 12.8f, 3.1f)
                quadTo(12.5f, 2.9f, 12f, 2.9f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 3.1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.87f, 18.37f)
                lineTo(17.63f, 18.37f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFFFF6FB5)),
                strokeLineWidth = 2f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.87f, 18.37f)
                lineTo(17.63f, 18.37f)
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(5.87f, 15.01f)
                lineTo(4.19f, 7.45f)
                lineTo(8.39f, 10.39f)
                lineTo(11.75f, 4.93f)
                lineTo(15.11f, 10.39f)
                lineTo(19.31f, 7.45f)
                lineTo(17.63f, 15.01f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10.43f, 10.2f)
                lineTo(9.62f, 11.45f)
                lineTo(9.24f, 11.77f)
                lineTo(8.8f, 11.97f)
                moveTo(7.38f, 11.68f)
                lineTo(7.39f, 11.68f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(15.55f, 0.58f)
                quadTo(15.92f, 2.06f, 17.4f, 2.43f)
                quadTo(15.92f, 2.8f, 15.55f, 4.28f)
                quadTo(15.18f, 2.8f, 13.7f, 2.43f)
                quadTo(15.18f, 2.06f, 15.55f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val FastForward: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:FastForward", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0xFFFFD43B))
            ) {
                moveTo(12.59f, 6.19f)
                lineTo(12.59f, 17.11f)
                lineTo(19.73f, 11.65f)
                close()
            }
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(4.3f, 4.9f)
                quadTo(4f, 4.9f, 3.7f, 5f)
                quadTo(3.4f, 5.1f, 3f, 5.3f)
                quadTo(2.7f, 5.6f, 2.5f, 5.9f)
                quadTo(2.3f, 6.2f, 2.3f, 6.5f)
                quadTo(2.2f, 6.9f, 2.2f, 12.5f)
                quadTo(2.2f, 18.1f, 2.4f, 18.6f)
                quadTo(2.6f, 19.1f, 3f, 19.5f)
                quadTo(3.4f, 19.9f, 3.9f, 20f)
                quadTo(4.4f, 20.1f, 4.8f, 19.9f)
                quadTo(5.3f, 19.8f, 7f, 18.5f)
                quadTo(8.8f, 17.2f, 9.2f, 17.1f)
                quadTo(9.6f, 17f, 9.9f, 17f)
                quadTo(10.2f, 17.1f, 10.4f, 17.3f)
                quadTo(10.7f, 17.4f, 10.8f, 17.6f)
                quadTo(10.9f, 17.8f, 11.1f, 18.4f)
                quadTo(11.3f, 19f, 11.6f, 19.3f)
                quadTo(11.9f, 19.7f, 12.4f, 19.9f)
                quadTo(12.9f, 20f, 13.4f, 20f)
                lineTo(14.2f, 19.8f)
                quadTo(14.5f, 19.6f, 18f, 16.9f)
                quadTo(21.6f, 14.2f, 21.9f, 13.8f)
                quadTo(22.2f, 13.4f, 22.3f, 13f)
                quadTo(22.4f, 12.7f, 22.4f, 12.4f)
                quadTo(22.4f, 12.1f, 22.3f, 11.8f)
                quadTo(22.2f, 11.4f, 22f, 11.2f)
                quadTo(21.8f, 11f, 17.9f, 8f)
                quadTo(14.1f, 5.1f, 13.6f, 4.9f)
                quadTo(13f, 4.8f, 12.5f, 5f)
                quadTo(12f, 5.2f, 11.6f, 5.5f)
                quadTo(11.3f, 5.9f, 11f, 6.7f)
                quadTo(10.7f, 7.4f, 10.4f, 7.6f)
                quadTo(10.2f, 7.8f, 9.9f, 7.9f)
                quadTo(9.6f, 7.9f, 9.2f, 7.8f)
                quadTo(8.8f, 7.7f, 7.1f, 6.4f)
                quadTo(5.4f, 5.1f, 5f, 5f)
                quadTo(4.6f, 4.9f, 4.3f, 4.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.8f, 4.1f)
                quadTo(3.4f, 4.1f, 3.1f, 4.2f)
                quadTo(2.8f, 4.3f, 2.5f, 4.5f)
                quadTo(2.2f, 4.8f, 2f, 5.1f)
                quadTo(1.8f, 5.4f, 1.7f, 5.7f)
                quadTo(1.6f, 6.1f, 1.6f, 11.7f)
                quadTo(1.6f, 17.3f, 1.8f, 17.8f)
                quadTo(2f, 18.3f, 2.4f, 18.7f)
                quadTo(2.9f, 19.1f, 3.4f, 19.2f)
                quadTo(3.8f, 19.3f, 4.3f, 19.1f)
                quadTo(4.7f, 19f, 6.5f, 17.7f)
                quadTo(8.2f, 16.4f, 8.6f, 16.3f)
                quadTo(9f, 16.2f, 9.3f, 16.2f)
                quadTo(9.6f, 16.3f, 9.9f, 16.5f)
                quadTo(10.1f, 16.6f, 10.2f, 16.8f)
                quadTo(10.4f, 17f, 10.5f, 17.6f)
                quadTo(10.7f, 18.2f, 11f, 18.5f)
                quadTo(11.4f, 18.9f, 11.8f, 19.1f)
                quadTo(12.3f, 19.2f, 12.8f, 19.2f)
                quadTo(13.3f, 19.1f, 13.6f, 19f)
                quadTo(13.9f, 18.8f, 17.5f, 16.1f)
                quadTo(21f, 13.4f, 21.4f, 13f)
                quadTo(21.7f, 12.6f, 21.8f, 12.2f)
                quadTo(21.9f, 11.9f, 21.9f, 11.6f)
                lineTo(21.7f, 11f)
                quadTo(21.6f, 10.6f, 21.5f, 10.4f)
                quadTo(21.3f, 10.2f, 17.4f, 7.2f)
                quadTo(13.5f, 4.3f, 13f, 4.1f)
                quadTo(12.5f, 4f, 12f, 4.2f)
                quadTo(11.4f, 4.4f, 11.1f, 4.7f)
                quadTo(10.7f, 5.1f, 10.4f, 5.9f)
                quadTo(10.1f, 6.6f, 9.9f, 6.8f)
                quadTo(9.6f, 7f, 9.3f, 7.1f)
                quadTo(9f, 7.1f, 8.6f, 7f)
                quadTo(8.2f, 6.9f, 6.5f, 5.6f)
                quadTo(4.8f, 4.3f, 4.4f, 4.2f)
                quadTo(4.1f, 4.1f, 3.8f, 4.1f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(3.77f, 6.19f)
                lineTo(3.77f, 17.11f)
                lineTo(10.91f, 11.65f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(3.77f, 6.19f)
                lineTo(3.77f, 17.11f)
                lineTo(10.91f, 11.65f)
                close()
                moveTo(12.59f, 6.19f)
                lineTo(12.59f, 17.11f)
                lineTo(19.73f, 11.65f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(14.49f, 9.71f)
                lineTo(14.34f, 9.7f)
                lineTo(14.24f, 9.84f)
                lineTo(14.23f, 10.5f)
                moveTo(14.23f, 12.01f)
                lineTo(14.24f, 12.01f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(15.23f, 0.58f)
                quadTo(15.6f, 2.06f, 17.08f, 2.43f)
                quadTo(15.6f, 2.8f, 15.23f, 4.28f)
                quadTo(14.86f, 2.8f, 13.38f, 2.43f)
                quadTo(14.86f, 2.06f, 15.23f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }

    val Rewind: ImageVector by lazy(LazyThreadSafetyMode.NONE) {
        ImageVector.Builder("sticker:Rewind", 24.dp, 24.dp, 24f, 24f).apply {
            path(
                fill = SolidColor(Color(0x381D1530))
            ) {
                moveTo(10.6f, 5.9f)
                quadTo(10.2f, 5.9f, 9.6f, 6.2f)
                quadTo(9f, 6.5f, 6.6f, 8.2f)
                quadTo(4.2f, 9.9f, 3.9f, 10.2f)
                quadTo(3.5f, 10.6f, 3.3f, 11f)
                quadTo(3.1f, 11.4f, 3f, 12f)
                quadTo(2.9f, 12.5f, 3f, 13f)
                quadTo(3.1f, 13.5f, 3.4f, 14f)
                quadTo(3.6f, 14.5f, 3.9f, 14.8f)
                quadTo(4.2f, 15f, 6.6f, 16.7f)
                quadTo(9f, 18.4f, 9.5f, 18.7f)
                quadTo(10.1f, 19f, 10.5f, 19f)
                quadTo(11f, 19.1f, 11.4f, 19f)
                quadTo(11.9f, 18.9f, 12.3f, 18.7f)
                quadTo(12.7f, 18.4f, 13.2f, 18f)
                quadTo(13.7f, 17.5f, 14.1f, 17.4f)
                quadTo(14.4f, 17.3f, 14.8f, 17.4f)
                quadTo(15.1f, 17.5f, 16f, 18f)
                quadTo(16.8f, 18.6f, 17.4f, 18.8f)
                quadTo(17.9f, 19f, 18.6f, 19f)
                quadTo(19.3f, 18.9f, 19.8f, 18.6f)
                quadTo(20.4f, 18.4f, 20.8f, 17.8f)
                quadTo(21.3f, 17.3f, 21.4f, 16.6f)
                quadTo(21.6f, 16f, 21.6f, 12.4f)
                quadTo(21.6f, 8.8f, 21.5f, 8.4f)
                quadTo(21.4f, 7.9f, 21.1f, 7.5f)
                quadTo(20.9f, 7f, 20.6f, 6.8f)
                quadTo(20.3f, 6.5f, 20f, 6.3f)
                quadTo(19.7f, 6.1f, 19.3f, 6f)
                quadTo(18.9f, 5.9f, 18.5f, 5.9f)
                quadTo(18.1f, 5.9f, 17.5f, 6f)
                quadTo(16.9f, 6.2f, 16f, 6.9f)
                quadTo(15f, 7.5f, 14.7f, 7.5f)
                quadTo(14.3f, 7.6f, 14f, 7.5f)
                quadTo(13.7f, 7.4f, 13.2f, 6.9f)
                quadTo(12.7f, 6.5f, 12.4f, 6.3f)
                quadTo(12f, 6.1f, 11.5f, 6f)
                quadTo(11f, 5.9f, 10.6f, 5.9f)
            }
            path(
                fill = SolidColor(Color(0xFFFFFFFF)),
                stroke = SolidColor(Color(0x4C000000)),
                strokeLineWidth = 0.32f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(10f, 5.1f)
                quadTo(9.6f, 5.1f, 9f, 5.4f)
                quadTo(8.4f, 5.7f, 6f, 7.4f)
                quadTo(3.7f, 9.1f, 3.3f, 9.4f)
                quadTo(3f, 9.8f, 2.8f, 10.2f)
                quadTo(2.5f, 10.6f, 2.4f, 11.2f)
                quadTo(2.4f, 11.7f, 2.5f, 12.2f)
                quadTo(2.6f, 12.7f, 2.8f, 13.2f)
                quadTo(3.1f, 13.7f, 3.4f, 14f)
                quadTo(3.7f, 14.2f, 6f, 15.9f)
                quadTo(8.4f, 17.6f, 9f, 17.9f)
                quadTo(9.5f, 18.2f, 10f, 18.2f)
                quadTo(10.4f, 18.3f, 10.9f, 18.2f)
                quadTo(11.4f, 18.1f, 11.8f, 17.9f)
                quadTo(12.2f, 17.6f, 12.7f, 17.2f)
                quadTo(13.2f, 16.7f, 13.5f, 16.6f)
                quadTo(13.8f, 16.5f, 14.2f, 16.6f)
                quadTo(14.6f, 16.7f, 15.4f, 17.2f)
                quadTo(16.3f, 17.8f, 16.8f, 18f)
                quadTo(17.4f, 18.2f, 18f, 18.2f)
                quadTo(18.7f, 18.1f, 19.3f, 17.8f)
                quadTo(19.8f, 17.6f, 20.3f, 17f)
                quadTo(20.7f, 16.5f, 20.9f, 15.8f)
                quadTo(21f, 15.2f, 21f, 11.6f)
                quadTo(21f, 8f, 20.9f, 7.6f)
                quadTo(20.8f, 7.1f, 20.6f, 6.7f)
                quadTo(20.3f, 6.2f, 20f, 6f)
                quadTo(19.8f, 5.7f, 19.4f, 5.5f)
                quadTo(19.1f, 5.3f, 18.7f, 5.2f)
                quadTo(18.3f, 5.1f, 17.9f, 5.1f)
                quadTo(17.5f, 5.1f, 16.9f, 5.2f)
                quadTo(16.3f, 5.4f, 15.4f, 6.1f)
                quadTo(14.5f, 6.7f, 14.1f, 6.7f)
                quadTo(13.8f, 6.8f, 13.4f, 6.7f)
                quadTo(13.1f, 6.6f, 12.7f, 6.1f)
                quadTo(12.2f, 5.7f, 11.8f, 5.5f)
                quadTo(11.4f, 5.3f, 11f, 5.2f)
                quadTo(10.5f, 5.1f, 10f, 5.1f)
            }
            path(
                fill = SolidColor(Color(0xFF5BC6FF)),
                pathFillType = PathFillType.EvenOdd
            ) {
                moveTo(4.95f, 12.5f)
                arcTo(1.05f, 1.05f, 0f, false, true, 4.95f, 10.8f)
                lineTo(9.67f, 7.39f)
                arcTo(1.05f, 1.05f, 0f, false, true, 11.33f, 8.24f)
                lineTo(11.33f, 15.06f)
                arcTo(1.05f, 1.05f, 0f, false, true, 9.67f, 15.91f)
                close()
                moveTo(12.51f, 12.5f)
                arcTo(1.05f, 1.05f, 0f, false, true, 12.51f, 10.8f)
                lineTo(17.23f, 7.39f)
                arcTo(1.05f, 1.05f, 0f, false, true, 18.89f, 8.24f)
                lineTo(18.89f, 15.06f)
                arcTo(1.05f, 1.05f, 0f, false, true, 17.23f, 15.91f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xFF1D1530)),
                strokeLineWidth = 1.5f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(4.95f, 12.5f)
                arcTo(1.05f, 1.05f, 0f, false, true, 4.95f, 10.8f)
                lineTo(9.67f, 7.39f)
                arcTo(1.05f, 1.05f, 0f, false, true, 11.33f, 8.24f)
                lineTo(11.33f, 15.06f)
                arcTo(1.05f, 1.05f, 0f, false, true, 9.67f, 15.91f)
                close()
                moveTo(12.51f, 12.5f)
                arcTo(1.05f, 1.05f, 0f, false, true, 12.51f, 10.8f)
                lineTo(17.23f, 7.39f)
                arcTo(1.05f, 1.05f, 0f, false, true, 18.89f, 8.24f)
                lineTo(18.89f, 15.06f)
                arcTo(1.05f, 1.05f, 0f, false, true, 17.23f, 15.91f)
                close()
            }
            path(
                fill = SolidColor(Color.Transparent),
                stroke = SolidColor(Color(0xEBFFFFFF)),
                strokeLineWidth = 1f,
                strokeLineCap = StrokeCap.Round,
                strokeLineJoin = StrokeJoin.Round
            ) {
                moveTo(9.1f, 9.83f)
                lineTo(7.98f, 10.63f)
                moveTo(6.75f, 11.52f)
                lineTo(6.76f, 11.52f)
            }
            path(
                fill = SolidColor(Color(0xFFFF6FB5))
            ) {
                moveTo(12.03f, 0.58f)
                quadTo(12.4f, 2.06f, 13.88f, 2.43f)
                quadTo(12.4f, 2.8f, 12.03f, 4.28f)
                quadTo(11.66f, 2.8f, 10.18f, 2.43f)
                quadTo(11.66f, 2.06f, 12.03f, 0.58f)
                moveTo(1.79f, 21.05f)
                quadTo(2.06f, 22f, 3.01f, 22.27f)
                quadTo(2.06f, 22.54f, 1.79f, 23.49f)
                quadTo(1.52f, 22.54f, 0.57f, 22.27f)
                quadTo(1.52f, 22f, 1.79f, 21.05f)
            }
        }.build()
    }
}
