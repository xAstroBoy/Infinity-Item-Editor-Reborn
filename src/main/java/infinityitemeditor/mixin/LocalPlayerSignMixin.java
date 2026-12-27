package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import infinityitemeditor.core.SignSwap;
import infinityitemeditor.gui.screen.SignScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Opens {@link SignScreen} in place of the game's sign editor. */
@Mixin(LocalPlayer.class)
public abstract class LocalPlayerSignMixin {
    @Inject(method = "openTextEdit", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$openSign(SignBlockEntity sign, SignTextSlot slot, CallbackInfo ci) {
        if (SignSwap.ignoreOpen(sign.getBlockPos())) {
            ci.cancel();
            return;
        }
        if (!Config.get().signEditor) return;
        Minecraft mc = Minecraft.getInstance();
        mc.gui.setScreen(new SignScreen(sign, slot, mc.isTextFilteringEnabled()));
        ci.cancel();
    }
}
