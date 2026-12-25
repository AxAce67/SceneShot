package net.fabricmc.fabric.api.client.gametest.v1.context;

import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.server.MinecraftServer;

public final class TestSingleplayerContext implements AutoCloseable {
    private final ClientGameTestContext context;
    private final MinecraftServer server;

    TestSingleplayerContext(ClientGameTestContext context) {
        this.context = context;
        server = context.computeOnClient(mc -> mc.getSingleplayerServer());
    }

    public TestSingleplayerContext getServer() {
        return this;
    }

    public void runCommand(String command) {
        server.submit(() -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), command)).join();
        context.waitTicks(3);
    }

    @Override
    public void close() {
        context.runOnClient(mc -> {
            mc.level.disconnect();
            mc.disconnect();
            mc.setScreen(new TitleScreen());
        });
        context.waitTicks(5);
    }
}
