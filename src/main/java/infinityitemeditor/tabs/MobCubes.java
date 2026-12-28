package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * Sulfur cubes in the Custom Mobs tab. One with something in its body slot stops hopping and turns into a ball that players
 * push and punch around, and most damage only moves it. The block decides how it rolls and how high a hit sends it. A block
 * the game has no rules for works as well, but hits barely lift it then.
 *
 * <p>So the balls that look like a head wear it and have a springy block inside. The game doesn't draw the block of a cube
 * that wears a head.
 */
final class MobCubes {
    private MobCubes() {
    }

    private static final String KICK = "Punch it, push it. Only shears end the game.";
    /** Its size is one more than this. The age keeps it from being a baby, which can't hold anything. */
    private static final String ADULT = "Size:1,Age:0";
    /** Hides the slime around a head or block. */
    private static final String BARE = effects("invisibility", 0);

    /** The largest scale to use. A player only pushes a cube within 1.3 blocks of its middle, however big it is. */
    private static final double PUSHABLE = 1.75;
    /** Starts it off with a jump, so it bounces before anyone touches it. */
    private static final String HOP = "Motion:[0.0d,0.6d,0.0d]";

    /** @param holds the item in its body */
    private static Mob ball(String icon, String name, String colors, String lore, String holds, String... nbt) {
        return cube(icon, name, colors, lore, gear("body", holds), nbt);
    }

    /** A ball that's just the head it has as its icon, without the slime. Moves as {@link #springy} says. */
    private static Mob headBall(String head, String name, String colors, String lore, String... nbt) {
        List<String> all = new ArrayList<>(List.of(BARE));
        all.addAll(List.of(nbt));
        return cube(head, name, colors, lore, gear("body", item("glowstone"), "head", head(head)), all.toArray(String[]::new));
    }

    private static Mob cube(String icon, String name, String colors, String lore, String gear, String... nbt) {
        List<String> all = new ArrayList<>(List.of(ADULT, gear));
        all.addAll(List.of(nbt));
        return mob("sulfur_cube", icon, name, colors, lore, all.toArray(String[]::new)).note(KICK);
    }

    /**
     * How a ball with a head moves. The game adds the rules of the block inside: 0.4 knockback resistance, 0.6 bounciness,
     * little friction and nearly no drag.
     *
     * @param scale  twice the size of the head in blocks, up to {@link #PUSHABLE}
     * @param power  how much further than usual it flies when hit, up to 1.6
     * @param bounce how much speed it keeps when it hits something, 0.6 to 1
     */
    private static String springy(double scale, double power, double bounce, Object... more) {
        return with(more, "scale", scale, "knockback_resistance", tenths(-power - 0.4), "bounciness", tenths(bounce - 0.6));
    }

    /** How a ball moves that holds a block without rules. It's lighter, as hits barely lift it otherwise. */
    private static String floaty(double bounce) {
        return with(new Object[0], "knockback_resistance", -2, "bounciness", bounce, "friction_modifier", 0.3, "air_drag_modifier", 0.05, "gravity", 0.04);
    }

    private static String with(Object[] more, Object... stats) {
        Object[] all = new Object[stats.length + more.length];
        System.arraycopy(stats, 0, all, 0, stats.length);
        System.arraycopy(more, 0, all, stats.length, more.length);
        return hp(40, all);
    }

    /** Without the 0.30000000000000004 and such. */
    private static double tenths(double value) {
        return Math.round(value * 100) / 100d;
    }

    static void add(List<Mob> out) {
        heads(out);
        blocks(out);
        loose(out);
    }

    private static void heads(List<Mob> out) {
        out.add(headBall("soccer", "World Cup Final", "#FFFFFF,#212121,#00E676", "A real football. Needs two teams and a goal.", springy(1.3, 1.2, 0.85, "friction_modifier", 0.3, "gravity", 0.07)));
        out.add(headBall("basketball", "Nothing But Net", "#FF6D00,#FFFFFF", "Dribbles itself, brags about it", springy(1.5, 1, 0.95), HOP));
        out.add(headBall("dice", "Roll for Initiative", "#FFFFFF,#FF1744", "Natural one. Again.", springy(1, 0.8, 0.65)));
        out.add(headBall("rubik", "Unsolvable", "#FF1744,#FFEA00,#2979FF,#00E676", "Kick it until the colors match", springy(1, 0.8, 0.65)));
        out.add(headBall("eyeball", "Keep an Eye on the Ball", "#FFFFFF,#40C4FF", "It keeps one on you", springy(1.3, 1, 0.85)));
        out.add(headBall("globe", "Flat Earth Society", "#2979FF,#00C853", "Everyone was wrong. It's a cube.", springy(PUSHABLE, 0.8, 0.7)));
        out.add(headBall("moon", "Moon Kick", "#ECEFF1,#90A4AE", "One small kick for you", springy(PUSHABLE, 0.8, 0.8, "gravity", 0.015)).note("Takes its time coming down. Shears end the game."));
        out.add(headBall("troll_face", "Problem?", "#FFFFFF,#9E9E9E", "One tap and it's in the next chunk", springy(1.5, 1.6, 0.95)));
        out.add(headBall("poop", "Hot Potato", "#8D6E63,#FFCC80", "It's not a potato. Pass it on.", springy(1.3, 1, 0.6)));
        // Loses nothing when it lands and very little in the air, so it goes on for minutes.
        out.add(headBall("doge", "Much Bounce", "#FFD54F,#FFFFFF", "Very boing. Such physics. Wow.", springy(1.5, 1.4, 1, "air_drag_modifier", 0.2), HOP));
        out.add(headBall("brain", "Think Fast", "#F48FB1,#E1BEE7", "Pass it on before it gets ideas", springy(1.3, 1, 0.75)));
        out.add(headBall("fish_bowl", "Emotional Support Fish", "#80D8FF,#FFAB40", "Contains one fish and all of your problems", springy(1.4, 0.8, 0.85)));
        out.add(headBall("grumpy_cat", "Do Not Shake", "#BCAAA4,#5D4037", "Someone shook it", springy(1.4, 1, 0.85)));
        out.add(headBall("bug_report", "Won't Fix", "#76FF03,#FFFFFF", "Closed as: works on my machine", springy(1.4, 1.5, 0.95), HOP));
    }

    /** Blocks, most with rules of their own. */
    private static void blocks(List<Mob> out) {
        out.add(ball("#tnt", "Anger Management", "#FF1744,#FFFFFF,#FF1744", "Doing fine. Do not hand it a lighter.", item("tnt"), hp(40)).note("Flint and steel, fire or redstone sets it off"));
        out.add(ball("#magma_block", "The Floor Is Me", "#FF3D00,#FFAB00", "Hugs cost half a heart each", item("magma_block"), hp(40)));
        out.add(ball("#pink_wool", "Party Balloon", "#FF80AB,#FFFFFF", "Floats off the moment you need it", item("pink_wool"), hp(40, "scale", 1.6)));
        out.add(ball("#netherite_block", "Came In Like One", "#90A4AE,#37474F", "Wrecks nothing, but looks the part", item("netherite_block"), hp(40, "scale", 3.5, "knockback_resistance", -1.5))
                .note("Too big to push, so punch it. Only shears end the game."));
        out.add(ball("#honeycomb_block", "Stage Five Clinger", "#FFB300,#FFE082", "Sticks where it lands. Forever.", item("honeycomb_block"), hp(40)));
        out.add(ball("#packed_ice", "Zamboni Dropout", "#B3E5FC,#0091EA", "Skipped every lesson, slid past the exam", item("packed_ice"), hp(40)));
        out.add(ball("#soul_sand", "Monday", "#6D4C41,#9E9E9E", "Nothing gets it moving", item("soul_sand"), hp(40)));
        out.add(ball("#oak_planks", "Bounce House", "#D7A86E,#FF80AB", "Shoes off, please", item("oak_planks"), hp(40, "scale", PUSHABLE)));
        out.add(ball("#emerald_block", "Market Correction", "#00E676,#FF1744", "Goes up, comes down, takes your savings", item("emerald_block"), hp(40)));
        out.add(ball("#redstone_lamp", "Bright Idea", "#FFE082,#FF8F00", "The only one in the room", item("redstone_lamp", "\"minecraft:block_state\":{lit:\"true\"}"), hp(40), effects("glowing", 0)));
        out.add(ball("#jukebox", "Kick the Beat", "#A1887F,#E040FB", "Drops it every time", item("jukebox"), floaty(0.9)));
        out.add(ball("#cake", "Dessert Trolley", "#FFFFFF,#FF8A80", "Five second rule applies", item("cake"), floaty(0.7), BARE));
        // Only a fall faster than its gravity bounces off the floor, so it stays flat. Walls send it back either way.
        out.add(ball("#cake", "Hockey Puck", "#FFFFFF,#40C4FF,#FF1744", "Still a cake. The referee ate the real one.", item("cake"),
                hp(40, "knockback_resistance", -1.5, "bounciness", 0.95, "friction_modifier", 0.01, "air_drag_modifier", 0.005, "gravity", 1), BARE)
                .note("Slides until a wall sends it back, so build a rink first"));
        out.add(ball("#dragon_egg", "Overcooked Omelette", "#7C4DFF,#212121", "Twelve minutes was too long", item("dragon_egg"), floaty(0.8)));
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
