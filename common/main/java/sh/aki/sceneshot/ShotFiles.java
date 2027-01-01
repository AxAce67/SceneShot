package sh.aki.sceneshot;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import javax.imageio.ImageIO;

/** Stores a capture and compares it with the previous image in the same language. */
final class ShotFiles {
    private ShotFiles() {}

    static Shooter.Shot save(Path pictures, String name, String language, BufferedImage picture) throws IOException {
        Path dir = language.isEmpty() ? pictures : pictures.resolve(language);
        Path file = dir.resolve(name + ".png");
        Path previous = dir.resolve("previous").resolve(name + ".png");
        Path compare = dir.resolve("compare").resolve(name + ".png");
        Files.createDirectories(previous.getParent());
        Files.createDirectories(compare.getParent());
        boolean first = !Files.exists(file);
        Path fresh = Files.createTempFile(dir, "capture-", ".tmp");
        try {
            if (!ImageIO.write(picture, "png", fresh.toFile())) throw new IOException("PNG writer unavailable");
            if (!first) Files.copy(file, previous, StandardCopyOption.REPLACE_EXISTING);
            Files.move(fresh, file, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(fresh);
        }
        BufferedImage old = first ? null : ImageIO.read(previous.toFile());
        if (old == null) return new Shooter.Shot(name, language, file, null, 0, false);
        Compare.Result r = Compare.of(old, picture);
        ImageIO.write(r.image(), "png", compare.toFile());
        return new Shooter.Shot(name, language, file, compare, r.percent(),
                old.getWidth() != picture.getWidth() || old.getHeight() != picture.getHeight());
    }
}
