// Puentes a la plataforma: lo que commonMain no puede hacer solo.
// Android/PC son JVM (java.io.File, Ktor OkHttp/CIO); iOS usa
// NSFileManager/NSData y Ktor Darwin. Lo que commonMain no puede
// nombrar en Kotlin/Native (Dispatchers.IO, @Synchronized) va por
// expect/actual para no cambiar el comportamiento en Android/PC.
package com.aural.player.shared

import io.ktor.client.HttpClient
import kotlinx.coroutines.CoroutineDispatcher

/** Cliente HTTP de la plataforma, con timeouts de 5 s y User-Agent de Aural. */
expect fun createHttpClient(): HttpClient

/**
 * Cliente para Radio/Jam: WebSocket de larga vida, SIN el timeout
 * de petición de 5 s del cliente normal (mataría el socket).
 */
expect fun createRadioHttpClient(): HttpClient

/** Archivos locales (lectura/escritura simple, rutas con "/"). */
expect object LocalFiles {
    fun exists(path: String): Boolean
    fun readText(path: String): String?
    fun writeText(path: String, text: String)
    fun mkdirs(path: String)
    fun readBytes(path: String): ByteArray?
    fun writeBytes(path: String, bytes: ByteArray)
    fun deleteFile(path: String): Boolean
}

/**
 * Aleatoriedad segura de la plataforma (SecureRandom) en
 * hex minúscula: identidad efímera y token secreto de
 * reconexión de Aural Party. Nunca kotlin.random con
 * semilla de reloj: eso se adivina.
 */
expect fun jamSecureRandomHex(byteCount: Int): String

/** Hash y compresión para la caché de traducciones. */
expect object TranslationPlatform {
    fun sha256Hex(text: String): String
    fun gzipCompress(bytes: ByteArray): ByteArray
    fun gzipDecompress(bytes: ByteArray): ByteArray?
}

/**
 * Dispatcher de E/S: Dispatchers.IO en Android/PC. En iOS no existe
 * IO en common (es interno en Native): Default, que es el pool de
 * fondo de Kotlin/Native.
 */
expect val ioDispatcher: CoroutineDispatcher

/**
 * @Synchronized de la JVM en Android/PC; en iOS anotación vacía
 * (la caché que lo usa se toca desde la UI, un solo hilo).
 */
@Target(
    AnnotationTarget.FUNCTION,
    AnnotationTarget.PROPERTY_GETTER,
    AnnotationTarget.PROPERTY_SETTER
)
expect annotation class AuralSynchronized()
