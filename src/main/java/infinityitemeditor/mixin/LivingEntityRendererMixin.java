package infinityitemeditor.mixin;

import infinityitemeditor.config.Config;
import infinityitemeditor.render.MobHeldItems;
import infinityitemeditor.tabs.MobDescriptions;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Fills in any mob's held items for {@link MobHeldItems}, and ensures nameplates still render
 * on invisible/disguised players when "Show invisible players & entities" is enabled (bypassing
 * team NameTagVisibility.NEVER and NAME_TAG_DISTANCE=0).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
    @Inject(method = "shouldShowName(Lnet/minecraft/world/entity/LivingEntity;D)Z", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$showInvisibleName(LivingEntity entity, double distSq, CallbackInfoReturnable<Boolean> cir) {
        if (MobDescriptions.keepsName(entity) && !Minecraft.getInstance().gui.hud.isHidden()) {
            cir.setReturnValue(true);
            return;
        }
        if (!Config.get().invisibleEntitiesVisible && !Config.get().forceNametags) return;
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player || entity == mc.getCameraEntity() || distSq > 64.0 * 64.0) return;
        if (entity instanceof Player || entity.hasCustomName()) {
            cir.setReturnValue(true);
            return;
        }
        if (mc.getConnection() != null && mc.getConnection().getPlayerInfo(entity.getUUID()) != null) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
            at = @At("TAIL"))
    private void infinityitemeditor$hands(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
        MobHeldItems.extract((LivingEntityRenderer<?, ?, ?>) (Object) this, entity, state);
        if (!Config.get().invisibleEntitiesVisible && !Config.get().forceNametags) return;
        Minecraft mc = Minecraft.getInstance();
        if (entity == mc.player || entity == mc.getCameraEntity() || state.distanceToCameraSq > 64.0 * 64.0) return;
        if (state.nameTag == null) {
            Component tag = null;
            if (entity instanceof Player) {
                tag = entity.getDisplayName();
            } else if (mc.getConnection() != null) {
                PlayerInfo info = mc.getConnection().getPlayerInfo(entity.getUUID());
                if (info != null && info.getProfile() != null) {
                    tag = infinityitemeditor.render.InvisiblePlayerNameplates.teamName(mc, info.getProfile().name());
                } else if (entity.hasCustomName()) {
                    tag = entity.getDisplayName();
                }
            } else if (entity.hasCustomName()) {
                tag = entity.getDisplayName();
            }
            if (tag != null) {
                state.nameTag = tag;
                if (state.nameTagAttachment == null) {
                    state.nameTagAttachment = entity.getAttachments().getNullable(
                            EntityAttachment.NAME_TAG, 0, entity.getYRot(partialTicks));
                }
            }
        }
    }
}
