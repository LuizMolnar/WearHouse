package use_case.suggest_clothing;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Embedding;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.suggest_clothing.SuggestClothingOutputData.SuggestionData;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SuggestClothingInteractorTest {
    private final List<ClothingItem> wardrobe = new ArrayList<>();
    private FixedScorer scorer;
    private CapturingOutput output;
    private SuggestClothingInteractor interactor;

    @BeforeEach
    void setUp() {
        wardrobe.add(item("hat", ClothingType.HAT, "Cap"));
        wardrobe.add(item("top", ClothingType.TOP, "Tee"));
        wardrobe.add(item("jeans", ClothingType.BOTTOM, "Jeans"));
        wardrobe.add(item("chinos", ClothingType.BOTTOM, "Chinos"));
        wardrobe.add(item("shorts", ClothingType.BOTTOM, "Shorts"));
        scorer = new FixedScorer();
        scorer.scores.put("jeans", 0.2);
        scorer.scores.put("chinos", 0.9);
        scorer.scores.put("shorts", -0.4);
        output = new CapturingOutput();
        interactor = new SuggestClothingInteractor(() -> List.copyOf(wardrobe), scorer, output);
    }

    private static ClothingItem item(String id, ClothingType type, String name) {
        return new ClothingItem(id, name, type, "/img/" + id + ".png", List.of(),
                new Embedding(new float[] {1f, 0f}));
    }

    private static List<String> ids(SuggestClothingOutputData data) {
        return data.suggestions.stream().map(s -> s.id).collect(Collectors.toList());
    }

    @Test
    void returnsTheWholeColumnMostCompatibleFirst() {
        interactor.suggest(List.of("top"), "BOTTOM");

        assertNull(output.error);
        assertEquals("BOTTOM", output.last.targetType);
        assertEquals(List.of("chinos", "jeans", "shorts"), ids(output.last));
        SuggestionData best = output.last.suggestions.get(0);
        assertEquals("Chinos", best.name);
        assertEquals("BOTTOM", best.type);
        assertEquals("/img/chinos.png", best.imagePath);
        assertEquals(0.9, best.score, 1e-9);
    }

    @Test
    void scoresAgainstEveryPickedItemOutsideTheColumn() {
        interactor.suggest(List.of("hat", "top"), "BOTTOM");

        assertEquals(List.of("hat", "top"), ids(scorer.lastOutfit));
        assertEquals(List.of("jeans", "chinos", "shorts"), ids(scorer.lastCandidates));
    }

    @Test
    void ignoresAPickedItemOfTheSameColumnButStillRanksIt() {
        interactor.suggest(List.of("top", "jeans"), "BOTTOM");

        assertEquals(List.of("top"), ids(scorer.lastOutfit));
        assertEquals(List.of("chinos", "jeans", "shorts"), ids(output.last));
    }

    @Test
    void tiesAreBrokenByName() {
        scorer.scores.put("jeans", 0.5);
        scorer.scores.put("chinos", 0.5);
        scorer.scores.put("shorts", 0.5);

        interactor.suggest(List.of("top"), "BOTTOM");

        assertEquals(List.of("chinos", "jeans", "shorts"), ids(output.last));
    }

    @Test
    void needsAPickFromAnotherColumn() {
        interactor.suggest(List.of(), "BOTTOM");
        assertEquals(SuggestClothingInteractor.SELECT_FIRST, output.error);

        output.error = null;
        interactor.suggest(List.of("jeans"), "BOTTOM");
        assertEquals(SuggestClothingInteractor.SELECT_FIRST, output.error);
        assertNull(output.last);
    }

    @Test
    void rejectsDeletedItems() {
        interactor.suggest(List.of("ghost"), "BOTTOM");
        assertEquals(SuggestClothingInteractor.ITEM_MISSING, output.error);
    }

    @Test
    void rejectsInvalidType() {
        interactor.suggest(List.of("top"), "SCARF");
        assertEquals(SuggestClothingInteractor.INVALID_TYPE, output.error);
        interactor.suggest(List.of("top"), null);
        assertEquals(SuggestClothingInteractor.INVALID_TYPE, output.error);
    }

    @Test
    void emptyColumnGivesAnEmptyListWithAMessage() {
        interactor.suggest(List.of("top"), "SHOES");

        assertNull(output.error);
        assertTrue(output.last.suggestions.isEmpty());
        assertEquals("You have no shoes yet. Add some to get suggestions.", output.last.message);
        assertNull(scorer.lastCandidates);
    }

    @Test
    void scorerFailureBecomesAFriendlyError() {
        scorer.failure = new IllegalStateException("connection refused");
        interactor.suggest(List.of("top"), "BOTTOM");
        assertEquals(SuggestClothingInteractor.UNAVAILABLE, output.error);
    }

    @Test
    void missingOrInvalidScoresAreRejected() {
        scorer.scores.remove("shorts");
        interactor.suggest(List.of("top"), "BOTTOM");
        assertEquals(SuggestClothingInteractor.INVALID_RESULT, output.error);

        scorer.scores.put("shorts", Double.NaN);
        interactor.suggest(List.of("top"), "BOTTOM");
        assertEquals(SuggestClothingInteractor.INVALID_RESULT, output.error);
        assertNull(output.last);
    }

    private static final class FixedScorer implements CompatibilityScorer {
        private final Map<String, Double> scores = new HashMap<>();
        private List<ClothingItem> lastOutfit;
        private List<ClothingItem> lastCandidates;
        private RuntimeException failure;

        @Override public Map<String, Double> score(List<ClothingItem> outfitSoFar, List<ClothingItem> candidates) {
            lastOutfit = outfitSoFar;
            lastCandidates = candidates;
            if (failure != null) {
                throw failure;
            }
            return new HashMap<>(scores);
        }
    }

    private static List<String> ids(List<ClothingItem> items) {
        return items.stream().map(ClothingItem::getId).collect(Collectors.toList());
    }

    private static final class CapturingOutput implements SuggestClothingOutputBoundary {
        private SuggestClothingOutputData last;
        private String error;

        @Override public void present(SuggestClothingOutputData data) {
            last = data;
            error = null;
        }

        @Override public void presentError(String message) {
            error = message;
        }
    }
}
