package infinityitemeditor.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.core.TextFormat;
import infinityitemeditor.gui.widget.FormatPalette;
import infinityitemeditor.core.MannequinCommand;
import infinityitemeditor.gui.EditSession;
import infinityitemeditor.gui.GuiUtil;
import infinityitemeditor.gui.ItemEditScreen;
import infinityitemeditor.gui.style.StyleManager;
import infinityitemeditor.gui.widget.GlowPalette;
import infinityitemeditor.gui.widget.NumberSlider;
import infinityitemeditor.gui.widget.StyledButton;
import infinityitemeditor.gui.widget.StyledToggle;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.TypedEntityData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Full Mannequin Editor: builds a placeable Spawn Egg item with {@code minecraft:entity_data}
 * targeting {@code minecraft:mannequin} (plus 1-click Copy/Run {@code /summon minecraft:mannequin}).
 * Supports player skin profile (username or copied from a Player Head), custom name & description,
 * pose, main hand, yaw/pitch rotation, immovable, hide_description, Immortal (Resistance 127),
 * invulnerable/no-gravity/glowing/silent/invisible flags, skin layer toggles, scale, and 6-slot equipment.
 */
public class MannequinScreen extends ItemEditScreen {
    private static final String[] POSES = {"standing", "crouching", "swimming", "fall_flying", "sleeping"};
    private static final String[] POSE_LABELS = {"Standing", "Crouching", "Swimming", "Elytra", "Sleeping"};

    private static final String[] EQUIP_KEYS = {"head", "chest", "legs", "feet", "mainhand", "offhand"};
    private static final String[] EQUIP_LABELS = {"Head", "Chest", "Legs", "Feet", "Main", "Off"};
    private static final EquipmentSlot[] EQUIP_SLOTS = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS,
            EquipmentSlot.FEET, EquipmentSlot.MAINHAND, EquipmentSlot.OFFHAND
    };

    private static final PlayerModelPart[] MODEL_PARTS = {
            PlayerModelPart.HAT, PlayerModelPart.JACKET, PlayerModelPart.CAPE,
            PlayerModelPart.LEFT_SLEEVE, PlayerModelPart.RIGHT_SLEEVE,
            PlayerModelPart.LEFT_PANTS_LEG, PlayerModelPart.RIGHT_PANTS_LEG
    };
    private static final String[] MODEL_PART_LABELS = {
            "Hat", "Jacket", "Cape", "Left Sleeve", "Right Sleeve", "Left Pants", "Right Pants"
    };

    private @Nullable Mannequin preview;
    private double dragYaw;
    private boolean draggingPreview;
    private int rightTab = 0; // 0 = Properties, 1 = Equipment, 2 = Layers & Scale

    private String skinName = "";
    private String customName = "";
    private String descriptionText = "";

    private int previewBoxX, previewBoxY, previewBoxW, previewBoxH;
    private final int[] eqSlotX = new int[6];
    private final int[] eqSlotY = new int[6];

    public MannequinScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.mannequin"), parent, session);
        showDummy = false;
        ensureMannequinEgg();
        loadInputsFromTag();
    }

    private void ensureMannequinEgg() {
        ItemStack cur = stack();
        boolean alreadyMannequin = cur.getItem() instanceof SpawnEggItem
                && ItemData.entityType(cur, null) == EntityTypes.MANNEQUIN;
        if (alreadyMannequin) {
            return;
        }

        ItemStack egg = new ItemStack(Items.VILLAGER_SPAWN_EGG);
        CompoundTag tag = new CompoundTag();

        // If opened while holding a Player Head (e.g. /hdb head), carry its profile straight onto the mannequin!
        ResolvableProfile heldProfile = cur.get(DataComponents.PROFILE);
        String defaultName = "";
        if (heldProfile != null) {
            encodeProfile(heldProfile).ifPresent(p -> tag.put("profile", p));
            defaultName = heldProfile.name().orElse("");
        } else {
            var mc = net.minecraft.client.Minecraft.getInstance();
            if (mc.player != null) {
                defaultName = mc.player.getGameProfile().name();
                CompoundTag prof = new CompoundTag();
                prof.putString("name", defaultName);
                tag.put("profile", prof);
            }
        }

        if (!defaultName.isEmpty()) {
            tag.putString("CustomName", defaultName);
            egg.set(DataComponents.CUSTOM_NAME, Component.literal("Mannequin: " + defaultName).withStyle(ChatFormatting.AQUA));
        } else {
            egg.set(DataComponents.CUSTOM_NAME, Component.literal("Mannequin").withStyle(ChatFormatting.AQUA));
        }

        tag.putBoolean("CustomNameVisible", true);
        tag.putBoolean("immovable", true);
        tag.putBoolean("hide_description", true);
        tag.put("Rotation", rotationList(0.0f, 0.0f));
        ListTag effects = new ListTag();
        effects.add(resistanceEffect());
        tag.put("active_effects", effects);

        var res = ItemData.withEntityData(egg, EntityTypes.MANNEQUIN, tag);
        if (res.result().isPresent()) {
            egg = res.result().get();
        }
        apply(ItemStack.validateStrict(egg));
    }

    private void loadInputsFromTag() {
        CompoundTag tag = entityData();
        CompoundTag prof = tag.getCompoundOrEmpty("profile");
        skinName = prof.getStringOr("name", "");
        customName = readTextField(tag, "CustomName");
        descriptionText = readTextField(tag, "description");
    }

    private static String readTextField(CompoundTag tag, String key) {
        Tag raw = tag.get(key);
        if (raw == null) return "";
        if (raw instanceof StringTag st) return st.value().replace("&", "&&");
        var decoded = ComponentSerialization.CODEC.parse(ItemData.ops(), raw).result();
        return decoded.map(TextFormat::toLegacy).orElse("");
    }

    /** Stores a name or description: a plain string, or a component when it has & color codes. */
    private static void putText(CompoundTag tag, String key, String text) {
        Component parsed = TextFormat.parse(text);
        if (parsed.getString().equals(text)) {
            tag.putString(key, text);
        } else {
            ComponentSerialization.CODEC.encodeStart(ItemData.ops(), parsed).result()
                    .ifPresent(encoded -> tag.put(key, encoded));
        }
    }

    private static java.util.Optional<Tag> encodeProfile(ResolvableProfile profile) {
        return ResolvableProfile.CODEC.encodeStart(ItemData.ops(), profile).result();
    }

    private static ListTag rotationList(float yaw, float pitch) {
        ListTag rot = new ListTag();
        rot.add(FloatTag.valueOf(yaw));
        rot.add(FloatTag.valueOf(pitch));
        return rot;
    }

    private static CompoundTag resistanceEffect() {
        CompoundTag eff = new CompoundTag();
        eff.putString("id", "minecraft:resistance");
        eff.putByte("amplifier", (byte) 126);
        eff.putInt("duration", -1);
        eff.putBoolean("show_particles", false);
        eff.putBoolean("show_icon", false);
        eff.putBoolean("ambient", false);
        return eff;
    }

    // ---------------------------------------------------------------- Data helpers

    private CompoundTag entityData() {
        TypedEntityData<EntityType<?>> ted = stack().get(DataComponents.ENTITY_DATA);
        return ted != null ? ted.copyTagWithoutId() : new CompoundTag();
    }

    private void writeEntityData(CompoundTag tag) {
        apply(ItemData.withEntityData(stack(), EntityTypes.MANNEQUIN, tag));
        updatePreview();
    }

    private boolean hasResistance(CompoundTag tag) {
        if (!(tag.get("active_effects") instanceof ListTag list)) return false;
        for (int i = 0; i < list.size(); i++) {
            String id = list.getCompoundOrEmpty(i).getStringOr("id", "");
            if (id.equals("minecraft:resistance") || id.equals("resistance")) return true;
        }
        return false;
    }

    private void setResistance(boolean on) {
        CompoundTag tag = entityData();
        ListTag list = tag.get("active_effects") instanceof ListTag l ? l.copy() : new ListTag();
        list.removeIf(el -> el instanceof CompoundTag c &&
                (c.getStringOr("id", "").equals("minecraft:resistance") || c.getStringOr("id", "").equals("resistance")));
        if (on) list.add(resistanceEffect());
        if (list.isEmpty()) tag.remove("active_effects");
        else tag.put("active_effects", list);
        writeEntityData(tag);
    }

    private float getRotation(CompoundTag tag, int idx) {
        if (tag.get("Rotation") instanceof ListTag list && list.size() > idx) {
            return list.getFloatOr(idx, 0.0f);
        }
        return 0.0f;
    }

    private void setRotation(float yaw, float pitch) {
        CompoundTag tag = entityData();
        tag.put("Rotation", rotationList(yaw, pitch));
        writeEntityData(tag);
    }

    private double getScale(CompoundTag tag) {
        if (!(tag.get("attributes") instanceof ListTag list)) return 1.0;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompoundOrEmpty(i);
            String id = e.getStringOr("id", "");
            if (id.equals("minecraft:scale") || id.equals("scale")) {
                return e.getDoubleOr("base", 1.0);
            }
        }
        return 1.0;
    }

    private void setScale(double value) {
        CompoundTag tag = entityData();
        ListTag list = tag.get("attributes") instanceof ListTag l ? l.copy() : new ListTag();
        list.removeIf(el -> el instanceof CompoundTag c &&
                (c.getStringOr("id", "").equals("minecraft:scale") || c.getStringOr("id", "").equals("scale")));
        if (Math.abs(value - 1.0) > 1e-4) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", "minecraft:scale");
            entry.putDouble("base", Math.round(value * 100.0) / 100.0);
            list.add(entry);
        }
        if (list.isEmpty()) tag.remove("attributes");
        else tag.put("attributes", list);
        writeEntityData(tag);
    }

    private Set<String> hiddenLayers(CompoundTag tag) {
        Set<String> set = new HashSet<>();
        if (tag.get("hidden_layers") instanceof ListTag list) {
            for (int i = 0; i < list.size(); i++) {
                String s = list.getStringOr(i, "");
                if (!s.isEmpty()) set.add(s);
            }
        }
        return set;
    }

    private void setLayerVisible(PlayerModelPart part, boolean visible) {
        CompoundTag tag = entityData();
        Set<String> hidden = hiddenLayers(tag);
        String name = part.getSerializedName();
        if (visible) hidden.remove(name);
        else hidden.add(name);
        if (hidden.isEmpty()) {
            tag.remove("hidden_layers");
        } else {
            ListTag list = new ListTag();
            for (String s : hidden) list.add(StringTag.valueOf(s));
            tag.put("hidden_layers", list);
        }
        writeEntityData(tag);
    }

    private ItemStack equipItem(int idx) {
        Tag itemTag = entityData().getCompoundOrEmpty("equipment").get(EQUIP_KEYS[idx]);
        if (itemTag == null) return ItemStack.EMPTY;
        return ItemData.fromTag(itemTag).result().orElse(ItemStack.EMPTY);
    }

    private void setEquipItem(int idx, ItemStack item) {
        CompoundTag tag = entityData();
        CompoundTag eq = tag.getCompoundOrEmpty("equipment").copy();
        if (item == null || item.isEmpty()) {
            eq.remove(EQUIP_KEYS[idx]);
        } else {
            eq.put(EQUIP_KEYS[idx], ItemData.toTag(item.copyWithCount(1)));
        }
        if (eq.isEmpty()) tag.remove("equipment");
        else tag.put("equipment", eq);
        writeEntityData(tag);
    }

    private String buildSummonCommand() {
        CompoundTag tag = entityData();
        return "/" + MannequinCommand.single(tag);
    }

    private void summonHere() {
        String cmd = buildSummonCommand().substring(1);
        if (cmd.length() > 256) {
            minecraft.keyboardHandler.setClipboard("/" + cmd);
            showError("Too long to send (" + cmd.length() + "/256): copied instead");
            return;
        }
        minecraft.getConnection().sendCommand(cmd);
        showOk(Component.literal("Summoned mannequin!"));
    }

    // ---------------------------------------------------------------- Live 3D Preview

    private void updatePreview() {
        if (minecraft == null || minecraft.level == null) {
            preview = null;
            return;
        }
        try {
            Mannequin m = EntityTypes.MANNEQUIN.create(minecraft.level, EntitySpawnReason.LOAD);
            if (m == null) {
                preview = null;
                return;
            }
            m.setId(-1_000_003);
            CompoundTag tag = entityData();

            // Profile (skin)
            Tag profTag = tag.get("profile");
            if (profTag != null) {
                ResolvableProfile.CODEC.parse(ItemData.ops(), profTag).result().ifPresent(p -> {
                    ItemStack holder = new ItemStack(Items.PLAYER_HEAD);
                    holder.set(DataComponents.PROFILE, p);
                    m.applyComponentsFromItemStack(holder);
                });
            }

            // Pose
            String poseName = tag.getStringOr("pose", "standing");
            Pose pose = switch (poseName) {
                case "crouching" -> Pose.CROUCHING;
                case "swimming" -> Pose.SWIMMING;
                case "fall_flying" -> Pose.FALL_FLYING;
                case "sleeping" -> Pose.SLEEPING;
                default -> Pose.STANDING;
            };
            m.setPose(pose);

            // Main hand
            String hand = tag.getStringOr("main_hand", "right");
            m.setMainArm("left".equalsIgnoreCase(hand) ? HumanoidArm.LEFT : HumanoidArm.RIGHT);

            // Visual flags
            m.setGlowingTag(tag.getBooleanOr("Glowing", false));
            m.setInvisible(tag.getBooleanOr("Invisible", false));

            // Equipment
            for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                m.setItemSlot(EQUIP_SLOTS[i], equipItem(i));
            }
            preview = m;
        } catch (RuntimeException e) {
            InfinityItemEditor.LOGGER.debug("Mannequin preview failed", e);
            preview = null;
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (preview != null) {
            preview.tick();
        }
    }

    // ---------------------------------------------------------------- Layout

    @Override
    protected void init() {
        CompoundTag tag = entityData();
        int leftX = 10;
        int leftW = Math.min(164, Math.max(134, width / 3 - 8));
        previewBoxX = leftX;
        previewBoxY = 30;
        previewBoxW = leftW;
        previewBoxH = Math.max(82, Math.min(126, height - 190));

        int ly = previewBoxY + previewBoxH + 6;
        add(new FormatPalette(this, leftX, 18));

        // Skin username input + Set
        int setW = 44;
        EditBox skinBox = add(new EditBox(font, leftX, ly + 1, leftW - setW - 3, 16, Component.literal("Skin")));
        skinBox.setMaxLength(16);
        skinBox.setValue(skinName);
        skinBox.setHint(Component.literal("Skin username...").withStyle(ChatFormatting.DARK_GRAY));
        skinBox.setResponder(v -> skinName = v.trim());
        add(StyledButton.of(leftX + leftW - setW, ly, setW, 18, Component.literal("Skin"), () -> {
            if (!skinName.matches("[A-Za-z0-9_]{1,16}")) {
                showError("Enter a 1-16 char username");
                return;
            }
            CompoundTag t = entityData();
            CompoundTag p = new CompoundTag();
            p.putString("name", skinName);
            t.put("profile", p);
            if (customName.isEmpty()) {
                customName = skinName;
                t.putString("CustomName", skinName);
                setComponent(DataComponents.CUSTOM_NAME, Component.literal("Mannequin: " + skinName).withStyle(ChatFormatting.AQUA));
            }
            writeEntityData(t);
            showOk(Component.literal("Skin set to " + skinName));
            rebuildWidgets();
        }));
        ly += 21;

        // Custom Name input + Set
        EditBox nameBox = add(new EditBox(font, leftX, ly + 1, leftW - setW - 3, 16, Component.literal("Name")));
        nameBox.setMaxLength(128);
        nameBox.setValue(customName);
        nameBox.setHint(Component.literal("CustomName...").withStyle(ChatFormatting.DARK_GRAY));
        nameBox.setResponder(v -> customName = v);
        add(StyledButton.of(leftX + leftW - setW, ly, setW, 18, Component.literal("Name"), () -> {
            CompoundTag t = entityData();
            if (customName.isBlank()) {
                t.remove("CustomName");
                setComponent(DataComponents.CUSTOM_NAME, Component.literal("Mannequin").withStyle(ChatFormatting.AQUA));
            } else {
                putText(t, "CustomName", customName);
                setComponent(DataComponents.CUSTOM_NAME, Component.literal("Mannequin: ").withStyle(ChatFormatting.AQUA).append(TextFormat.parse(customName)));
            }
            writeEntityData(t);
            showOk(customName.isBlank() ? Component.literal("Cleared CustomName") : TextFormat.parse(customName));
        }));
        ly += 21;

        // Description input + Set
        EditBox descBox = add(new EditBox(font, leftX, ly + 1, leftW - setW - 3, 16, Component.literal("Desc")));
        descBox.setMaxLength(128);
        descBox.setValue(descriptionText);
        descBox.setHint(Component.literal("Subtitle / description...").withStyle(ChatFormatting.DARK_GRAY));
        descBox.setResponder(v -> descriptionText = v);
        add(StyledButton.of(leftX + leftW - setW, ly, setW, 18, Component.literal("Desc"), () -> {
            CompoundTag t = entityData();
            if (descriptionText.isBlank()) {
                t.remove("description");
            } else {
                putText(t, "description", descriptionText);
                t.putBoolean("hide_description", false);
            }
            writeEntityData(t);
            showOk(Component.literal(descriptionText.isBlank() ? "Cleared description" : "Description updated"));
            rebuildWidgets();
        }));
        ly += 21;

        // Steal skin from a Player Head in inventory
        add(StyledButton.of(leftX, ly, leftW, 18, Component.literal("Copy Skin from Head..."), () -> {
            open(new InventoryPickerScreen(this, item -> {
                ResolvableProfile prof = item.get(DataComponents.PROFILE);
                if (prof == null) {
                    showError("Pick a Player Head with a skin profile");
                    return;
                }
                encodeProfile(prof).ifPresent(encoded -> {
                    CompoundTag t = entityData();
                    t.put("profile", encoded);
                    skinName = prof.name().orElse(skinName);
                    writeEntityData(t);
                    showOk(Component.literal("Copied skin from ").append(item.getHoverName()));
                });
            }));
        }));
        ly += 21;

        // Copy /summon & Run /summon buttons
        int halfL = (leftW - 3) / 2;
        add(StyledButton.of(leftX, ly, halfL, 18, Component.literal("Copy /summon"), () -> {
            if (minecraft != null) {
                minecraft.keyboardHandler.setClipboard(buildSummonCommand());
                showOk(Component.literal("Copied /summon command!"));
            }
        }));
        add(StyledButton.of(leftX + halfL + 3, ly, leftW - halfL - 3, 18, Component.literal("Summon Here"), () -> {
            if (minecraft != null && minecraft.getConnection() != null) {
                summonHere();
            }
        }));

        // ---------------- Right Column
        int rx = leftX + leftW + 10;
        int rw = Math.max(180, width - rx - 10);
        int ry = 30;

        // 3 Right Tabs
        String[] tabLabels = {"Properties", "Equipment", "Layers & Scale"};
        int tabW = (rw - 6) / 3;
        for (int i = 0; i < 3; i++) {
            int idx = i;
            int tx = rx + i * (tabW + 3);
            int tw = (i == 2) ? (rw - i * (tabW + 3)) : tabW;
            String lbl = (rightTab == i ? "[ " : "") + tabLabels[i] + (rightTab == i ? " ]" : "");
            add(StyledButton.of(tx, ry, tw, 18, Component.literal(lbl), () -> {
                rightTab = idx;
                rebuildWidgets();
            }));
        }
        ry += 22;

        if (rightTab == 0) {
            // Pose + Main Hand + Match Facing
            String curPose = tag.getStringOr("pose", "standing");
            int poseIdx = 0;
            for (int i = 0; i < POSES.length; i++) if (POSES[i].equals(curPose)) poseIdx = i;
            final int curPoseIdx = poseIdx;
            int third = (rw - 6) / 3;
            add(StyledButton.of(rx, ry, third, 18, Component.literal("Pose: " + POSE_LABELS[curPoseIdx]), () -> {
                CompoundTag t = entityData();
                String next = POSES[(curPoseIdx + 1) % POSES.length];
                if ("standing".equals(next)) t.remove("pose");
                else t.putString("pose", next);
                writeEntityData(t);
                rebuildWidgets();
            }));

            String curHand = tag.getStringOr("main_hand", "right");
            boolean isLeft = "left".equalsIgnoreCase(curHand);
            add(StyledButton.of(rx + third + 3, ry, third, 18, Component.literal("Hand: " + (isLeft ? "Left" : "Right")), () -> {
                CompoundTag t = entityData();
                if (isLeft) t.remove("main_hand");
                else t.putString("main_hand", "left");
                writeEntityData(t);
                rebuildWidgets();
            }));

            add(StyledButton.of(rx + (third + 3) * 2, ry, rw - (third + 3) * 2, 18, Component.literal("My Facing"), () -> {
                if (minecraft != null && minecraft.player != null) {
                    float yaw = Math.round(minecraft.player.getYRot() * 10.0f) / 10.0f;
                    float pitch = Math.round(minecraft.player.getXRot() * 10.0f) / 10.0f;
                    setRotation(yaw, pitch);
                    showOk(Component.literal("Rotation: " + yaw + ", " + pitch));
                    rebuildWidgets();
                }
            }));
            ry += 22;

            // Yaw & Pitch sliders
            float yaw = Math.clamp(getRotation(tag, 0), -180.0f, 180.0f);
            float pitch = Math.clamp(getRotation(tag, 1), -90.0f, 90.0f);
            int halfR = (rw - 4) / 2;
            add(new NumberSlider(rx, ry, halfR, 18, Component.literal("Yaw"), -180.0, 180.0, yaw, 0,
                    v -> setRotation((float) v, getRotation(entityData(), 1))));
            add(new NumberSlider(rx + halfR + 4, ry, rw - halfR - 4, 18, Component.literal("Pitch"), -90.0, 90.0, pitch, 0,
                    v -> setRotation(getRotation(entityData(), 0), (float) v)));
            ry += 22;

            // 2-Column Flag Toggles
            int colW = (rw - 4) / 2;
            int idx = 0;
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Immovable", tag.getBooleanOr("immovable", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("immovable", true);
                else t.remove("immovable");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Hide Description", tag.getBooleanOr("hide_description", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("hide_description", true);
                else t.remove("hide_description");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Name Visible", tag.getBooleanOr("CustomNameVisible", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("CustomNameVisible", true);
                else t.remove("CustomNameVisible");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Immortal (Res 127)", hasResistance(tag), this::setResistance);
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Invulnerable", tag.getBooleanOr("Invulnerable", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("Invulnerable", true);
                else t.remove("Invulnerable");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "No Gravity", tag.getBooleanOr("NoGravity", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("NoGravity", true);
                else t.remove("NoGravity");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Glowing", tag.getBooleanOr("Glowing", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("Glowing", true);
                else t.remove("Glowing");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Silent", tag.getBooleanOr("Silent", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("Silent", true);
                else t.remove("Silent");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, 14, 15, idx++, "Invisible", tag.getBooleanOr("Invisible", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("Invisible", true);
                else t.remove("Invisible");
                writeEntityData(t);
            });
            ry += ((idx + 1) / 2) * 15 + 12; // room for the palette's label
            add(GlowPalette.forTag(rx, ry, this::entityData, t -> {
                writeEntityData(t);
                rebuildWidgets();
            }));
            ry += 14;

            // 1-Click Presets
            int pw = (rw - 6) / 3;
            add(StyledButton.of(rx, ry, pw, 18, Component.literal("Statue Preset"), () -> applyPreset("standing", true, true, true, false)));
            add(StyledButton.of(rx + pw + 3, ry, pw, 18, Component.literal("Crouch Guard"), () -> applyPreset("crouching", true, true, true, false)));
            add(StyledButton.of(rx + (pw + 3) * 2, ry, rw - (pw + 3) * 2, 18, Component.literal("Flying Hero"), () -> applyPreset("fall_flying", true, true, true, true)));
        } else if (rightTab == 1) {
            // 6 Equipment Slots (2 rows of 3)
            int cellW = (rw - 8) / 3;
            for (int i = 0; i < 6; i++) {
                int r = i / 3;
                int c = i % 3;
                eqSlotX[i] = rx + c * (cellW + 4) + (cellW - 20) / 2;
                eqSlotY[i] = ry + r * 44 + 14;
            }
            int by = ry + 96;
            int halfR = (rw - 4) / 2;
            add(StyledButton.of(rx, by, halfR, 18, Component.literal("Copy My Gear"), () -> {
                if (minecraft == null || minecraft.player == null) return;
                CompoundTag t = entityData();
                CompoundTag eq = new CompoundTag();
                for (int i = 0; i < EQUIP_SLOTS.length; i++) {
                    ItemStack it = minecraft.player.getItemBySlot(EQUIP_SLOTS[i]);
                    if (!it.isEmpty()) eq.put(EQUIP_KEYS[i], ItemData.toTag(it.copyWithCount(1)));
                }
                if (eq.isEmpty()) t.remove("equipment");
                else t.put("equipment", eq);
                writeEntityData(t);
                showOk(Component.literal("Copied your equipped gear!"));
            }));
            add(StyledButton.of(rx + halfR + 4, by, rw - halfR - 4, 18, Component.literal("Clear All Gear"), () -> {
                CompoundTag t = entityData();
                t.remove("equipment");
                writeEntityData(t);
                showOk(Component.literal("Cleared equipment"));
            }));
        } else {
            // Layers & Scale
            double scale = Math.clamp(getScale(tag), 0.1, 16.0);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Scale (0.1 - 16)"), 0.1, 16.0, scale, 2, this::setScale));
            ry += 24;

            Set<String> hidden = hiddenLayers(tag);
            int colW = (rw - 4) / 2;
            for (int i = 0; i < MODEL_PARTS.length; i++) {
                PlayerModelPart part = MODEL_PARTS[i];
                boolean vis = !hidden.contains(part.getSerializedName());
                addToggleCell(rx, ry, colW, 16, 19, i, MODEL_PART_LABELS[i], vis, on -> setLayerVisible(part, on));
            }
            ry += ((MODEL_PARTS.length + 1) / 2) * 19 + 8;

            int halfR = (rw - 4) / 2;
            add(StyledButton.of(rx, ry, halfR, 18, Component.literal("All Layers ON"), () -> {
                CompoundTag t = entityData();
                t.remove("hidden_layers");
                writeEntityData(t);
                rebuildWidgets();
            }));
            add(StyledButton.of(rx + halfR + 4, ry, rw - halfR - 4, 18, Component.literal("Reset Scale (1.0)"), () -> {
                setScale(1.0);
                rebuildWidgets();
            }));
        }

        updatePreview();
        addFooter();
    }

    private void applyPreset(String pose, boolean immovable, boolean hideDesc, boolean immortal, boolean noGravity) {
        CompoundTag t = entityData();
        if ("standing".equals(pose)) t.remove("pose");
        else t.putString("pose", pose);
        t.putBoolean("immovable", immovable);
        t.putBoolean("hide_description", hideDesc);
        t.putBoolean("CustomNameVisible", true);
        if (noGravity) t.putBoolean("NoGravity", true);
        else t.remove("NoGravity");
        writeEntityData(t);
        setResistance(immortal);
        showOk(Component.literal("Applied preset"));
        rebuildWidgets();
    }

    private void addToggleCell(int rx, int ry, int colW, int h, int step, int index, String label,
                               boolean current, Consumer<Boolean> onChange) {
        int col = index % 2;
        int row = index / 2;
        add(new StyledToggle(rx + col * (colW + 4), ry + row * step, colW, h, Component.literal(label), current, onChange));
    }

    // ---------------------------------------------------------------- Rendering & Input

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        var style = StyleManager.get();

        // Live 3D Mannequin Preview
        style.panel(g, previewBoxX, previewBoxY, previewBoxW, previewBoxH);
        if (preview != null) {
            int scale = Math.max(24, Math.min(previewBoxW, previewBoxH) / 2 - 6);
            boolean dragged = draggingPreview || dragYaw != 0;
            int lookX = dragged ? (int) (previewBoxX + previewBoxW / 2.0 + dragYaw) : mouseX;
            int lookY = dragged ? (previewBoxY + previewBoxH / 2 - scale / 2) : mouseY;
            McCompat.entityFollowsMouse(g, previewBoxX, previewBoxY, previewBoxX + previewBoxW, previewBoxY + previewBoxH,
                    scale, 0.08f, lookX, lookY, preview);
        }
        g.text(font, Component.literal("Drag to rotate").withStyle(ChatFormatting.GRAY),
                previewBoxX + 4, previewBoxY + previewBoxH - 10, style.mutedColor());

        if (rightTab == 1) {
            for (int i = 0; i < 6; i++) {
                int sx = eqSlotX[i];
                int sy = eqSlotY[i];
                int lw = font.width(EQUIP_LABELS[i]);
                g.text(font, EQUIP_LABELS[i], sx + 10 - lw / 2, sy - 10, style.mutedColor());
                boolean hov = GuiUtil.inside(mouseX, mouseY, sx, sy, 20, 20);
                style.slot(g, sx, sy, 20, hov);
                ItemStack it = equipItem(i);
                if (!it.isEmpty()) {
                    g.item(it, sx + 2, sy + 2);
                    g.itemDecorations(font, it, sx + 2, sy + 2);
                }
                if (hov) {
                    List<Component> tip = new ArrayList<>();
                    tip.add(Component.literal(EQUIP_LABELS[i] + " Slot").withStyle(ChatFormatting.GOLD));
                    if (!it.isEmpty()) tip.add(it.getHoverName());
                    else tip.add(Component.literal("(Empty)").withStyle(ChatFormatting.GRAY));
                    tip.add(Component.literal("LClick: Pick from inventory | RClick: Clear").withStyle(ChatFormatting.GRAY));
                    g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
                }
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (GuiUtil.inside(event.x(), event.y(), previewBoxX, previewBoxY, previewBoxW, previewBoxH)) {
            draggingPreview = true;
            return true;
        }
        if (rightTab == 1) {
            for (int i = 0; i < 6; i++) {
                if (GuiUtil.inside(event.x(), event.y(), eqSlotX[i], eqSlotY[i], 20, 20)) {
                    int slotIdx = i;
                    if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                        setEquipItem(slotIdx, ItemStack.EMPTY);
                        showOk(Component.literal("Cleared " + EQUIP_LABELS[slotIdx]));
                    } else {
                        open(new InventoryPickerScreen(this, item -> {
                            setEquipItem(slotIdx, item);
                            showOk(Component.literal("Equipped ").append(item.getHoverName()));
                        }));
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (draggingPreview) {
            dragYaw += dx;
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        draggingPreview = false;
        return super.mouseReleased(event);
    }
}
