package infinityitemeditor.mixin;

import infinityitemeditor.tooltip.TooltipLines;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/** Shortens long item tooltips, after other mods added their lines. */
@Mixin(value = ItemStack.class, priority = 2000)
public abstract class TooltipLinesMixin {
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void infinityitemeditor$shorten(Item.TooltipContext context, Player player, TooltipFlag flag, CallbackInfoReturnable<List<Component>> cir) {
        cir.setReturnValue(TooltipLines.shorten(cir.getReturnValue()));
    }
}
