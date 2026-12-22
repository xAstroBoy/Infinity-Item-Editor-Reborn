package infinityitemeditor.mixin;

import infinityitemeditor.render.InvisiblePlayerNameplates;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityAttachment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Shows a disguised player's real name over whatever they look like. */
@Mixin(EntityRenderer.class)
public abstract class DisguiseNameTagMixin {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/client/renderer/entity/state/EntityRenderState;F)V", at = @At("TAIL"))
    private void infinityitemeditor$realName(Entity entity, EntityRenderState state, float partialTicks, CallbackInfo ci) {
        Component name = InvisiblePlayerNameplates.nameFor(entity);
        if (name == null || state.distanceToCameraSq > 4096) return;
        state.nameTag = name;
        state.nameTagAttachment = entity.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTicks));
    }
}
