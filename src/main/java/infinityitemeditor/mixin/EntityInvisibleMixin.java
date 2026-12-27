package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Client-side toggle to render invisible players, armor stands, item frames, and other entities
 * as completely visible (as if invisibility were not applied).
 */
@Mixin(Entity.class)
public abstract class EntityInvisibleMixin {
    @Shadow
    public abstract Level level();

    @Inject(method = "isInvisible", at = @At("HEAD"), cancellable = true)
    private void infinity$showInvisible(CallbackInfoReturnable<Boolean> cir) {
        if (infinity$shown()) cir.setReturnValue(false);
    }

    @Inject(method = "isInvisibleTo", at = @At("HEAD"), cancellable = true)
    private void infinity$showInvisibleTo(Player player, CallbackInfoReturnable<Boolean> cir) {
        if (infinity$shown()) cir.setReturnValue(false);
    }

    /** Spectators have a setting of their own; the game would draw their head only 15% visible. */
    @Unique
    private boolean infinity$shown() {
        if (level() == null || !level().isClientSide()) return false;
        Config config = Config.get();
        return config.invisibleEntitiesVisible || config.spectatorsVisible && ((Entity) (Object) this).isSpectator();
    }
}
