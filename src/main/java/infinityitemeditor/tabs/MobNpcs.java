package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** People for a build in the Custom Mobs tab, with a line of text under their name, and mobs of kinds the other sets leave out. */
final class MobNpcs {
    private MobNpcs() {
    }

    static void add(List<Mob> out) {
        people(out);
        animals(out);
    }

    /**
     * A mannequin that stands where it's put and can't be hurt.
     *
     * @param description the line under its name
     * @param pose        standing, crouching, swimming, fall_flying or sleeping
     */
    private static Mob npc(String head, String name, String colors, String lore, String description, String pose, String look) {
        return mob("mannequin", head, name, colors, lore, "pose:\"" + pose + "\"", mannequin(description, look)).note("Decoration: stands still, can't be hurt");
    }

    private static void people(List<Mob> out) {
        out.add(npc("steve", "Tutorial Guy", "#00E5FF,#FFFFFF", "Has one tip and it's wrong", "Press W to walk", "standing",
                dress("steve", item("wooden_pickaxe"), item("map"), cloth(0x00A8A8, 0x3F3FBF, 0x555555))));
        out.add(npc("computer", "AFK Since 2014", "#9E9E9E,#76FF03", "He'll be right back", "brb food", "sleeping",
                dress("computer", null, null, cloth(0x616161, 0x424242, 0x212121))));
        out.add(npc("police", "Definitely Not Staff", "#2979FF,#FFFFFF", "Looks official. Can't even ban a cow.", "Please stop asking for op", "standing",
                dress("police", item("stick"), item("book"), cloth(0x1565C0, 0x0D1B3E, 0x111111))));
        out.add(npc("fortune_teller", "Madame Maybe", "#CE93D8,#FFD740", "Sees your future. It's laggy.", "50% right, 100% paid", "standing",
                dress("fortune_teller", item("ender_eye"), item("amethyst_shard"), cloth(0x7B1FA2, 0x4A148C, 0xFFD740))));
        out.add(npc("judge", "Judge Dreadful", "#FFFFFF,#6D4C41", "Guilty. What was the question?", "Order! With fries.", "standing",
                dress("judge", item("mace"), item("writable_book"), cloth(0x111111, 0x111111, 0x111111))));
        out.add(npc("mime", "Loudest Mime Alive", "#FFFFFF,#212121", "Trapped in an invisible box. Allegedly.", "...", "crouching",
                dress("mime", item("glass"), null, cloth(0xFFFFFF, 0x111111, 0x111111))));
        out.add(npc("ninja", "Sneaky Pete", "#424242,#9E9E9E", "You can see him. Don't tell him.", "Invisible (he thinks)", "crouching",
                dress("ninja", item("iron_sword"), null, cloth(0x111111, 0x111111, 0x111111))));
        out.add(npc("spider_hero", "Budget Superhero", "#FF1744,#2979FF", "Flying lessons: one of two completed", "Landing is next week", "fall_flying",
                dress("spider_hero", null, null, cloth(0xD32F2F, 0x1565C0, 0xD32F2F))));
        out.add(npc("diver", "Swimming Coach", "#4FC3F7,#0D47A1", "Teaches on dry land. For insurance reasons.", "Water not included", "swimming",
                dress("diver", null, null, cloth(0x0277BD, 0x01579B, 0xFFEB3B))));
        out.add(npc("money_bag", "Tax Office", "#00C853,#FFD740", "Takes half. Of the other half.", "Your balance: ours", "standing",
                dress("money_bag", item("gold_ingot"), item("paper"), cloth(0x1B5E20, 0x212121, 0x111111))));
        out.add(npc("doctor", "Free Therapy", "#FFFFFF,#81D4FA", "First five minutes free. She talks very slowly.", "And how did that creeper make you feel?", "standing",
                dress("doctor", item("writable_book"), item("feather"), cloth(0xFFFFFF, 0x81D4FA, 0xFFFFFF))));
        out.add(npc("clown", "Birthday Entertainment", "#FF1744,#FFEB3B,#2979FF", "Booked for a party in 2019. Never left.", "Honk if you need help", "standing",
                dress("clown", item("cake"), item("firework_rocket"), cloth(0xF44336, 0xFFEB3B, 0x2196F3))));
        out.add(npc("globe", "Tour Guide", "#29B6F6,#66BB6A", "On your left: grief. On your right: also grief.", "Tours leave when they leave", "standing",
                dress("globe", item("filled_map"), item("spyglass"), cloth(0xFF9100, 0xBCAAA4, 0x6D4C41))));
        out.add(npc("cool_grandpa", "Back in My Day", "#A5D6A7,#BCAAA4", "We walked to the Nether. Uphill. Both ways.", "Remembers Alpha", "standing",
                dress("cool_grandpa", item("stick"), null, cloth(0x558B2F, 0x6D4C41, 0x3E2723))));
        out.add(npc("detective", "Who Griefed It", "#8D6E63,#FFE082", "It was the player next to the hole, holding the shovel", "On the case since Tuesday", "standing",
                dress("detective", item("spyglass"), item("writable_book"), cloth(0x8D6E63, 0x5D4037, 0x3E2723))));
        out.add(npc("astronaut", "Lost Astronaut", "#FFFFFF,#7C4DFF", "Took a left at the moon", "Is this Mars?", "standing",
                dress("astronaut", item("white_banner"), null, cloth(0xF5F5F5, 0xF5F5F5, 0xFF6D00))));
        out.add(mob("armor_stand", "scarecrow", "Employee of the Month", "#FFD54F,#795548", "Never late, never talks back, never moves",
                "ShowArms:1b,NoBasePlate:1b,Invulnerable:1b,Pose:{LeftArm:[0f,0f,-90f],RightArm:[0f,0f,90f]}",
                dress("scarecrow", item("iron_hoe"), null, cloth(0xC62828, 0x5D4037, 0x3E2723))).note("An armor stand"));
        out.add(mob("armor_stand", "disco", "Saturday Night Fever", RAINBOW, "Been holding that pose since 1977",
                "ShowArms:1b,NoBasePlate:1b,Invulnerable:1b,Pose:{LeftArm:[20f,0f,-10f],RightArm:[-150f,0f,40f],LeftLeg:[0f,0f,-15f],RightLeg:[0f,0f,15f]}",
                dress("disco", null, null, cloth(0xFFFFFF, 0xFFFFFF, 0xFFD740))).note("An armor stand"));
    }

    private static void animals(List<Mob> out) {
        out.add(mob("zoglin", null, "Expired Ham", "#F48FB1,#558B2F", "Hates everyone equally. Very fair.", hp(300, "scale", 1.5, "attack_damage", 20, "movement_speed", 0.4))
                .note("Attacks everything but creepers, you included"));
        out.add(mob("zombified_piglin", "pirate_fox", "Union Representative", "#FFD740,#FF8A80", "Hit one and the whole union shows up",
                hp(200), dress("pirate_fox", item("golden_sword", enchanted("sharpness", 5)), item("paper"), plate("golden", "snout", "redstone"))));
        out.add(mob("cave_spider", null, "Itchy and Scratchy", "#26A69A,#1A237E", "Both of them are him", hp(80, "scale", 0.8, "movement_speed", 0.5, "attack_damage", 6)));
        out.add(mob("ocelot", null, "Not a Cat, Don't Ask", "#FFD54F,#6D4C41", "Creepers can't tell either", hp(60, "scale", 1.8, "movement_speed", 0.4)));
        out.add(mob("mooshroom", null, "Holy Shiitake", "#D50000,#FFFFFF", "Soup on legs", hp(100, "scale", 1.6)));
        out.add(mob("dolphin", null, "So Long and Thanks", "#81D4FA,#0277BD", "Smarter than you, too polite to say it", hp(100, "scale", 1.6)));
        out.add(mob("squid", null, "Squid Pro Quo", "#37474F,#7986CB", "You scratch his back, he inks your screen", hp(60, "scale", 2.5)));
        out.add(mob("glow_squid", null, "Won the Vote", "#1DE9B6,#40C4FF", "Beat two better mobs in 2020 and still glows about it", hp(60, "scale", 2)));
        out.add(mob("salmon", null, "Upstream Provider", "#FF7043,#80CBC4", "Your packets go through him", hp(40, "scale", 2.5)));
        out.add(mob("cod", null, "Cod of War", "#D7CCC8,#D50000", "Boy.", hp(100, "scale", 4)));
        out.add(mob("tropical_fish", null, "Found Him", "#FF6D00,#FFFFFF", "Stop looking. He's in your bucket.", hp(20, "scale", 2)));
        out.add(mob("armadillo", null, "Roll Model", "#BCAAA4,#EF9A9A", "Faces every problem by becoming a ball", hp(80, "scale", 1.6, "movement_speed", 0.3)));
        out.add(mob("trader_llama", null, "Severance Package", "#1E88E5,#FFD740", "The trader's gone. He kept the llama.", hp(100, "scale", 1.3)));
    }
}
