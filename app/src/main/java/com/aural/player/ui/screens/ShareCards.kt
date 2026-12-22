// Tarjetas para compartir: "Escuchando ahora" y "Tu Top 10".
// Mismo patrón de captura que la tarjeta de letras (LyricCard): la vista
// se monta invisible sobre la actividad a densidad fija (320 dpi, 1440 px
// de ancho) y se dibuja a un bitmap que se comparte por el sistema.
package com.aural.player.ui.screens

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.ViewGroup
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import coil.Coil
import coil.request.ImageRequest
import com.aural.player.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

private val CardBg = Color(0xFF121212)
private val CardSurface = Color(0xFF1C1C1C)
// Sin teal por defecto: el acento lo pasa quien llama (primary del tema).
private val CardMuted = Color(0xFF9A9A9A)
private val MedalGold = Color(0xFFFFC94D)
private val MedalSilver = Color(0xFFC0C8D0)
private val MedalBronze = Color(0xFFE09A63)

/** "3 h 42 min", "58 min" o "menos de 1 min". */
fun formatListeningTime(totalSeconds: Long): String {
    val minutes = totalSeconds / 60
    return when {
        minutes < 1 -> "menos de 1 min"
        minutes < 60 -> "$minutes min"
        else -> "${minutes / 60} h ${minutes % 60} min"
    }
}

/** Carga la portada como bitmap (sin hardware, para dibujarla en la tarjeta). */
suspend fun loadCardCoverBitmap(context: Context, coverUri: String?): Bitmap? {
    if (coverUri.isNullOrBlank()) return null
    return try {
        val request = ImageRequest.Builder(context)
            .data(coverUri)
            .allowHardware(false)
            .build()
        val drawable = Coil.imageLoader(context).execute(request).drawable
        (drawable as? BitmapDrawable)?.bitmap
    } catch (e: Exception) {
        null
    }
}

/**
 * Renderiza cualquier contenido Compose a un PNG de 2160 px de ancho y
 * alto ajustado al contenido (máximo 4800). Debe llamarse desde el hilo
 * principal (la vista se monta sobre la actividad).
 */
suspend fun captureCard(
    context: Context,
    content: @Composable () -> Unit
): Bitmap = suspendCancellableCoroutine { cont ->
    val activity = context as? Activity
    if (activity == null) {
        cont.resume(Bitmap.createBitmap(2160, 2880, Bitmap.Config.ARGB_8888))
        return@suspendCancellableCoroutine
    }
    val width = 2160
    val fixedConfig = android.content.res.Configuration(context.resources.configuration).apply {
        densityDpi = 480
        fontScale = 1f
    }
    val fixedContext = context.createConfigurationContext(fixedConfig)
    val composeView = ComposeView(fixedContext)
    // OJO: el contenido va INVOCADO dentro del lambda de setContent, no
    // pasado como valor: así lo hace la tarjeta de letras (que funciona)
    // y así el compilador de Compose lo compone de verdad.
    composeView.setContent { content() }
    val decor = activity.window.decorView as ViewGroup
    composeView.visibility = android.view.View.INVISIBLE
    decor.addView(composeView, width, ViewGroup.LayoutParams.WRAP_CONTENT)
    composeView.post {
        try {
            val widthSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                width, android.view.View.MeasureSpec.EXACTLY
            )
            val heightSpec = android.view.View.MeasureSpec.makeMeasureSpec(
                0, android.view.View.MeasureSpec.UNSPECIFIED
            )
            composeView.measure(widthSpec, heightSpec)
            val height = composeView.measuredHeight.coerceIn(1, 4800)
            composeView.layout(0, 0, width, height)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            composeView.draw(android.graphics.Canvas(bitmap))
            cont.resume(bitmap)
        } catch (e: Exception) {
            cont.resume(Bitmap.createBitmap(width, 2880, Bitmap.Config.ARGB_8888))
        } finally {
            decor.removeView(composeView)
        }
    }
}

/** Guarda el PNG en caché y lo comparte con la hoja del sistema. */
suspend fun shareCardImage(
    context: Context,
    bitmap: Bitmap,
    fileName: String,
    chooserTitle: String,
    extraText: String? = null
) {
    val file = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "share_cards").apply { mkdirs() }
        val out = File(dir, fileName)
        FileOutputStream(out).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        out
    }
    val uri = FileProvider.getUriForFile(
        context, "${context.packageName}.fileprovider", file
    )
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        if (extraText != null) putExtra(Intent.EXTRA_TEXT, extraText)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    context.startActivity(Intent.createChooser(intent, chooserTitle))
}

/** Guarda la tarjeta en la galería (Pictures/AuralPlayer) sin compartirla. */
suspend fun saveCardImageLocally(
    context: Context,
    bitmap: Bitmap,
    fileName: String
): android.net.Uri? = withContext(Dispatchers.IO) {
    try {
        val values = android.content.ContentValues().apply {
            put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
            put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                put(
                    android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_PICTURES + "/AuralPlayer"
                )
            }
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(
            android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values
        ) ?: return@withContext null
        resolver.openOutputStream(uri)?.use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        uri
    } catch (e: Exception) {
        null
    }
}

/** Pie de marca de las tarjetas: el logo ORIGINAL de Aural (el vector del
 * lanzador, tal cual, sin retocar) teñido con el color del tema activo,
 * igual que los iconos del lanzador por tema + nombre y eslogan. */
@Composable
private fun CardBrandFooter(accent: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = null,
            modifier = Modifier.size(44.dp),
            colorFilter = ColorFilter.tint(accent)
        )
        Spacer(Modifier.width(12.dp))
        androidx.compose.material3.Text(
            text = "Aural",
            color = Color.White,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        androidx.compose.material3.Text(
            text = "Player",
            color = accent,
            fontSize = 26.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.width(12.dp))
        androidx.compose.material3.Text(
            text = "· El sonido, sin ruido.",
            color = CardMuted,
            fontSize = 24.sp
        )
    }
}

@Composable
fun NowPlayingCardContent(
    title: String,
    artist: String,
    coverBitmap: Bitmap?,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBg)
            .padding(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        androidx.compose.material3.Text(
            text = "ESCUCHANDO AHORA",
            color = accentColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
        Spacer(Modifier.height(32.dp))
        if (coverBitmap != null) {
            Image(
                bitmap = coverBitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(440.dp)
                    .clip(RoundedCornerShape(24.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(440.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(CardSurface),
                contentAlignment = Alignment.Center
            ) {
                androidx.compose.material3.Text(
                    text = "♪",
                    color = Color.White,
                    fontSize = 160.sp
                )
            }
        }
        Spacer(Modifier.height(32.dp))
        androidx.compose.material3.Text(
            text = title,
            color = Color.White,
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(8.dp))
        androidx.compose.material3.Text(
            text = artist,
            color = CardMuted,
            fontSize = 28.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(40.dp))
        CardBrandFooter(accentColor)
    }
}

/**
 * Tarjeta compartible de la tabla de Estadísticas que se está
 * viendo (top canciones/artistas/álbumes o historial reciente),
 * ordenada por tiempo de reproducción.
 *
 * Tiles como la referencia de Dahel (número en su cajita, portada,
 * título y artista) sobre el fondo de siempre, con la portada más
 * grande y la tile de tamaño FIJO: si el título o el artista llega
 * a dos líneas, la tile mide lo mismo. La primera fila lleva algo
 * distintivo (corona, borde dorado y fondo degradado) y el top 3
 * se destaca sutil en oro/plata/bronce.
 */
@Composable
fun StatsTableCardContent(
    title: String,
    subtitle: String,
    rows: List<com.aural.player.shared.StatRow>,
    /** Miniaturas por id de canción representativa de cada fila. */
    covers: Map<Long, Bitmap?> = emptyMap(),
    showRank: Boolean = true,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBg)
            .padding(36.dp)
    ) {
        // Título protagonista de la tarjeta.
        androidx.compose.material3.Text(
            text = title,
            color = accentColor,
            fontSize = 44.sp,
            lineHeight = 50.sp,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(10.dp))
        androidx.compose.material3.Text(
            text = subtitle,
            color = CardMuted,
            fontSize = 22.sp
        )
        Spacer(Modifier.height(26.dp))
        rows.take(5).forEachIndexed { index, row ->
            // Top 3 sutil: oro, plata y bronce en la cajita del
            // número, el borde y un tinte leve de fondo.
            val medal = if (showRank) {
                when (index) {
                    0 -> MedalGold
                    1 -> MedalSilver
                    2 -> MedalBronze
                    else -> null
                }
            } else {
                null
            }
            val first = showRank && index == 0
            val tileShape = RoundedCornerShape(22.dp)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    // Tamaño fijo de tile, llegue el texto a una o
                    // a dos líneas (título a dos líneas + artista
                    // caben sin cortarse).
                    .height(124.dp)
                    .clip(tileShape)
                    .background(
                        if (first) {
                            Brush.horizontalGradient(
                                listOf(
                                    MedalGold.copy(alpha = 0.28f),
                                    CardSurface
                                )
                            )
                        } else {
                            Brush.horizontalGradient(
                                listOf(
                                    medal?.copy(alpha = 0.14f)
                                        ?: CardSurface,
                                    CardSurface
                                )
                            )
                        }
                    )
                    .border(
                        width = if (first) 2.dp else 1.dp,
                        color = medal?.copy(alpha = if (first) 0.9f else 0.45f)
                            ?: Color.White.copy(alpha = 0.08f),
                        shape = tileShape
                    )
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (showRank) {
                    // Número en su cajita, como la referencia; la
                    // corona de la primera va encima sin descentrar
                    // el número (la cajita queda centrada igual que
                    // en las demás filas).
                    Box(
                        modifier = Modifier
                            .width(56.dp)
                            .height(96.dp)
                    ) {
                        if (first) {
                            androidx.compose.material3.Text(
                                text = "♛",
                                color = MedalGold,
                                fontSize = 22.sp,
                                lineHeight = 22.sp,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(52.dp)
                                .align(Alignment.Center)
                                .clip(RoundedCornerShape(14.dp))
                                .background(medal ?: accentColor),
                            contentAlignment = Alignment.Center
                        ) {
                            androidx.compose.material3.Text(
                                text = "${index + 1}",
                                color = CardBg,
                                fontSize = 28.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                }
                val coverBitmap = row.topSongId?.let { covers[it] }
                if (coverBitmap != null) {
                    Image(
                        bitmap = coverBitmap.asImageBitmap(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(96.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(CardBg),
                        contentAlignment = Alignment.Center
                    ) {
                        androidx.compose.material3.Text(
                            text = "♪",
                            color = CardMuted,
                            fontSize = 36.sp
                        )
                    }
                }
                Spacer(Modifier.width(18.dp))
                // Separador fino entre portada y textos.
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(76.dp)
                        .background(Color.White.copy(alpha = 0.14f))
                )
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f)) {
                    androidx.compose.material3.Text(
                        text = row.title,
                        color = Color.White,
                        fontSize = 25.sp,
                        lineHeight = 29.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (row.subtitle.isNotBlank()) {
                        androidx.compose.material3.Text(
                            text = row.subtitle,
                            color = CardMuted,
                            fontSize = 19.sp,
                            lineHeight = 23.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.width(16.dp))
                // Tiempo en su pastilla, a la derecha.
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(
                            (medal ?: accentColor).copy(alpha = 0.18f)
                        )
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    androidx.compose.material3.Text(
                        text = formatListeningTime(row.seconds),
                        color = medal ?: accentColor,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1
                    )
                }
            }
            if (index < minOf(rows.size, 5) - 1) {
                Spacer(Modifier.height(12.dp))
            }
        }
        Spacer(Modifier.height(28.dp))
        CardBrandFooter(accentColor)
    }
}

@Composable
fun Top10CardContent(
    topSongs: List<com.aural.player.data.TopSong>,
    accentColor: Color,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(CardBg)
            .padding(36.dp)
    ) {
        androidx.compose.material3.Text(
            text = "TU TOP 10",
            color = accentColor,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 4.sp
        )
        Spacer(Modifier.height(12.dp))
        androidx.compose.material3.Text(
            text = "Las canciones que más has escuchado en Aural",
            color = CardMuted,
            fontSize = 22.sp
        )
        Spacer(Modifier.height(24.dp))
        topSongs.take(10).forEachIndexed { index, song ->
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 5.dp)
            ) {
                androidx.compose.material3.Text(
                    text = "${index + 1}",
                    color = accentColor,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.width(44.dp)
                )
                Column(Modifier.weight(1f)) {
                    androidx.compose.material3.Text(
                        text = song.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    androidx.compose.material3.Text(
                        text = song.artist,
                        color = CardMuted,
                        fontSize = 19.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(Modifier.width(16.dp))
                androidx.compose.material3.Text(
                    text = formatListeningTime(song.seconds),
                    color = Color.White,
                    fontSize = 22.sp
                )
            }
        }
        Spacer(Modifier.height(24.dp))
        CardBrandFooter(accentColor)
    }
}
