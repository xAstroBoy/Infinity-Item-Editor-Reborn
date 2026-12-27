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

    /**
     * NeoForge lays out the tab pages from the tabs that have items, and only afterwards drops the ones
     * that are not displayed, so a hidden tab would still take its place and leave a gap. A tab whose
     * setting is off has no items. (require = 0: nothing happens if the game has no such method.)
     */
    @Inject(method = "hasAnyItems", at = @At("HEAD"), cancellable = true, require = 0)
    private void infinityitemeditor$noItemsWhileOff(CallbackInfoReturnable<Boolean> cir) {
        if (ModTabs.isOff((CreativeModeTab) (Object) this)) cir.setReturnValue(false);
    }
}
