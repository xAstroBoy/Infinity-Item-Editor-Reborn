package infinityitemeditor.mixin;

import infinityitemeditor.core.MissingBlock;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Left-clicking a missing texture cube that has no block around it any more. */
@Mixin(Minecraft.class)
public abstract class MissingBlockAttackMixin {
    @Inject(method = "startAttack", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$removeCube(CallbackInfoReturnable<Boolean> cir) {
        // true: the click is used up, and nothing behind the cube gets broken
        if (MissingBlock.attack()) cir.setReturnValue(true);
    }
}
