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
import java.util.concurrent.Semaphore
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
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
    INTERACTIVE,
    QUEUE_NEXT,
    SPECULATIVE,
    BACKGROUND,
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
    val atElapsedMs: Long,
    val videoId: String? = null,
    val clientLabel: String = "extractor",
    val errorClass: String? = null,
    val wireBytes: Long? = null,
    val contentEncoding: String? = null,
    val permitWaitMs: Long = 0L,
    val operationLabel: String? = null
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
        val videoId: String?,
        val generation: Long = 0L,
        val operationId: Long = 0L,
        val operationLabel: String? = null,
        val deadlineElapsedMs: Long = 0L
    ) {
        val cancelled = AtomicBoolean(false)
        val countedUrgent = AtomicBoolean(false)
        val urgentYieldDone = AtomicBoolean(false)
        @Volatile var permitWaitMs: Long = 0L
        @Volatile var requestCount: Int = 0
        @Volatile var fallbackCount: Int = 0
        @Volatile var networkBytes: Long = 0L

        fun expired(): Boolean = deadlineElapsedMs > 0L &&
            android.os.SystemClock.elapsedRealtime() >
            deadlineElapsedMs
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
    private val activeContexts: MutableSet<RequestContext> =
        Collections.newSetFromMap(
            ConcurrentHashMap<RequestContext, Boolean>()
        )
    private val urgentInFlight = AtomicInteger(0)
    private val protectedInFlight = AtomicInteger(0)
    private val interactiveInFlight = AtomicInteger(0)
    private val interactiveGeneration =
        java.util.concurrent.atomic.AtomicLong(0L)
    private val operationSequence =
        java.util.concurrent.atomic.AtomicLong(0L)

    /** Una sola extracción especulativa/de cola a la vez:
     *  tres visibles en paralelo multiplicaban el coste
     *  completo de NewPipe y competían con la tocada. */
    private val speculativePermit = Semaphore(1, true)
    private val queueNextWaiting = AtomicInteger(0)

    /** Carriles del feed: lo que el usuario está mirando
     *  puede pedir 2 a la vez (ahorro manda: velocidad
     *  por prioridad/caché/cancelar lo viejo, no por
     *  más peticiones paralelas); el fondo/default no
     *  visible solo 1 y nunca bloquea lo interactivo.
     *  La descarga de audio conserva su extracción en
     *  serie aparte (speculativePermit con videoId), sin
     *  pasar por aquí. */
    private val interactiveRequestPermit = Semaphore(2, true)
    private val backgroundRequestPermit = Semaphore(1, true)

    fun urgentInFlightCount(): Int = urgentInFlight.get()

    fun interactiveInFlightCount(): Int =
        interactiveInFlight.get()

    fun currentInteractiveGeneration(): Long =
        interactiveGeneration.get()

    /** Intención interactiva nueva (escribir, entrar a una
     *  pestaña/default visible, Descargas, «Cargar más»):
     *  cancela prefetch especulativo/queue-next y las
     *  operaciones interactivas de generaciones viejas.
     *  Nunca toca urgente ni la siguiente protegida de
     *  Radio/Party. Devuelve la generación vigente. */
    fun beginInteractiveIntent(): Long {
        val generation =
            interactiveGeneration.incrementAndGet()
        FeedDiagnostic.noteSpeculativeCancelled(
            cancelSpeculativeExcept(null)
        )
        cancelInteractiveBefore(generation)
        return generation
    }

    /** Misma intención sin avanzar generación: entrar a
     *  otra sección de la misma consulta no cancela la
     *  sección que ya se está pidiendo. */
    fun noteInteractiveIntent() {
        FeedDiagnostic.noteSpeculativeCancelled(
            cancelSpeculativeExcept(null)
        )
    }

    fun cancelInteractiveBefore(generation: Long): Int {
        var cancelled = 0
        activeContexts.forEach { context ->
            if (context.priority ==
                    NewPipeRequestPriority.INTERACTIVE &&
                context.generation in 1 until generation
            ) {
                if (!context.cancelled.getAndSet(true)) {
                    cancelled++
                }
            }
        }
        activeCalls.forEach { active ->
            val context = active.context ?: return@forEach
            if (context.priority ==
                    NewPipeRequestPriority.INTERACTIVE &&
                context.generation in 1 until generation
            ) {
                context.cancelled.set(true)
                active.call.cancel()
            }
        }
        return cancelled
    }

    fun cancelOperation(operationId: Long): Int {
        if (operationId <= 0L) return 0
        var cancelled = 0
        activeContexts.forEach { context ->
            if (context.operationId == operationId &&
                context.priority !=
                    NewPipeRequestPriority.URGENT &&
                context.priority !=
                    NewPipeRequestPriority.SESSION_NEXT
            ) {
                if (!context.cancelled.getAndSet(true)) {
                    cancelled++
                }
            }
        }
        activeCalls.forEach { active ->
            val context = active.context ?: return@forEach
            if (context.operationId == operationId &&
                context.priority !=
                    NewPipeRequestPriority.URGENT &&
                context.priority !=
                    NewPipeRequestPriority.SESSION_NEXT
            ) {
                context.cancelled.set(true)
                active.call.cancel()
            }
        }
        return cancelled
    }

    fun nextOperationId(): Long =
        operationSequence.incrementAndGet()

    /** Intención urgente registrada antes de caché/candado:
     *  ningún speculative nuevo nace mientras la tocada
     *  espera su turno. */
    fun beginUrgentIntent(videoId: String) {
        urgentInFlight.incrementAndGet()
        promote(videoId)
        cancelSpeculativeExcept(videoId)
    }

    fun endUrgentIntent() {
        urgentInFlight.decrementAndGet()
    }

    fun promoteToSessionNext(videoId: String) {
        activeContexts.forEach { context ->
            if (context.videoId == videoId &&
                (context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT)
            ) {
                context.priority =
                    NewPipeRequestPriority.SESSION_NEXT
                context.cancelled.set(false)
            }
        }
    }

    fun cancelContextsForVideo(videoId: String) {
        activeContexts.forEach { context ->
            if (context.videoId == videoId &&
                (context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT)
            ) {
                context.cancelled.set(true)
            }
        }
        activeCalls.forEach { active ->
            if (active.context?.videoId == videoId &&
                (active.context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    active.context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT)
            ) {
                active.context.cancelled.set(true)
                active.call.cancel()
            }
        }
    }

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
        generation: Long = 0L,
        operationId: Long = 0L,
        operationLabel: String? = null,
        deadlineElapsedMs: Long = 0L,
        block: () -> T
    ): T {
        if (priority == NewPipeRequestPriority.INTERACTIVE &&
            generation in 1 until interactiveGeneration.get()
        ) {
            throw IOException("Consulta interactiva reemplazada")
        }
        if ((priority == NewPipeRequestPriority.SPECULATIVE ||
                priority == NewPipeRequestPriority.QUEUE_NEXT) &&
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
        if (priority == NewPipeRequestPriority.SESSION_NEXT) {
            protectedInFlight.incrementAndGet()
        }
        if (priority == NewPipeRequestPriority.OTHER &&
            !videoId.isNullOrBlank()
        ) {
            // Descarga pedida por el usuario: lo especulativo
            // de otras canciones cede; la extracción comparte
            // el permiso en serie con el prefetch.
            cancelSpeculativeExcept(videoId)
        }
        val previous = threadContext.get()
        val context = RequestContext(
            priority, videoId, generation, operationId,
            operationLabel, deadlineElapsedMs
        )
        threadContext.set(context)
        activeContexts += context
        if (priority == NewPipeRequestPriority.INTERACTIVE) {
            interactiveInFlight.incrementAndGet()
        }
        var speculativeAcquired = false
        var queueNextCounted = false
        try {
            if (priority == NewPipeRequestPriority.SPECULATIVE ||
                priority == NewPipeRequestPriority.QUEUE_NEXT ||
                (priority == NewPipeRequestPriority.OTHER &&
                    !videoId.isNullOrBlank())
            ) {
                // En cola sin nacer mientras resuelve la
                // tocada. Si esta misma canción fue promovida
                // a urgente, sigue sin pedir permiso
                // especulativo: es la resolución que manda.
                if (priority == NewPipeRequestPriority.QUEUE_NEXT) {
                    queueNextWaiting.incrementAndGet()
                    queueNextCounted = true
                }
                // No nace prefetch visible mientras el
                // usuario espera una búsqueda/default. La
                // siguiente de cola cede un tramo acotado y
                // luego sigue: proteger el feed no debe
                // dejar la reproducción sin siguiente.
                val interactiveWaitDeadline =
                    android.os.SystemClock.elapsedRealtime() +
                        4_000L
                while (context.priority !=
                    NewPipeRequestPriority.URGENT &&
                    context.priority !=
                    NewPipeRequestPriority.SESSION_NEXT &&
                    interactiveInFlight.get() > 0 &&
                    android.os.SystemClock.elapsedRealtime() <
                    interactiveWaitDeadline
                ) {
                    if (context.cancelled.get()) {
                        throw IOException(
                            "Petición especulativa cancelada"
                        )
                    }
                    Thread.sleep(80L)
                }
                while (context.priority !=
                    NewPipeRequestPriority.URGENT &&
                    urgentInFlight.get() > 0
                ) {
                    if (context.cancelled.get()) {
                        throw IOException(
                            "Petición especulativa cancelada"
                        )
                    }
                    Thread.sleep(100L)
                }
                if (context.priority !=
                    NewPipeRequestPriority.URGENT
                ) {
                    while (!speculativeAcquired &&
                        context.priority !=
                        NewPipeRequestPriority.URGENT
                    ) {
                        if (context.cancelled.get()) {
                            throw IOException(
                                "Petición especulativa cancelada"
                            )
                        }
                        if (urgentInFlight.get() > 0 ||
                            (priority ==
                                NewPipeRequestPriority.SPECULATIVE &&
                                queueNextWaiting.get() > 0)
                        ) {
                            Thread.sleep(100L)
                            continue
                        }
                        speculativeAcquired =
                            speculativePermit.tryAcquire(
                                100L, TimeUnit.MILLISECONDS
                            )
                    }
                    if (context.cancelled.get()) {
                        throw IOException(
                            "Petición especulativa cancelada"
                        )
                    }
                }
            }
            if ((priority == NewPipeRequestPriority.SPECULATIVE ||
                    priority == NewPipeRequestPriority.QUEUE_NEXT) &&
                context.priority != NewPipeRequestPriority.URGENT &&
                context.priority !=
                NewPipeRequestPriority.SESSION_NEXT &&
                speculativeBackoffRemainingMs() > 0L
            ) {
                throw IOException(
                    "Prefetch en pausa por backoff del extractor"
                )
            }
            return block()
        } finally {
            if (queueNextCounted) queueNextWaiting.decrementAndGet()
            if (speculativeAcquired) speculativePermit.release()
            if (context.countedUrgent.get()) {
                urgentInFlight.decrementAndGet()
            }
            activeContexts -= context
            if (priority == NewPipeRequestPriority.INTERACTIVE) {
                interactiveInFlight.decrementAndGet()
            }
            if (priority == NewPipeRequestPriority.SESSION_NEXT) {
                protectedInFlight.decrementAndGet()
            }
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
        activeContexts.forEach { context ->
            if (context.videoId == videoId &&
                (context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT ||
                    context.priority ==
                    NewPipeRequestPriority.SESSION_NEXT)
            ) {
                if (context.priority !=
                    NewPipeRequestPriority.URGENT &&
                    context.countedUrgent.compareAndSet(false, true)
                ) {
                    urgentInFlight.incrementAndGet()
                }
                context.priority = NewPipeRequestPriority.URGENT
                context.cancelled.set(false)
            }
        }
        activeCalls.forEach { active ->
            if (active.context?.videoId == videoId &&
                (active.context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    active.context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT ||
                    active.context.priority ==
                    NewPipeRequestPriority.SESSION_NEXT)
            ) {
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
        activeContexts.forEach { context ->
            if ((context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT) &&
                context.videoId != videoId
            ) {
                if (!context.cancelled.getAndSet(true)) cancelled++
            }
        }
        activeCalls.forEach { active ->
            val context = active.context ?: return@forEach
            if ((context.priority ==
                    NewPipeRequestPriority.SPECULATIVE ||
                    context.priority ==
                    NewPipeRequestPriority.QUEUE_NEXT) &&
                context.videoId != videoId
            ) {
                context.cancelled.set(true)
                active.call.cancel()
            }
        }
        return cancelled
    }

    /** Cambio de calidad/formato: lo especulativo viejo no
     *  sigue gastando red. La siguiente protegida de
     *  Radio/Party no se toca. */
    fun cancelAllSpeculative(): Int =
        cancelSpeculativeExcept(null)

    /** Carril de una petición suelta del extractor o de
     *  InnerTube. Contexto nulo (hilo hijo que perdió el
     *  ThreadLocal, detalle viejo, etc.) es fondo: máximo
     *  1 y jamás bloquea el carril interactivo. La
     *  descarga de audio (OTHER con videoId) ya lleva su
     *  extracción en serie y no pide carril de feed. */
    internal fun laneFor(
        context: RequestContext?
    ): Semaphore? = when {
        context == null -> backgroundRequestPermit
        context.priority ==
            NewPipeRequestPriority.INTERACTIVE ->
            interactiveRequestPermit
        context.priority ==
            NewPipeRequestPriority.BACKGROUND ->
            backgroundRequestPermit
        context.priority == NewPipeRequestPriority.OTHER &&
            context.videoId.isNullOrBlank() ->
            backgroundRequestPermit
        else -> null
    }

    /** Adquiere el carril con espera cancelable por
     *  generación/contexto. Ante una canción urgente se
     *  cede UNA vez por operación, acotado a 1,2 s: no
     *  3 s repetidos por cada petición de la cadena.
     *  Devuelve ms esperados, o -1 si se canceló/venció. */
    internal fun acquireLanePermit(
        context: RequestContext?
    ): Long {
        val lane = laneFor(context) ?: return 0L
        val started = android.os.SystemClock.elapsedRealtime()
        // Contexto nulo (hilo hijo): fondo sin cesión
        // repetida; la cesión es una vez por operación
        // con contexto, no por petición suelta.
        val yieldOnce = context?.urgentYieldDone
            ?.compareAndSet(false, true) ?: false
        if (yieldOnce && urgentInFlight.get() > 0) {
            val deadline = started + 1_200L
            while (urgentInFlight.get() > 0 &&
                android.os.SystemClock.elapsedRealtime() <
                deadline
            ) {
                if (context?.cancelled?.get() == true ||
                    context?.expired() == true ||
                    isStaleInteractive(context)
                ) {
                    return -1L
                }
                try {
                    Thread.sleep(60L)
                } catch (_: InterruptedException) {
                    Thread.currentThread().interrupt()
                    return -1L
                }
            }
        }
        while (true) {
            if (context?.cancelled?.get() == true ||
                context?.expired() == true ||
                isStaleInteractive(context)
            ) {
                return -1L
            }
            try {
                if (lane.tryAcquire(60L, TimeUnit.MILLISECONDS)) {
                    val waited =
                        android.os.SystemClock.elapsedRealtime() -
                            started
                    if (context != null) {
                        context.permitWaitMs += waited
                    }
                    return waited
                }
            } catch (_: InterruptedException) {
                Thread.currentThread().interrupt()
                return -1L
            }
        }
    }

    private fun isStaleInteractive(
        context: RequestContext?
    ): Boolean = context != null &&
        context.priority ==
            NewPipeRequestPriority.INTERACTIVE &&
        context.generation in
            1 until interactiveGeneration.get()

    internal fun releaseLanePermit(context: RequestContext?) {
        laneFor(context)?.release()
    }

    internal fun contextCancelled(
        context: RequestContext?
    ): Boolean = context?.cancelled?.get() == true ||
        context?.expired() == true ||
        isStaleInteractive(context)

    internal fun noteContextRequest(
        context: RequestContext?,
        fallback: Boolean = false
    ) {
        if (context == null) return
        context.requestCount += 1
        if (fallback) context.fallbackCount += 1
    }

    /** Bytes de red conocidos (Content-Length de red si
     *  consta; si no, cuerpo descomprimido como techo
     *  honesto). Para que el diagnóstico del feed enseñe
     *  gasto, no solo peticiones. */
    internal fun noteContextBytes(
        context: RequestContext?,
        bytes: Long
    ) {
        if (context == null || bytes <= 0L) return
        context.networkBytes += bytes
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

    /** Peticiones atribuidas a esa resolución exacta, no a
     *  todo lo que pasaba en la misma ventana de tiempo. */
    fun metricsFor(
        videoId: String,
        priority: NewPipeRequestPriority,
        startElapsedMs: Long
    ): List<NewPipeRequestMetric> = synchronized(metrics) {
        metrics.filter {
            it.videoId == videoId &&
                (it.priority == priority ||
                    ((priority ==
                        NewPipeRequestPriority.SPECULATIVE ||
                        priority ==
                        NewPipeRequestPriority.QUEUE_NEXT) &&
                        it.priority ==
                        NewPipeRequestPriority.URGENT)) &&
                it.atElapsedMs >= startElapsedMs
        }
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
        val hosts = listOf(
            "www.youtube.com",
            "youtubei.googleapis.com"
        )
        val results = ConcurrentHashMap<String, Boolean>()
        val threads = hosts.map { host ->
            Thread {
                var socket: Socket? = null
                try {
                    val plain = Socket()
                    socket = plain
                    plain.connect(InetSocketAddress(host, 443), 3_000)
                    plain.soTimeout = 3_000
                    val ssl = (SSLSocketFactory.getDefault()
                        as SSLSocketFactory)
                        .createSocket(plain, host, 443, true)
                        as SSLSocket
                    socket = ssl
                    ssl.soTimeout = 3_000
                    ssl.startHandshake()
                    results[host] = true
                } catch (_: Exception) {
                    results[host] = false
                } finally {
                    runCatching { socket?.close() }
                }
            }.apply { isDaemon = true; start() }
        }
        val deadline = started + 3_500L
        threads.forEach { thread ->
            val remaining = deadline -
                android.os.SystemClock.elapsedRealtime()
            if (remaining > 0L) {
                runCatching { thread.join(remaining) }
            }
        }
        val okHosts = hosts.filter { results[it] == true }
        warmSummary = if (okHosts.isEmpty()) {
            "calentado no disponible"
        } else {
            "conexión calentada (${okHosts.joinToString(", ")}) en " +
                "${android.os.SystemClock.elapsedRealtime() - started} ms"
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
                            "${metric.responseBytes} B cuerpo" +
                            (metric.wireBytes?.let { " · $it B Content-Length red" } ?: "") +
                            (metric.contentEncoding?.let { " · $it" } ?: "") +
                            " · ${metric.clientLabel}" +
                            (metric.videoId?.let {
                                " · video ${it.take(6)}…"
                            } ?: "") +
                            (metric.errorClass?.let { " · $it" } ?: "") +
                            " · " + metric.priority.name.lowercase() +
                            (metric.operationLabel?.let {
                                " · $it"
                            } ?: "") +
                            if (metric.permitWaitMs > 0L) {
                                " · espera carril " +
                                    "${metric.permitWaitMs} ms"
                            } else {
                                ""
                            }
                    )
                }
            }
        }.trim()
    }
}

private fun inferredClientLabel(
    host: String,
    path: String
): String = "endpoint " + when {
    host == "music.youtube.com" -> "music"
    host == "youtubei.googleapis.com" &&
        path.contains("/reel/") -> "googleapis/reel"
    host == "youtubei.googleapis.com" &&
        path.endsWith("/player") -> "googleapis/player"
    host == "youtubei.googleapis.com" -> "googleapis"
    host == "www.youtube.com" -> "www"
    else -> "extractor"
}

private fun extractorErrorClass(
    e: IOException,
    cancelled: Boolean
): String = when {
    cancelled -> "cancelled"
    e is java.net.SocketTimeoutException -> "timeout"
    e is java.net.ConnectException ||
        e is java.net.UnknownHostException ||
        e is javax.net.ssl.SSLException -> "connect"
    e.message?.contains("reset", ignoreCase = true) == true ||
        e.message?.contains("broken pipe", ignoreCase = true) == true ->
        "reset"
    else -> e.javaClass.simpleName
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
        val laneWaitMs =
            NewPipeHttpGate.acquireLanePermit(context)
        if (laneWaitMs < 0L) {
            throw IOException("Petición del extractor cancelada")
        }
        val laneAcquired =
            NewPipeHttpGate.laneFor(context) != null
        try {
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
        var clientName: String? = null
        for ((key, values) in request.headers()) {
            if (key.equals("User-Agent", ignoreCase = true)) {
                hasUserAgent = true
            }
            if (key.equals("Content-Type", ignoreCase = true)) {
                contentType = values.firstOrNull()
            }
            if (key.equals(
                    "X-YouTube-Client-Name", ignoreCase = true
                )
            ) {
                clientName = values.firstOrNull()
                    ?.filter { it.isLetterOrDigit() || it == '_' }
                    ?.take(24)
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
        NewPipeHttpGate.noteContextRequest(context)
        try {
            return call.execute().use { response ->
                val responseBody = response.body
                val bytes = responseBody?.bytes() ?: ByteArray(0)
                NewPipeHttpGate.noteContextBytes(
                    context,
                    response.networkResponse
                        ?.header("Content-Length")
                        ?.toLongOrNull()
                        ?: bytes.size.toLong()
                )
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
                            ?: NewPipeRequestPriority.BACKGROUND,
                        atElapsedMs = started,
                        videoId = context?.videoId,
                        clientLabel = clientName?.let {
                            "cliente $it"
                        } ?: inferredClientLabel(
                            parsedUrl.host, parsedUrl.encodedPath
                        ),
                        wireBytes = response.networkResponse
                            ?.header("Content-Length")
                            ?.toLongOrNull(),
                        contentEncoding = response.networkResponse
                            ?.header("Content-Encoding")
                            ?: response.header("Content-Encoding"),
                        permitWaitMs = laneWaitMs,
                        operationLabel = context?.operationLabel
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
        } catch (e: Throwable) {
            // AssertionError/LinkageError de Okio/OkHttp en
            // una petición del extractor es un fallo de red
            // recuperable: se convierte en IOException para
            // que resolver/prefetch/descarga fallen normal
            // sin tumbar el proceso. Otro Error (OOM, etc.)
            // se relanza tal cual.
            if (e !is IOException &&
                e !is AssertionError &&
                e !is LinkageError
            ) {
                throw e
            }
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
                        ?: NewPipeRequestPriority.BACKGROUND,
                    atElapsedMs = started,
                    videoId = context?.videoId,
                    clientLabel = clientName?.let {
                        "cliente $it"
                    } ?: inferredClientLabel(
                        parsedUrl.host, parsedUrl.encodedPath
                    ),
                    errorClass = if (e is IOException) {
                        extractorErrorClass(
                            e,
                            call.isCanceled() ||
                                context?.cancelled?.get() == true
                        )
                    } else {
                        "network-error"
                    },
                    permitWaitMs = laneWaitMs,
                    operationLabel = context?.operationLabel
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
        } finally {
            if (laneAcquired) {
                NewPipeHttpGate.releaseLanePermit(context)
            }
        }
    }

    companion object {
        /** Una sola instancia para todo el proceso. */
        val shared: NewPipeDownloaderImpl = NewPipeDownloaderImpl()
    }
}
