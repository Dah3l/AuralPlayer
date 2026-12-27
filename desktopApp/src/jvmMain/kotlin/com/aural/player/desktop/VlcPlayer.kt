package com.aural.player.desktop

import com.sun.jna.NativeLibrary
import uk.co.caprica.vlcj.factory.MediaPlayerFactory
import uk.co.caprica.vlcj.factory.discovery.NativeDiscovery
import uk.co.caprica.vlcj.player.base.Equalizer
import uk.co.caprica.vlcj.player.base.MediaPlayer
import uk.co.caprica.vlcj.player.base.MediaPlayerEventAdapter
import java.io.File

/**
 * Motor de reproducción con VLCJ (LibVLC). Sin video: solo audio.
 *
 * Las librerías de VLC viajan DENTRO del instalador (carpeta `vlc`
 * junto a los recursos de la app); el usuario no necesita VLC
 * instalado. Si no se encuentran las incluidas, se intenta la
 * instalación de VLC del sistema como respaldo.
 */
class VlcPlayer(
    private val onFinished: () -> Unit,
    private val onError: (String) -> Unit,
    private val onBuffering: (Float) -> Unit = {}
) {
    companion object {
        /** Ruta del registro de VLC (diagnóstico de fallos de reproducción). */
        val LOG_PATH: String =
            File(System.getProperty("java.io.tmpdir"), "aural-vlc.log").absolutePath
    }

    private var factory: MediaPlayerFactory? = null
    private var player: MediaPlayer? = null

    // Segundo reproductor para el fundido entre canciones: la
    // entrante suena en él mientras la saliente se apaga; al
    // terminar el fundido se promueve a principal.
    private var secondary: MediaPlayer? = null
    private var mainFadeFactor: Float = 1f
    private var secondaryFadeFactor: Float = 0f

    /** Velocidad elegida: VLC la pierde al cambiar de pista, se reaplica al sonar. */
    private var currentRate: Float = 1f

    /** Volumen y silencio actuales: se reaplican en cada pista, como la velocidad. */
    private var currentVolume: Int = 100
    private var currentMuted: Boolean = false

    /** Ecualizador reutilizado entre aplicaciones (VLC lo toma por referencia). */
    private var equalizer: Equalizer? = null

    /** Mensaje del último fallo de inicialización, para mostrarlo en la UI. */
    var initError: String? = null
        private set

    /** Dónde se buscó VLC y qué se encontró: diagnóstico para la UI. */
    var diagnostics: String? = null
        private set

    val isPlaying: Boolean get() = player?.status()?.isPlaying() == true
    val hasSecondary: Boolean get() = secondary != null

    private fun newPlayer(): MediaPlayer {
        return factory!!.mediaPlayers().newMediaPlayer().apply {
            events().addMediaPlayerEventListener(object : MediaPlayerEventAdapter() {
                override fun finished(mediaPlayer: MediaPlayer) {
                    // Solo el principal avisa fin de pista: el
                    // secundario del fundido se promueve antes.
                    if (mediaPlayer === player) onFinished()
                }

                override fun buffering(mediaPlayer: MediaPlayer, newCache: Float) {
                    if (mediaPlayer === player) onBuffering(newCache)
                }

                override fun paused(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer === player) onBuffering(100f)
                }

                override fun stopped(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer === player) onBuffering(100f)
                }

                override fun playing(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer === player) onBuffering(100f)
                    // La velocidad se pierde al cambiar de pista:
                    // se reaplica cada vez que una empieza a sonar.
                    if (currentRate != 1f) {
                        try {
                            mediaPlayer.controls().setRate(currentRate)
                        } catch (_: Throwable) {
                        }
                    }
                    // Volumen y silencio también se reaplican en cada
                    // pista, con el factor del fundido si corre: la
                    // entrante no debe saltar a volumen completo.
                    try {
                        val factor = if (mediaPlayer === player) {
                            mainFadeFactor
                        } else {
                            secondaryFadeFactor
                        }
                        mediaPlayer.audio()
                            .setVolume((currentVolume * factor).toInt())
                        mediaPlayer.audio().setMute(currentMuted)
                    } catch (_: Throwable) {
                    }
                }

                override fun error(mediaPlayer: MediaPlayer) {
                    if (mediaPlayer === player) onError(lastPath ?: "?")
                }
            })
        }
    }

    private fun mrlFor(filePath: String): String {
        val ascii = File(filePath).toURI().toASCIIString()
        return if (ascii.startsWith("file://")) ascii
        else ascii.replaceFirst("file:/", "file:///")
    }

    /** Arranca la canción entrante del fundido en el secundario, a volumen 0. */
    fun playSecondary(filePath: String): Boolean {
        val mediaPlayer = secondary ?: return false
        return try {
            secondaryFadeFactor = 0f
            try {
                mediaPlayer.controls().stop()
            } catch (_: Throwable) {
            }
            try {
                mediaPlayer.audio().setVolume(0)
                mediaPlayer.audio().setMute(currentMuted)
                if (currentRate != 1f) mediaPlayer.controls().setRate(currentRate)
            } catch (_: Throwable) {
            }
            mediaPlayer.media().play(mrlFor(filePath))
        } catch (_: Throwable) {
            false
        }
    }

    /** Factores del fundido (0..1) sobre el volumen base del usuario. */
    fun setFadeFactors(mainFactor: Float, secondaryFactor: Float) {
        mainFadeFactor = mainFactor.coerceIn(0f, 1f)
        secondaryFadeFactor = secondaryFactor.coerceIn(0f, 1f)
        try {
            player?.audio()?.setVolume((currentVolume * mainFadeFactor).toInt())
        } catch (_: Throwable) {
        }
        try {
            secondary?.audio()
                ?.setVolume((currentVolume * secondaryFadeFactor).toInt())
        } catch (_: Throwable) {
        }
    }

    /** Fin del fundido: el secundario pasa a principal y el viejo para. */
    fun promoteSecondary() {
        val old = player
        val incoming = secondary ?: return
        player = incoming
        secondary = old
        mainFadeFactor = 1f
        secondaryFadeFactor = 0f
        try {
            old?.controls()?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.audio()?.setVolume(currentVolume)
            player?.audio()?.setMute(currentMuted)
        } catch (_: Throwable) {
        }
    }

    /** Cancela el fundido: para el secundario y restaura el principal. */
    fun cancelSecondary() {
        secondaryFadeFactor = 0f
        mainFadeFactor = 1f
        try {
            secondary?.controls()?.stop()
        } catch (_: Throwable) {
        }
        try {
            player?.audio()?.setVolume(currentVolume)
            player?.audio()?.setMute(currentMuted)
        } catch (_: Throwable) {
        }
    }
    val positionMs: Long get() = player?.status()?.time() ?: 0L
    val durationMs: Long get() = player?.status()?.length()?.takeIf { it > 0 } ?: 0L

    /**
     * Localiza las librerías de VLC y crea el reproductor.
     * Devuelve false si no hay VLC disponible de ninguna forma.
     */
    fun init(): Boolean {
        return try {
            val vlcDir = findVlcDir()
            if (vlcDir != null) {
                // "libvlc" es el nombre que JNA resuelve a libvlc.dll
                // en Windows (RuntimeUtil ya no existe en vlcj 4.12).
                NativeLibrary.addSearchPath("libvlc", vlcDir.absolutePath)
            } else if (!NativeDiscovery().discover()) {
                return false
            }
            val args = mutableListOf(
                // Registro detallado en un archivo: sin esto, VLC
                // falla en silencio y no hay forma de saber si fue
                // el acceso al archivo, el demuxer, el decodificador
                // o la salida de audio.
                "--verbose=2",
                "--file-logging",
                "--logfile=$LOG_PATH"
            )
            if (vlcDir != null) {
                args += "--plugin-path=${File(vlcDir, "plugins").absolutePath}"
            }
            factory = MediaPlayerFactory(*args.toTypedArray())
            player = newPlayer()
            secondary = newPlayer()
            true
        } catch (t: Throwable) {
            // Los fallos de carga nativa (UnsatisfiedLinkError y
            // compañía) son Error, no Exception: si no se atrapan
            // aquí, matan la corrutina y la UI se queda en el
            // spinner para siempre.
            initError = t.message
            t.printStackTrace()
            false
        }
    }

    /** Ruta del último archivo que se intentó reproducir (diagnóstico). */
    private var lastPath: String? = null

    fun play(filePath: String): Boolean {
        lastPath = filePath
        val mediaPlayer = player ?: return false
        return try {
            // MRL 100% ASCII: toASCIIString() codifica como %XX
            // cualquier carácter no ASCII (ñ, tildes). Si la ñ
            // llega cruda en el String, JNA la codifica en
            // windows-1252 (un byte 0xF1) y VLC no abre el
            // archivo. vlcj solo codifica MRLs SIN esquema, así
            // que el MRL con esquema "file" debe ir ya codificado.
            // Además VLC exige file:/// (tres barras): toURI()
            // da file:/ (una barra).
            val mrl = mrlFor(filePath)
            mainFadeFactor = 1f
            // Parar antes de poner la pista nueva: si la anterior
            // acaba de terminar, VLC a veces deja la entrada nueva
            // en "abriendo" y no suena hasta que se busca con el
            // slider. Parar primero deja el motor en un estado
            // limpio antes de arrancar la siguiente.
            try {
                mediaPlayer.controls().stop()
            } catch (_: Throwable) {
            }
            val started = mediaPlayer.media().play(mrl)
            if (started) {
                // La salida de audio nace con la pista: reaplicar
                // volumen/silencio aquí, no solo en el evento playing.
                try {
                    mediaPlayer.audio().setVolume(currentVolume)
                    mediaPlayer.audio().setMute(currentMuted)
                } catch (_: Throwable) {
                }
            }
            started
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Reproduce una URL en línea con los headers del método
     * del teléfono adaptados a PC (User-Agent de navegador
     * Windows, idioma español) y caché de red corta con
     * ahorro: arranca antes y gasta menos si se salta.
     */
    fun playUrl(url: String, dataSaver: Boolean): Boolean {
        lastPath = "en línea"
        val mediaPlayer = player ?: return false
        return try {
            mainFadeFactor = 1f
            try { mediaPlayer.controls().stop() } catch (_: Throwable) {}
            val started = mediaPlayer.media().play(
                url,
                ":http-user-agent=Mozilla/5.0 (Windows NT 10.0; Win64; x64) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36",
                ":http-referrer=https://www.youtube.com/",
                if (dataSaver) ":network-caching=1500" else ":network-caching=3000",
                ":no-video"
            )
            if (started) {
                try {
                    mediaPlayer.audio().setVolume(currentVolume)
                    mediaPlayer.audio().setMute(currentMuted)
                } catch (_: Throwable) {
                }
            }
            started
        } catch (_: Throwable) { false }
    }

    fun seekMs(positionMs: Long) {
        try { player?.controls()?.setTime(positionMs.coerceAtLeast(0L)) }
        catch (_: Throwable) {}
    }

    fun setPlaying(playing: Boolean) {
        try {
            if (playing) player?.controls()?.play()
            else player?.controls()?.pause()
        } catch (_: Throwable) {}
    }

    fun toggle() {
        val mediaPlayer = player ?: return
        try {
            if (mediaPlayer.status().isPlaying()) {
                mediaPlayer.controls().pause()
                // En pleno fundido, la entrante también se congela.
                try {
                    secondary?.controls()?.pause()
                } catch (_: Throwable) {
                }
            } else {
                mediaPlayer.controls().play()
                if (secondaryFadeFactor > 0f) {
                    try {
                        secondary?.controls()?.play()
                    } catch (_: Throwable) {
                    }
                }
            }
        } catch (_: Throwable) {
        }
    }

    fun seek(fraction: Float) {
        try {
            player?.controls()?.setPosition(fraction.coerceIn(0f, 1f))
        } catch (_: Throwable) {
        }
    }

    /** Velocidad de reproducción (0.5–2x). Se reaplica sola en cada pista. */
    fun setRate(rate: Float) {
        currentRate = rate
        try {
            player?.controls()?.setRate(rate)
        } catch (_: Throwable) {
        }
        try {
            secondary?.controls()?.setRate(rate)
        } catch (_: Throwable) {
        }
    }

    fun pause() {
        try {
            player?.controls()?.pause()
        } catch (_: Throwable) {
        }
        try {
            secondary?.controls()?.pause()
        } catch (_: Throwable) {
        }
    }

    /**
     * Ecualizador de 10 bandas de VLC. Apagado = plano (ceros): nunca
     * se pasa null a VLC. El estado lo guarda quien llama; aquí solo
     * se aplica (Equalizer no expone lectura de bandas).
     */
    fun setEqualizer(enabled: Boolean, preamp: Float, amps: List<Float>) {
        try {
            val mediaPlayer = player ?: return
            val factoryRef = factory ?: return
            val eq = equalizer ?: factoryRef.equalizer().newEqualizer().also { equalizer = it }
            val bandCount = try {
                factoryRef.equalizer().bands().size
            } catch (_: Throwable) {
                amps.size
            }
            eq.setPreamp(if (enabled) preamp else 0f)
            val values = FloatArray(bandCount.coerceAtLeast(1)) { i ->
                if (enabled) amps.getOrElse(i) { 0f } else 0f
            }
            eq.setAmps(values)
            mediaPlayer.audio().setEqualizer(eq)
            try {
                secondary?.audio()?.setEqualizer(eq)
            } catch (_: Throwable) {
            }
        } catch (_: Throwable) {
        }
    }

    /** Frecuencias centrales de las bandas del ecualizador (Hz), según VLC. */
    fun equalizerBands(): List<Float> {
        return try {
            factory?.equalizer()?.bands() ?: emptyList()
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /** Volumen 0-100 (100 = nivel nominal de VLC). */
    fun setVolume(value: Int) {
        currentVolume = value.coerceIn(0, 100)
        try {
            player?.audio()?.setVolume((currentVolume * mainFadeFactor).toInt())
        } catch (_: Throwable) {
        }
        try {
            secondary?.audio()
                ?.setVolume((currentVolume * secondaryFadeFactor).toInt())
        } catch (_: Throwable) {
        }
    }

    /**
     * Silencio absoluto: true = sin sonido, false = sonido. No depende
     * del estado previo de VLC (el toggle relativo se desincronizaba
     * con la UI y dejaba la app en mute sin que nadie lo pidiera).
     */
    fun setMute(muted: Boolean) {
        currentMuted = muted
        try {
            player?.audio()?.setMute(muted)
        } catch (_: Throwable) {
        }
        try {
            secondary?.audio()?.setMute(muted)
        } catch (_: Throwable) {
        }
    }

    // Sin lectura de volumen/silencio del motor a propósito:
    // el nivel del usuario vive en la app y aquí solo se aplica.
    // Leerlo de vuelta (0 sin salida, nivel escalado en fundido,
    // sesión WASAPI) y reescribirlo era la raíz del bug.

    fun stop() {
        mainFadeFactor = 1f
        secondaryFadeFactor = 0f
        try {
            player?.controls()?.stop()
        } catch (_: Throwable) {
        }
        try {
            secondary?.controls()?.stop()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        try {
            secondary?.release()
        } catch (_: Throwable) {
        }
        try {
            player?.release()
        } catch (_: Throwable) {
        }
        try {
            factory?.release()
        } catch (_: Throwable) {
        }
        player = null
        secondary = null
        factory = null
        equalizer = null
    }

    /**
     * Busca la carpeta con libvlc.dll: primero la incluida en el
     * instalador (varias rutas posibles según dónde deje los
     * recursos el empaquetado), luego la del build local y por
     * último una instalación de VLC del sistema.
     */
    private fun findVlcDir(): File? {
        val checked = mutableListOf<String>()
        val resourcesDir = System.getProperty("compose.application.resources.dir")
        val jarDir = try {
            File(VlcPlayer::class.java.protectionDomain.codeSource.location.toURI()).parentFile
        } catch (_: Throwable) {
            null
        }
        val exeDir = System.getProperty("jpackage.app-path")?.let { File(it).parentFile }
        val programFiles = System.getenv("ProgramFiles")
        val programFilesX86 = System.getenv("ProgramFiles(x86)")
        val candidates = listOfNotNull(
            System.getProperty("aural.vlc.path")?.let { File(it) },
            resourcesDir?.let { File(it, "vlc") },
            resourcesDir?.let { File(it, "windows-x64/vlc") },
            jarDir?.let { File(it, "vlc") },
            jarDir?.let { File(it, "windows-x64/vlc") },
            exeDir?.let { File(it, "app/vlc") },
            File(System.getProperty("user.dir"), "build/appResources/windows-x64/vlc"),
            File(System.getProperty("user.dir"), "desktopApp/build/appResources/windows-x64/vlc"),
            programFiles?.let { File(it, "VideoLAN/VLC") },
            programFilesX86?.let { File(it, "VideoLAN/VLC") }
        )
        for (candidate in candidates) {
            checked += candidate.absolutePath
            if (File(candidate, "libvlc.dll").exists()) {
                diagnostics = "VLC en: ${candidate.absolutePath}"
                return candidate
            }
        }
        diagnostics = "resources.dir=$resourcesDir | revisado: ${checked.joinToString("; ")}"
        return null
    }
}
