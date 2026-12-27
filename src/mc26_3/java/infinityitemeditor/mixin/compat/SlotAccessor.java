package infinityitemeditor.mixin.compat;

import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Moves a slot, for the editor's creative inventory (26.3). */
@Mixin(Slot.class)
public interface SlotAccessor {
    @Mutable
    @Accessor("x")
    void infinityitemeditor$setX(int x);

    @Mutable
    @Accessor("y")
    void infinityitemeditor$setY(int y);
}
