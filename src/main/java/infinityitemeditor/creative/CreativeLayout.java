package infinityitemeditor.creative;

/**
 * Where everything goes in the editor's creative inventory: a centred window with the groups of
 * tabs on top like the game's own tabs, the open group's tabs as a list with names on the left,
 * the item grid, the hotbar and a row of buttons. Only numbers, no drawing, so it can be checked
 * without the game. Positions are relative to the window.
 */
public final class CreativeLayout {
    public static final int SLOT = 18;
    /** A tab's height in the list. */
    public static final int ROW = 18;
    /** How far the groups stick out above the panel, as the game's tabs do. */
    public static final int TOP = 28;
    public static final int PAD = 6;
    public static final int HEADER = 16;
    public static final int GAP = 4;
    public static final int BUTTON_H = 18;
    public static final int COLS = 9;
    public static final int MIN_ROWS = 6;
    public static final int MAX_ROWS = 9;
    public static final int MIN_LIST = 72;
    public static final int MAX_LIST = 150;
    /** The list's scrollbar. */
    public static final int LIST_BAR = 6;
    /** What a row of the list needs beside its name: the frame, the icon and room around them. */
    public static final int ROW_EXTRA = 2 + 2 + 16 + 3 + 4;
    /** What a group's tab needs beside its name. */
    public static final int HEAD_EXTRA = 6 + 16 + 3 + 8;
    /** A group's tab with the icon alone. */
    public static final int HEAD_ICON = 28;
    /** The grid, a gap and the scrollbar. */
    public static final int CONTENT_W = COLS * SLOT + 6 + 12;
    /** Room kept free around the window. */
    public static final int MARGIN = 4;
    public static final int EDIT = 0, SAVE = 1, UNDO = 2, LOCK = 3;
    /** The survival inventory's place among the groups' tabs. */
    public static final int INVENTORY = 3;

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
    /** The tabs on top: the groups from the left, the survival inventory at the right end. Null for an empty group. */
    public final Rect[] heads;
    /** Whether the tabs on top have room for their names. */
    public final boolean headNames;
    /** The list's frame, and the room for rows and scrollbar inside it. */
    public final Rect sidebar;
    public final Rect list;
    public final Rect header;
    public final Rect grid;
    public final Rect scrollbar;
    public final Rect hotbar;
    public final Rect[] buttons;
    /** The delete slot's frame, in the same place on every tab. */
    public final Rect delete;

    private CreativeLayout(boolean fits, int rows, int listW, int[] headNameWidths) {
        this.fits = fits;
        this.rows = rows;
        width = PAD + listW + 6 + CONTENT_W + PAD;
        height = fixed() + rows * SLOT;
        int top = TOP + PAD;
        sidebar = new Rect(PAD, top, listW, height - PAD - top);
        list = new Rect(sidebar.x + 1, sidebar.y + 1, sidebar.w - 2, sidebar.h - 2);
        int cx = PAD + listW + 6;
        header = new Rect(cx, top, CONTENT_W, HEADER - 2);
        grid = new Rect(cx, top + HEADER, COLS * SLOT, rows * SLOT);
        scrollbar = new Rect(cx + COLS * SLOT + 6, grid.y, 12, grid.h);
        hotbar = new Rect(cx, grid.bottom() + GAP, COLS * SLOT, SLOT);
        delete = new Rect(cx + CONTENT_W - SLOT, hotbar.y, SLOT, SLOT);
        // Edit and Save with their names, then Undo and Lock as square icons at the right end.
        int by = hotbar.bottom() + GAP;
        int wide = (CONTENT_W - 2 * BUTTON_H - 3 * 3) / 2;
        buttons = new Rect[]{
                new Rect(cx, by, wide, BUTTON_H),
                new Rect(cx + wide + 3, by, wide, BUTTON_H),
                new Rect(cx + CONTENT_W - 2 * BUTTON_H - 3, by, BUTTON_H, BUTTON_H),
                new Rect(cx + CONTENT_W - BUTTON_H, by, BUTTON_H, BUTTON_H)};

        int needed = 0;
        for (int name : headNameWidths) if (name >= 0) needed += HEAD_EXTRA + name + 1;
        headNames = needed <= width;
        heads = new Rect[headNameWidths.length];
        int x = 0;
        for (int i = 0; i < heads.length; i++) {
            if (headNameWidths[i] < 0) continue;
            int w = headNames ? HEAD_EXTRA + headNameWidths[i] : HEAD_ICON;
            heads[i] = new Rect(i == INVENTORY ? width - w : x, 0, w, TOP);
            x += w + 1;
        }
    }

    /** Everything above and below the grid. */
    private static int fixed() {
        return TOP + PAD + HEADER + GAP + SLOT + GAP + BUTTON_H + PAD;
    }

    /**
     * The layout for a screen of this size (in GUI units).
     *
     * @param longestName    the widest tab name of all groups
     * @param mostTabs       how many tabs the biggest group has
     * @param headNameWidths the widths of the group names and of the survival inventory's; -1 for an empty group
     */
    public static CreativeLayout compute(int screenW, int screenH, int longestName, int mostTabs, int[] headNameWidths) {
        int rows = Math.min(MAX_ROWS, (screenH - 2 * MARGIN - fixed()) / SLOT);
        int room = screenW - 2 * MARGIN - (PAD + 6 + CONTENT_W + PAD);
        if (rows < MIN_ROWS || room < MIN_LIST) return new CreativeLayout(false, MIN_ROWS, MIN_LIST, headNameWidths);
        int listH = fixed() + rows * SLOT - TOP - 2 * PAD - 2;
        int needed = ROW_EXTRA + longestName + (mostTabs * ROW > listH ? LIST_BAR : 0);
        return new CreativeLayout(true, rows, Math.clamp(needed, MIN_LIST, Math.min(MAX_LIST, room)), headNameWidths);
    }

    /** How far a list of this many tabs can scroll; 0 when all of them fit. */
    public int maxListScroll(int tabs) {
        return Math.max(0, tabs * ROW - list.h);
    }

    /** A tab's row in the list, scrolled; beside the scrollbar when there is one. */
    public Rect row(int index, int tabs, int scroll) {
        return new Rect(list.x, list.y + index * ROW - scroll, list.w - (maxListScroll(tabs) > 0 ? LIST_BAR : 0), ROW);
    }

    public Rect listBar() {
        return new Rect(list.right() - LIST_BAR, list.y, LIST_BAR, list.h);
    }

    public Rect listThumb(int tabs, int scroll) {
        int max = maxListScroll(tabs);
        int h = Math.max(15, list.h * list.h / (list.h + max));
        return new Rect(list.right() - LIST_BAR, list.y + (max == 0 ? 0 : (list.h - h) * scroll / max), LIST_BAR, h);
    }

    /** The list's scroll position for the mouse dragging its handle. */
    public int listScrollAt(int tabs, double mouseY) {
        int h = listThumb(tabs, 0).h;
        return (int) Math.round(Math.clamp((mouseY - list.y - h / 2.0) / (list.h - h), 0.0, 1.0) * maxListScroll(tabs));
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
