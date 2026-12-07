package interface_adapter.clothing_usage;

import org.junit.jupiter.api.Test;
import use_case.check_clothing_usage.CheckClothingUsageOutputData;
import use_case.check_clothing_usage.CheckClothingUsageOutputData.OutfitUsage;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClothingUsagePresenterTest {
    @Test
    void noOutfitsMeansNoWarning() {
        assertEquals("", ClothingUsagePresenter.warning(List.of()));
    }

    @Test
    void oneOutfit() {
        assertEquals("It is used in 1 outfit: \"Summer\". It will be removed from it.",
                ClothingUsagePresenter.warning(List.of(new OutfitUsage("o1", "Summer", false))));
    }

    @Test
    void severalOutfitsAndTheOnesThatWouldBeDeleted() {
        String warning = ClothingUsagePresenter.warning(List.of(
                new OutfitUsage("o1", "Summer", false),
                new OutfitUsage("o2", "Beach", true)));

        assertEquals("It is used in 2 outfits: \"Summer\", \"Beach\". It will be removed from them.\n"
                + "\"Beach\" will be deleted because it has no other items.", warning);
    }

    @Test
    void severalDeletedOutfitsUsePlural() {
        String warning = ClothingUsagePresenter.warning(List.of(
                new OutfitUsage("o1", "A", true),
                new OutfitUsage("o2", "B", true)));

        assertTrue(warning.endsWith("\"A\", \"B\" will be deleted because they have no other items."));
    }

    @Test
    void presentUpdatesTheViewModelOnTheEventThread() throws Exception {
        ClothingUsageViewModel model = new ClothingUsageViewModel();
        List<String> events = new ArrayList<>();
        model.addListener(e -> events.add(e.getPropertyName() + ":" + e.getNewValue()));
        ClothingUsagePresenter presenter = new ClothingUsagePresenter(model);

        presenter.present(new CheckClothingUsageOutputData("tee",
                List.of(new OutfitUsage("o1", "Summer", false))));
        SwingUtilities.invokeAndWait(() -> { });

        assertEquals(List.of("usage:tee"), events);
        assertEquals("tee", model.getClothingId());
        assertTrue(model.isInUse());
        assertTrue(model.getWarning().startsWith("It is used in 1 outfit"));

        presenter.present(new CheckClothingUsageOutputData("hat", List.of()));
        presenter.presentError("boom");
        SwingUtilities.invokeAndWait(() -> { });

        assertFalse(model.isInUse());
        assertEquals("", model.getWarning());
        assertEquals(List.of("usage:tee", "usage:hat", "error:boom"), events);
    }
}
