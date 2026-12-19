// Superficie de Letras.com para el significado.
//
// OkHttp quedó rechazado por Akamai en el teléfono de
// Dahel (HTTP 403) aunque su navegador entra con y sin
// VPN. Sin caché, un WebView real del tamaño de la zona
// de la letra recorre rutas acotadas bajo un overlay
// nativo opaco: el usuario solo ve «Buscando el
// significado…» y nunca tiene que entrar a la canción ni
// buscar la sección dentro de la página. La página se
// revela solo si Letras.com pide verificación o si hay
// un fallo técnico que requiera al usuario; el éxito pasa
// directo al panel nativo y se cachea. Nada de 1x1, nada
// de precarga, nada de simular toques ni resolver
// captchas: la carga nace del gesto de tocar
// «Significado».
package com.aural.player.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.view.ViewGroup
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.SslErrorHandler
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aural.player.data.MeaningClient
import com.aural.player.data.MeaningContent
import com.aural.player.data.MeaningWebBlock
import com.aural.player.data.MeaningWebCandidate
import com.aural.player.data.MeaningWebPlan
import com.aural.player.data.MeaningWebRoute
import com.aural.player.data.MeaningWebRouteKind
import com.aural.player.shared.AuralLoadingIndicator
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class MeaningWebPhase {
    LOADING,
    EXTRACTING,
    CHALLENGE,
    NOT_FOUND,
    AMBIGUOUS,
    FAILED
}

/**
 * Nota única del significado: la búsqueda es estricta por
 * artista + título, así que unos datos correctos en la
 * canción dan mejores resultados. La comparten la carga,
 * el panel nativo y los errores, sin duplicarla en cada
 * superficie.
 */
@Composable
internal fun MeaningMetadataNote(
    modifier: Modifier = Modifier
) {
    Text(
        text = "Para mejores resultados, la canción debe " +
            "tener artista y título correctos.",
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow
            )
            .padding(horizontal = 12.dp, vertical = 8.dp)
    )
}

@Composable
internal fun MeaningWebSurface(
    plan: MeaningWebPlan,
    modifier: Modifier = Modifier,
    onFound: (MeaningContent) -> Unit,
    onLoadingChanged: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val latestOnFound by rememberUpdatedState(onFound)
    val latestOnLoadingChanged by rememberUpdatedState(
        onLoadingChanged
    )
    var phase by remember(plan) {
        mutableStateOf(MeaningWebPhase.LOADING)
    }
    var status by remember(plan) {
        mutableStateOf("Buscando el significado…")
    }
    var progress by remember(plan) { mutableIntStateOf(0) }
    var routeQueue by remember(plan) {
        mutableStateOf(plan.routes)
    }
    var routeIndex by remember(plan) { mutableIntStateOf(0) }
    var currentUrl by remember(plan) {
        mutableStateOf(plan.routes.first().url)
    }
    var httpStatus by remember(plan) {
        mutableStateOf<Int?>(null)
    }
    var confirmedAbsenceSeen by remember(plan) {
        mutableStateOf(false)
    }
    var terminalOpenUrl by remember(plan) {
        mutableStateOf(plan.indexUrl)
    }
    var loadFailed by remember(plan) { mutableStateOf(false) }
    var renderGone by remember(plan) { mutableStateOf(false) }
    var recreateKey by remember(plan) { mutableIntStateOf(0) }
    var extractionGeneration by remember(plan) {
        mutableIntStateOf(0)
    }
    var extractionKey by remember(plan) {
        mutableStateOf<String?>(null)
    }
    var webView by remember(plan, recreateKey) {
        mutableStateOf<WebView?>(null)
    }
    val busy = phase == MeaningWebPhase.LOADING ||
        phase == MeaningWebPhase.EXTRACTING
    val nativeTerminal = phase == MeaningWebPhase.NOT_FOUND ||
        phase == MeaningWebPhase.AMBIGUOUS

    LaunchedEffect(busy) {
        latestOnLoadingChanged(busy)
    }
    DisposableEffect(plan) {
        onDispose {
            extractionGeneration++
            latestOnLoadingChanged(false)
        }
    }

    fun currentRoute(): MeaningWebRoute =
        routeQueue.getOrElse(routeIndex) {
            plan.routes.first()
        }

    fun setBusyStatus() {
        status = "Buscando el significado…"
    }

    fun loadRoute(view: WebView, index: Int) {
        val route = routeQueue.getOrElse(index) {
            plan.routes.first()
        }
        routeIndex = index
        currentUrl = route.url
        httpStatus = null
        loadFailed = false
        extractionKey = null
        extractionGeneration++
        phase = MeaningWebPhase.LOADING
        setBusyStatus()
        progress = 0
        view.loadUrl(route.url)
    }

    fun finishNotFound(confirmedAbsence: Boolean) {
        extractionGeneration++
        if (confirmedAbsence) {
            scope.launch(Dispatchers.IO) {
                MeaningClient.rememberWebNotFound(
                    context,
                    plan.artist,
                    plan.title
                )
            }
        }
        terminalOpenUrl = plan.indexUrl
        phase = MeaningWebPhase.NOT_FOUND
        status = "No se encontró un significado que " +
            "coincida con seguridad con " +
            "${plan.artist} — ${plan.title}."
        latestOnLoadingChanged(false)
    }

    fun finishAmbiguous() {
        extractionGeneration++
        terminalOpenUrl = plan.indexUrl
        phase = MeaningWebPhase.AMBIGUOUS
        status = "Hay más de un significado posible para " +
            "${plan.artist} — ${plan.title} y Aural no " +
            "va a adivinar cuál es."
        latestOnLoadingChanged(false)
    }

    fun finishFailed(message: String) {
        extractionGeneration++
        terminalOpenUrl = currentUrl
        phase = MeaningWebPhase.FAILED
        status = message
        latestOnLoadingChanged(false)
    }

    fun advance(
        view: WebView,
        confirmedAbsence: Boolean = false,
        skipOtherArtistVariants: Boolean = false
    ) {
        if (confirmedAbsence) confirmedAbsenceSeen = true
        val route = currentRoute()
        var next = routeIndex + 1
        while (next < routeQueue.size) {
            val candidate = routeQueue[next]
            if (!skipOtherArtistVariants ||
                candidate.artistVariantIndex ==
                    route.artistVariantIndex ||
                candidate.kind == MeaningWebRouteKind.SONG ||
                candidate.kind == MeaningWebRouteKind.MEANING
            ) {
                break
            }
            next++
        }
        if (next < routeQueue.size) {
            loadRoute(view, next)
        } else {
            finishNotFound(
                confirmedAbsenceSeen || confirmedAbsence
            )
        }
    }

    fun insertAndLoad(
        view: WebView,
        routes: List<MeaningWebRoute>
    ) {
        if (routes.isEmpty()) {
            advance(view)
            return
        }
        if (routes.size > 1) {
            finishAmbiguous()
            return
        }
        routeQueue = routeQueue.take(routeIndex + 1) +
            routes + routeQueue.drop(routeIndex + 1)
        loadRoute(view, routeIndex + 1)
    }

    fun artistSlugFromUrl(url: String): String {
        val segment = try {
            Uri.parse(url).pathSegments.firstOrNull()
        } catch (_: Exception) {
            null
        }
        return segment?.takeIf {
            it in plan.artistSlugVariants
        } ?: currentRoute().artistSlug
    }

    fun extract(view: WebView, attempt: Int = 0) {
        val url = view.url ?: currentUrl
        if (!MeaningClient.isLetrasWebUrl(url)) {
            finishFailed(
                "La página salió de Letras.com y Aural " +
                    "no extrae texto fuera de la fuente."
            )
            return
        }
        val key = "$routeIndex|$url|$attempt"
        if (attempt == 0 && extractionKey == key &&
            phase == MeaningWebPhase.EXTRACTING
        ) {
            return
        }
        extractionKey = key
        val generation = ++extractionGeneration
        val route = currentRoute()
        val statusCode = httpStatus
        phase = MeaningWebPhase.EXTRACTING
        setBusyStatus()
        view.evaluateJavascript(MEANING_DOM_SCRIPT) { raw ->
            if (generation != extractionGeneration) {
                return@evaluateJavascript
            }
            fun retryLateOrAdvance(
                confirmedAbsence: Boolean = false,
                skipOtherArtistVariants: Boolean = false
            ) {
                val notThere = statusCode == 404 ||
                    statusCode == 410
                if (!notThere && attempt < 2) {
                    scope.launch {
                        delay(1_200L * (attempt + 1))
                        if (generation ==
                            extractionGeneration &&
                            webView === view
                        ) {
                            extract(view, attempt + 1)
                        }
                    }
                } else {
                    advance(
                        view,
                        confirmedAbsence = confirmedAbsence,
                        skipOtherArtistVariants =
                            skipOtherArtistVariants
                    )
                }
            }
            val payload = decodeJavascriptJson(raw)
            if (payload == null) {
                if (attempt < 2) {
                    scope.launch {
                        delay(1_200L * (attempt + 1))
                        if (generation ==
                            extractionGeneration &&
                            webView === view
                        ) {
                            extract(view, attempt + 1)
                        }
                    }
                } else if (routeIndex + 1 <
                    routeQueue.size
                ) {
                    advance(view)
                } else {
                    finishFailed(
                        "No se pudo leer la página de " +
                            "Letras.com. Queda visible " +
                            "como respaldo; puedes " +
                            "reintentar la extracción o " +
                            "abrirla fuera."
                    )
                }
                return@evaluateJavascript
            }
            if (payload.optBoolean("challenge")) {
                terminalOpenUrl = url
                phase = MeaningWebPhase.CHALLENGE
                status = "Letras.com pidió una " +
                    "verificación. Resuélvela en la " +
                    "página visible y toca «Reintentar " +
                    "extracción». Aural no simula " +
                    "toques ni la resuelve."
                latestOnLoadingChanged(false)
                return@evaluateJavascript
            }
            if (statusCode == 429) {
                finishFailed(
                    "Letras.com limitó las peticiones " +
                        "por ahora. La página queda " +
                        "visible como respaldo; puedes " +
                        "reintentarlo más tarde o abrirla " +
                        "fuera."
                )
                return@evaluateJavascript
            }
            val candidates = buildList {
                val array = payload.optJSONArray("candidates")
                if (array != null) {
                    for (i in 0 until array.length()) {
                        val item = array.optJSONObject(i)
                            ?: continue
                        add(
                            MeaningWebCandidate(
                                label = item.optString("label"),
                                url = item.optString("url")
                            )
                        )
                    }
                }
            }
            val artistSlug = artistSlugFromUrl(url)
            when (payload.optString("kind")) {
                "index" -> {
                    val exact = MeaningClient
                        .filterWebCandidates(
                            plan,
                            candidates,
                            artistSlug
                        )
                    when {
                        exact.size == 1 -> insertAndLoad(
                            view,
                            listOf(
                                MeaningWebRoute(
                                    kind = MeaningWebRouteKind
                                        .MEANING,
                                    url = exact.first(),
                                    artistSlug = artistSlug,
                                    artistVariantIndex = route
                                        .artistVariantIndex
                                )
                            )
                        )
                        exact.size > 1 -> finishAmbiguous()
                        else -> retryLateOrAdvance(
                            confirmedAbsence =
                                statusCode == null ||
                                    statusCode in 200..399
                        )
                    }
                }
                "artist" -> {
                    val exact = MeaningClient
                        .filterWebSongCandidates(
                            plan,
                            candidates,
                            artistSlug
                        )
                    when {
                        exact.size == 1 -> insertAndLoad(
                            view,
                            listOf(
                                MeaningWebRoute(
                                    kind = MeaningWebRouteKind
                                        .SONG,
                                    url = exact.first(),
                                    artistSlug = artistSlug,
                                    artistVariantIndex = route
                                        .artistVariantIndex
                                )
                            )
                        )
                        exact.size > 1 -> finishAmbiguous()
                        else -> retryLateOrAdvance(
                            confirmedAbsence =
                                statusCode == null ||
                                    statusCode in 200..399,
                            skipOtherArtistVariants =
                                statusCode == null ||
                                    statusCode in 200..399
                        )
                    }
                }
                "song" -> {
                    val pageTitle = payload.optString(
                        "pageTitle"
                    )
                    val pageArtist = payload.optString(
                        "pageArtist"
                    )
                    when {
                        MeaningClient.matchesWebIdentity(
                            plan,
                            pageTitle,
                            pageArtist
                        ) -> insertAndLoad(
                            view,
                            MeaningClient
                                .meaningRoutesFromSong(
                                    plan,
                                    url,
                                    candidates,
                                    artistSlug
                                ).map { next ->
                                    next.copy(
                                        artistVariantIndex =
                                            route
                                                .artistVariantIndex
                                    )
                                }
                        )
                        pageTitle.isBlank() ||
                            pageArtist.isBlank() ->
                            retryLateOrAdvance()
                        else -> finishFailed(
                            "La página de la canción no " +
                                "confirmó que sea " +
                                "${plan.artist} — " +
                                "${plan.title}. Queda " +
                                "visible como respaldo."
                        )
                    }
                }
                "meaning" -> {
                    val blocks = buildList {
                        val array = payload.optJSONArray(
                            "blocks"
                        )
                        if (array != null) {
                            for (i in 0 until array.length()) {
                                val item = array
                                    .optJSONObject(i)
                                    ?: continue
                                add(
                                    MeaningWebBlock(
                                        tag = item.optString(
                                            "tag"
                                        ),
                                        text = item.optString(
                                            "text"
                                        )
                                    )
                                )
                            }
                        }
                    }
                    val pageTitle = payload.optString(
                        "pageTitle"
                    )
                    val pageArtist = payload.optString(
                        "pageArtist"
                    )
                    scope.launch {
                        val content = withContext(
                            Dispatchers.IO
                        ) {
                            MeaningClient.acceptWebMeaning(
                                context = context,
                                artist = plan.artist,
                                track = plan.title,
                                pageTitle = pageTitle,
                                pageArtist = pageArtist,
                                blocks = blocks,
                                sourceUrl = url
                            )
                        }
                        if (generation !=
                            extractionGeneration
                        ) {
                            return@launch
                        }
                        when {
                            content != null -> {
                                latestOnLoadingChanged(false)
                                latestOnFound(content)
                            }
                            statusCode == 404 ||
                                statusCode == 410 -> {
                                if (route.verifiedSong) {
                                    finishNotFound(
                                        confirmedAbsence = true
                                    )
                                } else {
                                    advance(view)
                                }
                            }
                            attempt < 2 -> {
                                delay(1_200L * (attempt + 1))
                                if (generation ==
                                    extractionGeneration &&
                                    webView === view
                                ) {
                                    extract(view, attempt + 1)
                                }
                            }
                            route.verifiedSong ->
                                finishFailed(
                                    "La página del " +
                                        "significado no " +
                                        "confirmó con " +
                                        "seguridad que sea " +
                                        "${plan.artist} — " +
                                        "${plan.title}, o su " +
                                        "texto aún no cargó. " +
                                        "Queda visible como " +
                                        "respaldo."
                                )
                            routeIndex + 1 <
                                routeQueue.size ->
                                advance(view)
                            else -> finishFailed(
                                "La página no confirmó " +
                                    "con seguridad que " +
                                    "sea el significado " +
                                    "de ${plan.artist} — " +
                                    "${plan.title}. Queda " +
                                    "visible como respaldo."
                            )
                        }
                    }
                }
                else -> retryLateOrAdvance()
            }
        }
    }

    fun restart() {
        extractionGeneration++
        routeQueue = plan.routes
        routeIndex = 0
        currentUrl = plan.routes.first().url
        httpStatus = null
        confirmedAbsenceSeen = false
        terminalOpenUrl = plan.indexUrl
        loadFailed = false
        renderGone = false
        extractionKey = null
        phase = MeaningWebPhase.LOADING
        setBusyStatus()
        progress = 0
        val view = webView
        if (view == null || nativeTerminal) {
            recreateKey++
        } else {
            loadRoute(view, 0)
        }
    }

    fun retryExtraction() {
        when (phase) {
            MeaningWebPhase.NOT_FOUND,
            MeaningWebPhase.AMBIGUOUS -> restart()
            else -> {
                val view = webView
                if (renderGone || view == null) {
                    restart()
                } else if (loadFailed) {
                    loadRoute(view, routeIndex)
                } else {
                    extractionKey = null
                    extract(view)
                }
            }
        }
    }

    fun openExternal() {
        val target = when {
            busy -> plan.indexUrl
            nativeTerminal -> terminalOpenUrl
            currentUrl.isNotBlank() &&
                MeaningClient.isLetrasWebUrl(currentUrl) ->
                currentUrl
            else -> terminalOpenUrl
        }
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(target))
            )
        } catch (_: Exception) {
            Toast.makeText(
                context,
                "No se pudo abrir letras.com",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    Column(
        modifier = modifier.padding(
            horizontal = 16.dp,
            vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "SIGNIFICADO · LETRAS.COM",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${plan.artist} — ${plan.title}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (busy) {
                AuralLoadingIndicator(
                    modifier = Modifier.size(24.dp),
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }
        Text(
            text = status,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (busy && progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerLow
                )
        ) {
            if (renderGone || nativeTerminal) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(14.dp),
                    horizontalAlignment =
                        Alignment.CenterHorizontally
                ) {
                    Spacer(Modifier.weight(1f))
                    Icon(
                        imageVector = Icons.Filled.AutoStories,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        modifier = Modifier.size(40.dp)
                    )
                    Text(
                        text = if (renderGone) {
                            "La página de Letras.com se " +
                                "cerró por un fallo del " +
                                "visor. La reproducción " +
                                "sigue igual."
                        } else if (phase ==
                            MeaningWebPhase.AMBIGUOUS
                        ) {
                            "Más de una posibilidad"
                        } else {
                            "Sin significado confirmado"
                        },
                        style = MaterialTheme.typography
                            .titleMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "Fuente: Letras.com",
                        style = MaterialTheme.typography
                            .bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    MeaningMetadataNote()
                    Spacer(Modifier.weight(1f))
                }
            } else {
                key(recreateKey) {
                    AndroidView(
                        factory = { factoryContext ->
                            createMeaningWebView(
                                context = factoryContext,
                                onPageStarted = { url ->
                                    currentUrl = url
                                    loadFailed = false
                                    progress = 0
                                    if (phase ==
                                        MeaningWebPhase
                                            .CHALLENGE ||
                                        phase ==
                                            MeaningWebPhase
                                                .FAILED
                                    ) {
                                        phase =
                                            MeaningWebPhase
                                                .LOADING
                                        setBusyStatus()
                                    }
                                },
                                onPageFinished = { view, url ->
                                    currentUrl = url
                                    progress = 100
                                    if (!loadFailed &&
                                        phase !=
                                            MeaningWebPhase
                                                .NOT_FOUND &&
                                        phase !=
                                            MeaningWebPhase
                                                .AMBIGUOUS
                                    ) {
                                        extract(view)
                                    }
                                },
                                onProgress = { value ->
                                    progress = value
                                },
                                onHttpStatus = { code, url ->
                                    if (url == currentUrl ||
                                        url == currentRoute().url
                                    ) {
                                        httpStatus = code
                                    }
                                },
                                onMainFrameError = { message ->
                                    loadFailed = true
                                    finishFailed(message)
                                },
                                onRenderGone = {
                                    renderGone = true
                                    loadFailed = true
                                    finishFailed(
                                        "La página de " +
                                            "Letras.com se " +
                                            "cerró por un fallo " +
                                            "del visor."
                                    )
                                }
                            ).also { created ->
                                webView = created
                                created.loadUrl(
                                    routeQueue
                                        .getOrElse(routeIndex) {
                                            plan.routes.first()
                                        }.url
                                )
                            }
                        },
                        update = { view ->
                            if (webView !== view) {
                                webView = view
                            }
                        },
                        onRelease = { view ->
                            extractionGeneration++
                            if (webView === view) {
                                webView = null
                            }
                            destroyMeaningWebView(view)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                }
                if (busy) {
                    // Overlay nativo opaco: el WebView
                    // trabaja a tamaño real debajo, pero
                    // el usuario no ve ni toca la página
                    // durante rutas, carga y extracción.
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                MaterialTheme.colorScheme
                                    .surfaceContainerLow
                            )
                            .pointerInput(Unit) {
                                awaitEachGesture {
                                    awaitFirstDown().consume()
                                }
                            }
                            .padding(24.dp),
                        verticalArrangement =
                            Arrangement.spacedBy(14.dp),
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {
                        Spacer(Modifier.weight(1f))
                        AuralLoadingIndicator(
                            modifier = Modifier.size(36.dp),
                            color = MaterialTheme
                                .colorScheme.primary
                        )
                        Text(
                            text = "Buscando el significado…",
                            style = MaterialTheme.typography
                                .titleMedium,
                            color = MaterialTheme.colorScheme
                                .onSurface,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "Fuente: Letras.com",
                            style = MaterialTheme.typography
                                .bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        MeaningMetadataNote()
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (!busy) {
            MeaningMetadataNote(
                modifier = Modifier.fillMaxWidth()
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = { retryExtraction() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme
                            .colorScheme.primary,
                        contentColor = MaterialTheme
                            .colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = if (nativeTerminal) {
                            "Reintentar"
                        } else {
                            "Reintentar extracción"
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                OutlinedButton(
                    onClick = { openExternal() },
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        text = "Abrir en letras.com",
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        Spacer(Modifier.height(2.dp))
    }
}

@SuppressLint("SetJavaScriptEnabled")
private fun createMeaningWebView(
    context: android.content.Context,
    onPageStarted: (String) -> Unit,
    onPageFinished: (WebView, String) -> Unit,
    onProgress: (Int) -> Unit,
    onHttpStatus: (Int, String) -> Unit,
    onMainFrameError: (String) -> Unit,
    onRenderGone: () -> Unit
): WebView {
    val view = WebView(context)
    view.layoutParams = ViewGroup.LayoutParams(
        ViewGroup.LayoutParams.MATCH_PARENT,
        ViewGroup.LayoutParams.MATCH_PARENT
    )
    with(view.settings) {
        // JS solo porque la página y su sensor lo
        // necesitan; sin puente JS->Kotlin.
        javaScriptEnabled = true
        domStorageEnabled = true
        allowFileAccess = false
        allowContentAccess = false
        allowFileAccessFromFileURLs = false
        allowUniversalAccessFromFileURLs = false
        javaScriptCanOpenWindowsAutomatically = false
        setSupportMultipleWindows(false)
        mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
        loadsImagesAutomatically = false
        blockNetworkImage = true
        mediaPlaybackRequiresUserGesture = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            safeBrowsingEnabled = true
        }
        // UA genuino del WebView + token honesto de Aural.
        val genuine = userAgentString.orEmpty()
        userAgentString = if (
            genuine.contains("AuralPlayer/1.6.1")
        ) {
            genuine
        } else {
            "$genuine AuralPlayer/1.6.1"
        }
    }
    CookieManager.getInstance().apply {
        setAcceptCookie(true)
        setAcceptThirdPartyCookies(view, false)
    }
    view.setDownloadListener { _, _, _, _, _ ->
        // Sin descargas desde la página de la fuente.
    }
    view.webChromeClient = object : WebChromeClient() {
        override fun onProgressChanged(
            view: WebView?,
            newProgress: Int
        ) {
            onProgress(newProgress)
        }
    }
    view.webViewClient = object : WebViewClient() {
        override fun shouldOverrideUrlLoading(
            view: WebView?,
            request: WebResourceRequest?
        ): Boolean {
            val url = request?.url?.toString().orEmpty()
            if (request?.isForMainFrame == true &&
                !MeaningClient.isLetrasWebUrl(url)
            ) {
                // Fuera de Letras.com solo por el botón
                // explícito «Abrir en letras.com».
                return true
            }
            return false
        }

        override fun shouldInterceptRequest(
            view: WebView?,
            request: WebResourceRequest?
        ): WebResourceResponse? {
            val url = request?.url ?: return blockedResponse()
            val scheme = url.scheme?.lowercase()
            if (scheme != "https" && scheme != "http") {
                return blockedResponse()
            }
            if (request.isForMainFrame) return null
            if (shouldBlockSubresource(
                    url.toString(),
                    request.requestHeaders
                )
            ) {
                return blockedResponse()
            }
            return null
        }

        override fun onPageStarted(
            view: WebView?,
            url: String?,
            favicon: Bitmap?
        ) {
            if (!url.isNullOrBlank()) onPageStarted(url)
        }

        override fun onPageFinished(
            view: WebView?,
            url: String?
        ) {
            if (view != null && !url.isNullOrBlank()) {
                onPageFinished(view, url)
            }
        }

        override fun onReceivedError(
            view: WebView?,
            request: WebResourceRequest?,
            error: WebResourceError?
        ) {
            if (request?.isForMainFrame == true) {
                onMainFrameError(
                    "No se pudo cargar Letras.com. " +
                        "Revisa la conexión y toca " +
                        "«Reintentar extracción»."
                )
            }
        }

        override fun onReceivedHttpError(
            view: WebView?,
            request: WebResourceRequest?,
            errorResponse: WebResourceResponse?
        ) {
            if (request?.isForMainFrame == true &&
                (errorResponse?.statusCode ?: 0) >= 400
            ) {
                // No se declara fallo todavía: un 404 de
                // ruta avanza a la siguiente parada bajo el
                // overlay; un desafío de Akamai se revela
                // solo cuando el DOM lo confirma.
                onHttpStatus(
                    errorResponse?.statusCode ?: 0,
                    request.url?.toString().orEmpty()
                )
                onProgress(100)
            }
        }

        override fun onReceivedSslError(
            view: WebView?,
            handler: SslErrorHandler?,
            error: SslError?
        ) {
            handler?.cancel()
            onMainFrameError(
                "La conexión segura con Letras.com no se " +
                    "pudo verificar y Aural no la salta."
            )
        }

        override fun onRenderProcessGone(
            view: WebView?,
            detail: RenderProcessGoneDetail?
        ): Boolean {
            onRenderGone()
            return true
        }
    }
    return view
}

private fun destroyMeaningWebView(view: WebView) {
    try {
        view.stopLoading()
        view.webChromeClient = null
        view.webViewClient = WebViewClient()
        view.removeAllViews()
        (view.parent as? ViewGroup)?.removeView(view)
        view.destroy()
    } catch (_: Exception) {
        // Cerrar/cambiar de canción nunca debe tumbar la
        // reproducción por limpiar el visor.
    }
}

private fun blockedResponse(): WebResourceResponse =
    WebResourceResponse(
        "text/plain",
        "utf-8",
        ByteArrayInputStream(ByteArray(0))
    )

/**
 * Ahorro sin romper la fuente: fuera imágenes, media,
 * fuentes y trackers evidentes. Scripts y CSS de Letras
 * y endpoints HTTPS de sensor que no sean tracker pasan.
 */
private fun shouldBlockSubresource(
    rawUrl: String,
    headers: Map<String, String>
): Boolean {
    val uri = try {
        Uri.parse(rawUrl)
    } catch (_: Exception) {
        return true
    }
    val host = uri.host?.lowercase().orEmpty()
    val path = uri.path?.lowercase().orEmpty()
    val accept = headers.entries.firstOrNull {
        it.key.equals("Accept", ignoreCase = true)
    }?.value?.lowercase().orEmpty()
    if (accept.startsWith("image/") ||
        accept.startsWith("video/") ||
        accept.startsWith("audio/") ||
        accept.startsWith("font/")
    ) {
        return true
    }
    val blockedExtension = listOf(
        ".png", ".jpg", ".jpeg", ".gif", ".webp", ".avif",
        ".svg", ".ico", ".mp4", ".webm", ".mp3", ".ogg",
        ".wav", ".m4a", ".woff", ".woff2", ".ttf", ".otf",
        ".eot"
    ).any { path.endsWith(it) }
    if (blockedExtension) return true
    val trackerHosts = listOf(
        "google-analytics.com",
        "googletagmanager.com",
        "doubleclick.net",
        "googlesyndication.com",
        "googleadservices.com",
        "facebook.net",
        "connect.facebook.net",
        "scorecardresearch.com",
        "quantserve.com",
        "hotjar.com",
        "clarity.ms",
        "criteo.com",
        "taboola.com",
        "outbrain.com",
        "amazon-adsystem.com",
        "adsrvr.org",
        "adnxs.com",
        "pubmatic.com",
        "rubiconproject.com",
        "openx.net",
        "smartadserver.com"
    )
    if (trackerHosts.any {
            host == it || host.endsWith(".$it")
        }
    ) {
        return true
    }
    val trackerPaths = listOf(
        "/gtag/", "/gtm.js", "/analytics", "/collect?",
        "/beacon", "/pixel", "/ads/", "/adserver"
    )
    return trackerPaths.any { path.contains(it) } &&
        host != "www.letras.com" && host != "letras.com"
}

private fun decodeJavascriptJson(raw: String?): JSONObject? {
    if (raw.isNullOrBlank() || raw == "null") return null
    return try {
        // evaluateJavascript devuelve el string JSON ya
        // codificado como string JS: se desenvuelve una
        // vez y luego se parsea el objeto real.
        val unwrapped = JSONObject(
            "{\"value\":$raw}"
        ).optString("value")
        if (unwrapped.isBlank()) null else JSONObject(unwrapped)
    } catch (_: Exception) {
        null
    }
}

// Lectura mínima del DOM bajo el overlay. No hace clics,
// no rellena nada y no resuelve desafíos: devuelve
// enlaces candidatos o bloques para que Kotlin verifique
// identidad y decida la siguiente ruta automática.
private const val MEANING_DOM_SCRIPT = """
(function() {
  function clean(s) {
    return (s || '').replace(/\s+/g, ' ').trim();
  }
  function visible(el) {
    if (!el) return false;
    var r = el.getBoundingClientRect();
    var st = window.getComputedStyle(el);
    return r.width > 0 && r.height > 0 &&
      st.display !== 'none' && st.visibility !== 'hidden';
  }
  var bodyText = clean(document.body ? document.body.innerText : '');
  var low = bodyText.toLowerCase();
  var challengePhrases = [
    'verify you are human',
    'verifica que eres humano',
    'verifique que você é humano',
    'complete the captcha',
    'resuelve el captcha',
    'security check',
    'comprobación de seguridad',
    'access denied',
    'acceso denegado'
  ];
  var challenge = challengePhrases.some(function(p) {
    return low.indexOf(p) >= 0;
  });
  if (!challenge) {
    var frames = document.querySelectorAll('iframe');
    for (var i = 0; i < frames.length; i++) {
      var f = frames[i];
      var marker = ((f.src || '') + ' ' + (f.title || '') +
        ' ' + (f.id || '') + ' ' + (f.className || ''))
        .toLowerCase();
      if (visible(f) && /(captcha|recaptcha|hcaptcha|turnstile)/.test(marker)) {
        challenge = true;
        break;
      }
    }
  }
  var path = window.location.pathname || '';
  var segments = path.split('/').filter(function(s) {
    return !!s;
  });
  var h1 = document.querySelector('h1');
  var h1Text = h1 ? clean(h1.innerText) : '';
  var result = {
    kind: 'other',
    challenge: challenge,
    title: document.title || '',
    h1: h1Text,
    candidates: [],
    blocks: [],
    pageTitle: '',
    pageArtist: ''
  };
  if (/\/significados\.html$/.test(path)) {
    result.kind = 'index';
  } else if (/\/significado\.html$/.test(path)) {
    result.kind = 'meaning';
  } else if (segments.length === 1) {
    result.kind = 'artist';
    result.pageArtist = h1Text;
  } else if (segments.length === 2) {
    result.kind = 'song';
    result.pageTitle = h1Text;
  }
  var identity = null;
  var titleMatch = (document.title || '').match(
    /Significado de la canción\s+(.+)\s+\(([^()]+)\)\s*(?:-|$)/i
  );
  if (titleMatch) identity = [titleMatch[1], titleMatch[2]];
  if (!identity) {
    var meta = document.querySelector(
      'meta[name="description"], meta[property="og:description"]'
    );
    var desc = meta ? (meta.getAttribute('content') || '') : '';
    var descMatch = desc.match(
      /^(.+?)\s+es una canción de\s+(.+?)(?:,\s*artista\b|\.|$)/i
    );
    if (descMatch) identity = [descMatch[1], descMatch[2]];
  }
  if (!identity && result.kind === 'song') {
    var songTitleMatch = (document.title || '').match(
      /^(.+?)\s+-\s+(.+?)\s+-\s+LETRAS\.COM/i
    );
    if (songTitleMatch) {
      identity = [songTitleMatch[1], songTitleMatch[2]];
    }
  }
  if (identity) {
    result.pageTitle = clean(identity[0]);
    result.pageArtist = clean(identity[1]);
  }
  var anchors = document.querySelectorAll('a[href]');
  for (var a = 0; a < anchors.length &&
      result.candidates.length < 800; a++) {
    var href = anchors[a].href || '';
    var anchorPath = '';
    try {
      anchorPath = new URL(href).pathname || '';
    } catch (e) {
      continue;
    }
    var anchorSegments = anchorPath.split('/').filter(
      function(s) { return !!s; }
    );
    var useful = false;
    if (result.kind === 'index' || result.kind === 'song' ||
        result.kind === 'meaning' || result.kind === 'other') {
      useful = /\/significado\.html$/.test(anchorPath);
    }
    if (result.kind === 'artist' || result.kind === 'other') {
      useful = useful || (anchorSegments.length === 2 &&
        anchorSegments[0] === segments[0]);
    }
    if (!useful) continue;
    result.candidates.push({
      label: clean(
        anchors[a].innerText || anchors[a].textContent
      ).substring(0, 300),
      url: href
    });
  }
  if (result.kind === 'meaning') {
    var nodes = document.querySelectorAll('h2, h3, p');
    var afterH1 = !h1;
    for (var n = 0; n < nodes.length &&
        result.blocks.length < 100; n++) {
      var el = nodes[n];
      if (!afterH1) {
        if (h1.compareDocumentPosition(el) &
            Node.DOCUMENT_POSITION_FOLLOWING) {
          afterH1 = true;
        } else {
          continue;
        }
      }
      if (el.closest('header, footer, nav, aside')) continue;
      var text = clean(el.innerText || el.textContent);
      if (!text) continue;
      result.blocks.push({
        tag: el.tagName.toLowerCase(),
        text: text.substring(0, 4000)
      });
    }
  }
  return JSON.stringify(result);
})()
"""
