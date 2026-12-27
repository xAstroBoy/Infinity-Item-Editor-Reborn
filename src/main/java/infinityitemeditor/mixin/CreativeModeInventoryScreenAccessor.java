package infinityitemeditor.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Lets the saved-items tab refresh itself after an item is saved or removed. */
@Mixin(CreativeModeInventoryScreen.class)
public interface CreativeModeInventoryScreenAccessor {
    @Accessor("selectedTab")
    static CreativeModeTab infinityitemeditor$selectedTab() {
        throw new AssertionError();
    }

    /** The container behind the item grid. */
    @Accessor("CONTAINER")
    static net.minecraft.world.SimpleContainer infinityitemeditor$container() {
        throw new AssertionError();
    }

    @Invoker("selectTab")
    void infinityitemeditor$selectTab(CreativeModeTab tab);
}
