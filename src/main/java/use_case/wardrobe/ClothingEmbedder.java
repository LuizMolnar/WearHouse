package use_case.wardrobe;

import entity.Embedding;

/** Port that turns a stored clothing image into a style vector (FashionCLIP later). */
public interface ClothingEmbedder {
    /**
     * @param imagePath path returned by {@link ImageStore#store(String)}
     * @throws IllegalArgumentException if the image cannot be read
     */
    Embedding embed(String imagePath);
}
