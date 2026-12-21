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
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aural.player.ui.components.AuralFixedSheet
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
import com.aural.player.ui.components.AuriImage
import com.aural.player.ui.components.AuriPose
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import com.aural.player.youtube.OnlineCollectionResult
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
    /** Arte de cabecera («Tu mood», icono PNG): sustituye
     *  la portada, sin cargar ninguna imagen. */
    headerArtwork: (@Composable () -> Unit)? = null,
    /** Perfil afiliado: logo de Aural en la esquina. */
    headerCornerBadge: (@Composable () -> Unit)? = null,
    /** Perfil de artista: Seguir/Compartir en la fila. */
    profileActions: (@Composable () -> Unit)? = null,
    /**
     * Acción ancha a la derecha de la fila Play +
     * aleatorio del molde perfil («Tu mood»: su
     * selector). Ocupa el hueco flexible alineada al
     * final; el contenido cede con elipsis en
     * pantallas pequeñas sin tapar Play/aleatorio.
     */
    headerRowAction: (@Composable RowScope.() -> Unit)? = null,
    /** «N canciones · duración» bajo la info fina, una sola vez. */
    countsLine: String? = null,
    /**
     * Molde perfil (opt-in): foto/portada grande con
     * degradado suave al fondo del tema, título enorme,
     * info fina y fila con Play grande del tema y
     * aleatorio a la izquierda, acciones a la derecha.
     * Artista, álbum, playlist, «Tu mood» y «Porque
     * escuchas» lo activan; carpeta queda como siempre.
     */
    profileHeader: Boolean = false,
    /** Hay canciones para Play/aleatorio en modo perfil. */
    hasSongs: Boolean = true,
    modifier: Modifier = Modifier
) {
    // Cabecera como un bloque: fondo propio detrás de la fila de botones
    // y esquinas inferiores redondeadas; la foto cubre la parte superior
    // y el fondo solo se ve detrás de los botones.
    val headerBackground = if (profileHeader) {
        // El perfil respira sobre el fondo del tema: la
        // foto se funde en él, sin tarjeta ni caja dura.
        Modifier.background(MaterialTheme.colorScheme.background)
    } else {
        Modifier.background(
            MaterialTheme.colorScheme.surfaceContainerLow
        )
    }
    Column(
        modifier
            .then(
                if (profileHeader) {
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
            if (headerArtwork != null) {
                // «Tu mood»: icono PNG grande, cero
                // portada y cero red en la cabecera.
                Box(Modifier.fillMaxSize()) {
                    headerArtwork()
                }
            } else if (!headerUri.isNullOrBlank()) {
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
                    .height(if (profileHeader) 280.dp else 220.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            if (profileHeader) {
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
                        style = if (profileHeader) {
                            MaterialTheme.typography.displayMedium
                                .copy(
                                    fontSize = 44.sp,
                                    lineHeight = 48.sp
                                )
                        } else {
                            MaterialTheme.typography.headlineLarge
                        },
                        fontWeight = FontWeight.ExtraBold,
                        color = if (profileHeader) {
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
                        color = if (profileHeader) {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                        } else {
                            Color.White.copy(alpha = 0.85f)
                        }
                    )
                }
                if (!countsLine.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = countsLine,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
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
                        color = MaterialTheme.colorScheme.onPrimary,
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
        if (profileHeader) {
            // Fila del molde perfil: Play y aleatorio
            // a la izquierda; las acciones (Seguir en
            // artista; Party, descargar y periodo en
            // álbum/playlist) a la derecha. Agregar
            // canciones en playlist va en su botón
            // visible bajo la cabecera.
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                IconButton(
                    onClick = onPlay,
                    enabled = hasSongs,
                    modifier = Modifier
                        .size(58.dp)
                        .background(
                            if (hasSongs) {
                                MaterialTheme.colorScheme.primary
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
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                        },
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onShuffle,
                    enabled = hasSongs,
                    modifier = Modifier.size(48.dp)
                ) {
                    Icon(
                        Icons.Rounded.Shuffle, "Aleatorio",
                        tint = if (hasSongs) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme
                                .onSurfaceVariant
                                .copy(alpha = 0.4f)
                        },
                        modifier = Modifier.size(26.dp)
                    )
                }
                if (headerRowAction != null) {
                    Box(
                        Modifier.weight(1f),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            headerRowAction()
                        }
                    }
                } else {
                    Spacer(Modifier.weight(1f))
                }
                if (profileActions != null) {
                    profileActions()
                }
                // Sin canciones no hay Party que empezar.
                if (onStartJam != null && hasSongs) {
                    IconButton(
                        onClick = onStartJam,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.primary
                                    .copy(alpha = 0.16f)
                            )
                            .border(
                                1.dp,
                                MaterialTheme.colorScheme.primary
                                    .copy(alpha = 0.45f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            com.aural.player.shared.AuralIcons.People,
                            contentDescription = jamLabel,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (onDownloadAll != null) {
                    IconButton(
                        onClick = onDownloadAll,
                        modifier = Modifier
                            .size(44.dp)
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
                            )
                    ) {
                        Icon(
                            Icons.Rounded.Download,
                            contentDescription = "Descargar todo",
                            tint = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (periodFilter != null) {
                    PeriodFilterDropdown(
                        period = periodFilter,
                        onChange = onPeriodFilterChange,
                        modifier = Modifier.height(44.dp)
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

/** Insignia de verificado: check en círculo del tema. */
@Composable
internal fun VerifiedBadge(modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(24.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primary),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✓",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.ExtraBold,
            color = MaterialTheme.colorScheme.onPrimary
        )
    }
}

/**
 * Opción del menú ⋮ de un detalle (álbum, playlist local,
 * guardada online): ícono + texto, solo opciones reales.
 */
data class DetailMenuOption(
    val label: String,
    val icon: ImageVector,
    val destructive: Boolean = false,
    val onClick: () -> Unit
)

/**
 * El único ⋮ del detalle, tipo sheet como el del artista:
 * portada y título arriba y filas ícono+texto. Álbum y
 * playlists lo comparten; nadie pinta un segundo ⋮.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DetailOptionsMenu(
    title: String,
    coverUri: String?,
    iconTint: Color,
    options: List<DetailMenuOption>
) {
    if (options.isEmpty()) return
    var showSheet by remember(title) { mutableStateOf(false) }
    val context = LocalContext.current
    IconButton(onClick = { showSheet = true }) {
        Icon(
            Icons.Rounded.MoreVert,
            contentDescription = "Opciones",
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
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Default.MusicNote,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                                .copy(alpha = 0.5f),
                            modifier = Modifier.size(26.dp)
                        )
                        if (!coverUri.isNullOrBlank()) {
                            AsyncImage(
                                model = remember(coverUri) {
                                    ImageRequest.Builder(context)
                                        .data(Uri.parse(coverUri))
                                        .size(240)
                                        .diskCacheKey(coverUri)
                                        .build()
                                },
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                    Spacer(Modifier.width(14.dp))
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(Modifier.height(8.dp))
                Column(
                    Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(
                            rememberScrollState()
                        )
                ) {
                options.forEach { option ->
                    val rowColor = if (option.destructive) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showSheet = false
                                option.onClick()
                            }
                            .padding(
                                horizontal = 20.dp, vertical = 14.dp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            Modifier.size(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                option.icon,
                                contentDescription = null,
                                tint = rowColor
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                        Text(
                            text = option.label,
                            style = MaterialTheme.typography.bodyLarge,
                            color = rowColor
                        )
                    }
                }
                }
            }
        }
    }
}

/**
 * El ⋮ de la barra superior, uno solo siempre: gestión
 * (headerMenu) manda; si no, el sheet del artista; si no,
 * solo las opciones de foto de la playlist. Antes la rama
 * vacía y la barra colapsada pintaban gestión + portada
 * como dos ⋮ a la vez.
 */
@Composable
private fun DetailTopMenu(
    title: String,
    coverUri: String?,
    iconTint: Color,
    headerMenu: (@Composable (
        iconTint: Color,
        coverOptions: List<DetailMenuOption>
    ) -> Unit)?,
    optionsMenu: (@Composable (iconTint: Color) -> Unit)?,
    coverOptions: List<DetailMenuOption>
) {
    when {
        headerMenu != null -> headerMenu(iconTint, coverOptions)
        optionsMenu != null -> optionsMenu(iconTint)
        coverOptions.isNotEmpty() -> DetailOptionsMenu(
            title = title,
            coverUri = coverUri,
            iconTint = iconTint,
            options = coverOptions
        )
    }
}

/** Título normalizado para excluir el álbum actual de «Más de». */
private fun normalizeAlbumTitle(value: String): String =
    java.text.Normalizer.normalize(
        value.lowercase().trim(),
        java.text.Normalizer.Form.NFD
    ).replace(Regex("\\p{Mn}+"), "")
        .replace(Regex("[^a-z0-9]+"), " ")
        .trim()

/**
 * «Más de [artista]» al final del álbum (local y online):
 * álbumes online en tarjetas horizontales tocables. Carga
 * elegante sin bloquear la lista; si falla o no hay nada,
 * la sección simplemente no aparece. El álbum actual se
 * excluye por título normalizado.
 */
@Composable
fun MoreFromArtistSection(
    artist: String,
    sectionTitle: String,
    excludeTitle: String,
    fetchAlbums: suspend () -> List<OnlineCollectionResult>,
    onOpenAlbum: (OnlineCollectionResult) -> Unit
) {
    if (artist.isBlank()) return
    var loading by remember(artist) { mutableStateOf(true) }
    var albums by remember(artist) {
        mutableStateOf<List<OnlineCollectionResult>>(emptyList())
    }
    LaunchedEffect(artist) {
        loading = true
        val fetched = runCatching { fetchAlbums() }
            .getOrDefault(emptyList())
        val excluded = normalizeAlbumTitle(excludeTitle)
        albums = fetched.filter {
            normalizeAlbumTitle(it.title) != excluded
        }
        loading = false
    }
    if (!loading && albums.isEmpty()) return
    val context = LocalContext.current
    Column(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 16.dp)
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = 0.9f,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
    ) {
        Text(
            text = sectionTitle,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 16.dp)
        )
        Spacer(Modifier.height(12.dp))
        if (loading) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(72.dp),
                contentAlignment = Alignment.Center
            ) {
                AuralLoadingIndicator(
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(albums, key = { it.url }) { album ->
                    // Tarjeta limpia: sin cuadro ni clip
                    // exterior que tape título o info;
                    // solo la portada lleva su radio.
                    Column(
                        Modifier
                            .width(148.dp)
                            .clickable { onOpenAlbum(album) }
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .background(
                                    MaterialTheme.colorScheme
                                        .surfaceVariant
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MusicNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                                    .copy(alpha = 0.5f),
                                modifier = Modifier.size(40.dp)
                            )
                            val cover = album.thumbnailLargeUrl
                                ?: album.thumbnailUrl
                            if (!cover.isNullOrBlank()) {
                                AsyncImage(
                                    model = remember(cover) {
                                        ImageRequest.Builder(context)
                                            .data(Uri.parse(cover))
                                            .size(480)
                                            .diskCacheKey(cover)
                                            .build()
                                    },
                                    contentDescription = album.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = album.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        )
                        val albumYear = album.year
                            ?.takeIf { it > 0 }
                        val albumLine = when {
                            album.subtitle.isBlank() ->
                                albumYear?.toString() ?: ""
                            albumYear != null &&
                                !album.subtitle.contains(
                                    albumYear.toString()
                                ) ->
                                "$albumYear · ${album.subtitle}"
                            else -> album.subtitle
                        }
                        if (albumLine.isNotBlank()) {
                            Text(
                                text = albumLine,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .padding(horizontal = 2.dp)
                            )
                        }
                    }
                }
            }
        }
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
     * portada: recibe el tinte de la barra y las opciones
     * de portada a fusionar en el mismo sheet (agregar y
     * quitar imagen en playlist local). Un solo ⋮ arriba,
     * nada en la fila: si hay headerMenu, es EL menú.
     */
    headerMenu: (@Composable (
        iconTint: Color,
        coverOptions: List<DetailMenuOption>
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
    /** Arte de cabecera («Tu mood», icono PNG). */
    headerArtwork: (@Composable () -> Unit)? = null,
    /** Perfil afiliado: logo de Aural en la esquina. */
    headerCornerBadge: (@Composable () -> Unit)? = null,
    /** Perfil de artista: Seguir/Compartir en la fila. */
    profileActions: (@Composable () -> Unit)? = null,
    /**
     * Acción a la derecha de Play + aleatorio en el
     * molde perfil («Tu mood»: selector de mood).
     * Porque escuchas no lo pasa: sin selector.
     */
    headerRowAction: (@Composable RowScope.() -> Unit)? = null,
    /**
     * «N canciones · duración» bajo la info fina (álbum y
     * playlist). En artista el conteo ya vive en su línea
     * de identidad: no se duplica.
     */
    showCountsLine: Boolean = false,
    /** Perfil: redes/bio/destacada/novedades/galería entre
     *  la cabecera y la lista. Con esto, un perfil sin
     *  canciones sigue siendo perfil, no lista vacía. */
    contentBeforeSongs: (@Composable () -> Unit)? = null,
    /** Perfil: «Más artistas afiliados» al cierre. */
    contentAfterSongs: (@Composable () -> Unit)? = null,
    /**
     * Molde perfil (opt-in, default apagado): portada o
     * foto grande con degradado al tema, título enorme,
     * info fina y Play+shuffle a la izquierda. Artista,
     * álbum, playlist, mood y Porque lo activan.
     */
    profileHeader: Boolean = false,
    /**
     * Menú ⋮ del perfil de artista (sheet de opciones):
     * recibe el tinte de la barra superior. Solo se pinta
     * si no hay headerMenu: nunca dos ⋮.
     */
    optionsMenu: (@Composable (iconTint: Color) -> Unit)? =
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

    // Opciones de foto de la playlist, para fusionar en el
    // único sheet de gestión o como menú solo-foto si no
    // hay gestión (p. ej. Agregadas recientemente).
    val coverOptions: List<DetailMenuOption> =
        playlistCoverId?.let { pid ->
            listOf(
                DetailMenuOption(
                    label = "Agregar imagen",
                    icon = Icons.Rounded.Image
                ) { coverPicker.launch("image/*") }
            ) + if (!playlistCovers[pid].isNullOrBlank()) {
                listOf(
                    DetailMenuOption(
                        label = "Quitar foto",
                        icon = Icons.Rounded.Close
                    ) { viewModel.setPlaylistCover(pid, "") }
                )
            } else {
                emptyList()
            }
        } ?: emptyList()

    // Playlist de usuario editable: lleva el botón visible
    // «Agregar a esta playlist». Favoritas, Descargas, la
    // del día y recientes no.
    val editablePlaylist = removableFromPlaylistId != null &&
        removableFromPlaylistId != FAVORITES_ID &&
        !isDownloadsPlaylist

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

    // Con molde perfil, una lista vacía o cargando sigue
    // siendo detalle (cabecera + carga/vacío debajo), no
    // la pantalla vacía de carpeta/mood.
    if (visibleSongs.isEmpty() && contentBeforeSongs == null &&
        profileActions == null && !profileHeader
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
                DetailTopMenu(
                    title = title,
                    coverUri = playlistCoverId
                        ?.let { playlistCovers[it] } ?: coverUri,
                    iconTint = MaterialTheme.colorScheme.onSurface,
                    headerMenu = headerMenu,
                    optionsMenu = optionsMenu,
                    coverOptions = coverOptions
                )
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
                    AuriImage(
                        pose = when {
                            removableFromPlaylistId == FAVORITES_ID ->
                                AuriPose.EMPTY_FAVORITES
                            isDownloadsPlaylist ->
                                AuriPose.EMPTY_DOWNLOADS
                            editablePlaylist ->
                                AuriPose.EMPTY_PLAYLIST
                            else -> AuriPose.EMPTY_LIBRARY
                        },
                        modifier = Modifier.size(148.dp)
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
        // Items antes de las canciones: cabecera, contenido
        // del perfil y botón «Agregar a esta playlist». El
        // reorden y la pre-resolución descuentan ese offset.
        val headerItemCount = 1 +
            (if (contentBeforeSongs != null) 1 else 0) +
            (if (profileHeader && editablePlaylist) 1 else 0)
        val reorderableState = rememberReorderableLazyListState(
            listState,
            scrollThresholdPadding = PaddingValues(bottom = 96.dp)
        ) { from, to ->
            if (reorderable &&
                from.index >= headerItemCount &&
                to.index >= headerItemCount
            ) {
                moveLocal(
                    from.index - headerItemCount,
                    to.index - headerItemCount
                )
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
        // las canciones van tras los items de cabecera.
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
                                        listSongs.getOrNull(it.index - headerItemCount)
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
                    // Info fina de identidad; el conteo va
                    // en su línea (countsLine) sin duplicar.
                    // Sin molde perfil, el subtítulo de
                    // siempre con el conteo.
                    subtitle = headerSubtitle
                        ?: if (profileHeader) {
                            ""
                        } else {
                            "${visibleSongs.size} canciones · " +
                                formatDuration(
                                    visibleSongs.sumOf { it.durationMs }
                                )
                        },
                    countsLine = if (
                        showCountsLine && visibleSongs.isNotEmpty()
                    ) {
                        val count = visibleSongs.size
                        "$count " + if (count == 1) {
                            "canción"
                        } else {
                            "canciones"
                        } + " · " + formatDuration(
                            visibleSongs.sumOf { it.durationMs }
                        )
                    } else {
                        null
                    },
                    onPlay = { playDetailSongs(visibleSongs, 0, null) },
                    onShuffle = { playDetailSongs(visibleSongs.shuffled(), 0, true) },
                    // Agregar en playlist editable va en el
                    // botón visible bajo la cabecera; el
                    // icono de la fila queda para el molde
                    // sin perfil.
                    onAddSongs = if (
                        editablePlaylist && !profileHeader
                    ) {
                        { showPicker = true }
                    } else null,
                    // En artista, Party y descargar viven en
                    // su menú ⋮, no como iconos de la fila.
                    onDownloadAll = if (profileActions == null) {
                        onDownloadAll
                    } else {
                        null
                    },
                    downloadBadge = downloadBadge,
                    onStartJam = if (profileActions == null) {
                        onStartJam
                    } else {
                        null
                    },
                    jamLabel = jamLabel,
                    // v1.0.9: selector de periodo (solo Agregadas recientemente).
                    periodFilter = if (showPeriodFilter) recentPeriod else null,
                    onPeriodFilterChange = { recentPeriod = it },
                    titleAlpha = bigTitleAlpha,
                    titleVerified = titleVerified,
                    headerInfo = headerInfo,
                    headerArtwork = headerArtwork,
                    headerCornerBadge = headerCornerBadge,
                    profileActions = profileActions,
                    headerRowAction = headerRowAction,
                    profileHeader = profileHeader,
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
            if (profileHeader && editablePlaylist) {
                item(key = "add_to_playlist") {
                    Button(
                        onClick = { showPicker = true },
                        shape = RoundedCornerShape(50),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 16.dp, vertical = 8.dp
                            )
                            .height(52.dp)
                    ) {
                        Icon(
                            Icons.Default.Add,
                            contentDescription = null
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Agregar a esta playlist",
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
            // Carga visible en la zona de la lista: el
            // logo ecualizador centrado con altura digna,
            // sin hueco negro mientras llegan las
            // canciones (artista incluido).
            if (isLoading && visibleSongs.isEmpty()) {
                item(key = "detail_loading") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(260.dp)
                            .padding(horizontal = 32.dp),
                        horizontalAlignment =
                            Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        AuralLoadingIndicator(
                            modifier = Modifier.size(56.dp),
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(20.dp))
                        Text(
                            "Cargando…",
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            } else if (
                profileHeader && visibleSongs.isEmpty() &&
                contentBeforeSongs == null &&
                unavailableEntries.isEmpty()
            ) {
                item(key = "detail_empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 32.dp, vertical = 40.dp
                            ),
                        horizontalAlignment =
                            Alignment.CenterHorizontally
                    ) {
                        AuriImage(
                            pose = when {
                                removableFromPlaylistId == FAVORITES_ID ->
                                    AuriPose.EMPTY_FAVORITES
                                isDownloadsPlaylist ->
                                    AuriPose.EMPTY_DOWNLOADS
                                editablePlaylist ->
                                    AuriPose.EMPTY_PLAYLIST
                                else -> AuriPose.EMPTY_LIBRARY
                            },
                            modifier = Modifier.size(148.dp)
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            "Todo tranquilo por aquí...",
                            style = MaterialTheme.typography
                                .headlineSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = when {
                                showPeriodFilter &&
                                    songs.isNotEmpty() ->
                                    "No hay canciones agregadas " +
                                        "en este periodo. " +
                                        "Prueba con otro."
                                editablePlaylist ->
                                    "Esta playlist está esperando " +
                                        "su primera canción. " +
                                        "¿Le damos vida?"
                                else ->
                                    "Sin canciones por aquí " +
                                        "todavía."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant
                        )
                    }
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
                    DetailTopMenu(
                        title = title,
                        coverUri = headerCoverUri,
                        iconTint = lerp(
                            Color.White,
                            MaterialTheme.colorScheme.onSurface,
                            collapseFraction
                        ),
                        headerMenu = headerMenu,
                        optionsMenu = optionsMenu,
                        coverOptions = coverOptions
                    )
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