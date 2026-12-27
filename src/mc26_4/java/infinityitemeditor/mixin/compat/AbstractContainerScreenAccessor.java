package infinityitemeditor.mixin.compat;

import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** The slot widget under the mouse and where the screen's picture starts (26.4). Use McCompat. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Invoker("getHoveredSlot")
    @Nullable SlotWidget infinityitemeditor$getHoveredSlot();

    @Accessor("leftPos")
    int infinityitemeditor$leftPos();

    @Accessor("topPos")
    int infinityitemeditor$topPos();
}
