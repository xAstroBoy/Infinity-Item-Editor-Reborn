package infinityitemeditor.mixin;

import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.component.ItemContainerContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.List;
import java.util.Optional;

@Mixin(ItemContainerContents.class)
public interface ItemContainerContentsAccessor {
    /** The slots as stored. The public getters turn an item stacked past its limit into an empty slot. */
    @Accessor("items")
    List<Optional<ItemStackTemplate>> infinityitemeditor$items();
}
