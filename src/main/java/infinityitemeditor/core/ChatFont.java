package infinityitemeditor.core;

import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Fonts for chat and nicknames, made of other Unicode letters: everyone sees them without a mod, and servers can't
 * take them out as they do with the game's fonts. The names are the ones ChatPrefix saves.
 */
public enum ChatFont {
    NORMAL("Normal"),
    SMALL_CAPS("Small caps"),
    WIDE("Wide"),
    SERIF("Serif"),
    SLANTED("Slanted"),
    SCRIPT("Script"),
    GOTHIC("Gothic"),
    OUTLINE("Outline"),
    TYPEWRITER("Typewriter"),
    BUBBLE("Bubble"),
    DARK_BUBBLE("Dark"),
    SQUARE("Square"),
    TINY("Tiny"),
    FLIPPED("Upside down"),
    RUNES("Runes"),
    ENCHANTED("Enchanted");

    private static final String RUNIC = "ᚨᛒᚲᛞᛖᚠᚷᚺᛁᛃᚴᛚᛗᚾᛟᛈᛩᚱᛊᛏᚢᚡᚹᛪᛦᛉ", DIGITS = "0123456789";
    /** Letters that look like the ones of the enchanting table. */
    private static final String GALACTIC = "ᔑʖᓵ↸ᒷ⎓⊣⍑╎⋮ꖌꖎᒲリᒍꜟᑑ∷ᓭℸ⚍⍊∴⁒‖⨅";

    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static final String RAISED = "ᵃᵇᶜᵈᵉᶠᵍʰⁱʲᵏˡᵐⁿᵒᵖᑫʳˢᵗᵘᵛʷˣʸᶻ", RAISED_DIGITS = "⁰¹²³⁴⁵⁶⁷⁸⁹";
    private static final String TURNED = "ɐqɔpǝɟƃɥᴉɾʞlɯuodbɹsʇnʌʍxʎz", TURNED_DIGITS = "0ƖᄅƐㄣϛ9ㄥ86";
    /** Links, tags and color codes, and words that may be a player's name. */
    private static final Pattern PIECES = Pattern.compile(
            "(?<keep>https?://\\S+|www\\.\\S+|\\{msg}|</?[A-Za-z#!][^<>]*>|&#[0-9a-fA-F]{6}|&[0-9a-fk-orA-FK-OR])|(?<word>\\w+)");
    private static final Map<Integer, Integer> PLAIN = new HashMap<>(), UPRIGHT = new HashMap<>();

    static {
        for (ChatFont font : values()) {
            // Small letters come after the capitals and replace them, as some fonts have only one size.
            for (int c = '!'; c <= '~'; c++) {
                int to = font.convert(c);
                if (font == FLIPPED) UPRIGHT.put(to, c);
                else if (to > '~') PLAIN.put(to, c);
            }
        }
    }

    public final String title;

    ChatFont(String title) {
        this.title = title;
    }

    /** Its name written in itself. */
    public String sample(String text) {
        return change(text, s -> s, this == FLIPPED);
    }

    private String convert(String text) {
        StringBuilder out = new StringBuilder();
        text.codePoints().forEach(c -> out.appendCodePoint(convert(c)));
        return out.toString();
    }

    private int convert(int c) {
        return switch (this) {
            case NORMAL -> c;
            case SMALL_CAPS -> c >= 'a' && c <= 'z' ? SMALL.charAt(c - 'a') : c;
            // Not the ones that would stop or start a color code or tag.
            case WIDE -> c > ' ' && c < 127 && "&<>\\".indexOf(c) < 0 ? c + 0xFEE0 : c;
            case SERIF -> shift(c, 0x1D400, 0x1D41A, 0x1D7CE);
            case SLANTED -> shift(c, 0x1D468, 0x1D482, 0x1D7CE);
            case SCRIPT -> shift(c, 0x1D4D0, 0x1D4EA, 0);
            case GOTHIC -> shift(c, 0x1D56C, 0x1D586, 0);
            case OUTLINE -> switch (c) {
                // These are older than the rest of the alphabet and have their place elsewhere.
                case 'C' -> 'ℂ';
                case 'H' -> 'ℍ';
                case 'N' -> 'ℕ';
                case 'P' -> 'ℙ';
                case 'Q' -> 'ℚ';
                case 'R' -> 'ℝ';
                case 'Z' -> 'ℤ';
                default -> shift(c, 0x1D538, 0x1D552, 0x1D7D8);
            };
            case TYPEWRITER -> shift(c, 0x1D670, 0x1D68A, 0x1D7F6);
            case BUBBLE -> c == '0' ? 0x24EA : c >= '1' && c <= '9' ? 0x2460 + c - '1' : shift(c, 0x24B6, 0x24D0, 0);
            case DARK_BUBBLE -> shift(c, 0x1F150, 0x1F150, 0);
            case SQUARE -> shift(c, 0x1F130, 0x1F130, 0);
            case TINY -> pick(c, RAISED, RAISED_DIGITS);
            case RUNES -> pick(c, RUNIC, DIGITS);
            case ENCHANTED -> pick(c, GALACTIC, DIGITS);
            case FLIPPED -> switch (c) {
                case '?' -> '¿';
                case '!' -> '¡';
                case '.' -> '˙';
                case ',' -> '\'';
                case '\'' -> ',';
                case '(' -> ')';
                case ')' -> '(';
                case '[' -> ']';
                case ']' -> '[';
                default -> pick(c, TURNED, TURNED_DIGITS);
            };
        };
    }

    private static int shift(int c, int upper, int lower, int digits) {
        if (c >= 'A' && c <= 'Z') return upper + c - 'A';
        if (c >= 'a' && c <= 'z') return lower + c - 'a';
        return digits != 0 && c >= '0' && c <= '9' ? digits + c - '0' : c;
    }

    private static int pick(int c, String letters, String digits) {
        if (c >= '0' && c <= '9') return digits.charAt(c - '0');
        int lower = c >= 'A' && c <= 'Z' ? c + 32 : c;
        return lower >= 'a' && lower <= 'z' ? letters.charAt(lower - 'a') : c;
    }

    // ---------------------------------------------------------------- text

    /** Text in this font, whatever font it was in. Links, tags, codes and names of players stay. */
    public String apply(String text, UnaryOperator<String> effect, boolean backwards, @Nullable Predicate<String> isPlayer) {
        List<String> pieces = new ArrayList<>();
        boolean turn = backwards != (this == FLIPPED), codes = false;
        Matcher m = PIECES.matcher(text);
        int from = 0;
        while (m.find()) {
            String keep = m.group("keep");
            if (keep == null && (isPlayer == null || !isPlayer.test(m.group()))) continue;
            if (m.start() > from) pieces.add(change(text.substring(from, m.start()), effect, turn));
            pieces.add(m.group());
            codes |= keep != null && "<&{".indexOf(keep.charAt(0)) >= 0;
            from = m.end();
        }
        if (from < text.length()) pieces.add(change(text.substring(from), effect, turn));
        // Color codes have to stay in front of their text.
        return String.join("", turn && !codes ? pieces.reversed() : pieces);
    }

    /** For a nickname or tag: only the font changes. */
    public String apply(String text) {
        return apply(text, s -> s, false, null);
    }

    /** The same for text with styles: every letter keeps its own. */
    public StyledText apply(StyledText text) {
        StyledText out = new StyledText();
        int at = 0;
        // Told by all of it, as a line like "qoq" could be either.
        boolean flipped = isFlipped(text.string()), turn = flipped != (this == FLIPPED);
        Map<Integer, Integer> map = flipped ? UPRIGHT : PLAIN;
        for (StyledText line : text.lines()) {
            if (at > 0) out.append(text.sub(at - 1, at));
            at += line.length() + 1;
            List<StyledText> letters = new ArrayList<>();
            for (int i = 0; i < line.length(); ) {
                int c = line.codePointAt(i);
                letters.add(StyledText.of(Character.toString(convert(map.getOrDefault(c, c))), line.styleAt(i)));
                i += Character.charCount(c);
            }
            (turn ? letters.reversed() : letters).forEach(out::append);
        }
        return out;
    }

    /** One letter as it's typed. */
    public int type(int letter) {
        return convert(letter);
    }

    /** The font of the text at a place, for what's typed there next. */
    public static ChatFont at(String text, int pos) {
        ChatFont after = of(word(text, pos, 1));
        boolean lineStart = pos == 0 || text.charAt(pos - 1) == '\n';
        // Upside down text goes on at its left end.
        if (after == FLIPPED || lineStart && pos < text.length() && text.charAt(pos) != '\n') return after;
        return of(word(text, pos, -1));
    }

    /** The nearest word before or after a place. */
    private static String word(String text, int pos, int dir) {
        int from = pos;
        while (dir < 0 ? from > 0 && Character.isWhitespace(text.charAt(from - 1)) : from < text.length() && text.charAt(from) == ' ') from += dir;
        int to = from;
        while (dir < 0 ? to > 0 && !Character.isWhitespace(text.charAt(to - 1)) : to < text.length() && !Character.isWhitespace(text.charAt(to))) to += dir;
        return text.substring(Math.min(from, to), Math.max(from, to));
    }

    /** The font all of a word is in. */
    private static ChatFont of(String word) {
        for (ChatFont font : values()) {
            Map<Integer, Integer> map = font == FLIPPED ? UPRIGHT : PLAIN;
            if (font != NORMAL && word.codePoints().anyMatch(c -> map.getOrDefault(c, c) != c)
                    && word.codePoints().allMatch(c -> font.convert(map.getOrDefault(c, c)) == c)) return font;
        }
        return NORMAL;
    }

    private String change(String text, UnaryOperator<String> effect, boolean turn) {
        text = convert(effect.apply(plain(text)));
        return turn ? new StringBuilder(text).reverse().toString() : text;
    }

    /** Upside down text has normal letters in it too, so it's told by the others. Spanish has ¿ and ¡ upright. */
    private static boolean isFlipped(String text) {
        return text.codePoints().anyMatch(c -> c > '~' && Character.isLetter(c) && UPRIGHT.containsKey(c) && !PLAIN.containsKey(c));
    }

    /** Back to normal letters. */
    private static String plain(String text) {
        boolean flipped = isFlipped(text);
        Map<Integer, Integer> map = flipped ? UPRIGHT : PLAIN;
        StringBuilder out = new StringBuilder();
        text.codePoints().forEach(c -> out.appendCodePoint(map.getOrDefault(c, c)));
        return flipped ? out.reverse().toString() : out.toString();
    }
}
