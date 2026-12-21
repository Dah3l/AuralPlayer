// Onboarding — presentación de características la primera vez
package com.aural.player.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
import kotlinx.coroutines.launch

private data class OnboardingPage(
    val icon: ImageVector,
    val title: String,
    val description: String,
    val auriPose: AuriPose,
    val auriText: String
)

private val pages = listOf(
    OnboardingPage(
        Icons.Default.MusicNote,
        "Tu música, sin ruido",
        "Un reproductor minimalista y elegante para tu biblioteca. Tus canciones, artistas y álbumes, siempre a mano.",
        AuriPose.BASE,
        "¡Hola! Soy Auri 🤖 Vivo aquí, pero sin hacer ruido. Te enseño la casa en un minuto."
    ),
    OnboardingPage(
        Icons.Default.Download,
        "Descarga de YouTube",
        "Busca cualquier canción en YouTube y descarga el audio directo a tu biblioteca. Rápido y sin complicaciones.",
        AuriPose.CELEBRATING,
        "¿Una canción que te gusta? La guardas y queda tuya, sin conexión y sin drama 🎧"
    ),
    OnboardingPage(
        Icons.Default.Favorite,
        "Tus playlists",
        "Favoritas, Descargas y todas las que crees. Organiza tu música como quieras.",
        AuriPose.BASE,
        "Favoritas, Descargas y las tuyas. Ordena como quieras: aquí manda tu gusto 😎"
    ),
    OnboardingPage(
        Icons.Default.PlayArrow,
        "Escucha a tu manera",
        "Temporizador de suspensión, velocidad de reproducción, modo oscuro y mucho más.",
        AuriPose.SLEEPING,
        "Temporizador, velocidad, modo oscuro… Tú pones la hora, yo apago la luz 🌙"
    ),
    OnboardingPage(
        Icons.Default.Mic,
        "¿Qué está sonando?",
        "Toca el micrófono y descubre qué canción suena a tu alrededor. Rápido y preciso.",
        AuriPose.BASE,
        "¿Suena algo y no sabes qué es? Toca el micrófono y lo cazamos 🎤"
    ),
    OnboardingPage(
        Icons.Default.Wifi,
        "Música en línea",
        "Busca canciones, artistas y álbumes y escúchalos al momento, sin descargar nada. Tu biblioteca y el mundo en línea, en la misma app.",
        AuriPose.OFFLINE,
        "Con conexión, el catálogo entero. Sin conexión, tu música guardada sigue sonando. Aquí no se para 🕯️"
    ),
    OnboardingPage(
        Icons.Default.Radio,
        "Emisoras",
        "Radios en vivo de Cuba y del mundo, con lo que está sonando ahora mismo.",
        AuriPose.CELEBRATING,
        "Radio de Cuba y del mundo, en vivo. A veces la mejor playlist es la que no armaste tú 📻"
    ),
    OnboardingPage(
        Icons.Default.Headphones,
        "Podcasts",
        "Sigue tus programas, entérate de los episodios nuevos y retoma donde ibas.",
        AuriPose.BASE,
        "Tus programas, episodios nuevos y retomas donde ibas. Yo te guardo el punto 🎙️"
    ),
    OnboardingPage(
        Icons.Default.Star,
        "Tu mood actual",
        "El Inicio aprende de lo que escuchas y te arma listas a tu medida. Tócalas y explora cada canción.",
        AuriPose.CELEBRATING,
        "El Inicio aprende de lo que escuchas. Sin espiarte: solo buen oído 😏"
    ),
    OnboardingPage(
        Icons.Default.Tune,
        "Ecualizador",
        "Ajusta el sonido a tu gusto con el ecualizador de 5 bandas y refuerzo de graves.",
        AuriPose.BASE,
        "Cinco bandas y refuerzo de graves. Afina el sonido… y a darle play. ¡Nos vemos adentro! 🎧"
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OnboardingScreen(
    onFinish: () -> Unit
) {
    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(Modifier.weight(0.5f))

        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(2f)
        ) { index ->
            val page = pages[index]
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
            ) {
                Box(
                    modifier = Modifier
                        .size(112.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        page.icon,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(52.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    page.title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    page.description,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        // Auri, siempre visible como asistente: su globo
        // cambia con cada página, con la personalidad de
        // la casa. Nunca tapa contenido ni botones: vive
        // en su propia fila entre el pager y los puntos.
        AnimatedContent(
            targetState = pagerState.currentPage,
            transitionSpec = {
                (fadeIn(tween(260)) +
                    slideInHorizontally(tween(260)) { it / 6 })
                    .togetherWith(
                        fadeOut(tween(180)) +
                            slideOutHorizontally(tween(180)) {
                                -it / 6
                            }
                    )
            },
            label = "auri_onboarding"
        ) { index ->
            val page = pages[index]
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuriImage(
                    pose = page.auriPose,
                    modifier = Modifier.size(112.dp)
                )
                Spacer(Modifier.width(4.dp))
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(
                            RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 18.dp,
                                bottomEnd = 18.dp,
                                bottomStart = 18.dp
                            )
                        )
                        .background(
                            MaterialTheme.colorScheme
                                .surfaceContainerHigh
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme
                                .outlineVariant,
                            RoundedCornerShape(
                                topStart = 4.dp,
                                topEnd = 18.dp,
                                bottomEnd = 18.dp,
                                bottomStart = 18.dp
                            )
                        )
                        .padding(
                            horizontal = 14.dp,
                            vertical = 12.dp
                        )
                ) {
                    Text(
                        text = page.auriText,
                        style = MaterialTheme.typography
                            .bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurface
                    )
                }
            }
        }

        Spacer(Modifier.height(20.dp))

        // Indicadores
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            repeat(pages.size) { i ->
                Box(
                    modifier = Modifier
                        .size(
                            width = if (i == pagerState.currentPage) 32.dp else 8.dp,
                            height = 8.dp
                        )
                        .clip(CircleShape)
                        .background(
                            if (i == pagerState.currentPage) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }

        Spacer(Modifier.height(24.dp))

        // Botones
        if (pagerState.currentPage < pages.size - 1) {
            Button(
                onClick = {
                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                },
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text("Siguiente", fontWeight = FontWeight.SemiBold)
            }
            TextButton(
                onClick = onFinish,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Text("Omitir")
            }
        } else {
            Button(
                onClick = onFinish,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 56.dp)
            ) {
                Text("Empezar", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.weight(0.5f))
    }
}
