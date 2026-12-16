// Decoración del tema Doomsday, todo vectorizado por código
// (sin imágenes pegadas): la A de Aural estilo Avengers,
// Mjolnir y el escudo cruzando rápido con rayos, Dr Doom
// asomándose por un costado y el slider de telaraña.
// Mismo patrón que SeasonalDecor: cada motivo se pre-renderiza
// una vez con rememberRenderedBitmap y el movimiento va solo
// en graphicsLayer (GPU), sin redibujo por frame y sin
// consumir toques.
package com.aural.player.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.withTransform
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
private val BoltColor = Color(0xFFBFE8FF)

// ---------------------------------------------------------------------------
// LA A DE AURAL ESTILO AVENGERS (espacio 100x100): A inclinada con la
// barra convertida en flecha, dentro del anillo abierto.
// ---------------------------------------------------------------------------

private fun DrawScope.drawAvengersA(color: Color) {
    // Anillo abierto: arco grueso con huecos donde cruza la A.
    drawArc(
        color = color,
        startAngle = -52f,
        sweepAngle = 300f,
        useCenter = false,
        topLeft = Offset(14f, 14f),
        size = Size(72f, 72f),
        style = Stroke(width = 7f)
    )
    // La A: pata izquierda larga inclinada, pata derecha vertical.
    val a = Path().apply {
        moveTo(66f, 8f)
        lineTo(78f, 8f)
        lineTo(78f, 58f)
        lineTo(86f, 66f)
        lineTo(78f, 74f)
        lineTo(78f, 82f)
        lineTo(66f, 82f)
        lineTo(66f, 70f)
        lineTo(48f, 70f)
        lineTo(38f, 92f)
        lineTo(24f, 92f)
        lineTo(58f, 8f)
        close()
    }
    drawPath(a, color)
    // Hueco triangular de la A (se pinta con el fondo vía
    // recorte visual: triángulo del color del anillo no vale,
    // así que se deja el hueco real dibujando la A en dos
    // piezas encima si hace falta; aquí el hueco se marca con
    // un triángulo transparente imposible en Canvas: se usa
    // el truco de dibujar el hueco con el color de fondo que
    // pasa el llamador en [hole]).
}

private fun DrawScope.drawAvengersA(color: Color, hole: Color) {
    drawAvengersA(color)
    val tri = Path().apply {
        moveTo(66f, 40f)
        lineTo(66f, 62f)
        lineTo(52f, 62f)
        close()
    }
    drawPath(tri, hole)
}

/** A de Aural estilo Avengers para la cabecera del Inicio. */
@Composable
fun DoomsdayALogo(modifier: Modifier = Modifier, color: Color, hole: Color) {
    Canvas(modifier) {
        scale(size.minDimension / 100f, size.minDimension / 100f, pivot = Offset.Zero) {
            drawAvengersA(color, hole)
        }
    }
}

// ---------------------------------------------------------------------------
// MJOLNIR (espacio 120x120): cabeza gris azulada facetada, mango marrón
// con anillas doradas, en diagonal como la referencia.
// ---------------------------------------------------------------------------

private fun DrawScope.drawMjolnirAssembly() {
    rotate(-38f, pivot = Offset(60f, 60f)) {
        // Mango.
        drawRect(Color(0xFF6B4226), Offset(54f, 52f), Size(12f, 52f))
        // Anillas doradas del mango.
        listOf(60f, 74f, 88f).forEach { y ->
            drawRect(Color(0xFFF2B705), Offset(54f, y), Size(12f, 7f))
        }
        // Pomo.
        drawRect(DoomSilverDark, Offset(50f, 102f), Size(20f, 12f))
        // Cabeza facetada.
        val head = Path().apply {
            moveTo(28f, 14f); lineTo(92f, 14f); lineTo(102f, 26f)
            lineTo(102f, 46f); lineTo(92f, 58f); lineTo(28f, 58f)
            lineTo(18f, 46f); lineTo(18f, 26f); close()
        }
        drawPath(head, Color(0xFFA9BCC4))
        val facetL = Path().apply {
            moveTo(28f, 14f); lineTo(44f, 14f); lineTo(44f, 58f)
            lineTo(28f, 58f); lineTo(18f, 46f); lineTo(18f, 26f); close()
        }
        drawPath(facetL, Color(0xFF7E97A3))
        val facetR = Path().apply {
            moveTo(92f, 14f); lineTo(102f, 26f); lineTo(102f, 46f)
            lineTo(92f, 58f); lineTo(78f, 58f); lineTo(78f, 14f); close()
        }
        drawPath(facetR, Color(0xFF8FA9B4))
        // Detalles circulares de la cabeza.
        drawCircle(Color(0xFF7E97A3), 4f, Offset(50f, 50f))
        drawCircle(Color(0xFF7E97A3), 4f, Offset(72f, 50f))
    }
}

// ---------------------------------------------------------------------------
// ESCUDO DEL CAP (espacio 120x120): anillos rojo/blanco/rojo, centro
// azul y estrella blanca de 5 puntas.
// ---------------------------------------------------------------------------

private fun DrawScope.drawShieldAssembly() {
    val c = Offset(60f, 60f)
    drawCircle(Color(0xFFD92323), 56f, c)
    drawCircle(Color.White, 44f, c)
    drawCircle(Color(0xFFD92323), 34f, c)
    drawCircle(Color(0xFF27348B), 25f, c)
    val star = Path().apply {
        for (k in 0 until 10) {
            val ang = (-90f + k * 36f) * 3.1415927f / 180f
            val rad = if (k % 2 == 0) 23f else 9.5f
            val px = 60f + cos(ang) * rad
            val py = 60f + sin(ang) * rad
            if (k == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(star, Color.White)
}

// Rayos que acompañan el cruce (espacio 160x120, motivo centrado).
private fun DrawScope.drawBolts() {
    val bolts = listOf(
        listOf(Offset(6f, 30f), Offset(34f, 44f), Offset(24f, 50f), Offset(48f, 62f)),
        listOf(Offset(154f, 26f), Offset(128f, 42f), Offset(138f, 48f), Offset(114f, 60f)),
        listOf(Offset(16f, 92f), Offset(42f, 80f), Offset(34f, 74f), Offset(56f, 64f)),
        listOf(Offset(146f, 94f), Offset(120f, 82f), Offset(128f, 76f), Offset(106f, 66f))
    )
    bolts.forEach { pts ->
        val p = Path().apply {
            moveTo(pts[0].x, pts[0].y)
            pts.drop(1).forEach { lineTo(it.x, it.y) }
        }
        drawPath(
            p, BoltColor.copy(alpha = 0.9f),
            style = Stroke(width = 3.2f, cap = StrokeCap.Round)
        )
        drawPath(
            p, Color.White,
            style = Stroke(width = 1.4f, cap = StrokeCap.Round)
        )
    }
}

// ---------------------------------------------------------------------------
// DR DOOM (espacio 120x120): capucha verde, máscara de plata con
// remaches, ojos y boca oscuros, broches dorados.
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
// AMBIENTE GLOBAL DOOMSDAY: Mjolnir y el escudo cruzan rápido de lado
// a lado cada cierto tiempo (alternando, con rayos) y Dr Doom se asoma
// por un costado como la calavera de Halloween / carabela navideña.
// Nunca consume toques; todo el movimiento en graphicsLayer.
// ---------------------------------------------------------------------------

@Composable
fun DoomsdayAmbient(modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val u = density.density

    // Motivos pre-renderizados una vez (2x para nitidez).
    val flyPx = (160f * u * 2f).toInt()
    val flyHPx = (120f * u * 2f).toInt()
    val mjolnirBmp = rememberRenderedBitmap(flyPx, flyHPx) {
        scale(flyPx / 160f, flyHPx / 120f, pivot = Offset.Zero) {
            drawBolts()
            scale(0.72f, 0.72f, pivot = Offset(80f, 60f)) {
                // Mjolnir centrado en el lienzo 160x120.
                rotate(0f, pivot = Offset(80f, 60f)) {
                    drawMjolnirAssemblyShifted()
                }
            }
        }
    }
    val shieldBmp = rememberRenderedBitmap(flyPx, flyHPx) {
        scale(flyPx / 160f, flyHPx / 120f, pivot = Offset.Zero) {
            drawBolts()
            scale(0.78f, 0.78f, pivot = Offset(80f, 60f)) {
                drawShieldAssemblyShifted()
            }
        }
    }
    val doomPx = (104f * u * 2f).toInt()
    val doomBmp = rememberRenderedBitmap(doomPx, doomPx) {
        scale(doomPx / 120f, doomPx / 120f, pivot = Offset.Zero) {
            drawDoomAssembly()
        }
    }

    // Cruce rápido: progreso 0..1 con Animatable (snap al acabar,
    // ya fuera de pantalla, sin rebobinar a la vista).
    var flyKind by remember { mutableIntStateOf(0) } // 0 Mjolnir, 1 escudo
    var flyDir by remember { mutableFloatStateOf(1f) }
    var flyY by remember { mutableFloatStateOf(0.3f) }
    val flyAnim = remember { Animatable(0f) }
    var flying by remember { mutableStateOf(false) }

    // Asomo de Doom.
    var doomSide by remember { mutableFloatStateOf(1f) }
    val doomAnim = remember { Animatable(0f) }
    var doomPeeking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        // Primer cruce pronto para que se note el tema.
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
            doomAnim.animateTo(
                1f, tween(650, easing = FastOutSlowInEasing)
            )
            delay(1800L)
            doomAnim.animateTo(
                0f, tween(650, easing = FastOutSlowInEasing)
            )
            doomPeeking = false
            delay(Random.nextLong(40000L, 75001L))
        }
    }

    BoxWithConstraints(modifier) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        if (flying) {
            val p = flyAnim.value
            val startX = if (flyDir > 0f) -170f * u else wPx + 10f * u
            val endX = if (flyDir > 0f) wPx + 10f * u else -170f * u
            Image(
                bitmap = if (flyKind == 0) mjolnirBmp else shieldBmp,
                contentDescription = null,
                modifier = Modifier
                    .size(width = 160.dp, height = 120.dp)
                    .graphicsLayer {
                        translationX = startX + (endX - startX) * p
                        translationY = flyY * hPx +
                            sin(p * 6.283f) * 14f * u
                        rotationZ = if (flyKind == 1) {
                            flyDir * p * 540f
                        } else {
                            flyDir * (p - 0.5f) * 36f
                        }
                        alpha = 0.96f
                    }
            )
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

// Los assemblies viven en 120x120; en el lienzo de cruce 160x120
// se desplazan 20 a la derecha para centrarlos.
private fun DrawScope.drawMjolnirAssemblyShifted() {
    scale(1f, 1f, pivot = Offset.Zero) {
        // Desplazamiento manual: se redibuja con translate del
        // propio DrawScope vía rotate/scale no; se usa el
        // desplazamiento de coordenadas con withTransform.
        withTransform({ translate(20f, 0f) }) {
            drawMjolnirAssembly()
        }
    }
}

private fun DrawScope.drawShieldAssemblyShifted() {
    withTransform({ translate(20f, 0f) }) {
        drawShieldAssembly()
    }
}

// ---------------------------------------------------------------------------
// SLIDER TELARAÑA: hilo fino que crece con la canción, hilitos
// diagonales alrededor y una telaraña pequeña y elegante en la punta.
// ---------------------------------------------------------------------------

private fun DrawScope.drawWebFan(cx: Float, cy: Float, r: Float, color: Color) {
    // Abanico de telaraña: radios + arcos concéntricos.
    val angles = listOf(-70f, -35f, 0f, 35f, 70f)
    angles.forEach { deg ->
        val rad = deg * 3.1415927f / 180f
        drawLine(
            color, Offset(cx, cy),
            Offset(cx + cos(rad) * r, cy + sin(rad) * r),
            strokeWidth = 1.6f, cap = StrokeCap.Round
        )
    }
    listOf(0.45f, 0.72f, 1f).forEach { f ->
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
                    (prev.x + cur.x) / 2f * 0.92f + cx * 0.08f,
                    (prev.y + cur.y) / 2f * 0.92f + cy * 0.08f
                )
                quadraticBezierTo(mid.x, mid.y, cur.x, cur.y)
            }
        }
        drawPath(p, color, style = Stroke(width = 1.3f, cap = StrokeCap.Round))
    }
}

/** Punta del slider: telaraña pequeña con centro plateado. */
@Composable
fun DoomsdayWebThumb(modifier: Modifier = Modifier) {
    Canvas(modifier.size(30.dp)) {
        val cx = size.width * 0.34f
        val cy = size.height / 2f
        drawWebFan(cx, cy, size.minDimension * 0.46f, Color(0xFFE8F2E8))
        drawCircle(DoomSilver, size.minDimension * 0.11f, Offset(cx, cy))
        drawCircle(DoomGreen, size.minDimension * 0.055f, Offset(cx, cy))
    }
}

/**
 * Pista del slider como hilo de telaraña: el hilo activo crece
 * con el progreso, lleva hilitos diagonales alrededor y la
 * telaraña de la punta va en el extremo (el thumb la pinta
 * encima en el mismo sitio).
 */
@Composable
fun DoomsdayWebTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFFE8F2E8),
    inactiveColor: Color = Color(0xFF55665A)
) {
    Canvas(modifier.fillMaxWidth().height(28.dp)) {
        val cy = size.height / 2f
        val f = fraction.coerceIn(0f, 1f)
        val tipX = (size.width * f).coerceIn(0f, size.width)
        // Hilo por recorrer, tenue.
        drawLine(
            inactiveColor.copy(alpha = 0.55f),
            Offset(0f, cy), Offset(size.width, cy),
            strokeWidth = 2f, cap = StrokeCap.Round
        )
        if (tipX > 1f) {
            // Hilo recorrido.
            drawLine(
                activeColor,
                Offset(0f, cy), Offset(tipX, cy),
                strokeWidth = 2.6f, cap = StrokeCap.Round
            )
            // Hilitos alrededor del hilo recorrido.
            val step = 26f
            var x = step * 0.5f
            var up = true
            while (x < tipX - 6f) {
                val dir = if (up) -1f else 1f
                drawLine(
                    activeColor.copy(alpha = 0.75f),
                    Offset(x, cy),
                    Offset(x + 9f, cy + dir * 8f),
                    strokeWidth = 1.3f, cap = StrokeCap.Round
                )
                drawLine(
                    activeColor.copy(alpha = 0.5f),
                    Offset(x + 9f, cy + dir * 8f),
                    Offset(x + 18f, cy),
                    strokeWidth = 1.1f, cap = StrokeCap.Round
                )
                up = !up
                x += step
            }
        }
    }
}
