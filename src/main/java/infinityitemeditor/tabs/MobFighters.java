package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** Mobs to fight in the Custom Mobs tab: warriors, legends, villains, PvP players and memes, all wearing heads. */
final class MobFighters {
    private MobFighters() {
    }

    static void add(List<Mob> out) {
        warriors(out);
        legends(out);
        monsters(out);
        villains(out);
        players(out);
        memes(out);
        holidays(out);
    }

    private static void warriors(List<Mob> out) {
        out.add(mob("zombie", "knight", "⚔ Sir Slays-a-Lot ⚔", "#ECEFF1,#90A4AE,#1E88E5", "Has slain a lot. Mostly chickens.",
                hp(250, "movement_speed", 0.28, "knockback_resistance", 0.6),
                dress("knight", item("iron_sword", enchanted("sharpness", 5)), item("shield"), plate("iron", "sentry", "lapis"))));
        out.add(mob("wither_skeleton", "void_knight", "Knight of the Void", "#7C4DFF,#311B92,#E040FB", "Guards the Void tab. Quite badly.",
                hp(400, "movement_speed", 0.32, "scale", 1.2, "knockback_resistance", 1), effects("fire_resistance", 0, "strength", 0),
                dress("void_knight", item("netherite_sword", enchanted("sharpness", 5, "knockback", 1)), item("shield"), plate("netherite", "silence", "amethyst"))));
        out.add(mob("husk", "pale_knight", "Pale Paladin", "#FFFFFF,#FFE082", "Fights for justice, and for lunch",
                hp(220, "movement_speed", 0.27), effects("regeneration", 0),
                dress("pale_knight", item("mace"), item("shield"), plate("iron", "ward", "gold"))));
        out.add(mob("skeleton", "pirate", "☠ Blackbeard's Bones ☠", "#FFD54F,#8D6E63,#D32F2F", "Still looking for the treasure he sold",
                hp(160, "movement_speed", 0.3), dress("pirate", item("golden_sword", enchanted("sharpness", 4, "looting", 3)), item("spyglass"), cloth(0x7F0000, 0x212121, 0x4E342E))));
        out.add(mob("husk", "ninja", "Nin-Jeff", "#9E9E9E,#424242", "You didn't see him. He's sure of it.",
                hp(80, "movement_speed", 0.45, "scale", 0.9, "safe_fall_distance", 100, "jump_strength", 0.8), effects("jump_boost", 2),
                dress("ninja", item("iron_sword", enchanted("sharpness", 3)), item("ender_pearl"), cloth(0x111111, 0x111111, 0x111111))));
        out.add(mob("zombie", "samurai", "Ronin of the Red Sun", "#FF1744,#FF9100,#FFFFFF", "Lost his master. Found a bigger sword.",
                hp(260, "movement_speed", 0.33), dress("samurai", item("netherite_sword", enchanted("sharpness", 5, "sweeping_edge", 3)), null, plate("netherite", "bolt", "redstone"))));
        out.add(mob("zombie", "spartan", "THIS IS SPARTA", "#FFC107,#D50000", "Bring a well, he'll do the kick",
                hp(300, "movement_speed", 0.3, "attack_knockback", 3), dress("spartan", item("netherite_spear", enchanted("lunge", 3)), item("shield"), plate("golden", "host", "redstone"))));
        out.add(mob("husk", "gladiator", "Gladius Maximus", "#FFB300,#6D4C41", "Are you not entertained?",
                hp(240, "movement_speed", 0.3), dress("gladiator", item("golden_axe", enchanted("sharpness", 5)), item("shield"), plate("copper", "raiser", "gold"))));
        out.add(mob("vindicator", "viking", "Björn Axeson", "#81D4FA,#FFFFFF,#FFB74D", "Came for the mead, stayed for the raid",
                hp(200, "movement_speed", 0.38, "scale", 1.15), dress("viking", item("diamond_axe", enchanted("sharpness", 5, "unbreaking", 3)), null)));
        out.add(mob("skeleton", "elf", "Legolazy", "#A5D6A7,#FFF59D", "Shoots from bed, never misses breakfast",
                hp(120, "movement_speed", 0.33, "follow_range", 64), dress("elf", item("bow", enchanted("power", 5, "punch", 1)), null, cloth(0x2E7D32, 0x5D4037, 0x3E2723))));
        out.add(mob("pillager", "cowboy", "Wanted: Undead or Alive", "#D7A86E,#8D5524", "The fastest crossbow in the west",
                hp(140), dress("cowboy", item("crossbow", enchanted("quick_charge", 5, "piercing", 4)), null)));
        out.add(mob("vindicator", "bandit", "Grand Theft Emerald", "#00E676,#004D40", "Stole the villagers' whole economy",
                hp(120, "movement_speed", 0.42), dress("bandit", item("iron_axe", enchanted("looting", 3)), item("emerald"))));
        out.add(mob("pillager", "spy", "Double Agent Zero", "#78909C,#263238", "Works for both sides. Paid by neither.",
                hp(90, "movement_speed", 0.4), effects("invisibility", 0), dress("spy", item("crossbow", enchanted("multishot", 1, "quick_charge", 3)), null)));
        out.add(mob("zombie", "sumo", "Belly Flopper", "#FFCCBC,#E64A19", "Can't be pushed, only fed",
                hp(500, "movement_speed", 0.2, "scale", 1.7, "knockback_resistance", 1, "attack_knockback", 4), dress("sumo", null, null, null, dyed("leather_leggings", 0xFFFFFF), null)));
        out.add(mob("piglin_brute", "dwarf", "Rock and Stone", "#FF8A65,#FFD54F", "Did I hear a Rock and Stone?",
                "IsImmuneToZombification:1b", hp(180, "movement_speed", 0.35, "scale", 0.65),
                dress("dwarf", item("netherite_axe", enchanted("efficiency", 5)), null, plate("diamond", "wayfinder", "copper"))));
    }

    private static void legends(List<Mob> out) {
        out.add(mob("zombie", "herobrine", "Herobrine", "#FFFFFF,#B0BEC5,#FF1744", "Removed in every update. Still here.",
                hp(666, "movement_speed", 0.36, "knockback_resistance", 1), effects("fire_resistance", 0, "regeneration", 1),
                dress("herobrine", item("diamond_pickaxe", enchanted("sharpness", 5), GLINT), null, cloth(0x00A8A8, 0x3F3FBF, 0x555555))));
        out.add(mob("husk", "poseidon", "≈ Poseidon, Tide Boss ≈", "#00E5FF,#00897B,#FFD740", "Swings a trident. Hates pool noodles.",
                hp(500, "movement_speed", 0.3, "scale", 1.6, "water_movement_efficiency", 1),
                dress("poseidon", item("trident", enchanted("channeling", 1, "impaling", 5)), item("nautilus_shell"), plate("diamond", "tide", "gold"))));
        out.add(mob("husk", "zeus", "⚡ Zeus, Bolt Dropper ⚡", "#FFF176,#FFFFFF,#40C4FF", "Thunderstorm not included",
                hp(500, "movement_speed", 0.34, "scale", 1.5), effects("glowing", 0),
                dress("zeus", item("trident", enchanted("channeling", 1), GLINT), null, cloth(0xFFFFFF, 0xFFFFFF, 0xFFD54F))));
        out.add(mob("wither_skeleton", "hades", "Landlord of the Underworld", "#FF6D00,#4A148C", "Rent is due. So is your soul.",
                "HasVisualFire:1b", hp(500, "movement_speed", 0.3, "scale", 1.4),
                dress("hades", item("netherite_spear", enchanted("fire_aspect", 2)), null, plate("netherite", "rib", "resin"))));
        out.add(mob("zombie", "thor", "Point Break Thor", "#B3E5FC,#FFEB3B", "Only the worthy can pick up his lunch",
                hp(400, "movement_speed", 0.33, "scale", 1.2), dress("thor", item("mace", enchanted("wind_burst", 3, "density", 5)), null, plate("iron", "bolt", "diamond"))));
        out.add(mob("husk", "anubis", "Judge of the Dead", "#FFD700,#263238,#2979FF", "Weighs your heart. It's never good news.",
                hp(350, "movement_speed", 0.3, "scale", 1.4), dress("anubis", item("golden_spear", enchanted("sharpness", 5)), null, plate("golden", "eye", "lapis"))));
        out.add(mob("husk", "pharaoh", "☥ Tutankha-Moan ☥", "#FFD700,#1E88E5,#FFD700", "Three thousand years old and still cranky",
                hp(300, "movement_speed", 0.24), effects("resistance", 1), dress("pharaoh", item("golden_sword", GLINT), item("golden_apple"), plate("golden", "dune", "lapis"))));
        out.add(mob("stray", "medusa", "Stone Cold Medusa", "#69F0AE,#757575", "One look and you're a statue. Or just very slow.",
                hp(220, "movement_speed", 0.3), dress("medusa", item("bow", enchanted("power", 4)), null, plate("copper", "coast", "emerald"))));
        out.add(mob("evoker", "genie", "Three Wishes, No Refunds", "#40C4FF,#7C4DFF", "Wish number one was vexes, right?",
                hp(180, "scale", 1.3), effects("slow_falling", 0), dress("genie", null, null)));
        out.add(mob("skeleton", "skeleton_king", "♛ Calcium the First ♛", "#FFD740,#FAFAFA", "King of bones, allergic to dogs",
                hp(400, "movement_speed", 0.3, "scale", 1.5), dress("skeleton_king", item("golden_sword", enchanted("sharpness", 5)), item("shield"), plate("golden", "rib", "redstone"))));
        out.add(mob("zombie", "zombie_king", "♛ Rotten Royalty ♛", "#76FF03,#FFD740,#33691E", "Calls for backup when it's hit",
                hp(400, "movement_speed", 0.27, "scale", 1.5, "spawn_reinforcements", 0.5), dress("zombie_king", item("netherite_axe"), null, plate("golden", "wild", "emerald"))));
        out.add(mob("stray", "ice_queen", "Queen of Brain Freeze", "#E1F5FE,#29B6F6,#FFFFFF", "Ate the ice cream. All of it.",
                hp(260, "movement_speed", 0.3), dress("ice_queen", item("bow", enchanted("power", 5, "punch", 2)), item("blue_ice"), plate("diamond", "spire", "quartz"))));
        out.add(mob("blaze", "phoenix", "Reheated Phoenix", "#FFEB3B,#FF6D00,#D50000", "Rises from the ashes, then the microwave",
                hp(200, "scale", 1.5), effects("regeneration", 2)));
    }

    private static void monsters(List<Mob> out) {
        out.add(mob("wither_skeleton", "reaper", "☠ Soul Collector ☠", "#9E9E9E,#212121,#D50000", "Works nights, weekends and holidays",
                hp(350, "movement_speed", 0.3, "scale", 1.25), dress("reaper", item("netherite_hoe", enchanted("sharpness", 5), GLINT), item("soul_lantern"), cloth(0x0A0A0A, 0x0A0A0A, 0x0A0A0A))));
        out.add(mob("evoker", "necromancer", "Mortimer Gravely", "#B388FF,#00E676", "Raises the dead and his electric bill",
                hp(200), dress("necromancer", item("wither_skeleton_skull"), null)));
        out.add(mob("evoker", "dark_wizard", "You Shall Not AFK", "#FFEA00,#651FFF", "Hidden behind the hat: another hat",
                hp(180, "movement_speed", 0.55), dress("dark_wizard", item("blaze_rod", GLINT), null)));
        out.add(mob("pillager", "plague_doctor", "Dr. Cough", "#A1887F,#76FF03", "His cure for everything is a crossbow",
                hp(150), dress("plague_doctor", item("crossbow", enchanted("piercing", 4, "quick_charge", 3)), item("spider_eye"))));
        out.add(mob("zombie_villager", "vampire", "Count Snackula", "#FF1744,#880E4F,#212121", "Bites necks and garlic bread",
                "VillagerData:{type:\"minecraft:taiga\",profession:\"minecraft:none\",level:1}", hp(300, "movement_speed", 0.34), effects("regeneration", 1),
                dress("vampire", null, item("beetroot_soup"), cloth(0x1A1A1A, 0x1A1A1A, 0x000000))));
        out.add(mob("zombie", "werewolf", "Howl-oween Harry", "#8D6E63,#FFE082", "Good boy by day, bad boy by night",
                hp(220, "movement_speed", 0.42, "attack_damage", 12, "step_height", 1.5), dress("werewolf", item("bone"), null, cloth(0x4E342E, 0x4E342E, 0x3E2723))));
        out.add(mob("husk", "mummy", "Wrap Star", "#FFF8E1,#BCAAA4", "Two thousand rolls of toilet paper",
                hp(200, "movement_speed", 0.22), effects("resistance", 0), dress("mummy", null, null, cloth(0xE8DCC0, 0xE8DCC0, 0xE8DCC0))));
        out.add(mob("zombie", "cyclops", "Eye Can See You", "#FFAB91,#4CAF50", "Won't win a staring contest with depth",
                hp(500, "movement_speed", 0.24, "scale", 2.6, "attack_damage", 18, "step_height", 2), dress("cyclops", item("oak_log"), null, cloth(0x8D6E63, 0x5D4037, 0x3E2723))));
        out.add(mob("zombie", "orc", "Zug Zug the Loud", "#9CCC65,#33691E,#D50000", "Has one word and uses it twice",
                hp(320, "movement_speed", 0.3, "scale", 1.45), dress("orc", item("netherite_axe", enchanted("sharpness", 4)), null, plate("chainmail", "snout", "netherite"))));
        out.add(mob("zombie", "goblin", "Loot Goblin", "#76FF03,#FFD600", "Tiny and fast. Drops treasure when you catch him.",
                "IsBaby:1b", "DeathLootTable:\"minecraft:chests/end_city_treasure\"", hp(60, "movement_speed", 0.5, "scale", 0.8), effects("glowing", 0),
                dress("goblin", item("golden_sword"), item("gold_ingot"), cloth(0x6D4C41, 0x4E342E, 0x3E2723))));
        out.add(mob("piglin_brute", "demon", "Infernal Tax Collector", "#FF3D00,#3E2723", "Death and taxes, two in one",
                "IsImmuneToZombification:1b", hp(400, "scale", 1.3), dress("demon", item("netherite_axe", enchanted("fire_aspect", 2)), null, plate("netherite", "snout", "gold"))));
        out.add(mob("husk", "devil", "Lucy Fur", "#FF1744,#FF9100", "Signed a contract lately?",
                "HasVisualFire:1b", hp(333, "movement_speed", 0.33), effects("fire_resistance", 0),
                dress("devil", item("trident", enchanted("impaling", 5), GLINT), item("writable_book"), cloth(0xB71C1C, 0x7F0000, 0x000000))));
        out.add(mob("skeleton", "angel", "Fallen Angle", "#FFFFFF,#FFF59D,#80D8FF", "Fell at exactly 90 degrees",
                hp(200, "movement_speed", 0.33), effects("glowing", 0), gear("head", head("angel"), "mainhand", item("bow", enchanted("power", 5, "infinity", 1), GLINT),
                        "chest", item("elytra", GLINT), "legs", dyed("leather_leggings", 0xFFFFFF), "feet", item("golden_boots"))));
        out.add(mob("stray", "yeti", "The Abominable Bro-man", "#FFFFFF,#90CAF9", "Do you even lift, snow?",
                hp(400, "movement_speed", 0.3, "scale", 2, "attack_damage", 14), dress("yeti", item("packed_ice"), null, cloth(0xFFFFFF, 0xFFFFFF, 0xE3F2FD))));
        out.add(mob("zombie", "bigfoot", "Blurry Photo", "#8D6E63,#5D4037", "Nobody will believe you",
                hp(300, "movement_speed", 0.4, "scale", 1.8), dress("bigfoot", null, null, cloth(0x5D4037, 0x5D4037, 0x4E342E))));
        out.add(mob("vindicator", "scarecrow", "Hay Fever", "#FFD54F,#795548", "Outstanding in his field",
                hp(160, "movement_speed", 0.4), dress("scarecrow", item("netherite_hoe", enchanted("sharpness", 5)), null)));
        out.add(mob("husk", "kraken", "Kraken Under Pressure", "#1DE9B6,#1A237E", "Release him. He asked nicely.",
                hp(450, "scale", 2.2, "water_movement_efficiency", 1, "attack_damage", 14), dress("kraken", item("trident", enchanted("loyalty", 3)), item("nautilus_shell"), plate("netherite", "tide", "diamond"))));
        out.add(mob("husk", "shark", "Lawyer Shark", "#90A4AE,#FFFFFF,#0277BD", "He'll see you in court. Or in the water.",
                hp(200, "water_movement_efficiency", 1, "movement_speed", 0.33), dress("shark", item("writable_book"), null, cloth(0x212121, 0x212121, 0x000000))));
    }

    private static void villains(List<Mob> out) {
        out.add(mob("zombie", "evil_clown", "Giggles the Unfunny", "#FF1744,#FFFFFF,#2979FF", "One joke. Four hundred deaths.",
                hp(200, "movement_speed", 0.36), dress("evil_clown", item("iron_axe", enchanted("sharpness", 4)), item("poppy"), cloth(0xF44336, 0x2196F3, 0xFFEB3B))));
        out.add(mob("husk", "sewer_clown", "Everybody Floats", "#FFFFFF,#FF6D00,#D50000", "Has a balloon for you, down in the drain",
                hp(300, "movement_speed", 0.34, "scale", 1.3), dress("sewer_clown", null, item("red_dye"), cloth(0xE0E0E0, 0xE0E0E0, 0xD32F2F))));
        out.add(mob("vindicator", "jester", "Jest in Pieces", "#D500F9,#FFEA00,#00E676", "The king laughed. Once.",
                hp(150, "movement_speed", 0.45, "scale", 0.9), effects("jump_boost", 3), dress("jester", item("golden_axe", enchanted("knockback", 2)), null)));
        out.add(mob("zombie", "joker", "Why So Serialized?", "#00E676,#AA00FF", "Just wants to watch the server burn",
                hp(250, "movement_speed", 0.35), dress("joker", item("netherite_sword", enchanted("fire_aspect", 2)), item("tnt"), cloth(0x6A1B9A, 0x4A148C, 0x1B5E20))));
        out.add(mob("skeleton", "trooper", "TK-Never-Hits", "#FFFFFF,#9E9E9E", "Fires a lot. Hits the wall behind you.",
                hp(100, "movement_speed", 0.3), dress("trooper", item("bow"), null, cloth(0xFFFFFF, 0xFFFFFF, 0xFFFFFF))));
        out.add(mob("wither_skeleton", "vader", "Dark Breather", "#FF1744,#212121", "He's not your father. We checked.",
                hp(500, "movement_speed", 0.27, "knockback_resistance", 1, "scale", 1.15), dress("vader", item("netherite_sword", enchanted("fire_aspect", 2, "sharpness", 5), GLINT), null, plate("netherite", "silence", "netherite"))));
        out.add(mob("husk", "terminator", "I'll Be Back (Soon)", "#B0BEC5,#FF1744", "Needs your clothes and your motorcycle",
                hp(600, "movement_speed", 0.29, "knockback_resistance", 1), effects("resistance", 1), dress("terminator", item("netherite_axe"), item("redstone"), plate("iron", "shaper", "redstone"))));
        out.add(mob("zombie", "robot", "Error 404: Mercy", "#00E5FF,#FF1744", "Mercy not found",
                hp(250, "movement_speed", 0.3, "attack_knockback", 2), dress("robot", item("lightning_rod"), item("redstone"), plate("copper", "flow", "redstone"))));
        out.add(mob("husk", "alien", "Zorp from Accounting", "#69F0AE,#00BFA5", "Came in peace. Left with your cows.",
                hp(150, "gravity", 0.03, "movement_speed", 0.3, "scale", 0.85, "safe_fall_distance", 100), effects("glowing", 0, "jump_boost", 2), dress("alien", item("end_rod"), null, cloth(0xB2DFDB, 0xB2DFDB, 0x00695C))));
        out.add(mob("stray", "astronaut", "Major Tomb", "#FFFFFF,#7C4DFF,#FF6D00", "Ground control lost him in 1969",
                hp(180, "gravity", 0.02, "safe_fall_distance", 200), effects("slow_falling", 0), dress("astronaut", item("bow", enchanted("power", 3)), item("spyglass"), cloth(0xF5F5F5, 0xF5F5F5, 0xFF6D00))));
        out.add(mob("bogged", "gas_mask", "Hazmat Harry", "#FFEA00,#33691E", "Smells it anyway",
                hp(180), dress("gas_mask", item("bow", enchanted("power", 3)), item("poisonous_potato"), cloth(0xFFEB3B, 0xFFEB3B, 0x212121))));
        out.add(mob("vindicator", "hockey", "Camp Counselor", "#FFFFFF,#D50000", "Sleepaway camp, minus the sleep",
                "Johnny:1b", hp(300, "movement_speed", 0.28, "scale", 1.2), dress("hockey", item("iron_axe", enchanted("sharpness", 5)), null)));
        out.add(mob("vindicator", "ghostface", "What's Your Favorite Biome?", "#FFFFFF,#616161", "He's calling from inside the igloo",
                hp(140, "movement_speed", 0.5), dress("ghostface", item("iron_sword", enchanted("sharpness", 4)), null)));
        out.add(mob("husk", "xeno", "In Space No One Can AFK", "#546E7A,#76FF03", "Bleeds acid, drools a lot",
                hp(280, "movement_speed", 0.42, "scale", 1.3, "step_height", 2), dress("xeno", null, null, plate("netherite", "rib", "netherite"))));
        out.add(mob("zombie", "thanos", "Perfectly Balanced", "#B388FF,#FFD740", "Your inventory: half of it, gone",
                hp(800, "movement_speed", 0.27, "scale", 1.7, "knockback_resistance", 1, "attack_damage", 20), dress("thanos", item("golden_axe", GLINT), item("nether_star"), plate("golden", "wayfinder", "amethyst"))));
    }

    private static void players(List<Mob> out) {
        out.add(mob("zombie", "steve", "xX_Sweat_Xx", "#00E5FF,#FF1744", "Plays 14 hours a day. Has a macro for breathing.",
                hp(200, "movement_speed", 0.4, "knockback_resistance", 0.4), effects("strength", 1, "speed", 1),
                dress("steve", item("netherite_sword", enchanted("sharpness", 5, "fire_aspect", 2, "knockback", 1)), item("totem_of_undying", secondLife(true)), plate("netherite", "ward", "diamond"))));
        out.add(mob("zombie", "noob", "Level 1 Noob", "#FFEB3B,#2196F3", "Pls give diamonds",
                hp(20, "movement_speed", 0.2), dress("noob", item("wooden_sword"), item("dirt"), cloth(0x1565C0, 0x7CB342, 0x7CB342))));
        out.add(mob("zombie", "alex", "Crystal Gremlin", "#FF80AB,#7C4DFF", "Your totem popped nine times in one second",
                hp(180, "movement_speed", 0.42, "explosion_knockback_resistance", 1), effects("resistance", 1),
                dress("alex", item("end_crystal"), item("totem_of_undying", secondLife(true)), plate("netherite", "eye", "amethyst"))));
        out.add(mob("zombie", "tnt", "Falling Anvil", "#ECEFF1,#455A64", "Mace player. You won't hear him land.",
                hp(180, "movement_speed", 0.33, "jump_strength", 1, "safe_fall_distance", 1000), effects("jump_boost", 4),
                dress("tnt", item("mace", enchanted("density", 5, "wind_burst", 3)), item("wind_charge"), plate("diamond", "flow", "iron"))));
        out.add(mob("skeleton", "cool_grandpa", "Spawn Camper", "#A5D6A7,#4E342E", "Brought a tent and 64 arrows",
                hp(120, "movement_speed", 0, "follow_range", 64), dress("cool_grandpa", item("bow", enchanted("power", 5, "punch", 2, "flame", 1)), item("campfire"), cloth(0x558B2F, 0x33691E, 0x3E2723))));
        out.add(mob("husk", "computer", "KillAura Kevin", "#FF1744,#76FF03", "It's just my gaming chair",
                hp(150, "movement_speed", 0.5, "attack_damage", 10), effects("speed", 1, "jump_boost", 1), dress("computer", item("diamond_sword", enchanted("sharpness", 5)), null, plate("diamond", "bolt", "redstone"))));
        out.add(mob("zombie", "hulk", "Anger Issues", "#76FF03,#7B1FA2", "Lost one bed wars game",
                hp(700, "movement_speed", 0.3, "scale", 2, "attack_damage", 25, "attack_knockback", 4, "knockback_resistance", 1), dress("hulk", null, null, null, dyed("leather_leggings", 0x6A1B9A), null)));
        out.add(mob("zombie", "bat_hero", "Prep Time", "#FFEA00,#212121", "Can beat anyone, given a week",
                hp(250, "movement_speed", 0.36), dress("bat_hero", item("iron_sword", enchanted("knockback", 2)), null, cloth(0x424242, 0x212121, 0x000000))));
        out.add(mob("spider", "spider_hero", "Friendly Neighborhood Spider", "#FF1744,#2979FF", "A baby web-slinger on his ride",
                hp(120, "movement_speed", 0.4), riders(rider("zombie", "IsBaby:1b", hp(80, "movement_speed", 0.4), dress("spider_hero", item("cobweb"), null, cloth(0xD32F2F, 0x1565C0, 0xD32F2F))))));
        out.add(mob("zombie", "iron_hero", "Genius Billionaire", "#FFD740,#D50000", "Built this in a cave, with scraps",
                hp(350, "gravity", 0.04, "movement_speed", 0.35, "safe_fall_distance", 200), dress("iron_hero", item("firework_rocket"), item("nether_star"), plate("golden", "flow", "redstone"))));
        out.add(mob("vindicator", "police", "Officer Lag", "#2979FF,#FFFFFF,#FF1744", "License and render distance, please",
                hp(150, "movement_speed", 0.4), dress("police", item("stick", enchanted("knockback", 3)), null)));
        out.add(mob("zombie", "judge", "The Ban Hammer", "#FF1744,#FFD740", "GTFO, in mob form",
                hp(500, "movement_speed", 0.3, "scale", 1.3, "attack_knockback", 5), dress("judge", item("mace", GLINT, enchanted("knockback", 2)), item("book", GLINT), cloth(0x111111, 0x111111, 0x111111))));
    }

    private static void memes(List<Mob> out) {
        out.add(mob("zombie", "burger", "Would You Like Fists With That", "#FFB300,#76FF03,#D84315", "Extra beef, no pickles",
                hp(150, "movement_speed", 0.3), dress("burger", item("iron_shovel"), item("baked_potato"), cloth(0xD32F2F, 0xFFC107, 0x212121))));
        out.add(mob("husk", "donut", "Donut Disturb", "#FF80AB,#FFE0B2", "Has a hole where the brain should be",
                hp(100, "movement_speed", 0.3), dress("donut", item("cookie"), null, cloth(0xF8BBD0, 0x8D6E63, 0xF06292))));
        out.add(mob("skeleton", "taco", "Taco Bellum", "#FFCA28,#43A047,#E53935", "Every day is Tuesday",
                hp(120), dress("taco", item("bow", enchanted("flame", 1, "power", 3)), null, cloth(0xFFB300, 0x43A047, 0xE53935))));
        out.add(mob("zombie", "watermelon", "Melon Musk", "#66BB6A,#FF5252", "Going to Mars, one seed at a time",
                hp(140), dress("watermelon", item("melon_slice"), null, cloth(0x2E7D32, 0xFF5252, 0x1B5E20))));
        out.add(mob("husk", "hot_dog", "Hot Diggity Dawg", "#FF7043,#FFEE58", "Not made from real dogs. Probably.",
                "HasVisualFire:1b", hp(120, "movement_speed", 0.36), dress("hot_dog", item("blaze_rod"), null, cloth(0xD7A86E, 0xD7A86E, 0xBF360C))));
        out.add(mob("zombie", "toilet", "Porcelain Throne", "#FFFFFF,#4FC3F7", "Please flush after fighting",
                hp(200, "movement_speed", 0.4), effects("jump_boost", 1), dress("toilet", item("paper"), null, cloth(0xFFFFFF, 0xFFFFFF, 0xCFD8DC))));
        out.add(mob("vindicator", "tv", "No Signal", RAINBOW, "Please stand by while he hits you",
                hp(180), dress("tv", item("iron_axe"), item("lever"))));
        out.add(mob("zombie", "sus", "Kinda Sus", "#FF1744,#B71C1C", "Was in electrical. Vented.",
                hp(120, "movement_speed", 0.35, "scale", 0.75), dress("sus", item("iron_sword"), null, cloth(0xD50000, 0xD50000, 0xD50000))));
        out.add(mob("zombie", "duck", "Duck Norris", "#FFEB3B,#FF6D00", "The bread fears him",
                hp(300, "movement_speed", 0.4, "attack_damage", 20, "attack_knockback", 4), dress("duck", item("bread", enchanted("knockback", 2)), null, cloth(0xFFEB3B, 0xFFEB3B, 0xFF6D00))));
        out.add(mob("husk", "doge", "Much Fight, Very Wow", "#FFE082,#D7A86E", "Such damage. So armor.",
                hp(150, "movement_speed", 0.33), dress("doge", item("bone", enchanted("sharpness", 5)), item("gold_ingot"), plate("golden", "wild", "gold"))));
        out.add(mob("zombie", "pepe", "Feels Bad Man", "#66BB6A,#1565C0", "Cries while hitting you",
                hp(130, "movement_speed", 0.25), effects("weakness", 0), dress("pepe", null, null, cloth(0x1565C0, 0x6D4C41, 0x4E342E))));
        out.add(mob("zombie", "troll_face", "U Mad Bro?", "#FFFFFF,#BDBDBD", "Runs away faster than you can type",
                hp(100, "movement_speed", 0.55, "attack_damage", 0, "attack_knockback", 5), dress("troll_face", item("stick", enchanted("knockback", 5)), null, cloth(0xFFFFFF, 0x212121, 0x212121))));
        out.add(mob("zombie", "minion", "Ba-Na-Na", "#FFEB3B,#1976D2", "Speaks fluent nonsense",
                "IsBaby:1b", hp(60, "movement_speed", 0.32), dress("minion", item("golden_carrot"), null, cloth(0x1976D2, 0x1976D2, 0x212121))));
        out.add(mob("husk", "sponge", "Absorbent and Yellow", "#FFEB3B,#8D6E63", "Lives in a pineapple, fights in a pond",
                hp(120, "water_movement_efficiency", 1), dress("sponge", item("iron_shovel"), item("sponge"), cloth(0xFFFFFF, 0x6D4C41, 0x212121))));
        out.add(mob("zombie", "swamp_ogre", "Get Out of My Swamp", "#AED581,#795548", "Has layers, like an onion",
                hp(350, "movement_speed", 0.28, "scale", 1.6, "attack_damage", 14), dress("swamp_ogre", item("mangrove_roots"), null, cloth(0xD7CCC8, 0x6D4C41, 0x4E342E))));
        out.add(mob("zombie", "cone", "Road Work Ahead", "#FF6D00,#FFFFFF", "I sure hope it does",
                hp(150, "knockback_resistance", 1), dress("cone", item("iron_shovel"), item("redstone_torch"), cloth(0xFF6D00, 0xFFEB3B, 0x212121))));
        out.add(mob("husk", "microwave", "Two Minutes on High", "#CFD8DC,#FFEA00", "Mmmmmmmmmmm. Beep.",
                "HasVisualFire:1b", hp(160), dress("microwave", item("baked_potato"), null, plate("iron", null, null))));
        out.add(mob("vindicator", "monkey", "Return to Monke", "#8D6E63,#FFEB3B", "Reject PvP, embrace bananas",
                hp(130, "movement_speed", 0.5, "scale", 0.8), effects("jump_boost", 3), dress("monkey", item("stick", enchanted("sharpness", 5)), null)));
        out.add(mob("zombie", "gorilla", "Silverback Attack", "#B0BEC5,#37474F", "One of him, a hundred of you",
                hp(1000, "movement_speed", 0.35, "scale", 1.8, "attack_damage", 25, "attack_knockback", 3, "knockback_resistance", 1), dress("gorilla", null, null, cloth(0x212121, 0x212121, 0x212121))));
    }

    private static void holidays(List<Mob> out) {
        out.add(mob("wither_skeleton", "krampus", "Krampus", "#FF1744,#3E2723,#FFFFFF", "Santa's HR department",
                hp(400, "movement_speed", 0.32, "scale", 1.4), dress("krampus", item("netherite_axe", enchanted("sharpness", 5)), item("iron_chain"), cloth(0x3E2723, 0x3E2723, 0x212121))));
        out.add(mob("zombie", "grinch", "Your Presents, My Presents", "#76FF03,#FF1744", "Heart three sizes too small, bag three sizes too big",
                "DeathLootTable:\"minecraft:chests/village/village_toolsmith\"", hp(180, "movement_speed", 0.42), dress("grinch", null, item("red_shulker_box"), cloth(0xD50000, 0x76FF03, 0x212121))));
        out.add(mob("skeleton", "nutcracker", "Nut So Fast", "#FF1744,#FFD740,#1A237E", "Cracks nuts and skulls",
                hp(200, "movement_speed", 0.3), dress("nutcracker", item("golden_spear"), item("shield"), cloth(0xD32F2F, 0xFFFFFF, 0x111111))));
        out.add(mob("husk", "gingerbread", "Run Run as Fast as You Can", "#D7853A,#FFFFFF,#FF80AB", "You can't catch him. Try milk.",
                hp(80, "movement_speed", 0.55, "scale", 0.8), dress("gingerbread", item("cookie"), null, cloth(0xB5651D, 0xB5651D, 0xB5651D))));
        out.add(mob("stray", "snowman", "Frost Bitten", "#FFFFFF,#81D4FA,#FF6D00", "Carrot nose, ice cold aim",
                hp(150), dress("snowman", item("bow", enchanted("power", 4)), item("carrot"), cloth(0xFFFFFF, 0xFFFFFF, 0x212121))));
        out.add(mob("zombie", "evil_santa", "Ho Ho Homicide", "#D50000,#FFFFFF,#D50000", "He knows where you live",
                hp(350, "movement_speed", 0.33, "scale", 1.2), dress("evil_santa", item("netherite_axe", enchanted("sharpness", 5)), item("coal"), cloth(0x8B0000, 0x8B0000, 0x111111))));
        out.add(mob("zombie", "easter_bunny", "Egg Benedict Arnold", "#F8BBD0,#B3E5FC,#FFF59D", "Hides eggs. Won't say where.",
                hp(140, "movement_speed", 0.42), effects("jump_boost", 3), dress("easter_bunny", item("egg"), item("egg"), cloth(0xF8BBD0, 0xB3E5FC, 0xFFFFFF))));
        out.add(mob("skeleton", "cupid", "Heart Stopper", "#FF4081,#FFFFFF", "Love hurts. This one especially.",
                hp(100, "scale", 0.7, "gravity", 0.03, "safe_fall_distance", 100), effects("slow_falling", 0),
                gear("head", head("cupid"), "mainhand", item("bow", enchanted("power", 5), GLINT), "chest", item("elytra"), "legs", dyed("leather_leggings", 0xFFFFFF))));
        out.add(mob("zombie", "leprechaun", "Lucky McPunch", "#00C853,#FFD600", "His pot of gold is behind all of his fists",
                "DeathLootTable:\"minecraft:chests/bastion_treasure\"", hp(150, "movement_speed", 0.45, "scale", 0.6), effects("luck", 4), dress("leprechaun", item("gold_ingot", enchanted("knockback", 2)), null, cloth(0x2E7D32, 0x2E7D32, 0x111111))));
        out.add(mob("wither_skeleton", "pumpkin_king", "Gourd Almighty", "#FF6D00,#212121,#76FF03", "King of the patch, spiced and angry",
                hp(400, "movement_speed", 0.31, "scale", 1.5), dress("pumpkin_king", item("netherite_hoe", enchanted("fire_aspect", 2)), item("jack_o_lantern"), plate("netherite", "wild", "resin"))));
        out.add(mob("husk", "turkey", "Thanks, Giving Up", "#D84315,#FFB300", "Pardoned once. Not twice.",
                hp(130, "movement_speed", 0.4), dress("turkey", item("cooked_chicken"), null, cloth(0x6D4C41, 0xD84315, 0xFFB300))));
    }
}
