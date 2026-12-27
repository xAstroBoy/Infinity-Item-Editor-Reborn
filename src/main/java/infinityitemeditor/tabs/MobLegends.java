package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** The strongest mobs in the Custom Mobs tab, and casters that throw wind, fire and skulls. */
final class MobLegends {
    private MobLegends() {
    }

    static void add(List<Mob> out) {
        overpowered(out);
        casters(out);
    }

    /** A mob with everything at the top: 1024 health, as much absorption, full armor, fast healing. */
    private static Mob op(String entity, String head, String name, String colors, String lore, int damage, double speed, double scale, String... nbt) {
        List<String> all = new ArrayList<>(List.of("AbsorptionAmount:1024.0f",
                hp(1024, "max_absorption", 1024, "armor", 30, "armor_toughness", 20, "attack_damage", damage, "movement_speed", speed, "scale", scale,
                        "knockback_resistance", 1, "explosion_knockback_resistance", 1, "follow_range", 128, "step_height", 1 + scale, "safe_fall_distance", 1024, "burning_time", 0),
                effects("regeneration", 4, "resistance", 1, "fire_resistance", 0)));
        all.addAll(List.of(nbt));
        return mob(entity, head, name, colors, lore, all.toArray(String[]::new)).note("Super OP: 2048 health, heals itself, hits for " + damage + " or more");
    }

    private static void overpowered(List<Mob> out) {
        out.add(op("husk", "cthulhu", "Cthulhu After Coffee", "#1DE9B6,#FFFFFF,#00E676", "Triple espresso. He remembers the iron golems.", 80, 0.48, 3.5,
                dress("cthulhu", item("trident", enchanted("impaling", 5, "sharpness", 5)), lives(3, "heart_of_the_sea", true), plate("netherite", "tide", "emerald"))));
        out.add(op("wither_skeleton", "reaper", "Death, But Punctual", "#FFFFFF,#616161,#D50000", "Your appointment is now", 100, 0.42, 1.6,
                dress("reaper", item("netherite_hoe", enchanted("sharpness", 5)), lives(3, "soul_lantern", true), cloth(0x0A0A0A, 0x0A0A0A, 0x0A0A0A))));
        out.add(op("zombie", "steve", "Main Character Syndrome", "#00E5FF,#FFD740", "The plot won't let him die. Not the first three times.", 70, 0.45, 1,
                dress("steve", item("netherite_sword", enchanted("sharpness", 5, "fire_aspect", 2)), lives(3, "golden_apple", true), plate("netherite", "silence", "diamond"))));
        out.add(op("vindicator", "hulk", "Anger Issues, Season Two", "#76FF03,#D500F9", "Therapy didn't work. The therapist flew.", 90, 0.5, 2.4,
                dress("hulk", item("iron_block", enchanted("knockback", 4)), lives(2, "purple_dye", false))));
        out.add(op("piglin_brute", "minotaur", "Prime Rib", "#FF7043,#D50000", "Dry-aged for nine hundred years", 90, 0.5, 2,
                "IsImmuneToZombification:1b", dress("minotaur", item("netherite_axe", enchanted("sharpness", 5, "fire_aspect", 2)), lives(2, "cooked_beef", false), plate("netherite", "snout", "gold"))));
        out.add(op("pillager", "terminator", "Minigun Kelly", "#FF1744,#B0BEC5", "Bringing back rock, one bolt at a time", 20, 0.4, 1.2,
                dress("terminator", item("crossbow", enchanted("multishot", 1, "power", 20)), lives(2, "firework_star", false))));
        out.add(op("skeleton", "nerd", "Aimbot Andy", "#76FF03,#00E5FF", "It's called skill. And a config file.", 30, 0.4, 1,
                dress("nerd", item("bow", enchanted("power", 30, "punch", 2, "flame", 1)), lives(3, "ender_eye", true), plate("diamond", "bolt", "redstone"))));
        out.add(op("evoker", "wizard", "Dungeon Master", "#7C4DFF,#FFD740", "Rolled a natural 20. Again. With the same die.", 20, 0.6, 1.4,
                dress("wizard", item("book"), lives(3, "amethyst_shard", false))));
        out.add(op("illusioner", "jester", "Which One Is It", "#FF4081,#40C4FF,#FFEA00", "There are five of him. All of them are smug.", 20, 0.6, 1,
                dress("jester", item("bow", enchanted("power", 20)), lives(3, "glass_pane", false))));
        out.add(op("blaze", null, "Burnout", "#FF6D00,#FFEB3B,#D50000", "Works 24/7 and hates it. Now it's your problem.", 60, 0.4, 2.2));
        out.add(op("spider", null, "Arachno-Phoebe", "#7B1FA2,#212121", "Smelly cat was a warning", 70, 0.55, 3));
        out.add(op("hoglin", null, "Ham Solo", "#FFB300,#6D4C41", "Shot first. With his face.", 90, 0.5, 2, "IsImmuneToZombification:1b"));
        out.add(op("rabbit", null, "Hare Force One", "#FFFFFF,#2979FF,#D50000", "Has the nuclear carrots", 100, 0.7, 1.5, "RabbitType:99"));
        out.add(op("vex", null, "Paper Cut", "#FFFFFF,#FF1744", "Tiny. Goes through walls. Ruins your whole day.", 60, 0.7, 0.6,
                gear("mainhand", item("paper", enchanted("sharpness", 5)))));
        out.add(op("breeze", null, "Category Six", "#B3E5FC,#5C6BC0", "The scale only goes to five. He asked for an extra number.", 60, 0.7, 2.2));
        out.add(op("zombie", "baby", "Toddler of Doom", "#81D4FA,#FF1744", "Missed his nap. Everyone will pay.", 70, 0.42, 1,
                "IsBaby:1b", dress("baby", item("golden_shovel", enchanted("knockback", 3)), lives(3, "cookie", true), cloth(0x81D4FA, 0xFFFFFF, 0x81D4FA))));
        out.add(op("polar_bear", null, "Polar Opposite of Nice", "#FFFFFF,#4FC3F7", "If it's white, good night", 90, 0.45, 2));
        out.add(op("endermite", null, "Tiny Problem", "#E040FB,#FFFFFF", "So small you'll laugh. Once.", 80, 0.6, 0.4));
        out.add(op("warden", null, "Do Not Disturb", "#004D40,#1DE9B6", "You sneezed three chunks away. He's coming.", 120, 0.5, 1.6));
        out.add(op("wither", null, "Three Heads Are Better", "#212121,#7C4DFF,#FFFFFF", "They finally agreed on something: you", 60, 0.7, 1.3));
        out.add(op("iron_golem", null, "Rust in Pieces", "#FF7043,#CFD8DC", "On your side. Everyone else should be worried.", 150, 0.45, 1.8, "PlayerCreated:1b"));
        out.add(op("ravager", "viking", "Triple Threat", "#FF1744,#FFD740,#7C4DFF", "Bites, shoots and casts, all at once", 90, 0.5, 1.6,
                tower(List.of(
                        rider("pillager", hp(500, "armor", 20), dress("bandit", item("crossbow", enchanted("multishot", 1, "power", 15)), null)),
                        rider("evoker", hp(500, "armor", 20), dress("dark_wizard", null, null))))));
    }

    /** A wizard who flies on something invisible that does the casting. */
    private static Mob caster(String entity, String head, String name, String colors, String lore, String description, String look, String... mount) {
        return costume(entity, head, name, colors, lore, description, look, mount).note("The robe can't be hurt. Aim at the feet.");
    }

    private static void casters(List<Mob> out) {
        // All in the off hand: it's light and quick because of what the item adds, and the stack is its lives.
        out.add(mob("zombie", "wizard", "Gale Force Gary", "#B3E5FC,#5C6BC0,#FFFFFF", "One slap and you're in the next chunk. Three breeze rods, three comebacks.",
                hp(240, "movement_speed", 0.25, "attack_knockback", 5, "attack_damage", 8, "follow_range", 64, "safe_fall_distance", 200),
                dress("wizard", item("mace", enchanted("knockback", 5, "wind_burst", 2)),
                        lives(3, "breeze_rod", true, modifiers("offhand", "movement_speed", 0.12, "gravity", -0.06, "jump_strength", 0.3)),
                        plate("chainmail", "flow", "quartz"))).note("Floats down, hits you far and comes back three times"));
        out.add(caster("breeze", "wizard", "Gust of Honor", "#E1F5FE,#7986CB", "Throws real wind charges and never lands on his invitation", "Blow dry included",
                dress("wizard", item("breeze_rod", GLINT), item("wind_charge"), cloth(0xB3E5FC, 0x5C6BC0, 0xFFFFFF)), hp(240, "scale", 0.6, "movement_speed", 0.75, "follow_range", 48)));
        out.add(caster("blaze", "fire_demon", "Pyro Technician", "#FF6D00,#FFEB3B", "Certified in fire. Not in fire safety.", "Has a permit somewhere",
                dress("fire_demon", item("blaze_rod", GLINT), item("fire_charge"), cloth(0xD50000, 0xFF6D00, 0x212121)), hp(240, "scale", 0.5, "movement_speed", 0.35, "follow_range", 48)));
        out.add(caster("wither", "necromancer", "Skull and Void Warranty", "#7C4DFF,#212121,#76FF03", "Throws skulls. Keeps the receipts.", "No refunds after death",
                dress("necromancer", item("wither_skeleton_skull"), item("book", GLINT), cloth(0x1A0033, 0x1A0033, 0x111111)), hp(400, "scale", 0.3, "movement_speed", 0.6, "follow_range", 40)));
        out.add(caster("llama", "genie", "Spit Take", "#CE93D8,#40C4FF", "His only spell is spit. Hit him and he'll cast it.", "Bachelor of Spitting",
                dress("genie", item("water_bucket"), null, cloth(0x7C4DFF, 0x40C4FF, 0xFFD740)), "Strength:5", hp(150, "scale", 0.4, "movement_speed", 0.3)));
    }
}
