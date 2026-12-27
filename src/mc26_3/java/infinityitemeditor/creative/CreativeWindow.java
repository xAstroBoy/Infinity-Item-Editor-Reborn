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
 * The look of the editor's creative inventory (26.3): the window, the groups of tabs on top, the
 * open group's tabs as a list with names, the title, the search field, the scrollbar and the
 * buttons. The slots and their items stay the game's. CreativeRedesignMixin feeds it the
 * screen's state and clicks.
 */
public final class CreativeWindow {
    public final CreativeLayout layout;
    /** The tabs of each group: the game's, the editor's, other mods'. The search tab is the search field. */
    private final List<List<CreativeModeTab>> groups;
    private final @Nullable CreativeModeTab inventoryTab;
    private int listScroll;
    /** The list's scrollbar is being dragged. */
    public boolean draggingList;

    /** The group whose tabs are listed, and the tab last open in each; kept while the game runs. */
    private static int group;
    private static final @Nullable CreativeModeTab[] LAST = new CreativeModeTab[3];

    private static final String[] HEAD_NAMES = {"gui.creative.group.game", "gui.creative.group.editor", "gui.creative.group.mods", "gui.creative.inventory"};

    private CreativeWindow(CreativeLayout layout, List<List<CreativeModeTab>> groups, @Nullable CreativeModeTab inventoryTab) {
        this.layout = layout;
        this.inventoryTab = inventoryTab;
        this.groups = groups;
        for (int i = 0; i < 3 && groups.get(group).isEmpty(); i++) group = i;
    }

    /** The window for a screen of this size, or null when it is too small for it. */
    public static @Nullable CreativeWindow create(Font font, int screenW, int screenH) {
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
        int longest = 0, most = 0;
        int[] heads = new int[4];
        for (int g = 0; g < 3; g++) {
            for (CreativeModeTab tab : byGroup.get(g)) longest = Math.max(longest, font.width(tab.getDisplayName()));
            most = Math.max(most, byGroup.get(g).size());
            heads[g] = byGroup.get(g).isEmpty() ? -1 : font.width(Component.translatable(HEAD_NAMES[g]));
        }
        heads[CreativeLayout.INVENTORY] = inventoryTab == null ? -1 : font.width(Component.translatable(HEAD_NAMES[CreativeLayout.INVENTORY]));
        CreativeLayout layout = CreativeLayout.compute(screenW, screenH, longest, most, heads);
        return layout.fits ? new CreativeWindow(layout, byGroup, inventoryTab) : null;
    }

    /** The tabs listed now. */
    private List<CreativeModeTab> listed() {
        return groups.get(group);
    }

    /** The tab in the list under a point of the window, or null. */
    public @Nullable CreativeModeTab tabAt(double x, double y) {
        if (!layout.list.contains(x, y)) return null;
        List<CreativeModeTab> tabs = listed();
        for (int i = 0; i < tabs.size(); i++) {
            if (layout.row(i, tabs.size(), listScroll).contains(x, y)) return tabs.get(i);
        }
        return null;
    }

    /** The group on top under a point of the window, or -1. */
    public int headAt(double x, double y) {
        for (int i = 0; i < layout.heads.length; i++) {
            if (layout.heads[i] != null && layout.heads[i].contains(x, y)) return i;
        }
        return -1;
    }

    /** Opens a group's list. Returns the tab to select with it: the one last open there, or its first. */
    public CreativeModeTab open(int head) {
        if (head == CreativeLayout.INVENTORY) return inventoryTab;
        if (head != group) {
            group = head;
            listScroll = 0;
        }
        CreativeModeTab last = LAST[head];
        return last != null && listed().contains(last) ? last : listed().getFirst();
    }

    public boolean onListBar(double x, double y) {
        return layout.maxListScroll(listed().size()) > 0 && layout.listBar().contains(x, y);
    }

    public void dragList(double y) {
        listScroll = layout.listScrollAt(listed().size(), y);
    }

    /** The button under a point of the window (CreativeLayout.EDIT...), or -1. */
    public int buttonAt(double x, double y) {
        for (int i = 0; i < layout.buttons.length; i++) {
            if (layout.buttons[i].contains(x, y)) return i;
        }
        return -1;
    }

    /** Scrolls the list with the mouse wheel; false when the mouse is not over it. */
    public boolean scrollList(double x, double y, double amount) {
        if (!layout.sidebar.contains(x, y)) return false;
        listScroll = Math.clamp(listScroll - (int) (amount * CreativeLayout.ROW), 0, layout.maxListScroll(listed().size()));
        return true;
    }

    /** Opens the tab's group and scrolls the list so the tab is in view. */
    public void reveal(CreativeModeTab tab) {
        for (int g = 0; g < groups.size(); g++) {
            int index = groups.get(g).indexOf(tab);
            if (index < 0) continue;
            if (g != group) listScroll = 0;
            group = g;
            LAST[g] = tab;
            int max = layout.maxListScroll(listed().size()), y = index * CreativeLayout.ROW;
            int lowest = Math.max(0, y + CreativeLayout.ROW - layout.list.h());
            listScroll = Math.clamp(listScroll, lowest, Math.max(lowest, Math.min(max, y)));
            return;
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

        // The groups on top: the open one in front of the window, the others behind it
        int openHead = inventory ? CreativeLayout.INVENTORY : group;
        int hoveredHead = headAt(mx, my);
        for (int i = 0; i < layout.heads.length; i++) {
            if (i != openHead) head(skin, font, i, hoveredHead, false);
        }
        skin.panel(CreativeLayout.TOP, layout.width, layout.height - CreativeLayout.TOP);
        head(skin, font, openHead, hoveredHead, true);

        // The open group's tabs
        List<CreativeModeTab> tabs = listed();
        Rect list = layout.list;
        skin.list(layout.sidebar);
        CreativeModeTab hoveredTab = draggingList ? null : tabAt(mx, my);
        g.enableScissor(left + list.x(), top + list.y(), left + list.right(), top + list.bottom());
        for (int i = 0; i < tabs.size(); i++) {
            Rect r = layout.row(i, tabs.size(), listScroll);
            if (r.bottom() <= list.y() || r.y() >= list.bottom()) continue;
            CreativeModeTab tab = tabs.get(i);
            skin.row(font, r, tab.getIconItem(), tab.getDisplayName(), tab == hoveredTab, tab == selected);
        }
        g.disableScissor();
        if (layout.maxListScroll(tabs.size()) > 0) {
            skin.listBar(layout.listBar(), layout.listThumb(tabs.size(), listScroll), draggingList || onListBar(mx, my));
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
        skin.undoArrow(layout.buttons[CreativeLayout.UNDO], !deleted.isEmpty());
        Rect lock = layout.buttons[CreativeLayout.LOCK];
        SlotLocks.drawLock(g, left + lock.x() + 6, top + lock.y() + 5);

        // Tooltips, when no item is on the cursor to cover
        if (hoveredHead >= 0) {
            // Their names are on them, when there is room.
            if (!layout.headNames) GuiUtil.tooltip(g, Component.translatable(HEAD_NAMES[hoveredHead]), mouseX, mouseY);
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

    private void head(CreativeSkin skin, Font font, int index, int hovered, boolean open) {
        Rect r = layout.heads[index];
        if (r == null) return;
        ItemStack icon = new ItemStack(switch (index) {
            case 0 -> Items.GRASS_BLOCK;
            case 1 -> Items.COMMAND_BLOCK;
            case 2 -> Items.BUNDLE;
            default -> Items.CHEST;
        });
        skin.head(font, r, layout.width, icon, layout.headNames ? Component.translatable(HEAD_NAMES[index]) : null, index == hovered, open);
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
