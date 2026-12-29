package infinityitemeditor.compat;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.MapCodec;
import infinityitemeditor.mixin.compat.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.ValidationWrapper;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.server.permissions.PermissionSet;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.TypedEntityData;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.material.Fluid;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.function.Supplier;

/**
 * The Minecraft APIs that differ between the versions this mod builds for (26.4 here).
 * build.gradle picks src/mc&lt;major&gt;_&lt;minor&gt; by minecraft_version; every version
 * folder has the same classes with the same members.
 */
public final class McCompat {
    private McCompat() {}

    /** The pipeline for plain textured GUI blits. */
    public static final GuiPipeline GUI_TEXTURED = GuiPipeline.TEXTURED;

    /** Registers an image as a texture under the id. Takes ownership of the image. */
    public static void registerImage(Identifier id, Supplier<String> label, NativeImage image) {
        try (image) {
            TextureResources resources = TextureResources.from2dImage(label, image);
            Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
        }
    }

    /** The mob a spawn egg spawns. */
    public static @Nullable EntityType<?> spawnEggType(ItemStack stack) {
        return TypedEntityData.getType(stack);
    }

    /** Reads an item argument ({@code id[components]}), as /give does. */
    public static ItemInput parseItem(StringReader reader, HolderLookup.Provider registries, FeatureFlagSet features) throws CommandSyntaxException {
        ParseContext context = new ParseContext.Simple(PermissionSet.ALL_PERMISSIONS, registries, features, ValidationWrapper.Provider.LAZY);
        return ItemArgument.INSTANCE.parse(reader, context);
    }

    /** The equip sound, or null when there is none. */
    public static @Nullable Holder<SoundEvent> equipSound(Equippable equippable) {
        return equippable.equipSound().orElse(null);
    }

    /** Visits every styled piece of the text. */
    public static <T> Optional<T> visitStyled(FormattedText text, FormattedText.StyledContentConsumer<T> consumer, Style style) {
        return text.visitUnbounded(consumer, style);
    }

    public static KeyEvent keyEvent(int key, int scancode, int modifiers) {
        return new KeyEvent(key, scancode, modifiers, false);
    }

    public static boolean isVisible(AbstractWidget widget) {
        return widget.isVisible();
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        widget.setVisible(visible);
    }

    /** Draws a whole screen, its tooltips included, with the mouse where the extractor has it. */
    public static void extractScreen(Screen screen, GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        screen.extractRenderStateWithTooltipAndSubtitles(g);
    }

    /** Draws an entity in the box, turned to look at the point, as the inventory draws the player. */
    public static void entityFollowsMouse(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int size, float offsetY,
                                          float lookX, float lookY, LivingEntity entity) {
        EntityRenderDispatcher dispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        EntityRenderer<? super LivingEntity, ?> renderer = dispatcher.getRenderer(entity);
        EntityRenderState state = renderer.createRenderState(entity, 1.0F);
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof LivingEntityRenderState living) {
            living.boundingBoxWidth = living.boundingBoxWidth / living.scale;
            living.boundingBoxHeight = living.boundingBoxHeight / living.scale;
            living.eyeHeight = living.eyeHeight / living.scale;
            living.scale = 1.0F;
        }
        float translateY = state.boundingBoxHeight / 2.0F + offsetY;
        float centerX = (x0 + x1) / 2.0F;
        float centerY = (y0 + y1) / 2.0F + (translateY - state.eyeHeight) * size;
        float xAngle = (float) Math.atan((centerX - lookX) * 0.025F);
        float yAngle = (float) Math.atan((centerY - lookY) * 0.025F);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
        Quaternionf xRotation = new Quaternionf().rotateX(yAngle * 20.0F * (float) (Math.PI / 180.0));
        rotation.mul(xRotation);
        if (state instanceof LivingEntityRenderState living) {
            living.bodyRot = 180.0F + xAngle * 20.0F;
            living.yRot = xAngle * 20.0F;
            living.xRot = living.pose != Pose.FALL_FLYING ? -yAngle * 20.0F : 0.0F;
        }
        g.entity(state, size, new Vector3f(0.0F, translateY, 0.0F), rotation, xRotation, x0, y0, x1, y1);
    }

    /** A sound played in the interface, not in the world. */
    public static SimpleSoundInstance uiSound(SoundEvent sound, float pitch) {
        return SimpleSoundInstance.forUI(Holder.direct(sound), pitch, 0.25F);
    }

    /** True when the server sent the command to the client: it only sends the commands you may run. */
    public static boolean serverHasCommand(String name) {
        var connection = Minecraft.getInstance().getConnection();
        if (connection == null) return false;
        var result = connection.commandSuggestions().parse(name, connection.getSuggestionsProvider());
        return !result.parseResults().getContext().getNodes().isEmpty();
    }

    /** True when the server's /kill takes any entity, as Minecraft's own does, and not only a player name. */
    public static boolean killTakesEntities(net.minecraft.client.multiplayer.ClientPacketListener connection) {
        var root = connection.commandSuggestions().parse("", connection.getSuggestionsProvider()).parseResults().getContext().getRootNode();
        var kill = root.getChild("kill");
        return kill != null && kill.getChildren().stream().anyMatch(node ->
                node instanceof com.mojang.brigadier.tree.ArgumentCommandNode<?, ?> argument
                        && argument.getType() instanceof net.minecraft.commands.arguments.SerializableArgument.BrigadierWrapper<?> wrapper
                        && wrapper.argument() instanceof net.minecraft.commands.arguments.EntityArgument);
    }

    /** A tooltip_display like {@code base} with the tooltip hidden or not and these lines hidden. */
    public static TooltipDisplay tooltipDisplay(TooltipDisplay base, boolean hideTooltip, SequencedSet<DataComponentType<?>> hidden) {
        return new TooltipDisplay(base.splitLines(), hideTooltip, hidden);
    }

    /** True when the tooltip_display changes nothing, so the component can be removed. */
    public static boolean isDefault(TooltipDisplay display) {
        return display.splitLines() == TooltipDisplay.DEFAULT.splitLines() && !display.hideTooltip() && display.hiddenComponents().isEmpty();
    }

    /** Whether long tooltip lines are wrapped. */
    public static boolean splitsLines(TooltipDisplay display) {
        return display.splitLines();
    }

    public static TooltipDisplay withSplitLines(TooltipDisplay display, boolean split) {
        return new TooltipDisplay(split, display.hideTooltip(), display.hiddenComponents());
    }

    /** Draws the overlay after the screen, each frame, until the screen closes. */
    public static void afterExtract(Screen screen, ScreenOverlay overlay) {
        LoaderPlatform.onScreenAfterRender(screen, overlay);
    }

    /**
     * Adds "minecraft:condition" item model properties. On 26.4 they live in a registry that is
     * filled and frozen early, so ConditionalItemModelPropertiesMixin adds them while it is built.
     */
    public static void registerConditionalProperties(Map<Identifier, MapCodec<? extends ConditionalItemModelProperty>> properties) {
    }

    /** The slot under the mouse in a container screen, or null. */
    public static @Nullable Slot hoveredSlot(Object containerScreen) {
        SlotWidget widget = ((AbstractContainerScreenAccessor) containerScreen).infinityitemeditor$getHoveredSlot();
        return widget != null ? widget.slot() : null;
    }

    /** Visits every slot of a container screen with its position on screen. */
    public static void forEachSlot(Screen screen, SlotVisitor visitor) {
        if (!(screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> container)) return;
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) container;
        int left = accessor.infinityitemeditor$leftPos(), top = accessor.infinityitemeditor$topPos();
        for (Slot slot : container.getMenu().slots) {
            if (slot.isActive()) visitor.visit(slot, left + slot.x, top + slot.y);
        }
    }

    /** Draws on the HUD, over the crosshair. */
    public static void addHud(Identifier id, HudDraw draw) {
        LoaderPlatform.addHud(id, draw);
    }

    /** The color of letters on a sign that have none of their own. */
    public static int signTextColor(net.minecraft.world.level.block.entity.SignText text) {
        return (text.hasGlowingText() ? net.minecraft.client.renderer.blockentity.AbstractSignRenderer.BRIGHT_TEXT_COLORS
                : net.minecraft.client.renderer.blockentity.AbstractSignRenderer.DARK_TEXT_COLORS).pick(text.getColor());
    }

    /** The bucket that holds the fluid. */
    public static Item bucket(Fluid fluid) {
        Item item = BuiltInRegistries.ITEM.getValue(fluid.getBucket());
        return item != null ? item : Items.AIR;
    }
}
