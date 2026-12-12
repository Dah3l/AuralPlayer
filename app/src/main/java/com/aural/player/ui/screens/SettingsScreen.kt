// Pantalla de Ajustes (reestructurada 2026-12-11, luz verde de Dahel):
// Perfil arriba del todo y 6 secciones — Sonido, Datos y descargas,
// Letras, Apariencia, Biblioteca y datos, Acerca de Aural — con el
// valor actual a la derecha de cada fila y los atajos de siempre
// (menú ⋮, micrófono de letra, aA, lápiz de pestañas, menú del
// Now Playing) intactos en su sitio. Los bloques que se despliegan
// (fundido, Dynamic Aural) animan con fade corto, sin saltos.
package com.aural.player.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Backup
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Equalizer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FlashOn
import androidx.compose.material.icons.rounded.Folder
import androidx.compose.material.icons.rounded.FormatSize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.QueueMusic
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.data.LyricsSearch
import com.aural.player.data.installedVersionName
import com.aural.player.playback.EqualizerManager
import com.aural.player.ui.components.AlarmDialog
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.FeatureKeys
import com.aural.player.ui.components.ProfileFormDialog
import com.aural.player.ui.components.formatMonthDay
import com.aural.player.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onOpenEqualizer: () -> Unit,
    crossfadeEnabled: Boolean,
    onToggleCrossfade: () -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeSeconds: (Int) -> Unit,
    skipFadeEnabled: Boolean,
    onToggleSkipFade: () -> Unit,
    visualCrossfadeEnabled: Boolean,
    onToggleVisualCrossfade: () -> Unit,
    lyricGlowEnabled: Boolean,
    onToggleLyricGlow: () -> Unit,
    islandEnabled: Boolean,
    onToggleIsland: () -> Unit,
    islandAppearance: String,
    onIslandAppearance: (String) -> Unit,
    cometEnabled: Boolean,
    onToggleComet: () -> Unit,
    auralLightColor: String,
    onLightColorChange: (String) -> Unit,
    remindersEnabled: Boolean,
    onToggleReminders: () -> Unit,
    viewModel: AuralViewModel,
    // Atajos a pantallas que también viven en el menú ⋮: el ⋮
    // se queda como está; desde aquí son el sitio canónico.
    onOpenThemes: () -> Unit = {},
    onOpenDonate: () -> Unit = {},
    onOpenContact: () -> Unit = {},
    onCheckUpdate: () -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showHiddenFolders by remember { mutableStateOf(false) }
    var showIncludedFolders by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showDownloadQuality by remember { mutableStateOf(false) }
    var showStreamingQuality by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var showOffsetDialog by remember { mutableStateOf(false) }
    var showLyricSourceSheet by remember { mutableStateOf(false) }
    var showShortResolutionDialog by remember { mutableStateOf(false) }
    var showTabOrderDialog by remember { mutableStateOf(false) }
    var showSongsDefaultSort by remember { mutableStateOf(false) }
    var showArtistsDefaultSort by remember { mutableStateOf(false) }
    var showAlbumsDefaultSort by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    // Respaldo: exportar (crear archivo) e importar (elegir archivo).
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = viewModel.exportBackupJson()
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use {
                            it.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                    Toast.makeText(context, "Respaldo guardado", Toast.LENGTH_SHORT).show()
                } catch (e: Exception) {
                    Toast.makeText(
                        context, "No se pudo guardar el respaldo", Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                try {
                    val json = withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.use {
                            it.readBytes().toString(Charsets.UTF_8)
                        }
                    }
                    if (json.isNullOrBlank()) {
                        Toast.makeText(context, "El archivo está vacío", Toast.LENGTH_SHORT).show()
                    } else {
                        pendingImportJson = json
                    }
                } catch (e: Exception) {
                    Toast.makeText(
                        context, "No se pudo leer el archivo", Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

    // Subtítulo del despertador según su estado actual.
    val alarmState by viewModel.alarm.collectAsStateWithLifecycle()

    // Subtítulo del perfil según los datos guardados.
    val profileName by viewModel.userName.collectAsStateWithLifecycle()
    val profileBirthday by viewModel.birthday.collectAsStateWithLifecycle()
    val djMixEnabled by viewModel.djMixEnabled.collectAsStateWithLifecycle()
    val batterySaverPlayback by viewModel.batterySaverPlayback.collectAsStateWithLifecycle()
    val bpmMap by viewModel.bpmMap.collectAsStateWithLifecycle()
    val downloadQuality by viewModel.downloadQuality.collectAsStateWithLifecycle()
    val streamingQuality by viewModel.streamingQuality.collectAsStateWithLifecycle()
    val streamingWifiOnly by viewModel.streamingWifiOnly.collectAsStateWithLifecycle()
    val dataSaverEnabled by viewModel.dataSaverEnabled.collectAsStateWithLifecycle()
    // Funciones nuevas ya vistas (sin puntito).
    val seenFeatures by viewModel.seenFeatures.collectAsStateWithLifecycle()
    // Letras: valores actuales para sus filas.
    val lyricOffsetDefaultMs by viewModel.lyricOffsetDefaultMs
        .collectAsStateWithLifecycle()
    val autoTranslateLyrics by viewModel.autoTranslateLyrics
        .collectAsStateWithLifecycle()
    val lyricFontSizeSp by viewModel.lyricFontSizeSp
        .collectAsStateWithLifecycle()
    val lyricSourcePref by viewModel.lyricSourcePref
        .collectAsStateWithLifecycle()
    val lyricVideoResolutionWidth by viewModel.lyricVideoResolutionWidth
        .collectAsStateWithLifecycle()
    // Apariencia: tema, orden de pestañas y órdenes por defecto.
    val themeName by viewModel.appTheme.collectAsStateWithLifecycle()
    val tabOrder by viewModel.libraryTabOrder.collectAsStateWithLifecycle()
    val defaultSongsSort by viewModel.defaultSongsSort
        .collectAsStateWithLifecycle()
    val defaultArtistsSort by viewModel.defaultArtistsSort
        .collectAsStateWithLifecycle()
    val defaultAlbumsSort by viewModel.defaultAlbumsSort
        .collectAsStateWithLifecycle()
    // Velocidad: la del reproductor, la misma que el menú
    // del Now Playing (atajo) cambia.
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    // Normalizar volumen: el estado vive en EqualizerManager
    // (misma fuente que la pantalla del Ecualizador); aquí
    // solo se lee y se cambia, sin duplicarlo.
    val eqManager = remember { EqualizerManager }
    var loudnessOn by remember { mutableStateOf(eqManager.loudnessEnabled) }
    var loudnessGain by remember { mutableIntStateOf(eqManager.getLoudnessGainDb()) }
    val eqPresetLabel = run {
        val idx = eqManager.getCurrentPreset()
        if (idx >= 0) eqManager.presets.getOrNull(idx) else null
    }
    val themeLabel = run {
        try {
            AppTheme.valueOf(themeName).displayName
        } catch (e: Exception) {
            themeName
        }
    }
    val lyricSourceLabel = run {
        if (lyricSourcePref == LyricsSearch.SOURCE_AUTO) {
            "Auto"
        } else {
            LyricsSearch.sourceOption(lyricSourcePref)?.label ?: lyricSourcePref
        }
    }
    val lyricSourceDetail = LyricsSearch.sourceOption(lyricSourcePref)?.let {
        if (it.wordSync) "Palabra por palabra" else "Normal"
    }
    val profileSubtitle = run {
        // Locales: las propiedades delegadas no admiten smart cast.
        val name = profileName
        val bday = profileBirthday
        when {
            name.isNullOrBlank() -> "Añade tu nombre y tu cumpleaños"
            bday.isNullOrBlank() -> name
            else -> "$name · ${formatMonthDay(bday)}"
        }
    }
    val alarmSubtitle = run {
        val a = alarmState
        when {
            a == null || !a.enabled -> "Desactivado"
            a.repeatDaily -> "%d:%02d · Todos los días".format(a.hour, a.minute)
            else -> "%d:%02d · Solo una vez".format(a.hour, a.minute)
        }
    }

    // El botón atrás del sistema vuelve a la pantalla anterior.
    BackHandler(onBack = onBack)
    // Surface: da el fondo y el color de contenido para los textos
    // (sin Surface, LocalContentColor es negro y los títulos salían oscuros).
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        // Scrim hermano (detrás del contenido): bloquea los toques para que
        // no lleguen a la pantalla de debajo — mismo patrón que NowPlayingScreen.
        Box(Modifier.fillMaxSize()) {
            Box(
                Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown().consume()
                        }
                    }
            )
            Column(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    Icons.Rounded.ArrowBack, "Volver",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
            Text(
                text = "Ajustes",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 100.dp)) {
            // ---- Perfil: arriba del todo, tarjeta propia ----
            SettingsSection("Perfil", Icons.Rounded.Person)
            ProfileCard(
                name = profileName,
                birthday = profileBirthday,
                onClick = { showProfileDialog = true }
            )
            // ---- 1. Sonido ----
            SettingsSection("Sonido", Icons.Rounded.MusicNote)
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = "Ecualizador",
                subtitle = if (eqPresetLabel != null) {
                    "Preset: $eqPresetLabel"
                } else {
                    "5 bandas, presets y bajos"
                },
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onOpenEqualizer
            )
            SettingsRow(
                icon = Icons.Rounded.MusicNote,
                title = "Fundido entre canciones",
                subtitle = "La siguiente entra mientras la anterior se apaga",
                trailing = {
                    Switch(checked = crossfadeEnabled, onCheckedChange = { onToggleCrossfade() })
                },
                onClick = onToggleCrossfade
            )
            // Bloque del fundido: aparece y se va con fade corto
            // (250 ms) + desplegado, sin salto en la lista.
            AnimatedVisibility(
                visible = crossfadeEnabled,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.surfaceContainerLow)
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.outlineVariant,
                                RoundedCornerShape(16.dp)
                            )
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        Row(
                            Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Duración del fundido",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                "$crossfadeSeconds s",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Slider(
                            value = crossfadeSeconds.toFloat(),
                            onValueChange = { onCrossfadeSeconds(it.toInt()) },
                            valueRange = 1f..12f,
                            steps = 10
                        )
                    }
                    SettingsRow(
                        icon = Icons.Rounded.PlayArrow,
                        title = "Fundido al saltar de canción",
                        subtitle = "Apagado, el cambio es instantáneo",
                        trailing = {
                            Switch(
                                checked = skipFadeEnabled,
                                onCheckedChange = { onToggleSkipFade() }
                            )
                        },
                        onClick = onToggleSkipFade
                    )
                    SettingsRow(
                        icon = Icons.Rounded.MusicNote,
                        title = "Fundido visual de la portada",
                        subtitle = "La portada cambia con el mismo fundido",
                        trailing = {
                            Switch(
                                checked = visualCrossfadeEnabled,
                                onCheckedChange = { onToggleVisualCrossfade() }
                            )
                        },
                        onClick = onToggleVisualCrossfade
                    )
                }
            }
            SettingsRow(
                icon = Icons.Rounded.Speed,
                title = "Velocidad de reproducción",
                subtitle = speedLabel(playerState.playbackSpeed),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showSpeedDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Equalizer,
                title = "Normalizar volumen",
                subtitle = if (loudnessOn) {
                    "Iguala el volumen · +$loudnessGain dB"
                } else {
                    "Iguala el volumen entre canciones"
                },
                trailing = {
                    Switch(
                        checked = loudnessOn,
                        onCheckedChange = {
                            loudnessOn = it
                            eqManager.setLoudnessEnabled(it)
                        }
                    )
                },
                onClick = {
                    loudnessOn = !loudnessOn
                    eqManager.setLoudnessEnabled(loudnessOn)
                }
            )
            AnimatedVisibility(
                visible = loudnessOn,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Ganancia",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            "+$loudnessGain dB",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Slider(
                        value = loudnessGain.toFloat(),
                        onValueChange = {
                            loudnessGain = it.toInt()
                            eqManager.setLoudnessGainDb(loudnessGain)
                        },
                        valueRange = 0f..10f,
                        steps = 9
                    )
                }
            }
            SettingsRow(
                icon = Icons.Rounded.QueueMusic,
                title = "Mezcla DJ",
                subtitle = "Iguala el tempo y cambia los bajos al pasar de canción",
                trailing = {
                    Switch(
                        checked = djMixEnabled,
                        onCheckedChange = { viewModel.setDjMixEnabled(!djMixEnabled) }
                    )
                },
                onClick = { viewModel.setDjMixEnabled(!djMixEnabled) }
            )
            Text(
                "La mezcla DJ funciona con tu música guardada; en línea se usa el fundido.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            AnimatedVisibility(
                visible = djMixEnabled,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text(
                        "${bpmMap.size} canciones analizadas",
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        "El tempo se analiza en segundo plano mientras escuchas; sin BPM, la canción mezcla con el fundido normal.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            SettingsRow(
                icon = Icons.Rounded.QueueMusic,
                title = "Ahorro de batería en reproducción",
                subtitle = "Experimental: decodificación en el chip de audio",
                trailing = {
                    Switch(
                        checked = batterySaverPlayback,
                        onCheckedChange = {
                            viewModel.setBatterySaverPlayback(!batterySaverPlayback)
                        }
                    )
                },
                onClick = {
                    viewModel.setBatterySaverPlayback(!batterySaverPlayback)
                }
            )
            // ---- 2. Datos y descargas ----
            SettingsSection("Datos y descargas", Icons.Rounded.CloudDownload)
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "Calidad de descarga",
                subtitle = if (downloadQuality == "quality") "Calidad · 128 Kbps" else "Ahorro de datos · 48 Kbps",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showDownloadQuality = !showDownloadQuality }
            )
            AnimatedVisibility(
                visible = showDownloadQuality,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    DownloadQualityOption(
                        title = "Ahorro de datos",
                        subtitle = "48 Kbps · ~1 MB por canción de 3 min. Suenan bien y gastan poco.",
                        selected = downloadQuality != "quality",
                        onClick = { viewModel.setDownloadQuality("data_saver") }
                    )
                    DownloadQualityOption(
                        title = "Calidad",
                        subtitle = "128 Kbps · ~3 MB por canción de 3 min. Se escuchan mejor y gastan más datos.",
                        selected = downloadQuality == "quality",
                        onClick = { viewModel.setDownloadQuality("quality") }
                    )
                }
            }
            SettingsRow(
                icon = Icons.Rounded.PlayArrow,
                title = "Calidad de streaming",
                subtitle = if (streamingQuality == "quality") "Calidad · 128 Kbps" else "Ahorro de datos · 48 Kbps",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showStreamingQuality = !showStreamingQuality }
            )
            AnimatedVisibility(
                visible = showStreamingQuality,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerLow)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    DownloadQualityOption(
                        title = "Ahorro de datos",
                        subtitle = "48 Kbps · gasta menos datos al escuchar en línea.",
                        selected = streamingQuality != "quality",
                        onClick = { viewModel.setStreamingQuality("data_saver") }
                    )
                    DownloadQualityOption(
                        title = "Calidad",
                        subtitle = "128 Kbps · suena mejor y gasta más datos.",
                        selected = streamingQuality == "quality",
                        onClick = { viewModel.setStreamingQuality("quality") }
                    )
                }
            }
            SettingsRow(
                icon = Icons.Rounded.PlayArrow,
                title = "Streaming solo con Wi-Fi",
                subtitle = "No reproduce en línea con datos móviles",
                trailing = {
                    Switch(
                        checked = streamingWifiOnly,
                        onCheckedChange = { viewModel.setStreamingWifiOnly(!streamingWifiOnly) }
                    )
                },
                onClick = { viewModel.setStreamingWifiOnly(!streamingWifiOnly) }
            )
            SettingsRow(
                icon = Icons.Rounded.PlayArrow,
                title = "Ahorro de datos",
                subtitle = "Gasta menos datos al reproducir en línea",
                trailing = {
                    Switch(
                        checked = dataSaverEnabled,
                        onCheckedChange = {
                            viewModel.setDataSaverEnabled(!dataSaverEnabled)
                        }
                    )
                },
                onClick = { viewModel.setDataSaverEnabled(!dataSaverEnabled) }
            )
            Text(
                text = "Cada descarga puede elegir su calidad al descargarla, sin tocar la general.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            Text(
                text = "El streaming de YouTube puede variar según la región; con VPN la experiencia suele ser mejor.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            // ---- 3. Letras ----
            SettingsSection("Letras", Icons.Rounded.Mic)
            SettingsRow(
                icon = Icons.Rounded.FlashOn,
                title = "Destello en la letra",
                subtitle = "La letra brilla palabra por palabra",
                trailing = {
                    Switch(
                        checked = lyricGlowEnabled,
                        onCheckedChange = { onToggleLyricGlow() }
                    )
                },
                onClick = onToggleLyricGlow
            )
            SettingsRow(
                icon = Icons.Rounded.Tune,
                title = "Ajuste general de letra",
                subtitle = offsetLabel(lyricOffsetDefaultMs),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showOffsetDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.FormatSize,
                title = "Tamaño de la letra",
                subtitle = "$lyricFontSizeSp sp",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showFontSizeDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Mic,
                title = "Fuente de la letra",
                subtitle = if (lyricSourceDetail != null) {
                    "$lyricSourceLabel · $lyricSourceDetail"
                } else {
                    lyricSourceLabel
                },
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showLyricSourceSheet = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Translate,
                title = "Traducción automática",
                subtitle = "Al abrir una letra, si hay traducción",
                trailing = {
                    Switch(
                        checked = autoTranslateLyrics,
                        onCheckedChange = {
                            viewModel.setAutoTranslateLyrics(!autoTranslateLyrics)
                        }
                    )
                },
                onClick = {
                    viewModel.setAutoTranslateLyrics(!autoTranslateLyrics)
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Movie,
                title = "Resolución de Aural Shorts",
                subtitle = shortResolutionLabel(lyricVideoResolutionWidth),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showShortResolutionDialog = true }
            )
            // ---- 4. Apariencia ----
            SettingsSection("Apariencia", Icons.Rounded.Palette)
            SettingsRow(
                icon = Icons.Rounded.Brush,
                title = "Tema",
                subtitle = themeLabel,
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onOpenThemes
            )
            SettingsRow(
                icon = Icons.Rounded.PhoneAndroid,
                title = "Dynamic Aural",
                subtitle = "Píldora flotante con la música fuera de la app",
                trailing = {
                    Switch(checked = islandEnabled, onCheckedChange = { onToggleIsland() })
                },
                onClick = onToggleIsland
            )
            // Aspecto de Dynamic Aural: auto (según el tema) o classic (negra).
            AnimatedVisibility(
                visible = islandEnabled,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp)
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Spacer(Modifier.width(40.dp))
                            FilterChip(
                                selected = islandAppearance == "auto",
                                onClick = { onIslandAppearance("auto") },
                                label = { Text("Automático") },
                                leadingIcon = if (islandAppearance == "auto") {
                                    {
                                        Icon(
                                            Icons.Rounded.Check, null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor =
                                        MaterialTheme.colorScheme.primary,
                                    selectedLabelColor =
                                        MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor =
                                        MaterialTheme.colorScheme.onPrimary
                                )
                            )
                            FilterChip(
                                selected = islandAppearance == "classic",
                                onClick = { onIslandAppearance("classic") },
                                label = { Text("Clásico") },
                                leadingIcon = if (islandAppearance == "classic") {
                                    {
                                        Icon(
                                            Icons.Rounded.Check, null,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                } else null,
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor =
                                        MaterialTheme.colorScheme.primary,
                                    selectedLabelColor =
                                        MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor =
                                        MaterialTheme.colorScheme.onPrimary
                                )
                            )
                        }
                        Text(
                            text = if (islandAppearance == "auto")
                                "Sigue los colores de tu tema en el fondo y los elementos."
                            else
                                "Fondo negro con los acentos en el color primario de tu tema.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 56.dp, top = 4.dp)
                        )
                    }
                    // Aural Light: al mismo nivel que Dynamic Aural para que
                    // el toggle quede alineado al final del tile.
                    SettingsRow(
                        icon = Icons.Rounded.FlashOn,
                        title = "Aural Light",
                        subtitle = "Luz que recorre el borde de la píldora",
                        trailing = {
                            Switch(checked = cometEnabled, onCheckedChange = { onToggleComet() })
                        },
                        onClick = onToggleComet
                    )
                    // Color de Aural Light: auto (primario del tema) o el
                    // color de otro tema (p. ej. Sakura con Neon Prime).
                    AnimatedVisibility(
                        visible = cometEnabled,
                        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
                    ) {
                        Column {
                            Text(
                                text = "Color de Aural Light",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 56.dp, top = 8.dp, bottom = 8.dp)
                            )
                            FlowRow(
                                modifier = Modifier.padding(start = 56.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                FilterChip(
                                    selected = auralLightColor == "auto",
                                    onClick = { onLightColorChange("auto") },
                                    label = { Text("Auto") },
                                    leadingIcon = if (auralLightColor == "auto") {
                                        {
                                            Icon(
                                                Icons.Rounded.Check, null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    } else null,
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor =
                                            MaterialTheme.colorScheme.primary,
                                        selectedLabelColor =
                                            MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor =
                                            MaterialTheme.colorScheme.onPrimary
                                    )
                                )
                                for ((_, hex) in AuralLightColors) {
                                    AuralLightColorDot(
                                        hex = hex,
                                        selected = auralLightColor == hex,
                                        onClick = { onLightColorChange(hex) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            SettingsRow(
                icon = Icons.Rounded.DragHandle,
                title = "Orden de pestañas",
                subtitle = "Arrastra para reordenar",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showTabOrderDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Sort,
                title = "Orden de Canciones",
                subtitle = sortSubtitle(
                    defaultSongsSort.criterion.label,
                    defaultSongsSort.criterion.directionLabel(defaultSongsSort.reversed)
                ),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showSongsDefaultSort = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Sort,
                title = "Orden de Artistas",
                subtitle = sortSubtitle(
                    defaultArtistsSort.criterion.label,
                    defaultArtistsSort.criterion.directionLabel(defaultArtistsSort.reversed)
                ),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showArtistsDefaultSort = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Sort,
                title = "Orden de Álbumes",
                subtitle = sortSubtitle(
                    defaultAlbumsSort.criterion.label,
                    defaultAlbumsSort.criterion.directionLabel(defaultAlbumsSort.reversed)
                ),
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showAlbumsDefaultSort = true }
            )
            Text(
                text = "El orden de cada lista manda sobre este valor; si lo cambias en la lista, ese es el suyo.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
            )
            // ---- 5. Biblioteca y datos ----
            SettingsSection("Biblioteca y datos", Icons.Rounded.Folder)
            val includedFolders by viewModel.includedFolders.collectAsStateWithLifecycle()
            SettingsRow(
                icon = Icons.Rounded.Folder,
                title = "Solo estas carpetas",
                subtitle = if (includedFolders.isEmpty()) {
                    "Toda la biblioteca"
                } else {
                    "${includedFolders.size} carpetas en la biblioteca"
                },
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showIncludedFolders = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Folder,
                title = "Carpetas ocultas",
                subtitle = "Muestra las carpetas que ocultaste",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showHiddenFolders = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Backup,
                title = "Exportar respaldo",
                subtitle = "Playlists, favoritos, metadatos y portadas en un archivo",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (FeatureKeys.BACKUP !in seenFeatures) {
                            FeatureDot()
                            Spacer(Modifier.width(8.dp))
                        }
                        Icon(
                            Icons.Rounded.ChevronRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    viewModel.markFeatureSeen(FeatureKeys.BACKUP)
                    val date = java.text.SimpleDateFormat(
                        "yyyy-MM-dd", java.util.Locale.US
                    ).format(java.util.Date())
                    exportLauncher.launch("aural-respaldo-$date.json")
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Restore,
                title = "Importar respaldo",
                subtitle = "Restaura tus datos desde un archivo guardado",
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (FeatureKeys.BACKUP !in seenFeatures) {
                            FeatureDot()
                            Spacer(Modifier.width(8.dp))
                        }
                        Icon(
                            Icons.Rounded.ChevronRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    viewModel.markFeatureSeen(FeatureKeys.BACKUP)
                    importLauncher.launch(arrayOf("application/json"))
                }
            )
            SettingsRow(
                icon = Icons.Rounded.Notifications,
                title = "Recordatorios",
                subtitle = "Racha, cumpleaños y tu semana; máximo 1 al día",
                trailing = {
                    Switch(
                        checked = remindersEnabled,
                        onCheckedChange = { onToggleReminders() }
                    )
                },
                onClick = onToggleReminders
            )
            SettingsRow(
                icon = Icons.Rounded.Alarm,
                title = "Despertador",
                subtitle = alarmSubtitle,
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (FeatureKeys.ALARM !in seenFeatures) {
                            FeatureDot()
                            Spacer(Modifier.width(8.dp))
                        }
                        Icon(
                            Icons.Rounded.ChevronRight, null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                onClick = {
                    viewModel.markFeatureSeen(FeatureKeys.ALARM)
                    showAlarmDialog = true
                }
            )
            // ---- 6. Acerca de Aural ----
            SettingsSection("Acerca de Aural", Icons.Rounded.Info)
            SettingsRow(
                icon = Icons.Rounded.Download,
                title = "Buscar actualizaciones",
                subtitle = "Versión ${installedVersionName(context)}",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onCheckUpdate
            )
            SettingsRow(
                icon = Icons.Rounded.Favorite,
                title = "Apoyar a Aural",
                subtitle = "Apoya el proyecto",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onOpenDonate
            )
            SettingsRow(
                icon = Icons.Rounded.Email,
                title = "Contacto",
                subtitle = "WhatsApp, correo e Instagram",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = onOpenContact
            )
            SettingsRow(
                icon = Icons.Rounded.Info,
                title = "Acerca de AuralPlayer",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showAboutDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Description,
                title = "Licencia",
                subtitle = "GPL-3.0",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = { showLicenseDialog = true }
            )
            SettingsRow(
                icon = Icons.Rounded.Code,
                title = "Repositorio en GitHub",
                subtitle = "github.com/Dah3l/AuralPlayer",
                trailing = {
                    Icon(
                        Icons.Rounded.ChevronRight, null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                onClick = {
                    context.startActivity(
                        Intent(
                            Intent.ACTION_VIEW,
                            Uri.parse("https://github.com/Dah3l/AuralPlayer")
                        )
                    )
                }
            )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
    }

    // ---- Velocidad de reproducción (mismo diálogo que el
    // menú del Now Playing: 0.5x–2x, 1x = Normal) ----
    if (showSpeedDialog) {
        AlertDialog(
            onDismissRequest = { showSpeedDialog = false },
            title = { Text("Velocidad de reproducción") },
            text = {
                Column {
                    listOf(0.5f, 0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.playback.setPlaybackSpeed(speed)
                                    showSpeedDialog = false
                                }
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = playerState.playbackSpeed == speed,
                                onClick = {
                                    viewModel.playback.setPlaybackSpeed(speed)
                                    showSpeedDialog = false
                                }
                            )
                            Text(
                                speedLabel(speed),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (playerState.playbackSpeed == speed) {
                                    FontWeight.Bold
                                } else {
                                    FontWeight.Normal
                                },
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSpeedDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // ---- Tamaño de la letra (mismo rango que el botón aA:
    // 16–32 sp, se guarda en vivo como el fundido) ----
    if (showFontSizeDialog) {
        var draft by remember(lyricFontSizeSp) {
            mutableFloatStateOf(lyricFontSizeSp.toFloat())
        }
        AlertDialog(
            onDismissRequest = { showFontSizeDialog = false },
            title = { Text("Tamaño de la letra") },
            text = {
                Column {
                    Text(
                        "Así se verá el verso activo",
                        fontSize = draft.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    Slider(
                        value = draft,
                        onValueChange = {
                            draft = it
                            viewModel.setLyricFontSizeSp(it.toInt())
                        },
                        valueRange = 16f..32f,
                        steps = 15
                    )
                    Row(Modifier.fillMaxWidth()) {
                        Text(
                            "Pequeña",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            "Grande",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showFontSizeDialog = false }) { Text("Listo") }
            }
        )
    }

    // ---- Ajuste general de letra: mismo diálogo que el de
    // la canción, con la nota de a quién aplica ----
    if (showOffsetDialog) {
        LyricOffsetDialog(
            offsetMs = lyricOffsetDefaultMs,
            onOffsetChange = { viewModel.setLyricOffsetDefaultMs(it) },
            onDismiss = { showOffsetDialog = false },
            lyricGlowEnabled = lyricGlowEnabled,
            onToggleLyricGlow = onToggleLyricGlow,
            note = "Aplica a las canciones sin ajuste propio; " +
                "el ajuste por canción sigue mandando."
        )
    }

    // ---- Fuente de la letra: la misma hoja del micrófono ----
    if (showLyricSourceSheet) {
        LyricSourceSheet(
            pref = lyricSourcePref,
            onSelect = { sourceId ->
                // Sin canción en contexto: solo se guarda la
                // preferencia global; la letra que suena la
                // aplica al cambiar de canción o al rebuscar.
                viewModel.setLyricSource(sourceId, null)
                showLyricSourceSheet = false
            },
            onDismiss = { showLyricSourceSheet = false }
        )
    }

    // ---- Resolución de Aural Shorts: mismo selector que la
    // hoja del video (540/720/1080, 720 recomendada) ----
    if (showShortResolutionDialog) {
        AlertDialog(
            onDismissRequest = { showShortResolutionDialog = false },
            title = { Text("Resolución de Aural Shorts") },
            text = {
                Column {
                    DownloadQualityOption(
                        title = "540 × 960",
                        subtitle = "Compacta, pesa menos.",
                        selected = lyricVideoResolutionWidth == 540,
                        onClick = {
                            viewModel.setLyricVideoResolutionWidth(540)
                            showShortResolutionDialog = false
                        }
                    )
                    DownloadQualityOption(
                        title = "720 × 1280",
                        subtitle = "Recomendada para WhatsApp.",
                        selected = lyricVideoResolutionWidth == 720,
                        onClick = {
                            viewModel.setLyricVideoResolutionWidth(720)
                            showShortResolutionDialog = false
                        }
                    )
                    DownloadQualityOption(
                        title = "1080 × 1920",
                        subtitle = "HD, pesa más.",
                        selected = lyricVideoResolutionWidth == 1080,
                        onClick = {
                            viewModel.setLyricVideoResolutionWidth(1080)
                            showShortResolutionDialog = false
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showShortResolutionDialog = false }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // ---- Orden de pestañas: mismo diálogo del lápiz ----
    if (showTabOrderDialog) {
        TabCustomizerDialog(
            currentOrder = tabOrder,
            onDismiss = { showTabOrderDialog = false },
            onConfirm = { newOrder ->
                viewModel.setLibraryTabOrder(newOrder)
                showTabOrderDialog = false
            }
        )
    }

    // ---- Órdenes por defecto: las mismas hojas de cada
    // lista; aquí guardan el valor por defecto, no el de
    // una lista concreta ----
    if (showSongsDefaultSort) {
        SongsSortSheet(
            sort = defaultSongsSort,
            onSelect = {
                viewModel.setDefaultSongsSort(it)
                showSongsDefaultSort = false
            },
            onDismiss = { showSongsDefaultSort = false }
        )
    }
    if (showArtistsDefaultSort) {
        ArtistsSortSheet(
            sort = defaultArtistsSort,
            onSelect = {
                viewModel.setDefaultArtistsSort(it)
                showArtistsDefaultSort = false
            },
            onDismiss = { showArtistsDefaultSort = false }
        )
    }
    if (showAlbumsDefaultSort) {
        AlbumsSortSheet(
            sort = defaultAlbumsSort,
            onSelect = {
                viewModel.setDefaultAlbumsSort(it)
                showAlbumsDefaultSort = false
            },
            onDismiss = { showAlbumsDefaultSort = false }
        )
    }

    // ---- Diálogo del despertador ----
    if (showAlarmDialog) {
        AlarmDialog(
            viewModel = viewModel,
            onDismiss = { showAlarmDialog = false }
        )
    }

    // ---- Diálogo del perfil (nombre y cumpleaños) ----
    if (showProfileDialog) {
        ProfileFormDialog(
            initialName = profileName ?: "",
            initialBirthday = profileBirthday,
            title = "Tu perfil",
            subtitle = "Tu nombre personaliza el saludo y tu cumpleaños " +
                "merece una felicitación. Todo queda guardado solo en tu teléfono.",
            confirmLabel = "Guardar",
            showSkip = false,
            showDelete = !profileName.isNullOrBlank(),
            onSkip = {},
            onDelete = {
                showProfileDialog = false
                viewModel.clearUserProfile()
                Toast.makeText(context, "Datos borrados", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { showProfileDialog = false },
            onConfirm = { name, md ->
                showProfileDialog = false
                viewModel.saveUserProfile(name, md)
            }
        )
    }

    // ---- Confirmación de importar respaldo ----
    if (pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Importar respaldo") },
            text = {
                Text(
                    "Esto reemplaza tus playlists, favoritos, metadatos y " +
                        "ajustes actuales con los del respaldo. ¿Continuar?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val json = pendingImportJson
                    pendingImportJson = null
                    scope.launch {
                        val ok = viewModel.importBackupJson(json ?: "")
                        Toast.makeText(
                            context,
                            if (ok) "Respaldo importado" else "Archivo no válido",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }) { Text("Importar") }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) { Text("Cancelar") }
            }
        )
    }

    // ---- Solo estas carpetas ----
    if (showIncludedFolders) {
        val allFolders by viewModel.allFoldersFlow.collectAsStateWithLifecycle()
        val included by viewModel.includedFolders.collectAsStateWithLifecycle()
        var chosen by remember(included, allFolders) {
            mutableStateOf(included.toMutableSet())
        }
        AlertDialog(
            onDismissRequest = { showIncludedFolders = false },
            title = { Text("Solo estas carpetas") },
            text = {
                Column {
                    Text(
                        "Marca las carpetas que quieres en la biblioteca. " +
                            "Si no marcas ninguna, se muestra toda. " +
                            "Las carpetas ocultas siguen fuera.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    if (allFolders.isEmpty()) {
                        Text("No hay carpetas con canciones.")
                    } else {
                        LazyColumn(modifier = Modifier.height(320.dp)) {
                            items(allFolders, key = { it.path }) { folder ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Checkbox(
                                        checked = folder.path in chosen,
                                        onCheckedChange = { checked ->
                                            chosen = chosen.toMutableSet().apply {
                                                if (checked) add(folder.path)
                                                else remove(folder.path)
                                            }
                                        }
                                    )
                                    Column(Modifier.weight(1f)) {
                                        Text(
                                            folder.displayName,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            "${folder.songs.size} canciones",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setIncludedFolders(chosen.toSet())
                    showIncludedFolders = false
                }) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(onClick = { showIncludedFolders = false }) {
                    Text("Cancelar")
                }
            }
        )
    }

    // ---- Carpetas ocultas ----
    if (showHiddenFolders) {
        val hidden by viewModel.hiddenFolders.collectAsStateWithLifecycle()
        AlertDialog(
            onDismissRequest = { showHiddenFolders = false },
            title = { Text("Carpetas ocultas") },
            text = {
                if (hidden.isEmpty()) {
                    Text("No hay carpetas ocultas. Mantén pulsada una carpeta en la pestaña Carpetas para ocultarla.")
                } else {
                    LazyColumn(modifier = Modifier.height(280.dp)) {
                        items(hidden.toList(), key = { it }) { path ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = path.ifBlank { "Desconocida" },
                                    modifier = Modifier.weight(1f),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    style = MaterialTheme.typography.bodyMedium
                                )
                                TextButton(onClick = {
                                    viewModel.toggleHiddenFolder(path)
                                }) { Text("Mostrar") }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showHiddenFolders = false }) { Text("Cerrar") }
            }
        )
    }

    // ---- Diálogo de licencia ----
    if (showLicenseDialog) {
        AlertDialog(
            onDismissRequest = { showLicenseDialog = false },
            title = { Text("Licencia") },
            text = {
                Text(
                    "AuralPlayer es software libre bajo la GNU General Public " +
                        "License v3.0.\n\nPuedes usar, modificar y compartir " +
                        "esta app libremente, siempre que cualquier versión " +
                        "distribuida mantenga esta misma licencia y el código " +
                        "fuente disponible.\n\nCopyright (C) 2026 Dahel"
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicenseDialog = false }) { Text("Cerrar") }
            }
        )
    }

    // ---- Diálogo acerca de ----
    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            title = { Text("Acerca de AuralPlayer") },
            text = {
                Text(
                    "AuralPlayer — tu música, sin ruido.\n\n" +
                        "Reproductor minimalista con descargas de YouTube, " +
                        "letras sincronizadas, ecualizador, reconocimiento de " +
                        "canciones estilo Shazam y 18 temas para hacerlo tuyo.\n\n" +
                        "Versión ${installedVersionName(context)}\nHecho con ❤️ y Jetpack Compose"
                )
            },
            confirmButton = {
                TextButton(onClick = { showAboutDialog = false }) { Text("Cerrar") }
            }
        )
    }
}

/** Etiqueta de la velocidad: 1x es Normal, el resto su valor. */
private fun speedLabel(speed: Float): String =
    if (speed == 1f) "1x · Normal" else "${speed}x"

/** Etiqueta del ajuste de letra: 0 = sin ajuste. */
private fun offsetLabel(offsetMs: Int): String =
    if (offsetMs == 0) "0 ms · sin ajuste" else "%+d ms".format(offsetMs)

/** Etiqueta de la resolución del Short: 720 es la de WhatsApp. */
private fun shortResolutionLabel(width: Int): String = when (width) {
    540 -> "540 × 960 · compacta"
    1080 -> "1080 × 1920 · HD"
    else -> "720 × 1280 · WhatsApp"
}

/** Subtítulo de un orden por defecto: criterio + dirección. */
private fun sortSubtitle(criterionLabel: String, directionLabel: String): String =
    "$criterionLabel · $directionLabel"

/** Tarjeta de perfil: inicial en círculo, nombre y
 *  cumpleaños, flecha al diálogo de siempre. */
@Composable
private fun ProfileCard(
    name: String?,
    birthday: String?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .heightIn(min = 72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            if (name.isNullOrBlank()) {
                Icon(
                    Icons.Rounded.Person, contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(28.dp)
                )
            } else {
                Text(
                    name.trim().first().uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                if (name.isNullOrBlank()) "Tu perfil" else name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                if (birthday.isNullOrBlank()) {
                    "Añade tu nombre y tu cumpleaños"
                } else {
                    "Cumpleaños: ${formatMonthDay(birthday)}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            Icons.Rounded.ChevronRight, null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun DownloadQualityOption(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(selected = selected, onClick = onClick)
        Column(Modifier.weight(1f).padding(start = 8.dp)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsSection(title: String, icon: ImageVector? = null) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(start = 16.dp, top = 24.dp, bottom = 8.dp)
    ) {
        if (icon != null) {
            Icon(
                icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            // Altura mínima, no fija: si el subtítulo ocupa dos líneas
            // (como el de Exportar respaldo), la fila crece en vez de
            // cortar el texto.
            .heightIn(min = 72.dp)
            .let { if (onClick != null) it.clickable(onClick = onClick) else it }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            icon, contentDescription = null,
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.width(16.dp))
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        trailing?.invoke()
    }
}

/** Paleta de Aural Light: los primarios más vivos de los temas. */
private val AuralLightColors = listOf(
    "Sakura" to "#FF4D8D",
    "Neón" to "#00F0FF",
    "Bosque" to "#2ED3B7",
    "Océano" to "#4DA6FF",
    "Atardecer" to "#FFFF8C42",
    "Navidad" to "#E63946",
    "Medianoche" to "#9D7BFF",
    "Sakura noche" to "#FF6FA5",
    "Azul royal" to "#014BAA",
    "Naranja" to "#EC5E27"
)

/** Punto de color de Aural Light: borde + marca cuando está elegido. */
@Composable
private fun AuralLightColorDot(
    hex: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val colorInt = android.graphics.Color.parseColor(hex)
    val color = Color(colorInt)
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(color)
            .border(
                2.dp,
                if (selected) MaterialTheme.colorScheme.onSurface
                else Color.Transparent,
                CircleShape
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (selected) {
            Icon(
                Icons.Rounded.Check, null,
                // Marca oscura sobre colores claros y blanca sobre oscuros.
                tint = if (android.graphics.Color.luminance(colorInt) > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
