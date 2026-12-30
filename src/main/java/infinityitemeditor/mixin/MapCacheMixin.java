package infinityitemeditor.mixin;

import infinityitemeditor.tooltip.MapCache;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundMapItemDataPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps every map picture the server sends, for tooltip previews. */
@Mixin(ClientPacketListener.class)
public abstract class MapCacheMixin {
    @Inject(method = "handleMapItemData", at = @At("TAIL"))
    private void infinityitemeditor$keepMap(ClientboundMapItemDataPacket packet, CallbackInfo ci) {
        MapCache.store(packet.mapId());
    }
}
