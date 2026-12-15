// Pantalla Radio Aural + salas Jam, compartida Android/PC.
// Estructura: cabecera con mesh, tarjetas grandes de estación
// siempre abierta, crear/unirse en una sola tarjeta con selector,
// y dentro de la sala: ahora suena fijo arriba, participantes en
// fila y pestañas Cola | Chat | Gente | DJ. Identidad Aural,
// código propio; la idea de estructura se estudió de LastWave
// (GPL-3.0) sin copiar código, textos ni assets.
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private enum class JamSearchMode { ADD_QUEUE, PLAY_NOW, STATION_ADD }

private enum class JamRoomTab(val label: String) {
    QUEUE("Cola"), CHAT("Chat"), PEOPLE("Gente"), DJ("DJ"),
    DIAGNOSTIC("Diagnóstico")
}

/** Teal propio del directo Jam (icono del header y EN VIVO). */
private val JamTeal = Color(0xFF2ED3B7)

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

    var name by remember(initialName) {
        mutableStateOf(initialName.ifBlank { "" })
    }
    var joinCode by remember { mutableStateOf("") }
    var roomName by remember { mutableStateOf("") }
    var createMode by remember { mutableStateOf("collaborative") }
    var lobbyJoin by remember { mutableStateOf(false) }
    var roomTab by remember { mutableStateOf(JamRoomTab.QUEUE) }
    var chatText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<JamChatMessage?>(null) }
    var adminKey by remember { mutableStateOf("") }
    var searchMode by remember { mutableStateOf<JamSearchMode?>(null) }
    var nowMs by remember { mutableStateOf(SystemDates.nowEpochMillis()) }

    LaunchedEffect(Unit) {
        controller.refreshStations()
        var tickSec = 0
        while (true) {
            delay(1000L)
            nowMs = SystemDates.nowEpochMillis()
            tickSec++
            // Estaciones al día mientras se ven: oyentes y lo
            // que suena no quedan viejos en las tarjetas.
            if (tickSec % 20 == 0 && showStations &&
                !controller.state.value.inRoom
            ) {
                controller.refreshStations()
            }
        }
    }
    LaunchedEffect(pendingJoinCode) {
        val code = pendingJoinCode ?: return@LaunchedEffect
        joinCode = code
        lobbyJoin = true
        onConsumePendingJoin()
        if (name.isNotBlank() && radioJamConfigured()) {
            onNameConfirmed(name.trim())
            controller.joinRoom(code, name)
        }
    }
    // Al entrar a una sala se empieza por la cola; al salir, el
    // selector vuelve a crear.
    LaunchedEffect(state.room?.code) {
        if (state.inRoom) roomTab = JamRoomTab.QUEUE
    }

    val configured = radioJamConfigured()
    val cooldownLeftSec =
        ((state.cooldownUntilMs - nowMs) / 1000L).coerceAtLeast(0L)
    val room = state.room

    // Surface raíz: sin ella, los textos sin color explícito
    // heredan el negro por defecto y en tema oscuro los títulos
    // salían oscuros sobre fondo oscuro, casi ilegibles. Con
    // contentColor del tema, todo texto toma el contraste
    // automático claro/oscuro.
    Surface(
        color = scheme.background,
        contentColor = scheme.onBackground,
        modifier = Modifier.fillMaxSize()
    ) {
    Column(Modifier.fillMaxSize().background(scheme.background)) {
        // Dos vistas distintas (bloque 6): Radio ≠ Jam. El
        // estado compartido vive aquí y baja por parámetros.
        val expectedMs = if (nowMs > 0L) {
            controller.currentExpectedPositionMs()
        } else {
            0L
        }
        when {
            room?.isStation == true -> JamRadioView(
                state = state,
                controller = controller,
                configured = configured,
                playbackSupported = playbackSupported,
                expectedMs = expectedMs,
                roomTab = roomTab,
                onRoomTab = { roomTab = it },
                chatText = chatText,
                onChatTextChange = { chatText = it },
                replyTo = replyTo,
                onReplyTo = { replyTo = it },
                cooldownLeftSec = cooldownLeftSec,
                adminKey = adminKey,
                onAdminKeyChange = { adminKey = it },
                onSearchMode = { searchMode = it },
                onBack = onBack
            )
            room != null -> JamRoomView(
                state = state,
                controller = controller,
                configured = configured,
                playbackSupported = playbackSupported,
                expectedMs = expectedMs,
                roomTab = roomTab,
                onRoomTab = { roomTab = it },
                chatText = chatText,
                onChatTextChange = { chatText = it },
                replyTo = replyTo,
                onReplyTo = { replyTo = it },
                cooldownLeftSec = cooldownLeftSec,
                onSearchMode = { searchMode = it },
                onShareInvite = onShareInvite,
                onCopy = onCopy,
                onBack = onBack
            )
            else -> {
                JamHeader(
                    title = if (showStations) {
                        "Radio Aural"
                    } else {
                        "Salas Jam"
                    },
                    subtitle = if (showStations) {
                        "Escucha lo mismo, al mismo tiempo"
                    } else {
                        "Crea una sala o únete con un código"
                    },
                    live = false,
                    onBack = onBack,
                    onLeave = null
                )
                LazyColumn(
                    state = rememberLazyListState(),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp, vertical = 12.dp
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(12.dp)
                ) {
                    jamStatusItems(
                        state, scheme, configured,
                        playbackSupported, controller
                    )
                    jamLobbyItems(
                        state = state,
                        scheme = scheme,
                        configured = configured,
                        showStations = showStations,
                        name = name,
                        onNameChange = { name = it },
                        joinCode = joinCode,
                        onJoinCodeChange = { joinCode = it },
                        roomName = roomName,
                        onRoomNameChange = { roomName = it },
                        createMode = createMode,
                        onCreateModeChange = { createMode = it },
                        lobbyJoin = lobbyJoin,
                        onLobbyJoinChange = { lobbyJoin = it },
                        controller = controller,
                        onNameConfirmed = onNameConfirmed
                    )
                }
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

/**
 * Vista Radio (estación en directo): cabecera EN VIVO con
 * puntito teal, piloto automático o DJ en vivo, cola de solo
 * lectura «Siguiente en la radio» y pestaña DJ. El oyente no
 * manda: sin salto ni añadir (solo el DJ admin conserva
 * pausa/salto difundidos), pero sí pausa en su teléfono y
 * vuelve al directo al reanudar (bloque 7).
 * Comparte reproductor, pestañas y cuerpos con la vista Jam;
 * el estado (roomTab, replyTo, diálogos) vive en la pantalla
 * madre y entra por parámetros, así no se pierde al cambiar
 * de estación o sala.
 */
@Composable
private fun ColumnScope.JamRadioView(
    state: RadioJamState,
    controller: RadioJamController,
    configured: Boolean,
    playbackSupported: Boolean,
    expectedMs: Long,
    roomTab: JamRoomTab,
    onRoomTab: (JamRoomTab) -> Unit,
    chatText: String,
    onChatTextChange: (String) -> Unit,
    replyTo: JamChatMessage?,
    onReplyTo: (JamChatMessage?) -> Unit,
    cooldownLeftSec: Long,
    adminKey: String,
    onAdminKeyChange: (String) -> Unit,
    onSearchMode: (JamSearchMode) -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val room = state.room ?: return
    JamHeader(
        title = (room.name.ifBlank { room.code }).uppercase(),
        subtitle = if (state.stationMode == "admin") {
            "DJ en vivo · ${state.participants.size} oyendo"
        } else {
            "Piloto automático · " +
                "${state.participants.size} oyendo"
        },
        live = true,
        onBack = onBack,
        onLeave = { controller.leaveRoom() }
    )
    // Reproductor fijo arriba: solo la lista hace scroll.
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        JamNowPlaying(
            state = state,
            expectedMs = expectedMs,
            stationView = true,
            playbackSupported = playbackSupported,
            onPauseLocally = { controller.pauseLocally() },
            onResumeLive = { controller.resumeLive() },
            onPlayPause = {
                controller.hostPlayPause(
                    !state.playback.isPlaying
                )
            },
            onSkipNext = { controller.hostSkipNext() },
            onPlayNow = {
                onSearchMode(JamSearchMode.PLAY_NOW)
            },
            onPlayQueue = { controller.playQueueNow() },
            onAddSong = {
                onSearchMode(JamSearchMode.ADD_QUEUE)
            },
            onSeek = { controller.hostSeek(it) }
        )
    }
    JamRoomTabsBar(
        state = state,
        tabs = listOf(
            JamRoomTab.QUEUE, JamRoomTab.CHAT,
            JamRoomTab.PEOPLE, JamRoomTab.DJ,
            JamRoomTab.DIAGNOSTIC
        ),
        roomTab = roomTab,
        onRoomTab = onRoomTab
    )
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        jamStatusItems(
            state, scheme, configured,
            playbackSupported, controller
        )
        when (roomTab) {
            JamRoomTab.QUEUE -> jamQueueTab(
                state, scheme, controller,
                stationView = true,
                onSearchMode = onSearchMode
            )
            JamRoomTab.CHAT -> jamChatTab(
                state, scheme
            ) { onReplyTo(it) }
            JamRoomTab.PEOPLE -> jamPeopleTab(
                state, scheme, controller
            )
            JamRoomTab.DJ -> jamDjTab(
                state, scheme, controller, adminKey,
                onAdminKeyChange, onSearchMode
            )
            JamRoomTab.DIAGNOSTIC -> jamDiagnosticTab(
                state, scheme
            )
        }
    }
    if (roomTab == JamRoomTab.CHAT) {
        JamChatComposer(
            chatText = chatText,
            onChatTextChange = onChatTextChange,
            replyTo = replyTo,
            onReplyTo = onReplyTo,
            cooldownLeftSec = cooldownLeftSec,
            onSend = {
                controller.sendChat(chatText, replyTo?.id)
                onChatTextChange("")
                onReplyTo(null)
            }
        )
    }
}

/**
 * Vista Jam (sala privada): nombre y código visibles para
 * invitar, modo colaborativa / solo anfitrión claro, y
 * controles según rol (canControl/canAddToQueue del estado:
 * anfitrión y co-anfitrión mandan; en colaborativa todos
 * añaden; oyente en solo-anfitrión sin controles de mandar).
 * Sin pestaña DJ.
 */
@Composable
private fun ColumnScope.JamRoomView(
    state: RadioJamState,
    controller: RadioJamController,
    configured: Boolean,
    playbackSupported: Boolean,
    expectedMs: Long,
    roomTab: JamRoomTab,
    onRoomTab: (JamRoomTab) -> Unit,
    chatText: String,
    onChatTextChange: (String) -> Unit,
    replyTo: JamChatMessage?,
    onReplyTo: (JamChatMessage?) -> Unit,
    cooldownLeftSec: Long,
    onSearchMode: (JamSearchMode) -> Unit,
    onShareInvite: (String) -> Unit,
    onCopy: (String) -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val room = state.room ?: return
    JamHeader(
        title = room.name.ifBlank { room.code },
        subtitle = "Código ${room.code} · " +
            if (room.isCollaborative) {
                "colaborativa"
            } else {
                "solo anfitrión"
            } + " · ${state.participants.size} en la sala",
        live = false,
        onBack = onBack,
        onLeave = { controller.leaveRoom() }
    )
    // Reproductor fijo arriba: solo la lista hace scroll.
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        JamNowPlaying(
            state = state,
            expectedMs = expectedMs,
            stationView = false,
            playbackSupported = playbackSupported,
            onPauseLocally = { controller.pauseLocally() },
            onResumeLive = { controller.resumeLive() },
            onPlayPause = {
                controller.hostPlayPause(
                    !state.playback.isPlaying
                )
            },
            onSkipNext = { controller.hostSkipNext() },
            onPlayNow = {
                onSearchMode(JamSearchMode.PLAY_NOW)
            },
            onPlayQueue = { controller.playQueueNow() },
            onAddSong = {
                onSearchMode(JamSearchMode.ADD_QUEUE)
            },
            onSeek = { controller.hostSeek(it) }
        )
    }
    JamRoomTabsBar(
        state = state,
        tabs = listOf(
            JamRoomTab.QUEUE, JamRoomTab.CHAT,
            JamRoomTab.PEOPLE,
            JamRoomTab.DIAGNOSTIC
        ),
        roomTab = roomTab,
        onRoomTab = onRoomTab
    )
    LazyColumn(
        state = rememberLazyListState(),
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        jamStatusItems(
            state, scheme, configured,
            playbackSupported, controller
        )
            item(key = "invite") {
                JamInviteCard(
                    state = state,
                    room = room,
                    controller = controller,
                    onShareInvite = onShareInvite,
                    onCopy = onCopy
                )
            }
        when (roomTab) {
            JamRoomTab.QUEUE -> jamQueueTab(
                state, scheme, controller,
                stationView = false,
                onSearchMode = onSearchMode
            )
            JamRoomTab.CHAT -> jamChatTab(
                state, scheme
            ) { onReplyTo(it) }
            JamRoomTab.PEOPLE -> jamPeopleTab(
                state, scheme, controller
            )
                // Sin pestaña DJ en salas Jam.
                JamRoomTab.DJ -> Unit
            JamRoomTab.DIAGNOSTIC -> jamDiagnosticTab(
                state, scheme
            )
        }
    }
    if (roomTab == JamRoomTab.CHAT) {
        JamChatComposer(
            chatText = chatText,
            onChatTextChange = onChatTextChange,
            replyTo = replyTo,
            onReplyTo = onReplyTo,
            cooldownLeftSec = cooldownLeftSec,
            onSend = {
                controller.sendChat(chatText, replyTo?.id)
                onChatTextChange("")
                onReplyTo(null)
            }
        )
    }
}

/** Chips de personas + chips de pestañas, fijos bajo el reproductor. */
@Composable
private fun JamRoomTabsBar(
    state: RadioJamState,
    tabs: List<JamRoomTab>,
    roomTab: JamRoomTab,
    onRoomTab: (JamRoomTab) -> Unit
) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp)
    ) {
        if (state.participants.isNotEmpty()) {
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.participants.forEach { person ->
                    JamPersonChip(
                        person = person,
                        isSelf = person.id == state.selfId
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        Row(
            Modifier.fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            tabs.forEach { tab ->
                JamChoice(
                    label = when (tab) {
                        JamRoomTab.QUEUE ->
                            "Cola (${state.playback.queue.size})"
                        JamRoomTab.CHAT ->
                            "Chat (${state.chat.size})"
                        JamRoomTab.PEOPLE ->
                            "Gente (${state.participants.size})"
                        JamRoomTab.DJ -> "DJ"
                        JamRoomTab.DIAGNOSTIC -> "Diagnóstico"
                    },
                    selected = roomTab == tab
                ) { onRoomTab(tab) }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

/** Invitación y modo de la sala, solo vista Jam. */
@Composable
private fun JamInviteCard(
    state: RadioJamState,
    room: JamRoom,
    controller: RadioJamController,
    onShareInvite: (String) -> Unit,
    onCopy: (String) -> Unit
) {
    JamCard {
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
                    controller.changeRoomMode(
                        "host_only"
                    )
                }
            }
        }
}
}

/**
 * Cita con barra teal a la izquierda: nombre del citado en
 * negrita y su texto hasta 2 líneas. Mismo bloque dentro de
 * la burbuja y en el compositor.
 */
@Composable
private fun JamQuoteBlock(
    name: String,
    text: String,
    textColor: Color,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.height(IntrinsicSize.Min)
    ) {
        Box(
            Modifier.width(3.dp).fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(JamTeal)
        )
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                name,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.75f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/** Barra de chat fija abajo, solo en la pestaña Chat. */
@Composable
private fun JamChatComposer(
    chatText: String,
    onChatTextChange: (String) -> Unit,
    replyTo: JamChatMessage?,
    onReplyTo: (JamChatMessage?) -> Unit,
    cooldownLeftSec: Long,
    onSend: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .background(scheme.surface)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        replyTo?.let { target ->
            Row(
                Modifier.fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(scheme.surfaceContainerLow)
                    .padding(
                        start = 12.dp, end = 4.dp,
                        top = 8.dp, bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                JamQuoteBlock(
                    name = target.userName.ifBlank { "Invitado" },
                    text = target.text,
                    textColor = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = { onReplyTo(null) }) {
                    Icon(
                        AuralIcons.Close, "Cancelar respuesta",
                        tint = scheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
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
                onValueChange = onChatTextChange,
                label = { Text("Escribe en el chat") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            // Sin icono Send verificable en la copia: texto
            // «Enviar» con cuerpo cómodo (52 dp de alto).
            Button(
                enabled = chatText.isNotBlank() &&
                    cooldownLeftSec <= 0L,
                onClick = onSend,
                modifier = Modifier.heightIn(min = 52.dp),
                contentPadding = PaddingValues(
                    horizontal = 20.dp, vertical = 12.dp
                )
            ) {
                Text(
                    "Enviar",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

/**
 * Pausa local del oyente (bloque 7), misma en Radio y en
 * Jam: quien no manda pausa solo en su teléfono y al
 * reanudar vuelve al directo. En pausa, chip visible
 * «Pausado en tu teléfono» con borde teal del directo y
 * botón «Volver al directo» con cuerpo (52 dp, como el
 * resto de botones principales). Quien manda no lo ve: su
 * pausa se difunde con los controles de siempre. En PC sin
 * audio tampoco se pinta, para no prometer una pausa que
 * no suena ni calla nada.
 */
@Composable
private fun JamLocalPauseSlot(
    state: RadioJamState,
    playbackSupported: Boolean,
    onPauseLocally: () -> Unit,
    onResumeLive: () -> Unit
) {
    if (!playbackSupported || !state.canPauseLocally) return
    val scheme = MaterialTheme.colorScheme
    if (state.localPaused) {
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.clip(RoundedCornerShape(999.dp))
                .background(scheme.surfaceContainerLow)
                .border(
                    width = 1.dp,
                    color = JamTeal,
                    shape = RoundedCornerShape(999.dp)
                )
                .padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                AuralIcons.Pause,
                contentDescription = null,
                tint = JamTeal,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Pausado en tu teléfono",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
        }
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = onResumeLive,
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp),
            contentPadding = PaddingValues(
                horizontal = 20.dp, vertical = 12.dp
            )
        ) {
            Icon(
                AuralIcons.Play,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Volver al directo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    } else if (state.playback.isPlaying &&
        state.playback.track != null
    ) {
        Spacer(Modifier.height(10.dp))
        OutlinedButton(
            onClick = onPauseLocally,
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp),
            contentPadding = PaddingValues(
                horizontal = 20.dp, vertical = 12.dp
            )
        ) {
            Icon(
                AuralIcons.Pause,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "Pausar en tu teléfono",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Avisos comunes (sin servidor, PC, notice, conexión). */
private fun LazyListScope.jamStatusItems(
    state: RadioJamState,
    scheme: ColorScheme,
    configured: Boolean,
    playbackSupported: Boolean,
    controller: RadioJamController
) {
    if (!configured) {
        item(key = "unconfigured") {
            JamCard {
                Text(
                    "Servidor no configurado todavía",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "La Radio Aural aún no tiene servidor en " +
                        "esta versión. Tu música local y en " +
                        "línea sigue funcionando normal.",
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
                    "En la PC puedes entrar, ver la sala y " +
                        "chatear, pero la reproducción en " +
                        "línea de la radio aún no suena aquí: " +
                        "eso hoy es del teléfono.",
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
                        color = scheme.onSurface,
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
                    if (state.connection ==
                        JamConnection.RECONNECTING
                    ) {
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
}

/** Lobby: nombre, estaciones (PC) y crear/unirse. */
private fun LazyListScope.jamLobbyItems(
    state: RadioJamState,
    scheme: ColorScheme,
    configured: Boolean,
    showStations: Boolean,
    name: String,
    onNameChange: (String) -> Unit,
    joinCode: String,
    onJoinCodeChange: (String) -> Unit,
    roomName: String,
    onRoomNameChange: (String) -> Unit,
    createMode: String,
    onCreateModeChange: (String) -> Unit,
    lobbyJoin: Boolean,
    onLobbyJoinChange: (Boolean) -> Unit,
    controller: RadioJamController,
    onNameConfirmed: (String) -> Unit
) {
    // Nombre visible: el del perfil, editable al entrar.
    item(key = "name") {
        JamCard {
            Text(
                "Tu nombre en la sala",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(
                value = name,
                onValueChange = { onNameChange(it) },
                label = { Text("Nombre") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                "Sale de tu perfil de Aural; si lo " +
                    "cambias aquí, se guarda como tu nombre.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
        }
    }

    // Estaciones siempre abiertas (en Android viven
    // fijas en Emisoras; aquí solo en PC).
    if (showStations) {
        item(key = "stations-title") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Siempre abiertas",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (state.loadingStations) {
                    CircularProgressIndicator(
                        Modifier.size(18.dp)
                    )
                } else if (configured) {
                    TextButton(
                        onClick = {
                            controller.refreshStations()
                        }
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
            !state.loadingStations &&
            state.stationsError == null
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
            key = { index, station ->
                "station-${station.code}-$index"
            }
        ) { _, station ->
            JamStationCard(
                station = station,
                enabled = configured,
                onJoin = {
                    onNameConfirmed(
                        name.trim().ifBlank { "Invitado" }
                    )
                    controller.joinRoom(station.code, name)
                }
            )
        }
    }

    // Crear o unirse: una tarjeta, selector arriba.
    item(key = "lobby") {
        JamCard {
            Row {
                JamChoice(
                    label = "Crear sala",
                    selected = !lobbyJoin,
                    modifier = Modifier.weight(1f)
                ) { onLobbyJoinChange(false) }
                Spacer(Modifier.width(8.dp))
                JamChoice(
                    label = "Tengo un código",
                    selected = lobbyJoin,
                    modifier = Modifier.weight(1f)
                ) { onLobbyJoinChange(true) }
            }
            Spacer(Modifier.height(12.dp))
            if (!lobbyJoin) {
                OutlinedTextField(
                    value = roomName,
                    onValueChange = { onRoomNameChange(it) },
                    label = { Text("Nombre de la sala") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    JamChoice(
                        label = "Colaborativa",
                        selected =
                            createMode == "collaborative",
                        modifier = Modifier.weight(1f)
                    ) { onCreateModeChange("collaborative") }
                    Spacer(Modifier.width(8.dp))
                    JamChoice(
                        label = "Solo anfitrión",
                        selected = createMode == "host_only",
                        modifier = Modifier.weight(1f)
                    ) { onCreateModeChange("host_only") }
                }
                Text(
                    if (createMode == "collaborative") {
                        "Todos pueden añadir canciones " +
                            "a la cola."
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
                        controller.createRoom(
                            roomName, createMode, name
                        )
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Crear sala") }
            } else {
                OutlinedTextField(
                    value = joinCode,
                    onValueChange = { onJoinCodeChange(it) },
                    label = {
                        Text("Código o enlace de invitación")
                    },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = configured &&
                        joinCode.isNotBlank(),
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
    }
}

/**
 * Cola compartida: en Radio es «Siguiente en la radio» y de
 * solo lectura para todos (el DJ edita la lista en su
 * pestaña); en Jam se añade/gestiona según modo y rol.
 */
private fun LazyListScope.jamQueueTab(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController,
    stationView: Boolean,
    onSearchMode: (JamSearchMode) -> Unit
) {
    val room = state.room
    item(key = "queue-head") {
        Row(
            verticalAlignment =
                Alignment.CenterVertically
        ) {
            Text(
                if (stationView) {
                    "Siguiente en la radio"
                } else {
                    "Siguiente en la cola"
                },
                style = MaterialTheme.typography
                    .titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (!stationView && state.canAddToQueue) {
                TextButton(
                    onClick = {
                        onSearchMode(JamSearchMode.ADD_QUEUE)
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
            Column {
                Text(
                    if (room?.isStation == true) {
                        "El piloto automático " +
                            "sigue con la lista " +
                            "de la estación."
                    } else if (
                        !stationView && state.canAddToQueue
                    ) {
                        "La cola está vacía. " +
                            "Añade la primera " +
                            "canción y " +
                            "reprodúcela con el " +
                            "botón de arriba."
                    } else {
                        "La cola está vacía. " +
                            "El anfitrión añade " +
                            "las canciones."
                    },
                    color = scheme.onSurfaceVariant
                )
                if (!stationView &&
                    state.canAddToQueue
                ) {
                    Spacer(
                        Modifier.height(8.dp)
                    )
                    Button(
                        onClick = {
                            onSearchMode(JamSearchMode.ADD_QUEUE)
                        }
                    ) {
                        Icon(
                            AuralIcons.Plus, null,
                            Modifier.size(18.dp)
                        )
                        Spacer(
                            Modifier.width(4.dp)
                        )
                        Text(
                            "Añadir la primera " +
                                "canción"
                        )
                    }
                }
            }
        }
    }
    itemsIndexed(
        state.playback.queue,
        key = { index, track ->
            "queue-$index-${track.id}"
        }
    ) { index, track ->
        JamTrackRow(
            track = track,
            index = index,
            trailing = {
                if (!stationView && state.canControl) {
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val next = state
                                    .playback.queue
                                    .toMutableList()
                                val item =
                                    next.removeAt(index)
                                next.add(index - 1, item)
                                controller
                                    .updateQueue(next)
                            }
                        }
                    ) {
                        Icon(
                            AuralIcons.ArrowUp, "Subir"
                        )
                    }
                    IconButton(
                        onClick = {
                            val queue =
                                state.playback.queue
                            if (index <
                                queue.lastIndex
                            ) {
                                val next = queue
                                    .toMutableList()
                                val item =
                                    next.removeAt(index)
                                next.add(index + 1, item)
                                controller
                                    .updateQueue(next)
                            }
                        }
                    ) {
                        Icon(
                            AuralIcons.ArrowDown,
                            "Bajar"
                        )
                    }
                    JamIconButton(
                        onClick = {
                            controller.updateQueue(
                                state.playback.queue
                                    .filterIndexed {
                                            i, _ ->
                                        i != index
                                    }
                            )
                        }
                    ) {
                        Icon(
                            AuralIcons.Trash,
                            "Quitar de la cola",
                            tint = scheme.onSurface,
                            modifier =
                                Modifier.size(22.dp)
                        )
                    }
                }
            }
        )
    }
}

/** Chat con avatar, agrupado, cita teal y chip Responder. */
private fun LazyListScope.jamChatTab(
    state: RadioJamState,
    scheme: ColorScheme,
    onReplyTo: (JamChatMessage) -> Unit
) {
    if (state.chat.isEmpty()) {
        item(key = "chat-empty") {
            Column(
                Modifier.fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    AuralIcons.MusicNote, null,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(40.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "Todavía nadie ha escrito. Rompe el hielo.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
}
    itemsIndexed(
        state.chat,
        key = { index, message ->
            "chat-$index-${message.id}"
        }
    ) { index, message ->
        val replyTarget = state.chat
            .firstOrNull { it.id == message.replyTo }
        val mine = message.userId == state.selfId &&
            state.selfId != null
        // Agrupado: mensajes seguidos de la misma
        // persona no repiten nombre ni avatar; se
        // deja el hueco del avatar para alinear.
        val previous = state.chat.getOrNull(index - 1)
        val grouped = previous != null && (
            (message.userId.isNotBlank() &&
                previous.userId == message.userId) ||
                (message.userId.isBlank() &&
                    previous.userName == message.userName)
            )
        val displayName =
            message.userName.ifBlank { "Invitado" }
        Row(
            Modifier.fillMaxWidth().padding(
                top = if (grouped || index == 0) 0.dp else 8.dp
            ),
            verticalAlignment = Alignment.Bottom
        ) {
            if (!mine) {
                if (grouped) {
                    Spacer(Modifier.width(36.dp))
                } else {
                    JamAvatar(displayName)
                }
                Spacer(Modifier.width(8.dp))
            }
            Column(
                Modifier.weight(1f),
                horizontalAlignment = if (mine) {
                    Alignment.End
                } else {
                    Alignment.Start
                }
            ) {
                if (!grouped) {
                    Text(
                        displayName,
                        style = MaterialTheme.typography
                            .labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (mine) {
                            scheme.onSurface
                        } else {
                            scheme.primary
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(
                            horizontal = 4.dp, vertical = 2.dp
                        )
                    )
                }
                Column(
                    Modifier.clip(RoundedCornerShape(16.dp))
                        .background(
                            if (mine) {
                                scheme.primaryContainer
                            } else {
                                scheme.surfaceContainerLow
                            }
                        )
                        .clickable { onReplyTo(message) }
                        .padding(
                            horizontal = 12.dp, vertical = 8.dp
                        )
                ) {
                    if (replyTarget != null) {
                        JamQuoteBlock(
                            name = replyTarget.userName
                                .ifBlank { "Invitado" },
                            text = replyTarget.text,
                            textColor = if (mine) {
                                scheme.onPrimaryContainer
                            } else {
                                scheme.onSurface
                            }
                        )
                        Spacer(Modifier.height(6.dp))
                    }
                    Text(
                        message.text,
                        style = MaterialTheme.typography
                            .bodyMedium,
                        color = if (mine) {
                            scheme.onPrimaryContainer
                        } else {
                            scheme.onSurface
                        }
                    )
                }
                if (!mine) {
                    Spacer(Modifier.height(4.dp))
                    // Sin icono de respuesta verificable
                    // en la copia: chip de texto visible,
                    // además del toque en la burbuja.
                    Box(
                        Modifier.clip(RoundedCornerShape(999.dp))
                            .background(scheme.surfaceContainerLow)
                            .border(
                                width = 1.dp,
                                color = scheme.outlineVariant,
                                shape = RoundedCornerShape(999.dp)
                            )
                            .clickable { onReplyTo(message) }
                            .padding(
                                horizontal = 12.dp, vertical = 6.dp
                            )
                    ) {
                        Text(
                            "Responder",
                            style = MaterialTheme.typography
                                .labelMedium,
                            color = scheme.onSurface
                        )
                    }
                }
            }
            if (mine) {
                Spacer(Modifier.width(8.dp))
                if (grouped) {
                    Spacer(Modifier.width(36.dp))
                } else {
                    JamAvatar(displayName)
                }
            }
        }
    }
}

private fun LazyListScope.jamPeopleTab(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController
) {
    itemsIndexed(
        state.participants,
        key = { index, person ->
            "person-$index-${person.id}"
        }
    ) { _, person ->
        JamCard {
            Column {
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    JamAvatar(person.name)
                    Spacer(Modifier.width(10.dp))
                    Text(
                        person.name,
                        style = MaterialTheme.typography
                            .bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    when {
                        person.isHost ->
                            JamBadge("ANFITRIÓN")
                        person.isCohost ->
                            JamBadge("CO-ANFITRIÓN")
                        person.role == "admin" ->
                            JamBadge("DJ")
                    }
                    if (person.muted) {
                        Spacer(Modifier.width(6.dp))
                        JamBadge("SILENCIADO")
                    }
                }
                val isSelf =
                    person.id == state.selfId
                if (!isSelf && state.isHost &&
                    !person.isHost
                ) {
                    Row {
                        if (person.isCohost) {
                            TextButton(
                                onClick = {
                                    controller
                                        .revokeCohost(
                                            person.id
                                        )
                                }
                            ) {
                                Text(
                                    "Quitar " +
                                        "co-anfitrión"
                                )
                            }
                        } else {
                            TextButton(
                                onClick = {
                                    controller
                                        .grantCohost(
                                            person.id
                                        )
                                }
                            ) {
                                Text(
                                    "Hacer " +
                                        "co-anfitrión"
                                )
                            }
                        }
                        TextButton(
                            onClick = {
                                controller
                                    .transferHost(
                                        person.id
                                    )
                            }
                        ) { Text("Pasar anfitrión") }
                    }
                }
                if (!isSelf && state.adminAuthed &&
                    state.room?.isStation == true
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
                                controller
                                    .adminModerate(
                                        "kick", person.id
                                    )
                            }
                        ) { Text("Expulsar") }
                    }
                }
            }
        }
}
}

/** Pestaña DJ: solo existe en la vista Radio. */
private fun LazyListScope.jamDjTab(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController,
    adminKey: String,
    onAdminKeyChange: (String) -> Unit,
    onSearchMode: (JamSearchMode) -> Unit
) {
    item(key = "admin") {
        JamCard {
            Text(
                "Modo DJ (admin)",
                style = MaterialTheme.typography
                    .titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            if (!state.adminAuthed) {
                Text(
                    "Introduce la clave de admin " +
                        "para tomar el control y " +
                        "editar la lista de esta " +
                        "estación. La clave vive " +
                        "solo en la memoria de esta " +
                        "sesión: no se guarda en " +
                        "el teléfono.",
                    style = MaterialTheme.typography
                        .bodySmall,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = adminKey,
                    onValueChange = { onAdminKeyChange(it) },
                    label = { Text("Clave de admin") },
                    singleLine = true,
                    visualTransformation =
                        PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType =
                            KeyboardType.Password
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(8.dp))
                Button(
                    enabled = adminKey.isNotBlank(),
                    onClick = {
                        controller.adminAuth(adminKey)
                        onAdminKeyChange("")
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text("Entrar como DJ") }
            } else {
                Text(
                    if (state.stationMode == "admin") {
                        "Estás en vivo como DJ. Al " +
                            "soltar, vuelve el " +
                            "piloto automático."
                    } else {
                        "Piloto automático sonando. " +
                            "Toma el control cuando " +
                            "quieras."
                    },
                    style = MaterialTheme.typography
                        .bodySmall,
                    color = scheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Row {
                    if (state.stationMode == "admin") {
                        OutlinedButton(
                            onClick = {
                                controller.adminRelease()
                            },
                            modifier =
                                Modifier.weight(1f)
                        ) { Text("Soltar DJ") }
                    } else {
                        Button(
                            onClick = {
                                controller
                                    .adminTakeover()
                            },
                            modifier =
                                Modifier.weight(1f)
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
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    "Lista de la estación " +
                        "(${state.stationList.size})",
                    style = MaterialTheme.typography
                        .titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                TextButton(
                    onClick = {
                        onSearchMode(JamSearchMode.STATION_ADD)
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
                "Quitar o reordenar no corta la " +
                    "canción que suena: aplica " +
                    "desde la siguiente. Sin " +
                    "duplicados, tope 200 y la " +
                    "lista no puede quedar vacía.",
                style = MaterialTheme.typography
                    .bodySmall,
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
                index = index,
                trailing = {
                    IconButton(
                        onClick = {
                            if (index > 0) {
                                val ids = state
                                    .stationList
                                    .map { it.id }
                                    .toMutableList()
                                val item =
                                    ids.removeAt(index)
                                ids.add(index - 1, item)
                                controller
                                    .stationPlaylistReorder(
                                        ids
                                    )
                            }
                        }
                    ) {
                        Icon(
                            AuralIcons.ArrowUp, "Subir"
                        )
                    }
                    IconButton(
                        onClick = {
                            val list = state.stationList
                            if (index < list.lastIndex) {
                                val ids = list
                                    .map { it.id }
                                    .toMutableList()
                                val item =
                                    ids.removeAt(index)
                                ids.add(index + 1, item)
                                controller
                                    .stationPlaylistReorder(
                                        ids
                                    )
                            }
                        }
                    ) {
                        Icon(
                            AuralIcons.ArrowDown,
                            "Bajar"
                        )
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

private fun LazyListScope.jamDiagnosticTab(
    state: RadioJamState,
    scheme: ColorScheme
) {
    item(key = "diagnostic") {
        val diag = state.diagnostic
        JamCard {
            Text(
                "Diagnóstico",
                style = MaterialTheme.typography
                    .titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(8.dp))
            JamDiagnosticRow(
                "Reproductor", diag.playerState
            )
            JamDiagnosticRow(
                "Generación",
                diag.generation.toString()
            )
            JamDiagnosticRow(
                "Local",
                diag.localVideoId ?: "—"
            )
            JamDiagnosticRow(
                "Servidor",
                diag.serverVideoId ?: "—"
            )
            JamDiagnosticRow(
                "Cargando",
                diag.loadingVideoId ?: "—"
            )
            JamDiagnosticRow(
                "Posición",
                "${diag.positionMs / 1000}s"
            )
            JamDiagnosticRow(
                "Esperada",
                "${diag.expectedMs / 1000}s"
            )
            JamDiagnosticRow(
                "Buffer",
                "${diag.bufferedMs / 1000}s"
            )
            JamDiagnosticRow(
                "Resolución",
                diag.resolutionMs?.let { ms ->
                    "${ms}ms" +
                        (diag.resolutionSource
                            ?.let { " · $it" } ?: "")
                } ?: "—"
            )
            JamDiagnosticRow(
                "Última acción",
                diag.lastAction ?: "—"
            )
            JamDiagnosticRow(
                "Último error",
                diag.lastError ?: "—"
            )
        }
}
}

@Composable
private fun JamHeader(
    title: String,
    subtitle: String,
    live: Boolean,
    onBack: () -> Unit,
    onLeave: (() -> Unit)?
) {
    val scheme = MaterialTheme.colorScheme
    // Mesh contenido en su caja: mismo fondo ambiental del Now
    // Playing (NowPlayingAmbientBackground, con su velo del tema
    // para que el texto se lea), recortado a la cabecera para que
    // no se salga de su zona ni invada el contenido.
    Box(
        Modifier.fillMaxWidth().height(104.dp)
            .clip(
                RoundedCornerShape(
                    bottomStart = 16.dp, bottomEnd = 16.dp
                )
            )
    ) {
        NowPlayingAmbientBackground(
            palette = listOf(
                scheme.primary, scheme.tertiary, scheme.primary
            ),
            modifier = Modifier.fillMaxSize()
        )
        Row(
            Modifier.fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(
                    AuralIcons.ArrowBack, "Volver",
                    tint = scheme.onBackground
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (live) {
                        Spacer(Modifier.width(8.dp))
                        JamLiveBadge()
                    }
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    // onSurface, no la variante atenuada: sobre el
                    // mesh el subtítulo tiene que leerse bien.
                    color = scheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (onLeave != null) {
                Box(
                    Modifier.clip(RoundedCornerShape(999.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(
                            width = 1.dp,
                            color = scheme.outlineVariant,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(onClick = onLeave)
                        .padding(
                            horizontal = 16.dp, vertical = 10.dp
                        )
                ) {
                    Text(
                        "Salir",
                        style = MaterialTheme.typography.labelLarge,
                        color = scheme.onSurface
                    )
                }
            }
        }
    }
}

@Composable
private fun JamLiveBadge() {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = scheme.outlineVariant,
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(8.dp).clip(CircleShape)
                .background(JamTeal)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            "EN VIVO",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
    }
}

/** Tarjeta grande de estación siempre abierta, con portada. */
@Composable
private fun JamStationCard(
    station: JamRoom,
    enabled: Boolean,
    onJoin: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        // Molde de tarjeta de la app (Inicio/Estadísticas):
        // radio 16, surfaceContainerLow, borde outlineVariant.
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = scheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
            )
            .clickable(enabled = enabled) { onJoin() }
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            bitmap = rememberUrlImage(station.nowPlayingCoverUrl),
            modifier = Modifier.size(56.dp),
            cornerRadius = 14.dp
        )
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    station.name.ifBlank { station.code },
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Spacer(Modifier.width(8.dp))
                JamLiveBadge()
            }
            Text(
                if (station.stationMode == "admin") {
                    "DJ en vivo · ${station.listeners} oyendo"
                } else {
                    "Piloto automático · " +
                        "${station.listeners} oyendo"
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            val nowTitle = station.nowPlayingTitle
                ?.takeIf { it.isNotBlank() }
            if (nowTitle != null) {
                val nowArtist = station.nowPlayingArtist
                    ?.takeIf { it.isNotBlank() }
                Text(
                    if (nowArtist != null) {
                        "♪ $nowTitle — $nowArtist"
                    } else {
                        "♪ $nowTitle"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            } else {
                Text(
                    "En directo ahora",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Button(
            enabled = enabled,
            onClick = onJoin,
            contentPadding = PaddingValues(
                horizontal = 16.dp, vertical = 10.dp
            )
        ) {
            Text(
                "Entrar",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = if (enabled) {
                    scheme.onPrimary
                } else {
                    scheme.onSurfaceVariant
                }
            )
        }
    }
}

/** Ahora suena: portada, progreso del directo y controles del rol. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun JamNowPlaying(
    state: RadioJamState,
    expectedMs: Long,
    stationView: Boolean = false,
    playbackSupported: Boolean = true,
    onPauseLocally: () -> Unit = {},
    onResumeLive: () -> Unit = {},
    onPlayPause: () -> Unit,
    onSkipNext: () -> Unit,
    onPlayNow: () -> Unit,
    onPlayQueue: () -> Unit,
    onAddSong: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val track = state.playback.track
    JamCard {
        if (track == null) {
            // Sin pista actual no puede faltar el cómo empezar:
            // quien manda reproduce la cola desde aquí, y si la
            // cola está vacía se dice qué hacer primero.
            Text(
                "Nada sonando todavía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when {
                    stationView ->
                        "La estación está cargando la " +
                            "siguiente canción."
                    state.playback.queue.isNotEmpty() ->
                        "La cola tiene " +
                            "${state.playback.queue.size} " +
                            "canción(es) listas. " +
                            if (state.canControl) {
                                "Toca Reproducir la cola y " +
                                    "empieza para todos."
                            } else {
                                "El anfitrión puede " +
                                    "reproducirla cuando quiera."
                            }
                    state.canAddToQueue ->
                        "La cola está vacía. Añade la primera " +
                            "canción y después reprodúcela " +
                            "desde aquí."
                    else ->
                        "La cola está vacía. Espera a que el " +
                            "anfitrión añada la primera canción."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = scheme.onSurfaceVariant
            )
            if (state.canControl ||
                    (!stationView && state.canAddToQueue)
                ) {
                Spacer(Modifier.height(10.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (state.canControl) {
                        Button(
                            onClick = onPlayQueue,
                            enabled = state.playback.queue
                                .isNotEmpty()
                        ) {
                            Icon(
                                AuralIcons.Play,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Reproducir la cola")
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    if (!stationView && state.canAddToQueue) {
                        OutlinedButton(onClick = onAddSong) {
                            Icon(
                                AuralIcons.Plus, null,
                                Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text("Añadir canción")
                        }
                    }
                }
            }
            // Sin pista pero en pausa local: el chip y la
            // vuelta al directo siguen visibles para poder
            // cancelar la pausa antes de la siguiente canción.
            JamLocalPauseSlot(
                state = state,
                playbackSupported = playbackSupported,
                onPauseLocally = onPauseLocally,
                onResumeLive = onResumeLive
            )
            return@JamCard
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            CoverArt(
                bitmap = rememberUrlImage(track.coverUrl),
                modifier = Modifier.size(72.dp),
                cornerRadius = 14.dp
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    track.title.ifBlank { "Sin título" },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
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
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
            JamBadge(
                when {
                    state.adminAuthed &&
                        state.room?.isStation == true -> "DJ"
                    state.isHost -> "ANFITRIÓN"
                    state.isCohost -> "CO-ANFITRIÓN"
                    else -> "OYENTE"
                }
            )
        }
        Spacer(Modifier.height(10.dp))
        val duration = track.durationMs
        if (state.canControl) {
            var dragging by remember(track.id) {
                mutableStateOf<Float?>(null)
            }
            Slider(
                value = dragging
                    ?: if (duration > 0L) {
                        (expectedMs.toFloat() / duration)
                            .coerceIn(0f, 1f)
                    } else {
                        0f
                    },
                onValueChange = { dragging = it },
                onValueChangeFinished = {
                    val value = dragging
                    dragging = null
                    if (value != null && duration > 0L) {
                        onSeek((value * duration).toLong())
                    }
                },
                enabled = duration > 0L,
                // Mismo slider del Now Playing: colores, pulgar y
                // pista idénticos a los de la app.
                colors = SliderDefaults.colors(
                    thumbColor = scheme.primary,
                    activeTrackColor = scheme.primary,
                    inactiveTrackColor = scheme.surfaceVariant
                ),
                thumb = {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .shadow(
                                elevation = 6.dp,
                                shape = CircleShape,
                                spotColor = scheme.primary
                                    .copy(alpha = 0.5f)
                            )
                            .background(
                                scheme.primary, shape = CircleShape
                            )
                    )
                },
                track = { sliderState ->
                    val fraction =
                        if (sliderState.valueRange.endInclusive > 0) {
                            (sliderState.value -
                                sliderState.valueRange.start) /
                                (sliderState.valueRange.endInclusive -
                                    sliderState.valueRange.start)
                        } else {
                            0f
                        }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .background(
                                scheme.surfaceVariant,
                                shape = RoundedCornerShape(4.dp)
                            )
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxHeight()
                                .fillMaxWidth(fraction)
                                .background(
                                    scheme.primary,
                                    shape = RoundedCornerShape(4.dp)
                                )
                        )
                    }
                }
            )
        } else {
            // Oyente: la misma pista del slider del Now Playing
            // sin pulgar, nunca un Slider deshabilitado en gris.
            val fraction = if (duration > 0L) {
                (expectedMs.toFloat() / duration).coerceIn(0f, 1f)
            } else {
                0f
            }
            Box(
                Modifier.fillMaxWidth().height(8.dp)
                    .background(
                        scheme.surfaceVariant,
                        shape = RoundedCornerShape(4.dp)
                    )
            ) {
                Box(
                    Modifier.fillMaxWidth(fraction).fillMaxHeight()
                        .background(
                            scheme.primary,
                            shape = RoundedCornerShape(4.dp)
                        )
                )
            }
            Spacer(Modifier.height(6.dp))
        }
        Row {
            Text(
                formatJamTime(expectedMs),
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
            // Controles del Now Playing resumidos: iconos sin
            // texto, play/pausa central destacado en círculo
            // primary, siguiente y poner canción a los lados.
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (!stationView) {
                    JamIconButton(onClick = onAddSong) {
                        Icon(
                            AuralIcons.Plus, "Añadir a la cola",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(64.dp)
                        .background(scheme.primary, CircleShape)
                ) {
                    Icon(
                        if (state.playback.isPlaying) {
                            AuralIcons.Pause
                        } else {
                            AuralIcons.Play
                        },
                        contentDescription = if (
                            state.playback.isPlaying
                        ) {
                            "Pausar"
                        } else {
                            "Reproducir"
                        },
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(onClick = onSkipNext) {
                    Icon(
                        AuralIcons.SkipNext, "Siguiente",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(34.dp)
                    )
                }
                if (!stationView) {
                    JamIconButton(onClick = onPlayNow) {
                        Icon(
                            AuralIcons.MusicNote,
                            "Poner canción ahora",
                            tint = scheme.onSurface,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        } else {
            // Oyente de radio o de sala (también colaborativa:
            // añade a la cola, pero la reproducción la manda
            // otro). Sin salto; su pausa es solo local.
            Text(
                when {
                    stationView && state.playback.isPlaying ->
                        "Estás en directo. Puedes pausar en tu " +
                            "teléfono; al reanudar vuelves al directo."
                    stationView ->
                        "La radio está en pausa."
                    state.playback.isPlaying ->
                        "Estás en directo con la sala. Tu pausa " +
                            "es solo en tu teléfono; al reanudar " +
                            "vuelves al directo."
                    else ->
                        "La sala está en pausa."
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp)
            )
            JamLocalPauseSlot(
                state = state,
                playbackSupported = playbackSupported,
                onPauseLocally = onPauseLocally,
                onResumeLive = onResumeLive
            )
        }
    }
}

@Composable
private fun JamAvatar(name: String) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .background(scheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            name.trim().firstOrNull()?.uppercase() ?: "?",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onPrimaryContainer
        )
    }
}

@Composable
private fun JamPersonChip(person: JamParticipant, isSelf: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.clip(RoundedCornerShape(999.dp))
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = if (isSelf) {
                    scheme.primary
                } else {
                    scheme.outlineVariant
                },
                shape = RoundedCornerShape(999.dp)
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        JamAvatar(person.name)
        Spacer(Modifier.width(8.dp))
        Column {
            Text(
                if (isSelf) "${person.name} (tú)" else person.name,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            val role = when {
                person.isHost -> "Anfitrión"
                person.isCohost -> "Co-anfitrión"
                person.role == "admin" -> "DJ"
                else -> "Oyente"
            }
            Text(
                role,
                style = MaterialTheme.typography.labelSmall,
                color = scheme.onSurfaceVariant
            )
        }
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
private fun JamDiagnosticRow(label: String, value: String) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            label,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.weight(0.38f)
        )
        Text(
            value,
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurface,
            modifier = Modifier.weight(0.62f)
        )
    }
}

@Composable
private fun JamCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Molde de tarjeta de la app (Inicio/Estadísticas).
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = scheme.outlineVariant,
                shape = RoundedCornerShape(16.dp)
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

/**
 * Botón de icono con cuerpo: círculo de 44 dp con fondo
 * surfaceContainerLow y borde outlineVariant, icono de 22 dp
 * en onSurface. Mismo molde para añadir, poner ahora y quitar
 * de la cola; el play/pausa central sigue aparte en primary.
 */
@Composable
private fun JamIconButton(
    onClick: () -> Unit,
    icon: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    IconButton(
        onClick = onClick,
        modifier = Modifier.size(44.dp)
            .clip(CircleShape)
            .background(scheme.surfaceContainerLow)
            .border(
                width = 1.dp,
                color = scheme.outlineVariant,
                shape = CircleShape
            )
    ) {
        icon()
    }
}

@Composable
private fun JamChoice(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    // Mismo chip de periodo de Estadísticas: píldora, seleccionado
    // en primary/onPrimary, resto surfaceContainerLow.
    val scheme = MaterialTheme.colorScheme
    Box(
        modifier.clip(RoundedCornerShape(50))
            .background(
                if (selected) {
                    scheme.primary
                } else {
                    scheme.surfaceContainerLow
                }
            )
            .heightIn(min = 40.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) {
                FontWeight.Bold
            } else {
                FontWeight.Normal
            },
            color = if (selected) {
                scheme.onPrimary
            } else {
                scheme.onSurfaceVariant
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun JamTrackRow(
    track: JamTrack,
    index: Int? = null,
    onClick: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    // Fila como las de la biblioteca: radio 12, sin fondo propio.
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .then(
                if (onClick != null) {
                    Modifier.clickable { onClick() }
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (index != null) {
            Text(
                "${index + 1}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurfaceVariant,
                modifier = Modifier.width(22.dp)
            )
        }
        CoverArt(
            bitmap = rememberUrlImage(track.coverUrl),
            modifier = Modifier.size(48.dp),
            cornerRadius = 8.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title.ifBlank { "Sin título" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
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
