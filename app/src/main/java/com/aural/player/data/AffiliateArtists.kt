// Artistas afiliados (1.6.1): la app solo LEE el catálogo
// público del servidor (GET /artistas por el puente Render,
// con caída al Worker directo) y lo pinta como un perfil de
// artista más. Sin ADMIN_KEY, sin cuentas, sin envíos: seguir
// a un artista vive solo en el teléfono (SettingsStore).
// Caché en disco de la última respuesta buena: sin conexión
// se enseña lo último conocido; si nunca hubo respuesta, la
// sección simplemente no aparece (ni errores ni huecos).
package com.aural.player.data

import android.content.Context
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.concurrent.atomic.AtomicBoolean
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import org.json.JSONObject

/** Canción de un afiliado: suena online desde su canal. */
data class AffiliateSong(
    val titulo: String,
    val youtubeId: String,
    val portadaUrl: String?,
    val esDestacada: Boolean,
    val orden: Int
)

/** Red social del afiliado (tipo del contrato del servidor). */
data class AffiliateRed(
    val tipo: String,
    val url: String,
    val orden: Int
)

/** Novedad del perfil (estreno, concierto, anuncio). */
data class AffiliateNovedad(
    val titulo: String,
    val texto: String,
    val url: String?,
    val fecha: String,
    val orden: Int
)

/** Artista afiliado tal como lo sirve GET /artistas. */
data class AffiliateArtist(
    val id: String,
    val nombre: String,
    val genero: String,
    val bioCorta: String,
    val bio: String,
    val fotoUrl: String?,
    val bannerUrl: String?,
    val ciudad: String,
    val pais: String,
    val paisCodigo: String,
    val verificado: Boolean,
    val orden: Int,
    val canciones: List<AffiliateSong>,
    val redes: List<AffiliateRed>,
    val fotos: List<String>,
    val novedades: List<AffiliateNovedad>
) {
    /** La destacada elegida en el admin, o la primera. */
    val destacada: AffiliateSong?
        get() = canciones.firstOrNull { it.esDestacada }
            ?: canciones.firstOrNull()

    /**
     * Huella de «hay algo nuevo»: canciones + novedades. Si
     * cambia desde la última visita a un seguido, su tarjeta
     * lleva punto teal en Inicio.
     */
    val signature: String
        get() = (canciones.map { it.youtubeId } +
            novedades.map { it.titulo + "|" + it.fecha })
            .joinToString(",").hashCode().toString()
}

/** Enlace web compartido del perfil afiliado. */
fun affiliateShareUrl(slug: String): String =
    "https://auralplayer.onrender.com/artista/$slug"

/** Clave local de «seguir» para un afiliado. */
fun affiliateFollowKey(slug: String): String = "afiliado:$slug"

/**
 * Bandera emoji desde el código ISO de país (CU -> 🇨🇺).
 * Código raro o vacío: sin bandera, nunca un invento.
 */
fun flagEmoji(paisCodigo: String): String {
    val code = paisCodigo.trim().uppercase()
    if (code.length != 2 || !code.all { it in 'A'..'Z' }) return ""
    val base = 0x1F1E6
    val first = Character.toChars(base + (code[0] - 'A'))
    val second = Character.toChars(base + (code[1] - 'A'))
    return String(first) + String(second)
}

/**
 * Nombre normalizado para emparejar afiliado/online/local:
 * minúsculas, sin tildes, sin «feat.» ni signos.
 */
fun normalizeArtistName(name: String): String {
    val withoutFeat = name.lowercase()
        .substringBefore(" feat")
        .substringBefore(" ft.")
        .substringBefore(" (")
    val decomposed = Normalizer.normalize(
        withoutFeat, Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
    return decomposed.replace(Regex("[^a-z0-9 ]"), " ")
        .replace(Regex("\\s+"), " ").trim()
}

/** Afiliado que coincide por nombre, o null. Sin duplicar. */
fun matchAffiliate(
    artists: List<AffiliateArtist>,
    name: String
): AffiliateArtist? {
    val key = normalizeArtistName(name)
    if (key.isBlank()) return null
    return artists.firstOrNull {
        normalizeArtistName(it.nombre) == key
    }
}

/**
 * Cliente + caché de afiliados. Una sola petición en vuelo,
 * sin polling: al abrir la app como máximo cada 6 h y al
 * abrir un perfil si el dato tiene más de 1 h (con
 * ?fresco=1 para saltar la caché del puente).
 */
object AffiliateArtistsRepository {

    private const val WEB_URL =
        "https://auralplayer.onrender.com/artistas"
    private const val DIRECT_URL =
        "https://aural-radio-server.feisbucfalzo.workers.dev/artistas"
    private const val CACHE_FILE = "artistas_afiliados_cache.json"

    const val MAX_AGE_APP_MS: Long = 6L * 60L * 60L * 1000L
    const val MAX_AGE_PROFILE_MS: Long = 60L * 60L * 1000L

    private val scope = CoroutineScope(
        SupervisorJob() + Dispatchers.IO
    )
    private val loading = AtomicBoolean(false)

    private val _artists =
        MutableStateFlow<List<AffiliateArtist>>(emptyList())
    val artists: StateFlow<List<AffiliateArtist>> =
        _artists.asStateFlow()

    @Volatile
    private var fetchedAtMs: Long = 0L

    @Volatile
    private var cacheLoaded: Boolean = false

    /**
     * Pinta primero lo cacheado en disco (si hay) y refresca
     * solo si el dato es más viejo que [maxAgeMs]. Silencioso
     * siempre: un fallo deja lo que ya se enseñaba.
     */
    fun ensureLoaded(
        context: Context,
        maxAgeMs: Long = MAX_AGE_APP_MS,
        fresco: Boolean = false
    ) {
        val appContext = context.applicationContext
        scope.launch {
            try {
                if (!cacheLoaded) {
                    readCache(appContext)?.let { (list, atMs) ->
                        _artists.value = list
                        fetchedAtMs = atMs
                    }
                    cacheLoaded = true
                }
                val age = System.currentTimeMillis() - fetchedAtMs
                if (!fresco && fetchedAtMs > 0L && age < maxAgeMs) {
                    return@launch
                }
                if (!loading.compareAndSet(false, true)) {
                    return@launch
                }
                try {
                    val suffix = if (fresco) "?fresco=1" else ""
                    val payload = fetch(WEB_URL + suffix)
                        ?: fetch(DIRECT_URL + suffix)
                    if (payload != null) {
                        val parsed = parseAffiliateArtists(payload)
                        if (parsed != null) {
                            _artists.value = parsed
                            fetchedAtMs = System.currentTimeMillis()
                            writeCache(
                                appContext, payload, fetchedAtMs
                            )
                        }
                    }
                } finally {
                    loading.set(false)
                }
            } catch (_: Exception) {
                // Sin datos nuevos: se queda lo cacheado.
            }
        }
    }

    private fun fetch(url: String): String? {
        var connection: HttpURLConnection? = null
        return try {
            connection = URL(url).openConnection()
                as HttpURLConnection
            connection.connectTimeout = 8_000
            connection.readTimeout = 10_000
            connection.setRequestProperty(
                "User-Agent", "AuralPlayer"
            )
            connection.setRequestProperty(
                "Accept", "application/json"
            )
            if (connection.responseCode !in 200..299) {
                return null
            }
            val bytes = connection.inputStream.use {
                it.readBytes()
            }
            // Tope sano: el catálogo es pequeño; algo enorme
            // no es el contrato y no se parsea.
            if (bytes.size > 1_048_576) return null
            String(bytes, Charsets.UTF_8)
        } catch (_: Exception) {
            null
        } finally {
            connection?.disconnect()
        }
    }

    private fun cacheFile(context: Context): File =
        File(context.filesDir, CACHE_FILE)

    private fun readCache(
        context: Context
    ): Pair<List<AffiliateArtist>, Long>? {
        return try {
            val file = cacheFile(context)
            if (!file.exists()) return null
            val wrapper = JSONObject(
                file.readText(Charsets.UTF_8)
            )
            val payload = wrapper.optString("payload")
            val atMs = wrapper.optLong("fetchedAtMs")
            if (payload.isBlank()) return null
            val parsed = parseAffiliateArtists(payload)
                ?: return null
            parsed to atMs
        } catch (_: Exception) {
            null
        }
    }

    private fun writeCache(
        context: Context,
        payload: String,
        atMs: Long
    ) {
        try {
            val wrapper = JSONObject()
                .put("fetchedAtMs", atMs)
                .put("payload", payload)
            cacheFile(context).writeText(
                wrapper.toString(), Charsets.UTF_8
            )
        } catch (_: Exception) {
            // La caché es un extra: si no se puede guardar,
            // la sesión sigue con lo ya pintado.
        }
    }
}

/** Bool del contrato: acepta true/false y 1/0. */
private fun JSONObject.optBoolFlexible(key: String): Boolean {
    if (!has(key) || isNull(key)) return false
    return when (val value = opt(key)) {
        is Boolean -> value
        is Number -> value.toInt() != 0
        is String -> value == "1" ||
            value.equals("true", ignoreCase = true)
        else -> false
    }
}

private fun JSONObject.optText(key: String): String {
    if (!has(key) || isNull(key)) return ""
    return optString(key).trim()
}

private fun JSONObject.optUrl(key: String): String? =
    optText(key).takeIf {
        it.startsWith("https://") || it.startsWith("http://")
    }

/**
 * Parsea el contrato de GET /artistas. Devuelve null si el
 * cuerpo no es el contrato (para no pisar una caché buena
 * con basura); lista vacía es válida (sin afiliados activos
 * la sección no existe).
 */
fun parseAffiliateArtists(
    payload: String
): List<AffiliateArtist>? {
    return try {
        val root = JSONObject(payload)
        val array = root.optJSONArray("artistas") ?: return null
        val artists = mutableListOf<AffiliateArtist>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            // Solo activos: el servidor ya filtra, pero la app
            // no enseña un oculto aunque venga en la respuesta.
            if (obj.has("activo") &&
                !obj.optBoolFlexible("activo")
            ) {
                continue
            }
            val id = obj.optText("id")
            val nombre = obj.optText("nombre")
            if (id.isBlank() || nombre.isBlank()) continue

            val canciones = mutableListOf<AffiliateSong>()
            val cancionesArray = obj.optJSONArray("canciones")
            if (cancionesArray != null) {
                for (j in 0 until cancionesArray.length()) {
                    val song = cancionesArray.optJSONObject(j)
                        ?: continue
                    val titulo = song.optText("titulo")
                    val youtubeId = song.optText("youtube_id")
                    if (titulo.isBlank() || youtubeId.isBlank()) {
                        continue
                    }
                    canciones += AffiliateSong(
                        titulo = titulo,
                        youtubeId = youtubeId,
                        portadaUrl = song.optUrl("portada_url"),
                        esDestacada =
                            song.optBoolFlexible("es_destacada"),
                        orden = song.optInt("orden", j)
                    )
                }
            }

            val redes = mutableListOf<AffiliateRed>()
            val redesArray = obj.optJSONArray("redes")
            if (redesArray != null) {
                for (j in 0 until redesArray.length()) {
                    val red = redesArray.optJSONObject(j)
                        ?: continue
                    val url = red.optUrl("url") ?: continue
                    redes += AffiliateRed(
                        tipo = red.optText("tipo")
                            .lowercase().ifBlank { "web" },
                        url = url,
                        orden = red.optInt("orden", j)
                    )
                }
            }

            val fotos = mutableListOf<Pair<Int, String>>()
            val fotosArray = obj.optJSONArray("fotos")
            if (fotosArray != null) {
                for (j in 0 until fotosArray.length()) {
                    val foto = fotosArray.optJSONObject(j)
                        ?: continue
                    val url = foto.optUrl("foto_url") ?: continue
                    fotos += foto.optInt("orden", j) to url
                }
            }

            val novedades = mutableListOf<AffiliateNovedad>()
            val novedadesArray = obj.optJSONArray("novedades")
            if (novedadesArray != null) {
                for (j in 0 until novedadesArray.length()) {
                    val novedad = novedadesArray.optJSONObject(j)
                        ?: continue
                    if (novedad.has("activo") &&
                        !novedad.optBoolFlexible("activo")
                    ) {
                        continue
                    }
                    val titulo = novedad.optText("titulo")
                    if (titulo.isBlank()) continue
                    novedades += AffiliateNovedad(
                        titulo = titulo,
                        texto = novedad.optText("texto"),
                        url = novedad.optUrl("url"),
                        fecha = novedad.optText("fecha"),
                        orden = novedad.optInt("orden", j)
                    )
                }
            }

            artists += AffiliateArtist(
                id = id,
                nombre = nombre,
                genero = obj.optText("genero"),
                bioCorta = obj.optText("bio_corta"),
                bio = obj.optText("bio"),
                fotoUrl = obj.optUrl("foto_url"),
                bannerUrl = obj.optUrl("banner_url"),
                ciudad = obj.optText("ciudad"),
                pais = obj.optText("pais"),
                paisCodigo = obj.optText("pais_codigo")
                    .uppercase(),
                verificado = obj.optBoolFlexible("verificado"),
                orden = obj.optInt("orden", i),
                canciones = canciones.sortedBy { it.orden },
                redes = redes.sortedBy { it.orden },
                fotos = fotos.sortedBy { it.first }
                    .map { it.second },
                novedades = novedades.sortedBy { it.orden }
            )
        }
        artists.sortedWith(
            compareBy<AffiliateArtist> { it.orden }
                .thenBy { it.nombre.lowercase() }
        )
    } catch (_: Exception) {
        null
    }
}

/**
 * Enriquecimiento de un perfil local/online desde su canal
 * de YouTube (lo que la búsqueda de canales ya resuelve sin
 * claves: avatar, descripción, suscriptores, verificado).
 * Cacheado en disco por artista: máximo una petición al día.
 * Sin fuente real no hay bloque: nunca se inventa bio/género.
 */
data class ArtistEnrichment(
    val channelUrl: String,
    val avatarUrl: String?,
    val description: String,
    val subscriberCount: Long,
    val verified: Boolean,
    val fetchedAtMs: Long
)

object ArtistEnrichmentCache {

    const val MAX_AGE_MS: Long = 24L * 60L * 60L * 1000L

    private fun fileFor(context: Context, key: String): File {
        val safe = key.lowercase()
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-').take(48).ifBlank { "artista" }
        val hash = key.hashCode().toUInt().toString(16)
        val dir = File(context.filesDir, "artist_enrichment")
        return File(dir, "$safe-$hash.json")
    }

    fun read(context: Context, key: String): ArtistEnrichment? {
        return try {
            val file = fileFor(context, key)
            if (!file.exists()) return null
            val obj = JSONObject(file.readText(Charsets.UTF_8))
            ArtistEnrichment(
                channelUrl = obj.optString("channelUrl"),
                avatarUrl = obj.optString("avatarUrl")
                    .takeIf { it.isNotBlank() },
                description = obj.optString("description"),
                subscriberCount = obj.optLong("subscriberCount"),
                verified = obj.optBoolean("verified"),
                fetchedAtMs = obj.optLong("fetchedAtMs")
            )
        } catch (_: Exception) {
            null
        }
    }

    fun write(
        context: Context,
        key: String,
        enrichment: ArtistEnrichment
    ) {
        try {
            val file = fileFor(context, key)
            file.parentFile?.mkdirs()
            val obj = JSONObject()
                .put("channelUrl", enrichment.channelUrl)
                .put("avatarUrl", enrichment.avatarUrl ?: "")
                .put("description", enrichment.description)
                .put(
                    "subscriberCount",
                    enrichment.subscriberCount
                )
                .put("verified", enrichment.verified)
                .put("fetchedAtMs", enrichment.fetchedAtMs)
            file.writeText(obj.toString(), Charsets.UTF_8)
        } catch (_: Exception) {
            // Extra opcional: sin caché se reintenta mañana.
        }
    }

    /** «No es este artista»: lo bajado se borra de verdad. */
    fun delete(context: Context, key: String) {
        try {
            fileFor(context, key).delete()
        } catch (_: Exception) {
            // Nada que borrar.
        }
    }
}
