package app;

import com.sun.net.httpserver.HttpServer;
import data_access.CosineCompatibilityScorer;
import data_access.FakeClothingEmbedder;
import data_access.PassThroughBackgroundRemover;
import data_access.api.HttpBackgroundRemover;
import data_access.api.HttpClothingEmbedder;
import data_access.api.HttpCompatibilityScorer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ModelServicesTest {
    @Test
    void withoutAnApiUrlTheLocalStandInsAreUsed() {
        ModelServices models = ModelServices.fromEnvironment(Map.of());

        assertTrue(models.getBackgroundRemover() instanceof PassThroughBackgroundRemover);
        assertTrue(models.getEmbedder() instanceof FakeClothingEmbedder);
        assertTrue(models.getScorer() instanceof CosineCompatibilityScorer);
        assertEquals(FakeClothingEmbedder.MODEL_ID, models.getEmbeddingModelId());
    }

    @Test
    void withAnApiUrlTheHttpAdaptersAndTheServersModelAreUsed() throws IOException {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/v1/info", exchange -> {
            byte[] body = "{\"embeddingModel\":\"fashion-clip-int8\",\"embeddingDimension\":512}"
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort();
            ModelServices models = ModelServices.fromEnvironment(Map.of(ModelServices.API_URL_VARIABLE, url));

            assertTrue(models.getBackgroundRemover() instanceof HttpBackgroundRemover);
            assertTrue(models.getEmbedder() instanceof HttpClothingEmbedder);
            assertTrue(models.getScorer() instanceof HttpCompatibilityScorer);
            assertEquals("fashion-clip-int8", models.getEmbeddingModelId());
        } finally {
            server.stop(0);
        }
    }

    @Test
    void anUnreachableApiFailsAtStartup() {
        Map<String, String> environment = Map.of(ModelServices.API_URL_VARIABLE, "http://127.0.0.1:1");
        assertThrows(IllegalStateException.class, () -> ModelServices.fromEnvironment(environment));
    }
}
