// Entrada iOS: Compose dentro de un UIViewController. Swift solo
// presenta esto; toda la UI vive en Kotlin (IosApp.kt).
package com.aural.player.shared

import androidx.compose.ui.window.ComposeUIViewController
import platform.Foundation.NSHomeDirectory
import platform.UIKit.UIViewController
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.setUnhandledExceptionHook

private var crashHookInstalled = false

@OptIn(ExperimentalNativeApi::class)
fun MainViewController(): UIViewController {
    if (!crashHookInstalled) {
        crashHookInstalled = true
        // Si algo revienta sin atrapar, queda escrito y al volver
        // a abrir la app el tester lo ve y lo puede copiar.
        setUnhandledExceptionHook { error ->
            try {
                val path = NSHomeDirectory() +
                    "/Documents/aural-errores.log"
                val old = LocalFiles.readText(path).orEmpty()
                LocalFiles.writeText(
                    path,
                    old + "[Crash sin atrapar] " +
                        error::class.simpleName.orEmpty() + ": " +
                        (error.message ?: "sin mensaje") + "\n" +
                        error.stackTraceToString() + "\n"
                )
            } catch (_: Throwable) {
                // Si ni escribir se puede, no hay más red.
            }
        }
    }
    lateinit var controller: UIViewController
    controller = ComposeUIViewController {
        IosAuralApp(rootViewController = { controller })
    }
    return controller
}
