// Animación de navegación de toda la app (pedida por Dahel
// 2026-12-11: como WhatsApp, slide hacia la izquierda al entrar
// en una sección, inverso al volver). Una sola definición para
// que cada pantalla entre igual: la nueva es una página que
// se superpone deslizando desde la derecha a ancho completo,
// y la de debajo queda QUIETA, tal cual estaba (sin parallax
// ni fade: el parallax movía la Biblioteca entera, chips de
// pestañas incluidos, y el fade de pantalla completa obligaba
// a redibujarla en una capa fuera de pantalla cada frame, lo
// que se notaba laggy saliendo de Inicio, la pestaña más
// pesada, y cada vez menos hacia la última). Al volver, la
// página sale hacia la derecha y debajo está la anterior sin
// haberse movido. 240 ms con FastOutSlowIn: rápida y
// elegante. El desplazamiento va por offset (fase de layout),
// así que no recompone la pantalla entrante por frame ni en
// teléfonos flojos. La página superpuesta consume los toques
// (PageTouchScrim) para que ninguno llegue a lo de detrás.
package com.aural.player.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput

private const val NAV_MS = 240

// ContentTransform se construye directo: el infix `using` solo existe
// dentro de AnimatedContentTransitionScope y estas funciones son
// top-level (build #2007 rojo por eso).

/** Adelante: la página entra desde la derecha; debajo, quieto. */
fun navForwardSpec(): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { it },
    // Offset 0: la de debajo se queda compuesta y quieta durante
    // todo el slide, sin desplazarse ni un píxel.
    initialContentExit = slideOutHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { 0 },
    // La página que entra va ENCIMA de la de debajo, como el
    // overlay de Ajustes/Estadísticas sobre la Biblioteca.
    targetContentZIndex = 1f,
    sizeTransform = SizeTransform(clip = false)
)

/** Atrás: la página sale a la derecha; debajo estaba quieta. */
fun navBackSpec(): ContentTransform = ContentTransform(
    // Offset 0: la anterior ya estaba debajo, quieta, tal cual
    // quedó; solo se destapa al salir la página.
    targetContentEnter = slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { 0 },
    initialContentExit = slideOutHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { it },
    // Clave para que la salida SE VEA (Dahel, 2026-12-11: en las
    // pestañas no se notaba y en Ajustes/Estadísticas sí): en
    // AnimatedContent el contenido entrante se dibuja encima por
    // defecto, así que la Biblioteca quieta tapaba al instante la
    // página que salía y el cambio se veía seco. Con zIndex
    // negativo la anterior queda DEBAJO y la página sale encima
    // hacia la derecha, destapándola, igual que el overlay de
    // Ajustes/Estadísticas al cerrarse.
    targetContentZIndex = -1f,
    sizeTransform = SizeTransform(clip = false)
)

/**
 * Scrim de la página superpuesta: va como hermano DETRÁS del
 * contenido de la página (mismo patrón que Ajustes y Now
 * Playing) y consume el primer toque en cualquier hueco, para
 * que ningún toque atraviese a la pantalla de detrás, ni
 * durante el slide ni ya asentada la página. Los controles de
 * la página van encima y reciben sus toques como siempre.
 */
@Composable
fun PageTouchScrim() {
    Box(
        Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                awaitEachGesture {
                    awaitFirstDown().consume()
                }
            }
    )
}

/** Entrada de pantalla completa sobre otra (Ajustes, Ecualizador…). */
val navOverlayEnter: EnterTransition = slideInHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }

/** Salida de pantalla completa: se va hacia la derecha, como al volver. */
val navOverlayExit: ExitTransition = slideOutHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }
