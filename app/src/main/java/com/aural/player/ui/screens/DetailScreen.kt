@file:OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
// Pantallas de detalle: álbum, artista, playlist y favoritas
package com.aural.player.ui.screens

import android.graphics.Bitmap
import com.aural.player.shared.AuralLoadingIndicator
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlaylistAdd
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aural.player.AuralViewModel
import com.aural.player.data.Song
import coil.compose.AsyncImage
import coil.request.ImageRequest
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import com.aural.player.ui.components.rememberCoverUri
import com.aural.player.ui.components.CropImageDialog
import com.aural.player.ui.components.saveCroppedCover
import com.aural.player.ui.components.EmptyState
import com.aural.player.ui.components.SongRow
import com.aural.player.ui.components.formatDuration
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Checkbox
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow

/**
 * Cabecera de detalle con imagen GRANDE: portada cuadrada a lo ancho
 * con el título encima (abajo a la izquierda) y los botones debajo.
 * Se reutiliza para Álbum, Artista, Playlist y Favoritas.
 */
/** Periodo del filtro de Agregadas recientemente (ventanas móviles). v1.0.9. */
enum class RecentPeriod(val label: String, val days: Long?) {
    WEEK("Esta semana", 7),
    MONTH("Este mes", 30),
    YEAR("Este año", 365),
    ALL("Todas", null);

    /** Segundos epoch a partir de los cuales cuenta una canción (null = sin límite). */
    fun cutoffSeconds(): Long? = days?.let {
        System.currentTimeMillis() / 1000 - it * 86_400
    }
}

/** Selector de periodo (dropdown) para Agregadas recientemente. v1.0.9. */
@Composable
private fun PeriodFilterDropdown(
    period: RecentPeriod,
    onChange: (RecentPeriod) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    Box(modifier) {
        TextButton(
            onClick = { expanded = true },
            shape = CircleShape,
            modifier = Modifier.background(MaterialTheme.colorScheme.surfaceContainerHigh, CircleShape)
        ) {
            Text(period.label, fontWeight = FontWeight.SemiBold)
            Icon(Icons.Rounded.ArrowDropDown, "Periodo")
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            RecentPeriod.entries.forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.label) },
                    onClick = { onChange(p); expanded = false }
                )
            }
        }
    }
}

@Composable
private fun DetailHeader(
    coverUri: String?,
    coverLargeUri: String? = null,
    coverEntityKey: String? = null,
    title: String,
    subtitle: String,
    onPlay: () -> Unit,
    onShuffle: () -> Unit,
    titleAlpha: Float = 1f,
    onImageHeightChanged: (Int) -> Unit = {},
    /** v1.0.8: si no es null, muestra el botón "Agregar canciones" en la cabecera. */
    onAddSongs: (() -> Unit)? = null,
    /** Descargar la colección completa (solo detalle online). */
    onDownloadAll: (() -> Unit)? = null,
    /** Identificación de descarga («Descargado», «Descarga parcial · 3/10»). */
    downloadBadge: String? = null,
    /** v1.0.9: si no es null, muestra el selector de periodo junto a los botones. */
    periodFilter: RecentPeriod? = null,
    /** «Empezar Jam» con esta colección (álbumes y playlists). */
    onStartJam: (() -> Unit)? = null,
    /** «Jam» si hay selector de destino; si no, «Empezar Jam». */
    jamLabel: String = "Empezar Aural Party",
    onPeriodFilterChange: (RecentPeriod) -> Unit = {},
    /** Perfil de artista: verificado junto al nombre. */
    titleVerified: Boolean = false,
    /** Perfil de artista: info en texto bajo el nombre. */
    headerInfo: (@Composable () -> Unit)? = null,
    /** Perfil afiliado: logo de Aural en la esquina. */
    headerCornerBadge: (@Composable () -> Unit)? = null,
    /** Perfil de artista: Seguir/Compartir en la fila. */
    profileActions: (@Composable () -> Unit)? = null,
    /** Tinte suave tras los botones (mesh del perfil). */
    headerTint: Color? = null,
    /**
     * Modo perfil de artista (opt-in): foto grande con
     * degradado suave al fondo del tema, nombre enorme y
     * fila Seguir · aleatorio · Play teal a la derecha.
     * Sin esto, álbumes/playlists/favoritos como siempre.
     */
    artistProfile: Boolean = false,
    /** Hay canciones para Play/aleatorio en modo artista. */
    hasSongs: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Cabecera como un bloque: fondo propio detrás de la fila de botones
    // y esquinas inferiores redondeadas; la foto cubre la parte superior
    // y el fondo solo se ve detrás de los botones.
    val headerBackground = if (artistProfile) {
        // El perfil respira sobre el fondo del tema: la
        // foto se funde en él, sin tarjeta ni caja dura.
        Modifier.background(MaterialTheme.colorScheme.background)
    } else if (headerTint != null) {
        Modifier.background(
            Brush.verticalGradient(
                listOf(
                    headerTint.copy(alpha = 0.20f),
                    MaterialTheme.colorScheme.surfaceContainerLow
                )
            )
        )
    } else {
        Modifier.background(
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    }
    Column(
        modifier
            .then(
                if (artistProfile) {
                    Modifier
                } else {
                    Modifier.clip(
                        RoundedCornerShape(
                            bottomStart = 24.dp, bottomEnd = 24.dp
                        )
                    )
                }
            )
            .then(headerBackground)
    ) {
        // Imagen cuadrada a lo ancho (la portada se cambia desde el menú ⋮)
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .onSizeChanged { onImageHeightChanged(it.height) }
        ) {
            // El detalle carga la variante GRANDE (nunca la
            // miniatura de lista agrandada como imagen final);
            // mientras la grande llega, la miniatura ya en
            // memoria se pinta debajo para que no se vea el
            // placeholder unos ms.
            val headerContext = LocalContext.current
            val headerUri = rememberCoverUri(
                uri = coverUri,
                largeUri = coverLargeUri,
                entityKey = coverEntityKey,
                preferLarge = true
            )
            val headerThumbUri = rememberCoverUri(
                uri = coverUri,
                largeUri = coverLargeUri,
                entityKey = coverEntityKey,
                preferLarge = false
            )
            var headerLargeLoaded by remember(headerUri) {
                mutableStateOf(false)
            }
            if (!headerUri.isNullOrBlank()) {
                if (!headerLargeLoaded &&
                    !headerThumbUri.isNullOrBlank() &&
                    headerThumbUri != headerUri
                ) {
                    AsyncImage(
                        model = remember(headerThumbUri) {
                            ImageRequest.Builder(headerContext)
                                .data(Uri.parse(headerThumbUri))
                                .size(1080)
                                .diskCacheKey(headerThumbUri)
                                .build()
                        },
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                AsyncImage(
                    model = remember(headerUri) {
                        ImageRequest.Builder(headerContext)
                            .data(Uri.parse(headerUri))
                            .size(1080)
                            .diskCacheKey(headerUri)
                            .build()
                    },
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onSuccess = { headerLargeLoaded = true }
                )
            } else {
                Box(
                    Modifier
                        .fillMaxSize()
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        modifier = Modifier.size(96.dp)
                    )
                }
            }
            // Sombra superior para que la flecha de atrás se lea sobre la foto
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(96.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                Color.Black.copy(alpha = 0.45f),
                                Color.Transparent
                            )
                        )
                    )
            )
            // Esquina del perfil afiliado: logo de Aural
            // en círculo, sobre la sombra superior para
            // que contraste con cualquier foto.
            if (headerCornerBadge != null) {
                Box(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .alpha(titleAlpha)
                ) {
                    headerCornerBadge()
                }
            }
            // Sombra inferior + título y subtítulo sobre la imagen
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(if (artistProfile) 280.dp else 220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            if (artistProfile) {
                                // Degradado suave de la foto
                                // al fondo del tema: el
                                // nombre enorme vive ya sobre
                                // el fondo, legible en claro
                                // y en oscuro.
                                listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme
                                        .background
                                        .copy(alpha = 0.55f),
                                    MaterialTheme.colorScheme
                                        .background
                                )
                            } else {
                                listOf(
                                    Color.Transparent,
                                    Color.Black.copy(alpha = 0.8f)
                                )
                            }
                        )
                    )
            )
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(horizontal = 20.dp, vertical = 20.dp)
                    .alpha(titleAlpha)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = title,
                        style = if (artistProfile) {
                            MaterialTheme.typography.displayMedium
                                .copy(
                                    fontSize = 44.sp,
                                    lineHeight = 48.sp
                                )
                        } else {
                            MaterialTheme.typography.headlineLarge
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = if (artistProfile) {
                            MaterialTheme.colorScheme.onBackground
                        } else {
                            Color.White
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (titleVerified) {
                        Spacer(Modifier.width(8.dp))
                        VerifiedBadge()
                    }
                }
                // Subtítulo vacío = sin línea duplicada: el
                // dato vive en el texto de abajo (afiliado).
                if (subtitle.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (artistProfile) {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                    )
                }
                if (headerInfo != null) {
                    Spacer(Modifier.height(10.dp))
                    headerInfo()
                }
                if (downloadBadge != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = downloadBadge,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.85f))
                            .padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }
        // Botones: reproducir + aleatorio + Jam solo icono
        // + agregar/descargar. Sin texto en Jam y sin el
        // ⋮ de gestión (vive arriba, en la portada), la
        // fila cabe sin desplazar en el teléfono de
        // Dahel; el scroll horizontal queda como red en
        // pantallas muy pequeñas.
        if (artistProfile) {
            // Fila del perfil: Seguir a la izquierda,
            // aleatorio y Play grande teal a la derecha.
            // Party/descargar viven en el menú ⋮ del
            // perfil, no como iconos sueltos aquí.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (profileActions != null) {
                    profileActions()
                }
                Spacer(Modifier.weight(1f))
                IconButton(
                    onClick = onShuffle,
                    enabled = hasSongs,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shuffle, "Aleatorio",
                        tint = if (hasSongs) {
                            Color(0xFF2ED3B7)
                        } else {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                                .copy(alpha = 0.4f)
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
                Spacer(Modifier.width(6.dp))
                IconButton(
                    onClick = onPlay,
                    enabled = hasSongs,
                    modifier = Modifier
                        .size(58.dp)
                        .background(
                            if (hasSongs) {
                                Color(0xFF2ED3B7)
                            } else {
                                MaterialTheme.colorScheme
                                    .surfaceContainerHigh
                            },
                            CircleShape
                        )
                ) {
                    Icon(
                        Icons.Rounded.PlayArrow,
                        "Reproducir todo",
                        tint = if (hasSongs) {
                            Color(0xFF06302A)
                        } else {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                        },
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        } else Row(
            Modifier
                .horizontalScroll(
                    androidx.compose.foundation
                        .rememberScrollState()
                )
                .padding(horizontal = 16.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            IconButton(
                onClick = onPlay,
                modifier = Modifier
                    .size(52.dp)
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
            ) {
                Icon(Icons.Rounded.PlayArrow, "Reproducir todo",
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(28.dp))
            }
            IconButton(
                onClick = onShuffle,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(16.dp)
                    )
            ) {
                Icon(Icons.Rounded.Shuffle, "Aleatorio",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(24.dp))
            }
            // Jam solo icono (álbumes y playlists, locales
            // y online): con texto empujaba agregar,
            // descargar y el ⋮ fuera de pantalla. La
            // etiqueta vive en la descripción accesible.
            if (onStartJam != null) {
                IconButton(
                    onClick = onStartJam,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            MaterialTheme.colorScheme.primary
                                .copy(alpha = 0.16f)
                        )
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.primary
                                .copy(alpha = 0.45f),
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Icon(
                        com.aural.player.shared.AuralIcons.People,
                        contentDescription = jamLabel,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
            // v1.0.8: agregar canciones a playlists existentes.
            if (onAddSongs != null) {
                IconButton(
                    onClick = onAddSongs,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Icon(Icons.Rounded.PlaylistAdd, "Agregar canciones",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp))
                }
            }
            if (onDownloadAll != null) {
                IconButton(
                    onClick = onDownloadAll,
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                        .border(
                            1.dp,
                            MaterialTheme.colorScheme.outlineVariant,
                            RoundedCornerShape(16.dp)
                        )
                ) {
                    Icon(Icons.Rounded.Download, "Descargar todo",
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(24.dp))
                }
            }
            // v1.0.9: selector de periodo, justo al lado de los botones.
            if (periodFilter != null) {
                PeriodFilterDropdown(
                    period = periodFilter,
                    onChange = onPeriodFilterChange,
                    modifier = Modifier.height(52.dp)
                )
            }
            // Perfil de artista: Seguir / Compartir, mismo
            // cuerpo de 52 dp que el resto de la fila.
            if (profileActions != null) {
                profileActions()
            }
        }
    }
}

/** Insignia de verificado: check blanco en círculo teal. */
@Composable
internal fun VerifiedBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(Color(0xFF2ED3B7)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✓",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF06302A)
        )
    }
}

/**
 * Pantalla genérica de detalle que muestra una lista de canciones con
 * cabecera. Se reutiliza para Álbum, Artista, Playlist y Favoritas.
 */
@Composable
fun DetailScreen(
    viewModel: AuralViewModel,
    title: String,
    subtitle: String,
    songs: List<Song>,
    coverUri: String?,
    coverLargeUri: String? = null,
    coverEntityKey: String? = null,
    onBack: () -> Unit,
    onSongMenu: (Song) -> Unit,
    removableFromPlaylistId: String? = null,
    listState: androidx.compose.foundation.lazy.LazyListState = rememberLazyListState(),
    /** Id de playlist de usuario para cambiar su foto (null = sin foto editable). */
    playlistCoverId: String? = null,
    /** La playlist Descargas vacía manda a la pestaña Descargas en vez de al picker. */
    isDownloadsPlaylist: Boolean = false,
    onGoToDownloadsTab: (() -> Unit)? = null,
    /** v1.0.9: muestra el selector de periodo (solo Agregadas recientemente). */
    showPeriodFilter: Boolean = false,
    /** Detalle online cargando sus canciones (mismo molde, sin lista aún). */
    isLoading: Boolean = false,
    /** Reproducción personalizada (online pasa por la puerta de streaming). */
    onPlaySongs: ((songs: List<Song>, index: Int, shuffle: Boolean?) -> Unit)? = null,
    /** Canciones visibles con el scroll quieto (pre-resolución). */
    onVisibleSongsIdle: (List<Song>) -> Unit = {},
    /** Descargar la colección completa (solo detalle online). */
    onDownloadAll: (() -> Unit)? = null,
    /** Identificación de descarga («Descargado», «Descarga parcial · 3/10»). */
    downloadBadge: String? = null,
    /**
     * Menú ⋮ de gestión en la barra superior, sobre la
     * portada: recibe el tinte de la barra y las entradas
     * de portada a fusionar en el mismo menú (agregar
     * imagen en playlist local; el quitar ya va en la
     * gestión). Un solo ⋮ arriba, nada en la fila.
     */
    headerMenu: (@Composable (
        iconTint: Color,
        coverMenuItems: @Composable (
            dismiss: () -> Unit
        ) -> Unit
    ) -> Unit)? = null,
    /** Entradas importadas por resolver (sin archivo ni fuente). */
    unavailableEntries: List<com.aural.player.data.UnavailableSong> = emptyList(),
    onSearchUnavailable: (com.aural.player.data.UnavailableSong) -> Unit = {},
    onRemoveUnavailable: (com.aural.player.data.UnavailableSong) -> Unit = {},
    /** Tocar una por resolver abre el aviso de descarga. */
    onUnavailableTap: (com.aural.player.data.UnavailableSong) -> Unit = {},
    /** En playlists importadas, tocar una en línea sin descargar avisa. */
    promptMissingOnline: Boolean = false,
    /** Foto propia del álbum (1.5.2): manda en la cabecera sobre la
     *  portada de la primera canción, sin tocar ninguna canción. */
    headerCoverOverride: String? = null,
    /** «Empezar Jam» con esta colección; null = sin botón
     *  (artista, carpeta, mood: solo álbumes y playlists). */
    onStartJam: (() -> Unit)? = null,
    /** Perfil de artista: subtítulo de identidad en vez de
     *  «X canciones · duración» (género · bandera país). */
    headerSubtitle: String? = null,
    /** Perfil de artista: verificado junto al nombre. */
    titleVerified: Boolean = false,
    /** Perfil de artista: info en texto bajo el nombre. */
    headerInfo: (@Composable () -> Unit)? = null,
    /** Perfil afiliado: logo de Aural en la esquina. */
    headerCornerBadge: (@Composable () -> Unit)? = null,
    /** Perfil de artista: Seguir/Compartir en la fila. */
    profileActions: (@Composable () -> Unit)? = null,
    /** Tinte suave tras los botones (mesh del perfil). */
    headerTint: Color? = null,
    /** Perfil: redes/bio/destacada/novedades/galería entre
     *  la cabecera y la lista. Con esto, un perfil sin
     *  canciones sigue siendo perfil, no lista vacía. */
    contentBeforeSongs: (@Composable () -> Unit)? = null,
    /** Perfil: «Más artistas afiliados» al cierre. */
    contentAfterSongs: (@Composable () -> Unit)? = null,
    /**
     * Modo perfil de artista (opt-in, default apagado):
     * rediseño foto grande/nombre enorme/Seguir/Play teal.
     * Álbumes, playlists y favoritos no lo activan y se
     * ven exactamente como siempre.
     */
    artistProfile: Boolean = false,
    /**
     * Menú ⋮ del perfil de artista (sheet de opciones):
     * recibe el tinte de la barra superior. Solo en modo
     * artista; el ⋮ de gestión sigue siendo headerMenu.
     */
    artistOptionsMenu: (@Composable (iconTint: Color) -> Unit)? =
        null
) {
    // Etiqueta Jam: «Jam» cuando hay selector de destino
    // (sala actual no-estación con permiso de añadir).
    val jamStateForLabel by viewModel.radioJam.state
        .collectAsStateWithLifecycle()
    val jamLabel = if (
        jamStateForLabel.room != null &&
        jamStateForLabel.room?.isStation != true &&
        jamStateForLabel.canAddToQueue
    ) {
        "Aural Party"
    } else {
        "Empezar Aural Party"
    }
    val playerState by viewModel.playerState.collectAsStateWithLifecycle()
    val downloadedOnlineMedia by viewModel.downloadedOnlineMedia
        .collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()
    val customCovers by viewModel.customCovers.collectAsStateWithLifecycle()
    val customMetadata by viewModel.customMetadata.collectAsStateWithLifecycle()

    // Colapso del header: al subir, la imagen se va y la barra superior
    // muestra solo título + flecha (el título no se duplica: cuando el
    // header está expandido vive sobre la imagen, no en la barra)
    var headerHeightPx by remember { mutableStateOf(1) }
    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / headerHeightPx.toFloat()).coerceIn(0f, 1f)
        }
    }
    // El título grande se desvanece cuando el scroll pasa el 75% de la
    // imagen: así no choca con el título de la barra al colapsar
    var imageHeightPx by remember { mutableStateOf(1) }
    val imageScrollFraction =
        if (listState.firstVisibleItemIndex > 0) 1f
        else (listState.firstVisibleItemScrollOffset / imageHeightPx.toFloat()).coerceIn(0f, 1f)
    val bigTitleAlpha = if (imageScrollFraction < 0.75f) 1f
        else (1f - (imageScrollFraction - 0.75f) / 0.25f).coerceIn(0f, 1f)

    // Foto de playlist: el menú ⋮ abre el selector de imágenes;
    // la imagen elegida pasa por el editor de recorte 1:1 antes de guardarse
    var pendingCropUri by remember { mutableStateOf<String?>(null) }
    val cropScope = rememberCoroutineScope()
    val cropContext = LocalContext.current
    val coverPicker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { pendingCropUri = it.toString() }
    }
    val playlistCovers by viewModel.playlistCovers.collectAsStateWithLifecycle()

    // v1.0.9: el picker de canciones sirve para playlists vacías Y existentes.
    var showPicker by remember { mutableStateOf(false) }
    // v1.0.9: filtro por periodo en Agregadas recientemente.
    var recentPeriod by remember { mutableStateOf(RecentPeriod.ALL) }
    val visibleSongs = if (showPeriodFilter) {
        val cutoff = recentPeriod.cutoffSeconds()
        if (cutoff == null) songs else songs.filter { it.dateAddedSec >= cutoff }
    } else songs
    val playDetailSongs: (List<Song>, Int, Boolean?) -> Unit = { list, index, shuffle ->
        if (onPlaySongs != null) {
            onPlaySongs(list, index, shuffle)
        } else {
            viewModel.playSongs(list, index, shuffle, fromPlaylistId = removableFromPlaylistId)
        }
    }
    // Confirmar el recorte: guarda el cuadrado y lo pone de portada
    val cropConfirm: (Bitmap) -> Unit = { cropped ->
        pendingCropUri = null
        val pid = playlistCoverId
        cropScope.launch {
            val saved = if (pid != null) saveCroppedCover(cropContext, pid, cropped) else null
            if (saved != null && pid != null) viewModel.setPlaylistCover(pid, saved)
        }
    }
    // Alto de la barra de estado: la barra colapsada se extiende hacia
    // arriba para cubrir la franja del notch con su mismo color
    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

    // v1.0.8: picker de canciones para playlists vacías y existentes.
    // Vive AQUÍ, antes del return temprano de las listas vacías: si no,
    // en una playlist recién creada el botón "Agregar canciones" no abría
    // nada (bug reportado por Purry, 2026-11-07). Las que ya están en la
    // playlist aparecen marcadas y no se duplican.
    if (showPicker && removableFromPlaylistId != null) {
        SongPickerDialog(
            songs = viewModel.library.collectAsStateWithLifecycle().value.songs,
            preselected = songs.map { it.id }.toSet(),
            onDismiss = { showPicker = false },
            onConfirm = { selected ->
                val existing = songs.map { it.id }.toSet()
                selected.forEach { song ->
                    if (song.id !in existing) {
                        viewModel.addToPlaylist(removableFromPlaylistId, song.id)
                    }
                }
                showPicker = false
            }
        )
    }

    if (visibleSongs.isEmpty() && contentBeforeSongs == null &&
        profileActions == null && !artistProfile
    ) {
        Column(Modifier.fillMaxSize()) {
            // ---- Barra superior con volver ----
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.Rounded.ArrowBack, "Volver")
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                // v1.0.9: el selector también aquí, si no al filtrar a un
                // periodo sin canciones no habría forma de volver.
                if (showPeriodFilter) {
                    PeriodFilterDropdown(
                        period = recentPeriod,
                        onChange = { recentPeriod = it }
                    )
                }
                if (headerMenu != null) {
                    val pid = playlistCoverId
                    headerMenu(
                        MaterialTheme.colorScheme.onSurface
                    ) { dismiss ->
                        if (pid != null) {
                            DropdownMenuItem(
                                text = { Text("Agregar imagen") },
                                onClick = {
                                    dismiss()
                                    coverPicker.launch("image/*")
                                }
                            )
                        }
                    }
                }
                if (artistOptionsMenu != null) {
                    artistOptionsMenu(
                        MaterialTheme.colorScheme.onSurface
                    )
                } else if (playlistCoverId != null) {
                    val pid = playlistCoverId
                    CoverMenuButton(
                        hasCustomCover = !playlistCovers[pid].isNullOrBlank(),
                        iconTint = MaterialTheme.colorScheme.onSurface,
                        onAddImage = { coverPicker.launch("image/*") },
                        onRemoveImage = { viewModel.setPlaylistCover(pid, "") }
                    )
                }
            }

            // Placeholder premium para listas vacías. Cargando,
            // el logo-ecualizador va en el centro de la
            // pantalla, no arriba pegado a la barra.
            Column(
                modifier = if (isLoading) {
                    Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp)
                } else {
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 48.dp, horizontal = 32.dp)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = if (isLoading) {
                    Arrangement.Center
                } else {
                    Arrangement.Top
                }
            ) {
                if (isLoading) {
                    AuralLoadingIndicator(color = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(24.dp))
                    Text(
                        "Cargando…",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                } else {
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.1f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.MusicNote,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(56.dp)
                    )
                }
                Spacer(Modifier.height(24.dp))
                Text(
                    "Todo tranquilo por aquí...",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    if (showPeriodFilter && songs.isNotEmpty())
                        "No hay canciones agregadas en este periodo. Prueba con otro."
                    else "Esta lista está esperando su primera canción. ¿Le damos vida?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                }
                if (removableFromPlaylistId != null && removableFromPlaylistId != FAVORITES_ID) {
                    Spacer(Modifier.height(24.dp))
                    Button(
                        onClick = {
                            if (isDownloadsPlaylist) onGoToDownloadsTab?.invoke()
                            else showPicker = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Agregar canciones", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            // El picker vive a nivel de DetailScreen (v1.0.8) para que sirva
            // también desde el botón de la cabecera.
            // Editor de recorte tras elegir imagen en la galería
            CropDialogHost(
                pendingCropUri = pendingCropUri,
                playlistCoverId = playlistCoverId,
                onDismiss = { pendingCropUri = null },
                onConfirm = cropConfirm
            )
        }
        return
    }

        val headerCustomCover =
            visibleSongs.firstOrNull()?.let { customCovers[it.id] }
        val headerCoverUri = when {
            !headerCoverOverride.isNullOrBlank() -> headerCoverOverride
            playlistCoverId != null && playlistCovers[playlistCoverId] != null ->
                playlistCovers[playlistCoverId]
            else -> headerCustomCover ?: coverUri
        }
        val headerCoverLargeUri = when {
            !headerCoverOverride.isNullOrBlank() -> null
            playlistCoverId != null &&
                playlistCovers[playlistCoverId] != null -> null
            headerCustomCover != null -> null
            else -> coverLargeUri
                ?: visibleSongs.firstOrNull()?.albumArtLargeUri
        }
        val headerCoverEntityKey = coverEntityKey
            ?: visibleSongs.firstOrNull()?.onlineVideoId?.let { "song:$it" }

        // ---- Lista de canciones (reordenable en playlists) ----
        // El estado viene de fuera: sobrevive a la navegación y la lista
        // queda donde estaba al volver atrás.
        val detailHaptics = LocalHapticFeedback.current
        // En playlists el reorden es LOCAL e instantáneo, como la cola (que vive
        // en memoria): el orden definitivo se guarda una sola vez, al soltar.
        val reorderable = removableFromPlaylistId != null
        var displaySongs by remember(removableFromPlaylistId) { mutableStateOf(visibleSongs) }
        val moveLocal: (Int, Int) -> Unit = { from, to ->
            val current = displaySongs
            if (from in current.indices && to in current.indices && from != to) {
                val reordered = current.toMutableList()
                reordered.add(to, reordered.removeAt(from))
                displaySongs = reordered
            }
        }
        // Reorden con sh.calvin.reorderable (la librería de InnerTune/OuterTune):
        // agarradera, auto-scroll de borde y vecinos que se deslizan, de serie.
        // El padding inferior aparta la zona de auto-scroll del MiniPlayer.
        val reorderableState = rememberReorderableLazyListState(
            listState,
            scrollThresholdPadding = PaddingValues(bottom = 96.dp)
        ) { from, to ->
            // El header ocupa el índice 0 de la lista: las canciones van +1
            if (reorderable && from.index >= 1 && to.index >= 1) {
                moveLocal(from.index - 1, to.index - 1)
                detailHaptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
        // Seguir a la fuente cuando cambia por fuera (altas/bajas), nunca a mitad de arrastre
        LaunchedEffect(visibleSongs) {
            if (!reorderableState.isAnyItemDragging && displaySongs.map { it.id } != visibleSongs.map { it.id }) {
                displaySongs = visibleSongs
            }
        }
        // Al soltar, persistir el orden local si difiere del guardado
        LaunchedEffect(reorderableState.isAnyItemDragging) {
            val pid = removableFromPlaylistId
            if (!reorderableState.isAnyItemDragging && pid != null &&
                displaySongs.map { it.id } != songs.map { it.id }
            ) {
                if (pid == FAVORITES_ID) {
                    viewModel.setFavoriteOrder(displaySongs.map { it.id })
                } else {
                    viewModel.setPlaylistOrder(pid, displaySongs.map { it.id })
                }
            }
        }
        val listSongs = if (reorderable) displaySongs else visibleSongs
        // Orden unificado con las por resolver en su posición:
        // (índice de canción, canción) o (posición, null).
        val unifiedRows = remember(listSongs, unavailableEntries) {
            val byPos = unavailableEntries.associateBy { it.position }
            val total = listSongs.size + unavailableEntries.size
            val rows = mutableListOf<Pair<Int, Song?>>()
            var songIndex = 0
            for (position in 0 until total) {
                if (byPos.containsKey(position)) {
                    rows += position to null
                } else if (songIndex < listSongs.size) {
                    rows += songIndex to listSongs[songIndex]
                    songIndex++
                }
            }
            rows
        }
        // Clave compuesta estable (id + nº de aparición): una
        // playlist puede traer la misma canción dos veces y la
        // clave solo-id crashearía con «Key was already used».
        // El reorden mueve por índice, así que la clave solo
        // necesita ser única por aparición.
        val listKeys = remember(listSongs) {
            val counts = mutableMapOf<Long, Int>()
            listSongs.map { song ->
                val occurrence = counts.getOrDefault(song.id, 0)
                counts[song.id] = occurrence + 1
                "${song.id}#$occurrence"
            }
        }
        // Pre-resolución solo con el scroll quieto (~600 ms);
        // el índice 0 de la lista es la cabecera.
        LaunchedEffect(listState, listSongs) {
            snapshotFlow { listState.isScrollInProgress }
                .distinctUntilChanged()
                .collect { scrolling ->
                    if (!scrolling) {
                        delay(600)
                        if (!listState.isScrollInProgress) {
                            val visible =
                                listState.layoutInfo.visibleItemsInfo
                                    .mapNotNull {
                                        listSongs.getOrNull(it.index - 1)
                                    }
                            if (visible.isNotEmpty()) {
                                onVisibleSongsIdle(visible)
                            }
                        }
                    }
                }
        }

        Box(Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            // Lámina de la lista: la cabecera (bloque opaco con esquinas
            // inferiores redondeadas) queda encima; debajo, las canciones
            // viven sobre surfaceContainerLowest. Sin clip en la lista:
            // recortarla redondearía también las esquinas superiores de
            // la foto de portada.
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.surfaceContainerLowest),
            contentPadding = PaddingValues(bottom = 100.dp)
        ) {
            item {
                DetailHeader(
                    coverUri = headerCoverUri,
                    coverLargeUri = headerCoverLargeUri,
                    coverEntityKey = headerCoverEntityKey,
                    title = title,
                    subtitle = headerSubtitle
                        ?: "${visibleSongs.size} canciones · ${formatDuration(visibleSongs.sumOf { it.durationMs })}",
                    onPlay = { playDetailSongs(visibleSongs, 0, null) },
                    onShuffle = { playDetailSongs(visibleSongs.shuffled(), 0, true) },
                    // v1.0.8: agregar canciones a playlists de usuario existentes.
                    onAddSongs = if (removableFromPlaylistId != null &&
                        removableFromPlaylistId != FAVORITES_ID && !isDownloadsPlaylist
                    ) {
                        { showPicker = true }
                    } else null,
                    onDownloadAll = onDownloadAll,
                    downloadBadge = downloadBadge,
                    onStartJam = onStartJam,
                    jamLabel = jamLabel,
                    // v1.0.9: selector de periodo (solo Agregadas recientemente).
                    periodFilter = if (showPeriodFilter) recentPeriod else null,
                    onPeriodFilterChange = { recentPeriod = it },
                    titleAlpha = bigTitleAlpha,
                    titleVerified = titleVerified,
                    headerInfo = headerInfo,
                    headerCornerBadge = headerCornerBadge,
                    profileActions = profileActions,
                    headerTint = headerTint,
                    artistProfile = artistProfile,
                    hasSongs = visibleSongs.isNotEmpty(),
                    onImageHeightChanged = { imageHeightPx = it },
                    modifier = Modifier.onSizeChanged { headerHeightPx = it.height }
                )
            }
            if (contentBeforeSongs != null) {
                item(key = "profile_before_songs") {
                    contentBeforeSongs()
                }
            }
            if (unavailableEntries.isEmpty()) {
            itemsIndexed(listSongs, key = { index, _ -> listKeys[index] }) { index, song ->
                if (reorderable) {
                    ReorderableItem(reorderableState, key = listKeys[index]) { isDragging ->
                        SongRow(
                            title = customMetadata[song.id]?.first?.ifBlank { song.title } ?: song.title,
                            subtitle = customMetadata[song.id]?.second?.ifBlank { song.artist } ?: song.artist,
                            coverUri = customCovers[song.id] ?: song.albumArtUri,
                            coverLargeUri = if (customCovers[song.id] == null) {
                                song.albumArtLargeUri
                            } else {
                                null
                            },
                            coverEntityKey = song.onlineVideoId
                                ?.let { "song:$it" }
                                ?: song.podcastFeedUrl?.let { "podcast:$it" },
                            durationMs = song.durationMs,
                            isPlaying = song.id == playerState.currentSong?.id,
                            onlineBadge = song.isOnline,
                            onClick = {
                                if (
                                    promptMissingOnline &&
                                    song.isOnline &&
                                    downloadedOnlineMedia[song.onlineVideoId] == null
                                ) {
                                    viewModel.requestOnlineMissingPrompt(
                                        song, listSongs, index
                                    )
                                } else {
                                    playDetailSongs(listSongs, index, null)
                                }
                            },
                            modifier = Modifier.graphicsLayer {
                                scaleX = if (isDragging) 1.03f else 1f
                                scaleY = if (isDragging) 1.03f else 1f
                            },
                            trailing = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    // Tres puntos: el mismo menú de la biblioteca; abierto
                                    // desde una playlist trae "Eliminar de la lista" en
                                    // vez de "Añadir a playlist"
                                    TextButton(onClick = { onSongMenu(song) }) {
                                        Text("···", style = MaterialTheme.typography.titleMedium)
                                    }
                                    Icon(
                                        Icons.Rounded.DragHandle,
                                        contentDescription = "Arrastrar para reordenar",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier
                                            .draggableHandle()
                                            .size(28.dp)
                                    )
                                }
                            }
                        )
                    }
                } else {
                    SongRow(
                        title = customMetadata[song.id]?.first?.ifBlank { song.title } ?: song.title,
                        subtitle = customMetadata[song.id]?.second?.ifBlank { song.artist } ?: song.artist,
                        coverUri = customCovers[song.id] ?: song.albumArtUri,
                        coverLargeUri = if (customCovers[song.id] == null) {
                            song.albumArtLargeUri
                        } else {
                            null
                        },
                        coverEntityKey = song.onlineVideoId
                            ?.let { "song:$it" }
                            ?: song.podcastFeedUrl?.let { "podcast:$it" },
                        durationMs = song.durationMs,
                        isPlaying = song.id == playerState.currentSong?.id,
                        onlineBadge = song.isOnline,
                        onClick = {
                                if (
                                    promptMissingOnline &&
                                    song.isOnline &&
                                    downloadedOnlineMedia[song.onlineVideoId] == null
                                ) {
                                    viewModel.requestOnlineMissingPrompt(
                                        song, listSongs, index
                                    )
                                } else {
                                    playDetailSongs(listSongs, index, null)
                                }
                            },
                        trailing = {
                            TextButton(onClick = { onSongMenu(song) }) {
                                Text("···", style = MaterialTheme.typography.titleMedium)
                            }
                        }
                    )
                }
            }
            } else {
                // Lista unificada en el orden original: las por
                // resolver ocupan su posición, no el fondo. Mientras
                // queden por resolver no se reordena arrastrando.
                items(
                    unifiedRows,
                    key = { row ->
                        val song = row.second
                        if (song != null) {
                            "song-${song.id}-${row.first}"
                        } else {
                            "unavailable-${row.first}"
                        }
                    }
                ) { row ->
                    val song = row.second
                    if (song != null) {
                        val index = row.first
                        SongRow(
                            title = customMetadata[song.id]?.first?.ifBlank { song.title } ?: song.title,
                            subtitle = customMetadata[song.id]?.second?.ifBlank { song.artist } ?: song.artist,
                            coverUri = customCovers[song.id] ?: song.albumArtUri,
                            coverLargeUri = if (customCovers[song.id] == null) {
                                song.albumArtLargeUri
                            } else {
                                null
                            },
                            coverEntityKey = song.onlineVideoId
                                ?.let { "song:$it" }
                                ?: song.podcastFeedUrl?.let { "podcast:$it" },
                            durationMs = song.durationMs,
                            isPlaying = song.id == playerState.currentSong?.id,
                            onlineBadge = song.isOnline,
                            onClick = {
                                if (
                                    promptMissingOnline &&
                                    song.isOnline &&
                                    downloadedOnlineMedia[song.onlineVideoId] == null
                                ) {
                                    viewModel.requestOnlineMissingPrompt(
                                        song, listSongs, index
                                    )
                                } else {
                                    playDetailSongs(listSongs, index, null)
                                }
                            },
                            trailing = {
                                TextButton(onClick = { onSongMenu(song) }) {
                                    Text("···", style = MaterialTheme.typography.titleMedium)
                                }
                            }
                        )
                    } else {
                        val entry = unavailableEntries.first {
                            it.position == row.first
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onUnavailableTap(entry) }
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    entry.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    if (entry.artist.isBlank()) {
                                        "No disponible"
                                    } else {
                                        "${entry.artist} · No disponible"
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            TextButton(onClick = { onSearchUnavailable(entry) }) {
                                Text("Buscar")
                            }
                            IconButton(onClick = { onRemoveUnavailable(entry) }) {
                                Icon(Icons.Rounded.Close, "Quitar de la lista")
                            }
                        }
                    }
                }
            }
            if (contentAfterSongs != null) {
                item(key = "profile_after_songs") {
                    contentAfterSongs()
                }
            }
        }
            // Barra superior superpuesta: fondo y título aparecen solo
            // cuando el header se colapsa al subir. La columna sube hasta
            // el borde de la pantalla para que la franja del notch tenga
            // el mismo color que la barra (surfaceContainer, como el Now Playing)
            Column(
                Modifier
                    .fillMaxWidth()
                    .offset(y = -statusBarTop)
                    .shadow(elevation = 8.dp * collapseFraction)
                    .background(
                        MaterialTheme.colorScheme.surfaceContainer.copy(alpha = collapseFraction)
                    )
                    // La barra consume sus toques: sin esto, un toque en
                    // la barra cae en la lista que queda detrás
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown().consume()
                            do {
                                val event = awaitPointerEvent()
                                event.changes.forEach { it.consume() }
                            } while (event.changes.any { it.pressed })
                        }
                    }
            ) {
                Spacer(Modifier.fillMaxWidth().height(statusBarTop))
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.Rounded.ArrowBack,
                            "Volver",
                            tint = lerp(
                                Color.White,
                                MaterialTheme.colorScheme.onSurface,
                                collapseFraction
                            )
                        )
                    }
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .weight(1f)
                            .alpha(collapseFraction),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (headerMenu != null) {
                        val pid = playlistCoverId
                        headerMenu(
                            lerp(
                                Color.White,
                                MaterialTheme.colorScheme.onSurface,
                                collapseFraction
                            )
                        ) { dismiss ->
                            if (pid != null) {
                                DropdownMenuItem(
                                    text = {
                                        Text("Agregar imagen")
                                    },
                                    onClick = {
                                        dismiss()
                                        coverPicker.launch(
                                            "image/*"
                                        )
                                    }
                                )
                            }
                        }
                    }
                    if (artistOptionsMenu != null) {
                        artistOptionsMenu(
                            lerp(
                                Color.White,
                                MaterialTheme.colorScheme.onSurface,
                                collapseFraction
                            )
                        )
                    } else if (playlistCoverId != null) {
                        val pid = playlistCoverId
                        CoverMenuButton(
                            hasCustomCover = !playlistCovers[pid].isNullOrBlank(),
                            iconTint = lerp(
                                Color.White,
                                MaterialTheme.colorScheme.onSurface,
                                collapseFraction
                            ),
                            onAddImage = { coverPicker.launch("image/*") },
                            onRemoveImage = { viewModel.setPlaylistCover(pid, "") }
                        )
                    }
                }
            }
        }
        // Editor de recorte tras elegir imagen en la galería
        CropDialogHost(
            pendingCropUri = pendingCropUri,
            playlistCoverId = playlistCoverId,
            onDismiss = { pendingCropUri = null },
            onConfirm = cropConfirm
        )
}


/**
 * Menú ⋮ de portada (solo playlists): agregar imagen o eliminar la
 * actual. Sin foto personalizada, el header vuelve a su imagen por
 * defecto (portada de la primera canción o la nota musical).
 */
@Composable
private fun CoverMenuButton(
    hasCustomCover: Boolean,
    iconTint: Color,
    onAddImage: () -> Unit,
    onRemoveImage: () -> Unit
) {
    var expanded by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { expanded = true }) {
            Icon(Icons.Rounded.MoreVert, "Opciones de portada", tint = iconTint)
        }
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Agregar imagen") },
                onClick = { expanded = false; onAddImage() }
            )
            if (hasCustomCover) {
                DropdownMenuItem(
                    text = { Text("Eliminar imagen") },
                    onClick = { expanded = false; onRemoveImage() }
                )
            }
        }
    }
}

/** Muestra el editor de recorte cuando hay una imagen pendiente. */
@Composable
private fun CropDialogHost(
    pendingCropUri: String?,
    playlistCoverId: String?,
    onDismiss: () -> Unit,
    onConfirm: (Bitmap) -> Unit
) {
    val pid = playlistCoverId
    if (pendingCropUri != null && pid != null) {
        CropImageDialog(
            imageUri = pendingCropUri,
            onDismiss = onDismiss,
            onConfirm = onConfirm
        )
    }
}


@Composable
private fun SongPickerDialog(
    songs: List<Song>,
    preselected: Set<Long> = emptySet(),
    onDismiss: () -> Unit,
    onConfirm: (List<Song>) -> Unit
) {
    var selected by remember { mutableStateOf(preselected) }
    var query by remember { mutableStateOf("") }
    val filtered = remember(songs, query) {
        if (query.isBlank()) songs
        else songs.filter {
            it.title.contains(query, ignoreCase = true) ||
            it.artist.contains(query, ignoreCase = true)
        }
    }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Agregar canciones") },
        text = {
            Column(modifier = Modifier.heightIn(max = 400.dp)) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text("Buscar") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                LazyColumn(modifier = Modifier.weight(1f)) {
                    items(filtered.distinctBy { it.id }, key = { it.id }) { song ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selected = if (song.id in selected) {
                                        selected - song.id
                                    } else {
                                        selected + song.id
                                    }
                                }
                                .padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Checkbox(
                                checked = song.id in selected,
                                onCheckedChange = null
                            )
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(song.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    song.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(songs.filter { it.id in selected }) },
                enabled = selected.isNotEmpty()
            ) { Text("Agregar (${selected.size})") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        }
    )
}