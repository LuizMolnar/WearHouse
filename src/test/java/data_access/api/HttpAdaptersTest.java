package data_access.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import data_access.api.FakeApiServer.Reply;
import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class HttpAdaptersTest {
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 0x1A, '\n', 1, 2, 3};

    @TempDir Path folder;
    private FakeApiServer server;
    private WearHouseApiClient client;

    @BeforeEach
    void setUp() throws IOException {
        server = new FakeApiServer();
        client = new WearHouseApiClient(server.url(), null);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    private Path file(String name, byte[] content) throws IOException {
        Path path = folder.resolve(name);
        Files.write(path, content);
        return path;
    }

    private static ClothingItem item(String id, ClothingType type, float x, float y) {
        return new ClothingItem(id, id, type, "", List.of(), new Embedding(new float[] {x, y}));
    }

    // ---------- background removal ----------

    @Test
    void removeBackgroundSendsThePhotoAndReturnsThePng() throws IOException {
        server.reply(HttpBackgroundRemover.PATH, Reply.bytes("image/png", PNG));
        Path photo = file("shirt.JPG", new byte[] {9, 8, 7});

        byte[] result = new HttpBackgroundRemover(client).removeBackground(photo.toString());

        assertArrayEquals(PNG, result);
        assertEquals("POST", server.lastMethod);
        assertEquals("image/jpeg", server.lastContentType);
        assertArrayEquals(new byte[] {9, 8, 7}, server.lastBody);
    }

    @Test
    void removeBackgroundRejectsUnsupportedFilesBeforeCallingTheApi() throws IOException {
        Path gif = file("shirt.gif", new byte[] {1});
        HttpBackgroundRemover remover = new HttpBackgroundRemover(client);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> remover.removeBackground(gif.toString()));

        assertEquals(HttpBackgroundRemover.UNSUPPORTED, ex.getMessage());
        assertEquals(null, server.lastPath);
    }

    @Test
    void removeBackgroundReportsMissingFiles() {
        HttpBackgroundRemover remover = new HttpBackgroundRemover(client);
        String missing = folder.resolve("nope.png").toString();

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> remover.removeBackground(missing));

        assertEquals(HttpBackgroundRemover.UNREADABLE, ex.getMessage());
    }

    @Test
    void removeBackgroundRejectsAnswersThatAreNotPng() throws IOException {
        server.reply(HttpBackgroundRemover.PATH, Reply.bytes("image/jpeg", new byte[] {1, 2, 3}));
        Path photo = file("shirt.png", new byte[] {1});
        HttpBackgroundRemover remover = new HttpBackgroundRemover(client);

        assertThrows(IllegalStateException.class, () -> remover.removeBackground(photo.toString()));
    }

    // ---------- embeddings ----------

    @Test
    void embedSendsThePngAndReadsTheVector() throws IOException {
        server.reply(HttpClothingEmbedder.PATH,
                Reply.json(200, "{\"model\":\"fashion-clip-int8\",\"vector\":[3,4]}"));
        Path png = file("cutout.png", PNG);

        Embedding embedding = new HttpClothingEmbedder(client, "fashion-clip-int8", 2).embed(png.toString());

        assertEquals("image/png", server.lastContentType);
        assertArrayEquals(PNG, server.lastBody);
        assertArrayEquals(new float[] {0.6f, 0.8f}, embedding.toArray(), 1e-6f);
    }

    @Test
    void embedRefusesVectorsFromAnotherModel() throws IOException {
        server.reply(HttpClothingEmbedder.PATH, Reply.json(200, "{\"model\":\"other\",\"vector\":[3,4]}"));
        Path png = file("cutout.png", PNG);
        HttpClothingEmbedder embedder = new HttpClothingEmbedder(client, "fashion-clip-int8", 2);

        assertThrows(IllegalStateException.class, () -> embedder.embed(png.toString()));
    }

    @Test
    void embedRefusesVectorsOfTheWrongSizeOrContent() throws IOException {
        Path png = file("cutout.png", PNG);
        HttpClothingEmbedder embedder = new HttpClothingEmbedder(client, "m", 2);

        server.reply(HttpClothingEmbedder.PATH, Reply.json(200, "{\"model\":\"m\",\"vector\":[1,2,3]}"));
        assertThrows(IllegalStateException.class, () -> embedder.embed(png.toString()));

        server.reply(HttpClothingEmbedder.PATH, Reply.json(200, "{\"model\":\"m\",\"vector\":[0,0]}"));
        assertThrows(IllegalStateException.class, () -> embedder.embed(png.toString()));

        server.reply(HttpClothingEmbedder.PATH, Reply.json(200, "{\"model\":\"m\",\"vector\":[\"a\",1]}"));
        assertThrows(IllegalStateException.class, () -> embedder.embed(png.toString()));
    }

    // ---------- compatibility ----------

    @Test
    void scoreSendsIdsTypesAndVectorsAndReadsScores() {
        server.reply(HttpCompatibilityScorer.PATH, Reply.json(200,
                "{\"model\":\"cosine-v1\",\"scores\":[{\"id\":\"jeans\",\"score\":0.8},"
                        + "{\"id\":\"shorts\",\"score\":-0.25}]}"));
        ClothingItem top = item("top", ClothingType.TOP, 1f, 0f);
        ClothingItem jeans = item("jeans", ClothingType.BOTTOM, 0f, 1f);
        ClothingItem shorts = item("shorts", ClothingType.BOTTOM, 1f, 1f);

        Map<String, Double> scores = new HttpCompatibilityScorer(client).score(List.of(top), List.of(jeans, shorts));

        assertEquals(Map.of("jeans", 0.8, "shorts", -0.25), scores);
        JsonObject sent = JsonParser.parseString(server.lastBodyText()).getAsJsonObject();
        JsonObject selected = sent.getAsJsonArray("selected").get(0).getAsJsonObject();
        assertEquals("top", selected.get("id").getAsString());
        assertEquals("TOP", selected.get("type").getAsString());
        JsonArray vector = selected.getAsJsonArray("vector");
        assertEquals(1.0, vector.get(0).getAsDouble(), 1e-6);
        assertEquals(0.0, vector.get(1).getAsDouble(), 1e-6);
        assertEquals(2, sent.getAsJsonArray("candidates").size());
        assertEquals("BOTTOM", sent.getAsJsonArray("candidates").get(1).getAsJsonObject().get("type").getAsString());
    }

    @Test
    void scoreRejectsMalformedAnswers() {
        HttpCompatibilityScorer scorer = new HttpCompatibilityScorer(client);
        List<ClothingItem> picked = List.of(item("top", ClothingType.TOP, 1f, 0f));
        List<ClothingItem> candidates = List.of(item("jeans", ClothingType.BOTTOM, 0f, 1f));

        server.reply(HttpCompatibilityScorer.PATH, Reply.json(200, "{\"model\":\"cosine-v1\"}"));
        assertThrows(IllegalStateException.class, () -> scorer.score(picked, candidates));

        server.reply(HttpCompatibilityScorer.PATH, Reply.json(200, "{\"scores\":[{\"id\":\"jeans\"}]}"));
        assertThrows(IllegalStateException.class, () -> scorer.score(picked, candidates));
    }
}
