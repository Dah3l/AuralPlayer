// Aural iOS bloque 1: lo básico sonando. Importar canciones a la
// caja de la app, reproducir/pausar con AVPlayer en background y
// TODOS los errores visibles para el tester, copiables. Sin
// catálogo en línea todavía: el extractor actual es Java y no
// corre en iOS (decisión del bloque siguiente).
package com.aural.player.shared

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.coroutines.delay
import platform.AVFAudio.AVAudioSession
import platform.AVFAudio.AVAudioSessionCategoryPlayback
import platform.AVFAudio.setActive
import platform.AVFoundation.AVPlayer
import platform.AVFoundation.AVPlayerItem
import platform.AVFoundation.AVPlayerItemStatusFailed
import platform.AVFoundation.currentItem
import platform.AVFoundation.currentTime
import platform.AVFoundation.duration
import platform.AVFoundation.pause
import platform.AVFoundation.play
import platform.AVFoundation.seekToTime
import platform.CoreMedia.CMTimeGetSeconds
import platform.CoreMedia.CMTimeMakeWithSeconds
import platform.Foundation.NSDocumentDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSHomeDirectory
import platform.Foundation.NSNotificationCenter
import platform.Foundation.NSURL
import platform.Foundation.NSUserDomainMask
import platform.MediaPlayer.MPMediaItemPropertyPlaybackDuration
import platform.MediaPlayer.MPMediaItemPropertyTitle
import platform.MediaPlayer.MPNowPlayingInfoCenter
import platform.MediaPlayer.MPNowPlayingInfoPropertyElapsedPlaybackTime
import platform.MediaPlayer.MPNowPlayingInfoPropertyPlaybackRate
import platform.MediaPlayer.MPRemoteCommandCenter
import platform.MediaPlayer.MPRemoteCommandHandlerStatusSuccess
import platform.UIKit.UIDocumentPickerDelegateProtocol
import platform.UIKit.UIDocumentPickerViewController
import platform.UIKit.UIPasteboard
import platform.UIKit.UIViewController
import platform.UniformTypeIdentifiers.UTTypeAudio
import platform.darwin.NSObject

private data class IosSong(val name: String, val path: String)

private object IosErrorLog {
    val entries = mutableStateListOf<String>()

    private fun filePath(): String =
        NSHomeDirectory() + "/Documents/aural-errores.log"

    fun loadPrevious() {
        val previous = LocalFiles.readText(filePath())
        if (!previous.isNullOrBlank()) {
            entries.add("— Errores de la sesión anterior —\n$previous")
            LocalFiles.deleteFile(filePath())
        }
    }

    fun report(where: String, detail: String) {
        val line = "[$where] $detail"
        entries.add(line)
        // También a disco: si la app se cierra, al abrir se ven.
        val old = LocalFiles.readText(filePath()).orEmpty()
        LocalFiles.writeText(filePath(), old + line + "\n")
    }

    fun reportThrowable(where: String, error: Throwable) {
        report(
            where,
            error::class.simpleName.orEmpty() + ": " +
                (error.message ?: "sin mensaje") + "\n" +
                error.stackTraceToString()
        )
    }

    fun clear() {
        entries.clear()
        LocalFiles.deleteFile(filePath())
    }

    fun allText(): String =
        if (entries.isEmpty()) "Sin errores registrados."
        else entries.joinToString("\n\n")
}

private fun musicDir(): String {
    val docs = NSFileManager.defaultManager.URLsForDirectory(
        NSDocumentDirectory,
        inDomains = NSUserDomainMask
    ).firstOrNull() as? NSURL
    val base = docs?.path ?: (NSHomeDirectory() + "/Documents")
    val dir = "$base/AuralMusic"
    LocalFiles.mkdirs(dir)
    return dir
}

private val audioExtensions = setOf(
    "mp3", "m4a", "aac", "wav", "flac", "aiff", "caf", "mp4"
)

@OptIn(ExperimentalForeignApi::class)
private fun scanSongs(): List<IosSong> {
    val dir = musicDir()
    val names = NSFileManager.defaultManager
        .contentsOfDirectoryAtPath(dir, error = null)
        .orEmpty()
        .mapNotNull { it as? String }
    return names
        .filter { it.substringAfterLast('.', "").lowercase() in audioExtensions }
        .sortedBy { it.lowercase() }
        .map { IosSong(it.substringBeforeLast('.'), "$dir/$it") }
}

private class ImportDelegate(
    private val onPicked: (List<NSURL>) -> Unit,
    private val onCancelled: () -> Unit
) : NSObject(), UIDocumentPickerDelegateProtocol {
    override fun documentPicker(
        controller: UIDocumentPickerViewController,
        didPickDocumentsAtURLs: List<*>
    ) {
        onPicked(didPickDocumentsAtURLs.mapNotNull { it as? NSURL })
    }

    override fun documentPickerWasCancelled(
        controller: UIDocumentPickerViewController
    ) {
        onCancelled()
    }
}

@OptIn(ExperimentalForeignApi::class)
private class IosPlayer {
    private var player: AVPlayer? = null
    var current: IosSong? = null
        private set
    var isPlaying: Boolean = false
        private set

    fun prepareSession() {
        try {
            val session = AVAudioSession.sharedInstance()
            // setCategory es método de la interfaz principal de
            // AVAudioSession (miembro, sin import); setActive vive
            // en una categoría ObjC y Kotlin/Native lo expone como
            // extensión importable (platform.AVFAudio.setActive).
            val categoryOk = session.setCategory(
                AVAudioSessionCategoryPlayback,
                error = null
            )
            val activeOk = session.setActive(true, error = null)
            if (!categoryOk || !activeOk) {
                IosErrorLog.report(
                    "Sesión de audio",
                    "setCategory=$categoryOk setActive=$activeOk"
                )
            }
        } catch (e: Throwable) {
            IosErrorLog.reportThrowable("Sesión de audio", e)
        }
    }

    fun play(song: IosSong, onState: () -> Unit) {
        try {
            prepareSession()
            val item = AVPlayerItem(
                uRL = NSURL.fileURLWithPath(song.path)
            )
            val newPlayer = AVPlayer(playerItem = item)
            player = newPlayer
            current = song
            newPlayer.play()
            isPlaying = true
            updateNowPlaying()
            if (item.status == AVPlayerItemStatusFailed) {
                IosErrorLog.report(
                    "Reproducir ${song.name}",
                    item.error?.localizedDescription
                        ?: "AVPlayerItem en estado Failed sin error"
                )
            }
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = "AVPlayerItemFailedToPlayToEndTimeNotification",
                `object` = item,
                queue = null
            ) { note ->
                val error = note?.userInfo?.get(
                    "AVPlayerItemFailedToPlayToEndTimeErrorKey"
                )
                IosErrorLog.report(
                    "Reproducir ${song.name}",
                    "Falló hasta el final: $error"
                )
                isPlaying = false
                onState()
            }
            NSNotificationCenter.defaultCenter.addObserverForName(
                name = "AVPlayerItemDidPlayToEndTimeNotification",
                `object` = item,
                queue = null
            ) {
                isPlaying = false
                updateNowPlaying()
                onState()
            }
        } catch (e: Throwable) {
            IosErrorLog.reportThrowable("Reproducir ${song.name}", e)
            isPlaying = false
        }
        onState()
    }

    fun toggle(onState: () -> Unit) {
        try {
            val active = player ?: return
            if (isPlaying) {
                active.pause()
                isPlaying = false
            } else {
                prepareSession()
                active.play()
                isPlaying = true
            }
            updateNowPlaying()
        } catch (e: Throwable) {
            IosErrorLog.reportThrowable("Play/Pausa", e)
        }
        onState()
    }

    fun pauseFromRemote(onState: () -> Unit) {
        if (isPlaying) toggle(onState)
    }

    fun playFromRemote(onState: () -> Unit) {
        if (!isPlaying && player != null) toggle(onState)
    }

    fun positionSeconds(): Double {
        val active = player ?: return 0.0
        val seconds = CMTimeGetSeconds(active.currentTime())
        return if (seconds.isNaN() || seconds < 0) 0.0 else seconds
    }

    fun durationSeconds(): Double {
        val item = player?.currentItem ?: return 0.0
        val seconds = CMTimeGetSeconds(item.duration)
        return if (seconds.isNaN() || seconds < 0) 0.0 else seconds
    }

    fun seek(seconds: Double) {
        try {
            player?.seekToTime(CMTimeMakeWithSeconds(seconds, 600))
            updateNowPlaying()
        } catch (e: Throwable) {
            IosErrorLog.reportThrowable("Buscar posición", e)
        }
    }

    fun checkItemError() {
        val item = player?.currentItem ?: return
        if (item.status == AVPlayerItemStatusFailed) {
            IosErrorLog.report(
                "Reproductor",
                item.error?.localizedDescription
                    ?: "AVPlayerItem Failed sin descripción"
            )
            isPlaying = false
        }
    }

    private fun updateNowPlaying() {
        try {
            val song = current ?: return
            MPNowPlayingInfoCenter.defaultCenter().nowPlayingInfo =
                mapOf<Any?, Any?>(
                    MPMediaItemPropertyTitle to song.name,
                    MPMediaItemPropertyPlaybackDuration to durationSeconds(),
                    MPNowPlayingInfoPropertyElapsedPlaybackTime to
                        positionSeconds(),
                    MPNowPlayingInfoPropertyPlaybackRate to
                        if (isPlaying) 1.0 else 0.0
                )
        } catch (e: Throwable) {
            IosErrorLog.reportThrowable("Now Playing", e)
        }
    }
}

private fun formatTime(seconds: Double): String {
    val total = seconds.toInt().coerceAtLeast(0)
    return "${total / 60}:${(total % 60).toString().padStart(2, '0')}"
}

@OptIn(ExperimentalForeignApi::class)
@Composable
fun IosAuralApp(rootViewController: () -> UIViewController?) {
    AuralTheme {
        val player = remember { IosPlayer() }
        var songs by remember { mutableStateOf<List<IosSong>>(emptyList()) }
        var tick by remember { mutableStateOf(0) }
        var showErrors by remember { mutableStateOf(false) }
        var copied by remember { mutableStateOf(false) }
        var importDelegate by remember {
            mutableStateOf<ImportDelegate?>(null)
        }

        fun refresh() {
            tick++
        }

        LaunchedEffect(Unit) {
            try {
                IosErrorLog.loadPrevious()
                if (IosErrorLog.entries.isNotEmpty()) showErrors = true
                songs = scanSongs()
                player.prepareSession()
                val commands = MPRemoteCommandCenter.sharedCommandCenter()
                commands.playCommand.addTargetWithHandler {
                    player.playFromRemote { refresh() }
                    MPRemoteCommandHandlerStatusSuccess
                }
                commands.pauseCommand.addTargetWithHandler {
                    player.pauseFromRemote { refresh() }
                    MPRemoteCommandHandlerStatusSuccess
                }
                commands.togglePlayPauseCommand.addTargetWithHandler {
                    player.toggle { refresh() }
                    MPRemoteCommandHandlerStatusSuccess
                }
            } catch (e: Throwable) {
                IosErrorLog.reportThrowable("Arranque", e)
                showErrors = true
            }
        }

        LaunchedEffect(player.current?.path, player.isPlaying) {
            while (player.isPlaying) {
                delay(500)
                player.checkItemError()
                refresh()
            }
        }

        // tick fuerza recomposición del progreso/estado.
        @Suppress("UNUSED_EXPRESSION")
        tick

        Column(
            Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .padding(20.dp)
        ) {
            Text(
                "Aural",
                style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Text(
                "El sonido, sin ruido. · iOS bloque 1 (beta)",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))

            Row {
                Button(onClick = {
                    try {
                        val delegate = ImportDelegate(
                            onPicked = { urls ->
                                try {
                                    val dir = musicDir()
                                    var imported = 0
                                    for (url in urls) {
                                        val name = url.lastPathComponent
                                            ?: "cancion-$imported.mp3"
                                        val dest = "$dir/$name"
                                        if (LocalFiles.exists(dest)) {
                                            LocalFiles.deleteFile(dest)
                                        }
                                        val ok = NSFileManager.defaultManager
                                            .copyItemAtURL(
                                                url,
                                                toURL = NSURL.fileURLWithPath(dest),
                                                error = null
                                            )
                                        if (ok) imported++ else {
                                            IosErrorLog.report(
                                                "Importar $name",
                                                "copyItemAtURL devolvió false"
                                            )
                                            showErrors = true
                                        }
                                    }
                                    songs = scanSongs()
                                    if (imported == 0) {
                                        IosErrorLog.report(
                                            "Importar",
                                            "No se importó ninguna canción"
                                        )
                                        showErrors = true
                                    }
                                } catch (e: Throwable) {
                                    IosErrorLog.reportThrowable(
                                        "Importar",
                                        e
                                    )
                                    showErrors = true
                                }
                                refresh()
                            },
                            onCancelled = { }
                        )
                        importDelegate = delegate
                        val picker = UIDocumentPickerViewController(
                            forOpeningContentTypes = listOf(UTTypeAudio),
                            asCopy = true
                        )
                        picker.delegate = delegate
                        picker.allowsMultipleSelection = true
                        val root = rootViewController()
                        if (root == null) {
                            IosErrorLog.report(
                                "Importar",
                                "Sin view controller raíz para abrir el selector"
                            )
                            showErrors = true
                        } else {
                            root.presentViewController(
                                picker,
                                animated = true,
                                completion = null
                            )
                        }
                    } catch (e: Throwable) {
                        IosErrorLog.reportThrowable("Importar", e)
                        showErrors = true
                    }
                }) {
                    Icon(
                        imageVector = LucideIcons.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.size(8.dp))
                    Text("Importar canciones")
                }
                Spacer(Modifier.size(12.dp))
                OutlinedButton(onClick = { showErrors = !showErrors }) {
                    Text(
                        if (IosErrorLog.entries.isEmpty()) "Errores"
                        else "Errores (${IosErrorLog.entries.size})"
                    )
                }
            }

            if (showErrors) {
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.errorContainer)
                        .padding(14.dp)
                ) {
                    Text(
                        "Errores para el tester",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onErrorContainer
                    )
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        SelectionContainer {
                            Text(
                                IosErrorLog.allText(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme
                                    .onErrorContainer
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row {
                        Button(onClick = {
                            try {
                                UIPasteboard.generalPasteboard.string =
                                    IosErrorLog.allText()
                                copied = true
                            } catch (e: Throwable) {
                                IosErrorLog.reportThrowable(
                                    "Copiar errores",
                                    e
                                )
                            }
                        }) {
                            Text(if (copied) "Copiado" else "Copiar errores")
                        }
                        Spacer(Modifier.size(12.dp))
                        OutlinedButton(onClick = {
                            IosErrorLog.clear()
                            copied = false
                            refresh()
                        }) {
                            Text("Limpiar")
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))
            Text(
                "Tus canciones (${songs.size})",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(8.dp))

            if (songs.isEmpty()) {
                Text(
                    "Todavía no hay canciones. Toca «Importar " +
                        "canciones» y elige archivos de audio de " +
                        "Archivos. Se guardan dentro de Aural.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            LazyColumn(Modifier.weight(1f)) {
                items(songs) { song ->
                    val isCurrent = player.current?.path == song.path
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isCurrent) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant
                                }
                            )
                            .clickable {
                                player.play(song) { refresh() }
                                if (IosErrorLog.entries.isNotEmpty()) {
                                    // El panel solo se abre solo si
                                    // este intento dejó un error nuevo
                                    // visible en el contador.
                                }
                            }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = LucideIcons.Music,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.size(12.dp))
                        Text(
                            song.name,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        if (isCurrent) {
                            Text(
                                if (player.isPlaying) "Sonando"
                                else "En pausa",
                                color = MaterialTheme.colorScheme.primary,
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                }
            }

            val current = player.current
            if (current != null) {
                Spacer(Modifier.height(12.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(16.dp)
                ) {
                    Text(
                        current.name,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    val duration = player.durationSeconds()
                    val position = player.positionSeconds()
                    Slider(
                        value = if (duration > 0) {
                            (position / duration).toFloat()
                                .coerceIn(0f, 1f)
                        } else {
                            0f
                        },
                        onValueChange = { fraction ->
                            if (duration > 0) {
                                player.seek(fraction * duration)
                                refresh()
                            }
                        }
                    )
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "${formatTime(position)} / " +
                                formatTime(duration),
                            color = MaterialTheme.colorScheme
                                .onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { player.toggle { refresh() } },
                            modifier = Modifier.size(64.dp)
                        ) {
                            Icon(
                                imageVector = if (player.isPlaying) {
                                    AuralIcons.Pause
                                } else {
                                    AuralIcons.Play
                                },
                                contentDescription = if (player.isPlaying) {
                                    "Pausar"
                                } else {
                                    "Reproducir"
                                },
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
