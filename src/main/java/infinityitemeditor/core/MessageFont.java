package infinityitemeditor.core;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import infinityitemeditor.InfinityItemEditor;
import net.minecraft.client.Minecraft;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * The font and text effect for typed chat messages. Kept in ChatPrefix's chatprefix-message.json, along with settings
 * only it knows. While ChatPrefix 1.4 is installed it changes the messages itself.
 */
public final class MessageFont {
    /** The names are the ones ChatPrefix saves. */
    public enum Effect {
        NONE("Normal"), UPPER("UPPER CASE"), LOWER("lower case"), MOCKING("mOcKiNg"), LEET("L33t"), SPACED("S p a c e d"), BACKWARDS("Backwards");

        public final String title;

        Effect(String title) {
            this.title = title;
        }

        String apply(String text) {
            return switch (this) {
                case NONE, BACKWARDS -> text;
                case UPPER -> text.toUpperCase(Locale.ROOT);
                case LOWER -> text.toLowerCase(Locale.ROOT);
                case MOCKING -> {
                    StringBuilder out = new StringBuilder();
                    boolean upper = false;
                    for (int c : text.codePoints().toArray()) {
                        out.appendCodePoint(upper ? Character.toUpperCase(c) : Character.toLowerCase(c));
                        if (Character.isLetter(c)) upper = !upper;
                    }
                    yield out.toString();
                }
                case LEET -> {
                    StringBuilder out = new StringBuilder();
                    for (char c : text.toCharArray()) {
                        int at = "aeiostAEIOST".indexOf(c);
                        out.append(at < 0 ? c : "431057".charAt(at % 6));
                    }
                    yield out.toString();
                }
                case SPACED -> String.join(" ", text.codePoints().mapToObj(Character::toString).toList());
            };
        }
    }

    private static ChatFont font = ChatFont.NORMAL;
    private static Effect effect = Effect.NONE;
    private static boolean enabled = true;

    private MessageFont() {
    }

    public static ChatFont font() {
        return enabled ? font : ChatFont.NORMAL;
    }

    public static Effect effect() {
        return enabled ? effect : Effect.NONE;
    }

    private static JsonObject read(Path file) {
        try {
            if (Files.isRegularFile(file) && JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)) instanceof JsonObject json) return json;
        } catch (IOException | RuntimeException e) {
            InfinityItemEditor.LOGGER.warn("Could not read {}", file, e);
        }
        return new JsonObject();
    }

    private static <E extends Enum<E>> E value(JsonObject json, String key, E fallback) {
        try {
            return Enum.valueOf(fallback.getDeclaringClass(), json.get(key).getAsString());
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    static void load(Path file) {
        JsonObject json = read(file);
        font = value(json, "letters", ChatFont.NORMAL);
        effect = value(json, "effect", Effect.NONE);
        enabled = !json.has("enabled") || !json.get("enabled").isJsonPrimitive() || json.get("enabled").getAsBoolean();
    }

    static void save(Path file, ChatFont newFont, Effect newEffect) {
        // The rest is ChatPrefix's and stays.
        JsonObject json = read(file);
        json.addProperty("enabled", true);
        json.addProperty("letters", newFont.name());
        json.addProperty("effect", newEffect.name());
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(file, new GsonBuilder().setPrettyPrinting().create().toJson(json), StandardCharsets.UTF_8);
        } catch (IOException e) {
            InfinityItemEditor.LOGGER.warn("Could not save {}", file, e);
        }
        load(file);
    }

    /** The message as it's sent, in at most so many letters: without the font or as typed when it's too long. */
    static String apply(String message, int room) {
        if (font() == ChatFont.NORMAL && effect() == Effect.NONE) return message;
        for (ChatFont tried : new ChatFont[]{font(), ChatFont.NORMAL}) {
            String out = tried.apply(message, effect()::apply, effect() == Effect.BACKWARDS, MessageFont::isPlayer);
            if (out.length() <= room) return out;
        }
        return message;
    }

    /** Names of players here stay readable, so they still get pinged. */
    private static boolean isPlayer(String word) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getConnection() == null) return false;
        return mc.getConnection().getOnlinePlayers().stream().anyMatch(p -> p.getProfile().name().equalsIgnoreCase(word));
    }
}
