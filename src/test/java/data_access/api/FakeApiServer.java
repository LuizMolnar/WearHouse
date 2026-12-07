package data_access.api;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/** Tiny in-process stand-in for the Wear House API, used only by tests. */
final class FakeApiServer implements AutoCloseable {
    /** A canned answer for one path. */
    static final class Reply {
        final int status;
        final String contentType;
        final byte[] body;

        Reply(int status, String contentType, byte[] body) {
            this.status = status;
            this.contentType = contentType;
            this.body = body;
        }

        static Reply json(int status, String json) {
            return new Reply(status, "application/json", json.getBytes(StandardCharsets.UTF_8));
        }

        static Reply bytes(String contentType, byte[] body) {
            return new Reply(200, contentType, body);
        }
    }

    private final HttpServer server;
    private final Map<String, Reply> replies = new HashMap<>();
    String lastMethod;
    String lastPath;
    String lastContentType;
    String lastApiKey;
    byte[] lastBody;

    FakeApiServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", this::handle);
        server.start();
    }

    String url() {
        return "http://127.0.0.1:" + server.getAddress().getPort();
    }

    void reply(String path, Reply reply) {
        replies.put(path, reply);
    }

    String lastBodyText() {
        return new String(lastBody, StandardCharsets.UTF_8);
    }

    private synchronized void handle(HttpExchange exchange) throws IOException {
        lastMethod = exchange.getRequestMethod();
        lastPath = exchange.getRequestURI().getPath();
        lastContentType = exchange.getRequestHeaders().getFirst("Content-Type");
        lastApiKey = exchange.getRequestHeaders().getFirst("X-Api-Key");
        lastBody = exchange.getRequestBody().readAllBytes();
        Reply reply = replies.getOrDefault(lastPath,
                Reply.json(404, "{\"error\":{\"code\":\"NOT_FOUND\",\"message\":\"No such endpoint.\"}}"));
        exchange.getResponseHeaders().add("Content-Type", reply.contentType);
        exchange.sendResponseHeaders(reply.status, reply.body.length == 0 ? -1 : reply.body.length);
        try (OutputStream out = exchange.getResponseBody()) {
            out.write(reply.body);
        }
    }

    @Override public void close() {
        server.stop(0);
    }
}
