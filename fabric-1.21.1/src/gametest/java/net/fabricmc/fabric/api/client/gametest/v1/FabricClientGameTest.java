package net.fabricmc.fabric.api.client.gametest.v1;

import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;

/** Fabric API has no tests in the game for 1.21.1; this package stands in for the part of them that the test uses. */
public interface FabricClientGameTest {
    void runTest(ClientGameTestContext context);
}
