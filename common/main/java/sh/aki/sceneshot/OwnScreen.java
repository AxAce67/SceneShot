package sh.aki.sceneshot;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** SceneShot's own menus. AI apps cannot use them. */
abstract class OwnScreen extends Screen {
    static final Minecraft MC = Minecraft.getInstance();
    final SceneShot mod;

    OwnScreen(SceneShot mod, String title) {
        super(Component.translatable(title));
        this.mod = mod;
    }

    final Button button(String key, int x, int y, int w, Runnable then) {
        return addRenderableWidget(Button.builder(Component.translatable(key), b -> then.run()).bounds(x, y, w, 20).build());
    }

    /** A line of text, its middle at x. */
    final void line(Component text, int x, int y) {
        int w = MC.font.width(text);
        addRenderableWidget(new StringWidget(x - w / 2, y, w, 10, text, MC.font));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
