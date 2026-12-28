package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * Sulfur cubes in the Custom Mobs tab. One with something in its body slot stops hopping and turns into a ball that players
 * push and punch around, and most damage only moves it. The block decides how it rolls. A head or a block the game has no
 * rules for works as well, and then its own attributes decide.
 */
final class MobCubes {
    private MobCubes() {
    }

    private static final String KICK = "Punch it, push it. Only shears end the game.";
    /** Its size is one more than this. The age keeps it from being a baby, which can't hold anything. */
    private static final String ADULT = "Size:1,Age:0";
    /** Hides the slime around a head or block. */
    private static final String BARE = effects("invisibility", 0);

    /** @param holds the item in its body */
    private static Mob ball(String icon, String name, String colors, String lore, String holds, String... nbt) {
        List<String> all = new ArrayList<>(List.of(ADULT, gear("body", holds)));
        all.addAll(List.of(nbt));
        return mob("sulfur_cube", icon, name, colors, lore, all.toArray(String[]::new)).note(KICK);
    }

    /**
     * How a ball without rules of its own moves.
     *
     * @param power  how much further than usual it flies when hit, up to 2
     * @param bounce how much speed it keeps when it hits something, up to 1
     */
    private static String moves(double power, double bounce, Object... more) {
        Object[] stats = {"knockback_resistance", -power, "explosion_knockback_resistance", 0, "bounciness", bounce, "friction_modifier", 0.3, "air_drag_modifier", 0.05};
        Object[] all = new Object[stats.length + more.length];
        System.arraycopy(stats, 0, all, 0, stats.length);
        System.arraycopy(more, 0, all, stats.length, more.length);
        return hp(40, all);
    }

    static void add(List<Mob> out) {
        sports(out);
        jelly(out);
        blocks(out);
        loose(out);
    }

    /** Heads without the slime. */
    private static void sports(List<Mob> out) {
        out.add(ball("soccer", "World Cup Final", "#FFFFFF,#212121,#00E676", "A real football. Needs two teams and a goal.", head("soccer"), moves(1, 0.7), BARE));
        out.add(ball("basketball", "Nothing But Net", "#FF6D00,#FFFFFF", "Dribbles itself, brags about it", head("basketball"), moves(0.8, 0.95), BARE));
        out.add(ball("dice", "Roll for Initiative", "#FFFFFF,#FF1744", "Natural one. Again.", head("dice"), moves(1, 0.6), BARE));
        out.add(ball("rubik", "Unsolvable", "#FF1744,#FFEA00,#2979FF,#00E676", "Kick it until the colors match", head("rubik"), moves(1, 0.6), BARE));
        out.add(ball("eyeball", "Keep an Eye on the Ball", "#FFFFFF,#40C4FF", "It keeps one on you", head("eyeball"), moves(1, 0.8), BARE));
        out.add(ball("globe", "Flat Earth Society", "#2979FF,#00C853", "Everyone was wrong. It's a cube.", head("globe"), moves(0.6, 0.5, "scale", 2), BARE));
        out.add(ball("moon", "Moon Kick", "#ECEFF1,#90A4AE", "One small kick for you", head("moon"), moves(0.8, 0.8, "scale", 1.5, "gravity", 0.008), BARE).note("Barely comes down again. Shears end the game."));
        out.add(ball("troll_face", "Problem?", "#FFFFFF,#9E9E9E", "One tap and it's in the next chunk", head("troll_face"), moves(2, 0.95), BARE));
        out.add(ball("poop", "Hot Potato", "#8D6E63,#FFCC80", "It's not a potato. Pass it on.", head("poop"), moves(1, 0.4), BARE));
    }

    /** Heads inside the slime. */
    private static void jelly(List<Mob> out) {
        out.add(ball("doge", "Much Bounce", "#FFD54F,#FFFFFF", "Very jelly. Such physics. Wow.", head("doge"), moves(1, 0.9)));
        out.add(ball("brain", "Think Fast", "#F48FB1,#E1BEE7", "Kept fresh in sulfur", head("brain"), moves(0.8, 0.7)));
        out.add(ball("fish_bowl", "Emotional Support Jelly", "#80D8FF,#FFAB40", "Contains one fish and all of your problems", head("fish_bowl"), moves(0.7, 0.8)));
        out.add(ball("grumpy_cat", "Do Not Shake", "#BCAAA4,#5D4037", "Someone shook it", head("grumpy_cat"), moves(1, 0.8)));
        out.add(ball("bug_report", "Won't Fix", "#76FF03,#FFFFFF", "Closed as: works on my machine", head("bug_report"), moves(1.5, 0.9)));
    }

    /** Blocks, most with rules of their own. */
    private static void blocks(List<Mob> out) {
        out.add(ball("#tnt", "Anger Management", "#FF1744,#FFFFFF,#FF1744", "Doing fine. Do not hand it a lighter.", item("tnt"), hp(40)).note("Flint and steel, fire or redstone sets it off"));
        out.add(ball("#magma_block", "The Floor Is Me", "#FF3D00,#FFAB00", "Hugs cost half a heart each", item("magma_block"), hp(40)));
        out.add(ball("#pink_wool", "Party Balloon", "#FF80AB,#FFFFFF", "Floats off the moment you need it", item("pink_wool"), hp(40, "scale", 1.6)));
        out.add(ball("#netherite_block", "Came In Like One", "#90A4AE,#37474F", "Wrecks nothing, but looks the part", item("netherite_block"), hp(40, "scale", 3.5)));
        out.add(ball("#honeycomb_block", "Stage Five Clinger", "#FFB300,#FFE082", "Sticks where it lands. Forever.", item("honeycomb_block"), hp(40)));
        out.add(ball("#packed_ice", "Zamboni Dropout", "#B3E5FC,#0091EA", "Skipped every lesson, slid past the exam", item("packed_ice"), hp(40)));
        out.add(ball("#soul_sand", "Monday", "#6D4C41,#9E9E9E", "Nothing gets it moving", item("soul_sand"), hp(40)));
        out.add(ball("#oak_planks", "Bounce House", "#D7A86E,#FF80AB", "Shoes off, please", item("oak_planks"), hp(40, "scale", 2)));
        out.add(ball("#emerald_block", "Market Correction", "#00E676,#FF1744", "Goes up, comes down, takes your savings", item("emerald_block"), hp(40)));
        out.add(ball("#redstone_lamp", "Bright Idea", "#FFE082,#FF8F00", "The only one in the room", item("redstone_lamp", "\"minecraft:block_state\":{lit:\"true\"}"), hp(40), effects("glowing", 0)));
        out.add(ball("#jukebox", "Kick the Beat", "#A1887F,#E040FB", "Drops it every time", item("jukebox"), moves(1, 0.8)));
        out.add(ball("#cake", "Dessert Trolley", "#FFFFFF,#FF8A80", "Five second rule applies", item("cake"), moves(0.8, 0.5), BARE));
        out.add(ball("#dragon_egg", "Overcooked Omelette", "#7C4DFF,#212121", "Twelve minutes was too long", item("dragon_egg"), moves(1, 0.6)));
    }

    /** Nothing inside, so these hop around by themselves. */
    private static void loose(List<Mob> out) {
        out.add(mob("sulfur_cube", "king", "Jell-O World Order", "#FFEA00,#76FF03", "Eight sizes too big and completely harmless",
                "Size:7,Age:0", hp(400)).note("Falls apart into smaller ones"));
        out.add(mob("sulfur_cube", "marshmallow", "Smol Blorp", "#FFF59D,#FFFFFF", "Too young to swallow a block, tries anyway",
                "Size:0,Age:-24000,AgeLocked:1b", hp(20, "scale", 0.6)).note("Never grows up"));
        out.add(mob("sulfur_cube", "coffee", "Triple Espresso", "#795548,#FFEA00", "Has seen tomorrow",
                ADULT, hp(60, "movement_speed", 1.2, "jump_strength", 1, "fall_damage_multiplier", 0)));
        out.add(mob("sulfur_cube", "gym_rat", "Skipped Leg Day", "#FFAB91,#C6FF00", "Has no legs. Checks out.",
                ADULT, hp(300, "scale", 2, "knockback_resistance", 1)));
    }
}
