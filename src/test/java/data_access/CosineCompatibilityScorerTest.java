package data_access;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CosineCompatibilityScorerTest {
    private static ClothingItem item(String id, ClothingType type, float x, float y) {
        return new ClothingItem(id, id, type, "", List.of(), new Embedding(new float[] {x, y}));
    }

    @Test
    void scoreIsTheAverageSimilarityToThePickedItems() {
        ClothingItem hat = item("hat", ClothingType.HAT, 1f, 0f);
        ClothingItem top = item("top", ClothingType.TOP, 0f, 1f);
        ClothingItem same = item("same", ClothingType.BOTTOM, 1f, 0f);
        ClothingItem between = item("between", ClothingType.BOTTOM, 1f, 1f);
        ClothingItem opposite = item("opposite", ClothingType.BOTTOM, -1f, 0f);

        Map<String, Double> scores = new CosineCompatibilityScorer()
                .score(List.of(hat, top), List.of(same, between, opposite));

        assertEquals(0.5, scores.get("same"), 1e-6);                  // (1 + 0) / 2
        assertEquals(Math.sqrt(0.5), scores.get("between"), 1e-6);    // (0.707 + 0.707) / 2
        assertEquals(-0.5, scores.get("opposite"), 1e-6);             // (-1 + 0) / 2
    }
}
