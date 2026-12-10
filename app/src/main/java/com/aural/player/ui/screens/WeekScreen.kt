// Pantalla "Estadísticas" (antes "Tu Top 10"): la UI vive en shared
// (paridad PC); aquí solo se conecta con el ViewModel, las portadas
// de Android y la tarjeta compartible del Top 10. (El archivo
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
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
    val scope = rememberCoroutineScope()
    val topSongs by viewModel.topSongs.collectAsStateWithLifecycle()
    val stats by viewModel.statistics.collectAsStateWithLifecycle()
    val period by viewModel.statsPeriod.collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    val accent = MaterialTheme.colorScheme.primary

    fun onTop10Action(saveLocally: Boolean) {
        scope.launch {
            try {
                val bitmap = captureCard(context) {
                    Top10CardContent(topSongs = topSongs, accentColor = accent)
                }
                if (saveLocally) {
                    val uri = saveCardImageLocally(
                        context = context, bitmap = bitmap,
                        fileName = "aural-top10.png"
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
                        fileName = "aural-top10.png",
                        chooserTitle = "Compartir mi Top 10"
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
        viewModel.refreshTopSongs()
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
            extraContent = {
                if (topSongs.isNotEmpty()) {
                    Column(Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { onTop10Action(false) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Share, null)
                            Spacer(Modifier.width(8.dp))
                            Text("Compartir mi Top 10")
                        }
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onTop10Action(true) },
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
