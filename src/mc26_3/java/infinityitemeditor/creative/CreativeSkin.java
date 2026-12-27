package infinityitemeditor.creative;

import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout.Rect;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Draws the parts of the compact creative window (26.3), in the editor's style or as the game
 * draws its own creative inventory. The game's look is cut from the game's textures, so resource
 * packs change it too. Rects are relative to the window; left and top are its corner on screen.
 */
final class CreativeSkin {
    private static final Identifier ITEMS = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_items.png");
    private static final Identifier INVENTORY = Identifier.withDefaultNamespace("textures/gui/container/creative_inventory/tab_inventory.png");
    private static final Identifier SLOT = Identifier.withDefaultNamespace("container/slot");
    private static final Identifier SCROLLER = Identifier.withDefaultNamespace("container/creative_inventory/scroller");
    private static final Identifier SCROLLER_DISABLED = Identifier.withDefaultNamespace("container/creative_inventory/scroller_disabled");
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final Identifier BUTTON_DISABLED = Identifier.withDefaultNamespace("widget/button_disabled");
    private static final Identifier FIELD = Identifier.withDefaultNamespace("widget/text_field");
    private static final Identifier FIELD_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/text_field_highlighted");
    /** The game's tabs above its window: the left end's, one between, the right end's. */
    private static final Identifier[] TABS = {tabTexture("unselected_1"), tabTexture("unselected_2"), tabTexture("unselected_7")};
    private static final Identifier[] TABS_SELECTED = {tabTexture("selected_1"), tabTexture("selected_2"), tabTexture("selected_7")};
    private static final int TAB_W = 26, TAB_H = 32, TAB_EDGE = 8;
    private static final String[] UNDO_ARROW = {
            "...X......",
            "..XX......",
            ".XXXXXXX..",
            "XXXXXXXXX.",
            ".XXXXXXXXX",
            "..XX...XXX",
            "...X....XX",
            "........XX",
            ".....XXXX.",
            ".....XXX.."};

    /** The size of the game's picture in its texture, and the part of it that is border. */
    private static final int PICTURE_W = 195, PICTURE_H = 136, EDGE = 5;

    private final GuiGraphicsExtractor g;
    private final Style style = StyleManager.get();
    private final boolean minecraft = Config.get().creativeLook == CreativeLook.MINECRAFT;
    private final int left, top;

    CreativeSkin(GuiGraphicsExtractor g, int left, int top) {
        this.g = g;
        this.left = left;
        this.top = top;
    }

    /** A part of one of the game's pictures, stretched to w x h. */
    private void part(Identifier texture, int x, int y, int u, int v, int w, int h, int srcW, int srcH) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, v, w, h, srcW, srcH, 256, 256);
    }

    private static Identifier tabTexture(String name) {
        return Identifier.withDefaultNamespace("textures/gui/sprites/container/creative_inventory/tab_top_" + name + ".png");
    }

    /** The window's background, from y down. */
    void panel(int y, int w, int h) {
        int top = this.top + y;
        if (!minecraft) {
            style.panel(g, left, top, w, h);
            return;
        }
        int e = EDGE, r = PICTURE_W - e, b = PICTURE_H - e;
        int right = left + w - e, bottom = top + h - e, midW = w - 2 * e, midH = h - 2 * e;
        part(ITEMS, left, top, 0, 0, e, e, e, e);
        part(ITEMS, right, top, r, 0, e, e, e, e);
        part(ITEMS, left, bottom, 0, b, e, e, e, e);
        part(ITEMS, right, bottom, r, b, e, e, e, e);
        // The edges and the middle, from a plain spot beside the title.
        part(ITEMS, left + e, top, e, 0, midW, e, 8, e);
        part(ITEMS, left + e, bottom, e, b, midW, e, 8, e);
        part(ITEMS, left, top + e, 0, e, e, midH, e, 8);
        part(ITEMS, right, top + e, r, e, e, midH, e, 8);
        part(ITEMS, left + e, top + e, e, e, midW, midH, 8, 8);
    }

    /** Titles and captions: dark without a shadow on the game's light panel. */
    void label(Font font, Component text, int x, int y, boolean muted) {
        if (minecraft) g.text(font, text, left + x, top + y, 0xFF404040, false);
        else g.text(font, text, left + x, top + y, muted ? style.mutedColor() : style.textColor());
    }

    /**
     * A tab on top of the window, made as wide as its name needs. The others go behind the
     * window and the selected one in front of it, so it opens into the window.
     */
    void head(Font font, Rect r, int windowW, ItemStack icon, @Nullable Component name, boolean hovered, boolean selected) {
        int x = left + r.x(), y = top + r.y();
        int textColor;
        if (minecraft) {
            Identifier texture = (selected ? TABS_SELECTED : TABS)[r.x() == 0 ? 0 : r.right() == windowW ? 2 : 1];
            int e = TAB_EDGE;
            tabPart(texture, x, y, 0, e, e);
            tabPart(texture, x + e, y, e, r.w() - 2 * e, TAB_W - 2 * e);
            tabPart(texture, x + r.w() - e, y, TAB_W - e, e, e);
            if (hovered && !selected) g.fill(x + 3, y + 5, x + r.w() - 3, y + r.h(), 0x30FFFFFF);
            textColor = selected ? 0xFF404040 : 0xFFFFFFFF;
        } else {
            style.button(g, x, y + 2, r.w(), r.h() - 3, hovered, true, selected);
            textColor = style.buttonTextColor(hovered, true, selected);
        }
        g.item(icon, x + 6, y + 8);
        if (name != null) g.text(font, name, x + 25, y + 12, textColor, !(minecraft && selected));
    }

    private void tabPart(Identifier texture, int x, int y, int u, int w, int srcW) {
        g.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, u, 0, w, TAB_H, srcW, TAB_H, TAB_W, TAB_H);
    }

    /** The frame around the list of tabs, sunk in like a slot. */
    void list(Rect r) {
        int x = left + r.x(), y = top + r.y(), right = x + r.w(), bottom = y + r.h();
        if (!minecraft) {
            g.fill(x, y, right, bottom, 0x60000000);
            g.outline(x, y, r.w(), r.h(), style.mutedColor());
            return;
        }
        g.fill(x, y, right, bottom, 0xFF373737);
        g.fill(x + 1, y + 1, right, bottom, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, 0xFF8B8B8B);
    }

    /** A tab in the list: its icon and its name, smaller when it has to be, never cut. */
    void row(Font font, Rect r, ItemStack icon, Component name, boolean hovered, boolean selected) {
        int x = left + r.x(), y = top + r.y();
        int textColor;
        if (minecraft) {
            if (selected) {
                g.fill(x, y, x + r.w(), y + r.h(), 0xFFFFFFFF);
                g.fill(x + 1, y + 1, x + r.w() - 1, y + r.h() - 1, 0xFFC6C6C6);
            } else if (hovered) {
                g.fill(x, y, x + r.w(), y + r.h(), 0x40FFFFFF);
            }
            textColor = selected ? 0xFF404040 : 0xFFFFFFFF;
        } else {
            if (selected || hovered) style.button(g, x, y, r.w(), r.h(), hovered, true, selected);
            textColor = selected || hovered ? style.buttonTextColor(hovered, true, selected) : style.textColor();
        }
        g.item(icon, x + 2, y + 1);
        int room = r.w() - 21 - 3, width = font.width(name);
        float scale = width > room ? room / (float) width : 1f;
        g.pose().pushMatrix();
        g.pose().translate(x + 21, y + 9 - 4 * scale);
        g.pose().scale(scale, scale);
        g.text(font, name, 0, 0, textColor, !(minecraft && selected));
        g.pose().popMatrix();
    }

    void listBar(Rect bar, Rect thumb, boolean hovered) {
        int x = left + thumb.x(), y = top + thumb.y(), right = x + thumb.w(), bottom = y + thumb.h();
        g.fill(left + bar.x(), top + bar.y(), left + bar.right(), top + bar.bottom(), minecraft ? 0xFF555555 : 0x60000000);
        if (!minecraft) {
            g.fill(x + 1, y, right, bottom, hovered ? style.accentColor() : style.mutedColor());
            return;
        }
        g.fill(x, y, right, bottom, 0xFF373737);
        g.fill(x, y, right - 1, bottom - 1, 0xFFFFFFFF);
        g.fill(x + 1, y + 1, right - 1, bottom - 1, hovered ? 0xFFDDDDDD : 0xFFC6C6C6);
    }

    /** The arrow on the Undo button. */
    void undoArrow(Rect r, boolean active) {
        int x = left + r.x() + 4, y = top + r.y() + 4;
        if (active) pixels(UNDO_ARROW, x + 1, y + 1, 0xFF3F3F3F);
        pixels(UNDO_ARROW, x, y, minecraft ? active ? 0xFFFFFFFF : 0xFF808080 : active ? style.textColor() : style.mutedColor());
    }

    private void pixels(String[] picture, int x, int y, int color) {
        for (int row = 0; row < picture.length; row++) {
            String line = picture[row];
            for (int from = line.indexOf('X'); from >= 0; ) {
                int to = from;
                while (to < line.length() && line.charAt(to) == 'X') to++;
                g.fill(x + from, y + row, x + to, y + row + 1, color);
                from = line.indexOf('X', to);
            }
        }
    }

    void field(Rect r, boolean active) {
        int x = left + r.x(), y = top + r.y();
        if (minecraft) {
            g.blitSprite(RenderPipelines.GUI_TEXTURED, active ? FIELD_HIGHLIGHTED : FIELD, x, y, r.w(), r.h());
        } else {
            g.fill(x, y, x + r.w(), y + r.h(), 0xC0000000);
            g.outline(x, y, r.w(), r.h(), active ? style.accentColor() : style.mutedColor());
        }
    }

    /** A hint or an inactive sign, on a dark ground. */
    void hint(Font font, Component text, int x, int y) {
        g.text(font, text, left + x, top + y, minecraft ? 0xFFA0A0A0 : style.mutedColor());
    }

    /** A slot's frame; x and y are its item's corner. */
    void slot(Font font, int x, int y, boolean delete) {
        if (minecraft) {
            if (delete) part(INVENTORY, left + x - 1, top + y - 1, 172, 111, 18, 18, 18, 18);
            else g.blitSprite(RenderPipelines.GUI_TEXTURED, SLOT, left + x - 1, top + y - 1, 18, 18);
            return;
        }
        style.slot(g, left + x - 1, top + y - 1, CreativeLayout.SLOT, false);
        if (delete) g.text(font, "✕", left + x + 5, top + y + 4, style.errorColor());
    }

    /** The box behind the player. */
    void doll(Rect r) {
        int x = left + r.x(), y = top + r.y(), right = left + r.right(), bottom = top + r.bottom();
        if (minecraft) {
            // The game's own box with its frame, one unit bigger all around.
            part(INVENTORY, x - 1, y - 1, 72, 5, r.w() + 2, r.h() + 2, 34, 45);
        } else {
            g.fill(x, y, right, bottom, 0xFF000000);
        }
    }

    void scrollbar(Rect bar, Rect thumb, boolean hovered, boolean canScroll, boolean scrolling) {
        int x = left + bar.x(), y = top + bar.y();
        if (!minecraft) {
            g.fill(x, y, x + bar.w(), y + bar.h(), 0x60000000);
            style.button(g, left + thumb.x(), top + thumb.y(), thumb.w(), thumb.h(), scrolling || hovered, canScroll, scrolling);
            return;
        }
        // The groove in the game's picture is 14 wide, from 174,17 down to 128.
        int w = bar.w() + 2, h = bar.h() + 2;
        part(ITEMS, x - 1, y - 1, 174, 17, w, 2, 14, 2);
        part(ITEMS, x - 1, y + 1, 174, 19, w, h - 3, 14, 8);
        part(ITEMS, x - 1, y - 2 + h, 174, 128, w, 1, 14, 1);
        g.blitSprite(RenderPipelines.GUI_TEXTURED, canScroll ? SCROLLER : SCROLLER_DISABLED, left + thumb.x(), top + thumb.y(), 12, 15);
    }

    void button(Rect r, boolean hovered, boolean active, boolean selected) {
        int x = left + r.x(), y = top + r.y();
        if (!minecraft) {
            style.button(g, x, y, r.w(), r.h(), hovered, active, selected);
            return;
        }
        Identifier sprite = !active ? BUTTON_DISABLED : hovered ? BUTTON_HIGHLIGHTED : BUTTON;
        g.blitSprite(RenderPipelines.GUI_TEXTURED, sprite, x, y, r.w(), r.h());
        // Switched on: a gold frame, as the padlocks are gold.
        if (selected) g.outline(x, y, r.w(), r.h(), 0xFFFFC83D);
    }

    int buttonTextColor(boolean hovered, boolean active, boolean selected) {
        return minecraft ? active ? 0xFFFFFFFF : 0xFFA0A0A0 : style.buttonTextColor(hovered, active, selected);
    }
}
