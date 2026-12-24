// Carta de Auri Noel (evento de Navidad, orden de Dahel
// 2026-12-23): sobre kraft dibujado propio que se abre con
// animación y deja salir una postal navideña compartible.
// Estilo recreado en Compose/Canvas desde las referencias
// de Dahel, sin copiar assets ni marcas de agua. Entrada
// solo en Inicio del 20 al 26 de diciembre (debug siempre,
// para probar); una vez abierta no acosa: queda la tarjeta
// discreta en Inicio durante la temporada y nada más.
// Aurelio no entra en Now Playing/miniplayer/Dynamic ni en
// Radio/Party en sesión.
package com.aural.player.ui.components

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.aural.player.BuildConfig
import com.aural.player.R
import com.aural.player.data.greetingDisplayName
import com.aural.player.shared.LucideIcons
import com.aural.player.ui.screens.captureCard
import com.aural.player.ui.screens.shareCardImage
import kotlinx.coroutines.launch
import com.aural.player.shared.AuralIcon

private val NoelPhrases = listOf(
    "Gracias por dejarme cuidar tu música este año. Sin ti, solo sería un robot con auriculares.",
    "Gracias por volver, incluso en los días de apagón. Tu música guardada y yo te esperamos siempre.",
    "Gracias por escuchar sin prisa. Aquí nadie te regaña si un día no vienes.",
    "Gracias por hacer de Aural tu casa. Yo solo pongo la antena, tú pones las canciones.",
    "Gracias por cada racha, cada descarga y cada «una más y me duermo».",
    "Gracias por confiar en un robotito cubano. Prometo seguir sin ruido.",
    "Gracias por compartir tu música con los tuyos. Eso también es Navidad.",
    "Gracias por este año de sonido. El que viene, lo escuchamos juntos."
)

private val NoelGifts = listOf(
    "Una noche sin apagón en el corazón, aunque afuera se vaya la luz.",
    "Una canción que te recuerde a casa, justo cuando la necesites.",
    "Paciencia para los días lentos y ritmo para los buenos.",
    "Una racha sin culpa: si fallas un día, yo te guardo el punto.",
    "Oídos nuevos para redescubrir tu canción favorita.",
    "Una playlist imaginaria de momentos buenos del año que viene.",
    "Calma nocturna, de esa que suena bajito y abraza.",
    "Una antena encendida para que nunca te falte música.",
    "El coro de tu gente cerca, aunque estén lejos.",
    "Un año con menos ruido y más sonido."
)

/** Ventana de la carta: 20-26 dic, como la pose Navidad.
 *  En debug siempre visible para que Dahel la pruebe. */
fun auriNoelLetterVisible(
    today: java.time.LocalDate = java.time.LocalDate.now()
): Boolean = BuildConfig.DEBUG ||
    (today.monthValue == 12 && today.dayOfMonth in 20..26)

/** Clave seenFeatures por temporada: una vez abierta, la
 *  entrada deja de pedir atención (sin puntito ni aviso). */
fun auriNoelLetterKey(
    today: java.time.LocalDate = java.time.LocalDate.now()
): String = "auri_carta_noel_${today.year}"

/**
 * Encabezado de la carta. «Querido(a)» en todas: no hay
 * manera de identificar si el usuario es male o female
 * por el nombre y todo el mundo debe sentirse bien
 * (orden de Dahel 2026-12-23). Sin nombre de perfil:
 * «Querido(a): Amigo(a)» exacto. Con nombre,
 * «Querido(a)» más el nombre tal cual lo guardó.
 * Única excepción: si el nombre dispara el interruptor
 * «Purry» existente (greetingDisplayName), la carta dice
 * «Querida PurryPrincesa👑».
 */
fun auriNoelHeading(userName: String?, birthday: String?): String {
    if (greetingDisplayName(userName, birthday) == "Purry") {
        return "Querida PurryPrincesa👑"
    }
    val clean = userName?.trim().orEmpty()
    return if (clean.isBlank()) {
        "Querido(a): Amigo(a)"
    } else {
        "Querido(a) $clean"
    }
}

/** Frase y regalo estables por temporada y nombre: la
 *  misma carta todo diciembre, sin farmear reaperturas. */
private fun noelPick(userName: String?, year: Int): Pair<String, String> {
    val seed = (year * 31 + (userName?.trim()?.lowercase()?.hashCode() ?: 0))
    val phrase = NoelPhrases[Math.floorMod(seed, NoelPhrases.size)]
    val gift = NoelGifts[Math.floorMod(seed / 7 + 3, NoelGifts.size)]
    return phrase to gift
}

/** Tarjeta de entrada en Inicio. Discreta, con el tema de
 *  la app; tocarla abre la carta. */
@Composable
fun AuriNoelLetterEntry(
    alreadyOpened: Boolean,
    onOpen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .clickable { onOpen() }
            .semantics {
                role = Role.Button
                contentDescription =
                    "Auri Noel te envió una carta. Ábrela para ver qué te ha traído"
            }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AuriImage(
            pose = AuriPose.CHRISTMAS,
            modifier = Modifier.size(64.dp),
            contentDescription = null
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = "Auri Noel te envió una carta 💌",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = if (alreadyOpened) {
                    "Tu postal de Navidad sigue aquí para compartirla"
                } else {
                    "Ábrela para ver qué te ha traído"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (!alreadyOpened) {
            Box(
                Modifier
                    .size(10.dp)
                    .clip(RoundedCornerShape(5.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/**
 * La carta: sobre cerrado, toque para abrir (solapa que
 * gira, postal que sube y se asienta) y postal final con
 * botón de compartir como imagen. Animaciones del sistema
 * apagadas: se abre directa, sin movimiento.
 */
@Composable
fun AuriNoelLetterDialog(
    userName: String?,
    birthday: String?,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val heading = remember(userName, birthday) {
        auriNoelHeading(userName, birthday)
    }
    val (phrase, gift) = remember(userName) {
        noelPick(userName, java.time.LocalDate.now().year)
    }
    val animationsOff = remember {
        try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (e: Exception) {
            false
        }
    }
    var opening by remember { mutableStateOf(false) }
    var opened by remember { mutableStateOf(false) }
    var sharing by remember { mutableStateOf(false) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(opening) {
        if (opening && !opened) {
            if (animationsOff) {
                progress.snapTo(1f)
            } else {
                progress.animateTo(1f, tween(durationMillis = 1400))
            }
            opened = true
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 24.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Carta de Auri Noel 💌",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        AuralIcon(
                            LucideIcons.X,
                            contentDescription = "Cerrar la carta",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                if (!opened) {
                    Text(
                        text = "Auri Noel te envió una carta. " +
                            "Ábrela para ver qué te ha traído.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(16.dp))
                    NoelEnvelope(
                        progress = progress.value,
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1.25f)
                            .clickable(enabled = !opening) { opening = true }
                            .semantics {
                                role = Role.Button
                                contentDescription = "Abrir la carta de Auri Noel"
                            }
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = { opening = true },
                        enabled = !opening,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Text(if (opening) "Abriendo…" else "Abrir la carta")
                    }
                } else {
                    AuriNoelPostal(
                        heading = heading,
                        phrase = phrase,
                        gift = gift,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            if (!sharing) {
                                sharing = true
                                scope.launch {
                                    try {
                                        val bitmap = captureCard(context) {
                                            AuriNoelPostal(
                                                heading = heading,
                                                phrase = phrase,
                                                gift = gift,
                                                modifier = Modifier.fillMaxWidth()
                                            )
                                        }
                                        shareCardImage(
                                            context = context,
                                            bitmap = bitmap,
                                            fileName = "carta-auri-noel.png",
                                            chooserTitle = "Compartir la postal de Auri Noel",
                                            extraText = "Auri Noel me envió una carta 💌 " +
                                                "desde AuralPlayer. El sonido, sin ruido."
                                        )
                                    } catch (e: Exception) {
                                        // Sin hoja de compartir no pasa
                                        // nada: la postal sigue en
                                        // pantalla y se puede reintentar.
                                    } finally {
                                        sharing = false
                                    }
                                }
                            }
                        },
                        enabled = !sharing,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        AuralIcon(
                            LucideIcons.Share2,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (sharing) "Preparando la postal…" else "Compartir la postal"
                        )
                    }
                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text("Cerrar")
                    }
                }
            }
        }
    }
}

/**
 * Sobre kraft dibujado propio, como la referencia de
 * Dahel: cuerpo, solapas laterales/inferior con contorno
 * oscuro y carta crema dentro. [progress] 0 cerrado,
 * 1 abierto: la solapa superior gira hacia atrás y la
 * carta sube asomando, en ese orden.
 */
@Composable
private fun NoelEnvelope(progress: Float, modifier: Modifier = Modifier) {
    val kraft = Color(0xFFE3C08A)
    val kraftDark = Color(0xFFD9AE6B)
    val kraftLight = Color(0xFFEDCF9E)
    val outline = Color(0xFF4A3520)
    val paper = Color(0xFFFFF6E3)
    val flap = (progress / 0.45f).coerceIn(0f, 1f)
    val rise = ((progress - 0.4f) / 0.6f).coerceIn(0f, 1f)
    Box(modifier = modifier) {
        Canvas(Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val left = w * 0.06f
            val right = w * 0.94f
            val bodyTop = h * 0.34f
            val bodyBottom = h * 0.96f
            // Carta crema dentro, sube al abrir.
            val letterTop = bodyTop - h * 0.30f * rise
            drawRect(
                color = paper,
                topLeft = Offset(w * 0.14f, letterTop),
                size = Size(w * 0.72f, bodyBottom - letterTop)
            )
            drawRect(
                color = outline.copy(alpha = 0.55f),
                topLeft = Offset(w * 0.14f, letterTop),
                size = Size(w * 0.72f, bodyBottom - letterTop),
                style = Stroke(width = 2.5f)
            )
            // Corazoncito en la carta que asoma.
            if (rise > 0.25f) {
                val cx = w * 0.5f
                val cy = letterTop + h * 0.09f
                val r = w * 0.035f
                drawCircle(Color(0xFFC62828), r, Offset(cx - r * 0.9f, cy))
                drawCircle(Color(0xFFC62828), r, Offset(cx + r * 0.9f, cy))
                val heart = Path().apply {
                    moveTo(cx - r * 1.8f, cy + r * 0.4f)
                    lineTo(cx + r * 1.8f, cy + r * 0.4f)
                    lineTo(cx, cy + r * 2.6f)
                    close()
                }
                drawPath(heart, Color(0xFFC62828))
            }
            // Cuerpo del sobre.
            drawRect(
                color = kraft,
                topLeft = Offset(left, bodyTop),
                size = Size(right - left, bodyBottom - bodyTop)
            )
            // Solapas laterales.
            val midY = bodyTop + (bodyBottom - bodyTop) * 0.52f
            val leftFlap = Path().apply {
                moveTo(left, bodyTop)
                lineTo(w * 0.5f, midY)
                lineTo(left, bodyBottom)
                close()
            }
            drawPath(leftFlap, kraftLight)
            val rightFlap = Path().apply {
                moveTo(right, bodyTop)
                lineTo(w * 0.5f, midY)
                lineTo(right, bodyBottom)
                close()
            }
            drawPath(rightFlap, kraftDark)
            // Solapa inferior en V, como la referencia.
            val bottomFlap = Path().apply {
                moveTo(left, bodyBottom)
                lineTo(w * 0.5f, bodyTop + (bodyBottom - bodyTop) * 0.38f)
                lineTo(right, bodyBottom)
                close()
            }
            drawPath(bottomFlap, kraft)
            // Contornos.
            val stroke = Stroke(width = 3f)
            drawPath(leftFlap, outline, style = stroke)
            drawPath(rightFlap, outline, style = stroke)
            drawPath(bottomFlap, outline, style = stroke)
            drawRect(
                color = outline,
                topLeft = Offset(left, bodyTop),
                size = Size(right - left, bodyBottom - bodyTop),
                style = stroke
            )
            // Solapa superior: cerrada apunta abajo; al abrir
            // gira y queda detrás, apuntando arriba.
            val flapTipY = bodyTop + (bodyBottom - bodyTop) * 0.46f -
                flap * ((bodyBottom - bodyTop) * 0.46f + h * 0.30f)
            val topFlap = Path().apply {
                moveTo(left, bodyTop)
                lineTo(w * 0.5f, flapTipY)
                lineTo(right, bodyTop)
                close()
            }
            if (flap < 0.98f) {
                drawPath(topFlap, kraftDark)
                drawPath(topFlap, outline, style = stroke)
            }
        }
        AuriImage(
            pose = AuriPose.CHRISTMAS,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(84.dp)
                .alpha(0.35f + 0.65f * rise),
            contentDescription = null
        )
    }
}

/**
 * La postal: papel crema con marco navideño dibujado
 * propio (flores, bastones, cintas, galletas y estrellas
 * en los bordes, como la referencia), encabezado, frase,
 * regalo espiritual, firma y marca Aural discreta. Es lo
 * que se ve y lo que se comparte como imagen: mismo
 * composable en pantalla y en captura.
 */
@Composable
fun AuriNoelPostal(
    heading: String,
    phrase: String,
    gift: String,
    modifier: Modifier = Modifier
) {
    val paper = Color(0xFFFFFBF0)
    val ink = Color(0xFF3E2F1D)
    val green = Color(0xFF4E7A4E)
    val red = Color(0xFFB71C1C)
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(paper)
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val redC = Color(0xFFC62828)
            val orange = Color(0xFFF2994A)
            val leaf = Color(0xFF2E5E3A)
            val gold = Color(0xFFF2C14E)
            // Hojas en las esquinas.
            listOf(
                Offset(w * 0.03f, h * 0.03f), Offset(w * 0.97f, h * 0.03f),
                Offset(w * 0.03f, h * 0.97f), Offset(w * 0.97f, h * 0.97f)
            ).forEach { c ->
                drawOval(
                    leaf,
                    topLeft = Offset(c.x - w * 0.055f, c.y - h * 0.028f),
                    size = Size(w * 0.11f, h * 0.056f)
                )
            }
            // Flores de pascua: pétalos naranja/rojos y centro.
            fun flower(cx: Float, cy: Float, r: Float) {
                for (i in 0 until 6) {
                    val a = i * Math.PI / 3.0
                    drawCircle(
                        if (i % 2 == 0) orange else redC,
                        r * 0.62f,
                        Offset(
                            cx + (kotlin.math.cos(a) * r).toFloat(),
                            cy + (kotlin.math.sin(a) * r).toFloat()
                        )
                    )
                }
                drawCircle(gold, r * 0.42f, Offset(cx, cy))
            }
            flower(w * 0.075f, h * 0.07f, w * 0.038f)
            flower(w * 0.925f, h * 0.30f, w * 0.040f)
            flower(w * 0.075f, h * 0.62f, w * 0.034f)
            flower(w * 0.925f, h * 0.88f, w * 0.036f)
            // Bastones de caramelo en los laterales.
            fun cane(cx: Float, top: Float, len: Float, flip: Boolean) {
                val sw = w * 0.020f
                val dir = if (flip) -1f else 1f
                drawLine(
                    Color.White,
                    Offset(cx, top + len * 0.18f),
                    Offset(cx, top + len),
                    strokeWidth = sw * 2f
                )
                drawArc(
                    Color.White,
                    startAngle = if (flip) 0f else 180f,
                    sweepAngle = 180f,
                    useCenter = false,
                    topLeft = Offset(cx - sw * 2.4f, top),
                    size = Size(sw * 4.8f, len * 0.36f),
                    style = Stroke(width = sw * 2f)
                )
                var y = top + len * 0.24f
                while (y < top + len) {
                    drawLine(
                        redC,
                        Offset(cx - sw, y),
                        Offset(cx + sw, y - len * 0.05f),
                        strokeWidth = sw * 0.9f
                    )
                    y += len * 0.16f
                }
                drawCircle(redC, sw * 0.8f, Offset(cx + dir * sw * 2.4f, top + len * 0.18f))
            }
            cane(w * 0.055f, h * 0.20f, h * 0.22f, flip = false)
            cane(w * 0.945f, h * 0.58f, h * 0.22f, flip = true)
            // Galletas estrella y corazón.
            fun star(cx: Float, cy: Float, r: Float, color: Color) {
                val p = Path()
                for (i in 0 until 10) {
                    val a = -Math.PI / 2 + i * Math.PI / 5.0
                    val rad = if (i % 2 == 0) r else r * 0.45f
                    val x = cx + (kotlin.math.cos(a) * rad).toFloat()
                    val y = cy + (kotlin.math.sin(a) * rad).toFloat()
                    if (i == 0) p.moveTo(x, y) else p.lineTo(x, y)
                }
                p.close()
                drawPath(p, color)
            }
            star(w * 0.09f, h * 0.88f, w * 0.034f, gold)
            star(w * 0.91f, h * 0.10f, w * 0.028f, gold)
            star(w * 0.50f, h * 0.035f, w * 0.022f, orange)
            // Cintas rojas en esquinas opuestas.
            val ribbon = Path().apply {
                moveTo(w * 0.55f, 0f)
                cubicTo(w * 0.75f, h * 0.05f, w * 0.85f, h * 0.02f, w, h * 0.09f)
                lineTo(w, h * 0.15f)
                cubicTo(w * 0.85f, h * 0.08f, w * 0.72f, h * 0.11f, w * 0.55f, h * 0.055f)
                close()
            }
            drawPath(ribbon, redC.copy(alpha = 0.88f))
            val ribbon2 = Path().apply {
                moveTo(0f, h * 0.82f)
                cubicTo(w * 0.16f, h * 0.88f, w * 0.22f, h * 0.94f, w * 0.38f, h)
                lineTo(w * 0.22f, h)
                cubicTo(w * 0.12f, h * 0.95f, w * 0.06f, h * 0.92f, 0f, h * 0.90f)
                close()
            }
            drawPath(ribbon2, redC.copy(alpha = 0.88f))
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 44.dp, vertical = 36.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            AuriImage(
                pose = AuriPose.CHRISTMAS,
                modifier = Modifier.size(104.dp),
                contentDescription = "Aurelio con gorro de Navidad"
            )
            Text(
                text = heading,
                color = green,
                fontSize = 26.sp,
                lineHeight = 32.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Text(
                text = phrase,
                color = ink,
                fontSize = 18.sp,
                lineHeight = 26.sp,
                textAlign = TextAlign.Center
            )
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "🎁 Tu regalo espiritual",
                    color = red,
                    fontSize = 16.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = gift,
                    color = ink,
                    fontSize = 18.sp,
                    lineHeight = 26.sp,
                    textAlign = TextAlign.Center
                )
            }
            Text(
                text = "Te quiere: Auri",
                color = red,
                fontSize = 20.sp,
                lineHeight = 26.sp,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            // Marca Aural discreta: el logo ORIGINAL (punto
            // turquesa y tres barras, el vector del lanzador
            // tal cual, como en ShareCards) en turquesa algo
            // más profundo para leerse sobre el papel crema,
            // junto al nombre y el eslogan. Va en la postal
            // visible y en la imagen compartida, que es el
            // mismo composable capturado.
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(
                        id = R.drawable.ic_launcher_foreground
                    ),
                    contentDescription = "Logo de Aural",
                    modifier = Modifier.size(44.dp),
                    colorFilter = ColorFilter.tint(Color(0xFF0FA38C))
                )
                Spacer(Modifier.width(2.dp))
                Text(
                    text = "AuralPlayer · El sonido, sin ruido.",
                    color = ink.copy(alpha = 0.62f),
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
