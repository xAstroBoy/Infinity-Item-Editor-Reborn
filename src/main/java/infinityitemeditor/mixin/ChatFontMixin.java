package infinityitemeditor.mixin;

import infinityitemeditor.core.GameFonts;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** Shows messages in the font they were written in. */
@Mixin(ChatComponent.class)
public abstract class ChatFontMixin {
    @ModifyVariable(method = "addMessage", at = @At("HEAD"), argsOnly = true)
    private Component infinityitemeditor$showFont(Component message) {
        return GameFonts.show(message);
    }
}
