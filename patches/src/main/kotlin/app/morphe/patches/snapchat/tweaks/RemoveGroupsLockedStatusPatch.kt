package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import com.android.tools.smali.dexlib2.Opcode

/**
 * Port of SnapEnhance "RemoveGroupsLockedStatus".
 *
 * com.snapchat.client.messaging.Conversation and ConversationLockedState are both
 * schema-generated, unobfuscated classes. SnapEnhance set mLockedState = "UNLOCKED" (by name)
 * after every Conversation construction; the real type is the ConversationLockedState enum,
 * so we write a reference to its UNLOCKED constant instead of a string.
 */
object ConversationConstructorFingerprint : Fingerprint(
    definingClass = "Lcom/snapchat/client/messaging/Conversation;",
    name = "<init>",
)

@Suppress("unused")
val removeGroupsLockedStatusPatch = bytecodePatch(
    name = "Remove groups locked status",
    description = "Marks every group conversation as unlocked.",
    default = false, // universal patch -> must default to false
) {
    execute {
        val conversationType = "Lcom/snapchat/client/messaging/Conversation;"
        val lockedStateType = "Lcom/snapchat/client/messaging/ConversationLockedState;"

        ConversationConstructorFingerprint.matchAll().forEach { match ->
            val method = match.method
            val impl = method.implementation ?: return@forEach

            val freeReg = impl.registerCount
            impl.registerCount = freeReg + 1

            impl.instructions.withIndex()
                .filter { (_, insn) -> insn.opcode == Opcode.RETURN_VOID }
                .map { it.index }
                .sortedDescending()
                .forEach { index ->
                    method.addInstructions(
                        index,
                        """
                            sget-object v$freeReg, $lockedStateType->UNLOCKED:$lockedStateType
                            iput-object v$freeReg, p0, $conversationType->mLockedState:$lockedStateType
                        """
                    )
                }
        }
    }
}
