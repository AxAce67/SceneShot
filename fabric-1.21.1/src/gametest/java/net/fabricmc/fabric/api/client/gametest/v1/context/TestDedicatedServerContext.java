package net.fabricmc.fabric.api.client.gametest.v1.context;

import java.util.function.Function;
import net.minecraft.server.MinecraftServer;

public interface TestDedicatedServerContext extends AutoCloseable {
    AutoCloseableConnection connect();

    <T> T computeOnServer(Function<MinecraftServer, T> work);

    void runCommand(String command);

    @Override
    void close();

    interface AutoCloseableConnection extends AutoCloseable {
        @Override
        void close();
    }
}
