package infinityitemeditor.core;

import infinityitemeditor.InfinityItemEditor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Constructor;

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

    public static @Nullable Screen screen(Screen parent, ItemStack stack) {
        if (SCREEN == null) return null;
        try {
            return (Screen) SCREEN.newInstance(parent, stack);
        } catch (ReflectiveOperationException e) {
            InfinityItemEditor.LOGGER.warn("Could not open the command binds", e);
            return null;
        }
    }
}
