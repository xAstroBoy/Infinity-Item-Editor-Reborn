package infinityitemeditor.mixin.compat;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The slot under the mouse, and the place and size of the screen's picture (26.3). Use McCompat. */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("hoveredSlot")
    @Nullable Slot infinityitemeditor$hoveredSlot();

    @Accessor("leftPos")
    int infinityitemeditor$leftPos();

    @Accessor("topPos")
    int infinityitemeditor$topPos();

    @Mutable
    @Accessor("imageWidth")
    void infinityitemeditor$setImageWidth(int width);

    @Mutable
    @Accessor("imageHeight")
    void infinityitemeditor$setImageHeight(int height);
}
