package infinityitemeditor.mixin;

import infinityitemeditor.render.DescribedState;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

import java.util.List;

/** Holds the description of a ready-made mob. */
@Mixin(EntityRenderState.class)
public abstract class EntityRenderStateMixin implements DescribedState {
    @Unique
    private List<Component> infinityitemeditor$lines = List.of();

    @Override
    public List<Component> infinityitemeditor$description() {
        return infinityitemeditor$lines;
    }

    @Override
    public void infinityitemeditor$setDescription(List<Component> lines) {
        infinityitemeditor$lines = lines;
    }
}
