package infinityitemeditor.gui.widget;

import infinityitemeditor.compat.CompatButton;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

/** A button drawn with the active style. The action receives the input, so it can check Shift. */
public class StyledButton extends CompatButton {
    protected Consumer<InputWithModifiers> action;
    protected boolean selected;
    private float hoverAmount;
    private long lastFrameMs;

    public StyledButton(int x, int y, int w, int h, Component text, Consumer<InputWithModifiers> action) {
        super(x, y, w, h, text);
        this.action = action;
    }

    public static StyledButton of(int x, int y, int w, int h, Component text, Runnable action) {
        return new StyledButton(x, y, w, h, text, input -> action.run());
    }

    public StyledButton tooltip(Component text) {
        setTooltip(Tooltip.create(text));
        return this;
    }

    public StyledButton active(boolean active) {
        this.active = active;
        return this;
    }

    public StyledButton selected(boolean selected) {
        this.selected = selected;
        return this;
    }

    public boolean isSelected() {
        return selected;
    }

    /** A dimmed label: the button works, but its editor is not normally used by the item. */
    protected boolean dimmed;

    public StyledButton dimmed(boolean dimmed) {
        this.dimmed = dimmed;
        return this;
    }

    @Override
    public void onPress(InputWithModifiers input) {
        if (action != null) action.accept(input);
    }

    @Override
    protected void extractButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Style style = StyleManager.get();
        boolean hovered = highlighted();
        long now = net.minecraft.util.Util.getMillis();
        float dt = lastFrameMs == 0 ? 0.016f : Math.min(0.1f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;
        float target = hovered && active ? 1f : 0f;
        hoverAmount += (target - hoverAmount) * Math.min(1f, dt * 14f);
        style.button(g, getX(), getY(), getWidth(), getHeight(), hovered, active, selected, hoverAmount);
        extractLabel(g, style, hovered);
    }

    /** A label too wide for the button goes on more lines instead of being cut; the button must be high enough for them. */
    protected boolean wrap;

    public StyledButton wrap(boolean wrap) {
        this.wrap = wrap;
        return this;
    }

    protected void extractLabel(GuiGraphicsExtractor g, Style style, boolean hovered) {
        var font = GuiUtil.font();
        int color = dimmed && !hovered ? style.mutedColor() : style.buttonTextColor(hovered, active, selected);
        if (wrap && font.width(getMessage()) > getWidth() - 6) {
            var lines = font.split(getMessage(), Math.max(1, getWidth() - 8));
            int y = getY() + (getHeight() - (lines.size() * 10 - 2)) / 2;
            for (var line : lines) {
                g.text(font, line, getX() + (getWidth() - font.width(line)) / 2, y, color);
                y += 10;
            }
            return;
        }
        var text = GuiUtil.ellipsize(font, getMessage(), getWidth() - 6);
        int textX = getX() + (getWidth() - font.width(text)) / 2;
        g.text(font, text, textX, getY() + (getHeight() - 8) / 2, color);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
