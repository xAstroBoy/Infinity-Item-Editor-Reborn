package infinityitemeditor.render;

import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Client-only invisible armor-stand passengers for nameplates on invisible players.
 *
 * This class deliberately uses the Level/position constructor and the one-argument
 * passenger API, which are shared by the supported 26.3 and 26.4 loader targets.
 */
public final class InvisiblePlayerNameplates {
    private static final Map<UUID, ArmorStand> PLATES = new HashMap<>();
    private static Level activeLevel;

    private InvisiblePlayerNameplates() {
    }

    public static void tick(Minecraft minecraft, boolean enabled) {
        if (minecraft.level == null || minecraft.player == null) {
            clear();
            return;
        }

        Level level = minecraft.level;
        if (activeLevel != level) {
            clear();
            activeLevel = level;
        }

        if (!enabled) {
            clear();
            return;
        }

        Set<UUID> wanted = new HashSet<>();
        for (Player player : level.players()) {
            if (player == minecraft.player || !player.isInvisibleTo(minecraft.player)) continue;

            UUID uuid = player.getUUID();
            wanted.add(uuid);

            ArmorStand plate = PLATES.get(uuid);
            if (plate == null || plate.isRemoved()) {
                // The position constructor avoids depending on the loader's EntityType registry access.
                plate = new ArmorStand(level, player.getX(), player.getY(), player.getZ());
                plate.setInvisible(true);
                plate.setNoBasePlate(true);
                plate.setNoGravity(true);
                plate.setSilent(true);
                plate.setCustomName(player.getName());
                plate.setCustomNameVisible(true);

                if (!level.addFreshEntity(plate) || !plate.startRiding(player)) {
                    plate.discard();
                    continue;
                }
                PLATES.put(uuid, plate);
            } else {
                // Keep the label in sync if the player's display name changes.
                if (!player.getName().equals(plate.getCustomName())) {
                    plate.setCustomName(player.getName());
                }
                if (plate.getVehicle() != player) {
                    plate.stopRiding();
                    plate.startRiding(player);
                }
            }
        }

        PLATES.entrySet().removeIf(entry -> {
            if (wanted.contains(entry.getKey()) && !entry.getValue().isRemoved()) return false;
            entry.getValue().discard();
            return true;
        });
    }

    public static void clear() {
        for (ArmorStand plate : PLATES.values()) {
            if (!plate.isRemoved()) plate.discard();
        }
        PLATES.clear();
        activeLevel = null;
    }
}
