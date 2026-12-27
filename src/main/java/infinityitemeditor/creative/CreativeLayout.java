package infinityitemeditor.creative;

/**
 * Where everything goes in the editor's creative inventory: a compact, centred window with every
 * tab as an icon on the left, the item grid, the hotbar and a row of buttons. Only numbers, no
 * drawing, so it can be checked without the game. Positions are relative to the window.
 */
public final class CreativeLayout {
    public static final int SLOT = 18;
    public static final int TAB = 20;
    public static final int PAD = 6;
    public static final int HEADER = 16;
    public static final int GAP = 4;
    public static final int BUTTON_H = 18;
    public static final int CAPTION = 9;
    public static final int COLS = 9;
    public static final int MIN_ROWS = 6;
    public static final int MAX_ROWS = 9;
    public static final int MIN_TAB_COLS = 3;
    public static final int MAX_TAB_COLS = 8;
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
    public final Rect sidebar;
    public final Rect header;
    public final Rect grid;
    public final Rect scrollbar;
    public final Rect hotbar;
    public final Rect[] buttons;
    /** The delete slot's frame, in the same place on every tab. */
    public final Rect delete;
    /** One per tab, in sidebar coordinates before scrolling. */
    public final Rect[] tabs;
    /** One per group, or null when the group has no caption. */
    public final Rect[] captions;
    /** How far the tab list can scroll; 0 when every tab fits. */
    public final int maxTabScroll;

    private CreativeLayout(boolean fits, int rows, int tabCols, int[] groups) {
        this.fits = fits;
        this.rows = rows;
        this.tabCols = tabCols;
        int sideW = tabCols * TAB;
        width = PAD + sideW + 6 + CONTENT_W + PAD;
        height = PAD + HEADER + rows * SLOT + GAP + SLOT + GAP + BUTTON_H + PAD;
        sidebar = new Rect(PAD, PAD, sideW, height - 2 * PAD - BUTTON_H - GAP);
        int cx = PAD + sideW + 6;
        header = new Rect(cx, PAD, CONTENT_W, HEADER - 2);
        grid = new Rect(cx, PAD + HEADER, COLS * SLOT, rows * SLOT);
        scrollbar = new Rect(cx + COLS * SLOT + 6, grid.y, 12, grid.h);
        hotbar = new Rect(cx, grid.bottom() + GAP, COLS * SLOT, SLOT);
        delete = new Rect(cx + CONTENT_W - SLOT, hotbar.y, SLOT, SLOT);
        // Edit and Save with their names, then Undo and Lock as square icons at the right end;
        // the survival inventory's button is under the tabs.
        int by = hotbar.bottom() + GAP;
        int wide = (CONTENT_W - 2 * BUTTON_H - 3 * 3) / 2;
        buttons = new Rect[]{
                new Rect(cx, by, wide, BUTTON_H),
                new Rect(cx + wide + 3, by, wide, BUTTON_H),
                new Rect(cx + CONTENT_W - 2 * BUTTON_H - 3, by, BUTTON_H, BUTTON_H),
                new Rect(cx + CONTENT_W - BUTTON_H, by, BUTTON_H, BUTTON_H),
                new Rect(PAD, by, sideW, BUTTON_H)};
        int count = 0;
        for (int g : groups) count += g;
        tabs = new Rect[count];
        captions = new Rect[groups.length];
        boolean captioned = captioned(groups);
        int y = 0, index = 0;
        for (int g = 0; g < groups.length; g++) {
            if (groups[g] == 0) continue;
            if (captioned) {
                captions[g] = new Rect(0, y, sideW, CAPTION);
                y += CAPTION;
            }
            for (int i = 0; i < groups[g]; i++) {
                tabs[index++] = new Rect((i % tabCols) * TAB, y + (i / tabCols) * TAB, TAB, TAB);
            }
            y += ((groups[g] + tabCols - 1) / tabCols) * TAB + 2;
        }
        maxTabScroll = Math.max(0, y - 2 - sidebar.h);
    }

    private static boolean captioned(int[] groups) {
        int used = 0;
        for (int g : groups) if (g > 0) used++;
        return used > 1;
    }

    private static int tabsHeight(int[] groups, int cols) {
        int y = 0;
        boolean captioned = captioned(groups);
        for (int g : groups) {
            if (g == 0) continue;
            y += (captioned ? CAPTION : 0) + ((g + cols - 1) / cols) * TAB + 2;
        }
        return Math.max(0, y - 2);
    }

    private static int widthFor(int cols) {
        return PAD + cols * TAB + 6 + CONTENT_W + PAD;
    }

    /** The layout for a screen of this size (in GUI units) with these many tabs in each group. */
    public static CreativeLayout compute(int screenW, int screenH, int[] groups) {
        int fixed = PAD + HEADER + GAP + SLOT + GAP + BUTTON_H + PAD;
        int rows = Math.min(MAX_ROWS, (screenH - 2 * MARGIN - fixed) / SLOT);
        if (rows < MIN_ROWS || widthFor(MIN_TAB_COLS) > screenW - 2 * MARGIN) {
            return new CreativeLayout(false, MIN_ROWS, MIN_TAB_COLS, groups);
        }
        int sideH = fixed + rows * SLOT - 2 * PAD - BUTTON_H - GAP;
        int cols = MIN_TAB_COLS;
        // The fewest columns that show every tab; fewer when the screen is narrow (the list then scrolls).
        while (cols < MAX_TAB_COLS && tabsHeight(groups, cols) > sideH && widthFor(cols + 1) <= screenW - 2 * MARGIN) cols++;
        return new CreativeLayout(true, rows, cols, groups);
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
