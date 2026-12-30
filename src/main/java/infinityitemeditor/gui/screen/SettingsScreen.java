package infinityitemeditor.gui.screen;

import infinityitemeditor.ClientEvents;
import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLook;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ScrollList;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.List;

/**
 * Every option of config/infinityitemeditor.json in one list, saved as soon as it changes.
 * Click a switch to flip it; numbers go up with a left click and down with a right click.
 */
public class SettingsScreen extends ParentScreen {
    /** One row: a section title (field null) or an option of {@link Config}. */
    private record Row(String label, @Nullable String field, String help, double min, double max, double step) {
        static Row section(String title) {
            return new Row(title, null, "", 0, 0, 0);
        }

        static Row flag(String field, String label, String help) {
            return new Row(label, field, help, 0, 0, 0);
        }

        static Row number(String field, String label, String help, double min, double max, double step) {
            return new Row(label, field, help, min, max, step);
        }
    }

    private static final List<Row> ROWS = List.of(
            Row.section("Chat"),
            Row.flag("potionHitLog", "Potion hit log", "Chat says who hit you with which potion or tipped arrow, and what it gave you."),
            Row.flag("chatColorBar", "Color bar & preview in chat", "Clickable color codes above the chat field, and how your message will look. Aa opens the prefix, nickname and tag editor."),
            Row.flag("chatOldCodes", "Send old & color codes", "For servers that don't read tags like <gradient>. TotalFreedom's chat reads both; tags leave more room."),
            Row.flag("chatTagsEverywhere", "Color tags in every command", "Turns tags into & codes in commands that only read those, such as /msg, /itemrename and /itemlore."),
            Row.flag("dedupeChat", "Hide repeated chat messages", "A message identical to the one before it is not shown again."),
            Row.section("World"),
            Row.flag("barriersVisible", "Show barriers, light blocks, structure voids", "Draws the invisible blocks as solid blocks. Also on the barrier key (B)."),
            Row.flag("barrierShowBarriers", "  Include barriers", "Shown while the invisible blocks are on."),
            Row.flag("barrierShowLightBlocks", "  Include light blocks", "Shown while the invisible blocks are on."),
            Row.flag("barrierShowStructureVoids", "  Include structure voids", "Shown while the invisible blocks are on."),
            Row.flag("invisibleEntitiesVisible", "Show invisible players & entities", "Draws them as fully visible, with their names, and shows the real name of disguised players (needs op if they disguised out of view)."),
            Row.flag("spectatorsVisible", "Show players in spectator mode", "Their heads, while you are in any game mode. Needs op, and you must have had them in view once since they joined."),
            Row.flag("forceNametags", "Force player nametags", "Shows names above players, named mobs and disguised players (op finds existing disguises). Within 64 blocks."),
            Row.flag("mobDescriptions", "Custom mob descriptions", "The description of a mob from the Custom Mobs tab, under its name, within 24 blocks. Only players with this mod see it."),
            Row.flag("revealDisguiseModels", "Reveal disguised player models", "Draws disguised players as themselves, only for you. Has its own key under Controls."),
            Row.flag("containerPeekEnabled", "Container peek", "Shows a looked-at container's items under the crosshair (needs op)."),
            Row.flag("playerNameplatesEnabled", "Player nameplates", "Extra nameplates from infinityitemeditor-data/players."),
            Row.flag("playerCapesEnabled", "Player capes", "Capes from infinityitemeditor-data/players."),
            Row.flag("spectrumShieldEnabled", "Rainbow shields", "Shields named Spectrum, Creative or Chroma cycle their colors."),
            Row.section("Items & tooltips"),
            Row.flag("containerTooltipPreview", "Container contents in tooltips", "Shulker boxes and other containers show their items when hovered."),
            Row.flag("mapTooltipPreview", "Map pictures in tooltips", "Filled maps show their picture when hovered, once your game has received it."),
            Row.flag("shulkerColorInPreview", "Shulker color in previews", "The contents preview takes the shulker box's color."),
            Row.flag("styledTooltips", "Styled tooltips", "Tooltips use the editor style's colors."),
            Row.flag("fitTooltips", "Fit long tooltips on screen", "Tall tooltips go in columns. Enchantment descriptions then show with Shift, and equal sign sides once."),
            Row.flag("anyItemInArmorSlots", "Any item in armor slots", "Lets any item go in the armor slots in creative."),
            Row.section("Text"),
            Row.flag("chatRevealObfuscated", "Reveal scrambled (&k) text", "Shows obfuscated text plainly everywhere: chat, tab list, name tags, titles, items, signs. Also on the reveal key (I)."),
            Row.flag("signEditor", "Sign editor", "Signs open in an editor with colors, gradients and a big preview."),
            Row.flag("allowSectionSign", "Type § in text fields", "The section sign can be typed in text fields."),
            Row.flag("showSectionSigns", "Show stray § signs", "A section sign that starts no valid code is drawn."),
            Row.flag("keepFormattingCodes", "Keep formatting codes", "Formatting codes are never stripped from text."),
            Row.flag("colorHelperOnVanillaScreens", "Color palette on vanilla screens", "Color code palette on sign, book, world and server name screens."),
            Row.section("Editor"),
            Row.flag("dummyPreview", "3D preview panel", "The 3D dummy beside every item editor."),
            Row.flag("mainLivePane", "Live NBT / tooltip pane", "The live pane under the main editor's left column."),
            Row.flag("hideInapplicableEditors", "Hide editors the item doesn't use", "Hidden instead of dimmed."),
            Row.section("Multiplayer"),
            Row.flag("serverGuard", "Server guard", "Keeps you under anti-cheat limits: caps your speed and throttles what the editor sends."),
            Row.number("serverGuardMaxSpeed", "Server guard speed cap (blocks/s)", "Your horizontal speed cap on multiplayer.", 10, 95, 5),
            Row.section("Creative tabs (apply when the creative inventory is reopened)"),
            Row.flag("creativeLook", "Creative inventory", "Compact (every tab on one page) in Minecraft's look or the editor's, or the game's original menu, with or without the Edit, Save, Undo, Lock and delete buttons."),
            Row.flag("hideSavedHotbarsTab", "Hide the Saved Hotbars tab", "Leaves it out of the compact creative inventory. The keys to save and load hotbars still work."),
            Row.flag("headTabsEnabled", "Head collection tabs", "The minecraft-heads.com head tabs (needs your API key below)."),
            Row.flag("nearbyBlocksTabEnabled", "Nearby Blocks tab", "Every block around you, with its data."),
            Row.number("nearbyBlocksTabRadius", "Nearby Blocks radius", "How far the Nearby Blocks tab looks.", 1, 128, 4),
            Row.flag("nearbyBlocksTabMultipleStacks", "Nearby Blocks: several stacks", "Blocks found often get more than one stack."),
            Row.flag("loadedBlockEntitiesTabEnabled", "Loaded TEs tab", "Every loaded block entity, with its data."),
            Row.flag("nearbyPlayersTabEnabled", "Nearby Players tab", "What nearby players hold and wear (all of it with op)."),
            Row.flag("variantsTabEnabled", "Variants tab", "Every mob variant as a bucket or spawn egg."),
            Row.flag("sulfurCubesTabEnabled", "Sulfur Cubes tab", "Every sulfur item, archetype, and absorbed-block sulfur cube."),
            Row.flag("savedItemsTabEnabled", "Saved Items tab", "Items saved with the save key (K)."),
            Row.flag("hiddenItemsTabEnabled", "Hidden Items tab", "Items survival never gives."),
            Row.flag("presetsTabEnabled", "Presets tab", "Ready-made items."),
            Row.flag("armorTrimsTabEnabled", "Armor Trims tab", "Every trim on every armor. The editor's trim screen does this too."),
            Row.flag("bannersTabEnabled", "Banners tab", "Every pattern on banners and shields. The editor's banner screen does this too."),
            Row.flag("fireworksTabEnabled", "Fireworks tab", "Preset stars, rockets and grand finales. The editor's firework screen makes them too."),
            Row.flag("voidTabEnabled", "Void tab", "Auto-collects custom items seen in chat hovers and on nearby players/mobs."),
            Row.flag("voidMergeColors", "Void: one of each color", "Leather armor, shields and banners that differ only in color are kept once. Wear never counts."),
            Row.flag("voidHideOrdinary", "Void: only special items", "Leaves out what anyone can make: enchantments up to level 5, trims, dyes, plain potions, maps, anvil names."),
            Row.flag("voidTabHideHeads","Void: hide player heads", "Skip player heads when recording into the Void tab."),
            Row.flag("voidAddNotification", "Void: toast notification", "Show an actionbar message when a new item enters the Void tab."),
            Row.number("voidMaxEntries", "Void: items kept", "How many Void items are kept, newest first (older ones drop off).", 128, 20000, 256),
            Row.flag("voidImportRe", "Void: import from Infinity Item Editor Re", "Once, in a world, copies .minecraft/infinity-data/void into the Void tab. The button below runs it again."),
            Row.flag("updateTabsEnabled", "Update Aquatic / Village & Pillage tabs", "The original mod's update tabs.")
    );

    private ScrollList<Row> list;
    private @Nullable Row hovered;
    private EditBox apiKey;

    public SettingsScreen(@Nullable Screen parent) {
        super(Component.translatable("gui.settings"), parent);
    }

    @Override
    protected void init() {
        int w = Math.min(360, width - 20);
        int x = (width - w) / 2;
        list = add(new ScrollList<>(x, 22, w, height - 22 - 76, 14, (g, row, i, rx, ry, rw, rh, isHovered, mx, my) -> {
            if (row.field() == null) {
                g.text(font, Component.literal(row.label()).withStyle(ChatFormatting.BOLD), rx + 2, ry + 3, StyleManager.get().accentColor());
                return;
            }
            if (isHovered) {
                g.fill(rx, ry, rx + rw, ry + rh, 0x40FFFFFF);
                hovered = row;
            }
            g.text(font, row.label(), rx + 10, ry + 3, 0xFFFFFFFF);
            Component value = valueText(row);
            g.text(font, value, rx + rw - 8 - font.width(value), ry + 3, 0xFFFFFFFF);
        }, (row, i, event, lx) -> change(row, event.button() == 1 ? -1 : 1)));
        list.setEntries(ROWS);

        int y = height - 50;
        apiKey = add(new EditBox(font, x + 130, y, w - 130, 18, Component.translatable("gui.settings.apikey")));
        apiKey.setMaxLength(256);
        apiKey.setValue(Config.get().headApiKey);
        apiKey.setResponder(text -> {
            Config.get().headApiKey = text.trim();
            Config.save();
        });
        backButton(width / 2 - 50, height - 26, 100);
        add(StyledButton.of(width / 2 + 56, height - 26, Math.min(150, width / 2 - 60), 20, Component.literal("Import RE Void"), this::importReVoid)
                .tooltip(Component.literal("Copies the Void items of Infinity Item Editor Re (.minecraft/infinity-data/void) into the Void tab.")));
    }

    private void importReVoid() {
        if (minecraft.level == null) {
            showError("Join a world first: items with enchantments and other data-driven parts need its registries.");
            return;
        }
        if (!java.nio.file.Files.isDirectory(infinityitemeditor.collection.VoidItems.reVoidDir())) {
            showError("No Infinity Item Editor Re void found at " + infinityitemeditor.collection.VoidItems.reVoidDir());
            return;
        }
        infinityitemeditor.collection.VoidItems.ImportResult r = infinityitemeditor.collection.VoidItems.importInfinityRe();
        showOk(Component.literal("RE Void: " + r.added() + " added, " + r.duplicates() + " already there"
                + (r.failed() > 0 ? ", " + r.failed() + " unreadable" : "") + " (reopen the creative inventory)"));
    }

    private static @Nullable Field field(Row row) {
        try {
            return Config.class.getField(row.field());
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    private static Component valueText(Row row) {
        Field f = field(row);
        if (f == null) return Component.literal("?");
        try {
            if (f.getType() == boolean.class) {
                return f.getBoolean(Config.get())
                        ? Component.translatable("gui.toggle.on").withStyle(ChatFormatting.GREEN)
                        : Component.translatable("gui.toggle.off").withStyle(ChatFormatting.RED);
            }
            if (f.getType() == CreativeLook.class) {
                return Component.translatable(Config.get().creativeLook.translationKey()).withStyle(ChatFormatting.AQUA);
            }
            double v = f.getType() == int.class ? f.getInt(Config.get()) : f.getDouble(Config.get());
            return Component.literal("< " + (v == Math.floor(v) ? String.valueOf((long) v) : String.valueOf(v)) + " >").withStyle(ChatFormatting.AQUA);
        } catch (IllegalAccessException e) {
            return Component.literal("?");
        }
    }

    private void change(Row row, int direction) {
        Field f = field(row);
        if (f == null) return;
        try {
            if (f.getType() == boolean.class) {
                if (row.field().equals("barriersVisible")) {
                    // Also re-draws the blocks in view.
                    if (minecraft.player != null) ClientEvents.toggleBarriers(minecraft);
                    else f.setBoolean(Config.get(), !f.getBoolean(Config.get()));
                } else {
                    f.setBoolean(Config.get(), !f.getBoolean(Config.get()));
                    if (row.field().startsWith("barrierShow")) ClientEvents.redrawBlocks(minecraft);
                }
            } else if (f.getType() == CreativeLook.class) {
                CreativeLook[] looks = CreativeLook.values();
                Config.get().creativeLook = looks[Math.floorMod(Config.get().creativeLook.ordinal() + direction, looks.length)];
            } else if (f.getType() == int.class) {
                int v = (int) Math.max(row.min(), Math.min(row.max(), f.getInt(Config.get()) + direction * row.step()));
                f.setInt(Config.get(), v);
            } else if (f.getType() == double.class) {
                double v = Math.max(row.min(), Math.min(row.max(), f.getDouble(Config.get()) + direction * row.step()));
                f.setDouble(Config.get(), v);
            }
            Config.save();
        } catch (IllegalAccessException ignored) {
        }
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        int w = Math.min(360, width - 20);
        int x = (width - w) / 2;
        g.text(font, Component.translatable("gui.settings.apikey"), x, height - 45, 0xFFFFFFFF);
        Row help = list.isMouseOver(mouseX, mouseY) ? hovered : null;
        Component line = help != null
                ? Component.literal(help.help() + (help.max() > 0 ? "  (left click: up, right click: down)" : ""))
                : Component.translatable("gui.settings.help");
        g.text(font, line, x, height - 64, StyleManager.get().mutedColor());
        hovered = null;
    }
}
