package infinityitemeditor.gui.screen;

import infinityitemeditor.collection.Heads;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.Maths;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Browse custom heads by category. Categories are a list on the left, the heads a grid in the
 * middle and the hovered head is previewed on the right. Click a head to get it, Shift+click to
 * drop it.
 * <p>
 * The filtered list is only rebuilt when the category, the search or the downloaded heads change,
 * never per frame: a category can hold tens of thousands of heads.
 */
public class HeadCollectionScreen extends ParentScreen {
    private static final int SIDEBAR_W = 112;
    /** At most this many heads on one page by default: every head is a 3D model drawn each frame. */
    private static final int AUTO_MAX_VISIBLE = 140;
    private static final float MIN_SCALE = 1f, MAX_SCALE = 6f;
    /** The category shown, or null for every category at once. */
    private static Heads.@Nullable Category category = null;
    private static String search = "";
    private static Sort sort = Sort.DEFAULT;
    /** Words a head's name must all contain (the API's tags need a paid key, so these stand in). */
    private static final java.util.LinkedHashSet<String> tags = new java.util.LinkedHashSet<>();
    private static final int CHIP_H = 12;

    private enum Sort {
        DEFAULT, NAME_AZ, NAME_ZA, CATEGORY, MOST_COMMON;

        Component label() {
            return Component.translatable("gui.headcollection.sort." + name().toLowerCase(Locale.ROOT));
        }
    }
    /** The head size chosen with the zoom buttons, or 0 to pick one from the screen size. */
    private static float zoom;

    private float itemScale = 1f;
    /** One grid cell, in GUI units. */
    private int CELL = 20;

    private int scrollRow;
    private int gridX, gridY, cols, rows;
    private int previewX, previewW;
    private final Map<Heads.Category, StyledButton> categoryButtons = new EnumMap<>(Heads.Category.class);
    private @Nullable StyledButton allButton;
    private Heads.@Nullable Head preview;

    // Cache of the filtered heads.
    private List<Heads.Head> filtered = List.of();
    private @Nullable List<Heads.Head> filteredSource;
    private Heads.@Nullable Category filteredCategory;
    private boolean filteredValid;
    private @Nullable String filteredQuery;
    private @Nullable String filteredKey;
    /** The most common name words among the heads matching category and search: the tag chips. */
    private List<Map.Entry<String, Integer>> chips = List.of();
    private int chipScroll;
    private int chipsY;

    // Inventory counters, refreshed twice a second rather than every frame.
    private int freeSlots, headsHeld;
    private long countsAt;

    /** Takes the clicked head's skin, or null to give heads as items. */
    private final @Nullable Consumer<ResolvableProfile> onPick;

    public HeadCollectionScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.headcollection"), parent);
        onPick = null;
    }

    /** Picks one head's skin, then returns to the parent screen. */
    public HeadCollectionScreen(Screen parent, Consumer<ResolvableProfile> onPick) {
        super(Component.translatable("gui.headcollection.pick"), parent);
        this.onPick = onPick;
    }

    private Component clickHint() {
        return Component.translatable(onPick != null ? "gui.headcollection.clickpick" : "gui.headcollection.clickhead");
    }

    @Override
    protected void init() {
        // Every category loads (from the disk cache when there is one), so "All" and the icons work.
        for (Heads.Category c : Heads.Category.values()) {
            if (Heads.state(c) == Heads.State.NOT_LOADED) Heads.load(c, false);
        }
        categoryButtons.clear();

        // Category list on the left, "All" first.
        Heads.Category[] categories = Heads.Category.values();
        int buttonH = Math.max(12, Math.min(20, (height - 22 - 30) / (categories.length + 1) - 2));
        allButton = add(new CategoryButton(8, 22, SIDEBAR_W - 8, buttonH, null));
        allButton.selected(category == null);
        for (int i = 0; i < categories.length; i++) {
            Heads.Category c = categories[i];
            StyledButton button = add(new CategoryButton(8, 22 + (i + 1) * (buttonH + 2), SIDEBAR_W - 8, buttonH, c));
            button.selected(c == category);
            categoryButtons.put(c, button);
        }

        // The preview panel on the right, when there is room for it.
        boolean roomy = width >= 420;
        previewW = roomy ? Math.min(130, width / 4) : 0;
        previewX = width - previewW - 8;

        int gridLeft = SIDEBAR_W + 8, gridRight = roomy ? previewX - 6 : width - 8;
        int sortW = 96;
        EditBox searchBox = add(new EditBox(font, gridLeft + 1, 23, Math.max(40, gridRight - gridLeft - 74 - sortW - 2), 18, Component.translatable("gui.headcollection.typesearch")));
        searchBox.setHint(Component.translatable("gui.headcollection.typesearch").withStyle(ChatFormatting.DARK_GRAY));
        searchBox.setMaxLength(100);
        searchBox.setValue(search);
        searchBox.setResponder(v -> {
            search = v;
            scrollRow = 0;
        });
        StyledButton[] sortButton = new StyledButton[1];
        sortButton[0] = add(StyledButton.of(gridRight - 72 - sortW, 22, sortW, 20, sortLabel(), () -> {
            sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
            sortButton[0].setMessage(sortLabel());
            scrollRow = 0;
        }).tooltip(Component.translatable("gui.headcollection.sort.tooltip")));
        add(StyledButton.of(gridRight - 22, 22, 22, 20, Component.literal("⟳"), () -> {
                    if (category != null) Heads.load(category, true);
                    else for (Heads.Category c : Heads.Category.values()) Heads.load(c, true);
                })
                .tooltip(Component.translatable("gui.headcollection.reload")));
        add(StyledButton.of(gridRight - 70, 22, 22, 20, Component.literal("−"), () -> setZoom(itemScale - 0.5f))
                .tooltip(Component.translatable("gui.headcollection.zoomout")));
        add(StyledButton.of(gridRight - 46, 22, 22, 20, Component.literal("+"), () -> setZoom(itemScale + 0.5f))
                .tooltip(Component.translatable("gui.headcollection.zoomin")));

        chipsY = 46;
        int top = chipsY + CHIP_H + 6;
        int areaW = gridRight - gridLeft - 6, areaH = height - top - 32;
        if (zoom > 0) {
            itemScale = zoom;
        } else {
            // Big enough to see (about 48 screen pixels a head) and few enough to stay smooth.
            double guiScale = minecraft.getWindow().getGuiScale();
            itemScale = Math.max(MIN_SCALE, (float) Math.ceil(48 / (16 * guiScale) * 2) / 2f);
            while (itemScale < MAX_SCALE && (areaW / cellFor(itemScale)) * (areaH / cellFor(itemScale)) > AUTO_MAX_VISIBLE) {
                itemScale += 0.5f;
            }
        }
        CELL = cellFor(itemScale);
        cols = Math.max(1, areaW / CELL);
        rows = Math.max(1, areaH / CELL);
        gridX = gridLeft + (gridRight - gridLeft - cols * CELL) / 2;
        gridY = top;

        add(StyledButton.of(gridX, height - 26, 22, 20, Component.literal("<"), () -> scrollRow -= rows)
                .tooltip(Component.translatable("gui.headcollection.previouspage")));
        add(StyledButton.of(gridX + cols * CELL - 22, height - 26, 22, 20, Component.literal(">"), () -> scrollRow += rows)
                .tooltip(Component.translatable("gui.headcollection.nextpage")));
        backButton(8, height - 26, SIDEBAR_W - 8);
    }

    private static int cellFor(float scale) {
        return Math.round(16 * scale) + 4;
    }

    private void setZoom(float scale) {
        int firstHead = scrollRow * cols;
        zoom = Maths.clamp(scale, MIN_SCALE, MAX_SCALE);
        rebuildWidgets();
        // Keep the heads that were at the top in view.
        scrollRow = firstHead / Math.max(1, cols);
    }

    private Component sortLabel() {
        return Component.translatable("gui.headcollection.sort", sort.label());
    }

    private void selectCategory(Heads.@Nullable Category c) {
        category = c;
        scrollRow = 0;
        chipScroll = 0;
        preview = null;
        tags.clear();
        categoryButtons.forEach((cat, b) -> b.selected(cat == c));
        if (allButton != null) allButton.selected(c == null);
        if (c != null && Heads.state(c) == Heads.State.NOT_LOADED) Heads.load(c, false);
    }

    private static Heads.State shownState() {
        if (category != null) return Heads.state(category);
        if (Heads.anyLoading()) return Heads.State.LOADING;
        for (Heads.Category c : Heads.Category.values()) if (Heads.state(c) == Heads.State.LOADED) return Heads.State.LOADED;
        return Heads.State.FAILED;
    }

    /** The heads matching category, search and tags, sorted; rebuilt only when something changed. */
    private List<Heads.Head> heads() {
        List<Heads.Head> source = category == null ? Heads.all() : Heads.get(category);
        String q = search.toLowerCase(Locale.ROOT).trim();
        String key = sort + "|" + String.join(",", tags);
        if (filteredValid && source == filteredSource && category == filteredCategory && q.equals(filteredQuery) && key.equals(filteredKey)) {
            return filtered;
        }
        filteredValid = true;
        filteredSource = source;
        filteredCategory = category;
        filteredQuery = q;
        filteredKey = key;

        // Category and search first: the chips are counted on these, so they offer real narrowing.
        List<Heads.Head> searched = new ArrayList<>();
        for (Heads.Head head : source) {
            if (q.isEmpty() || head.searchText().contains(q)) searched.add(head);
        }
        List<Heads.Head> result = new ArrayList<>();
        Map<String, Integer> counts = new java.util.HashMap<>();
        for (Heads.Head head : searched) {
            List<String> words = head.words();
            if (!words.containsAll(tags)) continue;
            result.add(head);
            for (String w : words) if (!tags.contains(w)) counts.merge(w, 1, Integer::sum);
        }
        List<Map.Entry<String, Integer>> top = new ArrayList<>(counts.entrySet());
        top.removeIf(e -> e.getValue() < 2 || e.getValue() == result.size());
        top.sort((a, b) -> b.getValue() != a.getValue().intValue() ? b.getValue() - a.getValue() : a.getKey().compareTo(b.getKey()));
        chips = top.size() > 200 ? top.subList(0, 200) : top;

        switch (sort) {
            case NAME_AZ -> result.sort(java.util.Comparator.comparing((Heads.Head h) -> h.name().toLowerCase(Locale.ROOT)));
            case NAME_ZA -> result.sort(java.util.Comparator.comparing((Heads.Head h) -> h.name().toLowerCase(Locale.ROOT)).reversed());
            case CATEGORY -> result.sort(java.util.Comparator.comparing((Heads.Head h) -> h.category().ordinal())
                    .thenComparing(h -> h.name().toLowerCase(Locale.ROOT)));
            case MOST_COMMON -> {
                // Heads sharing a name grouped, the biggest groups first ("Apple" x12 before a lone "Kiwi").
                Map<String, Integer> names = new java.util.HashMap<>();
                for (Heads.Head h : result) names.merge(h.name().toLowerCase(Locale.ROOT), 1, Integer::sum);
                result.sort(java.util.Comparator.comparing((Heads.Head h) -> -names.get(h.name().toLowerCase(Locale.ROOT)))
                        .thenComparing(h -> h.name().toLowerCase(Locale.ROOT)));
            }
            default -> {
            }
        }
        filtered = result;
        return filtered;
    }

    /** The chips as drawn: selected tags first (click to remove), then the suggestions. */
    private List<String> chipLabels() {
        List<String> out = new ArrayList<>();
        if (!tags.isEmpty()) out.add("✕");
        out.addAll(tags);
        for (Map.Entry<String, Integer> e : chips) out.add(e.getKey());
        return out;
    }

    private String chipText(String label) {
        if (label.equals("✕") || tags.contains(label)) return label;
        for (Map.Entry<String, Integer> e : chips) if (e.getKey().equals(label)) return label + " " + e.getValue();
        return label;
    }

    /** Calls the action with each visible chip's label and box; stops when it returns true. */
    private boolean forEachChip(ChipVisitor visitor) {
        int x = gridX, right = gridX + cols * CELL;
        List<String> labels = chipLabels();
        for (int i = Math.min(chipScroll, Math.max(0, labels.size() - 1)); i < labels.size(); i++) {
            String label = labels.get(i);
            int w = font.width(chipText(label)) + 6;
            if (x + w > right) break;
            if (visitor.visit(label, x, chipsY, w)) return true;
            x += w + 2;
        }
        return false;
    }

    @FunctionalInterface
    private interface ChipVisitor {
        boolean visit(String label, int x, int y, int w);
    }

    private void drawChips(GuiGraphicsExtractor g, Style style, int mouseX, int mouseY) {
        if (chipLabels().isEmpty()) {
            g.text(font, Component.translatable("gui.headcollection.notags"), gridX, chipsY + 2, style.mutedColor());
            return;
        }
        forEachChip((label, x, y, w) -> {
            boolean over = GuiUtil.inside(mouseX, mouseY, x, y, w, CHIP_H);
            boolean on = tags.contains(label) || label.equals("✕");
            int bg = on ? 0xFF2E5E2E : 0xFF303030;
            if (over) bg = on ? 0xFF3E7E3E : 0xFF505050;
            g.fill(x, y, x + w, y + CHIP_H, bg);
            g.outline(x, y, w, CHIP_H, on ? 0xFF6FCF6F : 0xFF707070);
            g.text(font, chipText(label), x + 3, y + 2, on ? 0xFFFFFFFF : 0xFFD0D0D0);
            return false;
        });
    }

    private boolean clickChip(double mouseX, double mouseY) {
        return forEachChip((label, x, y, w) -> {
            if (!GuiUtil.inside(mouseX, mouseY, x, y, w, CHIP_H)) return false;
            if (label.equals("✕")) tags.clear();
            else if (!tags.remove(label)) tags.add(label);
            scrollRow = 0;
            chipScroll = 0;
            return true;
        });
    }

    private void refreshCounts() {
        long now = System.currentTimeMillis();
        if (now - countsAt < 500) return;
        countsAt = now;
        int free = 0, held = 0;
        if (minecraft.player != null) {
            var inventory = minecraft.player.getInventory();
            for (int i = 0; i < 36; i++) {
                ItemStack s = inventory.getItem(i);
                if (s.isEmpty()) free++;
                else if (s.is(Items.PLAYER_HEAD)) held += s.getCount();
            }
        }
        freeSlots = free;
        headsHeld = held;
    }

    @Override
    protected void extractContentBehind(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Style style = StyleManager.get();
        style.panel(g, gridX - 3, gridY - 3, cols * CELL + 6, rows * CELL + 6);
        if (previewW > 0) style.panel(g, previewX, 22, previewW, height - 22 - 32);
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Style style = StyleManager.get();
        Heads.State state = shownState();
        List<Heads.Head> heads = heads();
        drawChips(g, style, mouseX, mouseY);
        int totalRows = (heads.size() + cols - 1) / cols;
        int maxRow = Math.max(0, totalRows - rows);
        scrollRow = Maths.clamp(scrollRow, 0, maxRow);

        if (heads.isEmpty()) {
            Component message;
            int color = style.mutedColor();
            if (state == Heads.State.LOADING || state == Heads.State.NOT_LOADED) {
                message = Component.translatable("gui.headcollection.loading");
            } else if (state == Heads.State.FAILED) {
                message = Component.translatable("gui.headcollection.failed");
                color = style.errorColor();
            } else {
                message = Component.translatable("gui.headcollection.noresults");
            }
            int cx = gridX + cols * CELL / 2, cy = gridY + rows * CELL / 2 - 4;
            g.centeredText(font, message, cx, cy, color);
            String error = state == Heads.State.FAILED && category != null ? Heads.error(category) : null;
            if (error != null) g.centeredText(font, Component.literal(GuiUtil.ellipsize(font, error, cols * CELL - 8)), cx, cy + 12, style.mutedColor());
        }

        // Only the visible page is drawn.
        Heads.Head hovered = null;
        int start = scrollRow * cols;
        int end = Math.min(heads.size(), start + rows * cols);
        for (int i = start; i < end; i++) {
            Heads.Head head = heads.get(i);
            int cell = i - start;
            int x = gridX + (cell % cols) * CELL, y = gridY + (cell / cols) * CELL;
            boolean over = GuiUtil.inside(mouseX, mouseY, x, y, CELL, CELL);
            style.slot(g, x, y, CELL, over);
            if (itemScale == 1f) g.item(head.display(), x + 2, y + 2);
            else GuiUtil.bigItem(g, head.display(), x + 2, y + 2, itemScale);
            if (over) hovered = head;
        }
        if (hovered != null) preview = hovered;

        // Scrollbar along the grid's right edge.
        if (totalRows > rows) {
            int trackX = gridX + cols * CELL + 1, trackH = rows * CELL;
            int barH = Math.max(10, trackH * rows / totalRows);
            int barY = gridY + (trackH - barH) * scrollRow / Math.max(1, maxRow);
            g.fill(trackX, gridY, trackX + 2, gridY + trackH, 0x40FFFFFF);
            g.fill(trackX, barY, trackX + 2, barY + barH, style.accentColor());
        }

        // Page and count between the arrows.
        int pages = Math.max(1, (totalRows + rows - 1) / rows);
        int current = heads.isEmpty() ? 0 : (scrollRow >= maxRow ? pages : scrollRow / rows + 1);
        Component page = Component.translatable("gui.headcollection.currentpage", current + "/" + (heads.isEmpty() ? 0 : pages), heads.size());
        g.centeredText(font, page, gridX + cols * CELL / 2, height - 20, style.textColor());

        if (previewW > 0) {
            drawPreview(g, style);
        } else if (hovered != null) {
            // No room for the panel: fall back to a tooltip.
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal(hovered.name()));
            if (!hovered.tags().isEmpty()) tip.add(Component.literal(String.join(", ", hovered.tags())).withStyle(ChatFormatting.DARK_GRAY));
            tip.add(clickHint().copy().withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("gui.headcollection.clickheadshift").withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
        }
    }

    private void drawPreview(GuiGraphicsExtractor g, Style style) {
        int x = previewX + 6, w = previewW - 12, y = 28;
        int bottom = height - 32 - 6;
        if (preview == null) {
            for (FormattedCharSequence line : font.split(Component.translatable("gui.headcollection.hover"), w)) {
                g.text(font, line, x, y, style.mutedColor());
                y += 10;
            }
        } else {
            float scale = Math.min(4f, (w - 8) / 16f);
            int size = (int) (16 * scale);
            GuiUtil.bigItem(g, preview.display(), previewX + (previewW - size) / 2, y, scale);
            y += size + 6;
            for (FormattedCharSequence line : font.split(Component.literal(preview.name()), w)) {
                if (y > bottom - 60) break;
                g.text(font, line, x, y, style.accentColor());
                y += 10;
            }
            g.text(font, GuiUtil.ellipsize(font, preview.category().displayName(), w), x, y, style.mutedColor());
            y += 10;
            if (!preview.words().isEmpty()) {
                y += 2;
                for (FormattedCharSequence line : font.split(Component.literal("#" + String.join(" #", preview.words())), w)) {
                    if (y > bottom - 50) break;
                    g.text(font, line, x, y, style.mutedColor());
                    y += 10;
                }
            }
            y += 6;
            for (FormattedCharSequence line : font.split(clickHint(), w)) {
                g.text(font, line, x, y, style.textColor());
                y += 10;
            }
            for (FormattedCharSequence line : font.split(Component.translatable("gui.headcollection.clickheadshift"), w)) {
                g.text(font, line, x, y, style.textColor());
                y += 10;
            }
        }

        // Inventory counters at the bottom of the panel.
        refreshCounts();
        int cy = bottom - 30;
        g.text(font, Component.translatable("gui.headcollection.freeslots").append(": " + freeSlots), x, cy, freeSlots == 0 ? style.errorColor() : style.mutedColor());
        g.text(font, Component.translatable("gui.headcollection.headsininventory").append(": " + headsHeld), x, cy + 10, style.mutedColor());
        g.text(font, GuiUtil.ellipsize(font, Component.translatable("gui.headcollection.credit"), w), x, cy + 22, 0xFF777777);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.y() >= chipsY && event.y() < chipsY + CHIP_H && clickChip(event.x(), event.y())) return true;
        if (GuiUtil.inside(event.x(), event.y(), gridX, gridY, cols * CELL, rows * CELL)) {
            int col = (int) ((event.x() - gridX) / CELL), row = (int) ((event.y() - gridY) / CELL);
            int index = (scrollRow + row) * cols + col;
            List<Heads.Head> heads = heads();
            if (index >= 0 && index < heads.size()) {
                ItemStack stack = heads.get(index).stack();
                if (event.hasShiftDown()) {
                    ItemActions.drop(stack);
                } else if (onPick != null) {
                    ResolvableProfile profile = stack.get(DataComponents.PROFILE);
                    if (profile == null) {
                        showError(Component.translatable("gui.headcollection.noskin").getString());
                        return true;
                    }
                    onPick.accept(profile);
                    onClose();
                    return true;
                } else {
                    ItemActions.give(stack);
                }
                countsAt = 0;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseX < SIDEBAR_W) return false;
        if (mouseY >= chipsY && mouseY < chipsY + CHIP_H) {
            // The wheel over the chip row scrolls through the tags.
            chipScroll = Maths.clamp(chipScroll - (int) Math.signum(scrollY) * 3, 0, Math.max(0, chipLabels().size() - 1));
            return true;
        }
        if (GuiUtil.hasControlDown()) {
            // Ctrl + wheel zooms.
            setZoom(itemScale + (float) Math.signum(scrollY) * 0.5f);
            return true;
        }
        // Shift scrolls a page at a time.
        int step = GuiUtil.hasShiftDown() ? rows : 1;
        scrollRow -= (int) Math.signum(scrollY) * step;
        return true;
    }

    /** A category in the left list: its icon head, then its name. */
    private final class CategoryButton extends StyledButton {
        private final Heads.@Nullable Category target;

        CategoryButton(int x, int y, int w, int h, Heads.@Nullable Category target) {
            super(x, y, w, h, target == null ? Component.translatable("gui.headcollection.category.all") : target.displayName(),
                    input -> selectCategory(target));
            this.target = target;
        }

        @Override
        protected void extractLabel(GuiGraphicsExtractor g, Style style, boolean hovered) {
            var font = GuiUtil.font();
            int iconSize = getHeight() >= 18 ? 16 : 12;
            int iconY = getY() + (getHeight() - iconSize) / 2;
            ItemStack icon = target == null ? new ItemStack(Items.PLAYER_HEAD)
                    : Heads.state(target) == Heads.State.LOADED ? target.icon() : null;
            if (icon != null) GuiUtil.bigItem(g, icon, getX() + 3, iconY, iconSize / 16f);
            int textX = getX() + 6 + iconSize;
            int color = style.buttonTextColor(hovered, active, selected);
            g.text(font, GuiUtil.ellipsize(font, getMessage(), getWidth() - (textX - getX()) - 3), textX, getY() + (getHeight() - 8) / 2, color);
        }
    }
}
