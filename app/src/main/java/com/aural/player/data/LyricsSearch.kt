// Carrera de fuentes de letra: los proveedores word-sync se
// consultan a la vez con timeout y gana el primero que traiga
// sincronía por palabra; si ninguno, LRCLIB por línea y luego
// letra plana, como siempre. Una fuente lenta o caída nunca
// bloquea la letra.
package com.aural.player.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

/** Una fuente elegible en el selector de letra (1.5.2). */
data class LyricSourceOption(
    val id: String,
    /** Nombre como lo reconoce el usuario / como queda en
     *  la cabecera del .lrc. */
    val label: String,
    /** True = palabra por palabra; false = normal. */
    val wordSync: Boolean
)

object LyricsSearch {

    const val SOURCE_AUTO = "auto"

    /** Proveedores reales de la app, en el orden de la
     *  carrera y luego los normales. Auto no va aquí: es el
     *  comportamiento de siempre, no un proveedor. */
    val sourceOptions: List<LyricSourceOption> = listOf(
        LyricSourceOption("betterlyrics", "BetterLyrics", true),
        LyricSourceOption("binilyrics", "BiniLyrics", true),
        LyricSourceOption("lyricsplus", "LyricsPlus", true),
        LyricSourceOption("unison", "Unison", true),
        LyricSourceOption("lrcred", "LRC.RED", true),
        LyricSourceOption("lrclib", "LRCLIB", false),
        LyricSourceOption("lyricsovh", "lyrics.ovh", false)
    )

    fun sourceOption(id: String): LyricSourceOption? =
        sourceOptions.firstOrNull { it.id == id }

    /**
     * SOLO la fuente elegida, sin carrera ni respaldo por
     * debajo (selector de fuente, 1.5.2). Los proveedores
     * palabra por palabra solo devuelven word-sync de verdad
     * (su validación ya rechaza la letra por línea), así que
     * un null suyo es «no trajo palabra por palabra», nunca
     * una letra por línea disfrazada. Mismos timeouts de
     * siempre: 7 s de tope para los word-sync, como la
     * carrera, y los del cliente para los normales.
     */
    suspend fun searchSource(
        sourceId: String,
        artist: String,
        track: String,
        album: String? = null,
        durationSec: Int? = null
    ): LyricsResult? {
        val option = sourceOption(sourceId) ?: return null
        if (!option.wordSync) {
            val found = LrcLibClient.searchOnly(
                option.label, artist, track, durationSec
            ) ?: return null
            val (content, source) = found
            val cleaned = WordLyricsSanitize.cleanLrc(content)
            if (cleaned.isBlank()) return null
            val withSource =
                if (LrcParser.parseSource(cleaned) != null) {
                    cleaned
                } else {
                    "[source:$source]\n$cleaned"
                }
            return LyricsResult(withSource, source, wordSync = false)
        }
        val fetch: () -> WordLyricsData? = when (sourceId) {
            "betterlyrics" -> {
                { BetterLyricsClient.fetch(artist, track, album, durationSec) }
            }
            "binilyrics" -> {
                { BiniLyricsClient.fetch(artist, track, album, durationSec) }
            }
            "lyricsplus" -> {
                { LyricsPlusClient.fetch(artist, track, album, durationSec) }
            }
            "unison" -> {
                { UnisonClient.fetch(artist, track, album, durationSec) }
            }
            else -> {
                { LrcRedClient.fetch(artist, track, album, durationSec) }
            }
        }
        // Alcance desacoplado como en la carrera: el HTTP
        // bloqueante no responde a la cancelación y el tope
        // de 7 s debe cumplirse igual; el socket muere solo
        // por su timeout.
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val job = scope.async {
            try {
                fetch()
            } catch (e: Exception) {
                null
            }
        }
        val data = withTimeoutOrNull(RACE_TIMEOUT_MS) {
            try {
                job.await()
            } catch (e: Exception) {
                null
            }
        }
        job.cancel()
        return data?.let {
            LyricsResult(
                content = EnhancedLrcWriter.write(it.lines, it.source),
                source = it.source,
                wordSync = true
            )
        }
    }


    private const val RACE_TIMEOUT_MS = 7_000L

    suspend fun search(
        artist: String,
        track: String,
        album: String? = null,
        durationSec: Int? = null
    ): LyricsResult? = withContext(Dispatchers.IO) {
        raceWordSync(artist, track, album, durationSec)?.let { data ->
            return@withContext LyricsResult(
                content = EnhancedLrcWriter.write(data.lines, data.source),
                source = data.source,
                wordSync = true
            )
        }
        // Respaldo de siempre: LRCLIB sincronizada o plana.
        val fallback = LrcLibClient.searchLyricsWithSource(
            artist, track, durationSec
        ) ?: return@withContext null
        val (content, source) = fallback
        val cleaned = WordLyricsSanitize.cleanLrc(content)
        if (cleaned.isBlank()) return@withContext null
        val withSource = if (LrcParser.parseSource(cleaned) != null) {
            cleaned
        } else {
            "[source:$source]\n$cleaned"
        }
        LyricsResult(withSource, source, wordSync = false)
    }

    /**
     * Solo la carrera word-sync, sin respaldo LRCLIB: para
     * actualizar una letra por línea ya guardada a palabra por
     * palabra sin degradarla nunca. Null si ninguna fuente
     * trae sincronía por palabra.
     */
    suspend fun searchWordSync(
        artist: String,
        track: String,
        album: String? = null,
        durationSec: Int? = null
    ): LyricsResult? = withContext(Dispatchers.IO) {
        raceWordSync(artist, track, album, durationSec)?.let { data ->
            LyricsResult(
                content = EnhancedLrcWriter.write(data.lines, data.source),
                source = data.source,
                wordSync = true
            )
        }
    }

    private suspend fun raceWordSync(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?
    ): WordLyricsData? {
        // Alcance desacoplado a propósito: el HTTP bloqueante no
        // responde a la cancelación, y un coroutineScope esperaría
        // a la fuente más lenta aunque ya haya ganador. Aquí se
        // cancela y se devuelve el ganador sin esperar; los sockets
        // mueren solos por su timeout de 4 s.
        val raceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        val providers: List<() -> WordLyricsData?> = listOf(
            { BetterLyricsClient.fetch(artist, track, album, durationSec) },
            { BiniLyricsClient.fetch(artist, track, album, durationSec) },
            { LyricsPlusClient.fetch(artist, track, album, durationSec) },
            { UnisonClient.fetch(artist, track, album, durationSec) },
            { LrcRedClient.fetch(artist, track, album, durationSec) }
        )
        val jobs = providers.map { fetch ->
            raceScope.async {
                try {
                    fetch()
                } catch (e: Exception) {
                    null
                }
            }
        }
        val winner = withTimeoutOrNull(RACE_TIMEOUT_MS) {
            var result: WordLyricsData? = null
            while (result == null && jobs.any { it.isActive }) {
                for (job in jobs) {
                    if (job.isCompleted) {
                        val value = try {
                            job.await()
                        } catch (e: Exception) {
                            null
                        }
                        if (value != null) {
                            result = value
                            break
                        }
                    }
                }
                if (result == null) delay(50)
            }
            result
        }
        jobs.forEach { it.cancel() }
        return winner
    }
}
