package infinityitemeditor.creative;

import infinityitemeditor.core.ItemActions;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * The items the creative inventory deleted lately, kept in memory so they can be put back.
 * Items deleted by one action (such as clearing the inventory) come back together.
 */
public final class DeletedItems {
    private static final int MAX = 128;

    private record Entry(ItemStack stack, int from, int action) {
    }

    private static final Deque<Entry> ENTRIES = new ArrayDeque<>();
    private static int action;

    private DeletedItems() {
    }

    /** Starts a new action: what is recorded until the next one is undone in one go. */
    public static void begin() {
        action++;
    }

    /** Remembers a deleted item and the inventory slot it came from (-1 when it had none). */
    public static void record(ItemStack stack, int from) {
        if (stack.isEmpty()) return;
        ENTRIES.push(new Entry(stack.copy(), from, action));
        while (ENTRIES.size() > MAX) ENTRIES.removeLast();
    }

    /**
     * Deletes the item in a player inventory slot, remembering it. With {@code allOfKind}, also
     * every other stack of the same item and components in the hotbar and main inventory.
     * Locked slots are left alone. Creative only: it uses the creative inventory's own packet.
     */
    public static void delete(int inventorySlot, boolean allOfKind) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || !mc.player.isCreative() || inventorySlot < 0 || SlotLocks.isLocked(inventorySlot)) return;
        Inventory inventory = mc.player.getInventory();
        ItemStack kind = inventory.getItem(inventorySlot).copy();
        if (kind.isEmpty()) return;
        begin();
        int deleted = 0;
        for (int i = 0; i < UndoSlots.SIZE; i++) {
            // Armor and the offhand only go when they are the slot pointed at.
            if (i != inventorySlot && (!allOfKind || i >= 36)) continue;
            ItemStack stack = inventory.getItem(i);
            if (SlotLocks.isLocked(i) || !ItemStack.isSameItemSameComponents(stack, kind)) continue;
            record(stack, i);
            if (ItemActions.setInventorySlot(i, ItemStack.EMPTY)) deleted++;
        }
        mc.player.sendOverlayMessage(Component.translatable("gui.creative.deleted", deleted, kind.getHoverName()));
    }

    /** The item deleted last, or empty. */
    public static ItemStack last() {
        Entry entry = ENTRIES.peek();
        return entry == null ? ItemStack.EMPTY : entry.stack();
    }

    /** How many items the next undo puts back. */
    public static int lastCount() {
        Entry top = ENTRIES.peek();
        if (top == null) return 0;
        int n = 0;
        for (Entry e : ENTRIES) {
            if (e.action() != top.action()) break;
            n++;
        }
        return n;
    }

    /**
     * Puts back what the last action deleted, each item into its old slot when that is free,
     * else a free slot. Items with no room stay in the list.
     */
    public static void undo() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Entry top = ENTRIES.peek();
        if (top == null) {
            mc.player.sendOverlayMessage(Component.translatable("gui.creative.undo.none"));
            return;
        }
        if (!ItemActions.canEdit()) return;
        Inventory inventory = mc.player.getInventory();
        List<Entry> left = new ArrayList<>();
        int restored = 0;
        ItemStack lastRestored = ItemStack.EMPTY;
        while (!ENTRIES.isEmpty() && ENTRIES.peek().action() == top.action()) {
            Entry entry = ENTRIES.pop();
            boolean[] occupied = new boolean[UndoSlots.SIZE];
            // A locked slot counts as taken, so nothing is put into it.
            for (int i = 0; i < UndoSlots.SIZE; i++) occupied[i] = !inventory.getItem(i).isEmpty() || SlotLocks.isLocked(i);
            int slot = UndoSlots.choose(entry.from(), occupied);
            if (slot >= 0 && ItemActions.setInventorySlot(slot, entry.stack())) {
                restored++;
                lastRestored = entry.stack();
            } else {
                left.add(entry);
            }
        }
        for (int i = left.size() - 1; i >= 0; i--) ENTRIES.push(left.get(i));
        if (restored == 0) {
            mc.player.sendOverlayMessage(Component.translatable("gui.creative.undo.full"));
        } else if (restored == 1) {
            mc.player.sendOverlayMessage(Component.translatable("gui.creative.undo.done", lastRestored.getHoverName()));
        } else {
            mc.player.sendOverlayMessage(Component.translatable("gui.creative.undo.many", restored));
        }
    }
}
