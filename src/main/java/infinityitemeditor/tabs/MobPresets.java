package infinityitemeditor.tabs;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.StringJoiner;

/** Ready-made mobs on spawn eggs: mounts with gear and stats, giants, tiny ones and stacks. */
final class MobPresets {
    private MobPresets() {
    }

    /**
     * @param color  the name's color, a name or #RRGGBB
     * @param shadow the color of the name's shadow, as RRGGBB
     * @param lore   what's special about it
     * @param nbt    entity data, without id, name and braces
     */
    record Mob(String egg, String entity, String name, String color, int shadow, String lore, String nbt) {
        String components() {
            String text = "{text:\"" + name + "\",color:\"" + color + "\",italic:0b,shadow_color:" + (0xFF000000 | shadow) + "}";
            return "{\"minecraft:custom_name\":" + text
                    + ",\"minecraft:lore\":[{text:\"" + lore + "\",color:\"gray\",italic:0b}]"
                    + ",\"minecraft:entity_data\":{id:\"minecraft:" + entity + "\",CustomName:" + text + ",PersistenceRequired:1b," + nbt + "}}";
        }
    }

    private static Mob mob(String entity, String name, String color, int shadow, String lore, String... nbt) {
        return new Mob(entity + "_spawn_egg", entity, name, color, shadow, lore, String.join(",", nbt));
    }

    /** Pairs of an attribute and its base value. */
    private static String stats(Object... pairs) {
        StringJoiner out = new StringJoiner(",", "attributes:[", "]");
        for (int i = 0; i < pairs.length; i += 2) {
            out.add("{id:\"minecraft:" + pairs[i] + "\",base:" + ((Number) pairs[i + 1]).doubleValue() + "d}");
        }
        return out.toString();
    }

    private static String health(int health) {
        return "Health:" + health + ".0f";
    }

    /** Pairs of a slot and an item. Nothing of it drops. */
    private static String gear(String... pairs) {
        StringJoiner items = new StringJoiner(",", "equipment:{", "}"), chances = new StringJoiner(",", "drop_chances:{", "}");
        for (int i = 0; i < pairs.length; i += 2) {
            items.add(pairs[i] + ":" + pairs[i + 1]);
            chances.add(pairs[i] + ":0.0f");
        }
        return items + "," + chances;
    }

    private static String item(String id, String... components) {
        return "{id:\"minecraft:" + id + "\",count:1" + (components.length == 0 ? "" : ",components:{" + String.join(",", components) + "}") + "}";
    }

    private static String dyed(String id, int rgb, String... more) {
        List<String> all = new ArrayList<>(List.of("\"minecraft:dyed_color\":" + rgb));
        all.addAll(List.of(more));
        return item(id, all.toArray(String[]::new));
    }

    private static String enchanted(Object... pairs) {
        StringJoiner out = new StringJoiner(",", "\"minecraft:enchantments\":{", "}");
        for (int i = 0; i < pairs.length; i += 2) out.add("\"minecraft:" + pairs[i] + "\":" + pairs[i + 1]);
        return out.toString();
    }

    private static final String GLINT = "\"minecraft:enchantment_glint_override\":1b";
    private static final String SADDLE = item("saddle");

    static List<Mob> all() {
        List<Mob> out = new ArrayList<>();
        // Mounts, tame and saddled.
        out.add(mob("horse", "Reindeer", "red", 0x55FF55, "Fast, jumps high, freezes water under it",
                "Tame:1b,Variant:771", health(200),
                stats("max_health", 200, "movement_speed", 0.45, "jump_strength", 1.2, "safe_fall_distance", 100, "step_height", 1.5, "knockback_resistance", 1),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xCC1F2D, enchanted("frost_walker", 2, "protection", 4)))));
        out.add(mob("horse", "Snow Queen", "#CFF4FF", 0x3A7BD5, "White as snow, freezes water under it",
                "Tame:1b,Variant:0", health(150),
                stats("max_health", 150, "movement_speed", 0.4, "jump_strength", 1.1, "safe_fall_distance", 100, "step_height", 1.5),
                gear("saddle", SADDLE, "body", item("diamond_horse_armor", enchanted("frost_walker", 2), GLINT))));
        out.add(mob("horse", "Golden Steed", "gold", 0x7A3B00, "The fastest horse here",
                "Tame:1b,Variant:2", health(120),
                stats("max_health", 120, "movement_speed", 0.6, "jump_strength", 1.0, "safe_fall_distance", 100, "step_height", 1.5),
                gear("saddle", SADDLE, "body", item("golden_horse_armor", GLINT))));
        out.add(mob("horse", "Bubblegum", "#FF9AD5", 0x7B2CBF, "Pink, small and quick",
                "Tame:1b,Variant:0", health(60),
                stats("max_health", 60, "scale", 0.6, "movement_speed", 0.45, "jump_strength", 1.0, "safe_fall_distance", 50),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xFF77C8))));
        out.add(mob("skeleton_horse", "Nightmare", "#B026FF", 0x2B0040, "Looks like it's burning, but isn't",
                "Tame:1b,HasVisualFire:1b", health(150),
                stats("max_health", 150, "movement_speed", 0.5, "jump_strength", 1.2, "safe_fall_distance", 100, "step_height", 1.5, "scale", 1.2),
                gear("saddle", SADDLE)));
        out.add(mob("zombie_horse", "Plague Horse", "#7CFC00", 0x1B3B00, "Slow, but nearly can't be killed",
                "Tame:1b", health(1024),
                stats("max_health", 1024, "movement_speed", 0.25, "jump_strength", 0.8, "safe_fall_distance", 100, "scale", 1.4),
                gear("saddle", SADDLE)));
        out.add(mob("camel", "Sand Titan", "#FFD27F", 0x8B4513, "A huge camel for two",
                "Tame:1b", health(400),
                stats("max_health", 400, "movement_speed", 0.3, "scale", 1.8, "step_height", 2.5, "safe_fall_distance", 100),
                gear("saddle", SADDLE)));
        out.add(mob("pig", "Bacon Express", "#FFB6C1", 0xC2185B, "Steer it with a carrot on a stick",
                health(40), stats("max_health", 40, "movement_speed", 0.7, "step_height", 1.5, "safe_fall_distance", 50),
                gear("saddle", SADDLE)));
        out.add(mob("strider", "Lava Racer", "#FF4500", 0xFFD700, "Walks on lava, and fast",
                health(60), stats("max_health", 60, "movement_speed", 0.5, "step_height", 1.5),
                gear("saddle", SADDLE)));
        out.add(mob("happy_ghast", "Sky Bus", "#8FE3FF", 0x1565C0, "Flies up to four players, faster than usual",
                health(200), stats("max_health", 200, "flying_speed", 0.15),
                gear("body", item("light_blue_harness"))));
        out.add(mob("happy_ghast", "Storm Cloud", "#B0BEC5", 0x311B92, "A bigger, darker happy ghast",
                health(300), stats("max_health", 300, "flying_speed", 0.12, "scale", 1.6),
                gear("body", item("black_harness"))));

        // Pets and friendly mobs.
        out.add(mob("wolf", "Royal Hound", "gold", 0x6A0DAD, "Wears dyed wolf armor. Tame it with a bone.",
                health(100), stats("max_health", 100, "attack_damage", 12, "movement_speed", 0.4, "scale", 1.3),
                gear("body", dyed("wolf_armor", 0x8A2BE2))));
        out.add(mob("sheep", "jeb_", "#FF5555", 0x5555FF, "Its wool cycles through every color", health(20), stats("max_health", 20)));
        out.add(mob("cow", "Dinnerbone", "#55FFFF", 0x005F5F, "Lives upside down", health(20), stats("max_health", 20)));
        out.add(mob("chicken", "Mega Chicken", "yellow", 0xFF6D00, "Four times the size",
                health(200), stats("max_health", 200, "scale", 4, "step_height", 2, "safe_fall_distance", 100)));
        out.add(mob("frog", "Pocket Frog", "#66FF99", 0x00695C, "So small it's hard to find",
                health(10), stats("max_health", 10, "scale", 0.3)));
        out.add(mob("iron_golem", "Titan Guard", "#ECEFF1", 0xD50000, "A giant golem on your side",
                "PlayerCreated:1b", health(1024),
                stats("max_health", 1024, "attack_damage", 40, "scale", 2, "step_height", 2, "movement_speed", 0.35)));
        out.add(mob("snow_golem", "Frosty", "white", 0x2196F3, "A big snowman without his pumpkin",
                "Pumpkin:0b", health(100), stats("max_health", 100, "scale", 1.8)));

        // Fighters, in full gear.
        out.add(mob("zombie", "Santa Claws", "red", 0xFFFFFF, "Red suit, sharp axe",
                health(200), stats("max_health", 200, "movement_speed", 0.3, "scale", 1.2, "knockback_resistance", 0.6),
                gear("mainhand", item("golden_axe", GLINT), "head", dyed("leather_helmet", 0xD32F2F), "chest", dyed("leather_chestplate", 0xD32F2F),
                        "legs", dyed("leather_leggings", 0xD32F2F), "feet", dyed("leather_boots", 0x212121))));
        out.add(mob("zombie", "Naughty Elf", "green", 0xFF5555, "Tiny, green and very quick",
                "IsBaby:1b", health(40), stats("max_health", 40, "movement_speed", 0.4, "scale", 0.8),
                gear("mainhand", item("candle"), "head", dyed("leather_helmet", 0x2E7D32), "chest", dyed("leather_chestplate", 0x2E7D32),
                        "legs", dyed("leather_leggings", 0xC62828), "feet", dyed("leather_boots", 0xFFD600))));
        out.add(mob("wither_skeleton", "Shadow Knight", "dark_gray", 0xAA00FF, "Netherite from head to toe",
                health(300), stats("max_health", 300, "movement_speed", 0.32, "scale", 1.3, "knockback_resistance", 0.8),
                gear("mainhand", item("netherite_sword", enchanted("fire_aspect", 2, "sharpness", 5)), "offhand", item("shield"),
                        "head", item("netherite_helmet", GLINT), "chest", item("netherite_chestplate", GLINT),
                        "legs", item("netherite_leggings", GLINT), "feet", item("netherite_boots", GLINT))));
        out.add(mob("skeleton", "Golden Archer", "gold", 0xFFFFFF, "A strong bow and golden armor",
                health(120), stats("max_health", 120, "movement_speed", 0.3),
                gear("mainhand", item("bow", enchanted("power", 5, "flame", 1)), "head", item("golden_helmet", GLINT), "chest", item("golden_chestplate", GLINT),
                        "legs", item("golden_leggings", GLINT), "feet", item("golden_boots", GLINT))));

        // Mobs riding mobs.
        out.add(mob("chicken", "Chicken Tower", "yellow", 0xD50000, "Four chickens on top of each other", health(20),
                "Passengers:[{id:\"minecraft:chicken\",Passengers:[{id:\"minecraft:chicken\",Passengers:[{id:\"minecraft:chicken\"}]}]}]"));
        out.add(mob("polar_bear", "Bear Rider", "#B3E5FC", 0x01579B, "A stray archer on a polar bear", health(100),
                stats("max_health", 100, "movement_speed", 0.35),
                "Passengers:[{id:\"minecraft:stray\",PersistenceRequired:1b,equipment:{mainhand:{id:\"minecraft:bow\",count:1}}}]"));
        return out;
    }

    static void add(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (Mob mob : all()) {
            ItemStack egg = TabContents.preset(params, mob.egg(), mob.components());
            if (egg.isEmpty()) infinityitemeditor.InfinityItemEditor.LOGGER.warn("Mob preset {} is invalid", mob.name());
            else out.accept(egg);
        }
    }
}
