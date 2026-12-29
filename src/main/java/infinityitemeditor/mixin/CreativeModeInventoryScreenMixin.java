package infinityitemeditor.mixin;

import infinityitemeditor.creative.CreativeLayout;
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
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.Locale;
import java.util.Map;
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

    /** The first row that was in view in each tab when it was left. */
    @Unique private static final Map<CreativeModeTab, Integer> infinityitemeditor$ROWS = new IdentityHashMap<>();
    /** The tab the scrollbar belongs to, or null while one is being opened. */
    @Unique private @Nullable CreativeModeTab infinityitemeditor$shown;
    /** The list has only what was searched for, so its place isn't the tab's. */
    @Unique private boolean infinityitemeditor$filtered;

    /** The tab that was open when its setting was turned off (a head tab...) is gone: start on the default one. */
    @Inject(method = "init()V", at = @At("HEAD"))
    private void infinityitemeditor$leaveHiddenTab(CallbackInfo ci) {
        infinityitemeditor$remember();
        infinityitemeditor$shown = null;
        ModTabs.refreshEnabled();
        if (ModTabs.isOff(selectedTab)) selectedTab = CreativeModeTabs.getDefaultTab();
    }

    // A tab opens in selectTab in 26.3, and in showTab in 26.4, where selectTab only presses the tab's button.

    @Inject(method = {"selectTab", "showTab", "removed"}, at = @At("HEAD"))
    private void infinityitemeditor$leaveTab(CallbackInfo ci) {
        infinityitemeditor$remember();
    }

    /** Before the tab's items go into the list. */
    @Inject(method = {"selectTab", "showTab"}, at = @At(value = "INVOKE", ordinal = 0, target = "Lnet/minecraft/core/NonNullList;clear()V"))
    private void infinityitemeditor$rebuildTab(CreativeModeTab tab, CallbackInfo ci) {
        ModTabs.rebuild(tab);
    }

    /** At the end. */
    @Inject(method = {"selectTab", "showTab"}, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
    private void infinityitemeditor$showSearch(CreativeModeTab tab, CallbackInfo ci) {
        infinityitemeditor$shown = null;
        infinityitemeditor$filtered = false;
        if (!ModTabs.isSearchable(selectedTab) || searchBox == null) {
            infinityitemeditor$comeBack();
            return;
        }
        searchBox.setVisible(true);
        searchBox.setCanLoseFocus(false);
        searchBox.setFocused(true);
        searchBox.setValue("");
        infinityitemeditor$filter();
    }

    /** The game rebuilt its tabs while this one is open: keep the search, the dividers and the place in the list. */
    @Inject(method = "refreshCurrentTabContents", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$refreshTab(Collection<ItemStack> items, CallbackInfo ci) {
        if (!ModTabs.isSearchable(selectedTab)) return;
        float scroll = scrollOffs;
        infinityitemeditor$filter();
        scrollOffs = scroll;
        infinityitemeditor$menu().scrollTo(scroll);
        ci.cancel();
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
    private CreativeModeInventoryScreen.ItemPickerMenu infinityitemeditor$menu() {
        return ((AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu>) (Object) this).getMenu();
    }

    /** How many rows of the list don't fit in the grid. */
    @Unique
    private int infinityitemeditor$hiddenRows() {
        return (infinityitemeditor$menu().items.size() + CreativeLayout.COLS - 1) / CreativeLayout.COLS - CreativeLayout.activeRows;
    }

    @Unique
    private void infinityitemeditor$remember() {
        if (infinityitemeditor$shown == null || infinityitemeditor$filtered) return;
        infinityitemeditor$ROWS.put(infinityitemeditor$shown, Math.max((int) (scrollOffs * infinityitemeditor$hiddenRows() + 0.5), 0));
    }

    /** Scrolls the tab to where it was left. The game's search of every item starts at the top, as it's opened to type. */
    @Unique
    private void infinityitemeditor$comeBack() {
        if (selectedTab.getType() == CreativeModeTab.Type.SEARCH) return;
        infinityitemeditor$shown = selectedTab;
        int row = infinityitemeditor$ROWS.getOrDefault(selectedTab, 0), hidden = infinityitemeditor$hiddenRows();
        scrollOffs = hidden <= 0 ? 0.0F : Math.clamp(row / (float) hidden, 0.0F, 1.0F);
        infinityitemeditor$menu().scrollTo(scrollOffs);
    }

    @Unique
    private void infinityitemeditor$filter() {
        infinityitemeditor$remember();
        CreativeModeInventoryScreen.ItemPickerMenu menu = infinityitemeditor$menu();
        menu.items.clear();
        String term = searchBox.getValue().trim().toLowerCase(Locale.ROOT);
        if (term.isEmpty()) {
            infinityitemeditor.tabs.TabDividers.fill(selectedTab, menu.items);
        } else {
            for (ItemStack stack : selectedTab.getDisplayItems()) {
                if (infinityitemeditor$matches(stack, term)) menu.items.add(stack);
            }
        }
        infinityitemeditor$filtered = !term.isEmpty();
        if (term.isEmpty()) {
            infinityitemeditor$comeBack();
        } else {
            scrollOffs = 0.0F;
            menu.scrollTo(0.0F);
        }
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
