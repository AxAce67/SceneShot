package sh.aki.sceneshot;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.command.v2.FabricClientCommandSource;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientConfigurationConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** SceneShot: pictures from saved scenes, and an MCP server through which an AI app sees and uses the game. */
public final class SceneShot implements ClientModInitializer {
    static final Logger LOG = LoggerFactory.getLogger("SceneShot");
    private static final Minecraft MC = Minecraft.getInstance();
    Config config;
    Shooter shooter;
    private Game game;
    private Tools tools;
    private McpServer server;
    /** Why AI apps cannot connect; null while they can, or while that is turned off. */
    private String problem;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        Path dir = loader.getConfigDir().resolve("sceneshot");
        try {
            config = Config.load(dir.resolve("config.json"));
        } catch (IOException e) {
            LOG.error("SceneShot is off: {}", e.getMessage());
            Component why = Component.translatable("sceneshot.off", String.valueOf(e.getMessage())).withStyle(ChatFormatting.RED);
            ClientPlayConnectionEvents.JOIN.register((handler, sender, mc) -> say(why));
            return;
        }
        game = new Game(config);
        shooter = new Shooter(game, config, dir.resolve("scenes"), loader.getGameDir().resolve("screenshots").resolve("sceneshot"));
        tools = new Tools(game, config, shooter);
        ClientLifecycleEvents.CLIENT_STARTED.register(mc -> startServer());
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            if (server != null) server.close();
            game.pauseAgain();
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, mc) -> game.sentOn = handler.isTransferring);
        ClientConfigurationConnectionEvents.DISCONNECT.register((handler, mc) -> game.sentOn = handler.isTransferring);
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (!overlay) tools.heard(message.getString());
        });
        ClientReceiveMessageEvents.CHAT.register((message, signed, sender, type, time) -> tools.heard(message.getString()));
        KeyMapping open = Mc.key("key.sceneshot.open", InputConstants.KEY_F9), stop = Mc.key("key.sceneshot.stop", InputConstants.KEY_F10);
        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            game.tick();
            while (stop.consumeClick()) toggle(!game.stopped);
            while (open.consumeClick()) Mc.open(new ScenesScreen(this));
        });
        Mc.onMenuKey(stop, () -> {
            if (!game.acting) toggle(!game.stopped);
        });
        Mc.onDraw(this::note);
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, access) -> dispatcher.register(commands()));
    }

    private int toggle(boolean stop) {
        if (game.acting) return 0;
        if (stop) game.stop(); else game.stopped = false;
        say(Component.translatable(stop ? "sceneshot.stopped" : "sceneshot.started"));
        return 1;
    }

    private static void say(Component text) {
        if (MC.player != null) Mc.tell(text);
    }

    /** "An AI app is using the game", at the top while one is. */
    private void note(Mc.Pen pen) {
        if (game.capturing || game.stopped || System.currentTimeMillis() - game.lastAct > 4000) return;
        Component text = Component.translatable("sceneshot.acting", KeyMapping.createNameSupplier("key.sceneshot.stop").get());
        int w = MC.font.width(text), x = (pen.width() - w) / 2;
        pen.box(x - 6, 4, x + w + 6, 19, 0xC0101012);
        pen.text(text, x, 8, 0xFFFFFFFF);
    }

    // ---- Connecting ----

    /** Opens the door for AI apps, or closes it, as the settings say. */
    void startServer() {
        if (server != null) server.close();
        server = null;
        problem = null;
        if (!config.mcp) return;
        String version = FabricLoader.getInstance().getModContainer("sceneshot").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
        try {
            server = new McpServer(config.port, config.token, version, tools::list, tools::call);
            LOG.info("AI apps can connect at {}", url());
        } catch (IOException e) {
            problem = String.valueOf(e.getMessage());
            LOG.error("AI apps cannot connect: port {} is not free ({}). Change it in config/sceneshot/config.json", config.port, problem);
        }
    }

    Component linkState() {
        if (server != null) return Component.translatable("sceneshot.state.on", String.valueOf(config.port)).withStyle(ChatFormatting.GREEN);
        return (problem != null ? Component.translatable("sceneshot.state.taken", String.valueOf(config.port)) : Component.translatable("sceneshot.state.off")).withStyle(ChatFormatting.RED);
    }

    void newToken() {
        config.newToken();
        saveConfig();
        startServer();
    }

    private String url() {
        return "http://127.0.0.1:" + config.port + "/mcp";
    }

    String claudeCommand() {
        return "claude mcp add --transport http sceneshot " + url() + " --header \"Authorization: Bearer " + config.token + "\"";
    }

    String jsonSettings() {
        JsonObject headers = new JsonObject(), one = new JsonObject(), servers = new JsonObject(), out = new JsonObject();
        headers.addProperty("Authorization", "Bearer " + config.token);
        one.addProperty("type", "http");
        one.addProperty("url", url());
        one.add("headers", headers);
        servers.add("sceneshot", one);
        out.add("mcpServers", servers);
        return Config.GSON.toJson(out);
    }

    void saveConfig() {
        try {
            config.save();
        } catch (IOException e) {
            LOG.warn("Cannot save the settings", e);
        }
    }

    // ---- Scenes ----

    List<String> names() {
        try {
            return Scene.names(shooter.scenes);
        } catch (IOException e) {
            LOG.warn("Cannot read the scenes", e);
            return List.of();
        }
    }

    int save(String name) {
        return work(() -> {
            shooter.here().keeping(shooter.scenes, name).save(shooter.scenes, name);
            tell(Component.translatable("sceneshot.saved", name));
        });
    }

    int visit(String name) {
        return work(() -> shooter.visit(name));
    }

    int shoot(List<String> names, boolean everyLanguage) {
        return work(() -> shooter.shoot(names, everyLanguage, shot -> {
            String what = (shot.language().isEmpty() ? "" : shot.language() + "/") + shot.scene();
            if (shot.compare() == null) tell(Component.translatable("sceneshot.shot", what));
            else if (shot.resized()) tell(Component.translatable("sceneshot.shot.resized", what));
            else tell(Component.translatable("sceneshot.shot.again", what, ScenesScreen.percent(shot.percent())));
        }));
    }

    void delete(String name) {
        try {
            if (Scene.validName(name)) Files.deleteIfExists(shooter.scenes.resolve(name + ".json"));
        } catch (IOException e) {
            LOG.warn("Cannot delete the scene {}", name, e);
        }
    }

    void openPictures() {
        try {
            Files.createDirectories(shooter.pictures);
            Mc.openFolder(shooter.pictures);
        } catch (IOException e) {
            LOG.warn("Cannot open {}", shooter.pictures, e);
        }
    }

    private static void tell(Component text) {
        MC.execute(() -> say(text));
    }

    private interface Work {
        void run() throws Exception;
    }

    /** Runs the player's order beside the game, which goes on meanwhile. */
    private int work(Work work) {
        Thread t = new Thread(() -> {
            try {
                work.run();
            } catch (Exception e) {
                if (!(e instanceof Game.Refused || e instanceof IllegalArgumentException)) LOG.warn("SceneShot failed", e);
                tell(Component.literal(String.valueOf(e.getMessage())).withStyle(ChatFormatting.RED));
            }
        }, "SceneShot");
        t.setDaemon(true);
        t.start();
        return 1;
    }

    // ---- /sceneshot ----

    private static LiteralArgumentBuilder<FabricClientCommandSource> literal(String name) {
        return LiteralArgumentBuilder.literal(name);
    }

    private RequiredArgumentBuilder<FabricClientCommandSource, String> scene(boolean all) {
        return RequiredArgumentBuilder.<FabricClientCommandSource, String>argument("name", StringArgumentType.word()).suggests((c, b) -> {
            names().stream().filter(n -> n.startsWith(b.getRemaining())).forEach(b::suggest);
            return all ? b.suggest("all").buildFuture() : b.buildFuture();
        });
    }

    private LiteralArgumentBuilder<FabricClientCommandSource> commands() {
        // The chat box closes after a command, so a menu has to open a moment later.
        return literal("sceneshot").requires(s -> true).executes(c -> later(() -> Mc.open(new ScenesScreen(this))))
                .then(literal("save").then(scene(false).executes(c -> save(StringArgumentType.getString(c, "name")))))
                .then(literal("shoot").then(scene(true).executes(c -> {
                    String n = StringArgumentType.getString(c, "name");
                    return shoot(n.equals("all") ? names() : List.of(n), config.everyLanguage);
                })))
                .then(literal("visit").then(scene(false).executes(c -> visit(StringArgumentType.getString(c, "name")))))
                .then(literal("connect").executes(c -> later(() -> Mc.open(new LinkScreen(this)))))
                .then(literal("allow").executes(c -> allow()))
                .then(literal("stop").executes(c -> toggle(true)))
                .then(literal("start").executes(c -> toggle(false)));
    }

    private int later(Runnable then) {
        if (game.acting) return 0;
        new Thread(() -> MC.execute(() -> MC.execute(then)), "SceneShot").start();
        return 1;
    }

    /** The player lets AI apps act on this server. An AI app typing it into the chat box is turned away. */
    private int allow() {
        if (game.acting) return 0;
        String at = game.server();
        if (at == null || config.allows(at)) {
            say(Component.translatable("sceneshot.allowed-already"));
            return 1;
        }
        String host = Config.host(at);
        config.servers.add(host);
        saveConfig();
        say(Component.translatable("sceneshot.allowed", host));
        return 1;
    }
}
