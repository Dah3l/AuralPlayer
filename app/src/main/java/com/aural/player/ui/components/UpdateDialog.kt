// Diálogo de nueva versión disponible: tiles por tienda (solo icono).
package com.aural.player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aural.player.R
import com.aural.player.data.UpdateInfo

/** URLs de descarga por tienda. */
const val APKLIS_APP_URL = "https://apklis.cu/application/com.aural.player"
const val GITHUB_RELEASES_URL = "https://github.com/Dah3l/AuralPlayer/releases/latest"

/** Tienda de descarga con su logo oficial (drawable). */
private enum class DownloadStore(val url: String, val logoRes: Int) {
    APKLIS(APKLIS_APP_URL, R.drawable.logo_apklis),
    GITHUB(GITHUB_RELEASES_URL, R.drawable.logo_github),
}

/**
 * Aviso de actualización: título, versión con tamaño, novedades del
 * release en su cajón con scroll y un tile por tienda (Apklis y
 * GitHub), cada uno con SOLO el icono del sitio. Tamaño fijo
 * (320×500 dp) en cualquier teléfono.
 */
@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    onDownload: (String) -> Unit,
    onLater: () -> Unit
) {
    Dialog(onDismissRequest = onLater) {
        Surface(
            modifier = Modifier
                .width(320.dp)
                .height(500.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 8.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Nueva versión disponible",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = buildString {
                        append("Aural ${info.version} ya está lista")
                        info.apkSize?.let { append(" · $it") }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                info.novedades?.let { novedades ->
                    Spacer(Modifier.height(16.dp))
                    NovedadesBox(novedades)
                }
                Spacer(Modifier.weight(1f))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    DownloadStore.entries.forEach { store ->
                        StoreTile(
                            store = store,
                            onClick = { onDownload(store.url) }
                        )
                    }
                }
                Spacer(Modifier.height(16.dp))
                TextButton(onClick = onLater) {
                    Text("Más tarde")
                }
            }
        }
    }
}

/**
 * Cajón de novedades: alto fijo de 180 dp con scrollbar visible
 * cuando el texto excede el cajón (Compose no la dibuja por defecto).
 */
@Composable
private fun NovedadesBox(novedades: String) {
    val scrollState = rememberScrollState()
    var viewportPx by remember { mutableIntStateOf(0) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(180.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .onSizeChanged { viewportPx = it.height }
                    .verticalScroll(scrollState)
                    .padding(start = 16.dp, end = 24.dp, top = 12.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "Novedades",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                novedades.lines()
                    .map { it.trim().removePrefix("- ").removePrefix("• ").trim() }
                    .filter { it.isNotEmpty() }
                    .forEach { line ->
                        Text(
                            text = "• $line",
                            style = MaterialTheme.typography.bodyMedium
                        )
                        Spacer(Modifier.height(6.dp))
                    }
            }
            if (scrollState.maxValue > 0 && viewportPx > 0) {
                val trackPx = viewportPx.toFloat()
                val contentPx = viewportPx + scrollState.maxValue
                val thumbPx = (trackPx * viewportPx / contentPx)
                    .coerceAtLeast(24f)
                val thumbOffsetPx = (trackPx - thumbPx) *
                    (scrollState.value.toFloat() / scrollState.maxValue)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp)
                        .width(4.dp)
                        .fillMaxHeight()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.outlineVariant)
                    )
                    Box(
                        modifier = Modifier
                            .offset { IntOffset(0, thumbOffsetPx.roundToInt()) }
                            .width(4.dp)
                            .height(with(androidx.compose.ui.platform.LocalDensity.current) { thumbPx.toDp() })
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary)
                    )
                }
            }
        }
    }
}

/** Tile de tienda: el logo oficial, sin texto de enlace. */
@Composable
private fun StoreTile(store: DownloadStore, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(76.dp)
            .scale(if (isPressed) 0.92f else 1f)
            .clip(tileShape)
            // Borde sutil según el tema: en modo claro define el borde
            // del tile blanco de Uptodown; en oscuro apenas se nota.
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                tileShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(store.logoRes),
            contentDescription = store.name,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )
    }
}
