package infinityitemeditor.tabs;

import java.util.List;

import static infinityitemeditor.tabs.MobKit.*;

/** Mounts with a trick of their own in the Custom Mobs tab. A player can steer every one of them. */
final class MobMounts {
    private MobMounts() {
    }

    private static final String CARROT = "Steer it with a carrot on a stick";
    private static final String FUNGUS = "Steer it with a warped fungus on a stick";

    static void add(List<Mob> out) {
        horses(out);
        camels(out);
        pigsAndStriders(out);
        flying(out);
        out.add(mob("nautilus", "bread", "Submarine Sandwich", "#FFB74D,#FFF59D,#66BB6A", "Twelve inches of pure underwater speed",
                hp(200, "movement_speed", 2.5, "scale", 1.3), gear("saddle", SADDLE, "body", item("golden_nautilus_armor", GLINT)))
                .note("Feed it pufferfish until it's tame, then ride it"));
    }

    private static void horses(List<Mob> out) {
        out.add(mob("horse", "unicorn", "Billion Dollar Unicorn", "#FF80AB,#B388FF,#80D8FF", "Valued at a billion. Never made a profit.",
                "Tame:1b,Variant:0", hp(200, "movement_speed", 0.5, "jump_strength", 1.3, "step_height", 1.5, "fall_damage_multiplier", 0), effects("glowing", 0),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xFF80D5, GLINT))));
        out.add(mob("horse", "crazy_frog", "Pogo Pony", "#76FF03,#FFEA00", "Boing. Boing. Boing. Please make it stop.",
                "Tame:1b,Variant:770", hp(120, "movement_speed", 0.4, "jump_strength", 1.3, "bounciness", 0.9, "air_drag_modifier", 0.5, "fall_damage_multiplier", 0),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0x76FF03))).note("Bounces off floors and walls"));
        out.add(mob("horse", "cone", "Neigh-kyo Drift", "#FF6D00,#FFFFFF,#FF6D00", "Steering is more of a suggestion",
                "Tame:1b,Variant:4", hp(120, "movement_speed", 0.4, "friction_modifier", 0.1, "air_drag_modifier", 0.3, "step_height", 1.5, "fall_damage_multiplier", 0),
                gear("saddle", SADDLE, "body", dyed("leather_horse_armor", 0xFF6D00))).note("Slides as if everything was ice"));
        out.add(mob("horse", "astronaut", "Houston, We Have a Horse", "#ECEFF1,#40C4FF,#1A237E", "One jump and you can see your house",
                "Tame:1b,Variant:1024", hp(150, "movement_speed", 0.35, "jump_strength", 3.5, "fall_damage_multiplier", 0),
                gear("saddle", SADDLE, "body", item("iron_horse_armor", GLINT))).note("Hold jump. Hold on."));
        out.add(mob("horse", "ghost", "Ghosted", "#FFFFFF,#90A4AE", "It left you on read. The armor stayed.",
                "Tame:1b,Variant:0", hp(150, "movement_speed", 0.45, "jump_strength", 1, "step_height", 1.5, "fall_damage_multiplier", 0), effects("invisibility", 0),
                gear("saddle", SADDLE, "body", item("diamond_horse_armor", GLINT))).note("Only its armor and saddle can be seen"));
        out.add(mob("horse", "baby", "Knee High Express", "#F8BBD0,#4FC3F7", "You're basically running on your knees",
                "Tame:1b,Variant:3", hp(80, "movement_speed", 0.7, "scale", 0.2, "step_height", 1.5, "jump_strength", 0.8, "fall_damage_multiplier", 0), gear("saddle", SADDLE)));
        out.add(mob("horse", "sloth", "Grumm", "#4DB6AC,#8D6E63", "The ceiling is also a road",
                "Tame:1b,Variant:1", hp(120, "movement_speed", 0.4, "jump_strength", 1, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note("Lives upside down"));
        out.add(mob("donkey", "swamp_ogre", "Are We There Yet?", "#90A4AE,#8BC34A", "And now? And now? And now?",
                "Tame:1b,ChestedHorse:1b", "Items:[{Slot:0b,id:\"minecraft:baked_potato\",count:64}]",
                hp(150, "movement_speed", 0.35, "jump_strength", 0.9, "step_height", 1.5, "fall_damage_multiplier", 0), gear("saddle", SADDLE)));
        out.add(mob("donkey", "ninja", "Donkey Parkour", "#212121,#FF1744", "Walls are just floors with an attitude",
                "Tame:1b", hp(120, "movement_speed", 0.45, "step_height", 10, "jump_strength", 1, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note("Walks up walls ten blocks high"));
        out.add(mob("mule", "cardboard_robot", "Two Mules and a Truck", "#D7A86E,#FFFFFF", "The truck is on the way. So is the other mule.",
                "Tame:1b,ChestedHorse:1b", "Items:[{Slot:0b,id:\"minecraft:red_bed\",count:1},{Slot:1b,id:\"minecraft:flower_pot\",count:3},{Slot:2b,id:\"minecraft:bookshelf\",count:12}]",
                hp(300, "movement_speed", 0.3, "scale", 2.5, "step_height", 2.5, "jump_strength", 0.9, "fall_damage_multiplier", 0), gear("saddle", SADDLE)));
        out.add(mob("skeleton_horse", "disco", "Disco Inferno", RAINBOW, "Burn, baby, burn. Already down to the bone.",
                "Tame:1b,HasVisualFire:1b", hp(150, "movement_speed", 0.45, "jump_strength", 1.1, "step_height", 1.5, "fall_damage_multiplier", 0), effects("glowing", 0, "fire_resistance", 0),
                gear("saddle", SADDLE)));
        out.add(mob("skeleton_horse", "diver", "Soggy Biscuit", "#4DD0E1,#FFE0B2", "Won one race. It was at the bottom of a lake.",
                "Tame:1b", hp(150, "movement_speed", 0.4, "water_movement_efficiency", 1, "step_height", 2, "jump_strength", 1, "fall_damage_multiplier", 0), gear("saddle", SADDLE))
                .note("Gallops along the sea floor"));
        out.add(mob("zombie_horse", "zombie_king", "Dead Fast", "#69F0AE,#1B5E20", "Being dead never slowed it down",
                "Tame:1b", hp(300, "movement_speed", 0.75, "jump_strength", 1, "step_height", 2, "fall_damage_multiplier", 0), effects("fire_resistance", 0), gear("saddle", SADDLE)));
    }

    private static void camels(List<Mob> out) {
        out.add(mob("camel", "knight", "Camel-lot", "#FFD54F,#B71C1C", "It's only a model. A very big one.",
                "Tame:1b", hp(600, "movement_speed", 0.2, "scale", 3.5, "step_height", 4, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note("Seats two and looks down on everyone"));
        out.add(mob("camel", "alarm_clock", "Hump Day Express", "#FFB300,#FF7043", "One dash and it's already Friday",
                "Tame:1b", hp(200, "movement_speed", 0.22, "jump_strength", 1, "step_height", 2, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note("Hold jump for a very long dash"));
    }

    private static void pigsAndStriders(List<Mob> out) {
        out.add(mob("pig", "vader", "Pork Vader", "#FF1744,#212121", "He finds your lack of carrots disturbing",
                "variant:\"minecraft:warm\"", hp(100, "movement_speed", 1.1, "step_height", 1.5, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note(CARROT));
        out.add(mob("pig", "godzilla", "Hogzilla", "#FF8A80,#33691E", "Tokyo ran out of breakfast",
                "variant:\"minecraft:cold\"", hp(1024, "movement_speed", 0.6, "scale", 4, "step_height", 4, "fall_damage_multiplier", 0), gear("saddle", SADDLE)).note(CARROT));
        out.add(mob("strider", "karen", "Karen of the Nether", "#FF1744,#FFD180", "Would like to speak to the piglin in charge",
                hp(150, "movement_speed", 0.7, "scale", 1.3, "step_height", 2), gear("saddle", SADDLE)).note(FUNGUS));
        out.add(mob("strider", "ghost_pepper", "Hot Wheels", "#FF3D00,#FFEA00", "Has legs. Nobody dares to tell it.",
                hp(60, "movement_speed", 1, "scale", 0.4, "step_height", 1.5), gear("saddle", SADDLE)).note(FUNGUS));
    }

    private static void flying(List<Mob> out) {
        out.add(mob("happy_ghast", "frying_pan", "Unidentified Frying Object", "#69F0AE,#CFD8DC,#D500F9", "We come in grease",
                hp(150, "flying_speed", 0.2, "scale", 0.8), effects("glowing", 0), gear("body", item("gray_harness"))));
        out.add(mob("happy_ghast", "penguin", "Titanic 2", "#FFFFFF,#90CAF9,#0D47A1", "Can't hit an iceberg up here. Probably.",
                hp(1024, "flying_speed", 0.08, "scale", 3), gear("body", item("white_harness"))).note("Big enough to build a dance floor on"));
        out.add(mob("happy_ghast", "duck", "Bath Toy", "#FFEB3B,#FF9800", "Squeaks when scared. So always.",
                hp(60, "flying_speed", 0.12, "scale", 0.25), gear("body", item("yellow_harness"))));
        out.add(mob("happy_ghast", "toilet", "Royal Flush Airways", "#FFFFFF,#8D6E63", "All seats are aisle seats. All seats are toilets.",
                hp(200, "flying_speed", 0.12, "scale", 0.6), gear("body", item("brown_harness"))));
    }
}
