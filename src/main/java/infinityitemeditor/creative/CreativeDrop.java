package infinityitemeditor.creative;

import infinityitemeditor.core.ItemActions;
import infinityitemeditor.tabs.MobDividers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.util.Prediction;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/**
 * Ctrl + the drop key over an item in the creative inventory throws a stack of it into the world, also on tabs with
 * a search field, where the game types the key instead.
 */
public final class CreativeDrop {
    private CreativeDrop() {
    }

    /** @return true when the key was for this, whether or not anything could be dropped */
    public static boolean keyPressed(CreativeModeInventoryScreen screen, KeyEvent event, @Nullable Slot slot) {
        Minecraft mc = Minecraft.getInstance();
        if (!event.hasControlDown() || !mc.options.keyDrop.matches(event) || mc.player == null || mc.gameMode == null) return false;
        if (slot == null || !slot.hasItem() || MobDividers.isDivider(slot.getItem())) return false;
        int own = SlotLocks.inventorySlot(slot);
        if (own < 0 && screen.isInventoryOpen()) return false;
        if (!mc.player.canDropItems() || SlotLocks.isLocked(own)) return true;
        ItemStack stack = slot.getItem();
        ItemStack thrown = own >= 0 ? stack.copy() : stack.copyWithCount(stack.getMaxStackSize());
        if (own >= 0 && !ItemActions.setInventorySlot(own, ItemStack.EMPTY)) return true;
        mc.player.drop(thrown, true, Prediction.PREDICTED);
        mc.gameMode.handleCreativeModeItemDrop(thrown);
        return true;
    }
}
