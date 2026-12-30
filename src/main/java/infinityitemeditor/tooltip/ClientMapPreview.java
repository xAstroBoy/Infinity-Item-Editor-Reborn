package infinityitemeditor.tooltip;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.state.MapRenderState;

/** Draws a {@link MapPreview}: the 128x128 map on a paper border. */
public record ClientMapPreview(MapPreview preview) implements ClientTooltipComponent {
    private static final int MAP = 128;
    private static final int BORDER = 4;

    @Override
    public int getHeight(Font font) {
        return MAP + BORDER * 2 + 2;
    }

    @Override
    public int getWidth(Font font) {
        return MAP + BORDER * 2;
    }

    @Override
    public void extractImage(Font font, int x, int y, int w, int h, GuiGraphicsExtractor g) {
        g.fill(x, y, x + MAP + BORDER * 2, y + MAP + BORDER * 2, 0xFFD6BE96);
        MapRenderState state = new MapRenderState();
        Minecraft.getInstance().getMapRenderer().extractRenderState(preview.id(), preview.data(), state);
        g.pose().pushMatrix();
        g.pose().translate(x + BORDER, y + BORDER);
        g.map(state);
        g.pose().popMatrix();
    }
}
