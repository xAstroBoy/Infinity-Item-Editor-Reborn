package infinityitemeditor.creative;

import infinityitemeditor.ClientEvents;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.creative.CreativeLayout.Rect;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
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
 * The look of the editor's creative inventory (26.3): the window, every tab as an icon in the
 * left column, the title, the search field, the scrollbar and the buttons. The slots and their
 * items stay the game's. CreativeRedesignMixin feeds it the screen's state and clicks.
 */
public final class CreativeWindow {
    public final CreativeLayout layout;
    /** The tabs in the order shown: the game's, the editor's, then other mods'. */
    public final List<CreativeModeTab> tabs;
    private final int[] groups;
    public int tabScroll;

    private static final String[] GROUP_NAMES = {"gui.creative.group.game", "gui.creative.group.editor", "gui.creative.group.mods"};

    private CreativeWindow(CreativeLayout layout, List<CreativeModeTab> tabs, int[] groups) {
        this.layout = layout;
        this.tabs = tabs;
        this.groups = groups;
    }

    /** The window for a screen of this size, or null when it is too small for it. */
    public static @Nullable CreativeWindow create(int screenW, int screenH) {
        List<List<CreativeModeTab>> byGroup = List.of(new ArrayList<>(), new ArrayList<>(), new ArrayList<>());
        for (CreativeModeTab tab : CreativeModeTabs.tabs()) {
            Identifier id = BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab);
            String namespace = id == null ? "" : id.getNamespace();
            byGroup.get(namespace.equals("minecraft") ? 0 : namespace.equals(InfinityItemEditor.MODID) ? 1 : 2).add(tab);
        }
        // The game's tabs: search first, then the item tabs, then saved hotbars and the survival inventory.
        byGroup.get(0).sort(java.util.Comparator.comparingInt(tab -> switch (tab.getType()) {
            case SEARCH -> 0;
            case CATEGORY -> 1;
            case HOTBAR -> 2;
            case INVENTORY -> 3;
        }));
        List<CreativeModeTab> tabs = new ArrayList<>();
        int[] groups = new int[3];
        for (int g = 0; g < 3; g++) {
            tabs.addAll(byGroup.get(g));
            groups[g] = byGroup.get(g).size();
        }
        CreativeLayout layout = CreativeLayout.compute(screenW, screenH, groups);
        return layout.fits ? new CreativeWindow(layout, tabs, groups) : null;
    }

    private Rect tabRect(int index) {
        Rect r = layout.tabs[index];
        return new Rect(layout.sidebar.x() + r.x(), layout.sidebar.y() + r.y() - tabScroll, r.w(), r.h());
    }

    /** The tab under a point of the window, or null. */
    public @Nullable CreativeModeTab tabAt(double x, double y) {
        if (!layout.sidebar.contains(x, y)) return null;
        for (int i = 0; i < tabs.size(); i++) {
            if (tabRect(i).contains(x, y)) return tabs.get(i);
        }
        return null;
    }

    /** The button under a point of the window (CreativeLayout.EDIT...), or -1. */
    public int buttonAt(double x, double y) {
        for (int i = 0; i < layout.buttons.length; i++) {
            if (layout.buttons[i].contains(x, y)) return i;
        }
        return -1;
    }

    public void scrollTabs(double amount) {
        tabScroll = Math.clamp(tabScroll - (int) (amount * CreativeLayout.TAB), 0, layout.maxTabScroll);
    }

    /** Scrolls the tab list so the tab is in view. */
    public void reveal(CreativeModeTab tab) {
        int index = tabs.indexOf(tab);
        if (index < 0 || layout.maxTabScroll == 0) return;
        Rect r = layout.tabs[index];
        int lowest = Math.max(0, r.bottom() - layout.sidebar.h());
        int highest = Math.max(lowest, Math.min(layout.maxTabScroll, r.y()));
        tabScroll = Math.clamp(tabScroll, lowest, highest);
    }

    public Rect search(Font font, CreativeModeTab selected) {
        return layout.search(font.width(selected.getDisplayName()));
    }

    /** Draws everything behind the slots' items. Left and top are the window's corner on screen. */
    public void draw(GuiGraphicsExtractor g, Font font, int left, int top, int mouseX, int mouseY, CreativeModeTab selected,
                     List<Slot> slots, @Nullable Slot destroySlot, EditBox searchBox, float scroll, boolean canScroll, boolean scrolling,
                     ItemStack carried, @Nullable LocalPlayer player) {
        Style style = StyleManager.get();
        double mx = mouseX - left, my = mouseY - top;
        style.panel(g, left, top, layout.width, layout.height);

        // Tabs
        Rect side = layout.sidebar;
        g.enableScissor(left + side.x(), top + side.y(), left + side.right(), top + side.bottom());
        for (int group = 0; group < groups.length; group++) {
            Rect caption = layout.captions[group];
            if (caption != null) {
                g.text(font, Component.translatable(GROUP_NAMES[group]), left + side.x() + 1, top + side.y() + caption.y() + 1 - tabScroll, style.mutedColor());
            }
        }
        CreativeModeTab hoveredTab = tabAt(mx, my);
        for (int i = 0; i < tabs.size(); i++) {
            Rect r = tabRect(i);
            if (r.bottom() <= side.y() || r.y() >= side.bottom()) continue;
            CreativeModeTab tab = tabs.get(i);
            style.button(g, left + r.x(), top + r.y(), r.w(), r.h(), tab == hoveredTab, true, tab == selected);
            g.item(tab.getIconItem(), left + r.x() + 2, top + r.y() + 2);
        }
        g.disableScissor();
        if (layout.maxTabScroll > 0) {
            int barH = Math.max(10, side.h() * side.h() / (side.h() + layout.maxTabScroll));
            int barY = top + side.y() + (side.h() - barH) * tabScroll / layout.maxTabScroll;
            g.fill(left + side.right() + 1, barY, left + side.right() + 3, barY + barH, style.accentColor());
        }

        // Title and search field
        int titleW = font.width(selected.getDisplayName());
        Rect search = layout.search(titleW);
        if (layout.titleFits(titleW)) {
            g.text(font, selected.getDisplayName(), left + layout.header.x(), top + layout.header.y() + 3, style.textColor());
        }
        boolean searchHovered = search.contains(mx, my);
        g.fill(left + search.x(), top + search.y(), left + search.right(), top + search.bottom(), 0xC0000000);
        g.outline(left + search.x(), top + search.y(), search.w(), search.h(),
                searchBox.isVisible() || searchHovered ? style.accentColor() : style.mutedColor());
        if (!searchBox.isVisible()) {
            g.text(font, Component.translatable("gui.creative.search"), left + search.x() + 3, top + search.y() + 3, style.mutedColor());
        }

        // Slot frames
        for (Slot slot : slots) {
            if (slot.x < -1000 || !slot.isActive()) continue;
            style.slot(g, left + slot.x - 1, top + slot.y - 1, CreativeLayout.SLOT, false);
            if (slot == destroySlot) g.text(font, "✕", left + slot.x + 5, top + slot.y + 4, style.errorColor());
        }

        boolean inventory = selected.getType() == CreativeModeTab.Type.INVENTORY;
        if (inventory && player != null) {
            Rect doll = layout.doll();
            g.fill(left + doll.x(), top + doll.y(), left + doll.right(), top + doll.bottom(), 0xFF000000);
            McCompat.entityFollowsMouse(g, left + doll.x(), top + doll.y(), left + doll.right(), top + doll.bottom(),
                    20, 0.0625F, mouseX, mouseY, player);
        } else if (selected.canScroll()) {
            Rect bar = layout.scrollbar;
            g.fill(left + bar.x(), top + bar.y(), left + bar.right(), top + bar.bottom(), 0x60000000);
            Rect thumb = layout.thumb(scroll);
            style.button(g, left + thumb.x(), top + thumb.y(), thumb.w(), thumb.h(), scrolling || thumb.contains(mx, my), canScroll, scrolling);
        }

        // Buttons
        ItemStack deleted = DeletedItems.last();
        int hoveredButton = buttonAt(mx, my);
        button(g, font, style, left, top, CreativeLayout.EDIT, hoveredButton, true, false, new ItemStack(Items.ANVIL), "gui.creative.edit");
        button(g, font, style, left, top, CreativeLayout.SAVE, hoveredButton, true, false, new ItemStack(Items.BOOKSHELF), "gui.creative.save");
        button(g, font, style, left, top, CreativeLayout.UNDO, hoveredButton, !deleted.isEmpty(), false, deleted, null);
        button(g, font, style, left, top, CreativeLayout.LOCK, hoveredButton, true, SlotLocks.lockMode, ItemStack.EMPTY, null);
        Rect undo = layout.buttons[CreativeLayout.UNDO];
        if (deleted.isEmpty()) g.text(font, "↶", left + undo.x() + 6, top + undo.y() + 5, style.mutedColor());
        Rect lock = layout.buttons[CreativeLayout.LOCK];
        SlotLocks.drawLock(g, left + lock.x() + 6, top + lock.y() + 5);

        // Tooltips, when no item is on the cursor to cover
        if (hoveredTab != null) {
            GuiUtil.tooltip(g, hoveredTab.getDisplayName(), mouseX, mouseY);
        } else if (hoveredButton >= 0) {
            GuiUtil.tooltip(g, buttonTip(hoveredButton, deleted, carried), mouseX, mouseY);
        } else if (searchHovered && !searchBox.isVisible()) {
            GuiUtil.tooltip(g, Component.translatable("gui.creative.search.tip"), mouseX, mouseY);
        }
    }

    private void button(GuiGraphicsExtractor g, Font font, Style style, int left, int top, int index, int hovered, boolean active,
                        boolean selected, ItemStack icon, @Nullable String label) {
        Rect r = layout.buttons[index];
        boolean isHovered = hovered == index;
        style.button(g, left + r.x(), top + r.y(), r.w(), r.h(), isHovered, active, selected);
        if (label == null) {
            if (!icon.isEmpty()) g.item(icon, left + r.x() + 1, top + r.y() + 1);
            return;
        }
        Component text = Component.translatable(label);
        int contentW = 16 + 3 + font.width(text);
        int x = left + r.x() + (r.w() - contentW) / 2;
        g.item(icon, x, top + r.y() + 1);
        g.text(font, text, x + 19, top + r.y() + 5, style.buttonTextColor(isHovered, active, selected));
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
