package sh.aki.sceneshot;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.NativeImage;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import javax.imageio.ImageIO;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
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
    /** Set on the threads that work for an AI app, as opposed to the player's own /sceneshot. */
    private static final ThreadLocal<Boolean> AI = ThreadLocal.withInitial(() -> false);
    /** When an AI app last did something, for the note on screen. */
    volatile long lastAct;
    /** True on the game thread while an AI app's action runs. */
    boolean acting;
    /** True while a picture is being taken, so the note stays out of it. */
    volatile boolean capturing;
    /** True while the view, size and language are a scene's instead of the player's. */
    volatile boolean shooting;
    /** Whether the server the player joined has sent them on to another. */
    boolean sentOn;
    private Boolean pauseBefore;
    private volatile long lastWork;
    private volatile long ticks;

    Game(Config config) {
        this.config = config;
    }

    /** Called every client tick. */
    void tick() {
        ticks++;
        if (System.currentTimeMillis() - lastWork > 60_000) pauseAgain();
    }

    /** Lets the game pause again when its window goes to the back, if the player has it so. */
    void pauseAgain() {
        if (pauseBefore == null) return;
        MC.options.pauseOnLostFocus = pauseBefore;
        pauseBefore = null;
        // The player may have saved the options meanwhile. During a shoot they hold the scene's, which must not be kept.
        if (!shooting) MC.options.save();
    }

    /**
     * Where the player is, as an address; null in single player. A server can send the player on to another, and the game
     * goes on naming the first one, so then it is the address the game is really connected to.
     */
    String server() {
        ServerData server = MC.getCurrentServer();
        if (MC.hasSingleplayerServer() || server == null) return null;
        if (!sentOn || MC.getConnection() == null) return server.ip;
        return MC.getConnection().getConnection().getRemoteAddress() instanceof InetSocketAddress a && a.getAddress() != null ? a.getAddress().getHostAddress() : "?";
    }

    void stop() {
        stopped = true;
        KeyMapping.releaseAll();
    }

    /** Runs something on the game thread and waits for it. */
    <T> T on(Supplier<T> work) {
        GameTask<T> task = new GameTask<>(work);
        try {
            MC.execute(task);
            // Leaving a world can discard a queued task. Only the first copy to start may act.
            for (int i = 0; i < 60 && !task.started() && !MC.isSameThread(); i++) {
                try {
                    task.result.get(500, TimeUnit.MILLISECONDS);
                } catch (TimeoutException e) {
                    MC.execute(task);
                } catch (ExecutionException e) {
                    break;
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new Refused("Interrupted.");
                }
            }
            return await(task.result, 30);
        } catch (Refused e) {
            if (!task.cancelBeforeStart() && !task.result.isDone())
                throw new Refused(e.getMessage() + " Work already started. Check its outcome before retrying.");
            throw e;
        }
    }

    void run(Runnable work) {
        on(() -> {
            work.run();
            return null;
        });
    }

    /** Runs one AI app's call; what it does is held to the rules for AI apps. */
    static <T> T asAi(Supplier<T> work) {
        AI.set(true);
        try {
            return work.get();
        } finally {
            AI.set(false);
        }
    }

    /** Runs something that changes the game, unless the player has stopped it or it is an AI app that may not act here. */
    <T> T act(Supplier<T> work) {
        boolean ai = AI.get();
        return on(() -> {
            check(ai);
            lastWork = System.currentTimeMillis();
            if (ai) lastAct = lastWork;
            // The game pauses when its window is not in front, which is where it is while an AI app works.
            if (pauseBefore == null) {
                pauseBefore = MC.options.pauseOnLostFocus;
                MC.options.pauseOnLostFocus = false;
            }
            acting = ai;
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

    private void check(boolean ai) {
        if (stopped) throw new Refused("The player has stopped SceneShot. They can turn it on again with /sceneshot start.");
        if (ai && Mc.screen() instanceof OwnScreen) throw new Refused("SceneShot's own menu is open. It is the player's.");
        if (!ai || MC.getConnection() == null || MC.hasSingleplayerServer()) return;
        String server = server();
        if (server == null || !config.allows(server)) throw new Refused("SceneShot may not act on this server. The player can allow it with /sceneshot allow.");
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

    long ticks() {
        return ticks;
    }

    void waitTicks(int count) {
        long until = ticks + count;
        poll(() -> ticks >= until, 10 + count / 10);
    }

    /** Waits until something is true, asked on the game thread; false if it took too long. */
    boolean waitFor(Supplier<Boolean> what, int seconds) {
        return poll(() -> on(what), seconds);
    }

    private boolean poll(BooleanSupplier what, int seconds) {
        boolean wasStopped = stopped;
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (System.nanoTime() < end) {
            lastWork = System.currentTimeMillis(); // a long wait is work too
            if (what.getAsBoolean()) return true;
            if (stopped && !wasStopped) throw new Refused("Stopped by the player.");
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
        // The game breaks blocks only while it holds the mouse, which it lets go of when the window is not in front.
        boolean[] freed = {false};
        doIt(() -> {
            if (key == MC.options.keyAttack && !MC.mouseHandler.isMouseGrabbed()) MC.mouseHandler.mouseGrabbed = freed[0] = true;
            down(key, true);
        });
        try {
            for (long end = System.currentTimeMillis() + millis; !stopped && System.currentTimeMillis() < end; ) Thread.sleep(20);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } finally {
            run(() -> {
                down(key, false);
                if (freed[0]) MC.mouseHandler.mouseGrabbed = false;
            });
        }
    }

    /** Puts a control down or up. One the player has set to toggle changes only when it is pressed. */
    static void down(KeyMapping key, boolean down) {
        if (key.isDown() == down) return;
        key.setDown(down);
        if (key.isDown() != down) key.setDown(true);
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
            long until = ticks + 4;
            if (!poll(() -> ticks >= until, 10)) throw new Refused("Timed out waiting for capture ticks.");
            CompletableFuture<NativeImage> done = new CompletableFuture<>();
            run(() -> Mc.capture(done::complete));
            try {
                return await(done, 30);
            } catch (Refused e) {
                done.thenAccept(NativeImage::close);
                throw e;
            }
        } finally {
            capturing = false;
        }
    }

    static BufferedImage buffered(NativeImage image) {
        int w = image.getWidth(), h = image.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        out.setRGB(0, 0, w, h, Mc.pixels(image), 0, w);
        return out;
    }

    /** Makes a picture this many times smaller; each new pixel is the average of those it replaces. */
    static BufferedImage shrink(BufferedImage image, int times) {
        if (times == 1) return image;
        int w = image.getWidth() / times, h = image.getHeight() / times, all = times * times, from = w * times;
        int[] in = image.getRGB(0, 0, from, h * times, null, 0, from), out = new int[w * h];
        for (int i = 0; i < out.length; i++) {
            int red = 0, green = 0, blue = 0;
            for (int k = 0; k < all; k++) {
                int p = in[(i / w * times + k / times) * from + i % w * times + k % times];
                red += p >> 16 & 255;
                green += p >> 8 & 255;
                blue += p & 255;
            }
            out[i] = (red + all / 2) / all << 16 | (green + all / 2) / all << 8 | (blue + all / 2) / all;
        }
        BufferedImage small = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        small.setRGB(0, 0, w, h, out, 0, w);
        return small;
    }

    /** A picture as JPEG, no wider than asked. */
    static byte[] jpeg(BufferedImage image, int maxWidth) throws IOException {
        int w = Math.min(image.getWidth(), maxWidth), h = Math.max(1, Math.round(image.getHeight() * (float) w / image.getWidth()));
        // Always drawn anew: Java writes nothing at all for a JPEG of a picture with transparency.
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(image, 0, 0, w, h, null);
        g.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(out, "jpg", bytes);
        return bytes.toByteArray();
    }
}
