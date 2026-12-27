package infinityitemeditor.creative;

/**
 * Picks the inventory slot a deleted item is put back into. Slots are the player inventory's:
 * 0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand. Only numbers, so it can be checked without the game.
 */
public final class UndoSlots {
    public static final int SIZE = 41;

    private UndoSlots() {
    }

    /**
     * The slot the item came from when that is free, else the first free hotbar or main slot,
     * else -1. A slot that holds something is never chosen, so nothing is overwritten.
     */
    public static int choose(int from, boolean[] occupied) {
        if (from >= 0 && from < SIZE && from < occupied.length && !occupied[from]) return from;
        for (int i = 0; i < 36 && i < occupied.length; i++) {
            if (!occupied[i]) return i;
        }
        return -1;
    }

    /** The inventory slot of a slot of the inventory menu (5-8 armor, 9-35 main, 36-44 hotbar, 45 offhand), or -1. */
    public static int fromMenuSlot(int menuSlot) {
        if (menuSlot >= 36 && menuSlot <= 44) return menuSlot - 36;
        if (menuSlot >= 9 && menuSlot <= 35) return menuSlot;
        if (menuSlot >= 5 && menuSlot <= 8) return 39 - (menuSlot - 5);
        if (menuSlot == 45) return 40;
        return -1;
    }

    /** True for the armor and offhand slots of the inventory menu. */
    public static boolean isWorn(int menuSlot) {
        return menuSlot >= 5 && menuSlot <= 8 || menuSlot == 45;
    }
}
