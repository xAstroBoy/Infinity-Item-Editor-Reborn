package infinityitemeditor.gui.screen;

import infinityitemeditor.compat.McCompat;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.SignSwap;
import infinityitemeditor.core.StyledText;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.SignBox;
import infinityitemeditor.gui.widget.StyleTools;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.protocol.game.ServerboundSignUpdatePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PlainSignBlock;
import net.minecraft.world.level.block.SignBlock;
import net.minecraft.world.level.block.entity.HangingSignBlockEntity;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.entity.SignText;
import net.minecraft.world.level.block.entity.SignTextSlot;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/** The sign editor: a big sign to type on, with the text tools beside it. */
public class SignScreen extends ParentScreen {
    /** Paper servers cut each line after this many letters, codes included. The game itself allows 384. */
    private static final int MAX_LINE = 80;

    private final SignBlockEntity sign;
    private final SignTextSlot slot;
    private final boolean hanging, onWall;
    private final Identifier texture;
    /** Kept when the window is resized, so undo keeps working. */
    private final SignBox box;
    /** What was on the sign before. */
    private final SignText original;
    private final StyledText before;
    private int rightX, bottom;
    private float boardX, boardY, pixel;
    private @Nullable Component note;

    public SignScreen(SignBlockEntity sign, SignTextSlot slot, boolean filtered) {
        super(Component.translatable(sign instanceof HangingSignBlockEntity ? "hanging_sign.edit" : "sign.edit"), null);
        this.sign = sign;
        this.slot = slot;
        hanging = sign instanceof HangingSignBlockEntity;
        onWall = !hanging && PlainSignBlock.getAttachmentPoint(sign.getBlockState()) == PlainSignBlock.Attachment.WALL;
        texture = Identifier.withDefaultNamespace("textures/gui/" + (hanging ? "hanging_signs/" : "signs/")
                + SignBlock.getWoodType(sign.getBlockState().getBlock()).name() + ".png");
        original = sign.getText(slot);
        before = StyledText.ofLines(original.getMessages(filtered));
        box = new SignBox(before.copy(), sign.getTextLineHeight(), sign.getMaxTextLineWidth(),
                McCompat.signTextColor(original), this::changed);
    }

    @Override
    protected void init() {
        int rightW = Math.clamp(width / 3, 130, 220), leftW = width - rightW - 24, top = 20;
        rightX = width - rightW - 8;
        bottom = height - 28;

        // The game's own proportions: a texture pixel is 3.9 or 4.5 units, the text's middle is this far down.
        float unit = hanging ? 4.5F : 3.9F, middle = hanging ? 49 : 23.7F;
        int columns = hanging ? 16 : 24;
        float boardH = hanging ? 72 : 46.8F, room = bottom - 14 - top;
        // A standing sign's post goes on down to the buttons.
        float wanted = hanging || onWall ? boardH : boardH + 12;
        int gui = Math.max(1, minecraft.getWindow().getGuiScale());
        float scale = Math.max(1, (float) Math.floor(Math.min(Math.min(leftW / (columns * unit), room / wanted), 5) * gui)) / gui;
        pixel = unit * scale;
        float centerX = 8 + leftW / 2F;
        boardX = centerX - columns * pixel / 2;
        boardY = top + (room - wanted * scale) / 2;
        box.place((int) boardX, (int) boardY, Math.round(columns * pixel), Math.round(boardH * scale),
                centerX, boardY + middle * scale, scale * (hanging ? 1 : 0.9765628F));
        add(box);

        StyleTools.add(this, box, rightX, top, rightW);

        int half = (leftW - 2) / 2;
        add(StyledButton.of(8, height - 24, half, 20, Component.translatable("gui.style.rainbowmode"), () -> {
            RichTextBox.setRainbow(!RichTextBox.rainbow());
            rebuildWidgets();
        }).selected(RichTextBox.rainbow())).tooltip(Component.translatable("gui.style.rainbowmode.tooltip"));
        add(StyledButton.of(10 + half, height - 24, leftW - half - 2, 20, Component.translatable("gui.sign.item"), this::giveItem))
                .tooltip(Component.translatable("gui.sign.item.tooltip"));
        add(StyledButton.of(rightX, height - 24, rightW, 20, CommonComponents.GUI_DONE, this::onClose));
        setInitialFocus(box);
        updateNote();
    }

    @Override
    public void tick() {
        if (minecraft.player == null || sign.isRemoved() || sign.playerIsTooFarAwayToEdit(minecraft.player.getUUID())) onClose();
    }

    // ---------------------------------------------------------------- text

    private void changed() {
        // Shown on the sign in the world as well, until the server answers.
        sign.setText(typed(), slot);
        updateNote();
    }

    private SignText typed() {
        SignText.Mutable text = sign.getText(slot).asMutable();
        List<StyledText> lines = box.text().lines();
        for (int i = 0; i < SignBox.LINES; i++) text.setLine(i, lines.get(i).toComponent());
        return text.asImmutable();
    }

    /** Puts the text on the sign by placing it again, for text that can't be sent as codes. */
    private static boolean swap(SignBlockEntity sign, SignTextSlot slot, SignText text) {
        boolean front = slot == SignTextSlot.FRONT;
        return SignSwap.swap(sign, front ? text : sign.getText(SignTextSlot.FRONT), front ? sign.getText(SignTextSlot.BACK) : text);
    }

    private static boolean hasFont(StyledText line) {
        for (int i = 0; i < line.length(); i++) {
            if (line.styleAt(i).getFont() instanceof FontDescription.Resource r && !r.equals(FontDescription.DEFAULT)) return true;
        }
        return false;
    }

    private boolean hasFonts() {
        return box.text().lines().stream().anyMatch(SignScreen::hasFont);
    }

    private boolean tooLong() {
        return box.text().lines().stream().anyMatch(line -> MiniText.toCodes(line, Integer.MAX_VALUE).length() > MAX_LINE);
    }

    /** Says what will be lost, if the sign can't be placed again to keep it. */
    private void updateNote() {
        boolean fonts = hasFonts();
        note = !fonts && !tooLong() || SignSwap.possible(sign.getBlockPos()) ? null
                : Component.translatable(fonts ? "gui.sign.note.fonts" : "gui.sign.note.colors");
    }

    /** A line as the server gets it, which can only be plain text: colors are written as {@code &} codes. */
    private static String outgoing(StyledText line) {
        String codes = MiniText.toCodes(line, MAX_LINE);
        return codes != null ? codes : line.string();
    }

    private void giveItem() {
        if (!ItemActions.canEdit()) {
            showError(Component.translatable("gui.main.needcreative").getString());
            return;
        }
        changed();
        ItemStack stack = SignSwap.item(sign, sign.getText(SignTextSlot.FRONT), sign.getText(SignTextSlot.BACK));
        if (ItemActions.give(stack)) showOk(Component.translatable("gui.sign.item.given"));
        else showError(Component.translatable("gui.main.inventoryfull").getString());
    }

    @Override
    public void removed() {
        super.removed();
        // Reads tags that are still open.
        box.setFocused(false);
        List<String> lines = new ArrayList<>();
        for (StyledText line : box.text().lines()) lines.add(outgoing(line));
        if (minecraft.getConnection() == null) return;
        boolean codes = !lines.equals(box.text().lines().stream().map(StyledText::string).toList());
        boolean fonts = hasFonts();
        if ((codes || fonts) && box.text().equals(before)) {
            // Only looked at: sending it back as codes could lose its colors. Others can edit it once this player walks off.
            if (!sign.isRemoved()) sign.setText(original, slot);
            return;
        }
        SignText text = typed();
        if ((fonts || tooLong()) && swap(sign, slot, text)) return;
        // Sent without changes too, as the server keeps others from editing the sign until then.
        minecraft.getConnection().send(new ServerboundSignUpdatePacket(sign.getBlockPos(), lines, slot));
        if (codes) sent = new Sent(sign.getBlockPos(), slot, lines, text);
        sentTicks = 0;
    }

    // ---------------------------------------------------------------- the server's answer

    private record Sent(BlockPos pos, SignTextSlot slot, List<String> lines, SignText text) {
    }

    /** A sign sent with codes, until it's known if the server reads them. */
    private static @Nullable Sent sent;
    private static int sentTicks;

    /** Called every client tick. Places the sign again if the server put the codes on it as text, or tells about it. */
    public static void watch(Minecraft mc) {
        SignSwap.tick(mc);
        if (sent == null) return;
        if (mc.level == null || mc.player == null || ++sentTicks > 60) {
            sent = null;
            return;
        }
        if (!(mc.level.getBlockEntity(sent.pos()) instanceof SignBlockEntity placed)) return;
        List<Component> now = placed.getText(sent.slot()).getMessages(false);
        for (int i = 0; i < sent.lines().size(); i++) {
            String line = sent.lines().get(i);
            if (MiniText.parse(line).string().equals(line) || !now.get(i).getString().equals(line)) continue;
            if (!swap(placed, sent.slot(), sent.text())) mc.player.sendOverlayMessage(Component.translatable("gui.sign.nocodes"));
            sent = null;
            return;
        }
    }

    // ---------------------------------------------------------------- screen

    /** Back to the text after using a button or the color picker, so typing goes on. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (minecraft.gui.screen() == this && !(getFocused() instanceof EditBox)) setFocused(box);
        return handled;
    }

    @Override
    protected void extractContentBehind(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        g.enableScissor(0, 0, rightX - 4, bottom);
        g.pose().pushMatrix();
        g.pose().translate(boardX, boardY);
        g.pose().scale(pixel, pixel);
        if (hanging) g.blit(McCompat.GUI_TEXTURED, texture, 0, 0, 0, 0, 16, 16, 16, 16);
        else g.blit(McCompat.GUI_TEXTURED, texture, 0, 0, 0, 0, 24, onWall ? 12 : 26, 24, 26);
        g.pose().popMatrix();
        g.disableScissor();
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (note == null) return;
        int w = Math.min(font.width(note), rightX - 20), x = 8 + (rightX - 16 - w) / 2;
        g.fill(x - 3, bottom - 13, x + w + 3, bottom - 1, 0xC0000000);
        g.text(font, GuiUtil.ellipsize(font, note, w), x, bottom - 11, StyleManager.get().accentColor());
    }
}
