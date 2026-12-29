package infinityitemeditor.compat;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.serialization.MapCodec;
import infinityitemeditor.mixin.compat.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperties;
import net.minecraft.client.renderer.item.properties.conditional.ConditionalItemModelProperty;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Optional;
import java.util.SequencedSet;
import java.util.function.Supplier;

/**
 * The Minecraft APIs that differ between the versions this mod builds for (26.3 here).
 * build.gradle picks src/mc&lt;major&gt;_&lt;minor&gt; by minecraft_version; every version
 * folder has the same classes with the same members.
 */
public final class McCompat {
    private McCompat() {}

    /** The pipeline for plain textured GUI blits. */
    public static final RenderPipeline GUI_TEXTURED = RenderPipelines.GUI_TEXTURED;

    /** Registers an image as a texture under the id. Takes ownership of the image. */
    public static void registerImage(Identifier id, Supplier<String> label, NativeImage image) {
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(label, image));
    }

    /** The mob a spawn egg spawns. */
    public static @Nullable EntityType<?> spawnEggType(ItemStack stack) {
        return SpawnEggItem.getType(stack);
    }

    /** Reads an item argument ({@code id[components]}), as /give does. */
    public static ItemInput parseItem(StringReader reader, HolderLookup.Provider registries, FeatureFlagSet features) throws CommandSyntaxException {
        return ItemArgument.item(CommandBuildContext.simple(registries, features)).parse(reader);
    }

    /** The equip sound, or null when there is none. */
    public static @Nullable Holder<SoundEvent> equipSound(Equippable equippable) {
        return equippable.equipSound();
    }

    /** Visits every styled piece of the text. */
    public static <T> Optional<T> visitStyled(FormattedText text, FormattedText.StyledContentConsumer<T> consumer, Style style) {
        return text.visit(consumer, style);
    }

    public static KeyEvent keyEvent(int key, int scancode, int modifiers) {
        return new KeyEvent(key, scancode, modifiers);
    }

    public static boolean isVisible(AbstractWidget widget) {
        return widget.visible;
    }

    public static void setVisible(AbstractWidget widget, boolean visible) {
        widget.visible = visible;
    }

    /** Draws a whole screen, its tooltips included, with the mouse at the position. */
    public static void extractScreen(Screen screen, GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        screen.extractRenderStateWithTooltipAndSubtitles(g, mouseX, mouseY, partialTick);
        g.extractDeferredElements(mouseX, mouseY, partialTick);
    }

    /** Draws an entity in the box, turned to look at the point, as the inventory draws the player. */
    public static void entityFollowsMouse(GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, int size, float offsetY,
                                          float lookX, float lookY, LivingEntity entity) {
        InventoryScreen.extractEntityInInventoryFollowsMouse(g, x0, y0, x1, y1, size, offsetY, lookX, lookY, entity);
    }

    /** A sound played in the interface, not in the world. */
    public static SimpleSoundInstance uiSound(SoundEvent sound, float pitch) {
        return SimpleSoundInstance.forUI(sound, pitch);
    }

    /** True when the server sent the command to the client: it only sends the commands you may run. */
    public static boolean serverHasCommand(String name) {
        var connection = Minecraft.getInstance().getConnection();
        return connection != null && connection.getCommands().getRoot().getChild(name) != null;
    }

    /** True when the server's /kill takes any entity, as Minecraft's own does, and not only a player name. */
    public static boolean killTakesEntities(net.minecraft.client.multiplayer.ClientPacketListener connection) {
        var kill = connection.getCommands().getRoot().getChild("kill");
        return kill != null && kill.getChildren().stream().anyMatch(node ->
                node instanceof com.mojang.brigadier.tree.ArgumentCommandNode<?, ?> argument
                        && argument.getType() instanceof net.minecraft.commands.arguments.EntityArgument);
    }

    /** A tooltip_display like {@code base} with the tooltip hidden or not and these lines hidden. */
    public static TooltipDisplay tooltipDisplay(TooltipDisplay base, boolean hideTooltip, SequencedSet<DataComponentType<?>> hidden) {
        return new TooltipDisplay(hideTooltip, hidden);
    }

    /** True when the tooltip_display changes nothing, so the component can be removed. */
    public static boolean isDefault(TooltipDisplay display) {
        return !display.hideTooltip() && display.hiddenComponents().isEmpty();
    }

    /** Whether long tooltip lines are wrapped. Before 26.4 they always are. */
    public static boolean splitsLines(TooltipDisplay display) {
        return true;
    }

    public static TooltipDisplay withSplitLines(TooltipDisplay display, boolean split) {
        return display;
    }

    /** Draws the overlay after the screen, each frame, until the screen closes. */
    public static void afterExtract(Screen screen, ScreenOverlay overlay) {
        LoaderPlatform.onScreenAfterRender(screen, overlay);
    }

    /** Adds "minecraft:condition" item model properties. */
    @SuppressWarnings("unchecked")
    public static void registerConditionalProperties(Map<Identifier, MapCodec<? extends ConditionalItemModelProperty>> properties) {
        try {
            var field = ConditionalItemModelProperties.class.getDeclaredField("ID_MAPPER");
            field.setAccessible(true);
            var mapper = (net.minecraft.util.ExtraCodecs.LateBoundIdMapper<Identifier, MapCodec<? extends ConditionalItemModelProperty>>) field.get(null);
            properties.forEach(mapper::put);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Failed to register conditional item model properties", e);
        }
    }

    /** The slot under the mouse in a container screen, or null. */
    public static @Nullable Slot hoveredSlot(Object containerScreen) {
        return ((AbstractContainerScreenAccessor) containerScreen).infinityitemeditor$hoveredSlot();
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
        return text.hasGlowingText() ? text.getColor().getTextColor()
                : net.minecraft.client.renderer.blockentity.AbstractSignRenderer.getDarkColor(text);
    }

    /** The bucket that holds the fluid. */
    public static Item bucket(Fluid fluid) {
        return fluid.getBucket();
    }
}
