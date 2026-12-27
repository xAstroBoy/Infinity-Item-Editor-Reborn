package infinityitemeditor.mixin;

import infinityitemeditor.tabs.ModTabs;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The game hides a tab with no items, but the editor's world-dependent tabs (saved items, nearby
 * blocks...) are only filled when selected, so they would never show. They are always shown,
 * except while their setting is off.
 */
@Mixin(CreativeModeTab.class)
public abstract class CreativeModeTabMixin {
    @Inject(method = "shouldDisplay", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$alwaysShow(CallbackInfoReturnable<Boolean> cir) {
        CreativeModeTab tab = (CreativeModeTab) (Object) this;
        if (ModTabs.isOff(tab)) cir.setReturnValue(false);
        else if (ModTabs.isDynamic(tab)) cir.setReturnValue(true);
    }
}
