// Aurelio «Auri», mascota robot de AuralPlayer. Diseño
// refinado aprobado por Dahel (2026-12-21) a partir de su
// referencia: cubo teal no demasiado redondo, pantalla
// oscura con ojos de ecualizador menta brillantes, antena
// con esfera ámbar y auriculares con centros ámbar. Cada
// pose es una imagen WebP con alfa recortada de las hojas
// generadas (ver AuriPoseData.kt), una pose propia por
// momento, sin reutilizar, en par claro/oscuro: la versión
// que se pinta sale de la luminancia del fondo del tema,
// para que el contorno no salte en ningún tema. Cero red
// y cero datos.
package com.aural.player.ui.components

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.util.Base64
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Poses de Aurelio para cada momento. */
enum class AuriPose {
    BASE,            // saludando: presentación
    CELEBRATING,     // brazos arriba con notas
    SAD_CALENDAR,    // triste con calendario
    CANDLE,          // vela: desaparecido / apagón
    SLEEPING,        // gorro y Zzz: despertador
    OFFLINE,         // cable desconectado, antena caída
    EMPTY_LIBRARY,   // asomado a la caja vacía
    EMPTY_PLAYLIST,  // hoja de playlist en blanco
    EMPTY_RADIO,     // con su radio y ondas
    EMPTY_PODCAST,   // con micrófono
    EMPTY_DOWNLOADS, // mochila y flecha de descarga
    EMPTY_FAVORITES, // abrazando un corazón
    NO_RESULTS,      // lupa, encogiéndose de hombros
    DJ,              // en su mesa de mezclas
    BALL,            // balón azulgrana, sin escudo
    NIGHT,           // nocturno con taza y luna
    CHRISTMAS,       // gorro y guirnalda: 20-26 dic
    NEW_YEAR         // reloj y confeti: 27 dic-2 ene
}

/** Saludo de temporada de Aurelio, una vez por temporada. */
data class AuriSeasonalGreeting(
    val pose: AuriPose,
    /** Clave seenFeatures con el año de la temporada. */
    val key: String,
    val text: String
)

/**
 * Navidad del 20 al 26 de diciembre y Año Nuevo del 27 de
 * diciembre al 2 de enero, por fecha local del teléfono.
 * Fuera de esas ventanas no hay saludo: Aurelio no vive en
 * la interfaz. La clave lleva el año para que salude una
 * sola vez cada temporada, sin acosar.
 */
fun auriSeasonalGreeting(
    today: java.time.LocalDate = java.time.LocalDate.now()
): AuriSeasonalGreeting? = when {
    today.monthValue == 12 && today.dayOfMonth in 20..26 ->
        AuriSeasonalGreeting(
            pose = AuriPose.CHRISTMAS,
            key = "auri_navidad_${today.year}",
            text = "¡Feliz Navidad! 🎄 Hoy la música suena " +
                "a casa. Sin prisa, a disfrutar."
        )
    today.monthValue == 12 && today.dayOfMonth >= 27 ->
        AuriSeasonalGreeting(
            pose = AuriPose.NEW_YEAR,
            key = "auri_anonuevo_${today.year + 1}",
            text = "¡Feliz Año Nuevo! 🎉 Que el que viene " +
                "traiga buena música y cero ruido."
        )
    today.monthValue == 1 && today.dayOfMonth <= 2 ->
        AuriSeasonalGreeting(
            pose = AuriPose.NEW_YEAR,
            key = "auri_anonuevo_${today.year}",
            text = "¡Feliz Año Nuevo! 🎉 Que este año " +
                "traiga buena música y cero ruido."
        )
    else -> null
}

private val auriDecodeCache =
    mutableMapOf<Pair<AuriPose, Boolean>, Bitmap?>()

/** Bitmap decodificado de una pose en su versión clara u
 *  oscura, cacheado por pose y versión. */
private fun auriDecoded(pose: AuriPose, dark: Boolean): Bitmap? =
    synchronized(auriDecodeCache) {
        val key = pose to dark
        if (key in auriDecodeCache) {
            auriDecodeCache[key]
        } else {
            val bitmap = try {
                val bytes = Base64.decode(
                    auriPoseBase64(pose, dark),
                    Base64.DEFAULT
                )
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: Exception) {
                null
            }
            auriDecodeCache[key] = bitmap
            bitmap
        }
    }

/** Precarga una pose en caché para que su primera
 *  aparición (p. ej. el fundido de la presentación)
 *  nunca espere a decodificar. */
fun auriPreload(pose: AuriPose, dark: Boolean) {
    auriDecoded(pose, dark)
}

/**
 * Aurelio en pantalla, fijo (sin flotación: Dahel pidió
 * quitar el bounce constante el 2026-12-21) y con una
 * sombra suave pequeña bajo él para que no se vea plano.
 * La versión clara u oscura de la pose sale de la
 * luminancia del fondo del tema actual: Sakura y temas
 * claros pintan el recorte de fondo blanco, los oscuros
 * el de fondo negro. El parámetro [float] se conserva
 * solo por compatibilidad con las llamadas existentes.
 */
@Composable
fun AuriImage(
    pose: AuriPose,
    modifier: Modifier = Modifier,
    contentDescription: String? = "Aurelio",
    float: Boolean = true
) {
    val dark = MaterialTheme.colorScheme.background
        .luminance() < 0.5f
    val bitmap = remember(pose, dark) { auriDecoded(pose, dark) }
    val described = if (contentDescription != null) {
        modifier.semantics {
            this.contentDescription = contentDescription
        }
    } else {
        modifier
    }
    if (bitmap != null) {
        BoxWithConstraints(modifier = described) {
            // Sombra elíptica difuminada bajo los pies,
            // proporcional al tamaño para no romper los
            // vacíos adaptativos ni las poses pequeñas.
            val shadowHeight = (maxHeight * 0.05f)
                .coerceIn(3.dp, 10.dp)
            Canvas(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(0.58f)
                    .height(shadowHeight)
            ) {
                val baseAlpha = if (dark) 0.42f else 0.26f
                for (i in 3 downTo 1) {
                    val f = i / 3f
                    drawOval(
                        color = Color.Black.copy(
                            alpha = baseAlpha * (1f - f * 0.55f)
                        ),
                        topLeft = Offset(
                            size.width * (1f - f) / 2f,
                            size.height * (1f - f) / 2f
                        ),
                        size = Size(
                            size.width * f,
                            size.height * f
                        )
                    )
                }
            }
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Bitmap de una pose en su par claro/oscuro, para
 * superficies fuera de Compose (widget de Aurelio).
 */
fun auriPoseBitmap(pose: AuriPose, dark: Boolean): Bitmap? =
    auriDecoded(pose, dark)

private val auriBitmapCache = mutableMapOf<AuriPose, Bitmap?>()

/**
 * Bitmap de una pose para el icono grande de las
 * notificaciones, compuesto sobre fondo azul marino
 * (el de su pantalla) para que Aurelio contraste en
 * claro y en oscuro. Se compone una sola vez por pose
 * y queda en caché.
 */
fun auriBitmap(pose: AuriPose): Bitmap? =
    synchronized(auriBitmapCache) {
        if (pose in auriBitmapCache) {
            auriBitmapCache[pose]
        } else {
            val source = auriDecoded(pose, dark = true)
            val bitmap = if (source == null) {
                null
            } else {
                val px = 384
                val out = Bitmap.createBitmap(
                    px, px, Bitmap.Config.ARGB_8888
                )
                val canvas = AndroidCanvas(out)
                canvas.drawColor(0xFF0F172A.toInt())
                val inset = px * 0.05f
                val scale = minOf(
                    (px - inset * 2f) / source.width,
                    (px - inset * 2f) / source.height
                )
                val w = source.width * scale
                val h = source.height * scale
                val dst = RectF(
                    (px - w) / 2f,
                    (px - h) / 2f,
                    (px + w) / 2f,
                    (px + h) / 2f
                )
                canvas.drawBitmap(
                    source,
                    Rect(0, 0, source.width, source.height),
                    dst,
                    Paint(Paint.FILTER_BITMAP_FLAG)
                )
                out
            }
            auriBitmapCache[pose] = bitmap
            bitmap
        }
    }
