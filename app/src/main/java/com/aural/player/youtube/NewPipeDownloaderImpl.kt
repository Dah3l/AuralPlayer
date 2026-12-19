// Downloader de NewPipe con OkHttp compartido: pool y
// keep-alive entre peticiones del extractor, gzip cuando
// NewPipe no pone su propio Accept-Encoding, cancelación
// real de lo especulativo y medición sin secretos.
package com.aural.player.youtube

import java.io.IOException
import java.net.InetSocketAddress
import java.net.Socket
import java.util.Collections
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory
import okhttp3.Call
import okhttp3.ConnectionPool
import okhttp3.Dispatcher
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response

/** Prioridad de una resolución dentro del extractor. La
 *  canción tocada manda; la siguiente de Radio/Party está
 *  protegida; lo visible/lejano es especulativo y cede. */
enum class NewPipeRequestPriority {
    URGENT,
    SESSION_NEXT,
    SPECULATIVE,
    OTHER
}

/** Medición de una petición del extractor. Solo método,
 *  host y ruta: nunca query, cookies, visitorData ni URL
 *  firmada. [responseBytes] es el cuerpo ya descomprimido
 *  que recibe NewPipe, no una promesa de bytes de red. */
data class NewPipeRequestMetric(
    val method: String,
    val host: String,
    val path: String,
    val status: Int,
    val durationMs: Long,
    val responseBytes: Long,
    val priority: NewPipeRequestPriority,
    val atElapsedMs: Long
)

/**
 * Puerta común de las peticiones NewPipe.
 *
 * No cambia la identidad: cada petición conserva método,
 * URL, cuerpo y cabeceras que puso el extractor. Solo se
 * añade el User-Agent por defecto histórico si NewPipe no
 * puso ninguno. El contexto por hilo permite cancelar de
 * verdad (OkHttp Call.cancel) el prefetch especulativo
 * cuando el usuario toca otra canción, sin tocar la
 * siguiente necesaria de una sesión.
 */
object NewPipeHttpGate {

    internal class RequestContext(
        @Volatile var priority: NewPipeRequestPriority,
        val videoId: String?
    ) {
        val cancelled = AtomicBoolean(false)
    }

    private data class ActiveCall(
        val call: Call,
        val context: RequestContext?
    )

    /** Cliente propio del extractor: no comparte pool con
     *  los rangos googlevideo, para no alterar el twin
     *  request ni la ventana paralela de reproducción. */
    val client: OkHttpClient = OkHttpClient.Builder()
        .dispatcher(
            Dispatcher().apply {
                maxRequests = 16
                maxRequestsPerHost = 8
            }
        )
        .connectionPool(ConnectionPool(6, 5, TimeUnit.MINUTES))
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .followRedirects(true)
        .followSslRedirects(true)
        .build()

    private val threadContext = ThreadLocal<RequestContext?>()
    private val activeCalls: MutableSet<ActiveCall> =
        Collections.newSetFromMap(ConcurrentHashMap<ActiveCall, Boolean>())
    private val metrics = ArrayDeque<NewPipeRequestMetric>()

    @Volatile
    private var backoffUntilElapsedMs: Long = 0L

    @Volatile
    private var lastBackoffReason: String? = null

    @Volatile
    private var warmSummary: String? = null

    internal fun currentContext(): RequestContext? = threadContext.get()

    /** Ejecuta [block] con prioridad de resolución. Si es
     *  urgente, cancela primero lo especulativo de otras
     *  canciones; si es la misma, lo promueve y el
     *  single-flight del resolver reutiliza su resultado. */
    fun <T> withPriority(
        priority: NewPipeRequestPriority,
        videoId: String?,
        block: () -> T
    ): T {
        if (priority == NewPipeRequestPriority.SPECULATIVE &&
            speculativeBackoffRemainingMs() > 0L
        ) {
            throw IOException(
                "Prefetch en pausa por backoff del extractor"
            )
        }
        if (priority == NewPipeRequestPriority.URGENT) {
            promote(videoId)
            cancelSpeculativeExcept(videoId)
        }
        val previous = threadContext.get()
        val context = RequestContext(priority, videoId)
        threadContext.set(context)
        try {
            return block()
        } finally {
            if (previous == null) {
                threadContext.remove()
            } else {
                threadContext.set(previous)
            }
        }
    }

    /** Promueve a urgente lo que ya resolvía esa canción. */
    fun promote(videoId: String?) {
        if (videoId.isNullOrBlank()) return
        activeCalls.forEach { active ->
            if (active.context?.videoId == videoId) {
                active.context.priority =
                    NewPipeRequestPriority.URGENT
                active.context.cancelled.set(false)
            }
        }
    }

    /** Cancela llamadas especulativas de otras canciones.
     *  La siguiente de Radio/Party nunca entra aquí. */
    fun cancelSpeculativeExcept(videoId: String?): Int {
        var cancelled = 0
        activeCalls.forEach { active ->
            val context = active.context ?: return@forEach
            if (context.priority ==
                NewPipeRequestPriority.SPECULATIVE &&
                context.videoId != videoId
            ) {
                context.cancelled.set(true)
                active.call.cancel()
                cancelled++
            }
        }
        return cancelled
    }

    internal fun register(call: Call, context: RequestContext?) {
        activeCalls += ActiveCall(call, context)
    }

    internal fun unregister(call: Call) {
        activeCalls.removeAll { it.call === call }
    }

    internal fun record(metric: NewPipeRequestMetric) {
        synchronized(metrics) {
            metrics.addLast(metric)
            while (metrics.size > 80) metrics.removeFirst()
        }
    }

    fun metricsSince(startElapsedMs: Long): List<NewPipeRequestMetric> =
        synchronized(metrics) {
            metrics.filter { it.atElapsedMs >= startElapsedMs }
        }

    /** 403/429 del extractor: pausa solo lo especulativo.
     *  Inicializar una vez no cambia IP ni sesión; si
     *  YouTube bloquea la conexión, martillar con prefetch
     *  solo empeora el bloqueo. Lo tocado sigue intentando
     *  una vez y la siguiente de sesión queda protegida. */
    internal fun noteHttpStatus(status: Int, retryAfterSec: Long?) {
        if (status != 403 && status != 429) return
        val waitMs = when {
            retryAfterSec != null && retryAfterSec > 0L ->
                (retryAfterSec * 1_000L).coerceIn(15_000L, 10 * 60_000L)
            status == 429 -> 2 * 60_000L
            else -> 90_000L
        }
        val until = android.os.SystemClock.elapsedRealtime() + waitMs
        if (until > backoffUntilElapsedMs) {
            backoffUntilElapsedMs = until
            lastBackoffReason = "HTTP $status"
        }
    }

    fun speculativeBackoffRemainingMs(): Long =
        (backoffUntilElapsedMs -
            android.os.SystemClock.elapsedRealtime())
            .coerceAtLeast(0L)

    /** Al cambiar de red, las conexiones viejas salen del
     *  pool. Las activas no se cortan desde aquí. */
    fun evictConnections() {
        runCatching { client.connectionPool.evictAll() }
    }

    /**
     * Calienta DNS/TCP/TLS sin pedir ninguna canción ni
     * página. No promete reutilizar ese socket en OkHttp:
     * solo deja resuelto el camino de red antes del primer
     * toque. Quien llama decide si la red/ahorro lo permite.
     */
    fun warmConnection() {
        val started = android.os.SystemClock.elapsedRealtime()
        var socket: Socket? = null
        try {
            val plain = Socket()
            socket = plain
            plain.connect(
                InetSocketAddress("www.youtube.com", 443),
                3_000
            )
            plain.soTimeout = 3_000
            val ssl = (SSLSocketFactory.getDefault() as SSLSocketFactory)
                .createSocket(
                    plain,
                    "www.youtube.com",
                    443,
                    true
                ) as SSLSocket
            socket = ssl
            ssl.soTimeout = 3_000
            ssl.startHandshake()
            warmSummary = "conexión calentada en " +
                "${android.os.SystemClock.elapsedRealtime() - started} ms"
        } catch (e: Exception) {
            warmSummary = "calentado no disponible: " +
                (e.message ?: e.javaClass.simpleName)
        } finally {
            runCatching { socket?.close() }
        }
    }

    /** Diagnóstico alcanzable desde Ajustes, sin secretos. */
    fun diagnosticSummary(): String {
        val recent = synchronized(metrics) { metrics.takeLast(12) }
        return buildString {
            warmSummary?.let {
                appendLine("NewPipe: $it")
            }
            val backoff = speculativeBackoffRemainingMs()
            if (backoff > 0L) {
                appendLine(
                    "Prefetch en backoff ${backoff / 1_000L} s" +
                        (lastBackoffReason?.let { " ($it)" } ?: "")
                )
            }
            if (recent.isEmpty()) {
                appendLine("Sin peticiones del extractor medidas todavía.")
            } else {
                appendLine("Últimas peticiones del extractor:")
                recent.forEach { metric ->
                    appendLine(
                        "${metric.method} ${metric.host}${metric.path} · " +
                            "HTTP ${metric.status} · ${metric.durationMs} ms · " +
                            "${metric.responseBytes} B cuerpo · " +
                            metric.priority.name.lowercase()
                    )
                }
            }
        }.trim()
    }
}

/**
 * Downloader OkHttp de NewPipe. Conserva exactas las
 * cabeceras/identidad que el extractor pone por cliente;
 * no fuerza disfraz de navegador encima de un cuerpo que
 * declara otra app.
 */
class NewPipeDownloaderImpl : Downloader() {

    override fun execute(request: Request): Response {
        val context = NewPipeHttpGate.currentContext()
        if (context?.cancelled?.get() == true) {
            throw IOException("Petición especulativa cancelada")
        }
        val started = android.os.SystemClock.elapsedRealtime()
        val method = request.httpMethod().uppercase()
        val requestUrl = request.url()
        val parsedUrl = try {
            requestUrl.toHttpUrl()
        } catch (e: Exception) {
            throw IOException("URL del extractor no válida", e)
        }
        val builder = okhttp3.Request.Builder().url(parsedUrl)
        val data = request.dataToSend()
        val bodyCarriesContentType = data != null ||
            method == "POST" || method == "PUT" || method == "PATCH"
        var hasUserAgent = false
        var contentType: String? = null
        for ((key, values) in request.headers()) {
            if (key.equals("User-Agent", ignoreCase = true)) {
                hasUserAgent = true
            }
            if (key.equals("Content-Type", ignoreCase = true)) {
                contentType = values.firstOrNull()
            }
            // OkHttp pone Host/Content-Length/Connection por
            // su cuenta; repetirlos puede fracturar la
            // petición. El resto viaja tal cual, incluidos
            // valores repetidos como Cookie.
            if (key.equals("Host", ignoreCase = true) ||
                key.equals("Content-Length", ignoreCase = true) ||
                key.equals("Connection", ignoreCase = true) ||
                // Con cuerpo, el Content-Type viaja en el
                // RequestBody: repetirlo como cabecera suelta
                // puede duplicarlo o contradecirlo.
                (bodyCarriesContentType &&
                    key.equals("Content-Type", ignoreCase = true))
            ) {
                continue
            }
            for (value in values) {
                builder.addHeader(key, value)
            }
        }
        if (!hasUserAgent) {
            builder.addHeader(
                "User-Agent",
                "Mozilla/5.0 (Linux; Android 10; K) " +
                    "AppleWebKit/537.36 (KHTML, like Gecko) " +
                    "Chrome/120.0.0.0 Mobile Safari/537.36"
            )
        }
        val body = data?.toRequestBody(
            contentType?.toMediaTypeOrNull()
        )
        when {
            method == "GET" && body == null -> builder.get()
            method == "HEAD" && body == null -> builder.head()
            body != null -> builder.method(method, body)
            method == "POST" || method == "PUT" || method == "PATCH" ->
                builder.method(
                    method,
                    ByteArray(0).toRequestBody(
                        contentType?.toMediaTypeOrNull()
                    )
                )
            else -> builder.method(method, null)
        }
        val call = NewPipeHttpGate.client.newCall(builder.build())
        NewPipeHttpGate.register(call, context)
        try {
            return call.execute().use { response ->
                val responseBody = response.body
                val bytes = responseBody?.bytes() ?: ByteArray(0)
                val charset = responseBody?.contentType()?.charset()
                    ?: Charsets.UTF_8
                val text = String(bytes, charset)
                val retryAfterSec = response.header("Retry-After")
                    ?.trim()
                    ?.toLongOrNull()
                NewPipeHttpGate.noteHttpStatus(
                    response.code,
                    retryAfterSec
                )
                NewPipeHttpGate.record(
                    NewPipeRequestMetric(
                        method = method,
                        host = parsedUrl.host,
                        path = parsedUrl.encodedPath.ifBlank { "/" },
                        status = response.code,
                        durationMs = android.os.SystemClock
                            .elapsedRealtime() - started,
                        responseBytes = bytes.size.toLong(),
                        priority = context?.priority
                            ?: NewPipeRequestPriority.OTHER,
                        atElapsedMs = started
                    )
                )
                Response(
                    response.code,
                    response.message,
                    response.headers.toMultimap(),
                    text,
                    response.request.url.toString()
                )
            }
        } catch (e: IOException) {
            NewPipeHttpGate.record(
                NewPipeRequestMetric(
                    method = method,
                    host = parsedUrl.host,
                    path = parsedUrl.encodedPath.ifBlank { "/" },
                    status = 0,
                    durationMs = android.os.SystemClock
                        .elapsedRealtime() - started,
                    responseBytes = 0L,
                    priority = context?.priority
                        ?: NewPipeRequestPriority.OTHER,
                    atElapsedMs = started
                )
            )
            if (call.isCanceled() ||
                context?.cancelled?.get() == true
            ) {
                throw IOException(
                    "Petición especulativa cancelada",
                    e
                )
            }
            // Sin URL en el mensaje: puede llevar parámetros
            // sensibles y el diagnóstico no los necesita.
            throw IOException(
                "Error en petición del extractor a " +
                    "${parsedUrl.host}${parsedUrl.encodedPath}: " +
                    (e.message ?: e.javaClass.simpleName),
                e
            )
        } finally {
            NewPipeHttpGate.unregister(call)
        }
    }

    companion object {
        /** Una sola instancia para todo el proceso. */
        val shared: NewPipeDownloaderImpl = NewPipeDownloaderImpl()
    }
}
