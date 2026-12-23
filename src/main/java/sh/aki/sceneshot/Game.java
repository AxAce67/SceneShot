package sh.aki.sceneshot;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.multiplayer.ServerData;

/** Work on the game from another thread: every call here runs on the game's own thread and waits for it. */
final class Game {
    /** Why something was not done, in words for the player or the AI app. */
    static final class Refused extends RuntimeException {
        private static final long serialVersionUID = 1L;

        Refused(String message) {
            super(message);
        }
    }

    private static final Minecraft MC = Minecraft.getInstance();
    private final Config config;
    /** Set by the player's stop key; nothing acts until they turn it off again. */
    volatile boolean stopped;
    /** When an AI app last did something, for the note on screen. */
    volatile long lastAct;
    /** True on the game thread while an AI app's action runs. */
    boolean acting;
    /** True while a picture is being taken, so the note stays out of it. */
    volatile boolean capturing;
    private Boolean pauseBefore;
    private volatile long ticks;

    Game(Config config) {
        this.config = config;
    }

    /** Called every client tick. */
    void tick() {
        ticks++;
        if (pauseBefore != null && System.currentTimeMillis() - lastAct > 60_000) {
            MC.options.pauseOnLostFocus = pauseBefore;
            pauseBefore = null;
        }
    }

    void stop() {
        stopped = true;
        KeyMapping.releaseAll();
    }

    <T> T on(Supplier<T> work) {
        CompletableFuture<T> done = new CompletableFuture<>();
        MC.execute(() -> {
            try {
                done.complete(work.get());
            } catch (Throwable t) {
                done.completeExceptionally(t);
            }
        });
        return await(done, 30);
    }

    void run(Runnable work) {
        on(() -> {
            work.run();
            return null;
        });
    }

    /** Runs something that changes the game, if the player and the server's place on the list allow it. */
    <T> T act(Supplier<T> work) {
        return on(() -> {
            check();
            lastAct = System.currentTimeMillis();
            // The game pauses when its window is not in front, which is where it is while an AI app works.
            if (pauseBefore == null) {
                pauseBefore = MC.options.pauseOnLostFocus;
                MC.options.pauseOnLostFocus = false;
            }
            acting = true;
            try {
                return work.get();
            } finally {
                acting = false;
            }
        });
    }

    void doIt(Runnable work) {
        act(() -> {
            work.run();
            return null;
        });
    }

    private void check() {
        if (stopped) throw new Refused("The player has stopped SceneShot. They can turn it on again with /sceneshot start.");
        if (MC.getConnection() == null || MC.hasSingleplayerServer()) return;
        ServerData server = MC.getCurrentServer();
        if (server == null || !config.allows(server.ip)) throw new Refused("SceneShot may not act on this server. The player can allow it with /sceneshot allow.");
    }

    static <T> T await(CompletableFuture<T> done, int seconds) {
        try {
            return done.get(seconds, TimeUnit.SECONDS);
        } catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException r) throw r;
            throw new IllegalStateException(e.getCause());
        } catch (TimeoutException e) {
            throw new Refused("The game did not answer in " + seconds + " seconds.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new Refused("Interrupted.");
        }
    }

    void waitTicks(int count) {
        long until = ticks + count;
        waitFor(() -> ticks >= until, 10 + count / 10, false);
    }

    /** Waits until something is true on the game thread; false if it took too long. */
    boolean waitFor(BooleanSupplier what, int seconds, boolean onGame) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (System.nanoTime() < end) {
            if (onGame ? on(what::getAsBoolean) : what.getAsBoolean()) return true;
            try {
                Thread.sleep(25);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new Refused("Interrupted.");
            }
        }
        return false;
    }

    /** Sends a command as the player, without the slash. SceneShot's own commands are the player's alone. */
    void command(String line) {
        String c = line.strip();
        if (c.startsWith("/")) c = c.substring(1).strip();
        if (c.isEmpty() || c.length() > 256) throw new Refused("A command needs 1 to 256 characters.");
        if (c.split("\\s", 2)[0].equalsIgnoreCase("sceneshot")) throw new Refused("Only the player can run /sceneshot.");
        String command = c;
        doIt(() -> connection().sendCommand(command));
    }

    static net.minecraft.client.multiplayer.ClientPacketListener connection() {
        if (MC.getConnection() == null || MC.player == null) throw new Refused("Not in a world.");
        return MC.getConnection();
    }

    /** Holds a game control down for a while. */
    void hold(KeyMapping key, int millis) {
        doIt(() -> key.setDown(true));
        try {
            for (long end = System.currentTimeMillis() + millis; !stopped && System.currentTimeMillis() < end; ) Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            run(() -> key.setDown(false));
        }
    }

    /** Presses a game control once, the way the key or button bound to it would. */
    void tap(KeyMapping key) {
        doIt(() -> {
            if (key.isUnbound()) throw new Refused(key.getName() + " has no key bound to it.");
            KeyMapping.click(InputConstants.getKey(key.saveString()));
        });
        waitTicks(2);
    }

    /** What the window shows now. The caller closes the image. */
    NativeImage picture() {
        capturing = true;
        try {
            waitTicks(4);
            CompletableFuture<NativeImage> done = new CompletableFuture<>();
            run(() -> Screenshot.takeScreenshot(MC.getMainRenderTarget(), done::complete));
            return await(done, 30);
        } finally {
            capturing = false;
        }
    }

    /** A picture as JPEG, no wider than asked. */
    static byte[] jpeg(NativeImage image, int maxWidth) throws IOException {
        int w = image.getWidth(), h = image.getHeight();
        BufferedImage full = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        full.setRGB(0, 0, w, h, image.getPixels(), 0, w);
        BufferedImage out = full;
        if (w > maxWidth) {
            out = new BufferedImage(maxWidth, Math.max(1, Math.round(h * (float) maxWidth / w)), BufferedImage.TYPE_INT_RGB);
            var g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.drawImage(full, 0, 0, out.getWidth(), out.getHeight(), null);
            g.dispose();
        }
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "jpg", bytes);
        return bytes.toByteArray();
    }
}
