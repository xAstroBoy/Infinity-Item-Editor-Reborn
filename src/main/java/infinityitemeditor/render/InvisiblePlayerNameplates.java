package infinityitemeditor.render;

import infinityitemeditor.config.Config;
import infinityitemeditor.core.InventoryCopy;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundEntityTagQueryPacket;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.scores.PlayerTeam;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Real player names for disguises (LibsDisguises), drawn as the disguised entity's own name tag,
 * and names for what is invisible. A disguise keeps the player's entity id, so a name is
 * remembered by id from the player's spawn, or asked from the server (needs op) for entities
 * already disguised.
 */
public final class InvisiblePlayerNameplates {
    /** Ticks between rounds of questions, and how many go out in one. */
    private static final int PAUSE = 4, ROUND = 3;
    /** Ticks after which a question counts as lost, and after which it is asked again. */
    private static final int TIMEOUT = 60, RETRY = 200;
    private static final int MAX_WAITING = 9;
    /** Own numbers, so the game's query handler stays free. {@link SpectatorHeads} has those from its first one down. */
    private static final int FIRST_TRANSACTION = -500_000_000, LAST_TRANSACTION = -1_000_000_000;

    private static final Map<Integer, Tracked> BY_ID = new HashMap<>();
    /** When to ask about an entity again; never once answered. A respawned disguise is a new instance. */
    private static final Map<Entity, Long> NEXT = new IdentityHashMap<>();
    private static final Map<Integer, Question> WAITING = new HashMap<>();
    private static int transaction = FIRST_TRANSACTION;
    private static long ticks;

    private InvisiblePlayerNameplates() {
    }

    /** Showing what is invisible also shows who is behind a disguise. */
    private static boolean on() {
        return Config.get().forceNametags || Config.get().invisibleEntitiesVisible;
    }

    /** Called by the packet mixin, possibly before the first tick in a new level. */
    public static void rememberPlayerSpawn(int entityId, UUID playerId, String playerName) {
        Level level = Minecraft.getInstance().level;
        if (level == null || playerName == null || playerName.isBlank()) return;
        BY_ID.put(entityId, new Tracked(level, playerName));
    }

    public static @Nullable Component nameFor(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!on() || entity == mc.player || entity == mc.getCameraEntity()) return null;
        Tracked tracked = BY_ID.get(entity.getId());
        if (tracked == null || tracked.level != entity.level()) return null;
        // An undisguised player already shows their own name.
        if (entity instanceof Player player && player.getGameProfile().name().equals(tracked.name)) return null;
        return teamName(mc, tracked.name);
    }

    /** For an invisible entity that is being shown: its own name, or what kind of mob it is. */
    public static @Nullable Component invisibleName(Entity entity) {
        Minecraft mc = Minecraft.getInstance();
        if (!Config.get().invisibleEntitiesVisible || entity == mc.player || entity == mc.getCameraEntity()
                || !((HiddenEntity) entity).infinityitemeditor$reallyInvisible()) return null;
        if (entity instanceof Player || entity.hasCustomName()) return entity.getDisplayName();
        // Armor stands and frames are decoration: a name on each would only be clutter.
        if (!(entity instanceof LivingEntity) || entity instanceof ArmorStand) return null;
        return entity.getType().getDescription().copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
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
        NEXT.keySet().removeIf(entity -> entity.isRemoved() || entity.level() != mc.level);
        WAITING.values().removeIf(question -> ticks - question.at > TIMEOUT || question.entity.level() != mc.level);
        if (ticks % PAUSE != 0 || !(on() || Config.get().revealDisguiseModels) || mc.level == null || !InventoryCopy.canFetch(mc)) return;
        int free = Math.min(ROUND, MAX_WAITING - WAITING.size());
        if (free <= 0) return;
        List<Entity> unknown = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || entity.getId() < 0 || BY_ID.containsKey(entity.getId())
                    || NEXT.getOrDefault(entity, 0L) > ticks || entity.distanceToSqr(mc.player) > 64 * 64) continue;
            unknown.add(entity);
        }
        // Mobs first, as most disguises are one, and the nearest of them.
        unknown.sort(Comparator.<Entity, Boolean>comparing(entity -> !(entity instanceof LivingEntity))
                .thenComparingDouble(entity -> entity.distanceToSqr(mc.player)));
        for (Entity entity : unknown.subList(0, Math.min(free, unknown.size()))) {
            if (--transaction <= LAST_TRANSACTION) transaction = FIRST_TRANSACTION - 1;
            NEXT.put(entity, ticks + RETRY);
            WAITING.put(transaction, new Question(entity, ticks));
            mc.getConnection().send(new ServerboundEntityTagQueryPacket(transaction, entity.getId()));
        }
    }

    /** The server's answer to a question; false when it was not asked here. */
    public static boolean answer(int transactionId, @Nullable CompoundTag tag) {
        if (transactionId >= FIRST_TRANSACTION || transactionId <= LAST_TRANSACTION) return false;
        Question question = WAITING.remove(transactionId);
        Minecraft mc = Minecraft.getInstance();
        if (question == null || tag == null || question.entity.level() != mc.level) return true;
        NEXT.put(question.entity, Long.MAX_VALUE);
        String name = playerName(mc, tag);
        if (name != null) rememberPlayerSpawn(question.entity.getId(), null, name);
        return true;
    }

    /** The player's name in this entity data, or null if it is not a player's. */
    private static @Nullable String playerName(Minecraft mc, CompoundTag tag) {
        if (!tag.contains("playerGameType") || mc.getConnection() == null) return null;
        UUID uuid = tag.getIntArray("UUID").map(UUIDUtil::uuidFromIntArray).orElse(null);
        PlayerInfo info = uuid == null ? null : mc.getConnection().getPlayerInfo(uuid);
        if (info != null) return info.getProfile().name();
        // Not in the player list, as when vanished: Bukkit servers keep the name in the data.
        String known = tag.getCompoundOrEmpty("bukkit").getStringOr("lastKnownName", "");
        return known.isBlank() ? null : known;
    }

    private record Tracked(Level level, String name) {
    }

    private record Question(Entity entity, long at) {
    }
}
