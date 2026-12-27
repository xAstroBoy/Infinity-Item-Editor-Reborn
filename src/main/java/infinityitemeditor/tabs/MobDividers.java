package infinityitemeditor.tabs;

import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.creative.CreativeLook;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/**
 * The lines that split the Custom Mobs tab into sections. They are no items: the tab itself holds only mobs, so
 * searches and mods that list every tab never see a divider. The open screen's list gets a row of blanks for each
 * one, whose slots are switched off, and the title and line are drawn there.
 */
public final class MobDividers {
    private static final int COLS = 9, ROW = 18;

    /** A section and how many items of the tab come before it. */
    record Start(int index, MobPresets.Section section) {
    }

    /** Draws the window's plain background over a row of slot frames; x and y are the row's corner. */
    @FunctionalInterface
    public interface Cover {
        void row(int x, int y, int width, int height);
    }

    /** The sections of the tab as last built. */
    static List<Start> starts = List.of();
    /** The blanks in the open list, each an empty stack of its own, by identity. */
    private static final Map<ItemStack, MobPresets.Section> BLANKS = new IdentityHashMap<>();

    private MobDividers() {
    }

    /** Adds everything in the tab to the list on screen, with the dividers when it is the Custom Mobs tab. */
    public static void fill(CreativeModeTab tab, List<ItemStack> list) {
        BLANKS.clear();
        if (tab != ModTabs.mobs()) {
            list.addAll(tab.getDisplayItems());
            return;
        }
        int index = 0, next = 0;
        for (ItemStack stack : tab.getDisplayItems()) {
            if (next < starts.size() && starts.get(next).index() == index) {
                // The section before this one ends with its row.
                while (list.size() % COLS != 0) list.add(ItemStack.EMPTY);
                ItemStack blank = new ItemStack(Items.PAPER, 0);
                BLANKS.put(blank, starts.get(next++).section());
                for (int i = 0; i < COLS; i++) list.add(blank);
            }
            list.add(stack);
            index++;
        }
    }

    /** Whether a divider is where this slot would be. */
    public static boolean covers(Slot slot) {
        return !BLANKS.isEmpty() && BLANKS.containsKey(slot.getItem());
    }

    /** Draws the dividers in view. The slots' positions start at the given point. */
    public static void draw(GuiGraphicsExtractor g, Font font, List<Slot> slots, int left, int top, Cover cover) {
        if (BLANKS.isEmpty()) return;
        boolean editorLook = CreativeLayout.open != null && Config.get().creativeLook == CreativeLook.EDITOR;
        for (Slot slot : slots) {
            if (slot.x < -1000 || slot.getContainerSlot() % COLS != 0) continue;
            MobPresets.Section section = BLANKS.get(slot.getItem());
            if (section == null) continue;
            int x = left + slot.x - 1, y = top + slot.y - 1, right = x + COLS * ROW;
            cover.row(x, y, COLS * ROW, ROW);
            g.text(font, section.title(), x + 1, y + 5, editorLook ? StyleManager.get().textColor() : 0xFF404040, editorLook);
            // A groove in the section's color, up to the end of the row.
            int from = x + 1 + font.width(section.title()) + 4;
            if (from >= right) continue;
            g.fill(from, y + 8, right, y + 9, 0xFF000000 | section.color());
            g.fill(from, y + 9, right, y + 10, editorLook ? 0x60000000 : 0xFFFFFFFF);
        }
    }
}
