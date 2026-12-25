package sh.aki.sceneshot;

import com.mojang.blaze3d.platform.NativeImage;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.Slot;

/**
 * Sets up scenes, takes their pictures and puts the player's game back. Pictures go to screenshots/sceneshot, the ones
 * from last time to its folder "previous", and both side by side to "compare".
 */
final class Shooter {
    /** A picture taken. compare is null the first time; percent is how much changed since the last one. */
    record Shot(String scene, String language, Path file, Path compare, double percent) {}

    private static final Minecraft MC = Minecraft.getInstance();
    private final Game game;
    private final Config config;
    final Path scenes;
    final Path pictures;
    /** What scenes have asked the server for since the shoot began; it may still be on its way when things are put back. */
    private boolean moved, travelled, changedMode;

    Shooter(Game game, Config config, Path scenes, Path pictures) {
        this.game = game;
        this.config = config;
        this.scenes = scenes;
        this.pictures = pictures;
    }

    /** What to put back afterwards. */
    private record Before(ClientPacketListener world, double x, double y, double z, float yaw, float pitch, String dimension, String mode, boolean hudHidden, int fov, int guiScale, CloudStatus clouds, String language, int width, int height, double mouseX, double mouseY) {}

    /** The scene the player is looking at now. */
    Scene here() {
        return game.on(() -> {
            Game.connection();
            Scene s = new Scene();
            var p = MC.player;
            s.at = new double[] {round(p.getX(), 100), round(p.getY(), 100), round(p.getZ(), 100)};
            s.look = new float[] {(float) round(Mth.wrapDegrees(p.getYRot()), 10), (float) round(p.getXRot(), 10)};
            s.dimension = Mc.dimension(MC.level);
            s.time = String.valueOf(Math.floorMod(Mc.time(MC.level), 24000L));
            s.weather = MC.level.isThundering() ? "thunder" : MC.level.isRaining() ? "rain" : "clear";
            s.gamemode = "spectator";
            return s;
        });
    }

    private static double round(double v, int parts) {
        return Math.round(v * parts) / (double) parts;
    }

    /** Moves the player to a scene and leaves them there. */
    synchronized void visit(String name) throws IOException {
        Scene scene = Scene.load(scenes, name);
        scene.gamemode = null;
        setUp(scene);
    }

    /** Takes the pictures of these scenes, in every language of the settings if asked, telling of each as it is done. */
    synchronized void shoot(List<String> names, boolean everyLanguage, Consumer<Shot> done) throws IOException {
        // Read them all first, so a mistake in the last file does not show only after the others are taken.
        for (String n : names) Scene.load(scenes, n);
        List<String> languages = everyLanguage && !config.languages.isEmpty() ? config.languages : List.of("");
        for (String l : languages) {
            if (!l.isEmpty() && game.on(() -> MC.getLanguageManager().getLanguage(l) == null)) throw new Game.Refused("There is no language called " + l + ".");
        }
        Before before = game.act(() -> {
            ClientPacketListener world = Game.connection();
            var p = MC.player;
            if (p.isDeadOrDying()) throw new Game.Refused("The player is dead. Respawn first.");
            return new Before(world, p.getX(), p.getY(), p.getZ(), p.getYRot(), p.getXRot(), Mc.dimension(MC.level), MC.gameMode.getPlayerMode().getName(), Mc.hudHidden(), MC.options.fov().get(), MC.options.guiScale().get(), MC.options.cloudStatus().get(), MC.options.languageCode, MC.getWindow().getWidth(), MC.getWindow().getHeight(), MC.mouseHandler.xpos, MC.mouseHandler.ypos);
        });
        moved = travelled = changedMode = false;
        game.shooting = true;
        try {
            for (String l : languages) {
                if (!l.isEmpty()) language(l);
                for (String n : names) done.accept(one(n, Scene.load(scenes, n), l, before));
            }
        } finally {
            try {
                restore(before);
            } finally {
                game.shooting = false;
            }
        }
    }

    /** Runs the scene's commands, if the player may use them; the server tells the game which ones that are. */
    private void setUp(Scene scene) {
        List<String> commands = scene.setup();
        game.doIt(() -> {
            Game.connection();
            for (String c : commands) {
                String name = c.split(" ")[0];
                if (!Mc.canUse(name)) throw new Game.Refused("You cannot use /" + name + " here. Scenes need cheats (single player) or operator rights.");
            }
        });
        moved |= scene.at != null;
        travelled |= scene.at != null && scene.dimension != null;
        changedMode |= scene.gamemode != null;
        for (String c : commands) game.command(c);
    }

    /** True while the player is alive and in the world the shoot began in; otherwise the shoot ends here. */
    private boolean still(Before before) {
        if (game.stopped) throw new Game.Refused("Stopped by the player.");
        if (MC.getConnection() != before.world || MC.player == null || MC.level == null) throw new Game.Refused("The world was left, so no picture was taken.");
        if (MC.player.isDeadOrDying()) throw new Game.Refused("The player died, so no picture was taken.");
        return true;
    }

    /** Puts the player exactly where the scene says, in case a key or the mouse moved them a little. */
    private static void aim(Scene scene) {
        var p = MC.player;
        if (scene.look != null) {
            p.setYRot(scene.look[0]);
            p.setXRot(scene.look[1]);
        }
        if (scene.at != null && p.isSpectator()) {
            p.setDeltaMovement(0, 0, 0);
            p.setPos(scene.at[0], scene.at[1], scene.at[2]);
        }
    }

    /** Puts the mouse on a slot of the open menu, or out of the way. The real pointer stays where it is. */
    static void point(Integer slot) {
        double x = 0, y = 0;
        if (slot != null) {
            if (!(Mc.screen() instanceof AbstractContainerScreen<?> menu)) throw new Game.Refused("The scene has a slot to hover over, but its commands opened no menu with slots.");
            if (slot >= menu.getMenu().slots.size()) throw new Game.Refused("The menu has no slot " + slot + ".");
            Slot s = menu.getMenu().slots.get(slot);
            x = (menu.leftPos + s.x + 8.0) * MC.getWindow().getScreenWidth() / MC.getWindow().getGuiScaledWidth();
            y = (menu.topPos + s.y + 8.0) * MC.getWindow().getScreenHeight() / MC.getWindow().getGuiScaledHeight();
        }
        MC.mouseHandler.xpos = x;
        MC.mouseHandler.ypos = y;
    }

    /**
     * True once the world is drawn and has been so for a while. Right after a jump there is nothing to draw because nothing
     * arrived yet, so what arrived and what is in view has to stay the same. Where there is water in view, the game sorts up
     * to 15 pieces of it again every frame, so its list of work never gets empty.
     */
    private static boolean drawn(int[] calm) {
        int inView = Mc.inView(), arrived = MC.level.getChunkSource().getLoadedChunksCount();
        boolean done = MC.levelRenderer.hasRenderedAllSections() || inView > 0 && Mc.undrawn() <= 15;
        calm[0] = done && inView >= 0 && inView == calm[1] && arrived == calm[2] ? calm[0] + 1 : 0;
        calm[1] = inView;
        calm[2] = arrived;
        return calm[0] >= 20;
    }

    private static String full(String name) {
        return name.contains(":") ? name : "minecraft:" + name;
    }

    /** Closes the open screen, and tells the server when it is a menu; it would keep that menu open otherwise. */
    private static void closeMenu() {
        if (MC.player.containerMenu != MC.player.inventoryMenu) MC.player.closeContainer();
        Mc.open(null);
    }

    private void pause(int ticks, Before before) {
        long until = game.ticks() + ticks;
        game.waitFor(() -> still(before) && game.ticks() >= until, 10 + ticks / 10);
    }

    private Shot one(String name, Scene scene, String language, Before before) throws IOException {
        setUp(scene);
        if (scene.at != null && !game.waitFor(() -> still(before) && (scene.dimension == null || Mc.dimension(MC.level).equals(full(scene.dimension))) && MC.player.position().distanceToSqr(scene.at[0], scene.at[1], scene.at[2]) < 4, 5)) {
            throw new Game.Refused("The game did not move the player to the scene. Is another plugin or mod holding them back?");
        }
        int width = scene.size == null ? config.width : scene.size[0], height = scene.size == null ? config.height : scene.size[1];
        // Very large pictures are drawn as they are: twice their size may be more than the graphics card can hold.
        int times = config.smooth && width * 2 <= Scene.MAX_SIDE && height * 2 <= Scene.MAX_SIDE ? 2 : 1;
        game.doIt(() -> {
            closeMenu();
            MC.options.fov().set(scene.fov == null ? before.fov : scene.fov);
            MC.options.cloudStatus().set(Boolean.FALSE.equals(scene.clouds) ? CloudStatus.OFF : before.clouds);
            Mc.hideHud(scene.hideHud);
            // The largest scale the option takes depends on the size, so the size goes first; then again, for the new scale.
            Mc.drawSize(width * times, height * times);
            MC.options.guiScale().set((scene.guiScale == null ? before.guiScale : scene.guiScale) * times);
            Mc.drawSize(width * times, height * times);
            // So that moving the mouse does not turn the player meanwhile.
            MC.mouseHandler.releaseMouse();
        });
        pause(20, before);
        int[] calm = {0, 0, 0};
        game.waitFor(() -> still(before) && !Mc.loading() && drawn(calm), 20);
        game.doIt(() -> Mc.clearMessages(!scene.keepChat));
        for (String c : scene.commands) game.command(c);
        pause((int) Math.round(scene.wait * 20) + (scene.commands.isEmpty() ? 0 : 10), before);

        game.doIt(() -> {
            aim(scene);
            point(scene.hover);
        });
        pause(4, before);

        Path dir = language.isEmpty() ? pictures : pictures.resolve(language);
        Path file = dir.resolve(name + ".png"), previous = dir.resolve("previous").resolve(name + ".png"), compare = dir.resolve("compare").resolve(name + ".png");
        try (NativeImage image = game.picture()) {
            if (image.getWidth() != width * times || image.getHeight() != height * times) throw new Game.Refused("The window changed size while the picture was taken. Try again.");
            Files.createDirectories(dir.resolve("previous"));
            Files.createDirectories(dir.resolve("compare"));
            BufferedImage picture = Game.shrink(Game.buffered(image), times);
            // Written whole before it takes the old one's place, so a full disk does not cost that one too.
            Path fresh = dir.resolve(name + ".tmp");
            ImageIO.write(picture, "png", fresh.toFile());
            boolean first = !Files.exists(file);
            if (!first) Files.move(file, previous, StandardCopyOption.REPLACE_EXISTING);
            Files.move(fresh, file);
            BufferedImage old = first ? null : ImageIO.read(previous.toFile());
            if (old == null) return new Shot(name, language, file, null, 0);
            Compare.Result r = Compare.of(old, picture);
            ImageIO.write(r.image(), "png", compare.toFile());
            return new Shot(name, language, file, compare, r.percent());
        }
    }

    private void language(String code) {
        var done = game.act(() -> {
            if (MC.options.languageCode.equals(code)) return null;
            MC.getLanguageManager().setSelected(code);
            MC.options.languageCode = code;
            MC.options.broadcastOptions();
            return MC.reloadResourcePacks();
        });
        if (done != null) Game.await(done, 60);
    }

    /** Puts everything back that still can be, also after an error, a lost connection or the stop key. */
    private void restore(Before b) {
        boolean language = game.on(() -> {
            MC.mouseHandler.xpos = b.mouseX;
            MC.mouseHandler.ypos = b.mouseY;
            Mc.hideHud(b.hudHidden);
            MC.options.fov().set(b.fov);
            MC.options.cloudStatus().set(b.clouds);
            MC.options.guiScale().set(b.guiScale);
            if (MC.getWindow().getWidth() != b.width || MC.getWindow().getHeight() != b.height) Mc.drawSize(b.width, b.height);
            if (MC.getConnection() == b.world && MC.player != null) {
                closeMenu();
                // Only what changed: a scene that just shows something needs no rights, and these commands do.
                boolean away = travelled || !Mc.dimension(MC.level).equals(b.dimension);
                if (moved || away || MC.player.position().distanceToSqr(b.x, b.y, b.z) > 0.0001) {
                    b.world.sendCommand((away ? "execute in " + b.dimension + " run " : "") + "tp @s " + Scene.num(b.x) + " " + Scene.num(b.y) + " " + Scene.num(b.z) + " " + Scene.num(b.yaw) + " " + Scene.num(b.pitch));
                }
                MC.player.setYRot(b.yaw);
                MC.player.setXRot(b.pitch);
                if (changedMode || !MC.gameMode.getPlayerMode().getName().equals(b.mode)) b.world.sendCommand("gamemode " + b.mode);
            }
            if (MC.options.languageCode.equals(b.language)) return false;
            MC.getLanguageManager().setSelected(b.language);
            MC.options.languageCode = b.language;
            MC.options.broadcastOptions();
            return true;
        });
        if (language) Game.await(game.on(MC::reloadResourcePacks), 60);
    }
}
