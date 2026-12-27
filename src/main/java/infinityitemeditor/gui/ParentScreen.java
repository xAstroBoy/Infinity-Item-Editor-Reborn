package infinityitemeditor.gui;

import infinityitemeditor.compat.CompatScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ContextMenu;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import org.joml.Vector2i;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A screen that returns to the screen that opened it. */
public abstract class ParentScreen extends CompatScreen {
    protected final @Nullable Screen parent;
    private @Nullable EditBox lastTextField;
    /** A status line shown at the bottom, such as an error from the last edit. */
    protected Component status = Component.empty();
    protected int statusColor = 0xFFFFFFFF;
    private long statusUntil;

    protected ParentScreen(Component title, @Nullable Screen parent) {
        super(title);
        this.parent = parent;
    }

    public @Nullable Screen getParent() {
        return parent;
    }

    public <T extends GuiEventListener & Renderable & NarratableEntry> T add(T widget) {
        return addRenderableWidget(widget);
    }

    public void open(Screen screen) {
        minecraft.gui.setScreen(screen);
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void setFocused(@Nullable GuiEventListener focused) {
        super.setFocused(focused);
        if (focused instanceof EditBox box) {
            lastTextField = box;
        }
    }

    /** The text field that had focus last, for inserting formatting codes. */
    public @Nullable EditBox lastTextField() {
        return lastTextField != null && children().contains(lastTextField) ? lastTextField : null;
    }

    public void showError(String message) {
        showStatus(Component.literal(message), StyleManager.get().errorColor());
    }

    public void showOk(Component message) {
        showStatus(message, StyleManager.get().okColor());
    }

    public void showStatus(Component message, int color) {
        status = message;
        statusColor = color;
        statusUntil = System.currentTimeMillis() + 6000;
    }

    protected StyledButton backButton(int x, int y, int w) {
        return add(StyledButton.of(x, y, w, 20, Component.translatable("gui.main.back"), this::onClose));
    }

    @Override
    protected void extractScreen(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        StyleManager.get().update();
        StyleManager.get().backdrop(g, width, height);
        extractContentBehind(g, mouseX, mouseY, partialTick);
        extractWidgets(g, mouseX, mouseY, partialTick);
        g.centeredText(font, title, width / 2, 6, StyleManager.get().accentColor());
        if (!status.getString().isEmpty() && System.currentTimeMillis() < statusUntil) {
            int w = font.width(status);
            int y = height - 34;
            g.fill(width / 2 - w / 2 - 3, y - 2, width / 2 + w / 2 + 3, y + 10, 0xC0000000);
            g.centeredText(font, status, width / 2, y, statusColor);
        }
        extractContentAbove(g, mouseX, mouseY, partialTick);
        if (popup != null) {
            g.nextStratum();
            popup.extract(g, mouseX, mouseY, width, height);
            // Tooltips of what's under the menu would cover it, so an empty one out of sight takes their place.
            g.setTooltipForNextFrame(font, List.of(FormattedCharSequence.EMPTY), (sw, sh, x, y, w, h) -> new Vector2i(-10000, -10000), mouseX, mouseY, true);
        }
    }

    /** A menu over the screen. The next click picks from it or closes it. */
    private @Nullable ContextMenu popup;

    public void popup(List<ContextMenu.Option> options, int x, int y) {
        popup = new ContextMenu(font, options, x, y, width, height);
    }

    /** Gives a click to the open menu. False if there's none. */
    protected boolean popupClicked(MouseButtonEvent event) {
        ContextMenu menu = popup;
        if (menu == null) return false;
        // An option may open another menu, which stays.
        if (!menu.click(event.x(), event.y()) && popup == menu) popup = null;
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        return popupClicked(event) || super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (popup == null) return super.mouseScrolled(x, y, dx, dy);
        popup.scroll(dy);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (popup != null && event.isEscape()) {
            popup = null;
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected void rebuildWidgets() {
        popup = null;
        super.rebuildWidgets();
    }

    /** Drawn after the background, before the widgets. */
    protected void extractContentBehind(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    }

    /** Drawn after the widgets. */
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
    }
}
