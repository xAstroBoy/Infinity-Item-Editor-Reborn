package infinityitemeditor.gui;

import infinityitemeditor.compat.CompatButton;
import infinityitemeditor.compat.LoaderPlatform;
import infinityitemeditor.compat.McCompat;
import infinityitemeditor.creative.CreativeLayout;
import infinityitemeditor.mixin.compat.AbstractContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractMountInventoryScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.animal.equine.AbstractHorse;
import net.minecraft.world.entity.animal.nautilus.AbstractNautilus;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.function.Consumer;

/**
 * While you ride something with an inventory of its own, the inventory key opens that one. These
 * tabs swap between it and your own (or the creative) inventory.
 */
public final class RidingTabs {
    private static final Identifier ABOVE_LEFT = Identifier.withDefaultNamespace("advancements/tab_above_left");
    private static final Identifier ABOVE_LEFT_SELECTED = Identifier.withDefaultNamespace("advancements/tab_above_left_selected");
    private static final Identifier ABOVE = Identifier.withDefaultNamespace("advancements/tab_above_middle");
    private static final Identifier ABOVE_SELECTED = Identifier.withDefaultNamespace("advancements/tab_above_middle_selected");
    private static final Identifier LEFT = Identifier.withDefaultNamespace("advancements/tab_left_middle");
    private static final Identifier BUTTON = Identifier.withDefaultNamespace("widget/button");
    private static final Identifier BUTTON_HIGHLIGHTED = Identifier.withDefaultNamespace("widget/button_highlighted");
    private static final int TAB = 28;
    private static final int HOVER = 0x50FFFFFF;

    /**
     * Set by a swap to the creative inventory until the next click there: letting go of the mouse
     * button must not pick the creative tab that is now under it.
     */
    public static boolean justSwapped;

    private RidingTabs() {
    }

    /** Whether the server has nothing to open for this: only tamed animals show their inventory. */
    public static boolean opensNothing(Entity vehicle) {
        return vehicle instanceof AbstractHorse horse && !horse.isTamed()
                || vehicle instanceof AbstractNautilus nautilus && !nautilus.isTame();
    }

    private static boolean riding(Minecraft mc) {
        return mc.player != null && mc.gameMode != null && mc.gameMode.isServerControlledInventory();
    }

    /** Called when a container screen is set up, again after a resize. */
    public static void addTo(Minecraft mc, Screen screen, Consumer<AbstractWidget> add) {
        if (!riding(mc)) return;
        Entity vehicle = mc.player.getVehicle();
        boolean creative = screen instanceof CreativeModeInventoryScreen;
        boolean own = creative || screen instanceof InventoryScreen;
        // A chest boat opens as a plain chest, which has the boat's name.
        boolean mount = screen instanceof AbstractMountInventoryScreen<?>
                || screen instanceof ContainerScreen && screen.getTitle().getString().equals(vehicle.getDisplayName().getString());
        if (!own && !mount) return;

        boolean animal = vehicle instanceof AbstractHorse || vehicle instanceof AbstractNautilus;
        ItemStack picked = animal ? null : vehicle.getPickResult();
        ItemStack vehicleIcon = picked == null || picked.isEmpty() ? new ItemStack(Items.SADDLE) : picked;
        Tab toMount = new Tab(screen, creative ? Place.CREATIVE : Place.FIRST, mount, vehicleIcon,
                Component.translatable("gui.riding.mount", vehicle.getDisplayName()), () -> openMount(mc));
        add.accept(toMount);
        Tab toOwn = null;
        if (!creative) {
            boolean infinite = mc.player.hasInfiniteMaterials();
            toOwn = new Tab(screen, Place.SECOND, own, new ItemStack(infinite ? Items.GRASS_BLOCK : Items.CHEST),
                    Component.translatable(infinite ? "gui.riding.creative" : "gui.riding.own"), () -> openOwn(mc));
            add.accept(toOwn);
        }
        Tab second = toOwn;
        // The recipe book moves the window, and getting off leaves your own inventory open.
        McCompat.afterExtract(screen, (s, g, mouseX, mouseY) -> {
            toMount.follow(riding(mc));
            if (second != null) second.follow(riding(mc));
        });
    }

    /** Tells the server the open inventory is closed; it hands back an item on the cursor. */
    private static void close(LocalPlayer player) {
        player.connection.send(new ServerboundContainerClosePacket(player.containerMenu.containerId));
    }

    /** Straight from one screen to the other, so the mouse stays where it is. */
    private static void openOwn(Minecraft mc) {
        LocalPlayer player = mc.player;
        if (player == null) return;
        close(player);
        player.containerMenu = player.inventoryMenu;
        if (player.hasInfiniteMaterials()) {
            justSwapped = true;
            mc.gui.setScreen(new CreativeModeInventoryScreen(player, player.connection.enabledFeatures(), mc.options.operatorItemsTab().get()));
        } else {
            mc.gui.setScreen(new InventoryScreen(player));
        }
    }

    /** The mount's screen replaces this one when the server answers. */
    private static void openMount(Minecraft mc) {
        if (!riding(mc)) return;
        close(mc.player);
        mc.player.sendOpenInventory();
    }

    private enum Place {
        /** Above the window, from its left end. */
        FIRST, SECOND,
        /** Beside the creative inventory, or in the free corner of the compact one. */
        CREATIVE
    }

    private static final class Tab extends CompatButton {
        private final Screen screen;
        private final Place place;
        private final boolean selected;
        private final ItemStack icon;
        private final Runnable action;

        Tab(Screen screen, Place place, boolean selected, ItemStack icon, Component name, Runnable action) {
            super(0, 0, TAB, TAB, name);
            this.screen = screen;
            this.place = place;
            this.selected = selected;
            this.icon = icon;
            this.action = action;
            this.active = !selected;
            setTooltip(Tooltip.create(name));
            follow(true);
        }

        private boolean corner() {
            return place == Place.CREATIVE && CreativeLayout.open != null;
        }

        void follow(boolean shown) {
            McCompat.setVisible(this, shown);
            AbstractContainerScreenAccessor window = (AbstractContainerScreenAccessor) screen;
            int left = window.infinityitemeditor$leftPos(), top = window.infinityitemeditor$topPos();
            if (corner()) {
                // Above the side tabs, and above their arrow when they scroll.
                setWidth(18);
                setHeight(18);
                setX(left + 5);
                setY(top + (CreativeLayout.open.maxTabScroll > 0 ? -3 : 5));
            } else if (place == Place.CREATIVE) {
                setX(left - TAB);
                setY(top + 4);
            } else {
                setX(left + (place == Place.SECOND ? TAB + 1 : 0));
                setY(top - TAB);
            }
        }

        @Override
        public void onPress(InputWithModifiers input) {
            action.run();
        }

        @Override
        protected void extractButton(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
            int x = getX(), y = getY();
            boolean lit = !selected && highlighted();
            if (corner()) {
                g.blitSprite(McCompat.GUI_TEXTURED, lit ? BUTTON_HIGHLIGHTED : BUTTON, x, y, 18, 18);
                g.item(icon, x + 1, y + 1);
            } else if (place == Place.CREATIVE) {
                // The picture reaches 4 units into the window, which covers them.
                g.blitSprite(McCompat.GUI_TEXTURED, LEFT, 32, 28, 0, 0, x, y, TAB, TAB);
                if (lit) g.fill(x + 7, y + 3, x + TAB, y + TAB - 3, HOVER);
                g.item(icon, x + 8, y + 6);
            } else {
                boolean first = place == Place.FIRST;
                Identifier sprite = first ? selected ? ABOVE_LEFT_SELECTED : ABOVE_LEFT : selected ? ABOVE_SELECTED : ABOVE;
                g.blitSprite(McCompat.GUI_TEXTURED, sprite, 28, 32, 0, 0, x, y, TAB, selected ? 32 : TAB);
                if (lit) g.fill(x + 3, y + 7, x + TAB - 3, y + TAB, HOVER);
                g.item(icon, x + 6, y + 9);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }
}
