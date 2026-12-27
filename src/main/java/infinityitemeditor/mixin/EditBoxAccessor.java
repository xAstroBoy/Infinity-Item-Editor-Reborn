package infinityitemeditor.mixin;

import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(EditBox.class)
public interface EditBoxAccessor {
    /** The other end of the selection from the cursor. */
    @Accessor("highlightPos")
    int infinityitemeditor$highlightPos();
}
