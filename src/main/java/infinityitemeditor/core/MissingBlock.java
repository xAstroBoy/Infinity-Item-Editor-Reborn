package infinityitemeditor.core;

import infinityitemeditor.compat.McCompat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Display;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The missing texture block. Every block of the game has a texture, so it is made of two things: a
 * barrier, placed by its own item, and in it a full-size item display whose model does not exist.
 * The game draws that as the pink and black cube, for everyone and without any mod.
 */
public final class MissingBlock {
    /** A model that no game or resource pack has. */
    public static final String MODEL = "minecraft:missing_texture_block";

    /** Where the barrier goes, between the click and the game's answer to it. */
    private static @Nullable BlockPos placing;
    /** The cubes removed in the last two seconds, and when. */
    private static final Map<UUID, Long> REMOVED = new HashMap<>();

    private MissingBlock() {
    }

    private static boolean hasModel(ItemStack stack) {
        var model = stack.get(DataComponents.ITEM_MODEL);
        return model != null && model.toString().equals(MODEL);
    }

    /** Before the game handles the click on a block: remembers the spot. */
    public static void beforeUse(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
        placing = null;
        ItemStack held = player.getItemInHand(hand);
        if (!player.hasInfiniteMaterials() || player.isSpectator() || !held.is(Items.BARRIER) || !hasModel(held)) return;
        BlockPlaceContext context = new BlockPlaceContext(player, hand, held, hit);
        if (context.canPlace()) placing = context.getClickedPos().immutable();
    }

    /** After it: when the barrier stands there, the cube goes in. */
    public static void afterUse(LocalPlayer player) {
        BlockPos pos = placing;
        placing = null;
        ClientLevel world = Minecraft.getInstance().level;
        if (pos == null || world == null || !world.getBlockState(pos).is(Blocks.BARRIER) || !cubes(world, pos).isEmpty()) return;
        player.connection.sendCommand(summonCommand(pos));
    }

    /** The block is broken: its cube goes too, which would otherwise stay in the air. */
    public static void broken(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        for (Display.ItemDisplay cube : cubes(mc.level, pos)) remove(mc.player, cube);
    }

    /**
     * A left click in creative on a cube that lost its barrier (blown up, removed with WorldEdit...):
     * nothing is there to break, so the click removes the cube itself.
     */
    public static boolean attack() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (mc.level == null || player == null || !player.hasInfiniteMaterials() || player.isSpectator()) return false;
        Vec3 eye = player.getEyePosition();
        Vec3 end = eye.add(player.getLookAngle().scale(player.blockInteractionRange()));
        // what the crosshair is on already, a little further: a block in the same spot does not hide the cube
        HitResult hit = mc.hitResult;
        double nearest = hit == null || hit.getType() == HitResult.Type.MISS ? Double.MAX_VALUE : hit.getLocation().distanceTo(eye) + 0.01;
        Display.ItemDisplay target = null;
        for (Display.ItemDisplay cube : cubes(mc.level, new AABB(eye, end).inflate(1))) {
            BlockPos pos = cube.blockPosition();
            if (mc.level.getBlockState(pos).is(Blocks.BARRIER)) continue;
            AABB box = new AABB(pos);
            double distance = box.contains(eye) ? 0 : box.clip(eye, end).map(eye::distanceTo).orElse(Double.MAX_VALUE);
            if (distance < nearest) {
                nearest = distance;
                target = cube;
            }
        }
        if (target == null) return false;
        remove(player, target);
        return true;
    }

    /**
     * Minecraft's own /kill takes any entity. Many servers replace it with one that only takes player
     * names; there the cube is made invisible instead, with a shadow so large (and unseen) that
     * TotalFreedom's display guard deletes it within seconds.
     */
    private static void remove(LocalPlayer player, Display.ItemDisplay cube) {
        REMOVED.put(cube.getUUID(), System.currentTimeMillis());
        player.connection.sendCommand(McCompat.killTakesEntities(player.connection) ? "kill " + cube.getUUID()
                : "data merge entity " + cube.getUUID() + " {view_range:0f,shadow_radius:9f,shadow_strength:0f}");
    }

    private static List<Display.ItemDisplay> cubes(ClientLevel world, BlockPos pos) {
        return cubes(world, new AABB(pos));
    }

    /** The visible cubes: not those just removed, which the server may not have answered yet. */
    private static List<Display.ItemDisplay> cubes(ClientLevel world, AABB area) {
        long now = System.currentTimeMillis();
        REMOVED.values().removeIf(time -> now - time > 2000);
        return world.getEntitiesOfClass(Display.ItemDisplay.class, area, cube -> {
            Display.ItemDisplay.ItemRenderState shown = cube.itemRenderState();
            return shown != null && hasModel(shown.itemStack()) && cube.shouldRenderAtSqrDistance(1) && !REMOVED.containsKey(cube.getUUID());
        });
    }

    /** In the middle of the block: the game itself adds the half to a whole x and z. */
    public static String summonCommand(BlockPos pos) {
        return "summon item_display " + pos.getX() + " " + (pos.getY() + 0.5) + " " + pos.getZ()
                + " {view_range:4f,item:{id:\"minecraft:barrier\",count:1,components:{\"minecraft:item_model\":\"" + MODEL + "\"}}}";
    }
}
