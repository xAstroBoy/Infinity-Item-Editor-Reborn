package infinityitemeditor.core;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Copies what a player (or any entity) carries. With operator permissions the server is asked
 * for the entity's full data (vanilla's F3+I query): inventory, armor, offhand, ender chest, a
 * mob's or minecart's items. Without them only what the client sees: held items and armor.
 * The items come packed in named shulker boxes, 27 to a box.
 */
public final class InventoryCopy {
    private static final double RANGE = 64.0;

    private InventoryCopy() {
    }

    /** The entity under the crosshair, up to 64 blocks away. */
    public static @Nullable Entity target(Minecraft mc) {
        if (mc.player == null) return null;
        if (mc.hitResult instanceof EntityHitResult hit) return hit.getEntity();
        Vec3 eye = mc.player.getEyePosition();
        Vec3 look = mc.player.getViewVector(1.0F);
        Vec3 end = eye.add(look.scale(RANGE));
        AABB box = mc.player.getBoundingBox().expandTowards(look.scale(RANGE)).inflate(1.0);
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(mc.player, eye, end, box, e -> !e.isSpectator(), RANGE * RANGE);
        return hit == null ? null : hit.getEntity();
    }

    public static void copy(Minecraft mc) {
        if (mc.player == null || mc.getConnection() == null) return;
        Entity target = target(mc);
        if (target == null) {
            mc.player.sendOverlayMessage(Component.translatable("gui.invcopy.notarget"));
            return;
        }
        String name = target.getName().getString();
        if (mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            mc.player.sendOverlayMessage(Component.translatable("gui.invcopy.asking", name));
            mc.getConnection().getDebugQueryHandler().queryEntityTag(target.getId(), tag -> {
                if (tag == null) {
                    fromClient(mc, target, name);
                } else {
                    fromServer(mc, tag, name);
                }
            });
        } else {
            fromClient(mc, target, name);
        }
    }

    /** An entity's items as the server knows them. */
    public record Snapshot(List<ItemStack> inventory, List<ItemStack> ender) {
    }

    public static Snapshot parse(CompoundTag tag) {
        List<ItemStack> inventory = new ArrayList<>();
        // Armor, offhand, body and saddle live in "equipment" since 1.21.5.
        if (tag.get("equipment") instanceof CompoundTag equipment) {
            for (String key : equipment.keySet()) readOne(equipment.get(key), inventory);
        }
        readList(tag.get("Inventory"), inventory);
        readList(tag.get("Items"), inventory);
        if (tag.get("Item") != null) readOne(tag.get("Item"), inventory);
        List<ItemStack> ender = new ArrayList<>();
        readList(tag.get("EnderItems"), ender);
        return new Snapshot(inventory, ender);
    }

    /** Full data from the server. */
    private static void fromServer(Minecraft mc, CompoundTag tag, String name) {
        Snapshot s = parse(tag);
        int boxes = give(mc, s.inventory(), name + "'s Inventory", "minecraft:light_gray_shulker_box")
                + give(mc, s.ender(), name + "'s Ender Chest", "minecraft:purple_shulker_box");
        report(mc, s.inventory().size() + s.ender().size(), boxes, name, true);
    }

    // ------------------------------------------------------------ nearby players tab

    /** Full inventories fetched from the server, by player. */
    private static final java.util.Map<java.util.UUID, Snapshot> FETCHED = new java.util.concurrent.ConcurrentHashMap<>();
    private static final java.util.ArrayDeque<Integer> QUEUE = new java.util.ArrayDeque<>();
    private static long inFlightSince;
    private static long lastDone;

    public static @Nullable Snapshot fetched(java.util.UUID player) {
        return FETCHED.get(player);
    }

    /** True while a fetch round is waiting on the server (the query handler keeps one callback). */
    public static boolean busy() {
        return !QUEUE.isEmpty() && System.currentTimeMillis() - inFlightSince < 3000;
    }

    public static boolean canFetch(Minecraft mc) {
        return mc.player != null && mc.getConnection() != null
                && mc.player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
    }

    /**
     * Asks the server for each player's full data, one at a time (the query handler keeps one
     * callback). When the last answer arrives the given action runs, to refresh the tab.
     */
    public static void fetchAll(Minecraft mc, List<? extends Entity> players, Runnable done) {
        // Tabs can be built from other threads (search index, JEI): only ask from the game thread.
        if (!canFetch(mc) || !mc.isSameThread()) return;
        long now = System.currentTimeMillis();
        if (!QUEUE.isEmpty() && now - inFlightSince < 3000) return;
        // The refresh after a fetch rebuilds the tab: don't start another round from that.
        if (now - lastDone < 2000) return;
        QUEUE.clear();
        // Stand-ins (SpectatorHeads) have negative ids, which the server never answers.
        for (Entity p : players) if (p.getId() >= 0) QUEUE.add(p.getId());
        next(mc, done);
    }

    private static void next(Minecraft mc, Runnable done) {
        Integer id = QUEUE.peek();
        if (id == null || mc.getConnection() == null || mc.level == null) {
            QUEUE.clear();
            lastDone = System.currentTimeMillis();
            done.run();
            return;
        }
        inFlightSince = System.currentTimeMillis();
        mc.getConnection().getDebugQueryHandler().queryEntityTag(id, tag -> {
            QUEUE.poll();
            Entity e = mc.level == null ? null : mc.level.getEntity(id);
            if (tag != null && e != null) FETCHED.put(e.getUUID(), parse(tag));
            // The query handler forgets its callback right after this one: ask the next question later.
            mc.schedule(() -> next(mc, done));
        });
    }

    /** Only what this client knows: the entity's equipment. */
    private static void fromClient(Minecraft mc, Entity target, String name) {
        List<ItemStack> items = new ArrayList<>();
        if (target instanceof LivingEntity living) {
            for (EquipmentSlot slot : EquipmentSlot.values()) {
                ItemStack stack = living.getItemBySlot(slot);
                if (!stack.isEmpty()) items.add(stack.copy());
            }
        } else {
            ItemStack pick = target.getPickResult();
            if (pick != null && !pick.isEmpty()) items.add(pick.copy());
        }
        int boxes = give(mc, items, name + "'s Equipment", "minecraft:light_gray_shulker_box");
        report(mc, items.size(), boxes, name, false);
    }

    private static void report(Minecraft mc, int items, int boxes, String name, boolean full) {
        if (mc.player == null) return;
        if (items == 0) {
            mc.player.sendOverlayMessage(Component.translatable("gui.invcopy.empty", name));
            return;
        }
        mc.player.sendOverlayMessage(Component.translatable(full ? "gui.invcopy.full" : "gui.invcopy.visible", items, name, boxes));
    }

    private static void readList(@Nullable Tag tag, List<ItemStack> out) {
        if (!(tag instanceof ListTag list)) return;
        for (Tag entry : list) readOne(entry, out);
    }

    private static void readOne(@Nullable Tag tag, List<ItemStack> out) {
        if (tag == null) return;
        ItemData.fromTag(tag).result().filter(s -> !s.isEmpty()).ifPresent(out::add);
    }

    /** Packs the items 27 to a named shulker box and gives the boxes. Returns how many were given. */
    private static int give(Minecraft mc, List<ItemStack> items, String title, String boxId) {
        if (items.isEmpty()) return 0;
        net.minecraft.world.item.Item box = ItemData.itemById(boxId).orElse(Items.SHULKER_BOX);
        int parts = (items.size() + 26) / 27;
        int given = 0;
        for (int part = 0; part < parts; part++) {
            List<ItemStack> chunk = items.subList(part * 27, Math.min(items.size(), (part + 1) * 27));
            ItemStack stack = new ItemStack(box);
            stack.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(new ArrayList<>(chunk)));
            String label = parts > 1 ? title + " (" + (part + 1) + "/" + parts + ")" : title;
            stack.set(DataComponents.CUSTOM_NAME, Component.literal(label)
                    .withStyle(s -> s.withItalic(false).withColor(ChatFormatting.AQUA)));
            if (ItemActions.give(stack)) given++;
        }
        return given;
    }
}
