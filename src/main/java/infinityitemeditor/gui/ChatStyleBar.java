package infinityitemeditor.gui;

import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.ChatStyle;
import infinityitemeditor.core.GameFonts;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.core.StyledText;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.screen.ChatStyleScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.FormatPalette;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.jspecify.annotations.Nullable;

/** On the chat screen: color codes to click, and how the message will look above the text field. */
public final class ChatStyleBar {
    private static final int BUTTON_W = 18;
    /** The message the preview was made for, so it isn't read again every frame. */
    private static String shownFor = "";
    private static @Nullable Component shown;

    private ChatStyleBar() {
    }

    public static void register() {
        LoaderPlatform.onScreenInit((mc, screen, addWidget) -> {
            if (!(screen instanceof ChatScreen) || !Config.get().chatColorBar) return;
            ChatStyle.reload();
            shownFor = "";
            shown = null;
            McCompat.afterExtract(screen, ChatStyleBar::draw);
            LoaderPlatform.onScreenAllowMouse(screen, (s, event) -> !click(s, event.x(), event.y()));
        });
    }

    private static @Nullable EditBox field(Screen screen) {
        for (GuiEventListener child : screen.children()) if (child instanceof EditBox box) return box;
        return null;
    }

    private static int x(Screen s) {
        return s.width - 4 - FormatPalette.width();
    }

    private static int y(Screen s) {
        return s.height - 26;
    }

    private static int buttonX(Screen s) {
        return x(s) - BUTTON_W - 2;
    }

    /** The message as others will see it, or null if there's nothing to show. */
    private static @Nullable Component preview(String typed) {
        String message = typed.strip();
        for (String command : new String[]{"/nick ", "/nickname ", "/tag set -save ", "/tag set -s ", "/tag set "}) {
            if (message.startsWith(command)) return MiniText.parse(ChatStyle.outgoingCommand(message.substring(1)).substring(command.length() - 1)).toComponent();
        }
        if (message.startsWith("/") && ChatStyle.isOtherPlugin(message.substring(1))) {
            StyledText text = MiniText.parse(ChatStyle.outgoingCommand(message.substring(1)));
            return text.toComponent().getSiblings().isEmpty() && text.styleAt(0).isEmpty() ? null : text.toComponent();
        }
        if (message.isEmpty() || message.startsWith("/")) return null;
        String sent = ChatStyle.get().preview(message);
        StyledText text = MiniText.parse(sent);
        boolean asTyped = text.string().equals(message) && text.equals(StyledText.of(message, net.minecraft.network.chat.Style.EMPTY));
        if (GameFonts.chat() != null && !message.startsWith("\\\\")) return GameFonts.show(MiniText.parse(GameFonts.mark(sent)).toComponent());
        return asTyped ? null : text.toComponent();
    }

    private static void draw(Screen s, GuiGraphicsExtractor g, int mouseX, int mouseY) {
        EditBox field = field(s);
        if (field == null) return;
        var font = GuiUtil.font();
        int x = x(s), y = y(s), bx = buttonX(s);
        g.fill(bx - 1, y - 1, x + FormatPalette.width(), y + FormatPalette.height(), 0xA0000000);
        FormatPalette.draw(g, x, y, mouseX, mouseY, '&');
        boolean hovered = GuiUtil.inside(mouseX, mouseY, bx, y, BUTTON_W, FormatPalette.height());
        g.fill(bx, y, bx + BUTTON_W - 1, y + FormatPalette.height() - 1, hovered ? 0xFF505050 : 0xFF303030);
        g.text(font, "Aa", bx + 3, y + 1, StyleManager.get().accentColor(), false);
        if (hovered) g.setTooltipForNextFrame(font, Component.translatable("gui.chatstyle.open"), mouseX, mouseY);

        String typed = field.getValue();
        if (!typed.equals(shownFor)) {
            shownFor = typed;
            shown = preview(typed);
        }
        if (shown == null) return;
        int w = Math.min(font.width(shown), s.width - 16);
        g.fill(s.width - 8 - w, y - 13, s.width - 4, y - 2, 0xC0000000);
        g.text(font, GuiUtil.ellipsize(font, shown, w), s.width - 6 - w, y - 11, 0xFFFFFFFF);
    }

    private static boolean click(Screen s, double mouseX, double mouseY) {
        EditBox field = field(s);
        if (field == null) return false;
        if (GuiUtil.inside(mouseX, mouseY, buttonX(s), y(s), BUTTON_W, FormatPalette.height())) {
            net.minecraft.client.Minecraft.getInstance().gui.setScreen(new ChatStyleScreen(null, field.getValue()));
            return true;
        }
        ChatFormatting f = FormatPalette.codeAt(x(s), y(s), mouseX, mouseY);
        if (f == null) return false;
        CodeStyler styler = new CodeStyler(() -> field, () -> false);
        TextColor color = TextColor.fromLegacyFormat(f);
        if (color != null) styler.color(color);
        else if (f == ChatFormatting.RESET) field.insertText("&" + TextFormat.codeChar(f));
        else styler.toggle(f);
        return true;
    }
}
