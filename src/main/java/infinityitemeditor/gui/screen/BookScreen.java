package infinityitemeditor.gui.screen;

import infinityitemeditor.core.StyledText;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.RichTextBox;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.WrittenBookContent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** A written book: title, author, generation and pages, with the page as it looks in the book. */
public class BookScreen extends RichTextScreen {
    /** The text area of a book page. */
    private static final int PAGE_W = 114, PAGE_LINES = 14;
    private static final int PAPER = 0xFFF3E9D2;
    private String title;
    private String author;
    private int generation;
    private final List<StyledText> pages = new ArrayList<>();
    /** Pages as they were, so ones you don't touch keep things text can't hold, such as translations. */
    private final Map<StyledText, Component> originals = new HashMap<>();
    private int page;

    public BookScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.book"), parent, session);
        WrittenBookContent book = stack().get(DataComponents.WRITTEN_BOOK_CONTENT);
        if (book != null) {
            title = book.title().raw();
            author = book.author();
            generation = book.generation();
            for (Filterable<Component> p : book.pages()) {
                StyledText text = StyledText.of(p.raw());
                originals.putIfAbsent(text.copy(), p.raw());
                pages.add(text);
            }
        } else {
            title = "Book";
            var player = Minecraft.getInstance().player;
            author = player != null ? player.getGameProfile().name() : "";
        }
        if (pages.isEmpty()) pages.add(new StyledText());
    }

    @Override
    protected RichTextBox createBox() {
        return new RichTextBox(pages.get(page), 256, WrittenBookContent.PAGE_LENGTH, Style.EMPTY.withColor(0x000000), PAPER, this::write);
    }

    @Override
    protected int addTop(int x, int y, int w) {
        int bw = (w - 4) / 3;
        EditBox titleBox = add(new EditBox(font, x, y, bw, 18, Component.translatable("gui.book.title")));
        titleBox.setMaxLength(WrittenBookContent.TITLE_MAX_LENGTH);
        titleBox.setHint(Component.translatable("gui.book.title"));
        titleBox.setValue(title);
        titleBox.setResponder(v -> {
            title = v;
            write();
        });
        EditBox authorBox = add(new EditBox(font, x + bw + 2, y, bw, 18, Component.translatable("gui.book.author")));
        authorBox.setMaxLength(256);
        authorBox.setHint(Component.translatable("gui.book.author"));
        authorBox.setValue(author);
        authorBox.setResponder(v -> {
            author = v;
            write();
        });
        add(NumberSlider.ofInt(x + 2 * (bw + 2), y, w - 2 * (bw + 2), 18, Component.translatable("gui.book.generation"), 0, WrittenBookContent.MAX_GENERATION, generation, v -> {
            generation = v;
            write();
        }));
        return y + 22;
    }

    private void turnTo(int target) {
        page = Math.clamp(target, 0, pages.size() - 1);
        // A new box, as undo belongs to a page.
        box = null;
        rebuildWidgets();
    }

    @Override
    protected List<StyledButton> buttons() {
        StyledButton remove = button("gui.book.removepage", () -> {
            pages.remove(page);
            write(false);
            turnTo(page);
        }).active(pages.size() > 1);
        return List.of(
                StyledButton.of(0, 0, 10, 20, Component.literal("<"), () -> turnTo(page - 1)).active(page > 0),
                StyledButton.of(0, 0, 10, 20, Component.literal((page + 1) + "/" + pages.size() + " >"), () -> turnTo(page + 1)).active(page < pages.size() - 1),
                button("gui.book.addpage", () -> {
                    pages.add(page + 1, new StyledText());
                    write(false);
                    turnTo(page + 1);
                }),
                remove,
                button("gui.book.makebook", () -> {
                    apply(infinityitemeditor.core.ItemData.withItem(stack(), Items.WRITTEN_BOOK));
                    write();
                }));
    }

    private void write() {
        write(true);
    }

    private void write(boolean takeBox) {
        if (takeBox && box != null) pages.set(page, box.text());
        List<Filterable<Component>> content = new ArrayList<>();
        for (StyledText p : pages) {
            Component original = originals.get(p);
            content.add(Filterable.passThrough(original != null ? original : p.toComponent()));
        }
        String t = title.length() > WrittenBookContent.TITLE_MAX_LENGTH ? title.substring(0, WrittenBookContent.TITLE_MAX_LENGTH) : title;
        setComponent(DataComponents.WRITTEN_BOOK_CONTENT, new WrittenBookContent(new Filterable<>(t, Optional.empty()), author, generation, content, true));
    }

    @Override
    protected void drawPreview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        int pw = PAGE_W + 12, px = x + (w - pw) / 2;
        g.fill(px, y, px + pw, y + h, PAPER);
        g.outline(px, y, pw, h, 0xFF8A7350);
        var lines = font.split(box.text().toComponent(), PAGE_W);
        int fit = Math.min(PAGE_LINES, (h - 6) / 9);
        for (int i = 0; i < Math.min(fit, lines.size()); i++) g.text(font, lines.get(i), px + 6, y + 4 + i * 9, 0xFF000000, false);
        if (lines.size() > PAGE_LINES) {
            g.centeredText(font, Component.translatable("gui.book.toolong", lines.size() - PAGE_LINES), x + w / 2, y + h - 10, StyleManager.get().errorColor());
        } else if (!stack().is(Items.WRITTEN_BOOK)) {
            g.centeredText(font, Component.translatable("gui.book.notbook"), x + w / 2, y + h - 10, StyleManager.get().errorColor());
        }
    }
}
