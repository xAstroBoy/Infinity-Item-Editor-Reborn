package infinityitemeditor.gui.screen;

import infinityitemeditor.config.Config;
import infinityitemeditor.core.ChatFont;
import infinityitemeditor.core.ChatStyle;
import infinityitemeditor.core.GameFonts;
import infinityitemeditor.core.MessageFont;
import infinityitemeditor.core.MiniText;
import infinityitemeditor.gui.CodeStyler;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ParentScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.ContextMenu;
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
import net.minecraft.resources.Identifier;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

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
    private int left, previewY, noteY, fontY, gameY, effectY;
    /** The text before its font was changed, and after. */
    private @Nullable String fontSource, fontResult;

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

        CodeStyler styler = new CodeStyler(() -> field, () -> part == Part.MESSAGE);
        StyleTools.add(this, styler, rightX, 20, rightW);
        addFonts(y + 32, w, styler);

        int fw = 90, fx = width / 2 - fw - 2;
        backButton(fx, height - 24, fw);
        add(StyledButton.of(fx + fw + 4, height - 24, fw, 20, Component.translatable(part == Part.MESSAGE ? "gui.main.save" : "gui.chatstyle.apply"), this::saveAndRun))
                .tooltip(Component.translatable(part.key() + ".save"));
        setInitialFocus(field);
    }

    /** Fonts, and effects for messages, in the room above the buttons at the bottom. */
    private void addFonts(int y, int w, CodeStyler styler) {
        int columns = 8, rows = (ChatFont.values().length + columns - 1) / columns, bottom = height - 28;
        // The game's fonts matter more than the effects, so those go first when there's no room.
        boolean message = part == Part.MESSAGE, game = bottom - y >= rows * 14 + 28, effects = message && bottom - y >= rows * 14 + 56;
        int more = (game ? 1 : 0) + (effects ? 1 : 0);
        int h = Math.clamp((bottom - y - more * 14) / (rows + more) - 2, 12, 20);
        fontY = y - 11;
        gameY = effectY = -1;
        for (ChatFont chosen : ChatFont.values()) {
            int i = chosen.ordinal(), x = left + i % columns * w / columns, bw = left + (i % columns + 1) * w / columns - 2 - x;
            String title = chosen.sample(chosen.title);
            if (font.width(title) > bw - 6) title = chosen.sample("Abc");
            add(StyledButton.of(x, y + i / columns * (h + 2), bw, h, Component.literal(title), () -> {
                if (message) {
                    GameFonts.setChat(null);
                    ChatStyle.setMessageFont(chosen, MessageFont.effect());
                    rebuildWidgets();
                } else {
                    // Trying one font after another starts from the text as it was, as some have no capitals.
                    if (field.getValue().equals(fontResult) && field.getHighlighted().isEmpty()) field.setValue(fontSource);
                    String before = field.getValue();
                    boolean all = field.getHighlighted().isEmpty();
                    styler.rewrite(chosen::apply);
                    fontSource = all ? before : null;
                    fontResult = all ? field.getValue() : null;
                    if (gameFont() == null) return;
                    setGameFont(null);
                    rebuildWidgets();
                }
            }).selected(message && MessageFont.font() == chosen && (chosen != ChatFont.NORMAL || GameFonts.chat() == null))).tooltip(Component.literal(chosen.title));
        }
        y += rows * (h + 2) + 14;
        if (game) {
            gameY = y - 11;
            addGameFonts(y, w, h, columns);
            y += h + 2 + 14;
        }
        if (!effects) return;
        effectY = y - 11;
        int count = MessageFont.Effect.values().length;
        for (MessageFont.Effect effect : MessageFont.Effect.values()) {
            int x = left + effect.ordinal() * w / count, bw = left + (effect.ordinal() + 1) * w / count - 2 - x;
            add(StyledButton.of(x, y, bw, h, Component.literal(effect.title), () -> {
                ChatStyle.setMessageFont(MessageFont.font(), effect);
                rebuildWidgets();
            }).selected(MessageFont.effect() == effect)).tooltip(Component.literal(effect.title));
        }
    }

    /** The game's or a mod's font for what's edited here, or null. */
    private static @Nullable Identifier gameFont() {
        return part == Part.MESSAGE ? GameFonts.chat() : gameFont(part);
    }

    private static @Nullable Identifier gameFont(Part nickOrTag) {
        return GameFonts.parse(nickOrTag == Part.NICK ? Config.get().nickGameFont : Config.get().tagGameFont);
    }

    private static void setGameFont(@Nullable Identifier id) {
        String saved = id == null ? "" : id.toString();
        switch (part) {
            case MESSAGE -> {
                GameFonts.setChat(id);
                return;
            }
            case NICK -> Config.get().nickGameFont = saved;
            case TAG -> Config.get().tagGameFont = saved;
        }
        Config.save();
    }

    private void useGameFont(Identifier id) {
        boolean off = id.equals(gameFont());
        setGameFont(off ? null : id);
        // Those are letters most of the game's fonts don't have.
        if (!off && part == Part.MESSAGE) {
            ChatStyle.setMessageFont(ChatFont.NORMAL, MessageFont.effect());
        } else if (!off) {
            String text = field.getValue();
            field.setValue(ChatFont.NORMAL.apply(text.equals(fontResult) ? fontSource : text));
        }
        rebuildWidgets();
    }

    /** A row with the fonts of the game, mods and resource packs. The last button lists the ones that don't fit. */
    private void addGameFonts(int y, int w, int h, int columns) {
        List<Identifier> fonts = GameFonts.withLetters(font);
        int shown = fonts.size() <= columns ? fonts.size() : columns - 1;
        for (int i = 0; i < Math.min(fonts.size(), columns); i++) {
            int x = left + i * w / columns, bw = left + (i + 1) * w / columns - 2 - x;
            if (i == shown) {
                List<ContextMenu.Option> rest = new ArrayList<>();
                for (Identifier id : fonts.subList(shown, fonts.size())) {
                    rest.add(ContextMenu.Option.of(Component.literal(id + "  ").append(GameFonts.in("abc", id)), () -> useGameFont(id)));
                }
                add(StyledButton.of(x, y, bw, h, Component.literal("+" + rest.size()), () -> popup(rest, x, y + h))
                        .selected(gameFont() != null && fonts.indexOf(gameFont()) >= shown));
                return;
            }
            Identifier id = fonts.get(i);
            Component title = GameFonts.in(GameFonts.title(id).getString(), id);
            if (font.width(title) > bw - 6) title = GameFonts.in("Abc", id);
            add(StyledButton.of(x, y, bw, h, title, () -> useGameFont(id)).selected(id.equals(gameFont())))
                    .tooltip(Component.empty().append(GameFonts.title(id)).append(" (" + id + ")\n").append(Component.translatable("gui.chatstyle.font.game.tooltip")));
        }
    }

    /** The command that sets the nickname or tag, or null. */
    private @Nullable String command() {
        String value = value().strip();
        if (part == Part.MESSAGE || value.isEmpty()) return null;
        return ChatStyle.formatted(part == Part.NICK ? "nick " : "tag set " + (style.tagSaved ? "-s " : ""), value, gameFont());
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

    /** The same with the game's font that's chosen for it. */
    private Component look(String formatted, String fallback, Part nickOrTag) {
        Identifier id = gameFont(nickOrTag);
        return id == null || formatted.isBlank() ? look(formatted, fallback) : GameFonts.show(look(GameFonts.mark(formatted.strip(), id), ""));
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        int muted = StyleManager.get().mutedColor(), w = field.getWidth();
        g.text(font, GuiUtil.ellipsize(font, Component.translatable(part.key() + ".help").getString(), w), left, noteY, muted);
        g.text(font, Component.translatable("gui.texteditor.preview"), left, previewY, muted);
        g.text(font, GuiUtil.ellipsize(font, Component.translatable(part == Part.MESSAGE ? "gui.chatstyle.font.message" : "gui.chatstyle.font").getString(), w), left, fontY, muted);
        if (gameY >= 0) g.text(font, GuiUtil.ellipsize(font, Component.translatable("gui.chatstyle.font.game").getString(), w), left, gameY, muted);
        if (effectY >= 0) g.text(font, Component.translatable("gui.chatstyle.effect"), left, effectY, muted);

        String name = minecraft.player != null ? minecraft.player.getGameProfile().name() : "Player";
        String sent = style.preview(sample.strip());
        if (!sample.strip().startsWith("\\\\")) sent = GameFonts.mark(sent);
        MutableComponent line = Component.empty();
        if (!style.tag.isBlank()) line.append(look(style.tag, "", Part.TAG)).append(" ");
        line.append(look(style.nick, name, Part.NICK)).append(Component.literal(": ").withStyle(net.minecraft.ChatFormatting.DARK_GRAY)).append(GameFonts.show(look(sent, " ")));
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
            if (used > 0 && gameFont() != null) used += GameFonts.MARKS;
            max = part == Part.NICK ? ChatStyle.MAX_NICK : ChatStyle.MAX_TAG;
            String count = used + "/" + max;
            g.text(font, count, left + w - font.width(count), previewY, used > max ? StyleManager.get().errorColor() : muted);
        }
    }
}
