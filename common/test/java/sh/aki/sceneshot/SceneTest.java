package sh.aki.sceneshot;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SceneTest {
    @Test
    void setupRunsInOrder() {
        Scene s = new Scene();
        s.at = new double[] {12.5, 65, -30};
        s.look = new float[] {180, 20};
        s.time = "sunset";
        s.weather = "clear";
        s.gamemode = "spectator";
        assertEquals(List.of("gamemode spectator", "tp @s 12.5 65.0 -30.0 180.0 20.0", "time set 12600", "weather clear"), s.setup());
        s.dimension = "minecraft:the_nether";
        assertEquals("execute in minecraft:the_nether run tp @s 12.5 65.0 -30.0 180.0 20.0", s.setup().get(1));
    }

    @Test
    void savesAndLoads(@TempDir Path dir) throws Exception {
        Scene s = new Scene();
        s.at = new double[] {1, 2, 3};
        s.save(dir, "front");
        assertEquals(List.of("front"), Scene.names(dir));
        assertArrayEquals(s.at, Scene.load(dir, "front").at);
        assertThrows(IllegalArgumentException.class, () -> Scene.load(dir, "../front"));
        assertThrows(IllegalArgumentException.class, () -> Scene.load(dir, "other"));
        Files.writeString(dir.resolve("bad.json"), "{\"at\":[1]}");
        assertThrows(IllegalArgumentException.class, () -> Scene.load(dir, "bad"));
    }

    @Test
    void valuesCannotCarryOtherCommands() {
        Scene s = new Scene();
        s.time = "day run op someone";
        assertThrows(IllegalArgumentException.class, s::check);
    }

    @Test
    void onlyListedServers(@TempDir Path dir) throws Exception {
        Config c = Config.load(dir.resolve("config.json"));
        assertTrue(c.allows("localhost:25565"));
        assertTrue(c.allows("LOCALHOST"));
        assertFalse(c.allows("play.example.com"));
        assertFalse(c.allows("localhost.example.com"));
        assertEquals(48, c.token.length());
        assertEquals(c.token, Config.load(dir.resolve("config.json")).token);
    }

    @Test
    void aCommaAfterTheLastOneIsNoMistake(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        java.nio.file.Files.writeString(dir.resolve("a.json"), "{\"commands\": [\"spawn\", ]}");
        assertEquals(java.util.List.of("spawn"), Scene.load(dir, "a").commands);
        java.nio.file.Files.writeString(dir.resolve("config.json"), "{\"servers\": [\"example.com\", ], \"languages\": [\"en_us\", ]}");
        Config c = Config.load(dir.resolve("config.json"));
        assertFalse(c.allows("other.example.com"));
        assertEquals(java.util.List.of("en_us"), c.languages);
    }
}
