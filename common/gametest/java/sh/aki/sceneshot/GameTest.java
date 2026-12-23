package sh.aki.sceneshot;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.InputConstants;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CompletableFuture;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;

/** Plays through the mod in a real game: menus, pictures, an AI app, and everything that can go wrong meanwhile. */
public final class GameTest implements FabricClientGameTest {
    private ClientGameTestContext game;
    private SceneShot mod;

    /** What a shoot must leave as it was. */
    private record State(int width, int height, int fov, int guiScale, boolean hudHidden, String language, Object clouds) {}

    @Override
    public void runTest(ClientGameTestContext context) {
        game = context;
        try {
            TestSingleplayerContext world = context.worldBuilder().adjustSettings(s -> s.setAllowCommands(true)).create();
            context.waitFor(mc -> mc.player != null && mc.player.onGround(), 600);
            menus();
            pictures();
            steady();
            hovering();
            languages();
            aiApp();
            stopKey();
            death(world);
            leaving(world);
            noCheats();
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    private void menus() throws IOException {
        openMenu();
        for (String n : Scene.names(mod.shooter.scenes)) mod.delete(n);
        // Several versions may be tested at once.
        try (ServerSocket free = new ServerSocket(0)) {
            mod.config.port = free.getLocalPort();
        }
        openMenu();
        game.takeScreenshot("menu-empty");
        game.clickScreenButton("sceneshot.link");
        game.waitForScreen(LinkScreen.class);
        game.takeScreenshot("menu-link");
        game.clickScreenButton("sceneshot.link.json");
        String copied = game.computeOnClient(mc -> mc.keyboardHandler.getClipboard());
        check(copied.contains("Bearer " + mod.config.token), "the settings were not copied");
        String token = mod.config.token;
        game.clickScreenButton("sceneshot.link.new");
        check(!token.equals(mod.config.token), "the secret stayed the same");
        game.clickScreenButton("sceneshot.link.off");
        check(!mod.config.mcp, "AI apps were not turned off");
        game.clickScreenButton("sceneshot.link.on");
        close();
    }

    private void pictures() throws IOException {
        State before = state();
        game.runOnClient(mc -> mod.save("first"));
        game.waitFor(mc -> mod.names().contains("first"));
        Path picture = mod.shooter.pictures.resolve("first.png");
        Files.deleteIfExists(picture);
        openMenu();
        game.clickScreenButton("sceneshot.shoot");
        done(picture, before);
        var image = ImageIO.read(picture.toFile());
        check(image.getWidth() == mod.config.width && image.getHeight() == mod.config.height, "the picture is " + image.getWidth() + " x " + image.getHeight());

        Scene tall = Scene.load(mod.shooter.scenes, "first");
        tall.size = new int[] {600, 1000};
        tall.fov = 50;
        tall.guiScale = 1;
        tall.clouds = false;
        tall.save(mod.shooter.scenes, "tall");
        Path tallPicture = mod.shooter.pictures.resolve("tall.png"), compare = mod.shooter.pictures.resolve("compare").resolve("first.png");
        Files.deleteIfExists(tallPicture);
        Files.deleteIfExists(compare);
        openMenu();
        game.takeScreenshot("menu-scenes");
        game.clickScreenButton("sceneshot.all");
        done(tallPicture, before);
        check(Files.exists(compare), "no picture to compare");
        check(ImageIO.read(tallPicture.toFile()).getHeight() == 1000, "the scene's own size was not used");
        openMenu();
        game.takeScreenshot("menu-pictures");
        close();
    }

    /** Pictures of an unchanged world are the same, wherever the player was and whatever they do meanwhile. */
    private void steady() throws IOException {
        State before = state();
        Scene still = Scene.load(mod.shooter.scenes, "first");
        still.at = new double[] {3, -58, 4};
        still.look = new float[] {30, 20};
        still.gamemode = "spectator";
        still.time = "noon";
        still.clouds = false;
        still.wait = 1;
        still.save(mod.shooter.scenes, "steady");
        Path picture = mod.shooter.pictures.resolve("steady.png");
        Files.deleteIfExists(picture);
        game.runOnClient(mc -> mod.shoot(java.util.List.of("steady"), false));
        done(picture, before);
        var image = ImageIO.read(picture.toFile());
        Files.delete(picture);
        game.runOnClient(mc -> mod.shoot(java.util.List.of("steady"), false));
        game.waitFor(mc -> mc.player.isSpectator() && mc.getWindow().getWidth() == mod.config.width * 2);
        check(game.computeOnClient(mc -> mc.player.getX()) == 3, "the player is not where the scene says");
        game.runOnClient(mc -> mc.player.turn(200, 100));
        done(picture, before);
        double percent = Compare.of(image, ImageIO.read(picture.toFile())).percent();
        check(percent < 1, percent + "% changed though nothing did");
        mod.delete("steady");
    }

    private void languages() throws IOException {
        State before = state();
        Path last = mod.shooter.pictures.resolve(mod.config.languages.getLast()).resolve("first.png");
        Files.deleteIfExists(last);
        game.runOnClient(mc -> mod.shoot(java.util.List.of("first"), true));
        done(last, before);
        check(Files.exists(mod.shooter.pictures.resolve(mod.config.languages.getFirst()).resolve("first.png")), "one language is missing");

        language("ja_jp");
        openMenu();
        game.takeScreenshot("menu-scenes-ja");
        game.clickScreenButton("sceneshot.link");
        game.takeScreenshot("menu-link-ja");
        close();
        language("en_us");
    }

    private void hovering() {
        game.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
        game.runOnClient(mc -> Shooter.point(20));
        game.waitTicks(2);
        check(game.computeOnClient(mc -> ((InventoryScreen) Mc.screen()).hoveredSlot.index) == 20, "the mouse is not on the slot");
        game.runOnClient(mc -> Shooter.point(null));
        game.waitTicks(2);
        check(game.computeOnClient(mc -> ((InventoryScreen) Mc.screen()).hoveredSlot == null), "the mouse is still on a slot");
        close();
    }

    private void language(String code) {
        CompletableFuture<Void> loaded = game.computeOnClient(mc -> {
            mc.getLanguageManager().setSelected(code);
            mc.options.languageCode = code;
            return mc.reloadResourcePacks();
        });
        game.waitFor(mc -> loaded.isDone() && !Mc.loading(), 1200);
    }

    private void aiApp() {
        String answer = ask("take_scene", "{'name':'tall'}");
        check(answer.contains("\"image/jpeg\"") && !answer.contains("\"data\":\"\""), "take_scene gave no picture: " + answer.substring(0, Math.min(400, answer.length())));
        check(!ask("look", "{'yaw':90,'pitch':0}").contains("\"isError\":true"), "an AI app cannot look around");
        game.takeScreenshot("note");
        openMenu();
        check(ask("click", "{'x':10,'y':10}").contains("\"isError\":true"), "an AI app can use SceneShot's own menu");
        close();
        ask("chat", "{'message':'/sceneshot stop'}");
        check(!ask("look", "{'yaw':0,'pitch':0}").contains("\"isError\":true"), "an AI app can stop SceneShot");
    }

    private void stopKey() throws IOException {
        State before = state();
        Path picture = slowScene();
        game.getInput().pressKey(InputConstants.KEY_F10);
        settled(before);
        check(!Files.exists(picture), "the picture was taken all the same");
        check(ask("look", "{'yaw':0,'pitch':0}").contains("\"isError\":true"), "an AI app goes on after the stop key");
        game.getInput().pressKey(InputConstants.KEY_F10);
        game.waitTicks(3);
        check(!ask("look", "{'yaw':0,'pitch':0}").contains("\"isError\":true"), "the stop key does not start it again");
    }

    private void death(TestSingleplayerContext world) throws IOException {
        State before = state();
        Path picture = slowScene();
        world.getServer().runCommand("kill @a");
        settled(before);
        game.runOnClient(mc -> {
            if (mc.player.isDeadOrDying()) mc.player.respawn();
        });
        game.waitFor(mc -> mc.player != null && !mc.player.isDeadOrDying());
        Files.deleteIfExists(picture);
    }

    private void leaving(TestSingleplayerContext world) throws IOException {
        State before = state();
        Path picture = slowScene();
        world.close();
        settled(before);
        check(!Files.exists(picture), "there is a picture of a world that was left");
    }

    private void noCheats() throws IOException {
        TestSingleplayerContext world = game.worldBuilder().adjustSettings(s -> s.setAllowCommands(false)).create();
        game.waitFor(mc -> mc.player != null && mc.player.onGround(), 600);
        State before = state();
        Path picture = mod.shooter.pictures.resolve("first.png");
        Files.deleteIfExists(picture);
        String answer = ask("take_scene", "{'name':'first'}");
        check(answer.contains("cheats") && !Files.exists(picture), "a scene was taken without cheats: " + answer);
        settled(before);
        world.close();
    }

    /** Starts a shoot that takes long, and returns in the middle of it. */
    private Path slowScene() throws IOException {
        Scene slow = Scene.load(mod.shooter.scenes, "tall");
        slow.wait = 20;
        slow.save(mod.shooter.scenes, "slow");
        Path picture = mod.shooter.pictures.resolve("slow.png");
        Files.deleteIfExists(picture);
        game.runOnClient(mc -> mod.shoot(java.util.List.of("slow"), false));
        game.waitFor(mc -> mc.getWindow().getHeight() == 2000);
        game.waitTicks(30);
        return picture;
    }

    private void openMenu() {
        close();
        game.getInput().pressKey(InputConstants.KEY_F9);
        game.waitForScreen(ScenesScreen.class);
        mod = game.computeOnClient(mc -> ((OwnScreen) Mc.screen()).mod);
    }

    private void close() {
        game.setScreen(() -> null);
    }

    private State state() {
        return game.computeOnClient(GameTest::state);
    }

    private static State state(Minecraft mc) {
        return new State(mc.getWindow().getWidth(), mc.getWindow().getHeight(), mc.options.fov().get(), mc.options.guiScale().get(), Mc.hudHidden(), mc.options.languageCode, mc.options.cloudStatus().get());
    }

    private void done(Path picture, State before) {
        game.waitFor(mc -> Files.exists(picture), 1200);
        settled(before);
        game.waitFor(mc -> !mc.player.isSpectator());
    }

    private void settled(State before) {
        try {
            game.waitFor(mc -> state(mc).equals(before), 400);
        } catch (AssertionError e) {
            throw new AssertionError("Not put back: " + state() + " instead of " + before, e);
        }
        game.waitTicks(20);
    }

    /** Asks as an AI app does, over HTTP. */
    private String ask(String tool, String arguments) {
        JsonObject params = new JsonObject(), message = new JsonObject();
        params.addProperty("name", tool);
        params.add("arguments", JsonParser.parseString(arguments.replace('\'', '"')));
        message.addProperty("jsonrpc", "2.0");
        message.addProperty("id", 1);
        message.addProperty("method", "tools/call");
        message.add("params", params);
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + mod.config.port + "/mcp"))
                .header("Authorization", "Bearer " + mod.config.token).header("Content-Type", "application/json").header("Accept", "application/json, text/event-stream")
                .POST(HttpRequest.BodyPublishers.ofString(message.toString())).build();
        try (HttpClient http = HttpClient.newHttpClient()) {
            CompletableFuture<HttpResponse<String>> answer = http.sendAsync(request, HttpResponse.BodyHandlers.ofString());
            game.waitFor(mc -> answer.isDone(), 1200);
            return answer.join().body();
        }
    }

    private static void check(boolean right, String otherwise) {
        if (!right) throw new AssertionError(otherwise);
    }
}
