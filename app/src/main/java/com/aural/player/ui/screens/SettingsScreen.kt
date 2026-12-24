// Pantalla de Ajustes (reestructurada 2026-12-11, correcciones de Dahel
// tras probarla: cada sección es su PROPIA PANTALLA dentro de Ajustes).
// Raíz: Perfil arriba (abre «Tu perfil»: foto, nombre,
// cumpleaños y artistas seguidos) + 7 filas de sección
// (Sonido y reproducción,
// Datos y descargas, Letras, Apariencia, Biblioteca y datos,
// Privacidad, Acerca de Aural), cada una con subtítulo-resumen de
// lo que va dentro (no el
// valor actual de una opción). Cada fila abre su pantalla; atrás (flecha o sistema) cae en
// la lista raíz de Ajustes, nunca en Home. Temas se recicla como
// pantalla interna: desde Apariencia, atrás cae en Apariencia/Ajustes.
// Sin «Normalizar volumen» (solo en el Ecualizador), sin «Velocidad»
// (solo en el menú del Now Playing) y sin ajuste general de letra
// (solo el ajuste por canción ±10 s, que sigue mandando).
package com.aural.player.ui.screens

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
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
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.Checkbox
import androidx.compose.material3.RadioButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Surface
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import kotlinx.coroutines.delay
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aural.player.data.AffiliateArtistsRepository
import com.aural.player.data.FollowedArtistMeta
import com.aural.player.data.LyricsSearch
import com.aural.player.data.affiliateFollowKey
import com.aural.player.data.installedVersionName
import com.aural.player.shared.ANONYMOUS_STATS_DEBUG_NOTE
import com.aural.player.shared.ANONYMOUS_STATS_PRIVACY_TEXT
import com.aural.player.shared.ANONYMOUS_STATS_TITLE
import com.aural.player.playback.EqualizerManager
import com.aural.player.ui.components.AlarmDialog
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
import com.aural.player.ui.components.navBackSpec
import com.aural.player.ui.components.navForwardSpec
import com.aural.player.ui.components.navOverlayEnter
import com.aural.player.ui.components.navOverlayExit
import com.aural.player.ui.components.PageTouchScrim
import com.aural.player.ui.components.FeatureDot
import com.aural.player.ui.components.FeatureKeys
import com.aural.player.ui.components.CropImageDialog
import com.aural.player.ui.components.MoodSelector
import com.aural.player.ui.components.ProfileFormDialog
import com.aural.player.ui.components.saveCroppedCover
import com.aural.player.ui.components.formatMonthDay
import com.aural.player.ui.theme.AppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.aural.player.shared.LucideIcons
import androidx.compose.foundation.Image
import androidx.compose.ui.res.painterResource
import com.aural.player.data.AppIconManager
import com.aural.player.data.AuralAppIcon
import com.aural.player.data.SettingsStore
import com.aural.player.shared.AuralIcons
import com.aural.player.shared.AuralIcon
import com.aural.player.shared.AuralIconStyle
import com.aural.player.shared.AuralIconStyleState
import com.aural.player.shared.PixelartIcons
import com.aural.player.shared.SolarIcons
import com.aural.player.shared.StickerIcons

/** Las 7 secciones de Ajustes, cada una con su pantalla propia. */
private enum class SettingsSection {
    PROFILE, SOUND, DATA, LYRICS, APPEARANCE, LIBRARY, PRIVACY, ABOUT
}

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
    // Tema YA NO va por aquí: se recicla como pantalla interna
    // (desde Apariencia, atrás cae en Apariencia/Ajustes).
    onOpenDonate: () -> Unit = {},
    onOpenContact: () -> Unit = {},
    onCheckUpdate: () -> Unit = {},
    /** Abrir el perfil de un artista seguido (local/online/afiliado). */
    onOpenFollowedArtist: (FollowedArtistMeta) -> Unit = {}
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showHiddenFolders by remember { mutableStateOf(false) }
    var showIncludedFolders by remember { mutableStateOf(false) }
    var showLicenseDialog by remember { mutableStateOf(false) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showAlarmDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showFontSizeDialog by remember { mutableStateOf(false) }
    var showLyricSourceSheet by remember { mutableStateOf(false) }
    var showShortResolutionDialog by remember { mutableStateOf(false) }
    var showTabOrderDialog by remember { mutableStateOf(false) }
    var showSongsDefaultSort by remember { mutableStateOf(false) }
    var showArtistsDefaultSort by remember { mutableStateOf(false) }
    var showAlbumsDefaultSort by remember { mutableStateOf(false) }
    var pendingImportJson by remember { mutableStateOf<String?>(null) }
    // Pila interna de Ajustes: null = lista raíz; si no, la
    // sección abierta. Atrás cae siempre en la raíz, nunca en Home.
    var section by remember { mutableStateOf<SettingsSection?>(null) }
    // Buscador de la raíz de Ajustes (extra): filtra el
    // índice de ajustes reales y abre su sección.
    var settingsQuery by remember { mutableStateOf("") }
    // Destino del buscador: al tocar un resultado se abre
    // su sección, la fila se desplaza a la vista y queda
    // resaltada unos segundos (no solo abre la sección).
    var highlightTitle by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(highlightTitle) {
        if (highlightTitle != null) {
            delay(4_000L)
            highlightTitle = null
        }
    }
    // Temas como pantalla interna (desde Apariencia): atrás
    // cierra Temas y deja ver Apariencia, nunca Home.
    var showThemesInternal by remember { mutableStateOf(false) }
    // Scroll propio por sección: al volver a la raíz (o a una
    // sección) la lista queda donde estaba, como en Biblioteca.
    val sectionScrollStates = remember {
        mutableMapOf<SettingsSection?, ScrollState>()
    }
    val themesGridState = rememberLazyGridState()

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
    val followedArtistsCount by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val profileName by viewModel.userName.collectAsStateWithLifecycle()
    val profileBirthday by viewModel.birthday.collectAsStateWithLifecycle()
    val profilePhoto by viewModel.profilePhoto.collectAsStateWithLifecycle()
    // Funciones nuevas ya vistas (sin puntito).
    val seenFeatures by viewModel.seenFeatures.collectAsStateWithLifecycle()
    // Letras: valores actuales para sus filas.
    val autoTranslateLyrics by viewModel.autoTranslateLyrics
        .collectAsStateWithLifecycle()
    val lyricApproxGlowEnabled by viewModel
        .lyricApproxGlowEnabled.collectAsStateWithLifecycle()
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
    // Biblioteca: carpetas incluidas (para su sección).
    val includedFolders by viewModel.includedFolders.collectAsStateWithLifecycle()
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
    val alarmSubtitle = run {
        val a = alarmState
        when {
            a == null || !a.enabled -> "Desactivado"
            a.repeatDaily -> "%d:%02d · Todos los días".format(a.hour, a.minute)
            else -> "%d:%02d · Solo una vez".format(a.hour, a.minute)
        }
    }
    val versionName = installedVersionName(context)
    val sectionTitle = when (section) {
        SettingsSection.PROFILE -> "Tu perfil"
        SettingsSection.SOUND -> "Sonido y reproducción"
        SettingsSection.DATA -> "Datos y descargas"
        SettingsSection.LYRICS -> "Letras"
        SettingsSection.APPEARANCE -> "Apariencia"
        SettingsSection.LIBRARY -> "Biblioteca y datos"
        SettingsSection.PRIVACY -> "Privacidad"
        SettingsSection.ABOUT -> "Acerca de Aural"
        null -> "Ajustes"
    }

    // Atrás del sistema: primero cierra Temas, luego la
    // sección (a la raíz de Ajustes) y solo al final sale.
    BackHandler {
        when {
            showThemesInternal -> showThemesInternal = false
            section != null -> {
                section = null
                highlightTitle = null
            }
            else -> onBack()
        }
    }
    // Surface: da el fondo y el color de contenido para los textos
    // (sin Surface, LocalContentColor es negro y los títulos salían oscuros).
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding(),
        color = MaterialTheme.colorScheme.background
    ) {
        CompositionLocalProvider(
            LocalSettingsSearchHighlight provides highlightTitle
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
                    IconButton(
                        onClick = {
                            if (section != null) {
                                section = null
                                highlightTitle = null
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        AuralIcon(
                            LucideIcons.ArrowLeft, "Volver",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Text(
                        text = sectionTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                // Animación de navegación (como WhatsApp):
                // entrar en una sección desliza desde la
                // derecha; volver a la raíz, al revés.
                AnimatedContent(
                    targetState = section,
                    transitionSpec = {
                        if (targetState == null) navBackSpec()
                        else navForwardSpec()
                    },
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    label = "ajustes-seccion"
                ) { currentSection ->
                // Página opaca que consume los toques: la raíz
                // queda quieta debajo y ningún toque la alcanza
                // durante el slide.
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                PageTouchScrim()
                Column(
                    Modifier
                        .fillMaxSize()
                        .verticalScroll(
                            sectionScrollStates.getOrPut(currentSection) {
                                ScrollState(0)
                            }
                        )
                        .padding(bottom = 100.dp)
                ) {
                    when (currentSection) {
                        null -> {
                            // ---- Raíz tipo captura, identidad
                            // Aural: foto circular grande
                            // centrada, nombre debajo, buscador
                            // y secciones con ícono, título y
                            // subtítulo. La cabecera abre «Tu
                            // perfil» (foto, nombre, cumpleaños
                            // y artistas seguidos dentro).
                            ProfileHeader(
                                name = profileName,
                                birthday = profileBirthday,
                                photo = profilePhoto,
                                followedCount = followedArtistsCount.size,
                                onClick = {
                                    section = SettingsSection.PROFILE
                                }
                            )
                            val clearSearchButton:
                                (@Composable () -> Unit)? =
                                if (settingsQuery.isNotEmpty()) {
                                    {
                                        IconButton(
                                            onClick = {
                                                settingsQuery = ""
                                            }
                                        ) {
                                            AuralIcon(
                                                LucideIcons.X,
                                                "Limpiar búsqueda",
                                                tint = MaterialTheme
                                                    .colorScheme
                                                    .onPrimaryContainer
                                            )
                                        }
                                    }
                                } else {
                                    null
                                }
                            OutlinedTextField(
                                value = settingsQuery,
                                onValueChange = {
                                    settingsQuery = it
                                },
                                placeholder = {
                                    Text("Buscar en Ajustes")
                                },
                                leadingIcon = {
                                    AuralIcon(
                                        LucideIcons.Search,
                                        contentDescription = null,
                                        tint = MaterialTheme
                                            .colorScheme.primary
                                    )
                                },
                                trailingIcon = clearSearchButton,
                                // Tono distinto al de las
                                // tarjetas (surfaceContainerLow):
                                // contenedor del tema, legible
                                // en claro y oscuro.
                                colors = OutlinedTextFieldDefaults
                                    .colors(
                                        focusedTextColor =
                                            MaterialTheme.colorScheme
                                                .onPrimaryContainer,
                                        unfocusedTextColor =
                                            MaterialTheme.colorScheme
                                                .onPrimaryContainer,
                                        focusedContainerColor =
                                            MaterialTheme.colorScheme
                                                .primaryContainer
                                                .copy(alpha = 0.55f),
                                        unfocusedContainerColor =
                                            MaterialTheme.colorScheme
                                                .primaryContainer
                                                .copy(alpha = 0.40f),
                                        cursorColor =
                                            MaterialTheme.colorScheme
                                                .primary,
                                        focusedBorderColor =
                                            MaterialTheme.colorScheme
                                                .primary,
                                        unfocusedBorderColor =
                                            MaterialTheme.colorScheme
                                                .primary
                                                .copy(alpha = 0.35f),
                                        focusedPlaceholderColor =
                                            MaterialTheme.colorScheme
                                                .onPrimaryContainer
                                                .copy(alpha = 0.9f),
                                        unfocusedPlaceholderColor =
                                            MaterialTheme.colorScheme
                                                .onPrimaryContainer
                                                .copy(alpha = 0.9f)
                                    ),
                                singleLine = true,
                                shape = RoundedCornerShape(999.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(
                                        horizontal = 16.dp,
                                        vertical = 8.dp
                                    )
                            )
                            if (settingsQuery.isBlank()) {
                            SettingsRow(
                                icon = LucideIcons.Music,
                                title = "Sonido y reproducción",
                                subtitle = "Fundido entre canciones, Mezcla DJ, Ecualizador",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.SOUND }
                            )
                            SettingsRow(
                                icon = LucideIcons.CloudDownload,
                                title = "Datos y descargas",
                                subtitle = "Calidad de descarga y streaming, Ahorro de datos",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.DATA }
                            )
                            SettingsRow(
                                icon = LucideIcons.Mic,
                                title = "Letras",
                                subtitle = "Destello, Fuente, Traducción automática",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.LYRICS }
                            )
                            SettingsRow(
                                icon = LucideIcons.Palette,
                                title = "Apariencia",
                                subtitle = "Tema, Dynamic Aural, Orden de pestañas",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.APPEARANCE }
                            )
                            SettingsRow(
                                icon = LucideIcons.Folder,
                                title = "Biblioteca y datos",
                                subtitle = "Carpetas de música, Respaldo, Despertador",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.LIBRARY }
                            )
                            SettingsRow(
                                icon = LucideIcons.Lock,
                                title = "Privacidad",
                                subtitle = "Estadísticas anónimas",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.PRIVACY }
                            )
                            SettingsRow(
                                icon = LucideIcons.Info,
                                title = "Acerca de Aural",
                                subtitle = "Actualizaciones, Apoyar a Aural, Contacto",
                                trailing = {
                                    AuralIcon(
                                        LucideIcons.ChevronRight, null,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                },
                                onClick = { section = SettingsSection.ABOUT }
                            )
                            } else {
                                val results = settingsSearchIndex
                                    .filter { entry ->
                                        val needle =
                                            normalizeSettingsSearch(
                                                settingsQuery
                                            )
                                        needle.isNotBlank() &&
                                            normalizeSettingsSearch(
                                                entry.title + " " +
                                                    entry.keywords
                                            ).contains(needle)
                                    }
                                if (results.isEmpty()) {
                                    Text(
                                        "Sin resultados para " +
                                            "\"${settingsQuery.trim()}\"",
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant,
                                        modifier = Modifier.padding(
                                            horizontal = 16.dp,
                                            vertical = 16.dp
                                        )
                                    )
                                }
                                results.forEach { entry ->
                                    SettingsRow(
                                        icon = entry.icon,
                                        title = entry.title,
                                        subtitle = entry.sectionLabel,
                                        trailing = {
                                            AuralIcon(
                                                LucideIcons.ChevronRight,
                                                null,
                                                tint = MaterialTheme
                                                    .colorScheme
                                                    .onSurfaceVariant
                                            )
                                        },
                                        onClick = {
                                            highlightTitle = entry.title
                                            section = entry.section
                                        }
                                    )
                                }
                            }
                            Spacer(Modifier.height(24.dp))
                        }
                        SettingsSection.PROFILE -> ProfileSectionContent(
                            viewModel = viewModel,
                            name = profileName,
                            birthday = profileBirthday,
                            photo = profilePhoto,
                            onEditProfile = { showProfileDialog = true },
                            onOpenArtist = onOpenFollowedArtist
                        )
                        SettingsSection.SOUND -> SoundSectionContent(
                            onOpenEqualizer = onOpenEqualizer,
                            crossfadeEnabled = crossfadeEnabled,
                            onToggleCrossfade = onToggleCrossfade,
                            crossfadeSeconds = crossfadeSeconds,
                            onCrossfadeSeconds = onCrossfadeSeconds,
                            skipFadeEnabled = skipFadeEnabled,
                            onToggleSkipFade = onToggleSkipFade,
                            visualCrossfadeEnabled = visualCrossfadeEnabled,
                            onToggleVisualCrossfade = onToggleVisualCrossfade,
                            viewModel = viewModel
                        )
                        SettingsSection.DATA -> DataSectionContent(
                            viewModel = viewModel
                        )
                        SettingsSection.LYRICS -> LyricsSectionContent(
                            lyricGlowEnabled = lyricGlowEnabled,
                            onToggleLyricGlow = onToggleLyricGlow,
                            lyricApproxGlowEnabled =
                                lyricApproxGlowEnabled,
                            autoTranslateLyrics = autoTranslateLyrics,
                            lyricFontSizeSp = lyricFontSizeSp,
                            lyricSourceLabel = lyricSourceLabel,
                            lyricSourceDetail = lyricSourceDetail,
                            lyricVideoResolutionWidth = lyricVideoResolutionWidth,
                            viewModel = viewModel,
                            onShowFontSizeDialog = { showFontSizeDialog = true },
                            onShowLyricSourceSheet = { showLyricSourceSheet = true },
                            onShowShortResolutionDialog = { showShortResolutionDialog = true }
                        )
                        SettingsSection.APPEARANCE -> AppearanceSectionContent(
                            themeLabel = themeLabel,
                            onOpenThemes = { showThemesInternal = true },
                            islandEnabled = islandEnabled,
                            onToggleIsland = onToggleIsland,
                            islandAppearance = islandAppearance,
                            onIslandAppearance = onIslandAppearance,
                            cometEnabled = cometEnabled,
                            onToggleComet = onToggleComet,
                            auralLightColor = auralLightColor,
                            onLightColorChange = onLightColorChange,
                            defaultSongsSort = defaultSongsSort,
                            defaultArtistsSort = defaultArtistsSort,
                            defaultAlbumsSort = defaultAlbumsSort,
                            onShowTabOrderDialog = { showTabOrderDialog = true },
                            onShowSongsDefaultSort = { showSongsDefaultSort = true },
                            onShowArtistsDefaultSort = { showArtistsDefaultSort = true },
                            onShowAlbumsDefaultSort = { showAlbumsDefaultSort = true }
                        )
                        SettingsSection.LIBRARY -> LibrarySectionContent(
                            viewModel = viewModel,
                            includedFolders = includedFolders,
                            seenFeatures = seenFeatures,
                            remindersEnabled = remindersEnabled,
                            onToggleReminders = onToggleReminders,
                            alarmSubtitle = alarmSubtitle,
                            onShowIncludedFolders = { showIncludedFolders = true },
                            onShowHiddenFolders = { showHiddenFolders = true },
                            onShowAlarmDialog = { showAlarmDialog = true },
                            onExport = {
                                viewModel.markFeatureSeen(FeatureKeys.BACKUP)
                                val date = java.text.SimpleDateFormat(
                                    "yyyy-MM-dd", java.util.Locale.US
                                ).format(java.util.Date())
                                exportLauncher.launch("aural-respaldo-$date.json")
                            },
                            onImport = {
                                viewModel.markFeatureSeen(FeatureKeys.BACKUP)
                                importLauncher.launch(arrayOf("application/json"))
                            }
                        )
                        SettingsSection.PRIVACY -> PrivacySectionContent(
                            viewModel = viewModel
                        )
                        SettingsSection.ABOUT -> AboutSectionContent(
                            versionName = versionName,
                            onCheckUpdate = onCheckUpdate,
                            onOpenDonate = onOpenDonate,
                            onOpenContact = onOpenContact,
                            onShowAboutDialog = { showAboutDialog = true },
                            onShowLicenseDialog = { showLicenseDialog = true }
                        )
                    }
                }
                }
                }
            }
            // ---- Temas como pantalla interna de Ajustes ----
            // Encima de todo Ajustes: al dar atrás se cierra y
            // queda Apariencia debajo, nunca Home ni la raíz.
            AnimatedVisibility(
                visible = showThemesInternal,
                enter = navOverlayEnter,
                exit = navOverlayExit
            ) {
                val currentTheme = try {
                    AppTheme.valueOf(themeName)
                } catch (e: Exception) {
                    AppTheme.BOSQUE
                }
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    Box(Modifier.fillMaxSize()) {
                    PageTouchScrim()
                    ThemesScreen(
                        currentTheme = currentTheme,
                        onSelect = { theme -> viewModel.setAppTheme(theme.name) },
                        onBack = { showThemesInternal = false },
                        gridState = themesGridState
                    )
                    }
                }
            }
        }
        }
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

    // ---- Fuente de la letra: la misma hoja del micrófono ----
    if (showLyricSourceSheet) {
        LyricSourceSheet(
            pref = lyricSourcePref,
            onSelect = { sourceId ->
                // Como el micrófono: se guarda la preferencia
                // y se aplica ya a la canción que suena.
                viewModel.setLyricSource(
                    sourceId, null, applyToCurrent = true
                )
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
            showDelete = !profileName.isNullOrBlank() ||
                !profilePhoto.isNullOrBlank(),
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

    // ---- Carpetas de música ----
    if (showIncludedFolders) {
        val allFolders by viewModel.allFoldersFlow.collectAsStateWithLifecycle()
        val included by viewModel.includedFolders.collectAsStateWithLifecycle()
        var chosen by remember(included, allFolders) {
            mutableStateOf(included.toMutableSet())
        }
        AlertDialog(
            onDismissRequest = { showIncludedFolders = false },
            title = { Text("Carpetas de música") },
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

/** 1. Sonido y reproducción. El fundido es el bloque primero y la
 *  Mezcla DJ va justo debajo, como grupo relacionado: el fundido es
 *  lo que suena al cambiar de canción y el DJ lo afina cuando la
 *  música es local. Sin «Normalizar volumen» (solo en el Ecualizador,
 *  misma fuente EqualizerManager) ni «Velocidad» (solo en el menú del
 *  Now Playing, de sesión, no persistida). */
@Composable
private fun SoundSectionContent(
    onOpenEqualizer: () -> Unit,
    crossfadeEnabled: Boolean,
    onToggleCrossfade: () -> Unit,
    crossfadeSeconds: Int,
    onCrossfadeSeconds: (Int) -> Unit,
    skipFadeEnabled: Boolean,
    onToggleSkipFade: () -> Unit,
    visualCrossfadeEnabled: Boolean,
    onToggleVisualCrossfade: () -> Unit,
    viewModel: AuralViewModel
) {
    val djMixEnabled by viewModel.djMixEnabled.collectAsStateWithLifecycle()
    val batterySaverPlayback by viewModel.batterySaverPlayback.collectAsStateWithLifecycle()
    val bpmMap by viewModel.bpmMap.collectAsStateWithLifecycle()
    val eqManager = remember { EqualizerManager }
    val eqPresetLabel = run {
        val idx = eqManager.getCurrentPreset()
        if (idx >= 0) eqManager.presets.getOrNull(idx) else null
    }
    SettingsRow(
        icon = LucideIcons.SlidersHorizontal,
        title = "Ecualizador",
        subtitle = if (eqPresetLabel != null) {
            "Preset: $eqPresetLabel"
        } else {
            "5 bandas, presets y bajos"
        },
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onOpenEqualizer
    )
    SettingsRow(
        icon = LucideIcons.Music,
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
                icon = AuralIcons.Play,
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
                icon = LucideIcons.Image,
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
    // Mezcla DJ: justo debajo del fundido, mismo grupo — el DJ
    // solo afina el cambio cuando las dos canciones son locales.
    SettingsRow(
        icon = LucideIcons.ListMusic,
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
        icon = LucideIcons.BatteryMedium,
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
    Spacer(Modifier.height(24.dp))
}

/** 2. Datos y descargas. La flecha de cada calidad apunta ABAJO
 *  cuando sus opciones están desplegadas y ARRIBA cuando no, con
 *  giro animado de 250 ms, igual en las dos. Las notas honestas
 *  (calidad por descarga, aviso YouTube/VPN) van en tarjeta de
 *  sección con letra legible, no al pie en chiquito. */
@Composable
private fun DataSectionContent(
    viewModel: AuralViewModel
) {
    val downloadQuality by viewModel.downloadQuality.collectAsStateWithLifecycle()
    val askDownloadQuality by viewModel.askDownloadQuality.collectAsStateWithLifecycle()
    val streamingQuality by viewModel.streamingQuality.collectAsStateWithLifecycle()
    val streamingFormat by viewModel.streamingFormat.collectAsStateWithLifecycle()
    val streamingWifiOnly by viewModel.streamingWifiOnly.collectAsStateWithLifecycle()
    val dataSaverEnabled by viewModel.dataSaverEnabled.collectAsStateWithLifecycle()
    var showDownloadQuality by remember { mutableStateOf(false) }
    var showStreamingQuality by remember { mutableStateOf(false) }
    var showStreamingFormat by remember { mutableStateOf(false) }
    var showStreamingDiagnostic by remember { mutableStateOf(false) }
    val opusSelected = streamingFormat == "opus"
    val opusSupported = com.aural.player.youtube
        .YouTubeStreamResolver.opusSupported()
    SettingsRow(
        icon = LucideIcons.Download,
        title = "Calidad de descarga",
        subtitle = if (downloadQuality == "quality") "Calidad · 128 Kbps" else "Ahorro de datos · 48 Kbps",
        trailing = { DropdownChevron(expanded = showDownloadQuality) },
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
        icon = LucideIcons.Download,
        title = "Preguntar siempre la calidad antes de descargar",
        subtitle = if (askDownloadQuality) {
            "Cada descarga elige su calidad al momento"
        } else {
            "La canción suelta usa la calidad general; " +
                "varias canciones siguen preguntando"
        },
        trailing = {
            Switch(
                checked = askDownloadQuality,
                onCheckedChange = {
                    viewModel.setAskDownloadQuality(
                        !askDownloadQuality
                    )
                }
            )
        },
        onClick = {
            viewModel.setAskDownloadQuality(!askDownloadQuality)
        }
    )
    SettingsRow(
        icon = LucideIcons.Gauge,
        title = "Calidad de streaming",
        subtitle = when {
            streamingQuality == "quality" && opusSelected && opusSupported ->
                "Calidad · Opus hasta ~160 Kbps"
            streamingQuality == "quality" ->
                "Calidad · M4A 128 Kbps"
            opusSelected && opusSupported ->
                "Ahorro de datos · Opus ~50 Kbps"
            opusSupported ->
                "Ahorro de datos · M4A 48 u Opus ~50 Kbps"
            else -> "Ahorro de datos · M4A disponible"
        },
        trailing = { DropdownChevron(expanded = showStreamingQuality) },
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
                subtitle = when {
                    opusSelected && opusSupported ->
                        "Opus ~50 Kbps si existe; si no, la de ahorro disponible sin subir a 128."
                    opusSupported ->
                        "M4A 48 Kbps si existe; si no, Opus ~50/70 Kbps " +
                            "para no gastar 128."
                    else ->
                        "M4A de ahorro si existe; en Android 8/9, " +
                            "si solo hay M4A 128, sonará esa."
                },
                selected = streamingQuality != "quality",
                onClick = { viewModel.setStreamingQuality("data_saver") }
            )
            DownloadQualityOption(
                title = "Calidad",
                subtitle = if (opusSelected && opusSupported) {
                    "Opus hasta ~160 Kbps · hasta 25 % más datos que M4A 128."
                } else if (opusSelected) {
                    "En Android 8/9 suena M4A 128 Kbps."
                } else {
                    "M4A 128 Kbps · suena mejor y gasta más datos."
                },
                selected = streamingQuality == "quality",
                onClick = { viewModel.setStreamingQuality("quality") }
            )
        }
    }
    SettingsRow(
        icon = LucideIcons.AudioLines,
        title = "Formato de streaming",
        subtitle = if (opusSelected) {
            "OPUS · solo en línea, descargas en M4A"
        } else {
            "M4A · como siempre"
        },
        trailing = {
            DropdownChevron(expanded = showStreamingFormat)
        },
        onClick = { showStreamingFormat = !showStreamingFormat }
    )
    AnimatedVisibility(
        visible = showStreamingFormat,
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
                title = "M4A",
                subtitle = if (opusSupported) {
                    "El de siempre: en Ahorro, M4A 48 si existe; " +
                        "si no, Opus ~50 para no gastar 128. " +
                        "En Calidad, M4A 128."
                } else {
                    "El de siempre: en Ahorro, M4A disponible; " +
                        "en Calidad, M4A 128."
                },
                selected = !opusSelected,
                onClick = { viewModel.setStreamingFormat("m4a") }
            )
            DownloadQualityOption(
                title = "OPUS",
                subtitle = if (opusSupported) {
                    "Ahorro ~50 Kbps, casi igual que M4A 48. " +
                        "Calidad hasta ~160 Kbps, hasta 25 % más " +
                        "datos que M4A 128. Si no está disponible, " +
                        "Aural cae a M4A solo. Las descargas " +
                        "siguen en M4A."
                } else {
                    "Tu Android 8/9 no reproduce Opus en Aural: " +
                        "sonará M4A disponible. Las descargas " +
                        "siguen en M4A."
                },
                selected = opusSelected,
                onClick = { viewModel.setStreamingFormat("opus") }
            )
        }
    }
    SettingsRow(
        icon = LucideIcons.Code,
        title = "Diagnóstico de streaming",
        subtitle = "Tiempos de resolución y peticiones, sin secretos",
        trailing = {
            DropdownChevron(expanded = showStreamingDiagnostic)
        },
        onClick = {
            showStreamingDiagnostic = !showStreamingDiagnostic
        }
    )
    AnimatedVisibility(
        visible = showStreamingDiagnostic,
        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
    ) {
        val context = LocalContext.current
        val diagnostic = remember(showStreamingDiagnostic) {
            viewModel.streamingDiagnostic()
        }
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
                text = diagnostic,
                style = MaterialTheme.typography.bodySmall
            )
            TextButton(
                onClick = {
                    val clipboard = context.getSystemService(
                        android.content.Context.CLIPBOARD_SERVICE
                    ) as? android.content.ClipboardManager
                    clipboard?.setPrimaryClip(
                        android.content.ClipData.newPlainText(
                            "Diagnóstico Aural", diagnostic
                        )
                    )
                    Toast.makeText(
                        context, "Diagnóstico copiado",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            ) {
                Text("Copiar diagnóstico")
            }
        }
    }
    SettingsRow(
        icon = LucideIcons.Wifi,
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
        icon = LucideIcons.Leaf,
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
            text = "Cada descarga puede elegir su calidad al descargarla, sin tocar la general.",
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "El streaming de YouTube puede variar según la región; con VPN la experiencia suele ser mejor.",
            style = MaterialTheme.typography.bodyMedium
        )
    }
    Spacer(Modifier.height(24.dp))
}

/** Flecha de desplegable: abajo cuando está abierto, arriba
 *  cuando está cerrado, con giro animado de 250 ms. */
@Composable
private fun DropdownChevron(expanded: Boolean) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 0f else 180f,
        animationSpec = tween(250),
        label = "dropdown_arrow"
    )
    AuralIcon(
        LucideIcons.ChevronDown, null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.rotate(rotation)
    )
}

/** 3. Letras. Sin «Ajuste general de letra»: no todas las letras
 *  se adelantan o se retrasan igual. El ajuste por canción (±10 s,
 *  en «Ajustar sincronía» y en la vista de letra) queda intacto y
 *  sigue mandando. Destello, fuente, traducción automática, tamaño
 *  y resolución de Shorts no se tocan. */
@Composable
private fun LyricsSectionContent(
    lyricGlowEnabled: Boolean,
    onToggleLyricGlow: () -> Unit,
    lyricApproxGlowEnabled: Boolean,
    autoTranslateLyrics: Boolean,
    lyricFontSizeSp: Int,
    lyricSourceLabel: String,
    lyricSourceDetail: String?,
    lyricVideoResolutionWidth: Int,
    viewModel: AuralViewModel,
    onShowFontSizeDialog: () -> Unit,
    onShowLyricSourceSheet: () -> Unit,
    onShowShortResolutionDialog: () -> Unit
) {
    SettingsRow(
        icon = LucideIcons.Zap,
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
        icon = LucideIcons.AudioLines,
        title = "Destello aproximado",
        subtitle = "Estima el destello sobre la letra por " +
            "línea si no hay palabra por palabra real",
        trailing = {
            Switch(
                checked = lyricApproxGlowEnabled,
                onCheckedChange = {
                    viewModel.setLyricApproxGlowEnabled(
                        !lyricApproxGlowEnabled
                    )
                }
            )
        },
        onClick = {
            viewModel.setLyricApproxGlowEnabled(
                !lyricApproxGlowEnabled
            )
        }
    )
    SettingsRow(
        icon = LucideIcons.Type,
        title = "Tamaño de la letra",
        subtitle = "$lyricFontSizeSp sp",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowFontSizeDialog
    )
    SettingsRow(
        icon = LucideIcons.Mic,
        title = "Fuente de la letra",
        subtitle = if (lyricSourceDetail != null) {
            "$lyricSourceLabel · $lyricSourceDetail"
        } else {
            lyricSourceLabel
        },
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowLyricSourceSheet
    )
    SettingsRow(
        icon = LucideIcons.Languages,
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
        icon = LucideIcons.Clapperboard,
        title = "Resolución de Aural Shorts",
        subtitle = shortResolutionLabel(lyricVideoResolutionWidth),
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowShortResolutionDialog
    )
    Spacer(Modifier.height(24.dp))
}

/**
 * Color del icono de la app: rejilla 4×2 con la muestra
 * real de cada tema clásico. Al elegir, aviso de que la
 * app se cierra y reabre sola (proceso tipo LastWave +
 * reapertura nuestra); la música sigue sonando.
 */
@Composable
private fun AppIconColorRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore(context) }
    val savedId by store.appIcon.collectAsStateWithLifecycle(
        initialValue = "classic"
    )
    // El activo de verdad es el alias habilitado, no lo
    // guardado: si un cambio anterior falló, la rejilla no
    // debe marcar como actual un icono que no se aplicó.
    var applied by remember {
        mutableStateOf(AppIconManager.current(context))
    }
    val current = applied
    var expanded by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<AuralAppIcon?>(null) }
    var iconError by remember { mutableStateOf<String?>(null) }
    SettingsRow(
        icon = LucideIcons.Palette,
        title = "Color del icono",
        subtitle = current.label,
        trailing = { DropdownChevron(expanded = expanded) },
        onClick = { expanded = !expanded }
    )
    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        ) {
            AuralAppIcon.entries.chunked(4).forEach { rowIcons ->
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    rowIcons.forEach { icon ->
                        Column(
                            horizontalAlignment =
                                Alignment.CenterHorizontally,
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    if (icon != current) {
                                        pending = icon
                                    } else {
                                        Toast.makeText(
                                            context,
                                            "Ya es tu icono actual",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                    }
                                }
                                .padding(6.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(icon.background)
                                    .border(
                                        width = if (icon == current) {
                                            2.dp
                                        } else {
                                            1.dp
                                        },
                                        color = if (icon == current) {
                                            MaterialTheme.colorScheme
                                                .primary
                                        } else {
                                            MaterialTheme.colorScheme
                                                .outlineVariant
                                        },
                                        shape = RoundedCornerShape(14.dp)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Image(
                                    painter = painterResource(
                                        icon.foregroundRes
                                    ),
                                    contentDescription = icon.label,
                                    modifier = Modifier.size(56.dp)
                                )
                                if (icon == current) {
                                    Box(
                                        Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(3.dp)
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .background(
                                                MaterialTheme
                                                    .colorScheme.primary
                                            ),
                                        contentAlignment =
                                            Alignment.Center
                                    ) {
                                        AuralIcon(
                                            LucideIcons.Check, null,
                                            tint = MaterialTheme
                                                .colorScheme.onPrimary,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = icon.label,
                                style = MaterialTheme.typography
                                    .labelSmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                maxLines = 2,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.width(72.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(10.dp))
            }
            iconError?.let { error ->
                Text(
                    text = error,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
                Spacer(Modifier.height(8.dp))
            }
            Text(
                text = "Al cambiarlo, Aural se cierra y reabre " +
                    "sola para refrescar el icono. Si suena " +
                    "música, sigue sonando.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(8.dp))
        }
    }
    pending?.let { icon ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text("Cambiar el icono a ${icon.label}") },
            text = {
                Text(
                    "Aural se cerrará y reabrirá sola en unos " +
                        "segundos para refrescar el icono. Si " +
                        "suena música, sigue sonando; volverás " +
                        "a la pantalla principal."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pending = null
                    iconError = null
                    scope.launch {
                        // Aplicar primero; guardar solo si el
                        // alias quedó puesto. Si falla, aviso
                        // visible, nunca silencio.
                        if (AppIconManager.apply(context, icon)) {
                            store.setAppIcon(icon.id)
                            applied = icon
                            if (!AppIconManager
                                    .applyAndReopen(context, icon)
                            ) {
                                iconError =
                                    "El icono cambió, pero no " +
                                        "pude reabrir Aural sola. " +
                                        "Ciérrala y ábrela para " +
                                        "verlo."
                            }
                        } else {
                            iconError =
                                "No se pudo cambiar el icono " +
                                    "en este teléfono. Prueba " +
                                    "de nuevo o reinicia el " +
                                    "launcher."
                        }
                    }
                }) { Text("Cambiar y reabrir") }
            },
            dismissButton = {
                TextButton(onClick = { pending = null }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/** 4. Apariencia. Tema abre la pantalla de Temas reciclada como
 *  interna (atrás → Apariencia). Dynamic Aural con el mismo patrón
 *  de fila + desplegable animado 200–300 ms que el resto de Ajustes:
 *  cada interruptor es su fila con icono, título y valor actual, y
 *  las opciones se despliegan debajo. Sin cambiar su comportamiento. */
@Composable
private fun AppearanceSectionContent(
    themeLabel: String,
    onOpenThemes: () -> Unit,
    islandEnabled: Boolean,
    onToggleIsland: () -> Unit,
    islandAppearance: String,
    onIslandAppearance: (String) -> Unit,
    cometEnabled: Boolean,
    onToggleComet: () -> Unit,
    auralLightColor: String,
    onLightColorChange: (String) -> Unit,
    defaultSongsSort: com.aural.player.data.SongsSort,
    defaultArtistsSort: com.aural.player.data.ArtistsSort,
    defaultAlbumsSort: com.aural.player.data.AlbumsSort,
    onShowTabOrderDialog: () -> Unit,
    onShowSongsDefaultSort: () -> Unit,
    onShowArtistsDefaultSort: () -> Unit,
    onShowAlbumsDefaultSort: () -> Unit
) {
    var showIslandAppearance by remember { mutableStateOf(false) }
    var showLightColor by remember { mutableStateOf(false) }
    val islandAppearanceLabel =
        if (islandAppearance == "auto") "Automática" else "Clásica"
    val islandAppearanceSubtitle =
        if (islandAppearance == "auto") {
            "Sigue los colores de tu tema"
        } else {
            "Fondo negro con los acentos de tu tema"
        }
    val lightColorName = if (auralLightColor == "auto") {
        "Auto"
    } else {
        AuralLightColors.firstOrNull { it.second == auralLightColor }?.first
            ?: "Personalizado"
    }
    SettingsRow(
        icon = LucideIcons.Brush,
        title = "Tema",
        subtitle = themeLabel,
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onOpenThemes
    )
    AppIconColorRow()
    IconStyleRow()
    SettingsRow(
        icon = LucideIcons.Smartphone,
        title = "Dynamic Aural",
        subtitle = "Píldora flotante con la música fuera de la app",
        trailing = {
            Switch(checked = islandEnabled, onCheckedChange = { onToggleIsland() })
        },
        onClick = onToggleIsland
    )
    AnimatedVisibility(
        visible = islandEnabled,
        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
    ) {
        Column {
            SettingsRow(
                icon = LucideIcons.Palette,
                title = "Apariencia de la píldora",
                subtitle = "$islandAppearanceLabel · $islandAppearanceSubtitle",
                trailing = { DropdownChevron(expanded = showIslandAppearance) },
                onClick = { showIslandAppearance = !showIslandAppearance }
            )
            AnimatedVisibility(
                visible = showIslandAppearance,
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
                        title = "Automática",
                        subtitle = "Sigue los colores de tu tema.",
                        selected = islandAppearance == "auto",
                        onClick = { onIslandAppearance("auto") }
                    )
                    DownloadQualityOption(
                        title = "Clásica",
                        subtitle = "Fondo negro con los acentos de tu tema.",
                        selected = islandAppearance == "classic",
                        onClick = { onIslandAppearance("classic") }
                    )
                }
            }
            SettingsRow(
                icon = LucideIcons.Zap,
                title = "Aural Light",
                subtitle = "Luz que recorre el borde de la píldora",
                trailing = {
                    Switch(checked = cometEnabled, onCheckedChange = { onToggleComet() })
                },
                onClick = onToggleComet
            )
            AnimatedVisibility(
                visible = cometEnabled,
                enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
            ) {
                Column {
                    SettingsRow(
                        icon = LucideIcons.Palette,
                        title = "Color de Aural Light",
                        subtitle = lightColorName,
                        trailing = { DropdownChevron(expanded = showLightColor) },
                        onClick = { showLightColor = !showLightColor }
                    )
                    AnimatedVisibility(
                        visible = showLightColor,
                        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
                        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp)
                        ) {
                            DownloadQualityOption(
                                title = "Auto",
                                subtitle = "El color primario de tu tema.",
                                selected = auralLightColor == "auto",
                                onClick = { onLightColorChange("auto") }
                            )
                            Spacer(Modifier.height(12.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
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
        }
    }
    SettingsRow(
        icon = LucideIcons.GripHorizontal,
        title = "Orden de pestañas",
        subtitle = "Arrastra para reordenar",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowTabOrderDialog
    )
    SettingsRow(
        icon = LucideIcons.ArrowUpDown,
        title = "Orden de Canciones",
        subtitle = sortSubtitle(
            defaultSongsSort.criterion.label,
            defaultSongsSort.criterion.directionLabel(defaultSongsSort.reversed)
        ),
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowSongsDefaultSort
    )
    SettingsRow(
        icon = LucideIcons.ArrowUpDown,
        title = "Orden de Artistas",
        subtitle = sortSubtitle(
            defaultArtistsSort.criterion.label,
            defaultArtistsSort.criterion.directionLabel(defaultArtistsSort.reversed)
        ),
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowArtistsDefaultSort
    )
    SettingsRow(
        icon = LucideIcons.ArrowUpDown,
        title = "Orden de Álbumes",
        subtitle = sortSubtitle(
            defaultAlbumsSort.criterion.label,
            defaultAlbumsSort.criterion.directionLabel(defaultAlbumsSort.reversed)
        ),
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowAlbumsDefaultSort
    )
    Text(
        text = "El orden de cada lista manda sobre este valor; si lo cambias en la lista, ese es el suyo.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
    )
    Spacer(Modifier.height(24.dp))
}

/** 5. Biblioteca y datos. «Solo estas carpetas» pasa a llamarse
 *  «Carpetas de música»: el título ya dice qué hace. El resto igual
 *  (Carpetas ocultas, Exportar/Importar respaldo, Recordatorios,
 *  Despertador). */
@Composable
private fun LibrarySectionContent(
    viewModel: AuralViewModel,
    includedFolders: Set<String>,
    seenFeatures: Set<String>,
    remindersEnabled: Boolean,
    onToggleReminders: () -> Unit,
    alarmSubtitle: String,
    onShowIncludedFolders: () -> Unit,
    onShowHiddenFolders: () -> Unit,
    onShowAlarmDialog: () -> Unit,
    onExport: () -> Unit,
    onImport: () -> Unit
) {
    SettingsRow(
        icon = LucideIcons.Folder,
        title = "Carpetas de música",
        subtitle = if (includedFolders.isEmpty()) {
            "Elige de qué carpetas lee Aural tu música"
        } else {
            "${includedFolders.size} carpetas elegidas"
        },
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowIncludedFolders
    )
    SettingsRow(
        icon = LucideIcons.Folder,
        title = "Carpetas ocultas",
        subtitle = "Muestra las carpetas que ocultaste",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowHiddenFolders
    )
    SettingsRow(
        icon = LucideIcons.HardDriveDownload,
        title = "Exportar respaldo",
        subtitle = "Playlists, favoritos, metadatos y portadas en un archivo",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (FeatureKeys.BACKUP !in seenFeatures) {
                    FeatureDot()
                    Spacer(Modifier.width(8.dp))
                }
                AuralIcon(
                    LucideIcons.ChevronRight, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = onExport
    )
    SettingsRow(
        icon = LucideIcons.Upload,
        title = "Importar respaldo",
        subtitle = "Restaura tus datos desde un archivo guardado",
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (FeatureKeys.BACKUP !in seenFeatures) {
                    FeatureDot()
                    Spacer(Modifier.width(8.dp))
                }
                AuralIcon(
                    LucideIcons.ChevronRight, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = onImport
    )
    SettingsRow(
        icon = LucideIcons.Bell,
        leading = {
            AuriImage(
                pose = AuriPose.NIGHT,
                modifier = Modifier.size(40.dp),
                float = false
            )
        },
        title = "Recordatorios de Auri",
        subtitle = "Racha, cumpleaños y tu semana; máximo 2 al día",
        trailing = {
            Switch(
                checked = remindersEnabled,
                onCheckedChange = { onToggleReminders() }
            )
        },
        onClick = onToggleReminders
    )
    SettingsRow(
        icon = LucideIcons.AlarmClock,
        title = "Despertador",
        subtitle = alarmSubtitle,
        trailing = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (FeatureKeys.ALARM !in seenFeatures) {
                    FeatureDot()
                    Spacer(Modifier.width(8.dp))
                }
                AuralIcon(
                    LucideIcons.ChevronRight, null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        onClick = {
            viewModel.markFeatureSeen(FeatureKeys.ALARM)
            onShowAlarmDialog()
        }
    )
    Spacer(Modifier.height(24.dp))
}

/**
 * Privacidad: interruptor de estadísticas anónimas, encendido
 * por defecto en release, con el texto claro al lado y sin
 * letra pequeña. En debug se ve igual, con la nota de que la
 * versión de prueba no envía nada (y de verdad no envía: el
 * ping ni se programa en debug).
 */
@Composable
private fun PrivacySectionContent(
    viewModel: AuralViewModel
) {
    val anonymousStatsEnabled by viewModel.anonymousStatsEnabled
        .collectAsStateWithLifecycle()
    SettingsRow(
        icon = LucideIcons.Lock,
        title = ANONYMOUS_STATS_TITLE,
        subtitle = ANONYMOUS_STATS_PRIVACY_TEXT,
        trailing = {
            Switch(
                checked = anonymousStatsEnabled,
                onCheckedChange = { enabled ->
                    viewModel.setAnonymousStatsEnabled(enabled)
                }
            )
        },
        onClick = {
            viewModel.setAnonymousStatsEnabled(!anonymousStatsEnabled)
        }
    )
    if (com.aural.player.BuildConfig.DEBUG) {
        Text(
            ANONYMOUS_STATS_DEBUG_NOTE,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
        )
    }
}


/**
 * Estilo de iconos: Lucide, Pixelart, Solar o Sticker.
 * Cada opcion se muestra con su propio icono de muestra;
 * la activa lleva fondo del tema y escala mayor (en Sticker
 * el activo no puede ser el color, porque no se tine).
 */
@Composable
private fun IconStyleRow() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val store = remember(context) { SettingsStore(context) }
    val savedId by store.iconStyle.collectAsStateWithLifecycle(
        initialValue = "lucide"
    )
    val current = AuralIconStyle.fromId(savedId)
    var expanded by remember { mutableStateOf(false) }
    SettingsRow(
        icon = LucideIcons.Brush,
        title = "Estilo de iconos",
        subtitle = current.label,
        trailing = { DropdownChevron(expanded = expanded) },
        onClick = { expanded = !expanded }
    )
    AnimatedVisibility(
        visible = expanded,
        enter = fadeIn(tween(250)) + expandVertically(tween(250)),
        exit = fadeOut(tween(250)) + shrinkVertically(tween(250))
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            AuralIconStyle.entries.forEach { style ->
                val selected = style == current
                val sample = when (style) {
                    AuralIconStyle.LUCIDE -> LucideIcons.Music
                    AuralIconStyle.PIXELART -> PixelartIcons.Music
                    AuralIconStyle.SOLAR -> SolarIcons.Music
                    AuralIconStyle.STICKER -> StickerIcons.Music
                }
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerLow
                            }
                        )
                        .border(
                            if (selected) 2.dp else 1.dp,
                            if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                            RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            AuralIconStyleState.current = style
                            scope.launch { store.setIconStyle(style.id) }
                        }
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    AuralIcon(
                        sample,
                        contentDescription = style.label,
                        modifier = Modifier.size(if (selected) 30.dp else 26.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        style.label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) {
                            FontWeight.Bold
                        } else {
                            FontWeight.Normal
                        }
                    )
                }
            }
        }
    }
}

/** 6. Acerca de Aural. */
@Composable
private fun AboutSectionContent(
    versionName: String,
    onCheckUpdate: () -> Unit,
    onOpenDonate: () -> Unit,
    onOpenContact: () -> Unit,
    onShowAboutDialog: () -> Unit,
    onShowLicenseDialog: () -> Unit
) {
    val context = LocalContext.current
    SettingsRow(
        icon = LucideIcons.Download,
        title = "Buscar actualizaciones",
        subtitle = "Versión $versionName",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onCheckUpdate
    )
    SettingsRow(
        icon = LucideIcons.HeartFilled,
        title = "Apoyar a Aural",
        subtitle = "Apoya el proyecto",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onOpenDonate
    )
    SettingsRow(
        icon = LucideIcons.Mail,
        title = "Contacto",
        subtitle = "WhatsApp, correo e Instagram",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onOpenContact
    )
    SettingsRow(
        icon = LucideIcons.Info,
        title = "Acerca de AuralPlayer",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowAboutDialog
    )
    SettingsRow(
        icon = LucideIcons.FileText,
        title = "Licencia",
        subtitle = "GPL-3.0",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onShowLicenseDialog
    )
    SettingsRow(
        icon = LucideIcons.Code,
        title = "Repositorio en GitHub",
        subtitle = "github.com/Dah3l/AuralPlayer",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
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
    SettingsRow(
        icon = LucideIcons.Brush,
        title = "Iconos",
        subtitle = "Lucide (ISC) · Pixelarticons (MIT) · " +
            "Solar de 480 Design (CC BY 4.0) · Sticker (MIT)",
        onClick = null
    )
    Spacer(Modifier.height(24.dp))
}

/** Etiqueta de la resolución del Short: 720 es la de WhatsApp. */
private fun shortResolutionLabel(width: Int): String = when (width) {
    540 -> "540 × 960 · compacta"
    1080 -> "1080 × 1920 · HD"
    else -> "720 × 1280 · WhatsApp"
}

/** Subtítulo de un orden por defecto: criterio + dirección. */
private fun sortSubtitle(criterionLabel: String, directionLabel: String): String =
    "$criterionLabel · $directionLabel"

/**
 * «Artistas seguidos» dentro de «Tu perfil»: lista para
 * administrarlos (foto, nombre, toque abre su perfil y
 * botón para dejar de seguir), sin etiquetas de tipo
 * (local/en línea/afiliado quedan internas en kind). Los
 * afiliados seguidos antes de guardar metadatos se
 * completan desde el catálogo cacheado; si ni eso consta,
 * se enseña la clave legible y se puede dejar de seguir
 * igual.
 */
@Composable
private fun FollowedArtistsSectionContent(
    viewModel: AuralViewModel,
    onOpenArtist: (FollowedArtistMeta) -> Unit
) {
    val followed by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val metas by viewModel.followedArtistMeta
        .collectAsStateWithLifecycle()
    val affiliates by AffiliateArtistsRepository.artists
        .collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Completar afiliados seguidos sin metadatos desde
    // la caché/catálogo, sin bloquear la lista.
    LaunchedEffect(Unit) {
        AffiliateArtistsRepository.ensureLoaded(context)
    }
    val artists = followed.map { key ->
        metas[key] ?: affiliates.firstOrNull {
            affiliateFollowKey(it.id) == key
        }?.let { artist ->
            FollowedArtistMeta(
                key = key,
                name = artist.nombre,
                kind = "afiliado",
                photoUrl = artist.fotoUrl ?: artist.bannerUrl,
                url = artist.id,
                subtitle = artist.genero,
                verified = artist.verificado
            )
        } ?: FollowedArtistMeta(
            key = key,
            name = key.substringAfter(":")
                .ifBlank { key },
            kind = when {
                key.startsWith("afiliado:") -> "afiliado"
                key.startsWith("online:") -> "online"
                else -> "local"
            },
            url = key.substringAfter(":", "")
        )
    }.sortedBy { it.name.lowercase() }
    if (artists.isEmpty()) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AuralIcon(
                LucideIcons.User,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
                    .copy(alpha = 0.6f),
                modifier = Modifier.size(56.dp)
            )
            Spacer(Modifier.height(16.dp))
            Text(
                text = "Todavía no sigues a ningún artista",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Entra al perfil de un artista y toca " +
                    "Seguir: aparecerá aquí para abrirlo o " +
                    "dejar de seguirlo cuando quieras.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        return
    }
    artists.forEach { meta ->
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
                .clickable { onOpenArtist(meta) }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    LucideIcons.Music,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                        .copy(alpha = 0.5f),
                    modifier = Modifier.size(26.dp)
                )
                if (!meta.photoUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = remember(meta.photoUrl) {
                            ImageRequest.Builder(context)
                                .data(Uri.parse(meta.photoUrl))
                                .size(240)
                                .diskCacheKey(meta.photoUrl)
                                .build()
                        },
                        contentDescription = null,
                        contentScale =
                            androidx.compose.ui.layout
                                .ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = meta.name,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (meta.verified) {
                        Spacer(Modifier.width(6.dp))
                        VerifiedBadge(Modifier.size(18.dp))
                    }
                }
                // Subtítulo solo si consta y no es la etiqueta
                // de tipo: género o dato real sí; «Local»,
                // «En línea» o «Afiliado» sueltos, no.
                val cleanSubtitle = meta.subtitle.trim()
                    .takeIf { subtitle ->
                        subtitle.isNotBlank() &&
                            !subtitle.equals(
                                meta.kindLabel, ignoreCase = true
                            ) &&
                            subtitle.lowercase() !in setOf(
                                "local", "en línea", "en linea",
                                "afiliado", "afiliada", "artista",
                                "artista afiliado a aural",
                                "artista afiliada a aural"
                            )
                    }
                if (cleanSubtitle != null) {
                    Text(
                        text = cleanSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            IconButton(
                onClick = {
                    viewModel.setArtistFollowed(
                        meta.key, false, meta
                    )
                    viewModel.playback.showMessage(
                        "Ya no sigues a ${meta.name}"
                    )
                }
            ) {
                AuralIcon(
                    LucideIcons.X,
                    contentDescription =
                        "Dejar de seguir a ${meta.name}",
                    tint = MaterialTheme.colorScheme
                        .onSurfaceVariant
                )
            }
        }
    }
    Spacer(Modifier.height(24.dp))
}

/** Avatar del perfil: foto si existe; si no (o si la ruta
 *  restaurada está muerta), inicial o icono como siempre.
 *  El cambio de foto entra con un fundido corto. */
@Composable
private fun ProfileAvatar(
    name: String?,
    photo: String?,
    size: androidx.compose.ui.unit.Dp,
    initialStyle: androidx.compose.ui.text.TextStyle,
    iconSize: androidx.compose.ui.unit.Dp
) {
    val context = LocalContext.current
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (name.isNullOrBlank()) {
            AuralIcon(
                LucideIcons.User, contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Text(
                name.trim().first().uppercase(),
                style = initialStyle,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
        Crossfade(
            targetState = photo?.takeIf { it.isNotBlank() },
            animationSpec = tween(250),
            label = "foto-perfil"
        ) { currentPhoto ->
            if (currentPhoto != null) {
                AsyncImage(
                    model = remember(currentPhoto) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(currentPhoto))
                            .size(480)
                            .diskCacheKey(currentPhoto)
                            .build()
                    },
                    contentDescription = null,
                    contentScale =
                        androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}

/** Cabecera de perfil en la raíz, tipo captura con
 *  identidad Aural: foto circular grande centrada,
 *  nombre debajo y una línea fina con cumpleaños y
 *  seguidos sin repetir el nombre. Abre «Tu perfil». */
@Composable
private fun ProfileHeader(
    name: String?,
    birthday: String?,
    photo: String?,
    followedCount: Int,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            ProfileAvatar(
                name = name,
                photo = photo,
                size = 104.dp,
                initialStyle =
                    MaterialTheme.typography.displayMedium,
                iconSize = 52.dp
            )
            // Lapicito fuera, en Ajustes: indica que el
            // perfil se puede editar al tocar la cabecera.
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.background,
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    LucideIcons.Pencil,
                    contentDescription = "Editar perfil",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(17.dp)
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Text(
            if (name.isNullOrBlank()) "Tu perfil" else name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        val subtitleParts = buildList {
            if (!birthday.isNullOrBlank()) {
                add("Cumpleaños: ${formatMonthDay(birthday)}")
            }
            when (followedCount) {
                0 -> Unit
                1 -> add("1 artista seguido")
                else -> add("$followedCount artistas seguidos")
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            if (subtitleParts.isEmpty()) {
                "Foto, nombre, cumpleaños y artistas seguidos"
            } else {
                subtitleParts.joinToString(" · ")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * «Tu perfil» dentro de Ajustes: foto grande en círculo
 * (elegir con el picker de siempre, recorte 1:1 existente,
 * cambiar o quitar), nombre y cumpleaños con el diálogo de
 * siempre, y los artistas seguidos administrados aquí
 * mismo, sin etiquetas de tipo.
 */
@Composable
private fun ProfileSectionContent(
    viewModel: AuralViewModel,
    name: String?,
    birthday: String?,
    photo: String?,
    onEditProfile: () -> Unit,
    onOpenArtist: (FollowedArtistMeta) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val followedCount by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val auralMood by viewModel.auralMood
        .collectAsStateWithLifecycle()
    val customMoods by viewModel.customMoods
        .collectAsStateWithLifecycle()
    // Foto de perfil: mismo picker + recorte que la foto de
    // playlist; el recorte se guarda en archivos de la app.
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    var showRemovePhotoDialog by remember { mutableStateOf(false) }
    val photoPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { pendingCropUri = it.toString() }
    }
    Column(
        Modifier
            .fillMaxWidth()
            .settingsSearchAnchor("Foto de perfil")
            .padding(horizontal = 16.dp)
            .padding(top = 24.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Box(
                Modifier
                    .clip(CircleShape)
                    .clickable { photoPicker.launch("image/*") }
            ) {
                ProfileAvatar(
                    name = name,
                    photo = photo,
                    size = 112.dp,
                    initialStyle =
                        MaterialTheme.typography.displayMedium,
                    iconSize = 56.dp
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.background,
                        CircleShape
                    )
                    .clickable { photoPicker.launch("image/*") },
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    LucideIcons.Camera,
                    contentDescription = "Cambiar foto de perfil",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Text(
            if (name.isNullOrBlank()) "Tu perfil" else name,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(Modifier.height(4.dp))
        Text(
            if (birthday.isNullOrBlank()) {
                "Añade tu nombre y tu cumpleaños"
            } else {
                "Cumpleaños: ${formatMonthDay(birthday)}"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            TextButton(onClick = { photoPicker.launch("image/*") }) {
                Text(
                    if (photo.isNullOrBlank()) "Añadir foto"
                    else "Cambiar foto"
                )
            }
            AnimatedVisibility(
                visible = !photo.isNullOrBlank(),
                enter = fadeIn(tween(250)) +
                    expandVertically(tween(250)),
                exit = fadeOut(tween(250)) +
                    shrinkVertically(tween(250))
            ) {
                TextButton(
                    onClick = { showRemovePhotoDialog = true }
                ) {
                    Text("Quitar foto")
                }
            }
        }
        if (!photo.isNullOrBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                "Tu foto se muestra en Radio Aural y " +
                    "en Aural Party.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
    if (showRemovePhotoDialog) {
        AlertDialog(
            onDismissRequest = { showRemovePhotoDialog = false },
            title = { Text("Quitar foto de perfil") },
            text = {
                Text(
                    "Se borra de tu teléfono y deja de " +
                        "mostrarse en Radio Aural y en " +
                        "Aural Party. Podrás añadir otra " +
                        "cuando quieras."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showRemovePhotoDialog = false
                        viewModel.clearProfilePhoto()
                        Toast.makeText(
                            context, "Foto quitada",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) { Text("Quitar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { showRemovePhotoDialog = false }
                ) { Text("Cancelar") }
            }
        )
    }
    SettingsRow(
        icon = LucideIcons.User,
        title = "Nombre y cumpleaños",
        // Sin repetir nombre/cumpleaños: ya van en la
        // cabecera de arriba.
        subtitle = "Personaliza el saludo y tu felicitación",
        trailing = {
            AuralIcon(
                LucideIcons.ChevronRight, null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        },
        onClick = onEditProfile
    )
    Spacer(Modifier.height(20.dp))
    Column(
        Modifier
            .fillMaxWidth()
            .settingsSearchAnchor("Tu mood")
    ) {
        Text(
            "Tu mood",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "El mismo estado de la página Tu mood. " +
                "Cambiarlo aquí no gasta datos: la lista " +
                "carga cuando la abras.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        MoodSelector(
            selected = auralMood,
            customMoods = customMoods,
            selectOnCreate = false,
            onSelect = { mood ->
                viewModel.setAuralMood(mood)
            },
            onCreate = { name, description, icon,
                select, onResult ->
                viewModel.createCustomMood(
                    name, description, icon, select,
                    onResult
                )
            },
            onUpdate = { id, name, description, icon,
                onResult ->
                viewModel.updateCustomMood(
                    id, name, description, icon, onResult
                )
            },
            onDelete = { custom ->
                viewModel.deleteCustomMood(custom.id)
            }
        )
    }
    Spacer(Modifier.height(20.dp))
    Row(
        Modifier
            .fillMaxWidth()
            .settingsSearchAnchor("Artistas seguidos")
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            "Artistas seguidos",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f)
        )
        if (followedCount.isNotEmpty()) {
            Text(
                followedCount.size.toString(),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    FollowedArtistsSectionContent(
        viewModel = viewModel,
        onOpenArtist = onOpenArtist
    )
    if (pendingCropUri != null) {
        CropImageDialog(
            imageUri = pendingCropUri!!,
            onDismiss = { pendingCropUri = null },
            onConfirm = { cropped ->
                pendingCropUri = null
                scope.launch {
                    // Id único por foto: la URI nueva evita que
                    // la caché de imágenes enseñe el recorte
                    // anterior con la misma ruta.
                    val saved = saveCroppedCover(
                        context,
                        "perfil-${System.currentTimeMillis()}",
                        cropped
                    )
                    if (saved != null) {
                        viewModel.setProfilePhoto(saved)
                    } else {
                        Toast.makeText(
                            context,
                            "No se pudo guardar la foto",
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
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


/** Entrada del buscador de Ajustes: espejo de una fila
 *  real; tocarla abre su sección. Si se añade una fila
 *  nueva a una sección, se añade aquí también. */
private data class SettingsSearchEntry(
    val icon: ImageVector,
    val title: String,
    val sectionLabel: String,
    val section: SettingsSection,
    val keywords: String = ""
)

private fun normalizeSettingsSearch(value: String): String =
    java.text.Normalizer.normalize(
        value.lowercase().trim(),
        java.text.Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")

private val settingsSearchIndex
    get() = listOf(
    SettingsSearchEntry(LucideIcons.User, "Foto de perfil", "Tu perfil", SettingsSection.PROFILE, "foto imagen avatar radio party"),
    SettingsSearchEntry(LucideIcons.User, "Nombre y cumpleaños", "Tu perfil", SettingsSection.PROFILE, "nombre cumpleanos saludo"),
    SettingsSearchEntry(LucideIcons.AudioLines, "Tu mood", "Tu perfil", SettingsSection.PROFILE, "mood animo estado feliz chill enfocado entrenamiento triste romantico fiesta"),
    SettingsSearchEntry(LucideIcons.HeartFilled, "Artistas seguidos", "Tu perfil", SettingsSection.PROFILE, "seguir seguidos artistas sugerencias"),
    SettingsSearchEntry(LucideIcons.AudioLines, "Ecualizador", "Sonido y reproducción", SettingsSection.SOUND, "eq bajos agudos normalizar volumen"),
    SettingsSearchEntry(LucideIcons.Music, "Fundido entre canciones", "Sonido y reproducción", SettingsSection.SOUND, "crossfade fundido"),
    SettingsSearchEntry(LucideIcons.Music, "Fundido al saltar de canción", "Sonido y reproducción", SettingsSection.SOUND, "crossfade saltar"),
    SettingsSearchEntry(LucideIcons.Image, "Fundido visual de la portada", "Sonido y reproducción", SettingsSection.SOUND, "portada visual"),
    SettingsSearchEntry(LucideIcons.SlidersHorizontal, "Mezcla DJ", "Sonido y reproducción", SettingsSection.SOUND, "dj tempo bajos beatmatch"),
    SettingsSearchEntry(LucideIcons.BatteryMedium, "Ahorro de batería en reproducción", "Sonido y reproducción", SettingsSection.SOUND, "bateria"),
    SettingsSearchEntry(LucideIcons.Download, "Calidad de descarga", "Datos y descargas", SettingsSection.DATA, "descargar kbps calidad"),
    SettingsSearchEntry(LucideIcons.Download, "Preguntar siempre la calidad antes de descargar", "Datos y descargas", SettingsSection.DATA, "preguntar siempre calidad descargar menu individual"),
    SettingsSearchEntry(LucideIcons.Gauge, "Calidad de streaming", "Datos y descargas", SettingsSection.DATA, "streaming online kbps"),
    SettingsSearchEntry(LucideIcons.AudioLines, "Formato de streaming", "Datos y descargas", SettingsSection.DATA, "opus m4a formato streaming"),
    SettingsSearchEntry(LucideIcons.Code, "Diagnóstico de streaming", "Datos y descargas", SettingsSection.DATA, "diagnostico resolucion newpipe tiempos"),
    SettingsSearchEntry(LucideIcons.Leaf, "Ahorro de datos", "Datos y descargas", SettingsSection.DATA, "datos megas ahorro"),
    SettingsSearchEntry(LucideIcons.Wifi, "Streaming solo con Wi-Fi", "Datos y descargas", SettingsSection.DATA, "wifi datos moviles"),
    SettingsSearchEntry(LucideIcons.Mic, "Destello en la letra", "Letras", SettingsSection.LYRICS, "letra palabra destello karaoke"),
    SettingsSearchEntry(LucideIcons.Mic, "Destello aproximado", "Letras", SettingsSection.LYRICS, "aproximado letra"),
    SettingsSearchEntry(LucideIcons.Type, "Tamaño de la letra", "Letras", SettingsSection.LYRICS, "fuente tamano letra"),
    SettingsSearchEntry(LucideIcons.Mic, "Fuente de la letra", "Letras", SettingsSection.LYRICS, "fuente lrclib"),
    SettingsSearchEntry(LucideIcons.Languages, "Traducción automática", "Letras", SettingsSection.LYRICS, "traducir traduccion"),
    SettingsSearchEntry(LucideIcons.Clapperboard, "Resolución de Aural Shorts", "Letras", SettingsSection.LYRICS, "short video resolucion"),
    SettingsSearchEntry(LucideIcons.Palette, "Tema", "Apariencia", SettingsSection.APPEARANCE, "tema color sakura doomsday"),
    SettingsSearchEntry(LucideIcons.Palette, "Color del icono", "Apariencia", SettingsSection.APPEARANCE, "icono launcher color tema clasico sakura"),
    SettingsSearchEntry(LucideIcons.Brush, "Estilo de iconos", "Apariencia", SettingsSection.APPEARANCE, "iconos lucide pixelart solar sticker estilo"),
    SettingsSearchEntry(LucideIcons.Smartphone, "Dynamic Aural", "Apariencia", SettingsSection.APPEARANCE, "isla pildora dynamic island"),
    SettingsSearchEntry(LucideIcons.Zap, "Aural Light", "Apariencia", SettingsSection.APPEARANCE, "luz borde pildora"),
    SettingsSearchEntry(LucideIcons.ArrowUpDown, "Orden de pestañas", "Apariencia", SettingsSection.APPEARANCE, "pestanas biblioteca orden"),
    SettingsSearchEntry(LucideIcons.ArrowUpDown, "Orden de Canciones", "Apariencia", SettingsSection.APPEARANCE, "orden canciones"),
    SettingsSearchEntry(LucideIcons.ArrowUpDown, "Orden de Artistas", "Apariencia", SettingsSection.APPEARANCE, "orden artistas"),
    SettingsSearchEntry(LucideIcons.ArrowUpDown, "Orden de Álbumes", "Apariencia", SettingsSection.APPEARANCE, "orden albumes"),
    SettingsSearchEntry(LucideIcons.Folder, "Carpetas de música", "Biblioteca y datos", SettingsSection.LIBRARY, "carpetas incluidas"),
    SettingsSearchEntry(LucideIcons.Folder, "Carpetas ocultas", "Biblioteca y datos", SettingsSection.LIBRARY, "ocultas carpetas"),
    SettingsSearchEntry(LucideIcons.HardDriveDownload, "Exportar respaldo", "Biblioteca y datos", SettingsSection.LIBRARY, "respaldo backup exportar"),
    SettingsSearchEntry(LucideIcons.Upload, "Importar respaldo", "Biblioteca y datos", SettingsSection.LIBRARY, "respaldo backup importar restaurar"),
    SettingsSearchEntry(LucideIcons.Bell, "Recordatorios de Auri", "Biblioteca y datos", SettingsSection.LIBRARY, "notificaciones racha"),
    SettingsSearchEntry(LucideIcons.AlarmClock, "Despertador", "Biblioteca y datos", SettingsSection.LIBRARY, "alarma despertador"),
    SettingsSearchEntry(LucideIcons.Lock, "Estadísticas anónimas", "Privacidad", SettingsSection.PRIVACY, "privacidad estadisticas anonimas tendencias"),
    SettingsSearchEntry(LucideIcons.Download, "Buscar actualizaciones", "Acerca de Aural", SettingsSection.ABOUT, "actualizar version"),
    SettingsSearchEntry(LucideIcons.HeartFilled, "Apoyar a Aural", "Acerca de Aural", SettingsSection.ABOUT, "apoyar donar"),
    SettingsSearchEntry(LucideIcons.Mail, "Contacto", "Acerca de Aural", SettingsSection.ABOUT, "whatsapp correo instagram"),
    SettingsSearchEntry(LucideIcons.Info, "Acerca de AuralPlayer", "Acerca de Aural", SettingsSection.ABOUT, "acerca version"),
    SettingsSearchEntry(LucideIcons.FileText, "Licencia", "Acerca de Aural", SettingsSection.ABOUT, "licencia gpl"),
    SettingsSearchEntry(LucideIcons.Code, "Repositorio en GitHub", "Acerca de Aural", SettingsSection.ABOUT, "github codigo")
)

/** Título destino del buscador de Ajustes, si lo hay. */
private val LocalSettingsSearchHighlight =
    compositionLocalOf<String?> { null }

/**
 * Ancla del buscador para bloques que no son [SettingsRow]
 * (foto, Tu mood, artistas seguidos): si es el destino, se
 * desplaza a la vista y se resalta con el tema unos
 * segundos. Sin destino, no cambia nada.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Modifier.settingsSearchAnchor(
    title: String
): Modifier {
    val highlighted =
        LocalSettingsSearchHighlight.current == title
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(highlighted) {
        if (highlighted) {
            // Espera a que el slide de sección asiente.
            delay(450L)
            requester.bringIntoView()
        }
    }
    return this
        .bringIntoViewRequester(requester)
        .then(
            if (highlighted) {
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        MaterialTheme.colorScheme
                            .primaryContainer
                            .copy(alpha = 0.55f)
                    )
                    .border(
                        2.dp,
                        MaterialTheme.colorScheme.primary,
                        RoundedCornerShape(16.dp)
                    )
            } else {
                Modifier
            }
        )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    trailing: @Composable (() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    leading: @Composable (() -> Unit)? = null
) {
    // Destino del buscador: desplaza y resalta esta fila.
    val highlighted =
        LocalSettingsSearchHighlight.current == title
    val requester = remember { BringIntoViewRequester() }
    LaunchedEffect(highlighted) {
        if (highlighted) {
            delay(450L)
            requester.bringIntoView()
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .bringIntoViewRequester(requester)
            .padding(horizontal = 16.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(
                if (highlighted) {
                    MaterialTheme.colorScheme.primaryContainer
                        .copy(alpha = 0.55f)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                }
            )
            .border(
                if (highlighted) 2.dp else 1.dp,
                if (highlighted) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outlineVariant
                },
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
        if (leading != null) {
            leading()
        } else {
            AuralIcon(
                icon, contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
            )
        }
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
            AuralIcon(
                LucideIcons.Check, null,
                // Marca oscura sobre colores claros y blanca sobre oscuros.
                tint = if (android.graphics.Color.luminance(colorInt) > 0.5f) Color.Black else Color.White,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
