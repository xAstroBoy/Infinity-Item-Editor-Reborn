package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static infinityitemeditor.tabs.MobKit.*;

/** Invisible mobs of which only a head or some gear shows, and bosses that take an army, in the Custom Mobs tab. */
final class MobBosses {
    private MobBosses() {
    }

    private static final String UNSEEN = effects("invisibility", 0, "fire_resistance", 0);
    private static final Set<String> UNDEAD = Set.of("zombie", "husk", "drowned", "skeleton", "stray", "bogged", "wither_skeleton", "wither", "zoglin");

    // Only the head shows

    private static Mob unseen(String entity, String head, String name, String colors, String lore, String... nbt) {
        List<String> all = new ArrayList<>(List.of(nbt));
        all.add(UNSEEN);
        return mob(entity, head, name, colors, lore, all.toArray(String[]::new)).note("Invisible, so the game hides its name too");
    }

    static void skulls(List<Mob> out) {
        out.add(unseen("wither_skeleton", "flaming_skull", "Skull Issue", "#FF6D00,#FFEA00", "The rest of him was optional",
                hp(300), gear("head", head("flaming_skull"))));
        out.add(unseen("skeleton", "skeleton_king", "Heads Will Roll", "#ECEFF1,#FFD740", "A king's skull and a bow that hangs in the air",
                hp(250), gear("head", head("skeleton_king"), "mainhand", item("bow", enchanted("power", 8, "flame", 1)))));
        out.add(unseen("zombie", "pumpkin_king", "Headless, but the Other Way Around", "#FF6D00,#212121", "He lost everything except the pumpkin",
                hp(250), gear("head", head("pumpkin_king"), "mainhand", item("iron_axe", enchanted("sharpness", 5)))));
        out.add(unseen("husk", "eyeball", "I've Got My Eye on You", "#FFFFFF,#D50000", "Just the one. It doesn't blink.",
                hp(200, "scale", 2, "follow_range", 128), gear("head", head("eyeball"))));
        out.add(unseen("zombie", "brain", "Lost in Thought", "#F48FB1,#CE93D8", "All brain. No body. No plan.",
                hp(200, "movement_speed", 0.45), gear("head", head("brain"))));
        out.add(unseen("husk", "moon", "Moonfall", "#ECEFF1,#5C6BC0", "It's four times too close",
                hp(500, "scale", 4, "attack_damage", 25), gear("head", head("moon"))));
        out.add(unseen("zombie", "baby", "It Followed You Home", "#FFFFFF,#D50000", "A baby's head at knee height, running at you",
                "IsBaby:1b,Silent:1b", hp(200, "movement_speed", 0.4), gear("head", head("baby"))));
        out.add(unseen("vindicator", "ghostface", "The Call Is From Inside the House", "#FFFFFF,#212121", "A mask and a knife. You won't hear either.",
                "Silent:1b", hp(250, "movement_speed", 0.5), gear("head", head("ghostface"), "mainhand", item("iron_sword", enchanted("sharpness", 8)))));
        out.add(unseen("evoker", "beholder", "Beauty Is in the Eye of Him", "#7C4DFF,#76FF03", "Floats, stares, and grows teeth out of your floor",
                hp(300), gear("head", head("beholder"))));
        out.add(unseen("skeleton", "ghost", "Boo-merang", "#E1F5FE,#FFFFFF", "You hit it, it drifts away, it comes back",
                hp(200, "gravity", 0.02, "safe_fall_distance", 500), gear("head", head("ghost"), "mainhand", item("bow", enchanted("punch", 2)))));
        out.add(unseen("zombie", null, "The Sword Is Winning", "#40C4FF,#FFFFFF", "A sword. Fighting you. By itself.",
                hp(300, "movement_speed", 0.45), gear("mainhand", item("netherite_sword", enchanted("sharpness", 5)))));
        out.add(unseen("wither_skeleton", null, "Nobody's Home", "#90A4AE,#212121", "A full suit of armor. You checked. It's empty.",
                hp(500, "scale", 1.3), gear("head", item("netherite_helmet", trim("silence", "amethyst")), "chest", item("netherite_chestplate", trim("silence", "amethyst")),
                        "legs", item("netherite_leggings", trim("silence", "amethyst")), "feet", item("netherite_boots", trim("silence", "amethyst")),
                        "mainhand", item("netherite_axe", enchanted("sharpness", 5)))));
        out.add(unseen("husk", null, "Footsteps", "#8D6E63,#FFFFFF", "Two boots, walking. Then running.",
                "Silent:1b", hp(200, "movement_speed", 0.5), gear("feet", dyed("leather_boots", 0xD50000))));
        out.add(unseen("skeleton", null, "Nothing to See Here", "#424242,#212121", "Nothing at all. It has a bow, and nothing to show for it.",
                "Silent:1b", hp(100, "scale", 0.6), gear("mainhand", item("bow", enchanted("power", 5)))));
    }

    // Bosses

    /** Armor that hurts whoever hits it. */
    static String[] spikes(String material, String pattern, String trim) {
        String[] out = new String[3];
        String[] parts = {"chestplate", "leggings", "boots"};
        for (int i = 0; i < 3; i++) out[i] = item(material + "_" + parts[i], trim(pattern, trim), enchanted("protection", 4, "thorns", 3));
        return out;
    }

    /** Each of the items in the off hand is a life; the modifiers last until they're used up. */
    private static String souls(String entity, int lives, String item, boolean blink, String... more) {
        List<String> all = new ArrayList<>(List.of(secondLife(UNDEAD.contains(entity), true, blink), GLINT));
        all.addAll(List.of(more));
        return items(lives, item, all.toArray(String[]::new));
    }

    /** What makes a boss last: 3072 health with the absorption and 1024 in every life after, 60% off all damage on top of the armor, and quick healing. */
    private static Mob boss(String entity, String head, String name, String colors, String lore, int lives, int damage, double speed, double scale, boolean unseen, String... nbt) {
        List<String> all = new ArrayList<>(List.of("AbsorptionAmount:2048.0f",
                hp(1024, "max_absorption", 2048, "armor", 30, "armor_toughness", 20, "attack_damage", damage, "movement_speed", speed, "scale", scale, "attack_knockback", 2,
                        "knockback_resistance", 1, "explosion_knockback_resistance", 1, "follow_range", 128, "step_height", 1 + scale, "safe_fall_distance", 1024, "burning_time", 0),
                unseen ? effects("regeneration", 4, "resistance", 2, "fire_resistance", 0, "invisibility", 0) : effects("regeneration", 4, "resistance", 2, "fire_resistance", 0)));
        all.addAll(List.of(nbt));
        return mob(entity, head, name, colors, lore, all.toArray(String[]::new))
                .note("Boss: 3072 health, then " + lives + " more lives of 1024, and it heals fast");
    }

    static void bosses(List<Mob> out) {
        out.add(boss("wither_skeleton", "flaming_skull", "Skullduggery, the Bodiless", "#FF3D00,#FFEA00,#FFFFFF", "Only a burning skull and a sword. Every death puts him behind you.", 20, 60, 0.5, 2, true,
                "HasVisualFire:1b", gear("head", head("flaming_skull"), "mainhand", item("netherite_sword", enchanted("sharpness", 5, "fire_aspect", 2)),
                        "offhand", souls("wither_skeleton", 20, "bone", true))));
        out.add(boss("husk", "cthulhu", "Cthulhu, Final Notice", "#00E676,#004D40,#1DE9B6", "Man-sized until his lives run out. Then he stands up.", 16, 90, 0.55, 4, false,
                dress("cthulhu", item("trident", enchanted("impaling", 5, "sharpness", 5)),
                        souls("husk", 16, "prismarine_shard", false, modifiers("offhand", "scale", -2.8, "movement_speed", -0.12)), spikes("netherite", "tide", "emerald"))));
        out.add(boss("zombie", "herobrine", "Removed Herobrine", "#FFFFFF,#00B0FF", "Removed him 64 times. Changelog says he's fine.", 64, 50, 0.5, 1, false,
                dress("herobrine", item("diamond_pickaxe", enchanted("sharpness", 5, "fire_aspect", 2)), souls("zombie", 64, "redstone_torch", true), cloth(0x00A8A8, 0x3F3FBF, 0x555555))));
        out.add(boss("wither_skeleton", "reaper", "The Reaper's Manager", "#B0BEC5,#212121,#D50000", "The last one missed his quota", 24, 100, 0.48, 2.2, false,
                dress("reaper", item("netherite_hoe", enchanted("sharpness", 5, "looting", 3)), souls("wither_skeleton", 24, "soul_lantern", true), spikes("netherite", "silence", "quartz"))));
        out.add(boss("wither_skeleton", "demon", "Hangry, Devourer of Health Bars", "#FF1744,#FF6D00,#212121", "You're not you when he's hungry. You're lunch.", 32, 2048, 0.5, 2, false,
                dress("demon", item("netherite_sword", MobTyrants.STARVE, GLINT, enchanted("sharpness", 5, "fire_aspect", 2)), souls("wither_skeleton", 32, "rotten_flesh", true),
                        spikes("netherite", "rib", "redstone")))
                .note("Boss: 3072 health, then 32 more lives of 1024, and it heals fast. One hit from its starve sword kills through any armor."));
        out.add(boss("skeleton", "eyeball", "Eye in the Sky", "#FF1744,#FFFFFF", "A giant eye with a bow. Knock it up and it stays up, still shooting.", 16, 20, 0.4, 3, true,
                gear("head", head("eyeball"), "mainhand", item("bow", enchanted("power", 30, "punch", 2, "flame", 1)),
                        "offhand", souls("skeleton", 16, "ender_eye", true, modifiers("offhand", "gravity", -0.07)))));
        out.add(boss("vindicator", "thanos", "Perfectly Unbalanced", "#7C4DFF,#FFD740", "Six stones, six more tries at half of everyone", 6, 120, 0.55, 2.2, false,
                dress("thanos", item("mace", enchanted("density", 5, "sharpness", 5)), souls("vindicator", 6, "amethyst_shard", false), spikes("golden", "spire", "amethyst"))));
        out.add(boss("zombie", "baby", "Baby's First Extinction", "#81D4FA,#F8BBD0,#FF1744", "Small, fast, invincible until nap time. There is no nap time.", 32, 70, 0.45, 1, false,
                "IsBaby:1b", dress("baby", item("bone", enchanted("knockback", 4, "sharpness", 5)), souls("zombie", 32, "cookie", true), spikes("diamond", "wild", "redstone"))));
        out.add(boss("evoker", "dark_wizard", "The Tenure Wizard", "#7C4DFF,#212121,#76FF03", "Can't be fired. He's been killed twelve times and still teaches.", 12, 30, 0.6, 1.5, false,
                dress("dark_wizard", item("enchanted_book"), souls("evoker", 12, "book", true), spikes("netherite", "eye", "amethyst"))));
        out.add(boss("pillager", "terminator", "He Said He'd Be Back", "#FF1744,#90A4AE", "Ten times, in fact", 10, 30, 0.45, 1.4, false,
                dress("terminator", item("crossbow", enchanted("multishot", 1, "power", 25)), souls("pillager", 10, "iron_ingot", false), spikes("iron", "bolt", "redstone"))));
        out.add(boss("wither", null, "Wither or Not You Like It", "#212121,#D50000,#FFFFFF", "The bar at the top fills up again. And again.", 16, 80, 0.8, 1.8, false,
                gear("offhand", souls("wither", 16, "nether_star", false))));
        out.add(boss("warden", null, "Deaf Metal", "#1DE9B6,#004D40,#FFFFFF", "Can't see you. Can't hear you. Finds you anyway.", 8, 150, 0.55, 2.4, false,
                gear("offhand", souls("warden", 8, "echo_shard", false))));
        out.add(boss("ravager", null, "Unstoppable Farce", "#FF6D00,#8D6E63", "Met the immovable object. Ate it.", 12, 120, 0.6, 2.8, false,
                gear("offhand", souls("ravager", 12, "hay_block", false))));
        out.add(boss("rabbit", null, "Bun Voyage", "#FFFFFF,#FF1744", "Regular rabbit size. Thirty lives. Good luck.", 30, 100, 0.8, 1, false,
                "RabbitType:99", gear("offhand", souls("rabbit", 30, "carrot", true))));
        out.add(boss("silverfish", null, "Patch Notes: Bug Not Fixed", "#CFD8DC,#76FF03", "The size of a boot, with sixty-four lives", 64, 60, 0.6, 1, false,
                gear("offhand", souls("silverfish", 64, "cobblestone", true))));
        out.add(boss("wither_skeleton", null, "The Armor Is the Boss", "#E040FB,#212121", "Nobody inside, nobody to reason with. It gets faster when its lives run out.", 24, 90, 0.6, 2.5, true,
                gear("head", item("netherite_helmet", trim("rib", "gold"), enchanted("protection", 4, "thorns", 3)), "chest", spikes("netherite", "rib", "gold")[0],
                        "legs", spikes("netherite", "rib", "gold")[1], "feet", spikes("netherite", "rib", "gold")[2],
                        "mainhand", item("netherite_axe", enchanted("sharpness", 5, "fire_aspect", 2)),
                        "offhand", souls("wither_skeleton", 24, "gold_ingot", false, modifiers("offhand", "movement_speed", -0.2)))));
        out.add(boss("husk", "null", "Task Manager Is Not Responding", "#FF1744,#FFFFFF,#2979FF", "End task? He ended it. The task was you.", 64, 80, 0.5, 1.6, true,
                gear("head", head("null"), "mainhand", item("barrier", enchanted("sharpness", 5, "knockback", 3)), "offhand", souls("husk", 64, "structure_void", true))));
    }
}
