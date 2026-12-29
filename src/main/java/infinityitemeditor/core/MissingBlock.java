package infinityitemeditor.core;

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
import org.jspecify.annotations.Nullable;

import java.util.List;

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
        for (Display.ItemDisplay cube : cubes(mc.level, pos)) mc.player.connection.sendCommand("kill " + cube.getUUID());
    }

    private static List<Display.ItemDisplay> cubes(ClientLevel world, BlockPos pos) {
        return world.getEntitiesOfClass(Display.ItemDisplay.class, new AABB(pos), cube -> {
            Display.ItemDisplay.ItemRenderState shown = cube.itemRenderState();
            return shown != null && hasModel(shown.itemStack());
        });
    }

    /** In the middle of the block: the game itself adds the half to a whole x and z. */
    public static String summonCommand(BlockPos pos) {
        return "summon item_display " + pos.getX() + " " + (pos.getY() + 0.5) + " " + pos.getZ()
                + " {view_range:4f,item:{id:\"minecraft:barrier\",count:1,components:{\"minecraft:item_model\":\"" + MODEL + "\"}}}";
    }
}
