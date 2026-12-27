package infinityitemeditor.gui.widget;

import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.style.Style;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.function.Consumer;

/** A button with an item as its icon and the label beside it. The icon shrinks with a low button. */
public class IconButton extends StyledButton {
    /** What the button keeps free around its label. */
    public static final int ICON_TEXT = 28;

    private final ItemStack icon;

    public IconButton(int x, int y, int w, int h, Component text, ItemStack icon, Consumer<InputWithModifiers> action) {
        super(x, y, w, h, text, action);
        this.icon = icon;
    }

    @Override
    protected void extractLabel(GuiGraphicsExtractor g, Style style, boolean hovered) {
        var font = GuiUtil.font();
        int color = dimmed && !hovered ? style.mutedColor() : style.buttonTextColor(hovered, active, selected);
        g.text(font, GuiUtil.ellipsize(font, getMessage(), getWidth() - ICON_TEXT + 1), getX() + 24, getY() + (getHeight() - 8) / 2, color);
        int size = Math.min(16, getHeight() - 2);
        GuiUtil.bigItem(g, icon, getX() + 4 + (16 - size) / 2, getY() + (getHeight() - size) / 2, size / 16f);
    }
}
