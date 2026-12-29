package sh.aki.sceneshot;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.Util;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.SectionRenderDispatcher.CompiledSection;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;

/** The parts of the game whose names differ between Minecraft versions; this one is for 1.21.2 and 1.21.3. */
final class Mc {
    private static final Minecraft MC = Minecraft.getInstance();

    /** Draws the note over the game. */
    interface Pen {
        int width();

        void box(int x, int y, int x2, int y2, int color);

        void text(Component text, int x, int y, int color);
    }

    private Mc() {}

    static Screen screen() {
        return MC.screen;
    }

    static void open(Screen screen) {
        MC.setScreen(screen);
    }

    /** Whether the loading screen covers the game. */
    static boolean loading() {
        return MC.getOverlay() != null;
    }

    /** How many pieces of the world wait to be drawn; none where another mod draws it. */
    static int undrawn() {
        var work = MC.levelRenderer.getSectionRenderDispatcher();
        return work == null ? 0 : work.getToBatchCount();
    }

    /** Count drawn sections. Wait for unfinished work that this renderer can actually schedule. */
    static int inView() {
        var pieces = MC.levelRenderer.getVisibleSections();
        if (pieces.isEmpty()) return 0; // another renderer, e.g. Sodium
        int drawn = 0;
        for (var p : pieces) {
            if (p.getCompiled() != CompiledSection.UNCOMPILED) {
                drawn++;
            } else if (LevelRenderer.isLightOnInSectionAndNeighbors(MC.level.getLightEngine(), p.getSectionNode())) {
                return -1;
            }
            // In 1.21.2–1.21.3 the edge of the view can lack a lit neighbour indefinitely.
            // LevelRenderer.compileSections skips those sections until lighting arrives.
        }
        return drawn == 0 ? -1 : drawn;
    }

    static RenderTarget target() {
        return MC.getMainRenderTarget();
    }

    static boolean hudHidden() {
        return MC.options.hideGui;
    }

    static void hideHud(boolean hide) {
        MC.options.hideGui = hide;
    }

    static void clearMessages(boolean chat) {
        if (chat) MC.gui.getChat().clearMessages(false);
        MC.getToastManager().clear();
    }

    static void tell(Component text) {
        MC.player.displayClientMessage(text, false);
    }

    static String dimension(Level level) {
        return level.dimension().location().toString();
    }

    static long time(Level level) {
        return level.getDayTime();
    }

    /** Draws the game this many pixels large; the window shows it scaled. */
    static void drawSize(int width, int height) {
        MC.getWindow().setWidth(width);
        MC.getWindow().setHeight(height);
        MC.resizeDisplay();
    }

    /** What the window shows now; the caller closes the image. */
    static void capture(Consumer<NativeImage> then) {
        then.accept(Screenshot.takeScreenshot(target()));
    }

    /** The picture's colours, red in the high bits. */
    static int[] pixels(NativeImage image) {
        return image.getPixels();
    }

    static void copyPixel(NativeImage from, int x, int y, NativeImage to, int toX, int toY) {
        to.setPixel(toX, toY, from.getPixel(x, y));
    }

    static void holdSlot(int slot) {
        MC.player.getInventory().selected = slot;
    }

    static boolean visible(AbstractWidget widget) {
        return widget.visible;
    }

    /** Whether the server lets the player use this command. */
    static boolean canUse(String command) {
        return MC.getConnection().getCommands().getRoot().getChild(command) != null;
    }

    /** The slot the mouse is on, or null. */
    static Slot hovered(AbstractContainerScreen<?> screen) {
        return screen.hoveredSlot;
    }

    static void clickSlot(AbstractContainerMenu menu, int slot, int button, boolean shift) {
        MC.gameMode.handleInventoryMouseClick(menu.containerId, slot, button, shift ? ClickType.QUICK_MOVE : ClickType.PICKUP, MC.player);
    }

    static void press(Screen screen, double x, double y, int button) {
        screen.mouseClicked(x, y, button);
    }

    static void release(Screen screen, double x, double y, int button) {
        screen.mouseReleased(x, y, button);
    }

    static void type(Screen screen, String text) {
        for (char c : text.toCharArray()) screen.charTyped(c, 0);
    }

    static void enter(Screen screen) {
        screen.keyPressed(InputConstants.KEY_RETURN, 0, 0);
    }

    static KeyMapping key(String name, int key) {
        return KeyBindingHelper.registerKeyBinding(new KeyMapping(name, key, "key.category.sceneshot.main"));
    }

    /** Calls back when a key goes down while a menu is open. */
    static void onMenuKey(KeyMapping key, Runnable then) {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenKeyboardEvents.afterKeyPress(screen).register((s, code, scan, mods) -> {
            if (key.matches(code, scan)) then.run();
        }));
    }

    /** Calls back every frame, to draw over the game and over menus. */
    static void onDraw(Consumer<Pen> draw) {
        HudRenderCallback.EVENT.register((g, time) -> draw.accept(pen(g)));
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterRender(screen).register((s, g, x, y, delta) -> draw.accept(pen(g))));
    }

    private static Pen pen(GuiGraphics g) {
        return new Pen() {
            @Override
            public int width() {
                return g.guiWidth();
            }

            @Override
            public void box(int x, int y, int x2, int y2, int color) {
                g.fill(x, y, x2, y2, color);
            }

            @Override
            public void text(Component text, int x, int y, int color) {
                g.drawString(MC.font, text, x, y, color, false);
            }
        };
    }

    /** A picture for a menu. Takes over the image; forget() frees it. */
    static AbstractWidget picture(String name, NativeImage image, int width, int height) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("sceneshot", "picture/" + name);
        MC.getTextureManager().register(id, new DynamicTexture(image));
        return ImageWidget.texture(width, height, id, width, height);
    }

    static void forget(String name) {
        MC.getTextureManager().release(ResourceLocation.fromNamespaceAndPath("sceneshot", "picture/" + name));
    }

    static void openFolder(Path folder) {
        Util.getPlatform().openPath(folder);
    }
}
