package infinityitemeditor.gui;

import infinityitemeditor.InfinityItemEditor;
import infinityitemeditor.config.Config;
import infinityitemeditor.core.ItemData;
import infinityitemeditor.gui.style.StyleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.equipment.Equippable;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

/**
 * The 3D view beside every item editor. Auto mode shows the entity the item places (mobs from
 * spawn eggs and buckets with their variants, paintings, boats, minecarts...), armor on an armor
 * stand, and any other item as itself; the A/I/S button switches to item-only or armor stand. It spins on its own; drag the model to turn it,
 * drag the title bar to move the panel, and click "–" to fold it away.
 */
public final class DummyPreview {
    private static final int W = 78, H = 118, TITLE = 12;

    private @Nullable ItemStack builtFor;
    private @Nullable Entity entity;
    private float yaw = 200f, pitch = -8f;
    private long lastDrag, lastFrame;
    private boolean movingPanel, turningModel;
    private double grabX, grabY;

    private static int width(boolean collapsed) {
        return collapsed ? 46 : W;
    }

    private static int height(boolean collapsed) {
        return collapsed ? TITLE : H;
    }

    /** A fixed place a screen gives the panel in its own layout; it can't be dragged away from there. */
    private boolean docked;
    private int dockX, dockY;

    public void dock(int x, int y) {
        docked = true;
        dockX = x;
        dockY = y;
    }

    /** The size of the open panel, for a screen that docks it. */
    public static int panelWidth() {
        return W;
    }

    public static int panelHeight() {
        return H;
    }

    private int x(int screenW) {
        if (docked) return dockX;
        Config c = Config.get();
        int w = width(c.dummyCollapsed);
        int x = c.dummyX < 0 ? screenW - w - 6 : c.dummyX;
        return Math.max(0, Math.min(screenW - w, x));
    }

    private int y(int screenH) {
        if (docked) return dockY;
        Config c = Config.get();
        int h = height(c.dummyCollapsed);
        int y = c.dummyY < 0 ? 22 : c.dummyY;
        return Math.max(0, Math.min(screenH - h, y));
    }

    public void draw(GuiGraphicsExtractor g, Font font, int screenW, int screenH, ItemStack stack, int mouseX, int mouseY) {
        Config c = Config.get();
        boolean collapsed = c.dummyCollapsed;
        int x = x(screenW), y = y(screenH), w = width(collapsed), h = height(collapsed);
        var style = StyleManager.get();
        style.panel(g, x, y, w, h);
        g.fill(x + 1, y + 1, x + w - 1, y + TITLE, 0x60000000);
        g.text(font, Component.translatable("gui.dummy.title"), x + 4, y + 2, 0xFFFFFFFF);
        boolean overToggle = GuiUtil.inside(mouseX, mouseY, x + w - 11, y, 11, TITLE);
        g.text(font, collapsed ? "+" : "–", x + w - 9, y + 2, overToggle ? 0xFFFFFF55 : 0xFFA0A0A0);
        if (collapsed) return;
        // View mode: A(uto) / I(tem) / S(tand).
        boolean overMode = GuiUtil.inside(mouseX, mouseY, x + w - 23, y, 11, TITLE);
        g.text(font, MODES[mode()], x + w - 21, y + 2, overMode ? 0xFFFFFF55 : 0xFF55FFFF);
        if (overMode) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.dummy.mode." + mode()), mouseX, mouseY);
        }

        long now = net.minecraft.util.Util.getMillis();
        // Heads stay put: turning them leaves them facing the wrong way.
        if (lastFrame != 0 && !turningModel && now - lastDrag > 2500 && !stack.is(net.minecraft.world.item.Items.PLAYER_HEAD)) yaw += (now - lastFrame) * 0.05f;
        lastFrame = now;

        Entity e = entityFor(stack);
        int bx0 = x + 2, by0 = y + TITLE + 1, bx1 = x + w - 2, by1 = y + h - 2;
        if (e == null) {
            g.centeredText(font, Component.literal("?"), (bx0 + bx1) / 2, (by0 + by1) / 2 - 4, style.mutedColor());
            return;
        }
        try {
            drawEntity(g, e, bx0, by0, bx1, by1);
        } catch (RuntimeException ex) {
            InfinityItemEditor.LOGGER.debug("Dummy preview failed", ex);
            entity = null;
        }
        if (GuiUtil.inside(mouseX, mouseY, bx0, by0, bx1 - bx0, by1 - by0) && !turningModel) {
            g.setTooltipForNextFrame(font, Component.translatable("gui.dummy.tooltip"), mouseX, mouseY);
        }
    }

    private static final String[] MODES = {"A", "I", "S"};

    private static int mode() {
        return Math.floorMod(Config.get().dummyMode, MODES.length);
    }

    private void drawEntity(GuiGraphicsExtractor g, Entity e, int x0, int y0, int x1, int y1) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super Entity, ?> renderer = dispatcher.getRenderer(e);
        EntityRenderState state = renderer.createRenderState(e, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        state.nameTag = null;
        state.leashStates = null;
        boolean living = state instanceof LivingEntityRenderState;
        if (state instanceof LivingEntityRenderState l) {
            l.bodyRot = yaw;
            l.yRot = 0;
            l.xRot = 0;
            if (l.pose == Pose.FALL_FLYING) l.pose = Pose.STANDING;
            l.boundingBoxWidth = l.boundingBoxWidth / l.scale;
            l.boundingBoxHeight = l.boundingBoxHeight / l.scale;
            l.scale = 1.0F;
        }
        float bbH = Math.max(0.3f, state.boundingBoxHeight), bbW = Math.max(0.3f, state.boundingBoxWidth);
        if (state instanceof net.minecraft.client.renderer.entity.state.ItemEntityRenderState item) {
            // Still and centered: no bobbing or own spin, the panel turns it. The item model is
            // about half a block, bigger than the entity's 0.25 box.
            item.ageInTicks = 0;
            item.bobOffset = 0;
            bbH = 0.75f;
            bbW = 0.6f;
        }
        int size = (int) Math.max(4, Math.min((y1 - y0 - 10) / bbH, (x1 - x0 - 6) / (bbW * 1.5f)));
        Quaternionf tilt = new Quaternionf().rotateX(pitch * (float) (Math.PI / 180.0));
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(tilt);
        // Mobs turn their body; other entities (items, boats, paintings...) turn as a whole.
        if (!living) rotation.rotateY(yaw * (float) (Math.PI / 180.0));
        Vector3f translation = new Vector3f(0.0F, bbH / 2.0F + 0.0625F, 0.0F);
        g.entity(state, size, translation, rotation, tilt, x0, y0, x1, y1);
    }

    private int builtMode = -1;

    /** The dummy for the stack, rebuilt only when the stack (or the view mode) changes. */
    private @Nullable Entity entityFor(ItemStack stack) {
        if (builtFor != null && builtMode == mode() && ItemStack.matches(builtFor, stack) && entity != null) return entity;
        builtFor = stack.copy();
        builtMode = mode();
        entity = build(stack, builtMode);
        return entity;
    }

    private static @Nullable Entity build(ItemStack stack, int mode) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || stack.isEmpty()) return null;
        try {
            if (mode == 1) return itemEntity(stack);
            if (mode == 2) return stand(stack);
            // Auto: the entity the item places, armor on the stand, anything else as itself.
            Entity placed = placedEntity(stack);
            if (placed != null) return placed;
            Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
            if (equippable != null && equippable.slot().getType() == EquipmentSlot.Type.HUMANOID_ARMOR) return stand(stack);
            return itemEntity(stack);
        } catch (RuntimeException e) {
            InfinityItemEditor.LOGGER.debug("Dummy preview entity failed", e);
            try {
                return itemEntity(stack);
            } catch (RuntimeException again) {
                return null;
            }
        }
    }

    /** The item on its own, as a dropped item the panel turns. */
    private static Entity itemEntity(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.item.ItemEntity item = new net.minecraft.world.entity.item.ItemEntity(mc.level, 0, 0, 0, stack.copyWithCount(1));
        item.setId(-1_000_103);
        return item;
    }

    /** An armor stand wearing or holding the item. */
    private static Entity stand(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        ArmorStand stand = new ArmorStand(EntityTypes.ARMOR_STAND, mc.level);
        // A preview entity is never added to the level, so it has no ID; rendering held items asks for one.
        stand.setId(-1_000_102);
        stand.setShowArms(true);
        stand.setNoBasePlate(false);
        stand.setItemSlot(slotFor(stack), stack.copy());
        return stand;
    }

    /**
     * The entity this item puts in the world, with the item's entity data and components (mob
     * variants, colors, names) applied: spawn eggs, anything with entity_data, mob buckets, and
     * items named like an entity (paintings, item frames, boats, minecarts, end crystals...).
     * Thrown things (eggs, snowballs, tridents) are not, they show as items.
     */
    private static @Nullable Entity placedEntity(ItemStack stack) {
        Minecraft mc = Minecraft.getInstance();
        EntityType<?> type = null;
        if (stack.has(DataComponents.ENTITY_DATA) || stack.getItem() instanceof SpawnEggItem) {
            type = ItemData.entityType(stack, null);
        }
        if (type == null && !(stack.getItem() instanceof net.minecraft.world.item.BlockItem)) {
            net.minecraft.resources.Identifier id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(stack.getItem());
            String path = id.getPath();
            if (stack.getItem() instanceof net.minecraft.world.item.MobBucketItem && path.endsWith("_bucket")) {
                path = path.substring(0, path.length() - "_bucket".length());
            }
            type = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                    .getOptional(net.minecraft.resources.Identifier.fromNamespaceAndPath(id.getNamespace(), path)).orElse(null);
        }
        if (type == null) return null;
        Entity created = type.create(mc.level, EntitySpawnReason.LOAD);
        if (created == null || created instanceof net.minecraft.world.entity.projectile.Projectile) return null;
        TypedEntityData<EntityType<?>> data = stack.get(DataComponents.ENTITY_DATA);
        if (data != null) {
            try {
                data.loadInto(created);
            } catch (RuntimeException ignored) {
                // Show the plain entity.
            }
        }
        try {
            created.applyComponentsFromItemStack(stack);
        } catch (RuntimeException ignored) {
            // Variants that do not apply.
        }
        created.setId(-1_000_101);
        created.setInvisible(false);
        if (created instanceof ArmorStand stand && !data(stack).contains("ShowArms")) stand.setShowArms(true);
        return created;
    }

    private static net.minecraft.nbt.CompoundTag data(ItemStack stack) {
        return ItemData.entityTag(stack);
    }

    /** Armor and heads on the body, everything else in the hand. */
    private static EquipmentSlot slotFor(ItemStack stack) {
        Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
        if (equippable != null) {
            EquipmentSlot slot = equippable.slot();
            if (slot.getType() == EquipmentSlot.Type.HUMANOID_ARMOR || slot == EquipmentSlot.OFFHAND) return slot;
        }
        return EquipmentSlot.MAINHAND;
    }

    // ---------------------------------------------------------------- input

    /** True when the click was on the panel (the screen should not use it). */
    public boolean mouseClicked(double mx, double my, int screenW, int screenH) {
        Config c = Config.get();
        int x = x(screenW), y = y(screenH), w = width(c.dummyCollapsed), h = height(c.dummyCollapsed);
        if (!GuiUtil.inside(mx, my, x, y, w, h)) return false;
        if (GuiUtil.inside(mx, my, x + w - 11, y, 11, TITLE)) {
            c.dummyCollapsed = !c.dummyCollapsed;
            c.save();
            return true;
        }
        if (!c.dummyCollapsed && GuiUtil.inside(mx, my, x + w - 23, y, 11, TITLE)) {
            c.dummyMode = (mode() + 1) % MODES.length;
            c.save();
            return true;
        }
        if (my < y + TITLE) {
            if (docked) return true;
            movingPanel = true;
            grabX = mx - x;
            grabY = my - y;
        } else {
            turningModel = true;
        }
        return true;
    }

    public boolean mouseDragged(double mx, double my, double dx, double dy, int screenW, int screenH) {
        if (movingPanel) {
            Config c = Config.get();
            c.dummyX = (int) Math.max(0, Math.min(screenW - width(c.dummyCollapsed), mx - grabX));
            c.dummyY = (int) Math.max(0, Math.min(screenH - height(c.dummyCollapsed), my - grabY));
            return true;
        }
        if (turningModel) {
            yaw -= (float) dx * 2.5f;
            pitch = Math.max(-40f, Math.min(40f, pitch - (float) dy * 1.5f));
            lastDrag = net.minecraft.util.Util.getMillis();
            return true;
        }
        return false;
    }

    public boolean mouseReleased() {
        boolean was = movingPanel || turningModel;
        if (movingPanel) Config.save();
        movingPanel = false;
        turningModel = false;
        return was;
    }
}
