package infinityitemeditor.core;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.network.protocol.game.ServerboundSetCarriedItemPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CeilingHangingSignBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.StandingSignBlock;
import net.minecraft.world.level.block.WallHangingSignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

/**
 * Puts text on a placed sign that an edit can't carry, such as fonts: an edit is only plain text. In creative mode the
 * sign is broken and placed again from an item that has the text, turned the same way.
 */
public final class SignSwap {
    /** Ticks the server gets to answer. */
    private static final int WAIT = 60;

    private record Support(BlockPos pos, Direction face) {
    }

    /** A sign that was placed again, until the server's answer is in. */
    private record Placed(BlockPos pos, ItemStack stack, SignText front, SignText back) {
    }

    private static @Nullable Placed placed;
    private static int ticks;
    /** Only the first time: after that it's the player who clicks the sign. */
    private static boolean opened;

    private SignSwap() {
    }

    /** The sign as an item, with this text on it. */
    public static ItemStack item(SignBlockEntity sign, SignText front, SignText back) {
        ItemStack stack = new ItemStack(sign.getBlockState().getBlock());
        if (stack.isEmpty()) return stack;
        stack.set(DataComponents.SIGN_TEXT_FRONT, front);
        stack.set(DataComponents.SIGN_TEXT_BACK, back);
        return stack;
    }

    public static boolean possible(BlockPos pos) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null || mc.gameMode == null || !player.isAlive() || !player.isCreative()) return false;
        // A free slot, so the sign can always be given back.
        if (player.getInventory().getFreeSlot() < 0 || !player.isWithinBlockInteractionRange(pos, 0)) return false;
        Support support = support(mc.level, pos);
        return support != null && player.isWithinBlockInteractionRange(support.pos(), 0);
    }

    /** What the sign is attached to. Null if it can't be placed again, or if breaking it would break something else. */
    private static @Nullable Support support(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!(state.getBlock() instanceof SignBlock) || !state.canSurvive(level, pos) || holdsSomething(level, pos)) return null;
        Support support = null;
        if (state.getBlock() instanceof StandingSignBlock) support = new Support(pos.below(), Direction.UP);
        else if (state.getBlock() instanceof CeilingHangingSignBlock) support = new Support(pos.above(), Direction.DOWN);
        else if (state.getBlock() instanceof WallSignBlock) {
            Direction facing = state.getValue(WallSignBlock.FACING);
            support = new Support(pos.relative(facing.getOpposite()), facing);
        } else if (state.getBlock() instanceof WallHangingSignBlock hanging) {
            Direction side = state.getValue(WallHangingSignBlock.FACING).getClockWise();
            if (!hanging.canAttachTo(level, state, pos.relative(side), side.getOpposite())) side = side.getOpposite();
            if (hanging.canAttachTo(level, state, pos.relative(side), side.getOpposite())) support = new Support(pos.relative(side), side.getOpposite());
        }
        return support == null || level.getBlockState(support.pos()).canBeReplaced() ? null : support;
    }

    /** Other blocks can be attached to a sign, and would fall off. */
    private static boolean holdsSomething(Level level, BlockPos pos) {
        boolean hanging = level.getBlockState(pos).getBlock() instanceof CeilingHangingSignBlock;
        BlockState above = level.getBlockState(pos.above());
        if (!hanging && !above.isAir() && !above.isCollisionShapeFullBlock(level, pos.above())) return true;
        if (level.getBlockState(pos.below()).getBlock() instanceof CeilingHangingSignBlock) return true;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState next = level.getBlockState(pos.relative(side));
            if (next.getBlock() instanceof WallHangingSignBlock) return true;
            if (next.getBlock() instanceof WallSignBlock && next.getValue(WallSignBlock.FACING) == side) return true;
        }
        return false;
    }

    /** Breaks the sign and places it again with this text. False if that can't be done, and then nothing changed. */
    public static boolean swap(SignBlockEntity sign, SignText front, SignText back) {
        BlockPos pos = sign.getBlockPos();
        Minecraft mc = Minecraft.getInstance();
        if (!possible(pos) || mc.level.getBlockEntity(pos) != sign) return false;
        ItemStack stack = item(sign, front, back);
        Support support = support(mc.level, pos);
        if (stack.isEmpty() || support == null) return false;

        LocalPlayer player = mc.player;
        ItemStack turned = stack.copy();
        turned.set(DataComponents.BLOCK_STATE, direction(sign.getBlockState()));

        // Held for a moment, in an empty hotbar slot if there is one.
        int before = player.getInventory().getSelectedSlot(), free = player.getInventory().getFreeSlot();
        int slot = free < 9 ? free : before;
        ItemStack held = player.getInventory().getItem(slot).copy();
        if (!ItemActions.setInventorySlot(slot, turned)) return false;
        player.getInventory().setSelectedSlot(slot);
        player.connection.send(new ServerboundSetCarriedItemPacket(slot));

        // Sneaking, so a chest or door behind the sign isn't opened instead.
        Input keys = player.input.keyPresses;
        Input sneak = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), true, keys.sprint());
        if (!keys.shift()) player.connection.send(new ServerboundPlayerInputPacket(sneak));
        player.input.keyPresses = sneak;
        try {
            mc.gameMode.startDestroyBlock(pos, support.face());
            Vec3 at = Vec3.atCenterOf(support.pos()).add(Vec3.atLowerCornerOf(support.face().getUnitVec3i()).scale(0.5));
            mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, new BlockHitResult(at, support.face(), support.pos(), false));
        } finally {
            player.input.keyPresses = keys;
            if (!keys.shift()) player.connection.send(new ServerboundPlayerInputPacket(keys));
            ItemActions.setInventorySlot(slot, held);
            player.getInventory().setSelectedSlot(before);
        }
        placed = new Placed(pos.immutable(), stack, front, back);
        ticks = 0;
        opened = false;
        return true;
    }

    private static BlockItemStateProperties direction(BlockState state) {
        BlockItemStateProperties out = BlockItemStateProperties.EMPTY;
        for (Property<?> property : new Property<?>[]{BlockStateProperties.ROTATION_16, BlockStateProperties.HORIZONTAL_FACING, BlockStateProperties.ATTACHED}) {
            if (state.hasProperty(property)) out = out.with(property, state);
        }
        return out;
    }

    /** The server opens the editor for a sign that was just placed. True if this sign was placed by a swap. */
    public static boolean ignoreOpen(BlockPos pos) {
        if (placed == null || opened || !placed.pos().equals(pos)) return false;
        opened = true;
        return true;
    }

    /** Called every client tick. Gives the sign as an item if the server didn't put it back. */
    public static void tick(Minecraft mc) {
        if (placed == null) return;
        if (mc.level == null || mc.player == null) {
            placed = null;
            return;
        }
        if (++ticks < WAIT) return;
        Placed was = placed;
        placed = null;
        if (mc.level.getBlockEntity(was.pos()) instanceof SignBlockEntity sign && same(sign.getText(SignTextSlot.FRONT), was.front())
                && same(sign.getText(SignTextSlot.BACK), was.back())) return;
        if (ItemActions.give(was.stack())) mc.player.sendOverlayMessage(Component.translatable("gui.sign.notplaced"));
    }

    /** Whether the letters, colors and fonts are the same. */
    private static boolean same(SignText a, SignText b) {
        for (int line = 0; line < SignText.LINES; line++) {
            StyledText x = StyledText.of(a.getMessages(false).get(line)), y = StyledText.of(b.getMessages(false).get(line));
            if (!x.string().equals(y.string())) return false;
            for (int i = 0; i < x.length(); i++) {
                if (!Objects.equals(x.styleAt(i).getColor(), y.styleAt(i).getColor()) || !x.styleAt(i).getFont().equals(y.styleAt(i).getFont())) return false;
            }
        }
        return true;
    }
}
