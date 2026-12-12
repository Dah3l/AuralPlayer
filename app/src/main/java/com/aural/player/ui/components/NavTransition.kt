// Animación de navegación de toda la app (pedida por Dahel
// 2026-12-11: como WhatsApp, slide hacia la izquierda al entrar
// en una sección, inverso al volver). Una sola definición para
// que cada pantalla entre igual: la entrante se desliza desde
// la derecha a ancho completo y la saliente se desplaza solo
// un cuarto (parallax) desvaneciéndose, sin fade de la entrante
// para que los elementos no se vean mezclados. 280 ms con
// FastOutSlowIn: rápida y elegante. El desplazamiento va por
// offset (fase de layout), así que no recompone la pantalla
// entrante por frame ni en teléfonos flojos.
package com.aural.player.ui.components

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith

private const val NAV_MS = 280

/** Adelante: entra desde la derecha, sale con parallax a la izquierda. */
fun navForwardSpec(): ContentTransform =
    slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { it } togetherWith
        (slideOutHorizontally(
            animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
        ) { -it / 4 } + fadeOut(tween(NAV_MS))) using
        SizeTransform(clip = false)

/** Atrás: la anterior vuelve desde la izquierda, la actual sale a la derecha. */
fun navBackSpec(): ContentTransform =
    slideInHorizontally(
        animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
    ) { -it / 4 } togetherWith
        (slideOutHorizontally(
            animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
        ) { it } + fadeOut(tween(NAV_MS))) using
        SizeTransform(clip = false)

/** Entrada de pantalla completa sobre otra (Ajustes, Ecualizador…). */
val navOverlayEnter: EnterTransition = slideInHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }

/** Salida de pantalla completa: se va hacia la derecha, como al volver. */
val navOverlayExit: ExitTransition = slideOutHorizontally(
    animationSpec = tween(NAV_MS, easing = FastOutSlowInEasing)
) { it }
