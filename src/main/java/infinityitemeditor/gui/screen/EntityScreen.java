package infinityitemeditor.gui.screen;

import infinityitemeditor.core.ItemData;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.FormatPalette;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;

import java.util.Optional;

/**
 * The mob a spawn egg (or any item with entity_data) spawns: its type, name, behaviour flags,
 * health, size, effects and equipment. Everything else of the entity is in the raw editor.
 */
public class EntityScreen extends ItemEditScreen {
    /** Boolean entity tags, as saved by the game. */
    private static final String[] FLAGS = {"NoAI", "Silent", "Invulnerable", "Glowing", "NoGravity", "PersistenceRequired",
            "CustomNameVisible", "LeftHanded", "CanPickUpLoot", "HasVisualFire", "IsBaby", "Tame"};

    private EditBox nameField;
    private int mobButtonX = -1, mobButtonY;
    private EntityType<?> shownType;
    private int glowX = -1, glowY, glowW;

    public EntityScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.entity"), parent, session);
    }

    private EntityType<?> type() {
        return ItemData.entityType(stack(), EntityTypes.PIG);
    }

    private CompoundTag data() {
        return ItemData.entityTag(stack());
    }

    private void write(EntityType<?> type, CompoundTag tag) {
        apply(ItemData.withEntityData(stack(), type, tag));
    }

    private void write(CompoundTag tag) {
        write(type(), tag);
    }

    // ---------------------------------------------------------------- attributes

    private static final String MAX_HEALTH = "minecraft:max_health";
    private static final String SCALE = "minecraft:scale";

    private double attribute(String id, double fallback) {
        ListTag list = data().getListOrEmpty("attributes");
        for (int i = 0; i < list.size(); i++) {
            CompoundTag a = list.getCompoundOrEmpty(i);
            if (id.equals(a.getStringOr("id", ""))) return a.getDoubleOr("base", fallback);
        }
        return fallback;
    }

    private void setAttribute(String id, double base) {
        CompoundTag tag = data();
        ListTag list = tag.getListOrEmpty("attributes");
        ListTag out = new ListTag();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag a = list.getCompoundOrEmpty(i);
            if (!id.equals(a.getStringOr("id", ""))) out.add(a);
        }
        CompoundTag a = new CompoundTag();
        a.putString("id", id);
        a.putDouble("base", base);
        out.add(a);
        tag.put("attributes", out);
        write(tag);
    }

    // ---------------------------------------------------------------- widgets

    @Override
    protected void init() {
        previewX = 10;
        previewY = 20;
        int x = 50;
        int w = Math.min(300, width - 60);
        int y = 32;

        // The mob: a button showing it (egg icon and name) that opens the mob picker.
        mobButtonX = x;
        mobButtonY = y;
        shownType = type();
        add(StyledButton.of(x, y - 1, w - 84, 20, Component.literal("      " + type().getDescription().getString() + "  ▼"),
                () -> open(new MobPickerScreen(this, type(), t -> {
                    if (t == type()) return;
                    write(t, data());
                    // A spawn egg becomes that mob's egg, so its look matches what it spawns.
                    if (stack().getItem() instanceof SpawnEggItem && SpawnEggItem.byId(t).isPresent()) makeEgg();
                })))).tooltip(Component.translatable("gui.entity.pickmob", ItemData.entityTypeId(type())));
        add(StyledButton.of(x + w - 80, y - 1, 80, 20, Component.translatable("gui.entity.makeegg"), this::makeEgg))
                .tooltip(Component.translatable("gui.entity.makeegg.tooltip"));
        y += 30;

        nameField = add(new EditBox(font, x, y, w, 18, Component.translatable("gui.entity.name")));
        nameField.setMaxLength(1024);
        nameField.setHint(Component.translatable("gui.entity.name").withStyle(ChatFormatting.DARK_GRAY));
        Tag name = data().get("CustomName");
        if (name != null) {
            ComponentSerialization.CODEC.parse(ItemData.ops(), name).result().ifPresent(c -> nameField.setValue(TextFormat.toLegacy(c)));
        }
        nameField.setResponder(text -> {
            CompoundTag tag = data();
            if (text.isEmpty()) {
                tag.remove("CustomName");
            } else {
                var encoded = ComponentSerialization.CODEC.encodeStart(ItemData.ops(), TextFormat.parse(text));
                if (encoded.result().isEmpty()) return;
                tag.put("CustomName", encoded.result().get());
            }
            write(tag);
        });
        y += 20;
        add(new FormatPalette(this, x, y));
        y += 16;

        int cols = 3;
        int cw = (w - (cols - 1) * 4) / cols;
        CompoundTag tag = data();
        for (int i = 0; i < FLAGS.length; i++) {
            String flag = FLAGS[i];
            add(new StyledToggle(x + (i % cols) * (cw + 4), y + (i / cols) * 22, cw, 20, Component.literal(flag), tag.getBooleanOr(flag, false), v -> {
                CompoundTag t = data();
                if (v) t.putBoolean(flag, true);
                else t.remove(flag);
                if (flag.equals("IsBaby")) {
                    // Ageable mobs save babies as a negative age; zombies and piglins use IsBaby.
                    if (v) t.putInt("Age", -24000);
                    else t.remove("Age");
                }
                write(t);
            }));
        }
        y += ((FLAGS.length + cols - 1) / cols) * 22 + 4;

        int third = (w - 8) / 3;
        add(new NumberSlider(x, y, third, 20, Component.translatable("gui.entity.health"), 0, 1024, tag.getFloatOr("Health", 20f), 1,
                v -> {
                    CompoundTag t = data();
                    t.putFloat("Health", (float) v);
                    write(t);
                }));
        add(new NumberSlider(x + third + 4, y, third, 20, Component.translatable("gui.entity.maxhealth"), 1, 1024, attribute(MAX_HEALTH, 20), 0,
                v -> setAttribute(MAX_HEALTH, v)));
        add(new NumberSlider(x + 2 * third + 8, y, third, 20, Component.translatable("gui.entity.scale"), 0.0625, 16, attribute(SCALE, 1), 2,
                v -> setAttribute(SCALE, v)));
        y += 24;

        add(StyledButton.of(x, y, third, 20, Component.translatable("gui.entity.effects"), () -> open(EffectScreen.forEntity(this, session))));
        add(StyledButton.of(x + third + 4, y, third, 20, Component.translatable(type() == EntityTypes.ARMOR_STAND ? "gui.armorstandequipment" : "gui.equipment"), () -> open(new ArmorStandEquipScreen(this, session))));
        add(StyledButton.of(x + 2 * third + 8, y, third, 20, Component.translatable("gui.entitydata"),
                () -> open(new ComponentFormScreen(this, session, DataComponents.ENTITY_DATA))));
        y += 22;
        add(StyledButton.of(x, y, third, 20, Component.translatable("gui.entity.clear"), () -> {
            write(new CompoundTag());
            rebuildWidgets();
        }));
        glowX = x + third + 4;
        glowY = y;
        glowW = third;
        add(StyledButton.of(glowX, glowY, glowW, 20, Component.translatable("gui.entity.glowcolor"),
                () -> open(new GlowColorScreen(this, session)))).tooltip(Component.translatable("gui.entity.glowcolor.tooltip"));
        addFooter();
    }

    /** Turns the item into the spawn egg of the chosen mob, keeping its data. */
    private void makeEgg() {
        EntityType<?> type = type();
        Optional<Holder<Item>> egg = SpawnEggItem.byId(type);
        if (egg.isEmpty()) {
            showError("That mob has no spawn egg; the data stays on this item");
            return;
        }
        CompoundTag tag = data();
        if (apply(ItemData.withItem(stack(), egg.get().value()))) {
            write(type, tag);
            rebuildWidgets();
        }
    }

    @Override
    protected void onStackChanged() {
        // The mob button shows the mob's name: rebuild only when the mob changed (not while typing a name).
        if (shownType != null && shownType != type()) rebuildWidgets();
    }

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        var style = StyleManager.get();
        if (mobButtonX >= 0) {
            g.text(font, Component.translatable("gui.entity.type"), mobButtonX, mobButtonY - 10, style.mutedColor());
            g.item(MobPickerScreen.icon(type()), mobButtonX + 3, mobButtonY + 1);
        }
        if (glowX >= 0) {
            // A swatch of the glow color on the button, when one is set.
            int glow = GlowColorScreen.glowColor(data());
            if (glow >= 0) {
                g.fill(glowX + glowW - 14, glowY + 5, glowX + glowW - 4, glowY + 15, 0xFF000000 | glow);
                g.outline(glowX + glowW - 15, glowY + 4, 12, 12, 0xFF000000);
            }
        }
        if (nameField != null) g.text(font, Component.translatable("gui.entity.name"), nameField.getX(), nameField.getY() - 9, style.mutedColor());
        if (!(stack().getItem() instanceof SpawnEggItem)) {
            g.text(font, Component.translatable("gui.entity.notegg").withStyle(ChatFormatting.GOLD), 50, 20, 0xFFFFFFFF);
        }
    }
}
