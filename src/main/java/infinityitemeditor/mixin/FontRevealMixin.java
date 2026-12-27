package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Style;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The reveal toggle: while on, obfuscated (§k) text is drawn as plain text. Every letter the game draws
 * is picked here, so this covers chat, the tab list, name tags, titles, tooltips, signs and the rest.
 * Only the drawing changes, so turning it off scrambles them again.
 */
@Mixin(Font.class)
public abstract class FontRevealMixin {
    @ModifyVariable(method = "getGlyph", at = @At("HEAD"), argsOnly = true)
    private Style infinityitemeditor$reveal(Style style) {
        return style.isObfuscated() && Config.get().chatRevealObfuscated ? style.withObfuscated(false) : style;
    }
}
