// Diálogo de nueva versión disponible: cabecera con icono y X,
// tarjeta de novedades protagonista y botones por tienda (Apklis
// principal relleno, GitHub fantasma), con check de silencio.
package com.aural.player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Download
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.aural.player.R
import com.aural.player.data.UpdateInfo
import kotlin.math.roundToInt

/** Texto de prueba del modal (solo debug, sin novedades reales). */
private const val DEBUG_NOVEDADES_PRUEBA = """Texto de prueba para ver el modal completo.
Así se ve la tarjeta de novedades con contenido real.
La lista se puede desplazar cuando el texto es largo.
La barra de desplazamiento aparece a la derecha.
Los botones de descarga quedan fijos debajo.
El tamaño de la descarga se muestra en su tile.
«Más tarde» cierra el aviso y vuelve a avisar en 3 días.
Con la casilla marcada, no vuelve a salir para esta versión.
Este texto solo existe en la versión de prueba.
En la versión final salen las novedades de verdad.
Fin del texto de prueba."""

/** URLs de descarga por tienda. */
const val APKLIS_APP_URL = "https://apklis.cu/application/com.aural.player"
const val GITHUB_RELEASES_URL = "https://github.com/Dah3l/AuralPlayer/releases/latest"

/**
 * Aviso de actualización: ancho adaptable hasta 360 dp y alto
 * según contenido (tope 640 dp), superficie sólida del tema.
 * Método principal: la actualización en la app —la guardada en
 * local si ya se descargó, o el parche delta si el manifiesto
 * trae uno para la versión instalada— en un botón grande y
 * único. La APK completa (tiles de Apklis/GitHub) solo se
 * enseña cuando no hay delta ni guardada, es decir, cuando el
 * usuario se saltó las tres versiones que cubre el manifiesto
 * delta: enseñarla junto al delta confunde, sobre todo con una
 * instalación ya guardada. Pie con el check «No mostrar más
 * para esta versión» junto a «Más tarde».
 */
@Composable
fun UpdateAvailableDialog(
    info: UpdateInfo,
    installedVersion: String,
    onDownload: (String) -> Unit,
    onLater: (Boolean) -> Unit,
    /** Actualizar dentro de la app (parche delta o APK completa). */
    onInstallInApp: (() -> Unit)? = null
) {
    var dontShowAgain by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { onLater(dontShowAgain) }) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 360.dp)
                .heightIn(max = 640.dp),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 0.dp
        ) {
            Column(
                modifier = Modifier.padding(20.dp)
            ) {
                // Cabecera: icono, título y datos, X de cierre.
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "Nueva versión disponible",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = info.version,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        val hasDelta = info.savedApk ||
                            !info.patchUrl.isNullOrBlank()
                        val headerSize = when {
                            info.savedApk &&
                                info.apkSizeBytes > 0L ->
                                formatTileSize(info.apkSizeBytes)
                            info.patchSize > 0L ->
                                formatTileSize(info.patchSize)
                            hasDelta -> null
                            info.apkSizeBytes > 0L ->
                                formatTileSize(info.apkSizeBytes)
                            else -> info.apkSize
                        }
                        headerSize?.let { size ->
                            Text(
                                text = when {
                                    info.savedApk ->
                                        "Ya descargada · ~$size"
                                    hasDelta ->
                                        "Actualización ligera · ~$size"
                                    else -> "Descarga de ~$size"
                                },
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "tienes la $installedVersion",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { onLater(dontShowAgain) }) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Cerrar",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(Modifier.height(14.dp))

                // En debug, sin novedades reales se muestra un
                // texto de prueba para ver el modal completo.
                val novedadesTexto = info.novedades
                    ?.takeIf { it.isNotBlank() }
                    ?: if (com.aural.player.BuildConfig.DEBUG) {
                        DEBUG_NOVEDADES_PRUEBA
                    } else {
                        null
                    }
                novedadesTexto?.let { novedades ->
                    NovedadesBox(novedades)
                    Spacer(Modifier.height(16.dp))
                }

                // Método principal: delta o guardada, botón
                // grande y único. La APK completa (Apklis /
                // GitHub) solo aparece sin delta ni guardada:
                // el usuario se saltó las tres versiones que
                // cubre el manifiesto delta.
                val installInApp = onInstallInApp
                val hasDeltaMethod = installInApp != null &&
                    (info.savedApk ||
                        !info.patchUrl.isNullOrBlank())
                if (hasDeltaMethod && installInApp != null) {
                    Button(
                        onClick = installInApp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp),
                        contentPadding = PaddingValues(
                            horizontal = 16.dp,
                            vertical = 12.dp
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Download,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (info.savedApk) {
                                "Instalar actualización guardada"
                            } else {
                                "Actualizar en la app"
                            },
                            style = MaterialTheme
                                .typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            softWrap = true,
                            modifier = Modifier.weight(
                                1f,
                                fill = false
                            )
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (info.savedApk) {
                            "Ya está en tu teléfono: se " +
                                "verifica antes de instalar, " +
                                "sin volver a descargarla."
                        } else {
                            "Solo baja lo que cambió, " +
                                "sin descargar la app entera."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                } else {
                    val darkTheme =
                        MaterialTheme.colorScheme.background.let {
                            android.graphics.Color.luminance(
                                android.graphics.Color.argb(
                                    (it.alpha * 255).toInt(),
                                    (it.red * 255).toInt(),
                                    (it.green * 255).toInt(),
                                    (it.blue * 255).toInt()
                                )
                            ) < 0.5f
                        }
                    Text(
                        text = "Descarga la versión completa:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement =
                            Arrangement.SpaceEvenly,
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        StoreTile(
                            logoRes = R.drawable.logo_apklis,
                            primary = true,
                            onClick = {
                                onDownload(APKLIS_APP_URL)
                            }
                        )
                        StoreTile(
                            logoRes = R.drawable.logo_github,
                            primary = false,
                            tintLogo = darkTheme,
                            onClick = {
                                onDownload(GITHUB_RELEASES_URL)
                            }
                        )
                        if (installInApp != null &&
                            !info.apkUrl.isNullOrBlank()
                        ) {
                            Column(
                                horizontalAlignment =
                                    Alignment.CenterHorizontally
                            ) {
                                IconTile(onClick = installInApp)
                                val tileSize = when {
                                    info.apkSizeBytes > 0L ->
                                        formatTileSize(
                                            info.apkSizeBytes
                                        )
                                    else -> info.apkSize
                                }
                                tileSize?.let {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = it,
                                        style = MaterialTheme
                                            .typography.labelSmall,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = dontShowAgain,
                        onCheckedChange = { dontShowAgain = it }
                    )
                    Text(
                        text = "No mostrar más para esta versión",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        onClick = { onLater(dontShowAgain) },
                        contentPadding = PaddingValues(
                            horizontal = 12.dp,
                            vertical = 8.dp
                        )
                    ) {
                        Text(
                            text = "Más tarde",
                            textAlign = TextAlign.Center,
                            softWrap = true
                        )
                    }
                }
            }
        }
    }
}

/**
 * Tarjeta de novedades: alto fijo de 248 dp con scrollbar fina y
 * visible solo cuando el texto excede la tarjeta.
 */
@Composable
private fun NovedadesBox(novedades: String) {
    val scrollState = rememberScrollState()
    var viewportPx by remember { mutableIntStateOf(0) }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(248.dp),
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
                        Row {
                            Text(
                                text = "•",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
            }
            if (scrollState.maxValue > 0 && viewportPx > 0) {
                val density = LocalDensity.current
                val trackPx = viewportPx - with(density) { 16.dp.toPx() }
                val contentPx = viewportPx + scrollState.maxValue
                val thumbPx = (trackPx * viewportPx / contentPx)
                    .coerceAtLeast(24f)
                val thumbOffsetPx = (trackPx - thumbPx) *
                    (scrollState.value.toFloat() / scrollState.maxValue)
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 6.dp, top = 8.dp, bottom = 8.dp)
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
                            .height(with(density) { thumbPx.toDp() })
                            .clip(RoundedCornerShape(2.dp))
                            .background(
                                MaterialTheme.colorScheme.onSurfaceVariant
                                    .copy(alpha = 0.5f)
                            )
                    )
                }
            }
        }
    }
}

/** Tamaño de descarga del tile: MB con un decimal, KB bajo 1 MB. */
private fun formatTileSize(bytes: Long): String =
    if (bytes < 1_000_000L) {
        String.format(
            java.util.Locale("es", "ES"), "%.0f KB", bytes / 1000.0
        )
    } else {
        String.format(
            java.util.Locale("es", "ES"), "%.1f MB", bytes / 1_000_000.0
        )
    }

/** Tile de actualización en la app: descarga delta sin salir. */
@Composable
private fun IconTile(onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(64.dp)
            .scale(if (isPressed) 0.92f else 1f)
            .clip(tileShape)
            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f))
            .border(
                1.dp,
                MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                tileShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Download,
            contentDescription = "Actualizar en la app",
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(28.dp)
        )
    }
}

/** Tile de tienda: 64 dp, logo contenido con padding, sin recorte. */
@Composable
private fun StoreTile(
    logoRes: Int,
    primary: Boolean,
    tintLogo: Boolean = false,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val tileShape = RoundedCornerShape(20.dp)
    Box(
        modifier = Modifier
            .size(64.dp)
            .scale(if (isPressed) 0.92f else 1f)
            .clip(tileShape)
            .background(
                if (primary) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
            .border(
                1.dp,
                if (primary) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
                tileShape
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(12.dp),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(logoRes),
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Fit,
            colorFilter = if (tintLogo) {
                ColorFilter.tint(MaterialTheme.colorScheme.onSurface)
            } else {
                null
            }
        )
    }
}
