package infinityitemeditor.tabs;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Makes the ready-made mobs worth fighting: none is sluggish, hits like a wet noodle or never heals.
 * A mob hits once a second at most, that's fixed in the game. What entity data can change is how soon it gets there,
 * how far it reaches and how hard it hits, so that's what is raised here. Values that are higher already stay.
 */
final class MobTuning {
    private MobTuning() {
    }

    /** Mobs that fight with what's in their hands. */
    private static final Set<String> FIGHTERS = Set.of("zombie", "husk", "drowned", "zombie_villager", "zombified_piglin", "skeleton", "stray", "bogged",
            "parched", "wither_skeleton", "vindicator", "pillager", "evoker", "illusioner", "piglin", "piglin_brute");
    /** The fighters that aren't undead, so healing heals them. */
    private static final Set<String> LIVING = Set.of("vindicator", "pillager", "evoker", "illusioner", "piglin", "piglin_brute");
    /** Living things without a mob's extra data. */
    static final Set<String> NOT_MOBS = Set.of("mannequin", "armor_stand");
    /** The usual speed of the fighters that aren't slow by nature. */
    private static final Map<String, Double> SPEEDS = Map.of("evoker", 0.5, "illusioner", 0.5, "vindicator", 0.35, "pillager", 0.35, "piglin", 0.35, "piglin_brute", 0.35);

    /** @param snbt an entity with its id; the ones riding it are tuned as well */
    static String tune(String snbt) {
        try {
            CompoundTag entity = TagParser.parseCompoundFully(snbt);
            tune(entity);
            return entity.toString();
        } catch (CommandSyntaxException e) {
            throw new IllegalArgumentException("Bad mob data: " + e.getMessage(), e);
        }
    }

    private static void tune(CompoundTag entity) {
        for (Tag rider : entity.getListOrEmpty("Passengers")) {
            if (rider instanceof CompoundTag tag) tune(tag);
        }
        String id = path(entity.getStringOr("id", ""));
        if (NOT_MOBS.contains(id)) {
            entity.remove("drop_chances");
            entity.remove("PersistenceRequired");
            return;
        }
        if (entity.getBooleanOr("Invulnerable", false) || entity.getBooleanOr("NoAI", false)) return;

        Map<String, Double> stats = new LinkedHashMap<>();
        for (Tag tag : entity.getListOrEmpty("attributes")) {
            if (tag instanceof CompoundTag stat) stats.put(path(stat.getStringOr("id", "")), stat.getDoubleOr("base", 0));
        }
        double health = stats.getOrDefault("max_health", 0d);
        // Small ones are weak on purpose.
        if (health <= 20) return;

        if (FIGHTERS.contains(id)) {
            fighter(id, entity, stats, health);
            weapon(id, entity, stats, health);
            if (health >= 300) secondLife(id, entity);
        }
        bakeEffects(id, entity, stats);
        // A creeper leaves its effects behind as a cloud, and those would never end.
        if (health >= 40 && !id.equals("creeper")) heal(entity, health >= 400 ? 3 : health >= 150 ? 2 : 1);

        ListTag list = new ListTag();
        stats.forEach((name, base) -> {
            CompoundTag stat = new CompoundTag();
            stat.putString("id", "minecraft:" + name);
            stat.putDouble("base", base);
            list.add(stat);
        });
        entity.put("attributes", list);
    }

    private static void fighter(String id, CompoundTag entity, Map<String, Double> stats, double health) {
        double scale = stats.getOrDefault("scale", 1d);
        // A big mob at the same speed looks slower. Babies get half as much again from the game.
        double speed = entity.getBooleanOr("IsBaby", false) ? 0.28 : 0.33 + 0.03 * Math.max(0, scale - 1);
        raise(stats, "movement_speed", SPEEDS.getOrDefault(id, 0.23), speed);
        raise(stats, "attack_damage", 3, 6 + health / 40);
        // An iron golem tosses anything that can be pushed into the air, where it can't fight back.
        raise(stats, "knockback_resistance", 0, health >= 300 ? 1 : 0.6);
        raise(stats, "follow_range", 0, 48);
        raise(stats, "step_height", 0.6, Math.max(1, scale));
        String chest = entity.getCompoundOrEmpty("equipment").getCompoundOrEmpty("chest").getStringOr("id", "");
        if (chest.isEmpty() || chest.contains("leather") || chest.contains("elytra")) raise(stats, "armor", 2, Math.min(12, 4 + health / 80));
    }

    /** Raises a stat to at least that much, unless it's zero on purpose. */
    private static void raise(Map<String, Double> stats, String name, double usual, double least) {
        Double now = stats.get(name);
        if (now != null && now == 0) return;
        if ((now == null ? usual : now) < least) stats.put(name, Math.round(least * 1000) / 1000d);
    }

    /** Gives a boss a second life in the item in its off hand, unless that's a shield or a totem of its own. */
    private static void secondLife(String id, CompoundTag entity) {
        CompoundTag item = entity.getCompoundOrEmpty("equipment").getCompoundOrEmpty("offhand");
        String name = path(item.getStringOr("id", ""));
        CompoundTag components = item.getCompoundOrEmpty("components");
        if (item.isEmpty() || name.equals("shield") || name.equals("totem_of_undying") || components.contains("minecraft:death_protection")) return;
        try {
            components.merge(TagParser.parseCompoundFully("{" + MobKit.secondLife(!LIVING.contains(id)) + "}"));
        } catch (CommandSyntaxException e) {
            throw new IllegalStateException(e);
        }
        item.put("components", components);
    }

    private static void weapon(String id, CompoundTag entity, Map<String, Double> stats, double health) {
        CompoundTag item = entity.getCompoundOrEmpty("equipment").getCompoundOrEmpty("mainhand");
        if (item.isEmpty()) return;
        String name = path(item.getStringOr("id", ""));
        CompoundTag components = item.getCompoundOrEmpty("components");
        if (name.equals("bow") || name.equals("crossbow")) {
            // The time between shots is fixed, so each one has to count.
            int power = (int) Math.min(14, 5 + health / 50);
            CompoundTag enchantments = components.getCompoundOrEmpty("minecraft:enchantments");
            if (enchantments.getIntOr("minecraft:power", 0) < power) enchantments.put("minecraft:power", IntTag.valueOf(power));
            // Level 4 loads in a quarter of a second. At 5 the time is zero, and a mob then never gets it loaded.
            if (name.equals("crossbow")) enchantments.put("minecraft:quick_charge", IntTag.valueOf(4));
            components.put("minecraft:enchantments", enchantments);
        } else {
            // With a spear's charge, a mob runs away for seconds after every hit.
            if (name.endsWith("_spear")) components.put("!minecraft:kinetic_weapon", new CompoundTag());
            // Bare reach is under a block, so a mob has to bump into its target first.
            if (!components.contains("minecraft:attack_range")) {
                CompoundTag reach = new CompoundTag();
                reach.put("max_reach", FloatTag.valueOf((float) (2 + 0.4 * Math.max(0, stats.getOrDefault("scale", 1d) - 1))));
                components.put("minecraft:attack_range", reach);
            }
        }
        item.put("components", components);
    }

    /**
     * Strength and speed only change a mob's stats at the moment they're given, so they do nothing on a mob that spawns with them.
     * This puts what they'd add into the stats.
     */
    private static void bakeEffects(String id, CompoundTag entity, Map<String, Double> stats) {
        ListTag effects = entity.getListOrEmpty("active_effects");
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (!(effects.get(i) instanceof CompoundTag effect) || effect.getIntOr("duration", 0) != -1) continue;
            int level = effect.getIntOr("amplifier", 0) + 1;
            switch (path(effect.getStringOr("id", ""))) {
                case "strength" -> stats.merge("attack_damage", 3d + 3 * level, (now, more) -> now + 3 * level);
                case "speed" -> stats.put("movement_speed", stats.getOrDefault("movement_speed", SPEEDS.getOrDefault(id, 0.23)) * (1 + 0.2 * level));
                default -> {
                    continue;
                }
            }
            effects.remove(i);
        }
        if (effects.isEmpty()) entity.remove("active_effects");
    }

    /** Regeneration, which works on the undead too when they spawn with it: 0.8, 1.7 or 3.3 health a second for 1, 2 and 3. */
    private static void heal(CompoundTag entity, int amplifier) {
        ListTag effects = entity.getListOrEmpty("active_effects");
        for (int i = effects.size() - 1; i >= 0; i--) {
            if (!(effects.get(i) instanceof CompoundTag effect) || !path(effect.getStringOr("id", "")).equals("regeneration")) continue;
            if (effect.getIntOr("amplifier", 0) >= amplifier) return;
            effects.remove(i);
        }
        CompoundTag effect = new CompoundTag();
        effect.putString("id", "minecraft:regeneration");
        effect.put("amplifier", ByteTag.valueOf((byte) amplifier));
        effect.putInt("duration", -1);
        effect.putBoolean("show_particles", false);
        effects.add(effect);
        entity.put("active_effects", effects);
    }

    private static String path(String id) {
        return id.substring(id.indexOf(':') + 1);
    }
}
