package infinityitemeditor.mixin;

import infinityitemeditor.core.GameFonts;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Shows nicknames and tags in the player list in the font they were set with. */
@Mixin(PlayerTabOverlay.class)
public abstract class TabListFontMixin {
    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void infinityitemeditor$showFont(PlayerInfo player, CallbackInfoReturnable<Component> cir) {
        Component name = cir.getReturnValue();
        if (name == null) return;
        Component shown = GameFonts.show(name);
        if (shown != name) cir.setReturnValue(shown);
    }
}
