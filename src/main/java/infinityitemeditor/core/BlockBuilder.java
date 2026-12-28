package infinityitemeditor.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.commands.arguments.blocks.BlockStateParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.AttachedStemBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

/**
 * Places the blocks that no item is sure to place (an end portal, a potted plant, a crop off
 * its farmland...) with /setblock: that one block, and never anything around it.
 */
public final class BlockBuilder {
    private BlockBuilder() {
    }

    /** Whether the block's own item is sure to place it. A seed isn't: it wants farmland. */
    private static boolean itemPlaces(Block block, ItemStack held, BlockPlaceContext context) {
        Item own = ItemData.placingItem(block);
        if (own == Items.WATER_BUCKET || own == Items.LAVA_BUCKET) return true;
        if (!(own instanceof StandingAndWallBlockItem)) return false;
        // A skin, a sign's text or a banner's pattern only comes along with the item.
        if (held.has(DataComponents.PROFILE) || held.has(DataComponents.BLOCK_ENTITY_DATA) || held.has(DataComponents.BANNER_PATTERNS)) return true;
        return context.getClickedFace().getAxis().isHorizontal() && block.getStateForPlacement(context) != null;
    }

    /** The right click on a block. Null leaves it to the game. */
    public static @Nullable InteractionResult click(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.hasInfiniteMaterials() || player.isSpectator()) return null;
        ItemStack held = player.getItemInHand(hand);
        Optional<Block> look = ItemData.blockLook(held).filter(block -> !block.defaultBlockState().isAir());
        ClientLevel world = Minecraft.getInstance().level;
        if (look.isEmpty() || world == null) return null;
        // A chest still opens, as with any block in hand.
        if (!player.isSecondaryUseActive() && world.getBlockState(hit.getBlockPos()).getMenuProvider(world, hit.getBlockPos()) != null) return null;

        BlockPlaceContext context = new BlockPlaceContext(player, hand, held, hit);
        Block block = look.get();
        if (itemPlaces(block, held, context)) return null;
        if (!context.canPlace()) return InteractionResult.FAIL;
        // The block's own choice first (its sides, water in it); it may refuse the spot, /setblock doesn't.
        BlockState state = block.getStateForPlacement(context);
        boolean refused = state == null || !state.is(block);
        if (refused) state = block.defaultBlockState();
        // A block with an item turns itself, where it accepts the spot.
        if (refused || ItemData.placingItem(block) == Items.AIR) {
            state = directed(state, context.getNearestLookingDirection(), context.getHorizontalDirection(), context.getClickedFace());
        }
        player.connection.sendCommand(setBlockCommand(state, context.getClickedPos()));
        return InteractionResult.SUCCESS;
    }

    /** Turned by where you look and what you click, for a block that doesn't do it itself. */
    public static BlockState directed(BlockState state, Direction looking, Direction ahead, Direction clickedFace) {
        if (state.getBlock() instanceof AttachedStemBlock || state.getBlock() instanceof CocoaBlock) {
            // Towards the melon, pumpkin or trunk whose side you click.
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, clickedFace.getAxis().isHorizontal() ? clickedFace.getOpposite() : ahead);
        }
        // Away from the wall whose side you click, as a wall torch.
        if (ItemData.placingItem(state.getBlock()) instanceof StandingAndWallBlockItem && state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, clickedFace.getAxis().isHorizontal() ? clickedFace : ahead.getOpposite());
        }
        // Towards you, as a piston or a furnace.
        if (state.hasProperty(BlockStateProperties.FACING)) return state.setValue(BlockStateProperties.FACING, looking.getOpposite());
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)) return state.setValue(BlockStateProperties.HORIZONTAL_FACING, ahead.getOpposite());
        // Across your way, as a portal you would walk into.
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_AXIS)) return state.setValue(BlockStateProperties.HORIZONTAL_AXIS, ahead.getClockWise().getAxis());
        return state;
    }

    /** The command for this block alone: strict, so that a portal isn't checked for its frame. */
    public static String setBlockCommand(BlockState state, BlockPos pos) {
        return "setblock " + pos.getX() + " " + pos.getY() + " " + pos.getZ() + " " + BlockStateParser.serialize(state) + " strict";
    }
}
