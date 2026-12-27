package infinityitemeditor.mixin.compat;

import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.mixin.CreativeModeInventoryScreenAccessor;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.NonNullList;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Gives the creative item grid more rows for the editor's creative inventory (26.3). The grid
 * stays 9 wide and its slots stay before the hotbar's, as the game expects. With 5 rows
 * everything here leaves the game's own code alone.
 */
@Mixin(CreativeModeInventoryScreen.ItemPickerMenu.class)
public abstract class CreativePickerMenuMixin {
    @Shadow @Final public NonNullList<ItemStack> items;

    /** The constructor makes 5 rows of grid slots: make as many as the tallest window shows. */
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = 5))
    private int infinityitemeditor$slotRows(int rows) {
        CreativeLayout.builtRows = Config.get().creativeLook.compact() ? CreativeLayout.MAX_ROWS : rows;
        return CreativeLayout.builtRows;
    }

    @Inject(method = "calculateRowCount", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$rowCount(CallbackInfoReturnable<Integer> cir) {
        int rows = CreativeLayout.activeRows;
        if (rows != 5) cir.setReturnValue((items.size() + CreativeLayout.COLS - 1) / CreativeLayout.COLS - rows);
    }

    @Inject(method = "canScroll", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$canScroll(CallbackInfoReturnable<Boolean> cir) {
        int rows = CreativeLayout.activeRows;
        if (rows != 5) cir.setReturnValue(items.size() > rows * CreativeLayout.COLS);
    }

    /** Fills every shown row, not only the first 5. Only the items on screen are ever in slots. */
    @Inject(method = "scrollTo", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$scrollTo(float scrollOffs, CallbackInfo ci) {
        int rows = CreativeLayout.activeRows;
        if (rows == 5) return;
        SimpleContainer container = CreativeModeInventoryScreenAccessor.infinityitemeditor$container();
        int cols = CreativeLayout.COLS;
        int scrollRows = (items.size() + cols - 1) / cols - rows;
        int first = Math.max((int) (scrollOffs * scrollRows + 0.5), 0) * cols;
        int shown = Math.min(rows * cols, container.getContainerSize());
        for (int i = 0; i < shown; i++) {
            int item = first + i;
            container.setItem(i, item < items.size() ? items.get(item) : ItemStack.EMPTY);
        }
        ci.cancel();
    }
}
