// Mini-reproductor persistente en la parte inferior de la pantalla
package com.aural.player.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.aural.player.playback.PlayerUiState
import com.aural.player.shared.AuralLoadingIndicator
import androidx.compose.foundation.basicMarquee
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.remember

/**
 * Barra compacta que muestra la pista actual con progreso,
 * play/pausa y acceso a la pantalla "Now Playing".
 */
@Composable
fun MiniPlayer(
    state: PlayerUiState,
    onOpen: () -> Unit,
    onTogglePlay: () -> Unit,
    modifier: Modifier = Modifier,
    customCoverUri: String? = null,
    customMetadata: Triple<String, String, String>? = null,
    christmas: Boolean = false
) {
    val song = state.currentSong ?: return

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
    // Tarjeta flotante con superficie propia para separarla del fondo
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(8.dp, RoundedCornerShape(16.dp))
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
    ) {
        Column {
            // Barra de progreso fina e integrada
            if (state.durationMs > 0) {
                LinearProgressIndicator(
                    progress = { (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(2.dp),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceVariant,
                    strokeCap = androidx.compose.ui.graphics.StrokeCap.Round
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable(onClick = onOpen)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(uri = customCoverUri ?: song.albumArtUri, size = 42.dp)
                Spacer(Modifier.width(12.dp))
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = customMetadata?.first?.ifBlank { song.title } ?: song.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.basicMarquee()
                    )
                    Text(
                        text = customMetadata?.second?.ifBlank { song.artist } ?: song.artist,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                val playInteraction = remember {
                    MutableInteractionSource()
                }
                IconButton(
                    onClick = onTogglePlay,
                    interactionSource = playInteraction,
                    modifier = Modifier.auralPressScale(
                        playInteraction, 0.9f
                    )
                ) {
                    // Cargando online: solo la carga pequeña,
                    // sin play/pausa montado debajo, como en
                    // Now Playing. Si no, el icono muta con
                    // fundido + escala corta, sin cambio seco.
                    if (song.isOnlineStream && state.isBuffering) {
                        AuralLoadingIndicator(
                            modifier = Modifier.size(22.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                    } else AnimatedContent(
                        targetState = state.isPlaying,
                        transitionSpec = {
                            (fadeIn(tween(160)) +
                                scaleIn(
                                    initialScale = 0.7f,
                                    animationSpec = tween(160)
                                )) togetherWith
                                (fadeOut(tween(120)) +
                                    scaleOut(
                                        targetScale = 0.7f,
                                        animationSpec = tween(120)
                                    ))
                        },
                        label = "mini_play_pause"
                    ) { playing ->
                        Icon(
                            imageVector = if (playing) {
                                Icons.Rounded.Pause
                            } else {
                                Icons.Rounded.PlayArrow
                            },
                            contentDescription = if (playing) {
                                "Pausar"
                            } else {
                                "Reproducir"
                            },
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }
            }
        }
    }
    // Montoncito de nieve sobre el borde superior (Navidad):
    // bajito, a todo el ancho, sin tocar textos ni botones.
    if (christmas) {
        Canvas(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(12.dp)
                .offset(y = (-11).dp)
        ) {
            val w = size.width
            val h = size.height
            val snow = Path().apply {
                moveTo(0f, h)
                cubicTo(w * 0.08f, h * 0.25f, w * 0.22f, h * 0.05f, w * 0.34f, h * 0.45f)
                cubicTo(w * 0.42f, h * 0.65f, w * 0.50f, h * 0.55f, w * 0.58f, h * 0.38f)
                cubicTo(w * 0.70f, h * 0.10f, w * 0.88f, h * 0.20f, w, h * 0.75f)
                lineTo(w, h)
                close()
            }
            drawPath(snow, Color(0xFFF8FAFC))
            // Sombra suave en la base de las lomitas.
            drawOval(
                Color(0xFFD7DEE8).copy(alpha = 0.55f),
                Offset(w * 0.18f, h * 0.72f),
                Size(w * 0.30f, h * 0.22f)
            )
            drawOval(
                Color(0xFFD7DEE8).copy(alpha = 0.45f),
                Offset(w * 0.62f, h * 0.74f),
                Size(w * 0.26f, h * 0.20f)
            )
        }
    }
    }
}
