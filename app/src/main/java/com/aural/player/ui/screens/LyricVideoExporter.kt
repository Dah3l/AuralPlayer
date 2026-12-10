// Fase 3 letras palabra por palabra: compartir video del fragmento
// con destello. Render offline determinista fotograma a
// fotograma a 24 fps (720x1280 recomendado para WhatsApp: menos
// fotogramas y más bits por fotograma tras su re-codificación)
// reutilizando el dibujo de glifos de la fase 2,
// codificado con MediaCodec (H.264) + MediaMuxer del sistema y el
// audio del fragmento recortado a AAC. Sin librerías nuevas.
package com.aural.player.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaCodecList
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMuxer
import android.net.Uri
import android.util.Log
import android.os.Build
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLExt
import android.opengl.EGLSurface
import android.opengl.GLES20
import android.opengl.GLUtils
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import android.view.Surface
import com.aural.player.data.LrcLine
import java.io.File
import java.io.FileOutputStream
import java.io.RandomAccessFile
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** Datos del fragmento a generar. Los tiempos de fragmento son de
 *  audio (ya con el offset por canción descontado); el tiempo cero
 *  del video es [fragStartMs] y las palabras se desplazan igual. */
internal class LyricVideoRequest(
    val appContext: Context,
    val audioUri: String,
    val title: String,
    val artist: String,
    val coverBitmap: Bitmap?,
    val lines: List<LrcLine>,
    val startIndex: Int,
    val endIndex: Int,
    val fragStartMs: Long,
    val fragEndMs: Long,
    val offsetMs: Int,
    val sungArgb: Int,
    val dimArgb: Int,
    val primaryArgb: Int,
    val backgroundArgb: Int,
    // Paleta del tema (primary, tertiary, secondary) para el
    // mesh si la portada no da colores, como en el Now Playing.
    val paletteArgb: List<Int> = listOf(primaryArgb),
    val resolution: LyricVideoResolution =
        LyricVideoResolution.HD720,
    // true: al terminar se guarda en la galería en vez de abrir
    // la hoja de compartir (para sacar el archivo y analizarlo).
    val saveToGallery: Boolean = false
)

/** Fotogramas por segundo de la exportación: 24 en todas las
 *  resoluciones. WhatsApp re-codifica a poco más de 1 Mbps;
 *  con menos fotogramas quedan más bits para cada uno y el
 *  destello no pierde fluidez perceptible. Las animaciones se
 *  calculan en milisegundos, así que duran lo mismo. */
internal const val LYRIC_VIDEO_FPS = 24

/** Resoluciones del video de letra. 720x1280 es la opción
 *  WhatsApp (re-codifica a ~720p: darle 1080 solo le da más
 *  que romper) y el defecto; 1080 queda para HD/otros usos y
 *  540 para ahorrar datos. Bitrate de origen alto y limpio
 *  para que la compresión parta de una fuente sin artefactos,
 *  capado en [effectiveBitrate] para que ni 30 s + cierre
 *  pasen de los 16 MB de WhatsApp como video. */
internal enum class LyricVideoResolution(
    val width: Int,
    val height: Int,
    val bitrate: Int,
    val label: String
) {
    SD540(540, 960, 2_400_000, "540 × 960"),
    HD720(720, 1280, 4_000_000, "720 × 1280"),
    FHD1080(1080, 1920, 4_500_000, "1080 × 1920");

    /** Bitrate real para un fragmento: el nominal, salvo que
     *  fragmento + cierre se pasaran de ~15,5 MB (margen bajo
     *  los 16 MB de WhatsApp), donde se recorta lo justo. Con
     *  30 s + 1,4 s de cierre, 720 sale a ~3,82 Mbps en vez de
     *  4,0; en fragmentos más cortos va el nominal entero. */
    fun effectiveBitrate(fragmentMs: Long): Int {
        val totalMs = (fragmentMs + LyricVideoExporter.OUTRO_MS)
            .coerceAtLeast(1L)
        val capBps = 15_500_000L * 8L * 1000L / totalMs - 128_000L
        return minOf(bitrate.toLong(), capBps)
            .coerceAtLeast(800_000L).toInt()
    }

    /** Tamaño estimado en MB para un fragmento dado (+ cierre). */
    fun estimatedMb(fragmentMs: Long): Double {
        val totalMs = fragmentMs + LyricVideoExporter.OUTRO_MS
        return (effectiveBitrate(fragmentMs) + 128_000).toDouble() *
            totalMs / 1000.0 / 8.0 / 1_000_000.0
    }

    companion object {
        fun fromWidth(width: Int): LyricVideoResolution =
            entries.firstOrNull { it.width == width } ?: HD720
    }
}

internal sealed class LyricVideoState {
    object Idle : LyricVideoState()
    data class Running(val progress: Float) : LyricVideoState()
    data class Done(
        val file: File,
        val saveToGallery: Boolean = false,
        // Aviso honesto si el codificador rechazó la resolución
        // pedida y se bajó a otra (null si salió la pedida).
        val notice: String? = null
    ) : LyricVideoState()
    data class Error(val message: String) : LyricVideoState()
}

/**
 * Generación en segundo plano con progreso y cancelación. Vive
 * fuera de la composición: cerrar la hoja no la cancela y la app
 * sigue usable (la música no se toca). Un solo trabajo a la vez.
 */
internal object LyricVideoExporter {
    // Diagnóstico contenedor (2026-12-09, punto de vista de
    // MalenIA): el MP4 no abre en ninguna app y todo lo intentado
    // fue en codificación/compartir; las cirugías de cajas (remux
    // y faststart) están sin verificar. Prueba 1: faststart
    // APAGADO, se comparte el MP4 tal cual sale del remux. El
    // código de faststart queda presente tras esta constante
    // para reactivarlo si se demuestra inocente.
    private const val FASTSTART_ENABLED = false
    private const val TAG = "AuralLyricVideo"
    // Cierre tipo splash tras el fragmento: fade out del
    // contenido y del audio en los últimos 600 ms y logo grande
    // con el eslogan durante 1,4 s añadidos al final. El tope de
    // 30 s sigue siendo del fragmento; el video dura eso + 1,4 s.
    const val OUTRO_MS = 1_400L
    const val FADE_MS = 600L
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val _state = MutableStateFlow<LyricVideoState>(LyricVideoState.Idle)
    val state: StateFlow<LyricVideoState> = _state

    // Diagnóstico visible en la hoja (2026-12-09): MalenIA
    // analizó el MP4 generado y pesa 3.288 bytes con cero
    // muestras; pidió las líneas AuralLyricVideo del logcat
    // para separar remux de codificadores. Dahel no tiene PC a
    // mano, así que los mismos números se muestran copiables
    // en la hoja. Solo diagnóstico: el pipeline no cambia.
    // Vive fuera del Done (que se consume al compartir), así
    // sigue accesible al reabrir la hoja tras compartir.
    private val _diagnostics = MutableStateFlow<String?>(null)
    val diagnostics: StateFlow<String?> = _diagnostics

    private class DiagCollector {
        var audioBytes: Long? = null
        var videoMuxerBytes: Long? = null
        var remuxBytes: Long? = null
        var videoSamples: Int? = null
        var expectedFrames: Long? = null
        var keyFrames: Int? = null
        var audioSamples: Int? = null
        var videoCsd0: Boolean? = null
        var videoCsd1: Boolean? = null
        var audioCsd0: Boolean? = null
        var audioCsd1: Boolean? = null
        var profileIdc: Int? = null
        var levelIdc: Int? = null
        var resolution: String? = null
    }
    private var diag = DiagCollector()

    private fun publishDiagnostics() {
        fun v(value: Any?): String = value?.toString() ?: "sin dato"
        _diagnostics.value = buildString {
            appendLine("Diagnóstico video de letra (AuralLyricVideo)")
            appendLine("etapa audio bytes=" + v(diag.audioBytes))
            appendLine(
                "etapa video-muxer bytes=" + v(diag.videoMuxerBytes)
            )
            appendLine(
                "etapa remux bytes=" + v(diag.remuxBytes) +
                    " faststart=" + FASTSTART_ENABLED
            )
            appendLine(
                "remux muestras video=" + v(diag.videoSamples) +
                    " esperadas~" + v(diag.expectedFrames) +
                    " keyframes=" + v(diag.keyFrames) +
                    " audio=" + v(diag.audioSamples)
            )
            appendLine(
                "remux video csd-0=" + v(diag.videoCsd0) +
                    " csd-1=" + v(diag.videoCsd1) +
                    " audio csd-0=" + v(diag.audioCsd0) +
                    " csd-1=" + v(diag.audioCsd1)
            )
            appendLine(
                "encoder sps profile_idc=" + v(diag.profileIdc) +
                    " level_idc=" + v(diag.levelIdc)
            )
            append("resolucion=" + v(diag.resolution))
        }
    }
    @Volatile private var cancelled = false
    private var job: Job? = null

    fun start(request: LyricVideoRequest) {
        if (_state.value is LyricVideoState.Running) return
        cancelled = false
        _state.value = LyricVideoState.Running(0f)
        job = scope.launch {
            diag = DiagCollector()
            _diagnostics.value = null
            val dir = File(request.appContext.cacheDir, "lyric_videos")
                .apply { mkdirs() }
            // Temporales de generaciones anteriores fuera, pero un
            // MP4 ya compartido se respeta hasta su temporizador:
            // generar otro video no debe borrar el que WhatsApp
            // aún puede estar leyendo.
            val cutoff = System.currentTimeMillis() - 30 * 60 * 1000L
            dir.listFiles()?.forEach { file ->
                if (file.name.startsWith("temp-") ||
                    file.lastModified() < cutoff
                ) {
                    file.delete()
                }
            }
            val stamp = System.currentTimeMillis()
            val finalFile = File(dir, "aural-letra-$stamp.mp4")
            try {
                // Un solo MediaMuxer para audio+video: el remux
                // entrelazado descartaba todas las muestras en
                // silencio (final de 3.288 bytes con temporales
                // de megas, incluso con buffer directo en el
                // Cursor), así que se elimina. El audio AAC se
                // codifica primero y sus muestras quedan en
                // memoria (~0,5 MB); el video se codifica
                // escribiendo en el muxer final con el audio
                // entrelazado por PTS.
                val audio = transcodeAudioFragment(request) { p ->
                    _state.value = LyricVideoState.Running(p * 0.30f)
                }
                // Bisección diagnóstica en logcat (sin UI nueva):
                // tamaño tras cada etapa para saber dónde deja
                // de abrir el archivo si esta prueba falla.
                diag.audioBytes = audio.totalBytes
                publishDiagnostics()
                Log.i(TAG, "etapa audio bytes=" + audio.totalBytes)
                val notice = encodeVideo(request, finalFile, audio) { p ->
                    _state.value = LyricVideoState.Running(0.30f + p * 0.70f)
                }
                diag.videoMuxerBytes = finalFile.length()
                diag.remuxBytes = finalFile.length()
                publishDiagnostics()
                Log.i(TAG, "etapa video-muxer bytes=" + finalFile.length())
                publishDiagnostics()
                // Guarda: nunca entregar un MP4 vacío como si
                // hubiera salido bien. El final debe pesar del
                // orden de la suma de temporales.
                if (finalFile.length() < 64 * 1024L) {
                    throw IllegalStateException(
                        "No se pudo montar el video."
                    )
                }
                Log.i(
                    TAG,
                    "etapa remux bytes=" + finalFile.length() +
                        " faststart=" + FASTSTART_ENABLED
                )
                // Faststart: moov delante de mdat. DESACTIVADO en
                // esta build diagnóstica (ver FASTSTART_ENABLED):
                // se comparte el MP4 tal cual sale del remux.
                if (FASTSTART_ENABLED) {
                    moveMoovBeforeMdat(finalFile)
                    Log.i(TAG, "etapa faststart bytes=" + finalFile.length())
                }
                if (cancelled) throw CancellationException()
                _state.value = LyricVideoState.Done(finalFile, request.saveToGallery, notice)
                // Limpieza tras compartir: el archivo vive lo justo
                // para que la hoja del sistema lo entregue.
                scope.launch {
                    delay(30 * 60 * 1000L)
                    finalFile.delete()
                    val current = _state.value
                    if (current is LyricVideoState.Done &&
                        current.file == finalFile
                    ) {
                        _state.value = LyricVideoState.Idle
                    }
                }
            } catch (e: CancellationException) {
                finalFile.delete()
                _state.value = LyricVideoState.Idle
            } catch (e: Exception) {
                finalFile.delete()
                _state.value = if (cancelled) {
                    LyricVideoState.Idle
                } else {
                    LyricVideoState.Error(
                        e.message?.takeIf { it.isNotBlank() }
                            ?: "No se pudo generar el video."
                    )
                }
            }
        }
    }

    fun cancel() {
        cancelled = true
        job?.cancel()
    }

    /** Consume un Done ya compartido: la hoja puede reabrirse y
     *  marcar otro fragmento. El archivo sigue vivo hasta su
     *  temporizador de 30 minutos para que el receptor lo lea. */
    fun consumeDone(file: File) {
        val current = _state.value
        if (current is LyricVideoState.Done && current.file == file) {
            _state.value = LyricVideoState.Idle
        }
    }

    fun clearError() {
        if (_state.value is LyricVideoState.Error) {
            _state.value = LyricVideoState.Idle
        }
    }

    private fun checkCancelled() {
        if (cancelled) throw CancellationException()
    }

    // ---------------------------------------------------------------
    // Audio: decodificar el fragmento, recortar el PCM al milisegundo
    // y codificar AAC en un .m4a temporal. Vale para local y
    // descargada (mp3/m4a/flac/ogg... según decodificador del sistema).
    // ---------------------------------------------------------------
    /** Muestras AAC del fragmento en memoria, listas para
     *  escribir en el muxer final entrelazadas con el video. */
    private class EncodedAudio(
        val format: MediaFormat,
        val samples: List<Triple<ByteArray, Long, Int>>,
        val totalBytes: Long
    )

    /** writeSampleData con buffer DIRECTO siempre: con heap
     *  (ByteBuffer.wrap) las muestras se pierden en silencio
     *  en este teléfono. */
    private fun writeSampleBytes(
        muxer: MediaMuxer,
        track: Int,
        bytes: ByteArray,
        ptsUs: Long,
        flags: Int
    ) {
        val buffer = ByteBuffer.allocateDirect(bytes.size)
        buffer.put(bytes)
        buffer.flip()
        val info = MediaCodec.BufferInfo().apply {
            set(0, bytes.size, ptsUs, flags)
        }
        muxer.writeSampleData(track, buffer, info)
    }

    private fun transcodeAudioFragment(
        request: LyricVideoRequest,
        onProgress: (Float) -> Unit
    ): EncodedAudio {
        val startUs = request.fragStartMs * 1000L
        val endUs = request.fragEndMs * 1000L
        val durationUs = (endUs - startUs).coerceAtLeast(1L)
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        try {
            val uri = Uri.parse(request.audioUri)
            if (uri.scheme == "file") {
                extractor.setDataSource(uri.path ?: request.audioUri)
            } else {
                extractor.setDataSource(request.appContext, uri, null)
            }
            var trackIndex = -1
            var sourceFormat: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val format = extractor.getTrackFormat(i)
                val mime = format.getString(MediaFormat.KEY_MIME) ?: ""
                if (mime.startsWith("audio/")) {
                    trackIndex = i
                    sourceFormat = format
                    break
                }
            }
            val format = sourceFormat
                ?: throw IllegalStateException(
                    "No se encontró el audio de la canción."
                )
            extractor.selectTrack(trackIndex)
            val mime = format.getString(MediaFormat.KEY_MIME)!!
            // Frecuencia anunciada por el contenedor. OJO HE-AAC:
            // anuncia 22050 pero el decodificador entrega PCM a
            // 44100; la real se lee del outputFormat del
            // decodificador (pcmSampleRate) y es la que manda en
            // recorte, remuestreo y PTS. Sin esto el audio salía
            // con el doble de duración que el fragmento.
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            var pcmSampleRate = sampleRate
            // AAC a frecuencia segura para WhatsApp: 44100/48000 se
            // quedan como están; cualquier otra (22050, 32000,
            // alta resolución...) se remuestrea el PCM a una de
            // esas dos antes de codificar.
            val outSampleRate = when {
                sampleRate == 44100 || sampleRate == 48000 -> sampleRate
                sampleRate > 48000 -> 48000
                else -> 44100
            }
            var pcmChannels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT)
                .coerceAtLeast(1)
            val outChannels = pcmChannels.coerceAtMost(2)

            decoder = try {
                MediaCodec.createDecoderByType(mime)
            } catch (e: Exception) {
                throw IllegalStateException(
                    "Este formato de audio no se puede usar para el video."
                )
            }
            decoder!!.configure(format, null, null, 0)
            decoder!!.start()

            val aacFormat = MediaFormat.createAudioFormat(
                MediaFormat.MIMETYPE_AUDIO_AAC, outSampleRate, outChannels
            ).apply {
                setInteger(
                    MediaFormat.KEY_AAC_PROFILE,
                    MediaCodecInfo.CodecProfileLevel.AACObjectLC
                )
                setInteger(
                    MediaFormat.KEY_BIT_RATE,
                    if (outChannels >= 2) 128000 else 96000
                )
                setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 16384)
            }
            encoder = MediaCodec.createEncoderByType(
                MediaFormat.MIMETYPE_AUDIO_AAC
            )
            encoder!!.configure(
                aacFormat, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE
            )
            encoder!!.start()

            var encoderFormat: MediaFormat? = null
            val samples = mutableListOf<Triple<ByteArray, Long, Int>>()

            fun drainEncoder(timeoutUs: Long): Boolean {
                // Devuelve true si el codificador llegó a EOS.
                // Las muestras AAC quedan en memoria para el
                // muxer final (sin remux).
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val index = encoder!!.dequeueOutputBuffer(info, timeoutUs)
                    when {
                        index == MediaCodec.INFO_TRY_AGAIN_LATER -> return false
                        index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            encoderFormat = encoder!!.outputFormat
                        }
                        index >= 0 -> {
                            val buffer = encoder!!.getOutputBuffer(index)
                            val isConfig = info.flags and
                                MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (buffer != null && info.size > 0 && !isConfig) {
                                val bytes = ByteArray(info.size)
                                buffer.position(info.offset)
                                buffer.get(bytes)
                                samples.add(
                                    Triple(
                                        bytes,
                                        info.presentationTimeUs,
                                        info.flags
                                    )
                                )
                            }
                            val eos = info.flags and
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            encoder!!.releaseOutputBuffer(index, false)
                            if (eos) return true
                        }
                    }
                }
            }

            fun feedEncoder(rawBytes: ByteArray, length: Int, ptsUs: Long) {
                // Fade out de audio en los últimos FADE_MS del
                // fragmento: el cierre splash no corta seco.
                val fadeStartUs = durationUs - FADE_MS * 1000L
                val bytes = if (ptsUs + length / (outChannels * 2) *
                    1_000_000L / outSampleRate > fadeStartUs
                ) {
                    val copy = rawBytes.copyOf(length)
                    val frames = length / (outChannels * 2)
                    for (f in 0 until frames) {
                        val tUs = ptsUs + f * 1_000_000L / outSampleRate
                        if (tUs <= fadeStartUs) continue
                        val gain = ((durationUs - tUs).toDouble() /
                            (FADE_MS * 1000L)).coerceIn(0.0, 1.0)
                        for (c in 0 until outChannels) {
                            val pos = (f * outChannels + c) * 2
                            val lo = copy[pos].toInt() and 0xFF
                            val hi = copy[pos + 1].toInt()
                            val value = (((hi shl 8) or lo) * gain)
                                .toInt().coerceIn(-32768, 32767)
                            copy[pos] = (value and 0xFF).toByte()
                            copy[pos + 1] = (value shr 8).toByte()
                        }
                    }
                    copy
                } else {
                    rawBytes
                }
                var offset = 0
                while (offset < length) {
                    checkCancelled()
                    val index = encoder!!.dequeueInputBuffer(10000)
                    if (index < 0) {
                        drainEncoder(0)
                        continue
                    }
                    val buffer = encoder!!.getInputBuffer(index)!!
                    buffer.clear()
                    val chunk = minOf(buffer.remaining(), length - offset)
                    buffer.put(bytes, offset, chunk)
                    // PTS del trozo según su posición en el fragmento.
                    val chunkPts = ptsUs + (offset / (outChannels * 2)) *
                        1_000_000L / outSampleRate
                    encoder!!.queueInputBuffer(index, 0, chunk, chunkPts, 0)
                    offset += chunk
                }
            }

            // Remuestreador lineal en flujo (solo si la frecuencia
            // de la canción no es 44100/48000): mantiene la fase
            // entre trozos del decodificador para no meter clics
            // ni desincronizar. En el caso común ni se usa.
            var resampleInFrames = 0L
            var resampleOutFrames = 0L
            var resampleBasePtsUs = -1L
            var resamplePrevFrame: IntArray? = null
            var resampleLastFrame: IntArray? = null

            fun readFrame(
                bytes: ByteArray, frame: Int, into: IntArray
            ) {
                var pos = frame * outChannels * 2
                for (c in 0 until outChannels) {
                    val lo = bytes[pos].toInt() and 0xFF
                    val hi = bytes[pos + 1].toInt()
                    into[c] = (hi shl 8) or lo
                    pos += 2
                }
            }

            fun feedResampled(
                bytes: ByteArray, frames: Int, ptsUs: Long,
                flush: Boolean
            ) {
                if (resampleBasePtsUs < 0L) resampleBasePtsUs = ptsUs
                val chunkStart = resampleInFrames
                val totalIn = chunkStart + frames
                // Última posición de entrada utilizable: sin flush
                // se guarda el último frame para interpolar con el
                // trozo siguiente; con flush se llega hasta él.
                val limit = if (flush) {
                    (totalIn - 1).toDouble()
                } else {
                    (totalIn - 1).toDouble() - 1e-9
                }
                val out = java.io.ByteArrayOutputStream()
                val frameA = IntArray(outChannels)
                val frameB = IntArray(outChannels)
                while (true) {
                    val pos = resampleOutFrames.toDouble() *
                        pcmSampleRate / outSampleRate
                    if (pos > limit) break
                    val idx = kotlin.math.floor(pos).toLong()
                    val frac = pos - idx
                    fun frameAt(global: Long, into: IntArray) {
                        when {
                            global < chunkStart -> {
                                val prev = resamplePrevFrame
                                if (prev != null) {
                                    prev.copyInto(into)
                                } else {
                                    into.fill(0)
                                }
                            }
                            global >= totalIn -> {
                                val last = resampleLastFrame
                                if (last != null) {
                                    last.copyInto(into)
                                } else {
                                    into.fill(0)
                                }
                            }
                            else -> readFrame(
                                bytes, (global - chunkStart).toInt(), into
                            )
                        }
                    }
                    frameAt(idx, frameA)
                    frameAt(idx + 1, frameB)
                    for (c in 0 until outChannels) {
                        val value = (frameA[c] +
                            (frameB[c] - frameA[c]) * frac)
                            .toInt().coerceIn(-32768, 32767)
                        out.write(value and 0xFF)
                        out.write((value shr 8) and 0xFF)
                    }
                    resampleOutFrames++
                }
                if (frames > 0) {
                    val last = IntArray(outChannels)
                    readFrame(bytes, frames - 1, last)
                    resamplePrevFrame = last
                    resampleLastFrame = last
                }
                resampleInFrames = totalIn
                val data = out.toByteArray()
                if (data.isNotEmpty()) {
                    val outFrames = data.size / (outChannels * 2)
                    val chunkPts = resampleBasePtsUs +
                        (resampleOutFrames - outFrames) *
                        1_000_000L / outSampleRate
                    feedEncoder(data, data.size, chunkPts)
                }
            }

            extractor.seekTo(startUs, MediaExtractor.SEEK_TO_PREVIOUS_SYNC)
            var inputDone = false
            var encoderEosSent = false
            var encoderDone = false
            var pcmBuffer = ByteArray(64 * 1024)
            val decoderInfo = MediaCodec.BufferInfo()
            while (!encoderDone) {
                checkCancelled()
                if (!inputDone) {
                    val index = decoder!!.dequeueInputBuffer(10000)
                    if (index >= 0) {
                        val buffer = decoder!!.getInputBuffer(index)!!
                        val size = extractor.readSampleData(buffer, 0)
                        val sampleTime = extractor.sampleTime
                        if (size < 0 || sampleTime > endUs) {
                            decoder!!.queueInputBuffer(
                                index, 0, 0, 0,
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM
                            )
                            inputDone = true
                        } else {
                            decoder!!.queueInputBuffer(
                                index, 0, size, sampleTime, 0
                            )
                            extractor.advance()
                        }
                    }
                }
                val outIndex = decoder!!.dequeueOutputBuffer(decoderInfo, 10000)
                when {
                    outIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        val outFormat = decoder!!.outputFormat
                        if (outFormat.containsKey(
                                MediaFormat.KEY_CHANNEL_COUNT
                            )
                        ) {
                            pcmChannels = outFormat.getInteger(
                                MediaFormat.KEY_CHANNEL_COUNT
                            ).coerceAtLeast(1)
                        }
                        if (outFormat.containsKey(
                                MediaFormat.KEY_SAMPLE_RATE
                            )
                        ) {
                            pcmSampleRate = outFormat.getInteger(
                                MediaFormat.KEY_SAMPLE_RATE
                            ).coerceAtLeast(1)
                        }
                        if (outFormat.containsKey(
                                MediaFormat.KEY_PCM_ENCODING
                            ) && outFormat.getInteger(
                                MediaFormat.KEY_PCM_ENCODING
                            ) != android.media.AudioFormat.ENCODING_PCM_16BIT
                        ) {
                            throw IllegalStateException(
                                "Este formato de audio no se puede usar " +
                                    "para el video."
                            )
                        }
                    }
                    outIndex >= 0 -> {
                        val buffer = decoder!!.getOutputBuffer(outIndex)
                        if (buffer != null && decoderInfo.size > 0) {
                            val frameBytes = pcmChannels * 2
                            val totalFrames = decoderInfo.size / frameBytes
                            val bufferStartUs = decoderInfo.presentationTimeUs
                            var firstFrame = 0
                            if (bufferStartUs < startUs) {
                                firstFrame = ((startUs - bufferStartUs) *
                                    pcmSampleRate / 1_000_000L).toInt()
                            }
                            var lastFrame = totalFrames
                            val bufferEndUs = bufferStartUs + totalFrames *
                                1_000_000L / pcmSampleRate
                            if (bufferEndUs > endUs) {
                                lastFrame = totalFrames -
                                    ((bufferEndUs - endUs) * pcmSampleRate /
                                        1_000_000L).toInt()
                            }
                            firstFrame = firstFrame.coerceIn(0, totalFrames)
                            lastFrame = lastFrame.coerceIn(
                                firstFrame, totalFrames
                            )
                            val frames = lastFrame - firstFrame
                            if (frames > 0) {
                                val needed = frames * outChannels * 2
                                if (pcmBuffer.size < needed) {
                                    pcmBuffer = ByteArray(needed)
                                }
                                buffer.position(
                                    decoderInfo.offset +
                                        firstFrame * frameBytes
                                )
                                if (pcmChannels == outChannels) {
                                    buffer.get(pcmBuffer, 0, needed)
                                } else {
                                    // Más de 2 canales: quedarse con
                                    // los dos primeros de cada frame.
                                    var dst = 0
                                    for (f in 0 until frames) {
                                        for (c in 0 until outChannels) {
                                            pcmBuffer[dst++] = buffer.get()
                                            pcmBuffer[dst++] = buffer.get()
                                        }
                                        buffer.position(
                                            buffer.position() +
                                                (pcmChannels - outChannels) * 2
                                        )
                                    }
                                }
                                val ptsUs = (bufferStartUs + firstFrame *
                                    1_000_000L / pcmSampleRate - startUs)
                                    .coerceAtLeast(0L)
                                if (outSampleRate == pcmSampleRate) {
                                    feedEncoder(pcmBuffer, needed, ptsUs)
                                } else {
                                    feedResampled(
                                        pcmBuffer, frames, ptsUs, false
                                    )
                                }
                                onProgress(
                                    (ptsUs.toFloat() / durationUs)
                                        .coerceIn(0f, 1f)
                                )
                            }
                        }
                        val decoderEos = decoderInfo.flags and
                            MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        decoder!!.releaseOutputBuffer(outIndex, false)
                        if (decoderEos && !encoderEosSent) {
                            if (outSampleRate != pcmSampleRate) {
                                feedResampled(
                                    ByteArray(0), 0, durationUs, true
                                )
                            }
                            var sent = false
                            while (!sent) {
                                checkCancelled()
                                val index = encoder!!.dequeueInputBuffer(10000)
                                if (index >= 0) {
                                    encoder!!.queueInputBuffer(
                                        index, 0, 0, durationUs,
                                        MediaCodec.BUFFER_FLAG_END_OF_STREAM
                                    )
                                    sent = true
                                } else {
                                    drainEncoder(0)
                                }
                            }
                            encoderEosSent = true
                        }
                    }
                }
                if (drainEncoder(0)) encoderDone = true
            }
            val outFormat = encoderFormat
            if (outFormat == null || samples.isEmpty()) {
                throw IllegalStateException(
                    "No se pudo generar el audio del video."
                )
            }
            return EncodedAudio(
                outFormat, samples,
                samples.sumOf { it.first.size.toLong() }
            )
        } finally {
            try { decoder?.stop() } catch (e: Exception) { }
            try { decoder?.release() } catch (e: Exception) { }
            try { encoder?.stop() } catch (e: Exception) { }
            try { encoder?.release() } catch (e: Exception) { }
            extractor.release()
        }
    }

    // ---------------------------------------------------------------
    // Video: fotogramas dibujados en un bitmap reutilizado y subidos
    // como textura a la superficie del codificador H.264, con la
    // marca de tiempo de presentación exacta de cada fotograma
    // (render offline, no el reloj de reproducción).
    // ---------------------------------------------------------------
    // Codificador elegido: solo uno que anuncie H.264 Baseline o
    // Main (lo que WhatsApp acepta como video). Nunca un intento
    // sin perfil: ese era el hueco por el que podía salir High
    // con B-frames y WhatsApp lo rechazaba como formato no
    // compatible.
    private class VideoEncoderCandidate(
        val name: String,
        val profile: Int,
        val level: Int,
        val supportsCbr: Boolean,
        val supportsVbr: Boolean,
        val hardware: Boolean,
        val surface: Boolean
    )

    private class IncompatibleVideoEncoderException(
        message: String
    ) : Exception(message)

    private fun videoEncoderCandidates(
        width: Int,
        height: Int
    ): List<VideoEncoderCandidate> {
        val levelNeeded =
            if (width >= 720) {
                MediaCodecInfo.CodecProfileLevel.AVCLevel4
            } else {
                MediaCodecInfo.CodecProfileLevel.AVCLevel32
            }
        val candidates = mutableListOf<VideoEncoderCandidate>()
        val codecList = MediaCodecList(MediaCodecList.REGULAR_CODECS)
        for (info in codecList.codecInfos) {
            if (!info.isEncoder) continue
            val supportsAvc = info.supportedTypes.any {
                it.equals(MediaFormat.MIMETYPE_VIDEO_AVC, true)
            }
            if (!supportsAvc) continue
            val caps = try {
                info.getCapabilitiesForType(
                    MediaFormat.MIMETYPE_VIDEO_AVC
                )
            } catch (e: Exception) {
                continue
            }
            val videoCaps = caps.videoCapabilities ?: continue
            if (!videoCaps.isSizeSupported(width, height)) continue
            val surface = caps.colorFormats.contains(
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            val profiles = caps.profileLevels
                .filter { it.level >= levelNeeded }
                .map { it.profile }
                .toSet()
            val encoderCaps = caps.encoderCapabilities
            val supportsCbr = encoderCaps?.isBitrateModeSupported(
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_CBR
            ) == true
            val supportsVbr = encoderCaps?.isBitrateModeSupported(
                MediaCodecInfo.EncoderCapabilities.BITRATE_MODE_VBR
            ) == true
            val hardware = if (Build.VERSION.SDK_INT >= 29) {
                info.isHardwareAccelerated
            } else {
                !info.name.startsWith("OMX.google", true) &&
                    !info.name.startsWith("c2.android", true)
            }
            for (profile in listOf(
                MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline,
                MediaCodecInfo.CodecProfileLevel.AVCProfileMain
            )) {
                if (profile in profiles) {
                    candidates.add(
                        VideoEncoderCandidate(
                            info.name, profile, levelNeeded,
                            supportsCbr, supportsVbr, hardware, surface
                        )
                    )
                }
            }
        }
        // Baseline antes que Main y hardware antes que software:
        // el software queda de último recurso, pero también con
        // perfil exigido y verificado.
        return candidates.sortedWith(
            compareBy<VideoEncoderCandidate> {
                if (it.profile ==
                    MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline
                ) {
                    0
                } else {
                    1
                }
            }.thenBy { if (it.surface) 0 else 1 }
                .thenBy { if (it.hardware) 0 else 1 }
        ).take(6)
    }

    /** profile_idc del SPS (csd-0): 66 = Baseline, 77 = Main,
     *  100 = High. Null si no se puede leer. */
    private fun spsProfileIdc(format: MediaFormat): Int? =
        spsProfileAndLevelIdc(format)?.first

    /** (profile_idc, level_idc) del SPS (csd-0). El nivel importa:
     *  720x1280 a 24 fps necesita nivel 3.1 como mínimo (se pide
     *  nivel 4; 540x960 pide 3.2) y un nivel corto en el SPS
     *  puede dar un stream inválido sin que el codificador se
     *  queje. Null si no se puede leer. */
    private fun spsProfileAndLevelIdc(
        format: MediaFormat
    ): Pair<Int, Int>? {
        val csd = try {
            format.getByteBuffer("csd-0")
        } catch (e: Exception) {
            null
        } ?: return null
        val bytes = ByteArray(csd.remaining())
        csd.duplicate().get(bytes)
        // Annex B: 00 00 01 / 00 00 00 01 + cabecera NAL.
        var i = 0
        while (i + 4 < bytes.size) {
            val startLen = when {
                bytes[i].toInt() == 0 && bytes[i + 1].toInt() == 0 &&
                    bytes[i + 2].toInt() == 1 -> 3
                i + 5 < bytes.size && bytes[i].toInt() == 0 &&
                    bytes[i + 1].toInt() == 0 &&
                    bytes[i + 2].toInt() == 0 &&
                    bytes[i + 3].toInt() == 1 -> 4
                else -> 0
            }
            if (startLen > 0) {
                val nal = i + startLen
                if (nal + 3 < bytes.size &&
                    (bytes[nal].toInt() and 0x1F) == 7
                ) {
                    return (bytes[nal + 1].toInt() and 0xFF) to
                        (bytes[nal + 3].toInt() and 0xFF)
                }
                i = nal
            } else {
                i++
            }
        }
        // AVCC: longitud de 4 bytes + cabecera NAL.
        if (bytes.size > 7 && (bytes[4].toInt() and 0x1F) == 7) {
            return (bytes[5].toInt() and 0xFF) to
                (bytes[7].toInt() and 0xFF)
        }
        return null
    }

    /** Lo emitido de verdad, no lo pedido: si el codificador
     *  ignoró el perfil y sacó High (o no se puede verificar),
     *  este intento se aborta y se prueba otro codificador. */
    private fun verifyWhatsAppProfile(format: MediaFormat) {
        if (format.containsKey(MediaFormat.KEY_PROFILE)) {
            val profile = try {
                format.getInteger(MediaFormat.KEY_PROFILE)
            } catch (e: Exception) {
                null
            }
            if (profile != null &&
                profile !=
                MediaCodecInfo.CodecProfileLevel.AVCProfileBaseline &&
                profile !=
                MediaCodecInfo.CodecProfileLevel.AVCProfileMain
            ) {
                throw IncompatibleVideoEncoderException(
                    "El codificador emitió un perfil no compatible " +
                        "con WhatsApp."
                )
            }
        }
        val sps = spsProfileAndLevelIdc(format)
        val profileIdc = sps?.first
        diag.profileIdc = profileIdc
        diag.levelIdc = sps?.second
        publishDiagnostics()
        Log.i(
            TAG,
            "encoder sps profile_idc=" + profileIdc +
                " level_idc=" + sps?.second
        )
        if (profileIdc != 66 && profileIdc != 77) {
            throw IncompatibleVideoEncoderException(
                "El codificador no emitió H.264 Baseline/Main " +
                    "verificable (profile_idc=$profileIdc)."
            )
        }
    }

    /** Devuelve el aviso si hubo que bajar de resolución. */
    private fun encodeVideo(
        request: LyricVideoRequest,
        outFile: File,
        audio: EncodedAudio,
        onProgress: (Float) -> Unit
    ): String? {
        // La resolución pedida primero; si ningún codificador
        // compatible la sostiene, se baja al siguiente nivel,
        // también con perfil Baseline/Main exigido y verificado,
        // y se avisa. Sin codificador compatible no se entrega
        // un video que WhatsApp rechace: error honesto.
        var lastError: Exception? = null
        var anyCandidate = false
        val chain = LyricVideoResolution.entries
            .filter { it.width <= request.resolution.width }
            .sortedByDescending { it.width }
        for (resolution in chain) {
            val candidates = videoEncoderCandidates(
                resolution.width, resolution.height
            )
            if (candidates.isNotEmpty()) anyCandidate = true
            for (candidate in candidates) {
                checkCancelled()
                try {
                    encodeVideoAtSize(
                        request, outFile, resolution,
                        candidate, audio, onProgress
                    )
                    diag.resolution = resolution.label + " " +
                        LYRIC_VIDEO_FPS + "fps"
                    publishDiagnostics()
                    return if (resolution != request.resolution) {
                        "Tu teléfono no pudo codificar en " +
                            request.resolution.label +
                            "; el video salió en " +
                            resolution.label + "."
                    } else {
                        null
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e
                    outFile.delete()
                }
            }
        }
        throw IllegalStateException(
            if (!anyCandidate) {
                "Este teléfono no tiene un codificador de video " +
                    "compatible con WhatsApp (H.264 Baseline/Main " +
                    "sin B-frames), así que no se generó un video " +
                    "que WhatsApp rechazaría."
            } else {
                "Este teléfono no pudo codificar el video en un " +
                    "formato compatible con WhatsApp. " +
                    (lastError?.message ?: "")
            }
        )
    }

    private fun encodeVideoAtSize(
        request: LyricVideoRequest,
        outFile: File,
        resolution: LyricVideoResolution,
        candidate: VideoEncoderCandidate,
        audio: EncodedAudio,
        onProgress: (Float) -> Unit
    ) {
        val width = resolution.width
        val height = resolution.height
        // Fragmento + cierre splash (OUTRO_MS tras el audio).
        val durationMs = (request.fragEndMs - request.fragStartMs)
            .coerceAtLeast(1L) + OUTRO_MS
        val frameCount = ((durationMs * LYRIC_VIDEO_FPS + 999L) /
            1000L).toInt()
            .coerceAtLeast(1)
        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIMETYPE_VIDEO_AVC, width, height
        ).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            // Bitrate por resolución, capado por duración: ni
            // 30 s + cierre pasan de los 16 MB de WhatsApp.
            setInteger(
                MediaFormat.KEY_BIT_RATE,
                resolution.effectiveBitrate(
                    request.fragEndMs - request.fragStartMs
                )
            )
            setInteger(MediaFormat.KEY_FRAME_RATE, LYRIC_VIDEO_FPS)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 2)
            // Perfil siempre, en todos los intentos: Baseline o
            // Main, nunca sin perfil.
            setInteger(MediaFormat.KEY_PROFILE, candidate.profile)
            setInteger(MediaFormat.KEY_LEVEL, candidate.level)
            // Sin B-frames: WhatsApp en Android no los soporta
            // con High y algunos codificadores los meten aunque
            // se pida Baseline. La clave existe desde API 29.
            if (Build.VERSION.SDK_INT >= 29) {
                setInteger(MediaFormat.KEY_MAX_B_FRAMES, 0)
            }
            // Modo de bitrate fijado si el codificador lo anuncia,
            // para que el tamaño no se dispare en VBR libre.
            when {
                candidate.supportsCbr -> setInteger(
                    MediaFormat.KEY_BITRATE_MODE,
                    MediaCodecInfo.EncoderCapabilities
                        .BITRATE_MODE_CBR
                )
                candidate.supportsVbr -> setInteger(
                    MediaFormat.KEY_BITRATE_MODE,
                    MediaCodecInfo.EncoderCapabilities
                        .BITRATE_MODE_VBR
                )
            }
        }
        val encoder = MediaCodec.createByCodecName(candidate.name)
        var inputSurface: Surface? = null
        var gl: GlSurfaceRenderer? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            encoder.configure(
                format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE
            )
            inputSurface = encoder.createInputSurface()
            encoder.start()
            gl = GlSurfaceRenderer(inputSurface, width, height)
            muxer = MediaMuxer(
                outFile.absolutePath,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            // Un solo muxer: la pista de audio entra antes de
            // arrancar y sus muestras se entrelazan por PTS con
            // las de video. Sin remux ni extractores.
            val audioTrack = muxer!!.addTrack(audio.format)
            diag.audioCsd0 = audio.format.containsKey("csd-0")
            diag.audioCsd1 = audio.format.containsKey("csd-1")
            var audioIndex = 0
            var videoSamples = 0
            var keyFrames = 0
            fun writeAudioUpTo(ptsUs: Long) {
                while (audioIndex < audio.samples.size &&
                    audio.samples[audioIndex].second <= ptsUs
                ) {
                    val (bytes, pts, flags) = audio.samples[audioIndex]
                    writeSampleBytes(muxer!!, audioTrack, bytes, pts, flags)
                    audioIndex++
                }
            }
            var muxerTrack = -1
            val pending = mutableListOf<Triple<ByteArray, Long, Int>>()

            fun drainEncoder(endOfStream: Boolean) {
                val info = MediaCodec.BufferInfo()
                while (true) {
                    checkCancelled()
                    val timeoutUs = if (endOfStream) 10000L else 0L
                    val index = encoder.dequeueOutputBuffer(info, timeoutUs)
                    when {
                        index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                            if (!endOfStream) return
                        }
                        index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            // Verificar el SPS real antes de montar
                            // nada: si salió High, abortar este
                            // codificador y probar el siguiente.
                            verifyWhatsAppProfile(encoder.outputFormat)
                            diag.videoCsd0 =
                                encoder.outputFormat.containsKey("csd-0")
                            diag.videoCsd1 =
                                encoder.outputFormat.containsKey("csd-1")
                            muxerTrack = muxer!!.addTrack(encoder.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                            for ((bytes, pts, flags) in pending) {
                                writeAudioUpTo(pts)
                                writeSampleBytes(
                                    muxer!!, muxerTrack, bytes, pts, flags
                                )
                                videoSamples++
                                if (flags and
                                    MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                                ) keyFrames++
                            }
                            pending.clear()
                        }
                        index >= 0 -> {
                            val buffer = encoder.getOutputBuffer(index)
                            val isConfig = info.flags and
                                MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (buffer != null && info.size > 0 && !isConfig) {
                                if (muxerStarted) {
                                    writeAudioUpTo(info.presentationTimeUs)
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    muxer!!.writeSampleData(
                                        muxerTrack, buffer, info
                                    )
                                    videoSamples++
                                    if (info.flags and
                                        MediaCodec.BUFFER_FLAG_KEY_FRAME != 0
                                    ) keyFrames++
                                } else {
                                    val bytes = ByteArray(info.size)
                                    buffer.position(info.offset)
                                    buffer.get(bytes)
                                    pending.add(
                                        Triple(
                                            bytes,
                                            info.presentationTimeUs,
                                            info.flags
                                        )
                                    )
                                }
                            }
                            val eos = info.flags and
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                            encoder.releaseOutputBuffer(index, false)
                            if (eos) return
                        }
                    }
                }
            }

            val renderer = LyricFrameRenderer(request, width, height)
            val frameBitmap = Bitmap.createBitmap(
                width, height, Bitmap.Config.ARGB_8888
            )
            val frameCanvas = Canvas(frameBitmap)
            try {
                for (frame in 0 until frameCount) {
                    checkCancelled()
                    val timeMs = frame * 1000L / LYRIC_VIDEO_FPS
                    renderer.draw(frameCanvas, timeMs)
                    // PTS exacto de 24 fps (sin el redondeo a ms).
                    gl.drawBitmap(
                        frameBitmap,
                        frame * 1_000_000L / LYRIC_VIDEO_FPS
                    )
                    drainEncoder(false)
                    if (frame % 10 == 0 || frame == frameCount - 1) {
                        onProgress((frame + 1).toFloat() / frameCount)
                    }
                }
            } finally {
                frameBitmap.recycle()
                renderer.release()
            }
            encoder.signalEndOfInputStream()
            drainEncoder(true)
            if (!muxerStarted) {
                throw IllegalStateException(
                    "No se pudo generar el video."
                )
            }
            // Resto del audio tras el último fotograma.
            writeAudioUpTo(Long.MAX_VALUE)
            muxer!!.stop()
            muxerStarted = false
            diag.videoSamples = videoSamples
            diag.expectedFrames = frameCount.toLong()
            diag.keyFrames = keyFrames
            diag.audioSamples = audio.samples.size
            publishDiagnostics()
            Log.i(
                TAG,
                "muxer unico muestras video=" + videoSamples +
                    " esperadas~" + frameCount +
                    " keyframes=" + keyFrames +
                    " audio=" + audio.samples.size
            )
        } finally {
            try { encoder.stop() } catch (e: Exception) { }
            try { encoder.release() } catch (e: Exception) { }
            try { gl?.release() } catch (e: Exception) { }
            try { inputSurface?.release() } catch (e: Exception) { }
            if (muxerStarted) {
                try { muxer?.stop() } catch (e: Exception) { }
            }
            try { muxer?.release() } catch (e: Exception) { }
        }
    }

    // ---------------------------------------------------------------
    // Faststart: recolocar el moov delante del mdat (MediaMuxer lo
    // escribe al final y WhatsApp puede rechazar el MP4). Se
    // inserta justo antes del mdat, así todo lo anterior no se
    // mueve y los offsets de chunk (stco/co64) solo crecen en el
    // tamaño del moov. Código propio, sin librerías; si algo no
    // cuadra se deja el archivo como estaba antes que romperlo.
    // ---------------------------------------------------------------
    private fun moveMoovBeforeMdat(file: File) {
        val tmp = File(
            file.parentFile,
            "temp-faststart-${System.currentTimeMillis()}.mp4"
        )
        try {
            data class Box(val offset: Long, val size: Long, val type: String)
            val boxes = mutableListOf<Box>()
            RandomAccessFile(file, "r").use { raf ->
                val length = raf.length()
                var offset = 0L
                while (offset + 8 <= length) {
                    raf.seek(offset)
                    val size32 = raf.readInt().toLong() and 0xFFFFFFFFL
                    val typeBytes = ByteArray(4)
                    raf.readFully(typeBytes)
                    val type = String(typeBytes, Charsets.US_ASCII)
                    val size = when (size32) {
                        1L -> raf.readLong()
                        0L -> length - offset
                        else -> size32
                    }
                    if (size < 8 || offset + size > length) return
                    boxes.add(Box(offset, size, type))
                    offset += size
                }
                if (offset != length) return
            }
            val moov = boxes.firstOrNull { it.type == "moov" } ?: return
            val mdat = boxes.firstOrNull { it.type == "mdat" } ?: return
            if (moov.offset < mdat.offset) return
            if (moov.size > 64L * 1024 * 1024) return

            val moovBytes = ByteArray(moov.size.toInt())
            RandomAccessFile(file, "r").use { raf ->
                raf.seek(moov.offset)
                raf.readFully(moovBytes)
            }
            // Ajustar stco/co64 dentro del moov: cada chunk se
            // desplaza exactamente el tamaño del moov insertado.
            val buffer = ByteBuffer.wrap(moovBytes)
                .order(ByteOrder.BIG_ENDIAN)
            val containers = setOf(
                "moov", "trak", "mdia", "minf", "stbl", "edts", "dinf",
                "udta", "meta"
            )
            fun patch(start: Int, end: Int) {
                var pos = start
                while (pos + 8 <= end) {
                    val size32 = buffer.getInt(pos).toLong() and
                        0xFFFFFFFFL
                    val type = String(
                        moovBytes, pos + 4, 4, Charsets.US_ASCII
                    )
                    val header = if (size32 == 1L) 16 else 8
                    val size = when (size32) {
                        1L -> buffer.getLong(pos + 8)
                        0L -> (end - pos).toLong()
                        else -> size32
                    }
                    if (size < header || pos + size > end) return
                    when (type) {
                        "stco" -> {
                            val count = buffer.getInt(pos + header + 4)
                            var entry = pos + header + 8
                            repeat(count) {
                                val value = buffer.getInt(entry)
                                    .toLong() and 0xFFFFFFFFL
                                val shifted = value + moov.size
                                if (shifted > 0xFFFFFFFFL) {
                                    throw IllegalStateException(
                                        "offset fuera de rango"
                                    )
                                }
                                buffer.putInt(entry, shifted.toInt())
                                entry += 4
                            }
                        }
                        "co64" -> {
                            val count = buffer.getInt(pos + header + 4)
                            var entry = pos + header + 8
                            repeat(count) {
                                buffer.putLong(
                                    entry,
                                    buffer.getLong(entry) + moov.size
                                )
                                entry += 8
                            }
                        }
                        in containers -> patch(
                            pos + header + if (type == "meta") 4 else 0,
                            pos + size.toInt()
                        )
                    }
                    pos += size.toInt()
                }
            }
            patch(0, moovBytes.size)

            FileOutputStream(tmp).buffered().use { out ->
                RandomAccessFile(file, "r").use { raf ->
                    val chunk = ByteArray(64 * 1024)
                    fun copyBox(box: Box) {
                        raf.seek(box.offset)
                        var remaining = box.size
                        while (remaining > 0) {
                            val read = raf.read(
                                chunk, 0,
                                minOf(chunk.size.toLong(), remaining)
                                    .toInt()
                            )
                            if (read < 0) {
                                throw IllegalStateException(
                                    "archivo truncado"
                                )
                            }
                            out.write(chunk, 0, read)
                            remaining -= read
                        }
                    }
                    for (box in boxes) {
                        if (box == moov) continue
                        if (box == mdat) out.write(moovBytes)
                        copyBox(box)
                    }
                }
            }
            if (tmp.length() != file.length()) return
            Files.move(
                tmp.toPath(), file.toPath(),
                StandardCopyOption.REPLACE_EXISTING
            )
        } catch (e: Exception) {
            // Sin faststart el video sigue siendo válido; no se
            // convierte en error de generación.
        } finally {
            tmp.delete()
        }
    }
}

/**
 * Dibuja cada fotograma: fondo precalculado una vez (portada
 * desenfocada o degradado de la paleta), portada, título/artista,
 * vecinas atenuadas sin desenfoque y la línea activa con el mismo
 * destello de la pantalla. Layouts de glifos y de vecinas cacheados
 * por línea; por fotograma solo se pinta.
 */
private class LyricFrameRenderer(
    private val request: LyricVideoRequest,
    private val width: Int,
    private val height: Int
) {
    private val scale = width / 720f
    private val background: Bitmap = buildBackground()
    private val coverThumb: Bitmap? = buildCoverThumb()
    private val glowLayouts = mutableMapOf<Int, GlowLayout>()
    private val neighborLayouts = mutableMapOf<Int, StaticLayout>()
    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.WHITE
        textSize = 44f * scale
        typeface = Typeface.DEFAULT_BOLD
        textAlign = Paint.Align.CENTER
    }
    private val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.75f)
        textSize = 34f * scale
        textAlign = Paint.Align.CENTER
    }
    // Vecinas más grandes, gruesas y con más contraste: son
    // las primeras que la compresión de WhatsApp deshace. La
    // jerarquía se mantiene por tamaño y alfa frente a la
    // activa, y lo no cantado de la activa sigue apenas
    // visible (eso va en drawGlowLine, no aquí).
    private val neighborPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.68f)
        textSize = 44f * scale
        typeface = Typeface.DEFAULT_BOLD
    }
    private val logoTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.85f)
        textSize = 30f * scale
    }
    // Logo real de Aural (punto y tres barras, misma geometría
    // que ic_launcher_foreground) dibujado en el color del tema
    // aplicado (primary), como pidió Dahel; al dibujarlo por
    // formas sale nítido en cualquier resolución y el cierre
    // puede animarlo pieza a pieza.
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = request.primaryArgb
    }
    private val sloganPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.9f)
        textSize = 40f * scale
        textAlign = Paint.Align.CENTER
    }
    // Activa grande y gruesa (el layout ya va en DEFAULT_BOLD):
    // el texto fino es lo primero que rompe la compresión.
    private val glowFontPx = 64f * scale
    private val textWidth = (624f * scale).toInt()

    fun release() {
        background.recycle()
        coverThumb?.recycle()
    }

    /** Fondo mesh estilo Now Playing: base del tema + 4 manchas
     *  radiales suaves con la paleta de la portada (o del tema si
     *  la portada no da colores) + velo de legibilidad. Nada de
     *  ampliar una miniatura: eso salía pixelado con bloques. */
    private fun buildBackground(): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(request.backgroundArgb)
        val fromCover = request.coverBitmap
            ?.takeIf { !it.isRecycled }
            ?.let { extractMeshColors(it) }
            ?: emptyList()
        val palette = if (fromCover.size >= 2) {
            (fromCover + request.paletteArgb).take(3)
        } else {
            request.paletteArgb.ifEmpty { listOf(request.primaryArgb) }
        }
        val isDark = android.graphics.Color.luminance(
            request.backgroundArgb
        ) < 0.5f
        // Anti-compresión WhatsApp: manchas grandes, oscuras y
        // de poco contraste entre ellas, fijas (el fondo se
        // precalcula una vez), para que sea ambiente plano y no
        // detalle que la re-codificación rompa en bandas o
        // bloques. Cada color se apaga mezclándolo con negro.
        val blobAlpha = if (isDark) 0.50f else 0.38f
        val flatPalette = palette.map { darken(it, 0.45f) }
        // Manchas de NowPlayingAmbientBackground (x, y, radio,
        // índice de color) con radios más grandes: transiciones
        // más tendidas, menos borde que bandear.
        val blobs = listOf(
            floatArrayOf(0.25f, 0.20f, 1.00f, 0f),
            floatArrayOf(0.90f, 0.45f, 0.95f, 2f),
            floatArrayOf(0.20f, 0.80f, 0.95f, 1f),
            floatArrayOf(0.85f, 0.95f, 0.85f, 0f)
        )
        val maxDim = maxOf(width, height).toFloat()
        for ((x, y, rad, ci) in blobs) {
            val color = flatPalette[ci.toInt() % flatPalette.size]
            val gradient = RadialGradient(
                width * x, height * y, maxDim * rad,
                intArrayOf(
                    withAlpha(color, blobAlpha),
                    withAlpha(color, blobAlpha * 0.55f),
                    android.graphics.Color.TRANSPARENT
                ),
                floatArrayOf(0f, 0.70f, 1f),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(
                0f, 0f, width.toFloat(), height.toFloat(),
                Paint().apply { shader = gradient }
            )
        }
        // Velo oscuro del tema como en el Now Playing (más
        // opaco arriba y abajo) + oscurecido: fondo ambiente
        // plano y texto blanco legible sobre cualquier paleta.
        val veil = LinearGradient(
            0f, 0f, 0f, height.toFloat(),
            intArrayOf(
                withAlpha(request.backgroundArgb, 0.70f),
                withAlpha(request.backgroundArgb, 0.55f),
                withAlpha(request.backgroundArgb, 0.70f)
            ),
            floatArrayOf(0f, 0.5f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(
            0f, 0f, width.toFloat(), height.toFloat(),
            Paint().apply { shader = veil }
        )
        canvas.drawColor(android.graphics.Color.argb(110, 0, 0, 0))
        // Velo inferior para que la marca se lea siempre.
        val bottomVeil = LinearGradient(
            0f, height * 0.75f, 0f, height.toFloat(),
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.argb(140, 0, 0, 0),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(
            0f, height * 0.75f, width.toFloat(), height.toFloat(),
            Paint().apply { shader = bottomVeil }
        )
        return result
    }

    /** Colores dominantes de la portada, misma extracción que el
     *  mesh del Now Playing (extractGlassColors/vivid). */
    private fun extractMeshColors(bitmap: Bitmap): List<Int> {
        val n = 32
        val px = IntArray(n * n)
        val scaled = Bitmap.createScaledBitmap(bitmap, n, n, true)
        scaled.getPixels(px, 0, n, 0, 0, n, n)
        if (scaled !== bitmap) scaled.recycle()
        val w = FloatArray(12)
        val r = FloatArray(12)
        val g = FloatArray(12)
        val b = FloatArray(12)
        val hsv = FloatArray(3)
        for (pixel in px) {
            android.graphics.Color.colorToHSV(pixel, hsv)
            if (hsv[1] < 0.25f || hsv[2] < 0.2f) continue
            val k = (hsv[0] / 30f).toInt().coerceAtMost(11)
            val wt = hsv[1] * hsv[2]
            w[k] += wt
            r[k] += android.graphics.Color.red(pixel) * wt
            g[k] += android.graphics.Color.green(pixel) * wt
            b[k] += android.graphics.Color.blue(pixel) * wt
        }
        val chosen = mutableListOf<Int>()
        for (k in (0 until 12).filter { w[it] > 0.5f }
            .sortedByDescending { w[it] }) {
            val tooClose = chosen.any {
                val d = kotlin.math.abs(it - k)
                minOf(d, 12 - d) < 2
            }
            if (!tooClose) chosen += k
            if (chosen.size == 3) break
        }
        return chosen.map { k ->
            val rgb = android.graphics.Color.rgb(
                (r[k] / w[k]).toInt(),
                (g[k] / w[k]).toInt(),
                (b[k] / w[k]).toInt()
            )
            val out = FloatArray(3)
            android.graphics.Color.colorToHSV(rgb, out)
            // Apagados a propósito (anti-compresión): saturación
            // y brillo contenidos, nada de color vivo que sangre
            // o bandee al re-codificar.
            out[1] = out[1].coerceIn(0.35f, 0.60f)
            out[2] = out[2].coerceIn(0.35f, 0.55f)
            android.graphics.Color.HSVToColor(out)
        }
    }

    private fun buildCoverThumb(): Bitmap? {
        val cover = request.coverBitmap ?: return null
        if (cover.isRecycled) return null
        val size = (280f * scale).toInt()
        val side = minOf(cover.width, cover.height)
        val square = Bitmap.createBitmap(
            cover, (cover.width - side) / 2, (cover.height - side) / 2,
            side, side
        )
        val scaled = Bitmap.createScaledBitmap(square, size, size, true)
        if (square !== cover) square.recycle()
        val rounded = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(rounded)
        val path = android.graphics.Path().apply {
            addRoundRect(
                RectF(0f, 0f, size.toFloat(), size.toFloat()),
                28f * scale, 28f * scale, android.graphics.Path.Direction.CW
            )
        }
        canvas.clipPath(path)
        canvas.drawBitmap(scaled, 0f, 0f, bitmapPaint)
        scaled.recycle()
        return rounded
    }

    private fun neighborLayout(index: Int): StaticLayout =
        neighborLayouts.getOrPut(index) {
            val text = request.lines[index].text
            StaticLayout.Builder.obtain(
                text, 0, text.length, neighborPaint, textWidth
            )
                .setAlignment(Layout.Alignment.ALIGN_CENTER)
                .setLineSpacing(0f, 1.15f)
                .setIncludePad(false)
                .build()
        }

    private fun glowLayout(index: Int): GlowLayout =
        glowLayouts.getOrPut(index) {
            buildGlowLayout(
                line = request.lines[index],
                nextLineStartMs = request.lines.getOrNull(index + 1)?.timeMs,
                maxWidthPx = textWidth.toFloat(),
                fontSizePx = glowFontPx
            )
        }

    fun draw(canvas: Canvas, timeMs: Long) {
        val fragmentMs = (request.fragEndMs - request.fragStartMs)
            .coerceAtLeast(1L)
        if (timeMs >= fragmentMs) {
            drawOutro(canvas, timeMs - fragmentMs)
            return
        }
        canvas.drawBitmap(background, 0f, 0f, bitmapPaint)
        val centerX = width / 2f
        var cursorY = 70f * scale
        coverThumb?.let { thumb ->
            canvas.drawBitmap(thumb, centerX - thumb.width / 2f, cursorY, bitmapPaint)
            cursorY += thumb.height + 44f * scale
        }
        if (coverThumb == null) cursorY += 180f * scale
        val title = TextUtils.ellipsize(
            request.title, TextPaint(titlePaint), textWidth.toFloat(),
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(title, centerX, cursorY, titlePaint)
        cursorY += 48f * scale
        val artist = TextUtils.ellipsize(
            request.artist, TextPaint(artistPaint), textWidth.toFloat(),
            TextUtils.TruncateAt.END
        ).toString()
        canvas.drawText(artist, centerX, cursorY, artistPaint)

        // Línea activa según el tiempo del fragmento (con offset).
        val lyricPosMs = request.fragStartMs + timeMs + request.offsetMs
        var active = request.startIndex
        for (i in request.startIndex..request.endIndex) {
            if (request.lines[i].timeMs <= lyricPosMs) active = i else break
        }
        // Transición entre líneas (Dahel): al cambiar la activa,
        // el bloque saliente sube y se funde mientras el entrante
        // llega desde abajo, en vez de cambiar de sopetón. Dura
        // 340 ms desde el inicio de la línea nueva (a 24 fps son
        // ~8 fotogramas: se nota sin retrasar la letra) y la
        // sincronía del destello no se toca.
        val transitionMs = 340L
        val sinceLineMs = lyricPosMs - request.lines[active].timeMs
        if (active > request.startIndex && sinceLineMs in 0 until transitionMs) {
            val raw = sinceLineMs.toFloat() / transitionMs
            val eased = raw * raw * (3f - 2f * raw)
            drawLyricBlock(
                canvas, active - 1, lyricPosMs,
                yShift = -30f * scale * eased,
                alpha = 1f - eased
            )
            drawLyricBlock(
                canvas, active, lyricPosMs,
                yShift = 30f * scale * (1f - eased),
                alpha = eased
            )
        } else if (active == request.startIndex && timeMs < transitionMs) {
            // Entrada suave de la primera línea del fragmento.
            val raw = timeMs.toFloat() / transitionMs
            val eased = raw * raw * (3f - 2f * raw)
            drawLyricBlock(
                canvas, active, lyricPosMs,
                yShift = 30f * scale * (1f - eased),
                alpha = eased
            )
        } else {
            drawLyricBlock(canvas, active, lyricPosMs, 0f, 1f)
        }

        drawBrand(canvas)
        // Fade out al mesh en los últimos FADE_MS del fragmento,
        // a la par del fade de audio: entra el cierre splash.
        val fadeStart = fragmentMs - LyricVideoExporter.FADE_MS
        if (timeMs > fadeStart) {
            val alpha = ((timeMs - fadeStart).toFloat() /
                LyricVideoExporter.FADE_MS).coerceIn(0f, 1f)
            val fadePaint = Paint(Paint.FILTER_BITMAP_FLAG).apply {
                this.alpha = (alpha * 255f).toInt()
            }
            canvas.drawBitmap(background, 0f, 0f, fadePaint)
        }
    }

    /** Bloque de letra centrado para una línea activa dada:
     *  anterior, activa con destello y dos siguientes atenuadas.
     *  [yShift]/[alpha] son de la transición entre líneas. */
    private fun drawLyricBlock(
        canvas: Canvas,
        active: Int,
        lyricPosMs: Long,
        yShift: Float,
        alpha: Float
    ) {
        if (alpha <= 0.01f) return
        val prev = if (active > request.startIndex) active - 1 else -1
        val next1 = if (active < request.endIndex) active + 1 else -1
        val next2 = if (active + 1 < request.endIndex) active + 2 else -1
        val activeLine = request.lines[active]
        val activeHeight = if (activeLine.hasSyllables) {
            glowLayout(active).heightPx
        } else {
            neighborLayout(active).height.toFloat()
        }
        val gap = 34f * scale
        var blockHeight = activeHeight
        if (prev >= 0) blockHeight += neighborLayout(prev).height + gap
        if (next1 >= 0) blockHeight += neighborLayout(next1).height + gap
        if (next2 >= 0) blockHeight += neighborLayout(next2).height + gap
        var y = (height * 0.62f) - blockHeight / 2f + yShift
        val left = (width - textWidth) / 2f
        val layerAlpha = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        val saved = if (layerAlpha < 255) {
            canvas.saveLayerAlpha(
                RectF(0f, 0f, width.toFloat(), height.toFloat()),
                layerAlpha
            )
        } else {
            canvas.save()
        }
        if (prev >= 0) {
            canvas.save()
            canvas.translate(left, y)
            neighborLayout(prev).draw(canvas)
            canvas.restore()
            y += neighborLayout(prev).height + gap
        }
        if (activeLine.hasSyllables) {
            drawGlowLine(
                canvas = canvas,
                layout = glowLayout(active),
                posMs = lyricPosMs,
                fontSizePx = glowFontPx,
                sungArgb = android.graphics.Color.WHITE,
                dimArgb = withAlpha(android.graphics.Color.WHITE, 0.8f),
                originX = left,
                originY = y,
                glowArgb = request.primaryArgb,
                // Acento suave y amplio, no color de texto fino:
                // lo cantado queda casi blanco con un toque del
                // tema y la ola brilla atenuada y más ancha, que
                // el color saturado sobre oscuro sangra al
                // comprimir. En pantalla sigue como estaba.
                sungBlend = 0.25f,
                glowAlphaFactor = 0.55f,
                glowSigmaMs = 260f
            )
        } else {
            canvas.save()
            canvas.translate(left, y)
            neighborLayout(active).draw(canvas)
            canvas.restore()
        }
        y += activeHeight + gap
        if (next1 >= 0) {
            canvas.save()
            canvas.translate(left, y)
            neighborLayout(next1).draw(canvas)
            canvas.restore()
            y += neighborLayout(next1).height + gap
        }
        if (next2 >= 0) {
            canvas.save()
            canvas.translate(left, y)
            neighborLayout(next2).draw(canvas)
            canvas.restore()
        }
        canvas.restoreToCount(saved)
    }

    /** Cierre tipo splash sobre el mesh: el logo grande se
     *  dibuja animado (Dahel) — primero el puntito y luego las
     *  barritas una por una creciendo desde su centro — dentro
     *  de los 1,4 s del cierre: no lento, pero que se note.
     *  El eslogan entra con la última barra. */
    private fun drawOutro(canvas: Canvas, outroMs: Long) {
        canvas.drawBitmap(background, 0f, 0f, bitmapPaint)
        val centerX = width / 2f
        val logoSize = 460f * scale
        val logoTop = height * 0.36f - logoSize / 2f
        // Línea de tiempo del cierre (ms): punto 0-240, barras
        // escalonadas de 300 ms cada una desde 200/360/520, y el
        // eslogan fundiendo 700-1050; el resto es reposo.
        fun stage(startMs: Long, durationMs: Long): Float {
            val raw = ((outroMs - startMs).toFloat() / durationMs)
                .coerceIn(0f, 1f)
            return 1f - (1f - raw) * (1f - raw) * (1f - raw)
        }
        drawAuralMark(
            canvas,
            boxLeft = centerX - logoSize / 2f,
            boxTop = logoTop,
            boxSize = logoSize,
            dotProgress = stage(0L, 240L),
            barProgress = listOf(
                stage(200L, 300L),
                stage(360L, 300L),
                stage(520L, 300L)
            )
        )
        val sloganAlpha = stage(700L, 350L)
        sloganPaint.alpha = (sloganAlpha * 0.9f * 255f).toInt()
        canvas.drawText(
            "El sonido, sin ruido.", centerX,
            logoTop + logoSize + 30f * scale +
                14f * scale * (1f - sloganAlpha),
            sloganPaint
        )
    }

    /** Marca discreta abajo: logo de Aural en el color del tema
     *  + eslogan. La marca ocupa ~44 % del lienzo de 108 del
     *  vector, así que se alinea por su centro óptico. */
    private fun drawBrand(canvas: Canvas) {
        val text = "Aural · El sonido, sin ruido."
        val textWidthPx = logoTextPaint.measureText(text)
        val logoBox = 76f * scale
        val markWidth = logoBox * 0.44f
        val totalWidth = markWidth + 14f * scale + textWidthPx
        val x = (width - totalWidth) / 2f
        val baseline = height - 54f * scale
        // Centro de la marca en el vector: (52,5, 54) de 108.
        val logoLeft = x - logoBox * (52.5f / 108f) + markWidth / 2f
        val logoTop = baseline - 10f * scale - logoBox / 2f
        drawAuralMark(
            canvas, logoLeft, logoTop, logoBox,
            dotProgress = 1f,
            barProgress = listOf(1f, 1f, 1f)
        )
        canvas.drawText(
            text, x + markWidth + 14f * scale, baseline, logoTextPaint
        )
    }

    /** Dibuja el logo (punto + tres barras redondeadas) con la
     *  geometría de ic_launcher_foreground (lienzo 108: punto en
     *  (34,46) r5; barras x46/58/70, ancho 6, altos 32/48/28
     *  centradas en y54) en el color del tema. Los progresos
     *  0..1 animan el cierre: el punto crece y cada barra se
     *  dibuja creciendo desde su centro. */
    private fun drawAuralMark(
        canvas: Canvas,
        boxLeft: Float,
        boxTop: Float,
        boxSize: Float,
        dotProgress: Float,
        barProgress: List<Float>
    ) {
        val u = boxSize / 108f
        if (dotProgress > 0f) {
            logoPaint.alpha = (dotProgress.coerceIn(0f, 1f) * 255f).toInt()
            canvas.drawCircle(
                boxLeft + 34f * u, boxTop + 46f * u,
                5f * u * dotProgress, logoPaint
            )
        }
        val bars = listOf(
            floatArrayOf(46f, 32f),
            floatArrayOf(58f, 48f),
            floatArrayOf(70f, 28f)
        )
        for ((i, bar) in bars.withIndex()) {
            val progress = barProgress.getOrElse(i) { 1f }
            if (progress <= 0f) continue
            val halfHeight = bar[1] / 2f * progress
            logoPaint.alpha =
                ((progress * 1.6f).coerceIn(0f, 1f) * 255f).toInt()
            canvas.drawRoundRect(
                RectF(
                    boxLeft + bar[0] * u,
                    boxTop + (54f - halfHeight) * u,
                    boxLeft + (bar[0] + 6f) * u,
                    boxTop + (54f + halfHeight) * u
                ),
                3f * u, 3f * u, logoPaint
            )
        }
        logoPaint.alpha = 255
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        return (a shl 24) or (argb and 0x00FFFFFF)
    }

    /** Apaga un color mezclándolo con negro ([amount] 0..1). */
    private fun darken(argb: Int, amount: Float): Int {
        val keep = 1f - amount.coerceIn(0f, 1f)
        return android.graphics.Color.rgb(
            (android.graphics.Color.red(argb) * keep).toInt(),
            (android.graphics.Color.green(argb) * keep).toInt(),
            (android.graphics.Color.blue(argb) * keep).toInt()
        )
    }

}

/**
 * Superficie GL sobre la entrada del codificador: sube el bitmap
 * del fotograma como textura y fija su tiempo de presentación
 * exacto antes de intercambiar buffers.
 */
private class GlSurfaceRenderer(
    surface: Surface,
    private val width: Int,
    private val height: Int
) {
    private var display: EGLDisplay = EGL14.EGL_NO_DISPLAY
    private var context: EGLContext = EGL14.EGL_NO_CONTEXT
    private var eglSurface: EGLSurface = EGL14.EGL_NO_SURFACE
    private var program = 0
    private var textureId = 0
    private val quadBuffer: FloatBuffer = ByteBuffer
        .allocateDirect(QUAD.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(QUAD); position(0) }

    init {
        display = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
        check(display != EGL14.EGL_NO_DISPLAY) { "Sin pantalla EGL" }
        val version = IntArray(2)
        check(EGL14.eglInitialize(display, version, 0, version, 1)) {
            "No se pudo iniciar EGL"
        }
        val config = chooseConfig()
        val contextAttribs = intArrayOf(
            EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE
        )
        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT, contextAttribs, 0
        )
        check(context != EGL14.EGL_NO_CONTEXT) { "Sin contexto EGL" }
        val surfaceAttribs = intArrayOf(EGL14.EGL_NONE)
        eglSurface = EGL14.eglCreateWindowSurface(
            display, config, surface, surfaceAttribs, 0
        )
        check(eglSurface != EGL14.EGL_NO_SURFACE) { "Sin superficie EGL" }
        check(
            EGL14.eglMakeCurrent(display, eglSurface, eglSurface, context)
        ) { "No se pudo activar EGL" }
        program = buildProgram()
        val textures = IntArray(1)
        GLES20.glGenTextures(1, textures, 0)
        textureId = textures[0]
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MIN_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER,
            GLES20.GL_LINEAR
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_S,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glTexParameteri(
            GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_WRAP_T,
            GLES20.GL_CLAMP_TO_EDGE
        )
        GLES20.glViewport(0, 0, width, height)
    }

    private fun chooseConfig(): EGLConfig {
        val baseAttribs = intArrayOf(
            EGL14.EGL_RED_SIZE, 8,
            EGL14.EGL_GREEN_SIZE, 8,
            EGL14.EGL_BLUE_SIZE, 8,
            EGL14.EGL_ALPHA_SIZE, 8,
            EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_WINDOW_BIT
        )
        // EGL_RECORDABLE_ANDROID: la superficie alimenta un
        // codificador; si el teléfono no lo anuncia, sin él.
        for (recordable in listOf(true, false)) {
            val attribs = if (recordable) {
                baseAttribs + intArrayOf(EGL_RECORDABLE_ANDROID, 1, EGL14.EGL_NONE)
            } else {
                baseAttribs + intArrayOf(EGL14.EGL_NONE)
            }
            val configs = arrayOfNulls<EGLConfig>(1)
            val count = IntArray(1)
            if (EGL14.eglChooseConfig(
                    display, attribs, 0, configs, 0, 1, count, 0
                ) && count[0] > 0
            ) {
                return configs[0]!!
            }
        }
        throw IllegalStateException("Sin configuración EGL para video")
    }

    private fun buildProgram(): Int {
        fun compile(type: Int, source: String): Int {
            val shader = GLES20.glCreateShader(type)
            GLES20.glShaderSource(shader, source)
            GLES20.glCompileShader(shader)
            val status = IntArray(1)
            GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
            check(status[0] != 0) { "Error de shader de video" }
            return shader
        }
        val vertex = compile(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        val prog = GLES20.glCreateProgram()
        GLES20.glAttachShader(prog, vertex)
        GLES20.glAttachShader(prog, fragment)
        GLES20.glLinkProgram(prog)
        val status = IntArray(1)
        GLES20.glGetProgramiv(prog, GLES20.GL_LINK_STATUS, status, 0)
        check(status[0] != 0) { "Error de programa de video" }
        return prog
    }

    fun drawBitmap(bitmap: Bitmap, presentationTimeNs: Long) {
        GLES20.glUseProgram(program)
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0)
        GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, textureId)
        GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bitmap, 0)
        val positionHandle = GLES20.glGetAttribLocation(program, "aPosition")
        val texCoordHandle = GLES20.glGetAttribLocation(program, "aTexCoord")
        quadBuffer.position(0)
        GLES20.glEnableVertexAttribArray(positionHandle)
        GLES20.glVertexAttribPointer(
            positionHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer
        )
        quadBuffer.position(2)
        GLES20.glEnableVertexAttribArray(texCoordHandle)
        GLES20.glVertexAttribPointer(
            texCoordHandle, 2, GLES20.GL_FLOAT, false, 16, quadBuffer
        )
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4)
        GLES20.glDisableVertexAttribArray(positionHandle)
        GLES20.glDisableVertexAttribArray(texCoordHandle)
        EGLExt.eglPresentationTimeANDROID(
            display, eglSurface, presentationTimeNs
        )
        check(EGL14.eglSwapBuffers(display, eglSurface)) {
            "No se pudo entregar el fotograma al codificador"
        }
    }

    fun release() {
        if (display != EGL14.EGL_NO_DISPLAY) {
            EGL14.eglMakeCurrent(
                display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE,
                EGL14.EGL_NO_CONTEXT
            )
            if (eglSurface != EGL14.EGL_NO_SURFACE) {
                EGL14.eglDestroySurface(display, eglSurface)
            }
            if (context != EGL14.EGL_NO_CONTEXT) {
                EGL14.eglDestroyContext(display, context)
            }
            EGL14.eglTerminate(display)
        }
        display = EGL14.EGL_NO_DISPLAY
        context = EGL14.EGL_NO_CONTEXT
        eglSurface = EGL14.EGL_NO_SURFACE
    }

    companion object {
        private const val EGL_RECORDABLE_ANDROID = 0x3142
        // Posición + coordenada de textura por vértice; la textura
        // va invertida en Y porque el bitmap nace arriba a la
        // izquierda y GL abajo.
        private val QUAD = floatArrayOf(
            -1f, -1f, 0f, 1f,
            1f, -1f, 1f, 1f,
            -1f, 1f, 0f, 0f,
            1f, 1f, 1f, 0f
        )
        private const val VERTEX_SHADER = """
            attribute vec4 aPosition;
            attribute vec2 aTexCoord;
            varying vec2 vTexCoord;
            void main() {
                gl_Position = aPosition;
                vTexCoord = aTexCoord;
            }
        """
        private const val FRAGMENT_SHADER = """
            precision mediump float;
            varying vec2 vTexCoord;
            uniform sampler2D uTexture;
            void main() {
                gl_FragColor = texture2D(uTexture, vTexCoord);
            }
        """
    }
}
