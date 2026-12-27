package infinityitemeditor.gui.screen;

import infinityitemeditor.collection.LegacyCollections;
import infinityitemeditor.collection.SavedItems;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.core.Maths;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.StyledCycle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Supplier;

/**
 * The item spawner: pick a collection on the left (every item, every creative tab, your saved
 * items), narrow it with the filters on the right, click an item to get it (Shift+click drops it).
 * The original left this screen unfinished; its collections and filter list are kept here.
 */
public class ItemSpawnerScreen extends ParentScreen {
    private static final int FILTER_W = 150;
    /** Ctrl + wheel over the grid; 0 picks a size from the screen. */
    private static float zoom;
    private float itemScale = 1f;
    private int CELL = 20;

    /** A tri-state filter: ignore, must match, must not match. */
    private enum Tri {
        ANY, YES, NO;

        boolean test(boolean value) {
            return this == ANY || (this == YES) == value;
        }

        Component label() {
            return Component.translatable("gui.itemspawner.filter." + name().toLowerCase(Locale.ROOT));
        }
    }

    private record Collection(Component name, Supplier<ItemStack> icon, Supplier<List<ItemStack>> items) {
    }

    private static int selected;
    private static String idFilter = "";
    private static String nameFilter = "";
    private static String tooltipFilter = "";
    private static Tri enchantable = Tri.ANY;
    private static Tri armor = Tri.ANY;
    private static Tri block = Tri.ANY;
    private static Tri blockEntity = Tri.ANY;
    private static int minLight;
    private static int minHardness = -1;

    private final List<Collection> collections = new ArrayList<>();
    private final Map<ItemStack, String> tooltipCache = new IdentityHashMap<>();
    private List<ItemStack> shown = List.of();
    private boolean dirty = true;
    private int scrollRow;
    private int listW, gridX, gridY, cols, rows;
    private float animation;
    private long lastTime = System.currentTimeMillis();

    public ItemSpawnerScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.itemspawner"), parent);
    }

    private void buildCollections() {
        collections.clear();
        collections.add(new Collection(Component.translatable("gui.itemspawner.all"), () -> new ItemStack(Items.COMPASS), () -> {
            List<ItemStack> list = new ArrayList<>();
            for (Item item : BuiltInRegistries.ITEM) {
                if (item != Items.AIR) list.add(new ItemStack(item));
            }
            return list;
        }));
        if (minecraft != null && minecraft.level != null && minecraft.player != null) {
            try {
                CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), minecraft.options.operatorItemsTab().get(), minecraft.level.registryAccess());
            } catch (RuntimeException e) {
                // Tabs keep what they had.
            }
        }
        for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
            if (tab.getType() != CreativeModeTab.Type.CATEGORY || infinityitemeditor.tabs.ModTabs.isOff(tab)) continue;
            collections.add(new Collection(tab.getDisplayName(), tab::getIconItem, () -> {
                List<ItemStack> items = new ArrayList<>(tab.getDisplayItems());
                items.removeIf(infinityitemeditor.tabs.MobDividers::isDivider);
                return items;
            }));
        }
        collections.add(new Collection(Component.translatable("itemGroup.ItemCollections"), () -> new ItemStack(Items.ENDER_CHEST), () -> {
            List<ItemStack> list = new ArrayList<>(SavedItems.items());
            list.addAll(LegacyCollections.boxes());
            return list;
        }));
        selected = Maths.clamp(selected, 0, collections.size() - 1);
    }

    @Override
    protected void init() {
        buildCollections();
        listW = 20;
        for (Collection c : collections) listW = Math.max(listW, font.width(c.name()) + 24);
        listW = Math.min(listW, width / 4);

        int fx = width - FILTER_W - 6;
        int y = 34;
        y = addField(fx, y, "gui.itemspawner.itemid", idFilter, v -> idFilter = v);
        y = addField(fx, y, "gui.itemspawner.name", nameFilter, v -> nameFilter = v);
        y = addField(fx, y, "gui.itemspawner.tooltip", tooltipFilter, v -> tooltipFilter = v);
        y += 12;
        y = addTri(fx, y, "gui.itemspawner.enchantable", enchantable, v -> enchantable = v);
        y = addTri(fx, y, "gui.itemspawner.armor", armor, v -> armor = v);
        y += 12;
        y = addTri(fx, y, "gui.itemspawner.block", block, v -> block = v);
        add(NumberSlider.ofInt(fx, y, FILTER_W, 18, Component.translatable("gui.itemspawner.lightlevel"), 0, 15, minLight, v -> {
            minLight = v;
            dirty = true;
        }));
        y += 20;
        add(NumberSlider.ofInt(fx, y, FILTER_W, 18, Component.translatable("gui.itemspawner.hardness"), -1, 50, minHardness, v -> {
            minHardness = v;
            dirty = true;
        }).format(v -> v < 0 ? Component.translatable("gui.itemspawner.filter.any").getString() : ">= " + (long) v));
        y += 20;
        addTri(fx, y, "gui.itemspawner.tileentity", blockEntity, v -> blockEntity = v);

        gridX = 14 + listW;
        gridY = 30;
        int areaW = fx - 8 - gridX, areaH = height - 30 - gridY;
        itemScale = GuiUtil.gridScale(zoom, areaW, areaH, 32, 400);
        CELL = GuiUtil.gridCell(itemScale);
        cols = Math.max(1, areaW / CELL);
        rows = Math.max(1, areaH / CELL);
        backButton(width / 2 - 50, height - 24, 100);
        dirty = true;
    }

    private int addField(int x, int y, String key, String value, java.util.function.Consumer<String> setter) {
        EditBox box = add(new EditBox(font, x, y, FILTER_W, 16, Component.translatable(key)));
        box.setHint(Component.translatable(key).withStyle(ChatFormatting.DARK_GRAY));
        box.setMaxLength(256);
        box.setValue(value);
        box.setResponder(v -> {
            setter.accept(v);
            scrollRow = 0;
            dirty = true;
        });
        return y + 20;
    }

    private int addTri(int x, int y, String key, Tri value, java.util.function.Consumer<Tri> setter) {
        add(new StyledCycle<>(x, y, FILTER_W, 18, Component.translatable(key), List.of(Tri.values()), value, Tri::label, v -> {
            setter.accept(v);
            scrollRow = 0;
            dirty = true;
        }));
        return y + 20;
    }

    // ---------------------------------------------------------------- filtering

    private List<ItemStack> filtered() {
        if (!dirty) return shown;
        dirty = false;
        List<ItemStack> result = new ArrayList<>();
        if (collections.isEmpty()) return shown = result;
        List<ItemStack> source;
        try {
            source = collections.get(selected).items().get();
        } catch (RuntimeException e) {
            source = List.of();
        }
        String id = idFilter.toLowerCase(Locale.ROOT).trim();
        String name = nameFilter.toLowerCase(Locale.ROOT).trim();
        String tip = tooltipFilter.toLowerCase(Locale.ROOT).trim();
        for (ItemStack stack : source) {
            try {
                if (matches(stack, id, name, tip)) result.add(stack);
            } catch (RuntimeException e) {
                // An item that cannot be inspected is left out.
            }
        }
        return shown = result;
    }

    private boolean matches(ItemStack stack, String id, String name, String tip) {
        if (stack.isEmpty()) return false;
        if (!id.isEmpty() && !ItemData.itemId(stack.getItem()).contains(id)) return false;
        if (!name.isEmpty() && !stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(name)) return false;
        if (!tip.isEmpty() && !tooltipText(stack).contains(tip)) return false;
        if (!enchantable.test(stack.isEnchantable() || stack.has(DataComponents.ENCHANTABLE))) return false;
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (!armor.test(equippable != null && equippable.slot().isArmor())) return false;
        boolean isBlock = stack.getItem() instanceof BlockItem;
        if (!block.test(isBlock)) return false;
        if (minLight > 0 || minHardness >= 0 || blockEntity != Tri.ANY) {
            if (!isBlock) return false;
            Block b = ((BlockItem) stack.getItem()).getBlock();
            BlockState state = b.defaultBlockState();
            if (state.getLightEmission() < minLight) return false;
            if (minHardness >= 0 && (b.defaultDestroyTime() < 0 || b.defaultDestroyTime() < minHardness)) return false;
            if (!blockEntity.test(state.hasBlockEntity())) return false;
        }
        return true;
    }

    private String tooltipText(ItemStack stack) {
        return tooltipCache.computeIfAbsent(stack, s -> {
            StringBuilder sb = new StringBuilder();
            var context = minecraft.level != null ? net.minecraft.world.item.Item.TooltipContext.of(minecraft.level) : net.minecraft.world.item.Item.TooltipContext.EMPTY;
            for (Component line : s.getTooltipLines(context, minecraft.player, TooltipFlag.NORMAL)) {
                sb.append(line.getString()).append('\n');
            }
            return sb.toString().toLowerCase(Locale.ROOT);
        });
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        var style = StyleManager.get();
        long now = System.currentTimeMillis();
        if (now - lastTime > 18) {
            animation += 0.1f;
            lastTime = now;
        }
        // Collections, with the selected one bobbing as in the original.
        for (int i = 0; i < collections.size(); i++) {
            Collection c = collections.get(i);
            int y = 30 + 20 * i;
            if (y + 16 > height - 30) break;
            boolean over = GuiUtil.inside(mouseX, mouseY, 6, y, listW, 16);
            boolean sel = i == selected;
            int bob = sel ? (int) Math.round(-Math.sin(animation) / 1.8 * 2) : 0;
            ItemStack icon;
            try {
                icon = c.icon().get();
            } catch (RuntimeException e) {
                icon = new ItemStack(Items.BARRIER);
            }
            g.item(icon, 6, y + bob);
            g.text(font, Component.literal(GuiUtil.ellipsize(font, c.name().getString(), listW - 22)), 26, y + 4 + bob,
                    over || sel ? style.accentColor() : style.textColor());
        }
        int accent = style.accentColor();
        g.fill(10 + listW, 30, 11 + listW, height - 30, accent);
        int fx = width - FILTER_W - 6;
        g.fill(fx - 6, 30, fx - 5, height - 30, accent);
        g.centeredText(font, Component.translatable("gui.itemspawner.filters"), fx + FILTER_W / 2, 22, accent);
        g.centeredText(font, Component.translatable("gui.itemspawner.itemfilters"), fx + FILTER_W / 2, 34 + 60 + 2, style.mutedColor());
        g.centeredText(font, Component.translatable("gui.itemspawner.blockfilters"), fx + FILTER_W / 2, 34 + 60 + 12 + 40 + 2, style.mutedColor());

        List<ItemStack> items = filtered();
        int maxRow = Math.max(0, (items.size() + cols - 1) / cols - rows);
        scrollRow = Maths.clamp(scrollRow, 0, maxRow);
        ItemStack hovered = null;
        int start = scrollRow * cols;
        for (int i = 0; i < rows * cols && start + i < items.size(); i++) {
            ItemStack stack = items.get(start + i);
            int x = gridX + (i % cols) * CELL, y = gridY + (i / cols) * CELL;
            boolean over = GuiUtil.inside(mouseX, mouseY, x, y, CELL, CELL);
            style.slot(g, x, y, CELL, over);
            GuiUtil.gridItem(g, stack, x + 2, y + 2, itemScale, true);
            if (over) hovered = stack;
        }
        g.text(font, Component.translatable("gui.itemspawner.count", items.size(), scrollRow + 1, maxRow + 1), gridX, height - 28 + 2, style.mutedColor());
        if (hovered != null) {
            g.setTooltipForNextFrame(font, hovered, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x(), my = event.y();
        for (int i = 0; i < collections.size(); i++) {
            int y = 30 + 20 * i;
            if (GuiUtil.inside(mx, my, 6, y, listW, 16)) {
                selected = i;
                scrollRow = 0;
                animation = 0;
                tooltipCache.clear();
                dirty = true;
                return true;
            }
        }
        if (GuiUtil.inside(mx, my, gridX, gridY, cols * CELL, rows * CELL)) {
            int col = (int) ((mx - gridX) / CELL), row = (int) ((my - gridY) / CELL);
            int index = (scrollRow + row) * cols + col;
            List<ItemStack> items = filtered();
            if (index >= 0 && index < items.size()) {
                ItemStack stack = items.get(index).copy();
                if (event.button() == 2) stack.setCount(stack.getMaxStackSize());
                if (event.hasShiftDown()) ItemActions.drop(stack);
                else ItemActions.give(stack);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (GuiUtil.inside(mouseX, mouseY, gridX, gridY, cols * CELL, rows * CELL)) {
            if (GuiUtil.hasControlDown()) {
                // Ctrl + wheel: bigger or smaller items, keeping the top items in view.
                int first = scrollRow * cols;
                zoom = Maths.clamp(itemScale + (float) Math.signum(scrollY) * 0.5f, 1f, 6f);
                rebuildWidgets();
                scrollRow = first / Math.max(1, cols);
                return true;
            }
            scrollRow -= (int) Math.signum(scrollY) * (GuiUtil.hasShiftDown() ? rows : 1);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
