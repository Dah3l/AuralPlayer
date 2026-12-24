// Pantalla Radio Aural + salas Jam, compartida Android/PC.
// Estructura: cabecera con mesh, estaciones siempre abiertas,
// lobby sin tarjetas (nombre discreto, crear/unirse con una
// acción primaria) y dentro de la sala: reproductor fijo
// arriba sin borde (contraíble a mini-barra a voluntad y al
// entrar al Chat, que así ocupa casi toda la pantalla),
// chips fijos y solo la lista hace scroll
// (Cola | Chat | En sala | DJ). Identidad Aural,
// código propio; la idea de estructura se estudió de LastWave
// (GPL-3.0) sin copiar código, textos ni assets.
package com.aural.player.shared

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.ScrollState
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.positionInParent
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.roundToInt
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.ReorderableLazyListState
import sh.calvin.reorderable.rememberReorderableLazyListState

private enum class JamSearchMode { ADD_QUEUE, STATION_ADD }

private enum class JamRoomTab(val label: String) {
    QUEUE("Cola"), CHAT("Chat"), PEOPLE("En sala"), DJ("DJ"),
    DIAGNOSTIC("Diagnóstico")
}

// Sin teal hardcodeado (pasada 2 Unslop): el directo usa primary.

/**
 * Campo de texto de Aural (patrón del buscador de Inicio):
 * surfaceContainerHigh, forma large, indicadores transparentes,
 * placeholder sin label flotante y borde de 1 dp outline que
 * pasa a primary al enfocar. Es el único campo de esta
 * pantalla: nombre, sala, código, buscador y chat.
 */
@Composable
internal fun AuralTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    enabled: Boolean = true,
    visualTransformation: VisualTransformation =
        VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    minLines: Int = 1
) {
    val scheme = MaterialTheme.colorScheme
    var focused by remember { mutableStateOf(false) }
    Box(
        modifier
            .clip(MaterialTheme.shapes.large)
            .background(scheme.surfaceContainerHigh)
            .border(
                width = 1.dp,
                color = if (focused) {
                    scheme.primary
                } else {
                    scheme.outline
                },
                shape = MaterialTheme.shapes.large
            )
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    placeholder,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            },
            leadingIcon = leadingIcon?.let { icon ->
                {
                    AuralIcon(
                        icon, null,
                        tint = scheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            singleLine = minLines == 1,
            minLines = minLines,
            enabled = enabled,
            shape = MaterialTheme.shapes.large,
            textStyle = MaterialTheme.typography.bodyLarge
                .copy(color = scheme.onSurface),
            colors = TextFieldDefaults.colors(
                focusedContainerColor = Color.Transparent,
                unfocusedContainerColor = Color.Transparent,
                disabledContainerColor = Color.Transparent,
                focusedIndicatorColor = Color.Transparent,
                unfocusedIndicatorColor = Color.Transparent,
                disabledIndicatorColor = Color.Transparent
            ),
            visualTransformation = visualTransformation,
            keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions,
            modifier = Modifier.fillMaxWidth()
                .onFocusChanged { focused = it.isFocused }
        )
    }
}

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
    onConsumePendingJoin: () -> Unit = {},
    /**
     * Atrás del sistema dentro del Chat (Android): la pantalla
     * avisa de que el chat está visible y la plataforma, al
     * pulsar atrás, incrementa [chatBackRequest]; aquí eso
     * vuelve a la Cola sin salir de la sala ni cerrar la vista.
     * En PC quedan por defecto y manda la flecha de cabecera.
     */
    chatBackRequest: Int = 0,
    onChatVisibleChange: (Boolean) -> Unit = {},
    /**
     * Jam local (solo Android): crear levanta el servidor en
     * este teléfono y unirse entra a la IP del anfitrión, con
     * el mismo controlador. En PC quedan null y la entrada
     * local ni se enseña.
     */
    onCreateLocalJam: ((String, String, String) -> Unit)? = null,
    onJoinLocalJam: ((String, String) -> Unit)? = null,
    /** Salas Jam local vistas en la red («Cerca de ti»). */
    nearbyLocalRooms: List<LocalJamNearbyRoom> = emptyList(),
    /** Entrar a una sala cercana con su confirmación. */
    onJoinNearbyLocalJam:
        ((LocalJamNearbyRoom, String, String) -> Unit)? = null,
    /**
     * Escáner QR dentro de la app (solo Android): recibe el
     * nombre visible; la plataforma pide permiso de cámara
     * en ese momento y al leer el QR del anfitrión entra
     * directo. Null en PC: el botón ni se enseña.
     */
    onScanLocalJamQr: ((String) -> Unit)? = null,
    /** Invitación local que llegó por QR/enlace aural://jamlocal. */
    pendingLocalJoin: String? = null,
    onConsumePendingLocalJoin: () -> Unit = {},
    /**
     * Slider temático de la plataforma (Doomsday telaraña +
     * Spider-Man, Navidad copo, Halloween calabaza): el mismo
     * del Now Playing. Null en PC: pulgar y pista normales.
     */
    sliderThumb: (@Composable () -> Unit)? = null,
    sliderTrack: (@Composable (Float) -> Unit)? = null,
    /**
     * Nota aclaratoria única de Party (como la de la
     * primera búsqueda online): sin VPN pueden no
     * reproducirse todas las canciones de la lista.
     * La plataforma la persiste; por defecto ya vista
     * (PC no la enseña).
     */
    partyVpnNoticeSeen: Boolean = true,
    onDismissPartyVpnNotice: () -> Unit = {}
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
    var localJoin by remember { mutableStateOf(false) }
    // Pills del lobby: Jam online / Jam local, cada una
    // enseña solo lo suyo (pedido de Dahel: nada de todo
    // en una misma columna).
    var lobbyLocalTab by remember { mutableStateOf(false) }
    var localInvite by remember { mutableStateOf("") }
    var localRoomName by remember { mutableStateOf("") }
    var localCreateMode by remember {
        mutableStateOf("collaborative")
    }
    var roomTab by remember { mutableStateOf(JamRoomTab.QUEUE) }
    // Reproductor contraído a mini-barra. Semántica: el botón
    // de contraer/expandir manda siempre y su decisión es
    // manual (persiste entre pestañas); entrar al Chat contrae
    // solo por el chat ([collapsedByChatOnly]) y al salir del
    // chat a otra pestaña se re-expande solo en ese caso. Si
    // ya estaba contraído a mano, entrar y salir del chat no
    // lo toca. Expandir a mano dentro del chat se respeta
    // mientras se está en el chat; volver a entrar contrae.
    var playerCollapsed by remember { mutableStateOf(false) }
    var collapsedByChatOnly by remember { mutableStateOf(false) }
    fun selectRoomTab(tab: JamRoomTab) {
        if (tab == JamRoomTab.CHAT &&
            roomTab != JamRoomTab.CHAT && !playerCollapsed
        ) {
            playerCollapsed = true
            collapsedByChatOnly = true
        } else if (tab != JamRoomTab.CHAT &&
            roomTab == JamRoomTab.CHAT && collapsedByChatOnly
        ) {
            playerCollapsed = false
            collapsedByChatOnly = false
        }
        roomTab = tab
    }
    fun togglePlayerCollapsed() {
        playerCollapsed = !playerCollapsed
        collapsedByChatOnly = false
    }
    var chatText by remember { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<JamChatMessage?>(null) }
    var adminKey by remember { mutableStateOf("") }
    // Enlace profundo con sesión activa: se guarda aquí y
    // se confirma en un diálogo antes de cerrar la sala
    // actual (o terminar tu sala local de anfitrión).
    var confirmJoinCode by remember {
        mutableStateOf<String?>(null)
    }
    var confirmLocalInvite by remember {
        mutableStateOf<String?>(null)
    }
    var searchMode by remember { mutableStateOf<JamSearchMode?>(null) }
    var nowMs by remember { mutableStateOf(SystemDates.monotonicMs()) }

    LaunchedEffect(Unit) {
        controller.refreshStations()
        var tickCount = 0
        while (true) {
            // Posición de la sala cada 250 ms (antes 1 s):
            // el slider y el tiempo responden al toque y
            // avanzan sin escalones de un segundo.
            delay(250L)
            nowMs = SystemDates.monotonicMs()
            tickCount++
            // Estaciones al día mientras se ven: oyentes y lo
            // que suena no quedan viejos en las tarjetas.
            if (tickCount % 80 == 0 && showStations &&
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
        val current = controller.state.value
        val sessionActive = current.inRoom ||
            current.connection == JamConnection.CONNECTING ||
            current.connection == JamConnection.RECONNECTING
        if (sessionActive) {
            // Nunca cerrar la sala actual por un enlace
            // sin confirmar, enseñando cuál es.
            confirmJoinCode = code
        } else if (name.isNotBlank() &&
            radioJamConfigured()
        ) {
            onNameConfirmed(name.trim())
            controller.joinRoom(code, name)
        }
    }
    LaunchedEffect(pendingLocalJoin) {
        val invite = pendingLocalJoin ?: return@LaunchedEffect
        localInvite = invite
        localJoin = true
        lobbyLocalTab = true
        onConsumePendingLocalJoin()
        val joinLocal = onJoinLocalJam
        val current = controller.state.value
        val sessionActive = current.inRoom ||
            current.connection == JamConnection.CONNECTING ||
            current.connection == JamConnection.RECONNECTING
        if (sessionActive && joinLocal != null) {
            confirmLocalInvite = invite
        } else if (name.isNotBlank() && joinLocal != null) {
            onNameConfirmed(name.trim())
            joinLocal(invite, name)
        }
    }
    // Al entrar a una sala se empieza por la cola y con el
    // reproductor expandido; al salir, el selector vuelve a
    // crear.
    LaunchedEffect(state.room?.code) {
        if (state.inRoom) {
            roomTab = JamRoomTab.QUEUE
            playerCollapsed = false
            collapsedByChatOnly = false
        }
    }
    // Atrás dentro del chat: a la Cola, nunca fuera de la sala.
    LaunchedEffect(chatBackRequest) {
        if (chatBackRequest > 0 &&
            roomTab == JamRoomTab.CHAT && state.inRoom
        ) {
            selectRoomTab(JamRoomTab.QUEUE)
        }
    }
    LaunchedEffect(roomTab, state.room?.code) {
        onChatVisibleChange(
            state.inRoom && roomTab == JamRoomTab.CHAT
        )
        if (roomTab != JamRoomTab.CHAT) {
            controller.setChatTyping(false)
        }
    }
    DisposableEffect(Unit) {
        onDispose { onChatVisibleChange(false) }
    }

    val configured = radioJamConfigured()
    // Solo el cooldown de chat bloquea el compositor; el de
    // reproducción lo absorbe la puerta del controlador.
    val chatCooldownLeftSec =
        ((state.chatCooldownUntilMs - nowMs) / 1000L)
            .coerceAtLeast(0L)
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
    Box(Modifier.fillMaxSize()) {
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
                onRoomTab = { selectRoomTab(it) },
                playerCollapsed = playerCollapsed,
                sliderThumb = sliderThumb,
                sliderTrack = sliderTrack,
                onTogglePlayerCollapsed = {
                    togglePlayerCollapsed()
                },
                chatText = chatText,
                onChatTextChange = {
                    chatText = it
                    controller.setChatTyping(it.isNotBlank())
                },
                replyTo = replyTo,
                onReplyTo = { replyTo = it },
                chatCooldownLeftSec = chatCooldownLeftSec,
                adminKey = adminKey,
                onAdminKeyChange = { adminKey = it },
                onSearchMode = { searchMode = it },
                onBack = {
                    if (roomTab == JamRoomTab.CHAT) {
                        selectRoomTab(JamRoomTab.QUEUE)
                    } else {
                        onBack()
                    }
                }
            )
            room != null -> JamRoomView(
                state = state,
                controller = controller,
                configured = configured,
                playbackSupported = playbackSupported,
                expectedMs = expectedMs,
                roomTab = roomTab,
                onRoomTab = { selectRoomTab(it) },
                playerCollapsed = playerCollapsed,
                sliderThumb = sliderThumb,
                sliderTrack = sliderTrack,
                onTogglePlayerCollapsed = {
                    togglePlayerCollapsed()
                },
                chatText = chatText,
                onChatTextChange = {
                    chatText = it
                    controller.setChatTyping(it.isNotBlank())
                },
                replyTo = replyTo,
                onReplyTo = { replyTo = it },
                chatCooldownLeftSec = chatCooldownLeftSec,
                onSearchMode = { searchMode = it },
                onShareInvite = onShareInvite,
                onCopy = onCopy,
                onBack = {
                    if (roomTab == JamRoomTab.CHAT) {
                        selectRoomTab(JamRoomTab.QUEUE)
                    } else {
                        onBack()
                    }
                }
            )
            else -> {
                JamHeader(
                    title = if (showStations) {
                        "Radio Aural"
                    } else {
                        "Aural Party"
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
                if (!partyVpnNoticeSeen) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(
                                horizontal = 16.dp,
                                vertical = 6.dp
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                scheme.surfaceContainerHigh
                            )
                            .padding(
                                start = 16.dp, end = 8.dp,
                                top = 10.dp, bottom = 10.dp
                            ),
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sin VPN pueden no " +
                                "reproducirse todas las " +
                                "canciones de la lista; " +
                                "con VPN la reproducción " +
                                "suele ser mejor.",
                            style = MaterialTheme
                                .typography.bodyMedium,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = onDismissPartyVpnNotice
                        ) {
                            Text("Entendido")
                        }
                    }
                }
                LazyColumn(
                    state = rememberLazyListState(),
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    contentPadding = PaddingValues(
                        horizontal = 16.dp, vertical = 12.dp
                    ),
                    verticalArrangement =
                        Arrangement.spacedBy(16.dp)
                ) {
                    jamStatusItems(
                        state, scheme, configured,
                        playbackSupported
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
                        onNameConfirmed = onNameConfirmed,
                        localJoin = localJoin,
                        onLocalJoinChange = { localJoin = it },
                        localInvite = localInvite,
                        onLocalInviteChange = {
                            localInvite = it
                        },
                        onCreateLocalJam = onCreateLocalJam,
                        onJoinLocalJam = onJoinLocalJam,
                        localRoomName = localRoomName,
                        onLocalRoomNameChange = {
                            localRoomName = it
                        },
                        localCreateMode = localCreateMode,
                        onLocalCreateModeChange = {
                            localCreateMode = it
                        },
                        nearbyLocalRooms = nearbyLocalRooms,
                        onJoinNearbyLocalJam =
                            onJoinNearbyLocalJam,
                        localTab = lobbyLocalTab,
                        onLocalTabChange = {
                            lobbyLocalTab = it
                        },
                        onScanLocalJamQr = onScanLocalJamQr
                    )
                }
            }
        }
    }
    // Aviso de estado flotante, fuera de la lista: aparece
    // sobre el contenido sin empujarlo (antes era un item
    // de la LazyColumn y cada cartel movía la cola).
    JamNoticeOverlay(
        state = state,
        chatVisible = room != null &&
            roomTab == JamRoomTab.CHAT,
        onDismiss = { controller.setNotice(null) },
        modifier = Modifier.align(Alignment.BottomCenter)
    )
    }
    }

    // Confirmación de enlace profundo con sesión activa:
    // se enseña la sala actual (y si es tu sala local de
    // anfitrión, que se termina para todos) y el destino.
    // Cancelar no toca nada.
    confirmJoinCode?.let { code ->
        val currentRoom = state.room
        val hostName = state.participants
            .firstOrNull { it.isHost }?.name
        AlertDialog(
            onDismissRequest = { confirmJoinCode = null },
            title = { Text("¿Cambiar de sala?") },
            text = {
                Text(
                    buildString {
                        append("Estás en «")
                        append(
                            currentRoom?.name
                                ?.ifBlank { "tu sala" }
                                ?: "tu sala"
                        )
                        append("»")
                        if (!hostName.isNullOrBlank()) {
                            append(" de ")
                            append(hostName)
                        }
                        append(". El enlace te lleva a la ")
                        append("sala ")
                        append(code)
                        append(". Si entras, sales de la ")
                        append("actual")
                        if (state.isLocal && state.isHost) {
                            append(" y tu sala local se ")
                            append("termina para todos")
                        }
                        append(".")
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmJoinCode = null
                        if (name.isNotBlank() &&
                            radioJamConfigured()
                        ) {
                            onNameConfirmed(name.trim())
                            controller.joinRoom(code, name)
                        } else {
                            joinCode = code
                            lobbyJoin = true
                        }
                    }
                ) { Text("Salir y entrar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmJoinCode = null }
                ) { Text("Quedarme") }
            }
        )
    }
    confirmLocalInvite?.let { inviteText ->
        val invite = parseLocalJamInvite(inviteText)
        val currentRoom = state.room
        val hostName = state.participants
            .firstOrNull { it.isHost }?.name
        AlertDialog(
            onDismissRequest = {
                confirmLocalInvite = null
            },
            title = { Text("¿Cambiar de sala?") },
            text = {
                Text(
                    buildString {
                        append("Estás en «")
                        append(
                            currentRoom?.name
                                ?.ifBlank { "tu sala" }
                                ?: "tu sala"
                        )
                        append("»")
                        if (!hostName.isNullOrBlank()) {
                            append(" de ")
                            append(hostName)
                        }
                        append(". La invitación te lleva ")
                        append("a una sala local")
                        if (invite != null) {
                            append(" en ")
                            append(invite.host)
                            val short = invite.fingerprint
                                ?.let {
                                    shortLocalJamFingerprint(it)
                                }
                            if (short != null) {
                                append(", huella ")
                                append(short)
                            }
                        }
                        append(". Si entras, sales de la ")
                        append("actual")
                        if (state.isLocal && state.isHost) {
                            append(" y tu sala local se ")
                            append("termina para todos")
                        }
                        append(".")
                    }
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmLocalInvite = null
                        val joinLocal = onJoinLocalJam
                        if (name.isNotBlank() &&
                            joinLocal != null
                        ) {
                            onNameConfirmed(name.trim())
                            joinLocal(inviteText, name)
                        } else {
                            localInvite = inviteText
                            localJoin = true
                            lobbyLocalTab = true
                        }
                    }
                ) { Text("Salir y entrar") }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        confirmLocalInvite = null
                    }
                ) { Text("Quedarme") }
            }
        )
    }

    // Buscador online existente de Aural (añadir a la cola o
    // a la estación; poner ahora es tocar la cola).
    searchMode?.let { mode ->
        JamSearchDialog(
            title = when (mode) {
                JamSearchMode.ADD_QUEUE -> "Añadir a la cola"
                JamSearchMode.STATION_ADD ->
                    "Añadir a «" +
                        (state.stationLists.firstOrNull {
                            it.id ==
                                state.editingStationListId
                        }?.name ?: "la estación") + "»"
            },
            searchTracks = searchTracks,
            onDismiss = { searchMode = null },
            onPickMany = { tracks ->
                searchMode = null
                // En orden de marcado, una llamada por canción.
                tracks.forEach { track ->
                    when (mode) {
                        JamSearchMode.ADD_QUEUE ->
                            controller.addToQueue(track)
                        JamSearchMode.STATION_ADD ->
                            controller.stationPlaylistAdd(track)
                    }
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
    playerCollapsed: Boolean,
    onTogglePlayerCollapsed: () -> Unit,
    sliderThumb: (@Composable () -> Unit)? = null,
    sliderTrack: (@Composable (Float) -> Unit)? = null,
    chatText: String,
    onChatTextChange: (String) -> Unit,
    replyTo: JamChatMessage?,
    onReplyTo: (JamChatMessage?) -> Unit,
    chatCooldownLeftSec: Long,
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
    // Reproductor fijo arriba (contraíble a mini-barra):
    // solo la lista hace scroll.
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        JamPlayerArea(
            state = state,
            expectedMs = expectedMs,
            collapsed = playerCollapsed,
            onToggleCollapsed = onTogglePlayerCollapsed,
            sliderThumb = sliderThumb,
            sliderTrack = sliderTrack,
            stationView = true,
            playbackSupported = playbackSupported,
            onPauseLocally = { controller.pauseLocally() },
            onResumeLive = { controller.resumeLive() },
            onPlayPause = {
                controller.hostPlayPause(
                    !(state.playback.isPlaying ||
                        state.playback.pendingStart != null)
                )
            },
            onSkipPrevious = { controller.hostSkipPrevious() },
            onSkipNext = { controller.hostSkipNext() },
            onPlayQueue = { controller.playQueueNow() },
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
    val queueListState = rememberLazyListState()
    // Chat con su propia lista: al entrar, al responder y al
    // llegar mensajes (si ya estabas abajo o es tuyo) se va
    // al último, como en WhatsApp; la cola conserva su sitio.
    val chatListState = rememberLazyListState()
    val statusItemCount =
        (if (!configured) 1 else 0) +
            (if (!playbackSupported) 1 else 0)
    LaunchedEffect(roomTab, replyTo?.id) {
        if (roomTab == JamRoomTab.CHAT &&
            state.chat.isNotEmpty()
        ) {
            chatListState.scrollToItem(
                statusItemCount + state.chat.size - 1
            )
        }
    }
    LaunchedEffect(state.chat.size) {
        if (roomTab == JamRoomTab.CHAT &&
            state.chat.isNotEmpty()
        ) {
            val info = chatListState.layoutInfo
            val lastVisible = info.visibleItemsInfo
                .lastOrNull()?.index ?: 0
            val mineLast = state.chat.lastOrNull()?.let {
                it.userId == state.selfId &&
                    state.selfId != null
            } ?: false
            if (mineLast || info.totalItemsCount == 0 ||
                lastVisible >= info.totalItemsCount - 4
            ) {
                chatListState.scrollToItem(
                    statusItemCount + state.chat.size - 1
                )
            }
        }
    }
    JamChatImeAutoScroll(
        chatSize = state.chat.size,
        statusItemCount = statusItemCount,
        chatListState = chatListState,
        active = roomTab == JamRoomTab.CHAT
    )
    JamChatPaginationEffect(
        state = state,
        controller = controller,
        chatListState = chatListState,
        statusItemCount = statusItemCount,
        active = roomTab == JamRoomTab.CHAT
    )
    // Lista DJ arrastrable, mismo gesto que la cola Party:
    // espejo local durante el arrastre y un solo
    // stationPlaylistReorder al soltar, que se guarda en
    // el servidor como ya se guardaba con las flechas.
    // Reordenar no toca la canción sonando: si la lista
    // está en el aire, el orden nuevo aplica desde la
    // siguiente, como dice la nota del editor.
    var djDisplay by remember {
        mutableStateOf(state.stationList)
    }
    // Índices absolutos de la LazyColumn en la pestaña DJ:
    // avisos de estado + emisora + listas guardadas +
    // importar + chat + título + nota antes de las
    // pistas. onMove los
    // descuenta y cualquier destino fuera de la lista se
    // ignora (no se cruza la cabecera).
    val djItemOffset = statusItemCount + 6
    val djReorderState = rememberReorderableLazyListState(
        queueListState,
        scrollThresholdPadding = PaddingValues(bottom = 24.dp)
    ) { from, to ->
        val fromDj = from.index - djItemOffset
        val toDj = to.index - djItemOffset
        if (fromDj in djDisplay.indices &&
            toDj in djDisplay.indices &&
            fromDj != toDj
        ) {
            djDisplay = djDisplay.toMutableList()
                .apply { add(toDj, removeAt(fromDj)) }
        }
    }
    // Resincronizar el espejo cuando la lista cambia por
    // fuera de un arrastre (eco del servidor, añadir,
    // quitar, cambiar de lista en edición…).
    LaunchedEffect(state.stationList) {
        if (!djReorderState.isAnyItemDragging &&
            state.stationList != djDisplay
        ) {
            djDisplay = state.stationList
        }
    }
    // Al soltar: un solo stationPlaylistReorder si el
    // orden cambió. Si la lista del servidor cambió
    // durante el arrastre (otro dispositivo editó a la
    // vez), manda la suya y el espejo se resincroniza:
    // no se pisa su edición.
    var djDragStart by remember {
        mutableStateOf<List<JamTrack>?>(null)
    }
    LaunchedEffect(djReorderState.isAnyItemDragging) {
        if (djReorderState.isAnyItemDragging) {
            djDragStart = state.stationList
        } else {
            val start = djDragStart
            djDragStart = null
            if (start != null) {
                when {
                    state.stationList != start ->
                        djDisplay = state.stationList
                    djDisplay != start ->
                        controller.stationPlaylistReorder(
                            djDisplay.map { it.id }
                        )
                }
            }
        }
    }
    LazyColumn(
        state = if (roomTab == JamRoomTab.CHAT) {
            chatListState
        } else {
            queueListState
        },
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        jamStatusItems(
            state, scheme, configured,
            playbackSupported
        )
        when (roomTab) {
            JamRoomTab.QUEUE -> jamQueueTab(
                state, scheme, controller,
                stationView = true,
                displayQueue = state.playback.queue,
                queueKeys = emptyList(),
                reorderState = null,
                onSearchMode = onSearchMode
            )
            JamRoomTab.CHAT -> jamChatTab(
                state, scheme, controller
            ) { onReplyTo(it) }
            JamRoomTab.PEOPLE -> jamPeopleTab(
                state, scheme, controller
            )
            JamRoomTab.DJ -> jamDjTab(
                state, scheme, controller, adminKey,
                onAdminKeyChange, onSearchMode,
                displayList = djDisplay,
                reorderState = djReorderState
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
            chatCooldownLeftSec = chatCooldownLeftSec,
            typingLabel = jamTypingLabel(state),
            onSend = {
                controller.sendChat(chatText, replyTo?.id)
                onChatTextChange("")
                onReplyTo(null)
            }
        )
    }
}

/**
 * Vista Jam (sala privada): nombre grande y código
 * protagonista copiable en la cabecera, compartir con icono,
 * modo + gente en una línea (el anfitrión lo cambia en la
 * pestaña En sala) y controles según rol
 * (canControl/canAddToQueue del estado). Sin pestaña DJ.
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
    playerCollapsed: Boolean,
    onTogglePlayerCollapsed: () -> Unit,
    sliderThumb: (@Composable () -> Unit)? = null,
    sliderTrack: (@Composable (Float) -> Unit)? = null,
    chatText: String,
    onChatTextChange: (String) -> Unit,
    replyTo: JamChatMessage?,
    onReplyTo: (JamChatMessage?) -> Unit,
    chatCooldownLeftSec: Long,
    onSearchMode: (JamSearchMode) -> Unit,
    onShareInvite: (String) -> Unit,
    onCopy: (String) -> Unit,
    onBack: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val room = state.room ?: return
    // Jam local: en el header, donde en online va el código
    // largo, van el código de 4 dígitos y el icono del QR
    // (solo anfitrión; el invitado no lo necesita). Sin
    // tarjeta de invitar en la cola: la vista respira.
    val localInvite = if (state.isLocal && state.isHost) {
        state.localInviteText?.let {
            parseLocalJamInvite(it)
        }
    } else {
        null
    }
    val localInviteText = state.localInviteText
    var showLocalQr by remember { mutableStateOf(false) }
    JamHeader(
        title = room.name.ifBlank { "Sala Aural Party" },
        subtitle = (if (state.isLocal) "Local · " else "") +
            (if (room.isCollaborative) {
                "Colaborativa"
            } else {
                "Solo anfitrión"
            }) + " · ${state.participants.size} en la sala" +
            (state.localHostFingerprint?.let {
                " · huella " + shortLocalJamFingerprint(it)
            } ?: ""),
        live = false,
        onBack = onBack,
        onLeave = { controller.leaveRoom() },
        roomCode = if (state.isLocal) null else room.code,
        localPin = localInvite?.pin,
        onShowQr = if (localInvite != null) {
            { showLocalQr = true }
        } else {
            null
        },
        // Tocar el código solo copia: el aviso «Código
        // copiado» lo pone el puente Android vía setNotice,
        // aquí no se duplica. En local copia la invitación.
        onCopyCode = {
            onCopy(state.localInviteText ?: room.code)
        },
        onShareInvite = if (state.isLocal) {
            null
        } else {
            { onShareInvite(room.code) }
        }
    )
    if (showLocalQr && localInvite != null &&
        localInviteText != null
    ) {
        LocalJamQrDialog(
            inviteText = localInviteText,
            pin = localInvite.pin,
            qrText = localInvite.qrText,
            onCopy = onCopy,
            onDismiss = { showLocalQr = false }
        )
    }
    // Reproductor fijo arriba (contraíble a mini-barra):
    // solo la lista hace scroll.
    Box(
        Modifier.fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        JamPlayerArea(
            state = state,
            expectedMs = expectedMs,
            collapsed = playerCollapsed,
            onToggleCollapsed = onTogglePlayerCollapsed,
            sliderThumb = sliderThumb,
            sliderTrack = sliderTrack,
            stationView = false,
            playbackSupported = playbackSupported,
            onPauseLocally = { controller.pauseLocally() },
            onResumeLive = { controller.resumeLive() },
            onPlayPause = {
                controller.hostPlayPause(
                    !(state.playback.isPlaying ||
                        state.playback.pendingStart != null)
                )
            },
            onSkipPrevious = { controller.hostSkipPrevious() },
            onSkipNext = { controller.hostSkipNext() },
            onPlayQueue = { controller.playQueueNow() },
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
    // Cola arrastrable (solo quien manda ve el asa): espejo
    // local como la cola de reproducción normal. Durante el
    // arrastre solo se pinta el espejo; updateQueue sale UNA
    // vez al soltar, por la puerta de acciones de sala.
    val queueListState = rememberLazyListState()
    var queueDisplay by remember {
        mutableStateOf(state.playback.queue)
    }
    // Índices absolutos de la LazyColumn: delante de la cola
    // van los avisos de estado (0-2, según configured /
    // playbackSupported, fijos en la sesión) y la cabecera
    // «Siguiente en la cola». onMove los descuenta y cualquier
    // destino fuera de la cola se ignora (no se cruza la
    // cabecera).
    val queueItemOffset =
        (if (!configured) 1 else 0) +
            (if (!playbackSupported) 1 else 0) + 1
    val queueReorderState = rememberReorderableLazyListState(
        queueListState,
        scrollThresholdPadding = PaddingValues(bottom = 24.dp)
    ) { from, to ->
        val fromQueue = from.index - queueItemOffset
        val toQueue = to.index - queueItemOffset
        if (fromQueue in queueDisplay.indices &&
            toQueue in queueDisplay.indices &&
            fromQueue != toQueue
        ) {
            queueDisplay = queueDisplay.toMutableList()
                .apply { add(toQueue, removeAt(fromQueue)) }
        }
    }
    // Resincronizar el espejo cuando la cola cambia por fuera
    // de un arrastre (eco del servidor, X, tocar para poner
    // ahora, añadir…).
    LaunchedEffect(state.playback.queue) {
        if (!queueReorderState.isAnyItemDragging &&
            state.playback.queue != queueDisplay
        ) {
            queueDisplay = state.playback.queue
        }
    }
    // Al soltar: un solo updateQueue si el orden cambió. Si
    // la cola del servidor cambió durante el arrastre (otro
    // que manda editó a la vez), manda la suya y el espejo se
    // resincroniza: no se resucita ni se pisa su edición.
    var queueDragStart by remember {
        mutableStateOf<List<JamTrack>?>(null)
    }
    LaunchedEffect(queueReorderState.isAnyItemDragging) {
        if (queueReorderState.isAnyItemDragging) {
            queueDragStart = state.playback.queue
        } else {
            val start = queueDragStart
            queueDragStart = null
            if (start != null) {
                when {
                    state.playback.queue != start ->
                        queueDisplay = state.playback.queue
                    queueDisplay != start ->
                        controller.updateQueue(queueDisplay)
                }
            }
        }
    }
    // Llaves estables por aparición (la misma canción puede
    // estar dos veces): se derivan emparejando la lista
    // anterior con la nueva por id, en orden, como la cola
    // normal. Sin esto, la llave llevaría el índice y el
    // arrastre se rompería al mover.
    val queueKeyMemory = remember {
        object {
            var tracks: List<JamTrack> = emptyList()
            var keys: List<Long> = emptyList()
            var seed: Long = 1L
        }
    }
    val queueKeys: List<Long> = remember(queueDisplay) {
        val poolById =
            mutableMapOf<String, MutableList<Long>>()
        queueKeyMemory.tracks.forEachIndexed { i, track ->
            poolById.getOrPut(track.id) { mutableListOf() }
                .add(queueKeyMemory.keys.getOrElse(i) { 0L })
        }
        val newKeys = queueDisplay.map { track ->
            val pool = poolById[track.id]
            if (pool.isNullOrEmpty()) {
                queueKeyMemory.seed++
            } else {
                pool.removeAt(0)
            }
        }
        queueKeyMemory.tracks = queueDisplay
        queueKeyMemory.keys = newKeys
        newKeys
    }
    // Chat con su propia lista: al entrar, al responder y al
    // llegar mensajes (si ya estabas abajo o es tuyo) se va
    // al último, como en WhatsApp; la cola conserva su sitio.
    val chatListState = rememberLazyListState()
    val statusItemCount =
        (if (!configured) 1 else 0) +
            (if (!playbackSupported) 1 else 0)
    LaunchedEffect(roomTab, replyTo?.id) {
        if (roomTab == JamRoomTab.CHAT &&
            state.chat.isNotEmpty()
        ) {
            chatListState.scrollToItem(
                statusItemCount + state.chat.size - 1
            )
        }
    }
    LaunchedEffect(state.chat.size) {
        if (roomTab == JamRoomTab.CHAT &&
            state.chat.isNotEmpty()
        ) {
            val info = chatListState.layoutInfo
            val lastVisible = info.visibleItemsInfo
                .lastOrNull()?.index ?: 0
            val mineLast = state.chat.lastOrNull()?.let {
                it.userId == state.selfId &&
                    state.selfId != null
            } ?: false
            if (mineLast || info.totalItemsCount == 0 ||
                lastVisible >= info.totalItemsCount - 4
            ) {
                chatListState.scrollToItem(
                    statusItemCount + state.chat.size - 1
                )
            }
        }
    }
    JamChatImeAutoScroll(
        chatSize = state.chat.size,
        statusItemCount = statusItemCount,
        chatListState = chatListState,
        active = roomTab == JamRoomTab.CHAT
    )
    JamChatPaginationEffect(
        state = state,
        controller = controller,
        chatListState = chatListState,
        statusItemCount = statusItemCount,
        active = roomTab == JamRoomTab.CHAT
    )
    LazyColumn(
        state = if (roomTab == JamRoomTab.CHAT) {
            chatListState
        } else {
            queueListState
        },
        modifier = Modifier.weight(1f).fillMaxWidth(),
        contentPadding = PaddingValues(
            horizontal = 16.dp, vertical = 12.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        jamStatusItems(
            state, scheme, configured,
            playbackSupported
        )
        when (roomTab) {
            JamRoomTab.QUEUE -> jamQueueTab(
                state, scheme, controller,
                stationView = false,
                displayQueue = queueDisplay,
                queueKeys = queueKeys,
                reorderState = queueReorderState,
                onSearchMode = onSearchMode,
                onCopy = onCopy
            )
            JamRoomTab.CHAT -> jamChatTab(
                state, scheme, controller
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
            chatCooldownLeftSec = chatCooldownLeftSec,
            typingLabel = jamTypingLabel(state),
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
        // En el Chat fuera la fila de personas: el chat se
        // queda con todo el aire; quién está se ve en
        // «En sala» y en los avatares de cada mensaje.
        if (state.participants.isNotEmpty() &&
            roomTab != JamRoomTab.CHAT
        ) {
            Row(
                Modifier.fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.participants.forEach { person ->
                    JamPersonChip(
                        person = person,
                        isSelf = person.id == state.selfId,
                        waitingStart =
                            state.playback.pendingStart !=
                                null,
                        startReady =
                            person.id in state.startReadyIds
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }
        val roomTabsScroll = rememberScrollState()
        var roomTabsViewportPx by remember {
            mutableIntStateOf(0)
        }
        Row(
            Modifier.fillMaxWidth()
                .onSizeChanged {
                    roomTabsViewportPx = it.width
                }
                .horizontalScroll(roomTabsScroll)
        ) {
            JamSlidingPills(
                labels = tabs.map { tab ->
                    when (tab) {
                        JamRoomTab.QUEUE ->
                            "Cola (${state.playback.queue.size})"
                        JamRoomTab.CHAT ->
                            "Chat (${state.chat.size})"
                        JamRoomTab.PEOPLE ->
                            "En sala (${state.participants.size})"
                        JamRoomTab.DJ -> "DJ"
                        JamRoomTab.DIAGNOSTIC -> "Diagnóstico"
                    }
                },
                selectedIndex = tabs.indexOf(roomTab)
                    .coerceAtLeast(0),
                onSelect = { onRoomTab(tabs[it]) },
                scrollState = roomTabsScroll,
                autoScrollTo = tabs.indexOf(roomTab)
                    .takeIf { it >= 0 },
                autoScrollViewportWidthPx =
                    roomTabsViewportPx.takeIf { it > 0 }
            )
        }
        Spacer(Modifier.height(4.dp))
    }
}

/**
 * Cita con barra del tema a la izquierda: nombre del citado en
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
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.height(IntrinsicSize.Min)
    ) {
        Box(
            Modifier.width(3.dp).fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(scheme.primary)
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

/**
 * Al abrir el teclado en el chat, si estabas abajo, el
 * último mensaje se queda a la vista sobre el compositor
 * (la lista se acorta al subir el campo); si estabas
 * leyendo arriba, no se mueve nada. El inset se observa
 * con snapshotFlow para no recomponer la sala en cada
 * frame de la animación del teclado. En PC el inset IME
 * es cero y esto nunca dispara.
 */
@Composable
private fun JamChatImeAutoScroll(
    chatSize: Int,
    statusItemCount: Int,
    chatListState: LazyListState,
    active: Boolean
) {
    val density = LocalDensity.current
    // WindowInsets.ime es un getter @Composable: se lee aquí,
    // en contexto composable, y el objeto (snapshot) se observa
    // dentro de snapshotFlow sin recomponer.
    val imeInsets = WindowInsets.ime
    val latestChatSize by rememberUpdatedState(chatSize)
    val latestStatusCount by
        rememberUpdatedState(statusItemCount)
    LaunchedEffect(active, chatListState) {
        if (!active) return@LaunchedEffect
        snapshotFlow {
            imeInsets.getBottom(density) > 0
        }.distinctUntilChanged().collect { imeOpen ->
            if (!imeOpen || latestChatSize == 0) {
                return@collect
            }
            val info = chatListState.layoutInfo
            val lastVisible = info.visibleItemsInfo
                .lastOrNull()?.index ?: 0
            if (info.totalItemsCount == 0 ||
                lastVisible >= info.totalItemsCount - 4
            ) {
                // Espera a que el teclado termine de subir
                // y la lista de acortarse antes de fijar
                // el final.
                delay(280)
                if (latestChatSize > 0) {
                    chatListState.scrollToItem(
                        latestStatusCount +
                            latestChatSize - 1
                    )
                }
            }
        }
    }
}

/**
 * Etiqueta «está escribiendo»: uno con nombre, dos o más
 * sin nombres, como pidió Dahel. Expirados fuera.
 */
private fun jamTypingLabel(state: RadioJamState): String? {
    val now = SystemDates.monotonicMs()
    val users = state.typingUsers.filter {
        it.expiresAtMs > now && it.id != state.selfId
    }
    return when {
        users.isEmpty() -> null
        users.size == 1 ->
            "${users.first().name} está escribiendo…"
        else -> "Varias personas están escribiendo…"
    }
}

/**
 * Al llegar arriba del chat se pide la página anterior
 * del historial (solo tras haber estado abajo una vez,
 * para no pedirla en el primer pintado antes del scroll
 * inicial al último mensaje).
 */
@Composable
private fun JamChatPaginationEffect(
    state: RadioJamState,
    controller: RadioJamController,
    chatListState: LazyListState,
    statusItemCount: Int,
    active: Boolean
) {
    val latestState by rememberUpdatedState(state)
    LaunchedEffect(active, chatListState) {
        if (!active) return@LaunchedEffect
        var seenBottom = false
        snapshotFlow {
            val info = chatListState.layoutInfo
            Triple(
                info.visibleItemsInfo.firstOrNull()?.index
                    ?: 0,
                info.visibleItemsInfo.lastOrNull()?.index
                    ?: 0,
                info.totalItemsCount
            )
        }.distinctUntilChanged()
            .collect { (first, last, total) ->
                if (total > 0 && last >= total - 4) {
                    seenBottom = true
                }
                if (seenBottom && total > 0 &&
                    first <= statusItemCount + 2 &&
                    latestState.chatHasMore &&
                    !latestState.chatLoadingOlder
                ) {
                    controller.requestOlderChat()
                }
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
    chatCooldownLeftSec: Long,
    typingLabel: String? = null,
    onSend: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth()
            .background(scheme.surface)
            // El teclado empuja el compositor (y la lista se
            // acorta): nunca tapa el campo ni el último
            // mensaje. Inset IME COMPLETO, sin excluir la
            // barra de navegación: excluyéndola, en el
            // teléfono de Dahel el borde inferior del campo
            // y el botón de enviar quedaban escondidos bajo
            // el teclado por justo esa altura. Si sobra un
            // hueco de barra de gestos sobre el teclado, es
            // preferible a un campo cortado. En PC es no-op.
            .windowInsetsPadding(WindowInsets.ime)
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Fila de altura fija sobre el campo: la lista no
        // salta cuando alguien empieza o deja de escribir.
        Box(
            Modifier.fillMaxWidth().height(20.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Text(
                typingLabel ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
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
                    AuralIcon(
                        AuralIcons.Close, "Cancelar respuesta",
                        tint = scheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        if (chatCooldownLeftSec > 0L) {
            Text(
                "Espera $chatCooldownLeftSec s para seguir escribiendo.",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
            Spacer(Modifier.height(6.dp))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuralTextField(
                value = chatText,
                onValueChange = onChatTextChange,
                placeholder = "Escribe en el chat",
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            val canSend = chatText.isNotBlank() &&
                chatCooldownLeftSec <= 0L
            IconButton(
                enabled = canSend,
                onClick = onSend,
                modifier = Modifier.size(52.dp)
                    .clip(CircleShape)
                    .background(
                        if (canSend) {
                            scheme.primary
                        } else {
                            scheme.surfaceContainerHigh
                        }
                    )
            ) {
                AuralIcon(
                    AuralIcons.Send, "Enviar",
                    tint = if (canSend) {
                        scheme.onPrimary
                    } else {
                        scheme.onSurfaceVariant
                            .copy(alpha = 0.5f)
                    },
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

/**
 * Pausa local del oyente, misma en Radio y en Jam: quien
 * no manda pausa solo en su teléfono y al reanudar vuelve
 * al directo. Un solo botón que cambia de estado, misma
 * forma que el play/pausa de quien manda (círculo primary
 * de 64 dp): sonando, pausa; en pausa local, play con
 * «Volver al directo» al lado. Sin etiqueta de estado: el
 * botón ya dice lo que pasa al tocarlo. Quien manda no lo
 * ve: su pausa se difunde con los controles de siempre.
 * En PC sin audio tampoco se pinta, para no prometer una
 * pausa que no suena ni calla nada. Con la sala en pausa
 * y sin pausa local no hay botón: el play lo manda otro
 * y la línea de estado ya lo dice.
 */
@Composable
private fun JamLocalPauseSlot(
    state: RadioJamState,
    playbackSupported: Boolean,
    onPauseLocally: () -> Unit,
    onResumeLive: () -> Unit
) {
    if (!playbackSupported) return
    val paused = state.localPaused
    // En pausa local se ve «Volver al directo» también si
    // mandas (pausa del temporizador); pausar en local
    // sigue siendo solo del oyente.
    if (!paused && !state.canPauseLocally) return
    if (!paused &&
        !((state.playback.isPlaying ||
            state.playback.pendingStart != null) &&
            state.playback.track != null)
    ) {
        return
    }
    val scheme = MaterialTheme.colorScheme
    Spacer(Modifier.height(10.dp))
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = if (paused) {
                onResumeLive
            } else {
                onPauseLocally
            },
            modifier = Modifier.size(64.dp)
                .clip(CircleShape)
                .background(scheme.primary)
        ) {
            // Cargando: solo la carga pequeña, sin el
            // símbolo play/pausa montado debajo.
            if (!paused && jamAudioLoading(
                    state, playbackSupported
                )
            ) {
                AuralLoadingIndicator(
                    Modifier.size(30.dp),
                    color = scheme.onPrimary
                )
            } else {
                AuralIcon(
                    if (paused) {
                        AuralIcons.Play
                    } else {
                        AuralIcons.Pause
                    },
                    contentDescription = if (paused) {
                        "Volver al directo"
                    } else {
                        "Pausar en tu teléfono"
                    },
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
        if (paused) {
            Spacer(Modifier.width(12.dp))
            Text(
                "Volver al directo",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable { onResumeLive() }
                    .padding(vertical = 8.dp)
            )
        }
    }
}

/**
 * Aviso de estado flotante sobre el contenido, fuera de la
 * lista: no empuja la cola ni el chat al aparecer. Si no
 * hay aviso, el «Conectando/Reconectando» va en el mismo
 * sitio como chip discreto. En la pestaña Chat sube por
 * encima del compositor. Contraste automático con
 * inverseSurface/inverseOnSurface en claro y oscuro.
 */
@Composable
private fun JamNoticeOverlay(
    state: RadioJamState,
    chatVisible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val scheme = MaterialTheme.colorScheme
    val notice = state.notice
    val connecting = state.connection ==
        JamConnection.RECONNECTING ||
        state.connection == JamConnection.CONNECTING
    if (notice == null && !connecting) return
    Box(
        modifier
            .fillMaxWidth()
            .padding(
                start = 16.dp, end = 16.dp,
                bottom = if (chatVisible) 92.dp else 16.dp
            )
    ) {
        if (notice != null) {
            Row(
                Modifier.fillMaxWidth()
                    .shadow(
                        elevation = 8.dp,
                        shape = RoundedCornerShape(16.dp)
                    )
                    .clip(RoundedCornerShape(16.dp))
                    .background(scheme.inverseSurface)
                    .padding(
                        start = 16.dp, end = 4.dp,
                        top = 8.dp, bottom = 8.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    notice,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.inverseOnSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    AuralIcon(
                        AuralIcons.Close, "Cerrar aviso",
                        tint = scheme.inverseOnSurface
                    )
                }
            }
        } else {
            Row(
                Modifier
                    .shadow(
                        elevation = 6.dp,
                        shape = RoundedCornerShape(999.dp)
                    )
                    .clip(RoundedCornerShape(999.dp))
                    .background(scheme.surfaceContainerHigh)
                    .padding(
                        horizontal = 16.dp, vertical = 10.dp
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuralLoadingIndicator(
                    Modifier.size(18.dp),
                    color = scheme.primary
                )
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
                    color = scheme.onSurface
                )
            }
        }
    }
}

/** Avisos fijos de la lista (sin servidor, PC). */
private fun LazyListScope.jamStatusItems(
    state: RadioJamState,
    scheme: ColorScheme,
    configured: Boolean,
    playbackSupported: Boolean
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
}

/**
 * Lobby «Salas Jam» por apartados (2026-12-15, captura de
 * Dahel: todo mezclado en una columna con tres botones
 * primarios seguidos). Arriba el nombre; debajo, dos
 * apartados separados con su aire —Jam en línea y Jam
 * local—, cada uno con su crear/unirse, sus campos y UNA
 * sola acción principal. Los selectores van suaves
 * (primaryContainer) para que el único rojo de cada
 * apartado sea su botón. En local, unirse es tocar la
 * sala en «Cerca de ti» y teclear el código de
 * confirmación del anfitrión; QR/invitación pegada queda
 * de respaldo discreto.
 */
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
    onNameConfirmed: (String) -> Unit,
    localJoin: Boolean = false,
    onLocalJoinChange: (Boolean) -> Unit = {},
    localInvite: String = "",
    onLocalInviteChange: (String) -> Unit = {},
    onCreateLocalJam: ((String, String, String) -> Unit)? = null,
    onJoinLocalJam: ((String, String) -> Unit)? = null,
    localRoomName: String = "",
    onLocalRoomNameChange: (String) -> Unit = {},
    localCreateMode: String = "collaborative",
    onLocalCreateModeChange: (String) -> Unit = {},
    nearbyLocalRooms: List<LocalJamNearbyRoom> = emptyList(),
    onJoinNearbyLocalJam:
        ((LocalJamNearbyRoom, String, String) -> Unit)? = null,
    localTab: Boolean = false,
    onLocalTabChange: (Boolean) -> Unit = {},
    onScanLocalJamQr: ((String) -> Unit)? = null
) {
    // Nombre visible: fila discreta, sin tarjeta ni título.
    item(key = "name") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            JamAvatar(
                name.ifBlank { "?" },
                state.profileAvatar
            )
            Spacer(Modifier.width(12.dp))
            AuralTextField(
                value = name,
                onValueChange = { onNameChange(it) },
                placeholder = "Tu nombre en la sala",
                modifier = Modifier.weight(1f)
            )
        }
    }

    val localAvailable = onCreateLocalJam != null &&
        onJoinLocalJam != null
    // Dos pills arriba: «Jam online» y «Jam local». Cada
    // una muestra solo la información de ese Jam.
    if (localAvailable) {
        item(key = "lobby-pills") {
            // Highlight que se desliza a la pill pulsada,
            // etiquetas quietas.
            JamSlidingPills(
                labels = listOf(
                    "Aural Party online", "Aural Party local"
                ),
                selectedIndex = if (localTab) 1 else 0,
                onSelect = { onLocalTabChange(it == 1) },
                equalWeight = true,
                minHeight = 48.dp
            )
        }
    }

    // Estaciones siempre abiertas (en Android viven
    // fijas en Emisoras; aquí solo en PC).
    if (showStations && !localTab) {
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
                    AuralLoadingIndicator(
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

    // Pill Jam online: crear o entrar con código.
    if (!localTab || !localAvailable) {
    item(key = "lobby-online") {
        JamCard {
            JamSectionTitle(
                title = if (localAvailable) {
                    "Con internet"
                } else {
                    "Aural Party en línea"
                },
                subtitle = "Estéis donde estéis"
            )
            Spacer(Modifier.height(16.dp))
            JamSlidingPills(
                labels = listOf("Crear sala", "Unirme"),
                selectedIndex = if (lobbyJoin) 1 else 0,
                onSelect = { onLobbyJoinChange(it == 1) },
                equalWeight = true,
                onCard = true
            )
            Spacer(Modifier.height(16.dp))
            if (!lobbyJoin) {
                AuralTextField(
                    value = roomName,
                    onValueChange = { onRoomNameChange(it) },
                    placeholder = "Nombre de la sala",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(12.dp))
                JamSlidingPills(
                    labels = listOf(
                        "Colaborativa", "Solo anfitrión"
                    ),
                    selectedIndex = if (
                        createMode == "host_only"
                    ) {
                        1
                    } else {
                        0
                    },
                    onSelect = { index ->
                        onCreateModeChange(
                            if (index == 1) {
                                "host_only"
                            } else {
                                "collaborative"
                            }
                        )
                    },
                    icons = listOf(
                        AuralIcons.People, AuralIcons.Crown
                    ),
                    equalWeight = true,
                    onCard = true
                )
                Text(
                    if (createMode == "collaborative") {
                        "Todos pueden añadir canciones."
                    } else {
                        "Solo tú decides qué suena."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 4.dp, top = 8.dp, bottom = 16.dp
                    )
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
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        "Crear sala",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                AuralTextField(
                    value = joinCode,
                    onValueChange = { onJoinCodeChange(it) },
                    placeholder = "Código o enlace de invitación",
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    enabled = configured &&
                        joinCode.isNotBlank(),
                    onClick = {
                        onNameConfirmed(
                            name.trim().ifBlank { "Invitado" }
                        )
                        val joinLocal = onJoinLocalJam
                        if (joinLocal != null &&
                            parseLocalJamInvite(joinCode) != null
                        ) {
                            // Pegó una invitación local en el
                            // campo de internet: va a su camino.
                            joinLocal(joinCode, name)
                        } else {
                            controller.joinRoom(
                                extractJamCode(joinCode), name
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    Text(
                        "Unirme",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }

    }

    // Pill Jam local: mismo lugar, sin internet. Solo
    // donde la plataforma la ofrece (Android). Campos
    // propios: nada se comparte con la pill online.
    val createLocalJam = onCreateLocalJam
    val joinLocalJam = onJoinLocalJam
    if (localTab && createLocalJam != null &&
        joinLocalJam != null
    ) {
        item(key = "local-jam") {
            JamCard {
                JamSectionTitle(
                    title = "Mismo lugar",
                    subtitle = "Sin internet, en la misma WiFi"
                )
                Spacer(Modifier.height(16.dp))
                JamSlidingPills(
                    labels = listOf("Crear sala", "Unirme"),
                    selectedIndex = if (localJoin) 1 else 0,
                    onSelect = { onLocalJoinChange(it == 1) },
                    equalWeight = true,
                    onCard = true
                )
                Spacer(Modifier.height(16.dp))
                if (!localJoin) {
                    AuralTextField(
                        value = localRoomName,
                        onValueChange = onLocalRoomNameChange,
                        placeholder = "Nombre de la sala",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(12.dp))
                    JamSlidingPills(
                        labels = listOf(
                            "Colaborativa", "Solo anfitrión"
                        ),
                        selectedIndex = if (
                            localCreateMode == "host_only"
                        ) {
                            1
                        } else {
                            0
                        },
                        onSelect = { index ->
                            onLocalCreateModeChange(
                                if (index == 1) {
                                    "host_only"
                                } else {
                                    "collaborative"
                                }
                            )
                        },
                        icons = listOf(
                            AuralIcons.People, AuralIcons.Crown
                        ),
                        equalWeight = true,
                        onCard = true
                    )
                    Text(
                        "Tu teléfono hace de anfitrión y la " +
                            "sala aparecerá sola en los " +
                            "teléfonos de tu WiFi o de tu " +
                            "punto de acceso.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            start = 4.dp, top = 8.dp,
                            bottom = 16.dp
                        )
                    )
                    Button(
                        onClick = {
                            onNameConfirmed(
                                name.trim().ifBlank { "Invitado" }
                            )
                            createLocalJam(
                                localRoomName, localCreateMode,
                                name
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                            .heightIn(min = 52.dp)
                    ) {
                        Text(
                            "Crear sala",
                            style = MaterialTheme.typography
                                .labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else {
                    LocalJamNearbyJoin(
                        scheme = scheme,
                        rooms = nearbyLocalRooms,
                        localInvite = localInvite,
                        onLocalInviteChange =
                            onLocalInviteChange,
                        onJoinNearby = { room, pin ->
                            onNameConfirmed(
                                name.trim().ifBlank { "Invitado" }
                            )
                            onJoinNearbyLocalJam?.invoke(
                                room, pin, name
                            )
                        },
                        onJoinInvite = {
                            onNameConfirmed(
                                name.trim().ifBlank { "Invitado" }
                            )
                            joinLocalJam(localInvite, name)
                        },
                        onScanQr = onScanLocalJamQr?.let { scan ->
                            {
                                onNameConfirmed(
                                    name.trim()
                                        .ifBlank { "Invitado" }
                                )
                                scan(name)
                            }
                        }
                    )
                }
            }
        }
    }
}

/** Título de apartado del lobby: nombre y una línea, sin
 *  texto explicativo de más. */
@Composable
private fun JamSectionTitle(title: String, subtitle: String) {
    val scheme = MaterialTheme.colorScheme
    Column {
        Text(
            title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        Text(
            subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp)
        )
    }
}

/**
 * Unirse en local sin teclear IP ni puerto: salas vistas en
 * la red, tocar una y teclear el código de confirmación de
 * 4 cifras del anfitrión. El respaldo QR/invitación pegada
 * vive plegado debajo, discreto.
 */
@Composable
private fun LocalJamNearbyJoin(
    scheme: ColorScheme,
    rooms: List<LocalJamNearbyRoom>,
    localInvite: String,
    onLocalInviteChange: (String) -> Unit,
    onJoinNearby: (LocalJamNearbyRoom, String) -> Unit,
    onJoinInvite: () -> Unit,
    onScanQr: (() -> Unit)? = null
) {
    var selectedKey by remember { mutableStateOf<String?>(null) }
    var pin by remember { mutableStateOf("") }
    var showManual by remember { mutableStateOf(false) }
    val selected = rooms.firstOrNull { it.key == selectedKey }

    // Escáner dentro de la app: apuntar al QR del
    // anfitrión y entrar, sin salir a la cámara del
    // sistema. El permiso se pide solo al tocarlo.
    if (onScanQr != null) {
        OutlinedButton(
            onClick = onScanQr,
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            AuralIcon(
                AuralIcons.QrCode,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                "Escanear QR del anfitrión",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
        Spacer(Modifier.height(16.dp))
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
            "Cerca de ti",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        AuralLoadingIndicator(Modifier.size(16.dp))
    }
    Spacer(Modifier.height(10.dp))
    if (rooms.isEmpty()) {
        Text(
            "Buscando salas en tu red… Debes estar en la " +
                "misma WiFi que el anfitrión o conectado " +
                "a su punto de acceso.",
            style = MaterialTheme.typography.bodyMedium,
            color = scheme.onSurfaceVariant
        )
    } else {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            for (room in rooms) {
                val isSelected = room.key == selectedKey
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(scheme.surfaceContainerHigh)
                        .border(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                scheme.primary
                            } else {
                                scheme.outlineVariant
                            },
                            shape = RoundedCornerShape(16.dp)
                        )
                        .clickable {
                            selectedKey = room.key
                            pin = ""
                        }
                        .padding(
                            horizontal = 14.dp, vertical = 12.dp
                        )
                ) {
                    JamAvatar(
                        room.hostName.ifBlank { room.roomName }
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            room.roomName,
                            style = MaterialTheme.typography
                                .titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = scheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            buildString {
                                if (room.hostName.isNotBlank()) {
                                    append("de ")
                                    append(room.hostName)
                                    append(" · ")
                                }
                                append(room.listeners)
                                append(" en sala")
                                append(" · ")
                                append(room.host)
                                val short = room.fingerprint
                                    ?.let {
                                        shortLocalJamFingerprint(
                                            it
                                        )
                                    }
                                if (short != null) {
                                    append(" · huella ")
                                    append(short)
                                }
                            },
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (isSelected) {
                        AuralIcon(
                            AuralIcons.Check,
                            contentDescription = null,
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
    if (selected != null) {
        Spacer(Modifier.height(16.dp))
        AuralTextField(
            value = pin,
            onValueChange = { input ->
                pin = input.filter { it.isDigit() }.take(4)
            },
            placeholder = "Código de confirmación",
            modifier = Modifier.fillMaxWidth(),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                imeAction = ImeAction.Done
            )
        )
        Text(
            buildString {
                append("Las 4 cifras que enseña la ")
                append("pantalla del anfitrión")
                val short = selected.fingerprint?.let {
                    shortLocalJamFingerprint(it)
                }
                if (short != null) {
                    append(". Comprueba que esa pantalla ")
                    append("enseña la huella ")
                    append(short)
                    append(" y que es «")
                    append(selected.roomName)
                    append("» de ")
                    append(
                        selected.hostName
                            .ifBlank { selected.host }
                    )
                    append("; si no coincide, no entres: ")
                    append("puede ser otra sala haciéndose ")
                    append("pasar por ella")
                }
                append(".")
            },
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = 4.dp, top = 8.dp, bottom = 16.dp
            )
        )
        Button(
            enabled = pin.length == 4,
            onClick = { onJoinNearby(selected, pin) },
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(
                "Unirme a «${selected.roomName}»",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    Spacer(Modifier.height(8.dp))
    TextButton(
        onClick = { showManual = !showManual },
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            if (showManual) {
                "Ocultar invitación"
            } else {
                "¿No aparece? Pega la invitación"
            },
            style = MaterialTheme.typography.labelLarge
        )
    }
    if (showManual) {
        AuralTextField(
            value = localInvite,
            onValueChange = onLocalInviteChange,
            placeholder = "Invitación del anfitrión",
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            "Pega aquí la invitación que te pasen.",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant,
            modifier = Modifier.padding(
                start = 4.dp, top = 8.dp, bottom = 12.dp
            )
        )
        OutlinedButton(
            enabled = localInvite.isNotBlank(),
            onClick = onJoinInvite,
            modifier = Modifier.fillMaxWidth()
                .heightIn(min = 52.dp)
        ) {
            Text(
                "Unirme con la invitación",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/**
 * Cola compartida: en Radio es «Siguiente en la radio» y de
 * solo lectura para todos (el DJ edita la lista en su
 * pestaña); en Jam se añade/gestiona según modo y rol.
 * Añadir vive aquí y solo aquí: vacío centrado con un botón
 * primario, o + circular junto al título si ya hay cola.
 *
 * Fila (mismo lenguaje Jam/Radio): miniatura, título hasta
 * 2 líneas, artista·duración y «por X» en su línea solo en
 * Jam. SIN números de posición. Quien manda en Jam tiene
 * además asa de arrastre (=) y X a la derecha: arrastrar
 * reordena el espejo local y updateQueue sale al soltar
 * (ver JamRoomView); la X quita al instante en local y
 * manda updateQueue por la puerta. Oyente y radio: sin asa
 * ni X. Tocar la fila la pone ahora solo quien manda; el
 * asa y la X consumen su propio gesto y no la ponen.
 */
private fun LazyListScope.jamQueueTab(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController,
    stationView: Boolean,
    displayQueue: List<JamTrack>,
    queueKeys: List<Long>,
    reorderState: ReorderableLazyListState?,
    onSearchMode: (JamSearchMode) -> Unit,
    onCopy: (String) -> Unit = {}
) {
    val queue = displayQueue
    val canAdd = !stationView && state.canAddToQueue
    val canManage = !stationView && state.canControl &&
        reorderState != null
    item(key = "queue-head") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (stationView) {
                    "Siguiente en la radio"
                } else {
                    "Siguiente en la cola"
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            if (canAdd && queue.isNotEmpty()) {
                IconButton(
                    onClick = {
                        onSearchMode(JamSearchMode.ADD_QUEUE)
                    },
                    modifier = Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                ) {
                    AuralIcon(
                        AuralIcons.Plus, "Añadir canciones",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
    if (queue.isEmpty()) {
        item(key = "queue-empty") {
            Column(
                Modifier.fillMaxWidth()
                    .padding(vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuralIcon(
                    AuralIcons.MusicNote, null,
                    tint = scheme.onSurfaceVariant
                        .copy(alpha = 0.55f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(12.dp))
                Text(
                    "La cola está vacía",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    textAlign = TextAlign.Center
                )
                if (canAdd) {
                    Spacer(Modifier.height(16.dp))
                    Button(
                        onClick = {
                            onSearchMode(JamSearchMode.ADD_QUEUE)
                        },
                        modifier = Modifier.heightIn(min = 52.dp),
                        contentPadding = PaddingValues(
                            horizontal = 24.dp, vertical = 12.dp
                        )
                    ) {
                        Text(
                            "Añadir canciones",
                            style = MaterialTheme.typography
                                .labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                } else if (!stationView) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "El anfitrión añade las canciones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
    itemsIndexed(
        queue,
        key = { index, track ->
            if (reorderState != null) {
                // Misma llave que ReorderableItem, como la
                // cola normal: la librería empareja por ella.
                queueKeys.getOrElse(index) {
                    -(index + 1).toLong()
                }
            } else {
                "queue-$index-${track.id}"
            }
        }
    ) { index, track ->
        if (canManage && reorderState != null) {
            ReorderableItem(
                reorderState,
                key = queueKeys.getOrElse(index) {
                    -(index + 1).toLong()
                }
            ) { isDragging ->
                JamTrackRow(
                    track = track,
                    onClick = {
                        controller.playTrackNow(track)
                    },
                    showSuggestedBy = true,
                    titleMaxLines = 2,
                    isDragging = isDragging,
                    dragHandleModifier =
                        Modifier.draggableHandle(),
                    onRemove = {
                        controller.updateQueue(
                            queue.filterIndexed { i, _ ->
                                i != index
                            }
                        )
                    }
                )
            }
        } else {
            JamTrackRow(
                track = track,
                // Sin mando (oyente) o en radio: solo lectura,
                // sin toque que ponga ahora, sin asa ni X.
                // «por X» sí en Jam.
                onClick = null,
                showSuggestedBy = !stationView,
                titleMaxLines = 2
            )
        }
    }
}

/** Chat con avatar, agrupado, cita teal e icono responder. */
private fun LazyListScope.jamChatTab(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController,
    onReplyTo: (JamChatMessage) -> Unit
) {
    if (state.chat.isEmpty()) {
        item(key = "chat-empty") {
            Column(
                Modifier.fillMaxWidth()
                    .padding(vertical = 32.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuralIcon(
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
        // Llave estable por id: al anteponer historial la
        // lista no salta de sitio.
        key = { _, message -> "chat-${message.id}" }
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
                top = if (index == 0) {
                    0.dp
                } else if (grouped) {
                    2.dp
                } else {
                    14.dp
                }
            ),
            verticalAlignment = Alignment.Bottom
        ) {
            if (!mine) {
                if (grouped) {
                    Spacer(Modifier.width(36.dp))
                } else {
                    JamAvatar(
                        displayName,
                        state.participants.firstOrNull {
                            it.id == message.userId
                        }?.avatar ?: if (mine) {
                            state.profileAvatar
                        } else {
                            null
                        }
                    )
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
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                Column(
                    Modifier.weight(1f, fill = false)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            if (mine) {
                                scheme.primaryContainer
                            } else {
                                scheme.surfaceContainerLow
                            }
                        )
                        .padding(
                            horizontal = 12.dp, vertical = 9.dp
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
                    // Responder es el icono al lado de la
                    // burbuja, no tocar el mensaje.
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = { onReplyTo(message) },
                        modifier = Modifier.size(40.dp)
                            .clip(CircleShape)
                            .background(
                                scheme.surfaceContainerLow
                            )
                    ) {
                        AuralIcon(
                            AuralIcons.Reply, "Responder",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (state.adminAuthed &&
                    state.room?.isStation == true &&
                    !message.pending
                ) {
                    var confirmDelete by remember(message.id) {
                        mutableStateOf(false)
                    }
                    Spacer(Modifier.width(6.dp))
                    IconButton(
                        onClick = { confirmDelete = true },
                        modifier = Modifier.size(40.dp)
                            .clip(CircleShape)
                            .background(
                                scheme.surfaceContainerLow
                            )
                    ) {
                        AuralIcon(
                            AuralIcons.Trash,
                            "Borrar mensaje",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    if (confirmDelete) {
                        AlertDialog(
                            onDismissRequest = {
                                confirmDelete = false
                            },
                            title = {
                                Text("Borrar mensaje")
                            },
                            text = {
                                Text(
                                    "Se borra del historial " +
                                        "de la emisora para " +
                                        "todos."
                                )
                            },
                            confirmButton = {
                                TextButton(
                                    onClick = {
                                        confirmDelete = false
                                        controller
                                            .deleteChatMessage(
                                                message.id
                                            )
                                    }
                                ) { Text("Borrar") }
                            },
                            dismissButton = {
                                TextButton(
                                    onClick = {
                                        confirmDelete = false
                                    }
                                ) { Text("Cancelar") }
                            }
                        )
                    }
                }
                }
                if (message.pending) {
                    Text(
                        "Enviando…",
                        style = MaterialTheme.typography
                            .labelSmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(
                            horizontal = 4.dp, vertical = 2.dp
                        )
                    )
                }
            }
            if (mine) {
                Spacer(Modifier.width(8.dp))
                if (grouped) {
                    Spacer(Modifier.width(36.dp))
                } else {
                    JamAvatar(
                        displayName,
                        state.participants.firstOrNull {
                            it.id == message.userId
                        }?.avatar ?: if (mine) {
                            state.profileAvatar
                        } else {
                            null
                        }
                    )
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
    // Modo de la sala: lo cambia el anfitrión aquí, en En sala;
    // el resto solo lo lee en la línea de la cabecera.
    val room = state.room
    if (state.isHost && room != null && !room.isStation) {
        item(key = "room-mode") {
            Column {
                JamSlidingPills(
                    labels = listOf(
                        "Colaborativa", "Solo anfitrión"
                    ),
                    selectedIndex = if (
                        room.isCollaborative
                    ) {
                        0
                    } else {
                        1
                    },
                    onSelect = { index ->
                        controller.changeRoomMode(
                            if (index == 1) {
                                "host_only"
                            } else {
                                "collaborative"
                            }
                        )
                    },
                    icons = listOf(
                        AuralIcons.People, AuralIcons.Crown
                    ),
                    equalWeight = true
                )
                Text(
                    if (room.isCollaborative) {
                        "Todos pueden añadir canciones a la cola."
                    } else {
                        "Solo tú decides qué suena."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(
                        start = 4.dp, top = 8.dp
                    )
                )
            }
        }
    }
    if (state.canControl && room != null && !room.isStation) {
        item(key = "room-code-refresh") {
            var confirmRefresh by remember {
                mutableStateOf(false)
            }
            Column(
                Modifier.padding(
                    horizontal = 4.dp, vertical = 6.dp
                )
            ) {
                TextButton(
                    onClick = { confirmRefresh = true }
                ) {
                    Text("Refrescar código de acceso")
                }
                Text(
                    if (state.isLocal) {
                        "El código de 4 cifras cambia al " +
                            "instante: quien tenga el " +
                            "anterior no podrá entrar. " +
                            "Los que ya están dentro " +
                            "siguen dentro."
                    } else {
                        "La sala pasa a un código nuevo " +
                            "y el anterior deja de servir " +
                            "para entrar. Los que ya " +
                            "están dentro siguen dentro; " +
                            "comparte el código nuevo " +
                            "con quien quieras invitar."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
            if (confirmRefresh) {
                AlertDialog(
                    onDismissRequest = {
                        confirmRefresh = false
                    },
                    title = {
                        Text("Refrescar código de acceso")
                    },
                    text = {
                        Text(
                            "El código anterior dejará de " +
                                "servir para entrar a la " +
                                "sala. ¿Seguir?"
                        )
                    },
                    confirmButton = {
                        TextButton(
                            onClick = {
                                confirmRefresh = false
                                controller.refreshRoomCode()
                            }
                        ) { Text("Refrescar") }
                    },
                    dismissButton = {
                        TextButton(
                            onClick = {
                                confirmRefresh = false
                            }
                        ) { Text("Cancelar") }
                    }
                )
            }
        }
    }
    itemsIndexed(
        state.participants,
        key = { index, person ->
            "person-$index-${person.id}"
        }
    ) { _, person ->
        // Cada persona es su tarjeta y sus únicas opciones
        // viven dentro de ella, agrupadas con icono: co-
        // anfitrión y expulsar. Nada de botones sueltos
        // fuera ni de otras opciones de usuario en la lista.
        var confirmKick by remember(person.id) {
            mutableStateOf(false)
        }
        val isSelf = person.id == state.selfId
        val inStation = state.room?.isStation == true
        // Roles como hasta ahora: nombrar/quitar co-anfitrión
        // solo el anfitrión; expulsar, quien manda (anfitrión
        // o co-anfitrión en Party, DJ admin en estación).
        // Nunca sobre uno mismo ni sobre el anfitrión.
        val canToggleCohost = !isSelf && state.isHost &&
            !person.isHost && !inStation
        val canKick = !isSelf && !person.isHost &&
            ((state.canControl && !inStation) ||
                (state.adminAuthed && inStation))
        JamCard {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                JamAvatar(person.name, person.avatar)
                Spacer(Modifier.width(10.dp))
                Text(
                    person.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (state.playback.pendingStart != null) {
                    if (person.id in state.startReadyIds) {
                        AuralIcon(
                            AuralIcons.Check,
                            "Listo",
                            tint = scheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        AuralLoadingIndicator(
                            Modifier.size(18.dp),
                            color = scheme.primary,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                }
                when {
                    person.isHost -> JamBadge("ANFITRIÓN")
                    person.isCohost ->
                        JamBadge("CO-ANFITRIÓN")
                    person.role == "admin" -> JamBadge("DJ")
                }
                if (person.muted) {
                    Spacer(Modifier.width(6.dp))
                    JamBadge("SILENCIADO")
                }
            }
            if (canToggleCohost || canKick) {
                Spacer(Modifier.height(12.dp))
                Row(
                    horizontalArrangement =
                        Arrangement.spacedBy(8.dp)
                ) {
                    if (canToggleCohost) {
                        JamPersonAction(
                            label = if (person.isCohost) {
                                "Quitar co-anfitrión"
                            } else {
                                "Hacer co-anfitrión"
                            },
                            icon = AuralIcons.Crown,
                            containerColor = if (
                                person.isCohost
                            ) {
                                scheme.primary
                            } else {
                                scheme.primaryContainer
                            },
                            contentColor = if (
                                person.isCohost
                            ) {
                                scheme.onPrimary
                            } else {
                                scheme.onPrimaryContainer
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            if (person.isCohost) {
                                controller.revokeCohost(
                                    person.id
                                )
                            } else {
                                controller.grantCohost(
                                    person.id
                                )
                            }
                        }
                    }
                    if (canKick) {
                        JamPersonAction(
                            label = "Expulsar",
                            icon = AuralIcons.Exit,
                            containerColor =
                                scheme.errorContainer,
                            contentColor =
                                scheme.onErrorContainer,
                            modifier = Modifier.weight(1f)
                        ) {
                            // En estación el DJ expulsaba al
                            // toque, como hasta ahora; en
                            // Party se conserva la
                            // confirmación existente.
                            if (inStation) {
                                controller.adminModerate(
                                    "kick", person.id
                                )
                            } else {
                                confirmKick = true
                            }
                        }
                    }
                }
            }
        }
        if (confirmKick) {
            AlertDialog(
                onDismissRequest = { confirmKick = false },
                title = {
                    Text("Expulsar a " + person.name)
                },
                text = {
                    Text(
                        "Saldrá de la sala con " +
                            "un aviso y no podrá " +
                            "volver a entrar " +
                            "mientras esta sala " +
                            "siga viva."
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            confirmKick = false
                            controller.kickUser(person.id)
                        }
                    ) { Text("Expulsar") }
                },
                dismissButton = {
                    TextButton(
                        onClick = { confirmKick = false }
                    ) { Text("Cancelar") }
                }
            )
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
    onSearchMode: (JamSearchMode) -> Unit,
    // Espejo arrastrable de la lista en edición y su
    // estado de arrastre, mismo gesto que la cola Party
    // (ver JamRadioView): asa (=) a la derecha y un solo
    // stationPlaylistReorder al soltar.
    displayList: List<JamTrack>,
    reorderState: ReorderableLazyListState
) {
    item(key = "admin") {
        JamCard {
            Text(
                "Emisora · DJ",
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
                AuralTextField(
                    value = adminKey,
                    onValueChange = { onAdminKeyChange(it) },
                    placeholder = "Clave de admin",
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
                            controller.requestStationLists()
                            controller
                                .requestStationPlaylist()
                        },
                        modifier = Modifier.weight(1f)
                    ) { Text("Recargar listas") }
                }
            }
        }
    }
    // Listas guardadas + editor: SOLO tras admin_auth.
    if (state.adminAuthed) {
        item(key = "station-lists") {
            JamStationListsCard(state, scheme, controller)
        }
        item(key = "station-import") {
            JamStationImportCard(state, scheme, controller)
        }
        item(key = "station-chat-admin") {
            JamStationChatCard(state, scheme, controller)
        }
        item(key = "station-list-title") {
            Row(
                verticalAlignment =
                    Alignment.CenterVertically
            ) {
                Text(
                    "Canciones de «" +
                        (state.stationLists.firstOrNull {
                            it.id ==
                                state.editingStationListId
                        }?.name ?: "Principal") +
                        "» (${state.stationList.size})",
                    style = MaterialTheme.typography
                        .titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = scheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = {
                        onSearchMode(JamSearchMode.STATION_ADD)
                    },
                    modifier = Modifier.size(40.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                ) {
                    AuralIcon(
                        AuralIcons.Plus, "Añadir a la estación",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
        item(key = "station-list-note") {
            Text(
                if (
                    state.editingStationListId != null &&
                    state.editingStationListId ==
                    state.activeStationListId
                ) {
                    "Está en el aire: los cambios aplican " +
                        "desde la siguiente canción."
                } else {
                    "Borrador: no suena hasta que la " +
                        "apliques desde arriba."
                },
                style = MaterialTheme.typography
                    .bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        itemsIndexed(
            displayList,
            key = { _, track ->
                // Misma llave que ReorderableItem: la
                // librería empareja por ella. En la lista
                // DJ no hay videoId repetido (el servidor
                // lo valida), así que el id basta.
                "station-list-${track.id}"
            }
        ) { index, track ->
            ReorderableItem(
                reorderState,
                key = "station-list-${track.id}"
            ) { isDragging ->
                JamTrackRow(
                    track = track,
                    index = index,
                    isDragging = isDragging,
                    dragHandleModifier =
                        Modifier.draggableHandle(),
                    trailing = {
                        IconButton(
                            onClick = {
                                controller
                                    .stationPlaylistRemove(
                                        track.id
                                    )
                            }
                        ) {
                            AuralIcon(
                                AuralIcons.Trash,
                                "Quitar de la lista",
                                tint = scheme
                                    .onSurfaceVariant,
                                modifier =
                                    Modifier.size(20.dp)
                            )
                        }
                    }
                )
            }
        }
    }
}


/**
 * Importar lista pegando texto (solo admin): vista previa
 * con conteo y errores por línea antes de aplicar de
 * golpe, añadiendo al final o reemplazando la lista en
 * edición. Formato, una canción por línea:
 * videoId | título | artista | duración_segundos | portada
 */
@Composable
private fun JamStationImportCard(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController
) {
    var open by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var replace by remember { mutableStateOf(false) }
    val preview = remember(
        text, replace, state.stationList
    ) {
        parseStationImport(
            text,
            state.stationList.map { it.id }.toSet(),
            replace
        )
    }
    JamCard {
        Text(
            "Importar lista",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Pega una lista entera y entra de golpe en " +
                "la lista en edición, sin añadir una a una. " +
                "Una canción por línea: videoId | título | " +
                "artista | duración en segundos | portada " +
                "(la portada es opcional).",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        Button(
            onClick = { open = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Pegar lista") }
    }
    if (open) {
        AlertDialog(
            onDismissRequest = { open = false },
            title = { Text("Importar lista") },
            text = {
                Column(
                    Modifier.heightIn(max = 520.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    AuralTextField(
                        value = text,
                        onValueChange = { text = it },
                        placeholder =
                            "videoId | título | artista | 214",
                        minLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    JamSlidingPills(
                        labels = listOf(
                            "Añadir al final", "Reemplazar"
                        ),
                        selectedIndex = if (replace) 1 else 0,
                        onSelect = { replace = it == 1 },
                        equalWeight = true
                    )
                    Spacer(Modifier.height(10.dp))
                    Text(
                        if (text.isBlank()) {
                            "Pega la lista y aquí ves qué " +
                                "entra y qué se salta."
                        } else {
                            "Entran ${preview.tracks.size}, " +
                                "se saltan " +
                                "${preview.errors.size}."
                        },
                        style = MaterialTheme.typography
                            .bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    preview.errors.take(8).forEach { error ->
                        Text(
                            error,
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 4.dp)
                        )
                    }
                    if (preview.errors.size > 8) {
                        Text(
                            "…y ${preview.errors.size - 8} " +
                                "saltos más.",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = scheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(top = 4.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = preview.tracks.isNotEmpty(),
                    onClick = {
                        controller.stationPlaylistImport(
                            preview.tracks, replace
                        )
                        open = false
                        text = ""
                    }
                ) {
                    Text(
                        "Importar ${preview.tracks.size}"
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { open = false }) {
                    Text("Cancelar")
                }
            }
        )
    }
}

/**
 * Administración del chat de la emisora (solo admin):
 * limpiar todo de golpe. Borrar un mensaje suelto sigue
 * en el propio chat, con su papelera; en ambos casos el
 * mensaje desaparece para todos, sin dejar rastro.
 */
@Composable
private fun JamStationChatCard(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController
) {
    var confirmClear by remember { mutableStateOf(false) }
    JamCard {
        Text(
            "Chat de la emisora",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = scheme.onSurface
        )
        Spacer(Modifier.height(6.dp))
        Text(
            "Borra un mensaje desde el propio chat o " +
                "limpia la conversación entera aquí. Lo " +
                "borrado desaparece para todos, sin " +
                "«mensaje eliminado».",
            style = MaterialTheme.typography.bodySmall,
            color = scheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = { confirmClear = true },
            modifier = Modifier.fillMaxWidth()
        ) { Text("Limpiar el chat") }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text("Limpiar el chat") },
            text = {
                Text(
                    "Se borra todo el historial de esta " +
                        "emisora para todos. No se puede " +
                        "deshacer."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmClear = false
                        controller.clearStationChat()
                    }
                ) { Text("Limpiar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirmClear = false }
                ) { Text("Cancelar") }
            }
        )
    }
}

/**
 * Listas DJ guardadas de la estación: selector con
 * insignia «En el aire», Nueva/Renombrar/Borrar y la
 * acción primaria Aplicar (desde la siguiente, sin
 * cortar) con su corte explícito «Aplicar ahora».
 * Editar una lista no es estar en el aire.
 */
@Composable
private fun JamStationListsCard(
    state: RadioJamState,
    scheme: ColorScheme,
    controller: RadioJamController
) {
    var createOpen by remember { mutableStateOf(false) }
    var createName by remember { mutableStateOf("") }
    var createCopy by remember { mutableStateOf(true) }
    var renameTarget by remember {
        mutableStateOf<JamStationList?>(null)
    }
    var renameName by remember { mutableStateOf("") }
    var deleteTarget by remember {
        mutableStateOf<JamStationList?>(null)
    }
    var activateNowTarget by remember {
        mutableStateOf<JamStationList?>(null)
    }
    JamCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                "Listas de la estación",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                onClick = {
                    createName = ""
                    createCopy = true
                    createOpen = true
                }
            ) {
                AuralIcon(
                    AuralIcons.Plus, null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text("Nueva")
            }
        }
        if (state.stationLists.isEmpty()) {
            Text(
                "Cargando listas…",
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant
            )
        }
        state.stationLists.forEach { list ->
            val editing =
                list.id == state.editingStationListId
            Column(
                Modifier.fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        if (editing) {
                            scheme.primaryContainer
                        } else {
                            scheme.surfaceContainerLow
                        }
                    )
                    .border(
                        width = 1.dp,
                        color = if (editing) {
                            scheme.primary
                        } else {
                            scheme.outlineVariant
                        },
                        shape = RoundedCornerShape(14.dp)
                    )
                    .clickable {
                        if (!editing) {
                            controller
                                .selectStationList(list.id)
                        }
                    }
                    .padding(
                        horizontal = 12.dp, vertical = 10.dp
                    )
            ) {
                Row(
                    verticalAlignment =
                        Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Row(
                            verticalAlignment =
                                Alignment.CenterVertically
                        ) {
                            Text(
                                list.name,
                                style = MaterialTheme
                                    .typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = if (editing) {
                                    scheme
                                        .onPrimaryContainer
                                } else {
                                    scheme.onSurface
                                },
                                maxLines = 1,
                                overflow =
                                    TextOverflow.Ellipsis,
                                modifier =
                                    Modifier.weight(1f, false)
                            )
                            if (list.active) {
                                Spacer(Modifier.width(8.dp))
                                JamBadge("EN EL AIRE")
                            }
                        }
                        Text(
                            "${list.trackCount} canciones" +
                                if (editing) {
                                    " · editando"
                                } else {
                                    ""
                                },
                            style = MaterialTheme
                                .typography.bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
                    IconButton(
                        onClick = {
                            renameTarget = list
                            renameName = list.name
                        },
                        modifier = Modifier.size(40.dp)
                    ) {
                        AuralIcon(
                            AuralIcons.Pencil,
                            "Renombrar lista",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    IconButton(
                        onClick = { deleteTarget = list },
                        enabled = !list.active,
                        modifier = Modifier.size(40.dp)
                    ) {
                        AuralIcon(
                            AuralIcons.Trash,
                            "Borrar lista",
                            tint = if (list.active) {
                                scheme.onSurfaceVariant
                                    .copy(alpha = 0.3f)
                            } else {
                                scheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                if (editing && !list.active) {
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(
                            onClick = {
                                controller
                                    .activateStationList(
                                        list.id, now = false
                                    )
                            },
                            enabled = list.trackCount > 0,
                            modifier = Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                        ) {
                            AuralIcon(
                                AuralIcons.Play, null,
                                modifier =
                                    Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text("Aplicar")
                        }
                        Spacer(Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = {
                                activateNowTarget = list
                            },
                            enabled = list.trackCount > 0,
                            modifier = Modifier.weight(1f)
                                .heightIn(min = 48.dp)
                        ) { Text("Aplicar ahora") }
                    }
                    Text(
                        "Aplicar no corta la que suena: " +
                            "la siguiente ya sale de " +
                            "esta lista.",
                        style = MaterialTheme
                            .typography.bodySmall,
                        color = scheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 6.dp)
                    )
                }
            }
        }
    }
    if (createOpen) {
        AlertDialog(
            onDismissRequest = { createOpen = false },
            title = { Text("Nueva lista") },
            text = {
                Column {
                    AuralTextField(
                        value = createName,
                        onValueChange = { createName = it },
                        placeholder = "Nombre de la lista",
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    JamSlidingPills(
                        labels = listOf(
                            "Copiar la que suena", "Desde cero"
                        ),
                        selectedIndex = if (createCopy) 0 else 1,
                        onSelect = { createCopy = it == 0 },
                        equalWeight = true
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = createName.isNotBlank(),
                    onClick = {
                        createOpen = false
                        controller.createStationList(
                            createName, createCopy
                        )
                    }
                ) { Text("Crear") }
            },
            dismissButton = {
                TextButton(
                    onClick = { createOpen = false }
                ) { Text("Cancelar") }
            }
        )
    }
    renameTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Renombrar lista") },
            text = {
                AuralTextField(
                    value = renameName,
                    onValueChange = { renameName = it },
                    placeholder = "Nombre de la lista",
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renameName.isNotBlank(),
                    onClick = {
                        renameTarget = null
                        controller.renameStationList(
                            list.id, renameName
                        )
                    }
                ) { Text("Guardar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { renameTarget = null }
                ) { Text("Cancelar") }
            }
        )
    }
    deleteTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Borrar «${list.name}»") },
            text = {
                Text(
                    "Se borra la lista guardada con sus " +
                        "${list.trackCount} canciones. " +
                        "La que suena no se toca."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        controller.deleteStationList(list.id)
                    }
                ) { Text("Borrar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { deleteTarget = null }
                ) { Text("Cancelar") }
            }
        )
    }
    activateNowTarget?.let { list ->
        AlertDialog(
            onDismissRequest = { activateNowTarget = null },
            title = { Text("Aplicar ahora") },
            text = {
                Text(
                    "Corta la canción que suena y empieza " +
                        "«${list.name}» desde la primera, " +
                        "para todos los oyentes."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        activateNowTarget = null
                        controller.activateStationList(
                            list.id, now = true
                        )
                    }
                ) { Text("Cortar y aplicar") }
            },
            dismissButton = {
                TextButton(
                    onClick = { activateNowTarget = null }
                ) { Text("Cancelar") }
            }
        )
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
                "Camino", diag.connectionPath ?: "—"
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
                "${diag.positionMs} ms"
            )
            JamDiagnosticRow(
                "Esperada",
                "${diag.expectedMs} ms"
            )
            JamDiagnosticRow(
                "Deriva",
                "${if (diag.driftMs > 0) "+" else ""}" +
                    "${diag.driftMs} ms"
            )
            JamDiagnosticRow(
                "Reloj",
                "offset ${diag.clockOffsetMs} ms" +
                    (diag.bestRttMs?.let {
                        " · RTT $it ms"
                    } ?: "")
            )
            JamDiagnosticRow(
                "Velocidad sync",
                "x${diag.syncSpeed}"
            )
            JamDiagnosticRow(
                "Normalización",
                (diag.normalizeBranch ?: "—") +
                    (diag.trackSource?.let {
                        " · fuente $it"
                    } ?: "")
            )
            JamDiagnosticRow(
                "Ancla del anfitrión",
                diag.anchorAgeMs?.let {
                    "hace $it ms"
                } ?: "sin ancla"
            )
            JamDiagnosticRow(
                "Buffer",
                "${diag.bufferedMs} ms"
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
                "Prefetch siguiente",
                diag.prefetchInfo ?: "—"
            )
            JamDiagnosticRow(
                "Última acción",
                diag.lastAction ?: "—"
            )
            diag.lastRoomAction?.let { roomAction ->
                JamDiagnosticRow(
                    "Última acción de sala",
                    roomAction
                )
            }
            JamDiagnosticRow(
                "Último error",
                diag.lastError ?: "—"
            )
        }
}
}

/**
 * Modal del QR Jam local: se abre desde el icono del
 * header, nunca está siempre visible en la sala.
 */
@Composable
private fun LocalJamQrDialog(
    inviteText: String,
    pin: String?,
    qrText: String?,
    onCopy: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                "QR de tu Aural Party local",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                horizontalAlignment =
                    Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                JamQrCode(
                    text = qrText ?: inviteText,
                    modifier = Modifier.size(240.dp)
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    "Que lo escaneen desde Aural en la " +
                        "misma WiFi: entra directo, sin " +
                        "teclear el código.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (pin != null) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        pin,
                        style = MaterialTheme.typography
                            .titleLarge.copy(
                                fontFamily = FontFamily.Monospace,
                                letterSpacing = 6.sp
                            ),
                        fontWeight = FontWeight.Bold,
                        color = scheme.primary
                    )
                }
            }
        },
        confirmButton = {
            TextButton(onClick = { onCopy(inviteText) }) {
                Text(
                    "Copiar invitación",
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(
                    "Cerrar",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    )
}

@Composable
private fun JamHeader(
    title: String,
    subtitle: String,
    live: Boolean,
    onBack: () -> Unit,
    onLeave: (() -> Unit)?,
    // Solo sala Jam: código protagonista copiable y compartir.
    // En Radio quedan null: sin código ni invitar.
    roomCode: String? = null,
    onCopyCode: (() -> Unit)? = null,
    onShareInvite: (() -> Unit)? = null,
    // Solo Jam local anfitrión: código de 4 dígitos e
    // icono QR en el sitio del código largo.
    localPin: String? = null,
    onShowQr: (() -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    // Mesh contenido en su caja: mismo fondo ambiental del Now
    // Playing (NowPlayingAmbientBackground, con su velo del tema
    // para que el texto se lea), recortado a la cabecera para que
    // no se salga de su zona ni invada el contenido.
    Box(
        Modifier.fillMaxWidth()
            .height(
                if (roomCode != null || localPin != null) {
                    112.dp
                } else {
                    84.dp
                }
            )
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
            Modifier.fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                AuralIcon(
                    AuralIcons.ArrowBack, "Volver",
                    tint = scheme.onBackground
                )
            }
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        title,
                        style = MaterialTheme.typography.titleLarge,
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
                if (localPin != null) {
                    Row(
                        verticalAlignment =
                            Alignment.CenterVertically
                    ) {
                        Text(
                            localPin,
                            style = MaterialTheme.typography
                                .titleMedium.copy(
                                    fontFamily =
                                        FontFamily.Monospace,
                                    letterSpacing = 6.sp
                                ),
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            maxLines = 1,
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable {
                                    onCopyCode?.invoke()
                                }
                                .padding(vertical = 2.dp)
                        )
                        if (onShowQr != null) {
                            IconButton(
                                onClick = onShowQr,
                                modifier = Modifier.size(40.dp)
                            ) {
                                AuralIcon(
                                    AuralIcons.QrCode,
                                    "Ver QR de la sala",
                                    tint = scheme.onSurface,
                                    modifier = Modifier
                                        .size(22.dp)
                                )
                            }
                        }
                    }
                }
                if (roomCode != null) {
                    // El código manda en la cabecera Jam: grande,
                    // monoespaciado con tracking ancho, y tocarlo
                    // (o su icono) lo copia.
                    Row(
                        Modifier.clip(RoundedCornerShape(8.dp))
                            .clickable { onCopyCode?.invoke() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            roomCode,
                            style = MaterialTheme.typography
                                .titleMedium.copy(
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 3.sp
                                ),
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            maxLines = 1
                        )
                        Spacer(Modifier.width(8.dp))
                        AuralIcon(
                            AuralIcons.Copy, "Copiar código",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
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
            if (onShareInvite != null) {
                IconButton(onClick = onShareInvite) {
                    AuralIcon(
                        AuralIcons.Share, "Invitar a la sala",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
            if (onLeave != null) {
                // Salir visible de un vistazo sin ser botón
                // primario: pill con superficie y borde, texto
                // en negrita e icono de puerta. Mismo
                // componente en Jam y en Radio (cabecera
                // compartida), legible sobre el mesh en claro
                // y oscuro porque la pill lleva su fondo.
                val leaveInteraction = remember {
                    MutableInteractionSource()
                }
                Row(
                    Modifier.jamPressScale(leaveInteraction, 0.94f)
                        .clip(RoundedCornerShape(999.dp))
                        .background(scheme.surfaceContainerLow)
                        .border(
                            width = 1.dp,
                            color = scheme.outlineVariant,
                            shape = RoundedCornerShape(999.dp)
                        )
                        .clickable(
                            interactionSource = leaveInteraction,
                            indication = LocalIndication.current
                        ) { onLeave() }
                        .padding(
                            horizontal = 12.dp, vertical = 8.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AuralIcon(
                        AuralIcons.Exit, contentDescription = null,
                        tint = scheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Salir",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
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
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(8.dp).clip(CircleShape)
                .background(scheme.primary)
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
        // Superficie sin borde: jerarquía por espacio y color.
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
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

/**
 * ¿La pista de la sala aún no suena en ESTE teléfono?
 * Estado real del diagnóstico (tick de 500 ms del
 * controlador), sin temporizadores: la sala dice que suena,
 * no hay pausa local y el reproductor local todavía no está
 * «sonando» con esa pista (resolviendo: aún no es la pista
 * local o loadingVideoId puesto; bufferizando; o queriendo
 * sonar sin audio). En PC sin audio no se finge carga: se
 * pinta el progreso del directo como hasta ahora. Con la
 * sala en pausa o en pausa local tampoco: ahí la barra es
 * la posición real y quien manda conserva su seek.
 */
private fun jamAudioLoading(
    state: RadioJamState,
    playbackSupported: Boolean
): Boolean {
    val track = state.playback.track ?: return false
    // Espera Jam: estado de carga, nunca barra avanzada.
    if (state.playback.pendingStart != null) {
        return playbackSupported && !state.localPaused
    }
    if (!playbackSupported || !state.playback.isPlaying ||
        state.localPaused
    ) {
        return false
    }
    val diagnostic = state.diagnostic
    if (diagnostic.playerState == "sonando" &&
        diagnostic.localVideoId == track.id
    ) {
        return false
    }
    return diagnostic.loadingVideoId == track.id ||
        diagnostic.localVideoId != track.id ||
        diagnostic.playerState == "cargando" ||
        diagnostic.playerState ==
            "quiere sonar, sin audio aún" ||
        diagnostic.playerState == "idle/sin preparar"
}

/**
 * Reproductor de la sala expandido o contraído a mini-barra,
 * con el botón contraer/expandir arriba a la derecha en
 * todas las pestañas. La animación es de tamaño+fundido a
 * ritmo de pantalla (AnimatedContent), sin recomponer la
 * pantalla por frame: solo se anima esta caja.
 */
@Composable
private fun JamPlayerArea(
    state: RadioJamState,
    expectedMs: Long,
    collapsed: Boolean,
    onToggleCollapsed: () -> Unit,
    sliderThumb: (@Composable () -> Unit)? = null,
    sliderTrack: (@Composable (Float) -> Unit)? = null,
    stationView: Boolean = false,
    playbackSupported: Boolean = true,
    onPauseLocally: () -> Unit = {},
    onResumeLive: () -> Unit = {},
    onPlayPause: () -> Unit,
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onPlayQueue: () -> Unit,
    onSeek: (Long) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Box(Modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = collapsed,
            transitionSpec = {
                ContentTransform(
                    targetContentEnter =
                        fadeIn(tween(durationMillis = 200)) +
                            expandVertically(
                                animationSpec = tween(
                                    durationMillis = 280,
                                    easing = FastOutSlowInEasing
                                ),
                                expandFrom = Alignment.Top
                            ),
                    initialContentExit =
                        fadeOut(tween(durationMillis = 140)) +
                            shrinkVertically(
                                animationSpec = tween(
                                    durationMillis = 280,
                                    easing = FastOutSlowInEasing
                                ),
                                shrinkTowards = Alignment.Top
                            ),
                    sizeTransform = SizeTransform(clip = true)
                )
            },
            label = "jam-reproductor-contraer"
        ) { collapsedNow ->
            if (collapsedNow) {
                JamMiniPlayer(
                    state = state,
                    playbackSupported = playbackSupported,
                    onPauseLocally = onPauseLocally,
                    onResumeLive = onResumeLive,
                    onPlayPause = onPlayPause
                )
            } else {
                JamNowPlaying(
                    state = state,
                    expectedMs = expectedMs,
                    stationView = stationView,
                    playbackSupported = playbackSupported,
                    onPauseLocally = onPauseLocally,
                    onResumeLive = onResumeLive,
                    onPlayPause = onPlayPause,
                    onSkipPrevious = onSkipPrevious,
                    onSkipNext = onSkipNext,
                    onPlayQueue = onPlayQueue,
                    onSeek = onSeek,
                    sliderThumb = sliderThumb,
                    sliderTrack = sliderTrack
                )
            }
        }
        IconButton(
            onClick = onToggleCollapsed,
            modifier = Modifier
                .align(
                    if (collapsed) {
                        Alignment.CenterEnd
                    } else {
                        Alignment.TopEnd
                    }
                )
                .padding(end = 6.dp, top = 6.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(scheme.surfaceContainerHigh)
        ) {
            AuralIcon(
                if (collapsed) {
                    AuralIcons.ChevronDown
                } else {
                    AuralIcons.ChevronUp
                },
                contentDescription = if (collapsed) {
                    "Expandir reproductor"
                } else {
                    "Contraer reproductor"
                },
                tint = scheme.onSurface,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/**
 * Mini-barra del reproductor contraído: portada, título y
 * play/pausa según rol (quien manda manda a la sala; oyente
 * pausa en su teléfono o vuelve al directo, como en el
 * reproductor grande). El hueco de la derecha es del botón
 * expandir. Cargando se dice y se gira, sin barra avanzada.
 */
@Composable
private fun JamMiniPlayer(
    state: RadioJamState,
    playbackSupported: Boolean,
    onPauseLocally: () -> Unit,
    onResumeLive: () -> Unit,
    onPlayPause: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val track = state.playback.track
    val loadingAudio = jamAudioLoading(state, playbackSupported)
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(scheme.surfaceContainerLow)
            .padding(
                start = 10.dp, end = 52.dp,
                top = 10.dp, bottom = 10.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CoverArt(
            bitmap = rememberUrlImage(track?.coverUrl),
            modifier = Modifier.size(44.dp),
            cornerRadius = 10.dp
        )
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track?.title?.ifBlank { "Sin título" }
                    ?: "Nada sonando todavía",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                when {
                    state.playback.pendingStart != null ->
                        "Esperando a que todos estén listos…"
                    loadingAudio -> "Cargando…"
                    state.localPaused ->
                        "En pausa en tu teléfono"
                    track == null -> "La sala está en silencio"
                    !state.playback.isPlaying -> "En pausa"
                    else -> track.artist.ifBlank { "En directo" }
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        // Play/pausa según rol, solo si hay algo que mandar
        // o pausar: sin pista o con la sala en pausa siendo
        // oyente no se promete un botón que no hace nada.
        val miniAction: Pair<ImageVector, () -> Unit>? = when {
            track == null -> null
            state.localPaused && playbackSupported ->
                AuralIcons.Play to onResumeLive
            state.canControl -> (
                if (state.playback.isPlaying ||
                    state.playback.pendingStart != null
                ) {
                    AuralIcons.Pause
                } else {
                    AuralIcons.Play
                }
                ) to onPlayPause
            !playbackSupported -> null
            state.localPaused -> AuralIcons.Play to onResumeLive
            state.playback.isPlaying ->
                AuralIcons.Pause to onPauseLocally
            else -> null
        }
        if (miniAction != null) {
            Spacer(Modifier.width(8.dp))
            IconButton(
                onClick = miniAction.second,
                modifier = Modifier.size(48.dp)
                    .clip(CircleShape)
                    .background(scheme.primary)
            ) {
                // Cargando: la carga va dentro del botón,
                // pequeña y sin símbolo montado debajo.
                if (loadingAudio) {
                    AuralLoadingIndicator(
                        Modifier.size(22.dp),
                        color = scheme.onPrimary
                    )
                } else AuralIcon(
                    miniAction.first,
                    contentDescription = when {
                        state.localPaused ->
                            "Volver al directo"
                        state.canControl &&
                            (state.playback.isPlaying ||
                                state.playback
                                    .pendingStart != null) ->
                            "Pausar"
                        state.canControl -> "Reproducir"
                        else -> "Pausar en tu teléfono"
                    },
                    tint = scheme.onPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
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
    onSkipPrevious: () -> Unit,
    onSkipNext: () -> Unit,
    onPlayQueue: () -> Unit,
    onSeek: (Long) -> Unit,
    sliderThumb: (@Composable () -> Unit)? = null,
    sliderTrack: (@Composable (Float) -> Unit)? = null
) {
    val scheme = MaterialTheme.colorScheme
    val track = state.playback.track
    JamCard {
        if (track == null) {
            // Nada sonando: una línea y, solo si hay cola y
            // quien mira manda, «Reproducir la cola» (deshabilitado
            // no se muestra). Añadir vive en la pestaña Cola.
            Text(
                "Nada sonando todavía",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                // Hueco del botón contraer de la esquina.
                modifier = Modifier.padding(end = 44.dp)
            )
            val queueSize = state.playback.queue.size
            val line = when {
                stationView ->
                    "La estación está cargando la siguiente canción."
                queueSize > 0 && state.canControl -> null
                queueSize > 0 ->
                    "La cola está lista; el anfitrión la reproduce."
                else -> null
            }
            if (line != null) {
                Spacer(Modifier.height(6.dp))
                Text(
                    line,
                    style = MaterialTheme.typography.bodyMedium,
                    color = scheme.onSurfaceVariant
                )
            }
            if (!stationView && state.canControl &&
                queueSize > 0
            ) {
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onPlayQueue,
                    modifier = Modifier.fillMaxWidth()
                        .heightIn(min = 52.dp)
                ) {
                    AuralIcon(
                        AuralIcons.Play,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        "Reproducir la cola",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold
                    )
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
        Row(
            // Hueco del botón contraer de la esquina.
            Modifier.padding(end = 44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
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
                if (!stationView) {
                    track.suggestedBy?.let { by ->
                        Text(
                            "Sugerida por $by",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = scheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
        if (state.playback.pendingStart != null &&
            !state.localPaused
        ) {
            Spacer(Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                AuralLoadingIndicator(
                    Modifier.size(18.dp),
                    color = scheme.primary,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "Esperando a que todos estén listos…" +
                        if (state.startExpectedCount > 0) {
                            " (${state.startReadyIds.size}" +
                                "/${state.startExpectedCount})"
                        } else {
                            ""
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        val duration = track.durationMs
        val loadingAudio =
            jamAudioLoading(state, playbackSupported)
        if (loadingAudio) {
            // Aún no suena en este teléfono: estado de carga
            // en vez de una barra ya avanzada que confunde
            // (entrar a la radio a mitad de canción o cambiar
            // de pista). Sin seek sobre una barra falsa: en
            // cuanto hay audio vuelve el progreso real y,
            // para quien manda, su slider.
            if (sliderTrack != null) {
                // En carga, solo la telaraña (Doomsday): crece
                // en bucle sin barra genérica encima.
                val webTransition =
                    rememberInfiniteTransition(
                        label = "cargaTelaranha"
                    )
                val webFraction by webTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 1f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(
                            durationMillis = 1_400,
                            easing = LinearEasing
                        ),
                        repeatMode = RepeatMode.Restart
                    ),
                    label = "cargaTelaranhaFraccion"
                )
                sliderTrack(webFraction)
            } else {
                LinearProgressIndicator(
                    modifier = Modifier.fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = scheme.primary,
                    trackColor = scheme.surfaceVariant
                )
            }
            Spacer(Modifier.height(6.dp))
            Row {
                Text(
                    if (state.playback.pendingStart !=
                        null
                    ) {
                        "Preparando…"
                    } else {
                        "Cargando…"
                    },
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
        } else if (state.canControl) {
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
                    if (sliderThumb != null) {
                        sliderThumb()
                    } else Box(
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
                    if (sliderTrack != null) {
                        sliderTrack(fraction)
                    } else Box(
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
            if (sliderTrack != null) {
                // La misma pista temática, sin pulgar.
                sliderTrack(fraction)
            } else Box(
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
        if (!loadingAudio) {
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
        }
        if (state.canControl) {
            // Anterior / play-pausa / siguiente, con cuerpo:
            // play central en círculo primary de 64 dp y
            // anterior/siguiente en círculos de 56 dp. Fuera
            // la nota musical: poner una canción ahora es
            // tocarla en la cola. Anterior atenuado si no hay
            // anterior ni llevas más de 3 s (reinicio).
            val canPrevious = expectedMs > 3_000L ||
                state.hasPreviousTrack ||
                (stationView &&
                    state.activeStationList.size > 1 &&
                    state.activeStationList
                        .any { it.id == track.id })
            Spacer(Modifier.height(8.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement =
                    Arrangement.spacedBy(
                        20.dp, Alignment.CenterHorizontally
                    ),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onSkipPrevious,
                    enabled = canPrevious,
                    modifier = Modifier.size(56.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                ) {
                    AuralIcon(
                        AuralIcons.SkipPrevious, "Anterior",
                        tint = if (canPrevious) {
                            scheme.onSurface
                        } else {
                            scheme.onSurface.copy(alpha = 0.35f)
                        },
                        modifier = Modifier.size(30.dp)
                    )
                }
                IconButton(
                    onClick = onPlayPause,
                    modifier = Modifier.size(64.dp)
                        .clip(CircleShape)
                        .background(scheme.primary)
                ) {
                    // Cargando: solo la carga pequeña, sin
                    // play/pausa montado debajo; el botón
                    // sigue respondiendo igual.
                    if (loadingAudio) {
                        AuralLoadingIndicator(
                            Modifier.size(30.dp),
                            color = scheme.onPrimary
                        )
                    } else AuralIcon(
                        if (state.playback.isPlaying ||
                            state.playback.pendingStart !=
                                null
                        ) {
                            AuralIcons.Pause
                        } else {
                            AuralIcons.Play
                        },
                        contentDescription = if (
                            state.playback.isPlaying ||
                            state.playback.pendingStart !=
                                null
                        ) {
                            "Pausar"
                        } else {
                            "Reproducir"
                        },
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(34.dp)
                    )
                }
                IconButton(
                    onClick = onSkipNext,
                    modifier = Modifier.size(56.dp)
                        .clip(CircleShape)
                        .background(scheme.surfaceContainerHigh)
                ) {
                    AuralIcon(
                        AuralIcons.SkipNext, "Siguiente",
                        tint = scheme.onSurface,
                        modifier = Modifier.size(30.dp)
                    )
                }
            }
        } else {
            // Oyente de radio o de sala (también colaborativa:
            // añade a la cola, pero la reproducción la manda
            // otro). Sin salto; su pausa es solo local.
            // En pausa local no hay línea de estado: el
            // botón de abajo ya dice «Volver al directo» y
            // afirmar el directo sería mentira.
            if (!state.localPaused) {
                Text(
                    when {
                        state.playback.pendingStart !=
                            null ->
                            "Esperando a que todos " +
                                "estén listos…"
                        loadingAudio ->
                            "Cargando el directo…"
                        state.playback.isPlaying ->
                            "Estás en directo."
                        stationView ->
                            "La radio está en pausa."
                        else ->
                            "La sala está en pausa."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = scheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }
            JamLocalPauseSlot(
                state = state,
                playbackSupported = playbackSupported,
                onPauseLocally = onPauseLocally,
                onResumeLive = onResumeLive
            )
        }
    }
}

/** Avatar de sala: foto de perfil si la persona la
 *  compartió; si no (o cliente viejo), su inicial. */
@Composable
private fun JamAvatar(name: String, avatar: String? = null) {
    val scheme = MaterialTheme.colorScheme
    val bitmap = remember(avatar) {
        avatar?.let { decodeAvatarDataUrl(it) }
    }
    Box(
        Modifier.size(36.dp).clip(CircleShape)
            .background(scheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Text(
                name.trim().firstOrNull()?.uppercase() ?: "?",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = scheme.onPrimaryContainer
            )
        }
    }
}

/** Decodifica el avatar data URL (JPEG chico, tope
 *  validado antes) sin librerías nuevas. */
private fun decodeAvatarDataUrl(
    dataUrl: String
): androidx.compose.ui.graphics.ImageBitmap? {
    val prefix = "data:image/jpeg;base64,"
    if (!dataUrl.startsWith(prefix) ||
        dataUrl.length > 8192
    ) {
        return null
    }
    val encoded = dataUrl.substring(prefix.length)
    val table = IntArray(128) { -1 }
    val alphabet =
        "ABCDEFGHIJKLMNOPQRSTUVWXYZ" +
            "abcdefghijklmnopqrstuvwxyz0123456789+/"
    alphabet.forEachIndexed { index, char ->
        table[char.code] = index
    }
    val bytes = mutableListOf<Byte>()
    var buffer = 0
    var bits = 0
    for (char in encoded) {
        if (char == '=') break
        if (char.code >= 128 || table[char.code] < 0) {
            return null
        }
        buffer = (buffer shl 6) or table[char.code]
        bits += 6
        if (bits >= 8) {
            bits -= 8
            bytes.add(((buffer shr bits) and 0xFF).toByte())
        }
    }
    if (bytes.isEmpty() || bytes.size > 6144) return null
    return runCatching {
        decodeImageBitmap(bytes.toByteArray(), 96)
    }.getOrNull()
}

@Composable
private fun JamPersonChip(
    person: JamParticipant,
    isSelf: Boolean,
    waitingStart: Boolean = false,
    startReady: Boolean = false
) {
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
        JamAvatar(person.name, person.avatar)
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
        if (waitingStart) {
            Spacer(Modifier.width(8.dp))
            if (startReady) {
                AuralIcon(
                    AuralIcons.Check, "Listo",
                    tint = scheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            } else {
                AuralLoadingIndicator(
                    Modifier.size(16.dp),
                    color = scheme.primary,
                )
            }
        }
    }
}

/**
 * Buscador online de la sala. Añadir a la cola y a la estación
 * es multiselección: tocar marca/desmarca sin cerrar, la marca
 * sobrevive a otra búsqueda (se guardan las pistas completas
 * en orden de marcado) y la barra inferior confirma con
 * «Añadir N». Poner una canción ahora es tocarla en la cola.
 * Busca solo al escribir (debounce corto) o con la tecla buscar.
 */
@Composable
private fun JamSearchDialog(
    title: String,
    searchTracks: suspend (String) -> List<JamTrack>,
    onDismiss: () -> Unit,
    onPickMany: (List<JamTrack>) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var query by remember { mutableStateOf("") }
    var results by remember {
        mutableStateOf<List<JamTrack>>(emptyList())
    }
    var searching by remember { mutableStateOf(false) }
    var searched by remember { mutableStateOf(false) }
    var selected by remember {
        mutableStateOf<List<JamTrack>>(emptyList())
    }
    val scope = rememberCoroutineScope()

    suspend fun runSearch(raw: String) {
        val q = raw.trim()
        if (q.isBlank()) return
        searching = true
        searched = true
        val found = runCatching {
            searchTracks(q)
        }.getOrDefault(emptyList())
        // Si ya se escribió otra cosa, este resultado es viejo.
        if (q == query.trim()) {
            results = found
            searching = false
        }
    }

    LaunchedEffect(query) {
        if (query.isBlank()) {
            results = emptyList()
            searched = false
            searching = false
            return@LaunchedEffect
        }
        delay(350L)
        runSearch(query)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column {
                AuralTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = "Canción o artista",
                    leadingIcon = AuralIcons.Search,
                    keyboardOptions = KeyboardOptions(
                        imeAction = ImeAction.Search
                    ),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            scope.launch { runSearch(query) }
                        }
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(Modifier.height(10.dp))
                if (searching) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AuralLoadingIndicator(
                            Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Buscando en línea…",
                            color = scheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                } else if (searched && results.isEmpty()) {
                    Text(
                        "Sin resultados. Prueba con otro nombre o " +
                            "revisa tu conexión.",
                        color = scheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                }
                LazyColumn(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 320.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    itemsIndexed(
                        results,
                        key = { index, track ->
                            "search-$index-${track.id}"
                        }
                    ) { _, track ->
                        val isSelected =
                            selected.any { it.id == track.id }
                        JamTrackRow(
                            track = track,
                            selected = isSelected,
                            titleMaxLines = 2,
                            onClick = {
                                selected = if (isSelected) {
                                    selected.filter {
                                        it.id != track.id
                                    }
                                } else {
                                    selected + track
                                }
                            }
                        )
                    }
                }
                Spacer(Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancelar")
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        enabled = selected.isNotEmpty(),
                        onClick = { onPickMany(selected) },
                        modifier = Modifier.weight(1f)
                            .heightIn(min = 52.dp)
                    ) {
                        Text(
                            "Añadir ${selected.size}",
                            style = MaterialTheme.typography
                                .labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {}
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

/**
 * QR de la invitación local (codificador propio, ver QrCode):
 * fondo blanco y módulos negros siempre, con zona tranquila,
 * para que cualquier cámara lo lea en claro y en oscuro.
 */
@Composable
private fun JamQrCode(text: String, modifier: Modifier = Modifier) {
    val matrix = remember(text) { qrCodeMatrix(text) }
    Box(
        modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White)
            .padding(12.dp)
    ) {
        if (matrix != null) {
            Canvas(Modifier.fillMaxSize()) {
                val cell = size.minDimension / matrix.size
                for (y in 0 until matrix.size) {
                    for (x in 0 until matrix.size) {
                        if (matrix.isDark(x, y)) {
                            drawRect(
                                color = Color.Black,
                                topLeft = Offset(
                                    x * cell, y * cell
                                ),
                                size = Size(cell, cell)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun JamCard(content: @Composable () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    // Superficie sin borde: el reproductor fijo y los bloques
    // se separan por espacio y color, no con tarjetas.
    Column(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(scheme.surfaceContainerLow)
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
 * Acción de usuario dentro de su tarjeta en En sala:
 * píldora con icono y etiqueta, mismo molde que los chips
 * de la sala. Solo hay dos: co-anfitrión y expulsar.
 */
@Composable
private fun JamPersonAction(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Box(
        modifier.clip(RoundedCornerShape(999.dp))
            .background(containerColor)
            .heightIn(min = 42.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            AuralIcon(
                icon, null,
                tint = contentColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                label,
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Bold,
                color = contentColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


/** Botón que se encoge al tocar y vuelve con spring; la
 *  escala se lee en la capa gráfica, sin recomponer ni
 *  mover el layout. Interrumpible por estado. */
@Composable
private fun Modifier.jamPressScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.94f
): Modifier {
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = spring(
            dampingRatio = 0.55f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "jam_press"
    )
    return this.graphicsLayer {
        val value = scale.value
        scaleX = value
        scaleY = value
    }
}

/**
 * Pills agrupadas con highlight que se desliza a la
 * pulsada: posición y ancho animados juntos con spring,
 * etiquetas quietas y solo viaja el fondo, sin animar
 * cada pill por separado. La posición se lee SOLO en
 * la fase de layout del highlight: el spring no
 * recompone la fila por fotograma (en Estadísticas el
 * cambio de periodo recompone contenido pesado a la
 * vez y cortaba el slide), y el color y la negrita
 * cambian discretos por índice elegido. Molde único en
 * shared: pills Party online/local, tabs de sala,
 * pares del lobby y diálogos, y el periodo de
 * Estadísticas.
 * [onCard]: sobre tarjeta del lobby, seleccionado suave
 * (primaryContainer) para que el único primary fuerte
 * del apartado sea su botón de acción.
 */
@Composable
internal fun JamSlidingPills(
    labels: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    icons: List<ImageVector?> = emptyList(),
    equalWeight: Boolean = false,
    onCard: Boolean = false,
    spacing: androidx.compose.ui.unit.Dp = 8.dp,
    horizontalPadding: androidx.compose.ui.unit.Dp = 16.dp,
    verticalPadding: androidx.compose.ui.unit.Dp = 10.dp,
    minHeight: androidx.compose.ui.unit.Dp = 40.dp,
    scrollState: ScrollState? = null,
    autoScrollTo: Int? = null,
    // Ancho real del viewport que desplaza la fila, si el
    // llamador lo mide: con él el auto-scroll es exacto.
    // Sin él se estima desde el contenido y el recorrido
    // máximo del scroll.
    autoScrollViewportWidthPx: Int? = null
) {
    if (labels.isEmpty()) return
    val scheme = MaterialTheme.colorScheme
    val track = if (onCard) {
        scheme.surfaceContainerHigh
    } else {
        scheme.surfaceContainerLow
    }
    val highlight = if (onCard) {
        scheme.primaryContainer
    } else {
        scheme.primary
    }
    val selectedColor = if (onCard) {
        scheme.onPrimaryContainer
    } else {
        scheme.onPrimary
    }
    // Sin delegate: nadie lee la posición en composición,
    // solo el layout del highlight.
    val positionState = animateFloatAsState(
        targetValue = selectedIndex.toFloat(),
        animationSpec = spring(
            dampingRatio = 0.85f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "jam_pills"
    )
    var bounds by remember {
        mutableStateOf<List<Triple<Float, Float, Float>>>(
            emptyList()
        )
    }
    // Dónde empieza esta fila dentro del contenido que
    // se desplaza: las x de bounds son de la fila, el
    // scroll cuenta desde el contenido entero.
    var contentOffsetX by remember { mutableStateOf(0f) }
    var previousAutoScrollTarget by remember {
        mutableStateOf<Int?>(null)
    }
    var autoScrollDirection by remember { mutableStateOf(0) }
    // La pill elegida se trae a la vista con su vecina de
    // margen: la fila se mueve antes de que la elegida
    // llegue al borde, dejando siempre una pill más por
    // delante (y por detrás si caben las tres), con el
    // desplazamiento mínimo, sin centrar. En la primera
    // y la última no hay vecina de ese lado.
    LaunchedEffect(
        autoScrollTo, bounds, scrollState,
        contentOffsetX, autoScrollViewportWidthPx
    ) {
        val target = autoScrollTo ?: return@LaunchedEffect
        val state = scrollState ?: return@LaunchedEffect
        if (target !in labels.indices) return@LaunchedEffect
        if (bounds.size < labels.size) return@LaunchedEffect
        val entry = bounds[target]
        if (entry.second <= 0f) return@LaunchedEffect
        val previousTarget = previousAutoScrollTarget
        if (previousTarget != null &&
            target != previousTarget
        ) {
            autoScrollDirection =
                if (target > previousTarget) 1 else -1
        }
        previousAutoScrollTarget = target
        if (state.maxValue <= 0) return@LaunchedEffect
        val contentWidth = bounds.take(labels.size)
            .maxOf { it.first + it.second }
        val viewport = autoScrollViewportWidthPx
            ?.toFloat()?.takeIf { it > 0f }
            ?: (contentOffsetX + contentWidth -
                state.maxValue)
        if (viewport <= 0f) return@LaunchedEffect
        val prevEntry = bounds.getOrNull(target - 1)
            ?.takeIf { it.second > 0f }
        val nextEntry = bounds.getOrNull(target + 1)
            ?.takeIf { it.second > 0f }
        val fullStart = contentOffsetX +
            (prevEntry?.first ?: entry.first)
        val fullEnd = contentOffsetX +
            (nextEntry?.let { it.first + it.second }
                ?: (entry.first + entry.second))
        // Si no caben elegida y ambas vecinas, manda la
        // vecina del lado hacia el que se va; sin
        // dirección (primera vez) basta la elegida.
        val reveal = when {
            fullEnd - fullStart <= viewport ->
                fullStart to fullEnd
            autoScrollDirection > 0 ->
                (contentOffsetX + entry.first) to fullEnd
            autoScrollDirection < 0 ->
                fullStart to
                    (contentOffsetX + entry.first +
                        entry.second)
            else ->
                (contentOffsetX + entry.first) to
                    (contentOffsetX + entry.first +
                        entry.second)
        }
        val visibleStart = state.value.toFloat()
        val visibleEnd = visibleStart + viewport
        val desired = when {
            reveal.first < visibleStart -> reveal.first
            reveal.second > visibleEnd ->
                reveal.second - viewport
            else -> visibleStart
        }.roundToInt().coerceIn(0, state.maxValue)
        if (abs(desired - state.value) > 1) {
            state.animateScrollTo(desired)
        }
    }
    @Composable
    fun PillContent(index: Int, label: String, color: Color) {
        val icon = icons.getOrNull(index)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (icon != null) {
                AuralIcon(
                    icon, null,
                    tint = color,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (
                    index == selectedIndex
                ) {
                    FontWeight.Bold
                } else {
                    FontWeight.Normal
                },
                color = color,
                maxLines = 2,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
    Box(
        (if (equalWeight) {
            modifier.fillMaxWidth()
        } else {
            modifier
        }).onGloballyPositioned { coords ->
            val offsetX = coords.positionInParent().x
            if (contentOffsetX != offsetX) {
                contentOffsetX = offsetX
            }
        }
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            modifier = if (equalWeight) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
            }
        ) {
            labels.forEachIndexed { index, label ->
                Box(
                    Modifier
                        .then(
                            if (equalWeight) {
                                Modifier.weight(1f)
                            } else {
                                Modifier
                            }
                        )
                        .heightIn(min = minHeight)
                        .clip(RoundedCornerShape(50))
                        .background(track)
                        .padding(
                            horizontal = horizontalPadding,
                            vertical = verticalPadding
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PillContent(index, label, Color.Transparent)
                }
            }
        }
        // Highlight viajero: la posición se lee solo aquí,
        // en layout; cada fotograma remide y recoloca
        // este fondo sin recomponer la fila.
        Box(
            Modifier
                .layout { measurable, _ ->
                    val pos = positionState.value
                    val measured = bounds
                    if (measured.size < labels.size ||
                        pos < 0f
                    ) {
                        val placeable = measurable.measure(
                            Constraints.fixed(0, 0)
                        )
                        layout(0, 0) {
                            placeable.place(0, 0)
                        }
                    } else {
                        val clamped = pos.coerceIn(
                            0f, labels.lastIndex.toFloat()
                        )
                        val lo = floor(clamped).toInt()
                        val hi = ceil(clamped).toInt()
                        val frac = clamped - lo
                        fun lerp(a: Float, b: Float) =
                            a + (b - a) * frac
                        val xPx = lerp(
                            measured[lo].first,
                            measured[hi].first
                        )
                        val wPx = lerp(
                            measured[lo].second,
                            measured[hi].second
                        )
                        val hPx = lerp(
                            measured[lo].third,
                            measured[hi].third
                        )
                        if (wPx <= 0f || hPx <= 0f) {
                            val placeable =
                                measurable.measure(
                                    Constraints.fixed(0, 0)
                                )
                            layout(0, 0) {
                                placeable.place(0, 0)
                            }
                        } else {
                            val placeable =
                                measurable.measure(
                                    Constraints.fixed(
                                        wPx.roundToInt()
                                            .coerceAtLeast(1),
                                        hPx.roundToInt()
                                            .coerceAtLeast(1)
                                    )
                                )
                            layout(
                                placeable.width,
                                placeable.height
                            ) {
                                placeable.place(
                                    xPx.roundToInt(), 0
                                )
                            }
                        }
                    }
                }
                .clip(RoundedCornerShape(50))
                .background(highlight)
        )
        Row(
            horizontalArrangement = Arrangement.spacedBy(spacing),
            modifier = if (equalWeight) {
                Modifier.fillMaxWidth()
            } else {
                Modifier
            }
        ) {
            labels.forEachIndexed { index, label ->
                val interactionSource = remember {
                    MutableInteractionSource()
                }
                val textColor by animateColorAsState(
                    targetValue = if (
                        index == selectedIndex
                    ) {
                        selectedColor
                    } else {
                        scheme.onSurfaceVariant
                    },
                    animationSpec = tween(160),
                    label = "jam_pill_text"
                )
                Box(
                    Modifier
                        .then(
                            if (equalWeight) {
                                Modifier.weight(1f)
                            } else {
                                Modifier
                            }
                        )
                        .onGloballyPositioned { coords ->
                            val entry = Triple(
                                coords.positionInParent().x,
                                coords.size.width.toFloat(),
                                coords.size.height.toFloat()
                            )
                            val current = bounds.toMutableList()
                            while (current.size < labels.size) {
                                current.add(Triple(0f, 0f, 0f))
                            }
                            if (current[index] != entry) {
                                current[index] = entry
                                bounds = current
                            }
                        }
                        .jamPressScale(interactionSource, 0.96f)
                        .heightIn(min = minHeight)
                        .clip(RoundedCornerShape(50))
                        .clickable(
                            interactionSource = interactionSource,
                            indication = LocalIndication.current
                        ) { onSelect(index) }
                        .padding(
                            horizontal = horizontalPadding,
                            vertical = verticalPadding
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    PillContent(index, label, textColor)
                }
            }
        }
    }
}

@Composable
private fun JamTrackRow(
    track: JamTrack,
    index: Int? = null,
    onClick: (() -> Unit)? = null,
    // «por X» solo en Jam y en su propia línea: nunca truncado
    // contra la duración («po…»).
    showSuggestedBy: Boolean = false,
    // Multiselección del buscador: fondo suave + check primary
    // sobre la portada.
    selected: Boolean = false,
    titleMaxLines: Int = 1,
    // Cola Jam de quien manda: asa de arrastre (=) y X a la
    // derecha. El modifier del asa nace dentro de
    // ReorderableItem (su scope) y baja ya creado.
    isDragging: Boolean = false,
    dragHandleModifier: Modifier? = null,
    onRemove: (() -> Unit)? = null,
    trailing: @Composable () -> Unit = {}
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(
                when {
                    isDragging ->
                        scheme.surfaceContainerHigh
                    selected ->
                        scheme.primaryContainer
                            .copy(alpha = 0.45f)
                    else -> Color.Transparent
                }
            )
            .graphicsLayer {
                val scale = if (isDragging) 1.02f else 1f
                scaleX = scale
                scaleY = scale
            }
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
        Box {
            CoverArt(
                bitmap = rememberUrlImage(track.coverUrl),
                modifier = Modifier.size(48.dp),
                cornerRadius = 8.dp
            )
            if (selected) {
                Box(
                    Modifier.align(Alignment.TopEnd)
                        .size(22.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    AuralIcon(
                        AuralIcons.Check, "Marcada",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(14.dp)
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(
                track.title.ifBlank { "Sin título" },
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = scheme.onSurface,
                maxLines = titleMaxLines,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                buildString {
                    append(track.artist)
                    if (track.durationMs > 0L) {
                        if (isNotEmpty()) append(" · ")
                        append(formatJamTime(track.durationMs))
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = scheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (showSuggestedBy) {
                track.suggestedBy
                    ?.takeIf { it.isNotBlank() }
                    ?.let { by ->
                        Text(
                            "por $by",
                            style = MaterialTheme.typography
                                .bodySmall,
                            color = scheme.onSurfaceVariant
                        )
                    }
            }
        }
        trailing()
        if (dragHandleModifier != null) {
            Box(
                dragHandleModifier.size(40.dp),
                contentAlignment = Alignment.Center
            ) {
                AuralIcon(
                    AuralIcons.DragHandle,
                    "Arrastrar para reordenar",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
            }
        }
        if (onRemove != null) {
            IconButton(
                onClick = onRemove,
                modifier = Modifier.size(40.dp)
            ) {
                AuralIcon(
                    AuralIcons.Close,
                    "Quitar de la cola",
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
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
