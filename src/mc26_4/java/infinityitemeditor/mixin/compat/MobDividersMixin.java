package infinityitemeditor.mixin.compat;

import infinityitemeditor.tabs.MobDividers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the section bars of the Custom Mobs tab under the items (26.4). */
@Mixin(AbstractContainerScreen.class)
public abstract class MobDividersMixin {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void infinityitemeditor$dividers(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if ((Object) this instanceof CreativeModeInventoryScreen screen) {
            MobDividers.draw(graphics, Minecraft.getInstance().font, screen.getMenu().slots, leftPos, topPos);
        }
    }
}
