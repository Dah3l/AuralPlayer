// Tarjeta expandida (shared-element morph, 2026-12-21):
// la portada de la tarjeta tocada en Biblioteca crece sin
// corte hasta la cabecera del detalle y regresa al volver.
// Se apoya en el SharedTransitionLayout nativo de Compose
// sobre el AnimatedContent de navegación que ya existía:
// la portada viaja en la capa de transición a ritmo de
// pantalla, sin montar nada encima ni recomponer la lista.
//
// Claves estables por entidad: "album:<id|título>",
// "artist:<nombre normalizado>", "playlist:<id>". Solo
// superficies principales (rejillas de Álbumes/Artistas y
// filas de Playlists de Biblioteca → detalle local). El
// detalle online y los carruseles de Inicio quedan fuera
// por ahora: su portada llega de red y el morph pediría
// esperar la imagen, justo lo que no queremos.
package com.aural.player.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier

/** Scope de la transición compartida (null fuera de ella). */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope =
    compositionLocalOf<SharedTransitionScope?> { null }

/** Scope de visibilidad del destino actual de navegación. */
val LocalNavAnimatedVisibilityScope =
    compositionLocalOf<AnimatedVisibilityScope?> { null }

/**
 * Marca esta portada como elemento compartido con [key].
 * Sin scope (previews, superficies fuera de la navegación
 * principal) o sin clave, no hace nada: la portada se
 * pinta como siempre.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCover(key: String?): Modifier {
    val sharedScope = LocalSharedTransitionScope.current
    val visibilityScope = LocalNavAnimatedVisibilityScope.current
    // Animaciones del sistema apagadas: sin morph, la
    // navegación cambia como siempre.
    val animationsOn = auralAnimationsOn()
    if (key.isNullOrBlank() || sharedScope == null ||
        visibilityScope == null || !animationsOn
    ) {
        return this
    }
    return with(sharedScope) {
        this@sharedCover.sharedElement(
            rememberSharedContentState(key = key),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = { _, _ -> tween(durationMillis = 380) }
        )
    }
}
