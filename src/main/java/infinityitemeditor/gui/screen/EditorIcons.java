package infinityitemeditor.gui.screen;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.Map;

/** An item that stands for each editor, drawn on its button. */
final class EditorIcons {
    private static final Map<String, Item> ICONS = Map.ofEntries(
            Map.entry("gui.bindcommand", Items.CHAIN_COMMAND_BLOCK),
            Map.entry("gui.abilities", Items.NETHER_STAR),
            Map.entry("gui.components", Items.CRAFTING_TABLE),
            Map.entry("gui.nbt", Items.COMPARATOR),
            Map.entry("gui.nbtwindows", Items.ITEM_FRAME),
            Map.entry("gui.rawnbt", Items.PAPER),
            Map.entry("gui.jsoneditor", Items.BOOK),
            Map.entry("gui.iteminspector", Items.SPYGLASS),
            Map.entry("gui.customdata", Items.BARREL),
            Map.entry("gui.loreeditor", Items.WRITABLE_BOOK),
            Map.entry("gui.itemflag", Items.ENDER_EYE),
            Map.entry("gui.color", Items.BRUSH),
            Map.entry("gui.texteditor", Items.NAME_TAG),
            Map.entry("gui.itemname", Items.FEATHER),
            Map.entry("gui.tooltipstyle", Items.FLOWER_BANNER_PATTERN),
            Map.entry("gui.main.style", Items.PAINTING),
            Map.entry("gui.chatstyle", Items.INK_SAC),
            Map.entry("gui.headcollection", Items.SKELETON_SKULL),
            Map.entry("gui.itemspawner", Items.DISPENSER),
            Map.entry("gui.tagexplorer", Items.COMPASS),
            Map.entry("gui.externalnbt", Items.MAP),
            Map.entry("gui.player", Items.ELYTRA),
            Map.entry("gui.playerattributes", Items.GOLDEN_APPLE),
            Map.entry("gui.main.savecollection", Items.BOOKSHELF),
            Map.entry("gui.main.copysnbt", Items.GLOW_INK_SAC),
            Map.entry("gui.main.pastesnbt", Items.SLIME_BALL),
            Map.entry("gui.main.copygive", Items.REPEATING_COMMAND_BLOCK),
            Map.entry("gui.main.give", Items.HOPPER),
            Map.entry("gui.allwidgets", Items.LEVER),
            Map.entry("gui.enchantment", Items.ENCHANTING_TABLE),
            Map.entry("gui.storedenchants", Items.ENCHANTED_BOOK),
            Map.entry("gui.trim", Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE),
            Map.entry("gui.dyecolor", Items.LEATHER_CHESTPLATE),
            Map.entry("gui.mapcolor", Items.FILLED_MAP),
            Map.entry("gui.itemmodel", Items.CARVED_PUMPKIN),
            Map.entry("gui.banner", Items.SHIELD),
            Map.entry("gui.fireworks", Items.FIREWORK_ROCKET),
            Map.entry("gui.firework_explosion", Items.FIREWORK_STAR),
            Map.entry("gui.mapdecorations", Items.RECOVERY_COMPASS),
            Map.entry("gui.potdecorations", Items.DECORATED_POT),
            Map.entry("gui.signtext", Items.OAK_SIGN),
            Map.entry("gui.attributewheel", Items.DIAMOND_SWORD),
            Map.entry("gui.potion", Items.POTION),
            Map.entry("gui.entityeffects", Items.BREWING_STAND),
            Map.entry("gui.stew", Items.SUSPICIOUS_STEW),
            Map.entry("gui.canplaceon", Items.GRASS_BLOCK),
            Map.entry("gui.candestroy", Items.DIAMOND_PICKAXE),
            Map.entry("gui.book", Items.WRITTEN_BOOK),
            Map.entry("gui.head", Items.PLAYER_HEAD),
            Map.entry("gui.food", Items.BREAD),
            Map.entry("gui.consumable", Items.APPLE),
            Map.entry("gui.goathorn", Items.GOAT_HORN),
            Map.entry("gui.jukebox", Items.JUKEBOX),
            Map.entry("gui.noteblocksound", Items.NOTE_BLOCK),
            Map.entry("gui.recipes", Items.KNOWLEDGE_BOOK),
            Map.entry("gui.entity", Items.PIG_SPAWN_EGG),
            Map.entry("gui.trades", Items.EMERALD),
            Map.entry("gui.variants", Items.AXOLOTL_BUCKET),
            Map.entry("gui.armorstandeditor", Items.ARMOR_STAND),
            Map.entry("gui.armorstandequipment", Items.IRON_CHESTPLATE),
            Map.entry("gui.container", Items.CHEST),
            Map.entry("gui.bundle", Items.BUNDLE),
            Map.entry("gui.genericblock", Items.FURNACE),
            Map.entry("gui.entitydata", Items.EGG),
            Map.entry("gui.equippable", Items.IRON_HELMET),
            Map.entry("gui.tool", Items.IRON_PICKAXE),
            Map.entry("gui.weapon", Items.IRON_SWORD),
            Map.entry("gui.maxstack", Items.BRICKS),
            Map.entry("gui.lock", Items.TRIPWIRE_HOOK),
            Map.entry("gui.sulfurcube", Items.MAGMA_CREAM),
            Map.entry("gui.mannequin", Items.TOTEM_OF_UNDYING),
            Map.entry("gui.projectiles", Items.CROSSBOW),
            Map.entry("gui.bees", Items.BEE_NEST),
            Map.entry("gui.lodestone", Items.LODESTONE),
            Map.entry("gui.commandblock", Items.COMMAND_BLOCK));

    private EditorIcons() {
    }

    static @Nullable ItemStack of(String key) {
        Item item = ICONS.get(key);
        if (item == null) return null;
        try {
            return new ItemStack(item);
        } catch (RuntimeException e) {
            // No world yet: the button goes without its icon.
            return null;
        }
    }
}
