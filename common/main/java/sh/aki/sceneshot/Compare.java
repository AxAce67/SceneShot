package sh.aki.sceneshot;

import java.awt.Color;
import java.awt.image.BufferedImage;

/** Puts the last picture and the new one side by side, with a red line around what changed. */
final class Compare {
    /** Pictures are compared in squares this large, so single flickering pixels do not count. */
    private static final int CELL = 16;
    /** How far a square's colours may be off on average, of 255, before it counts as changed. */
    private static final int TOLERANCE = 10;
    private static final int GAP = 12;

    /** The picture to look at, and how much of the scene changed, in percent. */
    record Result(BufferedImage image, double percent) {}

    private Compare() {}

    static Result of(BufferedImage before, BufferedImage now) {
        int h = Math.max(before.getHeight(), now.getHeight());
        BufferedImage out = new BufferedImage(before.getWidth() + GAP + now.getWidth(), h, BufferedImage.TYPE_INT_RGB);
        var g = out.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, out.getWidth(), h);
        g.drawImage(before, 0, 0, null);
        int left = before.getWidth() + GAP;
        g.drawImage(now, left, 0, null);
        double percent = 100;
        if (before.getWidth() == now.getWidth() && before.getHeight() == now.getHeight()) {
            boolean[][] changed = changed(before, now);
            long count = 0;
            g.setColor(new Color(0xFF2D2D));
            for (int y = 0; y < changed.length; y++) {
                for (int x = 0; x < changed[y].length; x++) {
                    if (!changed[y][x]) continue;
                    int x0 = left + x * CELL, y0 = y * CELL, w = Math.min(CELL, now.getWidth() - x * CELL), t = Math.min(CELL, h - y0);
                    count += (long) w * t;
                    if (y == 0 || !changed[y - 1][x]) g.fillRect(x0, y0, w, 2);
                    if (y == changed.length - 1 || !changed[y + 1][x]) g.fillRect(x0, y0 + t - 2, w, 2);
                    if (x == 0 || !changed[y][x - 1]) g.fillRect(x0, y0, 2, t);
                    if (x == changed[y].length - 1 || !changed[y][x + 1]) g.fillRect(x0 + w - 2, y0, 2, t);
                }
            }
            percent = 100.0 * count / ((long) now.getWidth() * now.getHeight());
        }
        g.dispose();
        return new Result(out, percent);
    }

    private static boolean[][] changed(BufferedImage a, BufferedImage b) {
        int w = a.getWidth(), h = a.getHeight();
        int[] pa = a.getRGB(0, 0, w, h, null, 0, w), pb = b.getRGB(0, 0, w, h, null, 0, w);
        int cols = (w + CELL - 1) / CELL, rows = (h + CELL - 1) / CELL;
        long[] off = new long[cols * rows];
        int[] pixels = new int[cols * rows];
        for (int i = 0; i < pa.length; i++) {
            int cell = i / w / CELL * cols + i % w / CELL, p = pa[i], q = pb[i];
            off[cell] += Math.abs((p >> 16 & 255) - (q >> 16 & 255)) + Math.abs((p >> 8 & 255) - (q >> 8 & 255)) + Math.abs((p & 255) - (q & 255));
            pixels[cell] += 3;
        }
        boolean[][] out = new boolean[rows][cols];
        for (int i = 0; i < off.length; i++) out[i / cols][i % cols] = off[i] > (long) TOLERANCE * pixels[i];
        return out;
    }
}
