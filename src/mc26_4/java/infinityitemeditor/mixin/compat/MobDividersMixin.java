package infinityitemeditor.mixin.compat;

import infinityitemeditor.tabs.TabDividers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the dividers of the tabs that have them (26.4). */
@Mixin(AbstractContainerScreen.class)
public abstract class MobDividersMixin {
    @Unique private static final Identifier infinityitemeditor$TAB = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");

    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void infinityitemeditor$dividers(GuiGraphicsExtractor graphics, CallbackInfo ci) {
        if (!((Object) this instanceof CreativeModeInventoryScreen screen)) return;
        // The game's picture has slot frames there: cover them with a plain spot of it.
        TabDividers.draw(graphics, Minecraft.getInstance().font, screen.getMenu().slots, leftPos, topPos, (x, y, width, height) ->
                graphics.blit(GuiPipeline.TEXTURED, infinityitemeditor$TAB, x, y, 5, 5, width, height, 8, 8, 256, 256));
    }
}
