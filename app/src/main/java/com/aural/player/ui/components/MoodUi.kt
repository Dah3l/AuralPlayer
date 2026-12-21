// «Tu mood»: iconos PNG enviados por Dahel (Automático
// conserva ondas + destello) y selector tipo playlist
// reciente: botón con el valor actual que abre un modal
// con cada mood explicado. Inicio no carga portada.
package com.aural.player.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDropDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.aural.player.data.AuralMood
import com.aural.player.data.AuralMoodOption
import com.aural.player.data.CUSTOM_MOODS_MAX
import com.aural.player.data.CustomAuralMood
import com.aural.player.data.MOOD_DESCRIPTION_MAX
import com.aural.player.data.MOOD_NAME_MAX
import com.aural.player.data.SettingsStore
import com.aural.player.data.normalizeMoodName
import com.aural.player.data.sanitizeMoodDescription
import com.aural.player.data.sanitizeMoodName

/** Automático no trajo PNG: ondas de sonido + destello. */
private val automaticMoodIcon: ImageVector =
    ImageVector.Builder(
        "MoodAutomatic", 24.dp, 24.dp, 24f, 24f
    ).apply {
        path(
            fill = SolidColor(Color.Transparent),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 2.1f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(3f, 10f); lineTo(3f, 14f)
            moveTo(7f, 7f); lineTo(7f, 17f)
            moveTo(11f, 4.5f); lineTo(11f, 19.5f)
            moveTo(15f, 8f); lineTo(15f, 16f)
        }
        path(fill = SolidColor(Color.Black)) {
            moveTo(19.2f, 2.6f)
            curveTo(19.7f, 4.7f, 19.7f, 4.7f, 21.8f, 5.2f)
            curveTo(19.7f, 5.7f, 19.7f, 5.7f, 19.2f, 7.8f)
            curveTo(18.7f, 5.7f, 18.7f, 5.7f, 16.6f, 5.2f)
            curveTo(18.7f, 4.7f, 18.7f, 4.7f, 19.2f, 2.6f)
            close()
        }
    }.build()

/**
 * Icono de un mood teñido por alfa: los PNG de Dahel en
 * Feliz/Chill/Enfocado/Entrenamiento/Triste/Romántico/
 * Fiesta y el vector de ondas en Automático. Sin caja
 * blanca ni halo en claro, oscuro, Sakura o Doomsday.
 */
@Composable
fun MoodIcon(
    mood: AuralMood,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = mood.label
) {
    val bitmap = remember(mood) { auralMoodBitmap(mood) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(tint),
            filterQuality = FilterQuality.High
        )
    } else {
        Icon(
            imageVector = automaticMoodIcon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = modifier
        )
    }
}

/** Icono de la opción elegida (personalizado incluido). */
@Composable
fun MoodIcon(
    mood: AuralMoodOption,
    tint: Color,
    modifier: Modifier = Modifier,
    contentDescription: String? = mood.label
) {
    MoodIcon(
        mood = mood.icon,
        tint = tint,
        modifier = modifier,
        contentDescription = contentDescription
    )
}

/** Acento de cada mood; se mezcla con el tema al pintar. */
fun auralMoodAccent(mood: AuralMood): Color = when (mood) {
    AuralMood.AUTOMATIC -> Color(0xFF14B8A6)
    AuralMood.HAPPY -> Color(0xFFF59E0B)
    AuralMood.CHILL -> Color(0xFF6366F1)
    AuralMood.FOCUS -> Color(0xFF0EA5E9)
    AuralMood.WORKOUT -> Color(0xFFEF4444)
    AuralMood.SAD -> Color(0xFF64748B)
    AuralMood.ROMANTIC -> Color(0xFFEC4899)
    AuralMood.PARTY -> Color(0xFFA855F7)
}

/**
 * Arte de la tarjeta/cabecera mood: degradado suave del
 * acento mezclado con el tema + icono PNG 256 de Dahel
 * en círculo, nítido también en la cabecera grande. Sin
 * imagen remota: cero datos y cero espera en Inicio.
 */
@Composable
fun MoodArtwork(
    mood: AuralMoodOption,
    modifier: Modifier = Modifier,
    iconSize: Dp = 64.dp,
    iconOffsetY: Dp = 0.dp
) {
    val scheme = MaterialTheme.colorScheme
    val accent = auralMoodAccent(mood.icon)
    val top = lerp(accent, scheme.primary, 0.28f)
    val bottom = lerp(accent, scheme.surface, 0.42f)
    Box(
        modifier.background(
            Brush.linearGradient(listOf(top, bottom))
        ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .offset(y = iconOffsetY)
                .size(iconSize * 1.9f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.14f))
        )
        Box(
            Modifier
                .offset(y = iconOffsetY)
                .size(iconSize * 1.45f)
                .clip(CircleShape)
                .background(Color.White.copy(alpha = 0.16f))
                .border(
                    1.dp,
                    Color.White.copy(alpha = 0.38f),
                    CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            MoodIcon(
                mood = mood,
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
    }
}

/**
 * Selector de mood como el de playlist reciente
 * (Agregadas recientemente): botón redondo con el valor
 * actual y flecha; al pulsarlo abre el modal de moods.
 * Al final del modal se crean personalizados; los ya
 * creados se editan o borran sin robar el toque de
 * selección. Elegir cierra y avisa una sola vez;
 * cancelar o tocar fuera no cambia nada ni gasta datos.
 *
 * [selectOnCreate] true en la página Tu mood (crear lo
 * elige y carga); false en Perfil (crear no selecciona
 * ni busca hasta abrir Tu mood).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoodSelector(
    selected: AuralMoodOption,
    customMoods: List<CustomAuralMood>,
    selectOnCreate: Boolean,
    onSelect: (AuralMoodOption) -> Unit,
    onCreate: (
        name: String,
        description: String,
        icon: AuralMood,
        select: Boolean,
        onResult: (SettingsStore.CustomMoodResult) -> Unit
    ) -> Unit,
    onUpdate: (
        id: String,
        name: String,
        description: String,
        icon: AuralMood,
        onResult: (SettingsStore.CustomMoodResult) -> Unit
    ) -> Unit,
    onDelete: (CustomAuralMood) -> Unit,
    modifier: Modifier = Modifier,
    /**
     * true en la fila de acciones de la cabecera Tu
     * mood (derecha de Play/aleatorio): sin ancho
     * completo ni padding propio, ancho flexible con
     * tope y nombre con elipsis si es largo. false en
     * Perfil, como siempre.
     */
    compact: Boolean = false
) {
    var showModal by remember { mutableStateOf(false) }
    // editing = mood a editar; creating = crear uno.
    var editing by remember {
        mutableStateOf<CustomAuralMood?>(null)
    }
    var creating by remember { mutableStateOf(false) }
    var deleting by remember {
        mutableStateOf<CustomAuralMood?>(null)
    }
    Box(
        if (compact) {
            modifier.widthIn(max = 240.dp)
        } else {
            modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
        }
    ) {
        TextButton(
            onClick = { showModal = true },
            shape = CircleShape,
            modifier = Modifier
                .heightIn(min = 52.dp)
                .background(
                    MaterialTheme.colorScheme
                        .surfaceContainerHigh,
                    CircleShape
                )
                .semantics {
                    contentDescription =
                        "Tu mood: ${selected.label}. " +
                            "Tocar para cambiar"
                }
        ) {
            MoodIcon(
                mood = selected,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(24.dp),
                contentDescription = null
            )
            Spacer(Modifier.width(8.dp))
            Text(
                selected.label,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                // En la fila de acciones el nombre cede
                // con elipsis antes de empujar Play o
                // aleatorio; en Perfil no cambia nada.
                modifier = Modifier.weight(1f, fill = false)
            )
            Icon(
                Icons.Rounded.ArrowDropDown,
                contentDescription = "Elegir mood",
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
    if (showModal) {
        AuralFixedSheet(
            // En el formulario, fuera/atrás vuelve a la
            // lista sin cerrar la hoja ni guardar nada;
            // en la lista, cierra. Cerrar del pie solo
            // se ve en la lista: el formulario conserva
            // su Cancelar/Guardar explícito.
            onDismissRequest = {
                if (creating || editing != null) {
                    creating = false
                    editing = null
                } else {
                    showModal = false
                }
            },
            heightFraction = 0.72f,
            minHeight = 440.dp,
            adaptiveHeight = true,
            showCloseButton = !creating && editing == null
        ) {
            val editingMood = editing
            if (creating || editingMood != null) {
                CustomMoodForm(
                    modifier = Modifier.weight(1f, fill = false),
                    initial = editingMood,
                    customMoods = customMoods,
                    selectOnCreate = selectOnCreate,
                    onCancel = {
                        creating = false
                        editing = null
                    },
                    onSubmit = { name, description, icon,
                        onResult ->
                        if (editingMood != null) {
                            onUpdate(
                                editingMood.id, name,
                                description, icon
                            ) { result ->
                                if (result ==
                                    SettingsStore
                                        .CustomMoodResult.OK
                                ) {
                                    editing = null
                                    showModal = false
                                }
                                onResult(result)
                            }
                        } else {
                            onCreate(
                                name, description, icon,
                                selectOnCreate
                            ) { result ->
                                if (result ==
                                    SettingsStore
                                        .CustomMoodResult.OK
                                ) {
                                    creating = false
                                    showModal = false
                                }
                                onResult(result)
                            }
                        }
                    }
                )
            } else {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .padding(horizontal = 20.dp)
                ) {
                    Text(
                        "¿Cómo te sientes?",
                        style = MaterialTheme.typography
                            .titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Elige un estado y Aural arma la " +
                            "lista desde lo que escuchaste " +
                            "hace poco.",
                        style = MaterialTheme.typography
                            .bodyMedium,
                        color = MaterialTheme.colorScheme
                            .onSurfaceVariant
                    )
                    AuralMenuDivider()
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false)
                            .verticalScroll(
                                rememberScrollState()
                            ),
                        verticalArrangement =
                            Arrangement.spacedBy(8.dp)
                    ) {
                        AuralMood.entries.forEach { mood ->
                            val option =
                                AuralMoodOption
                                    .predefined(mood)
                            MoodOptionRow(
                                mood = option,
                                isSelected =
                                    option.key ==
                                        selected.key,
                                onClick = {
                                    showModal = false
                                    if (option.key !=
                                        selected.key
                                    ) {
                                        onSelect(option)
                                    }
                                }
                            )
                        }
                        customMoods.forEach { custom ->
                            val option =
                                AuralMoodOption.custom(custom)
                            MoodOptionRow(
                                mood = option,
                                isSelected =
                                    option.key ==
                                        selected.key,
                                onClick = {
                                    showModal = false
                                    if (option.key !=
                                        selected.key
                                    ) {
                                        onSelect(option)
                                    }
                                },
                                onEdit = { editing = custom },
                                onDelete = {
                                    deleting = custom
                                }
                            )
                        }
                        CreateMoodRow(
                            enabled = customMoods.size <
                                CUSTOM_MOODS_MAX,
                            onClick = { creating = true }
                        )
                    }
                }
            }
        }
    }
    deleting?.let { custom ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = {
                Text("¿Borrar «${custom.name}»?")
            },
            text = {
                Text(
                    if (selected.key == custom.key) {
                        "Es tu mood actual: al borrarlo, " +
                            "Tu mood vuelve a Automático."
                    } else {
                        "Se borra de este teléfono. " +
                            "Podrás crear otro cuando " +
                            "quieras."
                    }
                )
            },
            confirmButton = {
                HoldToConfirmButton(
                    label = "Borrar",
                    onConfirm = {
                        deleting = null
                        onDelete(custom)
                    }
                )
            },
            dismissButton = {
                TextButton(
                    onClick = { deleting = null }
                ) {
                    Text("Cancelar")
                }
            }
        )
    }
}

@Composable
private fun CreateMoodRow(
    enabled: Boolean,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .border(
                1.dp, scheme.outlineVariant,
                RoundedCornerShape(18.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                contentDescription =
                    "Crear mood personalizado"
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(scheme.primaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.Add,
                contentDescription = null,
                tint = scheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                "Crear mood personalizado",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = if (enabled) {
                    scheme.onSurface
                } else {
                    scheme.onSurfaceVariant
                }
            )
            Text(
                if (enabled) {
                    "Tu nombre, tu vibra, tu icono"
                } else {
                    "Ya tienes el máximo de moods " +
                        "personalizados"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

/**
 * Formulario crear/editar: nombre, qué quieres escuchar
 * e icono del set existente. Scroll + imePadding para
 * que el teclado no tape campos en pantalla pequeña.
 * Cancelar no guarda ni gasta datos.
 */
@Composable
private fun CustomMoodForm(
    modifier: Modifier = Modifier,
    initial: CustomAuralMood?,
    customMoods: List<CustomAuralMood>,
    selectOnCreate: Boolean,
    onCancel: () -> Unit,
    onSubmit: (
        name: String,
        description: String,
        icon: AuralMood,
        onResult: (SettingsStore.CustomMoodResult) -> Unit
    ) -> Unit
) {
    var name by remember(initial?.id) {
        mutableStateOf(initial?.name.orEmpty())
    }
    var description by remember(initial?.id) {
        mutableStateOf(initial?.description.orEmpty())
    }
    var icon by remember(initial?.id) {
        mutableStateOf(initial?.icon ?: AuralMood.HAPPY)
    }
    var error by remember(initial?.id) {
        mutableStateOf<String?>(null)
    }
    var saving by remember(initial?.id) {
        mutableStateOf(false)
    }
    val cleanName = sanitizeMoodName(name)
    val cleanDescription =
        sanitizeMoodDescription(description)
    val duplicate = cleanName.isNotBlank() &&
        (AuralMood.entries.any {
            normalizeMoodName(it.label) ==
                normalizeMoodName(cleanName)
        } || customMoods.any {
            it.id != initial?.id &&
                normalizeMoodName(it.name) ==
                    normalizeMoodName(cleanName)
        })
    val valid = cleanName.isNotBlank() &&
        cleanDescription.isNotBlank() && !duplicate
    Column(
        modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp)
    ) {
        Text(
            if (initial == null) {
                "Crear mood personalizado"
            } else {
                "Editar mood"
            },
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "Aural busca eso combinado con lo que " +
                "escuchaste hace poco.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme
                .onSurfaceVariant
        )
        Spacer(Modifier.height(18.dp))
        OutlinedTextField(
            value = name,
            onValueChange = {
                name = it.take(MOOD_NAME_MAX + 8)
                error = null
            },
            label = { Text("Nombre") },
            placeholder = {
                Text("Manejando de noche")
            },
            singleLine = true,
            isError = duplicate,
            supportingText = {
                Text(
                    when {
                        duplicate ->
                            "Ya existe un mood con " +
                                "ese nombre"
                        else ->
                            "${cleanName.length}/" +
                                "$MOOD_NAME_MAX"
                    }
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = description,
            onValueChange = {
                description =
                    it.take(MOOD_DESCRIPTION_MAX + 20)
                error = null
            },
            label = { Text("Qué quieres escuchar") },
            placeholder = {
                Text(
                    "Synthwave suave, carretera, " +
                        "años 80"
                )
            },
            minLines = 2,
            maxLines = 4,
            supportingText = {
                Text(
                    "${cleanDescription.length}/" +
                        "$MOOD_DESCRIPTION_MAX"
                )
            },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        Text(
            "Icono",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement =
                Arrangement.spacedBy(10.dp)
        ) {
            AuralMood.entries.forEach { candidate ->
                val chosen = candidate == icon
                val scheme = MaterialTheme.colorScheme
                Box(
                    Modifier
                        .size(58.dp)
                        .clip(CircleShape)
                        .background(
                            if (chosen) {
                                scheme.primaryContainer
                            } else {
                                scheme.surfaceContainerLow
                            }
                        )
                        .border(
                            if (chosen) 2.dp else 1.dp,
                            if (chosen) {
                                scheme.primary
                            } else {
                                scheme.outlineVariant
                            },
                            CircleShape
                        )
                        .clickable { icon = candidate }
                        .semantics {
                            role = Role.RadioButton
                            selected = chosen
                            contentDescription =
                                "Icono ${candidate.label}" +
                                    if (chosen) {
                                        ". Elegido"
                                    } else {
                                        ""
                                    }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    MoodIcon(
                        mood = candidate,
                        tint = scheme.onSurface,
                        modifier = Modifier.size(34.dp),
                        contentDescription = null
                    )
                }
            }
        }
        error?.let { message ->
            Spacer(Modifier.height(12.dp))
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error
            )
        }
        Spacer(Modifier.height(22.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onCancel,
                enabled = !saving
            ) {
                Text("Cancelar")
            }
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (!valid || saving) return@Button
                    saving = true
                    error = null
                    onSubmit(
                        cleanName, cleanDescription, icon
                    ) { result ->
                        saving = false
                        error = when (result) {
                            SettingsStore.CustomMoodResult
                                .OK -> null
                            SettingsStore.CustomMoodResult
                                .DUPLICATE_NAME ->
                                "Ya existe un mood con " +
                                    "ese nombre"
                            SettingsStore.CustomMoodResult
                                .LIMIT ->
                                "Ya tienes el máximo de " +
                                    "moods personalizados"
                            SettingsStore.CustomMoodResult
                                .INVALID ->
                                "Completa nombre y qué " +
                                    "quieres escuchar"
                            SettingsStore.CustomMoodResult
                                .NOT_FOUND ->
                                "Ese mood ya no existe"
                        }
                    }
                },
                enabled = valid && !saving,
                modifier = Modifier.heightIn(min = 52.dp)
            ) {
                Text(
                    when {
                        initial != null -> "Guardar"
                        selectOnCreate ->
                            "Crear y usar"
                        else -> "Crear"
                    }
                )
            }
        }
    }
}

@Composable
private fun MoodOptionRow(
    mood: AuralMoodOption,
    isSelected: Boolean,
    onClick: () -> Unit,
    onEdit: (() -> Unit)? = null,
    onDelete: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val accent = auralMoodAccent(mood.icon)
    val rowBackground = if (isSelected) {
        scheme.primaryContainer
    } else {
        scheme.surfaceContainerLow
    }
    val rowBorder = if (isSelected) {
        scheme.primary
    } else {
        scheme.outlineVariant
    }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(rowBackground)
            .border(1.dp, rowBorder, RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .semantics {
                role = Role.RadioButton
                selected = isSelected
                contentDescription =
                    "${mood.label}. ${mood.description}" +
                        if (isSelected) ". Seleccionado" else ""
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(
                    lerp(accent, scheme.surface, 0.78f)
                ),
            contentAlignment = Alignment.Center
        ) {
            MoodIcon(
                mood = mood,
                tint = scheme.onSurface,
                modifier = Modifier.size(32.dp),
                contentDescription = null
            )
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                mood.label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                mood.description,
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (isSelected) {
            Spacer(Modifier.width(10.dp))
            Box(
                Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(scheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.Check,
                    contentDescription = "Seleccionado",
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
        if (onEdit != null) {
            IconButton(
                onClick = onEdit,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    Icons.Rounded.Edit,
                    contentDescription =
                        "Editar ${mood.label}",
                    tint = scheme.onSurfaceVariant
                )
            }
        }
        if (onDelete != null) {
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(44.dp)
            ) {
                Icon(
                    Icons.Rounded.Delete,
                    contentDescription =
                        "Borrar ${mood.label}",
                    tint = scheme.onSurfaceVariant
                )
            }
        }
    }
}
