package data_access.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import entity.Embedding;
import use_case.wardrobe.ClothingEmbedder;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** ClothingEmbedder backed by POST /v1/embed (FashionCLIP on the server). */
public final class HttpClothingEmbedder implements ClothingEmbedder {
    static final String PATH = "/v1/embed";
    static final String UNREADABLE = "The image could not be read. Please choose another image.";

    private final WearHouseApiClient client;
    private final String expectedModel;
    private final int expectedDimension;

    /**
     * @param expectedModel     model id the wardrobe database was created with (from /v1/info)
     * @param expectedDimension vector length that model produces (from /v1/info)
     */
    public HttpClothingEmbedder(WearHouseApiClient client, String expectedModel, int expectedDimension) {
        this.client = client;
        this.expectedModel = expectedModel;
        this.expectedDimension = expectedDimension;
    }

    @Override public Embedding embed(String imagePath) {
        byte[] png;
        try {
            png = Files.readAllBytes(Path.of(imagePath));
        } catch (IOException | InvalidPathException ex) {
            throw new IllegalArgumentException(UNREADABLE);
        }
        JsonObject json = client.postImageForJson(PATH, png, "image/png");
        String model = WearHouseApiClient.requireString(json, "model");
        if (!model.equals(expectedModel)) {
            throw new IllegalStateException("The API now uses embedding model \"" + model
                    + "\" but the wardrobe was built with \"" + expectedModel + "\".");
        }
        JsonArray vector = WearHouseApiClient.requireArray(json, "vector");
        if (vector.size() != expectedDimension) {
            throw new IllegalStateException(WearHouseApiClient.INVALID_RESPONSE + " Expected "
                    + expectedDimension + " numbers but got " + vector.size() + ".");
        }
        float[] values = new float[vector.size()];
        for (int i = 0; i < values.length; i++) {
            values[i] = (float) WearHouseApiClient.requireNumber(vector.get(i), "vector");
        }
        try {
            return new Embedding(values);
        } catch (IllegalArgumentException ex) {
            throw new IllegalStateException(WearHouseApiClient.INVALID_RESPONSE + " " + ex.getMessage(), ex);
        }
    }
}
