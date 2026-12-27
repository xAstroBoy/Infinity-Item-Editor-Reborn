package infinityitemeditor.gui.widget;

import infinityitemeditor.compat.CompatSlider;
import infinityitemeditor.core.Maths;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.style.Style;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.function.DoubleConsumer;
import java.util.function.DoubleFunction;

/** A slider over a number range. With decimals 0 it moves in whole steps. */
public class NumberSlider extends CompatSlider {
    private final Component label;
    private final double min;
    private double max;
    private final int decimals;
    private DoubleConsumer onChange;
    private DoubleFunction<String> formatter;

    public NumberSlider(int x, int y, int w, int h, Component label, double min, double max, double value, int decimals, DoubleConsumer onChange) {
        super(x, y, w, h, Component.empty(), max > min ? (Maths.clamp(value, min, max) - min) / (max - min) : 0);
        this.label = label;
        this.min = min;
        this.max = max;
        this.decimals = decimals;
        this.onChange = onChange;
        updateMessage();
    }

    public static NumberSlider ofInt(int x, int y, int w, int h, Component label, int min, int max, int value, java.util.function.IntConsumer onChange) {
        return new NumberSlider(x, y, w, h, label, min, max, value, 0, v -> onChange.accept((int) Math.round(v)));
    }

    public void setOnChange(DoubleConsumer onChange) {
        this.onChange = onChange;
    }

    public NumberSlider format(DoubleFunction<String> formatter) {
        this.formatter = formatter;
        updateMessage();
        return this;
    }

    public double getNumber() {
        double v = min + (max - min) * value;
        if (decimals == 0) return Math.round(v);
        double scale = Math.pow(10, decimals);
        return Math.round(v * scale) / scale;
    }

    /** Changes the top of the range and shows this number in it, without reporting a change. */
    public void setRange(double max, double number) {
        this.max = max;
        setNumber(number);
    }

    public void setNumber(double number) {
        if (max <= min) return;
        this.value = (Maths.clamp(number, min, max) - min) / (max - min);
        updateMessage();
    }

    @Override
    protected void updateMessage() {
        double n = getNumber();
        String text = formatter != null ? formatter.apply(n) : (decimals == 0 ? Long.toString((long) n) : String.format("%." + decimals + "f", n));
        setMessage(label == null ? Component.literal(text) : Component.empty().append(label).append(": " + text));
    }

    @Override
    protected void applyValue() {
        onChange.accept(getNumber());
    }

    /** One step of the slider: 1 for whole numbers, else the smallest decimal shown. */
    private double step() {
        return decimals == 0 ? 1 : Math.pow(10, -decimals);
    }

    private void setFromNumber(double number) {
        if (max <= min) return;
        setValue((Maths.clamp(number, min, max) - min) / (max - min));
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (!active) return super.keyPressed(event);
        // Up/Down step the value (Shift: ten steps), as the 1.16 number fields did.
        if (event.isUp() || event.isDown()) {
            double delta = step() * (event.hasShiftDown() ? 10 : 1) * (event.isUp() ? 1 : -1);
            setFromNumber(getNumber() + delta);
            return true;
        }
        if (event.isCopy()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(decimals == 0 ? Long.toString((long) getNumber()) : Double.toString(getNumber()));
            return true;
        }
        if (event.isPaste()) {
            String clip = Minecraft.getInstance().keyboardHandler.getClipboard();
            try {
                setFromNumber(Double.parseDouble(clip.trim()));
            } catch (NumberFormatException | NullPointerException ignored) {
                // Not a number: keep the value.
            }
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    protected void extractSlider(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        Style style = StyleManager.get();
        if (!style.slider(g, getX(), getY(), getWidth(), getHeight(), value, highlighted(), active)) {
            extractVanillaSlider(g, mouseX, mouseY, partialTick);
            return;
        }
        var font = GuiUtil.font();
        var text = GuiUtil.ellipsize(font, getMessage(), getWidth() - 6);
        g.text(font, text, getX() + (getWidth() - font.width(text)) / 2, getY() + (getHeight() - 8) / 2,
                style.buttonTextColor(highlighted(), active, false));
        handleCursor(g);
    }
}
