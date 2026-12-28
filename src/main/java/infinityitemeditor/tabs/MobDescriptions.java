package infinityitemeditor.tabs;

import infinityitemeditor.config.Config;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

/**
 * The line of lore of each ready-made mob, to show under its name in the world. A mob can't carry it, so it's looked
 * up by the mob's kind and name, and only players with this mod see it.
 */
public final class MobDescriptions {
    private static final int WIDTH = 34;
    /** Blocks away, squared. */
    private static final int DISTANCE = 24 * 24;

    private static CompletableFuture<Map<String, List<Component>>> all;

    private MobDescriptions() {
    }

    /** @return the lines under the mob's name, empty when it isn't one of the ready-made mobs */
    public static List<Component> of(Entity entity, double distanceSq) {
        return distanceSq > DISTANCE || !Config.get().mobDescriptions ? List.of() : find(entity);
    }

    /**
     * If it's a ready-made mob that's only invisible to hide the body under its costume, such as a ball that's just a
     * head. The game leaves out the names of invisible mobs, but theirs should show.
     */
    public static boolean keepsName(Entity entity) {
        return entity.isCustomNameVisible() && entity.isInvisible() && !entity.isVehicle() && !find(entity).isEmpty();
    }

    private static List<Component> find(Entity entity) {
        Component name = entity instanceof Player ? null : entity.getCustomName();
        if (name == null) return List.of();
        if (all == null) all = CompletableFuture.supplyAsync(MobDescriptions::load);
        if (!all.isDone() || all.isCompletedExceptionally()) return List.of();
        return all.join().getOrDefault(BuiltInRegistries.ENTITY_TYPE.getKey(entity.getType()).getPath() + " " + name.getString(), List.of());
    }

    private static Map<String, List<Component>> load() {
        Map<String, List<Component>> out = new HashMap<>();
        for (List<MobKit.Mob> mobs : List.of(MobPresets.all(), MobShops.all())) {
            for (MobKit.Mob mob : mobs) out.put(mob.entity() + " " + mob.plainName(), wrap(mob.lore()));
        }
        return out;
    }

    private static List<Component> wrap(String text) {
        List<Component> out = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            if (!line.isEmpty() && line.length() + 1 + word.length() > WIDTH) {
                out.add(gray(line));
                line.setLength(0);
            }
            if (!line.isEmpty()) line.append(' ');
            line.append(word);
        }
        out.add(gray(line));
        return out;
    }

    private static Component gray(StringBuilder line) {
        return Component.literal(line.toString()).withStyle(ChatFormatting.GRAY);
    }
}
