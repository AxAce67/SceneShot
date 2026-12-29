package sh.aki.sceneshot;

import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class GameTaskTest {
    @Test
    void expiredCopiesCannotRunAfterRecovery() {
        var calls = new AtomicInteger();
        var task = new GameTask<>(calls::incrementAndGet);
        assertTrue(task.cancelBeforeStart());
        task.run();
        task.run();
        assertEquals(0, calls.get());
        assertTrue(task.result.isCancelled());
    }

    @Test
    void startedTaskCanOnlyRunOnce() {
        var calls = new AtomicInteger();
        var task = new GameTask<>(calls::incrementAndGet);
        task.run();
        assertFalse(task.cancelBeforeStart());
        task.run();
        assertEquals(1, calls.get());
    }

    @Test
    void readinessFailureStopsBeforeWriting() {
        for (String stage : new String[]{"game ticks", "rendering"}) {
            var error = assertThrows(Game.Refused.class, () -> GameTask.requireReady(false, "test", stage));
            assertTrue(error.getMessage().contains(stage));
            GameTask.requireReady(true, "test", stage);
        }
    }
}
