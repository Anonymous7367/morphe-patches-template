package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsToEnd
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.util.classDefBy

/**
 * Port of SnapEnhance "DisableSnapModeRestrictions".
 *
 * com.snapchat.client.messaging.SnapModeInfo is one of Snapchat's generated data classes:
 * its name, and its field names, are NOT obfuscated (they come from a schema compiler), so we
 * look the class up directly by name instead of using a fingerprint.
 *
 * SnapEnhance hooked every constructor AFTER it ran and nulled mSelfDestructSnapDurationMs via
 * reflection. We do the same thing in bytecode: write null to that field just before each
 * constructor returns.
 */
@Suppress("unused")
val disableSnapModeRestrictionsPatch = bytecodePatch(
    name = "Disable Snap Mode restrictions",
    description = "Removes the self-destruct timer restriction on Snap Mode conversations.",
    default = false, // universal patch -> must default to false
) {
    execute {
        val snapModeInfoType = "Lcom/snapchat/client/messaging/SnapModeInfo;"
        val fieldType = "Ljava/lang/Long;"
        val snapModeInfoClass = classDefBy(snapModeInfoType)
            ?: throw IllegalStateException("SnapModeInfo class not found")

        snapModeInfoClass.methods.filter { it.name == "<init>" }.forEach { ctor ->
            ctor.toMutable().addInstructionsToEnd(
                """
                    const/4 v0, 0x0
                    iput-object v0, p0, $snapModeInfoType->mSelfDestructSnapDurationMs:$fieldType
                """
            )
        }
    }
}
