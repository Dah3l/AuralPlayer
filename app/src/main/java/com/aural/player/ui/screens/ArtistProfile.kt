// Perfil de artista por capas (1.6.1): la MISMA casa para
// afiliado, online/YouTube y local, sobre el esqueleto de
// DetailScreen/DetailHeader. Cada capa enseña lo que tiene
// y oculta lo que no, sin huecos ni datos inventados:
//  - Afiliado: datos curados del servidor + insignia teal.
//  - Online: avatar/descripción/suscriptores/verificado del
//    canal que ya resuelve la búsqueda; si coincide con un
//    afiliado se enriquece con lo curado, sin duplicar.
//  - Local: lo del usuario manda (foto/nombre), lo local
//    rellena (destacada más escuchada, dato de escucha) e
//    internet enriquece opcional y cacheado, con
//    «No es este artista» que no se vuelve a bajar.
package com.aural.player.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.aural.player.AuralViewModel
import com.aural.player.data.AffiliateArtist
import com.aural.player.data.AffiliateArtistsRepository
import com.aural.player.data.AffiliateNovedad
import com.aural.player.data.AffiliateRed
import com.aural.player.data.ArtistEnrichment
import com.aural.player.data.ArtistEnrichmentCache
import com.aural.player.data.Song
import com.aural.player.data.affiliateFollowKey
import com.aural.player.data.affiliateShareUrl
import com.aural.player.data.flagEmoji
import com.aural.player.data.matchAffiliate
import com.aural.player.data.normalizeArtistName
import com.aural.player.ui.components.formatDuration
import com.aural.player.youtube.YTResult
import com.aural.player.youtube.YouTubeManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Teal de afiliado/seguir: el mismo de la marca. */
internal val AffiliateTeal = Color(0xFF2ED3B7)
private val AffiliateTealDark = Color(0xFF06302A)

/**
 * Bandera de Cuba dibujada en Canvas (franjas, triángulo y
 * estrella como punto): nítida en chips pequeños sin cargar
 * ninguna imagen. El resto de países va con su emoji.
 */
@Composable
internal fun CubaFlag(modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .size(width = 22.dp, height = 15.dp)
            .clip(RoundedCornerShape(3.dp))
    ) {
        val stripeH = size.height / 5f
        for (i in 0 until 5) {
            drawRect(
                color = if (i % 2 == 0) {
                    Color(0xFF002A8F)
                } else {
                    Color.White
                },
                topLeft = Offset(0f, i * stripeH),
                size = androidx.compose.ui.geometry.Size(
                    size.width, stripeH + 1f
                )
            )
        }
        val triangle = Path().apply {
            moveTo(0f, 0f)
            lineTo(size.width * 0.42f, size.height / 2f)
            lineTo(0f, size.height)
            close()
        }
        drawPath(triangle, Color(0xFFCF142B))
        drawCircle(
            color = Color.White,
            radius = size.height * 0.11f,
            center = Offset(size.width * 0.14f, size.height / 2f)
        )
    }
}

/** Bandera + país (vectorial si es Cuba, emoji si no). */
@Composable
internal fun CountryFlag(
    pais: String,
    paisCodigo: String,
    textColor: Color
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (paisCodigo.equals("CU", ignoreCase = true)) {
            CubaFlag()
            Spacer(Modifier.width(6.dp))
        } else {
            val emoji = flagEmoji(paisCodigo)
            if (emoji.isNotEmpty()) {
                Text(emoji)
                Spacer(Modifier.width(6.dp))
            }
        }
        if (pais.isNotBlank()) {
            Text(
                text = pais,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = textColor,
                maxLines = 1
            )
        }
    }
}

/** Chip de infografía del perfil/tarjeta. */
@Composable
internal fun ArtistInfoChip(
    text: String,
    onDark: Boolean = true,
    teal: Boolean = false
) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = when {
            teal -> AffiliateTealDark
            onDark -> Color.White
            else -> MaterialTheme.colorScheme.onSurface
        },
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                when {
                    teal -> AffiliateTeal
                    onDark -> Color.White.copy(alpha = 0.18f)
                    else -> MaterialTheme.colorScheme
                        .surfaceContainerHigh
                }
            )
            .padding(horizontal = 10.dp, vertical = 5.dp)
    )
}

/**
 * Infografías del artista (corrección de Dahel): insignia
 * de afiliada/o, género, bandera+país, nº de canciones,
 * redes, verificado y suscriptores, solo lo que conste.
 */
@Composable
internal fun ArtistInfoChips(
    genero: String = "",
    pais: String = "",
    paisCodigo: String = "",
    ciudad: String = "",
    songCount: Int = 0,
    redesCount: Int = 0,
    verificado: Boolean = false,
    afiliado: Boolean = false,
    subscriberCount: Long = 0L,
    onDark: Boolean = true
) {
    Row(
        modifier = Modifier.horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (afiliado) {
            ArtistInfoChip(
                text = "★ Artista afiliada/o",
                onDark = onDark,
                teal = true
            )
        }
        if (genero.isNotBlank()) {
            ArtistInfoChip(genero, onDark = onDark)
        }
        if (pais.isNotBlank() || paisCodigo.isNotBlank()) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(50))
                    .background(
                        if (onDark) {
                            Color.White.copy(alpha = 0.18f)
                        } else {
                            MaterialTheme.colorScheme
                                .surfaceContainerHigh
                        }
                    )
                    .padding(horizontal = 10.dp, vertical = 5.dp)
            ) {
                CountryFlag(
                    pais = listOf(ciudad, pais)
                        .filter { it.isNotBlank() }
                        .joinToString(", "),
                    paisCodigo = paisCodigo,
                    textColor = if (onDark) {
                        Color.White
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
        }
        if (songCount > 0) {
            ArtistInfoChip(
                text = if (songCount == 1) {
                    "1 canción"
                } else {
                    "$songCount canciones"
                },
                onDark = onDark
            )
        }
        if (redesCount > 0) {
            ArtistInfoChip(
                text = if (redesCount == 1) {
                    "1 red"
                } else {
                    "$redesCount redes"
                },
                onDark = onDark
            )
        }
        if (subscriberCount > 0) {
            ArtistInfoChip(
                text = "${formatSubscribers(subscriberCount)} " +
                    "suscriptores",
                onDark = onDark
            )
        }
        if (verificado) {
            ArtistInfoChip("✓ Verificado", onDark = onDark)
        }
    }
}

/** 1234 -> «1,2 mil»; 1234567 -> «1,2 M». */
internal fun formatSubscribers(count: Long): String {
    fun oneDecimal(value: Double): String =
        String.format(java.util.Locale.US, "%.1f", value)
            .replace(".", ",")
            .removeSuffix(",0")
    return when {
        count >= 1_000_000L -> oneDecimal(count / 1_000_000.0) + " M"
        count >= 1_000L -> oneDecimal(count / 1_000.0) + " mil"
        else -> count.toString()
    }
}

/** Línea de identidad bajo el nombre: género · bandera país. */
internal fun artistIdentityLine(
    genero: String,
    pais: String,
    paisCodigo: String,
    ciudad: String = "",
    fallback: String = "Artista"
): String {
    val place = listOf(
        ciudad,
        listOf(flagEmoji(paisCodigo), pais)
            .filter { it.isNotBlank() }.joinToString(" ")
    ).filter { it.isNotBlank() }.joinToString(", ")
    val parts = listOf(genero, place)
        .filter { it.isNotBlank() }
    return if (parts.isEmpty()) fallback
    else parts.joinToString(" · ")
}

/**
 * Seguir (local, teal al seguir, con feedback) + Compartir,
 * en la fila de botones del perfil con cuerpo de 52 dp.
 */
@Composable
internal fun FollowShareActions(
    viewModel: AuralViewModel,
    followKey: String,
    artistName: String,
    shareText: String
) {
    val followed by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val isFollowing = followKey in followed
    val context = LocalContext.current
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isFollowing) {
                        AffiliateTeal
                    } else {
                        MaterialTheme.colorScheme
                            .surfaceContainerHigh
                    }
                )
                .border(
                    1.dp,
                    if (isFollowing) {
                        AffiliateTeal
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    RoundedCornerShape(16.dp)
                )
                .clickable {
                    viewModel.setArtistFollowed(
                        followKey, !isFollowing
                    )
                    viewModel.playback.showMessage(
                        if (!isFollowing) {
                            "Siguiendo a $artistName"
                        } else {
                            "Ya no sigues a $artistName"
                        }
                    )
                }
                .padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (isFollowing) {
                    Icons.Rounded.Check
                } else {
                    Icons.Rounded.Add
                },
                contentDescription = null,
                tint = if (isFollowing) {
                    AffiliateTealDark
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = if (isFollowing) "Siguiendo" else "Seguir",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (isFollowing) {
                    AffiliateTealDark
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
        }
        IconButton(
            onClick = {
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, shareText)
                }
                context.startActivity(
                    Intent.createChooser(
                        intent, "Compartir artista"
                    )
                )
            },
            modifier = Modifier
                .size(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceContainerHigh
                )
                .border(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant,
                    RoundedCornerShape(16.dp)
                )
        ) {
            Icon(
                Icons.Rounded.Share,
                contentDescription = "Compartir",
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** Iniciales suaves por red, sin logos de colores chillones. */
private fun redLabel(tipo: String): String = when (tipo) {
    "instagram" -> "IG"
    "youtube" -> "YT"
    "tiktok" -> "TT"
    "facebook" -> "FB"
    "x" -> "X"
    "telegram" -> "TG"
    "whatsapp_canal" -> "WA"
    "spotify" -> "SP"
    "apple_music" -> "AM"
    else -> "🌐"
}

private fun redName(tipo: String): String = when (tipo) {
    "instagram" -> "Instagram"
    "youtube" -> "YouTube"
    "tiktok" -> "TikTok"
    "facebook" -> "Facebook"
    "x" -> "X"
    "telegram" -> "Telegram"
    "whatsapp_canal" -> "Canal de WhatsApp"
    "spotify" -> "Spotify"
    "apple_music" -> "Apple Music"
    else -> "Web"
}

/** Fila de redes en círculos suaves; toque abre fuera. */
@Composable
internal fun ArtistRedesRow(redes: List<AffiliateRed>) {
    if (redes.isEmpty()) return
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        redes.forEach { red ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable {
                    try {
                        context.startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(red.url)
                            )
                        )
                    } catch (_: Exception) {
                        // Sin app que abra el enlace: no pasa nada.
                    }
                }
            ) {
                Box(
                    Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(
                            MaterialTheme.colorScheme
                                .surfaceContainerHigh
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme
                                .outlineVariant,
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = redLabel(red.tipo),
                        style = MaterialTheme.typography
                            .labelLarge,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = redName(red.tipo),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
    }
}

/** Bio corta visible y «ver más» si hay larga. Sin bio, nada. */
@Composable
internal fun ArtistBioBlock(bioCorta: String, bio: String) {
    val short = bioCorta.ifBlank { bio }
    if (short.isBlank()) return
    var expanded by remember(bioCorta, bio) {
        mutableStateOf(false)
    }
    val hasMore = bio.isNotBlank() && bio != short
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(16.dp)
    ) {
        Text(
            text = if (expanded && hasMore) bio else short,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = TextOverflow.Ellipsis
        )
        if (hasMore || short.length > 220) {
            TextButton(
                onClick = { expanded = !expanded },
                contentPadding = PaddingValues(0.dp)
            ) {
                Text(if (expanded) "Ver menos" else "Ver más")
            }
        }
    }
}

/** Canción destacada en tarjeta grande antes de la lista. */
@Composable
internal fun ArtistFeaturedCard(
    song: Song,
    label: String,
    onPlay: () -> Unit
) {
    val context = LocalContext.current
    val cover = song.albumArtLargeUri ?: song.albumArtUri
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                AffiliateTeal.copy(alpha = 0.55f),
                RoundedCornerShape(20.dp)
            )
            .clickable { onPlay() }
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(84.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    MaterialTheme.colorScheme.surfaceVariant
                ),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
                    .copy(alpha = 0.5f),
                modifier = Modifier.size(36.dp)
            )
            if (!cover.isNullOrBlank()) {
                AsyncImage(
                    model = remember(cover) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(cover))
                            .size(360)
                            .diskCacheKey(cover)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = AffiliateTeal
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = song.artist +
                    if (song.durationMs > 0) {
                        " · " + formatDuration(song.durationMs)
                    } else {
                        ""
                    },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        IconButton(
            onClick = onPlay,
            modifier = Modifier
                .size(52.dp)
                .background(AffiliateTeal, CircleShape)
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "Reproducir destacada",
                tint = AffiliateTealDark,
                modifier = Modifier.size(28.dp)
            )
        }
    }
}

/** Novedades del perfil, solo si hay datos. */
@Composable
internal fun ArtistNovedadesBlock(
    novedades: List<AffiliateNovedad>
) {
    if (novedades.isEmpty()) return
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "Novedades",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        novedades.forEach { novedad ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        MaterialTheme.colorScheme
                            .surfaceContainerLow
                    )
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
                    .then(
                        if (novedad.url != null) {
                            Modifier.clickable {
                                try {
                                    context.startActivity(
                                        Intent(
                                            Intent.ACTION_VIEW,
                                            Uri.parse(novedad.url)
                                        )
                                    )
                                } catch (_: Exception) {
                                    // Sin app para el enlace.
                                }
                            }
                        } else {
                            Modifier
                        }
                    )
                    .padding(16.dp)
            ) {
                if (novedad.fecha.isNotBlank()) {
                    Text(
                        text = novedad.fecha,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = AffiliateTeal
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    text = novedad.titulo,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (novedad.texto.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = novedad.texto,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Galería deslizable, solo si hay fotos. */
@Composable
internal fun ArtistGalleryRow(fotos: List<String>) {
    if (fotos.isEmpty()) return
    val context = LocalContext.current
    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Text(
            text = "Galería",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(10.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(fotos, key = { it }) { foto ->
                AsyncImage(
                    model = remember(foto) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(foto))
                            .size(720)
                            .diskCacheKey(foto)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 240.dp, height = 180.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            MaterialTheme.colorScheme.surfaceVariant
                        )
                )
            }
        }
    }
}

/**
 * Bloque de perfil entre cabecera y lista, compartido por
 * afiliado/online/local: redes, bio, destacada, novedades
 * y galería, cada uno solo si hay dato.
 */
@Composable
internal fun ArtistProfileBeforeSongs(
    redes: List<AffiliateRed> = emptyList(),
    bioCorta: String = "",
    bio: String = "",
    destacada: Song? = null,
    destacadaLabel: String = "Destacada",
    onPlayDestacada: () -> Unit = {},
    novedades: List<AffiliateNovedad> = emptyList(),
    fotos: List<String> = emptyList(),
    extraText: String = "",
    showVpnNotice: Boolean = false,
    viewModel: AuralViewModel? = null
) {
    Column(Modifier.fillMaxWidth()) {
        if (showVpnNotice && viewModel != null) {
            OnlineVpnNoticeBanner(viewModel)
        }
        ArtistRedesRow(redes)
        if (extraText.isNotBlank()) {
            Text(
                text = extraText,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(
                    horizontal = 16.dp, vertical = 8.dp
                )
            )
        }
        ArtistBioBlock(bioCorta, bio)
        if (destacada != null) {
            ArtistFeaturedCard(
                song = destacada,
                label = destacadaLabel,
                onPlay = onPlayDestacada
            )
        }
        ArtistNovedadesBlock(novedades)
        ArtistGalleryRow(fotos)
    }
}

/**
 * Tarjeta de afiliado (Inicio y «Más artistas afiliados»):
 * foto sin tapar, insignia teal visible bajo la foto,
 * género, bandera+país y punto teal si es seguido con
 * novedad desde la última visita.
 */
@Composable
internal fun AffiliateArtistCard(
    artist: AffiliateArtist,
    hasNews: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Column(
        modifier
            .width(168.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
            .clickable { onClick() }
            .padding(10.dp)
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1.15f)
                .clip(RoundedCornerShape(14.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary
                    .copy(alpha = 0.5f),
                modifier = Modifier.size(40.dp)
            )
            val foto = artist.fotoUrl ?: artist.bannerUrl
            if (!foto.isNullOrBlank()) {
                AsyncImage(
                    model = remember(foto) {
                        ImageRequest.Builder(context)
                            .data(Uri.parse(foto))
                            .size(480)
                            .diskCacheKey(foto)
                            .build()
                    },
                    contentDescription = artist.nombre,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            if (hasNews) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(8.dp)
                        .size(14.dp)
                        .clip(CircleShape)
                        .background(AffiliateTeal)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = artist.nombre,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.ExtraBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (artist.verificado) {
                Spacer(Modifier.width(6.dp))
                VerifiedBadge(Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(6.dp))
        ArtistInfoChip(
            text = "★ Artista afiliada/o",
            onDark = false,
            teal = true
        )
        if (artist.genero.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = artist.genero,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (artist.pais.isNotBlank() ||
            artist.paisCodigo.isNotBlank()
        ) {
            Spacer(Modifier.height(4.dp))
            CountryFlag(
                pais = listOf(artist.ciudad, artist.pais)
                    .filter { it.isNotBlank() }
                    .joinToString(", "),
                paisCodigo = artist.paisCodigo,
                textColor = MaterialTheme.colorScheme
                    .onSurfaceVariant
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (artist.canciones.isNotEmpty()) {
                ArtistInfoChip(
                    text = if (artist.canciones.size == 1) {
                        "1 canción"
                    } else {
                        "${artist.canciones.size} canciones"
                    },
                    onDark = false
                )
            }
            if (artist.redes.isNotEmpty()) {
                ArtistInfoChip(
                    text = if (artist.redes.size == 1) {
                        "1 red"
                    } else {
                        "${artist.redes.size} redes"
                    },
                    onDark = false
                )
            }
        }
        if (artist.bioCorta.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                text = artist.bioCorta,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Sección «Artistas afiliados» del Inicio. Sin activos no
 * existe; los seguidos van primero y llevan punto teal si
 * traen canción/novedad nueva desde la última visita.
 */
@Composable
internal fun AffiliateArtistsSection(
    artists: List<AffiliateArtist>,
    followed: Set<String>,
    lastSeen: Map<String, String>,
    onOpenAffiliate: (AffiliateArtist) -> Unit,
    modifier: Modifier = Modifier
) {
    if (artists.isEmpty()) return
    val ordered = remember(artists, followed) {
        artists.sortedByDescending {
            affiliateFollowKey(it.id) in followed
        }
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(
                1.dp,
                MaterialTheme.colorScheme.outlineVariant,
                RoundedCornerShape(16.dp)
            )
            .padding(vertical = 16.dp)
    ) {
        Text(
            text = "Artistas afiliados",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(ordered, key = { it.id }) { artist ->
                val seen = lastSeen[artist.id]
                AffiliateArtistCard(
                    artist = artist,
                    hasNews = affiliateFollowKey(artist.id) in
                        followed && seen != null &&
                        seen != artist.signature,
                    onClick = { onOpenAffiliate(artist) }
                )
            }
        }
    }
}

/** Cierre del perfil: «Más artistas afiliados». */
@Composable
internal fun MoreAffiliateArtists(
    artists: List<AffiliateArtist>,
    excludeId: String?,
    onOpenAffiliate: (AffiliateArtist) -> Unit
) {
    val others = artists.filter { it.id != excludeId }
    if (others.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
        Text(
            text = "Más artistas afiliados",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(others, key = { it.id }) { artist ->
                AffiliateArtistCard(
                    artist = artist,
                    hasNews = false,
                    onClick = { onOpenAffiliate(artist) }
                )
            }
        }
    }
}

/** Miniatura de YouTube si el admin no puso portada. */
private fun affiliateThumb(
    portadaUrl: String?,
    youtubeId: String
): String = portadaUrl
    ?: "https://i.ytimg.com/vi/$youtubeId/hqdefault.jpg"

/**
 * Perfil completo de un afiliado sobre DetailScreen: banner
 * o foto, identidad con bandera, insignia, chips, seguir/
 * compartir, Party, redes, bio, destacada, canciones online
 * con el menú online de siempre, galería, novedades y
 * «Más artistas afiliados». Sin conexión enseña lo cacheado.
 */
@Composable
internal fun AffiliateArtistProfileScreen(
    viewModel: AuralViewModel,
    artist: AffiliateArtist,
    allArtists: List<AffiliateArtist>,
    youTubeManager: YouTubeManager?,
    onBack: () -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenAffiliate: (AffiliateArtist) -> Unit,
    onOpenJam: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState()
) {
    val context = LocalContext.current
    var songs by remember(artist.id) {
        mutableStateOf<List<Song>>(emptyList())
    }
    LaunchedEffect(artist.id) {
        // Al abrir el perfil, refresco si el dato tiene más
        // de 1 h, pidiendo fresco al puente. Y la visita
        // apaga el punto de novedad de su tarjeta.
        AffiliateArtistsRepository.ensureLoaded(
            context,
            maxAgeMs =
                AffiliateArtistsRepository.MAX_AGE_PROFILE_MS,
            fresco = true
        )
        viewModel.markArtistSeen(artist.id, artist.signature)
    }
    LaunchedEffect(artist.canciones) {
        val results = artist.canciones.map { song ->
            YTResult(
                videoId = song.youtubeId,
                title = song.titulo,
                artist = artist.nombre,
                durationSec = 0L,
                thumbnailUrl = affiliateThumb(
                    song.portadaUrl, song.youtubeId
                ),
                thumbnailLargeUrl = affiliateThumb(
                    song.portadaUrl, song.youtubeId
                )
            )
        }
        songs = if (results.isEmpty()) {
            emptyList()
        } else {
            viewModel.registerOnlineSongs(results)
        }
    }
    val destacadaSong = remember(songs, artist) {
        val featuredId = artist.destacada?.youtubeId
        songs.firstOrNull { it.onlineVideoId == featuredId }
            ?: songs.firstOrNull()
    }
    DetailScreen(
        viewModel = viewModel,
        title = artist.nombre,
        subtitle = "Artista afiliada/o",
        songs = songs,
        coverUri = artist.bannerUrl ?: artist.fotoUrl,
        coverLargeUri = artist.bannerUrl ?: artist.fotoUrl,
        coverEntityKey = "afiliado:${artist.id}",
        listState = listState,
        onBack = onBack,
        onSongMenu = onSongMenu,
        isLoading = artist.canciones.isNotEmpty() &&
            songs.isEmpty(),
        onPlaySongs = { list, index, shuffle ->
            viewModel.playOnlineSongs(list, index, shuffle)
        },
        onStartJam = if (songs.isNotEmpty()) {
            {
                viewModel.requestJam(
                    title = artist.nombre,
                    songs = songs,
                    youTubeManager = youTubeManager,
                    onOpenJam = onOpenJam
                )
            }
        } else {
            null
        },
        headerSubtitle = artistIdentityLine(
            genero = artist.genero,
            pais = artist.pais,
            paisCodigo = artist.paisCodigo,
            ciudad = artist.ciudad,
            fallback = "Artista afiliada/o"
        ),
        titleVerified = artist.verificado,
        headerInfo = {
            ArtistInfoChips(
                genero = artist.genero,
                pais = artist.pais,
                paisCodigo = artist.paisCodigo,
                ciudad = artist.ciudad,
                songCount = artist.canciones.size,
                redesCount = artist.redes.size,
                verificado = artist.verificado,
                afiliado = true
            )
        },
        profileActions = {
            FollowShareActions(
                viewModel = viewModel,
                followKey = affiliateFollowKey(artist.id),
                artistName = artist.nombre,
                shareText = "🎧 ${artist.nombre}, artista " +
                    "afiliada/o en AuralPlayer: " +
                    affiliateShareUrl(artist.id)
            )
        },
        headerTint = AffiliateTeal,
        contentBeforeSongs = {
            ArtistProfileBeforeSongs(
                redes = artist.redes,
                bioCorta = artist.bioCorta,
                bio = artist.bio,
                destacada = destacadaSong,
                destacadaLabel = "Destacada",
                onPlayDestacada = {
                    val index = songs.indexOfFirst {
                        it.id == destacadaSong?.id
                    }
                    if (index >= 0) {
                        viewModel.playOnlineSongs(
                            songs, index, null
                        )
                    }
                },
                novedades = artist.novedades,
                fotos = artist.fotos,
                showVpnNotice = true,
                viewModel = viewModel
            )
        },
        contentAfterSongs = {
            MoreAffiliateArtists(
                artists = allArtists,
                excludeId = artist.id,
                onOpenAffiliate = onOpenAffiliate
            )
        }
    )
}

/**
 * Perfil local por capas: foto/nombre del usuario mandan,
 * destacada = su más escuchada y dato de escucha si existe,
 * enriquecimiento opcional cacheado (afiliado si coincide;
 * si no, canal de YouTube) con «No es este artista».
 */
@Composable
internal fun LocalArtistProfileScreen(
    viewModel: AuralViewModel,
    name: String,
    songs: List<Song>,
    youTubeManager: YouTubeManager?,
    onBack: () -> Unit,
    onSongMenu: (Song) -> Unit,
    onOpenAffiliate: (AffiliateArtist) -> Unit,
    onOpenJam: () -> Unit,
    listState: androidx.compose.foundation.lazy.LazyListState =
        androidx.compose.foundation.lazy.rememberLazyListState()
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val affiliates by AffiliateArtistsRepository.artists
        .collectAsStateWithLifecycle()
    val match = remember(affiliates, name) {
        matchAffiliate(affiliates, name)
    }
    val enrichEnabled by viewModel.enrichArtistProfiles
        .collectAsStateWithLifecycle()
    val rejected by viewModel.rejectedArtistEnrichment
        .collectAsStateWithLifecycle()
    val enrichKey = remember(name) {
        "local:" + normalizeArtistName(name)
    }
    var enrichment by remember(name) {
        mutableStateOf<ArtistEnrichment?>(null)
    }
    LaunchedEffect(name) {
        AffiliateArtistsRepository.ensureLoaded(context)
        viewModel.refreshListenedSeconds()
        enrichment = withContext(Dispatchers.IO) {
            ArtistEnrichmentCache.read(context, enrichKey)
        }
    }
    // Enriquecimiento de canal: solo si el interruptor está
    // encendido, no fue rechazado, no hay afiliado que ya
    // enriquezca y el dato cacheado tiene más de un día.
    // Máximo una petición por artista y día.
    LaunchedEffect(
        name, enrichEnabled, rejected, match?.id
    ) {
        if (!enrichEnabled || enrichKey in rejected ||
            match != null
        ) {
            return@LaunchedEffect
        }
        val cached = withContext(Dispatchers.IO) {
            ArtistEnrichmentCache.read(context, enrichKey)
        }
        if (cached != null) enrichment = cached
        val age = System.currentTimeMillis() -
            (cached?.fetchedAtMs ?: 0L)
        if (cached != null &&
            age < ArtistEnrichmentCache.MAX_AGE_MS
        ) {
            return@LaunchedEffect
        }
        val found = youTubeManager?.findOnlineArtist(name)
            ?: return@LaunchedEffect
        // Homónimos: solo se guarda si el canal es este
        // artista por nombre; si no, queda marcador vacío
        // para no re-pedir hasta mañana.
        val sameArtist = normalizeArtistName(found.title) ==
            normalizeArtistName(name)
        val fresh = ArtistEnrichment(
            channelUrl = if (sameArtist) found.url else "",
            avatarUrl = if (sameArtist) {
                found.thumbnailLargeUrl ?: found.thumbnailUrl
            } else {
                null
            },
            description = if (sameArtist) {
                found.description
            } else {
                ""
            },
            subscriberCount = if (sameArtist) {
                found.subscriberCount
            } else {
                0L
            },
            verified = sameArtist && found.verified,
            fetchedAtMs = System.currentTimeMillis()
        )
        withContext(Dispatchers.IO) {
            ArtistEnrichmentCache.write(
                context, enrichKey, fresh
            )
        }
        enrichment = fresh
    }
    val showEnrichment = enrichEnabled &&
        enrichKey !in rejected
    val activeEnrichment = if (showEnrichment) {
        enrichment?.takeIf { it.channelUrl.isNotBlank() }
    } else {
        null
    }
    val customCovers by viewModel.customCovers
        .collectAsStateWithLifecycle()
    val listened by viewModel.listenedSeconds
        .collectAsStateWithLifecycle()
    val topArtists by viewModel.topArtists
        .collectAsStateWithLifecycle()
    // Lo del usuario manda: su foto primero; el banner/foto
    // de internet solo rellena si no hay imagen local.
    val localCover = songs.firstNotNullOfOrNull { song ->
        customCovers[song.id] ?: song.albumArtUri
    }
    val cover = localCover ?: match?.bannerUrl
        ?: match?.fotoUrl ?: activeEnrichment?.avatarUrl
    val destacada = remember(songs, listened) {
        songs.maxByOrNull { listened[it.id] ?: 0L }
            ?.takeIf { (listened[it.id] ?: 0L) > 0L }
    }
    val listenText = remember(topArtists, name) {
        val top = topArtists.firstOrNull {
            normalizeArtistName(it.name) ==
                normalizeArtistName(name)
        }
        if (top == null || top.seconds <= 0L) {
            ""
        } else {
            val hours = top.seconds / 3600L
            val minutes = (top.seconds % 3600L) / 60L
            val amount = when {
                hours > 0L -> "$hours h $minutes min"
                minutes > 0L -> "$minutes min"
                else -> "${top.seconds} s"
            }
            "Entre tus artistas más oídos: $amount " +
                "de escucha en 30 días"
        }
    }
    val redes = when {
        match != null -> match.redes
        activeEnrichment != null -> listOf(
            AffiliateRed(
                tipo = "youtube",
                url = activeEnrichment.channelUrl,
                orden = 0
            )
        )
        else -> emptyList()
    }
    var menuExpanded by remember(name) { mutableStateOf(false) }
    DetailScreen(
        viewModel = viewModel,
        title = name,
        subtitle = "Artista",
        songs = songs,
        coverUri = cover,
        coverLargeUri = cover,
        listState = listState,
        onBack = onBack,
        onSongMenu = onSongMenu,
        onStartJam = if (songs.isNotEmpty()) {
            {
                viewModel.requestJam(
                    title = name,
                    songs = songs,
                    youTubeManager = youTubeManager,
                    onOpenJam = onOpenJam
                )
            }
        } else {
            null
        },
        headerMenu = if (activeEnrichment != null) {
            { iconTint, _ ->
                Box {
                    IconButton(
                        onClick = { menuExpanded = true }
                    ) {
                        Icon(
                            Icons.Rounded.MoreVert,
                            contentDescription = "Más opciones",
                            tint = iconTint
                        )
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = {
                            menuExpanded = false
                        }
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text("No es este artista")
                            },
                            onClick = {
                                menuExpanded = false
                                viewModel
                                    .setArtistEnrichmentRejected(
                                        enrichKey, true
                                    )
                                enrichment = null
                                scope.launch(Dispatchers.IO) {
                                    ArtistEnrichmentCache.delete(
                                        context, enrichKey
                                    )
                                }
                                viewModel.playback.showMessage(
                                    "Datos de internet quitados " +
                                        "para $name"
                                )
                            }
                        )
                    }
                }
            }
        } else {
            null
        },
        headerSubtitle = artistIdentityLine(
            genero = match?.genero ?: "",
            pais = match?.pais ?: "",
            paisCodigo = match?.paisCodigo ?: "",
            ciudad = match?.ciudad ?: "",
            fallback = "Artista · ${songs.size} " +
                if (songs.size == 1) "canción" else "canciones"
        ),
        titleVerified = match?.verificado == true ||
            activeEnrichment?.verified == true,
        headerInfo = {
            ArtistInfoChips(
                genero = match?.genero ?: "",
                pais = match?.pais ?: "",
                paisCodigo = match?.paisCodigo ?: "",
                ciudad = match?.ciudad ?: "",
                songCount = songs.size,
                redesCount = redes.size,
                verificado = match?.verificado == true ||
                    activeEnrichment?.verified == true,
                afiliado = match != null,
                subscriberCount =
                    activeEnrichment?.subscriberCount ?: 0L
            )
        },
        profileActions = {
            FollowShareActions(
                viewModel = viewModel,
                followKey = enrichKey,
                artistName = name,
                shareText = if (match != null) {
                    "🎧 $name, artista afiliada/o en " +
                        "AuralPlayer: " +
                        affiliateShareUrl(match.id)
                } else {
                    "🎧 Escucha a $name en AuralPlayer: " +
                        "https://auralplayer.onrender.com"
                }
            )
        },
        headerTint = AffiliateTeal,
        contentBeforeSongs = {
            ArtistProfileBeforeSongs(
                redes = redes,
                bioCorta = match?.bioCorta ?: "",
                bio = match?.bio
                    ?: activeEnrichment?.description ?: "",
                destacada = destacada,
                destacadaLabel = "Tu más escuchada",
                onPlayDestacada = {
                    val index = songs.indexOfFirst {
                        it.id == destacada?.id
                    }
                    if (index >= 0) {
                        viewModel.playSongs(songs, index, null)
                    }
                },
                novedades = match?.novedades ?: emptyList(),
                fotos = match?.fotos ?: emptyList(),
                extraText = listenText
            )
        },
        contentAfterSongs = if (match != null) {
            {
                MoreAffiliateArtists(
                    artists = affiliates,
                    excludeId = match.id,
                    onOpenAffiliate = onOpenAffiliate
                )
            }
        } else {
            null
        }
    )
}
