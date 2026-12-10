// Fase 3 letras palabra por palabra: compartir video del fragmento
// con destello. Render offline determinista fotograma a fotograma
// (720x1280, 30 fps) reutilizando el dibujo de glifos de la fase 2,
// codificado con MediaCodec (H.264) + MediaMuxer del sistema y el
// audio del fragmento recortado a AAC. Sin librerías nuevas.
package com.aural.player.ui.screens

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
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
    // true: al terminar se guarda en la galería en vez de abrir
    // la hoja de compartir (para sacar el archivo y analizarlo).
    val saveToGallery: Boolean = false
)

internal sealed class LyricVideoState {
    object Idle : LyricVideoState()
    data class Running(val progress: Float) : LyricVideoState()
    data class Done(val file: File, val saveToGallery: Boolean = false) : LyricVideoState()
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
            append(
                "encoder sps profile_idc=" + v(diag.profileIdc) +
                    " level_idc=" + v(diag.levelIdc)
            )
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
            val tempAudio = File(dir, "temp-audio-$stamp.m4a")
            val tempVideo = File(dir, "temp-video-$stamp.mp4")
            val finalFile = File(dir, "aural-letra-$stamp.mp4")
            try {
                transcodeAudioFragment(request, tempAudio) { p ->
                    _state.value = LyricVideoState.Running(p * 0.30f)
                }
                // Bisección diagnóstica en logcat (sin UI nueva):
                // tamaño tras cada etapa para saber dónde deja
                // de abrir el archivo si esta prueba falla.
                diag.audioBytes = tempAudio.length()
                publishDiagnostics()
                Log.i(TAG, "etapa audio bytes=" + tempAudio.length())
                encodeVideo(request, tempVideo) { p ->
                    _state.value = LyricVideoState.Running(0.30f + p * 0.60f)
                }
                diag.videoMuxerBytes = tempVideo.length()
                publishDiagnostics()
                Log.i(TAG, "etapa video-muxer bytes=" + tempVideo.length())
                remux(tempVideo, tempAudio, request, finalFile) { p ->
                    _state.value = LyricVideoState.Running(0.90f + p * 0.10f)
                }
                diag.remuxBytes = finalFile.length()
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
                tempAudio.delete()
                tempVideo.delete()
                if (cancelled) throw CancellationException()
                _state.value = LyricVideoState.Done(finalFile, request.saveToGallery)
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
                tempAudio.delete(); tempVideo.delete(); finalFile.delete()
                _state.value = LyricVideoState.Idle
            } catch (e: Exception) {
                tempAudio.delete(); tempVideo.delete(); finalFile.delete()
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
    private fun transcodeAudioFragment(
        request: LyricVideoRequest,
        outFile: File,
        onProgress: (Float) -> Unit
    ) {
        val startUs = request.fragStartMs * 1000L
        val endUs = request.fragEndMs * 1000L
        val durationUs = (endUs - startUs).coerceAtLeast(1L)
        val extractor = MediaExtractor()
        var decoder: MediaCodec? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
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
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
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

            muxer = MediaMuxer(
                outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            var muxerTrack = -1
            val pending = mutableListOf<Triple<ByteArray, Long, Int>>()

            fun drainEncoder(timeoutUs: Long): Boolean {
                // Devuelve true si el codificador llegó a EOS.
                val info = MediaCodec.BufferInfo()
                while (true) {
                    val index = encoder!!.dequeueOutputBuffer(info, timeoutUs)
                    when {
                        index == MediaCodec.INFO_TRY_AGAIN_LATER -> return false
                        index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                            muxerTrack = muxer!!.addTrack(encoder!!.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                            for ((bytes, pts, flags) in pending) {
                                val buffer = ByteBuffer.wrap(bytes)
                                val pendingInfo = MediaCodec.BufferInfo().apply {
                                    set(0, bytes.size, pts, flags)
                                }
                                muxer!!.writeSampleData(
                                    muxerTrack, buffer, pendingInfo
                                )
                            }
                            pending.clear()
                        }
                        index >= 0 -> {
                            val buffer = encoder!!.getOutputBuffer(index)
                            val isConfig = info.flags and
                                MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (buffer != null && info.size > 0 && !isConfig) {
                                if (muxerStarted) {
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    muxer!!.writeSampleData(
                                        muxerTrack, buffer, info
                                    )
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
                            encoder!!.releaseOutputBuffer(index, false)
                            if (eos) return true
                        }
                    }
                }
            }

            fun feedEncoder(bytes: ByteArray, length: Int, ptsUs: Long) {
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
                        sampleRate / outSampleRate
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
                                    sampleRate / 1_000_000L).toInt()
                            }
                            var lastFrame = totalFrames
                            val bufferEndUs = bufferStartUs + totalFrames *
                                1_000_000L / sampleRate
                            if (bufferEndUs > endUs) {
                                lastFrame = totalFrames -
                                    ((bufferEndUs - endUs) * sampleRate /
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
                                    1_000_000L / sampleRate - startUs)
                                    .coerceAtLeast(0L)
                                if (outSampleRate == sampleRate) {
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
                            if (outSampleRate != sampleRate) {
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
            if (!muxerStarted) {
                throw IllegalStateException(
                    "No se pudo generar el audio del video."
                )
            }
            muxer!!.stop()
            muxerStarted = false
        } finally {
            try { decoder?.stop() } catch (e: Exception) { }
            try { decoder?.release() } catch (e: Exception) { }
            try { encoder?.stop() } catch (e: Exception) { }
            try { encoder?.release() } catch (e: Exception) { }
            if (muxerStarted) {
                try { muxer?.stop() } catch (e: Exception) { }
            }
            try { muxer?.release() } catch (e: Exception) { }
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
     *  720x1280 a 30 fps necesita nivel 3.1 como mínimo (se pide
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

    private fun encodeVideo(
        request: LyricVideoRequest,
        outFile: File,
        onProgress: (Float) -> Unit
    ) {
        // 720x1280 de serie; si ningún codificador compatible lo
        // sostiene, se baja a 540x960, también con perfil
        // Baseline/Main exigido y verificado. Sin codificador
        // compatible no se entrega un video que WhatsApp
        // rechace: error honesto en la app.
        var lastError: Exception? = null
        var anyCandidate = false
        for ((width, height) in listOf(720 to 1280, 540 to 960)) {
            val candidates = videoEncoderCandidates(width, height)
            if (candidates.isNotEmpty()) anyCandidate = true
            for (candidate in candidates) {
                checkCancelled()
                try {
                    encodeVideoAtSize(
                        request, outFile, width, height,
                        candidate, onProgress
                    )
                    return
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
        width: Int,
        height: Int,
        candidate: VideoEncoderCandidate,
        onProgress: (Float) -> Unit
    ) {
        val durationMs = (request.fragEndMs - request.fragStartMs)
            .coerceAtLeast(1L)
        val frameCount = ((durationMs * 30L + 999L) / 1000L).toInt()
            .coerceAtLeast(1)
        val format = MediaFormat.createVideoFormat(
            MediaFormat.MIMETYPE_VIDEO_AVC, width, height
        ).apply {
            setInteger(
                MediaFormat.KEY_COLOR_FORMAT,
                MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface
            )
            // ~2,5 Mbps: un fragmento de 30 s queda en ~9,8 MB
            // con el audio, lejos del tope de 16 MB de WhatsApp
            // como video.
            setInteger(
                MediaFormat.KEY_BIT_RATE,
                if (width >= 720) 2_500_000 else 1_600_000
            )
            setInteger(MediaFormat.KEY_FRAME_RATE, 30)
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
                            muxerTrack = muxer!!.addTrack(encoder.outputFormat)
                            muxer!!.start()
                            muxerStarted = true
                            for ((bytes, pts, flags) in pending) {
                                val pendingInfo = MediaCodec.BufferInfo()
                                    .apply { set(0, bytes.size, pts, flags) }
                                muxer!!.writeSampleData(
                                    muxerTrack, ByteBuffer.wrap(bytes),
                                    pendingInfo
                                )
                            }
                            pending.clear()
                        }
                        index >= 0 -> {
                            val buffer = encoder.getOutputBuffer(index)
                            val isConfig = info.flags and
                                MediaCodec.BUFFER_FLAG_CODEC_CONFIG != 0
                            if (buffer != null && info.size > 0 && !isConfig) {
                                if (muxerStarted) {
                                    buffer.position(info.offset)
                                    buffer.limit(info.offset + info.size)
                                    muxer!!.writeSampleData(
                                        muxerTrack, buffer, info
                                    )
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
                    val timeMs = frame * 1000L / 30L
                    renderer.draw(frameCanvas, timeMs)
                    gl.drawBitmap(frameBitmap, timeMs * 1_000_000L)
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
            muxer!!.stop()
            muxerStarted = false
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
    // Remux final: video + audio en un solo MP4, muestras
    // entrelazadas por tiempo, sin recodificar.
    // ---------------------------------------------------------------
    private fun remux(
        videoFile: File,
        audioFile: File,
        request: LyricVideoRequest,
        outFile: File,
        onProgress: (Float) -> Unit
    ) {
        val durationUs = (request.fragEndMs - request.fragStartMs)
            .coerceAtLeast(1L) * 1000L
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            audioExtractor.setDataSource(audioFile.absolutePath)
            fun selectTrack(extractor: MediaExtractor, prefix: String): Int {
                for (i in 0 until extractor.trackCount) {
                    val mime = extractor.getTrackFormat(i)
                        .getString(MediaFormat.KEY_MIME) ?: ""
                    if (mime.startsWith(prefix)) {
                        extractor.selectTrack(i)
                        return i
                    }
                }
                throw IllegalStateException("No se pudo montar el video.")
            }
            val videoTrack = selectTrack(videoExtractor, "video/")
            val audioTrack = selectTrack(audioExtractor, "audio/")
            muxer = MediaMuxer(
                outFile.absolutePath,
                MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4
            )
            // getTrackFormat trae csd-0/csd-1 (SPS/PPS y config
            // AAC) y addTrack los preserva; se deja constancia
            // diagnóstica de que vienen, porque sin ellos el
            // archivo es indecodificable aunque las cajas estén
            // perfectas.
            val videoFormat = videoExtractor.getTrackFormat(videoTrack)
            val audioFormat = audioExtractor.getTrackFormat(audioTrack)
            diag.videoCsd0 = videoFormat.containsKey("csd-0")
            diag.videoCsd1 = videoFormat.containsKey("csd-1")
            diag.audioCsd0 = audioFormat.containsKey("csd-0")
            diag.audioCsd1 = audioFormat.containsKey("csd-1")
            publishDiagnostics()
            Log.i(
                TAG,
                "remux video csd-0=" + videoFormat.containsKey("csd-0") +
                    " csd-1=" + videoFormat.containsKey("csd-1") +
                    " audio csd-0=" + audioFormat.containsKey("csd-0")
            )
            // Formatos mínimos para el muxer final: solo mime,
            // dimensiones/frecuencia y csd. El formato crudo del
            // extractor trae claves extra (duración, track-id,
            // max-input-size...) que no deben viajar al MP4 final.
            fun minimalFormat(
                src: MediaFormat, keys: List<String>
            ): MediaFormat {
                val out = MediaFormat()
                for (key in keys) {
                    when {
                        src.containsKey(key) &&
                            key.startsWith("csd-") ->
                            out.setByteBuffer(key, src.getByteBuffer(key))
                        src.containsKey(key) &&
                            key == MediaFormat.KEY_MIME ->
                            out.setString(key, src.getString(key))
                        src.containsKey(key) ->
                            out.setInteger(key, src.getInteger(key))
                    }
                }
                return out
            }
            val outVideo = muxer.addTrack(
                minimalFormat(
                    videoFormat,
                    listOf(
                        MediaFormat.KEY_MIME, MediaFormat.KEY_WIDTH,
                        MediaFormat.KEY_HEIGHT, "csd-0", "csd-1"
                    )
                )
            )
            val outAudio = muxer.addTrack(
                minimalFormat(
                    audioFormat,
                    listOf(
                        MediaFormat.KEY_MIME,
                        MediaFormat.KEY_SAMPLE_RATE,
                        MediaFormat.KEY_CHANNEL_COUNT, "csd-0"
                    )
                )
            )
            muxer!!.start()
            muxerStarted = true

            class Cursor(
                val extractor: MediaExtractor,
                val outTrack: Int,
                bufferSize: Int
            ) {
                // Buffer DIRECTO: MediaMuxer.writeSampleData lee
                // la memoria nativa del buffer; con un ByteBuffer
                // de heap (allocate) en este teléfono las muestras
                // se contaban pero no se escribía ni una (MP4 final
                // de 3.288 bytes con temporales de megas). Las
                // etapas de codificador sí producían porque escriben
                // los buffers directos de MediaCodec.
                val buffer: ByteBuffer =
                    ByteBuffer.allocateDirect(bufferSize)
                var size: Int = -1
                var ptsUs: Long = Long.MAX_VALUE
                var flags: Int = 0
                var samples: Int = 0
                var keyFrames: Int = 0
                // Primer PTS de cada pista a cero: el priming AAC
                // o un arranque tardío dejan edit list / PTS
                // inicial > 0 que WhatsApp puede rechazar.
                private var ptsOffsetUs: Long? = null
                private var lastPtsUs: Long = -1L
                fun advance() {
                    buffer.clear()
                    size = extractor.readSampleData(buffer, 0)
                    if (size < 0) {
                        ptsUs = Long.MAX_VALUE
                        return
                    }
                    val rawPtsUs = extractor.sampleTime
                    if (ptsOffsetUs == null) ptsOffsetUs = rawPtsUs
                    var normalized =
                        (rawPtsUs - (ptsOffsetUs ?: 0L))
                            .coerceAtLeast(0L)
                    if (normalized <= lastPtsUs) {
                        normalized = lastPtsUs + 1L
                    }
                    lastPtsUs = normalized
                    ptsUs = normalized
                    flags = if (extractor.sampleFlags and
                        MediaExtractor.SAMPLE_FLAG_SYNC != 0
                    ) {
                        MediaCodec.BUFFER_FLAG_KEY_FRAME
                    } else {
                        0
                    }
                    extractor.advance()
                }
                fun write(muxer: MediaMuxer) {
                    samples++
                    if (flags and MediaCodec.BUFFER_FLAG_KEY_FRAME != 0) {
                        keyFrames++
                    }
                    val info = MediaCodec.BufferInfo().apply {
                        set(0, size, ptsUs, flags)
                    }
                    buffer.position(0)
                    buffer.limit(size)
                    muxer.writeSampleData(outTrack, buffer, info)
                }
            }

            val video = Cursor(videoExtractor, outVideo, 2 * 1024 * 1024)
            val audio = Cursor(audioExtractor, outAudio, 256 * 1024)
            video.advance()
            audio.advance()
            while (video.size >= 0 || audio.size >= 0) {
                checkCancelled()
                val next = if (video.ptsUs <= audio.ptsUs) video else audio
                next.write(muxer)
                onProgress(
                    (next.ptsUs.toFloat() / durationUs).coerceIn(0f, 1f)
                )
                next.advance()
            }
            muxer!!.stop()
            muxerStarted = false
            // Muestras reales contra las esperadas (duración x
            // 30): si los fotogramas GL no llegaran, aquí se ve
            // un conteo muy por debajo sin tocar la UX.
            val expectedFrames =
                ((durationUs / 1000L) * 30L + 999L) / 1000L
            diag.videoSamples = video.samples
            diag.expectedFrames = expectedFrames
            diag.keyFrames = video.keyFrames
            diag.audioSamples = audio.samples
            publishDiagnostics()
            Log.i(
                TAG,
                "remux muestras video=" + video.samples +
                    " esperadas~" + expectedFrames +
                    " keyframes=" + video.keyFrames +
                    " audio=" + audio.samples
            )
        } finally {
            if (muxerStarted) {
                try { muxer?.stop() } catch (e: Exception) { }
            }
            try { muxer?.release() } catch (e: Exception) { }
            videoExtractor.release()
            audioExtractor.release()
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
    private val neighborPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.55f)
        textSize = 40f * scale
    }
    private val logoTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = withAlpha(android.graphics.Color.WHITE, 0.85f)
        textSize = 30f * scale
    }
    private val logoPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = request.primaryArgb
    }
    private val glowFontPx = 56f * scale
    private val textWidth = (624f * scale).toInt()

    fun release() {
        background.recycle()
        coverThumb?.recycle()
    }

    private fun buildBackground(): Bitmap {
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        val cover = request.coverBitmap
        if (cover != null && !cover.isRecycled) {
            // Desenfoque barato precalculado: bajar a miniatura y
            // subir filtrado; una sola vez, no por fotograma.
            val side = minOf(cover.width, cover.height)
            val square = Bitmap.createBitmap(
                cover, (cover.width - side) / 2, (cover.height - side) / 2,
                side, side
            )
            val tiny = Bitmap.createScaledBitmap(square, 36, 64, true)
            if (square !== cover) square.recycle()
            canvas.drawBitmap(
                tiny, null, Rect(0, 0, width, height),
                Paint(Paint.FILTER_BITMAP_FLAG)
            )
            tiny.recycle()
            canvas.drawColor(android.graphics.Color.argb(120, 0, 0, 0))
        } else {
            val gradient = LinearGradient(
                0f, 0f, width.toFloat(), height.toFloat(),
                darken(request.primaryArgb, 0.35f),
                request.backgroundArgb,
                Shader.TileMode.CLAMP
            )
            val paint = Paint().apply { shader = gradient }
            canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)
            val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = withAlpha(request.primaryArgb, 0.25f)
            }
            canvas.drawCircle(
                width * 0.85f, height * 0.15f, width * 0.45f, circlePaint
            )
            canvas.drawCircle(
                width * 0.05f, height * 0.9f, width * 0.5f, circlePaint
            )
            canvas.drawColor(android.graphics.Color.argb(70, 0, 0, 0))
        }
        // Velo inferior para que la marca se lea siempre.
        val veil = LinearGradient(
            0f, height * 0.75f, 0f, height.toFloat(),
            android.graphics.Color.TRANSPARENT,
            android.graphics.Color.argb(140, 0, 0, 0),
            Shader.TileMode.CLAMP
        )
        canvas.drawRect(
            0f, height * 0.75f, width.toFloat(), height.toFloat(),
            Paint().apply { shader = veil }
        )
        return result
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
        var y = (height * 0.62f) - blockHeight / 2f
        val left = (width - textWidth) / 2f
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
                originY = y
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

        drawBrand(canvas)
    }

    /** Marca discreta abajo: punto y barras de Aural + eslogan. */
    private fun drawBrand(canvas: Canvas) {
        val text = "Aural · El sonido, sin ruido."
        val textWidthPx = logoTextPaint.measureText(text)
        val markWidth = 44f * scale
        val totalWidth = markWidth + 14f * scale + textWidthPx
        var x = (width - totalWidth) / 2f
        val baseline = height - 54f * scale
        // Punto y tres barras (la onda del logo).
        canvas.drawCircle(
            x + 6f * scale, baseline - 10f * scale, 6f * scale, logoPaint
        )
        val barHeights = floatArrayOf(18f, 30f, 22f)
        var barX = x + 18f * scale
        for (barHeight in barHeights) {
            val h = barHeight * scale
            canvas.drawRoundRect(
                RectF(
                    barX, baseline - h, barX + 7f * scale, baseline
                ),
                3.5f * scale, 3.5f * scale, logoPaint
            )
            barX += 11f * scale
        }
        x += markWidth + 14f * scale
        canvas.drawText(text, x, baseline, logoTextPaint)
    }

    private fun withAlpha(argb: Int, alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f).toInt()
        return (a shl 24) or (argb and 0x00FFFFFF)
    }

    private fun darken(argb: Int, factor: Float): Int {
        val r = (android.graphics.Color.red(argb) * factor).toInt()
        val g = (android.graphics.Color.green(argb) * factor).toInt()
        val b = (android.graphics.Color.blue(argb) * factor).toInt()
        return android.graphics.Color.rgb(r, g, b)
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
