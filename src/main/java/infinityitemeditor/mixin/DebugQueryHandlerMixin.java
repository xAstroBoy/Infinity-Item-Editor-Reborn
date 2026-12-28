package infinityitemeditor.mixin;

import infinityitemeditor.render.InvisiblePlayerNameplates;
import infinityitemeditor.render.SpectatorHeads;
import net.minecraft.client.DebugQueryHandler;
import net.minecraft.nbt.CompoundTag;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Hands their answers to {@link SpectatorHeads} and {@link InvisiblePlayerNameplates}. */
@Mixin(DebugQueryHandler.class)
public abstract class DebugQueryHandlerMixin {
    @Inject(method = "handleResponse", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$answers(int transactionId, @Nullable CompoundTag tag, CallbackInfoReturnable<Boolean> cir) {
        if (InvisiblePlayerNameplates.answer(transactionId, tag) || SpectatorHeads.answer(transactionId, tag)) cir.setReturnValue(true);
    }
}
