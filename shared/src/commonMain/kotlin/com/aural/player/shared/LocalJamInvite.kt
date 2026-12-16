// Jam local: invitación de unión (IP local + puerto + código
// de sala + código de confirmación de 4 cifras).
//
// Camino normal (2026-12-15, pedido de Dahel): nadie teclea
// IP ni puerto. El anfitrión anuncia su sala por broadcast
// UDP en la red local (ver LocalJamDiscovery en Android: más
// fiable que NSD/mDNS en hotspot, donde muchos teléfonos
// filtran multicast), el invitado la ve en «Cerca de ti»
// dentro de la app y solo teclea el código de confirmación
// que enseña la pantalla del anfitrión. El anuncio lleva el
// código de sala (identificador público de la sala, como su
// nombre) pero NUNCA el de confirmación: sin esas 4 cifras
// el servidor del anfitrión rechaza la entrada, con intentos
// limitados por IP, y el código rota al entrar un invitado
// nuevo y cada 10 minutos (un solo uso por persona nueva;
// quien ya entró reconecta sin volver a teclearlo).
//
// Respaldo, aceptado al teclear o pegar:
// - QR / enlace: aural://jamlocal?h=192.168.1.5&p=47821&c=ABC123&k=1234
//   (escanearlo con la cámara del sistema abre Aural y entra,
//   confirmación incluida; sin escáner ni permiso de cámara)
// - Dictada: «192.168.1.5:47821 ABC123 1234»
// - Sin puerto: «192.168.1.5 ABC123 1234» (puerto por defecto)
package com.aural.player.shared

/** Puerto fijo documentado de Jam local; si está ocupado el
 *  anfitrión usa otro libre y la invitación lleva el real. */
const val LOCAL_JAM_DEFAULT_PORT: Int = 47821

/** Puerto UDP del anuncio «Cerca de ti» en la red local. */
const val LOCAL_JAM_DISCOVERY_PORT: Int = 47822

/** Invitación Jam local ya parseada. */
data class LocalJamInvite(
    val host: String,
    val port: Int,
    val code: String,
    /** Código de confirmación de 4 cifras; null solo en
     *  invitaciones viejas sin él (el anfitrión lo pedirá). */
    val pin: String? = null
) {
    /** Forma dictable/tecleable que enseña el anfitrión. */
    val typedText: String
        get() = if (pin != null) {
            "$host:$port $code $pin"
        } else {
            "$host:$port $code"
        }

    /** Forma QR/enlace que abre la app al escanear. */
    val qrText: String
        get() = "aural://jamlocal?h=$host&p=$port&c=$code" +
            (pin?.let { "&k=$it" } ?: "")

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
        val pin = params["k"] ?: params["pin"]
        return validInvite(host, port, code, pin)
    }

    // Forma dictada: «IP:puerto CÓDIGO», «IP CÓDIGO» o con
    // separadores , ; / entre medias.
    val tokens = text
        .replace(',', ' ').replace(';', ' ')
        .split(Regex("\\s+"))
        .map { it.trim().trim('/') }
        .filter { it.isNotEmpty() }
    if (tokens.size < 2) return null
    // Con confirmación: «IP:puerto CÓDIGO 1234». Sin ella
    // (invitación vieja): «IP:puerto CÓDIGO».
    val pin = tokens.last().takeIf {
        tokens.size >= 3 && it.length == 4 &&
            it.all { ch -> ch.isDigit() }
    }
    val code = (if (pin != null) {
        tokens[tokens.size - 2]
    } else {
        tokens.last()
    }).uppercase()
    val hostPort = tokens.first()
    val host = hostPort.substringBefore(':')
    val port = hostPort.substringAfter(':', "")
        .toIntOrNull() ?: LOCAL_JAM_DEFAULT_PORT
    return validInvite(host, port, code, pin)
}

private fun validInvite(
    host: String,
    port: Int,
    code: String,
    pin: String? = null
): LocalJamInvite? {
    if (!isPrivateLanIpv4(host)) return null
    if (port !in 1024..65535) return null
    if (!localJamCodeRegex.matches(code)) return null
    if (pin != null && !(pin.length == 4 &&
            pin.all { it.isDigit() })
    ) {
        return null
    }
    // CUBA/INTERNACIONAL son estaciones, no salas locales.
    if (code == "CUBA" || code == "INTERNACIONAL") return null
    return LocalJamInvite(host, port, code, pin)
}

/**
 * Sala Jam local vista en la red («Cerca de ti»). La IP sale
 * del paquete UDP que la anunció, nunca del contenido: un
 * anuncio no puede mandar a nadie a otra IP. Sin código de
 * confirmación a propósito (ver cabecera del archivo).
 */
data class LocalJamNearbyRoom(
    val host: String,
    val port: Int,
    val code: String,
    val roomName: String,
    val hostName: String,
    val listeners: Int
) {
    val key: String get() = "$host:$port:$code"
}

private fun cleanAnnouncementField(text: String): String =
    text.replace('|', ' ').replace('\n', ' ')
        .replace('\r', ' ').trim().take(60)

/** Anuncio UDP del anfitrión. Formato propio y mínimo:
 *  AURALJAM1|código|puerto|sala|anfitrión|oyentes */
fun encodeLocalJamAnnouncement(
    code: String,
    port: Int,
    roomName: String,
    hostName: String,
    listeners: Int
): String = listOf(
    "AURALJAM1",
    cleanAnnouncementField(code).uppercase(),
    port.toString(),
    cleanAnnouncementField(roomName),
    cleanAnnouncementField(hostName),
    listeners.coerceAtLeast(0).toString()
).joinToString("|")

/** Lee un anuncio; [fromHost] es la IP real del paquete. */
fun decodeLocalJamAnnouncement(
    text: String,
    fromHost: String
): LocalJamNearbyRoom? {
    if (!isPrivateLanIpv4(fromHost)) return null
    val parts = text.trim().split('|')
    if (parts.size != 6 || parts[0] != "AURALJAM1") return null
    val code = parts[1].uppercase()
    val port = parts[2].toIntOrNull() ?: return null
    if (port !in 1024..65535) return null
    if (!localJamCodeRegex.matches(code)) return null
    if (code == "CUBA" || code == "INTERNACIONAL") return null
    return LocalJamNearbyRoom(
        host = fromHost,
        port = port,
        code = code,
        roomName = cleanAnnouncementField(parts[3])
            .ifBlank { "Sala $code" },
        hostName = cleanAnnouncementField(parts[4]),
        listeners = parts[5].toIntOrNull()
            ?.coerceAtLeast(0) ?: 0
    )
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
