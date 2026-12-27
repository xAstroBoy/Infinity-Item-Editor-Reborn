package infinityitemeditor.mixin;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The game names enchantment levels only up to 10: higher ones show their number, not "enchantment.level.255". */
@Mixin(Enchantment.class)
public abstract class EnchantmentLevelMixin {
    /** Not required: another mod that names the levels may have taken the call already. */
    @Redirect(method = "getFullname", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/network/chat/Component;translatable(Ljava/lang/String;)Lnet/minecraft/network/chat/MutableComponent;"))
    private static MutableComponent infinityitemeditor$levelNumber(String key) {
        return Component.translatableWithFallback(key, key.substring(key.lastIndexOf('.') + 1));
    }
}
