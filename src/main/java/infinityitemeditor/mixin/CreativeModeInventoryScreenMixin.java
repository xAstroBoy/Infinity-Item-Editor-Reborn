package infinityitemeditor.mixin;

import infinityitemeditor.tabs.ModTabs;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Locale;
import java.util.Objects;

/**
 * Rebuilds the world-dependent tabs (nearby blocks, block entities, saved items...) when opened,
 * and gives the editor's searchable tabs their own search bar (as the 1.16 version did): typing
 * filters the tab's items by name or id.
 */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow private EditBox searchBox;
    @Shadow private float scrollOffs;
    @Shadow private boolean ignoreTextInput;

    /** The tab that was open when its setting was turned off (a head tab...) is gone: start on the default one. */
    @Inject(method = "init()V", at = @At("HEAD"))
    private void infinityitemeditor$leaveHiddenTab(CallbackInfo ci) {
        ModTabs.refreshEnabled();
        if (ModTabs.isOff(selectedTab)) selectedTab = CreativeModeTabs.getDefaultTab();
    }

    @Inject(method = "selectTab", at = @At("HEAD"))
    private void infinityitemeditor$rebuildTab(CreativeModeTab tab, CallbackInfo ci) {
        ModTabs.rebuild(tab);
    }

    @Inject(method = "selectTab", at = @At("TAIL"))
    private void infinityitemeditor$showSearch(CreativeModeTab tab, CallbackInfo ci) {
        if (!ModTabs.isSearchable(selectedTab) || searchBox == null) return;
        searchBox.setVisible(true);
        searchBox.setCanLoseFocus(false);
        searchBox.setFocused(true);
        searchBox.setValue("");
    }

    @Inject(method = "charTyped", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$typeSearch(CharacterEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (!ModTabs.isSearchable(selectedTab) || ignoreTextInput) return;
        String old = searchBox.getValue();
        boolean used = searchBox.charTyped(event);
        if (used && !Objects.equals(old, searchBox.getValue())) infinityitemeditor$filter();
        cir.setReturnValue(used);
    }

    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$keySearch(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (infinityitemeditor.creative.CreativeDrop.keyPressed((CreativeModeInventoryScreen) (Object) this, event,
                infinityitemeditor.compat.McCompat.hoveredSlot((CreativeModeInventoryScreen) (Object) this))) {
            cir.setReturnValue(true);
            return;
        }
        // Delete over one of your own slots deletes its item, also while the search field has the
        // keyboard. (Without a search field ClientEvents does it.)
        if (event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE && searchBox != null && searchBox.isVisible()
                && !infinityitemeditor.compat.LoaderPlatform.isModLoaded("inventorytrash")) {
            var own = infinityitemeditor.compat.McCompat.hoveredSlot((CreativeModeInventoryScreen) (Object) this);
            int index = infinityitemeditor.creative.SlotLocks.inventorySlot(own);
            if (index >= 0 && own.hasItem()) {
                infinityitemeditor.creative.DeletedItems.delete(index, event.hasShiftDown());
                cir.setReturnValue(true);
                return;
            }
        }
        if (!ModTabs.isSearchable(selectedTab)) return;
        // Delete over an item in the Saved Items tab takes it out of the collection.
        if (selectedTab == ModTabs.saved() && event.key() == com.mojang.blaze3d.platform.InputConstants.KEY_DELETE) {
            var slot = infinityitemeditor.compat.McCompat.hoveredSlot(this);
            if (slot != null && slot.hasItem()) {
                ModTabs.toggleSaved(slot.getItem());
                cir.setReturnValue(true);
                return;
            }
        }
        ignoreTextInput = false;
        String old = searchBox.getValue();
        if (searchBox.keyPressed(event)) {
            if (!Objects.equals(old, searchBox.getValue())) infinityitemeditor$filter();
            cir.setReturnValue(true);
        } else if (searchBox.capturesInput() && !event.isEscape()) {
            // Swallow keys such as E so typing never closes the inventory.
            cir.setReturnValue(true);
        }
    }

    /** resize() re-runs the vanilla search, which would show every item: filter this tab instead. */
    @Inject(method = "refreshSearchResults", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$refresh(CallbackInfo ci) {
        if (!ModTabs.isSearchable(selectedTab)) return;
        infinityitemeditor$filter();
        ci.cancel();
    }

    @Unique
    private void infinityitemeditor$filter() {
        CreativeModeInventoryScreen.ItemPickerMenu menu =
                ((AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu>) (Object) this).getMenu();
        menu.items.clear();
        String term = searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        for (ItemStack stack : selectedTab.getDisplayItems()) {
            // The dividers between sections only fit the whole list.
            if (term.isEmpty() || !infinityitemeditor.tabs.MobDividers.isDivider(stack) && infinityitemeditor$matches(stack, term)) menu.items.add(stack);
        }
        scrollOffs = 0.0F;
        menu.scrollTo(0.0F);
    }

    @Unique
    private static boolean infinityitemeditor$matches(ItemStack stack, String term) {
        try {
            if (stack.getHoverName().getString().toLowerCase(Locale.ROOT).contains(term)) return true;
            return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString().contains(term);
        } catch (RuntimeException e) {
            return false;
        }
    }
}
