package infinityitemeditor.gui.screen;

import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ColorPicker;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledCycle;
import infinityitemeditor.util.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.component.DyedItemColor;

import java.util.List;
import java.util.Optional;

/** Color of dyed armor (any item can get one), potions and maps. */
public class ColorScreen extends ItemEditScreen {
    private enum Target {
        DYE("gui.color.target.dye"), POTION("gui.color.target.potion"),
        /**
         * The 1.16 display.MapColor. 26.3 has no map color component, so the mod's filled_map
         * item model tints the map's drawing with dyed_color; the color is kept off the tooltip,
         * as the map color never showed there.
         */
        MAP("gui.color.target.map");
        final String key;

        Target(String key) {
            this.key = key;
        }
    }

    private Target target;
    private int rgb;
    private ColorPicker picker;
    private NumberSlider red, green, blue;
    private EditBox hex;
    private boolean updating;

    public ColorScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.color"), parent, session);
        target = stack().has(DataComponents.POTION_CONTENTS) ? Target.POTION
                : stack().is(net.minecraft.world.item.Items.FILLED_MAP) ? Target.MAP : Target.DYE;
        rgb = current().orElse(target == Target.MAP ? MAP_DEFAULT : 0xA06540);
    }

    /** The 1.16 default map color (4603950). */
    private static final int MAP_DEFAULT = 0x46402E;

    private Optional<Integer> current() {
        return switch (target) {
            case DYE, MAP -> Optional.ofNullable(stack().get(DataComponents.DYED_COLOR)).map(DyedItemColor::rgb);
            case POTION -> Optional.ofNullable(stack().get(DataComponents.POTION_CONTENTS)).flatMap(PotionContents::customColor);
        };
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        add(new StyledCycle<>(50, 24, 160, 20, Component.translatable("gui.color.target"), List.of(Target.values()), target,
                t -> Component.translatable(t.key), t -> {
            target = t;
            rgb = current().orElse(rgb);
            rebuildWidgets();
        }));
        int pickerSize = Math.min(140, height - 120);
        picker = add(new ColorPicker(20, 60, pickerSize, pickerSize, rgb, c -> setColor(c, false)));
        int sx = 40 + pickerSize;
        int sw = Math.min(200, width - sx - 20);
        red = add(NumberSlider.ofInt(sx, 60, sw, 20, Component.literal("R"), 0, 255, rgb >> 16 & 0xFF, v -> sliderChanged()));
        green = add(NumberSlider.ofInt(sx, 84, sw, 20, Component.literal("G"), 0, 255, rgb >> 8 & 0xFF, v -> sliderChanged()));
        blue = add(NumberSlider.ofInt(sx, 108, sw, 20, Component.literal("B"), 0, 255, rgb & 0xFF, v -> sliderChanged()));
        hex = add(new EditBox(font, sx, 134, 80, 18, Component.literal("Hex")));
        hex.setMaxLength(10);
        hex.setValue(new Color(rgb).getHexString());
        hex.setResponder(v -> {
            if (updating) return;
            Integer parsed = parseColor(v);
            if (parsed != null) setColor(parsed, true);
        });
        int half = (sw - 4) / 2;
        add(StyledButton.of(sx, 160, half, 20, Component.translatable("gui.color.remove"), this::removeColor));
        add(StyledButton.of(sx + half + 4, 160, sw - half - 4, 20, Component.translatable("gui.color.default"), this::resetColor));
        addFooter();
    }

    /** #RRGGBB / RRGGBB hex, 0x hex, or a decimal number (as /give and the wiki write them). */
    static Integer parseColor(String text) {
        String s = text.trim();
        try {
            if (s.startsWith("#")) {
                s = s.substring(1);
                return s.matches("[0-9a-fA-F]{6}") ? Integer.parseInt(s, 16) : null;
            }
            if (s.startsWith("0x") || s.startsWith("0X")) {
                s = s.substring(2);
                return s.matches("[0-9a-fA-F]{1,8}") ? (int) (Long.parseLong(s, 16) & 0xFFFFFF) : null;
            }
            if (s.matches("[0-9a-fA-F]{6}") && !s.matches("[0-9]{6}")) return Integer.parseInt(s, 16);
            // Digits only: a decimal color such as 10511680 (hex needs # or 0x then).
            if (s.matches("-?[0-9]{1,10}")) return (int) (Long.parseLong(s) & 0xFFFFFF);
        } catch (NumberFormatException ignored) {
            // Not a color.
        }
        return null;
    }

    /** Back to the item's own color: its default component, or none. */
    private void resetColor() {
        switch (target) {
            case DYE -> setComponent(DataComponents.DYED_COLOR, stack().getPrototype().get(DataComponents.DYED_COLOR));
            case POTION, MAP -> removeColor();
        }
        rgb = current().orElse(DyedItemColor.LEATHER_COLOR) & 0xFFFFFF;
        rebuildWidgets();
    }

    private void sliderChanged() {
        if (updating) return;
        setColor((int) red.getNumber() << 16 | (int) green.getNumber() << 8 | (int) blue.getNumber(), true);
    }

    private void setColor(int color, boolean updatePicker) {
        rgb = color & 0xFFFFFF;
        updating = true;
        if (updatePicker && picker != null) picker.setColor(rgb);
        if (red != null) {
            red.setNumber(rgb >> 16 & 0xFF);
            green.setNumber(rgb >> 8 & 0xFF);
            blue.setNumber(rgb & 0xFF);
        }
        if (hex != null && !hex.isFocused()) hex.setValue(new Color(rgb).getHexString());
        updating = false;
        write();
    }

    private void write() {
        switch (target) {
            case DYE -> setComponent(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
            case MAP -> {
                net.minecraft.world.item.ItemStack copy = stack().copy();
                copy.set(DataComponents.DYED_COLOR, new DyedItemColor(rgb));
                copy.set(DataComponents.TOOLTIP_DISPLAY, copy.getOrDefault(DataComponents.TOOLTIP_DISPLAY,
                        net.minecraft.world.item.component.TooltipDisplay.DEFAULT).withHidden(DataComponents.DYED_COLOR, true));
                apply(infinityitemeditor.core.ItemData.validate(copy));
            }
            case POTION -> {
                PotionContents p = stack().getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
                setComponent(DataComponents.POTION_CONTENTS, new PotionContents(p.potion(), Optional.of(rgb), p.customEffects(), p.customName()));
            }
        }
    }

    private void removeColor() {
        switch (target) {
            case DYE -> setComponent(DataComponents.DYED_COLOR, null);
            case MAP -> {
                net.minecraft.world.item.ItemStack copy = stack().copy();
                copy.remove(DataComponents.DYED_COLOR);
                var display = copy.get(DataComponents.TOOLTIP_DISPLAY);
                if (display != null) {
                    display = display.withHidden(DataComponents.DYED_COLOR, false);
                    if (display.equals(net.minecraft.world.item.component.TooltipDisplay.DEFAULT)
                            || (!display.hideTooltip() && display.hiddenComponents().isEmpty())) {
                        copy.remove(DataComponents.TOOLTIP_DISPLAY);
                    } else {
                        copy.set(DataComponents.TOOLTIP_DISPLAY, display);
                    }
                }
                apply(infinityitemeditor.core.ItemData.validate(copy));
            }
            case POTION -> {
                PotionContents p = stack().get(DataComponents.POTION_CONTENTS);
                if (p != null) setComponent(DataComponents.POTION_CONTENTS, new PotionContents(p.potion(), Optional.empty(), p.customEffects(), p.customName()));
            }
        }
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        int sx = hex.getX() + 90;
        GuiUtil.checker(g, sx, 134, 40, 18, 4);
        g.fill(sx, 134, sx + 40, 152, 0xFF000000 | rgb);
        g.outline(sx - 1, 133, 42, 20, 0xFF000000);
        Color c = new Color(rgb);
        float[] hsb = c.getHSB();
        int ty = 186;
        int muted = StyleManager.get().mutedColor();
        g.text(font, Component.translatable("gui.color.hex", c.getHexString()), hex.getX(), ty, muted);
        g.text(font, Component.translatable("gui.color.dec", rgb), hex.getX(), ty + 10, muted);
        g.text(font, Component.translatable("gui.color.rgb", c.getRed(), c.getGreen(), c.getBlue()), hex.getX(), ty + 20, muted);
        g.text(font, Component.translatable("gui.color.hsb", Math.round(hsb[0] * 360), Math.round(hsb[1] * 100), Math.round(hsb[2] * 100)), hex.getX(), ty + 30, muted);
    }
}
