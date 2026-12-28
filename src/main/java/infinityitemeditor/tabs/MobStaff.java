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
        moreTeam(out);
        machines(out);
    }

    private static Mob staff(String entity, String player, String name, String colors, String lore, String... nbt) {
        return mob(entity, "@" + player, name, colors, lore, nbt).note(TF);
    }

    private static String look(String player, String mainhand, String offhand, String... suit) {
        return dress("@" + player, mainhand, offhand, suit);
    }

    private static void founders(List<Mob> out) {
        out.add(staff("wither_skeleton", "markbyron", "markbyron, the Original Founder", "#FFD740,#D50000,#FFD740", "Founded TotalFreedom. Everything since then is technically markbyron's fault.",
                hp(1024, "scale", 1.4, "attack_damage", 30, "knockback_resistance", 1), effects("fire_resistance", 0),
                look("markbyron", item("netherite_sword", enchanted("sharpness", 5, "fire_aspect", 2)), lives(3, "gold_block", true), plate("netherite", "silence", "gold"))));
        out.add(staff("wither_skeleton", "hultschin", "hultschin, the Owner", "#FF5555,#FFD740,#FF5555", "Says there isn't really an owner. Exactly what an owner would say. Hits you in every version since Beta 1.8.",
                hp(1024, "scale", 1.4, "attack_damage", 30, "movement_speed", 0.38, "knockback_resistance", 1), effects("fire_resistance", 0),
                look("hultschin", item("netherite_sword", enchanted("sharpness", 5, "knockback", 2)), lives(3, "clock", true), plate("netherite", "silence", "redstone"))));
        out.add(staff("wither_skeleton", "TheMinecraft", "TheMinecraft, aka Windows, Legacy Owner", "#F25022,#7FBA00,#00A4EF,#FFB900", "Legacy, but still supported. Close all programs before fighting.",
                hp(1024, "scale", 1.4, "attack_damage", 30, "movement_speed", 0.38, "knockback_resistance", 1), effects("fire_resistance", 0),
                look("TheMinecraft", item("netherite_sword", enchanted("sharpness", 5, "knockback", 2)), lives(3, "light_blue_stained_glass_pane", true), plate("netherite", "silence", "diamond"))));
        out.add(staff("wither_skeleton", "Wild1145", "A Wild1145 Appeared! Legacy Owner & Dev", "#76FF03,#FFFFFF,#76FF03", "You used Grief. It's not very effective. Wild1145 used Hotfix!",
                hp(1024, "scale", 1.4, "attack_damage", 30, "movement_speed", 0.42, "knockback_resistance", 1), effects("fire_resistance", 0),
                look("Wild1145", item("netherite_pickaxe", enchanted("sharpness", 5, "knockback", 2)), lives(3, "command_block", true), plate("netherite", "silence", "emerald"))));
        out.add(staff("husk", "Madgeek1450", "Madgeek1450's Boot", "#FF6D00,#FFEB3B", "Co-Founder and master-ass-kicker. This is the kicking part.",
                hp(500, "attack_knockback", 5, "movement_speed", 0.4), effects("jump_boost", 3),
                look("Madgeek1450", item("golden_boots", enchanted("knockback", 5)), item("jukebox"), cloth(0x212121, 0x1565C0, 0xFF6D00))));
        out.add(mob("pillager", "@Madgeek1450", "MP44, by Madgeek1450", "#A1887F,#CFD8DC", "Type /mp44 sig to start. Hide to stop.",
                hp(300, "movement_speed", 0.4), dress("@Madgeek1450", item("crossbow", enchanted("multishot", 1, "piercing", 4)), item("gunpowder"))).note(TF));
        out.add(staff("zombie", "Prozza", "Prozza, TFM's Lead Developer!", "#40C4FF,#7C4DFF", "Coded the plugin that bans you. Has a cage block made of this very face.",
                hp(500), look("Prozza", item("diamond_pickaxe", enchanted("sharpness", 5)), item("iron_bars"), cloth(0x212121, 0x37474F, 0x111111))));
        out.add(staff("stray", "WickedGamingUK", "WickedGamingUK, Wicked Polite", "#D50000,#FFFFFF,#1E88E5", "Terribly sorry about the arrow",
                hp(300), look("WickedGamingUK", item("bow", enchanted("punch", 2)), item("flower_pot"), cloth(0xD50000, 0xFFFFFF, 0x1565C0))));
        out.add(staff("husk", "aggelosQQ", "aggelosQQ", "#80DEEA,#FFFFFF", "The QQ is for the tears. Yours.",
                hp(300), effects("slow_falling", 0), look("aggelosQQ", item("ghast_tear", enchanted("sharpness", 5)), item("water_bucket"), cloth(0xFFFFFF, 0x80DEEA, 0xFFFFFF))));
        out.add(staff("husk", "ERR_666", "ERR_666", "#FF1744,#212121", "Error 666: have you tried exorcising it and trying again?",
                "HasVisualFire:1b", hp(666), effects("fire_resistance", 0), look("ERR_666", item("redstone_torch", enchanted("fire_aspect", 2)), item("comparator"), cloth(0xB71C1C, 0x212121, 0x000000))));
        out.add(staff("skeleton", "rptt", "rptt", "#B0BEC5,#FFFFFF", "Vwls wr rmvd n th lst pdt",
                hp(250), look("rptt", item("bow", enchanted("power", 4)), item("paper"), cloth(0x607D8B, 0x455A64, 0x263238))));
        out.add(staff("zombie", "aokod", "A-OK'd by aokod", "#00E676,#FFFFFF", "Reviewed, approved, merged. Now it's chasing you.",
                hp(300), look("aokod", item("lime_dye", enchanted("sharpness", 5)), item("writable_book"), cloth(0x00E676, 0x37474F, 0x212121))));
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
        out.add(architect());
    }

    /**
     * The strongest of all: what makes the tyrants immune, and 99 lives on top for the starve damage that gets through that.
     * The debug stick hits as starving from 8 blocks away, which no armor or effect stops. Harming heals the undead, every tick.
     */
    private static Mob architect() {
        return staff("wither_skeleton", "xAstroBoy1", "xAstroBoy1, Architect of the Stars", "#FF80AB,#7C4DFF,#40C4FF", "You wished upon a star. It shipped the update five minutes later.",
                "AbsorptionAmount:2048.0f",
                hp(1024, "max_absorption", 2048, "armor", 30, "armor_toughness", 20, "attack_damage", 2048, "movement_speed", 0.6, "scale", 1.4, "gravity", 0.03,
                        "knockback_resistance", 1, "explosion_knockback_resistance", 1, "follow_range", 128, "step_height", 3, "fall_damage_multiplier", 0, "burning_time", 0,
                        "water_movement_efficiency", 1, "movement_efficiency", 1),
                effects("resistance", 127, "instant_damage", 7, "fire_resistance", 0, "glowing", 0),
                look("xAstroBoy1", item("debug_stick", MobTyrants.STARVE, "\"minecraft:attack_range\":{max_reach:8.0f}", enchanted("sharpness", 5, "fire_aspect", 2)),
                        items(MAX_LIVES, "nether_star", secondLife(true, true, true), STACK_99, GLINT), MobBosses.spikes("netherite", "flow", "amethyst")))
                .note(TF + ". One hit kills from 8 blocks away. Only starve damage hurts, and there are 99 extra lives after that. /mp clears it.");
    }

    /** Everyone else who shows up with a rank in the chat. */
    private static void moreTeam(List<Mob> out) {
        out.add(staff("drowned", "shroomp", "Shroomp Cocktail", "#FF7043,#FFAB91,#FFFFFF", "Many amazing features are on their way (idk)",
                hp(500, "movement_speed", 0.4), look("shroomp", item("trident", enchanted("sharpness", 5)), item("red_mushroom"), cloth(0xFF7043, 0xFFAB91, 0xFF7043))));
        out.add(staff("wither_skeleton", "ItsZekrom", "It's Zekrom!", "#212121,#29B6F6,#FFFFFF", "/doom is ready. Reason: bad codes. Jail >:(",
                hp(500, "scale", 1.2), effects("glowing", 0), look("ItsZekrom", item("trident", enchanted("channeling", 1, "sharpness", 5)), item("lightning_rod"), plate("netherite", "bolt", "diamond"))));
        out.add(staff("vindicator", "Schweemo", "Schweemo vs. the Trapdoor", "#5D4037,#D7A86E", "Whoever made dark oak trapdoors look like chocolate is fired",
                hp(400), look("Schweemo", item("dark_oak_trapdoor", enchanted("sharpness", 5)), item("cookie"))));
        out.add(staff("zombie", "carljohnson12", "carljohnson12's Sack of Coal", "#212121,#D50000,#FFFFFF", "Did Santa visit you? Carl did. A real coin flip is 51/49.",
                hp(351), look("carljohnson12", item("coal", enchanted("sharpness", 5, "knockback", 2)), item("bundle"), cloth(0xD50000, 0xFFFFFF, 0x212121))));
        out.add(staff("husk", "lv_", "lv_ (Level Pending)", "#FFFFFF,#BDBDBD,#7C4DFF", "Relearning TFM. Then fixing the guide. Then restarting the game.",
                hp(350), look("lv_", item("brick", enchanted("sharpness", 5)), item("writable_book"), cloth(0xEEEEEE, 0xBDBDBD, 0x7C4DFF))));
        out.add(staff("drowned", "ryunok1", "Ryunoki's Hot Tub", "#4DD0E1,#F48FB1", "Next door to the library. No splashing the books.",
                hp(300), effects("fire_resistance", 0), look("ryunok1", item("water_bucket", enchanted("knockback", 3)), item("book"), cloth(0x4DD0E1, 0xF48FB1, 0xFFFFFF))));
        out.add(staff("zombie", "HrOmance", "HrOmance at 3% Battery", "#FF80AB,#D50000", "14 - 3 = 134. Sent from a phone, so be nice.",
                hp(134, "movement_speed", 0.45), look("HrOmance", item("poppy", enchanted("sharpness", 5)), item("redstone"), cloth(0xFF80AB, 0xD50000, 0x212121))));
        out.add(staff("skeleton", "SansIsHere22Ua", "Sansa Claus", "#D50000,#FFFFFF,#D50000", "Took over the End portal. The casino is next.",
                hp(322), look("SansIsHere22Ua", item("bow", enchanted("power", 5, "punch", 2)), item("ender_eye"), cloth(0xD50000, 0xD50000, 0x212121))));
        out.add(staff("zombie", "D0minooz", "The D0minooz Effect", "#00FFFF,#FFFFFF,#13CFEB", "Gets .01 faster with every left-click. Has been clicking for a while.",
                hp(200, "movement_speed", 0.6, "step_height", 2), look("D0minooz", item("iron_sword", enchanted("sharpness", 4)), item("feather"), cloth(0x13CFEB, 0xFFFFFF, 0x00FFFF))));
        out.add(staff("zombie", "Corrupt_0x1", "Corrupt_0x1 (Name Only)", "#AA00FF,#212121,#00E676", "Would never admin abuse q-q  Have a cookie.",
                hp(301), look("Corrupt_0x1", item("cookie", enchanted("sharpness", 5)), item("cake"), cloth(0x4A148C, 0x212121, 0x00E676))));
        out.add(staff("husk", "Nikola_Anamates", "Nikola, Learning the Ropes", "#A1887F,#FFE082", "This is the rope. Prefers it in 1.8.8.",
                hp(188), look("Nikola_Anamates", item("lead", enchanted("knockback", 2, "sharpness", 4)), item("knowledge_book"), cloth(0xA1887F, 0x5D4037, 0xFFE082))));
        out.add(staff("zombie", "RoboEx", "RoboEx, Mostly Redstone", "#FF1744,#B0BEC5", "Built the mountain. Wired the mountain. Don't touch the doors.",
                hp(300, "knockback_resistance", 1), look("RoboEx", item("redstone_torch", enchanted("sharpness", 5)), item("repeater"), plate("iron", "wayfinder", "redstone"))));
        out.add(staff("husk", "Rhymix", "Rhymix With a Side of Fries", "#FFD740,#D50000", "Kill it as often as you like, it comes back Rhymix stronger. Not the mole.",
                hp(300), look("Rhymix", item("golden_shovel", enchanted("sharpness", 5)), lives(5, "baked_potato", true), cloth(0xD50000, 0xFFD740, 0xD50000))));

        // Only seen under these nicknames, so they get no head that could be someone else's.
        out.add(mob("skeleton", null, "Isaac, Practising the Violin", "#8D6E63,#FFCC80", "It came with a bow. There was a misunderstanding.",
                hp(300), gear("mainhand", item("bow", enchanted("power", 4)), "offhand", item("note_block"), "head", dyed("leather_helmet", 0x5D4037))).note(TF));
        out.add(mob("zombie", null, "limey, Freshly Squeezed", "#C6FF00,#76FF03", "Already banned you once today lmao",
                hp(300, "movement_speed", 0.4), gear("mainhand", item("lime_candle", enchanted("sharpness", 5)), "offhand", item("slime_ball"), "head", dyed("leather_helmet", 0x76FF03),
                        "chest", dyed("leather_chestplate", 0xC6FF00), "legs", dyed("leather_leggings", 0x76FF03), "feet", dyed("leather_boots", 0xC6FF00))).note(TF));
        out.add(mob("evoker", null, "Joker, Exec of Cards", "#7C4DFF,#00E676", "If it lags the server, get rid of it. You looked laggy.",
                hp(400), effects("glowing", 0)).note(TF));
        out.add(mob("vindicator", null, "Celebrimbor, Lord of the /ring", "#FFD740,#B0BEC5,#FFD740", "Forged the Rings of Power. The vanish update takes 2 more months.",
                hp(500), gear("mainhand", item("mace", enchanted("density", 3)), "offhand", item("gold_nugget", GLINT))).note(TF));
        out.add(mob("allay", null, "khyvie, Pinged for Help", "#40C4FF,#FFFFFF", "Someone typed @khyvie help. This is the help.",
                hp(100, "scale", 1.6), effects("glowing", 0)).note(TF));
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
