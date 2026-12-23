// Sistema de temas de AuralPlayer (migración fase 3b): misma fuente que la
// app Android, sin lo exclusivo de Android (los iconos de launcher y la
// fuente Halloween, que quedan en app/ui/theme). La app Android sigue
// usando su copia hasta el re-cableado.
// Temas de Aural (Material 3)
package com.aural.player.shared

import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

// Colores de temporada (los usa el esquema Halloween).
val HalloweenPumpkin = Color(0xFFFF7A1A)
val HalloweenPurple = Color(0xFF8B5CF6)
val HalloweenGhost = Color(0xFFF2F0EA)

/** Temas disponibles en la app (nombre de catálogo + icono propio del repo).
 * HALLOWEEN es un tema de temporada: solo aparece en el picker durante su
 * ventana (27-oct..1-nov) y se auto-activa al primer arranque en ella. */
enum class AppTheme(val displayName: String) {
    HALLOWEEN("Halloween"),
    CHRISTMAS("Navidad"),
    DOOMSDAY("Doomsday"),
    BOSQUE("Aural Classic"),
    OCEANO("Abyssal Indigo"),
    ATARDECER("Solar Amber"),
    CLARO("Prism"),
    NEON("Neon Prime"),
    PERLA("Lunar Pearl"),
    ROSA("Sakura"),
    NIGHTLY_SAKURA("Nightly Sakura"),
    MEDIANOCHE("Midnight X"),
    ROYAL_BLUE("Royal Blue"),
    WINE_RED("Wine Red"),
    ORANGE("Orange"),
    PLUM("Plum"),
    MIDNIGHT_INDIGO("Midnight Indigo"),
    CHERRY("Cherry"),
    FOREST("Forest")
}

// Roles completos (pasada 2 Unslop, 2026-12-22): cada tema define los
// 36 roles de Material 3 derivados de su propia paleta (contenedores,
// terciario = hue de secondary +60, inversos, error, scrim) para que
// nada caiga a la lavanda baseline. En temas claros primary/secondary/
// error/onSurfaceVariant se oscurecen en su mismo hue hasta 4.5:1
// sobre background. Excepción por orden de Dahel (2026-12-23):
// Sakura y Nightly Sakura conservan su rosa original de siempre.
// ---- Tema Bosque: el original (oscuro + verde turquesa) ----
private val BosqueColorScheme = darkColorScheme(
    primary = Color(0xFF2ED3B7),
    onPrimary = Color(0xFF07110E),
    primaryContainer = Color(0xFF134E44),
    onPrimaryContainer = Color(0xFFCDF4EE),
    inversePrimary = Color(0xFF187364),
    secondary = Color(0xFF8AB4F8),
    onSecondary = Color(0xFF0A1629),
    secondaryContainer = Color(0xFF132A4E),
    onSecondaryContainer = Color(0xFFCDDCF4),
    tertiary = Color(0xFFC99FE3),
    onTertiary = Color(0xFF1D0C27),
    tertiaryContainer = Color(0xFF37164B),
    onTertiaryContainer = Color(0xFFE4D0F1),
    background = Color(0xFF0E0F13),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF16181D),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF1E2129),
    onSurfaceVariant = Color(0xFF9AA1B0),
    surfaceTint = Color(0xFF2ED3B7),
    inverseSurface = Color(0xFFE8EAF0),
    inverseOnSurface = Color(0xFF16181D),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF2A2E38),
    outlineVariant = Color(0xFF232733),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A2E38),
    surfaceDim = Color(0xFF0E0F13),
    surfaceContainer = Color(0xFF16181D),
    surfaceContainerHigh = Color(0xFF1B1E25),
    surfaceContainerHighest = Color(0xFF1E2129),
    surfaceContainerLow = Color(0xFF121317),
    surfaceContainerLowest = Color(0xFF090A0D)
)

// ---- Tema Océano: oscuro + azul ----
private val OceanoColorScheme = darkColorScheme(
    primary = Color(0xFF4DA6FF),
    onPrimary = Color(0xFF0A1420),
    primaryContainer = Color(0xFF13304E),
    onPrimaryContainer = Color(0xFFCDE0F4),
    inversePrimary = Color(0xFF0066CC),
    secondary = Color(0xFF8AB4F8),
    onSecondary = Color(0xFF0A1629),
    secondaryContainer = Color(0xFF132A4E),
    onSecondaryContainer = Color(0xFFCDDCF4),
    tertiary = Color(0xFFC99FE3),
    onTertiary = Color(0xFF1D0C27),
    tertiaryContainer = Color(0xFF37164B),
    onTertiaryContainer = Color(0xFFE4D0F1),
    background = Color(0xFF0D1117),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF151B24),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF1C2532),
    onSurfaceVariant = Color(0xFF9AA8B8),
    surfaceTint = Color(0xFF4DA6FF),
    inverseSurface = Color(0xFFE8EAF0),
    inverseOnSurface = Color(0xFF151B24),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF28323F),
    outlineVariant = Color(0xFF212A36),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF28323F),
    surfaceDim = Color(0xFF0D1117),
    surfaceContainer = Color(0xFF151B24),
    surfaceContainerHigh = Color(0xFF192029),
    surfaceContainerHighest = Color(0xFF1C2532),
    surfaceContainerLow = Color(0xFF11161E),
    surfaceContainerLowest = Color(0xFF080B0F)
)

// ---- Tema Atardecer: oscuro + naranja ----
private val AtardecerColorScheme = darkColorScheme(
    primary = Color(0xFFFF8C42),
    onPrimary = Color(0xFF1A0F08),
    primaryContainer = Color(0xFF4E2A13),
    onPrimaryContainer = Color(0xFFF4DCCD),
    inversePrimary = Color(0xFFB24600),
    secondary = Color(0xFFFFB37A),
    onSecondary = Color(0xFF29170A),
    secondaryContainer = Color(0xFF4E2C13),
    onSecondaryContainer = Color(0xFFF4DECD),
    tertiary = Color(0xFFC2E198),
    onTertiary = Color(0xFF1C270C),
    tertiaryContainer = Color(0xFF344B16),
    onTertiaryContainer = Color(0xFFE3F1D0),
    background = Color(0xFF12100E),
    onBackground = Color(0xFFF0E8E0),
    surface = Color(0xFF1B1714),
    onSurface = Color(0xFFF0E8E0),
    surfaceVariant = Color(0xFF241E18),
    onSurfaceVariant = Color(0xFFB0A094),
    surfaceTint = Color(0xFFFF8C42),
    inverseSurface = Color(0xFFF0E8E0),
    inverseOnSurface = Color(0xFF1B1714),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF38302A),
    outlineVariant = Color(0xFF2E2823),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF38302A),
    surfaceDim = Color(0xFF12100E),
    surfaceContainer = Color(0xFF1B1714),
    surfaceContainerHigh = Color(0xFF201B17),
    surfaceContainerHighest = Color(0xFF241E18),
    surfaceContainerLow = Color(0xFF171310),
    surfaceContainerLowest = Color(0xFF0C0A09)
)

// ---- Tema Claro: claro completo ----
private val ClaroColorScheme = lightColorScheme(
    primary = Color(0xFF0B7E57),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2F9EC),
    onPrimaryContainer = Color(0xFF096747),
    inversePrimary = Color(0xFF0D9567),
    secondary = Color(0xFF1469F4),
    onSecondary = Color(0xFFF8FAFC),
    secondaryContainer = Color(0xFFD2E1F9),
    onSecondaryContainer = Color(0xFF0B3D8E),
    tertiary = Color(0xFF8622C3),
    onTertiary = Color(0xFFF8F4FA),
    tertiaryContainer = Color(0xFFEAD4F7),
    onTertiaryContainer = Color(0xFF5A1782),
    background = Color(0xFFF8FAFC),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F5F9),
    onSurfaceVariant = Color(0xFF606F85),
    surfaceTint = Color(0xFF0B7E57),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFCF8F8),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFFCBD5E1),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE8EDF2),
    surfaceContainer = Color(0xFFF8FAFC),
    surfaceContainerHigh = Color(0xFFF1F5F9),
    surfaceContainerHighest = Color(0xFFE8EEF4),
    surfaceContainerLow = Color(0xFFFDFEFF),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)


// ---- Tema Doomsday: paleta exacta de Dahel (Avengers Doomsday) ----
// Timber Green #112720, Dingley #647446, Woodsmoke #06070E,
// Tom Thumb #354A30, Bunker #071416, Dark Fern #13400C.
// Los seis colores mandan en fondo/superficies/primario; el texto
// va en un hueso claro derivado para que se lea sobre el verde
// oscuro (nunca negro puro ilegible).
private val DoomsdayColorScheme = darkColorScheme(
    primary = Color(0xFF647446),
    onPrimary = Color(0xFFEDF2E4),
    primaryContainer = Color(0xFF13400C),
    onPrimaryContainer = Color(0xFFDCE8D2),
    secondary = Color(0xFF9AA88F),
    onSecondary = Color(0xFF071416),
    secondaryContainer = Color(0xFF354A30),
    onSecondaryContainer = Color(0xFFE2EAD8),
    tertiary = Color(0xFF354A30),
    onTertiary = Color(0xFFEDF2E4),
    tertiaryContainer = Color(0xFF112720),
    onTertiaryContainer = Color(0xFFDCE8D2),
    background = Color(0xFF071416),
    onBackground = Color(0xFFEDF2E4),
    surface = Color(0xFF112720),
    onSurface = Color(0xFFEDF2E4),
    surfaceVariant = Color(0xFF354A30),
    onSurfaceVariant = Color(0xFFB9C4AC),
    surfaceTint = Color(0xFF647446),
    inverseSurface = Color(0xFFEDF2E4),
    inverseOnSurface = Color(0xFF112720),
    inversePrimary = Color(0xFF13400C),
    surfaceDim = Color(0xFF071416),
    surfaceBright = Color(0xFF354A30),
    surfaceContainerLowest = Color(0xFF06070E),
    surfaceContainerLow = Color(0xFF071416),
    surfaceContainer = Color(0xFF112720),
    surfaceContainerHigh = Color(0xFF112720),
    surfaceContainerHighest = Color(0xFF354A30),
    outline = Color(0xFF647446),
    outlineVariant = Color(0xFF354A30),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    scrim = Color(0xFF000000)
)

/** Esquema de colores de cada tema (lo usa la pantalla de temas para
 *  pintar cada tarjeta con los colores de su propio tema). */
fun AppTheme.colorScheme(): androidx.compose.material3.ColorScheme = when (this) {
    AppTheme.HALLOWEEN -> HalloweenColorScheme
    AppTheme.CHRISTMAS -> ChristmasColorScheme
    AppTheme.DOOMSDAY -> DoomsdayColorScheme
    AppTheme.BOSQUE -> BosqueColorScheme
    AppTheme.OCEANO -> OceanoColorScheme
    AppTheme.ATARDECER -> AtardecerColorScheme
    AppTheme.CLARO -> ClaroColorScheme
    AppTheme.NEON -> NeonColorScheme
    AppTheme.PERLA -> PerlaColorScheme
    AppTheme.ROSA -> RosaColorScheme
    AppTheme.NIGHTLY_SAKURA -> NightlySakuraColorScheme
    AppTheme.MEDIANOCHE -> MedianocheColorScheme
    AppTheme.ROYAL_BLUE -> RoyalBlueColorScheme
    AppTheme.WINE_RED -> WineRedColorScheme
    AppTheme.ORANGE -> OrangeColorScheme
    AppTheme.PLUM -> PlumColorScheme
    AppTheme.MIDNIGHT_INDIGO -> MidnightIndigoColorScheme
    AppTheme.CHERRY -> CherryColorScheme
    AppTheme.FOREST -> ForestColorScheme
}

/** Tipografía limpia con pesos ligeros y espaciado amplio en etiquetas. */
private val AuralTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 44.sp,
        letterSpacing = (-0.5).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 26.sp,
        letterSpacing = 0.sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        letterSpacing = 0.1.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        letterSpacing = 0.15.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        letterSpacing = 0.2.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        letterSpacing = 0.3.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.8.sp
    )
)

/**
 * Tema raíz de la aplicación. El tema se elige en ajustes (pantalla Temas);
 * Halloween es un tema más del menú durante su ventana (27-oct..1-nov).
 */
@Composable
fun AuralTheme(
    theme: AppTheme = AppTheme.BOSQUE,
    content: @Composable () -> Unit
) {
    val colorScheme = theme.colorScheme()
    // Color de contenido por defecto: Material 3 NO lo pone (queda
    // en negro), así que todo texto o icono sin color explícito se
    // veía negro sobre fondos oscuros (título del MiniPlayer, botón
    // ⋮, textos de Ajustes y Contacto). El color del tema es
    // dinámico: claro con fondo oscuro y oscuro con fondo claro.
    CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AuralTypography,
            content = content
        )
    }
}

// ---- Tema Halloween: temporada 27-oct..1-nov (oscuro + naranja calabaza) ----
private val HalloweenColorScheme = darkColorScheme(
    primary = HalloweenPumpkin,
    onPrimary = Color(0xFF1A0D02),
    primaryContainer = Color(0xFF4A2408),
    onPrimaryContainer = Color(0xFFFFD9B3),
    secondary = HalloweenPurple,
    onSecondary = Color(0xFF0E0A1A),
    secondaryContainer = Color(0xFF2A1E4A),
    onSecondaryContainer = Color(0xFFD6C9FF),
    tertiary = Color(0xFFE8A33D),
    onTertiary = Color(0xFF1A1002),
    tertiaryContainer = Color(0xFF4A2E08),
    onTertiaryContainer = Color(0xFFFFE3B3),
    background = Color(0xFF0A0A0D),
    onBackground = HalloweenGhost,
    surface = Color(0xFF141114),
    onSurface = HalloweenGhost,
    surfaceVariant = Color(0xFF1E1A1E),
    onSurfaceVariant = Color(0xFFB9B0AE),
    surfaceTint = HalloweenPumpkin,
    inverseSurface = HalloweenGhost,
    inverseOnSurface = Color(0xFF141114),
    inversePrimary = Color(0xFFB34E00),
    surfaceDim = Color(0xFF0A0A0D),
    surfaceBright = Color(0xFF2E2626),
    surfaceContainerLowest = Color(0xFF060607),
    surfaceContainerLow = Color(0xFF100D10),
    surfaceContainer = Color(0xFF141114),
    surfaceContainerHigh = Color(0xFF1A161A),
    surfaceContainerHighest = Color(0xFF1E1A1E),
    outline = Color(0xFF3A2E2A),
    outlineVariant = Color(0xFF2A2226),
    scrim = Color(0xFF000000),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0505),
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFD0D0)
)

// ---- Tema Navidad: temporada 20-dic..26-dic (noche + rojo navideño + dorado) ----
private val ChristmasColorScheme = darkColorScheme(
    primary = Color(0xFFE63946),
    onPrimary = Color(0xFF1A0505),
    primaryContainer = Color(0xFF4A1215),
    onPrimaryContainer = Color(0xFFFFD0D0),
    secondary = Color(0xFF2D6A4F),
    onSecondary = Color(0xFFE8F5EC),
    secondaryContainer = Color(0xFF1B4332),
    onSecondaryContainer = Color(0xFFD8F3DC),
    tertiary = Color(0xFFD4AF37),
    onTertiary = Color(0xFF1A1202),
    tertiaryContainer = Color(0xFF4A3A08),
    onTertiaryContainer = Color(0xFFFFF3B3),
    background = Color(0xFF0B0F0D),
    onBackground = Color(0xFFF2F5F2),
    surface = Color(0xFF131715),
    onSurface = Color(0xFFF2F5F2),
    surfaceVariant = Color(0xFF1C221E),
    onSurfaceVariant = Color(0xFFADB5AD),
    surfaceTint = Color(0xFFE63946),
    inverseSurface = Color(0xFFF2F5F2),
    inverseOnSurface = Color(0xFF131715),
    inversePrimary = Color(0xFFB32530),
    surfaceDim = Color(0xFF0B0F0D),
    surfaceBright = Color(0xFF2A332C),
    surfaceContainerLowest = Color(0xFF070908),
    surfaceContainerLow = Color(0xFF0F130F),
    surfaceContainer = Color(0xFF131715),
    surfaceContainerHigh = Color(0xFF181E19),
    surfaceContainerHighest = Color(0xFF1C221E),
    outline = Color(0xFF333B34),
    outlineVariant = Color(0xFF272D28),
    scrim = Color(0xFF000000),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0505),
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFD0D0)
)

// ---- Tema Neón: oscuro + cian/magenta brillante ----
private val NeonColorScheme = darkColorScheme(
    primary = Color(0xFF00F0FF),
    onPrimary = Color(0xFF001418),
    primaryContainer = Color(0xFF134A4E),
    onPrimaryContainer = Color(0xFFCDF2F4),
    inversePrimary = Color(0xFF00787F),
    secondary = Color(0xFFFF00E5),
    onSecondary = Color(0xFF290A26),
    secondaryContainer = Color(0xFF4E1348),
    onSecondaryContainer = Color(0xFFF4CDF0),
    tertiary = Color(0xFFCF6559),
    onTertiary = Color(0xFF280E0B),
    tertiaryContainer = Color(0xFF4B1B16),
    onTertiaryContainer = Color(0xFFF1D3D0),
    background = Color(0xFF0A0A12),
    onBackground = Color(0xFFF0F0FF),
    surface = Color(0xFF12121E),
    onSurface = Color(0xFFF0F0FF),
    surfaceVariant = Color(0xFF1A1A2E),
    onSurfaceVariant = Color(0xFFA0A0C0),
    surfaceTint = Color(0xFF00F0FF),
    inverseSurface = Color(0xFFF0F0FF),
    inverseOnSurface = Color(0xFF12121E),
    error = Color(0xFFFF3366),
    onError = Color(0xFF290A12),
    errorContainer = Color(0xFF4E1322),
    onErrorContainer = Color(0xFFF4CDD6),
    outline = Color(0xFF2A2A45),
    outlineVariant = Color(0xFF20203A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2A2A45),
    surfaceDim = Color(0xFF0A0A12),
    surfaceContainer = Color(0xFF12121E),
    surfaceContainerHigh = Color(0xFF161624),
    surfaceContainerHighest = Color(0xFF1A1A2E),
    surfaceContainerLow = Color(0xFF0E0E18),
    surfaceContainerLowest = Color(0xFF06060C)
)

// ---- Tema Perla: claro + grises suaves ----
private val PerlaColorScheme = lightColorScheme(
    primary = Color(0xFF5A6C7D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E6EA),
    onPrimaryContainer = Color(0xFF324D67),
    inversePrimary = Color(0xFF8697A8),
    secondary = Color(0xFF677179),
    onSecondary = Color(0xFFF7F7F8),
    secondaryContainer = Color(0xFFE3E6E8),
    onSecondaryContainer = Color(0xFF324F67),
    tertiary = Color(0xFF6C4997),
    onTertiary = Color(0xFFF7F5FA),
    tertiaryContainer = Color(0xFFE5DDEE),
    onTertiaryContainer = Color(0xFF4A3267),
    background = Color(0xFFF5F5F7),
    onBackground = Color(0xFF2C2C2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2C2C2E),
    surfaceVariant = Color(0xFFE8E8ED),
    onSurfaceVariant = Color(0xFF67676B),
    surfaceTint = Color(0xFF5A6C7D),
    inverseSurface = Color(0xFF2C2C2E),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFDD0C00),
    onError = Color(0xFFFAF5F4),
    errorContainer = Color(0xFFF9D4D2),
    onErrorContainer = Color(0xFF8E130B),
    outline = Color(0xFFD1D1D6),
    outlineVariant = Color(0xFFE5E5EA),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE3E3E8),
    surfaceContainer = Color(0xFFF5F5F7),
    surfaceContainerHigh = Color(0xFFEEF0F2),
    surfaceContainerHighest = Color(0xFFE8E8ED),
    surfaceContainerLow = Color(0xFFFBFBFD),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Rosa: claro + rosas ----
private val RosaColorScheme = lightColorScheme(
    primary = Color(0xFFFF4D8D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2E0),
    onPrimaryContainer = Color(0xFF8E0B3A),
    inversePrimary = Color(0xFFFF5D97),
    secondary = Color(0xFFFF8AB5),
    onSecondary = Color(0xFFFAF4F7),
    secondaryContainer = Color(0xFFF4D7E2),
    onSecondaryContainer = Color(0xFF772241),
    tertiary = Color(0xFF8E6929),
    onTertiary = Color(0xFFFAF8F4),
    tertiaryContainer = Color(0xFFF4E9D7),
    onTertiaryContainer = Color(0xFF6F5220),
    background = Color(0xFFFFF5F7),
    onBackground = Color(0xFF3A2A30),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3A2A30),
    surfaceVariant = Color(0xFFFFE8EE),
    onSurfaceVariant = Color(0xFF8A5A6B),
    surfaceTint = Color(0xFFFF4D8D),
    inverseSurface = Color(0xFF3A2A30),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFCF8F8),
    errorContainer = Color(0xFFF9D4D2),
    onErrorContainer = Color(0xFF8E120B),
    outline = Color(0xFFF5C6D6),
    outlineVariant = Color(0xFFFFD6E3),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFF3E0E6),
    surfaceContainer = Color(0xFFFFF5F7),
    surfaceContainerHigh = Color(0xFFFFEDF2),
    surfaceContainerHighest = Color(0xFFFFE8EE),
    surfaceContainerLow = Color(0xFFFFFBFC),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Medianoche: oscuro + grises y violeta ----
private val MedianocheColorScheme = darkColorScheme(
    primary = Color(0xFF9D7BFF),
    onPrimary = Color(0xFF0F0A1E),
    primaryContainer = Color(0xFF22134E),
    onPrimaryContainer = Color(0xFFD7CDF4),
    inversePrimary = Color(0xFF6C39FF),
    secondary = Color(0xFF7B8CFF),
    onSecondary = Color(0xFF0A0E29),
    secondaryContainer = Color(0xFF131B4E),
    onSecondaryContainer = Color(0xFFCDD2F4),
    tertiary = Color(0xFFD899E1),
    onTertiary = Color(0xFF240C27),
    tertiaryContainer = Color(0xFF44164B),
    onTertiaryContainer = Color(0xFFEDD0F1),
    background = Color(0xFF121216),
    onBackground = Color(0xFFE8E8EC),
    surface = Color(0xFF1A1A20),
    onSurface = Color(0xFFE8E8EC),
    surfaceVariant = Color(0xFF23232C),
    onSurfaceVariant = Color(0xFF9A9AA5),
    surfaceTint = Color(0xFF9D7BFF),
    inverseSurface = Color(0xFFE8E8EC),
    inverseOnSurface = Color(0xFF1A1A20),
    error = Color(0xFFFF5555),
    onError = Color(0xFF290A0A),
    errorContainer = Color(0xFF4E1313),
    onErrorContainer = Color(0xFFF4CDCD),
    outline = Color(0xFF2E2E3A),
    outlineVariant = Color(0xFF26262F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF2E2E3A),
    surfaceDim = Color(0xFF121216),
    surfaceContainer = Color(0xFF1A1A20),
    surfaceContainerHigh = Color(0xFF1E1E26),
    surfaceContainerHighest = Color(0xFF23232C),
    surfaceContainerLow = Color(0xFF16161A),
    surfaceContainerLowest = Color(0xFF0C0C0F)
)

// ---- Tema Nightly Sakura: el rosa de Sakura en modo oscuro ----
private val NightlySakuraColorScheme = darkColorScheme(
    primary = Color(0xFFFF6FA5),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF4E1329),
    onPrimaryContainer = Color(0xFFF4CDDB),
    inversePrimary = Color(0xFFD50050),
    secondary = Color(0xFFFF8AB5),
    onSecondary = Color(0xFF290A15),
    secondaryContainer = Color(0xFF4E1329),
    onSecondaryContainer = Color(0xFFF4CDDB),
    tertiary = Color(0xFFE5CDA4),
    onTertiary = Color(0xFF281D0B),
    tertiaryContainer = Color(0xFF4B3716),
    onTertiaryContainer = Color(0xFFF1E5CF),
    background = Color(0xFF121013),
    onBackground = Color(0xFFF5EEF2),
    surface = Color(0xFF1A171B),
    onSurface = Color(0xFFF5EEF2),
    surfaceVariant = Color(0xFF262027),
    onSurfaceVariant = Color(0xFFAEA0AA),
    surfaceTint = Color(0xFFFF6FA5),
    inverseSurface = Color(0xFFF5EEF2),
    inverseOnSurface = Color(0xFF1A171B),
    error = Color(0xFFFF5555),
    onError = Color(0xFF290A0A),
    errorContainer = Color(0xFF4E1313),
    onErrorContainer = Color(0xFFF4CDCD),
    outline = Color(0xFF37303A),
    outlineVariant = Color(0xFF2A242E),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF37303A),
    surfaceDim = Color(0xFF121013),
    surfaceContainer = Color(0xFF1A171B),
    surfaceContainerHigh = Color(0xFF201A21),
    surfaceContainerHighest = Color(0xFF262027),
    surfaceContainerLow = Color(0xFF161317),
    surfaceContainerLowest = Color(0xFF0D0B0E)
)

// ---- Tema Royal Blue: claro, crema y azul royal (dúo de diseño) ----
private val RoyalBlueColorScheme = lightColorScheme(
    primary = Color(0xFF014BAA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2E3F9),
    onPrimaryContainer = Color(0xFF0B448E),
    inversePrimary = Color(0xFF328BFE),
    secondary = Color(0xFF54709A),
    onSecondary = Color(0xFFF5F7FA),
    secondaryContainer = Color(0xFFDEE4ED),
    onSecondaryContainer = Color(0xFF324767),
    tertiary = Color(0xFF7B4B9B),
    onTertiary = Color(0xFFF8F5FA),
    tertiaryContainer = Color(0xFFE7DDEE),
    onTertiaryContainer = Color(0xFF523267),
    background = Color(0xFFF8F3F0),
    onBackground = Color(0xFF1C2430),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C2430),
    surfaceVariant = Color(0xFFEDE6E0),
    onSurfaceVariant = Color(0xFF5C6672),
    surfaceTint = Color(0xFF014BAA),
    inverseSurface = Color(0xFF1C2430),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFD52222),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDCD2C8),
    outlineVariant = Color(0xFFE7DFD7),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE3DAD2),
    surfaceContainer = Color(0xFFF8F3F0),
    surfaceContainerHigh = Color(0xFFF1EAE4),
    surfaceContainerHighest = Color(0xFFEDE6E0),
    surfaceContainerLow = Color(0xFFFDFBF9),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Wine Red: claro, arena y rojo vino ----
private val WineRedColorScheme = lightColorScheme(
    primary = Color(0xFF7F011F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2DB),
    onPrimaryContainer = Color(0xFF8E0B2A),
    inversePrimary = Color(0xFFFD3565),
    secondary = Color(0xFF8E525E),
    onSecondary = Color(0xFFF9F5F6),
    secondaryContainer = Color(0xFFECDFE1),
    onSecondaryContainer = Color(0xFF67323C),
    tertiary = Color(0xFF756938),
    onTertiary = Color(0xFFFAF9F5),
    tertiaryContainer = Color(0xFFEEEBDD),
    onTertiaryContainer = Color(0xFF60572F),
    background = Color(0xFFF5EBD0),
    onBackground = Color(0xFF2E1A1C),
    surface = Color(0xFFFFFAF0),
    onSurface = Color(0xFF2E1A1C),
    surfaceVariant = Color(0xFFEEDFC0),
    onSurfaceVariant = Color(0xFF6E5250),
    surfaceTint = Color(0xFF7F011F),
    inverseSurface = Color(0xFF2E1A1C),
    inverseOnSurface = Color(0xFFFFFAF0),
    error = Color(0xFFCD2121),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDCC9A3),
    outlineVariant = Color(0xFFE8D9B8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFAF0),
    surfaceDim = Color(0xFFE7D8B4),
    surfaceContainer = Color(0xFFF5EBD0),
    surfaceContainerHigh = Color(0xFFF0E3C4),
    surfaceContainerHighest = Color(0xFFEEDFC0),
    surfaceContainerLow = Color(0xFFFAF1DC),
    surfaceContainerLowest = Color(0xFFFFFDF6)
)

// ---- Tema Orange: claro, leche y naranja quemado ----
private val OrangeColorScheme = lightColorScheme(
    primary = Color(0xFFC94512),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DDD2),
    onPrimaryContainer = Color(0xFF8C300D),
    inversePrimary = Color(0xFFEC5E27),
    secondary = Color(0xFFA6623D),
    onSecondary = Color(0xFFFDFCFB),
    secondaryContainer = Color(0xFFF1E2DA),
    onSecondaryContainer = Color(0xFF704229),
    tertiary = Color(0xFF617D2E),
    onTertiary = Color(0xFFFCFDFB),
    tertiaryContainer = Color(0xFFE9F1DA),
    onTertiaryContainer = Color(0xFF485D22),
    background = Color(0xFFFDFDF1),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFF3F0DC),
    onSurfaceVariant = Color(0xFF6B5D4F),
    surfaceTint = Color(0xFFC94512),
    inverseSurface = Color(0xFF2B2118),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFCF8F8),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFE4DFC4),
    outlineVariant = Color(0xFFEDEAD2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFECE9D2),
    surfaceContainer = Color(0xFFFDFDF1),
    surfaceContainerHigh = Color(0xFFF6F3E2),
    surfaceContainerHighest = Color(0xFFF3F0DC),
    surfaceContainerLow = Color(0xFFFEFEF8),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Plum: claro, leche rosada y ciruela profundo ----
private val PlumColorScheme = lightColorScheme(
    primary = Color(0xFF381932),
    onPrimary = Color(0xFFFFF3E6),
    primaryContainer = Color(0xFFEFDCEB),
    onPrimaryContainer = Color(0xFF6A2F5E),
    inversePrimary = Color(0xFFBB67AB),
    secondary = Color(0xFF654D60),
    onSecondary = Color(0xFFF8F6F8),
    secondaryContainer = Color(0xFFE9E2E8),
    onSecondaryContainer = Color(0xFF67325C),
    tertiary = Color(0xFF78473A),
    onTertiary = Color(0xFFFAF6F5),
    tertiaryContainer = Color(0xFFEEE0DD),
    onTertiaryContainer = Color(0xFF673D32),
    background = Color(0xFFFFF3E6),
    onBackground = Color(0xFF2A1426),
    surface = Color(0xFFFFFAF5),
    onSurface = Color(0xFF2A1426),
    surfaceVariant = Color(0xFFF7E4D2),
    onSurfaceVariant = Color(0xFF71596A),
    surfaceTint = Color(0xFF381932),
    inverseSurface = Color(0xFF2A1426),
    inverseOnSurface = Color(0xFFFFFAF5),
    error = Color(0xFFD52222),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFEBD3BE),
    outlineVariant = Color(0xFFF2E2CE),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFAF5),
    surfaceDim = Color(0xFFF0DCC4),
    surfaceContainer = Color(0xFFFFF3E6),
    surfaceContainerHigh = Color(0xFFF9EADA),
    surfaceContainerHighest = Color(0xFFF7E4D2),
    surfaceContainerLow = Color(0xFFFFF8EF),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Midnight Indigo: claro, vainilla e índigo noche ----
private val MidnightIndigoColorScheme = lightColorScheme(
    primary = Color(0xFF282B4A),
    onPrimary = Color(0xFFF5F2E4),
    primaryContainer = Color(0xFFDEDFED),
    onPrimaryContainer = Color(0xFF323667),
    inversePrimary = Color(0xFF8287BC),
    secondary = Color(0xFF61637A),
    onSecondary = Color(0xFFF6F7F8),
    secondaryContainer = Color(0xFFE3E3E8),
    onSecondaryContainer = Color(0xFF323667),
    tertiary = Color(0xFF8E4794),
    onTertiary = Color(0xFFFAF5FA),
    tertiaryContainer = Color(0xFFEDDDEE),
    onTertiaryContainer = Color(0xFF633267),
    background = Color(0xFFEEEBDA),
    onBackground = Color(0xFF1E2033),
    surface = Color(0xFFF8F6EC),
    onSurface = Color(0xFF1E2033),
    surfaceVariant = Color(0xFFE2DEC9),
    onSurfaceVariant = Color(0xFF5A5C6B),
    surfaceTint = Color(0xFF282B4A),
    inverseSurface = Color(0xFF1E2033),
    inverseOnSurface = Color(0xFFF8F6EC),
    error = Color(0xFFCD2121),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFD3CFB6),
    outlineVariant = Color(0xFFE0DCC6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCD8C2),
    surfaceContainer = Color(0xFFEEEBDA),
    surfaceContainerHigh = Color(0xFFE6E2CE),
    surfaceContainerHighest = Color(0xFFE2DEC9),
    surfaceContainerLow = Color(0xFFF4F1E2),
    surfaceContainerLowest = Color(0xFFF8F6EC)
)

// ---- Tema Cherry: claro, alabastro y cereza ----
private val CherryColorScheme = lightColorScheme(
    primary = Color(0xFF890149),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2E7),
    onPrimaryContainer = Color(0xFF8E0B50),
    inversePrimary = Color(0xFFFD0789),
    secondary = Color(0xFF9C5677),
    onSecondary = Color(0xFFFAF5F7),
    secondaryContainer = Color(0xFFEDDEE5),
    onSecondaryContainer = Color(0xFF67324B),
    tertiary = Color(0xFF866541),
    onTertiary = Color(0xFFFAF7F5),
    tertiaryContainer = Color(0xFFEEE6DD),
    onTertiaryContainer = Color(0xFF674E32),
    background = Color(0xFFF3F3E7),
    onBackground = Color(0xFF2E1220),
    surface = Color(0xFFFDFDF8),
    onSurface = Color(0xFF2E1220),
    surfaceVariant = Color(0xFFE9E7D2),
    onSurfaceVariant = Color(0xFF6E5560),
    surfaceTint = Color(0xFF890149),
    inverseSurface = Color(0xFF2E1220),
    inverseOnSurface = Color(0xFFFDFDF8),
    error = Color(0xFFD52222),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDBD8BE),
    outlineVariant = Color(0xFFE6E4CC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFE0DEC6),
    surfaceContainer = Color(0xFFF3F3E7),
    surfaceContainerHigh = Color(0xFFECEAD8),
    surfaceContainerHighest = Color(0xFFE9E7D2),
    surfaceContainerLow = Color(0xFFF8F8EE),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Forest: claro, hoja y verde bosque ----
private val ForestColorScheme = lightColorScheme(
    primary = Color(0xFF064734),
    onPrimary = Color(0xFFE0FFC2),
    primaryContainer = Color(0xFFD2F9ED),
    onPrimaryContainer = Color(0xFF09674C),
    inversePrimary = Color(0xFF0EA075),
    secondary = Color(0xFF406B5B),
    onSecondary = Color(0xFFF5F9F8),
    secondaryContainer = Color(0xFFDFECE7),
    onSecondaryContainer = Color(0xFF2D5D4B),
    tertiary = Color(0xFF384E73),
    onTertiary = Color(0xFFF5F7FA),
    tertiaryContainer = Color(0xFFDDE3EE),
    onTertiaryContainer = Color(0xFF324667),
    background = Color(0xFFE0FFC2),
    onBackground = Color(0xFF0C2B1E),
    surface = Color(0xFFF6FFEA),
    onSurface = Color(0xFF0C2B1E),
    surfaceVariant = Color(0xFFCDF2A4),
    onSurfaceVariant = Color(0xFF44604F),
    surfaceTint = Color(0xFF064734),
    inverseSurface = Color(0xFF0C2B1E),
    inverseOnSurface = Color(0xFFF6FFEA),
    error = Color(0xFFD52222),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFBFE392),
    outlineVariant = Color(0xFFD8F7B4),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF6FFEA),
    surfaceDim = Color(0xFFCFF0A2),
    surfaceContainer = Color(0xFFE0FFC2),
    surfaceContainerHigh = Color(0xFFD9FAB2),
    surfaceContainerHighest = Color(0xFFCDF2A4),
    surfaceContainerLow = Color(0xFFE9FFD0),
    surfaceContainerLowest = Color(0xFFF9FFF0)
)
