package infinityitemeditor.compat;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.ClientTooltipComponentCallback;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Loader-specific hooks (Fabric implementation).
 * NeoForge and Forge subprojects replace this class with their native equivalents.
 */
public final class LoaderPlatform {
    @FunctionalInterface
    public interface ScreenInitCallback {
        void onInit(Minecraft mc, Screen screen, Consumer<AbstractWidget> addWidget);
    }

    @FunctionalInterface
    public interface UseEntityHandler {
        InteractionResult onUse(Player player, Level level, InteractionHand hand, Entity target);
    }

    private LoaderPlatform() {}

    public static Path gameDir() {
        return FabricLoader.getInstance().getGameDir();
    }

    public static Path configDir() {
        return FabricLoader.getInstance().getConfigDir();
    }

    public static KeyMapping registerKey(KeyMapping key) {
        return KeyMappingHelper.registerKeyMapping(key);
    }

    public static void onClientTick(Consumer<Minecraft> cb) {
        ClientTickEvents.END_CLIENT_TICK.register(cb::accept);
    }

    public static void onScreenInit(ScreenInitCallback cb) {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) ->
                cb.onInit(mc, screen, widget -> Screens.getWidgets(screen).add(widget)));
    }

    public static void onScreenAfterKey(Screen screen, BiConsumer<Screen, KeyEvent> cb) {
        ScreenKeyboardEvents.afterKeyPress(screen).register(cb::accept);
    }

    public static void onScreenAllowKey(Screen screen, BiPredicate<Screen, KeyEvent> cb) {
        ScreenKeyboardEvents.allowKeyPress(screen).register(cb::test);
    }

    public static void onScreenAllowMouse(Screen screen, BiPredicate<Screen, MouseButtonEvent> cb) {
        ScreenMouseEvents.allowMouseClick(screen).register(cb::test);
    }

    public static void onScreenAfterRender(Screen screen, ScreenOverlay overlay) {
        ScreenEvents.afterExtract(screen).register((s, g, mouseX, mouseY, delta) -> overlay.draw(s, g, mouseX, mouseY));
    }

    public static void addHud(Identifier id, HudDraw draw) {
        HudElementRegistry.attachElementAfter(VanillaHudElements.CROSSHAIR, id, (g, delta) -> draw.draw(g));
    }

    public static void onChatReceive(BiPredicate<Component, Boolean> allowGame, Predicate<Component> allowChat) {
        ClientReceiveMessageEvents.ALLOW_GAME.register(allowGame::test);
        ClientReceiveMessageEvents.ALLOW_CHAT.register((message, signed, sender, params, time) -> allowChat.test(message));
    }

    public static void registerTooltip(Function<TooltipComponent, @Nullable ClientTooltipComponent> factory) {
        ClientTooltipComponentCallback.EVENT.register(factory::apply);
    }

    public static void onUseEntity(UseEntityHandler handler) {
        UseEntityCallback.EVENT.register((player, level, hand, entity, hit) -> handler.onUse(player, level, hand, entity));
    }

    public static boolean isModLoaded(String id) {
        return FabricLoader.getInstance().isModLoaded(id);
    }

    /**
     * Selects a tab of the creative inventory through the loader, when it keeps tabs on pages
     * (Fabric API does). False when the loader has nothing to do: the screen then selects it itself.
     */
    public static boolean selectCreativeTab(Screen screen, CreativeModeTab tab) {
        return screen instanceof net.fabricmc.fabric.api.client.creativetab.v1.FabricCreativeModeInventoryScreen fabric
                && fabric.setSelectedTab(tab);
    }

    public static CreativeModeTab.Builder creativeTabBuilder() {
        return FabricCreativeModeTab.builder();
    }

    public static void registerCreativeTab(Identifier id, CreativeModeTab tab) {
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id, tab);
    }
}
