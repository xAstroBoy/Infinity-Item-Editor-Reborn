package infinityitemeditor.gui.widget;

import infinityitemeditor.core.ChatFont;
import infinityitemeditor.core.Gradient;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

/** Text that {@link StyleTools} works on: its selection, or what's typed next. */
public interface StyleTarget {
    /** If bold, italic and so on is on for all of it. */
    boolean isOn(ChatFormatting format);

    void toggle(ChatFormatting format);

    void color(TextColor color);

    /** A color from a picker, which sends many in a row while it's dragged. */
    default void pick(TextColor color) {
        color(color);
    }

    /** The color at the cursor, or null for the default one. */
    default @Nullable TextColor currentColor() {
        return null;
    }

    /** Without a selection, all of the text. */
    void gradient(Gradient gradient);

    /** Without a selection, all of the text. */
    void clear();

    /** One kind of formatting. */
    enum Part {COLORS, FORMATS, SHADOW, FONT}

    /** Takes one kind of formatting off and leaves the rest. Without a selection, all of the text. */
    void strip(Part part);

    /** If letters can be in another font. Chat can't. */
    default boolean hasFonts() {
        return false;
    }

    /** Null for the normal font. */
    default void font(@Nullable Identifier font) {
    }

    /** The font at the cursor, or null for the normal one. */
    default @Nullable Identifier currentFont() {
        return null;
    }

    /** Letters that look like another font, in the normal font. */
    default void letters(ChatFont font) {
    }

    /** The kind of letters at the cursor. */
    default ChatFont currentLetters() {
        return ChatFont.NORMAL;
    }

    /** If letters can have a shadow in a color of their own. Chat can't. */
    default boolean hasShadows() {
        return false;
    }

    default void shadow(int rgb) {
    }

    /** As {@link #pick}, for the shadow. */
    default void pickShadow(int rgb) {
        shadow(rgb);
    }

    /** Back to the game's own shadow, a darker shade of the text, or to no shadow at all. */
    default void resetShadow(boolean none) {
    }

    /** The shadow color at the cursor, or null for the game's own or none. */
    default @Nullable Integer currentShadow() {
        return null;
    }
}
