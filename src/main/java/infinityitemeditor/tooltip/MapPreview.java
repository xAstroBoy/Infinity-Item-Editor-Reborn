package infinityitemeditor.tooltip;

import infinityitemeditor.config.Config;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jspecify.annotations.Nullable;

/** A filled map's picture, shown in its tooltip. */
public record MapPreview(MapId id, MapItemSavedData data) implements TooltipComponent {
    /** A preview for the stack, or null when it is no map, its picture is unknown or the preview is off. */
    public static @Nullable MapPreview of(ItemStack stack) {
        if (!Config.get().mapTooltipPreview || stack.isEmpty()) return null;
        MapId id = stack.get(DataComponents.MAP_ID);
        Minecraft mc = Minecraft.getInstance();
        if (id == null || mc.level == null) return null;
        MapItemSavedData data = mc.level.getMapData(id);
        if (data == null) data = MapCache.load(id);
        return data == null ? null : new MapPreview(id, data);
    }
}
