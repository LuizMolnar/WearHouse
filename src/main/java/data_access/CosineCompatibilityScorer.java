package data_access;

import entity.ClothingItem;
import use_case.suggest_clothing.CompatibilityScorer;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Local baseline scorer: a candidate's score is its average cosine similarity to the
 * items picked so far (from -1 to 1). It rewards style coherence (similar colours and
 * look), not learned "goes together" knowledge. A better model can replace it later
 * without touching the use case.
 */
public final class CosineCompatibilityScorer implements CompatibilityScorer {
    @Override public Map<String, Double> score(List<ClothingItem> outfitSoFar, List<ClothingItem> candidates) {
        Map<String, Double> scores = new LinkedHashMap<>();
        for (ClothingItem candidate : candidates) {
            double total = 0;
            for (ClothingItem picked : outfitSoFar) {
                total += candidate.getEmbedding().cosineSimilarity(picked.getEmbedding());
            }
            scores.put(candidate.getId(), total / outfitSoFar.size());
        }
        return scores;
    }
}
