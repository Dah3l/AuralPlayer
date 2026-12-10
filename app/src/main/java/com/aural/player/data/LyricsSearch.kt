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

object LyricsSearch {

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
