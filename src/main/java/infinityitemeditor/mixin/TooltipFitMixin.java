package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import infinityitemeditor.tooltip.FittedTooltip;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

import java.util.List;

/** Tooltips bigger than the screen are laid out in columns. Every kind of tooltip passes here. */
@Mixin(GuiGraphicsExtractor.class)
public abstract class TooltipFitMixin {
    @ModifyVariable(method = "setTooltipForNextFrameInternal*", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private List<ClientTooltipComponent> infinityitemeditor$fit(List<ClientTooltipComponent> lines) {
        if (!Config.get().fitTooltips) return lines;
        GuiGraphicsExtractor g = (GuiGraphicsExtractor) (Object) this;
        return FittedTooltip.fit(Minecraft.getInstance().font, lines, g.guiWidth(), g.guiHeight());
    }
}
