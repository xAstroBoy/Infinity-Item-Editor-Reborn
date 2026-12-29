package infinityitemeditor.compat;

import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.resources.ResourceKey;
import org.jspecify.annotations.Nullable;

/** Item and mob data that only some of the versions have (26.3 here: none of it). */
public final class VersionData {
    private VersionData() {}

    /** What a dispenser does with the item, new in 26.4. */
    public static final @Nullable DataComponentType<?> DISPENSE_BEHAVIOR = null;
    public static final @Nullable ResourceKey<? extends Registry<?>> DISPENSE_BEHAVIORS = null;

    /** Items can keep their long tooltip lines in one piece, new in 26.4. */
    public static final boolean SPLIT_LINES = false;

    /** Zombies turn into frostbites in powder snow, new in 26.4. */
    public static final boolean FROSTBITE = false;
}
