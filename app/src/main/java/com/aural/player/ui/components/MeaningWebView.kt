// Superficie visible de Letras.com para el significado.
//
// OkHttp quedó rechazado por Akamai en el teléfono de
// Dahel (HTTP 403 en el índice) aunque su navegador entra
// con y sin VPN. Por eso, sin caché, la página real de
// Letras.com se muestra dentro de la zona de la letra:
// nada oculto, nada de simular toques ni resolver
// captchas. Si el DOM confirma artista+título, el texto
// pasa al panel nativo y se cachea; si hay desafío o la
// extracción falla, la página queda visible como respaldo.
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aural.player.data.MeaningClient
import com.aural.player.data.MeaningContent
import com.aural.player.data.MeaningWebBlock
import com.aural.player.data.MeaningWebCandidate
import com.aural.player.data.MeaningWebPlan
import com.aural.player.shared.AuralLoadingIndicator
import java.io.ByteArrayInputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject

private enum class MeaningWebPhase {
    LOADING_INDEX,
    LOADING_MEANING,
    EXTRACTING,
    CHALLENGE,
    NOT_FOUND,
    AMBIGUOUS,
    FAILED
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
        mutableStateOf(MeaningWebPhase.LOADING_INDEX)
    }
    var status by remember(plan) {
        mutableStateOf(
            "Abriendo el índice de significados de " +
                "${plan.artist} en Letras.com…"
        )
    }
    var progress by remember(plan) { mutableIntStateOf(0) }
    var currentUrl by remember(plan) {
        mutableStateOf(plan.indexUrl)
    }
    var loadFailed by remember(plan) { mutableStateOf(false) }
    var renderGone by remember(plan) { mutableStateOf(false) }
    var recreateKey by remember(plan) { mutableIntStateOf(0) }
    var extractionGeneration by remember(plan) {
        mutableIntStateOf(0)
    }
    var webView by remember(plan, recreateKey) {
        mutableStateOf<WebView?>(null)
    }
    val busy = phase == MeaningWebPhase.LOADING_INDEX ||
        phase == MeaningWebPhase.LOADING_MEANING ||
        phase == MeaningWebPhase.EXTRACTING

    LaunchedEffect(busy) {
        latestOnLoadingChanged(busy)
    }
    DisposableEffect(plan) {
        onDispose {
            extractionGeneration++
            latestOnLoadingChanged(false)
        }
    }

    fun setPhase(next: MeaningWebPhase, message: String) {
        phase = next
        status = message
    }

    fun extract(view: WebView, attempt: Int = 0) {
        val url = view.url ?: currentUrl
        if (!MeaningClient.isLetrasWebUrl(url)) {
            setPhase(
                MeaningWebPhase.FAILED,
                "La página salió de Letras.com y Aural " +
                    "no extrae texto fuera de la fuente."
            )
            return
        }
        val generation = ++extractionGeneration
        setPhase(
            MeaningWebPhase.EXTRACTING,
            "Leyendo la página visible de Letras.com…"
        )
        view.evaluateJavascript(MEANING_DOM_SCRIPT) { raw ->
            if (generation != extractionGeneration) {
                return@evaluateJavascript
            }
            val payload = decodeJavascriptJson(raw)
            if (payload == null) {
                if (attempt == 0) {
                    scope.launch {
                        delay(1_400L)
                        if (generation ==
                            extractionGeneration &&
                            webView === view
                        ) {
                            extract(view, attempt = 1)
                        }
                    }
                } else {
                    setPhase(
                        MeaningWebPhase.FAILED,
                        "No se pudo leer el texto de la " +
                            "página. Queda visible como " +
                            "respaldo; puedes reintentar la " +
                            "extracción o abrirla fuera."
                    )
                }
                return@evaluateJavascript
            }
            if (payload.optBoolean("challenge")) {
                setPhase(
                    MeaningWebPhase.CHALLENGE,
                    "Letras.com pidió una verificación. " +
                        "Resuélvela en la página visible y " +
                        "toca «Reintentar extracción». Aural " +
                        "no simula toques ni la resuelve."
                )
                return@evaluateJavascript
            }
            when (payload.optString("kind")) {
                "index" -> {
                    val array = payload.optJSONArray(
                        "candidates"
                    )
                    val candidates = buildList {
                        if (array != null) {
                            for (i in 0 until array.length()) {
                                val item = array.optJSONObject(i)
                                    ?: continue
                                add(
                                    MeaningWebCandidate(
                                        label = item.optString(
                                            "label"
                                        ),
                                        url = item.optString("url")
                                    )
                                )
                            }
                        }
                    }
                    val exact = MeaningClient
                        .filterWebCandidates(plan, candidates)
                    when {
                        exact.size == 1 -> {
                            currentUrl = exact.first()
                            loadFailed = false
                            setPhase(
                                MeaningWebPhase.LOADING_MEANING,
                                "Encontrado el enlace exacto de " +
                                    "«${plan.title}». Abriendo " +
                                    "su significado…"
                            )
                            view.loadUrl(exact.first())
                        }
                        exact.isEmpty() -> {
                            // Índice cargado y sin enlace
                            // exacto: negativo confirmado,
                            // cacheado 24 h. La página queda
                            // visible por si el usuario quiere
                            // mirarla o abrirla fuera.
                            scope.launch(Dispatchers.IO) {
                                MeaningClient.rememberWebNotFound(
                                    context,
                                    plan.artist,
                                    plan.title
                                )
                            }
                            setPhase(
                                MeaningWebPhase.NOT_FOUND,
                                "En el índice de ${plan.artist} " +
                                    "no aparece un significado " +
                                    "exacto para «${plan.title}». " +
                                    "La página queda visible."
                            )
                        }
                        else -> setPhase(
                            MeaningWebPhase.AMBIGUOUS,
                            "Hay más de un significado posible " +
                                "para «${plan.title}» y Aural " +
                                "no va a adivinar. La página " +
                                "queda visible."
                        )
                    }
                }
                "meaning" -> {
                    val array = payload.optJSONArray("blocks")
                    val blocks = buildList {
                        if (array != null) {
                            for (i in 0 until array.length()) {
                                val item = array.optJSONObject(i)
                                    ?: continue
                                add(
                                    MeaningWebBlock(
                                        tag = item.optString("tag"),
                                        text = item.optString("text")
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
                        if (content != null) {
                            latestOnLoadingChanged(false)
                            latestOnFound(content)
                        } else if (attempt == 0) {
                            delay(1_400L)
                            if (generation ==
                                extractionGeneration &&
                                webView === view
                            ) {
                                extract(view, attempt = 1)
                            }
                        } else {
                            setPhase(
                                MeaningWebPhase.FAILED,
                                "La página no confirmó con " +
                                    "seguridad que sea el " +
                                    "significado de " +
                                    "${plan.artist} — " +
                                    "${plan.title}, o su texto " +
                                    "aún no cargó. Queda visible " +
                                    "como respaldo."
                            )
                        }
                    }
                }
                else -> {
                    if (attempt == 0) {
                        scope.launch {
                            delay(1_400L)
                            if (generation ==
                                extractionGeneration &&
                                webView === view
                            ) {
                                extract(view, attempt = 1)
                            }
                        }
                    } else {
                        setPhase(
                            MeaningWebPhase.FAILED,
                            "Esta página de Letras.com no es " +
                                "el índice ni el significado " +
                                "buscado. Queda visible como " +
                                "respaldo."
                        )
                    }
                }
            }
        }
    }

    fun retryExtraction() {
        val view = webView
        if (renderGone || view == null) {
            renderGone = false
            loadFailed = false
            currentUrl = plan.indexUrl
            setPhase(
                MeaningWebPhase.LOADING_INDEX,
                "Abriendo otra vez Letras.com…"
            )
            recreateKey++
            return
        }
        if (loadFailed) {
            loadFailed = false
            setPhase(
                if (currentUrl == plan.indexUrl) {
                    MeaningWebPhase.LOADING_INDEX
                } else {
                    MeaningWebPhase.LOADING_MEANING
                },
                "Reintentando cargar Letras.com…"
            )
            view.loadUrl(currentUrl)
            return
        }
        extract(view)
    }

    fun openExternal() {
        val target = currentUrl.takeIf {
            MeaningClient.isLetrasWebUrl(it)
        } ?: plan.indexUrl
        try {
            context.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(target))
            )
        } catch (e: Exception) {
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
            if (renderGone) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "La página de Letras.com se " +
                            "cerró por un fallo del visor. " +
                            "La reproducción sigue igual.",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                }
            } else {
                key(recreateKey) {
                AndroidView(
                    factory = { factoryContext ->
                        createMeaningWebView(
                            context = factoryContext,
                            plan = plan,
                            onPageStarted = { url ->
                                currentUrl = url
                                loadFailed = false
                                progress = 0
                                if (url.contains(
                                        "/significados.html"
                                    )
                                ) {
                                    setPhase(
                                        MeaningWebPhase
                                            .LOADING_INDEX,
                                        "Cargando el índice de " +
                                            "Letras.com…"
                                    )
                                } else {
                                    setPhase(
                                        MeaningWebPhase
                                            .LOADING_MEANING,
                                        "Cargando el significado " +
                                            "en Letras.com…"
                                    )
                                }
                            },
                            onPageFinished = { view, url ->
                                currentUrl = url
                                progress = 100
                                if (!loadFailed) {
                                    extract(view)
                                }
                            },
                            onProgress = { value ->
                                progress = value
                            },
                            onMainFrameError = { message ->
                                loadFailed = true
                                setPhase(
                                    MeaningWebPhase.FAILED,
                                    message
                                )
                            },
                            onRenderGone = {
                                renderGone = true
                                loadFailed = true
                                setPhase(
                                    MeaningWebPhase.FAILED,
                                    "La página de Letras.com " +
                                        "se cerró por un fallo " +
                                        "del visor."
                                )
                            }
                        ).also { created ->
                            webView = created
                            created.loadUrl(plan.indexUrl)
                        }
                    },
                    update = { view ->
                        if (webView !== view) webView = view
                    },
                    onRelease = { view ->
                        extractionGeneration++
                        if (webView === view) webView = null
                        destroyMeaningWebView(view)
                    },
                    modifier = Modifier.fillMaxSize()
                )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = { retryExtraction() },
                enabled = !busy || phase ==
                    MeaningWebPhase.CHALLENGE,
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
                    text = "Reintentar extracción",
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
        Spacer(Modifier.height(2.dp))
    }

}

@SuppressLint("SetJavaScriptEnabled")
private fun createMeaningWebView(
    context: android.content.Context,
    plan: MeaningWebPlan,
    onPageStarted: (String) -> Unit,
    onPageFinished: (WebView, String) -> Unit,
    onProgress: (Int) -> Unit,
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
                // No se declara fallo todavía: Akamai puede
                // servir el desafío visible con 403 y el
                // usuario debe poder resolverlo. La
                // extracción decide al terminar la página.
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

// Lectura mínima del DOM visible. No hace clics, no
// rellena nada y no resuelve desafíos: solo devuelve
// enlaces del índice o bloques de texto para que Kotlin
// verifique identidad antes de cachear.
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
  var h1 = document.querySelector('h1');
  var result = {
    kind: 'other',
    challenge: challenge,
    title: document.title || '',
    h1: h1 ? clean(h1.innerText) : '',
    candidates: [],
    blocks: [],
    pageTitle: '',
    pageArtist: ''
  };
  if (/\/significados\.html$/.test(path)) {
    result.kind = 'index';
    var anchors = document.querySelectorAll('a[href]');
    for (var a = 0; a < anchors.length && result.candidates.length < 300; a++) {
      var href = anchors[a].href || '';
      if (/\/significado\.html($|\?)/.test(href)) {
        result.candidates.push({
          label: clean(anchors[a].innerText || anchors[a].textContent),
          url: href
        });
      }
    }
    return JSON.stringify(result);
  }
  if (/\/significado\.html$/.test(path)) {
    result.kind = 'meaning';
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
    if (identity) {
      result.pageTitle = clean(identity[0]);
      result.pageArtist = clean(identity[1]);
    }
    var nodes = document.querySelectorAll('h2, h3, p');
    var afterH1 = !h1;
    for (var n = 0; n < nodes.length && result.blocks.length < 100; n++) {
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
    return JSON.stringify(result);
  }
  return JSON.stringify(result);
})()
"""
