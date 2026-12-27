package infinityitemeditor.gui;

import infinityitemeditor.core.ChatStyle;
import infinityitemeditor.core.Gradient;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.widget.StyleTarget;
import infinityitemeditor.mixin.EditBoxAccessor;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.TextColor;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/** Writes formatting for chat into a text field: tags around a selection, or a code at the cursor. */
public record CodeStyler(Supplier<EditBox> field, BooleanSupplier wholeMessage) implements StyleTarget {
    private void wrap(String before, String after) {
        EditBox box = field.get();
        int cursor = box.getCursorPosition(), anchor = ((EditBoxAccessor) box).infinityitemeditor$highlightPos();
        int from = Math.min(cursor, anchor), to = Math.max(cursor, anchor);
        String value = box.getValue();
        put(box, value.substring(0, from) + before + value.substring(from, to) + after + value.substring(to),
                from + before.length(), from + before.length() + to - from);
    }

    private static void put(EditBox box, String value, int from, int to) {
        box.setValue(value);
        int end = box.getValue().length();
        box.setCursorPosition(Math.min(to, end));
        box.setHighlightPos(Math.min(from, end));
    }

    private boolean hasSelection() {
        return !field.get().getHighlighted().isEmpty();
    }

    private static String name(ChatFormatting format) {
        return format == ChatFormatting.UNDERLINE ? "underlined" : format.name().toLowerCase(Locale.ROOT);
    }

    @Override
    public boolean isOn(ChatFormatting format) {
        return false;
    }

    @Override
    public void toggle(ChatFormatting format) {
        if (hasSelection()) wrap("<" + name(format) + ">", "</" + name(format) + ">");
        else field.get().insertText("&" + TextFormat.codeChar(format));
    }

    @Override
    public void color(TextColor color) {
        ChatFormatting named = TextFormat.namedFormat(color);
        String tag = named != null ? name(named) : MiniText.hex(color.getValue());
        if (hasSelection()) wrap("<" + tag + ">", "</" + tag + ">");
        else field.get().insertText(named != null ? "&" + TextFormat.codeChar(named) : "&" + tag);
    }

    @Override
    public void gradient(Gradient gradient) {
        EditBox box = field.get();
        String value = box.getValue();
        if (hasSelection()) {
            int cursor = box.getCursorPosition(), anchor = ((EditBoxAccessor) box).infinityitemeditor$highlightPos();
            int from = Math.min(cursor, anchor), to = Math.max(cursor, anchor);
            String colored = MiniText.gradient(value.substring(from, to), gradient);
            put(box, value.substring(0, from) + colored + value.substring(to), from, from + colored.length());
            return;
        }
        boolean message = wholeMessage.getAsBoolean();
        String inside = message && !value.contains(ChatStyle.MESSAGE) ? value + ChatStyle.MESSAGE : value;
        if (inside.isEmpty()) return;
        // The message isn't known yet, so only a <gradient> tag can color it.
        Gradient usable = message && gradient.evenColors() == null
                ? Gradient.even(java.util.stream.IntStream.range(0, 9).mapToObj(i -> gradient.at(i / 8.0)).toList()) : gradient;
        String colored = MiniText.gradient(inside, usable);
        put(box, colored, colored.length(), colored.length());
    }

    @Override
    public void clear() {
        rewrite(s -> MiniText.parse(s).string());
    }

    @Override
    public void strip(Part part) {
        if (part == Part.COLORS || part == Part.FORMATS) rewrite(s -> MiniText.strip(s, part == Part.FORMATS));
    }

    /** Changes the selection, or all of it without one. */
    private void rewrite(UnaryOperator<String> change) {
        EditBox box = field.get();
        String value = box.getValue();
        if (!hasSelection()) {
            String plain = change.apply(value);
            put(box, plain, plain.length(), plain.length());
            return;
        }
        int cursor = box.getCursorPosition(), anchor = ((EditBoxAccessor) box).infinityitemeditor$highlightPos();
        int from = Math.min(cursor, anchor), to = Math.max(cursor, anchor);
        String plain = change.apply(value.substring(from, to));
        put(box, value.substring(0, from) + plain + value.substring(to), from, from + plain.length());
    }
}
