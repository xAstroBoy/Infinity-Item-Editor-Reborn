package infinityitemeditor.collection;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.compat.LoaderPlatform;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.stream.Stream;

/**
 * Passively collects custom items seen in chat hover events (show_item) and on nearby entities'
 * equipment into a persistent searchable "Void" creative tab (newest first).
 */
public final class VoidItems {
    /** The items as SNBT, newest first, by what makes them different (see {@link VoidKey}). */
    private static LinkedHashMap<CompoundTag, String> entries;
    /** If the entries were sorted out with colors ignored. */
    private static boolean colorsIgnored;
    private static int scanTick;
    private static boolean importChecked;

    /** The newest entries kept; older ones fall off. Set in the config (voidMaxEntries). */
    private static int maxEntries() {
        return Math.max(128, Config.get().voidMaxEntries);
    }

    private VoidItems() {
    }

    private static Path file() {
        return LoaderPlatform.configDir().resolve(InfinityItemEditor.MODID).resolve("void_items.snbt");
    }

    private static void ensureLoaded() {
        boolean ignoreColors = Config.get().voidMergeColors;
        if (entries != null && (colorsIgnored || !ignoreColors)) return;
        colorsIgnored = ignoreColors;
        List<String> lines = new ArrayList<>();
        if (entries != null) {
            // The setting was turned on: the same items, sorted out again.
            lines.addAll(entries.values());
        } else if (Files.isRegularFile(file())) {
            try {
                for (String line : Files.readAllLines(file(), StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (!trimmed.isEmpty() && !trimmed.startsWith("#")) lines.add(trimmed);
                }
            } catch (IOException e) {
                InfinityItemEditor.LOGGER.warn("Could not read void items", e);
            }
        }
        entries = new LinkedHashMap<>();
        for (String line : lines) {
            CompoundTag tag = parse(line);
            if (tag == null) {
                // Kept as it is: a later version of the game or a mod may read it.
                CompoundTag unreadable = new CompoundTag();
                unreadable.putString("unreadable", line);
                entries.putIfAbsent(unreadable, line);
            } else {
                add(tag, line, false);
            }
        }
        if (entries.size() < lines.size()) {
            InfinityItemEditor.LOGGER.info("Void: {} items, {} duplicates removed", entries.size(), lines.size() - entries.size());
            if (backup()) save();
        }
    }

    /** Copies the file before duplicates are taken out of it. Never replaces an earlier copy. */
    private static boolean backup() {
        if (!Files.isRegularFile(file())) return true;
        try {
            Path copy = file().resolveSibling("void_items-with-duplicates.snbt");
            for (int i = 2; Files.exists(copy); i++) copy = file().resolveSibling("void_items-with-duplicates-" + i + ".snbt");
            Files.copy(file(), copy);
            return true;
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Could not back up the void items, so the file is left as it is", e);
            return false;
        }
    }

    private static @Nullable CompoundTag parse(String snbt) {
        return ItemData.parseSnbt(snbt).result().orElse(null) instanceof CompoundTag tag ? tag : null;
    }

    /** Adds an item. If it's there already, the less worn of the two stays. True if it's new. */
    private static boolean add(CompoundTag tag, String line, boolean first) {
        CompoundTag key = VoidKey.of(tag, colorsIgnored);
        if (key == null) return false;
        String known = entries.get(key);
        if (known == null) {
            if (first) entries.putFirst(key, line);
            else entries.put(key, line);
            return true;
        }
        int damage = VoidKey.damage(tag);
        CompoundTag knownTag = parse(known);
        if (knownTag != null && damage < VoidKey.damage(knownTag)) {
            entries.put(key, line);
            improved = true;
        }
        return false;
    }

    /** If a worn item was replaced by a better one since the last save. */
    private static boolean improved;

    public static synchronized List<ItemStack> items() {
        ensureLoaded();
        boolean hideHeads = Config.get().voidTabHideHeads, hideOrdinary = Config.get().voidHideOrdinary;
        List<ItemStack> result = new ArrayList<>();
        for (var entry : new ArrayList<>(entries.entrySet())) {
            // Only hidden: the file keeps them, for when the setting is turned off.
            if (hideOrdinary && VoidKey.ordinary(entry.getKey())) continue;
            String line = entry.getValue();
            ItemData.fromSnbt(line).result().ifPresent(stack -> {
                if (!stack.isEmpty() && (!hideHeads || !stack.is(Items.PLAYER_HEAD))) {
                    result.add(stack);
                }
            });
        }
        return result;
    }

    /** Records an item if it has custom components and is not already in the Void cache. */
    public static synchronized boolean record(ItemStack stack) {
        if (!recordInternal(stack)) {
            if (improved) save();
            return false;
        }
        save();
        notifyAdded(stack);
        return true;
    }

    /** Records a batch of items from a single network packet with only one disk flush. */
    public static synchronized int recordBatch(Iterable<ItemStack> stacks) {
        if (!Config.get().voidTabEnabled || stacks == null) return 0;
        int added = 0;
        ItemStack lastAdded = null;
        for (ItemStack stack : stacks) {
            if (recordInternal(stack)) {
                added++;
                lastAdded = stack;
            }
        }
        if (added > 0) {
            save();
            if (lastAdded != null) notifyAdded(lastAdded);
        } else if (improved) {
            save();
        }
        return added;
    }

    private static boolean recordInternal(ItemStack stack) {
        if (!Config.get().voidTabEnabled || stack == null || stack.isEmpty()) return false;
        if (stack.getComponentsPatch().isEmpty()) return false;
        if (Config.get().voidTabHideHeads && stack.is(Items.PLAYER_HEAD)) return false;
        ensureLoaded();
        String snbt;
        try {
            snbt = ItemData.toSnbt(stack.copyWithCount(1));
        } catch (RuntimeException e) {
            return false;
        }
        CompoundTag tag = parse(snbt);
        if (tag == null || Config.get().voidHideOrdinary && VoidKey.ordinary(tag) || !add(tag, snbt, true)) return false;
        while (entries.size() > maxEntries()) entries.pollLastEntry();
        return true;
    }

    private static void notifyAdded(ItemStack stack) {
        if (Config.get().voidAddNotification) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.sendOverlayMessage(Component.translatable("gui.void.added", stack.getHoverName()));
            }
        }
    }

    /** Recursively scans a chat message for any show_item hover events and records them. */
    public static void scanChat(Component message) {
        if (!Config.get().voidTabEnabled || message == null) return;
        HoverEvent hover = message.getStyle().getHoverEvent();
        if (hover instanceof HoverEvent.ShowItem show) {
            try {
                ItemStack stack = show.item().create();
                if (!stack.isEmpty()) record(stack);
            } catch (RuntimeException ignored) {
                // skip malformed hover items
            }
        }
        for (Component sibling : message.getSiblings()) {
            scanChat(sibling);
        }
    }

    /** Periodically scans nearby loaded players, mobs, and armor stands for custom equipment. */
    public static void tick(Minecraft mc) {
        if (!Config.get().voidTabEnabled || mc.level == null || mc.player == null) return;
        if (!importChecked) {
            importChecked = true;
            // Needs a world: items with enchantments and other data-driven parts only parse with its registries.
            if (Config.get().voidImportRe && !Files.exists(importMarker())) {
                importInfinityRe();
            }
        }
        if (++scanTick < 40) return;
        scanTick = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (entity == mc.player || !(entity instanceof LivingEntity living)) continue;
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack equipped = living.getItemBySlot(slot);
                if (!equipped.isEmpty() && !equipped.getComponentsPatch().isEmpty()) {
                    record(equipped);
                }
            }
        }
    }

    // ------------------------------------------------------------ Infinity Item Editor Re import

    private static Path importMarker() {
        return LoaderPlatform.configDir().resolve(InfinityItemEditor.MODID).resolve("void_import_re.done");
    }

    /** Where Infinity Item Editor Re keeps its Void: .minecraft/infinity-data/void/&lt;namespace.item&gt;.nbt */
    public static Path reVoidDir() {
        return LoaderPlatform.gameDir().resolve("infinity-data").resolve("void");
    }

    /** Result of an import: items added, already known, and unreadable. */
    public record ImportResult(int added, int duplicates, int failed, int files) {
    }

    /**
     * Imports the Void of the Infinity Item Editor Re mod (compressed NBT, one file per item type,
     * {@code {elements:[{stack:{id,count,components}, uuids:[...]}]}}). Items already in the Void are
     * skipped, so this is safe to run again. Imported items go to the end, below newer finds.
     * Run it inside a world, so that data-driven parts (enchantments, trims...) can be read.
     */
    public static synchronized ImportResult importInfinityRe() {
        ensureLoaded();
        int added = 0;
        int duplicates = 0;
        int failed = 0;
        int fileCount = 0;
        Path dir = reVoidDir();
        if (Files.isDirectory(dir)) {
            List<Path> files;
            try (Stream<Path> stream = Files.list(dir)) {
                files = stream.filter(f -> f.getFileName().toString().endsWith(".nbt")).sorted().toList();
            } catch (IOException e) {
                InfinityItemEditor.LOGGER.warn("Could not list the Infinity Item Editor Re void folder", e);
                files = List.of();
            }
            for (Path file : files) {
                CompoundTag root;
                try {
                    root = readNbt(file);
                } catch (IOException | RuntimeException e) {
                    InfinityItemEditor.LOGGER.warn("Could not read RE void file {}: {}", file.getFileName(), e.toString());
                    failed++;
                    continue;
                }
                fileCount++;
                ListTag elements = root.getListOrEmpty("elements");
                if (elements.isEmpty()) elements = root.getListOrEmpty("stacks");
                for (Tag element : elements) {
                    if (!(element instanceof CompoundTag elementTag)) continue;
                    ItemStack stack = parseElement(elementTag);
                    if (stack.isEmpty()) {
                        failed++;
                        continue;
                    }
                    String snbt;
                    try {
                        snbt = ItemData.toSnbt(stack.copyWithCount(1));
                    } catch (RuntimeException e) {
                        failed++;
                        continue;
                    }
                    CompoundTag tag = parse(snbt);
                    if (tag == null) {
                        failed++;
                    } else if (add(tag, snbt, false)) {
                        added++;
                    } else {
                        duplicates++;
                    }
                }
            }
        }
        while (entries.size() > maxEntries()) entries.pollLastEntry();
        if (added > 0 || improved) save();
        try {
            Files.createDirectories(importMarker().getParent());
            Files.writeString(importMarker(), "Infinity Item Editor Re void imported\n", StandardCharsets.UTF_8);
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Could not write the Void import marker", e);
        }
        InfinityItemEditor.LOGGER.info("Imported RE void: {} added, {} already known, {} unreadable ({} files)",
                added, duplicates, failed, fileCount);
        return new ImportResult(added, duplicates, failed, fileCount);
    }

    private static CompoundTag readNbt(Path file) throws IOException {
        try {
            return NbtIo.readCompressed(file, NbtAccounter.unlimitedHeap());
        } catch (IOException compressed) {
            try {
                return NbtIo.read(file);
            } catch (IOException plain) {
                compressed.addSuppressed(plain);
                throw compressed;
            }
        }
    }

    /** An RE element is {stack:{id,count,components}, uuids:[...]}; very old ones hold the stack directly. */
    private static ItemStack parseElement(CompoundTag element) {
        try {
            ItemStack stack = element.getCompound("stack")
                    .flatMap(tag -> ItemData.fromTag(tag).result())
                    .orElse(ItemStack.EMPTY);
            if (stack.isEmpty()) {
                stack = ItemData.fromTag(element).result().orElse(ItemStack.EMPTY);
            }
            return stack;
        } catch (RuntimeException e) {
            return ItemStack.EMPTY;
        }
    }

    public static synchronized void clear() {
        ensureLoaded();
        entries.clear();
        save();
    }

    private static void save() {
        improved = false;
        Path file = file();
        try {
            Files.createDirectories(file.getParent());
            List<String> out = new ArrayList<>(entries.size() + 1);
            out.add("# Infinity Item Editor Void cache: custom items collected from chat hovers & nearby entities");
            out.addAll(entries.values());
            Files.write(file, out, StandardCharsets.UTF_8);
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Could not save void items", e);
        }
    }
}
