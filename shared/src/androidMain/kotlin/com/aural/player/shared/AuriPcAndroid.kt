package com.aural.player.shared

// En Android Aurelio vive en app/ con sus poses; el shared no
// duplica los assets en el APK.
actual fun auriPoseBytesPc(pose: AuriPosePc, dark: Boolean): ByteArray? = null
