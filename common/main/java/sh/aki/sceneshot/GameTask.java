package sh.aki.sceneshot;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Supplier;

final class GameTask<T> implements Runnable {
    private final AtomicBoolean claimed = new AtomicBoolean();
    private final Supplier<T> work;
    final CompletableFuture<T> result = new CompletableFuture<>();

    GameTask(Supplier<T> work) {
        this.work = work;
    }

    boolean started() {
        return claimed.get();
    }

    boolean cancelBeforeStart() {
        if (!claimed.compareAndSet(false, true)) return false;
        result.cancel(false);
        return true;
    }

    @Override
    public void run() {
        if (!claimed.compareAndSet(false, true)) return;
        try {
            result.complete(work.get());
        } catch (Throwable t) {
            result.completeExceptionally(t);
        }
    }

    static void requireReady(boolean ready, String scene, String stage) {
        if (!ready) throw new Game.Refused("Scene " + scene + " timed out waiting for " + stage + ". No capture saved.");
    }
}
