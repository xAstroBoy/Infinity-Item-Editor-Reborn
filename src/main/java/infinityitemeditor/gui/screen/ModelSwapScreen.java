package infinityitemeditor.gui.screen;

import infinityitemeditor.core.ItemData;
import infinityitemeditor.core.Maths;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.item.ItemModel;
import net.minecraft.client.renderer.item.MissingItemModel;
import net.minecraft.client.resources.model.ModelManager;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;

/**
 * Makes the item look like any other: a grid of every item model the game has loaded, resource
 * packs included, and of the blocks that have none, such as lava. The player head comes first; picking it goes on to the head editor, where its
 * skin is chosen (by player, by texture or from the head database).
 */
public class ModelSwapScreen extends ItemEditScreen {
    private static final float ICON_SCALE = 1.5f;
    private static final int CELL = 28;
    private static final Identifier HEAD = BuiltInRegistries.ITEM.getKey(Items.PLAYER_HEAD);

    private record Model(Identifier id, ItemStack icon, Component name, String searchText) {
    }

    private final List<Model> models;
    private List<Model> shown = List.of();
    private String search = "";
    private int scrollRow;
    private int gridX, gridY, cols, rows;

    public ModelSwapScreen(@Nullable Screen parent, EditSession session) {
        super(Component.translatable("gui.itemmodel"), parent, session);
        models = loadModels();
        showDummy = false;
    }

    /** The items in the game's own order, then the models only resource packs and mods have. */
    private static List<Model> loadModels() {
        TreeSet<Identifier> loaded = new TreeSet<>();
        for (Identifier file : net.minecraft.client.Minecraft.getInstance().getResourceManager()
                .listResources("items", id -> id.getPath().endsWith(".json")).keySet()) {
            String path = file.getPath();
            loaded.add(Identifier.fromNamespaceAndPath(file.getNamespace(), path.substring("items/".length(), path.length() - ".json".length())));
        }
        List<Model> out = new ArrayList<>();
        loaded.remove(HEAD);
        out.add(ofItem(HEAD, Items.PLAYER_HEAD));
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (item != Items.AIR && loaded.remove(id)) out.add(ofItem(id, item));
        }
        // Blocks without an item, such as lava and fire. Those drawn exactly like an item are left out.
        ModelManager models = net.minecraft.client.Minecraft.getInstance().getModelManager();
        for (Block block : BuiltInRegistries.BLOCK) {
            Identifier id = BuiltInRegistries.BLOCK.getKey(block);
            if (loaded.contains(id) || BuiltInRegistries.ITEM.containsKey(id)) continue;
            ItemModel look = models.getItemModel(id);
            if (look instanceof MissingItemModel || look == models.getItemModel(BuiltInRegistries.ITEM.getKey(block.asItem()))) continue;
            out.add(ofId(id, block.getName()));
        }
        for (Identifier id : loaded) out.add(ofId(id, Component.literal(id.getPath())));
        return out;
    }

    private static Model ofId(Identifier id, Component name) {
        ItemStack icon = new ItemStack(Items.PAPER);
        icon.set(DataComponents.ITEM_MODEL, id);
        return new Model(id, icon, name, name.getString().toLowerCase(Locale.ROOT) + "\n" + id);
    }

    private static Model ofItem(Identifier id, Item item) {
        ItemStack icon = new ItemStack(item);
        // An item may use another model than the one named after it.
        icon.set(DataComponents.ITEM_MODEL, id);
        Component name = icon.getHoverName();
        return new Model(id, icon, name, name.getString().toLowerCase(Locale.ROOT) + "\n" + id);
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 24;
        previewScale = 3;
        int left = 70, right = width - 14, buttonW = 80;
        EditBox box = add(new EditBox(font, left + 1, 23, right - left - 2 * (buttonW + 4) - 2, 18, Component.translatable("gui.wheel.search")));
        box.setHint(Component.translatable("gui.wheel.search").withStyle(ChatFormatting.DARK_GRAY));
        box.setMaxLength(100);
        box.setValue(search);
        box.setResponder(v -> {
            search = v;
            scrollRow = 0;
            refresh();
        });
        add(StyledButton.of(right - 2 * buttonW - 4, 22, buttonW, 20, Component.translatable("gui.modelswap.own"),
                () -> {
                    ItemStack own = ItemData.resetComponent(stack(), DataComponents.ITEM_MODEL);
                    // A real player head's skin is its own look.
                    setStack(own.is(Items.PLAYER_HEAD) ? own : ItemData.resetComponent(own, DataComponents.PROFILE));
                }))
                .tooltip(Component.translatable("gui.modelswap.own.tooltip"));
        add(StyledButton.of(right - buttonW, 22, buttonW, 20, Component.translatable("gui.modelswap.typeid"),
                () -> open(new ComponentFormScreen(this, session, DataComponents.ITEM_MODEL))))
                .tooltip(Component.translatable("gui.modelswap.typeid.tooltip"));

        cols = Math.max(1, (right - left) / CELL);
        rows = Math.max(1, (height - 32 - 52) / CELL);
        gridX = left + (right - left - cols * CELL) / 2;
        gridY = 52;
        addFooter();
        refresh();
        setInitialFocus(box);
    }

    private void refresh() {
        String q = search.toLowerCase(Locale.ROOT).trim();
        List<Model> found = new ArrayList<>();
        for (Model m : models) if (q.isEmpty() || m.searchText().contains(q)) found.add(m);
        shown = found;
    }

    private void pick(Model model) {
        if (!setComponent(DataComponents.ITEM_MODEL, model.id())) return;
        // Back in the head editor returns to the screen this one came from.
        if (model.id().equals(HEAD)) open(new HeadScreen(parent, session));
    }

    private int maxRow() {
        return Math.max(0, (shown.size() + cols - 1) / cols - rows);
    }

    private int indexAt(double mouseX, double mouseY) {
        if (!GuiUtil.inside(mouseX, mouseY, gridX, gridY, cols * CELL, rows * CELL)) return -1;
        int index = (scrollRow + (int) ((mouseY - gridY) / CELL)) * cols + (int) ((mouseX - gridX) / CELL);
        return index < shown.size() ? index : -1;
    }

    @Override
    protected void extractContentBehind(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        StyleManager.get().panel(g, gridX - 3, gridY - 3, cols * CELL + 6, rows * CELL + 6);
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        Style style = StyleManager.get();
        scrollRow = Maths.clamp(scrollRow, 0, maxRow());
        if (shown.isEmpty()) {
            g.centeredText(font, Component.translatable("gui.modelswap.none"), gridX + cols * CELL / 2, gridY + rows * CELL / 2 - 4, style.mutedColor());
            return;
        }
        Identifier current = stack().get(DataComponents.ITEM_MODEL);
        int hovered = indexAt(mouseX, mouseY);
        int start = scrollRow * cols, end = Math.min(shown.size(), start + rows * cols);
        for (int i = start; i < end; i++) {
            Model model = shown.get(i);
            int x = gridX + (i - start) % cols * CELL, y = gridY + (i - start) / cols * CELL;
            style.slot(g, x, y, CELL, i == hovered);
            GuiUtil.bigItem(g, model.icon(), x + 2, y + 2, ICON_SCALE);
            if (model.id().equals(current)) g.outline(x, y, CELL, CELL, style.accentColor());
        }
        if (maxRow() > 0) {
            int trackX = gridX + cols * CELL + 4, trackH = rows * CELL;
            int barH = Math.max(10, trackH * rows / (maxRow() + rows));
            int barY = gridY + (trackH - barH) * scrollRow / maxRow();
            g.fill(trackX, gridY, trackX + 3, gridY + trackH, 0x40FFFFFF);
            g.fill(trackX, barY, trackX + 3, barY + barH, style.accentColor());
        }
        if (hovered >= 0) {
            Model model = shown.get(hovered);
            List<Component> tip = new ArrayList<>();
            tip.add(model.name());
            tip.add(Component.literal(model.id().toString()).withStyle(ChatFormatting.DARK_GRAY));
            if (model.id().equals(HEAD)) tip.add(Component.translatable("gui.modelswap.head").withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int index = indexAt(event.x(), event.y());
        if (index >= 0) {
            pick(shown.get(index));
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = GuiUtil.hasShiftDown() ? rows : 1;
        scrollRow = Maths.clamp(scrollRow - (int) Math.signum(scrollY) * step, 0, maxRow());
        return true;
    }
}
