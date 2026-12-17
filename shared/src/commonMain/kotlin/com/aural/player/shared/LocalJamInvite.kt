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
    val pin: String? = null,
    /**
     * Huella efímera del anfitrión de ESTA sala (hex, ver
     * [normalizeLocalJamFingerprint]): el QR la lleva para
     * verificar al anfitrión antes de enviar nombre, PIN
     * o identidad. Null en invitaciones viejas.
     */
    val fingerprint: String? = null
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
            (pin?.let { "&k=$it" } ?: "") +
            (fingerprint?.let { "&f=$it" } ?: "")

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
        val fingerprint = normalizeLocalJamFingerprint(
            params["f"] ?: params["fingerprint"]
        )
        return validInvite(host, port, code, pin, fingerprint)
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
    pin: String? = null,
    fingerprint: String? = null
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
    return LocalJamInvite(host, port, code, pin, fingerprint)
}

/**
 * Huella efímera del anfitrión: hex de 16 a 64 caracteres
 * (el anfitrión manda 32). Se normaliza a minúsculas; lo
 * que no encaja no es huella y se descarta, nunca se
 * «arregla» a otra.
 */
fun normalizeLocalJamFingerprint(text: String?): String? {
    val clean = text?.trim()?.lowercase() ?: return null
    if (clean.length !in 16..64) return null
    if (!clean.all { it in '0'..'9' || it in 'a'..'f' }) {
        return null
    }
    return clean
}

/** Huella corta para enseñar y comparar a ojo: AB12-CD34. */
fun shortLocalJamFingerprint(fingerprint: String?): String? {
    val clean = normalizeLocalJamFingerprint(fingerprint)
        ?: return null
    val head = clean.take(8).uppercase()
    return head.take(4) + "-" + head.drop(4)
}

/**
 * Prueba del PIN sin enviarlo en claro: hash del PIN atado
 * al desafío (nonce) de esta conexión y a la huella del
 * anfitrión. Reutilizarla contra otro anfitrión u otra
 * conexión no sirve (nonce y huella cambian). Ojo honesto:
 * 4 cifras se pueden probar todas contra una prueba
 * capturada; la defensa contra una sala falsa es comparar
 * la huella con la pantalla del anfitrión (o el QR, que la
 * lleva) ANTES de teclear, no esta prueba sola.
 */
fun localJamPinProof(
    pin: String,
    nonce: String,
    fingerprint: String
): String = TranslationPlatform.sha256Hex(
    "aural-jam-pin-v1|" + pin.trim() + "|" + nonce +
        "|" + fingerprint.lowercase()
)

/**
 * URL de audio de Party local válida: http SOLO a IP
 * privada LAN, puerto explícito y ruta /audio/<token>
 * con token largo. Todo lo demás (IP pública, hostnames,
 * rutas del sistema, credenciales en la URL) se rechaza
 * por código: el cleartext global de Android no manda,
 * manda esta validación.
 */
fun isValidLocalJamAudioUrl(text: String?): Boolean {
    val url = text?.trim() ?: return false
    if (!url.startsWith("http://")) return false
    val rest = url.removePrefix("http://")
    if (rest.contains('@') || rest.contains('?') ||
        rest.contains('#') || rest.contains(' ')
    ) {
        return false
    }
    val slash = rest.indexOf('/')
    if (slash <= 0) return false
    val authority = rest.substring(0, slash)
    val path = rest.substring(slash)
    val host = authority.substringBefore(':')
    val port = authority.substringAfter(':', "")
        .toIntOrNull() ?: return false
    if (!isPrivateLanIpv4(host)) return false
    if (port !in 1024..65535) return false
    if (!path.startsWith("/audio/")) return false
    val token = path.removePrefix("/audio/")
    return token.length in 32..128 &&
        token.all { it in '0'..'9' || it in 'a'..'f' }
}

/**
 * Portada válida según contexto: https siempre; http solo
 * si es LAN privada validada y estamos en Party local
 * ([allowLanHttp]). En online se rechaza todo http
 * recibido, aunque venga del servidor.
 */
fun validJamCoverUrl(
    text: String?,
    allowLanHttp: Boolean
): String? {
    val url = text?.trim()?.takeIf { it.isNotEmpty() }
        ?: return null
    if (url.length > 1000 || url.contains(' ')) return null
    if (url.startsWith("https://")) {
        val host = url.removePrefix("https://")
            .substringBefore('/').substringBefore(':')
        return if (host.isNotBlank() &&
            !host.contains('@')
        ) {
            url
        } else {
            null
        }
    }
    if (!allowLanHttp || !url.startsWith("http://")) {
        return null
    }
    val authority = url.removePrefix("http://")
        .substringBefore('/')
    if (authority.contains('@')) return null
    val host = authority.substringBefore(':')
    val portText = authority.substringAfter(':', "")
    val portOk = portText.isEmpty() ||
        (portText.toIntOrNull() ?: -1) in 1..65535
    return if (isPrivateLanIpv4(host) && portOk) url else null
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
    val listeners: Int,
    /**
     * Huella efímera del anfitrión anunciada por UDP: se
     * enseña en «Cerca de ti» para compararla con la
     * pantalla del anfitrión antes de teclear el PIN, y
     * el desafío de entrada debe traer la misma. Null si
     * el anfitrión es una versión vieja sin huella.
     */
    val fingerprint: String? = null
) {
    val key: String get() = "$host:$port:$code"
}

private fun cleanAnnouncementField(text: String): String =
    text.replace('|', ' ').replace('\n', ' ')
        .replace('\r', ' ').trim().take(60)

/** Anuncio UDP del anfitrión. Formato propio y mínimo:
 *  AURALJAM2|código|puerto|sala|anfitrión|oyentes|huella
 *  La huella es la identidad efímera de esta sala (nunca
 *  el PIN ni el secreto del anfitrión): sirve para que
 *  el invitado compare con la pantalla del anfitrión y
 *  para atar el desafío de entrada a ese anfitrión. */
fun encodeLocalJamAnnouncement(
    code: String,
    port: Int,
    roomName: String,
    hostName: String,
    listeners: Int,
    fingerprint: String? = null
): String = listOf(
    "AURALJAM2",
    cleanAnnouncementField(code).uppercase(),
    port.toString(),
    cleanAnnouncementField(roomName),
    cleanAnnouncementField(hostName),
    listeners.coerceAtLeast(0).toString(),
    normalizeLocalJamFingerprint(fingerprint) ?: ""
).joinToString("|")

/** Lee un anuncio; [fromHost] es la IP real del paquete. */
fun decodeLocalJamAnnouncement(
    text: String,
    fromHost: String
): LocalJamNearbyRoom? {
    if (!isPrivateLanIpv4(fromHost)) return null
    val parts = text.trim().split('|')
    // AURALJAM1 (sin huella) se sigue leyendo: anfitrión
    // viejo, la entrada pide comparar nombre/IP a ojo.
    val known = (parts.size == 6 &&
        parts[0] == "AURALJAM1") ||
        (parts.size == 7 && parts[0] == "AURALJAM2")
    if (!known) return null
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
            ?.coerceAtLeast(0) ?: 0,
        fingerprint = if (parts.size == 7) {
            normalizeLocalJamFingerprint(parts[6])
        } else {
            null
        }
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
