// Escáner QR dentro de la app para Jam local: apuntar al
// QR del anfitrión y entrar directo, sin salir a la cámara
// del sistema (pedido de Dahel).
//
// Coste elegido a propósito: solo el núcleo de ZXing
// (com.google.zxing:core, ~0,6 MB sin minificar) para
// decodificar, y la cámara por Camera2 del sistema. Sin
// CameraX (varios MB con sus módulos) y sin ML Kit (depende
// de Play Services y de descargar el modelo: en Cuba y sin
// internet eso es justo lo que no puede fallar). Funciona
// desde el minSdk 26 y sin conexión.
//
// El permiso de cámara se pide solo al tocar «Escanear QR»
// (lo gestiona RadioJamAndroid); aquí se asume concedido.
package com.aural.player.radio

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.ImageFormat
import android.graphics.SurfaceTexture
import android.hardware.camera2.CameraCaptureSession
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraDevice
import android.hardware.camera2.CameraManager
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.OutputConfiguration
import android.hardware.camera2.params.SessionConfiguration
import android.media.ImageReader
import android.os.Build
import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Size
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.aural.player.shared.parseLocalJamInvite
import com.google.zxing.BarcodeFormat
import com.google.zxing.BinaryBitmap
import com.google.zxing.DecodeHintType
import com.google.zxing.MultiFormatReader
import com.google.zxing.PlanarYUVLuminanceSource
import com.google.zxing.common.HybridBinarizer
import java.util.EnumMap

/**
 * Pantalla de escaneo a pantalla completa. Al leer un QR
 * de Jam local válido llama a [onScanned] y quien llama
 * cierra; un QR que no sea de Jam local avisa y sigue
 * escaneando. [onClose] es la salida manual.
 */
@Composable
fun LocalJamQrScanner(
    onScanned: (String) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hint by remember {
        mutableStateOf(
            "Apunta al QR de la pantalla del anfitrión"
        )
    }
    val currentOnScanned by rememberUpdatedState(onScanned)
    val controller = remember {
        LocalJamQrCamera(
            context = context.applicationContext,
            onText = { text ->
                if (parseLocalJamInvite(text) != null) {
                    currentOnScanned(text)
                    true
                } else {
                    hint = "Ese QR no es de un Aural Party local. " +
                        "Apunta al QR del anfitrión."
                    false
                }
            },
            onError = {
                hint = "No se pudo abrir la cámara. " +
                    "Cierra y entra tocando la sala en " +
                    "«Cerca de ti»."
            }
        )
    }
    DisposableEffect(controller) {
        onDispose { controller.stop() }
    }
    Box(
        modifier.fillMaxSize().background(Color.Black)
    ) {
        AndroidView(
            factory = { ctx ->
                TextureView(ctx).also { view ->
                    controller.attach(view)
                }
            },
            modifier = Modifier.fillMaxSize()
        )
        // Marco guía centrado: el QR dentro, sin tapar la
        // vista previa con tarjetas.
        Box(
            Modifier.align(Alignment.Center)
                .size(260.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(Color.Transparent)
                .padding(0.dp)
        ) {
            Box(
                Modifier.fillMaxSize()
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Color.White.copy(alpha = 0.08f)
                    )
            )
        }
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 32.dp)
        ) {
            Text(
                hint,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(16.dp))
            Button(
                onClick = onClose,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Cerrar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Cámara trasera por Camera2: vista previa en el
 * TextureView y frames YUV para ZXing en un hilo propio.
 * Decodifica como mucho cada ~150 ms y no repite el mismo
 * texto rechazado en bucle.
 */
private class LocalJamQrCamera(
    private val context: Context,
    private val onText: (String) -> Boolean,
    private val onError: () -> Unit
) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var thread: HandlerThread? = null
    private var handler: Handler? = null
    private var camera: CameraDevice? = null
    private var session: CameraCaptureSession? = null
    private var reader: ImageReader? = null
    private var previewSurface: Surface? = null
    @Volatile private var stopped = false
    @Volatile private var lastDecodeAtMs = 0L
    @Volatile private var lastRejected: String? = null
    @Volatile private var lastRejectedAtMs = 0L

    private val decoder = MultiFormatReader().apply {
        val hints = EnumMap<DecodeHintType, Any>(
            DecodeHintType::class.java
        )
        hints[DecodeHintType.POSSIBLE_FORMATS] =
            listOf(BarcodeFormat.QR_CODE)
        hints[DecodeHintType.TRY_HARDER] = true
        setHints(hints)
    }

    fun attach(view: TextureView) {
        if (view.isAvailable) {
            start(view.surfaceTexture)
            return
        }
        view.surfaceTextureListener =
            object : TextureView.SurfaceTextureListener {
                override fun onSurfaceTextureAvailable(
                    surface: SurfaceTexture,
                    width: Int,
                    height: Int
                ) = start(surface)

                override fun onSurfaceTextureSizeChanged(
                    surface: SurfaceTexture,
                    width: Int,
                    height: Int
                ) = Unit

                override fun onSurfaceTextureDestroyed(
                    surface: SurfaceTexture
                ): Boolean {
                    stop()
                    return true
                }

                override fun onSurfaceTextureUpdated(
                    surface: SurfaceTexture
                ) = Unit
            }
    }

    @SuppressLint("MissingPermission")
    private fun start(surfaceTexture: SurfaceTexture?) {
        if (stopped || surfaceTexture == null) return
        val bgThread = HandlerThread("aural-qr").also {
            it.start()
        }
        thread = bgThread
        val bgHandler = Handler(bgThread.looper)
        handler = bgHandler
        try {
            val manager = context.getSystemService(
                Context.CAMERA_SERVICE
            ) as CameraManager
            val cameraId = manager.cameraIdList
                .firstOrNull { id ->
                    manager.getCameraCharacteristics(id)
                        .get(
                            CameraCharacteristics
                                .LENS_FACING
                        ) == CameraCharacteristics
                        .LENS_FACING_BACK
                } ?: manager.cameraIdList.firstOrNull()
                ?: run {
                    fail()
                    return
                }
            val characteristics = manager
                .getCameraCharacteristics(cameraId)
            val map = characteristics.get(
                CameraCharacteristics
                    .SCALER_STREAM_CONFIGURATION_MAP
            )
            val size = chooseSize(
                map?.getOutputSizes(
                    ImageFormat.YUV_420_888
                )?.toList().orEmpty()
            )
            surfaceTexture.setDefaultBufferSize(
                size.width, size.height
            )
            val preview = Surface(surfaceTexture)
            previewSurface = preview
            val imageReader = ImageReader.newInstance(
                size.width, size.height,
                ImageFormat.YUV_420_888, 2
            )
            reader = imageReader
            imageReader.setOnImageAvailableListener(
                { available -> decodeFrame(available) },
                bgHandler
            )
            manager.openCamera(
                cameraId,
                object : CameraDevice.StateCallback() {
                    override fun onOpened(
                        device: CameraDevice
                    ) {
                        if (stopped) {
                            device.close()
                            return
                        }
                        camera = device
                        createSession(
                            device, preview, imageReader,
                            bgHandler
                        )
                    }

                    override fun onDisconnected(
                        device: CameraDevice
                    ) {
                        device.close()
                        if (camera == device) camera = null
                    }

                    override fun onError(
                        device: CameraDevice,
                        error: Int
                    ) {
                        device.close()
                        if (camera == device) camera = null
                        fail()
                    }
                },
                bgHandler
            )
        } catch (_: Exception) {
            fail()
        }
    }

    private fun createSession(
        device: CameraDevice,
        preview: Surface,
        imageReader: ImageReader,
        bgHandler: Handler
    ) {
        val callback = object :
                    CameraCaptureSession.StateCallback() {
                    override fun onConfigured(
                        captureSession: CameraCaptureSession
                    ) {
                        if (stopped) {
                            captureSession.close()
                            return
                        }
                        session = captureSession
                        try {
                            val request = device
                                .createCaptureRequest(
                                    CameraDevice
                                        .TEMPLATE_PREVIEW
                                )
                            request.addTarget(preview)
                            request.addTarget(
                                imageReader.surface
                            )
                            request.set(
                                CaptureRequest
                                    .CONTROL_AF_MODE,
                                CaptureRequest
                                    .CONTROL_AF_MODE_CONTINUOUS_PICTURE
                            )
                            captureSession.setRepeatingRequest(
                                request.build(), null, bgHandler
                            )
                        } catch (_: Exception) {
                            fail()
                        }
                    }

                    override fun onConfigureFailed(
                        captureSession: CameraCaptureSession
                    ) {
                        captureSession.close()
                        fail()
                    }
                }
        try {
            if (Build.VERSION.SDK_INT >=
                Build.VERSION_CODES.P
            ) {
                device.createCaptureSession(
                    SessionConfiguration(
                        SessionConfiguration.SESSION_REGULAR,
                        listOf(
                            OutputConfiguration(preview),
                            OutputConfiguration(
                                imageReader.surface
                            )
                        ),
                        { runnable ->
                            bgHandler.post(runnable)
                        },
                        callback
                    )
                )
            } else {
                @Suppress("DEPRECATION")
                device.createCaptureSession(
                    listOf(preview, imageReader.surface),
                    callback,
                    bgHandler
                )
            }
        } catch (_: Exception) {
            fail()
        }
    }

    /** Frame YUV -> plano Y -> ZXing. Hilo de cámara. */
    private fun decodeFrame(available: ImageReader) {
        val image = try {
            available.acquireLatestImage()
        } catch (_: Exception) {
            null
        } ?: return
        try {
            if (stopped) return
            val now = System.currentTimeMillis()
            if (now - lastDecodeAtMs < 150L) return
            lastDecodeAtMs = now
            val plane = image.planes.firstOrNull() ?: return
            val width = image.width
            val height = image.height
            val buffer = plane.buffer
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val data = ByteArray(width * height)
            if (pixelStride == 1 && rowStride == width) {
                buffer.get(
                    data, 0,
                    minOf(data.size, buffer.remaining())
                )
            } else {
                val row = ByteArray(rowStride)
                for (y in 0 until height) {
                    val position = y * rowStride
                    if (position >= buffer.limit()) break
                    buffer.position(position)
                    val toRead = minOf(
                        rowStride,
                        buffer.remaining()
                    )
                    buffer.get(row, 0, toRead)
                    if (pixelStride == 1) {
                        row.copyInto(
                            data, y * width, 0,
                            minOf(width, toRead)
                        )
                    } else {
                        for (x in 0 until width) {
                            val index = x * pixelStride
                            if (index < toRead) {
                                data[y * width + x] =
                                    row[index]
                            }
                        }
                    }
                }
            }
            val source = PlanarYUVLuminanceSource(
                data, width, height,
                0, 0, width, height, false
            )
            val bitmap = BinaryBitmap(
                HybridBinarizer(source)
            )
            val text = try {
                decoder.decodeWithState(bitmap).text
            } catch (_: Exception) {
                null
            } finally {
                decoder.reset()
            } ?: return
            if (text == lastRejected &&
                now - lastRejectedAtMs < 2_000L
            ) {
                return
            }
            mainHandler.post {
                if (stopped) return@post
                if (!onText(text)) {
                    lastRejected = text
                    lastRejectedAtMs =
                        System.currentTimeMillis()
                }
            }
        } catch (_: Exception) {
            // Frame roto: el siguiente lo intenta.
        } finally {
            runCatching { image.close() }
        }
    }

    private fun chooseSize(sizes: List<Size>): Size {
        // Suficiente para leer un QR en pantalla sin
        // castigar teléfonos viejos: máximo 1280x720.
        return sizes
            .filter { it.width <= 1280 && it.height <= 720 }
            .maxByOrNull { it.width * it.height }
            ?: sizes.minByOrNull { it.width * it.height }
            ?: Size(1280, 720)
    }

    private fun fail() {
        if (stopped) return
        mainHandler.post { if (!stopped) onError() }
    }

    fun stop() {
        if (stopped) return
        stopped = true
        runCatching { session?.close() }
        session = null
        runCatching { camera?.close() }
        camera = null
        runCatching { reader?.close() }
        reader = null
        runCatching { previewSurface?.release() }
        previewSurface = null
        thread?.quitSafely()
        thread = null
        handler = null
    }
}
