// Onboarding — presentación icónica de Aurelio. Es la
// presentación de la app: Aurelio solo, protagonista en
// pantalla completa, contando quién es y en qué puede
// ayudar, un diálogo por pose. Sustituye al onboarding
// de páginas de características (orden de Dahel,
// 2026-12-21: «ya dejamos eso como onboarding»).
package com.aural.player.ui.screens

import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.auriPreload
import com.aural.player.ui.components.auriSeasonalGreeting

private data class AurelioDialog(
    val pose: AuriPose,
    val text: String
)

/**
 * Guion aprobado por Dahel, exacto. En Navidad/Año Nuevo
 * la última pose es la de temporada; el texto no cambia.
 */
private fun aurelioDialogs(): List<AurelioDialog> {
    val seasonal = auriSeasonalGreeting()
    return listOf(
        AurelioDialog(
            AuriPose.BASE,
            "¡Hola! Soy Aurelio. Pero dime Auri 🤖"
        ),
        AurelioDialog(
            AuriPose.DJ,
            "Vivo en Aural y cuido tu música: descargas, " +
                "racha, radio y fiesta."
        ),
        AurelioDialog(
            AuriPose.NIGHT,
            "Sin culpa si un día no escuchas. Yo te " +
                "guardo el punto 🌙"
        ),
        AurelioDialog(
            AuriPose.CANDLE,
            "¿Apagón? Tu música guardada sigue sonando. " +
                "Aquí no se para 🕯️"
        ),
        AurelioDialog(
            seasonal?.pose ?: AuriPose.CELEBRATING,
            "Y cuando cumplas racha, celebramos. " +
                "¡Nos vemos adentro! 🎧"
        )
    )
}

/**
 * Presentación de Aurelio en pantalla completa: fondo
 * ligeramente opaco con resplandor teal/ámbar de
 * escenario, Aurelio grande en el centro sin tarjetas,
 * un globo por diálogo y su pose propia. Se avanza
 * tocando la pantalla o con «Siguiente»; «Saltar»
 * discreto arriba y atrás vuelve al diálogo anterior
 * (en el primero, sale de la presentación). Sin bounce:
 * Aurelio fijo, con su sombra, y la transición entre
 * poses es un fundido suave que respeta las animaciones
 * apagadas del sistema.
 */
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val dialogs = remember { aurelioDialogs() }
    var index by remember { mutableIntStateOf(0) }
    val last = index == dialogs.lastIndex
    val context = LocalContext.current
    val animationsOn = remember {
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
    val dark = MaterialTheme.colorScheme.background
        .luminance() < 0.5f
    // Precarga de las poses del guion para que el fundido
    // nunca espere a decodificar la siguiente.
    LaunchedEffect(dark) {
        dialogs.forEach { auriPreload(it.pose, dark) }
    }

    fun advance() {
        if (last) onFinish() else index++
    }

    BackHandler {
        if (index > 0) index-- else onFinish()
    }

    val background = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val amber = Color(0xFFF49E0D)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(background)
            .clickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = null
            ) { advance() }
    ) {
        // Escenario: velo ligeramente opaco sobre el
        // fondo del tema y dos resplandores suaves,
        // teal detrás de Aurelio y ámbar de su antena.
        Canvas(Modifier.fillMaxSize()) {
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        background.copy(alpha = 0.92f),
                        background.copy(alpha = 0.98f)
                    )
                )
            )
            val center = Offset(size.width / 2f, size.height * 0.46f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = if (dark) 0.34f else 0.22f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.62f
                ),
                radius = size.minDimension * 0.62f,
                center = center
            )
            val amberCenter = Offset(
                size.width * 0.72f, size.height * 0.18f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        amber.copy(alpha = if (dark) 0.20f else 0.14f),
                        Color.Transparent
                    ),
                    center = amberCenter,
                    radius = size.minDimension * 0.42f
                ),
                radius = size.minDimension * 0.42f,
                center = amberCenter
            )
        }

        val fontScale = LocalDensity.current.fontScale
        // Aurelio protagonista sin recortar nada: su
        // tamaño sale del hueco real tras reservar globo,
        // puntos y botón según la fuente del teléfono.
        val reserved = (300f + (fontScale - 1f) * 140f).dp
        val auriSize = minOf(
            maxWidth * 0.78f,
            (maxHeight - reserved).coerceAtLeast(150.dp),
            330.dp
        )

        // Bloque centrado verticalmente (Aurelio + globo +
        // puntos + botón) para que no quede pegado arriba
        // con vacío abajo; si la fuente grande o una
        // pantalla pequeña no lo dejan caber, el scroll de
        // seguridad entra sin recortar nada.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {

            AnimatedContent(
                targetState = index,
                transitionSpec = {
                    if (animationsOn) {
                        (fadeIn(tween(320)) +
                            slideInHorizontally(tween(320)) {
                                it / 8
                            }).togetherWith(
                            fadeOut(tween(220)) +
                                slideOutHorizontally(tween(220)) {
                                    -it / 8
                                }
                        )
                    } else {
                        fadeIn(tween(0)) togetherWith
                            fadeOut(tween(0))
                    }
                },
                label = "aurelio_presentacion"
            ) { current ->
                val dialog = dialogs[current]
                Column(
                    horizontalAlignment =
                        Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    AuriImage(
                        pose = dialog.pose,
                        modifier = Modifier.size(auriSize)
                    )
                    Spacer(Modifier.height(20.dp))
                    // Globo de diálogo, sin tarjeta alrededor
                    // de Aurelio: solo su voz.
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(
                                RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 22.dp,
                                    bottomEnd = 22.dp,
                                    bottomStart = 22.dp
                                )
                            )
                            .background(
                                MaterialTheme.colorScheme
                                    .surfaceContainerHigh
                                    .copy(alpha = 0.94f)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme
                                    .outlineVariant,
                                RoundedCornerShape(
                                    topStart = 6.dp,
                                    topEnd = 22.dp,
                                    bottomEnd = 22.dp,
                                    bottomStart = 22.dp
                                )
                            )
                            .padding(
                                horizontal = 20.dp,
                                vertical = 16.dp
                            )
                    ) {
                        Text(
                            text = dialog.text,
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme
                                .onSurface,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            Row(
                horizontalArrangement =
                    Arrangement.spacedBy(8.dp)
            ) {
                repeat(dialogs.size) { i ->
                    Box(
                        modifier = Modifier
                            .size(
                                width = if (i == index) 32.dp
                                else 8.dp,
                                height = 8.dp
                            )
                            .clip(CircleShape)
                            .background(
                                if (i == index) {
                                    MaterialTheme.colorScheme
                                        .primary
                                } else {
                                    MaterialTheme.colorScheme
                                        .surfaceVariant
                                }
                            )
                    )
                }
            }

            Spacer(Modifier.height(24.dp))

            Button(
                onClick = { advance() },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text(
                    if (last) "¡Nos vemos adentro!" else "Siguiente",
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.height(12.dp))
        }

        // «Saltar» discreto arriba, fuera del bloque
        // centrado para no descentrarlo.
        TextButton(
            onClick = onFinish,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(end = 12.dp, top = 4.dp)
        ) {
            Text(
                "Saltar",
                color = MaterialTheme.colorScheme
                    .onSurfaceVariant
            )
        }
    }
}
