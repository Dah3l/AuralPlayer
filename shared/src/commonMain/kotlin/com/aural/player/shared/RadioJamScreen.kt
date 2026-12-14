// Pantalla Radio Aural + salas Jam, compartida Android/PC.
// Estaciones permanentes con oyentes en vivo, crear sala, unirse
// por código/enlace, sala actual con participantes, cola y chat,
// y editor de listas de estación solo tras admin_auth válido.
// Identidad Aural: tarjetas definidas y mesh en la cabecera.
package com.aural.player.shared

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class JamSearchMode { ADD_QUEUE, PLAY_NOW, STATION_ADD }

@Composable
fun RadioJamScreen(
    controller: RadioJamController,
    initialName: String,
    onNameConfirmed: (String) -> Unit = {},
    onBack: () -> Unit,
    searchTracks: suspend (String) -> List<JamTrack>,
    onShareInvite: (String) -> Unit = {},
    onCopy: (String) -> Unit = {},
    playbackSupported: Boolean = true,
    /**
     * En Android las estaciones viven fijas en Emisoras y esta
     * pantalla es solo Jam (crear/unirse); en PC, sin pestaña
     * Emisoras, se muestran aquí.
     */
    showStations: Boolean = true,
    pendingJoinCode: String? = null,
    onConsumePendingJoin: () -> Unit = {}
) {
    val state by controller.state.collectAsState()
    val scheme = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    var name by remember(initialName) {
        mutableStateOf(initialName.ifBlank { "" })
    }
    var joinCode by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var createMode by remember { mutableStateOf("collaborative") }
    var chatText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<JamChatMessage?>(null) }
    var adminKey by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf<JamSearchMode?>(null) }
    var nowMs by remember { mutableStateOf(SystemDates.nowEpochMillis()) }

    LaunchedEffect(Unit) {
        controller.refreshStations()
        while (true) {
            delay(1000L)
            nowMs = SystemDates.nowEpochMillis()
        }
    }
    LaunchedEffect(pendingJoinCode) {
        val code = pendingJoinCode ?: return@LaunchedEffect
        joinCode = code
        onConsumePendingJoin()
        if (name.isNotBlank() && radioJamConfigured()) {
            onNameConfirmed(name.trim())
            controller.joinRoom(code, name)
        }
    }

    val configured = radioJamConfigured()
    val cooldownLeftSec =
        ((state.cooldownUntilMs - nowMs) / 1000L).coerceAtLeast(0L)

    Column(Modifier.fillMaxSize().background(scheme.background)) {
        // Cabecera con mesh Aural.
        Box(Modifier.fillMaxWidth()) {
            Canvas(Modifier.fillMaxWidth().height(118.dp)) {
                drawRect(
                    Brush.horizontalGradient(
                        listOf(
                            scheme.primary.copy(alpha = 0.30f),
                            scheme.tertiary.copy(alpha = 0.22f),
                            scheme.background
                        )
                    )
                )
                drawCircle(
                    color = scheme.primary.copy(alpha = 0.20f),
                    radius = size.height * 0.85f,
                    center = Offset(size.width * 0.88f, size.height * 0.1f)
                )
                drawCircle(
                    color = scheme.tertiary.copy(alpha = 0.16f),
                    radius = size.height * 0.6f,
                    center = Offset(size.width * 0.65f, size.height * 1.05f)
                )
            }
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(AuralIcons.ArrowBack, "Volver", tint = scheme.onBackground)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (showStations) "Radio Aural" else "Salas Jam",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground
                    )
                    Text(
                        if (showStations) {
                            "Estaciones en vivo y salas Jam con tu gente"
                        } else {
                            "Crea una sala o únete con un código"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                if (state.inRoom) {
                    OutlinedButton(onClick = { controller.leaveRoom() }) {
                        Text("Salir")
                    }
                }
            }
        }

        val listState = rememberLazyListState()
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(
                horizontal = 16.dp, vertical = 12.dp
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (!configured) {
                item(key = "unconfigured") {
                    JamCard {
                        Text(
                            "Servidor no configurado todavía",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "La Radio Aural aún no tiene servidor en esta " +
                                "versión, así que las estaciones CUBA e " +
                                "INTERNACIONAL y las salas Jam no están " +
                                "disponibles por ahora. Tu música local y " +
                                "en línea sigue funcionando normal.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            if (!playbackSupported) {
                item(key = "pc-note") {
                    JamCard {
                        Text(
                            "En la PC puedes entrar, ver la sala y chatear, " +
                                "pero la reproducción en línea de la radio " +
                                "aún no suena aquí: eso hoy es del teléfono.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }
            state.notice?.let { notice ->
                item(key = "notice") {
                    JamCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                notice,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = { controller.setNotice(null) }
                            ) {
                                Icon(AuralIcons.Close, "Cerrar aviso")
                            }
                        }
                    }
                }
            }
            if (state.connection == JamConnection.RECONNECTING ||
                state.connection == JamConnection.CONNECTING
            ) {
                item(key = "connecting") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (state.connection == JamConnection.RECONNECTING) {
                                "Reconectando con la sala…"
                            } else {
                                "Conectando…"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
            }

            if (!state.inRoom) {
                // Nombre visible: el del perfil, editable al entrar.
                item(key = "name") {
                    JamCard {
                        Text(
                            "Tu nombre en la sala",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Nombre") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            "Sale de tu perfil de Aural; si lo cambias aquí, " +
                                "se guarda como tu nombre.",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 6.dp)
                        )
                    }
                }

                // Estaciones permanentes con oyentes en vivo
                // (en Android viven fijas en Emisoras).
                if (showStations) {
                item(key = "stations-title") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Estaciones en vivo",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.loadingStations) {
                            CircularProgressIndicator(Modifier.size(18.dp))
                        } else if (configured) {
                            TextButton(
                                onClick = { controller.refreshStations() }
                            ) { Text("Actualizar") }
                        }
                    }
                }
                if (configured && state.stationsError != null) {
                    item(key = "stations-error") {
                        Text(
                            state.stationsError ?: "",
                            style = MaterialTheme.typography.bodyMedium,
                            color = scheme.error
                        )
                    }
                }
                if (configured && state.stations.isEmpty() &&
                    !state.loadingStations && state.stationsError == null
                ) {
                    item(key = "stations-empty") {
                        Text(
                            "Todavía no hay estaciones para mostrar.",
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                itemsIndexed(
                    state.stations,
                    key = { index, station -> "station-${station.code}-$index" }
                ) { _, station ->
                    JamCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                Modifier.size(52.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(scheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    AuralIcons.MusicNote,
                                    contentDescription = null,
                                    tint = scheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        station.name.ifBlank { station.code },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    JamBadge("EN VIVO")
                                }
                                Text(
                                    buildString {
                                        append("${station.listeners} oyentes ahora")
                                        if (station.stationMode == "admin") {
                                            append(" · DJ en vivo")
                                        }
                                        station.nowPlayingTitle?.let { title ->
                                            append("\n♪ $title")
                                            station.nowPlayingArtist
                                                ?.takeIf { it.isNotBlank() }
                                                ?.let { append(" — $it") }
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Button(
                                enabled = configured,
                                onClick = {
                                    onNameConfirmed(
                                        name.trim().ifBlank { "Invitado" }
                                    )
                                    controller.joinRoom(station.code, name)
                                }
                            ) { Text("Escuchar") }
                        }
                    }
                }

                }
                // Crear sala privada.
                item(key = "create") {
                    JamCard {
                        Text(
                            "Crear una sala Jam",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = roomName,
                            onValueChange = { roomName = it },
                            label = { Text("Nombre de la sala") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            JamChoice(
                                label = "Colaborativa",
                                selected = createMode == "collaborative",
                                modifier = Modifier.weight(1f)
                            ) { createMode = "collaborative" }
                            Spacer(Modifier.width(8.dp))
                            JamChoice(
                                label = "Solo anfitrión",
                                selected = createMode == "host_only",
                                modifier = Modifier.weight(1f)
                            ) { createMode = "host_only" }
                        }
                        Text(
                            if (createMode == "collaborative") {
                                "Todos pueden añadir canciones a la cola."
                            } else {
                                "Solo tú mandas qué suena."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.padding(vertical = 6.dp)
                        )
                        Button(
                            enabled = configured,
                            onClick = {
                                onNameConfirmed(
                                    name.trim().ifBlank { "Invitado" }
                                )
                                controller.createRoom(roomName, createMode, name)
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Crear sala") }
                    }
                }

                // Unirse por código o enlace pegado.
                item(key = "join") {
                    JamCard {
                        Text(
                            "Unirse con un código",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(8.dp))
                        OutlinedTextField(
                            value = joinCode,
                            onValueChange = { joinCode = it },
                            label = { Text("Código o enlace de invitación") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Button(
                            enabled = configured && joinCode.isNotBlank(),
                            onClick = {
                                onNameConfirmed(
                                    name.trim().ifBlank { "Invitado" }
                                )
                                controller.joinRoom(
                                    extractJamCode(joinCode), name
                                )
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Entrar a la sala") }
                    }
                }
            } else {
                val room = state.room
                // Sala actual: cabecera, código e invitación.
                item(key = "room-head") {
                    JamCard {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        room?.name?.ifBlank { room.code }
                                            ?: "Sala",
                                        style = MaterialTheme.typography
                                            .titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (room?.isStation == true) {
                                        Spacer(Modifier.width(8.dp))
                                        JamBadge("EN VIVO")
                                    }
                                }
                                Text(
                                    buildString {
                                        append("Código ${room?.code ?: ""}")
                                        append(" · ${state.participants.size} en la sala")
                                        if (room?.isStation == true) {
                                            append(
                                                if (state.stationMode == "admin") {
                                                    " · DJ en vivo"
                                                } else {
                                                    " · piloto automático"
                                                }
                                            )
                                        } else {
                                            append(
                                                if (room?.isCollaborative == true) {
                                                    " · colaborativa"
                                                } else {
                                                    " · solo anfitrión"
                                                }
                                            )
                                        }
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        }
                        if (room?.isStation != true && room != null) {
                            Spacer(Modifier.height(10.dp))
                            Row {
                                OutlinedButton(
                                    onClick = { onShareInvite(room.code) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        AuralIcons.Share, null,
                                        Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text("Invitar")
                                }
                                Spacer(Modifier.width(8.dp))
                                OutlinedButton(
                                    onClick = { onCopy(room.code) },
                                    modifier = Modifier.weight(1f)
                                ) { Text("Copiar código") }
                            }
                            if (state.isHost) {
                                Spacer(Modifier.height(8.dp))
                                Row {
                                    JamChoice(
                                        label = "Colaborativa",
                                        selected = room.isCollaborative,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        controller.changeRoomMode(
                                            "collaborative"
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    JamChoice(
                                        label = "Solo anfitrión",
                                        selected = !room.isCollaborative,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        controller.changeRoomMode("host_only")
                                    }
                                }
                            }
                        }
                    }
                }

                // Ahora suena.
                item(key = "now-playing") {
                    val track = state.playback.track
                    JamCard {
                        if (track == null) {
                            Text(
                                "Esperando la primera canción…",
                                style = MaterialTheme.typography.bodyMedium,
                                color = scheme.onSurfaceVariant
                            )
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CoverArt(
                                    bitmap = rememberUrlImage(track.coverUrl),
                                    modifier = Modifier.size(64.dp),
                                    cornerRadius = 12.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(
                                        track.title.ifBlank { "Sin título" },
                                        style = MaterialTheme.typography
                                            .titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        listOf(track.artist, track.album)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = scheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    track.suggestedBy?.let { by ->
                                        Text(
                                            "Sugerida por $by",
                                            style = MaterialTheme.typography
                                                .bodySmall,
                                            color = scheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            val duration = track.durationMs
                            val expected = controller
                                .currentExpectedPositionMs()
                            var dragging by remember(track.id) {
                                mutableStateOf<Float?>(null)
                            }
                            Slider(
                                value = dragging
                                    ?: if (duration > 0L) {
                                        (expected.toFloat() / duration)
                                            .coerceIn(0f, 1f)
                                    } else {
                                        0f
                                    },
                                onValueChange = { value ->
                                    if (state.canControl) dragging = value
                                },
                                onValueChangeFinished = {
                                    val value = dragging
                                    dragging = null
                                    if (value != null && duration > 0L &&
                                        state.canControl
                                    ) {
                                        controller.hostSeek(
                                            (value * duration).toLong()
                                        )
                                    }
                                },
                                enabled = state.canControl && duration > 0L
                            )
                            Row {
                                Text(
                                    formatJamTime(expected),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    formatJamTime(duration),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                            if (state.canControl) {
                                Spacer(Modifier.height(6.dp))
                                Row(
                                    verticalAlignment = Alignment
                                        .CenterVertically
                                ) {
                                    Button(
                                        onClick = {
                                            controller.hostPlayPause(
                                                !state.playback.isPlaying
                                            )
                                        }
                                    ) {
                                        Icon(
                                            if (state.playback.isPlaying) {
                                                AuralIcons.Pause
                                            } else {
                                                AuralIcons.Play
                                            },
                                            contentDescription = null,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            if (state.playback.isPlaying) {
                                                "Pausar"
                                            } else {
                                                "Reproducir"
                                            }
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = { controller.hostSkipNext() }
                                    ) {
                                        Icon(
                                            AuralIcons.SkipNext, null,
                                            Modifier.size(20.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text("Siguiente")
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            searchMode = JamSearchMode.PLAY_NOW
                                        }
                                    ) { Text("Poner canción") }
                                }
                            } else if (room?.isStation == true) {
                                Text(
                                    "Estás en directo: la radio manda y tu " +
                                        "pausa o salto se deshacen solos.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 6.dp)
                                )
                            }
                        }
                    }
                }

                // Cola.
                item(key = "queue-title") {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Cola",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.weight(1f)
                        )
                        if (state.canAddToQueue) {
                            TextButton(
                                onClick = {
                                    searchMode = JamSearchMode.ADD_QUEUE
                                }
                            ) {
                                Icon(
                                    AuralIcons.Plus, null,
                                    Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("Añadir")
                            }
                        }
                    }
                }
                if (state.playback.queue.isEmpty()) {
                    item(key = "queue-empty") {
                        Text(
                            "La cola está vacía.",
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                itemsIndexed(
                    state.playback.queue,
                    key = { index, track -> "queue-$index-${track.id}" }
                ) { index, track ->
                    JamTrackRow(
                        track = track,
                        trailing = {
                            if (state.canControl) {
                                IconButton(
                                    onClick = {
                                        if (index > 0) {
                                            val next = state.playback.queue
                                                .toMutableList()
                                            val item = next.removeAt(index)
                                            next.add(index - 1, item)
                                            controller.updateQueue(next)
                                        }
                                    }
                                ) {
                                    Icon(AuralIcons.ArrowUp, "Subir")
                                }
                                IconButton(
                                    onClick = {
                                        val queue = state.playback.queue
                                        if (index < queue.lastIndex) {
                                            val next = queue.toMutableList()
                                            val item = next.removeAt(index)
                                            next.add(index + 1, item)
                                            controller.updateQueue(next)
                                        }
                                    }
                                ) {
                                    Icon(AuralIcons.ArrowDown, "Bajar")
                                }
                                IconButton(
                                    onClick = {
                                        controller.updateQueue(
                                            state.playback.queue
                                                .filterIndexed { i, _ ->
                                                    i != index
                                                }
                                        )
                                    }
                                ) {
                                    Icon(AuralIcons.Trash, "Quitar de la cola")
                                }
                            }
                        }
                    )
                }

                // Participantes.
                item(key = "people-title") {
                    Text(
                        "En la sala (${state.participants.size})",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                itemsIndexed(
                    state.participants,
                    key = { index, person -> "person-$index-${person.id}" }
                ) { _, person ->
                    JamCard {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    person.name,
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                when {
                                    person.isHost -> JamBadge("ANFITRIÓN")
                                    person.isCohost -> JamBadge("CO-ANFITRIÓN")
                                    person.role == "admin" -> JamBadge("DJ")
                                }
                                if (person.muted) {
                                    Spacer(Modifier.width(6.dp))
                                    JamBadge("SILENCIADO")
                                }
                            }
                            val isSelf = person.id == state.selfId
                            if (!isSelf && state.isHost && !person.isHost) {
                                Row {
                                    if (person.isCohost) {
                                        TextButton(
                                            onClick = {
                                                controller.revokeCohost(
                                                    person.id
                                                )
                                            }
                                        ) { Text("Quitar co-anfitrión") }
                                    } else {
                                        TextButton(
                                            onClick = {
                                                controller.grantCohost(
                                                    person.id
                                                )
                                            }
                                        ) { Text("Hacer co-anfitrión") }
                                    }
                                    TextButton(
                                        onClick = {
                                            controller.transferHost(person.id)
                                        }
                                    ) { Text("Pasar anfitrión") }
                                }
                            }
                            if (!isSelf && state.adminAuthed &&
                                room?.isStation == true
                            ) {
                                Row {
                                    TextButton(
                                        onClick = {
                                            controller.adminModerate(
                                                if (person.muted) {
                                                    "unmute"
                                                } else {
                                                    "mute"
                                                },
                                                person.id
                                            )
                                        }
                                    ) {
                                        Text(
                                            if (person.muted) {
                                                "Quitar silencio"
                                            } else {
                                                "Silenciar"
                                            }
                                        )
                                    }
                                    TextButton(
                                        onClick = {
                                            controller.adminModerate(
                                                "kick", person.id
                                            )
                                        }
                                    ) { Text("Expulsar") }
                                }
                            }
                        }
                    }
                }

                // Admin / DJ de estación.
                if (room?.isStation == true) {
                    item(key = "admin") {
                        JamCard {
                            Text(
                                "Modo DJ (admin)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(6.dp))
                            if (!state.adminAuthed) {
                                Text(
                                    "Introduce la clave de admin para tomar " +
                                        "el control y editar la lista de " +
                                        "esta estación. La clave vive solo " +
                                        "en la memoria de esta sesión: no " +
                                        "se guarda en el teléfono.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = adminKey,
                                    onValueChange = { adminKey = it },
                                    label = { Text("Clave de admin") },
                                    singleLine = true,
                                    visualTransformation =
                                        PasswordVisualTransformation(),
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Password
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(Modifier.height(8.dp))
                                Button(
                                    enabled = adminKey.isNotBlank(),
                                    onClick = {
                                        controller.adminAuth(adminKey)
                                        adminKey = ""
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) { Text("Entrar como DJ") }
                            } else {
                                Text(
                                    if (state.stationMode == "admin") {
                                        "Estás en vivo como DJ. Al soltar, " +
                                            "vuelve el piloto automático."
                                    } else {
                                        "Piloto automático sonando. Toma el " +
                                            "control cuando quieras."
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = scheme.onSurfaceVariant
                                )
                                Spacer(Modifier.height(8.dp))
                                Row {
                                    if (state.stationMode == "admin") {
                                        OutlinedButton(
                                            onClick = {
                                                controller.adminRelease()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Soltar DJ") }
                                    } else {
                                        Button(
                                            onClick = {
                                                controller.adminTakeover()
                                            },
                                            modifier = Modifier.weight(1f)
                                        ) { Text("Tomar el control") }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    OutlinedButton(
                                        onClick = {
                                            controller
                                                .requestStationPlaylist()
                                        },
                                        modifier = Modifier.weight(1f)
                                    ) { Text("Recargar lista") }
                                }
                            }
                        }
                    }
                    // Editor de lista: SOLO tras admin_auth válido.
                    if (state.adminAuthed) {
                        item(key = "station-list-title") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Lista de la estación " +
                                        "(${state.stationList.size})",
                                    style = MaterialTheme.typography
                                        .titleLarge,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(
                                    onClick = {
                                        searchMode =
                                            JamSearchMode.STATION_ADD
                                    }
                                ) {
                                    Icon(
                                        AuralIcons.Plus, null,
                                        Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(4.dp))
                                    Text("Añadir")
                                }
                            }
                        }
                        item(key = "station-list-note") {
                            Text(
                                "Quitar o reordenar no corta la canción " +
                                    "que suena: aplica desde la siguiente. " +
                                    "Sin duplicados, tope 200 y la lista " +
                                    "no puede quedar vacía.",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant
                            )
                        }
                        itemsIndexed(
                            state.stationList,
                            key = { index, track ->
                                "station-list-$index-${track.id}"
                            }
                        ) { index, track ->
                            JamTrackRow(
                                track = track,
                                trailing = {
                                    IconButton(
                                        onClick = {
                                            if (index > 0) {
                                                val ids = state.stationList
                                                    .map { it.id }
                                                    .toMutableList()
                                                val item = ids.removeAt(index)
                                                ids.add(index - 1, item)
                                                controller
                                                    .stationPlaylistReorder(ids)
                                            }
                                        }
                                    ) {
                                        Icon(AuralIcons.ArrowUp, "Subir")
                                    }
                                    IconButton(
                                        onClick = {
                                            val list = state.stationList
                                            if (index < list.lastIndex) {
                                                val ids = list.map { it.id }
                                                    .toMutableList()
                                                val item = ids.removeAt(index)
                                                ids.add(index + 1, item)
                                                controller
                                                    .stationPlaylistReorder(ids)
                                            }
                                        }
                                    ) {
                                        Icon(AuralIcons.ArrowDown, "Bajar")
                                    }
                                    IconButton(
                                        onClick = {
                                            controller
                                                .stationPlaylistRemove(
                                                    track.id
                                                )
                                        }
                                    ) {
                                        Icon(
                                            AuralIcons.Trash,
                                            "Quitar de la lista"
                                        )
                                    }
                                }
                            )
                        }
                    }
                }

                // Chat.
                item(key = "chat-title") {
                    Text(
                        "Chat",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (state.chat.isEmpty()) {
                    item(key = "chat-empty") {
                        Text(
                            "Todavía nadie ha escrito. Rompe el hielo.",
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                itemsIndexed(
                    state.chat,
                    key = { index, message -> "chat-$index-${message.id}" }
                ) { _, message ->
                    val replyTarget = state.chat
                        .firstOrNull { it.id == message.replyTo }
                    Column(
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(scheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable { replyTo = message }
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        Text(
                            message.userName.ifBlank { "Invitado" },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary
                        )
                        if (replyTarget != null) {
                            Text(
                                "↩ ${replyTarget.userName}: ${replyTarget.text}",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            message.text,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }
        }

        // Barra de chat fija abajo cuando hay sala.
        if (state.inRoom) {
            Column(
                Modifier.fillMaxWidth()
                    .background(scheme.surface)
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            ) {
                replyTo?.let { target ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Respondiendo a ${target.userName}: ${target.text}",
                            style = MaterialTheme.typography.bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = { replyTo = null }) {
                            Icon(AuralIcons.Close, "Cancelar respuesta")
                        }
                    }
                }
                if (cooldownLeftSec > 0L) {
                    Text(
                        "Espera $cooldownLeftSec s para seguir escribiendo.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = chatText,
                        onValueChange = { chatText = it },
                        label = { Text("Escribe en el chat") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = chatText.isNotBlank() &&
                            cooldownLeftSec <= 0L,
                        onClick = {
                            controller.sendChat(chatText, replyTo?.id)
                            chatText = ""
                            replyTo = null
                        }
                    ) { Text("Enviar") }
                }
            }
        }
    }

    // Buscador online existente de Aural (añadir / poner / lista).
    searchMode?.let { mode ->
        JamSearchDialog(
            title = when (mode) {
                JamSearchMode.ADD_QUEUE -> "Añadir a la cola"
                JamSearchMode.PLAY_NOW -> "Poner una canción"
                JamSearchMode.STATION_ADD -> "Añadir a la estación"
            },
            searchTracks = searchTracks,
            onDismiss = { searchMode = null },
            onPick = { track ->
                searchMode = null
                when (mode) {
                    JamSearchMode.ADD_QUEUE -> controller.addToQueue(track)
                    JamSearchMode.PLAY_NOW -> controller.playTrackNow(track)
                    JamSearchMode.STATION_ADD ->
                        controller.stationPlaylistAdd(track)
                }
            }
        )
    }
}

@Composable
private fun JamSearchDialog(
    title: String,
    searchTracks: suspend (String) -> List<JamTrack>,
    onDismiss: () -> Unit,
    onPick: (JamTrack) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<JamTrack>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("Canción o artista") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = query.isNotBlank() && !searching,
                        onClick = {
                            searching = true
                            searched = true
                            scope.launch {
                                results = runCatching {
                                    searchTracks(query.trim())
                                }.getOrDefault(emptyList())
                                searching = false
                            }
                        }
                    ) {
                        Icon(AuralIcons.Search, null, Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(10.dp))
                if (searching) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Buscando en línea…")
                    }
                } else if (searched && results.isEmpty()) {
                    Text(
                        "Sin resultados. Prueba con otro nombre o " +
                            "revisa tu conexión.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        results,
                        key = { index, track -> "search-$index-${track.id}" }
                    ) { _, track ->
                        JamTrackRow(
                            track = track,
                            onClick = { onPick(track) }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cerrar") }
        }
    )
}

@Composable
private fun JamCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.45f))
            .border(
                width = 1.dp,
                color = scheme.outline.copy(alpha = 0.35f),
                shape = RoundedCornerShape(20.dp)
            )
            .padding(16.dp)
    ) {
        content()
    }
}

@Composable
private fun JamBadge(text: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(scheme.primaryContainer)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onPrimaryContainer
        )
    }
}

@Composable
private fun JamChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.clip(RoundedCornerShape(14.dp))
            .background(
                if (selected) scheme.primaryContainer
                else scheme.surfaceVariant.copy(alpha = 0.5f)
            )
            .border(
                width = 1.dp,
                color = if (selected) {
                    scheme.primary
                } else {
                    scheme.outline.copy(alpha = 0.4f)
                },
                shape = RoundedCornerShape(14.dp)
            )
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
            color = if (selected) {
                scheme.onPrimaryContainer
            } else {
                scheme.onSurfaceVariant
            }
        )
    }
}

@Composable
private fun JamTrackRow(
    track: JamTrack,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceVariant.copy(alpha = 0.4f))
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            bitmap = rememberUrlImage(track.coverUrl),
            modifier = Modifier.size(48.dp),
            cornerRadius = 10.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title.ifBlank { "Sin título" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append(track.artist)
                    if (track.durationMs > 0L) {
                        if (isNotEmpty()) append(" · ")
                        append(formatJamTime(track.durationMs))
                    }
                    track.suggestedBy?.let {
                        if (isNotEmpty()) append(" · ")
                        append("por $it")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        trailing()
    }
}

/** Extrae el código de un enlace aural://jam?code=XXXX pegado. */
fun extractJamCode(input: String): String {
    val trimmed = input.trim()
    val marker = "code="
    val index = trimmed.indexOf(marker, ignoreCase = true)
    if (index >= 0) {
        return trimmed.substring(index + marker.length)
            .substringBefore('&')
            .substringBefore('#')
            .trim()
            .uppercase()
    }
    val joinIndex = trimmed.indexOf("/join/", ignoreCase = true)
    if (joinIndex >= 0) {
        return trimmed.substring(joinIndex + 6)
            .substringBefore('/')
            .substringBefore('?')
            .substringBefore('#')
            .trim()
            .uppercase()
    }
    return trimmed.uppercase()
}

private fun formatJamTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val minutes = totalSec / 60L
    val seconds = totalSec % 60L
    return "$minutes:${seconds.toString().padStart(2, '0')}"
}
