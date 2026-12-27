package infinityitemeditor.core;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.SnbtPrinterTagVisitor;
import net.minecraft.nbt.Tag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.RegistryOps;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * All conversions between ItemStacks, NBT, SNBT and data components go through here.
 * <p>
 * Every method that takes user input returns a {@link DataResult} instead of throwing,
 * so a bad edit shows an error message rather than crashing the game.
 */
public final class ItemData {
    private static HolderLookup.@Nullable Provider fallbackRegistries;

    private ItemData() {
    }

    /**
     * The registries of the current world (they include data-driven entries such as
     * enchantments and trim patterns). Outside a world, the built-in vanilla registries.
     */
    public static HolderLookup.Provider registries() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            return mc.level.registryAccess();
        }
        if (mc.getConnection() != null) {
            return mc.getConnection().registryAccess();
        }
        if (fallbackRegistries == null) {
            fallbackRegistries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        }
        return fallbackRegistries;
    }

    /** Every entry of a registry of the current world, sorted by id. Empty if the registry is not available. */
    public static <T> List<Holder<T>> holders(ResourceKey<? extends Registry<? extends T>> registry) {
        List<Holder<T>> list = new ArrayList<>();
        try {
            Optional<? extends HolderLookup.RegistryLookup<? extends T>> lookup = registries().lookup(registry);
            if (lookup.isEmpty()) return list;
            lookup.get().listElements().forEach(ref -> {
                @SuppressWarnings("unchecked")
                Holder<T> holder = (Holder<T>) ref;
                list.add(holder);
            });
        } catch (RuntimeException e) {
            InfinityItemEditor.LOGGER.warn("Could not read registry {}", registry, e);
        }
        list.sort((a, b) -> holderId(a).compareTo(holderId(b)));
        return list;
    }

    public static String holderId(Holder<?> holder) {
        return holder.unwrapKey().map(k -> k.identifier().toString()).orElse("?");
    }

    public static RegistryOps<Tag> ops() {
        return registries().createSerializationContext(NbtOps.INSTANCE);
    }

    // ---------------------------------------------------------------- stacks

    /** The full serialized form, {@code {id:"...", count:N, components:{...}}}. Empty stacks give an empty compound. */
    public static CompoundTag toTag(ItemStack stack) {
        if (stack.isEmpty()) {
            return new CompoundTag();
        }
        DataResult<Tag> result = ItemStack.CODEC.encodeStart(ops(), stack);
        Optional<Tag> tag = result.resultOrPartial(err -> InfinityItemEditor.LOGGER.warn("Could not encode item {}: {}", stack, err));
        return tag.flatMap(Tag::asCompound).orElseGet(CompoundTag::new);
    }

    public static DataResult<ItemStack> fromTag(Tag tag) {
        try {
            if (tag instanceof CompoundTag compound && compound.isEmpty()) {
                return DataResult.success(ItemStack.EMPTY);
            }
            return ItemStack.CODEC.parse(ops(), tag).flatMap(ItemStack::validateStrict);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid item: " + e.getMessage());
        }
    }

    public static DataResult<Tag> parseSnbt(String snbt) {
        try {
            return DataResult.success(TagParser.create(NbtOps.INSTANCE).parseFully(snbt));
        } catch (CommandSyntaxException e) {
            return DataResult.error(e::getMessage);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid SNBT: " + e.getMessage());
        }
    }

    public static DataResult<ItemStack> fromSnbt(String snbt) {
        return parseSnbt(snbt).flatMap(ItemData::fromTag);
    }

    public static String toSnbt(ItemStack stack) {
        return toTag(stack).toString();
    }

    public static String toPrettySnbt(Tag tag) {
        return new SnbtPrinterTagVisitor().visit(tag);
    }

    public static Component toPrettyComponent(Tag tag) {
        return NbtUtils.toPrettyComponent(tag);
    }

    /**
     * One line of SNBT in the vanilla NBT colors: keys aqua, strings green, numbers gold with
     * their type suffix red, everything else white.
     */
    public static Component highlightSnbt(String line) {
        net.minecraft.network.chat.MutableComponent out = Component.empty();
        int i = 0, n = line.length();
        StringBuilder plain = new StringBuilder();
        while (i < n) {
            char c = line.charAt(i);
            if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < n && line.charAt(end) != c) {
                    if (line.charAt(end) == '\\') end++;
                    end++;
                }
                end = Math.min(n, end + 1);
                flush(out, plain);
                boolean key = nextNonSpace(line, end) == ':';
                out.append(Component.literal(line.substring(i, end)).withStyle(key ? net.minecraft.ChatFormatting.AQUA : net.minecraft.ChatFormatting.GREEN));
                i = end;
            } else if (Character.isLetterOrDigit(c) || c == '_' || c == '-' || c == '+' || c == '.') {
                int end = i;
                while (end < n && (Character.isLetterOrDigit(line.charAt(end)) || "_-+.".indexOf(line.charAt(end)) >= 0)) end++;
                String word = line.substring(i, end);
                flush(out, plain);
                if (nextNonSpace(line, end) == ':') {
                    out.append(Component.literal(word).withStyle(net.minecraft.ChatFormatting.AQUA));
                } else if (word.matches("[-+]?[0-9]*\\.?[0-9]+([eE][-+]?[0-9]+)?[bBsSlLfFdD]?")) {
                    char last = word.charAt(word.length() - 1);
                    if (Character.isLetter(last)) {
                        out.append(Component.literal(word.substring(0, word.length() - 1)).withStyle(net.minecraft.ChatFormatting.GOLD));
                        out.append(Component.literal(String.valueOf(last)).withStyle(net.minecraft.ChatFormatting.RED));
                    } else {
                        out.append(Component.literal(word).withStyle(net.minecraft.ChatFormatting.GOLD));
                    }
                } else if (word.equals("true") || word.equals("false")) {
                    out.append(Component.literal(word).withStyle(net.minecraft.ChatFormatting.GOLD));
                } else {
                    out.append(Component.literal(word).withStyle(net.minecraft.ChatFormatting.GREEN));
                }
                i = end;
            } else {
                plain.append(c);
                i++;
            }
        }
        flush(out, plain);
        return out;
    }

    private static void flush(net.minecraft.network.chat.MutableComponent out, StringBuilder plain) {
        if (plain.isEmpty()) return;
        out.append(Component.literal(plain.toString()).withStyle(net.minecraft.ChatFormatting.WHITE));
        plain.setLength(0);
    }

    private static char nextNonSpace(String s, int from) {
        for (int i = from; i < s.length(); i++) {
            if (!Character.isWhitespace(s.charAt(i))) return s.charAt(i);
        }
        return 0;
    }

    // ---------------------------------------------------------------- components

    public static Identifier componentId(DataComponentType<?> type) {
        Identifier id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(type);
        return id != null ? id : Identifier.withDefaultNamespace("unknown");
    }

    /** All component types that can be saved on an item. */
    public static List<DataComponentType<?>> persistentComponentTypes() {
        List<DataComponentType<?>> list = new ArrayList<>();
        for (DataComponentType<?> type : BuiltInRegistries.DATA_COMPONENT_TYPE) {
            if (!type.isTransient()) {
                list.add(type);
            }
        }
        list.sort((a, b) -> componentId(a).toString().compareTo(componentId(b).toString()));
        return list;
    }

    public static <T> DataResult<Tag> encodeComponent(DataComponentType<T> type, T value) {
        Codec<T> codec = type.codec();
        if (codec == null) {
            return DataResult.error(() -> componentId(type) + " cannot be saved");
        }
        try {
            return codec.encodeStart(ops(), value);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Could not encode " + componentId(type) + ": " + e.getMessage());
        }
    }

    public static <T> DataResult<T> decodeComponent(DataComponentType<T> type, Tag tag) {
        Codec<T> codec = type.codec();
        if (codec == null) {
            return DataResult.error(() -> componentId(type) + " cannot be saved");
        }
        try {
            return codec.parse(ops(), tag);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid value for " + componentId(type) + ": " + e.getMessage());
        }
    }

    public static <T> DataResult<T> parseComponent(DataComponentType<T> type, String snbt) {
        return parseSnbt(snbt).flatMap(tag -> decodeComponent(type, tag));
    }

    /** The current value of a component on the stack (from the item's defaults or the stack's own patch), as SNBT. */
    public static <T> Optional<String> componentSnbt(ItemStack stack, DataComponentType<T> type) {
        T value = stack.get(type);
        if (value == null) {
            return Optional.empty();
        }
        return encodeComponent(type, value).result().map(ItemData::toPrettySnbt);
    }

    /**
     * Sets a component from SNBT on a copy of the stack, then validates the whole stack,
     * so values that the game would reject later are caught here.
     */
    public static <T> DataResult<ItemStack> withComponentSnbt(ItemStack stack, DataComponentType<T> type, String snbt) {
        return parseComponent(type, snbt).flatMap(value -> {
            ItemStack copy = stack.copy();
            copy.set(type, value);
            return ItemStack.validateStrict(copy);
        });
    }

    /** True when the stack's value differs from the item's default (added, changed or removed). */
    public static boolean isOverridden(ItemStack stack, DataComponentType<?> type) {
        DataComponentPatch.SplitResult split = stack.getComponentsPatch().split();
        return split.added().has(type) || split.removed().contains(type);
    }

    /** Resets a component to the item's default value. */
    public static ItemStack resetComponent(ItemStack stack, DataComponentType<?> type) {
        ItemStack copy = new ItemStack(stack.typeHolder(), stack.getCount(), stack.getComponentsPatch().forget(t -> t == type));
        return copy;
    }

    // ---------------------------------------------------------------- items

    public static Optional<Item> itemById(String id) {
        Identifier identifier = Identifier.tryParse(id.trim());
        if (identifier == null) return Optional.empty();
        return BuiltInRegistries.ITEM.getOptional(identifier).filter(item -> item != Items.AIR);
    }

    public static String itemId(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    public static boolean isAirId(String id) {
        return itemId(Items.AIR).equals(String.valueOf(Identifier.tryParse(id.trim())));
    }

    /**
     * The closest thing to an air item. The game treats a real one as an empty slot and deletes it,
     * so this is the same item with air's model and name.
     */
    public static DataResult<ItemStack> withAirLook(ItemStack stack) {
        ItemStack copy = stack.copy();
        copy.set(DataComponents.ITEM_MODEL, BuiltInRegistries.ITEM.getKey(Items.AIR));
        copy.set(DataComponents.ITEM_NAME, Component.translatable("block.minecraft.air"));
        return ItemStack.validateStrict(copy);
    }

    /** Changes the item type, keeping the count and every component that still makes sense. */
    public static DataResult<ItemStack> withItem(ItemStack stack, Item item) {
        if (item == Items.AIR) {
            return DataResult.error(() -> "Air is not an item");
        }
        int count = Math.max(1, stack.getCount());
        try {
            ItemStack converted = new ItemStack(item.builtInRegistryHolder(), count, stack.getComponentsPatch());
            DataResult<ItemStack> checked = ItemStack.validateStrict(converted);
            if (checked.result().isPresent()) {
                return checked;
            }
            // Often only the count is too high (64 dirt to a sword): lower that rather than losing every component.
            if (count > converted.getMaxStackSize()) {
                converted.setCount(converted.getMaxStackSize());
                checked = ItemStack.validateStrict(converted);
                if (checked.result().isPresent()) {
                    return checked;
                }
            }
        } catch (RuntimeException ignored) {
            // The old components do not fit the new item; fall through to a clean stack.
        }
        ItemStack clean = new ItemStack(item);
        clean.setCount(Math.min(count, clean.getMaxStackSize()));
        return DataResult.success(clean);
    }

    // ---------------------------------------------------------------- entity data

    /** The entity the item's entity_data is for: its own type, a spawn egg's mob, or the fallback. */
    public static EntityType<?> entityType(ItemStack stack, EntityType<?> fallback) {
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data != null) return data.type();
        if (stack.getItem() instanceof SpawnEggItem) {
            try {
                EntityType<?> type = McCompat.spawnEggType(stack);
                if (type != null) return type;
            } catch (RuntimeException ignored) {
                // Fall back below.
            }
        }
        return fallback;
    }

    /** The item's entity_data tag without its id, or an empty compound. */
    public static CompoundTag entityTag(ItemStack stack) {
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        return data != null ? data.copyTagWithoutId() : new CompoundTag();
    }

    /**
     * Sets entity_data to the type and tag. An empty tag of the item's default type goes back to
     * the item's default, so a spawn egg keeps its mob and other items lose the component.
     */
    public static DataResult<ItemStack> withEntityData(ItemStack stack, EntityType<?> type, CompoundTag tag) {
        try {
            TypedEntityData<EntityType<?>> proto = stack.getPrototype().get(DataComponents.ENTITY_DATA);
            // Other items default to a pig: any other mob is kept even with no data of its own.
            boolean defaultType = proto == null ? (stack.getItem() instanceof SpawnEggItem ? McCompat.spawnEggType(new ItemStack(stack.getItem())) == type : type == EntityTypes.PIG)
                    : proto.type() == type;
            if (tag.isEmpty() && defaultType && (proto == null || proto.copyTagWithoutId().isEmpty())) {
                return ItemStack.validateStrict(resetComponent(stack, DataComponents.ENTITY_DATA));
            }
            ItemStack copy = stack.copy();
            copy.set(DataComponents.ENTITY_DATA, TypedEntityData.of(type, tag));
            return ItemStack.validateStrict(copy);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid entity data: " + e.getMessage());
        }
    }

    public static Optional<EntityType<?>> entityTypeById(String id) {
        Identifier identifier = Identifier.tryParse(id.trim());
        if (identifier == null) return Optional.empty();
        return BuiltInRegistries.ENTITY_TYPE.getOptional(identifier);
    }

    public static String entityTypeId(EntityType<?> type) {
        return BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
    }

    // ---------------------------------------------------------------- commands

    /** A /give command that recreates the stack exactly, in the 1.20.5+ component syntax. */
    public static String giveCommand(ItemStack stack) {
        StringBuilder sb = new StringBuilder("/give @p ").append(itemId(stack.getItem()));
        DataComponentPatch.SplitResult split = stack.getComponentsPatch().split();
        List<String> parts = new ArrayList<>();
        for (TypedDataComponent<?> component : split.added()) {
            encodeTyped(component).ifPresent(value -> parts.add(componentId(component.type()).toString() + "=" + value));
        }
        for (DataComponentType<?> removed : split.removed()) {
            parts.add("!" + componentId(removed));
        }
        if (!parts.isEmpty()) {
            sb.append('[').append(String.join(",", parts)).append(']');
        }
        if (stack.getCount() > 1) {
            sb.append(' ').append(stack.getCount());
        }
        return sb.toString();
    }

    /**
     * Reads an item from a /give command ({@code /give @p id[components] count}), the same
     * without the slash, or a bare item argument ({@code id[components] count}).
     */
    public static DataResult<ItemStack> fromGiveCommand(String command) {
        String text = command.trim();
        if (text.startsWith("/")) text = text.substring(1);
        if (text.startsWith("give ")) {
            text = text.substring(5).trim();
            int space = targetEnd(text);
            if (space < 0) return DataResult.error(() -> "The /give command has no item");
            text = text.substring(space).trim();
        }
        try {
            Minecraft mc = Minecraft.getInstance();
            net.minecraft.world.flag.FeatureFlagSet features = mc.level != null ? mc.level.enabledFeatures()
                    : net.minecraft.world.flag.FeatureFlags.DEFAULT_FLAGS;
            com.mojang.brigadier.StringReader reader = new com.mojang.brigadier.StringReader(text);
            net.minecraft.commands.arguments.item.ItemInput input = McCompat.parseItem(reader, registries(), features);
            reader.skipWhitespace();
            int count = 1;
            if (reader.canRead()) {
                count = com.mojang.brigadier.arguments.IntegerArgumentType.integer(1).parse(reader);
            }
            return ItemStack.validateStrict(new ItemStack(input.item(), count, input.components()));
        } catch (CommandSyntaxException e) {
            return DataResult.error(e::getMessage);
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Invalid /give command: " + e.getMessage());
        }
    }

    /** Where the target selector of a /give command ends; selectors such as @a[tag=x] may hold spaces in brackets. */
    private static int targetEnd(String text) {
        int depth = 0;
        boolean quoted = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '"') quoted = !quoted;
            else if (!quoted && c == '[') depth++;
            else if (!quoted && c == ']') depth--;
            else if (!quoted && depth == 0 && c == ' ') return i;
        }
        return -1;
    }

    private static <T> Optional<String> encodeTyped(TypedDataComponent<T> component) {
        return encodeComponent(component.type(), component.value()).result().map(Tag::toString);
    }
}
