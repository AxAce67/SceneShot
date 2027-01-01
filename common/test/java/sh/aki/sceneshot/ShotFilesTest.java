package sh.aki.sceneshot;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ShotFilesTest {
    @Test
    void languageHistoryAndComparisonRemainIndependent(@org.junit.jupiter.api.io.TempDir java.nio.file.Path root)
            throws Exception {
        var image = new java.awt.image.BufferedImage(32, 32, java.awt.image.BufferedImage.TYPE_INT_RGB);
        assertNull(ShotFiles.save(root, "menu", "ja", image).compare());
        for (int y = 0; y < 32; y++) for (int x = 0; x < 32; x++) image.setRGB(x, y, 0xffffff);
        assertNull(ShotFiles.save(root, "menu", "en", image).compare());
        var shot = ShotFiles.save(root, "menu", "ja", image);
        assertEquals(100, shot.percent());
        assertFalse(shot.resized());
        assertTrue(java.nio.file.Files.exists(shot.compare()));
        assertEquals(0xff000000, javax.imageio.ImageIO.read(root.resolve("ja/previous/menu.png").toFile()).getRGB(0, 0));
        assertFalse(java.nio.file.Files.exists(root.resolve("en/previous/menu.png")));
    }

    @Test
    void distinguishesResizeFromNewContent(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) throws Exception {
        ShotFiles.save(dir, "view", "ja", new java.awt.image.BufferedImage(64, 64, 1));
        assertTrue(ShotFiles.save(dir, "view", "ja", new java.awt.image.BufferedImage(65, 65, 1)).resized());
    }
}
