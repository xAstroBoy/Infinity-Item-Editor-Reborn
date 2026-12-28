package infinityitemeditor.gui.screen;

import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.StyledButton;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;

/** The player profile (skin) of a player head: by player name, or by a texture value. */
public class HeadScreen extends ItemEditScreen {
    private String name = "";
    private String texture = "";

    public HeadScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.head"), parent, session);
        ResolvableProfile profile = stack().get(DataComponents.PROFILE);
        if (profile != null) name = profile.name().orElse("");
    }

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        previewScale = 3;
        int x = 70, w = Math.min(300, width - 80);
        add(StyledButton.of(x, 26, w, 20, Component.translatable("gui.headcollection.pick"),
                () -> open(new HeadCollectionScreen(this, profile -> apply(ItemData.withHeadLook(stack(), profile)))))).selected(true);
        EditBox nameBox = add(new EditBox(font, x, 53, w - 104, 18, Component.translatable("gui.head.name")));
        nameBox.setMaxLength(16);
        nameBox.setValue(name);
        nameBox.setHint(Component.translatable("gui.head.name").withStyle(ChatFormatting.DARK_GRAY));
        nameBox.setResponder(v -> name = v);
        add(StyledButton.of(x + w - 100, 52, 100, 20, Component.translatable("gui.head.setname"), () -> {
            if (!name.matches("[A-Za-z0-9_]{1,16}")) {
                showError("A player name is 1-16 letters, digits or _");
                return;
            }
            apply(ItemData.withHeadLook(stack(), ResolvableProfile.createUnresolved(name)));
        }));
        EditBox textureBox = add(new EditBox(font, x, 79, w - 104, 18, Component.translatable("gui.head.texture")));
        textureBox.setMaxLength(32767);
        textureBox.setValue(texture);
        textureBox.setHint(Component.translatable("gui.head.texture").withStyle(ChatFormatting.DARK_GRAY));
        textureBox.setResponder(v -> texture = v);
        add(StyledButton.of(x + w - 100, 78, 100, 20, Component.translatable("gui.head.settexture"), this::setTexture));
        add(StyledButton.of(x, 104, (w - 8) / 3, 20, Component.translatable("gui.head.me"), () -> {
            if (minecraft.player != null) {
                name = minecraft.player.getGameProfile().name();
                apply(ItemData.withHeadLook(stack(), ResolvableProfile.createUnresolved(name)));
                rebuildWidgets();
            }
        }));
        add(StyledButton.of(x + (w - 8) / 3 + 4, 104, (w - 8) / 3, 20, Component.translatable("gui.head.makehead"), () -> {
            apply(ItemData.withItem(stack(), Items.PLAYER_HEAD));
        }));
        add(StyledButton.of(x + 2 * ((w - 8) / 3 + 4), 104, (w - 8) / 3, 20, Component.translatable("gui.component.remove"), () -> setStack(ItemData.withoutHeadLook(stack()))))
                .tooltip(Component.translatable("gui.head.remove.tooltip"));
        add(StyledButton.of(x, 130, w, 20, Component.translatable("gui.head.advanced"), () -> open(new ComponentFormScreen(this, session, DataComponents.PROFILE))));
        addFooter();
    }

    private void setTexture() {
        String value = texture.trim();
        if (value.isEmpty()) {
            showError("Paste a texture value (base64)");
            return;
        }
        CompoundTag property = new CompoundTag();
        property.putString("name", "textures");
        property.putString("value", value);
        ListTag properties = new ListTag();
        properties.add(property);
        CompoundTag profile = new CompoundTag();
        profile.put("properties", properties);
        var decoded = ItemData.decodeComponent(DataComponents.PROFILE, profile);
        if (decoded.result().isPresent()) {
            apply(ItemData.withHeadLook(stack(), decoded.result().get()));
        } else {
            showError(decoded.error().map(e -> e.message()).orElse("Invalid texture"));
        }
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        g.text(font, Component.translatable("gui.head.help"), 70, 156, StyleManager.get().mutedColor());
    }
}
