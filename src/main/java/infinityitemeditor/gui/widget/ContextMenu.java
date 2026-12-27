package infinityitemeditor.gui.widget;

import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;

/**
 * A right-click menu (the original's ContextMenu and INBTOption, which were left as stubs).
 * Options can be disabled and can open a sub menu to the side.
 */
public class ContextMenu {
    /** One entry: its name, whether it can be used now, its sub options and what it does. */
    public interface Option {
        Component getOptionName();

        default boolean isEnabled() {
            return true;
        }

        default @Nullable List<Option> getSubOptions() {
            return null;
        }

        void onClicked();

        static Option of(Component name, Runnable action) {
            return of(name, () -> true, action);
        }

        static Option of(Component name, BooleanSupplier enabled, Runnable action) {
            return new Option() {
                @Override
                public Component getOptionName() {
                    return name;
                }

                @Override
                public boolean isEnabled() {
                    return enabled.getAsBoolean();
                }

                @Override
                public void onClicked() {
                    action.run();
                }
            };
        }

        static Option sub(Component name, List<Option> options) {
            return new Option() {
                @Override
                public Component getOptionName() {
                    return name;
                }

                @Override
                public List<Option> getSubOptions() {
                    return options;
                }

                @Override
                public void onClicked() {
                }
            };
        }
    }

    private static final int ROW = 12;
    private final Font font;
    private final List<Option> options;
    private int x, y;
    private final int w;
    private @Nullable ContextMenu sub;
    private int subIndex = -1;

    public ContextMenu(Font font, List<Option> options, int x, int y, int screenW, int screenH) {
        this.font = font;
        this.options = new ArrayList<>(options);
        int width = 40;
        for (Option o : options) width = Math.max(width, font.width(o.getOptionName()) + 16);
        this.w = width;
        this.x = Math.min(x, screenW - w - 2);
        rows = Math.clamp((screenH - 8) / ROW, 1, Math.max(1, options.size()));
        this.y = Math.max(2, Math.min(y, screenH - height()));
    }

    /** Rows shown at once; a longer list scrolls. */
    private final int rows;
    private int scroll;

    private int height() {
        return rows * ROW + 4;
    }

    public void scroll(double dy) {
        scroll = Math.clamp(scroll - (int) Math.signum(dy) * 2, 0, Math.max(0, options.size() - rows));
    }

    private boolean inside(double mx, double my) {
        return mx >= x && mx < x + w && my >= y && my < y + height();
    }

    private int rowAt(double mx, double my) {
        if (!inside(mx, my)) return -1;
        int row = (int) ((my - y - 2) / ROW);
        return row >= 0 && row < rows && row + scroll < options.size() ? row + scroll : -1;
    }

    public void extract(GuiGraphicsExtractor g, int mouseX, int mouseY, int screenW, int screenH) {
        int accent = StyleManager.get().accentColor();
        g.fill(x, y, x + w, y + height(), 0xF0101010);
        g.outline(x, y, w, height(), accent);
        int hovered = rowAt(mouseX, mouseY);
        if (options.size() > rows) {
            int track = height() - 4, bar = Math.max(6, track * rows / options.size());
            int by = y + 2 + (track - bar) * scroll / (options.size() - rows);
            g.fill(x + w - 3, by, x + w - 1, by + bar, accent);
        }
        for (int i = scroll; i < Math.min(options.size(), scroll + rows); i++) {
            Option o = options.get(i);
            int ry = y + 2 + (i - scroll) * ROW;
            boolean enabled = o.isEnabled();
            if (i == hovered && enabled) g.fill(x + 1, ry, x + w - 1, ry + ROW, 0x50FFFFFF);
            g.text(font, o.getOptionName(), x + 4, ry + 2, enabled ? 0xFFFFFFFF : 0xFF707070);
            if (o.getSubOptions() != null) g.text(font, ">", x + w - 8, ry + 2, accent);
        }
        if (hovered >= 0 && hovered != subIndex) {
            List<Option> subs = options.get(hovered).getSubOptions();
            subIndex = hovered;
            sub = subs != null && options.get(hovered).isEnabled() ? new ContextMenu(font, subs, x + w - 1, y + 2 + (hovered - scroll) * ROW, screenW, screenH) : null;
        }
        if (sub != null) sub.extract(g, mouseX, mouseY, screenW, screenH);
    }

    /** Handles a click; returns false when it fell outside, so the menu should close. */
    public boolean click(double mx, double my) {
        if (sub != null && sub.click(mx, my)) return true;
        int row = rowAt(mx, my);
        if (row < 0) return inside(mx, my);
        Option o = options.get(row);
        if (!o.isEnabled() || o.getSubOptions() != null) return true;
        o.onClicked();
        return false;
    }
}
