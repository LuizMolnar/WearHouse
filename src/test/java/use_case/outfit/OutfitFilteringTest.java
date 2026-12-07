package use_case.outfit;

import data_access.FakeClothingEmbedder;
import data_access.InMemoryOutfitRepository;
import entity.ClothingItem;
import entity.ClothingType;
import entity.Outfit;
import entity.Tag;
import entity.specification.OutfitNameContains;
import entity.specification.OutfitHasTag;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class OutfitFilteringTest {
    private InMemoryOutfitRepository repository;
    private Output output;
    private OutfitInteractor interactor;

    @BeforeEach
    void setUp() {
        ClothingItem item = new ClothingItem("c", "Shirt", ClothingType.TOP, "",
                List.of(), FakeClothingEmbedder.forSeed("c"));
        repository = new InMemoryOutfitRepository(List.of(item));
        repository.saveTag(new Tag("school", "School"));
        repository.saveOutfit(new Outfit("a", "SHIRT School", List.of("c"), List.of("school")));
        repository.saveOutfit(new Outfit("b", "Shirt Casual", List.of("c"), List.of()));
        repository.saveOutfit(new Outfit("d", "Winter", List.of("c"), List.of("school")));
        output = new Output();
        interactor = new OutfitInteractor(repository, output);
    }

    @Test
    void filtersIndividuallyAndTogether() {
        interactor.filterOutfits(null, null);
        assertEquals(List.of("a", "b", "d"), ids());
        interactor.filterOutfits(" SHIRT ", null);
        assertEquals(List.of("a", "b"), ids());
        interactor.filterOutfits("", "school");
        assertEquals(List.of("a", "d"), ids());
        interactor.filterOutfits("shirt", "school");
        assertEquals(List.of("a"), ids());
        interactor.filterOutfits("missing", null);
        assertTrue(ids().isEmpty());
    }

    @Test
    void rejectedTagPreservesPreviousCriteria() {
        interactor.filterOutfits("shirt", "school");
        interactor.filterOutfits("winter", "unknown");
        assertNotNull(output.error);
        interactor.load("school");
        assertEquals(List.of("a"), ids());
    }

    @Test
    void editsAndDeletesKeepTheFilter() {
        interactor.filterOutfits("shirt", "school");
        interactor.editOutfit("a", "Summer", List.of("c"), List.of("school"));
        assertTrue(ids().isEmpty());
        interactor.deleteOutfit("b");
        assertTrue(ids().isEmpty());
        interactor.createTag("New");
        assertTrue(ids().isEmpty());
    }

    @Test
    void creationResetsTagButKeepsNameSearch() {
        interactor.filterOutfits("shirt", "school");
        interactor.createOutfit("Other", List.of("c"), List.of());
        assertNull(output.data.selectedTagId);
        assertEquals(List.of("a", "b"), ids());
        assertTrue(output.data.outfitCreated);
    }

    @Test
    void specificationIsLocaleIndependentAndComposable() {
        Locale previous = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            Outfit outfit = repository.getOutfits().get(0);
            assertTrue(new OutfitNameContains(" shirt ")
                    .and(new OutfitHasTag("school")).isSatisfiedBy(outfit));
            assertFalse(new OutfitHasTag("other").isSatisfiedBy(outfit));
            assertTrue(new OutfitNameContains(null).isSatisfiedBy(outfit));
        } finally {
            Locale.setDefault(previous);
        }
    }

    private List<String> ids() {
        return output.data.outfits.stream().map(o -> o.id).collect(Collectors.toList());
    }

    private static class Output implements OutfitOutputBoundary {
        private OutfitOutputData data;
        private String error;

        public void present(OutfitOutputData result) {
            data = result;
            error = null;
        }

        public void presentError(String message) {
            error = message;
        }
    }
}
