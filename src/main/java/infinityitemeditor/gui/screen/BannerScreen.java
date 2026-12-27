package infinityitemeditor.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.core.DyeColors;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ScrollList;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BannerItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BannerPattern;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Banner and shield patterns with a GUI: pick a color, click a pattern to add it as a layer.
 * The layer list (bottom layer first) can be reordered, recolored and trimmed; the base color
 * changes the banner item itself, or the base_color of a shield or any other item.
 * Any item can carry banner_patterns; banners and shields draw them.
 */
public class BannerScreen extends ItemEditScreen {
    private static final int SWATCH = 14;
    private static DyeColor color = DyeColor.RED;
    /** Width of the ▲ ▼ ✕ buttons on each layer row. */
    private static final int ROW_BUTTONS = 36;
    /** When on, clicking a pattern swaps the selected layer's pattern instead of adding a layer. */
    private static boolean replaceMode = false;
    private int selectedLayer = -1;
    private int swatchX, layerSwatchY, baseSwatchY;
    private ScrollList<Holder<BannerPattern>> patternList;
    private ScrollList<Integer> layerList;
    private final Map<String, ItemStack> icons = new HashMap<>();

    public BannerScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.banner"), parent, session);
    }

    // ---------------------------------------------------------------- data

    private List<BannerPatternLayers.Layer> layers() {
        return new ArrayList<>(stack().getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY).layers());
    }

    private void setLayers(List<BannerPatternLayers.Layer> layers) {
        setComponent(DataComponents.BANNER_PATTERNS, layers.isEmpty() ? null : new BannerPatternLayers(List.copyOf(layers)));
        if (selectedLayer >= layers.size()) selectedLayer = layers.size() - 1;
        refreshLayers();
    }

    /** The banner's base color: the banner item's own color, otherwise base_color. */
    private @Nullable DyeColor baseColor() {
        if (stack().getItem() instanceof BannerItem banner) return banner.getColor();
        return stack().get(DataComponents.BASE_COLOR);
    }

    private void setBaseColor(DyeColor base) {
        if (stack().getItem() instanceof BannerItem) {
            ItemData.itemById("minecraft:" + base.getName() + "_banner").ifPresent(item -> apply(ItemData.withItem(stack(), item)));
        } else {
            setComponent(DataComponents.BASE_COLOR, base);
        }
        icons.clear();
    }

    /** A banner with one layer, for the pattern list's icons. */
    private ItemStack icon(Holder<BannerPattern> pattern) {
        DyeColor base = baseColor() != null ? baseColor() : (color == DyeColor.WHITE ? DyeColor.GRAY : DyeColor.WHITE);
        String key = pattern.unwrapKey().map(k -> k.identifier().toString()).orElse("?") + "|" + color.getName() + "|" + base.getName();
        return icons.computeIfAbsent(key, k -> {
            Item item = ItemData.itemById("minecraft:" + base.getName() + "_banner").orElseGet(() -> stack().getItem());
            ItemStack stack = new ItemStack(item);
            stack.set(DataComponents.BANNER_PATTERNS, new BannerPatternLayers(List.of(new BannerPatternLayers.Layer(pattern, color))));
            return stack;
        });
    }

    private void refreshLayers() {
        if (layerList == null) return;
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < layers().size(); i++) indices.add(i);
        layerList.setEntries(indices);
    }

    // ---------------------------------------------------------------- screen

    @Override
    protected void init() {
        previewScale = 4;
        previewX = width / 2 - 32;
        previewY = 18;
        swatchX = width / 2 - (DyeColor.values().length * (SWATCH + 2)) / 2 + 30;
        layerSwatchY = 88;
        baseSwatchY = 106;
        int listTop = 136;
        int half = (width - 30) / 2;
        int listH = height - listTop - 56;

        patternList = add(new ScrollList<>(10, listTop, half, listH, 20, (g, p, i, x, y, w, h, hovered, mx, my) -> {
            if (hovered) {
                g.fill(x, y, x + w, y + h, 0x30FFFFFF);
                List<Component> tip = new ArrayList<>();
                tip.add(Component.translatable(p.value().translationKey() + "." + color.getName()));
                tip.add(Component.literal(p.unwrapKey().map(k -> k.identifier().toString()).orElse("")).withStyle(ChatFormatting.DARK_GRAY));
                tip.add(Component.translatable("gui.banner.patternhelp").withStyle(ChatFormatting.GRAY));
                GuiUtil.tooltip(g, tip, mx, my);
            }
            g.item(icon(p), x + 1, y + 2);
            g.text(font, GuiUtil.ellipsize(font, Component.translatable(p.value().translationKey() + "." + color.getName()), w - 24), x + 20, y + 6, 0xFFFFFFFF);
        }, (p, i, event, lx) -> {
            List<BannerPatternLayers.Layer> list = layers();
            if ((replaceMode || event.hasShiftDown()) && selectedLayer >= 0 && selectedLayer < list.size()) {
                // Shift: change the selected layer's pattern, keeping its color.
                list.set(selectedLayer, new BannerPatternLayers.Layer(p, list.get(selectedLayer).color()));
            } else {
                list.add(new BannerPatternLayers.Layer(p, color));
                selectedLayer = list.size() - 1;
            }
            setLayers(list);
        }));
        patternList.setEntries(ItemData.holders(Registries.BANNER_PATTERN));

        layerList = add(new ScrollList<>(20 + half, listTop, half, listH, 14, (g, index, i, x, y, w, h, hovered, mx, my) -> {
            List<BannerPatternLayers.Layer> list = layers();
            if (index >= list.size()) return;
            BannerPatternLayers.Layer layer = list.get(index);
            if (index == selectedLayer) g.fill(x, y, x + w, y + h, 0x60FFFFFF);
            else if (hovered) g.fill(x, y, x + w, y + h, 0x30FFFFFF);
            g.fill(x + 2, y + 2, x + 12, y + 12, 0xFF000000);
            g.fill(x + 3, y + 3, x + 11, y + 11, DyeColors.texture(layer.color()));
            int textColor = index >= 6 ? 0xFFFFAA55 : 0xFFFFFFFF;
            g.text(font, GuiUtil.ellipsize(font, Component.literal((index + 1) + ". ").append(layer.description()), w - 20 - ROW_BUTTONS), x + 16, y + 3, textColor);
            // Move up, move down, delete: right on the row.
            String[] icons = {"▲", "▼", "✕"};
            for (int b = 0; b < icons.length; b++) {
                int bx = x + w - ROW_BUTTONS + b * 12;
                boolean over = hovered && mx >= bx && mx < bx + 12;
                boolean usable = b == 2 || (b == 0 ? index > 0 : index < list.size() - 1);
                if (over && usable) g.fill(bx, y, bx + 12, y + h, 0x40FFFFFF);
                g.text(font, icons[b], bx + 2, y + 3, !usable ? 0xFF505050 : b == 2 ? (over ? 0xFFFF5555 : 0xFFA05050) : (over ? 0xFFFFFF55 : 0xFFA0A0A0));
            }
            if (hovered && mx >= x + w - ROW_BUTTONS) return;
            if (hovered) {
                List<Component> tip = new ArrayList<>();
                tip.add(layer.description());
                tip.add(Component.translatable("gui.banner.layerhelp").withStyle(ChatFormatting.GRAY));
                if (index >= 6) tip.add(Component.translatable("gui.banner.overlimit").withStyle(ChatFormatting.GOLD));
                GuiUtil.tooltip(g, tip, mx, my);
            }
        }, (index, i, event, lx) -> {
            int rowW = layerList.rowWidth();
            if (lx >= rowW - ROW_BUTTONS && lx < rowW) {
                int b = (int) ((lx - (rowW - ROW_BUTTONS)) / 12);
                if (b == 2) {
                    List<BannerPatternLayers.Layer> list = layers();
                    if (index < list.size()) list.remove((int) index);
                    if (selectedLayer == index) selectedLayer = -1;
                    else if (selectedLayer > index) selectedLayer--;
                    setLayers(list);
                } else {
                    selectedLayer = index;
                    move(b == 0 ? -1 : 1);
                }
                return;
            }
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                List<BannerPatternLayers.Layer> list = layers();
                if (index < list.size()) list.remove((int) index);
                setLayers(list);
            } else {
                selectedLayer = index == selectedLayer ? -1 : index;
                // The swatches show (and now change) the picked layer's color.
                List<BannerPatternLayers.Layer> list = layers();
                if (selectedLayer >= 0 && selectedLayer < list.size()) {
                    color = list.get(selectedLayer).color();
                    icons.clear();
                }
            }
        }));
        refreshLayers();

        int bw = 70, gap = 4, total = bw * 5 + gap * 4, bx = width / 2 - total / 2, by = height - 50;
        add(StyledButton.of(bx, by, bw, 20, Component.translatable("gui.banner.up"), () -> move(-1)));
        add(StyledButton.of(bx + (bw + gap), by, bw, 20, Component.translatable("gui.banner.down"), () -> move(1)));
        add(new infinityitemeditor.gui.widget.StyledCycle<>(bx + (bw + gap) * 2, by, bw, 20, Component.empty(), List.of(false, true), replaceMode,
                v -> Component.translatable(v ? "gui.banner.mode.replace" : "gui.banner.mode.add"), v -> replaceMode = v))
                .tooltip(Component.translatable("gui.banner.mode.tooltip"));
        add(StyledButton.of(bx + (bw + gap) * 3, by, bw, 20, Component.translatable("gui.banner.delete"), () -> {
            List<BannerPatternLayers.Layer> list = layers();
            if (selectedLayer < 0 || selectedLayer >= list.size()) return;
            list.remove(selectedLayer);
            setLayers(list);
        }));
        add(StyledButton.of(bx + (bw + gap) * 4, by, bw, 20, Component.translatable("gui.banner.clear"), () -> {
            selectedLayer = -1;
            setLayers(new ArrayList<>());
        }));
        addFooter();
    }

    private void move(int direction) {
        List<BannerPatternLayers.Layer> list = layers();
        int to = selectedLayer + direction;
        if (selectedLayer < 0 || selectedLayer >= list.size() || to < 0 || to >= list.size()) return;
        BannerPatternLayers.Layer layer = list.remove(selectedLayer);
        list.add(to, layer);
        selectedLayer = to;
        setLayers(list);
    }

    @Override
    protected void onStackChanged() {
        refreshLayers();
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        var style = StyleManager.get();
        int muted = style.mutedColor();
        g.text(font, Component.translatable("gui.banner.layercolor"), swatchX - 64, layerSwatchY + 3, muted);
        g.text(font, Component.translatable("gui.banner.basecolor"), swatchX - 64, baseSwatchY + 3, muted);
        DyeColor base = baseColor();
        Component hoveredName = null;
        DyeColor[] colors = DyeColor.values();
        for (int i = 0; i < colors.length; i++) {
            int x = swatchX + i * (SWATCH + 2);
            hoveredName = swatch(g, x, layerSwatchY, colors[i], colors[i] == color, mouseX, mouseY, hoveredName);
            hoveredName = swatch(g, x, baseSwatchY, colors[i], colors[i] == base, mouseX, mouseY, hoveredName);
        }
        if (hoveredName != null) g.setTooltipForNextFrame(font, hoveredName, mouseX, mouseY);
        int half = (width - 30) / 2;
        g.text(font, Component.translatable("gui.banner.patterns"), 10, 126, muted);
        int count = layers().size();
        g.text(font, Component.translatable("gui.banner.layers", count), 20 + half, 126, count > 6 ? 0xFFFFAA55 : muted);
        if (!(stack().getItem() instanceof BannerItem) && !stack().is(Items.SHIELD)) {
            g.centeredText(font, Component.translatable("gui.banner.notbanner"), width / 2, height - 62, muted);
        }
    }

    private @Nullable Component swatch(GuiGraphicsExtractor g, int x, int y, DyeColor c, boolean selected, int mouseX, int mouseY, @Nullable Component hovered) {
        boolean over = GuiUtil.inside(mouseX, mouseY, x, y, SWATCH, SWATCH);
        g.fill(x - 1, y - 1, x + SWATCH + 1, y + SWATCH + 1, selected ? 0xFFFFFFFF : over ? 0xFFA0A0A0 : 0xFF000000);
        g.fill(x, y, x + SWATCH, y + SWATCH, DyeColors.texture(c));
        return over ? Component.translatable("color.minecraft." + c.getName()) : hovered;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        DyeColor[] colors = DyeColor.values();
        for (int i = 0; i < colors.length; i++) {
            int x = swatchX + i * (SWATCH + 2);
            if (GuiUtil.inside(event.x(), event.y(), x, layerSwatchY, SWATCH, SWATCH)) {
                color = colors[i];
                icons.clear();
                // A picked layer takes the color straight away.
                List<BannerPatternLayers.Layer> list = layers();
                if (selectedLayer >= 0 && selectedLayer < list.size()) {
                    list.set(selectedLayer, new BannerPatternLayers.Layer(list.get(selectedLayer).pattern(), color));
                    setLayers(list);
                }
                return true;
            }
            if (GuiUtil.inside(event.x(), event.y(), x, baseSwatchY, SWATCH, SWATCH)) {
                setBaseColor(colors[i]);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }
}
