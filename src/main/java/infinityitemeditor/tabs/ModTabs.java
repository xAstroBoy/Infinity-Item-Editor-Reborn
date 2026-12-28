package infinityitemeditor.tabs;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.collection.Heads;
import infinityitemeditor.collection.SavedItems;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * The editor's creative tabs. Heavy and world-dependent tabs (nearby blocks, loaded block
 * entities, nearby players, and the 11 head database tabs) are deferred until actually selected
 * so opening the Creative Menu never freezes the render thread.
 */
public final class ModTabs {
    /** Tabs that display a search bar in the Creative Menu. */
    private static final Set<CreativeModeTab> SEARCHABLE = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Tabs that skip global tryRebuildTabContents() and only build when the player selects them. */
    private static final Set<CreativeModeTab> LAZY_ON_SELECT = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Tabs whose contents change during play and should rebuild when selected. */
    private static final Set<CreativeModeTab> REBUILD_ON_SELECT = Collections.newSetFromMap(new IdentityHashMap<>());
    /** Head tabs mapped to their category so we only rebuild them when their loaded head count changes. */
    private static final Map<CreativeModeTab, Heads.Category> HEAD_TABS = new IdentityHashMap<>();
    private static final Map<CreativeModeTab, Integer> HEAD_BUILT_COUNT = new IdentityHashMap<>();
    /** Non-null only while ModTabs.rebuild(tab) is actively populating that specific tab. */
    private static volatile CreativeModeTab buildingOnSelect;
    /** Tabs with their own search bar whose items also show in the vanilla search tab. */
    private static final java.util.Set<String> IN_VANILLA_SEARCH = java.util.Set.of(
            "mob_presets", "hidden", "block_states","unobtainable", "mob_variants", "sulfur_cubes", "banners", "fireworks", "void", "saved");
    /** World-dependent tabs that change while playing and should not run during global CreativeMenu open. */
    private static final java.util.Set<String> WORLD_LAZY = java.util.Set.of(
            "nearby_blocks", "nearby_players", "loaded_block_entities");
    /** Small mutable collection tabs that should refresh on select. */
    private static final java.util.Set<String> MUTABLE_ON_SELECT = java.util.Set.of(
            "saved", "void");

    private ModTabs() {
    }

    public static void register() {
        if (on(config -> config.presetsTabEnabled)) {
            register("presets", "itemGroup.infinityitemeditor.presets", () -> new ItemStack(Items.COMMAND_BLOCK), false, TabContents::presets);
            mobs = register("mob_presets","itemGroup.infinityitemeditor.mob_presets", () -> new ItemStack(Items.HORSE_SPAWN_EGG), true, MobPresets::add);
            toolkit = register("tf_admin_toolkit","itemGroup.infinityitemeditor.tf_admin_toolkit", () -> new ItemStack(Items.MACE), true, TfToolkit::add);
            TfToolkit.allow();
        }
        if (on(config -> config.armorTrimsTabEnabled)) {
            register("armor_trims", "itemGroup.infinityitemeditor.trims", () -> new ItemStack(Items.SENTRY_ARMOR_TRIM_SMITHING_TEMPLATE), false, TabContents::trims);
        }
        if (on(config -> config.bannersTabEnabled)) {
            register("banners", "itemGroup.infinityitemeditor.banners",
                    () -> new ItemStack(infinityitemeditor.core.ItemData.itemById("minecraft:cyan_banner").orElse(Items.SHIELD)), true, TabContents::banners);
        }
        if (on(config -> config.fireworksTabEnabled)) {
            register("fireworks", "itemGroup.infinityitemeditor.fireworks", () -> new ItemStack(Items.FIREWORK_ROCKET), true, TabContents::fireworks);
        }
        if (on(config -> config.voidTabEnabled)) {
            register("void", "itemGroup.infinityitemeditor.void", () -> new ItemStack(Items.ENDER_EYE), true,
                    (params, out) -> {
                        MobShops.add(params, out);
                        infinityitemeditor.collection.VoidItems.items().forEach(out::accept);
                    });
        }
        if (on(config -> config.updateTabsEnabled)) {
            register("aquatic", "itemGroup.aquatic", () -> new ItemStack(Items.TRIDENT), false, TabContents::aquatic);
            register("villageandpillage", "itemGroup.villageandpillage", () -> new ItemStack(Items.CROSSBOW), false, TabContents::villageAndPillage);
        }
        if (on(config -> config.hiddenItemsTabEnabled)) {
            register("hidden", "itemGroup.unavailable", () -> new ItemStack(Items.BARRIER), true, TabContents::hidden);
            register("block_states", "itemGroup.infinityitemeditor.blockstates", () -> new ItemStack(Items.SCULK_SHRIEKER), true, TabContents::blockStates);
            register("unobtainable", "itemGroup.infinityitemeditor.unobtainable", () -> new ItemStack(Items.BEDROCK), true, TabContents::unobtainable);
        }
        if (on(config -> config.savedItemsTabEnabled)) {
            saved = register("saved", "itemGroup.ItemCollections", () -> new ItemStack(Items.ENDER_CHEST), true,
                    (params, out) -> {
                        SavedItems.items().forEach(out::accept);
                        infinityitemeditor.collection.LegacyCollections.boxes().forEach(out::accept);
                    });
        }
        if (on(config -> config.nearbyBlocksTabEnabled)) {
            register("nearby_blocks", "itemGroup.nearbyblocks", () -> new ItemStack(Items.GRASS_BLOCK), true, TabContents::nearbyBlocks);
        }
        if (on(config -> config.variantsTabEnabled)) {
            register("mob_variants", "itemGroup.infinityitemeditor.variants", () -> {
                ItemStack icon = new ItemStack(Items.AXOLOTL_BUCKET);
                icon.set(net.minecraft.core.component.DataComponents.AXOLOTL_VARIANT, net.minecraft.world.entity.animal.axolotl.Axolotl.Variant.BLUE);
                return icon;
            }, true, TabContents::variants);
        }
        if (on(config -> config.sulfurCubesTabEnabled)) {
            register("sulfur_cubes", "itemGroup.infinityitemeditor.sulfurcubes", () -> {
                ItemStack icon = new ItemStack(Items.SULFUR_CUBE_BUCKET);
                icon.set(net.minecraft.core.component.DataComponents.SULFUR_CUBE_CONTENT,
                        net.minecraft.world.item.component.SulfurCubeContent.ofNonEmpty(new ItemStack(Items.TNT)));
                return icon;
            }, true, TabContents::sulfurCubes);
        }
        if (on(config -> config.nearbyPlayersTabEnabled)) {
            nearbyPlayers = register("nearby_players", "itemGroup.infinityitemeditor.nearbyplayers", () -> new ItemStack(Items.PLAYER_HEAD), true,
                    TabContents::nearbyPlayers);
        }
        if (on(config -> config.loadedBlockEntitiesTabEnabled)) {
            register("loaded_block_entities", "itemGroup.tileentities",
                    () -> new ItemStack(infinityitemeditor.core.ItemData.itemById("minecraft:lime_shulker_box").orElse(Items.CHEST)), true, TabContents::loadedBlockEntities);
        }
        if (on(config -> config.headTabsEnabled)) {
            for (Heads.Category category : Heads.Category.values()) {
                CreativeModeTab headTab = register("heads_" + category.id.replace('-', '_'),
                        "gui.headcollection.category." + category.id, category::icon, true,
                        (params, out) -> Heads.get(category).forEach(head -> out.accept(head.stack())));
                HEAD_TABS.put(headTab, category);
                LAZY_ON_SELECT.add(headTab);
            }
        }
    }

    /** The setting of the tabs being registered. */
    private static Predicate<Config> setting = config -> true;
    private static final Map<CreativeModeTab, Predicate<Config>> SETTINGS = new IdentityHashMap<>();

    /**
     * Every tab is registered at launch, whatever its setting: a tab can't be registered later, and this way
     * turning one on or off takes effect when the creative inventory is reopened, with no restart. The tabs
     * registered next belong to this setting; while it is off they are hidden and build nothing.
     */
    private static boolean on(Predicate<Config> of) {
        setting = of;
        return true;
    }

    /** Tabs whose contents were skipped because their setting was off. */
    private static final java.util.Set<CreativeModeTab> SKIPPED = java.util.Collections.newSetFromMap(new IdentityHashMap<>());
    private static boolean headsRequested;

    /** The heads were already requested at launch. */
    public static void markHeadsRequested() {
        headsRequested = true;
    }

    /**
     * Called when the creative inventory opens: builds the tabs that were turned on since their contents
     * were last built (they were skipped while off), and starts loading the heads when the head tabs are on.
     */
    public static void refreshEnabled() {
        Minecraft mc = Minecraft.getInstance();
        if (Config.get().headTabsEnabled && !headsRequested) {
            headsRequested = true;
            Heads.loadAll();
        }
        if (mc.level == null || mc.player == null || SKIPPED.isEmpty()) return;
        for (CreativeModeTab tab : new java.util.ArrayList<>(SKIPPED)) {
            if (isOff(tab)) continue;
            SKIPPED.remove(tab);
            HEAD_BUILT_COUNT.remove(tab);
            try {
                boolean op = mc.options.operatorItemsTab().get();
                tab.buildContents(new CreativeModeTab.ItemDisplayParameters(mc.level.enabledFeatures(), op, mc.level.registryAccess()));
            } catch (RuntimeException e) {
                InfinityItemEditor.LOGGER.warn("Could not build a creative tab that was turned on: {}", e.toString());
            }
        }
    }

    /** A tab whose setting was turned off after the game started: it is hidden, as a tab can't be unregistered. */
    public static boolean isOff(CreativeModeTab tab) {
        Predicate<Config> of = SETTINGS.get(tab);
        return of != null && !of.test(Config.get());
    }

    private static @org.jspecify.annotations.Nullable CreativeModeTab mobs;

    /** The Custom Mobs tab, or null before the tabs are registered. */
    static @org.jspecify.annotations.Nullable CreativeModeTab mobs() {
        return mobs;
    }

    private static @org.jspecify.annotations.Nullable CreativeModeTab toolkit;

    /** The TF Admin Toolkit tab, or null before the tabs are registered. */
    static @org.jspecify.annotations.Nullable CreativeModeTab toolkit() {
        return toolkit;
    }

    private static @org.jspecify.annotations.Nullable CreativeModeTab saved;

    /** The Saved Items tab, or null when it is turned off in the config. */
    public static @org.jspecify.annotations.Nullable CreativeModeTab saved() {
        return saved;
    }

    /**
     * Saves the item to the Saved Items tab, or removes it when it is already saved, tells the
     * player which, and refreshes the tab if it is the one on screen.
     */
    public static void toggleSaved(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (stack.isEmpty()) {
            if (mc.player != null) mc.player.sendOverlayMessage(Component.translatable("gui.saved.nothing"));
            return;
        }
        boolean removed = SavedItems.remove(stack);
        if (!removed) SavedItems.add(stack);
        if (mc.player != null) {
            mc.player.sendOverlayMessage(Component.translatable(removed ? "gui.saved.removed" : "gui.saved.added", stack.getHoverName()));
        }
        refreshSaved();
    }

    private static @org.jspecify.annotations.Nullable CreativeModeTab nearbyPlayers;

    /** Re-selects the Saved Items tab when it is open, so its contents match the file. */
    public static void refreshSaved() {
        refreshIfOpen(saved);
    }

    /** Re-selects the Nearby Players tab when it is open, after the server sent inventories. */
    public static void refreshNearbyPlayers() {
        refreshIfOpen(nearbyPlayers);
    }

    private static void refreshIfOpen(@org.jspecify.annotations.Nullable CreativeModeTab tab) {
        Minecraft mc = Minecraft.getInstance();
        if (tab != null && mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen creative
                && infinityitemeditor.mixin.CreativeModeInventoryScreenAccessor.infinityitemeditor$selectedTab() == tab) {
            ((infinityitemeditor.mixin.CreativeModeInventoryScreenAccessor) creative).infinityitemeditor$selectTab(tab);
        }
    }

    private static CreativeModeTab register(String id, String titleKey, Supplier<ItemStack> icon, boolean searchable,
                                 BiConsumer<CreativeModeTab.ItemDisplayParameters, SafeOutput> contents) {
        CreativeModeTab.Builder builder = LoaderPlatform.creativeTabBuilder();
        // Tabs with a search bar get the vanilla search background, which has the text field.
        if (searchable) builder.backgroundTexture(CreativeModeTab.createTextureLocation("item_search"));
        boolean lazyWorld = WORLD_LAZY.contains(id);
        boolean mutable = MUTABLE_ON_SELECT.contains(id);
        boolean isHeadTab = id.startsWith("heads_");
        CreativeModeTab[] ref = new CreativeModeTab[1];
        CreativeModeTab tab = builder
                .title(Component.translatable(titleKey))
                .icon(() -> {
                    try {
                        ItemStack stack = icon.get();
                        return stack.isEmpty() ? new ItemStack(Items.BARRIER) : stack;
                    } catch (RuntimeException e) {
                        return new ItemStack(Items.BARRIER);
                    }
                })
                .displayItems((params, output) -> {
                    // Turned off: nothing to build (refreshEnabled builds it when it is turned on).
                    if (ref[0] != null && isOff(ref[0])) {
                        SKIPPED.add(ref[0]);
                        return;
                    }
                    // Defer heavy/world-dependent tabs (nearby blocks, block entities, players, 11 head tabs)
                    // until the player actually clicks that tab, so opening the Creative Menu is instant.
                    if ((lazyWorld || isHeadTab) && buildingOnSelect != ref[0]) {
                        // Vanilla hides empty tabs, so keep one placeholder until the tab is selected.
                        HEAD_BUILT_COUNT.remove(ref[0]);
                        output.accept(new ItemStack(Items.PLAYER_HEAD), CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                        return;
                    }
                    // World-bound tabs (nearby, loaded) and the huge head tabs stay out of the vanilla search.
                    boolean inSearch = !searchable || IN_VANILLA_SEARCH.contains(id);
                    SafeOutput safe = new SafeOutput(output, inSearch ? CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS : CreativeModeTab.TabVisibility.PARENT_TAB_ONLY);
                    try {
                        contents.accept(params, safe);
                    } catch (RuntimeException e) {
                        InfinityItemEditor.LOGGER.warn("Creative tab {} failed to build: {}", id, e.toString());
                    }
                })
                .build();
        ref[0] = tab;
        SETTINGS.put(tab, setting);
        LoaderPlatform.registerCreativeTab(Identifier.fromNamespaceAndPath(InfinityItemEditor.MODID, id), tab);
        if (searchable) SEARCHABLE.add(tab);
        if (lazyWorld) {
            LAZY_ON_SELECT.add(tab);
            REBUILD_ON_SELECT.add(tab);
        } else if (mutable) {
            REBUILD_ON_SELECT.add(tab);
        }
        return tab;
    }

    public static boolean isDynamic(CreativeModeTab tab) {
        return LAZY_ON_SELECT.contains(tab) || REBUILD_ON_SELECT.contains(tab);
    }

    /** Tabs with their own search bar: the saved, nearby, block entity, hidden and head tabs. */
    public static boolean isSearchable(CreativeModeTab tab) {
        return tab != null && SEARCHABLE.contains(tab);
    }

    /** Rebuilds a lazy or world-dependent tab when selected. Static tabs are never rebuilt. */
    public static void rebuild(CreativeModeTab tab) {
        Minecraft mc = Minecraft.getInstance();
        if (tab == null || mc.level == null || mc.player == null) return;
        Heads.Category headCat = HEAD_TABS.get(tab);
        if (headCat != null) {
            int count = Heads.get(headCat).size();
            Integer prev = HEAD_BUILT_COUNT.get(tab);
            if (prev != null && prev == count && !tab.getDisplayItems().isEmpty()) {
                return;
            }
            HEAD_BUILT_COUNT.put(tab, count);
        } else if (!REBUILD_ON_SELECT.contains(tab)) {
            return;
        }
        CreativeModeTab prevBuilding = buildingOnSelect;
        buildingOnSelect = tab;
        try {
            boolean op = mc.options.operatorItemsTab().get();
            tab.buildContents(new CreativeModeTab.ItemDisplayParameters(mc.level.enabledFeatures(), op, mc.level.registryAccess()));
        } catch (RuntimeException e) {
            InfinityItemEditor.LOGGER.warn("Could not refresh a creative tab: {}", e.toString());
        } finally {
            buildingOnSelect = prevBuilding;
        }
    }
}
