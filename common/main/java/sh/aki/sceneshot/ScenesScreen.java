package sh.aki.sceneshot;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.network.chat.Component;

/** The list of scenes: take, visit and delete them, and save a new one. */
final class ScenesScreen extends OwnScreen {
    private static final int ROW = 32, TOP = 34, PICTURE_W = 48, PICTURE_H = 27;
    private final List<String> loaded = new ArrayList<>();
    private int page;
    private String typed = "";
    /** The scene whose delete button was pressed once. */
    private String deleting;

    ScenesScreen(SceneShot mod) {
        super(mod, "sceneshot.scenes");
    }

    @Override
    protected void init() {
        free();
        int w = Math.min(380, width - 20), x = (width - w) / 2, right = x + w;
        line(title, width / 2, 14);
        List<String> names = mod.names();
        int rows = Math.max(1, (height - TOP - 62) / ROW), pages = Math.max(1, (names.size() + rows - 1) / rows);
        page = Math.clamp(page, 0, pages - 1);
        if (names.isEmpty()) {
            line(Component.translatable("sceneshot.none"), width / 2, TOP + 20);
            line(Component.translatable("sceneshot.none2"), width / 2, TOP + 34);
        }
        for (int i = 0; i < rows && page * rows + i < names.size(); i++) row(names.get(page * rows + i), x, TOP + i * ROW, right);
        if (pages > 1) {
            button("sceneshot.back", right - 44, 8, 20, () -> turn(-1)).active = page > 0;
            button("sceneshot.next", right - 20, 8, 20, () -> turn(1)).active = page < pages - 1;
        }

        int y = height - 54;
        EditBox name = addRenderableWidget(new EditBox(MC.font, x, y, w - 124, 20, Component.translatable("sceneshot.name")));
        name.setHint(Component.translatable("sceneshot.name").withStyle(ChatFormatting.DARK_GRAY));
        name.setMaxLength(64);
        name.setValue(typed);
        Button save = button("sceneshot.save", right - 120, y, 120, () -> {
            typed = "";
            onClose();
            mod.save(name.getValue());
        });
        save.active = Scene.validName(typed) && MC.player != null;
        name.setResponder(v -> {
            typed = v;
            save.active = Scene.validName(v) && MC.player != null;
        });

        y += 26;
        int part = (w - 12) / 4;
        button("sceneshot.all", x, y, part, () -> shoot(names)).active = !names.isEmpty() && MC.player != null;
        button(mod.config.everyLanguage ? "sceneshot.every" : "sceneshot.current", x + part + 4, y, part, () -> {
            mod.config.everyLanguage = !mod.config.everyLanguage;
            mod.saveConfig();
            rebuildWidgets();
        });
        button("sceneshot.folder", x + 2 * (part + 4), y, part, mod::openPictures);
        button("sceneshot.link", right - part, y, part, () -> Mc.open(new LinkScreen(mod)));
    }

    private void row(String name, int x, int y, int right) {
        Path file = mod.shooter.pictures.resolve(name + ".png");
        if (!Files.exists(file) && !mod.config.languages.isEmpty()) file = mod.shooter.pictures.resolve(mod.config.languages.getFirst()).resolve(name + ".png");
        if (Files.exists(file)) {
            try (var in = Files.newInputStream(file)) {
                var picture = Mc.picture(name, small(NativeImage.read(in)), PICTURE_W, PICTURE_H);
                loaded.add(name);
                picture.setPosition(x, y);
                addRenderableWidget(picture);
            } catch (IOException e) {
                SceneShot.LOG.warn("Cannot read {}", file, e);
            }
        }
        Component text = Component.literal(MC.font.plainSubstrByWidth(name, right - x - PICTURE_W - 190));
        addRenderableWidget(new StringWidget(x + PICTURE_W + 8, y + 9, MC.font.width(text), 10, text, MC.font));
        boolean in = MC.player != null;
        button("sceneshot.shoot", right - 168, y + 3, 48, () -> shoot(List.of(name))).active = in;
        button("sceneshot.visit", right - 116, y + 3, 64, () -> {
            onClose();
            mod.visit(name);
        }).active = in;
        button(name.equals(deleting) ? "sceneshot.sure" : "sceneshot.delete", right - 48, y + 3, 48, () -> {
            if (name.equals(deleting)) mod.delete(name); else deleting = name;
            if (!mod.names().contains(name)) deleting = null;
            rebuildWidgets();
        });
    }

    /** Fits a picture into a row without stretching it, sharp enough for large GUI scales. */
    private static NativeImage small(NativeImage image) {
        try (image) {
            int w = PICTURE_W * 4, h = PICTURE_H * 4;
            NativeImage out = new NativeImage(w, h, true);
            double scale = Math.min(w / (double) image.getWidth(), h / (double) image.getHeight());
            int iw = Math.max(1, (int) Math.round(image.getWidth() * scale)), ih = Math.max(1, (int) Math.round(image.getHeight() * scale));
            image.resizeSubRectTo(0, 0, image.getWidth(), image.getHeight(), out);
            if (iw >= w - 1 && ih >= h - 1) return out;
            try (NativeImage fitted = new NativeImage(iw, ih, false)) {
                image.resizeSubRectTo(0, 0, image.getWidth(), image.getHeight(), fitted);
                out.fillRect(0, 0, w, h, 0);
                for (int y = 0; y < ih; y++) for (int x = 0; x < iw; x++) Mc.copyPixel(fitted, x, y, out, x + (w - iw) / 2, y + (h - ih) / 2);
            }
            return out;
        }
    }

    private void shoot(List<String> names) {
        onClose();
        mod.shoot(names, mod.config.everyLanguage);
    }

    private void turn(int by) {
        page += by;
        rebuildWidgets();
    }

    private void free() {
        loaded.forEach(Mc::forget);
        loaded.clear();
    }

    @Override
    public void removed() {
        free();
        super.removed();
    }

    /** What the row's text says for a changed picture. */
    static String percent(double p) {
        return String.format(Locale.ROOT, p > 0 && p < 0.1 ? "%.2f" : "%.1f", p);
    }
}
