// Perfiles de artista con identidad Aural: foto grande
// con degradado al fondo del tema, nombre enorme, Seguir
// en pill, aleatorio y Play del tema a la derecha, y menú ⋮
// tipo sheet solo con opciones reales. El afiliado suma
// logo de Aural en círculo + «Artista afiliado a Aural»,
// redes, bio, destacada, novedades y galería; el local y
// el online llevan el mismo molde con su info fina en una
// línea. Cada dato en un solo lugar, sin cajas duras.
package com.aural.player.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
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
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.verticalScroll
import com.aural.player.ui.components.AuralFixedSheet
import com.aural.player.ui.components.AuralMenuDivider
import com.aural.player.ui.components.cascadeIn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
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
import com.aural.player.data.FollowedArtistMeta
import com.aural.player.data.Song
import com.aural.player.data.affiliateFollowKey
import com.aural.player.data.affiliateShareUrl
import com.aural.player.data.flagEmoji
import com.aural.player.data.normalizedArtistName
import com.aural.player.ui.components.formatDuration
import com.aural.player.ui.components.auralPressScale
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import com.aural.player.youtube.YTResult
import com.aural.player.ui.components.MediaGridCard
import com.aural.player.youtube.OnlineCollectionResult
import com.aural.player.youtube.SimilarArtist
import com.aural.player.youtube.SimilarSeedReason
import com.aural.player.youtube.YouTubeManager

/**
 * Teal de marca: SOLO el logo de afiliado en círculo lo
 * conserva. Seguir, Play, verificado y destacada usan el
 * color del tema (primary/onPrimary).
 */
internal val AffiliateTeal = Color(0xFF2ED3B7)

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
                maxLines = 2
            )
        }
    }
}

/**
 * Marca de afiliado: el logo de Aural encerrado en un
 * círculo, como en la notificación (ic_stat_aural, disco
 * con el logo recortado). El disco teal contrasta sobre
 * la foto con su sombra y sobre la tarjeta; el recorte
 * deja ver el fondo, así el logo se lee en claro y
 * oscuro sin texto de insignia.
 */
@Composable
internal fun AuralAffiliateBadge(
    size: Dp = 22.dp,
    ring: Boolean = false
) {
    Image(
        painter = painterResource(
            id = com.aural.player.R.drawable.ic_stat_aural
        ),
        contentDescription = "Artista afiliado a Aural",
        colorFilter = ColorFilter.tint(AffiliateTeal),
        modifier = Modifier
            .size(size)
            .then(
                if (ring) {
                    Modifier.border(
                        1.5.dp,
                        Color.White.copy(alpha = 0.85f),
                        CircleShape
                    )
                } else {
                    Modifier
                }
            )
    )
}

/**
 * Info del afiliado en un solo bloque de texto bien
 * distribuido y ordenado: género · bandera y país ·
 * nº de canciones, en una línea que baja sola si no
 * cabe, sin filas separadas ni pills que se salgan de
 * la vista. Solo lo que conste y una sola vez (el
 * verificado va junto al nombre, las redes en su fila
 * y la marca de afiliado es el logo en la esquina).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ArtistInfoText(
    genero: String = "",
    pais: String = "",
    paisCodigo: String = "",
    ciudad: String = "",
    songCount: Int = 0,
    onDark: Boolean = true
) {
    val mainColor = if (onDark) {
        Color.White
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val softColor = if (onDark) {
        Color.White.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val parts = mutableListOf<@Composable () -> Unit>()
    if (genero.isNotBlank()) {
        parts += {
            Text(
                text = genero,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = mainColor
            )
        }
    }
    if (pais.isNotBlank() || paisCodigo.isNotBlank()) {
        parts += {
            CountryFlag(
                pais = listOf(ciudad, pais)
                    .filter { it.isNotBlank() }
                    .joinToString(", "),
                paisCodigo = paisCodigo,
                textColor = softColor
            )
        }
    }
    if (songCount > 0) {
        parts += {
            Text(
                text = if (songCount == 1) {
                    "1 canción"
                } else {
                    "$songCount canciones"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = softColor
            )
        }
    }
    if (parts.isEmpty()) return
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        parts.forEachIndexed { index, part ->
            if (index > 0) {
                Text(
                    text = "·",
                    style = MaterialTheme.typography.bodyMedium,
                    color = softColor
                )
            }
            part()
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

/**
 * ¿Ya se sigue a este artista, en cualquiera de sus
 * caras? La identidad es el nombre normalizado: seguir
 * en local y abrir el perfil en línea (o al revés) dice
 * «Siguiendo», nunca ofrece seguirlo otra vez.
 */
private fun isFollowingArtist(
    followed: Set<String>,
    metas: Map<String, FollowedArtistMeta>,
    key: String,
    name: String
): Boolean = key in followed || metas.values.any {
    normalizedArtistName(it.name) ==
        normalizedArtistName(name)
}

/**
 * Seguir (local, color del tema al seguir, con feedback) + Compartir,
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
    val followedMeta by viewModel.followedArtistMeta
        .collectAsStateWithLifecycle()
    val isFollowing = isFollowingArtist(
        followed, followedMeta, followKey, artistName
    )
    val context = LocalContext.current
    val followInteraction = remember {
        MutableInteractionSource()
    }
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier
                .auralPressScale(followInteraction, 0.94f)
                .height(52.dp)
                .clip(RoundedCornerShape(16.dp))
                .background(
                    if (isFollowing) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme
                            .surfaceContainerHigh
                    }
                )
                .border(
                    1.dp,
                    if (isFollowing) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant
                    },
                    RoundedCornerShape(16.dp)
                )
                .clickable(
                    interactionSource = followInteraction,
                    indication = LocalIndication.current
                ) {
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
                    MaterialTheme.colorScheme.onPrimary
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
                    MaterialTheme.colorScheme.onPrimary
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

/**
 * Seguir en pill con borde (molde del perfil): contorno
 * fino sin seguir; color del tema al seguir. Guarda metadatos para
 * «Artistas seguidos» en la misma acción.
 */
@Composable
internal fun ArtistFollowPill(
    viewModel: AuralViewModel,
    meta: FollowedArtistMeta
) {
    val followed by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val followedMeta by viewModel.followedArtistMeta
        .collectAsStateWithLifecycle()
    val isFollowing = isFollowingArtist(
        followed, followedMeta, meta.key, meta.name
    )
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .auralPressScale(interaction, 0.94f)
            .height(44.dp)
            .clip(RoundedCornerShape(50))
            .background(
                if (isFollowing) {
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                } else {
                    Color.Transparent
                }
            )
            .border(
                1.dp,
                if (isFollowing) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.outline
                },
                RoundedCornerShape(50)
            )
            .clickable(
                interactionSource = interaction,
                indication = LocalIndication.current
            ) {
                viewModel.setArtistFollowed(
                    meta.key, !isFollowing, meta
                )
                viewModel.playback.showMessage(
                    if (!isFollowing) {
                        "Siguiendo a ${meta.name}"
                    } else {
                        "Ya no sigues a ${meta.name}"
                    }
                )
            }
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = if (isFollowing) "Siguiendo" else "Seguir",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = if (isFollowing) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.onSurface
            }
        )
    }
}

/** Fila del sheet de opciones del perfil. */
@Composable
private fun ArtistOptionRow(
    label: String,
    onClick: () -> Unit,
    cascadeIndex: Int = -1,
    icon: @Composable () -> Unit
) {
    Row(
        modifier = Modifier
            .cascadeIn(cascadeIndex)
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(horizontal = 20.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(28.dp), contentAlignment = Alignment.Center) {
            icon()
        }
        Spacer(Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

/**
 * Menú ⋮ del perfil, tipo sheet: foto y nombre arriba y
 * SOLO opciones que funcionan de verdad (Compartir,
 * Seguir/Dejar de seguir y, si la ruta existe de verdad,
 * Empezar Aural Party y Descargar todo). Nada decorativo.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ArtistOptionsMenu(
    viewModel: AuralViewModel,
    meta: FollowedArtistMeta,
    shareText: String,
    iconTint: Color,
    onStartParty: (() -> Unit)? = null,
    onDownloadAll: (() -> Unit)? = null,
    extraOptions: List<DetailMenuOption> = emptyList()
) {
    var showSheet by remember(meta.key) { mutableStateOf(false) }
    val followed by viewModel.followedArtists
        .collectAsStateWithLifecycle()
    val followedMeta by viewModel.followedArtistMeta
        .collectAsStateWithLifecycle()
    val isFollowing = isFollowingArtist(
        followed, followedMeta, meta.key, meta.name
    )
    val context = LocalContext.current
    IconButton(onClick = { showSheet = true }) {
        Icon(
            Icons.Rounded.MoreVert,
            contentDescription = "Opciones del artista",
            tint = iconTint,
            modifier = Modifier.size(24.dp)
        )
    }
    if (showSheet) {
        AuralFixedSheet(
            onDismissRequest = { showSheet = false },
            maxHeightFraction = 0.70f,
            minHeight = 280.dp
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        Modifier
                            .size(52.dp)
                            .clip(CircleShape)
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
                            modifier = Modifier.size(26.dp)
                        )
                        if (!meta.photoUrl.isNullOrBlank()) {
                            AsyncImage(
                                model = remember(meta.photoUrl) {
                                    ImageRequest.Builder(context)
                                        .data(Uri.parse(meta.photoUrl))
                                        .size(240)
                                        .diskCacheKey(meta.photoUrl)
                                        .build()
                                },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = meta.name,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        if (meta.verified) {
                            Spacer(Modifier.width(6.dp))
                            VerifiedBadge(Modifier.size(20.dp))
                        }
                    }
                }
                AuralMenuDivider()
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(
                            rememberScrollState()
                        )
                ) {
                ArtistOptionRow(
                    label = "Compartir",
                    cascadeIndex = 0,
                    onClick = {
                        showSheet = false
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, shareText)
                        }
                        context.startActivity(
                            Intent.createChooser(
                                intent, "Compartir artista"
                            )
                        )
                    }
                ) {
                    Icon(
                        Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                ArtistOptionRow(
                    label = if (isFollowing) {
                        "Dejar de seguir"
                    } else {
                        "Seguir"
                    },
                    cascadeIndex = 1,
                    onClick = {
                        showSheet = false
                        viewModel.setArtistFollowed(
                            meta.key, !isFollowing, meta
                        )
                        viewModel.playback.showMessage(
                            if (!isFollowing) {
                                "Siguiendo a ${meta.name}"
                            } else {
                                "Ya no sigues a ${meta.name}"
                            }
                        )
                    }
                ) {
                    Icon(
                        if (isFollowing) {
                            Icons.Rounded.Close
                        } else {
                            Icons.Rounded.Add
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (onStartParty != null) {
                    ArtistOptionRow(
                        label = "Empezar Aural Party",
                        cascadeIndex = 2,
                        onClick = {
                            showSheet = false
                            onStartParty()
                        }
                    ) {
                        Icon(
                            com.aural.player.shared.AuralIcons.People,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                extraOptions.forEach { option ->
                    ArtistOptionRow(
                        label = option.label,
                        cascadeIndex = 3,
                        onClick = {
                            showSheet = false
                            option.onClick()
                        }
                    ) {
                        Icon(
                            option.icon,
                            contentDescription = null,
                            tint = if (option.destructive) {
                                MaterialTheme.colorScheme.error
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                if (onDownloadAll != null) {
                    ArtistOptionRow(
                        label = "Descargar todo",
                        cascadeIndex = 4,
                        onClick = {
                            showSheet = false
                            onDownloadAll()
                        }
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * Identidad del afiliado bajo el nombre: logo de Aural en
 * círculo + texto general, sin género en la frase.
 */
@Composable
internal fun AffiliateIdentityLine() {
    Row(verticalAlignment = Alignment.CenterVertically) {
        AuralAffiliateBadge(size = 22.dp)
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Artista afiliado a Aural",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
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

/**
 * Icono real de cada red, dibujado en Canvas con su
 * forma y colores de marca (sin iniciales ni imágenes
 * que bajar): Instagram, YouTube, TikTok, Facebook, X,
 * Telegram, WhatsApp, Spotify, Apple Music y web.
 */
@Composable
private fun RedBrandIcon(tipo: String) {
    val primary = MaterialTheme.colorScheme.primary
    Canvas(Modifier.size(46.dp)) {
        val u = size.minDimension / 52f
        fun o(x: Float, y: Float) = Offset(x * u, y * u)
        fun sz(w: Float, h: Float) = Size(w * u, h * u)
        fun note(color: Color, dx: Float, dy: Float) {
            // Nota musical: cabeza, tallo y bandera.
            drawCircle(color, 6.5f * u, o(20f + dx, 38f + dy))
            drawRect(
                color, o(24.5f + dx, 12f + dy), sz(4f, 26f)
            )
            val flag = Path().apply {
                moveTo((28.5f + dx) * u, (12f + dy) * u)
                quadraticBezierTo(
                    (38f + dx) * u, (14f + dy) * u,
                    (39f + dx) * u, (22f + dy) * u
                )
                quadraticBezierTo(
                    (34f + dx) * u, (18f + dy) * u,
                    (28.5f + dx) * u, (19f + dy) * u
                )
                close()
            }
            drawPath(flag, color)
        }
        when (tipo) {
            "instagram" -> {
                val brush = Brush.linearGradient(
                    listOf(
                        Color(0xFFFEDA75), Color(0xFFFA7E1E),
                        Color(0xFFD62976), Color(0xFF962FBF),
                        Color(0xFF4F5BD5)
                    )
                )
                drawRoundRect(
                    brush = brush,
                    topLeft = o(6f, 6f),
                    size = sz(40f, 40f),
                    cornerRadius = CornerRadius(12f * u),
                    style = Stroke(width = 3.6f * u)
                )
                drawCircle(
                    brush = brush,
                    radius = 9.5f * u,
                    center = o(26f, 26f),
                    style = Stroke(width = 3.6f * u)
                )
                drawCircle(brush, 2.4f * u, o(37.5f, 14.5f))
            }
            "youtube" -> {
                // Todo lo rojo llena el cuadro, como el resto
                // de iconos: nada panorámico dentro del
                // contenedor cuadrado.
                drawRoundRect(
                    color = Color(0xFFFF0000),
                    topLeft = o(4f, 4f),
                    size = sz(44f, 44f),
                    cornerRadius = CornerRadius(12f * u)
                )
                val play = Path().apply {
                    moveTo(21f * u, 16f * u)
                    lineTo(36f * u, 26f * u)
                    lineTo(21f * u, 36f * u)
                    close()
                }
                drawPath(play, Color.White)
            }
            "tiktok" -> {
                note(Color(0xFF25F4EE), -1.6f, 0f)
                note(Color(0xFFFE2C55), 1.6f, 0f)
                note(Color(0xFF111111), 0f, 0f)
            }
            "facebook" -> {
                drawCircle(
                    Color(0xFF1877F2), 22f * u, o(26f, 26f)
                )
                val f = Path().apply {
                    moveTo(33f * u, 44f * u)
                    lineTo(33f * u, 30f * u)
                    lineTo(38f * u, 30f * u)
                    lineTo(38.8f * u, 24f * u)
                    lineTo(33f * u, 24f * u)
                    lineTo(33f * u, 20.5f * u)
                    quadraticBezierTo(
                        33f * u, 17f * u, 36.5f * u, 17f * u
                    )
                    lineTo(39.5f * u, 17f * u)
                    lineTo(39.5f * u, 11.5f * u)
                    lineTo(34f * u, 11.5f * u)
                    quadraticBezierTo(
                        26.5f * u, 11.5f * u, 26.5f * u, 19f * u
                    )
                    lineTo(26.5f * u, 24f * u)
                    lineTo(21f * u, 24f * u)
                    lineTo(21f * u, 30f * u)
                    lineTo(26.5f * u, 30f * u)
                    lineTo(26.5f * u, 44f * u)
                    close()
                }
                drawPath(f, Color.White)
            }
            "x" -> {
                drawRoundRect(
                    color = Color.Black,
                    topLeft = o(4f, 4f),
                    size = sz(44f, 44f),
                    cornerRadius = CornerRadius(12f * u)
                )
                drawLine(
                    Color.White, o(17f, 16f), o(35f, 36f),
                    strokeWidth = 5f * u
                )
                drawLine(
                    Color.White, o(35f, 16f), o(17f, 36f),
                    strokeWidth = 5f * u
                )
            }
            "telegram" -> {
                drawCircle(
                    Color(0xFF229ED9), 22f * u, o(26f, 26f)
                )
                val plane = Path().apply {
                    moveTo(40f * u, 14f * u)
                    lineTo(14f * u, 24.5f * u)
                    lineTo(21.5f * u, 27.5f * u)
                    lineTo(24f * u, 36.5f * u)
                    lineTo(28.5f * u, 30.5f * u)
                    lineTo(35f * u, 34.5f * u)
                    close()
                }
                drawPath(plane, Color.White)
            }
            "whatsapp_canal" -> {
                drawCircle(
                    Color(0xFF25D366), 22f * u, o(26f, 26f)
                )
                drawCircle(
                    Color.White, 12.5f * u, o(26f, 25f),
                    style = Stroke(width = 3.4f * u)
                )
                val tail = Path().apply {
                    moveTo(17f * u, 34f * u)
                    lineTo(15f * u, 41f * u)
                    lineTo(23f * u, 37.5f * u)
                    close()
                }
                drawPath(tail, Color.White)
                drawCircle(Color.White, 4.6f * u, o(26f, 25f))
            }
            "spotify" -> {
                drawCircle(
                    Color(0xFF1DB954), 22f * u, o(26f, 26f)
                )
                listOf(
                    Triple(15f, 21f, 22f),
                    Triple(17f, 27f, 18f),
                    Triple(19f, 32.5f, 14f)
                ).forEach { (x, y, w) ->
                    drawArc(
                        color = Color.Black,
                        startAngle = 200f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = o(x, y - 6f),
                        size = sz(w, 12f),
                        style = Stroke(width = 3.2f * u)
                    )
                }
            }
            "apple_music" -> {
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        listOf(
                            Color(0xFFFC5C7D), Color(0xFFFA233B)
                        )
                    ),
                    topLeft = o(4f, 4f),
                    size = sz(44f, 44f),
                    cornerRadius = CornerRadius(12f * u)
                )
                drawCircle(Color.White, 5.5f * u, o(20f, 37f))
                drawCircle(Color.White, 5.5f * u, o(35f, 34f))
                drawRect(
                    Color.White, o(24f, 16f), sz(3.6f, 21f)
                )
                drawRect(
                    Color.White, o(39f, 13f), sz(3.6f, 21f)
                )
                val beam = Path().apply {
                    moveTo(24f * u, 16f * u)
                    lineTo(42.6f * u, 13f * u)
                    lineTo(42.6f * u, 19f * u)
                    lineTo(24f * u, 22f * u)
                    close()
                }
                drawPath(beam, Color.White)
            }
            else -> {
                drawCircle(
                    primary, 22f * u, o(26f, 26f),
                    style = Stroke(width = 3.2f * u)
                )
                drawArc(
                    color = primary,
                    startAngle = 90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = o(17f, 6f),
                    size = sz(18f, 40f),
                    style = Stroke(width = 2.6f * u)
                )
                drawLine(
                    primary, o(6f, 26f), o(46f, 26f),
                    strokeWidth = 2.6f * u
                )
            }
        }
    }
}

/** Fila de redes con su icono real; toque abre fuera. */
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
                modifier = Modifier
                    .semantics {
                        contentDescription = redName(red.tipo)
                    }
                    .clickable {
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
                // Solo el icono real, sin nombre debajo:
                // el nombre vive en la descripción accesible.
                RedBrandIcon(red.tipo)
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
            // Crece desde su sitio al dar «ver más», en
            // orden y sin saltar; interrumpible por estado.
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.9f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            // Sin caja dura: la bio respira sobre el fondo.
            .padding(horizontal = 4.dp, vertical = 4.dp)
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
            .background(
                MaterialTheme.colorScheme.surfaceContainerLow
                    .copy(alpha = 0.55f)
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
                color = MaterialTheme.colorScheme.primary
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
                .background(MaterialTheme.colorScheme.primary, CircleShape)
        ) {
            Icon(
                Icons.Rounded.PlayArrow,
                contentDescription = "Reproducir destacada",
                tint = MaterialTheme.colorScheme.onPrimary,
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
                            .copy(alpha = 0.55f)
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
                        color = MaterialTheme.colorScheme.primary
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
 * Bloque del perfil afiliado entre cabecera y lista:
 * redes, bio, destacada, novedades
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
 * Tarjeta de afiliado (Inicio y «Más artistas
 * afiliados»): imagen completa encima, a todo el ancho
 * de la tarjeta, y abajo solo nombre y género, con el
 * logo de Aural en círculo marcando que es afiliado.
 * Sin pills ni badge de texto; punto teal sobre la foto
 * si es seguido con novedad desde la última visita.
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
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(4f / 3f)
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
                        .background(MaterialTheme.colorScheme.primary)
                        .border(2.dp, Color.White, CircleShape)
                )
            }
        }
        Column(Modifier.padding(12.dp)) {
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
                Spacer(Modifier.width(6.dp))
                AuralAffiliateBadge(size = 20.dp)
            }
            if (artist.genero.isNotBlank()) {
                Spacer(Modifier.height(3.dp))
                Text(
                    text = artist.genero,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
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
    followedNames: Set<String> = emptySet(),
    onOpenAffiliate: (AffiliateArtist) -> Unit,
    modifier: Modifier = Modifier
) {
    if (artists.isEmpty()) return
    fun isFollowed(artist: AffiliateArtist): Boolean =
        affiliateFollowKey(artist.id) in followed ||
            normalizedArtistName(artist.nombre) in
                followedNames
    val ordered = remember(artists, followed, followedNames) {
        artists.sortedByDescending { isFollowed(it) }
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
                    hasNews = isFollowed(artist) &&
                        seen != null &&
                        seen != artist.signature,
                    onClick = { onOpenAffiliate(artist) }
                )
            }
        }
    }
}

/**
 * Descubrimiento en Inicio, justo debajo de los
 * afiliados: artistas similares a los que sigues,
 * con la procedencia real en cada tarjeta
 * («Porque sigues/escuchas a X»). Mismo molde de
 * sección que
 * afiliados, sin insignia de afiliado. Sin datos no
 * existe ni deja hueco.
 */
@Composable
internal fun SimilarArtistsSection(
    similar: List<SimilarArtist>,
    onOpenArtist: (OnlineCollectionResult) -> Unit,
    modifier: Modifier = Modifier,
    loading: Boolean = false,
    diagnostic: String? = null,
    onOpenDetail: (() -> Unit)? = null,
    onRetry: (() -> Unit)? = null
) {
    if (similar.isEmpty() && !loading &&
        diagnostic.isNullOrBlank()
    ) return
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
            text = "Descubre artistas",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .padding(horizontal = 16.dp)
                .then(
                    if (onOpenDetail != null) {
                        Modifier.clickable {
                            onOpenDetail()
                        }
                    } else {
                        Modifier
                    }
                )
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = when {
                similar.isEmpty() && loading ->
                    "Buscando artistas para ti…"
                similar.isEmpty() ->
                    "No se pudieron cargar ahora"
                similar.all {
                    it.seedReason ==
                        SimilarSeedReason.LISTENED
                } -> "Similares a los que escuchas"
                similar.all {
                    it.seedReason ==
                        SimilarSeedReason.FOLLOWED
                } -> "Similares a los que sigues"
                else -> "Similares a tu escucha"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (similar.isNotEmpty()) {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(similar, key = { it.artist.url }) { item ->
                    MediaGridCard(
                        // Foto de lista, no la grande: el
                        // carrusel carga también con ahorro.
                        coverUri = item.artist.thumbnailUrl
                            ?: item.artist.thumbnailLargeUrl,
                        title = item.artist.title,
                        subtitle = item.seedLabel,
                        onClick = { onOpenArtist(item.artist) },
                        modifier = Modifier.width(168.dp)
                    )
                }
            }
        } else if (loading) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.padding(horizontal = 16.dp)
            ) {
                repeat(3) {
                    Box(
                        Modifier
                            .width(168.dp)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                MaterialTheme.colorScheme
                                    .surfaceContainerHigh
                            )
                    )
                }
            }
        } else {
            if (!diagnostic.isNullOrBlank()) {
                Text(
                    text = diagnostic,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme
                        .onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }
            if (onRetry != null) {
                TextButton(
                    onClick = onRetry,
                    modifier = Modifier.padding(start = 8.dp)
                ) {
                    Text("Reintentar")
                }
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
 * o foto, identidad con bandera en texto, seguir/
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
    onOpenAlbum: (OnlineCollectionResult) -> Unit = {},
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
    val meta = FollowedArtistMeta(
        key = affiliateFollowKey(artist.id),
        name = artist.nombre,
        kind = "afiliado",
        photoUrl = artist.fotoUrl ?: artist.bannerUrl,
        url = artist.id,
        subtitle = artist.genero,
        verified = artist.verificado
    )
    val shareText = "🎧 ${artist.nombre}, artista " +
        "afiliado a Aural: " + affiliateShareUrl(artist.id)
    val startParty: (() -> Unit)? = if (songs.isNotEmpty()) {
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
    }
    DetailScreen(
        viewModel = viewModel,
        title = artist.nombre,
        subtitle = "",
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
        onStartJam = startParty,
        // Nombre enorme sobre el degradado al fondo;
        // debajo, logo de Aural en círculo + identidad
        // general y la info fina en una línea.
        headerSubtitle = "",
        titleVerified = artist.verificado,
        headerInfo = {
            Column {
                AffiliateIdentityLine()
                Spacer(Modifier.height(6.dp))
                ArtistInfoText(
                    genero = artist.genero,
                    pais = artist.pais,
                    paisCodigo = artist.paisCodigo,
                    ciudad = artist.ciudad,
                    songCount = artist.canciones.size,
                    onDark = false
                )
            }
        },
        profileActions = {
            ArtistFollowPill(viewModel = viewModel, meta = meta)
        },
        profileHeader = true,
        optionsMenu = { iconTint ->
            ArtistOptionsMenu(
                viewModel = viewModel,
                meta = meta,
                shareText = shareText,
                iconTint = iconTint,
                onStartParty = startParty
            )
        },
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
            // «Más de» el afiliado (sus álbumes online)
            // y luego más artistas afiliados: dos
            // secciones distintas, sin duplicar datos.
            MoreFromArtistSection(
                artist = artist.nombre,
                sectionTitle = "Más de ${artist.nombre}",
                excludeTitle = "",
                fetchAlbums = {
                    youTubeManager
                        ?.fetchArtistAlbums(artist.nombre)
                        ?: emptyList()
                },
                onOpenAlbum = onOpenAlbum
            )
            MoreAffiliateArtists(
                artists = allArtists,
                excludeId = artist.id,
                onOpenAffiliate = onOpenAffiliate
            )
        }
    )
}
