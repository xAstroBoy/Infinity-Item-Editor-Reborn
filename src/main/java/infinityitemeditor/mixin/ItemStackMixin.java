package infinityitemeditor.mixin;

import infinityitemeditor.tooltip.ContainerPreview;
import infinityitemeditor.tooltip.MapPreview;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Optional;

/** Adds the container preview (shulker boxes, chests with contents...) to item tooltips. */
@Mixin(ItemStack.class)
public abstract class ItemStackMixin {
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void infinityitemeditor$containerPreview(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (cir.getReturnValue().isPresent()) return;
        ContainerPreview preview = ContainerPreview.of((ItemStack) (Object) this);
        if (preview != null) {
            cir.setReturnValue(Optional.of(preview));
            return;
        }
        MapPreview map = MapPreview.of((ItemStack) (Object) this);
        if (map != null) cir.setReturnValue(Optional.of(map));
    }
}
