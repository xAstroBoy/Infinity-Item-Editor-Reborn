package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * Friendly mobs in the Custom Mobs tab that hunt hostile ones and leave players alone.
 * An iron golem made by a player is the only mob that does that against everything hostile but creepers, so most of
 * these are one. It can't wear anything, so what it's dressed up as is only on the egg.
 */
final class MobAllies {
    private MobAllies() {
    }

    private static final String FRIENDLY = "PlayerCreated:1b";

    static void add(List<Mob> out) {
        golems(out);
        undercover(out);
        specialists(out);
    }

    /** @param damage it hits for half of that up to one and a half times that */
    private static Mob golem(String head, String name, String colors, String lore, int health, int damage, double speed, double scale) {
        return mob("iron_golem", head, name, colors, lore, FRIENDLY,
                hp(health, "attack_damage", damage, "movement_speed", speed, "scale", scale, "knockback_resistance", 1,
                        "follow_range", 48, "step_height", Math.max(1, scale), "safe_fall_distance", 100))
                .note("A golem on your side: hunts hostile mobs");
    }

    private static void golems(List<Mob> out) {
        out.add(golem(null, "Emotional Support Golem", "#F8BBD0,#CE93D8", "Knee-high. Will end a zombie, then ask how you feel.", 300, 30, 0.5, 0.35));
        out.add(golem(null, "Bouncer Bob", "#FFD740,#212121", "Your name's not on the list, Mr. Skeleton", 800, 45, 0.4, 1.3));
        out.add(golem(null, "Iron Deficiency", "#CFD8DC,#EF5350", "Smallest golem in the world. Largest ego.", 150, 50, 0.6, 0.15));
        out.add(golem(null, "Heavy Metal", "#B0BEC5,#212121,#FF1744", "Four times life size. The mosh pit is wherever he walks.", 1024, 120, 0.4, 3));
        out.add(golem(null, "General Cluck", "#FFFFFF,#FF1744,#FFD740", "Raised by chickens. Nobody dares to tell him.", 500, 40, 0.45, 1));
        out.add(golem("frog_prince", "Sir Croaks-a-Lot", "#66BB6A,#ECEFF1", "Swallowed a frog once. It gives the orders now.", 400, 35, 0.5, 0.6));
        out.add(golem("cat_king", "Catastrophe Manager", "#FFCC80,#7C4DFF", "Owns forty cats. Fights like all of them.", 500, 40, 0.45, 0.8));
        out.add(golem(null, "Take Your Kid to Work Day", "#A5D6A7,#FFE082", "Today we're learning about zombies, sweetie", 600, 40, 0.42, 1));
    }

    /** Golems with a day job. */
    private static void undercover(List<Mob> out) {
        out.add(golem("bat_hero", "Neighborhood Watchman", "#FFEA00,#212121", "Not the hero spawn deserves. The one it could afford.", 400, 40, 0.5, 0.8));
        out.add(golem("grandma", "Grandma Said No", "#F8BBD0,#B39DDB", "She didn't survive two wars to be bitten by a zombie", 400, 60, 0.4, 0.7));
        out.add(golem("duck", "Quack Ops", "#FFEB3B,#33691E", "You never see him. You just hear a quack.", 400, 35, 0.6, 0.4));
        out.add(golem("doge", "Much Protecc", "#FFE082,#D7A86E", "Also attacc. Most importantly, he got your bacc.", 400, 35, 0.5, 0.6));
        out.add(golem("police", "Mall Cop", "#2979FF,#FFFFFF", "One segway, zero jurisdiction, full commitment", 400, 30, 0.65, 0.8));
        out.add(golem("capybara", "Capybara of Peace", "#A1887F,#A5D6A7", "Friends with everyone. Zombies aren't anyone.", 400, 45, 0.38, 0.5));
        out.add(golem("knight", "The Knight Shift", "#ECEFF1,#1E88E5", "Midnight to six, no dental", 500, 45, 0.42, 1.1));
        out.add(golem("doctor", "Dr. Undead-Be-Gone", "#FFFFFF,#4FC3F7", "Prescribes one punch, twice daily", 400, 40, 0.45, 0.9));
        out.add(golem("gas_mask", "Pest Control", "#CCFF90,#33691E", "You've got spiders? You had spiders.", 400, 40, 0.5, 0.9));
        out.add(golem("toilet", "Royal Flush", "#FFFFFF,#4FC3F7,#FFD740", "Sends monsters back where they came from", 400, 50, 0.45, 1));
        out.add(golem("chef", "Hell's Kitchen Porter", "#FFFFFF,#FF6D00", "Zombie's still raw. He's fixing that.", 400, 50, 0.45, 0.9));
        out.add(golem("gorilla", "Security Is Bananas", "#90A4AE,#FFEB3B", "Works for fruit. Worth every peel.", 600, 80, 0.5, 1.4));
    }

    private static void specialists(List<Mob> out) {
        out.add(mob("snow_golem", null, "Moral Support Snowman", "#FFFFFF,#81D4FA", "Throws snowballs at monsters. They do nothing. He's helping!",
                hp(200, "scale", 1.2, "movement_speed", 0.35), effects("fire_resistance", 0)).note("On your side, in spirit"));
        out.add(mob("wolf", null, "Bone Appétit", "#FFFFFF,#D7A86E", "Skeletons are just snacks that shoot back",
                "variant:\"minecraft:snowy\"", hp(300, "scale", 1.5, "attack_damage", 30, "movement_speed", 0.45, "knockback_resistance", 1, "follow_range", 48))
                .note("Hunts skeletons. Leave him wild: a tame one waits for you."));
        out.add(mob("axolotl", null, "Axolotl Questions", "#F8BBD0,#4FC3F7", "Like: why is there a drowned in my pool?",
                "Variant:0", hp(300, "scale", 2, "attack_damage", 30, "movement_speed", 1.4)).note("Hunts drowned and guardians in the water"));
    }
}
