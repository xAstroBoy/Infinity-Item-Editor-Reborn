package infinityitemeditor.gui;

import com.mojang.serialization.DataResult;
import infinityitemeditor.core.ItemActions;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.screen.ItemInspectorScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;

/** A screen that edits the item of an {@link EditSession}. */
public abstract class ItemEditScreen extends ParentScreen {
    protected final EditSession session;
    /** Where the item preview is drawn; set previewSize to 0 to hide it. */
    protected int previewX, previewY, previewScale = 2;
    protected boolean showPreview = true;

    protected ItemEditScreen(Component title, @Nullable Screen parent, EditSession session) {
        super(title, parent);
        this.session = session;
    }

    public EditSession session() {
        return session;
    }

    public ItemStack stack() {
        return session.stack;
    }

    public void setStack(ItemStack stack) {
        session.stack = stack;
        onStackChanged();
    }

    /** Called after the edited stack changed. Screens that show its data refresh here. */
    protected void onStackChanged() {
    }

    /** Sets (or with null, removes) a component, checking the whole item first. */
    public <T> boolean setComponent(DataComponentType<T> type, @Nullable T value) {
        ItemStack copy = stack().copy();
        try {
            if (value == null) {
                copy.remove(type);
            } else {
                copy.set(type, value);
                ItemData.fitNewLimit(copy, type);
            }
        } catch (RuntimeException e) {
            showError(e.getMessage());
            return false;
        }
        return apply(ItemData.validate(copy));
    }

    /** Takes the result of an edit: the new item, or an error message. */
    public boolean apply(DataResult<ItemStack> result) {
        if (result.result().isPresent()) {
            setStack(result.result().get());
            return true;
        }
        showError(result.error().map(e -> e.message()).orElse("Invalid item"));
        return false;
    }

    /** Back, Reset, Save and Drop along the bottom edge. */
    protected void addFooter() {
        int w = 60;
        int total = w * 5 + 16;
        int x = width / 2 - total / 2;
        int y = height - 24;
        add(StyledButton.of(x, y, w, 20, Component.translatable("gui.main.back"), this::onClose));
        // Reset undoes this editing session; Shift+Reset strips the item bare (same item, count 1,
        // no components of its own), as the 1.16 Reset did.
        add(new StyledButton(x + (w + 4), y, w, 20, Component.translatable("gui.main.reset"), input -> {
            if (input.hasShiftDown()) {
                session.stack = new ItemStack(stack().getItem());
            } else {
                session.reset();
            }
            onStackChanged();
            rebuildWidgets();
        })).tooltip(Component.translatable("gui.main.reset.tooltip"));
        // Outside creative and singleplayer the game would refuse the item: the buttons are off,
        // as in 1.16. A nested session saves into its parent item, which always works.
        boolean canPlace = ItemActions.canEdit();
        StyledButton save = add(StyledButton.of(x + (w + 4) * 2, y, w, 20, Component.translatable("gui.main.save"), () -> {
            session.save();
            showOk(Component.translatable("gui.main.saved"));
        })).active(session.isNested() || canPlace);
        if (!save.active) save.tooltip(Component.translatable("gui.main.needcreative"));
        StyledButton drop = add(new StyledButton(x + (w + 4) * 3, y, w, 20, Component.translatable("gui.main.drop"), input -> {
            if (input.hasShiftDown()) {
                ItemActions.copyGiveCommand(stack());
                showOk(Component.translatable("gui.main.copied"));
            } else if (ItemActions.drop(stack())) {
                showOk(Component.translatable("gui.main.dropped"));
            }
        }));
        drop.tooltip(Component.translatable("gui.main.copyclipboard"));
        drop.active(canPlace);
        if (!canPlace) drop.tooltip(Component.translatable("gui.main.needcreative"));
        // Into the Saved Items creative tab (Item Collections); again takes it out.
        add(StyledButton.of(x + (w + 4) * 4, y, w, 20, Component.translatable("gui.main.collect"), () -> {
            boolean removed = infinityitemeditor.collection.SavedItems.contains(stack());
            infinityitemeditor.tabs.ModTabs.toggleSaved(stack());
            showOk(Component.translatable(removed ? "gui.main.uncollected" : "gui.main.savedcollection"));
        })).tooltip(Component.translatable("gui.main.collect.tooltip"));
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        if (showPreview && !stack().isEmpty()) {
            int size = 16 * previewScale;
            boolean hovered = GuiUtil.inside(mouseX, mouseY, previewX, previewY, size, size);
            StyleManager.get().slot(g, previewX - 2, previewY - 2, size + 4, hovered);
            if (hovered && !ItemData.looksLikeHead(stack())) {
                // Spins while hovered, as the 1.16 preview did (a turn about the vertical axis,
                // drawn as a horizontal squash since the GUI is flat).
                float turn = (float) Math.cos(net.minecraft.util.Util.getMillis() / 400.0);
                g.pose().pushMatrix();
                g.pose().translate(previewX + size / 2f, previewY);
                g.pose().scale(previewScale * (Math.abs(turn) < 0.05f ? 0.05f : turn), previewScale);
                g.item(stack(), -8, 0);
                g.pose().popMatrix();
            } else {
                GuiUtil.bigItem(g, stack(), previewX, previewY, previewScale);
            }
            if (stack().getCount() > 1) {
                g.text(font, Integer.toString(stack().getCount()), previewX + size - font.width(Integer.toString(stack().getCount())), previewY + size - 8, 0xFFFFFFFF, true);
            }
            if (hovered) {
                g.setTooltipForNextFrame(font, stack(), mouseX, mouseY);
            }
            drawSafetyBadge(g, mouseX, mouseY, previewX + size - 4, previewY - 6);
        }
        if (showDummy && infinityitemeditor.config.Config.get().dummyPreview) {
            dummy.draw(g, font, width, height, stack(), mouseX, mouseY);
        }
    }

    /** The 3D dummy panel; screens with their own 3D view turn it off. */
    protected boolean showDummy = true;
    private final DummyPreview dummy = new DummyPreview();

    private boolean dummyActive() {
        return showDummy && infinityitemeditor.config.Config.get().dummyPreview;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dummyActive() && dummy.mouseDragged(event.x(), event.y(), dx, dy, width, height)) return true;
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dummyActive() && dummy.mouseReleased()) return true;
        return super.mouseReleased(event);
    }

    // ---------------------------------------------------------------- server safety

    private @Nullable ItemStack safetyFor;
    private java.util.List<Component> safetyProblems = java.util.List.of();
    private java.util.List<Component> safetyNotes = java.util.List.of();

    private void refreshSafety() {
        ItemStack now = stack();
        if (safetyFor != null && ItemStack.matches(safetyFor, now)) return;
        safetyFor = now.copy();
        safetyProblems = infinityitemeditor.core.ServerSafety.problems(now);
        safetyNotes = infinityitemeditor.core.ServerSafety.notes(now);
    }

    /**
     * A red "!" when servers with anti-crash item checks (TotalFreedom) would delete the item,
     * a yellow one when they would only strip part of it; hovering lists the reasons.
     */
    protected void drawSafetyBadge(GuiGraphicsExtractor g, int mouseX, int mouseY, int x, int y) {
        refreshSafety();
        badgeShown = false;
        if (safetyProblems.isEmpty() && safetyNotes.isEmpty()) return;
        boolean bad = !safetyProblems.isEmpty();
        int w = 10, h = 10;
        badgeShown = true;
        badgeX = x;
        badgeY = y;
        boolean hover = GuiUtil.inside(mouseX, mouseY, x, y, w, h);
        g.fill(x, y, x + w, y + h, hover ? 0xFFFFFFFF : bad ? 0xFFB02020 : 0xFFB09020);
        g.fill(x + 1, y + 1, x + w - 1, y + h - 1, bad ? 0xFFE03030 : 0xFFE0C030);
        g.text(font, "!", x + 4, y + 1, 0xFFFFFFFF, true);
        if (hover) {
            java.util.List<net.minecraft.util.FormattedCharSequence> lines = new java.util.ArrayList<>();
            if (bad) {
                lines.add(Component.translatable("gui.serversafe.header", safetyProblems.size())
                        .withStyle(net.minecraft.ChatFormatting.RED).getVisualOrderText());
                addGrouped(lines, safetyProblems, net.minecraft.ChatFormatting.GRAY);
            }
            if (!safetyNotes.isEmpty()) {
                lines.add(Component.translatable("gui.serversafe.header.notes").withStyle(net.minecraft.ChatFormatting.YELLOW).getVisualOrderText());
                addGrouped(lines, safetyNotes, net.minecraft.ChatFormatting.YELLOW);
            }
            lines.add(Component.translatable("gui.serversafe.clicktofix").withStyle(net.minecraft.ChatFormatting.GREEN).getVisualOrderText());
            g.setTooltipForNextFrame(font, lines, mouseX, mouseY);
        }
    }

    private boolean badgeShown;
    private int badgeX, badgeY;

    /** The same reason found on several items is listed once, with how many times. */
    private void addGrouped(java.util.List<net.minecraft.util.FormattedCharSequence> lines, java.util.List<Component> reasons, net.minecraft.ChatFormatting color) {
        java.util.Map<String, Component> first = new java.util.LinkedHashMap<>();
        java.util.Map<String, Integer> counts = new java.util.HashMap<>();
        for (Component c : reasons) {
            String key = c.getString();
            first.putIfAbsent(key, c);
            counts.merge(key, 1, Integer::sum);
        }
        for (var e : first.entrySet()) {
            int n = counts.get(e.getKey());
            net.minecraft.network.chat.MutableComponent line = Component.literal("• ").append(e.getValue());
            if (n > 1) line.append(Component.literal("  ×" + n).withStyle(net.minecraft.ChatFormatting.WHITE));
            lines.addAll(font.split(line.withStyle(color), 280));
        }
    }

    /** Fixes everything the badge lists that can be brought into the safe range. */
    protected void makeSafe() {
        ItemStack before = stack();
        ItemStack fixed = infinityitemeditor.core.ServerSafety.makeSafe(before);
        if (ItemStack.matches(before, fixed)) {
            showError(Component.translatable("gui.serversafe.nothingfixed").getString());
            return;
        }
        int was = safetyProblems.size() + safetyNotes.size();
        if (!apply(ItemData.validate(fixed))) return;
        refreshSafety();
        int left = safetyProblems.size() + safetyNotes.size();
        rebuildWidgets();
        if (left == 0) showOk(Component.translatable("gui.serversafe.fixed", was));
        else showError(Component.translatable("gui.serversafe.fixedsome", was - left, left).getString());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (popupClicked(event)) return true;
        if (dummyActive() && dummy.mouseClicked(event.x(), event.y(), width, height)) return true;
        if (badgeShown && GuiUtil.inside(event.x(), event.y(), badgeX, badgeY, 10, 10)) {
            makeSafe();
            return true;
        }
        if (showPreview && !stack().isEmpty()) {
            int size = 16 * previewScale;
            if (GuiUtil.inside(event.x(), event.y(), previewX, previewY, size, size) && !(this instanceof ItemInspectorScreen)) {
                open(new ItemInspectorScreen(this, session));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    /** The item's tooltip as the player sees it (with F3+H advanced lines when advanced). */
    protected java.util.List<net.minecraft.util.FormattedCharSequence> tooltipLines(int width, boolean advanced) {
        java.util.List<net.minecraft.util.FormattedCharSequence> out = new java.util.ArrayList<>();
        try {
            var flag = advanced ? net.minecraft.world.item.TooltipFlag.ADVANCED : net.minecraft.world.item.TooltipFlag.NORMAL;
            for (Component line : stack().getTooltipLines(net.minecraft.world.item.Item.TooltipContext.of(minecraft.level), minecraft.player, flag)) {
                out.addAll(font.split(line, width));
            }
        } catch (RuntimeException e) {
            out.add(Component.literal("Tooltip failed: " + e.getMessage()).withStyle(net.minecraft.ChatFormatting.RED).getVisualOrderText());
        }
        return out;
    }

    /** A panel with the live tooltip, cut to the height; a hidden tooltip shows a note. */
    protected void drawTooltipPane(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        StyleManager.get().panel(g, x, y, w, h);
        if (stack().getOrDefault(net.minecraft.core.component.DataComponents.TOOLTIP_DISPLAY,
                net.minecraft.world.item.component.TooltipDisplay.DEFAULT).hideTooltip()) {
            g.text(font, Component.translatable("gui.tooltippane.hidden"), x + 4, y + 4, StyleManager.get().mutedColor());
            return;
        }
        int ly = y + 4;
        for (var line : tooltipLines(w - 8, false)) {
            if (ly + 9 > y + h - 2) {
                g.text(font, "...", x + 4, ly - 1, StyleManager.get().mutedColor());
                break;
            }
            g.text(font, line, x + 4, ly, 0xFFFFFFFF);
            ly += 10;
        }
    }

    /** The current SNBT of a component, or "" when the item does not have it. */
    protected String componentSnbt(DataComponentType<?> type) {
        return ItemData.componentSnbt(stack(), type).orElse("");
    }
}
