package infinityitemeditor.mixin;

import infinityitemeditor.render.BlockLookModel;
import net.minecraft.client.color.block.BlockColors;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** An item model that names a block without one (lava, fire, portals) draws the block, not the missing texture. */
@Mixin(ModelManager.class)
public abstract class ModelManagerMixin {
    @Shadow
    private Map<Identifier, ItemModel> bakedItemStackModels;
    @Shadow
    @Final
    private BlockColors blockColors;

    /** Empty for the IDs that really have no look. */
    @Unique
    private final Map<Identifier, Optional<ItemModel>> infinityitemeditor$blockLooks = new ConcurrentHashMap<>();

    @Inject(method = "getItemModel", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$blockLook(Identifier id, CallbackInfoReturnable<ItemModel> cir) {
        if (bakedItemStackModels.isEmpty() || bakedItemStackModels.containsKey(id)) return;
        infinityitemeditor$blockLooks.computeIfAbsent(id, key -> Optional.ofNullable(
                BlockLookModel.create(key, (ModelManager) (Object) this, blockColors, bakedItemStackModels))).ifPresent(cir::setReturnValue);
    }

    /** The textures moved, so the looks have to be made again. */
    @Inject(method = "apply", at = @At("TAIL"))
    private void infinityitemeditor$forgetLooks(CallbackInfo ci) {
        infinityitemeditor$blockLooks.clear();
    }
}
