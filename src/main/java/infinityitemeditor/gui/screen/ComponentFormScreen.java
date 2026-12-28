package infinityitemeditor.gui.screen;

import infinityitemeditor.compat.McCompat;
import infinityitemeditor.core.CommandBinds;
import infinityitemeditor.core.ComponentCatalog;
import infinityitemeditor.core.ComponentSchemas;
import infinityitemeditor.core.ComponentSchemas.Field;
import infinityitemeditor.core.Maths;
import infinityitemeditor.core.ComponentSchemas.Schema;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.GlowPalette;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledCycle;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.DoubleTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.IntTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.ShortTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * A form for any data component. Components the game documents (see {@link ComponentSchemas})
 * show every field with a plain label, a help line on hover and the right control: sliders over
 * the real range, switches, choices, and searchable pickers for items, blocks, sounds, effects,
 * entities and #tags. Optional fields not set yet are listed with a Set button, so nothing has to
 * be typed by name. Other components fall back to a generic form of their value. Every change is
 * checked with the component's own codec and applied at once when valid; an invalid value is
 * shown in red and never applied. "Raw SNBT" opens the text editor.
 */
public class ComponentFormScreen extends ItemEditScreen {
    private static final int ROW = 22;
    private static final int INDENT = 12;

    private enum Kind { COMPOUND, LIST, LEAF, ADD, ABSENT }

    /** A form row; {@code spec} is the field it shows, {@code schema} its object schema, {@code parent} the schema it belongs to. */
    private record Row(List<Object> path, String label, int depth, Kind kind, @Nullable Field spec, @Nullable Schema schema, @Nullable Schema parent) {
    }

    private enum NewType {
        STRING("text"), INT("integer"), DOUBLE("decimal"), BOOLEAN("true/false"), COMPOUND("group {}"), LIST("list []");
        final String label;

        NewType(String label) {
            this.label = label;
        }

        Tag create() {
            return switch (this) {
                case STRING -> StringTag.valueOf("");
                case INT -> IntTag.valueOf(0);
                case DOUBLE -> DoubleTag.valueOf(0);
                case BOOLEAN -> ByteTag.valueOf(false);
                case COMPOUND -> new CompoundTag();
                case LIST -> new ListTag();
            };
        }
    }

    private final DataComponentType<?> type;
    private final ComponentCatalog.@Nullable Entry entry;
    private Tag root;
    private final List<Row> rows = new ArrayList<>();
    /** Widgets of each row, with their x offset, moved as the form scrolls. */
    private final List<Placed> placed = new ArrayList<>();
    private @Nullable List<Object> addingAt;
    private String newKey = "";
    private NewType newType = NewType.STRING;
    private int scroll;
    private int top, bottom;
    private @Nullable String error;

    private record Placed(AbstractWidget widget, int row, int x) {
    }

    /** The best editor for a component: its own screen when it has one, otherwise the form. */
    public static Screen forType(Screen parent, EditSession session, DataComponentType<?> type) {
        if (type == net.minecraft.core.component.DataComponents.BANNER_PATTERNS) return new BannerScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.FIREWORKS
                || type == net.minecraft.core.component.DataComponents.FIREWORK_EXPLOSION) return new FireworkScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.ENCHANTMENTS) return new EnchantmentScreen(parent, session, false);
        if (type == net.minecraft.core.component.DataComponents.STORED_ENCHANTMENTS) return new EnchantmentScreen(parent, session, true);
        if (type == net.minecraft.core.component.DataComponents.TRIM) return new TrimScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.DYED_COLOR) return new ColorScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.LORE) return new LoreEditorScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.ATTRIBUTE_MODIFIERS) return new AttributeScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.POTION_CONTENTS) return new EffectScreen(parent, session, false);
        if (type == net.minecraft.core.component.DataComponents.SUSPICIOUS_STEW_EFFECTS) return new EffectScreen(parent, session, true);
        if (type == net.minecraft.core.component.DataComponents.PROFILE) return new HeadScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.ITEM_MODEL) return new ModelSwapScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.CONTAINER) return new ContainerScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.WRITTEN_BOOK_CONTENT
                || type == net.minecraft.core.component.DataComponents.WRITABLE_BOOK_CONTENT) return new BookScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.CAN_PLACE_ON) return new BlockPredicateScreen(parent, session, true);
        if (type == net.minecraft.core.component.DataComponents.CAN_BREAK) return new BlockPredicateScreen(parent, session, false);
        if (type == net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY) return new TooltipFlagsScreen(parent, session);
        if (type == net.minecraft.core.component.DataComponents.CUSTOM_NAME) return new TextEditorScreen(parent, session, net.minecraft.core.component.DataComponents.CUSTOM_NAME);
        if (type == net.minecraft.core.component.DataComponents.ITEM_NAME) return new TextEditorScreen(parent, session, net.minecraft.core.component.DataComponents.ITEM_NAME);
        return new ComponentFormScreen(parent, session, type);
    }

    public ComponentFormScreen(Screen parent, EditSession session, DataComponentType<?> type) {
        super(title(type), parent, session);
        this.type = type;
        this.entry = ComponentCatalog.of(type);
        this.root = load();
    }

    private static Component title(DataComponentType<?> type) {
        ComponentCatalog.Entry e = ComponentCatalog.of(type);
        String id = ItemData.componentId(type).toString();
        return e != null ? Component.literal(e.name()).append(Component.literal("  " + id).withStyle(ChatFormatting.DARK_GRAY)) : Component.literal(id);
    }

    /** The component's value as a tag, or a working starting value when the item does not have it. */
    private Tag load() {
        // A vanilla goat horn stores a preset id string ("minecraft:ponder_goat_horn"); expand it
        // into its inline fields so the form lets you swap the sound to any SoundEvent directly.
        if (type == net.minecraft.core.component.DataComponents.INSTRUMENT) {
            var inst = stack().get(net.minecraft.core.component.DataComponents.INSTRUMENT);
            if (inst != null) {
                var encoded = net.minecraft.world.item.Instrument.DIRECT_CODEC.encodeStart(ItemData.ops(), inst.instrument().value()).result();
                if (encoded.isPresent() && encoded.get() instanceof CompoundTag c) return c;
            }
        }
        String snbt = componentSnbt(type);
        if (!snbt.isEmpty()) {
            var parsed = ItemData.parseSnbt(snbt).result();
            if (parsed.isPresent()) return parsed.get();
        }
        List<String> tries = new ArrayList<>();
        Schema schema = ComponentSchemas.object(type);
        Field value = ComponentSchemas.value(type);
        if (schema != null) tries.add(entryDefault(schema));
        if (value != null) tries.add(value.defaultSnbt());
        tries.addAll(ComponentCatalog.startingValues(type));
        for (String t : tries) {
            if (ItemData.withComponentSnbt(stack(), type, t).result().isPresent()) {
                var parsed = ItemData.parseSnbt(t).result();
                if (parsed.isPresent()) return parsed.get();
            }
        }
        for (String t : tries) {
            var parsed = ItemData.parseSnbt(t).result();
            if (parsed.isPresent()) return parsed.get();
        }
        return new CompoundTag();
    }

    // ---------------------------------------------------------------- schemas

    private static List<Field> fieldsFor(Schema s, CompoundTag c) {
        if (!s.dispatched()) return s.fields();
        List<Field> out = new ArrayList<>(s.fields());
        Schema chosen = dispatchCase(s, c);
        if (chosen != null) out.addAll(chosen.fields());
        return out;
    }

    private static @Nullable Schema dispatchCase(Schema s, CompoundTag c) {
        String v = c.getStringOr(s.dispatchKey(), "");
        if (!v.contains(":")) v = "minecraft:" + v;
        return s.cases().get(v);
    }

    /** A new entry of a schema: its required defaults (for a dispatched one, its first kind). */
    private static String entryDefault(Schema s) {
        if (!s.dispatched()) return s.defaultSnbt();
        String first = s.cases().keySet().iterator().next();
        return caseDefault(s, first);
    }

    private static String caseDefault(Schema s, String kind) {
        Schema chosen = s.cases().get(kind);
        String inner = chosen == null ? "{}" : chosen.defaultSnbt();
        String body = inner.substring(1, inner.length() - 1);
        return "{" + s.dispatchKey() + ":\"" + kind + "\"" + (body.isEmpty() ? "" : "," + body) + "}";
    }

    private static @Nullable Tag parse(String snbt) {
        return ItemData.parseSnbt(snbt).result().orElse(null);
    }

    // ---------------------------------------------------------------- tag paths

    private @Nullable Tag at(List<Object> path) {
        Tag t = root;
        for (Object key : path) {
            if (key instanceof String s && t instanceof CompoundTag c) t = c.get(s);
            else if (key instanceof Integer i && t instanceof ListTag l && i < l.size()) t = l.get(i);
            else return null;
        }
        return t;
    }

    private void put(List<Object> path, Tag value) {
        if (path.isEmpty()) {
            root = value;
            return;
        }
        Tag parent = at(path.subList(0, path.size() - 1));
        Object key = path.get(path.size() - 1);
        if (key instanceof String s && parent instanceof CompoundTag c) c.put(s, value);
        else if (key instanceof Integer i && parent instanceof ListTag l && i < l.size()) l.set(i, value);
    }

    private void delete(List<Object> path) {
        if (path.isEmpty()) return;
        Tag parent = at(path.subList(0, path.size() - 1));
        Object key = path.get(path.size() - 1);
        if (key instanceof String s && parent instanceof CompoundTag c) c.remove(s);
        else if (key instanceof Integer i && parent instanceof ListTag l && i < l.size()) l.remove((int) i);
    }

    private static List<Object> child(List<Object> path, Object key) {
        List<Object> out = new ArrayList<>(path);
        out.add(key);
        return out;
    }

    /** Ids, sets and text are edited as one field even when the value is a list or an array. */
    private static boolean editedAsLeaf(@Nullable Field spec, Tag tag) {
        if (spec == null || tag instanceof CompoundTag) return false;
        return spec.type() == ComponentSchemas.Type.SET || spec.type() == ComponentSchemas.Type.TEXT || spec.type() == ComponentSchemas.Type.ID;
    }

    private void collect(Tag tag, List<Object> path, String label, int depth, @Nullable Field spec, @Nullable Schema schema, @Nullable Schema parent) {
        if (editedAsLeaf(spec, tag)) {
            rows.add(new Row(path, label, depth, Kind.LEAF, spec, null, parent));
        } else if (tag instanceof CompoundTag c) {
            rows.add(new Row(path, label, depth, Kind.COMPOUND, spec, schema, parent));
            if (schema == null && path.equals(addingAt)) rows.add(new Row(path, "", depth + 1, Kind.ADD, null, null, null));
            Set<String> known = new HashSet<>();
            if (schema != null) {
                for (Field f : fieldsFor(schema, c)) {
                    known.add(f.key());
                    if (c.contains(f.key())) {
                        collect(c.get(f.key()), child(path, f.key()), f.label(), depth + 1, f,
                                f.type() == ComponentSchemas.Type.OBJECT ? f.sub() : null, schema);
                    } else if (!f.required()) {
                        rows.add(new Row(child(path, f.key()), f.label(), depth + 1, Kind.ABSENT, f, null, schema));
                    }
                }
            }
            Schema mapEntry = path.isEmpty() ? ComponentSchemas.mapEntry(type) : null;
            for (String key : new ArrayList<>(c.keySet())) {
                if (!known.contains(key)) collect(c.get(key), child(path, key), key, depth + 1, null, mapEntry, null);
            }
        } else if (tag instanceof ListTag l) {
            rows.add(new Row(path, label, depth, Kind.LIST, spec, null, parent));
            if (spec == null && path.equals(addingAt)) rows.add(new Row(path, "", depth + 1, Kind.ADD, null, null, null));
            for (int i = 0; i < l.size(); i++) {
                Field element = spec != null ? spec.element() : null;
                Schema entrySchema = spec != null ? spec.sub() : null;
                collect(l.get(i), child(path, i), "#" + (i + 1), depth + 1, element, entrySchema, null);
            }
        } else {
            rows.add(new Row(path, label, depth, Kind.LEAF, spec, null, parent));
        }
    }

    // ---------------------------------------------------------------- applying

    /** Applies the form when the component's codec accepts it. */
    private void commit() {
        var result = ItemData.withComponentSnbt(stack(), type, ItemData.toPrettySnbt(root));
        if (result.result().isPresent()) {
            setStack(result.result().get());
            error = null;
        } else {
            error = result.error().map(e -> e.message()).orElse("Invalid value");
        }
    }

    private void structureChanged() {
        commit();
        rebuildWidgets();
    }

    // ---------------------------------------------------------------- widgets

    private int formW() {
        return Math.min(560, width - 20);
    }

    private int left() {
        return width / 2 - formW() / 2;
    }

    private int labelW(Row row) {
        return Math.min(160, Math.max(60, font.width(row.label()) + 10));
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        top = 58;
        boolean glow = type == net.minecraft.core.component.DataComponents.ENTITY_DATA
                || type == net.minecraft.core.component.DataComponents.BUCKET_ENTITY_DATA;
        bottom = height - (glow ? 80 : 56);
        rows.clear();
        placed.clear();
        String rootLabel = entry != null ? entry.name() : ItemData.componentId(type).getPath();
        collect(root, new ArrayList<>(), rootLabel, 0, ComponentSchemas.value(type), ComponentSchemas.object(type), null);
        int formW = formW();
        int left = left();
        for (int i = 0; i < rows.size(); i++) addRowWidgets(i, rows.get(i), left, formW);

        if (glow && root instanceof CompoundTag) {
            add(GlowPalette.forTag(width / 2 - GlowPalette.width() / 2, height - 64, () -> (CompoundTag) root, t -> structureChanged()));
        }

        boolean binds = type == net.minecraft.core.component.DataComponents.CUSTOM_DATA && CommandBinds.available();
        int by = height - 50, bw = binds ? (formW - 16) / 5 : (formW - 12) / 4;
        if (binds) {
            add(StyledButton.of(left, by, bw, 20, Component.translatable("gui.bindcommand"), () -> {
                Screen screen = CommandBinds.screen(this, stack(), changed -> {
                    setStack(changed);
                    root = load();
                });
                if (screen != null) open(screen);
            }).selected(true)).tooltip(Component.translatable("gui.bindcommand.tooltip"));
            left += bw + 4;
        }
        add(StyledButton.of(left, by, bw, 20, Component.translatable("gui.form.raw"), () -> open(new ComponentEditScreen(this, session, type, true))))
                .tooltip(Component.translatable("gui.form.raw.tooltip"));
        add(StyledButton.of(left + bw + 4, by, bw, 20, Component.translatable("gui.component.remove"), () -> {
            if (setComponent(type, null)) {
                root = load();
                rebuildWidgets();
            }
        })).tooltip(Component.translatable("gui.component.remove.tooltip"));
        add(StyledButton.of(left + (bw + 4) * 2, by, bw, 20, Component.translatable("gui.component.default"), () -> {
            setStack(ItemData.resetComponent(stack(), type));
            root = load();
            rebuildWidgets();
        })).tooltip(Component.translatable("gui.component.default.tooltip"));
        add(StyledButton.of(left + (bw + 4) * 3, by, bw, 20, Component.translatable("gui.component.reload"), () -> {
            root = load();
            error = null;
            rebuildWidgets();
        }));
        addFooter();
        layout();
    }

    private <W extends AbstractWidget> W place(W widget, int row, int x) {
        add(widget);
        placed.add(new Placed(widget, row, x));
        return widget;
    }

    private void addRowWidgets(int index, Row row, int left, int formW) {
        int x = left + row.depth() * INDENT;
        int right = left + formW;
        int labelW = labelW(row);
        boolean required = row.spec() != null && row.spec().required();
        switch (row.kind()) {
            case COMPOUND, LIST -> {
                boolean list = row.kind() == Kind.LIST;
                boolean typedList = list && row.spec() != null && (row.spec().sub() != null || row.spec().element() != null);
                Schema mapEntry = row.path().isEmpty() && !list ? ComponentSchemas.mapEntry(type) : null;
                if (list || row.schema() == null) {
                    place(StyledButton.of(right - 22, 0, 20, 18, Component.literal("+"), () -> {
                        Tag t = at(row.path());
                        if (typedList && t instanceof ListTag l) {
                            Field spec = row.spec();
                            Tag fresh = spec.sub() != null ? parse(entryDefault(spec.sub())) : parse(spec.element().defaultSnbt());
                            if (fresh != null) l.add(fresh);
                            structureChanged();
                        } else if (mapEntry != null && t instanceof CompoundTag c) {
                            int n = 1;
                            while (c.contains("marker_" + n)) n++;
                            Tag fresh = parse(entryDefault(mapEntry));
                            if (fresh != null) c.put("marker_" + n, fresh);
                            structureChanged();
                        } else if (list && t instanceof ListTag l && !l.isEmpty()) {
                            // A list grows with a copy of its last entry.
                            l.add(l.get(l.size() - 1).copy());
                            structureChanged();
                        } else {
                            addingAt = row.path().equals(addingAt) ? null : row.path();
                            newKey = "";
                            rebuildWidgets();
                        }
                    }), index, right - 22).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable(list ? "gui.form.addentry" : "gui.form.addfield")));
                }
                if (!required) deleteButtons(index, row, right - 44);
            }
            case ABSENT -> {
                Field spec = row.spec();
                place(StyledButton.of(x + labelW, 0, 60, 18, Component.translatable("gui.form.set"), () -> {
                    Tag fresh = parse(spec.defaultSnbt());
                    if (fresh == null) fresh = parse(spec.type() == ComponentSchemas.Type.LIST ? "[]" : "{}");
                    if (fresh != null) {
                        put(row.path(), fresh);
                        structureChanged();
                    }
                }), index, x + labelW).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.form.set.tooltip")));
            }
            case ADD -> {
                boolean list = at(row.path()) instanceof ListTag;
                int fx = x;
                if (!list) {
                    EditBox key = place(new EditBox(font, fx, 0, 110, 18, Component.translatable("gui.form.newkey")), index, fx);
                    key.setHint(Component.translatable("gui.form.newkey").withStyle(ChatFormatting.DARK_GRAY));
                    key.setValue(newKey);
                    key.setResponder(v -> newKey = v);
                    fx += 114;
                }
                place(new StyledCycle<>(fx, 0, 110, 18, Component.empty(), List.of(NewType.values()), newType,
                        t -> Component.literal(t.label), t -> newType = t), index, fx);
                fx += 114;
                place(StyledButton.of(fx, 0, 50, 18, Component.translatable("gui.form.add"), () -> {
                    Tag t = at(row.path());
                    if (t instanceof CompoundTag c) {
                        String k = newKey.trim();
                        if (k.isEmpty() || c.contains(k)) {
                            showError(k.isEmpty() ? "Type a name for the field" : "That field already exists");
                            return;
                        }
                        c.put(k, newType.create());
                    } else if (t instanceof ListTag l) {
                        l.add(newType.create());
                    }
                    addingAt = null;
                    structureChanged();
                }), index, fx);
            }
            case LEAF -> {
                int fieldX = x + labelW;
                int fieldW = right - 46 - fieldX;
                if (row.spec() != null) leafWithSpec(index, row, fieldX, fieldW);
                else genericLeaf(index, row, fieldX, fieldW);
                if (!required) deleteButtons(index, row, right - 44);
            }
        }
    }

    /** A field the schema describes: the control that suits its type. */
    private void leafWithSpec(int index, Row row, int fieldX, int fieldW) {
        Field spec = row.spec();
        Tag tag = at(row.path());
        switch (spec.type()) {
            case BOOL -> place(new StyledToggle(fieldX, 0, Math.min(120, fieldW), 18, Component.empty(),
                    tag instanceof NumericTag n && n.intValue() != 0, v -> {
                put(row.path(), ByteTag.valueOf(v));
                commit();
            }), index, fieldX);
            case ENUM -> {
                List<String> options = new ArrayList<>(spec.options());
                String value = tag instanceof StringTag s ? s.value() : "";
                String match = options.stream().filter(o -> o.equals(value) || o.equals("minecraft:" + value)).findFirst().orElse(null);
                if (match == null) {
                    options.add(0, value);
                    match = value;
                }
                boolean dispatch = row.parent() != null && row.parent().dispatched()
                        && row.path().get(row.path().size() - 1).equals(row.parent().dispatchKey());
                place(new StyledCycle<>(fieldX, 0, Math.min(220, fieldW), 18, Component.empty(), options, match,
                        o -> Component.literal(pretty(o)), o -> {
                    if (dispatch) {
                        // A new kind of entry: its own fields, with their defaults.
                        Tag fresh = parse(caseDefault(row.parent(), o));
                        if (fresh != null) put(row.path().subList(0, row.path().size() - 1), fresh);
                        structureChanged();
                    } else {
                        put(row.path(), StringTag.valueOf(o));
                        commit();
                    }
                }), index, fieldX);
            }
            case INT, SHORT, FLOAT, DOUBLE -> numberField(index, row, spec, tag, fieldX, fieldW);
            case ID, SET -> {
                boolean set = spec.type() == ComponentSchemas.Type.SET;
                EditBox box = place(new EditBox(font, fieldX, 0, fieldW - 24, 18, Component.literal(row.label())), index, fieldX);
                box.setMaxLength(32767);
                box.setValue(leafText(tag));
                box.setResponder(v -> {
                    Tag parsed = v.trim().startsWith("[") ? parse(v.trim()) : StringTag.valueOf(v.trim());
                    box.setTextColor(parsed != null ? 0xFFE0E0E0 : 0xFFFF5555);
                    if (parsed != null) {
                        put(row.path(), parsed);
                        commit();
                    }
                });
                place(StyledButton.of(fieldX + fieldW - 22, 0, 22, 18, Component.literal("…"), () -> open(new IdPickerScreen(this,
                        IdPickerScreen.source(spec.source()), box.getValue(), set, id -> {
                    put(row.path(), StringTag.valueOf(id));
                    commit();
                    rebuildWidgets();
                }))), index, fieldX + fieldW - 22).setTooltip(net.minecraft.client.gui.components.Tooltip.create(
                        Component.translatable(set ? "gui.form.pickset" : "gui.form.pick")));
            }
            default -> genericLeaf(index, row, fieldX, fieldW);
        }
    }

    /** A number: a typed field and, when the range is small enough, a slider beside it. */
    private void numberField(int index, Row row, Field spec, @Nullable Tag tag, int fieldX, int fieldW) {
        boolean whole = spec.type() == ComponentSchemas.Type.INT || spec.type() == ComponentSchemas.Type.SHORT;
        double value = tag instanceof NumericTag n ? n.doubleValue() : 0;
        boolean slider = spec.bounded() && spec.max() - spec.min() <= 2000 && fieldW > 120;
        int boxW = slider ? 56 : fieldW;
        EditBox box = place(new EditBox(font, fieldX, 0, boxW, 18, Component.literal(row.label())), index, fieldX);
        box.setMaxLength(40);
        box.setValue(leafText(tag));
        NumberSlider bar = slider ? place(new NumberSlider(fieldX + boxW + 4, 0, fieldW - boxW - 4, 18, null, spec.min(), spec.max(), value,
                whole ? 0 : 2, v -> {
            Tag t = numberTag(spec, v);
            put(row.path(), t);
            box.setValue(leafText(t));
            commit();
        }), index, fieldX + boxW + 4) : null;
        box.setResponder(v -> {
            Double n = parseNumber(v);
            boolean ok = n != null && (Double.isNaN(spec.min()) || n >= spec.min()) && (Double.isNaN(spec.max()) || n <= spec.max());
            box.setTextColor(ok ? 0xFFE0E0E0 : 0xFFFF5555);
            if (ok) {
                put(row.path(), numberTag(spec, n));
                if (bar != null && box.isFocused()) bar.setNumber(n);
                commit();
            }
        });
    }

    private static @Nullable Double parseNumber(String text) {
        try {
            String t = text.trim().replaceAll("[fFdDsSbBlL]$", "");
            return Double.parseDouble(t);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static Tag numberTag(Field spec, double v) {
        return switch (spec.type()) {
            case INT -> IntTag.valueOf((int) Math.round(v));
            case SHORT -> ShortTag.valueOf((short) Math.round(v));
            case DOUBLE -> DoubleTag.valueOf(v);
            default -> FloatTag.valueOf((float) v);
        };
    }

    private static String pretty(String option) {
        String s = option.startsWith("minecraft:") ? option.substring(10) : option;
        s = s.replace('_', ' ');
        return s.isEmpty() ? option : Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** A value the form knows nothing about: a switch for 0/1 bytes, else a typed text field. */
    private void genericLeaf(int index, Row row, int fieldX, int fieldW) {
        Tag tag = at(row.path());
        if (tag instanceof ByteTag b && (b.byteValue() == 0 || b.byteValue() == 1)) {
            place(new StyledToggle(fieldX, 0, Math.min(120, fieldW), 18, Component.empty(), b.byteValue() == 1, v -> {
                put(row.path(), ByteTag.valueOf(v));
                commit();
            }), index, fieldX);
            return;
        }
        boolean picker = tag instanceof StringTag && IdPickerScreen.guess(keyOf(row.path()), parentKeyOf(row.path())) != null;
        int boxW = picker ? fieldW - 24 : fieldW;
        EditBox box = place(new EditBox(font, fieldX, 0, boxW, 18, Component.literal(row.label())), index, fieldX);
        box.setMaxLength(32767);
        box.setValue(leafText(tag));
        box.setResponder(v -> {
            Tag parsed = parseLeaf(at(row.path()), v);
            box.setTextColor(parsed != null ? 0xFFE0E0E0 : 0xFFFF5555);
            if (parsed != null) {
                put(row.path(), parsed);
                commit();
            }
        });
        if (picker) {
            place(StyledButton.of(fieldX + boxW + 2, 0, 22, 18, Component.literal("…"), () -> open(new IdPickerScreen(this,
                    IdPickerScreen.guess(keyOf(row.path()), parentKeyOf(row.path())), box.getValue(), id -> {
                put(row.path(), StringTag.valueOf(id));
                commit();
                rebuildWidgets();
            }))), index, fieldX + boxW + 2).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.form.pick")));
        }
    }

    /** Duplicate (list entries) and delete buttons at the end of a row. */
    private void deleteButtons(int index, Row row, int x) {
        if (row.path().isEmpty()) return;
        Object last = row.path().get(row.path().size() - 1);
        if (last instanceof Integer i) {
            place(StyledButton.of(x, 0, 20, 18, Component.literal("⧉"), () -> {
                if (at(row.path().subList(0, row.path().size() - 1)) instanceof ListTag l && i < l.size()) {
                    l.add(i + 1, l.get(i).copy());
                    structureChanged();
                }
            }), index, x).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.form.duplicate")));
        }
        place(StyledButton.of(x + 22, 0, 20, 18, Component.literal("✕"), () -> {
            delete(row.path());
            structureChanged();
        }), index, x + 22).setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("gui.form.delete")));
    }

    private static @Nullable String keyOf(List<Object> path) {
        for (int i = path.size() - 1; i >= 0; i--) if (path.get(i) instanceof String s) return s;
        return null;
    }

    private static @Nullable String parentKeyOf(List<Object> path) {
        boolean skipped = false;
        for (int i = path.size() - 1; i >= 0; i--) {
            if (path.get(i) instanceof String s) {
                if (skipped) return s;
                skipped = true;
            }
        }
        return null;
    }

    private static String leafText(@Nullable Tag tag) {
        if (tag instanceof StringTag s) return s.value();
        if (tag instanceof NumericTag n) {
            if (tag instanceof FloatTag || tag instanceof DoubleTag) {
                double v = n.doubleValue();
                return v == Math.rint(v) && Math.abs(v) < 1e9 ? Long.toString((long) v) + ".0" : Double.toString((float) v == v ? (float) v : v);
            }
            return Long.toString(n.longValue());
        }
        return tag == null ? "" : tag.toString();
    }

    /** The typed text as a tag of the same type as before, or null when it does not parse. */
    private static @Nullable Tag parseLeaf(@Nullable Tag old, String text) {
        try {
            String t = text.trim();
            if (old instanceof StringTag) return StringTag.valueOf(text);
            if (old instanceof ByteTag) return ByteTag.valueOf((byte) Integer.parseInt(t));
            if (old instanceof ShortTag) return ShortTag.valueOf((short) Integer.parseInt(t));
            if (old instanceof IntTag) return IntTag.valueOf(Integer.parseInt(t));
            if (old instanceof LongTag) return LongTag.valueOf(Long.parseLong(t));
            if (old instanceof FloatTag) return FloatTag.valueOf(Float.parseFloat(t));
            if (old instanceof DoubleTag) return DoubleTag.valueOf(Double.parseDouble(t));
            // Arrays and anything else: typed as SNBT.
            return ItemData.parseSnbt(t).result().orElse(null);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    /** Moves every row's widgets to the scroll position; rows outside the form are hidden. */
    private void layout() {
        int contentH = rows.size() * ROW;
        scroll = Maths.clamp(scroll, 0, Math.max(0, contentH - (bottom - top)));
        for (Placed p : placed) {
            int y = top + p.row() * ROW - scroll + 2;
            p.widget().setX(p.x());
            p.widget().setY(y);
            McCompat.setVisible(p.widget(), y >= top && y + 18 <= bottom);
        }
    }

    @Override
    protected void extractContentBehind(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        layout();
        StyleManager.get().panel(g, left() - 4, top - 2, formW() + 8, bottom - top + 4);
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        var style = StyleManager.get();
        int formW = formW();
        int left = left();
        String help = null;
        for (int i = 0; i < rows.size(); i++) {
            Row row = rows.get(i);
            int y = top + i * ROW - scroll + 2;
            if (y < top || y + 18 > bottom) continue;
            int x = left + row.depth() * INDENT;
            int labelW = labelW(row);
            boolean overLabel = GuiUtil.inside(mouseX, mouseY, x, y, labelW, 18);
            if (overLabel && row.spec() != null && !row.spec().help().isEmpty()) help = row.spec().help();
            switch (row.kind()) {
                case COMPOUND -> {
                    int size = ((CompoundTag) at(row.path())).size();
                    g.text(font, Component.literal(row.label() + (row.schema() != null ? "" : "  {" + size + "}")).withStyle(ChatFormatting.AQUA), x, y + 5, 0xFFFFFFFF);
                }
                case LIST -> g.text(font, Component.literal(row.label() + "  [" + ((ListTag) at(row.path())).size() + "]").withStyle(ChatFormatting.GOLD), x, y + 5, 0xFFFFFFFF);
                case LEAF -> {
                    Tag tag = at(row.path());
                    g.text(font, GuiUtil.ellipsize(font, row.label(), labelW - 4), x, y + 5, style.textColor());
                    String hint = hint(row, tag);
                    if (!hint.isEmpty()) g.text(font, hint, left + formW - 46 - font.width(hint) - 4, y + 5, 0xFF707070);
                }
                case ABSENT -> {
                    g.text(font, GuiUtil.ellipsize(font, row.label(), labelW - 4), x, y + 5, 0xFF808080);
                    g.text(font, Component.translatable("gui.form.notset"), x + labelW + 66, y + 5, 0xFF606060);
                }
                case ADD -> {
                }
            }
        }
        if (rows.size() * ROW > bottom - top) {
            int trackH = bottom - top, contentH = rows.size() * ROW;
            int barH = Math.max(10, trackH * trackH / contentH);
            int barY = top + (trackH - barH) * scroll / Math.max(1, contentH - trackH);
            g.fill(left + formW + 2, barY, left + formW + 4, barY + barH, style.accentColor());
        }
        Component state = error == null
                ? Component.translatable("gui.form.valid").withStyle(ChatFormatting.GREEN)
                : Component.literal(GuiUtil.ellipsize(font, error, width - 70)).withStyle(ChatFormatting.RED);
        g.text(font, state, 50, 26, 0xFFFFFFFF);
        Component about = entry != null && !entry.description().isEmpty()
                ? Component.literal(entry.description())
                : Component.translatable("gui.form.help");
        g.text(font, GuiUtil.ellipsize(font, about, width - 60), 50, 38, style.mutedColor());
        if (help != null) g.setTooltipForNextFrame(font, Component.literal(help), mouseX, mouseY);
    }

    /** The grey note at the end of a value row: its range, or its type. */
    private String hint(Row row, @Nullable Tag tag) {
        Field spec = row.spec();
        if (spec != null) {
            if (spec.bounded() && spec.max() - spec.min() > 2000) return fmt(spec.min()) + "–" + fmt(spec.max());
            if (!spec.bounded() && !Double.isNaN(spec.min())) return "≥ " + fmt(spec.min());
            return "";
        }
        if (tag != null && !(tag instanceof StringTag) && !(tag instanceof ByteTag b && b.byteValue() <= 1 && b.byteValue() >= 0)) return typeName(tag);
        return "";
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? Long.toString((long) v) : String.format(Locale.ROOT, "%.2f", v);
    }

    private static String typeName(Tag tag) {
        if (tag instanceof IntTag) return "int";
        if (tag instanceof LongTag) return "long";
        if (tag instanceof ShortTag) return "short";
        if (tag instanceof ByteTag) return "byte";
        if (tag instanceof FloatTag) return "float";
        if (tag instanceof DoubleTag) return "double";
        if (tag instanceof CollectionTag) return "array";
        return "";
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (mouseY >= top && mouseY < bottom) {
            // A slider under the mouse keeps the wheel for scrolling the form.
            scroll -= (int) (scrollY * ROW);
            layout();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }
}
