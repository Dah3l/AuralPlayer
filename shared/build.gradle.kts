// Módulo compartido de AuralPlayer (Compose Multiplatform).
// Fase 3: JVM (escritorio) + Android. La app Android depende de
// este módulo; la lógica común vive en commonMain y cada
// plataforma aporta lo suyo (androidMain / jvmMain).
// iOS bloque 1 (2026-12-25): targets iosArm64 + simulador con
// framework estático Shared para iosApp (IPA sin firmar vía
// SideStore). Android y PC no cambian.
// AGP 9: el target Android usa el plugin com.android.kotlin
// .multiplatform.library con el bloque kotlin.android — el
// plugin com.android.library + androidTarget() es incompatible
// con el DSL nuevo de AGP 9 (ambos builds fallaban al aplicar
// el plugin multiplatform en este archivo).
// Fase 3c: red (Ktor) y JSON (kotlinx-serialization, solo API de
// árbol: sin plugin de serialización) multiplataforma. Cada
// plataforma aporta su motor Ktor. Las fechas van por SystemDates
// (expect/actual con java.time, sin librerías): kotlinx-datetime
// no llegaba al instalador de escritorio (1.2.11–1.2.13).
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.compose")
    id("org.jetbrains.kotlin.plugin.compose")
}

kotlin {
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    android {
        namespace = "com.aural.player.shared"
        compileSdk = 37
        minSdk = 26
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    // iOS bloque 1: dispositivo real (IPA SideStore) + simulador
    // Apple Silicon para quien tenga Mac. Framework estático: el
    // IPA sin firmar se re-firma entero con el Apple ID del tester.
    listOf(
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "Shared"
            isStatic = true
        }
    }

    sourceSets {
        named("commonMain") {
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.animation)
                implementation(compose.material3)
                implementation(compose.ui)
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.1")
                implementation("io.ktor:ktor-client-core:3.6.1")
                implementation("io.ktor:ktor-client-websockets:3.6.1")
                implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.13.0")
                // Arrastrar para reordenar la cola Jam, la
                // misma librería y versión que la cola normal
                // en app (Compose Multiplatform: Android +
                // Desktop/JVM). En desktopApp va duplicada
                // directa: el empaquetado de escritorio no
                // arrastra las transitivas de shared.
                implementation("sh.calvin.reorderable:reorderable:3.1.0")
            }
        }
        named("androidMain") {
            dependencies {
                implementation("io.ktor:ktor-client-okhttp:3.6.1")
            }
        }
        named("jvmMain") {
            dependencies {
                implementation("io.ktor:ktor-client-cio:3.6.1")
            }
        }
        // En Linux/Windows los targets Apple quedan deshabilitados
        // y la plantilla de jerarquía no crea el intermedio
        // iosMain: named("iosMain") rompía assembleDebug en el
        // runner Linux. maybeCreate lo crea ahí y en macOS
        // devuelve el que ya creó la plantilla, sin duplicar.
        val iosMain = maybeCreate("iosMain").apply {
            dependsOn(getByName("commonMain"))
            dependencies {
                implementation("io.ktor:ktor-client-darwin:3.6.1")
            }
        }
        maybeCreate("iosArm64Main").dependsOn(iosMain)
        maybeCreate("iosSimulatorArm64Main").dependsOn(iosMain)
    }
}
