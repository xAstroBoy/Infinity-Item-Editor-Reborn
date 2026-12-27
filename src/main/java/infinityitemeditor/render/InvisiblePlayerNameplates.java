package infinityitemeditor.render;

import infinityitemeditor.config.Config;
import infinityitemeditor.core.InventoryCopy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Real player names for disguises (LibsDisguises), drawn as the disguised entity's own name tag.
 * The disguise keeps the player's entity id, so a name is remembered by id from the player's
 * spawn, or asked from the server (needs op) for entities already disguised.
 */
public final class InvisiblePlayerNameplates {
    private static final Map<Integer, Tracked> BY_ID = new HashMap<>();
    /** Instances already asked about; a respawned disguise is a new instance. */
    private static final Map<Entity, Boolean> ASKED = new IdentityHashMap<>();
    private static long ticks;
    private static long askedAt;
    private static boolean waiting;

    private InvisiblePlayerNameplates() {
    }

    /** Called by the packet mixin, possibly before the first tick in a new level. */
    public static void rememberPlayerSpawn(int entityId, UUID playerId, String playerName) {
        Level level = Minecraft.getInstance().level;
        if (level == null || playerName == null || playerName.isBlank()) return;
        BY_ID.put(entityId, new Tracked(level, playerName));
    }

    public static @Nullable Component nameFor(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().forceNametags || entity == mc.player || entity == mc.getCameraEntity()) return null;
        Tracked tracked = BY_ID.get(entity.getId());
        if (tracked == null || tracked.level != entity.level()) return null;
        // An undisguised player already shows their own name.
        if (entity instanceof Player player && player.getGameProfile().name().equals(tracked.name)) return null;
        return teamName(mc, tracked.name);
    }

    /** The name as the player's own name tag shows it: with their team's color, prefix and suffix. */
    public static Component teamName(Minecraft mc, String name) {
        if (mc.level == null) return Component.literal(name);
        return PlayerTeam.formatNameForTeam(mc.level.getScoreboard().getPlayersTeam(name), Component.literal(name));
    }

    /** The real player name remembered for this entity, or null. */
    public static @Nullable String trackedName(Entity entity) {
        Tracked tracked = BY_ID.get(entity.getId());
        return tracked == null || tracked.level != entity.level() ? null : tracked.name;
    }

    public static void tick(Minecraft mc) {
        ticks++;
        BY_ID.values().removeIf(tracked -> tracked.level != mc.level);
        ASKED.keySet().removeIf(entity -> entity.isRemoved() || entity.level() != mc.level);
        if (!(Config.get().forceNametags || Config.get().revealDisguiseModels) || mc.level == null || mc.player == null || mc.getConnection() == null) return;
        // The query handler keeps one callback: one question at a time, retried after 3 seconds.
        if (!InventoryCopy.canFetch(mc) || InventoryCopy.busy()) return;
        long since = ticks - askedAt;
        if (since < 5 || waiting && since < 60) return;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || entity.getId() < 0 || BY_ID.containsKey(entity.getId()) || ASKED.containsKey(entity)
                    || entity.distanceToSqr(mc.player) > 64 * 64) continue;
            askedAt = ticks;
            waiting = true;
            Level level = mc.level;
            mc.getConnection().getDebugQueryHandler().queryEntityTag(entity.getId(), tag -> {
                waiting = false;
                if (mc.level != level || tag == null) return;
                ASKED.put(entity, true);
                String name = playerName(mc, tag);
                if (name != null) rememberPlayerSpawn(entity.getId(), null, name);
            });
            return;
        }
    }

    /** The name in the player list for this entity data, or null if it is not a listed player. */
    private static @Nullable String playerName(Minecraft mc, CompoundTag tag) {
        if (!tag.contains("playerGameType") || mc.getConnection() == null) return null;
        UUID uuid = tag.getIntArray("UUID").map(UUIDUtil::uuidFromIntArray).orElse(null);
        PlayerInfo info = uuid == null ? null : mc.getConnection().getPlayerInfo(uuid);
        return info == null ? null : info.getProfile().name();
    }

    private record Tracked(Level level, String name) {
    }
}
