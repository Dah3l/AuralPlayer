// Selector de fuente de letra (1.5.2): hoja con Auto +
// cada proveedor y su tipo, los estados honestos cuando
// la fuente elegida no trae la letra, y la burbuja de
// primera vez que señala el micrófono. El botón es el
// micrófono de la fila de iconos de la letra (pedido de
// Dahel tras probar el pill en la cabecera: fuera el
// pill, la función vive en el micrófono). Nada de esto
// se monta encima de la transición portada<->letra: la
// hoja es un diálogo aparte y la burbuja aparece con la
// vista ya asentada.
package com.aural.player.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import com.aural.player.ui.components.AuralFixedSheet
import com.aural.player.ui.components.AuralMenuDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.aural.player.LyricSourceState
import com.aural.player.data.LyricsSearch
import com.aural.player.shared.AuralLoadingIndicator

/**
 * Burbuja de primera vez (pedido de Dahel): señala el
 * micrófono y dice que ahí se cambia la fuente de la
 * letra. Es un Popup anclado a la caja del botón, así no
 * mueve el layout ni la fila de iconos; va encima de la
 * letra, no de los controles, y se va al tocarla o al
 * abrir el micrófono. Quien la muestra la marca vista en
 * preferencias en cuanto aparece, así no vuelve ni al
 * reentrar ni en la canción siguiente.
 */
@Composable
internal fun LyricSourceMicHint(
    onDismiss: () -> Unit,
    title: String = "El micrófono cambia la fuente",
    body: String = "Tócalo para elegir de dónde viene la " +
        "letra. Iluminado es palabra por " +
        "palabra; atenuado, normal."
) {
    val density = LocalDensity.current
    val provider = remember(density) {
        val marginPx = with(density) { 8.dp.roundToPx() }
        val shiftPx = with(density) { 12.dp.roundToPx() }
        val overlapPx = with(density) { 4.dp.roundToPx() }
        object : PopupPositionProvider {
            override fun calculatePosition(
                anchorBounds: IntRect,
                windowSize: IntSize,
                layoutDirection: LayoutDirection,
                popupContentSize: IntSize
            ): IntOffset {
                // Borde izquierdo un poco antes del botón:
                // la flechita de abajo queda sobre el centro
                // del micrófono. Solo se corrige si se
                // saldría de la pantalla.
                val maxX = (windowSize.width - marginPx -
                    popupContentSize.width).coerceAtLeast(marginPx)
                val x = (anchorBounds.left - shiftPx)
                    .coerceIn(marginPx, maxX)
                val y = anchorBounds.top -
                    popupContentSize.height + overlapPx
                return IntOffset(x, y.coerceAtLeast(marginPx))
            }
        }
    }
    // Entrada suave y barata: solo el alpha de esta
    // burbuja, leído en graphicsLayer. La lista de versos
    // ni se entera.
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val hintAlpha by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(durationMillis = 250),
        label = "lyricSourceMicHint"
    )
    Popup(
        popupPositionProvider = provider,
        properties = PopupProperties(focusable = false)
    ) {
        Column(
            Modifier
                .width(224.dp)
                .graphicsLayer { alpha = hintAlpha }
        ) {
            Box(
                Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(MaterialTheme.colorScheme.primary)
                    .clickable { onDismiss() }
                    .padding(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        body,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
            }
            // Flechita hacia el botón: un cuadrado girado
            // metido bajo la burbuja, mismo color.
            Box(
                Modifier
                    .padding(start = 29.dp)
                    .offset(y = (-7).dp)
                    .size(14.dp)
                    .rotate(45f)
                    .background(MaterialTheme.colorScheme.primary)
            )
        }
    }
}

/** Hoja del selector: Auto primero y luego cada proveedor
 *  con su tipo visible, para saber qué esperar. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun LyricSourceSheet(
    pref: String,
    onSelect: (String) -> Unit,
    onDismiss: () -> Unit,
    // Destello aproximado en pantalla (1.6.0): una línea
    // corta arriba lo dice claro, sin texto largo.
    approxGlowActive: Boolean = false
) {
    AuralFixedSheet(
        onDismissRequest = onDismiss,
        heightFraction = 0.76f,
        minHeight = 460.dp,
        adaptiveHeight = true,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Text(
            "Fuente de la letra",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(start = 24.dp, end = 24.dp)
        )
        Text(
            "Para todas las canciones. La fuente elegida es " +
                "la letra que se muestra: cada una que se busca " +
                "y se encuentra queda guardada en el teléfono, " +
                "y puedes cambiar entre ellas sin conexión.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = 24.dp, end = 24.dp, top = 4.dp, bottom = 12.dp
            )
        )
        if (approxGlowActive) {
            Text(
                "~ Aproximación sobre letra por línea",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                // Secondary: tertiary en Doomsday no se lee.
                color = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.padding(
                    start = 24.dp, end = 24.dp, bottom = 12.dp
                )
            )
        }
        AuralMenuDivider()
        Column(
            Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
        ) {
        LyricSourceRow(
            label = "Auto",
            detail = "Recomendada: la palabra por palabra " +
                "guardada si está; sin letra, destello primero " +
                "y LRCLIB solo si no hay destello",
            selected = LyricsSearch.sourceOption(pref) == null,
            onClick = { onSelect(LyricsSearch.SOURCE_AUTO) }
        )
        LyricsSearch.sourceOptions.forEach { option ->
            LyricSourceRow(
                label = option.label,
                detail = if (option.wordSync) {
                    "Palabra por palabra"
                } else {
                    "Normal"
                },
                selected = pref == option.id,
                onClick = { onSelect(option.id) }
            )
        }
        }
    }
}

@Composable
private fun LyricSourceRow(
    label: String,
    detail: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .then(
                if (selected) {
                    Modifier.background(
                        MaterialTheme.colorScheme.primary
                            .copy(alpha = 0.10f)
                    )
                } else {
                    Modifier
                }
            )
            .clickable { onClick() }
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.onSurface
                }
            )
            Text(
                detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        if (selected) {
            Icon(
                Icons.Rounded.Check,
                contentDescription = "Fuente elegida",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Aviso bajo la cabecera: si la fuente elegida no tiene
 * esta canción guardada (buscando, vacía o sin conexión)
 * pero se está mostrando otra guardada, se dice en claro;
 * y si lo que trajo la fuente no es lo que su tipo promete
 * (solo por línea o sin sincronía), también, sin prometer
 * el destello. Sin letra que mostrar manda el estado
 * vacío, y este aviso no se duplica ([hasShownLyric]).
 */
@Composable
internal fun LyricSourceKindNote(
    pref: String,
    state: LyricSourceState?,
    hasShownLyric: Boolean = false
) {
    val option = LyricsSearch.sourceOption(pref) ?: return
    if (state == null || state.sourceId != pref) return
    val note = when {
        state.status == LyricSourceState.Status.LOADING &&
            hasShownLyric ->
            "Buscando en ${option.label}… mientras, se " +
                "muestra la letra guardada."
        state.status == LyricSourceState.Status.EMPTY &&
            hasShownLyric ->
            "${option.label} no tiene letra para esta " +
                "canción; se muestra la guardada."
        state.status == LyricSourceState.Status.OFFLINE &&
            hasShownLyric ->
            "Sin conexión para buscar en ${option.label}; " +
                "se muestra la letra guardada."
        state.status != LyricSourceState.Status.READY -> null
        state.kind == "plana" ->
            "${option.label} trajo esta letra sin sincronía."
        option.wordSync && state.kind == "linea" ->
            "${option.label} solo tiene esta letra por línea, " +
                "sin destello palabra por palabra."
        else -> null
    } ?: return
    Text(
        note,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 6.dp)
    )
}

/**
 * Lo que se ve en el espacio de la letra cuando no hay
 * ninguna letra guardada que mostrar (si la hay, de la
 * fuente que sea, se muestra ella y esto ni aparece): en
 * Auto, el «Buscando» de siempre; con una fuente concreta,
 * su estado honesto con salida a Auto, a otra fuente o a
 * reintentar a mano.
 */
@Composable
internal fun LyricSourceEmptyState(
    pref: String,
    state: LyricSourceState?,
    onAuto: () -> Unit,
    onChoose: () -> Unit,
    onRetry: () -> Unit
) {
    val option = LyricsSearch.sourceOption(pref)
    if (option == null) {
        Text(
            "Buscando la letra…",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        return
    }
    val status = state?.takeIf { it.sourceId == pref }?.status
    Column(
        Modifier.padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (status == null ||
            status == LyricSourceState.Status.LOADING ||
            status == LyricSourceState.Status.READY
        ) {
            AuralLoadingIndicator(
                modifier = Modifier.size(28.dp),
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(Modifier.height(14.dp))
            Text(
                "Buscando la letra en ${option.label}…",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            return@Column
        }
        Text(
            if (status == LyricSourceState.Status.OFFLINE) {
                "Sin conexión para buscar la letra"
            } else {
                "Esta fuente no tiene letra para esta canción"
            },
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (status == LyricSourceState.Status.OFFLINE) {
                "Esta canción no tiene letra guardada en el " +
                    "teléfono. Con conexión, Reintentar la busca " +
                    "empezando por ${option.label}."
            } else if (option.wordSync) {
                "Ninguna fuente trajo la letra palabra por " +
                    "palabra de esta canción; también puede ser " +
                    "que un servidor no haya respondido. No se " +
                    "vuelve a buscar sola: Reintentar lo hace a mano."
            } else {
                "Ninguna fuente trajo la letra de esta " +
                    "canción; también puede ser que un servidor " +
                    "no haya respondido. No se vuelve a buscar " +
                    "sola: Reintentar lo hace a mano."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onAuto) {
                Text(
                    "Volver a Auto",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onChoose) { Text("Otra fuente") }
            Spacer(Modifier.width(4.dp))
            TextButton(onClick = onRetry) { Text("Reintentar") }
        }
    }
}
