package infinityitemeditor.creative;

/**
 * Where everything goes in the editor's creative inventory: the game's own window with a taller
 * grid and a row of buttons, the game's tabs above and below it where they always are, and every
 * other tab down its left and right side. Only numbers, no drawing, so it can be checked without
 * the game. Positions are relative to the whole of it, tabs included.
 */
public final class CreativeLayout {
    public static final int SLOT = 18;
    /** How far the tabs stick out of the panel, above and below it and at its sides. */
    public static final int TOP = 28, SIDE = 28;
    /** The panel is as wide as the game's, so the game's tabs end where it ends. */
    public static final int PANEL_W = 195, PAD_LEFT = 8;
    /** A tab at the side with the gap below it. */
    public static final int MIN_PITCH = 24, MAX_PITCH = 28;
    public static final int PAD = 6;
    public static final int HEADER = 16;
    public static final int GAP = 4;
    public static final int BUTTON_H = 18;
    public static final int COLS = 9;
    public static final int MIN_ROWS = 5;
    public static final int MAX_ROWS = 9;
    /** The grid, a gap and the scrollbar. */
    public static final int CONTENT_W = COLS * SLOT + 6 + 12;
    /** Room kept free around the window. */
    public static final int MARGIN = 4;
    public static final int EDIT = 0, SAVE = 1, UNDO = 2, LOCK = 3;

    /** How many rows of grid slots the open creative inventory has; the game's own is 5. */
    public static int activeRows = 5;
    /** How many rows of grid slots the last creative inventory was built with. */
    public static int builtRows = 5;
    /** The layout of the last creative inventory opened; null when that was the game's own window. */
    public static CreativeLayout open;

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
    /** The window without its tabs. */
    public final Rect panel;
    /** How many tabs each side shows, and the distance from one to the next. */
    public final int sideRows, pitch;
    /** How many rows the side tabs can scroll; 0 when all of them fit. */
    public final int maxTabScroll;
    public final Rect header;
    public final Rect grid;
    public final Rect scrollbar;
    public final Rect hotbar;
    public final Rect[] buttons;
    /** The delete slot's frame, in the same place on every tab. */
    public final Rect delete;

    private CreativeLayout(boolean fits, int rows, int sideTabs) {
        this.fits = fits;
        this.rows = rows;
        panel = new Rect(SIDE, TOP, PANEL_W, fixed() + rows * SLOT);
        width = PANEL_W + 2 * SIDE;
        height = panel.h + 2 * TOP;
        int needed = (sideTabs + 1) / 2;
        sideRows = Math.min(needed, panel.h / MIN_PITCH);
        pitch = Math.min(MAX_PITCH, panel.h / Math.max(1, sideRows));
        maxTabScroll = needed - sideRows;

        int cx = panel.x + PAD_LEFT, top = panel.y + PAD;
        header = new Rect(cx, top, CONTENT_W, HEADER - 2);
        grid = new Rect(cx, top + HEADER, COLS * SLOT, rows * SLOT);
        scrollbar = new Rect(cx + COLS * SLOT + 6, grid.y, 12, grid.h);
        hotbar = new Rect(cx, grid.bottom() + GAP, COLS * SLOT, SLOT);
        delete = new Rect(cx + CONTENT_W - SLOT, hotbar.y, SLOT, SLOT);
        // Edit and Save with their names, then Undo and Lock as square icons.
        int by = hotbar.bottom() + GAP, square = BUTTON_H + 3;
        int wide = (CONTENT_W - 2 * square - 3) / 2, right = cx + CONTENT_W;
        buttons = new Rect[]{
                new Rect(cx, by, wide, BUTTON_H),
                new Rect(cx + wide + 3, by, wide, BUTTON_H),
                new Rect(right - square - BUTTON_H, by, BUTTON_H, BUTTON_H),
                new Rect(right - BUTTON_H, by, BUTTON_H, BUTTON_H)};
    }

    /** The panel's height without the grid. */
    private static int fixed() {
        return PAD + HEADER + GAP + SLOT + GAP + BUTTON_H + PAD;
    }

    /** The layout for a screen of this size (in GUI units) with this many tabs at the sides. */
    public static CreativeLayout compute(int screenW, int screenH, int sideTabs) {
        int rows = Math.min(MAX_ROWS, (screenH - 2 * MARGIN - 2 * TOP - fixed()) / SLOT);
        boolean fits = rows >= MIN_ROWS && PANEL_W + 2 * SIDE + 2 * MARGIN <= screenW;
        return new CreativeLayout(fits, fits ? rows : MIN_ROWS, sideTabs);
    }

    /** One of the game's tabs, in the place the game gives it: columns 0 to 6, the last ones from the right end. */
    public Rect gameTab(int column, boolean alignedRight, boolean bottom) {
        int x = alignedRight ? PANEL_W - 27 * (7 - column) + 1 : 27 * column;
        return new Rect(panel.x + x, bottom ? panel.bottom() : 0, 26, TOP);
    }

    /** A tab at the side, left and right in turn; null when it is scrolled out of view. */
    public Rect sideTab(int index, int scroll) {
        int row = index / 2 - scroll;
        if (row < 0 || row >= sideRows) return null;
        return new Rect(index % 2 == 0 ? 0 : panel.right(), panel.y + row * pitch, SIDE, pitch - 1);
    }

    /** The arrow above or below the tabs of a side, for scrolling them. */
    public Rect tabArrow(boolean right, boolean down) {
        return new Rect(right ? panel.right() : 0, down ? panel.bottom() + 2 : panel.y - 12, SIDE, 10);
    }

    /**
     * With few rows, the armor on the survival inventory tab needs the room of the title. With one row more
     * than the fewest that room would not be enough for the tall arrangement either, so the title stays.
     */
    public boolean hasHeader(boolean inventory) {
        return !inventory || rows > MIN_ROWS + 2 || rows == MIN_ROWS + 1;
    }

    /** The room above the main slots of the survival inventory tab, as wide as they are. */
    private Rect inventoryRoom() {
        int top = hasHeader(true) ? grid.y : header.y;
        return new Rect(grid.x, top, grid.w, hotbar.y - 58 - GAP - top);
    }

    /** Whether the four armor slots fit under each other there. */
    private boolean tallInventory() {
        return inventoryRoom().h >= 4 * SLOT;
    }

    /**
     * Where the item of an armor or offhand slot goes on the survival inventory tab, by its number in the
     * player's own menu: the armor down the left side of the player from top to bottom, the offhand at the
     * bottom right, all in line with the slots below. Null when they only fit in the game's own arrangement.
     */
    public int[] gearSlot(int menuSlot) {
        if (!tallInventory()) return null;
        Rect room = inventoryRoom();
        if (menuSlot == 45) return new int[]{room.right() - SLOT + 1, room.bottom() - SLOT + 1};
        return new int[]{room.x + 1, room.y + 1 + (menuSlot - 5) * (room.h - SLOT) / 3};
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
        if (!tallInventory()) return new Rect(inventoryX(73), inventoryY(6), 32, 43);
        Rect room = inventoryRoom();
        return new Rect(room.x + SLOT + GAP, room.y, room.w - 2 * (SLOT + GAP), room.h);
    }

    /** How big the player is drawn in that box, in the game's proportions (20 in a box 43 high). */
    public int dollScale() {
        return doll().h * 3 / 7 + 2;
    }
}
