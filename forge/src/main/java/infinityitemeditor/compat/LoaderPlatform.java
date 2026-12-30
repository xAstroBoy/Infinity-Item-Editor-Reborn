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
import net.minecraftforge.client.event.ClientChatReceivedEvent;
import net.minecraftforge.client.event.RegisterClientTooltipComponentFactoriesEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.RegisterEvent;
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
 * Loader-specific hooks (Forge 26.3 / 66.x implementation).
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
    private static final Map<Screen, List<BiConsumer<Screen, KeyEvent>>> AFTER_KEY = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<BiPredicate<Screen, KeyEvent>>> ALLOW_KEY = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<BiPredicate<Screen, MouseButtonEvent>>> ALLOW_MOUSE = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Screen, List<ScreenOverlay>> AFTER_RENDER = Collections.synchronizedMap(new WeakHashMap<>());
    private static boolean screenBusWired = false;

    private LoaderPlatform() {}

    public static void init(FMLJavaModLoadingContext context) {
        RegisterKeyMappingsEvent.BUS.addListener(e -> {
            for (KeyMapping k : KEYS) e.register(k);
        });
        RegisterEvent.getBus(context.getModBusGroup()).addListener(e -> {
            e.register(Registries.CREATIVE_MODE_TAB, helper -> {
                for (var entry : TABS.entrySet()) {
                    helper.register(entry.getKey(), entry.getValue());
                }
            });
        });
        RegisterClientTooltipComponentFactoriesEvent.BUS.addListener(e -> {
            e.register(infinityitemeditor.tooltip.ContainerPreview.class,
                    infinityitemeditor.tooltip.ClientContainerPreview::new);
            e.register(infinityitemeditor.tooltip.MapPreview.class,
                    infinityitemeditor.tooltip.ClientMapPreview::new);
        });
    }

    private static void ensureScreenBus() {
        if (screenBusWired) return;
        screenBusWired = true;
        ScreenEvent.KeyPressed.Post.BUS.addListener(e -> {
            List<BiConsumer<Screen, KeyEvent>> list = AFTER_KEY.get(e.getScreen());
            if (list != null) {
                for (var cb : list) cb.accept(e.getScreen(), e.getInfo());
            }
        });
        ScreenEvent.KeyPressed.Pre.BUS.addListener(e -> {
            List<BiPredicate<Screen, KeyEvent>> list = ALLOW_KEY.get(e.getScreen());
            if (list != null) {
                for (var cb : list) {
                    if (!cb.test(e.getScreen(), e.getInfo())) {
                        return true;
                    }
                }
            }
            return false;
        });
        ScreenEvent.MouseButtonPressed.Pre.BUS.addListener(e -> {
            List<BiPredicate<Screen, MouseButtonEvent>> list = ALLOW_MOUSE.get(e.getScreen());
            if (list != null) {
                for (var cb : list) {
                    if (!cb.test(e.getScreen(), e.getInfo())) {
                        return true;
                    }
                }
            }
            return false;
        });
        ScreenEvent.Render.Post.BUS.addListener(e -> {
            List<ScreenOverlay> list = AFTER_RENDER.get(e.getScreen());
            if (list != null) {
                for (var ov : list) ov.draw(e.getScreen(), e.getGuiGraphics(), e.getMouseX(), e.getMouseY());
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
        TickEvent.ClientTickEvent.Post.BUS.addListener(e -> cb.accept(Minecraft.getInstance()));
    }

    public static void onScreenInit(ScreenInitCallback cb) {
        ensureScreenBus();
        ScreenEvent.Init.Post.BUS.addListener(e ->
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
        // Forge 66 HUD overlay hook (ContainerPeek)
    }

    public static void onChatReceive(BiPredicate<Component, Boolean> allowGame, Predicate<Component> allowChat) {
        ClientChatReceivedEvent.BUS.addListener(e -> !allowGame.test(e.getMessage(), false));
        ClientChatReceivedEvent.Player.BUS.addListener(e -> !allowChat.test(e.getMessage()));
    }

    public static void registerTooltip(Function<TooltipComponent, @Nullable ClientTooltipComponent> factory) {
        // Registered via RegisterClientTooltipComponentFactoriesEvent in init()
    }

    public static void onUseEntity(UseEntityHandler handler) {
        PlayerInteractEvent.EntityInteractSpecific.BUS.addListener(e -> {
            InteractionResult res = handler.onUse(e.getEntity(), e.getLevel(), e.getHand(), e.getTarget());
            if (res.consumesAction()) {
                e.setCancellationResult(res);
                return true;
            }
            return false;
        });
    }

    public static boolean isModLoaded(String id) {
        return net.minecraftforge.fml.ModList.isLoaded(id);
    }

    /**
     * Selects a tab of the creative inventory through the loader, when it keeps tabs on pages.
     * Forge needs nothing: the screen selects it itself.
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
