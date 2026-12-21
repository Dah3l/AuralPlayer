// Hoja inferior fija de Aural: el scroll vive dentro de
// la lista y nunca arrastra la hoja. Se cierra solo con
// el botón Cerrar, tocando fuera o con atrás; sin
// tirador. Así recorrer una cola o un menú largo no
// cierra la superficie sin querer.
package com.aural.player.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Molde único de hoja fija.
 *
 * [heightFraction] fija el alto (cola y listas); si es
 * null, la hoja crece con su contenido hasta
 * [maxHeightFraction] (menús cortos). Cada superficie
 * conserva su alto generoso —mejor que sobre a que
 * falte— con techo del 92 % de la pantalla para que
 * fuera siga tocable y Cerrar nunca salga del área.
 *
 * El contenido recibe [ColumnScope]: cabecera fija, lista
 * con `weight(1f)` y scroll propio. El botón Cerrar va
 * fuera de la lista, así nunca tapa el último elemento.
 *
 * [adaptiveHeight] (menús y listas cortas): el alto crece
 * con el contenido hasta el techo ([heightFraction] o
 * [maxHeightFraction] como máximo, no como fijo), sin
 * hueco muerto en menús cortitos; el contenido debe usar
 * `weight(1f, fill = false)` en su zona con scroll para
 * que en menús largos el scroll viva dentro y el techo
 * generoso actual se conserve como tope.
 *
 * [overlay] se dibuja encima del contenido, dentro de la
 * ventana de la hoja: ahí vive la barra «Deshacer» de la
 * cola, porque la hoja modal es otra ventana y la barra
 * de la ventana principal queda detrás de su velo.
 * [showCloseButton] se apaga solo en subflujos que ya
 * traen su Cancelar/Guardar explícito (formulario de
 * mood); fuera y atrás siguen pasando por
 * [onDismissRequest], que decide si vuelve o cierra.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AuralFixedSheet(
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
    heightFraction: Float? = null,
    maxHeightFraction: Float = 0.70f,
    minHeight: Dp = 320.dp,
    maxHeight: Dp = 760.dp,
    containerColor: Color = BottomSheetDefaults.ContainerColor,
    showCloseButton: Boolean = true,
    closeLabel: String = "Cerrar",
    onCloseRequest: (() -> Unit)? = null,
    adaptiveHeight: Boolean = false,
    overlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable ColumnScope.() -> Unit
) {
    val screenHeightDp =
        LocalConfiguration.current.screenHeightDp
    val screenCap = 0.92f
    val upperBound = minOf(
        maxHeight,
        (screenHeightDp * screenCap).dp
    )
    val lowerBound = minOf(minHeight, upperBound)
    val sheetModifier = if (adaptiveHeight) {
        val cap = minOf(
            upperBound,
            (screenHeightDp * (heightFraction
                ?: maxHeightFraction)).dp
        )
        Modifier
            .fillMaxWidth()
            .heightIn(max = cap)
    } else if (heightFraction != null) {
        val target = (screenHeightDp * heightFraction).dp
            .coerceIn(lowerBound, upperBound)
        Modifier
            .fillMaxWidth()
            .height(target)
    } else {
        val cap = minOf(
            upperBound,
            (screenHeightDp * maxHeightFraction).dp
        )
        Modifier
            .fillMaxWidth()
            .heightIn(max = cap)
    }
    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(
            skipPartiallyExpanded = true
        ),
        // Sin gesto de arrastre: el scroll interno es de
        // la lista; fuera, atrás y Cerrar siguen vivos.
        sheetGesturesEnabled = false,
        containerColor = containerColor,
        dragHandle = null
    ) {
        Box(sheetModifier) {
        Column(
            Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(top = 20.dp, bottom = 16.dp)
        ) {
            content()
            if (showCloseButton) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onCloseRequest ?: onDismissRequest,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp)
                        .heightIn(min = 54.dp),
                    shape = RoundedCornerShape(16.dp),
                    // Primary/onPrimary: en Doomsday el
                    // contenedor y surfaceContainerHigh son
                    // el mismo color y Cerrar se perdía.
                    // El par del tema se distingue del
                    // fondo en claro, oscuro y Sakura.
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme
                            .colorScheme.primary,
                        contentColor = MaterialTheme
                            .colorScheme.onPrimary
                    )
                ) {
                    Text(
                        text = closeLabel,
                        style = MaterialTheme.typography
                            .titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
        overlay()
        }
    }
}
