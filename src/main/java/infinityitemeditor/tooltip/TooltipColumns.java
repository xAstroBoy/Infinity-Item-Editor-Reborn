package infinityitemeditor.tooltip;

import org.jspecify.annotations.Nullable;

/** Places the lines of a tall tooltip in columns. Only numbers, so it can be checked without the game. */
public final class TooltipColumns {
    private static final int MAX_COLUMNS = 6;
    private static final int GAP = 10;

    /** Where each line goes; x is -1 for an empty line left out at the top of a column. */
    public final int[] x, y;
    /** The width of the column each line is in. */
    public final int[] columnWidth;
    public int width, height;
    public float scale = 1f;

    private TooltipColumns(int lines) {
        x = new int[lines];
        y = new int[lines];
        columnWidth = new int[lines];
    }

    /** Null when the lines fit as they are, one below the other. */
    public static @Nullable TooltipColumns compute(int[] widths, int[] heights, int maxW, int maxH) {
        int total = 0, widest = 0, tallest = 1;
        for (int i = 0; i < widths.length; i++) {
            total += heights[i];
            widest = Math.max(widest, widths[i]);
            tallest = Math.max(tallest, heights[i]);
        }
        if (total <= maxH && widest <= maxW) return null;
        TooltipColumns best = null;
        for (int count = 1; count <= MAX_COLUMNS; count++) {
            // The lowest column height that needs no more columns than this.
            int low = Math.max(tallest, total / count), high = total;
            while (low < high) {
                int middle = (low + high) / 2;
                if (place(widths, heights, middle, null) <= count) high = middle;
                else low = middle + 1;
            }
            TooltipColumns layout = new TooltipColumns(widths.length);
            place(widths, heights, low, layout);
            layout.scale = Math.min(1f, Math.min(maxW / (float) layout.width, maxH / (float) layout.height));
            if (best == null || layout.scale > best.scale + 0.01f) best = layout;
            if (best.scale >= 1f) break;
        }
        return best;
    }

    /** Fills columns of at most this height from left to right. Returns how many it took. */
    private static int place(int[] widths, int[] heights, int columnH, @Nullable TooltipColumns out) {
        int columns = 1, left = 0, top = 0, columnW = 0, first = 0, tallest = 0;
        for (int i = 0; i < widths.length; i++) {
            if (top > 0 && top + heights[i] > columnH) {
                if (out != null) java.util.Arrays.fill(out.columnWidth, first, i, columnW);
                left += columnW + GAP;
                columns++;
                top = columnW = 0;
                first = i;
            }
            boolean skip = top == 0 && i > 0 && widths[i] == 0;
            if (out != null) {
                out.x[i] = skip ? -1 : left;
                out.y[i] = top;
            }
            if (skip) continue;
            top += heights[i];
            tallest = Math.max(tallest, top);
            columnW = Math.max(columnW, widths[i]);
        }
        if (out != null) {
            java.util.Arrays.fill(out.columnWidth, first, widths.length, columnW);
            out.width = Math.max(1, left + columnW);
            out.height = Math.max(1, tallest);
        }
        return columns;
    }
}
