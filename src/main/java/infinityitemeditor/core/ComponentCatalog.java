package infinityitemeditor.core;

import com.mojang.serialization.DataResult;
import infinityitemeditor.compat.VersionData;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every data component of the game, grouped by what it does, with a plain name, a one-line
 * description and a working starting value. Components the list does not name (added by a later
 * game version or another mod) are still listed, under "Other", so none is ever missing.
 */
public final class ComponentCatalog {
    public record Entry(DataComponentType<?> type, String category, String name, String description, List<String> templates) {
        public String id() {
            return ItemData.componentId(type).toString();
        }
    }

    public static final String OTHER = "Other";

    /** Shapes tried, in order, for a component the list gives no starting value. */
    private static final String[] GUESSES = {"{}", "[]", "0", "0.0f", "1b", "\"\"", "\"white\"", "\"red\"",
            "\"minecraft:temperate\"", "\"minecraft:classic\""};

    private static final Map<DataComponentType<?>, Entry> BY_TYPE = new IdentityHashMap<>();
    private static final List<Entry> CURATED = new ArrayList<>();

    private ComponentCatalog() {
    }

    private static void add(DataComponentType<?> type, String category, String name, String description, String... templates) {
        Entry entry = new Entry(type, category, name, description, List.of(templates));
        CURATED.add(entry);
        BY_TYPE.put(type, entry);
    }

    static {
        String use = "Use & food";
        add(DataComponents.FOOD, use, "Edible", "Can be eaten: hunger and saturation it restores (also makes it consumable).",
                "{nutrition:4,saturation:2.4f,can_always_eat:1b}");
        add(DataComponents.CONSUMABLE, use, "Consumable", "Eaten or drunk on use: time, animation, sound and effects applied.",
                "{consume_seconds:1.6f,animation:\"eat\",sound:\"minecraft:entity.generic.eat\",has_consume_particles:1b,on_consume_effects:[]}",
                "{consume_seconds:1.6f,animation:\"eat\"}");
        add(DataComponents.USE_REMAINDER, use, "Leaves behind", "The item left in hand after it is used up (like a bowl after stew).",
                "{id:\"minecraft:bowl\",count:1}", "{id:\"minecraft:bowl\"}");
        add(DataComponents.USE_COOLDOWN, use, "Use cooldown", "Seconds before it can be used again, and the shared cooldown group.",
                "{seconds:1.0f}");
        add(DataComponents.USE_EFFECTS, use, "Use effects", "How using it affects the player (sprinting, slowdown while using).");
        add(DataComponents.VILLAGER_FOOD, use, "Villager food", "Villagers pick it up and eat it to breed.");

        String combat = "Combat";
        add(DataComponents.WEAPON, combat, "Weapon", "Durability lost per hit and how long it disables a shield.",
                "{item_damage_per_attack:1,disable_blocking_for_seconds:0.0f}");
        add(DataComponents.BLOCKS_ATTACKS, combat, "Blocks attacks", "Works as a shield: blocks damage while held up.",
                "{block_delay_seconds:0.25f,disable_cooldown_scale:1.0f,damage_reductions:[{base:0.0f,factor:1.0f,horizontal_blocking_angle:90.0f}],item_damage:{threshold:3.0f,base:1.0f,factor:1.0f},block_sound:\"minecraft:item.shield.block\",disabled_sound:\"minecraft:item.shield.break\"}",
                "{}");
        add(DataComponents.ATTACK_RANGE, combat, "Attack range", "How far (and how close) it can hit.");
        add(DataComponents.PIERCING_WEAPON, combat, "Piercing weapon", "A spear-like jab that hits everything in a line.");
        add(DataComponents.KINETIC_WEAPON, combat, "Kinetic weapon", "A charge attack whose damage grows with speed.");
        add(DataComponents.MINIMUM_ATTACK_CHARGE, combat, "Minimum attack charge", "How charged the attack must be before it hits (0 to 1).",
                "0.5f");
        add(DataComponents.DAMAGE_TYPE, combat, "Damage type", "The kind of damage its hits deal.",
                "\"minecraft:generic\"", "\"minecraft:player_attack\"");
        add(DataComponents.ATTACK_ANIMATION, combat, "Attack animation", "The swing played when attacking with it.");
        add(DataComponents.INTERACT_ANIMATION, combat, "Interact animation", "The swing played when using it on something.");
        add(DataComponents.DEATH_PROTECTION, combat, "Totem protection", "Saves the holder from death, like a totem, with effects.",
                "{death_effects:[{type:\"minecraft:clear_all_effects\"},{type:\"minecraft:apply_effects\",effects:[{id:\"minecraft:regeneration\",duration:900,amplifier:1},{id:\"minecraft:absorption\",duration:100,amplifier:1},{id:\"minecraft:fire_resistance\",duration:800}]}]}",
                "{death_effects:[]}");
        add(DataComponents.ATTRIBUTE_MODIFIERS, combat, "Attributes", "Attack damage, speed, armor, health, reach, scale... any attribute, any slot.",
                "[]", "{modifiers:[]}");

        String tools = "Tools & durability";
        add(DataComponents.TOOL, tools, "Tool", "Mining speed for blocks, which blocks drop, durability per block.",
                "{rules:[{blocks:\"#minecraft:mineable/pickaxe\",speed:8.0f,correct_for_drops:1b}],default_mining_speed:1.0f,damage_per_block:1}",
                "{rules:[],default_mining_speed:1.0f,damage_per_block:1}");
        add(DataComponents.MAX_DAMAGE, tools, "Max durability", "How many uses it has before it breaks.", "100");
        add(DataComponents.DAMAGE, tools, "Damage", "Uses already taken from its durability.", "0");
        add(DataComponents.UNBREAKABLE, tools, "Unbreakable", "Never loses durability.", "{}");
        add(DataComponents.BREAK_SOUND, tools, "Break sound", "The sound when it breaks.", "\"minecraft:entity.item.break\"");
        add(DataComponents.MAX_STACK_SIZE, tools, "Max stack size", "How many fit in one slot (1 to 99; items with durability: 1).", "64", "1");

        String gear = "Equipment & movement";
        add(DataComponents.EQUIPPABLE, gear, "Wearable", "Can be worn in a slot, with its model, sound and options.",
                "{slot:\"head\"}");
        add(DataComponents.GLIDER, gear, "Glider", "Glides like an elytra when worn.", "{}");
        add(DataComponents.DAMAGE_RESISTANT, gear, "Damage resistant", "The dropped item survives a damage type (fire, lava, explosions...).",
                "{types:\"#minecraft:is_fire\"}");
        add(DataComponents.MOB_VISIBILITY, gear, "Mob visibility", "How easily mobs notice the wearer.");
        add(DataComponents.TRIM, gear, "Armor trim", "Trim pattern and material on armor.",
                "{pattern:\"minecraft:coast\",material:\"minecraft:diamond\"}");
        add(DataComponents.DYED_COLOR, gear, "Dye color", "Leather-style dye color (also tints maps here).", "{rgb:16711680}", "16711680");

        String enchant = "Enchanting & repair";
        add(DataComponents.ENCHANTMENTS, enchant, "Enchantments", "Any enchantment, any level.", "{}");
        add(DataComponents.STORED_ENCHANTMENTS, enchant, "Stored enchantments", "Enchantments held like an enchanted book.", "{}");
        add(DataComponents.ENCHANTABLE, enchant, "Enchantable", "Can be enchanted at a table; the value is how good the offers are.",
                "{value:15}");
        add(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, enchant, "Glint", "Forces the enchantment shine on or off.", "1b");
        add(DataComponents.REPAIRABLE, enchant, "Repairable", "Items that repair it in an anvil.",
                "{items:\"minecraft:diamond\"}");
        add(DataComponents.REPAIR_COST, enchant, "Repair cost", "Extra levels anvils charge for it.", "0");

        String looks = "Looks & tooltip";
        add(DataComponents.CUSTOM_NAME, looks, "Custom name", "The name, as renamed in an anvil.", "\"Item\"");
        add(DataComponents.ITEM_NAME, looks, "Item name", "The item's base name (not italic, cannot be renamed away).", "\"Item\"");
        add(DataComponents.LORE, looks, "Lore", "Extra tooltip lines.", "[]");
        add(DataComponents.RARITY, looks, "Rarity", "Name color: common, uncommon, rare or epic.", "\"epic\"");
        add(DataComponents.ITEM_MODEL, looks, "Item model", "Looks like another item (or a resource pack model).", "\"minecraft:diamond\"");
        add(DataComponents.CUSTOM_MODEL_DATA, looks, "Custom model data", "Numbers, flags, strings and colors resource packs read.",
                "{floats:[1.0f]}");
        add(DataComponents.TOOLTIP_DISPLAY, looks, "Hide tooltip parts", "Hide the whole tooltip or chosen lines of it.", "{}");
        add(DataComponents.TOOLTIP_STYLE, looks, "Tooltip style", "A custom tooltip background from a resource pack.", "\"minecraft:diamond\"");

        String text = "Text & books";
        add(DataComponents.WRITABLE_BOOK_CONTENT, text, "Book & quill pages", "Pages of an unsigned book.", "{pages:[]}");
        add(DataComponents.WRITTEN_BOOK_CONTENT, text, "Written book", "Title, author and pages of a signed book.",
                "{title:\"Book\",author:\"\",pages:[]}");
        add(DataComponents.SIGN_TEXT_FRONT, text, "Sign front text", "Lines on the front of a sign.",
                "{messages:[\"\",\"\",\"\",\"\"],color:\"black\",has_glowing_text:0b}", "{messages:[\"\",\"\",\"\",\"\"]}");
        add(DataComponents.SIGN_TEXT_BACK, text, "Sign back text", "Lines on the back of a sign.",
                "{messages:[\"\",\"\",\"\",\"\"],color:\"black\",has_glowing_text:0b}", "{messages:[\"\",\"\",\"\",\"\"]}");

        String storage = "Containers & storage";
        add(DataComponents.CONTAINER, storage, "Contents", "Items inside (shulker boxes, chests, pots...).", "[]");
        add(DataComponents.BUNDLE_CONTENTS, storage, "Bundle contents", "Items inside a bundle.", "[]");
        add(DataComponents.CONTAINER_LOOT, storage, "Loot table", "Loot generated when the container is first opened.",
                "{loot_table:\"minecraft:chests/simple_dungeon\"}");
        add(DataComponents.LOCK, storage, "Lock", "Only opens for a player holding a matching item.", "{}");
        add(DataComponents.BEES, storage, "Bees", "Bees inside a hive or nest.", "[]");
        add(DataComponents.POT_DECORATIONS, storage, "Pot sherds", "The four faces of a decorated pot.",
                "[\"minecraft:brick\",\"minecraft:brick\",\"minecraft:brick\",\"minecraft:brick\"]");
        add(DataComponents.SULFUR_CUBE_CONTENT, storage, "Sulfur cube content", "What a sulfur cube holds.",
                "{id:\"minecraft:stone\",count:1}", "{id:\"minecraft:stone\"}", "\"minecraft:stone\"");

        String potions = "Projectiles & potions";
        add(DataComponents.POTION_CONTENTS, potions, "Potion", "Potion type, color and custom effects.", "{}");
        add(DataComponents.POTION_DURATION_SCALE, potions, "Potion duration scale", "Multiplies the length of its effects.", "1.0f");
        add(DataComponents.SUSPICIOUS_STEW_EFFECTS, potions, "Stew effects", "Effects of suspicious stew.", "[]");
        add(DataComponents.OMINOUS_BOTTLE_AMPLIFIER, potions, "Ominous level", "Bad Omen level of an ominous bottle (0 to 4).", "0");
        add(DataComponents.CHARGED_PROJECTILES, potions, "Loaded projectiles", "What a crossbow is loaded with.",
                "[{id:\"minecraft:arrow\",count:1}]", "[]");
        add(DataComponents.INTANGIBLE_PROJECTILE, potions, "Intangible projectile", "Shot arrows cannot be picked up.", "{}");
        add(DataComponents.FIREWORKS, potions, "Firework rocket", "Flight duration and explosions.", "{flight_duration:1b,explosions:[]}");
        add(DataComponents.FIREWORK_EXPLOSION, potions, "Firework star", "One explosion: shape, colors, fade, trail, twinkle.",
                "{shape:\"small_ball\",colors:[I;16711680]}");

        String blocks = "Blocks & placement";
        add(DataComponents.CAN_PLACE_ON, blocks, "Can place on", "Blocks it can be placed on in adventure mode.", "[]", "{blocks:[]}");
        add(DataComponents.CAN_BREAK, blocks, "Can break", "Blocks it can break in adventure mode.", "[]", "{blocks:[]}");
        add(DataComponents.BLOCK_STATE, blocks, "Block state", "Block properties when placed (facing, age, lit...).", "{}");
        add(DataComponents.BLOCK_ENTITY_DATA, blocks, "Block entity data", "Data the placed block starts with.",
                "{id:\"minecraft:chest\"}");
        add(DataComponents.BLOCK_TRANSFORMER, blocks, "Block transformer", "Using it on a block changes the block: like a shovel (paths), axe (stripping) or hoe (farmland).",
                "\"minecraft:shovel\"", "\"minecraft:axe\"", "\"minecraft:hoe\"");
        if (VersionData.DISPENSE_BEHAVIOR != null) {
            add(VersionData.DISPENSE_BEHAVIOR, blocks, "Dispenser behavior", "What a dispenser does with it: light it as TNT, place it, shoot it, wear it, drop it...",
                    "\"minecraft:tnt\"", "[{type:\"minecraft:drop_item\"}]");
        }
        add(DataComponents.BANNER_PATTERNS, blocks, "Banner patterns", "Layers of a banner or shield.", "[]");
        add(DataComponents.BASE_COLOR, blocks, "Base color", "A shield's (or banner's) base color.", "\"white\"");
        add(DataComponents.WAXED, blocks, "Waxed", "Placed already waxed.", "{}");
        add(DataComponents.CUSHION_COLOR, blocks, "Cushion color", "Color of a cushion.", "\"white\"");

        String maps = "Maps & navigation";
        add(DataComponents.MAP_ID, maps, "Map id", "Which map it shows.", "0");
        add(DataComponents.MAP_DECORATIONS, maps, "Map markers", "Icons drawn on a map (banners, X marks...).", "{}");
        add(DataComponents.LODESTONE_TRACKER, maps, "Lodestone target", "Where a compass points.", "{tracked:0b}");

        String sound = "Music & sounds";
        add(DataComponents.JUKEBOX_PLAYABLE, sound, "Music disc", "Plays a song in a jukebox.", "\"minecraft:cat\"", "{song:\"minecraft:cat\"}");
        add(DataComponents.INSTRUMENT, sound, "Goat horn sound", "The horn's sound and range.", "\"minecraft:ponder_goat_horn\"");
        add(DataComponents.NOTE_BLOCK_SOUND, sound, "Note block sound", "Sound a head plays on a note block.", "\"minecraft:entity.pig.ambient\"");

        String craft = "Crafting & trading";
        add(DataComponents.PROVIDES_TRIM_MATERIAL, craft, "Trim material", "Works as a trim material in a smithing table.", "\"minecraft:diamond\"");
        add(DataComponents.PROVIDES_BANNER_PATTERNS, craft, "Banner pattern item", "Unlocks banner patterns in the loom.",
                "\"#minecraft:pattern_item/flower\"");
        add(DataComponents.PROVIDES_POTTERY_PATTERN, craft, "Pottery pattern", "Pattern it gives a decorated pot.", "\"minecraft:angler\"");
        add(DataComponents.RECIPES, craft, "Knowledge book recipes", "Recipes unlocked on use.", "[\"minecraft:diamond_sword\"]");

        String fuel = "Fuel & farming";
        add(DataComponents.COOKING_FUEL, fuel, "Furnace fuel", "Burns in furnaces.");
        add(DataComponents.BREWING_FUEL, fuel, "Brewing fuel", "Powers a brewing stand.");
        add(DataComponents.COMPOSTABLE, fuel, "Compostable", "Can go in a composter.");

        String entity = "Entity & mob data";
        add(DataComponents.ENTITY_DATA, entity, "Entity data", "Data of the entity it spawns or places.", "{id:\"minecraft:pig\"}");
        add(DataComponents.BUCKET_ENTITY_DATA, entity, "Bucket entity data", "Data of the mob in a bucket.", "{}");
        add(DataComponents.PROFILE, entity, "Player head skin", "Whose head it is.", "{name:\"Steve\"}", "\"Steve\"");

        String variants = "Entity variants";
        add(DataComponents.VILLAGER_VARIANT, variants, "Villager type", "", "\"minecraft:plains\"");
        add(DataComponents.WOLF_VARIANT, variants, "Wolf variant", "", "\"minecraft:pale\"");
        add(DataComponents.WOLF_SOUND_VARIANT, variants, "Wolf sound", "", "\"minecraft:classic\"");
        add(DataComponents.WOLF_COLLAR, variants, "Wolf collar", "", "\"red\"");
        add(DataComponents.FOX_VARIANT, variants, "Fox variant", "", "\"red\"");
        add(DataComponents.SALMON_SIZE, variants, "Salmon size", "", "\"medium\"");
        add(DataComponents.PARROT_VARIANT, variants, "Parrot variant", "", "\"red_blue\"");
        add(DataComponents.TROPICAL_FISH_PATTERN, variants, "Tropical fish pattern", "", "\"kob\"");
        add(DataComponents.TROPICAL_FISH_BASE_COLOR, variants, "Tropical fish color", "", "\"white\"");
        add(DataComponents.TROPICAL_FISH_PATTERN_COLOR, variants, "Tropical fish pattern color", "", "\"white\"");
        add(DataComponents.MOOSHROOM_VARIANT, variants, "Mooshroom variant", "", "\"red\"");
        add(DataComponents.RABBIT_VARIANT, variants, "Rabbit variant", "", "\"brown\"");
        add(DataComponents.PIG_VARIANT, variants, "Pig variant", "", "\"minecraft:temperate\"");
        add(DataComponents.PIG_SOUND_VARIANT, variants, "Pig sound", "", "\"minecraft:classic\"");
        add(DataComponents.COW_VARIANT, variants, "Cow variant", "", "\"minecraft:temperate\"");
        add(DataComponents.COW_SOUND_VARIANT, variants, "Cow sound", "", "\"minecraft:classic\"");
        add(DataComponents.CHICKEN_VARIANT, variants, "Chicken variant", "", "\"minecraft:temperate\"");
        add(DataComponents.CHICKEN_SOUND_VARIANT, variants, "Chicken sound", "", "\"minecraft:classic\"");
        add(DataComponents.ZOMBIE_NAUTILUS_VARIANT, variants, "Zombie nautilus variant", "", "\"minecraft:temperate\"");
        add(DataComponents.FROG_VARIANT, variants, "Frog variant", "", "\"minecraft:temperate\"");
        add(DataComponents.HORSE_VARIANT, variants, "Horse color", "", "\"white\"");
        add(DataComponents.PAINTING_VARIANT, variants, "Painting", "", "\"minecraft:kebab\"");
        add(DataComponents.LLAMA_VARIANT, variants, "Llama color", "", "\"creamy\"");
        add(DataComponents.AXOLOTL_VARIANT, variants, "Axolotl color", "", "\"lucy\"");
        add(DataComponents.CAT_VARIANT, variants, "Cat variant", "", "\"minecraft:tabby\"");
        add(DataComponents.CAT_SOUND_VARIANT, variants, "Cat sound", "", "\"minecraft:classic\"");
        add(DataComponents.CAT_COLLAR, variants, "Cat collar", "", "\"red\"");
        add(DataComponents.SHEEP_COLOR, variants, "Sheep color", "", "\"white\"");
        add(DataComponents.SHULKER_COLOR, variants, "Shulker color", "", "\"purple\"");

        String misc = "Misc";
        add(DataComponents.CUSTOM_DATA, misc, "Custom data", "Free-form NBT for datapacks and plugins.", "{}");
        add(DataComponents.DEBUG_STICK_STATE, misc, "Debug stick state", "Which property the debug stick edits per block.", "{}");
        add(DataComponents.DYE, misc, "Dye", "Works as a dye of this color.", "\"white\"");
    }

    /** Every persistent component, curated ones first in their order, then the rest under "Other". */
    public static List<Entry> all() {
        List<Entry> out = new ArrayList<>();
        List<DataComponentType<?>> persistent = ItemData.persistentComponentTypes();
        for (Entry e : CURATED) if (persistent.contains(e.type())) out.add(e);
        for (DataComponentType<?> type : persistent) {
            if (!BY_TYPE.containsKey(type)) {
                out.add(new Entry(type, OTHER, ItemData.componentId(type).toString(), "", List.of()));
            }
        }
        return out;
    }

    /** The categories in display order. */
    public static List<String> categories() {
        Map<String, Boolean> seen = new LinkedHashMap<>();
        for (Entry e : all()) seen.put(e.category(), true);
        return new ArrayList<>(seen.keySet());
    }

    public static @Nullable Entry of(DataComponentType<?> type) {
        return BY_TYPE.get(type);
    }

    /** The SNBT starting values to try for a component, curated first, then generic shapes. */
    public static List<String> startingValues(DataComponentType<?> type) {
        List<String> out = new ArrayList<>();
        Entry e = BY_TYPE.get(type);
        if (e != null) out.addAll(e.templates());
        // The documented defaults of the form: every required field filled.
        ComponentSchemas.Schema schema = ComponentSchemas.object(type);
        if (schema != null && !out.contains(schema.defaultSnbt())) out.add(schema.defaultSnbt());
        ComponentSchemas.Field value = ComponentSchemas.value(type);
        if (value != null && !out.contains(value.defaultSnbt())) out.add(value.defaultSnbt());
        for (String g : GUESSES) if (!out.contains(g)) out.add(g);
        return out;
    }

    /** The first starting value the component's codec accepts on this item, or null. */
    public static @Nullable String workingStart(ItemStack stack, DataComponentType<?> type) {
        for (String snbt : startingValues(type)) {
            if (ItemData.withComponentSnbt(stack, type, snbt).result().isPresent()) return snbt;
        }
        return null;
    }

    /**
     * Turns a component on with its starting value. "Edible" also makes the item consumable
     * (food alone does nothing in 26.x without the consumable component).
     */
    public static DataResult<ItemStack> enable(ItemStack stack, DataComponentType<?> type) {
        // Durability needs a stack of one: the game refuses an item both damageable and stackable.
        if (type == DataComponents.MAX_DAMAGE && stack.getMaxStackSize() > 1) {
            DataResult<ItemStack> single = ItemData.withComponentSnbt(stack, DataComponents.MAX_STACK_SIZE, "1");
            if (single.result().isPresent()) stack = single.result().get();
        }
        String start = workingStart(stack, type);
        if (start == null) {
            return DataResult.error(() -> "No starting value works for " + ItemData.componentId(type) + ": edit it in the form");
        }
        DataResult<ItemStack> result = ItemData.withComponentSnbt(stack, type, start);
        if (type == DataComponents.FOOD && result.result().isPresent() && !result.result().get().has(DataComponents.CONSUMABLE)) {
            ItemStack food = result.result().get();
            String consumable = workingStart(food, DataComponents.CONSUMABLE);
            if (consumable != null) result = ItemData.withComponentSnbt(food, DataComponents.CONSUMABLE, consumable);
        }
        return result;
    }
}
