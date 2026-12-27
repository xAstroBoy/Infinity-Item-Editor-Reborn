package infinityitemeditor.collection;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;

import java.util.Set;
import java.util.regex.Pattern;

/** Decides when two items in the Void are the same thing. */
final class VoidKey {
    private static final String DAMAGE = "minecraft:damage";

    private VoidKey() {
    }

    /**
     * What makes the item itself: everything but its wear, and its colors if those don't count. Null if nothing
     * is left that a normal item wouldn't have, as with a used sword.
     */
    static CompoundTag of(CompoundTag item, boolean ignoreColors) {
        CompoundTag key = item.copy();
        key.remove("count");
        CompoundTag components = key.getCompoundOrEmpty("components");
        components.remove(DAMAGE);
        components.remove("minecraft:repair_cost");
        // A loaded crossbow is the same crossbow.
        if (plainArrows(components)) components.remove("minecraft:charged_projectiles");
        if (components.isEmpty()) return null;
        if (ignoreColors) {
            components.remove("minecraft:dyed_color");
            components.remove("minecraft:base_color");
            ListTag patterns = components.getListOrEmpty("minecraft:banner_patterns");
            for (int i = 0; i < patterns.size(); i++) patterns.getCompoundOrEmpty(i).remove("color");
        }
        return key;
    }

    /**
     * Parts that anyone can put on an item without commands, and the glint of server menu buttons. Enchantments,
     * potions and names are looked at closer.
     */
    private static final Set<String> ORDINARY = Set.of(DAMAGE, "minecraft:repair_cost", "minecraft:dyed_color", "minecraft:trim",
            "minecraft:base_color", "minecraft:banner_patterns", "minecraft:map_id", "minecraft:enchantment_glint_override");
    private static final Pattern GEAR = Pattern.compile("minecraft:(.*_(sword|axe|pickaxe|shovel|hoe|spear|helmet|chestplate|leggings|boots|on_a_stick)"
            + "|bow|crossbow|trident|mace|elytra|shield|fishing_rod|shears|flint_and_steel|brush|enchanted_book)");
    /** The highest level survival has, for any enchantment. */
    private static final int MAX_LEVEL = 5;

    /** If it's a thing players make all the time: normal enchantments, trims, dyes, plain potions, anvil names. */
    static boolean ordinary(CompoundTag item) {
        CompoundTag components = item.getCompoundOrEmpty("components");
        for (String name : components.keySet()) {
            boolean plain = switch (name) {
                case "minecraft:enchantments", "minecraft:stored_enchantments" ->
                        GEAR.matcher(item.getStringOr("id", "")).matches() && normalLevels(components.getCompoundOrEmpty(name));
                // An anvil gives plain text; colors take a command or an editor.
                case "minecraft:custom_name" -> components.get(name) instanceof StringTag && plainName(components.getStringOr(name, ""));
                // Only the kind of potion, with no effects or color of its own.
                case "minecraft:potion_contents" -> components.get(name) instanceof StringTag
                        || components.getCompoundOrEmpty(name).keySet().equals(Set.of("potion"));
                case "minecraft:charged_projectiles" -> plainArrows(components);
                default -> ORDINARY.contains(name);
            };
            if (!plain) return false;
        }
        return true;
    }

    /** Without old color codes or text data, which an anvil doesn't take. */
    private static boolean plainName(String name) {
        return name.indexOf('§') < 0 && !name.startsWith("{") && !name.startsWith("[{");
    }

    private static boolean normalLevels(CompoundTag levels) {
        for (String enchantment : levels.keySet()) {
            int level = levels.getIntOr(enchantment, 0);
            if (level < 1 || level > MAX_LEVEL) return false;
        }
        return true;
    }

    private static boolean plainArrows(CompoundTag components) {
        ListTag loaded = components.getListOrEmpty("minecraft:charged_projectiles");
        for (int i = 0; i < loaded.size(); i++) if (loaded.getCompoundOrEmpty(i).contains("components")) return false;
        return true;
    }

    static int damage(CompoundTag item) {
        return item.getCompoundOrEmpty("components").getIntOr(DAMAGE, 0);
    }
}
