package infinityitemeditor.compat;

import net.minecraft.world.inventory.Slot;

/** Receives a slot of a container screen and where its item is drawn on screen. */
@FunctionalInterface
public interface SlotVisitor {
    void visit(Slot slot, int x, int y);
}
