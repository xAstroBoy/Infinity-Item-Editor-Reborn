package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/**
 * Friendly mobs in the Custom Mobs tab that hunt hostile ones and leave players alone.
 * An iron golem made by a player is the only mob that does that against everything hostile but creepers, so most of these
 * are one, and the ones in costume ride a small invisible one.
 */
final class MobAllies {
    private MobAllies() {
    }

    private static final String FRIENDLY = "PlayerCreated:1b";

    static void add(List<Mob> out) {
        golems(out);
        costumes(out);
        specialists(out);
    }

    /** @param damage it hits for half of that up to one and a half times that */
    private static String strong(int health, int damage, double speed, double scale) {
        return hp(health, "attack_damage", damage, "movement_speed", speed, "scale", scale, "knockback_resistance", 1,
                "follow_range", 48, "step_height", Math.max(1, scale), "safe_fall_distance", 100);
    }

    private static Mob golem(String head, String name, String colors, String lore, int health, int damage, double speed, double scale, String... more) {
        String[] all = new String[more.length + 2];
        all[0] = FRIENDLY;
        all[1] = strong(health, damage, speed, scale);
        System.arraycopy(more, 0, all, 2, more.length);
        return mob("iron_golem", head, name, colors, lore, all).note("On your side: hunts hostile mobs");
    }

    private static void golems(List<Mob> out) {
        out.add(golem(null, "Emotional Support Golem", "#F8BBD0,#CE93D8", "Knee-high. Will end a zombie, then ask how you feel.", 300, 30, 0.5, 0.35));
        out.add(golem(null, "Bouncer Bob", "#FFD740,#212121", "Your name's not on the list, Mr. Skeleton", 800, 45, 0.4, 1.3));
        out.add(golem(null, "Iron Deficiency", "#CFD8DC,#EF5350", "Smallest golem in the world. Largest ego.", 150, 50, 0.6, 0.15));
        out.add(golem(null, "Heavy Metal", "#B0BEC5,#212121,#FF1744", "Four times life size. The mosh pit is wherever he walks.", 1024, 120, 0.4, 3));
        out.add(golem(null,"General Cluck", "#FFFFFF,#FF1744,#FFD740", "She gives the orders. He is the order.", 500, 40, 0.45, 1,
                riders(rider("chicken", "Invulnerable:1b", hp(20, "scale", 1.5)))));
        out.add(golem("frog_prince", "Sir Croaks-a-Lot", "#66BB6A,#ECEFF1", "A frog in very heavy armor", 400, 35, 0.5, 0.6,
                riders(rider("frog", "Invulnerable:1b,variant:\"minecraft:temperate\"", hp(20, "scale", 1.4)))));
        out.add(golem("cat_king", "Catastrophe Manager", "#FFCC80,#7C4DFF", "The cat scares the creepers. The golem does the rest.", 500, 40, 0.45, 0.8,
                riders(rider("cat", "Invulnerable:1b,variant:\"minecraft:red\"", hp(20, "scale", 1.6)))));
        out.add(golem(null, "Take Your Kid to Work Day", "#A5D6A7,#FFE082", "Today we're learning about zombies, sweetie", 600, 40, 0.42, 1,
                riders(rider("villager", "Invulnerable:1b,Age:-1200000,VillagerData:{type:\"minecraft:plains\",profession:\"minecraft:none\",level:1}", hp(20)))));
    }

    /** Someone in a costume with a golem's temper. */
    private static Mob hero(String head, String name, String colors, String lore, String description, int damage, double speed, String look) {
        return costume("iron_golem", head, name, colors, lore, description, look, FRIENDLY, strong(400, damage, speed, 0.3))
                .note("On your side: hunts hostile mobs");
    }

    private static void costumes(List<Mob> out) {
        out.add(hero("bat_hero", "Neighborhood Watchman", "#FFEA00,#212121", "Not the hero spawn deserves. The one it could afford.", "Is the night. Also evenings.", 40, 0.5,
                dress("bat_hero", item("iron_sword"), null, cloth(0x424242, 0x212121, 0x000000))));
        out.add(hero("grandma", "Grandma Said No", "#F8BBD0,#B39DDB", "She didn't survive two wars to be bitten by a zombie", "Have you eaten?", 60, 0.4,
                dress("grandma", item("cookie"), item("bread"), cloth(0xCE93D8, 0x7E57C2, 0x6D4C41))));
        out.add(hero("duck", "Quack Ops", "#FFEB3B,#33691E", "You never see him. You just hear a quack.", "Classified", 35, 0.6,
                dress("duck", item("bread"), item("spyglass"), cloth(0x33691E, 0x33691E, 0xFF6D00))));
        out.add(hero("doge", "Much Protecc", "#FFE082,#D7A86E", "Also attacc. Most importantly, he got your bacc.", "Very guard. Wow.", 35, 0.5,
                dress("doge", item("bone"), item("shield"), plate("golden", "wild", "gold"))));
        out.add(hero("police", "Mall Cop", "#2979FF,#FFFFFF", "One segway, zero jurisdiction, full commitment", "No running by the fountain", 30, 0.65,
                dress("police", item("stick"), item("cookie"), cloth(0x1565C0, 0x0D1B3E, 0x111111))));
        out.add(hero("capybara", "Capybara of Peace", "#A1887F,#A5D6A7", "Friends with everyone. Zombies aren't anyone.", "Okay, he pulls up", 45, 0.38,
                dress("capybara", item("melon_slice"), null, cloth(0x8D6E63, 0x8D6E63, 0x6D4C41))));
        out.add(hero("knight", "The Knight Shift", "#ECEFF1,#1E88E5", "Midnight to six, no dental", "Employee of the month: October", 45, 0.42,
                dress("knight", item("iron_sword"), item("shield"), plate("iron", "sentry", "lapis"))));
        out.add(hero("doctor", "Dr. Undead-Be-Gone", "#FFFFFF,#4FC3F7", "Prescribes one punch, twice daily", "The patient didn't make it. Good.", 40, 0.45,
                dress("doctor", item("shears"), item("golden_apple"), cloth(0xFFFFFF, 0x81D4FA, 0xFFFFFF))));
        out.add(hero("gas_mask", "Pest Control", "#CCFF90,#33691E", "You've got spiders? You had spiders.", "Free estimates", 40, 0.5,
                dress("gas_mask", item("lightning_rod"), item("cobweb"), cloth(0xFFEB3B, 0xFFEB3B, 0x212121))));
        out.add(hero("toilet", "Royal Flush", "#FFFFFF,#4FC3F7,#FFD740", "Sends monsters back where they came from", "Occupied", 50, 0.45,
                dress("toilet", item("golden_shovel"), item("paper"), cloth(0xFFFFFF, 0xFFFFFF, 0xCFD8DC))));
        out.add(hero("chef", "Hell's Kitchen Porter", "#FFFFFF,#FF6D00", "Zombie's still raw. He's fixing that.", "It's RAW", 50, 0.45,
                dress("chef", item("iron_shovel"), item("rotten_flesh"), cloth(0xFFFFFF, 0x212121, 0x212121))));
        out.add(hero("gorilla", "Security Is Bananas", "#90A4AE,#FFEB3B", "Works for fruit. Worth every peel.", "Paid in bananas", 80, 0.5,
                dress("gorilla", null, null, cloth(0x212121, 0x212121, 0x212121))));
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
