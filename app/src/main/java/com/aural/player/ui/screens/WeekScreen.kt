// Pantalla "Estadísticas" (antes "Tu Top 10"): la UI vive en shared
// (paridad PC); aquí solo se conecta con el ViewModel, las portadas
// de Android y la tarjeta compartible de la tabla que se esté
// viendo (top canciones/artistas/álbumes o historial). (El archivo
// conserva el nombre WeekScreen.kt porque la pantalla nació como
// "Tu semana en Aural".)
package com.aural.player.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.data.SettingsStore
import com.aural.player.shared.StatRow
import com.aural.player.shared.StatsListKind
import com.aural.player.ui.components.CoverArt
import kotlinx.coroutines.launch

@Composable
fun Top10Screen(
    onBack: () -> Unit,
    viewModel: AuralViewModel,
    onOpenArtist: (String) -> Unit = {},
    onOpenAlbum: (String) -> Unit = {}
) {
    val context = LocalContext.current
    val settingsStore = remember(context) {
        SettingsStore(context)
    }
    val scope = rememberCoroutineScope()
    val stats by viewModel.statistics.collectAsStateWithLifecycle()
    val period by viewModel.statsPeriod.collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    val albumCovers by viewModel.albumCovers.collectAsStateWithLifecycle()

    // Foto de una fila de álbumes (1.5.2): la foto propia del
    // álbum si existe; si no, la portada de su canción más
    // reproducida por tiempo en el periodo (topSongId ya es esa
    // canción, con su portada personalizada si la tiene).
    fun albumRowCoverUri(songId: Long?): String? {
        val song = viewModel.statSong(songId)
        val own = song?.let {
            albumCovers[com.aural.player.data.albumCoverKey(it)]
        }
        return own ?: songId?.let { customCovers[it] } ?: song?.albumArtUri
    }
    val accent = MaterialTheme.colorScheme.primary

    // Compartir/guardar actúan sobre la tabla visible en ese
    // momento (la del dropdown), con sus filas del periodo.
    fun onStatsAction(
        saveLocally: Boolean,
        kind: StatsListKind,
        rows: List<StatRow>
    ) {
        val (cardTitle, cardSubtitle, fileName) = when (kind) {
            StatsListKind.SONGS -> Triple(
                "Mi Top 5 Canciones en Aural",
                "Las canciones que más has escuchado en Aural",
                "aural-top5-canciones.png"
            )
            StatsListKind.ARTISTS -> Triple(
                "Mi Top 5 Artistas en Aural",
                "Los artistas que más has escuchado en Aural",
                "aural-top5-artistas.png"
            )
            StatsListKind.ALBUMS -> Triple(
                "Mi Top 5 Álbumes en Aural",
                "Los álbumes que más has escuchado en Aural",
                "aural-top5-albumes.png"
            )
            StatsListKind.RECENT -> Triple(
                "Historial reciente",
                "Lo último que has escuchado en Aural",
                "aural-historial.png"
            )
        }
        scope.launch {
            try {
                // Miniaturas de las canciones de la tabla visible.
                val covers = rows.take(5)
                    .mapNotNull { it.topSongId }
                    .distinct()
                    .associateWith { songId ->
                        val song = viewModel.statSong(songId)
                        loadCardCoverBitmap(
                            context,
                            if (kind == StatsListKind.ALBUMS) {
                                albumRowCoverUri(songId)
                            } else {
                                customCovers[songId] ?: song?.albumArtUri
                            }
                        )
                    }
                val bitmap = captureCard(context) {
                    StatsTableCardContent(
                        title = cardTitle,
                        subtitle = cardSubtitle,
                        rows = rows,
                        covers = covers,
                        showRank = kind != StatsListKind.RECENT,
                        accentColor = accent
                    )
                }
                if (saveLocally) {
                    val uri = saveCardImageLocally(
                        context = context, bitmap = bitmap,
                        fileName = fileName
                    )
                    android.widget.Toast.makeText(
                        context,
                        if (uri != null) "Guardado en la galería"
                        else "No se pudo guardar",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                } else {
                    shareCardImage(
                        context = context, bitmap = bitmap,
                        fileName = fileName,
                        chooserTitle = "Compartir " +
                            cardTitle.lowercase()
                    )
                }
            } catch (e: Exception) {
                android.widget.Toast.makeText(
                    context, "No se pudo compartir",
                    android.widget.Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshStatistics()
    }

    BackHandler(onBack = onBack)
    Surface(
        modifier = Modifier.fillMaxSize().statusBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        com.aural.player.shared.StatisticsScreen(
            stats = stats,
            period = period,
            onPeriodChange = { viewModel.refreshStatistics(it) },
            onBack = onBack,
            onPlaySong = { viewModel.playStatSong(it) },
            onOpenArtist = onOpenArtist,
            onOpenAlbum = onOpenAlbum,
            cover = { songId ->
                val song = viewModel.statSong(songId)
                CoverArt(
                    uri = songId?.let { customCovers[it] } ?: song?.albumArtUri,
                    size = 44.dp,
                    cornerRadius = 8.dp
                )
            },
            albumCover = { songId ->
                CoverArt(
                    uri = albumRowCoverUri(songId),
                    size = 44.dp,
                    cornerRadius = 8.dp
                )
            },
            loadTrendsCache = {
                settingsStore.anonymousStatsTrendsCache()
            },
            saveTrendsCache = { json, fetchedAtMs ->
                settingsStore.saveAnonymousStatsTrendsCache(
                    json, fetchedAtMs
                )
            },
            extraContent = { kind, rows ->
                if (rows.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onStatsAction(false, kind, rows) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "Compartir " + when (kind) {
                                    StatsListKind.SONGS -> "top canciones"
                                    StatsListKind.ARTISTS -> "top artistas"
                                    StatsListKind.ALBUMS -> "top álbumes"
                                    StatsListKind.RECENT ->
                                        "historial reciente"
                                }
                            )
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onStatsAction(true, kind, rows) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Download, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Guardar imagen")
                        }
                        Spacer(Modifier.height(16.dp))
                    }
                }
            }
        )
    }
}
