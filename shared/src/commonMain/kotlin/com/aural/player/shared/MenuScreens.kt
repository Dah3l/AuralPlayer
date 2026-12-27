// Pantallas del menú ⋮ de la biblioteca (PC): Apoyar, Contacto y
// Ajustes. Mismo contenido que en Android (mismos números y textos);
// en PC el copiar va por el portapapeles del sistema y los enlaces
// se abren en el navegador.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

/** Número de tarjeta CUP para donar por Transfermóvil (mismo que en Android). */
const val DONATION_CARD_CUP = "9227-9598-7391-3011"

/** Usuario de QvaPay para donaciones. */
const val DONATION_QVAPAY_USER = "@AuralPlayer"

/** Número de WhatsApp al que el donante confirma su donación. */
const val DONATION_CONFIRM_NUMBER = "59648522"

/** WhatsApp del desarrollador (código de país incluido). */
const val DEV_WHATSAPP_NUMBER = "5359648522"

/** Correo del desarrollador. */
const val DEV_EMAIL = "auralplayeroficial@gmail.com"

/** Instagram de Aural. */
const val AURAL_INSTAGRAM_URL = "https://instagram.com/auralplayer"

/** Página web oficial de Aural. */
const val AURAL_WEBSITE_URL = "https://auralplayer.dpdns.org"

/** Releases de GitHub (versión Windows). */
const val AURAL_GITHUB_RELEASES_URL = "https://github.com/Dah3l/AuralPlayer/releases"

/** Cabecera común: flecha de volver + título. */
@Composable
private fun MenuHeader(title: String, onBack: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onBack) {
            AuralIcon(
                AuralIcons.ArrowBack, "Volver",
                tint = MaterialTheme.colorScheme.onBackground
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
fun DonateScreen(
    onBack: () -> Unit,
    onCopy: (String) -> Unit
) {
    var copiedCard by remember { mutableStateOf(false) }
    var copiedQva by remember { mutableStateOf(false) }
    var copiedConfirm by remember { mutableStateOf(false) }
    LaunchedEffect(copiedCard) {
        if (copiedCard) {
            delay(2000); copiedCard = false
        }
    }
    LaunchedEffect(copiedQva) {
        if (copiedQva) {
            delay(2000); copiedQva = false
        }
    }
    LaunchedEffect(copiedConfirm) {
        if (copiedConfirm) {
            delay(2000); copiedConfirm = false
        }
    }
    Column(Modifier.fillMaxSize()) {
        MenuHeader(title = "Apoyar a Aural", onBack = onBack)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(12.dp))
            Text(text = "❤", fontSize = 56.sp)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "¿Te gusta Aural? ¡Dale cariño!",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "¡Gracias por estar aquí! La mejor forma de apoyar a Aural es seguir usándola día a día. Mantenerla gratis y libre de anuncios es nuestro compromiso; si deseas contribuir a su crecimiento, puedes hacer tu donación por cualquiera de estas vías. ¡Cada apoyo cuenta! 🎵",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(20.dp))

            // ---- Transfermóvil ----
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = "Transfermóvil",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tarjeta CUP:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DONATION_CARD_CUP,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onCopy(DONATION_CARD_CUP)
                            copiedCard = true
                        }) {
                            Text(if (copiedCard) "¡Copiado!" else "Copiar")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "1. Toca el botón para copiar el número\n" +
                            "2. Abre Transfermóvil → Transferencia\n" +
                            "3. Pega el número y dona lo que quieras",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---- Confirmación de la donación ----
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = "¿Ya donaste? Confírmalo",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Escríbeme por WhatsApp al $DONATION_CONFIRM_NUMBER para saber que tu apoyo llegó. ¡Gracias! ❤",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DONATION_CONFIRM_NUMBER,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onCopy(DONATION_CONFIRM_NUMBER)
                            copiedConfirm = true
                        }) {
                            Text(if (copiedConfirm) "¡Copiado!" else "Copiar")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ---- QvaPay ----
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(20.dp)) {
                    Text(
                        text = "QvaPay",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Usuario:",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = DONATION_QVAPAY_USER,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            onCopy(DONATION_QVAPAY_USER)
                            copiedQva = true
                        }) {
                            Text(if (copiedQva) "¡Copiado!" else "Copiar")
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "1. Toca el botón para copiar el usuario\n" +
                            "2. Ábrelo en QvaPay y dona el monto que desees",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = "¡Gracias por apoyar a Aural!",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
fun ContactScreen(
    onBack: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    Column(Modifier.fillMaxSize()) {
        MenuHeader(title = "Contacto", onBack = onBack)
        Column(Modifier.verticalScroll(rememberScrollState())) {
            Text(
                text = "¿Dudas, ideas o problemas con Aural? Escríbeme por donde prefieras.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            ContactRow(
                title = "WhatsApp",
                subtitle = "+53 59648522",
                onClick = { onOpenUrl("https://wa.me/$DEV_WHATSAPP_NUMBER") }
            )
            ContactRow(
                title = "Correo",
                subtitle = DEV_EMAIL,
                onClick = { onOpenUrl("mailto:$DEV_EMAIL") }
            )
            ContactRow(
                title = "Instagram",
                subtitle = "@auralplayer",
                onClick = { onOpenUrl(AURAL_INSTAGRAM_URL) }
            )
            ContactRow(
                title = "Página web",
                subtitle = "auralplayer.dpdns.org",
                onClick = { onOpenUrl(AURAL_WEBSITE_URL) }
            )
        }
    }
}

@Composable
private fun ContactRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Text(
            text = "Abrir",
            color = scheme.primary,
            fontSize = 14.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

/**
 * Ajustes PC en dos columnas, con los mismos elementos que el
 * móvil. Lo que aún no tiene motor en PC se muestra con estado
 * honesto «llega en un bloque siguiente»: ningún ajuste
 * desaparece y ningún botón queda mudo.
 */
@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    versionName: String,
    onExportBackup: () -> Boolean,
    onImportBackup: () -> Boolean,
    onClearData: () -> Boolean,
    onNotice: (String) -> Unit,
    islandEnabled: Boolean,
    cometEnabled: Boolean,
    islandAppearance: String,
    islandButtonColorHex: String?,
    islandCometColorHex: String?,
    onSetIslandEnabled: (Boolean) -> Unit,
    onSetCometEnabled: (Boolean) -> Unit,
    onSetIslandAppearance: (String) -> Unit,
    onSetIslandButtonColor: (String?) -> Unit,
    onSetIslandCometColor: (String?) -> Unit,
    crossfadeEnabled: Boolean = false,
    crossfadeSeconds: Int = 5,
    skipFadeEnabled: Boolean = true,
    visualCrossfadeEnabled: Boolean = true,
    onSetCrossfadeEnabled: (Boolean) -> Unit = {},
    onSetCrossfadeSeconds: (Int) -> Unit = {},
    onSetSkipFadeEnabled: (Boolean) -> Unit = {},
    onSetVisualCrossfadeEnabled: (Boolean) -> Unit = {},
    anonymousStatsSupported: Boolean = false,
    anonymousStatsEnabled: Boolean = true,
    anonymousStatsIsDebug: Boolean = false,
    onSetAnonymousStatsEnabled: (Boolean) -> Unit = {},
    onOpenThemes: () -> Unit = {},
    onCheckUpdates: () -> Unit = {},
    onDonate: () -> Unit = {},
    onContact: () -> Unit = {},
    onSetIconStyle: (AuralIconStyle) -> Unit = { AuralIconStyleState.current = it },
    dataSaver: Boolean = true,
    onSetDataSaver: (Boolean) -> Unit = {},
    lyricFontScale: Float = 1f,
    onSetLyricFontScale: (Float) -> Unit = {},
    playbackState: PlaybackState = PlaybackState(),
    playerActions: PlayerActions? = null
) {
    val scheme = MaterialTheme.colorScheme
    var showLicense by remember { mutableStateOf(false) }
    var showClearConfirm by remember { mutableStateOf(false) }
    var section by remember { mutableStateOf("Perfil") }
    var query by remember { mutableStateOf("") }
    val sections = listOf(
        Triple("Perfil", "Foto, nombre, cumpleaños y artistas seguidos", "perfil nombre cumpleanos mood artistas seguidos"),
        Triple("Sonido y reproducción", "Fundido, Mezcla DJ, ecualizador", "sonido crossfade dj ecualizador bateria velocidad temporizador"),
        Triple("Datos y descargas", "Calidad, streaming y ahorro", "datos descargas calidad streaming opus m4a wifi diagnostico"),
        Triple("Letras", "Destello, fuente y traducción", "letra destello fuente traduccion significado short"),
        Triple("Apariencia", "Tema, iconos y Dynamic Aural", "tema iconos lucide pixelart solar sticker isla pestanas orden"),
        Triple("Biblioteca y datos", "Carpetas, respaldo y despertador", "carpetas respaldo recordatorios auri despertador borrar"),
        Triple("Privacidad", "Estadísticas anónimas", "privacidad estadisticas anonimas tendencias"),
        Triple("Acerca de Aural", "Actualizaciones, apoyo y contacto", "version actualizar apoyar contacto licencia github iconos")
    )
    fun sectionIcon(name: String): ImageVector = when (name) {
        "Perfil" -> LucideIcons.User
        "Sonido y reproducción" -> LucideIcons.SlidersHorizontal
        "Datos y descargas" -> LucideIcons.Download
        "Letras" -> LucideIcons.Type
        "Apariencia" -> LucideIcons.Palette
        "Biblioteca y datos" -> LucideIcons.Folder
        "Privacidad" -> LucideIcons.Lock
        else -> LucideIcons.Info
    }
    Column(Modifier.fillMaxSize()) {
        MenuHeader(title = "Ajustes", onBack = onBack)
        Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
            // Lista de secciones + buscador
            Column(
                modifier = Modifier.width(300.dp).fillMaxHeight()
                    .background(scheme.surfaceContainerLow)
                    .padding(14.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Buscar en Ajustes") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = TextFieldDefaults.colors(
                        focusedContainerColor = scheme.surface,
                        unfocusedContainerColor = scheme.surface
                    ),
                    leadingIcon = {
                        AuralIcon(
                            LucideIcons.Search, contentDescription = "Buscar",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(19.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                AuralIcon(
                                    LucideIcons.X, contentDescription = "Limpiar búsqueda",
                                    tint = scheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                val visible = sections.filter { (title, subtitle, keywords) ->
                    query.isBlank() ||
                        title.contains(query, ignoreCase = true) ||
                        subtitle.contains(query, ignoreCase = true) ||
                        keywords.contains(query.lowercase())
                }
                if (visible.isEmpty()) {
                    Text(
                        "Sin resultados para «$query»",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(10.dp)
                    )
                }
                visible.forEach { (title, subtitle, _) ->
                    val selected = section == title
                    Row(
                        modifier = Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) scheme.primaryContainer
                                else Color.Transparent
                            )
                            .clickable { section = title }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AuralIcon(
                            sectionIcon(title), contentDescription = title,
                            tint = if (selected) scheme.onPrimaryContainer
                            else scheme.onSurfaceVariant,
                            modifier = Modifier.size(21.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                title,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) scheme.onPrimaryContainer
                                else scheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                subtitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
            Box(
                Modifier.width(1.dp).fillMaxHeight()
                    .background(scheme.outlineVariant)
            )
            // Detalle de la sección
            Column(
                modifier = Modifier.weight(1f).fillMaxHeight()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 28.dp, vertical = 18.dp)
            ) {
                Text(
                    section,
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.ExtraBold,
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(14.dp))
                when (section) {
                    "Perfil" -> {
                        SettingsHonestRow("Tu perfil", "Foto, nombre y cumpleaños")
                        SettingsHonestRow("Foto de perfil", "Se muestra en Radio Aural y Aural Party")
                        SettingsHonestRow("Nombre y cumpleaños", "Personaliza el saludo y tu felicitación")
                        SettingsNote("Tu mood: el mismo estado de Inicio. Crear, editar o borrar un mood aquí se refleja allí al momento.")
                        if (playerActions != null) MoodSelectorPc(playbackState, playerActions)
                        Spacer(Modifier.height(14.dp))
                        Text("Artistas seguidos", fontWeight = FontWeight.Bold, color = scheme.onSurface)
                        val followed = parseFollowedPc(playbackState.followedArtistsEncoded)
                        if (followed.isEmpty()) SettingsNote("Todavía no sigues artistas. Sigue uno desde Artistas afiliados en Inicio.")
                        followed.forEach { name ->
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                                Text(name, modifier = Modifier.weight(1f), color = scheme.onSurface)
                                TextButton(onClick = {
                                    playerActions?.setMoodState(playbackState.moodKey, playbackState.customMoodsEncoded,
                                        encodeFollowedPc(followed.filterNot { it == name }))
                                }) { Text("Dejar de seguir") }
                            }
                        }
                    }
                    "Sonido y reproducción" -> {
                        IslandSettingRow(
                            title = "Fundido entre canciones",
                            checked = crossfadeEnabled,
                            onCheckedChange = onSetCrossfadeEnabled
                        )
                        SettingsNote("La siguiente entra mientras la anterior se apaga")
                        if (crossfadeEnabled) {
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Duración del fundido",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "$crossfadeSeconds s",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = scheme.primary
                                )
                            }
                            Slider(
                                value = crossfadeSeconds.toFloat(),
                                onValueChange = { onSetCrossfadeSeconds(it.toInt()) },
                                valueRange = 1f..12f,
                                steps = 10
                            )
                            IslandSettingRow(
                                title = "Fundido al saltar de canción",
                                checked = skipFadeEnabled,
                                onCheckedChange = onSetSkipFadeEnabled
                            )
                            SettingsNote("Apagado, el cambio es instantáneo")
                            IslandSettingRow(
                                title = "Fundido visual de la portada",
                                checked = visualCrossfadeEnabled,
                                onCheckedChange = onSetVisualCrossfadeEnabled
                            )
                            SettingsNote("La portada cambia con el mismo fundido")
                        }
                        SettingsHonestRow("Ecualizador", "5 bandas, presets y bajos · hoy desde Now Playing")
                        SettingsHonestRow("Mezcla DJ", "Iguala el tempo con tu música guardada")
                        SettingsHonestRow("Ahorro de batería en reproducción", "Experimental en móvil")
                        SettingsHonestRow("Velocidad de reproducción", "Hoy desde Now Playing, solo sesión")
                        SettingsHonestRow("Temporizador", "Hoy desde Now Playing")
                    }
                    "Datos y descargas" -> {
                        SettingsHonestRow("Calidad de descarga", "Calidad · 128 Kbps / Ahorro · 48 Kbps")
                        SettingsHonestRow(
                            "Preguntar siempre la calidad antes de descargar",
                            "Cada descarga elige su calidad al momento"
                        )
                        IslandSettingRow(
                            title = "Ahorro de datos",
                            checked = dataSaver,
                            onCheckedChange = onSetDataSaver
                        )
                        SettingsNote(
                            if (dataSaver) "En línea suena ligero (M4A 48, OPUS solo si hace falta) y nada se precarga. El ahorro manda."
                            else "Calidad: mejor sonido en línea, más datos."
                        )
                        SettingsHonestRow("Formato de streaming", "M4A por defecto; OPUS ligero solo como fallback con ahorro")
                        SettingsHonestRow("Streaming solo con Wi-Fi", "No reproduce en línea con datos móviles")
                        SettingsHonestRow("Diagnóstico de streaming", "Tiempos de resolución, sin secretos")
                        SettingsNote(
                            "La música en línea puede variar según la región; con VPN la experiencia suele ser mejor."
                        )
                    }
                    "Letras" -> {
                        SettingsNote("Destello en Now Playing: el real palabra por palabra siempre gana; sin él, aproximado y marcado.")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("Tamaño de la letra (aA)", modifier = Modifier.weight(1f),
                                style = MaterialTheme.typography.bodyMedium)
                            listOf(0.85f to "S", 1f to "M", 1.2f to "L", 1.4f to "XL")
                                .forEach { (scale, label) ->
                                    Text(label,
                                        color = if (lyricFontScale == scale) scheme.primary
                                            else scheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.clickable {
                                            onSetLyricFontScale(scale)
                                        }.padding(horizontal = 10.dp, vertical = 8.dp))
                                }
                        }
                        SettingsHonestRow("Fuente de la letra", "Fuente y detalle de la letra guardada")
                        SettingsHonestRow("Traducción automática", "Al abrir una letra, si hay traducción")
                        SettingsNote("Significado y traducción viven en Now Playing, dentro de Aural y citando la fuente.")
                        SettingsHonestRow("Resolución de Aural Shorts", "Compacta, WhatsApp o HD")
                    }
                    "Apariencia" -> {
                        SettingsActionRow(
                            "Tema", "19 temas, Sakura rosa original incluido"
                        ) { onOpenThemes() }
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Estilo de iconos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        SettingsNote("Se aplica al momento en toda la app, transporte incluido")
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AuralIconStyle.entries.forEach { style ->
                                val selected = AuralIconStyleState.current == style
                                val sample = when (style) {
                                    AuralIconStyle.LUCIDE -> LucideIcons.HeartPreview
                                    AuralIconStyle.PIXELART -> PixelartIcons.Heart
                                    AuralIconStyle.SOLAR -> SolarIcons.Heart
                                    AuralIconStyle.STICKER -> StickerIcons.Heart
                                }
                                Column(
                                    modifier = Modifier.width(104.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) scheme.primaryContainer
                                            else scheme.surfaceContainerHigh
                                        )
                                        .border(
                                            width = if (selected) 2.dp else 1.dp,
                                            color = if (selected) scheme.primary
                                            else scheme.outlineVariant,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { onSetIconStyle(style) }
                                        .padding(vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    AuralIcon(
                                        sample, contentDescription = style.label,
                                        tint = scheme.primary,
                                        modifier = Modifier.size(if (selected) 30.dp else 26.dp)
                                    )
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        style.label,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) scheme.onPrimaryContainer
                                        else scheme.onSurface
                                    )
                                }
                            }
                        }
                        SettingsHonestRow("Color del icono", "Icono de la app por tema clásico")
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Dynamic Aural",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        SettingsNote("La píldora flotante con la canción que suena, siempre visible sobre las demás ventanas.")
                        Spacer(Modifier.height(8.dp))
                        IslandSettingRow(
                            title = "Mostrar isla",
                            checked = islandEnabled,
                            onCheckedChange = onSetIslandEnabled
                        )
                        IslandSettingRow(
                            title = "Aural Light (cometa)",
                            checked = cometEnabled,
                            onCheckedChange = onSetCometEnabled
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Apariencia de la píldora",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            if (islandAppearance == "auto") {
                                Button(onClick = { onSetIslandAppearance("auto") }) { Text("Automática") }
                                OutlinedButton(onClick = { onSetIslandAppearance("classic") }) { Text("Clásica") }
                            } else {
                                OutlinedButton(onClick = { onSetIslandAppearance("auto") }) { Text("Automática") }
                                Button(onClick = { onSetIslandAppearance("classic") }) { Text("Clásica") }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        IslandColorRow(
                            title = "Color de los botones",
                            selectedHex = islandButtonColorHex,
                            onSelect = onSetIslandButtonColor
                        )
                        IslandColorRow(
                            title = "Color de Aural Light (cometa)",
                            selectedHex = islandCometColorHex,
                            onSelect = onSetIslandCometColor
                        )
                        SettingsHonestRow("Orden de pestañas", "Arrastra para reordenar")
                        SettingsHonestRow("Orden de Canciones", "Criterio y dirección de la lista")
                        SettingsHonestRow("Orden de Artistas", "Criterio y dirección de la lista")
                        SettingsHonestRow("Orden de Álbumes", "Criterio y dirección de la lista")
                    }
                    "Biblioteca y datos" -> {
                        SettingsHonestRow(
                            "Carpetas de música",
                            "Elige de qué carpetas lee Aural · hoy en la pestaña Carpetas"
                        )
                        SettingsHonestRow("Carpetas ocultas", "Muestra las carpetas que ocultaste")
                        Spacer(Modifier.height(10.dp))
                        Text(
                            "Respaldo",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        SettingsNote("Guarda preferencias, playlists, favoritas y Top 10 en un archivo, o restaura uno guardado antes.")
                        Spacer(Modifier.height(10.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(onClick = {
                                onNotice(
                                    if (onExportBackup()) "Respaldo exportado"
                                    else "No se pudo exportar el respaldo"
                                )
                            }) { Text("Exportar respaldo") }
                            Button(onClick = {
                                onNotice(
                                    if (onImportBackup()) "Respaldo importado"
                                    else "No se pudo importar el respaldo"
                                )
                            }) { Text("Importar respaldo") }
                        }
                        SettingsHonestRow(
                            "Recordatorios de Auri",
                            "Racha, cumpleaños y tu semana; máximo 2 al día"
                        )
                        SettingsHonestRow("Despertador", "Todos los días o solo una vez")
                        Spacer(Modifier.height(14.dp))
                        Text(
                            "Borrar datos",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface
                        )
                        SettingsNote("Borra preferencias, carpetas, playlists, favoritas, historial, portadas y letras guardadas. Después hay que cerrar y volver a abrir la app.")
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = { showClearConfirm = true },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = scheme.error,
                                contentColor = scheme.onError
                            )
                        ) { Text("Borrar datos") }
                    }
                    "Privacidad" -> {
                        if (anonymousStatsSupported) {
                            IslandSettingRow(
                                title = ANONYMOUS_STATS_TITLE,
                                checked = anonymousStatsEnabled,
                                onCheckedChange = onSetAnonymousStatsEnabled
                            )
                            SettingsNote(ANONYMOUS_STATS_PRIVACY_TEXT)
                            if (anonymousStatsIsDebug) {
                                SettingsNote(ANONYMOUS_STATS_DEBUG_NOTE)
                            }
                        } else {
                            SettingsHonestRow(
                                ANONYMOUS_STATS_TITLE,
                                "En PC aún no se manda ningún ping"
                            )
                            SettingsNote(ANONYMOUS_STATS_PRIVACY_TEXT)
                        }
                    }
                    else -> {
                        Text(
                            "AuralPlayer $versionName\nEl sonido, sin ruido.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurface
                        )
                        Spacer(Modifier.height(10.dp))
                        SettingsActionRow("Buscar actualizaciones", "Versión $versionName") {
                            onCheckUpdates()
                        }
                        SettingsActionRow("Apoyar a Aural", "Apoya el proyecto") { onDonate() }
                        SettingsActionRow(
                            "Contacto", "WhatsApp, correo e Instagram"
                        ) { onContact() }
                        SettingsActionRow("Licencia", "GPL-3.0") { showLicense = true }
                        SettingsHonestRow("Repositorio en GitHub", "github.com/Dah3l/AuralPlayer")
                        SettingsNote(
                            "Iconos: Lucide (ISC) · Pixelarticons (MIT) · Solar de 480 Design (CC BY 4.0) · Sticker (MIT)"
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
    if (showLicense) {
        AlertDialog(
            onDismissRequest = { showLicense = false },
            title = { Text("Licencia") },
            text = {
                Text(
                    "AuralPlayer es software libre bajo la Licencia Pública General " +
                        "de GNU, versión 3. Puedes usarlo, estudiarlo, modificarlo y " +
                        "compartirlo bajo sus términos."
                )
            },
            confirmButton = {
                TextButton(onClick = { showLicense = false }) { Text("Cerrar") }
            }
        )
    }
    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text("¿Borrar todos los datos?") },
            text = {
                Text(
                    "Se borran preferencias, carpetas, playlists, favoritas, " +
                        "historial, portadas y letras. Después hay que cerrar y " +
                        "volver a abrir AuralPlayer."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showClearConfirm = false
                    onNotice(
                        if (onClearData()) "Datos borrados. Cierra y vuelve a abrir AuralPlayer."
                        else "No se pudieron borrar los datos"
                    )
                }) {
                    Text("Borrar", color = scheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text("Cancelar") }
            }
        )
    }
}

@Composable
private fun SettingsNote(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(vertical = 3.dp)
    )
}

/** Elemento móvil aún sin motor en PC: visible y honesto. */
@Composable
private fun SettingsHonestRow(title: String, subtitle: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Text(
            "Llega en un bloque siguiente",
            style = MaterialTheme.typography.labelSmall,
            color = scheme.primary,
            modifier = Modifier.clip(RoundedCornerShape(999.dp))
                .background(scheme.primaryContainer)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}

@Composable
private fun SettingsActionRow(
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurface
            )
            Text(
                subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        Text("›", color = scheme.onSurfaceVariant, fontSize = 20.sp)
    }
}

/** Fila con interruptor para un ajuste de la isla. */
@Composable
private fun IslandSettingRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

/** Fila para elegir un color de la isla: Auto (primario del tema) o una muestra. */
@Composable
private fun IslandColorRow(
    title: String,
    selectedHex: String?,
    onSelect: (String?) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 8.dp)
        ) {
            // Auto: círculo con una "A".
            Box(
                modifier = Modifier.size(28.dp)
                    .clip(CircleShape)
                    .border(
                        width = if (selectedHex == null) 2.dp else 1.dp,
                        color = if (selectedHex == null) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                        shape = CircleShape
                    )
                    .clickable { onSelect(null) },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "A",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
            ISLAND_COLOR_CHOICES.forEach { hex ->
                val color = parseHexColor(hex) ?: return@forEach
                val selected = selectedHex == hex
                Box(
                    modifier = Modifier.size(28.dp)
                        .clip(CircleShape)
                        .background(color)
                        .border(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                            shape = CircleShape
                        )
                        .clickable { onSelect(hex) }
                )
            }
        }
    }
}
