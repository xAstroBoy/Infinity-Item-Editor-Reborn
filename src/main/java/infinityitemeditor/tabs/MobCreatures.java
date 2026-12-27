package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** Mounts, pets, silly monsters and stacks of mobs in the Custom Mobs tab. */
final class MobCreatures {
    private MobCreatures() {
    }

    static void add(List<Mob> out) {
        mounts(out);
        pets(out);
        monsters(out);
        dishes(out);
        stacks(out);
    }

    private static void mounts(List<Mob> out) {
        out.add(mob("horse", null, "Speeding Ticket", "#FF1744,#FFEA00", "Way over the limit. Hold on.",
                "Tame:1b,Variant:4", hp(100, "movement_speed", 0.9, "jump_strength", 1, "step_height", 2, "safe_fall_distance", 200),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xFF1744, GLINT))));
        out.add(mob("horse", null, "Moon Hopper", "#E8EAF6,#7986CB", "One small step for a horse",
                "Tame:1b,Variant:1028", hp(100, "movement_speed", 0.35, "jump_strength", 1.5, "gravity", 0.02, "safe_fall_distance", 500),
                gear("saddle", SADDLE, "body", item("iron_horse_armor", GLINT))));
        out.add(mob("horse", null, "Tiny Tank", "#90A4AE,#37474F", "Smaller than a dog, tougher than a wall",
                "Tame:1b,Variant:6", hp(600, "movement_speed", 0.35, "scale", 0.4, "jump_strength", 0.9, "safe_fall_distance", 100), effects("resistance", 2),
                gear("saddle", SADDLE, "body", item("netherite_horse_armor"))));
        out.add(mob("horse", null, "Trojan Horse", "#A1887F,#FFD54F", "Definitely nothing inside",
                "Tame:1b,Variant:3", hp(400, "movement_speed", 0.25, "scale", 3, "step_height", 3, "jump_strength", 1, "safe_fall_distance", 100),
                gear("saddle", SADDLE, "body", item("golden_horse_armor"))));
        out.add(mob("donkey", null, "Chest Day", "#BCAAA4,#FF7043", "Never skips it. Comes with snacks.",
                "Tame:1b,ChestedHorse:1b", "Items:[{Slot:0b,id:\"minecraft:golden_carrot\",count:32},{Slot:1b,id:\"minecraft:hay_block\",count:16},{Slot:2b,id:\"minecraft:cookie\",count:64}]",
                hp(120, "movement_speed", 0.35, "scale", 1.3, "jump_strength", 0.9), gear("saddle", SADDLE)));
        out.add(mob("mule", null, "Stubborn as a Mule", "#8D6E63,#FFCC80", "Refuses to die out of spite",
                "Tame:1b,ChestedHorse:1b", hp(1024, "movement_speed", 0.3, "knockback_resistance", 1), effects("regeneration", 1), gear("saddle", SADDLE)));
        out.add(mob("llama", null, "Llama Del Spray", "#F8BBD0,#CE93D8", "Spits to the beat",
                "Tame:1b,ChestedHorse:1b,Strength:5,Variant:1", hp(120, "scale", 1.4), gear("body", item("magenta_carpet"))));
        out.add(mob("camel_husk", null, "Dune Reaper", "#FFB74D,#4E342E", "Hasn't had water since the pyramids",
                "Tame:1b", hp(300, "movement_speed", 0.35, "scale", 1.3, "step_height", 2, "safe_fall_distance", 100), gear("saddle", SADDLE)));
        out.add(mob("happy_ghast", null, "Love Blimp", "#FF80AB,#FFFFFF,#FF4081", "Romantic flights for four. Awkward.",
                hp(200, "flying_speed", 0.1), gear("body", item("pink_harness"))));
        out.add(mob("happy_ghast", null, "Pocket Zeppelin", "#CCFF90,#64DD17", "Barely fits you, flies like a rocket",
                hp(80, "flying_speed", 0.25, "scale", 0.4), gear("body", item("lime_harness"))));
        out.add(mob("pig", null, "When Pigs Fly", "#FF9AD5,#81D4FA", "Hits a bump, stays up there",
                hp(60, "movement_speed", 0.5, "gravity", 0.01, "jump_strength", 1, "safe_fall_distance", 500), effects("slow_falling", 0), gear("saddle", SADDLE)));
        out.add(mob("strider", null, "Cold Feet", "#4FC3F7,#FF7043", "A giant one, still shivering",
                hp(200, "movement_speed", 0.35, "scale", 2.2), gear("saddle", SADDLE)));
    }

    private static void pets(List<Mob> out) {
        out.add(mob("wolf", null, "Chihuahua of Doom", "#FF1744,#FFAB91", "Two kilos of pure hatred",
                "variant:\"minecraft:rusty\"", hp(100, "scale", 0.35, "attack_damage", 40, "movement_speed", 0.5)));
        out.add(mob("wolf", null, "Good Boy 9000", "#FFE082,#8D6E63", "It's over 9000. The size, we mean.",
                "variant:\"minecraft:woods\"", hp(500, "scale", 3, "attack_damage", 25, "movement_speed", 0.35, "step_height", 2)));
        out.add(mob("wolf", null, "Hot Dog", "#FF6D00,#FFEB3B", "Permanently on fire, doesn't mind",
                "variant:\"minecraft:striped\",HasVisualFire:1b", hp(120, "attack_damage", 10, "movement_speed", 0.4), effects("fire_resistance", 0)));
        out.add(mob("cat", null, "Emperor Mittens", "#CE93D8,#FFD54F", "You live in his house now",
                "variant:\"minecraft:persian\"", hp(300, "scale", 2.5, "step_height", 2)));
        out.add(mob("cat", null, "Nyan Cat", RAINBOW, "Too fast for its own rainbow",
                "variant:\"minecraft:calico\"", hp(60, "movement_speed", 0.7), effects("glowing", 0, "jump_boost", 2)));
        out.add(mob("cat", null, "Schrödinger's Cat", "#80DEEA,#455A64", "Is it here? Only the name tag knows.",
                "variant:\"minecraft:all_black\"", hp(20), effects("invisibility", 0)));
        out.add(mob("axolotl", null, "Blue-Ming Rare", "#448AFF,#B388FF", "One in 1200. Or one egg.",
                "Variant:4", hp(80, "scale", 1.5)));
        out.add(mob("parrot", null, "Air Traffic Control", "#FF1744,#FFEB3B,#2979FF", "Giant and very loud",
                "Variant:0", hp(80, "scale", 3)));
        out.add(mob("fox", null, "Fantastic Mr. Stabs", "#FF7043,#FFFFFF", "Found a sword. Won't give it back.",
                hp(100, "attack_damage", 15, "movement_speed", 0.45), gear("mainhand", item("diamond_sword", enchanted("sharpness", 5)))));
        out.add(mob("fox", null, "Totem Thief", "#FFFFFF,#80D8FF", "Good luck getting rid of this one",
                "Type:\"snow\"", hp(40, "movement_speed", 0.45), gear("mainhand", item("totem_of_undying"))));
        out.add(mob("panda", null, "Kung Food Panda", "#FFFFFF,#212121,#76FF03", "Aggressive, but only before lunch",
                "MainGene:\"aggressive\",HiddenGene:\"aggressive\"", hp(300, "attack_damage", 20, "scale", 1.4, "movement_speed", 0.3)));
        out.add(mob("panda", null, "Bless You", "#C5E1A5,#FFFFFF", "Sneezes. A lot.",
                "MainGene:\"weak\",HiddenGene:\"weak\",Age:-1200000", hp(40)));
        out.add(mob("bee", null, "Buzz Killington", "#FFEB3B,#212121", "The bee your garden fears",
                hp(200, "scale", 3, "attack_damage", 12, "flying_speed", 0.8)));
        out.add(mob("rabbit", null, "Rabbit of Caerbannog", "#FFFFFF,#D50000", "That's no ordinary rabbit. Run away!",
                "RabbitType:99", hp(200, "attack_damage", 20, "movement_speed", 0.45)));
        out.add(mob("goat", null, "Scream Queen", "#FFFFFF,#F06292", "AAAAAAAAAAAAAA",
                "IsScreamingGoat:1b", hp(100, "attack_damage", 6, "scale", 1.3)));
        out.add(mob("goat", null, "The G.O.A.T.", "#FFD700,#FFFFFF,#FFD700", "Greatest of all time. Rams like a truck.",
                hp(300, "attack_damage", 30, "scale", 2, "movement_speed", 0.35)));
        out.add(mob("turtle", null, "Speedrunner", "#69F0AE,#FFD740", "Any% world record holder",
                hp(80, "movement_speed", 1.2, "step_height", 1.5)));
        out.add(mob("sniffer", null, "Pocket Snoot", "#FF8A80,#A5D6A7", "Sniffs your shoes, from below",
                hp(60, "scale", 0.35, "movement_speed", 0.25)));
        out.add(mob("allay", null, "DJ Tinkle", "#40C4FF,#E040FB", "Holds the disc, drops the beat",
                hp(60, "scale", 1.4), effects("glowing", 0), gear("mainhand", item("music_disc_pigstep"))));
        out.add(mob("copper_golem", "robot", "Button Pusher", "#FF8A65,#4DB6AC", "Presses it because you said not to",
                hp(80, "scale", 1.3), gear("head", head("robot"))));
        out.add(mob("pufferfish", null, "Spicy Balloon", "#FFEB3B,#FF6D00", "Do not hug", "PuffState:2", hp(40, "scale", 3)));
        out.add(mob("tadpole", null, "Overgrown Tadpole", "#8D6E63,#4DB6AC", "Skipped the frog part", "AgeLocked:1b", hp(60, "scale", 4)));
        out.add(mob("snow_golem", null, "Snow Business", "#FFFFFF,#4FC3F7", "Like snow business I know",
                hp(60, "scale", 0.5, "movement_speed", 0.4), effects("fire_resistance", 0)));
    }

    /** The block an enderman holds. The key was Name before 26.3, and a server may be older than the game. */
    private static String carrying(String block) {
        return "carriedBlockState:{id:\"minecraft:" + block + "\",Name:\"minecraft:" + block + "\"}";
    }

    private static void monsters(List<Mob> out) {
        out.add(mob("creeper", null, "Party Popper", RAINBOW, "Its blast leaves a cloud of speed and jump boost",
                "ExplosionRadius:0b", hp(20, "movement_speed", 0.3), "active_effects:" + effectList(12000, "speed", 2, "jump_boost", 3)));
        out.add(mob("creeper", null, "Free Hugs", "#FF80AB,#FFFFFF", "Its blast leaves a healing cloud",
                "ExplosionRadius:0b", hp(20), "active_effects:" + effectList(12000, "regeneration", 2)));
        out.add(mob("creeper", null, "Anti-Gravity Greg", "#B388FF,#80D8FF", "Its blast sends you up. Coming down is on you.",
                "ExplosionRadius:0b", hp(20), "active_effects:" + effectList(2400, "levitation", 1)));
        out.add(mob("creeper", null, "Short Fuse", "#76FF03,#FFFFFF", "Tiny, charged, and out of patience",
                "powered:1b,Fuse:10s,ExplosionRadius:2b", hp(20, "scale", 0.4, "movement_speed", 0.45)));
        out.add(mob("creeper", null, "Awww Man", "#00E676,#1B5E20", "So we back in the mine",
                "Fuse:60s", hp(100, "scale", 2, "movement_speed", 0.22), effects("glowing", 0)));
        out.add(mob("spider", null, "Itsy Bitsy", "#FFCDD2,#EF5350", "Went up the water spout. Wants revenge.", hp(30, "scale", 0.25, "movement_speed", 0.5)));
        out.add(mob("spider", null, "Nope", "#D50000,#212121", "Just burn the house down",
                hp(400, "scale", 3.5, "movement_speed", 0.35, "attack_damage", 15, "step_height", 3)));
        out.add(mob("silverfish", null, "Absolute Unit of Silverfish", "#CFD8DC,#607D8B", "In awe at the size of this lad",
                hp(150, "scale", 4, "attack_damage", 8)));
        out.add(mob("enderman", null, "Cake Delivery", "#E040FB,#FFFFFF", "The cake is real. The tip is not optional.",
                carrying("cake"), hp(80)));
        out.add(mob("enderman", null, "Smol Enderman", "#CE93D8,#4A148C", "Tall, dark and none of that",
                carrying("grass_block"), hp(40, "scale", 0.35)));
        out.add(mob("phantom", null, "Sky Shark", "#40C4FF,#1A237E", "Go to bed", "size:6", hp(120, "attack_damage", 12)));
        out.add(mob("magma_cube", null, "Angry Jello", "#FF3D00,#FFAB00", "Splits up, still angry", "Size:7", hp(80)));
        out.add(mob("warden", null, "Pocket Warden", "#00BFA5,#80DEEA", "Terror, now travel sized", hp(100, "scale", 0.3, "attack_damage", 10)));
        out.add(mob("warden", null, "Bass Boosted", "#1DE9B6,#0D47A1,#E040FB", "Turn it down, the neighbors are deaf",
                hp(1024, "scale", 2, "attack_damage", 40, "movement_speed", 0.35)));
        out.add(mob("wither", null, "Desk Wither", "#424242,#B39DDB", "A tiny statue with a very big boss bar", "NoAI:1b", hp(300, "scale", 0.35)));
        out.add(mob("breeze", null, "Hair Dryer", "#B3E5FC,#B388FF", "Set to maximum", hp(80, "scale", 1.8)));
        out.add(mob("ravager", null, "Angry Handbag", "#8D6E63,#FF1744", "It bites the hand that holds it", hp(100, "scale", 0.35, "movement_speed", 0.45, "attack_damage", 8)));
        out.add(mob("ravager", null, "Demolition Dave", "#FF6D00,#FFEA00", "Does not fit through doors. Doors don't mind anymore.",
                hp(800, "scale", 1.8, "movement_speed", 0.4, "attack_damage", 30, "step_height", 3)));
        out.add(mob("hoglin", null, "Bacon Me Crazy", "#FF8A80,#6D4C41", "Breakfast fights back",
                "IsImmuneToZombification:1b", hp(200, "scale", 1.6, "attack_damage", 15)));
        out.add(mob("vex", null, "Tiny Assassin", "#ECEFF1,#546E7A", "Small enough to miss, sharp enough to notice",
                hp(40, "scale", 0.5, "attack_damage", 10), gear("mainhand", item("netherite_sword", enchanted("sharpness", 5)))));
        out.add(mob("shulker", null, "Living Present", "#FF1744,#76FF03", "Do not open until it stops shooting",
                "Color:14b,DeathLootTable:\"minecraft:chests/shipwreck_treasure\"", hp(100)));
        out.add(mob("guardian", null, "Judgmental Fish", "#80CBC4,#FF7043", "Stares until you apologize", hp(100, "scale", 2.5)));
        out.add(mob("elder_guardian", null, "Paperweight", "#B0BEC5,#CE93D8", "An elder, for your desk", hp(80, "scale", 0.3)));
        out.add(mob("vindicator", null, "Heeeere's Johnny", "#FFFFFF,#D50000", "Bring a door. He'll fix it.",
                "Johnny:1b", hp(120, "movement_speed", 0.42), gear("mainhand", item("iron_axe", enchanted("sharpness", 3)))));
        out.add(mob("piglin", null, "Gold Digger", "#FFD700,#FF8A65", "Loves you for your ingots",
                "IsImmuneToZombification:1b", hp(120), gear("mainhand", item("golden_pickaxe", GLINT), "offhand", item("gold_ingot"), "head", item("golden_helmet", trim("snout", "emerald")),
                        "chest", item("golden_chestplate", trim("snout", "emerald")), "legs", item("golden_leggings", trim("snout", "emerald")), "feet", item("golden_boots", trim("snout", "emerald")))));
    }

    /** A nautilus that floats in the air and glows. */
    static final String FLOATING = "NoGravity:1b,Glowing:1b";
    static final String CORAL = "variant:\"minecraft:warm\"";

    static String shell(String material, Object... enchantments) {
        return gear("saddle", SADDLE, "body", enchantments.length == 0 ? item(material + "_nautilus_armor") : item(material + "_nautilus_armor", enchanted(enchantments)));
    }

    /** Floating nautiluses, after a saved item called Dish. */
    private static void dishes(List<Mob> out) {
        out.add(mob("zombie_nautilus", null, "Satellite Dish", "#40C4FF,#FFFFFF,#7C4DFF", "Floats and glows. 900 channels, nothing on.",
                CORAL, FLOATING, hp(500, "scale", 1.5, "knockback_resistance", 1), effects("resistance", 1), shell("diamond", "protection", 4, "thorns", 3)));
        out.add(mob("zombie_nautilus", null, "Main Dish", "#FF6D00,#FFD740", "Feeds a family of forty. Or eats it.",
                CORAL, FLOATING, hp(1024, "scale", 3.5, "attack_damage", 20, "knockback_resistance", 1), shell("golden", "thorns", 3)));
        out.add(mob("zombie_nautilus", null, "Side Dish", "#76FF03,#FFF59D", "Bite-sized. It does the biting.",
                CORAL, FLOATING, hp(40, "scale", 0.35, "movement_speed", 0.6)));
        out.add(mob("zombie_nautilus", null, "Petri Dish", "#CCFF90,#00C853,#AEEA00", "Something is growing in there",
                FLOATING, hp(200, "scale", 0.8), effects("infested", 0, "regeneration", 2), shell("copper")));
        out.add(mob("nautilus", null, "Dish Soap", "#80D8FF,#F8BBD0,#FFFFFF", "Tough on grease, soft on hands",
                FLOATING, hp(150, "scale", 1.2), effects("regeneration", 1), shell("iron")));
        out.add(mob("zombie_nautilus", "ice_queen", "A Dish Best Served Cold", "#E1F5FE,#0091EA", "Revenge, with a side of frostbite",
                CORAL, FLOATING, hp(400, "scale", 1.6), shell("netherite", "protection", 4),
                riders(rider("stray", hp(200), dress("ice_queen", item("bow", enchanted("power", 5, "punch", 2)), null, plate("diamond", "spire", "quartz"))))));
        out.add(mob("nautilus", "alien", "Flying Saucer", "#69F0AE,#CFD8DC,#D500F9", "He parked it on your roof",
                FLOATING, hp(300, "scale", 2), shell("copper"),
                riders(rider("skeleton", hp(100), effects("glowing", 0), dress("alien", item("bow", enchanted("flame", 1, "power", 3)), null, cloth(0xB2DFDB, 0xB2DFDB, 0x00695C))))));
        out.add(mob("zombie_nautilus", "washing_machine", "Dishwasher", "#CFD8DC,#29B6F6", "Do not put knives in it. It has one.",
                CORAL, FLOATING, hp(250, "scale", 1.4), shell("iron", "thorns", 3),
                riders(rider("drowned", hp(150), dress("washing_machine", item("iron_sword", enchanted("sharpness", 5)), null, cloth(0xFFFFFF, 0xFFFFFF, 0x90A4AE))))));
        out.add(mob("zombie_nautilus", "samurai", "Dishonor on Your Cow", "#FF1744,#FFD740", "And on you, and on your dish",
                CORAL, FLOATING, hp(400, "scale", 1.6, "movement_speed", 0.5), shell("netherite", "thorns", 3),
                riders(rider("zombie", hp(250), dress("samurai", item("netherite_spear", enchanted("lunge", 3, "sharpness", 5)), null, plate("netherite", "bolt", "redstone"))))));
    }

    private static void stacks(List<Mob> out) {
        out.add(mob("skeleton_horse", "pumpkin_king", "The Headless Horseman", "#FF6D00,#212121", "Found a head. It's a pumpkin.",
                "Tame:1b", hp(200, "movement_speed", 0.4, "scale", 1.2), effects("fire_resistance", 0),
                riders(rider("wither_skeleton", hp(200), dress("pumpkin_king", item("netherite_axe", enchanted("sharpness", 5)), null, plate("netherite", "wild", "resin"))))));
        out.add(mob("skeleton_horse", "flaming_skull", "Highway to Hell", "#FFEA00,#FF3D00,#212121", "His ride is on fire. So is he.",
                "Tame:1b,HasVisualFire:1b", hp(200, "movement_speed", 0.5), effects("fire_resistance", 0),
                riders(rider("skeleton", "HasVisualFire:1b", hp(200), effects("fire_resistance", 0), dress("flaming_skull", item("bow", enchanted("flame", 1, "power", 5)), null, cloth(0x111111, 0x111111, 0x111111))))));
        out.add(mob("chicken", "knight", "Poultry in Motion", "#ECEFF1,#FFD54F", "A knight on a very noble steed",
                hp(80, "scale", 1.5, "movement_speed", 0.35), riders(rider("zombie", "IsBaby:1b", hp(80), dress("knight", item("iron_sword"), item("shield"), plate("iron", "sentry", "gold"))))));
        out.add(mob("spider", "ninja", "Web Developer", "#76FF03,#212121", "Fixes bugs, rides one",
                hp(120, "movement_speed", 0.4, "scale", 1.3), riders(rider("skeleton", hp(100), dress("ninja", item("bow", enchanted("power", 5)), null, cloth(0x111111, 0x111111, 0x111111))))));
        out.add(mob("ravager", "viking", "The Whole Raid", "#FF1744,#455A64,#FFD740", "Three raiders, one ticket",
                hp(300, "movement_speed", 0.35), tower(List.of(
                        rider("pillager", hp(60), dress("bandit", item("crossbow", enchanted("quick_charge", 3)), null)),
                        rider("vindicator", hp(60), dress("viking", item("iron_axe"), null)),
                        rider("evoker", hp(60), dress("necromancer", null, null))))));
        out.add(mob("polar_bear", "penguin", "Wrong Pole", "#E1F5FE,#212121", "Penguins and polar bears never meet. Until now.",
                hp(150, "movement_speed", 0.35), riders(rider("zombie", "IsBaby:1b", hp(60, "scale", 0.8), dress("penguin", item("salmon"), null, cloth(0x212121, 0xFFFFFF, 0xFF9800))))));
        out.add(mob("cat", null, "Cat Tower", "#FFCC80,#90A4AE", "Climb it yourself",
                "variant:\"minecraft:red\"", hp(40), tower(List.of(rider("cat", "variant:\"minecraft:siamese\""), rider("cat", "variant:\"minecraft:jellie\""), rider("cat", "variant:\"minecraft:tabby\"")))));
        List<String> flock = new ArrayList<>();
        for (int color : new int[]{1, 4, 5, 3, 11, 10}) flock.add(rider("sheep", "Color:" + color + "b"));
        out.add(mob("sheep", null, "Taste the Rainbow", RAINBOW, "Seven sheep, seven colors, one spine", "Color:14b", hp(40), tower(flock)));
        out.add(mob("cow", null, "Farm Sandwich", "#A1887F,#F8BBD0,#FFFFFF", "Beef, pork, mutton, chicken. Hold the bread.",
                hp(40), tower(List.of(rider("pig"), rider("sheep"), rider("chicken")))));
        // Three pigs, as it seats four: a player who gets on goes in front of them and steers.
        out.add(mob("happy_ghast", null, "Pig Airlines", "#FFEB3B,#FF80AB", "The pigs have window seats. You're the pilot.",
                hp(200, "flying_speed", 0.15), gear("body", item("pink_harness")), riders(rider("pig"), rider("pig"), rider("pig"))));
        out.add(mob("turtle", "frog_prince", "Slow and Royal", "#66BB6A,#FFD740", "Kiss the frog, tip the turtle",
                hp(80, "scale", 1.3), riders(rider("frog", "variant:\"minecraft:temperate\"", "CustomName:" + text("Prince Ribbit", "#66BB6A,#FFD740", true)))));
        out.add(mob("zombie_nautilus", "diver", "Sunken Cost", "#00BFA5,#0D47A1", "He bought a boat once",
                hp(150, "scale", 1.3), riders(rider("drowned", hp(120), dress("diver", item("trident", enchanted("loyalty", 3)), null, plate("copper", "tide", "gold"))))));
        out.add(mob("horse", "santa", "One-Horse Open Slay", "#FF1744,#FFFFFF,#00C853", "The elf lost his reindeer licence",
                "Tame:1b,Variant:3", hp(200, "movement_speed", 0.4, "step_height", 1.5), gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xD32F2F, enchanted("frost_walker", 2))),
                riders(rider("skeleton", hp(150), dress("santa", item("bow", enchanted("punch", 2, "power", 3)), null, cloth(0xD32F2F, 0xD32F2F, 0x212121))))));
        out.add(mob("hoglin", "orc", "Pork Cavalry", "#9CCC65,#FF7043", "Two bad tempers, one saddle",
                "IsImmuneToZombification:1b", hp(200, "scale", 1.4), riders(rider("zombie", hp(200), dress("orc", item("netherite_spear", enchanted("lunge", 2)), item("shield"), plate("chainmail", "snout", "netherite"))))));
        out.add(mob("camel", "pharaoh", "Desert Uber", "#FFD54F,#1E88E5", "Four stars. Smells of camel.",
                "Tame:1b", hp(200, "movement_speed", 0.25), gear("saddle", SADDLE), riders(
                        rider("husk", hp(150), dress("pharaoh", item("golden_spear"), null, plate("golden", "dune", "lapis"))),
                        rider("parched", hp(100), dress("anubis", item("bow", enchanted("power", 4)), null, plate("golden", "eye", "lapis"))))));
    }
}
