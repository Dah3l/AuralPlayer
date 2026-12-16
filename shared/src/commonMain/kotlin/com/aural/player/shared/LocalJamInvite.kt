// Jam local: invitación de unión (IP local + puerto + código).
//
// La misma invitación viaja en tres formas, todas aceptadas al
// teclear o pegar:
// - QR / enlace: aural://jamlocal?h=192.168.1.5&p=47821&c=ABC123
//   (escanearlo con la cámara del sistema abre Aural y entra;
//   no hace falta escáner dentro de la app ni permiso de cámara)
// - Dictada: «192.168.1.5:47821 ABC123»
// - Sin puerto: «192.168.1.5 ABC123» (puerto por defecto)
//
// El código solo no basta en local: sin la IP del anfitrión no
// hay a dónde conectar (no hay servidor de internet que lo
// resuelva), y el error lo dice con la salida.
package com.aural.player.shared

/** Puerto fijo documentado de Jam local; si está ocupado el
 *  anfitrión usa otro libre y la invitación lleva el real. */
const val LOCAL_JAM_DEFAULT_PORT: Int = 47821

/** Invitación Jam local ya parseada. */
data class LocalJamInvite(
    val host: String,
    val port: Int,
    val code: String
) {
    /** Forma dictable/tecleable que enseña el anfitrión. */
    val typedText: String get() = "$host:$port $code"

    /** Forma QR/enlace que abre la app al escanear. */
    val qrText: String
        get() = "aural://jamlocal?h=$host&p=$port&c=$code"

    /** Endpoint WebSocket del anfitrión para el invitado. */
    val wsUrl: String get() = "ws://$host:$port/ws"
}

private val localJamCodeRegex = Regex("^[A-Z0-9]{4,8}$")

private fun isIpv4(text: String): Boolean {
    val parts = text.split('.')
    if (parts.size != 4) return false
    return parts.all { part ->
        part.isNotEmpty() && part.length <= 3 &&
            part.all { it.isDigit() } &&
            (part.toIntOrNull() ?: -1) in 0..255
    }
}

/** IP privada de red local (WiFi/hotspot), nunca datos móviles
 *  ni una IP pública tecleada por error. */
fun isPrivateLanIpv4(text: String): Boolean {
    if (!isIpv4(text)) return false
    val octets = text.split('.').map { it.toInt() }
    return when {
        octets[0] == 10 -> true
        octets[0] == 172 && octets[1] in 16..31 -> true
        octets[0] == 192 && octets[1] == 168 -> true
        // Enlace local 169.254.x.x: algunos hotspots lo usan.
        octets[0] == 169 && octets[1] == 254 -> true
        else -> false
    }
}

/**
 * Parsea una invitación Jam local en cualquiera de sus formas.
 * Devuelve null si no es una invitación local válida (p. ej. un
 * código de Jam de internet pelado, que sigue su camino).
 */
fun parseLocalJamInvite(input: String): LocalJamInvite? {
    val text = input.trim()
    if (text.isEmpty()) return null

    // Forma enlace/QR: aural://jamlocal?h=..&p=..&c=..
    if (text.contains("jamlocal", ignoreCase = true)) {
        val query = text.substringAfter('?', "")
        if (query.isEmpty()) return null
        val params = query.split('&').mapNotNull { pair ->
            val key = pair.substringBefore('=', "")
                .trim().lowercase()
            val value = pair.substringAfter('=', "").trim()
            if (key.isEmpty() || value.isEmpty()) null
            else key to value
        }.toMap()
        val host = params["h"] ?: params["host"] ?: return null
        val code = (params["c"] ?: params["code"] ?: return null)
            .uppercase()
        val port = (params["p"] ?: params["port"])
            ?.toIntOrNull() ?: LOCAL_JAM_DEFAULT_PORT
        return validInvite(host, port, code)
    }

    // Forma dictada: «IP:puerto CÓDIGO», «IP CÓDIGO» o con
    // separadores , ; / entre medias.
    val tokens = text
        .replace(',', ' ').replace(';', ' ')
        .split(Regex("\\s+"))
        .map { it.trim().trim('/') }
        .filter { it.isNotEmpty() }
    if (tokens.size < 2) return null
    val code = tokens.last().uppercase()
    val hostPort = tokens.first()
    val host = hostPort.substringBefore(':')
    val port = hostPort.substringAfter(':', "")
        .toIntOrNull() ?: LOCAL_JAM_DEFAULT_PORT
    return validInvite(host, port, code)
}

private fun validInvite(
    host: String,
    port: Int,
    code: String
): LocalJamInvite? {
    if (!isPrivateLanIpv4(host)) return null
    if (port !in 1024..65535) return null
    if (!localJamCodeRegex.matches(code)) return null
    // CUBA/INTERNACIONAL son estaciones, no salas locales.
    if (code == "CUBA" || code == "INTERNACIONAL") return null
    return LocalJamInvite(host, port, code)
}

/**
 * ¿Parece un intento de Jam local mal tecleado? Sirve para dar
 * el error con salida en vez de tratarlo como código de
 * internet: lleva una IP, «jamlocal» o dos trozos con código.
 */
fun looksLikeLocalJamInvite(input: String): Boolean {
    val text = input.trim()
    if (text.contains("jamlocal", ignoreCase = true)) return true
    val first = text.split(Regex("[\\s,;]+"))
        .firstOrNull()?.substringBefore(':') ?: return false
    return isIpv4(first)
}
