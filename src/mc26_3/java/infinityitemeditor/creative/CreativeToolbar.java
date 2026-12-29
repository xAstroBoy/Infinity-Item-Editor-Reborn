package infinityitemeditor.creative;

import infinityitemeditor.ClientEvents;
import infinityitemeditor.creative.CreativeLayout.Rect;
import infinityitemeditor.gui.GuiUtil;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * The Edit, Save, Undo and Lock buttons and the delete slot (26.3): part of the compact window,
 * or added to the game's own creative inventory. Rects are relative to the window's corner.
 */
public record CreativeToolbar(Rect[] buttons, Rect delete) {
    /** How much taller the game's window gets for the row of buttons. */
    public static final int EXTRA = 22;
    /** The game's own window. */
    public static final int GAME_W = 195, GAME_H = 136;
    /** The height of the game's scrollbar, and what is left of it above the delete slot. */
    public static final int GAME_SCROLLBAR = 112, SCROLLBAR = GAME_SCROLLBAR - EXTRA;

    /** For the game's own window: the row goes under the hotbar, the delete slot where the survival tab has it. */
    public static CreativeToolbar forGameScreen() {
        int left = 8, right = 190, y = 133, h = CreativeLayout.BUTTON_H, square = h + 3;
        int wide = (right - left - 2 * square - 3) / 2;
        return new CreativeToolbar(new Rect[]{
                new Rect(left, y, wide, h),
                new Rect(left + wide + 3, y, wide, h),
                new Rect(right - square - h, y, h, h),
                new Rect(right - h, y, h, h)}, new Rect(172, 111, 18, 18));
    }

    /** Whether the game's window still fits with the row added, its tabs included. */
    public static boolean fits(int screenH) {
        return screenH >= GAME_H + EXTRA + 2 * CreativeLayout.TOP;
    }

    /** The button under a point of the window (CreativeLayout.EDIT...), or -1. */
    public int buttonAt(double x, double y) {
        for (int i = 0; i < buttons.length; i++) {
            if (buttons[i].contains(x, y)) return i;
        }
        return -1;
    }

    /** Draws the delete slot, which the survival inventory tab has already. */
    void drawDelete(GuiGraphicsExtractor g, Font font, CreativeSkin skin, int left, int top, double mx, double my) {
        skin.slot(font, delete.x() + 1, delete.y() + 1, true);
        if (delete.contains(mx, my)) {
            g.fill(left + delete.x() + 1, top + delete.y() + 1, left + delete.right() - 1, top + delete.bottom() - 1, 0x80FFFFFF);
        }
    }

    void drawButtons(GuiGraphicsExtractor g, Font font, CreativeSkin skin, int left, int top, double mx, double my) {
        boolean canUndo = !DeletedItems.last().isEmpty();
        int hovered = buttonAt(mx, my);
        named(g, font, skin, left, top, CreativeLayout.EDIT, hovered, new ItemStack(Items.ANVIL), "gui.creative.edit");
        named(g, font, skin, left, top, CreativeLayout.SAVE, hovered, new ItemStack(Items.BOOKSHELF), "gui.creative.save");
        Rect undo = buttons[CreativeLayout.UNDO], lock = buttons[CreativeLayout.LOCK];
        skin.button(undo, hovered == CreativeLayout.UNDO, canUndo, false);
        skin.undoArrow(undo, canUndo);
        skin.button(lock, hovered == CreativeLayout.LOCK, true, SlotLocks.lockMode);
        SlotLocks.drawLock(g, left + lock.x() + 6, top + lock.y() + 5);
    }

    private void named(GuiGraphicsExtractor g, Font font, CreativeSkin skin, int left, int top, int index, int hovered, ItemStack icon, String label) {
        Rect r = buttons[index];
        boolean isHovered = hovered == index;
        skin.button(r, isHovered, true, false);
        Component text = Component.translatable(label);
        int contentW = 16 + 3 + font.width(text);
        if (contentW > r.w() - 4) {
            // A long translation: the icon alone, its name in the tooltip.
            g.item(icon, left + r.x() + (r.w() - 16) / 2, top + r.y() + 1);
            return;
        }
        int x = left + r.x() + (r.w() - contentW) / 2;
        g.item(icon, x, top + r.y() + 1);
        g.text(font, text, x + 19, top + r.y() + 5, skin.buttonTextColor(isHovered, true, false));
    }

    /** The tooltip of what is under the mouse; false when that is none of these. */
    boolean tooltip(GuiGraphicsExtractor g, int mouseX, int mouseY, double mx, double my, boolean withDelete, ItemStack carried) {
        int button = buttonAt(mx, my);
        if (button >= 0) {
            GuiUtil.tooltip(g, buttonTip(button, DeletedItems.last(), carried), mouseX, mouseY);
            return true;
        }
        if (!withDelete || !delete.contains(mx, my)) return false;
        GuiUtil.tooltip(g, List.of(Component.translatable("gui.creative.delete.tip"),
                Component.translatable("gui.creative.delete.key").withStyle(ChatFormatting.GRAY),
                Component.translatable("gui.creative.delete.all").withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
        return true;
    }

    /** Adds the row and the delete slot to the game's own window, over its picture and under its slots' items. */
    public void drawOnGameScreen(GuiGraphicsExtractor g, Font font, int left, int top, int mouseX, int mouseY,
                                 boolean inventoryTab, boolean scrollbar, @Nullable ItemStack carried) {
        CreativeSkin skin = new CreativeSkin(g, left, top);
        double mx = mouseX - left, my = mouseY - top;
        skin.extendGameWindow(!inventoryTab, scrollbar);
        if (!inventoryTab) drawDelete(g, font, skin, left, top, mx, my);
        drawButtons(g, font, skin, left, top, mx, my);
        tooltip(g, mouseX, mouseY, mx, my, !inventoryTab, carried == null ? ItemStack.EMPTY : carried);
    }

    private static List<Component> buttonTip(int button, ItemStack deleted, ItemStack carried) {
        return switch (button) {
            case CreativeLayout.EDIT -> List.of(
                    Component.translatable(carried.isEmpty() ? "gui.creative.edit.hand" : "gui.creative.edit.cursor"),
                    Component.translatable("gui.creative.edit.key", ClientEvents.editorKeyName()).withStyle(ChatFormatting.GRAY));
            case CreativeLayout.SAVE -> List.of(
                    Component.translatable(carried.isEmpty() ? "gui.creative.save.hand" : "gui.creative.save.cursor"),
                    Component.translatable("gui.creative.save.key", ClientEvents.saveKeyName()).withStyle(ChatFormatting.GRAY));
            case CreativeLayout.UNDO -> deleted.isEmpty()
                    ? List.of(Component.translatable("gui.creative.undo.none"))
                    : List.of(DeletedItems.lastCount() > 1
                                    ? Component.translatable("gui.creative.undo.tip.many", DeletedItems.lastCount())
                                    : Component.translatable("gui.creative.undo.tip", deleted.getHoverName()),
                            Component.translatable("gui.creative.undo.key").withStyle(ChatFormatting.GRAY));
            default -> List.of(
                    Component.translatable(SlotLocks.lockMode ? "gui.creative.lock.tip.on" : "gui.creative.lock.tip"),
                    Component.translatable("gui.creative.lock.key").withStyle(ChatFormatting.GRAY),
                    Component.translatable("gui.creative.unlockall.key").withStyle(ChatFormatting.GRAY));
        };
    }
}
