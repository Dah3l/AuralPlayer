// Novedades y descubrimiento: modal de "qué hay de nuevo" al actualizar
// y puntitos pulsantes del color del tema sobre las funciones nuevas,
// que desaparecen al interactuar con cada una.
package com.aural.player.ui.components

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.aural.player.data.SettingsStore
import com.aural.player.data.fetchReleaseNovedades
import com.aural.player.shared.AuralLoadingIndicator
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog

/** Claves de las funciones nuevas (una por puntito). */
object FeatureKeys {
    const val TOP10 = "top10"
    const val TRANSLATE = "translate"
    const val ALARM = "alarm"
    const val BACKUP = "backup"
    const val STOP_MODE = "stop_mode"
    const val SHARE_NOW_PLAYING = "share_now_playing"
    // Burbuja de primera vez del micrófono de fuentes de
    // letra (1.5.2): clave nueva, así quien actualiza la
    // ve una vez al entrar en la letra, sin depender del
    // primer arranque de la app.
    const val LYRIC_SOURCE_MIC = "lyric_source_mic"
    // Burbuja de primera vez del destello aproximado
    // (1.6.0): se ve una vez, la primera vez que la
    // aproximación se muestra en la letra.
    const val LYRIC_APPROX_GLOW = "lyric_approx_glow"
    // Globo de primera vez del significado (1.7.0): entra
    // en la misma cola del Now Playing que la fuente y el
    // destello, nunca a la vez que otro.
    const val LYRIC_MEANING = "lyric_meaning"
    // Globo de primera vez de Aural Party (1.6.0): una
    // sola vez junto a su icono del inicio.
    const val AURAL_PARTY = "aural_party"
    // Presentación de Auri, la mascota (próxima versión):
    // una sola vez, en el modal de novedades.
    const val AURI = "auri"
    // Primera vez en Emisoras: globo de Aurelio una
    // sola vez al entrar a Radio.
    const val AURI_RADIO = "auri_radio"
    // Hitos de racha celebrados por Auri: una clave por
    // hito (7, 30, 100), cada celebración una sola vez.
    fun auriStreakMilestone(days: Int): String =
        "auri_streak_$days"
}

/** Puntito del color del tema con un pulso suave. Nunca se congela. */
@Composable
fun FeatureDot(modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "dotPulse")
    val scale by transition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dotScale"
    )
    Box(
        modifier = modifier
            .size(8.dp)
            .scale(scale)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary)
    )
}

/** Modal "Novedades": qué trae la versión recién instalada.
 *  Las novedades son las mismas del aviso de actualización:
 *  primero las guardadas al ofrecerla y, si no hay, las del
 *  release de la versión instalada. Nunca un texto fijo de
 *  otra versión: sin novedades, mensaje digno y ya. */
@Composable
fun NewsModal(
    versionName: String,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    // null = cargando; "" = sin novedades disponibles.
    var novedades by remember(versionName) {
        mutableStateOf<String?>(null)
    }
    LaunchedEffect(versionName) {
        val cached = try {
            SettingsStore(context).pendingNews.first()
        } catch (e: Exception) {
            null
        }
        novedades = if (cached != null &&
            cached.first == versionName
        ) {
            cached.second
        } else {
            fetchReleaseNovedades(versionName) ?: ""
        }
    }
    val items = novedades.orEmpty().lines()
        .map { it.trim().removePrefix("-").removePrefix("•").trim() }
        .filter { it.isNotBlank() }
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface
        ) {
            Column(
                modifier = Modifier
                    .padding(24.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                // En temporada (Navidad/Año Nuevo) Aurelio
                // se presenta con su pose de la fecha.
                val seasonal = remember { auriSeasonalGreeting() }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AuriImage(
                        pose = seasonal?.pose ?: AuriPose.BASE,
                        modifier = Modifier.size(104.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Novedades",
                            style = MaterialTheme.typography
                                .headlineSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Versión $versionName",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                        Text(
                            text = "Soy Aurelio, pero dime Auri 🤖 " +
                                (seasonal?.text ?: (
                                    "Vivo en Aural sin hacer " +
                                        "ruido: aparezco poco, " +
                                        "pero cuando aparezco es " +
                                        "por algo."
                                    )),
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                when {
                    novedades == null -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AuralLoadingIndicator(
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Cargando novedades…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant
                            )
                        }
                    }
                    items.isEmpty() -> {
                        Text(
                            text = "Ya tienes la versión " +
                                "$versionName. Gracias por " +
                                "actualizar.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
                    else -> {
                        items.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Box(
                                    modifier = Modifier
                                        .padding(top = 7.dp)
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            MaterialTheme.colorScheme
                                                .primary
                                        )
                                )
                                Spacer(Modifier.width(12.dp))
                                Text(
                                    text = item,
                                    style = MaterialTheme.typography
                                        .bodyLarge
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("¡A explorar!")
                }
            }
        }
    }
}
