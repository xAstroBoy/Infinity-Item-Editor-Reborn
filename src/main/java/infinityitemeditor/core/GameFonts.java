package infinityitemeditor.core;

import infinityitemeditor.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.contents.PlainTextContents;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.FileToIdConverter;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The game's fonts and those of mods and resource packs, also for chat. Servers take fonts out of chat but keep exact
 * colors, so a message starts with an invisible letter whose color tells the font. Players with this mod see the
 * font if they have it, all others see normal letters.
 */
public final class GameFonts {
    /** The game's own fonts, which every player has. The normal one is first. */
    public static final List<String> OWN = List.of("default", "uniform", "alt", "illageralt");
    /** A letter without width or looks. One with a font's color starts the font, one without ends it. */
    private static final char MARK = '\u200C';
    /** What a font takes of a message's room. */
    static final int LENGTH = "&#RRGGBB".length() + 1 + "&r".length() + 1;

    private static Map<Integer, Identifier> known = Map.of();
    private static long knownAt;

    private GameFonts() {
    }

    /** The game's fonts, then those of resource packs and mods. */
    public static List<Identifier> all() {
        List<Identifier> all = new ArrayList<>();
        for (String name : OWN) all.add(Identifier.withDefaultNamespace(name));
        FileToIdConverter files = FileToIdConverter.json("font");
        files.listMatchingResources(Minecraft.getInstance().getResourceManager()).keySet().stream().map(files::fileToId)
                // Only parts of other fonts.
                .filter(id -> !id.getPath().startsWith("include/") && !all.contains(id)).sorted().toList().forEach(all::add);
        return all;
    }

    /** The fonts to write with, without the normal one. Some mods have fonts with only icons. */
    public static List<Identifier> withLetters(Font font) {
        return all().stream().skip(1).filter(id -> {
            // Letters a font doesn't have are all the same box.
            long widths = "ilmtw".chars().map(c -> font.width(in(Character.toString(c), id))).distinct().count();
            return widths > 1;
        }).toList();
    }

    public static Component in(String text, Identifier font) {
        return Component.literal(text).withStyle(s -> s.withFont(new FontDescription.Resource(font)));
    }

    /** A name to show for it: "Menu title" for punchy:menu_title. */
    public static Component title(Identifier font) {
        if (font.getNamespace().equals("minecraft") && OWN.contains(font.getPath())) return Component.translatable("gui.style.font." + font.getPath());
        String name = font.getPath().substring(font.getPath().lastIndexOf('/') + 1).replace('_', ' ').replace('-', ' ').strip();
        return Component.literal(name.isEmpty() ? font.toString() : Character.toUpperCase(name.charAt(0)) + name.substring(1));
    }

    // ---------------------------------------------------------------- chat

    /** The font for typed chat messages, or null. */
    public static @Nullable Identifier chat() {
        return parse(Config.get().chatGameFont);
    }

    /** A font as it's kept in the config, or null for none. */
    public static @Nullable Identifier parse(@Nullable String id) {
        return id == null || id.isEmpty() ? null : Identifier.tryParse(id);
    }

    public static void setChat(@Nullable Identifier font) {
        String id = font == null ? "" : font.toString();
        if (id.equals(Config.get().chatGameFont)) return;
        Config.get().chatGameFont = id;
        Config.save();
    }

    /** Room for the font in a message. */
    static int room() {
        return chat() == null ? 0 : LENGTH;
    }

    /** The message with its font on it, if there's room for it. */
    public static String mark(String message) {
        Identifier font = chat();
        return font == null || message.length() + LENGTH > ChatStyle.MAX_MESSAGE ? message : mark(message, font);
    }

    /** What a font counts for where only visible letters do. */
    public static final int MARKS = 2;

    /** Text with a font on it. */
    public static String mark(String message, Identifier font) {
        return "&" + MiniText.hex(color(font)) + MARK + "&r" + message + MARK;
    }

    /** The color that stands for a font. The same for everyone, so this can't change. */
    static int color(Identifier font) {
        return font.toString().hashCode() * 0x9E3779B1 >>> 8;
    }

    /** A chat message with the fonts it says it has. */
    public static Component show(Component message) {
        if (message.getString().indexOf(MARK) < 0) return message;
        long now = System.currentTimeMillis();
        // Resource packs can change, and reading the list takes a moment.
        if (now - knownAt > 10_000) {
            Map<Integer, Identifier> fonts = new HashMap<>();
            for (Identifier id : all()) fonts.put(color(id), id);
            known = fonts;
            knownAt = now;
        }
        return show(message, known);
    }

    static Component show(Component message, Map<Integer, Identifier> fonts) {
        return new Reader(fonts).read(message, Style.EMPTY);
    }

    /** Goes through a message in reading order, with the font it's in. */
    private static final class Reader {
        private final Map<Integer, Identifier> fonts;
        private @Nullable FontDescription font;

        Reader(Map<Integer, Identifier> fonts) {
            this.fonts = fonts;
        }

        Component read(Component part, Style parent) {
            Style style = part.getStyle().applyTo(parent);
            MutableComponent out;
            if (part.getContents() instanceof PlainTextContents plain) {
                out = text(plain.text(), style);
            } else if (part.getContents() instanceof TranslatableContents translated) {
                Object[] args = translated.getArgs().clone();
                for (int i = 0; i < args.length; i++) {
                    if (args[i] instanceof Component arg) args[i] = read(arg, style);
                    else if (args[i] instanceof String s && s.indexOf(MARK) >= 0) args[i] = text(s, style);
                }
                out = MutableComponent.create(new TranslatableContents(translated.getKey(), translated.getFallback(), args));
            } else {
                out = MutableComponent.create(part.getContents());
            }
            out.setStyle(part.getStyle());
            for (Component sibling : part.getSiblings()) out.append(read(sibling, style));
            return out;
        }

        private MutableComponent text(String text, Style style) {
            if (font == null && text.indexOf(MARK) < 0) return Component.literal(text);
            MutableComponent out = Component.empty();
            int start = 0;
            for (int i = 0; i <= text.length(); i++) {
                if (i < text.length() && text.charAt(i) != MARK) continue;
                if (i > start) add(out, text.substring(start, i));
                if (i == text.length()) break;
                TextColor color = style.getColor();
                Identifier named = color == null ? null : fonts.get(color.getValue());
                font = named == null ? null : new FontDescription.Resource(named);
                // Stays in the normal font, as others may show it as a box.
                out.append(String.valueOf(MARK));
                start = i + 1;
            }
            return out;
        }

        private void add(MutableComponent out, String text) {
            MutableComponent piece = Component.literal(text);
            FontDescription now = font;
            out.append(now == null ? piece : piece.withStyle(s -> s.withFont(now)));
        }
    }
}
