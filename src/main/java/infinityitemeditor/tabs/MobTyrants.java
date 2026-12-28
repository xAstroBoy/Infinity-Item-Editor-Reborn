package infinityitemeditor.tabs;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * Mobs in the Custom Mobs tab that no normal weapon can hurt, above the bosses. Their tricks come from items players made on
 * the TotalFreedom server: resistance that takes all damage away, an instant effect that never ends and so heals fully every
 * tick, weapons whose damage counts as starving, bows that shoot what's in the off hand, and weapons that look like something else.
 */
final class MobTyrants {
    private MobTyrants() {
    }

    private static final Set<String> UNDEAD = Set.of("zombie", "husk", "drowned", "skeleton", "stray", "bogged", "wither_skeleton", "zoglin", "phantom");
    /** Starving goes through armor, resistance and every effect. */
    static final String STARVE = "\"minecraft:damage_type\":\"minecraft:starve\"";
    private static final int KILL = 2048;

    /** What a mob holds that has no weapon to show: its bite then kills through armor as well. */
    private static final String BITE = gear("mainhand", item("bone", STARVE));

    /**
     * @param trick  what it does to you
     * @param damage 0 to leave the damage to its weapon
     * @param more   pairs of an effect and its level minus one
     */
    private static Mob tyrant(String entity, String icon, String name, String colors, String lore, String trick, int damage, double speed, double scale,
                              List<Object> more, String... nbt) {
        // Harming heals the undead. An instant effect without an end works again every tick.
        List<Object> effects = new ArrayList<>(List.of("resistance", 127, "fire_resistance", 0, UNDEAD.contains(entity) ? "instant_damage" : "instant_health", 7));
        effects.addAll(more);
        List<String> all = new ArrayList<>(List.of(
                hp(1024, "attack_damage", damage, "movement_speed", speed, "scale", scale, "knockback_resistance", 1, "explosion_knockback_resistance", 1,
                        "follow_range", 128, "step_height", Math.max(1.5, 1 + scale), "fall_damage_multiplier", 0, "burning_time", 0),
                effects(effects.toArray())));
        all.addAll(List.of(nbt));
        return mob(entity, icon, name, colors, lore, all.toArray(String[]::new)).note(trick + " Only starve damage hurts it: use an Instakill Sword or /mp.");
    }

    private static Mob tyrant(String entity, String icon, String name, String colors, String lore, String trick, int damage, double speed, double scale, String... nbt) {
        return tyrant(entity, icon, name, colors, lore, trick, damage, speed, scale, List.of(), nbt);
    }

    static void add(List<Mob> out) {
        blades(out);
        launchers(out);
        archers(out);
        beasts(out);
        cheaters(out);
    }

    /** A weapon that kills from that many blocks away, as long as nothing is in between. */
    private static String longArm(String item, int reach) {
        return item(item, STARVE, GLINT, "\"minecraft:attack_range\":{max_reach:" + reach + ".0f}");
    }

    /** Each one breaks a different rule. */
    private static void cheaters(List<Mob> out) {
        out.add(tyrant("husk", "police", "The Long Arm of the Law", "#2979FF,#FFFFFF,#FF1744", "You're under arrest. Yes, you, all the way over there.",
                "One hit kills from 32 blocks away. Hide behind something.", KILL, 0.4, 1.2,
                dress("police", longArm("blaze_rod", 32), lives(3, "iron_bars", true), cloth(0x0D47A1, 0x0D47A1, 0x111111))));
        out.add(tyrant("zombie", "hamster", "Microtransaction", "#76FF03,#FFD740", "So small you won't notice it. It takes everything you have.",
                "A tenth of your size, and one hit kills.", KILL, 0.6, 0.1,
                "Silent:1b", dress("hamster", item("emerald", STARVE), lives(16, "gold_nugget", true))));
        out.add(tyrant("vindicator", "#diamond", "Free Diamonds", "#40C4FF,#FFFFFF", "A diamond, just floating there. Now floating towards you.",
                "All you see is a running diamond. Don't pick it up.", KILL, 0.5, 0.6, List.of("invisibility", 0),
                "Silent:1b", gear("mainhand", item("diamond", STARVE))));
        out.add(tyrant("enderman", "#ender_eye", "Eye Contact Was a Mistake", "#E040FB,#212121", "He was fine. Everyone was fine. Then you looked.",
                "Leaves you alone until you look at his face. Then one hit kills.", KILL, 0.6, 1.3, BITE));
        out.add(tyrant("phantom", "#phantom_membrane", "Go to Bed", "#5C6BC0,#80DEEA", "Your mother was right about staying up late",
                "One swoop kills, day or night. Afraid of cats, so bring one.", KILL, 0.6, 2.5,
                gear("mainhand", item("bone", STARVE, modifiers("mainhand", "attack_damage", KILL)))));
        out.add(tyrant("stray", "astronaut", "One-Way Ticket to Space", "#7C4DFF,#FFFFFF,#40C4FF", "Boarding is mandatory. Landing isn't included.",
                "If the arrow doesn't kill you, it lifts you into the sky and drops you.", 1, 0.4, 1.1,
                dress("astronaut", item("bow", GLINT), lives(4, "tipped_arrow", true, brew(0x7C4DFF, 12, "levitation", 24)), cloth(0xF5F5F5, 0xF5F5F5, 0x7C4DFF))));
        out.add(tyrant("vindicator", "clown", "Friend of Nobody", "#FF1744,#FFEB3B,#2979FF", "Hates players, mobs, pets and your golem equally",
                "Attacks everything alive, and one hit kills.", KILL, 0.55, 1.2,
                "Johnny:1b", dress("clown", item("netherite_axe", STARVE, GLINT), lives(8, "cookie", false), cloth(0xFF1744, 0xFFEB3B, 0x2979FF))));
        out.add(tyrant("ravager", "#cobblestone_wall", "Ravager, Travel Size", "#8D6E63,#FF6D00", "Fits in your carry-on. Eats the carry-on.",
                "Knee-high, breaks through leaves and crops, and one bite kills.", KILL, 0.6, 0.35, BITE));
        out.add(tyrant("wither_skeleton", "alarm_clock", "Snooze Button", "#FFD740,#FF1744,#FFFFFF", "Five more minutes. Ninety-nine times.",
                "99 extra lives, and each one puts him somewhere else with a new shield.", KILL, 0.55, 1.2,
                dress("alarm_clock", item("clock", STARVE, GLINT), items(MAX_LIVES, "clock", secondLife(true, true, true), STACK_99, GLINT), plate("golden", "flow", "redstone"))));
    }

    private static void blades(List<Mob> out) {
        out.add(tyrant("wither_skeleton", "void_knight", "Read-Only Knight", "#7C4DFF,#212121,#E040FB", "He can't be edited. You can.",
                "One hit kills, armor or not.", KILL, 0.5, 1.4,
                dress("void_knight", item("netherite_sword", STARVE, GLINT), lives(3, "ender_eye", true), plate("netherite", "silence", "amethyst"))));
        out.add(tyrant("vindicator", "sus", "Already Behind You", "#FF1744,#212121", "You turned around. Good instinct. Too late.",
                "Invisible, silent, and one stab kills.", KILL, 0.55, 1, List.of("invisibility", 0),
                "Silent:1b", gear("mainhand", item("iron_sword", STARVE))));
        out.add(tyrant("zombie", "hedgehog", "Any Percent Speedrun", "#2979FF,#FFFFFF,#FF1744", "Finishes you in under four seconds. Glitchless.",
                "Small, far too fast, and one hit kills.", KILL, 0.6, 0.8,
                "IsBaby:1b", dress("hedgehog", item("gold_nugget", STARVE), lives(3, "gold_nugget", true), cloth(0x2979FF, 0x2979FF, 0xFF1744))));
        // A totem clears every effect by itself, so these get the extra life without that.
        out.add(tyrant("zombie", "@Charamander22", "Charamander's Minion", "#FF6D00,#FFEB3B,#FF6D00", "Took all 99 totems and calls it a balanced loadout",
                "99 totems, crazy speed, and one hit kills.", KILL, 0.8, 0.7,
                dress("@Charamander22", item("golden_sword", STARVE, GLINT), lives(MAX_LIVES, "totem_of_undying", true, STACK_99), cloth(0xFF6D00, 0xFF9100, 0xFFEB3B))));
        out.add(tyrant("piglin_brute", "bartender", "Last Orders", "#D50000,#FFB300", "You don't have to go home, but you can't stay alive",
                "His bottle kills, and brings him back as well.", KILL, 0.55, 1.3,
                "IsImmuneToZombification:1b", dress("bartender", items(3, "potion", STARVE, brew(0xAD0000, 1), secondLife(false), "\"minecraft:max_stack_size\":3", enchanted("fire_aspect", 10)),
                        null, cloth(0xE60000, 0x660000, 0xAD0000))));
        out.add(tyrant("husk", "scarecrow", "The Final Straw", "#FFD54F,#8D6E63,#212121", "Outstanding in his field. Now standing in yours.",
                "Four times your size, and his hoe reaps in one swing.", KILL, 0.5, 4,
                dress("scarecrow", item("wooden_hoe", STARVE), lives(5, "wheat", true), cloth(0x8D6E63, 0x5D4037, 0x3E2723))));
    }

    /** Hits that hardly hurt but send you away. The damage is left to the enchantment, so you live to see where you land. */
    private static void launchers(List<Mob> out) {
        out.add(tyrant("zombie", "thor", "Thor-oughly Relocated", "#FFEA00,#448AFF,#FFFFFF", "Free travel. No choice of destination.",
                "Barely hurts, but one hit throws you out of sight.", 0, 0.5, 1.3,
                dress("thor", item("mace", "\"minecraft:damage_type\":\"minecraft:thrown\"", enchanted("knockback", 30, "sharpness", 3)), lives(3, "lightning_rod", true), plate("iron", "bolt", "diamond"))));
        out.add(tyrant("husk", "sumo", "Personal Space Invader", "#FF8A65,#FFFFFF", "This is his circle. That was his circle. All of it.",
                "Bumps you out of the ring, and the next two towns.", 0, 0.45, 2.6,
                dress("sumo", item("rabbit_foot", "\"minecraft:damage_type\":\"minecraft:thrown\"", enchanted("knockback", 20, "sharpness", 2)), lives(3, "bowl", true))));
    }

    /** Skeletons shoot the arrow in their off hand if there is one. It's never used up, and as a stack it holds their lives too. */
    private static void archers(List<Mob> out) {
        String poison = brew(0x212121, 4, "instant_damage", 8, "wither", 9);
        out.add(tyrant("wither_skeleton", "hades", "Hades Better Days", "#FF3D00,#2979FF,#212121", "The staff is a bow. The fire is a warning.",
                "Shoots death from what looks like a blaze rod.", 20, 0.4, 1.3,
                dress("hades", item("bow", "\"minecraft:item_model\":\"minecraft:blaze_rod\"", enchanted("power", 100, "flame", 1)), lives(4, "tipped_arrow", true, poison), cloth(0x0D47A1, 0x111111, 0xFF3D00))));
        out.add(tyrant("bogged", "bush", "Leaf Me Alone", "#66BB6A,#1B5E20", "Looks like a shrub, shoots like a gunship",
                "A bush that kills with one arrow from a dispenser.", 20, 0.4, 0.8,
                dress("bush", item("bow", "\"minecraft:item_model\":\"minecraft:dispenser\"", enchanted("power", 255)), null, cloth(0x33691E, 0x4E342E, 0x4E342E))));
        out.add(tyrant("skeleton", "spy", "Fast Travel Not Available", "#90A4AE,#FF1744", "He sees you from eight chunks away. He's been waiting.",
                "His arrows send you flying, if you live through them.", 20, 0.4, 1,
                dress("spy", item("bow", "\"minecraft:item_model\":\"minecraft:spyglass\"", enchanted("punch", 20)), lives(4, "spectral_arrow", true), cloth(0x212121, 0x212121, 0x212121))));
    }

    private static void beasts(List<Mob> out) {
        out.add(tyrant("zoglin", "#porkchop", "Pork Barrel Politics", "#FF8A80,#76FF03,#212121", "Was someone's pet once. Ran for office. Ate the voters.",
                "Attacks everything alive, and one hit kills.", KILL, 0.6, 1.5, BITE));
        out.add(tyrant("endermite", "#chorus_fruit", "Low Orbit Bug", "#E040FB,#7C4DFF,#FFFFFF", "Jumps once a week. Lands on you.",
                "Hardly any gravity, climbs anything, one bite kills.", KILL, 0.55, 4, gear("mainhand", item("chorus_fruit", STARVE, modifiers("mainhand", "gravity", -0.065, "step_height", 5)))));
        out.add(tyrant("silverfish", "#stone_bricks", "Load-Bearing Bug", "#CFD8DC,#546E7A", "Removed him once. The castle fell over.",
                "Boot-sized, and one bite kills.", KILL, 0.65, 1, BITE));
        out.add(tyrant("elder_guardian", "#prismarine_crystals", "Laser Eye Surgery", "#80CBC4,#FF7043,#FFFFFF", "No appointment, no anesthetic, no survivors",
                "Its laser kills. It works on land too.", KILL, 0.4, 1.2));
        out.add(tyrant("vex", "computer", "Pop-Up Ad", "#FFEA00,#FF1744,#2979FF", "Congratulations! You're the 1,000,000th victim!",
                "Comes through walls, and closing it doesn't help.", KILL, 0.7, 0.8, gear("mainhand", item("paper", STARVE, GLINT))));
        out.add(tyrant("warden", "#sculk_shrieker", "Noise Complaint Department", "#1DE9B6,#004D40", "Your complaint was heard. Everything was heard.",
                "One punch kills through full netherite.", KILL, 0.55, 1.4, BITE));    }
}
