package infinityitemeditor.mixin;

import infinityitemeditor.render.DisguiseModels;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Swaps a disguise for the player's own model while that option is on. */
@Mixin(EntityRenderDispatcher.class)
public abstract class EntityRenderDispatcherMixin {
    @Inject(method = "shouldRender(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z",
            at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$cullAsPlayer(Entity entity, Frustum frustum, double x, double y, double z,
            float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        Entity model = DisguiseModels.modelFor(entity);
        if (model != null) {
            cir.setReturnValue(((EntityRenderDispatcher) (Object) this).shouldRender(model, frustum, x, y, z, partialTicks));
        }
    }

    @Inject(method = "extractEntity(Lnet/minecraft/world/entity/Entity;F)Lnet/minecraft/client/renderer/entity/state/EntityRenderState;",
            at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$drawAsPlayer(Entity entity, float partialTicks, CallbackInfoReturnable<EntityRenderState> cir) {
        Entity model = DisguiseModels.modelFor(entity);
        if (model != null) {
            cir.setReturnValue(((EntityRenderDispatcher) (Object) this).extractEntity(model, partialTicks));
        }
    }
}
