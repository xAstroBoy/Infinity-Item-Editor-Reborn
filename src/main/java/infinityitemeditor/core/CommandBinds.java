package infinityitemeditor.core;

import infinityitemeditor.InfinityItemEditor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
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
            Class<?> screen = Class.forName("tfmadminpanel.ui.ItemBindScreen");
            try {
                return screen.getConstructor(Screen.class, ItemStack.class, Consumer.class);
            } catch (NoSuchMethodException e) {
                // Older versions only keep binds on this computer, so they have no item to hand back.
                return screen.getConstructor(Screen.class, ItemStack.class);
            }
        } catch (ReflectiveOperationException | LinkageError e) {
            return null;
        }
    }

    public static boolean available() {
        return SCREEN != null;
    }

    /** @param changed gets the item with its binds when they are saved on it */
    public static @Nullable Screen screen(Screen parent, ItemStack stack, Consumer<ItemStack> changed) {
        if (SCREEN == null) return null;
        try {
            return (Screen) (SCREEN.getParameterCount() == 3 ? SCREEN.newInstance(parent, stack, changed) : SCREEN.newInstance(parent, stack));
        } catch (ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not open the command binds", e);
            return null;
        }
    }
}
