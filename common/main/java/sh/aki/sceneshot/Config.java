package sh.aki.sceneshot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.PosixFilePermissions;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** config/sceneshot/config.json: the port and secret AI apps connect with, and the servers they may act on. */
final class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    boolean mcp = true;
    int port = 25580;
    String token = "";
    /** Servers where an AI app may act, besides single player worlds. */
    List<String> servers = new ArrayList<>(List.of("localhost", "127.0.0.1"));
    /** Pixels of saved pictures. A scene can have its own. */
    int width = 1920;
    int height = 1080;
    /** Draws pictures twice as large and shrinks them, for smooth edges and text. */
    boolean smooth = true;
    /** The languages to take pictures in when every language is asked for. */
    List<String> languages = new ArrayList<>(List.of("en_us", "ja_jp"));
    /** Whether the scenes menu takes every picture in all those languages. */
    boolean everyLanguage;

    private transient Path file;

    static Config load(Path file) throws IOException {
        Config c = null;
        if (Files.exists(file)) {
            try {
                c = GSON.fromJson(Files.readString(file), Config.class);
            } catch (JsonParseException e) {
                throw new IOException(file + " is not valid JSON: " + e.getMessage(), e);
            }
        }
        if (c == null) c = new Config();
        c.file = file;
        if (c.token == null || c.token.length() < 32) c.newToken();
        if (c.servers == null) c.servers = new ArrayList<>();
        if (c.languages == null) c.languages = new ArrayList<>();
        // A comma after the last one makes an empty one.
        c.servers.removeIf(Objects::isNull);
        c.languages.removeIf(Objects::isNull);
        if (c.port < 1024 || c.port > 65535) throw new IOException("port goes from 1024 to 65535");
        c.width = Math.clamp(c.width, 64, Scene.MAX_SIDE);
        c.height = Math.clamp(c.height, 64, Scene.MAX_SIDE);
        c.save();
        return c;
    }

    void newToken() {
        byte[] secret = new byte[24];
        new SecureRandom().nextBytes(secret);
        token = HexFormat.of().formatHex(secret);
    }

    void save() throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.deleteIfExists(tmp);
        if (file.getFileSystem().supportedFileAttributeViews().contains("posix")) {
            Files.createFile(tmp, PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
        }
        Files.writeString(tmp, GSON.toJson(this));
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
    }

    /** Whether an AI app may act on the server with this address, as typed in the server list. */
    boolean allows(String address) {
        String host = host(address);
        return servers.stream().anyMatch(s -> host(s).equals(host));
    }

    /** The address without its port, in lower case. */
    static String host(String address) {
        String a = address.trim().toLowerCase(Locale.ROOT);
        if (a.startsWith("[")) return a.substring(1, Math.max(1, a.indexOf(']')));
        int colon = a.indexOf(':');
        String h = colon >= 0 && colon == a.lastIndexOf(':') ? a.substring(0, colon) : a;
        return h.endsWith(".") ? h.substring(0, h.length() - 1) : h;
    }
}
