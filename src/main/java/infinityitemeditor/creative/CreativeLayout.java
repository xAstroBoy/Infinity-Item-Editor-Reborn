package infinityitemeditor.creative;

/**
 * Where everything goes in the editor's creative inventory: a compact, centred window with every
 * tab as an icon on the left, a box for each group, the item grid, the hotbar and a row of
 * buttons. Only numbers, no drawing, so it can be checked without the game. Positions are
 * relative to the window.
 */
public final class CreativeLayout {
    public static final int SLOT = 18;
    /** A tab's square: the biggest that shows every tab, so its icon has room around it. */
    public static final int MIN_TAB = 20, MAX_TAB = 22;
    public static final int MIN_TAB_COLS = 3, MAX_TAB_COLS = 8;
    /** Between two groups: more when there is room left over. */
    public static final int MIN_BOX_GAP = 2, MAX_BOX_GAP = 10;
    public static final int PAD = 6;
    public static final int HEADER = 16;
    public static final int GAP = 4;
    public static final int BUTTON_H = 18;
    public static final int COLS = 9;
    public static final int MIN_ROWS = 6;
    public static final int MAX_ROWS = 9;
    /** The tabs' scrollbar with the gap beside it; only there when they don't fit. */
    public static final int TAB_BAR = 8;
    /** The grid, a gap and the scrollbar. */
    public static final int CONTENT_W = COLS * SLOT + 6 + 12;
    /** Room kept free around the window. */
    public static final int MARGIN = 4;
    public static final int EDIT = 0, SAVE = 1, UNDO = 2, LOCK = 3, INVENTORY = 4;

    /** How many rows of grid slots the open creative inventory has; the game's own is 5. */
    public static int activeRows = 5;
    /** How many rows of grid slots the last creative inventory was built with. */
    public static int builtRows = 5;

    public record Rect(int x, int y, int w, int h) {
        public int right() {
            return x + w;
        }

        public int bottom() {
            return y + h;
        }

        public boolean contains(double px, double py) {
            return px >= x && py >= y && px < x + w && py < y + h;
        }

        public boolean overlaps(Rect o) {
            return x < o.right() && o.x < right() && y < o.bottom() && o.y < bottom();
        }

        public boolean inside(Rect o) {
            return x >= o.x && y >= o.y && right() <= o.right() && bottom() <= o.bottom();
        }
    }

    /** False when the window is too small: the vanilla screen is used instead. */
    public final boolean fits;
    public final int width, height;
    public final int rows;
    public final int tabCols;
    /** A tab's width and height. */
    public final int tab;
    /** The room for the tabs, and for their scrollbar. */
    public final Rect sidebar;
    /** The frame around each group's tabs, before scrolling; null for an empty group. */
    public final Rect[] boxes;
    /** One per tab, before scrolling. */
    public final Rect[] tabs;
    /** How far the tabs can scroll; 0 when all of them fit. */
    public final int maxTabScroll;
    public final Rect header;
    public final Rect grid;
    public final Rect scrollbar;
    public final Rect hotbar;
    public final Rect[] buttons;
    /** The delete slot's frame, in the same place on every tab. */
    public final Rect delete;

    private CreativeLayout(boolean fits, int rows, int tabCols, int tab, int[] groups) {
        this.fits = fits;
        this.rows = rows;
        this.tabCols = tabCols;
        this.tab = tab;
        width = widthFor(tabCols, tab, groups, rows);
        height = fixed() + rows * SLOT;
        int sideH = height - 2 * PAD;
        int tabsH = tabsHeight(groups, tabCols, tab, MIN_BOX_GAP);
        maxTabScroll = Math.max(0, tabsH - sideH);
        int boxW = tabCols * tab + 2;
        sidebar = new Rect(PAD, PAD, boxW + (maxTabScroll > 0 ? TAB_BAR : 0), sideH);

        int used = 0, count = 0;
        for (int n : groups) {
            count += n;
            if (n > 0) used++;
        }
        // What is left over goes between the groups, so the last one ends with the window.
        int gap = used < 2 ? 0 : Math.min(MAX_BOX_GAP, MIN_BOX_GAP + Math.max(0, sideH - tabsH) / (used - 1));
        boxes = new Rect[groups.length];
        tabs = new Rect[count];
        int y = PAD, index = 0;
        for (int g = 0; g < groups.length; g++) {
            if (groups[g] == 0) continue;
            boxes[g] = new Rect(PAD, y, boxW, (groups[g] + tabCols - 1) / tabCols * tab + 2);
            for (int i = 0; i < groups[g]; i++) {
                tabs[index++] = new Rect(PAD + 1 + i % tabCols * tab, y + 1 + i / tabCols * tab, tab, tab);
            }
            y = boxes[g].bottom() + gap;
        }

        int cx = sidebar.right() + 6;
        header = new Rect(cx, PAD, CONTENT_W, HEADER - 2);
        grid = new Rect(cx, PAD + HEADER, COLS * SLOT, rows * SLOT);
        scrollbar = new Rect(cx + COLS * SLOT + 6, grid.y, 12, grid.h);
        hotbar = new Rect(cx, grid.bottom() + GAP, COLS * SLOT, SLOT);
        delete = new Rect(cx + CONTENT_W - SLOT, hotbar.y, SLOT, SLOT);
        // Edit and Save with their names, then Undo, Lock and the survival inventory as square icons.
        int by = hotbar.bottom() + GAP, square = BUTTON_H + 3;
        int wide = (CONTENT_W - 3 * square - 3) / 2, right = cx + CONTENT_W;
        buttons = new Rect[]{
                new Rect(cx, by, wide, BUTTON_H),
                new Rect(cx + wide + 3, by, wide, BUTTON_H),
                new Rect(right - 2 * square - BUTTON_H, by, BUTTON_H, BUTTON_H),
                new Rect(right - square - BUTTON_H, by, BUTTON_H, BUTTON_H),
                new Rect(right - BUTTON_H, by, BUTTON_H, BUTTON_H)};
    }

    /** Everything above and below the grid. */
    private static int fixed() {
        return PAD + HEADER + GAP + SLOT + GAP + BUTTON_H + PAD;
    }

    private static int tabsHeight(int[] groups, int cols, int tab, int gap) {
        int h = 0;
        for (int n : groups) if (n > 0) h += (n + cols - 1) / cols * tab + 2 + gap;
        return Math.max(0, h - gap);
    }

    private static int widthFor(int cols, int tab, int[] groups, int rows) {
        boolean scrolls = tabsHeight(groups, cols, tab, MIN_BOX_GAP) > fixed() + rows * SLOT - 2 * PAD;
        return PAD + cols * tab + 2 + (scrolls ? TAB_BAR : 0) + 6 + CONTENT_W + PAD;
    }

    /** The layout for a screen of this size (in GUI units) with these many tabs in each group. */
    public static CreativeLayout compute(int screenW, int screenH, int[] groups) {
        int rows = Math.min(MAX_ROWS, (screenH - 2 * MARGIN - fixed()) / SLOT);
        int room = screenW - 2 * MARGIN;
        if (rows < MIN_ROWS || widthFor(MIN_TAB_COLS, MIN_TAB, groups, rows) > room) {
            return new CreativeLayout(false, MIN_ROWS, MIN_TAB_COLS, MIN_TAB, groups);
        }
        int sideH = fixed() + rows * SLOT - 2 * PAD;
        // The fewest columns that show every tab, with the biggest squares.
        int widest = MIN_TAB_COLS;
        for (int cols = MIN_TAB_COLS; cols <= MAX_TAB_COLS; cols++) {
            for (int tab = MAX_TAB; tab >= MIN_TAB; tab--) {
                if (widthFor(cols, tab, groups, rows) > room) continue;
                if (tabsHeight(groups, cols, tab, MIN_BOX_GAP) <= sideH) return new CreativeLayout(true, rows, cols, tab, groups);
                if (tab == MIN_TAB) widest = cols;
            }
        }
        // Too many tabs for this screen: they scroll.
        return new CreativeLayout(true, rows, widest, MIN_TAB, groups);
    }

    public Rect tabBar() {
        return new Rect(sidebar.right() - 6, sidebar.y, 6, sidebar.h);
    }

    public Rect tabThumb(int scroll) {
        int h = Math.max(15, sidebar.h * sidebar.h / (sidebar.h + maxTabScroll));
        return new Rect(tabBar().x, sidebar.y + (maxTabScroll == 0 ? 0 : (sidebar.h - h) * scroll / maxTabScroll), 6, h);
    }

    /** The tabs' scroll position for the mouse dragging their scrollbar. */
    public int tabScrollAt(double mouseY) {
        int h = tabThumb(0).h;
        return (int) Math.round(Math.clamp((mouseY - sidebar.y - h / 2.0) / (sidebar.h - h), 0.0, 1.0) * maxTabScroll);
    }

    /** Left edge of the item in a grid slot (the frame is one unit bigger all around). */
    public int gridX(int containerSlot) {
        return grid.x + 1 + (containerSlot % COLS) * SLOT;
    }

    public int gridY(int containerSlot) {
        return grid.y + 1 + (containerSlot / COLS) * SLOT;
    }

    public int hotbarX(int slot) {
        return hotbar.x + 1 + slot * SLOT;
    }

    public int hotbarY() {
        return hotbar.y + 1;
    }

    /**
     * The search field: as wide as the tab's title leaves, within limits. The title is only
     * drawn when it fits whole beside it ({@link #titleFits}), never cut.
     */
    public Rect search(int titleWidth) {
        int w = Math.clamp(CONTENT_W - titleWidth - 6, 64, 96);
        return new Rect(header.right() - w, header.y, w, header.h);
    }

    public boolean titleFits(int titleWidth) {
        return titleWidth + 6 + search(titleWidth).w <= CONTENT_W;
    }

    /** The scrollbar handle for a scroll position from 0 to 1. */
    public Rect thumb(float scroll) {
        return new Rect(scrollbar.x, scrollbar.y + (int) ((scrollbar.h - 15) * scroll), 12, 15);
    }

    /** The scroll position for the mouse dragging the handle. */
    public float scrollAt(double mouseY) {
        return Math.clamp((float) (mouseY - scrollbar.y - 7.5) / (scrollbar.h - 15f), 0f, 1f);
    }

    /**
     * Where a slot of the survival inventory tab goes: the game's own arrangement, moved so its
     * hotbar is this window's hotbar. Takes the game's position in its 195x136 picture.
     */
    public int inventoryX(int vanillaX) {
        return hotbar.x + 1 + vanillaX - 9;
    }

    public int inventoryY(int vanillaY) {
        int y = hotbar.y + 1 + vanillaY - 112;
        // The armor, the offhand and the player sit in the middle of the room above the main slots.
        return vanillaY < 54 ? y - Math.max(0, hotbar.y - 105 - grid.y) / 2 : y;
    }

    /** The box the player is drawn in, on the survival inventory tab. */
    public Rect doll() {
        return new Rect(inventoryX(73), inventoryY(6), 32, 43);
    }
}
