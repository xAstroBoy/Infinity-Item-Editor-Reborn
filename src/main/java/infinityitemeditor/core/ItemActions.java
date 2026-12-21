package infinityitemeditor.core;

import infinityitemeditor.InfinityItemEditor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

/**
 * Puts edited items into the game.
 * <p>
 * In creative mode the item goes through the normal creative inventory packet, which works
 * on any server. In singleplayer survival the integrated server's inventory is set directly.
 */
public final class ItemActions {
    private ItemActions() {
    }

    public static boolean canEdit() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && (mc.player.isCreative() || mc.hasSingleplayerServer());
    }

    /** Replaces the item in the selected hotbar slot. */
    public static boolean saveToHand(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null) return false;
        int hotbar = player.getInventory().getSelectedSlot();
        return setInventorySlot(hotbar, stack);
    }

    /**
     * Sets a slot of the player's own inventory (0-8 hotbar, 9-35 main, 36-39 armor, 40 offhand).
     */
    public static boolean setInventorySlot(int inventorySlot, ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null) return false;
        ItemStack copy = stack.copy();

        if (player.isCreative()) {
            int menuSlot = toMenuSlot(inventorySlot);
            if (menuSlot >= 0) {
                player.getInventory().setItem(inventorySlot, copy);
                mc.gameMode.handleCreativeModeItemAdd(copy, menuSlot);
                return true;
            }
        }

        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            server.execute(() -> {
                ServerPlayer serverPlayer = server.getPlayerList().getPlayer(player.getUUID());
                if (serverPlayer != null) {
                    serverPlayer.getInventory().setItem(inventorySlot, copy.copy());
                    serverPlayer.inventoryMenu.broadcastChanges();
                }
            });
            return true;
        }

        player.sendOverlayMessage(Component.translatable("gui.main.needcreative"));
        return false;
    }

    /** Converts an Inventory index to the InventoryMenu slot index used by the creative packet. */
    private static int toMenuSlot(int inventorySlot) {
        if (inventorySlot >= 0 && inventorySlot <= 8) return 36 + inventorySlot;
        if (inventorySlot >= 9 && inventorySlot <= 35) return inventorySlot;
        if (inventorySlot >= 36 && inventorySlot <= 39) return 8 - (inventorySlot - 36);
        if (inventorySlot == 40) return 45;
        return -1;
    }

    /** Gives the item into the first free inventory slot. */
    public static boolean give(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return false;
        int free = mc.player.getInventory().getFreeSlot();
        if (free < 0) {
            mc.player.sendOverlayMessage(Component.translatable("gui.main.inventoryfull"));
            return false;
        }
        return setInventorySlot(free, stack);
    }

    /** Drops the item in front of the player (creative only, like the creative inventory). */
    public static boolean drop(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.gameMode == null || stack.isEmpty()) return false;
        if (!ServerGuard.allowDrop()) {
            mc.player.sendOverlayMessage(Component.translatable("gui.serverguard.slow"));
            return false;
        }
        if (!mc.player.isCreative()) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (server == null) {
                mc.player.sendOverlayMessage(Component.translatable("gui.main.needcreative"));
                return false;
            }
            ItemStack copy = stack.copy();
            server.execute(() -> {
                ServerPlayer serverPlayer = server.getPlayerList().getPlayer(mc.player.getUUID());
                if (serverPlayer != null) {
                    ItemEntity entity = new ItemEntity(serverPlayer.level(), serverPlayer.getX(), serverPlayer.getEyeY() - 0.3, serverPlayer.getZ(), copy);
                    entity.setDeltaMovement(serverPlayer.getLookAngle().scale(0.3));
                    entity.setPickUpDelay(40);
                    serverPlayer.level().addFreshEntity(entity);
                }
            });
            return true;
        }
        mc.gameMode.handleCreativeModeItemDrop(stack.copy());
        return true;
    }

    public static void copyGiveCommand(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        String command = ItemData.giveCommand(stack);
        mc.keyboardHandler.setClipboard(command);
        if (mc.player != null) {
            mc.player.sendOverlayMessage(Component.translatable("gui.main.copied"));
        }
        InfinityItemEditor.LOGGER.debug("Copied give command ({} chars)", command.length());
    }

    /**
     * Parses a clipboard string as either raw item SNBT ({id:...,components:...}) or a
     * /give <target> <item>[components] [count] command (also accepting bare <item>[components]).
     */
    public static java.util.Optional<ItemStack> parseClipboardItem(String raw) {
        if (raw == null) return java.util.Optional.empty();
        String s = raw.trim();
        if (s.isEmpty()) return java.util.Optional.empty();
        if (s.startsWith("{")) {
            return ItemData.fromSnbt(s).result().filter(st -> !st.isEmpty());
        }
        // Strip leading /give <target> or /minecraft:give <target>
        String body = s.startsWith("/") ? s.substring(1).trim() : s;
        if (body.startsWith("minecraft:give ")) body = body.substring("minecraft:give ".length()).trim();
        else if (body.startsWith("give ")) body = body.substring("give ".length()).trim();
        else if (!body.contains(":") && !body.contains("[")) return java.util.Optional.empty();
        // Skip target selector/player name if we stripped a give command
        if (!s.equals(body)) {
            int sp = body.indexOf(' ');
            if (sp < 0) return java.util.Optional.empty();
            body = body.substring(sp + 1).trim();
        }
        try {
            com.mojang.brigadier.StringReader reader = new com.mojang.brigadier.StringReader(body);
            var parsed = new net.minecraft.commands.arguments.item.ItemParser(ItemData.registries()).parse(reader);
            int count = 1;
            reader.skipWhitespace();
            if (reader.canRead()) {
                try {
                    count = Math.max(1, Math.min(99, reader.readInt()));
                } catch (Exception ignored) {
                    // ignore trailing text
                }
            }
            ItemStack stack = new ItemStack(parsed.item(), count, parsed.components());
            return stack.isEmpty() ? java.util.Optional.empty() : java.util.Optional.of(stack);
        } catch (Exception e) {
            return java.util.Optional.empty();
        }
    }

    /** Copies the looked-at living entity's armor and held items directly onto the player's own slots. */
    public static boolean copyEntityGear(Minecraft mc) {
        if (mc.player == null || !canEdit()) return false;
        if (!(InventoryCopy.target(mc) instanceof net.minecraft.world.entity.LivingEntity target)) {
            mc.player.sendOverlayMessage(Component.translatable("gui.copygear.none"));
            return false;
        }
        int copied = 0;
        net.minecraft.world.entity.EquipmentSlot[] armor = {
                net.minecraft.world.entity.EquipmentSlot.FEET,
                net.minecraft.world.entity.EquipmentSlot.LEGS,
                net.minecraft.world.entity.EquipmentSlot.CHEST,
                net.minecraft.world.entity.EquipmentSlot.HEAD
        };
        for (int i = 0; i < armor.length; i++) {
            if (equip(mc.player, 36 + i, target.getItemBySlot(armor[i]))) copied++;
        }
        if (equip(mc.player, mc.player.getInventory().getSelectedSlot(), target.getMainHandItem())) copied++;
        if (equip(mc.player, 40, target.getOffhandItem())) copied++;
        mc.player.sendOverlayMessage(Component.translatable(copied > 0 ? "gui.copygear.done" : "gui.copygear.empty",
                target.getDisplayName(), copied));
        return copied > 0;
    }

    /** Puts the item in the slot, first moving what was there to a free slot so nothing is lost. */
    private static boolean equip(LocalPlayer player, int slot, ItemStack stack) {
        if (stack.isEmpty()) return false;
        ItemStack old = player.getInventory().getItem(slot);
        if (ItemStack.matches(old, stack)) return false;
        if (!old.isEmpty() && !give(old.copy())) return false;
        return setInventorySlot(slot, stack);
    }
}
