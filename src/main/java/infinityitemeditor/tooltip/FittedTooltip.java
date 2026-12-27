package infinityitemeditor.tooltip;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;

import java.util.List;

/**
 * A tooltip too big for the screen, laid out in columns so all of it shows. Only when columns
 * don't fit either is it drawn smaller. It takes the place of the tooltip's lines, so the game
 * (or another mod) still places it and draws its frame.
 */
public final class FittedTooltip implements ClientTooltipComponent {
    private final List<ClientTooltipComponent> lines;
    private final TooltipColumns columns;

    private FittedTooltip(List<ClientTooltipComponent> lines, TooltipColumns columns) {
        this.lines = lines;
        this.columns = columns;
    }

    /** The same lines when they fit on the screen, else one component that shows them all. */
    public static List<ClientTooltipComponent> fit(Font font, List<ClientTooltipComponent> lines, int screenW, int screenH) {
        if (lines.isEmpty() || lines.getFirst() instanceof FittedTooltip) return lines;
        int[] widths = new int[lines.size()], heights = new int[lines.size()];
        for (int i = 0; i < widths.length; i++) {
            widths[i] = lines.get(i).getWidth(font);
            heights[i] = lines.get(i).getHeight(font);
        }
        TooltipColumns columns = TooltipColumns.compute(widths, heights, screenW - 12, screenH - 10);
        return columns == null ? lines : List.of(new FittedTooltip(List.copyOf(lines), columns));
    }

    @Override
    public int getHeight(Font font) {
        return (int) Math.ceil(columns.height * columns.scale);
    }

    @Override
    public int getWidth(Font font) {
        return (int) Math.ceil(columns.width * columns.scale);
    }

    @Override
    public void extractText(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        begin(graphics, x, y);
        for (int i = 0; i < lines.size(); i++) {
            if (columns.x[i] >= 0) lines.get(i).extractText(graphics, font, columns.x[i], columns.y[i]);
        }
        graphics.pose().popMatrix();
    }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor graphics) {
        begin(graphics, x, y);
        for (int i = 0; i < lines.size(); i++) {
            if (columns.x[i] >= 0) lines.get(i).extractImage(font, columns.x[i], columns.y[i], columns.columnWidth[i], columns.height, graphics);
        }
        graphics.pose().popMatrix();
    }

    private void begin(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(columns.scale, columns.scale);
    }
}
