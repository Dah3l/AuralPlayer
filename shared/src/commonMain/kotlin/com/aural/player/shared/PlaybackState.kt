package com.aural.player.shared

/** Modo de repetición: el botón de modo cicla OFF → ALL → ONE → aleatorio. */
enum class RepeatMode { OFF, ALL, ONE }

/** Parada programada: al terminar la canción o al terminar la lista. */
enum class StopMode { SONG, QUEUE }

/** Avance real de un fundido de audio en curso (para la capa visual). */
data class CrossfadeVisualState(
    val fromPath: String,
    val toPath: String,
    /** 0..1: 0 arranca desde la canción anterior, 1 entra la siguiente. */
    val progress: Float
)

/** Estado completo de la pantalla principal de escritorio. */
data class PlaybackState(
    val songs: List<Song> = emptyList(),
    /** Cola actual: la lista desde la que se está reproduciendo. */
    val queue: List<Song> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val scanning: Boolean = true,
    val error: String? = null,
    val volume: Int = 100,
    val muted: Boolean = false,
    val theme: AppTheme = AppTheme.BOSQUE,
    val folders: List<String> = emptyList(),
    val playlists: List<Playlist> = emptyList(),
    /** Favoritas: rutas de archivo marcadas con el corazón. */
    val favorites: Set<String> = emptySet(),
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val shuffleEnabled: Boolean = false,
    val playbackSpeed: Float = 1f,
    /** Minutos del temporizador de suspensión, si hay uno activo. */
    val sleepMinutes: Int? = null,
    val stopMode: StopMode? = null,
    /** Ecualizador: activado, preamp y ganancia por banda (dB, -12..12). */
    val eqEnabled: Boolean = false,
    val eqPreamp: Float = 0f,
    val eqAmps: List<Float> = emptyList(),
    /** Frecuencias centrales de las bandas (Hz), las reporta VLC. */
    val eqBandFrequencies: List<Float> = emptyList(),
    /** Descargas del catálogo: resultados de la última búsqueda. */
    val youTubeResults: List<YoutubeResult> = emptyList(),
    /** Búsqueda en el catálogo en curso. */
    val youTubeSearching: Boolean = false,
    /** Error de búsqueda o descarga en línea. */
    val youTubeError: String? = null,
    /** Descargas del catálogo en curso o terminadas. */
    val downloads: List<YoutubeDownload> = emptyList(),
    /** Isla flotante: visible. */
    val islandEnabled: Boolean = true,
    /** Cometa de Aural Light en la isla. */
    val cometEnabled: Boolean = true,
    /** Apariencia de la isla: "auto" (tema) o "classic" (negra). */
    val islandAppearance: String = "auto",
    /** Color de los botones de la isla ("#RRGGBB") o null = primario del tema. */
    val islandButtonColorHex: String? = null,
    /** Color del cometa Aural Light ("#RRGGBB") o null = primario del tema. */
    val islandCometColorHex: String? = null,
    /** Fundido entre canciones (crossfade): apagado por defecto, como en Android. */
    val crossfadeEnabled: Boolean = false,
    /** Duración del fundido en segundos (1..12, 5 por defecto). */
    val crossfadeSeconds: Int = 5,
    /** Fundido al saltar con Next/Prev: encendido por defecto. */
    val skipFadeEnabled: Boolean = true,
    /** Fundido visual de la portada: encendido por defecto. */
    val visualCrossfadeEnabled: Boolean = true,
    /** Fundido de audio corriendo ahora mismo (null si no hay). */
    val crossfadeVisual: CrossfadeVisualState? = null,
    /** Ahorro de datos en línea (gana a la velocidad). */
    val dataSaver: Boolean = true,
    /** Formato/bitrate real de lo que suena en línea. */
    val streamLabel: String? = null,
    /** Resolviendo la pista en línea tocada. */
    val onlineLoading: Boolean = false,
    /** Buffering real del motor (VLC) tras resolver la pista. */
    val isBuffering: Boolean = false,
    /** Porcentaje de caché reportado por VLC (0..100). */
    val bufferPercent: Float = 0f,
    /** Aurelio ya se presentó en esta PC. */
    val auriSeen: Boolean = false,
    /** Tamaño de letra elegido (aA), 0.85..1.4. */
    val lyricFontScale: Float = 1f,
    val moodKey: String = "automatic",
    val customMoodsEncoded: String = "",
    val followedArtistsEncoded: String = ""
) {
    val currentSong: Song? get() = queue.getOrNull(currentIndex)
}
