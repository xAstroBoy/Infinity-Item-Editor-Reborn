package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** Food that fights back, plants with opinions and more monsters, in the Custom Mobs tab. */
final class MobKitchen {
    private MobKitchen() {
    }

    static void add(List<Mob> out) {
        food(out);
        plants(out);
        monsters(out);
    }

    private static void food(List<Mob> out) {
        out.add(mob("husk", "bread", "Bready or Not", "#FFCC80,#8D6E63", "Here he crumbs",
                hp(140, "movement_speed", 0.33), dress("bread", item("bread", enchanted("sharpness", 5)), null, cloth(0xD7A86E, 0xD7A86E, 0x8D6E63))));
        out.add(mob("zombie", "avocado", "Avocadon't", "#C5E1A5,#558B2F,#8D6E63", "Ripe for exactly four minutes, then furious",
                hp(120, "movement_speed", 0.36), dress("avocado", item("iron_shovel"), null, cloth(0xC5E1A5, 0x8D6E63, 0x33691E))));
        out.add(mob("zombie", "onion", "Crying Shame", "#F8BBD0,#CE93D8", "You cut him, you cry. He cuts you, you also cry.",
                hp(160), dress("onion", item("iron_sword", enchanted("sharpness", 3)), item("ghast_tear"), cloth(0xF5E6E8, 0xCE93D8, 0xA1887F))));
        out.add(mob("husk", "tomato", "Fruit, Technically", "#FF1744,#76FF03", "Will explain it to you while you bleed",
                hp(150, "movement_speed", 0.34), dress("tomato", item("golden_sword", enchanted("sharpness", 4)), item("book"), cloth(0xD50000, 0xD50000, 0x2E7D32))));
        out.add(mob("zombie", "carrot", "24 Carrot Magic", "#FF6D00,#FFD740,#76FF03", "Great eyesight, terrible attitude",
                hp(140, "movement_speed", 0.38, "follow_range", 128), effects("glowing", 0), dress("carrot", item("golden_carrot", enchanted("sharpness", 5)), item("golden_carrot"), cloth(0xFF6D00, 0xFF6D00, 0x43A047))));
        out.add(mob("skeleton", "corn", "Colonel Popcorn", "#FFEB3B,#FBC02D,#66BB6A", "Don't leave him near a campfire. He's all ears.",
                hp(130), dress("corn", item("bow", enchanted("power", 4, "flame", 1)), null, plate("golden", "host", "emerald"))));
        out.add(mob("zombie", "pickle", "Kind of a Big Dill", "#76FF03,#1B5E20", "He turned himself into a pickle and regrets it",
                hp(90, "movement_speed", 0.42, "scale", 0.5), dress("pickle", item("sea_pickle", enchanted("sharpness", 5)), null, cloth(0x43A047, 0x43A047, 0x1B5E20))));
        out.add(mob("husk", "potato", "Couch Potato", "#D7A86E,#8D6E63", "Gets up for nothing. Except you, apparently.",
                hp(400, "movement_speed", 0.12, "scale", 1.4, "knockback_resistance", 1), effects("resistance", 1), dress("potato", item("baked_potato"), item("poisonous_potato"), cloth(0x8D6E63, 0xA1887F, 0x6D4C41))));
        out.add(mob("vindicator", "lemon", "Sour Patch Killer", "#FFF176,#F06292", "First he's sour. Then he's still sour.",
                hp(130, "movement_speed", 0.45, "scale", 0.8), dress("lemon", item("golden_axe", enchanted("sharpness", 4)), null)));
        out.add(mob("husk", "ghost_pepper", "Regret, Tomorrow Morning", "#FF1744,#FFFFFF", "Two million Scoville. Burns twice.",
                "HasVisualFire:1b", hp(160, "movement_speed", 0.4), effects("fire_resistance", 0), dress("ghost_pepper", item("blaze_powder", enchanted("fire_aspect", 2, "sharpness", 4)), item("milk_bucket"), cloth(0xD50000, 0xD50000, 0x2E7D32))));
        out.add(mob("evoker", "grape", "The Grapes of Wrath", "#7B1FA2,#E040FB", "Been holding it in since he was a raisin",
                hp(180), dress("grape", null, null)));
        out.add(mob("zombie", "marshmallow", "Stay Fluffed", "#FFFFFF,#90CAF9", "The softest thing that ever crushed a city",
                hp(600, "movement_speed", 0.2, "scale", 3.2, "attack_damage", 16, "step_height", 3, "knockback_resistance", 1), dress("marshmallow", item("stick"), null, cloth(0xFFFFFF, 0xFFFFFF, 0x1565C0))));
        out.add(mob("zombie", "waffle", "Waffle House, 3 AM", "#FFB300,#6D4C41", "Undefeated in parking lot combat",
                hp(350, "movement_speed", 0.37, "attack_knockback", 3), effects("strength", 1), dress("waffle", item("iron_shovel", enchanted("knockback", 2)), item("honey_bottle"), cloth(0xFFFFFF, 0x212121, 0x6D4C41))));
        out.add(mob("zombie", "coffee", "But First, Coffee", "#8D6E63,#FFFFFF,#2E7D32", "Hasn't blinked since Tuesday",
                hp(100, "movement_speed", 0.6), effects("speed", 2, "haste", 2), dress("coffee", item("clock"), null, cloth(0x2E7D32, 0x212121, 0x212121))));
        out.add(mob("zombie", "bubble_tea", "Boba Fetch", "#FFCCBC,#8D6E63", "Bounty hunter. Paid in tapioca.",
                hp(170, "movement_speed", 0.34, "gravity", 0.04, "safe_fall_distance", 100), dress("bubble_tea", item("crossbow"), item("firework_rocket"), plate("iron", "flow", "emerald"))));
        out.add(mob("drowned", "ramen", "Send Noods", "#FF7043,#FFECB3", "Three minutes to cook, three seconds to kill",
                hp(140, "movement_speed", 0.32), dress("ramen", item("stick", enchanted("sharpness", 4)), item("stick"), cloth(0xD32F2F, 0xFFECB3, 0x212121))));
        out.add(mob("stray", "milk", "Expired in March", "#FFFFFF,#C5E1A5", "Don't smell him. Don't.",
                hp(150), effects("infested", 0), dress("milk", item("bow", enchanted("power", 3)), item("milk_bucket"), cloth(0xFFFFFF, 0xFFFFFF, 0x7986CB))));
        out.add(mob("creeper", "cola", "Mentos Incoming", "#D50000,#FFFFFF,#6D4C41", "Shaken, not stirred. Its blast leaves a cloud of sugar rush.",
                "Fuse:15s,ExplosionRadius:0b", hp(20, "movement_speed", 0.35), "active_effects:" + effectList(2400, "speed", 4, "haste", 2, "jump_boost", 2)));
        out.add(mob("chicken", "garlic_bread", "Vampire Repellent", "#FFD54F,#66BB6A", "Garlic bread on a chicken. Dinner has cavalry now.",
                hp(80, "scale", 1.6, "movement_speed", 0.35), riders(rider("husk", "IsBaby:1b", hp(80), dress("garlic_bread", item("bread", enchanted("smite", 5)), null, cloth(0xD7A86E, 0xD7A86E, 0x43A047))))));
        out.add(mob("pig", "ketchup", "Condiment Couple", "#FF1744,#FFEB3B", "They only fight each other. And you. And the pig.",
                hp(100, "movement_speed", 0.35, "scale", 1.3), tower(List.of(
                        rider("zombie", "IsBaby:1b", hp(60), dress("ketchup", item("red_dye"), null, cloth(0xD50000, 0xD50000, 0xFFFFFF))),
                        rider("zombie", "IsBaby:1b", hp(60), dress("mustard", item("yellow_dye"), null, cloth(0xFFEB3B, 0xFFEB3B, 0xFFFFFF)))))));
        out.add(mob("skeleton", "broccoli", "Eat Me, Coward", "#66BB6A,#1B5E20", "Your mother sent him",
                hp(150), dress("broccoli", item("bow", enchanted("punch", 2, "power", 3)), null, cloth(0x9CCC65, 0x9CCC65, 0x558B2F))));
        out.add(mob("cow", null, "Rare Steak", "#EF5350,#6D4C41", "Not cooked at all. Moos if you poke it.",
                hp(60, "scale", 0.4, "movement_speed", 0.35)));
        out.add(mob("magma_cube", null, "Molten Lava Cake", "#4E342E,#FF6D00", "Let it cool for ten minutes. It won't let you.",
                "Size:5", hp(120)));
    }

    private static void plants(List<Mob> out) {
        out.add(mob("skeleton", "peashooter", "Pea Shooter McGee", "#76FF03,#33691E", "There's a zombie on your lawn. He's on it.",
                hp(120, "movement_speed", 0, "follow_range", 64), dress("peashooter", item("bow", enchanted("power", 4, "punch", 2)), null, cloth(0x43A047, 0x43A047, 0x2E7D32))));
        out.add(mob("vindicator", "piranha_plant", "Pipe Dream", "#FF1744,#FFFFFF,#00C853", "The plumbers never call, only jump on him",
                hp(220, "movement_speed", 0.35, "scale", 1.3), dress("piranha_plant", item("iron_axe", enchanted("sharpness", 4)), null)));
        out.add(mob("husk", "venus_flytrap", "Feed Me, Steven", "#00E676,#FF4081", "Vegetarian. No, wait, the other way round.",
                hp(260, "movement_speed", 0.25, "scale", 1.6, "attack_damage", 14), dress("venus_flytrap", null, null, cloth(0x2E7D32, 0x2E7D32, 0x8D6E63))));
        out.add(mob("zombie", "sunflower", "Too Cool for Spring", "#FFEB3B,#FF9100", "Wears sunglasses because it is the sun",
                hp(150, "movement_speed", 0.33), effects("glowing", 0, "fire_resistance", 0), dress("sunflower", item("sunflower", enchanted("fire_aspect", 1, "sharpness", 3)), null, cloth(0x43A047, 0x43A047, 0x2E7D32))));
        out.add(mob("skeleton", "rose", "Every Rose Has Its Thorns", "#FF1744,#FF80AB,#2E7D32", "His are thorns three, on every piece",
                hp(140), gear("head", head("rose"), "mainhand", item("bow", enchanted("power", 3)), "offhand", item("rose_bush"),
                        "chest", dyed("leather_chestplate", 0x2E7D32, enchanted("thorns", 3)), "legs", dyed("leather_leggings", 0x2E7D32, enchanted("thorns", 3)), "feet", dyed("leather_boots", 0x1B5E20, enchanted("thorns", 3)))));
        out.add(mob("zombie", "groot", "I Am Root", "#8D6E63,#66BB6A", "He is root. He has sudo.",
                hp(500, "movement_speed", 0.25, "scale", 1.8, "attack_damage", 16, "knockback_resistance", 1), dress("groot", item("oak_sapling"), null, cloth(0x6D4C41, 0x5D4037, 0x4E342E))));
        out.add(mob("vindicator", "tree", "Barking Mad", "#00C853,#6D4C41", "You punched his family for a crafting table",
                hp(300, "movement_speed", 0.33, "scale", 1.4), dress("tree", item("diamond_axe", enchanted("efficiency", 5, "sharpness", 3)), null)));
        out.add(mob("husk", "palm_tree", "Face Palm", "#66BB6A,#FFE082", "On vacation. You ruined it.",
                hp(170, "movement_speed", 0.3, "attack_knockback", 3), dress("palm_tree", item("stick", enchanted("knockback", 3)), null, cloth(0x00ACC1, 0xFFB300, 0x8D6E63))));
        out.add(mob("zombie", "cactus", "Free Hugs, No Refunds", "#66BB6A,#1B5E20", "A very lonely cactus with thorns three",
                hp(200, "movement_speed", 0.26), gear("head", head("cactus"), "mainhand", item("cactus"), "offhand", item("cactus"),
                        "chest", dyed("leather_chestplate", 0x43A047, enchanted("thorns", 3)), "legs", dyed("leather_leggings", 0x43A047, enchanted("thorns", 3)), "feet", dyed("leather_boots", 0x43A047, enchanted("thorns", 3)))));
        out.add(mob("zombie_villager", "mandrake", "Do Not Repot", "#A1887F,#FF6D00", "Screams when pulled, hired or looked at",
                "VillagerData:{type:\"minecraft:swamp\",profession:\"minecraft:none\",level:1}", hp(110, "movement_speed", 0.4, "scale", 0.5), dress("mandrake", null, null, cloth(0x6D4C41, 0x6D4C41, 0x558B2F))));
        out.add(mob("zombie", "mushroom", "Such a Fun Guy", "#FF1744,#FFFFFF,#FFCC80", "Life of the party, mold of the basement",
                "IsBaby:1b", hp(120, "movement_speed", 0.33), effects("jump_boost", 2), dress("mushroom", item("red_mushroom"), item("brown_mushroom"), cloth(0xD50000, 0xFFECB3, 0x8D6E63))));
        out.add(mob("creeper", "bush", "Definitely a Bush", "#66BB6A,#33691E", "Move along. Bushes hiss sometimes.",
                "ExplosionRadius:2b", hp(30, "scale", 0.6, "movement_speed", 0.3)));
        out.add(mob("husk", "dead_bush", "You Forgot to Water Him", "#A1887F,#5D4037", "Two weeks. He counted.",
                hp(100, "movement_speed", 0.4), effects("weakness", 0), dress("dead_bush", item("bucket"), null, cloth(0x8D6E63, 0x8D6E63, 0x5D4037))));
        out.add(mob("snow_golem", null, "Budget Winter Garden", "#FFFFFF,#A5D6A7", "Grows snow, and only snow",
                hp(80, "scale", 1.3), effects("fire_resistance", 0, "regeneration", 1)));
        out.add(mob("stray", "christmas_tree", "Tree-son", "#00C853,#FF1744,#FFD740", "You cut him down, dressed him up and called it a holiday",
                hp(220, "movement_speed", 0.3, "scale", 1.5), effects("glowing", 0), dress("christmas_tree", item("bow", enchanted("power", 4, "flame", 1)), item("nether_star"), cloth(0x1B5E20, 0x1B5E20, 0x5D4037))));
        out.add(mob("zombie", "turnip", "Turnip for What", "#FFFFFF,#CE93D8,#76FF03", "The party starts when he's out of the ground",
                "IsBaby:1b", hp(80, "movement_speed", 0.45), effects("jump_boost", 4), dress("turnip", item("jukebox"), null, cloth(0xF3E5F5, 0xCE93D8, 0x66BB6A))));
        out.add(mob("camel", "melon_king", "Melon Drama", "#66BB6A,#FF5252,#FFD740", "Cried in the pilot, conquered in the finale",
                "Tame:1b", hp(200, "movement_speed", 0.22), gear("saddle", SADDLE),
                riders(rider("husk", hp(200), dress("melon_king", item("golden_spear"), item("melon_slice"), plate("golden", "coast", "emerald"))))));
        out.add(mob("iron_golem", null, "Lawn Mower Man", "#CFD8DC,#76FF03", "Every plant's worst nightmare. On your side, for now.",
                "PlayerCreated:1b", hp(400, "movement_speed", 0.45, "attack_damage", 25, "scale", 0.8)));
        out.add(mob("bogged", "flower_pot", "Potted, Not Planted", "#FF8A65,#FFEB3B,#43A047", "Rents the pot. Water not included.",
                hp(110, "scale", 0.6), dress("flower_pot", item("bow", enchanted("power", 3)), item("bone_meal"), cloth(0xBF360C, 0xBF360C, 0x3E2723))));
    }

    private static void monsters(List<Mob> out) {
        out.add(mob("vindicator", "mimic", "Free Loot, Trust Me", "#FFB300,#6D4C41", "Is a chest. Has teeth. Has your diamonds.",
                "DeathLootTable:\"minecraft:chests/simple_dungeon\"", hp(200, "movement_speed", 0.45, "scale", 0.8), effects("jump_boost", 2), dress("mimic", item("iron_axe"), null)));
        out.add(mob("zombie", "frankenstein", "Some Assembly Required", "#90A4AE,#76FF03", "There were three screws left over",
                hp(400, "movement_speed", 0.22, "scale", 1.5, "attack_damage", 16, "knockback_resistance", 1), dress("frankenstein", item("lightning_rod"), null, cloth(0x37474F, 0x263238, 0x212121))));
        out.add(mob("zombie", "bride", "Till Death Do Us Start", "#FFFFFF,#66BB6A", "The wedding was lovely. The groom came in parts.",
                hp(260, "movement_speed", 0.32), dress("bride", item("rose_bush", enchanted("sharpness", 5)), null, cloth(0xFFFFFF, 0xFFFFFF, 0xFFFFFF))));
        out.add(mob("drowned", "cthulhu", "Cthulhu Before Coffee", "#1DE9B6,#004D40", "Ph'nglui mglw'nafh five more minutes",
                hp(800, "scale", 2.8, "water_movement_efficiency", 1, "attack_damage", 20, "step_height", 3, "knockback_resistance", 1), dress("cthulhu", item("trident", enchanted("loyalty", 3, "impaling", 5)), item("heart_of_the_sea"), plate("netherite", "tide", "emerald"))));
        out.add(mob("zombie", "godzilla", "Property Damage", "#455A64,#00E5FF", "Insurance doesn't cover him. We asked.",
                hp(1024, "movement_speed", 0.25, "scale", 4, "attack_damage", 30, "attack_knockback", 4, "step_height", 4, "knockback_resistance", 1), dress("godzilla", null, null, cloth(0x263238, 0x263238, 0x263238))));
        out.add(mob("piglin_brute", "minotaur", "Bull in a China Shop", "#FFB300,#5D4037", "Got lost in his own maze. Twice.",
                "IsImmuneToZombification:1b", hp(450, "scale", 1.7, "movement_speed", 0.4, "attack_knockback", 3), dress("minotaur", item("netherite_axe", enchanted("sharpness", 5)), null, plate("copper", "raiser", "gold"))));
        out.add(mob("vex", "gremlin", "Fed After Midnight", "#76FF03,#FF1744", "You had three rules. THREE.",
                hp(50, "attack_damage", 8), dress("gremlin", item("shears"), null)));
        out.add(mob("vex", "eyeball", "Eye Spy With My Little Self", "#FFFFFF,#29B6F6", "Something beginning with you",
                hp(40, "scale", 1.5), effects("glowing", 0), dress("eyeball", item("spyglass"), null)));
        out.add(mob("evoker", "beholder", "Beauty Is in Him", "#FF4081,#FFEB3B", "Eye of the beholder. The rest is optional.",
                hp(250, "scale", 1.6), effects("slow_falling", 0), dress("beholder", null, null)));
        out.add(mob("zombie", "brain", "Big Brain Time", "#F48FB1,#CE93D8", "The other zombies follow him. Out of hunger.",
                hp(180, "movement_speed", 0.26, "spawn_reinforcements", 1), dress("brain", item("book", GLINT), item("redstone_torch"), cloth(0xFFFFFF, 0x90A4AE, 0x212121))));
        out.add(mob("skeleton", "banshee", "Karaoke Night", "#B2DFDB,#37474F", "Every song in the wrong key, at full volume",
                hp(160, "movement_speed", 0.36, "gravity", 0.03, "safe_fall_distance", 100), effects("slow_falling", 0), dress("banshee", item("goat_horn"), null, cloth(0xCFD8DC, 0xCFD8DC, 0xCFD8DC))));
        out.add(mob("zombie_villager", "nosferatu", "Night Shift Manager", "#BDBDBD,#880E4F", "Needs you to come in on Saturday. And your blood.",
                "VillagerData:{type:\"minecraft:snow\",profession:\"minecraft:none\",level:1}", hp(260, "movement_speed", 0.35, "scale", 1.2), effects("regeneration", 1), dress("nosferatu", null, item("clock"), cloth(0x111111, 0x111111, 0x111111))));
        out.add(mob("stray", "gargoyle", "Taken for Granite", "#B0BEC5,#546E7A", "Sat on a roof for 800 years. Knees are gone.",
                hp(350, "movement_speed", 0.2, "knockback_resistance", 1), effects("resistance", 2), gear("head", head("gargoyle"), "mainhand", item("bow", enchanted("power", 4)), "chest", item("elytra"),
                        "legs", item("iron_leggings", trim("sentry", "iron")), "feet", item("iron_boots", trim("sentry", "iron")))));
        out.add(mob("skeleton_horse", "dragon", "Dragon, Assembly Line B", "#E040FB,#00BFA5", "The real one was over budget",
                "Tame:1b,HasVisualFire:1b", hp(300, "movement_speed", 0.4, "scale", 1.5, "jump_strength", 1.2), effects("fire_resistance", 0),
                riders(rider("wither_skeleton", hp(250), effects("fire_resistance", 0), dress("dragon", item("netherite_spear", enchanted("fire_aspect", 2)), item("dragon_egg"), plate("netherite", "dune", "amethyst"))))));
        out.add(mob("hoglin", "hydra", "Group Project", "#7C4DFF,#1A237E", "Three heads, one does all the work",
                "IsImmuneToZombification:1b", hp(300, "scale", 1.6), tower(List.of(
                        rider("wither_skeleton", hp(120), dress("hydra", item("netherite_sword"), null, plate("netherite", "tide", "lapis"))),
                        rider("wither_skeleton", hp(120), dress("hydra", item("stone_sword"), null, plate("netherite", "tide", "lapis"))),
                        rider("wither_skeleton", hp(120), dress("hydra", item("writable_book"), null, plate("netherite", "tide", "lapis")))))));
        out.add(mob("zombie", "cookie_monster", "C Is for Concussion", "#2979FF,#8D6E63", "That's good enough for him",
                hp(260, "movement_speed", 0.38, "scale", 1.2), dress("cookie_monster", item("cookie", enchanted("sharpness", 5)), item("cookie"), cloth(0x1565C0, 0x1565C0, 0x1565C0))));
        out.add(mob("drowned", "swamp_monster", "Bog Standard", "#827717,#4E342E", "The basic model. Leather seats extra.",
                hp(240, "movement_speed", 0.28, "scale", 1.3), dress("swamp_monster", item("lily_pad"), null, cloth(0x558B2F, 0x4E342E, 0x33691E))));
        out.add(mob("husk", "worm", "Would You Still Love Me", "#FF1744,#8D6E63", "If I was a worm? Answer carefully.",
                hp(300, "movement_speed", 0.3, "scale", 1.6, "attack_damage", 14), dress("worm", null, null, cloth(0xBCAAA4, 0xBCAAA4, 0xA1887F))));
        out.add(mob("zombie", "tooth", "The Tooth Fairy's Ex", "#FFFFFF,#80DEEA", "Doesn't leave money. Doesn't wait until you're asleep.",
                hp(130, "movement_speed", 0.4, "scale", 0.9), effects("slow_falling", 0), gear("head", head("tooth"), "mainhand", item("iron_pickaxe", enchanted("sharpness", 4)), "chest", item("elytra", GLINT),
                        "legs", dyed("leather_leggings", 0xF8BBD0), "feet", dyed("leather_boots", 0xF8BBD0))));
        out.add(mob("zombie", "virus", "Works on My Machine", "#00E676,#212121", "Hit him and he makes copies",
                hp(150, "movement_speed", 0.35, "scale", 0.7, "spawn_reinforcements", 1), effects("infested", 0), dress("virus", null, null, cloth(0x2E7D32, 0x2E7D32, 0x1B5E20))));
        out.add(mob("vindicator", "sock_monkey", "The Missing Left Sock", "#B39DDB,#D32F2F", "The dryer didn't eat it. It escaped.",
                hp(120, "movement_speed", 0.48, "scale", 0.6), effects("jump_boost", 2), dress("sock_monkey", item("shears", enchanted("sharpness", 5)), null)));
        out.add(mob("endermite", null, "Mitey Fine", "#E040FB,#4A148C", "The bug in your code, in person",
                hp(200, "scale", 3.5, "attack_damage", 10, "movement_speed", 0.35)));
        out.add(mob("creeper", "monster", "Monster Under the Bed", "#76FF03,#512DA8", "Pays rent. Scared of your feet.",
                "ExplosionRadius:1b", hp(60, "scale", 0.35, "movement_speed", 0.4), effects("invisibility", 0)));
    }
}
