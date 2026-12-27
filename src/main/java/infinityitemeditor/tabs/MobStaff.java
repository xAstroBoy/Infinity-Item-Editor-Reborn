package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * The people who run or made TotalFreedom, as mobs in the Custom Mobs tab, with the skin they wear now as the head.
 * Friendly in-jokes from the server only.
 */
final class MobStaff {
    private MobStaff() {
    }

    private static final String TF = "TotalFreedom staff";

    static void add(List<Mob> out) {
        founders(out);
        team(out);
        machines(out);
    }

    private static Mob staff(String entity, String player, String name, String colors, String lore, String... nbt) {
        return mob(entity, "@" + player, name, colors, lore, nbt).note(TF);
    }

    private static String look(String player, String mainhand, String offhand, String... suit) {
        return dress("@" + player, mainhand, offhand, suit);
    }

    private static void founders(List<Mob> out) {
        out.add(staff("wither_skeleton", "markbyron", "markbyron, the Owner.", "#FFD740,#D50000,#FFD740", "Fresh out of a fighting game. FINISH THEM. With paperwork.",
                hp(1024, "scale", 1.4, "attack_damage", 30, "knockback_resistance", 1), effects("fire_resistance", 0),
                look("markbyron", item("netherite_sword", enchanted("sharpness", 5, "fire_aspect", 2)), lives(3, "gold_block", true), plate("netherite", "silence", "gold"))));
        out.add(staff("husk", "Madgeek1450", "Madgeek1450's Boot", "#FF6D00,#FFEB3B", "Co-Founder and master-ass-kicker. This is the kicking part.",
                hp(500, "attack_knockback", 5, "movement_speed", 0.4), effects("jump_boost", 3),
                look("Madgeek1450", item("golden_boots", enchanted("knockback", 5)), item("jukebox"), cloth(0x212121, 0x1565C0, 0xFF6D00))));
        out.add(mob("pillager", "@Madgeek1450", "MP44, by Madgeek1450", "#A1887F,#CFD8DC", "Type /mp44 sig to start. Hide to stop.",
                hp(300, "movement_speed", 0.4), dress("@Madgeek1450", item("crossbow", enchanted("multishot", 1, "piercing", 4)), item("gunpowder"))).note(TF));
        out.add(staff("zombie", "Prozza", "Prozza, the Lead Developer!", "#40C4FF,#7C4DFF", "Has a cage block made of this very face",
                hp(500), look("Prozza", item("diamond_pickaxe", enchanted("sharpness", 5)), item("iron_bars"), cloth(0x212121, 0x37474F, 0x111111))));
        out.add(staff("zombie", "Wild1145", "A Wild1145 Appeared!", "#76FF03,#FFFFFF", "You used Grief. It's not very effective.",
                hp(400, "movement_speed", 0.42), look("Wild1145", item("grass_block"), item("snowball"), cloth(0x43A047, 0x5D4037, 0x3E2723))));
        out.add(staff("stray", "WickedGamingUK", "WickedGamingUK, Wicked Polite", "#D50000,#FFFFFF,#1E88E5", "Terribly sorry about the arrow",
                hp(300), look("WickedGamingUK", item("bow", enchanted("punch", 2)), item("flower_pot"), cloth(0xD50000, 0xFFFFFF, 0x1565C0))));
        out.add(staff("husk", "aggelosQQ", "aggelosQQ", "#80DEEA,#FFFFFF", "The QQ is for the tears. Yours.",
                hp(300), effects("slow_falling", 0), look("aggelosQQ", item("ghast_tear", enchanted("sharpness", 5)), item("water_bucket"), cloth(0xFFFFFF, 0x80DEEA, 0xFFFFFF))));
        out.add(staff("husk", "ERR_666", "ERR_666", "#FF1744,#212121", "Error 666: have you tried exorcising it and trying again?",
                "HasVisualFire:1b", hp(666), effects("fire_resistance", 0), look("ERR_666", item("redstone_torch", enchanted("fire_aspect", 2)), item("comparator"), cloth(0xB71C1C, 0x212121, 0x000000))));
        out.add(staff("skeleton", "rptt", "rptt", "#B0BEC5,#FFFFFF", "Vwls wr rmvd n th lst pdt",
                hp(250), look("rptt", item("bow", enchanted("power", 4)), item("paper"), cloth(0x607D8B, 0x455A64, 0x263238))));
    }

    private static void team(List<Mob> out) {
        out.add(staff("rabbit", "videogamesm12", "videogamesm12 (is a bunny)", "#F8BBD0,#CE93D8,#FFFFFF", "A sign at spawn said so. Signs don't lie.",
                "RabbitType:1", hp(212, "scale", 2, "movement_speed", 0.45), effects("jump_boost", 2)));
        out.add(staff("zombie", "videogamesm12", "videogamesm12: Never Say That Again", "#7C4DFF,#40C4FF", "Smites first. The reason is in the logs.",
                hp(500, "movement_speed", 0.4), effects("jump_boost", 3), look("videogamesm12", item("trident", enchanted("channeling", 1, "sharpness", 5)), item("carrot"), cloth(0xCE93D8, 0x7E57C2, 0xFFFFFF))));
        out.add(staff("wither_skeleton", "shdwo", "shdwo, Tea Enthusiast", "#424242,#A1887F,#E0E0E0", "Earl Grey, extra dark. The kettle has console access.",
                hp(600), look("shdwo", item("netherite_shovel", enchanted("sharpness", 5)), item("honey_bottle"), cloth(0x212121, 0x212121, 0x000000))));
        out.add(staff("pillager", "RedEastWood", "The Good, the Bad and the RedEastWood", "#D50000,#D7A86E", "Quadruple-checked it. Still banned.",
                hp(400, "movement_speed", 0.4), look("RedEastWood", item("crossbow", enchanted("piercing", 4)), item("oak_log"))));
        out.add(staff("zombie", "SupItsDillon", "Sup, It's Dillon", "#00E5FF,#FFFFFF", "The chat bot called Dillon a spoon. This is the spoon.",
                hp(400, "attack_knockback", 3), look("SupItsDillon", item("iron_shovel", enchanted("knockback", 4)), item("mushroom_stew"), cloth(0x00ACC1, 0x37474F, 0xFFFFFF))));
        out.add(staff("zombie", "Charamander22", "Charamander22, All In", "#FF6D00,#FFEB3B", "/coinflip heads 100. It was tails. /coinflip heads 200.",
                "HasVisualFire:1b", hp(422, "movement_speed", 0.38), effects("fire_resistance", 0), look("Charamander22", item("gold_nugget", enchanted("fire_aspect", 2, "sharpness", 4)), item("gold_ingot"), cloth(0xFF6D00, 0xFF9100, 0xFFEB3B))));
        out.add(staff("stray", "suparspace", "Supar Space Program", "#7C4DFF,#FFFFFF,#1A237E", "Reached orbit. Lagged back to spawn.",
                hp(300, "gravity", 0.02, "safe_fall_distance", 500), effects("slow_falling", 0), look("suparspace", item("bow", enchanted("punch", 2)), item("firework_rocket"), cloth(0xF5F5F5, 0xF5F5F5, 0x7C4DFF))));
        out.add(staff("husk", "HOLYDEKAR", "HOLYDEKAR's Patience", "#FFD740,#FFFFFF", "Still here, he said. It has 400 health and it's shrinking.",
                hp(400), effects("glowing", 0), look("HOLYDEKAR", item("golden_axe", enchanted("sharpness", 5)), item("bell"), cloth(0xFFFFFF, 0xFFD740, 0xFFFFFF))));
        out.add(staff("zombie", "ItsMinted08_", "Freshly Minted", "#69F0AE,#FFFFFF", "Cool breath, cold bans. Anyone tryna PvP?",
                hp(350, "movement_speed", 0.4), look("ItsMinted08_", item("diamond_sword", enchanted("sharpness", 5)), item("splash_potion"), plate("diamond", "flow", "emerald"))));
        out.add(staff("skeleton", "DawnSans", "Crack of DawnSans", "#FFB74D,#F48FB1,#80D8FF", "Going back to the study. Any minute now. After this ban.",
                hp(300), effects("glowing", 0), look("DawnSans", item("bow", enchanted("power", 5, "flame", 1)), item("book"), cloth(0x1E88E5, 0x212121, 0xF8BBD0))));
        out.add(staff("husk", "TheMinecraft", "TheMinecraft (the Whole Thing)", "#66BB6A,#8D6E63", "You bought it. You may as well fight it.",
                hp(500), look("TheMinecraft", item("diamond_pickaxe", enchanted("sharpness", 5)), item("crafting_table"), cloth(0x66BB6A, 0x8D6E63, 0x5D4037))));
        out.add(staff("evoker", "v_Aurora_v", "v_Aurora_v's Long Arm", "#69F0AE,#40C4FF,#E040FB", "Set the reach to 453245029345809324850. The hand is still travelling.",
                hp(300), effects("glowing", 0), look("v_Aurora_v", null, null)));
        out.add(staff("wolf", "J_Dawg_1", "J_Dawg, the Actual Dawg", "#8D6E63,#FFE082", "Just doesn't wanna do it rn",
                "variant:\"minecraft:chestnut\"", hp(200, "scale", 1.6, "attack_damage", 12, "movement_speed", 0.35)));
        out.add(staff("zombie", "speednt", "speednt, Limit Not Found", "#FF1744,#FFEA00", "Vanish is coming!!!!!! So is he. Faster.",
                hp(250, "movement_speed", 0.7, "step_height", 2), look("speednt", item("clock", enchanted("knockback", 2)), item("sugar"), cloth(0xFF1744, 0x212121, 0xFFEA00))));
        out.add(staff("axolotl", "AlotlDust", "AlotlDust", "#F8BBD0,#FFFFFF", "haiiiii :3",
                "Variant:0", hp(100, "scale", 1.8), effects("glowing", 0)));
        out.add(staff("husk", "AlotlDust", "Evil AlotlDust", "#D50000,#F8BBD0", "There's no evil me XD",
                hp(300, "movement_speed", 0.38), look("AlotlDust", item("netherite_sword", enchanted("sharpness", 5)), item("tropical_fish_bucket"), cloth(0x212121, 0xD50000, 0x212121))));
        out.add(staff("skeleton", "gamingto12", "Gaming to 12", "#40C4FF,#212121", "Bedtime was at 12. It didn't say which 12.",
                hp(212), look("gamingto12", item("bow", enchanted("power", 4)), item("clock"), cloth(0x212121, 0x37474F, 0x40C4FF))));
        out.add(staff("vindicator", "_PHR", "_PHR: Do It and Get Doomed", "#FF1744,#7C4DFF", "Leave it to the seniors. The senior has an axe.",
                hp(400, "movement_speed", 0.42), look("_PHR", item("netherite_axe", enchanted("sharpness", 5)), item("name_tag"))));
        out.add(staff("zombie", "000x8007045D", "000x8007045D", "#2979FF,#FFFFFF", "This mob could not be spawned because of an I/O device error",
                hp(404, "movement_speed", 0.25), look("000x8007045D", item("music_disc_13", enchanted("sharpness", 5)), item("redstone"), cloth(0x1565C0, 0x1565C0, 0xBDBDBD))));
        out.add(staff("zombie", "xAstroBoy1", "xAstroBoy1, Now With a GUI", "#FF80AB,#7C4DFF,#40C4FF", "Read your sign chat. Added a button for it.",
                hp(500, "gravity", 0.03, "safe_fall_distance", 300, "movement_speed", 0.4), look("xAstroBoy1", item("debug_stick", enchanted("knockback", 3)), item("spyglass"), plate("iron", "flow", "amethyst"))));
    }

    /** The plugin has a personality too. */
    private static void machines(List<Mob> out) {
        out.add(mob("copper_golem", "robot", "Total Freedom Bot", "#FFFFFF,#2979FF", "Tells Discord what you just did, live",
                hp(100, "scale", 1.4), gear("head", head("robot"))).note(TF));
        out.add(mob("vindicator", "detective", "Item Validator", "#FF1744,#FFFFFF", "A cursed item was removed. It was your lunch.",
                hp(300, "movement_speed", 0.45), dress("detective", item("shears", enchanted("sharpness", 5)), item("spyglass"))).note(TF));
        out.add(mob("zombie", "tnt", "Landmine Location: Unknown", "#FF1744,#FFEB3B", "Someone typed /landmine and forgot where",
                hp(150, "attack_knockback", 5), effects("jump_boost", 3), dress("tnt", item("stone_pressure_plate", enchanted("knockback", 5)), item("tnt"), cloth(0xD50000, 0xFFFFFF, 0xD50000))).note(TF));
        out.add(mob("creeper", null, "/doom, Rehearsal", "#D50000,#FF6D00,#212121", "Lightning, fire, ban. He's still working on the ban.",
                "powered:1b,ExplosionRadius:2b,Fuse:20s", hp(60, "scale", 1.3, "movement_speed", 0.33)).note(TF));
    }
}
