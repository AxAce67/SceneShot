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

/** config/sceneshot/config.json: the port and secret AI apps connect with, and the servers they may act on. */
final class Config {
    static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    boolean mcp = true;
    int port = 25580;
    String token = "";
    /** Servers where an AI app may act, besides single player worlds. */
    List<String> servers = new ArrayList<>(List.of("localhost", "127.0.0.1"));
    /** Size of saved pictures; the window is resized to it while they are taken. 0: leave the window as it is. */
    int width = 1920;
    int height = 1080;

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
        if (c.token == null || c.token.length() < 32) {
            byte[] secret = new byte[24];
            new SecureRandom().nextBytes(secret);
            c.token = HexFormat.of().formatHex(secret);
        }
        if (c.servers == null) c.servers = new ArrayList<>();
        c.save();
        return c;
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
