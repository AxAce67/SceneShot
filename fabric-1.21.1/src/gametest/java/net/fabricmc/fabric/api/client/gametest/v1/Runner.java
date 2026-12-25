package net.fabricmc.fabric.api.client.gametest.v1;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;

/** Runs the tests next to the game once it shows its title screen, then ends the game; it ends with 1 if one failed. */
public final class Runner implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientGameTestContext context = new ClientGameTestContext();
        ClientTickEvents.END_CLIENT_TICK.register(mc -> context.ticked());
        Thread t = new Thread(() -> {
            try {
                context.waitFor(mc -> mc.screen instanceof TitleScreen && mc.getOverlay() == null, 6000);
                for (FabricClientGameTest test : FabricLoader.getInstance().getEntrypoints("fabric-client-gametest", FabricClientGameTest.class)) test.runTest(context);
                Minecraft.getInstance().execute(Minecraft.getInstance()::stop);
            } catch (Throwable e) {
                e.printStackTrace();
                Runtime.getRuntime().halt(1);
            }
        }, "Tests");
        t.setDaemon(true);
        t.start();
    }
}
