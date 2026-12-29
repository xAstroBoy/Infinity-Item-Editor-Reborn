package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.style.StyleVanilla;
import infinityitemeditor.util.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The original's tooltip colors: with a non-vanilla editor style active, tooltips (those without
 * their own tooltip_style) are drawn in the style's colors, as RenderTooltipEvent.Color did.
 */
@Mixin(TooltipRenderUtil.class)
public abstract class TooltipRenderUtilMixin {
    /** An item can name any tooltip_style. Without a picture for it the game draws a pink and black board: use the normal tooltip. */
    @ModifyVariable(method = "extractTooltipBackground", at = @At("HEAD"), argsOnly = true)
    private static @Nullable Identifier infinityitemeditor$knownStyle(@Nullable Identifier tooltipStyle) {
        if (tooltipStyle == null) return null;
        TextureAtlas sprites = Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.GUI);
        for (String part : new String[]{"_background", "_frame"}) {
            if (sprites.getSprite(tooltipStyle.withPath(path -> "tooltip/" + path + part)) == sprites.missingSprite()) return null;
        }
        return tooltipStyle;
    }

    @Inject(method = "extractTooltipBackground", at = @At("HEAD"), cancellable = true)
    private static void infinityitemeditor$styledTooltip(GuiGraphicsExtractor g, int x, int y, int w, int h, @Nullable Identifier tooltipStyle, CallbackInfo ci) {
        if (tooltipStyle != null || !Config.get().styledTooltips) return;
        Style style = StyleManager.get();
        if (style instanceof StyleVanilla) return;
        style.update();
        int accent = style.accentColor();
        // Same colors as the 1.16 RenderTooltipEvent.Color handler: the main color at 70% and
        // 12.5% brightness, and the style's inactive color for the bottom border.
        int borderStart = new Color(accent).setValue(0.7f).setAlpha(230).getInt();
        int borderEnd = new Color(style.tooltipBottomBorder()).setAlpha(230).getInt();
        int background = new Color(accent).setValue(0.125f).setAlpha(210).getInt();
        int x0 = x - 3, y0 = y - 3, x1 = x + w + 3, y1 = y + h + 3;
        // Background with rounded corners, then the gradient frame, as the 1.16 tooltip was drawn.
        g.fill(x0, y0 - 1, x1, y0, background);
        g.fill(x0, y1, x1, y1 + 1, background);
        g.fill(x0, y0, x1, y1, background);
        g.fill(x0 - 1, y0, x0, y1, background);
        g.fill(x1, y0, x1 + 1, y1, background);
        g.fillGradient(x0, y0 + 1, x0 + 1, y1 - 1, borderStart, borderEnd);
        g.fillGradient(x1 - 1, y0 + 1, x1, y1 - 1, borderStart, borderEnd);
        g.fill(x0, y0, x1, y0 + 1, borderStart);
        g.fill(x0, y1 - 1, x1, y1, borderEnd);
        ci.cancel();
    }

}
