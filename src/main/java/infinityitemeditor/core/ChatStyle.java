package infinityitemeditor.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.config.Config;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * The chat prefix, nickname and tag. Kept in ChatPrefix's own chatprefix.json, so both mods share them. While
 * ChatPrefix is installed it adds the prefix itself, and this only edits its settings.
 */
public final class ChatStyle {
    public static final String MESSAGE = "{msg}";
    public static final int MAX_MESSAGE = 256;
    /** TotalFreedomMod's limits, counting only the letters you can see. */
    public static final int MAX_NICK = 30, MAX_TAG = 20;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final @Nullable Class<?> CHAT_PREFIX = findChatPrefix();
    private static @Nullable ChatStyle instance;

    public String prefix = "";
    public boolean enabled = true;
    /** A space between the prefix and the message. */
    public boolean space;
    public String nick = "";
    public String tag = "";
    /** Keeps the tag after leaving (/tag set -s). */
    public boolean tagSaved;

    private ChatStyle() {
    }

    private static @Nullable Class<?> findChatPrefix() {
        try {
            return Class.forName("com.example.chatprefix.PrefixConfig");
        } catch (ClassNotFoundException | LinkageError e) {
            return null;
        }
    }

    private static Path file() {
        return LoaderPlatform.configDir().resolve("chatprefix.json");
    }

    public static ChatStyle get() {
        if (instance == null) reload();
        return instance;
    }

    /** Reads the file again, as /chatprefix may have changed it. */
    public static void reload() {
        ChatStyle loaded = null;
        try {
            if (Files.isRegularFile(file())) loaded = GSON.fromJson(Files.readString(file(), StandardCharsets.UTF_8), ChatStyle.class);
        } catch (IOException | RuntimeException e) {
            InfinityItemEditor.LOGGER.warn("Could not read chatprefix.json", e);
        }
        if (loaded == null) loaded = new ChatStyle();
        if (loaded.prefix == null) loaded.prefix = "";
        if (loaded.nick == null) loaded.nick = "";
        if (loaded.tag == null) loaded.tag = "";
        instance = loaded;
        MessageFont.load(messageFile());
    }

    public void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(this), StandardCharsets.UTF_8);
            if (CHAT_PREFIX != null) CHAT_PREFIX.getMethod("load", Path.class).invoke(null, LoaderPlatform.configDir());
        } catch (IOException | ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not save chatprefix.json", e);
        }
    }

    /** The message being sent goes out exactly as typed. */
    private static boolean plain;

    /** Letters for a whole message, without what the game's font takes of it. */
    private static int limit() {
        return MAX_MESSAGE - GameFonts.room();
    }

    /** The finished message with a smooth rainbow and the game's font on it. */
    public static String withFont(String message) {
        return plain ? message : GameFonts.mark(MiniText.smoothRainbow(message, limit()));
    }

    /** What to send for a typed message. */
    public static String outgoing(String message) {
        plain = asTyped(message);
        if (CHAT_PREFIX == null) return get().preview(message);
        if (!oldCodes()) return STYLED != null ? message : styled(message, get().room());
        // ChatPrefix can't write & codes, so it's kept out of this one message.
        try {
            if (!jarPaused) {
                ChatStyle now = new ChatStyle();
                now.prefix = String.valueOf(CHAT_PREFIX.getField("prefix").get(null));
                now.space = CHAT_PREFIX.getField("space").getBoolean(null);
                now.enabled = CHAT_PREFIX.getField("enabled").getBoolean(null);
                if (now.enabled) {
                    CHAT_PREFIX.getField("enabled").setBoolean(null, false);
                    jarPaused = true;
                }
                paused = now;
            }
            if (asTyped(message)) return message;
            message = styled(message, limit());
            if (STYLED != null) CHAT_PREFIX.getField("skipStyle").setBoolean(null, true);
            return paused.apply(message);
        } catch (ReflectiveOperationException e) {
            return message;
        }
    }

    /** ChatPrefix's font, color and effects for messages, which it has since 1.4. */
    private static final java.lang.reflect.@Nullable Method STYLED = findStyled();

    private static java.lang.reflect.@Nullable Method findStyled() {
        try {
            return CHAT_PREFIX == null ? null : CHAT_PREFIX.getMethod("styled", String.class, int.class);
        } catch (NoSuchMethodException e) {
            return null;
        }
    }

    private static boolean asTyped(String message) {
        return (CHAT_PREFIX == null || STYLED != null) && message.startsWith("\\\\") && message.length() > 2;
    }

    private static Path messageFile() {
        return LoaderPlatform.configDir().resolve("chatprefix-message.json");
    }

    /** Sets the font and effect of messages, right away. */
    public static void setMessageFont(ChatFont font, MessageFont.Effect effect) {
        MessageFont.save(messageFile(), font, effect);
        if (STYLED == null) return;
        try {
            CHAT_PREFIX.getMethod("load", Path.class).invoke(null, LoaderPlatform.configDir());
        } catch (ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not give ChatPrefix the font", e);
        }
    }

    private static String styled(String message, int room) {
        if (STYLED == null) return MessageFont.apply(message, room);
        try {
            return (String) STYLED.invoke(null, message, room);
        } catch (ReflectiveOperationException e) {
            return message;
        }
    }

    /** How a typed message will arrive. */
    public String preview(String message) {
        return asTyped(message) ? message.substring(2) : MiniText.smoothRainbow(apply(styled(message, oldCodes() ? limit() : room())), limit());
    }

    private static boolean jarPaused;
    private static ChatStyle paused;

    /** Called every client tick, after any message has gone out. */
    public static void tick() {
        if (!jarPaused) return;
        jarPaused = false;
        try {
            CHAT_PREFIX.getField("enabled").setBoolean(null, true);
            if (STYLED != null) CHAT_PREFIX.getField("skipStyle").setBoolean(null, false);
        } catch (ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not turn ChatPrefix back on", e);
        }
    }

    private static boolean oldCodes() {
        return Config.get().chatOldCodes;
    }

    /** The message with the prefix on it, or without if it wouldn't fit. */
    public String apply(String message) {
        String full = message;
        if (enabled && !prefix.isEmpty()) {
            int at = prefix.indexOf(MESSAGE);
            full = at < 0 ? prefix + (space ? " " : "") + message
                    : prefix.substring(0, at) + message + prefix.substring(at + MESSAGE.length()).replace(MESSAGE, "");
        }
        if (oldCodes()) return inCodes(full, message, limit());
        return full.length() > MAX_MESSAGE ? message : full;
    }

    private static String inCodes(String text, String fallback) {
        return inCodes(text, fallback, MAX_MESSAGE);
    }

    /** With tags written as & codes, or the fallback if it can't be made to fit. */
    private static String inCodes(String text, String fallback, int max) {
        if (!MiniText.hasTags(text) && text.length() <= max) return text;
        String codes = MiniText.toCodes(MiniText.parse(MiniText.smoothRainbow(text, Integer.MAX_VALUE)), max);
        return codes == null ? fallback : codes;
    }

    /** Commands of other plugins, which show tags as text. TotalFreedomMod's own read them. */
    private static final Set<String> OTHER_PLUGINS = Set.of("msg", "tell", "w", "whisper", "m", "t", "pm", "emsg", "r", "reply", "er", "ereply",
            "mail", "me", "ii", "ie", "itemedit", "itemrename", "rename", "itemname", "itemlore", "lore", "setlore", "editsign", "signedit", "holo", "hologram");

    /** TotalFreedomMod's commands that show the text after them with its colors. */
    private static final Set<String> COLORED = Set.of("adminchat", "o", "ac", "nickname", "nick", "nicknyan", "tag", "say", "rawsay", "gchat", "report");

    private static String name(String command) {
        String name = command.split(" ", 2)[0].toLowerCase(Locale.ROOT);
        return name.substring(name.indexOf(':') + 1);
    }

    public static boolean isOtherPlugin(String command) {
        return OTHER_PLUGINS.contains(name(command));
    }

    /** What to send for a command, without the slash. Tags become & codes where they wouldn't work. */
    public static String outgoingCommand(String command) {
        if (COLORED.contains(name(command))) return MiniText.smoothRainbow(command, MAX_MESSAGE);
        if (!Config.get().chatTagsEverywhere || !isOtherPlugin(command) || !MiniText.hasTags(command)) return command;
        return inCodes(command, command);
    }

    /** A nickname or tag command in the chosen format, with one of the game's fonts on the name or tag. */
    public static String formatted(String command, String value, @Nullable Identifier font) {
        int max = MAX_MESSAGE - (font == null ? 0 : GameFonts.LENGTH);
        String full = MiniText.smoothRainbow(command + value, max);
        if (oldCodes()) full = inCodes(full, full, max);
        // Its color has to arrive as it is, so it's put on last.
        return font == null ? full : command + GameFonts.mark(full.substring(command.length()), font);
    }

    /** Letters left for a message. */
    public int room() {
        return !enabled || prefix.isEmpty() ? limit()
                : limit() - prefix.replace(MESSAGE, "").length() - (space && !prefix.contains(MESSAGE) ? 1 : 0);
    }
}
