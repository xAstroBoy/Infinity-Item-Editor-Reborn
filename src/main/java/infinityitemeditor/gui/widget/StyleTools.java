package infinityitemeditor.gui.widget;

import infinityitemeditor.compat.CompatWidget;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.Gradient;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Colors, formatting, a color picker and a gradient with movable colors, for a {@link StyleTarget}. The picked
 * color and the gradient are kept between screens.
 */
public final class StyleTools {
    private static final List<Gradient.Stop> STOPS = new ArrayList<>(List.of(new Gradient.Stop(0, 0xFF55AA), new Gradient.Stop(1, 0x55AAFF)));
    private static int selected;
    private static final ChatFormatting[] COLORS = Arrays.stream(ChatFormatting.values()).filter(TextFormat::isColor).toArray(ChatFormatting[]::new);
    private static final ChatFormatting[] FORMATS = {ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.UNDERLINE,
            ChatFormatting.STRIKETHROUGH, ChatFormatting.OBFUSCATED};

    private final StyleTarget target;
    private ColorPicker picker;
    private EditBox hex;
    private boolean syncing;

    private StyleTools(StyleTarget target) {
        this.target = target;
    }

    /** Adds the tools to a screen and returns the y below them. */
    public static int add(ParentScreen screen, StyleTarget target, int x, int y, int w) {
        return new StyleTools(target).build(screen, x, y, w);
    }

    /**
     * The same for right under a text field: a row of colors and one of formats, with the gradient's own row only
     * while it's in use. {@code small} is one low row without the gradient, for short windows.
     */
    public static int addInline(ParentScreen screen, StyleTarget target, int x, int y, int w, boolean small, Runnable rebuild) {
        return new StyleTools(target).buildInline(screen, x, y, w, small, rebuild);
    }

    private int buildInline(ParentScreen screen, int x, int y, int w, boolean small, Runnable rebuild) {
        inline = true;
        if (small) {
            int formats = x + w - 7 * 13 + 1;
            screen.add(new Swatches(x, y, formats - x - 2, 16));
            for (int i = 0; i < FORMATS.length; i++) addFormat(screen, formats + i * 13, y, 12, 12, FORMATS[i]);
            addFont(screen, formats + 5 * 13, y, 12, 12);
            addClear(screen, formats + 6 * 13, y, 12, 12);
            return y + 14;
        }
        // With the gradient open, the picker is for its selected color. Short windows have room for one of them.
        boolean both = screen.height >= 345;
        shadows = shadowOpen;
        boolean picking = shadows || pickerOpen && (both || !gradientOpen);
        solid = picking && !gradientOpen;
        screen.add(new Swatches(x, y, w - 20, 16));
        screen.add(new PickerButton(x + w - 19, y - 1, 19, 13, () -> {
            pickerOpen = shadows || !picking;
            shadowOpen = false;
            if (pickerOpen && !both) gradientOpen = false;
            TextColor now = target.currentColor();
            if (pickerOpen && now != null) custom = now.getValue();
            rebuild.run();
        }, picking && !shadows)).tooltip(Component.translatable("gui.style.picker.tooltip"));
        y += 14;
        pickerShown = picking;
        // Out of the way until there's a favorite, or a color to make one of.
        if (picking || !Config.get().favoriteColors.isEmpty()) {
            screen.add(new Favorites(x, y, w));
            y += 14;
        }
        Component gradient = Component.translatable("gui.style.gradient"), rainbow = Component.translatable("gui.style.rainbow"),
                shadow = Component.translatable("gui.style.shadow");
        int[] widths = {GuiUtil.font().width(gradient) + 7, GuiUtil.font().width(rainbow) + 7, GuiUtil.font().width(shadow) + 7};
        int fontW = GuiUtil.font().width(FONT) + 8, clearW = GuiUtil.font().width(CLEAR) + 8;
        int spare = w - FORMATS.length * 16 - fontW - 2 - 16 - 4 - widths[0] - widths[1] - widths[2];
        // On a row of their own when the names don't fit beside the formats.
        boolean oneRow = spare >= 0;
        int step = oneRow ? 16 : 18;
        for (int i = 0; i < FORMATS.length; i++) addFormat(screen, x + i * step, y, step - 2, 16, FORMATS[i]);
        int left = x + FORMATS.length * step;
        if (oneRow || x + w - left < fontW + 2 + clearW) clearW = 14;
        if (!oneRow) fontW = x + w - left - clearW - 2;
        addFont(screen, left, y, fontW, 16);
        addClear(screen, x + w - clearW, y, clearW, 16);
        left += fontW + 2;
        if (!oneRow) {
            left = x;
            y += 18;
            spare = w - 4 - widths[0] - widths[1] - widths[2];
        }
        for (int i = 0; i < widths.length; i++) {
            int extra = Math.floorDiv(spare, widths.length - i);
            spare -= extra;
            widths[i] += extra;
        }
        screen.add(StyledButton.of(left, y, widths[0], 16, gradient, () -> {
            gradientOpen = !gradientOpen;
            shadowOpen = false;
            if (gradientOpen) target.gradient(new Gradient(STOPS));
            rebuild.run();
        }).selected(gradientOpen)).tooltip(Component.translatable("gui.style.gradient.tooltip"));
        left += widths[0] + 2;
        screen.add(StyledButton.of(left, y, widths[1], 16, rainbow, () -> target.gradient(Gradient.rainbow())))
                .tooltip(Component.translatable("gui.style.gradient.tooltip"));
        left += widths[1] + 2;
        screen.add(StyledButton.of(left, y, widths[2], 16, shadow, () -> {
            shadowOpen = !shadows;
            pickerOpen = false;
            if (shadowOpen) gradientOpen = false;
            Integer now = target.currentShadow();
            if (shadowOpen && now != null) shadowColor = now;
            rebuild.run();
        }).selected(shadows)).tooltip(Component.translatable("gui.style.shadow.inline"));
        y += 18;
        if (gradientOpen) {
            live = true;
            screen.add(new GradientBar(x, y, w - 60));
            addHex(screen, x + w - 56, y + 1);
            y += 21;
        }
        if (picking) {
            // What's left above the rows below it, which need about 150.
            int pickerH = Math.clamp(screen.height - y - 150, 34, 60);
            picker = screen.add(new ColorPicker(x + 1, y + 1, solid ? w - 62 : w - 2, pickerH, color(), rgb -> setColor(rgb, true, false)));
            if (solid) addHex(screen, x + w - 56, y);
            if (shadows) {
                screen.add(StyledButton.of(x + w - 56, y + 19, 56, 16, Component.translatable("gui.style.shadow.default"), () -> target.resetShadow(false)))
                        .tooltip(Component.translatable("gui.style.shadow.default.tooltip"));
                if (pickerH >= 54) {
                    screen.add(StyledButton.of(x + w - 56, y + 38, 56, 16, Component.translatable("gui.style.shadow.none"), () -> target.resetShadow(true)))
                            .tooltip(Component.translatable("gui.style.shadow.none.tooltip"));
                }
            }
            y += pickerH + 4;
        }
        return y;
    }

    /** Hides the rows under the name again, for the next item. */
    public static void closeInline() {
        pickerOpen = shadowOpen = gradientOpen = false;
    }

    /** If the color picker under the name is shown, for the text or for its shadow. */
    private static boolean pickerOpen, shadowOpen;
    /** The colors picked for text and shadows, apart from the gradient's. */
    private static int custom = 0xFF55AA, shadowColor = 0x3F3F3F;
    /** The picker colors the text itself, or its shadow, instead of the gradient. */
    private boolean solid;
    /** It's the shadow that gets the color. */
    private boolean shadows;
    /** The picker under the name is open, so favorites go to it. */
    private boolean pickerShown;
    /** These are the tools under the name. */
    private boolean inline;

    /** The color the star saves: the picker's, or the text's own while the picker is closed. */
    private @Nullable Integer starred() {
        if (pickerShown || !inline) return color() & 0xFFFFFF;
        TextColor now = target.currentColor();
        return now == null ? null : (Integer) now.getValue();
    }

    /** A star that saves the color, then the saved ones, newest first. */
    private final class Favorites extends CompatWidget {
        private static final int CELL = 14;
        private int scroll;

        Favorites(int x, int y, int w) {
            super(x, y, w, 12, Component.empty());
        }

        private static List<String> colors() {
            return Config.get().favoriteColors;
        }

        private int room() {
            return (width - CELL - 1) / CELL;
        }

        /** The favorite under the mouse, or -1. */
        private int at(double mouseX, double mouseY) {
            if (!isMouseOver(mouseX, mouseY) || mouseX < getX() + CELL + 1) return -1;
            int column = (int) (mouseX - getX() - CELL - 1) / CELL;
            return column < room() && column + scroll < colors().size() ? column + scroll : -1;
        }

        @Override
        protected void extractWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            scroll = Math.clamp(scroll, 0, Math.max(0, colors().size() - room()));
            Integer now = starred();
            boolean saved = now != null && colors().contains(MiniText.hex(now));
            boolean overStar = isMouseOver(mouseX, mouseY) && mouseX < getX() + CELL;
            int accent = StyleManager.get().accentColor();
            Component star = Component.literal(saved ? "★" : "☆");
            g.text(GuiUtil.font(), star, getX() + (CELL - GuiUtil.font().width(star)) / 2, getY() + 2, saved || overStar ? accent : 0xFFFFFFFF);
            for (int i = scroll; i < Math.min(colors().size(), scroll + room()); i++) {
                int x = getX() + CELL + 1 + (i - scroll) * CELL;
                g.fill(x, getY(), x + CELL - 1, getY() + 11, 0xFF000000 | Integer.parseInt(colors().get(i).substring(1), 16));
            }
            int hovered = at(mouseX, mouseY);
            if (hovered >= 0) {
                g.outline(getX() + CELL + (hovered - scroll) * CELL, getY() - 1, CELL + 1, 13, accent);
                g.setTooltipForNextFrame(GuiUtil.font(), Component.literal("&" + colors().get(hovered)).append(Component.literal("\n")
                        .append(Component.translatable("gui.style.favorite.remove")).withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            } else if (overStar) {
                g.setTooltipForNextFrame(GuiUtil.font(), now == null ? Component.translatable("gui.style.favorite.none")
                        : Component.translatable(saved ? "gui.style.favorite.saved" : "gui.style.favorite.add", "&" + MiniText.hex(now)), mouseX, mouseY);
            } else if (colors().isEmpty()) {
                g.text(GuiUtil.font(), Component.translatable("gui.style.favorite.hint"), getX() + CELL + 3, getY() + 2, StyleManager.get().mutedColor());
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!isMouseOver(event.x(), event.y())) return false;
            int hit = at(event.x(), event.y());
            if (hit >= 0 && event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                colors().remove(hit);
                Config.save();
            } else if (hit >= 0) {
                int rgb = Integer.parseInt(colors().get(hit).substring(1), 16);
                if (pickerShown) setColor(rgb, true, true);
                else target.color(TextColor.fromRgb(rgb));
            } else if (event.x() < getX() + CELL && starred() != null) {
                String hex = MiniText.hex(starred());
                if (!colors().remove(hex)) colors().addFirst(hex);
                Config.save();
            }
            return true;
        }

        @Override
        public boolean mouseScrolled(double x, double y, double dx, double dy) {
            if (!isMouseOver(x, y)) return false;
            scroll -= (int) Math.signum(dy);
            return true;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    /** All hues, or the picked color while the picker is open. */
    private static final class PickerButton extends StyledButton {
        PickerButton(int x, int y, int w, int h, Runnable action, boolean open) {
            super(x, y, w, h, Component.translatable("gui.style.picker"), input -> action.run());
            selected = open;
        }

        @Override
        protected void extractButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            GuiUtil.hueBar(g, getX() + 1, getY() + 1, width - 2, height - 2);
            boolean lit = selected || highlighted();
            g.outline(getX(), getY(), width, height, lit ? StyleManager.get().accentColor() : StyleManager.get().mutedColor());
            // A plus: more colors.
            int cx = getX() + width / 2, cy = getY() + height / 2;
            g.fill(cx - 4, cy - 2, cx + 5, cy + 3, 0xFF000000);
            g.fill(cx - 2, cy - 4, cx + 3, cy + 5, 0xFF000000);
            g.fill(cx - 3, cy - 1, cx + 4, cy + 2, 0xFFFFFFFF);
            if (!selected) g.fill(cx - 1, cy - 3, cx + 2, cy + 4, 0xFFFFFFFF);
        }
    }

    /** If the row under the name with the gradient's colors is shown. */
    private static boolean gradientOpen;
    /** The gradient is on the text: changing its colors changes the text along with it. */
    private boolean live;

    private void changedGradient() {
        if (live) target.gradient(new Gradient(STOPS));
    }

    private void use(String tool) {
        live = false;
        if (tool.equals("color")) target.color(TextColor.fromRgb(color()));
        else target.shadow(color());
    }

    private void addClear(ParentScreen screen, int x, int y, int w, int h) {
        Component label = GuiUtil.font().width(CLEAR) <= w - 6 ? CLEAR : Component.literal("✕");
        screen.add(StyledButton.of(x, y, w, h, label, () -> {
            List<ContextMenu.Option> options = new ArrayList<>();
            options.add(ContextMenu.Option.of(Component.translatable("gui.style.clear.all"), target::clear));
            addStrip(options, StyleTarget.Part.COLORS);
            addStrip(options, StyleTarget.Part.FORMATS);
            if (target.hasShadows()) addStrip(options, StyleTarget.Part.SHADOW);
            if (target.hasFonts()) addStrip(options, StyleTarget.Part.FONT);
            screen.popup(options, x, y + h);
        })).tooltip(Component.translatable("gui.style.clear"));
    }

    private void addStrip(List<ContextMenu.Option> options, StyleTarget.Part part) {
        options.add(ContextMenu.Option.of(Component.translatable("gui.style.clear." + part.name().toLowerCase(java.util.Locale.ROOT)), () -> {
            // Else the next change of its colors would bring a gradient back.
            if (part == StyleTarget.Part.COLORS) live = false;
            target.strip(part);
        }));
    }

    private static final Component FONT = Component.translatable("gui.style.font"), CLEAR = Component.translatable("gui.style.clear.short");
    /** The game's own fonts, which every player has. The normal one is first. */
    private static final List<String> GAME_FONTS = List.of("default", "uniform", "alt", "illageralt");

    private void addFont(ParentScreen screen, int x, int y, int w, int h) {
        // An enchanting table's letter where the word doesn't fit.
        Component label = GuiUtil.font().width(FONT) <= w - 6 ? FONT : inFont("a", Identifier.withDefaultNamespace("alt"));
        screen.add(new StyledButton(x, y, w, h, label, input -> screen.popup(fonts(), x, y + h)) {
            @Override
            protected void extractButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
                selected = target.currentFont() != null;
                super.extractButton(g, mouseX, mouseY, partialTick);
            }
        }).tooltip(Component.translatable("gui.style.font.tooltip"));
    }

    private static Component inFont(String text, Identifier font) {
        return Component.literal(text).withStyle(s -> s.withFont(new FontDescription.Resource(font)));
    }

    /** The game's fonts, then those of resource packs and mods, each with a sample. */
    private List<ContextMenu.Option> fonts() {
        List<Identifier> all = new ArrayList<>();
        for (String name : GAME_FONTS) all.add(Identifier.withDefaultNamespace(name));
        FileToIdConverter files = FileToIdConverter.json("font");
        files.listMatchingResources(Minecraft.getInstance().getResourceManager()).keySet().stream().map(files::fileToId)
                // Only parts of other fonts.
                .filter(id -> !id.getPath().startsWith("include/") && !all.contains(id)).sorted().toList().forEach(all::add);
        List<ContextMenu.Option> options = new ArrayList<>();
        for (Identifier id : all) {
            int own = id.getNamespace().equals("minecraft") ? GAME_FONTS.indexOf(id.getPath()) : -1;
            Component name = own >= 0 ? Component.translatable("gui.style.font." + id.getPath()) : Component.literal(id.toString());
            options.add(ContextMenu.Option.of(Component.empty().append(name).append("  ").append(inFont("abc", id)), () -> target.font(own == 0 ? null : id)));
        }
        return options;
    }

    private void addFormat(ParentScreen screen, int x, int y, int w, int h, ChatFormatting f) {
        // Scrambled is "k" itself, as a scrambled letter says little.
        Component label = f == ChatFormatting.OBFUSCATED ? Component.literal("k") : Component.literal(f.name().substring(0, 1)).withStyle(f);
        screen.add(new FormatButton(x, y, w, h, label, f))
                .tooltip(Component.translatable("gui.style." + f.name().toLowerCase(java.util.Locale.ROOT)));
    }

    private void addHex(ParentScreen screen, int x, int y) {
        hex = screen.add(new EditBox(GuiUtil.font(), x, y, 56, 16, Component.literal("hex")));
        hex.setMaxLength(10);
        hex.setValue(MiniText.hex(color()));
        hex.setResponder(v -> {
            // As #RRGGBB, &#RRGGBB or RRGGBB.
            TextColor parsed = MiniText.color("#" + v.trim().replaceFirst("^[&§]?#?", ""));
            hex.setTextColor(parsed != null ? 0xFFE0E0E0 : 0xFFFF5555);
            if (parsed != null && !syncing) setColor(parsed.getValue(), false, true);
        });
    }

    private int build(ParentScreen screen, int x, int y, int w) {
        screen.add(new Swatches(x, y, w, 8));
        y += 24;
        if (screen.height >= 300) {
            screen.add(new Favorites(x, y, w));
            y += 14;
        }

        // Narrower formats, so the words for the font and for clearing fit.
        int fw = target.hasFonts() ? Math.clamp((w - 78) / 5, 13, 24) : (w - 5 * 2) / 6;
        for (int i = 0; i < FORMATS.length; i++) addFormat(screen, x + i * (fw + 2), y, fw, 16, FORMATS[i]);
        int rest = x + 5 * (fw + 2), restW = x + w - rest;
        if (target.hasFonts()) {
            int half = (restW - 2) / 2;
            addFont(screen, rest, y, half, 16);
            rest += half + 2;
            restW -= half + 2;
        }
        addClear(screen, rest, y, restW, 16);
        y += 18;

        // Lower on short windows, to leave room for the preview.
        int pickerH = screen.height < 300 ? 32 : 60;
        picker = screen.add(new ColorPicker(x + 1, y + 1, w - 2, pickerH, color(), rgb -> setColor(rgb, true, false)));
        y += pickerH + 4;

        addHex(screen, x, y);
        int colorW = target.hasShadows() ? (w - 60) / 2 : w - 58;
        screen.add(StyledButton.of(x + 58, y, colorW, 16, Component.translatable("gui.style.color"), () -> use("color")))
                .tooltip(Component.translatable("gui.style.color.tooltip"));
        if (target.hasShadows()) {
            screen.add(StyledButton.of(x + 60 + colorW, y, w - 60 - colorW, 16, Component.translatable("gui.style.shadow"), () -> use("shadow")))
                    .tooltip(Component.translatable("gui.style.shadow.tooltip"));
        }
        y += 18;

        screen.add(new GradientBar(x, y, w));
        y += 22;
        int half = (w - 2) / 2;
        screen.add(StyledButton.of(x, y, half, 16, Component.translatable("gui.style.gradient"), () -> {
            live = true;
            changedGradient();
        })).tooltip(Component.translatable("gui.style.gradient.tooltip"));
        screen.add(StyledButton.of(x + half + 2, y, w - half - 2, 16, Component.translatable("gui.style.rainbow"), () -> {
            live = false;
            target.gradient(Gradient.rainbow());
        }))
                .tooltip(Component.translatable("gui.style.gradient.tooltip"));
        return y + 18;
    }

    private int color() {
        return shadows ? shadowColor : solid ? custom : STOPS.get(selected).rgb();
    }

    private void setColor(int rgb, boolean showHex, boolean showPicker) {
        boolean changes = (color() & 0xFFFFFF) != (rgb & 0xFFFFFF);
        if (solid) {
            showColor(rgb & 0xFFFFFF, showHex, showPicker);
            if (shadows) target.pickShadow(rgb & 0xFFFFFF);
            else target.pick(TextColor.fromRgb(rgb & 0xFFFFFF));
            return;
        }
        STOPS.set(selected, new Gradient.Stop(STOPS.get(selected).pos(), rgb & 0xFFFFFF));
        showColor(rgb, showHex, showPicker);
        if (changes) changedGradient();
    }

    private void showColor(int rgb, boolean showHex, boolean showPicker) {
        if (shadows) shadowColor = rgb;
        else if (solid) custom = rgb;
        if (showPicker && picker != null) picker.setColor(rgb);
        if (showHex && hex != null) {
            syncing = true;
            hex.setValue(MiniText.hex(rgb));
            syncing = false;
        }
    }

    private void select(int stop) {
        selected = stop;
        setColor(color(), true, true);
    }

    /** Lit while the format is on. */
    private final class FormatButton extends StyledButton {
        private final ChatFormatting format;

        FormatButton(int x, int y, int w, int h, Component label, ChatFormatting format) {
            super(x, y, w, h, label, input -> target.toggle(format));
            this.format = format;
        }

        @Override
        protected void extractButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            selected = target.isOn(format);
            super.extractButton(g, mouseX, mouseY, partialTick);
        }
    }

    /** The 16 named colors, in one row or two. */
    private final class Swatches extends CompatWidget {
        private final int columns, rowH;

        Swatches(int x, int y, int w, int columns) {
            super(x, y, w, columns == 16 ? 12 : 22, Component.empty());
            this.columns = columns;
            rowH = columns == 16 ? 12 : 11;
        }

        private int left(int column) {
            return getX() + column * width / columns;
        }

        @Override
        protected void extractWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            for (int i = 0; i < COLORS.length; i++) {
                int x = left(i % columns), y = getY() + i / columns * rowH, w = left(i % columns + 1) - x;
                g.fill(x, y, x + w - 1, y + rowH - 1, 0xFF000000 | TextColor.fromLegacyFormat(COLORS[i]).getValue());
                if (!GuiUtil.inside(mouseX, mouseY, x, y, w, rowH)) continue;
                g.outline(x - 1, y - 1, w + 1, rowH + 1, StyleManager.get().accentColor());
                g.setTooltipForNextFrame(GuiUtil.font(), Component.literal(COLORS[i].name().toLowerCase(java.util.Locale.ROOT).replace('_', ' ')
                        + "  &" + TextFormat.codeChar(COLORS[i])).append(Component.literal("\n").append(Component.translatable("gui.style.swatch.right"))
                        .withStyle(ChatFormatting.GRAY)), mouseX, mouseY);
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!isMouseOver(event.x(), event.y())) return false;
            int i = 0;
            while (i < COLORS.length - 1 && !(event.x() < left(i % columns + 1) && event.y() < getY() + (i / columns + 1) * rowH)) i++;
            TextColor color = TextColor.fromLegacyFormat(COLORS[i]);
            // Right-click takes the color for the gradient and the shadow instead.
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT && !solid) {
                setColor(color.getValue(), true, true);
            } else {
                if (shadows) target.shadow(color.getValue());
                else target.color(color);
                // The picker goes on from it.
                if (solid) showColor(color.getValue(), true, true);
            }
            return true;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }

    /** Click to add a color, drag to move one, right-click to remove it. */
    private final class GradientBar extends CompatWidget {
        private boolean dragging;

        GradientBar(int x, int y, int w) {
            super(x, y, w, 20, Component.empty());
        }

        private int xOf(double pos) {
            return getX() + 3 + (int) Math.round(pos * (width - 7));
        }

        private double posOf(double x) {
            return Math.clamp((x - getX() - 3) / (width - 7), 0.0, 1.0);
        }

        @Override
        protected void extractWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            Gradient gradient = new Gradient(STOPS);
            for (int x = xOf(0); x <= xOf(1); x++) g.fill(x, getY(), x + 1, getY() + 10, 0xFF000000 | gradient.at(posOf(x)));
            for (int i = 0; i < STOPS.size(); i++) {
                int x = xOf(STOPS.get(i).pos());
                g.fill(x - 3, getY() + 10, x + 4, getY() + 19, i == selected ? 0xFFFFFFFF : 0xFF707070);
                g.fill(x - 2, getY() + 11, x + 3, getY() + 18, 0xFF000000 | STOPS.get(i).rgb());
            }
            if (isMouseOver(mouseX, mouseY) && !dragging) {
                g.setTooltipForNextFrame(GuiUtil.font(), Component.translatable("gui.style.stops"), mouseX, mouseY);
            }
        }

        @Override
        public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
            if (!isMouseOver(event.x(), event.y())) return false;
            int hit = -1;
            for (int i = 0; i < STOPS.size(); i++) {
                if (Math.abs(event.x() - xOf(STOPS.get(i).pos())) <= 4 && (hit < 0 || i == selected)) hit = i;
            }
            if (event.button() == com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT) {
                if (hit >= 0 && STOPS.size() > 2) {
                    STOPS.remove(hit);
                    select(Math.min(selected, STOPS.size() - 1));
                    changedGradient();
                }
                return true;
            }
            if (hit < 0) {
                if (STOPS.size() >= Gradient.MAX_STOPS) return true;
                double pos = posOf(event.x());
                STOPS.add(new Gradient.Stop(pos, new Gradient(STOPS).at(pos)));
                hit = STOPS.size() - 1;
            }
            select(hit);
            dragging = true;
            return true;
        }

        @Override
        public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
            if (!dragging) return false;
            STOPS.set(selected, new Gradient.Stop(posOf(event.x()), color()));
            changedGradient();
            return true;
        }

        @Override
        public boolean mouseReleased(MouseButtonEvent event) {
            dragging = false;
            return false;
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
        }
    }
}
