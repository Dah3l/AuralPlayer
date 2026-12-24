// Actividad principal: permisos, navegación de pantallas y mini-reproductor
package com.aural.player

import android.Manifest
import com.aural.player.shared.AuralLoadingIndicator
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.runtime.CompositionLocalProvider
import com.aural.player.ui.components.LocalNavAnimatedVisibilityScope
import com.aural.player.ui.components.LocalSharedTransitionScope
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.activity.ComponentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.size
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import android.app.Application
import com.aural.player.data.AuralMoodOption
import com.aural.player.data.Song
import com.aural.player.ui.components.MiniPlayer
import com.aural.player.ui.components.UndoBar
import com.aural.player.ui.components.MoodArtwork
import com.aural.player.ui.components.MoodSelector
import com.aural.player.ui.components.navBackSpec
import com.aural.player.ui.components.navForwardSpec
import com.aural.player.ui.components.navOverlayEnter
import com.aural.player.ui.components.navOverlayExit
import com.aural.player.ui.components.PageTouchScrim
import com.aural.player.ui.components.PeekingSkull
import com.aural.player.ui.components.DoomsdayAmbient
import com.aural.player.ui.screens.DetailScreen
import com.aural.player.ui.screens.DetailMenuOption
import com.aural.player.ui.screens.DetailOptionsMenu
import com.aural.player.ui.screens.MoreFromArtistSection
import com.aural.player.ui.screens.localPlaylistOptions
import com.aural.player.ui.screens.savedPlaylistOptions
import com.aural.player.ui.screens.FAVORITES_ID
import com.aural.player.ui.screens.DAILY_PLAYLIST_ID
import com.aural.player.ui.screens.RECENTLY_ADDED_ID
import com.aural.player.ui.screens.LibraryScreen
import com.aural.player.ui.screens.OnlineSongMenuSheet
import com.aural.player.ui.screens.SongActionsSheet
import com.aural.player.ui.screens.PodcastContinueScreen
import com.aural.player.ui.screens.PodcastDetailScreen
import com.aural.player.ui.screens.RadioStationDetailScreen
import com.aural.player.data.PodcastShow
import com.aural.player.data.RadioStation
import com.aural.player.youtube.OnlineCollectionResult
import com.aural.player.youtube.YTResult
import com.aural.player.ui.screens.LyricVideoDoneEffect
import com.aural.player.ui.screens.NowPlayingScreen
import com.aural.player.ui.screens.ThemesScreen
import com.aural.player.ui.theme.AuralTheme
import com.aural.player.ui.theme.AppTheme
import com.aural.player.data.SettingsStore
import com.aural.player.data.scheduleAnonymousStatsPing
import com.aural.player.data.UpdateCheckResult
import com.aural.player.data.UpdateInfo
import com.aural.player.data.checkForUpdate
import com.aural.player.ui.components.UpdateAvailableDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import androidx.compose.runtime.collectAsState
import com.aural.player.ui.components.SplashScreen
import com.aural.player.ui.screens.OnboardingScreen
import com.aural.player.data.OnboardingPrefs
import com.aural.player.data.StartupPrefs
import androidx.lifecycle.lifecycleScope
import com.aural.player.ui.theme.isChristmasWindow
import com.aural.player.ui.theme.isHalloweenWindow
import java.time.LocalDate
import com.aural.player.shared.LucideIcons
import com.aural.player.shared.AuralIcons
import com.aural.player.shared.AuralIcon
import com.aural.player.shared.AuralIconStyle
import com.aural.player.shared.AuralIconStyleState

/** Pantallas navegables de la app (navegación simple por estado). */
private sealed class Screen {
    data object Library : Screen()
    data object Themes : Screen()
    data object Donate : Screen()
    data object Contact : Screen()
    // albumId = identidad real del grupo (1.5.2); null entrando
    // por nombre (Estadísticas), como se abría siempre.
    data class Album(val title: String, val albumId: Long? = null) : Screen()
    data class Folder(val path: String) : Screen()
    data class Artist(val name: String) : Screen()
    data class Playlist(val id: String) : Screen()
    data class OnlineCollection(val collection: OnlineCollectionResult) : Screen()
    data class RadioStationDetail(val station: RadioStation) : Screen()
    data class PodcastDetail(val show: PodcastShow) : Screen()
    data object PodcastContinue : Screen()
    // Lista propia de «Tu mood» / «Porque escuchas»:
    // desde Inicio solo viaja la portada preview; las
    // canciones cargan al abrir, nunca antes.
    data class MoodDetail(
        val detailKey: String,
        val title: String,
        val seeds: List<String>,
        val coverUri: String?
    ) : Screen()
    data class SimilarDetail(
        val seeds: List<com.aural.player.youtube.SimilarSeed>,
        val excludeNames: Set<String>
    ) : Screen()
    // Perfil de artista afiliado por slug (Inicio o enlace).
    data class AffiliateArtist(val slug: String) : Screen()
}

class AuralMainActivity : ComponentActivity() {

    private val viewModel: AuralViewModel by viewModels()
    private lateinit var youTubeManager: com.aural.player.youtube.YouTubeManager

    /** El permiso de audio ya se pidió al menos una vez (para detectar el "no volver a preguntar"). */
    private var audioPermissionRequestedBefore = false

    /** Launcher de permisos: audio + notificaciones según la versión. */
    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        // Solo manda el permiso de AUDIO: el de notificaciones no debe
        // enmascarar una negativa de audio (antes se miraba con `any` y
        // la app creía tener permiso cuando no lo tenía).
        val audio = audioPermission()
        val granted = results[audio] == true
        // "No volver a preguntar": ya se pidió antes y el sistema ya no
        // muestra el diálogo (shouldShowRequestPermissionRationale = false).
        val permanentlyDenied = !granted && audioPermissionRequestedBefore &&
            !shouldShowRequestPermissionRationale(audio)
        viewModel.onPermissionResult(granted, permanentlyDenied)
    }

    /**
     * Al volver a la app (p. ej. de Ajustes tras conceder el permiso a
     * mano), re-comprueba el permiso de audio y escanea si hacía falta.
     */
    override fun onResume() {
        super.onResume()
        if (!viewModel.library.value.permissionGranted &&
            isGranted(audioPermission()) &&
            viewModel.library.value.songs.isEmpty()
        ) {
            viewModel.onPermissionResult(true)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.onAppOpened()
        // Estadísticas anónimas: ping diario solo release, con
        // retardo aleatorio; en debug ni se programa.
        scheduleAnonymousStatsPing(this)
        // Artistas afiliados: caché en disco al instante y
        // refresco como máximo cada 6 h al abrir.
        com.aural.player.data.AffiliateArtistsRepository
            .ensureLoaded(this)
        handleAudioSearchIntent(intent)
        handleIslandIntent(intent)
        handleAuralLinkIntent(intent)
        handleJamLinkIntent(intent)
        handleAffiliateLinkIntent(intent)
        handleM3uViewIntent(intent)
        handleAudioFileIntent(intent)
        youTubeManager = com.aural.player.youtube.YouTubeManager(this)
        handleDownloadIntent(intent)
        enableEdgeToEdge()
        requestNeededPermissions()

        // Auto-aplicado de los temas de temporada (una vez por arranque,
        // antes de pintar): Halloween (27-oct..1-nov) y Navidad (5-dic..26-dic).
        lifecycleScope.launch {
            val store = SettingsStore(this@AuralMainActivity)
            val year = LocalDate.now().year
            store.runSeasonalAutoTheme(isHalloweenWindow(), year)
            store.runChristmasAutoTheme(isChristmasWindow(), year)
        }

        // Método de antes para el primer pintado: tema, estilo
        // de iconos y Aurelio-visto se leen síncronos del espejo
        // StartupPrefs (SharedPreferences) y siembran el estado
        // ANTES de setContent. Así el primer frame ya sale con
        // el estilo/tema del usuario (sin pintar en Lucide y
        // recomponer toda la pantalla cuando DataStore emite)
        // y quien ya vio a Aurelio entra directo, sin caja gris
        // esperando a DataStore. DataStore sigue mandando: al
        // emitir corrige y re-sincroniza el espejo.
        val startupTheme = StartupPrefs.theme(this)
        val startupIconStyle = StartupPrefs.iconStyle(this)
        val startupAuriSeen = StartupPrefs.auriSeen(this)
        AuralIconStyleState.current =
            AuralIconStyle.fromId(startupIconStyle)

        setContent {
            // Una sola instancia: recrear el store en cada
            // recomposicion reiniciaba los collectAsState de
            // tema/estilo/vistos y podia dejar el arranque
            // esperando una emision que nunca llegaba (pantalla
            // gris, 2026-12-24).
            val settingsStore = remember {
                SettingsStore(this@AuralMainActivity)
            }
            val themeName by settingsStore.appTheme.collectAsState(initial = startupTheme ?: "BOSQUE")
            val iconStyleId by settingsStore.iconStyle.collectAsState(initial = startupIconStyle ?: "lucide")
            // Escribir estado global fuera de la composicion:
            // hacerlo dentro reinicia la composicion que lee
            // los iconos y puede ciclar el primer pintado.
            SideEffect {
                AuralIconStyleState.current =
                    AuralIconStyle.fromId(iconStyleId)
            }
            // Re-sincroniza el espejo de arranque solo cuando
            // DataStore confirma un valor distinto (temporada,
            // respaldo restaurado, primer arranque sin espejo).
            LaunchedEffect(themeName, iconStyleId) {
                if (themeName != startupTheme) {
                    StartupPrefs.putTheme(
                        this@AuralMainActivity, themeName
                    )
                }
                if (iconStyleId != startupIconStyle) {
                    StartupPrefs.putIconStyle(
                        this@AuralMainActivity, iconStyleId
                    )
                }
            }
            val appTheme = try {
                AppTheme.valueOf(themeName)
            } catch (e: Exception) {
                AppTheme.BOSQUE
            }
            AuralTheme(theme = appTheme) {
                // Único dueño del efecto «Aural Short listo»:
                // compartir desde el menú de canción, desde
                // Now Playing o desde Letras abre UN chooser.
                // Antes lo montaban Letras y Now Playing con
                // banderas y podía salir doble o ninguno.
                LyricVideoDoneEffect(enabled = true)
                // La presentación icónica de Aurelio ES el
                // onboarding. Sale una sola vez: a usuarios
                // nuevos y a quien ya pasó el onboarding
                // anterior pero aún no vio a Aurelio
                // presentarse (FeatureKeys.AURI). Al
                // terminarla o saltarla se marca vista y no
                // se repite al reabrir, tampoco en debug.
                // Novedades no la duplican.
                val onboardingSeen = remember {
                    OnboardingPrefs.isSeen(this@AuralMainActivity)
                }
                // null = DataStore aún no cargó: no decidir
                // a ciegas (seenFeatures arranca vacío y
                // enseñaría la presentación a todo el mundo).
                val seenFeatures by settingsStore.seenFeatures
                    .collectAsState(initial = null)
                var showOnboarding by remember {
                    mutableStateOf<Boolean?>(
                        when {
                            !onboardingSeen -> true
                            // Espejo síncrono: ya se presentó,
                            // entra directo sin esperar a
                            // DataStore (antes: caja gris).
                            startupAuriSeen == true -> false
                            else -> null
                        }
                    )
                }
                LaunchedEffect(seenFeatures) {
                    // Captura local: seenFeatures es propiedad
                    // delegada y Kotlin no hace smart cast
                    // sobre ella (Build rojo 2026-12-24).
                    val seen = seenFeatures
                    if (seen != null) {
                        val auriSeen =
                            com.aural.player.ui.components
                                .FeatureKeys.AURI in seen
                        if (auriSeen != startupAuriSeen) {
                            StartupPrefs.putAuriSeen(
                                this@AuralMainActivity, auriSeen
                            )
                        }
                        if (showOnboarding == null) {
                            showOnboarding = !auriSeen
                        }
                    }
                }
                // Red de seguridad del arranque en frio: si
                // DataStore no emite (corrupcion, bloqueo o
                // proceso despertado tras actualizar), nunca
                // quedarse en el fondo gris de espera. A los
                // 1,5 s se entra a la app; la presentacion de
                // Aurelio ya se vio en este telefono y, si no,
                // saldra en el proximo arranque sano.
                LaunchedEffect(Unit) {
                    kotlinx.coroutines.delay(1500L)
                    if (showOnboarding == null) {
                        showOnboarding = false
                    }
                }
                if (showOnboarding == null) {
                    // Un instante de fondo del tema mientras
                    // DataStore dice si Aurelio ya se
                    // presentó; nunca un destello de la app
                    // ni de la presentación por error.
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme
                                    .background
                            )
                    )
                } else if (showOnboarding == true) {
                    OnboardingScreen(
                        onFinish = {
                            run {
                                OnboardingPrefs.markSeen(this@AuralMainActivity)
                                // Aurelio ya se presentó:
                                // no se repite ni en
                                // novedades ni al reabrir.
                                viewModel.markFeatureSeen(
                                    com.aural.player.ui.components
                                        .FeatureKeys.AURI
                                )
                                // Si la última pose fue la de
                                // temporada, la racha no
                                // repite ese saludo.
                                com.aural.player.ui.components
                                    .auriSeasonalGreeting()
                                    ?.let {
                                        viewModel
                                            .markFeatureSeen(it.key)
                                    }
                            }
                            showOnboarding = false
                        }
                    )
                } else {
                    AuralApp(viewModel, youTubeManager = youTubeManager, settingsStore = settingsStore,
                        onToggleIsland = { toggleDynamicIsland(viewModel, settingsStore) },
                        onRequestAudioPermission = { requestAudioPermission() },
                        onOpenAppSettings = { openAppSettings() },
                        pendingIslandTab = pendingIslandTab,
                        onConsumeIslandTab = { pendingIslandTab = null },
                        pendingIslandHome = pendingIslandHome,
                        onConsumeIslandHome = { pendingIslandHome = false })
                }
            }
        }
    }

    override fun onNewIntent(intent: android.content.Intent) {
        super.onNewIntent(intent)
        handleAudioSearchIntent(intent)
        handleIslandIntent(intent)
        handleAuralLinkIntent(intent)
        handleJamLinkIntent(intent)
        handleAffiliateLinkIntent(intent)
        handleM3uViewIntent(intent)
        handleAudioFileIntent(intent)
        handleDownloadIntent(intent)
    }

    /** Abre la búsqueda por audio si el intent viene del tile de ajustes rápidos. */
    private fun handleAudioSearchIntent(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(
                com.aural.player.AudioSearchTileService.EXTRA_OPEN_AUDIO_SEARCH, false
            ) == true
        ) {
            viewModel.openAudioSearch()
            pendingIslandHome = true
        }
    }

    /**
     * v1.0.7: intents de la isla dinámica. EXTRA_OPEN_YOUTUBE_TAB abre la
     * pestaña de Descargas (búsqueda de YouTube); EXTRA_OPEN_AUDIO_SEARCH
     * (arriba) abre el reconocimiento.
     */
    /** Pestaña que la isla dinámica pidió abrir (estado observable). */
    var pendingIslandTab by mutableStateOf<Int?>(null)
    // v1.0.7: la isla pide ir al Home (Biblioteca, sin overlays).
    var pendingIslandHome by mutableStateOf(false)
        private set

    private fun handleIslandIntent(intent: android.content.Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN_YOUTUBE_TAB, false) == true) {
            pendingIslandTab = viewModel.libraryTabOrder.value
                .indexOf("downloads").takeIf { it >= 0 } ?: 4
            pendingIslandHome = true
        }
        if (intent?.getBooleanExtra(EXTRA_OPEN_HOME, false) == true) {
            pendingIslandHome = true
        }
    }

    /** Notificaciones de descarga: tocarlas abre Descargas y
     *  su acción «Cancelar» cancela esa descarga. */
    private fun handleDownloadIntent(intent: android.content.Intent?) {
        val kind = intent?.getStringExtra(EXTRA_CANCEL_DOWNLOAD_KIND)
            ?: return
        val key = intent.getStringExtra(EXTRA_CANCEL_DOWNLOAD_KEY)
            ?: return
        when (kind) {
            "youtube" -> if (::youTubeManager.isInitialized) {
                youTubeManager.cancelDownload(key)
            }
            "podcast" -> viewModel.cancelPodcastDownload(key)
        }
        pendingIslandTab = viewModel.libraryTabOrder.value
            .indexOf("downloads").takeIf { it >= 0 } ?: 4
        pendingIslandHome = true
    }

    /**
     * v1.0.9: Aural link — un enlace compartido abre la app en Descargas
     * buscando la canción. Reusa requestYouTubeSearch: LibraryScreen cambia
     * sola a la pestaña y busca (el mismo mecanismo del reconocimiento).
     */
    private fun handleAuralLinkIntent(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        val query = com.aural.player.AuralLink.parseToQuery(intent.data) ?: return
        pendingIslandTab = viewModel.libraryTabOrder.value
            .indexOf("downloads").takeIf { it >= 0 } ?: 4
        pendingIslandHome = true
        viewModel.requestYouTubeSearch(query)
    }

    /**
     * Invitación Jam (aural://jam?code=XXXX): abre Radio Aural y
     * la pantalla entra a la sala con el nombre del perfil.
     */
    private fun handleJamLinkIntent(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        // Jam local: QR del anfitrión escaneado con la cámara
        // del sistema (aural://jamlocal?h=IP&p=puerto&c=CÓDIGO).
        val data = intent.data
        if (data?.scheme == "aural" && data.host == "jamlocal") {
            val invite = com.aural.player.shared
                .parseLocalJamInvite(data.toString())
            if (invite != null) {
                viewModel.requestLocalJamJoin(invite.typedText)
            }
            return
        }
        val code = com.aural.player.AuralLink.parseJamCode(intent.data)
            ?: return
        // Sin pendingIslandHome: ese efecto cierra overlays y
        // pelearía con la apertura de Radio Aural.
        viewModel.requestJamJoin(code)
    }

    /**
     * Enlace de artista afiliado
     * (https://auralplayer.onrender.com/artista/<slug>):
     * abre su perfil, mismo patrón pending que Party.
     */
    private fun handleAffiliateLinkIntent(
        intent: android.content.Intent?
    ) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) {
            return
        }
        val slug = com.aural.player.AuralLink
            .parseAffiliateSlug(intent.data) ?: return
        viewModel.requestAffiliateArtist(slug)
    }

    /**
     * Un archivo .m3u abierto con Aural (p. ej. desde WhatsApp)
     * se importa como playlist en el acto.
     */
    private fun handleM3uViewIntent(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        val data = intent.data ?: return
        if (data.scheme != "content" && data.scheme != "file") return
        // Punto 11: solo .m3u entra por aquí; un archivo de audio
        // abierto con Aural va a handleAudioFileIntent, no se importa.
        val type = intent.type?.lowercase() ?: ""
        val path = (data.path ?: "").lowercase()
        val isM3u = type.contains("mpegurl") ||
            path.endsWith(".m3u") || path.endsWith(".m3u8") ||
            path.endsWith(".m3u.txt") ||
            ((type == "application/octet-stream" || type == "text/plain") &&
                displayNameOf(data).lowercase().let {
                    it.endsWith(".m3u") || it.endsWith(".m3u8") ||
                        it.endsWith(".m3u.txt")
                })
        if (!isM3u) return
        // El filtro del manifiesto ya decide qué archivos llegan
        // aquí; no se rechaza en silencio por el tipo que declare
        // la app que lo entrega (WhatsApp lo da como documento).
        pendingIslandTab = viewModel.libraryTabOrder.value
            .indexOf("playlists").takeIf { it >= 0 }
        pendingIslandHome = true
        viewModel.importM3u(this, data)
    }

    private fun displayNameOf(uri: android.net.Uri): String {
        var name = ""
        runCatching {
            contentResolver.query(
                uri,
                arrayOf(android.provider.OpenableColumns.DISPLAY_NAME),
                null, null, null
            )?.use { c -> if (c.moveToFirst()) name = c.getString(0) ?: "" }
        }
        return name
    }

    /**
     * Punto 11: archivo de audio abierto con Aural («Abrir con»).
     * Suena directo, sin importarlo a la biblioteca.
     */
    private fun handleAudioFileIntent(intent: android.content.Intent?) {
        if (intent?.action != android.content.Intent.ACTION_VIEW) return
        val data = intent.data ?: return
        if (data.scheme != "content" && data.scheme != "file") return
        val type = intent.type?.lowercase() ?: ""
        if (type.contains("mpegurl")) return
        val name = displayNameOf(data).lowercase()
        val path = (data.path ?: "").lowercase()
        val exts = listOf(".mp3", ".m4a", ".flac", ".ogg", ".wav", ".opus")
        val isAudio = type.startsWith("audio/") ||
            exts.any { name.endsWith(it) || path.endsWith(it) }
        if (!isAudio) return
        pendingIslandHome = true
        viewModel.playExternalAudioFile(this, data)
    }

    companion object {
        /** Extra para abrir la pestaña de Descargas (isla dinámica → YouTube). */
        const val EXTRA_OPEN_YOUTUBE_TAB = "com.aural.player.EXTRA_OPEN_YOUTUBE_TAB"
        const val EXTRA_CANCEL_DOWNLOAD_KIND =
            "com.aural.player.EXTRA_CANCEL_DOWNLOAD_KIND"
        const val EXTRA_CANCEL_DOWNLOAD_KEY =
            "com.aural.player.EXTRA_CANCEL_DOWNLOAD_KEY"
        const val EXTRA_OPEN_HOME = "com.aural.player.EXTRA_OPEN_HOME"
    }

    /**
     * v1.0.7: activa/desactiva la isla dinámica. Si falta el permiso de
     * overlay, abre los ajustes del sistema para concederlo; si ya está
     * concedido, alterna el ajuste.
     */
    private fun toggleDynamicIsland(
        viewModel: AuralViewModel,
        settingsStore: SettingsStore
    ) {
        if (!android.provider.Settings.canDrawOverlays(this)) {
            // Pedir el permiso en los ajustes del sistema.
            val intent = android.content.Intent(
                android.provider.Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                android.net.Uri.parse("package:$packageName")
            )
            startActivity(intent)
            android.widget.Toast.makeText(
                this,
                "Activa \"Permitir mostrar sobre otras apps\" y vuelve a tocar Dynamic Aural",
                android.widget.Toast.LENGTH_LONG
            ).show()
            return
        }
        val currentlyEnabled = viewModel.islandEnabled.value
        viewModel.setIslandEnabled(!currentlyEnabled)
        android.widget.Toast.makeText(
            this,
            if (!currentlyEnabled) "Dynamic Aural activado" else "Dynamic Aural desactivado",
            android.widget.Toast.LENGTH_SHORT
        ).show()
    }

    /**
     * Solicita READ_MEDIA_AUDIO en Android 13+ o READ_EXTERNAL_STORAGE
     * en versiones anteriores. El permiso de notificaciones se pide
     * en contexto (al ver la primera racha), nunca en frío.
     */
    private fun requestNeededPermissions() {
        val needed = mutableListOf<String>()
        val audioPermission = audioPermission()
        if (!isGranted(audioPermission)) needed += audioPermission

        if (needed.isEmpty()) {
            // Ya concedidos previamente: escanear directamente
            viewModel.onPermissionResult(true)
        } else {
            audioPermissionRequestedBefore = true
            permissionLauncher.launch(needed.toTypedArray())
        }
    }

    /** Permiso de audio según la versión: READ_MEDIA_AUDIO (13+) o READ_EXTERNAL_STORAGE. */
    private fun audioPermission(): String =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }

    /** Vuelve a pedir solo el permiso de audio (botón "Dar permiso" de la pantalla de permisos). */
    private fun requestAudioPermission() {
        audioPermissionRequestedBefore = true
        permissionLauncher.launch(arrayOf(audioPermission()))
    }

    /** Abre los Ajustes de la app para conceder el permiso a mano (botón "Abrir Ajustes"). */
    private fun openAppSettings() {
        val intent = Intent(
            android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.parse("package:$packageName")
        )
        startActivity(intent)
    }

    private fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(this, permission) == PackageManager.PERMISSION_GRANTED
}

// ---------------------------------------------------------------------------
// Raíz de la interfaz
// ---------------------------------------------------------------------------

@Composable
private fun AuralApp(viewModel: AuralViewModel,
    youTubeManager: com.aural.player.youtube.YouTubeManager?,
    settingsStore: SettingsStore,
    onToggleIsland: () -> Unit = {},
    // Pantalla de permisos: re-pedir el diálogo o abrir Ajustes.
    onRequestAudioPermission: () -> Unit = {},
    onOpenAppSettings: () -> Unit = {},
    pendingIslandTab: Int? = null,
    onConsumeIslandTab: () -> Unit = {},
    pendingIslandHome: Boolean = false,
    onConsumeIslandHome: () -> Unit = {}) {
    var screen by remember { mutableStateOf<Screen>(Screen.Library) }
    val library by viewModel.library.collectAsStateWithLifecycle()
    var showSplash by remember { mutableStateOf(true) }
    // El splash se oculta cuando la biblioteca termina de cargar, con
    // un mínimo de 1,8 s para que el logo se lea y dé tiempo a cargar
    // los componentes, y 3 s de tope.
    val splashThemeName by settingsStore.appTheme.collectAsState(initial = "BOSQUE")
    val splashHalloween = splashThemeName == AppTheme.HALLOWEEN.name
    val splashChristmas = splashThemeName == AppTheme.CHRISTMAS.name
    val splashDoomsday = splashThemeName == AppTheme.DOOMSDAY.name
    val splashStartedAt = remember { System.currentTimeMillis() }
    androidx.compose.runtime.LaunchedEffect(library.isLoading) {
        if (!library.isLoading) {
            val elapsed = System.currentTimeMillis() - splashStartedAt
            if (elapsed < 1800) kotlinx.coroutines.delay(1800 - elapsed)
            showSplash = false
        }
    }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(3000L)
        showSplash = false
    }
    // Estados elevados: sobreviven a la navegación para recordar posición
    val songsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val albumsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val foldersListState = androidx.compose.foundation.lazy.rememberLazyListState()
    val artistsGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    val playlistsListState = androidx.compose.foundation.lazy.rememberLazyListState()
    // El pager vive aquí para que al volver de un detalle siga en la misma pestaña.
    // Su número de páginas sigue el orden real de pestañas (con Emisoras y
    // Podcasts son 9): un número fijo dejaba fuera las últimas pestañas.
    val libraryTabOrder by viewModel.libraryTabOrder.collectAsStateWithLifecycle()
    val libraryPagerState = androidx.compose.foundation.pager.rememberPagerState(
        pageCount = { libraryTabOrder.size.coerceAtLeast(1) }
    )
    val themesGridState = androidx.compose.foundation.lazy.grid.rememberLazyGridState()
    // Estados de scroll de cada detalle, por destino: al volver atrás la
    // lista queda donde estaba (cada álbum, artista y playlist por separado)
    val detailListStates = remember {
        mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>()
    }
    fun detailListState(key: String) =
        detailListStates.getOrPut(key) { androidx.compose.foundation.lazy.LazyListState() }
    var libraryTab by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(0) }
    // La pestaña activa siempre dentro del rango válido del orden actual:
    // pills y pager quedan alineados aunque el orden cambie de tamaño.
    androidx.compose.runtime.LaunchedEffect(libraryTabOrder.size) {
        libraryTab = libraryTab.coerceIn(0, libraryTabOrder.lastIndex.coerceAtLeast(0))
    }
    // v1.0.7: la isla dinámica puede pedir abrir la pestaña de Descargas.
    androidx.compose.runtime.LaunchedEffect(pendingIslandTab) {
        pendingIslandTab?.let {
            libraryTab = it
            onConsumeIslandTab()
        }
    }
    var showNowPlaying by remember { mutableStateOf(false) }
    // v1.0.7: pantalla propia del ecualizador (overlay a pantalla completa).
    var showEqualizerScreen by remember { mutableStateOf(false) }
    // v1.0.7: pantalla de Ajustes (lo que antes vivía en el menú ⋮).
    var showSettingsScreen by remember { mutableStateOf(false) }
    // v1.1.0: pantalla "Tu Top 10" (overlay a pantalla completa).
    var showTop10Screen by remember { mutableStateOf(false) }
    // Radio Aural + salas Jam (overlay como Estadísticas).
    var showRadioJamScreen by remember { mutableStateOf(false) }
    val pendingJamCode by viewModel.pendingJamCode
        .collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(pendingJamCode) {
        if (pendingJamCode != null) showRadioJamScreen = true
    }
    val pendingAffiliateSlug by viewModel.pendingAffiliateSlug
        .collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(pendingAffiliateSlug) {
        val slug = pendingAffiliateSlug
        if (slug != null) {
            screen = Screen.AffiliateArtist(slug)
            viewModel.clearPendingAffiliateSlug()
        }
    }
    val pendingLocalJam by viewModel.pendingLocalJam
        .collectAsStateWithLifecycle()
    androidx.compose.runtime.LaunchedEffect(pendingLocalJam) {
        if (pendingLocalJam != null) showRadioJamScreen = true
    }
    // v1.0.7: la isla pide ir al Home: Biblioteca visible y sin overlays
    // (ni Now Playing, ni Ajustes, ni Ecualizador) para que la pestaña
    // pedida se abra directamente donde toca.
    androidx.compose.runtime.LaunchedEffect(pendingIslandHome) {
        if (pendingIslandHome) {
            screen = Screen.Library
            showNowPlaying = false
            showEqualizerScreen = false
            showSettingsScreen = false
            showTop10Screen = false
            showRadioJamScreen = false
            onConsumeIslandHome()
        }
    }
    // Resultado de importar un .m3u: diálogo visible, no solo aviso.
    val m3uImportResult by viewModel.m3uImportResult
        .collectAsStateWithLifecycle()
    m3uImportResult?.let { message ->
        AlertDialog(
            onDismissRequest = { viewModel.clearM3uImportResult() },
            title = { Text("Importar playlist") },
            text = { Text(message) },
            confirmButton = {
                TextButton(onClick = { viewModel.clearM3uImportResult() }) {
                    Text("Entendido")
                }
            }
        )
    }
    // «Empezar Jam» (parte 4): confirmar salir de la sala
    // actual, progreso buscando equivalentes locales y aviso
    // si no se creó. Nada de esto falla en silencio.
    val jamStartUi by viewModel.jamStartUi
        .collectAsStateWithLifecycle()
    jamStartUi?.let { jamStart ->
        when {
            jamStart.chooseCreateMode -> {
                // Sin sala activa (o sala nueva elegida):
                // online o local antes de resolver nada.
                AlertDialog(
                    onDismissRequest = {
                        viewModel.cancelJamStart()
                    },
                    title = { Text("Empezar Aural Party") },
                    text = {
                        Column {
                            Text(
                                "«${jamStart.chooseTitle ?: ""}»" +
                                    if (jamStart
                                            .chooseSongCount > 1
                                    ) {
                                        " (${jamStart.chooseSongCount} canciones)"
                                    } else {
                                        ""
                                    } +
                                    ": ¿cómo lo empezamos?"
                            )
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    viewModel
                                        .chooseCreateJamOnline()
                                },
                                modifier =
                                    Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Aural Party online",
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    fontWeight =
                                        FontWeight.Bold
                                )
                            }
                            Text(
                                "Cada quien desde donde esté; " +
                                    "las canciones se buscan " +
                                    "en línea.",
                                style = MaterialTheme
                                    .typography.bodySmall,
                                color = MaterialTheme
                                    .colorScheme
                                    .onSurfaceVariant
                            )
                            Spacer(Modifier.height(8.dp))
                            TextButton(
                                onClick = {
                                    viewModel
                                        .chooseCreateJamLocal()
                                },
                                modifier =
                                    Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Aural Party local",
                                    modifier = Modifier
                                        .fillMaxWidth(),
                                    fontWeight =
                                        FontWeight.Bold
                                )
                            }
                            Text(
                                "Misma WiFi o punto de " +
                                    "acceso; tus canciones " +
                                    "suenan tal cual desde " +
                                    "tu teléfono.",
                                style = MaterialTheme
                                    .typography.bodySmall,
                                color = MaterialTheme
                                    .colorScheme
                                    .onSurfaceVariant
                            )
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.cancelJamStart()
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }
            jamStart.chooseRoomName != null -> {
                // Selector de destino (bloque 5): sala
                // actual con permiso o Jam nuevo.
                AlertDialog(
                    onDismissRequest = {
                        viewModel.cancelJamStart()
                    },
                    title = { Text("Aural Party") },
                    text = {
                        Column {
                            Text(
                                "«${jamStart.chooseTitle ?: ""}»" +
                                    if (jamStart
                                            .chooseSongCount > 1
                                    ) {
                                        " (${jamStart.chooseSongCount} canciones)"
                                    } else {
                                        ""
                                    } +
                                    ": ¿a dónde va?"
                            )
                            Spacer(Modifier.height(8.dp))
                            // Dos variantes en sala activa
                            // según permiso: reproducir
                            // directamente solo quien manda;
                            // añadir a la cola según permiso
                            // de añadir.
                            if (jamStart.chooseCanPlayDirect) {
                                TextButton(
                                    onClick = {
                                        viewModel
                                            .chooseJamDestinationPlayDirect()
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {
                                    AuralIcon(
                                        AuralIcons.Play,
                                        null
                                    )
                                    Spacer(
                                        Modifier.size(8.dp)
                                    )
                                    Text(
                                        "Reproducir directamente en " +
                                            "«${jamStart.chooseRoomName}»",
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        fontWeight =
                                            FontWeight.Bold
                                    )
                                }
                            }
                            if (jamStart.chooseCanAddQueue) {
                                TextButton(
                                    onClick = {
                                        viewModel
                                            .chooseJamDestinationCurrent()
                                    },
                                    modifier =
                                        Modifier.fillMaxWidth()
                                ) {
                                    AuralIcon(
                                        LucideIcons.ListPlus,
                                        null
                                    )
                                    Spacer(
                                        Modifier.size(8.dp)
                                    )
                                    Text(
                                        "Añadir a la cola de " +
                                            "«${jamStart.chooseRoomName}»" +
                                            " (${jamStart.chooseQueueCount} en cola)",
                                        modifier = Modifier
                                            .fillMaxWidth(),
                                        fontWeight =
                                            FontWeight.Bold
                                    )
                                }
                            }
                            TextButton(
                                onClick = {
                                    viewModel
                                        .chooseJamDestinationNew()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    "Empezar Aural Party nuevo",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                )
                            }
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.cancelJamStart()
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }
            jamStart.confirmLeaveFrom != null -> {
                AlertDialog(
                    onDismissRequest = {
                        viewModel.cancelJamStart()
                    },
                    title = { Text("Empezar Aural Party") },
                    text = {
                        Text(
                            "Ya estás en " +
                                "«${jamStart.confirmLeaveFrom}». " +
                                "Al empezar este Aural Party saldrás " +
                                "de la actual. ¿Seguir?"
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.confirmJamStartLeave()
                            }
                        ) { Text("Salir y empezar") }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.cancelJamStart()
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }
            jamStart.preparingTitle != null -> {
                AlertDialog(
                    onDismissRequest = {},
                    title = { Text("Empezar Aural Party") },
                    text = {
                        Column {
                            Row(
                                verticalAlignment =
                                    Alignment.CenterVertically
                            ) {
                                AuralLoadingIndicator(
                                    Modifier.size(22.dp)
                                )
                                Text(
                                    "  Preparando " +
                                        "«${jamStart.preparingTitle}»…",
                                    style = MaterialTheme
                                        .typography.bodyMedium
                                )
                            }
                            Text(
                                "Buscando las canciones en " +
                                    "línea: " +
                                    "${jamStart.preparingDone} " +
                                    "de " +
                                    "${jamStart.preparingTotal}",
                                style = MaterialTheme.typography
                                    .bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                modifier = Modifier
                                    .padding(top = 10.dp)
                            )
                        }
                    },
                    confirmButton = {},
                    dismissButton = {
                        TextButton(
                            onClick = {
                                viewModel.cancelJamStart()
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }
            jamStart.message != null -> {
                AlertDialog(
                    onDismissRequest = {
                        viewModel.clearJamStartMessage()
                    },
                    title = { Text("Empezar Aural Party") },
                    text = { Text(jamStart.message ?: "") },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                viewModel.clearJamStartMessage()
                            }
                        ) { Text("Entendido") }
                    }
                )
            }
        }
    }
    // Análisis de la playlist recibida: espera y vista previa.
    val m3uAnalyzing by viewModel.m3uAnalyzing
        .collectAsStateWithLifecycle()
    val m3uImportPreview by viewModel.m3uImportPreview
        .collectAsStateWithLifecycle()
    if (m3uAnalyzing && m3uImportPreview == null) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Playlist recibida") },
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    AuralLoadingIndicator(Modifier.size(22.dp))
                    Text(
                        "  Analizando la playlist…",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            },
            confirmButton = {}
        )
    }
    val importContext = androidx.compose.ui.platform.LocalContext.current
    m3uImportPreview?.let { preview ->
        val localCount = preview.entries.count {
            it.state == AuralViewModel.ImportEntryState.LOCAL
        }
        val onlineCount = preview.entries.count {
            it.state == AuralViewModel.ImportEntryState.ONLINE
        }
        val unresolvedCount = preview.entries.count {
            it.state == AuralViewModel.ImportEntryState.UNRESOLVED
        }
        AlertDialog(
            onDismissRequest = { viewModel.cancelM3uImport() },
            title = { Text(preview.name) },
            text = {
                Column {
                    Text(
                        "$localCount en tu dispositivo · " +
                            "$onlineCount en línea · " +
                            "$unresolvedCount por resolver",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyColumn(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = 340.dp)
                            .padding(top = 10.dp)
                    ) {
                        items(preview.entries) { entry ->
                            Row(
                                Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        entry.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (entry.artist.isNotBlank()) {
                                        Text(
                                            entry.artist,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme
                                                .onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Text(
                                    when (entry.state) {
                                        AuralViewModel.ImportEntryState.LOCAL ->
                                            "En tu dispositivo"
                                        AuralViewModel.ImportEntryState.ONLINE ->
                                            "En línea"
                                        AuralViewModel.ImportEntryState.UNRESOLVED ->
                                            "Por resolver"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = when (entry.state) {
                                        AuralViewModel.ImportEntryState.LOCAL ->
                                            MaterialTheme.colorScheme.primary
                                        AuralViewModel.ImportEntryState.ONLINE ->
                                            MaterialTheme.colorScheme.tertiary
                                        AuralViewModel.ImportEntryState.UNRESOLVED ->
                                            MaterialTheme.colorScheme.error
                                    }
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { viewModel.confirmM3uImport(importContext) }) {
                    Text("Añadir")
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelM3uImport() }) {
                    Text("Cancelar")
                }
            }
        )
    }
    // Aviso al tocar una canción que no está en el dispositivo.
    val missingSongPrompt by viewModel.missingSongPrompt
        .collectAsStateWithLifecycle()
    val downloadedOnlineMedia by viewModel.downloadedOnlineMedia
        .collectAsStateWithLifecycle()
    missingSongPrompt?.let { prompt ->
        when (prompt) {
            is AuralViewModel.MissingSongPrompt.Online -> {
                val generalQuality by viewModel.downloadQuality
                    .collectAsStateWithLifecycle()
                val askQuality by viewModel.askDownloadQuality
                    .collectAsStateWithLifecycle()
                var quality by remember(prompt.song.id, generalQuality) {
                    mutableStateOf(generalQuality)
                }
                AlertDialog(
                    onDismissRequest = { viewModel.clearMissingSongPrompt() },
                    title = { Text("Canción no descargada") },
                    text = {
                        Column {
                            Text(
                                "«${prompt.song.title}» no está en tu " +
                                    "dispositivo. ¿La descargas desde YouTube?"
                            )
                            if (askQuality) {
                                Spacer(Modifier.height(8.dp))
                                com.aural.player.ui.screens
                                    .DownloadQualitySelector(
                                        selectedQuality = quality,
                                        onQualityChange = { quality = it },
                                        totalDurationSec =
                                            (prompt.song.durationMs / 1000L)
                                                .takeIf { it > 0 } ?: 210L
                                    )
                            }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            viewModel.clearMissingSongPrompt()
                            val videoId = prompt.song.onlineVideoId
                            if (videoId != null) {
                                viewModel.downloadMissingOnlineSong(
                                    youTubeManager,
                                    com.aural.player.youtube.YTResult(
                                        videoId = videoId,
                                        title = prompt.song.title,
                                        artist = prompt.song.artist,
                                        durationSec =
                                            prompt.song.durationMs / 1000L,
                                        thumbnailUrl =
                                            prompt.song.albumArtUri,
                                        thumbnailLargeUrl =
                                            prompt.song.albumArtLargeUri,
                                        album = prompt.song.album
                                            .takeIf { it.isNotBlank() }
                                    ),
                                    quality
                                )
                            }
                        }) { Text("Descargar") }
                    },
                    dismissButton = {
                        Row {
                            TextButton(onClick = {
                                viewModel.clearMissingSongPrompt()
                                viewModel.playSongs(
                                    prompt.queue, prompt.index, null
                                )
                            }) { Text("Escuchar en línea") }
                            TextButton(onClick = {
                                viewModel.clearMissingSongPrompt()
                            }) { Text("Cancelar") }
                        }
                    }
                )
            }
            is AuralViewModel.MissingSongPrompt.Unresolved -> {
                val playlistsForPrompt by viewModel.playlists
                    .collectAsStateWithLifecycle()
                val freshEntry = playlistsForPrompt
                    .firstOrNull { it.id == prompt.playlistId }
                    ?.unavailable
                    ?.firstOrNull {
                        it.position == prompt.entry.position &&
                            it.title == prompt.entry.title
                    } ?: prompt.entry
                androidx.compose.runtime.LaunchedEffect(
                    prompt.playlistId, freshEntry.candidateVideoId
                ) {
                    if (freshEntry.candidateVideoId == null) {
                        viewModel.resolveUnavailableCandidates(
                            youTubeManager, prompt.playlistId
                        )
                    }
                }
                val generalQuality by viewModel.downloadQuality
                    .collectAsStateWithLifecycle()
                val askQuality by viewModel.askDownloadQuality
                    .collectAsStateWithLifecycle()
                var quality by remember(
                    freshEntry.candidateVideoId, generalQuality
                ) { mutableStateOf(generalQuality) }
                AlertDialog(
                    onDismissRequest = { viewModel.clearMissingSongPrompt() },
                    title = { Text("Canción no disponible") },
                    text = {
                        Column {
                            Text(
                                if (freshEntry.candidateVideoId != null) {
                                    "«${freshEntry.title}» no está en tu " +
                                        "dispositivo. Encontramos: " +
                                        "«${freshEntry.candidateTitle ?: ""}» de " +
                                        "${freshEntry.candidateArtist ?: ""}. " +
                                        "¿La descargas desde YouTube?"
                                } else {
                                    "«${freshEntry.title}» no está en tu " +
                                        "dispositivo. Buscando en YouTube…"
                                }
                            )
                            if (freshEntry.candidateVideoId != null &&
                                askQuality
                            ) {
                                Spacer(Modifier.height(8.dp))
                                com.aural.player.ui.screens
                                    .DownloadQualitySelector(
                                        selectedQuality = quality,
                                        onQualityChange = { quality = it },
                                        totalDurationSec =
                                            freshEntry.candidateDurationSec
                                                .takeIf { it > 0 } ?: 210L
                                    )
                            }
                        }
                    },
                    confirmButton = {
                        if (freshEntry.candidateVideoId != null) {
                            TextButton(onClick = {
                                viewModel.acceptUnavailableCandidate(
                                    youTubeManager, prompt.playlistId,
                                    freshEntry, download = true,
                                    quality = quality
                                )
                            }) { Text("Descargar") }
                        }
                    },
                    dismissButton = {
                        Row {
                            if (freshEntry.candidateVideoId != null) {
                                TextButton(onClick = {
                                    viewModel.acceptUnavailableCandidate(
                                        youTubeManager, prompt.playlistId,
                                        freshEntry, download = false
                                    )
                                }) { Text("Escuchar en línea") }
                            }
                            TextButton(onClick = {
                                viewModel.clearMissingSongPrompt()
                                viewModel.setSearchOnline(true)
                                viewModel.setQuery(
                                    listOf(freshEntry.artist, freshEntry.title)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" ")
                                )
                                libraryTab = viewModel.libraryTabOrder.value
                                    .indexOf("songs").coerceAtLeast(0)
                                screen = Screen.Library
                            }) { Text("Buscar otra") }
                            TextButton(onClick = {
                                viewModel.clearMissingSongPrompt()
                            }) { Text("Cancelar") }
                        }
                    }
                )
            }
        }
    }
    // Confirmación de descarga con tamaño, como en álbumes.
    val missingDownloadConfirm by viewModel.missingDownloadConfirm
        .collectAsStateWithLifecycle()
    missingDownloadConfirm?.let { confirm ->
        val downloadQuality by viewModel.downloadQuality
            .collectAsStateWithLifecycle()
        var quality by remember(confirm.playlistId, downloadQuality) {
            mutableStateOf(downloadQuality)
        }
        val totalSec = confirm.results.sumOf {
            if (it.durationSec > 0) it.durationSec else 210L
        }
        AlertDialog(
            onDismissRequest = { viewModel.cancelMissingDownload() },
            title = { Text("Descargar lo que falta") },
            text = {
                Column {
                    Text(
                        "Se descargarán ${confirm.results.size} canciones, " +
                            "una detrás de otra." +
                            if (viewModel.isMeteredConnection()) {
                                "\n\nEstás con datos móviles: " +
                                    "la descarga consumirá ese saldo."
                            } else {
                                ""
                            }
                    )
                    Spacer(Modifier.height(8.dp))
                    com.aural.player.ui.screens.DownloadQualitySelector(
                        selectedQuality = quality,
                        onQualityChange = { quality = it },
                        totalDurationSec = totalSec
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.confirmMissingDownload(youTubeManager, quality)
                }) { Text("Descargar") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelMissingDownload() }) {
                    Text("Cancelar")
                }
            }
        )
    }
    // Aviso de datos incompletos la primera vez que se comparte.
    val pendingShare by viewModel.pendingShare
        .collectAsStateWithLifecycle()
    if (pendingShare != null) {
        val shareContext = androidx.compose.ui.platform.LocalContext.current
        AlertDialog(
            onDismissRequest = { viewModel.cancelShareWarning() },
            title = { Text("Antes de compartir") },
            text = {
                Text(
                    "Si alguna canción tiene el título o el artista " +
                        "incompleto, quien reciba la playlist podría " +
                        "no encontrarla o escuchar otra versión. " +
                        "Un repaso rápido a los datos evita sorpresas."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.confirmShareWarning(shareContext)
                }) { Text("Compartir") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.cancelShareWarning() }) {
                    Text("Cancelar")
                }
            }
        )
    }
    var songMenuTarget by remember { mutableStateOf<Song?>(null) }
    // Playlist desde la que se abrió el menú de canción (null si fue desde
    // la biblioteca, un álbum o un artista): cambia "Añadir a playlist"
    // por "Eliminar de la lista"
    var songMenuPlaylistId by remember { mutableStateOf<String?>(null) }

    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
        val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
        val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val playbackMessage by viewModel.playback.message.collectAsStateWithLifecycle()
    val messageContext = LocalContext.current
    LaunchedEffect(playbackMessage) {
        val text = playbackMessage ?: return@LaunchedEffect
        android.widget.Toast.makeText(
            messageContext,
            text,
            if (text.length > 55) android.widget.Toast.LENGTH_LONG
            else android.widget.Toast.LENGTH_SHORT
        ).show()
        viewModel.playback.clearMessage()
    }

    // Diagnóstico de la escalera agotada: modal con el detalle
    // completo por cliente y botón de copiar. Queda hasta que
    // el usuario lo cierra; no se pierde al saltar de canción.
    val diagnosticReport by viewModel.playback.diagnosticReport.collectAsStateWithLifecycle()
    diagnosticReport?.let { report ->
        val clipboard = LocalClipboardManager.current
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Diagnóstico de reproducción") },
            text = {
                Text(
                    report,
                    Modifier
                        .heightIn(max = 320.dp)
                        .verticalScroll(rememberScrollState())
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    clipboard.setText(AnnotatedString(report))
                    android.widget.Toast.makeText(
                        messageContext,
                        "Diagnóstico copiado",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }) { Text("Copiar") }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.playback.clearDiagnosticReport() }) {
                    Text("Cerrar")
                }
            }
        )
    }

    // ---- Aviso de nueva versión: cada media hora al abrir, en silencio si falla ----
    val updateContext = LocalContext.current
    val updateScope = rememberCoroutineScope()
    var updateInfo by remember { mutableStateOf<UpdateInfo?>(null) }
    LaunchedEffect(Unit) {
        val dismissed = settingsStore.dismissedUpdateVersion.first()
        val lastCheck = settingsStore.lastUpdateCheckMs.first()
        val now = System.currentTimeMillis()
        // En debug el chequeo es real contra el manifiesto de
        // prueba y sin espera: cada apertura comprueba. En
        // release, como mucho una comprobación automática cada
        // media hora al abrir la app (la manual sigue inmediata).
        if (!com.aural.player.BuildConfig.DEBUG &&
            now - lastCheck < 30L * 60L * 1000L
        ) {
            // Sin chequeo de red, pero si hay una actualización
            // ya descargada y guardada se ofrece instalarla:
            // no hace falta descargar nada para eso.
            val saved = com.aural.player.data.savedUpdate(updateContext)
            if (saved != null && saved.version != dismissed) {
                val snoozedAt =
                    settingsStore.updateSnoozedAtMs.first()
                val snoozed = now - snoozedAt <
                    3L * 24L * 60L * 60L * 1000L
                if (!snoozed) {
                    updateInfo = com.aural.player.data.UpdateInfo(
                        version = saved.version,
                        url = "",
                        apkSha256 = saved.apkSha256,
                        apkSizeBytes = saved.file.length(),
                        savedApk = true
                    )
                }
            }
            return@LaunchedEffect
        }
        settingsStore.setLastUpdateCheckMs(now)
        when (val result = checkForUpdate(updateContext)) {
            is UpdateCheckResult.Available -> {
                // Guardar las novedades ofrecidas: al instalar
                // esa versión, el modal de novedades muestra
                // estas mismas, no un texto fijo.
                result.info.novedades?.let { novedades ->
                    settingsStore.setPendingNews(
                        result.info.version, novedades
                    )
                }
                val snoozedAt = settingsStore.updateSnoozedAtMs.first()
                val snoozed = now - snoozedAt < 3L * 24L * 60L * 60L * 1000L
                if (result.info.version != dismissed && !snoozed) {
                    updateInfo = result.info
                }
            }
            else -> {}
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Box(
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Atrás en detalle -> vuelve a la biblioteca (conserva posición)
            androidx.activity.compose.BackHandler(enabled = screen != Screen.Library) {
                screen = Screen.Library
            }
            // Atrás en Now Playing -> vuelve a la pantalla anterior
            androidx.activity.compose.BackHandler(enabled = showNowPlaying) {
                showNowPlaying = false
            }
            // Atrás en Radio/Jam -> cierra la pantalla y nada más:
            // la sala sigue viva (atrás nunca abandona la sala; eso
            // solo lo hace el botón Salir). Registrado después de
            // detalle y Now Playing para que mande sobre ellos,
            // porque la pantalla Radio/Jam va encima de todo. El
            // diálogo de añadir (AlertDialog en shared) se cierra
            // antes con su propio atrás por defecto.
            androidx.activity.compose.BackHandler(
                enabled = showRadioJamScreen
            ) {
                showRadioJamScreen = false
            }
            // Atrás en la biblioteca -> doble confirmación para salir de la app
            var lastBackPress by androidx.compose.runtime.remember {
                androidx.compose.runtime.mutableStateOf(0L)
            }
            val backContext = androidx.compose.ui.platform.LocalContext.current
            androidx.activity.compose.BackHandler(
                enabled = screen == Screen.Library && !showNowPlaying &&
                    !showRadioJamScreen
            ) {
                val now = System.currentTimeMillis()
                if (now - lastBackPress < 2000) {
                    (backContext as? android.app.Activity)?.finish()
                } else {
                    lastBackPress = now
                    android.widget.Toast.makeText(
                        backContext,
                        "Pulsa de nuevo para salir",
                        android.widget.Toast.LENGTH_SHORT
                    ).show()
                }
            }
            // Animación de navegación (como WhatsApp): cada
            // pantalla entra deslizando desde la derecha y al
            // volver a la biblioteca sale hacia la derecha.
            // contentKey por tipo: renombrar un álbum o cambiar
            // de versión de emisora actualiza sin deslizar.
            // Fondo opaco en cada destino para que la entrante
            // no deje ver elementos de la saliente mezclados.
            @OptIn(ExperimentalSharedTransitionApi::class)
            SharedTransitionLayout {
            AnimatedContent(
                targetState = screen,
                transitionSpec = {
                    if (targetState is Screen.Library) navBackSpec()
                    else navForwardSpec()
                },
                contentKey = { it::class },
                label = "navegacion"
            ) { s ->
                CompositionLocalProvider(
                    LocalSharedTransitionScope provides this@SharedTransitionLayout,
                    LocalNavAnimatedVisibilityScope provides this@AnimatedContent
                ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.background)
                ) {
                // La página consume los toques: ninguno llega a
                // la pantalla de detrás durante el slide.
                PageTouchScrim()
            when (s) {
                Screen.Library -> LibraryScreen(
                    viewModel = viewModel,
                    onPlayList = { songs, index, playlistId ->
                        viewModel.playSongs(songs, index, fromPlaylistId = playlistId)
                        showNowPlaying = true
                    },
                    onOpenAlbum = { screen = Screen.Album(it) },
                    onOpenAlbumById = { title, albumId ->
                        screen = Screen.Album(title, albumId)
                    },
                    onOpenFolder = { screen = Screen.Folder(it.path) },
                    onOpenArtist = { screen = Screen.Artist(it) },
                    onOpenPlaylist = { screen = Screen.Playlist(it) },
                    onOpenOnlineCollection = { screen = Screen.OnlineCollection(it) },
                    onOpenMoodDetail = { key, title, seeds,
                        cover ->
                        screen = Screen.MoodDetail(
                            key, title, seeds, cover
                        )
                    },
                    onOpenSimilarDetail = { seeds, exclude ->
                        screen = Screen.SimilarDetail(
                            seeds, exclude
                        )
                    },
                    onOpenRadioStation = { screen = Screen.RadioStationDetail(it) },
                    onOpenPodcastShow = { screen = Screen.PodcastDetail(it) },
                    onOpenPodcastContinue = { screen = Screen.PodcastContinue },
                    onOpenThemes = { screen = Screen.Themes },
                    onOpenEqualizer = { showEqualizerScreen = true },
                    onToggleIsland = onToggleIsland,
                    onOpenDonate = { screen = Screen.Donate },
                    onOpenContact = { screen = Screen.Contact },
                    onOpenSettings = { showSettingsScreen = true },
                    onOpenTop10 = { showTop10Screen = true },
                    onOpenRadioJam = { showRadioJamScreen = true },
                    onOpenAffiliate = { artist ->
                        screen = Screen.AffiliateArtist(artist.id)
                    },
                    onStartDjSession = {
                        if (viewModel.startDjSession()) showNowPlaying = true
                    },
                    onStopDjSession = { viewModel.stopDjSession() },
                    onRequestAudioPermission = onRequestAudioPermission,
                    onOpenAppSettings = onOpenAppSettings,
                    onSongMenu = { song ->
                        songMenuTarget = song
                        songMenuPlaylistId = null
                    },
                    songsListState = songsListState,
                    albumsGridState = albumsGridState,
                    artistsGridState = artistsGridState,
                    playlistsListState = playlistsListState,
                    foldersListState = foldersListState,
                    pagerState = libraryPagerState,
                    selectedTab = libraryTab,
                    onTabSelected = {
                        libraryTab = it.coerceIn(
                            0, libraryTabOrder.lastIndex.coerceAtLeast(0)
                        )
                    },
                        youTubeManager = youTubeManager,
                        settingsStore = settingsStore,
                        // Sin doble ambiente: durante el
                        // splash solo nieva en el splash.
                        isAmbientVisible = !showNowPlaying &&
                            !showSplash
                    )

                is Screen.Album -> {
                    val allSongs by viewModel.songsFlow.collectAsStateWithLifecycle()
                    // remember: la rama se recompone con el ticker de 500 ms
                    // del reproductor; sin esto, filtrar+ordenar corría
                    // 2 veces por segundo.
                    val songs = remember(allSongs, s.title, s.albumId) {
                        val byTitle = allSongs.filter {
                            it.album.trim().equals(
                                s.title.trim(), ignoreCase = true
                            )
                        }
                        // Con albumId (parrilla de Álbumes) el detalle
                        // es ESE grupo, sin fundir homónimos; si el
                        // grupo ya no existe con ese id (MediaStore
                        // re-indexó), se cae al nombre de siempre.
                        val group = s.albumId?.let { id ->
                            byTitle.filter { it.albumId == id }
                                .takeIf { it.isNotEmpty() }
                        } ?: byTitle
                        group.sortedWith(
                            compareBy(
                                { if (it.trackNumber > 0) it.trackNumber else Int.MAX_VALUE },
                                { it.dateAddedSec },
                                { it.title.lowercase() }
                            )
                        )
                    }
                    val albumCovers by viewModel.albumCovers
                        .collectAsStateWithLifecycle()
                    // Info fina del álbum: artista · Álbum ·
                    // año solo si consta en los archivos.
                    val albumArtist = songs.firstOrNull()
                        ?.artist?.trim().orEmpty()
                    val albumKnownArtist = albumArtist
                        .takeIf {
                            it.isNotBlank() &&
                                it != "Artista misterioso" &&
                                it != "Artista desconocido"
                        }
                    val albumYear = songs.map { it.year }
                        .filter { it > 0 }
                        .groupingBy { it }.eachCount()
                        .maxByOrNull { it.value }?.key
                    DetailScreen(
                        viewModel = viewModel,
                        title = s.title,
                        subtitle = songs.firstOrNull()?.artist ?: "",
                        songs = songs,
                        coverUri = songs.firstOrNull()?.albumArtUri,
                        sharedCoverKey = "album:" +
                            (s.albumId?.toString() ?: s.title),
                        listState = detailListState("album:${s.title}"),
                        onBack = { screen = Screen.Library },
                        onSongMenu = { song ->
                            songMenuTarget = song
                            songMenuPlaylistId = null
                        },
                        // ⋮ del álbum local (1.5.2): renombrar en los
                        // archivos y foto propia del álbum. Tras
                        // renombrar se abre por nombre: el albumId
                        // puede cambiar al re-indexar y alguna
                        // canción puede quedar solo en la app.
                        headerMenu = if (songs.isEmpty()) null else {
                            { iconTint, coverOptions ->
                                com.aural.player.ui.screens.AlbumDetailMenu(
                                    viewModel = viewModel,
                                    albumTitle = s.title,
                                    songs = songs,
                                    onRenamed = { newName ->
                                        screen = Screen.Album(newName)
                                    },
                                    iconTint = iconTint,
                                    coverOptions = coverOptions,
                                    searchMetadata =
                                        youTubeManager?.let { manager ->
                                            { query: String ->
                                                manager
                                                    .searchMetadataAlbums(
                                                        query
                                                    )
                                            }
                                        },
                                    fetchYear = { candidate ->
                                        youTubeManager
                                            ?.fetchAlbumYear(candidate)
                                            ?: candidate.year
                                    }
                                )
                            }
                        },
                        profileHeader = true,
                        headerSubtitle = listOfNotNull(
                            albumKnownArtist,
                            "Álbum",
                            albumYear?.toString()
                        ).joinToString(" · "),
                        showCountsLine = true,
                        contentAfterSongs = albumKnownArtist
                            ?.let { artist ->
                                {
                                    MoreFromArtistSection(
                                        artist = artist,
                                        sectionTitle =
                                            "Más de $artist 🌐",
                                        excludeTitle = s.title,
                                        fetchAlbums = {
                                            youTubeManager
                                                ?.fetchArtistAlbums(
                                                    artist
                                                ) ?: emptyList()
                                        },
                                        onOpenAlbum = { album ->
                                            screen = Screen
                                                .OnlineCollection(
                                                    album
                                                )
                                        }
                                    )
                                }
                            },
                        headerCoverOverride = songs.firstNotNullOfOrNull {
                            albumCovers[
                                com.aural.player.data.albumCoverKey(it)
                            ]
                        },
                        onStartJam = {
                            viewModel.requestJam(
                                title = s.title,
                                songs = songs,
                                youTubeManager = youTubeManager,
                                onOpenJam = {
                                    showRadioJamScreen = true
                                }
                            )
                        }
                    )
                }

                is Screen.Folder -> {
                    val folders by viewModel.foldersFlow.collectAsStateWithLifecycle()
                    val folder = folders.find { it.path == s.path }
                    if (folder == null) {
                        LaunchedEffect(Unit) { screen = Screen.Library }
                    } else {
                        DetailScreen(
                            viewModel = viewModel,
                            title = folder.displayName,
                            subtitle = "${folder.songs.size} ${if (folder.songs.size == 1) "canción" else "canciones"}",
                            songs = folder.songs,
                            coverUri = folder.songs.firstOrNull()?.albumArtUri,
                            listState = detailListState("folder:${s.path}"),
                            onBack = { screen = Screen.Library },
                            onSongMenu = { song ->
                                songMenuTarget = song
                                songMenuPlaylistId = null
                            }
                        )
                    }
                }

                is Screen.Artist -> {
                    val allSongs by viewModel.songsFlow.collectAsStateWithLifecycle()
                    // remember: igual que Álbum (ver arriba).
                    val songs = remember(allSongs, s.name) {
                        allSongs.filter { song ->
                            // La rejilla de Artistas agrupa por el
                            // tag exacto (groupByArtist), así que el
                            // detalle tiene que aceptar ese mismo tag:
                            // splitArtistNames quita paréntesis y
                            // parte por comas/feat, y un artista como
                            // «(Www.FlowHoT.NeT)» o «A, B» quedaba
                            // vacío al entrar pese a contar 1 canción.
                            // El participante suelto (favoritos del
                            // Inicio) sigue entrando por el split.
                            song.artist.equals(
                                s.name, ignoreCase = true
                            ) || com.aural.player.shared
                                .splitArtistNames(song.artist)
                                .any {
                                    it.equals(s.name, ignoreCase = true)
                                }
                        }
                    }
                    // Artista local con el molde de perfil:
                    // foto grande, nombre enorme, info fina,
                    // Seguir en pill, Play teal y menú ⋮ con
                    // opciones reales (Party si hay canciones,
                    // por la misma ruta que álbumes).
                    val localArtistMetaMap by viewModel
                        .localArtistMeta
                        .collectAsStateWithLifecycle()
                    val savedArtistMeta = localArtistMetaMap[
                        com.aural.player.data
                            .normalizedArtistName(s.name)
                    ]
                    val localMeta = com.aural.player.data
                        .FollowedArtistMeta(
                            key = com.aural.player.data
                                .localArtistFollowKey(s.name),
                            name = s.name,
                            kind = "local",
                            photoUrl = savedArtistMeta?.photoUrl
                                ?: songs.firstOrNull()
                                    ?.albumArtLargeUri
                                ?: songs.firstOrNull()
                                    ?.albumArtUri,
                            verified =
                                savedArtistMeta?.verified == true,
                            subscriberCount = savedArtistMeta
                                ?.subscriberCount ?: 0L
                        )
                    val localParty: (() -> Unit)? =
                        if (songs.isNotEmpty()) {
                            {
                                viewModel.requestJam(
                                    title = s.name,
                                    songs = songs,
                                    youTubeManager = youTubeManager,
                                    onOpenJam = {
                                        showRadioJamScreen = true
                                    }
                                )
                            }
                        } else {
                            null
                        }
                    DetailScreen(
                        viewModel = viewModel,
                        title = s.name,
                        subtitle = "Artista",
                        songs = songs,
                        coverUri = songs.firstOrNull()?.albumArtUri,
                        sharedCoverKey = "artist:" +
                            com.aural.player.data
                                .normalizedArtistName(s.name),
                        coverLargeUri = savedArtistMeta?.photoUrl
                            ?: songs.firstOrNull()
                                ?.albumArtLargeUri
                            ?: songs.firstOrNull()?.albumArtUri,
                        headerCoverOverride =
                            savedArtistMeta?.photoUrl,
                        listState = detailListState("artist:${s.name}"),
                        onBack = { screen = Screen.Library },
                        onSongMenu = { song ->
                            songMenuTarget = song
                            songMenuPlaylistId = null
                        },
                        onStartJam = localParty,
                        headerSubtitle = "Artista · " +
                            "${songs.size} " +
                            if (songs.size == 1) {
                                "canción"
                            } else {
                                "canciones"
                            },
                        profileActions = {
                            com.aural.player.ui.screens
                                .ArtistFollowPill(
                                    viewModel = viewModel,
                                    meta = localMeta
                                )
                        },
                        profileHeader = true,
                        titleVerified =
                            savedArtistMeta?.verified == true,
                        // «Más de» también en el artista
                        // local: búsqueda online, marcada
                        // con 🌐 como en su álbum.
                        contentAfterSongs = {
                            if (!savedArtistMeta?.info
                                    .isNullOrBlank()
                            ) {
                                androidx.compose.material3.Text(
                                    text = savedArtistMeta!!.info,
                                    style = androidx.compose
                                        .material3.MaterialTheme
                                        .typography.bodyMedium,
                                    color = androidx.compose
                                        .material3.MaterialTheme
                                        .colorScheme.onSurfaceVariant,
                                    modifier = androidx.compose.ui
                                        .Modifier.padding(
                                            horizontal = 20.dp,
                                            vertical = 12.dp
                                        )
                                )
                            }
                            MoreFromArtistSection(
                                artist = s.name,
                                sectionTitle =
                                    "Más de ${s.name} 🌐",
                                excludeTitle = "",
                                fetchAlbums = {
                                    youTubeManager
                                        ?.fetchArtistAlbums(s.name)
                                        ?: emptyList()
                                },
                                onOpenAlbum = { album ->
                                    screen = Screen
                                        .OnlineCollection(album)
                                }
                            )
                        },
                        optionsMenu = { iconTint ->
                            com.aural.player.ui.screens
                                .LocalArtistDetailMenu(
                                    viewModel = viewModel,
                                    meta = localMeta,
                                    songs = songs,
                                    shareText = "🎧 Escucha a " +
                                        "${s.name} en AuralPlayer",
                                    iconTint = iconTint,
                                    onStartParty = localParty,
                                    onRenamed = { newName ->
                                        screen = Screen.Artist(
                                            newName
                                        )
                                    },
                                    searchMetadata =
                                        youTubeManager?.let { manager ->
                                            { query: String ->
                                                manager
                                                    .searchMetadataArtists(
                                                        query
                                                    )
                                            }
                                        }
                                )
                        }
                    )
                }

                is Screen.AffiliateArtist -> {
                    val affiliateArtists by com.aural.player.data
                        .AffiliateArtistsRepository.artists
                        .collectAsStateWithLifecycle()
                    val affiliateContext =
                        androidx.compose.ui.platform
                            .LocalContext.current
                    androidx.compose.runtime.LaunchedEffect(s.slug) {
                        com.aural.player.data
                            .AffiliateArtistsRepository
                            .ensureLoaded(
                                affiliateContext,
                                maxAgeMs = com.aural.player.data
                                    .AffiliateArtistsRepository
                                    .MAX_AGE_PROFILE_MS,
                                fresco = true
                            )
                    }
                    val affiliate = affiliateArtists
                        .firstOrNull { it.id == s.slug }
                    if (affiliate != null) {
                        com.aural.player.ui.screens
                            .AffiliateArtistProfileScreen(
                                viewModel = viewModel,
                                artist = affiliate,
                                allArtists = affiliateArtists,
                                youTubeManager = youTubeManager,
                                onBack = {
                                    screen = Screen.Library
                                },
                                onSongMenu = { song ->
                                    songMenuTarget = song
                                    songMenuPlaylistId = null
                                },
                                onOpenAffiliate = { artist ->
                                    screen = Screen
                                        .AffiliateArtist(artist.id)
                                },
                                onOpenJam = {
                                    showRadioJamScreen = true
                                },
                                onOpenAlbum = { album ->
                                    screen = Screen
                                        .OnlineCollection(album)
                                },
                                listState = detailListState(
                                    "afiliado:${s.slug}"
                                )
                            )
                    } else {
                        // Enlace recién abierto sin caché: se
                        // espera al catálogo sin error ni hueco
                        // roto; si no existe, se dice claro.
                        androidx.compose.foundation.layout.Box(
                            Modifier.fillMaxSize()
                        ) {
                            IconButton(
                                onClick = {
                                    screen = Screen.Library
                                },
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(16.dp)
                            ) {
                                AuralIcon(
                                    LucideIcons.ArrowLeft,
                                    "Volver"
                                )
                            }
                            // Carga en el centro de la
                            // pantalla, no arriba.
                            androidx.compose.foundation.layout
                                .Column(
                                    Modifier
                                        .align(Alignment.Center)
                                        .padding(horizontal = 32.dp),
                                    horizontalAlignment =
                                        Alignment.CenterHorizontally
                                ) {
                                    if (affiliateArtists.isEmpty()) {
                                        AuralLoadingIndicator(
                                            color = MaterialTheme
                                                .colorScheme.primary
                                        )
                                        Spacer(
                                            Modifier.height(24.dp)
                                        )
                                    }
                                    Text(
                                        text = if (
                                            affiliateArtists.isEmpty()
                                        ) {
                                            "Cargando artista…"
                                        } else {
                                            "Este artista no está " +
                                                "disponible ahora."
                                        },
                                        style = MaterialTheme
                                            .typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                        }
                    }
                }

                is Screen.Playlist -> {
                    // Suscrito al flujo de canciones (como Álbum y Artista):
                    // al editar la metadata, la lista se actualiza sola
                    // sin salir y volver a entrar.
                    val allSongs by viewModel.songsFlow.collectAsStateWithLifecycle()
                    val dailyPlaylist by viewModel.dailyPlaylist.collectAsStateWithLifecycle()
                    val favoriteOrder by viewModel.favoriteOrder.collectAsStateWithLifecycle()
                    val isFavorites = s.id == FAVORITES_ID
                    val isDaily = s.id == DAILY_PLAYLIST_ID
                    val isRecent = s.id == RECENTLY_ADDED_ID
                    val playlist = playlists.find { it.id == s.id }
                    var showPlaylistRename by remember(s.id) {
                        mutableStateOf(false)
                    }
                    var showPlaylistDelete by remember(s.id) {
                        mutableStateOf(false)
                    }
                    val isDownloads = playlist?.name == "Descargas"
                    // remember: favoriteSongs() construye dos mapas de toda
                    // la biblioteca y recentlyAddedSongs() ordena todo de
                    // nuevo; sin esto corrían 2 veces por segundo con el
                    // ticker del reproductor. Las claves cubren todo lo
                    // que alimenta el cálculo (favoritos, su orden, la
                    // del día, las playlists y la biblioteca).
                    val onlineSongsForDetail by viewModel.onlineSongs
                        .collectAsStateWithLifecycle()
                    // Dueño de la playlist propia: solo si hay
                    // nombre en el perfil, nada inventado.
                    val userName by viewModel.userName
                        .collectAsStateWithLifecycle()
                    val playlistCoversForMenu by viewModel
                        .playlistCovers.collectAsStateWithLifecycle()
                    val songs = remember(
                        allSongs, favorites, favoriteOrder, dailyPlaylist,
                        playlists, s.id, onlineSongsForDetail,
                        downloadedOnlineMedia
                    ) {
                        if (isFavorites) viewModel.favoriteSongs()
                        else if (isDaily) viewModel.dailyPlaylistSongs()
                        else if (isRecent) viewModel.recentlyAddedSongs()
                        // La playlist se resuelve completa (locales +
                        // en línea); armarla solo con la biblioteca
                        // local dejaba fuera las canciones en línea.
                        else playlist?.let { pl ->
                            viewModel.songsOfPlaylist(pl)
                        } ?: emptyList()
                    }

                    // Las por resolver buscan su enlace en segundo
                    // plano al abrir la playlist (sin descargar nada).
                    androidx.compose.runtime.LaunchedEffect(
                        s.id,
                        playlist?.unavailable?.count {
                            it.candidateVideoId == null
                        }
                    ) {
                        viewModel.resolveUnavailableCandidates(
                            youTubeManager, s.id
                        )
                    }
                    DetailScreen(
                        viewModel = viewModel,
                        title = if (isFavorites) "Canciones favoritas"
                        else if (isDaily) "Playlist del día"
                        else if (isRecent) "Agregadas recientemente"
                        else playlist?.name ?: "",
                        subtitle = if (isFavorites) "Tus preferidas"
                        else if (isDaily) "Se renueva cada día"
                        else if (isRecent) "Las últimas que llegaron a tu biblioteca"
                        else "Playlist",
                        songs = songs,
                        coverUri = songs.firstOrNull()?.albumArtUri,
                        sharedCoverKey = "playlist:" + s.id,
                        listState = detailListState("playlist:${s.id}"),
                        onBack = { screen = Screen.Library },
                        onSongMenu = { song ->
                            songMenuTarget = song
                            // Favoritas se comporta como las demás: su menú
                            // ofrece «Eliminar de la lista» (quitar favorito)
                            songMenuPlaylistId = s.id
                        },
                        // La Playlist del día y Agregadas recientemente son
                        // auto-generadas: sus canciones no se pueden quitar
                        // a mano (rotan solas)
                        removableFromPlaylistId = if (isDaily || isRecent) null else s.id,
                        // v1.0.9: solo Agregadas recientemente lleva el
                        // selector de periodo.
                        showPeriodFilter = isRecent,
                        // Solo las playlists creadas tienen foto editable;
                        // Favoritas, Descargas y la del día conservan su identidad
                        playlistCoverId = if (isFavorites || isDownloads || isDaily) null else s.id,
                        isDownloadsPlaylist = isDownloads,
                        onGoToDownloadsTab = {
                            libraryTab = viewModel.libraryTabOrder.value.indexOf("downloads")
                            screen = Screen.Library
                        },
                        onStartJam = {
                            viewModel.requestJam(
                                title = if (isFavorites) {
                                    "Canciones favoritas"
                                } else if (isDaily) {
                                    "Playlist del día"
                                } else if (isRecent) {
                                    "Agregadas recientemente"
                                } else {
                                    playlist?.name ?: "Playlist"
                                },
                                songs = songs,
                                youTubeManager = youTubeManager,
                                onOpenJam = {
                                    showRadioJamScreen = true
                                }
                            )
                        },
                        unavailableEntries = playlist?.unavailable
                            ?: emptyList(),
                        onSearchUnavailable = { entry ->
                            viewModel.setSearchOnline(true)
                            viewModel.setQuery(
                                listOf(entry.artist, entry.title)
                                    .filter { it.isNotBlank() }
                                    .joinToString(" ")
                            )
                            libraryTab = viewModel.libraryTabOrder.value
                                .indexOf("songs").coerceAtLeast(0)
                            screen = Screen.Library
                        },
                        onRemoveUnavailable = { entry ->
                            viewModel.removeUnavailableSong(s.id, entry)
                        },
                        onUnavailableTap = { entry ->
                            viewModel.requestUnavailablePrompt(s.id, entry)
                        },
                        promptMissingOnline = playlist != null &&
                            !isFavorites && !isDaily && !isRecent &&
                            !isDownloads,
                        profileHeader = true,
                        headerSubtitle = when {
                            isFavorites -> "Tus preferidas"
                            isDaily -> "Se renueva cada día"
                            isRecent ->
                                "Las últimas que llegaron a tu biblioteca"
                            isDownloads -> "Playlist"
                            else -> userName
                                ?.takeIf { it.isNotBlank() }
                                ?.let { "$it · Playlist" }
                                ?: "Playlist"
                        },
                        showCountsLine = true,
                        onDownloadAll = if (
                            playlist != null && !isFavorites && !isDaily &&
                            !isRecent && !isDownloads &&
                            (songs.any { song ->
                                song.isOnline &&
                                    downloadedOnlineMedia[song.onlineVideoId] == null
                            } || playlist.unavailable.isNotEmpty())
                        ) {
                            {
                                viewModel.requestMissingDownload(
                                    youTubeManager, s.id
                                )
                            }
                        } else null,
                        headerMenu = if (
                            playlist != null && !isFavorites &&
                            !isDaily && !isRecent
                        ) {
                            { iconTint, coverOptions ->
                                val detailContext =
                                    androidx.compose.ui.platform
                                        .LocalContext.current
                                DetailOptionsMenu(
                                    title = playlist.name,
                                    coverUri =
                                        playlistCoversForMenu[s.id]
                                            ?: songs.firstOrNull()
                                                ?.albumArtUri,
                                    iconTint = iconTint,
                                    // Quitar foto llega en
                                    // coverOptions (con agregar
                                    // imagen); aquí no se duplica.
                                    options = localPlaylistOptions(
                                        hasCover = false,
                                        onRename = {
                                            showPlaylistRename = true
                                        },
                                        onDelete = {
                                            showPlaylistDelete = true
                                        },
                                        onExport = {
                                            viewModel.exportPlaylist(
                                                detailContext, s.id
                                            )
                                        },
                                        onShare = {
                                            viewModel.sharePlaylist(
                                                detailContext, s.id
                                            )
                                        },
                                        onRemoveCover = {
                                            viewModel.setPlaylistCover(
                                                s.id, ""
                                            )
                                        }
                                    ) + coverOptions
                                )
                            }
                        } else {
                            null
                        }
                    )
                    if (showPlaylistRename && playlist != null) {
                        com.aural.player.ui.screens.RenamePlaylistDialog(
                            currentName = playlist.name,
                            onDismiss = { showPlaylistRename = false },
                            onConfirm = { newName ->
                                viewModel.renamePlaylist(s.id, newName)
                                showPlaylistRename = false
                            }
                        )
                    }
                    if (showPlaylistDelete && playlist != null) {
                        com.aural.player.ui.components.HoldDeleteDialog(
                            title = "Eliminar playlist",
                            body = "¿Eliminar \"${playlist.name}\"?",
                            confirmLabel = "Eliminar",
                            onDismiss = {
                                showPlaylistDelete = false
                            },
                            onConfirm = {
                                viewModel.deletePlaylist(s.id)
                                showPlaylistDelete = false
                                screen = Screen.Library
                            }
                        )
                    }
                }

                is Screen.MoodDetail -> {
                    val moodSongs by viewModel.moodDetailSongsUi
                        .collectAsStateWithLifecycle()
                    val moodLoading by viewModel
                        .moodDetailLoading
                        .collectAsStateWithLifecycle()
                    val auralMood by viewModel.auralMood
                        .collectAsStateWithLifecycle()
                    val customMoods by viewModel.customMoods
                        .collectAsStateWithLifecycle()
                    val isMood = s.detailKey == "mood"
                    // Una sola fuente de recarga: el mood
                    // guardado. El selector solo lo cambia;
                    // este efecto cancela la búsqueda
                    // anterior y carga la nueva.
                    LaunchedEffect(s.detailKey, auralMood) {
                        viewModel.loadMoodDetail(
                            youTubeManager,
                            s.detailKey,
                            s.seeds,
                            if (isMood) {
                                auralMood
                            } else {
                                AuralMoodOption.AUTOMATIC
                            }
                        )
                    }
                    DetailScreen(
                        viewModel = viewModel,
                        title = if (isMood) {
                            "Tu mood · ${auralMood.label}"
                        } else {
                            s.title
                        },
                        subtitle = if (isMood) {
                            auralMood.description
                        } else {
                            "Canciones relacionadas con " +
                                "tu escucha reciente"
                        },
                        songs = moodSongs,
                        // Tu mood no carga portada: su
                        // cabecera es el icono PNG de Dahel.
                        // Porque usa la foto del artista
                        // que ya constaba en Inicio.
                        coverUri = if (isMood) {
                            null
                        } else {
                            s.coverUri
                        },
                        coverLargeUri = if (isMood) {
                            null
                        } else {
                            s.coverUri
                        },
                        coverEntityKey = if (isMood) {
                            "mood:${auralMood.key}"
                        } else {
                            "because:${s.seeds.firstOrNull().orEmpty()}"
                        },
                        listState = detailListState(
                            "mood:${s.detailKey}"
                        ),
                        onBack = { screen = Screen.Library },
                        // Menú normal de lista online:
                        // favorita, descargar, compartir…
                        onSongMenu = { song ->
                            songMenuTarget = song
                            songMenuPlaylistId = null
                        },
                        isLoading = moodLoading &&
                            moodSongs.isEmpty(),
                        onPlaySongs = { list, index, shuffle ->
                            viewModel.playOnlineSongs(
                                list, index, shuffle
                            )
                        },
                        profileHeader = true,
                        headerSubtitle = if (isMood) {
                            auralMood.description
                        } else {
                            "Según tu escucha reciente"
                        },
                        showCountsLine = true,
                        headerArtwork = if (isMood) {
                            {
                                MoodArtwork(
                                    mood = auralMood,
                                    modifier = Modifier.fillMaxSize(),
                                    iconSize = 82.dp
                                )
                            }
                        } else {
                            null
                        },
                        // Selector en la fila de acciones
                        // de la cabecera, a la derecha de
                        // Play + aleatorio (zona marcada
                        // por Dahel): la lista empieza
                        // tras las acciones, sin bloque
                        // «¿Cómo te sientes?» debajo.
                        // Porque no recibe selector.
                        headerRowAction = if (isMood) {
                            {
                                MoodSelector(
                                    selected = auralMood,
                                    customMoods = customMoods,
                                    selectOnCreate = true,
                                    compact = true,
                                    onSelect = { mood ->
                                        viewModel
                                            .setAuralMood(mood)
                                    },
                                    onCreate = { name,
                                        description, icon,
                                        select, onResult ->
                                        viewModel
                                            .createCustomMood(
                                                name,
                                                description,
                                                icon, select,
                                                onResult
                                            )
                                    },
                                    onUpdate = { id, name,
                                        description, icon,
                                        onResult ->
                                        viewModel
                                            .updateCustomMood(
                                                id, name,
                                                description,
                                                icon, onResult
                                            )
                                    },
                                    onDelete = { custom ->
                                        viewModel
                                            .deleteCustomMood(
                                                custom.id
                                            )
                                    }
                                )
                            }
                        } else {
                            null
                        },
                        contentBeforeSongs = if (
                            isMood && !moodLoading &&
                            moodSongs.isEmpty()
                        ) {
                            {
                                Text(
                                    "Sin canciones por " +
                                        "ahora. Prueba otro " +
                                        "mood o actualiza " +
                                        "desde el menú ⋮.",
                                    style = MaterialTheme
                                        .typography.bodyMedium,
                                    color = MaterialTheme
                                        .colorScheme
                                        .onSurfaceVariant,
                                    modifier = Modifier.padding(
                                        start = 16.dp,
                                        end = 16.dp,
                                        top = 16.dp,
                                        bottom = 8.dp
                                    )
                                )
                            }
                        } else {
                            null
                        },
                        headerMenu = { iconTint, _ ->
                            DetailOptionsMenu(
                                title = if (isMood) {
                                    "Tu mood · " +
                                        auralMood.label
                                } else {
                                    s.title
                                },
                                coverUri = if (isMood) {
                                    null
                                } else {
                                    s.coverUri
                                },
                                iconTint = iconTint,
                                options = listOf(
                                    DetailMenuOption(
                                        label =
                                            "Actualizar canciones",
                                        icon = LucideIcons.RefreshCw,
                                        onClick = {
                                            viewModel
                                                .loadMoodDetail(
                                                    youTubeManager,
                                                    s.detailKey,
                                                    s.seeds,
                                                    if (isMood) {
                                                        auralMood
                                                    } else {
                                                        AuralMoodOption
                                                            .AUTOMATIC
                                                    },
                                                    forceRefresh = true
                                                )
                                        }
                                    )
                                )
                            )
                        }
                    )
                }

                is Screen.SimilarDetail -> {
                    val similar by viewModel.similarArtists
                        .collectAsStateWithLifecycle()
                    val similarLoading by viewModel
                        .similarArtistsLoading
                        .collectAsStateWithLifecycle()
                    val similarDiagnostic by viewModel
                        .similarArtistsDiagnostic
                        .collectAsStateWithLifecycle()
                    LaunchedEffect(s.seeds, s.excludeNames) {
                        viewModel.loadSimilarArtists(
                            youTubeManager, s.seeds,
                            s.excludeNames
                        )
                    }
                    Column(Modifier.fillMaxSize()) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(
                                    horizontal = 8.dp,
                                    vertical = 8.dp
                                )
                        ) {
                            IconButton(onClick = {
                                screen = Screen.Library
                            }) {
                                AuralIcon(
                                    LucideIcons.ArrowLeft,
                                    contentDescription = "Volver"
                                )
                            }
                            Text(
                                "Descubre artistas",
                                style = MaterialTheme.typography
                                    .titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        when {
                            similarLoading &&
                                similar.isEmpty() -> {
                                Box(
                                    Modifier.fillMaxSize(),
                                    contentAlignment =
                                        Alignment.Center
                                ) {
                                    AuralLoadingIndicator(
                                        Modifier.size(40.dp)
                                    )
                                }
                            }
                            similar.isEmpty() -> {
                                Column(
                                    Modifier.fillMaxSize()
                                        .padding(24.dp),
                                    horizontalAlignment =
                                        Alignment
                                            .CenterHorizontally,
                                    verticalArrangement =
                                        Arrangement.Center
                                ) {
                                    Text(
                                        similarDiagnostic
                                            ?: "Sin artistas " +
                                                "sugeridos por " +
                                                "ahora.",
                                        style = MaterialTheme
                                            .typography.bodyMedium,
                                        color = MaterialTheme
                                            .colorScheme
                                            .onSurfaceVariant
                                    )
                                    Spacer(
                                        Modifier.height(16.dp)
                                    )
                                    Button(
                                        onClick = {
                                            viewModel
                                                .loadSimilarArtists(
                                                    youTubeManager,
                                                    s.seeds,
                                                    s.excludeNames,
                                                    force = true
                                                )
                                        },
                                        modifier = Modifier
                                            .heightIn(min = 52.dp)
                                    ) {
                                        Text("Reintentar")
                                    }
                                }
                            }
                            else -> {
                                LazyColumn(
                                    Modifier.fillMaxSize(),
                                    contentPadding =
                                        PaddingValues(
                                            bottom = 100.dp
                                        )
                                ) {
                                    items(
                                        similar,
                                        key = {
                                            it.artist.url
                                        }
                                    ) { item ->
                                        Row(
                                            verticalAlignment =
                                                Alignment
                                                    .CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    screen = Screen
                                                        .OnlineCollection(
                                                            item.artist
                                                        )
                                                }
                                                .padding(
                                                    horizontal =
                                                        16.dp,
                                                    vertical = 10.dp
                                                )
                                        ) {
                                            coil.compose.AsyncImage(
                                                model = item.artist
                                                    .thumbnailUrl,
                                                contentDescription =
                                                    null,
                                                contentScale =
                                                    ContentScale
                                                        .Crop,
                                                modifier = Modifier
                                                    .size(52.dp)
                                                    .clip(
                                                        CircleShape
                                                    )
                                            )
                                            Spacer(
                                                Modifier.width(12.dp)
                                            )
                                            Column(
                                                Modifier.weight(1f)
                                            ) {
                                                Text(
                                                    item.artist.title,
                                                    style =
                                                        MaterialTheme
                                                            .typography
                                                            .titleSmall,
                                                    fontWeight =
                                                        FontWeight
                                                            .SemiBold,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow
                                                            .Ellipsis
                                                )
                                                Text(
                                                    item.seedLabel,
                                                    style =
                                                        MaterialTheme
                                                            .typography
                                                            .bodySmall,
                                                    color =
                                                        MaterialTheme
                                                            .colorScheme
                                                            .onSurfaceVariant,
                                                    maxLines = 1,
                                                    overflow =
                                                        TextOverflow
                                                            .Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                is Screen.OnlineCollection -> {
                    // Playlist guardada: sus canciones e imágenes
                    // locales respaldan el detalle sin conexión.
                    val savedPlaylists by viewModel.savedOnlinePlaylists
                        .collectAsStateWithLifecycle()
                    val savedPlaylist = savedPlaylists.firstOrNull {
                        it.url == s.collection.url
                    }
                    val playlistDownloads by viewModel.playlistDownloads
                        .collectAsStateWithLifecycle()
                    val libraryState by viewModel.library
                        .collectAsStateWithLifecycle()
                    // Detalle cacheado: volver a entrar no vuelve
                    // a cargar ni muestra esqueleto.
                    val cachedResults = remember(s.collection.url) {
                        youTubeManager?.cachedCollectionSongs(s.collection)
                    }
                    var results by remember(s.collection.url) {
                        mutableStateOf<List<YTResult>>(cachedResults ?: emptyList())
                    }
                    var songs by remember(s.collection.url) {
                        mutableStateOf<List<Song>>(
                            cachedResults?.let {
                                viewModel.peekOnlineSongs(it)
                            } ?: emptyList()
                        )
                    }
                    var loading by remember(s.collection.url) {
                        mutableStateOf(cachedResults == null)
                    }
                    var menuTarget by remember(s.collection.url) {
                        mutableStateOf<YTResult?>(null)
                    }
                    LaunchedEffect(s.collection.url) {
                        if (cachedResults != null) {
                            results = cachedResults
                            songs = viewModel.registerCollectionSongs(
                                s.collection, cachedResults
                            )
                            loading = false
                            viewModel.saveSavedPlaylistSnapshot(
                                s.collection, cachedResults
                            )
                            return@LaunchedEffect
                        }
                        loading = true
                        val fetched = youTubeManager?.fetchCollectionSongs(s.collection) ?: emptyList()
                        val effective = fetched.ifEmpty {
                            savedPlaylist?.songs?.map { saved ->
                                YTResult(
                                    videoId = saved.videoId,
                                    title = saved.title,
                                    artist = saved.artist,
                                    durationSec = saved.durationSec,
                                    thumbnailUrl = saved.coverUri(),
                                    thumbnailLargeUrl = saved.thumbnailLargeUrl,
                                    album = saved.album
                                )
                            } ?: emptyList()
                        }
                        results = effective
                        songs = viewModel.registerCollectionSongs(
                            s.collection, effective
                        )
                        loading = false
                        if (fetched.isNotEmpty()) {
                            viewModel.saveSavedPlaylistSnapshot(
                                s.collection, fetched
                            )
                        }
                        if (effective.isEmpty()) {
                            viewModel.playback.showMessage("No se pudo cargar")
                        }
                    }
                    // Descargas hechas desde esta playlist: suenan
                    // locales dentro de la lista mixta. Si el
                    // archivo ya no existe, vuelven a online.
                    val displaySongs = if (
                        s.collection.kind ==
                        com.aural.player.youtube.OnlineCollectionKind.PLAYLIST
                    ) {
                        val registry = playlistDownloads[s.collection.url]
                            ?: emptyMap()
                        val localById = libraryState.songs.associateBy { it.id }
                        songs.map { song ->
                            val mediaId = song.onlineVideoId?.let { registry[it] }
                            mediaId?.let { localById[it] } ?: song
                        }
                    } else {
                        songs
                    }
                    var showDownloadAllConfirm by remember(s.collection.url) {
                        mutableStateOf(false)
                    }
                    var showAlbumDownloaded by remember(s.collection.url) {
                        mutableStateOf(false)
                    }
                    var showAlbumNameWarning by remember(s.collection.url) {
                        mutableStateOf(false)
                    }
                    // ¿Este álbum ya está descargado? Registro de
                    // descargas + álbum local de igual nombre y
                    // artista (descargas anteriores al registro).
                    val isAlbumCollection = s.collection.kind ==
                        com.aural.player.youtube.OnlineCollectionKind.ALBUM
                    fun normAlbumText(value: String) = value.lowercase().trim()
                    val albumArtist = results.firstOrNull()?.artist ?: ""
                    val localByIdForAlbum = libraryState.songs.associateBy { it.id }
                    val albumRegistry = playlistDownloads[s.collection.url]
                        ?: emptyMap()
                    val localAlbumSongs = if (isAlbumCollection) {
                        libraryState.songs.filter {
                            normAlbumText(it.album) ==
                                normAlbumText(s.collection.title) &&
                                (albumArtist.isBlank() ||
                                    normAlbumText(it.artist) ==
                                    normAlbumText(albumArtist))
                        }
                    } else emptyList()
                    val downloadedAlbumIds = if (isAlbumCollection) {
                        results.filter { r ->
                            albumRegistry[r.videoId]
                                ?.let { it in localByIdForAlbum } == true ||
                                localAlbumSongs.any {
                                    normAlbumText(it.title) == normAlbumText(r.title)
                                }
                        }.map { it.videoId }.toSet()
                    } else emptySet()
                    val albumDownloadedCount = downloadedAlbumIds.size
                    val albumFullyDownloaded = isAlbumCollection &&
                        results.isNotEmpty() &&
                        albumDownloadedCount >= results.size
                    val albumPartiallyDownloaded = isAlbumCollection &&
                        albumDownloadedCount in 1 until results.size
                    val albumNameClash = isAlbumCollection &&
                        !albumFullyDownloaded && !albumPartiallyDownloaded &&
                        localAlbumSongs.isNotEmpty()
                    // Playlist: qué canciones ya están descargadas
                    // (registro de la playlist + archivo presente).
                    val isPlaylistCollection = s.collection.kind ==
                        com.aural.player.youtube
                            .OnlineCollectionKind.PLAYLIST
                    val downloadedPlaylistIds = if (isPlaylistCollection) {
                        val registry = playlistDownloads[s.collection.url]
                            ?: emptyMap()
                        val localIds = libraryState.songs
                            .map { it.id }.toSet()
                        results.filter { r ->
                            registry[r.videoId]?.let { it in localIds } == true
                        }.map { it.videoId }.toSet()
                    } else emptySet()
                    val playlistFullyDownloaded = isPlaylistCollection &&
                        results.isNotEmpty() &&
                        downloadedPlaylistIds.size >= results.size
                    val playlistPartiallyDownloaded = isPlaylistCollection &&
                        downloadedPlaylistIds.size in 1 until results.size
                    var showSavedRename by remember(s.collection.url) {
                        mutableStateOf(false)
                    }
                    var showSavedDelete by remember(s.collection.url) {
                        mutableStateOf(false)
                    }
                    // Artista online con el molde de perfil:
                    // foto grande, nombre enorme, verificado
                    // junto al nombre, info fina en una línea
                    // (Artista · canciones · suscriptores si
                    // constan), Seguir en pill, Play teal y
                    // menú ⋮ con opciones reales. Sin bio ni
                    // redes: eso sigue siendo del afiliado.
                    val isArtistCollection = s.collection.kind ==
                        com.aural.player.youtube
                            .OnlineCollectionKind.ARTIST
                    val detailContext =
                        androidx.compose.ui.platform.LocalContext.current
                    // Party por la misma ruta real de álbumes
                    // y playlists; en artista va en el menú ⋮
                    // (y solo si hay canciones que llevar).
                    val startJamAction: (() -> Unit)? = if (
                        s.collection.kind ==
                            com.aural.player.youtube
                                .OnlineCollectionKind.ALBUM ||
                        s.collection.kind ==
                            com.aural.player.youtube
                                .OnlineCollectionKind.PLAYLIST ||
                        (isArtistCollection &&
                            displaySongs.isNotEmpty())
                    ) {
                        {
                            val jamTitle = savedPlaylist
                                ?.title ?: s.collection.title
                            if (results.isNotEmpty()) {
                                viewModel
                                    .requestJamFromOnlineResults(
                                        title = jamTitle,
                                        results = results,
                                        youTubeManager =
                                            youTubeManager,
                                        onOpenJam = {
                                            showRadioJamScreen =
                                                true
                                        }
                                    )
                            } else {
                                viewModel.requestJam(
                                    title = jamTitle,
                                    songs = displaySongs,
                                    youTubeManager =
                                        youTubeManager,
                                    onOpenJam = {
                                        showRadioJamScreen =
                                            true
                                    }
                                )
                            }
                        }
                    } else {
                        null
                    }
                    // Descargar todo: la acción que ya existía
                    // (confirmación con calidad); en artista
                    // se ofrece desde el menú ⋮.
                    val downloadAllAction: (() -> Unit)? = if (
                        results.isNotEmpty() &&
                        !playlistFullyDownloaded
                    ) {
                        {
                            when {
                                albumFullyDownloaded ->
                                    showAlbumDownloaded = true
                                albumNameClash ->
                                    showAlbumNameWarning = true
                                else ->
                                    showDownloadAllConfirm = true
                            }
                        }
                    } else {
                        null
                    }
                    val onlineMeta = com.aural.player.data
                        .FollowedArtistMeta(
                            key = com.aural.player.data
                                .onlineArtistFollowKey(
                                    s.collection.url
                                ),
                            name = s.collection.title,
                            kind = "online",
                            photoUrl = s.collection
                                .thumbnailLargeUrl
                                ?: s.collection.thumbnailUrl,
                            url = s.collection.url,
                            subtitle = s.collection.subtitle,
                            verified = s.collection.verified,
                            subscriberCount =
                                s.collection.subscriberCount
                        )
                    // Año real del álbum online: el que trae
                    // la colección o el que resuelva la
                    // fuente; si no consta, no se inventa.
                    var onlineAlbumYear by remember(
                        s.collection.url
                    ) { mutableStateOf(s.collection.year) }
                    LaunchedEffect(s.collection.url) {
                        if (isAlbumCollection) {
                            onlineAlbumYear = youTubeManager
                                ?.fetchAlbumYear(s.collection)
                                ?: onlineAlbumYear
                        }
                    }
                    // Artista/dueño desde el subtítulo real de
                    // la colección (o el guardado): se quitan
                    // tipo, conteo y año, que ya viven en su
                    // línea. Sin dato, nada inventado.
                    val subtitleName = (
                        savedPlaylist?.subtitle
                            ?.takeIf { it.isNotBlank() }
                            ?: s.collection.subtitle
                        ).split("·").map { it.trim() }
                        .firstOrNull { part ->
                            part.isNotBlank() &&
                                part.lowercase() !in setOf(
                                    "álbum", "album",
                                    "playlist", "artista"
                                ) &&
                                !part.matches(
                                    Regex("\\d+ canciones?")
                                ) &&
                                !part.matches(
                                    Regex("(19|20)\\d{2}")
                                )
                        }
                    val onlineAlbumArtist = results
                        .firstOrNull()?.artist?.trim()
                        ?.takeIf {
                            it.isNotBlank() &&
                                it != "Artista misterioso" &&
                                it != "Artista desconocido"
                        } ?: subtitleName
                    DetailScreen(
                        viewModel = viewModel,
                        title = savedPlaylist?.title ?: s.collection.title,
                        subtitle = s.collection.subtitle,
                        songs = displaySongs,
                        coverUri = savedPlaylist?.coverUri()
                            ?: s.collection.thumbnailUrl
                            ?: songs.firstOrNull()?.albumArtUri,
                        coverLargeUri = savedPlaylist?.coverLargeUri()
                            ?: s.collection.thumbnailLargeUrl
                            ?: songs.firstOrNull()?.albumArtLargeUri
                            ?: songs.firstOrNull()?.albumArtUri,
                        coverEntityKey =
                            "collection:${s.collection.kind}:${s.collection.url}",
                        listState = detailListState("online:${s.collection.url}"),
                        onBack = { screen = Screen.Library },
                        onSongMenu = { song ->
                            menuTarget = results.firstOrNull {
                                it.videoId == song.onlineVideoId
                            }
                        },
                        isLoading = loading,
                        onPlaySongs = { list, index, shuffle ->
                            viewModel.playOnlineSongs(list, index, shuffle)
                        },
                        onStartJam = startJamAction,
                        onDownloadAll = downloadAllAction,
                        downloadBadge = when {
                            albumFullyDownloaded -> "Descargado"
                            albumPartiallyDownloaded ->
                                "Descarga parcial · $albumDownloadedCount/${results.size}"
                            else -> null
                        },
                        headerMenu = if (savedPlaylist != null &&
                            !isArtistCollection
                        ) {
                            { iconTint, coverOptions ->
                                DetailOptionsMenu(
                                    title = savedPlaylist.title,
                                    coverUri =
                                        savedPlaylist.coverUri(),
                                    iconTint = iconTint,
                                    options = savedPlaylistOptions(
                                        saved = savedPlaylist,
                                        onRename = {
                                            showSavedRename = true
                                        },
                                        onDelete = {
                                            showSavedDelete = true
                                        },
                                        onExport = {
                                            viewModel
                                                .exportSavedOnlinePlaylist(
                                                    detailContext,
                                                    s.collection.url
                                                )
                                        },
                                        onShare = {
                                            viewModel
                                                .shareSavedOnlinePlaylist(
                                                    detailContext,
                                                    s.collection.url
                                                )
                                        },
                                        onRemoveCover = {
                                            viewModel
                                                .removeSavedOnlinePlaylistCover(
                                                    s.collection.url
                                                )
                                        },
                                        onOpenLink = {
                                            runCatching {
                                                detailContext
                                                    .startActivity(
                                                        Intent(
                                                            Intent
                                                                .ACTION_VIEW,
                                                            Uri.parse(
                                                                savedPlaylist
                                                                    .url
                                                            )
                                                        )
                                                    )
                                            }.onFailure {
                                                android.widget.Toast
                                                    .makeText(
                                                        detailContext,
                                                        "No se pudo abrir el enlace",
                                                        android.widget
                                                            .Toast
                                                            .LENGTH_SHORT
                                                    ).show()
                                            }
                                        }
                                    ) + coverOptions
                                )
                            }
                        } else {
                            null
                        },
                        onVisibleSongsIdle = { visible ->
                            val byVideoId = results.associateBy { it.videoId }
                            youTubeManager?.prefetchVisibleSongs(
                                visible.mapNotNull { song ->
                                    song.onlineVideoId?.let { byVideoId[it] }
                                }
                            )
                        },
                        // Online simple: cada dato una sola
                        // vez, en esta línea (sin pills).
                        headerSubtitle = if (isArtistCollection) {
                            val subs = s.collection
                                .subscriberCount
                            listOf(
                                "Artista",
                                "${displaySongs.size} " +
                                    if (displaySongs.size == 1) {
                                        "canción"
                                    } else {
                                        "canciones"
                                    },
                                if (subs > 0L) {
                                    com.aural.player.ui.screens
                                        .formatSubscribers(subs) +
                                        " suscriptores"
                                } else {
                                    ""
                                }
                            ).filter { it.isNotBlank() }
                                .joinToString(" · ")
                        } else if (isAlbumCollection) {
                            // Artista · Álbum · año si consta;
                            // el conteo va en su línea.
                            listOfNotNull(
                                onlineAlbumArtist,
                                "Álbum",
                                onlineAlbumYear
                                    ?.takeIf { it > 0 }
                                    ?.toString()
                            ).joinToString(" · ")
                        } else {
                            // Dueño si consta en el subtítulo
                            // guardado/de la colección.
                            listOfNotNull(
                                subtitleName,
                                "Playlist"
                            ).joinToString(" · ")
                        },
                        showCountsLine = !isArtistCollection,
                        titleVerified = isArtistCollection &&
                            s.collection.verified,
                        profileActions = if (isArtistCollection) {
                            {
                                com.aural.player.ui.screens
                                    .ArtistFollowPill(
                                        viewModel = viewModel,
                                        meta = onlineMeta
                                    )
                            }
                        } else {
                            null
                        },
                        profileHeader = true,
                        contentAfterSongs = if (
                            isArtistCollection
                        ) {
                            // «Más de» en el artista online:
                            // sus álbumes, sin excluir nada.
                            val artist = s.collection.title
                            {
                                MoreFromArtistSection(
                                    artist = artist,
                                    sectionTitle = "Más de $artist",
                                    excludeTitle = "",
                                    fetchAlbums = {
                                        youTubeManager
                                            ?.fetchArtistAlbums(artist)
                                            ?: emptyList()
                                    },
                                    onOpenAlbum = { album ->
                                        screen = Screen
                                            .OnlineCollection(album)
                                    }
                                )
                            }
                        } else if (
                            isAlbumCollection &&
                            onlineAlbumArtist != null
                        ) {
                            val artist = onlineAlbumArtist
                            {
                                MoreFromArtistSection(
                                    artist = artist,
                                    sectionTitle = "Más de $artist",
                                    excludeTitle = s.collection.title,
                                    fetchAlbums = {
                                        youTubeManager
                                            ?.fetchArtistAlbums(artist)
                                            ?: emptyList()
                                    },
                                    onOpenAlbum = { album ->
                                        screen = Screen
                                            .OnlineCollection(album)
                                    }
                                )
                            }
                        } else {
                            null
                        },
                        optionsMenu = if (isArtistCollection) {
                            { iconTint ->
                                com.aural.player.ui.screens
                                    .ArtistOptionsMenu(
                                        viewModel = viewModel,
                                        meta = onlineMeta,
                                        shareText = "🎧 Escucha a " +
                                            "${s.collection.title} " +
                                            "en AuralPlayer: " +
                                            s.collection.url,
                                        iconTint = iconTint,
                                        onStartParty =
                                            startJamAction,
                                        onDownloadAll =
                                            downloadAllAction
                                    )
                            }
                        } else {
                            null
                        }
                    )
                    if (showSavedRename && savedPlaylist != null) {
                        com.aural.player.ui.screens.RenamePlaylistDialog(
                            currentName = savedPlaylist.title,
                            onDismiss = { showSavedRename = false },
                            onConfirm = { newName ->
                                viewModel.renameSavedOnlinePlaylist(
                                    s.collection.url, newName
                                )
                                showSavedRename = false
                            }
                        )
                    }
                    if (showSavedDelete && savedPlaylist != null) {
                        com.aural.player.ui.components.HoldDeleteDialog(
                            title = "Eliminar playlist",
                            body = "¿Eliminar \"${savedPlaylist.title}\"?",
                            confirmLabel = "Eliminar",
                            onDismiss = { showSavedDelete = false },
                            onConfirm = {
                                viewModel
                                    .removeSavedOnlinePlaylist(
                                        s.collection.url
                                    )
                                showSavedDelete = false
                                screen = Screen.Library
                            }
                        )
                    }
                    if (showAlbumDownloaded) {
                        AlertDialog(
                            onDismissRequest = { showAlbumDownloaded = false },
                            title = { Text("Álbum descargado") },
                            text = {
                                Text(
                                    "Este álbum ya está descargado en tu biblioteca."
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showAlbumDownloaded = false
                                }) { Text("Entendido") }
                            }
                        )
                    }
                    if (showAlbumNameWarning) {
                        AlertDialog(
                            onDismissRequest = { showAlbumNameWarning = false },
                            title = { Text("Álbum ya en tu biblioteca") },
                            text = {
                                Text(
                                    "Ya tienes un álbum con este nombre en tu biblioteca. " +
                                        "¿Descargar este también?"
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showAlbumNameWarning = false
                                    showDownloadAllConfirm = true
                                }) { Text("Descargar igual") }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    showAlbumNameWarning = false
                                }) { Text("Cancelar") }
                            }
                        )
                    }
                    if (showDownloadAllConfirm) {
                        val downloadQuality by viewModel.downloadQuality
                            .collectAsStateWithLifecycle()
                        var quality by remember(
                            s.collection.url, downloadQuality
                        ) { mutableStateOf(downloadQuality) }
                        val pendingResults = when {
                            albumPartiallyDownloaded ->
                                results.filter {
                                    it.videoId !in downloadedAlbumIds
                                }
                            playlistPartiallyDownloaded ->
                                results.filter {
                                    it.videoId !in downloadedPlaylistIds
                                }
                            else -> results
                        }
                        val totalSec = pendingResults.sumOf {
                            if (it.durationSec > 0) it.durationSec else 210L
                        }
                        AlertDialog(
                            onDismissRequest = { showDownloadAllConfirm = false },
                            title = {
                                Text(
                                    if (albumPartiallyDownloaded ||
                                        playlistPartiallyDownloaded
                                    ) "Completar descarga"
                                    else "Descargar todo"
                                )
                            },
                            text = {
                                Column {
                                    Text(
                                        "Se descargarán ${pendingResults.size} canciones." +
                                            if (viewModel.isMeteredConnection()) {
                                                "\n\nEstás con datos móviles: " +
                                                    "la descarga consumirá ese saldo."
                                            } else {
                                                ""
                                            }
                                    )
                                    Spacer(Modifier.height(8.dp))
                                    com.aural.player.ui.screens
                                        .DownloadQualitySelector(
                                            selectedQuality = quality,
                                            onQualityChange = { quality = it },
                                            totalDurationSec = totalSec
                                        )
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    showDownloadAllConfirm = false
                                    youTubeManager?.downloadCollection(
                                        key = s.collection.url,
                                        title = s.collection.title,
                                        results = results,
                                        kind = s.collection.kind,
                                        coverUrl = s.collection.thumbnailLargeUrl
                                            ?: s.collection.thumbnailUrl,
                                        alreadyDownloaded = downloadedAlbumIds +
                                            downloadedPlaylistIds,
                                        quality = quality,
                                        // Al terminar, la biblioteca se
                                        // actualiza: el álbum coge su
                                        // nombre sin esperar.
                                        onCollectionComplete = {
                                            viewModel.rescan()
                                        }
                                    ) { result, fileName, mediaId, tagsEmbedded ->
                                        if (fileName != null) {
                                            val isAlbumForInsert = s.collection.kind ==
                                                com.aural.player.youtube
                                                    .OnlineCollectionKind.ALBUM
                                            viewModel.addDownloadToPlaylist(
                                                fileName, mediaId, result, tagsEmbedded,
                                                albumName = if (isAlbumForInsert) {
                                                    s.collection.title
                                                } else "",
                                                trackNumber = if (isAlbumForInsert) {
                                                    results.indexOf(result) + 1
                                                } else 0,
                                                albumCoverUrl = if (isAlbumForInsert) {
                                                    s.collection.thumbnailLargeUrl
                                                        ?: s.collection.thumbnailUrl
                                                } else null
                                            )
                                            val isAlbum = s.collection.kind ==
                                                com.aural.player.youtube
                                                    .OnlineCollectionKind.ALBUM
                                            if (!tagsEmbedded) {
                                                viewModel.applyYouTubeMetadataFallback(
                                                    mediaId, result.title, result.artist,
                                                    if (isAlbum) null
                                                    else result.thumbnailUrl,
                                                    if (isAlbum) {
                                                        s.collection.title
                                                    } else {
                                                        result.album ?: ""
                                                    }
                                                )
                                            }
                                            if (isAlbum) {
                                                viewModel.applyDownloadedAlbumCover(
                                                    mediaId,
                                                    youTubeManager?.albumArtFile(
                                                        s.collection.url
                                                    )
                                                )
                                            }
                                            if (s.collection.kind ==
                                                com.aural.player.youtube
                                                    .OnlineCollectionKind.PLAYLIST ||
                                                s.collection.kind ==
                                                com.aural.player.youtube
                                                    .OnlineCollectionKind.ALBUM
                                            ) {
                                                viewModel.recordPlaylistDownload(
                                                    s.collection.url,
                                                    result.videoId,
                                                    mediaId
                                                )
                                            }
                                        }
                                    }
                                    viewModel.playback.showMessage(
                                        "Descargando ${s.collection.title}"
                                    )
                                }) { Text("Descargar") }
                            },
                            dismissButton = {
                                TextButton(onClick = {
                                    showDownloadAllConfirm = false
                                }) { Text("Cancelar") }
                            }
                        )
                    }
                    menuTarget?.let { menuResult ->
                        // Descargar una suelta desde dentro del
                        // álbum hereda el título del álbum.
                        val result = if (
                            s.collection.kind ==
                            com.aural.player.youtube
                                .OnlineCollectionKind.ALBUM &&
                            menuResult.album.isNullOrBlank()
                        ) {
                            menuResult.copy(album = s.collection.title)
                        } else {
                            menuResult
                        }
                        OnlineSongMenuSheet(
                            result = result,
                            playlists = playlists,
                            viewModel = viewModel,
                            youTubeManager = youTubeManager,
                            onDownloaded = { downloaded, mediaId ->
                                if (s.collection.kind ==
                                    com.aural.player.youtube
                                        .OnlineCollectionKind.PLAYLIST ||
                                    s.collection.kind ==
                                    com.aural.player.youtube
                                        .OnlineCollectionKind.ALBUM
                                ) {
                                    viewModel.recordPlaylistDownload(
                                        s.collection.url,
                                        downloaded.videoId,
                                        mediaId
                                    )
                                }
                            },
                            onOpenJam = {
                                showRadioJamScreen = true
                            },
                            onDismiss = { menuTarget = null }
                        )
                    }
                }

                is Screen.RadioStationDetail -> {
                    val stations by viewModel.radioStations.collectAsStateWithLifecycle()
                    val saved = stations.any { it.id == s.station.id }
                    var nowPlaying by remember(s.station.id) {
                        mutableStateOf<String?>(null)
                    }
                    var versions by remember(s.station.id) {
                        mutableStateOf<List<RadioStation>>(
                            viewModel.cachedRadioStationVersions(s.station)
                                ?: emptyList()
                        )
                    }
                    LaunchedEffect(s.station.id) {
                        nowPlaying = viewModel.radioNowPlaying(s.station)
                    }
                    LaunchedEffect(s.station.id, s.station.name) {
                        // Versiones cacheadas: volver no recarga.
                        versions = viewModel.radioStationVersions(s.station)
                    }
                    RadioStationDetailScreen(
                        station = s.station,
                        saved = saved,
                        nowPlaying = nowPlaying,
                        onBack = { screen = Screen.Library },
                        onPlay = { viewModel.playRadioStation(s.station) },
                        onToggleSaved = {
                            if (saved) viewModel.removeRadioStation(s.station)
                            else viewModel.addRadioStation(s.station)
                        },
                        versions = versions,
                        onSelectVersion = { version ->
                            viewModel.selectRadioStationVersion(s.station, version)
                            screen = Screen.RadioStationDetail(version)
                        }
                    )
                }

                is Screen.PodcastDetail -> {
                    val shows by viewModel.podcastShows.collectAsStateWithLifecycle()
                    val progress by viewModel.podcastProgress.collectAsStateWithLifecycle()
                    val downloads by viewModel.podcastDownloads
                        .collectAsStateWithLifecycle()
                    val downloadProgress by viewModel.podcastDownloadProgress
                        .collectAsStateWithLifecycle()
                    val saved = shows.any { it.feedUrl == s.show.feedUrl }
                    val displayShow = shows.firstOrNull {
                        it.feedUrl == s.show.feedUrl
                    } ?: s.show
                    LaunchedEffect(displayShow.feedUrl, saved) {
                        if (saved) viewModel.ensurePodcastArt(displayShow)
                    }
                    val cachedEpisodes = remember(s.show.feedUrl) {
                        viewModel.cachedPodcastEpisodes(s.show)
                    }
                    var episodes by remember(s.show.feedUrl) {
                        mutableStateOf<List<com.aural.player.data.PodcastEpisode>>(
                            cachedEpisodes ?: emptyList()
                        )
                    }
                    var loading by remember(s.show.feedUrl) {
                        mutableStateOf(cachedEpisodes == null)
                    }
                    LaunchedEffect(s.show.feedUrl) {
                        if (cachedEpisodes != null) {
                            loading = false
                            return@LaunchedEffect
                        }
                        loading = true
                        episodes = viewModel.podcastEpisodes(s.show)
                        loading = false
                    }
                    PodcastDetailScreen(
                        show = displayShow,
                        episodes = episodes,
                        loading = loading,
                        progress = progress,
                        saved = saved,
                        onBack = { screen = Screen.Library },
                        onPlayShow = { viewModel.playPodcastShow(s.show) },
                        onPlayEpisode = { episode ->
                            viewModel.playPodcastEpisode(s.show, episode)
                        },
                        onToggleSaved = {
                            if (saved) viewModel.removePodcastShow(s.show)
                            else viewModel.addPodcastShow(s.show)
                        },
                        listState = detailListState("podcast:${s.show.feedUrl}"),
                        downloads = downloads,
                        downloadProgress = downloadProgress,
                        onDownloadEpisode = { episode ->
                            viewModel.downloadPodcastEpisode(s.show, episode)
                        },
                        onDeleteDownload = { episode ->
                            viewModel.deletePodcastDownload(s.show, episode)
                        }
                    )
                }

                Screen.PodcastContinue -> {
                    val cachedContinue = remember {
                        viewModel.cachedContinueListening()
                    }
                    var continueItems by remember {
                        mutableStateOf<List<com.aural.player.data.PodcastContinueItem>>(
                            cachedContinue ?: emptyList()
                        )
                    }
                    var continueLoading by remember {
                        mutableStateOf(cachedContinue == null)
                    }
                    LaunchedEffect(Unit) {
                        if (cachedContinue != null) {
                            continueLoading = false
                            return@LaunchedEffect
                        }
                        continueLoading = true
                        continueItems = viewModel.continueListeningEpisodes()
                        continueLoading = false
                    }
                    PodcastContinueScreen(
                        items = continueItems,
                        loading = continueLoading,
                        onBack = { screen = Screen.Library },
                        onPlayEpisode = { show, episode ->
                            viewModel.playPodcastEpisode(show, episode)
                        },
                        listState = detailListState("podcast-continue")
                    )
                }

                Screen.Themes -> {
                    val themeName by viewModel.appTheme.collectAsStateWithLifecycle()
                    val currentTheme = try {
                        AppTheme.valueOf(themeName)
                    } catch (e: Exception) {
                        AppTheme.BOSQUE
                    }
                    ThemesScreen(
                        currentTheme = currentTheme,
                        onSelect = { theme -> viewModel.setAppTheme(theme.name) },
                        onBack = { screen = Screen.Library },
                        gridState = themesGridState
                    )
                }

                Screen.Donate -> {
                    com.aural.player.ui.screens.DonateScreen(
                        onBack = { screen = Screen.Library }
                    )
                }

                Screen.Contact -> {
                    com.aural.player.ui.screens.ContactScreen(
                        onBack = { screen = Screen.Library }
                    )
                }
            }
                }
                }
            }
            }

            // Mini-reproductor flotante sobre la lista: sin barra debajo,
            // la lista se ve por detrás y por los lados, solo él flota.
            AnimatedVisibility(
                visible = playerState.currentSong != null && !showNowPlaying,
                enter = slideInVertically { it },
                exit = slideOutVertically { it },
                modifier = Modifier.align(Alignment.BottomCenter)
            ) {
                MiniPlayer(
                    state = playerState,
                    onOpen = { showNowPlaying = true },
                    onTogglePlay = viewModel.playback::togglePlayPause,
                    customCoverUri = playerState.currentSong?.let { customCovers[it.id] },
                    customMetadata = playerState.currentSong?.let { customMetadata[it.id] },
                    christmas = splashChristmas
                )
            }
        }
    }

    // ---- Diálogo de búsqueda por audio ----
    val showAudioSearch by viewModel.showAudioSearch.collectAsStateWithLifecycle()
    if (showAudioSearch) {
        com.aural.player.ui.components.AudioSearchDialog(
            onDismiss = { viewModel.closeAudioSearch() },
            onSearchYouTube = { query ->
                viewModel.closeAudioSearch()
                viewModel.requestYouTubeSearch(query)
            }
        )
    }

    // ---- Pantalla Now Playing a pantalla completa ----
    if (showNowPlaying) {
        NowPlayingScreen(
            viewModel = viewModel,
            state = playerState,
            isFavorite = playerState.currentSong?.let { favorites.contains(it.id) } ?: false,
            onDismiss = { showNowPlaying = false },
            onTogglePlay = viewModel.playback::togglePlayPause,
            onNext = viewModel.playback::seekToNext,
            onPrevious = viewModel.playback::seekToPrevious,
            onSeek = viewModel.playback::seekTo,
            onToggleShuffle = viewModel.playback::toggleShuffle,
            onCycleRepeat = viewModel.playback::cyclePlayMode,
            onToggleFavorite = {
                playerState.currentSong?.let { viewModel.toggleFavorite(it.id) }
            },
            onPlayQueueItem = viewModel.playback::playAt,
            onRemoveFromQueue = { index ->
                // Cola local con deshacer; en Party/Radio
                // devuelve null y manda el servidor.
                val removed = viewModel.playback
                    .removeFromQueueReturning(index)
                if (removed != null) {
                    viewModel.showUndoNotice(
                        "Quitada de la cola"
                    ) {
                        viewModel.playback
                            .insertIntoQueue(index, removed)
                    }
                }
            },
            onMoveQueueItem = viewModel.playback::moveInQueue,
            onOpenEqualizer = { showEqualizerScreen = true },
            youTubeManager = youTubeManager,
            onOpenJam = {
                showNowPlaying = false
                showRadioJamScreen = true
            },
        )
    }
    // ---- v1.0.7: pantalla de Ajustes ----
    // Entra deslizando desde la derecha y sale hacia la
    // derecha al volver, como el resto de la navegación.
    AnimatedVisibility(
        visible = showSettingsScreen,
        enter = navOverlayEnter,
        exit = navOverlayExit
    ) {
        val islandOn by viewModel.islandEnabled.collectAsStateWithLifecycle()
        val islandLook by viewModel.islandAppearance.collectAsStateWithLifecycle()
        val cometOn by viewModel.cometEnabled.collectAsStateWithLifecycle()
        val lightColor by viewModel.auralLightColor.collectAsStateWithLifecycle()
        val crossfadeOn by viewModel.crossfadeEnabled.collectAsStateWithLifecycle()
        val crossfadeSecs by viewModel.crossfadeSeconds.collectAsStateWithLifecycle()
        val skipFadeOn by viewModel.skipFadeEnabled.collectAsStateWithLifecycle()
        val visualFadeOn by viewModel.visualCrossfadeEnabled.collectAsStateWithLifecycle()
        val lyricGlowOn by viewModel.lyricGlowEnabled.collectAsStateWithLifecycle()
        val remindersOn by viewModel.remindersEnabled.collectAsStateWithLifecycle()
        com.aural.player.ui.screens.SettingsScreen(
            onBack = { showSettingsScreen = false },
            onOpenEqualizer = { showEqualizerScreen = true },
            crossfadeEnabled = crossfadeOn,
            onToggleCrossfade = { viewModel.setCrossfadeEnabled(!crossfadeOn) },
            crossfadeSeconds = crossfadeSecs,
            onCrossfadeSeconds = { viewModel.setCrossfadeSeconds(it) },
            skipFadeEnabled = skipFadeOn,
            onToggleSkipFade = { viewModel.setSkipFadeEnabled(!skipFadeOn) },
            visualCrossfadeEnabled = visualFadeOn,
            onToggleVisualCrossfade = {
                viewModel.setVisualCrossfadeEnabled(!visualFadeOn)
            },
            lyricGlowEnabled = lyricGlowOn,
            onToggleLyricGlow = {
                viewModel.setLyricGlowEnabled(!lyricGlowOn)
            },
            islandEnabled = islandOn,
            onToggleIsland = onToggleIsland,
            islandAppearance = islandLook,
            onIslandAppearance = { viewModel.setIslandAppearance(it) },
            cometEnabled = cometOn,
            onToggleComet = { viewModel.setCometEnabled(!cometOn) },
            auralLightColor = lightColor,
            onLightColorChange = { viewModel.setAuralLightColor(it) },
            remindersEnabled = remindersOn,
            onToggleReminders = { viewModel.setRemindersEnabled(!remindersOn) },
            viewModel = viewModel,
            // Ajustes es el sitio canónico de Apoyar, Contacto
            // y Buscar actualizaciones; el menú ⋮ se queda como
            // está y sigue abriendo lo mismo. Tema ya no sale de
            // Ajustes: es pantalla interna (Apariencia → Temas,
            // atrás cae en Apariencia). Al ir a Apoyar o Contacto,
            // Ajustes se cierra (vuelve a la biblioteca al salir,
            // como desde el ⋮).
            onOpenDonate = {
                showSettingsScreen = false
                screen = Screen.Donate
            },
            onOpenContact = {
                showSettingsScreen = false
                screen = Screen.Contact
            },
            // Misma comprobación manual que el menú ⋮: si hay
            // versión, sale el diálogo de siempre; si no, aviso.
            onCheckUpdate = {
                updateScope.launch {
                    settingsStore.setLastUpdateCheckMs(
                        System.currentTimeMillis()
                    )
                    when (val result = checkForUpdate(updateContext)) {
                        is UpdateCheckResult.Available ->
                            updateInfo = result.info
                        is UpdateCheckResult.UpToDate ->
                            android.widget.Toast.makeText(
                                updateContext,
                                "Ya tienes la última versión de Aural.",
                                android.widget.Toast.LENGTH_SHORT
                            ).show()
                        is UpdateCheckResult.Error ->
                            android.widget.Toast.makeText(
                                updateContext,
                                "No se pudo comprobar la actualización. " +
                                    "Revisa tu conexión e inténtalo de nuevo.",
                                android.widget.Toast.LENGTH_LONG
                            ).show()
                    }
                }
            },
            // «Artistas seguidos»: abrir su perfil según
            // el tipo guardado. Online se reconstruye la
            // colección desde los metadatos (misma ruta de
            // detalle que al entrar desde la búsqueda).
            onOpenFollowedArtist = { meta ->
                showSettingsScreen = false
                when (meta.kind) {
                    "afiliado" -> {
                        screen = Screen.AffiliateArtist(
                            meta.url.ifBlank {
                                meta.key.removePrefix("afiliado:")
                            }
                        )
                    }
                    "online" -> {
                        screen = Screen.OnlineCollection(
                            OnlineCollectionResult(
                                kind = com.aural.player.youtube
                                    .OnlineCollectionKind.ARTIST,
                                title = meta.name,
                                subtitle = meta.subtitle,
                                url = meta.url.ifBlank {
                                    meta.key.removePrefix("online:")
                                },
                                thumbnailUrl = meta.photoUrl,
                                thumbnailLargeUrl = meta.photoUrl,
                                verified = meta.verified,
                                subscriberCount =
                                    meta.subscriberCount
                            )
                        )
                    }
                    else -> {
                        screen = Screen.Artist(meta.name)
                    }
                }
            }
        )
    }
    // ---- Estadísticas (antes "Tu Top 10") ----
    AnimatedVisibility(
        visible = showTop10Screen,
        enter = navOverlayEnter,
        exit = navOverlayExit
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
        PageTouchScrim()
        com.aural.player.ui.screens.Top10Screen(
            onBack = { showTop10Screen = false },
            viewModel = viewModel,
            onOpenArtist = { name ->
                showTop10Screen = false
                if (viewModel.hasLocalArtist(name)) {
                    screen = Screen.Artist(name)
                } else {
                    // Artista solo online: su sección online, como en Inicio.
                    kotlinx.coroutines.CoroutineScope(
                        kotlinx.coroutines.Dispatchers.Main
                    ).launch {
                        youTubeManager?.findOnlineArtist(name)?.let {
                            screen = Screen.OnlineCollection(it)
                        }
                    }
                }
            },
            onOpenAlbum = { title ->
                showTop10Screen = false
                screen = Screen.Album(title)
            }
        )
        }
    }
    // ---- Radio Aural + salas Jam ----
    AnimatedVisibility(
        visible = showRadioJamScreen,
        enter = navOverlayEnter,
        exit = navOverlayExit
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            PageTouchScrim()
            com.aural.player.radio.RadioJamAndroidScreen(
                viewModel = viewModel,
                youTubeManager = youTubeManager,
                onBack = { showRadioJamScreen = false }
            )
        }
    }
    // ---- v1.0.7: pantalla propia del ecualizador ----
    // Va DESPUÉS de Ajustes para que al abrirlo desde Ajustes quede encima.
    AnimatedVisibility(
        visible = showEqualizerScreen,
        enter = navOverlayEnter,
        exit = navOverlayExit
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        ) {
            PageTouchScrim()
            com.aural.player.ui.screens.EqualizerScreen(
                onBack = { showEqualizerScreen = false }
            )
        }
    }
    // ---- Splash de bienvenida ----
    if (showSplash) {
        SplashScreen(isHalloween = splashHalloween, isChristmas = splashChristmas)
    }

    // ---- Menú contextual de canción: añadir a playlist / favoritos ----
    songMenuTarget?.let { song ->
        // Capturado antes de cualquier cierre: onDismiss
        // limpia songMenuPlaylistId y leerlo después
        // dejaba «Eliminar de la lista» sin hacer nada.
        val menuPlaylistId = songMenuPlaylistId
        // Menú único de canción (bloque 3): local y online
        // registrada entran igual, con iconos; las
        // capacidades deciden Descargar/Jam/Eliminar de la
        // lista según origen y sesión.
        SongActionsSheet(
            song = song,
            playlists = playlists,
            viewModel = viewModel,
            youTubeManager = youTubeManager,
            removeFromPlaylistId = menuPlaylistId,
            onOpenJam = { showRadioJamScreen = true },
            onRemoveFromPlaylist = {
                if (menuPlaylistId == FAVORITES_ID) {
                    viewModel.removeFavoriteWithUndo(song)
                } else {
                    menuPlaylistId?.let {
                        viewModel.removeFromPlaylistWithUndo(
                            it, song
                        )
                    }
                }
            },
            onDismiss = {
                songMenuTarget = null
                songMenuPlaylistId = null
            }
        )
    }

    // ---- Barra «Deshacer»: quitar de lista, Favoritas
    // o cola local. Animación por estado, interrumpible;
    // vive sobre mini-reproductor y Now Playing.
    val undoNotice by viewModel.undoNotice
        .collectAsStateWithLifecycle()
    Box(Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = undoNotice != null,
            enter = slideInVertically { it },
            exit = androidx.compose.animation
                .slideOutVertically { it },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(horizontal = 16.dp, vertical = 96.dp)
        ) {
            val notice = undoNotice
            if (notice != null) {
                UndoBar(
                    noticeId = notice.id,
                    text = notice.text,
                    shownAtMs = notice.shownAtMs,
                    durationMs = notice.durationMs,
                    onUndo = { viewModel.performUndo() }
                )
            }
        }
    }

    // ---- Diálogo de reporte de crash (diagnóstico temporal) ----
    val appCtx = LocalContext.current.applicationContext as Application
    var crashReport by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) {
        crashReport = com.aural.player.AuralApp.readCrashReport(appCtx)
    }
    crashReport?.let { report ->
        CrashReportDialog(
            report = report,
            onDismiss = {
                com.aural.player.AuralApp.clearCrashReport(appCtx)
                crashReport = null
            }
        )
    }

    // ---- Calavera esporádica (Halloween): se asoma por un costado en
    // cualquier vista; no consume toques ----
    if (splashThemeName == AppTheme.HALLOWEEN.name && !showSplash) {
        PeekingSkull(Modifier.fillMaxSize())
    }

    // ---- Doomsday: Mjolnir/escudo cruzando con rayos y Dr
    // Doom asomándose; no consume toques ----
    if (splashDoomsday && !showSplash) {
        DoomsdayAmbient(Modifier.fillMaxSize())
    }

    // ---- Instalación delta en la app ----
    var updateInstallProgress by remember { mutableStateOf<Float?>(null) }
    var updateInstallJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    var updateInstallCancelled by remember { mutableStateOf(false) }
    fun startInAppUpdate(info: com.aural.player.data.UpdateInfo) {
        if (!com.aural.player.data.canInstallPackages(updateContext)) {
            com.aural.player.data.openInstallPermissionSettings(updateContext)
            return
        }
        updateInstallCancelled = false
        updateInstallProgress = 0f
        updateInstallJob = updateScope.launch {
            val file = com.aural.player.data.prepareUpdateApk(updateContext, info) {
                if (!updateInstallCancelled) updateInstallProgress = it
            }
            updateInstallProgress = null
            if (!updateInstallCancelled && file != null) {
                viewModel.playback.savePlaybackForUpdate()
                com.aural.player.data.launchInstaller(updateContext, file)
            } else if (!updateInstallCancelled) {
                android.widget.Toast.makeText(
                    updateContext,
                    "No se pudo preparar la actualización",
                    android.widget.Toast.LENGTH_LONG
                ).show()
            }
        }
    }
    updateInstallProgress?.let { progress ->
        AlertDialog(
            onDismissRequest = {},
            title = { Text("Actualizando") },
            text = {
                Column {
                    Text("Preparando la actualización… ${(progress * 100).toInt()}%")
                    Spacer(Modifier.height(12.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = {
                    updateInstallCancelled = true
                    updateInstallJob?.cancel()
                    updateInstallJob = null
                    updateInstallProgress = null
                }) { Text("Cancelar") }
            }
        )
    }

    // ---- Diálogo de nueva versión (chequeo automático al abrir) ----
    updateInfo?.let { info ->
        UpdateAvailableDialog(
            info = info,
            installedVersion = com.aural.player.data.installedVersionName(updateContext),
            onDownload = { url ->
                updateInfo = null
                updateContext.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(url))
                )
            },
            onInstallInApp = {
                updateInfo = null
                startInAppUpdate(info)
            },
            onLater = { dontShowAgain ->
                updateInfo = null
                updateScope.launch {
                    if (dontShowAgain) {
                        settingsStore.setDismissedUpdateVersion(info.version)
                    } else {
                        settingsStore.setUpdateSnoozedAtMs(
                            System.currentTimeMillis()
                        )
                    }
                }
            }
        )
    }
}

/** Muestra el último crash para diagnóstico. Temporal. */
@Composable
private fun CrashReportDialog(report: String, onDismiss: () -> Unit) {
    val clipboard = LocalClipboardManager.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("La app se cerró antes") },
        text = {
            Text(
                text = "Copia este error y mándalo para arreglarlo:\n\n" + report.take(3000),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier
                    .heightIn(max = 400.dp)
                    .verticalScroll(rememberScrollState())
            )
        },
        confirmButton = {
            TextButton(onClick = {
                clipboard.setText(AnnotatedString(report))
                onDismiss()
            }) { Text("Copiar error") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}
