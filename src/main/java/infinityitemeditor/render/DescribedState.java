package infinityitemeditor.render;

import net.minecraft.network.chat.Component;

import java.util.List;

/** What every entity's render state also holds: the lines to draw under its name tag. */
public interface DescribedState {
    List<Component> infinityitemeditor$description();

    void infinityitemeditor$setDescription(List<Component> lines);
}
