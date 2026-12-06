package data_access;

import entity.Embedding;
import use_case.wardrobe.ClothingEmbedder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Random;

/**
 * TEMPORARY stand-in for FashionCLIP. Produces a repeatable random vector,
 * so the same image (or seed key) always gets the same embedding.
 * The vectors carry no meaning: suggestions built on them are random.
 */
public final class FakeClothingEmbedder implements ClothingEmbedder {
    public static final String MODEL_ID = "fake-v1";
    public static final int DIMENSION = 512;

    @Override public Embedding embed(String imagePath) {
        try {
            byte[] bytes = Files.readAllBytes(Path.of(imagePath));
            return fromSeed(Arrays.hashCode(bytes));
        } catch (IOException | RuntimeException ex) {
            throw new IllegalArgumentException(
                    "The image could not be read. Please choose another image.");
        }
    }

    /** Fake vector for demo/seed items that have no image, e.g. forSeed("hat-1"). */
    public static Embedding forSeed(String key) {
        return fromSeed(key.hashCode());
    }

    private static Embedding fromSeed(long seed) {
        Random random = new Random(seed);
        float[] values = new float[DIMENSION];
        for (int i = 0; i < values.length; i++) {
            values[i] = (float) random.nextGaussian();
        }
        return new Embedding(values);
    }
}
