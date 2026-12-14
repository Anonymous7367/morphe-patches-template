package app.morphe.patches.snapchat.screenshot

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string

/**
 * Snapchat's wrapper around Activity.registerScreenCaptureCallback (Android 14+ detection).
 * Obfuscated name is da3.b() in 14.37.0.41, so we match by signature instead.
 * Only one method in the whole app has this exact signature.
 */
object RegisterScreenCaptureCallbackFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf(
        "Landroid/app/Activity;",
        "Ljava/util/concurrent/Executor;",
        "Landroid/app/Activity\$ScreenCaptureCallback;",
    ),
)

/**
 * The "screenshot watchman": registers a ContentObserver on MediaStore to notice new
 * screenshots (Android 13 and older). Obfuscated class l780 in 14.37.0.41.
 * Matched by its unique log string.
 */
object ScreenshotWatchmanFingerprint : Fingerprint(
    filters = listOf(
        string("init screenshotWatchman"),
    ),
)
