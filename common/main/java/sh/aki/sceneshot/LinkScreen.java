package sh.aki.sceneshot;

import net.minecraft.network.chat.Component;

/** Connecting an AI app: whether the door is open, and the settings to copy into the app. */
final class LinkScreen extends OwnScreen {
    private String copied;

    LinkScreen(SceneShot mod) {
        super(mod, "sceneshot.link");
    }

    @Override
    protected void init() {
        int x = width / 2 - 120, y = Math.max(20, height / 2 - 100);
        line(title, width / 2, y);
        line(mod.linkState(), width / 2, y + 20);
        line(Component.translatable("sceneshot.link.how"), width / 2, y + 34);
        button("sceneshot.link.claude", x, y + 54, 240, () -> copy(mod.claudeCommand(), "sceneshot.copied.claude"));
        button("sceneshot.link.json", x, y + 78, 240, () -> copy(mod.jsonSettings(), "sceneshot.copied.json"));
        button("sceneshot.link.new", x, y + 102, 240, () -> {
            mod.newToken();
            copied = "sceneshot.renewed";
            rebuildWidgets();
        });
        button(mod.config.mcp ? "sceneshot.link.off" : "sceneshot.link.on", x, y + 126, 240, () -> {
            mod.config.mcp = !mod.config.mcp;
            mod.saveConfig();
            mod.startServer();
            copied = null;
            rebuildWidgets();
        });
        button("sceneshot.link.done", x, y + 150, 240, () -> Mc.open(new ScenesScreen(mod)));
        line(Component.translatable(copied == null ? "sceneshot.link.secret" : copied), width / 2, y + 178);
    }

    private void copy(String text, String said) {
        MC.keyboardHandler.setClipboard(text);
        copied = said;
        rebuildWidgets();
    }
}
