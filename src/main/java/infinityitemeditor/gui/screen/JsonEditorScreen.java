package infinityitemeditor.gui.screen;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.MultiLineEditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** The whole item as formatted JSON via ItemStack.CODEC + JsonOps. */
public class JsonEditorScreen extends ItemEditScreen {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static boolean live;
    private MultiLineEditBox editor;
    private String text;
    private String problem;

    public JsonEditorScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.jsoneditor"), parent, session);
    }

    private static String encode(ItemStack stack) {
        var ops = ItemData.registries().createSerializationContext(JsonOps.INSTANCE);
        return ItemStack.CODEC.encodeStart(ops, stack).result()
                .map(GSON::toJson)
                .orElse("{}");
    }

    private static DataResult<ItemStack> decode(String json) {
        try {
            JsonElement el = JsonParser.parseString(json);
            var ops = ItemData.registries().createSerializationContext(JsonOps.INSTANCE);
            return ItemStack.CODEC.parse(ops, el).flatMap(ItemData::validate);
        } catch (Exception e) {
            return DataResult.error(() -> e.getMessage() != null ? e.getMessage() : "Invalid JSON");
        }
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        if (text == null) text = encode(stack());
        int top = 58;
        editor = add(MultiLineEditBox.builder().setX(10).setY(top).build(font, width - 20, height - top - 56, title));
        editor.setCharacterLimit(Integer.MAX_VALUE);
        editor.setValue(text);
        editor.setValueListener(v -> {
            text = v;
            check();
        });
        check();
        add(new StyledToggle(width - 130, 26, 120, 20, Component.translatable("gui.rawnbt.live"), live, v -> {
            live = v;
            check();
        }));
        int by = height - 50;
        int bw = (width - 20 - 12) / 4;
        add(StyledButton.of(10, by, bw, 20, Component.translatable("gui.rawnbt.apply"), () -> {
            if (apply(decode(text))) showOk(Component.translatable("gui.component.applied"));
        }));
        add(StyledButton.of(10 + bw + 4, by, bw, 20, Component.translatable("gui.component.format"), () -> {
            try {
                text = GSON.toJson(JsonParser.parseString(text));
                editor.setValue(text);
            } catch (Exception e) {
                showError(e.getMessage() != null ? e.getMessage() : "Invalid JSON");
            }
        }));
        add(StyledButton.of(10 + (bw + 4) * 2, by, bw, 20, Component.translatable("gui.component.reload"), () -> {
            text = encode(stack());
            editor.setValue(text);
        }));
        add(StyledButton.of(10 + (bw + 4) * 3, by, bw, 20, Component.translatable("gui.loreeditor.copy"), () -> {
            minecraft.keyboardHandler.setClipboard(text);
            showOk(Component.translatable("gui.main.copied"));
        }));
        addFooter();
        setInitialFocus(editor);
    }

    private void check() {
        var result = decode(text);
        if (result.result().isPresent()) {
            problem = null;
            if (live && !ItemData.toSnbt(result.result().get()).equals(ItemData.toSnbt(stack()))) {
                setStack(result.result().get());
            }
        } else {
            problem = result.error().map(e -> e.message()).orElse("Invalid JSON");
        }
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        g.text(font, Component.translatable("gui.jsoneditor.help"), 50, 30, StyleManager.get().mutedColor());
        Component status = problem == null ? Component.translatable("gui.rawnbt.valid").withStyle(ChatFormatting.GREEN)
                : Component.literal(GuiUtil.ellipsize(font, problem, width - 60)).withStyle(ChatFormatting.RED);
        g.text(font, status, 50, 44, 0xFFFFFFFF);
    }
}
