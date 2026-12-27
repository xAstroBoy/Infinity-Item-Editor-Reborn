package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobCreatures.CORAL;
import static infinityitemeditor.tabs.MobCreatures.FLOATING;
import static infinityitemeditor.tabs.MobCreatures.shell;
import static infinityitemeditor.tabs.MobKit.*;

/** Flying dishes with a meal on top, angry household items, animals and people from the internet, in the Custom Mobs tab. */
final class MobOddities {
    private MobOddities() {
    }

    static void add(List<Mob> out) {
        dishes(out);
        household(out);
        animals(out);
        people(out);
    }

    /** A floating nautilus as the plate, with the food riding on it. */
    private static Mob dish(String head, String name, String colors, String lore, String armor, double scale, String food) {
        return mob("zombie_nautilus", head, name, colors, lore, CORAL, FLOATING, hp(250, "scale", scale, "movement_speed", 0.45), shell(armor), riders(food));
    }

    private static void dishes(List<Mob> out) {
        out.add(dish("burger", "Dish of the Day", "#FFB300,#D84315", "Same as yesterday. It remembers you.", "golden", 1.4,
                rider("husk", hp(120), dress("burger", item("iron_shovel", enchanted("sharpness", 4)), null, cloth(0xD32F2F, 0xFFC107, 0x212121)))));
        out.add(dish("frying_pan", "Pan Am Flight 1", "#90A4AE,#FFFFFF,#1E88E5", "Non-stick, non-stop", "netherite", 1.5,
                rider("zombie", hp(150), dress("frying_pan", item("iron_shovel", enchanted("knockback", 4)), null, plate("iron", null, null)))));
        out.add(dish("ramen", "Soup, There It Is", "#FF7043,#FFECB3", "Served hot, at eye level", "copper", 1.4,
                rider("drowned", hp(120), dress("ramen", item("trident"), null, cloth(0xD32F2F, 0xFFECB3, 0x212121)))));
        out.add(dish("strawberry", "Just Desserts", "#FF1744,#F8BBD0,#FFFFFF", "You get exactly what you deserve", "golden", 1.2,
                rider("skeleton", hp(110), dress("strawberry", item("bow", enchanted("power", 4)), null, cloth(0xFF1744, 0xF8BBD0, 0xFFFFFF)))));
        out.add(dish("lobster", "Surf and Turf War", "#FF3D00,#FFD740", "The market price is your life", "diamond", 1.6,
                rider("drowned", hp(200), dress("lobster", item("shears", enchanted("sharpness", 5)), item("shears"), cloth(0xD50000, 0xD50000, 0xD50000)))));
        out.add(dish("fries", "Comes with Fries", "#FFEB3B,#D50000", "You ordered a salad. He took that personally.", "golden", 1.2,
                rider("skeleton", hp(110), dress("fries", item("bow", enchanted("flame", 1, "power", 3)), null, cloth(0xD50000, 0xFFEB3B, 0xD50000)))));
        out.add(dish("cake", "Birthday Dishaster", "#F8BBD0,#FFFFFF,#FF80AB", "Make a wish. Wish harder.", "iron", 1.5,
                rider("zombie", "IsBaby:1b", hp(100), dress("cake", item("candle", enchanted("fire_aspect", 2, "sharpness", 4)), null, cloth(0xFFFFFF, 0xF8BBD0, 0xD50000)))));
        out.add(dish("teapot", "Tea Time Is Over", "#FFFFFF,#F48FB1", "One lump or two? He means on your head.", "copper", 1.1,
                rider("stray", hp(120), dress("teapot", item("bow", enchanted("punch", 2, "power", 3)), null, cloth(0xFFFFFF, 0xFFFFFF, 0xF48FB1)))));
        out.add(mob("nautilus", null, "Dish Washed Up", "#4FC3F7,#90A4AE", "Used to be on TV", FLOATING, hp(60, "scale", 0.6, "movement_speed", 0.1), effects("weakness", 0)));
        out.add(mob("zombie_nautilus", null, "Stack of Dirty Dishes", "#8D6E63,#CFD8DC", "It's your turn. It has been your turn for a week.",
                CORAL, FLOATING, hp(200, "scale", 1.4), tower(List.of(rider("zombie_nautilus", stats("scale", 1.2)), rider("zombie_nautilus", stats("scale", 1)), rider("zombie_nautilus", stats("scale", 0.8))))));
    }

    private static void household(List<Mob> out) {
        out.add(mob("zombie", "toaster", "Toast Malone", "#CFD8DC,#FF7043", "Pops up when you least expect it",
                hp(140), effects("jump_boost", 5), dress("toaster", item("bread", enchanted("fire_aspect", 2)), null, plate("iron", null, null))));
        out.add(mob("husk", "alarm_clock", "Five More Minutes", "#FFB300,#FFFFFF", "It is never five more minutes",
                hp(120, "movement_speed", 0.45), dress("alarm_clock", item("clock", enchanted("knockback", 3)), item("bell"), cloth(0x6D4C41, 0xFFFFFF, 0x212121))));
        out.add(mob("zombie", "vacuum", "Sucks to Be You", "#EF5350,#B0BEC5", "Cats and creepers fear him alike",
                hp(180, "movement_speed", 0.38), dress("vacuum", item("hopper", enchanted("sharpness", 4)), null, cloth(0xD32F2F, 0x90A4AE, 0x212121))));
        out.add(mob("vindicator", "phone", "Your Car's Extended Warranty", "#FF1744,#FFFFFF", "He's been trying to reach you",
                hp(150, "movement_speed", 0.55, "follow_range", 128), dress("phone", item("iron_axe"), null)));
        out.add(mob("skeleton", "traffic_light", "Yellow Means Faster", "#FF1744,#FFEB3B,#00E676", "Red light. You moved.",
                hp(160, "follow_range", 64), effects("glowing", 0), dress("traffic_light", item("bow", enchanted("power", 5)), null, cloth(0x212121, 0x212121, 0x212121))));
        out.add(mob("zombie", "stop_sign", "Can't Stop Won't Stop", "#FF1744,#FFFFFF", "A stop sign that never read itself",
                hp(150, "movement_speed", 0.5, "attack_knockback", 4), dress("stop_sign", item("iron_shovel"), null, cloth(0x9E9E9E, 0x9E9E9E, 0x616161))));
        out.add(mob("piglin", "piggy_bank", "Inflation", "#F8BBD0,#FFD740", "Every time you look at him he's bigger, and worth less",
                "IsImmuneToZombification:1b,DeathLootTable:\"minecraft:chests/ruined_portal\"", hp(200, "scale", 2.4), dress("piggy_bank", item("golden_sword"), item("gold_nugget"), cloth(0xF8BBD0, 0xF8BBD0, 0xF48FB1))));
        out.add(mob("zombie", "gameboy", "Low Battery Larry", "#9E9D24,#CFD8DC", "One bar left and he's saving it for you",
                hp(110, "movement_speed", 0.2), dress("gameboy", item("redstone"), item("copper_ingot"), cloth(0xBDBDBD, 0xBDBDBD, 0x880E4F))));
        out.add(mob("skeleton", "speaker", "Drop the Bass", "#FF9100,#212121", "Dropped it on his foot. Now he's angry.",
                hp(160, "scale", 1.3), dress("speaker", item("bow", enchanted("punch", 3)), item("note_block"), cloth(0x212121, 0x212121, 0x212121))));
        out.add(mob("husk", "lava_lamp", "Groovy, Baby", "#FF6D00,#E040FB,#FF6D00", "Has been melting since 1973",
                hp(150, "movement_speed", 0.18), effects("fire_resistance", 0, "glowing", 0), dress("lava_lamp", item("magma_cream", enchanted("fire_aspect", 1)), null, cloth(0xFF6D00, 0x7B1FA2, 0xFFEB3B))));
        out.add(mob("evoker", "magic_ball", "Outlook Not So Good", "#29B6F6,#1A237E", "Ask again later. If there is a later.",
                hp(180), dress("magic_ball", null, null)));
        out.add(mob("zombie", "mailbox", "You've Got Maul", "#1E88E5,#FFFFFF", "Bites the mailman back",
                hp(140), dress("mailbox", item("paper", enchanted("sharpness", 5)), item("feather"), cloth(0x1565C0, 0x1565C0, 0x212121))));
        out.add(mob("stray", "snow_globe", "Shaken, Not Purred", "#E1F5FE,#90CAF9", "There's a tiny village in there. They're scared too.",
                hp(130), dress("snow_globe", item("bow", enchanted("punch", 2)), item("snowball"), cloth(0xE1F5FE, 0xE1F5FE, 0x6D4C41))));
        out.add(mob("zombie", "wet_floor_bot", "Caution: Wet Paint and Wet You", "#FFEB3B,#212121", "The floor was dry. He fixed that.",
                hp(200, "movement_speed", 0.35), dress("wet_floor_bot", item("wet_sponge", enchanted("knockback", 3)), item("water_bucket"), cloth(0xFFEB3B, 0xFFEB3B, 0x212121))));
        out.add(mob("copper_golem", "cardboard_robot", "Beep Boop, I Am a Real Robot", "#D7A86E,#80DEEA", "It's a box. There are two kids in there.",
                hp(50, "scale", 1.6), gear("head", head("cardboard_robot"))));
        out.add(mob("husk", "poop", "Number Two", "#8D6E63,#4E342E", "Beat number one in a fight",
                hp(222, "movement_speed", 0.22), effects("infested", 0), dress("poop", item("brown_dye"), item("paper"), cloth(0x5D4037, 0x5D4037, 0x4E342E))));
    }

    private static void animals(List<Mob> out) {
        out.add(mob("zombie", "goose", "Peace Was Never an Option", "#FFFFFF,#FF9100", "HONK. He has your keys.",
                hp(200, "movement_speed", 0.5, "scale", 0.7, "attack_knockback", 3), dress("goose", item("tripwire_hook", enchanted("sharpness", 5)), null, cloth(0xFFFFFF, 0xFFFFFF, 0xFF9100))));
        out.add(mob("zombie", "capybara", "Okay, I Pull Up", "#A1887F,#FFCC80", "Friends with everyone. Except you.",
                hp(300, "movement_speed", 0.25), effects("regeneration", 1), dress("capybara", item("melon_slice"), null, cloth(0x8D6E63, 0x8D6E63, 0x6D4C41))));
        out.add(mob("husk", "gym_rat", "Never Skips Leg Day", "#E040FB,#40C4FF,#FFEB3B", "Whey too much protein",
                hp(500, "movement_speed", 0.33, "scale", 1.6, "attack_damage", 18, "knockback_resistance", 1), effects("strength", 2), dress("gym_rat", item("heavy_core"), null, null, dyed("leather_leggings", 0xD500F9), dyed("leather_boots", 0xFFFFFF))));
        out.add(mob("skeleton", "pigeon", "Government Drone", "#90A4AE,#5C6BC0", "Birds aren't real. His camera is.",
                hp(90, "gravity", 0.02, "safe_fall_distance", 200, "movement_speed", 0.35, "scale", 0.6), effects("slow_falling", 0), gear("head", head("pigeon"), "mainhand", item("spyglass"), "chest", item("elytra"))));
        out.add(mob("vindicator", "seagull", "Mine Mine Mine", "#FFFFFF,#FFEB3B", "It was your sandwich. Was.",
                hp(100, "movement_speed", 0.55, "scale", 0.7), dress("seagull", item("golden_axe", enchanted("looting", 3)), item("bread"))));
        out.add(mob("zombie", "sloth", "Be There in an Hour", "#A1887F,#C5E1A5", "One punch a week. It's worth the wait.",
                hp(300, "movement_speed", 0.06, "attack_damage", 80), dress("sloth", null, null, cloth(0x8D6E63, 0x8D6E63, 0x6D4C41))));
        out.add(mob("husk", "koala", "Drop Bear", "#B0BEC5,#FFFFFF", "Australia warned you",
                hp(180, "movement_speed", 0.4, "safe_fall_distance", 1000, "attack_damage", 14), dress("koala", item("bamboo"), null, cloth(0x90A4AE, 0x90A4AE, 0x607D8B))));
        out.add(mob("drowned", "platypus", "A Platypus? With a Hat?!", "#00BFA5,#FF9100", "Semi-aquatic, egg-laying, fully armed",
                hp(200, "movement_speed", 0.4, "water_movement_efficiency", 1), dress("platypus", item("iron_sword", enchanted("sharpness", 5)), null, cloth(0x00897B, 0x00897B, 0xFF9100))));
        out.add(mob("vindicator", "beaver", "Dam It All", "#8D6E63,#FFEB3B", "Your wooden house looks delicious",
                hp(160, "movement_speed", 0.4, "scale", 0.8), dress("beaver", item("diamond_axe", enchanted("efficiency", 5)), item("oak_log"))));
        out.add(mob("drowned", "otter", "Otterly Ridiculous", "#8D6E63,#4FC3F7", "Holds hands. Then breaks them.",
                hp(110, "movement_speed", 0.4, "scale", 0.75, "water_movement_efficiency", 1), dress("otter", item("nautilus_shell", enchanted("sharpness", 4)), null, cloth(0x6D4C41, 0x6D4C41, 0x5D4037))));
        out.add(mob("skeleton", "flamingo", "Pink and Unhinged", "#FF80AB,#FF4081", "Stands on one leg. Kicks with the other.",
                hp(110, "attack_knockback", 5, "scale", 1.3), dress("flamingo", item("stick", enchanted("knockback", 4)), null, cloth(0xFF80AB, 0xFF80AB, 0xF50057))));
        out.add(mob("zombie", "grumpy_cat", "No.", "#A1887F,#EFEBE9", "No.",
                hp(100, "scale", 0.7), dress("grumpy_cat", null, null, cloth(0xEFEBE9, 0xEFEBE9, 0x6D4C41))));
        out.add(mob("stray", "ushanka_cat", "Comrade Whiskers", "#D50000,#FFD740", "Our mouse, comrade",
                hp(170), dress("ushanka_cat", item("bow", enchanted("power", 4)), item("potato"), cloth(0x5D4037, 0x5D4037, 0x212121))));
        out.add(mob("drowned", "axolotl_king", "Regal Regrowth", "#F8BBD0,#FFD740", "Lose an arm, grow an arm, hit you with both",
                hp(300, "scale", 1.2, "water_movement_efficiency", 1), effects("regeneration", 3), dress("axolotl_king", item("trident", enchanted("riptide", 3)), item("tropical_fish_bucket"), cloth(0xF8BBD0, 0xF8BBD0, 0xFFD740))));
        out.add(mob("stray", "walrus_king", "I Am the Walrus", "#8D6E63,#FFD740", "Goo goo g'joob, and also ow",
                hp(450, "movement_speed", 0.18, "scale", 1.8, "knockback_resistance", 1), dress("walrus_king", item("bow", enchanted("power", 5)), null, plate("golden", "tide", "lapis"))));
        out.add(mob("frog", "crazy_frog", "Ring Ding Ding", "#40C4FF,#E040FB", "It's in your head now. You're welcome.",
                "variant:\"minecraft:cold\"", hp(100, "scale", 2, "movement_speed", 1), effects("jump_boost", 3)));
    }

    private static void people(List<Mob> out) {
        out.add(mob("vindicator", "karen", "Get Me the Admin", "#FFD54F,#FF1744", "She knows her rights and your home coordinates",
                hp(250, "movement_speed", 0.45, "follow_range", 128), effects("strength", 0), dress("karen", item("iron_axe", enchanted("sharpness", 4)), null)));
        out.add(mob("skeleton", "nerd", "Erm, Actually", "#FFEB3B,#FF9100", "It's a stray, not a skeleton. No wait.",
                hp(80), dress("nerd", item("bow", enchanted("power", 2)), item("book"), cloth(0xFFFFFF, 0x6D4C41, 0x212121))));
        out.add(mob("zombie", "caveman", "Ooga of the Booga", "#8D6E63,#FFCC80", "Invented the wheel, then hit someone with it",
                hp(260, "movement_speed", 0.34, "attack_knockback", 2), dress("caveman", item("bone", enchanted("sharpness", 5)), null, null, dyed("leather_leggings", 0x8D6E63), null)));
        out.add(mob("zombie", "moai", "Bruh Moment", "#90A4AE,#546E7A", "Vine boom not included",
                hp(1024, "movement_speed", 0.12, "scale", 2.2, "knockback_resistance", 1), effects("resistance", 2), dress("moai", item("stone"), null, cloth(0x757575, 0x757575, 0x757575))));
        out.add(mob("husk", "null", "NullPointerException", "#FF1744,#212121", "at java.lang.You.die(You.java:404)",
                hp(404, "movement_speed", 0.4), effects("invisibility", 0), gear("head", head("null"))));
        out.add(mob("silverfish", "bug_report", "It's a Feature", "#FF1744,#FFFFFF", "Reported in 2012. Still open.",
                hp(200, "scale", 3, "movement_speed", 0.4, "attack_damage", 6), riders(rider("zombie", "IsBaby:1b", hp(60), dress("bug_report", item("writable_book"), null, cloth(0xFFFFFF, 0x1565C0, 0x212121))))));
        out.add(mob("skeleton", "sans", "Bad Time", "#FFFFFF,#40C4FF", "It's a beautiful day outside. For him.",
                hp(1, "movement_speed", 0.6), effects("glowing", 0), dress("sans", item("bow", enchanted("power", 5)), item("bone"), cloth(0x1E88E5, 0x212121, 0xF8BBD0))));
        out.add(mob("drowned", "starfish", "No, This Is Him", "#FF8A80,#76FF03", "The inner machinations of his mind are an enigma",
                hp(250, "movement_speed", 0.22, "scale", 1.3, "water_movement_efficiency", 1), dress("starfish", item("mace"), null, null, dyed("leather_leggings", 0x76FF03), null)));
        out.add(mob("drowned", "handsome_squid", "Ow. My Face.", "#80CBC4,#CE93D8", "Too handsome to miss, too handsome to hit",
                hp(200, "movement_speed", 0.33), effects("glowing", 0), dress("handsome_squid", item("trident"), item("poppy"), cloth(0xA1887F, 0x80CBC4, 0x80CBC4))));
        out.add(mob("evoker", "teacher", "Pop Quiz", "#1E88E5,#FFFFFF", "The bell doesn't dismiss you. She does.",
                hp(170), dress("teacher", item("book"), null)));
        out.add(mob("zombie", "baby", "Terrible Twos", "#81D4FA,#F8BBD0", "He's huge, he's tired and he wants the red cup",
                "IsBaby:1b", hp(300, "scale", 3.5, "movement_speed", 0.3, "attack_damage", 15, "step_height", 2), dress("baby", item("red_dye"), null, cloth(0x81D4FA, 0xFFFFFF, 0x81D4FA))));
        out.add(mob("pillager", "tiki", "Tiki Tax", "#FF9100,#00E676", "You left the bar without paying",
                hp(150, "movement_speed", 0.4), dress("tiki", item("crossbow", enchanted("multishot", 1, "quick_charge", 3)), null)));
    }
}
