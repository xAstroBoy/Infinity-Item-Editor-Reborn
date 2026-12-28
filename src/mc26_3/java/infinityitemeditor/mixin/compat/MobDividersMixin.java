package infinityitemeditor.mixin.compat;

import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.tabs.TabDividers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws the dividers of the tabs that have them (26.3). */
@Mixin(AbstractContainerScreen.class)
public abstract class MobDividersMixin {
    @Unique private static final Identifier infinityitemeditor$TAB = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");

    @Inject(method = "extractSlots", at = @At("HEAD"))
    private void infinityitemeditor$dividers(GuiGraphicsExtractor graphics, int mouseX, int mouseY, CallbackInfo ci) {
        if (!((Object) this instanceof CreativeModeInventoryScreen screen)) return;
        TabDividers.draw(graphics, Minecraft.getInstance().font, screen.getMenu().slots, 0, 0, (x, y, width, height) -> {
            // The compact window draws no frames there. The game's picture has them: cover them with a plain spot of it.
            if (CreativeLayout.open == null) {
                graphics.blit(RenderPipelines.GUI_TEXTURED, infinityitemeditor$TAB, x, y, 5, 5, width, height, 8, 8, 256, 256);
            }
        });
    }
}
