package infinityitemeditor.gui.widget;

import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.StyledText;
import infinityitemeditor.gui.GuiUtil;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.util.FormattedCharSequence;
import org.jspecify.annotations.Nullable;

import java.util.BitSet;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Text typed right on a sign: always four centered lines, and words that don't fit go on in the next one. */
public class SignBox extends RichTextBox {
    public static final int LINES = 4;
    private static final Pattern TAG = Pattern.compile("</?[A-Za-z#!][^<>\\n]*>?");

    private final int lineHeight, lineWidth, color;
    /** The middle of the text on the screen, and how much bigger than normal it's drawn. */
    private float centerX, centerY, scale = 1;
    /** Where text is being put in, or -1. */
    private int inserting = -1;

    /** @param text four lines */
    public SignBox(StyledText text, int lineHeight, int lineWidth, int color, Runnable onChange) {
        super(text, LINES, 1000, Style.EMPTY.withColor(color & 0xFFFFFF), 0xFFFFFFFF, onChange);
        this.lineHeight = lineHeight;
        this.lineWidth = lineWidth;
        this.color = 0xFF000000 | color;
        moveTo(rows().getFirst().end(), false);
    }

    public void place(int x, int y, int w, int h, float centerX, float centerY, float scale) {
        this.centerX = centerX;
        this.centerY = centerY;
        this.scale = scale;
        place(x, y, w, h);
    }

    // ---------------------------------------------------------------- layout

    @Override
    protected float wrapWidth() {
        return Float.MAX_VALUE;
    }

    private float widthOf(Row row) {
        float w = 0;
        for (int i = row.start(); i < row.end(); i++) w += width(i);
        return w;
    }

    @Override
    protected float indent(Row row) {
        return -(Math.round(widthOf(row)) / 2);
    }

    @Override
    protected @Nullable Row buttonRange() {
        // The line that's being written.
        Row row = rows().get(rowOf(cursor));
        return row.start() == row.end() ? null : row;
    }

    /** Signs draw their letters flat. */
    @Override
    public boolean hasShadows() {
        return false;
    }

    // ---------------------------------------------------------------- four lines

    private int breaks() {
        return (int) text.string().chars().filter(c -> c == '\n').count();
    }

    /** Drops the empty lines at the end, so there's room for new ones. */
    private void trimEnd() {
        while (text.length() > to() && text.charAt(text.length() - 1) == '\n') text.replace(text.length() - 1, text.length(), new StyledText());
    }

    @Override
    protected void insert(StyledText added) {
        trimEnd();
        inserting = from();
        super.insert(added);
        inserting = -1;
    }

    @Override
    protected void tidy() {
        fit();
        for (int breaks = breaks(); breaks < LINES - 1; breaks++) text.append("\n", Style.EMPTY);
    }

    /** Moves what's too wide to the next line. With all lines in use, what was typed is left out instead. */
    private void fit() {
        for (int guard = 0; guard < 2000; guard++) {
            Row row = tooWide();
            if (row == null) return;
            int cut = cut(row), end = row.end();
            boolean full = breaks() >= LINES - 1;
            boolean nextEmpty = end < text.length() && (end + 1 == text.length() || text.charAt(end + 1) == '\n');
            if (full && !nextEmpty) {
                if (inserting < 0 || cursor <= inserting || cursor < row.start() || cursor > end) return;
                int at = before(cursor);
                text.replace(at, cursor, new StyledText());
                cursor = anchor = at;
                continue;
            }
            if (cut <= row.start()) return;
            int space = cut;
            while (space > row.start() && text.charAt(space) != ' ') space--;
            if (space > row.start()) {
                text.replace(space, space + 1, StyledText.of("\n", text.styleAt(space)));
            } else {
                text.replace(cut, cut, StyledText.of("\n", text.styleAt(cut)));
                if (cursor > cut) cursor++;
                if (anchor > cut) anchor++;
                end++;
            }
            if (full) {
                text.replace(end, end + 1, new StyledText());
                if (cursor > end) cursor--;
                if (anchor > end) anchor--;
            }
        }
    }

    private @Nullable Row tooWide() {
        int start = 0;
        for (int i = 0; i <= text.length(); i++) {
            if (i < text.length() && text.charAt(i) != '\n') continue;
            Row row = new Row(start, i);
            if (cut(row) < i) return row;
            start = i + 1;
        }
        return null;
    }

    /** The first letter that doesn't fit, or the line's end. Tags still being typed don't take up room. */
    private int cut(Row row) {
        BitSet tags = new BitSet();
        String line = text.string().substring(row.start(), row.end());
        Matcher m = TAG.matcher(line);
        while (m.find()) {
            String tag = m.group();
            boolean counts = tag.endsWith(">") ? tag.startsWith("</") || MiniText.hasTags(tag) : row.start() + m.end() == cursor;
            if (counts) tags.set(m.start(), m.end());
        }
        float w = 0;
        for (int i = row.start(); i < row.end(); i++) {
            if (tags.get(i - row.start())) continue;
            w += width(i);
            if (w > lineWidth) return i;
        }
        return row.end();
    }

    // ---------------------------------------------------------------- input

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (isFocused() && event.isConfirmation()) {
            int last = text.length();
            while (last > to() && text.charAt(last - 1) == '\n') last--;
            if (text.string().substring(0, last).chars().filter(c -> c == '\n').count() >= LINES - 1) {
                // No line to add: on to the next one, as the game's own screen does.
                moveTo(rows().get((rowOf(cursor) + 1) % LINES).end(), false);
                return true;
            }
        }
        return super.keyPressed(event);
    }

    private int posAt(double x, double y) {
        int row = Math.clamp((int) Math.floor((y - centerY) / scale / lineHeight + LINES / 2.0), 0, LINES - 1);
        return posAt(row, (x - centerX) / scale - indent(rows().get(row)));
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (!isMouseOver(event.x(), event.y())) return false;
        int pos = posAt(event.x(), event.y());
        if (!doubleClick) {
            moveTo(pos, event.hasShiftDown());
            return true;
        }
        int start = pos, end = pos;
        while (start > 0 && !Character.isWhitespace(text.charAt(start - 1))) start--;
        while (end < text.length() && !Character.isWhitespace(text.charAt(end))) end++;
        moveTo(start, false);
        moveTo(end, true);
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        moveTo(posAt(event.x(), event.y()), true);
        return true;
    }

    @Override
    public boolean mouseScrolled(double x, double y, double dx, double dy) {
        return false;
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void extractWidget(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.pose().pushMatrix();
        g.pose().translate(centerX, centerY);
        g.pose().scale(scale, scale);
        List<Row> all = rows();
        int cursorRow = rowOf(cursor);
        for (int r = 0; r < all.size(); r++) {
            Row row = all.get(r);
            int left = (int) indent(row), y = r * lineHeight - LINES * lineHeight / 2;
            float x = left;
            for (int i = row.start(); i < row.end(); i++) {
                float w = width(i);
                int x0 = (int) Math.floor(x), x1 = (int) Math.ceil(x + w);
                if (i >= from() && i < to()) g.fill(x0, y - 1, x1, y + lineHeight - 1, 0xA03060C0);
                if (text.styleAt(i).isObfuscated()) g.fill(x0, y + 8, x1, y + 9, 0x80FF55FF);
                x += w;
            }
            FormattedCharSequence line = sink -> {
                for (int i = row.start(); i < row.end(); i = after(i)) if (!sink.accept(i, shown(i), text.codePointAt(i))) return false;
                return true;
            };
            g.text(GuiUtil.font(), line, left, y, color, false);
            // Signs leave out what doesn't fit.
            if (cut(row) < row.end()) g.fill(left, y + lineHeight - 1, (int) x, y + lineHeight, 0xFFFF5555);
            if (r == cursorRow && isFocused() && System.currentTimeMillis() / 500 % 2 == 0) {
                int cx = left + Math.round(xOf(cursor));
                g.fill(cx, y - 1, cx + 1, y + lineHeight - 1, color);
            }
        }
        g.pose().popMatrix();
    }
}
