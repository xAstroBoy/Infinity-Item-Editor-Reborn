package infinityitemeditor.tabs;

import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * The Custom Mobs tab, ready-made mobs on spawn eggs, in sections: the first set is here, the rest in the other Mob classes.
 * They keep within what the TotalFreedom server allows: scale up to 4, cubes up to size 8, no owners, and none of
 * the mobs it blocks (ender dragon, ghast, slime, giant, bat), and no block entity data.
 */
final class MobPresets {
    private MobPresets() {
    }

    /**
     * @param color  the name's color, a name or #RRGGBB
     * @param shadow the color of the name's shadow, as RRGGBB
     * @param lore   what's special about it
     * @param nbt    entity data, without id, name and braces
     */
    private static Mob mob(String entity, String name, String color, int shadow, String lore, String... nbt) {
        String text = "{text:\"" + name + "\",color:\"" + color + "\",italic:0b,shadow_color:" + (0xFF000000 | shadow) + "}";
        return new Mob(entity, name, text, null, lore, null, String.join(",", nbt));
    }

    private static String health(int health) {
        return "Health:" + health + ".0f";
    }

    /**
     * A part of the tab, under its own divider.
     *
     * @param icon  the item on the divider
     * @param color the divider's color, as RRGGBB
     */
    record Section(String title, String icon, int color, List<Mob> mobs) {
    }

    @SafeVarargs
    private static Section section(String title, String icon, int color, Consumer<List<Mob>>... parts) {
        List<Mob> mobs = new ArrayList<>();
        for (Consumer<List<Mob>> part : parts) part.accept(mobs);
        return new Section(title, icon, color, mobs);
    }

    static List<Section> sections() {
        return List.of(
                section("Mounts", "saddle", 0x8D6E63, MobPresets::mounts, MobCreatures::mounts),
                section("Pets & animals", "bone", 0x43A047, MobPresets::pets, MobCreatures::pets, MobNpcs::animals),
                section("On your side", "shield", 0x1E88E5, MobAllies::add),
                section("TotalFreedom staff", "command_block", 0xFB8C00, MobStaff::add),
                section("Warriors", "iron_sword", 0x78909C, MobPresets::fighters, MobFighters::warriors, MobNpcs::union),
                section("Gods & legends", "golden_helmet", 0xF9A825, MobFighters::legends),
                section("Monsters", "wither_skeleton_skull", 0x5E35B1, MobFighters::monsters, MobKitchen::monsters, MobCreatures::monsters),
                section("Villains & sci-fi", "redstone", 0xC62828, MobFighters::villains),
                section("PvP players & heroes", "totem_of_undying", 0x00897B, MobFighters::players),
                section("Casters", "blaze_rod", 0x7E57C2, MobLegends::casters),
                section("Super OP", "nether_star", 0xD81B60, MobLegends::overpowered),
                section("Bosses (bring friends)", "dragon_head", 0x880E4F, MobBosses::bosses),
                section("Only the head shows", "skeleton_skull", 0x263238, MobBosses::skulls),
                section("Food", "cooked_beef", 0xEF6C00, MobKitchen::food),
                section("Dishes", "nautilus_shell", 0x039BE5, MobCreatures::dishes, MobOddities::dishes),
                section("Plants", "sunflower", 0x2E7D32, MobKitchen::plants),
                section("Household items", "hopper", 0x546E7A, MobOddities::household),
                section("Animals gone wrong", "feather", 0xAD1457, MobOddities::animals),
                section("Memes & internet people", "writable_book", 0x3949AB, MobFighters::memes, MobOddities::people),
                section("Holidays", "firework_rocket", 0xB71C1C, MobFighters::holidays),
                section("Decoration", "armor_stand", 0x6D4C41, MobNpcs::people),
                section("Riders (use on a spawner)", "spawner", 0x37474F, MobPresets::riding, MobCreatures::stacks));
    }

    static List<Mob> all() {
        List<Mob> out = new ArrayList<>();
        for (Section section : sections()) out.addAll(section.mobs());
        return out;
    }

    /** Tame and saddled. */
    private static void mounts(List<Mob> out) {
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
    }

    private static void pets(List<Mob> out) {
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
    }

    /** In full gear. */
    private static void fighters(List<Mob> out) {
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
    }

    private static void riding(List<Mob> out) {
        out.add(mob("chicken", "Chicken Tower", "yellow", 0xD50000, "Four chickens on top of each other", health(4),
                tower(List.of(rider("chicken"), rider("chicken"), rider("chicken")))));
        out.add(mob("polar_bear", "Bear Rider", "#B3E5FC", 0x01579B, "A stray archer on a polar bear", health(100),
                stats("max_health", 100, "movement_speed", 0.35), riders(rider("stray", gear("mainhand", item("bow"))))));
    }

    static void add(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        int cells = 0;
        for (Section section : sections()) {
            cells = MobDividers.add(params, out, cells, section);
            int before = out.size();
            accept(section.mobs(), params, out);
            cells += out.size() - before;
        }
    }

    static void accept(List<Mob> mobs, CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        for (Mob mob : mobs) {
            ItemStack egg = TabContents.preset(params, mob.egg(), mob.components());
            if (egg.isEmpty()) infinityitemeditor.InfinityItemEditor.LOGGER.warn("Mob preset {} is invalid", mob.plainName());
            else out.accept(egg);
        }
    }
}
