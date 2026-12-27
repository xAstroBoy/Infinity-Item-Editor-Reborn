package infinityitemeditor.core;

import infinityitemeditor.InfinityItemEditor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Constructor;
import java.util.function.Consumer;

/** Opens TFM Admin Panel's editor for commands bound to an item, when that mod is installed. */
public final class CommandBinds {
    private static final @Nullable Constructor<?> SCREEN = find();

    private CommandBinds() {
    }

    private static @Nullable Constructor<?> find() {
        try {
            return Class.forName("tfmadminpanel.ui.ItemBindScreen").getConstructor(Screen.class, ItemStack.class);
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    public static boolean available() {
        return SCREEN != null;
    }

    /**
     * @param onBindId given the id when the binds are saved for this item alone, so the editor's copy keeps it
     */
    public static @Nullable Screen screen(Screen parent, ItemStack stack, Consumer<String> onBindId) {
        if (SCREEN == null) return null;
        try {
            try {
                Consumer<ItemStack> saved = item -> {
                    CustomData data = item.get(DataComponents.CUSTOM_DATA);
                    String id = data == null ? "" : data.copyTag().getStringOr("tfm_bind_id", "");
                    if (!id.isEmpty()) onBindId.accept(id);
                };
                return (Screen) SCREEN.getDeclaringClass()
                        .getConstructor(Screen.class, ItemStack.class, Consumer.class)
                        .newInstance(parent, stack, saved);
            } catch (NoSuchMethodException olderPanel) {
                return (Screen) SCREEN.newInstance(parent, stack);
            }
        } catch (ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not open the command binds", e);
            return null;
        }
    }

    /** The stack with the bind id added to its custom_data. */
    public static ItemStack withBindId(ItemStack stack, String id) {
        ItemStack out = stack.copy();
        CustomData data = out.get(DataComponents.CUSTOM_DATA);
        CompoundTag tag = data == null ? new CompoundTag() : data.copyTag();
        tag.putString("tfm_bind_id", id);
        out.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return out;
    }
}
