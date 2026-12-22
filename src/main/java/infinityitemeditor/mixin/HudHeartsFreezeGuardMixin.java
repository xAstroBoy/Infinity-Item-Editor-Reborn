package infinityitemeditor.mixin;

import net.minecraft.client.gui.Hud;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Prevents client render-thread freezes in Survival mode when holding/wearing items with
 * extreme {@code max_health} / {@code max_absorption} attributes (e.g. {@code 1.79E308}).
 *
 * <p>MC 26.x's {@code GuiRenderState.navigateToAboveHighestElementWithIntersectingBounds} is O(N^2)
 * for overlapping sprites, so rendering thousands (or Integer.MAX_VALUE) of stacked hearts
 * hard-freezes the game. Clamping rendered HUD hearts to 100 HP (50 hearts) + 100 absorption HP
 * keeps full Survival stats intact while guaranteeing the HUD never hangs.
 */
@Mixin(Hud.class)
public abstract class HudHeartsFreezeGuardMixin {
    private static final float MAX_RENDERED_HEALTH = 100.0F;
    private static final int MAX_RENDERED_INT = 100;

    @ModifyVariable(method = "extractHearts", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float infinityitemeditor$clampMaxHealth(float maxHealth) {
        if (!Float.isFinite(maxHealth) || maxHealth > MAX_RENDERED_HEALTH) {
            return MAX_RENDERED_HEALTH;
        }
        return Math.max(0.0F, maxHealth);
    }

    @ModifyVariable(method = "extractHearts", at = @At("HEAD"), argsOnly = true, ordinal = 4)
    private int infinityitemeditor$clampCurrentHealth(int currentHealth) {
        return Math.clamp(currentHealth, 0, MAX_RENDERED_INT);
    }

    @ModifyVariable(method = "extractHearts", at = @At("HEAD"), argsOnly = true, ordinal = 5)
    private int infinityitemeditor$clampDisplayHealth(int displayHealth) {
        return Math.clamp(displayHealth, 0, MAX_RENDERED_INT);
    }

    @ModifyVariable(method = "extractHearts", at = @At("HEAD"), argsOnly = true, ordinal = 6)
    private int infinityitemeditor$clampAbsorption(int absorption) {
        return Math.clamp(absorption, 0, MAX_RENDERED_INT);
    }
}
