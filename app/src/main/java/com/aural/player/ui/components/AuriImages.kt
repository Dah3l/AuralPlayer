// Aurelio «Auri», mascota robot de AuralPlayer, dibujado
// vectorialmente en Compose (Canvas) a partir de las
// referencias de Dahel: cubo teal redondeado, pantalla
// oscura azul marino, ojos de barras ecualizador menta,
// antena fina con punta ámbar, brazos y pies teal oscuro.
// Colores muestreados de sus imágenes: cuerpo #13B8A7,
// oscuro #0E766D, pantalla #0F172A, menta #62EAD6,
// ámbar #F49E0D, vástago #45566A.
//
// Arquitectura por piezas reutilizables: cada pose es una
// combinación de ojos + boca + brazos + antena + accesorio
// (ver AuriParts). Para crear una pose nueva basta añadir
// la variante que falte a su enum, dibujarla en su función
// drawXxx y registrar la combinación en partsFor(); el
// cuerpo base no se toca. Cero red y cero datos: Auri
// vive en el código, sin imágenes embebidas.
package com.aural.player.ui.components

import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/** Poses de Auri para cada momento. */
enum class AuriPose {
    BASE,
    CELEBRATING,
    SAD_CALENDAR,
    CANDLE,
    SLEEPING
}

// ---- Piezas: una pose nueva combina variantes de aquí ----

private enum class AuriEyes {
    EQUALIZER_CALM,   // barras desiguales, mirada tranquila
    EQUALIZER_TALL,   // barras altas, celebrando
    EQUALIZER_EVEN,   // barras parejas, a la luz de la vela
    DROOPY,           // caídos, triste
    CLOSED            // cerrados, dormido
}

private enum class AuriMouth { STRAIGHT, SMILE, SMILE_SOFT, WAVY }

private enum class AuriArms {
    STUBS,            // cortitos a los lados
    UP_CURVED,        // curvos hacia arriba, celebrando
    HOLDING_CALENDAR, // izquierdo largo sobre el calendario
    HOLDING_CANDLE,   // derecho doblado sosteniendo la vela
    LONG              // largos y caídos, dormido
}

private enum class AuriAntenna { STRAIGHT, STRAIGHT_HALO, BENT }

private enum class AuriAccessory {
    NONE, NOTES, CALENDAR, CANDLE, NIGHTCAP_ZZZ
}

private data class AuriParts(
    val eyes: AuriEyes,
    val mouth: AuriMouth,
    val arms: AuriArms,
    val antenna: AuriAntenna,
    val accessory: AuriAccessory
)

private fun partsFor(pose: AuriPose): AuriParts = when (pose) {
    AuriPose.BASE -> AuriParts(
        AuriEyes.EQUALIZER_CALM, AuriMouth.STRAIGHT,
        AuriArms.STUBS, AuriAntenna.STRAIGHT,
        AuriAccessory.NONE
    )
    AuriPose.CELEBRATING -> AuriParts(
        AuriEyes.EQUALIZER_TALL, AuriMouth.SMILE,
        AuriArms.UP_CURVED, AuriAntenna.STRAIGHT,
        AuriAccessory.NOTES
    )
    AuriPose.SAD_CALENDAR -> AuriParts(
        AuriEyes.DROOPY, AuriMouth.WAVY,
        AuriArms.HOLDING_CALENDAR, AuriAntenna.STRAIGHT_HALO,
        AuriAccessory.CALENDAR
    )
    AuriPose.CANDLE -> AuriParts(
        AuriEyes.EQUALIZER_EVEN, AuriMouth.SMILE_SOFT,
        AuriArms.HOLDING_CANDLE, AuriAntenna.STRAIGHT,
        AuriAccessory.CANDLE
    )
    AuriPose.SLEEPING -> AuriParts(
        AuriEyes.CLOSED, AuriMouth.STRAIGHT,
        AuriArms.LONG, AuriAntenna.BENT,
        AuriAccessory.NIGHTCAP_ZZZ
    )
}

// ---- Paleta muestreada de las referencias de Dahel ----

private val AuriBody = Color(0xFF13B8A7)
private val AuriDark = Color(0xFF0E766D)
private val AuriScreen = Color(0xFF0F172A)
private val AuriMint = Color(0xFF62EAD6)
private val AuriAmber = Color(0xFFF49E0D)
private val AuriStem = Color(0xFF45566A)
private val AuriCalendar = Color(0xFFEBDECD)
private val AuriCalendarHead = Color(0xFFE8B57E)
private val AuriCalendarDot = Color(0xFFC3B29C)
private val AuriFlame = Color(0xFFF58A1D)
private val AuriFlameCore = Color(0xFFFFC46B)

/**
 * Auri en pantalla, con flotación suave a tasa de pantalla.
 * La lectura del valor animado va dentro de graphicsLayer
 * para recomponer solo este lienzo, nunca la pantalla. Si
 * el sistema tiene las animaciones apagadas, Auri se queda
 * quieto. El dibujo es vectorial: se ve igual de nítido a
 * 40 dp que en grande.
 */
@Composable
fun AuriImage(
    pose: AuriPose,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Auri",
    float: Boolean = true
) {
    val context = LocalContext.current
    val animationsOn = remember(context) {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) > 0f
        } catch (e: Exception) {
            true
        }
    }
    val density = LocalDensity.current
    val floatPx = with(density) { 3.dp.toPx() }
    val transition = rememberInfiniteTransition(
        label = "auri_float"
    )
    val offsetY by transition.animateFloat(
        initialValue = 0f,
        targetValue = if (float && animationsOn) {
            -floatPx
        } else {
            0f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600),
            repeatMode = RepeatMode.Reverse
        ),
        label = "auri_float_y"
    )
    val described = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
        }
    } else {
        modifier
    }
    Canvas(
        modifier = described.graphicsLayer {
            translationY = offsetY
        }
    ) {
        drawAuri(pose)
    }
}

private val auriBitmapCache = mutableMapOf<AuriPose, Bitmap?>()

/**
 * Bitmap de una pose para el icono grande de las
 * notificaciones, renderizando el mismo vector sobre
 * fondo azul marino (el de su pantalla) para que Auri
 * contraste en claro y en oscuro. Se dibuja una sola vez
 * por pose y queda en caché; nunca sale vacío porque el
 * fondo opaco y el cuerpo se pintan siempre.
 */
fun auriBitmap(pose: AuriPose): Bitmap? =
    synchronized(auriBitmapCache) {
        if (pose in auriBitmapCache) {
            auriBitmapCache[pose]
        } else {
            val px = 384
            val image = ImageBitmap(px, px)
            CanvasDrawScope().draw(
                Density(1f),
                LayoutDirection.Ltr,
                Canvas(image),
                Size(px.toFloat(), px.toFloat())
            ) {
                drawRect(AuriScreen)
                val inset = px * 0.04f
                translate(inset, inset) {
                    scale(
                        (px - inset * 2f) / px,
                        (px - inset * 2f) / px,
                        Offset.Zero
                    ) {
                        drawAuri(pose)
                    }
                }
            }
            val bitmap = image.asAndroidBitmap()
            auriBitmapCache[pose] = bitmap
            bitmap
        }
    }

// ---- Dibujo: espacio de diseño 240x240, escalado al lienzo ----

private fun DrawScope.drawAuri(pose: AuriPose) {
    val parts = partsFor(pose)
    val s = size.minDimension / 240f
    val dx = (size.width - 240f * s) / 2f
    val dy = (size.height - 240f * s) / 2f
    translate(dx, dy) {
        scale(s, s, Offset.Zero) {
            drawAntenna(parts.antenna)
            drawArmsBehind(parts.arms)
            drawBodyBase()
            if (parts.accessory == AuriAccessory.CANDLE) {
                drawCandleGlow()
            }
            drawEyes(parts.eyes)
            drawMouth(parts.mouth)
            drawAccessoryFront(parts)
        }
    }
}

private fun DrawScope.roundRect(
    color: Color, x: Float, y: Float,
    w: Float, h: Float, r: Float
) {
    drawRoundRect(
        color, Offset(x, y), Size(w, h),
        CornerRadius(r, r)
    )
}

private fun DrawScope.strokePath(
    color: Color, width: Float, build: Path.() -> Unit
) {
    drawPath(
        Path().apply(build), color,
        style = Stroke(
            width = width, cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
    )
}

/** Cuerpo base: pies, cubo teal y pantalla oscura. */
private fun DrawScope.drawBodyBase() {
    roundRect(AuriDark, 78f, 198f, 24f, 18f, 7f)
    roundRect(AuriDark, 138f, 198f, 24f, 18f, 7f)
    roundRect(AuriBody, 58f, 90f, 124f, 112f, 32f)
    roundRect(AuriScreen, 73f, 104f, 94f, 64f, 20f)
}

private fun DrawScope.drawAntenna(antenna: AuriAntenna) {
    when (antenna) {
        AuriAntenna.STRAIGHT, AuriAntenna.STRAIGHT_HALO -> {
            if (antenna == AuriAntenna.STRAIGHT_HALO) {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(
                            AuriAmber.copy(alpha = 0.45f),
                            AuriAmber.copy(alpha = 0f)
                        ),
                        center = Offset(120f, 42f),
                        radius = 36f
                    ),
                    radius = 36f,
                    center = Offset(120f, 42f)
                )
            }
            drawLine(
                AuriStem, Offset(120f, 90f),
                Offset(120f, 52f), strokeWidth = 4.5f,
                cap = StrokeCap.Round
            )
            drawCircle(AuriAmber, 10.5f, Offset(120f, 42f))
        }
        AuriAntenna.BENT -> {
            strokePath(AuriStem, 4.5f) {
                moveTo(146f, 92f)
                cubicTo(152f, 72f, 160f, 60f, 170f, 53f)
            }
            drawCircle(AuriAmber, 10.5f, Offset(177f, 48f))
        }
    }
}

/** Brazos que van detrás del cuerpo. */
private fun DrawScope.drawArmsBehind(arms: AuriArms) {
    when (arms) {
        AuriArms.STUBS -> {
            roundRect(AuriDark, 41f, 130f, 17f, 42f, 8.5f)
            roundRect(AuriDark, 182f, 130f, 17f, 42f, 8.5f)
        }
        AuriArms.LONG -> {
            roundRect(AuriDark, 39f, 134f, 19f, 62f, 9.5f)
            roundRect(AuriDark, 182f, 134f, 19f, 62f, 9.5f)
        }
        AuriArms.UP_CURVED -> {
            strokePath(AuriDark, 17f) {
                moveTo(62f, 152f)
                cubicTo(40f, 146f, 30f, 124f, 33f, 100f)
            }
            strokePath(AuriDark, 17f) {
                moveTo(178f, 152f)
                cubicTo(200f, 146f, 210f, 124f, 207f, 100f)
            }
        }
        AuriArms.HOLDING_CALENDAR ->
            roundRect(AuriDark, 182f, 130f, 17f, 42f, 8.5f)
        AuriArms.HOLDING_CANDLE ->
            roundRect(AuriDark, 41f, 130f, 17f, 42f, 8.5f)
    }
}

private fun DrawScope.drawEyes(eyes: AuriEyes) {
    when (eyes) {
        AuriEyes.EQUALIZER_CALM ->
            equalizerEyes(listOf(22f, 34f, 16f))
        AuriEyes.EQUALIZER_TALL ->
            equalizerEyes(listOf(26f, 40f, 30f))
        AuriEyes.EQUALIZER_EVEN ->
            equalizerEyes(listOf(28f, 36f, 28f))
        AuriEyes.DROOPY -> {
            strokePath(AuriMint, 6f) {
                moveTo(83f, 138f)
                cubicTo(87f, 149f, 97f, 151f, 103f, 145f)
            }
            roundRect(AuriMint, 108.5f, 126f, 6.5f, 20f, 3.25f)
            roundRect(AuriMint, 125f, 126f, 6.5f, 20f, 3.25f)
            strokePath(AuriMint, 6f) {
                moveTo(157f, 138f)
                cubicTo(153f, 149f, 143f, 151f, 137f, 145f)
            }
        }
        AuriEyes.CLOSED -> {
            drawArc(
                AuriMint, startAngle = 25f, sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(84f, 128f),
                size = Size(28f, 20f),
                style = Stroke(
                    width = 5.5f, cap = StrokeCap.Round
                )
            )
            drawArc(
                AuriMint, startAngle = 25f, sweepAngle = 130f,
                useCenter = false,
                topLeft = Offset(128f, 128f),
                size = Size(28f, 20f),
                style = Stroke(
                    width = 5.5f, cap = StrokeCap.Round
                )
            )
        }
    }
}

/** Ojos de barras ecualizador: tres por ojo, base común. */
private fun DrawScope.equalizerEyes(heights: List<Float>) {
    for (cx in listOf(99f, 141f)) {
        heights.forEachIndexed { i, h ->
            val off = (i - 1) * 11f
            roundRect(
                AuriMint, cx + off - 3.5f, 148f - h,
                7f, h, 3.5f
            )
        }
    }
}

private fun DrawScope.drawMouth(mouth: AuriMouth) {
    when (mouth) {
        AuriMouth.STRAIGHT -> drawLine(
            AuriMint, Offset(107f, 157f),
            Offset(133f, 157f), strokeWidth = 5f,
            cap = StrokeCap.Round
        )
        AuriMouth.SMILE -> drawArc(
            AuriMint, startAngle = 25f, sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(104f, 138f),
            size = Size(32f, 26f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        AuriMouth.SMILE_SOFT -> drawArc(
            AuriMint, startAngle = 25f, sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(106f, 140f),
            size = Size(28f, 22f),
            style = Stroke(width = 5f, cap = StrokeCap.Round)
        )
        AuriMouth.WAVY -> strokePath(AuriMint, 4.6f) {
            moveTo(106f, 157f)
            cubicTo(110f, 152f, 114f, 152f, 118f, 157f)
            cubicTo(122f, 162f, 126f, 162f, 130f, 157f)
            cubicTo(132f, 154f, 133f, 154f, 134f, 156f)
        }
    }
}

/** Accesorios y brazos que van delante del cuerpo. */
private fun DrawScope.drawAccessoryFront(parts: AuriParts) {
    when (parts.accessory) {
        AuriAccessory.NONE -> Unit
        AuriAccessory.NOTES -> {
            musicNote(30f, 62f, 13f, -18f, double = false)
            musicNote(52f, 34f, 12f, 14f, double = false)
            musicNote(70f, 66f, 14f, 0f, double = true)
            musicNote(196f, 52f, 12f, -14f, double = false)
            musicNote(214f, 30f, 12f, 18f, double = false)
            musicNote(168f, 64f, 13f, 0f, double = true)
        }
        AuriAccessory.CALENDAR -> {
            roundRect(AuriCalendar, 30f, 164f, 58f, 48f, 7f)
            // Banda superior del calendario, esquinas de arriba
            // redondeadas y las de abajo tapadas con el beige.
            roundRect(AuriCalendarHead, 30f, 164f, 58f, 16f, 7f)
            drawRect(
                AuriCalendar, Offset(30f, 174f),
                Size(58f, 6f)
            )
            for (row in 0..2) {
                for (col in 0..3) {
                    val dot = if (row == 1 && col == 2) {
                        AuriAmber
                    } else {
                        AuriCalendarDot
                    }
                    drawCircle(
                        dot, 2.8f,
                        Offset(41f + col * 12f, 188f + row * 8f)
                    )
                }
            }
            // Brazo izquierdo largo, encima del calendario.
            strokePath(AuriDark, 16f) {
                moveTo(60f, 132f)
                cubicTo(44f, 152f, 44f, 172f, 58f, 184f)
            }
        }
        AuriAccessory.CANDLE -> {
            // Brazo derecho doblado que sostiene la vela.
            strokePath(AuriDark, 17f) {
                moveTo(181f, 132f)
                cubicTo(200f, 144f, 201f, 174f, 184f, 185f)
            }
            strokePath(AuriDark, 15f) {
                moveTo(184f, 185f)
                cubicTo(172f, 190f, 162f, 187f, 160f, 179f)
            }
            roundRect(AuriDark, 163f, 163f, 21f, 14f, 4f)
            // Llama en gota, núcleo claro dentro.
            drawPath(
                Path().apply {
                    moveTo(173.5f, 138f)
                    cubicTo(180f, 147f, 182f, 155f, 179f, 161f)
                    cubicTo(176f, 166f, 171f, 166f, 168f, 161f)
                    cubicTo(165f, 155f, 167f, 147f, 173.5f, 138f)
                    close()
                },
                AuriFlame
            )
            drawPath(
                Path().apply {
                    moveTo(173.5f, 149f)
                    cubicTo(177f, 154f, 178f, 158f, 176f, 161f)
                    cubicTo(174f, 164f, 172f, 164f, 170.5f, 161f)
                    cubicTo(169f, 158f, 170f, 154f, 173.5f, 149f)
                    close()
                },
                AuriFlameCore
            )
        }
        AuriAccessory.NIGHTCAP_ZZZ -> {
            // Gorro de dormir: caída a la izquierda con pompón
            // ámbar, cono y banda sobre la esquina del cubo.
            drawPath(
                Path().apply {
                    moveTo(82f, 36f)
                    lineTo(60f, 42f)
                    lineTo(46f, 62f)
                    lineTo(40f, 88f)
                    lineTo(56f, 90f)
                    lineTo(62f, 64f)
                    lineTo(76f, 52f)
                    lineTo(88f, 48f)
                    close()
                },
                AuriDark
            )
            drawPath(
                Path().apply {
                    moveTo(72f, 74f)
                    lineTo(80f, 38f)
                    lineTo(104f, 28f)
                    lineTo(124f, 56f)
                    lineTo(126f, 74f)
                    close()
                },
                AuriDark
            )
            rotate(6f, Offset(96f, 74f)) {
                roundRect(AuriDark, 64f, 64f, 64f, 20f, 9f)
            }
            drawCircle(AuriAmber, 10f, Offset(45f, 96f))
            // Zzz crecientes en teal.
            zed(184f, 82f, 12f)
            zed(198f, 56f, 16f)
            zed(212f, 26f, 20f)
        }
    }
}

/** Resplandor cálido de la vela sobre el lado derecho. */
private fun DrawScope.drawCandleGlow() {
    drawCircle(
        brush = Brush.radialGradient(
            listOf(
                Color(0xFFF59E0B).copy(alpha = 0.42f),
                Color(0xFFF59E0B).copy(alpha = 0f)
            ),
            center = Offset(176f, 154f),
            radius = 82f
        ),
        radius = 82f,
        center = Offset(176f, 154f)
    )
}

/** Nota musical teal: cabeza ovalada, plica y bandera. */
private fun DrawScope.musicNote(
    cx: Float, cy: Float, size: Float,
    degrees: Float, double: Boolean
) {
    rotate(degrees, Offset(cx, cy)) {
        val hw = size * 0.62f
        val hh = size * 0.46f
        drawOval(
            AuriBody,
            Offset(cx - hw, cy + size * 0.55f - hh),
            Size(hw * 2f, hh * 2f)
        )
        drawRect(
            AuriBody,
            Offset(cx + hw - 2.2f, cy - size * 0.95f),
            Size(2.2f, size * 1.55f)
        )
        if (double) {
            val cx2 = cx + size * 0.9f
            drawOval(
                AuriBody,
                Offset(cx2 - hw, cy + size * 0.35f - hh),
                Size(hw * 2f, hh * 2f)
            )
            drawRect(
                AuriBody,
                Offset(cx2 + hw - 2.2f, cy - size * 1.15f),
                Size(2.2f, size * 1.55f)
            )
            drawPath(
                Path().apply {
                    moveTo(cx + hw - 2.2f, cy - size * 0.95f)
                    lineTo(cx2 + hw, cy - size * 1.15f)
                    lineTo(cx2 + hw, cy - size * 0.72f)
                    lineTo(cx + hw - 2.2f, cy - size * 0.52f)
                    close()
                },
                AuriBody
            )
        } else {
            drawPath(
                Path().apply {
                    moveTo(cx + hw - 2.2f, cy - size * 0.95f)
                    lineTo(cx + hw + size * 0.55f, cy - size * 0.62f)
                    lineTo(cx + hw + size * 0.5f, cy - size * 0.3f)
                    lineTo(cx + hw - 2.2f, cy - size * 0.5f)
                    close()
                },
                AuriBody
            )
        }
    }
}

/** Una Z de dormido, trazo teal redondeado. */
private fun DrawScope.zed(x: Float, y: Float, size: Float) {
    strokePath(AuriBody, 4.6f) {
        moveTo(x, y)
        lineTo(x + size, y)
        lineTo(x, y + size)
        lineTo(x + size, y + size)
    }
}
