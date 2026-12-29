package infinityitemeditor.core;

import infinityitemeditor.compat.McCompat;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CollectionTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.IntArrayTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Consumable;
import net.minecraft.world.item.component.CustomModelData;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.component.Fireworks;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.component.WritableBookContent;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.item.consume_effects.ConsumeEffect;
import net.minecraft.world.item.consume_effects.TeleportRandomlyConsumeEffect;
import net.minecraft.world.item.equipment.Equippable;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Checks an item against the anti-crash rules that servers such as TotalFreedom (TotalFreedomMod's
 * ItemValidator) use to delete "cursed" items. The checks follow its ItemScanner, RawNbtInspector and
 * EntityDataRules, so an item that passes here should survive being dropped or moved there.
 */
public final class ServerSafety {
    private static final int MAX_CONTAINER_DEPTH = 2;
    private static final int MAX_NESTED_CONTAINER_ITEMS = 64;
    private static final int MAX_NAME = 64;
    private static final int MAX_LORE_LINES = 24;
    private static final int MAX_LORE_LINE = 256;
    private static final int MAX_BOOK_PAGES = 100;
    private static final int MAX_BOOK_PAGE = 1024;
    private static final long MAX_AGGREGATE_TEXT = 262_144L;
    private static final int MAX_POTION_EFFECTS = 24;
    private static final double MAX_SCALE = 4.0;
    private static final double MAX_WAYPOINT_RANGE = 16_384.0;
    private static final int MAX_ATTRIBUTE_MODIFIERS = 64;
    private static final int MAX_FIREWORK_EXPLOSIONS = 64;
    private static final int MAX_FIREWORK_COLORS = 256;
    private static final int MAX_BANNER_PATTERNS = 256;
    private static final int MAX_CUSTOM_MODEL_DATA = 256;
    private static final int MAX_PREDICATE_ENTRIES = 256;
    private static final int MAX_AGGREGATE_PREDICATE_ENTRIES = 2048;
    private static final int MAX_NBT_NODES = 8192;
    private static final int MAX_NBT_DEPTH = 16;
    private static final float MAX_INSTRUMENT_RANGE = 1024f;

    private static final Set<String> LEGACY_ROOT_KEYS = Set.of(
            "display", "Enchantments", "StoredEnchantments", "SkullOwner", "AttributeModifiers",
            "CanDestroy", "CanPlaceOn", "BlockEntityTag", "EntityTag", "pages", "filtered_pages",
            "filtered_title", "title", "author", "generation", "resolved", "Fireworks", "Explosion",
            "Potion", "CustomPotionColor", "CustomPotionEffects", "effects", "Trim", "Items",
            "ChargedProjectiles", "Charged", "Decorations", "LodestonePos", "LodestoneDimension",
            "LodestoneTracked", "Recipes", "HideFlags", "Damage", "Unbreakable", "CustomModelData",
            "RepairCost", "BucketVariantTag", "map", "map_scale_direction", "map_to_lock",
            "instrument", "DebugProperty");
    private static final Set<String> INT_ARRAY_FIELDS = Set.of("Owner", "UUID", "LoveCause", "TargetUUID", "beam_target");
    private static final Set<String> NUMERIC_FIELDS = Set.of("acceleration_power", "Glowing", "HasVisualFire",
            "Invulnerable", "NoGravity", "Silent", "Fire", "Air", "PortalCooldown", "width", "height", "response");
    private static final Set<String> PROJECTILES = Set.of("minecraft:ender_pearl", "minecraft:snowball", "minecraft:egg",
            "minecraft:experience_bottle", "minecraft:potion", "minecraft:firework_rocket", "minecraft:arrow",
            "minecraft:spectral_arrow", "minecraft:trident", "minecraft:ice_ball");
    /** Enchantments that throw you (or others) around: above this level they can break the server's speed limit. */
    private static final Set<String> FLING_ENCHANTMENTS = Set.of("minecraft:knockback", "minecraft:punch",
            "minecraft:wind_burst", "minecraft:riptide", "minecraft:lunge");
    private static final int MAX_FLING_LEVEL = 5;
    private static final String[] INNER_ITEM_LISTS = {"minecraft:container", "minecraft:bundle_contents",
            "minecraft:charged_projectiles", "minecraft:use_remainder"};

    /**
     * The safe ceiling of a speed or knockback attribute modifier, or -1 when the attribute has none.
     * movement_speed is 0.1 by default, flying_speed 0.05: past these the player outruns 100 blocks/s.
     */
    private static double speedCap(String id, String operation) {
        boolean add = operation.equals("add_value");
        return switch (id) {
            case "minecraft:movement_speed" -> add ? 0.3 : 3;
            case "minecraft:flying_speed" -> add ? 0.1 : 3;
            case "minecraft:attack_knockback" -> 5;
            default -> -1;
        };
    }

    private ServerSafety() {
    }

    /** Everything about the item that such a server would delete it for; empty when it is safe. */
    public static List<Component> problems(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        try {
            check(stack, 0, new long[2], out);
        } catch (RuntimeException e) {
            out.add(Component.translatable("gui.serversafe.error", String.valueOf(e.getMessage())));
        }
        return out;
    }

    /** Notes that do not delete the item but change it (the server strips them). */
    public static List<Component> notes(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        CompoundTag entity = componentsTag(stack).getCompoundOrEmpty("minecraft:entity_data");
        if (entity.contains("Owner") || entity.contains("owner")) {
            out.add(Component.translatable("gui.serversafe.owner"));
        }
        // Speed and knockback: past ~100 blocks a second TotalFreedom bans for "moving too quickly".
        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
                String id = ItemData.holderId(entry.attribute());
                double amount = entry.modifier().amount();
                double cap = speedCap(id, entry.modifier().operation().getSerializedName());
                boolean fast = cap >= 0 && amount > cap;
                if (fast) out.add(Component.translatable("gui.serversafe.speed", id, trim(amount)));
            }
        }
        var enchantments = stack.get(DataComponents.ENCHANTMENTS);
        if (enchantments != null) {
            for (var e : enchantments.entrySet()) {
                String id = ItemData.holderId(e.getKey());
                if (FLING_ENCHANTMENTS.contains(id) && e.getIntValue() > MAX_FLING_LEVEL) {
                    out.add(Component.translatable("gui.serversafe.speed", id, e.getIntValue()));
                }
            }
        }
        return out;
    }

    private static void problem(List<Component> out, int depth, String key, Object... args) {
        Component line = Component.translatable("gui.serversafe." + key, args);
        out.add(depth == 0 ? line : Component.translatable("gui.serversafe.inside", depth, line));
    }

    /** agg[0]: text characters so far, agg[1]: block predicate entries so far, both over the nested items. */
    private static void check(ItemStack stack, int depth, long[] agg, List<Component> out) {
        if (stack.isEmpty()) return;
        if (depth > MAX_CONTAINER_DEPTH) {
            problem(out, depth, "depth", MAX_CONTAINER_DEPTH);
            return;
        }
        // A damageable item that stacks.
        if (stack.getPrototype().getOrDefault(DataComponents.MAX_DAMAGE, 0) > 0
                && stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1) > 1) {
            problem(out, depth, "stack", stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1));
        }

        var potion = stack.get(DataComponents.POTION_CONTENTS);
        if (potion != null && potion.customEffects().size() > MAX_POTION_EFFECTS) {
            problem(out, depth, "potion", potion.customEffects().size(), MAX_POTION_EFFECTS);
        }
        var stew = stack.get(DataComponents.SUSPICIOUS_STEW_EFFECTS);
        if (stew != null && stew.effects().size() > MAX_POTION_EFFECTS) {
            problem(out, depth, "potion", stew.effects().size(), MAX_POTION_EFFECTS);
        }

        Consumable consumable = stack.get(DataComponents.CONSUMABLE);
        if (consumable != null) {
            int teleports = 0;
            for (ConsumeEffect effect : consumable.onConsumeEffects()) {
                if (effect instanceof TeleportRandomlyConsumeEffect tp) {
                    teleports++;
                    float d = tp.diameter();
                    if (!Float.isFinite(d) || d <= 0 || d > 64) problem(out, depth, "teleport.diameter", d);
                }
            }
            if (teleports > 1) problem(out, depth, "teleport.count", teleports);
        }

        Fireworks fireworks = stack.get(DataComponents.FIREWORKS);
        if (fireworks != null) {
            if (fireworks.explosions().size() > MAX_FIREWORK_EXPLOSIONS) {
                problem(out, depth, "firework.explosions", fireworks.explosions().size(), MAX_FIREWORK_EXPLOSIONS);
            }
            for (FireworkExplosion e : fireworks.explosions()) checkExplosion(e, depth, out);
        }
        FireworkExplosion star = stack.get(DataComponents.FIREWORK_EXPLOSION);
        if (star != null) checkExplosion(star, depth, out);

        var banner = stack.get(DataComponents.BANNER_PATTERNS);
        if (banner != null && banner.layers().size() > MAX_BANNER_PATTERNS) {
            problem(out, depth, "banner", banner.layers().size(), MAX_BANNER_PATTERNS);
        }

        // Equip sound: only the item's own default sound is allowed, and only on an item that is wearable by default.
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null) {
            Equippable proto = stack.getPrototype().get(DataComponents.EQUIPPABLE);
            if (proto == null) {
                problem(out, depth, "equip.notwearable");
            } else if (!sameSound(McCompat.equipSound(equippable), McCompat.equipSound(proto))) {
                problem(out, depth, "equip.sound", soundId(McCompat.equipSound(proto)));
            }
            if (equippable.allowedEntities().isPresent() && equippable.allowedEntities().get().size() > 256) {
                problem(out, depth, "equip.entities", equippable.allowedEntities().get().size());
            }
        }

        CustomModelData cmd = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (cmd != null) {
            int widest = Math.max(Math.max(cmd.colors().size(), cmd.floats().size()), Math.max(cmd.flags().size(), cmd.strings().size()));
            if (widest > MAX_CUSTOM_MODEL_DATA || cmd.strings().stream().anyMatch(s -> s != null && s.length() > 256)) {
                problem(out, depth, "cmd", MAX_CUSTOM_MODEL_DATA);
            }
        }

        // Names, lore, books.
        Component name = stack.get(DataComponents.CUSTOM_NAME);
        if (name != null) checkText(name, MAX_NAME, "name", depth, agg, out);
        Component itemName = stack.get(DataComponents.ITEM_NAME);
        if (itemName != null) checkText(itemName, MAX_NAME, "itemname", depth, agg, out);
        ItemLore lore = stack.get(DataComponents.LORE);
        if (lore != null) {
            if (lore.lines().size() > MAX_LORE_LINES) problem(out, depth, "lore.lines", lore.lines().size(), MAX_LORE_LINES);
            for (Component line : lore.lines()) checkText(line, MAX_LORE_LINE, "lore.line", depth, agg, out);
        }
        WrittenBookContent written = stack.get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (written != null) {
            if (written.pages().size() > MAX_BOOK_PAGES) problem(out, depth, "book.pages", written.pages().size(), MAX_BOOK_PAGES);
            for (Filterable<Component> page : written.pages()) {
                checkText(page.raw(), MAX_BOOK_PAGE, "book.page", depth, agg, out);
                page.filtered().ifPresent(f -> checkText(f, MAX_BOOK_PAGE, "book.page", depth, agg, out));
            }
        }
        WritableBookContent writable = stack.get(DataComponents.WRITABLE_BOOK_CONTENT);
        if (writable != null) {
            if (writable.pages().size() > MAX_BOOK_PAGES) problem(out, depth, "book.pages", writable.pages().size(), MAX_BOOK_PAGES);
            for (Filterable<String> page : writable.pages()) {
                String raw = page.raw();
                if (raw == null) continue;
                if (raw.contains("click_event") || raw.contains("hover_event")) problem(out, depth, "book.events");
                if (raw.length() > MAX_BOOK_PAGE) problem(out, depth, "book.page.length", raw.length(), MAX_BOOK_PAGE);
                agg[0] += raw.length();
            }
        }

        ItemAttributeModifiers modifiers = stack.get(DataComponents.ATTRIBUTE_MODIFIERS);
        if (modifiers != null) {
            if (modifiers.modifiers().size() > MAX_ATTRIBUTE_MODIFIERS) {
                problem(out, depth, "attr.count", modifiers.modifiers().size(), MAX_ATTRIBUTE_MODIFIERS);
            }
            for (ItemAttributeModifiers.Entry entry : modifiers.modifiers()) {
                double amount = entry.modifier().amount();
                String id = ItemData.holderId(entry.attribute());
                if (!Double.isFinite(amount)) {
                    problem(out, depth, "attr.nan", id);
                    continue;
                }
                double cap = id.equals("minecraft:scale") ? MAX_SCALE
                        : id.equals("minecraft:waypoint_transmit_range") || id.equals("minecraft:waypoint_receive_range") ? MAX_WAYPOINT_RANGE : -1;
                if (cap >= 0 && Math.abs(amount) > cap) problem(out, depth, "attr.cap", id, trim(amount), trim(cap));
            }
        }

        // Raw component NBT: damage type, instrument range, block predicates, text events, custom/entity data.
        CompoundTag components = componentsTag(stack);
        String damageType = components.getStringOr("minecraft:damage_type", "");
        if (damageType.endsWith("generic_kill") || damageType.endsWith("out_of_world")) problem(out, depth, "damagetype", damageType);
        if (components.get("minecraft:instrument") instanceof CompoundTag instrument) {
            float range = instrument.getFloatOr("range", 0f);
            if (!(range <= MAX_INSTRUMENT_RANGE)) problem(out, depth, "instrument", trim(range), trim(MAX_INSTRUMENT_RANGE));
        }
        long predicates = countBlocks(components.get("minecraft:can_break")) + countBlocks(components.get("minecraft:can_place_on"))
                + countBlocks(components.get("minecraft:tool"));
        agg[1] += predicates;
        if (predicates > MAX_PREDICATE_ENTRIES || agg[1] > MAX_AGGREGATE_PREDICATE_ENTRIES) {
            problem(out, depth, "predicates", agg[1], MAX_PREDICATE_ENTRIES);
        }
        for (String key : components.keySet()) {
            if (hasUnsafeEvent(components.get(key), 0)) {
                problem(out, depth, "events.component", key);
            }
        }

        if (components.get("minecraft:custom_data") instanceof CompoundTag custom) {
            for (String key : custom.keySet()) {
                if (LEGACY_ROOT_KEYS.contains(key) || key.startsWith("VV|") || key.startsWith("VB|")) {
                    problem(out, depth, "customdata.legacy", key);
                }
            }
            checkBudget(custom, "minecraft:custom_data", depth, out);
        }
        if (components.get("minecraft:block_entity_data") instanceof CompoundTag block) {
            // TotalFreedom can't read it on its Paper version and deletes every item that has it.
            problem(out, depth, "blockentity");
            checkBudget(block, "minecraft:block_entity_data", depth, out);
        }
        for (String key : new String[]{"minecraft:entity_data", "minecraft:bucket_entity_data"}) {
            if (components.get(key) instanceof CompoundTag entity) {
                checkBudget(entity, key, depth, out);
                checkEntity(entity, stack, key, depth, out);
            }
        }

        if (agg[0] > MAX_AGGREGATE_TEXT) problem(out, depth, "text.total", agg[0], MAX_AGGREGATE_TEXT);

        // Items inside: shulker boxes and chests, bundles, loaded crossbows, use remainders.
        List<Tag> inner = new ArrayList<>();
        ListTag container = components.getListOrEmpty("minecraft:container");
        for (int i = 0; i < container.size(); i++) inner.add(container.getCompoundOrEmpty(i).get("item"));
        ListTag bundle = components.getListOrEmpty("minecraft:bundle_contents");
        for (int i = 0; i < bundle.size(); i++) inner.add(bundle.get(i));
        ListTag charged = components.getListOrEmpty("minecraft:charged_projectiles");
        for (int i = 0; i < charged.size(); i++) inner.add(charged.get(i));
        Tag remainder = components.get("minecraft:use_remainder");
        if (remainder != null) inner.add(remainder);

        if (depth > 0 && !container.isEmpty()) {
            long count = 0;
            for (int i = 0; i < container.size(); i++) {
                count += container.getCompoundOrEmpty(i).getCompoundOrEmpty("item").getIntOr("count", 1);
            }
            if (count > MAX_NESTED_CONTAINER_ITEMS) problem(out, depth, "nested.count", count, MAX_NESTED_CONTAINER_ITEMS);
        }
        // Every item inside, so the list shows everything that is wrong at once.
        for (Tag tag : inner) {
            if (tag == null) continue;
            ItemStack.CODEC.parse(ItemData.ops(), tag).result().ifPresent(item -> check(item, depth + 1, agg, out));
        }
    }

    private static void checkExplosion(FireworkExplosion e, int depth, List<Component> out) {
        int colors = Math.max(e.colors().size(), e.fadeColors().size());
        if (colors > MAX_FIREWORK_COLORS) problem(out, depth, "firework.colors", colors, MAX_FIREWORK_COLORS);
    }

    private static boolean sameSound(@Nullable Holder<?> a, @Nullable Holder<?> b) {
        if (a == b) return true;
        if (a == null || b == null) return false;
        return a.value().equals(b.value()) || soundId(a).equals(soundId(b));
    }

    private static String soundId(@Nullable Holder<?> sound) {
        if (sound == null) return "none";
        String id = ItemData.holderId(sound);
        if (!id.equals("?")) return id;
        return sound.value() instanceof net.minecraft.sounds.SoundEvent e ? e.location().toString() : "?";
    }

    private static String trim(double v) {
        if (!Double.isFinite(v) || Math.abs(v) >= 1e15) return Double.toString(v);
        return java.math.BigDecimal.valueOf(v).stripTrailingZeros().toPlainString();
    }

    private static CompoundTag componentsTag(ItemStack stack) {
        return ItemData.toTag(stack).getCompoundOrEmpty("components");
    }

    // ---------------------------------------------------------------- text

    private static void checkText(Component text, int maxLength, String what, int depth, long[] agg, List<Component> out) {
        String reason = unsafeText(text, new int[1]);
        if (reason != null) {
            problem(out, depth, "text." + reason, Component.translatable("gui.serversafe.what." + what));
            return;
        }
        int length = text.getString().length();
        if (length > maxLength) {
            problem(out, depth, "text.length", Component.translatable("gui.serversafe.what." + what), length, maxLength);
        }
        agg[0] += length;
    }

    /** Why the text would be called unsafe (click, hover, translate), or null. */
    private static String unsafeText(Component c, int[] nodes) {
        if (++nodes[0] > 4096) return "big";
        if (c.getContents() instanceof TranslatableContents tc) {
            if (tc.getArgs().length > 0 || tc.getKey().replace("%%", "").indexOf('%') >= 0) return "translate";
        }
        if (c.getStyle().getClickEvent() != null) return "click";
        HoverEvent hover = c.getStyle().getHoverEvent();
        if (hover != null) {
            if (!(hover instanceof HoverEvent.ShowText showText)) return "hover";
            String r = unsafeText(showText.value(), nodes);
            if (r != null) return r;
        }
        for (Component sibling : c.getSiblings()) {
            String r = unsafeText(sibling, nodes);
            if (r != null) return r;
        }
        return null;
    }

    /** A click_event anywhere, or a hover_event that is not show_text, in raw NBT. */
    private static boolean hasUnsafeEvent(Tag tag, int depth) {
        if (tag == null || depth > 64) return false;
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.keySet()) {
                Tag child = compound.get(key);
                if (key.equals("click_event")) return true;
                if (key.equals("hover_event")) {
                    if (!(child instanceof CompoundTag hover)) return true;
                    String action = hover.getStringOr("action", "").toLowerCase(Locale.ROOT);
                    if (!action.equals("show_text") && !action.equals("minecraft:show_text")) return true;
                }
                if (hasUnsafeEvent(child, depth + 1)) return true;
            }
        } else if (tag instanceof ListTag list) {
            for (Tag child : list) {
                if (hasUnsafeEvent(child, depth + 1)) return true;
            }
        }
        return false;
    }

    // ---------------------------------------------------------------- raw NBT

    private static long countBlocks(Tag tag) {
        if (tag == null) return 0;
        long n = 0;
        if (tag instanceof CompoundTag compound) {
            for (String key : compound.keySet()) {
                Tag child = compound.get(key);
                if (key.equals("blocks")) {
                    n += child instanceof ListTag l ? Math.max(1, l.size()) : 1;
                } else {
                    n += countBlocks(child);
                }
            }
        } else if (tag instanceof ListTag list) {
            for (Tag child : list) n += countBlocks(child);
        }
        return n;
    }

    private static void checkBudget(CompoundTag tag, String key, int depth, List<Component> out) {
        int[] nodes = new int[1];
        if (!walk(tag, 0, nodes)) problem(out, depth, "nbt.size", key, MAX_NBT_NODES, MAX_NBT_DEPTH);
    }

    private static boolean walk(Tag tag, int depth, int[] nodes) {
        if (depth > MAX_NBT_DEPTH) return false;
        if (++nodes[0] > MAX_NBT_NODES) return false;
        if (tag instanceof CompoundTag compound) {
            nodes[0] += compound.size();
            for (String key : compound.keySet()) {
                if (!walk(compound.get(key), depth + 1, nodes)) return false;
            }
        } else if (tag instanceof ListTag list) {
            nodes[0] += list.size();
            for (Tag child : list) {
                if (!walk(child, depth + 1, nodes)) return false;
            }
        } else if (tag instanceof CollectionTag array) {
            nodes[0] += array.size();
        } else if (tag instanceof StringTag string) {
            nodes[0] += string.value().length();
        }
        return nodes[0] <= MAX_NBT_NODES;
    }

    private static void checkEntity(CompoundTag entity, ItemStack stack, String key, int depth, List<Component> out) {
        String id = entity.getStringOr("id", "");
        if (PROJECTILES.contains(id)) problem(out, depth, "entity.projectile", id);
        String item = ItemData.itemId(stack.getItem());
        if (item.startsWith("minecraft:") && item.endsWith("_spawn_egg") && !id.isEmpty()) {
            String expected = item.substring(0, item.length() - "_spawn_egg".length());
            if (!expected.equals(id) && hasEgg(id)) problem(out, depth, "entity.egg", id, expected);
        }
        String bad = badEntityField(entity, 0);
        if (bad != null) problem(out, depth, "entity.field", bad);
    }

    /** Entities with no spawn egg of their own have to ride on another mob's egg, so that is allowed. */
    private static boolean hasEgg(String id) {
        return ItemData.entityTypeById(id).map(t -> net.minecraft.world.item.SpawnEggItem.byId(t).isPresent()).orElse(true);
    }

    /** A UUID-like field saved as a list of strings, or a flag saved as text, anywhere in the entity. */
    private static String badEntityField(CompoundTag tag, int depth) {
        if (depth > MAX_NBT_DEPTH) return null;
        for (String field : INT_ARRAY_FIELDS) {
            if (tag.get(field) instanceof ListTag list && list.size() >= 4
                    && list.get(0) instanceof StringTag s && s.value().equals("I")) {
                return field;
            }
        }
        for (String field : NUMERIC_FIELDS) {
            Tag value = tag.get(field);
            if (value != null && !(value instanceof NumericTag)) return field;
        }
        for (String key : tag.keySet()) {
            if (tag.get(key) instanceof CompoundTag child) {
                String r = badEntityField(child, depth + 1);
                if (r != null) return r;
            }
        }
        return null;
    }

    // ---------------------------------------------------------------- make safe

    /**
     * A copy of the item with everything these servers object to brought into their limits: lists
     * cut to the allowed length, numbers clamped, unsafe text events and legacy keys removed. Only
     * what cannot be shrunk sensibly (a data blob over the NBT budget) is left for you to fix.
     */
    public static ItemStack makeSafe(ItemStack stack) {
        try {
            return fixItem(stack.copy(), 0);
        } catch (RuntimeException e) {
            return stack;
        }
    }

    private static ItemStack fixItem(ItemStack stack, int depth) {
        if (stack.isEmpty()) return stack;
        CompoundTag root = ItemData.toTag(stack);
        CompoundTag c = root.getCompoundOrEmpty("components");

        // A damageable item that stacks: back to one per stack.
        if (stack.getPrototype().getOrDefault(DataComponents.MAX_DAMAGE, 0) > 0 && stack.getOrDefault(DataComponents.MAX_STACK_SIZE, 1) > 1) {
            c.remove("minecraft:max_stack_size");
            if (root.getIntOr("count", 1) > 1) root.putInt("count", 1);
        }

        if (c.get("minecraft:potion_contents") instanceof CompoundTag potion) truncate(potion, "custom_effects", MAX_POTION_EFFECTS);
        if (c.get("minecraft:suspicious_stew_effects") instanceof ListTag stew) truncate(stew, MAX_POTION_EFFECTS);

        // One random teleport at most, with a sane diameter.
        if (c.get("minecraft:consumable") instanceof CompoundTag consumable && consumable.get("on_consume_effects") instanceof ListTag effects) {
            boolean seen = false;
            for (int i = 0; i < effects.size(); i++) {
                if (!(effects.get(i) instanceof CompoundTag e) || !e.getStringOr("type", "").endsWith("teleport_randomly")) continue;
                if (seen) {
                    effects.remove(i--);
                    continue;
                }
                seen = true;
                float d = e.getFloatOr("diameter", 16f);
                if (!Float.isFinite(d) || d <= 0 || d > 64) e.putFloat("diameter", Float.isFinite(d) && d > 64 ? 64f : 16f);
            }
        }

        if (c.get("minecraft:fireworks") instanceof CompoundTag fireworks && fireworks.get("explosions") instanceof ListTag explosions) {
            truncate(explosions, MAX_FIREWORK_EXPLOSIONS);
            for (Tag e : explosions) if (e instanceof CompoundTag explosion) fixExplosion(explosion);
        }
        if (c.get("minecraft:firework_explosion") instanceof CompoundTag explosion) fixExplosion(explosion);
        if (c.get("minecraft:banner_patterns") instanceof ListTag banner) truncate(banner, MAX_BANNER_PATTERNS);

        // Equippable: only on items wearable by default, with their own equip sound.
        if (c.contains("minecraft:equippable")) {
            Equippable proto = stack.getPrototype().get(DataComponents.EQUIPPABLE);
            if (proto == null) {
                c.remove("minecraft:equippable");
            } else if (c.get("minecraft:equippable") instanceof CompoundTag equippable) {
                Tag protoTag = ItemData.encodeComponent(DataComponents.EQUIPPABLE, proto).result().orElse(null);
                Tag sound = protoTag instanceof CompoundTag p ? p.get("equip_sound") : null;
                if (sound == null) equippable.remove("equip_sound");
                else equippable.put("equip_sound", sound.copy());
                if (equippable.get("allowed_entities") instanceof ListTag allowed && allowed.size() > 256) equippable.remove("allowed_entities");
            }
        }

        if (c.get("minecraft:custom_model_data") instanceof CompoundTag cmd) {
            for (String key : new String[]{"floats", "flags", "strings", "colors"}) truncate(cmd, key, MAX_CUSTOM_MODEL_DATA);
            if (cmd.get("strings") instanceof ListTag strings) {
                for (int i = 0; i < strings.size(); i++) {
                    if (strings.get(i) instanceof StringTag s && s.value().length() > 256) strings.set(i, StringTag.valueOf(s.value().substring(0, 256)));
                }
            }
        }

        // Text: names, lore, books.
        fixTextKey(c, "minecraft:custom_name", MAX_NAME);
        fixTextKey(c, "minecraft:item_name", MAX_NAME);
        if (c.get("minecraft:lore") instanceof ListTag lore) {
            truncate(lore, MAX_LORE_LINES);
            for (int i = 0; i < lore.size(); i++) lore.set(i, fixText(lore.get(i), MAX_LORE_LINE));
        }
        if (c.get("minecraft:written_book_content") instanceof CompoundTag book && book.get("pages") instanceof ListTag pages) {
            truncate(pages, MAX_BOOK_PAGES);
            for (int i = 0; i < pages.size(); i++) {
                if (pages.get(i) instanceof CompoundTag page && page.contains("raw")) {
                    page.put("raw", fixText(page.get("raw"), MAX_BOOK_PAGE));
                    if (page.contains("filtered")) page.put("filtered", fixText(page.get("filtered"), MAX_BOOK_PAGE));
                } else {
                    pages.set(i, fixText(pages.get(i), MAX_BOOK_PAGE));
                }
            }
        }
        if (c.get("minecraft:writable_book_content") instanceof CompoundTag book && book.get("pages") instanceof ListTag pages) {
            truncate(pages, MAX_BOOK_PAGES);
            for (int i = 0; i < pages.size(); i++) {
                Tag page = pages.get(i);
                String raw = page instanceof StringTag s ? s.value() : page instanceof CompoundTag p ? p.getStringOr("raw", "") : "";
                raw = raw.replace("click_event", "click").replace("hover_event", "hover");
                if (raw.length() > MAX_BOOK_PAGE) raw = raw.substring(0, MAX_BOOK_PAGE);
                pages.set(i, StringTag.valueOf(raw));
            }
        }

        // Attribute modifiers: at most 64, no NaN, scale / waypoint / speed / knockback inside their caps.
        if (c.get("minecraft:attribute_modifiers") instanceof ListTag modifiers) {
            truncate(modifiers, MAX_ATTRIBUTE_MODIFIERS);
            for (int i = 0; i < modifiers.size(); i++) {
                if (!(modifiers.get(i) instanceof CompoundTag m)) continue;
                String type = m.getStringOr("type", "");
                if (!type.contains(":")) type = "minecraft:" + type;
                double amount = m.getDoubleOr("amount", 0);
                if (!Double.isFinite(amount)) {
                    modifiers.remove(i--);
                    continue;
                }
                double cap = type.equals("minecraft:scale") ? MAX_SCALE
                        : type.equals("minecraft:waypoint_transmit_range") || type.equals("minecraft:waypoint_receive_range") ? MAX_WAYPOINT_RANGE : -1;
                if (cap >= 0 && Math.abs(amount) > cap) m.putDouble("amount", Math.copySign(cap, amount));
                double speed = speedCap(type, m.getStringOr("operation", "add_value"));
                if (speed >= 0 && amount > speed) m.putDouble("amount", speed);
            }
        }
        if (c.get("minecraft:enchantments") instanceof CompoundTag enchantments) {
            for (String key : new ArrayList<>(enchantments.keySet())) {
                String id = key.contains(":") ? key : "minecraft:" + key;
                if (FLING_ENCHANTMENTS.contains(id) && enchantments.getIntOr(key, 0) > MAX_FLING_LEVEL) enchantments.putInt(key, MAX_FLING_LEVEL);
            }
        }

        String damageType = c.getStringOr("minecraft:damage_type", "");
        if (damageType.endsWith("generic_kill") || damageType.endsWith("out_of_world")) c.remove("minecraft:damage_type");
        if (c.get("minecraft:instrument") instanceof CompoundTag instrument && !(instrument.getFloatOr("range", 0f) <= MAX_INSTRUMENT_RANGE)) {
            instrument.putFloat("range", MAX_INSTRUMENT_RANGE);
        }
        long predicates = countBlocks(c.get("minecraft:can_break")) + countBlocks(c.get("minecraft:can_place_on")) + countBlocks(c.get("minecraft:tool"));
        if (predicates > MAX_PREDICATE_ENTRIES) {
            c.remove("minecraft:can_break");
            c.remove("minecraft:can_place_on");
        }

        if (c.get("minecraft:custom_data") instanceof CompoundTag custom) {
            for (String key : new ArrayList<>(custom.keySet())) {
                if (LEGACY_ROOT_KEYS.contains(key) || key.startsWith("VV|") || key.startsWith("VB|")) custom.remove(key);
            }
        }
        String item = ItemData.itemId(stack.getItem());
        for (String key : new String[]{"minecraft:entity_data", "minecraft:bucket_entity_data"}) {
            if (!(c.get(key) instanceof CompoundTag entity)) continue;
            String id = entity.getStringOr("id", "");
            if (PROJECTILES.contains(id)) {
                c.remove(key);
                continue;
            }
            if (item.startsWith("minecraft:") && item.endsWith("_spawn_egg") && !id.isEmpty()) {
                String expected = item.substring(0, item.length() - "_spawn_egg".length());
                if (!expected.equals(id) && hasEgg(id)) entity.putString("id", expected);
            }
            removeBadFields(entity, 0);
        }

        // Click events and non-text hovers anywhere in the item's data.
        for (String key : new ArrayList<>(c.keySet())) stripEvents(c.get(key), 0);

        // Items inside: fixed the same way; past the depth limit they are taken out.
        if (depth >= MAX_CONTAINER_DEPTH) {
            for (String key : INNER_ITEM_LISTS) c.remove(key);
        } else {
            if (c.get("minecraft:container") instanceof ListTag container) {
                for (Tag t : container) {
                    if (t instanceof CompoundTag slot && slot.contains("item")) slot.put("item", fixItemTag(slot.get("item"), depth + 1));
                }
                if (depth > 0) {
                    long count = 0;
                    for (int i = 0; i < container.size(); i++) {
                        CompoundTag inner = container.getCompoundOrEmpty(i).getCompoundOrEmpty("item");
                        int n = inner.getIntOr("count", 1);
                        if (count + n > MAX_NESTED_CONTAINER_ITEMS) {
                            int keep = (int) (MAX_NESTED_CONTAINER_ITEMS - count);
                            if (keep <= 0) {
                                container.remove(i--);
                                continue;
                            }
                            inner.putInt("count", keep);
                            n = keep;
                        }
                        count += n;
                    }
                }
            }
            for (String key : new String[]{"minecraft:bundle_contents", "minecraft:charged_projectiles"}) {
                if (c.get(key) instanceof ListTag list) {
                    for (int i = 0; i < list.size(); i++) list.set(i, fixItemTag(list.get(i), depth + 1));
                }
            }
            if (c.contains("minecraft:use_remainder")) c.put("minecraft:use_remainder", fixItemTag(c.get("minecraft:use_remainder"), depth + 1));
        }

        if (c.isEmpty()) root.remove("components");
        else root.put("components", c);
        return ItemData.fromTag(root).result().orElse(stack);
    }

    private static Tag fixItemTag(Tag tag, int depth) {
        var parsed = ItemStack.CODEC.parse(ItemData.ops(), tag).result();
        if (parsed.isEmpty()) return tag;
        return ItemData.toTag(fixItem(parsed.get(), depth));
    }

    private static void fixExplosion(CompoundTag explosion) {
        truncate(explosion, "colors", MAX_FIREWORK_COLORS);
        truncate(explosion, "fade_colors", MAX_FIREWORK_COLORS);
    }

    private static void truncate(ListTag list, int max) {
        while (list.size() > max) list.remove(list.size() - 1);
    }

    /** Cuts a list or int array under the key to at most max entries. */
    private static void truncate(CompoundTag tag, String key, int max) {
        Tag value = tag.get(key);
        if (value instanceof ListTag list) {
            truncate(list, max);
        } else if (value instanceof IntArrayTag array && array.size() > max) {
            tag.put(key, new IntArrayTag(Arrays.copyOf(array.getAsIntArray(), max)));
        }
    }

    private static void fixTextKey(CompoundTag components, String key, int max) {
        Tag text = components.get(key);
        if (text != null) components.put(key, fixText(text, max));
    }

    /**
     * A text that would be called unsafe (click, hover, translate with arguments) becomes plain
     * formatted text; one that is too long is cut to the limit, keeping its colors.
     */
    private static Tag fixText(Tag tag, int max) {
        var parsed = ComponentSerialization.CODEC.parse(ItemData.ops(), tag).result();
        if (parsed.isEmpty()) return tag;
        Component text = parsed.get();
        boolean changed = false;
        if (unsafeText(text, new int[1]) != null) {
            text = TextFormat.parse(TextFormat.toLegacy(text));
            changed = true;
        }
        if (text.getString().length() > max) {
            text = TextFormat.parse(cutLegacy(TextFormat.toLegacy(text), max));
            changed = true;
        }
        if (!changed) return tag;
        return ComponentSerialization.CODEC.encodeStart(ItemData.ops(), text).result().orElse(tag);
    }

    /** The legacy (&amp;-code) text cut after max visible characters; codes do not count. */
    private static String cutLegacy(String legacy, int max) {
        StringBuilder sb = new StringBuilder();
        int visible = 0;
        for (int i = 0; i < legacy.length() && visible < max; i++) {
            char ch = legacy.charAt(i);
            if (ch == '&' && i + 1 < legacy.length()) {
                char next = legacy.charAt(i + 1);
                if (next == '&') {
                    sb.append("&&");
                    i++;
                    visible++;
                    continue;
                }
                if (next == '#' && i + 8 <= legacy.length()) {
                    sb.append(legacy, i, i + 8);
                    i += 7;
                    continue;
                }
                sb.append(ch).append(next);
                i++;
                continue;
            }
            sb.append(ch);
            visible++;
        }
        return sb.toString();
    }

    /** Removes every click_event, and every hover_event that is not show_text, under the tag. */
    private static void stripEvents(Tag tag, int depth) {
        if (tag == null || depth > 64) return;
        if (tag instanceof CompoundTag compound) {
            compound.remove("click_event");
            if (compound.contains("hover_event")) {
                String action = compound.get("hover_event") instanceof CompoundTag hover ? hover.getStringOr("action", "").toLowerCase(Locale.ROOT) : "";
                if (!action.equals("show_text") && !action.equals("minecraft:show_text")) compound.remove("hover_event");
            }
            for (String key : new ArrayList<>(compound.keySet())) stripEvents(compound.get(key), depth + 1);
        } else if (tag instanceof ListTag list) {
            for (Tag child : list) stripEvents(child, depth + 1);
        }
    }

    private static void removeBadFields(CompoundTag tag, int depth) {
        if (depth > MAX_NBT_DEPTH) return;
        for (String field : INT_ARRAY_FIELDS) {
            if (tag.get(field) instanceof ListTag list && list.size() >= 4
                    && list.get(0) instanceof StringTag s && s.value().equals("I")) {
                tag.remove(field);
            }
        }
        for (String field : NUMERIC_FIELDS) {
            Tag value = tag.get(field);
            if (value != null && !(value instanceof NumericTag)) tag.remove(field);
        }
        for (String key : new ArrayList<>(tag.keySet())) {
            if (tag.get(key) instanceof CompoundTag child) removeBadFields(child, depth + 1);
        }
    }
}
