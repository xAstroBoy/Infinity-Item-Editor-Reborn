package infinityitemeditor.core;

import infinityitemeditor.util.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Reads chat formatting the way TotalFreedom's chat does: {@code &} codes become MiniMessage tags, and a closing
 * tag also closes everything opened after the tag it closes.
 */
public final class MiniText {
    private static final Map<String, ChatFormatting> DECORATIONS = Map.ofEntries(
            Map.entry("bold", ChatFormatting.BOLD), Map.entry("b", ChatFormatting.BOLD),
            Map.entry("italic", ChatFormatting.ITALIC), Map.entry("i", ChatFormatting.ITALIC), Map.entry("em", ChatFormatting.ITALIC),
            Map.entry("underlined", ChatFormatting.UNDERLINE), Map.entry("u", ChatFormatting.UNDERLINE),
            Map.entry("strikethrough", ChatFormatting.STRIKETHROUGH), Map.entry("st", ChatFormatting.STRIKETHROUGH),
            Map.entry("obfuscated", ChatFormatting.OBFUSCATED), Map.entry("obf", ChatFormatting.OBFUSCATED));

    private MiniText() {
    }

    /** An open tag. A gradient is painted when it closes, over the letters without a color of their own. */
    private static final class Tag {
        final String name;
        final Style style;
        final @Nullable Tag gradient;
        String @Nullable [] args;
        int start;

        Tag(String name, Style style, @Nullable Tag gradient) {
            this.name = name;
            this.style = style;
            this.gradient = gradient;
        }
    }

    public static StyledText parse(String input) {
        return parse(input, new int[1]);
    }

    /** If there are working {@code <tags>} in it. */
    public static boolean hasTags(String input) {
        int[] tags = new int[1];
        if (input.indexOf('<') >= 0) parse(input, tags);
        return tags[0] > 0;
    }

    /** If a tag with this name colors its letters one by one. */
    public static boolean isGradient(String name) {
        return name.equals("gradient") || name.equals("rainbow") || name.equals("transition") || name.equals("pride");
    }

    /** Bold and the like, by any name of its tag. */
    public static @Nullable ChatFormatting decoration(String name) {
        return DECORATIONS.get(name);
    }

    /** Takes the codes and tags for colors out of written text, or those for bold and the like. */
    public static String strip(String input, boolean formats) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < input.length(); i++) {
            char c = input.charAt(i), next = i + 1 < input.length() ? input.charAt(i + 1) : 0;
            if (c == '\\' && (next == '<' || next == '\\')) {
                out.append(c).append(next);
                i++;
                continue;
            }
            if (TextFormat.isCodeStart(c) && next != 0) {
                if (next == '#' && isHex(input, i + 2)) {
                    if (formats) out.append(input, i, i + 8);
                    i += 7;
                    continue;
                }
                ChatFormatting format = ChatFormatting.getByCode(Character.toLowerCase(next));
                if (format != null) {
                    if (format == ChatFormatting.RESET || TextFormat.isColor(format) == formats) out.append(c).append(next);
                    i++;
                    continue;
                }
            }
            int end = c == '<' ? input.indexOf('>', i) : -1;
            if (end > 0 && isTag(input.substring(i + 1, end), formats)) {
                i = end;
                continue;
            }
            out.append(c);
        }
        return out.toString();
    }

    private static boolean isTag(String body, boolean format) {
        boolean closing = body.startsWith("/");
        String name = (closing ? body.substring(1) : body).split(":", 2)[0].toLowerCase(Locale.ROOT);
        boolean fits = format ? DECORATIONS.containsKey(name.startsWith("!") ? name.substring(1) : name)
                : isGradient(name) || name.equals("color") || name.equals("colour") || name.equals("c") || color(name) != null;
        return fits && (closing || hasTags("<" + body + ">"));
    }

    private static StyledText parse(String input, int[] tags) {
        StringBuilder text = new StringBuilder();
        List<Style> styles = new ArrayList<>();
        List<Tag> owners = new ArrayList<>(); // the gradient that colors each letter
        List<Tag> open = new ArrayList<>();
        List<Tag> gradients = new ArrayList<>();
        open.add(new Tag("", Style.EMPTY, null));

        for (int i = 0; i < input.length(); ) {
            char c = input.charAt(i);
            char next = i + 1 < input.length() ? input.charAt(i + 1) : 0;
            Tag top = open.getLast();
            if (c == '\\' && (next == '<' || next == '\\')) {
                add(text, styles, owners, next, top);
                i += 2;
                continue;
            }
            if (TextFormat.isCodeStart(c) && next != 0) {
                if (next == '#' && isHex(input, i + 2)) {
                    String name = input.substring(i + 1, i + 8).toLowerCase(Locale.ROOT);
                    open.add(new Tag(name, top.style.withColor(color(name)), null));
                    i += 8;
                    continue;
                }
                ChatFormatting format = ChatFormatting.getByCode(Character.toLowerCase(next));
                if (format == ChatFormatting.RESET) {
                    open.subList(1, open.size()).clear();
                    i += 2;
                    continue;
                }
                if (format != null) {
                    boolean isColor = TextFormat.isColor(format);
                    open.add(new Tag(format.name().toLowerCase(Locale.ROOT), isColor ? top.style.withColor(format) : top.style.applyFormat(format),
                            isColor ? null : top.gradient));
                    i += 2;
                    continue;
                }
            }
            int end = c == '<' ? input.indexOf('>', i) : -1;
            if (end > 0 && tag(input.substring(i + 1, end), open, gradients, text.length())) {
                tags[0]++;
                i = end + 1;
                continue;
            }
            add(text, styles, owners, c, top);
            i++;
        }

        for (Tag gradient : gradients) paint(gradient, text, styles, owners);
        StyledText out = new StyledText();
        for (int i = 0; i < text.length(); i++) out.append(String.valueOf(text.charAt(i)), styles.get(i));
        return out;
    }

    private static void add(StringBuilder text, List<Style> styles, List<Tag> owners, char c, Tag top) {
        text.append(c);
        styles.add(top.style);
        owners.add(top.gradient);
    }

    /** Handles the inside of {@code <...>}. False if it isn't a tag, so it's shown as typed. */
    private static boolean tag(String body, List<Tag> open, List<Tag> gradients, int length) {
        boolean closing = body.startsWith("/");
        String[] args = (closing ? body.substring(1) : body).split(":", -1);
        // Only the name may have capitals.
        String name = args[0].toLowerCase(Locale.ROOT);
        if (closing) {
            for (int i = open.size() - 1; i > 0; i--) {
                if (same(open.get(i).name, name)) {
                    open.subList(i, open.size()).clear();
                    return true;
                }
            }
            return false;
        }
        Tag top = open.getLast();
        boolean off = name.startsWith("!");
        ChatFormatting decoration = DECORATIONS.get(off ? name.substring(1) : name);
        if (decoration != null) {
            boolean on = !off && !(args.length > 1 && args[1].equals("false"));
            open.add(new Tag(name, decorate(top.style, decoration, on), top.gradient));
            return true;
        }
        switch (name) {
            case "reset" -> {
                open.subList(1, open.size()).clear();
                return true;
            }
            case "gradient", "rainbow", "transition", "pride" -> {
                if (!valid(name, args)) return false;
                Tag gradient = new Tag(name, top.style.withColor((TextColor) null), null);
                gradient.args = args;
                gradient.start = length;
                gradients.add(gradient);
                open.add(new Tag(name, gradient.style, gradient));
                return true;
            }
            default -> {
                boolean named = name.equals("color") || name.equals("colour") || name.equals("c");
                TextColor color = named ? args.length > 1 ? argument(args[1]) : null : color(name);
                if (color == null) return false;
                open.add(new Tag(name, top.style.withColor(color), null));
                return true;
            }
        }
    }

    /** The server shows the whole tag as text if one of its colors is wrong, or there's only one. */
    private static boolean valid(String name, String[] args) {
        if (name.equals("pride")) return true;
        if (name.equals("rainbow")) return args.length < 2 || args[1].matches("!?-?[0-9]*");
        int colors = 0;
        for (int i = 1; i < args.length; i++) {
            if (argument(args[i]) != null) colors++;
            else if (i < args.length - 1 || !args[i].matches("-?[0-9]*\\.?[0-9]+")) return false;
        }
        return colors != 1;
    }

    /** A color inside a tag, where capitals don't work. */
    private static @Nullable TextColor argument(String arg) {
        return arg.startsWith("#") || arg.equals(arg.toLowerCase(Locale.ROOT)) ? color(arg) : null;
    }

    private static boolean same(String opened, String closed) {
        ChatFormatting a = DECORATIONS.get(opened), b = DECORATIONS.get(closed);
        return a != null && a == b || opened.equals(closed);
    }

    private static Style decorate(Style style, ChatFormatting decoration, boolean on) {
        return switch (decoration) {
            case BOLD -> style.withBold(on);
            case ITALIC -> style.withItalic(on);
            case UNDERLINE -> style.withUnderlined(on);
            case STRIKETHROUGH -> style.withStrikethrough(on);
            default -> style.withObfuscated(on);
        };
    }

    /** Letters with a color of their own still count for the distance, as on the server. */
    private static void paint(Tag gradient, StringBuilder text, List<Style> styles, List<Tag> owners) {
        int first = owners.indexOf(gradient), last = owners.lastIndexOf(gradient);
        if (first < 0) return;
        first = Math.min(first, gradient.start);
        String[] args = gradient.args;
        double phase = 0;
        List<Integer> colors = new ArrayList<>();
        for (int i = 1; i < args.length; i++) {
            TextColor color = color(args[i]);
            if (color != null) colors.add(color.getValue());
            else phase = number(args[i]);
        }
        boolean rainbow = gradient.name.equals("rainbow");
        if (gradient.name.equals("pride")) colors = List.of(0xE50000, 0xFF8D00, 0xFFEE00, 0x028121, 0x004CFF, 0x770088);
        if (colors.isEmpty()) colors = List.of(0xFFFFFF, 0x000000);
        Gradient blend = Gradient.even(colors);
        int letters = text.codePointCount(first, last + 1), n = 0;
        boolean reversed = rainbow && args.length > 1 && args[1].startsWith("!");
        if (reversed) phase = number(args[1].substring(1));
        for (int i = first; i <= last; ) {
            int size = Character.charCount(text.codePointAt(i));
            int rgb;
            if (rainbow) {
                int at = reversed ? letters - 1 - n : n;
                rgb = Color.HSBtoRGB((float) ((at / (double) letters + phase / 10) % 1), 1, 1) & 0xFFFFFF;
            } else if (gradient.name.equals("transition")) {
                rgb = blend.at(Math.abs(phase));
            } else {
                double t = letters == 1 ? 0 : n / (double) (letters - 1);
                rgb = blend.at(phase == 0 ? t : (t + phase + 1) % 1);
            }
            for (int k = i; k < i + size; k++) {
                if (owners.get(k) == gradient) styles.set(k, styles.get(k).withColor(rgb));
            }
            i += size;
            n++;
        }
    }

    private static double number(String s) {
        try {
            return s.isEmpty() ? 0 : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private static boolean isHex(String s, int from) {
        if (from + 6 > s.length()) return false;
        for (int i = from; i < from + 6; i++) if (Character.digit(s.charAt(i), 16) < 0) return false;
        return true;
    }

    /** A color name or {@code #RRGGBB}. */
    public static @Nullable TextColor color(String name) {
        if (name.startsWith("#")) {
            return name.length() == 7 && isHex(name, 1) ? TextColor.fromRgb(Integer.parseInt(name.substring(1), 16)) : null;
        }
        String wanted = name.replace("grey", "gray");
        for (ChatFormatting format : ChatFormatting.values()) {
            if (format.name().equalsIgnoreCase(wanted)) return TextColor.fromLegacyFormat(format);
        }
        return null;
    }

    /**
     * Written with {@code &} codes only, for plugins that don't read tags. If that's too long, neighboring
     * letters of a gradient share a color until it fits. Null if even that is too long.
     */
    public static @Nullable String toCodes(StyledText text, int maxLength) {
        String exact = codes(text);
        if (exact.length() <= maxLength) return exact;
        // Words in one color keep it, unless there's no other way.
        for (int solid : new int[]{3, Integer.MAX_VALUE}) {
            for (int share = 2; share <= 64; share++) {
                String codes = codes(shared(text, share, Math.min(solid, share)));
                if (codes.length() <= maxLength) return codes;
            }
        }
        return null;
    }

    /** @param solid letters in a row with the same color that make it a word of its own, not part of a gradient */
    private static StyledText shared(StyledText text, int share, int solid) {
        StyledText out = text.copy();
        for (int start = 0; start < text.length(); ) {
            int end = start;
            while (end < text.length() && (end - start < share || Character.isLowSurrogate(text.charAt(end)))) {
                int next = end;
                while (next < text.length() && text.styleAt(next).equals(text.styleAt(end))) next++;
                if (end > start && (next - end >= solid || !joins(text.styleAt(end), text.styleAt(start)))) break;
                end = next;
            }
            if (end - start > 1) {
                TextColor color = text.styleAt(start + (end - start) / 2).getColor();
                if (color == null) color = text.styleAt(start).getColor();
                TextColor used = color;
                if (used != null) out.restyle(start, end, s -> s.withColor(used));
            }
            start = end;
        }
        return out;
    }

    private static boolean joins(Style a, Style b) {
        return a.withColor((TextColor) null).equals(b.withColor((TextColor) null));
    }

    private static String codes(StyledText text) {
        StringBuilder out = new StringBuilder();
        Style now = Style.EMPTY;
        for (int i = 0; i < text.length(); i++) {
            Style s = text.styleAt(i);
            // Nobody sees the color of a space.
            boolean blank = text.charAt(i) == ' ' && !s.isUnderlined() && !s.isStrikethrough() && !now.isUnderlined() && !now.isStrikethrough();
            if (!blank && !s.equals(now)) {
                boolean lost = now.getColor() != null && s.getColor() == null || now.isBold() && !s.isBold() || now.isItalic() && !s.isItalic()
                        || now.isUnderlined() && !s.isUnderlined() || now.isStrikethrough() && !s.isStrikethrough() || now.isObfuscated() && !s.isObfuscated();
                if (lost) {
                    out.append("&r");
                    now = Style.EMPTY;
                }
                if (s.getColor() != null && !s.getColor().equals(now.getColor())) {
                    ChatFormatting named = TextFormat.namedFormat(s.getColor());
                    out.append('&').append(named != null ? String.valueOf(TextFormat.codeChar(named)) : hex(s.getColor().getValue()));
                    // Most plugins drop bold and the like at a new color.
                    now = Style.EMPTY;
                }
                if (s.isObfuscated() && !now.isObfuscated()) out.append("&k");
                if (s.isBold() && !now.isBold()) out.append("&l");
                if (s.isStrikethrough() && !now.isStrikethrough()) out.append("&m");
                if (s.isUnderlined() && !now.isUnderlined()) out.append("&n");
                if (s.isItalic() && !now.isItalic()) out.append("&o");
                now = s;
            }
            out.append(text.charAt(i));
        }
        return out.toString();
    }

    /** Text wrapped in a gradient, as tags the server reads. */
    public static String gradient(String text, Gradient gradient) {
        // Colors already in it would win over the new ones.
        text = strip(text, false);
        List<Integer> even = gradient.evenColors();
        if (even != null) {
            StringBuilder out = new StringBuilder("<gradient");
            for (int rgb : even) out.append(':').append(hex(rgb));
            return out.append('>').append(text).append("</gradient>").toString();
        }
        // Stops at odd places: a color per letter. Codes and tags inside are kept as they are.
        StringBuilder out = new StringBuilder();
        int letters = parse(text).string().length(), n = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            int end = c == '<' ? text.indexOf('>', i) : -1;
            if (end > 0) {
                out.append(text, i, end + 1);
                i = end;
                continue;
            }
            if (c != ' ') out.append('&').append(hex(gradient.at(letters <= 1 ? 0 : Math.min(1, n / (double) (letters - 1)))));
            out.append(c);
            n++;
        }
        return out.toString();
    }

    private static final Pattern RAINBOW = Pattern.compile("(?<!\\\\)<(/?)rainbow>", Pattern.CASE_INSENSITIVE);
    private static final String SMOOTH = gradient("", Gradient.rainbow()).replace("</gradient>", "");

    /** With {@link Gradient#rainbow} for each {@code <rainbow>}. As it was if that's longer than this. */
    public static String smoothRainbow(String text, int maxLength) {
        // One with a phase is written that way for its colors, and shares its closing tag.
        if (text.toLowerCase(Locale.ROOT).contains("<rainbow:")) return text;
        String smooth = RAINBOW.matcher(text).replaceAll(m -> m.group(1).isEmpty() ? SMOOTH : "</gradient>");
        return smooth.length() > maxLength ? text : smooth;
    }

    public static String hex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }
}
