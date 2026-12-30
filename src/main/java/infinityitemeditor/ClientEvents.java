package infinityitemeditor;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.gui.screen.HeadCollectionScreen;
import infinityitemeditor.gui.screen.MainScreen;
import infinityitemeditor.tooltip.ClientContainerPreview;
import infinityitemeditor.tooltip.ContainerPreview;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Key bindings and game events. */
public final class ClientEvents {
    private static final KeyMapping.Category CATEGORY =
            KeyMapping.Category.register(Identifier.fromNamespaceAndPath(InfinityItemEditor.MODID, "main"));

    private static KeyMapping editor;
    private static KeyMapping headCollection;
    private static KeyMapping barrierToggle;
    private static KeyMapping invisibleToggle;
    private static KeyMapping offhandSwing;
    private static KeyMapping saveCollection;
    private static KeyMapping saveItem;
    private static KeyMapping pickData;
    private static KeyMapping makeKey;
    private static KeyMapping copyInventory;
    private static KeyMapping revealObfuscated;
    private static KeyMapping settings;
    private static KeyMapping chatStyle;
    private static KeyMapping revealModels;
    private static KeyMapping unlockSlots;

    private ClientEvents() {
    }

    public static void register() {
        editor = LoaderPlatform.registerKey(new KeyMapping("key.editor", InputConstants.KEY_U, CATEGORY));
        headCollection = LoaderPlatform.registerKey(new KeyMapping("key.headcollection", InputConstants.KEY_V, CATEGORY));
        barrierToggle = LoaderPlatform.registerKey(new KeyMapping("key.barriertoggle", InputConstants.KEY_B, CATEGORY));
        invisibleToggle = LoaderPlatform.registerKey(new KeyMapping("key.invisibletoggle", InputConstants.UNKNOWN.getValue(), CATEGORY));
        offhandSwing = LoaderPlatform.registerKey(new KeyMapping("key.offhandswing", InputConstants.UNKNOWN.getValue(), CATEGORY));
        // The original's debug key (H, only in debug builds): unbound here, set it in Controls.
        saveCollection = LoaderPlatform.registerKey(new KeyMapping("key.debug", InputConstants.UNKNOWN.getValue(), CATEGORY));
        // Saves the hovered item (or the held one) to the Saved Items creative tab; again removes it.
        saveItem = LoaderPlatform.registerKey(new KeyMapping("key.saveitem", InputConstants.KEY_K, CATEGORY));
        // Ctrl + middle click without the mouse: picks the looked-at block or entity with its full data.
        pickData = LoaderPlatform.registerKey(new KeyMapping("key.pickdata", InputConstants.KEY_N, CATEGORY));
        // Gives a key that opens the locked container (shulker box, chest...) held in the main hand.
        makeKey = LoaderPlatform.registerKey(new KeyMapping("key.makekey", InputConstants.KEY_J, CATEGORY));
        // Copies the looked-at player's (or mob's) armor and held items; with Shift, items into shulker boxes.
        copyInventory = LoaderPlatform.registerKey(new KeyMapping("key.copyinventory", InputConstants.KEY_O, CATEGORY));
        // Shows scrambled (obfuscated, §k) text as plain text; again scrambles it back.
        revealObfuscated = LoaderPlatform.registerKey(new KeyMapping("key.chatreveal", InputConstants.KEY_I, CATEGORY));
        // The settings screen (also a button in the Escape menu): unbound, set it in Controls.
        revealModels = LoaderPlatform.registerKey(new KeyMapping("key.revealdisguise", InputConstants.UNKNOWN.getValue(), CATEGORY));
        unlockSlots = LoaderPlatform.registerKey(new KeyMapping("key.unlockslots", InputConstants.UNKNOWN.getValue(), CATEGORY));
        settings = LoaderPlatform.registerKey(new KeyMapping("key.settings", InputConstants.UNKNOWN.getValue(), CATEGORY));
        // Chat prefix, nickname and tag; also the Aa button in chat.
        chatStyle = LoaderPlatform.registerKey(new KeyMapping("key.chatstyle", InputConstants.UNKNOWN.getValue(), CATEGORY));

        LoaderPlatform.onClientTick(ClientEvents::tick);
        // As in the original, the keys also work while an inventory or container screen is open.
        LoaderPlatform.onScreenInit((mc, screen, addWidget) -> {
            // The settings screen, from the Escape menu.
            if (screen instanceof net.minecraft.client.gui.screens.PauseScreen) {
                addWidget.accept(
                        infinityitemeditor.gui.widget.StyledButton.of(4, 4, 90, 20, Component.translatable("gui.settings.open"),
                                () -> mc.gui.setScreen(new infinityitemeditor.gui.screen.SettingsScreen(screen))));
                return;
            }
            if (!(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>)) return;
            LoaderPlatform.onScreenAfterKey(screen, (s, key) -> containerKey(mc, s, key));
            infinityitemeditor.gui.RidingTabs.addTo(mc, screen, addWidget);
            // A small padlock on every slot the user locked.
            infinityitemeditor.compat.McCompat.afterExtract(screen, (s, g, mouseX, mouseY) -> {
                if (!infinityitemeditor.creative.SlotLocks.any()) return;
                infinityitemeditor.compat.McCompat.forEachSlot(s, (slot, x, y) -> {
                    if (infinityitemeditor.creative.SlotLocks.isLocked(infinityitemeditor.creative.SlotLocks.inventorySlot(slot))) {
                        infinityitemeditor.creative.SlotLocks.drawLock(g, x + 10, y - 1);
                    }
                });
            });
        });
        infinityitemeditor.gui.VanillaColorHelper.register();
        infinityitemeditor.gui.ChatStyleBar.register();
        infinityitemeditor.gui.ChatItemGrab.register();
        infinityitemeditor.gui.ContainerPeek.register();        infinityitemeditor.render.MobHeldItems.register();

        // The original's chat handler: a message identical to the previous one is not shown again.
        LoaderPlatform.onChatReceive(
                (message, overlay) -> {
                    if (!overlay) {
                        infinityitemeditor.core.CursedItemLog.message(message);
                        infinityitemeditor.collection.VoidItems.scanChat(message);
                    }
                    return overlay || allowChat(message);
                },
                message -> {
                    infinityitemeditor.collection.VoidItems.scanChat(message);
                    return allowChat(message);
                }
        );

        LoaderPlatform.registerTooltip(data ->
                data instanceof ContainerPreview preview ? new ClientContainerPreview(preview)
                        : data instanceof infinityitemeditor.tooltip.MapPreview map
                        ? new infinityitemeditor.tooltip.ClientMapPreview(map) : null);

        // Shift + right-click a player while holding a player head: the head gets that player's skin.
        LoaderPlatform.onUseEntity((player, level, hand, entity) -> {
            if (!level.isClientSide() || hand != InteractionHand.MAIN_HAND || !player.isShiftKeyDown()
                    || !(entity instanceof Player target)) {
                return InteractionResult.PASS;
            }
            ItemStack held = player.getMainHandItem();
            if (!held.is(Items.PLAYER_HEAD) || !ItemActions.canEdit()) return InteractionResult.PASS;
            ItemStack head = held.copy();
            head.set(DataComponents.PROFILE, target.getProfile());
            if (ItemActions.saveToHand(head)) {
                player.sendOverlayMessage(Component.translatable("gui.head.fromplayer", target.getName()));
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        });
    }

    /** The editor key's name, for tooltips. */
    public static Component editorKeyName() {
        return editor.getTranslatedKeyMessage();
    }

    /** The save key's name, for tooltips. */
    public static Component saveKeyName() {
        return saveItem.getTranslatedKeyMessage();
    }

    private static String lastMessage;

    private static boolean allowChat(Component message) {
        if (!Config.get().dedupeChat) return true;
        String text = message.getString();
        if (text.equals(lastMessage)) return false;
        lastMessage = text;
        return true;
    }

    private static void containerKey(Minecraft mc, net.minecraft.client.gui.screens.Screen screen, net.minecraft.client.input.KeyEvent key) {
        if (mc.player == null || mc.gui.screen() != screen) return;
        // Typing in a text box (such as the creative search) must not open anything.
        if (screen.getFocused() instanceof net.minecraft.client.gui.components.EditBox) return;
        if (screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen creative && creative.isInputCaptured()) return;
        if (key.hasControlDown() && key.key() == InputConstants.KEY_C) {
            var slot = infinityitemeditor.compat.McCompat.hoveredSlot(screen);
            if (slot != null && slot.hasItem()) {
                ItemActions.copyGiveCommand(slot.getItem());
            }
            return;
        }
        if (key.hasControlDown() && key.key() == InputConstants.KEY_V) {
            String clip = mc.keyboardHandler.getClipboard();
            var parsed = ItemActions.parseClipboardItem(clip);
            if (parsed.isPresent() && ItemActions.canEdit()) {
                var slot = infinityitemeditor.compat.McCompat.hoveredSlot(screen);
                int index = infinityitemeditor.creative.SlotLocks.inventorySlot(slot);
                boolean ok;
                if (index >= 0) {
                    ok = !infinityitemeditor.creative.SlotLocks.isLocked(index) && ItemActions.setInventorySlot(index, parsed.get());
                } else {
                    ok = ItemActions.give(parsed.get());
                }
                if (ok) {
                    mc.player.sendOverlayMessage(Component.translatable("gui.clipboard.pasted", parsed.get().getHoverName()));
                }
            }
            return;
        }
        if (mc.player.isCreative() && key.hasControlDown() && key.key() == InputConstants.KEY_Z) {
            infinityitemeditor.creative.DeletedItems.undo();
            return;
        }
        // Delete removes the hovered stack of your own, with Shift every stack of that kind. Left to Inventory Trash while it is installed.
        if (mc.player.isCreative() && key.key() == InputConstants.KEY_DELETE && !LoaderPlatform.isModLoaded("inventorytrash")) {
            int index = infinityitemeditor.creative.SlotLocks.inventorySlot(infinityitemeditor.compat.McCompat.hoveredSlot(screen));
            if (index >= 0) infinityitemeditor.creative.DeletedItems.delete(index, key.hasShiftDown());
            return;
        }
        if (editor.matches(key)) {
            var slot = infinityitemeditor.compat.McCompat.hoveredSlot(screen);
            int index = infinityitemeditor.creative.SlotLocks.inventorySlot(slot);
            if (slot != null && index >= 0 && slot.hasItem()) {
                // Saved back into the slot it came from.
                mc.gui.setScreen(new MainScreen(screen, infinityitemeditor.gui.EditSession.forSlot(index, slot.getItem())));
            } else if (slot != null && slot.hasItem() && screen instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen) {
                // An item of the creative grid is only a template: the edited copy goes to a free slot.
                mc.gui.setScreen(new MainScreen(screen, infinityitemeditor.gui.EditSession.forStack(slot.getItem())));
            } else {
                mc.gui.setScreen(MainScreen.forHand(screen));
            }
        } else if (headCollection.matches(key)) {
            mc.gui.setScreen(new HeadCollectionScreen(screen));
        } else if (barrierToggle.matches(key)) {
            toggleBarriers(mc);
        } else if (invisibleToggle.matches(key)) {
            toggleInvisibleEntities(mc);
        } else if (revealModels.matches(key)) {
            toggleDisguiseModels(mc);
        } else if (unlockSlots.matches(key)) {
            infinityitemeditor.creative.SlotLocks.unlockAll(mc);
        } else if (offhandSwing.matches(key)) {
            mc.player.swing(InteractionHand.OFF_HAND, mc.player.getOffhandItem().getAttackAnimation(), true);
        } else if (saveItem.matches(key)) {
            var slot = infinityitemeditor.compat.McCompat.hoveredSlot(screen);
            infinityitemeditor.tabs.ModTabs.toggleSaved(slot != null && slot.hasItem() ? slot.getItem() : mc.player.getMainHandItem());
        }
    }

    public static void toggleBarriers(Minecraft mc) {
        Config config = Config.get();
        config.barriersVisible = !config.barriersVisible;
        Config.save();
        redrawBlocks(mc);
        mc.player.sendOverlayMessage(Component.translatable(config.barriersVisible ? "gui.barriers.shown" : "gui.barriers.hidden"));
    }

    public static void toggleDisguiseModels(Minecraft mc) {
        Config config = Config.get();
        config.revealDisguiseModels = !config.revealDisguiseModels;
        Config.save();
        mc.player.sendOverlayMessage(Component.translatable(config.revealDisguiseModels ? "gui.disguisemodels.shown" : "gui.disguisemodels.hidden"));
    }

    public static void redrawBlocks(Minecraft mc) {
        // Re-mesh every section in view, in place: the old geometry stays drawn until each new
        // mesh is ready, so no chunk blinks out (a full invalidate made them vanish and reload).
        if (mc.level != null && mc.player != null) {
            int r = mc.options.getEffectiveRenderDistance() + 1;
            net.minecraft.core.SectionPos at = net.minecraft.core.SectionPos.of(mc.player.blockPosition());
            mc.level.setSectionRangeDirty(at.x() - r, mc.level.getMinSectionY(), at.z() - r,
                    at.x() + r, mc.level.getMaxSectionY(), at.z() + r);
        }
    }

    public static void toggleInvisibleEntities(Minecraft mc) {
        Config config = Config.get();
        config.invisibleEntitiesVisible = !config.invisibleEntitiesVisible;
        Config.save();
        mc.player.sendOverlayMessage(Component.translatable(config.invisibleEntitiesVisible ? "gui.invisible.shown" : "gui.invisible.hidden"));
    }

    /** Pending block_state to attach after a server block-entity pick (e.g. a waterlogged chest). */
    private static net.minecraft.world.item.component.BlockItemStateProperties pendingPickState;
    private static net.minecraft.world.item.Item pendingPickItem;
    private static int pendingPickTicks;

    /** Vanilla's Ctrl + pick block, plus block state properties (snowy, waterlogged, lit, double...). */
    private static void pickWithData(Minecraft mc) {
        if (mc.gameMode == null || mc.hitResult == null || mc.level == null) return;
        if (!mc.player.hasInfiniteMaterials()) {
            mc.player.sendOverlayMessage(Component.translatable("gui.pickdata.creative"));
            return;
        }
        switch (mc.hitResult) {
            case net.minecraft.world.phys.BlockHitResult block when block.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK -> {
                net.minecraft.core.BlockPos pos = block.getBlockPos();
                net.minecraft.world.level.block.state.BlockState state = mc.level.getBlockState(pos);
                java.util.Map<String, String> props = nonDefaultBlockState(state);
                if (!props.isEmpty() && !state.hasBlockEntity()) {
                    ItemStack picked = state.getCloneItemStack(mc.level, pos, true);
                    if (!picked.isEmpty()) {
                        picked.set(DataComponents.BLOCK_STATE, new net.minecraft.world.item.component.BlockItemStateProperties(props));
                        if (ItemActions.saveToHand(picked)) {
                            mc.player.sendOverlayMessage(Component.literal("Picked ")
                                    .append(picked.getHoverName())
                                    .append(Component.literal(" (" + formatProps(props) + ")").withStyle(net.minecraft.ChatFormatting.GRAY)));
                            return;
                        }
                    }
                }
                if (!props.isEmpty() && state.hasBlockEntity()) {
                    pendingPickState = new net.minecraft.world.item.component.BlockItemStateProperties(props);
                    pendingPickItem = state.getBlock().asItem();
                    pendingPickTicks = 20;
                }
                mc.gameMode.handlePickItemFromBlock(pos, true);
            }
            case net.minecraft.world.phys.EntityHitResult entity -> {
                // Vanilla copies data only for player-like entities: a mob gives a plain egg. With
                // op the server is asked for the mob's data, and the egg is built from it.
                if (!infinityitemeditor.core.EntityEggs.pick(mc, entity.getEntity())) {
                    mc.gameMode.handlePickItemFromEntity(entity.getEntity(), true);
                }
            }
            default -> {
            }
        }
    }

    private static java.util.Map<String, String> nonDefaultBlockState(net.minecraft.world.level.block.state.BlockState state) {
        net.minecraft.world.level.block.state.BlockState def = state.getBlock().defaultBlockState();
        java.util.Map<String, String> diff = new java.util.LinkedHashMap<>();
        for (var p : state.getBlock().getStateDefinition().getProperties()) {
            putIfDifferent(diff, def, state, p);
        }
        return diff;
    }

    private static <T extends Comparable<T>> void putIfDifferent(
            java.util.Map<String, String> out,
            net.minecraft.world.level.block.state.BlockState def,
            net.minecraft.world.level.block.state.BlockState state,
            net.minecraft.world.level.block.state.properties.Property<T> p) {
        T val = state.getValue(p);
        if (!val.equals(def.getValue(p))) out.put(p.getName(), p.getName(val));
    }

    private static String formatProps(java.util.Map<String, String> props) {
        StringBuilder sb = new StringBuilder();
        for (var e : props.entrySet()) {
            if (!sb.isEmpty()) sb.append(", ");
            sb.append(e.getKey()).append(": ").append(e.getValue());
        }
        return sb.toString();
    }

    private static void tick(Minecraft mc) {
        infinityitemeditor.core.ChatStyle.tick();
        infinityitemeditor.gui.screen.SignScreen.watch(mc);
        infinityitemeditor.render.InvisiblePlayerNameplates.tick(mc);
        infinityitemeditor.render.DisguiseModels.tick(mc);
        infinityitemeditor.render.SpectatorHeads.tick(mc);
        if (mc.player == null) {
            // Drain clicks made on the title screen so they don't fire on joining.
            while (editor.consumeClick()) ;
            while (headCollection.consumeClick()) ;
            while (saveItem.consumeClick()) ;
            while (pickData.consumeClick()) ;
            while (makeKey.consumeClick()) ;
            while (copyInventory.consumeClick()) ;
            while (revealObfuscated.consumeClick()) ;
            while (settings.consumeClick()) ;
            while (chatStyle.consumeClick()) ;
            return;
        }
        infinityitemeditor.core.PotionHitLog.tick(mc);
        infinityitemeditor.collection.VoidItems.tick(mc);
        if (pendingPickState != null && pendingPickTicks-- > 0) {
            ItemStack held = mc.player.getMainHandItem();
            if (!held.isEmpty() && held.is(pendingPickItem) && !held.has(DataComponents.BLOCK_STATE)) {
                ItemStack withState = held.copy();
                withState.set(DataComponents.BLOCK_STATE, pendingPickState);
                ItemActions.saveToHand(withState);
                pendingPickState = null;
                pendingPickItem = null;
            }
        } else if (pendingPickTicks <= 0) {
            pendingPickState = null;
            pendingPickItem = null;
        }
        while (settings.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(new infinityitemeditor.gui.screen.SettingsScreen(null));
        }
        while (chatStyle.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(new infinityitemeditor.gui.screen.ChatStyleScreen(null, null));
        }
        while (copyInventory.consumeClick()) {
            if (mc.gui.screen() == null) {
                if (mc.player.isShiftKeyDown()) {
                    infinityitemeditor.core.InventoryCopy.copy(mc);
                } else {
                    ItemActions.copyEntityGear(mc);
                }
            }
        }
        while (revealObfuscated.consumeClick()) {
            if (mc.gui.screen() != null) continue;
            Config revealConfig = Config.get();
            revealConfig.chatRevealObfuscated = !revealConfig.chatRevealObfuscated;
            Config.save();
            mc.player.sendOverlayMessage(Component.translatable(revealConfig.chatRevealObfuscated ? "gui.chatreveal.on" : "gui.chatreveal.off"));
        }
        while (makeKey.consumeClick()) {
            if (mc.gui.screen() != null) continue;
            ItemStack held = mc.player.getMainHandItem();
            infinityitemeditor.core.LockKeys.Key key = infinityitemeditor.core.LockKeys.keyFor(held);
            if (key == null) {
                // Not locked: lock it to the offhand item, or to a new key when the offhand is empty.
                if (!infinityitemeditor.core.LockKeys.canLock(held)) {
                    mc.player.sendOverlayMessage(Component.translatable("gui.lock.notcontainer"));
                    continue;
                }
                if (!ItemActions.canEdit()) continue;
                ItemStack offhand = mc.player.getOffhandItem();
                ItemStack newKey = offhand.isEmpty() ? infinityitemeditor.core.LockKeys.newKey(null) : offhand;
                ItemStack locked = held.copy();
                locked.set(DataComponents.LOCK, infinityitemeditor.core.LockKeys.lockMatching(newKey));
                if (!ItemActions.saveToHand(locked)) continue;
                if (offhand.isEmpty()) {
                    if (ItemActions.give(newKey.copy())) {
                        mc.player.sendOverlayMessage(Component.translatable("gui.lock.keygiven", newKey.getHoverName()));
                    }
                } else {
                    mc.player.sendOverlayMessage(Component.translatable("gui.lock.locked", offhand.getHoverName()));
                }
            } else if (ItemActions.give(key.stack().copy())) {
                mc.player.sendOverlayMessage(Component.translatable(key.partialIgnored() ? "gui.lock.keygiven.partial" : "gui.lock.keygiven",
                        key.stack().getHoverName()));
            }
        }
        while (pickData.consumeClick()) {
            if (mc.gui.screen() == null) pickWithData(mc);
        }
        while (editor.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(MainScreen.forHand(null));
        }
        while (headCollection.consumeClick()) {
            if (mc.gui.screen() == null) mc.gui.setScreen(new HeadCollectionScreen(null));
        }
        while (barrierToggle.consumeClick()) {
            toggleBarriers(mc);
        }
        while (invisibleToggle.consumeClick()) {
            toggleInvisibleEntities(mc);
        }
        while (revealModels.consumeClick()) {
            toggleDisguiseModels(mc);
        }
        while (unlockSlots.consumeClick()) {
            infinityitemeditor.creative.SlotLocks.unlockAll(mc);
        }
        while (offhandSwing.consumeClick()) {
            mc.player.swing(InteractionHand.OFF_HAND, mc.player.getOffhandItem().getAttackAnimation(), true);
        }
        while (saveItem.consumeClick()) {
            if (mc.gui.screen() == null) infinityitemeditor.tabs.ModTabs.toggleSaved(mc.player.getMainHandItem());
        }
        while (saveCollection.consumeClick()) {
            ItemStack held = mc.player.getMainHandItem();
            var contents = held.get(DataComponents.CONTAINER);
            if (contents == null || contents.nonEmptyItemCopyStream().findAny().isEmpty()) {
                mc.player.sendOverlayMessage(Component.translatable("gui.collection.needcontainer"));
                continue;
            }
            boolean saved = infinityitemeditor.collection.LegacyCollections.save(held.getHoverName().getString(),
                    contents.nonEmptyItemCopyStream().toList());
            mc.player.sendOverlayMessage(Component.translatable(saved ? "gui.collection.added" : "gui.collection.failed"));
        }
    }
}
