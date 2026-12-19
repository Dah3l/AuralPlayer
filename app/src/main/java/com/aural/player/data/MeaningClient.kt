// Significado de canciones en Letras.com.
//
// Solo se busca cuando el usuario toca «Significado»:
// nada se precarga al abrir la letra ni al cambiar de
// canción. Primero manda la caché; sin caché, un WebView
// real bajo un overlay nativo recorre rutas acotadas de
// Letras.com (directo, índice, artista, canción y enlace
// de significado) sin pedir al usuario que navegue. Solo
// se acepta la página que confirma artista y título con
// variantes razonables; un homónimo o cover no se cuela.
// OkHttp quedó probado en el teléfono y Akamai lo sigue
// rechazando con 403 aunque el navegador entra, así que
// la lectura nueva no gasta esa petición condenada.
package com.aural.player.data

import android.content.Context
import java.io.BufferedInputStream
import java.io.File
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.URI
import java.net.UnknownHostException
import java.security.MessageDigest
import java.text.Normalizer
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import java.util.zip.GZIPInputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.Call
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject

/** Significado completo tal como lo publica la fuente. */
data class MeaningContent(
    val meaningTitle: String,
    val artist: String,
    val songTitle: String,
    val paragraphs: List<String>,
    val sourceUrl: String,
    val sourceId: String?,
    val fetchedAtMs: Long,
    val fromCache: Boolean
)

/** Etapa de la resolución en la que Letras.com rechazó. */
enum class MeaningStage {
    DIRECT,
    INDEX,
    CANONICAL
}

/**
 * Resultado honesto: un fallo de red nunca es ausencia.
 *
 * [Blocked] es un rechazo HTTP (p. ej. el 403 de un
 * cortafuegos) sin captcha confirmado; [Captcha] solo
 * aparece cuando el título, el H1 o una frase visible de
 * la página piden verificación humana. Ninguno de los dos
 * se cachea como «no existe». [Blocked.openUrl] y
 * [Captcha.openUrl] llevan la página canónica si ya se
 * resolvió, o el índice de significados del artista si
 * todavía no, para que el usuario pueda abrirla fuera.
 */
sealed interface MeaningResult {
    data class Found(val content: MeaningContent) : MeaningResult
    data object NotFound : MeaningResult
    data object Offline : MeaningResult
    data class Blocked(
        val httpCode: Int,
        val stage: MeaningStage,
        val openUrl: String
    ) : MeaningResult
    data class Captcha(
        val httpCode: Int?,
        val stage: MeaningStage,
        val openUrl: String
    ) : MeaningResult
    data class Ambiguous(val openUrl: String) : MeaningResult
    data object Failed : MeaningResult
    data object Unavailable : MeaningResult
}

/** Tipo de página en la ruta automática de Letras.com. */
enum class MeaningWebRouteKind {
    DIRECT,
    INDEX,
    ARTIST,
    SONG,
    MEANING
}

/** Una parada acotada de la resolución automática. */
data class MeaningWebRoute(
    val kind: MeaningWebRouteKind,
    val url: String,
    val artistSlug: String,
    val artistVariantIndex: Int = 0,
    val constructedFromSong: Boolean = false,
    val verifiedSong: Boolean = false
)

/** Plan de resolución automática en Letras.com. */
data class MeaningWebPlan(
    val artist: String,
    val title: String,
    val artistKey: String,
    val titleKey: String,
    val artistSlug: String,
    val titleSlug: String,
    val indexUrl: String,
    val directUrl: String,
    val artistUrl: String,
    val artistSlugVariants: List<String>,
    val routes: List<MeaningWebRoute>
)

/** Enlace candidato leído del índice visible. */
data class MeaningWebCandidate(
    val label: String,
    val url: String
)

/** Bloque de texto leído del DOM de la página visible. */
data class MeaningWebBlock(
    val tag: String,
    val text: String
)

object MeaningClient {

    private const val POSITIVE_TTL_MS =
        90L * 24 * 60 * 60 * 1000
    private const val NEGATIVE_TTL_MS =
        24L * 60 * 60 * 1000
    private const val TOTAL_TIMEOUT_MS = 20_000L
    private const val MAX_HTML_BYTES = 2_000_000
    private const val USER_AGENT =
        "AuralPlayer/1.6.1 (Android; " +
            "+https://auralplayer.onrender.com)"

    // OkHttp estándar de la app (ya dependencia fijada),
    // con la misma identidad honesta de siempre: sin UA
    // de navegador, sin Sec-Fetch, sin ciphers a medida.
    // Akamai rechazaba el cliente HttpURLConnection del
    // teléfono aunque el navegador entraba con y sin VPN;
    // se prueba el transporte OkHttp tal cual, sin
    // disfrazar la petición. Redirecciones a mano para
    // no salir de letras.com y gzip transparente de
    // OkHttp (no se fija Accept-Encoding).
    private val httpClient: OkHttpClient =
        OkHttpClient.Builder()
            .followRedirects(false)
            .followSslRedirects(false)
            .build()

    private data class Identity(
        val artist: String,
        val title: String,
        val artistKey: String,
        val titleKey: String,
        val artistSlug: String,
        val titleSlug: String
    )

    private sealed interface Cached {
        data class Found(val content: MeaningContent) : Cached
        data class NotFound(val fetchedAtMs: Long) : Cached
    }

    /**
     * Busca o sirve de caché el significado de una canción.
     *
     * [forceRefresh] salta el negativo reciente y vuelve a
     * pedir la página; si ya había un positivo guardado y
     * la red falla, se sirve ese positivo en vez de dejar
     * al usuario sin el texto que ya tenía.
     */
    suspend fun getMeaning(
        context: Context,
        artist: String,
        track: String,
        forceRefresh: Boolean = false
    ): MeaningResult = withContext(Dispatchers.IO) {
        val identity = identityOf(artist, track)
            ?: return@withContext MeaningResult.Unavailable
        val cacheFile = cacheFile(context, identity)
        val cached = readCache(cacheFile, identity)
        val now = System.currentTimeMillis()
        if (!forceRefresh) {
            when (cached) {
                is Cached.Found -> {
                    if (now - cached.content.fetchedAtMs <
                        POSITIVE_TTL_MS
                    ) {
                        return@withContext MeaningResult.Found(
                            cached.content.copy(fromCache = true)
                        )
                    }
                }
                is Cached.NotFound -> {
                    if (now - cached.fetchedAtMs <
                        NEGATIVE_TTL_MS
                    ) {
                        return@withContext MeaningResult.NotFound
                    }
                }
                null -> Unit
            }
        }

        val stale = (cached as? Cached.Found)?.content
        val result = try {
            fetchMeaning(identity)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            MeaningResult.Failed
        }
        when (result) {
            is MeaningResult.Found -> {
                writeCache(cacheFile, identity, result.content)
                result
            }
            MeaningResult.NotFound -> {
                if (stale != null) {
                    MeaningResult.Found(
                        stale.copy(fromCache = true)
                    )
                } else {
                    writeNegativeCache(cacheFile, identity, now)
                    result
                }
            }
            else -> {
                if (stale != null) {
                    MeaningResult.Found(
                        stale.copy(fromCache = true)
                    )
                } else {
                    result
                }
            }
        }
    }

    /**
     * Solo caché, sin red: positivo guardado (aunque sea
     * viejo, porque ya es texto del usuario) o negativo
     * reciente. Null significa «toca abrir Letras.com».
     */
    suspend fun getCachedMeaning(
        context: Context,
        artist: String,
        track: String,
        forceRefresh: Boolean = false
    ): MeaningResult? = withContext(Dispatchers.IO) {
        val identity = identityOf(artist, track)
            ?: return@withContext MeaningResult.Unavailable
        if (forceRefresh) return@withContext null
        when (val cached = readCache(
            cacheFile(context, identity),
            identity
        )) {
            is Cached.Found -> MeaningResult.Found(
                cached.content.copy(fromCache = true)
            )
            is Cached.NotFound -> {
                val age = System.currentTimeMillis() -
                    cached.fetchedAtMs
                if (age < NEGATIVE_TTL_MS) {
                    MeaningResult.NotFound
                } else {
                    null
                }
            }
            null -> null
        }
    }

    /** URLs, variantes y rutas para la superficie web. */
    fun webPlan(
        artist: String,
        track: String
    ): MeaningWebPlan? {
        val identity = identityOf(artist, track) ?: return null
        val artistVariants = artistSlugVariants(identity)
        val primaryArtistSlug = artistVariants.first()
        val titleVariants = titleSlugVariants(identity)
        val routes = buildList {
            // Directo primero y corte al primer éxito: el
            // slug exacto y, como máximo, una variante
            // razonable (compacta o base sin paréntesis).
            titleVariants.take(2).forEach { titleSlug ->
                add(
                    MeaningWebRoute(
                        kind = MeaningWebRouteKind.DIRECT,
                        url = letrasUrl(
                            primaryArtistSlug,
                            titleSlug,
                            "significado.html"
                        ),
                        artistSlug = primaryArtistSlug
                    )
                )
            }
            artistVariants.forEachIndexed { index, slug ->
                add(
                    MeaningWebRoute(
                        kind = MeaningWebRouteKind.INDEX,
                        url = letrasUrl(
                            slug,
                            "significados.html"
                        ),
                        artistSlug = slug,
                        artistVariantIndex = index
                    )
                )
                add(
                    MeaningWebRoute(
                        kind = MeaningWebRouteKind.ARTIST,
                        url = letrasUrl(slug),
                        artistSlug = slug,
                        artistVariantIndex = index
                    )
                )
            }
        }
        return MeaningWebPlan(
            artist = identity.artist,
            title = identity.title,
            artistKey = identity.artistKey,
            titleKey = identity.titleKey,
            artistSlug = primaryArtistSlug,
            titleSlug = identity.titleSlug,
            indexUrl = letrasUrl(
                primaryArtistSlug,
                "significados.html"
            ),
            directUrl = letrasUrl(
                primaryArtistSlug,
                identity.titleSlug,
                "significado.html"
            ),
            artistUrl = letrasUrl(primaryArtistSlug),
            artistSlugVariants = artistVariants,
            routes = routes
        )
    }

    /** True solo para HTTPS de letras.com/www.letras.com. */
    fun isLetrasWebUrl(url: String): Boolean =
        resolveLetrasUrl(url) != null

    /**
     * Enlaces de significado del índice, por rango:
     * exacto, compacto sin espacios/puntuación y variante
     * con subtítulo entre paréntesis. Devuelve solo el
     * mejor rango; si ese rango trae varias URL distintas,
     * el llamador declara ambigüedad y no adivina.
     */
    fun filterWebCandidates(
        plan: MeaningWebPlan,
        candidates: List<MeaningWebCandidate>,
        artistSlug: String = plan.artistSlug
    ): List<String> {
        val identity = identityOf(plan.artist, plan.title)
            ?: return emptyList()
        val ranked = mutableListOf<Pair<Int, String>>()
        for (candidate in candidates) {
            val resolved = resolveLetrasUrl(candidate.url)
                ?: continue
            val segments = pathSegments(resolved)
            if (segments.size != 3) continue
            if (segments[0] != artistSlug) continue
            if (segments[2] != "significado.html") continue
            val rank = listOfNotNull(
                titleMatchRank(candidate.label, identity),
                titleSlugMatchRank(segments[1], identity)
            ).minOrNull() ?: continue
            ranked += rank to resolved
        }
        return bestRankedUrls(ranked)
    }

    /**
     * Enlaces de canción en la página del artista. La
     * misma regla de rangos evita que «Babydoll» pierda
     * contra el enlace real «Baby Doll» / baby-doll, sin
     * fundir versiones distintas.
     */
    fun filterWebSongCandidates(
        plan: MeaningWebPlan,
        candidates: List<MeaningWebCandidate>,
        artistSlug: String = plan.artistSlug
    ): List<String> {
        val identity = identityOf(plan.artist, plan.title)
            ?: return emptyList()
        val ranked = mutableListOf<Pair<Int, String>>()
        for (candidate in candidates) {
            val resolved = resolveLetrasUrl(candidate.url)
                ?: continue
            val segments = pathSegments(resolved)
            if (segments.size != 2) continue
            if (segments[0] != artistSlug) continue
            if (segments[1] in RESERVED_LETRAS_SEGMENTS) {
                continue
            }
            val rank = listOfNotNull(
                titleMatchRank(candidate.label, identity),
                titleSlugMatchRank(segments[1], identity)
            ).minOrNull() ?: continue
            ranked += rank to resolved
        }
        return bestRankedUrls(ranked)
    }

    /** Identidad de página de canción/significado. */
    fun matchesWebIdentity(
        plan: MeaningWebPlan,
        pageTitle: String,
        pageArtist: String
    ): Boolean {
        val identity = identityOf(plan.artist, plan.title)
            ?: return false
        if (pageTitle.isBlank() || pageArtist.isBlank()) {
            return false
        }
        return matchesIdentity(
            pageTitle.trim() to pageArtist.trim(),
            identity
        )
    }

    /**
     * Desde una página de canción ya verificada: enlace
     * «Significado» del DOM si existe y es único en el
     * mejor rango; si no, la ruta canónica construida
     * sobre esa misma canción. Varias rutas distintas en
     * el mejor rango devuelven todas para ambigüedad.
     */
    fun meaningRoutesFromSong(
        plan: MeaningWebPlan,
        songUrl: String,
        candidates: List<MeaningWebCandidate>,
        artistSlug: String = plan.artistSlug
    ): List<MeaningWebRoute> {
        val resolvedSong = resolveLetrasUrl(songUrl)
            ?: return emptyList()
        val songSegments = pathSegments(resolvedSong)
        if (songSegments.size != 2 ||
            songSegments[0] != artistSlug
        ) {
            return emptyList()
        }
        val ranked = mutableListOf<Pair<Int, String>>()
        for (candidate in candidates) {
            val resolved = resolveLetrasUrl(candidate.url)
                ?: continue
            val segments = pathSegments(resolved)
            if (segments.size != 3) continue
            if (segments[0] != artistSlug) continue
            if (segments[2] != "significado.html") continue
            val labelKey = normalizeForMatch(candidate.label)
            val rank = when {
                segments[1] == songSegments[1] -> 0
                segments[1].all(Char::isDigit) &&
                    labelKey.contains("significado") -> 1
                labelKey == "significado" ||
                    labelKey.startsWith("significado ") -> 2
                else -> continue
            }
            ranked += rank to resolved
        }
        val best = bestRankedUrls(ranked)
        if (best.isNotEmpty()) {
            return best.map { url ->
                MeaningWebRoute(
                    kind = MeaningWebRouteKind.MEANING,
                    url = url,
                    artistSlug = artistSlug,
                    verifiedSong = true
                )
            }
        }
        return listOf(
            MeaningWebRoute(
                kind = MeaningWebRouteKind.MEANING,
                url = letrasUrl(
                    artistSlug,
                    songSegments[1],
                    "significado.html"
                ),
                artistSlug = artistSlug,
                constructedFromSong = true,
                verifiedSong = true
            )
        )
    }

    /**
     * Acepta y cachea el texto extraído del DOM solo si
     * la URL es la canónica del artista y el H1 confirma
     * artista+título. Devuelve null si no coincide o si
     * los párrafos no alcanzan para ser el significado.
     */
    fun acceptWebMeaning(
        context: Context,
        artist: String,
        track: String,
        pageTitle: String,
        pageArtist: String,
        blocks: List<MeaningWebBlock>,
        sourceUrl: String
    ): MeaningContent? {
        val identity = identityOf(artist, track) ?: return null
        val resolved = resolveLetrasUrl(sourceUrl) ?: return null
        val segments = URI(resolved).path
            .split('/')
            .filter { it.isNotBlank() }
        if (segments.size != 3 ||
            segments[0] !in artistSlugVariants(identity) ||
            segments[2] != "significado.html"
        ) {
            return null
        }
        val pageIdentity = pageTitle.trim() to pageArtist.trim()
        if (!matchesIdentity(pageIdentity, identity)) {
            return null
        }
        var meaningTitle = ""
        val paragraphs = mutableListOf<String>()
        for (block in blocks.take(100)) {
            val tag = block.tag.lowercase()
            val text = block.text
                .replace(Regex("\\s+"), " ")
                .trim()
                .take(4_000)
            if (text.isBlank()) continue
            val low = text.lowercase()
            if (isStopMarker(low)) break
            if (tag == "h2" || tag == "h3") {
                if (paragraphs.isNotEmpty()) break
                if (meaningTitle.isEmpty() &&
                    isMeaningHeading(text, identity)
                ) {
                    meaningTitle = text
                }
                continue
            }
            if (tag != "p") continue
            if (!isMeaningParagraph(text)) {
                if (paragraphs.isNotEmpty() &&
                    isBoilerplate(low)
                ) {
                    break
                }
                continue
            }
            if (paragraphs.lastOrNull() != text) {
                paragraphs += text
            }
        }
        val totalChars = paragraphs.sumOf { it.length }
        if (paragraphs.isEmpty() || totalChars < 120 ||
            paragraphs.none { it.length >= 60 }
        ) {
            return null
        }
        val content = MeaningContent(
            meaningTitle = meaningTitle.ifBlank {
                "Significado de ${identity.title}"
            },
            artist = pageIdentity.second,
            songTitle = pageIdentity.first,
            paragraphs = paragraphs,
            sourceUrl = resolved,
            sourceId = sourceIdOf(resolved),
            fetchedAtMs = System.currentTimeMillis(),
            fromCache = false
        )
        writeCache(
            cacheFile(context, identity),
            identity,
            content
        )
        return content
    }

    /**
     * Negativo confirmado desde el índice visible: solo
     * se llama cuando el índice del artista cargó y no
     * traía ningún enlace exacto para esta canción.
     */
    fun rememberWebNotFound(
        context: Context,
        artist: String,
        track: String
    ) {
        val identity = identityOf(artist, track) ?: return
        writeNegativeCache(
            cacheFile(context, identity),
            identity,
            System.currentTimeMillis()
        )
    }

    // ---------- Resolución acotada ----------

    private sealed interface PageOutcome {
        data class Found(val content: MeaningContent) :
            PageOutcome
        data object VerifiedNoMeaning : PageOutcome
        data object WrongMatch : PageOutcome
        data object NotFound : PageOutcome
        data object Offline : PageOutcome
        data class Blocked(val httpCode: Int) : PageOutcome
        data class Captcha(val httpCode: Int?) : PageOutcome
        data object Failed : PageOutcome
    }

    private suspend fun fetchMeaning(
        identity: Identity
    ): MeaningResult {
        val fetcher = Fetcher(
            deadlineMs = System.currentTimeMillis() +
                TOTAL_TIMEOUT_MS,
            job = currentCoroutineContext()[Job]
        )
        try {
            // 1) Slug directo artista/título: una petición y,
            // si Letras redirige al ID canónico, se guarda
            // esa URL final como fuente.
            val directUrl = "https://www.letras.com/" +
                "${identity.artistSlug}/${identity.titleSlug}" +
                "/significado.html"
            val indexUrl = "https://www.letras.com/" +
                "${identity.artistSlug}/significados.html"
            var directBlocked403 = false
            when (val direct = fetchPage(fetcher, directUrl, identity)) {
                is PageOutcome.Found ->
                    return MeaningResult.Found(direct.content)
                PageOutcome.VerifiedNoMeaning ->
                    return MeaningResult.NotFound
                PageOutcome.Offline ->
                    return MeaningResult.Offline
                is PageOutcome.Blocked -> {
                    // Un 403 directo puede ser el cortafuegos
                    // rechazando ese slug concreto (el caso
                    // Lucid Dreams: el canónico lleva otro
                    // slug). Se prueba el índice una sola vez
                    // para resolver el canónico; un 429 no se
                    // reintenta por otra puerta, se respeta.
                    if (direct.httpCode == 403) {
                        directBlocked403 = true
                    } else {
                        return MeaningResult.Blocked(
                            httpCode = direct.httpCode,
                            stage = MeaningStage.DIRECT,
                            openUrl = indexUrl
                        )
                    }
                }
                is PageOutcome.Captcha ->
                    return MeaningResult.Captcha(
                        httpCode = direct.httpCode,
                        stage = MeaningStage.DIRECT,
                        openUrl = indexUrl
                    )
                PageOutcome.Failed ->
                    return MeaningResult.Failed
                PageOutcome.NotFound,
                PageOutcome.WrongMatch -> Unit
            }

            // 2) Índice de significados del artista: resuelve
            // el ID/slug canónico cuando el directo no existe
            // o fue rechazado con 403 (p. ej. Wham! / Last
            // Christmas, Juice WRLD / Lucid Dreams). Solo se
            // acepta un enlace exacto de título dentro del
            // slug del artista; si hay varios distintos, no
            // se adivina.
            currentCoroutineContext().ensureActive()
            return when (val index = fetcher.get(indexUrl)) {
                is HttpOutcome.Offline ->
                    if (directBlocked403) {
                        MeaningResult.Blocked(
                            httpCode = 403,
                            stage = MeaningStage.DIRECT,
                            openUrl = indexUrl
                        )
                    } else {
                        MeaningResult.Offline
                    }
                is HttpOutcome.Blocked ->
                    if (index.captchaConfirmed) {
                        MeaningResult.Captcha(
                            httpCode = index.httpCode,
                            stage = MeaningStage.INDEX,
                            openUrl = indexUrl
                        )
                    } else {
                        MeaningResult.Blocked(
                            httpCode = index.httpCode,
                            stage = MeaningStage.INDEX,
                            openUrl = indexUrl
                        )
                    }
                is HttpOutcome.Failed ->
                    if (directBlocked403) {
                        MeaningResult.Blocked(
                            httpCode = 403,
                            stage = MeaningStage.DIRECT,
                            openUrl = indexUrl
                        )
                    } else {
                        MeaningResult.Failed
                    }
                is HttpOutcome.NotFound ->
                    if (directBlocked403) {
                        // Sin índice no hay ausencia confirmada:
                        // el directo fue rechazado, no negado.
                        MeaningResult.Blocked(
                            httpCode = 403,
                            stage = MeaningStage.DIRECT,
                            openUrl = indexUrl
                        )
                    } else {
                        MeaningResult.NotFound
                    }
                is HttpOutcome.Ok -> {
                    if (isCaptchaConfirmedHtml(index.body)) {
                        MeaningResult.Captcha(
                            httpCode = null,
                            stage = MeaningStage.INDEX,
                            openUrl = indexUrl
                        )
                    } else {
                        val candidates = parseIndexCandidates(
                            index.body,
                            identity
                        )
                        when {
                            candidates.isEmpty() ->
                                if (directBlocked403) {
                                    // El índice no resolvió el
                                    // canónico tras un rechazo:
                                    // no se cachea ausencia.
                                    MeaningResult.Blocked(
                                        httpCode = 403,
                                        stage =
                                            MeaningStage.DIRECT,
                                        openUrl = indexUrl
                                    )
                                } else {
                                    MeaningResult.NotFound
                                }
                            candidates.size > 1 ->
                                MeaningResult.Ambiguous(indexUrl)
                            else -> {
                                val candidate =
                                    candidates.single()
                                if (candidate == directUrl) {
                                    if (directBlocked403) {
                                        // El índice confirma que
                                        // ese slug era el
                                        // canónico y fue el
                                        // rechazado.
                                        MeaningResult.Blocked(
                                            httpCode = 403,
                                            stage =
                                                MeaningStage
                                                    .CANONICAL,
                                            openUrl = candidate
                                        )
                                    } else {
                                        MeaningResult.NotFound
                                    }
                                } else {
                                    when (
                                        val page = fetchPage(
                                            fetcher,
                                            candidate,
                                            identity
                                        )
                                    ) {
                                        is PageOutcome.Found ->
                                            MeaningResult.Found(
                                                page.content
                                            )
                                        PageOutcome
                                            .VerifiedNoMeaning,
                                        PageOutcome.NotFound,
                                        PageOutcome.WrongMatch ->
                                            MeaningResult.NotFound
                                        PageOutcome.Offline ->
                                            MeaningResult.Offline
                                        is PageOutcome.Blocked ->
                                            MeaningResult.Blocked(
                                                httpCode =
                                                    page.httpCode,
                                                stage =
                                                    MeaningStage
                                                        .CANONICAL,
                                                openUrl = candidate
                                            )
                                        is PageOutcome.Captcha ->
                                            MeaningResult.Captcha(
                                                httpCode =
                                                    page.httpCode,
                                                stage =
                                                    MeaningStage
                                                        .CANONICAL,
                                                openUrl = candidate
                                            )
                                        PageOutcome.Failed ->
                                            MeaningResult.Failed
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } finally {
            fetcher.close()
        }
    }

    private suspend fun fetchPage(
        fetcher: Fetcher,
        url: String,
        identity: Identity
    ): PageOutcome {
        currentCoroutineContext().ensureActive()
        return when (val http = fetcher.get(url)) {
            is HttpOutcome.Offline -> PageOutcome.Offline
            is HttpOutcome.Blocked ->
                if (http.captchaConfirmed) {
                    PageOutcome.Captcha(http.httpCode)
                } else {
                    PageOutcome.Blocked(http.httpCode)
                }
            is HttpOutcome.Failed -> PageOutcome.Failed
            is HttpOutcome.NotFound -> PageOutcome.NotFound
            is HttpOutcome.Ok -> parseMeaningPage(
                html = http.body,
                finalUrl = http.finalUrl,
                identity = identity
            )
        }
    }

    // ---------- Parseo y verificación ----------

    private fun parseMeaningPage(
        html: String,
        finalUrl: String,
        identity: Identity
    ): PageOutcome {
        val clean = stripScriptsAndStyles(html)
        if (isCaptchaConfirmedHtml(clean)) {
            return PageOutcome.Captcha(httpCode = null)
        }
        val pageIdentity = pageIdentity(clean)
            ?: return PageOutcome.WrongMatch
        if (!matchesIdentity(pageIdentity, identity)) {
            return PageOutcome.WrongMatch
        }

        val h1End = Regex("(?is)</h1\\s*>")
            .find(clean)?.range?.last?.plus(1) ?: 0
        val section = clean.substring(h1End)
        var meaningTitle = ""
        val paragraphs = mutableListOf<String>()
        val blockRegex = Regex(
            "(?is)<(h2|h3|p)\\b[^>]*>(.*?)</\\1\\s*>"
        )
        for (match in blockRegex.findAll(section)) {
            val tag = match.groupValues[1].lowercase()
            val text = cleanHtmlText(match.groupValues[2])
            if (text.isBlank()) continue
            val low = text.lowercase()
            if (isStopMarker(low)) break
            if (tag == "h2" || tag == "h3") {
                if (paragraphs.isNotEmpty()) break
                if (meaningTitle.isEmpty() &&
                    isMeaningHeading(text, identity)
                ) {
                    meaningTitle = text
                }
                continue
            }
            if (!isMeaningParagraph(text)) {
                if (paragraphs.isNotEmpty() &&
                    isBoilerplate(low)
                ) {
                    break
                }
                continue
            }
            if (paragraphs.lastOrNull() != text) {
                paragraphs += text
            }
        }
        val totalChars = paragraphs.sumOf { it.length }
        if (paragraphs.isEmpty() || totalChars < 120 ||
            paragraphs.none { it.length >= 60 }
        ) {
            return PageOutcome.VerifiedNoMeaning
        }
        return PageOutcome.Found(
            MeaningContent(
                meaningTitle = meaningTitle.ifBlank {
                    "Significado de ${identity.title}"
                },
                artist = pageIdentity.second,
                songTitle = pageIdentity.first,
                paragraphs = paragraphs,
                sourceUrl = finalUrl,
                sourceId = sourceIdOf(finalUrl),
                fetchedAtMs = System.currentTimeMillis(),
                fromCache = false
            )
        )
    }

    /**
     * Captcha confirmado, no sospecha: solo cuenta si el
     * título o el H1 lo nombran, o si una frase visible de
     * verificación humana aparece en el texto de la página.
     * Un «captcha» suelto en un script, un pie o un atributo
     * no convierte un 403 de cortafuegos en captcha.
     */
    private fun isCaptchaConfirmedHtml(html: String): Boolean {
        val clean = stripScriptsAndStyles(html)
        val headings = listOf(
            Regex("(?is)<title[^>]*>(.*?)</title\\s*>"),
            Regex("(?is)<h1\\b[^>]*>(.*?)</h1\\s*>")
        ).flatMap { regex ->
            regex.findAll(clean).map { match ->
                normalizeForMatch(
                    cleanHtmlText(match.groupValues[1])
                )
            }
        }
        val headingPhrases = listOf(
            "captcha verification",
            "verificacion captcha",
            "human verification",
            "verificacion humana",
            "verify you are human",
            "verifica que eres humano",
            "are you a robot",
            "eres un robot"
        )
        if (headings.any { heading ->
                heading == "captcha" ||
                    headingPhrases.any { phrase ->
                        heading.contains(phrase)
                    }
            }
        ) {
            return true
        }
        val visible = normalizeForMatch(cleanHtmlText(clean))
        val visiblePhrases = listOf(
            "verify you are human",
            "please verify you are human",
            "verifica que eres humano",
            "confirma que eres humano",
            "are you a robot",
            "eres un robot",
            "im not a robot",
            "no soy un robot",
            "complete the captcha",
            "completa el captcha",
            "solve the captcha",
            "resuelve el captcha",
            "captcha verification",
            "verificacion captcha"
        )
        return visiblePhrases.any { phrase ->
            visible.contains(phrase)
        }
    }

    /** (título, artista) según H1 o descripción meta. */
    private fun pageIdentity(html: String): Pair<String, String>? {
        val h1 = Regex("(?is)<h1\\b[^>]*>(.*?)</h1\\s*>")
            .find(html)?.groupValues?.get(1)
            ?.let { cleanHtmlText(it) }
        if (!h1.isNullOrBlank()) {
            parseIdentityText(h1)?.let { return it }
        }
        val titleTag = Regex("(?is)<title[^>]*>(.*?)</title\\s*>")
            .find(html)?.groupValues?.get(1)
            ?.let { cleanHtmlText(it) }
        if (!titleTag.isNullOrBlank()) {
            parseIdentityText(titleTag)?.let { return it }
        }
        val descriptions = listOf(
            Regex(
                "(?is)<meta[^>]+name=[\"']description[\"']" +
                    "[^>]+content=[\"']([^\"']+)[\"']"
            ),
            Regex(
                "(?is)<meta[^>]+content=[\"']([^\"']+)[\"']" +
                    "[^>]+name=[\"']description[\"']"
            ),
            Regex(
                "(?is)<meta[^>]+property=[\"']og:description[\"']" +
                    "[^>]+content=[\"']([^\"']+)[\"']"
            )
        )
        for (regex in descriptions) {
            val description = regex.find(html)
                ?.groupValues?.get(1)
                ?.let { cleanHtmlText(it) } ?: continue
            val match = Regex(
                "(?is)^(.+?)\\s+es una canción de\\s+(.+?)" +
                    "(?:,\\s*artista\\b|\\.|$)"
            ).find(description) ?: continue
            return match.groupValues[1].trim() to
                match.groupValues[2].trim()
        }
        return null
    }

    private fun parseIdentityText(
        text: String
    ): Pair<String, String>? {
        val match = Regex(
            "(?is)Significado de la canción\\s+(.+)\\s+" +
                "\\(([^()]+)\\)\\s*(?:-|$)"
        ).find(text) ?: return null
        return match.groupValues[1].trim() to
            match.groupValues[2].trim()
    }

    private fun matchesIdentity(
        page: Pair<String, String>,
        identity: Identity
    ): Boolean {
        if (titleMatchRank(page.first, identity) == null) {
            return false
        }
        val pageArtist = cleanArtist(page.second)
        val pageArtistKey = normalizeForMatch(pageArtist)
        val pagePrimaryKey = normalizeForMatch(
            primaryArtist(pageArtist)
        )
        val primaryKey = normalizeForMatch(
            primaryArtist(identity.artist)
        )
        return pageArtistKey == identity.artistKey ||
            pagePrimaryKey == primaryKey ||
            pageArtistKey == primaryKey ||
            identity.artistKey.startsWith("$pageArtistKey ") ||
            compactKey(pageArtistKey) ==
                compactKey(identity.artistKey) ||
            compactKey(pagePrimaryKey) == compactKey(primaryKey)
    }

    /**
     * Rango de coincidencia de título: 0 exacto tras
     * limpiar feat/remaster/ruido, 1 compacto sin
     * espacios ni puntuación («Babydoll» = «Baby Doll»),
     * 2 base con subtítulo entre paréntesis o tras guion
     * («Lucid Dreams (Forget Me)»). Un extra que marca
     * otra grabación (live, remix, acoustic, Spanish
     * Version…) no se funde con la original.
     */
    private fun titleMatchRank(
        raw: String,
        identity: Identity
    ): Int? {
        val label = raw.replace(Regex("\\s+"), " ").trim()
        if (label.isBlank()) return null
        val cleanedKey = normalizeForMatch(cleanTitle(label))
        val rawKey = normalizeForMatch(label)
        if (cleanedKey == identity.titleKey ||
            rawKey == identity.titleKey
        ) {
            return 0
        }
        if (compactKey(cleanedKey) ==
            compactKey(identity.titleKey) ||
            compactKey(rawKey) == compactKey(identity.titleKey)
        ) {
            return 1
        }
        val base = titleBase(label)
        if (base != label) {
            val extra = label.removePrefix(base)
            if (!isDistinguishingVersion(extra, identity)) {
                val baseKey = normalizeForMatch(
                    cleanTitle(base)
                )
                if (baseKey == identity.titleKey ||
                    compactKey(baseKey) ==
                        compactKey(identity.titleKey)
                ) {
                    return 2
                }
            }
        }
        return null
    }

    private fun titleSlugMatchRank(
        segment: String,
        identity: Identity
    ): Int? {
        if (segment.all(Char::isDigit)) return null
        val segmentKey = normalizeForMatch(
            segment.replace('-', ' ')
        )
        if (segmentKey == identity.titleKey) return 0
        if (compactKey(segmentKey) ==
            compactKey(identity.titleKey)
        ) {
            return 1
        }
        val titleSlug = identity.titleSlug
        if (segment.startsWith("$titleSlug-")) {
            val extra = segment.removePrefix("$titleSlug-")
                .replace('-', ' ')
            if (!isDistinguishingVersion(extra, identity)) {
                return 2
            }
        }
        val compactTitle = compactKey(identity.titleKey)
        val compactSegment = segment.replace("-", "")
        if (compactSegment.startsWith(compactTitle) &&
            compactSegment.length > compactTitle.length
        ) {
            // Solo si el resto parece subtítulo pegado a
            // una base ya larga; la identidad de la página
            // final sigue siendo la que manda.
            if (compactTitle.length >= 8) return 2
        }
        return null
    }

    private fun titleBase(raw: String): String {
        var base = raw.trim()
        base = base.replace(
            Regex("\\s*[\\(\\[][^)\\]]*[\\)\\]]\\s*$"),
            ""
        ).trim()
        val dash = Regex("\\s+-\\s+").find(base)
        if (dash != null && dash.range.first > 0) {
            base = base.substring(0, dash.range.first).trim()
        }
        return base
    }

    private fun isDistinguishingVersion(
        extra: String,
        identity: Identity
    ): Boolean {
        val extraKey = normalizeForMatch(extra)
        if (extraKey.isBlank()) return false
        val markers = listOf(
            "live", "remix", "acoustic", "acustica",
            "demo", "instrumental", "spanish version",
            "version en espanol", "radio edit", "edit",
            "sped up", "slowed", "karaoke", "cover",
            "part ii", "part 2", "parte ii", "parte 2"
        )
        return markers.any { marker ->
            extraKey.contains(marker) &&
                !identity.titleKey.contains(marker)
        }
    }

    private fun compactKey(key: String): String =
        key.replace(" ", "")

    private fun bestRankedUrls(
        ranked: List<Pair<Int, String>>
    ): List<String> {
        if (ranked.isEmpty()) return emptyList()
        val bestRank = ranked.minOf { it.first }
        return ranked.filter { it.first == bestRank }
            .map { it.second }
            .distinct()
    }

    private fun pathSegments(url: String): List<String> =
        try {
            URI(url).path.split('/')
                .filter { it.isNotBlank() }
        } catch (_: Exception) {
            emptyList()
        }

    private fun letrasUrl(
        vararg segments: String
    ): String {
        val path = segments.joinToString("/")
        val suffix = if (path.endsWith(".html")) "" else "/"
        return "https://www.letras.com/$path$suffix"
    }

    private val RESERVED_LETRAS_SEGMENTS = setOf(
        "significados.html", "significado.html",
        "discografia", "fotos", "videos", "noticias",
        "biografia", "traduccion", "traducciones"
    )

    private fun artistSlugVariants(
        identity: Identity
    ): List<String> {
        val primary = slugify(primaryArtist(identity.artist))
        val variants = linkedSetOf<String>()
        if (primary.isNotBlank()) variants += primary
        variants += identity.artistSlug
        val compact = primary.replace("-", "")
        if (compact.isNotBlank()) variants += compact
        if (primary.startsWith("the-")) {
            variants += primary.removePrefix("the-")
        }
        return variants.filter { it.isNotBlank() }.take(3)
    }

    private fun titleSlugVariants(
        identity: Identity
    ): List<String> {
        val variants = linkedSetOf<String>()
        variants += identity.titleSlug
        val baseSlug = slugify(titleBase(identity.title))
        if (baseSlug.isNotBlank()) variants += baseSlug
        val compact = identity.titleSlug.replace("-", "")
        if (compact.isNotBlank()) variants += compact
        return variants.filter { it.isNotBlank() }.take(3)
    }

    private fun parseIndexCandidates(
        html: String,
        identity: Identity
    ): List<String> {
        val clean = stripScriptsAndStyles(html)
        val found = linkedSetOf<String>()
        val anchorRegex = Regex(
            "(?is)<a\\b[^>]*href=[\"']([^\"']+)[\"'][^>]*>" +
                "(.*?)</a\\s*>"
        )
        for (match in anchorRegex.findAll(clean)) {
            val href = unescapeEntities(match.groupValues[1])
            val label = cleanHtmlText(match.groupValues[2])
            val resolved = resolveLetrasUrl(href) ?: continue
            val segments = pathSegments(resolved)
            if (segments.size != 3) continue
            if (segments[0] !in artistSlugVariants(identity)) {
                continue
            }
            if (segments[2] != "significado.html") continue
            if (titleMatchRank(label, identity) == null &&
                titleSlugMatchRank(segments[1], identity) ==
                    null
            ) {
                continue
            }
            found += resolved
        }
        return found.toList()
    }

    private fun resolveLetrasUrl(href: String): String? {
        return try {
            val uri = URI("https://www.letras.com/")
                .resolve(href.trim())
            if (uri.scheme != "https") return null
            val host = uri.host?.lowercase() ?: return null
            if (host != "www.letras.com" &&
                host != "letras.com"
            ) {
                return null
            }
            URI(
                "https",
                "www.letras.com",
                uri.path,
                null,
                null
            ).toString()
        } catch (e: Exception) {
            null
        }
    }

    private fun sourceIdOf(url: String): String? {
        val segments = try {
            URI(url).path.split('/').filter { it.isNotBlank() }
        } catch (e: Exception) {
            return null
        }
        if (segments.size != 3 ||
            segments[2] != "significado.html"
        ) {
            return null
        }
        return segments[1].takeIf { it.all(Char::isDigit) }
    }

    private fun isMeaningHeading(
        text: String,
        identity: Identity
    ): Boolean {
        if (text.length !in 8..220) return false
        val low = text.lowercase()
        if (isBoilerplate(low) || isStopMarker(low)) {
            return false
        }
        val key = normalizeForMatch(text)
        return key != identity.titleKey &&
            key != identity.artistKey &&
            !low.startsWith("significado de la canción")
    }

    private fun isMeaningParagraph(text: String): Boolean {
        if (text.length < 40) return false
        val low = text.lowercase()
        if (isBoilerplate(low) || isStopMarker(low)) {
            return false
        }
        if (low.startsWith("escrita por") ||
            low.startsWith("edición y administración") ||
            low.startsWith("ecad verificado")
        ) {
            return false
        }
        return true
    }

    private fun isStopMarker(low: String): Boolean {
        return low.contains(
            "el significado de esta letra fue generado"
        ) || low.startsWith("escrita por") ||
            low.startsWith("edición y administración") ||
            low.contains("las más escuchadas") ||
            low.contains("navega sin anuncios") ||
            low.contains("compara los planes")
    }

    private fun isBoilerplate(low: String): Boolean {
        return low.contains("letras.com") ||
            low.contains("premium") ||
            low.contains("sin anuncios") ||
            low.contains("inicia sesión") ||
            low.contains("ya te has suscrito") ||
            (low.contains("compartir") && low.length < 80) ||
            low.contains("enviar letra") ||
            low.contains("ir a la radio del artista")
    }

    private fun stripScriptsAndStyles(html: String): String {
        var clean = html.replace(
            Regex("(?is)<script\\b.*?</script\\s*>"),
            " "
        )
        clean = clean.replace(
            Regex("(?is)<style\\b.*?</style\\s*>"),
            " "
        )
        clean = clean.replace(
            Regex("(?is)<noscript\\b.*?</noscript\\s*>"),
            " "
        )
        clean = clean.replace(Regex("(?is)<!--.*?-->"), " ")
        return clean
    }

    private fun cleanHtmlText(raw: String): String {
        var text = raw.replace(Regex("(?is)<br\\s*/?>"), " ")
        text = text.replace(Regex("<[^>]+>"), " ")
        text = unescapeEntities(text)
        return text.replace(Regex("\\s+"), " ").trim()
    }

    private fun unescapeEntities(raw: String): String {
        var text = raw
            .replace("&nbsp;", " ")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&amp;", "&")
        text = text.replace(Regex("&#(\\d+);")) {
            it.groupValues[1].toIntOrNull()
                ?.takeIf { code -> code in 1..0x10FFFF }
                ?.let { code -> String(Character.toChars(code)) }
                ?: ""
        }
        text = text.replace(Regex("&#x([0-9a-fA-F]+);")) {
            it.groupValues[1].toIntOrNull(16)
                ?.takeIf { code -> code in 1..0x10FFFF }
                ?.let { code -> String(Character.toChars(code)) }
                ?: ""
        }
        return text
    }

    // ---------- Identidad y normalización ----------

    private fun identityOf(
        artist: String,
        track: String
    ): Identity? {
        val cleanArtist = cleanArtist(artist)
        val cleanTitle = cleanTitle(track)
        if (cleanArtist.isBlank() || cleanTitle.isBlank()) {
            return null
        }
        val artistKey = normalizeForMatch(cleanArtist)
        val titleKey = normalizeForMatch(cleanTitle)
        if (artistKey in PLACEHOLDER_ARTISTS ||
            titleKey.isBlank()
        ) {
            return null
        }
        val artistSlug = slugify(cleanArtist)
        val titleSlug = slugify(cleanTitle)
        if (artistSlug.isBlank() || titleSlug.isBlank()) {
            return null
        }
        return Identity(
            artist = cleanArtist,
            title = cleanTitle,
            artistKey = artistKey,
            titleKey = titleKey,
            artistSlug = artistSlug,
            titleSlug = titleSlug
        )
    }

    private val PLACEHOLDER_ARTISTS = setOf(
        "artista desconocido",
        "artista misterioso",
        "desconocido",
        "unknown artist",
        "various artists",
        "varios artistas"
    )

    private fun cleanArtist(raw: String): String {
        return raw.trim()
            .replace(Regex("(?i)\\s*-\\s*topic\\s*$"), "")
            .replace(Regex("(?i)vevo\\s*$"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun primaryArtist(artist: String): String {
        val separators = listOf(
            ",", " & ", " feat. ", " feat ", " ft. ",
            " ft ", " featuring ", " x ", " + ", ";",
            " / ", " with ", " con "
        )
        var cut = artist.length
        for (separator in separators) {
            val index = artist.indexOf(
                separator,
                ignoreCase = true
            )
            if (index > 0 && index < cut) cut = index
        }
        return artist.substring(0, cut).trim()
    }

    /**
     * Quita ruido de plataforma y colaboración del título,
     * pero conserva versiones que son otra grabación
     * (live, remix, Spanish Version): esas no se funden
     * con la original.
     */
    private fun cleanTitle(raw: String): String {
        var title = raw.trim()
        title = title.replace(
            Regex(
                "(?i)\\s+[\\(\\[]?(feat\\.?|ft\\.?|featuring)" +
                    "\\s+.+$"
            ),
            ""
        )
        val removable = Regex(
            "(?i)\\s*[\\(\\[][^)\\]]*(" +
                "official\\s+(music\\s+)?(video|audio)|" +
                "official\\s+lyric\\s+video|lyric\\s+video|" +
                "visualizer|remaster(ed)?(\\s+\\d{4})?|" +
                "\\d{4}\\s+remaster(ed)?|hd|4k|explicit|" +
                "clean\\s+version|radio\\s+edit|single\\s+version" +
                ")[^)\\]]*[\\)\\]]"
        )
        var previous: String
        do {
            previous = title
            title = removable.replace(title, "").trim()
        } while (title != previous)
        return title.replace(Regex("\\s+"), " ").trim()
    }

    private fun normalizeForMatch(raw: String): String {
        val noAccents = Normalizer.normalize(
            raw,
            Normalizer.Form.NFD
        ).replace(
            Regex("\\p{InCombiningDiacriticalMarks}+"),
            ""
        )
        return noAccents.lowercase()
            .replace("&", " and ")
            .replace("'", "")
            .replace("’", "")
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun slugify(raw: String): String {
        return normalizeForMatch(raw)
            .replace(" ", "-")
            .trim('-')
    }

    // ---------- Caché en disco ----------

    private fun cacheFile(
        context: Context,
        identity: Identity
    ): File {
        val key = "${identity.artistKey}|${identity.titleKey}"
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(key.toByteArray(Charsets.UTF_8))
            .joinToString("") {
                "%02x".format(it.toInt() and 0xFF)
            }
        return File(
            File(context.filesDir, "meanings_v3"),
            "$hash.json"
        )
    }

    private fun readCache(
        file: File,
        identity: Identity
    ): Cached? {
        return try {
            if (!file.isFile || file.length() > 512_000L) {
                return null
            }
            val json = JSONObject(file.readText())
            if (json.optString("artistKey") !=
                identity.artistKey ||
                json.optString("titleKey") != identity.titleKey
            ) {
                return null
            }
            val fetchedAt = json.optLong("fetchedAtMs", 0L)
            when (json.optString("status")) {
                "found" -> {
                    val array = json.optJSONArray("paragraphs")
                        ?: return null
                    val paragraphs = buildList {
                        for (i in 0 until array.length()) {
                            val paragraph =
                                array.optString(i).trim()
                            if (paragraph.isNotBlank()) {
                                add(paragraph)
                            }
                        }
                    }
                    val sourceUrl = json.optString("sourceUrl")
                    if (paragraphs.isEmpty() ||
                        resolveLetrasUrl(sourceUrl) == null
                    ) {
                        return null
                    }
                    Cached.Found(
                        MeaningContent(
                            meaningTitle = json.optString(
                                "meaningTitle"
                            ).ifBlank {
                                "Significado de ${identity.title}"
                            },
                            artist = json.optString("artist")
                                .ifBlank { identity.artist },
                            songTitle = json.optString("songTitle")
                                .ifBlank { identity.title },
                            paragraphs = paragraphs,
                            sourceUrl = sourceUrl,
                            sourceId = json.optString("sourceId")
                                .ifBlank { null },
                            fetchedAtMs = fetchedAt,
                            fromCache = true
                        )
                    )
                }
                "not_found" -> Cached.NotFound(fetchedAt)
                else -> null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun writeCache(
        file: File,
        identity: Identity,
        content: MeaningContent
    ) {
        val json = JSONObject()
            .put("status", "found")
            .put("artistKey", identity.artistKey)
            .put("titleKey", identity.titleKey)
            .put("artist", content.artist)
            .put("songTitle", content.songTitle)
            .put("meaningTitle", content.meaningTitle)
            .put("paragraphs", JSONArray(content.paragraphs))
            .put("sourceUrl", content.sourceUrl)
            .put("sourceId", content.sourceId ?: "")
            .put("fetchedAtMs", content.fetchedAtMs)
        writeJsonAtomically(file, json)
    }

    private fun writeNegativeCache(
        file: File,
        identity: Identity,
        fetchedAtMs: Long
    ) {
        val json = JSONObject()
            .put("status", "not_found")
            .put("artistKey", identity.artistKey)
            .put("titleKey", identity.titleKey)
            .put("fetchedAtMs", fetchedAtMs)
        writeJsonAtomically(file, json)
    }

    private fun writeJsonAtomically(
        file: File,
        json: JSONObject
    ) {
        try {
            val parent = file.parentFile ?: return
            parent.mkdirs()
            val temp = File(parent, "${file.name}.tmp")
            temp.writeText(json.toString())
            if (!temp.renameTo(file)) {
                file.writeText(json.toString())
                temp.delete()
            }
        } catch (e: Exception) {
            // La caché es ahorro, no requisito: si no se
            // puede escribir, el significado ya se muestra.
        }
    }

    // ---------- HTTP acotado ----------

    private sealed interface HttpOutcome {
        data class Ok(
            val body: String,
            val finalUrl: String
        ) : HttpOutcome
        data object NotFound : HttpOutcome
        data object Offline : HttpOutcome
        data class Blocked(
            val httpCode: Int,
            val captchaConfirmed: Boolean
        ) : HttpOutcome
        data object Failed : HttpOutcome
    }

    private class Fetcher(
        private val deadlineMs: Long,
        job: Job?
    ) {
        private val current = AtomicReference<Call?>()

        // Job no tiene invokeOnCancellation (eso es de
        // CancellableContinuation): un vigilante hijo
        // suspendido en awaitCancellation cancela la Call
        // de OkHttp en curso en cuanto el trabajo que
        // pidió el significado se cancela, sin esperar a
        // que venza el timeout de lectura. UNDISPATCHED +
        // Unconfined para que el vigilante quede armado
        // al crear el Fetcher y reaccione en el hilo que
        // cancela; close() lo cancela al terminar.
        private val cancellation: Job? = job?.let { parent ->
            CoroutineScope(parent + Dispatchers.Unconfined)
                .launch(start = CoroutineStart.UNDISPATCHED) {
                    try {
                        awaitCancellation()
                    } catch (e: CancellationException) {
                        current.get()?.cancel()
                    }
                }
        }

        fun close() {
            cancellation?.cancel()
            current.get()?.cancel()
            current.set(null)
        }

        fun get(startUrl: String): HttpOutcome {
            var url = startUrl
            repeat(4) { redirectCount ->
                val remaining = deadlineMs -
                    System.currentTimeMillis()
                if (remaining <= 0) return HttpOutcome.Failed
                val resolved = resolveLetrasUrl(url)
                    ?: return HttpOutcome.Failed
                val request = Request.Builder()
                    .url(resolved)
                    .header("User-Agent", USER_AGENT)
                    .header(
                        "Accept",
                        "text/html,application/xhtml+xml"
                    )
                    .header(
                        "Accept-Language",
                        "es-ES,es;q=0.9"
                    )
                    .build()
                val call = httpClient.newBuilder()
                    .connectTimeout(
                        remaining.coerceIn(1_000L, 8_000L),
                        TimeUnit.MILLISECONDS
                    )
                    .readTimeout(
                        remaining.coerceIn(1_000L, 10_000L),
                        TimeUnit.MILLISECONDS
                    )
                    .callTimeout(
                        remaining,
                        TimeUnit.MILLISECONDS
                    )
                    .build()
                    .newCall(request)
                current.set(call)
                try {
                    return call.execute().use { response ->
                        val code = response.code
                        if (code in 300..399) {
                            val location =
                                response.header("Location")
                                    ?: return@use HttpOutcome
                                        .Failed
                            if (redirectCount == 3) {
                                return@use HttpOutcome.Failed
                            }
                            url = URI(resolved)
                                .resolve(location)
                                .toString()
                            return@repeat
                        }
                        when (code) {
                            200 -> {
                                val body = readBody(response)
                                    ?: return@use HttpOutcome
                                        .Failed
                                HttpOutcome.Ok(
                                    body = body,
                                    finalUrl = resolved
                                )
                            }
                            404, 410 -> HttpOutcome.NotFound
                            401, 403, 429 -> {
                                // Cuerpo de error acotado
                                // solo para distinguir un
                                // captcha confirmado de un
                                // rechazo seco del
                                // cortafuegos; no se salta
                                // nada.
                                val errorBody = try {
                                    readBody(
                                        response,
                                        maxBytes = 512_000
                                    )
                                } catch (e: Exception) {
                                    null
                                }
                                HttpOutcome.Blocked(
                                    httpCode = code,
                                    captchaConfirmed =
                                        errorBody?.let {
                                            isCaptchaConfirmedHtml(
                                                it
                                            )
                                        } ?: false
                                )
                            }
                            else -> HttpOutcome.Failed
                        }
                    }
                } catch (e: UnknownHostException) {
                    return HttpOutcome.Offline
                } catch (e: ConnectException) {
                    return HttpOutcome.Offline
                } catch (e: SocketTimeoutException) {
                    return HttpOutcome.Failed
                } catch (e: Exception) {
                    return HttpOutcome.Failed
                } finally {
                    if (current.get() === call) {
                        current.set(null)
                    }
                }
            }
            return HttpOutcome.Failed
        }

        private fun readBody(
            response: okhttp3.Response,
            maxBytes: Int = MAX_HTML_BYTES
        ): String? {
            val body = response.body ?: return null
            val contentType = response
                .header("Content-Type")
                ?.lowercase().orEmpty()
            if (contentType.isNotBlank() &&
                !contentType.contains("text/html") &&
                !contentType.contains("application/xhtml")
            ) {
                return null
            }
            val raw = BufferedInputStream(body.byteStream())
            // Sin Accept-Encoding manual, OkHttp pide gzip
            // y descomprime él; si aun así el servidor
            // declara gzip, se descomprime aquí.
            val stream = if (
                response.header("Content-Encoding")
                    ?.contains("gzip", ignoreCase = true) ==
                    true
            ) {
                GZIPInputStream(raw)
            } else {
                raw
            }
            val bytes = stream.use { input ->
                val buffer = ByteArray(16_384)
                val output = java.io.ByteArrayOutputStream()
                while (true) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    if (output.size() + read > maxBytes) {
                        return null
                    }
                    output.write(buffer, 0, read)
                }
                output.toByteArray()
            }
            val charset = body.contentType()?.charset()
                ?: Regex("charset=([^;\\s]+)")
                    .find(contentType)
                    ?.groupValues?.get(1)
                    ?.trim('"', '\'')
                    ?.let { name ->
                        try {
                            charset(name)
                        } catch (e: Exception) {
                            Charsets.UTF_8
                        }
                    } ?: Charsets.UTF_8
            return String(bytes, charset)
        }
    }

}
