package infinityitemeditor.tabs;

import net.minecraft.world.item.CreativeModeTab;

import java.util.ArrayList;
import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** Villagers and wandering traders with themed shops, shown at the top of the Void tab. */
final class MobShops {
    private MobShops() {
    }

    static void add(CreativeModeTab.ItemDisplayParameters params, SafeOutput out) {
        MobPresets.accept(all(), params, out);
    }

    static List<Mob> all() {
        List<Mob> out = new ArrayList<>();
        out.add(shop("santa", "Santa's Outlet Store", "#FF1744,#FFFFFF,#00C853", "Presents all year, no chimney needed", "snow", "toolsmith",
                sell("1 emerald", good(8, "cookie", "Santa's Cookie", "#D7853A,#FFFFFF", "Makes you fast. He noticed.", snack(4, 30, "speed", 1))),
                sell("1 emerald", good(4, "honey_bottle", "Hot Cocoa", "#6D4C41,#FFCCBC", "Warm on the inside", snack(6, 60, "fire_resistance", 0, "regeneration", 0))),
                sell("5 emerald", hat("santa", "Santa Mask", "#FF1744,#FFFFFF")),
                sell("5 emerald", hat("elf", "Elf Mask", "#00C853,#FFFFFF")),
                sell("8 emerald", hat("red_present", "Head in a Box", "#FF1744,#FFD740")),
                sell("10 coal", good(1, "stick", "Naughty List Stick", "#FF1744,#212121", "For those who paid in coal", enchanted("knockback", 5)))));
        out.add(shop("chef", "Krusty Slab", "#FFB300,#D84315", "Fast food. The food runs too.", "plains", "butcher",
                sell("2 emerald", good(4, "cooked_beef", "Double Slab Burger", "#D84315,#FFB300", "Two halves make a whole", snack(12, 30, "strength", 0, "slowness", 0))),
                sell("1 emerald", good(16, "baked_potato", "Creeper Fries", "#FFEB3B,#76FF03", "Salted. Unstable.", snack(5, 20, "jump_boost", 2))),
                sell("1 emerald", good(1, "honey_bottle", "Large Cola", "#5D4037,#FFFFFF", "Mostly ice", snack(2, 45, "haste", 1, "speed", 0))),
                sell("3 emerald", good(8, "chicken", "Definitely Cooked Nuggets", "#FFE082,#FF8A80", "The chef said it's fine", snack(6, 15, "nausea", 0, "luck", 1))),
                sell("6 emerald", hat("burger", "Burger Hat", "#FFB300,#76FF03"))));
        out.add(shop("bartender", "Drinks on Me", "#FFB74D,#8D6E63", "They are not on him", "savanna", "cleric",
                sell("2 emerald", good(1, "potion", "Liquid Courage", "#FFD740,#FF6D00", "You can take them. All of them.", brew(0xFFB300, 180, "strength", 1, "nausea", 0))),
                sell("2 emerald", good(1, "potion", "Moonshine", "#E8EAF6,#7986CB", "Glows in the dark, and so do you", brew(0xE8EAF6, 180, "night_vision", 0, "glowing", 0, "jump_boost", 3))),
                sell("3 emerald", good(1, "potion", "Espresso Yourself", "#6D4C41,#FFE0B2", "Forty shots in one cup", brew(0x3E2723, 120, "speed", 4, "haste", 3))),
                sell("3 emerald", good(1, "potion", "Flat Water", "#B3E5FC,#FFFFFF", "Zero calories, zero effect", brew(0xB3E5FC, 1))),
                sell("4 emerald", good(1, "splash_potion", "Spilled Drink", "#FF80AB,#7C4DFF", "Sorry about your shirt", brew(0xFF4081, 60, "slowness", 2, "nausea", 0)))));
        out.add(shop("blacksmith", "Stab & Slab Armory", "#CFD8DC,#FF6D00", "If it's dull, it's free. Nothing is dull.", "plains", "weaponsmith",
                sell("20 emerald", good(1, "diamond_sword", "The Long Argument", "#40C4FF,#FFFFFF", "Reaches further than your point", enchanted("sharpness", 5),
                        modifiers("mainhand", "attack_damage", 7, "attack_speed", -2.4, "entity_interaction_range", 3))),
                sell("20 emerald", good(1, "netherite_axe", "Tax Return", "#FFD740,#424242", "Slow, painful, once a year", enchanted("sharpness", 5),
                        modifiers("mainhand", "attack_damage", 19, "attack_speed", -3.5, "attack_knockback", 2))),
                sell("12 emerald", good(1, "iron_sword", "Butter Knife", "#FFF59D,#FFFFFF", "Weak, but swings like mad",
                        modifiers("mainhand", "attack_damage", 1, "attack_speed", 12))),
                sell("15 emerald", good(1, "mace", "Uninstaller", "#FF1744,#B0BEC5", "Removes players from the game", enchanted("density", 5, "wind_burst", 3))),
                sell("15 emerald", good(1, "netherite_spear", "Toothpick", "#D7A86E,#FFFFFF", "For very big teeth", enchanted("lunge", 3, "sharpness", 5))),
                sell("10 emerald", good(1, "shield", "Personal Space", "#80D8FF,#2979FF", "Please step back", modifiers("offhand", "knockback_resistance", 0.5, "armor", 4), enchanted("unbreaking", 3)))));
        out.add(shop("knight", "Suit Yourself", "#B0BEC5,#1E88E5,#FFD740", "Tailor-made armor for one size", "taiga", "armorer",
                sell("30 emerald", good(1, "netherite_helmet", "Thinking Cap", "#B388FF,#424242", "Comes with free thoughts", trim("eye", "amethyst"), enchanted("protection", 4, "respiration", 3))),
                sell("35 emerald", good(1, "netherite_chestplate", "Dad Bod Plate", "#FF8A65,#424242", "It's all muscle underneath", trim("host", "copper"), enchanted("protection", 4, "thorns", 3))),
                sell("32 emerald", good(1, "netherite_leggings", "Fancy Pants", "#FFD740,#424242", "Nobody else has pants this fancy", trim("spire", "gold"), enchanted("protection", 4, "swift_sneak", 3))),
                sell("30 emerald", good(1, "netherite_boots", "Clown Shoes", "#FF1744,#FFEB3B,#2979FF", "Honk with every step", trim("wild", "redstone"), enchanted("protection", 4, "feather_falling", 4))),
                sell("25 emerald", good(1, "leather_boots", "Moon Boots", "#E8EAF6,#7986CB", "Gravity is optional", "\"minecraft:dyed_color\":15264502",
                        modifiers("feet", "gravity", -0.05, "safe_fall_distance", 50, "jump_strength", 0.3))),
                sell("25 emerald", good(1, "leather_leggings", "Tiny Trousers", "#FF80AB,#FFFFFF", "Shrinks in the wash. So do you.", "\"minecraft:dyed_color\":16744619",
                        modifiers("legs", "scale", -0.5, "movement_speed", 0.05)))));
        out.add(shop("jester", "Heads Up Hats", "#D500F9,#FFEA00,#00E5FF", "Lose your head, buy another", "savanna", "leatherworker",
                sell("4 emerald", hat("doge", "Much Hat", "#FFE082,#D7A86E")),
                sell("4 emerald", hat("troll_face", "Problem Mask", "#FFFFFF,#9E9E9E")),
                sell("4 emerald", hat("disco", "Disco Head", RAINBOW)),
                sell("4 emerald", hat("tv", "TV Head", RAINBOW)),
                sell("4 emerald", hat("rubik", "Unsolved Problems", "#FFFFFF,#FF1744")),
                sell("4 emerald", hat("duck", "Quack Pack", "#FFEB3B,#FF6D00")),
                sell("4 emerald", hat("sus", "Sus Helmet", "#FF1744,#B71C1C")),
                sell("4 emerald", hat("lucky_block", "Lucky Head", "#FFD740,#FFFFFF"))));
        out.add(shop("librarian", "Read the Fine Print", "#4FC3F7,#FFFFFF", "Late fees are paid in blood", "plains", "librarian",
                sell("10 emerald", good(1, "enchanted_book", "Cutting Remarks", "#FF1744,#FFFFFF", "Words can hurt", stored("sharpness", 5, "fire_aspect", 2, "looting", 3))),
                sell("10 emerald", good(1, "enchanted_book", "Defence for Dummies", "#2979FF,#FFFFFF", "Chapter one: duck", stored("protection", 4, "thorns", 3, "unbreaking", 3))),
                sell("10 emerald", good(1, "enchanted_book", "Dig Deep", "#8D6E63,#FFD740", "A self-help book for miners", stored("efficiency", 5, "fortune", 3, "mending", 1))),
                sell("10 emerald", good(1, "enchanted_book", "Archery and You", "#76FF03,#FFFFFF", "Mostly about You", stored("power", 5, "infinity", 1, "flame", 1))),
                sell("1 emerald + 1 book", good(1, "book", "Untitled Goose Novel", "#FFFFFF,#FF6D00", "Honk", GLINT))));
        out.add(shop("miner", "Rock Bottom Prices", "#8D6E63,#40C4FF", "He's hit it, twice", "taiga", "mason",
                sell("15 emerald", good(1, "netherite_pickaxe", "Neighbor Waker", "#FFD740,#FF6D00", "6 am. Every day.", enchanted("efficiency", 5, "fortune", 3, "unbreaking", 3))),
                sell("15 emerald", good(1, "diamond_pickaxe", "Kid Gloves", "#80D8FF,#FFFFFF", "Picks blocks up, gently", enchanted("efficiency", 5, "silk_touch", 1))),
                sell("12 emerald", good(1, "netherite_shovel", "Can You Dig It", "#A1887F,#FFD740", "Yes. You can.", enchanted("efficiency", 5), modifiers("mainhand", "attack_damage", 5, "block_interaction_range", 5))),
                sell("32 cobblestone", item("emerald")), sell("8 raw_iron", item("emerald")), sell("1 diamond", items(5, "emerald")),
                sell("5 emerald", hat("miner", "Miner's Face", "#FFD740,#8D6E63"))));
        out.add(shop("pirate", "Yarr-d Sale", "#FFD740,#D50000", "Fell off the back of a ship", "swamp", "cartographer",
                sell("10 emerald", good(1, "golden_sword", "Cutlass of Discount", "#FFD740,#FFFFFF", "Half a sword, half price", enchanted("sharpness", 5, "looting", 3))),
                sell("8 emerald", good(1, "spyglass", "Second-Hand Eye", "#80D8FF,#8D6E63", "Previous owner didn't see it coming")),
                sell("5 emerald", good(1, "potion", "Bottle of Rum", "#D7853A,#FFD740", "Yo ho ho", brew(0xB5651D, 90, "nausea", 0, "resistance", 1))),
                sell("12 emerald", good(1, "trident", "Fancy Fork", "#00E5FF,#00897B", "Comes back to the table", enchanted("loyalty", 3, "impaling", 5))),
                sell("6 emerald", hat("pirate", "Captain's Face", "#FFD740,#212121")), sell("6 emerald", item("heart_of_the_sea"))));
        out.add(shop("jukebox", "Off the Record", "#E040FB,#00E5FF", "Has only heard of bands you haven't", "jungle", "librarian",
                sell("3 emerald", item("music_disc_pigstep")), sell("3 emerald", item("music_disc_otherside")), sell("3 emerald", item("music_disc_creator")),
                sell("3 emerald", item("music_disc_lava_chicken")), sell("3 emerald", item("music_disc_tears")), sell("5 emerald", item("jukebox")),
                sell("4 emerald", item("goat_horn", "\"minecraft:instrument\":\"minecraft:dream_goat_horn\""))));
        out.add(shop("firefighter", "Safety Third Fireworks", RAINBOW, "Has all but two of his fingers", "desert", "fletcher",
                sell("2 emerald", good(8, "firework_rocket", "Big Ball of Regret", "#FF1744,#FFEA00", "Aim away from face", rocket(2, "large_ball", 0xFF1744, 0xFFEA00, 0xFF6D00))),
                sell("2 emerald", good(8, "firework_rocket", "Star Student", "#FFD740,#FFFFFF", "Five points", rocket(2, "star", 0xFFD740, 0xFFFFFF))),
                sell("2 emerald", good(8, "firework_rocket", "Awww Man Rocket", "#76FF03,#1B5E20", "So we back in the sky", rocket(1, "creeper", 0x76FF03))),
                sell("2 emerald", good(8, "firework_rocket", "Rainbow Sneeze", RAINBOW, "Gesundheit", rocket(3, "burst", 0xFF5555, 0xFFFF55, 0x55FF55, 0x5599FF, 0xFF55FF))),
                sell("3 emerald", good(16, "firework_rocket", "Just the Fuel", "#CFD8DC,#90A4AE", "For wings, not for fun", "\"minecraft:fireworks\":{flight_duration:3b}")),
                sell("20 emerald", good(1, "elytra", "Bad Idea", "#FF6D00,#D50000", "Fireworks sold separately", enchanted("unbreaking", 3)))));
        out.add(shop("elf", "Point Taken", "#76FF03,#FFF59D", "Arrows for every kind of enemy", "jungle", "fletcher",
                sell("15 emerald", good(1, "bow", "Long Distance Call", "#76FF03,#00E5FF", "They always pick up", enchanted("power", 5, "punch", 2, "infinity", 1, "flame", 1))),
                sell("15 emerald", good(1, "crossbow", "Confetti Cannon", RAINBOW, "Three at a time", enchanted("multishot", 1, "quick_charge", 3))),
                sell("3 emerald", good(16, "tipped_arrow", "Arrow of Floaty Shame", "#B388FF,#FFFFFF", "Up they go", brew(0xCE93D8, 5, "levitation", 2))),
                sell("3 emerald", good(16, "tipped_arrow", "Arrow of Bedtime", "#1A237E,#7986CB", "Good night", brew(0x1A237E, 10, "blindness", 0, "slowness", 3))),
                sell("3 emerald", good(16, "tipped_arrow", "Cupid's Mistake", "#FF80AB,#FF4081", "Heals them. Oops.", brew(0xFF4081, 10, "regeneration", 2))),
                sell("5 emerald", hat("cupid", "Cupid's Face", "#FF4081,#FFFFFF"))));
        out.add(shop("farmer", "Lettuce Eat", "#76FF03,#8D6E63", "Farm to table to pocket", "plains", "farmer",
                sell("1 emerald", good(16, "golden_carrot", "Carrot, but Better", "#FFD740,#FF6D00", "Sees in the dark, so will you", snack(8, 120, "night_vision", 0))),
                sell("2 emerald", good(4, "apple", "One a Day", "#FF1744,#76FF03", "Keeps the doctor away", snack(6, 60, "regeneration", 1))),
                sell("1 emerald", good(8, "poisonous_potato", "Organic Potato", "#CDDC39,#8D6E63", "All natural. Including the poison.", snack(1, 5, "poison", 0))),
                sell("3 emerald", good(8, "sweet_berries", "Zoomies Berries", "#FF1744,#E040FB", "Give one to nobody's dog", snack(2, 20, "speed", 4))),
                sell("20 wheat", item("emerald")), sell("1 pumpkin", item("emerald"))));
        out.add(shop("sumo", "Wok and Roll", "#FF7043,#FFFFFF,#212121", "The fish is fresh. It bit him.", "swamp", "fisherman",
                sell("1 emerald", good(8, "cooked_salmon", "Salmon Nigiri", "#FF7043,#FFFFFF", "Swims like a dream", snack(6, 60, "dolphins_grace", 0))),
                sell("1 emerald", good(8, "dried_kelp", "Kelp Roll", "#1B5E20,#FFFFFF", "Breathe easy", snack(4, 120, "water_breathing", 0))),
                sell("2 emerald", good(1, "pufferfish", "Chef's Roulette", "#FFEB3B,#D50000", "He's cut it right. Probably.", snack(10, 20, "strength", 3, "poison", 1))),
                sell("12 emerald", good(1, "fishing_rod", "The Hooker", "#40C4FF,#FFFFFF", "Catches fish and feelings", enchanted("luck_of_the_sea", 3, "lure", 3)))));
        out.add(shop("doctor", "Dr. Feelgood", "#FFFFFF,#FF1744", "Not a real doctor. Not a fake one either.", "snow", "cleric",
                sell("3 emerald", good(1, "potion", "Cough Syrup", "#FF1744,#E040FB", "Grape flavor, sort of", brew(0x7B1FA2, 60, "regeneration", 3))),
                sell("5 emerald", good(1, "honey_bottle", "Placebo", "#FFFFFF,#FFD740", "Works if you believe", snack(1, 60, "absorption", 4))),
                sell("8 emerald", item("golden_apple")), sell("25 emerald", item("totem_of_undying")),
                sell("2 emerald", good(1, "splash_potion", "Group Therapy", "#FF80AB,#FFFFFF", "Bring your friends", brew(0xFF80AB, 30, "regeneration", 2))),
                sell("16 rotten_flesh", item("emerald"))));
        out.add(shop("grandma", "Grandma's Yarn Barn", "#F8BBD0,#CE93D8", "You look thin. Eat something.", "taiga", "shepherd",
                sell("1 emerald", good(8, "cookie", "Grandma's Cookies", "#D7853A,#FFE0B2", "Made with love and butter", snack(8, 60, "regeneration", 0, "saturation", 0))),
                sell("6 emerald", good(1, "leather_chestplate", "Itchy Sweater", "#FF1744,#00C853", "You will wear it", "\"minecraft:dyed_color\":12000284", enchanted("protection", 4, "thorns", 3, "binding_curse", 1))),
                sell("4 emerald", good(1, "leather_boots", "Fuzzy Socks", "#F8BBD0,#FFFFFF", "Slide responsibly", "\"minecraft:dyed_color\":16301008", modifiers("feet", "movement_speed", 0.04, "armor", 1), enchanted("frost_walker", 2))),
                sell("12 string", item("emerald")), sell("4 emerald", hat("grandma", "Grandma's Face", "#F8BBD0,#B0BEC5"))));
        out.add(shop("slot_machine", "The House Always Wins", "#FFD740,#D50000,#FFD740", "Bad deals, but they glow", "desert", "cartographer",
                sell("64 emerald", good(1, "emerald", "Jackpot", "#FFD740,#76FF03", "You won! One emerald.", GLINT)),
                sell("1 diamond", good(1, "gold_nugget", "Poker Chip", "#FF1744,#FFFFFF", "Not worth a diamond")),
                sell("5 emerald", hat("dice", "Snake Eye", "#FFFFFF,#212121")),
                sell("5 emerald", good(1, "rabbit_foot", "Lucky Foot", "#00E676,#FFD740", "Wasn't lucky for the rabbit", snack(1, 300, "luck", 4))),
                sell("10 emerald", hat("money_bag", "Rich Person Mask", "#FFD740,#8D6E63"))));
        out.add(trader("thief", "Totally Legal Goods", "#9E9E9E,#D500F9", "You didn't get it from him",
                sell("8 emerald", good(1, "ender_pearl", "Hot Pearl", "#1DE9B6,#FF1744", "Hot as in stolen")),
                sell("30 emerald", good(1, "netherite_sword", "Evidence", "#D50000,#424242", "Wipe the handle", enchanted("sharpness", 5, "looting", 3, "vanishing_curse", 1))),
                sell("5 emerald", good(1, "potion", "Tax Evasion", "#CFD8DC,#90A4AE", "They can't tax what they can't see", brew(0xCFD8DC, 300, "invisibility", 0))),
                sell("20 emerald", good(1, "paper", "Fake ID", "#80D8FF,#FFFFFF", "Name: Steve. Age: yes.", GLINT)),
                sell("15 emerald", hat("thief", "Nobody's Face", "#9E9E9E,#D50000"))));
        out.add(trader("merchant", "Honest Bob", "#FFEB3B,#76FF03", "Every deal is a scam, but he's so nice about it",
                sell("10 diamond", good(1, "dirt", "Ancient Dirt", "#8D6E63,#FFD740", "Very old. Very dirt.", GLINT)),
                sell("5 diamond", good(1, "stick", "Invisible Sword (Handle)", "#FFFFFF,#80D8FF", "The blade is extra")),
                sell("20 diamond", good(1, "glass_bottle", "Bottled Air", "#B3E5FC,#FFFFFF", "Freshly squeezed")),
                sell("1 netherite_ingot", good(1, "cobblestone", "Pet Rock", "#B0BEC5,#76FF03", "His name is Kevin", GLINT)),
                sell("1 emerald", good(1, "bowl", "Soup of the Day", "#D7A86E,#FFFFFF", "Not today"))));
        out.add(trader("wizard", "Wand-ering Wizard", "#7C4DFF,#40C4FF,#FFEA00", "Left his tower to see the world and overcharge it",
                sell("20 emerald", good(1, "blaze_rod", "Wand of Go Away", "#FF6D00,#FFEA00", "Works on people, mostly", enchanted("knockback", 5), GLINT)),
                sell("20 emerald", good(1, "amethyst_shard", "Shard of Reach", "#CE93D8,#7C4DFF", "Hold it and grab things from afar", GLINT, modifiers("offhand", "block_interaction_range", 5, "entity_interaction_range", 2))),
                sell("15 emerald", good(1, "feather", "Feather of Not Dying", "#FFFFFF,#80D8FF", "Hold it in your other hand and fall with style", GLINT, modifiers("offhand", "safe_fall_distance", 100))),
                sell("10 emerald", good(1, "potion", "Mystery Brew", RAINBOW, "Even he doesn't know", brew(0x7C4DFF, 60, "speed", 2, "jump_boost", 4, "slow_falling", 0, "glowing", 0))),
                sell("8 emerald", hat("wizard", "Wizard's Face", "#7C4DFF,#40C4FF"))));
        out.add(trader("astronaut", "Lost in Trade", "#FFFFFF,#7C4DFF,#FF6D00", "Accepts emeralds, moon rocks and directions home",
                sell("4 emerald", good(4, "end_stone", "Genuine Moon Rock", "#E8EAF6,#FFF59D", "Do not ask which moon")),
                sell("3 emerald", good(8, "chorus_fruit", "Freeze-Dried Dinner", "#CE93D8,#FFFFFF", "Lunch in zero gravity", snack(6, 15, "slow_falling", 0, "jump_boost", 4))),
                sell("12 emerald", hat("astronaut", "Space Helmet", "#7C4DFF,#FF6D00")), sell("12 emerald", hat("globe", "Whole Wide World", "#2979FF,#00C853")),
                sell("12 emerald", hat("alien", "First Contact", "#69F0AE,#00BFA5")), sell("25 emerald", item("elytra"))));
        return out;
    }
}
