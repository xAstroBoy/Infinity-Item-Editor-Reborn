package infinityitemeditor.gui.screen;

import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledCycle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.cow.MushroomCow;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.equine.Variant;
import net.minecraft.world.entity.animal.fish.Salmon;
import net.minecraft.world.entity.animal.fish.TropicalFish;
import net.minecraft.world.entity.animal.fox.Fox;
import net.minecraft.world.entity.animal.parrot.Parrot;
import net.minecraft.world.entity.animal.rabbit.Rabbit;
import net.minecraft.world.item.DyeColor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Every variant, color and pattern component of the game in one place: mob variants and sound
 * variants (used by spawn eggs, buckets and the mobs they make), collars, sheep and shulker
 * colors, tropical fish, paintings, banner base colors, trim materials and pottery patterns.
 * Any item can carry any of them; "Default" removes the value.
 */
public class VariantScreen extends ItemEditScreen {
    private record Row<T>(DataComponentType<T> type, List<T> values) {
    }

    private static int page;
    private final List<Row<?>> rows = new ArrayList<>();

    public VariantScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.variants"), parent, session);
        holder(DataComponents.VILLAGER_VARIANT, Registries.VILLAGER_TYPE);
        holder(DataComponents.WOLF_VARIANT, Registries.WOLF_VARIANT);
        holder(DataComponents.WOLF_SOUND_VARIANT, Registries.WOLF_SOUND_VARIANT);
        dye(DataComponents.WOLF_COLLAR);
        holder(DataComponents.CAT_VARIANT, Registries.CAT_VARIANT);
        holder(DataComponents.CAT_SOUND_VARIANT, Registries.CAT_SOUND_VARIANT);
        dye(DataComponents.CAT_COLLAR);
        holder(DataComponents.PIG_VARIANT, Registries.PIG_VARIANT);
        holder(DataComponents.PIG_SOUND_VARIANT, Registries.PIG_SOUND_VARIANT);
        holder(DataComponents.COW_VARIANT, Registries.COW_VARIANT);
        holder(DataComponents.COW_SOUND_VARIANT, Registries.COW_SOUND_VARIANT);
        holder(DataComponents.CHICKEN_VARIANT, Registries.CHICKEN_VARIANT);
        holder(DataComponents.CHICKEN_SOUND_VARIANT, Registries.CHICKEN_SOUND_VARIANT);
        holder(DataComponents.FROG_VARIANT, Registries.FROG_VARIANT);
        holder(DataComponents.ZOMBIE_NAUTILUS_VARIANT, Registries.ZOMBIE_NAUTILUS_VARIANT);
        holder(DataComponents.PAINTING_VARIANT, Registries.PAINTING_VARIANT);
        values(DataComponents.FOX_VARIANT, Fox.Variant.values());
        values(DataComponents.SALMON_SIZE, Salmon.Variant.values());
        values(DataComponents.PARROT_VARIANT, Parrot.Variant.values());
        values(DataComponents.MOOSHROOM_VARIANT, MushroomCow.Variant.values());
        values(DataComponents.RABBIT_VARIANT, Rabbit.Variant.values());
        values(DataComponents.HORSE_VARIANT, Variant.values());
        values(DataComponents.LLAMA_VARIANT, Llama.Variant.values());
        values(DataComponents.AXOLOTL_VARIANT, Axolotl.Variant.values());
        values(DataComponents.TROPICAL_FISH_PATTERN, TropicalFish.Pattern.values());
        dye(DataComponents.TROPICAL_FISH_BASE_COLOR);
        dye(DataComponents.TROPICAL_FISH_PATTERN_COLOR);
        dye(DataComponents.SHEEP_COLOR);
        dye(DataComponents.SHULKER_COLOR);
        dye(DataComponents.CUSHION_COLOR);
        dye(DataComponents.BASE_COLOR);
        dye(DataComponents.DYE);
        holder(DataComponents.PROVIDES_TRIM_MATERIAL, Registries.TRIM_MATERIAL);
        holder(DataComponents.PROVIDES_POTTERY_PATTERN, Registries.DECORATED_POT_PATTERN);
        holder(DataComponents.DAMAGE_TYPE, Registries.DAMAGE_TYPE);
    }

    private <T> void holder(DataComponentType<Holder<T>> type, ResourceKey<? extends Registry<? extends T>> registry) {
        List<Holder<T>> values = new ArrayList<>(ItemData.<T>holders(registry));
        if (!values.isEmpty()) rows.add(new Row<>(type, values));
    }

    @SafeVarargs
    private <T> void values(DataComponentType<T> type, T... values) {
        rows.add(new Row<>(type, new ArrayList<>(Arrays.asList(values))));
    }

    private void dye(DataComponentType<DyeColor> type) {
        values(type, DyeColor.values());
    }

    private static Component name(Object value) {
        if (value == null) return Component.translatable("gui.main.default");
        if (value instanceof Holder<?> h) return Component.literal(ItemData.holderId(h));
        if (value instanceof StringRepresentable s) return Component.literal(s.getSerializedName());
        return Component.literal(value.toString().toLowerCase(Locale.ROOT));
    }

    private static Component label(DataComponentType<?> type) {
        return Component.literal(ItemData.componentId(type).getPath().replace('/', ' ').replace('_', ' '));
    }

    private static boolean showAll;

    /**
     * The mob (or painting) this item makes, as an id path: a spawn egg's or entity_data's type,
     * a mob bucket's fish or axolotl, a painting; null when the item makes none.
     */
    private String mob() {
        net.minecraft.world.item.ItemStack s = stack();
        if (s.has(DataComponents.ENTITY_DATA) || s.getItem() instanceof net.minecraft.world.item.SpawnEggItem) {
            net.minecraft.world.entity.EntityType<?> type = ItemData.entityType(s, null);
            if (type != null) return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        }
        String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(s.getItem()).getPath();
        if (s.getItem() instanceof net.minecraft.world.item.MobBucketItem && id.endsWith("_bucket")) {
            return id.substring(0, id.length() - "_bucket".length());
        }
        if (s.is(net.minecraft.world.item.Items.PAINTING)) return "painting";
        return null;
    }

    /** The component's mob: "axolotl" for axolotl/variant; llamas, villagers and horses cover their kin. */
    private static boolean belongsTo(DataComponentType<?> type, String mob) {
        String path = ItemData.componentId(type).getPath();
        int slash = path.indexOf('/');
        if (slash < 0) return false;
        String owner = path.substring(0, slash);
        return owner.equals(mob)
                || (owner.equals("llama") && mob.equals("trader_llama"))
                || (owner.equals("villager") && mob.equals("zombie_villager"));
    }

    /** The rows for this item's mob, or every row when it has none (or "all" is on). */
    private List<Row<?>> shown() {
        String mob = mob();
        if (showAll || mob == null) return rows;
        List<Row<?>> mine = new ArrayList<>();
        for (Row<?> row : rows) if (belongsTo(row.type(), mob)) mine.add(row);
        return mine.isEmpty() ? rows : mine;
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        List<Row<?>> rows = shown();
        if (mob() != null) {
            add(StyledButton.of(width - 110, 4, 100, 20,
                    Component.translatable(showAll ? "gui.variants.thismob" : "gui.variants.all"), () -> {
                        showAll = !showAll;
                        page = 0;
                        rebuildWidgets();
                    }));
        }
        int cols = width >= 420 ? 2 : 1;
        int gap = 6;
        int colW = Math.min(240, (width - 20 - gap * (cols - 1)) / cols);
        int left = width / 2 - (colW * cols + gap * (cols - 1)) / 2;
        int top = 46;
        int perCol = Math.max(1, (height - top - 54) / 22);
        int perPage = perCol * cols;
        int pages = Math.max(1, (rows.size() + perPage - 1) / perPage);
        page = Math.max(0, Math.min(page, pages - 1));
        int start = page * perPage;
        for (int i = 0; i < perPage && start + i < rows.size(); i++) {
            int x = left + (i / perCol) * (colW + gap);
            int y = top + (i % perCol) * 22;
            addRow(rows.get(start + i), x, y, colW);
        }
        if (pages > 1) {
            int y = height - 48;
            add(StyledButton.of(width / 2 - 104, y, 60, 20, Component.literal("<"), () -> {
                page = (page - 1 + pages) % pages;
                rebuildWidgets();
            }));
            add(StyledButton.of(width / 2 + 44, y, 60, 20, Component.literal(">"), () -> {
                page = (page + 1) % pages;
                rebuildWidgets();
            }));
        }
        addFooter();
    }

    private <T> void addRow(Row<T> row, int x, int y, int w) {
        List<T> values = new ArrayList<>();
        values.add(null);
        values.addAll(row.values());
        boolean own = stack().getComponentsPatch().split().added().has(row.type());
        T current = own ? stack().get(row.type()) : null;
        if (current != null && !values.contains(current)) values.add(current);
        add(new StyledCycle<>(x, y, w, 20, label(row.type()), values, current, VariantScreen::name, v -> {
            if (v == null) apply(ItemData.validate(ItemData.resetComponent(stack(), row.type())));
            else setComponent(row.type(), v);
        }));
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        g.centeredText(font, Component.translatable("gui.variants.help"), width / 2, 30, StyleManager.get().mutedColor());
    }
}
