package infinityitemeditor.gui.screen;

import infinityitemeditor.compat.McCompat;
import infinityitemeditor.compat.VersionData;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ScrollList;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * Hides parts of the tooltip (the old HideFlags). The modern tooltip_display component can hide
 * the whole tooltip, or the lines of any single component.
 */
public class TooltipFlagsScreen extends ItemEditScreen {
    /** Lower where there is a row more, for the line wrapping. */
    private static final int LIST_TOP = VersionData.SPLIT_LINES ? 120 : 100;
    private ScrollList<DataComponentType<?>> list;
    private boolean onlyOnItem = true;
    private int paneW;

    public TooltipFlagsScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.itemflag"), parent, session);
    }

    /** The lines "Name & lore only" keeps. */
    private static boolean keepsLine(DataComponentType<?> type) {
        return type == DataComponents.CUSTOM_NAME || type == DataComponents.ITEM_NAME || type == DataComponents.LORE
                || type == DataComponents.TOOLTIP_DISPLAY;
    }

    /** The components "Name & lore only" hides: everything the item has but its name and lore, plus durability. */
    private static List<DataComponentType<?>> nameLoreHidden(net.minecraft.world.item.ItemStack stack) {
        List<DataComponentType<?>> out = new ArrayList<>();
        for (DataComponentType<?> type : ItemData.persistentComponentTypes()) {
            if (keepsLine(type)) continue;
            if (stack.has(type) || type == DataComponents.DAMAGE) out.add(type);
        }
        return out;
    }

    /** True when every line but the name and lore is hidden (and the tooltip itself is not). */
    public static boolean isNameLoreOnly(net.minecraft.world.item.ItemStack stack) {
        TooltipDisplay d = stack.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        if (d.hideTooltip()) return false;
        for (DataComponentType<?> type : nameLoreHidden(stack)) if (d.shows(type)) return false;
        return true;
    }

    /** The item with only its name and lore in the tooltip (on), or with those lines shown again (off). */
    public static net.minecraft.world.item.ItemStack withNameLoreOnly(net.minecraft.world.item.ItemStack stack, boolean on) {
        net.minecraft.world.item.ItemStack copy = stack.copy();
        TooltipDisplay d = copy.getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
        d = McCompat.tooltipDisplay(d, false, d.hiddenComponents());
        for (DataComponentType<?> type : on ? nameLoreHidden(copy) : List.copyOf(d.hiddenComponents())) d = d.withHidden(type, on);
        if (McCompat.isDefault(d)) copy.remove(DataComponents.TOOLTIP_DISPLAY);
        else copy.set(DataComponents.TOOLTIP_DISPLAY, McCompat.tooltipDisplay(d, false, new LinkedHashSet<>(d.hiddenComponents())));
        return copy;
    }

    private TooltipDisplay display() {
        return stack().getOrDefault(DataComponents.TOOLTIP_DISPLAY, TooltipDisplay.DEFAULT);
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        int w = (width - 30) / 3;
        add(new StyledToggle(50, 24, w, 20, Component.translatable("gui.itemflag.hideall"), display().hideTooltip(), v -> {
            TooltipDisplay d = display();
            set(McCompat.tooltipDisplay(d, v, d.hiddenComponents()));
        }));
        add(new StyledToggle(54 + w, 24, w, 20, Component.translatable("gui.itemflag.onlyonitem"), onlyOnItem, v -> {
            onlyOnItem = v;
            refresh();
        }));
        add(StyledButton.of(58 + 2 * w, 24, width - 68 - 2 * w, 20, Component.translatable("flag.switchall"), () -> {
            TooltipDisplay d = display();
            boolean anyShown = list.entries().stream().anyMatch(d::shows);
            TooltipDisplay result = d;
            for (DataComponentType<?> type : list.entries()) result = result.withHidden(type, anyShown);
            set(result);
            rebuildWidgets();
        }));
        // One click for the lines people hide most, as the old HideFlags checkboxes.
        DataComponentType<?>[] quick = {DataComponents.ENCHANTMENTS, DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.UNBREAKABLE,
                DataComponents.STORED_ENCHANTMENTS, DataComponents.DYED_COLOR, DataComponents.TRIM};
        String[] quickKeys = {"enchantments", "attributes", "unbreakable", "storedenchants", "dyed", "trim"};
        int qw = (width - 60 - 8) / 3;
        for (int i = 0; i < quick.length; i++) {
            DataComponentType<?> type = quick[i];
            add(new StyledToggle(50 + (i % 3) * (qw + 4), 48 + (i / 3) * 20, qw, 18,
                    Component.translatable("gui.itemflag.quick." + quickKeys[i]), !display().shows(type),
                    v -> set(display().withHidden(type, v))));
        }
        if (VersionData.SPLIT_LINES) {
            add(new StyledToggle(50, 88, width - 60, 18, Component.translatable("gui.itemflag.splitlines"), McCompat.splitsLines(display()),
                    v -> set(McCompat.withSplitLines(display(), v))));
        }
        int listTop = LIST_TOP;
        paneW = Math.min(180, (width - 30) / 3);
        list = add(new ScrollList<>(10, listTop, width - 30 - paneW, height - listTop - 42, 12, (g, type, i, x, y, rw, h, hovered, mx, my) -> {
            if (hovered) g.fill(x, y, x + rw, y + h, 0x40FFFFFF);
            boolean shown = display().shows(type);
            Component state = shown ? Component.translatable("gui.itemflag.shown").withStyle(ChatFormatting.GREEN)
                    : Component.translatable("gui.itemflag.hidden").withStyle(ChatFormatting.RED);
            g.text(font, state, x + 4, y + 2, 0xFFFFFFFF);
            g.text(font, ItemData.componentId(type).toString(), x + 60, y + 2, stack().has(type) ? 0xFFFFFFFF : 0xFF808080);
        }, (type, i, event, lx) -> {
            set(display().withHidden(type, display().shows(type)));
            rebuildWidgets();
        }));
        refresh();
        addFooter();
    }

    private void refresh() {
        List<DataComponentType<?>> entries = new ArrayList<>();
        TooltipDisplay d = display();
        for (DataComponentType<?> type : ItemData.persistentComponentTypes()) {
            if (type == DataComponents.TOOLTIP_DISPLAY) continue;
            if (!onlyOnItem || stack().has(type) || !d.shows(type)) entries.add(type);
        }
        list.setEntries(entries);
    }

    private void set(TooltipDisplay display) {
        if (McCompat.isDefault(display)) {
            setComponent(DataComponents.TOOLTIP_DISPLAY, null);
        } else {
            setComponent(DataComponents.TOOLTIP_DISPLAY, McCompat.tooltipDisplay(display, display.hideTooltip(), new LinkedHashSet<>(display.hiddenComponents())));
        }
        refresh();
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        g.text(font, Component.translatable("gui.itemflag.help"), 10, LIST_TOP - 10, StyleManager.get().mutedColor());
        g.text(font, Component.translatable("gui.itemflag.advanced"), 10, height - 28 - 10, 0xFF808080);
        // The tooltip as it looks now, beside the list, as in the 1.16 flag screen.
        drawTooltipPane(g, width - 10 - paneW, LIST_TOP, paneW, height - LIST_TOP - 30);
    }
}
