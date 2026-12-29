package infinityitemeditor.mixin.compat;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.config.Config;
import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.creative.CreativeLook;
import infinityitemeditor.creative.CreativeToolbar;
import infinityitemeditor.creative.CreativeWindow;
import infinityitemeditor.creative.DeletedItems;
import infinityitemeditor.creative.SlotLocks;
import infinityitemeditor.creative.UndoSlots;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.RidingTabs;
import infinityitemeditor.gui.screen.MainScreen;
import infinityitemeditor.tabs.ModTabs;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

/**
 * The editor's creative inventory (26.3): the game's own screen, menu and slots, drawn as a
 * compact window with every tab on one page (see CreativeWindow), plus undo for deleted items
 * and locked slots. With the setting off, or in a window too small, the screen is the game's; the
 * setting can also add only the row of buttons and the delete slot to it (see CreativeToolbar).
 * Runs before other mods' hooks on this screen, so page keys never reach their paging.
 */
@Mixin(value = CreativeModeInventoryScreen.class, priority = 1500)
public abstract class CreativeRedesignMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow private EditBox searchBox;
    @Shadow private float scrollOffs;
    @Shadow private boolean scrolling;
    @Shadow private @Nullable Slot destroyItemSlot;

    @Shadow protected abstract void selectTab(CreativeModeTab tab);

    @Shadow protected abstract boolean canScroll();

    @Shadow protected abstract void refreshSearchResults();

    /** Null while the screen is the game's own. */
    @Unique private @Nullable CreativeWindow infinityitemeditor$window;
    /** The row of buttons and the delete slot, in the window above or added to the game's own; null without them. */
    @Unique private @Nullable CreativeToolbar infinityitemeditor$toolbar;
    /** The tab, search text and row to come back to after the editor or a resize. */
    @Unique private @Nullable CreativeModeTab infinityitemeditor$backTab;
    @Unique private String infinityitemeditor$backSearch = "";
    @Unique private int infinityitemeditor$backRow;
    /** What was on the cursor before a click that may delete it. */
    @Unique private ItemStack infinityitemeditor$carriedBefore = ItemStack.EMPTY;

    private CreativeRedesignMixin() {
        super(null, null, null);
    }

    /** The grid's container holds 45 items: make room for the extra rows. */
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/SimpleContainer;<init>(I)V"))
    private static int infinityitemeditor$gridSize(int size) {
        return Math.max(size, CreativeLayout.MAX_ROWS * CreativeLayout.COLS);
    }

    /** The game sends the hotbar after a drag as menu slots 45-53: they come after the grid, however big. */
    @ModifyConstant(method = "slotClicked", constant = @Constant(intValue = 45))
    private int infinityitemeditor$hotbarStart(int start) {
        return this.menu.slots.size() - 9;
    }

    // ---- Layout ----

    @Inject(method = "init", at = @At("HEAD"))
    private void infinityitemeditor$beforeInit(CallbackInfo ci) {
        if (searchBox != null) {
            infinityitemeditor$backTab = selectedTab;
            infinityitemeditor$backSearch = searchBox.getValue();
            infinityitemeditor$backRow = infinityitemeditor$row();
        } else {
            SlotLocks.lockMode = false;
        }
        boolean wanted = Config.get().creativeLook.compact() && CreativeLayout.builtRows == CreativeLayout.MAX_ROWS
                && minecraft.player != null && minecraft.player.hasInfiniteMaterials();
        // The rows that fit at normal size, so they don't change while ScreenFrame shrinks the window.
        infinityitemeditor$window = wanted ? CreativeWindow.create(minecraft.getWindow().getGuiScaledWidth(), minecraft.getWindow().getGuiScaledHeight()) : null;
        CreativeWindow window = infinityitemeditor$window;
        boolean added = Config.get().creativeLook == CreativeLook.ORIGINAL_BUTTONS && CreativeToolbar.fits(height);
        infinityitemeditor$toolbar = window != null ? window.toolbar : added ? CreativeToolbar.forGameScreen() : null;
        // The window is centred by the game, and other mods read its place and size as usual. The
        // game puts its lower tabs under the window, however tall.
        AbstractContainerScreenAccessor size = (AbstractContainerScreenAccessor) this;
        size.infinityitemeditor$setImageWidth(window != null ? window.layout.width : CreativeToolbar.GAME_W);
        size.infinityitemeditor$setImageHeight(window != null ? window.layout.height
                : CreativeToolbar.GAME_H + (added ? CreativeToolbar.EXTRA : 0));
        CreativeLayout.activeRows = window != null ? window.layout.rows : 5;
        CreativeLayout.open = window != null ? window.layout : null;
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void infinityitemeditor$afterInit(CallbackInfo ci) {
        if (searchBox == null) return;
        if (infinityitemeditor$window != null) infinityitemeditor$removePaging();
        infinityitemeditor$place();
        // Back from the editor: the same tab, search and row as before.
        if (infinityitemeditor$backTab == selectedTab) {
            if (searchBox.isVisible() && !infinityitemeditor$backSearch.isEmpty()) {
                searchBox.setValue(infinityitemeditor$backSearch);
                refreshSearchResults();
            }
            infinityitemeditor$scrollToRow(infinityitemeditor$backRow);
        }
        infinityitemeditor$backTab = null;
    }

    @Inject(method = "selectTab", at = @At("TAIL"))
    private void infinityitemeditor$afterSelect(CreativeModeTab tab, CallbackInfo ci) {
        if (searchBox == null) return;
        infinityitemeditor$place();
        if (infinityitemeditor$window != null) infinityitemeditor$window.reveal(selectedTab);
    }

    /** The page buttons of Fabric API and NeoForge: every tab is on screen, so they go. */
    @Unique
    private void infinityitemeditor$removePaging() {
        for (GuiEventListener child : new ArrayList<>(children())) {
            boolean fabric = child.getClass().getName().startsWith("net.fabricmc.fabric.impl.client.creativetab");
            boolean neoForge = child instanceof Button button && button.getWidth() == 20 && button.getHeight() == 20
                    && button.getY() == topPos - 50 && (button.getX() == leftPos || button.getX() == leftPos + imageWidth - 20);
            if (fabric || neoForge) removeWidget(child);
        }
        // NeoForge draws "1 / 3" above the screen while it has more than one page.
        try {
            var pagesField = CreativeModeInventoryScreen.class.getDeclaredField("pages");
            var currentField = CreativeModeInventoryScreen.class.getDeclaredField("currentPage");
            pagesField.setAccessible(true);
            currentField.setAccessible(true);
            if (pagesField.get(this) instanceof List<?> pages && pages.size() > 1) {
                Object current = currentField.get(this);
                pages.removeIf(page -> page != current);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            // Not NeoForge, or it changed: nothing to hide.
        }
    }

    /** Where the game puts a slot of the survival inventory tab in its own picture, or null for the crafting slots. */
    @Unique
    private static int @Nullable [] infinityitemeditor$vanillaInventory(int menuSlot) {
        if (menuSlot >= 5 && menuSlot < 9) return new int[]{54 + (menuSlot - 5) / 2 * 54, 6 + (menuSlot - 5) % 2 * 27};
        if (menuSlot == 45) return new int[]{35, 20};
        if (menuSlot >= 9 && menuSlot < 45) return new int[]{9 + (menuSlot - 9) % 9 * 18, menuSlot >= 36 ? 112 : 54 + (menuSlot - 9) / 9 * 18};
        return null;
    }

    /** Moves the slots and the search field to their place in the window, or back to the game's own. */
    @Unique
    private void infinityitemeditor$place() {
        // A menu built with the game's 5 rows on the game's own screen is left as it is.
        if (infinityitemeditor$window == null && CreativeLayout.builtRows == 5) return;
        CreativeLayout layout = infinityitemeditor$window != null ? infinityitemeditor$window.layout : null;
        boolean inventory = selectedTab.getType() == CreativeModeTab.Type.INVENTORY;
        int rows = layout != null ? layout.rows : 5;
        for (Slot slot : this.menu.slots) {
            int x, y;
            int index = slot.getContainerSlot();
            if (inventory) {
                // The game just put these where its own picture has them.
                if (layout == null) continue;
                // The delete slot ends level with the buttons below it.
                int[] at = slot == destroyItemSlot ? new int[]{171, 112} : infinityitemeditor$vanillaInventory(index);
                int[] gear = slot != destroyItemSlot && (index >= 5 && index < 9 || index == 45) ? layout.gearSlot(index) : null;
                x = gear != null ? gear[0] : at == null ? -2000 : layout.inventoryX(at[0]);
                y = gear != null ? gear[1] : at == null ? -2000 : layout.inventoryY(at[1]);
            } else if (slot.container instanceof Inventory) {
                x = layout != null ? layout.hotbarX(index) : 9 + index * 18;
                y = layout != null ? layout.hotbarY() : 112;
            } else if (index < rows * CreativeLayout.COLS) {
                x = layout != null ? layout.gridX(index) : 9 + index % 9 * 18;
                y = layout != null ? layout.gridY(index) : 18 + index / 9 * 18;
            } else {
                // A row this window has no room for: off screen and empty.
                x = y = -2000;
                slot.container.setItem(index, ItemStack.EMPTY);
            }
            ((SlotAccessor) slot).infinityitemeditor$setX(x);
            ((SlotAccessor) slot).infinityitemeditor$setY(y);
        }
        if (infinityitemeditor$window != null) {
            CreativeLayout.Rect search = infinityitemeditor$window.search(font, selectedTab);
            searchBox.setX(leftPos + search.x() + 3);
            searchBox.setY(topPos + search.y() + 3);
            searchBox.setWidth(search.w() - 6);
        }
    }

    @Unique
    private int infinityitemeditor$scrollRows() {
        return (this.menu.items.size() + CreativeLayout.COLS - 1) / CreativeLayout.COLS - CreativeLayout.activeRows;
    }

    /** The first row of items shown. */
    @Unique
    private int infinityitemeditor$row() {
        return Math.max((int) (scrollOffs * infinityitemeditor$scrollRows() + 0.5), 0);
    }

    @Unique
    private void infinityitemeditor$scrollToRow(int row) {
        int rows = infinityitemeditor$scrollRows();
        scrollOffs = rows <= 0 ? 0f : Math.clamp(row / (float) rows, 0f, 1f);
        this.menu.scrollTo(scrollOffs);
    }

    // ---- Drawing ----

    @Inject(method = "extractBackground", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void infinityitemeditor$draw(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        CreativeWindow window = infinityitemeditor$window;
        if (window == null) return;
        window.draw(graphics, font, leftPos, topPos, mouseX, mouseY, selectedTab, this.menu.slots, destroyItemSlot, searchBox,
                scrollOffs, canScroll(), scrolling, this.menu.getCarried(), minecraft.player);
        searchBox.extractRenderState(graphics, mouseX, mouseY, a);
        ci.cancel();
    }

    /** The row added to the game's own window: over its picture, before its scrollbar and open tab. */
    @Inject(method = "extractBackground", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen;insideScrollbar(DD)Z"))
    private void infinityitemeditor$drawAdded(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float a, CallbackInfo ci) {
        CreativeToolbar toolbar = infinityitemeditor$toolbar;
        if (toolbar == null || infinityitemeditor$window != null) return;
        toolbar.drawOnGameScreen(graphics, font, leftPos, topPos, mouseX, mouseY,
                selectedTab.getType() == CreativeModeTab.Type.INVENTORY, selectedTab.canScroll(), this.menu.getCarried());
    }

    /** The game's scrollbar ends above the added delete slot. */
    @ModifyConstant(method = {"extractBackground", "insideScrollbar", "mouseDragged"}, constant = @Constant(intValue = CreativeToolbar.GAME_SCROLLBAR))
    private int infinityitemeditor$scrollbarHeight(int height) {
        return infinityitemeditor$toolbar != null && infinityitemeditor$window == null ? CreativeToolbar.SCROLLBAR : height;
    }

    /** The window draws the tab's title itself. */
    @Inject(method = "extractLabels", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$noLabels(GuiGraphicsExtractor graphics, int xm, int ym, CallbackInfo ci) {
        if (infinityitemeditor$window != null) ci.cancel();
    }

    /** The window has the tabs itself, so the game's own tab clicks and hovers are off. */
    @Inject(method = "checkTabClicked", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$noTabClick(CreativeModeTab tab, double xm, double ym, CallbackInfoReturnable<Boolean> cir) {
        if (infinityitemeditor$window != null || RidingTabs.justSwapped) cir.setReturnValue(false);
    }

    @Inject(method = "checkTabHovering", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$noTabHover(GuiGraphicsExtractor graphics, CreativeModeTab tab, int xm, int ym, CallbackInfoReturnable<Boolean> cir) {
        if (infinityitemeditor$window != null) cir.setReturnValue(false);
    }

    // ---- Mouse and keys ----

    @Inject(method = "insideScrollbar", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$scrollbar(double xm, double ym, CallbackInfoReturnable<Boolean> cir) {
        CreativeWindow window = infinityitemeditor$window;
        if (window != null) cir.setReturnValue(selectedTab.canScroll() && window.layout.scrollbar.contains(xm - leftPos, ym - topPos));
    }

    @Inject(method = "mouseDragged", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$dragScrollbar(MouseButtonEvent event, double dx, double dy, CallbackInfoReturnable<Boolean> cir) {
        CreativeWindow window = infinityitemeditor$window;
        if (window == null || !scrolling) return;
        scrollOffs = window.layout.scrollAt(event.y() - topPos);
        this.menu.scrollTo(scrollOffs);
        cir.setReturnValue(true);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$scrollTabs(double x, double y, double scrollX, double scrollY, CallbackInfoReturnable<Boolean> cir) {
        CreativeWindow window = infinityitemeditor$window;
        if (window != null && window.scrollTabs(x - leftPos, y - topPos, scrollY)) cir.setReturnValue(true);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$click(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        RidingTabs.justSwapped = false;
        CreativeWindow window = infinityitemeditor$window;
        CreativeToolbar toolbar = infinityitemeditor$toolbar;
        if (toolbar == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        double x = event.x() - leftPos, y = event.y() - topPos;
        if (window != null && window.clickArrow(x, y)) {
            minecraft.getSoundManager().play(McCompat.uiSound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
            cir.setReturnValue(true);
            return;
        }
        // On the game's own screen its tabs and search stay the game's.
        CreativeModeTab tab = window != null ? window.tabAt(x, y) : null;
        int button = toolbar.buttonAt(x, y);
        boolean search = window != null && !searchBox.isVisible() && window.onSearchHint(font, selectedTab, x, y);
        if (selectedTab.getType() != CreativeModeTab.Type.INVENTORY && toolbar.delete().contains(x, y)) {
            infinityitemeditor$pressDelete(event);
            cir.setReturnValue(true);
            return;
        }
        if (tab == null && button < 0 && !search) return;
        minecraft.getSoundManager().play(McCompat.uiSound(SoundEvents.UI_BUTTON_CLICK.value(), 1.0F));
        if (tab != null) {
            infinityitemeditor$pick(tab);
        } else if (search) {
            // Tabs without a search of their own: the field leads to the search of every item.
            infinityitemeditor$pick(CreativeModeTabs.searchTab());
        } else {
            infinityitemeditor$press(button, event.hasShiftDown());
        }
        cir.setReturnValue(true);
    }

    /** Selects a tab; through the loader when it keeps tabs on pages, which would refuse one of another page. */
    @Unique
    private void infinityitemeditor$pick(CreativeModeTab tab) {
        if (tab == selectedTab) return;
        if (!LoaderPlatform.selectCreativeTab(this, tab)) selectTab(tab);
    }

    /** The delete slot beside the hotbar: deletes the item on the cursor, or with Shift the inventory. Both can be undone. */
    @Unique
    private void infinityitemeditor$pressDelete(MouseButtonEvent event) {
        ItemStack carried = this.menu.getCarried();
        if (!carried.isEmpty()) {
            DeletedItems.begin();
            DeletedItems.record(carried, -1);
            this.menu.setCarried(ItemStack.EMPTY);
        } else if (event.hasShiftDown()) {
            infinityitemeditor$clearInventory();
        }
    }

    @Unique
    private void infinityitemeditor$press(int button, boolean shiftDown) {
        ItemStack carried = this.menu.getCarried();
        switch (button) {
            case CreativeLayout.EDIT -> {
                // An item on the cursor is edited there; otherwise the one in the hand, in its slot.
                MainScreen editor = carried.isEmpty() ? MainScreen.forHand(this)
                        : new MainScreen(this, EditSession.nested(carried, edited -> minecraft.player.inventoryMenu.setCarried(edited)));
                minecraft.gui.setScreen(editor);
            }
            case CreativeLayout.SAVE -> ModTabs.toggleSaved(carried.isEmpty() ? minecraft.player.getMainHandItem() : carried);
            case CreativeLayout.UNDO -> DeletedItems.undo();
            case CreativeLayout.LOCK -> {
                if (shiftDown) {
                    SlotLocks.unlockAll(minecraft);
                } else {
                    SlotLocks.lockMode = !SlotLocks.lockMode;
                }
            }
            default -> {
            }
        }
    }

    /** Page Up and Page Down scroll the grid by a screenful; there are no tab pages to turn. */
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$pageKeys(KeyEvent event, CallbackInfoReturnable<Boolean> cir) {
        if (infinityitemeditor$window == null) return;
        int direction = event.key() == InputConstants.KEY_PAGEUP ? -1 : event.key() == InputConstants.KEY_PAGEDOWN ? 1 : 0;
        if (direction == 0) return;
        if (canScroll()) infinityitemeditor$scrollToRow(infinityitemeditor$row() + direction * CreativeLayout.activeRows);
        cir.setReturnValue(true);
    }

    // ---- Locked slots and undo; these work on the game's own screen too ----

    @Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
    private void infinityitemeditor$beforeSlotClick(@Nullable Slot slot, int slotId, int buttonNum, ContainerInput input, CallbackInfo ci) {
        infinityitemeditor$carriedBefore = ItemStack.EMPTY;
        if (minecraft.player == null) return;
        ItemStack carried = this.menu.getCarried();
        if (SlotLocks.intercept(slot, buttonNum, input, carried)) {
            ci.cancel();
            return;
        }
        if (slot == null || !slot.mayPickup(minecraft.player)) return;
        if (slot == destroyItemSlot && input == ContainerInput.QUICK_MOVE) {
            infinityitemeditor$clearInventory();
            ci.cancel();
            return;
        }
        boolean inventoryTab = selectedTab.getType() == CreativeModeTab.Type.INVENTORY;
        boolean grid = slot != destroyItemSlot && !inventoryTab && !(slot.container instanceof Inventory);
        if (grid && input == ContainerInput.SWAP && slot.hasItem()) {
            // A number key or the offhand key over a grid item replaces what that slot held.
            ItemStack replaced = minecraft.player.getInventory().getItem(buttonNum);
            if (!replaced.isEmpty()) {
                DeletedItems.begin();
                DeletedItems.record(replaced, buttonNum);
            }
        } else if (!inventoryTab && input == ContainerInput.QUICK_MOVE && slot.container instanceof Inventory && slot.hasItem()) {
            // Shift-click on a hotbar slot deletes its item.
            DeletedItems.begin();
            DeletedItems.record(slot.getItem(), slot.getContainerSlot());
        } else if ((grid || slot == destroyItemSlot) && (input == ContainerInput.PICKUP || input == ContainerInput.QUICK_MOVE)) {
            // Clicking the grid or the delete slot with an item on the cursor deletes it.
            infinityitemeditor$carriedBefore = carried.copy();
        }
    }

    @Inject(method = "slotClicked", at = @At("RETURN"))
    private void infinityitemeditor$afterSlotClick(@Nullable Slot slot, int slotId, int buttonNum, ContainerInput input, CallbackInfo ci) {
        ItemStack before = infinityitemeditor$carriedBefore;
        infinityitemeditor$carriedBefore = ItemStack.EMPTY;
        if (!before.isEmpty() && this.menu.getCarried().isEmpty()) {
            DeletedItems.begin();
            DeletedItems.record(before, -1);
        }
    }

    /** Shift-click on the delete slot: as the game does it, but locked slots keep their items and the rest can be undone. */
    @Unique
    private void infinityitemeditor$clearInventory() {
        InventoryMenu inventory = minecraft.player.inventoryMenu;
        DeletedItems.begin();
        for (int i = 0; i < inventory.slots.size(); i++) {
            int index = UndoSlots.fromMenuSlot(i);
            ItemStack stack = inventory.getSlot(i).getItem();
            if (stack.isEmpty() || SlotLocks.isLocked(index)) continue;
            // Slot 0 is the crafting result, which is not an item you have.
            if (i > 0) DeletedItems.record(stack, index);
            inventory.getSlot(i).set(ItemStack.EMPTY);
            minecraft.gameMode.handleCreativeModeItemAdd(ItemStack.EMPTY, i);
        }
    }
}
