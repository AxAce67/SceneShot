package sh.aki.sceneshot;

import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** One picture to take, kept as config/sceneshot/scenes/<name>.json. Everything left out stays as it is in the game. */
final class Scene {
    static final int MAX_SIDE = 7680;
    private static final Pattern NAME = Pattern.compile("[a-z0-9][a-z0-9_-]{0,63}");

    /** Where the player stands: x, y, z. */
    double[] at;
    /** Which way they look: yaw, pitch. */
    float[] look;
    String dimension;
    /** Anything /time set takes: day, sunset (12600), 6000... */
    String time;
    /** clear, rain or thunder. */
    String weather;
    /** Game mode while the picture is taken; spectator stays in the air and shows no hand. */
    String gamemode;
    Integer fov;
    /** Width and height in pixels; left out, the ones in config.json. */
    int[] size;
    /** Size of menus and text, as in Video Settings; 0 is as large as fits. */
    Integer guiScale;
    /** false leaves the clouds out, which move from one picture to the next. */
    Boolean clouds;
    /** In a chest-like menu, the slot under the mouse, whose description shows; counted from 0. */
    Integer hover;
    boolean hideHud = true;
    /** Keeps earlier chat messages in the picture, where the HUD is shown. Otherwise only those of the commands are in it. */
    boolean keepChat;
    /** Commands to run, without the slash, once the player is in place. */
    List<String> commands = new ArrayList<>();
    /** Seconds to wait before the picture, after the world has been drawn. */
    double wait = 0.5;

    static boolean validName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    void check() {
        if (at != null && at.length != 3) throw new IllegalArgumentException("at needs three numbers: x, y, z");
        if (look != null && look.length != 2) throw new IllegalArgumentException("look needs two numbers: yaw, pitch");
        if (fov != null && (fov < 30 || fov > 110)) throw new IllegalArgumentException("fov goes from 30 to 110");
        if (size != null && (size.length != 2 || size[0] < 64 || size[1] < 64 || size[0] > MAX_SIDE || size[1] > MAX_SIDE)) throw new IllegalArgumentException("size needs a width and a height, each from 64 to " + MAX_SIDE);
        if (guiScale != null && (guiScale < 0 || guiScale > 20)) throw new IllegalArgumentException("guiScale goes from 0 to 20");
        if (hover != null && hover < 0) throw new IllegalArgumentException("hover is the number of a slot, from 0");
        if (!(wait >= 0 && wait <= 60)) throw new IllegalArgumentException("wait goes from 0 to 60 seconds");
        // A comma after the last one makes an empty one.
        commands = commands == null ? new ArrayList<>() : new ArrayList<>(commands.stream().filter(Objects::nonNull).toList());
        for (String s : new String[] {time, weather, gamemode, dimension}) {
            if (s != null && !s.matches("[a-z0-9_:./-]+")) throw new IllegalArgumentException("not a valid value: " + s);
        }
    }

    /** The scene's setup as commands, in the order to run them. */
    List<String> setup() {
        List<String> out = new ArrayList<>();
        if (gamemode != null) out.add("gamemode " + gamemode);
        if (at != null) {
            String to = "tp @s " + num(at[0]) + " " + num(at[1]) + " " + num(at[2]) + (look == null ? "" : " " + num(look[0]) + " " + num(look[1]));
            out.add(dimension == null ? to : "execute in " + dimension + " run " + to);
        }
        if (time != null) out.add("time set " + ("sunset".equals(time) ? "12600" : "sunrise".equals(time) ? "23200" : time));
        if (weather != null) out.add("weather " + weather);
        return out;
    }

    /** Always with a decimal point: /tp moves whole numbers to the middle of the block. */
    static String num(double d) {
        String s = new java.math.BigDecimal(d).setScale(3, java.math.RoundingMode.HALF_UP).stripTrailingZeros().toPlainString();
        return s.contains(".") ? s : s + ".0";
    }

    static List<String> names(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".json")).map(n -> n.substring(0, n.length() - 5)).filter(Scene::validName).sorted().toList();
        }
    }

    static Scene load(Path dir, String name) throws IOException {
        if (!validName(name)) throw new IllegalArgumentException("not a scene name: " + name);
        Path file = dir.resolve(name + ".json");
        if (!Files.exists(file)) throw new IllegalArgumentException("no scene called " + name);
        try {
            Scene s = Config.GSON.fromJson(Files.readString(file), Scene.class);
            if (s == null) throw new IllegalArgumentException(name + ".json is empty");
            s.check();
            return s;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException(name + ".json is not valid: " + e.getMessage(), e);
        }
    }

    /** This view, with everything else as in the scene of that name, if there is one. */
    Scene keeping(Path dir, String name) throws IOException {
        if (!validName(name) || !Files.exists(dir.resolve(name + ".json"))) return this;
        Scene s = load(dir, name);
        s.at = at;
        s.look = look;
        s.dimension = dimension;
        s.time = time;
        s.weather = weather;
        return s;
    }

    void save(Path dir, String name) throws IOException {
        if (!validName(name)) throw new IllegalArgumentException("scene names use a-z, 0-9, - and _");
        check();
        Files.createDirectories(dir);
        Files.writeString(dir.resolve(name + ".json"), Config.GSON.toJson(this));
    }
}
