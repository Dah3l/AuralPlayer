// Animación de navegación de toda la app (pedida por Dahel
// 2026-12-11: como WhatsApp, slide hacia la izquierda al entrar
// en una sección, inverso al volver). Una sola definición para
// que cada pantalla entre igual: la entrante se desliza desde
// la derecha a ancho completo y la saliente se desplaza solo
// un cuarto (parallax), sin fade de ninguna de las dos: un
// fade de pantalla completa obliga a redibujar la saliente
// entera en una capa fuera de pantalla cada frame, y eso se
// notaba laggy saliendo de Inicio (la pestaña más pesada) y
// cada vez menos hacia la última. 240 ms con FastOutSlowIn:
// rápida y elegante. El desplazamiento va por offset (fase
// de layout), así que no recompone la pantalla entrante por
// frame ni en teléfonos flojos.
package com.aural.player.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally

private const val NAV_MS = 240

// ContentTransform se construye directo: el infix `using` solo existe
// dentro de AnimatedContentTransitionScope y estas funciones son
// top-level (build #2007 rojo por eso).

/** Adelante: entra desde la derecha, sale con parallax a la izquierda. */
fun navForwardSpec(): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { it },
    initialContentExit = slideOutHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { -it / 4 },
    sizeTransform = SizeTransform(clip = false)
)

/** Atrás: la anterior vuelve desde la izquierda, la actual sale a la derecha. */
fun navBackSpec(): ContentTransform = ContentTransform(
    targetContentEnter = slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { -it / 4 },
    initialContentExit = slideOutHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { it },
    sizeTransform = SizeTransform(clip = false)
)

/** Entrada de pantalla completa sobre otra (Ajustes, Ecualizador…). */
val navOverlayEnter: EnterTransition = slideInHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }

/** Salida de pantalla completa: se va hacia la derecha, como al volver. */
val navOverlayExit: ExitTransition = slideOutHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }
