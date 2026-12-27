// Secciones de Inicio PC con el mismo diseño que Android:
// Radio Aural (CUBA/INTERNACIONAL en vivo), Emisoras para ti y
// Sesión DJ. Copia del molde de LibraryScreen/LibrarySections.
package com.aural.player.shared

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/** Radio Aural del Inicio: CUBA e INTERNACIONAL con estado en vivo. */
@Composable
fun AuralStationsHomePc(radioJam: RadioJamController, active: Boolean = true, onOpenRadioJam: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val jamState by radioJam.state.collectAsState()
    val configured = radioJamConfigured()
    LaunchedEffect(active) {
        if (!active) return@LaunchedEffect
        radioJam.wakeWebBridge()
        while (true) {
            radioJam.refreshStations()
            delay(20_000L)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Radio Aural",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "Siempre abiertas",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Spacer(Modifier.height(8.dp))
        listOf("CUBA", "INTERNACIONAL").forEachIndexed { index, code ->
            if (index > 0) Spacer(Modifier.height(10.dp))
            val station = jamState.stations.firstOrNull { it.code.equals(code, ignoreCase = true) }
            val inThisStation = jamState.room?.code.equals(code, ignoreCase = true)
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.surfaceContainerLow)
                    .border(1.dp, scheme.outlineVariant, RoundedCornerShape(16.dp))
                    .clickable {
                        if (configured && !inThisStation) radioJam.joinRoom(code, "")
                        onOpenRadioJam()
                    }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CoverArt(
                    bitmap = rememberUrlImage(station?.nowPlayingCoverUrl?.takeIf { it.isNotBlank() }),
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 14.dp
                )
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = code,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = when {
                            !configured -> "Servidor no configurado todavía"
                            station == null && jamState.loadingStations -> "Cargando la estación…"
                            station == null && jamState.stationsError != null -> "Sin conexión con la radio ahora"
                            station == null -> "Toca para escuchar en directo"
                            else -> if (station.stationMode == "admin") {
                                "DJ en vivo · ${station.listeners} oyendo"
                            } else {
                                "Piloto automático · ${station.listeners} oyendo"
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                    val nowTitle = station?.nowPlayingTitle?.takeIf { it.isNotBlank() }
                    if (nowTitle != null) {
                        val nowArtist = station?.nowPlayingArtist?.takeIf { it.isNotBlank() }
                        Text(
                            text = if (nowArtist != null) "♪ $nowTitle — $nowArtist" else "♪ $nowTitle",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = scheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (station != null) {
                        Text(
                            text = "Estación abierta",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    if (station != null && jamState.stationsError == null) {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(scheme.primary)
                                .padding(horizontal = 8.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = "EN VIVO",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onPrimary,
                                maxLines = 1
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Box(
                        Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(scheme.primary)
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = if (inThisStation) "Sonando" else "Entrar",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onPrimary,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

/** «Emisoras para ti»: mismo molde que Android (tarjetas cuadradas 112 dp). */
@Composable
fun EmisorasParaTiPc(
    stations: List<PcHomeStation>,
    onOpen: (PcHomeStation) -> Unit,
    onSeeAll: () -> Unit
) {
    if (stations.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "Emisoras para ti",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )
            TextButton(onClick = onSeeAll) { Text("Ver todas") }
        }
        Spacer(Modifier.height(8.dp))
        HomeRowPc(Arrangement.spacedBy(12.dp), endPad = 16.dp) {
            items(stations, key = { it.url }) { station ->
                Column(Modifier.width(112.dp).clickable { onOpen(station) }) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(scheme.surfaceContainerLow),
                        contentAlignment = Alignment.Center
                    ) {
                        AuralIcon(
                            imageVector = LucideIcons.Music,
                            contentDescription = null,
                            tint = scheme.outline,
                            modifier = Modifier.size(32.dp)
                        )
                        val logo = rememberUrlImage(station.logo.takeIf { it.isNotBlank() })
                        if (logo != null) {
                            Image(
                                bitmap = logo,
                                contentDescription = "Logo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        station.name,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        station.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/** Tarjeta Sesión DJ de Android: pill, título y botón que arranca una lista nueva o detiene. */
@Composable
fun DjSessionCardPc(isActive: Boolean, onStart: () -> Unit, onStop: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    val primary = scheme.primary
    val onPrimary = scheme.onPrimary
    Box(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.verticalGradient(
                    listOf(primary.copy(alpha = 0.32f), scheme.surfaceContainerLow)
                )
            )
            .border(1.dp, primary.copy(alpha = 0.35f), RoundedCornerShape(24.dp))
            .padding(20.dp)
    ) {
        Box(
            Modifier
                .size(140.dp)
                .align(Alignment.TopEnd)
                .offset(x = 48.dp, y = (-48).dp)
                .background(primary.copy(alpha = 0.18f), CircleShape)
        )
        Column {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primary.copy(alpha = 0.16f))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                AuralIcon(
                    imageVector = LucideIcons.ListMusic,
                    contentDescription = null,
                    tint = primary,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "SESIÓN INFINITA",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = primary
                )
            }
            Spacer(Modifier.height(14.dp))
            Text(
                "Sesión DJ",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(4.dp))
            Text(
                "Que la música no pare",
                style = MaterialTheme.typography.bodyLarge,
                color = scheme.onSurfaceVariant
            )
            if (isActive) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(primary, CircleShape))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Sesión activa",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = primary
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(primary)
                    .clickable { if (isActive) onStop() else onStart() }
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                if (isActive) {
                    Box(Modifier.size(12.dp).background(onPrimary, RoundedCornerShape(2.dp)))
                } else {
                    AuralIcon(
                        imageVector = AuralIcons.Play,
                        contentDescription = null,
                        tint = onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (isActive) "Detener" else "Nueva sesión",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = onPrimary
                )
            }
        }
    }
}

/** Fila horizontal de Inicio PC con barra de desplazamiento visible
 *  (en Android no hay barra; el scroll es táctil). */
@Composable
fun HomeRowPc(
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(12.dp),
    endPad: Dp = 0.dp,
    content: LazyListScope.() -> Unit
) {
    val state = rememberLazyListState()
    Box(Modifier.fillMaxWidth()) {
        LazyRow(
            state = state,
            horizontalArrangement = horizontalArrangement,
            contentPadding = PaddingValues(end = endPad, bottom = 14.dp),
            content = content
        )
        LazyRowScrollbar(state, Modifier.align(Alignment.BottomCenter).fillMaxWidth())
    }
}
