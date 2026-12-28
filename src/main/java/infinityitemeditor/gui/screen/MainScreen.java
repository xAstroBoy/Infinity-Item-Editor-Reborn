package infinityitemeditor.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.CommandBinds;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.core.StyledText;
import infinityitemeditor.collection.SavedItems;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.GlowPalette;
import infinityitemeditor.gui.widget.IconButton;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.StyleTools;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledCycle;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.util.Unit;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/** The main editor: name, ID, count, damage and the doors to every other editor. */
public class MainScreen extends ItemEditScreen {
    private static final String[] LEFT_TABS = {"gui.main.nbt", "gui.main.tooltip", "gui.main.tools"};
    private static final String[] RIGHT_TABS = {"gui.main.display", "gui.main.data", "gui.main.other"};

    /** Kept when the widgets are rebuilt, so undo keeps working. */
    private @Nullable RichTextBox nameBox;
    private boolean nameHadFocus;
    private EditBox idField;
    private String idText;
    private boolean focusIdAfterInit;

    public MainScreen(@Nullable Screen parent, EditSession session) {
        super(Component.translatable("gui.main"), parent, session);
        StyleTools.closeInline();
    }

    public static MainScreen forHand(@Nullable Screen parent) {
        return new MainScreen(parent, EditSession.forHand());
    }

    /** An editor entry; {@code applies} says whether the item normally uses that editor. */
    private record Entry(String key, Supplier<Screen> opener, java.util.function.Predicate<ItemStack> applies) {
        Entry(String key, Supplier<Screen> opener) {
            this(key, opener, s -> true);
        }
    }

    /** Where the live NBT / tooltip pane starts under the left column (0: no room). */
    private int paneTop;
    private int paneX, paneW;
    private @Nullable ItemStack nbtLinesFor;
    private List<net.minecraft.util.FormattedCharSequence> nbtLines = List.of();

    @Override
    protected void init() {
        Config config = Config.get();
        int colW = columnWidth();
        int leftX = 6;
        int rightX = width - colW - 6;
        int cx = width / 2;

        // One-click UI theme switch (Vanilla / Spectrum / Modern) in the top bar.
        add(StyledButton.of(width - 96, 2, 90, 15,
                Component.literal("UI: ").append(StyleManager.get().name()), () -> {
                    StyleManager.next();
                    showOk(Component.translatable("gui.main.stylechanged", StyleManager.get().name()));
                    rebuildWidgets();
                }));

        // Tabs
        addTabs(leftX, colW, LEFT_TABS, config.mainLeftTab, tab -> config.mainLeftTab = tab);
        addTabs(rightX, colW, RIGHT_TABS, config.mainRightTab, tab -> config.mainRightTab = tab);
        boolean pane = config.mainLivePane && config.mainLeftTab != 2;
        int leftEnd = addColumn(leftX, colW, leftEntries(config.mainLeftTab), pane);
        addColumn(rightX, colW, rightEntries(config.mainRightTab), false);
        // The 1.16 NBT and Tooltip tabs showed the item's live NBT / tooltip in the column.
        paneX = leftX;
        paneW = colW;
        paneTop = pane && height - 30 - leftEnd >= 40 ? leftEnd + 2 : 0;

        // Center
        previewScale = 2;
        previewX = cx - 16;
        previewY = 22;
        int fieldW = Math.min(240, width - 2 * colW - 30);
        int fx = cx - fieldW / 2;
        int y = 66;

        ItemStack s = stack();
        if (nameBox == null) {
            // Custom names are italic, in the rarity's color, unless told otherwise.
            Style base = Style.EMPTY.withColor(s.getRarity().color()).withItalic(true);
            nameBox = new RichTextBox(currentName(), 1, 1024, base, 0xFF000000, this::onNameChanged).startUpright();
        } else if (!nameBox.text().equals(currentName())) {
            // Another editor, Reset or a paste changed the item behind the box.
            nameBox.load(currentName());
        }
        nameBox.place(fx, y - 1, fieldW - 22, 20);
        add(nameBox);
        add(StyledButton.of(fx + fieldW - 20, y - 1, 20, 20, Component.literal("✕"), () -> {
            setComponent(DataComponents.CUSTOM_NAME, null);
            nameBox.load(new StyledText());
        })).tooltip(Component.translatable("gui.main.resetname"));
        y += 21;
        y = StyleTools.addInline(this, nameBox, fx, y, fieldW, height < 300, this::rebuildWidgets);
        // Room for the "Item ID" label, unless the window is too short for it.
        y += height - 28 >= 248 ? 10 : 0;

        // The picker lists every item in the game, with nothing left out.
        add(StyledButton.of(fx + fieldW - 20, y - 1, 20, 20, Component.literal("☰"),
                () -> open(IdPickerScreen.forItem(this, idField.getValue(), this::onIdPicked))))
                .tooltip(Component.translatable("gui.main.id.pick"));
        idField = add(new EditBox(font, fx, y, fieldW - 22, 18, Component.translatable("gui.main.id")));
        idField.setMaxLength(256);
        idField.setValue(idText != null ? idText : ItemData.shownId(s));
        idField.setResponder(this::onIdChanged);
        updateIdColor();
        y += 24;

        nbtLinesFor = null;
        int maxCount = 99;
        // A typed field beside each slider, as the 1.16 NumberField + slider pair.
        int numW = 32;
        Integer maxDamage = s.get(DataComponents.MAX_DAMAGE);
        boolean damageable = maxDamage != null && maxDamage > 0;
        // Squeezed on short windows, so the last row stays above the footer.
        int step = Math.clamp((height - 28 - y) / (damageable ? 6 : 5), 14, 24);
        int rowH = Math.min(20, step - 2);
        numberRow(fx, y, fieldW, rowH, numW, Component.translatable("gui.main.count"), 1, maxCount, maxCount, s.getCount(), this::onCountChanged);
        y += step;

        if (damageable) {
            // Wide enough for the highest number the game takes, 2147483647.
            int damageW = 68;
            // Kept, so typing 5 on the way to 500 doesn't lower the damage to 5 for good.
            int[] wantedDamage = {s.getOrDefault(DataComponents.DAMAGE, 0)};
            NumberRow damage = numberRow(fx, y, fieldW, rowH, damageW, Component.translatable("gui.main.damage"), 0, maxDamage, maxDamage, wantedDamage[0], v -> {
                wantedDamage[0] = v;
                setComponent(DataComponents.DAMAGE, v);
            });
            y += step;
            Component maxLabel = Component.translatable("gui.main.maxdamage");
            NumberRow max = numberRow(fx, y, fieldW, rowH, damageW, null, 1, Integer.MAX_VALUE, Math.max(2048, maxDamage), maxDamage, v -> {
                int shown = Math.min(wantedDamage[0], v);
                ItemStack copy = stack().copy();
                copy.set(DataComponents.MAX_DAMAGE, v);
                copy.set(DataComponents.DAMAGE, shown);
                if (apply(ItemData.validate(copy))) damage.setRange(v, shown);
            });
            // The box has the number; the slider can't show one above its own range.
            max.slider.format(v -> maxLabel.getString());
        } else {
            add(StyledButton.of(fx, y, fieldW, rowH, Component.translatable("gui.main.makedamageable"), this::makeDamageable));
        }
        y += step;

        add(new StyledToggle(fx, y, fieldW / 2 - 2, rowH, Component.translatable("flag.unbreakable"), s.has(DataComponents.UNBREAKABLE),
                v -> setComponent(DataComponents.UNBREAKABLE, v ? Unit.INSTANCE : null)));
        Boolean glint = s.getComponentsPatch().split().added().get(DataComponents.ENCHANTMENT_GLINT_OVERRIDE);
        add(new StyledCycle<>(fx + fieldW / 2 + 2, y, fieldW / 2 - 2, rowH, Component.translatable("gui.main.glint"),
                Arrays.asList(null, Boolean.TRUE, Boolean.FALSE), glint,
                v -> v == null ? Component.translatable("gui.main.default") : (v ? Component.translatable("gui.toggle.on") : Component.translatable("gui.toggle.off")),
                v -> setComponent(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, v)));
        y += step;

        List<Rarity> rarities = new ArrayList<>(Arrays.asList(Rarity.values()));
        add(new StyledCycle<>(fx, y, fieldW, rowH, Component.translatable("gui.main.rarity"), rarities, s.getOrDefault(DataComponents.RARITY, Rarity.COMMON),
                r -> Component.literal(r.getSerializedName()).withStyle(r.color()), r -> setComponent(DataComponents.RARITY, r)));
        y += step;

        // Split by what the labels need: halves cut off "Name & lore only".
        Component nameLore = Component.translatable("gui.main.namelore");
        int nameLoreW = Math.clamp(font.width(nameLore) + font.width(": ") + font.width(Component.translatable("gui.toggle.off")) + 12, fieldW / 2 - 2, Math.max(fieldW / 2, fieldW - 72));
        add(new StyledToggle(fx, y, nameLoreW, rowH, nameLore, TooltipFlagsScreen.isNameLoreOnly(s), v -> {
            apply(ItemData.validate(TooltipFlagsScreen.withNameLoreOnly(stack(), v)));
            rebuildWidgets();
        })).tooltip(Component.translatable("gui.main.namelore.tooltip"));
        add(StyledButton.of(fx + nameLoreW + 4, y, fieldW - nameLoreW - 4, rowH, Component.translatable("gui.main.hidelines"), () -> open(new TooltipFlagsScreen(this, session))))
                .tooltip(Component.translatable("gui.main.hidelines.tooltip"));

        // A spawn egg: the Glow Color strip, as on the Spawn Egg screen (when there is room above the footer).
        if (s.getItem() instanceof net.minecraft.world.item.SpawnEggItem && y + 24 + 10 + 12 <= height - 28) {
            add(new GlowPalette(cx - GlowPalette.width() / 2, y + 34, () -> GlowPalette.teamOf(stack()), team -> {
                apply(GlowPalette.withTeam(stack(), team));
            }));
        }

        addFooter();

        if (focusIdAfterInit) {
            focusIdAfterInit = false;
            setFocused(idField);
            idField.moveCursorToEnd(false);
        }
    }

    /** A number box and a slider for the same value. The box may allow more than the slider reaches. */
    private static final class NumberRow {
        private final EditBox box;
        private final NumberSlider slider;
        private int value;
        private int max;

        private NumberRow(EditBox box, NumberSlider slider, int value, int max) {
            this.box = box;
            this.slider = slider;
            this.value = value;
            this.max = max;
        }

        /** Shows another range and value without reporting a change. */
        private void setRange(int max, int value) {
            this.max = max;
            this.value = value;
            slider.setRange(max, value);
            box.setValue(Integer.toString(value));
        }
    }

    private NumberRow numberRow(int x, int y, int w, int h, int boxW, @Nullable Component label, int min, int max, int sliderMax, int value,
                                java.util.function.IntConsumer onChange) {
        NumberSlider slider = add(NumberSlider.ofInt(x + boxW + 2, y, w - boxW - 2, h, label, min, sliderMax, value, onChange));
        EditBox box = add(new EditBox(font, x, y + 1, boxW, h - 2, Component.empty()));
        box.setMaxLength(10);
        box.setValue(Integer.toString(value));
        NumberRow row = new NumberRow(box, slider, value, max);
        box.setResponder(v -> {
            long n = v.matches("[0-9]{1,10}") ? Long.parseLong(v) : -1;
            boolean ok = n >= min && n <= row.max;
            box.setTextColor(ok ? 0xFFE0E0E0 : 0xFFFF5555);
            if (ok && n != row.value) {
                row.value = (int) n;
                slider.setNumber(n);
                onChange.accept((int) n);
            }
        });
        slider.setOnChange(v -> {
            row.value = (int) Math.round(v);
            box.setValue(Integer.toString(row.value));
            onChange.accept(row.value);
        });
        return row;
    }

    private StyledText currentName() {
        Component name = stack().get(DataComponents.CUSTOM_NAME);
        return name == null ? new StyledText() : StyledText.of(name);
    }

    /** Wide enough for an icon and the longest label of every tab, as far as the window has room. */
    private int columnWidth() {
        int need = 104;
        for (int tab = 0; tab < 3; tab++) {
            for (Entry e : leftEntries(tab)) need = Math.max(need, font.width(Component.translatable(e.key())) + IconButton.ICON_TEXT);
            for (Entry e : rightEntries(tab)) need = Math.max(need, font.width(Component.translatable(e.key())) + IconButton.ICON_TEXT);
        }
        return Math.clamp(need, 104, Math.max(104, Math.min(190, (width - 230) / 2)));
    }

    /** Three tabs over a column, each as wide as its label needs. */
    private void addTabs(int x, int w, String[] keys, int selected, java.util.function.IntConsumer select) {
        int spare = w - 2 * (keys.length - 1);
        int[] needs = new int[keys.length];
        for (int i = 0; i < keys.length; i++) spare -= needs[i] = font.width(Component.translatable(keys[i])) + 8;
        for (int i = 0; i < keys.length; i++) {
            int tab = i, extra = Math.floorDiv(spare, keys.length - i);
            spare -= extra;
            add(StyledButton.of(x, 20, needs[i] + extra, 16, Component.translatable(keys[i]), () -> {
                select.accept(tab);
                Config.save();
                rebuildWidgets();
            }).selected(selected == i));
            x += needs[i] + extra + 2;
        }
    }

    /** Adds a column of entry buttons; returns the y below the last one. */
    private int addColumn(int x, int w, List<Entry> entries, boolean compact) {
        int y = 40;
        ItemStack s = stack();
        boolean hide = Config.get().hideInapplicableEditors;
        List<Entry> shown = new ArrayList<>();
        for (Entry entry : entries) {
            if (!hide || entry.applies().test(s)) shown.add(entry);
        }
        // Squeeze the buttons when the window is short, so no entry is ever hidden. With a
        // pane below, the buttons are a bit lower so the pane gets the rest.
        int step = shown.isEmpty() ? 20 : Math.max(10, Math.min(compact && height < 400 ? 18 : 22, (height - 28 - y) / shown.size()));
        int h = step - 2;
        for (Entry entry : shown) {
            boolean applies = entry.applies().test(s);
            Component label = Component.translatable(entry.key());
            java.util.function.Consumer<net.minecraft.client.input.InputWithModifiers> action = input -> {
                Screen screen = entry.opener().get();
                if (screen != null) open(screen);
            };
            // In a narrow window the label goes before the icon.
            ItemStack icon = font.width(label) <= w - IconButton.ICON_TEXT ? EditorIcons.of(entry.key()) : null;
            StyledButton button = add(icon != null ? new IconButton(x, y, w, h, label, icon, action) : new StyledButton(x, y, w, h, label, action))
                    .dimmed(!applies);
            if (!applies) button.tooltip(Component.translatable("gui.main.notapplicable"));
            y += step;
        }
        return y;
    }

    /** Every editor this screen opens, by key, without the entries that act at once (copy, paste, give...). */
    public java.util.Map<String, Supplier<Screen>> editors() {
        java.util.Set<String> skip = java.util.Set.of("gui.main.style", "gui.main.savecollection", "gui.main.copysnbt",
                "gui.main.pastesnbt", "gui.main.copygive", "gui.main.give");
        java.util.Map<String, Supplier<Screen>> out = new java.util.LinkedHashMap<>();
        for (int tab = 0; tab < 3; tab++) {
            for (Entry e : leftEntries(tab)) if (!skip.contains(e.key())) out.putIfAbsent(e.key(), e.opener());
            for (Entry e : rightEntries(tab)) if (!skip.contains(e.key())) out.putIfAbsent(e.key(), e.opener());
        }
        return out;
    }

    private static java.util.function.Predicate<ItemStack> has(DataComponentType<?> type) {
        return s -> s.has(type);
    }

    private static java.util.function.Predicate<ItemStack> is(net.minecraft.world.item.Item... items) {
        return s -> {
            for (net.minecraft.world.item.Item item : items) if (s.is(item)) return true;
            return false;
        };
    }

    private Supplier<Screen> component(DataComponentType<?> type) {
        return () -> new ComponentFormScreen(this, session, type);
    }

    private List<Entry> leftEntries(int tab) {
        List<Entry> list = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                if (CommandBinds.available()) list.add(new Entry("gui.bindcommand", () -> CommandBinds.screen(this, stack(), this::setStack)));
                list.add(new Entry("gui.abilities", () -> new AbilitiesScreen(this, session)));
                list.add(new Entry("gui.components", () -> new ComponentBrowserScreen(this, session)));
                list.add(new Entry("gui.nbt", () -> new NbtTreeScreen(this, session)));
                list.add(new Entry("gui.nbtwindows", () -> new NbtWindowsScreen(this, session)));
                list.add(new Entry("gui.rawnbt", () -> new RawNbtScreen(this, session)));
                list.add(new Entry("gui.jsoneditor", () -> new JsonEditorScreen(this, session)));
                list.add(new Entry("gui.iteminspector", () -> new ItemInspectorScreen(this, session)));
                list.add(new Entry("gui.customdata", component(DataComponents.CUSTOM_DATA)));
            }
            case 1 -> {
                list.add(new Entry("gui.loreeditor", () -> new LoreEditorScreen(this, session)));
                list.add(new Entry("gui.itemflag", () -> new TooltipFlagsScreen(this, session)));
                list.add(new Entry("gui.color", () -> new ColorScreen(this, session)));
                list.add(new Entry("gui.texteditor", () -> new TextEditorScreen(this, session, DataComponents.CUSTOM_NAME)));
                list.add(new Entry("gui.itemname", () -> new TextEditorScreen(this, session, DataComponents.ITEM_NAME)));
                list.add(new Entry("gui.tooltipstyle", component(DataComponents.TOOLTIP_STYLE)));
            }
            default -> {
                list.add(new Entry("gui.main.style", () -> {
                    StyleManager.next();
                    showOk(Component.translatable("gui.main.stylechanged", StyleManager.get().name()));
                    return null;
                }));
                list.add(new Entry("gui.chatstyle", () -> new ChatStyleScreen(this, null)));
                list.add(new Entry("gui.headcollection",() -> new HeadCollectionScreen(this)));
                list.add(new Entry("gui.itemspawner", () -> new ItemSpawnerScreen(this)));
                list.add(new Entry("gui.tagexplorer", () -> new TagExplorerScreen(this, stack())));
                list.add(new Entry("gui.externalnbt", () -> new ExternalNbtScreen(this, session)));
                list.add(new Entry("gui.player", () -> new PlayerScreen(this)));
                list.add(new Entry("gui.playerattributes", () -> new PlayerAttributesScreen(this)));
                list.add(new Entry("gui.main.savecollection", () -> {
                    SavedItems.add(stack());
                    showOk(Component.translatable("gui.main.savedcollection"));
                    return null;
                }));
                list.add(new Entry("gui.main.copysnbt", () -> {
                    copySnbt();
                    return null;
                }));
                list.add(new Entry("gui.main.pastesnbt", () -> {
                    pasteSnbt();
                    return null;
                }));
                list.add(new Entry("gui.main.copygive", () -> {
                    ItemActions.copyGiveCommand(stack());
                    showOk(Component.translatable("gui.main.copied"));
                    return null;
                }));
                list.add(new Entry("gui.main.give", () -> {
                    ItemActions.give(stack());
                    return null;
                }));
                list.add(new Entry("gui.allwidgets", () -> new AllWidgetsScreen(this)));
            }
        }
        return list;
    }

    private List<Entry> rightEntries(int tab) {
        List<Entry> list = new ArrayList<>();
        switch (tab) {
            case 0 -> {
                list.add(new Entry("gui.enchantment", () -> new EnchantmentScreen(this, session, false)));
                list.add(new Entry("gui.storedenchants", () -> new EnchantmentScreen(this, session, true), has(DataComponents.STORED_ENCHANTMENTS)));
                list.add(new Entry("gui.trim", () -> new TrimScreen(this, session),
                        s -> s.has(DataComponents.TRIM) || s.is(net.minecraft.tags.ItemTags.TRIMMABLE_ARMOR)));
                list.add(new Entry("gui.dyecolor", () -> new ColorScreen(this, session),
                        s -> s.has(DataComponents.DYED_COLOR) || s.is(net.minecraft.tags.ItemTags.CAULDRON_CAN_REMOVE_DYE)));
                // The 1.16 map color: tints the filled map's drawing (see ColorScreen.Target.MAP).
                list.add(new Entry("gui.mapcolor", () -> new ColorScreen(this, session), is(net.minecraft.world.item.Items.FILLED_MAP)));
                list.add(new Entry("gui.itemmodel", () -> new ModelSwapScreen(this, session)));
                list.add(new Entry("gui.banner", () -> new BannerScreen(this, session),
                        s -> s.has(DataComponents.BANNER_PATTERNS) || s.getItem() instanceof net.minecraft.world.item.BannerItem || s.is(net.minecraft.world.item.Items.SHIELD)));
                list.add(new Entry("gui.fireworks", () -> new FireworkScreen(this, session),
                        s -> s.has(DataComponents.FIREWORKS) || s.is(net.minecraft.world.item.Items.FIREWORK_ROCKET)));
                list.add(new Entry("gui.firework_explosion", () -> new FireworkScreen(this, session),
                        s -> s.has(DataComponents.FIREWORK_EXPLOSION) || s.is(net.minecraft.world.item.Items.FIREWORK_STAR)));
                list.add(new Entry("gui.mapdecorations", component(DataComponents.MAP_DECORATIONS),
                        s -> s.has(DataComponents.MAP_DECORATIONS) || s.is(net.minecraft.world.item.Items.FILLED_MAP)));
                list.add(new Entry("gui.potdecorations", component(DataComponents.POT_DECORATIONS),
                        s -> s.has(DataComponents.POT_DECORATIONS) || s.is(net.minecraft.world.item.Items.DECORATED_POT)));
                list.add(new Entry("gui.signtext", component(DataComponents.SIGN_TEXT_FRONT),
                        s -> s.has(DataComponents.SIGN_TEXT_FRONT) || s.is(net.minecraft.tags.ItemTags.SIGNS) || s.is(net.minecraft.tags.ItemTags.HANGING_SIGNS)));
            }
            case 1 -> {
                list.add(new Entry("gui.abilities", () -> new AbilitiesScreen(this, session)));
                list.add(new Entry("gui.attributewheel", () -> new AttributeScreen(this, session)));
                list.add(new Entry("gui.potion", () -> new EffectScreen(this, session, false),
                        s -> s.has(DataComponents.POTION_CONTENTS) || s.has(DataComponents.CONSUMABLE)));
                list.add(new Entry("gui.entityeffects", () -> EffectScreen.forEntity(this, session), has(DataComponents.ENTITY_DATA)));
                list.add(new Entry("gui.stew", () -> new EffectScreen(this, session, true), has(DataComponents.SUSPICIOUS_STEW_EFFECTS)));
                list.add(new Entry("gui.canplaceon", () -> new BlockPredicateScreen(this, session, true),
                        s -> s.getItem() instanceof net.minecraft.world.item.BlockItem || s.has(DataComponents.CAN_PLACE_ON)));
                list.add(new Entry("gui.candestroy", () -> new BlockPredicateScreen(this, session, false)));
                list.add(new Entry("gui.book", () -> new BookScreen(this, session),
                        s -> s.has(DataComponents.WRITTEN_BOOK_CONTENT) || s.has(DataComponents.WRITABLE_BOOK_CONTENT)));
                list.add(new Entry("gui.head", () -> new HeadScreen(this, session), s -> s.has(DataComponents.PROFILE) || s.is(net.minecraft.world.item.Items.PLAYER_HEAD)));
                list.add(new Entry("gui.food", component(DataComponents.FOOD), has(DataComponents.FOOD)));
                list.add(new Entry("gui.consumable", component(DataComponents.CONSUMABLE), has(DataComponents.CONSUMABLE)));
                list.add(new Entry("gui.goathorn", component(DataComponents.INSTRUMENT),
                        s -> s.has(DataComponents.INSTRUMENT) || s.is(net.minecraft.world.item.Items.GOAT_HORN)));
                list.add(new Entry("gui.jukebox", component(DataComponents.JUKEBOX_PLAYABLE), has(DataComponents.JUKEBOX_PLAYABLE)));
                list.add(new Entry("gui.noteblocksound", component(DataComponents.NOTE_BLOCK_SOUND),
                        s -> s.has(DataComponents.NOTE_BLOCK_SOUND) || s.is(net.minecraft.world.item.Items.PLAYER_HEAD)));
                list.add(new Entry("gui.recipes", component(DataComponents.RECIPES),
                        s -> s.has(DataComponents.RECIPES) || s.is(net.minecraft.world.item.Items.KNOWLEDGE_BOOK)));
            }
            default -> {
                java.util.function.Predicate<ItemStack> entity = s -> s.has(DataComponents.ENTITY_DATA)
                        || s.getItem() instanceof net.minecraft.world.item.SpawnEggItem;
                list.add(new Entry("gui.entity", () -> new EntityScreen(this, session), entity));
                list.add(new Entry("gui.trades", () -> new TradesScreen(this, session), TradesScreen::isMerchant));
                list.add(new Entry("gui.variants", () -> new VariantScreen(this, session),
                        entity.or(s -> s.getItem() instanceof net.minecraft.world.item.MobBucketItem)
                                .or(is(net.minecraft.world.item.Items.PAINTING))));
                list.add(new Entry("gui.armorstandeditor", () -> new ArmorStandScreen(this, session), is(net.minecraft.world.item.Items.ARMOR_STAND)));
                list.add(new Entry("gui.armorstandequipment", () -> new ArmorStandEquipScreen(this, session), entity.or(is(net.minecraft.world.item.Items.ARMOR_STAND))));
                list.add(new Entry("gui.container", () -> new ContainerScreen(this, session), has(DataComponents.CONTAINER)));
                list.add(new Entry("gui.bundle", () -> new BundleScreen(this, session), has(DataComponents.BUNDLE_CONTENTS)));
                list.add(new Entry("gui.genericblock", () -> new GenericBlockScreen(this, session), s -> s.getItem() instanceof net.minecraft.world.item.BlockItem));
                list.add(new Entry("gui.entitydata", component(DataComponents.ENTITY_DATA), entity));
                list.add(new Entry("gui.equippable", component(DataComponents.EQUIPPABLE), has(DataComponents.EQUIPPABLE)));
                list.add(new Entry("gui.tool", component(DataComponents.TOOL), has(DataComponents.TOOL)));
                list.add(new Entry("gui.weapon", component(DataComponents.WEAPON), has(DataComponents.WEAPON)));
                list.add(new Entry("gui.maxstack", component(DataComponents.MAX_STACK_SIZE)));
                list.add(new Entry("gui.lock", component(DataComponents.LOCK)));
                list.add(new Entry("gui.sulfurcube", () -> new SulfurCubeScreen(this, session)));
                list.add(new Entry("gui.mannequin", () -> new MannequinScreen(this, session)));
                list.add(new Entry("gui.projectiles", component(DataComponents.CHARGED_PROJECTILES),
                        s -> s.has(DataComponents.CHARGED_PROJECTILES) || s.is(net.minecraft.world.item.Items.CROSSBOW)));
                list.add(new Entry("gui.bees", component(DataComponents.BEES),
                        s -> s.has(DataComponents.BEES) || is(net.minecraft.world.item.Items.BEEHIVE, net.minecraft.world.item.Items.BEE_NEST).test(s)));
                list.add(new Entry("gui.lodestone", component(DataComponents.LODESTONE_TRACKER),
                        s -> s.has(DataComponents.LODESTONE_TRACKER) || s.is(net.minecraft.world.item.Items.COMPASS)));
                list.add(new Entry("gui.commandblock", () -> new CommandBlockScreen(this, session),
                        is(net.minecraft.world.item.Items.COMMAND_BLOCK, net.minecraft.world.item.Items.CHAIN_COMMAND_BLOCK,
                                net.minecraft.world.item.Items.REPEATING_COMMAND_BLOCK, net.minecraft.world.item.Items.COMMAND_BLOCK_MINECART)));
            }
        }
        return list;
    }

    // ---------------------------------------------------------------- field handlers

    private void onNameChanged() {
        setComponent(DataComponents.CUSTOM_NAME, nameBox.text().isEmpty() ? null : nameBox.text().toComponent());
    }

    /** The picker returns to this screen right after, which rebuilds the widgets from the new item. */
    private void onIdPicked(String id) {
        applyId(id);
        if (knownId(id)) idText = null;
        else showError(Component.translatable("gui.main.id.notitem", id).getString());
    }

    private void onIdChanged(String text) {
        idText = text;
        if (applyId(text)) {
            // Rebuild so count/damage widgets match the new item, then return to the ID box.
            focusIdAfterInit = true;
            rebuildWidgets();
            return;
        }
        updateIdColor();
    }

    /** Changes the item to this ID, or to the look of a block that has no item. False when nothing changed. */
    private boolean applyId(String id) {
        Optional<Item> item = ItemData.itemById(id);
        Optional<Block> look = ItemData.blockLook(stack());
        if (item.isPresent()) {
            return (item.get() != stack().getItem() || look.isPresent()) && apply(ItemData.withItem(stack(), item.get()));
        }
        Optional<Block> block = ItemData.blockWithoutItem(id);
        if (block.isEmpty() || block.equals(look) || !apply(ItemData.withBlockLook(stack(), block.get()))) return false;
        showOk(ItemData.isAirId(id) ? Component.translatable("gui.main.id.air") : Component.translatable("gui.main.id.look", block.get().getName()));
        return true;
    }

    private static boolean knownId(String id) {
        return ItemData.itemById(id).isPresent() || ItemData.blockWithoutItem(id).isPresent();
    }

    private void updateIdColor() {
        if (idField == null) return;
        idField.setTextColor(knownId(idField.getValue()) ? 0xFFE0E0E0 : 0xFFFF5555);
    }

    private void onCountChanged(int count) {
        ItemStack copy = stack().copy();
        copy.setCount(count);
        Integer maxDamage = copy.get(DataComponents.MAX_DAMAGE);
        if (count > copy.getMaxStackSize() && maxDamage != null) {
            // Kept, so dragging the slider back to 1 gives the durability back.
            droppedMaxDamage = maxDamage;
            droppedDamage = copy.getOrDefault(DataComponents.DAMAGE, 0);
            if (apply(ItemData.validate(copy))) showOk(Component.translatable("gui.main.stackeddurability"));
            return;
        }
        if (count == 1 && droppedMaxDamage > 0 && maxDamage == null) {
            copy.set(DataComponents.MAX_STACK_SIZE, 1);
            copy.set(DataComponents.MAX_DAMAGE, droppedMaxDamage);
            copy.set(DataComponents.DAMAGE, droppedDamage);
            droppedMaxDamage = 0;
        }
        apply(ItemData.validate(copy));
    }

    /** The durability a tool had before its count went over 1, or 0. */
    private int droppedMaxDamage, droppedDamage;

    private void makeDamageable() {
        ItemStack copy = stack().copy();
        copy.setCount(1);
        copy.set(DataComponents.MAX_STACK_SIZE, 1);
        copy.set(DataComponents.MAX_DAMAGE, 100);
        copy.set(DataComponents.DAMAGE, 0);
        if (apply(ItemStack.validateStrict(copy))) {
            rebuildWidgets();
        }
    }

    private void copySnbt() {
        minecraft.keyboardHandler.setClipboard(ItemData.toSnbt(stack()));
        showOk(Component.translatable("gui.main.copied"));
    }

    private void pasteSnbt() {
        String clip = minecraft.keyboardHandler.getClipboard();
        if (clip == null || clip.isBlank()) {
            showError("Clipboard is empty");
            return;
        }
        String text = clip.trim();
        // A /give command (the 1.16 editor's paste), item SNBT, or a bare id[components] argument.
        boolean command = text.startsWith("/give ") || text.startsWith("give ") || !text.startsWith("{");
        if (apply(command ? ItemData.fromGiveCommand(text) : ItemData.fromSnbt(text))) {
            idText = null;
            rebuildWidgets();
            showOk(Component.translatable("gui.main.pasted"));
        }
    }

    @Override
    protected void onStackChanged() {
        updateIdColor();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        nameHadFocus = getFocused() == nameBox;
        return super.mouseClicked(event, doubleClick);
    }

    /** Back to the name after using a button, so typing goes on. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (nameHadFocus && minecraft.gui.screen() == this && !(getFocused() instanceof EditBox)) setFocused(nameBox);
        nameHadFocus = false;
        return handled;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        boolean typing = getFocused() instanceof EditBox || getFocused() instanceof RichTextBox;
        if (!typing) {
            if (event.isCopy()) {
                copySnbt();
                return true;
            }
            if (event.isPaste()) {
                pasteSnbt();
                return true;
            }
            if (event.key() == InputConstants.KEY_T) {
                if (train == null) train = Train.random();
                return true;
            }
        }
        return super.keyPressed(event);
    }

    // ---------------------------------------------------------------- the train

    /** If a new train should be sent each time the last one has left (off, as in the original). */
    private static final boolean AUTOMATIC_TRAINS = false;
    private @Nullable Train train;

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        if (idField != null) {
            g.text(font, Component.translatable("gui.main.id"), idField.getX(), idField.getY() - 9, StyleManager.get().mutedColor());
        }
        if (nameBox != null) {
            g.text(font, Component.translatable("gui.main.name"), nameBox.getX(), nameBox.getY() - 9, StyleManager.get().mutedColor());
        }
        if (paneTop > 0) {
            int paneH = height - 30 - paneTop;
            if (Config.get().mainLeftTab == 1) {
                drawTooltipPane(g, paneX, paneTop, paneW, paneH);
            } else {
                // Live NBT, in the NBT colors.
                StyleManager.get().panel(g, paneX, paneTop, paneW, paneH);
                if (nbtLinesFor != stack()) {
                    nbtLinesFor = stack();
                    nbtLines = new ArrayList<>();
                    for (String raw : ItemData.toPrettySnbt(ItemData.toTag(stack())).split("\n")) {
                        nbtLines.addAll(font.split(ItemData.highlightSnbt(raw), paneW - 6));
                    }
                }
                int ly = paneTop + 3;
                for (var line : nbtLines) {
                    if (ly + 9 > paneTop + paneH - 2) break;
                    g.text(font, line, paneX + 3, ly, 0xFFFFFFFF);
                    ly += 9;
                }
            }
        }
        if (train != null && !train.draw(g, width)) {
            train = AUTOMATIC_TRAINS ? Train.random() : null;
        }
    }
}

