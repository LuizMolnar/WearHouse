package app;

import data_access.CosineCompatibilityScorer;
import data_access.FakeClothingEmbedder;
import data_access.PassThroughBackgroundRemover;
import data_access.api.ApiInfo;
import data_access.api.HttpBackgroundRemover;
import data_access.api.HttpClothingEmbedder;
import data_access.api.HttpCompatibilityScorer;
import data_access.api.WearHouseApiClient;
import use_case.suggest_clothing.CompatibilityScorer;
import use_case.wardrobe.BackgroundRemover;
import use_case.wardrobe.ClothingEmbedder;

import java.util.Map;

/**
 * Picks the model adapters at startup: the Wear House API when WEARHOUSE_API_URL is set,
 * otherwise local stand-ins (no background removal, fake vectors, cosine scoring).
 */
public final class ModelServices {
    public static final String API_URL_VARIABLE = "WEARHOUSE_API_URL";
    public static final String API_KEY_VARIABLE = "WEARHOUSE_API_KEY";

    private final BackgroundRemover backgroundRemover;
    private final ClothingEmbedder embedder;
    private final CompatibilityScorer scorer;
    private final String embeddingModelId;
    private final String description;

    private ModelServices(BackgroundRemover backgroundRemover, ClothingEmbedder embedder,
                          CompatibilityScorer scorer, String embeddingModelId, String description) {
        this.backgroundRemover = backgroundRemover;
        this.embedder = embedder;
        this.scorer = scorer;
        this.embeddingModelId = embeddingModelId;
        this.description = description;
    }

    /**
     * @param environment usually {@code System.getenv()}
     * @throws IllegalStateException if the API is configured but cannot be reached
     */
    public static ModelServices fromEnvironment(Map<String, String> environment) {
        String url = environment.get(API_URL_VARIABLE);
        if (url == null || url.isBlank()) {
            return local();
        }
        WearHouseApiClient client = new WearHouseApiClient(url, environment.get(API_KEY_VARIABLE));
        ApiInfo info = client.info();
        return new ModelServices(
                new HttpBackgroundRemover(client),
                new HttpClothingEmbedder(client, info.getEmbeddingModel(), info.getEmbeddingDimension()),
                new HttpCompatibilityScorer(client),
                info.getEmbeddingModel(),
                "Wear House API at " + client.getBaseUrl());
    }

    /** Local stand-ins so the app runs without the API server. */
    public static ModelServices local() {
        return new ModelServices(new PassThroughBackgroundRemover(), new FakeClothingEmbedder(),
                new CosineCompatibilityScorer(), FakeClothingEmbedder.MODEL_ID, "local stand-ins");
    }

    public BackgroundRemover getBackgroundRemover() {
        return backgroundRemover;
    }

    public ClothingEmbedder getEmbedder() {
        return embedder;
    }

    public CompatibilityScorer getScorer() {
        return scorer;
    }

    /** The model id the wardrobe database must have been created with. */
    public String getEmbeddingModelId() {
        return embeddingModelId;
    }

    public String getDescription() {
        return description;
    }
}
