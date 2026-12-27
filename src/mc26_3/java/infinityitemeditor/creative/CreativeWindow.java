package infinityitemeditor.creative;

import infinityitemeditor.ClientEvents;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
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
import net.minecraft.world.item.Items;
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
    /** The game's tabs, above and below the window in the places the game gives them. */
    private final List<CreativeModeTab> gameTabs;
    /** The editor's tabs and then other mods', at the sides. */
    private final List<CreativeModeTab> sideTabs;
    /** How many rows the side tabs are scrolled. */
    private int tabScroll;

    private CreativeWindow(CreativeLayout layout, List<CreativeModeTab> gameTabs, List<CreativeModeTab> sideTabs) {
        this.layout = layout;
        this.gameTabs = gameTabs;
        this.sideTabs = sideTabs;
    }

    /** The window for a screen of this size, or null when it is too small for it. */
    public static @Nullable CreativeWindow create(int screenW, int screenH) {
        List<CreativeModeTab> game = new ArrayList<>(), editor = new ArrayList<>(), mods = new ArrayList<>();
        Set<Rect> taken = new HashSet<>();
        CreativeLayout any = CreativeLayout.compute(screenW, screenH, 0);
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            // Saved hotbars are left out: the editor saves items itself, and the game's keys for them still work.
            if (tab.getType() == CreativeModeTab.Type.HOTBAR) continue;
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

    /** The button under a point of the window (CreativeLayout.EDIT...), or -1. */
    public int buttonAt(double x, double y) {
        for (int i = 0; i < layout.buttons.length; i++) {
            if (layout.buttons[i].contains(x, y)) return i;
        }
        return -1;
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
        boolean deleteHovered = !inventory && layout.delete.contains(mx, my);
        if (!inventory) {
            Rect d = layout.delete;
            skin.slot(font, d.x() + 1, d.y() + 1, true);
            if (deleteHovered) g.fill(left + d.x() + 1, top + d.y() + 1, left + d.right() - 1, top + d.bottom() - 1, 0x80FFFFFF);
        }
        if (inventory && player != null) {
            Rect doll = layout.doll();
            skin.doll(doll);
            McCompat.entityFollowsMouse(g, left + doll.x(), top + doll.y(), left + doll.right(), top + doll.bottom(),
                    20, 0.0625F, mouseX, mouseY, player);
        } else if (selected.canScroll()) {
            Rect thumb = layout.thumb(scroll);
            skin.scrollbar(layout.scrollbar, thumb, thumb.contains(mx, my), canScroll, scrolling);
        }

        // Buttons
        ItemStack deleted = DeletedItems.last();
        int hoveredButton = buttonAt(mx, my);
        button(g, font, skin, left, top, CreativeLayout.EDIT, hoveredButton, true, false, new ItemStack(Items.ANVIL), "gui.creative.edit");
        button(g, font, skin, left, top, CreativeLayout.SAVE, hoveredButton, true, false, new ItemStack(Items.BOOKSHELF), "gui.creative.save");
        button(g, font, skin, left, top, CreativeLayout.UNDO, hoveredButton, !deleted.isEmpty(), false, ItemStack.EMPTY, null);
        button(g, font, skin, left, top, CreativeLayout.LOCK, hoveredButton, true, SlotLocks.lockMode, ItemStack.EMPTY, null);
        skin.undoArrow(layout.buttons[CreativeLayout.UNDO], !deleted.isEmpty());
        Rect lock = layout.buttons[CreativeLayout.LOCK];
        SlotLocks.drawLock(g, left + lock.x() + 6, top + lock.y() + 5);

        // Tooltips, when no item is on the cursor to cover
        if (hoveredTab != null) {
            GuiUtil.tooltip(g, hoveredTab.getDisplayName(), mouseX, mouseY);
        } else if (hoveredButton >= 0) {
            GuiUtil.tooltip(g, buttonTip(hoveredButton, deleted, carried), mouseX, mouseY);
        } else if (deleteHovered) {
            GuiUtil.tooltip(g, List.of(Component.translatable("gui.creative.delete.tip"),
                    Component.translatable("gui.creative.delete.key").withStyle(net.minecraft.ChatFormatting.GRAY),
                    Component.translatable("gui.creative.delete.all").withStyle(net.minecraft.ChatFormatting.GRAY)), mouseX, mouseY);
        } else if (searchHovered && !searchBox.isVisible()) {
            GuiUtil.tooltip(g, Component.translatable("gui.creative.search.tip"), mouseX, mouseY);
        }
    }

    private void button(GuiGraphicsExtractor g, Font font, CreativeSkin skin, int left, int top, int index, int hovered, boolean active,
                        boolean selected, ItemStack icon, @Nullable String label) {
        Rect r = layout.buttons[index];
        boolean isHovered = hovered == index;
        skin.button(r, isHovered, active, selected);
        if (label == null) {
            if (!icon.isEmpty()) g.item(icon, left + r.x() + 1, top + r.y() + 1);
            return;
        }
        Component text = Component.translatable(label);
        int contentW = 16 + 3 + font.width(text);
        if (contentW > r.w() - 4) {
            // A long translation: the icon alone, its name in the tooltip.
            g.item(icon, left + r.x() + (r.w() - 16) / 2, top + r.y() + 1);
            return;
        }
        int x = left + r.x() + (r.w() - contentW) / 2;
        g.item(icon, x, top + r.y() + 1);
        g.text(font, text, x + 19, top + r.y() + 5, skin.buttonTextColor(isHovered, active, selected));
    }

    private static List<Component> buttonTip(int button, ItemStack deleted, ItemStack carried) {
        return switch (button) {
            case CreativeLayout.EDIT -> List.of(
                    Component.translatable(carried.isEmpty() ? "gui.creative.edit.hand" : "gui.creative.edit.cursor"),
                    Component.translatable("gui.creative.edit.key", ClientEvents.editorKeyName()).withStyle(net.minecraft.ChatFormatting.GRAY));
            case CreativeLayout.SAVE -> List.of(
                    Component.translatable(carried.isEmpty() ? "gui.creative.save.hand" : "gui.creative.save.cursor"),
                    Component.translatable("gui.creative.save.key", ClientEvents.saveKeyName()).withStyle(net.minecraft.ChatFormatting.GRAY));
            case CreativeLayout.UNDO -> deleted.isEmpty()
                    ? List.of(Component.translatable("gui.creative.undo.none"))
                    : List.of(DeletedItems.lastCount() > 1
                                    ? Component.translatable("gui.creative.undo.tip.many", DeletedItems.lastCount())
                                    : Component.translatable("gui.creative.undo.tip", deleted.getHoverName()),
                            Component.translatable("gui.creative.undo.key").withStyle(net.minecraft.ChatFormatting.GRAY));
            default -> List.of(
                    Component.translatable(SlotLocks.lockMode ? "gui.creative.lock.tip.on" : "gui.creative.lock.tip"),
                    Component.translatable("gui.creative.lock.key").withStyle(net.minecraft.ChatFormatting.GRAY));
        };
    }
}
