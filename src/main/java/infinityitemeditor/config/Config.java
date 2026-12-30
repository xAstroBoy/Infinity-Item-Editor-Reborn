package infinityitemeditor.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.LoaderPlatform;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Client config, stored as JSON in config/infinityitemeditor.json.
 * Every field has a default, so a missing or broken file never stops the game.
 */
public class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    public static final String DEFAULT_HEAD_API_BASE = "https://minecraft-heads.com";
    /** Approved minecraft-heads.com v2 API key bundled for Infinity Item Editor Reborn releases. */
    public static final String DEFAULT_HEAD_API_KEY = "AX9QRxXJ+FAPnH4nN3pqSmup/LahUlrOqlNG448soId0ijkZSdfgriyDX5ymcybrslC/yQ0KbSsPqn3JrJllBw==";
    public static final String DEFAULT_HEAD_APP_UUID = "538e97d7-c0bc-4960-a26f-38fc465e97e5";
    private static Config instance = new Config();

    // Creative tabs
    public boolean headTabsEnabled = false;
    public boolean nearbyBlocksTabEnabled = true;
    public int nearbyBlocksTabRadius = 16;
    public boolean loadedBlockEntitiesTabEnabled = true;
    /** Items of nearby players: what they hold and wear, or (with op) their whole inventory. */
    public boolean nearbyPlayersTabEnabled = true;
    /** Shows a looked-at container's items under the crosshair (asks the server; needs op). */
    public boolean containerPeekEnabled = true;
    /** Every mob variant as a bucket or spawn egg (blue axolotls, cat breeds, named tropical fish...). */
    public boolean variantsTabEnabled = true;
    /** Dedicated Sulfur Cubes tab: every sulfur item, archetype, and absorbed block variant. */
    public boolean sulfurCubesTabEnabled = true;
    public boolean savedItemsTabEnabled = true;
    public boolean hiddenItemsTabEnabled = true;
    public boolean presetsTabEnabled = true;
    /** Off: the editor's own trim, banner and firework screens do the same on any item. */
    public boolean armorTrimsTabEnabled = false;
    public boolean bannersTabEnabled = false;
    public boolean fireworksTabEnabled = false;
    /** Passively collects custom items seen in chat hovers & nearby entities into a Void tab. */
    public boolean voidTabEnabled = true;
    public boolean voidTabHideHeads = false;
    public boolean voidAddNotification = false;
    /** Scoreboard team of each glow color on your server; %s is the color code (0-9, a-f). Edit it in the config file. */
    public String glowTeamPattern = "LD_Color_%s";
    /** How many Void items are kept (newest first); older ones are dropped. */
    public int voidMaxEntries = 4096;
    /** Once, in a world, copies the Void of Infinity Item Editor Re (.minecraft/infinity-data/void) into this one. */
    public boolean voidImportRe = true;
    /** The original's "Update Aquatic" and "Village & Pillage" item tabs. */
    public boolean updateTabsEnabled = true;
    /**
     * Blocks found more than a stack's worth of times get more than one stack. Vanilla tabs
     * cannot hold two identical stacks, so each extra stack carries a small custom_data marker
     * ("infinityitemeditor_stack").
     */
    public boolean nearbyBlocksTabMultipleStacks = false;

    /** Which creative inventory opens: the game's original, with or without the editor's buttons, or the compact one in either look. */
    public infinityitemeditor.creative.CreativeLook creativeLook = infinityitemeditor.creative.CreativeLook.ORIGINAL;
    /** Leaves the game's Saved Hotbars tab out of the compact creative inventory; its keys still work. */
    public boolean hideSavedHotbarsTab = false;
    /** Player inventory slots (0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand) whose items can't be moved or deleted. */
    public java.util.List<Integer> lockedSlots = new java.util.ArrayList<>();

    // Features
    public boolean anyItemInArmorSlots = true;
    public boolean containerTooltipPreview = true;
    /** Filled maps show their picture in the tooltip. */
    public boolean mapTooltipPreview = true;
    public boolean shulkerColorInPreview = true;
    /** The section sign can be typed in text fields (the original's chat character mixin). */
    public boolean allowSectionSign = true;
    /** A section sign that starts no valid code is drawn (the original's TextProcessingMixin). */
    public boolean showSectionSigns = true;
    /** Formatting codes are never stripped from text (the original's TextFormattingMixin). */
    public boolean keepFormattingCodes = true;
    /** Color code palette on sign, book, world name and server name screens. */
    public boolean colorHelperOnVanillaScreens = true;
    /** Signs open in the mod's editor instead of the game's. */
    public boolean signEditor = true;
    /** Rainbow banner patterns on shields named "Spectrum", "Creative" or "Chroma". */
    public boolean spectrumShieldEnabled = true;
    /** Minecraft Heads API v2 server. The mod keeps its cache if the service is unreachable. */
    public String headApiBase = DEFAULT_HEAD_API_BASE;
    /** Your personal key from minecraft-heads.com (sent as the api-key header). */
    public String headApiKey = DEFAULT_HEAD_API_KEY;
    /** The UUID of the app registered on minecraft-heads.com, sent as app_uuid. */
    public String headAppUuid = DEFAULT_HEAD_APP_UUID;
    /** Barriers, light blocks and structure voids drawn as solid blocks. Toggled with the barrier key. */
    public boolean barriersVisible = false;
    /** Which invisible blocks the barrier toggle shows. */
    public boolean barrierShowBarriers = true;
    public boolean barrierShowLightBlocks = true;
    public boolean barrierShowStructureVoids = true;
    /** Invisible players, armor stands, item frames, and mobs drawn fully visible on the client. */
    public boolean invisibleEntitiesVisible = false;
    /** The heads of players in spectator mode, while in any game mode (needs op). */
    public boolean spectatorsVisible = false;
    /** Always draws names above players and named mobs, even when the server hides name tags. */
    public boolean forceNametags = false;
    /** The description of a mob from the Custom Mobs tab, under its name. */
    public boolean mobDescriptions = true;
    /** Draws disguised players with their own model instead of the disguise. */
    public boolean revealDisguiseModels = false;
    /** Nameplates from infinityitemeditor-data/players/&lt;uuid&gt;.json under player names. */
    public boolean playerNameplatesEnabled = true;
    /** Hides a chat message that is identical to the one before it (the original's chat handler). */
    public boolean dedupeChat = false;
    /** Scrambled (obfuscated, §k) text is shown plainly everywhere, not only in chat. Toggled with the reveal key. */
    public boolean chatRevealObfuscated = false;
    /** Items in the Void that differ only in color count as the same: leather, shields and banners. */
    public boolean voidMergeColors = true;
    /** Leaves things anyone can make out of the Void: normal enchantments, trims, dyes, plain potions, anvil names. */
    public boolean voidHideOrdinary = true;
    /** Colors saved with the star in the text tools, as #RRGGBB, newest first. */
    public java.util.List<String> favoriteColors = new java.util.ArrayList<>();
    /** The game's or a mod's font for typed chat messages, which only players with this mod see. Empty for none. */
    public String chatGameFont = "";
    /** The same for the nickname and the tag. */
    public String nickGameFont = "", tagGameFont = "";
    /** Color codes and a preview of the message on the chat screen. */
    public boolean chatColorBar = true;
    /** Sends styled messages as {@code &} codes instead of tags, for servers that only read those. */
    public boolean chatOldCodes = false;
    /** Turns tags in other plugins' commands (/msg, /itemrename...) into {@code &} codes, as they don't read tags. */
    public boolean chatTagsEverywhere = true;
    /** Chat says who hit you with which potion (or tipped arrow) and what effect it gave you. */
    public boolean potionHitLog = true;
    /** Tooltips use the editor style's colors when a non-vanilla style is active. */
    public boolean styledTooltips = true;
    /** Long tooltips are shortened, and laid out in columns when they are taller than the screen. */
    public boolean fitTooltips = true;
    /** Capes from infinityitemeditor-data/players/&lt;uuid&gt;.json (the original's PlayerLayer, revived). */
    public boolean playerCapesEnabled = true;

    /**
     * Hides the main editor's entries that the item does not normally use, as the 1.16 editor
     * did. Off by default: they are dimmed instead, since any data can go on any item.
     */
    public boolean hideInapplicableEditors = false;
    /** The live NBT / tooltip pane under the main editor's left column. */
    public boolean mainLivePane = true;

    /**
     * On multiplayer, keeps you under anti-cheat limits (TotalFreedom bans past 100 blocks a
     * second): caps your horizontal speed and throttles the commands and drops the editor sends.
     */
    public boolean serverGuard = true;
    /** The speed cap in blocks a second (10-95). */
    public double serverGuardMaxSpeed = 70;

    /** The 3D dummy panel beside every item editor. */
    public boolean dummyPreview = true;

    // Internal - remembered UI state
    public boolean dummyCollapsed = false;
    /** Where the dummy panel was dragged to; -1 is the default spot (top right). */
    public int dummyX = -1;
    public int dummyY = -1;
    /** What the 3D panel shows: 0 auto (the placed entity, armor on a stand, else the item), 1 the item, 2 an armor stand. */
    public int dummyMode = 0;
    public int mainLeftTab = 0;
    public int mainRightTab = 0;
    public int activeStyle = 0;

    public static Config get() {
        return instance;
    }

    private static Path path() {
        return LoaderPlatform.configDir().resolve(InfinityItemEditor.MODID + ".json");
    }

    public static void load() {
        Path path = path();
        if (Files.exists(path)) {
            try (Reader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
                Config loaded = GSON.fromJson(reader, Config.class);
                if (loaded != null) instance = loaded;
            } catch (Exception e) {
                InfinityItemEditor.LOGGER.warn("Could not read config {}, using defaults", path, e);
            }
        }
        instance.sanitize();
        save();
    }

    public static void save() {
        Path path = path();
        try {
            Files.createDirectories(path.getParent());
            try (Writer writer = Files.newBufferedWriter(path, StandardCharsets.UTF_8)) {
                GSON.toJson(instance, writer);
            }
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Could not save config {}", path, e);
        }
    }

    private void sanitize() {
        nearbyBlocksTabRadius = Math.max(1, Math.min(128, nearbyBlocksTabRadius));
        mainLeftTab = Math.max(0, Math.min(2, mainLeftTab));
        mainRightTab = Math.max(0, Math.min(2, mainRightTab));
        activeStyle = Math.max(0, activeStyle);
        if (favoriteColors == null) favoriteColors = new java.util.ArrayList<>();
        favoriteColors.removeIf(c -> c == null || !c.matches("#[0-9A-Fa-f]{6}"));
        if (creativeLook == null) creativeLook = infinityitemeditor.creative.CreativeLook.ORIGINAL;
        if (lockedSlots == null) lockedSlots = new java.util.ArrayList<>();
        lockedSlots.removeIf(s -> s == null || s < 0 || s > 40);
        if (!(serverGuardMaxSpeed >= 10)) serverGuardMaxSpeed = 10;
        serverGuardMaxSpeed = Math.min(95, serverGuardMaxSpeed);
        if (headApiBase == null || headApiBase.isBlank()) headApiBase = DEFAULT_HEAD_API_BASE;
        while (headApiBase.endsWith("/")) headApiBase = headApiBase.substring(0, headApiBase.length() - 1);
        if (headApiKey == null || headApiKey.isBlank()) headApiKey = DEFAULT_HEAD_API_KEY;
        // Configs written before the UUID was known saved it empty: fill in the default.
        if (headAppUuid == null || headAppUuid.isBlank()) headAppUuid = DEFAULT_HEAD_APP_UUID;
        headApiKey = headApiKey.trim();
        headAppUuid = headAppUuid.trim();
    }
}
