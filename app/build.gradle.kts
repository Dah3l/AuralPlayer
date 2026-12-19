// Configuración del módulo de aplicación Aural
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    // Sin org.jetbrains.kotlin.android: AGP 9 trae Kotlin integrado.
    id("org.jetbrains.kotlin.plugin.compose")
}

// Cadena delta de debug: CI pasa versionCode/versionName crecientes
// por build (-PauralVersionCode / -PauralVersionName); sin ellos,
// los valores de siempre.
val debugVersionCode = (project.findProperty("auralVersionCode") as String?)?.toIntOrNull()
val debugVersionName = project.findProperty("auralVersionName") as String?

android {
    namespace = "com.aural.player"
    // compileSdk 37: lo exige Compose 1.12 (BOM 2026.09.00) + AGP 9.
    // targetSdk se queda en 34: sin cambios de comportamiento.
    compileSdk = 37

    defaultConfig {
        applicationId = "com.aural.player"
        minSdk = 26
        targetSdk = 34
        versionCode = debugVersionCode ?: 22
        versionName = debugVersionName ?: "1.7.0"

        // Solo ABIs de teléfonos reales (sin x86 de emuladores):
        // recorta el APK de librerías nativas que nadie usa.
        ndk {
            abiFilters += "armeabi-v7a"
            abiFilters += "arm64-v8a"
        }
    }

    signingConfigs {
        // Firma fija de debug en CI: la misma keystore (secret del
        // repo) en cada run, para que el instalador acepte la
        // actualización delta entre builds debug.
        create("ciDebug") {
            val ksPath = System.getenv("AURAL_DEBUG_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("AURAL_DEBUG_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("AURAL_DEBUG_KEY_ALIAS")
                keyPassword = System.getenv("AURAL_DEBUG_KEY_PASSWORD")
            }
        }
        create("release") {
            // Solo en CI: la keystore llega decodificada a una ruta temporal.
            // Sin estas variables de entorno (build local), esta config queda vacía.
            val ksPath = System.getenv("AURAL_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("AURAL_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("AURAL_KEY_ALIAS")
                keyPassword = System.getenv("AURAL_KEY_PASSWORD")
            }
            // Apklis exige firma v1 (JAR) para validar la llave: con minSdk 26
            // Gradle la omite por defecto, así que se fuerza explícitamente.
            // (Nombres nuevos de AGP 9: enableV1Signing/enableV2Signing.)
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        debug {
            // Paquete aparte (com.aural.player.debug): la build de prueba
            // convive con la release instalada sin tocar ninguno de sus
            // datos, para probar a fondo antes de lanzar la versión.
            applicationIdSuffix = ".debug"
            resValue("string", "app_name", "Aural DEBUG")
            // Manifiesto de PRUEBA: la cadena debug nunca toca el
            // manifiesto de producción.
            buildConfigField(
                "String", "UPDATE_MANIFEST_URL",
                "\"https://dah3l.github.io/AuralPlayer-debug/manifest-debug.json\""
            )
            // Canal de estadísticas anónimas: debug nunca cuenta.
            buildConfigField(
                "String", "STATS_CHANNEL", "\"debug\""
            )
            if (!System.getenv("AURAL_DEBUG_KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("ciDebug")
            }
        }
        release {
            buildConfigField(
                "String", "UPDATE_MANIFEST_URL",
                "\"https://dah3l.github.io/AuralPlayer/manifest.json\""
            )
            // Canal de estadísticas anónimas: solo release cuenta.
            buildConfigField(
                "String", "STATS_CHANNEL", "\"release\""
            )
            // Firma con la keystore oficial cuando está disponible (CI)
            if (System.getenv("AURAL_KEYSTORE_PATH") != null) {
                signingConfig = signingConfigs.getByName("release")
            }
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
        // Desugaring: empaqueta APIs nuevas de Java para Android viejos.
        // NewPipeExtractor llama URLEncoder.encode(String, Charset), que
        // solo existe desde Android 13; con esto funciona desde el minSdk.
        isCoreLibraryDesugaringEnabled = true
    }

    buildFeatures {
        compose = true
        buildConfig = true
        // AGP 9 trae resValues apagado por defecto: el buildType debug
        // usa resValue para el nombre "Aural DEBUG", así que se enciende.
        resValues = true
    }

    packaging {
        jniLibs {
            // Comprimir las librerías nativas dentro del APK: la descarga
            // pesa mucho menos. A cambio, se extraen al instalar
            // (instalación más lenta y más espacio ocupado).
            // Para datos móviles, compensa.
            useLegacyPackaging = true
        }
    }
}

// Opciones del compilador Kotlin (DSL nuevo de AGP 9: kotlinOptions
// quedó atrás; esto es lo mismo que antes: bytecode JVM 17 + el
// opt-in de Material3 experimental). Va FUERA del bloque android.
kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        freeCompilerArgs.add("-opt-in=androidx.compose.material3.ExperimentalMaterial3Api")
    }
}

dependencies {
    // ---- Módulo compartido (fase 3): lógica común con la versión PC ----
    implementation(project(":shared"))

    // ---- Jetpack Compose + Material 3 ----
    // BOM 2026.09.00 = Compose 1.12.1, la misma base de CMP 1.12.2.
    implementation(platform("androidx.compose:compose-bom:2026.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")

    // ---- Reordenar arrastrando (cola y playlists): la que usan InnerTune/OuterTune ----
    implementation("sh.calvin.reorderable:reorderable:3.1.0")

    // ---- Tags reales (v1.2.0): escribir ID3/Vorbis/MP4 en el archivo ----
    implementation("net.jthink:jaudiotagger:3.0.1")

    // ---- Desugaring (sabor NIO: es el que retroporta URLEncoder con Charset,
    // igual que en la app oficial de NewPipe) ----
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs_nio:2.1.5")

    // ---- Core KTX (ContextCompat y utilidades) ----
    implementation("androidx.core:core-ktx:1.19.0")

    // ---- Actividad y ciclo de vida ----
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.0")
    implementation("androidx.lifecycle:lifecycle-service:2.11.0")
    // v1.0.7: isla dinámica (overlay desde el servicio)
    implementation("androidx.lifecycle:lifecycle-viewmodel:2.11.0")

    // ---- DataStore Preferences (ajustes) ----
    implementation("androidx.datastore:datastore-preferences:1.3.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")

    // ---- Coroutines ----
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")
    // await() sobre ListenableFuture (usado por MediaController)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-guava:1.8.1")

    // ---- Media3 / ExoPlayer (reproducción + MediaSession + notificación) ----
    implementation("androidx.media3:media3-exoplayer:1.11.1")
    implementation("androidx.media3:media3-session:1.11.1")
    implementation("androidx.media3:media3-common:1.11.1")
    implementation("androidx.media3:media3-datasource:1.11.1")
    implementation("androidx.media3:media3-database:1.11.1")
    implementation("androidx.media3:media3-datasource-okhttp:1.11.1")

    // ---- OkHttp/Okio fijados explícitos ----
    // La app usa OkHttp directo (streaming, extractor,
    // sondas) pero no lo declaraba: llegaba transitivo y la
    // versión efectiva la decidía Ktor 3.6.1 de :shared
    // (OkHttp 5.5.1 / Okio 3.18.2), por encima de lo que
    // piden Media3 1.11.1 y Coil 2.7.0 (OkHttp 4.12.0).
    // Se fijan las versiones efectivas actuales para que
    // un cambio en :shared no degrade la pila de red en
    // silencio ni mezcle OkHttp/Okio incompatibles.
    implementation("com.squareup.okhttp3:okhttp:5.5.1")
    implementation("com.squareup.okio:okio:3.18.2")

    // ---- Coil (carga de carátulas desde MediaStore) ----
    implementation("io.coil-kt:coil-compose:2.7.0")
    implementation("androidx.palette:palette-ktx:1.0.0")

    // ---- NewPipe Extractor (búsqueda y descarga de YouTube) ----
    implementation("com.github.TeamNewPipe:NewPipeExtractor:v0.26.5")

    // ---- Realtime BPM Analyzer (tempo para la Mezcla DJ, sin dependencias) ----
    implementation("io.github.dlepaux:realtime-bpm-analyzer:6.3.0")

    // ---- Escáner QR de Jam local: solo el núcleo ZXing
    // (~0,6 MB sin minificar), sin CameraX ni ML Kit: la
    // cámara va por Camera2 del sistema y la decodificación
    // por esta librería. Funciona sin internet y en
    // teléfonos viejos (minSdk 26). ----
    implementation("com.google.zxing:core:3.5.3")

    // Traducción de letras: en línea desde shared
    // (OnlineLyricsTranslator), sin ML Kit ni modelos.

}
