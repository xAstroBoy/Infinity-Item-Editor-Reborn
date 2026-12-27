package infinityitemeditor.gui.widget;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.compat.CompatWidget;
import infinityitemeditor.core.ChatFont;
import infinityitemeditor.core.Gradient;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.StyledText;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.UnaryOperator;
import java.util.regex.Pattern;

/**
 * A text box that shows colors and formatting as they'll look, instead of codes. Typed or pasted {@code &}
 * codes and chat tags are turned into formatting.
 */
public class RichTextBox extends CompatWidget implements StyleTarget {
    private static final int LINE = 10, PAD = 4;
    private static final int MAX_UNDO = 200;
    /** Letters until the rainbow starts over. */
    private static final int RAINBOW_LETTERS = 18;
    private static boolean rainbow;

    protected record Row(int start, int end) {
    }

    private record State(StyledText text, int cursor, int anchor) {
    }

    /** A color tag typed and not closed yet, with the color to go back to. */
    private record OpenColor(String name, @Nullable TextColor before) {
    }

    private final List<OpenColor> openColors = new ArrayList<>();
    protected StyledText text;
    private final int maxLines;
    private final int maxLength;
    /** What the game applies where the text has no style of its own, such as purple italics on lore. */
    private final Style base;
    private final int background;
    private final Runnable onChange;
    protected int cursor, anchor;
    /** The style for what's typed next, once changed without a selection. */
    private @Nullable Style typing;
    private int scroll;
    /** How far a single row is moved to the left. */
    private float shift;
    private List<Row> rows = new ArrayList<>();
    private int laidOutFor = -1;
    private final Deque<State> undo = new ArrayDeque<>(), redo = new ArrayDeque<>();
    private long lastTyped;
    private static String copiedCodes = "";
    private static StyledText copied = new StyledText();

    public RichTextBox(StyledText text, int maxLines, int maxLength, Style base, int background, Runnable onChange) {
        super(0, 0, 100, 100, Component.empty());
        this.text = text;
        this.maxLines = maxLines;
        this.maxLength = maxLength;
        this.base = base;
        this.background = background;
        this.onChange = onChange;
        cursor = anchor = text.length();
    }

    public StyledText text() {
        return text;
    }

    /** New text is upright, though the game slants it by itself. Text that's there already stays as it is. */
    public RichTextBox startUpright() {
        plain = Style.EMPTY.withItalic(false);
        return this;
    }

    /** What text without any formatting gets. */
    private Style plain = Style.EMPTY;

    public void place(int x, int y, int w, int h) {
        setX(x);
        setY(y);
        setWidth(w);
        setHeight(h);
        laidOutFor = -1;
        showCursor();
    }

    /** Replaces everything, without the listener or undo. */
    public void load(StyledText value) {
        text = value;
        cursor = anchor = Math.min(cursor, value.length());
        gradientGoesOn = pickGoesOn = false;
        typing = null;
        letters = null;
        openColors.clear();
        undo.clear();
        redo.clear();
        laidOutFor = -1;
    }

    // ---------------------------------------------------------------- layout

    protected float width(int i) {
        return Character.isLowSurrogate(text.charAt(i)) && i > 0 ? 0 : letterWidth(i);
    }

    protected float letterWidth(int i) {
        return GuiUtil.font().getSplitter().stringWidth(FormattedCharSequence.codepoint(text.codePointAt(i), shown(i)));
    }

    /** Scrambled letters are shown plainly while editing. */
    protected Style shown(int i) {
        return text.styleAt(i).applyTo(base).withObfuscated(false);
    }

    /** Longer lines go on in the next row. */
    protected float wrapWidth() {
        return singleRow() ? Float.MAX_VALUE : width - 2 * PAD - 2;
    }

    /** Where a row starts from the left. */
    protected float indent(Row row) {
        return 0;
    }

    protected List<Row> rows() {
        if (laidOutFor == width) return rows;
        laidOutFor = width;
        rows = new ArrayList<>();
        float room = wrapWidth();
        int start = 0, space = -1;
        float x = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                rows.add(new Row(start, i));
                start = i + 1;
                space = -1;
                x = 0;
                continue;
            }
            float w = width(i);
            if (x + w > room && i > start) {
                int cut = space >= start ? space + 1 : i;
                rows.add(new Row(start, cut));
                start = cut;
                space = -1;
                x = 0;
                for (int k = start; k < i; k++) x += width(k);
            }
            if (c == ' ') space = i;
            x += w;
        }
        rows.add(new Row(start, text.length()));
        return rows;
    }

    protected int rowOf(int pos) {
        List<Row> all = rows();
        for (int r = all.size() - 1; r > 0; r--) if (pos >= all.get(r).start()) return r;
        return 0;
    }

    protected float xOf(int pos) {
        float x = 0;
        for (int i = rows().get(rowOf(pos)).start(); i < pos; i++) x += width(i);
        return x;
    }

    protected int posAt(int row, double x) {
        List<Row> all = rows();
        Row r = all.get(Math.clamp(row, 0, all.size() - 1));
        // The end of a wrapped row is the start of the next one.
        int end = r.end() < text.length() && text.charAt(r.end()) != '\n' ? before(r.end()) : r.end();
        float at = 0;
        for (int i = r.start(); i < end; i++) {
            float w = width(i);
            if (x < at + w / 2) return i;
            at += w;
        }
        return Math.max(r.start(), end);
    }

    private int visibleRows() {
        return Math.max(1, (height - 2 * PAD + 1) / LINE);
    }

    /** As high as a normal text field: long text moves sideways instead of wrapping. */
    private boolean singleRow() {
        return maxLines == 1 && height < 2 * LINE + 2 * PAD;
    }

    /** The first row's distance from the top, which centers a single row. */
    private int top() {
        return singleRow() ? (height - 8) / 2 : PAD;
    }

    private void showCursor() {
        if (singleRow()) {
            float x = xOf(cursor), room = width - 2 * PAD - 2;
            float end = xOf(text.length());
            shift = Math.clamp(shift, Math.max(0, x - room), x);
            // No empty space at the end while there's text to the left.
            shift = Math.min(shift, Math.max(0, end - room));
        } else {
            shift = 0;
        }
        int row = rowOf(cursor), visible = visibleRows();
        scroll = Math.clamp(scroll, Math.max(0, row - visible + 1), row);
    }

    // ---------------------------------------------------------------- editing

    protected int from() {
        return Math.min(cursor, anchor);
    }

    protected int to() {
        return Math.max(cursor, anchor);
    }

    private boolean hasSelection() {
        return cursor != anchor;
    }

    protected int before(int pos) {
        return pos <= 0 ? 0 : pos - (pos > 1 && Character.isSurrogatePair(text.charAt(pos - 2), text.charAt(pos - 1)) ? 2 : 1);
    }

    protected int after(int pos) {
        return pos >= text.length() ? text.length() : pos + Character.charCount(text.codePointAt(pos));
    }

    private int word(int pos, int dir) {
        if (dir < 0) {
            while (pos > 0 && Character.isWhitespace(text.charAt(pos - 1))) pos--;
            while (pos > 0 && !Character.isWhitespace(text.charAt(pos - 1))) pos--;
        } else {
            while (pos < text.length() && !Character.isWhitespace(text.charAt(pos))) pos++;
            while (pos < text.length() && Character.isWhitespace(text.charAt(pos))) pos++;
        }
        return pos;
    }

    private Style typingStyle() {
        if (typing != null) return typing;
        int at = from();
        if (at > 0 && text.charAt(at - 1) != '\n') return text.styleAt(at - 1);
        if (at < text.length() && text.charAt(at) != '\n') return text.styleAt(at);
        return at > 0 ? text.styleAt(at - 1) : plain;
    }

    private void remember() {
        if (sameStep) return;
        undo.push(new State(text.copy(), cursor, anchor));
        while (undo.size() > MAX_UNDO) undo.removeLast();
        redo.clear();
        lastTyped = 0;
    }

    /** Called after every change, before anyone hears of it. */
    protected void tidy() {
    }

    private void changed() {
        tidy();
        gradientGoesOn = pickGoesOn = false;
        laidOutFor = -1;
        showCursor();
        onChange.run();
    }

    protected void moveTo(int pos, boolean select) {
        cursor = Math.clamp(pos, 0, text.length());
        gradientGoesOn = pickGoesOn = false;
        if (!select) anchor = cursor;
        // A style picked before anything is typed stays when the empty box is clicked.
        if (!text.isEmpty()) {
            typing = null;
            letters = null;
        }
        openColors.clear();
        lastTyped = 0;
        showCursor();
    }

    /** Puts text in place of the selection, cut to what fits. */
    protected void insert(StyledText added) {
        int breaks = 0, room = maxLength - (text.length() - (to() - from()));
        for (int i = 0; i < text.length(); i++) if (text.charAt(i) == '\n' && (i < from() || i >= to())) breaks++;
        StyledText fits = new StyledText();
        for (int i = 0; i < added.length() && fits.length() < room; i++) {
            char c = added.charAt(i);
            if (c == '\n' && ++breaks >= maxLines) {
                if (maxLines > 1) break;
                fits.append(" ", added.styleAt(i));
            } else if (c >= ' ' && c != 127 || c == '\n') {
                fits.append(String.valueOf(c), added.styleAt(i));
            }
        }
        // Not half of a letter that takes two places.
        int last = fits.length() - 1;
        if (last >= 0 && Character.isHighSurrogate(fits.charAt(last))) fits.replace(last, last + 1, new StyledText());
        int at = from();
        text.replace(at, to(), fits);
        cursor = anchor = at + fits.length();
        changed();
    }

    private void delete(int a, int b) {
        if (a == b) return;
        remember();
        // Typing goes on in the style of what was deleted.
        Style style = text.styleAt(a);
        text.replace(a, b, new StyledText());
        cursor = anchor = a;
        typing = style;
        changed();
    }

    private void undo(Deque<State> back, Deque<State> forward) {
        if (back.isEmpty()) return;
        forward.push(new State(text.copy(), cursor, anchor));
        State state = back.pop();
        text = state.text();
        cursor = state.cursor();
        anchor = state.anchor();
        typing = null;
        letters = null;
        openColors.clear();
        lastTyped = 0;
        changed();
    }

    public void undo() {
        undo(undo, redo);
    }

    public void redo() {
        undo(redo, undo);
    }

    /** Adds text at the cursor, reading codes and tags in it. */
    public void paste(String codes) {
        if (codes.isEmpty()) return;
        remember();
        StyledText added = codes.equals(copiedCodes) ? copied : MiniText.parse(codes.replace("\r", ""));
        if (added != copied) added.restyle(0, added.length(), s -> s.applyTo(plain));
        insert(added);
    }

    /** Swaps the cursor's line with the one above or below. */
    public void moveLine(int dir) {
        List<StyledText> lines = text.lines();
        int line = 0, column = cursor;
        while (line < lines.size() - 1 && column > lines.get(line).length()) column -= lines.get(line++).length() + 1;
        int other = line + dir;
        if (other < 0 || other >= lines.size()) return;
        remember();
        java.util.Collections.swap(lines, line, other);
        StyledText joined = new StyledText();
        int at = 0;
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) joined.append("\n", Style.EMPTY);
            if (i == other) at = joined.length() + column;
            joined.append(lines.get(i));
        }
        text = joined;
        cursor = anchor = at;
        changed();
    }

    // ---------------------------------------------------------------- styling

    private void restyle(UnaryOperator<Style> change) {
        if (!hasSelection()) {
            typing = change.apply(typingStyle());
            return;
        }
        remember();
        text.restyle(from(), to(), change);
        changed();
    }

    private static boolean has(Style style, ChatFormatting f) {
        return switch (f) {
            case BOLD -> style.isBold();
            case ITALIC -> style.isItalic();
            case UNDERLINE -> style.isUnderlined();
            case STRIKETHROUGH -> style.isStrikethrough();
            default -> style.isObfuscated();
        };
    }

    private static Style with(Style style, ChatFormatting f, @Nullable Boolean on) {
        return switch (f) {
            case BOLD -> style.withBold(on);
            case ITALIC -> style.withItalic(on);
            case UNDERLINE -> style.withUnderlined(on);
            case STRIKETHROUGH -> style.withStrikethrough(on);
            default -> style.withObfuscated(on);
        };
    }

    @Override
    public boolean isOn(ChatFormatting f) {
        Row range = hasSelection() ? new Row(from(), to()) : buttonRange();
        if (range == null) return has(typingStyle().applyTo(base), f);
        for (int i = range.start(); i < range.end(); i++) {
            if (text.charAt(i) != '\n' && !has(text.styleAt(i).applyTo(base), f)) return false;
        }
        return true;
    }

    @Override
    public void toggle(ChatFormatting f) {
        boolean on = !isOn(f);
        // Only written when it differs from what the game does by itself.
        Boolean value = on == has(base, f) ? null : on;
        restyleName(s -> with(s, f, value));
    }

    /** The keys only change what's typed next, so a word in a name can be bold. */
    private void toggleTyping(ChatFormatting f) {
        if (hasSelection()) {
            toggle(f);
            return;
        }
        boolean on = !has(typingStyle().applyTo(base), f);
        typing = with(typingStyle(), f, on == has(base, f) ? null : on);
    }

    @Override
    public void color(TextColor color) {
        restyleName(s -> s.withColor(color));
    }

    /** Dragging a picker around is one step to undo. */
    @Override
    public void pick(TextColor color) {
        pick(false, () -> color(color));
    }

    @Override
    public void pickShadow(int rgb) {
        pick(true, () -> shadow(rgb));
    }

    private void pick(boolean shadow, Runnable change) {
        sameStep = pickGoesOn && pickedShadow == shadow;
        change.run();
        sameStep = false;
        pickGoesOn = true;
        pickedShadow = shadow;
    }

    private boolean pickedShadow;

    /** The last change was a picked color; the next one replaces it. */
    private boolean pickGoesOn;
    /** Changes now belong to the undo step before them. */
    private boolean sameStep;

    @Override
    public @Nullable TextColor currentColor() {
        return typingStyle().getColor();
    }

    /**
     * What the buttons change without a selection: all of a name, but only what's typed next in longer text,
     * which is null.
     */
    protected @Nullable Row buttonRange() {
        return maxLines == 1 && !text.isEmpty() ? new Row(0, text.length()) : null;
    }

    private void restyleName(UnaryOperator<Style> change) {
        Row range = buttonRange();
        if (hasSelection() || range == null) {
            restyle(change);
            return;
        }
        Style next = change.apply(typingStyle());
        remember();
        text.restyle(range.start(), range.end(), change);
        typing = next;
        changed();
    }

    @Override
    public void gradient(Gradient gradient) {
        if (text.isEmpty()) return;
        // Moving a gradient's colors around is one step to undo.
        if (!gradientGoesOn) remember();
        boolean all = !hasSelection();
        text.gradient(all ? 0 : from(), all ? text.length() : to(), gradient);
        changed();
        gradientGoesOn = true;
    }

    private boolean gradientGoesOn;

    @Override
    public void clear() {
        letters(selectionOr(new Row(0, text.length())), ChatFont.NORMAL, s -> plain);
    }

    @Override
    public void strip(Part part) {
        if (part == Part.FONT) {
            letters(selectionOr(new Row(0, text.length())), ChatFont.NORMAL, s -> s.withFont(null));
            return;
        }
        restyleAll(switch (part) {
            case COLORS -> s -> s.withColor((TextColor) null);
            case FORMATS -> s -> s.withBold(null).withItalic(plain.equals(Style.EMPTY) ? null : false).withUnderlined(null)
                    .withStrikethrough(null).withObfuscated(null);
            default -> RichTextBox::withDefaultShadow;
        });
    }

    @Override
    public boolean hasFonts() {
        return true;
    }

    @Override
    public void font(@Nullable Identifier font) {
        FontDescription wanted = font == null ? null : new FontDescription.Resource(font);
        // Most of the game's fonts only have normal letters.
        letters(selectionOr(buttonRange()), ChatFont.NORMAL, s -> s.withFont(wanted));
    }

    @Override
    public void letters(ChatFont font) {
        letters(selectionOr(buttonRange()), font, s -> s.withFont(null));
    }

    @Override
    public ChatFont currentLetters() {
        return letters != null ? letters : ChatFont.at(text.string(), from());
    }

    /** The kind of letters typed next, or null to go by those around the cursor. */
    private @Nullable ChatFont letters;

    /** Text before and after its letters were changed, from a place to an end. */
    private record Tried(StyledText before, int from, int to, StyledText after, int end) {
    }

    private @Nullable Tried tried;

    private @Nullable Row selectionOr(@Nullable Row other) {
        return hasSelection() ? new Row(from(), to()) : other;
    }

    /** Changes the letters and style of a part in one step, or of what's typed next without one. */
    private void letters(@Nullable Row range, ChatFont font, UnaryOperator<Style> change) {
        Style next = change.apply(typingStyle());
        if (range == null || range.start() == range.end()) {
            letters = font;
            typing = next;
            return;
        }
        StyledText source = text;
        int start = range.start(), end = range.end();
        // Trying one font after another starts from the text as it was, as some have no capitals.
        if (tried != null && tried.from() == start && tried.end() == end && tried.after().equals(text)) {
            source = tried.before();
            end = tried.to();
        }
        StyledText part = font.apply(source.sub(start, end));
        part.restyle(0, part.length(), change);
        StyledText all = source.copy();
        all.replace(start, end, part);
        if (all.length() > maxLength && all.length() > text.length()) return;
        boolean selected = hasSelection();
        remember();
        int newEnd = start + part.length();
        tried = new Tried(source.copy(), start, end, all.copy(), newEnd);
        // The cursor stays if only the style changes.
        if (!all.string().equals(text.string())) {
            // Upside down text goes on at its left end.
            cursor = !selected && font == ChatFont.FLIPPED ? start : newEnd;
            anchor = selected ? start : cursor;
        }
        text = all;
        letters = selected ? null : font;
        typing = selected ? null : next;
        changed();
    }

    /** A color code or tag that isn't finished, which needs its letters as they are. */
    private static final Pattern OPEN_CODE = Pattern.compile("(?:[&§](?:#[0-9a-fA-F]{0,5})?|<(?:[/#!A-Za-z][^<>\\n]*)?)$");

    @Override
    public @Nullable Identifier currentFont() {
        return typingStyle().getFont() instanceof FontDescription.Resource r && !r.equals(FontDescription.DEFAULT) ? r.id() : null;
    }

    @Override
    public boolean hasShadows() {
        return true;
    }

    @Override
    public void shadow(int rgb) {
        restyleAll(s -> s.withShadowColor(0xFF000000 | rgb));
    }

    @Override
    public void resetShadow(boolean none) {
        restyleAll(none ? Style::withoutShadow : RichTextBox::withDefaultShadow);
    }

    @Override
    public @Nullable Integer currentShadow() {
        Integer shadow = typingStyle().getShadowColor();
        return shadow == null || shadow >>> 24 == 0 ? null : (Integer) (shadow & 0xFFFFFF);
    }

    /** The game's styles can't have their shadow color taken out, so this copies the rest. */
    private static Style withDefaultShadow(Style style) {
        if (style.getShadowColor() == null) return style;
        Style out = Style.EMPTY.withColor(style.getColor()).withClickEvent(style.getClickEvent()).withHoverEvent(style.getHoverEvent())
                .withInsertion(style.getInsertion());
        if (!style.getFont().equals(Style.EMPTY.getFont())) out = out.withFont(style.getFont());
        for (ChatFormatting f : new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.ITALIC, ChatFormatting.UNDERLINE,
                ChatFormatting.STRIKETHROUGH, ChatFormatting.OBFUSCATED}) {
            // Off and not set look the same, unless there's something to fall back on.
            if (has(style, f)) out = with(out, f, true);
            else if (!has(style.applyTo(with(Style.EMPTY, f, true)), f)) out = with(out, f, false);
        }
        return out;
    }

    /** The selection, or all of the text without one. */
    private void restyleAll(UnaryOperator<Style> change) {
        if (hasSelection() || text.isEmpty()) {
            restyle(change);
            return;
        }
        Style next = change.apply(typingStyle());
        remember();
        text.restyle(0, text.length(), change);
        typing = next;
        changed();
    }

    /** Turns the game's default italics off everywhere. */
    public void noItalics() {
        remember();
        text.restyle(0, text.length(), s -> s.withItalic(false));
        typing = typingStyle().withItalic(false);
        changed();
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean charTyped(CharacterEvent event) {
        int cp = event.codepoint();
        if (!isFocused() || cp < ' ' || cp == 127) return false;
        long now = System.currentTimeMillis();
        boolean goesOn = now - lastTyped < 1000 && !hasSelection();
        if (!goesOn) remember();
        Style style = typingStyle();
        if (rainbow) style = style.withColor(rainbowAt(from()));
        ChatFont font = currentLetters();
        boolean code = "&§<".indexOf(cp) >= 0 || OPEN_CODE.matcher(text.string().substring(0, from())).find();
        int at = from();
        insert(StyledText.of(Character.toString(code ? cp : font.type(cp)), style));
        typing = style;
        letters = font;
        lastTyped = now;
        if (font == ChatFont.FLIPPED && !code) {
            if (cursor > at) cursor = anchor = before(cursor);
            showCursor();
            return true;
        }
        if (cp == '>') readTag(style);
        else readCode(style);
        return true;
    }

    /** Rainbow mode: each typed letter gets the next color. */
    public static boolean rainbow() {
        return rainbow;
    }

    public static void setRainbow(boolean on) {
        rainbow = on;
    }

    /** Goes by the place in the line, so letters typed in between fit in. */
    private int rainbowAt(int pos) {
        int column = 0;
        while (pos - column > 0 && text.charAt(pos - column - 1) != '\n') column++;
        return Gradient.rainbow().at(column % RAINBOW_LETTERS / (double) RAINBOW_LETTERS);
    }

    /** Turns a code just typed into formatting. Undo brings the letters back. */
    private void readCode(Style before) {
        int size = 2;
        if (cursor >= 8 && text.charAt(cursor - 7) == '#') size = 8;
        if (cursor < size || !TextFormat.isCodeStart(text.charAt(cursor - size))) return;
        String code = text.sub(cursor - size, cursor).string();
        Style style;
        if (size == 8) {
            TextColor color = MiniText.color(code.substring(1));
            if (color == null) return;
            style = before.withColor(color);
        } else {
            ChatFormatting f = ChatFormatting.getByCode(Character.toLowerCase(code.charAt(1)));
            if (f == null) return;
            style = f == ChatFormatting.RESET ? plain : TextFormat.isColor(f) ? before.withColor(f) : before.applyFormat(f);
        }
        remember();
        text.replace(cursor - size, cursor, new StyledText());
        cursor = anchor = cursor - size;
        typing = style;
        changed();
    }

    /**
     * Turns a tag just typed into formatting. Colors, bold and the like go for what's typed next, as codes do.
     * Gradients need their letters, so they wait for the closing tag.
     */
    private void readTag(Style before) {
        String all = text.string().substring(0, cursor);
        int start = all.lastIndexOf('<');
        if (start < 0 || !all.endsWith(">") || start > 0 && all.charAt(start - 1) == '\\') return;
        String tag = all.substring(start);
        if (tag.startsWith("</")) {
            closeTag(tag.substring(2, tag.length() - 1).toLowerCase(Locale.ROOT), all, start, before);
            return;
        }
        if (MiniText.isGradient(tagName(tag)) || !MiniText.hasTags(tag)) return;
        Style style = tagName(tag).equals("reset") ? plain : MiniText.parse(tag + "x").styleAt(0).applyTo(before);
        if (tagName(tag).equals("reset")) openColors.clear();
        else if (MiniText.parse(tag + "x").styleAt(0).getColor() != null) openColors.add(new OpenColor(tagName(tag), before.getColor()));
        cutTag(start, style);
    }

    private void closeTag(String name, String all, int end, Style before) {
        if (MiniText.isGradient(name)) {
            for (int open = all.lastIndexOf('<', end - 1); open >= 0; open = all.lastIndexOf('<', open - 1)) {
                int inner = all.indexOf('>', open) + 1;
                if (inner > end) continue;
                String tag = all.substring(open, inner);
                if (!tagName(tag).equals(name) || !MiniText.hasTags(tag)) continue;
                paint(tag, open, inner, end);
                return;
            }
            return;
        }
        ChatFormatting decoration = MiniText.decoration(name);
        if (decoration != null) {
            if (has(before, decoration)) cutTag(end, with(before, decoration, null));
            return;
        }
        boolean isColor = name.equals("color") || name.equals("colour") || name.equals("c") || MiniText.color(name) != null;
        TextColor color = before.getColor();
        if (!isColor || color == null) return;
        // Back to the color before this one.
        for (int i = openColors.size() - 1; i >= 0; i--) {
            OpenColor open = openColors.get(i);
            if (!open.name().equals(name)) continue;
            openColors.subList(i, openColors.size()).clear();
            cutTag(end, before.withColor(open.before()));
            return;
        }
        int at = end;
        while (at > 0 && all.charAt(at - 1) != '\n' && color.equals(text.styleAt(at - 1).getColor())) at--;
        cutTag(end, before.withColor(at > 0 && all.charAt(at - 1) != '\n' ? text.styleAt(at - 1).getColor() : null));
    }

    /** Colors the letters between a gradient's tags and takes the tags out. Letters given their own color keep it. */
    private void paint(String tag, int open, int inner, int end) {
        Style outside = text.styleAt(open);
        StyledText letters = text.sub(inner, end);
        // Only the letters count here, whatever they'd mean as codes.
        StyledText painted = MiniText.parse(tag + letters.string().replaceAll("[<>&§\\\\]", "x"));
        StyledText out = new StyledText();
        for (int i = 0; i < letters.length(); i++) {
            Style own = letters.styleAt(i);
            boolean plain = java.util.Objects.equals(own.getColor(), outside.getColor());
            out.append(String.valueOf(letters.charAt(i)), plain ? own.withColor(painted.styleAt(i).getColor()) : own);
        }
        remember();
        text.replace(open, cursor, out);
        cursor = anchor = open + out.length();
        typing = outside;
        changed();
    }

    /** Takes out the tag between a place and the cursor, and goes on in another style. */
    private void cutTag(int start, Style next) {
        remember();
        text.replace(start, cursor, new StyledText());
        cursor = anchor = start;
        typing = next;
        changed();
    }

    private static String tagName(String tag) {
        return tag.substring(1, tag.length() - 1).split(":", 2)[0].toLowerCase(Locale.ROOT);
    }

    /** Tags still open once typing is over, such as a gradient without its end, count to the end of the text. */
    private void readOpenTags() {
        if (!MiniText.hasTags(text.string())) return;
        Style first = text.styleAt(0);
        boolean plain = true;
        for (int i = 1; i < text.length(); i++) plain &= text.styleAt(i).equals(first);
        if (plain) {
            // Written before tags worked here, or with another tool: all of it is still as typed.
            remember();
            text = MiniText.parse(text.string());
            text.restyle(0, text.length(), s -> s.applyTo(first));
            cursor = anchor = text.length();
            typing = null;
            changed();
            return;
        }
        for (int open = text.string().lastIndexOf('<'); open >= 0; open = open == 0 ? -1 : text.string().lastIndexOf('<', open - 1)) {
            int inner = text.string().indexOf('>', open) + 1;
            if (inner == 0 || open > 0 && text.charAt(open - 1) == '\\') continue;
            String tag = text.string().substring(open, inner);
            if (!MiniText.isGradient(tagName(tag)) || !MiniText.hasTags(tag)) continue;
            String close = "</" + tagName(tag) + ">";
            int end = text.string().toLowerCase(Locale.ROOT).indexOf(close, inner);
            cursor = anchor = end < 0 ? text.length() : end + close.length();
            paint(tag, open, inner, end < 0 ? text.length() : end);
        }
    }

    @Override
    public void setFocused(boolean focused) {
        boolean changes = isFocused() != focused;
        super.setFocused(focused);
        // The game only passes on typed letters while a text field says it has the focus.
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft != null) minecraft.onTextInputFocusChange(this, focused);
        if (changes) readOpenTags();
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!isFocused()) return false;
        boolean shift = event.hasShiftDown(), ctrl = event.hasControlDownWithQuirk();
        if (event.isSelectAll()) {
            anchor = 0;
            cursor = text.length();
            return true;
        }
        if (event.isCopy() || event.isCut()) {
            if (!hasSelection()) return true;
            copied = text.sub(from(), to());
            copiedCodes = copied.toCodes();
            Minecraft.getInstance().keyboardHandler.setClipboard(copiedCodes);
            if (event.isCut()) delete(from(), to());
            return true;
        }
        if (event.isPaste()) {
            paste(Minecraft.getInstance().keyboardHandler.getClipboard());
            return true;
        }
        if (event.isConfirmation()) {
            if (maxLines > 1) {
                remember();
                Style style = typingStyle();
                insert(StyledText.of("\n", style));
                typing = style;
            } else {
                readOpenTags();
            }
            return true;
        }
        if (event.isUp() || event.isDown()) {
            int dir = event.isUp() ? -1 : 1;
            if (event.hasAltDown()) {
                moveLine(dir);
                return true;
            }
            int row = rowOf(cursor) + dir;
            moveTo(row < 0 ? 0 : row >= rows().size() ? text.length()
                    : posAt(row, xOf(cursor) + indent(rows().get(row - dir)) - indent(rows().get(row))), shift);
            return true;
        }
        if (event.isLeft()) {
            moveTo(hasSelection() && !shift && !ctrl ? from() : ctrl ? word(cursor, -1) : before(cursor), shift);
            return true;
        }
        if (event.isRight()) {
            moveTo(hasSelection() && !shift && !ctrl ? to() : ctrl ? word(cursor, 1) : after(cursor), shift);
            return true;
        }
        switch (event.key()) {
            case InputConstants.KEY_BACKSPACE -> delete(hasSelection() ? from() : ctrl ? word(cursor, -1) : before(cursor), to());
            case InputConstants.KEY_DELETE -> delete(from(), hasSelection() ? to() : ctrl ? word(cursor, 1) : after(cursor));
            case InputConstants.KEY_HOME -> moveTo(ctrl ? 0 : rows().get(rowOf(cursor)).start(), shift);
            case InputConstants.KEY_END -> moveTo(ctrl ? text.length() : posAt(rowOf(cursor), Double.MAX_VALUE), shift);
            default -> {
                if (!ctrl) return false;
                switch (event.key()) {
                    case InputConstants.KEY_Z -> {
                        if (shift) redo();
                        else undo();
                    }
                    case InputConstants.KEY_Y -> redo();
                    case InputConstants.KEY_B -> toggleTyping(ChatFormatting.BOLD);
                    case InputConstants.KEY_I -> toggleTyping(ChatFormatting.ITALIC);
                    case InputConstants.KEY_U -> toggleTyping(ChatFormatting.UNDERLINE);
                    default -> {
                        return false;
                    }
                }
            }
        }
        return true;
    }

    private int posAt(MouseButtonEvent event) {
        return posAt((int) Math.floor((event.y() - getY() - top()) / LINE) + scroll, event.x() - getX() - PAD + shift);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!visible || !isMouseOver(event.x(), event.y())) return false;
        int pos = posAt(event);
        if (doubleClick) {
            int end = pos;
            while (end < text.length() && !Character.isWhitespace(text.charAt(end))) end++;
            moveTo(pos == 0 || Character.isWhitespace(text.charAt(pos - 1)) ? pos : word(pos, -1), false);
            moveTo(end, true);
        } else {
            moveTo(pos, event.hasShiftDown());
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        moveTo(posAt(event), true);
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        return false;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        if (!isMouseOver(x, y)) return false;
        scroll = Math.clamp(scroll - (int) Math.signum(dy) * 2, 0, Math.max(0, rows().size() - visibleRows()));
        return true;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void extractWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        var font = GuiUtil.font();
        g.fill(getX(), getY(), getX() + width, getY() + height, background);
        g.outline(getX(), getY(), width, height, isFocused() ? StyleManager.get().accentColor() : StyleManager.get().mutedColor());
        g.enableScissor(getX() + 1, getY() + 1, getX() + width - 1, getY() + height - 1);
        // Shadows blur dark text on paper.
        boolean dark = (background & 0xFF) < 0x80;
        List<Row> all = rows();
        int cursorRow = rowOf(cursor);
        for (int r = scroll; r < Math.min(all.size(), scroll + visibleRows() + 1); r++) {
            Row row = all.get(r);
            int y = getY() + top() + (r - scroll) * LINE, left = getX() + PAD - Math.round(shift);
            float x = left;
            for (int i = row.start(); i <= row.end(); i++) {
                boolean selected = i >= from() && i < to();
                if (i == row.end()) {
                    // The selected line break.
                    if (selected && i < text.length() && text.charAt(i) == '\n') g.fill((int) x, y - 1, (int) x + 4, y + LINE - 1, 0xA03060C0);
                    break;
                }
                float w = width(i);
                if (selected) g.fill((int) Math.floor(x), y - 1, (int) Math.ceil(x + w), y + LINE - 1, 0xA03060C0);
                if (text.styleAt(i).isObfuscated()) g.fill((int) Math.floor(x), y + 8, (int) Math.ceil(x + w), y + 9, 0x80FF55FF);
                x += w;
            }
            FormattedCharSequence line = sink -> {
                for (int i = row.start(); i < row.end(); i = after(i)) if (!sink.accept(i, shown(i), text.codePointAt(i))) return false;
                return true;
            };
            g.text(font, line, left, y, dark ? 0xFFFFFFFF : 0xFF000000, dark);
            if (r == cursorRow && isFocused() && System.currentTimeMillis() / 500 % 2 == 0) {
                int cx = left + Math.round(xOf(cursor));
                g.fill(cx, y - 1, cx + 1, y + LINE - 1, dark ? 0xFFFFFFFF : 0xFF000000);
            }
        }
        g.disableScissor();
        if (all.size() > visibleRows()) {
            int bar = Math.max(8, height * visibleRows() / all.size());
            int by = getY() + (height - bar) * scroll / Math.max(1, all.size() - visibleRows());
            g.fill(getX() + width - 3, by, getX() + width - 1, by + bar, StyleManager.get().accentColor());
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
    }
}
