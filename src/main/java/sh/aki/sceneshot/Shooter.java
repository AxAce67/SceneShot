package sh.aki.sceneshot;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.platform.Window;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;

/** Sets up a scene, takes its picture and puts the player's game back. Pictures go to screenshots/sceneshot. */
final class Shooter {
    private static final Minecraft MC = Minecraft.getInstance();
    private final Game game;
    private final Config config;
    final Path scenes;
    private final Path pictures;

    Shooter(Game game, Config config, Path scenes, Path pictures) {
        this.game = game;
        this.config = config;
        this.scenes = scenes;
        this.pictures = pictures;
    }

    private record Before(double x, double y, double z, float yaw, float pitch, String dimension, String mode, boolean hideGui, int fov, int width, int height) {}

    /** The scene the player is looking at now. */
    Scene here() {
        return game.on(() -> {
            Game.connection();
            Scene s = new Scene();
            var p = MC.player;
            s.at = new double[] {round(p.getX(), 100), round(p.getY(), 100), round(p.getZ(), 100)};
            s.look = new float[] {(float) round(net.minecraft.util.Mth.wrapDegrees(p.getYRot()), 10), (float) round(p.getXRot(), 10)};
            s.dimension = MC.level.dimension().location().toString();
            s.time = String.valueOf(Math.floorMod(MC.level.getDayTime(), 24000L));
            s.weather = MC.level.isThundering() ? "thunder" : MC.level.isRaining() ? "rain" : "clear";
            s.gamemode = "spectator";
            return s;
        });
    }

    private static double round(double v, int parts) {
        return Math.round(v * parts) / (double) parts;
    }

    /** Takes one scene's picture; the one from last time moves to the folder "previous". */
    synchronized Path shoot(String name) throws IOException {
        Scene scene = Scene.load(scenes, name);
        Before before = game.act(() -> {
            Game.connection();
            var p = MC.player;
            Window w = MC.getWindow();
            return new Before(p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), MC.level.dimension().location().toString(), MC.gameMode.getPlayerMode().getName(), MC.options.hideGui, MC.options.fov().get(), w.getScreenWidth(), w.getScreenHeight());
        });
        try {
            for (String c : scene.setup()) game.command(c);
            if (scene.at != null && !game.waitFor(() -> MC.player != null && MC.player.position().distanceToSqr(scene.at[0], scene.at[1], scene.at[2]) < 4, 5, true)) {
                throw new Game.Refused("The game did not move the player to the scene. Cheats (single player) or operator rights are needed.");
            }
            game.doIt(() -> {
                if (config.width > 0 && config.height > 0) size(config.width, config.height);
                if (scene.fov != null) MC.options.fov().set(scene.fov);
                MC.gui.getChat().clearMessages(false);
                MC.setScreen(null);
                MC.options.hideGui = scene.hideHud;
            });
            game.waitTicks(20);
            game.waitFor(() -> MC.getOverlay() == null && MC.levelRenderer.hasRenderedAllSections(), 20, true);
            for (String c : scene.commands) game.command(c);
            game.waitTicks((int) Math.round(scene.wait * 20) + (scene.commands.isEmpty() ? 0 : 10));
            game.doIt(() -> MC.getToastManager().clear());
            Path file = pictures.resolve(name + ".png");
            try (NativeImage image = game.picture()) {
                Files.createDirectories(pictures.resolve("previous"));
                if (Files.exists(file)) Files.move(file, pictures.resolve("previous").resolve(name + ".png"), StandardCopyOption.REPLACE_EXISTING);
                image.writeToFile(file);
            }
            return file;
        } finally {
            restore(before, scene);
        }
    }

    private void restore(Before b, Scene scene) {
        game.run(() -> {
            MC.options.hideGui = b.hideGui;
            if (scene.fov != null) MC.options.fov().set(b.fov);
            if (config.width > 0 && !MC.getWindow().isFullscreen()) MC.getWindow().setWindowed(b.width, b.height);
        });
        if (game.stopped || game.on(() -> MC.player == null)) return;
        if (scene.at != null) game.command("execute in " + b.dimension + " run tp @s " + b.x + " " + b.y + " " + b.z + " " + b.yaw + " " + b.pitch);
        if (scene.gamemode != null) game.command("gamemode " + b.mode);
    }

    /** Makes the picture this many pixels; on a Retina screen the window itself is half that. */
    private static void size(int width, int height) {
        Window w = MC.getWindow();
        if (w.isFullscreen()) return;
        double scale = Math.max(1, w.getWidth() / (double) Math.max(1, w.getScreenWidth()));
        w.setWindowed((int) Math.round(width / scale), (int) Math.round(height / scale));
    }
}
