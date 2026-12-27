package infinityitemeditor.creative;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout.Rect;
import infinityitemeditor.gui.GuiUtil;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * The look of the editor's creative inventory (26.3): the window, every tab around it with its
 * name on hover, the title, the search field, the scrollbar and the buttons. The slots and
 * their items stay the game's. CreativeRedesignMixin feeds it the screen's state and clicks.
 */
public final class CreativeWindow {
    public final CreativeLayout layout;
    public final CreativeToolbar toolbar;
    /** The game's tabs, above and below the window in the places the game gives them. */
    private final List<CreativeModeTab> gameTabs;
    /** The editor's tabs and then other mods', at the sides. */
    private final List<CreativeModeTab> sideTabs;
    /** How many rows the side tabs are scrolled. */
    private int tabScroll;

    private CreativeWindow(CreativeLayout layout, List<CreativeModeTab> gameTabs, List<CreativeModeTab> sideTabs) {
        this.layout = layout;
        this.toolbar = new CreativeToolbar(layout.buttons, layout.delete);
        this.gameTabs = gameTabs;
        this.sideTabs = sideTabs;
    }

    /** The window for a screen of this size, or null when it is too small for it. */
    public static @Nullable CreativeWindow create(int screenW, int screenH) {
        List<CreativeModeTab> game = new ArrayList<>(), editor = new ArrayList<>(), mods = new ArrayList<>();
        Set<Rect> taken = new HashSet<>();
        CreativeLayout any = CreativeLayout.compute(screenW, screenH, 0);
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            if (!tab.shouldDisplay()) continue;
            if (tab.getType() == CreativeModeTab.Type.HOTBAR && Config.get().hideSavedHotbarsTab) continue;
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            String namespace = id == null ? "" : id.getNamespace();
            // A tab without a place of its own above or below goes to the sides.
            if (namespace.equals("minecraft") && tab.column() >= 0 && tab.column() < 7 && taken.add(gameRect(any, tab))) game.add(tab);
            else if (namespace.equals(InfinityItemEditor.MODID)) editor.add(tab);
            else mods.add(tab);
        }
        editor.addAll(mods);
        CreativeLayout layout = CreativeLayout.compute(screenW, screenH, editor.size());
        return layout.fits ? new CreativeWindow(layout, game, editor) : null;
    }

    private static boolean isBottom(CreativeModeTab tab) {
        return tab.row() == CreativeModeTab.Row.BOTTOM;
    }

    private static Rect gameRect(CreativeLayout layout, CreativeModeTab tab) {
        return layout.gameTab(tab.column(), tab.isAlignedRight(), isBottom(tab));
    }

    /** The tab under a point of the window, or null. */
    public @Nullable CreativeModeTab tabAt(double x, double y) {
        for (CreativeModeTab tab : gameTabs) {
            if (gameRect(layout, tab).contains(x, y)) return tab;
        }
        for (int i = 0; i < sideTabs.size(); i++) {
            Rect r = layout.sideTab(i, tabScroll);
            if (r != null && r.contains(x, y)) return sideTabs.get(i);
        }
        return null;
    }

    private boolean arrowShown(boolean down) {
        return down ? tabScroll < layout.maxTabScroll : tabScroll > 0;
    }

    /** Scrolls the side tabs when an arrow of theirs is under this point. */
    public boolean clickArrow(double x, double y) {
        for (boolean down : new boolean[]{false, true}) {
            if (arrowShown(down) && (layout.tabArrow(false, down).contains(x, y) || layout.tabArrow(true, down).contains(x, y))) {
                tabScroll += down ? 1 : -1;
                return true;
            }
        }
        return false;
    }

    /** Scrolls the side tabs with the mouse wheel; false when the mouse is not over them or all are shown. */
    public boolean scrollTabs(double x, double y, double amount) {
        boolean atSide = x >= 0 && x < layout.panel.x() || x >= layout.panel.right() && x < layout.width;
        if (layout.maxTabScroll == 0 || amount == 0 || !atSide || y < 0 || y >= layout.height) return false;
        tabScroll = Math.clamp(tabScroll - (int) Math.signum(amount), 0, layout.maxTabScroll);
        return true;
    }

    /** Scrolls the side tabs so this one is in view. */
    public void reveal(CreativeModeTab tab) {
        int index = sideTabs.indexOf(tab);
        if (index < 0) return;
        int row = index / 2, lowest = Math.max(0, row - layout.sideRows + 1);
        tabScroll = Math.clamp(tabScroll, lowest, Math.max(lowest, Math.min(layout.maxTabScroll, row)));
    }

    /** Whether the search field of a tab without a search of its own is under this point. */
    public boolean onSearchHint(Font font, CreativeModeTab selected, double x, double y) {
        return layout.hasHeader(selected.getType() == CreativeModeTab.Type.INVENTORY) && search(font, selected).contains(x, y);
    }

    private void drawTabs(CreativeSkin skin, @Nullable CreativeModeTab hovered, CreativeModeTab selected, boolean open) {
        for (CreativeModeTab tab : gameTabs) {
            if ((tab == selected) != open) continue;
            skin.gameTab(gameRect(layout, tab), tab.column(), isBottom(tab), tab.getIconItem(), tab == hovered, open);
        }
        for (int i = 0; i < sideTabs.size(); i++) {
            CreativeModeTab tab = sideTabs.get(i);
            Rect r = layout.sideTab(i, tabScroll);
            if (r == null || (tab == selected) != open) continue;
            skin.sideTab(r, i % 2 == 1, r.y() == layout.panel.y(), tab.getIconItem(), tab == hovered, open);
        }
    }

    public Rect search(Font font, CreativeModeTab selected) {
        return layout.search(font.width(selected.getDisplayName()));
    }

    /** Draws everything behind the slots' items. Left and top are the window's corner on screen. */
    public void draw(GuiGraphicsExtractor g, Font font, int left, int top, int mouseX, int mouseY, CreativeModeTab selected,
                     List<Slot> slots, @Nullable Slot destroySlot, EditBox searchBox, float scroll, boolean canScroll, boolean scrolling,
                     ItemStack carried, @Nullable LocalPlayer player) {
        CreativeSkin skin = new CreativeSkin(g, left, top);
        double mx = mouseX - left, my = mouseY - top;
        boolean inventory = selected.getType() == CreativeModeTab.Type.INVENTORY;

        // The closed tabs behind the panel, the open one in front of it
        CreativeModeTab hoveredTab = tabAt(mx, my);
        drawTabs(skin, hoveredTab, selected, false);
        skin.panel(layout.panel);
        drawTabs(skin, hoveredTab, selected, true);
        for (boolean down : new boolean[]{false, true}) {
            if (!arrowShown(down)) continue;
            for (boolean right : new boolean[]{false, true}) {
                Rect arrow = layout.tabArrow(right, down);
                skin.tabArrow(arrow, down, arrow.contains(mx, my));
            }
        }

        // Title and search field
        boolean searchHovered = onSearchHint(font, selected, mx, my);
        if (layout.hasHeader(inventory)) {
            int titleW = font.width(selected.getDisplayName());
            Rect search = layout.search(titleW);
            if (layout.titleFits(titleW)) {
                skin.label(font, selected.getDisplayName(), layout.header.x(), layout.header.y() + 3, false);
            }
            skin.field(search, searchBox.isVisible() || searchHovered);
            if (!searchBox.isVisible()) {
                skin.hint(font, Component.translatable("gui.creative.search"), search.x() + 3, search.y() + 3);
            }
        }

        // Slot frames
        for (Slot slot : slots) {
            if (slot.x < -1000 || !slot.isActive()) continue;
            skin.slot(font, slot.x, slot.y, slot == destroySlot);
        }

        // The survival inventory has a delete slot of its own, in the same place.
        if (!inventory) toolbar.drawDelete(g, font, skin, left, top, mx, my);
        if (inventory && player != null) {
            Rect doll = layout.doll();
            skin.doll(doll);
            McCompat.entityFollowsMouse(g, left + doll.x(), top + doll.y(), left + doll.right(), top + doll.bottom(),
                    layout.dollScale(), 0.0625F, mouseX, mouseY, player);
        } else if (selected.canScroll()) {
            Rect thumb = layout.thumb(scroll);
            skin.scrollbar(layout.scrollbar, thumb, thumb.contains(mx, my), canScroll, scrolling);
        }

        toolbar.drawButtons(g, font, skin, left, top, mx, my);

        // Tooltips, when no item is on the cursor to cover
        if (hoveredTab != null) {
            GuiUtil.tooltip(g, hoveredTab.getDisplayName(), mouseX, mouseY);
        } else if (!toolbar.tooltip(g, mouseX, mouseY, mx, my, !inventory, carried) && searchHovered && !searchBox.isVisible()) {
            GuiUtil.tooltip(g, Component.translatable("gui.creative.search.tip"), mouseX, mouseY);
        }
    }
}
