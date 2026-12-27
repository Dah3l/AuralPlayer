# Aural iOS — bloque 1 (beta SideStore)

Lo básico sonando: importar canciones desde Archivos, reproducir/
pausar con AVPlayer en background (pantalla bloqueada incluida) y
todos los errores visibles para el tester con botón «Copiar
errores». Sin catálogo en línea todavía.

Nota de memoria: el link release de Kotlin/Native corre dentro
del daemon Gradle/Kotlin, así que el heap que manda es
`org.gradle.jvmargs`/`kotlin.daemon.jvmargs` (6g en
`gradle.properties`; el runner Intel tiene 14 GB de RAM) más la
caché de binario release (`enableReleaseBinaryCache`), que evita
optimizar todos los módulos juntos en modo LTO. Sin eso el run
muere OOM en `linkReleaseFrameworkIosArm64`.

## Paso manual de Dahel

El archivo de workflow no se puede crear ni editar por API.
OJO: este repo NO tiene `gradlew`; Android y Windows instalan
Gradle 9.7.0 con `gradle/actions/setup-gradle@v4` y llaman
`gradle` a secas. El workflow iOS hace lo mismo.

1. En GitHub, repo Dah3l/AuralPlayer → `.github/workflows/ios.yml`
   → lápiz (Edit). Si no existiera: Actions → «New workflow» →
   «set up a workflow yourself», nombre `ios.yml`.
2. Borra TODO el contenido y pega EXACTAMENTE esto:

```yaml
name: iOS

# IPA sin firmar para SideStore/AltStore: cada tester lo firma
# con su propio Apple ID (7 días con cuenta gratis).
on:
  workflow_dispatch:
  push:
    branches: [main]
    paths:
      - "shared/**"
      - "iosApp/**"
      - ".github/workflows/ios.yml"

jobs:
  build:
    runs-on: macos-15-intel
    steps:
      - uses: actions/checkout@v4

      - name: Set up JDK 17
        uses: actions/setup-java@v4
        with:
          distribution: temurin
          java-version: "17"

      - name: Set up Gradle 9.7.0
        uses: gradle/actions/setup-gradle@v4
        with:
          gradle-version: 9.7.0

      - name: Build Shared framework (iOS device, release)
        run: gradle :shared:linkReleaseFrameworkIosArm64 --stacktrace

      - name: Build app without signing
        run: |
          xcodebuild \
            -project iosApp/iosApp.xcodeproj \
            -scheme iosApp \
            -configuration Release \
            -sdk iphoneos \
            -derivedDataPath build/ios-derived \
            CODE_SIGNING_ALLOWED=NO \
            CODE_SIGNING_REQUIRED=NO \
            build

      - name: Package unsigned IPA
        run: |
          APP=$(find build/ios-derived/Build/Products/Release-iphoneos -maxdepth 1 -name "*.app" | head -n 1)
          echo "App: $APP"
          test -n "$APP"
          mkdir -p build/ipa/Payload
          cp -R "$APP" build/ipa/Payload/
          cd build/ipa
          zip -qry ../AuralPlayer-ios-unsigned.ipa Payload
          ls -lh ../AuralPlayer-ios-unsigned.ipa

      - name: Upload IPA
        uses: actions/upload-artifact@v4
        with:
          name: auralplayer-ios-ipa
          path: build/AuralPlayer-ios-unsigned.ipa
```

3. «Commit changes» en main.
4. Actions → iOS → «Run workflow» en main.
5. Al cerrar verde, el artefacto `auralplayer-ios-ipa` trae
   `AuralPlayer-ios-unsigned.ipa`.

## Instalar en el iPhone del tester

1. SideStore ya configurado en el iPhone (setup inicial con
   computadora, Developer Mode y LocalDevVPN según su guía).
2. Pasar el `.ipa` al iPhone y abrirlo con SideStore.
3. SideStore lo firma con el Apple ID del tester: con cuenta
   gratis caduca a los 7 días si no se refresca; SideStore
   refresca en el propio iPhone si queda bien configurado.
4. Máximo 3 apps firmadas así por dispositivo, contando SideStore.

## Errores

Todo fallo de importar/reproducir/sesión de audio sale en la app
(botón «Errores», texto seleccionable y «Copiar errores»). Si la
app se cierra de golpe, el error queda en disco y al volver a
abrir el panel se abre solo con el error de la sesión anterior.
