package infinityitemeditor.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import infinityitemeditor.render.DescribedState;
import infinityitemeditor.tabs.MobDescriptions;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** Draws a ready-made mob's description under its name tag, which moves up to make room. */
@Mixin(EntityRenderer.class)
public abstract class MobDescriptionMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
    private void infinityitemeditor$describe(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
        ((DescribedState) state).infinityitemeditor$setDescription(
                state.nameTag == null ? List.of() : MobDescriptions.of(entity, state.distanceToCameraSq));
    }

    @Inject(method = "submitNameDisplay(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;I)V",
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;pushPose()V", shift = At.Shift.AFTER))
    private void infinityitemeditor$drawDescription(EntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera, int offset, CallbackInfo ci) {
        List<Component> lines = ((DescribedState) state).infinityitemeditor$description();
        if (state.nameTag == null) return;
        for (int i = lines.size() - 1; i >= 0; i--) {
            collector.submitNameTag(poseStack, state.nameTagAttachment, offset, lines.get(i), false, state.lightCoords, camera);
            poseStack.translate(0.0F, 9.0F * 1.15F * EntityRenderer.NAMETAG_SCALE, 0.0F);
        }
    }
}
