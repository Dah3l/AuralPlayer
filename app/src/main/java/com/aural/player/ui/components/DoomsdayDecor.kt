// Decoración del tema Doomsday: logo «Aural» estilo Avengers
// vectorizado, Mjolnir y el escudo de las imágenes de Dahel
// cruzando rápido (Mjolnir horizontal con rayos animados
// pegados a la cabeza, escudo girando), Dr Doom vectorial
// asomándose por un costado y el slider de telaraña.
// Mismo patrón que SeasonalDecor: motivos pre-renderizados o
// decodificados una vez y movimiento solo en graphicsLayer
// (GPU), sin redibujo por frame y sin consumir toques.
package com.aural.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random
import kotlinx.coroutines.delay

private val DoomSilver = Color(0xFFC7CDD1)
private val DoomSilverDark = Color(0xFF7E8B91)
private val DoomGreen = Color(0xFF2F5D3A)
private val DoomGreenDark = Color(0xFF17301F)
private val DoomGold = Color(0xFFD9B45B)
private val BoltColor = Color(0xFF9FE8FF)

// ---------------------------------------------------------------------------
// LOGO «AURAL» ESTILO AVENGERS (espacio 320x100): la A con anillo
// abierto y flecha como la referencia de Dahel, y URAL en letras
// bloque inclinadas del mismo estilo, en el color del tema.
// ---------------------------------------------------------------------------

private fun DrawScope.poly(pts: List<Offset>, color: Color) {
    val p = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(p, color)
}

private fun DrawScope.letter(
    pts: List<Pair<Float, Float>>,
    ox: Float,
    color: Color
) {
    // Inclinación estilo Avengers: arriba desplazado a la derecha.
    poly(
        pts.map { (x, y) -> Offset(ox + x + (89f - y) * 0.16f, y + 11f) },
        color
    )
}

private fun DrawScope.drawAuralWordmark(color: Color, hole: Color) {
    // Anillo abierto de la A.
    drawArc(
        color = color,
        startAngle = -58f,
        sweepAngle = 296f,
        useCenter = false,
        topLeft = Offset(8f, 14f),
        size = Size(72f, 72f),
        style = Stroke(width = 7f)
    )
    // La A: pata izquierda larga inclinada, derecha vertical y
    // barra convertida en flecha hacia la derecha.
    poly(
        listOf(
            Offset(52f, 4f), Offset(66f, 4f), Offset(66f, 52f),
            Offset(76f, 62f), Offset(66f, 72f), Offset(66f, 84f),
            Offset(52f, 84f), Offset(52f, 70f), Offset(34f, 70f),
            Offset(22f, 96f), Offset(6f, 96f), Offset(40f, 4f)
        ),
        color
    )
    poly(
        listOf(Offset(52f, 36f), Offset(52f, 60f), Offset(38f, 60f)),
        hole
    )
    // URAL bloque inclinado.
    letter(
        listOf(
            0f to 0f, 14f to 0f, 14f to 52f, 17f to 64f, 29f to 64f,
            32f to 52f, 32f to 0f, 46f to 0f, 46f to 56f, 37f to 78f,
            9f to 78f, 0f to 56f
        ), 92f, color
    )
    letter(
        listOf(
            0f to 0f, 34f to 0f, 46f to 11f, 46f to 34f, 35f to 46f,
            47f to 78f, 30f to 78f, 20f to 48f, 14f to 48f, 14f to 78f,
            0f to 78f
        ), 148f, color
    )
    letter(
        listOf(
            14f to 13f, 31f to 13f, 33f to 20f, 33f to 33f, 14f to 33f
        ), 148f, hole
    )
    letter(
        listOf(
            17f to 0f, 31f to 0f, 47f to 78f, 32f to 78f, 28f to 57f,
            15f to 57f, 10f to 78f, -4f to 78f
        ), 204f, color
    )
    letter(
        listOf(21f to 30f, 26f to 46f, 16f to 46f), 204f, hole
    )
    letter(
        listOf(
            0f to 0f, 15f to 0f, 15f to 62f, 45f to 62f, 38f to 78f,
            0f to 78f
        ), 260f, color
    )
}

/** Logo «Aural» estilo Avengers para la cabecera del Inicio. */
@Composable
fun DoomsdayWordmark(modifier: Modifier = Modifier, color: Color, hole: Color) {
    Canvas(modifier) {
        val s = minOf(size.width / 320f, size.height / 100f)
        scale(s, s, pivot = Offset.Zero) {
            drawAuralWordmark(color, hole)
        }
    }
}

// ---------------------------------------------------------------------------
// DR DOOM (espacio 120x120): capucha verde, máscara de plata con
// remaches, ojos y boca oscuros, broches dorados. Tal cual quedó
// en la APK, a petición de Dahel.
// ---------------------------------------------------------------------------

private fun DrawScope.drawDoomAssembly() {
    // Capucha.
    val hood = Path().apply {
        moveTo(60f, 6f)
        cubicTo(92f, 6f, 106f, 34f, 104f, 68f)
        cubicTo(103f, 92f, 92f, 104f, 60f, 104f)
        cubicTo(28f, 104f, 17f, 92f, 16f, 68f)
        cubicTo(14f, 34f, 28f, 6f, 60f, 6f)
        close()
    }
    drawPath(hood, DoomGreen)
    // Interior oscuro de la capucha.
    val inner = Path().apply {
        moveTo(60f, 16f)
        cubicTo(86f, 16f, 96f, 38f, 94f, 66f)
        cubicTo(93f, 88f, 84f, 96f, 60f, 96f)
        cubicTo(36f, 96f, 27f, 88f, 26f, 66f)
        cubicTo(24f, 38f, 34f, 16f, 60f, 16f)
        close()
    }
    drawPath(inner, DoomGreenDark)
    // Máscara de plata.
    val mask = Path().apply {
        moveTo(38f, 34f)
        cubicTo(44f, 24f, 76f, 24f, 82f, 34f)
        lineTo(84f, 62f)
        cubicTo(82f, 84f, 72f, 96f, 60f, 96f)
        cubicTo(48f, 96f, 38f, 84f, 36f, 62f)
        close()
    }
    drawPath(mask, DoomSilver)
    // Placa de la frente y cejas marcadas.
    drawRect(DoomSilverDark, Offset(48f, 28f), Size(24f, 5f))
    val browL = Path().apply {
        moveTo(38f, 44f); lineTo(56f, 40f); lineTo(56f, 48f); lineTo(40f, 52f); close()
    }
    val browR = Path().apply {
        moveTo(82f, 44f); lineTo(64f, 40f); lineTo(64f, 48f); lineTo(80f, 52f); close()
    }
    drawPath(browL, Color(0xFF9AA6AB))
    drawPath(browR, Color(0xFF9AA6AB))
    // Ojos oscuros.
    drawRect(Color(0xFF14181A), Offset(42f, 50f), Size(12f, 6f))
    drawRect(Color(0xFF14181A), Offset(66f, 50f), Size(12f, 6f))
    // Nariz.
    val nose = Path().apply {
        moveTo(60f, 52f); lineTo(66f, 68f); lineTo(54f, 68f); close()
    }
    drawPath(nose, Color(0xFF9AA6AB))
    drawRect(Color(0xFF14181A), Offset(55f, 66f), Size(10f, 4f))
    // Boca rejilla.
    drawRect(Color(0xFF14181A), Offset(48f, 78f), Size(24f, 9f))
    listOf(53f, 58f, 63f, 68f).forEach { x ->
        drawRect(DoomSilverDark, Offset(x, 78f), Size(2f, 9f))
    }
    // Remaches.
    listOf(
        Offset(40f, 58f), Offset(40f, 68f), Offset(80f, 58f),
        Offset(80f, 68f), Offset(46f, 90f), Offset(74f, 90f)
    ).forEach { drawCircle(DoomSilverDark, 1.8f, it) }
    // Broches dorados y cordón.
    drawLine(
        Color(0xFF8A6D2F), Offset(34f, 106f), Offset(86f, 106f),
        strokeWidth = 3f, cap = StrokeCap.Round
    )
    drawCircle(DoomGold, 9f, Offset(32f, 106f))
    drawCircle(DoomGold, 9f, Offset(88f, 106f))
    drawCircle(Color(0xFFF5D67A), 4f, Offset(29f, 103f))
    drawCircle(Color(0xFFF5D67A), 4f, Offset(85f, 103f))
}

// ---------------------------------------------------------------------------
// AMBIENTE GLOBAL DOOMSDAY: Mjolnir y el escudo de las imágenes de
// Dahel cruzan rápido de lado a lado cada cierto tiempo
// (alternando). Mjolnir va horizontal, cabeza delante, con rayos
// animados pequeños pegados a la cabeza; el escudo gira. Dr Doom
// se asoma por un costado como la calavera de Halloween.
// Nunca consume toques; movimiento en graphicsLayer y los rayos
// en un Canvas estrecho que solo se redibuja durante el cruce.
// ---------------------------------------------------------------------------

/** Rayos pequeños y cambiantes pegados a la cabeza del Mjolnir. */
@Composable
private fun HeadBolts(headOnRight: Boolean, modifier: Modifier = Modifier) {
    var seed by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(90L)
            seed++
        }
    }
    Canvas(modifier) {
        val rnd = Random(seed * 7919 + 13)
        val hx = if (headOnRight) size.width * 0.86f else size.width * 0.14f
        val hy = size.height * 0.5f
        val reach = size.minDimension * 0.34f
        repeat(5) {
            val ang = rnd.nextFloat() * 6.283f
            var x = hx + cos(ang) * reach * 0.25f
            var y = hy + sin(ang) * reach * 0.45f
            val p = Path().apply { moveTo(x, y) }
            repeat(3) {
                x += cos(ang) * reach * 0.28f +
                    (rnd.nextFloat() - 0.5f) * reach * 0.35f
                y += sin(ang) * reach * 0.28f +
                    (rnd.nextFloat() - 0.5f) * reach * 0.35f
                p.lineTo(x, y)
            }
            drawPath(
                p, BoltColor.copy(alpha = 0.85f),
                style = Stroke(width = 3.4f, cap = StrokeCap.Round)
            )
            drawPath(
                p, Color.White,
                style = Stroke(width = 1.5f, cap = StrokeCap.Round)
            )
        }
    }
}

@Composable
fun DoomsdayAmbient(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val u = density.density

    // Imágenes de Dahel decodificadas una vez; Doom pre-renderizado.
    val mjolnirBmp = remember { doomsdayMjolnirBitmap() }
    val shieldBmp = remember { doomsdayShieldBitmap() }
    val doomPx = (104f * u * 2f).toInt()
    val doomBmp = rememberRenderedBitmap(doomPx, doomPx) {
        scale(doomPx / 120f, doomPx / 120f, pivot = Offset.Zero) {
            drawDoomAssembly()
        }
    }

    var flyKind by remember { mutableIntStateOf(0) } // 0 Mjolnir, 1 escudo
    var flyDir by remember { mutableFloatStateOf(1f) }
    var flyY by remember { mutableFloatStateOf(0.3f) }
    val flyAnim = remember { Animatable(0f) }
    var flying by remember { mutableStateOf(false) }

    var doomSide by remember { mutableFloatStateOf(1f) }
    val doomAnim = remember { Animatable(0f) }
    var doomPeeking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        delay(4000L)
        var turn = 0
        while (true) {
            flyKind = turn % 2
            turn++
            flyDir = if (Random.nextBoolean()) 1f else -1f
            flyY = 0.16f + Random.nextFloat() * 0.5f
            flying = true
            flyAnim.snapTo(0f)
            flyAnim.animateTo(1f, tween(850, easing = LinearEasing))
            flying = false
            delay(Random.nextLong(16000L, 30001L))
        }
    }
    LaunchedEffect(Unit) {
        delay(22000L)
        while (true) {
            doomSide = if (Random.nextBoolean()) -1f else 1f
            doomPeeking = true
            doomAnim.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
            delay(1800L)
            doomAnim.animateTo(0f, tween(650, easing = FastOutSlowInEasing))
            doomPeeking = false
            delay(Random.nextLong(40000L, 75001L))
        }
    }

    BoxWithConstraints(modifier) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        if (flying) {
            val p = flyAnim.value
            val flyW = if (flyKind == 0) 176f else 104f
            val startX = if (flyDir > 0f) -(flyW + 16f) * u else wPx + 16f * u
            val endX = if (flyDir > 0f) wPx + 16f * u else -(flyW + 16f) * u
            Box(
                Modifier
                    .size(
                        width = flyW.dp,
                        height = if (flyKind == 0) 120.dp else 104.dp
                    )
                    .graphicsLayer {
                        translationX = startX + (endX - startX) * p
                        translationY = flyY * hPx +
                            sin(p * 6.283f) * 12f * u
                        rotationZ = if (flyKind == 1) {
                            flyDir * p * 720f
                        } else {
                            flyDir * (p - 0.5f) * 10f
                        }
                        alpha = 0.97f
                    }
            ) {
                val bmp = if (flyKind == 0) mjolnirBmp else shieldBmp
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                // Mjolnir: la imagen trae la cabeza a
                                // la izquierda; al cruzar hacia la
                                // derecha se voltea para que la
                                // cabeza vaya delante, horizontal
                                // como cuando Thor lo llama.
                                if (flyKind == 0) scaleX = -flyDir
                            }
                    )
                }
                if (flyKind == 0) {
                    HeadBolts(
                        headOnRight = flyDir > 0f,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
        if (doomPeeking || doomAnim.value > 0.01f) {
            val dispPx = 104f * u
            Image(
                bitmap = doomBmp,
                contentDescription = null,
                modifier = Modifier
                    .size(104.dp)
                    .align(
                        if (doomSide < 0f) Alignment.CenterStart
                        else Alignment.CenterEnd
                    )
                    .graphicsLayer {
                        translationX = doomSide * dispPx *
                            (1f - 0.62f * doomAnim.value)
                        rotationZ = -doomSide * 6f * doomAnim.value
                        alpha = doomAnim.value
                    }
            )
        }
    }
}

// ---------------------------------------------------------------------------
// SLIDER TELARAÑA: banda más ancha, hilo principal que crece con
// la canción, hilos secundarios con periodo constante pero no
// simétricos (anchuras y caídas irregulares, como una telaraña
// real) y telaraña pequeña y elegante en la punta.
// ---------------------------------------------------------------------------

private fun DrawScope.drawWebFan(cx: Float, cy: Float, r: Float, color: Color) {
    val angles = listOf(-72f, -38f, -8f, 24f, 52f, 78f)
    angles.forEach { deg ->
        val rad = deg * 3.1415927f / 180f
        drawLine(
            color, Offset(cx, cy),
            Offset(cx + cos(rad) * r, cy + sin(rad) * r),
            strokeWidth = 1.8f, cap = StrokeCap.Round
        )
    }
    listOf(0.42f, 0.7f, 1f).forEach { f ->
        val pts = angles.map { deg ->
            val rad = deg * 3.1415927f / 180f
            Offset(cx + cos(rad) * r * f, cy + sin(rad) * r * f)
        }
        val p = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            for (i in 1 until pts.size) {
                val prev = pts[i - 1]
                val cur = pts[i]
                val mid = Offset(
                    (prev.x + cur.x) / 2f * 0.9f + cx * 0.1f,
                    (prev.y + cur.y) / 2f * 0.9f + cy * 0.1f
                )
                quadraticBezierTo(mid.x, mid.y, cur.x, cur.y)
            }
        }
        drawPath(p, color, style = Stroke(width = 1.5f, cap = StrokeCap.Round))
    }
}

/** Punta del slider: telaraña pequeña con centro plateado. */
@Composable
fun DoomsdayWebThumb(modifier: Modifier = Modifier) {
    Canvas(modifier.size(34.dp)) {
        val cx = size.width * 0.32f
        val cy = size.height / 2f
        drawWebFan(cx, cy, size.minDimension * 0.48f, Color(0xFFE8F2E8))
        drawCircle(DoomSilver, size.minDimension * 0.11f, Offset(cx, cy))
        drawCircle(DoomGreen, size.minDimension * 0.055f, Offset(cx, cy))
    }
}

// Irregularidad fija de la telaraña: mismo periodo, pero cada
// tramo cae y se abre distinto, como hilos reales.
private val WebSag = floatArrayOf(9f, 13f, 7f, 12f, 8f, 14f, 7f, 11f)
private val WebSpread = floatArrayOf(1f, 0.72f, 1.18f, 0.84f, 1.1f, 0.76f, 1.22f, 0.9f)

private fun DrawScope.drawWebBand(
    fromX: Float,
    toX: Float,
    cy: Float,
    amp: Float,
    color: Color,
    mainWidth: Float
) {
    if (toX <= fromX + 1f) return
    // Hilo principal.
    drawLine(
        color, Offset(fromX, cy), Offset(toX, cy),
        strokeWidth = mainWidth, cap = StrokeCap.Round
    )
    // Tramos de periodo constante con caída irregular: arcos que
    // cuelgan alternando arriba/abajo y radios hacia el centro.
    val period = 34f
    var x = fromX
    var i = 0
    while (x < toX - 4f) {
        val nx = minOf(x + period, toX)
        val sag = WebSag[i % WebSag.size] * amp
        val spread = WebSpread[i % WebSpread.size]
        val dir = if (i % 2 == 0) -1f else 1f
        val midX = (x + nx) / 2f
        // Arco exterior que cuelga.
        val arc = Path().apply {
            moveTo(x, cy)
            quadraticBezierTo(midX, cy + dir * sag * 2f * spread, nx, cy)
        }
        drawPath(
            arc, color.copy(alpha = 0.8f),
            style = Stroke(width = mainWidth * 0.45f, cap = StrokeCap.Round)
        )
        // Arco interior, más pegado al hilo.
        val arc2 = Path().apply {
            moveTo(x + period * 0.18f, cy)
            quadraticBezierTo(
                midX, cy + dir * sag * 1.05f,
                nx - period * 0.18f, cy
            )
        }
        drawPath(
            arc2, color.copy(alpha = 0.55f),
            style = Stroke(width = mainWidth * 0.34f, cap = StrokeCap.Round)
        )
        // Radio diagonal asimétrico hacia el arco.
        drawLine(
            color.copy(alpha = 0.65f),
            Offset(midX, cy),
            Offset(midX + (spread - 1f) * 16f, cy + dir * sag * spread),
            strokeWidth = mainWidth * 0.36f, cap = StrokeCap.Round
        )
        x = nx
        i++
    }
}

/**
 * Pista como telaraña que crece con la canción. En [mini] (mini
 * reproductor) la banda es compacta pero visible a todo el
 * ancho: lo no recorrido también lleva hilos tenues y la punta
 * lleva su telaraña, para que se adopte de verdad.
 */
@Composable
fun DoomsdayWebTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFFE8F2E8),
    inactiveColor: Color = Color(0xFF7A8F7E),
    mini: Boolean = false
) {
    Canvas(
        modifier.fillMaxWidth().height(if (mini) 24.dp else 36.dp)
    ) {
        val cy = size.height / 2f
        val f = fraction.coerceIn(0f, 1f)
        val tipX = (size.width * f).coerceIn(0f, size.width)
        val amp = if (mini) 0.62f else 1f
        // Banda por recorrer.
        drawWebBand(
            tipX, size.width, cy, amp,
            inactiveColor.copy(alpha = if (mini) 0.75f else 0.5f),
            if (mini) 2.6f else 3f
        )
        // Banda recorrida, más ancha y luminosa.
        drawWebBand(
            0f, tipX, cy, amp, activeColor,
            if (mini) 3.6f else 4.6f
        )
        if (mini && tipX > 2f) {
            drawWebFan(
                tipX, cy, size.height * 0.46f, activeColor
            )
            drawCircle(DoomSilver, 3.2f, Offset(tipX, cy))
        }
    }
}
