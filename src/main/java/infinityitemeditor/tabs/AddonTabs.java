package infinityitemeditor.tabs;

import infinityitemeditor.InfinityItemEditor;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Creative tabs of other mods that want what the editor's own tabs have: a search bar and lines between sections.
 *
 * <p>Tabs can only be registered at launch, in an order the mods don't control, so the editor asks the mods it knows when it
 * registers its own. Neither mod needs the other one to be installed.
 */
public final class AddonTabs {
    /** Classes with a {@code public static void addTab()} that calls {@link #add}. */
    private static final List<String> ADDONS = List.of("tfmadminpanel.toolkit.Toolkit");

    private AddonTabs() {
    }

    static void register() {
        for (String addon : ADDONS) {
            try {
                Class.forName(addon).getMethod("addTab").invoke(null);
            } catch (ClassNotFoundException | NoSuchMethodException e) {
                // Not installed, or a version without a tab.
            } catch (ReflectiveOperationException | LinkageError e) {
                InfinityItemEditor.LOGGER.warn("Could not add the creative tab of {}", addon, e);
            }
        }
    }

    /**
     * Adds a tab. Other mods call this by name, so its parameters are only the game's and Java's own types.
     *
     * @param id       unique among the editor's tabs
     * @param titleKey the translation key of the title
     * @param contents gets two things to call, in the order of the tab: one that starts a section, with its title and color
     *                 as RRGGBB, and one that adds an item
     */
    public static void add(String id, String titleKey, Supplier<ItemStack> icon, BiConsumer<BiConsumer<String, Integer>, Consumer<ItemStack>> contents) {
        CreativeModeTab[] tab = new CreativeModeTab[1];
        tab[0] = ModTabs.register(id, titleKey, icon, true, (params, out) -> {
            List<TabDividers.Start> starts = new ArrayList<>();
            contents.accept((title, color) -> starts.add(new TabDividers.Start(out.size(), title, color)), out::accept);
            TabDividers.set(tab[0], starts);
        });
    }
}
