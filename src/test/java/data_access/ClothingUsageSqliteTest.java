package data_access;

import entity.ClothingItem;
import entity.ClothingType;
import entity.Outfit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import use_case.check_clothing_usage.CheckClothingUsageInteractor;
import use_case.check_clothing_usage.CheckClothingUsageOutputBoundary;
import use_case.check_clothing_usage.CheckClothingUsageOutputData;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The delete warning must describe exactly what deleteClothing then does. */
class ClothingUsageSqliteTest {
    @TempDir Path folder;

    private static ClothingItem item(String id, ClothingType type) {
        return new ClothingItem(id, "Item " + id, type, "/images/" + id + ".png",
                List.of(), FakeClothingEmbedder.forSeed(id));
    }

    @Test
    void warningMatchesWhatDeletionDoes() {
        SqliteRepository repository = new SqliteRepository(
                new SqliteDatabase(folder.resolve("test.db"), FakeClothingEmbedder.MODEL_ID));
        repository.saveClothing(item("a", ClothingType.TOP));
        repository.saveClothing(item("b", ClothingType.BOTTOM));
        repository.saveOutfit(new Outfit("both", "Both", List.of("a", "b"), List.of()));
        repository.saveOutfit(new Outfit("onlyA", "Only A", List.of("a"), List.of()));
        repository.saveOutfit(new Outfit("onlyB", "Only B", List.of("b"), List.of()));
        List<CheckClothingUsageOutputData> results = new ArrayList<>();
        new CheckClothingUsageInteractor(repository, new CheckClothingUsageOutputBoundary() {
            @Override public void present(CheckClothingUsageOutputData data) {
                results.add(data);
            }

            @Override public void presentError(String message) {
                throw new AssertionError(message);
            }
        }).checkUsage("a");

        CheckClothingUsageOutputData usage = results.get(0);
        List<String> warnedIds = usage.outfits.stream().map(o -> o.id).collect(Collectors.toList());
        List<String> warnedDeleted = usage.outfits.stream().filter(o -> o.deletedWithItem)
                .map(o -> o.id).collect(Collectors.toList());
        assertEquals(List.of("both", "onlyA"), warnedIds);
        assertEquals(List.of("onlyA"), warnedDeleted);

        repository.deleteClothing("a");

        List<String> left = repository.getOutfits().stream().map(Outfit::getId).collect(Collectors.toList());
        assertEquals(List.of("both", "onlyB"), left);
    }
}
