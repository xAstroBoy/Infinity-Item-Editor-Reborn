package infinityitemeditor.mixin;

import infinityitemeditor.core.ChatStyle;
import net.minecraft.client.multiplayer.ClientPacketListener;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Puts the chat prefix on messages as they're sent, before they're signed. Runs before the check for too long commands. */
@Mixin(value = ClientPacketListener.class, priority = 900)
public abstract class ChatPrefixMixin {
    @ModifyVariable(method = "sendChat", at = @At("HEAD"), argsOnly = true)
    private String infinityitemeditor$addPrefix(String message) {
        return ChatStyle.outgoing(message);
    }

    /** After ChatPrefix and other mods, which take any color in a message for one that was typed. */
    @ModifyVariable(method = "sendChat", at = @At(value = "INVOKE", target = "Ljava/time/Instant;now()Ljava/time/Instant;"), argsOnly = true)
    private String infinityitemeditor$addFont(String message) {
        return ChatStyle.withFont(message);
    }

    @ModifyVariable(method = "sendCommand", at = @At("HEAD"), argsOnly = true)
    private String infinityitemeditor$translateTags(String command) {
        return ChatStyle.outgoingCommand(command);
    }
}
