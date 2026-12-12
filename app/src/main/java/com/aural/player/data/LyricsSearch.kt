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

    /** Id de la fuente que firma una letra en su cabecera,
     *  para guardarla también en el archivo de su fuente. */
    fun sourceIdForLabel(label: String): String? =
        sourceOptions.firstOrNull {
            it.label.equals(label, ignoreCase = true)
        }?.id

    /**
     * SOLO una fuente, sin carrera: es el primer paso cuando
     * es la preferida (1.5.3) y la búsqueda explícita del
     * micrófono. Los proveedores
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

    /**
     * Búsqueda completa. La fuente preferida (el ajuste
     * general, 1.5.3) solo dicta quién se busca PRIMERO:
     * si es palabra por palabra y trae, gana ella sin gastar
     * en las demás; si no trae, sigue la carrera del resto.
     * Si la preferida es normal y trae su letra, se guarda
     * igual (onFound) y aun así se intenta la palabra por
     * palabra en el mismo intento, porque Auto prioriza el
     * destello. Cada letra obtenida pasa por onFound para
     * que quede guardada en el archivo de su fuente, gane o
     * no la mostrada.
     */
    suspend fun search(
        artist: String,
        track: String,
        album: String? = null,
        durationSec: Int? = null,
        preferredSourceId: String? = null,
        // Con una letra por línea ya guardada, si la palabra
        // por palabra no llega no se re-pregunta a las
        // normales: sería gastar datos en lo mismo.
        allowNormalFallback: Boolean = true,
        onFound: suspend (LyricsResult) -> Unit = {}
    ): LyricsResult? = withContext(Dispatchers.IO) {
        val preferred = preferredSourceId?.let { sourceOption(it) }
        var normalFound: LyricsResult? = null
        if (preferred != null) {
            val first = searchSource(
                preferred.id, artist, track, album, durationSec
            )
            if (first != null) {
                onFound(first)
                if (first.wordSync) return@withContext first
                normalFound = first
            }
        }
        raceWordSync(
            artist, track, album, durationSec,
            excludeSourceId = preferred?.id
        )?.let { data ->
            val result = LyricsResult(
                content = EnhancedLrcWriter.write(data.lines, data.source),
                source = data.source,
                wordSync = true
            )
            onFound(result)
            return@withContext result
        }
        if (normalFound != null) return@withContext normalFound
        if (!allowNormalFallback) return@withContext null
        // Respaldo de siempre: LRCLIB sincronizada o plana
        // (si la preferida ya era LRCLIB y vino vacía, no se
        // le pregunta dos veces en el mismo intento).
        if (preferred?.id == "lrclib") return@withContext null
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
        val result = LyricsResult(withSource, source, wordSync = false)
        onFound(result)
        result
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
        durationSec: Int? = null,
        preferredSourceId: String? = null,
        onFound: suspend (LyricsResult) -> Unit = {}
    ): LyricsResult? = withContext(Dispatchers.IO) {
        val preferred = preferredSourceId?.let { sourceOption(it) }
            ?.takeIf { it.wordSync }
        if (preferred != null) {
            val first = searchSource(
                preferred.id, artist, track, album, durationSec
            )
            if (first != null) {
                onFound(first)
                return@withContext first
            }
        }
        raceWordSync(
            artist, track, album, durationSec,
            excludeSourceId = preferred?.id
        )?.let { data ->
            val result = LyricsResult(
                content = EnhancedLrcWriter.write(data.lines, data.source),
                source = data.source,
                wordSync = true
            )
            onFound(result)
            result
        }
    }

    private suspend fun raceWordSync(
        artist: String,
        track: String,
        album: String?,
        durationSec: Int?,
        excludeSourceId: String? = null
    ): WordLyricsData? {
        // Alcance desacoplado a propósito: el HTTP bloqueante no
        // responde a la cancelación, y un coroutineScope esperaría
        // a la fuente más lenta aunque ya haya ganador. Aquí se
        // cancela y se devuelve el ganador sin esperar; los sockets
        // mueren solos por su timeout de 4 s.
        val raceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        // La preferida ya se buscó primero: en la carrera no
        // se le pregunta otra vez en el mismo intento.
        val providers: List<Pair<String, () -> WordLyricsData?>> =
            listOf<Pair<String, () -> WordLyricsData?>>(
                "betterlyrics" to {
                    BetterLyricsClient.fetch(artist, track, album, durationSec)
                },
                "binilyrics" to {
                    BiniLyricsClient.fetch(artist, track, album, durationSec)
                },
                "lyricsplus" to {
                    LyricsPlusClient.fetch(artist, track, album, durationSec)
                },
                "unison" to {
                    UnisonClient.fetch(artist, track, album, durationSec)
                },
                "lrcred" to {
                    LrcRedClient.fetch(artist, track, album, durationSec)
                }
            ).filter { it.first != excludeSourceId }
        if (providers.isEmpty()) return null
        val jobs = providers.map { (_, fetch) ->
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
