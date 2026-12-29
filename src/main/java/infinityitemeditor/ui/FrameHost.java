package infinityitemeditor.ui;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.window.WindowManagerScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

/** Which screens {@link ScreenFrame} can resize. */
final class FrameHost {
    private FrameHost() {
    }

    /** The NBT windows can be resized one by one already. */
    static boolean owns(Screen screen) {
        return screen instanceof ParentScreen && !(screen instanceof WindowManagerScreen) || creative(screen) != null;
    }

    /** The size of a box in the middle that is all there is to a screen, or null if the screen uses all its room. */
    static int @Nullable [] panel(Screen screen) {
        CreativeLayout layout = creative(screen);
        return layout == null ? null : new int[]{layout.width, layout.height};
    }

    /** The layout of the editor's own creative inventory, or null for the game's. It always has the rows that fit at normal size. */
    private static @Nullable CreativeLayout creative(Screen screen) {
        Minecraft mc = Minecraft.getInstance();
        if (!(screen instanceof CreativeModeInventoryScreen) || CreativeLayout.builtRows != CreativeLayout.MAX_ROWS || !Config.get().creativeLook.compact()
                || mc.player == null || !mc.player.hasInfiniteMaterials()) return null;
        CreativeLayout layout = CreativeLayout.compute(mc.getWindow().getGuiScaledWidth(), mc.getWindow().getGuiScaledHeight(), 0);
        return layout.fits ? layout : null;
    }

    /** What the size of such a box is saved under. */
    static String name(Screen screen) {
        return "creative";
    }

    static Path file() {
        return LoaderPlatform.configDir().resolve(InfinityItemEditor.MODID + "-windows.properties");
    }
}
