package infinityitemeditor.mixin;

import infinityitemeditor.core.CursedItemLog;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Records the items sent to the server in creative mode, for {@link CursedItemLog}. */
@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {
    @Inject(method = "handleCreativeModeItemAdd", at = @At("HEAD"))
    private void infinityitemeditor$recordAdd(ItemStack clicked, int slot, CallbackInfo ci) {
        CursedItemLog.sent(clicked, "slot " + slot);
    }

    /** Clicks in the survival inventory and in containers: a locked slot is left alone. */
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$lockedSlot(int containerId, int slotNum, int buttonNum, net.minecraft.world.inventory.ContainerInput input,
                                               net.minecraft.world.entity.player.Player player, CallbackInfo ci) {
        var slots = player.containerMenu.slots;
        net.minecraft.world.inventory.Slot slot = slotNum >= 0 && slotNum < slots.size() ? slots.get(slotNum) : null;
        if (infinityitemeditor.creative.SlotLocks.intercept(slot, buttonNum, input, player.containerMenu.getCarried())) ci.cancel();
    }

    /** On an untamed mount the server opens nothing: the inventory key opens your own inventory instead. */
    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$untamedMount(org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null && infinityitemeditor.gui.RidingTabs.opensNothing(player.getVehicle())) cir.setReturnValue(false);
    }

    /** An end portal, a potted plant...: a block that no item places. */
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$buildBlock(net.minecraft.client.player.LocalPlayer player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit,
                                               org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        var result = infinityitemeditor.core.BlockBuilder.click(player, hand, hit);
        if (result != null) cir.setReturnValue(result);
        else infinityitemeditor.core.MissingBlock.beforeUse(player, hand, hit);
    }

    @Inject(method = "useItemOn", at = @At("RETURN"))
    private void infinityitemeditor$missingBlockPlaced(net.minecraft.client.player.LocalPlayer player, net.minecraft.world.InteractionHand hand, net.minecraft.world.phys.BlockHitResult hit,
                                                       org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<net.minecraft.world.InteractionResult> cir) {
        infinityitemeditor.core.MissingBlock.afterUse(player);
    }

    @Inject(method = "destroyBlock", at = @At("RETURN"))
    private void infinityitemeditor$missingBlockBroken(net.minecraft.core.BlockPos pos,
                                                       org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) infinityitemeditor.core.MissingBlock.broken(pos);
    }

    @Inject(method = "handleCreativeModeItemDrop", at = @At("HEAD"))
    private void infinityitemeditor$recordDrop(ItemStack clicked, CallbackInfo ci) {
        CursedItemLog.sent(clicked, "drop");
    }
}
