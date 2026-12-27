package infinityitemeditor.gui.screen;

import infinityitemeditor.config.Config;
import infinityitemeditor.core.ChatStyle;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.gui.CodeStyler;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyleTools;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.jspecify.annotations.Nullable;

/** The look of your chat messages, nickname and tag, with a preview that follows the server's rules. */
public class ChatStyleScreen extends ParentScreen {
    private enum Part {
        MESSAGE, NICK, TAG;

        String key() {
            return "gui.chatstyle." + name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static Part part = Part.MESSAGE;
    /** What was typed in chat, given back on closing. Null if this wasn't opened from chat. */
    private final @Nullable String draft;
    private final ChatStyle style;
    private String sample;
    private EditBox field;
    private int left, previewY, noteY;

    public ChatStyleScreen(@Nullable Screen parent, @Nullable String draft) {
        super(Component.translatable("gui.chatstyle"), parent);
        this.draft = draft;
        ChatStyle.reload();
        style = ChatStyle.get();
        sample = draft == null || draft.isBlank() || draft.startsWith("/") ? Component.translatable("gui.chatstyle.sample").getString() : draft;
    }

    @Override
    public void onClose() {
        if (draft != null) minecraft.gui.setScreen(new ChatScreen(draft, false));
        else super.onClose();
    }

    private String value() {
        return switch (part) {
            case MESSAGE -> style.prefix;
            case NICK -> style.nick;
            case TAG -> style.tag;
        };
    }

    private void setValue(String value) {
        switch (part) {
            case MESSAGE -> style.prefix = value;
            case NICK -> style.nick = value;
            case TAG -> style.tag = value;
        }
    }

    @Override
    protected void init() {
        int rightW = Math.clamp(width / 3, 130, 220), rightX = width - rightW - 8;
        left = 8;
        int w = rightX - 16, y = 20;
        int tabW = (w - 4) / 3;
        for (Part p : Part.values()) {
            add(StyledButton.of(left + p.ordinal() * (tabW + 2), y, tabW, 16, Component.translatable(p.key()), () -> {
                part = p;
                rebuildWidgets();
            }).selected(part == p));
        }
        y += 32;
        noteY = y - 11;

        field = add(new EditBox(font, left, y, w, 18, Component.translatable(part.key())));
        field.setMaxLength(ChatStyle.MAX_MESSAGE);
        field.setValue(value());
        field.setResponder(this::setValue);
        y += 34;
        previewY = y - 11;
        y += 32;

        int half = (w - 2) / 2;
        if (part == Part.MESSAGE) {
            EditBox sampleBox = add(new EditBox(font, left, y, w, 18, Component.translatable("gui.chatstyle.sample")));
            sampleBox.setMaxLength(ChatStyle.MAX_MESSAGE);
            sampleBox.setValue(sample);
            sampleBox.setResponder(v -> sample = v);
            y += 22;
            add(new StyledToggle(left, y, half, 18, Component.translatable("gui.chatstyle.enabled"), style.enabled, v -> style.enabled = v))
                    .tooltip(Component.translatable("gui.chatstyle.enabled.tooltip"));
            add(new StyledToggle(left + half + 2, y, w - half - 2, 18, Component.translatable("gui.chatstyle.space"), style.space, v -> style.space = v))
                    .tooltip(Component.translatable("gui.chatstyle.space.tooltip"));
            y += 20;
        } else if (part == Part.TAG) {
            add(new StyledToggle(left, y, half, 18, Component.translatable("gui.chatstyle.keeptag"), style.tagSaved, v -> style.tagSaved = v))
                    .tooltip(Component.translatable("gui.chatstyle.keeptag.tooltip"));
            y += 20;
        }
        add(StyledButton.of(left, y, w, 18, Component.translatable(Config.get().chatOldCodes ? "gui.chatstyle.format.old" : "gui.chatstyle.format.new"), () -> {
            Config.get().chatOldCodes = !Config.get().chatOldCodes;
            Config.save();
            rebuildWidgets();
        })).tooltip(Component.translatable("gui.chatstyle.format.tooltip"));
        y += 20;
        add(StyledButton.of(left, y, half, 18, Component.translatable("gui.chatstyle.clear"),() -> field.setValue("")));
        if (part == Part.MESSAGE) {
            add(StyledButton.of(left + half + 2, y, w - half - 2, 18, Component.translatable("gui.chatstyle.insertmsg"), () -> field.insertText(ChatStyle.MESSAGE)))
                    .tooltip(Component.translatable("gui.chatstyle.insertmsg.tooltip"));
        } else {
            add(StyledButton.of(left + half + 2, y, w - half - 2, 18, Component.translatable("gui.chatstyle.copy"), () -> {
                if (command() == null) return;
                minecraft.keyboardHandler.setClipboard("/" + command());
                showOk(Component.translatable("gui.main.copied"));
            }));
        }

        StyleTools.add(this, new CodeStyler(() -> field, () -> part == Part.MESSAGE), rightX, 20, rightW);

        int fw = 90, fx = width / 2 - fw - 2;
        backButton(fx, height - 24, fw);
        add(StyledButton.of(fx + fw + 4, height - 24, fw, 20, Component.translatable(part == Part.MESSAGE ? "gui.main.save" : "gui.chatstyle.apply"), this::saveAndRun))
                .tooltip(Component.translatable(part.key() + ".save"));
        setInitialFocus(field);
    }

    /** The command that sets the nickname or tag, or null. */
    private @Nullable String command() {
        String value = value().strip();
        if (part == Part.MESSAGE || value.isEmpty()) return null;
        return ChatStyle.formatted(part == Part.NICK ? "nick " + value : "tag set " + (style.tagSaved ? "-s " : "") + value);
    }

    private void saveAndRun() {
        style.save();
        String command = command();
        if (command != null && command.length() > ChatStyle.MAX_MESSAGE) {
            showError(Component.translatable("gui.chatstyle.toolong", command.length() - ChatStyle.MAX_MESSAGE).getString());
            return;
        }
        if (command != null && minecraft.getConnection() != null) minecraft.getConnection().sendCommand(command);
        showOk(Component.translatable("gui.main.saved"));
    }

    /** Back to the text after using a button or the color picker, so typing goes on. */
    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        boolean handled = super.mouseReleased(event);
        if (minecraft.gui.screen() == this && !(getFocused() instanceof EditBox)) setFocused(field);
        return handled;
    }

    private MutableComponent look(String formatted, String fallback) {
        return MiniText.parse(formatted.isBlank() ? fallback : formatted.strip()).toComponent();
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int muted = StyleManager.get().mutedColor(), w = field.getWidth();
        g.text(font, GuiUtil.ellipsize(font, Component.translatable(part.key() + ".help").getString(), w), left, noteY, muted);
        g.text(font, Component.translatable("gui.texteditor.preview"), left, previewY, muted);

        String name = minecraft.player != null ? minecraft.player.getGameProfile().name() : "Player";
        String sent = style.apply(sample.strip());
        MutableComponent line = Component.empty();
        if (!style.tag.isBlank()) line.append(look(style.tag, "")).append(" ");
        line.append(look(style.nick, name)).append(Component.literal(": ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)).append(look(sent, " "));
        g.fill(left, previewY + 10, left + w, previewY + 24, 0xD0000000);
        g.text(font, GuiUtil.ellipsize(font, line, w - 8), left + 4, previewY + 13, 0xFFFFFFFF);

        int used, max;
        if (part == Part.MESSAGE && Config.get().chatOldCodes) {
            // Colors are shared between letters as needed, so there's no fixed room.
            String count = sent.length() + "/" + ChatStyle.MAX_MESSAGE;
            g.text(font, count, left + w - font.width(count), previewY, muted);
        } else if (part == Part.MESSAGE) {
            Component room = Component.translatable("gui.chatstyle.room", Math.max(0, style.room()));
            g.text(font, room, left + w - font.width(room), previewY, style.room() < 40 ? StyleManager.get().errorColor() : muted);
        } else {
            used = MiniText.parse(value().strip()).string().length();
            max = part == Part.NICK ? ChatStyle.MAX_NICK : ChatStyle.MAX_TAG;
            String count = used + "/" + max;
            g.text(font, count, left + w - font.width(count), previewY, used > max ? StyleManager.get().errorColor() : muted);
        }
    }
}
