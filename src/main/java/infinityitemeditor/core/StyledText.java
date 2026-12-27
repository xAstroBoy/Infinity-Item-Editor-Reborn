package infinityitemeditor.core;

import infinityitemeditor.compat.McCompat;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.UnaryOperator;

/** Text with a style on every character, for editing. */
public final class StyledText {
    private final StringBuilder text = new StringBuilder();
    private final List<Style> styles = new ArrayList<>();

    public static StyledText of(String text, Style style) {
        return new StyledText().append(text, style);
    }

    public static StyledText of(Component component) {
        StyledText out = new StyledText();
        McCompat.visitStyled(component, (FormattedText.StyledContentConsumer<Object>) (style, content) -> {
            out.append(content, style);
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    /** One text line per component. */
    public static StyledText ofLines(List<Component> lines) {
        StyledText out = new StyledText();
        for (int i = 0; i < lines.size(); i++) {
            StyledText line = of(lines.get(i));
            if (i > 0) out.append("\n", out.isEmpty() ? Style.EMPTY : out.styles.getLast());
            out.append(line);
        }
        return out;
    }

    public StyledText append(String s, Style style) {
        text.append(s);
        for (int i = 0; i < s.length(); i++) styles.add(style);
        return this;
    }

    public StyledText append(StyledText other) {
        text.append(other.text);
        styles.addAll(other.styles);
        return this;
    }

    public StyledText copy() {
        return new StyledText().append(this);
    }

    public int length() {
        return text.length();
    }

    public boolean isEmpty() {
        return text.isEmpty();
    }

    public char charAt(int i) {
        return text.charAt(i);
    }

    public int codePointAt(int i) {
        return text.codePointAt(i);
    }

    public Style styleAt(int i) {
        return styles.get(i);
    }

    public String string() {
        return text.toString();
    }

    public StyledText sub(int from, int to) {
        StyledText out = new StyledText();
        out.text.append(text, from, to);
        out.styles.addAll(styles.subList(from, to));
        return out;
    }

    public void replace(int from, int to, StyledText with) {
        text.replace(from, to, with.string());
        styles.subList(from, to).clear();
        styles.addAll(from, with.styles);
    }

    public void restyle(int from, int to, UnaryOperator<Style> change) {
        for (int i = from; i < to; i++) styles.set(i, change.apply(styles.get(i)));
    }

    /** Colors a part from one color to the next, by letter. */
    public void gradient(int from, int to, Gradient gradient) {
        int letters = text.codePointCount(from, to), n = 0;
        for (int i = from; i < to; ) {
            int size = Character.charCount(text.codePointAt(i));
            int rgb = gradient.at(letters == 1 ? 0 : n / (double) (letters - 1));
            if (!Character.isWhitespace(text.charAt(i))) restyle(i, i + size, s -> s.withColor(rgb));
            i += size;
            n++;
        }
    }

    /** The parts between line breaks; always at least one. */
    public List<StyledText> lines() {
        List<StyledText> out = new ArrayList<>();
        int start = 0;
        for (int i = 0; i <= length(); i++) {
            if (i == length() || charAt(i) == '\n') {
                out.add(sub(start, i));
                start = i + 1;
            }
        }
        return out;
    }

    public MutableComponent toComponent() {
        List<MutableComponent> parts = new ArrayList<>();
        int start = 0;
        for (int i = 1; i <= length(); i++) {
            if (i == length() || !styles.get(i).equals(styles.get(start))) {
                parts.add(Component.literal(text.substring(start, i)).withStyle(styles.get(start)));
                start = i;
            }
        }
        if (parts.size() == 1) return parts.getFirst();
        MutableComponent root = Component.empty();
        parts.forEach(root::append);
        return root;
    }

    /** With the formatting written as {@code &} codes. */
    public String toCodes() {
        StringBuilder out = new StringBuilder();
        for (StyledText line : lines()) out.append(out.isEmpty() ? "" : "\n").append(TextFormat.toLegacy(line.toComponent()));
        return out.toString();
    }

    @Override
    public boolean equals(Object other) {
        return other instanceof StyledText t && text.compareTo(t.text) == 0 && styles.equals(t.styles);
    }

    @Override
    public int hashCode() {
        return text.toString().hashCode();
    }
}
