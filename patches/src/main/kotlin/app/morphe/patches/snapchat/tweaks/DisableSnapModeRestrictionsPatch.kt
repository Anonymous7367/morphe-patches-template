package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.classDefBy

/**
 * Port of SnapEnhance "DisableSnapModeRestrictions".
 *
 * com.snapchat.client.messaging.SnapModeInfo is one of Snapchat's generated data classes:
 * its name, and its field names, are NOT obfuscated (they come from a schema compiler), so we
 * can look the class up directly instead of using a fingerprint.
 *
 * SnapEnhance hooked every constructor AFTER it ran and nulled mSelfDestructSnapDurationMs via
 * reflection. We do the same thing in bytecode: at the start of every constructor, set that
 * field to null right before it returns. Simpler approach: append the field write at the end
 * of each constructor, just before each return.
 */
@Suppress("unused")
val disableSnapModeRestrictionsPatch = bytecodePatch(
    name = "Disable Snap Mode restrictions",
    description = "Removes the self-destruct timer restriction on Snap Mode conversations.",
    default = false, // universal patch -> must default to false
) {
    execute {
        val snapModeInfoClass = classDefBy("Lcom/snapchat/client/messaging/SnapModeInfo;")
            ?: throw IllegalStateException("SnapModeInfo class not found")

        snapModeInfoClass.methods.filter { it.name == "<init>" }.forEach { ctor ->
            val mutableCtor = ctor.toMutable()
            val impl = mutableCtor.implementation ?: return@forEach
            val fieldType = "Ljava/lang/Long;"
            // find the field on the class
            val field = snapModeInfoClass.fields.first { it.name == "mSelfDestructSnapDurationMs" }
            // insert right before every return instruction
            impl.instructions.withIndex()
                .filter { (_, insn) -> insn.opcode.name.startsWith("RETURN") }
                .map { it.index }
                .sortedDescending()
                .forEach { index ->
                    mutableCtor.addInstructions(
                        index,
                        """
                            const/4 v0, 0x0
                            iput-object v0, p0, ${field.definingClass}->${field.name}:$fieldType
                        """
                    )
                }
        }
    }
}
