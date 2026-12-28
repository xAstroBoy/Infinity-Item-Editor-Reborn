package infinityitemeditor.mixin;

import infinityitemeditor.tabs.TabDividers;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;

/** Where a divider of a tab is, there is no slot: nothing to hover, click or drop an item on. */
@Mixin(targets = "net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen$CustomCreativeSlot")
public abstract class CreativeGridSlotMixin {
    /** Overrides {@link Slot#isActive}, which is always true. (No superclass here: its constructor differs between versions.) */
    public boolean isActive() {
        return !TabDividers.covers((Slot) (Object) this);
    }
}
