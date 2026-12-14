package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode

/**
 * Port of SnapEnhance "DisableSnapModeRestrictions".
 *
 * com.snapchat.client.messaging.SnapModeInfo is one of Snapchat's generated data classes:
 * its name, and its field names, are NOT obfuscated (they come from a schema compiler).
 * We match every constructor of this class directly by its defining class, no fingerprint
 * strings or parameters needed.
 */
object SnapModeInfoConstructorFingerprint : Fingerprint(
    definingClass = "Lcom/snapchat/client/messaging/SnapModeInfo;",
    name = "<init>",
)

@Suppress("unused")
val disableSnapModeRestrictionsPatch = bytecodePatch(
    name = "Disable Snap Mode restrictions",
    description = "Removes the self-destruct timer restriction on Snap Mode conversations.",
    default = false, // universal patch -> must default to false
) {
    execute {
        val fieldType = "Ljava/lang/Long;"
        val classType = "Lcom/snapchat/client/messaging/SnapModeInfo;"

        SnapModeInfoConstructorFingerprint.matchAll().forEach { match ->
            val method = match.method
            val impl = method.implementation ?: return@forEach

            // v0 is safe here: we only ever insert right before return-void, so nothing
            // after our instructions ever reads this register again.
            impl.instructions.withIndex()
                .filter { (_, insn) -> insn.opcode == Opcode.RETURN_VOID }
                .map { it.index }
                .sortedDescending()
                .forEach { index ->
                    method.addInstructions(
                        index,
                        """
                            const/4 v0, 0x0
                            iput-object v0, p0, $classType->mSelfDestructSnapDurationMs:$fieldType
                        """
                    )
                }
        }
    }
}
