package data_access.api;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import entity.ClothingItem;
import use_case.suggest_clothing.CompatibilityScorer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** CompatibilityScorer backed by POST /v1/score-compatibility. Scores only; the use case sorts. */
public final class HttpCompatibilityScorer implements CompatibilityScorer {
    static final String PATH = "/v1/score-compatibility";

    private final WearHouseApiClient client;

    public HttpCompatibilityScorer(WearHouseApiClient client) {
        this.client = client;
    }

    @Override public Map<String, Double> score(List<ClothingItem> outfitSoFar, List<ClothingItem> candidates) {
        JsonObject body = new JsonObject();
        body.add("selected", toJson(outfitSoFar));
        body.add("candidates", toJson(candidates));
        JsonObject json = client.postJson(PATH, body);

        Map<String, Double> scores = new LinkedHashMap<>();
        for (JsonElement element : WearHouseApiClient.requireArray(json, "scores")) {
            if (!element.isJsonObject()) {
                throw new IllegalStateException(WearHouseApiClient.INVALID_RESPONSE);
            }
            JsonObject entry = element.getAsJsonObject();
            scores.put(WearHouseApiClient.requireString(entry, "id"),
                    WearHouseApiClient.requireNumber(entry.get("score"), "score"));
        }
        return scores;
    }

    private static JsonArray toJson(List<ClothingItem> items) {
        JsonArray array = new JsonArray();
        for (ClothingItem item : items) {
            JsonObject json = new JsonObject();
            json.addProperty("id", item.getId());
            json.addProperty("type", item.getType().name());
            JsonArray vector = new JsonArray();
            for (float value : item.getEmbedding().toArray()) {
                vector.add(value);
            }
            json.add("vector", vector);
            array.add(json);
        }
        return array;
    }
}
