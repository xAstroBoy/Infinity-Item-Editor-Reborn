package infinityitemeditor.render;

import com.mojang.authlib.GameProfile;
import infinityitemeditor.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.PlayerModelPart;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Draws disguised players as themselves: a stand-in player, never added to the world, is
 * rendered where the disguise is. Only this client's view changes.
 */
public final class DisguiseModels {
    private static final Map<Entity, Model> MODELS = new IdentityHashMap<>();

    private DisguiseModels() {
    }

    /** The player to draw instead of this entity, or null to draw it as it is. */
    public static @Nullable Entity modelFor(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().revealDisguiseModels || entity instanceof Model || entity == mc.player
                || entity == mc.getCameraEntity() || mc.getConnection() == null
                || !(entity.level() instanceof ClientLevel level)) {
            return null;
        }
        String name = InvisiblePlayerNameplates.trackedName(entity);
        if (name == null) return null;
        // Not disguised: a player under their own name.
        if (entity instanceof Player player && player.getGameProfile().name().equals(name)) return null;
        Model model = MODELS.get(entity);
        if (model == null || model.level() != level || !model.getGameProfile().name().equals(name)) {
            PlayerInfo info = mc.getConnection().getPlayerInfo(name);
            if (info == null) return null;
            model = new Model(level, info.getProfile());
            model.setId(-1_000_000 - entity.getId());
            MODELS.put(entity, model);
        }
        model.follow(entity);
        return model;
    }

    /** Animates the walking legs, and forgets stand-ins whose disguise is gone. */
    public static void tick(Minecraft mc) {
        MODELS.keySet().removeIf(entity -> entity.isRemoved() || entity.level() != mc.level);
        MODELS.forEach((entity, model) -> {
            double dx = entity.getX() - entity.xo;
            double dz = entity.getZ() - entity.zo;
            model.walkAnimation.update(Math.min((float) Math.sqrt(dx * dx + dz * dz) * 4.0f, 1.0f), 0.4f, 1.0f);
        });
    }

    private static final class Model extends RemotePlayer {
        private Model(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        /** All skin layers: the stand-in never receives the player's own settings. */
        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return true;
        }

        private void follow(Entity from) {
            setPos(from.getX(), from.getY(), from.getZ());
            xo = from.xo;
            yo = from.yo;
            zo = from.zo;
            xOld = from.xOld;
            yOld = from.yOld;
            zOld = from.zOld;
            tickCount = from.tickCount;
            setYRot(from.getYRot());
            setXRot(from.getXRot());
            yRotO = from.yRotO;
            xRotO = from.xRotO;
            setOnGround(from.onGround());
            setShiftKeyDown(from.isShiftKeyDown());
            setPose(from.getPose());
            if (from instanceof LivingEntity living) {
                yBodyRot = living.yBodyRot;
                yBodyRotO = living.yBodyRotO;
                yHeadRot = living.yHeadRot;
                yHeadRotO = living.yHeadRotO;
                for (EquipmentSlot slot : EquipmentSlot.values()) {
                    setItemSlot(slot, living.getItemBySlot(slot));
                }
            } else {
                yBodyRot = yHeadRot = from.getYRot();
                yBodyRotO = yHeadRotO = from.yRotO;
            }
        }
    }
}
