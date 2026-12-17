// Decoración del tema Doomsday: la A de Avengers idéntica a la
// imagen de Dahel + URAL vectorizado, Mjolnir, el escudo y la
// flecha de Hawkeye de sus imágenes, marcas de Wolverine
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
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.Text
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
// LOGO «AURAL» ESTILO AVENGERS: retícula única para las cinco
// letras — misma altura de caja (64), mismo grosor de trazo (13),
// misma inclinación (0,15) y anchos parejos (46, la L 42) — para
// que se vean simétricas como en la fuente de Dahel. La A lleva
// su anillo abierto y la barra convertida en flecha, fiel a su
// referencia, sin salirse de la retícula.
// ---------------------------------------------------------------------------

private fun DrawScope.poly(pts: List<Offset>, color: Color) {
    val p = Path().apply {
        moveTo(pts[0].x, pts[0].y)
        pts.drop(1).forEach { lineTo(it.x, it.y) }
        close()
    }
    drawPath(p, color)
}

/** Letra en la retícula: [pts] en caja local 0..64 de alto,
 *  [ox] su origen; la inclinación es la misma para todas. */
private fun DrawScope.letter(
    pts: List<Pair<Float, Float>>,
    ox: Float,
    color: Color
) {
    poly(
        pts.map { (x, y) ->
            Offset(ox + x + (64f - y) * 0.15f, y + 18f)
        },
        color
    )
}

private fun DrawScope.drawUralLetters(color: Color, hole: Color) {
    // U: patas de 13 y fondo biselado simétrico.
    letter(
        listOf(
            0f to 0f, 13f to 0f, 13f to 44f, 18f to 51f,
            28f to 51f, 33f to 44f, 33f to 0f, 46f to 0f,
            46f to 46f, 36f to 64f, 10f to 64f, 0f to 46f
        ), 0f, color
    )
    // R: panza de 13 y pata diagonal.
    letter(
        listOf(
            0f to 0f, 33f to 0f, 46f to 10f, 46f to 30f,
            36f to 40f, 46f to 64f, 31f to 64f, 20f to 42f,
            13f to 42f, 13f to 64f, 0f to 64f
        ), 54f, color
    )
    letter(
        listOf(
            13f to 13f, 31f to 13f, 33f to 17f, 33f to 25f,
            30f to 29f, 13f to 29f
        ), 54f, hole
    )
    // A: ápice plano del ancho del trazo y barra de 13.
    letter(
        listOf(
            16f to 0f, 30f to 0f, 46f to 64f, 32f to 64f,
            28f to 48f, 18f to 48f, 14f to 64f, 0f to 64f
        ), 108f, color
    )
    letter(
        listOf(23f to 20f, 28f to 35f, 18f to 35f), 108f, hole
    )
    // L: pata de 13 y pie biselado.
    letter(
        listOf(
            0f to 0f, 13f to 0f, 13f to 51f, 42f to 51f,
            35f to 64f, 0f to 64f
        ), 162f, color
    )
}

/** Logo «Aural» de Doomsday: la A idéntica a la imagen de
 *  Dahel (su archivo, recortada y teñida con el color del
 *  tema; fuente distinta a propósito, eso le da lo especial)
 *  y URAL vectorizado encima/solapado a su derecha. */
@Composable
fun DoomsdayWordmark(modifier: Modifier = Modifier, color: Color, hole: Color) {
    val aBitmap = remember { doomsdayAvengersABitmap() }
    BoxWithConstraints(modifier) {
        val h = maxHeight
        val aWidth = h * 223f / 256f
        if (aBitmap != null) {
            Image(
                bitmap = aBitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(width = aWidth, height = h)
                    .align(Alignment.CenterStart),
                colorFilter = ColorFilter.tint(color)
            )
        }
        Canvas(
            Modifier
                .fillMaxSize()
                .padding(start = aWidth * 0.80f)
        ) {
            // URAL ocupa x 0..214, y 18..82 en su espacio.
            val s = minOf(size.width / 214f, size.height / 64f)
            translate(
                left = (size.width - 214f * s) / 2f,
                top = (size.height - 64f * s) / 2f - 18f * s
            ) {
                scale(s, s, pivot = Offset.Zero) {
                    drawUralLetters(color, hole)
                }
            }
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
    val arrowBmp = remember { doomsdayArrowBitmap() }
    val doomPx = (104f * u * 2f).toInt()
    val doomBmp = rememberRenderedBitmap(doomPx, doomPx) {
        scale(doomPx / 120f, doomPx / 120f, pivot = Offset.Zero) {
            drawDoomAssembly()
        }
    }

    var flyKind by remember { mutableIntStateOf(0) } // 0 Mjolnir, 1 escudo, 2 flecha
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
            flyKind = turn % 3
            turn++
            flyDir = if (Random.nextBoolean()) 1f else -1f
            flyY = 0.16f + Random.nextFloat() * 0.5f
            flying = true
            flyAnim.snapTo(0f)
            flyAnim.animateTo(
                1f,
                tween(
                    if (flyKind == 2) 620 else 850,
                    easing = LinearEasing
                )
            )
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
            val flyW = when (flyKind) {
                0 -> 176f
                2 -> 240f
                else -> 104f
            }
            val startX = if (flyDir > 0f) -(flyW + 16f) * u else wPx + 16f * u
            val endX = if (flyDir > 0f) wPx + 16f * u else -(flyW + 16f) * u
            Box(
                Modifier
                    .size(
                        width = flyW.dp,
                        height = when (flyKind) {
                            0 -> 120.dp
                            2 -> 30.dp
                            else -> 104.dp
                        }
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
                val bmp = when (flyKind) {
                    0 -> mjolnirBmp
                    2 -> arrowBmp
                    else -> shieldBmp
                }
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
                                if (flyKind != 1) scaleX = -flyDir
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
// MARCAS DE WOLVERINE: la imagen de Dahel tal cual (grupos de
// tres zarpazos), pequeña y repartida por el Now Playing como
// si Wolverine hubiera estado desgarrando. Va detrás del
// contenido, sin estorbar texto ni controles ni consumir
// toques.
// ---------------------------------------------------------------------------

@Composable
fun WolverineClawMarks(modifier: Modifier = Modifier) {
    val bitmap = remember { doomsdayClawsBitmap() } ?: return
    // x, y (fracción), tamaño dp, giro, alfa.
    val marks = listOf(
        floatArrayOf(0.80f, 0.05f, 88f, -12f, 0.50f),
        floatArrayOf(-0.07f, 0.32f, 74f, 18f, 0.42f),
        floatArrayOf(0.86f, 0.50f, 80f, 8f, 0.46f),
        floatArrayOf(0.01f, 0.70f, 70f, -20f, 0.40f),
        floatArrayOf(0.64f, 0.88f, 76f, 14f, 0.36f)
    )
    BoxWithConstraints(modifier) {
        val wPx = constraints.maxWidth.toFloat()
        val hPx = constraints.maxHeight.toFloat()
        marks.forEach { m ->
            Image(
                bitmap = bitmap,
                contentDescription = null,
                modifier = Modifier
                    .size(m[2].dp)
                    .align(Alignment.TopStart)
                    .graphicsLayer {
                        translationX = m[0] * wPx
                        translationY = m[1] * hPx
                        rotationZ = m[3]
                        alpha = m[4]
                    }
            )
        }
    }
}

/** Icono de Party en Doomsday: el logo de los 4 Fantásticos
 *  de la imagen de Dahel (fondo negro recortado por
 *  inundación; el 4 y el anillo interiores intactos), en vez
 *  del icono de personas. Decodificado una vez. */
@Composable
fun DoomsdayFantasticFourIcon(
    modifier: Modifier = Modifier,
    alpha: Float = 1f
) {
    val bitmap = remember { doomsdayFantasticFourBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = "Aural Party",
            modifier = modifier.size(26.dp),
            alpha = alpha
        )
    }
}

/** Punta del slider en Halloween: calabaza. */
@Composable
fun HalloweenPumpkinThumb(modifier: Modifier = Modifier) {
    Box(modifier.size(30.dp), contentAlignment = Alignment.Center) {
        Text(text = "🎃", fontSize = 24.sp)
    }
}

// ---------------------------------------------------------------------------
// SLIDER TELARAÑA: banda del mismo ancho que la barra normal
// del tema por defecto (8 dp), hilo principal que crece con la
// canción e hilos secundarios de periodo constante pero no
// simétricos (caídas y aperturas irregulares, como una
// telaraña real). La punta lleva el icono Spider-Man de Dahel.
// ---------------------------------------------------------------------------

/** Punta del slider: el icono Spider-Man de la imagen de Dahel
 *  (fondo recortado, ojos intactos), decodificado una vez. */
@Composable
fun DoomsdaySpideyThumb(modifier: Modifier = Modifier) {
    val bitmap = remember { doomsdaySpideyBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            modifier = modifier.size(34.dp)
        )
    } else {
        Canvas(modifier.size(34.dp)) {
            drawCircle(
                Color(0xFFC8102E), size.minDimension * 0.42f,
                Offset(size.width / 2f, size.height / 2f)
            )
        }
    }
}

// Irregularidad fija de la telaraña: mismo periodo, pero cada
// tramo cae y se abre distinto, como hilos reales. La caída va
// como fracción de la media banda para no salirse de los 8 dp.
private val WebSag = floatArrayOf(
    0.72f, 0.95f, 0.58f, 0.88f, 0.66f, 1f, 0.6f, 0.82f
)
private val WebSpread = floatArrayOf(
    1f, 0.72f, 1.18f, 0.84f, 1.1f, 0.76f, 1.22f, 0.9f
)

private fun DrawScope.drawWebBand(
    fromX: Float,
    toX: Float,
    cy: Float,
    maxOffset: Float,
    period: Float,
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
    var x = fromX
    var i = 0
    while (x < toX - 4f) {
        val nx = minOf(x + period, toX)
        val sag = WebSag[i % WebSag.size] * maxOffset
        val spread = WebSpread[i % WebSpread.size]
        val dir = if (i % 2 == 0) -1f else 1f
        val midX = (x + nx) / 2f
        // Arco exterior que cuelga (el control va al doble para
        // que la curva llegue a la caída pedida).
        val arc = Path().apply {
            moveTo(x, cy)
            quadraticBezierTo(
                midX,
                cy + dir * sag * 2f * spread.coerceAtMost(1f),
                nx, cy
            )
        }
        drawPath(
            arc, color.copy(alpha = 0.85f),
            style = Stroke(
                width = mainWidth * 0.45f, cap = StrokeCap.Round
            )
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
            arc2, color.copy(alpha = 0.6f),
            style = Stroke(
                width = mainWidth * 0.34f, cap = StrokeCap.Round
            )
        )
        // Radio diagonal asimétrico hacia el arco, sin salirse
        // de la banda.
        val radioY = (cy + dir * sag * spread)
            .coerceIn(cy - maxOffset, cy + maxOffset)
        drawLine(
            color.copy(alpha = 0.7f),
            Offset(midX, cy),
            Offset(midX + (spread - 1f) * period * 0.5f, radioY),
            strokeWidth = mainWidth * 0.36f, cap = StrokeCap.Round
        )
        x = nx
        i++
    }
}

/**
 * Pista como telaraña que crece con la canción, en una banda
 * de 8 dp: el mismo ancho que la barra normal del tema por
 * defecto. Solo vive en el reproductor grande; el
 * mini-reproductor queda normal como en los demás temas.
 */
@Composable
fun DoomsdayWebTrack(
    fraction: Float,
    modifier: Modifier = Modifier,
    activeColor: Color = Color(0xFFE8F2E8),
    inactiveColor: Color = Color(0xFF647446)
) {
    Canvas(modifier.fillMaxWidth().height(8.dp)) {
        val cy = size.height / 2f
        val f = fraction.coerceIn(0f, 1f)
        val tipX = (size.width * f).coerceIn(0f, size.width)
        val mainWidth = size.height * 0.26f
        val maxOffset = (size.height - mainWidth) / 2f
        val period = 14.dp.toPx()
        // Banda por recorrer, en Dingley de la paleta.
        drawWebBand(
            tipX, size.width, cy, maxOffset, period,
            inactiveColor.copy(alpha = 0.75f), mainWidth * 0.8f
        )
        // Banda recorrida, hilo claro como telaraña de verdad.
        drawWebBand(
            0f, tipX, cy, maxOffset, period,
            activeColor, mainWidth
        )
    }
}
