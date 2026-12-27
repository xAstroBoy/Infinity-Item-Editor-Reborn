package infinityitemeditor.gui;

import infinityitemeditor.util.Color;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

public final class GuiUtil {
    private GuiUtil() {
    }

    public static Font font() {
        return Minecraft.getInstance().font;
    }

    public static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && my >= y && mx < x + w && my < y + h;
    }

    public static int lerpColor(int a, int b, float t) {
        int aa = a >>> 24, ar = a >> 16 & 0xFF, ag = a >> 8 & 0xFF, ab = a & 0xFF;
        int ba = b >>> 24, br = b >> 16 & 0xFF, bg = b >> 8 & 0xFF, bb = b & 0xFF;
        return (int) (aa + (ba - aa) * t) << 24 | (int) (ar + (br - ar) * t) << 16 | (int) (ag + (bg - ag) * t) << 8 | (int) (ab + (bb - ab) * t);
    }

    /** A left-to-right gradient, drawn as one-pixel columns. */
    public static void horizontalGradient(GuiGraphicsExtractor g, int x1, int y1, int x2, int y2, int left, int right) {
        int w = x2 - x1;
        if (w <= 0) return;
        for (int i = 0; i < w; i++) {
            g.fill(x1 + i, y1, x1 + i + 1, y2, lerpColor(left, right, w == 1 ? 0 : i / (float) (w - 1)));
        }
    }

    /** A hue bar from red through all hues back to red, left to right. */
    public static void hueBar(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        for (int i = 0; i < w; i++) {
            g.fill(x + i, y, x + i + 1, y + h, Color.HSBtoRGB(i / (float) w, 1f, 1f));
        }
    }

    /** Saturation left to right, brightness top to bottom, for one hue. */
    public static void saturationBrightness(GuiGraphicsExtractor g, int x, int y, int w, int h, float hue) {
        for (int i = 0; i < w; i++) {
            int top = Color.HSBtoRGB(hue, i / (float) (w - 1), 1f);
            g.fillGradient(x + i, y, x + i + 1, y + h, top, 0xFF000000);
        }
    }

    /** A checkerboard, shown behind transparent colors. */
    public static void checker(GuiGraphicsExtractor g, int x, int y, int w, int h, int cell) {
        for (int cy = 0; cy < h; cy += cell) {
            for (int cx = 0; cx < w; cx += cell) {
                boolean dark = ((cx / cell) + (cy / cell)) % 2 == 0;
                g.fill(x + cx, y + cy, Math.min(x + cx + cell, x + w), Math.min(y + cy + cell, y + h), dark ? 0xFF999999 : 0xFFDDDDDD);
            }
        }
    }

    /** Draws an item scaled up, its top-left corner at x, y. */
    public static void bigItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, float scale) {
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.item(stack, 0, 0);
        g.pose().popMatrix();
    }

    /** The grid cell, in GUI units, for items drawn at the given scale. */
    public static int gridCell(float scale) {
        return Math.round(16 * scale) + 4;
    }

    /**
     * The item scale for a grid of items: the zoom when one is chosen (above 0), otherwise big
     * enough to see (about {@code minPixels} screen pixels an item) and few enough to stay smooth
     * (at most {@code maxVisible} items, each drawn every frame).
     */
    public static float gridScale(float zoom, int areaW, int areaH, int minPixels, int maxVisible) {
        if (zoom > 0) return zoom;
        double guiScale = Minecraft.getInstance().getWindow().getGuiScale();
        float scale = Math.max(1f, (float) Math.ceil(minPixels / (16 * guiScale) * 2) / 2f);
        while (scale < 6f && (areaW / gridCell(scale)) * (areaH / gridCell(scale)) > maxVisible) scale += 0.5f;
        return scale;
    }

    /** Draws an item at a grid scale, with its count and damage bar when asked. */
    public static void gridItem(GuiGraphicsExtractor g, ItemStack stack, int x, int y, float scale, boolean decorations) {
        if (scale == 1f) {
            g.item(stack, x, y);
            if (decorations) g.itemDecorations(font(), stack, x, y);
            return;
        }
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale(scale, scale);
        g.item(stack, 0, 0);
        if (decorations) g.itemDecorations(font(), stack, 0, 0);
        g.pose().popMatrix();
    }

    /** A tooltip with its line breaks, which the game's own shows as an "LF" box, and long lines wrapped. */
    public static void tooltip(GuiGraphicsExtractor g, List<Component> lines, int mouseX, int mouseY) {
        List<FormattedCharSequence> split = new ArrayList<>();
        for (Component line : lines) split.addAll(font().split(line, 260));
        g.setTooltipForNextFrame(font(), split, mouseX, mouseY);
    }

    public static void tooltip(GuiGraphicsExtractor g, Component text, int mouseX, int mouseY) {
        tooltip(g, List.of(text), mouseX, mouseY);
    }

    /** The text cut to fit in width, with "..." added when cut. */
    public static FormattedCharSequence ellipsize(Font font, Component text, int width) {
        if (font.width(text) <= width) return text.getVisualOrderText();
        int dots = font.width("...");
        FormattedText cut = font.substrByWidth(text, Math.max(0, width - dots));
        return FormattedCharSequence.composite(Language().getVisualOrder(cut), FormattedCharSequence.forward("...", net.minecraft.network.chat.Style.EMPTY));
    }

    public static String ellipsize(Font font, String text, int width) {
        if (font.width(text) <= width) return text;
        return font.plainSubstrByWidth(text, Math.max(0, width - font.width("..."))) + "...";
    }

    private static net.minecraft.locale.Language Language() {
        return net.minecraft.locale.Language.getInstance();
    }

    public static boolean hasShiftDown() {
        return Minecraft.getInstance().hasShiftDown();
    }

    public static boolean hasControlDown() {
        return Minecraft.getInstance().hasControlDown();
    }
}
