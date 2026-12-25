package net.fabricmc.fabric.api.client.gametest.v1.context;

import java.util.Properties;
import java.util.function.Consumer;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.client.gui.screens.worldselection.WorldCreationUiState;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

/** Makes a flat world without weather, time and mobs. */
public final class TestWorldBuilder {
    private final ClientGameTestContext context;
    private Consumer<WorldCreationUiState> settings = s -> { };

    TestWorldBuilder(ClientGameTestContext context) {
        this.context = context;
    }

    public TestWorldBuilder adjustSettings(Consumer<WorldCreationUiState> adjust) {
        settings = adjust;
        return this;
    }

    public TestSingleplayerContext create() {
        context.runOnClient(mc -> {
            CreateWorldScreen.openFresh(mc, mc.screen);
            WorldCreationUiState s = ((CreateWorldScreen) mc.screen).getUiState();
            s.setWorldType(new WorldCreationUiState.WorldTypeEntry(s.getSettings().worldgenLoadContext().registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT)));
            s.setSeed("1");
            s.setGenerateStructures(false);
            GameRules rules = s.getGameRules();
            rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
            rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
            rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
            settings.accept(s);
        });
        context.clickScreenButton("selectWorld.create");
        context.waitFor(mc -> mc.level != null && mc.player != null && mc.screen == null, 2400);
        return new TestSingleplayerContext(context);
    }

    /** Null: a server next to the game cannot be started here. */
    public TestDedicatedServerContext createServer(Properties settings) {
        return null;
    }
}
