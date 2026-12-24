// Persistencia de playlists y canciones favoritas con DataStore Preferences
package com.aural.player.data

import android.content.Context
import android.net.Uri
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aural.player.alarm.AlarmConfig
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject

/** DataStore único para toda la aplicación (archivo "aural_prefs"). */
val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aural_prefs")

/** Orden por defecto de las pestañas de la biblioteca (claves estables). */
val defaultTabOrder = listOf(
    "home", "songs", "artists", "albums", "playlists",
    "radio", "podcasts", "downloads", "folders"
)

/** Etiqueta visible de cada clave de pestaña. */
fun tabLabel(key: String): String = when (key) {
    "home" -> "Inicio"
    "songs" -> "Canciones"
    "artists" -> "Artistas"
    "albums" -> "Álbumes"
    "playlists" -> "Playlists"
    "radio" -> "Emisoras"
    "podcasts" -> "Podcasts"
    "downloads" -> "Descargas"
    "folders" -> "Carpetas"
    else -> key
}

/**
 * Almacén de playlists y favoritos.
 * Se guarda como JSON en una clave de preferencias, ya que DataStore
 * Preferences solo admite tipos primitivos.
 */
class SettingsStore(private val context: Context) {

    private companion object {
        val KEY_PLAYLISTS = stringPreferencesKey("playlists_json")
        val KEY_FAVORITES = stringPreferencesKey("favorites_json")
        val KEY_LRC_MAP = stringPreferencesKey("lrc_map_json")
        val KEY_THEME = stringPreferencesKey("app_theme")
        val KEY_APP_ICON = stringPreferencesKey("app_icon")
        val KEY_ICON_STYLE = stringPreferencesKey("icon_style")
        val KEY_CUSTOM_COVERS = stringPreferencesKey("custom_covers_json")
        val KEY_FAVORITE_ORDER = stringPreferencesKey("favorite_order_json")
        val KEY_PLAYLIST_COVERS = stringPreferencesKey("playlist_covers_json")
        val KEY_ALBUM_COVERS = stringPreferencesKey("album_covers_json")
        val KEY_LOCAL_ARTIST_META =
            stringPreferencesKey("local_artist_meta_json")
        val KEY_PLAYLIST_COVER_URLS = stringPreferencesKey("playlist_cover_urls_json")
        val KEY_SHARE_WARNING_SEEN = booleanPreferencesKey("share_warning_seen")
        val KEY_PLAYLIST_PLAY_COUNTS = stringPreferencesKey("playlist_play_counts_json")
        val KEY_CUSTOM_METADATA = stringPreferencesKey("custom_metadata_json")
        val KEY_DISMISSED_UPDATE = stringPreferencesKey("dismissed_update_version")
        val KEY_LAST_UPDATE_CHECK = longPreferencesKey("last_update_check_ms")
        val KEY_UPDATE_SNOOZED_AT = longPreferencesKey("update_snoozed_at_ms")
        val KEY_PENDING_NEWS_VERSION = stringPreferencesKey("pending_news_version")
        val KEY_PENDING_NEWS_TEXT = stringPreferencesKey("pending_news_text")
        val KEY_LAST_PLAYBACK = stringPreferencesKey("last_playback_json")
        val KEY_DAILY_PLAYLIST = stringPreferencesKey("daily_playlist_json")
        val KEY_THEME_BEFORE_HALLOWEEN = stringPreferencesKey("theme_before_halloween")
        val KEY_HIDDEN_FOLDERS = stringPreferencesKey("hidden_folders_json")
        val KEY_INCLUDED_FOLDERS = stringPreferencesKey("included_folders_json")
        val KEY_HIDE_FOLDER_DIALOG_DISMISSED =
            booleanPreferencesKey("hide_folder_dialog_dismissed")
        val KEY_THEME_BEFORE_CHRISTMAS = stringPreferencesKey("theme_before_christmas")
        val KEY_ISLAND_ENABLED = booleanPreferencesKey("island_enabled")
        val KEY_ISLAND_APPEARANCE = stringPreferencesKey("island_appearance")
        val KEY_COMET_ENABLED = booleanPreferencesKey("comet_enabled")
        val KEY_AURAL_LIGHT_COLOR = stringPreferencesKey("aural_light_color")
        // Fundido entre canciones (crossfade): apagado por defecto, 5 s.
        val KEY_CROSSFADE_ENABLED = booleanPreferencesKey("crossfade_enabled")
        val KEY_CROSSFADE_SECONDS = intPreferencesKey("crossfade_seconds")
        val KEY_SKIP_FADE_ENABLED = booleanPreferencesKey("skip_fade_enabled")
        val KEY_VISUAL_CROSSFADE_ENABLED =
            booleanPreferencesKey("visual_crossfade_enabled")
        // Mezcla DJ: tempo + bajos. Apagada por defecto.
        val KEY_DJ_MIX_ENABLED = booleanPreferencesKey("dj_mix_enabled")
        val KEY_BATTERY_SAVER_PLAYBACK =
            booleanPreferencesKey("battery_saver_playback")
        // Calidad de descarga de YouTube: "data_saver" (48 Kbps) o
        // "quality" (128 Kbps). Ahorro por defecto.
        val KEY_DOWNLOAD_QUALITY = stringPreferencesKey("download_quality")
        // Preguntar siempre la calidad antes de descargar una
        // canción suelta. Encendido por defecto: es el
        // comportamiento actual y el que Dahel aprobó; al
        // apagarlo, la descarga individual usa la calidad
        // general guardada sin menú y las de varias canciones
        // siguen preguntando como siempre.
        val KEY_ASK_DOWNLOAD_QUALITY =
            booleanPreferencesKey("ask_download_quality")
        // Streaming (1.3.0): calidad, solo Wi-Fi, aviso de datos ya
        // mostrado y registro persistente de canciones online.
        val KEY_STREAMING_QUALITY = stringPreferencesKey("streaming_quality")
        // Formato de streaming: "m4a" por defecto u "opus" si el
        // usuario lo elige. Las descargas no usan esta clave.
        val KEY_STREAMING_FORMAT = stringPreferencesKey("streaming_format")
        val KEY_STREAMING_WIFI_ONLY = booleanPreferencesKey("streaming_wifi_only")
        val KEY_STREAMING_DATA_NOTICE_SEEN = booleanPreferencesKey("streaming_data_notice_seen")
        val KEY_DATA_SAVER_ENABLED = booleanPreferencesKey("data_saver_enabled")
        val KEY_ONLINE_VPN_NOTICE_SEEN = booleanPreferencesKey("online_vpn_notice_seen")
        val KEY_PARTY_VPN_NOTICE_SEEN = booleanPreferencesKey("party_vpn_notice_seen")
        val KEY_ONLINE_SONGS = stringPreferencesKey("online_songs_json")
        val KEY_RADIO_STATIONS = stringPreferencesKey("radio_stations_json")
        val KEY_PODCAST_SHOWS = stringPreferencesKey("podcast_shows_json")
        val KEY_PODCAST_PROGRESS = stringPreferencesKey("podcast_progress_json")
        val KEY_PODCAST_DOWNLOADS = stringPreferencesKey("podcast_downloads_json")
        // Caché de feeds RSS (validadores + episodios) para la
        // descarga condicional: no bajar el feed entero si no
        // cambió desde la última vez.
        val KEY_PODCAST_FEED_CACHE = stringPreferencesKey("podcast_feed_cache_json")
        val KEY_SAVED_ONLINE_PLAYLISTS = stringPreferencesKey("saved_online_playlists_json")
        val KEY_PLAYLIST_DOWNLOADS = stringPreferencesKey("playlist_downloads_json")
        // BPM por canción (songId -> BPM real): análisis en segundo plano.
        val KEY_BPM_MAP = stringPreferencesKey("bpm_map_json")
        val KEY_LYRIC_OFFSET_MAP = stringPreferencesKey("lyric_offset_map_json")
        val KEY_LYRIC_GLOW_ENABLED =
            booleanPreferencesKey("lyric_glow_enabled")
        // Destello aproximado sobre letra por línea (1.6.0):
        // estimación palabra por palabra cuando no hay
        // sincronía real. Encendido por defecto (Dahel).
        val KEY_LYRIC_APPROX_GLOW_ENABLED =
            booleanPreferencesKey("lyric_approx_glow_enabled")
        // Resolución elegida del video de letra (ancho en px).
        val KEY_LYRIC_VIDEO_RESOLUTION =
            intPreferencesKey("lyric_video_resolution")
        // Tamaño de la letra del Aural Short (% sobre el de
        // siempre, 70-140; se regula en la hoja con vista
        // previa y se recuerda entre usos).
        val KEY_LYRIC_VIDEO_FONT_PERCENT =
            intPreferencesKey("lyric_video_font_percent")
        // Tamaño de la letra en la vista detallada (sp de la
        // línea activa; botón AA).
        val KEY_LYRIC_FONT_SIZE =
            intPreferencesKey("lyric_font_size_sp")
        // Fuente de letra elegida (1.5.2): "auto" o el id de
        // un proveedor. Global, para todas las canciones.
        val KEY_LYRIC_SOURCE =
            stringPreferencesKey("lyric_source")
        // Intentos de búsqueda de letra que ya dieron vacío o
        // timeout (1.5.3): songId -> ámbitos ("auto", "word" o
        // el id de una fuente). Guardado en disco para no
        // re-buscar solo cada vez que se abre la app; solo una
        // búsqueda manual lo reintenta.
        val KEY_LYRIC_SEARCH_STATE =
            stringPreferencesKey("lyric_search_state_json")
        // Traducción automática de letras (reestructuración
        // de Ajustes): apagada por defecto.
        val KEY_AUTO_TRANSLATE_LYRICS =
            booleanPreferencesKey("lyric_auto_translate")
        // Orden de Canciones (1.5.2): "criterio|normal|inv"
        // en el formato de SongsSort.encode.
        val KEY_SONGS_SORT =
            stringPreferencesKey("songs_sort")
        // Orden de Artistas (1.5.2): mismo formato, en el de
        // ArtistsSort.encode. Clave propia: cada lista
        // recuerda su orden sin pisar el de las demás.
        val KEY_ARTISTS_SORT =
            stringPreferencesKey("artists_sort")
        // Orden de Álbumes (1.5.2): AlbumsSort.encode.
        val KEY_ALBUMS_SORT =
            stringPreferencesKey("albums_sort")
        // Orden POR DEFECTO de cada lista (reestructuración
        // de Ajustes): solo se usa cuando la lista no tiene
        // orden propio guardado; null = el de siempre (A-Z).
        val KEY_DEFAULT_SONGS_SORT =
            stringPreferencesKey("default_songs_sort")
        val KEY_DEFAULT_ARTISTS_SORT =
            stringPreferencesKey("default_artists_sort")
        val KEY_DEFAULT_ALBUMS_SORT =
            stringPreferencesKey("default_albums_sort")
        // Vista de letra integrada en el Now Playing: se
        // recuerda si quedó abierta al salir de él.
        val KEY_NP_LYRICS_MODE =
            booleanPreferencesKey("np_lyrics_mode")
        // v1.0.8: orden de pestañas de la biblioteca + aura de la isla.
        val KEY_TAB_ORDER = stringPreferencesKey("library_tab_order")
        // v1.1.0: despertador (JSON de AlarmConfig).
        val KEY_ALARM = stringPreferencesKey("alarm_json")

        // Perfil: nombre, cumpleaños (solo día y mes, sin año)
        // y foto (URI del recorte guardado en archivos de la app).
        val KEY_USER_NAME = stringPreferencesKey("user_name")
        val KEY_BIRTHDAY = stringPreferencesKey("birthday_md")
        val KEY_PROFILE_PHOTO = stringPreferencesKey("profile_photo")
        // «Tu mood»: estado elegido en la página mood o en
        // Perfil (misma fuente). Ausente/desconocido =
        // Automático, el valor seguro.
        val KEY_AURAL_MOOD = stringPreferencesKey("aural_mood")
        // Moods personalizados (JSON): nombre, descripción
        // libre e icono del set existente, con id estable.
        val KEY_CUSTOM_MOODS =
            stringPreferencesKey("custom_moods_json")
        val KEY_PROFILE_ASKED = booleanPreferencesKey("profile_asked")
        val KEY_BIRTHDAY_SHOWN = stringPreferencesKey("birthday_shown_date")
        val KEY_REMINDERS_ENABLED =
            booleanPreferencesKey("reminders_enabled")
        val KEY_BEST_STREAK = intPreferencesKey("best_streak")
        val KEY_STREAK_ANCHOR_DAY =
            stringPreferencesKey("streak_anchor_day")
        val KEY_STREAK_ANCHOR_VALUE =
            intPreferencesKey("streak_anchor_value")
        val KEY_LAST_REMINDER_DATE =
            stringPreferencesKey("last_reminder_date")
        val KEY_LAST_REMINDER_SENT_MS =
            longPreferencesKey("last_reminder_sent_ms")
        val KEY_IGNORED_REMINDERS =
            intPreferencesKey("ignored_reminders")
        val KEY_REMINDER_SILENCE_UNTIL =
            stringPreferencesKey("reminder_silence_until")
        val KEY_LAST_APP_OPEN_MS =
            longPreferencesKey("last_app_open_ms")
        val KEY_REMINDER_VARIANTS =
            stringPreferencesKey("reminder_variants_json")
        val KEY_REMINDER_CASE_DATES =
            stringPreferencesKey("reminder_case_dates_json")

        // Novedades: funciones vistas y última versión anunciada.
        // La clave lleva v2 porque la primera versión de esta función
        // guardaba la versión en silencio sin mostrar nunca el modal.
        val KEY_SEEN_FEATURES = stringSetPreferencesKey("seen_features")
        val KEY_LAST_NEWS_VERSION = stringPreferencesKey("last_news_version_v2")

        // Estadísticas anónimas (1.6.0): interruptor (encendido
        // por defecto), UUID aleatorio de la instalación —solo
        // nace si el interruptor está encendido y toca enviar—,
        // día del último ping con éxito, intentos del día y
        // caché del resumen público de Tendencias (6 h). Nada
        // de esto entra en el respaldo: el UUID es de ESTA
        // instalación y no viaja a otro teléfono.
        val KEY_ANONYMOUS_STATS_ENABLED =
            booleanPreferencesKey("anonymous_stats_enabled")
        val KEY_ANONYMOUS_STATS_UUID =
            stringPreferencesKey("anonymous_stats_uuid")
        val KEY_ANONYMOUS_STATS_SENT_DATE =
            stringPreferencesKey("anonymous_stats_sent_date")
        val KEY_ANONYMOUS_STATS_ATTEMPTS_DATE =
            stringPreferencesKey("anonymous_stats_attempts_date")
        val KEY_ANONYMOUS_STATS_ATTEMPTS =
            intPreferencesKey("anonymous_stats_attempts")
        val KEY_ANONYMOUS_STATS_TRENDS_JSON =
            stringPreferencesKey("anonymous_stats_trends_json")
        val KEY_ANONYMOUS_STATS_TRENDS_MS =
            longPreferencesKey("anonymous_stats_trends_ms")

        // Artistas afiliados (1.7.0): seguir vive SOLO en
        // el teléfono (claves "afiliado:<slug>"), sin
        // envíos. Última huella vista por afiliado para el
        // punto teal de novedad.
        val KEY_FOLLOWED_ARTISTS =
            stringPreferencesKey("followed_artists_json")
        val KEY_ARTIST_LAST_SEEN =
            stringPreferencesKey("artist_last_seen_json")
        // Metadatos de seguidos (nombre, tipo, foto, url)
        // para listar y reabrir perfiles desde Ajustes.
        val KEY_FOLLOWED_ARTIST_META =
            stringPreferencesKey("followed_artist_meta_json")
    }

    /** Flujo reactivo de playlists del usuario. */
    val playlists: Flow<List<Playlist>> = context.dataStore.data.map { prefs ->
        decodePlaylists(prefs[KEY_PLAYLISTS])
    }

    /** Flujo reactivo del conjunto de canciones favoritas. */
    val favorites: Flow<Set<Long>> = context.dataStore.data.map { prefs ->
        decodeFavorites(prefs[KEY_FAVORITES])
    }

    /**
     * Orden de favoritos elegido por el usuario (drag en la lista).
     * La pertenencia sigue viviendo en el conjunto de favoritos: los
     * favoritos que aún no están en esta lista van al final, en orden
     * de biblioteca, así ningún favorito se pierde al migrar.
     */
    val favoriteOrder: Flow<List<Long>> = context.dataStore.data.map { prefs ->
        decodeFavoriteOrder(prefs[KEY_FAVORITE_ORDER])
    }

    /** Fotos de playlists creadas: playlistId -> URI de la foto. */
    val playlistCovers: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        decodePlaylistCovers(prefs[KEY_PLAYLIST_COVERS])
    }

    suspend fun setPlaylistCover(playlistId: String, coverUri: String) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylistCovers(prefs[KEY_PLAYLIST_COVERS]).toMutableMap()
            if (coverUri.isBlank()) {
                current.remove(playlistId)
            } else {
                current[playlistId] = coverUri
            }
            prefs[KEY_PLAYLIST_COVERS] = encodePlaylistCovers(current)
        }
    }

    /** Dirección original de la foto de cada playlist (para compartirla). */
    val playlistCoverUrls: Flow<Map<String, String>> = context.dataStore.data.map { prefs ->
        decodePlaylistCovers(prefs[KEY_PLAYLIST_COVER_URLS])
    }

    suspend fun setPlaylistCoverUrl(playlistId: String, coverUrl: String) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylistCovers(prefs[KEY_PLAYLIST_COVER_URLS]).toMutableMap()
            if (coverUrl.isBlank()) {
                current.remove(playlistId)
            } else {
                current[playlistId] = coverUrl
            }
            prefs[KEY_PLAYLIST_COVER_URLS] = encodePlaylistCovers(current)
        }
    }

    /** Aviso de datos incompletos ya mostrado al compartir. */
    val shareWarningSeen: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SHARE_WARNING_SEEN] ?: false
    }

    suspend fun setShareWarningSeen() {
        context.dataStore.edit { prefs ->
            prefs[KEY_SHARE_WARNING_SEEN] = true
        }
    }

    /** Reproducciones por playlist: playlistId -> veces que se puso a sonar. */
    val playlistPlayCounts: Flow<Map<String, Long>> = context.dataStore.data.map { prefs ->
        decodePlaylistPlayCounts(prefs[KEY_PLAYLIST_PLAY_COUNTS])
    }

    /** Suma una reproducción a la playlist indicada. */
    suspend fun incrementPlaylistPlayCount(playlistId: String) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylistPlayCounts(prefs[KEY_PLAYLIST_PLAY_COUNTS]).toMutableMap()
            current[playlistId] = (current[playlistId] ?: 0L) + 1L
            prefs[KEY_PLAYLIST_PLAY_COUNTS] = encodePlaylistPlayCounts(current)
        }
    }

    // ------------------------- Playlists -------------------------

    /** Crea una playlist vacía con el nombre indicado. */
    /** Tema seleccionado de la app (BOSQUE por defecto). */
    val appTheme: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_THEME] ?: "BOSQUE"
    }

    suspend fun setAppTheme(themeName: String) {
        // Espejo síncrono de arranque al momento (StartupPrefs).
        StartupPrefs.putTheme(context, themeName)
        context.dataStore.edit { prefs ->
            prefs[KEY_THEME] = themeName
        }
    }

    /** Color del icono de la app (id de AuralAppIcon). */
    val appIcon: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_APP_ICON] ?: "classic"
    }

    suspend fun setAppIcon(iconId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_APP_ICON] = iconId
        }
    }

    /** Estilo de iconos (id de AuralIconStyle). */
    val iconStyle: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ICON_STYLE] ?: "lucide"
    }

    suspend fun setIconStyle(styleId: String) {
        // Espejo síncrono de arranque al momento (StartupPrefs).
        StartupPrefs.putIconStyle(context, styleId)
        context.dataStore.edit { prefs ->
            prefs[KEY_ICON_STYLE] = styleId
        }
    }

    // ------------------------- Tema de temporada (auto-aplicado) -------------------------

    /**
     * Auto-aplicado del tema Halloween. Se llama una vez por arranque desde
     * MainActivity, antes de pintar:
     * - Dentro de la ventana (27-oct..1-nov): la PRIMERA vez activa
     *   HALLOWEEN, guardando el tema previo en theme_before_halloween y
     *   marcando el flag halloween_applied_<año>. Si el usuario luego elige
     *   otro tema en el picker, se respeta: no se re-aplica.
     * - Fuera de la ventana: si el tema activo es HALLOWEEN, restaura el
     *   tema previo (o Aural Classic si no hay).
     * (El tema se guarda como nombre del enum; se usa el literal para no
     * acoplar la capa de datos con ui.theme.)
     */
    suspend fun runSeasonalAutoTheme(isHalloweenWindow: Boolean, year: Int) {
        // En DEBUG el tema se elige a mano: sin auto-aplicado ni restauración.
        if (com.aural.player.BuildConfig.DEBUG) return
        context.dataStore.edit { prefs ->
            val appliedKey = booleanPreferencesKey("halloween_applied_$year")
            val current = prefs[KEY_THEME] ?: "BOSQUE"
            if (isHalloweenWindow) {
                if (prefs[appliedKey] != true) {
                    if (current != "HALLOWEEN") {
                        prefs[KEY_THEME_BEFORE_HALLOWEEN] = current
                    }
                    prefs[KEY_THEME] = "HALLOWEEN"
                    prefs[appliedKey] = true
                }
            } else if (current == "HALLOWEEN") {
                prefs[KEY_THEME] = prefs[KEY_THEME_BEFORE_HALLOWEEN] ?: "BOSQUE"
                prefs.remove(KEY_THEME_BEFORE_HALLOWEEN)
            }
        }
    }

    // ------------------------- Tema de temporada: Navidad (v1.0.7) -------------------------

    /**
     * Auto-aplicado del tema Navidad. Mismo patrón que Halloween:
     * - Dentro de la ventana (5-dic..26-dic): la PRIMERA vez activa
     *   CHRISTMAS, guardando el tema previo en theme_before_christmas y
     *   marcando el flag christmas_applied_<año>. Si el usuario luego elige
     *   otro tema en el picker, se respeta: no se re-aplica.
     * - Fuera de la ventana: si el tema activo es CHRISTMAS, restaura el
     *   tema previo (o Aural Classic si no hay).
     */
    suspend fun runChristmasAutoTheme(isChristmasWindow: Boolean, year: Int) {
        // En DEBUG el tema se elige a mano: sin auto-aplicado ni restauración.
        if (com.aural.player.BuildConfig.DEBUG) return
        context.dataStore.edit { prefs ->
            val appliedKey = booleanPreferencesKey("christmas_applied_$year")
            val current = prefs[KEY_THEME] ?: "BOSQUE"
            if (isChristmasWindow) {
                if (prefs[appliedKey] != true) {
                    if (current != "CHRISTMAS") {
                        prefs[KEY_THEME_BEFORE_CHRISTMAS] = current
                    }
                    prefs[KEY_THEME] = "CHRISTMAS"
                    prefs[appliedKey] = true
                }
            } else if (current == "CHRISTMAS") {
                prefs[KEY_THEME] = prefs[KEY_THEME_BEFORE_CHRISTMAS] ?: "BOSQUE"
                prefs.remove(KEY_THEME_BEFORE_CHRISTMAS)
            }
        }
    }

    /** Portadas personalizadas: songId -> URL de portada. */
    /** Última versión descartada con "Más tarde" (no se vuelve a avisar). */
    val dismissedUpdateVersion: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_DISMISSED_UPDATE]
    }

    suspend fun setDismissedUpdateVersion(version: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DISMISSED_UPDATE] = version
        }
    }

    /** Momento del último chequeo automático (milisegundos). */
    val lastUpdateCheckMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_UPDATE_CHECK] ?: 0L
    }

    /** Cuándo se pulsó «Más tarde» sin silenciar la versión (reavisa a los 3 días). */
    val updateSnoozedAtMs: Flow<Long> = context.dataStore.data.map { prefs ->
        prefs[KEY_UPDATE_SNOOZED_AT] ?: 0L
    }

    suspend fun setUpdateSnoozedAtMs(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_UPDATE_SNOOZED_AT] = millis
        }
    }

    /** Novedades de la actualización ofrecida (para el modal
     *  tras instalar esa misma versión). */
    val pendingNews: Flow<Pair<String, String>?> =
        context.dataStore.data.map { prefs ->
            val version = prefs[KEY_PENDING_NEWS_VERSION]
            val text = prefs[KEY_PENDING_NEWS_TEXT]
            if (version != null && text != null) version to text
            else null
        }

    suspend fun setPendingNews(version: String, text: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_PENDING_NEWS_VERSION] = version
            prefs[KEY_PENDING_NEWS_TEXT] = text
        }
    }

    suspend fun setLastUpdateCheckMs(millis: Long) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_UPDATE_CHECK] = millis
        }
    }

    // ------------------------- Última reproducción -------------------------

    /** Última canción que sonó + la cola que tenía en ese momento. */
    data class LastPlayback(
        val songId: Long,
        val queueIds: List<Long>,
        val positionMs: Long = 0L
    )

    /** Flujo reactivo de la última reproducción guardada (null si no hay). */
    val lastPlayback: Flow<LastPlayback?> = context.dataStore.data.map { prefs ->
        decodeLastPlayback(prefs[KEY_LAST_PLAYBACK])
    }

    /** Guarda la última canción y su cola (se llama al cambiar de tema). */
    suspend fun setLastPlayback(
        songId: Long,
        queueIds: List<Long>,
        positionMs: Long = 0L
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_PLAYBACK] = encodeLastPlayback(songId, queueIds, positionMs)
        }
    }

    val customCovers: Flow<Map<Long, String>> = context.dataStore.data.map { prefs ->
        decodeCovers(prefs[KEY_CUSTOM_COVERS]).filterValues { isCoverValueUsable(it) }
    }

    /**
     * Una portada guardada como archivo local solo vale si el archivo existe:
     * tras reinstalar o restaurar un respaldo, la ruta puede apuntar a un
     * archivo que ya no está; en ese caso la entrada se ignora y la canción
     * muestra su portada del álbum. Enlaces y URIs de contenido se
     * conservan tal cual (los resuelve Coil).
     */
    private fun isCoverValueUsable(value: String): Boolean {
        return try {
            when {
                value.startsWith("file://") -> File(value.removePrefix("file://")).exists()
                value.startsWith("/") -> File(value).exists()
                else -> true
            }
        } catch (e: Exception) {
            true
        }
    }

    suspend fun setCustomCover(songId: Long, coverUrl: String) {
        context.dataStore.edit { prefs ->
            val current = decodeCovers(prefs[KEY_CUSTOM_COVERS]).toMutableMap()
            if (coverUrl.isBlank()) {
                current.remove(songId)
            } else {
                current[songId] = coverUrl
            }
            prefs[KEY_CUSTOM_COVERS] = encodeCovers(current)
        }
        // Al quitar la portada, borrar también su archivo local (v1.2.0).
        if (coverUrl.isBlank()) {
            SongCoverStore.deleteCover(context, songId)
        }
    }

    /**
     * Foto propia de cada álbum (1.5.2): albumCoverKey
     * (albumId + nombre, la identidad del agrupado) -> ruta local
     * o enlace. Solo es la portada del álbum: no se incrusta en
     * los archivos ni toca la portada de ninguna canción. Como
     * las portadas de canción, una ruta local cuyo archivo ya no
     * existe (reinstalación/respaldo) se ignora.
     */
    val albumCovers: Flow<Map<String, String>> =
        context.dataStore.data.map { prefs ->
            decodePlaylistCovers(prefs[KEY_ALBUM_COVERS])
                .filterValues { it.isNotBlank() && isCoverValueUsable(it) }
        }

    /** Pone (o quita, con [coverUri] vacío) la foto de esas claves. */
    suspend fun setAlbumCover(keys: Collection<String>, coverUri: String) {
        if (keys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current =
                decodePlaylistCovers(prefs[KEY_ALBUM_COVERS]).toMutableMap()
            for (key in keys) {
                if (coverUri.isBlank()) current.remove(key)
                else current[key] = coverUri
            }
            prefs[KEY_ALBUM_COVERS] = encodePlaylistCovers(current)
        }
        if (coverUri.isBlank()) {
            keys.forEach { SongCoverStore.deleteAlbumCover(context, it) }
        }
    }

    /**
     * La foto sigue al álbum renombrado: mueve el valor de las
     * claves viejas a las nuevas (el albumId de MediaStore puede
     * cambiar al re-indexar, y un álbum puede quedar en más de un
     * grupo si alguna canción solo se pudo renombrar en la app).
     * Sin foto previa no hace nada.
     */
    suspend fun migrateAlbumCover(
        oldKeys: Collection<String>, newKeys: Collection<String>
    ) {
        if (newKeys.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current =
                decodePlaylistCovers(prefs[KEY_ALBUM_COVERS]).toMutableMap()
            val value = oldKeys.firstNotNullOfOrNull { current[it] }
                ?.takeIf { it.isNotBlank() } ?: return@edit
            oldKeys.forEach { current.remove(it) }
            newKeys.forEach { current[it] = value }
            prefs[KEY_ALBUM_COVERS] = encodePlaylistCovers(current)
        }
    }

    /** Metadatos personalizados: songId -> "título|artista|álbum". */
    val customMetadata: Flow<Map<Long, Triple<String, String, String>>> =
        context.dataStore.data.map { prefs ->
            decodeMetadata(prefs[KEY_CUSTOM_METADATA])
        }

    suspend fun setCustomMetadata(songId: Long, title: String, artist: String, album: String) {
        context.dataStore.edit { prefs ->
            val current = decodeMetadata(prefs[KEY_CUSTOM_METADATA]).toMutableMap()
            if (title.isBlank() && artist.isBlank() && album.isBlank()) {
                current.remove(songId)
            } else {
                current[songId] = Triple(title, artist, album)
            }
            prefs[KEY_CUSTOM_METADATA] = encodeMetadata(current)
        }
    }

    private fun decodeMetadata(json: String?): Map<Long, Triple<String, String, String>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(json)
            val map = mutableMapOf<Long, Triple<String, String, String>>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val id = k.toLongOrNull() ?: continue
                val parts = obj.optString(k).split("|", limit = 3)
                if (parts.size == 3) {
                    map[id] = Triple(parts[0], parts[1], parts[2])
                }
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun encodeMetadata(map: Map<Long, Triple<String, String, String>>): String {
        val obj = org.json.JSONObject()
        for ((k, v) in map) {
            obj.put(k.toString(), "${v.first}|${v.second}|${v.third}")
        }
        return obj.toString()
    }

    private fun decodeCovers(json: String?): Map<Long, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(json)
            val map = mutableMapOf<Long, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k.toLongOrNull() ?: continue] = obj.optString(k)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun decodeFavoriteOrder(json: String?): List<Long> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getLong(it) }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun decodePlaylistCovers(json: String?): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(json)
            val map = mutableMapOf<String, String>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optString(k)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun encodePlaylistCovers(map: Map<String, String>): String {
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun decodeLastPlayback(json: String?): LastPlayback? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
            val songId = obj.optLong("song", -1L)
            if (songId < 0L) return null
            val arr = obj.optJSONArray("queue") ?: return null
            val ids = (0 until arr.length()).map { arr.getLong(it) }
            LastPlayback(songId, ids, obj.optLong("positionMs", 0L))
        } catch (e: Exception) {
            null
        }
    }

    private fun encodeLastPlayback(
        songId: Long,
        queueIds: List<Long>,
        positionMs: Long = 0L
    ): String {
        val obj = JSONObject()
        obj.put("song", songId)
        obj.put("queue", JSONArray(queueIds))
        obj.put("positionMs", positionMs)
        return obj.toString()
    }

    private fun decodePlaylistPlayCounts(json: String?): Map<String, Long> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = org.json.JSONObject(json)
            val map = mutableMapOf<String, Long>()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                map[k] = obj.optLong(k)
            }
            map
        } catch (e: Exception) {
            emptyMap()
        }
    }

    private fun encodePlaylistPlayCounts(map: Map<String, Long>): String {
        val obj = org.json.JSONObject()
        map.forEach { (k, v) -> obj.put(k, v) }
        return obj.toString()
    }

    private fun encodeCovers(map: Map<Long, String>): String {
        val obj = org.json.JSONObject()
        for ((k, v) in map) obj.put(k.toString(), v)
        return obj.toString()
    }

    suspend fun createPlaylist(name: String): String {
        val id = "pl_${System.currentTimeMillis()}"
        mutatePlaylists { list ->
            if (list.none { it.name.equals(name, ignoreCase = true) }) {
                list + Playlist(id, name.trim(), emptyList())
            } else list
        }
        return id
    }

    /** Renombra una playlist existente. */
    /** Fija canciones y entradas por resolver de una playlist (importación). */
    suspend fun setPlaylistEntries(
        id: String,
        songIds: List<Long>,
        unavailable: List<UnavailableSong>
    ) = mutatePlaylists { list ->
        list.map {
            if (it.id == id) {
                it.copy(songIds = songIds, unavailable = unavailable)
            } else it
        }
    }

    /** Actualiza solo las entradas por resolver de una playlist. */
    suspend fun setPlaylistUnavailable(
        id: String,
        unavailable: List<UnavailableSong>
    ) = mutatePlaylists { list ->
        list.map { if (it.id == id) it.copy(unavailable = unavailable) else it }
    }

    suspend fun renamePlaylist(id: String, newName: String) = mutatePlaylists { list ->
        list.map { if (it.id == id) it.copy(name = newName.trim()) else it }
    }

    /** Elimina una playlist completa. */
    suspend fun deletePlaylist(id: String) = mutatePlaylists { list ->
        list.filterNot { it.id == id }
    }

    /** Añade una canción al final de la playlist (sin duplicarla). */
    suspend fun addToPlaylist(playlistId: String, songId: Long) = mutatePlaylists { list ->
        list.map { pl ->
            if (pl.id == playlistId && pl.songIds.none { it == songId }) {
                pl.copy(songIds = pl.songIds + songId)
            } else pl
        }
    }

    /** Añade varias canciones al final de la playlist (sin duplicar). v1.0.7. */
    suspend fun addAllToPlaylist(playlistId: String, songIds: List<Long>) =
        mutatePlaylists { list ->
            list.map { pl ->
                if (pl.id == playlistId) {
                    val existing = pl.songIds.toSet()
                    pl.copy(songIds = pl.songIds + songIds.filterNot { it in existing })
                } else pl
            }
        }
    /** Quita una canción de la playlist. */
    suspend fun removeFromPlaylist(playlistId: String, songId: Long) = mutatePlaylists { list ->
        list.map { pl ->
            if (pl.id == playlistId) {
                pl.copy(songIds = pl.songIds.filterNot { it == songId })
            } else pl
        }
    }

    /** Reinserta una canción en su posición (deshacer
     *  «Eliminar de la lista»); si ya está, no duplica. */
    suspend fun insertIntoPlaylist(
        playlistId: String,
        songId: Long,
        index: Int
    ) = mutatePlaylists { list ->
        list.map { pl ->
            if (pl.id == playlistId &&
                pl.songIds.none { it == songId }
            ) {
                val ids = pl.songIds.toMutableList()
                ids.add(index.coerceIn(0, ids.size), songId)
                pl.copy(songIds = ids)
            } else pl
        }
    }

    /** Mueve una canción dentro de la playlist (reordenar). */
    suspend fun moveSongInPlaylist(playlistId: String, fromIndex: Int, toIndex: Int) = mutatePlaylists { list ->
        list.map { pl ->
            if (pl.id == playlistId) {
                val ids = pl.songIds.toMutableList()
                if (fromIndex in ids.indices && toIndex in ids.indices && fromIndex != toIndex) {
                    val songId = ids.removeAt(fromIndex)
                    ids.add(toIndex, songId)
                }
                pl.copy(songIds = ids)
            } else pl
        }
    }

    /** Sustituye el orden completo de una playlist (al soltar tras reordenar en local). */
    suspend fun setPlaylistSongs(playlistId: String, songIds: List<Long>) = mutatePlaylists { list ->
        list.map { pl ->
            if (pl.id == playlistId) pl.copy(songIds = songIds) else pl
        }
    }

    private suspend fun mutatePlaylists(block: (List<Playlist>) -> List<Playlist>) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylists(prefs[KEY_PLAYLISTS])
            prefs[KEY_PLAYLISTS] = encodePlaylists(block(current))
        }
    }

    // ------------------------- Playlist del día -------------------------

    /**
     * UNA sola "Playlist del día": { fecha (yyyy-MM-dd, hora local del
     * dispositivo), ids de canciones }. Al abrirse la app en un día
     * distinto al guardado se REGENERA y la anterior desaparece (sin
     * historial, sin versiones acumuladas). Solo sobrevive si el usuario
     * la guardó como permanente (copia estática en playlists normales).
     */
    data class DailyPlaylist(val date: String, val songIds: List<Long>)

    /** Flujo reactivo de la Playlist del día (null si aún no se generó). */
    val dailyPlaylist: Flow<DailyPlaylist?> = context.dataStore.data.map { prefs ->
        decodeDailyPlaylist(prefs[KEY_DAILY_PLAYLIST])
    }

    /** Guarda (o regenera) la Playlist del día con la fecha indicada. */
    suspend fun setDailyPlaylist(date: String, songIds: List<Long>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DAILY_PLAYLIST] = JSONObject()
                .put("date", date)
                .put("songs", JSONArray(songIds))
                .toString()
        }
    }

    private fun decodeDailyPlaylist(json: String?): DailyPlaylist? {
        if (json.isNullOrBlank()) return null
        return try {
            val obj = JSONObject(json)
            val ids = obj.getJSONArray("songs")
            DailyPlaylist(
                date = obj.getString("date"),
                songIds = (0 until ids.length()).map { i -> ids.getLong(i) }
            )
        } catch (_: Exception) { null }
    }

    // ------------------------- Favoritos -------------------------

    /** Alterna el estado de favorito de una canción. */
    suspend fun toggleFavorite(songId: Long) {
        context.dataStore.edit { prefs ->
            val current = decodeFavorites(prefs[KEY_FAVORITES]).toMutableSet()
            val order = decodeFavoriteOrder(prefs[KEY_FAVORITE_ORDER]).toMutableList()
            if (!current.add(songId)) {
                current.remove(songId)
                order.remove(songId)
            } else if (songId !in order && order.isNotEmpty()) {
                // Solo se alimenta el orden una vez el usuario ha
                // reordenado alguna vez; si no, manda el orden de biblioteca
                order.add(songId)
            }
            prefs[KEY_FAVORITES] = JSONArray(current.toList()).toString()
            prefs[KEY_FAVORITE_ORDER] = JSONArray(order).toString()
        }
    }

    /** Marca varias canciones como favoritas (sin quitar las que ya lo son). v1.0.7. */
    suspend fun addFavorites(songIds: List<Long>) {
        if (songIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeFavorites(prefs[KEY_FAVORITES]).toMutableSet()
            current.addAll(songIds)
            prefs[KEY_FAVORITES] = JSONArray(current.toList()).toString()
        }
    }

    /** Quita varias canciones de favoritos (con su orden). v1.0.9. */
    suspend fun removeFavorites(songIds: Collection<Long>) {
        if (songIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeFavorites(prefs[KEY_FAVORITES]).toMutableSet()
            val order = decodeFavoriteOrder(prefs[KEY_FAVORITE_ORDER]).toMutableList()
            current.removeAll(songIds)
            order.removeAll(songIds)
            prefs[KEY_FAVORITES] = JSONArray(current.toList()).toString()
            prefs[KEY_FAVORITE_ORDER] = JSONArray(order).toString()
        }
    }

    /** Restaura favoritas quitadas (deshacer), cada una
     *  en su posición del orden si había orden guardado. */
    suspend fun restoreFavorites(
        entries: List<Pair<Long, Int>>
    ) {
        if (entries.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current =
                decodeFavorites(prefs[KEY_FAVORITES]).toMutableSet()
            val order =
                decodeFavoriteOrder(prefs[KEY_FAVORITE_ORDER])
                    .toMutableList()
            val hadOrder = order.isNotEmpty()
            for ((songId, index) in entries.sortedBy { it.second }) {
                current.add(songId)
                if (hadOrder && songId !in order) {
                    order.add(
                        index.coerceIn(0, order.size), songId
                    )
                }
            }
            prefs[KEY_FAVORITES] =
                JSONArray(current.toList()).toString()
            prefs[KEY_FAVORITE_ORDER] = JSONArray(order).toString()
        }
    }

    /**
     * Migra la identidad de una canción online recién
     * descargada a su id local: la favorita pasa del id
     * negativo al local en la misma posición del orden, las
     * playlists que contenían el id online quedan con el
     * local sin duplicar, y la letra guardada, su ajuste de
     * sincronía y el estado de búsqueda viajan con ella
     * (1.5.3: antes la letra quedaba huérfana bajo el id
     * online y la descargada la buscaba de nuevo). Si el id
     * local ya tenía letra o ajuste propios, mandan los
     * suyos; el estado de búsqueda se une.
     */
    suspend fun migrateSongIdentity(fromId: Long, toId: Long) {
        if (fromId == toId) return
        context.dataStore.edit { prefs ->
            val favs = decodeFavorites(prefs[KEY_FAVORITES]).toMutableSet()
            if (favs.remove(fromId)) favs.add(toId)
            val order = decodeFavoriteOrder(prefs[KEY_FAVORITE_ORDER]).toMutableList()
            val idx = order.indexOf(fromId)
            if (idx >= 0) {
                if (toId in order) order.removeAt(idx) else order[idx] = toId
            }
            prefs[KEY_FAVORITES] = JSONArray(favs.toList()).toString()
            prefs[KEY_FAVORITE_ORDER] = JSONArray(order).toString()
            val lrc = decodeLrcMap(prefs[KEY_LRC_MAP]).toMutableMap()
            val fromLrc = lrc.remove(fromId)
            if (fromLrc != null && toId !in lrc) lrc[toId] = fromLrc
            prefs[KEY_LRC_MAP] = JSONObject(
                lrc.mapKeys { it.key.toString() } as Map<String, String>
            ).toString()
            val offsets = decodeLyricOffsetMap(
                prefs[KEY_LYRIC_OFFSET_MAP]
            ).toMutableMap()
            val fromOffset = offsets.remove(fromId)
            if (fromOffset != null && toId !in offsets) {
                offsets[toId] = fromOffset
            }
            prefs[KEY_LYRIC_OFFSET_MAP] = encodeLyricOffsetMap(offsets)
            val searchStates = decodeLyricSearchStates(
                prefs[KEY_LYRIC_SEARCH_STATE]
            ).toMutableMap()
            val fromStates = searchStates.remove(fromId)
            if (!fromStates.isNullOrEmpty()) {
                searchStates[toId] =
                    (searchStates[toId].orEmpty() + fromStates)
            }
            prefs[KEY_LYRIC_SEARCH_STATE] =
                encodeLyricSearchStates(searchStates)
        }
        mutatePlaylists { list ->
            list.map { pl ->
                if (fromId in pl.songIds) {
                    pl.copy(
                        songIds = pl.songIds
                            .map { if (it == fromId) toId else it }
                            .distinct()
                    )
                } else pl
            }
        }
    }

    /** Quita varias canciones de TODAS las playlists. v1.0.9. */
    suspend fun removeSongsFromAllPlaylists(songIds: Collection<Long>) =
        mutatePlaylists { list ->
            list.map { pl ->
                pl.copy(songIds = pl.songIds.filterNot { it in songIds })
            }
        }

    /** Guarda el orden completo de favoritos (la UI reordena en local y confirma al soltar). */
    suspend fun setFavoriteOrder(songIds: List<Long>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_FAVORITE_ORDER] = JSONArray(songIds).toString()
        }
    }

    // ------------------------- Codificación JSON -------------------------

    private fun encodePlaylists(list: List<Playlist>): String {
        val arr = JSONArray()
        list.forEach { pl ->
            arr.put(
                JSONObject()
                    .put("id", pl.id)
                    .put("name", pl.name)
                    .put("songs", JSONArray(pl.songIds))
                    .put(
                        "unavailable",
                        JSONArray().apply {
                            pl.unavailable.forEach { entry ->
                                put(
                                    JSONObject()
                                        .put("title", entry.title)
                                        .put("artist", entry.artist)
                                        .put("album", entry.album)
                                        .put("durationMs", entry.durationMs)
                                        .put("position", entry.position)
                                        .put(
                                            "candidateVideoId",
                                            entry.candidateVideoId ?: ""
                                        )
                                        .put(
                                            "candidateTitle",
                                            entry.candidateTitle ?: ""
                                        )
                                        .put(
                                            "candidateArtist",
                                            entry.candidateArtist ?: ""
                                        )
                                        .put(
                                            "candidateDurationSec",
                                            entry.candidateDurationSec
                                        )
                                        .put(
                                            "candidateThumbnailUrl",
                                            entry.candidateThumbnailUrl ?: ""
                                        )
                                )
                            }
                        }
                    )
            )
        }
        return arr.toString()
    }

    private fun decodePlaylists(json: String?): List<Playlist> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                val ids = obj.getJSONArray("songs")
                val unavailableArr = obj.optJSONArray("unavailable")
                Playlist(
                    id = obj.getString("id"),
                    name = obj.getString("name"),
                    songIds = (0 until ids.length()).map { ids.getLong(it) },
                    unavailable = if (unavailableArr == null) {
                        emptyList()
                    } else {
                        (0 until unavailableArr.length()).map { j ->
                            val entry = unavailableArr.getJSONObject(j)
                            UnavailableSong(
                                title = entry.optString("title"),
                                artist = entry.optString("artist"),
                                album = entry.optString("album"),
                                durationMs = entry.optLong("durationMs"),
                                position = entry.optInt("position"),
                                candidateVideoId = entry
                                    .optString("candidateVideoId")
                                    .takeIf { it.isNotBlank() },
                                candidateTitle = entry
                                    .optString("candidateTitle")
                                    .takeIf { it.isNotBlank() },
                                candidateArtist = entry
                                    .optString("candidateArtist")
                                    .takeIf { it.isNotBlank() },
                                candidateDurationSec = entry
                                    .optLong("candidateDurationSec"),
                                candidateThumbnailUrl = entry
                                    .optString("candidateThumbnailUrl")
                                    .takeIf { it.isNotBlank() }
                            )
                        }
                    }
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    private fun decodeFavorites(json: String?): Set<Long> {
        if (json.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getLong(it) }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    // ------------------------- Carpetas ocultas (v1.0.7) -------------------------

    /** Rutas de carpetas que el usuario ocultó de la biblioteca. */
    val hiddenFolders: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        decodeStringSet(prefs[KEY_HIDDEN_FOLDERS])
    }

    /** Oculta o muestra una carpeta. */
    suspend fun toggleHiddenFolder(path: String) {
        context.dataStore.edit { prefs ->
            val current = decodeStringSet(prefs[KEY_HIDDEN_FOLDERS]).toMutableSet()
            if (!current.add(path)) current.remove(path)
            prefs[KEY_HIDDEN_FOLDERS] = JSONArray(current.toList()).toString()
        }
    }

    /** Oculta varias carpetas de una vez. */
    suspend fun hideFolders(paths: Set<String>) {
        if (paths.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = decodeStringSet(prefs[KEY_HIDDEN_FOLDERS]).toMutableSet()
            current.addAll(paths)
            prefs[KEY_HIDDEN_FOLDERS] = JSONArray(current.toList()).toString()
        }
    }

    /** Carpetas incluidas en modo «solo estas carpetas» (vacío = todas). */
    val includedFolders: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        decodeStringSet(prefs[KEY_INCLUDED_FOLDERS])
    }

    suspend fun setIncludedFolders(paths: Set<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_INCLUDED_FOLDERS] = JSONArray(paths.toList()).toString()
        }
    }

    /** «No mostrar más» del diálogo de ocultar carpeta. */
    val hideFolderDialogDismissed: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_HIDE_FOLDER_DIALOG_DISMISSED] ?: false
    }

    suspend fun setHideFolderDialogDismissed(dismissed: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_HIDE_FOLDER_DIALOG_DISMISSED] = dismissed
        }
    }

    private fun decodeStringSet(json: String?): Set<String> {
        if (json.isNullOrBlank()) return emptySet()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.getString(it) }.toSet()
        } catch (e: Exception) {
            emptySet()
        }
    }

    // ------------------------- Isla dinámica (v1.0.7) -------------------------

    /** Si la isla dinámica está activada. */
    val islandEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ISLAND_ENABLED] ?: false
    }

    suspend fun setIslandEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ISLAND_ENABLED] = enabled
        }
    }

    /** Aspecto de Dynamic Aural: "auto" (según el tema) o "classic" (negra). */
    val islandAppearance: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_ISLAND_APPEARANCE] ?: "auto"
    }

    suspend fun setIslandAppearance(mode: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ISLAND_APPEARANCE] = mode
        }
    }

    /** Fundido entre canciones (crossfade): la siguiente entra mientras
     *  la anterior se apaga. Apagado por defecto. */
    val crossfadeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_CROSSFADE_ENABLED] ?: false
    }

    suspend fun setCrossfadeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CROSSFADE_ENABLED] = enabled
            // Sin fundido no hay mezcla: apagar el fundido apaga el DJ.
            if (!enabled) prefs[KEY_DJ_MIX_ENABLED] = false
        }
    }

    // ---------------- Estadísticas anónimas ----------------

    /** Interruptor de Privacidad: encendido por defecto. */
    val anonymousStatsEnabled: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ANONYMOUS_STATS_ENABLED] ?: true
        }

    suspend fun setAnonymousStatsEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ANONYMOUS_STATS_ENABLED] = enabled
            if (!enabled) {
                // Apagar borra el UUID del teléfono: si se
                // vuelve a encender nace uno nuevo, sin enlace
                // con lo enviado antes (que caduca a 90 días).
                // Sent/attempts se quedan: no contar dos veces
                // el mismo día al reencender.
                prefs.remove(KEY_ANONYMOUS_STATS_UUID)
            }
        }
    }

    /** Estado del ping diario guardado en preferencias. */
    data class AnonymousStatsPingState(
        val enabled: Boolean,
        val sentDate: String?,
        val attemptsDate: String?,
        val attempts: Int
    )

    suspend fun anonymousStatsPingState(): AnonymousStatsPingState {
        val prefs = context.dataStore.data.first()
        return AnonymousStatsPingState(
            enabled = prefs[KEY_ANONYMOUS_STATS_ENABLED] ?: true,
            sentDate = prefs[KEY_ANONYMOUS_STATS_SENT_DATE],
            attemptsDate = prefs[KEY_ANONYMOUS_STATS_ATTEMPTS_DATE],
            attempts = prefs[KEY_ANONYMOUS_STATS_ATTEMPTS] ?: 0
        )
    }

    /**
     * UUID aleatorio de la instalación, creado una sola vez.
     * Quien llama ya comprobó interruptor encendido, release y
     * que hoy toca enviar: apagado, esto no se llama y no nace
     * ningún UUID. No deriva de ningún dato del teléfono.
     */
    suspend fun ensureAnonymousStatsUuid(): String {
        var result = ""
        context.dataStore.edit { prefs ->
            val existing = prefs[KEY_ANONYMOUS_STATS_UUID]
            val valid = existing?.let { candidate ->
                try {
                    java.util.UUID.fromString(candidate)
                    true
                } catch (_: Exception) {
                    false
                }
            } ?: false
            result = if (valid && existing != null) {
                existing
            } else {
                java.util.UUID.randomUUID().toString().also { created ->
                    prefs[KEY_ANONYMOUS_STATS_UUID] = created
                }
            }
        }
        return result
    }

    /** Cuenta un intento de ping de hoy (tope: 3 al día). */
    suspend fun recordAnonymousStatsAttempt(dateKey: String) {
        context.dataStore.edit { prefs ->
            val sameDay =
                prefs[KEY_ANONYMOUS_STATS_ATTEMPTS_DATE] == dateKey
            prefs[KEY_ANONYMOUS_STATS_ATTEMPTS_DATE] = dateKey
            prefs[KEY_ANONYMOUS_STATS_ATTEMPTS] = if (sameDay) {
                (prefs[KEY_ANONYMOUS_STATS_ATTEMPTS] ?: 0) + 1
            } else {
                1
            }
        }
    }

    /** Marca «enviado» un día: solo tras respuesta 2xx. */
    suspend fun markAnonymousStatsSent(dateKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ANONYMOUS_STATS_SENT_DATE] = dateKey
        }
    }

    /** Caché de Tendencias: JSON crudo + momento de lectura. */
    suspend fun anonymousStatsTrendsCache(): Pair<String, Long>? {
        val prefs = context.dataStore.data.first()
        val json = prefs[KEY_ANONYMOUS_STATS_TRENDS_JSON]
        val fetchedAtMs = prefs[KEY_ANONYMOUS_STATS_TRENDS_MS] ?: 0L
        return if (json.isNullOrBlank() || fetchedAtMs <= 0L) {
            null
        } else {
            json to fetchedAtMs
        }
    }

    suspend fun saveAnonymousStatsTrendsCache(
        json: String,
        fetchedAtMs: Long
    ) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ANONYMOUS_STATS_TRENDS_JSON] = json
            prefs[KEY_ANONYMOUS_STATS_TRENDS_MS] = fetchedAtMs
        }
    }

    /** Mezcla DJ: iguala el tempo y cambia los bajos al pasar de
     *  canción. Apagada por defecto; al activarla enciende el fundido
     *  (sin solape no hay mezcla). El fundido sigue siendo la opción
     *  sencilla para quien no quiera mezclar. */
    val djMixEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DJ_MIX_ENABLED] ?: false
    }

    suspend fun setDjMixEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DJ_MIX_ENABLED] = enabled
            if (enabled) prefs[KEY_CROSSFADE_ENABLED] = true
        }
    }

    /** Ahorro de batería en reproducción (audio offload al DSP).
     *  Experimental y apagado por defecto: solo aplica a
     *  reproducción local plana sin efectos ni fundidos. */
    val batterySaverPlayback: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_BATTERY_SAVER_PLAYBACK] ?: false
    }

    suspend fun setBatterySaverPlayback(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BATTERY_SAVER_PLAYBACK] = enabled
        }
    }

    /** Calidad de descarga de YouTube: "data_saver" (48 Kbps, poco
     *  peso) o "quality" (128 Kbps, suena mejor). Ahorro por defecto:
     *  no se le cambia nada a nadie sin que lo pida. */
    val downloadQuality: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_DOWNLOAD_QUALITY] ?: "data_saver"
    }

    suspend fun setDownloadQuality(quality: String) {
        if (quality != "quality" && quality != "data_saver") return
        context.dataStore.edit { prefs ->
            prefs[KEY_DOWNLOAD_QUALITY] = quality
        }
    }

    /** Preguntar siempre la calidad antes de descargar una
     *  canción suelta. Encendido por defecto (comportamiento
     *  actual); apagado, la individual usa la calidad general
     *  sin menú y las descargas de varias siguen preguntando. */
    val askDownloadQuality: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_ASK_DOWNLOAD_QUALITY] ?: true
        }

    suspend fun setAskDownloadQuality(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ASK_DOWNLOAD_QUALITY] = enabled
        }
    }

    /** Calidad de streaming: mismos valores que la de descarga. */
    val streamingQuality: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_STREAMING_QUALITY] ?: "data_saver"
    }

    suspend fun setStreamingQuality(quality: String) {
        if (quality != "quality" && quality != "data_saver") return
        context.dataStore.edit { prefs ->
            prefs[KEY_STREAMING_QUALITY] = quality
        }
    }

    /** Formato de streaming: "m4a" (por defecto, como siempre)
     *  u "opus" (solo si el usuario lo elige en Ajustes). Un
     *  valor desconocido en disco cae a M4A, nunca a un formato
     *  inventado. Las descargas siguen en M4A. */
    val streamingFormat: Flow<String> = context.dataStore.data.map { prefs ->
        if (prefs[KEY_STREAMING_FORMAT] == "opus") "opus" else "m4a"
    }

    suspend fun setStreamingFormat(format: String) {
        if (format != "opus" && format != "m4a") return
        context.dataStore.edit { prefs ->
            prefs[KEY_STREAMING_FORMAT] = format
        }
    }

    /** Streaming solo con Wi-Fi (apagado por defecto). */
    val streamingWifiOnly: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_STREAMING_WIFI_ONLY] ?: false
    }

    suspend fun setStreamingWifiOnly(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_STREAMING_WIFI_ONLY] = enabled
        }
    }

    /** Ahorro de datos: gobierna la pre-resolución de visibles
     *  y la portada en alta en conexión medida. Nace activado;
     *  en Wi-Fi no cambia nada. */
    val dataSaverEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_DATA_SAVER_ENABLED] ?: true
    }

    suspend fun setDataSaverEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DATA_SAVER_ENABLED] = enabled
        }
    }

    /** Aviso de consumo de datos del primer streaming ya mostrado. */
    val streamingDataNoticeSeen: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_STREAMING_DATA_NOTICE_SEEN] ?: false
    }

    suspend fun setStreamingDataNoticeSeen() {
        context.dataStore.edit { prefs ->
            prefs[KEY_STREAMING_DATA_NOTICE_SEEN] = true
        }
    }

    /** Aviso VPN de la primera búsqueda online ya descartado. */
    val onlineVpnNoticeSeen: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_ONLINE_VPN_NOTICE_SEEN] ?: false
    }

    suspend fun setOnlineVpnNoticeSeen() {
        context.dataStore.edit { prefs ->
            prefs[KEY_ONLINE_VPN_NOTICE_SEEN] = true
        }
    }

    /** Aviso VPN de Aural Party ya descartado (una sola vez). */
    val partyVpnNoticeSeen: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PARTY_VPN_NOTICE_SEEN] ?: false
    }

    suspend fun setPartyVpnNoticeSeen() {
        context.dataStore.edit { prefs ->
            prefs[KEY_PARTY_VPN_NOTICE_SEEN] = true
        }
    }

    // ---------------- Artistas: seguir y perfiles ----------------

    /**
     * Artistas seguidos, solo en este teléfono, ya
     * deduplicados por identidad canónica: el mismo
     * nombre seguido en local, en línea o como afiliado
     * cuenta una sola vez en lista, conteos y semillas,
     * aunque en disco queden claves viejas de cada cara.
     */
    val followedArtists: Flow<Set<String>> =
        context.dataStore.data.map { prefs ->
            canonicalFollowedArtists(
                decodeStringSet(prefs[KEY_FOLLOWED_ARTISTS]),
                decodeFollowedArtistMeta(
                    prefs[KEY_FOLLOWED_ARTIST_META]
                )
            ).first
        }

    suspend fun setArtistFollowed(key: String, followed: Boolean) {
        context.dataStore.edit { prefs ->
            val current = decodeStringSet(
                prefs[KEY_FOLLOWED_ARTISTS]
            ).toMutableSet()
            val metas = decodeFollowedArtistMeta(
                prefs[KEY_FOLLOWED_ARTIST_META]
            ).toMutableMap()
            // Mismo artista, otra cara: seguir no duplica
            // y dejar de seguir quita todas sus caras.
            val name = followedArtistNameOf(key, metas)
            val sameArtist = if (name.isNullOrBlank()) {
                setOf(key)
            } else {
                current.filter { other ->
                    followedArtistNameOf(other, metas)
                        ?.let {
                            normalizedArtistName(it) ==
                                normalizedArtistName(name)
                        } == true
                }.toSet() + key
            }
            if (followed) {
                if (sameArtist.none { it in current }) {
                    current.add(key)
                }
            } else {
                current.removeAll(sameArtist)
                sameArtist.forEach { metas.remove(it) }
                prefs[KEY_FOLLOWED_ARTIST_META] =
                    encodeFollowedArtistMeta(metas)
            }
            prefs[KEY_FOLLOWED_ARTISTS] = encodeStringSet(current)
        }
    }

    /** Metadatos de los seguidos canónicos, por clave. */
    val followedArtistMeta:
        Flow<Map<String, FollowedArtistMeta>> =
        context.dataStore.data.map { prefs ->
            canonicalFollowedArtists(
                decodeStringSet(prefs[KEY_FOLLOWED_ARTISTS]),
                decodeFollowedArtistMeta(
                    prefs[KEY_FOLLOWED_ARTIST_META]
                )
            ).second
        }

    /**
     * Seguir/dejar de seguir guardando (o borrando) los
     * metadatos en la misma edición: la lista de Ajustes
     * nunca queda con un seguido sin nombre ni foto. Al
     * seguir, las otras caras del mismo nombre salen del
     * disco en la misma edición; al dejar de seguir,
     * salen todas.
     */
    suspend fun setArtistFollowedWithMeta(
        meta: FollowedArtistMeta,
        followed: Boolean
    ) {
        context.dataStore.edit { prefs ->
            val current = decodeStringSet(
                prefs[KEY_FOLLOWED_ARTISTS]
            ).toMutableSet()
            val metas = decodeFollowedArtistMeta(
                prefs[KEY_FOLLOWED_ARTIST_META]
            ).toMutableMap()
            val sameArtist = current.filter { other ->
                followedArtistNameOf(other, metas)
                    ?.let {
                        normalizedArtistName(it) ==
                            normalizedArtistName(meta.name)
                    } == true
            }.toSet() + meta.key
            current.removeAll(sameArtist)
            sameArtist.forEach { metas.remove(it) }
            if (followed) {
                current.add(meta.key)
                metas[meta.key] = meta
            }
            prefs[KEY_FOLLOWED_ARTISTS] = encodeStringSet(current)
            prefs[KEY_FOLLOWED_ARTIST_META] =
                encodeFollowedArtistMeta(metas)
        }
    }

    /** Metadata local por artista (nombre normalizado). */
    val localArtistMeta: Flow<Map<String, LocalArtistMeta>> =
        context.dataStore.data.map { prefs ->
            decodeLocalArtistMeta(prefs[KEY_LOCAL_ARTIST_META])
        }

    /** Guarda foto/info de un artista local; vacío quita. */
    suspend fun setLocalArtistMeta(
        name: String, meta: LocalArtistMeta?
    ) {
        val key = normalizedArtistName(name)
        if (key.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = decodeLocalArtistMeta(
                prefs[KEY_LOCAL_ARTIST_META]
            ).toMutableMap()
            if (meta == null ||
                (meta.photoUrl.isNullOrBlank() &&
                    meta.info.isBlank() && !meta.verified &&
                    meta.subscriberCount <= 0L)
            ) {
                current.remove(key)
            } else {
                current[key] = meta
            }
            prefs[KEY_LOCAL_ARTIST_META] =
                encodeLocalArtistMeta(current)
        }
    }

    /**
     * El artista local cambió de nombre: su foto/info y su
     * seguido (todas las caras del nombre viejo) migran al
     * nombre nuevo en una sola edición, sin duplicar. La
     * cara online/afiliada seguida conserva su clave y solo
     * actualiza el nombre visible.
     */
    suspend fun renameLocalArtistState(
        oldName: String, newName: String
    ) {
        val oldNorm = normalizedArtistName(oldName)
        val newNorm = normalizedArtistName(newName)
        if (oldNorm.isBlank() || newName.isBlank()) return
        context.dataStore.edit { prefs ->
            val locals = decodeLocalArtistMeta(
                prefs[KEY_LOCAL_ARTIST_META]
            ).toMutableMap()
            locals.remove(oldNorm)?.let { meta ->
                if (newNorm !in locals) locals[newNorm] = meta
            }
            prefs[KEY_LOCAL_ARTIST_META] =
                encodeLocalArtistMeta(locals)
            val followed = decodeStringSet(
                prefs[KEY_FOLLOWED_ARTISTS]
            ).toMutableSet()
            val metas = decodeFollowedArtistMeta(
                prefs[KEY_FOLLOWED_ARTIST_META]
            ).toMutableMap()
            val oldLocalKey = localArtistFollowKey(oldName)
            val newLocalKey = localArtistFollowKey(newName)
            val affected = followed.filter { key ->
                key == oldLocalKey ||
                    followedArtistNameOf(key, metas)?.let {
                        normalizedArtistName(it) == oldNorm
                    } == true
            }
            affected.forEach { key ->
                val meta = metas.remove(key)
                followed.remove(key)
                val newKey = if (key == oldLocalKey) {
                    newLocalKey
                } else {
                    key
                }
                if (followed.none { other ->
                        followedArtistNameOf(other, metas)?.let {
                            normalizedArtistName(it) == newNorm
                        } == true
                    }
                ) {
                    followed.add(newKey)
                    if (meta != null) {
                        metas[newKey] = meta.copy(
                            key = newKey, name = newName
                        )
                    }
                }
            }
            prefs[KEY_FOLLOWED_ARTISTS] =
                encodeStringSet(followed)
            prefs[KEY_FOLLOWED_ARTIST_META] =
                encodeFollowedArtistMeta(metas)
        }
    }

    private fun encodeLocalArtistMeta(
        metas: Map<String, LocalArtistMeta>
    ): String {
        val root = JSONObject()
        metas.entries.sortedBy { it.key }.forEach { (key, meta) ->
            root.put(
                key,
                JSONObject()
                    .put("photoUrl", meta.photoUrl ?: "")
                    .put("info", meta.info)
                    .put("verified", meta.verified)
                    .put("subscriberCount", meta.subscriberCount)
            )
        }
        return root.toString()
    }

    private fun decodeLocalArtistMeta(
        json: String?
    ): Map<String, LocalArtistMeta> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, LocalArtistMeta>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key)
                    ?: return@forEach
                result[key] = LocalArtistMeta(
                    photoUrl = obj.optString("photoUrl")
                        .trim().ifBlank { null },
                    info = obj.optString("info"),
                    verified = obj.optBoolean("verified"),
                    subscriberCount =
                        obj.optLong("subscriberCount")
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeFollowedArtistMeta(
        metas: Map<String, FollowedArtistMeta>
    ): String {
        val root = JSONObject()
        metas.values.sortedBy { it.key }.forEach { meta ->
            root.put(
                meta.key,
                JSONObject()
                    .put("name", meta.name)
                    .put("kind", meta.kind)
                    .put("photoUrl", meta.photoUrl ?: "")
                    .put("url", meta.url)
                    .put("subtitle", meta.subtitle)
                    .put("verified", meta.verified)
                    .put("subscriberCount", meta.subscriberCount)
            )
        }
        return root.toString()
    }

    private fun decodeFollowedArtistMeta(
        json: String?
    ): Map<String, FollowedArtistMeta> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val result = mutableMapOf<String, FollowedArtistMeta>()
            root.keys().forEach { key ->
                val obj = root.optJSONObject(key)
                    ?: return@forEach
                val name = obj.optString("name").trim()
                if (name.isBlank()) return@forEach
                result[key] = FollowedArtistMeta(
                    key = key,
                    name = name,
                    kind = obj.optString("kind")
                        .ifBlank { "local" },
                    photoUrl = obj.optString("photoUrl")
                        .trim().ifBlank { null },
                    url = obj.optString("url"),
                    subtitle = obj.optString("subtitle"),
                    verified = obj.optBoolean("verified"),
                    subscriberCount =
                        obj.optLong("subscriberCount")
                )
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    /** Huella vista por afiliado (slug -> huella). */
    val artistLastSeen: Flow<Map<String, String>> =
        context.dataStore.data.map { prefs ->
            decodeStringMap(prefs[KEY_ARTIST_LAST_SEEN])
        }

    suspend fun markArtistSeen(slug: String, signature: String) {
        context.dataStore.edit { prefs ->
            val current = decodeStringMap(
                prefs[KEY_ARTIST_LAST_SEEN]
            ).toMutableMap()
            current[slug] = signature
            prefs[KEY_ARTIST_LAST_SEEN] = encodeStringMap(current)
        }
    }

    private fun encodeStringSet(values: Set<String>): String {
        val array = JSONArray()
        values.sorted().forEach { array.put(it) }
        return array.toString()
    }

    private fun decodeStringMap(
        json: String?
    ): Map<String, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            val result = mutableMapOf<String, String>()
            obj.keys().forEach { key ->
                result[key] = obj.optString(key)
            }
            result
        } catch (_: Exception) {
            emptyMap()
        }
    }

    private fun encodeStringMap(
        values: Map<String, String>
    ): String {
        val obj = JSONObject()
        values.forEach { (key, value) -> obj.put(key, value) }
        return obj.toString()
    }

    /** Canciones online conocidas (id negativo -> registro). */
    val onlineSongs: Flow<Map<Long, OnlineSongRecord>> = context.dataStore.data.map { prefs ->
        decodeOnlineSongs(prefs[KEY_ONLINE_SONGS])
    }

    /**
     * Registra una canción online y devuelve su [Song] con id estable.
     * Si el video ya estaba registrado, actualiza su metadata y
     * conserva el mismo id (favoritos/playlists no se rompen).
     */
    suspend fun registerOnlineSong(
        videoId: String,
        title: String,
        artist: String,
        album: String = "",
        durationMs: Long = 0L,
        thumbnailUrl: String? = null,
        thumbnailLargeUrl: String? = null
    ): Song {
        var result: OnlineSongRecord? = null
        context.dataStore.edit { prefs ->
            val current = decodeOnlineSongs(prefs[KEY_ONLINE_SONGS]).toMutableMap()
            val existing = current.values.firstOrNull { it.videoId == videoId }
            val record = if (existing != null) {
                existing.copy(
                    title = title.ifBlank { existing.title },
                    artist = artist.ifBlank { existing.artist },
                    album = album.ifBlank { existing.album },
                    durationMs = if (durationMs > 0L) durationMs else existing.durationMs,
                    thumbnailUrl = thumbnailUrl ?: existing.thumbnailUrl,
                    thumbnailLargeUrl = thumbnailLargeUrl
                        ?: existing.thumbnailLargeUrl
                )
            } else {
                val nextId = (current.keys.minOrNull() ?: 0L) - 1L
                OnlineSongRecord(
                    id = nextId,
                    videoId = videoId,
                    title = title,
                    artist = artist,
                    album = album,
                    durationMs = durationMs,
                    thumbnailUrl = thumbnailUrl,
                    thumbnailLargeUrl = thumbnailLargeUrl
                )
            }
            current[record.id] = record
            prefs[KEY_ONLINE_SONGS] = encodeOnlineSongs(current)
            result = record
        }
        return (result ?: OnlineSongRecord(
            id = -1L, videoId = videoId, title = title, artist = artist,
            album = album, durationMs = durationMs,
            thumbnailUrl = thumbnailUrl,
            thumbnailLargeUrl = thumbnailLargeUrl
        )).toSong()
    }

    private fun decodeOnlineSongs(json: String?): Map<Long, OnlineSongRecord> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val arr = JSONArray(json)
            buildMap {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optLong("id", 0L)
                    val videoId = obj.optString("videoId")
                    if (id >= 0L || videoId.isBlank()) continue
                    put(
                        id,
                        OnlineSongRecord(
                            id = id,
                            videoId = videoId,
                            title = obj.optString("title"),
                            artist = obj.optString("artist"),
                            album = obj.optString("album"),
                            durationMs = obj.optLong("durationMs", 0L),
                            thumbnailUrl = obj.optString("thumbnailUrl").ifBlank { null },
                            thumbnailLargeUrl = obj.optString("thumbnailLargeUrl")
                                .ifBlank { null }
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodeOnlineSongs(map: Map<Long, OnlineSongRecord>): String {
        val arr = JSONArray()
        map.values.sortedByDescending { it.id }.forEach { record ->
            arr.put(JSONObject().apply {
                put("id", record.id)
                put("videoId", record.videoId)
                put("title", record.title)
                put("artist", record.artist)
                put("album", record.album)
                put("durationMs", record.durationMs)
                record.thumbnailUrl?.let { put("thumbnailUrl", it) }
                record.thumbnailLargeUrl?.let { put("thumbnailLargeUrl", it) }
            })
        }
        return arr.toString()
    }

    // ------------------------- Emisoras y Podcasts -------------------------

    /** Emisoras guardadas por el usuario, en orden de agregado. */
    val radioStations: Flow<List<RadioStation>> = context.dataStore.data.map { prefs ->
        decodeRadioStations(prefs[KEY_RADIO_STATIONS])
    }

    suspend fun addRadioStation(station: RadioStation) {
        context.dataStore.edit { prefs ->
            val current = decodeRadioStations(prefs[KEY_RADIO_STATIONS])
                .filter { it.id != station.id } + station
            prefs[KEY_RADIO_STATIONS] = encodeRadioStations(current)
        }
    }

    suspend fun removeRadioStation(stationId: String) {
        context.dataStore.edit { prefs ->
            val current = decodeRadioStations(prefs[KEY_RADIO_STATIONS])
                .filter { it.id != stationId }
            prefs[KEY_RADIO_STATIONS] = encodeRadioStations(current)
        }
    }

    /** Sustituye una emisora guardada por otra versión de la
     *  misma (la elegida queda en la colección). */
    suspend fun replaceRadioStation(oldStationId: String, station: RadioStation) {
        context.dataStore.edit { prefs ->
            val current = decodeRadioStations(prefs[KEY_RADIO_STATIONS])
                .filter { it.id != oldStationId && it.id != station.id } + station
            prefs[KEY_RADIO_STATIONS] = encodeRadioStations(current)
        }
    }

    private fun decodeRadioStations(json: String?): List<RadioStation> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id")
                    val url = obj.optString("streamUrl")
                    if (id.isBlank() || url.isBlank()) continue
                    add(
                        RadioStation(
                            id = id,
                            name = obj.optString("name"),
                            streamUrl = url,
                            country = obj.optString("country"),
                            genre = obj.optString("genre"),
                            bitrateKbps = obj.optInt("bitrateKbps", 0),
                            logoUrl = obj.optString("logoUrl").ifBlank { null },
                            codec = obj.optString("codec")
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun encodeRadioStations(stations: List<RadioStation>): String {
        val arr = JSONArray()
        stations.forEach { station ->
            arr.put(JSONObject().apply {
                put("id", station.id)
                put("name", station.name)
                put("streamUrl", station.streamUrl)
                put("country", station.country)
                put("genre", station.genre)
                put("bitrateKbps", station.bitrateKbps)
                put("codec", station.codec)
                station.logoUrl?.let { put("logoUrl", it) }
            })
        }
        return arr.toString()
    }

    /** Podcasts guardados por el usuario, en orden de agregado. */
    val podcastShows: Flow<List<PodcastShow>> = context.dataStore.data.map { prefs ->
        decodePodcastShows(prefs[KEY_PODCAST_SHOWS])
    }

    suspend fun addPodcastShow(show: PodcastShow) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastShows(prefs[KEY_PODCAST_SHOWS])
                .filter { it.feedUrl != show.feedUrl } + show
            prefs[KEY_PODCAST_SHOWS] = encodePodcastShows(current)
        }
    }

    suspend fun updatePodcastShow(show: PodcastShow) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastShows(prefs[KEY_PODCAST_SHOWS])
                .map { if (it.feedUrl == show.feedUrl) show else it }
            prefs[KEY_PODCAST_SHOWS] = encodePodcastShows(current)
        }
    }

    suspend fun removePodcastShow(feedUrl: String) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastShows(prefs[KEY_PODCAST_SHOWS])
                .filter { it.feedUrl != feedUrl }
            prefs[KEY_PODCAST_SHOWS] = encodePodcastShows(current)
            val progress = decodePodcastProgress(prefs[KEY_PODCAST_PROGRESS])
                .filterKeys { !it.startsWith("$feedUrl|") }
            prefs[KEY_PODCAST_PROGRESS] = encodePodcastProgress(progress)
        }
    }

    private fun decodePodcastShows(json: String?): List<PodcastShow> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val feedUrl = obj.optString("feedUrl")
                    if (feedUrl.isBlank()) continue
                    add(
                        PodcastShow(
                            id = obj.optString("id").ifBlank { feedUrl },
                            title = obj.optString("title"),
                            feedUrl = feedUrl,
                            imageUrl = obj.optString("imageUrl").ifBlank { null },
                            author = obj.optString("author"),
                            localImagePath = obj.optString("localImagePath")
                                .ifBlank { null }
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyList() }
    }

    private fun encodePodcastShows(shows: List<PodcastShow>): String {
        val arr = JSONArray()
        shows.forEach { show ->
            arr.put(JSONObject().apply {
                put("id", show.id)
                put("title", show.title)
                put("feedUrl", show.feedUrl)
                show.imageUrl?.let { put("imageUrl", it) }
                put("author", show.author)
                show.localImagePath?.let { put("localImagePath", it) }
            })
        }
        return arr.toString()
    }

    /** Progreso por episodio (feedUrl|guid -> progreso). */
    val podcastProgress: Flow<Map<String, PodcastProgress>> =
        context.dataStore.data.map { prefs ->
            decodePodcastProgress(prefs[KEY_PODCAST_PROGRESS])
        }

    suspend fun setPodcastProgress(
        feedUrl: String,
        guid: String,
        positionMs: Long,
        listened: Boolean = false,
        showTitle: String = "",
        showAuthor: String = "",
        showImageUrl: String? = null,
        episodeTitle: String = "",
        episodeImageUrl: String? = null,
        audioUrl: String = "",
        durationMs: Long = 0L,
        audioBytes: Long = 0L,
        audioMimeType: String = "",
        publishedMs: Long = 0L
    ) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastProgress(prefs[KEY_PODCAST_PROGRESS]).toMutableMap()
            val key = PodcastEpisode.progressKey(feedUrl, guid)
            val old = current[key]
            // Los metadatos nuevos pisan solo si traen dato: un
            // guardado sin metadatos no borra los ya conocidos.
            current[key] = PodcastProgress(
                positionMs = positionMs.coerceAtLeast(0L),
                listened = listened,
                updatedAtMs = System.currentTimeMillis(),
                feedUrl = feedUrl,
                guid = guid,
                showTitle = showTitle.ifBlank { old?.showTitle ?: "" },
                showAuthor = showAuthor.ifBlank { old?.showAuthor ?: "" },
                showImageUrl = showImageUrl ?: old?.showImageUrl,
                episodeTitle = episodeTitle.ifBlank { old?.episodeTitle ?: "" },
                episodeImageUrl = episodeImageUrl ?: old?.episodeImageUrl,
                audioUrl = audioUrl.ifBlank { old?.audioUrl ?: "" },
                durationMs = if (durationMs > 0L) durationMs else old?.durationMs ?: 0L,
                audioBytes = if (audioBytes > 0L) audioBytes else old?.audioBytes ?: 0L,
                audioMimeType = audioMimeType.ifBlank { old?.audioMimeType ?: "" },
                publishedMs = if (publishedMs > 0L) publishedMs else old?.publishedMs ?: 0L
            )
            prefs[KEY_PODCAST_PROGRESS] = encodePodcastProgress(current)
        }
    }

    private fun decodePodcastProgress(json: String?): Map<String, PodcastProgress> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optJSONObject(key) ?: continue
                    put(
                        key,
                        PodcastProgress(
                            positionMs = value.optLong("positionMs", 0L),
                            listened = value.optBoolean("listened", false),
                            updatedAtMs = value.optLong("updatedAtMs", 0L),
                            feedUrl = value.optString("feedUrl"),
                            guid = value.optString("guid"),
                            showTitle = value.optString("showTitle"),
                            showAuthor = value.optString("showAuthor"),
                            showImageUrl = value.optString("showImageUrl")
                                .takeIf { it.isNotBlank() },
                            episodeTitle = value.optString("episodeTitle"),
                            episodeImageUrl = value.optString("episodeImageUrl")
                                .takeIf { it.isNotBlank() },
                            audioUrl = value.optString("audioUrl"),
                            durationMs = value.optLong("durationMs", 0L),
                            audioBytes = value.optLong("audioBytes", 0L),
                            audioMimeType = value.optString("audioMimeType"),
                            publishedMs = value.optLong("publishedMs", 0L)
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodePodcastProgress(progress: Map<String, PodcastProgress>): String {
        val obj = JSONObject()
        progress.forEach { (key, value) ->
            obj.put(key, JSONObject().apply {
                put("positionMs", value.positionMs)
                put("listened", value.listened)
                put("updatedAtMs", value.updatedAtMs)
                put("feedUrl", value.feedUrl)
                put("guid", value.guid)
                put("showTitle", value.showTitle)
                put("showAuthor", value.showAuthor)
                value.showImageUrl?.let { put("showImageUrl", it) }
                put("episodeTitle", value.episodeTitle)
                value.episodeImageUrl?.let { put("episodeImageUrl", it) }
                put("audioUrl", value.audioUrl)
                put("durationMs", value.durationMs)
                put("audioBytes", value.audioBytes)
                put("audioMimeType", value.audioMimeType)
                put("publishedMs", value.publishedMs)
            })
        }
        return obj.toString()
    }

    /** Episodios descargados (feedUrl|guid -> descarga local). */
    val podcastDownloads: Flow<Map<String, PodcastDownload>> =
        context.dataStore.data.map { prefs ->
            decodePodcastDownloads(prefs[KEY_PODCAST_DOWNLOADS])
        }

    suspend fun setPodcastDownload(key: String, download: PodcastDownload) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastDownloads(prefs[KEY_PODCAST_DOWNLOADS])
                .toMutableMap()
            current[key] = download
            prefs[KEY_PODCAST_DOWNLOADS] = encodePodcastDownloads(current)
        }
    }

    suspend fun removePodcastDownload(key: String) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastDownloads(prefs[KEY_PODCAST_DOWNLOADS])
                .filterKeys { it != key }
            prefs[KEY_PODCAST_DOWNLOADS] = encodePodcastDownloads(current)
        }
    }

    private fun decodePodcastDownloads(json: String?): Map<String, PodcastDownload> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = obj.optJSONObject(key) ?: continue
                    val uri = value.optString("uri")
                    if (uri.isBlank()) continue
                    put(
                        key,
                        PodcastDownload(
                            uri = uri,
                            mediaId = value.optLong("mediaId", -1L),
                            fileName = value.optString("fileName"),
                            downloadedAtMs = value.optLong("downloadedAtMs", 0L)
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodePodcastDownloads(
        downloads: Map<String, PodcastDownload>
    ): String {
        val obj = JSONObject()
        downloads.forEach { (key, value) ->
            obj.put(key, JSONObject().apply {
                put("uri", value.uri)
                put("mediaId", value.mediaId)
                put("fileName", value.fileName)
                put("downloadedAtMs", value.downloadedAtMs)
            })
        }
        return obj.toString()
    }

    /** Caché guardada de un feed RSS, si la hay. */
    suspend fun podcastFeedCache(feedUrl: String): PodcastFeedCache? =
        decodePodcastFeedCaches(
            context.dataStore.data.first()[KEY_PODCAST_FEED_CACHE]
        )[feedUrl]

    suspend fun savePodcastFeedCache(feedUrl: String, cache: PodcastFeedCache) {
        context.dataStore.edit { prefs ->
            val current = decodePodcastFeedCaches(prefs[KEY_PODCAST_FEED_CACHE])
                .toMutableMap()
            current[feedUrl] = cache
            prefs[KEY_PODCAST_FEED_CACHE] = encodePodcastFeedCaches(current)
        }
    }

    private fun decodePodcastFeedCaches(
        json: String?
    ): Map<String, PodcastFeedCache> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val feedUrl = keys.next()
                    val value = obj.optJSONObject(feedUrl) ?: continue
                    val episodesArr = value.optJSONArray("episodes")
                    val episodes = buildList {
                        if (episodesArr != null) {
                            for (i in 0 until episodesArr.length()) {
                                val ep = episodesArr.optJSONObject(i) ?: continue
                                val audioUrl = ep.optString("audioUrl")
                                if (audioUrl.isBlank()) continue
                                add(
                                    PodcastEpisode(
                                        guid = ep.optString("guid")
                                            .ifBlank { audioUrl },
                                        title = ep.optString("title")
                                            .ifBlank { "Episodio" },
                                        publishedMs = ep.optLong("publishedMs", 0L),
                                        durationMs = ep.optLong("durationMs", 0L),
                                        audioUrl = audioUrl,
                                        imageUrl = ep.optString("imageUrl")
                                            .takeIf { it.isNotBlank() },
                                        audioBytes = ep.optLong("audioBytes", 0L),
                                        audioMimeType = ep.optString("audioMimeType")
                                    )
                                )
                            }
                        }
                    }
                    put(
                        feedUrl,
                        PodcastFeedCache(
                            etag = value.optString("etag")
                                .takeIf { it.isNotBlank() },
                            lastModified = value.optString("lastModified")
                                .takeIf { it.isNotBlank() },
                            complete = value.optBoolean("complete", false),
                            episodes = episodes
                        )
                    )
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodePodcastFeedCaches(
        caches: Map<String, PodcastFeedCache>
    ): String {
        val obj = JSONObject()
        caches.forEach { (feedUrl, cache) ->
            obj.put(feedUrl, JSONObject().apply {
                cache.etag?.let { put("etag", it) }
                cache.lastModified?.let { put("lastModified", it) }
                put("complete", cache.complete)
                put("episodes", JSONArray().apply {
                    cache.episodes.forEach { episode ->
                        put(JSONObject().apply {
                            put("guid", episode.guid)
                            put("title", episode.title)
                            put("publishedMs", episode.publishedMs)
                            put("durationMs", episode.durationMs)
                            put("audioUrl", episode.audioUrl)
                            episode.imageUrl?.let { put("imageUrl", it) }
                            put("audioBytes", episode.audioBytes)
                            put("audioMimeType", episode.audioMimeType)
                        })
                    }
                })
            })
        }
        return obj.toString()
    }

    /** Playlists online guardadas como referencia (grupo
     *  «De YouTube» en Playlists). */
    val savedOnlinePlaylists: Flow<List<SavedOnlinePlaylist>> =
        context.dataStore.data.map { prefs ->
            decodeSavedOnlinePlaylists(prefs[KEY_SAVED_ONLINE_PLAYLISTS])
        }

    suspend fun addSavedOnlinePlaylist(playlist: SavedOnlinePlaylist) {
        context.dataStore.edit { prefs ->
            val current = decodeSavedOnlinePlaylists(
                prefs[KEY_SAVED_ONLINE_PLAYLISTS]
            ).filter { it.url != playlist.url }
            prefs[KEY_SAVED_ONLINE_PLAYLISTS] =
                encodeSavedOnlinePlaylists(current + playlist)
        }
    }

    suspend fun removeSavedOnlinePlaylist(url: String) {
        context.dataStore.edit { prefs ->
            val current = decodeSavedOnlinePlaylists(
                prefs[KEY_SAVED_ONLINE_PLAYLISTS]
            ).filter { it.url != url }
            prefs[KEY_SAVED_ONLINE_PLAYLISTS] =
                encodeSavedOnlinePlaylists(current)
        }
    }

    private fun decodeSavedOnlinePlaylists(
        json: String?
    ): List<SavedOnlinePlaylist> {
        if (json.isNullOrBlank()) return emptyList()
        return try {
            val arr = org.json.JSONArray(json)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val url = obj.optString("url")
                    if (url.isBlank()) continue
                    add(
                        SavedOnlinePlaylist(
                            url = url,
                            title = obj.optString("title"),
                            subtitle = obj.optString("subtitle"),
                            thumbnailUrl = obj.optString("thumbnailUrl")
                                .takeIf { it.isNotBlank() },
                            thumbnailLargeUrl = obj.optString("thumbnailLargeUrl")
                                .takeIf { it.isNotBlank() },
                            localThumbnailPath = obj.optString("localThumbnailPath")
                                .takeIf { it.isNotBlank() },
                            localThumbnailLargePath =
                                obj.optString("localThumbnailLargePath")
                                    .takeIf { it.isNotBlank() },
                            songs = decodeSavedOnlineSongs(obj.optJSONArray("songs")),
                            coverRemoved = obj.optBoolean("coverRemoved")
                        )
                    )
                }
            }.distinctBy { it.url }
        } catch (e: Exception) { emptyList() }
    }

    private fun encodeSavedOnlinePlaylists(
        playlists: List<SavedOnlinePlaylist>
    ): String {
        val arr = org.json.JSONArray()
        playlists.forEach { playlist ->
            arr.put(JSONObject().apply {
                put("url", playlist.url)
                put("title", playlist.title)
                put("subtitle", playlist.subtitle)
                playlist.thumbnailUrl?.let { put("thumbnailUrl", it) }
                playlist.thumbnailLargeUrl?.let { put("thumbnailLargeUrl", it) }
                playlist.localThumbnailPath?.let { put("localThumbnailPath", it) }
                playlist.localThumbnailLargePath?.let {
                    put("localThumbnailLargePath", it)
                }
                if (playlist.songs.isNotEmpty()) {
                    put("songs", encodeSavedOnlineSongs(playlist.songs))
                }
                if (playlist.coverRemoved) put("coverRemoved", true)
            })
        }
        return arr.toString()
    }

    private fun decodeSavedOnlineSongs(
        arr: org.json.JSONArray?
    ): List<com.aural.player.data.SavedOnlineSong> {
        if (arr == null) return emptyList()
        return buildList {
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val videoId = obj.optString("videoId")
                if (videoId.isBlank()) continue
                add(
                    com.aural.player.data.SavedOnlineSong(
                        videoId = videoId,
                        title = obj.optString("title"),
                        artist = obj.optString("artist"),
                        durationSec = obj.optLong("durationSec"),
                        thumbnailUrl = obj.optString("thumbnailUrl")
                            .takeIf { it.isNotBlank() },
                        thumbnailLargeUrl = obj.optString("thumbnailLargeUrl")
                            .takeIf { it.isNotBlank() },
                        localThumbnailPath = obj.optString("localThumbnailPath")
                            .takeIf { it.isNotBlank() },
                        album = obj.optString("album")
                            .takeIf { it.isNotBlank() }
                    )
                )
            }
        }
    }

    private fun encodeSavedOnlineSongs(
        songs: List<com.aural.player.data.SavedOnlineSong>
    ): org.json.JSONArray {
        val arr = org.json.JSONArray()
        songs.forEach { song ->
            arr.put(JSONObject().apply {
                put("videoId", song.videoId)
                put("title", song.title)
                put("artist", song.artist)
                put("durationSec", song.durationSec)
                song.thumbnailUrl?.let { put("thumbnailUrl", it) }
                song.thumbnailLargeUrl?.let { put("thumbnailLargeUrl", it) }
                song.localThumbnailPath?.let { put("localThumbnailPath", it) }
                song.album?.let { put("album", it) }
            })
        }
        return arr
    }

    suspend fun updateSavedOnlinePlaylist(playlist: SavedOnlinePlaylist) {
        context.dataStore.edit { prefs ->
            val current = decodeSavedOnlinePlaylists(
                prefs[KEY_SAVED_ONLINE_PLAYLISTS]
            ).map { if (it.url == playlist.url) playlist else it }
            prefs[KEY_SAVED_ONLINE_PLAYLISTS] =
                encodeSavedOnlinePlaylists(current)
        }
    }

    /** Descargas hechas desde cada playlist guardada:
     *  url -> (videoId -> mediaId local). */
    val playlistDownloads: Flow<Map<String, Map<String, Long>>> =
        context.dataStore.data.map { prefs ->
            decodePlaylistDownloads(prefs[KEY_PLAYLIST_DOWNLOADS])
        }

    suspend fun recordPlaylistDownload(
        playlistUrl: String,
        videoId: String,
        mediaId: Long
    ) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylistDownloads(
                prefs[KEY_PLAYLIST_DOWNLOADS]
            ).toMutableMap()
            val byVideo = current[playlistUrl]?.toMutableMap() ?: mutableMapOf()
            byVideo[videoId] = mediaId
            current[playlistUrl] = byVideo
            prefs[KEY_PLAYLIST_DOWNLOADS] = encodePlaylistDownloads(current)
            // El ajuste de sincronía de la letra pasa del id
            // online al id local al descargar la canción.
            val onlineId = decodeOnlineSongs(prefs[KEY_ONLINE_SONGS])
                .values.firstOrNull { it.videoId == videoId }?.id
            if (onlineId != null && onlineId != mediaId) {
                val offsets = decodeLyricOffsetMap(
                    prefs[KEY_LYRIC_OFFSET_MAP]
                ).toMutableMap()
                val offset = offsets.remove(onlineId)
                if (offset != null) {
                    offsets[mediaId] = offset
                    prefs[KEY_LYRIC_OFFSET_MAP] =
                        encodeLyricOffsetMap(offsets)
                }
            }
        }
    }

    suspend fun clearPlaylistDownloads(playlistUrl: String) {
        context.dataStore.edit { prefs ->
            val current = decodePlaylistDownloads(
                prefs[KEY_PLAYLIST_DOWNLOADS]
            ).toMutableMap()
            current.remove(playlistUrl)
            prefs[KEY_PLAYLIST_DOWNLOADS] = encodePlaylistDownloads(current)
        }
    }

    private fun decodePlaylistDownloads(
        json: String?
    ): Map<String, Map<String, Long>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val root = JSONObject(json)
            val out = mutableMapOf<String, Map<String, Long>>()
            val keys = root.keys()
            while (keys.hasNext()) {
                val url = keys.next()
                val byVideoObj = root.optJSONObject(url) ?: continue
                val byVideo = mutableMapOf<String, Long>()
                val videoKeys = byVideoObj.keys()
                while (videoKeys.hasNext()) {
                    val videoId = videoKeys.next()
                    byVideo[videoId] = byVideoObj.optLong(videoId)
                }
                out[url] = byVideo
            }
            out
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodePlaylistDownloads(
        map: Map<String, Map<String, Long>>
    ): String {
        val root = JSONObject()
        map.forEach { (url, byVideo) ->
            val obj = JSONObject()
            byVideo.forEach { (videoId, mediaId) -> obj.put(videoId, mediaId) }
            root.put(url, obj)
        }
        return root.toString()
    }

    /** BPM por canción (songId -> BPM real, sin plegar): lo analiza la
     *  app una sola vez en segundo plano. Solo entran las analizadas. */
    val bpmMap: Flow<Map<Long, Float>> = context.dataStore.data.map { prefs ->
        decodeBpmMap(prefs[KEY_BPM_MAP])
    }

    /** Guarda el BPM de una canción (tras analizarla). */
    suspend fun setBpm(songId: Long, bpm: Float) {
        if (!bpm.isFinite() || bpm <= 0f) return
        context.dataStore.edit { prefs ->
            val current = decodeBpmMap(prefs[KEY_BPM_MAP]).toMutableMap()
            current[songId] = bpm
            prefs[KEY_BPM_MAP] = encodeBpmMap(current)
        }
    }

    private fun decodeBpmMap(json: String?): Map<Long, Float> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                obj.keys().forEach { k ->
                    k.toLongOrNull()?.let { put(it, obj.optDouble(k).toFloat()) }
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodeBpmMap(map: Map<Long, Float>): String {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k.toString(), v.toDouble())
        return obj.toString()
    }

    /** Ajuste de sincronía de la letra por canción (songId -> ms,
     *  −10000..+10000; + adelanta la letra). Solo entran las ajustadas;
     *  0 = sin ajuste y no se guarda entrada. */
    val lyricOffsetMap: Flow<Map<Long, Int>> = context.dataStore.data.map { prefs ->
        decodeLyricOffsetMap(prefs[KEY_LYRIC_OFFSET_MAP])
    }

    suspend fun setLyricOffset(songId: Long, offsetMs: Int) {
        val clamped = offsetMs.coerceIn(-10000, 10000)
        context.dataStore.edit { prefs ->
            val current = decodeLyricOffsetMap(prefs[KEY_LYRIC_OFFSET_MAP]).toMutableMap()
            if (clamped == 0) current.remove(songId) else current[songId] = clamped
            prefs[KEY_LYRIC_OFFSET_MAP] = encodeLyricOffsetMap(current)
        }
    }

    private fun decodeLyricOffsetMap(json: String?): Map<Long, Int> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                obj.keys().forEach { k ->
                    k.toLongOrNull()?.let { put(it, obj.optInt(k).coerceIn(-10000, 10000)) }
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodeLyricOffsetMap(map: Map<Long, Int>): String {
        val obj = JSONObject()
        for ((k, v) in map) obj.put(k.toString(), v)
        return obj.toString()
    }

    /** Duración del fundido en segundos (1..12, 5 por defecto). */
    val crossfadeSeconds: Flow<Int> = context.dataStore.data.map { prefs ->
        (prefs[KEY_CROSSFADE_SECONDS] ?: 5).coerceIn(1, 12)
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_CROSSFADE_SECONDS] = seconds.coerceIn(1, 12)
        }
    }

    /** Fundido al saltar con Next/Prev (por defecto encendido =
     *  comportamiento actual). Apagado, el salto es instantáneo y el
     *  fundido queda solo para el cambio natural. */
    val skipFadeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_SKIP_FADE_ENABLED] ?: true
    }

    suspend fun setSkipFadeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs -> prefs[KEY_SKIP_FADE_ENABLED] = enabled }
    }

    /** Fundido visual de la portada con la misma duración que el de
     *  audio (por defecto encendido). */
    val visualCrossfadeEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_VISUAL_CROSSFADE_ENABLED] ?: true
    }

    suspend fun setVisualCrossfadeEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_VISUAL_CROSSFADE_ENABLED] = enabled
        }
    }

    /** Destello palabra por palabra en la letra a pantalla
     *  completa (por defecto encendido). Apagado queda la
     *  sincronía por línea de siempre. */
    val lyricGlowEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_LYRIC_GLOW_ENABLED] ?: true
    }

    suspend fun setLyricGlowEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_GLOW_ENABLED] = enabled
        }
    }

    /** Destello aproximado sobre letra por línea (1.6.0):
     *  encendido por defecto. Solo rellena cuando no hay
     *  palabra por palabra real guardada; se marca como
     *  aproximación, nunca como sincronía real. */
    val lyricApproxGlowEnabled: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_LYRIC_APPROX_GLOW_ENABLED] ?: true
        }

    suspend fun setLyricApproxGlowEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_APPROX_GLOW_ENABLED] = enabled
        }
    }

    /** Resolución del video de letra (ancho: 540/720/1080). */
    val lyricVideoResolutionWidth: Flow<Int> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_LYRIC_VIDEO_RESOLUTION] ?: 720
        }

    suspend fun setLyricVideoResolutionWidth(width: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_VIDEO_RESOLUTION] = width
        }
    }

    /** Tamaño de la letra del Aural Short, en % (70-140). */
    val lyricVideoFontPercent: Flow<Int> =
        context.dataStore.data.map { prefs ->
            (prefs[KEY_LYRIC_VIDEO_FONT_PERCENT] ?: 100)
                .coerceIn(70, 140)
        }

    suspend fun setLyricVideoFontPercent(percent: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_VIDEO_FONT_PERCENT] =
                percent.coerceIn(70, 140)
        }
    }

    /** Tamaño de la letra detallada (sp, línea activa). */
    val lyricFontSizeSp: Flow<Int> =
        context.dataStore.data.map { prefs ->
            (prefs[KEY_LYRIC_FONT_SIZE] ?: 22).coerceIn(16, 32)
        }

    suspend fun setLyricFontSizeSp(sizeSp: Int) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_FONT_SIZE] = sizeSp.coerceIn(16, 32)
        }
    }

    /** Fuente de letra elegida (1.5.2): "auto" por defecto,
     *  o el id de un proveedor concreto. Es global: se
     *  mantiene al cambiar de canción y entre sesiones. */
    val lyricSource: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_LYRIC_SOURCE]?.takeIf { it.isNotBlank() } ?: "auto"
    }

    suspend fun setLyricSource(sourceId: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LYRIC_SOURCE] = sourceId
        }
    }

    /**
     * Ámbitos de búsqueda de letra que ya dieron vacío o
     * timeout por canción (1.5.3): "auto" = búsqueda completa
     * sin letra, "word" = ninguna fuente trajo palabra por
     * palabra, o el id de una fuente concreta que no trajo
     * nada. Con el ámbito guardado, la búsqueda automática no
     * se repite; solo la manual reintenta.
     */
    val lyricSearchStates: Flow<Map<Long, Set<String>>> =
        context.dataStore.data.map { prefs ->
            decodeLyricSearchStates(prefs[KEY_LYRIC_SEARCH_STATE])
        }

    suspend fun markLyricSearchMiss(songId: Long, scope: String) {
        context.dataStore.edit { prefs ->
            val states = decodeLyricSearchStates(
                prefs[KEY_LYRIC_SEARCH_STATE]
            ).toMutableMap()
            states[songId] = states[songId].orEmpty() + scope
            prefs[KEY_LYRIC_SEARCH_STATE] =
                encodeLyricSearchStates(states)
        }
    }

    suspend fun clearLyricSearchMiss(songId: Long, scope: String) {
        context.dataStore.edit { prefs ->
            val states = decodeLyricSearchStates(
                prefs[KEY_LYRIC_SEARCH_STATE]
            ).toMutableMap()
            val current = states[songId] ?: return@edit
            val next = current - scope
            if (next.isEmpty()) states.remove(songId)
            else states[songId] = next
            prefs[KEY_LYRIC_SEARCH_STATE] =
                encodeLyricSearchStates(states)
        }
    }

    private fun decodeLyricSearchStates(
        json: String?
    ): Map<Long, Set<String>> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                obj.keys().forEach { k ->
                    val id = k.toLongOrNull() ?: return@forEach
                    val arr = obj.optJSONArray(k) ?: return@forEach
                    val scopes = buildSet {
                        for (i in 0 until arr.length()) {
                            arr.optString(i).takeIf { it.isNotBlank() }
                                ?.let { add(it) }
                        }
                    }
                    if (scopes.isNotEmpty()) put(id, scopes)
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    private fun encodeLyricSearchStates(
        map: Map<Long, Set<String>>
    ): String {
        val obj = JSONObject()
        for ((k, v) in map) {
            if (v.isNotEmpty()) obj.put(k.toString(), JSONArray(v.toList()))
        }
        return obj.toString()
    }

    /** Traducción automática de letras al abrir una
     *  (apagada por defecto): solo muestra la traducción
     *  guardada o traduce con conexión; sin conexión y sin
     *  traducción guardada, no hace nada y no inventa. */
    val autoTranslateLyrics: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_AUTO_TRANSLATE_LYRICS] ?: false
        }

    suspend fun setAutoTranslateLyrics(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AUTO_TRANSLATE_LYRICS] = enabled
        }
    }

    /** Orden guardado de Canciones (1.5.2), codificado por
     *  SongsSort; null = el A-Z de siempre. */
    val songsSort: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_SONGS_SORT]
    }

    suspend fun setSongsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_SONGS_SORT] = encoded
        }
    }

    /** Orden guardado de Artistas (1.5.2), codificado por
     *  ArtistsSort; null = el A-Z de siempre. */
    val artistsSort: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ARTISTS_SORT]
    }

    suspend fun setArtistsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ARTISTS_SORT] = encoded
        }
    }

    /** Orden guardado de Álbumes (1.5.2), codificado por
     *  AlbumsSort; null = el A-Z de siempre. */
    val albumsSort: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_ALBUMS_SORT]
    }

    suspend fun setAlbumsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_ALBUMS_SORT] = encoded
        }
    }

    /** Orden por defecto de Canciones: null = el de
     *  siempre (A a la Z). Solo se usa si no hay orden
     *  propio guardado en [songsSort]. */
    val defaultSongsSort: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_DEFAULT_SONGS_SORT]
    }

    suspend fun setDefaultSongsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_SONGS_SORT] = encoded
        }
    }

    /** Orden por defecto de Artistas (igual que arriba). */
    val defaultArtistsSort: Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_DEFAULT_ARTISTS_SORT]
        }

    suspend fun setDefaultArtistsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_ARTISTS_SORT] = encoded
        }
    }

    /** Orden por defecto de Álbumes (igual que arriba). */
    val defaultAlbumsSort: Flow<String?> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_DEFAULT_ALBUMS_SORT]
        }

    suspend fun setDefaultAlbumsSort(encoded: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_DEFAULT_ALBUMS_SORT] = encoded
        }
    }

    /** Letra integrada abierta en el Now Playing (recordado). */
    val npLyricsMode: Flow<Boolean> =
        context.dataStore.data.map { prefs ->
            prefs[KEY_NP_LYRICS_MODE] ?: false
        }

    suspend fun setNpLyricsMode(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_NP_LYRICS_MODE] = enabled
        }
    }

    /** Aural Light de Dynamic Aural: activado por defecto. */
    val cometEnabled: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_COMET_ENABLED] ?: true
    }

    suspend fun setCometEnabled(enabled: Boolean) {
        context.dataStore.edit { prefs ->
            prefs[KEY_COMET_ENABLED] = enabled
        }
    }

    /** Color de Aural Light: "auto" (primario del tema) o un hex "#RRGGBB" de otro tema. */
    val auralLightColor: Flow<String> = context.dataStore.data.map { prefs ->
        prefs[KEY_AURAL_LIGHT_COLOR] ?: "auto"
    }

    suspend fun setAuralLightColor(color: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AURAL_LIGHT_COLOR] = color
        }
    }

    // ------------------------- v1.0.8: orden de pestañas -------------------------

    /** Claves de pestañas de la biblioteca en el orden elegido por el usuario. */
    val libraryTabOrder: Flow<List<String>> = context.dataStore.data.map { prefs ->
        val raw = prefs[KEY_TAB_ORDER] ?: return@map defaultTabOrder
        try {
            val arr = JSONArray(raw)
            val list = List(arr.length()) { arr.getString(it) }
            // Si falta o sobra alguna clave (p. ej. tras una actualización),
            // se normaliza contra el orden por defecto sin perder las válidas.
            // "home" es la pestaña de inicio: si falta, va primera para todos.
            val valid = list.filter { it in defaultTabOrder }
            val withHome = if ("home" in valid) valid else listOf("home") + valid
            // Emisoras y Podcasts nacen tras Playlists también
            // para órdenes guardados antes de que existieran.
            val normalized = withHome.toMutableList()
            for (key in listOf("radio", "podcasts")) {
                if (key !in normalized) {
                    val anchor = normalized.indexOf("playlists")
                    val previous = if (key == "podcasts") {
                        normalized.indexOf("radio")
                    } else {
                        -1
                    }
                    val insertAt = when {
                        previous >= 0 -> previous + 1
                        anchor >= 0 -> anchor + 1
                        else -> normalized.size
                    }
                    normalized.add(insertAt, key)
                }
            }
            (normalized + defaultTabOrder.filter { it !in normalized })
        } catch (e: Exception) {
            defaultTabOrder
        }
    }

    suspend fun setLibraryTabOrder(order: List<String>) {
        context.dataStore.edit { prefs ->
            prefs[KEY_TAB_ORDER] = JSONArray(order).toString()
        }
    }

    // ------------------------- Letras .lrc -------------------------

    /** Flujo reactivo del mapa canción->archivo .lrc. */
    val lrcMap: Flow<Map<Long, String>> = context.dataStore.data.map { prefs ->
        decodeLrcMap(prefs[KEY_LRC_MAP])
    }

    /** Asocia un archivo .lrc a una canción. */
    suspend fun setLrcForSong(songId: Long, lrcPath: String) {
        context.dataStore.edit { prefs ->
            val map = decodeLrcMap(prefs[KEY_LRC_MAP]).toMutableMap()
            map[songId] = lrcPath
            prefs[KEY_LRC_MAP] = JSONObject(map.mapKeys { it.key.toString() } as Map<String, String>).toString()
        }
    }

    /** Quita la asociación de .lrc de una canción. */
    suspend fun removeLrcForSong(songId: Long) {
        context.dataStore.edit { prefs ->
            val map = decodeLrcMap(prefs[KEY_LRC_MAP]).toMutableMap()
            map.remove(songId)
            prefs[KEY_LRC_MAP] = JSONObject(map.mapKeys { it.key.toString() } as Map<String, String>).toString()
        }
    }

    /** Quita de una sola vez los datos de varias canciones (metadata,
     *  portada y letra) con un solo edit: borrar en lote hacía 3
     *  rewrites completos de ajustes por canción (150 con 50). */
    suspend fun clearSongData(songIds: Collection<Long>) {
        context.dataStore.edit { prefs ->
            val meta = decodeMetadata(prefs[KEY_CUSTOM_METADATA]).toMutableMap()
            songIds.forEach { meta.remove(it) }
            prefs[KEY_CUSTOM_METADATA] = encodeMetadata(meta)
            val covers = decodeCovers(prefs[KEY_CUSTOM_COVERS]).toMutableMap()
            songIds.forEach { covers.remove(it) }
            prefs[KEY_CUSTOM_COVERS] = encodeCovers(covers)
            val lrc = decodeLrcMap(prefs[KEY_LRC_MAP]).toMutableMap()
            songIds.forEach { lrc.remove(it) }
            prefs[KEY_LRC_MAP] = JSONObject(lrc.mapKeys { it.key.toString() } as Map<String, String>).toString()
            val bpm = decodeBpmMap(prefs[KEY_BPM_MAP]).toMutableMap()
            songIds.forEach { bpm.remove(it) }
            prefs[KEY_BPM_MAP] = encodeBpmMap(bpm)
            val searchStates = decodeLyricSearchStates(
                prefs[KEY_LYRIC_SEARCH_STATE]
            ).toMutableMap()
            songIds.forEach { searchStates.remove(it) }
            prefs[KEY_LYRIC_SEARCH_STATE] =
                encodeLyricSearchStates(searchStates)
        }
        // Al quitar las portadas, borrar también sus archivos locales
        // (igual que setCustomCover con "" lo hacía por canción).
        songIds.forEach { SongCoverStore.deleteCover(context, it) }
    }

    private fun decodeLrcMap(json: String?): Map<Long, String> {
        if (json.isNullOrBlank()) return emptyMap()
        return try {
            val obj = JSONObject(json)
            buildMap {
                obj.keys().forEach { k ->
                    k.toLongOrNull()?.let { put(it, obj.getString(k)) }
                }
            }
        } catch (e: Exception) { emptyMap() }
    }

    // ----------------------------- Despertador -----------------------------

    /** Flujo reactivo de la configuración del despertador (null = sin alarma). */
    val alarm: Flow<AlarmConfig?> = context.dataStore.data.map { prefs ->
        AlarmConfig.fromJson(prefs[KEY_ALARM])
    }

    /** Guarda la configuración del despertador (null la borra). */
    suspend fun setAlarm(config: AlarmConfig?) {
        context.dataStore.edit { prefs ->
            if (config == null) prefs.remove(KEY_ALARM)
            else prefs[KEY_ALARM] = config.toJson()
        }
    }

    // ----------------------------- Perfil -----------------------------

    /** Nombre del usuario (null = no dado). Solo vive en este teléfono. */
    /** Recordatorios con personalidad (racha, cumpleaños…). */
    val remindersEnabled: Flow<Boolean> = context.dataStore.data.map {
        it[KEY_REMINDERS_ENABLED] ?: true
    }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        context.dataStore.edit { it[KEY_REMINDERS_ENABLED] = enabled }
    }

    /** Estado guardado de los recordatorios (para el worker). */
    data class ReminderState(
        val lastReminderDate: String? = null,
        val lastReminderSentMs: Long = 0L,
        val ignoredReminders: Int = 0,
        val silenceUntil: String? = null,
        val lastAppOpenMs: Long = 0L,
        val variantsJson: String? = null,
        val caseDatesJson: String? = null
    )

    suspend fun reminderState(): ReminderState {
        val prefs = context.dataStore.data.first()
        return ReminderState(
            lastReminderDate = prefs[KEY_LAST_REMINDER_DATE],
            lastReminderSentMs = prefs[KEY_LAST_REMINDER_SENT_MS] ?: 0L,
            ignoredReminders = prefs[KEY_IGNORED_REMINDERS] ?: 0,
            silenceUntil = prefs[KEY_REMINDER_SILENCE_UNTIL],
            lastAppOpenMs = prefs[KEY_LAST_APP_OPEN_MS] ?: 0L,
            variantsJson = prefs[KEY_REMINDER_VARIANTS],
            caseDatesJson = prefs[KEY_REMINDER_CASE_DATES]
        )
    }

    suspend fun markAppOpened() {
        context.dataStore.edit {
            it[KEY_LAST_APP_OPEN_MS] = System.currentTimeMillis()
        }
    }

    suspend fun setLastReminder(dateKey: String, sentMs: Long) {
        context.dataStore.edit {
            it[KEY_LAST_REMINDER_DATE] = dateKey
            it[KEY_LAST_REMINDER_SENT_MS] = sentMs
        }
    }

    suspend fun setIgnoredReminders(count: Int) {
        context.dataStore.edit { it[KEY_IGNORED_REMINDERS] = count }
    }

    suspend fun setReminderSilenceUntil(dateKey: String?) {
        context.dataStore.edit {
            if (dateKey == null) it.remove(KEY_REMINDER_SILENCE_UNTIL)
            else it[KEY_REMINDER_SILENCE_UNTIL] = dateKey
        }
    }

    /** Marca un caso como avisado hoy (tope por caso y día). */
    suspend fun setReminderCaseDate(caseKey: String, dateKey: String) {
        context.dataStore.edit { prefs ->
            val json = try {
                JSONObject(prefs[KEY_REMINDER_CASE_DATES] ?: "{}")
            } catch (e: Exception) {
                JSONObject()
            }
            json.put(caseKey, dateKey)
            prefs[KEY_REMINDER_CASE_DATES] = json.toString()
        }
    }

    suspend fun setReminderVariant(caseKey: String, index: Int) {
        context.dataStore.edit { prefs ->
            val json = try {
                JSONObject(prefs[KEY_REMINDER_VARIANTS] ?: "{}")
            } catch (e: Exception) {
                JSONObject()
            }
            json.put(caseKey, index)
            prefs[KEY_REMINDER_VARIANTS] = json.toString()
        }
    }

    /**
     * Cruza la racha del historial con el ancla guardada (el
     * historial poda a 30 días; el ancla deja vivir rachas más
     * largas) y devuelve (racha actual, récord).
     */
    suspend fun updateStreakAnchor(info: StreakInfo): Pair<Int, Int> {
        var current = info.currentStreak
        var record = 0
        context.dataStore.edit { prefs ->
            val anchorDay = prefs[KEY_STREAK_ANCHOR_DAY]
            val anchorValue = prefs[KEY_STREAK_ANCHOR_VALUE] ?: 0
            current = when {
                info.listenedToday && anchorDay == info.todayKey ->
                    anchorValue
                info.listenedToday && anchorDay == info.yesterdayKey ->
                    anchorValue + 1
                info.listenedToday -> info.currentStreak
                anchorDay == info.yesterdayKey -> anchorValue
                else -> info.currentStreak
            }
            if (info.listenedToday) {
                prefs[KEY_STREAK_ANCHOR_DAY] = info.todayKey
                prefs[KEY_STREAK_ANCHOR_VALUE] = current
            }
            record = maxOf(prefs[KEY_BEST_STREAK] ?: 0, current)
            prefs[KEY_BEST_STREAK] = record
        }
        return current to record
    }

    val userName: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_USER_NAME]
    }

    /** Cumpleaños como "MM-dd" (sin año). Null = no dado. */
    val birthday: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIRTHDAY]
    }

    /** Foto de perfil: URI del recorte local. Null = sin foto. */
    val profilePhoto: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_PROFILE_PHOTO]?.takeIf { it.isNotBlank() }
    }

    /** Moods personalizados guardados (vacío si no hay). */
    val customMoods: Flow<List<CustomAuralMood>> =
        context.dataStore.data.map { prefs ->
            decodeCustomMoods(prefs[KEY_CUSTOM_MOODS])
        }

    /**
     * Mood guardado de «Tu mood», predefinido o
     * personalizado. Clave huérfana o desconocida cae en
     * Automático; nunca apunta a un mood borrado.
     */
    val auralMood: Flow<AuralMoodOption> =
        context.dataStore.data.map { prefs ->
            AuralMoodOption.resolve(
                prefs[KEY_AURAL_MOOD],
                decodeCustomMoods(prefs[KEY_CUSTOM_MOODS])
            )
        }

    /** Guarda el mood elegido; mood y Perfil leen esto. */
    suspend fun setAuralMood(mood: AuralMoodOption) {
        context.dataStore.edit { prefs ->
            prefs[KEY_AURAL_MOOD] = mood.key
        }
    }

    /** Resultado de crear/editar un mood personalizado. */
    enum class CustomMoodResult {
        OK, DUPLICATE_NAME, LIMIT, INVALID, NOT_FOUND
    }

    private fun moodNameTaken(
        name: String,
        customs: List<CustomAuralMood>,
        exceptId: String? = null
    ): Boolean {
        val normalized = normalizeMoodName(name)
        return AuralMood.entries.any {
            normalizeMoodName(it.label) == normalized
        } || customs.any {
            it.id != exceptId &&
                normalizeMoodName(it.name) == normalized
        }
    }

    /**
     * Crea un personalizado con id estable. Si
     * [select] es true queda elegido en la misma
     * escritura (crear desde Tu mood carga; desde Perfil
     * se crea sin seleccionar y sin gastar datos).
     */
    suspend fun createCustomMood(
        name: String,
        description: String,
        icon: AuralMood,
        select: Boolean
    ): Pair<CustomMoodResult, CustomAuralMood?> {
        val cleanName = sanitizeMoodName(name)
        val cleanDescription =
            sanitizeMoodDescription(description)
        if (cleanName.isBlank() ||
            cleanDescription.isBlank()
        ) {
            return CustomMoodResult.INVALID to null
        }
        var result = CustomMoodResult.OK
        var created: CustomAuralMood? = null
        context.dataStore.edit { prefs ->
            val customs =
                decodeCustomMoods(prefs[KEY_CUSTOM_MOODS])
            when {
                customs.size >= CUSTOM_MOODS_MAX ->
                    result = CustomMoodResult.LIMIT
                moodNameTaken(cleanName, customs) ->
                    result = CustomMoodResult.DUPLICATE_NAME
                else -> {
                    val mood = CustomAuralMood(
                        id = java.util.UUID.randomUUID()
                            .toString(),
                        name = cleanName,
                        description = cleanDescription,
                        icon = icon
                    )
                    created = mood
                    prefs[KEY_CUSTOM_MOODS] =
                        encodeCustomMoods(customs + mood)
                    if (select) {
                        prefs[KEY_AURAL_MOOD] = mood.key
                    }
                }
            }
        }
        return result to created
    }

    /**
     * Edita un personalizado en sitio (mismo id). Si era
     * el elegido, la opción resuelta cambia y la página
     * abierta recarga por su efecto; la caché vieja no
     * se reusa porque la clave lleva la descripción.
     */
    suspend fun updateCustomMood(
        id: String,
        name: String,
        description: String,
        icon: AuralMood
    ): CustomMoodResult {
        val cleanName = sanitizeMoodName(name)
        val cleanDescription =
            sanitizeMoodDescription(description)
        if (cleanName.isBlank() ||
            cleanDescription.isBlank()
        ) {
            return CustomMoodResult.INVALID
        }
        var result = CustomMoodResult.OK
        context.dataStore.edit { prefs ->
            val customs =
                decodeCustomMoods(prefs[KEY_CUSTOM_MOODS])
            when {
                customs.none { it.id == id } ->
                    result = CustomMoodResult.NOT_FOUND
                moodNameTaken(cleanName, customs, id) ->
                    result = CustomMoodResult.DUPLICATE_NAME
                else -> {
                    prefs[KEY_CUSTOM_MOODS] = encodeCustomMoods(
                        customs.map { mood ->
                            if (mood.id == id) {
                                mood.copy(
                                    name = cleanName,
                                    description =
                                        cleanDescription,
                                    icon = icon
                                )
                            } else {
                                mood
                            }
                        }
                    )
                }
            }
        }
        return result
    }

    /**
     * Borra un personalizado. Si era el elegido, la
     * selección cae en Automático en la misma escritura.
     */
    suspend fun deleteCustomMood(id: String) {
        context.dataStore.edit { prefs ->
            val customs =
                decodeCustomMoods(prefs[KEY_CUSTOM_MOODS])
            prefs[KEY_CUSTOM_MOODS] = encodeCustomMoods(
                customs.filterNot { it.id == id }
            )
            if (prefs[KEY_AURAL_MOOD] == "custom:$id") {
                prefs[KEY_AURAL_MOOD] =
                    AuralMood.AUTOMATIC.key
            }
        }
    }

    /** Guarda la foto de perfil (null o vacío = quitarla). */
    suspend fun setProfilePhoto(photoUri: String?) {
        context.dataStore.edit { prefs ->
            if (photoUri.isNullOrBlank()) prefs.remove(KEY_PROFILE_PHOTO)
            else prefs[KEY_PROFILE_PHOTO] = photoUri
        }
    }

    /** Quita la foto de perfil y borra su archivo local si consta. */
    suspend fun clearProfilePhoto() {
        val current = context.dataStore.data.first()[KEY_PROFILE_PHOTO]
        deleteProfilePhotoFile(current)
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_PROFILE_PHOTO)
        }
    }

    /** Borra el archivo del recorte; una ruta muerta se ignora. */
    private fun deleteProfilePhotoFile(photoUri: String?) {
        if (photoUri.isNullOrBlank()) return
        try {
            val path = Uri.parse(photoUri).path ?: return
            val file = File(path)
            // Solo archivos de la app: nunca una ruta ajena
            // que viniera de un respaldo restaurado.
            if (file.absolutePath.startsWith(
                    context.filesDir.absolutePath
                )
            ) {
                file.delete()
            }
        } catch (_: Exception) {
            // Sin archivo que borrar: la clave se quita igual.
        }
    }

    /** Si ya se mostró (o se descartó) la tarjeta de bienvenida del perfil. */
    val profileAsked: Flow<Boolean> = context.dataStore.data.map { prefs ->
        prefs[KEY_PROFILE_ASKED] ?: false
    }

    /** Fecha "yyyy-MM-dd" en que se mostró el modal de cumpleaños por última vez. */
    val birthdayShownDate: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_BIRTHDAY_SHOWN]
    }

    /** Guarda nombre y cumpleaños (birthdayMd null = sin fecha). */
    suspend fun setUserProfile(name: String, birthdayMd: String?) {
        context.dataStore.edit { prefs ->
            prefs[KEY_USER_NAME] = name.trim()
            if (birthdayMd == null) prefs.remove(KEY_BIRTHDAY)
            else prefs[KEY_BIRTHDAY] = birthdayMd
            prefs[KEY_PROFILE_ASKED] = true
        }
    }

    /** Marca la tarjeta de bienvenida como vista (el usuario eligió "Ahora no"). */
    suspend fun setProfileAsked() {
        context.dataStore.edit { prefs ->
            prefs[KEY_PROFILE_ASKED] = true
        }
    }

    /** Marca el día en que se mostró el modal de cumpleaños. */
    suspend fun setBirthdayShown(dateKey: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_BIRTHDAY_SHOWN] = dateKey
        }
    }

    /** Borra nombre, cumpleaños y foto (el perfil se va del teléfono). */
    suspend fun clearUserProfile() {
        val current = context.dataStore.data.first()[KEY_PROFILE_PHOTO]
        deleteProfilePhotoFile(current)
        context.dataStore.edit { prefs ->
            prefs.remove(KEY_USER_NAME)
            prefs.remove(KEY_BIRTHDAY)
            prefs.remove(KEY_PROFILE_PHOTO)
        }
    }

    // ----------------------------- Novedades -----------------------------

    /** Funciones nuevas ya vistas por el usuario (claves de FeatureKeys). */
    val seenFeatures: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[KEY_SEEN_FEATURES] ?: emptySet()
    }

    /** Marca una función nueva como vista (su puntito desaparece). */
    suspend fun markFeatureSeen(key: String) {
        // La presentación de Aurelio ("auri", FeatureKeys.AURI)
        // también al espejo síncrono: el próximo arranque entra
        // directo sin esperar a DataStore.
        if (key == "auri") StartupPrefs.putAuriSeen(context, true)
        context.dataStore.edit { prefs ->
            val current = prefs[KEY_SEEN_FEATURES] ?: emptySet()
            prefs[KEY_SEEN_FEATURES] = current + key
        }
    }

    /** Última versión de la que se mostraron las novedades (null = nunca). */
    val lastNewsVersion: Flow<String?> = context.dataStore.data.map { prefs ->
        prefs[KEY_LAST_NEWS_VERSION]
    }

    /** Guarda la versión de las novedades mostradas. */
    suspend fun setLastNewsVersion(version: String) {
        context.dataStore.edit { prefs ->
            prefs[KEY_LAST_NEWS_VERSION] = version
        }
    }

    // ----------------------------- Respaldo -----------------------------

    /**
     * Claves que entran en el respaldo: todo lo que el usuario perdería
     * al desinstalar (playlists, favoritos, metadatos, portadas, letras,
     * tema, isla, pestañas y despertador). Fuera quedan los datos
     * transitorios (última reproducción, playlist del día, avisos de
     * actualización y marcadores estacionales).
     */
    private val backupStringKeys = listOf(
        "playlists_json" to KEY_PLAYLISTS,
        "favorites_json" to KEY_FAVORITES,
        "lrc_map_json" to KEY_LRC_MAP,
        "app_theme" to KEY_THEME,
        "icon_style" to KEY_ICON_STYLE,
        "custom_covers_json" to KEY_CUSTOM_COVERS,
        "favorite_order_json" to KEY_FAVORITE_ORDER,
        "playlist_covers_json" to KEY_PLAYLIST_COVERS,
        // Foto de álbum: mismo patrón que la portada de canción
        // (viaja el mapa; los archivos locales no van dentro del
        // JSON y una ruta muerta se ignora al restaurar).
        "album_covers_json" to KEY_ALBUM_COVERS,
        "playlist_play_counts_json" to KEY_PLAYLIST_PLAY_COUNTS,
        "custom_metadata_json" to KEY_CUSTOM_METADATA,
        "bpm_map_json" to KEY_BPM_MAP,
        "lyric_offset_map_json" to KEY_LYRIC_OFFSET_MAP,
        "lyric_source" to KEY_LYRIC_SOURCE,
        "lyric_search_state_json" to KEY_LYRIC_SEARCH_STATE,
        "songs_sort" to KEY_SONGS_SORT,
        "artists_sort" to KEY_ARTISTS_SORT,
        "albums_sort" to KEY_ALBUMS_SORT,
        "default_songs_sort" to KEY_DEFAULT_SONGS_SORT,
        "default_artists_sort" to KEY_DEFAULT_ARTISTS_SORT,
        "default_albums_sort" to KEY_DEFAULT_ALBUMS_SORT,
        "download_quality" to KEY_DOWNLOAD_QUALITY,
        "streaming_quality" to KEY_STREAMING_QUALITY,
        "streaming_format" to KEY_STREAMING_FORMAT,
        "hidden_folders_json" to KEY_HIDDEN_FOLDERS,
        "included_folders_json" to KEY_INCLUDED_FOLDERS,
        "library_tab_order" to KEY_TAB_ORDER,
        "island_appearance" to KEY_ISLAND_APPEARANCE,
        "aural_light_color" to KEY_AURAL_LIGHT_COLOR,
        "alarm_json" to KEY_ALARM,
        "user_name" to KEY_USER_NAME,
        "birthday_md" to KEY_BIRTHDAY,
        // Foto de perfil: viaja la URI como en las portadas;
        // el archivo local no va dentro del JSON y una ruta
        // muerta al restaurar cae en la inicial de siempre.
        "profile_photo" to KEY_PROFILE_PHOTO,
        "aural_mood" to KEY_AURAL_MOOD,
        "custom_moods_json" to KEY_CUSTOM_MOODS
    )

    private val backupBooleanKeys = listOf(
        "island_enabled" to KEY_ISLAND_ENABLED,
        "comet_enabled" to KEY_COMET_ENABLED,
        "lyric_auto_translate" to KEY_AUTO_TRANSLATE_LYRICS,
        "lyric_approx_glow_enabled" to
            KEY_LYRIC_APPROX_GLOW_ENABLED,
        "profile_asked" to KEY_PROFILE_ASKED,
        "hide_folder_dialog_dismissed" to KEY_HIDE_FOLDER_DIALOG_DISMISSED,
        "ask_download_quality" to KEY_ASK_DOWNLOAD_QUALITY
    )

    /**
     * Exporta el respaldo como JSON: versión, fecha, valores de las
     * claves y el contenido de los archivos .lrc guardados por la app
     * (los de filesDir, que se pierden al desinstalar).
     */
    /**
     * Exporta el respaldo como JSON (versión 2): versión, fecha, valores de
     * las claves, el contenido de los archivos .lrc guardados por la app
     * (los de filesDir, que se pierden al desinstalar), el índice
     * título+artista de cada canción referenciada (para casar en otro
     * equipo, donde los IDs de MediaStore son distintos) y el historial
     * del Top 10. [songs] debe ser la biblioteca actual (tags originales).
     */
    suspend fun exportBackupJson(songs: List<Song>, historyRawJson: String?): String =
        withContext(Dispatchers.IO) {
            val prefs = context.dataStore.data.first()
            val data = JSONObject()
            for ((name, key) in backupStringKeys) {
                prefs[key]?.let { data.put(name, it) }
            }
            for ((name, key) in backupBooleanKeys) {
                prefs[key]?.let { data.put(name, it) }
            }
            // Letras guardadas por la app: van dentro del JSON.
            // La de Auto con la clave del id y cada fuente con
            // "id:fuente" (1.5.3: todas las fuentes guardadas
            // viajan, ninguna se pierde al restaurar).
            val lyrics = JSONObject()
            val filesDirPath = context.filesDir.absolutePath
            decodeLrcMap(prefs[KEY_LRC_MAP]).forEach { (id, path) ->
                if (path.startsWith(filesDirPath)) {
                    try {
                        val file = File(path)
                        if (file.exists()) lyrics.put(id.toString(), file.readText())
                    } catch (e: Exception) {
                        // Esa letra no entra en el respaldo
                    }
                }
            }
            val sourceLyricsDir = File(context.filesDir, "lyrics-sources")
            sourceLyricsDir.listFiles()?.forEach { file ->
                val match = SOURCE_LYRIC_FILE_REGEX
                    .matchEntire(file.name) ?: return@forEach
                try {
                    if (file.isFile && file.length() > 0) {
                        lyrics.put(
                            "${match.groupValues[1]}:${match.groupValues[2]}",
                            file.readText()
                        )
                    }
                } catch (e: Exception) {
                    // Esa fuente no entra en el respaldo
                }
            }
            // Índice v2: solo las canciones referenciadas por algún dato.
            val referenced = mutableSetOf<Long>()
            prefs[KEY_PLAYLISTS]?.let { decodePlaylists(it).forEach { pl -> referenced.addAll(pl.songIds) } }
            prefs[KEY_FAVORITES]?.let { referenced.addAll(decodeFavorites(it)) }
            prefs[KEY_FAVORITE_ORDER]?.let { referenced.addAll(decodeFavoriteOrder(it)) }
            prefs[KEY_CUSTOM_COVERS]?.let { referenced.addAll(decodeCovers(it).keys) }
            prefs[KEY_CUSTOM_METADATA]?.let { referenced.addAll(decodeMetadata(it).keys) }
            prefs[KEY_LRC_MAP]?.let { referenced.addAll(decodeLrcMap(it).keys) }
            // Canciones que solo tienen letra de una fuente
            // también necesitan su índice para remapear.
            lyrics.keys().forEach { key ->
                key.substringBefore(':').toLongOrNull()
                    ?.let { referenced.add(it) }
            }
            AlarmConfig.fromJson(prefs[KEY_ALARM])?.let { referenced.addAll(it.songIds) }
            referenced.addAll(parseHistoryIds(historyRawJson))
            val byId = songs.associateBy { it.id }
            val songKeys = JSONObject()
            for (id in referenced) {
                byId[id]?.let { songKeys.put(id.toString(), SongKey.fromSong(it).toJson()) }
            }
            JSONObject().apply {
                put("version", 2)
                put("exportedAt", System.currentTimeMillis())
                put("prefs", data)
                put("lyrics", lyrics)
                put("songs", songKeys)
                if (!historyRawJson.isNullOrBlank()) {
                    try {
                        put("history", JSONObject(historyRawJson))
                    } catch (e: Exception) {
                        // Historial corrupto: el respaldo sale sin él.
                    }
                }
            }.toString()
        }

    /** IDs de canción mencionados en el JSON crudo del historial. */
    private fun parseHistoryIds(historyRawJson: String?): Set<Long> {
        if (historyRawJson.isNullOrBlank()) return emptySet()
        return try {
            val ids = mutableSetOf<Long>()
            val root = JSONObject(historyRawJson)
            root.optJSONObject("totals")?.let { totals ->
                val keys = totals.keys()
                while (keys.hasNext()) {
                    keys.next().toLongOrNull()?.let { ids.add(it) }
                }
            }
            val days = root.optJSONObject("days") ?: return ids
            val dayKeys = days.keys()
            while (dayKeys.hasNext()) {
                val songsObj = days.optJSONObject(dayKeys.next())?.optJSONObject("songs")
                    ?: continue
                val keys = songsObj.keys()
                while (keys.hasNext()) {
                    keys.next().toLongOrNull()?.let { ids.add(it) }
                }
            }
            ids
        } catch (e: Exception) {
            emptySet()
        }
    }

    /**
     * Importa un respaldo: reemplaza los datos actuales con los del JSON
     * y restaura los archivos .lrc (regenerando sus rutas en filesDir).
     * Devuelve false si el JSON no es un respaldo válido.
     */
    /** Resultado de importar: si fue válido y el historial remapeado (v2) para guardar. */
    data class BackupImportResult(val ok: Boolean, val historyJson: String? = null)

    /**
     * Importa un respaldo. v1 (sin índice): copia textual, como antes
     * (mismo equipo). v2: remapea cada ID por título+artista contra la
     * biblioteca actual [songs]; lo que no tiene coincidencia se descarta
     * en silencio. Devuelve el historial remapeado para que quien llama
     * lo guarde en PlayHistoryStore.
     */
    suspend fun importBackupJson(json: String, songs: List<Song>): BackupImportResult =
        withContext(Dispatchers.IO) {
            try {
                val root = JSONObject(json)
                val version = root.optInt("version", -1)
                if (version != 1 && version != 2) return@withContext BackupImportResult(false)
                val prefsJson = root.optJSONObject("prefs")
                    ?: return@withContext BackupImportResult(false)
                val lyricsJson = root.optJSONObject("lyrics")

                // v2: resolver IDs viejos → IDs locales. v1: sin remapeo.
                val remap: Map<Long, Long>? = if (version == 2) {
                    val stored = mutableMapOf<Long, SongKey>()
                    val songsJson = root.optJSONObject("songs")
                    if (songsJson != null) {
                        val keys = songsJson.keys()
                        while (keys.hasNext()) {
                            val k = keys.next()
                            val id = k.toLongOrNull() ?: continue
                            SongKey.fromJson(songsJson.optJSONObject(k))?.let { stored[id] = it }
                        }
                    }
                    resolveSongKeys(stored, songs)
                } else {
                    null
                }

                context.dataStore.edit { prefs ->
                    for ((name, key) in backupStringKeys) {
                        if (!prefsJson.has(name)) continue
                        val raw = prefsJson.getString(name)
                        prefs[key] = if (remap == null) {
                            raw
                        } else {
                            when (name) {
                                "playlists_json" ->
                                    encodePlaylists(remapPlaylists(decodePlaylists(raw), remap))
                                "favorites_json" ->
                                    JSONArray(decodeFavorites(raw).mapNotNull { remap[it] }).toString()
                                "favorite_order_json" ->
                                    JSONArray(decodeFavoriteOrder(raw).mapNotNull { remap[it] }.distinct()).toString()
                                "custom_covers_json" ->
                                    encodeCovers(remapKeyedMap(decodeCovers(raw), remap))
                                "custom_metadata_json" ->
                                    encodeMetadata(remapKeyedMap(decodeMetadata(raw), remap))
                                "bpm_map_json" ->
                                    encodeBpmMap(remapKeyedMap(decodeBpmMap(raw), remap))
                                "lyric_offset_map_json" ->
                                    encodeLyricOffsetMap(remapKeyedMap(decodeLyricOffsetMap(raw), remap))
                                "lyric_search_state_json" ->
                                    encodeLyricSearchStates(remapKeyedMap(decodeLyricSearchStates(raw), remap))
                                // El mapa de letras se reescribe abajo con rutas nuevas.
                                "lrc_map_json" -> raw
                                "alarm_json" -> remapAlarm(raw, remap)
                                else -> raw
                            }
                        }
                    }
                    for ((name, key) in backupBooleanKeys) {
                        if (prefsJson.has(name)) prefs[key] = prefsJson.getBoolean(name)
                    }
                    // Personalizados del respaldo: se
                    // sanean al entrar y la selección nunca
                    // queda huérfana (respaldo viejo sin la
                    // clave, JSON roto o mood borrado caen
                    // en Automático).
                    if (prefsJson.has("custom_moods_json")) {
                        prefs[KEY_CUSTOM_MOODS] =
                            encodeCustomMoods(
                                decodeCustomMoods(
                                    prefs[KEY_CUSTOM_MOODS]
                                )
                            )
                    }
                    val restoredCustoms = decodeCustomMoods(
                        prefs[KEY_CUSTOM_MOODS]
                    )
                    val restoredSelection =
                        AuralMoodOption.resolve(
                            prefs[KEY_AURAL_MOOD],
                            restoredCustoms
                        )
                    prefs[KEY_AURAL_MOOD] =
                        restoredSelection.key
                }
                // Letras: escribir los archivos y regenerar las rutas del mapa
                // (las rutas viejas de filesDir no valen en otra instalación;
                // las rutas fuera de filesDir se conservan tal cual). En v2
                // los archivos se guardan con el ID local nuevo.
                if (prefsJson.has("lrc_map_json")) {
                    val importedMap = decodeLrcMap(prefsJson.getString("lrc_map_json"))
                    val newMap = writeLyricsFiles(importedMap, lyricsJson, remap)
                    context.dataStore.edit { prefs ->
                        prefs[KEY_LRC_MAP] = JSONObject(
                            newMap.mapKeys { it.key.toString() } as Map<String, String>
                        ).toString()
                    }
                }
                // Letras por fuente del respaldo (1.5.3): cada
                // "id:fuente" vuelve a su archivo, con el id
                // remapeado en v2. Respaldos viejos no traen
                // estas claves y no pasa nada.
                writeSourceLyricsFiles(lyricsJson, remap)
                val historyJson = if (version == 2 && remap != null) {
                    remapHistory(root.optJSONObject("history"), remap)
                } else {
                    null
                }
                BackupImportResult(true, historyJson)
            } catch (e: Exception) {
                BackupImportResult(false)
            }
        }

    /** Remapea un mapa id → valor; si dos viejos caen en el mismo nuevo, gana el primero. */
    private fun <V> remapKeyedMap(map: Map<Long, V>, remap: Map<Long, Long>): Map<Long, V> {
        val out = LinkedHashMap<Long, V>()
        for ((oldId, value) in map) {
            val newId = remap[oldId] ?: continue
            out.putIfAbsent(newId, value)
        }
        return out
    }

    private fun remapPlaylists(list: List<Playlist>, remap: Map<Long, Long>): List<Playlist> =
        list.map { pl ->
            pl.copy(songIds = pl.songIds.mapNotNull { remap[it] }.distinct())
        }

    /** Remapea la alarma: si era por canción y ninguna existe aquí, queda apagada. */
    private fun remapAlarm(raw: String, remap: Map<Long, Long>): String {
        val config = AlarmConfig.fromJson(raw) ?: return raw
        val mapped = config.songIds.mapNotNull { remap[it] }.distinct()
        val fixed = if (config.mode == "song" && config.songIds.isNotEmpty() && mapped.isEmpty()) {
            config.copy(songIds = emptyList(), enabled = false)
        } else {
            config.copy(songIds = mapped)
        }
        return fixed.toJson()
    }

    /** Nombre de archivo de letra de una fuente concreta. */
    private val SOURCE_LYRIC_FILE_REGEX =
        Regex("""lyrics_(-?\d+)_([a-z]+)\.lrc""")

    /** Restaura las letras por fuente ("id:fuente") del respaldo. */
    private fun writeSourceLyricsFiles(
        lyricsJson: JSONObject?,
        remap: Map<Long, Long>?
    ) {
        if (lyricsJson == null) return
        val dir = File(context.filesDir, "lyrics-sources")
        lyricsJson.keys().forEach { key ->
            val parts = key.split(":", limit = 2)
            if (parts.size != 2) return@forEach
            val oldId = parts[0].toLongOrNull() ?: return@forEach
            val sourceId = parts[1]
            if (!sourceId.matches(Regex("[a-z]+"))) return@forEach
            val newId = remap?.get(oldId)
                ?: if (remap == null) oldId else return@forEach
            val content = lyricsJson.optString(key)
            if (content.isBlank()) return@forEach
            try {
                dir.mkdirs()
                File(dir, "lyrics_${newId}_$sourceId.lrc")
                    .writeText(content)
            } catch (e: Exception) {
                // Esa fuente no se restauró; la de Auto manda
            }
        }
    }

    /**
     * Escribe los archivos .lrc importados y devuelve el mapa nuevo.
     * [remap] null = v1 (mismos IDs); en v2 los archivos se nombran con
     * el ID local y las entradas sin coincidencia se descartan.
     */
    private fun writeLyricsFiles(
        importedMap: Map<Long, String>,
        lyricsJson: JSONObject?,
        remap: Map<Long, Long>?
    ): Map<Long, String> {
        val filesDirPath = context.filesDir.absolutePath
        val newMap = mutableMapOf<Long, String>()
        for ((oldId, path) in importedMap) {
            val newId = remap?.get(oldId) ?: if (remap == null) oldId else continue
            if (path.startsWith(filesDirPath)) {
                val baseName = path.substringAfterLast('/')
                val fileName = if (baseName.startsWith("lyrics_") && baseName.endsWith(".lrc")) {
                    "lyrics_$newId.lrc"
                } else {
                    baseName
                }
                val target = File(context.filesDir, fileName)
                val content = lyricsJson?.optString(oldId.toString())
                if (!content.isNullOrEmpty()) {
                    try {
                        target.writeText(content)
                    } catch (e: Exception) {
                        // Se conserva la ruta aunque el archivo falle
                    }
                }
                newMap[newId] = target.absolutePath
            } else {
                newMap[newId] = path
            }
        }
        return newMap
    }

    /** Remapea el historial del Top 10 (suma segundos si dos viejos caen en el mismo nuevo). */
    private fun remapHistory(historyJson: JSONObject?, remap: Map<Long, Long>): String? {
        if (historyJson == null) return null
        return try {
            val days = historyJson.optJSONObject("days") ?: return historyJson.toString()
            val dayKeys = days.keys()
            val dayList = mutableListOf<String>()
            while (dayKeys.hasNext()) dayList.add(dayKeys.next())
            for (dayKey in dayList) {
                val day = days.optJSONObject(dayKey) ?: continue
                val songsObj = day.optJSONObject("songs") ?: continue
                val newSongs = JSONObject()
                var newTotal = 0L
                var nonSongSeconds = 0L
                val keys = songsObj.keys()
                val idList = mutableListOf<String>()
                while (keys.hasNext()) idList.add(keys.next())
                for (idStr in idList) {
                    val oldId = idStr.toLongOrNull() ?: continue
                    val entry = songsObj.optJSONObject(idStr) ?: continue
                    // Radio/podcasts de un respaldo viejo: fuera de
                    // las canciones y de su agregado diario (si no,
                    // el detalle se pierde al remapear y daily se
                    // queda con sus segundos para siempre). El día
                    // se conserva: la racha cuenta todo.
                    if (com.aural.player.shared
                            .isRadioOrPodcastHistoryId(oldId)
                    ) {
                        nonSongSeconds += entry.optLong("seconds")
                        continue
                    }
                    val newId = remap[oldId] ?: continue
                    val seconds = entry.optLong("seconds")
                    val existing = newSongs.optJSONObject(newId.toString())
                    if (existing != null) {
                        existing.put("seconds", existing.optLong("seconds") + seconds)
                        existing.remove("plays")
                        existing.remove("genre")
                    } else {
                        newSongs.put(newId.toString(), JSONObject(entry.toString()))
                    }
                    newTotal += seconds
                }
                day.put("songs", newSongs)
                day.put("seconds", newTotal)
                if (nonSongSeconds != 0L) {
                    historyJson.optJSONObject("daily")
                        ?.optJSONObject(dayKey)?.let { agg ->
                            agg.put(
                                "seconds",
                                (agg.optLong("seconds") -
                                    nonSongSeconds).coerceAtLeast(0L)
                            )
                        }
                }
            }
            // Totales históricos v2: mismo remapeo, sumando si chocan.
            // Respaldos viejos sin totals quedan como están: el store
            // los siembra al leer (migración honesta).
            historyJson.optJSONObject("totals")?.let { totals ->
                val newTotals = JSONObject()
                val keys = totals.keys()
                val idList = mutableListOf<String>()
                while (keys.hasNext()) idList.add(keys.next())
                for (idStr in idList) {
                    val oldId = idStr.toLongOrNull() ?: continue
                    if (com.aural.player.shared
                            .isRadioOrPodcastHistoryId(oldId)
                    ) continue
                    val newId = remap[oldId] ?: continue
                    val entry = totals.optJSONObject(idStr) ?: continue
                    val existing = newTotals.optJSONObject(newId.toString())
                    if (existing != null) {
                        existing.put(
                            "seconds",
                            existing.optLong("seconds") + entry.optLong("seconds")
                        )
                        existing.remove("plays")
                        existing.remove("genre")
                    } else {
                        newTotals.put(
                            newId.toString(), JSONObject(entry.toString())
                        )
                    }
                }
                historyJson.put("totals", newTotals)
            }
            historyJson.toString()
        } catch (e: Exception) {
            null
        }
    }
}

/** Clave "yyyy-MM-dd" del día actual (para mostrar el modal una vez al día). */
fun todayDateKey(): String =
    java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date())

/** ¿Hoy es el cumpleaños guardado ("MM-dd")? El 29 de febrero se celebra el 28 en años no bisiestos. */
fun isBirthdayToday(monthDay: String): Boolean {
    val cal = java.util.Calendar.getInstance()
    val month = cal.get(java.util.Calendar.MONTH) + 1
    val day = cal.get(java.util.Calendar.DAY_OF_MONTH)
    val today = "%02d-%02d".format(month, day)
    if (monthDay == today) return true
    if (monthDay == "02-29" && today == "02-28") {
        val year = cal.get(java.util.Calendar.YEAR)
        val leap = (year % 4 == 0 && year % 100 != 0) || year % 400 == 0
        if (!leap) return true
    }
    return false
}

/**
 * Casos personalizados por combinación de nombre + fecha de cumpleaños.
 * Devuelve el nombre especial o null si no aplica. El saludo y el modal
 * de cumpleaños pueden usar nombres distintos para el mismo caso.
 */
private fun specialDisplayName(name: String, monthDay: String?, forBirthday: Boolean): String? {
    if (monthDay == null) return null
    val first = name.trim().split(" ").firstOrNull()
        ?.lowercase(java.util.Locale.ROOT) ?: return null
    return when {
        first in listOf("vanesa", "ness", "nessa") && monthDay == "11-13" ->
            if (forBirthday) "PurryPrincesa" else "Purry"
        first in listOf("frank", "sensato") && monthDay == "10-24" -> "Sensato🗿"
        else -> null
    }
}

/** Nombre que muestra el mensaje de cumpleaños. Solo la combinación
 * Vanesa/Ness/Nessa + 13 de noviembre usa "PurryPrincesa". */
fun birthdayDisplayName(name: String, monthDay: String): String {
    val clean = name.trim()
    return specialDisplayName(clean, monthDay, forBirthday = true) ?: clean
}

/** Nombre que muestra el saludo personalizado (primer nombre). Solo la
 * combinación Vanesa/Ness/Nessa + 13 de noviembre usa "Purry". */
fun greetingDisplayName(name: String?, monthDay: String?): String? {
    if (name.isNullOrBlank()) return null
    val clean = name.trim()
    specialDisplayName(clean, monthDay, forBirthday = false)?.let { return it }
    return clean.split(" ").firstOrNull()?.takeIf { it.isNotBlank() }
}

/**
 * Puerta del ahorro de datos: activo solo con el ajuste
 * encendido Y en conexión medida (datos móviles). En Wi-Fi
 * nunca cambia nada. El ViewModel mantiene [enabled] al día
 * desde DataStore para que las superficies sin ViewModel
 * (portadas, pre-resolución) lo lean sin suspender.
 */
object DataSaverGate {
    @Volatile
    var enabled: Boolean = true

    fun active(context: android.content.Context): Boolean {
        if (!enabled) return false
        val cm = context.getSystemService(
            android.content.Context.CONNECTIVITY_SERVICE
        ) as? android.net.ConnectivityManager ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork)
            ?: return false
        if (!caps.hasCapability(
                android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET
            )
        ) return false
        val unmetered = caps.hasTransport(
            android.net.NetworkCapabilities.TRANSPORT_WIFI
        ) || caps.hasTransport(
            android.net.NetworkCapabilities.TRANSPORT_ETHERNET
        ) || caps.hasCapability(
            android.net.NetworkCapabilities.NET_CAPABILITY_NOT_METERED
        )
        return !unmetered
    }
}
