package sh.aki.sceneshot;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.junit.jupiter.api.Test;

class McpServerTest {
    private static HttpResponse<String> post(int port, String token, String origin, String body) throws Exception {
        try (HttpClient c = HttpClient.newHttpClient()) {
            var r = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + port + "/mcp")).header("Authorization", "Bearer " + token).POST(HttpRequest.BodyPublishers.ofString(body));
            if (origin != null) r.header("Origin", origin);
            return c.send(r.build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    @Test
    void speaksMcpToThoseWithTheToken() throws Exception {
        try (McpServer s = new McpServer(0, "secret", "1", JsonArray::new, (name, args) -> {
            JsonObject o = new JsonObject();
            o.addProperty("called", name + args.get("a").getAsInt());
            return o;
        })) {
            int p = s.port();
            var hello = JsonParser.parseString(post(p, "secret", null, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"protocolVersion\":\"2025-06-18\"}}").body()).getAsJsonObject();
            assertEquals("2025-06-18", hello.getAsJsonObject("result").get("protocolVersion").getAsString());
            assertEquals(202, post(p, "secret", null, "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}").statusCode());
            assertTrue(post(p, "secret", null, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/call\",\"params\":{\"name\":\"x\",\"arguments\":{\"a\":5}}}").body().contains("\"called\":\"x5\""));
            assertTrue(post(p, "secret", null, "not json").body().contains("-32700"));
            assertEquals(401, post(p, "wrong", null, "{}").statusCode());
            assertEquals(403, post(p, "secret", "https://evil.example", "{}").statusCode());
        }
    }
}
