package sh.aki.sceneshot;

import com.mojang.blaze3d.Blaze3D;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageWidget;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import net.minecraft.client.renderer.chunk.CompiledSectionMesh;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.Level;

/** The parts of the game whose names differ between Minecraft versions; this one is for 26.4. */
final class Mc {
    private static final Minecraft MC = Minecraft.getInstance();

    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath("sceneshot", "main"));
    private static final Map<String, TextureResources> PICTURES = new HashMap<>();

    /** Draws the note over the game. */
    interface Pen {
        int width();

        void box(int x, int y, int x2, int y2, int color);

        void text(Component text, int x, int y, int color);
    }

    private Mc() {}

    static Screen screen() {
        return MC.gui.screen();
    }

    static void open(Screen screen) {
        MC.gui.setScreen(screen);
    }

    /** Whether the loading screen covers the game. */
    static boolean loading() {
        return MC.gui.overlay() != null;
    }

    /** How many pieces of the world wait to be drawn; none where another mod draws it. */
    static int undrawn() {
        var work = MC.levelRenderer.sectionRenderDispatcher();
        return work == null ? 0 : work.getCompileQueueSize();
    }

    /** How many pieces of the world are in view, or -1 while one of them was never drawn; 0 where another mod draws it. */
    static int inView() {
        var pieces = MC.levelRenderer.visibleSections();
        for (var p : pieces) if (p.getSectionMesh() == CompiledSectionMesh.UNCOMPILED) return -1;
        return pieces.size();
    }

    static RenderTarget target() {
        return MC.gameRenderer.mainRenderTarget();
    }

    static boolean hudHidden() {
        return MC.gui.hud.isHidden();
    }

    static void hideHud(boolean hide) {
        if (hudHidden() != hide) MC.gui.hud.toggle();
    }

    static void clearMessages(boolean chat) {
        if (chat) MC.gui.hud.getChat().clearMessages(false);
        MC.gui.toastManager().clear();
    }

    static void tell(Component text) {
        MC.player.sendSystemMessage(text);
    }

    static String dimension(Level level) {
        return level.dimension().identifier().toString();
    }

    static long time(Level level) {
        return level.getOverworldClockTime();
    }

    /** Draws the game this many pixels large; the window shows it scaled. */
    static void drawSize(int width, int height) {
        MC.getWindow().setWidth(width);
        MC.getWindow().setHeight(height);
        target().resize(width, height);
        MC.resizeGui();
    }

    /** What the window shows now; the caller closes the image. */
    static void capture(Consumer<NativeImage> then) {
        Screenshot.takeScreenshot(target(), then);
    }

    /** The picture's colours, red in the high bits. */
    static int[] pixels(NativeImage image) {
        return image.getPixels();
    }

    static void copyPixel(NativeImage from, int x, int y, NativeImage to, int toX, int toY) {
        to.setPixel(toX, toY, from.getPixel(x, y));
    }

    static void holdSlot(int slot) {
        MC.player.getInventory().setSelectedSlot(slot);
    }

    /** Whether it is something to press; item slots are listed on their own. */
    static boolean visible(AbstractWidget widget) {
        return widget.isVisible() && !(widget instanceof SlotWidget) && !(widget instanceof SlotGroup);
    }

    /** Whether the server lets the player use this command. */
    static boolean canUse(String command) {
        return MC.getConnection().commandSuggestions().dispatcher.getRoot().getChild(command) != null;
    }

    /** The slot the mouse is on, or null. */
    static Slot hovered(AbstractContainerScreen<?> screen) {
        return screen.getHoveredSlot() == null ? null : screen.getHoveredSlot().slot();
    }

    static void clickSlot(AbstractContainerMenu menu, int slot, int button, boolean shift) {
        MC.gameMode.handleContainerInput(menu.containerId, slot, button, shift ? ContainerInput.QUICK_MOVE : ContainerInput.PICKUP, MC.player);
    }

    static void press(Screen screen, double x, double y, int button) {
        screen.mouseClicked(new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0)), false);
    }

    static void release(Screen screen, double x, double y, int button) {
        screen.mouseReleased(new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0)));
    }

    static void type(Screen screen, String text) {
        text.codePoints().forEach(c -> screen.charTyped(new CharacterEvent(c)));
    }

    static void enter(Screen screen) {
        screen.keyPressed(new KeyEvent(InputConstants.KEY_RETURN, 0, 0, false));
    }

    static KeyMapping key(String name, int key) {
        return KeyMappingHelper.registerKeyMapping(new KeyMapping(name, key, CATEGORY));
    }

    /** Calls back when a key goes down while a menu is open. */
    static void onMenuKey(KeyMapping key, Runnable then) {
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenKeyboardEvents.afterKeyPress(screen).register((s, event) -> {
            if (key.matches(event)) then.run();
        }));
    }

    /** Calls back every frame, to draw over the game and over menus. */
    static void onDraw(Consumer<Pen> draw) {
        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("sceneshot", "note"), g -> draw.accept(pen(g)));
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterExtract(screen).register((s, g) -> draw.accept(pen(g))));
    }

    private static Pen pen(GuiGraphicsExtractor g) {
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
                g.text(MC.font, text, x, y, color, false);
            }
        };
    }

    /** A picture for a menu. Takes over the image; forget() frees it. */
    static AbstractWidget picture(String name, NativeImage image, int width, int height) {
        Identifier id = Identifier.fromNamespaceAndPath("sceneshot", "picture/" + name);
        try (image) {
            TextureResources texture = TextureResources.from2dImage(() -> "SceneShot " + name, image);
            PICTURES.put(name, texture);
            MC.getTextureManager().registerProvider(id, new ExternalTextureProvider(texture));
        }
        return ImageWidget.texture(width, height, id, width, height);
    }

    static void forget(String name) {
        MC.getTextureManager().release(Identifier.fromNamespaceAndPath("sceneshot", "picture/" + name));
        // The game frees only the textures it made itself.
        TextureResources texture = PICTURES.remove(name);
        if (texture != null) texture.close();
    }

    static void openFolder(Path folder) {
        Blaze3D.openPath(folder);
    }
}
