// Temas de Aural (Material 3)
package com.aural.player.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.aural.player.R

/** Temas disponibles en la app (nombre de catálogo + icono propio del repo).
 * HALLOWEEN es un tema de temporada: solo aparece en el picker durante su
 * ventana (27-oct..1-nov) y se auto-activa al primer arranque en ella. */
enum class AppTheme(val displayName: String, val iconRes: Int) {
    HALLOWEEN("Halloween", R.drawable.ic_launcher_foreground),
    CHRISTMAS("Navidad", R.drawable.ic_launcher_foreground),
    DOOMSDAY("Doomsday", R.drawable.ic_launcher_foreground),
    BOSQUE("Aural Classic", R.drawable.ic_launcher_foreground),
    OCEANO("Abyssal Indigo", R.drawable.ic_launcher_foreground_oceano),
    ATARDECER("Solar Amber", R.drawable.ic_launcher_foreground_atardecer),
    CLARO("Prism", R.drawable.ic_launcher_foreground_claro),
    NEON("Neon Prime", R.drawable.ic_launcher_foreground_neon),
    PERLA("Lunar Pearl", R.drawable.ic_launcher_foreground_perla),
    ROSA("Sakura", R.drawable.ic_launcher_foreground_rosa),
    NIGHTLY_SAKURA("Nightly Sakura", R.drawable.ic_launcher_foreground_sakura_nightly),
    MEDIANOCHE("Midnight X", R.drawable.ic_launcher_foreground_medianoche),
    ROYAL_BLUE("Royal Blue", R.drawable.ic_launcher_foreground_royal_blue),
    WINE_RED("Wine Red", R.drawable.ic_launcher_foreground_wine_red),
    ORANGE("Orange", R.drawable.ic_launcher_foreground_orange),
    PLUM("Plum", R.drawable.ic_launcher_foreground_plum),
    MIDNIGHT_INDIGO("Midnight Indigo", R.drawable.ic_launcher_foreground_midnight_indigo),
    CHERRY("Cherry", R.drawable.ic_launcher_foreground_cherry),
    FOREST("Forest", R.drawable.ic_launcher_foreground_forest)
}

/**
 * Tipografía de terror (Creepster, SIL OFL): se aplica SOLO cuando el tema
 * Halloween está activo (título "Aural" del home y del splash). Requiere el
 * archivo app/src/main/res/font/halloween.ttf en el repo.
 */
val HalloweenFontFamily = FontFamily(Font(R.font.halloween))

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
    background = Color(0xFF1A1B1F),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF222429),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF2A2D35),
    onSurfaceVariant = Color(0xFF9AA1B0),
    surfaceTint = Color(0xFF2ED3B7),
    inverseSurface = Color(0xFFE8EAF0),
    inverseOnSurface = Color(0xFF222429),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF363A44),
    outlineVariant = Color(0xFF2F333F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF363A44),
    surfaceDim = Color(0xFF1A1B1F),
    surfaceContainer = Color(0xFF222429),
    surfaceContainerHigh = Color(0xFF272A31),
    surfaceContainerHighest = Color(0xFF2A2D35),
    surfaceContainerLow = Color(0xFF1E1F23),
    surfaceContainerLowest = Color(0xFF151619)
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
    background = Color(0xFF191D23),
    onBackground = Color(0xFFE8EAF0),
    surface = Color(0xFF212730),
    onSurface = Color(0xFFE8EAF0),
    surfaceVariant = Color(0xFF28313E),
    onSurfaceVariant = Color(0xFF9AA8B8),
    surfaceTint = Color(0xFF4DA6FF),
    inverseSurface = Color(0xFFE8EAF0),
    inverseOnSurface = Color(0xFF212730),
    error = Color(0xFFF25A5F),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF343E4B),
    outlineVariant = Color(0xFF2D3642),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF343E4B),
    surfaceDim = Color(0xFF191D23),
    surfaceContainer = Color(0xFF212730),
    surfaceContainerHigh = Color(0xFF252C35),
    surfaceContainerHighest = Color(0xFF28313E),
    surfaceContainerLow = Color(0xFF1D222A),
    surfaceContainerLowest = Color(0xFF14171B)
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
    background = Color(0xFF1E1C1A),
    onBackground = Color(0xFFF0E8E0),
    surface = Color(0xFF272320),
    onSurface = Color(0xFFF0E8E0),
    surfaceVariant = Color(0xFF302A24),
    onSurfaceVariant = Color(0xFFB0A094),
    surfaceTint = Color(0xFFFF8C42),
    inverseSurface = Color(0xFFF0E8E0),
    inverseOnSurface = Color(0xFF272320),
    error = Color(0xFFF2555A),
    onError = Color(0xFF290A0B),
    errorContainer = Color(0xFF4E1315),
    onErrorContainer = Color(0xFFF4CDCE),
    outline = Color(0xFF443C36),
    outlineVariant = Color(0xFF3A342F),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF443C36),
    surfaceDim = Color(0xFF1E1C1A),
    surfaceContainer = Color(0xFF272320),
    surfaceContainerHigh = Color(0xFF2C2723),
    surfaceContainerHighest = Color(0xFF302A24),
    surfaceContainerLow = Color(0xFF231F1C),
    surfaceContainerLowest = Color(0xFF181615)
)

// ---- Tema Claro: claro completo ----
private val ClaroColorScheme = lightColorScheme(
    primary = Color(0xFF0A7551),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2F9EC),
    onPrimaryContainer = Color(0xFF096748),
    inversePrimary = Color(0xFF0D9668),
    secondary = Color(0xFF0B5FE9),
    onSecondary = Color(0xFFF4F7FA),
    secondaryContainer = Color(0xFFD2E1F9),
    onSecondaryContainer = Color(0xFF0B3D8E),
    tertiary = Color(0xFF8622C3),
    onTertiary = Color(0xFFF8F4FA),
    tertiaryContainer = Color(0xFFEAD4F7),
    onTertiaryContainer = Color(0xFF5A1782),
    background = Color(0xFFE9EBED),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFC8CACC),
    onSurfaceVariant = Color(0xFF485464),
    surfaceTint = Color(0xFF0A7551),
    inverseSurface = Color(0xFF0F172A),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFCD2121),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFFB7C0CA),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDFE1E3),
    surfaceContainer = Color(0xFFE9EBED),
    surfaceContainerHigh = Color(0xFFD9DBDC),
    surfaceContainerHighest = Color(0xFFC8CACC),
    surfaceContainerLow = Color(0xFFF1F2F3),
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
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AuralTypography,
        content = content
    )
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
    background = Color(0xFF161619),
    onBackground = HalloweenGhost,
    surface = Color(0xFF201D20),
    onSurface = HalloweenGhost,
    surfaceVariant = Color(0xFF2A262A),
    onSurfaceVariant = Color(0xFFB9B0AE),
    surfaceTint = HalloweenPumpkin,
    inverseSurface = HalloweenGhost,
    inverseOnSurface = Color(0xFF141114),
    inversePrimary = Color(0xFFB34E00),
    surfaceDim = Color(0xFF161619),
    surfaceBright = Color(0xFF3A3232),
    surfaceContainerLowest = Color(0xFF121213),
    surfaceContainerLow = Color(0xFF1C191C),
    surfaceContainer = Color(0xFF201D20),
    surfaceContainerHigh = Color(0xFF262226),
    surfaceContainerHighest = Color(0xFF2A262A),
    outline = Color(0xFF463A36),
    outlineVariant = Color(0xFF362E32),
    scrim = Color(0xFF000000),
    error = Color(0xFFFF6B6B),
    onError = Color(0xFF1A0505),
    errorContainer = Color(0xFF4A1414),
    onErrorContainer = Color(0xFFFFD0D0)
)

// ---- Tema Navidad: temporada 5-dic..26-dic (noche + rojo navideño + dorado) ----
private val ChristmasColorScheme = darkColorScheme(
    primary = Color(0xFFC81E3A),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF3D0E18),
    onPrimaryContainer = Color(0xFFFFD9DE),
    secondary = Color(0xFF2F6B4F),
    onSecondary = Color(0xFFE8F5EC),
    secondaryContainer = Color(0xFF173B2A),
    onSecondaryContainer = Color(0xFFD9EFE2),
    tertiary = Color(0xFFD9B45B),
    onTertiary = Color(0xFF1A1202),
    tertiaryContainer = Color(0xFF3E3010),
    onTertiaryContainer = Color(0xFFF7E7BC),
    background = Color(0xFF101613),
    onBackground = Color(0xFFF2F5F2),
    surface = Color(0xFF171D1A),
    onSurface = Color(0xFFF2F5F2),
    surfaceVariant = Color(0xFF232B26),
    onSurfaceVariant = Color(0xFFA9B4AB),
    surfaceTint = Color(0xFFC81E3A),
    inverseSurface = Color(0xFFF2F5F2),
    inverseOnSurface = Color(0xFF131715),
    inversePrimary = Color(0xFF9E1830),
    surfaceDim = Color(0xFF101613),
    surfaceBright = Color(0xFF333E36),
    surfaceContainerLowest = Color(0xFF0C100E),
    surfaceContainerLow = Color(0xFF141916),
    surfaceContainer = Color(0xFF171D1A),
    surfaceContainerHigh = Color(0xFF1E2621),
    surfaceContainerHighest = Color(0xFF232B26),
    outline = Color(0xFF4A584E),
    outlineVariant = Color(0xFF2E3831),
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
    tertiary = Color(0xFFD0695D),
    onTertiary = Color(0xFF280E0B),
    tertiaryContainer = Color(0xFF4B1B16),
    onTertiaryContainer = Color(0xFFF1D3D0),
    background = Color(0xFF16161E),
    onBackground = Color(0xFFF0F0FF),
    surface = Color(0xFF1E1E2A),
    onSurface = Color(0xFFF0F0FF),
    surfaceVariant = Color(0xFF26263A),
    onSurfaceVariant = Color(0xFFA0A0C0),
    surfaceTint = Color(0xFF00F0FF),
    inverseSurface = Color(0xFFF0F0FF),
    inverseOnSurface = Color(0xFF1E1E2A),
    error = Color(0xFFFF3366),
    onError = Color(0xFF290A12),
    errorContainer = Color(0xFF4E1322),
    onErrorContainer = Color(0xFFF4CDD6),
    outline = Color(0xFF363651),
    outlineVariant = Color(0xFF2C2C46),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF363651),
    surfaceDim = Color(0xFF16161E),
    surfaceContainer = Color(0xFF1E1E2A),
    surfaceContainerHigh = Color(0xFF222230),
    surfaceContainerHighest = Color(0xFF26263A),
    surfaceContainerLow = Color(0xFF1A1A24),
    surfaceContainerLowest = Color(0xFF121218)
)

// ---- Tema Perla: claro + grises suaves ----
private val PerlaColorScheme = lightColorScheme(
    primary = Color(0xFF566777),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE1E6EA),
    onPrimaryContainer = Color(0xFF324D67),
    inversePrimary = Color(0xFF8697A8),
    secondary = Color(0xFF5E676E),
    onSecondary = Color(0xFFF7F7F8),
    secondaryContainer = Color(0xFFE3E6E8),
    onSecondaryContainer = Color(0xFF325067),
    tertiary = Color(0xFF62428A),
    onTertiary = Color(0xFFF7F5FA),
    tertiaryContainer = Color(0xFFE4DCEE),
    onTertiaryContainer = Color(0xFF4A3267),
    background = Color(0xFFE6E6E8),
    onBackground = Color(0xFF2C2C2E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2C2C2E),
    surfaceVariant = Color(0xFFC6C6C8),
    onSurfaceVariant = Color(0xFF505054),
    surfaceTint = Color(0xFF566777),
    inverseSurface = Color(0xFF2C2C2E),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFCE0B00),
    onError = Color(0xFFFAF5F4),
    errorContainer = Color(0xFFF9D4D2),
    onErrorContainer = Color(0xFF8E120B),
    outline = Color(0xFFD1D1D6),
    outlineVariant = Color(0xFFCECED3),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFDCDCDE),
    surfaceContainer = Color(0xFFE6E6E8),
    surfaceContainerHigh = Color(0xFFD6D6D8),
    surfaceContainerHighest = Color(0xFFC6C6C8),
    surfaceContainerLow = Color(0xFFEFEFF0),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Rosa: claro + rosas ----
private val RosaColorScheme = lightColorScheme(
    primary = Color(0xFFFF4D8D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2E0),
    onPrimaryContainer = Color(0xFF8E0B3B),
    inversePrimary = Color(0xFFFF5C97),
    secondary = Color(0xFFFF8AB5),
    onSecondary = Color(0xFFFAF4F7),
    secondaryContainer = Color(0xFFF4D7E2),
    onSecondaryContainer = Color(0xFF772241),
    tertiary = Color(0xFF836125),
    onTertiary = Color(0xFFFAF8F4),
    tertiaryContainer = Color(0xFFF4E9D7),
    onTertiaryContainer = Color(0xFF6F5220),
    background = Color(0xFFF0E6E8),
    onBackground = Color(0xFF3A2A30),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF3A2A30),
    surfaceVariant = Color(0xFFE0BFCB),
    onSurfaceVariant = Color(0xFF8A5A6B),
    surfaceTint = Color(0xFFFF4D8D),
    inverseSurface = Color(0xFF3A2A30),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFFF3B30),
    onError = Color(0xFFFAF5F4),
    errorContainer = Color(0xFFF9D4D2),
    onErrorContainer = Color(0xFF8E120B),
    outline = Color(0xFFF5C6D6),
    outlineVariant = Color(0xFFE6C1CC),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEAD9DE),
    surfaceContainer = Color(0xFFF3E4E9),
    surfaceContainerHigh = Color(0xFFECD3DC),
    surfaceContainerHighest = Color(0xFFE3BCC9),
    surfaceContainerLow = Color(0xFFF7EEF1),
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
    background = Color(0xFF1E1E22),
    onBackground = Color(0xFFE8E8EC),
    surface = Color(0xFF26262C),
    onSurface = Color(0xFFE8E8EC),
    surfaceVariant = Color(0xFF2F2F38),
    onSurfaceVariant = Color(0xFF9A9AA5),
    surfaceTint = Color(0xFF9D7BFF),
    inverseSurface = Color(0xFFE8E8EC),
    inverseOnSurface = Color(0xFF26262C),
    error = Color(0xFFFF5555),
    onError = Color(0xFF290A0A),
    errorContainer = Color(0xFF4E1313),
    onErrorContainer = Color(0xFFF4CDCD),
    outline = Color(0xFF3A3A46),
    outlineVariant = Color(0xFF32323B),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF3A3A46),
    surfaceDim = Color(0xFF1E1E22),
    surfaceContainer = Color(0xFF26262C),
    surfaceContainerHigh = Color(0xFF2A2A32),
    surfaceContainerHighest = Color(0xFF2F2F38),
    surfaceContainerLow = Color(0xFF222226),
    surfaceContainerLowest = Color(0xFF18181B)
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
    background = Color(0xFF1E1C1F),
    onBackground = Color(0xFFF5EEF2),
    surface = Color(0xFF262327),
    onSurface = Color(0xFFF5EEF2),
    surfaceVariant = Color(0xFF3D2832),
    onSurfaceVariant = Color(0xFFAEA0AA),
    surfaceTint = Color(0xFFFF6FA5),
    inverseSurface = Color(0xFFF5EEF2),
    inverseOnSurface = Color(0xFF262327),
    error = Color(0xFFFF5555),
    onError = Color(0xFF290A0A),
    errorContainer = Color(0xFF4E1313),
    onErrorContainer = Color(0xFFF4CDCD),
    outline = Color(0xFF433C46),
    outlineVariant = Color(0xFF36303A),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFF433C46),
    surfaceDim = Color(0xFF29181F),
    surfaceContainer = Color(0xFF311E27),
    surfaceContainerHigh = Color(0xFF37222C),
    surfaceContainerHighest = Color(0xFF3D2832),
    surfaceContainerLow = Color(0xFF2C1B23),
    surfaceContainerLowest = Color(0xFF19171A)
)

// ---- Tema Royal Blue: claro, crema y azul royal (dúo de diseño) ----
private val RoyalBlueColorScheme = lightColorScheme(
    primary = Color(0xFF014BAA),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD2E3F9),
    onPrimaryContainer = Color(0xFF0B448E),
    inversePrimary = Color(0xFF328BFE),
    secondary = Color(0xFF4D678C),
    onSecondary = Color(0xFFF5F7FA),
    secondaryContainer = Color(0xFFDEE4ED),
    onSecondaryContainer = Color(0xFF324867),
    tertiary = Color(0xFF734792),
    onTertiary = Color(0xFFF8F5FA),
    tertiaryContainer = Color(0xFFE7DDEE),
    onTertiaryContainer = Color(0xFF513267),
    background = Color(0xFFE9E4E2),
    onBackground = Color(0xFF1C2430),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1C2430),
    surfaceVariant = Color(0xFFBCC6D4),
    onSurfaceVariant = Color(0xFF4A525B),
    surfaceTint = Color(0xFF014BAA),
    inverseSurface = Color(0xFF1C2430),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFC42020),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDCD2C8),
    outlineVariant = Color(0xFFD0C9C2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD3DDEB),
    surfaceContainer = Color(0xFFDDE6F4),
    surfaceContainerHigh = Color(0xFFCDD6E5),
    surfaceContainerHighest = Color(0xFFBCC6D4),
    surfaceContainerLow = Color(0xFFE5EEFE),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Wine Red: claro, arena y rojo vino ----
private val WineRedColorScheme = lightColorScheme(
    primary = Color(0xFF7F011F),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2DB),
    onPrimaryContainer = Color(0xFF8E0B2A),
    inversePrimary = Color(0xFFFD3565),
    secondary = Color(0xFF8B505C),
    onSecondary = Color(0xFFF9F5F6),
    secondaryContainer = Color(0xFFECDFE1),
    onSecondaryContainer = Color(0xFF67323D),
    tertiary = Color(0xFF6B5F33),
    onTertiary = Color(0xFFFAF9F5),
    tertiaryContainer = Color(0xFFEFEBDC),
    onTertiaryContainer = Color(0xFF61562E),
    background = Color(0xFFE6DDC4),
    onBackground = Color(0xFF2E1A1C),
    surface = Color(0xFFFFFAF0),
    onSurface = Color(0xFF2E1A1C),
    surfaceVariant = Color(0xFFC6BEA9),
    onSurfaceVariant = Color(0xFF5F4745),
    surfaceTint = Color(0xFF7F011F),
    inverseSurface = Color(0xFF2E1A1C),
    inverseOnSurface = Color(0xFFFFFAF0),
    error = Color(0xFFBB1E1E),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDCC9A3),
    outlineVariant = Color(0xFFD1C3A6),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFAF0),
    surfaceDim = Color(0xFFDCD4BB),
    surfaceContainer = Color(0xFFE6DDC4),
    surfaceContainerHigh = Color(0xFFD6CEB6),
    surfaceContainerHighest = Color(0xFFC6BEA9),
    surfaceContainerLow = Color(0xFFEFE8D6),
    surfaceContainerLowest = Color(0xFFFFFDF6)
)

// ---- Tema Orange: claro, leche y naranja quemado ----
private val OrangeColorScheme = lightColorScheme(
    primary = Color(0xFFBB4010),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9DDD2),
    onPrimaryContainer = Color(0xFF8D300C),
    inversePrimary = Color(0xFFEC5E26),
    secondary = Color(0xFF9B5B39),
    onSecondary = Color(0xFFFAF6F4),
    secondaryContainer = Color(0xFFF1E2DA),
    onSecondaryContainer = Color(0xFF704229),
    tertiary = Color(0xFF59722A),
    onTertiary = Color(0xFFF8FAF4),
    tertiaryContainer = Color(0xFFE9F1DA),
    onTertiaryContainer = Color(0xFF485D22),
    background = Color(0xFFEEEEE3),
    onBackground = Color(0xFF2B2118),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF2B2118),
    surfaceVariant = Color(0xFFE0C8B6),
    onSurfaceVariant = Color(0xFF5F5346),
    surfaceTint = Color(0xFFBB4010),
    inverseSurface = Color(0xFF2B2118),
    inverseOnSurface = Color(0xFFFFFFFF),
    error = Color(0xFFCD2121),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFE4DFC4),
    outlineVariant = Color(0xFFD5D3BD),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFF7DFCC),
    surfaceContainer = Color(0xFFFFE9D6),
    surfaceContainerHigh = Color(0xFFF0D8C5),
    surfaceContainerHighest = Color(0xFFE0C8B6),
    surfaceContainerLow = Color(0xFFFFEFDF),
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
    background = Color(0xFFF0E4D8),
    onBackground = Color(0xFF2A1426),
    surface = Color(0xFFFFFAF5),
    onSurface = Color(0xFF2A1426),
    surfaceVariant = Color(0xFFD1C3BD),
    onSurfaceVariant = Color(0xFF604C5A),
    surfaceTint = Color(0xFF381932),
    inverseSurface = Color(0xFF2A1426),
    inverseOnSurface = Color(0xFFFFFAF5),
    error = Color(0xFFC82020),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFEBD3BE),
    outlineVariant = Color(0xFFDACBB9),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFAF5),
    surfaceDim = Color(0xFFEADAD3),
    surfaceContainer = Color(0xFFF4E3DB),
    surfaceContainerHigh = Color(0xFFE3D2CD),
    surfaceContainerHighest = Color(0xFFD1C3BD),
    surfaceContainerLow = Color(0xFFF9EBE9),
    surfaceContainerLowest = Color(0xFFFFFFFF)
)

// ---- Tema Midnight Indigo: claro, vainilla e índigo noche ----
private val MidnightIndigoColorScheme = lightColorScheme(
    primary = Color(0xFF282B4A),
    onPrimary = Color(0xFFF5F2E4),
    primaryContainer = Color(0xFFDEDFED),
    onPrimaryContainer = Color(0xFF323667),
    inversePrimary = Color(0xFF8287BC),
    secondary = Color(0xFF5C5E74),
    onSecondary = Color(0xFFF6F7F8),
    secondaryContainer = Color(0xFFE3E3E8),
    onSecondaryContainer = Color(0xFF323667),
    tertiary = Color(0xFF86448C),
    onTertiary = Color(0xFFFAF5FA),
    tertiaryContainer = Color(0xFFEDDDEE),
    onTertiaryContainer = Color(0xFF633267),
    background = Color(0xFFE0DDCD),
    onBackground = Color(0xFF1E2033),
    surface = Color(0xFFF8F6EC),
    onSurface = Color(0xFF1E2033),
    surfaceVariant = Color(0xFFBBBCBA),
    onSurfaceVariant = Color(0xFF474955),
    surfaceTint = Color(0xFF282B4A),
    inverseSurface = Color(0xFF1E2033),
    inverseOnSurface = Color(0xFFF8F6EC),
    error = Color(0xFFBB1E1E),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFD3CFB6),
    outlineVariant = Color(0xFFCAC6B2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFD0D2CE),
    surfaceContainer = Color(0xFFDADBD7),
    surfaceContainerHigh = Color(0xFFCACCC9),
    surfaceContainerHighest = Color(0xFFBBBCBA),
    surfaceContainerLow = Color(0xFFE2E4E2),
    surfaceContainerLowest = Color(0xFFF8F6EC)
)

// ---- Tema Cherry: claro, alabastro y cereza ----
private val CherryColorScheme = lightColorScheme(
    primary = Color(0xFF890149),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF9D2E7),
    onPrimaryContainer = Color(0xFF8E0B50),
    inversePrimary = Color(0xFFFD0789),
    secondary = Color(0xFF8F4F6D),
    onSecondary = Color(0xFFFAF5F7),
    secondaryContainer = Color(0xFFEDDEE5),
    onSecondaryContainer = Color(0xFF67324B),
    tertiary = Color(0xFF7E5F3C),
    onTertiary = Color(0xFFFAF8F5),
    tertiaryContainer = Color(0xFFEFE6DC),
    onTertiaryContainer = Color(0xFF684E31),
    background = Color(0xFFE4E4D9),
    onBackground = Color(0xFF2E1220),
    surface = Color(0xFFFDFDF8),
    onSurface = Color(0xFF2E1220),
    surfaceVariant = Color(0xFFD6BDC2),
    onSurfaceVariant = Color(0xFF604A53),
    surfaceTint = Color(0xFF890149),
    inverseSurface = Color(0xFF2E1220),
    inverseOnSurface = Color(0xFFFDFDF8),
    error = Color(0xFFC42020),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFDBD8BE),
    outlineVariant = Color(0xFFCFCDB8),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFFFFFFF),
    surfaceDim = Color(0xFFEED4D7),
    surfaceContainer = Color(0xFFF6DEE0),
    surfaceContainerHigh = Color(0xFFE7CDD1),
    surfaceContainerHighest = Color(0xFFD6BDC2),
    surfaceContainerLow = Color(0xFFFFE6ED),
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
    background = Color(0xFFD3F0B6),
    onBackground = Color(0xFF0C2B1E),
    surface = Color(0xFFF6FFEA),
    onSurface = Color(0xFF0C2B1E),
    surfaceVariant = Color(0xFFB5CE9D),
    onSurfaceVariant = Color(0xFF3E5748),
    surfaceTint = Color(0xFF064734),
    inverseSurface = Color(0xFF0C2B1E),
    inverseOnSurface = Color(0xFFF6FFEA),
    error = Color(0xFFC82020),
    onError = Color(0xFFFAF4F4),
    errorContainer = Color(0xFFF8D3D3),
    onErrorContainer = Color(0xFF841515),
    outline = Color(0xFFBFE392),
    outlineVariant = Color(0xFFC2DEA2),
    scrim = Color(0xFF000000),
    surfaceBright = Color(0xFFF6FFEA),
    surfaceDim = Color(0xFFCAE6AF),
    surfaceContainer = Color(0xFFD3F0B6),
    surfaceContainerHigh = Color(0xFFC4DFA9),
    surfaceContainerHighest = Color(0xFFB5CE9D),
    surfaceContainerLow = Color(0xFFE0F5CA),
    surfaceContainerLowest = Color(0xFFF9FFF0)
)
