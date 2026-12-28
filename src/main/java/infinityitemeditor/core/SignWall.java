package infinityitemeditor.core;

import infinityitemeditor.tabs.SafetySigns;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundPlayerInputPacket;
import net.minecraft.world.Container;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.WallSignBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.CommandBlockEntity;
import net.minecraft.world.level.block.entity.LecternBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import net.minecraft.world.level.block.entity.SpawnerBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/**
 * Builds a wall of written signs from one item, by placing the blocks and signs one after the other as a player would.
 * That needs creative mode and no commands.
 */
public final class SignWall {
    private static final int COLUMNS = 5;
    /** Ticks before the next wall, so holding the button doesn't start another one. */
    private static final int PAUSE = 10;
    /** Ticks to wait for the server's answer to the last block, and how often to place again what it refused. */
    private static final int ANSWER = 12, ROUNDS = 6;
    /** The server allows a block more than the game's own reach. */
    private static final double REACH = 0.9;

    /**
     * One block to place.
     *
     * @param face the side of the wall a sign goes on, or null for a block of the wall itself
     */
    public record Step(BlockPos pos, ItemStack stack, @Nullable Direction face) {
    }

    /** What's left to place in this round. */
    private static final Deque<Step> STEPS = new ArrayDeque<>();
    /** The whole wall, to check it afterwards. */
    private static List<Step> wall = List.of();
    /** Where a wall is being built, or null if none is. */
    private static @Nullable Level level;
    /** The last spot that was cleared, so it's tried only once a round. */
    private static @Nullable BlockPos broken;
    private static int signs, pause, wait, round;
    /** The hotbar slot that is used, what was in it, and the slot that was selected. */
    private static int slot, before;
    private static ItemStack kept = ItemStack.EMPTY;
    private static ItemStack held = ItemStack.EMPTY;

    private SignWall() {
    }

    /** The right click on a block. Null leaves it to the game. */
    public static @Nullable InteractionResult click(LocalPlayer player, InteractionHand hand, BlockHitResult hit) {
        // The clicks of the builder itself come through here too, with a block or a sign in hand.
        List<ItemStack> wanted = SafetySigns.wall(player.getItemInHand(hand));
        if (wanted.isEmpty() || player.isSpectator()) return null;
        if (level != null || pause > 0) return InteractionResult.FAIL;
        ClientLevel world = Minecraft.getInstance().level;
        if (world == null) return null;
        if (!player.isCreative()) return refuse(player, "gui.main.needcreative");

        // A sign on a wall stands for the wall behind it, so another set of signs can take its place.
        BlockState clicked = world.getBlockState(hit.getBlockPos());
        Direction side = clicked.getBlock() instanceof WallSignBlock ? clicked.getValue(WallSignBlock.FACING) : hit.getDirection();
        if (side == Direction.DOWN) return refuse(player, "gui.signwall.ceiling");
        boolean onWall = side.getAxis().isHorizontal();
        Direction face = onWall ? side : player.getDirection().getOpposite();
        BlockPos at = clicked.getBlock() instanceof WallSignBlock ? hit.getBlockPos().relative(side.getOpposite())
                : onWall ? hit.getBlockPos() : new BlockPlaceContext(player, hand, player.getItemInHand(hand), hit).getClickedPos();
        if (onWall) {
            // Above the floor, rather than digging into it.
            int below = (rows(wanted.size()) - 1) / 2;
            for (int i = 0; i < below && world.getBlockState(at.below(below).relative(face)).isSolid()
                    && !(world.getBlockState(at.below(below).relative(face)).getBlock() instanceof SignBlock); i++) at = at.above();
        }
        List<Step> steps = plan(wanted, at, face, onWall, SafetySigns.framed(player.getItemInHand(hand)));
        for (Step step : steps) {
            if (ready(world, step)) continue;
            if (!player.isWithinBlockInteractionRange(step.pos(), REACH)) return refuse(player, "gui.signwall.far");
            if (!clearable(world, step.pos())) return refuse(player, "gui.signwall.noroom");
            if (step.face() == null && player.getBoundingBox().intersects(new AABB(step.pos()))) return refuse(player, "gui.signwall.close");
        }

        STEPS.addAll(steps);
        wall = steps;
        round = 0;
        wait = 0;
        level = world;
        broken = null;
        signs = wanted.size();
        before = player.getInventory().getSelectedSlot();
        int empty = player.getInventory().getFreeSlot();
        slot = empty >= 0 && empty < 9 ? empty : before;
        kept = player.getInventory().getItem(slot).copy();
        held = ItemStack.EMPTY;
        return InteractionResult.SUCCESS;
    }

    private static int rows(int signs) {
        return (signs + COLUMNS - 1) / COLUMNS;
    }

    /**
     * What to place, in order: the wall from the middle of its lowest row up, then the signs from the top left.
     *
     * @param at     the middle of the wall: its lowest block on the ground, or the clicked block of a wall that's there
     * @param face   the side the signs are on
     * @param onWall whether to use the wall that's there; only gaps in it are filled
     * @param framed whether a new wall gets a golden frame with lights around the signs
     */
    public static List<Step> plan(List<ItemStack> signs, BlockPos at, Direction face, boolean onWall, boolean framed) {
        int rows = rows(signs.size());
        // On the ground the lowest row stays empty, as nobody reads a sign at their feet.
        BlockPos lowest = onWall ? at.below((rows - 1) / 2) : at.above();
        Direction right = face.getOpposite().getClockWise();
        List<Step> steps = new ArrayList<>();
        boolean frame = framed && !onWall;
        ItemStack block = new ItemStack(framed ? Items.DEEPSLATE_TILES : Items.POLISHED_BLACKSTONE_BRICKS);
        ItemStack gold = new ItemStack(Items.GOLD_BLOCK), light = new ItemStack(Items.SEA_LANTERN);
        int edge = COLUMNS / 2 + (frame ? 1 : 0);
        for (int y = onWall ? 0 : -1; y < rows + (frame ? 1 : 0); y++) {
            boolean border = frame && (y == -1 || y == rows);
            // From the middle outwards, so each block has one to be placed against.
            for (int i = 0; i <= edge * 2; i++) {
                int side = i % 2 == 0 ? i / 2 : -(i + 1) / 2;
                boolean end = frame && Math.abs(side) == edge;
                steps.add(new Step(lowest.above(y).relative(right, side), border && (end || side == 0) ? light : border || end ? gold : block, null));
            }
        }
        for (int i = 0; i < signs.size(); i++) {
            BlockPos wall = lowest.above(rows - 1 - i / COLUMNS).relative(right, i % COLUMNS - COLUMNS / 2);
            steps.add(new Step(wall.relative(face), signs.get(i), face));
        }
        return steps;
    }

    /** Whether this step is done: for the wall any block that a sign can hang on, for a sign the same text on the same side. */
    private static boolean ready(Level level, Step step) {
        BlockState state = level.getBlockState(step.pos());
        if (step.face() == null) return state.isSolid() && !state.canBeReplaced() && !(state.getBlock() instanceof SignBlock);
        if (!(state.getBlock() instanceof WallSignBlock) || state.getValue(WallSignBlock.FACING) != step.face()) return false;
        SignText wanted = step.stack().get(DataComponents.SIGN_TEXT_FRONT);
        if (wanted == null || !(level.getBlockEntity(step.pos()) instanceof SignBlockEntity sign)) return false;
        return words(wanted).equals(words(sign.getText(SignTextSlot.FRONT)));
    }

    private static List<String> words(SignText text) {
        return text.getMessages(false).stream().map(Component::getString).toList();
    }

    /** Whether something has to be broken first. That includes snow: the game calls it replaceable, but not when it's thick. */
    private static boolean blocked(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !(state.getBlock() instanceof LiquidBlock);
    }

    /** Whether what's here may be broken. Chests and others that can hold something are left alone. */
    private static boolean clearable(Level level, BlockPos pos) {
        BlockEntity entity = level.getBlockEntity(pos);
        return !(entity instanceof Container || entity instanceof LecternBlockEntity || entity instanceof CommandBlockEntity
                || entity instanceof SpawnerBlockEntity);
    }

    private static InteractionResult refuse(LocalPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable(key));
        return InteractionResult.FAIL;
    }

    /** Called every client tick: places the next block, then checks the wall and places again what the server refused. */
    public static void tick(Minecraft mc) {
        if (pause > 0) pause--;
        if (level == null) return;
        LocalPlayer player = mc.player;
        if (player == null || mc.gameMode == null || mc.level != level) {
            STEPS.clear();
            level = null;
            return;
        }
        if (!player.isAlive() || !player.isCreative()) {
            finish(player, Component.translatable("gui.signwall.stopped"));
            return;
        }
        if (wait > 0) {
            wait--;
            return;
        }
        // What's already there costs no time.
        while (!STEPS.isEmpty() && ready(mc.level, STEPS.peek())) STEPS.poll();
        Step next = STEPS.peek();
        if (next == null) {
            // By now the server has answered, so blocks it refused are gone again.
            for (Step step : wall) if (!ready(mc.level, step)) STEPS.add(step);
            if (STEPS.isEmpty()) finish(player, Component.translatable("gui.signwall.done", signs));
            else if (++round > ROUNDS) finish(player, Component.translatable("gui.signwall.missing", STEPS.size(), wall.size()));
            broken = null;
            held = ItemStack.EMPTY;
            return;
        }
        if (blocked(mc.level, next.pos()) && !next.pos().equals(broken)) {
            // The block itself comes next tick.
            broken = next.pos();
            if (clearable(mc.level, broken) && player.isWithinBlockInteractionRange(broken, REACH)) {
                mc.gameMode.startDestroyBlock(broken, next.face() != null ? next.face() : Direction.UP);
            }
            return;
        }
        STEPS.poll();
        broken = null;
        place(mc, player, next);
        // Every sign is another item, and the server only takes so many of those per second.
        wait = STEPS.isEmpty() ? ANSWER : next.face() != null ? 1 : 0;
    }

    private static void finish(LocalPlayer player, Component message) {
        STEPS.clear();
        wall = List.of();
        ItemActions.setInventorySlot(slot, kept);
        player.getInventory().setSelectedSlot(before);
        level = null;
        pause = PAUSE;
        player.sendOverlayMessage(message);
    }

    private static boolean place(Minecraft mc, LocalPlayer player, Step step) {
        BlockHitResult hit = support(mc.level, step);
        if (hit == null || blocked(mc.level, step.pos()) || !player.isWithinBlockInteractionRange(hit.getBlockPos(), REACH)) return false;
        if (held != step.stack()) {
            if (!ItemActions.setInventorySlot(slot, step.stack())) return false;
            held = step.stack();
        }
        player.getInventory().setSelectedSlot(slot);

        // Sneaking, so a chest or door it's placed against isn't opened instead.
        Input keys = player.input.keyPresses;
        Input sneak = new Input(keys.forward(), keys.backward(), keys.left(), keys.right(), keys.jump(), true, keys.sprint());
        if (!keys.shift()) player.connection.send(new ServerboundPlayerInputPacket(sneak));
        player.input.keyPresses = sneak;
        try {
            return mc.gameMode.useItemOn(player, InteractionHand.MAIN_HAND, hit).consumesAction();
        } finally {
            player.input.keyPresses = keys;
            if (!keys.shift()) player.connection.send(new ServerboundPlayerInputPacket(keys));
        }
    }

    /** The click that puts the block there: on the wall for a sign, on any neighbor for the wall. */
    private static @Nullable BlockHitResult support(Level level, Step step) {
        if (step.face() != null) return on(step.pos().relative(step.face().getOpposite()), step.face());
        BlockHitResult weak = null;
        for (Direction side : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH, Direction.WEST, Direction.EAST, Direction.UP}) {
            BlockPos next = step.pos().relative(side);
            BlockState state = level.getBlockState(next);
            if (state.canBeReplaced()) continue;
            if (state.isSolid()) return on(next, side.getOpposite());
            if (weak == null) weak = on(next, side.getOpposite());
        }
        return weak;
    }

    private static BlockHitResult on(BlockPos pos, Direction face) {
        Vec3 at = Vec3.atCenterOf(pos).add(Vec3.atLowerCornerOf(face.getUnitVec3i()).scale(0.5));
        return new BlockHitResult(at, face, pos, false);
    }
}
