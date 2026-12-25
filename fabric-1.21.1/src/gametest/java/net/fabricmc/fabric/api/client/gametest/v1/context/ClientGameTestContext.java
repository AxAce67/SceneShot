package net.fabricmc.fabric.api.client.gametest.v1.context;

import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ClientGameTestContext {
    private static final Minecraft MC = Minecraft.getInstance();
    private long ticks;

    public synchronized void ticked() {
        ticks++;
        notifyAll();
    }

    public synchronized void waitTicks(int count) {
        long until = ticks + count;
        try {
            while (ticks < until) wait();
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
    }

    public <T> T computeOnClient(Function<Minecraft, T> work) {
        try {
            return MC.submit(() -> work.apply(MC)).join();
        } catch (CompletionException e) {
            throw new AssertionError(e.getCause());
        }
    }

    public void runOnClient(Consumer<Minecraft> work) {
        computeOnClient(mc -> {
            work.accept(mc);
            return null;
        });
    }

    public void waitFor(Predicate<Minecraft> until) {
        waitFor(until, 200);
    }

    public void waitFor(Predicate<Minecraft> until, int timeout) {
        for (int i = 0; !computeOnClient(until::test); i++) {
            if (i == timeout) throw new AssertionError("Timed out waiting");
            waitTicks(1);
        }
    }

    public void waitForScreen(Class<? extends Screen> type) {
        waitFor(mc -> type.isInstance(mc.screen));
    }

    public void setScreen(Supplier<Screen> screen) {
        runOnClient(mc -> mc.setScreen(screen.get()));
    }

    public void clickScreenButton(String key) {
        runOnClient(mc -> {
            String text = Component.translatable(key).getString();
            for (var c : mc.screen.children()) {
                if (c instanceof Button b && b.getMessage().getString().equals(text)) {
                    b.onPress();
                    return;
                }
            }
            throw new AssertionError("No button " + key + " in " + mc.screen);
        });
    }

    public Input getInput() {
        return new Input();
    }

    public TestWorldBuilder worldBuilder() {
        return new TestWorldBuilder(this);
    }

    public final class Input {
        public void pressKey(int key) {
            runOnClient(mc -> {
                mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, 0, 1, 0);
                mc.keyboardHandler.keyPress(mc.getWindow().getWindow(), key, 0, 0, 0);
            });
            waitTicks(1);
        }
    }
}
