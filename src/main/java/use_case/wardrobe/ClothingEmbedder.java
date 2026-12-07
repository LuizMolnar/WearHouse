package use_case.wardrobe;

import entity.Embedding;

/** Port that turns a stored clothing picture into a style vector (FashionCLIP via the API). */
public interface ClothingEmbedder {
    /**
     * @param imagePath path returned by {@link ImageStore#storePng(byte[])}
     * @throws IllegalArgumentException if the image cannot be read
     * @throws RuntimeException if embedding is unavailable right now
     */
    Embedding embed(String imagePath);
}
