package infinityitemeditor.gui.screen;

import infinityitemeditor.core.StyledText;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;

import java.util.List;

/** Edits a text component of the item (custom_name or item_name) as it looks, with the tooltip beside it. */
public class TextEditorScreen extends RichTextScreen {
    private final DataComponentType<Component> type;

    public TextEditorScreen(Screen parent, EditSession session, DataComponentType<Component> type) {
        super(Component.translatable(type == DataComponents.CUSTOM_NAME ? "gui.texteditor" : "gui.itemname"), parent, session);
        this.type = type;
    }

    private StyledText current() {
        Component name = stack().get(type);
        return name == null ? new StyledText() : StyledText.of(name);
    }

    @Override
    protected RichTextBox createBox() {
        // Custom names are italic unless told otherwise.
        Style base = Style.EMPTY.withColor(stack().getRarity().color()).withItalic(type == DataComponents.CUSTOM_NAME);
        return new RichTextBox(current(), 1, 4096, base, 0xF0100C14, this::write);
    }

    private void write() {
        setComponent(type, box.text().isEmpty() ? null : box.text().toComponent());
    }

    @Override
    protected List<StyledButton> buttons() {
        return List.of(
                button("gui.style.noitalic", box::noItalics),
                button("gui.style.copycodes", this::copyCodes),
                button("gui.texteditor.json", () -> open(new ComponentFormScreen(this, session, type))),
                button("gui.component.remove", () -> {
                    setComponent(type, null);
                    box.load(new StyledText());
                }));
    }

    @Override
    protected void init() {
        // The raw editor and Reset change the item behind the box.
        if (box != null && !box.text().equals(current())) box.load(current());
        super.init();
    }

    @Override
    protected void drawPreview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        drawTooltipPane(g, x, y, w, h);
    }
}
