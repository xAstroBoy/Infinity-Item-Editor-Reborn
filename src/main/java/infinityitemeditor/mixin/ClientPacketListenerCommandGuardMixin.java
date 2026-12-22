package infinityitemeditor.mixin;

import infinityitemeditor.core.ServerGuard;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Prevents {@code DecoderException: Failed to decode packet 'serverbound/minecraft:chat_command'}
 * kicks when a clickable chat button or mod attempts to send a command longer than 256 characters
 * (or containing illegal protocol characters). Copies the blocked command to the clipboard instead
 * so it can be pasted into a Command Block.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerCommandGuardMixin {
    @Unique
    private static final int MAX_CHAT_COMMAND_LEN = 256;

    @Inject(method = "sendCommand", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$guardSendCommand(String command, CallbackInfo ci) {
        if (infinityitemeditor$shouldBlock(command)) {
            ci.cancel();
        }
    }

    @Inject(method = "sendUnattendedCommand", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$guardSendUnattendedCommand(String command, Screen lastScreen, CallbackInfo ci) {
        if (infinityitemeditor$shouldBlock(command)) {
            ci.cancel();
        }
    }

    @Unique
    private static boolean infinityitemeditor$shouldBlock(String command) {
        if (command == null || !ServerGuard.active()) return false;
        boolean tooLong = command.length() > MAX_CHAT_COMMAND_LEN;
        boolean badChar = false;
        for (int i = 0; i < command.length(); i++) {
            char c = command.charAt(i);
            if (c == '\u00A7' || c < ' ' || c == 127) {
                badChar = true;
                break;
            }
        }
        if (!tooLong && !badChar) return false;

        Minecraft mc = Minecraft.getInstance();
        String withSlash = command.startsWith("/") ? command : "/" + command;
        mc.keyboardHandler.setClipboard(withSlash);
        if (mc.player != null) {
            String reason = tooLong
                    ? ("command is " + command.length() + " chars (protocol max 256)")
                    : "command contains illegal characters (§/control)";
            mc.player.sendSystemMessage(Component.literal("[ServerGuard] ")
                    .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)
                    .append(Component.literal("Blocked corrupt chat_command (" + reason
                            + ") — copied full command to clipboard (use a Command Block).")
                            .withStyle(ChatFormatting.YELLOW)));
        }
        return true;
    }
}
