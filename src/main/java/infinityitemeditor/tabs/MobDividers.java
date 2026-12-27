package infinityitemeditor.tabs;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

/**
 * The rows that split the Custom Mobs tab into sections: an icon in the first slot, and a colored bar with the
 * section's name over the rest. Their items have the game's own creative slot lock, so they can't be taken.
 */
public final class MobDividers {
    private static final int COLS = 9;
    private static final String TITLE = "iie_divider", COLOR = "color", COUNT = "count", CELL = "cell";
    /** Draws nothing. */
    private static final String INVISIBLE = "\"minecraft:item_model\":\"minecraft:air\"";

    private MobDividers() {
    }

    /** @return how many slots the tab has now, given how many it had */
    static int add(CreativeModeTab.ItemDisplayParameters params, SafeOutput out, int cells, MobPresets.Section section) {
        // Empty slots up to the end of the row the section before this one ended in.
        for (; cells % COLS != 0; cells++) {
            out.divider(TabContents.preset(params, "paper", "{" + INVISIBLE + "," + data(section, -cells)
                    + ",\"minecraft:tooltip_display\":{hide_tooltip:1b}}"));
        }
        String name = "\"minecraft:custom_name\":" + MobKit.text(section.title(), String.format("#%06X", bright(section.color())), true);
        for (int i = 0; i < COLS; i++, cells++) {
            out.divider(TabContents.preset(params, i == 0 ? section.icon() : "paper",
                    "{" + (i == 0 ? "" : INVISIBLE + ",") + data(section, i) + "," + name
                            + ",\"minecraft:lore\":[{text:\"" + section.mobs().size() + " mobs\",color:\"gray\",italic:0b}]}"));
        }
        return cells;
    }

    private static String data(MobPresets.Section section, int cell) {
        return "\"minecraft:creative_slot_lock\":{},\"minecraft:custom_data\":{" + TITLE + ":\"" + section.title() + "\"," + COLOR + ":" + section.color()
                + "," + COUNT + ":" + section.mobs().size() + "," + CELL + ":" + cell + "}";
    }

    /** Halfway to white. */
    private static int bright(int rgb) {
        return (rgb & 0xFEFEFE) / 2 + 0x808080;
    }

    public static boolean isDivider(ItemStack stack) {
        return stack.has(DataComponents.CREATIVE_SLOT_LOCK) && data(stack) != null;
    }

    private static CompoundTag data(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        CompoundTag tag = data.copyTag();
        return tag.contains(TITLE) ? tag : null;
    }

    /** Draws the bars, under the items. The slots' positions start at the given point. */
    public static void draw(GuiGraphicsExtractor g, Font font, Iterable<Slot> slots, int left, int top) {
        for (Slot slot : slots) {
            ItemStack stack = slot.getItem();
            if (slot.container instanceof Inventory || !stack.has(DataComponents.CREATIVE_SLOT_LOCK) || !slot.isActive()) continue;
            CompoundTag data = data(stack);
            if (data == null || data.getIntOr(CELL, -1) != 0) continue;
            int x = left + slot.x - 1, y = top + slot.y - 1, width = COLS * 18, rgb = data.getIntOr(COLOR, 0);
            g.fill(x, y, x + width, y + 18, 0xFF000000 | rgb);
            g.fill(x, y, x + width, y + 1, 0xFF000000 | bright(rgb));
            g.fill(x, y + 17, x + width, y + 18, 0xFF000000 | (rgb & 0xFEFEFE) / 2);
            String count = String.valueOf(data.getIntOr(COUNT, 0));
            g.text(font, data.getStringOr(TITLE, ""), x + 22, y + 5, 0xFFFFFFFF, true);
            g.text(font, count, x + width - 5 - font.width(count), y + 5, 0xFFE0E0E0, true);
        }
    }
}
