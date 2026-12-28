package infinityitemeditor.gui.screen;

import com.mojang.blaze3d.platform.InputConstants;
import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.core.ItemData;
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
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.cubemob.SulfurCube;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.component.SulfurCubeContent;
import net.minecraft.world.item.component.TypedEntityData;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * Full Sulfur Cube Editor: live 3D preview, all SulfurCube & Mob properties (Size, Baby, Age Locked,
 * Fuse, Pickup Timer, From Bucket, AI/Gravity/Silent/Invulnerable/Glowing/Persistent/NameVisible),
 * preset archetypes & skulls, Player Head username picker, registry item/block picker, and clickable
 * hotbar slots to place ANY custom item inside the Sulfur Cube.
 */
public class SulfurCubeScreen extends ItemEditScreen {
    private static final String[] ENTITY_FLAGS = {
            "NoAI", "NoGravity", "Silent", "Invulnerable", "Glowing", "PersistenceRequired", "CustomNameVisible"
    };
    private static final String[] ENTITY_FLAG_LABELS = {
            "No AI", "No Gravity", "Silent", "Invulnerable", "Glowing", "Persistent", "Name Visible"
    };

    private @Nullable SulfurCube preview;
    private double dragYaw;
    private boolean draggingPreview;
    private String headName = "";
    private int rightTab = 0; // 0 = Properties & Presets, 1 = Physics & Bounce

    private int previewBoxX, previewBoxY, previewBoxW, previewBoxH;
    private int contentSlotX, contentSlotY;
    private int hotbarX, hotbarY;

    public SulfurCubeScreen(Screen parent, EditSession session) {
        super(Component.translatable("gui.sulfurcube"), parent, session);
        showDummy = false;
        // If opened while holding any non-Sulfur-Cube item (e.g. a /hdb player head or custom block),
        // automatically wrap that held item inside a Sulfur Cube Spawn Egg!
        ItemStack cur = stack();
        if (!cur.isEmpty() && !cur.is(Items.SULFUR_CUBE_BUCKET) && !cur.is(Items.SULFUR_CUBE_SPAWN_EGG)) {
            ItemStack wrapped = new ItemStack(Items.SULFUR_CUBE_SPAWN_EGG);
            ItemStack copy = cur.copyWithCount(1);
            wrapped.set(DataComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(copy));
            CompoundTag eggTag = new CompoundTag();
            CompoundTag eq = new CompoundTag();
            eq.put("body", ItemData.toTag(copy));
            eggTag.put("equipment", eq);
            var withEd = ItemData.withEntityData(wrapped, EntityTypes.SULFUR_CUBE, eggTag);
            if (withEd.result().isPresent()) wrapped = withEd.result().get();
            apply(ItemStack.validateStrict(wrapped));
        }
    }

    private void ensureSpawnEgg(String reason) {
        if (isBucket()) {
            toggleBucketEgg();
            showOk(Component.literal("Switched to Spawn Egg (" + reason + ")"));
        }
    }

    // ---------------------------------------------------------------- Data helpers

    private boolean isBucket() {
        return stack().is(Items.SULFUR_CUBE_BUCKET);
    }

    private CompoundTag entityData() {
        if (isBucket()) {
            CustomData cd = stack().get(DataComponents.BUCKET_ENTITY_DATA);
            return cd != null ? cd.copyTag() : new CompoundTag();
        }
        TypedEntityData<EntityType<?>> ted = stack().get(DataComponents.ENTITY_DATA);
        return ted != null ? ted.copyTagWithoutId() : new CompoundTag();
    }

    private void writeEntityData(CompoundTag tag) {
        if (isBucket()) {
            setComponent(DataComponents.BUCKET_ENTITY_DATA, tag.isEmpty() ? null : CustomData.of(tag));
        } else {
            syncInvisNameplate(tag);
            apply(ItemData.withEntityData(stack(), ItemData.entityType(stack(), EntityTypes.SULFUR_CUBE), tag));
        }
        updatePreview();
    }

    /**
     * Vanilla hides nameplates on invisible living entities (LivingEntityRenderer.shouldShowName checks !isInvisibleTo),
     * whereas ArmorStandRenderer.shouldShowName only checks isCustomNameVisible().
     * When a Sulfur Cube has both Invisibility and CustomNameVisible, attach a Marker invisible ArmorStand passenger
     * carrying its CustomName so the nameplate stays visible to all players.
     */
    private void syncInvisNameplate(CompoundTag tag) {
        ListTag passengers = tag.get("Passengers") instanceof ListTag l ? l.copy() : new ListTag();
        passengers.removeIf(el -> {
            if (!(el instanceof CompoundTag c)) return false;
            if (c.get("Tags") instanceof ListTag tags) {
                for (int i = 0; i < tags.size(); i++) {
                    if ("iie_invis_nameplate".equals(tags.getStringOr(i, ""))) return true;
                }
            }
            return false;
        });

        boolean wantPlate = hasInvisEffect(tag) && tag.getBooleanOr("CustomNameVisible", false);
        if (wantPlate) {
            Tag nameTag = tag.get("CustomName");
            if (nameTag == null) {
                Component itemName = stack().get(DataComponents.CUSTOM_NAME);
                if (itemName != null) {
                    nameTag = ComponentSerialization.CODEC.encodeStart(ItemData.ops(), itemName).result().orElse(null);
                }
            }
            if (nameTag != null) {
                CompoundTag plate = new CompoundTag();
                plate.putString("id", "minecraft:armor_stand");
                plate.putBoolean("Marker", true);
                plate.putBoolean("Invisible", true);
                plate.putBoolean("Invulnerable", true);
                plate.putBoolean("NoGravity", true);
                plate.putBoolean("Silent", true);
                plate.putBoolean("Small", true);
                plate.putBoolean("CustomNameVisible", true);
                plate.put("CustomName", nameTag.copy());
                ListTag tags = new ListTag();
                tags.add(StringTag.valueOf("iie_invis_nameplate"));
                plate.put("Tags", tags);
                passengers.add(plate);
            }
        }

        if (passengers.isEmpty()) tag.remove("Passengers");
        else tag.put("Passengers", passengers);
    }

    private ItemStack containedItem() {
        SulfurCubeContent content = stack().get(DataComponents.SULFUR_CUBE_CONTENT);
        if (content != null) {
            ItemStack created = content.absorbedBlockItemStack().create();
            if (!created.isEmpty()) return created;
        }
        Tag body = entityData().getCompoundOrEmpty("equipment").get("body");
        if (body != null) {
            return ItemData.fromTag(body).result().orElse(ItemStack.EMPTY);
        }
        return ItemStack.EMPTY;
    }

    private void setContainedItem(ItemStack item) {
        ItemStack copy = item == null || item.isEmpty() ? ItemStack.EMPTY : item.copyWithCount(1);
        if (copy.isEmpty()) {
            setComponent(DataComponents.SULFUR_CUBE_CONTENT, null);
        } else {
            setComponent(DataComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(copy));
        }
        // On spawn eggs, also sync equipment.body in entity_data so both spawn egg & bucket render identically.
        if (!isBucket()) {
            CompoundTag tag = entityData();
            CompoundTag eq = tag.getCompoundOrEmpty("equipment");
            if (copy.isEmpty()) eq.remove("body");
            else eq.put("body", ItemData.toTag(copy));
            if (eq.isEmpty()) tag.remove("equipment");
            else tag.put("equipment", eq);
            writeEntityData(tag);
        } else {
            updatePreview();
        }
    }

    private void toggleBucketEgg() {
        CompoundTag oldTag = entityData();
        ItemStack item = containedItem();
        Item target = isBucket() ? Items.SULFUR_CUBE_SPAWN_EGG : Items.SULFUR_CUBE_BUCKET;
        var res = ItemData.withItem(stack(), target);
        if (res.result().isEmpty()) {
            showError("Could not convert item");
            return;
        }
        ItemStack next = res.result().get();
        if (target == Items.SULFUR_CUBE_BUCKET) {
            next.remove(DataComponents.ENTITY_DATA);
            CompoundTag bucketTag = oldTag.copy();
            bucketTag.remove("equipment");
            if (!bucketTag.isEmpty()) next.set(DataComponents.BUCKET_ENTITY_DATA, CustomData.of(bucketTag));
            if (!item.isEmpty()) next.set(DataComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(item));
            else next.remove(DataComponents.SULFUR_CUBE_CONTENT);
        } else {
            next.remove(DataComponents.BUCKET_ENTITY_DATA);
            CompoundTag eggTag = oldTag.copy();
            if (!item.isEmpty()) {
                CompoundTag eq = eggTag.getCompoundOrEmpty("equipment");
                eq.put("body", ItemData.toTag(item));
                eggTag.put("equipment", eq);
                next.set(DataComponents.SULFUR_CUBE_CONTENT, SulfurCubeContent.ofNonEmpty(item));
            }
            var withEd = ItemData.withEntityData(next, EntityTypes.SULFUR_CUBE, eggTag);
            if (withEd.result().isPresent()) next = withEd.result().get();
        }
        apply(ItemData.validate(next));
        rebuildWidgets();
    }

    private boolean hasInvisEffect(CompoundTag tag) {
        if (!(tag.get("active_effects") instanceof ListTag list)) return false;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag eff = list.getCompoundOrEmpty(i);
            String id = eff.getStringOr("id", "");
            if (id.equals("minecraft:invisibility") || id.equals("invisibility")) return true;
        }
        return false;
    }

    private void setInvisEffect(boolean on) {
        if (on && isBucket()) ensureSpawnEgg("required for Invisibility");
        CompoundTag tag = entityData();
        ListTag list = tag.get("active_effects") instanceof ListTag l ? l.copy() : new ListTag();
        list.removeIf(el -> el instanceof CompoundTag c &&
                (c.getStringOr("id", "").equals("minecraft:invisibility") || c.getStringOr("id", "").equals("invisibility")));
        if (on) {
            CompoundTag invis = new CompoundTag();
            invis.putString("id", "minecraft:invisibility");
            invis.putInt("duration", -1);
            invis.putByte("amplifier", (byte) 0);
            invis.putBoolean("ambient", false);
            invis.putBoolean("show_particles", false);
            invis.putBoolean("show_icon", false);
            list.add(invis);
        }
        if (list.isEmpty()) tag.remove("active_effects");
        else tag.put("active_effects", list);
        writeEntityData(tag);
    }

    private double getAttr(CompoundTag tag, String attrId, double fallback) {
        if (!(tag.get("attributes") instanceof ListTag list)) return fallback;
        String shortId = attrId.startsWith("minecraft:") ? attrId.substring(10) : attrId;
        for (int i = 0; i < list.size(); i++) {
            CompoundTag e = list.getCompoundOrEmpty(i);
            String id = e.getStringOr("id", "");
            if (id.equals(attrId) || id.equals(shortId)) {
                return e.getDoubleOr("base", fallback);
            }
        }
        return fallback;
    }

    private void setAttr(String attrId, double value, double defaultVal) {
        if (Math.abs(value - defaultVal) > 1e-4 && isBucket()) {
            ensureSpawnEgg("required for Attributes");
        }
        CompoundTag tag = entityData();
        ListTag list = tag.get("attributes") instanceof ListTag l ? l.copy() : new ListTag();
        String shortId = attrId.startsWith("minecraft:") ? attrId.substring(10) : attrId;
        list.removeIf(el -> el instanceof CompoundTag c &&
                (c.getStringOr("id", "").equals(attrId) || c.getStringOr("id", "").equals(shortId)));
        if (Math.abs(value - defaultVal) > 1e-4) {
            CompoundTag entry = new CompoundTag();
            entry.putString("id", attrId);
            entry.putDouble("base", Math.round(value * 1000.0) / 1000.0);
            list.add(entry);
        }
        if (list.isEmpty()) tag.remove("attributes");
        else tag.put("attributes", list);
        writeEntityData(tag);
    }

    private void applyPhysicsPreset(String name, double jump, double gravity, double speed, double scale, double kbRes) {
        if (isBucket()) ensureSpawnEgg("required for Attributes");
        CompoundTag tag = entityData();
        ListTag list = new ListTag();
        addAttrEntry(list, "minecraft:jump_strength", jump);
        addAttrEntry(list, "minecraft:gravity", gravity);
        addAttrEntry(list, "minecraft:movement_speed", speed);
        if (Math.abs(scale - 1.0) > 1e-4) addAttrEntry(list, "minecraft:scale", scale);
        if (kbRes > 1e-4) addAttrEntry(list, "minecraft:knockback_resistance", kbRes);
        tag.put("attributes", list);
        writeEntityData(tag);
        showOk(Component.literal("Applied preset: " + name));
        rebuildWidgets();
    }

    private static void addAttrEntry(ListTag list, String id, double base) {
        CompoundTag entry = new CompoundTag();
        entry.putString("id", id);
        entry.putDouble("base", base);
        list.add(entry);
    }

    private void updatePreview() {
        if (minecraft == null || minecraft.level == null) {
            preview = null;
            return;
        }
        try {
            SulfurCube cube = new SulfurCube(EntityTypes.SULFUR_CUBE, minecraft.level);
            cube.setId(-1_000_002);
            CompoundTag tag = entityData();
            int size = Math.clamp(tag.getIntOr("Size", 1), 0, 127);
            cube.setSize(Math.min(size, 3), false);
            cube.setBaby(tag.getIntOr("age", 0) < 0);
            cube.setGlowingTag(tag.getBooleanOr("Glowing", false));
            cube.setInvisible(hasInvisEffect(tag));
            cube.setItemSlot(EquipmentSlot.BODY, containedItem());
            preview = cube;
        } catch (RuntimeException e) {
            InfinityItemEditor.LOGGER.debug("SulfurCube preview failed", e);
            preview = null;
        }
    }

    // ---------------------------------------------------------------- Layout

    @Override
    protected void init() {
        int leftX = 10;
        int leftW = Math.min(156, Math.max(126, width / 3 - 10));
        previewBoxX = leftX;
        previewBoxY = 30;
        previewBoxW = leftW;
        previewBoxH = Math.max(76, Math.min(118, height - 196));

        int ly = previewBoxY + previewBoxH + 8;
        contentSlotX = leftX;
        contentSlotY = ly;

        int btnX = leftX + 24;
        int btnW = (leftW - 26) / 2;
        add(StyledButton.of(btnX, ly + 1, btnW, 18, Component.literal("Edit Item"), () -> {
            ItemStack cur = containedItem();
            if (cur.isEmpty()) cur = new ItemStack(Items.PLAYER_HEAD);
            open(new MainScreen(this, EditSession.nested(cur, this::setContainedItem)));
        }));
        add(StyledButton.of(btnX + btnW + 2, ly + 1, leftW - 26 - btnW, 18, Component.literal("Clear"), () -> {
            setContainedItem(ItemStack.EMPTY);
            showOk(Component.literal("Cleared Sulfur Cube content"));
        }));
        ly += 24;

        add(StyledButton.of(leftX, ly, leftW, 18, Component.literal("Pick from Inventory..."), () -> {
            open(new InventoryPickerScreen(this, item -> {
                setContainedItem(item);
                showOk(Component.literal("Put ").append(item.getHoverName()).append(" inside!"));
            }));
        }));
        ly += 21;

        add(StyledButton.of(leftX, ly, leftW, 18, Component.literal("Pick Any Block / Item..."), () -> {
            String curId = containedItem().isEmpty() ? "minecraft:tnt"
                    : BuiltInRegistries.ITEM.getKey(containedItem().getItem()).toString();
            open(new IdPickerScreen(this, IdPickerScreen.source("item"), curId, id -> {
                ItemData.itemById(id).ifPresent(item -> setContainedItem(new ItemStack(item)));
            }));
        }));
        ly += 21;

        // Player Head username quick setter
        int headBtnW = 54;
        EditBox headBox = add(new EditBox(font, leftX, ly + 1, leftW - headBtnW - 3, 16, Component.literal("Player Head")));
        headBox.setMaxLength(16);
        headBox.setValue(headName);
        headBox.setHint(Component.literal("Head username...").withStyle(ChatFormatting.DARK_GRAY));
        headBox.setResponder(v -> headName = v.trim());
        add(StyledButton.of(leftX + leftW - headBtnW, ly, headBtnW, 18, Component.literal("Set Head"), () -> {
            if (!headName.matches("[A-Za-z0-9_]{1,16}")) {
                showError("Enter a 1-16 char username");
                return;
            }
            ItemStack head = new ItemStack(Items.PLAYER_HEAD);
            head.set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(headName));
            setContainedItem(head);
            showOk(Component.literal("Placed " + headName + "'s head inside!"));
        }));
        ly += 22;

        // Bucket <-> Spawn Egg converter
        add(StyledButton.of(leftX, ly, leftW, 18,
                Component.literal(isBucket() ? "Mode: Bucket (to Egg)" : "Mode: Spawn Egg (to Bucket)"),
                this::toggleBucketEgg));

        // ---------------- Right Area: Sub-tabs (Properties | Physics & Bounce) ----------------
        int rx = leftX + leftW + 12;
        int rw = width - rx - 10;
        int ry = 30;
        CompoundTag tag = entityData();

        int tabW = (rw - 4) / 2;
        add(StyledButton.of(rx, ry, tabW, 17, Component.literal("Properties & Presets"), () -> {
            rightTab = 0;
            rebuildWidgets();
        }).selected(rightTab == 0));
        add(StyledButton.of(rx + tabW + 4, ry, rw - tabW - 4, 17, Component.literal("Physics & Bounce"), () -> {
            rightTab = 1;
            rebuildWidgets();
        }).selected(rightTab == 1));
        ry += 21;

        if (rightTab == 0) {
            // Sliders: Size, Fuse, Pickup Timer
            int sizeVal = Math.clamp(tag.getIntOr("Size", 1), 0, 32);
            boolean noKids = tag.contains("Size") && tag.getIntOr("Size", 1) == 0;
            if (noKids) {
                double scaleVal = Math.clamp(getAttr(tag, "minecraft:scale", 1.0), 0.2, 16.0);
                add(new NumberSlider(rx, ry, rw, 18, Component.literal("Scale (No Kids, max 16)"), 0.2, 16.0, scaleVal, 1,
                        v -> setAttr("minecraft:scale", v, 1.0)));
            } else {
                add(new NumberSlider(rx, ry, rw, 18, Component.literal("Size"), 0, 32, sizeVal, 1, v -> {
                    int n = (int) Math.round(v);
                    if (n != 1 && isBucket()) ensureSpawnEgg("required for Size");
                    CompoundTag t = entityData();
                    if (n == 1) t.remove("Size");
                    else t.putInt("Size", n);
                    writeEntityData(t);
                }));
            }
            ry += 21;

            int halfW = (rw - 4) / 2;
            int fuseVal = Math.clamp(tag.getIntOr("fuse", -1), -1, 200);
            add(new NumberSlider(rx, ry, halfW, 18, Component.literal("Fuse (-1=off)"), -1, 200, fuseVal, 1, v -> {
                int n = (int) Math.round(v);
                if (n >= 0 && isBucket()) ensureSpawnEgg("required for Fuse");
                CompoundTag t = entityData();
                if (n < 0) t.remove("fuse");
                else t.putInt("fuse", n);
                writeEntityData(t);
            }));

            int pickupVal = Math.clamp(tag.getIntOr("pickup_timer", 0), 0, 200);
            add(new NumberSlider(rx + halfW + 4, ry, rw - halfW - 4, 18, Component.literal("Pickup Delay"), 0, 200, pickupVal, 1, v -> {
                CompoundTag t = entityData();
                int n = (int) Math.round(v);
                if (n <= 0) t.remove("pickup_timer");
                else t.putInt("pickup_timer", n);
                writeEntityData(t);
            }));
            ry += 22;

            int colW = (rw - 4) / 2;
            int toggleH = 13;
            int toggleStep = 14;

            int idx = 0;
            addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, "Invisible Cube", hasInvisEffect(tag), this::setInvisEffect);
            addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, "No Kids (No Split)", tag.contains("Size") && tag.getIntOr("Size", 1) == 0, on -> {
                if (on) {
                    if (isBucket()) ensureSpawnEgg("required for No Kids");
                    CompoundTag t = entityData();
                    int prevSize = t.getIntOr("Size", 1);
                    t.putInt("Size", 0);
                    writeEntityData(t);
                    if (prevSize > 0 && Math.abs(getAttr(entityData(), "minecraft:scale", 1.0) - 1.0) < 1e-4) {
                        setAttr("minecraft:scale", Math.min(16.0, prevSize + 1.0), 1.0);
                    }
                    showOk(Component.literal("No Kids ON: Size=0 (use Scale for giant cubes!)"));
                } else {
                    CompoundTag t = entityData();
                    t.remove("Size");
                    writeEntityData(t);
                }
                rebuildWidgets();
            });
            addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, "Baby", tag.getIntOr("age", 0) < 0, on -> {
                CompoundTag t = entityData();
                if (on) t.putInt("age", -24000);
                else t.remove("age");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, "Age Locked", tag.getBooleanOr("age_locked", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("age_locked", true);
                else t.remove("age_locked");
                writeEntityData(t);
            });
            addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, "From Bucket", tag.getBooleanOr("from_bucket", false), on -> {
                CompoundTag t = entityData();
                if (on) t.putBoolean("from_bucket", true);
                else t.remove("from_bucket");
                writeEntityData(t);
            });
            for (int i = 0; i < ENTITY_FLAGS.length; i++) {
                String key = ENTITY_FLAGS[i];
                String label = ENTITY_FLAG_LABELS[i];
                addToggleCell(rx, ry, colW, toggleH, toggleStep, idx++, label, tag.getBooleanOr(key, false), on -> {
                    CompoundTag t = entityData();
                    if (on) t.putBoolean(key, true);
                    else t.remove(key);
                    writeEntityData(t);
                });
            }
            ry += ((idx + 1) / 2) * toggleStep + 12; // room for the palette's label
            add(GlowPalette.forTag(rx, ry, this::entityData, t -> {
                // A bucket has no team: the color needs the spawn egg.
                if (isBucket()) ensureSpawnEgg("required for Glow Color");
                writeEntityData(t);
                rebuildWidgets();
            }));
            ry += 14;

            // 1-Click Archetype & Skull Presets (2 rows of 5)
            String[] presetLabels = {"Empty", "TNT", "Magma", "Slime", "Honey", "Blue Ice", "Glowstone", "Obsidian", "Dragon", "Wither"};
            Item[] presetItems = {
                    Items.AIR, Items.TNT, Items.MAGMA_BLOCK, Items.SLIME_BLOCK, Items.HONEY_BLOCK,
                    Items.BLUE_ICE, Items.GLOWSTONE, Items.OBSIDIAN, Items.DRAGON_HEAD, Items.WITHER_SKELETON_SKULL
            };
            int pCols = 5;
            int pW = (rw - (pCols - 1) * 2) / pCols;
            for (int i = 0; i < presetLabels.length; i++) {
                int pr = i / pCols;
                int pc = i % pCols;
                Item presetItem = presetItems[i];
                String lbl = presetLabels[i];
                add(StyledButton.of(rx + pc * (pW + 2), ry + pr * 18, pW, 16, Component.literal(lbl), () -> {
                    setContainedItem(presetItem == Items.AIR ? ItemStack.EMPTY : new ItemStack(presetItem));
                    showOk(Component.literal("Content: " + lbl));
                }));
            }
            ry += 40;
        } else {
            // Physics & Bounce Attributes (works with ANY contained item — including Player Heads!)
            double jump = Math.clamp(getAttr(tag, "minecraft:jump_strength", 0.42), 0.0, 5.0);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Jump Strength"), 0.0, 5.0, jump, 2,
                    v -> setAttr("minecraft:jump_strength", v, 0.42)));
            ry += 22;

            double grav = Math.clamp(getAttr(tag, "minecraft:gravity", 0.08), 0.005, 0.30);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Gravity (lower = moon)"), 0.005, 0.30, grav, 3,
                    v -> setAttr("minecraft:gravity", v, 0.08)));
            ry += 22;

            double speed = Math.clamp(getAttr(tag, "minecraft:movement_speed", 0.30), 0.0, 2.0);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Move Speed"), 0.0, 2.0, speed, 2,
                    v -> setAttr("minecraft:movement_speed", v, 0.30)));
            ry += 22;

            double scale = Math.clamp(getAttr(tag, "minecraft:scale", 1.0), 0.2, 16.0);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Scale (max 16)"), 0.2, 16.0, scale, 1,
                    v -> setAttr("minecraft:scale", v, 1.0)));
            ry += 22;

            double kbRes = Math.clamp(getAttr(tag, "minecraft:knockback_resistance", 0.0), 0.0, 1.0);
            add(new NumberSlider(rx, ry, rw, 18, Component.literal("Knockback Resistance"), 0.0, 1.0, kbRes, 2,
                    v -> setAttr("minecraft:knockback_resistance", v, 0.0)));
            ry += 26;

            // 1-Click Physics Presets
            int pw = (rw - 4) / 2;
            add(StyledButton.of(rx, ry, pw, 18, Component.literal("Ultra Bouncy"),
                    () -> applyPhysicsPreset("Ultra Bouncy", 2.2, 0.025, 0.55, 1.0, 0.0)));
            add(StyledButton.of(rx + pw + 4, ry, rw - pw - 4, 18, Component.literal("Moon Float"),
                    () -> applyPhysicsPreset("Moon Float", 1.4, 0.01, 0.40, 1.0, 0.0)));
            ry += 22;

            add(StyledButton.of(rx, ry, pw, 18, Component.literal("Turbo Rocket"),
                    () -> applyPhysicsPreset("Turbo Rocket", 4.0, 0.03, 1.20, 1.0, 0.0)));
            add(StyledButton.of(rx + pw + 4, ry, rw - pw - 4, 18, Component.literal("Reset Physics"), () -> {
                CompoundTag t = entityData();
                t.remove("attributes");
                writeEntityData(t);
                showOk(Component.literal("Reset physics to vanilla"));
                rebuildWidgets();
            }));
            ry += 24;
        }

        // Hotbar slots at bottom-right so you can click ANY item in your hotbar to put it inside!
        hotbarX = rx + Math.max(0, (rw - 9 * 18) / 2);
        hotbarY = Math.min(height - 46, Math.max(ry + 10, height - 52));

        updatePreview();
        addFooter();
    }

    private void addToggleCell(int rx, int ry, int colW, int h, int step, int index, String label,
                               boolean current, java.util.function.Consumer<Boolean> onChange) {
        int col = index % 2;
        int row = index / 2;
        add(new StyledToggle(rx + col * (colW + 4), ry + row * step, colW, h, Component.literal(label), current, onChange));
    }

    // ---------------------------------------------------------------- Rendering & Input

    @Override
    protected void extractContentAbove(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractContentAbove(g, mouseX, mouseY, partialTick);
        var style = StyleManager.get();

        // 3D Sulfur Cube Preview
        style.panel(g, previewBoxX, previewBoxY, previewBoxW, previewBoxH);
        if (preview != null) {
            int scale = Math.max(24, Math.min(previewBoxW, previewBoxH) / 2 - 4);
            boolean dragged = draggingPreview || dragYaw != 0;
            int lookX = dragged ? (int) (previewBoxX + previewBoxW / 2.0 + dragYaw) : mouseX;
            int lookY = dragged ? (previewBoxY + previewBoxH / 2 - scale / 2) : mouseY;
            McCompat.entityFollowsMouse(g, previewBoxX, previewBoxY, previewBoxX + previewBoxW, previewBoxY + previewBoxH,
                    scale, 0.1f, lookX, lookY, preview);
        }
        g.text(font, Component.literal("Drag to rotate").withStyle(ChatFormatting.GRAY),
                previewBoxX + 4, previewBoxY + previewBoxH - 10, style.mutedColor());

        // Contained Item Slot
        ItemStack contained = containedItem();
        boolean slotHov = GuiUtil.inside(mouseX, mouseY, contentSlotX, contentSlotY, 20, 20);
        style.slot(g, contentSlotX, contentSlotY, 20, slotHov);
        if (!contained.isEmpty()) {
            g.item(contained, contentSlotX + 2, contentSlotY + 2);
            g.itemDecorations(font, contained, contentSlotX + 2, contentSlotY + 2);
        }

        // Hotbar Picker
        g.text(font, Component.literal("Click a hotbar item to put inside Sulfur Cube:").withStyle(ChatFormatting.GRAY),
                hotbarX, hotbarY - 10, style.mutedColor());
        ItemStack hoveredHotbar = ItemStack.EMPTY;
        if (minecraft.player != null) {
            for (int i = 0; i < 9; i++) {
                int sx = hotbarX + i * 18;
                boolean over = GuiUtil.inside(mouseX, mouseY, sx, hotbarY, 18, 18);
                style.slot(g, sx, hotbarY, 18, over);
                ItemStack it = minecraft.player.getInventory().getItem(i);
                if (!it.isEmpty()) {
                    g.item(it, sx + 1, hotbarY + 1);
                    g.itemDecorations(font, it, sx + 1, hotbarY + 1);
                    if (over) hoveredHotbar = it;
                }
            }
        }

        if (slotHov) {
            List<Component> tip = new ArrayList<>();
            tip.add(Component.literal("Contained Item").withStyle(ChatFormatting.GOLD));
            if (!contained.isEmpty()) tip.add(contained.getHoverName());
            else tip.add(Component.literal("(Empty)").withStyle(ChatFormatting.GRAY));
            tip.add(Component.literal("Left-click: pick from inventory | Right-click: clear").withStyle(ChatFormatting.GRAY));
            g.setComponentTooltipForNextFrame(font, tip, mouseX, mouseY);
        } else if (!hoveredHotbar.isEmpty()) {
            g.setTooltipForNextFrame(font, hoveredHotbar, mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (GuiUtil.inside(event.x(), event.y(), previewBoxX, previewBoxY, previewBoxW, previewBoxH)) {
            draggingPreview = true;
            return true;
        }
        if (GuiUtil.inside(event.x(), event.y(), contentSlotX, contentSlotY, 20, 20)) {
            if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                setContainedItem(ItemStack.EMPTY);
                showOk(Component.literal("Cleared content"));
            } else {
                open(new InventoryPickerScreen(this, item -> {
                    setContainedItem(item);
                    showOk(Component.literal("Put ").append(item.getHoverName()).append(" inside!"));
                }));
            }
            return true;
        }
        if (minecraft.player != null) {
            for (int i = 0; i < 9; i++) {
                int sx = hotbarX + i * 18;
                if (GuiUtil.inside(event.x(), event.y(), sx, hotbarY, 18, 18)) {
                    ItemStack it = minecraft.player.getInventory().getItem(i);
                    if (!it.isEmpty()) {
                        setContainedItem(it);
                        showOk(Component.literal("Put ").append(it.getHoverName()).append(" inside!"));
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
