package infinityitemeditor.mixin;

import infinityitemeditor.render.SpectatorHeads;
import net.minecraft.client.DebugQueryHandler;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands the answers about players in spectator mode to {@link SpectatorHeads}. */
@Mixin(DebugQueryHandler.class)
public abstract class DebugQueryHandlerMixin {
    @Inject(method = "handleResponse", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$spectators(int transactionId, @Nullable CompoundTag tag, CallbackInfoReturnable<Boolean> cir) {
        if (SpectatorHeads.answer(transactionId, tag)) cir.setReturnValue(true);
    }
}
