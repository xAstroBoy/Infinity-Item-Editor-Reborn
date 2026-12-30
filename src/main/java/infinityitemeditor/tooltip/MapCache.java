package infinityitemeditor.tooltip;

import infinityitemeditor.compat.LoaderPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.LevelResource;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * The server only sends a map's picture while you hold it or see it framed. Every picture that
 * arrives is kept in infinityitemeditor-data/maps/&lt;server&gt;/&lt;id&gt;.bin, so saved items still preview.
 */
public final class MapCache {
    private static final int SIZE = 128 * 128;
    private static final Map<Path, Optional<MapItemSavedData>> LOADED = new HashMap<>();
    private static final Map<Path, byte[]> PENDING = new ConcurrentHashMap<>();
    private static final ScheduledExecutorService WRITER = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "IIE map cache");
        thread.setDaemon(true);
        return thread;
    });

    private MapCache() {
    }

    /** Called after a map packet was applied. */
    public static void store(MapId id) {
        Minecraft mc = Minecraft.getInstance();
        Path file = file(id);
        if (mc.level == null || file == null) return;
        MapItemSavedData data = mc.level.getMapData(id);
        if (data == null) return;
        LOADED.remove(file);
        // Held maps update many times a second: write the newest picture once, a little later.
        if (PENDING.put(file, data.colors.clone()) == null) {
            WRITER.schedule(() -> write(file), 3, TimeUnit.SECONDS);
        }
    }

    /** The kept picture of a map on this server or world, or null. */
    public static @Nullable MapItemSavedData load(MapId id) {
        Path file = file(id);
        if (file == null) return null;
        return LOADED.computeIfAbsent(file, MapCache::read).orElse(null);
    }

    private static Optional<MapItemSavedData> read(Path file) {
        Minecraft mc = Minecraft.getInstance();
        try {
            byte[] colors = PENDING.get(file);
            if (colors == null) {
                if (!Files.isRegularFile(file)) return Optional.empty();
                colors = Files.readAllBytes(file);
            }
            if (colors.length != SIZE || mc.level == null) return Optional.empty();
            MapItemSavedData data = MapItemSavedData.createForClient((byte) 0, false, mc.level.dimension());
            System.arraycopy(colors, 0, data.colors, 0, SIZE);
            return Optional.of(data);
        } catch (IOException e) {
            return Optional.empty();
        }
    }

    private static void write(Path file) {
        byte[] colors = PENDING.remove(file);
        if (colors == null) return;
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, colors);
        } catch (IOException e) {
            System.err.println("Could not save map preview " + file + ": " + e);
        }
    }

    /** Map ids repeat between servers, so each server and world has its own folder. */
    private static @Nullable Path file(MapId id) {
        Minecraft mc = Minecraft.getInstance();
        String key;
        if (mc.getSingleplayerServer() != null) {
            key = "world_" + mc.getSingleplayerServer().getWorldPath(LevelResource.ROOT).normalize().getFileName();
        } else if (mc.getCurrentServer() != null) {
            key = "server_" + mc.getCurrentServer().ip.toLowerCase(java.util.Locale.ROOT);
        } else {
            return null;
        }
        return LoaderPlatform.gameDir().resolve("infinityitemeditor-data").resolve("maps")
                .resolve(key.replaceAll("[^a-zA-Z0-9._-]", "_")).resolve(id.id() + ".bin");
    }
}
