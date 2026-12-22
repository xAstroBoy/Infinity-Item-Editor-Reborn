package infinityitemeditor.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import infinityitemeditor.render.InvisiblePlayerNameplates;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FallingBlockRenderer;
import net.minecraft.client.renderer.entity.state.FallingBlockRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.RenderShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Vanilla draws nothing for a falling water or lava block, not even its name tag. */
@Mixin(FallingBlockRenderer.class)
public abstract class FallingBlockRendererMixin extends EntityRenderer<FallingBlockEntity, FallingBlockRenderState> {
    private FallingBlockRendererMixin(EntityRendererProvider.Context context) {
        super(context);
    }

    /** Also skipped when the block at its position is the same, as for a player disguised as water in water. */
    @Inject(method = "shouldRender(Lnet/minecraft/world/entity/item/FallingBlockEntity;Lnet/minecraft/client/renderer/culling/Frustum;DDDF)Z",
            at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$keepDisguise(FallingBlockEntity entity, Frustum frustum, double x, double y, double z,
            float partialTicks, CallbackInfoReturnable<Boolean> cir) {
        if (InvisiblePlayerNameplates.nameFor(entity) != null) cir.setReturnValue(true);
    }

    @Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/FallingBlockRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
            at = @At("TAIL"))
    private void infinityitemeditor$fluidName(FallingBlockRenderState state, PoseStack pose, SubmitNodeCollector collector,
            CameraRenderState camera, CallbackInfo ci) {
        if (state.nameTag != null && state.movingBlockRenderState.blockState.getRenderShape() != RenderShape.MODEL) {
            this.submitNameDisplay(state, pose, collector, camera);
        }
    }
}
