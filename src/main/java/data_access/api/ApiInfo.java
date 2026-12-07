package data_access.api;

/** What GET /v1/info reports about the server. */
public final class ApiInfo {
    private final String apiVersion;
    private final String embeddingModel;
    private final int embeddingDimension;
    private final String backgroundModel;

    public ApiInfo(String apiVersion, String embeddingModel, int embeddingDimension, String backgroundModel) {
        this.apiVersion = apiVersion;
        this.embeddingModel = embeddingModel;
        this.embeddingDimension = embeddingDimension;
        this.backgroundModel = backgroundModel;
    }

    public String getApiVersion() {
        return apiVersion;
    }

    public String getEmbeddingModel() {
        return embeddingModel;
    }

    public int getEmbeddingDimension() {
        return embeddingDimension;
    }

    public String getBackgroundModel() {
        return backgroundModel;
    }
}
