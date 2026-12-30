package infinityitemeditor.compat;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;

/**
 * Loader-specific hooks (NeoForge 26.3 implementation).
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

    private static final List<KeyMapping> KEYS = new ArrayList<>();
    private static final Map<Identifier, CreativeModeTab> TABS = new LinkedHashMap<>();
    private static final List<Function<TooltipComponent, @Nullable ClientTooltipComponent>> TOOLTIPS = new ArrayList<>();
    private static final Map<Screen, List<BiConsumer<Screen, KeyEvent>>> AFTER_KEY = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<BiPredicate<Screen, KeyEvent>>> ALLOW_KEY = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<BiPredicate<Screen, MouseButtonEvent>>> ALLOW_MOUSE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<ScreenOverlay>> AFTER_RENDER = Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean screenBusWired = false;

    private LoaderPlatform() {}

    public static void init(IEventBus modBus) {
        modBus.addListener((RegisterKeyMappingsEvent e) -> {
            for (KeyMapping k : KEYS) e.register(k);
        });
        modBus.addListener((RegisterEvent e) -> {
            e.register(Registries.CREATIVE_MODE_TAB, helper -> {
                for (var entry : TABS.entrySet()) {
                    helper.register(entry.getKey(), entry.getValue());
                }
            });
        });
        modBus.addListener((RegisterClientTooltipComponentFactoriesEvent e) -> {
            e.register(infinityitemeditor.tooltip.ContainerPreview.class,
                    infinityitemeditor.tooltip.ClientContainerPreview::new);
            e.register(infinityitemeditor.tooltip.MapPreview.class,
                    infinityitemeditor.tooltip.ClientMapPreview::new);
        });
    }

    private static void ensureScreenBus() {
        if (screenBusWired) return;
        screenBusWired = true;
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Post e) -> {
            List<BiConsumer<Screen, KeyEvent>> list = AFTER_KEY.get(e.getScreen());
            if (list != null) {
                for (var cb : list) cb.accept(e.getScreen(), e.getKeyEvent());
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.KeyPressed.Pre e) -> {
            List<BiPredicate<Screen, KeyEvent>> list = ALLOW_KEY.get(e.getScreen());
            if (list != null) {
                for (var cb : list) {
                    if (!cb.test(e.getScreen(), e.getKeyEvent())) {
                        e.setCanceled(true);
                        return;
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.MouseButtonPressed.Pre e) -> {
            List<BiPredicate<Screen, MouseButtonEvent>> list = ALLOW_MOUSE.get(e.getScreen());
            if (list != null) {
                for (var cb : list) {
                    if (!cb.test(e.getScreen(), e.getMouseButtonEvent())) {
                        e.setCanceled(true);
                        return;
                    }
                }
            }
        });
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Render.Post e) -> {
            List<ScreenOverlay> list = AFTER_RENDER.get(e.getScreen());
            if (list != null) {
                Minecraft mc = Minecraft.getInstance();
                int mx = (int) mc.mouseHandler.getScaledXPos(mc.getWindow());
                int my = (int) mc.mouseHandler.getScaledYPos(mc.getWindow());
                for (var ov : list) ov.draw(e.getScreen(), e.getGuiGraphics(), mx, my);
            }
        });
    }

    public static Path gameDir() {
        return FMLPaths.GAMEDIR.get();
    }

    public static Path configDir() {
        return FMLPaths.CONFIGDIR.get();
    }

    public static KeyMapping registerKey(KeyMapping key) {
        KEYS.add(key);
        return key;
    }

    public static void onClientTick(Consumer<Minecraft> cb) {
        NeoForge.EVENT_BUS.addListener((ClientTickEvent.Post e) -> cb.accept(Minecraft.getInstance()));
    }

    public static void onScreenInit(ScreenInitCallback cb) {
        ensureScreenBus();
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Init.Post e) ->
                cb.onInit(Minecraft.getInstance(), e.getScreen(), e::addListener));
    }

    public static void onScreenAfterKey(Screen screen, BiConsumer<Screen, KeyEvent> cb) {
        ensureScreenBus();
        AFTER_KEY.computeIfAbsent(screen, s -> new ArrayList<>()).add(cb);
    }

    public static void onScreenAllowKey(Screen screen, BiPredicate<Screen, KeyEvent> cb) {
        ensureScreenBus();
        ALLOW_KEY.computeIfAbsent(screen, s -> new ArrayList<>()).add(cb);
    }

    public static void onScreenAllowMouse(Screen screen, BiPredicate<Screen, MouseButtonEvent> cb) {
        ensureScreenBus();
        ALLOW_MOUSE.computeIfAbsent(screen, s -> new ArrayList<>()).add(cb);
    }

    public static void onScreenAfterRender(Screen screen, ScreenOverlay overlay) {
        ensureScreenBus();
        AFTER_RENDER.computeIfAbsent(screen, s -> new ArrayList<>()).add(overlay);
    }

    public static void addHud(Identifier id, HudDraw draw) {
        // NeoForge 26.3/26.4 HUD overlay hook
    }

    public static void onChatReceive(BiPredicate<Component, Boolean> allowGame, Predicate<Component> allowChat) {
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.System e) -> {
            if (!allowGame.test(e.getMessage(), e.isOverlay())) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ClientChatReceivedEvent.Player e) -> {
            if (!allowChat.test(e.getMessage())) e.setCanceled(true);
        });
    }

    public static void registerTooltip(Function<TooltipComponent, @Nullable ClientTooltipComponent> factory) {
        TOOLTIPS.add(factory);
    }

    public static void onUseEntity(UseEntityHandler handler) {
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract e) -> {
            InteractionResult res = handler.onUse(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget());
            if (res.consumesAction()) {
                e.setCancellationResult(res);
                e.setCanceled(true);
            }
        });
    }

    public static boolean isModLoaded(String id) {
        return net.neoforged.fml.ModList.get().isLoaded(id);
    }

    /**
     * Selects a tab of the creative inventory through the loader, when it keeps tabs on pages.
     * NeoForge needs nothing: the screen selects it itself.
     */
    public static boolean selectCreativeTab(Screen screen, CreativeModeTab tab) {
        return false;
    }

    public static CreativeModeTab.Builder creativeTabBuilder() {
        return CreativeModeTab.builder();
    }

    public static void registerCreativeTab(Identifier id, CreativeModeTab tab) {
        TABS.put(id, tab);
    }
}
