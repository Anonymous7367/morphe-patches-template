package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.classDefBy

/**
 * Port of SnapEnhance "RemoveGroupsLockedStatus".
 *
 * com.snapchat.client.messaging.Conversation and ConversationLockedState are both
 * schema-generated, unobfuscated classes. SnapEnhance set mLockedState = "UNLOCKED" (by name)
 * after every Conversation construction; the real type is the ConversationLockedState enum,
 * so we write a reference to its UNLOCKED constant instead of a string.
 */
@Suppress("unused")
val removeGroupsLockedStatusPatch = bytecodePatch(
    name = "Remove groups locked status",
    description = "Marks every group conversation as unlocked.",
    default = false, // universal patch -> must default to false
) {
    execute {
        val conversationClass = classDefBy("Lcom/snapchat/client/messaging/Conversation;")
            ?: throw IllegalStateException("Conversation class not found")
        val lockedStateType = "Lcom/snapchat/client/messaging/ConversationLockedState;"
        val field = conversationClass.fields.first { it.name == "mLockedState" }

        conversationClass.methods.filter { it.name == "<init>" }.forEach { ctor ->
            val mutableCtor = ctor.toMutable()
            val impl = mutableCtor.implementation ?: return@forEach
            impl.instructions.withIndex()
                .filter { (_, insn) -> insn.opcode.name.startsWith("RETURN") }
                .map { it.index }
                .sortedDescending()
                .forEach { index ->
                    mutableCtor.addInstructions(
                        index,
                        """
                            sget-object v0, $lockedStateType->UNLOCKED:$lockedStateType
                            iput-object v0, p0, ${field.definingClass}->${field.name}:$lockedStateType
                        """
                    )
                }
        }
    }
}
