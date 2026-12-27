package infinityitemeditor.gui.screen;

import infinityitemeditor.core.StyledText;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All lore lines in one text box, shown as they look, with the tooltip beside it. */
public class LoreEditorScreen extends RichTextScreen {
    /** Lines as they were, so ones you don't touch keep things text can't hold, such as translations. */
    private final Map<StyledText, Component> originals = new HashMap<>();

    public LoreEditorScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.loreeditor"), parent, session);
    }

    private StyledText current() {
        ItemLore lore = stack().get(DataComponents.LORE);
        if (lore == null) return new StyledText();
        for (Component line : lore.lines()) originals.putIfAbsent(StyledText.of(line), line);
        return StyledText.ofLines(lore.lines());
    }

    @Override
    protected RichTextBox createBox() {
        return new RichTextBox(current(), ItemLore.MAX_LINES, 65536, Style.EMPTY.withColor(ChatFormatting.DARK_PURPLE).withItalic(true), 0xF0100C14, this::write);
    }

    private void write() {
        if (box.text().isEmpty()) {
            setComponent(DataComponents.LORE, null);
            return;
        }
        List<Component> lines = new ArrayList<>();
        for (StyledText line : box.text().lines()) {
            Component original = originals.get(line);
            lines.add(original != null ? original : line.toComponent());
        }
        setComponent(DataComponents.LORE, new ItemLore(lines));
    }

    @Override
    protected List<StyledButton> buttons() {
        return List.of(
                button("gui.style.noitalic", box::noItalics),
                button("gui.style.lineup", () -> box.moveLine(-1)),
                button("gui.style.linedown", () -> box.moveLine(1)),
                button("gui.style.copycodes", this::copyCodes),
                button("gui.texteditor.json", () -> open(new ComponentFormScreen(this, session, DataComponents.LORE))));
    }

    @Override
    protected void init() {
        // The raw editor and Reset change the item behind the box.
        if (box != null) {
            StyledText now = current();
            if (!box.text().lines().equals(now.lines())) box.load(now);
        }
        super.init();
    }

    @Override
    protected void drawPreview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        drawTooltipPane(g, x, y, w, h);
    }
}
