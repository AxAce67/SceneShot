package sh.aki.sceneshot;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.image.BufferedImage;
import org.junit.jupiter.api.Test;

class CompareTest {
    private static BufferedImage plain(int w, int h, int rgb) {
        BufferedImage i = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) i.setRGB(x, y, rgb);
        return i;
    }

    @Test
    void marksOnlyWhatChanged() {
        BufferedImage before = plain(160, 160, 0x336699), now = plain(160, 160, 0x336699);
        assertEquals(0, Compare.of(before, now).percent());
        for (int y = 32; y < 48; y++) for (int x = 64; x < 80; x++) now.setRGB(x, y, 0xFFFFFF);
        now.setRGB(5, 5, 0xFFFFFF);
        Compare.Result r = Compare.of(before, now);
        assertEquals(1, r.percent());
        assertEquals(332, r.image().getWidth());
        assertEquals(0xFFFF2D2D, r.image().getRGB(172 + 64, 32));
        assertEquals(0xFF336699, r.image().getRGB(172 + 100, 100));
    }

    @Test
    void shrinkingAverages() {
        BufferedImage i = plain(4, 2, 0x102030);
        i.setRGB(0, 0, 0xFFFFFF);
        BufferedImage s = Game.shrink(i, 2);
        assertEquals(2, s.getWidth());
        assertEquals(1, s.getHeight());
        assertEquals(0xFF102030, s.getRGB(1, 0));
        assertEquals(0xFF4C5864, s.getRGB(0, 0));
    }

    @Test
    void anotherSizeIsAllNew() {
        assertEquals(100, Compare.of(plain(100, 50, 0), plain(50, 100, 0)).percent());
    }

    @Test
    void partialEdgeIsWeightedByArea() {
        var now = plain(65, 65, 0);
        now.setRGB(64, 64, 0xffffff);
        assertEquals(100.0 / 4225, Compare.of(plain(65, 65, 0), now).percent(), 1e-9);
    }
}
