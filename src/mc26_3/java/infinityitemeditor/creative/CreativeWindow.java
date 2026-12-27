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
import java.util.List;

/**
 * The look of the editor's creative inventory (26.3): the window, every tab as an icon with its
 * name on hover, the title, the search field, the scrollbar and the buttons. The slots and
 * their items stay the game's. CreativeRedesignMixin feeds it the screen's state and clicks.
 */
public final class CreativeWindow {
    public final CreativeLayout layout;
    /** The tabs in the order shown: the game's, the editor's, other mods'. The search tab is the search field. */
    private final List<CreativeModeTab> tabs;
    /** The survival inventory has a button instead of a place among the tabs. */
    public final @Nullable CreativeModeTab inventoryTab;
    private int tabScroll;
    /** The tabs' scrollbar is being dragged. */
    public boolean draggingTabs;

    private CreativeWindow(CreativeLayout layout, List<CreativeModeTab> tabs, @Nullable CreativeModeTab inventoryTab) {
        this.layout = layout;
        this.inventoryTab = inventoryTab;
        this.tabs = tabs;
    }

    /** The window for a screen of this size, or null when it is too small for it. */
    public static @Nullable CreativeWindow create(int screenW, int screenH) {
        List<List<CreativeModeTab>> byGroup = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        CreativeModeTab inventoryTab = null;
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            if (tab.getType() == CreativeModeTab.Type.INVENTORY) {
                inventoryTab = tab;
                continue;
            }
            if (tab.getType() == CreativeModeTab.Type.SEARCH) continue;
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            String namespace = id == null ? "" : id.getNamespace();
            byGroup.get(namespace.equals("minecraft") ? 0 : namespace.equals(InfinityItemEditor.MODID) ? 1 : 2).add(tab);
        }
        // The game's saved hotbars go last.
        byGroup.get(0).sort(java.util.Comparator.comparing(tab -> tab.getType() == CreativeModeTab.Type.HOTBAR));
        List<CreativeModeTab> tabs = new ArrayList<>();
        int[] groups = new int[3];
        for (int g = 0; g < 3; g++) {
            tabs.addAll(byGroup.get(g));
            groups[g] = byGroup.get(g).size();
        }
        CreativeLayout layout = CreativeLayout.compute(screenW, screenH, groups);
        return layout.fits ? new CreativeWindow(layout, tabs, inventoryTab) : null;
    }

    private Rect scrolled(Rect r) {
        return new Rect(r.x(), r.y() - tabScroll, r.w(), r.h());
    }

    /** The tab under a point of the window, or null. */
    public @Nullable CreativeModeTab tabAt(double x, double y) {
        if (!layout.sidebar.contains(x, y)) return null;
        for (int i = 0; i < tabs.size(); i++) {
            if (scrolled(layout.tabs[i]).contains(x, y)) return tabs.get(i);
        }
        return null;
    }

    public boolean onTabBar(double x, double y) {
        return layout.maxTabScroll > 0 && layout.tabBar().contains(x, y);
    }

    public void dragTabs(double y) {
        tabScroll = layout.tabScrollAt(y);
    }

    /** The button under a point of the window (CreativeLayout.EDIT...), or -1. */
    public int buttonAt(double x, double y) {
        for (int i = 0; i < layout.buttons.length; i++) {
            if (layout.buttons[i].contains(x, y)) return i;
        }
        return -1;
    }

    /** Scrolls the tabs with the mouse wheel; false when the mouse is not over them. */
    public boolean scrollTabs(double x, double y, double amount) {
        if (!layout.sidebar.contains(x, y)) return false;
        tabScroll = Math.clamp(tabScroll - (int) (amount * layout.tab), 0, layout.maxTabScroll);
        return true;
    }

    /** Scrolls the tabs so this one is in view. */
    public void reveal(CreativeModeTab tab) {
        int index = tabs.indexOf(tab);
        if (index < 0 || layout.maxTabScroll == 0) return;
        Rect r = layout.tabs[index];
        int lowest = Math.max(0, r.bottom() + 1 - layout.sidebar.bottom());
        int highest = Math.max(lowest, Math.min(layout.maxTabScroll, r.y() - 1 - layout.sidebar.y()));
        tabScroll = Math.clamp(tabScroll, lowest, highest);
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
        skin.panel(layout.width, layout.height);

        // Tabs
        Rect side = layout.sidebar;
        CreativeModeTab hoveredTab = draggingTabs ? null : tabAt(mx, my);
        g.enableScissor(left + side.x(), top + side.y(), left + side.right(), top + side.bottom());
        for (Rect box : layout.boxes) {
            if (box != null) skin.tabBox(scrolled(box));
        }
        for (int i = 0; i < tabs.size(); i++) {
            Rect r = scrolled(layout.tabs[i]);
            if (r.bottom() <= side.y() || r.y() >= side.bottom()) continue;
            CreativeModeTab tab = tabs.get(i);
            skin.tab(r, tab.getIconItem(), tab == hoveredTab, tab == selected);
        }
        g.disableScissor();
        if (layout.maxTabScroll > 0) {
            skin.tabBar(layout.tabBar(), layout.tabThumb(tabScroll), draggingTabs || onTabBar(mx, my));
        }

        // Title and search field
        int titleW = font.width(selected.getDisplayName());
        Rect search = layout.search(titleW);
        if (layout.titleFits(titleW)) {
            skin.label(font, selected.getDisplayName(), layout.header.x(), layout.header.y() + 3, false);
        }
        boolean searchHovered = search.contains(mx, my);
        skin.field(search, searchBox.isVisible() || searchHovered);
        if (!searchBox.isVisible()) {
            skin.hint(font, Component.translatable("gui.creative.search"), search.x() + 3, search.y() + 3);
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
        button(g, font, skin, left, top, CreativeLayout.INVENTORY, hoveredButton, inventoryTab != null, inventory, new ItemStack(Items.CHEST), null);
        skin.undoArrow(layout.buttons[CreativeLayout.UNDO], !deleted.isEmpty());
        Rect lock = layout.buttons[CreativeLayout.LOCK];
        SlotLocks.drawLock(g, left + lock.x() + 6, top + lock.y() + 5);

        // Tooltips, when no item is on the cursor to cover
        if (hoveredTab != null) {
            GuiUtil.tooltip(g, hoveredTab.getDisplayName(), mouseX, mouseY);
        } else if (hoveredButton >= 0) {
            GuiUtil.tooltip(g, buttonTip(hoveredButton, deleted, carried, inventory), mouseX, mouseY);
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

    private static List<Component> buttonTip(int button, ItemStack deleted, ItemStack carried, boolean inventory) {
        return switch (button) {
            case CreativeLayout.INVENTORY -> List.of(
                    Component.translatable(inventory ? "gui.creative.inventory.back" : "gui.creative.inventory"));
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
