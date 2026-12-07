package use_case.check_clothing_usage;

import entity.Outfit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import use_case.check_clothing_usage.CheckClothingUsageOutputData.OutfitUsage;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CheckClothingUsageInteractorTest {
    private final List<Outfit> outfits = new ArrayList<>();
    private RuntimeException failure;
    private CapturingOutput output;
    private CheckClothingUsageInteractor interactor;

    @BeforeEach
    void setUp() {
        outfits.add(new Outfit("o1", "Summer", List.of("tee", "shorts"), List.of()));
        outfits.add(new Outfit("o2", "Office", List.of("shirt", "chinos"), List.of()));
        outfits.add(new Outfit("o3", "Just the tee", List.of("tee"), List.of()));
        output = new CapturingOutput();
        interactor = new CheckClothingUsageInteractor(() -> {
            if (failure != null) {
                throw failure;
            }
            return List.copyOf(outfits);
        }, output);
    }

    @Test
    void listsEveryOutfitThatUsesTheItemInOrder() {
        interactor.checkUsage("tee");

        assertNull(output.error);
        assertEquals("tee", output.last.clothingId);
        assertTrue(output.last.isInUse());
        assertEquals(2, output.last.outfits.size());
        OutfitUsage summer = output.last.outfits.get(0);
        assertEquals("o1", summer.id);
        assertEquals("Summer", summer.name);
        assertFalse(summer.deletedWithItem);
        OutfitUsage alone = output.last.outfits.get(1);
        assertEquals("Just the tee", alone.name);
        assertTrue(alone.deletedWithItem);
    }

    @Test
    void unusedItemIsNotInUse() {
        interactor.checkUsage("hat");

        assertNull(output.error);
        assertFalse(output.last.isInUse());
        assertTrue(output.last.outfits.isEmpty());
    }

    @Test
    void missingIdIsAnError() {
        interactor.checkUsage(" ");
        assertEquals(CheckClothingUsageInteractor.NO_ITEM, output.error);
        interactor.checkUsage(null);
        assertEquals(CheckClothingUsageInteractor.NO_ITEM, output.error);
        assertNull(output.last);
    }

    @Test
    void storageFailureBecomesAFriendlyError() {
        failure = new IllegalStateException("disk gone");
        interactor.checkUsage("tee");
        assertEquals(CheckClothingUsageInteractor.UNAVAILABLE, output.error);
        assertNull(output.last);
    }

    private static final class CapturingOutput implements CheckClothingUsageOutputBoundary {
        private CheckClothingUsageOutputData last;
        private String error;

        @Override public void present(CheckClothingUsageOutputData data) {
            last = data;
            error = null;
        }

        @Override public void presentError(String message) {
            error = message;
        }
    }
}
