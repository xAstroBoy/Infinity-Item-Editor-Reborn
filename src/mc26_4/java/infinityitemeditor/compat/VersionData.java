package infinityitemeditor.compat;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

/** Item and mob data that only some of the versions have (26.4 here). */
public final class VersionData {
    private VersionData() {}

    /** What a dispenser does with the item, new in 26.4. */
    public static final @Nullable DataComponentType<?> DISPENSE_BEHAVIOR = DataComponents.DISPENSE_BEHAVIOR;
    public static final @Nullable ResourceKey<? extends Registry<?>> DISPENSE_BEHAVIORS = Registries.DISPENSE_BEHAVIOR;

    /** Items can keep their long tooltip lines in one piece, new in 26.4. */
    public static final boolean SPLIT_LINES = true;

    /** Zombies turn into frostbites in powder snow, new in 26.4. */
    public static final boolean FROSTBITE = true;
}
