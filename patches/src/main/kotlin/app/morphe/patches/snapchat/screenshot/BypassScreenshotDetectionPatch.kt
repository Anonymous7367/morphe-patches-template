package app.morphe.patches.snapchat.screenshot

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.replaceInstruction
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

/**
 * Port of SnapEnhance "BypassScreenshotDetection".
 *
 * SnapEnhance hooked two Android framework methods at runtime. A patch can't edit the
 * framework, so we instead neutralise the two places Snapchat calls them.
 */
@Suppress("unused")
val bypassScreenshotDetectionPatch = bytecodePatch(
    name = "Bypass screenshot detection",
    description = "Stops Snapchat from detecting when you take a screenshot.",
    default = false,
) {
    // TODO: copy the exact compatibleWith(...) format from the template's example patch.
    // Package: com.snapchat.android   Tested against: 14.37.0.41 (beta)
    // compatibleWith(...)

    execute {
        // 1) Activity.registerScreenCaptureCallback  (was: param.setResult(null))
        //    Return immediately so the callback is never registered.
        RegisterScreenCaptureCallbackFingerprint.method.addInstructions(0, "return-void")

        // 2) ContentResolver.registerContentObserver on the MediaStore "media" URI
        //    (was: skip when uri.host == "media").
        //    Only the screenshot watchman uses it for media, so remove that one call.
        ScreenshotWatchmanFingerprint.method.apply {
            val index = implementation!!.instructions.indexOfFirst { instruction ->
                val ref = (instruction as? ReferenceInstruction)?.reference
                ref is MethodReference && ref.name == "registerContentObserver"
            }
            if (index < 0) throw IllegalStateException("registerContentObserver call not found")
            // The call returns void, so replacing it with a nop is safe.
            replaceInstruction(index, "nop")
        }
    }
}
