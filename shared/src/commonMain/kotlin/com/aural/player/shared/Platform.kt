// Puentes a la plataforma: lo que commonMain no puede hacer solo.
// Ambas plataformas son JVM, así que los actual usan java.io.File
// y un motor Ktor distinto (OkHttp en Android, CIO en escritorio).
package com.aural.player.shared

import io.ktor.client.HttpClient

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
