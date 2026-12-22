package infinityitemeditor.mixin;

import infinityitemeditor.render.InvisiblePlayerNameplates;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.UUID;

/**
 * Captures player identity from spawn packets.
 *
 * LibsDisguises can spawn a mob disguise using the original entity UUID. This also
 * lets us identify a disguise when it is first sent to the client after joining
 * or entering tracking range, without having observed the original player spawn.
 */
@Mixin(ClientPacketListener.class)
public abstract class LibsDisguisesNameplateMixin {

    @Inject(method = "handleAddEntity", at = @At("TAIL"))
    private void infinityitemeditor$capturePlayerEntity(
            ClientboundAddEntityPacket packet,
            CallbackInfo ci
    ) {
        ClientPacketListener connection = (ClientPacketListener) (Object) this;
        UUID entityUuid = packet.getUUID();

        PlayerInfo info = connection.getPlayerInfo(entityUuid);
        if (info == null || info.getProfile() == null) {
            return;
        }

        InvisiblePlayerNameplates.rememberPlayerSpawn(
                packet.getId(),
                entityUuid,
                info.getProfile().getName()
        );
    }
}
