package infinityitemeditor.gui.screen;

import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.StyleTools;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** A text editor on the left, with colors and a live preview on the right. */
public abstract class RichTextScreen extends ItemEditScreen {
    /** Kept when the window is resized, so undo keeps working. */
    protected RichTextBox box;
    protected int rightX, rightW, previewTop, previewBottom;

    protected RichTextScreen(Component title, Screen parent, EditSession session) {
        super(title, parent, session);
        // The preview is on the right instead.
        showPreview = false;
        showDummy = false;
    }

    protected abstract RichTextBox createBox();

    /** Adds what's above the text box and returns where the box starts. */
    protected int addTop(int x, int y, int w) {
        return y;
    }

    /** The buttons under the text box; they're placed for you. */
    protected abstract List<StyledButton> buttons();

    protected abstract void drawPreview(GuiGraphicsExtractor g, int x, int y, int w, int h);

    @Override
    protected void init() {
        if (box == null) box = createBox();
        rightW = Math.clamp(width / 3, 130, 220);
        rightX = width - rightW - 8;
        int leftW = rightX - 16, bottom = height - 28;
        int top = addTop(8, 20, leftW);
        List<StyledButton> buttons = new ArrayList<>();
        buttons.add(button("gui.style.rainbowmode", () -> {
            RichTextBox.setRainbow(!RichTextBox.rainbow());
            rebuildWidgets();
        }).selected(RichTextBox.rainbow()));
        buttons.addAll(buttons());
        List<List<StyledButton>> rows = rows(buttons, leftW);
        int buttonsTop = bottom + 2 - rows.size() * 22;
        box.place(8, top, leftW, buttonsTop - 4 - top);
        add(box);
        for (int i = 0; i < rows.size(); i++) addRow(rows.get(i), 8, buttonsTop + i * 22, leftW);
        previewTop = StyleTools.add(this, box, rightX, 20, rightW) + 2;
        previewBottom = bottom;
        addFooter();
        setInitialFocus(box);
    }

    /** The least width that shows the whole label. */
    private int needs(StyledButton button) {
        return font.width(button.getMessage()) + 12;
    }

    /** Splits the buttons over as many rows as their labels need. */
    private List<List<StyledButton>> rows(List<StyledButton> buttons, int w) {
        List<List<StyledButton>> rows = new ArrayList<>();
        int used = w + 1;
        for (StyledButton button : buttons) {
            if (used + 2 + needs(button) > w) {
                rows.add(new ArrayList<>());
                used = -2;
            }
            rows.getLast().add(button);
            used += 2 + needs(button);
        }
        return rows;
    }

    /** Places a row, with the room left over shared between the buttons. */
    private void addRow(List<StyledButton> row, int x, int y, int w) {
        int spare = w + 2;
        for (StyledButton button : row) spare -= needs(button) + 2;
        for (int i = 0; i < row.size(); i++) {
            StyledButton button = row.get(i);
            int extra = Math.max(0, spare) / (row.size() - i);
            spare -= extra;
            button.setX(x);
            button.setY(y);
            button.setWidth(needs(button) + extra);
            add(button);
            x += button.getWidth() + 2;
        }
    }

    protected static StyledButton button(String key, Runnable action) {
        return StyledButton.of(0, 0, 10, 20, Component.translatable(key), action).tooltip(Component.translatable(key + ".tooltip"));
    }

    protected void copyCodes() {
        minecraft.keyboardHandler.setClipboard(box.text().toCodes());
        showOk(Component.translatable("gui.main.copied"));
    }

    /** Back to the text after using a button or the color picker, so typing goes on. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (minecraft.gui.screen() == this && !(getFocused() instanceof EditBox)) setFocused(box);
        return handled;
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        int h = previewBottom - previewTop;
        if (h >= 20) drawPreview(g, rightX, previewTop, rightW, h);
        if (!stack().isEmpty()) drawSafetyBadge(g, mouseX, mouseY, width - 14, 6);
    }
}
