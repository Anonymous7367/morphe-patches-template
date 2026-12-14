package app.morphe.patches.snapchat.tweaks

import app.morphe.patcher.extensions.InstructionExtensions.addInstructionsToEnd
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod.Companion.toMutable
import app.morphe.util.classDefBy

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
        val conversationType = "Lcom/snapchat/client/messaging/Conversation;"
        val lockedStateType = "Lcom/snapchat/client/messaging/ConversationLockedState;"
        val conversationClass = classDefBy(conversationType)
            ?: throw IllegalStateException("Conversation class not found")

        conversationClass.methods.filter { it.name == "<init>" }.forEach { ctor ->
            ctor.toMutable().addInstructionsToEnd(
                """
                    sget-object v0, $lockedStateType->UNLOCKED:$lockedStateType
                    iput-object v0, p0, $conversationType->mLockedState:$lockedStateType
                """
            )
        }
    }
}
