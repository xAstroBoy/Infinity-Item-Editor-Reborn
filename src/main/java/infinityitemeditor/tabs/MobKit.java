package infinityitemeditor.tabs;

import infinityitemeditor.InfinityItemEditor;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Properties;
import java.util.StringJoiner;

/**
 * The building blocks of the mobs in the Custom Mobs tab: names, stats, gear, heads and trades, all as SNBT text.
 * Names, lore and texts go into double quotes as they are, so they can't hold double quotes or backslashes.
 */
final class MobKit {
    private MobKit() {
    }

    /**
     * @param name  the name as an SNBT text
     * @param icon  a name in mob_heads.properties, or an item's after a # ("#tnt"), to show as the egg's icon; null for the normal egg
     * @param lore  what's special about it
     * @param note  a second line of lore in gold, or null
     * @param nbt   entity data, without id, name and braces
     */
    record Mob(String entity, String plainName, String name, String icon, String lore, String note, String nbt) {
        /**
         * The item it comes on. Never a spawner: TotalFreedom deletes every item with block entity data.
         */
        String egg() {
            return entity.equals("armor_stand") ? entity : entity + "_spawn_egg";
        }

        Mob note(String note) {
            return new Mob(entity, plainName, name, icon, lore, note, nbt);
        }

        Mob icon(String icon) {
            return new Mob(entity, plainName, name, icon, lore, note, nbt);
        }

        String components() {
            String data = MobTuning.tune("{id:\"minecraft:" + entity + "\",CustomName:" + name + ",PersistenceRequired:1b" + (nbt.isEmpty() ? "" : "," + nbt) + "}");
            StringJoiner lines = new StringJoiner(",", ",\"minecraft:lore\":[", "]").add(line(lore, "gray"));
            if (note != null) lines.add(line(note, "gold"));
            if (nbt.contains("Passengers:[")) lines.add(line(RIDERS_NOTE, "yellow"));
            String model = icon == null ? "" : icon.startsWith("#") ? ",\"minecraft:item_model\":\"minecraft:" + icon.substring(1) + "\""
                    : ",\"minecraft:item_model\":\"minecraft:player_head\"," + profile(icon);
            return "{\"minecraft:custom_name\":" + name + lines + model + ",\"minecraft:entity_data\":" + data + "}";
        }

        private static String line(String text, String color) {
            return "{text:\"" + text + "\",color:\"" + color + "\",italic:0b}";
        }
    }

    /** Colors for {@link #text}: every color of the rainbow. */
    static final String RAINBOW = "#FF5555,#FFAA00,#FFFF55,#55FF55,#55FFFF,#5599FF,#FF55FF";

    /** A mob whose name fades through the colors ("#RRGGBB,#RRGGBB…") and always shows. */
    static Mob mob(String entity, String icon, String name, String colors, String lore, String... nbt) {
        List<String> all = new ArrayList<>(List.of("CustomNameVisible:1b"));
        all.addAll(List.of(nbt));
        return new Mob(entity, name, text(name, colors, true), icon, lore, null, String.join(",", all));
    }

    /** A text that fades through the colors, one color per letter, with a dark shadow of the first one. */
    static String text(String text, String colors, boolean bold) {
        String[] parts = colors.split(",");
        int[] stops = new int[parts.length];
        for (int i = 0; i < parts.length; i++) stops[i] = Integer.parseInt(parts[i].substring(1), 16);
        int[] letters = text.codePoints().toArray();
        int shadow = 0xFF000000 | mix(0, stops[0], 0.28f);
        String style = ",italic:0b" + (bold ? ",bold:1b" : "") + ",shadow_color:" + shadow;
        if (stops.length == 1) return "{text:\"" + text + "\",color:\"" + parts[0] + "\"" + style + "}";
        StringJoiner extra = new StringJoiner(",", "extra:[", "]");
        for (int i = 0; i < letters.length; i++) {
            float at = letters.length == 1 ? 0 : (float) i / (letters.length - 1) * (stops.length - 1);
            int from = Math.min((int) at, stops.length - 2);
            extra.add("{text:\"" + Character.toString(letters[i]) + "\",color:\"" + String.format("#%06X", mix(stops[from], stops[from + 1], at - from)) + "\"}");
        }
        return "{text:\"\"" + style + "," + extra + "}";
    }

    private static int mix(int from, int to, float at) {
        int out = 0;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int a = from >> shift & 255, b = to >> shift & 255;
            out |= Math.round(a + (b - a) * at) << shift;
        }
        return out;
    }

    // Stats

    /** Full health, and pairs of an attribute and its base value. */
    static String hp(int health, Object... stats) {
        Object[] all = new Object[stats.length + 2];
        all[0] = "max_health";
        all[1] = health;
        System.arraycopy(stats, 0, all, 2, stats.length);
        return "Health:" + health + ".0f," + stats(all);
    }

    /** Pairs of an attribute and its base value. */
    static String stats(Object... pairs) {
        StringJoiner out = new StringJoiner(",", "attributes:[", "]");
        for (int i = 0; i < pairs.length; i += 2) {
            out.add("{id:\"minecraft:" + pairs[i] + "\",base:" + ((Number) pairs[i + 1]).doubleValue() + "d}");
        }
        return out.toString();
    }

    /** Pairs of an effect and its level minus one, forever and without particles. */
    static String effects(Object... pairs) {
        return "active_effects:" + effectList(-1, pairs);
    }

    static String effectList(int ticks, Object... pairs) {
        StringJoiner out = new StringJoiner(",", "[", "]");
        for (int i = 0; i < pairs.length; i += 2) {
            out.add("{id:\"minecraft:" + pairs[i] + "\",amplifier:" + pairs[i + 1] + "b,duration:" + ticks + (ticks < 0 ? ",show_particles:0b" : "") + "}");
        }
        return out.toString();
    }

    // Gear

    /** Pairs of a slot and an item; without an item the slot stays empty. Nothing of it drops. */
    static String gear(String... pairs) {
        StringJoiner items = new StringJoiner(",", "equipment:{", "}"), chances = new StringJoiner(",", "drop_chances:{", "}");
        for (int i = 0; i < pairs.length; i += 2) {
            if (pairs[i + 1] == null) continue;
            items.add(pairs[i] + ":" + pairs[i + 1]);
            chances.add(pairs[i] + ":0.0f");
        }
        return items + "," + chances;
    }

    /**
     * A whole outfit.
     *
     * @param head a name in mob_heads.properties
     * @param suit chestplate, leggings and boots: {@link #plate} or {@link #cloth}; empty for none
     */
    static String dress(String head, String mainhand, String offhand, String... suit) {
        String[] body = suit.length == 0 ? new String[3] : suit;
        return gear("head", head(head), "mainhand", mainhand, "offhand", offhand, "chest", body[0], "legs", body[1], "feet", body[2]);
    }

    /** Armor of a material ("diamond"), with a trim if it has a pattern. */
    static String[] plate(String material, String pattern, String trim) {
        String extra = pattern == null ? GLINT : trim(pattern, trim);
        return new String[]{item(material + "_chestplate", extra), item(material + "_leggings", extra), item(material + "_boots", extra)};
    }

    /** Dyed leather. */
    static String[] cloth(int chest, int legs, int feet) {
        return new String[]{dyed("leather_chestplate", chest), dyed("leather_leggings", legs), dyed("leather_boots", feet)};
    }

    static String trim(String pattern, String material) {
        return "\"minecraft:trim\":{pattern:\"minecraft:" + pattern + "\",material:\"minecraft:" + material + "\"}";
    }

    static String item(String id, String... components) {
        return items(1, id, components);
    }

    static String items(int count, String id, String... components) {
        return "{id:\"minecraft:" + id + "\",count:" + count + (components.length == 0 ? "" : ",components:{" + String.join(",", components) + "}") + "}";
    }

    static String dyed(String id, int rgb, String... more) {
        List<String> all = new ArrayList<>(List.of("\"minecraft:dyed_color\":" + rgb));
        all.addAll(List.of(more));
        return item(id, all.toArray(String[]::new));
    }

    static String enchanted(Object... pairs) {
        return levels("enchantments", pairs);
    }

    /** What an enchanted book holds. */
    static String stored(Object... pairs) {
        return levels("stored_enchantments", pairs);
    }

    private static String levels(String component, Object... pairs) {
        StringJoiner out = new StringJoiner(",", "\"minecraft:" + component + "\":{", "}");
        for (int i = 0; i < pairs.length; i += 2) out.add("\"minecraft:" + pairs[i] + "\":" + pairs[i + 1]);
        return out.toString();
    }

    /**
     * Makes an item in a mob's hand save it: it heals by 512, leaves the ground and comes down faster and stronger.
     * It takes one item each time, so a stack is that many lives. Harming heals the undead.
     */
    static String secondLife(boolean undead) {
        return secondLife(undead, false, false);
    }

    /**
     * @param shield whether it also gets 512 absorption
     * @param blink  whether it comes back somewhere else, up to 8 blocks away
     */
    static String secondLife(boolean undead, boolean shield, boolean blink) {
        return "\"minecraft:death_protection\":{death_effects:[{type:\"minecraft:apply_effects\",effects:[{id:\"minecraft:instant_" + (undead ? "damage" : "health")
                + "\",amplifier:7b,duration:1},{id:\"minecraft:levitation\",amplifier:2b,duration:30},{id:\"minecraft:speed\",amplifier:2b,duration:300},"
                + "{id:\"minecraft:strength\",amplifier:1b,duration:300},{id:\"minecraft:fire_resistance\",duration:800}"
                + (shield ? ",{id:\"minecraft:absorption\",amplifier:127b,duration:2400}" : "") + "]},"
                + (blink ? "{type:\"minecraft:teleport_randomly\",diameter:16.0f}," : "")
                + "{type:\"minecraft:play_sound\",sound:\"minecraft:item.totem.use\"}]}";
    }

    /** A stack for the off hand that brings its mob back once for each item. */
    static String lives(int lives, String item, boolean undead, String... more) {
        List<String> all = new ArrayList<>(List.of(secondLife(undead), GLINT));
        all.addAll(List.of(more));
        return items(lives, item, all.toArray(String[]::new));
    }

    /** The most lives one stack can hold; more than 64 needs the item to allow it. */
    static final int MAX_LIVES = 99;
    static final String STACK_99 = "\"minecraft:max_stack_size\":" + MAX_LIVES;
    static final String GLINT = "\"minecraft:enchantment_glint_override\":1b";
    static final String SADDLE = item("saddle");
    /** Freezes the water under a mob, a horse as well. Frost Walker does nothing on horse armor, it only works on the feet. */
    static final String ICE_BOOTS = item("leather_boots", enchanted("frost_walker", 2));

    // Heads

    private static final Properties HEADS = loadHeads();

    private static Properties loadHeads() {
        Properties out = new Properties();
        try (InputStream in = MobKit.class.getResourceAsStream("/assets/infinityitemeditor/mob_heads.properties")) {
            if (in != null) out.load(new InputStreamReader(in, StandardCharsets.UTF_8));
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Can't read the mob heads", e);
        }
        return out;
    }

    static String head(String name) {
        return item("player_head", profile(name));
    }

    /** @param name a name in mob_heads.properties, or a player's name after an @ for the skin they wear now */
    private static String profile(String name) {
        if (name.startsWith("@")) return "\"minecraft:profile\":{name:\"" + name.substring(1) + "\"}";
        String hash = HEADS.getProperty(name);
        if (hash == null) throw new IllegalArgumentException("No head called " + name);
        String json = "{\"textures\":{\"SKIN\":{\"url\":\"http://textures.minecraft.net/texture/" + hash + "\"}}}";
        return "\"minecraft:profile\":{properties:[{name:\"textures\",value:\""
                + Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8)) + "\"}]}";
    }

    // Riders. An egg clicked on the ground leaves them out; one clicked on a spawner block hands it everything.

    static final String RIDERS_NOTE = "Click a spawner block with it for the riders. On the ground you get the mount.";

    static String riders(String... riders) {
        return "Passengers:[" + String.join(",", riders) + "]";
    }

    static String rider(String entity, String... nbt) {
        return "{id:\"minecraft:" + entity + "\",PersistenceRequired:1b" + (nbt.length == 0 ? "" : "," + String.join(",", nbt)) + "}";
    }

    /** The mobs on top of each other, the first one at the bottom. */
    static String tower(List<String> riders) {
        String top = "";
        for (int i = riders.size() - 1; i >= 0; i--) {
            String rider = riders.get(i);
            top = "Passengers:[" + (top.isEmpty() ? rider : rider.substring(0, rider.length() - 1) + "," + top + "}") + "]";
        }
        return top;
    }

    // Shops

    /** A villager with its own trades that never sell out. It stays where it is and can't be hurt outside creative mode. */
    static Mob shop(String head, String name, String colors, String lore, String biome, String profession, String... trades) {
        return mob("villager", head, name, colors, lore,
                "VillagerData:{type:\"minecraft:" + biome + "\",profession:\"minecraft:" + profession + "\",level:5}",
                "VillagerDataFinalized:1b,Xp:250,Invulnerable:1b", hp(100, "movement_speed", 0, "knockback_resistance", 1),
                gear("head", head(head)), offers(trades));
    }

    /** As {@link #shop}, but a wandering trader. */
    static Mob trader(String head, String name, String colors, String lore, String... trades) {
        return mob("wandering_trader", head, name, colors, lore, "DespawnDelay:0,Invulnerable:1b",
                hp(100, "movement_speed", 0, "knockback_resistance", 1), gear("head", head(head)), offers(trades));
    }

    private static String offers(String... trades) {
        return "Offers:{Recipes:[" + String.join(",", trades) + "]}";
    }

    /** @param price "3 emerald", or "3 emerald + 1 diamond" */
    static String sell(String price, String item) {
        String[] costs = price.split(" \\+ ");
        return "{buy:" + cost(costs[0]) + (costs.length > 1 ? ",buyB:" + cost(costs[1]) : "") + ",sell:" + item
                + ",maxUses:999999,rewardExp:0b,xp:0,priceMultiplier:0.0f}";
    }

    private static String cost(String cost) {
        String[] parts = cost.split(" ");
        return "{id:\"minecraft:" + parts[1] + "\",count:" + parts[0] + "}";
    }

    /** A named item with a line of lore. */
    static String good(int count, String id, String name, String colors, String lore, String... components) {
        List<String> all = new ArrayList<>(List.of("\"minecraft:custom_name\":" + text(name, colors, false),
                "\"minecraft:lore\":[{text:\"" + lore + "\",color:\"gray\",italic:0b}]"));
        all.addAll(List.of(components));
        return items(count, id, all.toArray(String[]::new));
    }

    /** A head to wear. */
    static String hat(String head, String name, String colors) {
        return item("player_head", profile(head), "\"minecraft:custom_name\":" + text(name, colors, false));
    }

    /** Makes an item edible at any time. Pairs of an effect and its level minus one. */
    static String snack(int nutrition, int seconds, Object... effects) {
        String food = "\"minecraft:food\":{nutrition:" + nutrition + ",saturation:" + nutrition + ".0f,can_always_eat:1b},\"minecraft:consumable\":{consume_seconds:0.8f";
        return food + (effects.length == 0 ? "" : ",on_consume_effects:[{type:\"minecraft:apply_effects\",effects:" + effectList(seconds * 20, effects) + "}]") + "}";
    }

    /** What's in a potion or on a tipped arrow. */
    static String brew(int rgb, int seconds, Object... effects) {
        return "\"minecraft:potion_contents\":{custom_color:" + rgb + ",custom_effects:" + effectList(seconds * 20, effects) + "}";
    }

    /** Modifiers of an item: a slot, then pairs of an attribute and what's added to it. */
    static String modifiers(String slot, Object... pairs) {
        StringJoiner out = new StringJoiner(",", "\"minecraft:attribute_modifiers\":[", "]");
        for (int i = 0; i < pairs.length; i += 2) {
            out.add("{type:\"minecraft:" + pairs[i] + "\",id:\"infinityitemeditor:" + slot + "_" + pairs[i] + "\",amount:" + ((Number) pairs[i + 1]).doubleValue()
                    + "d,operation:\"add_value\",slot:\"" + slot + "\"}");
        }
        return out.toString();
    }

    /** A firework rocket's stars, one per color. */
    static String rocket(int flight, String shape, int... colors) {
        StringJoiner out = new StringJoiner(",", "\"minecraft:fireworks\":{flight_duration:" + flight + "b,explosions:[", "]}");
        for (int color : colors) out.add("{shape:\"" + shape + "\",colors:[I;" + color + "],has_trail:1b,has_twinkle:1b}");
        return out.toString();
    }
}
