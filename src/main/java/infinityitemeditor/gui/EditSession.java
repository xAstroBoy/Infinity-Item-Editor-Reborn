package infinityitemeditor.gui;

import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.ItemData;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

/**
 * The item being edited, shared by the main editor and every sub-editor opened from it.
 * Sub-editors change {@link #stack} directly; nothing reaches the game until {@link #save()}.
 */
public final class EditSession {
    public ItemStack stack;
    private ItemStack original;
    private final Consumer<ItemStack> saver;
    private final boolean nested;

    private EditSession(ItemStack stack, Consumer<ItemStack> saver, boolean nested) {
        this.stack = ItemData.withValidCount(stack);
        this.original = this.stack.copy();
        this.saver = saver;
        this.nested = nested;
    }

    /** Edits the item in the selected hotbar slot. An empty hand starts with a stone. */
    public static EditSession forHand() {
        Minecraft mc = Minecraft.getInstance();
        ItemStack held = mc.player != null ? mc.player.getMainHandItem() : ItemStack.EMPTY;
        if (held.isEmpty()) {
            held = new ItemStack(Items.STONE);
        }
        return new EditSession(held, ItemActions::saveToHand, false);
    }

    /** Edits the item in a specific player inventory slot (0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand). */
    public static EditSession forSlot(int inventorySlot, ItemStack stack) {
        return new EditSession(stack.isEmpty() ? new ItemStack(Items.STONE) : stack,
                s -> ItemActions.setInventorySlot(inventorySlot, s), false);
    }

    /** Edits a stack that lives inside another item (a container slot, armor stand equipment...). */
    public static EditSession nested(ItemStack stack, Consumer<ItemStack> saver) {
        return new EditSession(stack.isEmpty() ? new ItemStack(Items.STONE) : stack, saver, true);
    }

    /** Edits a stand-alone stack; saving gives it to the player. */
    public static EditSession forStack(ItemStack stack) {
        return new EditSession(stack, ItemActions::give, false);
    }

    public boolean isNested() {
        return nested;
    }

    public ItemStack original() {
        return original;
    }

    public void reset() {
        stack = original.copy();
    }

    public void save() {
        saver.accept(stack.copy());
        original = stack.copy();
    }
}
