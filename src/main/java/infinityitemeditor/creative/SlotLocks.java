package infinityitemeditor.creative;

import infinityitemeditor.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Player slots the user locked: their items can't be deleted, moved, swapped, overwritten or
 * dropped by clicks and keys in inventory screens. Slots are the player inventory's (0-8 hotbar,
 * 9-35 main, 36-39 armor, 40 offhand) and are saved in the config.
 */
public final class SlotLocks {
    /** While on, clicking a player slot locks or unlocks it instead of taking its item. */
    public static boolean lockMode;

    private SlotLocks() {
    }

    public static boolean isLocked(int inventorySlot) {
        return inventorySlot >= 0 && Config.get().lockedSlots.contains(inventorySlot);
    }

    /** A 7x8 padlock, its top left corner at x, y. */
    public static void drawLock(net.minecraft.client.gui.GuiGraphicsExtractor g, int x, int y) {
        int dark = 0xFF3A2A00, gold = 0xFFFFC83D;
        // Shackle
        g.fill(x + 1, y, x + 6, y + 4, dark);
        g.fill(x + 2, y + 1, x + 5, y + 4, gold);
        g.fill(x + 3, y + 2, x + 4, y + 4, dark);
        // Body
        g.fill(x, y + 3, x + 7, y + 8, dark);
        g.fill(x + 1, y + 4, x + 6, y + 7, gold);
        g.fill(x + 3, y + 5, x + 4, y + 6, dark);
    }

    public static boolean any() {
        return !Config.get().lockedSlots.isEmpty();
    }

    /** Clears every locked slot. */
    public static void unlockAll(Minecraft mc) {
        var locked = Config.get().lockedSlots;
        if (locked.isEmpty()) return;
        int count = locked.size();
        locked.clear();
        Config.save();
        if (mc.player != null) mc.player.sendOverlayMessage(Component.translatable("gui.creative.unlockall", count));
    }

    public static void toggle(int inventorySlot) {
        if (inventorySlot < 0 || inventorySlot >= UndoSlots.SIZE) return;
        var locked = Config.get().lockedSlots;
        boolean was = locked.remove((Integer) inventorySlot);
        if (!was) locked.add(inventorySlot);
        Config.save();
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            mc.player.sendOverlayMessage(Component.translatable(was ? "gui.creative.lock.off" : "gui.creative.lock.on"));
        }
    }

    /**
     * The player inventory slot behind a slot on screen, or -1 when it is not the player's. The
     * creative inventory's survival tab numbers its slots as the inventory menu does.
     */
    public static int inventorySlot(@Nullable Slot slot) {
        if (slot == null || !(slot.container instanceof Inventory)) return -1;
        int index = slot.getContainerSlot();
        if (Minecraft.getInstance().gui.screen() instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()) {
            return UndoSlots.fromMenuSlot(index);
        }
        return index >= 0 && index < UndoSlots.SIZE ? index : -1;
    }

    /**
     * Handles a click before the game does. True when it must not happen: it would touch a
     * locked slot, or it locked or unlocked the slot (Alt + click, or any click in lock mode).
     */
    public static boolean intercept(@Nullable Slot slot, int button, ContainerInput input, ItemStack carried) {
        int index = inventorySlot(slot);
        if (index >= 0 && input == ContainerInput.PICKUP && (lockMode || Minecraft.getInstance().hasAltDown())) {
            toggle(index);
            return true;
        }
        if (!any()) return false;
        // Copying a locked item (middle click) changes nothing.
        if (index >= 0 && isLocked(index) && input != ContainerInput.CLONE) return true;
        // Number keys and the offhand key put the item in that hotbar slot or the offhand.
        if (input == ContainerInput.SWAP && isLocked(button)) return true;
        if (input == ContainerInput.PICKUP_ALL && !carried.isEmpty()) {
            // Double-click collects matching items from every slot.
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                for (int locked : Config.get().lockedSlots) {
                    if (ItemStack.isSameItemSameComponents(carried, mc.player.getInventory().getItem(locked))) return true;
                }
            }
        }
        return false;
    }
}
