package infinityitemeditor.gui.screen;

import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ColorPicker;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import infinityitemeditor.util.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;

/**
 * The outline color of a glowing entity, set on the spawn egg (or any item with entity_data) as
 * {@code glow_color_override}. The game reads this key on display entities (block, item and text
 * displays); other mobs take their outline color from their scoreboard team.
 */
public class GlowColorScreen extends ItemEditScreen {
    static final String KEY = "glow_color_override";

    private int rgb;
    private ColorPicker picker;
    private EditBox hex;
    private boolean updating;

    public GlowColorScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.glowcolor"), parent, session);
        int current = glowColor(data());
        rgb = current >= 0 ? current : 0xFFFFFF;
    }

    /** The saved override as 0xRRGGBB, or -1 when there is none. */
    static int glowColor(CompoundTag entityData) {
        int value = entityData.getIntOr(KEY, -1);
        return value < 0 ? -1 : value & 0xFFFFFF;
    }

    private EntityType<?> type() {
        return ItemData.entityType(stack(), EntityTypes.PIG);
    }

    private CompoundTag data() {
        return ItemData.entityTag(stack());
    }

    private void write(CompoundTag tag) {
        apply(ItemData.withEntityData(stack(), type(), tag));
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        int pickerSize = Math.min(140, height - 120);
        picker = add(new ColorPicker(20, 60, pickerSize, pickerSize, rgb, c -> setColor(c, false)));
        int sx = 40 + pickerSize;
        int sw = Math.min(200, width - sx - 20);

        hex = add(new EditBox(font, sx, 60, 80, 18, Component.literal("Hex")));
        hex.setMaxLength(10);
        hex.setValue(new Color(rgb).getHexString());
        hex.setResponder(v -> {
            if (updating) return;
            Integer parsed = ColorScreen.parseColor(v);
            if (parsed != null) setColor(parsed, true);
        });

        add(new StyledToggle(sx, 86, sw, 20, Component.translatable("gui.glowcolor.glowing"),
                data().getBooleanOr("Glowing", false), v -> {
            CompoundTag t = data();
            if (v) t.putBoolean("Glowing", true);
            else t.remove("Glowing");
            write(t);
        })).tooltip(Component.translatable("gui.glowcolor.glowing.tooltip"));

        add(StyledButton.of(sx, 110, sw, 20, Component.translatable("gui.glowcolor.clear"), () -> {
            CompoundTag t = data();
            t.remove(KEY);
            write(t);
            showOk(Component.translatable("gui.glowcolor.cleared"));
        })).tooltip(Component.translatable("gui.glowcolor.clear.tooltip"));
        addFooter();
    }

    private void setColor(int color, boolean updatePicker) {
        rgb = color & 0xFFFFFF;
        updating = true;
        if (updatePicker && picker != null) picker.setColor(rgb);
        if (hex != null && !hex.isFocused()) hex.setValue(new Color(rgb).getHexString());
        updating = false;
        CompoundTag t = data();
        t.putInt(KEY, rgb);
        // The outline only shows on a glowing entity.
        t.putBoolean("Glowing", true);
        write(t);
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        int sx = hex.getX() + 90;
        GuiUtil.checker(g, sx, 60, 40, 18, 4);
        if (glowColor(data()) >= 0) g.fill(sx, 60, sx + 40, 78, 0xFF000000 | rgb);
        g.outline(sx - 1, 59, 42, 20, 0xFF000000);
        int muted = StyleManager.get().mutedColor();
        g.text(font, Component.translatable("gui.glowcolor.hint"), hex.getX(), 140, muted);
        g.text(font, Component.translatable("gui.glowcolor.hint2"), hex.getX(), 150, muted);
    }
}
