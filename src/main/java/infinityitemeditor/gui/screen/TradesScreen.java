package infinityitemeditor.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.serialization.DataResult;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.ScrollList;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledCycle;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * The trades of a villager, wandering trader or zombie villager spawn egg: the list on the left,
 * the selected trade's items and numbers on the right. Any item can be bought or sold, with all
 * of its components.
 */
public class TradesScreen extends ItemEditScreen {
    private static final List<EntityType<?>> MERCHANTS = List.of(EntityTypes.VILLAGER, EntityTypes.WANDERING_TRADER, EntityTypes.ZOMBIE_VILLAGER);
    private static final String BUY = "buy", BUY_B = "buyB", SELL = "sell";
    private static final int SLOT = 24;

    /** The item slot of a trade, drawn at x, y. */
    private record TradeSlot(String key, String label, int x, int y) {
    }

    private final List<TradeSlot> slots = new ArrayList<>();
    private ScrollList<CompoundTag> list;
    private int selected;
    private double scroll;

    public TradesScreen(@Nullable Screen parent, EditSession session) {
        super(Component.translatable("gui.trades"), parent, session);
        showDummy = false;
    }

    /** If the item spawns something that trades. */
    public static boolean isMerchant(ItemStack stack) {
        return MERCHANTS.contains(ItemData.entityType(stack, EntityTypes.PIG));
    }

    // ---------------------------------------------------------------- data

    private EntityType<?> type() {
        return ItemData.entityType(stack(), EntityTypes.PIG);
    }

    private List<CompoundTag> trades() {
        ListTag recipes = ItemData.entityTag(stack()).getCompoundOrEmpty("Offers").getListOrEmpty("Recipes");
        List<CompoundTag> out = new ArrayList<>();
        for (int i = 0; i < recipes.size(); i++) out.add(recipes.getCompoundOrEmpty(i).copy());
        return out;
    }

    private @Nullable CompoundTag current() {
        List<CompoundTag> trades = trades();
        return selected >= 0 && selected < trades.size() ? trades.get(selected) : null;
    }

    private boolean write(List<CompoundTag> trades) {
        // The game drops a trade it cannot read (and may drop the rest with it), so check each one first.
        for (int i = 0; i < trades.size(); i++) {
            DataResult<MerchantOffer> parsed = MerchantOffer.CODEC.parse(ItemData.ops(), trades.get(i));
            if (parsed.error().isPresent()) {
                showError("Trade " + (i + 1) + ": " + parsed.error().get().message());
                return false;
            }
        }
        CompoundTag tag = ItemData.entityTag(stack());
        if (trades.isEmpty()) {
            tag.remove("Offers");
        } else {
            ListTag recipes = new ListTag();
            recipes.addAll(trades);
            CompoundTag offers = tag.getCompoundOrEmpty("Offers").copy();
            offers.put("Recipes", recipes);
            tag.put("Offers", offers);
            if (type() != EntityTypes.WANDERING_TRADER) keepTrades(tag);
        }
        if (!apply(ItemData.withEntityData(stack(), type(), tag))) return false;
        if (list != null) list.setEntries(trades());
        return true;
    }

    /**
     * A villager with no XP at level 1 and no workstation loses its profession, and its trades
     * with it. At the top level it also never adds random trades of its own.
     */
    private static void keepTrades(CompoundTag tag) {
        CompoundTag data = tag.getCompoundOrEmpty("VillagerData").copy();
        if (data.getStringOr("type", "").isEmpty()) data.putString("type", "minecraft:plains");
        String profession = data.getStringOr("profession", "");
        if (profession.isEmpty() || profession.equals("minecraft:none")) data.putString("profession", "minecraft:librarian");
        if (data.getIntOr("level", 0) < 1) data.putInt("level", 5);
        tag.put("VillagerData", data);
        tag.putBoolean("VillagerDataFinalized", true);
        if (tag.getIntOr("Xp", 0) < 1) tag.putInt("Xp", 1);
    }

    private void editCurrent(java.util.function.Consumer<CompoundTag> edit) {
        List<CompoundTag> trades = trades();
        if (selected < 0 || selected >= trades.size()) return;
        edit.accept(trades.get(selected));
        write(trades);
    }

    private static ItemStack item(CompoundTag trade, String key) {
        Tag tag = trade.get(key);
        return tag == null ? ItemStack.EMPTY : ItemData.fromTag(tag).result().orElse(ItemStack.EMPTY);
    }

    private void setItem(String key, ItemStack item) {
        editCurrent(trade -> {
            if (item.isEmpty()) {
                if (key.equals(BUY_B)) trade.remove(key);
                return;
            }
            CompoundTag tag = ItemData.toTag(item);
            if (!key.equals(SELL)) {
                // A price only lists components the paid item must have; "without this one" can't be asked for.
                CompoundTag components = tag.getCompoundOrEmpty("components").copy();
                for (String id : List.copyOf(components.keySet())) if (id.startsWith("!")) components.remove(id);
                if (components.isEmpty()) tag.remove("components");
                else tag.put("components", components);
            }
            trade.put(key, tag);
        });
    }

    private static CompoundTag newTrade() {
        CompoundTag trade = new CompoundTag();
        trade.put(BUY, simple("minecraft:emerald"));
        trade.put(SELL, simple("minecraft:diamond"));
        trade.putInt("maxUses", Integer.MAX_VALUE);
        trade.putBoolean("rewardExp", false);
        return trade;
    }

    private static CompoundTag simple(String id) {
        CompoundTag tag = new CompoundTag();
        tag.putString("id", id);
        tag.putInt("count", 1);
        return tag;
    }

    private void select(int index) {
        selected = Math.max(0, Math.min(index, trades().size() - 1));
        rebuildWidgets();
    }

    /** Makes the item spawn this merchant; a spawn egg also becomes that mob's egg. */
    private void setMerchant(EntityType<?> type) {
        CompoundTag tag = ItemData.entityTag(stack());
        Optional<Holder<Item>> egg = SpawnEggItem.byId(type);
        if (egg.isPresent() && !apply(ItemData.withItem(stack(), egg.get().value()))) return;
        if (tag.contains("Offers") && type != EntityTypes.WANDERING_TRADER) keepTrades(tag);
        apply(ItemData.withEntityData(stack(), type, tag));
        rebuildWidgets();
    }

    // ---------------------------------------------------------------- widgets

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        slots.clear();
        numberBoxes.clear();
        if (list != null) scroll = list.getScroll();
        list = null;

        if (!isMerchant(stack())) {
            int w = 220, x = width / 2 - w / 2, y = height / 2 - 30;
            for (EntityType<?> merchant : MERCHANTS) {
                add(StyledButton.of(x, y, w, 20, Component.translatable("gui.trades.make", merchant.getDescription()), () -> setMerchant(merchant)));
                y += 24;
            }
            addFooter();
            return;
        }

        int top = 22, x = 50, w = width - 60;
        boolean villager = type() != EntityTypes.WANDERING_TRADER;
        int cell = villager ? (w - 12) / 4 : Math.min(140, w);
        add(new StyledCycle<>(x, top, cell, 20, Component.empty(), MERCHANTS, type(), EntityType::getDescription, this::setMerchant));
        if (villager) {
            addVillagerButton(x + cell + 4, top, cell, "profession", "villager profession");
            addVillagerButton(x + 2 * (cell + 4), top, cell, "type", "villager type");
            add(NumberSlider.ofInt(x + 3 * (cell + 4), top, cell, 20, Component.translatable("gui.trades.level"), 1, 5,
                    villagerData().getIntOr("level", 1), v -> writeVillagerData(data -> data.putInt("level", v))));
        }

        int y = top + 26;
        int listW = Math.max(110, (width - 30) * 2 / 5);
        int bottom = height - 30;
        List<CompoundTag> trades = trades();
        selected = Math.max(0, Math.min(selected, trades.size() - 1));
        list = add(new ScrollList<>(10, y, listW, bottom - y - 24, 20, this::renderTrade, (trade, i, event, lx) -> select(i)));
        list.setEntries(trades);
        list.setScroll(scroll);

        int by = bottom - 20, bw = (listW - 16) / 5;
        add(StyledButton.of(10, by, bw, 20, Component.literal("+"), () -> {
            List<CompoundTag> all = trades();
            all.add(newTrade());
            if (write(all)) {
                scroll = Double.MAX_VALUE;
                list.setScroll(scroll);
                select(all.size() - 1);
            }
        })).tooltip(Component.translatable("gui.trades.add"));
        boolean any = !trades.isEmpty();
        add(StyledButton.of(10 + (bw + 4), by, bw, 20, Component.literal("⧉"), () -> {
            List<CompoundTag> all = trades();
            all.add(selected + 1, all.get(selected).copy());
            if (write(all)) select(selected + 1);
        }).active(any)).tooltip(Component.translatable("gui.trades.duplicate"));
        add(StyledButton.of(10 + 2 * (bw + 4), by, bw, 20, Component.literal("✕"), () -> {
            List<CompoundTag> all = trades();
            all.remove(selected);
            if (write(all)) select(selected);
        }).active(any)).tooltip(Component.translatable("gui.trades.remove"));
        add(StyledButton.of(10 + 3 * (bw + 4), by, bw, 20, Component.literal("▲"), () -> move(-1)).active(selected > 0))
                .tooltip(Component.translatable("gui.trades.up"));
        add(StyledButton.of(10 + 4 * (bw + 4), by, bw, 20, Component.literal("▼"), () -> move(1)).active(selected < trades.size() - 1))
                .tooltip(Component.translatable("gui.trades.down"));

        CompoundTag trade = current();
        if (trade != null) addTradeEditor(trade, 20 + listW, y, width - listW - 30);
        addFooter();
    }

    private void move(int by) {
        List<CompoundTag> all = trades();
        int to = selected + by;
        if (to < 0 || to >= all.size()) return;
        java.util.Collections.swap(all, selected, to);
        if (write(all)) select(to);
    }

    private CompoundTag villagerData() {
        return ItemData.entityTag(stack()).getCompoundOrEmpty("VillagerData");
    }

    private void writeVillagerData(java.util.function.Consumer<CompoundTag> edit) {
        CompoundTag tag = ItemData.entityTag(stack());
        CompoundTag data = tag.getCompoundOrEmpty("VillagerData").copy();
        edit.accept(data);
        tag.put("VillagerData", data);
        // Fills in whatever is still missing: the game ignores incomplete villager data.
        keepTrades(tag);
        apply(ItemData.withEntityData(stack(), type(), tag));
    }

    private void addVillagerButton(int x, int y, int w, String key, String source) {
        String id = villagerData().getStringOr(key, "");
        String shown = id.isEmpty() ? "-" : id.substring(id.indexOf(':') + 1);
        add(StyledButton.of(x, y, w, 20, Component.literal(shown),
                () -> open(new IdPickerScreen(this, IdPickerScreen.source(source), id, picked -> writeVillagerData(data -> data.putString(key, picked))))))
                .tooltip(Component.translatable("gui.trades." + key));
    }

    private void addTradeEditor(CompoundTag trade, int x, int y, int w) {
        int cell = (w - 8) / 3;
        String[][] kinds = {{BUY, "gui.trades.buy"}, {BUY_B, "gui.trades.buyb"}, {SELL, "gui.trades.sell"}};
        for (int i = 0; i < 3; i++) {
            String key = kinds[i][0];
            int sx = x + i * (cell + 4);
            slots.add(new TradeSlot(key, kinds[i][1], sx + (cell - SLOT) / 2, y + 10));
            int sy = y + 10 + SLOT + 4;
            add(StyledButton.of(sx, sy, cell, 16, Component.translatable("gui.trades.pickid"), () -> pickId(key)))
                    .tooltip(Component.translatable("gui.trades.pickid.tooltip"));
            add(StyledButton.of(sx, sy + 18, cell, 16, Component.translatable("gui.trades.inventory"),
                    () -> open(new InventoryPickerScreen(this, picked -> setItem(key, picked)))));
            boolean set = !item(trade, key).isEmpty();
            if (key.equals(BUY_B)) {
                int half = (cell - 2) / 2;
                add(StyledButton.of(sx, sy + 36, half, 16, Component.translatable("gui.trades.edit"), () -> editItem(key)).active(set));
                add(StyledButton.of(sx + half + 2, sy + 36, cell - half - 2, 16, Component.literal("✕"), () -> {
                    setItem(key, ItemStack.EMPTY);
                    rebuildWidgets();
                }).active(set)).tooltip(Component.translatable("gui.trades.clear"));
            } else {
                add(StyledButton.of(sx, sy + 36, cell, 16, Component.translatable("gui.trades.edit"), () -> editItem(key)).active(set));
            }
        }
        int fy = y + 10 + SLOT + 4 + 56 + 10;
        addInt(trade, "maxUses", 4, x, fy, cell, 0);
        addInt(trade, "uses", 0, x + cell + 4, fy, cell, 0);
        addInt(trade, "xp", 1, x + 2 * (cell + 4), fy, cell, 0);
        fy += 30;
        addInt(trade, "specialPrice", 0, x, fy, cell, Integer.MIN_VALUE);
        addInt(trade, "demand", 0, x + cell + 4, fy, cell, Integer.MIN_VALUE);
        addFloat(trade, "priceMultiplier", x + 2 * (cell + 4), fy, cell);
        fy += 22;
        int half = (w - 4) / 2;
        add(new StyledToggle(x, fy, half, 18, Component.translatable("gui.trades.rewardexp"), trade.getBooleanOr("rewardExp", true),
                v -> editCurrent(t -> t.putBoolean("rewardExp", v))));
        add(StyledButton.of(x + half + 4, fy, w - half - 4, 18, Component.translatable("gui.trades.infinite"), () -> {
            editCurrent(t -> {
                t.putInt("maxUses", Integer.MAX_VALUE);
                t.putInt("uses", 0);
            });
            rebuildWidgets();
        }));
    }

    private final List<EditBox> numberBoxes = new ArrayList<>();

    private void addInt(CompoundTag trade, String key, int fallback, int x, int y, int w, int min) {
        addNumber(key, Integer.toString(trade.getIntOr(key, fallback)), x, y, w, text -> {
            int value = Integer.parseInt(text);
            if (value < min) throw new NumberFormatException();
            editCurrent(t -> t.putInt(key, value));
        });
    }

    private void addFloat(CompoundTag trade, String key, int x, int y, int w) {
        addNumber(key, Float.toString(trade.getFloatOr(key, 0f)), x, y, w, text -> {
            float value = Float.parseFloat(text);
            if (!Float.isFinite(value)) throw new NumberFormatException();
            editCurrent(t -> t.putFloat(key, value));
        });
    }

    private void addNumber(String key, String value, int x, int y, int w, java.util.function.Consumer<String> onChange) {
        EditBox box = add(new EditBox(font, x, y, w, 16, Component.translatable("gui.trades." + key)));
        box.setMaxLength(16);
        box.setValue(value);
        box.setResponder(text -> {
            try {
                onChange.accept(text.trim());
                box.setTextColor(0xFFE0E0E0);
            } catch (NumberFormatException e) {
                box.setTextColor(0xFFFF5555);
            }
        });
        numberBoxes.add(box);
    }

    // ---------------------------------------------------------------- items

    /** Changes only the item's id, keeping its count and components where they fit. */
    private void pickId(String key) {
        CompoundTag trade = current();
        if (trade == null) return;
        ItemStack old = item(trade, key);
        open(IdPickerScreen.forItem(this, old.isEmpty() ? "" : ItemData.shownId(old), id -> {
            Optional<Item> picked = ItemData.itemById(id);
            Optional<Block> block = ItemData.blockWithoutItem(id);
            if (picked.isEmpty() && block.isEmpty()) {
                showError(Component.translatable("gui.main.id.notitem", id).getString());
                return;
            }
            DataResult<ItemStack> result = picked.isEmpty() ? ItemData.withBlockLook(old, block.get())
                    : old.isEmpty() ? DataResult.success(new ItemStack(picked.get())) : ItemData.withItem(old, picked.get());
            result.result().ifPresent(item -> setItem(key, item));
        }));
    }

    /** The full editor on the slot's item; its Save button puts it back in the trade. */
    private void editItem(String key) {
        CompoundTag trade = current();
        if (trade != null) open(new MainScreen(this, EditSession.nested(item(trade, key), item -> setItem(key, item))));
    }

    private @Nullable TradeSlot slotAt(double mx, double my) {
        for (TradeSlot slot : slots) if (GuiUtil.inside(mx, my, slot.x(), slot.y(), SLOT, SLOT)) return slot;
        return null;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        TradeSlot slot = slotAt(event.x(), event.y());
        CompoundTag trade = current();
        if (slot == null || trade == null) return super.mouseClicked(event, doubleClick);
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT && !item(trade, slot.key()).isEmpty()) editItem(slot.key());
        else pickId(slot.key());
        return true;
    }

    /** Scrolling over an item changes its count. */
    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        TradeSlot slot = slotAt(mouseX, mouseY);
        CompoundTag trade = current();
        if (slot == null || trade == null) return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
        ItemStack item = item(trade, slot.key()).copy();
        if (item.isEmpty() || scrollY == 0) return true;
        int count = Math.max(1, Math.min(99, item.getCount() + (scrollY > 0 ? 1 : -1)));
        if (count > item.getMaxStackSize()) {
            if (item.has(DataComponents.MAX_DAMAGE)) return true;
            item.set(DataComponents.MAX_STACK_SIZE, count);
        }
        item.setCount(count);
        setItem(slot.key(), item);
        return true;
    }

    // ---------------------------------------------------------------- drawing

    private void renderTrade(GuiGraphicsExtractor g, CompoundTag trade, int index, int x, int y, int w, int h, boolean hovered, int mx, int my) {
        if (index == selected) g.fill(x, y, x + w, y + h, 0x60FFFFFF);
        else if (hovered) g.fill(x, y, x + w, y + h, 0x30FFFFFF);
        g.text(font, Integer.toString(index + 1), x + 3, y + 6, StyleManager.get().mutedColor());
        int ix = x + 20;
        String[] keys = {BUY, BUY_B, SELL};
        for (String key : keys) {
            if (key.equals(SELL)) {
                g.text(font, "→", ix + 1, y + 6, 0xFFFFFFFF);
                ix += 12;
            }
            ItemStack item = item(trade, key);
            if (!item.isEmpty()) {
                g.item(item, ix, y + 2);
                g.itemDecorations(font, item, ix, y + 2);
                if (GuiUtil.inside(mx, my, ix, y + 2, 16, 16)) g.setTooltipForNextFrame(font, item, mx, my);
            }
            ix += 20;
        }
        int max = trade.getIntOr("maxUses", 4);
        String uses = max == Integer.MAX_VALUE ? "∞" : trade.getIntOr("uses", 0) + "/" + max;
        if (ix + font.width(uses) + 3 <= x + w) g.text(font, uses, x + w - font.width(uses) - 3, y + 6, StyleManager.get().mutedColor());
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        int muted = StyleManager.get().mutedColor();
        if (list == null) {
            g.centeredText(font, Component.translatable("gui.trades.notmerchant"), width / 2, height / 2 - 46, muted);
            return;
        }
        CompoundTag trade = current();
        if (trade == null) {
            g.text(font, Component.translatable("gui.trades.empty"), list.getX() + list.getWidth() + 10, list.getY() + 6, muted);
            return;
        }
        for (EditBox box : numberBoxes) {
            g.text(font, GuiUtil.ellipsize(font, box.getMessage(), box.getWidth()), box.getX(), box.getY() - 9, muted);
        }
        TradeSlot over = slotAt(mouseX, mouseY);
        for (TradeSlot slot : slots) {
            g.centeredText(font, Component.translatable(slot.label()), slot.x() + SLOT / 2, slot.y() - 10, muted);
            StyleManager.get().slot(g, slot.x(), slot.y(), SLOT, slot == over);
            ItemStack item = item(trade, slot.key());
            if (!item.isEmpty()) {
                g.item(item, slot.x() + 4, slot.y() + 4);
                g.itemDecorations(font, item, slot.x() + 4, slot.y() + 4);
            }
            if (slot == over) {
                List<Component> tip = new ArrayList<>();
                if (!item.isEmpty()) {
                    tip.add(item.getHoverName());
                    tip.add(Component.literal(ItemData.itemId(item.getItem())).withStyle(ChatFormatting.DARK_GRAY));
                }
                tip.add(Component.translatable("gui.trades.slothelp").withStyle(ChatFormatting.GRAY));
                g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
            }
        }
    }
}
