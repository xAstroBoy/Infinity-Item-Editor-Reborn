package infinityitemeditor.render;

import com.mojang.authlib.GameProfile;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.InventoryCopy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.RemotePlayer;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ServerboundEntityTagQueryPacket;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.level.GameType;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * The see-through heads of players in spectator mode, as spectators see each other, for a player
 * in any game mode. A server only sends spectators to other spectators, but it answers an
 * operator's question about an entity's data (vanilla's F3+I), so their position is asked for a
 * few times a second and a stand-in is put there. The question needs the entity's id, which a
 * player keeps until they leave: it is known once they have been in view, in any game mode.
 */
public final class SpectatorHeads {
    /** Ticks from an answer to the next question about the same player. */
    private static final int PAUSE = 3;
    /** The server says nothing about an entity in another world: ask again after a while. */
    private static final int TIMEOUT = 40, RETRY = 60;
    /** Own numbers, so the game's query handler and its single callback stay free for others. */
    private static final int FIRST_TRANSACTION = -1_000_000_000;

    private static @Nullable ClientPacketListener connection;
    private static final Map<UUID, Integer> IDS = new HashMap<>();
    private static final Map<UUID, Watched> WATCHED = new HashMap<>();
    private static final Map<Integer, UUID> ASKED = new HashMap<>();
    private static int transaction = FIRST_TRANSACTION;
    private static int ticks;

    private SpectatorHeads() {
    }

    private static final class Watched {
        private @Nullable Head head;
        private int askedAt;
        private int nextAt;
        private boolean waiting;
        /** Ticks between the last two answers: the head takes as long to get to its new place. */
        private int answeredAt;
    }

    public static void tick(Minecraft mc) {
        ticks++;
        if (connection != mc.getConnection()) {
            connection = mc.getConnection();
            IDS.clear();
            clear();
        }
        if (connection == null || mc.level == null || mc.player == null) return;
        Set<UUID> inView = new HashSet<>();
        for (AbstractClientPlayer player : mc.level.players()) {
            if (player instanceof Head || player.getId() < 0) continue;
            IDS.put(player.getUUID(), player.getId());
            inView.add(player.getUUID());
        }
        if (!Config.get().spectatorsVisible || !InventoryCopy.canFetch(mc)) {
            if (!WATCHED.isEmpty()) clear();
            return;
        }
        Set<UUID> spectators = new HashSet<>();
        for (PlayerInfo info : connection.getOnlinePlayers()) {
            UUID id = info.getProfile().id();
            // In spectator yourself, the server sends them.
            if (info.getGameMode() == GameType.SPECTATOR && !inView.contains(id) && IDS.containsKey(id)) spectators.add(id);
        }
        WATCHED.entrySet().removeIf(entry -> {
            if (spectators.contains(entry.getKey())) return false;
            remove(entry.getValue());
            return true;
        });
        for (UUID id : spectators) {
            Watched watched = WATCHED.computeIfAbsent(id, key -> new Watched());
            if (watched.head != null && (watched.head.level() != mc.level || watched.head.isRemoved())) remove(watched);
            if (watched.waiting && ticks - watched.askedAt > TIMEOUT) {
                // No answer: they are in another world.
                watched.waiting = false;
                watched.nextAt = ticks + RETRY;
                ASKED.values().remove(id);
                remove(watched);
            }
            if (watched.waiting || ticks < watched.nextAt) continue;
            watched.waiting = true;
            watched.askedAt = ticks;
            ASKED.put(--transaction, id);
            connection.send(new ServerboundEntityTagQueryPacket(transaction, IDS.get(id)));
        }
    }

    /** The server's answer to a question; false when it was not asked here. */
    public static boolean answer(int transactionId, @Nullable CompoundTag tag) {
        if (transactionId >= FIRST_TRANSACTION) return false;
        UUID id = ASKED.remove(transactionId);
        Watched watched = id == null ? null : WATCHED.get(id);
        if (watched == null) return true;
        watched.waiting = false;
        watched.nextAt = ticks + PAUSE;
        Minecraft mc = Minecraft.getInstance();
        PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(id);
        if (tag == null || info == null || mc.level == null) return true;
        // The id belongs to someone else now.
        if (!id.equals(tag.getIntArray("UUID").map(UUIDUtil::uuidFromIntArray).orElse(null))) {
            IDS.remove(id);
            return true;
        }
        ListTag pos = tag.getListOrEmpty("Pos"), rotation = tag.getListOrEmpty("Rotation");
        if (pos.size() != 3 || rotation.size() != 2) return true;
        double x = pos.getDoubleOr(0, 0), y = pos.getDoubleOr(1, 0), z = pos.getDoubleOr(2, 0);
        float yaw = rotation.getFloatOr(0, 0), pitch = rotation.getFloatOr(1, 0);
        Head head = watched.head;
        if (head == null) {
            head = new Head(mc.level, info.getProfile());
            head.setId(-2_000_000 - IDS.get(id));
            // The player's own UUID must stay free for when the server sends them again.
            head.setUUID(UUID.randomUUID());
            head.setInvisible(true);
            head.place(x, y, z, yaw, pitch);
            mc.level.addEntity(head);
            watched.head = head;
        } else {
            head.moveTo(x, y, z, yaw, pitch, Math.clamp(ticks - watched.answeredAt, 1, 20));
        }
        watched.answeredAt = ticks;
        return true;
    }

    private static void remove(Watched watched) {
        if (watched.head != null) watched.head.discard();
        watched.head = null;
    }

    private static void clear() {
        WATCHED.values().forEach(SpectatorHeads::remove);
        WATCHED.clear();
        ASKED.clear();
    }

    /** Stands where the spectator is. The game draws only the head of a player in spectator mode. */
    private static final class Head extends RemotePlayer {
        private double toX, toY, toZ;
        private float toYaw, toPitch;
        private int steps;

        private Head(ClientLevel level, GameProfile profile) {
            super(level, profile);
        }

        @Override
        protected @Nullable PlayerInfo getPlayerInfo() {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            GameProfile profile = getGameProfile();
            return connection == null || profile == null ? null : connection.getPlayerInfo(profile.id());
        }

        @Override
        public GameType gameMode() {
            return GameType.SPECTATOR;
        }

        @Override
        public boolean isModelPartShown(PlayerModelPart part) {
            return true;
        }

        private void place(double x, double y, double z, float yaw, float pitch) {
            snapTo(x, y, z, yaw, pitch);
            yHeadRot = yHeadRotO = yBodyRot = yBodyRotO = yaw;
            steps = 0;
        }

        private void moveTo(double x, double y, double z, float yaw, float pitch, int time) {
            if (distanceToSqr(x, y, z) > 64 * 64) {
                place(x, y, z, yaw, pitch);
                return;
            }
            toX = x;
            toY = y;
            toZ = z;
            toYaw = yaw;
            toPitch = pitch;
            steps = time;
        }

        /** Only glides to the last known place: no physics, no pushing. */
        @Override
        public void tick() {
            setOldPosAndRot();
            yHeadRotO = yHeadRot;
            yBodyRotO = yBodyRot;
            if (steps <= 0) return;
            float part = 1f / steps--;
            setPos(Mth.lerp(part, getX(), toX), Mth.lerp(part, getY(), toY), Mth.lerp(part, getZ(), toZ));
            setYRot(getYRot() + Mth.wrapDegrees(toYaw - getYRot()) * part);
            setXRot(Mth.lerp(part, getXRot(), toPitch));
            yHeadRot = yBodyRot = getYRot();
        }
    }
}
