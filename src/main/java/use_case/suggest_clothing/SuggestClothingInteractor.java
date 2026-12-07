package use_case.suggest_clothing;

import entity.ClothingItem;
import entity.ClothingType;
import use_case.suggest_clothing.SuggestClothingOutputData.SuggestionData;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

public final class SuggestClothingInteractor implements SuggestClothingInputBoundary {
    static final String SELECT_FIRST = "Select an item from another column first.";
    static final String ITEM_MISSING = "A selected item no longer exists. Reload and try again.";
    static final String INVALID_TYPE = "Select a valid clothing type to suggest.";
    static final String UNAVAILABLE = "Suggestions are unavailable right now. Please retry.";
    static final String INVALID_RESULT = "No valid suggestion could be generated. Please retry.";

    private static final Comparator<SuggestionData> MOST_COMPATIBLE_FIRST =
            Comparator.<SuggestionData>comparingDouble(s -> s.score).reversed()
                    .thenComparing(s -> s.name, String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(s -> s.id);

    private final SuggestionDataAccess dataAccess;
    private final CompatibilityScorer scorer;
    private final SuggestClothingOutputBoundary output;

    public SuggestClothingInteractor(SuggestionDataAccess dataAccess, CompatibilityScorer scorer,
                                     SuggestClothingOutputBoundary output) {
        this.dataAccess = dataAccess;
        this.scorer = scorer;
        this.output = output;
    }

    @Override public void suggest(List<String> selectedIds, String targetType) {
        try {
            ClothingType target = parseType(targetType);
            List<ClothingItem> wardrobe = dataAccess.getClothing();
            List<ClothingItem> outfitSoFar = outfitSoFar(wardrobe, selectedIds, target);
            List<ClothingItem> candidates = new ArrayList<>();
            for (ClothingItem item : wardrobe) {
                if (item.getType() == target) {
                    candidates.add(item);
                }
            }
            if (candidates.isEmpty()) {
                output.present(new SuggestClothingOutputData(target.name(), List.of(),
                        "You have no " + label(target) + " yet. Add some to get suggestions."));
                return;
            }
            Map<String, Double> scores = score(outfitSoFar, candidates);
            List<SuggestionData> ranked = new ArrayList<>();
            for (ClothingItem item : candidates) {
                ranked.add(new SuggestionData(item.getId(), item.getName(), item.getType().name(),
                        item.getImagePath(), scores.get(item.getId())));
            }
            ranked.sort(MOST_COMPATIBLE_FIRST);
            output.present(new SuggestClothingOutputData(target.name(), ranked, ""));
        } catch (IllegalArgumentException ex) {
            output.presentError(ex.getMessage());
        } catch (RuntimeException ex) {
            output.presentError("Could not complete the operation. Please retry.");
        }
    }

    /** The selected items that count for scoring: everything outside the target column. */
    private static List<ClothingItem> outfitSoFar(List<ClothingItem> wardrobe, List<String> selectedIds,
                                                  ClothingType target) {
        Map<String, ClothingItem> byId = new LinkedHashMap<>();
        for (ClothingItem item : wardrobe) {
            byId.put(item.getId(), item);
        }
        List<ClothingItem> result = new ArrayList<>();
        List<String> ids = selectedIds == null ? List.of() : selectedIds;
        for (String id : new LinkedHashSet<>(ids)) {
            ClothingItem item = byId.get(id);
            if (item == null) {
                throw new IllegalArgumentException(ITEM_MISSING);
            }
            if (item.getType() != target) {
                result.add(item);
            }
        }
        if (result.isEmpty()) {
            throw new IllegalArgumentException(SELECT_FIRST);
        }
        return result;
    }

    /** Calls the scorer and checks its answer, so a bad model or API reply never reaches the UI. */
    private Map<String, Double> score(List<ClothingItem> outfitSoFar, List<ClothingItem> candidates) {
        Map<String, Double> scores;
        try {
            scores = scorer.score(List.copyOf(outfitSoFar), List.copyOf(candidates));
        } catch (RuntimeException ex) {
            throw new IllegalArgumentException(UNAVAILABLE);
        }
        if (scores == null) {
            throw new IllegalArgumentException(INVALID_RESULT);
        }
        for (ClothingItem item : candidates) {
            Double score = scores.get(item.getId());
            if (score == null || score.isNaN() || score.isInfinite()) {
                throw new IllegalArgumentException(INVALID_RESULT);
            }
        }
        return scores;
    }

    private static ClothingType parseType(String type) {
        if (type == null || type.isBlank()) {
            throw new IllegalArgumentException(INVALID_TYPE);
        }
        try {
            return ClothingType.valueOf(type);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException(INVALID_TYPE);
        }
    }

    private static String label(ClothingType type) {
        switch (type) {
            case HAT:
                return "hats";
            case TOP:
                return "tops";
            case BOTTOM:
                return "bottoms";
            case SHOES:
                return "shoes";
            default:
                return "items of this type";
        }
    }
}
