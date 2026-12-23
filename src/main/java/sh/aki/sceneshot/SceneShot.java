package sh.aki.sceneshot;

import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.argument;
import static net.fabricmc.fabric.api.client.command.v2.ClientCommandManager.literal;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** SceneShot: pictures from saved scenes, and an MCP server through which an AI app sees and uses the game. */
public final class SceneShot implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("SceneShot");
    private static final Minecraft MC = Minecraft.getInstance();
    private Config config;
    private Game game;
    private Shooter shooter;
    private McpServer server;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        Path dir = loader.getConfigDir().resolve("sceneshot");
        try {
            config = Config.load(dir.resolve("config.json"));
        } catch (IOException e) {
            LOG.error("SceneShot is off: {}", e.getMessage());
            return;
        }
        game = new Game(config);
        shooter = new Shooter(game, config, dir.resolve("scenes"), loader.getGameDir().resolve("screenshots").resolve("sceneshot"));
        Tools tools = new Tools(game, config, shooter);
        String version = loader.getModContainer("sceneshot").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> {
            if (!config.mcp) return;
            try {
                server = new McpServer(config.port, config.token, version, tools::list, tools::call);
                LOG.info("AI apps can connect at http://127.0.0.1:{}/mcp", server.port());
            } catch (IOException e) {
                LOG.error("AI apps cannot connect: port {} is not free ({})", config.port, e.getMessage());
            }
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            if (server != null) server.close();
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) tools.heard(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> tools.heard(message.getString()));
        registerStopKey();
        HudElementRegistry.addLast(ResourceLocation.fromNamespaceAndPath("sceneshot", "note"), (g, time) -> note(g));
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenEvents.afterRender(screen).register((s, g, x, y, delta) -> note(g)));
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(commands()));
    }

    private void registerStopKey() {
        KeyMapping stop = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.sceneshot.stop", InputConstants.KEY_F10, "SceneShot"));
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            game.tick();
            while (stop.consumeClick()) stopped(!game.stopped);
        });
        ScreenEvents.AFTER_INIT.register((mc, screen, w, h) -> ScreenKeyboardEvents.afterKeyPress(screen).register((s, key, scan, mods) -> {
            if (stop.matches(key, scan) && !game.acting) stopped(!game.stopped);
        }));
    }

    private void stopped(boolean on) {
        if (on) game.stop(); else game.stopped = false;
        say(Component.translatable(on ? "sceneshot.stopped" : "sceneshot.started"));
    }

    private static void say(Component text) {
        if (MC.player != null) MC.player.displayClientMessage(text, false);
    }

    /** "AI is using the game", at the top while it is. */
    private void note(GuiGraphics g) {
        if (game.capturing || game.stopped || System.currentTimeMillis() - game.lastAct > 4000) return;
        Component text = Component.translatable("sceneshot.acting", KeyMapping.createNameSupplier("key.sceneshot.stop").get());
        int w = MC.font.width(text), x = (g.guiWidth() - w) / 2;
        g.fill(x - 6, 4, x + w + 6, 19, 0xC0101012);
        g.drawString(MC.font, text, x, 8, 0xFFFFFFFF, false);
    }

    // ---- /sceneshot ----

    private LiteralArgumentBuilder<FabricClientCommandSource> commands() {
        return literal("sceneshot").executes(c -> tell(c.getSource(), Component.translatable("sceneshot.help")))
                .then(literal("save").then(argument("name", StringArgumentType.word()).executes(c -> save(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(literal("shoot").then(argument("name", StringArgumentType.word())
                        .suggests((c, b) -> {
                            names().forEach(b::suggest);
                            return b.suggest("all").buildFuture();
                        })
                        .executes(c -> shoot(c.getSource(), StringArgumentType.getString(c, "name")))))
                .then(literal("list").executes(c -> tell(c.getSource(), names().isEmpty() ? Component.translatable("sceneshot.none") : Component.literal(String.join(", ", names())))))
                .then(literal("connect").executes(c -> connect(c.getSource())))
                .then(literal("allow").executes(c -> allow(c.getSource())))
                .then(literal("stop").executes(c -> toggle(true)))
                .then(literal("start").executes(c -> toggle(false)));
    }

    private static int tell(FabricClientCommandSource to, Component text) {
        to.sendFeedback(text);
        return 1;
    }

    /** These commands are the player's; an AI app typing them into the chat box is turned away. */
    private boolean byPlayer(FabricClientCommandSource from) {
        if (!game.acting) return true;
        from.sendError(Component.translatable("sceneshot.player-only"));
        return false;
    }

    private List<String> names() {
        try {
            return Scene.names(shooter.scenes);
        } catch (IOException e) {
            LOG.warn("Cannot read the scenes", e);
            return List.of();
        }
    }

    private int save(FabricClientCommandSource from, String name) {
        worker(() -> {
            shooter.here().save(shooter.scenes, name);
            MC.execute(() -> tell(from, Component.translatable("sceneshot.saved", name)));
        }, from);
        return 1;
    }

    private int shoot(FabricClientCommandSource from, String name) {
        worker(() -> {
            for (String n : name.equals("all") ? names() : List.of(name)) {
                Path file = shooter.shoot(n);
                MC.execute(() -> tell(from, Component.translatable("sceneshot.shot", file.getFileName().toString())));
            }
        }, from);
        return 1;
    }

    private int connect(FabricClientCommandSource from) {
        if (!byPlayer(from)) return 0;
        MC.keyboardHandler.setClipboard("claude mcp add --transport http sceneshot http://127.0.0.1:" + config.port + "/mcp --header \"Authorization: Bearer " + config.token + "\"");
        return tell(from, Component.translatable("sceneshot.connect"));
    }

    private int allow(FabricClientCommandSource from) {
        if (!byPlayer(from)) return 0;
        if (MC.hasSingleplayerServer() || MC.getCurrentServer() == null) return tell(from, Component.translatable("sceneshot.allowed-already"));
        String host = Config.host(MC.getCurrentServer().ip);
        if (config.allows(host)) return tell(from, Component.translatable("sceneshot.allowed-already"));
        config.servers.add(host);
        try {
            config.save();
        } catch (IOException e) {
            LOG.warn("Cannot save the settings", e);
        }
        return tell(from, Component.translatable("sceneshot.allowed", host));
    }

    private int toggle(boolean stop) {
        if (game.acting) return 0;
        stopped(stop);
        return 1;
    }

    private interface Work {
        void run() throws Exception;
    }

    private void worker(Work work, FabricClientCommandSource from) {
        Thread t = new Thread(() -> {
            try {
                work.run();
            } catch (Exception e) {
                if (!(e instanceof Game.Refused || e instanceof IllegalArgumentException)) LOG.warn("SceneShot failed", e);
                MC.execute(() -> from.sendError(Component.literal(String.valueOf(e.getMessage()))));
            }
        }, "SceneShot");
        t.setDaemon(true);
        t.start();
    }
}
